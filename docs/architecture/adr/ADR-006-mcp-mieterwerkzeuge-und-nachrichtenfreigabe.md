# ADR-006 - Serverseitige Bestätigung wichtiger MCP-Schreibaktionen

## Status

**Entschieden am 17.11.2026. Umsetzung offen.**

## Kontext

Mieter und Mitarbeitende sollen über MCP im regulären PropertyFlow-Backend
arbeiten können. Der Agent handelt mit delegierten Rechten gemäss
[ADR-005](ADR-005-zugriffsmodell.md). Bei wichtigen Schreibaktionen muss
PropertyFlow die konkrete Zustimmung der handelnden Person prüfen können.

## Entscheidung

PropertyFlow nutzt MCP Elicitation im URL-Modus und holt die Bestätigung
auf einer eigenen Seite ein. Der Dienst bindet diese an die angemeldete
Person, die Delegation, die konkrete Aktion, das Ziel und die geprüften
Daten. Das delegierte Schreibrecht erlaubt die Vorbereitung. Der Dienst
prüft die Bestätigung und die aktuellen Voraussetzungen vor der Ausführung.

Für fachlich kritische Aktionen gilt die berechtigte Mitarbeiterentscheidung
nach [FALL-10](../../specifications/fallverwaltung.md#fall-10-automatisierung-und-menschliche-freigabe).

Die [Spezifikation der MCP-Werkzeuge](../../specifications/mcp-werkzeuge.md)
definiert Aktionen, Verträge, Ablauf und Prüffälle für Mieter und Bewirtschaftung.

### Ablauf der Bestätigung

Das Diagramm zeigt die beschlossene Bestätigung auf der PropertyFlow-Seite.
Die Bindung gilt für die gespeicherte Aktion und ihre Daten; eine Änderung
benötigt einen neuen Bestätigungsvorgang.

```mermaid
sequenceDiagram
    actor U as Angemeldete Person
    participant C as MCP-Client
    participant P as PropertyFlow
    participant F as Fachdienst

    C->>P: Schreibaktion mit Ziel<br/>und Daten vorbereiten
    P->>P: Konto, Delegation,<br/>Rechte und Eingaben prüfen
    P->>P: Befristeten Bestätigungsvorgang<br/>speichern
    P-->>C: Bestätigung anfordern<br/>(Elicitation mit URL)
    C-->>U: Bestätigungsseite anbieten
    U->>P: Seite öffnen
    P-->>U: Gebundene Aktion, Daten<br/>und Folgen anzeigen
    Note over U,P: Öffnen führt die Aktion nicht aus
    U->>P: Aktion ausdrücklich bestätigen
    P->>P: CSRF, Identität, Delegation, Rechte<br/>und aktuellen Fachzustand erneut prüfen
    alt Bestätigung und Voraussetzungen gültig
        P->>F: Gebundenen Fachbefehl<br/>mit Wiederholungsschutz ausführen
        F-->>P: Ergebnis des Fachbefehls
        P-->>U: Ergebnis anzeigen
    else Vorgang oder Voraussetzungen ungültig
        P-->>U: Aktion ohne neue fachliche Wirkung ablehnen
    end
    P->>P: Aktion und Ergebnis ohne<br/>vertrauliche Inhalte auditieren
    C->>P: Ergebnis des Vorgangs abrufen
    P-->>C: Belegten Ausgang zurückgeben
```

Ohne ausdrückliche Bestätigung erfolgt keine Ausführung. Ein erneuter Aufruf
desselben Vorgangs darf keine zusätzliche fachliche Wirkung erzeugen.
Die MCP-Bestätigung ersetzt keine vorgeschriebene Mitarbeiterentscheidung
für kritische Aktionen.

## Alternativen und Konsequenzen

Ein Formular im Chat wäre mit Form-Mode-Elicitation möglich. PropertyFlow
würde für den Nachweis der Benutzerinteraktion auf den MCP-Client vertrauen.
Die Bestätigung auf der eigenen Seite bindet den Klick an die angemeldete
Person und lässt den Dienst die Freigabe selbst erzwingen. Der Preis dafür ist
ein zusätzlicher Seitenaufruf und ein befristeter Bestätigungsvorgang.
