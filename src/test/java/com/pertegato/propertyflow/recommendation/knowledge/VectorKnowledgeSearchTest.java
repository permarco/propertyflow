package com.pertegato.propertyflow.recommendation.knowledge;

import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore;
import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore.Hit;
import com.pertegato.propertyflow.recommendation.service.Recommendation.Source;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VectorKnowledgeSearchTest {

    @Test
    void searchesWithMessageTextsOnly() {
        String context = """
                {"messages":[
                  {"id":"6f0c2c7e-1d7e-4f2b-9d55-0a8f2f4f0001","author":"TENANT","text":" Die Glühbirne in der Küche ist kaputt. ","sequence":1},
                  {"id":"6f0c2c7e-1d7e-4f2b-9d55-0a8f2f4f0002","author":"TENANT","text":"Seit gestern.","sequence":2}],
                 "questions":[{"id":"6f0c2c7e-1d7e-4f2b-9d55-0a8f2f4f0003","text":"Seit wann?","sequence":1}]}
                """;

        assertEquals("Die Glühbirne in der Küche ist kaputt.\nSeit gestern.", VectorKnowledgeSearch.queryText(context));
    }

    @Test
    void searchesWithOriginalAndRewriteAndKeepsTheCloserChunk() {
        List<List<String>> embedded = new ArrayList<>();
        TextEmbedding embedding = texts -> {
            embedded.add(texts);
            return texts.stream().map(text -> new float[] {text.contains("Leuchtmittel") ? 1f : 0f}).toList();
        };
        KnowledgeIndexStore store = new KnowledgeIndexStore(null) {
            @Override
            public List<Hit> nearest(float[] query, int limit) {
                // Die Umformulierung findet den Unterhalt-Abschnitt näher als das Original.
                return query[0] == 1f
                        ? List.of(hit("unterhalt.pdf", 0, 0.2))
                        : List.of(hit("elektrik.pdf", 1, 0.3), hit("heizung.pdf", 2, 0.35), hit("unterhalt.pdf", 0, 0.4));
            }
        };
        List<Source> sources = new VectorKnowledgeSearch(store, embedding, query -> "Leuchtmittel Küche").search("Die Glühbirne ist kaputt.");

        assertEquals(List.of(TextEmbedding.QUERY_PREFIX + "Die Glühbirne ist kaputt.", TextEmbedding.QUERY_PREFIX + "Leuchtmittel Küche"),
                embedded.getFirst());
        assertEquals(List.of("unterhalt (P)", "elektrik (P)", "heizung (P)"), sources.stream().map(Source::title).toList());
    }

    @Test
    void glossaryRankingIsFusedByRankNotByDistance() {
        TextEmbedding embedding = texts -> texts.stream()
                .map(text -> new float[] {text.endsWith("Leuchtmittel") ? 1f : 0f}).toList();
        KnowledgeIndexStore store = new KnowledgeIndexStore(null) {
            @Override
            public List<Hit> nearest(float[] query, int limit) {
                // Der Fachbegriff allein liegt überall weiter weg, findet den Unterhalt-Abschnitt aber auf Rang 1.
                return query[0] == 1f
                        ? List.of(hit("unterhalt.pdf", 0, 0.8), hit("elektrik.pdf", 1, 0.85))
                        : List.of(hit("elektrik.pdf", 1, 0.3), hit("heizung.pdf", 2, 0.35), hit("unterhalt.pdf", 0, 0.5));
            }
        };
        KnowledgeGlossary glossary = KnowledgeGlossary.read(VectorKnowledgeSearchTest.class.getResourceAsStream("/knowledge/glossar.json"));
        List<Source> sources = new VectorKnowledgeSearch(store, embedding, null, glossary).search("Die Pfunzle ist kaputt.");

        assertEquals(List.of("elektrik (P)", "unterhalt (P)", "heizung (P)"), sources.stream().map(Source::title).toList());
    }

    @Test
    void failingRewriteFallsBackToTheOriginalQuery() {
        List<List<String>> embedded = new ArrayList<>();
        TextEmbedding embedding = texts -> {
            embedded.add(texts);
            return texts.stream().map(text -> new float[] {0f}).toList();
        };
        KnowledgeIndexStore store = new KnowledgeIndexStore(null) {
            @Override
            public List<Hit> nearest(float[] query, int limit) {
                return List.of(hit("elektrik.pdf", 1, 0.3));
            }
        };
        List<Source> sources = new VectorKnowledgeSearch(store, embedding, query -> {
            throw new IllegalStateException("MODEL_UNAVAILABLE");
        }).search("Die Glühbirne ist kaputt.");

        assertEquals(1, embedded.getFirst().size());
        assertEquals(1, sources.size());
    }

    private static Hit hit(String file, int chunk, double distance) {
        return new Hit(file, "a".repeat(64), file.replace(".pdf", ""), "P", chunk, null, "Text " + file, distance);
    }

    @Test
    void fallsBackToRawContextAndLimitsLength() {
        assertEquals("kein JSON", VectorKnowledgeSearch.queryText("  kein JSON "));
        assertEquals(2_000, VectorKnowledgeSearch.queryText("x".repeat(5_000)).length());
    }
}
