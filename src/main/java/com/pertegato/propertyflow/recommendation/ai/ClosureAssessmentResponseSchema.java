package com.pertegato.propertyflow.recommendation.ai;

import com.pertegato.propertyflow.recommendation.service.ClosureAssessmentService;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Erzeugt das Structured-Output-Schema für einen Aufruf der Abschlussbeurteilung.
 * Ergebnis, Regel und Belegkriterien sind verknüpft: NONE und REVIEW ohne Belege, RESOLVED belegt seine
 * vier Kriterien, TENANT_RESPONSIBILITY nennt eine freigegebene Regel exakt und belegt jeden ihrer Schlüssel.
 * Jeder Beleg zitiert eine Mieternachricht wörtlich (ganz oder einen ihrer Sätze).
 * {@code ClosureAssessmentService} prüft jede Antwort trotzdem, weil nicht jeder Anbieter Schemas erzwingt.
 */
public final class ClosureAssessmentResponseSchema {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final List<String> RESOLVED = List.of("PROBLEM_RESOLVED", "NO_FURTHER_HELP", "WHOLE_CASE_COVERED", "NO_CONTRADICTION");

    private ClosureAssessmentResponseSchema() {
    }

    public static String forContext(String context) {
        JsonNode root = JSON.readTree(context);
        ArrayNode quotes = tenantQuotes(root.path("messages"));

        ArrayNode branches = JSON.createArrayNode();
        branches.add(branch(JSON.createArrayNode().add("NONE").add("REVIEW"), null, null, List.of(), quotes));
        if (!quotes.isEmpty()) {
            branches.add(branch(JSON.createArrayNode().add("RESOLVED"), null, null, RESOLVED, quotes));
            for (JsonNode rule : root.path("rules")) {
                List<String> criteria = new ArrayList<>(List.of("SCOPE", "WHOLE_CASE_COVERED", "NO_CONTRADICTION"));
                rule.path("prerequisites").propertyNames().forEach(key -> criteria.add("PREREQUISITE:" + key));
                rule.path("exclusions").propertyNames().forEach(key -> criteria.add("EXCLUSION_ABSENT:" + key));
                branches.add(branch(JSON.createArrayNode().add("TENANT_RESPONSIBILITY"),
                        rule.path("id").asString(), rule.path("version").asString(), criteria, quotes));
            }
        }
        ObjectNode schema = JSON.createObjectNode();
        schema.set("anyOf", branches);
        return JSON.writeValueAsString(schema);
    }

    private static ObjectNode branch(ArrayNode outcomes, String ruleId, String ruleVersion, List<String> criteria, ArrayNode quotes) {
        ObjectNode branch = object();
        ObjectNode properties = branch.withObject("properties");
        // Begründung zuerst: Das Ergebnis folgt der fallbezogenen Begründung (wie im Prompt verlangt).
        properties.set("explanation", JSON.createObjectNode().put("type", "string"));
        properties.set("outcome", JSON.createObjectNode().set("enum", outcomes));
        properties.set("ruleId", ruleId == null ? nullType() : constant(ruleId));
        properties.set("ruleVersion", ruleVersion == null ? nullType() : constant(ruleVersion));
        ObjectNode proofs = JSON.createObjectNode().put("type", "array")
                .put("minItems", criteria.size()).put("maxItems", criteria.isEmpty() ? 0 : 64);
        if (criteria.isEmpty()) {
            proofs.set("items", object());
        } else {
            ArrayNode allowed = JSON.createArrayNode();
            criteria.forEach(allowed::add);
            ArrayNode perMessage = JSON.createArrayNode();
            for (JsonNode quote : quotes) {
                ObjectNode proof = object();
                proof.withObject("properties").set("criterion", JSON.createObjectNode().set("enum", allowed.deepCopy()));
                proof.withObject("properties").set("messageId", constant(quote.path("messageId").asString()));
                proof.withObject("properties").set("quote", JSON.createObjectNode().set("enum", quote.path("quotes").deepCopy()));
                proof.withArray("required").add("criterion").add("messageId").add("quote");
                perMessage.add(proof);
            }
            proofs.withObject("items").set("anyOf", perMessage);
        }
        properties.set("proofs", proofs);
        properties.set("promptVersion", constant(ClosureAssessmentService.PROMPT_VERSION));
        branch.withArray("required").add("explanation").add("outcome").add("ruleId").add("ruleVersion").add("proofs").add("promptVersion");
        return branch;
    }

    /**
     * Je Mieternachricht: ihre ID und die erlaubten Zitate (zuerst die ganze Nachricht, dann ihre Sätze).
     */
    private static ArrayNode tenantQuotes(JsonNode messages) {
        ArrayNode result = JSON.createArrayNode();
        for (JsonNode message : messages) {
            if (!"TENANT".equals(message.path("author").asString())) {
                continue;
            }
            String text = message.path("text").asString();
            ArrayNode allowed = JSON.createArrayNode().add(text);
            RecommendationResponseSchema.sentences(text).forEach(sentence -> {
                if (!sentence.asString().equals(text)) {
                    allowed.add(sentence);
                }
            });
            ObjectNode entry = JSON.createObjectNode().put("messageId", message.path("id").asString());
            entry.set("quotes", allowed);
            result.add(entry);
        }
        return result;
    }

    private static ObjectNode object() {
        ObjectNode node = JSON.createObjectNode().put("type", "object").put("additionalProperties", false);
        node.putObject("properties");
        node.putArray("required");
        return node;
    }

    private static ObjectNode constant(String value) {
        ObjectNode node = JSON.createObjectNode();
        node.putArray("enum").add(value);
        return node;
    }

    private static ObjectNode nullType() {
        return JSON.createObjectNode().put("type", "null");
    }
}
