package com.krishiai.backend.ml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * Pure-Java evaluator for scikit-learn StandardScaler + RBF SVC (probability=True).
 * Implements exact RBF kernel evaluation, pairwise Platt sigmoid scaling, and
 * Wu-Lin-Weng (2004) multi-class probability coupling matching libsvm/sklearn.
 */
public class RbfSvmClassifierModel {

    private final List<String> classes;
    private final double[] scalerMean;
    private final double[] scalerScale;
    private final double gamma;
    private final int[] nSupport;
    private final int[] starts;
    private final double[][] supportVectors;
    private final double[][] dualCoef;
    private final double[] intercept;
    private final double[] probA;
    private final double[] probB;

    private RbfSvmClassifierModel(
            List<String> classes, double[] scalerMean, double[] scalerScale, double gamma,
            int[] nSupport, double[][] supportVectors, double[][] dualCoef,
            double[] intercept, double[] probA, double[] probB) {
        this.classes = classes;
        this.scalerMean = scalerMean;
        this.scalerScale = scalerScale;
        this.gamma = gamma;
        this.nSupport = nSupport;
        this.starts = new int[nSupport.length];
        int acc = 0;
        for (int i = 0; i < nSupport.length; i++) {
            this.starts[i] = acc;
            acc += nSupport[i];
        }
        this.supportVectors = supportVectors;
        this.dualCoef = dualCoef;
        this.intercept = intercept;
        this.probA = probA;
        this.probB = probB;
    }

    public static RbfSvmClassifierModel loadGzipJson(InputStream in, ObjectMapper mapper) throws Exception {
        try (GZIPInputStream gz = new GZIPInputStream(in)) {
            JsonNode root = mapper.readTree(gz);
            List<String> classes = new ArrayList<>();
            for (JsonNode c : root.get("classes")) {
                classes.add(c.asText());
            }
            return new RbfSvmClassifierModel(
                    classes,
                    toDoubleArray(root.get("scalerMean")),
                    toDoubleArray(root.get("scalerScale")),
                    root.get("gamma").asDouble(),
                    toIntArray(root.get("nSupport")),
                    toDoubleMatrix(root.get("supportVectors")),
                    toDoubleMatrix(root.get("dualCoef")),
                    toDoubleArray(root.get("intercept")),
                    toDoubleArray(root.get("probA")),
                    toDoubleArray(root.get("probB"))
            );
        }
    }

    public List<String> getClasses() {
        return classes;
    }

    public double[] predictProba(double[] rawFeatures) {
        int d = rawFeatures.length;
        double[] z = new double[d];
        for (int i = 0; i < d; i++) {
            double s = scalerScale[i] == 0.0 ? 1.0 : scalerScale[i];
            z[i] = (rawFeatures[i] - scalerMean[i]) / s;
        }

        // Compute RBF kernel values against all support vectors
        int nSv = supportVectors.length;
        double[] kVals = new double[nSv];
        for (int m = 0; m < nSv; m++) {
            double sqDist = 0.0;
            double[] sv = supportVectors[m];
            for (int f = 0; f < d; f++) {
                double diff = sv[f] - z[f];
                sqDist += diff * diff;
            }
            kVals[m] = Math.exp(-gamma * sqDist);
        }

        // Pairwise decision values & Platt probabilities
        int k = classes.size();
        double[][] r = new double[k][k];
        int p = 0;
        for (int i = 0; i < k; i++) {
            for (int j = i + 1; j < k; j++) {
                double sum = 0.0;
                int si = starts[i];
                for (int idx = 0; idx < nSupport[i]; idx++) {
                    sum += dualCoef[j - 1][si + idx] * kVals[si + idx];
                }
                int sj = starts[j];
                for (int idx = 0; idx < nSupport[j]; idx++) {
                    sum += dualCoef[i][sj + idx] * kVals[sj + idx];
                }
                double dec = sum + intercept[p];
                double fApB = dec * probA[p] + probB[p];
                double prob = fApB >= 0
                        ? Math.exp(-fApB) / (1.0 + Math.exp(-fApB))
                        : 1.0 / (1.0 + Math.exp(fApB));
                prob = Math.max(1e-7, Math.min(1.0 - 1e-7, prob));
                r[i][j] = prob;
                r[j][i] = 1.0 - prob;
                p++;
            }
        }

        // Wu-Lin-Weng iterative multi-class probability coupling
        double[][] q = new double[k][k];
        double[] probs = new double[k];
        for (int t = 0; t < k; t++) {
            probs[t] = 1.0 / k;
            double diag = 0.0;
            for (int j = 0; j < k; j++) {
                if (j != t) {
                    diag += r[j][t] * r[j][t];
                }
            }
            q[t][t] = diag;
            for (int j = 0; j < t; j++) {
                double val = -r[j][t] * r[t][j];
                q[t][j] = val;
                q[j][t] = val;
            }
        }

        double eps = 0.005 / k;
        double[] qp = new double[k];
        for (int iter = 0; iter < 1000; iter++) {
            double pQp = 0.0;
            for (int t = 0; t < k; t++) {
                double rowDot = 0.0;
                for (int j = 0; j < k; j++) {
                    rowDot += q[t][j] * probs[j];
                }
                qp[t] = rowDot;
                pQp += probs[t] * rowDot;
            }
            double maxErr = 0.0;
            for (int t = 0; t < k; t++) {
                double err = Math.abs(qp[t] - pQp);
                if (err > maxErr) {
                    maxErr = err;
                }
            }
            if (maxErr < eps) {
                break;
            }
            for (int t = 0; t < k; t++) {
                double diff = (-qp[t] + pQp) / q[t][t];
                probs[t] += diff;
                pQp = (pQp + diff * (diff * q[t][t] + 2.0 * qp[t])) / ((1.0 + diff) * (1.0 + diff));
                double invNorm = 1.0 / (1.0 + diff);
                for (int j = 0; j < k; j++) {
                    probs[j] *= invNorm;
                    qp[j] = (qp[j] + diff * q[j][t]) * invNorm;
                }
            }
        }
        return probs;
    }

    public String predict(double[] rawFeatures) {
        double[] probs = predictProba(rawFeatures);
        int best = 0;
        for (int i = 1; i < probs.length; i++) {
            if (probs[i] > probs[best]) {
                best = i;
            }
        }
        return classes.get(best);
    }

    private static double[] toDoubleArray(JsonNode node) {
        double[] arr = new double[node.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = node.get(i).asDouble();
        }
        return arr;
    }

    private static int[] toIntArray(JsonNode node) {
        int[] arr = new int[node.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = node.get(i).asInt();
        }
        return arr;
    }

    private static double[][] toDoubleMatrix(JsonNode node) {
        double[][] mat = new double[node.size()][];
        for (int i = 0; i < mat.length; i++) {
            mat[i] = toDoubleArray(node.get(i));
        }
        return mat;
    }
}
