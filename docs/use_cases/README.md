# Use Cases von PropertyFlow

Die Tabellen führen zu allen 29 Use Cases. Der Titel öffnet den fachlichen
Ablauf mit Regeln und Prüfkriterien. **Stand** führt direkt zur passenden
Zeile der [Umsetzungsmatrix](umsetzungsstand-2026-11-16.md) mit den technischen
Nachweisen und offenen Punkten.

## Use-Case-Diagramme

Die Diagramme zeigen die wichtigsten Ziele von Mietern und Mitarbeitenden.
Die [Modellaufrufe](#llm-aufrufe-durch-propertyflow) sind separat dargestellt.
Akteure stehen ausserhalb der Systemgrenze, die abgerundeten Knoten innerhalb
von PropertyFlow zeigen die Use Cases. Externe Systeme tragen den Zusatz
«System». Die Diagramme verwenden Mermaid-Flowcharts.

### Mieterinnen und Mieter

```mermaid
flowchart LR
MIETER["Mieterin oder Mieter"]:::participant
CLIENT["MCP-Client im LLM-Chat (System)"]:::participant

subgraph PF["PropertyFlow"]
    MELDEN(["UC-001 · Anliegen melden"]):::goal
    LESEN(["UC-008 · Fall einsehen"]):::goal
    ANTWORT(["UC-009 · Fall ergänzen"]):::goal
    KONTO(["UC-005 · Konto eröffnen"]):::goal
    LOGIN(["UC-022 · Anmelden"]):::goal
    MCP(["UC-023 · MCP-Zugriff verwalten"]):::goal
end

MIETER --- MELDEN
MIETER --- LESEN
MIETER --- ANTWORT
MIETER --- KONTO
MIETER --- LOGIN
MIETER --- MCP
MCP --- CLIENT
classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

Mieter können ein Anliegen als Gast melden und ihren Fall über den persönlichen
Link einsehen oder ergänzen. Der MCP-Zugang setzt ein persönliches
Konto und eine Delegation voraus. Das erste Werkzeug für Mieter ist
[«Fallstand abrufen»](UC-023-mcp-zugriff-delegieren.md#erstes-mcp-werkzeug-für-mieter--fallstand-abrufen).

### Immobilienbewirtschaftung

```mermaid
flowchart LR
MITARBEITER["Mitarbeitende"]:::participant
VERWALTUNG["Person mit Kontoverwaltungsrecht"]:::participant
CLIENT["MCP-Client im LLM-Chat (System)"]:::participant
MODELL["LLM-Anbieter (System)"]:::participant

subgraph PF["PropertyFlow"]
    ANMELDEN(["UC-006 · Anmelden"]):::goal
    SICHT(["UC-003 · Falldetail prüfen"]):::goal
    ENTWURF(["UC-004 · Nachricht mit KI formulieren"]):::goal
    NACHRICHT(["UC-010 · Nachricht veröffentlichen"]):::goal
    STEUERN(["UC-012 · Fall steuern"]):::goal
    ENTSCHEID(["UC-027 · Kritisch entscheiden"]):::goal
    KONTEN(["UC-007 · Mitarbeiterkonto anlegen"]):::goal
    MCP(["UC-023 · MCP-Zugriff verwalten"]):::goal
end

MITARBEITER --- ANMELDEN
MITARBEITER --- SICHT
MITARBEITER --- ENTWURF
MITARBEITER --- NACHRICHT
MITARBEITER --- STEUERN
MITARBEITER --- ENTSCHEID
MITARBEITER --- MCP
VERWALTUNG --- KONTEN
ENTWURF --- MODELL
MCP --- CLIENT
classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

Mitarbeitende können den LLM-Chat über MCP mit PropertyFlow verbinden.
Der MCP-Client darf im Rahmen der Mitarbeiterrolle nur ausdrücklich
delegierte und freigegebene Aktionen aufrufen. Kritische Aktionen erfordern die
vorgesehene menschliche Freigabe. Bei «Mit KI formulieren» ruft PropertyFlow
das Modell auf. Mitarbeitende prüfen den Vorschlag vor der Übernahme. [UC-023](UC-023-mcp-zugriff-delegieren.md) ·
[UC-004](UC-004-ki-analyse-durchfuehren.md) ·
[ADR-005](../architecture/adr/ADR-005-zugriffsmodell.md#autorisierung-über-mcp)

### LLM-Aufrufe durch PropertyFlow

```mermaid
flowchart LR
MITARBEITER["Mitarbeitende"]:::participant
CAMUNDA["Camunda-Fallprozess (System)"]:::participant
MODELL["LLM-Anbieter (System)"]:::participant

subgraph PF["PropertyFlow"]
    ENTWURF(["UC-004 · Formulierungshilfe"]):::goal
    ANALYSE(["UC-016 · Dringlichkeit<br/>UC-017 · Antwortprüfung"]):::goal
    EMPFEHLUNG(["UC-018 · Empfehlung<br/>UC-021 · Katalogfragen"]):::goal
end

MITARBEITER --- ENTWURF
CAMUNDA --- ANALYSE
CAMUNDA --- EMPFEHLUNG
ENTWURF --- MODELL
ANALYSE --- MODELL
EMPFEHLUNG --- MODELL

classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

Ein gemeinsamer Knoten zeigt, welche Use Cases denselben Modellaufruf nutzen.
Im [Teilprozess «Gespräch auswerten»](../../src/main/resources/bpmn/gespraech-auswerten.bpmn)
nutzen [UC-016](UC-016-dringlichkeit-automatisch-bewerten.md) und
[UC-017](UC-017-mieterantwort-auswerten.md) dieselbe Analyse. Sie bewertet
die Dringlichkeit und prüft für jede offene Rückfrage, ob die Mieternachricht
sie beantwortet.

Bei Bedarf veranlasst Camunda danach die [Empfehlung](UC-018-zustaendigkeit-und-vorgehen-empfehlen.md).
Fehlen Angaben, kann das Modell passende Frage-IDs vorschlagen. PropertyFlow
prüft die Auswahl und veröffentlicht nur freigegebene Katalogtexte gemäss
[UC-021](UC-021-ki-rueckfrage-vorschlagen.md).
[ADR-002 · Job Worker](../architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md#job-worker)

Über [MCP](UC-023-mcp-zugriff-delegieren.md) ruft der Client im LLM-Chat
die von der Person freigegebenen PropertyFlow-Funktionen auf.

## Fallannahme und Mieterzugriff

| Use Case | Einstieg | Backend |
| --- | --- | --- |
| [UC-001 · Mieteranliegen erfassen](UC-001-mieteranliegen-einreichen.md) | Anliegen als Gast oder mit Mieterkonto melden. | [Stand](umsetzungsstand-2026-11-16.md#uc-001) |
| [UC-008 · Eigenen Fall einsehen](UC-008-eigenen-fall-einsehen.md) | Den persönlichen Fall-Link oder «Meine Fälle» öffnen. | [Stand](umsetzungsstand-2026-11-16.md#uc-008) |
| [UC-009 · Mieteranliegen ergänzen oder Rückfrage beantworten](UC-009-mieteranliegen-ergaenzen.md) | Über den Fall-Link oder das Mieterkonto eine Nachricht senden. | [Stand](umsetzungsstand-2026-11-16.md#uc-009) |
| [UC-020 · Mieteranliegen per E-Mail entgegennehmen](UC-020-mieteranliegen-per-e-mail-entgegennehmen.md) | Vorgesehener Eingangskanal für Meldungen und Ergänzungen per E-Mail. | [Stand](umsetzungsstand-2026-11-16.md#uc-020) |

## Fallbearbeitung durch die Verwaltung

Der führende Camunda-Fallprozess gibt die zulässigen Mitarbeiteraktionen frei. Bei ausstehendem Prozessstart oder unerreichbarem Camunda bleiben die Fälle für Mitarbeitende lesbar. [FALL-06](../specifications/fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow)

| Use Case | Aktion | Backend |
| --- | --- | --- |
| [UC-002 · Mieteranliegen anzeigen](UC-002-mieteranliegen-anzeigen.md) | Fälle suchen, filtern und sortieren. | [Stand](umsetzungsstand-2026-11-16.md#uc-002) |
| [UC-003 · Mieteranliegen im Detail anzeigen](UC-003-mieteranliegen-details-anzeigen.md) | Falldaten und Verlauf prüfen und eine zulässige Aktion wählen. | [Stand](umsetzungsstand-2026-11-16.md#uc-003) |
| [UC-004 · Externe Nachricht mit KI formulieren](UC-004-ki-analyse-durchfuehren.md) | Einen Nachrichtenvorschlag prüfen, bearbeiten oder verwerfen. | [Stand](umsetzungsstand-2026-11-16.md#uc-004) |
| [UC-010 · Externe Fallnachricht veröffentlichen](UC-010-externe-fallnachricht-veroeffentlichen.md) | Eine Information senden oder eine Frage mit Antwortbedarf stellen. | [Stand](umsetzungsstand-2026-11-16.md#uc-010) |
| [UC-011 · Internes Memo erfassen](UC-011-internes-memo-erfassen.md) | Einen Vermerk für Mitarbeitende hinterlegen. | [Stand](umsetzungsstand-2026-11-16.md#uc-011) |
| [UC-012 · Fall fachlich steuern](UC-012-fall-fachlich-steuern.md) | Bearbeitung fortsetzen, Dringlichkeit ändern oder Zuordnung prüfen. | [Stand](umsetzungsstand-2026-11-16.md#uc-012) |
| [UC-013 · Wiedervorlage verwalten](UC-013-wiedervorlage-verwalten.md) | Termin für die weitere Bearbeitung setzen, ändern oder löschen. | [Stand](umsetzungsstand-2026-11-16.md#uc-013) |
| [UC-014 · Fall abschliessen](UC-014-fall-abschliessen.md) | Den Abschluss nach der letzten fachlichen Prüfung bestätigen. | [Stand](umsetzungsstand-2026-11-16.md#uc-014) |
| [UC-015 · Fall wiedereröffnen](UC-015-fall-wiedereroeffnen.md) | Die Bearbeitung eines abgeschlossenen Falls wieder aufnehmen. | [Stand](umsetzungsstand-2026-11-16.md#uc-015) |
| [UC-027 · Kritische Fallentscheidung treffen](UC-027-kritische-fallentscheidung-treffen.md) | Bei kritischem Prüfgrund die Entscheidung begründen und die Bearbeitung fortsetzen. | [Stand](umsetzungsstand-2026-11-16.md#uc-027) |
| [UC-028 · Antwortbedarf aufheben](UC-028-antwortbedarf-aufheben.md) | Eine offene Rückfrage als nicht mehr erforderlich kennzeichnen. | [Stand](umsetzungsstand-2026-11-16.md#uc-028) |

## Verarbeitung und Benachrichtigungen

| Use Case | Auslöser | Backend |
| --- | --- | --- |
| [UC-016 · Dringlichkeit automatisch bewerten](UC-016-dringlichkeit-automatisch-bewerten.md) | Fallannahme oder neue Mieternachricht. | [Stand](umsetzungsstand-2026-11-16.md#uc-016) |
| [UC-017 · Mieterantwort auswerten](UC-017-mieterantwort-auswerten.md) | Eine Mieternachricht trifft ein, während Rückfragen offen sind. | [Stand](umsetzungsstand-2026-11-16.md#uc-017) |
| [UC-018 · Zuständigkeit und Vorgehen empfehlen](UC-018-zustaendigkeit-und-vorgehen-empfehlen.md) | Nach der Gesprächsanalyse ist eine Empfehlung zum weiteren Vorgehen nötig. | [Stand](umsetzungsstand-2026-11-16.md#uc-018) |
| [UC-019 · Fallbenachrichtigung zustellen](UC-019-fallbenachrichtigung-zustellen.md) | Ein Fallereignis löst eine E-Mail an den Mieter aus. | [Stand](umsetzungsstand-2026-11-16.md#uc-019) |
| [UC-021 · KI-Rückfrage vorschlagen](UC-021-ki-rueckfrage-vorschlagen.md) | Für die Beurteilung fehlen Angaben, die eine Katalogfrage klären kann. | [Stand](umsetzungsstand-2026-11-16.md#uc-021) |

## Konten und delegierter Zugriff

| Use Case | Aktion | Backend |
| --- | --- | --- |
| [UC-005 · Userkonto eröffnen](UC-005-userkonto-eroeffnen.md) | Mieterkonto eröffnen und die E-Mail-Adresse bestätigen. | [Stand](umsetzungsstand-2026-11-16.md#uc-005) |
| [UC-006 · Mitarbeiter anmelden](UC-006-mitarbeiter-anmelden.md) | Mit Mitarbeiterkonto und E-Mail-Einmalcode anmelden. | [Stand](umsetzungsstand-2026-11-16.md#uc-006) |
| [UC-007 · Mitarbeiterkonto anlegen](UC-007-mitarbeiterkonto-anlegen.md) | Erstes Verwaltungskonto einrichten oder ein Mitarbeiterkonto anlegen. | [Stand](umsetzungsstand-2026-11-16.md#uc-007) |
| [UC-022 · Mieter anmelden](UC-022-mieter-anmelden.md) | Ein bestehendes Mieterkonto mit E-Mail-Einmalcode öffnen. | [Stand](umsetzungsstand-2026-11-16.md#uc-022) |
| [UC-023 · MCP-Zugriff freigeben und widerrufen](UC-023-mcp-zugriff-delegieren.md) | Einem MCP-Client ausgewählte Rechte erteilen oder wieder entziehen. | [Stand](umsetzungsstand-2026-11-16.md#uc-023) |
| [UC-024 · Persönlichen Fall-Link ersetzen](UC-024-fall-link-widerrufen-oder-ersetzen.md) | Nach der Identitätsprüfung einen neuen Fall-Link ausstellen. | [Stand](umsetzungsstand-2026-11-16.md#uc-024) |
| [UC-025 · Fall-Kontaktadresse ändern](UC-025-fall-kontaktadresse-aendern.md) | Die geprüfte Kontaktadresse ändern und den Fall-Link ersetzen. | [Stand](umsetzungsstand-2026-11-16.md#uc-025) |
| [UC-026 · Aus PropertyFlow abmelden](UC-026-abmelden.md) | Die aktuelle Browsersitzung beenden. | [Stand](umsetzungsstand-2026-11-16.md#uc-026) |
| [UC-029 · Mitarbeiterzugriff entziehen](UC-029-mitarbeiterzugriff-entziehen.md) | Ein Mitarbeiterkonto sperren oder die Mitarbeiterrolle entziehen. | [Stand](umsetzungsstand-2026-11-16.md#uc-029) |

## Bezug zur Architektur

Der [Systemkontext](../architecture/c4-1-context.md) zeigt die Zugänge und
Nachbarsysteme. Die [Containeransicht](../architecture/c4-2-container.md) zeigt
die Laufzeitgrenzen. Für die Komponentenansicht lässt sich je Ablauf ableiten,
welcher Dienst aufgerufen wird, welche Daten er erhält, wer auf das Ergebnis
wartet und wie Fehler behandelt werden.

MCP kann ausgewählte fachliche Aktionen wie Fall lesen, Anliegen einreichen
oder einen aktiven eigenen Fall ergänzen über einen weiteren Zugang anbieten.
Die Fachregeln der jeweiligen Use Cases gelten auch für diesen Zugang.
[ZUG-04](../specifications/fallzugriff-und-sicherheit.md#zug-04-rechte-und-vertrauensgrenzen)

Der [Architekturentscheid zur asynchronen Erstbewertung](../architecture/schnittstellenentwurf-block-3.md#4-architekturentscheid-für-artefakt-5)
beschreibt die Verbindung von Fallannahme und Erstbewertung aus UC-001 und UC-016.
