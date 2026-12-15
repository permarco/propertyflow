# C4 Level 3 – Komponentenansicht

Die [Containeransicht](c4-2-container.md) zeigt die Anwendung als Ganzes.
Hier sieht man, wie ihre fünf Fachmodule mit den Adaptern zusammenarbeiten.
Alle laufen in einer Spring-Boot-Anwendung. PostgreSQL bleibt ein eigener
Container innerhalb der Systemgrenze.

**Legende für [`propertyflow-backend`](README.md#aktuell-gültig).** Durchgezogene
Pfeile zeigen implementierte Verbindungen, gestrichelte Pfeile geplante.
«Optional» kennzeichnet Dienste, die lokal separat aktiviert werden.

```mermaid
flowchart TB
    WEB["Browser"]
    CHAT["MCP-Client<br/>optional"]

    subgraph PF["PropertyFlow"]
        subgraph APP["Spring Boot"]
            MVC["Web-Adapter<br/>Spring MVC und Thymeleaf"]
            MCP["MCP-Adapter"]

            ZUGANG["access<br/>Konten und Rechte"]
            INTAKE["intake<br/>Fallannahme"]
            TRIAGE["triage<br/>Analyse und Dringlichkeit"]
            EMPFEHLUNG["recommendation<br/>Wissenssuche und<br/>Empfehlung"]
            BEARBEITUNG["caseprocessing<br/>Fälle und Nachrichten"]

            SMTP["SMTP-Adapter"]
            WORKFLOW["Camunda-Client<br/>und Job Worker"]
            KI["Modelladapter<br/>Spring AI"]
            ZUORDNUNG["Stammdatenadapter<br/>geplant"]
        end

        DB[("PostgreSQL<br/>mit pgvector")]
    end

    MAIL["E-Mail-Dienst"]
    CAMUNDA["Camunda 8"]
    MODELL["Modellserver<br/>optional"]
    STAMMDATEN["Immobilienverwaltung<br/>Stammdaten · geplant"]

    WEB -->|"SS-001"| MVC
    CHAT --->|"SS-004"| MCP
    MVC --> ZUGANG
    MVC --> INTAKE
    MVC --> BEARBEITUNG
    MCP -->|"Delegation"| ZUGANG
    MCP -->|"Fallfunktionen"| BEARBEITUNG

    ZUGANG -->|"Einmalcode"| SMTP
    INTAKE -->|"Fallanlage"| BEARBEITUNG
    BEARBEITUNG <-->|"Aufträge und Jobs"| WORKFLOW
    WORKFLOW -->|"Analyse"| TRIAGE
    WORKFLOW -->|"Empfehlung"| EMPFEHLUNG
    WORKFLOW -->|"Fallversand"| SMTP
    TRIAGE --> KI
    EMPFEHLUNG --> KI
    BEARBEITUNG -->|"Formulierung"| KI
    BEARBEITUNG -.-> ZUORDNUNG

    SMTP --->|"SS-002"| MAIL
    WORKFLOW <---->|"SS-003"| CAMUNDA
    KI -->|"SS-005"| MODELL
    ZUORDNUNG -...->|"SS-006"| STAMMDATEN
    APP -->|"JDBC"| DB

    linkStyle default stroke:#6087a8,stroke-width:2px
    classDef module fill:#164e73,stroke:#60a5fa,color:#ffffff
    classDef adapter fill:#334155,stroke:#6d8eae,color:#ffffff
    classDef peer fill:#1e293b,stroke:#8292a8,color:#ffffff
    class ZUGANG,INTAKE,TRIAGE,EMPFEHLUNG,BEARBEITUNG module
    class MVC,MCP,SMTP,WORKFLOW,KI,ZUORDNUNG adapter
    class WEB,CHAT,MAIL,CAMUNDA,MODELL,STAMMDATEN,DB peer
    style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
    style APP fill:#1e293b,stroke:#6d8eae,stroke-width:1px,color:#ffffff
```

## Kommunikation in PropertyFlow

- **Zugriff.** Web- und MCP-Adapter rufen die Anwendungsdienste auf.
  Bei MCP prüft `access` das Konto und die Delegation. Die Falldienste
  prüfen die Berechtigung für den konkreten Fall. Der MCP-Client kann Schreibaktionen
  vorbereiten. Die angemeldete Person bestätigt den Vorgang vor der Ausführung
  im Browser. [MCP-Werkzeuge](../specifications/mcp-werkzeuge.md#anmeldung-und-fallrechte) · [UC-023](../use_cases/UC-023-mcp-zugriff-delegieren.md)
- **Fallanlage.** Intake nimmt das Anliegen entgegen und ruft die öffentliche
  Fallanlage von Case Processing synchron auf. Ab der Anlage gehört der
  Fall zu `caseprocessing`. Eine Transaktion speichert den Fall mit «Eingegangen»,
  den persönlichen Zugang sowie den Start- und den Versandauftrag. Intake
  bestätigt die Annahme nach dem Commit.
- **Fallprozess.** Der Camunda-Client startet den Fallprozess anhand des
  gespeicherten Auftrags asynchron zur Einreichung. Die Worker
  verbinden sich mit Camunda, übernehmen bereitgestellte Jobs, rufen die
  zuständigen Module auf und melden das Ergebnis zurück. Der Triage-Aufruf
  im Worker ist synchron. Nach der Fallannahme veranlasst Camunda alle
  fachlichen Statuswechsel. Mitarbeiteraktionen laufen über den führenden
  Prozess. Bei ausstehendem Prozessstart oder Camunda-Ausfall ist der
  Fallzugriff für Mitarbeitende lesend. [FALL-06](../specifications/fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow) · [Erstbewertung](module-structure.md#erstbewertung--job-worker-und-triage) · [ADR-002](adr/ADR-002-camunda8-workflow-orchestrierung.md#integrationsprinzipien)
- **Wiedervorlage.** Camunda veranlasst beim wirksamen Timerablauf die
  Mitarbeiterprüfung. Eine während der Wartezeit gespeicherte Mieternachricht
  hebt die Wiedervorlage auf und führt ebenfalls sofort zur Mitarbeiterprüfung.
  Der Worker ruft die Fallbearbeitung auf, die den aktuellen Fallstand prüft
  und den Übergang speichert. Treffen Nachricht und Timer zusammen, entsteht
  für dieselbe Wiedervorlage nur eine Mitarbeiteraufgabe.
  [FALL-11](../specifications/fallverwaltung.md#fall-11-wiedervorlage)
- **Versand.** `access` versendet Einmalcodes direkt über SMTP. Für
  Fallbenachrichtigungen startet ein eigener Dienst je gespeichertem Auftrag
  einen Camunda-Versandprozess. Der Mail-Worker ruft den Versanddienst auf.
  Ein administrativ ersetzter Fall-Link hat einen eigenen Versandauftrag
  ausserhalb von Camunda. [SS-002](schnittstellenentwurf-block-3.md#ss-002--versand-von-fallbenachrichtigungen) · [UC-024](../use_cases/UC-024-fall-link-widerrufen-oder-ersetzen.md)
- **Modellaufrufe.** Der Kasten «Modelladapter» fasst die Adapter der Module
  zusammen. Die Worker rufen die Fachlogik für Analyse und Empfehlung auf.
  Im Mitarbeiterdetail liefert die Formulierungshilfe
  einen Textvorschlag an den Browser. Erst die separate Aktion «Nachricht
  senden» veröffentlicht ihn. [ADR-001](adr/ADR-001-grundarchitektur.md#beispiel--anbindung-des-sprachmodells) · [KOM-02](../specifications/fallkommunikation.md#kom-02-llm-kommunikation-ohne-interne-memos)
- **Datenhaltung.** Der JDBC-Pfeil steht für die Persistenz innerhalb der
  [Modulgrenzen](module-structure.md#abhängigkeitsregeln). `caseprocessing`
  speichert die fallbezogenen Ergebnisse. `recommendation` sucht über
  `KnowledgeSearch` in freigegebenen Dateien oder im eigenen pgvector-Index.
  Der Index enthält Dokumente und Abschnitte ohne Falldaten. [ADR-007](adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md#entscheidung)

## Umsetzungsstand

Der externe Stammdatenadapter ist geplant. Die heutige Zuordnung verwendet
Freitext und Vorschläge aus vorhandenen Fällen. Der SMTP-Adapter dient dem
Versand. Für [eingehende Mieteranliegen per E-Mail](../use_cases/UC-020-mieteranliegen-per-e-mail-entgegennehmen.md)
fehlt noch der sichere Eingangskanal.

Die [Containeransicht](c4-2-container.md#aktivierung-und-abnahme) zeigt,
welche Funktionen beim lokalen Start aktiv sind und welche Abnahmen ausstehen.
