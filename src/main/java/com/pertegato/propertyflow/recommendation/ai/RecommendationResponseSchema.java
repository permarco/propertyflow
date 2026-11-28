package com.pertegato.propertyflow.recommendation.ai;

import com.pertegato.propertyflow.recommendation.service.QuestionCatalog;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Erzeugt das Structured-Output-Schema für einen Empfehlungsaufruf.
 * Zitiert werden dürfen nur gefundene Quellen in ihrer exakten Fassung; die Belegstelle ist ein wörtlich
 * kopierter Satz dieser Quelle, damit das Modell Zitate weder kürzen noch erfinden kann. Fragen nur aus dem
 * freigegebenen Katalog. {@code RecommendationService} prüft jede Antwort trotzdem, weil nicht jeder Anbieter
 * Schemas erzwingt.
 */
public final class RecommendationResponseSchema {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?:;])\\s+|\\R+");
    private static final int MIN_EVIDENCE = 20;
    private static final int MAX_EVIDENCE = 1_000;
    static final int MAX_RESPONSIBILITY = 300;
    static final int MAX_PROCEDURE = 600;

    private RecommendationResponseSchema() {
    }

    public static String forInput(String input) {
        JsonNode sources = JSON.readTree(input).path("sources");
        ArrayNode citations = JSON.createArrayNode();
        for (JsonNode source : sources) {
            ArrayNode sentences = sentences(source.path("text").asString());
            if (sentences.isEmpty()) {
                continue;
            }
            ObjectNode citation = object();
            citation.withObject("properties").set("id", constant(source.path("id").asString()));
            citation.withObject("properties").set("version", constant(source.path("version").asString()));
            citation.withObject("properties").set("evidence", JSON.createObjectNode().set("enum", sentences));
            citation.withArray("required").add("id").add("version").add("evidence");
            citations.add(citation);
        }

        ObjectNode sourcesSchema = JSON.createObjectNode().put("type", "array").put("minItems", 1);
        sourcesSchema.withObject("items").set("anyOf", citations);

        ArrayNode catalogue = JSON.createArrayNode();
        QuestionCatalog.QUESTIONS.keySet().stream().sorted().forEach(catalogue::add);
        // Kein uniqueItems: OpenAI lehnt es im strikten Modus ab; Duplikate weist der Dienst ohnehin ab.
        ObjectNode questions = JSON.createObjectNode().put("type", "array");
        questions.withObject("items").set("enum", catalogue);

        // Die Reihenfolge lenkt die Generierung: zuerst die Belege, dann die darauf aufbauende Begründung.
        ObjectNode schema = object();
        schema.withObject("properties").set("sources", sourcesSchema);
        // Harte Obergrenze für die Mitarbeiteransicht; der Prompt verlangt kürzer (200 bzw. 400 Zeichen).
        schema.withObject("properties").set("responsibility", JSON.createObjectNode().put("type", "string").put("maxLength", MAX_RESPONSIBILITY));
        schema.withObject("properties").set("procedure", JSON.createObjectNode().put("type", "string").put("maxLength", MAX_PROCEDURE));
        schema.withObject("properties").set("questions", questions);
        schema.withObject("properties").set("humanRequired", JSON.createObjectNode().put("type", "boolean"));
        schema.withArray("required").add("sources").add("responsibility").add("procedure").add("questions").add("humanRequired");
        return JSON.writeValueAsString(schema);
    }

    /**
     * Sätze sind Teilstrings des Quelltexts, damit die Prüfung {@code text.contains(evidence)} des Dienstes gilt.
     */
    static ArrayNode sentences(String text) {
        Set<String> unique = new LinkedHashSet<>();
        for (String part : SENTENCE_END.split(text)) {
            String sentence = part.strip();
            if (sentence.length() >= MIN_EVIDENCE && sentence.length() <= MAX_EVIDENCE && text.contains(sentence)) {
                unique.add(sentence);
            }
        }
        ArrayNode result = JSON.createArrayNode();
        unique.forEach(result::add);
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
}
