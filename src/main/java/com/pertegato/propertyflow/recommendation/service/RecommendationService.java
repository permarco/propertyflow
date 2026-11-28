package com.pertegato.propertyflow.recommendation.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public final class RecommendationService implements Recommendation {

    private static final Logger LOG = LoggerFactory.getLogger(RecommendationService.class);
    public static final String PROMPT_VERSION = "recommendation-sources-catalog-v6";
    private final KnowledgeSearch knowledge;
    private final Model model;
    private final String modelName;
    private final KnownFacts facts;
    private final JsonMapper json = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    public RecommendationService(KnowledgeSearch knowledge, Model model, String modelName) {
        this(knowledge, model, modelName, null);
    }

    /**
     * @param facts entfernt Katalogfragen, deren Antwort schon in den Mieternachrichten steht (optional)
     */
    public RecommendationService(KnowledgeSearch knowledge, Model model, String modelName, KnownFacts facts) {
        this.knowledge = knowledge;
        this.model = model;
        this.modelName = modelName;
        this.facts = facts;
    }

    @Override
    public Result recommend(String publicContext) {
        if (publicContext == null || publicContext.isBlank() || publicContext.length() > 100_000) {
            return failure("INVALID_CONTEXT");
        }
        List<Source> sources;
        String output;
        try {
            sources = knowledge.search(publicContext);
            if (sources.isEmpty()) {
                return failure("APPROVED_KNOWLEDGE_MISSING");
            }
            output = model.recommend(json.writeValueAsString(new Input(publicContext, sources)));
        } catch (RuntimeException exception) {
            // Nur Fehlerarten, keine Meldungstexte: diese können Falltext oder Anbieterdetails enthalten.
            StringBuilder kinds = new StringBuilder(exception.getClass().getName());
            for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
                kinds.append(" <- ").append(cause.getClass().getName());
            }
            LOG.warn("Empfehlung nicht verfügbar: {}", kinds);
            return failure("RECOMMENDATION_UNAVAILABLE");
        }
        try {
            require(output != null && output.length() <= 30_000);
            JsonNode root = json.readTree(output);
            require(root.isObject() && root.size() == 5 && root.path("humanRequired").isBoolean()
                    && root.path("sources").isArray() && root.path("questions").isArray());
            String responsibility = text(root, "responsibility");
            String procedure = text(root, "procedure");
            List<Source> cited = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (JsonNode citation : root.path("sources")) {
                require(citation.isObject() && citation.size() == 3);
                String id = text(citation, "id");
                String version = text(citation, "version");
                String evidence = text(citation, "evidence");
                Source source = sources.stream().filter(candidate -> candidate.id().equals(id)
                        && candidate.version().equals(version)).findFirst().orElseThrow();
                // Wörtlich, nur Leerraum normalisiert: PDF-Text enthält geschützte Leerzeichen, die ein Modell
                // als normale Leerzeichen wiedergibt. Der Wortlaut selbst muss exakt übereinstimmen.
                require(whitespace(source.text()).contains(whitespace(evidence)));
                if (!seen.add(id)) {
                    // Eine zweite Belegstelle derselben Quelle fügt nichts hinzu; zitiert wird die Quelle einmal.
                    continue;
                }
                // Retain the exact retrieved source version, not a model-generated link or title.
                cited.add(source);
            }
            require(!cited.isEmpty());
            List<String> questions = new ArrayList<>();
            for (JsonNode question : root.path("questions")) {
                require(question.isString() && QuestionCatalog.QUESTIONS.containsKey(question.asString()) && !questions.contains(question.asString()));
                questions.add(question.asString());
            }
            if (facts != null) {
                questions = facts.withoutAnswered(questions, publicContext);
            }
            return new Result(responsibility, procedure, cited, questions, root.path("humanRequired").asBoolean(),
                    null, modelName, PROMPT_VERSION);
        } catch (RuntimeException exception) {
            // Nur die verletzte Prüfstelle (Zeile), keine Modellausgabe: diese kann Falltext enthalten.
            int line = java.util.Arrays.stream(exception.getStackTrace())
                    .filter(frame -> RecommendationService.class.getName().equals(frame.getClassName())
                            && "recommend".equals(frame.getMethodName()))
                    .mapToInt(StackTraceElement::getLineNumber).findFirst().orElse(-1);
            LOG.warn("Empfehlung verworfen: {} an Prüfstelle Zeile {}", exception.getClass().getSimpleName(), line);
            return failure("INVALID_RECOMMENDATION");
        }
    }

    private static String whitespace(String text) {
        return text.replaceAll("[\\s\\u00a0\\u202f\\u2007]+", " ").strip();
    }

    private Result failure(String code) {
        return new Result(null, null, List.of(), List.of(), true, code, modelName, PROMPT_VERSION);
    }

    private String text(JsonNode root, String field) {
        JsonNode value = root.path(field);
        require(value.isString() && !value.asString().isBlank() && value.asString().length() <= 5_000);
        return value.asString();
    }

    private void require(boolean valid) {
        if (!valid) {
            throw new IllegalArgumentException("INVALID_RECOMMENDATION");
        }
    }

    private record Input(String conversation, List<Source> sources) {
    }
    @FunctionalInterface
    public interface Model {
        String recommend(String input);
    }
}
