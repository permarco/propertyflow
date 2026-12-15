# C4 Level 2 – Containeransicht

Innerhalb der Systemgrenze liegen die **Spring-Boot-Anwendung** und
**PostgreSQL**. Die Anwendung liefert die Weboberfläche mit Thymeleaf aus.
PostgreSQL speichert Fälle, Konten, Verlauf, Audit und Folgeaufträge.
**Camunda 8** läuft separat und verwaltet den technischen Prozesszustand
mit Aufgaben und Timern. PropertyFlow speichert die bestätigten Statuswechsel.
[Systemkontext](c4-1-context.md) · [ADR-002](adr/ADR-002-camunda8-workflow-orchestrierung.md#verantwortungsgrenzen)

**Legende für [`propertyflow-backend`](README.md#aktuell-gültig).** Durchgezogene
Pfeile zeigen implementierte Verbindungen, gestrichelte Pfeile geplante.
«Optional» bezieht sich auf den [lokalen Start](#aktivierung-und-abnahme).
Der Doppelpfeil bei `SS-003` steht für Prozessaufträge und Rückmeldungen.

```mermaid
flowchart TB
    WEB["Browser<br/>Webzugang"]
    CHAT["MCP-Client<br/>optional"]

    subgraph PF["PropertyFlow"]
        APP["Anwendung<br/>Spring Boot und Thymeleaf"]
        DB[("PostgreSQL<br/>Fachdaten und<br/>Wissensindex")]

        APP -->|"JDBC"| DB
    end

    MAIL["E-Mail-Dienst"]
    CAMUNDA["Camunda 8<br/>Prozesssteuerung"]
    MODELL["Modellserver<br/>optional"]
    STAMMDATEN["Immobilienverwaltung<br/>Stammdaten · geplant"]

    WEB -->|"SS-001"| APP
    CHAT -->|"SS-004 · MCP"| APP
    APP --->|"SS-002 · SMTP"| MAIL
    APP <--->|"SS-003"| CAMUNDA
    APP --->|"SS-005 · Modell"| MODELL
    APP -..->|"SS-006 · Stammdaten"| STAMMDATEN

    linkStyle default stroke:#6087a8,stroke-width:2px
    classDef external fill:#1e293b,stroke:#8292a8,color:#ffffff
    classDef container fill:#164e73,stroke:#60a5fa,color:#ffffff
    class WEB,CHAT,MAIL,CAMUNDA,MODELL,STAMMDATEN external
    class APP,DB container
    style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

## Schnittstellen in der Anwendung

Die [Komponentenansicht](c4-3-components.md) zeigt die internen Aufrufe.
Die technischen Verträge stehen in der [Schnittstellenübersicht](schnittstellenentwurf-block-3.md#schnittstellenübersicht).

| ID | Teil der Anwendung | Aufgabe |
| --- | --- | --- |
| **SS-001** | Spring MVC und Thymeleaf | Stellen Formulare, Anmeldung und Fallansichten bereit. Die Formulierungshilfe überträgt den Vorschlag als Server-Sent Events (SSE) an den Browser. [ADR-003](adr/ADR-003-praesentationsschicht.md#entscheidung) |
| **SS-002** | SMTP-Adapter | Versendet Einmalcodes und Fallbenachrichtigungen. Für jede Fallbenachrichtigung startet PropertyFlow aus dem gespeicherten Auftrag einen [eigenen Versandprozess](schnittstellenentwurf-block-3.md#ss-002--versand-von-fallbenachrichtigungen). Der [E-Mail-Eingang](../use_cases/UC-020-mieteranliegen-per-e-mail-entgegennehmen.md) bleibt offen. |
| **SS-003** | Camunda-Client und Job Worker | Der Client startet Prozesse, korreliert Nachrichten und schliesst Benutzeraufgaben ab. Worker übernehmen Jobs und melden das Ergebnis zurück. [ADR-002](adr/ADR-002-camunda8-workflow-orchestrierung.md#integrationsprinzipien) |
| **SS-004** | MCP-Adapter | Bietet unter `/mcp` ausgewählte Fallfunktionen über HTTP an. Die Dienste prüfen Konto, delegierte OAuth-Rechte und Fallzugriff. [MCP-Werkzeuge](../specifications/mcp-werkzeuge.md#anmeldung-und-fallrechte) |
| **SS-005** | Modelladapter | Rufen über Spring AI das konfigurierte Sprachmodell für Triage, Empfehlungen, Abschlussbeurteilung und Formulierung auf. [ADR-001](adr/ADR-001-grundarchitektur.md#beispiel--anbindung-des-sprachmodells) |
| **SS-006** | Geplante Stammdatenanbindung | Die externe Abfrage ist offen. Heute erfassen Mitarbeitende die Zuordnung als Freitext und können Vorschläge aus bereits zugeordneten Fällen übernehmen. [FALL-04](../specifications/fallverwaltung.md#fall-04-ursprungsdaten-und-zuordnung) |

## Fallannahme und Erstbewertung

1. Der Browser reicht das Anliegen über `SS-001` ein. PropertyFlow speichert
   Fall, Zugang, Prozessstartauftrag und Versandauftrag gemeinsam in PostgreSQL.
   Nach dem Commit erhält der Browser die Bestätigung mit der Case-ID.
   Die interne Aufteilung zeigt
   die [Komponentenansicht](c4-3-components.md#kommunikation-in-propertyflow).
2. PropertyFlow übergibt den gespeicherten Startauftrag im Hintergrund über
   `SS-003` an Camunda. Bei einem Camunda-Ausfall bleibt der Auftrag in
   PropertyFlow ausstehend und kann nach dem Wiederanlauf übergeben werden.
   Neue Fälle bleiben auf «Eingegangen». Mitarbeitende können Fälle lesen.
   Bearbeitungsaktionen setzen verfügbare Prozesssteuerung voraus.
3. Camunda stellt den Job zur Erstbewertung bereit. Der Worker in der
   PropertyFlow-Anwendung lädt die erforderlichen Daten über die Case-ID und
   ruft Triage intern auf. PropertyFlow speichert das Ergebnis. Der Worker
   meldet den Jobabschluss oder Fehlschlag an Camunda. Fehlt eine verwertbare
   KI-Analyse, kann der Fallprozess eine Mitarbeiterprüfung veranlassen.

[Asynchrone Erstbewertung](schnittstellenentwurf-block-3.md#4-architekturentscheid-für-artefakt-5) · [FALL-02](../specifications/fallverwaltung.md#fall-02-erfolgreiche-annahme)

## Aktivierung und Abnahme

Das [Startskript](../../dev/start.ps1) aktiviert für die lokale Entwicklung
zusätzliche Funktionen des [Backend-Profils](../../src/main/resources/application-propertyflow-backend.properties).

| Funktion | Voreinstellung in `propertyflow-backend` | Lokale Entwicklung |
| --- | --- | --- |
| Fallprozess und Versand von Fallbenachrichtigungen | `propertyflow.workflow.enabled` und `propertyflow.case-mail.enabled` sind ausgeschaltet. | `dev/start.ps1` aktiviert beide. Ausgehende E-Mails landen in Mailpit. |
| MCP | Deaktiviert | [MCP einschalten und OAuth-Client konfigurieren](../../dev/README.md#mcp-fallstand-mit-oauth). |
| Sprachmodell | Ohne konfigurierten Anbieter (`none`) | [`-LocalAi`](../../dev/README.md#lokale-ki-und-wissenssuche-adr-007) bindet Ollama ein. |
| Wissenssuche | Stichwortsuche in freigegebenen Dateien (`file`) | `-LocalAi` wählt `vector` mit lokalen Embeddings und pgvector in derselben PostgreSQL-Datenbank. [ADR-007](adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md#entscheidung) |

**Offene Abnahmen.** Für die produktive Vektorsuche steht die Freigabe
der Antwortqualität aus. Der [automatische Fallabschluss](../evaluation/automatischer-abschluss.md#technisch-umgesetzt-fachliche-freigabe-weiterhin-gesperrt)
bleibt gesperrt. Der vollständige MCP-Nachweis im ChatGPT-Workspace und
die Betriebsabnahme sind offen. [Projektkontext](../project-context.md#aktueller-umsetzungsstand) ·
[Umsetzungsmatrix](../use_cases/umsetzungsstand-2026-11-16.md#nachweise-und-verbleibende-arbeit)
