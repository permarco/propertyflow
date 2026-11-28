package com.pertegato.propertyflow.recommendation.ai;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClosureAssessmentResponseSchemaTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void ruleBranchRequiresEveryRuleKeyAndQuotesOnlyTenantText() {
        JsonNode branches = schema("""
                {"messages":[{"id":"t1","author":"TENANT","text":"Die Birne ist kaputt. Sonst ist nichts beschädigt.","sequence":1},
                {"id":"s1","author":"STAFF","text":"Danke für die Meldung.","sequence":2}],
                "rules":[{"id":"KU","version":"1","scope":"Leuchtmittel","prerequisites":{"leuchtmittel":"x"},"exclusions":{"schaden":"y"}}]}
                """).path("anyOf");
        assertEquals(3, branches.size());
        JsonNode rule = branches.get(2).path("properties");
        assertEquals("[\"KU\"]", rule.path("ruleId").path("enum").toString());
        assertEquals(5, rule.path("proofs").path("minItems").asInt());
        JsonNode proof = rule.path("proofs").path("items").path("anyOf");
        assertEquals(1, proof.size());
        assertEquals("[\"t1\"]", proof.get(0).path("properties").path("messageId").path("enum").toString());
        JsonNode quotes = proof.get(0).path("properties").path("quote").path("enum");
        assertEquals("Die Birne ist kaputt. Sonst ist nichts beschädigt.", quotes.get(0).asString());
        assertTrue(proof.get(0).path("properties").path("criterion").path("enum").toString().contains("EXCLUSION_ABSENT:schaden"));
    }

    @Test
    void withoutTenantMessagesOnlyNoneOrReviewWithoutProofs() {
        JsonNode branches = schema("""
                {"messages":[{"id":"s1","author":"STAFF","text":"Notiz","sequence":1}],"rules":[]}
                """).path("anyOf");
        assertEquals(1, branches.size());
        assertEquals(0, branches.get(0).path("properties").path("proofs").path("maxItems").asInt());
        assertEquals("null", branches.get(0).path("properties").path("ruleId").path("type").asString());
    }

    private JsonNode schema(String context) {
        return json.readTree(ClosureAssessmentResponseSchema.forContext(context));
    }
}
