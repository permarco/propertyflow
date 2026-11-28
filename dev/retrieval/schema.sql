-- Schema des Retrieval-Spikes. Getrennt von den Flyway-Migrationen des Produkts,
-- weil über die Übernahme ins Produkt erst nach der Evaluation entschieden wird.

CREATE EXTENSION IF NOT EXISTS vector;

-- Ein Eintrag pro freigegebenem Korpusdokument. Die Prüfsumme verbindet den Index
-- mit dem versionierten Manifest und steuert die Reindexierung.
CREATE TABLE retrieval_document (
    id          BIGSERIAL PRIMARY KEY,
    file_name   TEXT        NOT NULL UNIQUE,
    sha256      CHAR(64)    NOT NULL,
    publisher   TEXT        NOT NULL,
    origin      TEXT        NOT NULL,
    ingested_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Ein Chunking-Profil fasst alle Parameter zusammen, die das Ergebnis beeinflussen.
-- Ändert sich ein Parameter, entsteht ein neues Profil statt eines stillen Überschreibens.
CREATE TABLE retrieval_chunking_profile (
    name            TEXT PRIMARY KEY,
    strategy        TEXT    NOT NULL,
    target_words    INTEGER NOT NULL,
    overlap_words   INTEGER NOT NULL,
    embedding_model TEXT    NOT NULL,
    dimensions      INTEGER NOT NULL
);

CREATE TABLE retrieval_chunk (
    id           BIGSERIAL PRIMARY KEY,
    document_id  BIGINT  NOT NULL REFERENCES retrieval_document (id) ON DELETE CASCADE,
    profile_name TEXT    NOT NULL REFERENCES retrieval_chunking_profile (name) ON DELETE CASCADE,
    chunk_index  INTEGER NOT NULL,
    section      TEXT,
    content      TEXT    NOT NULL,
    embedding    vector(768) NOT NULL,
    -- Deutscher Volltextindex für die Stichwort- und Hybridsuche.
    search_vector tsvector GENERATED ALWAYS AS (to_tsvector('german', coalesce(section, '') || ' ' || content)) STORED,
    UNIQUE (document_id, profile_name, chunk_index)
);

CREATE INDEX retrieval_chunk_profile_idx ON retrieval_chunk (profile_name);
CREATE INDEX retrieval_chunk_search_idx ON retrieval_chunk USING gin (search_vector);
-- HNSW für Kosinusdistanz. Bei wenigen hundert Chunks wählt der Planer oft trotzdem
-- einen sequenziellen Scan; der Index zeigt den Weg für grössere Korpora.
CREATE INDEX retrieval_chunk_embedding_idx ON retrieval_chunk USING hnsw (embedding vector_cosine_ops);
