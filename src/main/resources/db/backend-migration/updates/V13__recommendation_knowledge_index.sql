-- Modul recommendation: Vektorindex für freigegebenes Wissen (ADR-007).
-- Der Index ist aus Manifest und Dokumenten jederzeit neu aufbaubar und enthält keine Falldaten.
-- Typ, Operatorklasse und Erweiterung sind ausdrücklich in public qualifiziert, damit die
-- Migration auch in isolierten Testschemata derselben Datenbank funktioniert.

CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;

CREATE TABLE pf_knowledge_document (
    id          bigserial    PRIMARY KEY,
    file_name   varchar(255) NOT NULL,
    sha256      char(64)     NOT NULL,
    title       varchar(255) NOT NULL,
    publisher   varchar(255) NOT NULL,
    origin      varchar(255) NOT NULL,
    indexed_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_pf_knowledge_document_file UNIQUE (file_name),
    CONSTRAINT ck_pf_knowledge_document_sha256 CHECK (sha256 ~ '^[0-9a-f]{64}$')
);

CREATE TABLE pf_knowledge_chunk (
    id          bigserial      PRIMARY KEY,
    document_id bigint         NOT NULL REFERENCES pf_knowledge_document (id) ON DELETE CASCADE,
    chunk_index integer        NOT NULL,
    section     varchar(255),
    content     text           NOT NULL,
    embedding   public.vector(768) NOT NULL,
    CONSTRAINT uq_pf_knowledge_chunk_position UNIQUE (document_id, chunk_index),
    CONSTRAINT ck_pf_knowledge_chunk_index CHECK (chunk_index >= 0)
);

-- HNSW für Kosinusdistanz. Bei wenigen hundert Abschnitten wählt PostgreSQL meist einen
-- sequenziellen Scan; der Index trägt erst bei grösserem Wissensbestand.
CREATE INDEX ix_pf_knowledge_chunk_embedding ON pf_knowledge_chunk
    USING hnsw (embedding public.vector_cosine_ops);
