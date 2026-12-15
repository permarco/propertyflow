# Use Case: Mieteranliegen anzeigen

## Overview

**Use Case ID:** UC-002  
**Use Case Name:** Mieteranliegen anzeigen  
**Primary Actor:** Immobilienbewirtschaftung  
**Goal:** Fälle in der Mitarbeiter-Fallübersicht sichten, suchen, filtern und sortieren sowie einen Fall zur Detailprüfung öffnen.

**Status:** [Umsetzung und Nachweise](umsetzungsstand-2026-11-16.md#uc-002) · [UI-Regression im integrierten Backend](../architecture/frontend-demo-ablosung-2026-11-16.md)

**Darstellung und Bedienung:** [Screen 02 – Mitarbeiter-Fallübersicht](../frontend/ansicht-02-mitarbeiter-falluebersicht.md) führt die vereinbarten Listenfunktionen und den technischen Wireframe.

## Use-Case-Diagramm

```mermaid
flowchart LR
MITARBEITER["Mitarbeitende der Verwaltung"]:::participant

subgraph PF["PropertyFlow"]
    UC(["UC-002 · Mieteranliegen anzeigen"]):::goal
end

MITARBEITER --- UC
classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

## Preconditions

- Die Mitarbeiterin oder der Mitarbeiter ist gemäss [UC-006](UC-006-mitarbeiter-anmelden.md) persönlich angemeldet und hat die Mitarbeiterrolle gemäss [ZUG-04 · Rollen und Zusatzrechte](../specifications/fallzugriff-und-sicherheit.md#rollen-und-zusatzrechte).
- Die Mitarbeiterrolle berechtigt in UI2 gemäss [Zugriffsmatrix in ZUG-04](../specifications/fallzugriff-und-sicherheit.md#zug-04-rechte-und-vertrauensgrenzen) zur Sicht auf sämtliche Fälle und ihre internen Memos.
- Im System können null, ein oder mehrere Fälle vorhanden sein.

## Main Success Scenario

1. Die Mitarbeiterin oder der Mitarbeiter öffnet die Fallübersicht. PropertyFlow prüft die Berechtigung und zeigt standardmässig die aktiven Fälle.
2. Die Person sichtet Betreff, Dringlichkeit und Bearbeitungsstatus. Sie kann nach Fällen suchen, nach Dringlichkeit filtern, abgeschlossene Fälle einblenden und die Treffer sortieren.
3. PropertyFlow berücksichtigt die gesamte Auswahl und zeigt die passenden Fälle seitenweise. Bei der automatischen Aktualisierung bleibt die Auswahl erhalten.
4. Die Person öffnet einen Fall über die Case-ID. PropertyFlow prüft den Zugriff erneut und öffnet die [Detailansicht gemäss UC-003](UC-003-mieteranliegen-details-anzeigen.md).

Die [Spalten der Übersicht](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#3-inhalte-und-spalten) und die [Bedienung von Suche, Filtern und Sortierung](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#4-suche-filter-und-sortierung) sind in UI2 festgelegt.

## Alternative Flows

### A1: Keine Fälle oder keine passenden Treffer

Die Übersicht unterscheidet zwischen fehlenden aktiven Fällen, einem leeren
Fallbestand und einer Auswahl ohne Treffer. Die Person kann ihre Auswahl ändern.
Neue passende Fälle erscheinen bei der nächsten Aktualisierung.
[Leerzustände in UI2](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#86-leere-liste-und-keine-suchtreffer) · [ÜB-AK-05](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-05)

### A2: Liste kann nicht geladen oder aktualisiert werden

Ein Ladefehler bleibt als solcher erkennbar. Bei einer fehlgeschlagenen
Aktualisierung bleiben der letzte erfolgreiche Stand und die Eingaben sichtbar.
[Fehleranzeige und Wiederholung](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#87-lade--und-aktualisierungsfehler) · [ÜB-AK-11](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-11)

### A3: Abgeschlossene Fälle ein- oder ausblenden

Mit «Abgeschlossene Fälle» lässt sich die Auswahl um abgeschlossene Fälle
erweitern und wieder auf aktive Fälle beschränken. Suchtext, Dringlichkeitsfilter
und Sortierung bleiben erhalten.
[Schalter in UI2](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#84-abgeschlossene-fälle-zusätzlich-eingeblendet) · [ÜB-AK-03](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-03)

### A4: Geänderte Fälle oder entfallene Seite

Die Liste berücksichtigt geänderte Fälle gemäss der aktuellen Auswahl und
Sortierung. Entfällt die bisherige Seite, erklärt die Übersicht den Wechsel.
[Leseposition und Seitenwechsel](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#85-mehrere-seiten-und-änderungen-bei-aktualisierung) · [ÜB-AK-12](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-12)

### A5: Zugriff wird verweigert

Ohne Mitarbeiterberechtigung gibt PropertyFlow weder Falldaten noch Trefferzahlen aus.
Entfällt der Zugriff, leert die Ansicht den Ergebnisbereich und stoppt die Abrufe.
Bei fehlender oder abgelaufener Anmeldung bietet sie die [Anmeldung](UC-006-mitarbeiter-anmelden.md) an.
Bei gültiger Anmeldung ohne Mitarbeiterrolle erscheint ein Zugriffshinweis.
[Zugriffsregeln in UI2](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#6-rechte-und-datenabgrenzung) · [ÜB-AK-14](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-14)

## Postconditions

### Success Postconditions

- Die gewählte Treffermenge ist mit dem zuletzt erfolgreich gelesenen Stand sichtbar.
- Nach Auswahl eines Eintrags ist dessen separate Detailansicht geöffnet.
- Listenaufrufe verändern keine fachlichen Daten und lösen keine KI-/Camunda-Verarbeitung oder E-Mail aus.

### Failure Postconditions

- Fehler werden nicht als erfolgreiche leere oder unvollständige Liste dargestellt.
- Fehlender Zugriff gibt keine Falldaten oder Trefferzahlen frei.

## Business Rules

### UC-002-BR-001: Dringlichkeit und Bearbeitungsstatus

Stufen, Farben, wirksame Bewertung und Änderungsquelle folgen [DRING-01 bis DRING-07](../specifications/dringlichkeitsbewertung.md). Die Darstellung bleibt auch ohne Farbe verständlich. Eine manuelle Einstufung bleibt für Anzeige, Filter und Sortierung massgeblich und darf nicht durch eine Systembewertung überschrieben werden.

Die acht Bearbeitungsstatus und die intern gespeicherten Gründe für «Mitarbeiterprüfung erforderlich» folgen [FALL-05](../specifications/fallverwaltung.md#fall-05-fachlicher-lebenszyklus). «Aktiv» ist die Gruppe der ersten sieben Status, kein zusätzlicher anzuzeigender Bearbeitungsstatus. Die Liste zeigt den Bearbeitungsstatus, aber keine fallbezogenen Problemhinweise. Technische Analyse- oder Mailzustände werden nicht als Dringlichkeitsstufen behandelt.

### UC-002-BR-002: Volltextsuche und Filter

Jeder passende Fall erscheint genau einmal. Die Suche umfasst die freigegebenen
Fallfelder, veröffentlichte externe Nachrichten unabhängig von der Mailzustellung
und gespeicherte interne Memos. Externe Entwürfe, ungespeicherte Eingaben und KI-Teilantworten
bleiben ausgeschlossen. Die Suche erlaubt dem Sprachmodell keinen Zugriff auf interne Memos für die
Kommunikation mit Mietern. Dafür gilt [KOM-02](../specifications/fallkommunikation.md#kom-02-llm-kommunikation-ohne-interne-memos).

Alle Suchwörter müssen im selben Fall vorkommen. UI2 legt die
[Volltextsuche](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#volltextsuche-über-fälle-und-nachrichten) einschliesslich Teilwörtern und Sonderzeichen
([ÜB-AK-13](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-13)) sowie den Dringlichkeitsfilter ([ÜB-AK-16](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-16)) fest.

### UC-002-BR-003: Sortierung, Zeitmodell und Seiten

Suche, Filter und Sortierung wirken vor der Seiteneinteilung auf die gesamte
Treffermenge. UI2 definiert die Reihenfolge ([ÜB-AK-03](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-03)) und die Seitengrösse
([ÜB-AK-12](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-12)). Für «Letzte Aktion des Mieters» gilt
[FALL-08](../specifications/fallverwaltung.md#fall-08-nachvollziehbarkeit) ([ÜB-AK-15](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-15)).
Die Wiedervorlage folgt [FALL-11](../specifications/fallverwaltung.md#fall-11-wiedervorlage)
([ÜB-AK-17](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-17)). Mitarbeitende bearbeiten den Termin im Falldetail.

### UC-002-BR-004: Aktualisierung und Rechte

PropertyFlow prüft jeden Zugriff und liefert den gespeicherten fachlichen Stand.
Der Browser fragt Camunda nicht direkt ab. Eine verspätete Antwort darf die neue
Auswahl nicht überschreiben. Die [Sequenz in UI2](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#automatische-suche-und-filteranwendung)
zeigt diesen Fall beim Filterwechsel während einer Eingabepause.

UI2 beschreibt die Eingabepause und die Bedienung ohne JavaScript ([ÜB-AK-10](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-10)),
die [automatische und manuelle Aktualisierung](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#5-aktionen-und-aktualisierung)
([ÜB-AK-11](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-11)) sowie die Bedienung auf schmalen Bildschirmen ([ÜB-AK-09](../frontend/ansicht-02-mitarbeiter-falluebersicht.md#ueb-ak-09)).

## Gemeinsame fachliche Grundlage

- [Fallverwaltung](../specifications/fallverwaltung.md): Fallidentität, acht Status, Problemhinweise, letzter Mieterkontakt und Abgrenzung zum technischen Workflow.
- [Dringlichkeitsbewertung](../specifications/dringlichkeitsbewertung.md): Stufen und Farben, Erst-/Neubewertung, Vorrang manueller Einstufung und Historie.
- [Fallzugriff und Sicherheit](../specifications/fallzugriff-und-sicherheit.md): Mitarbeiterrolle, persönliche Anmeldung und Grenzen des Mieterzugriffs.
- [Fallkommunikation](../specifications/fallkommunikation.md): Nachrichten-/Memo-Sichtbarkeit, Suchumfang und Kommunikations-LLM-Grenze.
- [Benachrichtigungen und Zustellung](../specifications/benachrichtigungen-und-zustellung.md): Versandhinweise und fachliche Benachrichtigungsauslöser.

Die [BPMN-Dokumentation](../architecture/bpmn/README.md) beschreibt die Prozessübergänge.
[Screen 03](../frontend/ansicht-03-mitarbeiter-falldetail.md#6-bestätigte-bedienung-und-randfälle) zeigt, wie bei der Rückkehr
zur Übersicht Suche, Filter, Sortierung und die zuletzt gewählte Seite erhalten bleiben.
