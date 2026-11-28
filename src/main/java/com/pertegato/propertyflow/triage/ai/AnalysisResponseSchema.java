package com.pertegato.propertyflow.triage.ai;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Erzeugt das Structured-Output-Schema für einen Aufruf der Gesprächsanalyse.
 * Frage- und Nachrichten-IDs sind auf die IDs des Kontexts beschränkt, und die Zahl der Frageeinträge
 * entspricht genau den offenen Fragen, damit das Modell keine Fragen erfinden kann.
 * {@code ConversationAnalyzer} prüft jede Antwort trotzdem, weil nicht jeder Anbieter Schemas erzwingt.
 */
public final class AnalysisResponseSchema {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private AnalysisResponseSchema() {
    }

    public static String forContext(String payload) {
        JsonNode context = JSON.readTree(payload);
        ArrayNode questionIds = ids(context.path("questions"));
        ArrayNode messageIds = ids(context.path("messages"));

        ObjectNode questions = JSON.createObjectNode().put("type", "array")
                .put("minItems", questionIds.size()).put("maxItems", questionIds.size());
        if (questionIds.isEmpty()) {
            questions.set("items", object());
        } else {
            ObjectNode open = object();
            open.withObject("properties").set("questionId", enumOf(questionIds));
            open.withObject("properties").set("answered", JSON.createObjectNode().put("const", false));
            open.withArray("required").add("questionId").add("answered");

            ObjectNode answered = object();
            answered.withObject("properties").set("questionId", enumOf(questionIds));
            answered.withObject("properties").set("answered", JSON.createObjectNode().put("const", true));
            answered.withObject("properties").set("messageId", enumOf(messageIds));
            answered.withObject("properties").set("evidence", JSON.createObjectNode().put("type", "string"));
            answered.withArray("required").add("questionId").add("answered").add("messageId").add("evidence");

            questions.withObject("items").withArray("anyOf").add(open).add(answered);
        }

        ObjectNode schema = object();
        ArrayNode urgencies = JSON.createArrayNode().add("LOW").add("NORMAL").add("HIGH").add("CRITICAL");
        schema.withObject("properties").set("urgency", enumOf(urgencies));
        schema.withObject("properties").set("humanRequired", JSON.createObjectNode().put("type", "boolean"));
        schema.withObject("properties").set("questions", questions);
        schema.withArray("required").add("urgency").add("humanRequired").add("questions");
        return JSON.writeValueAsString(schema);
    }

    private static ArrayNode ids(JsonNode items) {
        ArrayNode ids = JSON.createArrayNode();
        items.forEach(item -> ids.add(item.path("id").asString()));
        return ids;
    }

    private static ObjectNode object() {
        ObjectNode node = JSON.createObjectNode().put("type", "object").put("additionalProperties", false);
        node.putObject("properties");
        node.putArray("required");
        return node;
    }

    private static ObjectNode enumOf(ArrayNode values) {
        ObjectNode node = JSON.createObjectNode();
        node.set("enum", values.deepCopy());
        return node;
    }
}
