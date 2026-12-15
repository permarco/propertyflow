# C4 Level 1 – Systemkontext

PropertyFlow unterstützt Immobilienbewirtschaftungen bei der
KI-gestützten Triage und Bearbeitung von Mieteranliegen.

Der blaue Kasten steht für das Gesamtsystem PropertyFlow.
Über einen MCP-Client können Personen einzelne Fallfunktionen nutzen.
Für die KI-Unterstützung ruft PropertyFlow selbst den Modellserver auf.

**Legende für [`propertyflow-backend`](README.md#aktuell-gültig).** Durchgezogene
Pfeile zeigen implementierte Verbindungen, gestrichelte Pfeile geplante.
«Optional» kennzeichnet Dienste, die lokal separat aktiviert werden.

```mermaid
flowchart LR
    MIETER(["Mieterinnen<br/>und Mieter"])
    VERWALTUNG(["Mitarbeitende<br/>der Verwaltung"])
    CHAT["MCP-Client<br/>optional"]
    PF["PropertyFlow<br/>Mieteranliegen erfassen,<br/>bewerten und bearbeiten"]

    MAIL["E-Mail-Dienst"]
    CAMUNDA["Camunda 8"]
    MODELL["Modellserver<br/>optional"]
    STAMMDATEN["Immobilienverwaltung<br/>Stammdaten · geplant"]

    MIETER -->|"Anliegen melden"| PF
    VERWALTUNG -->|"Fälle bearbeiten"| PF
    MIETER --> CHAT
    VERWALTUNG --> CHAT
    CHAT -->|"Delegierte Fallfunktionen"| PF

    PF -->|"Codes und Fallhinweise"| MAIL
    PF <-->|"Fall- und Mailprozesse"| CAMUNDA
    PF -->|"KI-Unterstützung"| MODELL
    PF -.->|"Fallzuordnung"| STAMMDATEN

    linkStyle default stroke:#6087a8,stroke-width:2px
    classDef person fill:#1e293b,stroke:#8292a8,color:#ffffff
    classDef system fill:#334155,stroke:#6d8eae,color:#ffffff
    classDef propertyflow fill:#164e73,stroke:#60a5fa,color:#ffffff
    class MIETER,VERWALTUNG person
    class CHAT,MAIL,CAMUNDA,MODELL,STAMMDATEN system
    class PF propertyflow
```

## Schnittstellen an der Systemgrenze

| Schnittstelle | Aufgabe | Stand im Backend |
| --- | --- | --- |
| Mieter und Mitarbeitende → PropertyFlow | Mieter reichen Anliegen als Gast oder mit Konto ein und antworten über den persönlichen Fall-Link. Mitarbeitende melden sich per Einmalcode an und bearbeiten Fälle. [Zugriffsregeln](../specifications/fallzugriff-und-sicherheit.md#zug-04-rechte-und-vertrauensgrenzen) | Implementiert |
| PropertyFlow → E-Mail-Dienst | PropertyFlow versendet Anmeldecodes und [Fallbenachrichtigungen](../specifications/benachrichtigungen-und-zustellung.md#ben-03-speicherung-und-zuverlässige-übergabe) über SMTP. | Implementiert |
| PropertyFlow ↔ Camunda 8 | Camunda steuert den Fallprozess und den eigenständigen Versandprozess. PropertyFlow führt die Fachdaten. [ADR-002](adr/ADR-002-camunda8-workflow-orchestrierung.md#verantwortungsgrenzen) | Implementiert |
| MCP-Client → PropertyFlow | Mieter und Mitarbeitende delegieren ausgewählte Rechte an einen Client. Für wichtige Schreibaktionen bestätigen sie den konkreten Vorgang im Browser. [MCP-Werkzeuge](../specifications/mcp-werkzeuge.md#anmeldung-und-fallrechte) | Implementiert, lokal optional |
| PropertyFlow → Modellserver | PropertyFlow nutzt ein Sprachmodell für Triage, Empfehlungen, Abschlussbeurteilung und Textvorschläge. Die endgültige Entscheidung bei kritischen Fällen liegt beim Menschen. [FALL-10](../specifications/fallverwaltung.md#fall-10-automatisierung-und-menschliche-freigabe) | Implementiert, lokal optional |
| PropertyFlow → Immobilienverwaltungssystem | Die geplante Anbindung soll Stammdaten für die [Fallzuordnung](../specifications/fallverwaltung.md#fall-04-ursprungsdaten-und-zuordnung) liefern. | Geplant |
| E-Mail-Dienst → PropertyFlow | Mieter sollen Anliegen per E-Mail einreichen können. Ein sicherer Eingangskanal fehlt noch. [UC-020](../use_cases/UC-020-mieteranliegen-per-e-mail-entgegennehmen.md) | Geplant |

Die [Containeransicht](c4-2-container.md#aktivierung-und-abnahme) beschreibt die
lokale Aktivierung und die offenen Abnahmen. Die [Komponentenansicht](c4-3-components.md)
zeigt die Fachmodule und Adapter.

Externe Beauftragungen organisiert die Verwaltung ausserhalb von PropertyFlow.
