package com.pertegato.propertyflow.recommendation.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.openai.OpenAiChatModel.ResponseFormat;
import org.springframework.ai.openai.OpenAiChatOptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClosureAssessmentModelTest {

    private static final String CONTEXT = """
            {"messages":[{"id":"t1","author":"TENANT","text":"Die Heizung funktioniert wieder.","sequence":1}],"rules":[]}
            """;

    @Test
    void requestUsesTheContextSchemaAndKeepsConfiguredModelOptions() {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model("configured-local-model")
                .temperature(0.0)
                .reasoningEffort("none")
                .combineWith(ClosureAssessmentModel.optionsFor(CONTEXT))
                .build();
        ResponseFormat format = options.getResponseFormat();
        assertEquals(ResponseFormat.Type.JSON_SCHEMA, format.getType());
        assertEquals(ClosureAssessmentResponseSchema.forContext(CONTEXT), format.getJsonSchema());
        assertFalse(format.getStrict());
        assertEquals("configured-local-model", options.getModel());
        assertEquals(0.0, options.getTemperature());
        assertEquals("none", options.getReasoningEffort());
    }

    @Test
    void withoutModelTheCallFailsInsteadOfInventingAnAssessment() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new ClosureAssessmentModel(null, null).recommend(CONTEXT));
        assertEquals("MODEL_NOT_CONFIGURED", error.getMessage());
    }
}
