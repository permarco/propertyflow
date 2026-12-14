# ADR-003: Präsentationsschicht – SSR mit gezielter clientseitiger Interaktivität

## Status

Accepted

## Fachliche Präzisierung vom 10.10.2026

Die ursprünglich als interaktive KI-Analyse bezeichnete Mitarbeiterfunktion dient gemäss UC-004 der Formulierung einer externen Nachricht aus einer kurzen Mitarbeitereingabe. Die nachfolgenden Bezeichnungen wurden entsprechend abgeglichen. Fallanalyse und Dringlichkeitsbewertung laufen automatisch im Camunda-Fallprozess. Streaming und wirksamer Abbruch betreffen den Formulierungsversuch. Die akzeptierte Architekturentscheidung für SSR und gezielte clientseitige Interaktivität bleibt unverändert; dies ist ein fachlicher Abgleich der Bezeichnung und des Anwendungsfalls.

## Kontext

PropertyFlow stellt zwei wesentliche Benutzeroberflächen bereit:

1. Mieterinnen und Mieter erfassen ein Anliegen über ein Formular.
2. Immobilienbewirtschafter bearbeiten eingegangene Anliegen in einem Cockpit mit
   Listen-, Detail- und Bearbeitungsansichten.

Die Benutzerinteraktion ist überwiegend formular- und workfloworientiert. Eine
vollständige Single-Page-Application mit umfangreichem clientseitigem State
ist für die Kernfunktionen nicht erforderlich.

Einzelne Funktionen benötigen jedoch dynamisches Verhalten im Browser.
Insbesondere soll die interaktive KI-Formulierungshilfe ihren Zustand
(`waiting`, `streaming`, `completed`, `aborted`, `error`) anzeigen können und
eine laufende Ausgabe muss durch den Benutzer abgebrochen werden können.

Für die Präsentationsschicht sind insbesondere folgende Qualitätsziele relevant:

- geringe technische Komplexität im Frontend,
- nachvollziehbare und wartbare Implementierung,
- kurze Ladezeiten und begrenzte JavaScript-Menge,
- barrierefreie Bedienbarkeit,
- sichere Darstellung von Benutzer- und KI-generierten Inhalten,
- Unterstützung gezielter interaktiver Funktionen wie KI-Streaming.

## Entscheidung

PropertyFlow verwendet Server-Side Rendering (SSR) als primäre
Rendering-Strategie.

Formulare, Listen, Detailansichten und normale Bearbeitungsabläufe werden
serverseitig gerendert. Clientseitiges JavaScript wird gezielt dort ergänzt,
wo ein fachlicher oder qualitativer Nutzen besteht.

Insbesondere wird die Darstellung interaktiver KI-Funktionen clientseitig erweitert, um:

- den aktuellen Verarbeitungsstatus anzuzeigen,
- die KI-Antwort schrittweise darzustellen,
- eine laufende Anfrage wirksam abbrechen zu können,
- Fehlerzustände darzustellen,
- die Ausgabe sicher als Text zu behandeln.

Damit wird bewusst ein hybrider Ansatz aus SSR und gezielter
clientseitiger Interaktivität gewählt, ohne die gesamte Anwendung als
CSR-/SPA-Anwendung umzusetzen.

### Zusammenspiel von Server und Browser

Die Seite wird serverseitig gerendert. Vanilla JavaScript ergänzt die
Aktualisierung gespeicherter Falldaten und die interaktive KI-Formulierung.

```mermaid
sequenceDiagram
    participant B as Browser
    participant M as Spring MVC<br/>und Thymeleaf
    participant S as Fachdienste

    B->>M: Seite aufrufen<br/>oder Formular senden
    M->>S: Anwendungsfall aufrufen
    S-->>M: Ergebnis
    M-->>B: Serverseitig erzeugtes HTML
    opt Gezielte Interaktion mit Vanilla JavaScript
        B->>M: Falldaten abrufen<br/>oder KI-Formulierung starten
        M->>S: Fachfunktion aufrufen
        S-->>M: Falldaten oder KI-Textteile
        M-->>B: Daten oder Stream
        B->>B: Betroffenen Seitenbereich<br/>aktualisieren
    end
```

## Entscheidungsgründe

### Framework-Wahl und Architekturgesetz (Ergänzung vom 12.10.2026)

Die bestehende Entscheidung wird konkretisiert, nicht ersetzt: Spring MVC
und Thymeleaf rendern HTML auf dem Server; Vanilla JavaScript übernimmt
Polling, Streaming-Status und Abbruch. Thymeleaf passt zum vorhandenen
Spring-Boot-Monolithen und dessen Model-/Formularverarbeitung. Gemeinsame
Template-Fragmente vermeiden doppelte Ansichtslogik. Für die begrenzten
interaktiven Bereiche rechtfertigt der aktuelle Umfang kein zusätzliches
React-/Vue-Routing, keinen eigenen Frontend-Build und keinen flächendeckenden
Client-State. Die Spring-MVC-Anbindung wird in der
[offiziellen Spring-Dokumentation](https://docs.spring.io/spring-framework/reference/web/webmvc-view/mvc-thymeleaf.html)
beschrieben.

Der Bezug zu Richards/Fords erstem Architekturgesetz ist ausdrücklich:
«Everything in software architecture is a trade-off.»
([Fundamentals of Software Architecture, Kapitel 27](https://www.oreilly.com/library/view/fundamentals-of-software/9781098175504/ch27.html)).
Hier wird einfache serverseitige Formularverarbeitung gegen zusätzlichen
Aufwand an der Grenze zu Browserinteraktionen abgewogen. SSR spart einen
zweiten vollständigen Ansichts-/Routing-Stack; dafür müssen Polling,
Formularzustand und Streaming gezielt synchronisiert und getestet werden.
Reines SSR würde den gewünschten wirksamen Streaming-Abbruch erschweren;
vollständiges CSR würde mehr Client-Zustand und Schnittstellen erfordern.
Der gewählte Mix akzeptiert den begrenzten Synchronisierungsaufwand.

Die Bewertung folgt Änderbarkeit und Testbarkeit (ADR-001/NFR-01/02),
betrieblicher Einfachheit (NFR-06) und Benutzerfreundlichkeit (NFR-08).
Barrierefreiheit, sichere Textausgabe und Ladeverhalten werden an der
implementierten Demo separat gemessen; SSR allein garantiert keines dieser
Merkmale. Das [Block-2-Prüfprotokoll](../../ai-usage/block2-oberflaechen-pruefung.md)
führt Methoden, Ergebnisse und Grenzen der Nachweise.

ADR-003 ergänzt ADR-001 (Deployment-/Modulstruktur) und ADR-002
(Prozessorchestrierung) um die Präsentationsschicht. ADR-004 behandelt
separat den Mieterzugriff. Alle bleiben Teil derselben ADR-Sammlung;
die Auswahl der drei wichtigsten Entscheidungen für den Schlussbericht
wird damit nicht vorweggenommen.

### Geringe bis mittlere Interaktivität

Die Kernabläufe von PropertyFlow bestehen hauptsächlich aus dem Erfassen,
Anzeigen und Bearbeiten von Mieteranliegen. Dafür ist eine vollständig
clientseitig gerenderte Anwendung nicht erforderlich.

### Reduzierte Frontend-Komplexität

SSR reduziert den Bedarf an clientseitigem State Management, Routing und
umfangreicher JavaScript-Infrastruktur.

### Performance

Die wesentlichen Inhalte können bereits als HTML ausgeliefert werden.
Zusätzliches JavaScript wird nur für Funktionen geladen bzw. eingesetzt,
die tatsächlich Client-Interaktivität benötigen.

### Wartbarkeit

Die Präsentationslogik bleibt möglichst einfach. Interaktive Funktionen
werden auf klar abgegrenzte Bereiche beschränkt.

### KI-Streaming

Die KI-Formulierungshilfe benötigt dynamisches Verhalten. Diese Anforderung rechtfertigt
gezielte clientseitige Logik, jedoch nicht die Umstellung der gesamten
Anwendung auf CSR.

## Betrachtete Alternativen

### Alternative 1: Vollständiges CSR / Single-Page-Application

Eine SPA, beispielsweise mit Angular, würde eine hohe Flexibilität für
dynamische Benutzeroberflächen bieten.

**Vorteile**
- hohe Interaktivität,
- dynamische Aktualisierung ohne vollständige Seitenwechsel,
- gute Unterstützung komplexer Client-Zustände.

**Nachteile**
- zusätzliche Frontend-Komplexität,
- mehr JavaScript im Browser,
- zusätzliches State- und API-Management,
- für die derzeitigen PropertyFlow-Anforderungen nur begrenzt notwendig.

Diese Variante wurde verworfen, da ihre zusätzliche Komplexität für die
überwiegend formular- und workfloworientierte Anwendung derzeit keinen
ausreichenden Nutzen bietet.

### Alternative 2: Ausschliessliches SSR ohne Client-JavaScript

Alle Interaktionen könnten über klassische HTTP-Requests und vollständige
Seitenantworten abgewickelt werden.

**Vorteile**
- sehr geringe Client-Komplexität,
- minimale JavaScript-Abhängigkeit,
- einfache technische Struktur.

**Nachteile**
- keine geeignete Benutzererfahrung für Streaming,
- laufende KI-Anfragen könnten nicht komfortabel abgebrochen werden,
- Statusänderungen während der Verarbeitung wären nur eingeschränkt
  darstellbar.

Diese Variante wurde verworfen, weil die KI-Integration gezielte
clientseitige Interaktivität benötigt.

## Konsequenzen

### Positive Konsequenzen

- geringe Grundkomplexität der Präsentationsschicht,
- weniger clientseitiger State,
- JavaScript wird gezielt statt flächendeckend eingesetzt,
- Streaming und Abbruch der KI-Formulierung bleiben möglich,
- SSR und interaktive KI-Funktionen können kombiniert werden.

### Negative Konsequenzen

- die Anwendung verwendet zwei Rendering- bzw. Interaktionsmechanismen,
- für interaktive Bereiche muss zusätzlicher JavaScript-Code gepflegt und
  getestet werden,
- die Grenze zwischen serverseitiger und clientseitiger Verantwortung muss
  klar definiert bleiben.

## Leitplanken

- SSR ist der Standard; clientseitige Logik benötigt einen konkreten
  fachlichen oder qualitativen Grund.
- Benutzer- und KI-generierte Inhalte werden standardmässig als Text
  ausgegeben und nicht ungeprüft als HTML interpretiert.
- Interaktive Funktionen müssen per Tastatur bedienbar sein.
- Interaktive KI-Aufrufe mit Streaming müssen einen sichtbaren Status,
  einen wirksamen Abbruch und einen definierten Fehlerpfad besitzen.
- Generierter Frontend-Code wird durch automatisierte Tests und manuelle
  Qualitätsprüfung verifiziert.

### Zustände eines Formulierungsversuchs

Das Diagramm zeigt einen KI-Formulierungsversuch in der Mitarbeiteransicht. Ein
vollständiger Vorschlag muss weiterhin bewusst übernommen, geprüft und
gesendet werden. Abbruch und Fehler lassen die Mitarbeitereingabe erhalten;
der Abbruch beendet nicht den Camunda-Fallprozess.
[Bedienung in UI3](../../frontend/ansicht-03-mitarbeiter-falldetail.md#4-automatische-verarbeitung-und-ki-formulierungshilfe)

```mermaid
stateDiagram-v2
    state "Bereit" as ready
    state "Wartet (waiting)" as waiting
    state "Streaming (streaming)" as streaming
    state "Vollständig (completed)" as completed
    state "Abgebrochen (aborted)" as aborted
    state "Fehlgeschlagen (error)" as error

    [*] --> ready
    ready --> waiting: Mit KI formulieren
    waiting --> streaming: Erste Textteile
    streaming --> completed: Ausgabe vollständig
    waiting --> aborted: Abbruch
    streaming --> aborted: Abbruch
    waiting --> error: Fehler
    streaming --> error: Fehler
```

Während Warten und Streaming läuft höchstens ein Versuch je Fallansicht.
Nach vollständiger Ausgabe, Abbruch oder Fehler kann ein neuer Versuch
gestartet werden. Er setzt eine externe Nachricht und die zulässige Aktion voraus.

## Folgen für die weitere Umsetzung

Die Entscheidung wird neu bewertet, falls spätere Anforderungen deutlich mehr
clientseitige Interaktivität erfordern, beispielsweise komplexe
Echtzeit-Dashboards oder umfangreichen lokalen Anwendungszustand.
