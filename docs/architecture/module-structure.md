# Modulstruktur des PropertyFlow-Backends

## Zweck

Dieses Dokument beschreibt die interne Struktur des PropertyFlow-Backends.

Die Entscheidung für einen modularen Monolithen ist in
[docs/architecture/adr/ADR-001-grundarchitektur.md](adr/ADR-001-grundarchitektur.md) dokumentiert.

Dieses Dokument konkretisiert diese Entscheidung und definiert:

- die fachlichen Module des Backends
- die interne Struktur eines Moduls
- die erlaubten Abhängigkeiten
- die Kommunikation zwischen Modulen
- den Umgang mit Persistenz, externen Systemen und Camunda 8

Ziel ist eine klare Trennung der fachlichen Verantwortlichkeiten und eine
Struktur, die Änderungen und Tests einzelner Module erleichtert.


## Grundprinzip

Das Backend wird primär nach fachlichen Verantwortlichkeiten strukturiert.

Nicht vorgesehen ist eine globale technische Schichtenstruktur wie:

```text
propertyflow/
├── config/
├── controller/
├── service/
├── repository/
└── entity/
```

Stattdessen werden technische Verantwortlichkeiten innerhalb der
fachlichen Module gekapselt:

```text
propertyflow/
├── intake/
├── triage/
├── recommendation/
└── caseprocessing/
```

Innerhalb eines Moduls kann anschliessend nach technischen
Verantwortlichkeiten strukturiert werden.


## Fachliche Module

### Intake

Das Modul `intake` ist für die Entgegennahme neuer Mieteranliegen
verantwortlich. Es ruft die Fallanlage in `caseprocessing` synchron auf.

Typische Verantwortlichkeiten:

- Entgegennahme neuer Mieteranliegen
- Validierung der Eingangsdaten
- initiale Zuordnung von Mieter und Mietobjekt
- Übergabe der geprüften Einreichung an `caseprocessing` über den öffentlichen Vertrag zur Fallanlage
- Bestätigung der Annahme nach erfolgreicher Fallanlage


### Triage

Das Modul `triage` ist für die Analyse und erste fachliche Einordnung eines
Mieteranliegens verantwortlich.

Typische Verantwortlichkeiten:

- Strukturierung von Freitext
- Ermittlung relevanter Merkmale
- Dringlichkeitsbewertung
- Validierung der KI-Ausgabe
- Bereitstellung eines Triage-Ergebnisses


### Recommendation

Das Modul `recommendation` erstellt eine fachlich begründete
Zuständigkeits- und Handlungsempfehlung.

Typische Verantwortlichkeiten:

- Retrieval relevanter Wissensinhalte
- Verwendung von Richtlinien, Regelwerken und geeigneten früheren Fällen
- Erstellung einer Handlungsempfehlung
- Nachweis der für die Empfehlung verwendeten Quellen
- Validierung der KI-Ausgabe


### Case Processing

Das Modul `caseprocessing` besitzt den Fall ab der Anlage und über seinen
gesamten Lebenszyklus. Es stellt die Fallanlage für `intake` bereit und
unterstützt die weitere Bearbeitung durch die Immobilienbewirtschaftung.

Typische Verantwortlichkeiten:

- Vergabe der Case-ID und gemeinsame Speicherung des Falls mit «Eingegangen» und des Camunda-Startauftrags in einer Datenbanktransaktion
- Darstellung des fachlichen Bearbeitungszustands
- menschliche Prüfung von KI-Empfehlungen
- Annahme, Korrektur oder Ablehnung einer Empfehlung
- fachliche Weiterbearbeitung eines Mieteranliegens
- Integration der langlebigen Bearbeitung mit Camunda 8


## Interne Struktur eines Moduls

Ein Modul kann abhängig von seinen Anforderungen beispielsweise folgende
interne Struktur besitzen:

```text
intake/
├── controller/
├── service/
├── domain/
├── persistence/
└── config/
```

Nicht jedes Modul muss alle diese Packages besitzen.

Packages werden nur eingeführt, wenn im jeweiligen Modul eine entsprechende
Verantwortung vorhanden ist.


## Controller

Controller bilden eine Schnittstelle zwischen dem PropertyFlow-Backend und
externen Aufrufern wie dem Web-Frontend.

Sie sind insbesondere verantwortlich für:

- Entgegennahme von HTTP-Requests
- technische Eingabevalidierung
- Umwandlung von Request-Daten
- Aufruf eines geeigneten Application Service
- Erzeugung der HTTP-Response

Controller enthalten keine eigentliche Geschäftslogik und greifen nicht
direkt auf Datenbank-Repositories zu.

Beispiel:

```text
HTTP Request
     ↓
Controller
     ↓
Service
```


## Service

Services implementieren beziehungsweise orchestrieren die fachlichen
Anwendungsfälle eines Moduls.

Sie koordinieren beispielsweise:

- Domain-Objekte
- Persistenzzugriffe
- fachliche Prüfungen
- Aufrufe externer Schnittstellen
- Übergänge zu anderen fachlichen Verarbeitungsschritten

Ein Service beschreibt damit primär, **was im Rahmen eines Anwendungsfalls
geschehen muss**.

Technische Details eines externen Systems sollen nicht direkt in der
Service-Logik implementiert werden.


## Domain

Das Domain-Package enthält das fachliche Modell eines Moduls.

Dazu können gehören:

- fachliche Objekte
- Value Objects
- fachliche Zustände
- fachliche Regeln
- fachliche Enums

Beispiele:

```text
TenantRequest
Urgency
TriageResult
Recommendation
CaseDecision
```

Domain-Code soll möglichst unabhängig von technischen Frameworks wie
Spring, JPA, Camunda oder konkreten LLM-Providern bleiben.


## Persistence

Das Persistence-Package kapselt die technische Datenhaltung eines Moduls.

Dazu können gehören:

- JPA Entities
- Spring-Data-Repositories
- Mapper
- Persistence Adapter

Beispiel:

```text
Service / Domain
       ↓
Persistence Adapter
       ↓
JPA Repository
       ↓
PostgreSQL
```

Ein Modul darf nicht direkt auf die Persistence-Implementierung eines
anderen Moduls zugreifen.


## Externe Integrationen

Technische Integrationen zu externen Systemen werden innerhalb des
zuständigen Moduls gekapselt.

Dazu gehören beispielsweise:

- LLM-Provider
- E-Mail-System
- Mieterstammdatensystem
- Vector Store
- Camunda 8

Die Fachlogik soll nicht direkt von einer konkreten Provider-Bibliothek
abhängen.

Stattdessen werden geeignete Schnittstellen beziehungsweise Adapter
verwendet.

Beispiel:

```text
TriageService
     ↓
AI Interface
     ↓
Spring-AI-Adapter
     ↓
LLM Provider
```

Dadurch kann ein externer Provider ausgetauscht werden, ohne die
Fachlogik des Moduls wesentlich zu verändern.


## Camunda-Integration

Camunda 8 ist für die Orchestrierung des Fallprozesses und die
Veranlassung aller fachlichen Statuswechsel nach der Fallanlage
verantwortlich.

Mitarbeiteraktionen setzen eine Freigabe durch den zugehörigen Prozess voraus.
Web und MCP sperren fachliche Bearbeitungsaktionen vor dem Prozessstart und
bei Camunda-Ausfall gemäss [FALL-06](../specifications/fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow).

Job Worker befinden sich auf der Integrationsgrenze zwischen Camunda und
der PropertyFlow-Fachlogik.

Ein Job Worker:

- nimmt einen von Camunda bereitgestellten Job entgegen
- liest die notwendigen Prozessvariablen
- ruft den zuständigen PropertyFlow-Service auf
- meldet das Ergebnis an Camunda zurück

Der Job Worker selbst soll keine umfangreiche Fachlogik enthalten.

Beispiel:

```text
Camunda 8
    ↓
Job Worker
    ↓
TriageService
    ↓
fachliche Verarbeitung
```

Die genaue Entscheidung zur Workflow-Orchestrierung ist in
[docs/architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md](adr/ADR-002-camunda8-workflow-orchestrierung.md)
dokumentiert.


## Abhängigkeitsregeln

Für die Module gelten folgende Regeln:

1. Ein Modul darf seine eigene interne Struktur frei verwenden.

2. Controller greifen auf Services des eigenen Moduls zu, nicht direkt auf
   Repositories.

3. Fachlogik gehört nicht in Controller, Job Worker oder technische Adapter.

4. Ein Modul darf nicht direkt auf JPA-Repositories, Entities oder andere
   interne Implementierungsdetails eines anderen Moduls zugreifen.

5. Kommunikation zwischen Modulen erfolgt über explizite öffentliche
   Schnittstellen beziehungsweise klar definierte Verträge.

6. Externe Systeme werden hinter eigenen Integrationsschnittstellen
   gekapselt.

7. Domain-Code soll möglichst unabhängig von Spring, JPA, Camunda und
   konkreten KI-Providern bleiben.

8. Camunda Job Worker sind Adapter zur Prozess-Orchestrierung und keine
   Träger der eigentlichen Geschäftslogik.


## Interne Schnittstellenverträge

Die [C4-Komponentenansicht](c4-3-components.md) zeigt die Kommunikationswege.
Die [Schnittstellenübersicht](schnittstellenentwurf-block-3.md#schnittstellenübersicht)
führt die bisher erfassten Verbindungen und den Stand ihrer Verträge.

### Fallanlage · Intake und Case Processing

`intake` übergibt die geprüften Einreichungsdaten und die Absende-ID über einen
synchronen Java-Aufruf an den öffentlichen Anwendungsdienst von `caseprocessing`.
`caseprocessing` vergibt die Case-ID und speichert den Fall mit «Eingegangen»
sowie den Startauftrag in derselben Datenbanktransaktion. Nach dem Commit gibt
der Dienst das Annahmeergebnis an `intake` zurück. Für Wiederholungen gilt
[FALL-03](../specifications/fallverwaltung.md#fall-03-wiederholung-und-doppelte-einreichung).

Der asynchrone Starter übergibt den gespeicherten Startauftrag nach dem Commit
über [SS-003](schnittstellenentwurf-block-3.md#ss-003--camunda-integrationsvertrag)
an Camunda. Die Annahmebestätigung hängt vom Datenbank-Commit ab und kann
bereits erfolgen, während der Camunda-Start noch aussteht.

### Erstbewertung · Job Worker und Triage

**Umgesetzt (Stand 14.12.2026).** Der Job Worker `AutomaticEvaluationWorkers` ruft
`ConversationEvaluationService` auf; dieser lässt das Gespräch von `ConversationAnalyzer` über den Port
`AnalysisModel` auswerten. [Historischer Triage-Prototyp](../ai-usage/ki-service-vertrag.md) ·
[Asynchrone Erstbewertung](schnittstellenentwurf-block-3.md#4-architekturentscheid-für-artefakt-5)

| Aufruf | Kommunikation | Eingabe und Ergebnis |
| --- | --- | --- |
| Fallannahme → Camunda über `SS-003` | Asynchron zur Einreichung | Der Starter übergibt den bei der [Fallanlage](#fallanlage--intake-und-case-processing) gespeicherten Startauftrag im Hintergrund mit der Case-ID an Camunda. |
| Job Worker → Triage | Synchroner Java-Aufruf in PropertyFlow | Der Worker erhält die Case-ID aus dem Job, bezieht den für die Bewertung nötigen Anliegenstext über den zuständigen Anwendungsdienst und lässt ihn über `ConversationEvaluationService` von `ConversationAnalyzer` auswerten. Das Ergebnis ist eine schemageprüfte Auswertung mit Dringlichkeit oder ein Fehlercode, der zur Mitarbeiterprüfung führt. |
| Triage → `AnalysisModel` | Synchroner Java-Aufruf im Modul `triage` | Der Port erhält den minimierten Anliegenstext. Sein Adapter ruft den Modellanbieter über `SS-005` auf und liefert die Modellausgabe zur Validierung an Triage zurück. |

Der synchrone Modellaufruf belegt während der Wartezeit einen Worker-Platz.
Für den Modellaufruf ist ein Timeout festzulegen. Das Zeitbudget des
Camunda-Jobs muss das Laden der Daten, den Modellaufruf, das Speichern und die
Rückmeldung abdecken. Während des Modellaufrufs bleibt keine
Datenbanktransaktion offen. Die konkreten Zeitwerte und die Regeln für
Wiederholungen sind offen.
[Camunda Job Worker](https://docs.camunda.io/docs/8.9/components/concepts/job-workers/#timeouts)

Der zuständige Dienst der Fallbearbeitung übernimmt das Ergebnis in den
aktuellen Fallstand. Eine manuelle Einstufung hat Vorrang. Derselbe Auftrag
darf bei erneuter Zustellung keine zweite fachlich wirksame Bewertung auslösen.
Der Worker meldet den Jobabschluss nach der Speicherung. Bei Modellfehlern
greift die fachliche Regel «Mitarbeiterprüfung erforderlich» für aktive Fälle.
Wie der BPMN-Prozess nach diesem Ergebnis fortsetzt, wird im Prozessvertrag
festgelegt.
[DRING-05 und DRING-06](../specifications/dringlichkeitsbewertung.md#dring-05-erst--und-neubewertung-im-prozess) ·
[FALL-05](../specifications/fallverwaltung.md#fall-05-fachlicher-lebenszyklus)

**Geplante Prüfung.** Das Testmodell hält seine Antwort zurück. Der Browser
erhält trotzdem die Annahmebestätigung nach dem Commit. Danach prüft der Test
die Übernahme eines gültigen Ergebnisses sowie separat das Verhalten bei
Timeout und wiederholter Jobzustellung.

## Beispielhafte Paketstruktur

Eine mögliche Struktur des Backends ist:

```text
propertyflow/
├── config/
├── intake/
│   ├── controller/
│   │   └── dto/
│   ├── service/
│   ├── domain/
│   ├── config/
│   └── persistence/
│
├── triage/
│   ├── service/
│   ├── domain/
│   └── ai/
│
├── recommendation/
│   ├── service/
│   ├── domain/
│   ├── retrieval/
│   └── ai/
│
├── caseprocessing/
│   ├── controller/
│   ├── service/
│   ├── domain/
│   └── workflow/
│
└── PropertyflowApplication.java
```

Diese Struktur ist beispielhaft.

Ein Package wird nur dann eingeführt, wenn die entsprechende technische
Verantwortung tatsächlich benötigt wird.


## Konfiguration

Konfiguration wird möglichst nahe bei der Verantwortung abgelegt, zu der sie
gehört.

Modulspezifische Java-Konfiguration liegt innerhalb des entsprechenden Moduls,
zum Beispiel:

```text
triage/config/
recommendation/config/
caseprocessing/config/
```

Querschnittliche technische Konfiguration, die die gesamte Anwendung betrifft,
kann zentral unter folgendem Package abgelegt werden:

```text
propertyflow/config/
```

Laufzeitkonfiguration wie Datenbankverbindungen, Camunda-Endpunkte oder
umgebungsspezifische Properties liegt unter:

```text
src/main/resources/
```

Konfiguration darf nicht verwendet werden, um fachliche Modulgrenzen zu
umgehen.

## Abhängigkeitsrichtung

Die Pfeile zeigen die vorgesehene Richtung der Abhängigkeiten innerhalb
eines Moduls. Controller und Job Worker verwenden den Anwendungsdienst.

```mermaid
flowchart TB
    WEB["Controller"] --> SERVICE["Anwendungsdienst"]
    WORKER["Job Worker"] --> SERVICE
    SERVICE --> DOMAIN["Fachmodell und Regeln"]
    DB["Persistenzadapter"] --> DOMAIN
    KI["KI-Adapter"] --> DOMAIN
    EXTERNAL["Weitere Adapter"] --> DOMAIN

    classDef primary fill:#164e73,stroke:#60a5fa,color:#ffffff
    classDef secondary fill:#334155,stroke:#94a3b8,color:#ffffff
    class SERVICE,DOMAIN primary
    class WEB,WORKER,DB,KI,EXTERNAL secondary
```

Technische Implementierungen befinden sich möglichst an den Rändern des
Moduls.

Die fachliche Logik soll dadurch unabhängig von konkreten technischen
Integrationen bleiben.

## Datenbankmigrationen

Alle Module teilen sich eine Flyway-Versionsfolge. Beim Aufbau einer
Datenbank führt Flyway zuerst die fünf [Initialdateien V1–V5](../../src/main/resources/db/backend-migration/README.md)
und danach die [Updates ab V6](../../src/main/resources/db/backend-migration/updates/README.md) aus.

Im Initialschema legen nur `access` und `caseprocessing` Tabellen an.
Seit [V13](../../src/main/resources/db/backend-migration/updates/V13__recommendation_knowledge_index.sql)
verwaltet `recommendation` den Wissensindex in `pf_knowledge_document` und
`pf_knowledge_chunk`. Der Index enthält ausschliesslich freigegebenes Wissen
gemäss [ADR-007](adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md#entscheidung).
Fallbezogene Analysen und Empfehlungen speichert weiterhin `caseprocessing`.
`intake` und `triage` haben keine eigenen Tabellen.

Jedes Modul verwaltet seine eigenen Tabellen. Bereits angewendete Migrationen
bleiben unverändert. Hibernate/JPA darf das Schema nicht mit
`create` oder `update` verändern. Die [Migrationsdokumentation](datenbankmigrationen.md)
beschreibt die getrennten lokalen Datenbanken und nennt die
[nächste freie Version](datenbankmigrationen.md#weitere-schemaänderungen).

## Zielbild

Die Modulstruktur soll sicherstellen, dass PropertyFlow auch als einzelnes
deploybares Backend klare interne Grenzen besitzt.

Dadurch sollen insbesondere folgende Qualitätsanforderungen unterstützt
werden:

- Änderbarkeit
- Testbarkeit
- Zuverlässigkeit
- Nachvollziehbarkeit
- Austauschbarkeit externer Integrationen

Die Modulgrenzen sollen deshalb auch innerhalb des modularen Monolithen
bewusst eingehalten und nicht durch direkte Zugriffe auf interne
Implementierungsdetails umgangen werden.
