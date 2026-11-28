# ER-Sicht des PropertyFlow-Backends

Stand 28.11.2026, Schema nach Migration V13 (58 Tabellen `pf_*` in PostgreSQL 16 mit pgvector).
Die Sicht zeigt die fachlichen Kerntabellen; Hilfs-, Befehls- und Audittabellen sind in Gruppen
zusammengefasst. Quelle: `information_schema` der Dev-Datenbank und die Flyway-Skripte unter
`src/main/resources/db/backend-migration` (Moduldateien V1–V5, Änderungen ab V6).

## Kernmodell

```mermaid
erDiagram
    pf_case ||--o{ pf_case_access : "Zugang (Fall-Link)"
    pf_case ||--o| pf_case_process : "führende Prozessinstanz"
    pf_case ||--o{ pf_case_process_history : "frühere Instanzen"
    pf_case ||--o{ pf_process_start_order : "Startauftrag (Outbox)"
    pf_case ||--o{ pf_tenant_message : "Mieternachricht"
    pf_case ||--o{ pf_staff_message : "Mitarbeiternachricht"
    pf_case ||--o{ pf_internal_memo : "interne Notiz"
    pf_case ||--o{ pf_conversation_evaluation : "KI-Auswertung"
    pf_case ||--o{ pf_case_status_event : "Statuswechsel"
    pf_case ||--o{ pf_urgency_event : "Dringlichkeitswechsel"
    pf_case ||--o{ pf_case_mail_order : "Mailauftrag (Outbox)"
    pf_case ||--o{ pf_mail_delivery : "Mailzustellung"
    pf_case_access ||--o{ pf_tenant_message : "eingereicht über"
    pf_process_start_order ||--o| pf_case_process : "registriert"
    pf_case_mail_order ||--o{ pf_mail_delivery : "zugestellt durch"
    pf_conversation_evaluation ||--o{ pf_urgency_event : "begründet"
    pf_knowledge_document ||--|{ pf_knowledge_chunk : "Abschnitte (ON DELETE CASCADE)"

    pf_case {
        varchar id PK
        varchar title
        text description
        varchar contact_email
        varchar status "8 Werte, CHECK"
        varchar urgency "LOW..CRITICAL, nullable"
        varchar urgency_source "SYSTEM|STAFF"
        bigint version "optimistische Sperre"
        bigint analysis_version
        timestamptz last_tenant_contact_at
    }
    pf_case_access {
        uuid id PK
        varchar case_id FK
    }
    pf_case_process {
        varchar case_id PK, FK
        bigint process_instance_key "Camunda"
        uuid start_order_id FK
    }
    pf_process_start_order {
        uuid id PK
        varchar case_id FK
        varchar state "PENDING|CONFIRMED|BLOCKED"
        int attempts
        uuid lease_id "Fencing"
        timestamptz lease_until
    }
    pf_tenant_message {
        uuid id PK
        varchar case_id FK
        uuid access_id FK
        varchar operation_id "Idempotenz, UNIQUE mit case_id"
        varchar state "PENDING|RECEIVED|PROCESSED|SUPERSEDED"
        boolean correlated "an Camunda übergeben"
        timestamptz next_delivery_at
    }
    pf_conversation_evaluation {
        uuid id PK
        varchar case_id FK
        bigint case_version
        uuid attempt_id
        varchar state "RUNNING|READY|APPLIED|..."
        text result_json "Analyse, Empfehlung, Abschluss"
    }
    pf_case_status_event {
        uuid id PK
        varchar case_id FK
        varchar from_status
        varchar to_status
        bigint case_version
        timestamptz occurred_at
    }
    pf_mail_delivery {
        uuid id PK
        varchar case_id FK
        varchar state
        int attempts
        uuid lease_id
        timestamptz lease_until
    }
    pf_knowledge_document {
        bigint id PK
        varchar file_name "UNIQUE"
        char sha256 "Freigabe über Manifest"
        varchar publisher
    }
    pf_knowledge_chunk {
        bigint id PK
        bigint document_id FK
        int chunk_index
        text content
        vector embedding "768, HNSW cosine"
    }
```

## Weitere Tabellengruppen

| Gruppe | Tabellen (Auswahl) | Beziehung |
| --- | --- | --- |
| Konten und Zugang (Modul `access`) | `pf_staff_account`, `pf_tenant_account`, `pf_account_audit`, `pf_access_verification`, `pf_access_audit`, OAuth-Tabellen | Mieterkonten sind nicht per Fremdschlüssel an Fälle gebunden; «Meine Fälle» ergibt sich aus der verifizierten Kontaktadresse. |
| Fallbefehle und Audit | `pf_case_data_command`, `pf_assignment_event`, `pf_follow_up_command`, `pf_staff_message_command`, `pf_case_review_signal` | Jede Mitarbeiteraktion ist ein persistenter, idempotenter Befehl (Operations-ID) mit eigenem Ereignis; viele Ereignistabellen verweisen auf den auslösenden Befehl. |
| Automatische Abklärung | `pf_automatic_entry`, `pf_automatic_question_batch`, `pf_clarification_question`, `pf_automatic_closure`, `pf_closure_publication` | Hängen an `pf_case_process` (Prozessinstanz) und `pf_conversation_evaluation`. |
| Warten und Wiedervorlage | `pf_case_wait`, `pf_wait_resolution`, `pf_wait_contact`, `pf_direct_follow_up` | Pro Wartephase ein Datensatz; Auflösung und Kontakte verweisen darauf. |
| Mail-Outbox | `pf_acceptance_mail_order`, `pf_case_mail_order`, `pf_message_mail_order`, `pf_urgency_mail_order`, `pf_staff_message_mail_order`, `pf_mail_delivery` | Fachlicher Auftrag in derselben Transaktion wie die Änderung; Zustellung mit Lease über `pf_mail_delivery`. |
| MCP | `pf_mcp_confirmation`, `pf_mcp_audit` | Freigaben von Nachrichten aus KI-Assistenten (ADR-006). |
| Wissensindex (V13) | `pf_knowledge_document`, `pf_knowledge_chunk` | Unabhängig von Fällen; nur freigegebene, öffentliche Dokumente (ADR-007). |

## Modellierungsentscheide

- **Fall als Aggregatwurzel:** 41 Tabellen verweisen per Fremdschlüssel direkt auf `pf_case`. Fachliche Zustandsänderungen sperren
  die Fallzeile (`version`, `SELECT … FOR UPDATE`) und prüfen Fallversion und führende Prozessinstanz.
- **Textuelle Fall-ID (`varchar`)**, intern UUID-Werte; Prozessinstanzen als `bigint` (Camunda-Schlüssel).
- **Wertebereiche in der Datenbank:** Status, Dringlichkeit und Zustände mit `CHECK`-Constraints, Konsistenz
  zusammengehöriger Felder ebenfalls (`(urgency IS NULL) = (urgency_source IS NULL)`).
- **Idempotenz im Schema:** eindeutige Operations-IDs je Fall (`uk_pf_tenant_message_operation`) machen
  wiederholtes Senden zu einem einzigen Datensatz.
- **KI-Ergebnis als JSON-Dokument** (`result_json`) in einer relationalen Tabelle: Struktur wechselt mit
  Prompt-Versionen, ausgewertet wird es nur als Ganzes; Version, Zustand und Fallbezug sind eigene Spalten.
- **Vektoren im selben Schema** (pgvector) statt eigener Vektordatenbank: ein Betriebssystem, Löschweg über
  `ON DELETE CASCADE` (ADR-007).
