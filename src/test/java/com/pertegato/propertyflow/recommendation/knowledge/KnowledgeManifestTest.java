package com.pertegato.propertyflow.recommendation.knowledge;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KnowledgeManifestTest {

    private static final String SHA = "a".repeat(64);

    @TempDir
    Path directory;

    @Test
    void readsApprovedEntriesWithDefaults() throws Exception {
        Path manifest = write("""
                {"documents":[{"file":"merkblatt.pdf","sha256":"%s","publisher":"","origin":"Originaldokument"}]}
                """.formatted(SHA));

        List<KnowledgeManifest.Entry> entries = KnowledgeManifest.read(manifest);

        assertEquals(List.of(new KnowledgeManifest.Entry("merkblatt.pdf", SHA, "unbekannt", "Originaldokument")), entries);
    }

    @Test
    void rejectsPathsDuplicatesAndInvalidChecksums() throws Exception {
        for (String document : List.of(
                "{\"file\":\"../geheim.pdf\",\"sha256\":\"" + SHA + "\"}",
                "{\"file\":\"merkblatt.pdf\",\"sha256\":\"ABC\"}",
                "{\"file\":\"notiz.txt\",\"sha256\":\"" + SHA + "\"}",
                "{\"file\":\"a.pdf\",\"sha256\":\"" + SHA + "\"},{\"file\":\"a.pdf\",\"sha256\":\"" + SHA + "\"}")) {
            Path manifest = write("{\"documents\":[" + document + "]}");
            assertThrows(IllegalStateException.class, () -> KnowledgeManifest.read(manifest), document);
        }
    }

    private Path write(String content) throws Exception {
        Path manifest = directory.resolve("manifest.json");
        Files.writeString(manifest, content, StandardCharsets.UTF_8);
        return manifest;
    }
}
