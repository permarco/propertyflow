# Use-Case-Umsetzung im integrierten Backend

Die ursprüngliche Fassung vom 16.11.2026 wurde am 30.11.2026 um die Wissenssuche
(UC-018) ergänzt. Die Zeile zu UC-027 berücksichtigt seit dem 14.12.2026 den Entscheid vom 25.11.2026.

Der [Use-Case-Index](README.md) führt zu den fachlichen Abläufen. Hier steht für
jeden Use Case, was das Backend unterstützt, wie es geprüft wurde und was noch
offen ist. Der Funktionsname führt zurück zum jeweiligen Use Case.

Die fachlichen Anforderungen bleiben verbindlich. Eine technische Umsetzung
allein belegt keine produktive Abnahme. Die Modellevaluation ist zurückgestellt.
Der Abschnitt [MCP-Zugriff](#uc-023-mcp-zugriff) führt seit dem 15.12.2026
die Nachweise für das Backend und die einzelnen Clients zusammen.

## Zuordnung von Oberfläche, Java, Speicherung und Prozess

| UC | Funktion | Integrierte Umsetzung und Persistenz | Camunda / Nachweis / Grenze |
|---|---|---|---|
| 001 | <a id="uc-001"></a>[Anliegen einreichen](UC-001-mieteranliegen-einreichen.md) | Für Gäste und Mieterkonten speichert `PersistentCaseService` Fall, Zugang, Absendeidentität und Startauftrag in PostgreSQL. | Browserprüfung für beide Zugänge. [`CamundaOutageIntakeTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/CamundaOutageIntakeTest.java) prüft die Annahme während eines Ausfalls und den nachgeholten Prozessstart. |
| 002 | <a id="uc-002"></a>[Mitarbeiterübersicht](UC-002-mieteranliegen-anzeigen.md) | `StaffCaseController` und `StaffCaseService` laden die gefilterte und sortierte Fallliste aus PostgreSQL. | Lesen ist auch bei einem Camunda-Ausfall möglich. [`StaffCaseWebTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/controller/StaffCaseWebTest.java) prüft die HTTP-Anfragen. |
| 003 | <a id="uc-003"></a>[Mitarbeiterdetail](UC-003-mieteranliegen-details-anzeigen.md) | Das Falldetail zeigt gespeicherte Falldaten sowie den internen und externen Verlauf. | Der Operate-Link öffnet die führende Prozessinstanz. Browserprüfung im Devbetrieb und [`StaffCaseWebTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/controller/StaffCaseWebTest.java). |
| 004 | <a id="uc-004"></a>[Mit KI formulieren](UC-004-ki-analyse-durchfuehren.md) | Der Spring-AI-Adapter liefert einen Entwurf als SSE-Stream. Mitarbeitende entscheiden über die Übernahme. PropertyFlow speichert den Entwurf nicht. | Mitarbeiterrolle, Prozessfreigabe, sitzungsgebundener Abbruch, Timeout und manueller Ersatzbetrieb sind [technisch geprüft](../evaluation/ki-formulierung-2026-11-16.md). Die Modellqualität ist nicht evaluiert. |
| 005 | <a id="uc-005"></a>[Mieterkonto eröffnen](UC-005-userkonto-eroeffnen.md) | Nach der Codeprüfung über `TenantLoginController` und `TenantOtpService` legt `TenantAccountService` das Konto in `pf_tenant_account` an. | Codeprüfung, eigene und fremde Fälle sowie [Registrierung im Browser](../../src/test/browser/dev-accounts.test.mjs) geprüft. |
| 006 | <a id="uc-006"></a>[Mitarbeiter anmelden](UC-006-mitarbeiter-anmelden.md) | `RegularStaffLoginController` und `StaffOtpService` prüfen die Anmeldung mit E-Mail-Einmalcode und Mitarbeiterkonto in `pf_staff_account`. | Anmeldung mit Mailpit geprüft. Im Devbetrieb zeigt die Anmeldeseite die lokale Adresse. |
| 007 | <a id="uc-007"></a>[Mitarbeiterkonto anlegen](UC-007-mitarbeiterkonto-anlegen.md) | Das erste Verwaltungskonto entsteht über `StaffBootstrapCommand`. Weitere Konten legt die Verwaltung über `AccountAdministrationService` im Browser an. Die Anlage wird in `pf_account_audit` protokolliert. | Die reguläre Kontoanlage vergibt nur die Mitarbeiterrolle. Im Browser und mit [`AccountLifecyclePostgresTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/AccountLifecyclePostgresTest.java) geprüft. |
| 008 | <a id="uc-008"></a>[Eigenen Fall einsehen](UC-008-eigenen-fall-einsehen.md) | Persönlicher Fall-Link oder «Meine Fälle» mit Übersicht und Detailansicht aus PostgreSQL. | Beim Kontozugriff entscheidet die aktuelle Kontaktadresse bei jeder Anfrage. Fremdzugriff geprüft. |
| 009 | <a id="uc-009"></a>[Fall ergänzen](UC-009-mieteranliegen-ergaenzen.md) | `TenantMessageService` speichert Nachrichten über Fall-Link und Mieterkonto in `pf_tenant_message` und erfasst bei angemeldeten Mietern das Konto. | Übergabe an Camunda und Versandauftrag. Geprüft im Browser und mit [`TenantMessagePostgresTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/TenantMessagePostgresTest.java). |
| 010 | <a id="uc-010"></a>[Externe Nachricht](UC-010-externe-fallnachricht-veroeffentlichen.md) | `StaffMessageService` speichert die Nachricht, den zugehörigen Befehl und den Versandauftrag. | Camunda steuert die Veröffentlichung. [`StaffMessageCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/StaffMessageCamundaTest.java) prüft den Ablauf. |
| 011 | <a id="uc-011"></a>[Internes Memo](UC-011-internes-memo-erfassen.md) | `CaseDataService` speichert das Memo mit Mitarbeiter-ID in `pf_internal_memo`. Mieter haben keinen Zugriff. | Mitarbeiterrolle und Prozessfreigabe erforderlich. [`CaseDataPostgresTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/CaseDataPostgresTest.java). |
| 012 | <a id="uc-012"></a>[Fall steuern](UC-012-fall-fachlich-steuern.md) | Bearbeitung fortsetzen, Dringlichkeit ändern und Zuordnung bearbeiten. Aufträge werden dauerhaft gespeichert. | Die führende Camunda-Instanz gibt die Aktionen frei. [`StaffDecisionPostgresTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/StaffDecisionPostgresTest.java) · [Abgleich mit OpenAPI](UC-012-fall-fachlich-steuern.md#fortsetzung-openapi) |
| 013 | <a id="uc-013"></a>[Wiedervorlage](UC-013-wiedervorlage-verwalten.md) | `FollowUpCommandService` speichert Aufträge zum Setzen, Ändern und Löschen einer Wiedervorlage. | [`CaseWaitCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/CaseWaitCamundaTest.java) prüft Terminablauf, Änderungen und Unterbrechung durch Mieternachrichten. |
| 014 | <a id="uc-014"></a>[Abschliessen](UC-014-fall-abschliessen.md) | Mitarbeitende können Fälle über `CaseClosureService` abschliessen und eine individuelle Nachricht separat veröffentlichen. | [`CaseClosureCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/CaseClosureCamundaTest.java) prüft den manuellen Abschluss. Der automatische Abschluss ist technisch vorhanden und bleibt bis zur bestandenen Evaluation und Freigabe gesperrt. |
| 015 | <a id="uc-015"></a>[Wiedereröffnen](UC-015-fall-wiedereroeffnen.md) | `CaseReopenService` speichert den Auftrag zur Wiedereröffnung. | Eine neue Instanz übernimmt die Fallführung. [`CaseReopenCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/CaseReopenCamundaTest.java) prüft den Wechsel. |
| 016 | <a id="uc-016"></a>[Dringlichkeit bewerten](UC-016-dringlichkeit-automatisch-bewerten.md) | `ConversationEvaluationService` und `ConversationAnalyzer` bewerten die Dringlichkeit im Camunda-Teilprozess «Gespräch auswerten». Das Ergebnis wird am Fall gespeichert. | Ohne verfügbare KI folgt die Mitarbeiterprüfung. [`ConversationEvaluationPostgresTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/ConversationEvaluationPostgresTest.java) prüft den technischen Ablauf. |
| 017 | <a id="uc-017"></a>[Antwort auswerten](UC-017-mieterantwort-auswerten.md) | `ConversationEvaluationService` und `TenantReplyService` verarbeiten Mieterantworten. Auswertung und Antwortbedarf werden pro Frage gespeichert. | [`TenantReplyCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/TenantReplyCamundaTest.java) und PostgreSQL-Tests prüfen den Ablauf. Die fachliche Modellqualität bleibt offen. |
| 018 | <a id="uc-018"></a>[Empfehlung/RAG](UC-018-zustaendigkeit-und-vorgehen-empfehlen.md) | Im Fallprozess verwendet `RecommendationService` die Wissenssuche mit pgvector und freigegebenen Quellen. Die Ergebnisse werden am Fall gespeichert. | Die Integration ist in [Block 4](../abgabe/block-4-persistenz.md) beschrieben (Migration V13). Ein fachlich freigegebener produktiver Wissensbestand und die Gesamtabnahme stehen aus. |
| 019 | <a id="uc-019"></a>[Benachrichtigen](UC-019-fallbenachrichtigung-zustellen.md) | `CaseMailService` speichert Versandaufträge und Zustellzustände. Im Devbetrieb gehen E-Mails per SMTP an Mailpit. | Eigener Camunda-Mailprozess. Die separate Outbox für administrative Ersatzlinks arbeitet ohne Camunda. Nicht jede Fehlerphase wurde erneut geprüft. |
| 020 | <a id="uc-020"></a>[E-Mail-Eingang](UC-020-mieteranliegen-per-e-mail-entgegennehmen.md) | Der E-Mail-Eingang ist nicht implementiert. Mailpit empfängt im Devbetrieb die ausgehenden Nachrichten. | Für die sichere Annahme, Feldbelegung und Fallzuordnung fehlt der Kanalvertrag. |
| 021 | <a id="uc-021"></a>[KI-Rückfrage](UC-021-ki-rueckfrage-vorschlagen.md) | `AutomaticQuestionService` prüft die Auswahl aus dem freigegebenen Fragenkatalog im Teilprozess «Automatische Abklärung». | [`AutomaticQuestionCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/AutomaticQuestionCamundaTest.java) prüft automatische Fragerunden. Die vollständige Umsetzung freier interaktiver Vorschläge steht aus. |
| 022 | <a id="uc-022"></a>[Mieter anmelden](UC-022-mieter-anmelden.md) | Mieter melden sich unter `/mieter/anmelden` mit ihrem dauerhaften Konto und einem E-Mail-Einmalcode an. | Nach einem Neustart ist eine [erneute Anmeldung](../../src/test/browser/dev-accounts.test.mjs) erforderlich. Ein dauerhaftes Sitzungscookie ersetzt den Identitätsnachweis nicht. |
| 023 | <a id="uc-023"></a>[MCP-Zugriff delegieren](UC-023-mcp-zugriff-delegieren.md) | OAuth mit PKCE, persistente Delegationen, Widerruf und Browserbestätigung für Schreibaktionen sind im Backend umgesetzt. | [Nachweise und offene Abnahmen](#uc-023-mcp-zugriff) |
| 024 | <a id="uc-024"></a>[Fall-Link ersetzen](UC-024-fall-link-widerrufen-oder-ersetzen.md) | Die Fallzugangsverwaltung prüft Identität und Postfachcode. `CaseAccessAdministrationService` ersetzt den Link atomar und speichert Audit und Versandauftrag in derselben Transaktion. | Die Outbox arbeitet unabhängig von Camunda. [`AccountLifecyclePostgresTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/AccountLifecyclePostgresTest.java) prüft unter anderem den Wiederholungsschutz. |
| 025 | <a id="uc-025"></a>[Kontaktadresse ändern](UC-025-fall-kontaktadresse-aendern.md) | Mit der geprüften Zieladresse wird der Fall-Link ersetzt. Die ursprüngliche Adresse bleibt erhalten. | Ab der nächsten Anfrage gilt die neue Zuordnung. Browserprüfung und [`AccountLifecyclePostgresTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/AccountLifecyclePostgresTest.java). |
| 026 | <a id="uc-026"></a>[Abmelden](UC-026-abmelden.md) | Mieter und Mitarbeitende melden sich über `POST /abmelden` ab. Nach der CSRF-Prüfung endet die aktuelle Browsersitzung. | Browserprüfung und [`BackendAccessParityPostgresTest`](../../src/test/java/com/pertegato/propertyflow/access/web/BackendAccessParityPostgresTest.java). |
| 027 | <a id="uc-027"></a>[Kritisch entscheiden](UC-027-kritische-fallentscheidung-treffen.md) | Umgesetzt über die Mitarbeiterprüfung und «Bearbeitung fortsetzen» ([UC-012](UC-012-fall-fachlich-steuern.md)). | [`CriticalReviewCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/CriticalReviewCamundaTest.java) prüft den Ablauf. Gemäss [Entscheid vom 25.11.2026](UC-027-kritische-fallentscheidung-treffen.md#entscheidung-uc-027) ist kein eigener Freigabe-, Ablehnungs- oder Klärungsablauf vorgesehen. Die Fortsetzung allein gibt weder Kosten noch Aufträge frei. |
| 028 | <a id="uc-028"></a>[Antwortbedarf aufheben](UC-028-antwortbedarf-aufheben.md) | Die Mitarbeiteraktion speichert den Auftrag und dokumentiert die Aufhebung mit der handelnden Person. | [`TenantReplyCamundaTest`](../../src/test/java/com/pertegato/propertyflow/caseprocessing/workflow/TenantReplyCamundaTest.java) prüft die Prozessübergänge. Der Browsertest für Konten prüft die Aktion nicht separat. |
| 029 | <a id="uc-029"></a>[Mitarbeiterzugriff entziehen](UC-029-mitarbeiterzugriff-entziehen.md) | Kontosperre und Rollenentzug mit Audit, Absende-ID und Schutz des letzten Verwaltungskontos. `McpOAuthDelegations` prüft die Rolle beim nächsten Mitarbeiterzugriff erneut. | Entzug in laufender Websitzung und parallele Änderungen geprüft. `McpOAuthFlowTest` simuliert den Rollenentzug. Offen sind ein durchgehender MCP-Test nach Kontosperre in PostgreSQL und die [Workspace-Abnahme](#uc-023-mcp-zugriff). |

## UC-023 MCP-Zugriff

Das reguläre Backend unterstützt OAuth mit PKCE und speichert Delegationen
in PostgreSQL. Der Endpunkt `/mcp` ist [standardmässig deaktiviert](../../dev/README.md#mcp-fallstand-mit-oauth).
Mieter und Mitarbeitende können einem Client Rechte ihrer Rolle erteilen und
die Verbindung unter «Verbundene Apps» widerrufen. Mit einem Schreibrecht kann
der Client eine Aktion vorbereiten. Die Person bestätigt die Daten im Browser
gemäss [ADR-006](../architecture/adr/ADR-006-mcp-mieterwerkzeuge-und-nachrichtenfreigabe.md#entscheidung).

| Nachweis | Geprüfter Umfang |
| --- | --- |
| [OAuth](../../src/test/java/com/pertegato/propertyflow/access/oauth/McpOAuthFlowTest.java) und [HTTP mit PostgreSQL](../../src/test/java/com/pertegato/propertyflow/caseprocessing/mcp/FallstandMcpHttpTest.java) | Die automatisierten Tests prüfen Anmeldung, Zustimmung, PKCE, Fallabruf und Widerruf. Der OAuth-Test simuliert zusätzlich den Entzug der Mitarbeiterrolle. |
| [Werkzeugaufruf](../../src/test/java/com/pertegato/propertyflow/caseprocessing/mcp/BackendMcpConfigurationTest.java), [Bestätigungsseite](../../src/test/java/com/pertegato/propertyflow/caseprocessing/controller/McpMessageConfirmationWebTest.java) und [Speicherung](../../src/test/java/com/pertegato/propertyflow/caseprocessing/service/PersistentMcpMessageConfirmationsTest.java) | Die Tests prüfen die Bestätigung mit dem richtigen Konto, Abbruch, Ablauf und Widerruf sowie die einmalige Ausführung einer bestätigten Meldung. |
| [Claude Code am 25.11.2026](../abgabe/block-3-services.md#3-mcp-werkzeug) | Der Testmieter konnte eigene Fälle auflisten und einen eigenen Fall lesen. Fremde und unbekannte Fälle ergaben dieselbe Ablehnung. Nach dem Widerruf wurde `meldung_erstellen` abgewiesen. Dieser Lauf belegt keine erfolgreiche Schreibaktion. |

**Noch offen** sind die [vollständige Abnahme im ChatGPT-Workspace](../specifications/mcp-werkzeuge.md#chatgpt-abnahme)
einschliesslich URL-Modus, Browserbestätigung und Fortsetzung des Aufrufs
sowie die separate Betriebsfreigabe.

## Datenbankstand

Das Backend verwendet das [Initialschema der fünf Module](../../src/main/resources/db/backend-migration/README.md)
und alle nachfolgenden Updates. Die [Migrationsübersicht](../architecture/datenbankmigrationen.md#weitere-schemaänderungen)
nennt die Änderungen je Version und die nächste freie Versionsnummer.

`access` verwaltet die Konten. `caseprocessing` speichert die Fälle mit ihren
Analyseergebnissen und Empfehlungen. Seit V13 verwaltet `recommendation`
für UC-018 zwei eigene Tabellen mit Dokumenten und Abschnitten. Der Wissensindex enthält keine Falldaten.
`intake` und `triage` haben keine eigenen Tabellen.

## Nachweise und verbleibende Arbeit

- [Devbetrieb und Camunda](../evaluation/devbetrieb-2026-11-16.md)
- [Konten- und Zugriffsprüfung](../evaluation/konten-und-zugriffe-2026-11-16.md)
- [Annahmen und technische Konkretisierung](../architecture/konten-und-zugangsverwaltung-2026-11-16.md)

[KI-Formulierung: Annahmen](../architecture/ki-formulierung-2026-11-16.md) ·
[Technische Prüfung](../evaluation/ki-formulierung-2026-11-16.md)

Die lesende Betriebsübersicht `/mitarbeiter/betrieb` zeigt auffällige persistente
Aufträge. Autorisierung, Projektion und Datenbankfehler sind geprüft. Sie ersetzt
keine auditierte Klärung oder erneute Ausführung. Alle acht ausführbaren BPMN
liegen nun unter `src/main/resources/bpmn` und werden mit dem JAR ausgeliefert.
Ein eigener GitHub-Job prüft den integrierten Betrieb mit PostgreSQL, Camunda und
Mailpit; lokale Nachweise und Grenzen stehen im oben verlinkten Prüfbericht und
in [Betrieb, BPMN und CI](../architecture/betriebsuebersicht-und-ci-2026-11-16.md).

Neben den [offenen MCP-Abnahmen](#uc-023-mcp-zugriff) stehen der E-Mail-Eingang,
die auditierte Klärung oder Wiederaufnahme ungewisser Aufträge und die
vollständige Ausfall- und Parallelitätsmatrix aller KI- und Prozessphasen aus.

Der automatische Abschluss bleibt bis zur bestandenen Evaluation und Freigabe gesperrt.
