package com.pertegato.propertyflow.recommendation.ai;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecommendationResponseSchemaTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private static final String TEXT = "Kleinteile wie Backbleche oder Filter beim Dampfabzug müssen ersetzt werden. "
            + "Dies gilt nur für Teile aus dem Fachhandel.\nKurz.";

    @Test
    void citationsAreBoundToRetrievedSourcesWithVerbatimSentences() {
        JsonNode schema = schema();
        JsonNode citation = schema.path("properties").path("sources").path("items").path("anyOf").get(0).path("properties");
        assertEquals("[\"a1-0\"]", citation.path("id").path("enum").toString());
        assertEquals("[\"sha256:a1\"]", citation.path("version").path("enum").toString());
        JsonNode sentences = citation.path("evidence").path("enum");
        assertEquals(2, sentences.size());
        sentences.forEach(sentence -> assertTrue(TEXT.contains(sentence.asString())));
        assertEquals(1, schema.path("properties").path("sources").path("minItems").asInt());
    }

    @Test
    void questionsOnlyFromApprovedCatalogueAndNoExtraFields() {
        JsonNode schema = schema();
        assertEquals("[\"RQ-001\",\"RQ-002\",\"RQ-003\",\"RQ-004\"]",
                schema.path("properties").path("questions").path("items").path("enum").toString());
        assertFalse(schema.path("additionalProperties").asBoolean(true));
        assertEquals(5, schema.path("required").size());
    }

    private JsonNode schema() {
        String input = json.writeValueAsString(java.util.Map.of("conversation", "{}", "sources", java.util.List.of(
                java.util.Map.of("id", "a1-0", "version", "sha256:a1", "title", "T", "location", "L", "text", TEXT))));
        return json.readTree(RecommendationResponseSchema.forInput(input));
    }
}
