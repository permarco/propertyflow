package com.pertegato.propertyflow.recommendation.ai;

import com.pertegato.propertyflow.recommendation.service.ClosureAssessmentService;
import com.pertegato.propertyflow.recommendation.service.RecommendationService.Model;
import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatModel.ResponseFormat;
import org.springframework.ai.openai.OpenAiChatOptions;

/**
 * Modellaufruf der Abschlussbeurteilung. Produktion und Modellevaluation verwenden diese Klasse gemeinsam,
 * damit die Evaluation dieselbe strukturierte Ausgabe misst, die im Betrieb gilt.
 */
public final class ClosureAssessmentModel implements Model {

    private final ChatModel model;
    private final ChatClient client;
    private final Duration timeout;

    /**
     * @param timeout Anfrage-Timeout; Spring AI 2.0.1 übernimmt spring.ai.openai.chat.options.timeout nicht
     *                und würde sonst 60 s pro Anfrage verwenden
     */
    public ClosureAssessmentModel(ChatModel model, Duration timeout) {
        this.model = model;
        this.client = model == null ? null : ChatClient.create(model);
        this.timeout = timeout;
    }

    @Override
    public String recommend(String input) {
        if (client == null) {
            throw new IllegalStateException("MODEL_NOT_CONFIGURED");
        }
        ChatClient.ChatClientRequestSpec request = client.prompt()
                .system(ClosureAssessmentService.systemPromptFor(input))
                .user(input);
        if (model instanceof OpenAiChatModel) {
            request = request.options(optionsFor(input).timeout(timeout));
        }
        return request.call().content();
    }

    /**
     * Structured Output verknüpft Ergebnis, Regel und Belegkriterien; Zitate sind wörtlicher Mietertext.
     * strict=false: OpenAI lehnt anyOf auf oberster Ebene im strikten Modus ab; Ollama wendet das Schema trotzdem an.
     */
    static OpenAiChatOptions.Builder optionsFor(String input) {
        // Der unverbaute Customizer erhält die konfigurierten Modelloptionen; build() würde Provider-Defaults einsetzen.
        return OpenAiChatOptions.builder()
                .responseFormat(ResponseFormat.builder()
                        .type(ResponseFormat.Type.JSON_SCHEMA)
                        .jsonSchema(ClosureAssessmentResponseSchema.forContext(input))
                        .strict(false)
                        .build());
    }
}
