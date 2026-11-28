package com.pertegato.propertyflow.recommendation.knowledge;

import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore;
import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore.Hit;
import com.pertegato.propertyflow.recommendation.service.KnowledgeSearch;
import com.pertegato.propertyflow.recommendation.service.Recommendation.Source;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Semantische Suche im freigegebenen Wissen (ADR-007, Konfiguration V2 des Retrieval-Spikes).
 *
 * <p>Gesucht wird mit dem öffentlichen Gesprächstext. Das Anfrage-Embedding wird nur für die
 * Suche berechnet und weder gespeichert noch geloggt. Pro Dokument zählt nur der beste Abschnitt.
 *
 * <p>Optional formuliert ein {@code rewriter} die Anfrage in Fachsprache um (Variante A des Spikes);
 * dann wird mit Original und Umformulierung gesucht und je Abschnitt zählt der nähere Treffer.
 * Optional bildet ein {@link KnowledgeGlossary} eine eigene Anfrage aus Fachbegriffen; deren Rangliste wird
 * per Reciprocal Rank Fusion dazugenommen.
 */
public final class VectorKnowledgeSearch implements KnowledgeSearch {

    static final int DOCUMENTS = 5;
    private static final int CANDIDATE_CHUNKS = 50;
    private static final int RRF_CONSTANT = 60;
    private static final int MAXIMUM_QUERY_LENGTH = 2_000;
    private static final int VERSION_LENGTH = 12;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final KnowledgeIndexStore store;
    private final TextEmbedding embedding;
    private final UnaryOperator<String> rewriter;
    private final KnowledgeGlossary glossary;

    public VectorKnowledgeSearch(KnowledgeIndexStore store, TextEmbedding embedding) {
        this(store, embedding, null, null);
    }

    public VectorKnowledgeSearch(KnowledgeIndexStore store, TextEmbedding embedding, UnaryOperator<String> rewriter) {
        this(store, embedding, rewriter, null);
    }

    public VectorKnowledgeSearch(KnowledgeIndexStore store, TextEmbedding embedding, UnaryOperator<String> rewriter,
            KnowledgeGlossary glossary) {
        this.store = store;
        this.embedding = embedding;
        this.rewriter = rewriter;
        this.glossary = glossary;
    }

    @Override
    public List<Source> search(String publicContext) {
        String query = queryText(publicContext);
        if (query.isBlank()) {
            return List.of();
        }
        List<String> sentences = new ArrayList<>(List.of(TextEmbedding.QUERY_PREFIX + query));
        String rewritten = rewrite(query);
        if (rewritten != null) {
            sentences.add(TextEmbedding.QUERY_PREFIX + rewritten);
        }
        String terms = glossary == null ? null : glossary.expand(query);
        List<String> texts = new ArrayList<>(sentences);
        if (terms != null) {
            texts.add(TextEmbedding.QUERY_PREFIX + terms);
        }
        List<float[]> vectors = embedding.embed(texts);
        List<Hit> ranking = closest(vectors.subList(0, sentences.size()));
        if (terms != null) {
            ranking = fuse(ranking, store.nearest(vectors.get(vectors.size() - 1), CANDIDATE_CHUNKS));
        }
        List<Source> sources = new ArrayList<>();
        Set<String> documents = new HashSet<>();
        for (Hit hit : ranking) {
            if (sources.size() < DOCUMENTS && documents.add(hit.fileName())) {
                String version = hit.sha256().substring(0, VERSION_LENGTH);
                sources.add(new Source(version + "-" + hit.chunkIndex(), "sha256:" + version,
                        hit.title() + " (" + hit.publisher() + ")",
                        hit.section() == null ? "Abschnitt " + (hit.chunkIndex() + 1) : hit.section(), hit.content()));
            }
        }
        return sources;
    }

    /**
     * Eine fehlgeschlagene oder leere Umformulierung lässt die Suche mit dem Original weiterlaufen.
     */
    private String rewrite(String query) {
        if (rewriter == null) {
            return null;
        }
        try {
            String rewritten = rewriter.apply(query);
            if (rewritten == null || rewritten.isBlank()) {
                return null;
            }
            String stripped = rewritten.strip();
            return stripped.length() > MAXIMUM_QUERY_LENGTH ? stripped.substring(0, MAXIMUM_QUERY_LENGTH) : stripped;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    /**
     * Original und Umformulierung sind ganze Sätze mit vergleichbaren Abständen: je Abschnitt zählt der nähere Treffer.
     */
    private List<Hit> closest(List<float[]> vectors) {
        if (vectors.size() == 1) {
            return store.nearest(vectors.get(0), CANDIDATE_CHUNKS);
        }
        Map<String, Hit> best = new LinkedHashMap<>();
        for (float[] vector : vectors) {
            for (Hit hit : store.nearest(vector, CANDIDATE_CHUNKS)) {
                best.merge(key(hit), hit, (current, candidate) -> candidate.distance() < current.distance() ? candidate : current);
            }
        }
        return best.values().stream().sorted(Comparator.comparingDouble(Hit::distance)).limit(CANDIDATE_CHUNKS).toList();
    }

    /**
     * Die Glossar-Anfrage besteht nur aus Fachbegriffen; ihre Abstände sind mit Sätzen nicht vergleichbar
     * (ein einzelnes Wort liegt immer weiter weg). Deshalb Reciprocal Rank Fusion über die Ränge.
     */
    private static List<Hit> fuse(List<Hit> first, List<Hit> second) {
        Map<String, Hit> hits = new LinkedHashMap<>();
        Map<String, Double> scores = new LinkedHashMap<>();
        for (List<Hit> ranking : List.of(first, second)) {
            for (int rank = 0; rank < ranking.size(); rank++) {
                Hit hit = ranking.get(rank);
                hits.putIfAbsent(key(hit), hit);
                scores.merge(key(hit), 1.0 / (RRF_CONSTANT + rank + 1), Double::sum);
            }
        }
        return scores.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(CANDIDATE_CHUNKS)
                .map(entry -> hits.get(entry.getKey()))
                .toList();
    }

    private static String key(Hit hit) {
        return hit.fileName() + "#" + hit.chunkIndex();
    }

    /**
     * Der Kontext ist das JSON der öffentlichen Konversation; für die Suche zählen nur die Nachrichtentexte.
     */
    static String queryText(String publicContext) {
        StringBuilder text = new StringBuilder();
        try {
            for (JsonNode message : JSON.readTree(publicContext).path("messages")) {
                String content = message.path("text").asString("");
                if (!content.isBlank()) {
                    text.append(content.strip()).append('\n');
                }
            }
        } catch (RuntimeException exception) {
            text.setLength(0);
        }
        String query = text.isEmpty() ? publicContext.strip() : text.toString().strip();
        return query.length() > MAXIMUM_QUERY_LENGTH ? query.substring(0, MAXIMUM_QUERY_LENGTH) : query;
    }
}
