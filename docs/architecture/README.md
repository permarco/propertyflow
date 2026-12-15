# Architektur

Dieser Ordner enthält die verbindlichen Architekturdokumente sowie datierte Pläne und Umsetzungsnotizen.
Bei Widersprüchen gelten die akzeptierten oder entschiedenen [ADRs](#architekturentscheidungen)
und die aktuell gültigen Dokumente. Datierte Dokumente geben den damaligen Stand wieder.

## Aktuell gültig

Die drei C4-Ansichten zeigen das integrierte Backend (`propertyflow-backend`)
mit Stand vom 15.12.2026. Das frühere Profil `frontend-demo` ist abgelöst.
[Projektkontext](../project-context.md#aktueller-umsetzungsstand)

Durchgezogene Pfeile zeigen implementierte Verbindungen. **Optional** markiert
Funktionen, die beim [lokalen Start](../../dev/README.md#starten-und-stoppen)
zusätzliche Konfiguration benötigen. Gestrichelte Pfeile zeigen geplante Anbindungen.
Die [Containeransicht](c4-2-container.md#aktivierung-und-abnahme) erklärt,
was beim Start aktiv ist und welche produktiven Freigaben noch ausstehen.

| Dokument | Inhalt |
|---|---|
| [C4 Level 1 – Systemkontext](c4-1-context.md) | Akteure und Nachbarsysteme |
| [C4 Level 2 – Container](c4-2-container.md) | Container und Schnittstellen SS-001 bis SS-006 |
| [C4 Level 3 – Komponenten](c4-3-components.md) | Komponenten im Backend |
| [Modulstruktur](module-structure.md) | Fachmodule und Abhängigkeitsregeln |
| [ER-Sicht](er-modell.md) | Tabellen und Beziehungen des Backends |
| [Datenbankmigrationen](datenbankmigrationen.md) | Migrationen je Modul und gemeinsame Updates |
| [Schnittstellenentwurf Block 3](schnittstellenentwurf-block-3.md#schnittstellenübersicht) | Technische Verträge und Stand der Anbindungen SS-001 bis SS-006 |
| [Zugriffsvertrag Mitarbeiter-Login](zugriffsvertrag-mitarbeiter-login.md) | Gemeinsamer Zugriffsvertrag für Login, Übersicht und Detail |
| [BPMN-Prozess](bpmn/README.md) | Fallprozess, Teilprozesse, Layoutregeln; mit historischem Teil |

## Architekturentscheidungen

Der Status jeder Entscheidung steht im jeweiligen [Architecture Decision Record (ADR)](adr/).
Den Umsetzungsstand und die Nachweise pro Use Case zeigt die
[Umsetzungsmatrix](../use_cases/umsetzungsstand-2026-11-16.md).

| ADR | Thema | Status |
| --- | --- | --- |
| [ADR-001](adr/ADR-001-grundarchitektur.md) | Modularer Monolith als Grundarchitektur des Backends | Akzeptiert |
| [ADR-002](adr/ADR-002-camunda8-workflow-orchestrierung.md) | Camunda 8 steuert langlebige Prozesse | Akzeptiert |
| [ADR-003](adr/ADR-003-praesentationsschicht.md) | Thymeleaf für serverseitiges HTML und Vanilla JavaScript für interaktive Funktionen | Akzeptiert |
| [ADR-004](adr/ADR-004-tokenbasierter-mieterzugriff.md) | Persönlicher Fall-Link für Mieter ohne Benutzerkonto | Akzeptiert |
| [ADR-005](adr/ADR-005-zugriffsmodell.md) | Persönliche Konten und fallbezogener Zugriff über Web und MCP | **Vorgeschlagen** |
| [ADR-006](adr/ADR-006-mcp-mieterwerkzeuge-und-nachrichtenfreigabe.md) | Serverseitige Bestätigung wichtiger MCP-Schreibaktionen | Entschieden am 17.11.2026 |
| [ADR-007](adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md) | Vektorsuche mit pgvector für freigegebenes Wissen | Entschieden am 28.11.2026 |

## Datierte Pläne und Umsetzungsnotizen

| Dokument | Stand | Hinweis |
|---|---|---|
| [Backend-Umsetzungsplan](backend-umsetzungsplan.md) | 14.11.2026 | Historischer Plan; Namen weichen vom Code ab |
| [Bestandsliste Frontend-Demo](demo-bestandsliste.md) | 14.11.2026 | Historisch; Demo am 25.11.2026 entfernt |
| [Implementierungsannahmen](implementierungsannahmen-2026-11-15.md) | 15.11.2026 | Annahmen zum damaligen Umsetzungsschritt |
| [Betriebsübersicht und CI](betriebsuebersicht-und-ci-2026-11-16.md) | 16.11.2026 | Teststrategie und integrierte CI; weitgehend aktuell |
| [Ablösung der Frontend-Demo](frontend-demo-ablosung-2026-11-16.md) | 16.11.2026 | Abgeschlossen mit #50 |
| [KI-Formulierung](ki-formulierung-2026-11-16.md) | 16.11.2026 | Umsetzung und Annahmen zur interaktiven Formulierung |
| [Konten und Zugangsverwaltung](konten-und-zugangsverwaltung-2026-11-16.md) | 16.11.2026 | Annahmen und Umsetzung zu Konten und Fallzugängen |
