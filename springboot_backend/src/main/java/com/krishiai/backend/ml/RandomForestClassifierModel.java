package com.krishiai.backend.ml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Pure-Java evaluator for scikit-learn StandardScaler + RandomForestClassifier pipelines.
 * Evaluates exported trees with exact floating-point decision thresholds and leaf probability vectors.
 */
public class RandomForestClassifierModel {

    private final List<String> classes;
    private final double[] scalerMean;
    private final double[] scalerScale;
    private final List<DecisionTree> trees;

    private RandomForestClassifierModel(List<String> classes, double[] scalerMean, double[] scalerScale, List<DecisionTree> trees) {
        this.classes = classes;
        this.scalerMean = scalerMean;
        this.scalerScale = scalerScale;
        this.trees = trees;
    }

    public static RandomForestClassifierModel loadGzipJson(InputStream in, ObjectMapper mapper) throws Exception {
        try (GZIPInputStream gz = new GZIPInputStream(in)) {
            JsonNode root = mapper.readTree(gz);
            List<String> classes = new ArrayList<>();
            for (JsonNode c : root.get("classes")) {
                classes.add(c.asText());
            }
            double[] mean = toDoubleArray(root.get("scalerMean"));
            double[] scale = toDoubleArray(root.get("scalerScale"));

            List<DecisionTree> trees = new ArrayList<>();
            for (JsonNode tNode : root.get("trees")) {
                int[] left = toIntArray(tNode.get("childrenLeft"));
                int[] right = toIntArray(tNode.get("childrenRight"));
                int[] feat = toIntArray(tNode.get("feature"));
                double[] thresh = toDoubleArray(tNode.get("threshold"));
                Map<Integer, double[]> leafProbs = new HashMap<>();
                var fields = tNode.get("leafProbs").properties();
                for (var entry : fields) {
                    leafProbs.put(Integer.parseInt(entry.getKey()), toDoubleArray(entry.getValue()));
                }
                trees.add(new DecisionTree(left, right, feat, thresh, leafProbs));
            }
            return new RandomForestClassifierModel(classes, mean, scale, trees);
        }
    }

    public List<String> getClasses() {
        return classes;
    }

    public double[] predictProba(double[] rawFeatures) {
        double[] scaled = new double[rawFeatures.length];
        for (int i = 0; i < rawFeatures.length; i++) {
            double s = scalerScale[i] == 0.0 ? 1.0 : scalerScale[i];
            scaled[i] = (rawFeatures[i] - scalerMean[i]) / s;
        }

        int nClasses = classes.size();
        double[] avg = new double[nClasses];
        for (DecisionTree tree : trees) {
            double[] leaf = tree.predictLeaf(scaled);
            for (int c = 0; c < nClasses; c++) {
                avg[c] += leaf[c];
            }
        }
        double inv = 1.0 / trees.size();
        for (int c = 0; c < nClasses; c++) {
            avg[c] *= inv;
        }
        return avg;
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

    private record DecisionTree(int[] childrenLeft, int[] childrenRight, int[] feature, double[] threshold,
                                Map<Integer, double[]> leafProbs) {
        double[] predictLeaf(double[] x) {
            int node = 0;
            while (childrenLeft[node] != -1) {
                int f = feature[node];
                node = x[f] <= threshold[node] ? childrenLeft[node] : childrenRight[node];
            }
            return leafProbs.get(node);
        }
    }
}
