package com.pertegato.propertyflow.recommendation.config;

import com.pertegato.propertyflow.recommendation.ai.QueryRewriter;
import com.pertegato.propertyflow.recommendation.ai.SpringAiTextEmbedding;
import com.pertegato.propertyflow.recommendation.knowledge.ApprovedFileKnowledge;
import com.pertegato.propertyflow.recommendation.knowledge.KnowledgeGlossary;
import com.pertegato.propertyflow.recommendation.knowledge.KnowledgeIndexer;
import com.pertegato.propertyflow.recommendation.knowledge.TextEmbedding;
import com.pertegato.propertyflow.recommendation.knowledge.VectorKnowledgeSearch;
import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore;
import com.pertegato.propertyflow.recommendation.service.KnowledgeSearch;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;

/**
 * Wählt die Wissenssuche hinter {@link KnowledgeSearch} (ADR-007).
 *
 * <p>{@code file} (Standard) behält die Stichwortsuche über freigegebene JSON-Dokumente.
 * {@code vector} nutzt den pgvector-Index mit lokalen Embeddings über eine OpenAI-kompatible Schnittstelle.
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
@Profile("propertyflow-backend")
public class KnowledgeConfiguration {

    private static final String MODE = "propertyflow.recommendation.knowledge.mode";
    // Ollama verlangt keinen Schlüssel; der Wert ist ein technischer Platzhalter, kein OpenAI-Zugang.
    private static final String LOCAL_API_KEY = "ollama";

    @Bean
    @ConditionalOnProperty(name = MODE, havingValue = "file", matchIfMissing = true)
    KnowledgeSearch fileKnowledgeSearch(@Value("${propertyflow.recommendation.knowledge-directory:}") String directory) {
        return new ApprovedFileKnowledge(directory);
    }

    @Bean
    @ConditionalOnProperty(name = MODE, havingValue = "vector")
    TextEmbedding knowledgeEmbedding(
            @Value("${propertyflow.recommendation.embedding.base-url:http://127.0.0.1:11434/v1}") String baseUrl,
            @Value("${propertyflow.recommendation.embedding.model:embeddinggemma:300m}") String model,
            @Value("${propertyflow.recommendation.embedding.timeout:60s}") Duration timeout) {
        OpenAiEmbeddingModel embeddingModel = OpenAiEmbeddingModel.builder()
                .options(OpenAiEmbeddingOptions.builder()
                        .baseUrl(baseUrl)
                        .apiKey(LOCAL_API_KEY)
                        .model(model)
                        .timeout(timeout)
                        .maxRetries(0)
                        .build())
                .build();
        return new SpringAiTextEmbedding(embeddingModel);
    }

    @Bean
    @ConditionalOnProperty(name = MODE, havingValue = "vector")
    KnowledgeSearch vectorKnowledgeSearch(KnowledgeIndexStore store, TextEmbedding embedding, ObjectProvider<ChatModel> models,
            @Value("${propertyflow.recommendation.knowledge.rewrite:true}") boolean rewrite,
            @Value("${propertyflow.triage.timeout:20s}") Duration timeout,
            @Value("${propertyflow.recommendation.knowledge.glossary:classpath:knowledge/glossar.json}") Resource glossary)
            throws IOException {
        // Variante A: Umformulierung nur, wenn ein Chatmodell konfiguriert ist; sonst Suche mit dem Original.
        ChatModel model = rewrite ? models.getIfAvailable() : null;
        KnowledgeGlossary terms = glossary.exists() ? KnowledgeGlossary.read(glossary.getInputStream()) : null;
        log.info("Wissenssuche: Umformulierung {}, Glossar {}", model != null ? QueryRewriter.PROMPT_VERSION : "aus",
                terms != null ? terms.version() : "aus");
        return new VectorKnowledgeSearch(store, embedding, model == null ? null : new QueryRewriter(model, timeout), terms);
    }

    @Bean
    @ConditionalOnProperty(name = MODE, havingValue = "vector")
    KnowledgeIndexer knowledgeIndexer(KnowledgeIndexStore store, TextEmbedding embedding,
            @Value("${propertyflow.recommendation.knowledge-directory}") String directory,
            @Value("${propertyflow.recommendation.knowledge.manifest}") String manifest) {
        return new KnowledgeIndexer(store, embedding, Path.of(directory), Path.of(manifest));
    }

    /**
     * Der Abgleich läuft nach dem Start im Hintergrund. Bis er fertig ist, liefert die Suche
     * höchstens einen Teilstand; die Fallannahme wartet nie auf den Index.
     */
    @Bean
    @ConditionalOnProperty(name = MODE, havingValue = "vector")
    ApplicationListener<ApplicationReadyEvent> knowledgeIndexSynchronization(KnowledgeIndexer indexer) {
        return event -> Thread.ofVirtual()
                .name("knowledge-index")
                .start(() -> {
                    try {
                        indexer.synchronize();
                    } catch (RuntimeException exception) {
                        log.warn("Abgleich des Wissensindex fehlgeschlagen: {}", exception.getMessage());
                    }
                });
    }
}
