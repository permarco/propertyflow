package com.pertegato.propertyflow.recommendation.persistence;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persistenz des Wissensindex (V13). Operator und Typ sind in public qualifiziert, weil pgvector
 * dort installiert ist und Tests in isolierten Schemata laufen.
 */
@Repository
@Profile("propertyflow-backend")
@RequiredArgsConstructor
public class KnowledgeIndexStore {

    private final JdbcTemplate database;

    public record IndexedDocument(long id, String sha256) {
    }

    public record NewChunk(String section, String content, float[] embedding) {
    }

    public record Hit(String fileName, String sha256, String title, String publisher, int chunkIndex, String section,
            String content, double distance) {
    }

    public Map<String, IndexedDocument> documents() {
        Map<String, IndexedDocument> documents = new HashMap<>();
        database.query("SELECT id, file_name, sha256 FROM pf_knowledge_document",
                (row) -> {
                    documents.put(row.getString("file_name"), new IndexedDocument(row.getLong("id"), row.getString("sha256")));
                });
        return documents;
    }

    public void delete(String fileName) {
        // Abschnitte folgen über ON DELETE CASCADE.
        database.update("DELETE FROM pf_knowledge_document WHERE file_name = ?", fileName);
    }

    /**
     * Ersetzt ein Dokument vollständig in einer Transaktion, damit die Suche nie einen halben Stand sieht.
     */
    @Transactional
    public void replace(String fileName, String sha256, String title, String publisher, String origin, List<NewChunk> chunks) {
        delete(fileName);
        Long documentId = database.queryForObject("""
                INSERT INTO pf_knowledge_document (file_name, sha256, title, publisher, origin)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """, Long.class, fileName, sha256, title, publisher, origin);
        for (int index = 0; index < chunks.size(); index++) {
            NewChunk chunk = chunks.get(index);
            database.update("""
                    INSERT INTO pf_knowledge_chunk (document_id, chunk_index, section, content, embedding)
                    VALUES (?, ?, ?, ?, CAST(? AS public.vector))
                    """, documentId, index, chunk.section(), chunk.content(), vectorLiteral(chunk.embedding()));
        }
    }

    public List<Hit> nearest(float[] query, int limit) {
        return database.query("""
                SELECT d.file_name, d.sha256, d.title, d.publisher, c.chunk_index, c.section, c.content,
                       c.embedding OPERATOR(public.<=>) CAST(? AS public.vector) AS distance
                FROM pf_knowledge_chunk c
                JOIN pf_knowledge_document d ON d.id = c.document_id
                ORDER BY distance
                LIMIT ?
                """, (row, index) -> new Hit(row.getString("file_name"), row.getString("sha256"), row.getString("title"),
                row.getString("publisher"), row.getInt("chunk_index"), row.getString("section"), row.getString("content"),
                row.getDouble("distance")), vectorLiteral(query), limit);
    }

    static String vectorLiteral(float[] vector) {
        StringJoiner joiner = new StringJoiner(",", "[", "]");
        for (float value : vector) {
            joiner.add(Float.toString(value));
        }
        return joiner.toString();
    }
}
