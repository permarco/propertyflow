# ADR-006 - Serverseitige Bestätigung wichtiger MCP-Schreibaktionen

## Status

**Entschieden am 17.11.2026.**

[Umsetzung und Nachweise zur Schreibbestätigung](../../use_cases/umsetzungsstand-2026-11-16.md#uc-023-mcp-zugriff)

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

Die angemeldete Person bestätigt auf der PropertyFlow-Seite genau die
gespeicherte Aktion mit den angezeigten Daten. Ändert sich die Aktion
oder ihr Inhalt, beginnt ein neuer Bestätigungsvorgang.

```mermaid
sequenceDiagram
    actor U as Angemeldete Person
    participant C as MCP-Client
    participant P as PropertyFlow
    participant F as Fachdienst

    C->>P: Schreibaktion vorbereiten
    P->>P: Rechte und Daten prüfen,<br/>Vorgang befristet speichern
    P-->>C: Bestätigungs-URL
    C-->>U: Seite anbieten
    U->>P: Seite öffnen
    P-->>U: Aktion, Daten und Folgen anzeigen
    U->>P: Aktion ausdrücklich bestätigen
    P->>P: Identität, CSRF, Delegation,<br/>Rechte und Fallstand prüfen
    alt Bestätigung gültig und Aktion zulässig
        P->>F: Befehl mit<br/>Wiederholungsschutz
        F-->>P: Ergebnis
        P-->>U: Ergebnis anzeigen
    else Prüfung fehlgeschlagen
        P-->>U: Aktion ablehnen
    end
    C->>P: Ergebnis abfragen
    P-->>C: Belegten Ausgang melden
```

Das Öffnen der Seite hat noch keine fachliche Wirkung. Erst die ausdrückliche
Bestätigung erlaubt die Ausführung. Eine Wiederholung darf die Aktion kein
zweites Mal auslösen. Die Bestätigung ersetzt keine vorgeschriebene
Mitarbeiterentscheidung bei kritischen Aktionen.

## Alternativen und Konsequenzen

Ein Formular im Chat wäre mit Form-Mode-Elicitation möglich. PropertyFlow
würde für den Nachweis der Benutzerinteraktion auf den MCP-Client vertrauen.
Die Bestätigung auf der eigenen Seite bindet den Klick an die angemeldete
Person und lässt den Dienst die Freigabe selbst erzwingen. Der Preis dafür ist
ein zusätzlicher Seitenaufruf und ein befristeter Bestätigungsvorgang.
