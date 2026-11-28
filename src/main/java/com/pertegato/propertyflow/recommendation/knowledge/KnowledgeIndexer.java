package com.pertegato.propertyflow.recommendation.knowledge;

import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore;
import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore.IndexedDocument;
import com.pertegato.propertyflow.recommendation.persistence.KnowledgeIndexStore.NewChunk;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Gleicht den Wissensindex mit Manifest und Wissensordner ab (Freigabe, Löschung, Reindexierung).
 *
 * <p>Unveränderte Dokumente werden nicht neu eingebettet. Dokumente ohne Freigabe oder mit
 * abweichender Prüfsumme werden aus dem Index entfernt. Fehler eines Dokuments brechen den
 * Abgleich der übrigen nicht ab.
 */
@Slf4j
public final class KnowledgeIndexer {

    private static final String STATUTE_FILE_MARKER = "Mietrecht_OR_";
    private static final int EMBEDDING_BATCH_SIZE = 16;

    private final KnowledgeIndexStore store;
    private final TextEmbedding embedding;
    private final Path directory;
    private final Path manifest;
    private final KnowledgeChunker.Profile profile;

    public KnowledgeIndexer(KnowledgeIndexStore store, TextEmbedding embedding, Path directory, Path manifest) {
        this(store, embedding, directory, manifest, KnowledgeChunker.Profile.V2);
    }

    public KnowledgeIndexer(KnowledgeIndexStore store, TextEmbedding embedding, Path directory, Path manifest,
            KnowledgeChunker.Profile profile) {
        this.store = store;
        this.embedding = embedding;
        this.directory = directory.toAbsolutePath().normalize();
        this.manifest = manifest.toAbsolutePath().normalize();
        this.profile = profile;
    }

    public record Summary(int indexed, int unchanged, int removed, int rejected) {
    }

    public Summary synchronize() {
        List<KnowledgeManifest.Entry> entries = KnowledgeManifest.read(manifest);
        Map<String, IndexedDocument> indexed = store.documents();
        Set<String> approved = new HashSet<>();
        int added = 0;
        int unchanged = 0;
        int rejected = 0;
        for (KnowledgeManifest.Entry entry : entries) {
            Path file = directory.resolve(entry.fileName()).normalize();
            try {
                if (!file.startsWith(directory) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                        || !entry.sha256().equals(sha256(file))) {
                    rejected++;
                    continue;
                }
                approved.add(entry.fileName());
                IndexedDocument current = indexed.get(entry.fileName());
                if (current != null && current.sha256().equals(entry.sha256())) {
                    unchanged++;
                    continue;
                }
                index(entry, file);
                added++;
            } catch (RuntimeException exception) {
                rejected++;
                approved.remove(entry.fileName());
                log.warn("Wissensdokument nicht indexiert: {} ({})", entry.fileName(), exception.getMessage());
            }
        }
        int removed = 0;
        for (String fileName : indexed.keySet()) {
            if (!approved.contains(fileName)) {
                store.delete(fileName);
                removed++;
            }
        }
        Summary summary = new Summary(added, unchanged, removed, rejected);
        log.info("Wissensindex abgeglichen: {}", summary);
        return summary;
    }

    private void index(KnowledgeManifest.Entry entry, Path file) {
        String text = KnowledgeText.extract(file);
        List<KnowledgeChunker.Chunk> chunks = KnowledgeChunker.chunk(text, entry.fileName().startsWith(STATUTE_FILE_MARKER), profile);
        if (chunks.isEmpty()) {
            throw new IllegalStateException("KNOWLEDGE_DOCUMENT_EMPTY");
        }
        List<NewChunk> rows = new ArrayList<>();
        for (int start = 0; start < chunks.size(); start += EMBEDDING_BATCH_SIZE) {
            List<KnowledgeChunker.Chunk> batch = chunks.subList(start, Math.min(chunks.size(), start + EMBEDDING_BATCH_SIZE));
            List<float[]> vectors = embedding.embed(batch.stream()
                    .map(chunk -> TextEmbedding.DOCUMENT_PREFIX + chunk.content())
                    .toList());
            for (int index = 0; index < batch.size(); index++) {
                rows.add(new NewChunk(batch.get(index).section(), batch.get(index).content(), vectors.get(index)));
            }
        }
        store.replace(entry.fileName(), entry.sha256(), title(entry.fileName()), entry.publisher(), entry.origin(), rows);
    }

    static String title(String fileName) {
        String base = fileName.substring(0, fileName.length() - ".pdf".length());
        return base.replace('_', ' ').replace('-', ' ').replaceAll("\\s+", " ").strip();
    }

    static String sha256(Path file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = new DigestInputStream(Files.newInputStream(file), digest)) {
                input.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException exception) {
            throw new IllegalStateException("KNOWLEDGE_DOCUMENT_UNREADABLE", exception);
        }
    }
}
