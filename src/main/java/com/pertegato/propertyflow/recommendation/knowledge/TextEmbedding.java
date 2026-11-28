package com.pertegato.propertyflow.recommendation.knowledge;

import java.util.List;

/**
 * Kapselt den externen Embedding-Dienst, damit Suche und Indexierung ohne Modell testbar bleiben.
 */
public interface TextEmbedding {

    /**
     * Präfixe des Modells embeddinggemma; sie trennen Frage und Dokument messbar besser (Retrieval-Spike V2 gegenüber V3).
     */
    String QUERY_PREFIX = "task: search result | query: ";
    String DOCUMENT_PREFIX = "title: none | text: ";
    int DIMENSIONS = 768;

    List<float[]> embed(List<String> texts);
}
