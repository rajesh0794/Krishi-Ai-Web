package com.krishiai.backend.crop;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import com.krishiai.backend.ml.RandomForestClassifierModel;
import com.krishiai.backend.ml.RbfSvmClassifierModel;
import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * High-accuracy crop recommendation engine backed by exact scikit-learn exported
 * RandomForest (field_crops) and RBF-SVC (vegetables, flowers) models.
 */
@Service
public class CropMlService {

    private static final Logger log = LoggerFactory.getLogger(CropMlService.class);

    public static final Map<String, Set<String>> CATEGORY_CROPS = Map.of(
            "field_crops", Set.of(
                    "rice", "maize", "chickpea", "kidneybeans", "pigeonpeas", "mothbeans",
                    "mungbean", "blackgram", "lentil", "pomegranate", "banana", "mango",
                    "grapes", "watermelon", "muskmelon", "apple", "orange", "papaya",
                    "coconut", "cotton", "jute", "coffee", "wheat", "sugarcane",
                    "barley", "tea", "tobacco"
            ),
            "vegetables", Set.of(
                    "tomato", "potato", "onion", "garlic", "carrot", "cabbage",
                    "broccoli", "cauliflower", "spinach", "lettuce", "cucumber",
                    "pumpkin", "radish", "beetroot", "okra", "capsicum",
                    "peas", "beans", "brinjal", "chilli"
            ),
            "flowers", Set.of(
                    "rose", "lily", "tulip", "orchid", "jasmine", "marigold",
                    "sunflower", "lavender", "petunia", "gerbera", "carnation",
                    "poppy", "dahlia", "zinnia", "chrysanthemum", "gladiolus",
                    "hollyhock", "hibiscus", "lotus", "daisy"
            )
    );

    public record AlternativeCrop(String crop, double confidence) {}

    public record CropPredictResponse(
            @JsonProperty("Prediction") String prediction,
            @JsonProperty("Confidence") Double confidence,
            @JsonProperty("Alternatives") List<AlternativeCrop> alternatives,
            @JsonProperty("AIInsight") String aiInsight,
            @JsonProperty("Category") String category,
            @JsonProperty("Source") String source
    ) {}

    public record AccuracyMetrics(
            String category,
            double accuracy,
            double precision,
            double recall,
            @JsonProperty("f1_score") double f1Score,
            @JsonProperty("total_samples") int totalSamples,
            int misclassified
    ) {}

    public record AccuracyResponse(
            @JsonProperty("overall_accuracy") double overallAccuracy,
            @JsonProperty("per_category") List<AccuracyMetrics> perCategory,
            @JsonProperty("total_samples") int totalSamples,
            @JsonProperty("evaluation_method") String evaluationMethod
    ) {}

    private final ObjectMapper mapper;
    private RandomForestClassifierModel fieldCropsModel;
    private final Map<String, RbfSvmClassifierModel> svmModels = new LinkedHashMap<>();

    public CropMlService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @PostConstruct
    public void loadModels() {
        try {
            var rfRes = new ClassPathResource("models/field_crops.rf.json.gz");
            if (rfRes.exists()) {
                try (var in = rfRes.getInputStream()) {
                    fieldCropsModel = RandomForestClassifierModel.loadGzipJson(in, mapper);
                }
            }
            for (String cat : List.of("vegetables", "flowers")) {
                var svcRes = new ClassPathResource("models/" + cat + ".svc.json.gz");
                if (svcRes.exists()) {
                    try (var in = svcRes.getInputStream()) {
                        svmModels.put(cat, RbfSvmClassifierModel.loadGzipJson(in, mapper));
                    }
                }
            }
            log.info("Loaded crop ML models: field_crops={}, svm={}", fieldCropsModel != null, svmModels.keySet());
        } catch (Exception ex) {
            log.error("Failed to load exported crop ML models: {}", ex.getMessage(), ex);
        }
    }

    public CropPredictResponse predict(String categoryRaw, double n, double p, double k,
                                       double temperature, double humidity, double ph, double rainfall) {
        String category = (categoryRaw == null || categoryRaw.isBlank())
                ? "field_crops"
                : categoryRaw.trim().toLowerCase(Locale.ROOT).replace(' ', '_');

        double[] features = engineerFeatures(n, p, k, temperature, humidity, ph, rainfall);
        List<String> classes;
        double[] probs;

        if ("field_crops".equals(category)) {
            if (fieldCropsModel == null) {
                throw new ServiceUnavailableException("Crop prediction model for 'field_crops' is unavailable.");
            }
            classes = fieldCropsModel.getClasses();
            probs = fieldCropsModel.predictProba(features);
        } else if (svmModels.containsKey(category)) {
            RbfSvmClassifierModel svm = svmModels.get(category);
            classes = svm.getClasses();
            probs = svm.predictProba(features);
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY",
                    "Unknown category '" + category + "'. Valid categories: field_crops, vegetables, flowers.");
        }

        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < probs.length; i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingDouble((Integer idx) -> probs[idx]).reversed());

        int topIdx = order.get(0);
        String topCrop = classes.get(topIdx);
        double confidence = round2(probs[topIdx] * 100.0);

        List<AlternativeCrop> alts = new ArrayList<>();
        for (int i = 1; i < Math.min(4, order.size()); i++) {
            int idx = order.get(i);
            alts.add(new AlternativeCrop(classes.get(idx), round2(probs[idx] * 100.0)));
        }

        return new CropPredictResponse(topCrop, confidence, alts, null, category, "ML");
    }

    public AccuracyResponse evaluateAccuracy(String categoryFilter) {
        List<String> catsToEval;
        if (categoryFilter != null && !categoryFilter.isBlank()) {
            String normalized = categoryFilter.trim().toLowerCase(Locale.ROOT);
            if (!CATEGORY_CROPS.containsKey(normalized)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY",
                        "Unknown category: " + categoryFilter);
            }
            catsToEval = List.of(normalized);
        } else {
            catsToEval = List.of("field_crops", "vegetables", "flowers");
        }

        ClassPathResource csv = new ClassPathResource("data/Crop_recommendation.csv");
        if (!csv.exists()) {
            throw new ServiceUnavailableException("Crop recommendation dataset is unavailable.");
        }

        List<CsvRow> rows = readDataset(csv);
        List<AccuracyMetrics> perCat = new ArrayList<>();
        int totalAll = 0;
        int correctAll = 0;

        for (String cat : catsToEval) {
            Set<String> allowed = CATEGORY_CROPS.get(cat);
            List<CsvRow> subset = rows.stream().filter(r -> allowed.contains(r.label())).toList();
            if (subset.isEmpty()) {
                continue;
            }

            Map<String, Integer> tp = new HashMap<>();
            Map<String, Integer> fp = new HashMap<>();
            Map<String, Integer> fn = new HashMap<>();
            Map<String, Integer> support = new HashMap<>();
            int correct = 0;

            for (CsvRow r : subset) {
                String pred = predict(cat, r.n(), r.p(), r.k(), r.temp(), r.humidity(), r.ph(), r.rainfall()).prediction();
                String actual = r.label();
                support.merge(actual, 1, Integer::sum);
                if (actual.equals(pred)) {
                    correct++;
                    tp.merge(actual, 1, Integer::sum);
                } else {
                    fp.merge(pred, 1, Integer::sum);
                    fn.merge(actual, 1, Integer::sum);
                }
            }

            int n = subset.size();
            double weightedPrec = 0.0;
            double weightedRec = 0.0;
            double weightedF1 = 0.0;
            for (var e : support.entrySet()) {
                String label = e.getKey();
                int sup = e.getValue();
                int tpi = tp.getOrDefault(label, 0);
                int fpi = fp.getOrDefault(label, 0);
                int fni = fn.getOrDefault(label, 0);
                double prec = (tpi + fpi) == 0 ? 0.0 : (double) tpi / (tpi + fpi);
                double rec = (tpi + fni) == 0 ? 0.0 : (double) tpi / (tpi + fni);
                double f1 = (prec + rec) == 0 ? 0.0 : (2.0 * prec * rec) / (prec + rec);
                double w = (double) sup / n;
                weightedPrec += w * prec;
                weightedRec += w * rec;
                weightedF1 += w * f1;
            }

            double acc = (double) correct / n;
            perCat.add(new AccuracyMetrics(
                    cat, round4(acc), round4(weightedPrec), round4(weightedRec), round4(weightedF1),
                    n, n - correct
            ));
            totalAll += n;
            correctAll += correct;
        }

        double overall = totalAll > 0 ? round4((double) correctAll / totalAll) : 0.0;
        return new AccuracyResponse(
                overall,
                perCat,
                totalAll,
                "In-sample dataset agreement; includes training data and is not independent accuracy."
        );
    }

    private List<CsvRow> readDataset(ClassPathResource csv) {
        List<CsvRow> list = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(csv.getInputStream(), StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null) {
                return list;
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 8) {
                    continue;
                }
                list.add(new CsvRow(
                        Double.parseDouble(parts[0].trim()),
                        Double.parseDouble(parts[1].trim()),
                        Double.parseDouble(parts[2].trim()),
                        Double.parseDouble(parts[3].trim()),
                        Double.parseDouble(parts[4].trim()),
                        Double.parseDouble(parts[5].trim()),
                        Double.parseDouble(parts[6].trim()),
                        parts[7].trim().toLowerCase(Locale.ROOT)
                ));
            }
        } catch (Exception ex) {
            throw new ServiceUnavailableException("Could not read crop dataset: " + ex.getMessage());
        }
        return list;
    }

    public static double[] engineerFeatures(double n, double p, double k, double temp, double humidity, double ph, double rainfall) {
        return new double[]{
                n, p, k, temp, humidity, ph, rainfall,
                n / (p + 1.0),
                n / (k + 1.0),
                n + p + k,
                temp * humidity / 100.0
        };
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private record CsvRow(double n, double p, double k, double temp, double humidity, double ph, double rainfall, String label) {}
}
