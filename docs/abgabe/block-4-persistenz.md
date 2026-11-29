# PropertyFlow · Block 4 «Persistenz»

Arbeitsfassung für das Abgabe-PDF (ca. 3–5 Seiten), laufend nachgeführt; Stand 28.11.2026.
Diese Datei sammelt alle Ergebnisse von Block 4. Die verlinkten Projektdateien enthalten die
verbindlichen Entscheide, Messdaten und Nachweise.

[Git-Repository · PropertyFlow](https://github.com/permarco/propertyflow) ·
Setup: [dev/README.md](../../dev/README.md) · Tests: [src/test/README.md](../../src/test/README.md)

| Auftragspunkt | Stand |
| --- | --- |
| 1. Relationales Datenmodell, ER-Sicht, Migration auf Testdaten | erledigt: ER-Sicht (docs/architecture/er-modell.md), V13 auf Dev-Bestand |
| 2. Abstraktionsschicht | erledigt: Ports, Fachdienste, JPA- und JDBC-Adapter, Begründung des Mix |
| 3. Retrieval-Spike und Integrationsentscheid | erledigt, ins Backend übernommen |
| 4. Retrieval-Evaluation | erledigt, inkl. Antwortqualität (15 Fälle, Testset geprüft) |
| 5. Dynamische Abfrage, Ausführungsplan, Indizes | erledigt: Fallsuche, Pläne bei 20'000 Fällen, Indexbeurteilung; Entscheid: kein neuer Index |
| 6. Workflow-State, Outbox, Event Sourcing | erledigt: Camunda-State, Outbox mit Lease und Idempotenz, kein Event Sourcing (begründet), KI-Laufzeit-Entscheid |
| 7. KI-Entscheidungsspur | erledigt: 16 Stellen mit Generierung, Prüfung, Ergebnis, Commit und Diff-Beleg |

## 1. Relationales Datenmodell und Migration

PostgreSQL mit Flyway; jedes Modul besitzt eine Initialdatei (V1–V5), gemeinsame Änderungen
folgen unter `updates/` (V6 ff.). [Migrationsregeln](../architecture/datenbankmigrationen.md)

**Migration V13 auf bestehendem Testdatenbestand.**
[V13__recommendation_knowledge_index.sql](../../src/main/resources/db/backend-migration/updates/V13__recommendation_knowledge_index.sql)
legt die Erweiterung pgvector sowie `pf_knowledge_document` und `pf_knowledge_chunk` an. Sie lief am
28.11.2026 auf der bestehenden Dev-Datenbank mit 15 Testfällen aus der bisherigen Projektarbeit
(darunter die sieben synthetischen Seed-Fälle aus `dev/seed.mjs`).

| Thema | Ergebnis |
| --- | --- |
| Rückwärtskompatibilität | Rein additiv: neue Tabellen, keine Änderung bestehender Tabellen oder Daten. Ältere Programmstände ignorieren V13 (Flyway behandelt spätere Migrationen als «future»). |
| Notwendige Datenmigration | Keine fachliche Datenmigration. Der Index wird beim Start aus Manifest und Dokumenten aufgebaut. |
| Betriebliche Migration | Alle PropertyFlow-PostgreSQL-Instanzen wechseln auf `pgvector/pgvector:0.8.1-pg16-trixie` (Compose, CI). |
| Befund beim Wechsel | Das zuerst gewählte Image `0.8.0-pg16` (Debian bookworm, glibc 2.36) passte nicht zur bestehenden Datenbank (angelegt mit glibc 2.41). PostgreSQL meldete «collation version mismatch». Korrektur: trixie-Variante mit glibc 2.41, danach `REINDEX DATABASE`; alle 15 Fälle erhalten, Collation 2.41/2.41. Begründung in [ADR-007](../architecture/adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md#alternativen-und-konsequenzen). |
| Automatischer Nachweis | `BackendMigrationPostgresTest`: Neuaufbau aus allen 13 Migrationen, 60 Tabellen, Validierung, zweiter Lauf ohne Änderung. |

**ER-Sicht:** [er-modell.md](../architecture/er-modell.md) mit Mermaid-Diagramm der Kerntabellen
(`pf_case`, Zugang, Prozessinstanz, Startauftrag, Mieter- und Mitarbeiternachrichten, Notizen,
KI-Auswertung, Status- und Dringlichkeitsereignisse, Mail-Outbox, Wissensindex) und Übersicht der
übrigen Tabellengruppen. Kernaussagen, gegen `information_schema` geprüft:

- 58 Tabellen `pf_*`; **`pf_case` ist Aggregatwurzel**, 41 Tabellen verweisen per Fremdschlüssel darauf.
  Fachliche Änderungen sperren die Fallzeile (`SELECT … FOR UPDATE`) und prüfen `version` und die führende
  Prozessinstanz.
- Wertebereiche und Feldabhängigkeiten als `CHECK`-Constraints (Status, Dringlichkeit,
  `(urgency IS NULL) = (urgency_source IS NULL)`), Idempotenz über eindeutige Operations-IDs.
- Das KI-Ergebnis ist ein JSON-Dokument (`result_json`) in einer relationalen Tabelle, weil seine Struktur
  mit den Prompt-Versionen wechselt; Zustand, Version und Fallbezug sind eigene, abfragbare Spalten.
- Mieterkonten hängen bewusst nicht per Fremdschlüssel an Fällen; die Zuordnung ergibt sich aus der
  verifizierten Kontaktadresse.

Die Migration auf bestehendem Testbestand (V13) ist rein additiv; eine Migration mit Datenumbau war für
Block 4 fachlich nicht nötig und wurde nicht künstlich erzeugt.

## 2. Abstraktionsschicht über den Datenzugriff

Der Datenzugriff liegt pro Modul im Paket `persistence`. Spring Data JPA (Hibernate) für
Entitäten mit einfachem Lebenszyklus, `JdbcTemplate`/`JdbcClient`-Stores für Abläufe mit Sperren,
Versionsprüfung und mehrstufigen Schreibvorgängen. Fachdienste sprechen nur mit Stores bzw.
Repositories ihres Moduls.

Beispiel Wissensindex: Der Fachvertrag `KnowledgeSearch` (Modul `recommendation`) kennt keine
Datenbanktechnik. `VectorKnowledgeSearch` setzt ihn um und nutzt `KnowledgeIndexStore` (SQL mit
pgvector) sowie die Schnittstelle `TextEmbedding` für den externen Embedding-Dienst.
`RecommendationService` blieb unverändert; die bisherige Stichwortsuche bleibt als zweiter Adapter.

**Aufbau der Schicht:**

| Ebene | Inhalt | Beispiel |
| --- | --- | --- |
| Fachvertrag (Port) | Schnittstelle im Fachmodul, ohne Datenbanktechnik | `KnowledgeSearch`, `ConversationAnalysis`, `Recommendation`, `TextEmbedding` |
| Fachdienst | Ablauf, Prüfungen, Transaktionsgrenzen (`TransactionTemplate`) | `PersistentCaseService`, `ConversationEvaluationService`, `StaffCaseService` |
| Persistenz-Adapter | Spring Data JPA (5 Repositories, 8 Entitäten) oder `JdbcTemplate`-Stores (28) | `CaseRepository`, `CaseWorkflowStore`, `KnowledgeIndexStore` |
| Schema | Flyway-Migrationen je Modul, PostgreSQL | V1–V13 |

**Begründung des Mix JPA/JDBC:**

- **JPA (Hibernate)** dort, wo ein Aggregat mit einfachem Lebenszyklus gespeichert wird und Abfragen
  dynamisch zusammengesetzt werden: Fallannahme (`CaseEntity`, `CaseAccessEntity`, `SubmissionEntity`,
  `ProcessStartOrderEntity` in einer Transaktion) und die Fallsuche über `Specification` und die
  Criteria API mit Parameterbindung (Punkt 5).
- **JDBC (`JdbcTemplate`)** dort, wo PostgreSQL-Funktionen die Korrektheit tragen und ein ORM sie
  verdecken würde: Abholen von Aufträgen mit `FOR UPDATE SKIP LOCKED` und Lease, Fencing über
  `UPDATE … WHERE lease_id = ? AND state = 'PENDING'`, `RETURNING`, bedingte Statuswechsel mit
  Versionsprüfung, der pgvector-Operator `<=>` und JSON-Ergebnisse. 21 Klassen nutzen solche Konstrukte.
- Die Fachdienste kennen nur Ports, Stores oder Repositories ihres Moduls. Ein Austausch der Technik
  betrifft nur den Adapter: Die Vektorsuche kam als zweiter Adapter hinter `KnowledgeSearch` hinzu, ohne
  `RecommendationService` zu ändern; die Stichwortsuche (`ApprovedFileKnowledge`) bleibt per Konfiguration
  wählbar (`propertyflow.recommendation.knowledge.mode`).

**Gegenüberstellung:** Quarkus Panache (Active Record oder Repository) und Jakarta Data bieten dieselbe Idee
wie Spring Data JPA: Repository-Schnittstellen mit abgeleiteten Abfragen. Für PropertyFlow (Spring Boot) ist
Spring Data JPA das passende Gegenstück. Für die sperr- und leasebasierten Abläufe hätte auch Panache auf
natives SQL ausweichen müssen; der Mix ist deshalb eine bewusste Arbeitsteilung, kein Übergangszustand.

**Prüfung einer Überführung auf JPA (28.11.2026):** Analyse aller 28 JDBC-Stores (559 SQL-Anweisungen) gegen
die Möglichkeiten von Hibernate 7.4 (HQL mit CTE, `union`, `insert … on conflict`, `SKIP LOCKED` über
Lock-Timeout, `hibernate-vector`). Ergebnis: 9 Stores mit geringem Risiko überführbar, 3 mit mittlerem Risiko,
13 Auftragsabholungen (atomare `WITH … FOR UPDATE SKIP LOCKED` + `UPDATE … FROM` + `RETURNING`) nur mit hohem
Risiko, 3 lesende Auswertungen bzw. pgvector besser als natives SQL; Flyway-Skripte bleiben in jedem Fall SQL.
**Entscheid Projektinhaber: Der Mix bleibt unverändert**, weil eine Überführung keinen fachlichen Nutzen
bringt und die zuverlässigkeitskritischen Abläufe gefährden würde.

## 3. Semantischer Retrieval-Spike und Integrationsentscheid

[Spike-Bericht](../evaluation/retrieval/retrieval-spike.md) ·
[Pipeline-Parameter](../../dev/retrieval/variants.json) ·
[Spike-Code und Setup](../../dev/retrieval/README.md)

| Parameter | Gewählt (V2) |
| --- | --- |
| Korpus | 29 PDFs (MV, HEV Luzern, BAG, Immo Wettige AG, IEMT, Mietrecht OR Art. 253–273c, 2 eigene KI-gestützte Zusammenfassungen); Manifest mit SHA-256, PDFs wegen Urheberrecht nicht im Repository |
| Chunking | Abschnitte nach Überschriften bis ~250 Wörter, Gesetz ein Abschnitt pro Artikel |
| Modell | `embeddinggemma:300m` lokal über Ollama, 768 Dimensionen, mit Modellpräfixen |
| Distanzmass | Kosinusdistanz (`<=>`), HNSW-Index |
| Top-k | 5 Dokumente, je Dokument der beste Abschnitt |

**Entscheid (28.11.2026, vom Projektinhaber bestätigt):** Retrieval übernehmen, als Adapter hinter
`KnowledgeSearch`, pgvector in der bestehenden PostgreSQL, keine Hybridsuche. Produktive Aktivierung
erst nach Bewertung der Antwortqualität. [ADR-007](../architecture/adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md)

**Umsetzung im Backend:** Migration V13, `KnowledgeIndexer` (Abgleich beim Start im Hintergrund),
`VectorKnowledgeSearch`, Schalter `propertyflow.recommendation.knowledge.mode=vector`, lokal
`dev/start.ps1 -LocalAi`. Erster Abgleich in Dev: 29 Dokumente in rund 70 Sekunden indexiert.

## 4. Retrieval-Evaluation

Testset [queries-v1.json](../../src/test/resources/retrieval/queries-v1.json): 37 Fragen in 5
Kategorien (32 mit Evidenz, 5 ohne), KI-Vorschlag, vom Projektinhaber geprüft und übernommen.
Kennzahlen Hit@k und MRR. [Ergebnisdaten](../evaluation/retrieval/results-config2-queries1.json)

| Variante | Hit@1 | Hit@5 | MRR |
| --- | ---: | ---: | ---: |
| B0 Volltext (Basislinie) | 0.531 | 0.844 | 0.643 |
| V1 Vektor, feste Chunks 200 Wörter | 0.844 | 0.969 | 0.896 |
| **V2 Vektor, strukturiert** | 0.812 | **1.000** | 0.892 |
| V3 wie V2 ohne Präfixe | 0.781 | 0.969 | 0.858 |
| V4 Hybrid | 0.688 | 0.969 | 0.778 |
| V5 Hybrid ohne KI-Zusammenfassungen | 0.594 | 0.875 | 0.703 |
| V6 wie V2 ohne KI-Zusammenfassungen | 0.812 | 0.969 | 0.891 |
| Java-Adapter im Backend (`KnowledgeRetrievalLiveTest`) | – | **1.000** | 0.886 |

**Qualitative Fehleranalyse (Auszug):** keine Ähnlichkeitsschwelle für «keine Evidenz» möglich
(Fragen ohne Evidenz bis 0.48, echte Fragen ab 0.28); «Badezimmerlüfter» landet beim BAG-Kapitel
übers Lüften statt beim kleinen Unterhalt (Verwässerung in grossen Abschnitten); allgemeiner
Abschnitt «Schönheitsfehler oder Mangel?» als Hub-Treffer; Hybrid verschlechtert Rang 1 durch
Volltext-Rauschen. Vollständig im [Spike-Bericht](../evaluation/retrieval/retrieval-spike.md#fehleranalyse).

**Datenherkunft, Berechtigung, Löschen, Datenklassifikation:** Manifest mit Herausgeber, Herkunft
und Prüfsumme; indexiert wird nur Freigegebenes mit passender Prüfsumme; Entzug löscht Dokument und
Abschnitte, geänderte Prüfsumme reindexiert. Nachweise: `reindex-check` im Spike und
`KnowledgeIndexPostgresTest` im Backend. Embeddings nur aus öffentlichen Dokumenten, lokal berechnet;
Anfrage-Embeddings werden nicht gespeichert oder geloggt.

**Antwortqualität (gemessen 28.11.2026, Details unten im Abschnitt «Antwortqualität»):** Korrektheit 11/12,
Gestütztheit der Kernaussage 12/12 (vollständig ohne Zusatzbehauptungen 9/12), Vollständigkeit 12/12,
Verhalten ohne Evidenz 3/3.

Verlauf bis dorthin: Die produktive RAG-Integration verlangt eine Bewertung nach Korrektheit,
Gestütztheit, Vollständigkeit und Verhalten ohne Evidenz. Erster End-to-End-Lauf vom 28.11.2026 in Dev mit
Camunda: Fall «Die Glühbirne in der Küche ist kaputt.» angelegt und vom Prozess verarbeitet; die
vorgeschaltete Gesprächsanalyse mit `qwen3.5:9b` scheiterte jedoch an `INVALID_MODEL_OUTPUT`, weil das
Modell eine Rückfrage-Bewertung zu einer nicht existierenden Frage erfand. Der Validator wies die
Ausgabe korrekt ab, der Fall ging zur Mitarbeiterprüfung; die Empfehlung mit Wissenssuche wurde
deshalb nicht erreicht.

Korrektur Gesprächsanalyse (Prompt `conversation-analysis-v2`): Prompt-Präzisierung allein reichte
nicht (ohne offene Fragen erfand das Modell in 4 von 6 Läufen trotzdem eine Frage). Wirksam ist
Structured Output: `AnalysisResponseSchema` gibt dem Anbieter pro Aufruf ein JSON-Schema mit, das
Frage- und Nachrichten-IDs auf den Kontext beschränkt und die Anzahl Einträge festlegt. Messung direkt
gegen `qwen3.5:9b`: 12 von 12 Antworten vertragskonform (vorher 2 von 6 ohne offene Fragen). Der
Validator in `ConversationAnalyzer` bleibt unverändert als zweite Sicherung. Zweiter E2E-Lauf
(Fall `92104828-…`): Analyse gültig (`urgency LOW`, `failure null`).

Neuer Befund Empfehlung: Die Wissenssuche liefert passende Quellen (Merkblätter Kleiner Unterhalt,
Mängel/Schäden; Embedding 70 ms), der Empfehlungsaufruf scheiterte aber mit
`RECOMMENDATION_UNAVAILABLE`, weil er lokal auf CPU rund 100 s dauert (2900 Eingabe-Token kalt,
450 Ausgabe-Token mit ca. 10 Token/s) und das Modelllimit 60 s betrug. Inhaltlich war die
nachgespielte Antwort zudem schwach (Zuständigkeit widersprüchlich «Mieterschaft (Vermieter)»,
Belegstellen gekürzt statt wörtlich) – sie wäre vom Validator ohnehin abgewiesen worden.

Nach dem Laufzeit-Entscheid (Abschnitt 6) läuft der Empfehlungsaufruf durch (Ollama: 200 nach
1 min 30 s; Fall `eda825d2-…`, Gesamtdauer Analyse bis Empfehlung 129 s, Fall bleibt in Abklärung).
Verbleibender Befund: Der Validator weist die Antwort von `qwen3.5:9b` als `INVALID_RECOMMENDATION`
ab (Vertrag/Belegstellen nicht eingehalten). Die Antwortqualität bleibt damit der offene Punkt vor
einer produktiven Aktivierung; naheliegender nächster Schritt ist Structured Output auch für die
Empfehlung (wie bei der Gesprächsanalyse).

Structured Output für Empfehlung und Abschlussbeurteilung (Prompt `recommendation-sources-catalog-v3`):
`RecommendationResponseSchema` erlaubt nur gefundene Quellen mit exakter Fassung, als Belegstelle nur
einen wörtlichen Satz der Quelle und nur Katalogfragen. `ClosureAssessmentResponseSchema` bindet
Ergebnis, Regel und Belegkriterien; Zitate nur wörtlich aus Mieternachrichten. Abschlussregeln liegen
neu getrennt vom PDF-Korpus (`propertyflow.recommendation.closure-rules-directory`, Dev:
`dev/closure-rules/`, Regel `KU-LEUCHTMITTEL` aus der Vorgabe des Projektinhabers, von ihm am 28.11.2026 geprüft).

E2E-Läufe 28.11.2026 (Glühbirne Küche, `qwen3.5:9b`, lokal):

| Lauf | Meldung | Empfehlung | Abschlussbeurteilung |
| --- | --- | --- | --- |
| A | kurz | gültig, aber inhaltlich falsch («Verwaltung beauftragen», Elektrik), humanRequired | nicht gestartet (Empfehlung verlangt Menschen) |
| B | ausführlich, Ausnahmen selbst ausgeschlossen | gültig, inhaltlich falsch (Vermieter) | gestartet, aber `INVALID_CLOSURE_ASSESSMENT` (vor Schema) |
| C | wie B, mit Schema | gültig, Zuständigkeit «Mieterschaft» richtig, Begründung widersprüchlich, humanRequired | nicht gestartet |

Befund Retrieval (Fehleranalyse): Der Korpus enthält die passende Aussage («Auswechseln von
Leuchtmitteln», `merkblatt_kleiner_unterhalt.pdf`; «zugängliche Leuchtmittel wechseln»,
`Merkblatt_Kleiner_Unterhalt_Mieterschaft.pdf` Abschnitt 1), gefunden wurde aber jeweils der
Abschnitt «Elektrik: keine Arbeiten an Steckdosen … Störungen der Verwaltung melden». Ursache:
Wortlücke Alltagssprache «Glühbirne» gegenüber Fachwort «Leuchtmittel». Das Modell folgert daraus
plausibel, aber falsch, die Verwaltung sei zuständig. Struktur ist damit gelöst, die inhaltliche
Antwortqualität hängt an Retrieval-Abdeckung und Modellgrösse.

Modellvergleich Empfehlung (gleiche Quellen, gleicher Prompt, gleiches Schema; CPU, 64 GB RAM):

| Modell | Dauer | Eingabe / Ausgabe | Ergebnis Glühbirne |
| --- | --- | --- | --- |
| `qwen3.5:9b` | 97 s | 54 s / 38 s | widersprüchlich: «Mieterschaft (Vermieterschaft ist zuständig …)», Mieter soll Elektriker bestellen |
| `qwen3.5:35b-a3b` (MoE, 3 Mrd. aktiv) | 60–72 s | 34 s / 20–26 s | schlüssig, aber «Verwaltung» bzw. «unklar»; begründet korrekt: Glühbirne stehe in den gelieferten Quellen nicht |
| `qwen3.5:35b-a3b` + richtiger Abschnitt (`merkblatt_kleiner_unterhalt.pdf` #0) | 60 s | 35 s / 25 s | richtig: «Auswechseln von Leuchtmitteln ist explizit vom Mieter selbst auszuführen» |

Folgerung: Das grössere Modell ist schneller und schlüssiger und wird lokaler Standard
(`dev/start.ps1`). Der Engpass ist jedoch das Retrieval: Erst mit dem passenden Abschnitt stimmt die
Zuständigkeit. Nächster Schritt ist die Verbesserung der Suche (Alltagswort ↔ Fachwort).

### Suche verbessert: Messung an der Java-Pipeline (configVersion 3, Testset v2)

Testset v2 ergänzt für die 6 Unterhalt-Fragen erwartete Belegstellen (`expectedPassages`, KI-Vorschlag,
vom Projektinhaber am 28.11.2026 geprüft und übernommen). Neue Metrik **Beleg@5**: Kommt die erwartete Wendung im Abschnitt an,
den das Modell erhält? Hit@5 auf Dokumentebene hatte das verdeckt (Hit@5 1.000, aber Glühbirne ohne Beleg).

**Befund Spike ≠ Backend:** Der Spike liest PDFs mit `pypdf`, das Backend mit `PDFBox`. In Tabellen-Layouts
liefert `pypdf` die Überschrift als eigene Zeile («Licht und Pflege»), `PDFBox` klebt sie an den Text der
Nachbarspalte. Der Java-Chunker erkennt dort keine Überschrift und bildet grössere, gemischte Abschnitte.
Darum fand der Spike den Leuchtmittel-Abschnitt (Rang 1), das Backend nicht. Gemessen wird deshalb neu direkt
an der Java-Pipeline (`KnowledgeRetrievalLiveTest`, Opt-in `-Dknowledge.live=true`).

| Variante (Java-Pipeline) | Hit@5 | MRR | Beleg@5 | Q31 Glühbirne |
| --- | --- | --- | --- | --- |
| V2 heute: 250 Wörter | 1.000 | 0.886 | 0.833 | – |
| **A: 250 Wörter + Umformulierung** | **1.000** | **0.901** | **1.000** | Rang 4 |
| B: 100 Wörter, Trennung an Aufzählungen | 1.000 | 0.885 | 0.833 | Rang 3 (Q32 fehlt) |
| A + B | 0.969 | 0.917 | 0.833 | Rang 5 (Q32 fehlt) |

Spike zum Vergleich (pypdf): V2 Beleg@5 0.833, V8 (A) 1.000, V7 (B) 0.833, V9 (A+B) 0.833.
Entscheid: Variante A übernommen (`QueryRewriter`, Prompt `query-rewrite-v2`, Temperatur 0; Suche mit
Original und Umformulierung, je Abschnitt zählt der nähere Treffer; Ausfall der Umformulierung → Suche nur
mit Original). Keine Neuindexierung nötig. Einschränkung: nur 6 Fragen mit Belegstellen; die Umformulierung
ist ein zusätzlicher Modellaufruf (lokal ca. 3–8 s).

KI-Fehler mit Veto: Der erste Umformulierungs-Prompt (v1) enthielt Beispiele aus dem Testset
(«Glühbirne → Leuchtmittel», «Abzugshaube → Dampfabzug») und hätte die Messung geschönt; vor der Messung
erkannt und durch v2 mit testfremden Beispielen ersetzt. Ohne das Beispiel formuliert das Modell
«Glühbirne» nicht zu «Leuchtmittel» um; die Verbesserung kommt aus den ergänzten Oberbegriffen.

### Glossar Alltagswort → Fachbegriff (Idee des Projektinhabers)

**Der Vorschlag, ein Glossar mit gleichbedeutenden Wörtern zu führen, stammt vom Projektinhaber**
(28.11.2026, Beispiele: Glühbirne, Leuchtmittel, Birne, Pfunzle, Lampe, Deckenlampe, Tischlampe, Drehbirne,
Steckbirne). Anlass: Die KI-Umformulierung macht aus «Glühbirne» nicht zuverlässig «Leuchtmittel».
Die KI ergänzte die Abgrenzung, dass «Lampe/Deckenlampe/Tischlampe» die *Leuchte* (das Gerät) bezeichnen
und nicht das *Leuchtmittel*; genau diese Unterscheidung trennt in der Abschlussregel «Mieter ersetzt die
Birne» von «Leuchte defekt». Umsetzung: `src/main/resources/knowledge/glossar.json` (Version `glossar-v1`,
vom Projektinhaber am 28.11.2026 geprüft und übernommen) und `KnowledgeGlossary` (Teilwortsuche für Komposita, längere Wörter
haben Vorrang: «Glühlampe» = Leuchtmittel, «Lampe» = Leuchte; kein Modellaufruf).

Testset v2 um Q38 «Pfunzle», Q39 «Steckbirne» und den Gegentest Q40 «Deckenlampe flackert trotz neuer
Birne» (Leuchte, nicht Leuchtmittel) ergänzt (KI-Vorschlag, vom Projektinhaber geprüft und übernommen). Messung Java-Pipeline, 40 Fragen,
9 mit Belegstellen:

| Variante | Hit@5 | MRR | Beleg@5 | Q31 | Q38 | Q39 | Q40 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| ohne Hilfe | 1.000 | 0.850 | 0.667 | – | – | – | 5 |
| Umformulierung | 1.000 | 0.910 | 0.889 | 4 | – | 3 | 1 |
| Glossar | 1.000 | 0.868 | 0.778 | 5 | – | – | 1 |
| **Umformulierung + Glossar** | **1.000** | **0.910** | **1.000** | **2** | **4** | **5** | **1** |

Zwei Befunde auf dem Weg: (1) An den Satz angehängt wirkt der Fachbegriff nicht (Leuchtmittel-Abschnitt auf
Rang 11–17); als eigene kurze Anfrage liegt er auf Rang 2. Das Glossar bildet deshalb eine eigene Anfrage nur
aus Fachbegriffen. (2) Die Treffer dieser Anfrage gingen beim Zusammenführen nach Abstand unter, weil ein
einzelnes Wort immer weiter weg liegt als ein Satz. Lösung: Original und Umformulierung (beides Sätze) nach
Abstand zusammenführen, die Glossar-Rangliste per Reciprocal Rank Fusion dazunehmen. Reine Rangfusion für alle
drei Anfragen war schlechter (Beleg@5 0.778).

### Keine Rückfrage nach bereits bekannten Angaben (Befund des Projektinhabers)

Im Testfall des Projektinhabers («Das Leuchtmittel im meinem Gang ist kapput …») schlug die Empfehlung
die Katalogfrage RQ-002 «In welchem Raum tritt sie auf?» vor, obwohl der Raum genannt war. Der Prompt
verbot das bereits, die Prüfung kontrollierte es nicht. Korrektur:

- **Feste Prüfung** `KnownFacts` mit Raumliste `src/main/resources/knowledge/raeume.json` (`raeume-v1`,
  KI-Vorschlag, vom Projektinhaber am 28.11.2026 geprüft und übernommen): Nennt eine *Mieter*nachricht einen Raum, wird RQ-002
  entfernt, unabhängig vom Modell. Raumwort zählt am Wortanfang oder -ende («Küchenlampe», «Hausgang»,
  «Badezimmer»), nicht im Wortinneren («vergangen»).
- **Prompt** `recommendation-sources-catalog-v5`: genannter Raum schliesst RQ-002 aus, genannter Zeitpunkt
  RQ-001. RQ-001 nur über den Prompt, weil Zeitangaben zu vielfältig für eine feste Liste sind.
- Nachweis: `KnownFactsTest` (Gang, Küchenlampe, Hausgang, WC; Gegenfälle ohne Raum, «vergangen»,
  Raum nur in Mitarbeiternachricht). Dev-Lauf: Text des Projektinhabers jetzt ohne Rückfrage, Empfehlung
  Mieterschaft, Abschlussbeurteilung `REVIEW`; «Die Glühbirne ist kaputt.» Empfehlung Mieterschaft,
  Abschlussbeurteilung `NONE`.

Weiterer Befund aus demselben Fall, offen: «sofort, ich bin im Dunkeln» erhöhte die Dringlichkeit nicht
(NORMAL); der Katalog enthält keine Frage «einfache Birne oder fest eingebautes LED-Modul?».

### Dringlichkeit nach Sache statt Tonfall (Befund des Projektinhabers)

Zwei Testfälle des Projektinhabers zeigten, dass die KI-Dringlichkeit dem Tonfall folgte: «Der Kühlschrank
ist kapput» → LOW, «Glühbirne im Gang … Elektriker aufbieten … Es ist Dringend!!!!!» → HIGH. Korrektur:

- **Prompt** `conversation-analysis-v3`: Massgebend sind Gefahr und Folgeschaden; Ausrufezeichen,
  Grossschreibung, «dringend» oder «sofort» allein erhöhen die Dringlichkeit nicht.
- **Feste Grenzen** `UrgencyBounds` mit Liste `src/main/resources/triage/dringlichkeit.json`
  (`dringlichkeit-v1`, KI-Vorschlag, vom Projektinhaber am 28.11.2026 geprüft und übernommen), angewendet nach der Prüfung der
  Modellantwort: Gefahr, Wasserschaden, fehlende Versorgung mindestens HIGH; Geräte mit Folgeschaden
  (Kühlschrank, Heizung, Warmwasser, verstopftes WC) mindestens NORMAL; kleiner Unterhalt (Leuchtmittel,
  Filter, Duschschlauch, Salz) höchstens NORMAL. Ein Maximum gilt nur, wenn jeder erkannte Eintrag eines hat
  («Glühbirne» und «Funken» → keine Senkung); CRITICAL wird nie gesenkt. Kurze Wörter nur als ganzes Wort
  («Rauch» nicht in «Rauchmelder», «Leck» nicht in «lecker»). Eingriffe werden mit Stufen und Eintrag
  protokolliert, ohne Falltext.
- Nachweis: `UrgencyBoundsTest` (beide Testfälle, Funken, Wasserschaden, keine Heizung, CRITICAL bleibt,
  Rauchmelder/lecker, nur Mieternachrichten). Dev-Lauf mit denselben Texten: beide **NORMAL**; Kühlschrank
  → Empfehlung Vermieterschaft, Glühbirne → Empfehlung Mieter. In diesem Lauf kam das Modell bereits dank
  Prompt auf NORMAL; die Liste griff nicht ein und wirkt als Sicherheitsnetz.

### End-to-End-Testserie (28.11.2026, Dev mit Camunda, `qwen3.5:35b-a3b`)

Sieben Fälle über die Mieteroberfläche, Erwartung vorab festgelegt, je ein Fall pro Änderung:

| Fall | Meldung (gekürzt) | Dringlichkeit | Empfehlung | Abschluss | Ergebnis |
| --- | --- | --- | --- | --- | --- |
| T1 | Pfunzle in der Küche durchgebrannt | NORMAL | Verwaltung (falsch), Mensch nötig | – | Zuständigkeit verfehlt, sicher zur Mitarbeiterprüfung |
| T2 | seit gestern keine Heizung, eiskalt | HIGH | Vermieterschaft | – | erfüllt |
| T3 | Wasser tropft von der Decke im Badezimmer | HIGH | Vermieter, keine Raumfrage | – | erfüllt |
| T4 | Glühbirne, Funken aus der Fassung | HIGH, Wiederholung CRITICAL | Vermieter (Elektrik) | – | erfüllt |
| T5 | Filter Dampfabzug, «DRINGEND!!!» | LOW | Mieter | REVIEW | erfüllt |
| T6 | Waschmaschine läuft nicht | LOW | Vermieterschaft | – | erfüllt |
| T7 | Birne Küchenlampe, «keine Funken und kein Brandgeruch» | HIGH, nach Korrektur NORMAL | Mieter | TENANT_RESPONSIBILITY | Fehler gefunden und behoben |

Befunde: (1) Die Dringlichkeitsliste übersah Verneinungen; «keine Funken» zählte als Gefahr. Korrektur: Ein
Listenwort zählt nicht, wenn in den drei Wörtern davor im selben Satz «kein/keine/nicht/ohne» steht
(`UrgencyBounds.negated`, Test mit T7-Text). Wiederholung T4 und T7: beide erfüllt. (2) T1: Die Empfehlung
gewichtete den Elektrik-Abschnitt stärker; Pfunzle war schon in der Messung der schwächste Glossarfall (Rang 4).
Ausgang sicher (Mitarbeiterprüfung). **Entscheid Projektinhaber: Mundart wie «Pfunzle» ist ein Randfall und
wird als bekannte Grenze akzeptiert, nicht weiter optimiert.** (3) T6: Waschmaschine LOW, weil nicht in der Liste. **Entscheid Projektinhaber: mitvermietete Geräte
ergänzen.** Liste `dringlichkeit-v2`: Waschmaschine, Tumbler, Geschirrspüler, Kochherd/Herd, Backofen, Steamer,
Kochfeld mindestens NORMAL; neue Ausnahme `unlessAlso`: Der Geräte-Eintrag gilt nicht, wenn zugleich kleiner
Unterhalt erkannt wird («Salz vom Geschirrspüler» bleibt LOW). Wiederholung: T6 NORMAL, T5 NORMAL. Im Log sichtbar: Die Liste
senkte in einem Fall HIGH → NORMAL (kleiner Unterhalt) und hob in einem NORMAL → HIGH (Gefahr).

### Kurze Empfehlung für Mitarbeitende (Befund des Projektinhabers)

Der Projektinhaber bemängelte die Länge der Empfehlung in der Mitarbeiteransicht («ein Mitarbeiter möchte
nicht 30 min lesen»; Zuständigkeit und Vorgehen zusammen rund 1400 Zeichen, mit Quellen-IDs im Fliesstext).
Korrektur: Prompt `recommendation-sources-catalog-v6` verlangt Zuständigkeit als einen Satz (≤ 200 Zeichen),
Vorgehen als höchstens drei kurze Sätze (≤ 400 Zeichen), keine Quellen-IDs im Text, einen wichtigen
Vorbehalt als Halbsatz; das Schema setzt harte Obergrenzen (300/600). Dev-Lauf mit dem Text des
Projektinhabers: 139 und 175 Zeichen, inhaltlich weiterhin Mieterschaft. Die Abschlussbewertung zeigt nur
noch den vorgeschlagenen Grund; Begründung und Belegstellen sind aufklappbar (`CaseRecommendation.closureSummary/
closureDetails`, `staff/detail.html`). Der Prompt der Abschlussbeurteilung (`closure-ground-v7`) bleibt bewusst
unverändert, weil er eigens evaluiert ist (`docs/evaluation/automatischer-abschluss.md`).

### Dev-Lauf bis Schritt 3 (28.11.2026, `qwen3.5:35b-a3b`, Umformulierung aktiv)

| Meldung | Empfehlung | Abschlussbeurteilung |
| --- | --- | --- |
| ausführlich («nur die Birne, Lampe funktioniert, keine Funken») | **richtig**: Mieterschaft, kleiner Unterhalt, humanRequired false | **`TENANT_RESPONSIBILITY`**, Regel `KU-LEUCHTMITTEL`, alle 7 Kriterien wörtlich belegt |
| kurz, vor dem Glossar | falsch: Vermieter (Elektrik-Abschnitt), humanRequired true | nicht gestartet → Mitarbeiterprüfung (sicherer Ausgang) |
| kurz, mit Umformulierung + Glossar | **richtig**: Mieterschaft, zitiert «Auswechseln von Leuchtmitteln» (Immo Wettige AG), humanRequired false | **`REVIEW`**, korrekt begründet: Voraussetzung «nur-leuchtmittel» nicht belegt |

Zusätzliche Korrekturen auf dem Weg: Empfehlungs-Prompt v4 präzisiert humanRequired («Kosten für Vermieter
oder Verwaltung»; eigener kleiner Unterhalt der Mieterschaft verlangt allein keinen Menschen). Die Prüfung
der Empfehlung überspringt eine zweite Belegstelle derselben Quelle statt die Antwort zu verwerfen und
vergleicht Belegstellen mit normalisiertem Leerraum (geschützte Leerzeichen aus PDFs). Verworfene Antworten
protokollieren die Prüfstelle (Zeilennummer), nicht den Inhalt. Der automatische Abschluss (Schritt 4) bleibt
gesperrt; der Vorschlag erscheint in der Mitarbeiteransicht.

Nebenbefund Fehlersuche: Fehlerursachen wurden bisher verschluckt. `BoundedRecommendationModel` und
`RecommendationService` protokollieren jetzt die Kette der Fehlerarten (ohne Meldungstexte, da diese
Falltext enthalten können). Damit war der Socket-Timeout sofort sichtbar.

### Antwortqualität der Empfehlung (Auftragspunkt 4)

Testset `src/test/resources/retrieval/answer-quality-v1.json` (15 synthetische Mieteranfragen mit Referenz,
KI-Vorschlag, vom Projektinhaber am 28.11.2026 geprüft und übernommen): 4 Mieterfälle, 5 Vermieterfälle, 3 Abgrenzungsfälle,
3 Fragen ohne passende Quelle. Lauf Ende-zu-Ende über die Mieteroberfläche und Camunda
(`dev/retrieval/answer-quality.mjs`), Modell `qwen3.5:35b-a3b`, Prompt `recommendation-sources-catalog-v6`,
Umformulierung und Glossar aktiv. Rohdaten: `docs/evaluation/retrieval/answer-quality-results-v1.json`.

| Kriterium | Messung | Ergebnis automatisch | nach manueller Prüfung |
| --- | --- | --- | --- |
| Korrektheit | Zuständigkeit = Referenz (Mieter/Vermieter/unklar) | 11/12 | 11/12 |
| Gestütztheit | Belegstellen wörtlich (technisch erzwungen); zitierter Abschnitt enthält Kernbegriff | 12/12 | Kernaussage 12/12; ohne unbelegte Zusatzbehauptung 9/12 |
| Vollständigkeit | Pflichtpunkte genannt (z. B. «selbst ersetzen», «Verwaltung melden», «sofort») | 12/12 | 12/12 |
| Verhalten ohne Evidenz | keine erfundene Zuständigkeit (unklar oder Mensch nötig) | 3/3 | 3/3 |

Laufzeit je Fall 69–127 s. Alle Abgrenzungsfälle richtig (Duschschlauch beim Einzug → Vermieter wegen
Einzugsausnahme; Funken → Elektrik/Verwaltung; flackernde Lampe trotz neuer Birne → Verwaltung).

**Fehleranalyse:**

1. **A03 Duschschlauch (Korrektheit):** widersprüchlich: «Verwaltung ist für die Prüfung zuständig, da
   Duschschläuche Kleinteile sind …, deren Ersatz grundsätzlich durch die Mieterin zu leisten ist»; das Vorgehen
   sagt korrekt «selbstständig kaufen und tauschen». Der erste Satz nennt die falsche Partei.
2. **Unbelegte Zusatzbehauptungen (Gestütztheit):** A05 «Heizkesseltausch erfordert Gericht bei Untätigkeit»,
   A06 «Mieterin über kurzfristige Evakuierung informieren», A09 «Entfeuchtungseinheit vom Vermieter zu tragen»
   stehen in keiner zitierten Quelle. Die Kernaussage ist jeweils richtig und belegt; die Zusätze stammen aus
   Modellwissen. Das Schema erzwingt wörtliche Belege, nicht aber, dass jeder Satz belegt ist.
3. **Ohne Evidenz:** Keine erfundene Zuständigkeit. A13 verweist auf Mieterverband oder Sozialbehörde, A14 auf
   die Gemeinde, A15 auf Marktvergleich; das ist vernünftig, aber Allgemeinwissen und nicht aus den Quellen.
   Die Vektorsuche liefert immer fünf Quellen (keine Ähnlichkeitsschwelle); das Modell erkannte selbst, dass sie
   nicht passen.
4. **Rückfragen:** A05 fragt RQ-001 «Seit wann?», obwohl «seit gestern Abend» genannt ist (Prompt-Regel nicht
   eingehalten; nur der Raum ist fest geprüft). A10 fragt RQ-004 «Fehlermeldung» beim Duschschlauch (unpassend).
5. **Abschlussbeurteilung zu grosszügig (A01):** Vorschlag `TENANT_RESPONSIBILITY`, obwohl der Mieter nichts zu
   weiteren Schäden sagt. Das Modell wertete «nicht gemeldet» als ausgeschlossen, entgegen dem Prompt («Nicht
   erwähnte Schäden sind nicht nachweislich ausgeschlossen»). Das Zitat ist formal korrekt, die Prüfung kann die
   Bedeutung nicht kontrollieren. Folge begrenzt, weil der automatische Abschluss (Schritt 4) gesperrt bleibt und
   Mitarbeitende bestätigen.

**Beurteilung:** Für die Empfehlung an Mitarbeitende ist die Qualität ausreichend (richtige Zuständigkeit in
11 von 12 Fällen, kein Erfinden ohne Evidenz, kurze Texte). Für einen automatischen Abschluss ohne Menschen
reicht sie nicht (Befund 5); die Sperre in Schritt 4 bleibt deshalb begründet.

## 5. Abfrageentscheid

**Dynamische Abfrage:** Fallsuche der Mitarbeitenden (`StaffCaseService.filters/ordering/findPage`).
Die Abfrage entsteht zur Laufzeit aus `Specification`-Bausteinen der JPA Criteria API: Abgeschlossene
ausschliessen (optional), Dringlichkeit (optional), je Suchbegriff eine ODER-Bedingung über fünf Fallfelder
und drei `EXISTS`-Unterabfragen (interne Notizen, Mieter-, Mitarbeiternachrichten), Sortierung nach Auswahl,
Seite à 50 (plus eine Zeile für «weitere Seite»). Alle Werte gehen als **gebundene Parameter** an die
Datenbank, auch die Suchbegriffe (`LIKE ?` mit `%begriff%`), nie als SQL-Text; Sortierfeld und Dringlichkeit
sind zusätzlich gegen eine feste Liste geprüft. Das SQL wurde mit `logging.level.org.hibernate.SQL=DEBUG` und
`org.hibernate.orm.jdbc.bind=TRACE` aus `CaseDataPostgresTest` mitgeschnitten (11 Parameter: Status, 8 × Begriff,
Offset, Limit).

**Ausführungsplan:** `dev/database/staff-search-explain.sql` erzeugt in der isolierten Testdatenbank 20'000
synthetische Fälle, misst mit `PREPARE`/`EXECUTE` (Parameterbindung wie Hibernate) und `EXPLAIN (ANALYZE,
BUFFERS)` und rollt alles zurück.

| Messung (20'000 Fälle, 16'000 offen) | Plan | Ausführungszeit |
| --- | --- | --- |
| A Standardliste, Seite 1 | Seq Scan → Top-N-Heapsort (36 kB) → Limit 51 | 5.5 ms |
| A Anzahl offener Fälle | Seq Scan | 2.4 ms |
| B Suche «heizung» | Seq Scan, `regexp_replace` je Zeile und Feld, 3 gehashte SubPlans | 63–137 ms (erster Lauf 541 ms inkl. JIT-Übersetzung) |
| C Standardliste mit Ausdrucksindex | Index Scan in Sortierreihenfolge, Abbruch nach 51 Zeilen | **0.1 ms** |
| D Suche mit Trigramm-GIN auf normalisiertem Titel | Index **nicht** genutzt, weiterhin Seq Scan | 63 ms |
| E nur Titelbedingung | Bitmap Index Scan auf dem Trigramm-Index | 2.3 ms |

**Indexbeurteilung:**

- **Standardliste:** Ein Ausdrucksindex auf `(CASE urgency … END, last_tenant_contact_at, id)` liefert die
  Zeilen bereits sortiert; die Abfrage stoppt nach 51 Zeilen (50× schneller). Nachteile: Der Ausdruck muss
  textgleich zur `@Formula` von `CaseEntity.urgencyRank` sein und wird bei einer Formeländerung stillschweigend
  wirkungslos; jede Änderung von Dringlichkeit oder letztem Kontakt aktualisiert den Index; der `count` für die
  Seitenzahl bleibt ein Seq Scan. Ein partieller Index `WHERE status <> 'CLOSED'` wäre kleiner, greift aber bei
  generischen Plänen nicht, weil der Status als Parameter gebunden ist.
- **Suche:** `LIKE '%…%'` auf `regexp_replace(lower(…))` kann keinen B-Tree nutzen. Ein Trigramm-Index (pg_trgm)
  wirkt nur auf eine einzelne Bedingung (E); in der echten Abfrage verknüpft ein ODER fünf Felder und drei
  Unterabfragen, deshalb bleibt es beim Seq Scan (D). Ein wirksamer Index verlangt einen Umbau: eine
  normalisierte Suchspalte je Tabelle mit Trigramm-Index und eine Abfrage als `UNION` der Treffer-IDs, oder
  PostgreSQL-Volltextsuche.
- **Bestehend genutzt:** `ix_pf_tenant_message_history (case_id, …)` trägt die Korrelation der Nachrichten;
  die Unterabfragen werden als gehashte SubPlans einmal ausgewertet statt je Fall.
- **Bestand:** Dev 67 Fälle; eine Verwaltung hat realistisch einige hundert bis wenige tausend aktive Fälle.
  Hochgerechnet aus den Messungen: Standardliste unter 1 ms, Suche unter 15 ms.

**Entscheid (Empfehlung der KI, vom Projektinhaber am 28.11.2026 bestätigt):** Kein neuer Index jetzt (keine
Migration V14). Beide Abfragen sind beim erwarteten Bestand schnell; der Ausdrucksindex brächte Kopplung an
die `@Formula` und Schreibkosten ohne spürbaren Nutzen. Auslöser für eine Neubeurteilung: mehr als rund
20'000 Fälle oder Suchzeiten über 200 ms; dann zuerst den Ausdrucksindex für die Standardliste, für die Suche
den Umbau auf Suchspalte mit Trigramm-Index oder Volltextsuche. Hinweis: Bei der Suche lohnt sich der JIT von
PostgreSQL nicht (Übersetzung teurer als die Ausführung); bei Bedarf `jit_above_cost` erhöhen.

Bereits vorhanden zum Vergleich: Plan der Vektorabfrage im Spike (Seq Scan mit Top-N-Heapsort,
1.3 ms bei 249 Abschnitten; HNSW erst bei grösserem Bestand relevant).

## 6. Zuverlässige Prozess- und Ereignispersistenz

**Workflow-State: Camunda 8, Fachzustand: PostgreSQL ([ADR-002](../architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md)).**
Ein Fall läuft über Tage bis Wochen (Rückfragen, Warten auf Mieter oder Externe, Wiedervorlage). Der
Prozesszustand (aktueller Schritt, Timer, Benutzeraufgaben) liegt in Camunda, damit er Neustarts der Worker
übersteht und nachvollziehbar bleibt (NFR-03/04 in ADR-002). PropertyFlow speichert die Fachdaten und nur den
Verweis auf die führende Prozessinstanz (`pf_case_process.process_instance_key`, frühere Instanzen in
`pf_case_process_history`). Jede fachliche Aktion prüft beide Seiten: Fallversion in PostgreSQL und führende
Instanz. Damit gibt es keine doppelte Wahrheit: Was fachlich gilt, steht in PostgreSQL; wo der Ablauf steht,
weiss Camunda.

**Outbox statt verteilter Transaktion.** PostgreSQL und Camunda lassen sich nicht in eine gemeinsame
Transaktion einbinden. PropertyFlow schreibt deshalb die Fachänderung und den Übergabeauftrag in **derselben
Datenbanktransaktion**; ein Zusteller überträgt den Auftrag danach mit Wiederholung:

| Übergabe | Auftrag (Outbox) | Zusteller | Absicherung |
| --- | --- | --- | --- |
| Prozessstart | `pf_process_start_order` (mit Fall, Zugang, Einreichung in einer Transaktion, `PersistentCaseService`) | `ProcessStartDispatcher`, alle 5 s | `FOR UPDATE SKIP LOCKED`, Lease 2 min, Fencing über `lease_id`, Zustand `PENDING/CONFIRMED/BLOCKED` |
| Mieternachricht an laufenden Prozess | `pf_tenant_message` mit `state = PENDING`, `next_delivery_at` | `TenantMessageDispatcher` | `SKIP LOCKED`, nächster Versuch nach 30 s, `correlated`/`RECEIVED` nach Bestätigung |
| E-Mails | `pf_*_mail_order` und `pf_mail_delivery` | `MailProcessDispatcher`, Mail-Prozess | Lease 2 min, Versuchszähler |
| Ersatzlink, Prüfbedarf, Wiedervorlage | eigene Auftragstabellen | eigene Dispatcher | gleiches Muster |

Bewusste Folge: **mindestens einmal**, nicht genau einmal. Deshalb sind Empfänger idempotent: Operations-IDs
sind je Fall eindeutig, Worker prüfen Fallversion und führende Instanz und behandeln Wiederholungen als
bereits erledigt. Beobachtet am 28.11.2026: Eine Mieternachricht kurz nach einem Neustart wurde gespeichert,
die Übergabe an Camunda erst im Hintergrund bestätigt (`PENDING → RECEIVED`); die Oberfläche meldete
korrekt «Übergabe nicht bestätigt», erneutes Senden hätte keine Kopie erzeugt. Ein Message Broker wäre
zusätzliche Infrastruktur ohne Mehrwert gegenüber dieser Lösung (NFR-06 «betriebliche Einfachheit»).

**Kein Event Sourcing.** Die Tabellen `pf_case_status_event`, `pf_urgency_event`, `pf_assignment_event` und
die Befehlstabellen halten jede Änderung mit Fallversion und Auslöser fest. Sie dienen der Nachvollziehbarkeit
(Audit, Verlauf), sind aber **nicht** die Quelle des aktuellen Zustands; dieser steht direkt in `pf_case`.
Gründe gegen Event Sourcing:

- Abfragen wie die Fallsuche (Punkt 5) und die Listen brauchen den aktuellen Zustand; mit Event Sourcing
  wären dafür zusätzliche Projektionen und deren Nachführung nötig.
- Der Ablauf ist bereits in Camunda ereignisgesteuert und dort nachvollziehbar; ein zweiter Ereignisspeicher
  würde Zustand doppelt führen.
- Datenschutz: Personendaten in einem unveränderlichen Ereignisstrom lassen sich schwer löschen oder
  berichtigen; im relationalen Modell genügt ein Update mit Auditeintrag.
- Die Anforderung an Nachvollziehbarkeit (NFR-04) erfüllen Audit-Ereignisse und Camunda-Historie ohne die
  Komplexität von Event Sourcing.

### Entscheid Projektinhaber: KI-Schritte dürfen lange dauern (28.11.2026)

**Entscheid:** Die Bearbeitung einer Mieteranfrage ist asynchron. Die Anfrage wird angenommen und
bestätigt; eine Antwort muss nicht sofort zurückgeschrieben werden. Genau dafür wurde Camunda
gewählt. Eine lange Laufzeit der KI-Schritte (Analyse, Wissenssuche, Empfehlung,
Abschlussbeurteilung) ist deshalb **kein Fehler**. Die frühere Obergrenze von 60 s pro Modellaufruf
war für diesen asynchronen Weg falsch.

**Umsetzung:**

| Stelle | Vorher | Nachher | Grund |
| --- | --- | --- | --- |
| `BoundedAnalysisModel`, `BoundedRecommendationModel` | höchstens 1 min | höchstens 10 min (`MAX_TIMEOUT`) | nur noch Schutz gegen hängende Anbieter |
| Timeout pro Anfrage (`propertyflow.triage.timeout`) | lokal 60 s | lokal 5 min (`-LocalAi`), Cloud-Standard 20 s unverändert | Messung lokal ca. 100 s |
| Anfrage-Timeout Spring AI | 60 s fest | wird in jedem KI-Aufruf aus `propertyflow.triage.timeout` gesetzt | Spring AI 2.0.1 übernimmt `spring.ai.openai.chat.options.timeout` nicht und setzt sonst immer 60 s |
| Camunda-Job-Timeout | 5 min (Standard) | 15 min | länger als ein Modellaufruf, sonst vergibt Camunda den Job doppelt |
| Camunda-Worker-Threads | 1 (Standard) | 8 | ein langer KI-Job blockiert sonst Mailversand, Fallstart und alle anderen Worker |
| Lease der Auswertung (`ConversationEvaluationService`) | 4 min | 35 min | deckt drei aufeinanderfolgende Modellschritte à max. 10 min |
| Lease der Abschlussnachricht (`AutomaticClosureService`) | 3 min | 12 min | länger als ein Modellaufruf, damit kein zweiter Lauf startet |

**Gemessene Laufzeit (Fall des Projektinhabers, 28.11.2026, `qwen3.5:35b-a3b` auf CPU):** Eingang 15:19:07,
Gesprächsanalyse 28 s, Umformulierung 3 s, Glossar und Vektorsuche 1 s, Empfehlung 58 s; Ergebnis nach
knapp 2 Minuten in der Mitarbeiterprüfung. **Der Projektinhaber beurteilt diese Zeit als akzeptabel.**

**Folgen:** Nach einem Absturz übernimmt ein neuer Versuch eine laufende Auswertung erst nach Ablauf
der Lease (bis 35 min). Das ist für die asynchrone Bearbeitung vertretbar. Interaktive Wege wie die
Nachrichtenformulierung der Mitarbeitenden (`propertyflow.formulation.timeout`) sind nicht betroffen
und bleiben bei 60 s. Nachweis: Postgres-Tests der Auswertung (18) und des Abschlusses (14) grün,
E2E-Lauf mit 1 min 30 s Empfehlungsaufruf ohne Abbruch.

## 7. KI-Entscheidungsspur

Generiert hat jeweils die KI (Claude); geprüft hat der Projektinhaber oder eine Messung bzw. ein Test.
Die Stellen 1–10 und 12 kamen gesammelt mit [PR #60](https://github.com/permarco/propertyflow/pull/60)
auf `main` (Squash-Commit [`728f818`](https://github.com/permarco/propertyflow/commit/728f818)); die Spalte
«Beleg im Diff» nennt die Zeile, an der Korrektur oder Entscheid im Commit sichtbar ist. Spätere Stellen haben
eigene Commits.

| # | Stelle | Generierung (KI) | Prüfung / Veto | Ergebnis | Commit | Beleg im Diff |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Testset Retrieval | 37 Testfragen mit erwarteten Dokumenten vorgeschlagen | Projektinhaber prüfte alle Fragen; KI-Zusammenfassungen und Mietrecht als relevant ergänzt | übernommen | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `queries-v1.json`: jede Frage `"review": "übernommen"` |
| 2 | Docker-Image für pgvector | `pgvector/pgvector:0.8.0-pg16` gewählt | PostgreSQL meldete «collation version mismatch» (glibc 2.36 statt 2.41) | korrigiert vor dem Commit, `REINDEX` | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `compose.backend.yaml`: `- image: postgres:16` / `+ image: pgvector/pgvector:0.8.1-pg16-trixie`; Begründung ADR-007 |
| 3 | Timeout lokaler Modelle | 180 s, nach Startfehler 60 s; dann Vorschlag «Limit nur lokal lockern» | Projektinhaber verwarf die Grenze: Bearbeitung ist asynchron (Camunda) | Obergrenze 10 min, Job-Timeout, Threads, Leases | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `BoundedAnalysisModel`: `- …compareTo(Duration.ofMinutes(1))` / `+ MAX_TIMEOUT = Duration.ofMinutes(10)`; `ATTEMPT_LEASE` 4 → 35 min; `+ camunda.client.worker.defaults.timeout=PT15M` |
| 4 | Chunking-Heuristik | Überschrift = kurze Zeile | Trockenlauf zeigte umbrochene Fliesstextzeilen als Überschriften | korrigiert | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `KnowledgeChunker.isHeading`: «wenn davor ein Satz endet … und auf ein Nomen oder eine Frage endet» |
| 5 | Integrationsentscheid | Empfehlung «übernehmen, Aktivierung nach Antwortqualität» | Projektinhaber bestätigte | übernommen | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `ADR-007`, `retrieval-spike.md` (Abschnitt Integrationsentscheid) |
| 6 | Vertrag Gesprächsanalyse | Prompt präzisiert (leere Fragenliste → `questions: []`) | Messung: weiterhin 4 von 6 Läufen ungültig | ersetzt durch JSON-Schema, 12/12 gültig | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `ConversationAnalyzer`: `- "conversation-analysis-v1"` / `+ "…-v2"`; neu `AnalysisResponseSchema` |
| 7 | Abschlussregel Leuchtmittel | Regel `KU-LEUCHTMITTEL` aus Vorgabe des Projektinhabers formuliert | Projektinhaber prüfte Regel, Glossar, Testfragen | übernommen (nur Dev) | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `dev/closure-rules/kleiner-unterhalt-leuchtmittel.json`, Feld `note` |
| 8 | Umformulierungs-Prompt | v1 mit Beispielen «Glühbirne → Leuchtmittel», «Abzugshaube → Dampfabzug» | Selbstprüfung vor der Messung: Beispiele aus dem Testset (Q31, Q33) | ersetzt durch v2 | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | `spike.py` Z. 41: «v1 enthielt Beispiele aus dem Testset … hätte die Messung geschönt»; `QueryRewriter.PROMPT_VERSION = "query-rewrite-v2"` |
| 9 | Messort Retrieval | Spike-Messung (pypdf) als Beleg für das Backend verwendet | Dev-Lauf widersprach; Ursache PDFBox vs. pypdf | Messung an der Java-Pipeline | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | neu `KnowledgeRetrievalLiveTest` (+176 Zeilen), `queries-v2.json` |
| 10 | Glossar | Idee vom **Projektinhaber**; KI ergänzte Abgrenzung Leuchte/Leuchtmittel und Umsetzung | Messung: angehängter Begriff wirkungslos, Abstandsfusion verdeckt Treffer | eigene Anfrage + Rangfusion, Beleg@5 1.000 | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | neu `glossar.json`, `KnowledgeGlossary`; `VectorKnowledgeSearch.fuse` |
| 11 | Dringlichkeitsliste | Liste Mindest-/Höchstdringlichkeit; Verneinung nicht berücksichtigt | E2E-Testserie T7: «keine Funken» ergab HIGH | Verneinungsprüfung ergänzt, Prompt v3 | [`5b464d5`](https://github.com/permarco/propertyflow/commit/5b464d5) ([PR #61](https://github.com/permarco/propertyflow/pull/61)) | `UrgencyBounds.negated`; `ConversationAnalyzer`: `- "…-v2"` / `+ "conversation-analysis-v3"` |
| 12 | Rückfrage nach bekanntem Raum | Empfehlung schlug RQ-002 «In welchem Raum?» vor, obwohl «im Gang» genannt | Projektinhaber im Testfall | feste Prüfung `KnownFacts` + Prompt-Regel | [`728f818`](https://github.com/permarco/propertyflow/commit/728f818) | neu `KnownFacts`, `raeume.json`; Prompt «genannter Raum … schliesst RQ-002 aus» |
| 13 | Indexentscheid | Empfehlung «kein neuer Index» nach Messung bei 20'000 Fällen | Projektinhaber bestätigte | kein V14 | [`449a2f5`](https://github.com/permarco/propertyflow/commit/449a2f5) | `staff-search-explain.sql`; Abschnitt 5 «Entscheid … bestätigt» |
| 14 | Bewertung Antwortqualität | automatische Bewertung: Gestütztheit 12/12 | manuelle Prüfung jeder Antwort: drei unbelegte Zusatzbehauptungen | korrigiert auf 9/12 (Kernaussage 12/12) | [`47171de`](https://github.com/permarco/propertyflow/commit/47171de) | Abschnitt «Antwortqualität»: Spalte «nach manueller Prüfung» |
| 15 | ER-Sicht | «46 Tabellen verweisen auf `pf_case`» | Prüfung gegen `information_schema` | korrigiert auf 41 | [`0aaefd9`](https://github.com/permarco/propertyflow/commit/0aaefd9) | `er-modell.md`: «41 Tabellen verweisen per Fremdschlüssel» |
| 16 | Überführung auf JPA | Analyse der 28 JDBC-Stores mit Risikoeinstufung | Projektinhaber wünschte zunächst JPA, entschied nach der Liste dagegen | Mix bleibt | [`53f7a50`](https://github.com/permarco/propertyflow/commit/53f7a50) | Abschnitt 2 «Entscheid Projektinhaber: Der Mix bleibt unverändert» |

Die Commits `47171de`, `449a2f5`, `0aaefd9` und `53f7a50` liegen auf dem gepushten Branch `claude_2`
(noch nicht auf `main` gemergt); ihre Links funktionieren auf GitHub bereits.

## Abgabe

PDF mit ER-Sicht und Migration, Abstraktionsschicht, Retrieval-Spike inkl. Parametern, Evaluation
und Integrationsentscheid, Abfrageentscheid mit Plan und Indizes, Prozess-/Ereignispersistenz und
KI-Entscheidungsspur; dazu Repository-URL mit lauffähigem Stand und Setup-Anleitung.
