# Use Case: Fallbenachrichtigung zustellen

## Overview

**Use Case ID:** UC-019  
**Use Case Name:** Fallbenachrichtigung zustellen  
**Primary Actor:** Mieterin oder Mieter als Empfänger  
**Supporting Actors:** Camunda-Versandprozess und E-Mail-Dienst\
**Goal:** Über eine gespeicherte, für den Mieter sichtbare Änderung informiert werden und die zugehörige Fallansicht öffnen können.  
**Status:** Im integrierten Backend technisch umgesetzt: `CaseMailService` mit persistenten Versandaufträgen und Zustellzuständen sowie eigenem Camunda-Mailprozess; im Dev-Betrieb SMTP an Mailpit. Nicht jede Fehlerphase ist neu geprüft. [Umsetzungsmatrix](umsetzungsstand-2026-11-16.md)

**Fachliche Grundlage:** [Benachrichtigungen und Zustellung](../specifications/benachrichtigungen-und-zustellung.md) · [Persönlicher Fall-Link](../architecture/adr/ADR-004-tokenbasierter-mieterzugriff.md)

## Use-Case-Diagramm

```mermaid
flowchart LR
AKTEUR["Mieterin / Mieter"]:::participant
MAIL["E-Mail-Dienst (System)"]:::participant
CAMUNDA["Camunda-Versandprozess (System)"]:::participant

subgraph PF["PropertyFlow"]
    UC(["UC-019 · Fallbenachrichtigung zustellen"]):::goal
end

AKTEUR --- UC
UC --- MAIL
CAMUNDA ---|"beauftragt Mail-Worker"| UC
classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

## Preconditions

- PropertyFlow hat das Ereignis und die Versandpflicht gemäss [BEN-01](../specifications/benachrichtigungen-und-zustellung.md#ben-01-auslöser-und-ausschlüsse) dauerhaft gespeichert.
- Der Fall hat eine Kontaktadresse.

## Main Success Scenario

1. Der Versandstarter übergibt die Auftragsreferenz `mailOrderRef` an den eigenständigen Camunda-Prozess «Fallbenachrichtigung versenden». Dieser prüft den Auftrag und beauftragt den Mail-Worker über den passenden Send Task. Der Fallprozess kann unabhängig davon weiterlaufen oder enden. [BEN-03](../specifications/benachrichtigungen-und-zustellung.md#ben-03-speicherung-und-zuverlässige-übergabe)
2. Der Mail-Worker lädt über den PropertyFlow-Anwendungsdienst das auslösende Ereignis, die aktuelle Fall-Kontaktadresse und den aktuell gültigen persönlichen Zugang aus der Falldatenbank. Bei einer geprüften Adresskorrektur desselben Mieters vor dem Versand verwendet er die neue Adresse. Die E-Mail bezieht sich weiterhin auf das ursprüngliche Ereignis. [BEN-02](../specifications/benachrichtigungen-und-zustellung.md#ben-02-empfänger-inhalt-und-persönlicher-link)
3. Die Versandfunktion erstellt aus einer festen Vorlage einen kurzen Hinweis mit Case-ID, gültigem Fall-Link und Vertraulichkeitshinweis. Bei einer veröffentlichten Rückfrage mit Antwortbedarf macht die Vorlage den Handlungsbedarf deutlich.
4. Die Versandfunktion übergibt die E-Mail nachgelagert an den E-Mail-Dienst und hält dessen Annahme fest.
5. Der Mieter kann den persönlichen Link öffnen und den aktuellen, für ihn freigegebenen Fallstand lesen.

### Sequenzdiagramm · Statusmail

Das Beispiel zeigt eine dauerhaft abgelehnte Statusmail. Der Versandprozess
hält den Fehler fest. Nur der führende Fallprozess kann eine Mitarbeiterprüfung
veranlassen. Den erfolgreichen Versand zeigt [BEN-03](../specifications/benachrichtigungen-und-zustellung.md#ben-03-speicherung-und-zuverlässige-übergabe).

```mermaid
---
config:
  sequence:
    mirrorActors: false
    actorMargin: 25
    width: 135
---
sequenceDiagram
    participant F as Fallprozess
    participant P as PropertyFlow
    participant V as Versandprozess
    participant W as Mail-Worker
    participant M as E-Mail-Dienst

    Note over F,P: Statuswechsel und<br/>Versandpflicht gespeichert
    P->>V: Mit mailOrderRef starten
    W->>V: Versandjob abrufen
    V-->>W: Job für Statusmail
    W->>P: Versanddaten laden
    P-->>W: Ereignis, aktuelle Adresse und gültiger Link
    W->>M: Statusmail übergeben
    M-->>W: Dauerhaft abgelehnt
    W->>P: Ablehnung speichern
    P-->>W: Speicherung bestätigt
    W->>V: BPMN-Fehler melden
    W->>V: Folgejob abrufen
    V-->>W: Versandproblem festhalten
    alt Fall aktiv
        W->>P: Prüfbedarf speichern
        P->>F: Prüfbedarf separat melden
        F->>F: Mitarbeiterprüfung<br/>eröffnen oder ergänzen
    else Fall abgeschlossen
        W->>P: Nur internen Hinweis speichern
    end
```

## Alternative Flows

- **Vorübergehender Versandfehler.** Die Versandpflicht bleibt nachvollziehbar und der Auftrag kann wiederholt werden. Die gespeicherte Falländerung bleibt wirksam.
- **Dauerhafte Ablehnung einer Statusmail.** Bei einem aktiven Fall ergänzt der Fallprozess eine offene Prüfung um den Grund «E-Mail-Versand klären» oder eröffnet eine Prüfung. Ein abgeschlossener Fall bleibt abgeschlossen. [SS-002](../architecture/schnittstellenentwurf-block-3.md#ss-002--versand-von-fallbenachrichtigungen)
- **Unklarer Übermittlungsausgang.** Ist die SMTP-Annahme ungewiss, speichert PropertyFlow den Ausgang als unklar und veranlasst die Klärung. Der Mail-Worker sendet die E-Mail in diesem Fall nicht automatisch erneut. [BEN-04](../specifications/benachrichtigungen-und-zustellung.md#ben-04-wiederholungen-und-zustellnachweis)
- **Späterer Rückläufer.** Die Verarbeitung von Rückläufern nach bestätigter Annahme ist noch offen.
- **Fallzugang ungültig oder Versandkopie unlesbar.** Die Versandfunktion blockiert die E-Mail mit Fall-Link und macht den Klärungsbedarf sichtbar.

## Postconditions

- PropertyFlow kann den Versandauftrag und seinen Bearbeitungsstand nachvollziehen.
- Die bestätigte Annahme durch den E-Mail-Dienst ist als Übergabe erfasst. Ein Nachweis der Posteingangszustellung ist ein eigener Zustand.

## Business Rules und Prüfkriterien

- **UC-019-BR-001:** Je vereinbartem Ereignis und vorgesehenem Empfänger entsteht ein logischer Versandauftrag. Interne Memos, KI-Teilantworten und reine Lesezugriffe lösen keine Fallbenachrichtigung aus.
- **UC-019-BR-002:** Die E-Mail verwendet die beim Versand aktuelle Fall-Kontaktadresse und den aktuell gültigen Fall-Link. Vollständige Nachrichten, interne Memos und technische Fehlerdetails bleiben aus der Vorlage ausgeschlossen.
- **UC-019-AK-01:** Eine veröffentlichte Rückfrage mit Antwortbedarf löst einen Versandauftrag aus. Die E-Mail verweist mit Case-ID und gültigem Link auf die Fallansicht und macht den Antwortbedarf deutlich.
- **UC-019-AK-02:** Den E-Mail-Dienst während einer Falländerung abschalten und PropertyFlow neu starten. Die Änderung und der Auftrag bleiben erhalten. Eine Wiederholung desselben Ereignisses erzeugt keinen zusätzlichen logischen Auftrag.
- **UC-019-AK-03:** Einen ungültigen Zugang und einen unklaren Übermittlungsausgang prüfen. Der Versandstatus macht die jeweilige Situation nachvollziehbar.
- **UC-019-AK-04:** Eine Statusmail wartet auf den ersten Versand. Die Verwaltung korrigiert die Fall-Kontaktadresse desselben Mieters geprüft von A auf B. Der Mail-Worker lädt die Versanddaten und sendet die Mail an B mit dem aktuell gültigen Fall-Link. Die Mail beschreibt den ursprünglich gespeicherten Statuswechsel. A erhält diese Mail nicht.
- **UC-019-AK-05:** Der E-Mail-Dienst lehnt die Statusmail eines Falls im Status «In Bearbeitung» dauerhaft ab. Prüfen, dass die Ablehnung vor der BPMN-Fehlermeldung gespeichert ist und der Versandprozess den Prüfbedarf hinterlegt. Der führende Fallprozess veranlasst «Mitarbeiterprüfung erforderlich» mit dem internen Grund «E-Mail-Versand klären». Der ursprüngliche Statuswechsel bleibt im Verlauf erhalten. Eine erneute Ausführung desselben Jobs erzeugt weder eine zweite E-Mail noch eine zweite Prüfaufgabe.
