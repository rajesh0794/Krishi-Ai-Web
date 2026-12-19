package com.krishiai.backend.ml;

import java.util.Arrays;
import java.util.Random;

/**
 * Pure-Java CART Decision Tree Regressor (MSE variance reduction splitting).
 * Used natively for commodity WPI price regression and as base learner in RandomForestRegressor.
 */
public class DecisionTreeRegressor {

    private static final class Node {
        int feature = -1;
        double threshold;
        double value;
        Node left;
        Node right;
    }

    private final int maxDepth;
    private final int minSamplesSplit;
    private final int maxFeatures;
    private Node root;

    public DecisionTreeRegressor(int maxDepth, int minSamplesSplit, int maxFeatures) {
        this.maxDepth = maxDepth;
        this.minSamplesSplit = Math.max(2, minSamplesSplit);
        this.maxFeatures = maxFeatures;
    }

    public DecisionTreeRegressor(int maxDepth) {
        this(maxDepth, 2, -1);
    }

    public void fit(double[][] x, double[] y, Random rng) {
        int[] indices = new int[x.length];
        for (int i = 0; i < x.length; i++) {
            indices[i] = i;
        }
        this.root = build(x, y, indices, 0, rng);
    }

    public void fit(double[][] x, double[] y) {
        fit(x, y, new Random(42));
    }

    public double predict(double[] row) {
        Node curr = root;
        while (curr != null && curr.feature != -1) {
            curr = row[curr.feature] <= curr.threshold ? curr.left : curr.right;
        }
        return curr != null ? curr.value : 0.0;
    }

    private Node build(double[][] x, double[] y, int[] indices, int depth, Random rng) {
        Node node = new Node();
        int n = indices.length;
        double sum = 0.0;
        for (int idx : indices) {
            sum += y[idx];
        }
        node.value = n > 0 ? sum / n : 0.0;

        if (depth >= maxDepth || n < minSamplesSplit || isPure(y, indices)) {
            return node;
        }

        int totalFeatures = x[0].length;
        int[] featureOrder = chooseFeatures(totalFeatures, rng);
        double totalSqSum = 0.0;
        for (int idx : indices) {
            totalSqSum += y[idx] * y[idx];
        }
        double parentError = totalSqSum - (sum * sum) / n;

        int bestFeature = -1;
        double bestThreshold = 0.0;
        double bestGain = 1e-12;
        int bestSplitPos = -1;
        int[] bestSorted = null;

        for (int f : featureOrder) {
            Integer[] sortedObj = new Integer[n];
            for (int i = 0; i < n; i++) {
                sortedObj[i] = indices[i];
            }
            Arrays.sort(sortedObj, (a, b) -> Double.compare(x[a][f], x[b][f]));

            double leftSum = 0.0;
            double leftSq = 0.0;
            for (int i = 0; i < n - 1; i++) {
                int idx = sortedObj[i];
                double val = y[idx];
                leftSum += val;
                leftSq += val * val;

                int nextIdx = sortedObj[i + 1];
                if (x[idx][f] == x[nextIdx][f]) {
                    continue;
                }

                int leftCount = i + 1;
                int rightCount = n - leftCount;
                double rightSum = sum - leftSum;
                double rightSq = totalSqSum - leftSq;
                double leftErr = leftSq - (leftSum * leftSum) / leftCount;
                double rightErr = rightSq - (rightSum * rightSum) / rightCount;
                double gain = parentError - (leftErr + rightErr);

                if (gain > bestGain) {
                    bestGain = gain;
                    bestFeature = f;
                    bestThreshold = 0.5 * (x[idx][f] + x[nextIdx][f]);
                    bestSplitPos = leftCount;
                    bestSorted = new int[n];
                    for (int k = 0; k < n; k++) {
                        bestSorted[k] = sortedObj[k];
                    }
                }
            }
        }

        if (bestFeature == -1 || bestSorted == null) {
            return node;
        }

        node.feature = bestFeature;
        node.threshold = bestThreshold;
        node.left = build(x, y, Arrays.copyOfRange(bestSorted, 0, bestSplitPos), depth + 1, rng);
        node.right = build(x, y, Arrays.copyOfRange(bestSorted, bestSplitPos, n), depth + 1, rng);
        return node;
    }

    private int[] chooseFeatures(int totalFeatures, Random rng) {
        int[] all = new int[totalFeatures];
        for (int i = 0; i < totalFeatures; i++) {
            all[i] = i;
        }
        if (maxFeatures <= 0 || maxFeatures >= totalFeatures) {
            return all;
        }
        for (int i = totalFeatures - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = all[i];
            all[i] = all[j];
            all[j] = tmp;
        }
        return Arrays.copyOf(all, maxFeatures);
    }

    private boolean isPure(double[] y, int[] indices) {
        double first = y[indices[0]];
        for (int i = 1; i < indices.length; i++) {
            if (Math.abs(y[indices[i]] - first) > 1e-12) {
                return false;
            }
        }
        return true;
    }
}
