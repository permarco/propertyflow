# Architektur

Dieser Ordner enthält die verbindlichen Architekturdokumente sowie datierte Pläne und Umsetzungsnotizen.
Bei Widersprüchen gelten die akzeptierten ADRs und die aktuell gültigen Dokumente; datierte Dokumente
beschreiben den Stand ihres Datums.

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
| [ADRs](adr/) | ADR-001 bis ADR-007 |
| [BPMN-Prozess](bpmn/README.md) | Fallprozess, Teilprozesse, Layoutregeln; mit historischem Teil |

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
