-- Ausführungsplan der dynamischen Fallsuche der Mitarbeitenden (Block 4, Auftragspunkt 5).
--
-- Die Abfragen entsprechen dem SQL, das Hibernate aus StaffCaseService (JPA Criteria API) erzeugt
-- (mitgeschnitten mit logging.level.org.hibernate.SQL=DEBUG). PREPARE/EXECUTE behält die Parameterbindung bei.
-- Alles läuft in einer Transaktion und wird zurückgerollt: Es bleiben keine Daten und keine Indizes zurück.
--
-- Aufruf (isolierte Testdatenbank, siehe src/test/README.md):
--   docker exec -i propertyflow-backend-test-postgres-1 psql -U propertyflow_test -d propertyflow_test < dev/database/staff-search-explain.sql

\set ON_ERROR_STOP on
\timing off
BEGIN;

-- 20'000 synthetische Fälle (keine echten Daten), 20 % abgeschlossen, Dringlichkeit gemischt.
INSERT INTO pf_case (id, title, original_unit, description, contact_email, received_at, last_tenant_contact_at,
                     status, initial_message_id, urgency, urgency_source)
SELECT gen_random_uuid()::text,
       (ARRAY['Heizung kalt', 'Glühbirne kaputt', 'Wasser tropft', 'Kühlschrank defekt', 'Waschmaschine läuft nicht',
              'Schimmel im Bad', 'Lärm Nachbarn', 'Fenster undicht', 'Storen klemmt', 'Abfluss verstopft',
              'Dampfabzug Filter', 'Türschloss defekt'])[1 + i % 12] || ' ' || i,
       'Musterstrasse ' || (i % 300) || ', Wohnung ' || (i % 12),
       (ARRAY['Seit gestern ist es kalt in der Wohnung.', 'Bitte um rasche Hilfe.', 'Das Problem besteht seit einer Woche.',
              'In der Küche ist etwas kaputt.', 'Im Badezimmer gibt es einen Mangel.'])[1 + i % 5],
       'mieter' || i || '@example.test',
       now() - (i % 400) * interval '1 day',
       now() - (i % 97) * interval '1 hour',
       CASE WHEN i % 5 = 0 THEN 'CLOSED'
            ELSE (ARRAY['RECEIVED', 'UNDER_CLARIFICATION', 'STAFF_REVIEW_REQUIRED', 'IN_PROGRESS', 'WAITING_FOR_TENANT'])[1 + i % 5] END,
       gen_random_uuid(),
       (ARRAY['CRITICAL', 'HIGH', 'NORMAL', 'NORMAL', 'LOW', NULL])[1 + i % 6],
       CASE WHEN i % 6 = 5 THEN NULL ELSE 'SYSTEM' END
FROM generate_series(1, 20000) AS i;
ANALYZE pf_case;

-- Standardliste: offene Fälle, sortiert nach Dringlichkeit und letztem Kontakt, erste Seite (50 + 1 Zeilen).
PREPARE list_page(varchar, int, int) AS
SELECT ce1_0.id, ce1_0.title, ce1_0.status, ce1_0.urgency, ce1_0.last_tenant_contact_at
FROM pf_case ce1_0
WHERE ce1_0.status <> $1
ORDER BY CASE ce1_0.urgency WHEN 'CRITICAL' THEN 1 WHEN 'HIGH' THEN 2 WHEN 'NORMAL' THEN 3 WHEN 'LOW' THEN 4 ELSE 0 END,
         ce1_0.last_tenant_contact_at, ce1_0.id
OFFSET $2 ROWS FETCH FIRST $3 ROWS ONLY;
PREPARE list_count(varchar) AS SELECT count(ce1_0.id) FROM pf_case ce1_0 WHERE ce1_0.status <> $1;

-- Suche mit einem Begriff: wie von Hibernate erzeugt (fünf Fallfelder und drei EXISTS-Unterabfragen).
PREPARE search_count(varchar, varchar) AS
SELECT count(ce1_0.id) FROM pf_case ce1_0
WHERE ce1_0.status <> $1 AND (
      regexp_replace(lower(ce1_0.id), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE ''
   OR regexp_replace(lower(ce1_0.title), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE ''
   OR regexp_replace(lower(ce1_0.original_unit), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE ''
   OR regexp_replace(lower(ce1_0.assigned_unit), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE ''
   OR regexp_replace(lower(ce1_0.description), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE ''
   OR EXISTS (SELECT 1 FROM pf_internal_memo ime1_0 WHERE ime1_0.case_id = ce1_0.id
              AND regexp_replace(lower(ime1_0.text), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE '')
   OR EXISTS (SELECT 1 FROM pf_tenant_message tme1_0 WHERE tme1_0.case_id = ce1_0.id
              AND regexp_replace(lower(tme1_0.body), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE '')
   OR EXISTS (SELECT 1 FROM pf_staff_message sme1_0 WHERE sme1_0.case_id = ce1_0.id
              AND regexp_replace(lower(sme1_0.body), '[^[:alnum:][:space:]]', '', 'g') LIKE $2 ESCAPE ''));

\echo '=== A Standardliste ohne Index ==='
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF, SUMMARY ON) EXECUTE list_page('CLOSED', 0, 51);
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF, SUMMARY ON) EXECUTE list_count('CLOSED');

\echo '=== B Suche «heizung» ohne Index ==='
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF, SUMMARY ON) EXECUTE search_count('CLOSED', '%heizung%');

-- Kandidat 1: Ausdrucksindex in Sortierreihenfolge der Standardliste.
CREATE INDEX ix_test_case_list_order ON pf_case (
    (CASE urgency WHEN 'CRITICAL' THEN 1 WHEN 'HIGH' THEN 2 WHEN 'NORMAL' THEN 3 WHEN 'LOW' THEN 4 ELSE 0 END),
    last_tenant_contact_at, id);
ANALYZE pf_case;
\echo '=== C Standardliste mit Ausdrucksindex ==='
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF, SUMMARY ON) EXECUTE list_page('CLOSED', 0, 51);

-- Kandidat 2: Trigramm-Index auf dem normalisierten Titel (pg_trgm unterstützt LIKE '%…%').
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX ix_test_case_title_trgm ON pf_case
    USING gin (regexp_replace(lower(title), '[^[:alnum:][:space:]]', '', 'g') gin_trgm_ops);
ANALYZE pf_case;
\echo '=== D Suche mit Trigramm-Index auf dem Titel (Abfrage unverändert) ==='
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF, SUMMARY ON) EXECUTE search_count('CLOSED', '%heizung%');
\echo '=== E Nur Titelbedingung, damit der Trigramm-Index überhaupt in Frage kommt ==='
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF, SUMMARY ON)
SELECT count(*) FROM pf_case WHERE regexp_replace(lower(title), '[^[:alnum:][:space:]]', '', 'g') LIKE '%heizung%';

ROLLBACK;
