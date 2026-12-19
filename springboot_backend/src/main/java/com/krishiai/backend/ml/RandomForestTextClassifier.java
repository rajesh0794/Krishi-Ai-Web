package com.krishiai.backend.ml;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Pure-Java Random Forest Classifier using Gini impurity CART trees.
 * Trained natively in memory from CSV datasets (fertilizer, soil image color, crop rotation).
 */
public class RandomForestTextClassifier {

    private static final class Node {
        int feature = -1;
        double threshold;
        double[] probs;
        Node left;
        Node right;
    }

    private final int nEstimators;
    private final int maxDepth;
    private final int minSamplesSplit;
    private final List<Node> trees = new ArrayList<>();
    private final List<String> classes = new ArrayList<>();

    public RandomForestTextClassifier(int nEstimators, int maxDepth, int minSamplesSplit) {
        this.nEstimators = nEstimators;
        this.maxDepth = maxDepth;
        this.minSamplesSplit = Math.max(2, minSamplesSplit);
    }

    public void fit(double[][] x, String[] labels, long seed) {
        trees.clear();
        classes.clear();
        Map<String, Integer> classIdx = new LinkedHashMap<>();
        int[] y = new int[labels.length];
        for (int i = 0; i < labels.length; i++) {
            Integer idx = classIdx.get(labels[i]);
            if (idx == null) {
                idx = classes.size();
                classes.add(labels[i]);
                classIdx.put(labels[i], idx);
            }
            y[i] = idx;
        }

        int n = x.length;
        int d = x[0].length;
        int maxFeatures = Math.max(1, (int) Math.round(Math.sqrt(d)));
        Random rng = new Random(seed);

        for (int t = 0; t < nEstimators; t++) {
            double[][] bx = new double[n][];
            int[] by = new int[n];
            int[] indices = new int[n];
            for (int i = 0; i < n; i++) {
                int pick = rng.nextInt(n);
                bx[i] = x[pick];
                by[i] = y[pick];
                indices[i] = i;
            }
            trees.add(build(bx, by, indices, 0, maxFeatures, new Random(rng.nextLong())));
        }
    }

    public Prediction predictWithConfidence(double[] row) {
        int k = classes.size();
        double[] avg = new double[k];
        for (Node root : trees) {
            double[] p = eval(root, row);
            for (int c = 0; c < k; c++) {
                avg[c] += p[c];
            }
        }
        double inv = trees.isEmpty() ? 1.0 : 1.0 / trees.size();
        int best = 0;
        for (int c = 0; c < k; c++) {
            avg[c] *= inv;
            if (avg[c] > avg[best]) {
                best = c;
            }
        }
        return new Prediction(classes.get(best), avg[best] * 100.0, avg);
    }

    public String predict(double[] row) {
        return predictWithConfidence(row).label();
    }

    public List<String> getClasses() {
        return classes;
    }

    public record Prediction(String label, double confidencePercent, double[] probabilities) {}

    private double[] eval(Node node, double[] row) {
        Node curr = node;
        while (curr != null && curr.feature != -1) {
            curr = row[curr.feature] <= curr.threshold ? curr.left : curr.right;
        }
        return curr != null ? curr.probs : new double[classes.size()];
    }

    private Node build(double[][] x, int[] y, int[] indices, int depth, int maxFeatures, Random rng) {
        int k = classes.size();
        int n = indices.length;
        int[] counts = new int[k];
        for (int idx : indices) {
            counts[y[idx]]++;
        }

        Node node = new Node();
        node.probs = new double[k];
        int nonZero = 0;
        for (int c = 0; c < k; c++) {
            node.probs[c] = (double) counts[c] / n;
            if (counts[c] > 0) {
                nonZero++;
            }
        }

        if (depth >= maxDepth || n < minSamplesSplit || nonZero <= 1) {
            return node;
        }

        double parentGini = gini(counts, n);
        int totalFeatures = x[0].length;
        int[] features = sampleFeatures(totalFeatures, maxFeatures, rng);

        int bestFeat = -1;
        double bestThresh = 0.0;
        double bestGain = 1e-12;
        int bestPos = -1;
        int[] bestSorted = null;

        for (int f : features) {
            Integer[] sorted = new Integer[n];
            for (int i = 0; i < n; i++) {
                sorted[i] = indices[i];
            }
            Arrays.sort(sorted, (a, b) -> Double.compare(x[a][f], x[b][f]));

            int[] leftCounts = new int[k];
            int[] rightCounts = Arrays.copyOf(counts, k);
            for (int i = 0; i < n - 1; i++) {
                int idx = sorted[i];
                int cls = y[idx];
                leftCounts[cls]++;
                rightCounts[cls]--;

                int nextIdx = sorted[i + 1];
                if (x[idx][f] == x[nextIdx][f]) {
                    continue;
                }

                int leftN = i + 1;
                int rightN = n - leftN;
                double weightedGini = ((double) leftN / n) * gini(leftCounts, leftN)
                        + ((double) rightN / n) * gini(rightCounts, rightN);
                double gain = parentGini - weightedGini;
                if (gain > bestGain) {
                    bestGain = gain;
                    bestFeat = f;
                    bestThresh = 0.5 * (x[idx][f] + x[nextIdx][f]);
                    bestPos = leftN;
                    bestSorted = new int[n];
                    for (int m = 0; m < n; m++) {
                        bestSorted[m] = sorted[m];
                    }
                }
            }
        }

        if (bestFeat == -1 || bestSorted == null) {
            return node;
        }

        node.feature = bestFeat;
        node.threshold = bestThresh;
        node.left = build(x, y, Arrays.copyOfRange(bestSorted, 0, bestPos), depth + 1, maxFeatures, rng);
        node.right = build(x, y, Arrays.copyOfRange(bestSorted, bestPos, n), depth + 1, maxFeatures, rng);
        return node;
    }

    private static double gini(int[] counts, int total) {
        if (total == 0) {
            return 0.0;
        }
        double sumSq = 0.0;
        double inv = 1.0 / total;
        for (int c : counts) {
            double p = c * inv;
            sumSq += p * p;
        }
        return 1.0 - sumSq;
    }

    private static int[] sampleFeatures(int total, int maxFeatures, Random rng) {
        int[] arr = new int[total];
        for (int i = 0; i < total; i++) {
            arr[i] = i;
        }
        for (int i = total - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = arr[i];
            arr[i] = arr[j];
            arr[j] = tmp;
        }
        return Arrays.copyOf(arr, Math.min(maxFeatures, total));
    }
}
