# Use Case: Antwortbedarf aufheben

## Overview

**Use Case ID:** UC-028  
**Use Case Name:** Antwortbedarf aufheben  
**Primary Actor:** Berechtigte Person der Immobilienbewirtschaftung  
**Goal:** Eine gegenstandslos gewordene Rückfrage im aktiven Fall als nicht mehr erforderlich kennzeichnen und ihren Verlauf erhalten.  
**Status:** Das manuelle Aufheben und die Verlaufsanzeige sind in der lokalen Demo mit Fällen im Arbeitsspeicher umgesetzt. Dauerhafte Audit-Zuordnung und Abstimmung mit Camunda sind vorgesehen.

**Fachliche Grundlage:** [KOM-03](../specifications/fallkommunikation.md#antwortbedarf-durch-mitarbeiter-aufheben), [FALL-05](../specifications/fallverwaltung.md#status-nach-manuellem-aufheben-des-antwortbedarfs) und [UI3](../frontend/ansicht-03-mitarbeiter-falldetail.md#antwortbedarf-aufheben).

## Use-Case-Diagramm

```mermaid
flowchart LR
AKTEUR["Berechtigte Person der Immobilienbewirtschaftung"]:::participant

subgraph PF["PropertyFlow"]
    UC(["UC-028 · Antwortbedarf aufheben"]):::goal
end

AKTEUR --- UC
classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

## Preconditions

- Eine [berechtigte Person](../specifications/fallzugriff-und-sicherheit.md#rollen-und-zusatzrechte) hat das Mitarbeiter-Falldetail eines aktiven Falls geöffnet. [UC-003](UC-003-mieteranliegen-details-anzeigen.md)
- Die gewählte veröffentlichte Rückfrage hat noch offenen Antwortbedarf. [UC-010](UC-010-externe-fallnachricht-veroeffentlichen.md)
- Der führende Camunda-Fallprozess ist erreichbar und gibt die Aktion frei. [FALL-06](../specifications/fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow)

## Main Success Scenario

1. Der Mitarbeiter wählt bei der betroffenen Nachricht «Antwortbedarf aufheben».
2. PropertyFlow prüft die Berechtigung und den aktuellen Zustand von Fall und Rückfrage und übermittelt die Aktion an Camunda.
3. Camunda veranlasst die Aufhebung. PropertyFlow beendet den Antwortbedarf der gewählten Nachricht und speichert Ursache, Zeitpunkt und handelnde Person. Die ursprüngliche Nachricht und ihre ursprüngliche Kennzeichnung bleiben nachvollziehbar.
4. Camunda bestimmt den Folgestatus gemäss [FALL-05](../specifications/fallverwaltung.md#status-nach-manuellem-aufheben-des-antwortbedarfs). Entfällt die letzte offene Rückfrage im Status «Wartet auf Mieterantwort» und besteht kein vorrangiger Prüfbedarf, veranlasst Camunda den Wechsel zu «In Bearbeitung». Eine externe Wartephase bleibt bestehen.
5. UI1 und UI3 zeigen den bestätigten Antwortbedarf und den gespeicherten Fallstatus.

## Alternative Flows

- **Antwortbedarf bereits beendet, Fall geschlossen oder Berechtigung fehlt.** PropertyFlow weist eine neue Aufhebung ohne Änderung zurück.
- **Ausgang unklar oder Konflikt mit einer anderen Bearbeitung.** Die Oberfläche bestätigt keinen unbelegten Erfolg. Eine technische Wiederholung erzeugt keinen weiteren Beendigungsvermerk.
- **Camunda nicht erreichbar.** Der letzte bestätigte Fallstand bleibt lesbar. Die Aufhebung wird erst nach der vom Prozess veranlassten Speicherung angezeigt.
- **Verspätete Auswertung einer Mieterantwort.** Ein bereits aufgehobener Antwortbedarf wird durch die Auswertung nicht wiederhergestellt.

## Postconditions

- Die betreffende Frage fordert keine weitere Antwort an und bleibt historisch als manuell aufgehoben erkennbar. Andere offene Fragen sowie ungesendeter Text und eine laufende KI-Formulierung bleiben erhalten.

## Business Rules und Prüfkriterien

- **UC-028-BR-001:** Aufheben gilt ausschliesslich für die gewählte Rückfrage. Der Beendigungsgrund dokumentiert die manuelle Aufhebung. Eine inhaltliche Beantwortung wird nur über die vorgesehene Auswertung festgestellt. [KOM-03](../specifications/fallkommunikation.md#antwortbedarf-durch-mitarbeiter-aufheben)
- **UC-028-BR-002:** Die Aktion schliesst den Fall nicht ab. Ein Wechsel auf «In Bearbeitung» folgt nur unter den vereinbarten Bedingungen. [FALL-05](../specifications/fallverwaltung.md#status-nach-manuellem-aufheben-des-antwortbedarfs)
- **UC-028-AK-01:** Bei zwei offenen Rückfragen den Antwortbedarf einer Frage aufheben. Die Nachricht bleibt sichtbar und ihre Aufhebung ist erkennbar. Die zweite Frage bleibt offen.
- **UC-028-AK-02:** Den Antwortbedarf der letzten offenen Rückfrage in vier Fällen aufheben und jeweils den bestätigten Fallstand prüfen.
  - Bei «Wartet auf Mieterantwort» ohne vorrangigen Prüfbedarf wechselt der Fall zu «In Bearbeitung».
  - Bei «Wartet auf externe Rückmeldung» bleibt der Status unverändert und dieselbe Warteaufgabe bleibt offen.
  - Bei «Wartet auf Wiedervorlage» bleiben der Status und der Termin erhalten.
  - Bei «Mitarbeiterprüfung erforderlich» bleibt die Prüfung offen.
- **UC-028-AK-03:** Dieselbe Aufhebung wiederholen und eine ältere Auswertung zustellen. Die Historie enthält einen Beendigungsvermerk, und der Antwortbedarf bleibt aufgehoben.
