package com.pertegato.propertyflow.recommendation.knowledge;

import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore;
import com.pertegato.propertyflow.recommendation.service.Recommendation.Source;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft Freigabe, Suche, Löschweg und Reindexierung des Wissensindex gegen PostgreSQL mit pgvector.
 * Das Embedding ist deterministisch, damit der Test kein Modell braucht.
 */
@EnabledIfEnvironmentVariable(named = "PROPERTYFLOW_TEST_DATABASE_URL", matches = ".+")
class KnowledgeIndexPostgresTest {

    private static final String LIGHT = "unterhalt.pdf";
    private static final String MOLD = "schimmel.pdf";

    @TempDir
    Path directory;

    @Test
    void indexesOnlyApprovedDocumentsFindsBestDocumentAndFollowsManifestChanges() throws Exception {
        String url = System.getenv("PROPERTYFLOW_TEST_DATABASE_URL");
        String user = setting("PROPERTYFLOW_TEST_DATABASE_USER");
        String password = setting("PROPERTYFLOW_TEST_DATABASE_PASSWORD");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, user, password);
        JdbcTemplate database = new JdbcTemplate(dataSource);
        String schema = "knowledge_test_" + UUID.randomUUID().toString().replace("-", "");
        try {
            Flyway.configure()
                    .dataSource(dataSource)
                    .locations("classpath:db/backend-migration")
                    .schemas(schema)
                    .load()
                    .migrate();
            String separator = url.contains("?") ? "&" : "?";
            JdbcTemplate isolated = new JdbcTemplate(new DriverManagerDataSource(url + separator + "currentSchema=" + schema, user, password));
            KnowledgeIndexStore store = new KnowledgeIndexStore(isolated);
            KeywordEmbedding embedding = new KeywordEmbedding();

            pdf(LIGHT, "Kleiner Unterhalt", "Zum kleinen Unterhalt gehört das Auswechseln von Leuchtmitteln und Glühbirnen.");
            pdf(MOLD, "Schimmel", "Bei Schimmel an der Aussenwand muss die Mieterschaft den Mangel sofort melden.");
            pdf("nicht-freigegeben.pdf", "Fremd", "Dieses Dokument steht nicht im Manifest und darf nie gefunden werden.");
            Path manifest = manifest(List.of(LIGHT, MOLD), null);
            KnowledgeIndexer indexer = new KnowledgeIndexer(store, embedding, directory, manifest);

            assertEquals(new KnowledgeIndexer.Summary(2, 0, 0, 0), indexer.synchronize());
            VectorKnowledgeSearch search = new VectorKnowledgeSearch(store, embedding);
            List<Source> sources = search.search("""
                    {"messages":[{"id":"6f0c2c7e-1d7e-4f2b-9d55-0a8f2f4f0001","author":"TENANT",
                      "text":"Die Glühbirne in der Küche ist kaputt.","sequence":1}],"questions":[]}
                    """);
            assertEquals(2, sources.size());
            assertTrue(sources.get(0).text().contains("Leuchtmitteln"), sources.get(0).text());
            assertTrue(sources.get(0).version().startsWith("sha256:"));
            assertTrue(sources.get(0).title().contains("unterhalt"));
            assertTrue(sources.stream().noneMatch(source -> source.text().contains("nicht im Manifest")));

            // Unveränderte Dokumente werden nicht erneut eingebettet.
            int callsBefore = embedding.calls.get();
            assertEquals(new KnowledgeIndexer.Summary(0, 2, 0, 0), indexer.synchronize());
            assertEquals(callsBefore, embedding.calls.get());

            // Entzug der Freigabe löscht Dokument und Abschnitte.
            Path reduced = manifest(List.of(LIGHT), null);
            assertEquals(new KnowledgeIndexer.Summary(0, 1, 1, 0), new KnowledgeIndexer(store, embedding, directory, reduced).synchronize());
            assertEquals(0, isolated.queryForObject("""
                    SELECT count(*) FROM pf_knowledge_chunk c JOIN pf_knowledge_document d ON d.id = c.document_id
                    WHERE d.file_name = ?
                    """, Integer.class, MOLD));

            // Eine abweichende Prüfsumme wird abgewiesen und entfernt auch den bisherigen Stand.
            Path tampered = manifest(List.of(LIGHT), LIGHT);
            assertEquals(new KnowledgeIndexer.Summary(0, 0, 1, 1), new KnowledgeIndexer(store, embedding, directory, tampered).synchronize());
            assertEquals(0, isolated.queryForObject("SELECT count(*) FROM pf_knowledge_document", Integer.class));

            // Erneute Freigabe baut den Stand wieder auf.
            assertEquals(new KnowledgeIndexer.Summary(2, 0, 0, 0), indexer.synchronize());
        } finally {
            database.execute("drop schema if exists " + schema + " cascade");
        }
    }

    private void pdf(String fileName, String heading, String sentence) throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                content.setLeading(14);
                content.newLineAtOffset(50, 700);
                content.showText("Einleitung des Merkblatts mit allgemeinen Hinweisen.");
                content.newLine();
                content.showText(heading);
                content.newLine();
                for (int repeat = 0; repeat < 6; repeat++) {
                    content.showText(sentence);
                    content.newLine();
                }
                content.endText();
            }
            document.save(directory.resolve(fileName).toFile());
        }
    }

    private Path manifest(List<String> files, String tamperedFile) throws Exception {
        List<String> entries = new ArrayList<>();
        for (String file : files) {
            String sha = file.equals(tamperedFile) ? "0".repeat(64) : KnowledgeIndexer.sha256(directory.resolve(file));
            entries.add("{\"file\":\"" + file + "\",\"sha256\":\"" + sha + "\",\"publisher\":\"Test\",\"origin\":\"Originaldokument\"}");
        }
        Path manifest = directory.resolve("manifest-" + UUID.randomUUID() + ".json");
        Files.writeString(manifest, "{\"documents\":[" + String.join(",", entries) + "]}", StandardCharsets.UTF_8);
        return manifest;
    }

    private static String setting(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? "propertyflow_test" : value;
    }

    /**
     * Ordnet Themenwörter festen Dimensionen zu; ähnliche Texte erhalten dadurch ähnliche Vektoren.
     */
    private static final class KeywordEmbedding implements TextEmbedding {

        private static final List<List<String>> TOPICS = List.of(
                List.of("glühbirne", "leuchtmittel", "unterhalt"),
                List.of("schimmel", "aussenwand", "feucht"));
        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public List<float[]> embed(List<String> texts) {
            calls.incrementAndGet();
            List<float[]> vectors = new ArrayList<>();
            for (String text : texts) {
                String lower = text.toLowerCase(Locale.ROOT);
                float[] vector = new float[DIMENSIONS];
                vector[DIMENSIONS - 1] = 0.1f;
                for (int topic = 0; topic < TOPICS.size(); topic++) {
                    for (String word : TOPICS.get(topic)) {
                        if (lower.contains(word)) {
                            vector[topic] += 1.0f;
                        }
                    }
                }
                vectors.add(vector);
            }
            return vectors;
        }
    }
}
