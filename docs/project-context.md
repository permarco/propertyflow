# PropertyFlow – Projekt-Kontext

**Version:** 0.3

**Stand:** 25.11.2026

**Status:** Integriertes Backend; technische Regression und fachliche Gesamtabnahme getrennt

**Struktur:** kompakt und an arc42 orientiert

## Zweck

Dieses Dokument ist der verbindliche KI-Rahmen für die Entwicklung von
PropertyFlow. Es fasst die wichtigsten Architektur-, Technologie-,
Qualitäts- und Sicherheitsleitplanken zusammen und verweist für Details auf
die versionierte Projektdokumentation.

Die Struktur orientiert sich an arc42, wird für den aktuellen Projektstand
aber bewusst kompakt gehalten. Nicht benötigte arc42-Kapitel werden nicht
künstlich als leere Abschnitte angelegt.

KI-Werkzeuge sollen dieses Dokument vor repo-weiten oder architektonisch
relevanten Änderungen als Einstiegskontext verwenden. Dieses Dokument ersetzt
die Detaildokumentation nicht.

## Aktueller Umsetzungsstand

Das reguläre Profil `propertyflow-backend` verwendet PostgreSQL, Flyway und
externes Camunda. Acht ausführbare BPMN-Modelle liegen unter
`src/main/resources/bpmn`; Workflowtests verwenden dieselben Dateien.
MCP-OAuth, delegierte Werkzeuge und die Bestätigung wichtiger Schreibaktionen
sind im Backend vorhanden. Der vollständige Nachweis im ChatGPT-Workspace,
die fachlichen Freigaben und die Betriebsabnahme bleiben offen.
Der MCP-HTTP-Test prüft den regulären OAuth-Ablauf in einem isolierten
PostgreSQL-Schema. Das frühere Profil `frontend-demo` ist abgelöst.

[Umsetzungsmatrix](use_cases/umsetzungsstand-2026-11-16.md) ·
[MCP-Vertrag](specifications/mcp-werkzeuge.md) ·
[Testanleitung](../src/test/README.md)

## 1. Ziele und Scope

PropertyFlow ist eine KI-gestützte Webanwendung zur Triage und Bearbeitung
von Mieteranliegen für Immobilienverwaltungen.

Die Kernfunktionen sind:

1. Erfassung und Strukturierung von Mieteranliegen
2. KI-gestützte Dringlichkeitsbewertung
3. RAG-gestützte Zuständigkeits- und Handlungsempfehlung
4. Prüfung und Bearbeitung durch die Immobilienbewirtschaftung

Die fachliche Verantwortung verbleibt bei der Immobilienbewirtschaftung.
Fälle können durch Mitarbeitende und in den vereinbarten eindeutigen Fällen
durch das System nach [FALL-07](specifications/fallverwaltung.md#fall-07-abschluss-und-zeit-danach)
abgeschlossen werden. Verpflichtende menschliche Prüfungen bleiben bestehen.
Für Systemabschlüsse gelten die [bestätigten Abschlussregeln](specifications/fallverwaltung.md#regeln-für-den-automatischen-fallabschluss):
nur «In Abklärung» oder «Wartet auf Mieterantwort», aktuelle Belege für die
vollständige Behebung oder eine ausdrücklich freigegebene und vollständig
anwendbare Fachregel, ohne offene Prüfgründe. Ein LLM-Vorschlag allein erteilt
weder eine Abschluss- noch eine Veröffentlichungsfreigabe.

Details:

- [docs/vision.md](vision.md)

## 2. Randbedingungen

### Technischer Stack

Der aktuelle Stack wird durch die versionierten Build- und
Infrastrukturdateien im Repository festgelegt.

Aktueller Stand:

- Java 23
- Spring Boot 4.1.1
- Spring AI 2.0.1
- Camunda 8.9.19
- PostgreSQL als relationale Zieldatenbank
- JPA / Hibernate für relationale Persistenz
- Flyway für versionierte Datenbankmigrationen
- Maven
- Docker / Docker Compose

Konkrete Dependency-Versionen werden nicht zusätzlich in diesem Dokument
gepflegt, wenn sie bereits durch `pom.xml` oder andere Build-Dateien
eindeutig festgelegt sind.

### Entwicklungsrandbedingungen

- Das Backend bleibt eine deploybare Anwendung.
- Architekturentscheidungen werden über ADRs dokumentiert.
- Datenbankschemaänderungen werden mit Flyway versioniert.
- Bereits angewendete Flyway-Migrationen werden nicht nachträglich verändert.
- Das [Initialschema](../src/main/resources/db/backend-migration/README.md) ist auf fünf Module verteilt.
  Alle Module verwenden eine gemeinsame Versionsfolge.
  Die [nächste freie Version](architecture/datenbankmigrationen.md#weitere-schemaänderungen)
  ergibt sich aus den SQL-Dateien im [Migrationsverzeichnis](../src/main/resources/db/backend-migration/updates/).
  Die frühere Migrationskette wurde beim freigegebenen Hard Reset entfernt.
- Kleine, fokussierte Änderungen und automatisierte Tests werden bevorzugt.

## 3. Kontext und Systemgrenzen

PropertyFlow steht zwischen Mieterinnen und Mietern,
Immobilienbewirtschaftung und mehreren externen Systemen.

Wesentliche externe Systeme sind:

- E-Mail-System für Fallbenachrichtigungen; eingehende Mieteranliegen aus der Projektvision benötigen noch einen eigenen Kanalvertrag
- Immobilienverwaltungs- beziehungsweise Mieterstammdatensystem
- externer LLM-Provider
- Camunda 8 für die technische Workflow-Orchestrierung

Die detaillierte System- und Containerabgrenzung ist in den C4-Diagrammen
dokumentiert:

- [architecture/c4-1-context.md](architecture/c4-1-context.md)
- [docs/architecture/c4-2-container.md](architecture/c4-2-container.md)

Daten- und Vertrauensgrenzen werden zusätzlich in der Evaluations- und
Sicherheitsbasis konkretisiert:

- [docs/evaluation/evaluationsgrundlage.md](evaluation/evaluationsgrundlage.md)

## 4. Lösungsstrategie

Das PropertyFlow-Backend wird als **modularer Monolith** umgesetzt.

Die wichtigsten Architekturentscheidungen der Lösungsstrategie sind:

- fachliche Strukturierung des Backends in klar abgegrenzte Module
- eine gemeinsame Backend-Deployment-Einheit
- Kapselung externer Systeme über explizite Integrationsschnittstellen
- Camunda 8 als separate Orchestrierungskomponente für langlebige Prozesse
- PropertyFlow als Besitzer der fachlichen Daten
- Camunda als Besitzer des technischen Workflow-States
- KI und RAG als unterstützende Komponenten, nicht als alleinige
  Entscheidungsinstanz
- SSR als primäre Rendering-Strategie mit gezielter clientseitiger
  Interaktivität für fachlich begründete Funktionen
- Thymeleaf als serverseitige Template-Engine sowie Vanilla JavaScript für
  klar abgegrenzte interaktive Komponenten

Details:

- [docs/architecture/adr/ADR-001-grundarchitektur.md](architecture/adr/ADR-001-grundarchitektur.md)
- [docs/architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md](architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md)
- [docs/architecture/adr/ADR-003-praesentationsschicht.md](architecture/adr/ADR-003-praesentationsschicht.md)
- [ADR-004: Tokenbasierter Mieterzugriff](architecture/adr/ADR-004-tokenbasierter-mieterzugriff.md)

## 5. Bausteinsicht und Modulgrenzen

Die fachlichen Backend-Module sind:

- `access` für Konten, Anmeldung, Berechtigungen und MCP-Delegation
- `intake`
- `triage`
- `recommendation`
- `caseprocessing`

Die Module werden nach fachlicher Verantwortung geschnitten. Innerhalb eines
Moduls können technische Verantwortlichkeiten wie Controller, Service,
Domain, Persistence, AI-, Retrieval- oder Workflow-Adapter getrennt werden.

Es gelten folgende Strukturregeln:

- Fachliche Module stehen über globalen technischen Schichten.
- Es werden keine globalen Root-Packages wie `controller`, `service`,
  `repository` oder `entity` eingeführt.
- Controller enthalten keine Geschäftslogik und greifen nicht direkt auf
  Repositories zu.
- Services orchestrieren Anwendungsfälle und fachliche Abläufe.
- Domain-Code soll möglichst unabhängig von Spring, JPA, Camunda und
  konkreten LLM-Providern bleiben.
- Direkte Zugriffe auf Persistence- oder andere interne
  Implementierungsdetails eines fremden Moduls sind nicht erlaubt.
- Modulübergreifende Kommunikation erfolgt über explizite Schnittstellen und
  Verträge.

Details:

- [architecture/module-structure.md](architecture/module-structure.md)

## 6. Querschnittliche Konzepte

### 6.1 KI und RAG

- LLM-Ausgaben werden als nicht vertrauenswürdige Eingaben behandelt und
  vor fachlicher Verwendung validiert.
- RAG liefert fachlichen Kontext aus freigegebenen Wissensquellen.
- Relevante KI-Entscheidungen und verwendete Wissensquellen müssen
  auditierbar bleiben.
- KI-Empfehlungen ersetzen keine vorgeschriebene menschliche Fachentscheidung.
  Systemabschlüsse folgen den ausdrücklich vereinbarten, serverseitig
  geprüften Regeln aus FALL-07.

### 6.2 Datenschutz und Sicherheit

- Es werden keine unnötigen Mieter-, Mietvertrags- oder Objektdaten an
  externe LLM-Provider übertragen.
- Personenbezogene Daten werden soweit fachlich möglich minimiert oder
  maskiert.
- Kosten bzw. verbindliche externe Beauftragung, sehr dringliche oder
  schwerwiegende Fälle sowie starke oder eskalierte Mieterbeschwerden erfordern
  eine explizite Mitarbeiterentscheidung nach
  [FALL-10](specifications/fallverwaltung.md#fall-10-automatisierung-und-menschliche-freigabe).
  Offener Prüfbedarf darf nicht durch einen Systemabschluss umgangen werden.
- Sicherheits- und Vertrauensgrenzen werden in
  [docs/evaluation/evaluationsgrundlage.md](evaluation/evaluationsgrundlage.md) dokumentiert.

### 6.3 Persistenz

- PropertyFlow besitzt die fachlichen Daten.
- Flyway ist für versionierte Datenbankmigrationen verantwortlich.
- Bereits angewendete Migrationen werden nicht nachträglich verändert.
- Ein Mieteranliegen wird persistent gespeichert, bevor eine KI-Analyse
  durchgeführt wird.

Nach dem Speichern laufen die Rückmeldung im Browser, der Start des
Fallprozesses und der Versand der Bestätigung unabhängig voneinander.

```mermaid
flowchart TB
    COMMIT[("«Eingegangen»<br/>Fall, Startauftrag und<br/>Versandauftrag gespeichert")]
    COMMIT --> UI["Im Browser bestätigen<br/>und Case-ID anzeigen"]
    COMMIT --> START["Fallprozess starten"]
    START --> AKTIV["Instanz zugeordnet<br/>Fall ist aktiv"]
    COMMIT --> MAIL["Versandprozess starten"]
    MAIL --> VERSAND["Mail-Worker übergibt<br/>Bestätigung per SMTP"]

    classDef primary fill:#164e73,stroke:#60a5fa,color:#ffffff
    classDef secondary fill:#334155,stroke:#94a3b8,color:#ffffff
    class COMMIT primary
    class UI,START,AKTIV,MAIL,VERSAND secondary
```

Die [Fallannahme](specifications/fallverwaltung.md#fall-02-erfolgreiche-annahme)
bleibt bei einem Camunda-Ausfall möglich. Der
[Versandauftrag](specifications/benachrichtigungen-und-zustellung.md#ben-03-speicherung-und-zuverlässige-übergabe)
bleibt auch nach einem Fallabschluss erhalten.

### 6.4 Workflow-Orchestrierung

- Der [BPMN-Fachentwurf](architecture/bpmn/README.md) ist seit Stand 0.9 in
  Hauptprozess, Mieterantwortprüfung, Mitarbeiterbearbeitung und Wiedervorlage
  aufgeteilt. Die drei ausgelagerten Dateien werden über Call Activities
  aufgerufen. Der Hauptprozess behält führende Fallzuordnung und Mieternachrichteneingang.
  [Teilprozess-Verträge](architecture/bpmn/teilprozess-vertraege.md) regeln den
  Entwurf für Eingaben/Rückgaben, Instanzzuordnung und laufende Aktualisierungen.
  Seit Stand 0.10 liegt auch die Nachrichtenverarbeitung in
  `mieternachricht-verarbeiten.bpmn`; der nicht unterbrechende Eingang bleibt
  im Hauptprozess und ruft sie je gespeicherter Nachricht ohne Outputs auf.
  Keine live gemeinsamen Variablen über Call-Grenzen annehmen. Die ausführbaren Modelle liegen seit 16.11.2026 verbindlich unter
  `src/main/resources/bpmn`; `docs/architecture/bpmn` enthält die Beschreibung.
  Der aktuelle Integrationsstand steht in der Umsetzungsmatrix; Ausführbarkeit
  ersetzt weder fachliche Modellevaluation noch Produktionsabnahme.
- PropertyFlow speichert neue Anliegen als «Eingegangen» und startet den
  Camunda-Fallprozess asynchron. Für anschliessende Statuswechsel ist
  ausschliesslich Camunda zuständig. Mitarbeitende lösen nur Aktionen aus,
  die der aktuelle Fallprozess freigibt. PropertyFlow prüft und speichert
  den durch Camunda veranlassten fachlichen Übergang.
- Vor Prozessstart und bei Camunda-Ausfall sind Fälle für berechtigte
  Mitarbeitende lesbar. Fallbearbeitungsaktionen sind über Web und MCP
  gesperrt. Details stehen in [FALL-06](specifications/fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow).
- Camunda-Prozessvariablen enthalten nur die für die Orchestrierung
  notwendigen Daten.
- Vollständige fachliche Objekte und unnötige personenbezogene Daten werden
  nicht in Camunda dupliziert.
- Job Worker sind Adapter zwischen Camunda und PropertyFlow und enthalten
  keine umfangreiche Fachlogik.
- Job Worker müssen Wiederholungen berücksichtigen und für relevante
  Seiteneffekte idempotent ausgelegt werden.

### 6.5 Präsentationsschicht

- Server-Side Rendering (SSR) ist die primäre Rendering-Strategie.
- Thymeleaf wird als serverseitige Template-Engine für die HTML-Erzeugung
  eingesetzt.
- Formulare, Listen, Detailansichten und normale Bearbeitungsabläufe werden
  serverseitig gerendert.
- Eine vollständige CSR-/SPA-Anwendung wird nicht eingesetzt.
- Vanilla JavaScript wird nur als klar abgegrenzte interaktive Komponente
  eingesetzt, wenn ein konkreter fachlicher oder qualitativer Nutzen besteht.
- Die interaktive KI-Formulierungshilfe für externe Nachrichten in der Mitarbeiter-Falldetailansicht muss ihren aktuellen Status anzeigen, schrittweise Ausgaben
  darstellen, einen wirksamen Abbruch ermöglichen und definierte Fehlerzustände
  unterstützen.
- Ein Abbruch der interaktiven KI-Nachrichtenformulierung muss mindestens die clientseitige Verbindung und
  Darstellung beenden. Das Backend soll den Abbruch erkennen und die laufende
  Verarbeitung kontrolliert beenden oder weitere Ausgabe verwerfen.
- Die Weiterleitung des Abbruchs an den externen LLM-Provider wird genutzt,
  sofern der eingesetzte Provider und Client dies unterstützen.
- Die Zustandsübergänge der interaktiven Formulierung müssen mindestens `waiting`,
  `streaming`, `completed`, `aborted` und `error` unterscheiden.
- Streaming und Abbruch sind Funktionen der Mitarbeiter-Falldetailansicht gemäss ADR-003
  und UC-004. Die Mieteransicht zeigt gespeicherte veröffentlichte Nachrichten
  und aktualisiert sie durch periodische Leseabrufe; sie bietet weder einen
  direkten Chat-Stream noch KI-/Prozessabbruch. Der Abbruch einer interaktiven
  Mitarbeiteranfrage ist nicht automatisch der Abbruch des Camunda-Fallprozesses.
- Die [Mitarbeiter-Fallübersicht](frontend/ansicht-02-mitarbeiter-falluebersicht.md)
  ist eine separate Seite mit Live-Suche nach kurzer Eingabepause, sofort
  wirkenden Filtern, Sortierung, maximal 50 Fällen je Seite und automatischer
  Aktualisierung alle 20 Sekunden. Sie liest den
  gespeicherten Stand aus PropertyFlow und bietet keinen Analyse-Stream.
- Die [Mitarbeiter-Falldetailansicht](frontend/ansicht-03-mitarbeiter-falldetail.md)
  ist als dritter Screen fachlich spezifiziert: Falltitel, Status und Dringlichkeit
  oben, darunter Verlauf links sowie Falldaten und Aktionen rechts. Nachrichten,
  interne Memos, KI-Formulierung, Status- und Dringlichkeitsänderung, Wiedervorlage,
  Abschluss und Wiedereröffnung folgen der dort bestätigten Bedienung.
  Die bestätigte visuelle Gestaltung steht ebenfalls in dieser Screen-Spezifikation:
  kompakter Kopf mit Werten rechts neben dem Titel, gleich breite Nachrichtenblasen
  mit Icons sowie fester Eingabebereich unter dem scrollbar bleibenden Verlauf.
  Technische Umsetzung und genaue Gestaltungsparameter folgen separat.
- Die [Mieter-Fallansicht](frontend/ansicht-01-mieter-fallansicht.md) zeigt
  zusätzlich die wirksame Dringlichkeit und ihre freigegebene Änderungshistorie.
  Die sichtbare Ansicht aktualisiert aktive und abgeschlossene Fälle alle
  20 Sekunden; nach bestätigter Wiedereröffnung erscheint die Nachrichteneingabe
  automatisch wieder. Ein Leseabruf eröffnet selbst keinen Fall.
- Benutzer- und KI-generierte Inhalte werden standardmässig sicher als Text
  ausgegeben und nicht ungeprüft als HTML interpretiert.
- Interaktive Funktionen müssen per Tastatur bedienbar sein.

Details:

- [docs/architecture/adr/ADR-003-praesentationsschicht.md](architecture/adr/ADR-003-praesentationsschicht.md)

### 6.6 Testbarkeit und Fehlerverhalten

- Zentrale fachliche Abläufe müssen ohne reale externe Systeme automatisiert
  testbar sein.
- Externe Abhängigkeiten sollen durch Testimplementierungen oder Mocks
  ersetzbar sein.
- Bei einem Ausfall von KI oder RAG bleibt die Fallannahme verfügbar.
  Der laufende Camunda-Prozess kann zur Mitarbeiterprüfung weiterleiten.

### 6.7 Fallkommunikation

Die [zentrale Spezifikation der Fallkommunikation](specifications/fallkommunikation.md)
ist bei Änderungen an Nachrichten, Backoffice, Mieteransicht, Camunda-Workern,
E-Mail und Kommunikations-LLM-/RAG-Integration verbindlich zu berücksichtigen.
Sie führt die Regeln zur Sichtbarkeit interner/externer Nachrichten, zur
zulässigen LLM-Datengrundlage, zur asynchronen Mieterkommunikation und zur
Nachrichtensperre nach Abschluss. Die Details und Prüfkriterien werden dort
gepflegt; Screen-Spezifikationen verweisen darauf.

Für die KI-Formulierung übernimmt das System keine internen Memos oder daraus
erzeugten Zusammenfassungen und Fakten. Bewusst eingegebene kurze Sachanweisungen
des Mitarbeiters sind nach KOM-02 zulässig, auch wenn dieselbe Information in
einem Memo steht. Der Mitarbeiter prüft den Vorschlag vor dem Senden.

Für automatische Rückfragen gilt [KOM-05](specifications/fallkommunikation.md#kom-05-automatische-rueckfragen):
Das LLM wählt Frage-IDs aus einem freigegebenen Sachfragenkatalog; der Dienst
prüft Prozessfreigabe, aktuellen Fallstand und offene Prüfgründe und übernimmt
den Katalogtext mit Antwortbedarf. Freie LLM-Zusätze werden nicht automatisch
veröffentlicht. Mitarbeiterbearbeitung und Wiedervorlage bleiben geschützt;
doppelte oder veraltete Ergebnisse allein erzeugen keinen neuen Prüfbedarf.
Die Katalogrückfragen und Fragerunden sind technisch integriert; die fachliche Gesamtabnahme bleibt separat.

Für automatische Antworten vor Fallabschluss gilt
[KOM-06](specifications/fallkommunikation.md#kom-06-automatische-antworten-vor-fallabschluss):
Nach fachlicher Freigabe erzeugt das LLM eine individuelle Nachricht. Der Worker
prüft sie, speichert sie extern und beauftragt zuverlässig den E-Mail-Versand.
Danach aktuellen Fallstand erneut prüfen und abschliessen. Keine festen Vorlagen,
kein separater Vorlagenprüfschritt, keine zusätzliche Abschlussmail. Technische
Fehler folgen Job-Retries/Incidents; unzulässiger Inhalt führt zur Mitarbeiterprüfung.
Bereits gespeicherte Nachrichten werden bei Wiederholung nicht nochmals gesendet.
Mitarbeiterabschluss ist ohne Nachricht möglich und erzeugt keine automatische
Mail. Die bestehende Formulierungshilfe im UI bleibt unverändert.

Mieternachrichten sind in jedem aktiven Bearbeitungsstatus zulässig, auch ohne
offene Rückfrage. Der Fallprozess muss während der aktiven Bearbeitung
durchgängigen Nachrichtenempfang bereitstellen. Bei **«Mitarbeiterprüfung erforderlich»**
ergänzt eine neue Nachricht mit ihrer zulässigen Auswertung dieselbe Aufgabe.
Das System darf diesen Status nicht selbstständig verlassen, auch nicht nach
einer Behebungsbestätigung und unabhängig vom Ursprung des Prüfbedarfs.
Nur eine bewusste Mitarbeiterentscheidung veranlasst die Fortsetzung.
[FALL-06](specifications/fallverwaltung.md#vorrang-einer-laufenden-mitarbeiterprüfung) ·
[KOM-03](specifications/fallkommunikation.md#kom-03-asynchrone-fallkommunikation)

### 6.8 Fallanlage und Lebenszyklus

Die [zentrale Spezifikation der Fallverwaltung](specifications/fallverwaltung.md)
führt Fallidentität, erfolgreiche Annahme, Wiederholung, Ursprungsdaten,
Objektzuordnung und fachlichen Lebenszyklus. Sie grenzt den fachlichen Status
von technischem Workflow-State und Benachrichtigungszustand ab.
Die acht Bearbeitungsstatus, die Zuordnung klärungsbedürftiger Fälle zu
«Mitarbeiterprüfung erforderlich» und das Zeitmodell des letzten Mieterkontakts
sind dort vereinbart. Mitarbeitende dürfen den Abschluss bestätigen; das
System darf bei eindeutig bestätigter Behebung ohne weiteren Hilfebedarf oder
eindeutig fehlendem Verwaltungsbedarf nach hinterlegter Fachregel abschliessen,
sofern keine Mitarbeiterprüfung läuft und keine menschliche Entscheidung aussteht.
Die Prozessübergänge und Abschlussprüfungen sind technisch integriert. Der
automatische Abschluss bleibt bis zur bestandenen Evaluation und fachlichen Freigabe gesperrt. Use-Cases und Screens verweisen auf diese Quelle.

Die optionale Wiedervorlage nach FALL-11 wird in UI3 in Tagen oder als Datum
gesetzt und am Fall gespeichert. UI2 zeigt das Datum als zusätzliche, in
beiden Richtungen sortierbare Spalte. In UI3 kann der Mitarbeiter den Termin
ändern oder löschen, wenn der Fallprozess die Aktion freigibt. Setzen und
Ändern führen zu «Wartet auf Wiedervorlage», manuelles Löschen zu «In Bearbeitung».
Camunda führt die Wartezeit als Timer im bestehenden Fallprozess. Eine während
der Wartezeit gespeicherte Mieternachricht hebt den Termin auf und führt sofort
zu «Mitarbeiterprüfung erforderlich». Camunda wartet dabei weder auf den
Termin noch auf die automatische Auswertung. Auch ein wirksamer Timerablauf
führt zur Mitarbeiterprüfung. Ein Abschluss beendet die offene Wiedervorlage.
[FALL-11](specifications/fallverwaltung.md#fall-11-wiedervorlage)

### 6.9 Fallzugriff und Sicherheit

[ADR-004](architecture/adr/ADR-004-tokenbasierter-mieterzugriff.md) begründet
den tokenbasierten Zugang ohne Benutzerkonto sowie die Speicherung als Hash
und verschlüsselte Versandkopie.

Die [zentrale Spezifikation für Fallzugriff und Sicherheit](specifications/fallzugriff-und-sicherheit.md)
führt das vereinbarte Zugangsmodell: Der persönliche E-Mail-Link enthält
nur den geheimen Token; PropertyFlow ermittelt den Fall serverseitig und
zeigt ihn direkt unter derselben Token-URL an. Der Token wird bei jeder
Lese- und Schreibanfrage geprüft; eine berechtigende Fallsitzung entfällt.
Die lesbare Case-ID bleibt im Inhalt eine unveränderliche Referenz und
gewährt allein keinen Zugriff. Rechte, direkter Linkersatz und Token-Schutz
werden dort gepflegt. Der persönliche Fall-Link hat keine zeitliche Ablauffrist;
dies ist am 10.10.2026 bestätigt. Weitere technische Schutzparameter bleiben als
Review-Vorschläge gekennzeichnet. Screens, Use-Cases und Services verweisen auf diese Quelle.

[ZUG-04](specifications/fallzugriff-und-sicherheit.md#zug-04-rechte-und-vertrauensgrenzen)
beschreibt die Zugriffsmatrix gemäss [ADR-005](architecture/adr/ADR-005-zugriffsmodell.md).
Ein freiwilliges Mieterkonto zeigt alle Fälle mit derselben aktuellen Kontaktadresse
wie die verifizierte Konto-Adresse. Für UI2 und UI3 melden sich Mitarbeitende mit
einem E-Mail-Einmalcode an. Die Verwaltung legt die Konten an und vergibt die
Mitarbeiterrolle. Die Rolle gewährt einheitliche fachliche Fallrechte. Das Anlegen
von Mitarbeiterkonten erfordert das zusätzliche Kontoverwaltungsrecht.

Die Mitarbeiter-Volltextsuche umfasst gespeicherte veröffentlichte externe
Nachrichten und interne Memos. Web und MCP nutzen denselben Anmeldedienst.
PropertyFlow prüft bei MCP-Aufrufen zusätzlich den delegierten Zugriff des Clients
auf die Aktion und den konkreten Fall.

### 6.10 Benachrichtigungen und Zustellung

Die [zentrale Benachrichtigungs-Spezifikation](specifications/benachrichtigungen-und-zustellung.md)
regelt E-Mails bei Fallannahme, eigenen Mieternachrichten, veröffentlichten
externen Antworten, sichtbaren Statuswechseln und wirksamen Dringlichkeitsänderungen.
Der Wechsel zu «Abgeschlossen» selbst löst gemäss
[BEN-05](specifications/benachrichtigungen-und-zustellung.md#ben-05-fallabschluss-und-sicherheit)
keine E-Mail aus. Interne Memos, Entwürfe und technische Schritte bleiben
ebenfalls ohne Benachrichtigung an den Mieter.

Die E-Mail enthält einen kurzen Hinweis und den gleichbleibenden gültigen
persönlichen Link. Vollständige Nachrichten bleiben in der Fallansicht. Versandpflicht,
Wiederholungen und Fehlerzustände werden vom fachlichen Fallstatus getrennt.

### 6.11 Dringlichkeitsbewertung

Die [zentrale Dringlichkeits-Spezifikation](specifications/dringlichkeitsbewertung.md)
führt Stufen und Farben, Erstbewertung nach Einreichung und Neubewertung nach
jeder gespeicherten Mieter-Nachricht im bestehenden Camunda-Prozess. Manuelle
Einstufungen durch Mitarbeitende dürfen vom System nicht überschrieben werden.
Die wirksame Stufe und ihre Änderungen werden mit Quelle historisiert und dem
Mieter angezeigt. Die technische Synchronisierung wird dort konkretisiert;
die fachliche Verantwortung bleibt bei der Immobilienbewirtschaftung.
Eine Dringlichkeitsstufe allein berechtigt nicht zum Systemabschluss;
dafür gelten die gesonderten Kriterien aus FALL-07.

## 7. Qualitätsanforderungen

### Änderbarkeit

Externe Integrationen und fachliche Module sollen so gekapselt sein, dass
Änderungen möglichst lokal bleiben. Insbesondere darf ein Wechsel des
LLM-Providers keine Änderungen an der fachlichen Kernlogik anderer Module
erzwingen.

### Testbarkeit

Zentrale fachliche Abläufe müssen ohne reale Aufrufe externer Systeme wie
LLM-Provider, E-Mail-System oder Mieterstammdatensystem automatisiert testbar
sein.

### Zuverlässigkeit und Robustheit

Ein Mieteranliegen wird persistent gespeichert, bevor eine KI-Analyse
durchgeführt wird. Die Annahme bleibt bei Ausfall von Camunda, KI, Retrieval
oder E-Mail verfügbar. Die Fallbearbeitung durch Mitarbeitende setzt
verfügbare Prozesssteuerung voraus.

### Nachvollziehbarkeit und Auditierbarkeit

Relevante KI-Empfehlungen müssen auf Modell beziehungsweise Modellversion,
Prompt-Version, verwendete Wissensquellen, Zeitpunkt und anschliessende
menschliche Entscheidung zurückgeführt werden können.

### Datenschutz und Sicherheit

Personen- und Mieterdaten dürfen nicht unkontrolliert an externe KI-Dienste
übertragen werden. Es werden nur die für den jeweiligen KI-Aufruf notwendigen
Daten übertragen; personenbezogene Daten werden soweit fachlich möglich
minimiert oder maskiert.

### Betriebliche Einfachheit

Das PropertyFlow-Backend bleibt eine deploybare Anwendung. Die fachlichen
Module benötigen untereinander keine Netzwerkkommunikation und keine
separaten Deployments.

### Verfügbarkeit

Die Erfassung von Mieteranliegen ist grundsätzlich 24/7 vorgesehen. Der
Ausfall von KI oder RAG darf die Erfassung eines Anliegens nicht verhindern.

### Benutzerfreundlichkeit

Dringlichkeit, KI-Empfehlung, Zuständigkeit und Bearbeitungsstatus müssen für
die Immobilienbewirtschaftung schnell und verständlich erkennbar sein.
Technische KI-Details stehen dabei nicht im Vordergrund.

Die vollständigen Prüfkriterien und Begründungen sind in
[docs/architecture/adr/ADR-001-grundarchitektur.md](architecture/adr/ADR-001-grundarchitektur.md) dokumentiert.

## 8. Architekturentscheidungen

Akzeptierte Architekturentscheidungen sind:

- `ADR-001-grundarchitektur.md`: modularer Monolith als Grundarchitektur
- `ADR-002-camunda8-workflow-orchestrierung.md`: Camunda 8 für langlebige
  Workflow-Orchestrierung
- `ADR-003-praesentationsschicht.md`: SSR mit gezielter clientseitiger
  Interaktivität
- [ADR-004-tokenbasierter-mieterzugriff.md](architecture/adr/ADR-004-tokenbasierter-mieterzugriff.md):
  wiederverwendbarer Mieterlink ohne Benutzerkonto, getrennte Fallidentität
  und Zugangsberechtigung sowie geschützte Token-Aufbewahrung

Bei einem Konflikt zwischen einem KI-Vorschlag und einem akzeptierten ADR
gilt der ADR.

Details:

- `docs/architecture/adr/`

## 9. Regeln für KI-gestützte Entwicklung

Bei generierten oder vorgeschlagenen Änderungen gilt:

1. Zuerst dieses Dokument und die referenzierten Detaildokumente lesen.
2. Bestehende ADRs und Modulgrenzen einhalten.
3. Keine neuen fachlichen Anforderungen erfinden.
4. Architekturentscheidungen nicht stillschweigend ändern.
5. Externe Integrationen nicht direkt in die Domain-Logik einbauen.
6. Generierten Code und generierte Tests fachlich und technisch prüfen.
7. Relevante Übernahmen, Korrekturen und Vetos bei KI-Vorschlägen
   nachvollziehbar dokumentieren.

Repository-weite KI-Anweisungen:

- [.github/copilot-instructions.md](../.github/copilot-instructions.md)

## 10. Evaluation und Pflege

Die initiale Evaluations- und Sicherheitsbasis für Block 1 ist unter
[docs/evaluation/evaluationsgrundlage.md](evaluation/evaluationsgrundlage.md) versioniert.

Sie definiert repräsentative Fälle, erwartete Eigenschaften, Guardrails und
Human-in-the-Loop-Grenzen für spätere KI- und Implementierungsprüfungen.

Dieses Dokument wird über die Projektblöcke weiterentwickelt.

Für Block 1 ist dies Version **0.1**. Spätere Versionen ergänzen den
KI-Rahmen um weitere verbindliche Regeln, beispielsweise für
Präsentationsschicht, Service-Verträge, MCP/Agenten, Persistenz, Evaluation,
Deployment und Observability.

Detailinformationen sollen nicht unnötig dupliziert werden. Wo eine
versionierte Detailquelle existiert, verweist dieses Dokument auf diese
Quelle.

## Nachweise der lokalen Frontend-Demo

> **Historisch.** Die Frontend-Demo wurde am 25.11.2026 entfernt (#50). Den aktuellen
> Umsetzungsstand zeigt die [Umsetzungsmatrix](use_cases/umsetzungsstand-2026-11-16.md).

Der aktuelle Nachweisstand ist im [Block-2-Prüfprotokoll](ai-usage/block2-oberflaechen-pruefung.md) dokumentiert: [Unit-Tests, Veto und Mutation](ai-usage/block2-oberflaechen-pruefung.md#ergänzung-vom-12102026-generierte-unit-tests-und-mutation) sowie [Browser, Streaming-Sicherheit, A11y und Performance](ai-usage/block2-oberflaechen-pruefung.md#ergänzung-browser-qualitätsnachweis-und-präsentationsentscheidung). Die dort genannten Messungen gelten für die lokale Demo; produktive Integrationen und vollständige Sicherheits-/Barrierefreiheitsprüfungen bleiben davon abgegrenzt.


### Mieterkonto in der lokalen Umsetzung (13.11.2026)

Die Frontend-Demo implementierte [UC-005](use_cases/UC-005-userkonto-eroeffnen.md)
mit Selbstregistrierung und E-Mail-Einmalcode. Erst nach erfolgreicher Verifikation
entsteht ein Mieterkonto. «Meine Fälle» ermittelt die Fallmenge aus der serverseitigen
Konto-Adresse und der aktuellen Fall-Kontaktadresse; Detail- und Nachrichtenzugriffe
prüfen dieselbe Zuordnung. Mieter sehen keine internen Memos und können keine
Mitarbeiteraktionen ausführen. Neue Anliegen übernehmen die Kontaktadresse aus der
Sitzung. Gast-Einreichung und persönlicher Fall-Link bleiben nutzbar.
Konten und Fälle bleiben im Arbeitsspeicher; dauerhafte Speicherung und MCP-Delegation
sind nicht Bestandteil dieses Implementierungsstands. Anleitung und Prüfungen:
[Entwicklung](../dev/README.md), [Tests](../src/test/README.md).
