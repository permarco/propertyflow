package com.pertegato.propertyflow.recommendation.knowledge;

import com.pertegato.propertyflow.recommendation.ai.SpringAiTextEmbedding;
import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore;
import com.pertegato.propertyflow.recommendation.service.Recommendation.Source;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ausdrückliches Opt-in: indexiert den lokalen Retrieval-Korpus mit dem lokalen Ollama-Modell und misst
 * das versionierte Testset gegen die Java-Umsetzung (PDFBox-Extraktion, Java-Chunker, pgvector).
 *
 * <p>Gemessen werden je Chunking-Profil die Suche mit und ohne Umformulierung (Varianten A und B des Spikes).
 * Die Umformulierungen stammen aus der versionierten Datei des Spikes, damit beide Messungen denselben Input
 * haben. Neben Hit@5/MRR auf Dokumentebene zählt Beleg@5: ob der Abschnitt, den das Modell erhält, die
 * erwartete Wendung enthält. Es werden nur öffentliche Dokumente und synthetische Fragen verarbeitet.
 */
@EnabledIfSystemProperty(named = "knowledge.live", matches = "true")
class KnowledgeRetrievalLiveTest {

    private static final Path CORPUS = Path.of("src/test/resources/retrieval/corpus");
    private static final Path MANIFEST = Path.of("src/test/resources/retrieval/corpus-manifest.json");
    private static final Path QUERIES = Path.of("src/test/resources/retrieval/queries-v2.json");
    private static final Path REWRITES = Path.of("docs/evaluation/retrieval/query-rewrites-v1.json");
    private static final Path GLOSSARY = Path.of("src/main/resources/knowledge/glossar.json");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void javaPipelineVariants() throws Exception {
        JsonNode queries = JSON.readTree(Files.readString(QUERIES, StandardCharsets.UTF_8)).path("queries");
        JsonNode rewriteFile = JSON.readTree(Files.readString(REWRITES, StandardCharsets.UTF_8));
        Map<String, String> rewrites = new HashMap<>();
        for (JsonNode query : queries) {
            rewrites.put(query.path("question").asString(), rewriteFile.path("rewrites").path(query.path("id").asString()).asString());
        }
        System.out.println("Umformulierung: " + rewriteFile.path("promptVersion").asString() + " / " + rewriteFile.path("model").asString());
        KnowledgeGlossary glossary = KnowledgeGlossary.read(Files.newInputStream(GLOSSARY));
        System.out.println("Glossar: " + glossary.version());
        List<KnowledgeChunker.Profile> profiles = "all".equals(System.getProperty("knowledge.profiles"))
                ? List.of(KnowledgeChunker.Profile.V2, KnowledgeChunker.Profile.COMPACT) : List.of(KnowledgeChunker.Profile.V2);
        double baseline = 0;
        for (KnowledgeChunker.Profile profile : profiles) {
            try (Index index = Index.build(profile)) {
                Result plain = measure(new VectorKnowledgeSearch(index.store(), index.embedding()), queries);
                Result rewritten = measure(new VectorKnowledgeSearch(index.store(), index.embedding(), rewrites::get), queries);
                Result withGlossary = measure(new VectorKnowledgeSearch(index.store(), index.embedding(), null, glossary), queries);
                Result both = measure(new VectorKnowledgeSearch(index.store(), index.embedding(), rewrites::get, glossary), queries);
                System.out.printf("%-20s ohne Hilfe:            %s%n", profile.name(), plain);
                System.out.printf("%-20s Umformulierung:        %s%n", profile.name(), rewritten);
                System.out.printf("%-20s Glossar:               %s%n", profile.name(), withGlossary);
                System.out.printf("%-20s Umformulierung+Glossar: %s%n", profile.name(), both);
                if (profile == KnowledgeChunker.Profile.V2) {
                    baseline = plain.hitAtFive();
                }
            }
        }
        assertTrue(baseline >= 0.9, "Hit@5 des Produktprofils unter 0.9: " + baseline);
    }

    private Result measure(VectorKnowledgeSearch search, JsonNode queries) {
        int positives = 0;
        int hits = 0;
        double reciprocal = 0;
        int passageQueries = 0;
        int passageHits = 0;
        StringBuilder passages = new StringBuilder();
        for (JsonNode query : queries) {
            Set<String> relevant = new HashSet<>();
            query.path("relevant").forEach(file -> relevant.add(file.asString()));
            if (relevant.isEmpty()) {
                continue;
            }
            positives++;
            List<Source> sources = search.search(query.path("question").asString());
            int rank = 0;
            for (int index = 0; index < sources.size() && rank == 0; index++) {
                String title = sources.get(index).title();
                if (relevant.stream().anyMatch(file -> title.startsWith(KnowledgeIndexer.title(file) + " ("))) {
                    rank = index + 1;
                }
            }
            if (rank > 0) {
                hits++;
                reciprocal += 1.0 / rank;
            }
            JsonNode expected = query.path("expectedPassages");
            if (expected.isArray() && !expected.isEmpty()) {
                passageQueries++;
                int passageRank = passageRank(sources, expected);
                if (passageRank > 0) {
                    passageHits++;
                }
                passages.append(' ').append(query.path("id").asString()).append(':').append(passageRank == 0 ? "-" : passageRank);
            }
        }
        return new Result((double) hits / positives, reciprocal / positives,
                passageQueries == 0 ? 0 : (double) passageHits / passageQueries, passages.toString().strip());
    }

    /** Rang der ersten übergebenen Quelle, deren Abschnitt eine erwartete Wendung desselben Dokuments enthält. */
    private static int passageRank(List<Source> sources, JsonNode expected) {
        for (int index = 0; index < sources.size(); index++) {
            Source source = sources.get(index);
            String text = normalized(source.text());
            for (JsonNode passage : expected) {
                if (source.title().startsWith(KnowledgeIndexer.title(passage.path("file").asString()) + " (")
                        && text.contains(normalized(passage.path("contains").asString()))) {
                    return index + 1;
                }
            }
        }
        return 0;
    }

    private static String normalized(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }

    private record Result(double hitAtFive, double mrr, double passageAtFive, String passageRanks) {
        @Override
        public String toString() {
            return String.format("Hit@5 %.3f, MRR@5 %.3f, Beleg@5 %.3f [%s]", hitAtFive, mrr, passageAtFive, passageRanks);
        }
    }

    /** Eigener Index in einem isolierten Schema je Chunking-Profil. */
    private record Index(JdbcTemplate database, String schema, KnowledgeIndexStore store, TextEmbedding embedding)
            implements AutoCloseable {

        static Index build(KnowledgeChunker.Profile profile) {
            String url = System.getenv().getOrDefault("PROPERTYFLOW_TEST_DATABASE_URL", "jdbc:postgresql://127.0.0.1:5434/propertyflow_test");
            DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "propertyflow_test", "propertyflow_test");
            String schema = "knowledge_live_" + UUID.randomUUID().toString().replace("-", "");
            Flyway.configure().dataSource(dataSource).locations("classpath:db/backend-migration").schemas(schema).load().migrate();
            String separator = url.contains("?") ? "&" : "?";
            KnowledgeIndexStore store = new KnowledgeIndexStore(new JdbcTemplate(
                    new DriverManagerDataSource(url + separator + "currentSchema=" + schema, "propertyflow_test", "propertyflow_test")));
            TextEmbedding embedding = new SpringAiTextEmbedding(OpenAiEmbeddingModel.builder()
                    .options(OpenAiEmbeddingOptions.builder()
                            .baseUrl("http://127.0.0.1:11434/v1")
                            .apiKey("ollama")
                            .model("embeddinggemma:300m")
                            .timeout(Duration.ofSeconds(120))
                            .maxRetries(0)
                            .build())
                    .build());
            KnowledgeIndexer.Summary summary = new KnowledgeIndexer(store, embedding, CORPUS, MANIFEST, profile).synchronize();
            System.out.println("Index " + profile.name() + ": " + summary);
            return new Index(new JdbcTemplate(dataSource), schema, store, embedding);
        }

        @Override
        public void close() {
            database.execute("drop schema if exists " + schema + " cascade");
        }
    }
}
