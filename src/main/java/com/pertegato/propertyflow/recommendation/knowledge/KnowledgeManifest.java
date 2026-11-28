package com.pertegato.propertyflow.recommendation.knowledge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Freigabeliste des Wissensindex. Nur hier aufgeführte Dateien mit passender Prüfsumme werden indexiert.
 */
public final class KnowledgeManifest {

    private static final Pattern SHA256 = Pattern.compile("^[0-9a-f]{64}$");
    private static final int MAXIMUM_DOCUMENTS = 200;
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private KnowledgeManifest() {
    }

    public record Entry(String fileName, String sha256, String publisher, String origin) {
    }

    public static List<Entry> read(Path manifest) {
        try {
            JsonNode root = JSON.readTree(Files.readString(manifest, StandardCharsets.UTF_8));
            JsonNode documents = root.path("documents");
            require(documents.isArray() && documents.size() <= MAXIMUM_DOCUMENTS);
            List<Entry> entries = new ArrayList<>();
            Set<String> names = new HashSet<>();
            for (JsonNode document : documents) {
                String fileName = document.path("file").asString();
                String sha256 = document.path("sha256").asString();
                // Nur einfache Dateinamen: das Manifest darf keine Pfade ausserhalb des Wissensordners freigeben.
                require(!fileName.isBlank() && Path.of(fileName).getFileName().toString().equals(fileName)
                        && fileName.toLowerCase().endsWith(".pdf") && names.add(fileName));
                require(SHA256.matcher(sha256).matches());
                String publisher = document.path("publisher").asString("");
                entries.add(new Entry(fileName, sha256, publisher.isBlank() ? "unbekannt" : publisher,
                        document.path("origin").asString("Originaldokument")));
            }
            return entries;
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("KNOWLEDGE_MANIFEST_INVALID", exception);
        }
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new IllegalArgumentException("KNOWLEDGE_MANIFEST_INVALID");
        }
    }
}
