package com.pertegato.propertyflow.recommendation.ai;

import com.pertegato.propertyflow.recommendation.knowledge.TextEmbedding;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;

/**
 * Embedding über Spring AI. Ein Ergebnis mit falscher Dimension wird abgewiesen, weil es
 * nicht zum Index passt und die Suche sonst stillschweigend unbrauchbare Treffer liefert.
 */
@RequiredArgsConstructor
public final class SpringAiTextEmbedding implements TextEmbedding {

    private final EmbeddingModel model;

    @Override
    public List<float[]> embed(List<String> texts) {
        List<float[]> vectors = model.embed(texts);
        if (vectors.size() != texts.size() || vectors.stream().anyMatch(vector -> vector.length != DIMENSIONS)) {
            throw new IllegalStateException("EMBEDDING_DIMENSION_MISMATCH");
        }
        return vectors;
    }
}
