package com.krishiai.backend.ml;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

/**
 * Pure-Java Retrieval-Augmented Generation (RAG) retriever using TF-IDF (1,2)-grams,
 * English stop-word removal, smooth IDF weighting, and L2-normalized cosine similarity.
 */
@Service
public class RagKnowledgeBaseService {

    private static final Logger log = LoggerFactory.getLogger(RagKnowledgeBaseService.class);
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[a-z0-9]{2,}");
    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "but", "by", "for", "from", "has", "have",
            "he", "in", "is", "it", "its", "of", "on", "or", "that", "the", "to", "was", "were",
            "will", "with", "you", "your", "can", "do", "does", "how", "what", "when", "where",
            "which", "who", "why", "this", "these", "those", "they", "their", "them", "we", "our",
            "i", "me", "my", "if", "so", "not", "no", "about", "into", "than", "then", "there"
    );

    public record Chunk(String text, String source, String heading) {}
    public record SourceMatch(String source, String heading, double relevance) {}
    public record RetrievalResult(String context, List<SourceMatch> sources) {}

    private final List<Chunk> chunks = new ArrayList<>();
    private final Map<String, Double> idf = new HashMap<>();
    private final List<Map<String, Double>> docVectors = new ArrayList<>();

    @PostConstruct
    public void init() {
        try {
            loadKnowledgeBase();
            buildTfIdfIndex();
            log.info("RAG knowledge base initialized: {} chunks, {} vocabulary terms", chunks.size(), idf.size());
        } catch (Exception ex) {
            log.warn("Failed to initialize RAG knowledge base: {}", ex.getMessage());
        }
    }

    private void loadKnowledgeBase() throws IOException {
        chunks.clear();
        var resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:knowledge_base/*.md");
        Arrays.sort(resources, Comparator.comparing(r -> r.getFilename() == null ? "" : r.getFilename()));

        for (Resource res : resources) {
            String filename = res.getFilename();
            if (filename == null) {
                continue;
            }
            String sourceName = filename.endsWith(".md") ? filename.substring(0, filename.length() - 3) : filename;
            String content = new String(res.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String[] sections = content.split("\n## ");
            for (String section : sections) {
                String trimmed = section.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String[] lines = trimmed.split("\r?\n", -1);
                String heading = lines[0].replace("## ", "").replace("# ", "").trim();
                String body = lines.length > 1
                        ? String.join("\n", Arrays.copyOfRange(lines, 1, lines.length)).trim()
                        : "";
                if (!body.isEmpty()) {
                    String text = heading.isEmpty() ? body : heading + "\n" + body;
                    chunks.add(new Chunk(text, sourceName, heading));
                }
            }
        }
    }

    private void buildTfIdfIndex() {
        idf.clear();
        docVectors.clear();
        if (chunks.isEmpty()) {
            return;
        }

        int nDocs = chunks.size();
        Map<String, Integer> df = new HashMap<>();
        List<Map<String, Integer>> termFreqs = new ArrayList<>(nDocs);

        for (Chunk chunk : chunks) {
            List<String> terms = extractNgrams(chunk.text());
            Map<String, Integer> tf = new HashMap<>();
            Set<String> seen = new HashSet<>();
            for (String term : terms) {
                tf.merge(term, 1, Integer::sum);
                if (seen.add(term)) {
                    df.merge(term, 1, Integer::sum);
                }
            }
            termFreqs.add(tf);
        }

        // Smooth IDF matching scikit-learn TfidfVectorizer: log((1 + N) / (1 + df)) + 1
        for (var entry : df.entrySet()) {
            double weight = Math.log((1.0 + nDocs) / (1.0 + entry.getValue())) + 1.0;
            idf.put(entry.getKey(), weight);
        }

        for (Map<String, Integer> tf : termFreqs) {
            docVectors.add(toNormalizedVector(tf));
        }
    }

    public RetrievalResult retrieve(String query, int topK) {
        if (chunks.isEmpty() || query == null || query.isBlank()) {
            return new RetrievalResult("", List.of());
        }
        List<String> terms = extractNgrams(query);
        if (terms.isEmpty()) {
            return new RetrievalResult("", List.of());
        }
        Map<String, Integer> qtf = new HashMap<>();
        for (String term : terms) {
            qtf.merge(term, 1, Integer::sum);
        }
        Map<String, Double> qVec = toNormalizedVector(qtf);
        if (qVec.isEmpty()) {
            return new RetrievalResult("", List.of());
        }

        List<ScoredChunk> scored = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            double sim = cosine(qVec, docVectors.get(i));
            if (sim > 0.05) {
                scored.add(new ScoredChunk(chunks.get(i), sim));
            }
        }
        scored.sort(Comparator.comparingDouble(ScoredChunk::similarity).reversed());

        List<ScoredChunk> top = scored.stream().limit(topK).toList();
        String combined = top.stream().map(sc -> sc.chunk().text()).collect(Collectors.joining("\n\n---\n\n"));
        List<SourceMatch> sources = top.stream()
                .map(sc -> new SourceMatch(sc.chunk().source(), sc.chunk().heading(),
                        Math.round(sc.similarity() * 1000.0) / 1000.0))
                .toList();
        return new RetrievalResult(combined, sources);
    }

    private Map<String, Double> toNormalizedVector(Map<String, Integer> tf) {
        Map<String, Double> vec = new LinkedHashMap<>();
        double normSq = 0.0;
        for (var entry : tf.entrySet()) {
            Double w = idf.get(entry.getKey());
            if (w != null) {
                double val = entry.getValue() * w;
                vec.put(entry.getKey(), val);
                normSq += val * val;
            }
        }
        if (normSq == 0.0) {
            return Map.of();
        }
        double invNorm = 1.0 / Math.sqrt(normSq);
        for (var entry : vec.entrySet()) {
            entry.setValue(entry.getValue() * invNorm);
        }
        return vec;
    }

    private static double cosine(Map<String, Double> a, Map<String, Double> b) {
        double dot = 0.0;
        Map<String, Double> smaller = a.size() <= b.size() ? a : b;
        Map<String, Double> larger = a.size() <= b.size() ? b : a;
        for (var entry : smaller.entrySet()) {
            Double other = larger.get(entry.getKey());
            if (other != null) {
                dot += entry.getValue() * other;
            }
        }
        return dot;
    }

    private static List<String> extractNgrams(String text) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String tok = matcher.group();
            if (!STOP_WORDS.contains(tok)) {
                tokens.add(tok);
            }
        }
        List<String> ngrams = new ArrayList<>(tokens);
        for (int i = 0; i < tokens.size() - 1; i++) {
            ngrams.add(tokens.get(i) + " " + tokens.get(i + 1));
        }
        return ngrams;
    }

    private record ScoredChunk(Chunk chunk, double similarity) {}
}
