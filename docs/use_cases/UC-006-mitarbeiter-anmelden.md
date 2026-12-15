# Use Case: Mitarbeiter anmelden

## Overview

**Use Case ID:** UC-006  
**Use Case Name:** Mitarbeiter anmelden  
**Primary Actor:** Mitarbeiterin / Mitarbeiter der Immobilienverwaltung  
**Supporting Actors:** Verwaltung für die Kontobereitstellung, E-Mail-Dienst für die Zustellung und optional der MCP-Client im LLM-Chat  
**Goal:** Sich mit einem E-Mail-Einmalcode persönlich anmelden und die zugewiesenen Mitarbeiterfunktionen in PropertyFlow nutzen.  
**Status:** [Mitarbeiteranmeldung im Backend](umsetzungsstand-2026-11-16.md#uc-006) · [MCP-Delegation und Nachweise](umsetzungsstand-2026-11-16.md#uc-023-mcp-zugriff)

**Fachliche Grundlage:** [ADR-005](../architecture/adr/ADR-005-zugriffsmodell.md#mitarbeiteridentität) beschreibt Mitarbeiteridentität, gemeinsamen Anmeldedienst und MCP-Autorisierung. Die Mitarbeiterübersicht folgt [UC-002](UC-002-mieteranliegen-anzeigen.md).

[UI4](../frontend/ansicht-04-login.md#3-flussdiagramm--anmeldung-und-rückkehr) zeigt die gemeinsame Anmeldung mit Einmalcode und die Rückkehr zum angeforderten Zugang. [UC-023](UC-023-mcp-zugriff-delegieren.md) beschreibt die Freigabe und den Widerruf für MCP-Clients.

## Use-Case-Diagramm

```mermaid
flowchart LR
MITARBEITER["Mitarbeiterin / Mitarbeiter"]:::participant
MAIL["E-Mail-Dienst (System)"]:::participant
MCP["MCP-Client im LLM-Chat (System)"]:::participant

subgraph PF["PropertyFlow"]
    UC(["UC-006 · Mitarbeiter <br> anmelden"]):::goal
end

MITARBEITER --- UC
UC --- MAIL
UC --- MCP
classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

## Preconditions

- Ein aktives Mitarbeiterkonto mit der vorgesehenen E-Mail-Adresse wurde gemäss [UC-007](UC-007-mitarbeiterkonto-anlegen.md) eingerichtet. Es hat die Mitarbeiterrolle gemäss [ZUG-04 · Rollen und Zusatzrechte](../specifications/fallzugriff-und-sicherheit.md#rollen-und-zusatzrechte).
- Die Person hat Zugriff auf das Postfach dieser Adresse.

## Main Success Scenario

1. Die Mitarbeiterin oder der Mitarbeiter öffnet den geschützten Mitarbeiterbereich und gibt die hinterlegte E-Mail-Adresse ein.
2. PropertyFlow prüft serverseitig, ob für diese Adresse ein aktives Mitarbeiterkonto mit Mitarbeiterrolle besteht. Anforderung und Versand folgen [ZUG-04 · E-Mail-Einmalcode](../specifications/fallzugriff-und-sicherheit.md#e-mail-einmalcode-für-registrierung-und-anmeldung).
3. Die Person gibt den Code auf der Anmeldeseite ein. Nach erfolgreicher Codeprüfung eröffnet PropertyFlow eine persönliche Sitzung, sofern das Konto weiterhin über die Mitarbeiterrolle verfügt und aktiv ist.
4. PropertyFlow öffnet den Mitarbeiterbereich. Bei weiteren Aufrufen prüft der Dienst die Mitarbeiterberechtigung und die für die jeweilige Aktion geltenden Fachregeln.

## Flussdiagramm · Mitarbeiteranmeldung

```mermaid
flowchart TD
    Start(["Mitarbeiterbereich öffnen"]) --> Sitzung{"Gültige Sitzung?"}
    Sitzung -->|Nein| Anmeldung["Mit Einmalcode über UI4 anmelden"]
    Anmeldung -->|Fehlgeschlagen| Gesperrt(["Mitarbeiterbereich bleibt gesperrt"])
    Anmeldung -->|Erfolgreich| Rolle
    Sitzung -->|Ja| Rolle{"Konto aktiv und<br/>Mitarbeiterrolle vorhanden?"}
    Rolle -->|Nein| Hinweis(["Zugriffshinweis ohne Falldaten"])
    Rolle -->|Ja| Aktion{"Angeforderte Funktion<br/>fachlich erlaubt?"}
    Aktion -->|Ja| Ziel(["Funktion zulassen"])
    Aktion -->|Nein| Ablehnung(["Aktion ablehnen"])
```

## Alternative Flows

### A1: Anmeldung ist bereits gültig

Bei gültiger Sitzung im selben Browserprofil entfällt die erneute Code-Eingabe.
PropertyFlow prüft die Mitarbeiterrechte bei jedem Zugriff. Ein MCP-Client benötigt
auch bei bestehender Sitzung eine eigene [Freigabe gemäss UC-023](UC-023-mcp-zugriff-delegieren.md).

### A2: Konto fehlt, ist gesperrt oder hat keine Mitarbeiterrolle

PropertyFlow eröffnet keine Mitarbeitersitzung. Eine Anmeldung als Mieter verleiht keine Mitarbeiterrechte. Die Verwaltung ist für die Kontobereitstellung zuständig.

### A3: Code ist ungültig, abgelaufen, bereits verwendet oder wird nicht zugestellt

Der Mitarbeiterbereich bleibt gesperrt. Die Person kann gemäss den [gemeinsamen Einmalcode-Regeln](../specifications/fallzugriff-und-sicherheit.md#e-mail-einmalcode-für-registrierung-und-anmeldung) einen erneuten Versuch starten.

## Postconditions

- Bei erfolgreicher Anmeldung kann PropertyFlow die Person anhand ihrer stabilen Benutzer-ID identifizieren. Die Mitarbeiterrolle und die geltenden Fachregeln bestimmen die Berechtigung.
- Für einen MCP-Client gelten zusätzlich die [Prüfungen je Aufruf](UC-023-mcp-zugriff-delegieren.md#main-success-scenario). Kritische Aktionen folgen [FALL-10](../specifications/fallverwaltung.md#fall-10-automatisierung-und-menschliche-freigabe).

## Prüfkriterien

- **UC-006-AK-01:** Ein durch die Verwaltung angelegtes Mitarbeiterkonto meldet sich mit gültigem Einmalcode an. Der Mitarbeiterbereich ist gemäss Rolle zugänglich. Derselbe Code kann keine zweite Sitzung eröffnen.
- **UC-006-AK-02:** Ein unbekanntes, gesperrtes oder reines Mieterkonto erhält auch bei direktem Aufruf einer Mitarbeiterfunktion keinen Mitarbeiterzugriff.
- **UC-006-AK-03:** Nach der Web-Anmeldung verbindet die Person im selben Browserprofil den LLM-Chat. Bei gültiger Sitzung entfällt ein zweiter Einmalcode. Ein abgelehnter Zugriff ergibt kein MCP-Token. Bei erteilter Freigabe sind nur die delegierten Aktionen möglich.
