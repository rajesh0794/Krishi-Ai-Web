package com.krishiai.backend.prices;

import com.krishiai.backend.ml.DecisionTreeRegressor;
import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * Pure-Java commodity price forecasting engine using CART DecisionTreeRegressor models
 * trained on the 23 historical commodity WPI & rainfall CSV datasets.
 */
@Service
public class PriceForecastEngine {

    private static final Logger log = LoggerFactory.getLogger(PriceForecastEngine.class);
    private static final double[] ANNUAL_RAINFALL = {29, 21, 37.5, 30.7, 52.6, 150, 299, 251.7, 179.2, 70.5, 39.8, 10.9};
    private static final DateTimeFormatter MON_YR = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);

    private static final Map<String, String> COMMODITY_FILES = new LinkedHashMap<>();
    private static final Map<String, Double> BASE = new LinkedHashMap<>();
    private static final Map<String, String[]> CROP_META = new LinkedHashMap<>();

    static {
        COMMODITY_FILES.put("arhar", "Arhar.csv");
        COMMODITY_FILES.put("bajra", "Bajra.csv");
        COMMODITY_FILES.put("barley", "Barley.csv");
        COMMODITY_FILES.put("copra", "Copra.csv");
        COMMODITY_FILES.put("cotton", "Cotton.csv");
        COMMODITY_FILES.put("sesamum", "Sesamum.csv");
        COMMODITY_FILES.put("gram", "Gram.csv");
        COMMODITY_FILES.put("groundnut", "Groundnut.csv");
        COMMODITY_FILES.put("jowar", "Jowar.csv");
        COMMODITY_FILES.put("maize", "Maize.csv");
        COMMODITY_FILES.put("masoor", "Masoor.csv");
        COMMODITY_FILES.put("moong", "Moong.csv");
        COMMODITY_FILES.put("niger", "Niger.csv");
        COMMODITY_FILES.put("paddy", "Paddy.csv");
        COMMODITY_FILES.put("ragi", "Ragi.csv");
        COMMODITY_FILES.put("rape", "Rape.csv");
        COMMODITY_FILES.put("jute", "Jute.csv");
        COMMODITY_FILES.put("safflower", "Safflower.csv");
        COMMODITY_FILES.put("soyabean", "Soyabean.csv");
        COMMODITY_FILES.put("sugarcane", "Sugarcane.csv");
        COMMODITY_FILES.put("sunflower", "Sunflower.csv");
        COMMODITY_FILES.put("urad", "Urad.csv");
        COMMODITY_FILES.put("wheat", "Wheat.csv");

        BASE.put("Paddy", 1245.5); BASE.put("Arhar", 3200.0); BASE.put("Bajra", 1175.0); BASE.put("Barley", 980.0);
        BASE.put("Copra", 5100.0); BASE.put("Cotton", 3600.0); BASE.put("Sesamum", 4200.0); BASE.put("Gram", 2800.0);
        BASE.put("Groundnut", 3700.0); BASE.put("Jowar", 1520.0); BASE.put("Maize", 1175.0); BASE.put("Masoor", 2800.0);
        BASE.put("Moong", 3500.0); BASE.put("Niger", 3500.0); BASE.put("Ragi", 1500.0); BASE.put("Rape", 2500.0);
        BASE.put("Jute", 1675.0); BASE.put("Safflower", 2500.0); BASE.put("Soyabean", 2200.0); BASE.put("Sugarcane", 2250.0);
        BASE.put("Sunflower", 3700.0); BASE.put("Urad", 4300.0); BASE.put("Wheat", 1350.0);

        CROP_META.put("wheat", new String[]{"../assets/crops/wheat.png", "U.P., Punjab, Haryana, Rajasthan, M.P., Bihar", "rabi", "Sri Lanka, United Arab Emirates, Taiwan"});
        CROP_META.put("paddy", new String[]{"../assets/crops/paddy.png", "W.B., U.P., Andhra Pradesh, Punjab, T.N.", "kharif", "Bangladesh, Saudi Arabia, Iran"});
        CROP_META.put("barley", new String[]{"../assets/crops/barley.png", "Rajasthan, Uttar Pradesh, Madhya Pradesh, Haryana, Punjab", "rabi", "Oman, UK, Qatar, USA"});
        CROP_META.put("maize", new String[]{"../assets/crops/maize.png", "Karnataka, Andhra Pradesh, Tamil Nadu, Rajasthan, Maharashtra", "kharif", "Hong Kong, United Arab Emirates, France"});
        CROP_META.put("bajra", new String[]{"../assets/crops/bajra.png", "Rajasthan, Maharashtra, Haryana, Uttar Pradesh, Gujarat", "kharif", "Oman, Saudi Arabia, Israel, Japan"});
        CROP_META.put("copra", new String[]{"../assets/crops/copra.png", "Kerala, Tamil Nadu, Karnataka, Andhra Pradesh, Orissa, West Bengal", "rabi", "Vietnam, Bangladesh, Iran, Malaysia"});
        CROP_META.put("cotton", new String[]{"../assets/crops/cotton.png", "Punjab, Haryana, Maharashtra, Tamil Nadu, Madhya Pradesh, Gujarat", "kharif", "China, Bangladesh, Egypt"});
        CROP_META.put("masoor", new String[]{"../assets/crops/masoor.png", "Uttar Pradesh, Madhya Pradesh, Bihar, West Bengal, Rajasthan", "rabi", "Pakistan, Cyprus, United Arab Emirates"});
        CROP_META.put("gram", new String[]{"../assets/crops/gram.png", "Madhya Pradesh, Maharashtra, Rajasthan, Uttar Pradesh, Andhra Pradesh, Karnataka", "rabi", "Vietnam, Spain, Myanmar"});
        CROP_META.put("groundnut", new String[]{"../assets/crops/groundnut.png", "Andhra Pradesh, Gujarat, Tamil Nadu, Karnataka, Maharashtra", "kharif", "Indonesia, Jordan, Iraq"});
        CROP_META.put("arhar", new String[]{"../assets/crops/arhar.png", "Maharashtra, Karnataka, Madhya Pradesh, Andhra Pradesh", "kharif", "United Arab Emirates, USA"});
        CROP_META.put("sesamum", new String[]{"../assets/crops/sesamum.png", "Maharashtra, Rajasthan, West Bengal, Andhra Pradesh, Gujarat", "rabi", "Iraq, South Africa, USA, Netherlands"});
        CROP_META.put("jowar", new String[]{"../assets/crops/jowar.png", "Maharashtra, Karnataka, Andhra Pradesh, Madhya Pradesh, Gujarat", "kharif", "Toronto, Sydney, New York"});
        CROP_META.put("moong", new String[]{"../assets/crops/moong.png", "Rajasthan, Maharashtra, Andhra Pradesh", "rabi", "Qatar, United States, Canada"});
        CROP_META.put("niger", new String[]{"../assets/crops/niger.png", "Andhra Pradesh, Assam, Chhattisgarh, Gujarat, Jharkhand", "kharif", "USA, Argentina, Belgium"});
        CROP_META.put("rape", new String[]{"../assets/crops/rape.png", "Rajasthan, Uttar Pradesh, Haryana, Madhya Pradesh, Gujarat", "rabi", "Vietnam, Malaysia, Taiwan"});
        CROP_META.put("jute", new String[]{"../assets/crops/jute.png", "West Bengal, Assam, Orissa, Bihar, Uttar Pradesh", "kharif", "Jordan, United Arab Emirates, Taiwan"});
        CROP_META.put("safflower", new String[]{"../assets/crops/safflower.png", "Maharashtra, Karnataka, Andhra Pradesh, Madhya Pradesh, Orissa", "kharif", "Philippines, Taiwan, Portugal"});
        CROP_META.put("soyabean", new String[]{"../assets/crops/soyabean.png", "Madhya Pradesh, Maharashtra, Rajasthan", "kharif", "Spain, Thailand, Singapore"});
        CROP_META.put("urad", new String[]{"../assets/crops/urad.png", "Andhra Pradesh, Maharashtra, Madhya Pradesh, Tamil Nadu", "rabi", "United States, Canada, United Arab Emirates"});
        CROP_META.put("ragi", new String[]{"../assets/crops/ragi.png", "Maharashtra, Tamil Nadu, Uttarakhand", "kharif", "United Arab Emirates, New Zealand, Bahrain"});
        CROP_META.put("sunflower", new String[]{"../assets/crops/sunflower.png", "Karnataka, Andhra Pradesh, Maharashtra, Bihar, Orissa", "rabi", "Philippines, United States, Bangladesh"});
        CROP_META.put("sugarcane", new String[]{"../assets/crops/sugarcane.png", "Uttar Pradesh, Maharashtra, Tamil Nadu, Karnataka, Andhra Pradesh", "kharif", "Kenya, United Arab Emirates, United Kingdom"});
    }

    private final List<CommodityModel> models = new ArrayList<>();

    @PostConstruct
    public void init() {
        for (var entry : COMMODITY_FILES.entrySet()) {
            try {
                models.add(loadCommodityModel(entry.getValue()));
            } catch (Exception ex) {
                log.warn("Could not load price CSV {}: {}", entry.getValue(), ex.getMessage());
            }
        }
        log.info("Loaded {} CART price forecast models", models.size());
    }

    public List<String> listCommodities() {
        return COMMODITY_FILES.keySet().stream().sorted().toList();
    }

    public Map<String, Object> getOverview() {
        List<List<Object>> gainers = topFive(true);
        List<List<Object>> losers = topFive(false);
        List<List<Object>> sixMonths = sixMonthsForecast();
        List<String> names = new ArrayList<>(COMMODITY_FILES.keySet());
        List<List<String>> chunks = new ArrayList<>();
        for (int i = 0; i < names.size(); i += 8) {
            chunks.add(names.subList(i, Math.min(i + 8, names.size())));
        }
        return Map.of(
                "top_gainers", gainers,
                "top_losers", losers,
                "six_months_forecast", sixMonths,
                "commodities", names,
                "chunks", chunks
        );
    }

    public Map<String, Object> getCommodityDetail(String cropNameRaw) {
        if (models.isEmpty()) {
            return Map.of("error", "No commodity models available");
        }
        String name = (cropNameRaw == null || cropNameRaw.isBlank()) ? "wheat" : cropNameRaw.trim().toLowerCase(Locale.ROOT);
        CommodityModel target = models.stream()
                .filter(m -> m.cropName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(models.get(0));

        LocalDate now = LocalDate.now();
        int m = now.getMonthValue();
        int y = now.getYear();

        List<List<Object>> forecast = forecastHelper(target, m, y);
        double curWpi = target.predict(m, y, ANNUAL_RAINFALL[m - 1]);
        double currentPrice = round2((curWpi * BASE.getOrDefault(capitalize(name), 1000.0)) / 100.0);

        List<Object> maxVal = forecast.stream().max(Comparator.comparingDouble(row -> ((Number) row.get(1)).doubleValue())).orElse(forecast.get(0));
        List<Object> minVal = forecast.stream().min(Comparator.comparingDouble(row -> ((Number) row.get(1)).doubleValue())).orElse(forecast.get(0));

        List<List<Object>> prevCrop = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            int pm = m - i;
            int py = y;
            if (pm < 1) {
                pm += 12;
                py -= 1;
            }
            double val = target.predict(pm, Math.max(2013, py), ANNUAL_RAINFALL[pm - 1]);
            String label = LocalDate.of(py, pm, 1).format(MON_YR);
            prevCrop.add(List.of(label, round2((val * BASE.getOrDefault(capitalize(name), 1000.0)) / 100.0)));
        }
        java.util.Collections.reverse(prevCrop);

        String[] meta = CROP_META.getOrDefault(name, new String[]{"", "", "", ""});
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", name);
        out.put("max_crop", maxVal);
        out.put("min_crop", minVal);
        out.put("forecast_values", forecast);
        out.put("forecast_x", forecast.stream().map(r -> String.valueOf(r.get(0))).toList());
        out.put("forecast_y", forecast.stream().map(r -> ((Number) r.get(1)).doubleValue()).toList());
        out.put("previous_values", prevCrop);
        out.put("previous_x", prevCrop.stream().map(r -> String.valueOf(r.get(0))).toList());
        out.put("previous_y", prevCrop.stream().map(r -> ((Number) r.get(1)).doubleValue()).toList());
        out.put("current_price", currentPrice);
        out.put("image_url", meta[0]);
        out.put("prime_loc", meta[1]);
        out.put("type_c", meta[2]);
        out.put("export", meta[3]);
        return out;
    }

    private List<List<Object>> topFive(boolean reverse) {
        LocalDate now = LocalDate.now();
        int m = now.getMonthValue();
        int y = now.getYear();
        int pm = m == 1 ? 12 : m - 1;
        int py = m == 1 ? y - 1 : y;
        double curRain = ANNUAL_RAINFALL[m - 1];
        double prevRain = ANNUAL_RAINFALL[pm - 1];

        record Entry(double pct, int idx, double curPred) {}
        List<Entry> changes = new ArrayList<>();
        for (int i = 0; i < models.size(); i++) {
            CommodityModel c = models.get(i);
            double cur = c.predict(m, y, curRain);
            double prev = c.predict(pm, py, prevRain);
            double pct = prev == 0 ? 0.0 : ((cur - prev) * 100.0) / prev;
            changes.add(new Entry(pct, i, cur));
        }
        Comparator<Entry> cmp = Comparator.comparingDouble(Entry::pct);
        if (reverse) cmp = cmp.reversed();
        changes.sort(cmp);

        List<List<Object>> out = new ArrayList<>();
        for (int j = 0; j < Math.min(5, changes.size()); j++) {
            Entry e = changes.get(j);
            String cname = models.get(e.idx()).cropName();
            double price = round2((e.curPred() * BASE.getOrDefault(cname, 1000.0)) / 100.0);
            out.add(List.of(cname, price, round2(e.pct())));
        }
        return out;
    }

    private List<List<Object>> sixMonthsForecast() {
        LocalDate now = LocalDate.now();
        int m = now.getMonthValue();
        int y = now.getYear();
        List<List<MonthlyTuple>> monthData = new ArrayList<>();
        for (int k = 0; k < 6; k++) monthData.add(new ArrayList<>());

        for (CommodityModel c : models) {
            List<List<Object>> f = forecastHelper(c, m, y);
            for (int k = 0; k < 6 && k < f.size(); k++) {
                String label = String.valueOf(f.get(k).get(0));
                double price = ((Number) f.get(k).get(1)).doubleValue();
                double chg = ((Number) f.get(k).get(2)).doubleValue();
                monthData.get(k).add(new MonthlyTuple(price, chg, c.cropName(), label));
            }
        }
        List<List<Object>> out = new ArrayList<>();
        for (var md : monthData) {
            md.sort(Comparator.comparingDouble(MonthlyTuple::price));
            if (!md.isEmpty()) {
                var lo = md.get(0);
                var hi = md.get(md.size() - 1);
                out.add(List.of(lo.month(), hi.crop(), hi.change(), hi.price(), lo.crop(), lo.change(), lo.price()));
            }
        }
        return out;
    }

    private List<List<Object>> forecastHelper(CommodityModel c, int currentMonth, int currentYear) {
        double curWpi = c.predict(currentMonth, currentYear, ANNUAL_RAINFALL[currentMonth - 1]);
        List<List<Object>> rows = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            int m = currentMonth + i;
            int y = currentYear;
            if (m > 12) {
                m -= 12;
                y += 1;
            }
            double wpi = c.predict(m, y, ANNUAL_RAINFALL[m - 1]);
            double chg = curWpi == 0 ? 0.0 : ((wpi - curWpi) * 100.0) / curWpi;
            String label = LocalDate.of(y, m, 1).format(MON_YR);
            double price = round2((wpi * BASE.getOrDefault(c.cropName(), 1000.0)) / 100.0);
            rows.add(List.of(label, price, round2(chg)));
        }
        return rows;
    }

    private CommodityModel loadCommodityModel(String csvName) throws Exception {
        var res = new ClassPathResource("data/crops/" + csvName);
        List<double[]> xList = new ArrayList<>();
        List<Double> yList = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
            br.readLine();
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] p = line.split(",");
                if (p.length < 4) continue;
                xList.add(new double[]{Double.parseDouble(p[0].trim()), Double.parseDouble(p[1].trim()), Double.parseDouble(p[2].trim())});
                yList.add(Double.parseDouble(p[3].trim()));
            }
        }
        double[][] x = xList.toArray(new double[0][]);
        double[] y = yList.stream().mapToDouble(Double::doubleValue).toArray();
        DecisionTreeRegressor tree = new DecisionTreeRegressor(10);
        tree.fit(x, y);
        return new CommodityModel(csvName.split("\\.")[0], x, y, tree);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    private record MonthlyTuple(double price, double change, String crop, String month) {}

    private record CommodityModel(String cropName, double[][] x, double[] y, DecisionTreeRegressor tree) {
        double predict(int month, int year, double rainfall) {
            if (year >= 2019) {
                return tree.predict(new double[]{month, year, rainfall});
            }
            for (int i = 0; i < x.length; i++) {
                if ((int) x[i][0] == month && (int) x[i][1] == year) {
                    return y[i];
                }
            }
            return tree.predict(new double[]{month, year, rainfall});
        }
    }
}
