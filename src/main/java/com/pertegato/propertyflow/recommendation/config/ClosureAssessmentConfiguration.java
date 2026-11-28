package com.pertegato.propertyflow.recommendation.config;

import com.pertegato.propertyflow.recommendation.ai.BoundedRecommendationModel;
import com.pertegato.propertyflow.recommendation.ai.ClosureAssessmentResponseSchema;
import com.pertegato.propertyflow.recommendation.ai.ClosureMessageModel;
import com.pertegato.propertyflow.recommendation.knowledge.ApprovedClosureRules;
import com.pertegato.propertyflow.recommendation.service.ClosureAssessment;
import com.pertegato.propertyflow.recommendation.service.ClosureAssessmentService;
import com.pertegato.propertyflow.recommendation.service.ClosureMessage;
import com.pertegato.propertyflow.recommendation.service.ClosureMessageService;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatModel.ResponseFormat;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("propertyflow-backend")
public class ClosureAssessmentConfiguration implements AutoCloseable {

    private BoundedRecommendationModel bounded;
    private BoundedRecommendationModel communication;

    @Bean
    ClosureAssessment closureAssessment(ObjectProvider<ChatModel> models,
            @Value("${propertyflow.recommendation.closure-rules-directory:}") String directory,
            @Value("${propertyflow.triage.timeout:20s}") Duration timeout,
            @Value("${spring.ai.openai.chat.options.model:unconfigured}") String modelName) {
        ChatModel model = models.getIfAvailable();
        ChatClient client = model == null ? null : ChatClient.create(model);
        bounded = new BoundedRecommendationModel(input -> {
            if (client == null) {
                throw new IllegalStateException("MODEL_NOT_CONFIGURED");
            }
            ChatClient.ChatClientRequestSpec request = client.prompt()
                    .system(ClosureAssessmentService.systemPromptFor(input))
                    .user(input);
            if (model instanceof OpenAiChatModel) {
                // Spring AI 2.0.1 übernimmt spring.ai.openai.chat.options.timeout nicht (sonst 60 s pro Anfrage), daher hier setzen.
                // Structured Output verknüpft Ergebnis, Regel und Belegkriterien; Zitate sind wörtlicher Mietertext.
                // strict=false: OpenAI lehnt anyOf auf oberster Ebene im strikten Modus ab; Ollama erzwingt das Schema trotzdem.
                request = request.options(OpenAiChatOptions.builder()
                        .timeout(timeout)
                        .responseFormat(ResponseFormat.builder()
                                .type(ResponseFormat.Type.JSON_SCHEMA)
                                .jsonSchema(ClosureAssessmentResponseSchema.forContext(input))
                                .strict(false)
                                .build()));
            }
            return request.call().content();
        }, timeout);
        ApprovedClosureRules rules = new ApprovedClosureRules(directory, Clock.systemUTC());
        return new ClosureAssessmentService(bounded::recommend, modelName, rules::load);
    }

    @Bean
    ClosureMessage closureMessage(ObjectProvider<ChatModel> models,
            @Value("${propertyflow.recommendation.closure-rules-directory:}") String directory,
            @Value("${propertyflow.triage.timeout:20s}") Duration timeout,
            @Value("${spring.ai.openai.chat.options.model:unconfigured}") String modelName) {
        ChatModel model = models.getIfAvailable();
        ChatClient client = model == null ? null : ChatClient.create(model);
        communication = new BoundedRecommendationModel(new ClosureMessageModel(client, timeout), timeout);
        ApprovedClosureRules rules = new ApprovedClosureRules(directory, Clock.systemUTC());
        return new ClosureMessageService(communication::recommend, modelName, rules::load);
    }

    @Override
    @PreDestroy
    public void close() {
        if (communication != null) {
            communication.close();
        }
        if (bounded != null) {
            bounded.close();
        }
    }
}
