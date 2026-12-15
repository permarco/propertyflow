# Use Case: Userkonto eröffnen

## Overview

**Use Case ID:** UC-005  
**Use Case Name:** Userkonto eröffnen  
**Primary Actor:** Mieterin / Mieter  
**Goal:** Ein freiwilliges Mieterkonto mit verifizierter E-Mail-Adresse eröffnen und alle Fälle mit derselben aktuellen Kontaktadresse im Konto sehen.  
**Status:** [Umsetzung und Nachweise](umsetzungsstand-2026-11-16.md#uc-005)

**Fachliche Grundlage:** [ADR-005](../architecture/adr/ADR-005-zugriffsmodell.md) beschreibt Konto, Fallzuordnung und MCP-Zugriff. [ADR-004](../architecture/adr/ADR-004-tokenbasierter-mieterzugriff.md) regelt den persönlichen Fall-Link. Ein Anliegen kann gemäss [UC-001](UC-001-mieteranliegen-einreichen.md) ohne Konto eingereicht werden.

Für bestehende Konten beschreiben [UC-022](UC-022-mieter-anmelden.md) die Anmeldung und [UC-023](UC-023-mcp-zugriff-delegieren.md) die MCP-Delegation.

## Use-Case-Diagramm

```mermaid
flowchart LR
MIETER["Mieterin / Mieter"]:::participant
MAIL["E-Mail-Dienst (System)"]:::participant

subgraph PF["PropertyFlow"]
    KONTO(["UC-005 · Userkonto eröffnen"]):::goal
    VERIFIKATION(["E-Mail-Adresse verifizieren"]):::goal
end

MIETER --- KONTO
KONTO -.->|"include"| VERIFIKATION
VERIFIKATION --- MAIL
classDef participant fill:#1e293b,stroke:#94a3b8,color:#ffffff
classDef goal fill:#334155,stroke:#6d8eae,color:#ffffff
style PF fill:#1e293b,stroke:#006fbb,stroke-width:2px,color:#ffffff
```

## Flussdiagramm · Anmeldung für Web und MCP

Mieter und Mitarbeitende nutzen denselben Anmeldedienst für PropertyFlow-Web und den MCP-Client im LLM-Chat. Solange die Anmeldung im selben Browserprofil gültig ist, genügt sie für beide Zugänge. Die Web-Anwendung verwendet eine Browsersitzung. Der MCP-Client erhält nach Freigabe ein eigenes OAuth-Zugriffstoken für den MCP-Endpunkt über HTTP. Die Verwaltung richtet Mitarbeiterkonten ein. Mitarbeitende melden sich gemäss [UC-006](UC-006-mitarbeiter-anmelden.md) mit einem E-Mail-Einmalcode an.

```mermaid
flowchart TD
    Web(["PropertyFlow-Web öffnen"])
    Chat(["PropertyFlow im LLM-Chat verbinden"])
    Sitzung{"Gültige Anmeldung im Browser vorhanden?"}
    Anmelden["Persönlich anmelden · E-Mail-Einmalcode für Mitarbeitende und Mieter"]
    Pruefung{"Anmeldung erfolgreich?"}
    Anmeldung["Sitzung beim gemeinsamen Anmeldedienst eröffnen"]
    Ziel{"Welcher Zugang wurde angefragt?"}
    Faelle(["Web-Sitzung eröffnen und Fälle gemäss Berechtigung anzeigen"])
    Freigabe{"Gibt die angemeldete Person dem LLM-Chat Zugriff?"}
    Token["MCP-Client erhält per OAuth ein Zugriffstoken für MCP über HTTP"]
    Zugriff(["PropertyFlow prüft bei jedem MCP-Aufruf Token, Rolle, delegierte Aktion und Fallberechtigung"])
    Ende(["Verbindung endet ohne Zugriffstoken"])

    Web --> Sitzung
    Chat -->|"öffnet denselben Anmeldedienst im Browser"| Sitzung
    Sitzung -->|"Ja"| Ziel
    Sitzung -->|"Nein"| Anmelden --> Pruefung
    Pruefung -->|"Nein · erneut versuchen"| Anmelden
    Pruefung -->|"Ja"| Anmeldung --> Ziel
    Ziel -->|"Web"| Faelle
    Ziel -->|"LLM-Chat"| Freigabe
    Freigabe -->|"Ja"| Token --> Zugriff
    Freigabe -->|"Nein"| Ende
```

## Preconditions

- Die Mieterin oder der Mieter hat Zugriff auf das Postfach der angegebenen E-Mail-Adresse.
- Die Kontoeröffnung ist auch ohne einen bereits bestehenden Fall möglich.

## Main Success Scenario

1. Die Mieterin oder der Mieter wählt «Userkonto eröffnen» und gibt die E-Mail-Adresse ein.
2. PropertyFlow prüft die Eingabe serverseitig und sendet den Verifikationsnachweis an diese Adresse gemäss [ZUG-04 · E-Mail-Einmalcode](../specifications/fallzugriff-und-sicherheit.md#e-mail-einmalcode-für-registrierung-und-anmeldung).
3. Die Mieterin oder der Mieter bestätigt den Nachweis. PropertyFlow verifiziert die Adresse und aktiviert das Mieterkonto mit einer eindeutigen internen Benutzer-ID.
4. PropertyFlow eröffnet den angemeldeten Zugang. Die Fallübersicht zeigt alle Fälle, deren aktuelle Kontaktadresse mit der verifizierten Konto-Adresse übereinstimmt. Das schliesst Fälle ein, die vor der Kontoeröffnung ohne Anmeldung erfasst wurden.

## Alternative Flows

### A1: Keine passenden Fälle

Das Konto wird eröffnet und die Fallübersicht ist leer. Künftige Fälle mit derselben Kontaktadresse erscheinen automatisch.

### A2: Adresse ist ungültig oder Verifikation kann nicht abgeschlossen werden

Die Oberfläche zeigt den passenden Hinweis und ermöglicht eine Korrektur oder einen erneuten Verifikationsversuch. Bis zur erfolgreichen Verifikation bleiben das Konto und der Zugriff über das Konto inaktiv. Bestehende Fälle sind weiterhin über ihre gültigen persönlichen Fall-Links erreichbar.

### A3: Für die Adresse besteht bereits ein Konto

Es bleibt bei einem Mieterkonto für die Adresse. Die Person kann sich gemäss [UC-022](UC-022-mieter-anmelden.md) anmelden. Für die öffentliche Rückmeldung gelten die [gemeinsamen Einmalcode-Regeln](../specifications/fallzugriff-und-sicherheit.md#e-mail-einmalcode-für-registrierung-und-anmeldung).

## Postconditions

- Bei Erfolg besteht ein aktives Mieterkonto mit verifizierter E-Mail-Adresse. Die Kontoeröffnung erzeugt keinen neuen Fall und ändert die Daten bestehender Fälle nicht.
- Die Fallübersicht zeigt nur die gemäss ADR-005 zugehörigen Fälle. Die Berechtigung gilt auch für MCP, sobald der Mieter dem Client die entsprechende Aktion ausdrücklich delegiert.
- Ohne erfolgreiche Verifikation gewährt PropertyFlow keinen Fallzugriff über das Konto oder einen MCP-Client.

## Business Rules und Prüfkriterien

- **UC-005-BR-001:** Die Fallzuordnung ergibt sich aus der verifizierten Konto-Adresse und der aktuellen Fall-Kontaktadresse. PropertyFlow prüft sie bei jedem Listen-, Detail- und Schreibzugriff im Web und über MCP. Eine vom Client angegebene Adresse kann die Zuordnung nicht ändern.
- **UC-005-BR-002:** Das Konto ist auf Mieteraktionen gemäss [ZUG-04 · Rollen und Zusatzrechte](../specifications/fallzugriff-und-sicherheit.md#rollen-und-zusatzrechte) beschränkt. Der veröffentlichte Fallverlauf bleibt lesbar. Eine externe Nachricht ist nur in einem aktiven Fall zulässig. Der MCP-Client erhält ausschliesslich die freigegebenen Aktionen.
- **UC-005-AK-01:** Zwei Fälle mit Adresse A und einen Fall mit Adresse B ohne Anmeldung einreichen. Nach Verifikation eines neuen Kontos mit Adresse A erscheinen genau die beiden Fälle mit Adresse A. Ein direkter Abruf des dritten Falls wird abgelehnt.
- **UC-005-AK-02:** Einen ungültigen, abgelaufenen oder bereits verwendeten Nachweis übermitteln. Der Versuch eröffnet keine angemeldete Sitzung und liefert keine Fallinformationen.
- **UC-005-AK-03:** Mit dem verifizierten Konto und freigegebenem MCP-Client die Fallübersicht abrufen. Web und MCP verwenden dieselbe Fallmenge und geben nur für Mieter sichtbare Inhalte aus.


## Lokale Umsetzung und Nachweise

Über `/registrieren` eröffnen Mieter ein Konto und bestätigen ihre Adresse.
Für die spätere Anmeldung verwenden sie `/mieter/anmelden`. Nach erfolgreicher
Verifikation öffnet sich «Meine Fälle» unter `/mieter/faelle`. Ohne zugehörige
Fälle erscheint eine leere Übersicht mit «Neues Anliegen melden».
Für Anforderung und Prüfung des Codes gilt [ZUG-04](../specifications/fallzugriff-und-sicherheit.md#e-mail-einmalcode-für-registrierung-und-anmeldung).
Ungültige Eingaben, fehlgeschlagene Zustellung und fehlgeschlagene Verifikation
aktivieren kein Konto. Nach erfolgreicher Verifikation erneuert PropertyFlow
die Sitzungs-ID und den CSRF-Wert.

Der [Browsertest](../../src/test/browser/dev-accounts.test.mjs) prüft für
**UC-005-AK-01** die Registrierung mit zwei eigenen Gastfällen und den
abgewiesenen Zugriff auf einen fremden Fall. Für **UC-005-AK-02** prüft
[`TenantOtpServiceTest`](../../src/test/java/com/pertegato/propertyflow/access/service/TenantOtpServiceTest.java) ungültige, abgelaufene und bereits verwendete
Codes. Die [Testanleitung](../../src/test/README.md#konten-und-fallzugänge-im-integrierten-backend)
beschreibt die Ausführung.

Für **UC-005-AK-03** belegt der [MCP-Test mit Claude Code](umsetzungsstand-2026-11-16.md#uc-023-mcp-zugriff)
den Abruf eigener Fälle. Ein direkter Vergleich der Falllisten und sichtbaren
Inhalte in Web und MCP für dasselbe Konto ist dort nicht dokumentiert.

### Historischer Testlauf der Frontend-Demo

Damals prüften `TenantRegistrationTest` und `StaffAccessWebTest` unter anderem
Aktivierung, Zugriffssperren, Rollen und leere Konten. `tenant-registration.test.mjs`
prüfte mit Mailpit den Ablauf von der Gastmeldung bis zur Abmeldung.

**Ausgeführt am 13.11.2026:** Java: 58 bestanden, 1 optionaler Live-Ollama-Test
übersprungen; JavaScript: 6 bestanden; Browser mit Test-Mailpit: 50 bestanden,
0 Fehler. Die neue Übersicht wurde bei 390, 768 und 1440 Pixel Breite geprüft.
Browserbericht: `target/frontend-quality/ui-tests.tap`; Screenshots:
`target/account-review/registered-cases-*.png`.
