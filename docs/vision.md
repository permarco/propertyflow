# PropertyFlow – Vision

KI-gestützte Triage und Bearbeitung von Mieteranliegen

## Overview

Immobilienverwaltungen erhalten regelmässig Mieteranliegen zu Schäden,
technischen Problemen oder anderen Fragen rund um das Mietobjekt.
Diese Meldungen liegen häufig als unstrukturierter Freitext vor und müssen
durch die Immobilienbewirtschaftung manuell beurteilt, priorisiert und der
richtigen Zuständigkeit zugeordnet werden.

Für die Beurteilung müssen teilweise zusätzliche Informationen wie interne
Richtlinien, relevante Regelwerke oder Erkenntnisse aus früheren Fällen
herangezogen werden. Dies verursacht manuellen Abklärungsaufwand und kann
insbesondere bei dringenden oder unklaren Anliegen zu Verzögerungen führen.

PropertyFlow unterstützt diesen Prozess durch die strukturierte Erfassung von
Mieteranliegen, eine KI-gestützte Analyse und Dringlichkeitsbewertung sowie
durch Zuständigkeits- und Handlungsempfehlungen auf Basis einer Wissensbasis.
Die fachliche Verantwortung verbleibt bei der Immobilienbewirtschaftung.
Fälle werden durch Mitarbeitende oder nach ausdrücklich vereinbarten
Systemabschlussregeln beendet; vorgeschriebene menschliche Prüfungen bleiben
bestehen. Die Abschlussregeln werden in [FALL-07](specifications/fallverwaltung.md#fall-07-abschluss-und-zeit-danach) geführt.
Kosten bzw. verbindliche externe Beauftragung, sehr dringliche oder schwerwiegende
Fälle sowie starke oder eskalierte Mieterbeschwerden erfordern eine menschliche
Entscheidung nach [FALL-10](specifications/fallverwaltung.md#fall-10-automatisierung-und-menschliche-freigabe).

## Vision

PropertyFlow unterstützt Immobilienverwaltungen dabei, Mieteranliegen
schneller, nachvollziehbarer und mit der richtigen Zuständigkeit zu bearbeiten.

## Stakeholders

| Stakeholder | Kerninteresse |
|---|---|
| Mieterinnen und Mieter | Anliegen einfach melden und rasch eine verständliche Rückmeldung zum weiteren Vorgehen erhalten. |
| Immobilienbewirtschaftung | Anliegen effizient beurteilen, Dringlichkeiten erkennen, Zuständigkeiten klären und die weitere Bearbeitung koordinieren. |
| Hauswart / Facility Management | Ausreichend abgeklärte und relevante Aufträge mit den für die Bearbeitung notwendigen Informationen erhalten. |

## Zugang und Anmeldung

Mitarbeitende nutzen PropertyFlow nach persönlicher Anmeldung. Mieterinnen
und Mieter können Anliegen weiterhin ohne Konto über das Webformular
einreichen und über ihren persönlichen Fall-Link verfolgen. Für den
zusätzlichen Zugang über einen KI-Assistenten via MCP benötigen sie ein
angemeldetes Mieterkonto und geben dessen Zugriff ausdrücklich frei.

Die detaillierten Zugriffsregeln stehen in
[Fallzugriff und Sicherheit](specifications/fallzugriff-und-sicherheit.md#zug-04-rechte-und-vertrauensgrenzen).

## Core Capabilities

Im Zielbild beantwortet die Triage die Frage, wie dringend ein Anliegen
ist. Für die Empfehlung zieht PropertyFlow zusätzlich die Wissensbasis heran.

```mermaid
flowchart TB
    MELDUNG["Mieteranliegen"] --> DATEN["Sachverhalt strukturieren"]
    DATEN --> STUFE["Dringlichkeit bewerten"]
    DATEN --> VORSCHLAG["Zuständigkeit und<br/>Vorgehen empfehlen"]
    WISSEN["Richtlinien, Regelwerke<br/>und frühere Fälle"] -->|Relevante Quellen| VORSCHLAG
    STUFE --> PRUEFUNG["Bewirtschaftung prüft<br/>Priorität und Vorgehen"]
    VORSCHLAG --> PRUEFUNG
```

### 1. Erfassung und Strukturierung von Mieteranliegen

Mieteranliegen werden über ein Webformular oder per E-Mail erfasst
und als bearbeitbarer Fall in PropertyFlow gespeichert.
Angemeldete Mieter können Anliegen zusätzlich über einen von ihnen
autorisierten MCP-Client einreichen und bearbeiten.

**KI-Nutzen:** Die KI analysiert die unstrukturierte Beschreibung und
extrahiert daraus für die weitere Bearbeitung relevante Informationen wie
Problemart, betroffenes Objekt und weitere Angaben.

### 2. Dringlichkeitsbewertung

PropertyFlow beurteilt eingehende Mieteranliegen hinsichtlich ihrer
Dringlichkeit und unterstützt damit die Priorisierung der weiteren Bearbeitung.

**KI-Nutzen:** Die KI bewertet den Inhalt der Meldung semantisch und kann
dadurch insbesondere Situationen erkennen, die eine schnelle oder sofortige
Bearbeitung erfordern.

### 3. Zuständigkeits- und Handlungsempfehlung anhand einer Wissensbasis

PropertyFlow sucht zu einem Mieteranliegen relevante Informationen aus einer
Wissensbasis, beispielsweise interne Richtlinien, relevante Regelwerke und
vergleichbare frühere Fälle, und unterstützt damit die Beurteilung der
Zuständigkeit und des weiteren Vorgehens.

**KI-Nutzen:** Mittels semantischer Suche beziehungsweise RAG werden relevante
Informationen zum konkreten Anliegen gefunden und von der KI zu einer
begründeten Zuständigkeits- und Handlungsempfehlung zusammengeführt.

### 4. Prüfung und Bearbeitung durch die Immobilienbewirtschaftung

Die Immobilienbewirtschaftung kann die von PropertyFlow aufbereiteten
Informationen und Empfehlungen prüfen, korrigieren oder ablehnen.
PropertyFlow steuert den Bearbeitungsprozess eines Mieteranliegens über
mehrere Bearbeitungsschritte hinweg und hält den aktuellen Zustand
auch bei länger dauernden Warte- und Freigabephasen fest.

**KI-Nutzen:** Die KI reduziert den manuellen Abklärungsaufwand, indem sie
strukturierte Informationen, eine Dringlichkeitsbewertung und eine begründete
Handlungsempfehlung bereitstellt. Eindeutig erledigte Anliegen und Anliegen
ohne weiteren Bearbeitungsbedarf der Verwaltung können gemäss FALL-07 durch
das System abgeschlossen werden. Die fachliche Verantwortung und
vorgeschriebene Prüf- und Freigabeentscheidungen verbleiben beim Menschen.

**Umfang präzisiert am 10.10.2026:** Im Zentrum stehen Fallbearbeitung und Kommunikation zwischen Verwaltung und Mieter. PropertyFlow sendet keine externen Beauftragungen und besitzt keine Anbindung für eine automatische Techniker- oder Dienstleisterbeauftragung. Solche Massnahmen organisiert die Verwaltung ausserhalb des Systems; PropertyFlow kann die anschliessende Information an den Mieter unterstützen.

## Optional Extension

### KI-gestützte Rückfragen

Wenn für eine zuverlässige Beurteilung eines Mieteranliegens wichtige
Informationen fehlen, kann PropertyFlow gezielte Rückfragen an die
Mieterin oder den Mieter formulieren.

Diese Funktion gehört nicht zum verpflichtenden MVP und wird nur umgesetzt,
wenn der Projektfortschritt und der verfügbare Umfang dies zulassen.
Die Regeln für automatische Katalogrückfragen und notwendige Mitarbeiterprüfung
stehen in [KOM-05](specifications/fallkommunikation.md#kom-05-automatische-rueckfragen).
