package com.pertegato.propertyflow.triage;

import com.pertegato.propertyflow.triage.ai.AnalysisResponseSchema;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AnalysisResponseSchemaTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void withoutOpenQuestionsTheModelMustReturnAnEmptyList() {
        JsonNode schema = schema("""
                {"messages":[{"id":"m1","author":"TENANT","text":"Die Glühbirne ist kaputt.","sequence":1}],"questions":[]}
                """);
        JsonNode questions = schema.path("properties").path("questions");
        assertEquals(0, questions.path("maxItems").asInt());
        assertFalse(schema.path("additionalProperties").asBoolean(true));
        assertEquals(3, schema.path("required").size());
    }

    @Test
    void questionAndMessageIdsAreRestrictedToTheContext() {
        JsonNode schema = schema("""
                {"messages":[{"id":"m1"},{"id":"m2"}],"questions":[{"id":"q1"},{"id":"q2"}]}
                """);
        JsonNode questions = schema.path("properties").path("questions");
        assertEquals(2, questions.path("minItems").asInt());
        assertEquals(2, questions.path("maxItems").asInt());
        JsonNode answered = questions.path("items").path("anyOf").get(1).path("properties");
        assertEquals("[\"q1\",\"q2\"]", answered.path("questionId").path("enum").toString());
        assertEquals("[\"m1\",\"m2\"]", answered.path("messageId").path("enum").toString());
    }

    private JsonNode schema(String payload) {
        return json.readTree(AnalysisResponseSchema.forContext(payload));
    }
}
