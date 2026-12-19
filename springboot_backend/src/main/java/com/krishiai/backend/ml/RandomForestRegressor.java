package com.krishiai.backend.ml;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pure-Java Random Forest Regressor (bootstrap aggregation over CART regression trees).
 */
public class RandomForestRegressor {

    private final List<DecisionTreeRegressor> trees = new ArrayList<>();
    private final int nEstimators;
    private final int maxDepth;
    private final int minSamplesSplit;

    public RandomForestRegressor(int nEstimators, int maxDepth, int minSamplesSplit) {
        this.nEstimators = nEstimators;
        this.maxDepth = maxDepth;
        this.minSamplesSplit = minSamplesSplit;
    }

    public void fit(double[][] x, double[] y, long seed) {
        trees.clear();
        int n = x.length;
        int d = x[0].length;
        int maxFeatures = Math.max(1, (int) Math.round(Math.sqrt(d)));
        Random rng = new Random(seed);

        for (int t = 0; t < nEstimators; t++) {
            double[][] bx = new double[n][];
            double[] by = new double[n];
            for (int i = 0; i < n; i++) {
                int idx = rng.nextInt(n);
                bx[i] = x[idx];
                by[i] = y[idx];
            }
            DecisionTreeRegressor tree = new DecisionTreeRegressor(maxDepth, minSamplesSplit, maxFeatures);
            tree.fit(bx, by, new Random(rng.nextLong()));
            trees.add(tree);
        }
    }

    public double predict(double[] row) {
        if (trees.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (DecisionTreeRegressor tree : trees) {
            sum += tree.predict(row);
        }
        return sum / trees.size();
    }
}
