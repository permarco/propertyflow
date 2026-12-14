# Prüfung der Projektdokumentation vom 30.11.2026

Grundlage: [Prompt «Doku-Prüfung»](../../.github/prompts/doku-pruefung.prompt.md), Branch `claude_3`,
Commit `ed247b7`. Geprüft wurden 100 Markdown-Dateien unter `docs/`, `README.md`, `AGENTS.md` und
`.github/`. Ausgenommen: `docs/blog` und `docs/evaluation/nachtlauf`. Werkzeug: KI-Assistent (Claude),
maschinelle Prüfskripte und gezielte Sichtung. Die gewöhnlichen Befunde wurden am selben Tag korrigiert; Status
siehe [Korrekturstand](#korrekturstand). Guidelines wurden nicht geändert.

## Zusammenfassung

| Kategorie | Fehler | Veraltet | Hinweis |
|---|---|---|---|
| 1 Links und Code-Verweise | 0 | 4 | 3 |
| 2 Kohärenz der Spezifikationen | 1 | 5 | 2 |
| 3 Grafiken und Diagramme | 0 | 1 | 3 |
| 4 Abgleich mit dem Code | 1 | 3 | 1 |
| 5 Offene Punkte (veraltet) | 0 | 9 | 1 |
| 6 Veraltete Texte und Struktur | 0 | 3 | 4 |
| 7 Guideline-Kandidaten | – | – | 11 Kandidaten |

**Gesamturteil:** Die Verlinkung ist sauber: kein toter Datei-, Anker- oder Bildlink. Die Regel-IDs sind lückenlos.
Das Hauptproblem sind **Status- und «steht aus»-Angaben aus der Zeit vor Block 3/4**. Sie widersprechen dem Code
und der aktuellen [Umsetzungsmatrix](../use_cases/umsetzungsstand-2026-11-16.md). Wer nur die Use-Case-
oder Spec-Datei liest, unterschätzt den tatsächlichen Umsetzungsstand deutlich. Das betrifft vor allem die KI-Kette,
die automatischen Rückfragen und den Mailversand.

## Grenzen der Prüfung

- Die Mermaid-Diagramme (55 Blöcke) wurden nur statisch geprüft (Klammern, Anführungszeichen, `subgraph`/`end`).
  Alle Treffer waren Fehlalarme (Sequenzdiagramme, Zylinder-Syntax, ER-Kardinalitäten). Ein echtes Rendern mit
  Mermaid-CLI fand nicht statt.
- Ob die Screenshots dem aktuellen UI entsprechen, wurde nur über das Änderungsdatum beurteilt, nicht durch
  einen Bildvergleich mit der laufenden Anwendung.
- Die inhaltliche Widerspruchsfreiheit der über 1000 Zeilen in `fallverwaltung.md` und `fallkommunikation.md`
  wurde nur stichprobenartig geprüft (Statusbezeichnungen, Statusübergänge, «steht aus»-Stellen).

## 1. Links und Code-Verweise

Ergebnis des Linkprüfers (GitHub-Ankerregeln, Umlaute erhalten, HTML-Anker `<a id>` berücksichtigt):
**0 tote Dateilinks, 0 tote Anker, 0 fehlende Bilder.**

| ID | Schwere | Datei:Zeile | Befund | Vorschlag |
|---|---|---|---|---|
| L-01 | veraltet | [backend-umsetzungsplan.md:54–64](../architecture/backend-umsetzungsplan.md) | Nennt nicht existierende Klassen und Pfade: `SubmitCaseService`, `ReadCaseService`, `RecordAssessmentService`, `RegisterCaseProcessService`, `CreateCaseService`, `McpConfiguration`, `propertyflow-case.bpmn`, `src/main/resources/processes`, `src/main/resources/db/migration`. | Das Dokument ist ein Plan vom 14.11. Oben einen Hinweis «Historischer Plan, Ist-Stand siehe Umsetzungsmatrix» ergänzen. |
| L-02 | veraltet | [demo-bestandsliste.md:31–84](../architecture/demo-bestandsliste.md) | Verweist auf entfernte Demo-Dateien (`DemoController`, `application-frontend-demo.properties`, `run-ui-tests.mjs` u. a.). Entfernt mit `05d5d83` und `e508c24`. | Ist bereits als historisch markiert. Nur im Kopf ergänzen: «Demo am 25.11. entfernt (#50)». |
| L-03 | veraltet | [frontend-demo-ablosung-2026-11-16.md:23–27](../architecture/frontend-demo-ablosung-2026-11-16.md) | Nennt entfernte Testklassen (`StaffLoginTest`, `TenantRegistrationTest`, `CsrfWebTest`, `StaffAccessWebTest`, `DemoRenderingTest` u. a.). Das Dokument wird aber aus `dev/README.md:372` und `src/test/README.md:213` als aktuelle Matrix verlinkt. | Kopfvermerk «Ablösung abgeschlossen mit #50; Tabellen dokumentieren den Übergang». |
| L-04 | veraltet | [betriebsuebersicht-und-ci-2026-11-16.md:118](../architecture/betriebsuebersicht-und-ci-2026-11-16.md) | Property `camunda.client.base-url` kommt im Code nicht vor. | Den aktuellen Property-Namen aus `application*.properties` eintragen. |
| L-05 | Hinweis | [README.md](../../README.md), [block-4-persistenz.md](../abgabe/block-4-persistenz.md), [regression-2026-11-25.md](../evaluation/regression-2026-11-25.md) | Werden von keiner anderen Markdown-Datei verlinkt. Beim Root-README ist das unkritisch. | Block 4 und die Regression im passenden README aufnehmen (siehe S-01, S-02). |
| L-06 | Hinweis | [ansicht-03-mitarbeiter-falldetail.md:39](../frontend/ansicht-03-mitarbeiter-falldetail.md) | `src/test/browser/ai-layout.test.mjs` existiert nicht. | Pfad korrigieren oder Satz entfernen. |
| L-07 | Hinweis | [diff-review-bpmn-cleanup.md:46](diff-review-bpmn-cleanup.md), [block1-grundgeruest-pruefung.md:215](block1-grundgeruest-pruefung.md) | Verweisen auf entfernte Pfade (`src/test/resources/workflow`, `helloworld`). | Keine Korrektur nötig: datierte Prüfprotokolle. |

## 2. Kohärenz der Spezifikationen

Die Regel-IDs BEN-01–05, DRING-01–08, FALL-01–12, KI-01–03, KOM-01–06, ZUG-01–08, NFR-01–08 und EVAL-01–04
sind lückenlos und eindeutig. Alle Use-Case-Dateien UC-001 bis UC-029 sind im
[Use-Case-README](../use_cases/README.md) aufgeführt.

| ID | Schwere | Datei:Zeile | Befund | Vorschlag |
|---|---|---|---|---|
| K-01 | **Fehler** | [MCP_GUIDELINES.md:153–601](../specifications/MCP_GUIDELINES.md) vs. [fallprozess-prueffaelle.md](../evaluation/fallprozess-prueffaelle.md) | **ID-Kollision:** `PF-01…PF-04` bezeichnet in den Prüffällen Fallprozess-Tests («Private Lampe» usw.), in den MCP-Guidelines `VORSCHLAG PF-01…PF-39`. | Die MCP-Vorschläge umbenennen, z. B. in `MCP-PF-nn` (siehe G-R1). |
| K-02 | veraltet | [UC-017:10](../use_cases/UC-017-mieterantwort-auswerten.md) | «Automatische inhaltliche Auswertung … gehört zum Zielbild.» Die Matrix (Zeile 017) und der Code (`ConversationEvaluationService`, `gespraech-auswerten.bpmn`) zeigen, dass sie umgesetzt ist. | Status an die Matrix angleichen. |
| K-03 | veraltet | [UC-018:10](../use_cases/UC-018-zustaendigkeit-und-vorgehen-empfehlen.md) | «Umsetzung steht aus … konkrete Wissensquellen … bleiben offen.» Umgesetzt sind `RecommendationService`, die pgvector-Wissenssuche (V13) und die Retrieval-Evaluation (Block 4). | Status aktualisieren, auf [Block 4](../abgabe/block-4-persistenz.md) verweisen. |
| K-04 | veraltet | [UC-021:9](../use_cases/UC-021-ki-rueckfrage-vorschlagen.md) | «Noch nicht implementiert.» Laut Matrix 021 sind der Fragenkatalog und automatische Fragerunden implementiert (`AutomaticQuestionService`). | Status angleichen; offen bleiben nur die freien interaktiven Vorschläge. |
| K-05 | veraltet | [UC-019:10](../use_cases/UC-019-fallbenachrichtigung-zustellen.md) | «Produktiver Versand … steht aus.» Matrix 019: `CaseMailService`, eigener Mailprozess, SMTP an Mailpit. | Status angleichen. |
| K-06 | veraltet | [fallkommunikation.md:3](../specifications/fallkommunikation.md) | Kopf: «technische Umsetzung noch offen». Grosse Teile (KOM-01–06) sind umgesetzt. | Kopf auf «Fachregeln verbindlich; Umsetzungsstand siehe Matrix» ändern. |
| K-07 | Hinweis | [UC-029:8](../use_cases/UC-029-mitarbeiterzugriff-entziehen.md) vs. [UC-023](../use_cases/UC-023-mcp-zugriff-delegieren.md) | UC-029 sagt «Produktive MCP-Delegationen bleiben offen». Matrix 023 sagt «OAuth mit PKCE, persistente Delegationen … implementiert». | Klären, was genau offen ist (Entzug bestehender Delegationen?), und gleich formulieren. |
| K-08 | Hinweis | [ADR-001:61–94](../architecture/adr/ADR-001-grundarchitektur.md) und [ADR-002:47–72](../architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md) | NFR-03, -04 und -06 werden in beiden ADRs als Überschrift definiert. Die Titel sind gleich, der Inhalt ist nicht verglichen. | NFR einmal zentral definieren, im zweiten ADR nur verweisen. |

## 3. Grafiken und Diagramme

55 Mermaid-Diagramme (47 Flowcharts, 6 Sequenzdiagramme, 1 ER-Diagramm, 1 mit Init-Block) und 23 Bilddateien.
Die Statusbezeichnungen in Diagrammen und Tabellen stimmen mit dem Code (`CaseStatus` und die deutschen
Anzeigetexte) überein.

| ID | Schwere | Datei:Zeile | Befund | Vorschlag |
|---|---|---|---|---|
| D-01 | veraltet | [c4-2-container.md:55](../architecture/c4-2-container.md) | SS-001: «Die KI-Formulierung in UI3 nutzt in der Demo einen Mock.» Die Demo ist entfernt, die Formulierung läuft über Spring AI. | Satz ersetzen. |
| D-02 | Hinweis | `docs/frontend/design/*.jpg` (18 Bilder) | Letzte Änderung 12.11.2026. Die Templates wurden seither mehrfach geändert, zuletzt am 29.11. (#62: Verarbeitungsanzeige). Die Bilder sind als Tabellenlinks eingebunden, ohne Hinweis auf ihren Stand. | Spalte «Stand 12.11.2026 (Entwurf)» ergänzen oder die Bilder neu aufnehmen. |
| D-03 | Hinweis | [MCP_GUIDELINES.md:64](../specifications/MCP_GUIDELINES.md) | Das Diagramm zeigt einen «REST-Adapter» neben dem MCP-Adapter. PropertyFlow nutzt Spring MVC/Thymeleaf (SS-001). | Bezeichnung an C4 angleichen. |
| D-04 | Hinweis | [stream-safe-text.png](../evaluation/evidence/block2/stream-safe-text.png) | Wird dreimal ohne Alternativtext eingebunden. | Alternativtext ergänzen. |

## 4. Abgleich mit dem Code

| ID | Schwere | Datei:Zeile | Befund | Vorschlag |
|---|---|---|---|---|
| C-01 | **Fehler (Code)** | `CaseMailService.java:175` vs. [fallverwaltung.md:175](../specifications/fallverwaltung.md) | In der Statusmail heisst `WAITING_FOR_EXTERNAL` «Wartet auf externe **Bearbeitung**». Spec, Web und MCP verwenden «Wartet auf externe **Rückmeldung**». | Code korrigieren. Ursache sind drei getrennte Zuordnungen von Status zu Anzeigetext (siehe G-07). |
| C-02 | veraltet | [betriebsuebersicht-und-ci-2026-11-16.md:39, 89](../architecture/betriebsuebersicht-und-ci-2026-11-16.md), [frontend-demo-ablosung-2026-11-16.md:7](../architecture/frontend-demo-ablosung-2026-11-16.md) | «Sieben BPMN-Dateien/-Ressourcen». Tatsächlich sind es acht (`gespraech-auswerten.bpmn` kam am 25.11. hinzu, `ce01094`). | «acht» oder neutral «alle BPMN-Ressourcen». |
| C-03 | veraltet | [datenbankmigrationen.md:80–81](../architecture/datenbankmigrationen.md) | «58 Tabellen … fünf Modulmigrationen und sieben Updates». Der Test erwartet 60 Tabellen und 13 Migrationen (V6–V13, also acht Updates). | Zahlen aus `BackendMigrationPostgresTest` übernehmen. |
| C-04 | veraltet | [teilprozess-vertraege.md:6–7](../architecture/bpmn/teilprozess-vertraege.md), [initial-workflow-runtime.md:3–5](../architecture/bpmn/initial-workflow-runtime.md) | «Die sechs Gesamtmodelle bleiben … nicht ausführbar.» Alle acht BPMN-Dateien sind `isExecutable="true"`. | Kopfabsätze aktualisieren. |
| C-05 | Hinweis | `src/main/resources/bpmn/propertyflow-fallprozess-entwurf.bpmn` | Der Dateiname enthält «entwurf», obwohl das Modell ausführbar und verbindlich ist. | Umbenennung nur mit Prüfung der Deploy- und Testpfade. Vorerst in der BPMN-README erklären. |

## 5. Offene Punkte, die erledigt sind (Text veraltet)

Von rund 85 «offen/steht aus»-Stellen liegen die meisten in historischen Versionsabschnitten, die ausdrücklich
als historisch markiert sind ([bpmn/README.md:113–116](../architecture/bpmn/README.md)). Die folgenden stehen
in Abschnitten, die als **aktueller Stand** gelesen werden:

| ID | Datei:Zeile | Aussage | Beleg für «erledigt» |
|---|---|---|---|
| O-01 | [fallkommunikation.md:128](../specifications/fallkommunikation.md) | KOM-05: «Die technische Umsetzung steht aus.» | `AutomaticQuestionService`, `automatische-abklaerung.bpmn`, Matrix 021 |
| O-02 | [fallkommunikation.md:186](../specifications/fallkommunikation.md) | «Worker, Synchronisation und Warteverfahren sind noch nicht implementiert.» | `ConversationEvaluationService`, `TenantReplyService`, `TenantReplyCamundaTest` |
| O-03 | [benachrichtigungen-und-zustellung.md:98](../specifications/benachrichtigungen-und-zustellung.md) | «Backend und Versandprozess sind noch nicht implementiert/deployt.» | `fallbenachrichtigung-versenden.bpmn`, `MailProcessDispatcher` |
| O-04 | [schnittstellenentwurf-block-3.md:28](../architecture/schnittstellenentwurf-block-3.md) | «Anbindung der Wissensbasis sind noch offen.» | V13 `recommendation_knowledge_index`, Block 4 Kapitel 3–5 |
| O-05 | [schnittstellenentwurf-block-3.md:219](../architecture/schnittstellenentwurf-block-3.md) | Mitarbeiterzugriff entziehen: «Die Umsetzung steht aus.» | UC-029 Status, Matrix 029 |
| O-06 | [ADR-001:326–327](../architecture/adr/ADR-001-grundarchitektur.md) | Triage: «Die Einbindung in den Fallprozess steht aus.» | Worker `AUTOMATIC_ANALYZE`, `AutomaticEvaluationWorkers` |
| O-07 | [ADR-004:5](../architecture/adr/ADR-004-tokenbasierter-mieterzugriff.md) | «Die technische Implementierung … nicht als fertig bestätigt.» | Tokenzugang, Ersatz und Widerruf umgesetzt (Matrix 008, 024) |
| O-08 | [fallverwaltung.md:462](../specifications/fallverwaltung.md), [:1330](../specifications/fallverwaltung.md) | «Backend-Umsetzung bleibt offen.» / «Technische Umsetzung bleibt offen.» | Matrix 012, 013, 015 sowie `CaseWaitCamundaTest`, `WorkflowRestartCamundaTest` |
| O-09 | [bpmn/README.md:785–787](../architecture/bpmn/README.md) | «Die sechs BPMN-Dateien sind unter `docs` abgelegt.» | Abschnitt «Entwurfsstand»: inhaltlich abgelöst durch Zeile 102 ff. Den Abschnitt in den historischen Teil verschieben. |
| O-10 (Hinweis) | [ansicht-01-mieter-fallansicht.md:600](../frontend/ansicht-01-mieter-fallansicht.md) | «Ergebnisse sind noch offen … Messwerte werden erst nach der Implementierung ergänzt.» | Wirklich offen: Messwerte fürs integrierte Backend fehlen. |

## 6. Veraltete Texte und Struktur

| ID | Schwere | Datei:Zeile | Befund | Vorschlag |
|---|---|---|---|---|
| S-01 | veraltet | [evaluation/README.md](../evaluation/README.md) | Vier Prüfberichte fehlen im Inhaltsverzeichnis: `devbetrieb-2026-11-16`, `ki-formulierung-2026-11-16`, `konten-und-zugriffe-2026-11-16`, `regression-2026-11-25`. | Tabelle ergänzen. Den Nachtlauf als eigene Zeile aufnehmen. |
| S-02 | Hinweis | `docs/abgabe/` | Es gibt kein README. `block-4-persistenz.md` wird von nirgends verlinkt. Abgaben für Block 1 und 2 fehlen in dieser Form. | Kleines README mit allen Blöcken. Klären, ob Block 1 und 2 nachgeführt werden sollen. |
| S-03 | Hinweis | `docs/architecture/`, `docs/frontend/`, `docs/specifications/` | Kein README bzw. kein Inhaltsverzeichnis (15, 4 und 10 Dateien). | Optional ergänzen. Für `architecture` empfehlenswert, weil dort aktuelle und historische Dokumente gemischt sind. |
| S-04 | veraltet | [project-context.md:543–550](../project-context.md) | «Nachweise der lokalen Frontend-Demo», «Die Frontend-Demo implementiert UC-005». Zeile 35 sagt aber richtig: «abgelöst». | Abschnitt als historisch markieren oder auf das integrierte Backend umschreiben. |
| S-05 | veraltet | [regression-2026-11-25.md:56](../evaluation/regression-2026-11-25.md) | «Der Test verwendet `frontend-demo`» (FallstandMcpHttpTest). Das Profil gibt es nicht mehr. | Datiertes Protokoll. Nur bei Bedarf eine Fussnote. |
| S-06 | Hinweis | `docs/architecture/*-2026-11-1x.md` | Sechs datierte Dokumente (Betriebsübersicht, Ablösung, Implementierungsannahmen, KI-Formulierung, Zugriffsvertrag, Bestandsliste) liegen ohne Kennzeichnung neben den aktuellen Architekturdokumenten. | In ein README trennen nach «aktuell gültig» und «Protokoll/Plan». |
| S-07 | Hinweis | Sprache | Kein «ß» gefunden. Die Bezeichnungen der Fachstatus sind einheitlich. | – |

## 7. Guideline-Kandidaten (Einzelentscheidung erforderlich)

**Hier wurde nichts geändert.** Jeder Kandidat beeinflusst die Codegenerierung und braucht eine eigene Freigabe.

### Neue Regeln (Übernahme in eine Guideline)

**G-01 · Timeout-Kette für lange Jobs** → [CAMUNDA_GUIDELINES.md §6](../specifications/CAMUNDA_GUIDELINES.md) — **übernommen am 30.11.2026**
- Quelle: [block-4-persistenz.md:520–545](../abgabe/block-4-persistenz.md)
- Wortlaut: «Für jeden Job mit externem oder KI-Aufruf MUSS gelten: Aufruf-Timeout < Camunda-Job-Timeout < Lease der zugehörigen Fachauswertung. Eine Änderung an einem Glied erfordert die Prüfung der beiden anderen.»
- Wirkung: Neue Worker werden mit abgestimmten Timeouts erzeugt. Das verhindert doppelt vergebene Jobs.
- Risiko: gering. Entspricht dem aktuellen Code.

**G-02 · KI-Timeouts pro Anfrage setzen** → [JAVA_GUIDELINES.md](../specifications/JAVA_GUIDELINES.md), neuer Abschnitt «KI-Aufrufe» — **übernommen am 30.11.2026**
- Quelle: [block-4-persistenz.md:534](../abgabe/block-4-persistenz.md)
- Wortlaut: «Spring AI 2.0.x übernimmt `spring.ai.openai.chat.options.timeout` nicht. Timeouts für Modellaufrufe MÜSSEN pro Aufruf aus der fachlichen Property gesetzt und mit einer festen Obergrenze begrenzt werden.»
- Wirkung: verhindert die stille 60-s-Grenze.
- Risiko: versionsgebunden. Bei einem Spring-AI-Update erneut prüfen.

**G-03 · Worker-Threads bei langen Jobs** → CAMUNDA_GUIDELINES §6 — **übernommen am 30.11.2026**
- Quelle: `application.properties:27`, Block 4
- Wortlaut: «Lange laufende Jobs dürfen den Standard von einem Ausführungsthread nicht blockieren. `camunda.client.execution-threads` wird bewusst gesetzt und begründet.»
- Risiko: gering.

**G-04 · Muster für Outbox und Dispatcher** → CAMUNDA_GUIDELINES §6 — **übernommen am 30.11.2026 in der strengen Fassung (MÜSSEN)**
- Quelle: [block-4-persistenz.md:477–500](../abgabe/block-4-persistenz.md)
- Wortlaut: «Aufträge an Camunda, Mail und andere externe Systeme werden in derselben Transaktion wie die Fachänderung gespeichert und von einem Dispatcher mit `FOR UPDATE SKIP LOCKED`, Lease und Fencing (`lease_id`) abgeholt. Kein direkter externer Aufruf innerhalb der Fachtransaktion.»
- Wirkung: Neue Integrationen folgen dem bewährten Muster.
- Risiko: mittel. Schliesst einfachere synchrone Lösungen auch dort aus, wo sie genügen würden.

**G-05 · Teststrategie mit PostgreSQL statt H2** → JAVA_GUIDELINES «Prozess- und Ergebnisprüfung» — **übernommen am 30.11.2026**
- Quelle: [betriebsuebersicht-und-ci-2026-11-16.md:79–84](../architecture/betriebsuebersicht-und-ci-2026-11-16.md)
- Wortlaut: «Persistenztests laufen gegen PostgreSQL (Testdatenbank 5434), nie gegen H2. Workflow-Tests nutzen das isolierte Camunda (8085) und deployen die Klassenpfad-BPMN-Ressourcen.»
- Risiko: gering. Steht bisher nur in einem datierten Dokument.

**G-06 · Aussagekräftige Assertions** → JAVA_GUIDELINES «Prozess- und Ergebnisprüfung» — **übernommen am 30.11.2026**
- Quelle: der heute behobene Fehler in `CriticalReviewCamundaTest` (`ed247b7`). `contains(String)` auf einer `List<ReviewReason>` war immer falsch, und das `assertFalse` dazu war deshalb immer grün.
- Wortlaut: «Vergleiche typgleich formulieren (keine `contains`/`equals` zwischen String und Record). Eine negative Prüfung (`assertFalse`, `assertNull`) braucht im selben Test eine positive Gegenprobe desselben Ausdrucks.»
- Risiko: gering.

**G-07 · Anzeigetexte für Fachstatus nur einmal definieren** → JAVA_GUIDELINES «Struktur» — **übernommen am 30.11.2026**; Code am 14.12.2026 angeglichen: Fallstatus und Dringlichkeit tragen ihren Anzeigetext im Enum (`CaseStatus.label()`, `Urgency.label()`), ebenso die Rollentexte im Verlauf (`PublicAuthor.label()`, `UrgencySource.label()`), Web, MCP, Mail und Änderungsverlauf verwenden ihn gemeinsam
- Quelle: Befund C-01. `PersonalCaseController`, `BackendFallstandTool` und `CaseMailService` ordnen den Status je selbst einem Text zu.
- Wortlaut: «Deutsche Anzeigetexte für Enums (Status, Dringlichkeit) werden an genau einer Stelle definiert und von Web, MCP und Mail gemeinsam verwendet.»
- Risiko: gering. Löst ein Refactoring an drei Stellen aus.

**G-08 · Structured Output für KI-Aufrufe** → JAVA_GUIDELINES «KI-Aufrufe» — **übernommen am 30.11.2026 in präzisierter Fassung** (mit Ausnahmen für Freitext-Entwürfe und technische Hilfsschritte)
- Quelle: Block 4 (KI-Kette, `BoundedRecommendationModel`)
- Wortlaut: «KI-Aufrufe liefern ein festes JSON-Schema (Structured Output). Die Antwort wird serverseitig validiert, bevor sie eine Wirkung hat. Ungültige Antworten führen zur Mitarbeiterprüfung, nicht zu einem stillen Default.»
- Risiko: gering bis mittel. Vor der Übernahme mit den bestehenden Adaptern abgleichen.

### Veraltete Inhalte in bestehenden Guidelines

**G-R1 · MCP_GUIDELINES: Status und Annahmen veraltet** — **umgesetzt am 30.11.2026** (Status, Evidenzsatz, Endpunkt `/mcp`, Codeabgleich vermerkt; IDs in `MCP-nn` umbenannt; der Einzelabgleich der 39 Vorschläge steht weiter aus) (`MCP_GUIDELINES.md:3–9, 153, 601`)
- «Stand 12.11.2026 … keine Bestätigung eines implementierten Systems», «die bestehende Integration ist … nicht durch Quellcode belegt», «`/mcp` ist … kein nachgewiesener PropertyFlow-Endpunkt», «Sobald das tatsächliche Repository eindeutig vorliegt».
- Inzwischen sind der MCP-Endpunkt, OAuth mit PKCE und `FallstandMcpHttpTest` umgesetzt.
- Ausserdem gibt es die ID-Kollision `PF-nn` (K-01).
- Vorschlag: Status- und Evidenzteil auf den aktuellen Stand bringen, umgesetzte `VORSCHLAG`-Punkte als «umgesetzt» markieren, IDs umbenennen.
- Wirkung: Ein Agent hält den MCP-Teil heute für reinen Entwurf und könnte bestehende Lösungen neu erfinden.

**G-R2 · CAMUNDA_GUIDELINES: Statuszeile** — **umgesetzt am 30.11.2026** (`CAMUNDA_GUIDELINES.md:3–5`)
- «Kein Nachweis einer implementierten oder abgenommenen Lösung», Stand 15.11.
- Vorschlag: «Gilt für die implementierten Prozesse unter `src/main/resources/bpmn`; abgenommen ist …».
- Inhaltlich sind die Regeln aktuell.

**G-R3 · copilot-instructions: Migrationsregel** (`.github/copilot-instructions.md`, Development)
- «five module initial files and shared updates starting at V6» stimmt mit dem Code überein (V1–V5, V6–V13). **Kein Änderungsbedarf**, nur bestätigt.

## Korrekturstand

Stand nach den Korrekturen vom 30.11.2026. Erneute Linkprüfung: 0 tote Links, keine verwaisten Dokumente.

| Befund | Status | Umsetzung |
|---|---|---|
| L-01, L-02, L-03 | korrigiert | Kopfhinweis «historisch» bzw. «abgeschlossen mit #50» |
| L-04 | kein Befund | Der Text erklärt gerade, dass `camunda.client.base-url` ignoriert wurde; Fehlalarm des Prüfskripts |
| L-05 | korrigiert | Block 4 über das neue [Abgabe-README](../abgabe/README.md), Regression über das Evaluation-README verlinkt |
| L-06 | korrigiert | Vermerk, dass `ai-layout.test.mjs` mit der Demo in #44 entfernt wurde und derzeit ohne Ersatz ist |
| L-07 | unverändert | Datierte Prüfprotokolle |
| K-01 | korrigiert | Mit G-R1: die Vorschläge der MCP-Guidelines heissen jetzt `MCP-01` bis `MCP-39` |
| K-02 bis K-06 | korrigiert | Statuszeilen von UC-017, -018, -019, -021 und Kopf von `fallkommunikation.md` an Matrix und Code angeglichen; Matrixzeile 018 um die Wissenssuche ergänzt |
| K-07 | korrigiert | Geklärt mit dem Projektinhaber: gemeint war die Wirkung eines Entzugs auf bestehende Delegationen. Sie ist umgesetzt (Prüfung pro Aufruf in `McpOAuthDelegations`, `McpOAuthFlowTest`); UC-029 entsprechend präzisiert, verbleibende Testlücke dort benannt |
| K-08 | offen | Zusammenführen der NFR-Definitionen ändert zwei ADRs strukturell; zurückgestellt |
| D-01 | korrigiert | SS-001 beschreibt den Spring-AI-Adapter statt des Demo-Mocks |
| D-02 | korrigiert | Neues [Frontend-README](../frontend/README.md) kennzeichnet die Bilder als bestätigte Gestaltungsentwürfe vom 10.–12.11.2026 |
| D-03 | offen | Liegt in den MCP-Guidelines; Teil von G-R1 |
| D-04 | kein Befund | Das Bild ist als Textlink eingebunden, nicht eingebettet; ein Alternativtext ist nicht nötig |
| C-01 | korrigiert | Entscheid des Projektinhabers: Option A. `CaseMailService` schreibt jetzt «Wartet auf externe Rückmeldung»; `CaseMailPostgresTest`, `CaseWaitPostgresTest`, `StaffMessagePostgresTest` grün (37 Tests) |
| C-02 | korrigiert | Betriebsübersicht nennt «derzeit acht» BPMN-Ressourcen. Das datierte Ablösedokument bleibt unverändert, es hat einen Kopfhinweis |
| C-03 | korrigiert | 60 Tabellen, acht Updates (V6–V13) |
| C-04 | korrigiert | Kopfabsätze vermerken: alle acht Modelle ausführbar, ältere Angaben historisch |
| C-05 | offen | Umbenennung der BPMN-Datei wäre eine Codeänderung; zurückgestellt |
| O-01 bis O-08 | korrigiert | «Steht aus»-Stellen mit Beleg auf den Umsetzungsstand gebracht; ADR-Entscheidungen inhaltlich unverändert |
| O-09 | korrigiert | Abschnitt «Entwurfsstand» der BPMN-README als historisch markiert |
| O-10 | unverändert | Wirklich offen |
| S-01 | korrigiert | Evaluation-README um fünf Berichte und den Nachtlauf ergänzt |
| S-02 | korrigiert | [Abgabe-README](../abgabe/README.md) angelegt |
| S-03, S-06 | korrigiert | [Architektur-README](../architecture/README.md) trennt «aktuell gültig» und «datiert»; die neuen READMEs sind im Root-README verlinkt |
| S-04 | korrigiert | Abschnitt in `project-context.md` als historisch markiert |
| S-05 | unverändert | Datiertes Protokoll |

## Gravierende Abweichungen – Entscheidung nötig

**C-01 · Statusmail-Text** – entschieden am 30.11.2026: Option A, Code an die Spezifikation angeglichen.
Das Zusammenführen der drei Zuordnungen ist am 14.12.2026 erledigt (siehe G-07).

**K-07 · MCP-Delegation** – geklärt am 30.11.2026: Die Wirkung eines Entzugs auf bestehende Delegationen ist
umgesetzt. Offen ist nur ein durchgehender Test mit gesperrtem Konto in PostgreSQL.

## Ursprünglich empfohlene Reihenfolge

1. **K-02 bis K-05, K-06, O-01 bis O-03:** Status- und «steht aus»-Angaben der Use Cases und Specs zu KI-Kette,
   Rückfragen und Mailversand an Matrix und Code angleichen. Das ist der grösste Irrtum für Leser und Agenten.
2. **G-R1:** Den Status der MCP-Guidelines aktualisieren und die ID-Kollision K-01 auflösen. Braucht deine Freigabe.
3. **C-01:** Statusmail-Text «Wartet auf externe Bearbeitung» im Code korrigieren.
4. **C-02 bis C-04:** Anzahl BPMN-Dateien, Tabellen und Migrationen sowie «nicht ausführbar» in den Kopfabsätzen.
5. **L-03, S-04, D-01:** Die verbleibenden Demo-Aussagen in aktuell verlinkten Dokumenten.
6. **O-04 bis O-08:** Die übrigen veralteten «steht aus»-Stellen in ADR-001, ADR-004, Schnittstellenentwurf und Fallverwaltung.
7. **S-01, S-02:** Evaluation-README ergänzen, Abgabe-README anlegen.
8. **L-01:** Den Backend-Umsetzungsplan als historisch kennzeichnen.
9. **D-02:** Stand der Design-Bilder kennzeichnen.
10. **K-07, K-08:** Die MCP-Delegation zwischen UC-023 und UC-029 klären, NFR-Definitionen zusammenführen.
