# Fallverwaltung – Fallanlage und Lebenszyklus

**Status:** Zentrale Spezifikation der vereinbarten fachlichen Regeln und Bearbeitungsstatus; Prozessübergänge und technische Verträge noch zu konkretisieren.

**Stand:** 14.11.2026

**Geltungsbereich:** Erfassung, Backoffice, fachliche Services, Persistenz und Camunda-Integration von PropertyFlow.

## Zweck und Abgrenzung

Dieses Dokument definiert, wann ein Fall entsteht, wie er identifiziert und fortgeführt wird und was sein fachlicher Abschluss bedeutet. Es ist die gemeinsame Quelle für diese Regeln. Screen-Spezifikationen beschreiben ihre Darstellung; Use-Cases beschreiben die Nutzung aus Sicht der jeweiligen Akteure.

Die Anforderungen werden aus [Vision](../vision.md), [Projekt-Kontext](../project-context.md), [ADR-001](../architecture/adr/ADR-001-grundarchitektur.md), [ADR-002](../architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md), den bestehenden Use-Cases und der bisherigen [Screen-01-Spezifikation](../frontend/ansicht-01-mieter-fallansicht.md) zusammengeführt. Akzeptierte Architekturentscheidungen bleiben gültig. Neue Konkretisierungen sind ausdrücklich als Review-Vorschlag gekennzeichnet.

| Zentrale Quelle | Verantwortung |
|---|---|
| Dieses Dokument | Fallidentität, Annahme, Ursprungsdaten, Zuordnung, fachlicher Lebenszyklus und Beziehung zum Workflow |
| [Fallkommunikation](fallkommunikation.md) | Interne/externe Nachrichten, Veröffentlichung, Ausschluss interner Memos aus LLM-Kommunikation und Nachrichtensperre nach Abschluss |
| [Dringlichkeitsbewertung](dringlichkeitsbewertung.md) | Stufen, Farben, Erst-/Neubewertung, Vorrang manueller Einstufungen und mieteröffentliche Änderungshistorie |
| [Fallzugriff und Sicherheit](fallzugriff-und-sicherheit.md) | Direkter persönlicher Tokenzugriff, Berechtigungen und Linkersatz |
| [Benachrichtigungen und Zustellung](benachrichtigungen-und-zustellung.md) | E-Mail-Auslöser, Versandpflicht, Wiederholungen und Zustellfehler |
| [Screen 01](../frontend/ansicht-01-mieter-fallansicht.md) | Felddarstellung, Navigation, Routenübersicht, Rückmeldungen und Wireframes |
| [Screen 02](../frontend/ansicht-02-mitarbeiter-falluebersicht.md) | Mitarbeiterliste, Suche, Filter, Sortierung, Seitennavigation und Aktualisierung |
| [Architektur und Modulgrenzen](../architecture/module-structure.md) | Technische Zuständigkeiten und öffentliche Integrationsverträge |

Die konkrete zuverlässige Übergabe an Camunda und Mail, ein mögliches Outbox-Verfahren und konkrete Datenbankschemata werden separat entschieden. Dieses Dokument legt die erforderlichen fachlichen Ergebnisse fest und bestätigt keine bereits vorhandene Umsetzung.

## FALL-01: Fallidentität und Erfassungskanal

Ein Fall ist das dauerhaft angenommene Mieteranliegen mit seiner fachlichen Identität und dem zugehörigen Bearbeitungsverlauf. Das Öffnen eines Formulars und noch nicht übermittelte Eingaben erzeugen keinen Fall. Eine dauerhafte Entwurfsverwaltung ist im aktuellen Umfang nicht vorgesehen. Dies gilt auch für externe Antworten im Mitarbeiterdetail: Kein Entwurfsspeichern; externe Nachrichten werden erst bei Veröffentlichung persistiert gemäss KOM-01. Interne Memos werden separat bewusst intern gespeichert.

Die Case-ID wird serverseitig vergeben, ist eindeutig und bleibt über den Lebenszyklus unverändert. Ein Beispiel wie `REQ-2026-001` legt noch kein verbindliches Nummernformat fest. Die Case-ID ist weder ein Zugriffstoken noch die technische Camunda-Prozessinstanz-ID. Der persönliche Mieterlink enthält ausschliesslich einen geheimen Token; seine serverseitige Fallzuordnung und die unveränderte Case-ID bei Tokenersatz regelt [ZUG-01](fallzugriff-und-sicherheit.md#zug-01-case-id-und-geheimer-token).

Die [Vision](../vision.md) sieht Webformular und E-Mail als Eingangskanäle vor. Für jeden Kanal gelten dieselben Regeln zur dauerhaften Annahme und Fallidentität. Die Feldbelegung und sichere Zuordnung eingehender E-Mails sind separat zu spezifizieren. Eine E-Mail ist nicht automatisch ein neuer Fall; eine sicher zugeordnete Ergänzung gehört zum bestehenden Fall gemäss [KOM-03](fallkommunikation.md#kom-03-asynchrone-fallkommunikation).

Die Aktion «Neues Anliegen melden» eröffnet die Erfassung. Erst eine neue erfolgreich angenommene Einreichung erzeugt eine neue Case-ID. Das Ergänzen eines bestehenden Falls erzeugt keine neue Case-ID und keinen zweiten führenden Bearbeitungsprozess.

## FALL-02: Erfolgreiche Annahme

**Ein Fall gilt erst nach erfolgreicher dauerhafter Speicherung als angenommen.** Weder eine Browserbestätigung noch ein gestarteter LLM-Aufruf ersetzt diesen Zeitpunkt.

Für die Web-Erfassung sind Betreff, Beschreibung und Objekt-/Wohnungsreferenz vorgesehen. Ohne Anmeldung wird zusätzlich eine E-Mail-Adresse eingegeben. Bei Einreichung aus einem angemeldeten, verifizierten Mieterkonto übernimmt der Dienst die verifizierte Konto-Adresse serverseitig als Fall-Kontaktadresse; sie ist kein Eingabefeld und darf nicht durch mitgesendete Werte überschrieben werden. Die Kontaktadresse bleibt für Fallzuordnung und Benachrichtigungen erforderlich. Die [Screen-Spezifikation](../frontend/ansicht-01-mieter-fallansicht.md#31-eingabefelder) definiert die Darstellung und Fehlertexte und führt die Review-Vorschläge zu den übrigen Feldlängen. Der Server prüft die geltenden Eingaberegeln unabhängig vom Browser.

Für eingegebene Kontaktadressen gilt dieselbe serverseitige E-Mail-Prüfung wie für Konto-Adressen gemäss [ZUG-04](fallzugriff-und-sicherheit.md#mieterzugriff). PropertyFlow speichert die geprüfte, vereinheitlichte Adresse und weist ungültige Adressen vor der Fallanlage ab.

Die Beschreibung eines neuen Anliegens muss einen Inhalt haben und darf höchstens **2’000 UTF-16-Codeeinheiten** umfassen. Vor der Längenprüfung vereinheitlicht der Server CRLF und einzelne CR zu LF. Die Grenze gilt vor dem Entfernen äusserer Leerzeichen. Für die dauerhafte Speicherung des vollständigen angenommenen Beschreibungstexts ist in PostgreSQL der Spaltentyp `TEXT` vorgesehen. Die Fallannahme setzt die Längengrenze durch.

Die Annahme umfasst fachlich:

1. Eingabe und zulässige Einreichung prüfen.
2. Case-ID vergeben und Ursprungsdaten dauerhaft speichern.
3. Die ursprüngliche Beschreibung als erste externe Mitteilung eindeutig in die Historie aufnehmen oder darauf referenzieren; keine fachlich doppelte Nachricht anlegen.
4. Den initialen fachlichen Status «Eingegangen» festhalten. Der gespeicherte Fall ist noch nicht aktiv; die aktive Phase beginnt erst nach erfolgreicher Registrierung in Camunda gemäss FALL-05/FALL-06.
5. Die nachgelagerte Prozessübergabe und erforderliche Bestätigungsbenachrichtigung zuverlässig veranlassen.
6. Erst nach bestätigter Speicherung den Erfolg mit der Case-ID zurückmelden.

Die für eine angenommene Meldung erforderlichen Daten und Folgeaufträge müssen nach einem Neustart rekonstruierbar sein. Ihre technische Transaktionsgrenze wird im Integrationsdesign festgelegt; eine gemeinsame lokale Transaktion mit Camunda oder dem Maildienst wird nicht vorausgesetzt.

Die Erfassung wartet nicht auf KI/RAG, erfolgreiche E-Mail-Zustellung, einen erreichbaren Camunda-Server oder eine menschliche Entscheidung. Ein gespeicherter Fall bleibt bei einem Ausfall erhalten und für Berechtigte lesbar. Die Fallbearbeitung richtet sich nach FALL-06.

## FALL-03: Wiederholung und doppelte Einreichung

Die technische Wiederholung derselben Einreichung darf keinen zweiten Fall erzeugen. Der bereits beschriebene Absende-ID-Vertrag bleibt Grundlage: gleiche Einreichung und gleiche serverseitig geprüfte Absende-ID liefern dasselbe Ergebnis und dieselbe Case-ID zurück; abweichender Inhalt mit derselben Absende-ID wird als Konflikt behandelt. Der technische Vertrag und seine Aufbewahrungsdauer sind noch festzulegen.

Bei unklarem Request-Ausgang, etwa nach einem Netzwerkabbruch, kann die Speicherung bereits erfolgt sein. Eine Wiederholung darf deshalb keine neue fachliche Identität erzeugen. Auch Prozessstart-Wiederholungen müssen demselben Fall zugeordnet und gegen Mehrfachwirkung abgesichert werden.

Das ist von zwei bewusst getrennten Einreichungen mit ähnlichem Inhalt zu unterscheiden: Eine automatische fachliche Zusammenführung solcher Fälle ist nicht beschlossen. Ähnliche Texte allein rechtfertigen weder Zusammenführen noch Verwerfen eines Anliegens.

## FALL-04: Ursprungsdaten und Zuordnung

Die bei der Annahme gespeicherten Ursprungsangaben sind für den Mieter unveränderlich. Er ergänzt oder korrigiert seine Meldung über eine neue Nachricht. Die Ursprungseingabe und frühere Nachrichten werden dadurch nicht überschrieben.

Die eingegebene Objekt-/Wohnungsreferenz ist von einer später vom Mitarbeiter bestätigten Fallzuordnung zu unterscheiden. Eine unklare Zuordnung verhindert die Annahme nicht. Sie bleibt intern als offen erkennbar und kann durch die dafür zuständige Fachbearbeitung geklärt werden. Dabei dürfen keine fremden Stammdaten in der öffentlichen Erfassung offengelegt werden.

Eine syntaktisch gültige E-Mail und eine angegebene Adresse bestätigen weder die persönliche Identität noch das Mietverhältnis. Identitätsprüfung, Empfängerwechsel und Zugriffsberechtigungen werden in [Fallzugriff und Sicherheit](fallzugriff-und-sicherheit.md) geführt. Der persönliche Fall-Link hat keine zeitliche Ablauffrist. Der fachliche Fallstatus bleibt beim Ersatz erhalten.

**Bestätigt am 10.10.2026 – Zuordnung durch Mitarbeiter:** Rechts bei Objekt/Wohnung in UI3 steht für die Bearbeitung aktiver Fälle «Zuordnung ändern» zur Verfügung. Der Mitarbeiter wählt einen vorhandenen Zuordnungsvorschlag oder gibt die Zuordnung frei ein und speichert mit «Zuordnung bestätigen». Solange keine bestätigte Zuordnung vorliegt, ist das Feld mit der ursprünglichen Mieterangabe vorbelegt; bei späteren Änderungen mit der aktuellen bestätigten Zuordnung. Die Vorbelegung allein bestätigt nichts. Damit kann er eine offene Zuordnung klären oder eine bestehende Zuordnung korrigieren. Die Auswahl allein verändert keine gespeicherten Daten. Auswahl und Freitext sind gleichwertige Eingabewege für dieselbe bestätigte Zuordnung; die ursprüngliche Mieterangabe bleibt unverändert nachvollziehbar. Es gibt keinen zusätzlichen Bestätigungsschritt nach dem Speichern und keinen zweiten Speicherbutton.

PropertyFlow prüft Berechtigung und Eingabelänge serverseitig. Wird eine strukturierte Stammdatenreferenz übermittelt, wird zusätzlich die gültige Zusammengehörigkeit von Objekt und Wohnung geprüft; eine Freitextzuordnung erfordert keine bestehende Stammdatenreferenz. Die bestätigte Zuordnung wird getrennt von den Ursprungsangaben mit vorherigem und neuem Wert, Zeitpunkt und handelndem Mitarbeiter gespeichert. UI3 zeigt den gespeicherten Stand; UI2 übernimmt ihn in die bestehende Spalte «Objekt/Wohnung». Eine erfolglose Speicherung wird nicht als erfolgreiche Zuordnung dargestellt. Die Konfliktprüfung aus FALL-06 gilt auch für die Zuordnungsänderung; eine zwischenzeitliche Änderung darf nicht unbemerkt überschrieben werden. Nachrichteneingabe und laufende KI-Formulierung bleiben erhalten.

Die Zuordnung klärt den entsprechenden Hinweis «Zuordnung offen». Weitere Prüfgründe bleiben bestehen. Camunda bestimmt die fachliche Fortsetzung nach FALL-06. Die Änderung bestätigt keine persönliche Identität und ändert weder Kontaktadresse noch Empfänger oder Mieterzugang. Hierfür gelten die eigenständigen Regeln aus [Fallzugriff und Sicherheit](fallzugriff-und-sicherheit.md). Die Aktion erlaubt vorhandene Zuordnungen als Vorschläge oder eine vom Mitarbeiter frei formulierte Zuordnung (1–200 Zeichen nach Entfernen äusserer Leerzeichen). Freitext wird als Fallzuordnung gespeichert und erzeugt keine neuen Stammdatensätze. Auswahlgestaltung, Datenzugriff und technische Speicherung werden im Service-/UI-Vertrag konkretisiert.

## FALL-05: Fachlicher Lebenszyklus

Der gemeinsame Grundzustand unterscheidet **noch keinen Fall**, **eingegangenen, noch nicht aktiven Fall**, **aktiven Fall** und **abgeschlossenen Fall**. «Neuer Fall» bezeichnet im UI das Erfassungsformular und ist kein bereits persistierter Fallstatus.

**Vereinbart am 13.11.2026:** «Eingegangen» bedeutet dauerhaft in PropertyFlow gespeichert, aber noch nicht erfolgreich in Camunda registriert. Erst die bestätigte Registrierung des zugehörigen führenden Bearbeitungsprozesses eröffnet die aktive Phase. Eine lediglich veranlasste oder unbestätigte Prozessübergabe genügt nicht. «Aktiver Fall» ist eine Phase, kein zusätzlicher Bearbeitungsstatus.

| Phase | Eintritt | Bedeutung und zulässige Fortsetzung |
|---|---|---|
| Noch kein Fall | Formular geöffnet oder Annahme gescheitert | Eingaben können korrigiert und eingereicht werden. Kein bearbeitbarer Fall wurde bestätigt. |
| Eingegangen, noch nicht aktiv | Annahme nach FALL-02 erfolgreich | Der Fall ist gespeichert und für Berechtigte lesbar; die Registrierung in Camunda steht noch aus. |
| Aktiv | Registrierung des führenden Bearbeitungsprozesses in Camunda bestätigt | Camunda führt die Bearbeitung. Für die Fallbearbeitung durch Mitarbeitende gilt FALL-06. |
| Abgeschlossen | Fachlich vorgesehener Abschluss nach FALL-07 konsistent übernommen | Berechtigtes Lesen bleibt möglich; die Nachrichtensperre aus KOM-04 gilt. Eine neue Meldung ist ein separater Fall. |

```mermaid
%%{init: {"flowchart":{"curve":"basis","nodeSpacing":42,"rankSpacing":55},"layout":"elk","theme": "base", "themeVariables": {"darkMode": true, "background": "#0f172a", "primaryColor": "#1e3a5f", "primaryTextColor": "#f1f5f9", "primaryBorderColor": "#60a5fa", "lineColor": "#94a3b8", "textColor": "#f1f5f9", "edgeLabelBackground": "#1e293b", "clusterBkg": "#1e293b", "clusterBorder": "#64748b"}}}%%
flowchart LR
    E["Eingegangen<br/>Gespeichert, noch nicht in Camunda registriert"]
    subgraph Aktiv["Aktiver Fall – in Camunda registriert"]
        direction LR
        Start(("Prozessstart"))
        A["In Abklärung"]
        M["Wartet auf<br/>Mieterantwort"]
        X["Wartet auf<br/>externe Rückmeldung"]
        W["Wartet auf<br/>Wiedervorlage"]
        B["In Bearbeitung"]
        P["Mitarbeiterprüfung<br/>erforderlich"]
    end
    Z["Abgeschlossen"]
    E -->|"1"| Start
    Start -->|"2"| A
    A -->|"4 / 29"| M
    M -->|"9"| B
    W -->|"17"| B
    B -->|"6"| P
    A -->|"3"| P
    P -->|"5"| B
    B -->|"7"| M
    M -->|"8"| P
    M -->|"10"| M
    B -->|"11"| X
    X -->|"12"| B
    X -->|"25"| W
    X -->|"26"| Z
    X -->|"27"| P
    M -->|"28"| Z
    P -->|"13"| W
    B -->|"14"| W
    W -->|"15"| W
    W -->|"16"| P
    A -->|"18 / 30"| Z
    A -->|"31"| W
    M -->|"32"| W
    A -->|"33"| B
    M -->|"19"| Z
    P -->|"20"| Z
    B -->|"21"| Z
    W -->|"22"| Z
    Z -->|"23"| B
    Z -->|"24"| P
    %% Unsichtbare Verbindungen richten die Wartezustände aus.
    A ~~~ X
    A ~~~ W
    X ~~~ B
    M ~~~ B
    W ~~~ B
    classDef processing fill:#1e3a5f,stroke:#60a5fa,color:#f1f5f9
    classDef waiting fill:#3b2f63,stroke:#a78bfa,color:#f5f3ff
    classDef review fill:#713f12,stroke:#fbbf24,color:#fffbeb
    class A,B,Start processing
    class M,X,W waiting
    class P review
    style E fill:#164e63,stroke:#22d3ee,color:#ecfeff,stroke-width:2px
    style Z fill:#14532d,stroke:#4ade80,color:#f0fdf4,stroke-width:2px
    style Aktiv fill:#1e293b,stroke:#64748b,color:#f1f5f9
```

«Eingegangen» und «Abgeschlossen» liegen ausserhalb der aktiven Phase. «Prozessstart» ist ein Verbindungspunkt und kein zusätzlicher Bearbeitungsstatus.

Die Pfeilnummern verweisen auf die Übergänge in der Tabelle. Die Anmerkungen in eckigen Klammern gelten wie angegeben.

| Pfeil | Von | Nach | Übergang |
|---:|---|---|---|
| 1 | Eingegangen | Prozessstart | Erfolgreich in Camunda registriert |
| 2 | Prozessstart | In Abklärung | Bestätigter erster aktiver Bearbeitungsstatus |
| 3 | In Abklärung | Mitarbeiterprüfung erforderlich | Menschliche Prüfung nötig; neuer zwingender Prüfbedarf unterbricht auch technisch blockierte Automatik |
| 4 | In Abklärung | Wartet auf Mieterantwort | Automatische Katalogrückfrage [1] |
| 5 | Mitarbeiterprüfung erforderlich | In Bearbeitung | Bearbeitung fortsetzen |
| 6 | In Bearbeitung | Mitarbeiterprüfung erforderlich | Neuer Prüfbedarf, z. B. Statusmail dauerhaft abgelehnt |
| 7 | In Bearbeitung | Wartet auf Mieterantwort | Rückfrage veröffentlicht [1] |
| 8 | Wartet auf Mieterantwort | Mitarbeiterprüfung erforderlich | Alle Antworten verarbeitet [2] |
| 9 | Wartet auf Mieterantwort | In Bearbeitung | Letzten Antwortbedarf aufgehoben [1] |
| 10 | Wartet auf Mieterantwort | Wartet auf Mieterantwort | Antwortbedarf bleibt offen |
| 11 | In Bearbeitung | Wartet auf externe Rückmeldung | Mitarbeiter wählt externe Wartephase [4] |
| 12 | Wartet auf externe Rückmeldung | In Bearbeitung | Mitarbeiter setzt Bearbeitung fort [4] |
| 13 | Mitarbeiterprüfung erforderlich | Wartet auf Wiedervorlage | Termin setzen |
| 14 | In Bearbeitung | Wartet auf Wiedervorlage | Termin setzen |
| 15 | Wartet auf Wiedervorlage | Wartet auf Wiedervorlage | Termin ändern oder Rückfrage veröffentlichen |
| 16 | Wartet auf Wiedervorlage | Mitarbeiterprüfung erforderlich | Termin erreicht oder Mieternachricht gespeichert |
| 17 | Wartet auf Wiedervorlage | In Bearbeitung | Termin löschen; auch bei weiterhin offenen Mieterfragen |
| 18 | In Abklärung | Abgeschlossen | Geprüfter Systemabschluss [3] |
| 19 | Wartet auf Mieterantwort | Abgeschlossen | Geprüfter Systemabschluss [3] |
| 20 | Mitarbeiterprüfung erforderlich | Abgeschlossen | Mitarbeiter bestätigt Abschluss [3] |
| 21 | In Bearbeitung | Abgeschlossen | Zulässiger Abschluss [3] |
| 22 | Wartet auf Wiedervorlage | Abgeschlossen | Zulässiger Abschluss [3] |
| 23 | Abgeschlossen | In Bearbeitung | Wiedereröffnung ohne Prüfbedarf |
| 24 | Abgeschlossen | Mitarbeiterprüfung erforderlich | Wiedereröffnung mit Prüfbedarf |
| 25 | Wartet auf externe Rückmeldung | Wartet auf Wiedervorlage | Mitarbeiter setzt Termin [4] |
| 26 | Wartet auf externe Rückmeldung | Abgeschlossen | Mitarbeiter bestätigt Abschluss [3][4] |
| 27 | Wartet auf externe Rückmeldung | Mitarbeiterprüfung erforderlich | Neuer zwingender Prüfbedarf [4] |
| 28 | Wartet auf Mieterantwort | Abgeschlossen | Direkter Mitarbeiterabschluss [3] |
| 29 | In Abklärung | Wartet auf Mieterantwort | Mitarbeiterrückfrage mit «Mieterantwort erforderlich» veröffentlicht [1]; kontrollierte Ablösung der automatischen Abklärung gemäss FALL-06 |
| 30 | In Abklärung | Abgeschlossen | Direkter Mitarbeiterabschluss am aktuellen Fallstand [3]; siehe FALL-06 |
| 31 | In Abklärung | Wartet auf Wiedervorlage | Mitarbeiter setzt direkt einen zukünftigen Termin; automatische Abklärung ablösen, siehe FALL-11 |
| 32 | Wartet auf Mieterantwort | Wartet auf Wiedervorlage | Mitarbeiter setzt direkt einen zukünftigen Termin; offene Rückfragen bleiben erhalten, siehe FALL-11 |
| 33 | In Abklärung | In Bearbeitung | Mitarbeiter übernimmt am aktuellen Fallstand; zwingender Prüfbedarf führt stattdessen über Übergang 3 zur Mitarbeiterprüfung |

- **[1]** Keine laufende Wiedervorlage und kein vorrangiger Mitarbeiterprüfbedarf; automatische Rückfragen benötigen die serverseitig geprüften Ausführungsbedingungen nach [KOM-05](fallkommunikation.md#kom-05-automatische-rueckfragen). Für zulässige Katalogrückfragen ist keine zusätzliche menschliche Einzelfreigabe vorgesehen.
- **[2]** Kein zulässiger automatischer Abschluss und keine laufende Wiedervorlage.
- **[4]** Externe Wartephase gemäss FALL-12; Nachricht oder Memo allein beendet sie nicht.
- **[3]** Abschluss gemäss FALL-07/FALL-10 unter Beachtung verpflichtender menschlicher Entscheidungen.

**Bestätigter Einstieg:** Nach Registrierung des führenden Prozesses veranlasst Camunda bei Erstanlage den ersten aktiven Bearbeitungsstatus «In Abklärung». Registrierung und Speicherung dieses Status sind getrennte technische Schritte; der neue Status ist erst nach bestätigter Speicherung wirksam. «Prozessstart» ist kein zusätzlicher fachlicher Status. Wiedereröffnung und Fortsetzung nach einer Mieterantwort folgen ihren eigenen bestätigten Einstiegsregeln und setzen nicht pauschal erneut «In Abklärung». Das Diagramm ist kein vollständiger Übergangskatalog: Neue Prüfgründe können auch aus weiteren aktiven Status zur Mitarbeiterprüfung führen; Wiedervorlage und Abschluss sind bei entsprechender Prozessfreigabe ebenfalls aus weiteren aktiven Status möglich. Die nachfolgenden Fachregeln bleiben massgebend. Das Diagramm ersetzt weder BPMN noch schreibt es eine zweite Workflow-Engine in PropertyFlow vor.

### Fachliche Bearbeitungsstatus – vereinbart

**Vereinbart am 09.10.2026, ergänzt am 10.10.2026:** Die folgenden acht Bezeichnungen und Bedeutungen bilden die fachlichen Bearbeitungsstatus. «Wartet auf Wiedervorlage» wurde mit FALL-11 ergänzt. Technische Enum-Werte, weitere Übergangsbedingungen und das Mapping zum BPMN-Modell werden separat festgelegt.

| Bearbeitungsstatus | Bedeutung |
|---|---|
| Eingegangen | Dauerhaft in PropertyFlow gespeichert, aber noch nicht erfolgreich in Camunda registriert; noch kein aktiver Fall. |
| In Abklärung | Automatische Analyse oder fachliche Abklärung läuft. |
| Wartet auf Mieterantwort | Eine Rückfrage wurde veröffentlicht; benötigte Informationen fehlen noch. |
| Mitarbeiterprüfung erforderlich | Menschliche Prüfung ist nötig, etwa nach einem Analysefehler, bei klärungsbedürftigem E-Mail-Versand, bei verbleibender Unklarheit oder wegen einer verpflichtenden menschlichen Entscheidung nach FALL-10. |
| In Bearbeitung | Das weitere Vorgehen wurde festgelegt; die Umsetzung läuft. |
| Wartet auf externe Rückmeldung | Informationen oder eine Rückmeldung beispielsweise von Hauswart oder Fachstelle stehen aus. |
| Wartet auf Wiedervorlage | Ein Mitarbeiter hat die erneute Prüfung terminiert. Camunda wartet bis zum Termin, zur nächsten gespeicherten Mieternachricht oder bis zu neuem zwingendem Prüfbedarf gemäss FALL-11. |
| Abgeschlossen | Der fachliche Abschluss wurde bestätigt; neue Nachrichten sind gemäss KOM-04 gesperrt. |

**Vereinbarte Konkretisierung am 09.10.2026:** Bei einem aktiven Fall führen **fehlgeschlagene KI-Analyse** und **klärungsbedürftiger E-Mail-Versand** einheitlich zum Bearbeitungsstatus **«Mitarbeiterprüfung erforderlich»**. Der jeweilige Grund bleibt zusätzlich intern am Fall gespeichert und für die Bearbeitung nachvollziehbar: «KI-Analyse fehlgeschlagen» bzw. «E-Mail-Versand klären». **Geändert am 18.12.2026:** Eine offene Objektzuordnung löst keine Mitarbeiterprüfung mehr aus und sperrt weder automatische Rückfragen noch den Systemabschluss. Sie bleibt in UI3 als «Noch nicht zugeordnet» sichtbar und kann jederzeit nach FALL-04 bestätigt werden. Screen 02 zeigt den Bearbeitungsstatus, aber keine Problemhinweise. Die konkrete interne Darstellung der Gründe wird bei Screen 03 festgelegt. Mehrere Gründe können gleichzeitig vorliegen. Ein automatischer Wiederholungsversuch hebt diese Zuordnung nicht auf. Diese Vereinbarung ersetzt die frühere Ausnahme für Analysefehler während automatischer Wiederholungen. Der Übergang wird im vorgesehenen Camunda-/PropertyFlow-Ablauf vorgenommen, nicht allein aus einem Browserfehler abgeleitet.

Die Zuordnung zu «Mitarbeiterprüfung erforderlich» beschreibt den Eintritt in die erforderliche Prüfung. Bestätigt ein Mitarbeiter nach Prüfung «Bearbeitung fortsetzen», veranlasst Camunda nach FALL-06 den Wechsel zu «In Bearbeitung». Entscheidet er über eine Wiedervorlage oder deren Löschung, gelten die bestätigten Statusübergänge aus FALL-11. Bereits berücksichtigte Gründe erzwingen nach diesen Entscheidungen ohne neue Erkenntnisse keinen sofortigen Rückwechsel; sie bleiben intern nachvollziehbar und gelten dadurch nicht pauschal als fachlich erledigt.

Eine veröffentlichte Rückfrage mit ausstehender Mieterantwort ist fachliches Warten und für sich kein technischer Fehler. Nach Behebung der Hinweise muss die fachlich passende Fortsetzung im Prozess erfolgen; der konkrete Übergang bleibt festzulegen. Ein noch ausstehender Analyse- oder Versandversuch ohne festgestellten Fehler ist nicht automatisch ein Problemhinweis.

**Abschlussgrenze:** Ein Versandproblem, das erst nach fachlichem Abschluss festgestellt wird, bleibt als Hinweis am Fall für die interne Bearbeitung nachvollziehbar; es wird nicht in Screen 02 angezeigt. Der Fall bleibt «Abgeschlossen»; die Problembehandlung eröffnet ihn nicht wieder und umgeht die Nachrichtensperre nicht. Der aktive Status «Mitarbeiterprüfung erforderlich» wird nicht zur stillschweigenden Wiedereröffnung verwendet.

«Eingegangen» liegt vor der aktiven Phase. Die sechs Bearbeitungsstatus von «In Abklärung» bis «Wartet auf Wiedervorlage» gehören zur aktiven Phase; «Abgeschlossen» gehört zur abgeschlossenen Phase. Eine zusätzliche Nachricht ist während eines aktiven Falls zulässig, auch wenn der Workflow gerade nicht auf eine Mieterantwort wartet. Jede gespeicherte Mieter-Nachricht veranlasst die Neubewertung gemäss DRING-05. Welche fachliche Fortsetzung sie auslöst, bestimmt der modellierte Prozess. Der blosse Eingang einer Nachricht beantwortet nicht automatisch jede offene fachliche Rückfrage.

**Bestätigt am 14.11.2026:** Mieternachrichten sind in jedem der sechs aktiven Bearbeitungsstatus zulässig, insbesondere während «Mitarbeiterprüfung erforderlich». Eine offene Rückfrage ist keine Voraussetzung. Der laufende Fallprozess muss dafür während der gesamten aktiven Bearbeitung einen Nachrichtenempfang bereitstellen; der Empfang darf nicht auf den sichtbaren Warteschritt «Wartet auf Mieterantwort» beschränkt sein. Zugriff, laufender Prozess, Erreichbarkeit von Camunda und die Nachrichtensperre nach Abschluss gelten weiterhin gemäss FALL-06/KOM-04. Für neue Nachrichten während einer Mitarbeiterprüfung gilt der nachfolgend festgelegte [Vorrang der Mitarbeiterprüfung](#vorrang-einer-laufenden-mitarbeiterprüfung).

Die Zuordnung ist keine feste lineare Reihenfolge. Der Workflow kann Abklärungen und Rückfragen wiederholen. Solche Schleifen behalten die Case-ID bei und öffnen keine neue Fallanlage.

**Mitarbeiter-Rückfragen:** Beim Veröffentlichen einer externen Nachricht mit ausdrücklich gesetztem Mieterantwortbedarf veranlasst Camunda «Wartet auf Mieterantwort», sofern keine Wiedervorlage oder externe Wartephase läuft und kein vorrangiger Prüfbedarf nach FALL-05/FALL-10 «Mitarbeiterprüfung erforderlich» verlangt. Die veröffentlichte Rückfrage bleibt auch in diesen Fällen als offen nachvollziehbar. Der Wartestatus wird nicht allein durch die Auswahl im Browser oder die KI-Formulierung gesetzt.

**Vereinbart am 13.11.2026:** Veröffentlicht ein Mitarbeiter während einer laufenden Wiedervorlage eine Rückfrage, bleibt der Fall auf «Wartet auf Wiedervorlage» und der Termin gilt weiter. Geht die Mieterantwort vor dem Termin ein, hebt Camunda die Wiedervorlage nach Speicherung der Antwort auf und veranlasst sofort «Mitarbeiterprüfung erforderlich». Ohne vorherige Mieternachricht löst der wirksame Termin die Mitarbeiterprüfung aus. [FALL-11](#fall-11-wiedervorlage) · [UC-010](../use_cases/UC-010-externe-fallnachricht-veroeffentlichen.md)

Eine reine Informationsnachricht setzt keinen neuen Mieter-Wartestatus, entfernt keinen bestehenden Antwortbedarf und löst für sich keinen beliebigen Statuswechsel aus. **Bestätigt am 10.10.2026:** Camunda veranlasst die inhaltliche Prüfung neuer Mieternachrichten gegen jede offene Rückfrage. Eindeutig beantwortete Fragen werden einzeln erledigt; unvollständige, unklare oder themenfremde Antworten lassen die betroffenen Fragen offen. Die Regeln und Prüfkriterien sind zentral in [KOM-03](fallkommunikation.md#inhaltliche-prüfung-offener-rückfragen) geführt. Beim erfolgreichen Fallabschluss endet noch offener Antwortbedarf gemäss KOM-04. Wird eine Rückfrage während eines aktiven Falls gegenstandslos, kann ein Mitarbeiter ihren Antwortbedarf über «Antwortbedarf aufheben» gemäss KOM-03 gezielt beenden.

### Ausbleibende Mieterantwort

**Version 1, bestätigt am 15.11.2026:** Keine automatischen Erinnerungen,
Antwortfristen oder zeitgesteuerten Eskalationen wegen Schweigens. Ohne anderen
fachlichen Auslöser bleibt «Wartet auf Mieterantwort» samt offenem Antwortbedarf
bestehen. Schweigen löst keinen Abschluss aus. Manuelles Nachfragen, bewusstes
Aufheben des Antwortbedarfs und Mitarbeiterabschluss folgen den bestehenden
Regeln. Eine ausdrücklich gesetzte Wiedervorlage nach FALL-11 bleibt wirksam.
Details und geplante Prüffälle: [KOM-03](fallkommunikation.md#ausbleibende-mieterantwort-in-version-1)
und KOM-AK-28.

### Status nach Beantwortung aller Rückfragen

**Bestätigt am 10.10.2026:** Ergibt die inhaltliche Prüfung, dass alle zuvor offenen Rückfragen beantwortet sind, verarbeitet Camunda die Antworten im vorgesehenen Fallprozess weiter. Erfolgt dabei kein zulässiger automatischer Abschluss nach FALL-07/FALL-10 und läuft keine Wiedervorlage, erhält der weiterhin aktive Fall nach der automatischen Verarbeitung den Status «Mitarbeiterprüfung erforderlich». Der Mitarbeiter entscheidet anschliessend über das weitere Vorgehen.

Eine bereits laufende Mitarbeiterprüfung bleibt dabei bis zur bewussten Mitarbeiterentscheidung bestehen; aus diesem Status ist kein Systemabschluss zulässig. [FALL-06](#vorrang-einer-laufenden-mitarbeiterprüfung)

Bei laufender Wiedervorlage löst bereits die gespeicherte Mieternachricht die sofortige Vorlage zur Mitarbeiterprüfung nach FALL-11 aus. Ein erfolgreich abgeschlossener Fall bleibt «Abgeschlossen». Sind noch Rückfragen offen oder wurden sie nicht zuverlässig als beantwortet erkannt, greift der Übergang wegen vollständiger Beantwortung nicht; andere Prüfgründe und Statusregeln bleiben wirksam. Eine reine Informationsnachricht ohne zuvor offene Rückfragen löst diesen Übergang ebenfalls nicht aus.

Die Statusübernahme wird mit dem aktuellen Fallstand und Camunda abgestimmt. Eine wiederholte Verarbeitung derselben bereits berücksichtigten Antworten darf eine anschliessende bewusste Mitarbeiterentscheidung nach FALL-06/FALL-11 nicht zurücknehmen. Die Nachweise für inhaltliche Prüfung und diese Statusfortsetzung werden gemeinsam in KOM-AK-09 geführt.

### Status nach manuellem Aufheben des Antwortbedarfs

**Prozessfortsetzung bestätigt am 15.11.2026:** Der geprüfte Mitarbeiterauftrag
weckt den aktuellen Mieterwartepfad ohne Mieternachricht oder neue KI-Analyse.
Nach Aufhebung des letzten Antwortbedarfs folgt direkt die Mitarbeiterbearbeitung,
sofern keine vorrangige Prüfung oder Wiedervorlage besteht. Teilaufhebung lässt
den Wartepfad bestehen. Mitarbeiterprüfung und Wiedervorlage werden durch die
Nebenaktion nicht beendet. Die eigenständige externe Wartephase nach FALL-12
bleibt ebenfalls bestehen; der direkte Wechsel betrifft den Mieterwartepfad.
Einzelheiten und geplante Konfliktprüfungen stehen in
[KOM-03](fallkommunikation.md#prozesseingang-für-antwortbedarf-aufheben) und KOM-AK-29.


**Bestätigt am 10.10.2026:** Hebt ein Mitarbeiter den letzten offenen Mieterantwortbedarf über die UI3-Aktion «Antwortbedarf aufheben» auf, wechselt der aktive Fall auf «In Bearbeitung», sofern keine laufende Wiedervorlage, externe Wartephase oder vorrangiger aktueller Mitarbeiterprüfbedarf bestehen. Eine laufende Wiedervorlage bleibt gemäss FALL-11 wirksam; vorrangiger Mitarbeiterprüfbedarf behält «Mitarbeiterprüfung erforderlich». Bereits durch eine bewusste Mitarbeiterentscheidung berücksichtigte Prüfgründe werden dabei nach FALL-06/FALL-11 nicht erneut als neuer Prüfbedarf behandelt.

Besteht nach der Aufhebung weiterer Mieterantwortbedarf, löst die Aktion allein keinen Statuswechsel aus. Die Aufhebung schliesst den Fall nicht ab, bestätigt keine Behebung des Problems und gibt keine weiteren Massnahmen frei. Fallabschluss und Beantwortung durch den Mieter bleiben eigene Vorgänge. PropertyFlow prüft und speichert Antwortbedarf und einen daraus folgenden Statuswechsel konsistent auf dem aktuellen Fallstand und stimmt die Änderung mit Camunda ab. Es entsteht kein zusätzlicher Status. Die Kommunikationsregeln und Prüfkriterien stehen in KOM-03/KOM-AK-10.

## FALL-06: Fachlicher Status und technischer Workflow

**Ergänzung vom 16.11.2026:** Bei deaktivierter oder ausgefallener KI bleibt die
manuelle Bearbeitung durch berechtigte Mitarbeitende verbindlich verfügbar,
einschliesslich selbst formulierter Kommunikation, Wartepfaden, manuellem Abschluss
und Wiedereröffnung. Der führende Prozess übergibt nicht automatisch bearbeitbare
Fälle zur Mitarbeiterprüfung. Details und Abnahmekriterien stehen in
[KI-Tools und manueller Ersatzbetrieb](ki-tools.md). Die nachfolgenden Sperren bei
fehlendem Prozessstart oder Camunda-Ausfall gelten weiterhin.

| Information | Führende Verantwortung | Abgrenzung |
|---|---|---|
| Case-ID, Ursprungsdaten, Objektzuordnung, gespeicherter fachlicher Status und Verlauf | PropertyFlow | Führender Datenspeicher für die Fallansichten |
| Prozessinstanz, Prozessposition, aktive Aufgaben, Timer, Jobs, Incidents und Entscheidung über Statuswechsel | Camunda 8 | Führende Instanz für den Ablauf gemäss ADR-002 |
| E-Mail-Auftrag und Versand-/Zustellinformation | PropertyFlow und Mailintegration | Benachrichtigungszustand; kein Fallstatus |
| Analyseergebnis oder technischer Analysefehler | Zuständiger PropertyFlow-Service | Unterstützende Information; keine eigenständige fachliche Abschlussentscheidung |

Für einen angenommenen Fall wird genau ein führender Camunda-Bearbeitungsprozess zuverlässig gestartet und dem Fall zugeordnet. Unmittelbar nach Annahme kann dieser Start noch ausstehen; der Fall bleibt dann «Eingegangen» und noch nicht aktiv. Mit Registrierung ist hier die bestätigte Anlage und Zuordnung dieses führenden Prozesses gemeint. Erst danach beginnt die aktive Phase. Ein technischer Retry darf keine zweite unabhängige Bearbeitung desselben Falls eröffnen. Eine mögliche interne BPMN-Zerlegung wird dadurch nicht vorweggenommen.

**Vereinbart am 13.11.2026:** PropertyFlow speichert bei der Fallanlage den initialen Status «Eingegangen». Ab dann veranlasst ausschliesslich der führende Camunda-Prozess fachliche Statuswechsel. Mitarbeitende lösen fachliche Aktionen aus. PropertyFlow prüft ihre Berechtigung und übergibt die Aktion an Camunda. Ein Job Worker ruft den zuständigen PropertyFlow-Anwendungsdienst für den durch Camunda veranlassten Übergang auf. Der Dienst prüft den aktuellen Fallstand und speichert den bestätigten Status.

Vor dem Prozessstart und bei nicht verfügbarem Camunda bleiben Fälle für berechtigte Mitarbeitende lesbar. PropertyFlow sperrt fachliche Bearbeitungsaktionen serverseitig, auch bei direktem Zugriff über Web oder MCP. Der zuletzt gespeicherte Status bleibt sichtbar. Eine ungeklärte Antwort von Camunda gilt nicht als Bestätigung einer Aktion.

Ergänzungen zu bestehenden Fällen setzen einen laufenden Fallprozess und erreichbares Camunda voraus. Bis dahin bleibt der ungesendete Text im Mieterformular. Die Fallannahme startet Camunda weiterhin asynchron. [UC-009](../use_cases/UC-009-mieteranliegen-ergaenzen.md) · [SS-003](../architecture/schnittstellenentwurf-block-3.md#ss-003--camunda-integrationsvertrag)

Der Prozess gibt die jeweilige Mitarbeiteraktion an der dafür vorgesehenen Stelle frei. Eine Aktion darf keinen Fallstand aus einer bereits abgeschlossenen Aufgabe überschreiben. Während der Mitarbeiterprüfung wartet Camunda auf die fachliche Entscheidung. Verspätete automatische Ergebnisse aus einem früheren Prozessschritt dürfen den Fall in dieser Phase nicht ändern. Beim Fortsetzen prüft PropertyFlow den aktuellen Fallstand und die Zuordnung zur passenden Prozessaufgabe. Bei einem Konflikt wird die Aktion nicht als erfolgreich angezeigt. Eingaben und laufende Formulierung bleiben erhalten.

### Direkte Mitarbeiterübernahme während «In Abklärung»

**Bestätigt am 15.11.2026 – Übergang 33:** Ein berechtigter Mitarbeiter kann
«Bearbeitung übernehmen» am aktuellen Fallstand bestätigen, ohne das Ende der
automatischen Abklärung abzuwarten. Camunda prüft den Auftrag und veranlasst
«In Bearbeitung», sofern kein zwingender aktueller Prüfbedarf besteht.
Besteht solcher Prüfbedarf, führt der Weg stattdessen über Übergang 3 zu
«Mitarbeiterprüfung erforderlich». Die Übernahme erledigt keine Prüfgründe und
erteilt keine Kosten-, Auftrags- oder Abschlussfreigabe.

Der Dienst prüft Berechtigung, Status «In Abklärung», führenden Durchlauf und
bestätigte Fallversion. Zielstatus, Übernahmenachweis und erforderliche Mailpflicht
werden konsistent gespeichert. Ab diesem Zeitpunkt verlieren alte automatische
Auswertungen und Freigaben ihre Wirkung: keine Veröffentlichung, kein Statuswechsel
und kein Abschluss aus dem abgelösten Lauf, auch vor dessen BPMN-Unterbrechung.
Offene Rückfragen und manuell gesetzte Dringlichkeit bleiben erhalten.

Camunda löst die automatische Abklärung ab und führt im bestehenden Fallprozess
über den geprüften Mitarbeitereintritt direkt zur Bearbeitungsaufgabe oder zur
Mitarbeiterprüfung. Neuer zwingender Prüfbedarf während der Übergabe hat ebenfalls
Vorrang und darf nicht verloren gehen. Ein inzwischen weiterbearbeiteter Fall darf
nicht auf einen alten Zielstatus zurückgesetzt werden.

Ungültige oder vor Speicherung veraltete Aufträge werden ohne Wirkung abgelehnt;
der aktuelle Pfad bleibt bestehen. Wiederholungen eines erfolgreichen Auftrags
erzeugen weder eine zweite Aufgabe noch einen weiteren Übernahmenachweis oder
eine neue Mailpflicht. Technische Fehler folgen Retry/Incident; die Fortsetzung
nach erfolgreicher Speicherung wird zuverlässig nachgeholt.

### Direkter Mitarbeiterabschluss während «In Abklärung»

**Bestätigt am 15.11.2026 – Übergang 30:** Berechtigte Mitarbeitende dürfen
bereits während «In Abklärung» den Fall bewusst abschliessen. Weder Nachricht
noch Kommentar noch das Ende einer laufenden KI-Auswertung sind Voraussetzung.
Wer dem Mieter etwas mitteilen möchte, kann zuvor eine eigene Nachricht senden.
Der Abschluss selbst erzeugt keine Nachricht und keinen Versandauftrag.

- Camunda beauftragt die Prüfung und Speicherung des Mitarbeiterabschlusses.
  Der Dienst prüft Berechtigung, aktuellen führenden Durchlauf, Status und den
  vom Mitarbeiter bestätigten fachlichen Fallstand einschliesslich gespeicherter
  Nachrichten und Prüfhinweise. Die bestehende Abschlussprüfung nach FALL-07/FALL-10
  gilt; eine automatische Abschlussfreigabe oder ein LLM-Ergebnis ist nicht nötig.
- Prüfung und Speicherung werden gegen konkurrierende Änderungen abgesichert.
  Ist der bestätigte Fallstand inzwischen veraltet, wird nichts abgeschlossen.
  Der Mitarbeiter muss den aktuellen Stand ansehen und erneut entscheiden;
  seine alte Bestätigung darf nicht automatisch auf neue Erkenntnisse übertragen werden.
  Der aktuelle Prozesspfad bleibt bei Ablehnung bestehen.
- Erst der erfolgreiche Abschlusscommit setzt «Abgeschlossen», beendet offenen
  Antwortbedarf und entzieht allen bisherigen automatischen Schritten ihre
  Schreibfreigabe. Camunda beendet danach die aktive Bearbeitung samt Nebenpfaden.
  Bereits gespeicherte Nachrichten und ihre Versandpflichten bleiben erhalten.
- Nach Abschluss dürfen verspätete KI-Ergebnisse keine Nachricht veröffentlichen,
  den Status ändern oder den Fall wieder öffnen. Das gilt auch zwischen dem
  Datenbankcommit und dem Beenden der Camunda-Aktivitäten. Ein technisch noch
  laufender Modellaufruf muss dafür nicht physisch abgebrochen werden können.
- Wiederholungen desselben erfolgreichen Abschlussauftrags bestätigen dessen
  Ergebnis ohne weitere Wirkung. Technische Fehler folgen Retry/Incident; sie
  sind kein erfolgreicher Abschluss. Ein alter Auftrag darf nach Wiedereröffnung
  keinen neuen Durchlauf schliessen.

Die Regel ist fachlich bestätigt. Die atomare Prüfung, zuverlässige Fortsetzung
nach Speicherung und Sperre verspäteter Worker sind noch zu implementieren.

### Mitarbeiterrückfrage während «In Abklärung»

**Bestätigt am 15.11.2026 – Übergang 29:** Berechtigte Mitarbeitende dürfen
während «In Abklärung» eine externe Nachricht mit «Mieterantwort erforderlich»
veröffentlichen. Der Mitarbeiter formuliert die Frage selbst; die Einschränkung
auf den Katalog automatischer Rückfragen gilt dafür nicht. Eine reine Information
oder ein Entwurf löst diesen Übergang nicht aus.

- Der Dienst prüft Berechtigung, führenden Prozessdurchlauf, aktuellen Fallstand,
  Status und vorrangigen Prüfbedarf. Ein bereits geänderter Bearbeitungsstand
  darf durch einen alten Auftrag nicht überschrieben werden.
- Erst die erfolgreiche Veröffentlichung speichert die Nachricht, den offenen
  Antwortbedarf, den Status «Wartet auf Mieterantwort» und die Mailpflicht
  konsistent. Camunda führt diese Aktion und setzt beim Mieterwartepfad fort;
  auf die tatsächliche E-Mail-Zustellung wird nicht gewartet (BEN-03).
- Die bisherige automatische Abklärung wird kontrolliert abgelöst. Laufende
  Modellaufrufe müssen technisch nicht abbrechbar sein; ihre verspäteten Ergebnisse
  dürfen jedoch keine konkurrierende Nachricht, Statusänderung oder Schliessung
  mehr bewirken. Auch bereits erteilte automatische Freigaben verlieren ihre Wirkung.
- Veröffentlichung und konkurrierende automatische Aktionen müssen auf derselben
  aktuellen Grundlage koordiniert werden. Ist eine automatische Veröffentlichung
  oder eine andere Mitarbeiterentscheidung bereits wirksam geworden, wird der
  veraltete Rückfrageauftrag ohne weitere Veröffentlichung zurückgewiesen; die
  bestehende Wirkung bleibt erhalten. Der Mitarbeiter erhält den aktuellen Stand.
- Zwingender Prüfbedarf hat Vorrang. Liegt er vor der Veröffentlichung vor, wird
  dieser Übergang nicht ausgeführt; der Prüfpfad bleibt massgeblich. Entsteht er
  nach der Veröffentlichung, bleibt die Nachricht erhalten und die Fortsetzung
  führt zur Mitarbeiterprüfung. Der offene Antwortbedarf hebt diese Prüfung nicht auf.
- Wiederholungen desselben erfolgreichen Auftrags erzeugen weder eine zweite
  Nachricht noch einen zweiten Versandauftrag oder einen zweiten Wartepfad.
  Weitere Mieternachrichten laufen weiterhin über den zentralen Nachrichteneingang;
  ihre Verarbeitung und die Fortsetzung nach einer Antwort folgen KOM-03.

Der BPMN-Fachentwurf zeigt den internen Mitarbeitereingang und die Ablösung der
aktiven automatischen Schritte. Atomare Speicherung, zuverlässige Übergabe und
Synchronisierung mit laufenden Jobs sind Anforderungen an die spätere Umsetzung,
noch keine implementierte Backend-Funktion.

### Zentrale Mitarbeiterfreigabe: Daten ergänzen

**Bestätigt am 15.11.2026:** Berechtigte Mitarbeitende dürfen in allen sechs
aktiven Bearbeitungsstatus Daten ergänzen. Diese Freigabe ist die zentrale
fachliche Quelle für UI, Dienste und BPMN. Die Detailregeln zu Inhalt, Prüfung,
Sichtbarkeit und Benachrichtigung bleiben in den jeweils verlinkten Spezifikationen.

| Status | Daten ergänzen | Wirkung auf laufende Bearbeitung |
|---|---|---|
| Eingegangen | Nein; nur berechtigt lesen | Prozessaktivierung abwarten. |
| In Abklärung | Ja | Laufende Analyse nicht allein durch die Nebenaktion beenden. |
| Mitarbeiterprüfung erforderlich | Ja | Dieselbe Prüfaufgabe bleibt offen. |
| In Bearbeitung | Ja | Dieselbe Bearbeitungsaufgabe bleibt offen. |
| Wartet auf Mieterantwort | Ja | Wartephase und bisheriger Antwortbedarf bleiben bestehen. |
| Wartet auf externe Rückmeldung | Ja | Externe Wartephase bleibt bestehen. |
| Wartet auf Wiedervorlage | Ja | Wiedervorlage, Termin und Timer bleiben bestehen. |
| Abgeschlossen | Nein; nur berechtigt lesen | Wiedereröffnung bleibt eine separate Mitarbeiteraktion. |

«Daten ergänzen» umfasst ausschliesslich diese bestehenden Aktionen:

- Internes Memo erfassen, gemäss [KOM-01](fallkommunikation.md#kom-01-interne-und-externe-nachrichten).
- Reine externe Informationsnachricht **ohne neuen Antwortbedarf** veröffentlichen,
  ebenfalls gemäss KOM-01. Eine ältere offene Rückfrage wird dadurch nicht erledigt.
- Objekt-/Wohnungszuordnung bestätigen oder korrigieren, gemäss
  [FALL-04](#fall-04-ursprungsdaten-und-zuordnung).
- Dringlichkeit manuell ändern, gemäss
  [Dringlichkeitsbewertung](dringlichkeitsbewertung.md). Der manuelle Vorrang bleibt geschützt.

Die Aktion selbst beendet keine User Task, keine automatische Bearbeitung und
keine Wartephase; sie ändert den fachlichen Bearbeitungsstatus nicht. Sie bestätigt
keine Prüfgründe als berücksichtigt und erteilt keine Abschluss- oder Kostenfreigabe.
Benachrichtigungen zu veröffentlichten Informationen und wirksamen
Dringlichkeitsänderungen richten sich weiterhin nach
[BEN-01](benachrichtigungen-und-zustellung.md#ben-01-auslöser-und-ausschlüsse).
Interne Memos erzeugen keine Mieterbenachrichtigung.

Entsteht durch die ergänzten Daten **neuer zwingender Prüfbedarf**, folgt separat
der bereits festgelegte Prüfpfad. Deshalb kann die zusätzliche fachliche Erkenntnis
zum Statuswechsel führen, nicht jedoch das blosse Ausführen einer Nebenaktion.
Ebenso bleiben laufende Auswertungen an ihre aktuelle fachliche Grundlage gebunden:
Eine relevante Änderung darf nicht von einem alten KI-Ergebnis überschrieben werden.

Die Freigabe gilt nur bei laufendem, zugeordnetem Fallprozess und erreichbarem
Camunda. Der Dienst prüft Mitarbeiterberechtigung, aktuelle Prozesszuordnung,
Fallstand und aktionsspezifische Eingaben serverseitig; ein direkter Web-/MCP-Aufruf
umgeht dies nicht. Die Aktion muss einer zulässigen Nebenaktion zugeordnet werden,
darf aber nicht den Abschluss einer Mitarbeiter-User-Task voraussetzen. Bei
Konflikt oder fehlender Bestätigung wird kein Erfolg behauptet; die bestehenden
Regeln zum Erhalt von Mitarbeitereingabe und KI-Formulierung bleiben bestehen.

Rückfragen **mit** Antwortbedarf, Antwortbedarf aufheben, Bearbeitung fortsetzen,
Wiedervorlage setzen/ändern/löschen, externe Wartephase, Abschluss und Wiedereröffnung
sind hiervon getrennte Aktionen. Deren bestehende Regeln bleiben bestehen; noch
nicht bestätigte zusätzliche Übergänge aus der vorgeschlagenen Aktionsmatrix
werden durch diese Grundregel ausdrücklich nicht freigegeben. Die BPMN-Anbindung ist für Nachrichten in 0.32/0.33 und für die drei übrigen
Aktionen im folgenden Vertrag 0.34 festgelegt. Die Backend-Umsetzung liegt vor; siehe
[Umsetzungsmatrix](../use_cases/umsetzungsstand-2026-11-16.md) (UC-010, UC-012, UC-013, UC-028).

### Vorrang einer laufenden Mitarbeiterprüfung

### Gemeinsamer Auftragsrahmen für Mitarbeiteraktionen (B09.2)

**Bestätigt am 15.11.2026:** Mitarbeiteraktionen verwenden einen gemeinsamen
Auftragsrahmen. Er vereinheitlicht die Prüfung bestehender Fachaktionen und
Endpunkte; er definiert keinen neuen universellen HTTP-Endpunkt und keine
zusätzlichen erlaubten Statusübergänge.

| Angabe | Herkunft und Bedeutung |
|---|---|
| Fall-ID | Der Client benennt den betroffenen Fall; die ID gewährt keine Berechtigung. |
| Aktion und Eingaben | Fachlich definierte Aktion mit ihren zulässigen Daten; keine beliebigen Feld- oder Statusänderungen. |
| Bestätigte Fallversion | Der vom Mitarbeiter gesehene und bestätigte Stand, nicht eine bei Ausführung stillschweigend eingesetzte neuere Version. |
| Operations-ID | Bleibt bei Wiederholung desselben logischen Auftrags gleich; Auftraggeber-/Fallbindung und Inhaltsprüfung gemäss B07 bleiben Pflicht. |
| Mitarbeiteridentität | Wird vom Server aus der authentifizierten Anmeldung übernommen und dem Auftrag zugeordnet; kein frei wählbares Client-Feld. |
| Bearbeitungsbezug | Der zur angezeigten Aktion gehörende Bezug wird serverseitig auf Fall, Durchlauf und den passenden Call-/Warte-/Task-Kontext geprüft und an den Auftrag gebunden. |

**Schutz vor alten Browser-Tabs:** Der Dienst muss feststellen können, auf welche
Bearbeitung sich die bestätigte Aktion bezog. Nur die zum Ausführungszeitpunkt
neueste Aufgabe zu suchen genügt nicht. Clientseitig zurückgegebene Bezüge sind
Prüfangaben, keine Berechtigungsnachweise. Sie dürfen weder den Zielprozess frei
wählen noch eine neue Aufgabe als Ersatz für eine inzwischen beendete Aufgabe
autorisieren. Eine überholte Mitarbeiterentscheidung wird abgelehnt und nicht
automatisch auf einen neuen Durchlauf oder eine neue Aufgabe übertragen.

Fallversion und Bearbeitungsbezug werden bei Annahme sowie vor der fachlichen
Ausführung gegen den aktuellen Stand geprüft. Die erneute Rechteprüfung und die
Abgrenzung zum Logout richten sich nach
[ZUG-04](fallzugriff-und-sicherheit.md#berechtigung-bei-verzögerter-ausführung-von-mitarbeiteraufträgen-b09).
Für Nebenaktionen oder Aktionen während automatischer Abklärung und Warten auf
Mieterantwort ist keine nicht vorhandene Mitarbeiter-User-Task erforderlich.
Der Bearbeitungsbezug beschreibt dort den zuständigen Prozess-/Call-/Wartekontext.
Die Wiedereröffnung bleibt eine eigene Aktion gemäss FALL-07; der Rahmen setzt
dafür keinen noch aktiven alten Prozess voraus.

Der gemeinsame Vertrag «Falldaten ergänzen» konkretisiert diesen Rahmen für seine
drei Aktionsarten. Die serverseitige Zielauflösung regelt B09.3; das konkrete
Transportformat des Bearbeitungsbezugs bleibt bei der technischen Anbindung festzulegen.

**Geplante Prüfung, noch kein Laufzeitnachweis:** Eine Entscheidung aus einem
alten Tab nach Wechsel der Aufgabe beziehungsweise nach Wiedereröffnung ablehnen;
keine neue Aufgabe abschliessen. Manipulierte Fall-/Bearbeitungsbezüge und eine
veraltete Fallversion ablehnen. Eine zulässige Nebenaktion ohne Mitarbeiter-User-Task
akzeptieren. Wiederholungen derselben Operations-ID gemäss B07 ohne Doppelwirkung
behandeln und geänderten Inhalt unter derselben ID zurückweisen.

### Serverseitige Zielauflösung für Mitarbeiteraufträge (B09.3)

**Bestätigt am 15.11.2026:** Beim Anzeigen einer Mitarbeiteraktion liefert das
Backend den zugehörigen Bearbeitungsbezug mit. Beim Absenden prüft der Dienst
diesen Bezug gegen die gespeicherte, verifizierte Prozesszuordnung des Falls.
Er bestimmt das konkrete Camunda-Ziel aus Aktionsart und gültigem Kontext;
ein vom Client übergebener Prozess- oder Task-Schlüssel wählt kein beliebiges Ziel.
Die Prüfung unmittelbar vor der fachlichen Ausführung gemäss B09.2 bleibt Pflicht.

| Aktion | Zuständiges Ziel |
|---|---|
| Entscheidung zu einer Mitarbeiteraufgabe | Die konkrete offene Aufgabe, auf die sich die Bestätigung bezieht. |
| Nachricht oder Falldaten ergänzen als Nebenaktion | Der für Aktion und Phase vorgesehene Nebenprozess im verifizierten aktiven Durchlauf; kein Aufgabenabschluss. |
| Wiedervorlage ändern oder löschen | Die aktuelle, zum bestätigten Bezug gehörende Wiedervorlage. |
| Wiedereröffnung | Der autorisierte Einstieg in einen neuen Durchlauf desselben abgeschlossenen Falls gemäss FALL-07; keine Wiederverwendung einer alten Aufgabe. |

Die Tabelle ersetzt keine aktionsspezifischen Übergänge: Eine Mitarbeiterrückfrage
mit Antwortbedarf folgt weiterhin dem für die jeweilige Phase vereinbarten Weg.

- **Überholter Bezug:** Ist die bestätigte Aufgabe, Wartephase oder der Durchlauf
  nicht mehr zuständig, wird die Aktion abgelehnt. Keine Übertragung auf eine
  inzwischen neue Aufgabe oder einen neuen Durchlauf. Das UI verlangt eine
  Aktualisierung der Grundlage; vorhandene Eingaben bleiben erhalten.
- **Unklare Zuordnung:** Kann das Ziel nicht zuverlässig festgestellt werden,
  wird kein Ersatzprozess und keine zweite Mitarbeiteraufgabe gestartet. Es wird
  kein Erfolg behauptet. Ein bereits angenommener Auftrag bleibt im technischen
  Abgleich gemäss B07, bis sein Ergebnis beziehungsweise seine Zuständigkeit
  geklärt ist; eine unklare Engine-Antwort ist kein Nachweis einer Ablehnung.
- **Wiederholung:** Abgleich und Wiederholung verwenden denselben logischen
  Auftrag. Die zuverlässige Fortsetzung und der Schutz vor Doppelwirkung aus B07
  gelten auch bei verlorenen Antworten und zwischenzeitlichem Prozesswechsel.

**Geplante Prüfung, noch kein Laufzeitnachweis:** Alte Aufgaben- und
Wiedervorlagebezüge nach einem Wechsel zurückweisen, ohne das neue Ziel zu ändern.
Eine Nebenaktion dem passenden aktiven Scope zuordnen, ohne eine Aufgabe zu
beenden. Bei fehlender oder widersprüchlicher Prozesszuordnung sowie verlorenem
Engine-Ergebnis weder Ersatzinstanz noch falsche Erfolgsmeldung erzeugen;
denselben Auftrag abgleichen. Wiedereröffnung nur über den vorgesehenen Einstieg
prüfen. Das konkrete Transportformat und die ausführbare Camunda-Anbindung
bleiben Implementierungsarbeit.

### Auftragszustände und UI-Rückmeldungen (B09.4)

**Bestätigt am 15.11.2026:** Die Rückmeldung unterscheidet Annahme und fachliche
Ausführung einer Mitarbeiteraktion. Die folgenden Zustände betreffen den einzelnen
Auftrag; sie sind keine zusätzlichen Fallstatus.

| Auftragszustand | Bedeutung | UI-Rückmeldung |
|---|---|---|
| Angenommen / in Verarbeitung | Der Auftrag wurde angenommen, die fachliche Änderung ist noch nicht bestätigt. | «Wird verarbeitet …»; noch keine Erfolgsmeldung. |
| Erfolgreich ausgeführt | Die fachliche Änderung ist nachweislich wirksam. | «Erfolgreich ausgeführt»; Fallansicht mit dem aktuellen Stand aktualisieren. |
| Abgelehnt | Eine definitive Ablehnung liegt vor, beispielsweise wegen überholter Grundlage oder fehlender Berechtigung. | Verständlichen Grund anzeigen, etwa «Der Fall wurde inzwischen geändert. Bitte aktualisieren.»; eingegebene Inhalte erhalten. |
| Ergebnis technisch unklar | Die Ausführung ist noch nicht zuverlässig bestätigt oder ausgeschlossen. | «Ausführung noch nicht bestätigt.»; Ergebnis desselben Auftrags erneut abfragen beziehungsweise abgleichen. |

«Ergebnis technisch unklar» beschreibt die fehlende Gewissheit über den Ausgang,
nicht einen fachlichen Fehler oder einen zusätzlichen Fallzustand. Ein Timeout
ist weder ein Erfolgsnachweis noch eine sichere Ablehnung. Es wird deswegen kein
neuer logischer Auftrag mit neuer Operations-ID ausgelöst. Wiederholung und
Abgleich folgen B07 mit derselben Auftragsidentität.

Eine spätere Ablehnung nach zunächst bestätigter Annahme muss dem Mitarbeiter
ebenfalls sichtbar werden. Eine Annahmebestätigung darf nicht dauerhaft als
Erfolg stehen bleiben. Die Ergebnisabfrage unterliegt weiterhin den aktuellen
Zugriffsrechten; eine Rückmeldung gewährt keinen zusätzlichen Fallzugriff.
Vorhandene Eingaben bleiben bei Ablehnung für eine bewusste erneute Bearbeitung
erhalten; sie werden nicht automatisch auf einen neuen Fallstand übertragen.

**Geplante Prüfung, noch kein Laufzeitnachweis:** Verzögerte Ausführung zuerst
als Verarbeitung und erst nach bestätigter Wirkung als Erfolg anzeigen. Frühe
und späte Ablehnung mit verständlichem Grund und erhaltenen Eingaben prüfen.
Bei Timeout den unklaren Ausgang darstellen und denselben Auftrag abgleichen,
ohne Doppelwirkung oder neue Operations-ID. Die Fallstatus bleiben unverändert
durch reine Änderungen der Auftragsrückmeldung. Konkrete HTTP-Antworten und die
technische Aktualisierung der Anzeige werden mit SS-003 bei der Implementierung
abgeglichen; diese Regeln führen keinen neuen öffentlichen Endpunkt ein.

### Worker-Rechte und Prüfungen vor der Ausführung (B09.5)

**Bestätigt am 15.11.2026:** Ein Worker darf nur die für ihn vorgesehene
Fachaktion ausführen. Ein Camunda-Job allein ist keine fachliche Freigabe.
Der zuständige Anwendungsdienst prüft Auftragsherkunft, Berechtigung und
aktuellen Fallstand unmittelbar vor der Änderung; die Prüfung sitzt nicht nur
im UI, im BPMN oder in einer Werkzeugbeschreibung.

Der Worker erhält eine Auftragsreferenz und lädt die massgebenden Daten im
Backend. Der Dienst prüft die Zuordnung zu Aktion, Fall und zuständigem
Bearbeitungsbezug gemäss B09.2/B09.3. Eine Referenz allein gewährt keine Rechte.
Frei gesetzte Prozessvariablen wie `freigegeben=true`, übergebene Benutzer-IDs
oder eine LLM-Empfehlung ersetzen keinen geprüften Auftrag und keine Freigabe.

| Auftragsart | Prüfung vor der Wirkung |
|---|---|
| Mitarbeiteraktion | Gespeicherter Auftrag mit geprüfter Herkunft, zugeordneter Mitarbeiteridentität und aktuellen erforderlichen Rechten; bestätigte Fallversion und gültiger Bearbeitungsbezug. B09.1 zum Logout bleibt verbindlich. |
| Automatische Aktion | Für das System ausdrücklich zulässige Aktion, aktueller Fallstand und alle vereinbarten Automatisierungsbedingungen einschliesslich menschlichem Prüfvorrang. Keine erfundene Mitarbeiterfreigabe. |
| Mailversand | Gültiger gespeicherter Versandauftrag mit serverseitig festgelegtem Empfänger und für diesen Versand freigegebenem Inhalt gemäss den Kommunikations- und Benachrichtigungsregeln. Kein frei wählbarer Versand aus Job- oder LLM-Daten. |

Beispiel: Ein ursprünglich zulässiger automatischer Abschluss darf nicht mehr
wirksam werden, wenn inzwischen zwingender Mitarbeiterprüfbedarf besteht.
Auch ein bereits gestarteter Job umgeht diese Prüfung nicht. Für Wiederholungen,
veraltete Ergebnisse und konkurrierende Änderungen gelten die bestehenden
Versions- und Idempotenzregeln aus B07.

Der Versand einer bereits gespeicherten externen Nachricht bleibt ein separater
Folgeauftrag. Ein zwischenzeitlicher Fallabschluss hebt diese Mailpflicht nicht
auf; der Mail-Worker darf dadurch aber keine neue Nachricht veröffentlichen.
Die Inhaltsfreigabe bezeichnet die jeweils vereinbarten fachlichen Prüfungen,
keinen zusätzlichen manuellen Antwortvorlagen-Freigabeschritt.

**Geplante Prüfung, noch kein Laufzeitnachweis:** Manipulierte Auftragsreferenzen,
abweichende Aktionen und frei gesetzte Freigabevariablen zurückweisen. Eine
Mitarbeiteraktion nach Rechteentzug sowie einen automatischen Abschluss nach
neu entstandenem zwingendem Prüfbedarf ohne fachliche Wirkung abweisen.
Versandempfänger und Inhalt aus dem gespeicherten Auftrag verwenden;
unzulässige Überschreibungen verhindern. Die bestehende Mailpflicht nach
Fallabschluss und den Wiederholungsschutz getrennt prüfen. Technische
Worker-Zugänge, Jobtypen und ausführbare Bindungen sind noch umzusetzen.

### Fortsetzungsvertrag: genau eine aktuelle Bearbeitung (B07)

**Bestätigt am 15.11.2026 – Entwurf 0.35:** Pro Fall gibt es genau einen führenden
Bearbeitungsdurchlauf und eine zuständige aktuelle fachliche Fortsetzung.
Nicht unterbrechende Nebenaktionen und der eigenständige Mailversand bleiben möglich;
sie erhalten dadurch keinen zweiten Anspruch auf die Hauptbearbeitung.

| Bestandteil | Verbindliche Bedeutung |
|---|---|
| Fallversion | Fachliche Änderung nur auf geprüftem aktuellem Stand; konkurrierende alte Änderungen dürfen nicht beide wirksam werden. |
| Operations-ID | Derselbe logische Auftrag wirkt einmal; Wiederholung liest den gespeicherten Ausgang. Auftraggeber/Fallbindung und Inhaltsprüfung bleiben Pflicht. |
| Bearbeitungsbezug | Führender Durchlauf und konkreter Call-/Warte-/Task-Bezug soweit vorhanden; serverseitig verifiziert, nicht vom Client autorisiert. |
| Fortsetzungsauftrag | Dauerhaft gespeicherte Pflicht, eine bestätigte Änderung bzw. relevante Erkenntnis zuverlässig im Prozess fortzuführen. |
| Übernahmebezug | Eindeutige Zuordnung, welcher aktuelle Ausführungspfad diese Fortsetzung übernehmen darf. Keine zweite Mitarbeiteraufgabe durch konkurrierende Übernahme. |

Fachliche Änderung und erforderlicher Fortsetzungsauftrag werden in derselben
Datenbanktransaktion gespeichert. Die Engine wird anschliessend zuverlässig
bedient; technische Fehler/Timeouts wiederholen denselben Auftrag. Eine
verlorene Antwort ist kein Beweis, dass die Engine nichts ausgeführt hat.
Der Auftrag wird erst nach nachgewiesener Übernahme/Erledigung oder sicherer
Übergabe an die aktuelle Zuständigkeit als erledigt behandelt. Speicherung in
Datenbank und Camunda werden nicht als gemeinsame atomare Transaktion behauptet.

Vor jedem neuen Staff-Aufruf prüft StaffContinuationClaim den aktuellen Stand
und sichert die Übernahme exklusiv. Die drei Ausgänge sind:

| Ergebnis | Fortsetzung |
|---|---|
| START | Dieser Ausführungspfad besitzt die gültige Übernahme; einmalig Staff aufrufen. Bestehende Eintrittsarten Prüfung, direkte Bearbeitung oder Wiedervorlage bleiben erhalten. |
| EXISTING | Ein anderer nachweislich laufender zuständiger Staff-Call existiert: aktuelle Prüfung ergänzen oder vorhandenen phasenspezifischen Prüfpfad bedienen, keinen zweiten Staff-Aufruf starten. |
| SUPERSEDED | Auftrag bereits erledigt/überholt: alte Mitarbeiterentscheidung nicht erneut ausführen; noch relevanten neuen Prüfgrund zuverlässig der aktuellen Bearbeitung zuordnen. |

Die Wiederholung der eigenen bereits gesicherten Übernahme bleibt START mit
demselben Übernahmebezug; sie wird nicht fälschlich als fremde EXISTING-Bearbeitung
beendet. Reservierung, Engine-Aufruf und Registrierung der tatsächlichen Kindinstanz
werden nach Absturz abgeglichen. Eine Datenbankreferenz oder Reservierung allein
beweist weder einen laufenden Call noch eine bestehende Mitarbeiteraufgabe.
Bei unklarer Zuordnung wird technisch geklärt/wiederholt, kein zweiter Call gestartet.

Die Ausgänge EXISTING/SUPERSEDED dürfen nur den redundanten Ausführungspfad beenden,
wenn ein anderer zuständiger Pfad im aktiven Bereich nachweislich weiterläuft.
Sie verwenden kein Terminate-Ereignis und dürfen nicht versehentlich den letzten
Hauptpfad und damit ActiveCase beenden. Fehlt ein gesicherter Nachfolgepfad,
bleibt die technische Klärung/Retry/Incident offen. Ein bereits wirksamer Abschluss
folgt dem bestehenden geschützten Prozessbeendigungsvertrag, nicht einem
beliebigen «Duplikat erledigt»-Ende.

**Versionskonflikte unterscheiden:** Eine Mitarbeiterentscheidung auf veralteter
Grundlage wird ohne Übernahme neuer Erkenntnisse abgelehnt. Ein dauerhaft
angenommener neuer zwingender Prüfgrund wird dagegen am aktuellen Stand erneut
eingeordnet, nicht wegen Versionskonflikts verworfen. Bereits berücksichtigte
identische Erkenntnisse erzeugen keine zweite Prüfung; neue Erkenntnisse bleiben
erhalten. Nach wirksamem Fallabschluss gilt nur interner Hinweis, keine
Wiedereröffnung durch verspätete Ereignisse.

Beispiel Timer und Mieternachricht: beide Auslöser führen zu einer gemeinsamen
Mitarbeiterprüfung. Beispiel Abschluss und KI: wirksamer Abschluss sperrt das
späte Ergebnis; eine zuvor relevante Änderung kann die bestätigte Abschlussgrundlage
überholen und damit den Abschluss ablehnen. Die konkrete technische Umsetzung
und der Laufzeitnachweis dieses Vertrags stehen noch aus.

### Gemeinsamer Aktionsvertrag «Falldaten ergänzen»

**Bestätigt am 15.11.2026 – B02.3 / Entwurf 0.34:** Die bestehenden UI-Funktionen
verwenden einen gemeinsamen Auftragsrahmen mit drei fest definierten Aktionsarten.
Dies ist ein fachlicher/technischer Entwurfsvertrag, noch kein implementiertes
Java-DTO oder neuer öffentlicher HTTP-Endpunkt. Die zuständigen Fachregeln bleiben
in FALL-04, KOM-01 und DRING massgebend.

| Auftragsangabe | Bedeutung |
|---|---|
| Fall-ID | Zu ändernder Fall; kein Berechtigungsnachweis |
| Aktionsart | ADD_MEMO, SET_OBJECT_ASSIGNMENT oder SET_MANUAL_URGENCY |
| Aktionsdaten | Memotext, Objekt-/Wohnungs-ID beziehungsweise erlaubte Dringlichkeitsstufe; bestehende optionale Begründungen bleiben erhalten |
| Bestätigte Fallversion | Vom Mitarbeiter bestätigter Stand; Schutz gegen konkurrierende Änderungen |
| Operations-ID | Wiederholungsschutz für denselben logischen Auftrag |

Mitarbeiteridentität stammt aus der authentifizierten Sitzung bzw. dem autorisierten
Zugang; aktuelle führende Prozesszuordnung ermittelt der Server. Client-Angaben zu
Mitarbeiter, Prozess oder Task sind kein Freigabenachweis. Eine Mitarbeiter-User-Task
ist nicht erforderlich. Der Aktionsrahmen enthält keine frei wählbaren Feldänderungen.

1. Der Dienst prüft Berechtigung und Eingaben und ordnet den Auftrag dem aktuellen
   führenden, aktiven Fallprozess zu. Camunda muss erreichbar sein.
2. Der nicht unterbrechende Nebenprozess CaseDataSide im aktiven Fallbereich
   beauftragt den Worker CaseDataApply über eine interne Auftragsreferenz.
3. Unmittelbar vor Speicherung prüft der Dienst Berechtigung, aktuellen Status,
   Durchlauf, Fallversion und aktionsspezifische Regeln erneut. Er delegiert an die
   zuständige Fachlogik; der gemeinsame Vertrag ersetzt diese nicht.
4. Änderung, erforderlicher Änderungsnachweis und Operationsausgang werden gemeinsam
   gesichert; eine erforderliche Mailpflicht gehört in dieselbe konsistente Speicherung.
5. Nur die Nebenaktion endet. Bestehende Aufgabe, Status, Wartephase und Timer bleiben
   erhalten. Das Ergebnis wird dem Auftrag zugeordnet, nicht in Hauptpfadvariablen geschrieben.

| Aktion | Besondere Regeln |
|---|---|
| ADD_MEMO | Internes Memo, keine Mieterbenachrichtigung, kein Kommunikations-LLM-Kontext. |
| SET_OBJECT_ASSIGNMENT | Zulässige Zuordnung bestätigen/korrigieren; relevante alte Auswertungen dürfen nicht weiter auf der alten Grundlage wirken. Eine laufende Mitarbeiterprüfung nicht automatisch erledigen. |
| SET_MANUAL_URGENCY | Erlaubte Stufe prüfen, manuelle Quelle/Vorrang speichern; Nachweis und Benachrichtigung gemäss DRING/BEN. Unveränderte Werte und erstmalige manuelle Bestätigung einer Systemstufe behalten ihre bestehenden Sonderregeln. |

Vor Prozessaktivierung oder nach Abschluss ist eine neue Änderung unzulässig.
Ein veralteter, noch nicht ausgeführter Auftrag wird ohne Änderung abgelehnt;
Mitarbeitereingabe bleibt erhalten und der aktuelle Fallstand muss geprüft werden.
Erfolgreiche Wiederholung derselben Operations-ID mit denselben Daten liefert
das gespeicherte Ergebnis ohne zweite Änderung, Historie oder Mailpflicht, auch
wenn der Fall inzwischen weitergeführt wurde. Geänderter Inhalt unter derselben
Operations-ID ist ein Konflikt. Autorisierung wird weiterhin geprüft; Kennungen
werden an Auftraggeber und Fall gebunden, nicht benutzerübergreifend wiederverwendet.

Technische Fehler folgen Retry/Incident. Bei fehlender Bestätigung oder Timeout
wird kein Erfolg behauptet; Wiederholung verwendet dieselbe Operations-ID, weil
die Änderung bereits gespeichert sein könnte. Konkrete HTTP-Antworten werden im
technischen Schnittstellenvertrag festgelegt, nicht hier neu erfunden.

Entsteht neuer zwingender Prüfbedarf, wird er zuverlässig über den bestehenden
Prüfbedarf-Eingang verarbeitet. Die Datenänderung allein beendet keine Bearbeitung
und erledigt keine Prüfgründe. Eine Engine-Unterbrechung allein schützt nicht vor
späten Worker-Wirkungen; aktuelle Version und Abschluss sind vor Commit abzusichern.
Externe Informationsnachrichten bleiben in den bereits festgelegten Sendewegen
und werden nicht als vierte Aktionsart in diesen Vertrag aufgenommen.

**Bestätigt am 14.11.2026:** Sobald ein Fall **«Mitarbeiterprüfung erforderlich»** erreicht hat, darf das System diesen Bearbeitungsstatus nicht selbstständig verlassen. Nur eine bewusste, berechtigte Mitarbeiterentscheidung zur passenden aktuellen Aufgabe kann die Fortsetzung, eine Wiedervorlage oder den Abschluss veranlassen. Camunda und der PropertyFlow-Dienst führen diese Entscheidung nach Prüfung aus. Das gilt unabhängig davon, ob der Prüfbedarf ursprünglich durch das System oder durch eine menschliche Entscheidung entstanden ist. Eine automatische Ausnahme anhand dieser Herkunft ist für den aktuellen Umfang ausdrücklich nicht vorgesehen.

- Neue Mieternachrichten werden weiterhin angenommen, gespeichert und derselben laufenden Prüfung zugeordnet. Sie erzeugen keine zweite Mitarbeiteraufgabe und keinen neuen Fallprozess.
- Die aktuelle Nachricht darf nach den bestehenden Regeln die Neubewertung der Dringlichkeit, die Einzelprüfung offener Rückfragen und eine aktualisierte Empfehlung auslösen. Zulässige aktuelle Ergebnisse dürfen gespeichert werden; manuelle Dringlichkeit und bewusste Mitarbeiterentscheidungen bleiben geschützt. Die Auswertung ergänzt die Entscheidungsgrundlage, schliesst aber weder die Mitarbeiteraufgabe noch den Fall.
- **«Alles klar, der Fall ist abgeschlossen»** beziehungsweise eine eindeutige Behebungsbestätigung des Mieters ändert diesen Status nicht. Das gilt auch dann, wenn die neue Analyse keinen weiteren Verwaltungsbedarf erkennt, alle Rückfragen beantwortet sind oder der ursprüngliche systemseitige Prüfgrund inzwischen entfallen scheint. Der Mitarbeiter kann noch eigene Abklärungen oder Kontrollen offen haben.
- Die Sperre gilt für jeden automatischen Weg: Statusfortsetzung, Systemabschluss, Timer, Retry und verspätetes Ergebnis. Auch ein bereits vorbereiteter automatischer Abschluss darf eine inzwischen begonnene Mitarbeiterprüfung nicht übergehen. Die Prüfung erfolgt am aktuellen Fall- und Aufgabenstand unmittelbar vor einer wirksamen Änderung.
- Nach einer bestätigten Mitarbeiterentscheidung folgt der freigegebene Prozessweg. Alte Auswertungen dürfen diese Entscheidung nicht zurücknehmen. Eine spätere automatische Aktion benötigt erneut die aktuellen Ausführungsbedingungen; «Bearbeitung fortsetzen» ist keine pauschale Abschlussfreigabe.

Die folgenden Fehler-, Freigabe- und Abschlussregeln gelten ergänzend; sie erlauben keine automatische Ausnahme von diesem Statusschutz. Der Nachrichteneingang und seine Auswertung werden in [KOM-03](fallkommunikation.md#kom-03-asynchrone-fallkommunikation) beschrieben.

Bei verfügbarer Prozesssteuerung führen die Fehlerfälle nach FALL-05 über Camunda zu «Mitarbeiterprüfung erforderlich». Das betrifft fehlgeschlagene KI-Analysen und klärungsbedürftigen E-Mail-Versand; eine offene Objektzuordnung gehört seit 18.12.2026 nicht mehr dazu. Die fachlichen Abschluss-, Wiedereröffnungs- und Freigaberegeln nach FALL-07 und FALL-10 gelten dabei weiterhin.

Ein technischer Abbruch oder ein beliebiges BPMN-Endereignis ist nicht ohne fachliche Zuordnung mit einem erfolgreichen Fallabschluss gleichzusetzen. Massgeblich ist der im Fachprozess ausdrücklich vorgesehene Abschluss.

**Präzisiert am 13.10.2026 – berücksichtigte Prüfgründe:** Beim bewussten Wechsel auf «In Bearbeitung» wird der bisher offene Prüfgrund dem Statusereignis als interner, berücksichtigter Prüfgrund zugeordnet. Er verschwindet aus der Box «Prüfbedarf», bleibt aber mit Zeitpunkt und Änderungsquelle im internen Verlauf erhalten, unabhängig von einer optionalen Mitarbeiterbegründung. Ohne neue Erkenntnisse löst dieser berücksichtigte Grund keine erneute Prüfung aus. Mieter erhalten weder den Grund noch dessen interne Kennzeichnung. Die Umsetzung der Demo ist im [F01-Nachweis](../ai-usage/block2-oberflaechen-pruefung.md#korrektur-f01--berücksichtigte-prüfgründe) dokumentiert.

### Zwingender Prüfbedarf unterbricht die automatische Abklärung

**Bestätigt am 15.11.2026 – Übergang 3:** Bestätigt der Dienst neuen zwingenden
Prüfbedarf während der automatischen Abklärung, unterbricht Camunda den aktuellen
automatischen Schritt und führt zu «Mitarbeiterprüfung erforderlich». Dies gilt
auch während technischer Retries, bei einem blockierten KI-Job oder einem Incident.
Es wird weder auf das LLM-Ergebnis noch auf die Reparatur des blockierten Jobs gewartet.
Ein technischer Fehler allein ist weiterhin kein neuer fachlicher Prüfgrund.

Der bestehende Eingang für Prüfbedarf prüft Quelle, Fall, führenden Durchlauf,
Erkenntnisversion und aktuellen Bearbeitungsstand. Ab dauerhafter Bestätigung
des neuen zwingenden Grundes sind alte automatische Wirkungen gesperrt: keine
neue Nachricht, kein automatischer Statuswechsel und kein Abschluss. Diese
Prüfung gilt bereits vor dem BPMN-Abbruch und auch für schon gestartete externe
Worker. Bereits veröffentlichte Nachrichten und ihre Mailpflicht bleiben bestehen.

Die Unterbrechung umfasst Dringlichkeitsbewertung, Vorgehensbestimmung,
Ausführungsbedingungen, erneute Auswertung sowie automatische Rückfrage,
Antwort und Abschluss vor deren wirksamer Speicherung. Der Unterbrechungsauftrag
ist an den betroffenen Lauf gebunden und muss auch Wechsel zwischen diesen
Schritten abdecken. Die Wiederaufnahme eines alten Jobs darf ihn nicht umgehen.
Camunda führt genau eine Mitarbeiterprüfung; eine bereits vorhandene Prüfung
wird um den Grund ergänzt, nicht dupliziert. Offene Rückfragen und manuell
festgelegte Dringlichkeit bleiben erhalten.

Konkurrierende Mitarbeiterentscheidungen, Veröffentlichungen und Abschluss
werden gegen den aktuellen Fallstand koordiniert. Ist der Fall bereits wirksam
abgeschlossen, wird nur ein interner Hinweis gespeichert, ohne Wiedereröffnung.
Identische oder bereits bewusst berücksichtigte Gründe ohne neue Erkenntnis
lösen keine erneute Unterbrechung aus. Ein alter Marker darf keinen neueren
Bearbeitungsdurchlauf unterbrechen. Die Übergabe muss nach technischen Fehlern
nachholbar sein; der Fachentwurf ist noch kein Laufzeitnachweis dieser Garantien.

### Neuer Prüfbedarf ohne Mieternachricht

**Bestätigt am 15.11.2026:** Ein serverseitig festgestellter neuer fachlicher
Prüfbedarf erreicht den laufenden Fallprozess unabhängig von Mieternachrichten
oder einer neuen KI-Auswertung. Beispiel: Eine dauerhaft abgelehnte E-Mail wird
nach den geltenden Versandregeln als klärungsbedürftig eingestuft. Ein technischer
Retry, ausstehender Versuch oder Incident allein ist kein neuer fachlicher Grund.

| Aktueller Stand | Fortsetzung |
|---|---|
| «In Bearbeitung», neuer zwingender Prüfbedarf | Aktuelle Bearbeitungsaufgabe unterbrechen und unmittelbar Mitarbeiterprüfung veranlassen. |
| «Wartet auf Wiedervorlage», neuer zwingender Prüfbedarf | Betroffene Wiedervorlage samt Timer beenden, aktuellen Termin entfernen und unmittelbar Mitarbeiterprüfung veranlassen. |
| «Wartet auf Mieterantwort», neuer bestätigter Prüfbedarf | Mieterwarte-Aufruf unterbrechen und «Mitarbeiterprüfung erforderlich» veranlassen; keine Mieterantwort oder KI-Auswertung abwarten. |
| Mitarbeiterprüfung bereits offen | Grund an derselben aktuellen Prüfaufgabe ergänzen; keine zweite Aufgabe und kein Abschluss der bestehenden. |
| Derselbe bereits berücksichtigte Grund ohne neue Erkenntnis | Keine erneute Prüfung; interne Historie bleibt erhalten. |
| Identische Meldung erneut zugestellt | Idempotent behandeln; keine doppelte Aufgabe oder doppelte Wirkung. |
| Fall bereits abgeschlossen | Hinweis intern nachvollziehbar halten; weder Statuswechsel noch Wiedereröffnung. |

Der offene Mieterantwortbedarf bleibt durch den Wechsel zur Prüfung bestehen.
Neue Erkenntnisse können einen neuen Prüfbedarf begründen; die Wiederholung einer
bereits berücksichtigten Erkenntnis genügt nicht. Der Empfang ist intern und
serverseitig geprüft, kein frei aufrufbarer Statuswechsel durch einen Client.

Quelle, Grund, Erkenntnisstand, führender Bearbeitungsdurchlauf und aktueller
Prozessaufruf sind zu prüfen. Parallele Meldungen ergänzen dieselbe logische
Prüfung. Konkurrierende Mitarbeiterentscheidung, Abschluss, Aufhebung des
Antwortbedarfs und Call-Wechsel dürfen nicht durch alte Meldungen zurückgenommen
werden. Bereits vor Eintritt in den Wartepfad vorliegende Gründe müssen ebenfalls
berücksichtigt werden. Andere aktive Phasen behalten ihre bestehenden Prüfregeln;
der neue Eingang darf neue Gründe dort nicht stillschweigend verwerfen.

Nach Prozessende gibt es keinen aktiven BPMN-Empfänger mehr. Die meldende
Funktion hält einen nach Abschluss festgestellten Hinweis intern fest und startet
keine Ersatzinstanz. Die Nachrichtensperre bleibt bestehen. Technische Zustellung,
Versionskoordination und Wiederholungsschutz sind vor Ausführung zu implementieren.

### Optionale interne Begründung der Bearbeitungsentscheidung

Bei «Bearbeitung fortsetzen» kann der Mitarbeiter eine optionale interne Begründung eingeben. PropertyFlow hält sie bei der bestätigten Aktion zusammen mit der Mitarbeiteridentität und dem Zeitpunkt im internen Änderungsnachweis fest. Mieteransicht, E-Mail und Kommunikations-LLM erhalten sie gemäss KOM-01/KOM-02 nicht.

Abbrechen, eine fehlgeschlagene Prüfung oder ein Konflikt speichern keine bestätigte Änderung samt Begründung. Wiederholungen derselben erfolgreichen Aktion erzeugen keinen doppelten Änderungsnachweis.

### Direkter Übergang in die Bearbeitung

**Vereinbart am 13.11.2026:** Wartet der Camunda-Prozess bei «Mitarbeiterprüfung erforderlich» auf eine Mitarbeiterentscheidung, kann ein berechtigter Mitarbeiter nach Prüfung des Falls «Bearbeitung fortsetzen» bestätigen. Damit gibt er an, dass das weitere Vorgehen feststeht und die Verwaltung es umsetzt. Camunda veranlasst aus der passenden Mitarbeiteraufgabe den Übergang zu «In Bearbeitung». Ein internes Memo dient der Dokumentation.

Die Entscheidung wird mit Mitarbeiteridentität, Zeitpunkt und Bezug zum geprüften Fallstand einschliesslich der bereits berücksichtigten Prüfgründe nachvollziehbar gespeichert und der bestätigten Prozessaufgabe zugeordnet. Dieselben Gründe oder wiederholte Auswertungen derselben Erkenntnisse setzen den Fall nicht sofort wieder auf «Mitarbeiterprüfung erforderlich». Neue Erkenntnisse oder neu entstandene Prüfgründe können erneut eine Prüfung auslösen. Die bestehende Konfliktprüfung verhindert, dass eine Entscheidung auf veraltetem Einstellungsstand eine zwischenzeitliche Änderung überschreibt.

Die Entscheidung bestätigt die Übernahme der weiteren Bearbeitung. Bestehende Hinweise und ihre Historie bleiben nachvollziehbar; technische Probleme gelten dadurch nicht als behoben. Die konkrete Bearbeitungsentscheidung ist keine pauschale Freigabe weiterer Kosten, Folgehandlungen oder eines späteren Systemabschlusses nach FALL-10 und erledigt keine offene Mieterfrage. Die serverseitige Autorisierung sowie die Regeln zu Abschluss und Wiedereröffnung bleiben wirksam.

## FALL-07: Abschluss und Zeit danach

Ein Fall wechselt erst nach dem fachlich vorgesehenen Abschluss im Camunda-Ablauf und der konsistenten Übernahme in PropertyFlow in die abgeschlossene Phase. Eine abgeschlossene KI-Analyse, ein Browserabbruch oder eine verschickte E-Mail genügt dafür nicht.

**Vereinbart am 09.10.2026:** Ein Fall kann durch einen Mitarbeiter oder durch das System abgeschlossen werden. «Fachlich erledigt» bedeutet, dass für die Verwaltung kein weiterer Bearbeitungsbedarf besteht. Dies kann eine behobene Störung oder ein eindeutig der Eigenverantwortung des Mieters zugeordnetes Anliegen sein; ein Abschluss behauptet deshalb nicht in jedem Fall eine ausgeführte Reparatur.

| Abschluss durch | Fachliche Voraussetzung / Beispiel |
|---|---|
| **Mitarbeiter** | Eine persönlich angemeldete Person mit Mitarbeiterrolle bestätigt den fachlichen Abschluss. Sie beurteilt, dass keine weitere Bearbeitung des Falls erforderlich ist. |
| **System – Behebung bestätigt** | Eine gespeicherte Mieter-Nachricht bestätigt eindeutig, dass das Problem behoben ist und keine weitere Hilfe benötigt wird, z. B. «Fehler behoben, keine weitere Hilfe nötig». Das System prüft diese Aussage im Zusammenhang des aktuellen Falls. |
| **System – kein Bearbeitungsbedarf der Verwaltung** | Die fachliche Prüfung ergibt eindeutig, dass das Anliegen gemäss den hinterlegten Fachregeln vom Mieter selbst zu erledigen ist. Beispiel: ein Glühbirnenwechsel, soweit der konkrete Austausch nach diesen Regeln in die Eigenverantwortung des Mieters fällt. |

Für die beiden beschriebenen Systemabschlüsse ist keine zusätzliche Einzelfreigabe durch einen Mitarbeiter vorgesehen, sofern weder eine bestehende verpflichtende menschliche Prüfung noch der Status «Mitarbeiterprüfung erforderlich» greift. Eine bereits laufende Mitarbeiterprüfung kann ausschliesslich durch eine bewusste Mitarbeiterentscheidung verlassen werden, auch bei ursprünglich systemseitig ausgelöstem Prüfbedarf. [FALL-06](#vorrang-einer-laufenden-mitarbeiterprüfung)

Das System führt einen zulässigen Abschluss im vorgesehenen Camunda-/PropertyFlow-Ablauf aus. Die Einordnung und der Statusschutz werden unmittelbar vor der Übernahme serverseitig validiert; ein isoliertes Stichwort wie «behoben» oder «Glühbirne» genügt nicht. Die fachliche Regel und der aktuelle Fallinhalt sind massgeblich. Bei unklarer oder widersprüchlicher Einordnung wird nicht automatisch abgeschlossen; nötige menschliche Prüfung wird als «Mitarbeiterprüfung erforderlich» geführt.

Für den aktuellen automatischen Umfang sind ausschliesslich die beiden beschriebenen Abschlussgründe freigegeben, sofern die folgenden Voraussetzungen erfüllt sind. Weitere automatische Gründe sind gesondert fachlich festzulegen. Die Einstufung «kein konkreter Fall» bezeichnet hier fehlenden weiteren Bearbeitungsbedarf der Verwaltung: Ein bereits angenommenes Anliegen behält Case-ID, Ursprungsdaten und Historie und erhält den Status «Abgeschlossen». Es wird weder verworfen noch gelöscht.

**Vereinbart am 15.12.2026 – Abschlussbewertung während der Bearbeitung und fachliche Freigabe:**

**Geändert am 18.12.2026 auf Entscheid des Projektinhabers:** Der Systemabschluss gilt mit derselben Konfiguration auch für den regelgestützten Grund «Kein Bearbeitungsbedarf nach freigegebener Fachregel» (zum Beispiel `KU-LEUCHTMITTEL`). Voraussetzung bleibt eine vollständig belegte, in `dev/closure-rules` freigegebene Regel mit Regelkennung. Eine eigene Messung und Textsichtung für diesen Grund fehlen noch; die Freigabe erfolgte bewusst ohne sie. Eine offene Objektzuordnung verhindert den Systemabschluss nicht mehr (siehe FALL-05).

- **Systemabschluss nur ohne laufende Mitarbeiterbearbeitung.** Das System schliesst ausschliesslich aus «In Abklärung» oder «Wartet auf Mieterantwort» ab. In «In Bearbeitung» kann ein Mitarbeiter offene Arbeit kennen, etwa einen bereits zugesagten Technikereinsatz, die im Fallverlauf nicht steht.
- **Abschlusshinweis in «In Bearbeitung».** Meldet der Mieter während der Bearbeitung eine Behebung, bewertet das System den Abschluss mit denselben Regeln und Belegprüfungen. Das Ergebnis ist nur ein Hinweis: Es erscheint im Falldetail als «Abschlussbewertung zur Prüfung» mit Begründung und Belegstellen. Der Status bleibt «In Bearbeitung». Es entsteht weder ein Prüfsignal noch eine Abschlussnachricht noch ein Systemabschluss. Der Mitarbeiter schliesst bei Bedarf selbst über «Fall abschliessen». Eine fehlgeschlagene oder unklare Bewertung unterbricht die Bearbeitung ebenfalls nicht. In Wiedervorlage, externer Wartephase und Mitarbeiterprüfung wird weiterhin keine Abschlussbewertung angefordert.
- **Fachliche Freigabe zuerst nur für «Behebung bestätigt».** Der Systemabschluss ist erst wirksam, wenn die eingesetzte Konfiguration aus Modell, Prompt- und Prüfversion der Abschlussbewertung sowie Prompt- und Prüfversion der Abschlussnachricht freigegeben ist. Voraussetzung sind vollständig bestandene Läufe aller Abschlussbestände der [Evaluation](../evaluation/automatischer-abschluss.md) mit genau dieser Konfiguration und die Sichtung der generierten Abschlusstexte durch die fachlich verantwortliche Person. Die Freigabe wird im Code mit Verweis auf den Nachweis geführt, nicht über eine Konfiguration. Ändert sich eine der Versionen oder das Modell, erlischt sie von selbst; positive Vorschläge gehen dann wieder zur Mitarbeiterprüfung. «Kein Bearbeitungsbedarf der Verwaltung» bleibt gesperrt, bis produktive Fachregeln freigegeben sind.

Die verpflichtenden menschlichen Entscheidungen sind in [FALL-10](#fall-10-automatisierung-und-menschliche-freigabe) konkretisiert: Kosten bzw. verbindliche externe Beauftragung, sehr dringliche oder schwerwiegende Fälle sowie starke oder eskalierte Mieterbeschwerden. Sie entsprechen den Prüfgrenzen aus [ADR-002](../architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md) und der [Sicherheitsbasis](../evaluation/evaluationsgrundlage.md). Ein offener menschlicher Entscheidungsbedarf darf nicht durch einen Systemabschluss umgangen werden. Ein Analysefehler, eine offene Zuordnung oder ein Versandproblem ist für sich kein Abschlussgrund. Die Dringlichkeitsstufe allein begründet ebenfalls keinen Abschluss.

Der Abschluss bleibt mit Zeitpunkt, Abschlussquelle (Mitarbeiter oder System), fachlichem Grund und auslösender Grundlage nachvollziehbar. Bei Mitarbeitern wird die handelnde Identität, beim System die relevante Nachricht bzw. Fachregel und Prozessreferenz intern zugeordnet. Ein durch die Mieternachricht ausgelöster Abschluss hat die Quelle «System»; der Mieter erhält dadurch keine direkte Berechtigung zur Statusänderung. Eine wiederholte Verarbeitung desselben Abschlusses erzeugt keinen zweiten fachlichen Abschluss oder zusätzlichen logischen Abschlussmailauftrag.

**Bestätigt am 10.10.2026 – Abschlussvermerk bei Mitarbeiterabschluss:** Beim erfolgreichen Mitarbeiterabschluss speichert PropertyFlow intern den festen Vermerk «Vom Mitarbeiter geprüft: keine weitere Bearbeitung erforderlich.» zusammen mit dem handelnden Mitarbeiter, dem Zeitpunkt und der Abschlussquelle «Mitarbeiter». Die bewusste Abschlussbestätigung ist die auslösende Grundlage. Damit ist der fachliche Grund auch ohne separates Memo nachvollziehbar. Der Vermerk gehört zum strukturierten Abschlussnachweis; er ist keine zusätzliche Nachricht oder Memo-Speicherung und wird nicht als Nachricht an den Mieter veröffentlicht. Ein zusätzliches Begründungsfeld entfällt. Eine ausführlichere Erklärung kann der Mitarbeiter weiterhin freiwillig vor dem Abschluss als internes Memo speichern.

Bei einem automatischen Abschluss wird weiterhin der tatsächlich geprüfte Systemgrund einschliesslich seiner Grundlage gespeichert, beispielsweise die eindeutige Behebungsbestätigung des Mieters oder die einschlägige Fachregel. Der feste Mitarbeitervermerk ersetzt diesen Nachweis nicht. Ein abgebrochener oder fehlgeschlagener Abschluss erzeugt keinen erfolgreichen Abschlussnachweis; die geltenden Abschlussvoraussetzungen und Freigabegrenzen bleiben wirksam.

Die Folgen für interne und externe Nachrichten sind zentral in [KOM-04](fallkommunikation.md#kom-04-nachrichtensperre-nach-fallabschluss) festgelegt: Nach Abschluss dürfen keine neuen Nachrichten mehr entstehen. **Bestätigt am 10.10.2026:** Mit dem erfolgreichen Abschluss endet auch noch offener Mieterantwortbedarf. Bisherige Rückfragen bleiben im Verlauf erhalten, ohne unbeantwortete Fragen als beantwortet auszugeben. Dies ist eine Folge des Status «Abgeschlossen» und führt keinen zusätzlichen Status ein. Die dort verlangte Synchronisierung muss gleichzeitig mit dem Abschluss greifen, auch bei konkurrierenden Requests und verspäteten Worker-Ergebnissen.

**UI3-Abschlussbestätigung vereinbart am 10.10.2026:** Der separate Button «Fall abschliessen» öffnet «Fall wirklich abschliessen?» mit «Abschliessen» und «Abbrechen». Erst die Bestätigung fordert den Abschluss unter Prüfung der geltenden Voraussetzungen an. Abbrechen bewirkt keine fachliche Änderung. **Ebenfalls vereinbart:** Eine zusätzliche interne Abschlussbegründung kann bei Bedarf vor dem Abschluss als Memo gespeichert werden. Ein separates Memo ist keine Pflicht; der Dialog enthält kein zusätzliches Begründungsfeld. Der strukturierte Abschlussnachweis nach FALL-07 bleibt erforderlich und wird dadurch nicht ersetzt.

**Abschlussreihenfolge in UI3 vereinbart am 10.10.2026:** Eine zusätzliche externe Abschlussmitteilung ist optional und wird vor dem Abschluss über das bestehende Textfeld mit «Nachricht senden» gespeichert und veröffentlicht. Der Abschlussdialog enthält kein separates Nachrichtenfeld. Der Abschluss selbst erzeugt keine Nachricht und keine E-Mail nach BEN-05. Das spätere Abbrechen oder Scheitern des Abschlusses nimmt eine bereits veröffentlichte Mitteilung nicht zurück. Ein nachträglicher Worker darf die Sperre nicht für eine neue Nachricht umgehen. Der Versand einer bereits gespeicherten externen Mitteilung ist davon als separater Folgeauftrag zu unterscheiden.

Der abgeschlossene Fall bleibt mit gültiger Berechtigung lesbar. Screen 01 bietet keine Wiedereröffnung. Ein erneutes Anliegen wird separat angelegt. **Vereinbart am 09.10.2026:** Die fachliche Entscheidung zur Wiedereröffnung liegt ausschliesslich bei Mitarbeitenden. Alle Mitarbeitenden haben die Berechtigung, die Aktion in UI3 anzufordern. Camunda veranlasst die Wiedereröffnung auf Grundlage der geprüften Mitarbeiteraktion. Der Fall behält Case-ID, Ursprungsdaten und Historie einschliesslich des bisherigen Abschlusses. Die Wiedereröffnung führt ihn in die aktive Phase zurück und bleibt mit Zeitpunkt und handelnder Mitarbeiteridentität nachvollziehbar. Erst nach bestätigter Wiedereröffnung sind neue Nachrichten und interne Memos wieder zulässig. Die bisherigen Fachregeln einschliesslich FALL-10 und des manuellen Dringlichkeitsvorrangs gelten weiterhin.

**Wiedereröffnungsablauf vereinbart am 10.10.2026:** Der separate Button «Fall wiedereröffnen» öffnet «Fall wiedereröffnen?» mit «Wiedereröffnen» und «Abbrechen». Mit der Bestätigung fordert der Mitarbeiter die Wiedereröffnung an. Camunda veranlasst nach der Prüfung den Zielstatus «In Bearbeitung» oder bei offenem Prüfbedarf nach FALL-05/FALL-10 «Mitarbeiterprüfung erforderlich». Bis zur bestätigten Übernahme bleibt der Fall abgeschlossen. **Ebenfalls vereinbart:** Eine zusätzliche Begründung wird bei Bedarf nach bestätigter Wiedereröffnung als internes Memo erfasst. Sie ist optional. Der Wiedereröffnungsdialog enthält kein zusätzliches Begründungsfeld. Der Nachweis von Zeitpunkt und Mitarbeiteridentität bleibt unabhängig davon erforderlich. Bei beendeter Camunda-Instanz startet die bestätigte Wiedereröffnung eine neue Prozessinstanz für denselben Fall, wie nachfolgend festgelegt. Eine Zusammenführungs- oder Stornierungsfunktion ist weiterhin nicht spezifiziert.

**Mieteransicht nach Wiedereröffnung, bestätigt am 10.10.2026:** Die sichtbare Mieteransicht liest auch bei abgeschlossenem Fall alle 20 Sekunden den gespeicherten Stand. Erkennt sie die bestätigte Wiedereröffnung, zeigt sie ohne manuelles Neuladen den aktuellen aktiven Status und die Nachrichteneingabe wieder an. Darstellung, Pausen, Fehlerbehandlung und Prüfkriterien stehen in [UI1, Abschnitt 4.5.1](../frontend/ansicht-01-mieter-fallansicht.md#451-automatische-aktualisierung-von-nachrichten-status-und-dringlichkeit). Diese Leseabrufe sind keine Wiedereröffnungsaktion; die serverseitige Nachrichtensperre gilt bis zur bestätigten Wiedereröffnung.

Bei abgeschlossenem Fall ist die wirksame Dringlichkeit nur lesbar gemäss DRING-08. Eine Änderung setzt die bestätigte mitarbeiterseitige Wiedereröffnung voraus. Abschluss ist weder Löschung noch Widerruf einer Zugriffsberechtigung; der persönliche Fall-Link bleibt ohne zeitliche Ablauffrist nutzbar. Archivierung, Aufbewahrung und besondere Löschprozesse benötigen eigene Festlegungen.

### Regeln für den automatischen Fallabschluss

**Bestätigt am 15.11.2026:** Ein Systemabschluss benötigt einen konkret belegten Abschlussgrund und die Freigabe am aktuellen Fallstand. Das LLM schlägt den Grund mit Belegstellen vor. Der Dienst prüft die zulässige Ausführung, den Bezug der Belege zum Fall und gegebenenfalls die Fachregel. Eine Empfehlung oder ein hoher vom Modell genannter Sicherheitswert ist für sich keine Abschlussfreigabe. Die folgenden Beschränkungen betreffen Systemabschlüsse; für Mitarbeiterabschlüsse gelten die eigenen Regeln dieses Abschnitts.

#### Gemeinsame Voraussetzungen

Alle Voraussetzungen müssen gleichzeitig erfüllt sein:

1. **Zulässiger Bearbeitungsstatus:** Der führende Fallprozess gibt den Systemabschluss frei, und der gespeicherte Status ist **«In Abklärung»** oder **«Wartet auf Mieterantwort»**. In allen anderen Status ist ein automatischer Abschluss ausgeschlossen. Insbesondere werden laufende Mitarbeiterprüfung, Mitarbeiterbearbeitung, Wiedervorlage und externe Wartephase nicht automatisch beendet. Eine frühere Entscheidung «Bearbeitung fortsetzen» ist keine pauschale Abschlussfreigabe.
2. **Kein offener menschlicher Entscheidungsbedarf:** Die Grenzen aus FALL-06/FALL-10 bleiben wirksam, insbesondere bei Kosten oder verbindlicher Beauftragung, schwerwiegenden beziehungsweise sehr dringlichen Fällen und starken oder eskalierten Beschwerden. Eine Behebungsbestätigung hebt einen solchen Prüfbedarf nicht auf.
3. **Keine ungeklärte Grundlage:** Fehlgeschlagene Analyse und klärungsbedürftiger Versand schliessen den Systemabschluss aus. Eine offene Objektzuordnung schliesst ihn seit 18.12.2026 nicht mehr aus. Eine niedrige Dringlichkeit, ein technischer Fehler oder das Ausbleiben einer Mieterantwort ist kein Abschlussgrund.
4. **Aktueller Nachrichten- und Auswertungsstand:** Alle für die Entscheidung relevanten gespeicherten Mieternachrichten sind berücksichtigt. Eine neu eingegangene, noch nicht ausgewertete Nachricht verhindert den automatischen Abschluss auf alter Grundlage. Ein veraltetes Ergebnis wird verworfen beziehungsweise auf aktueller Grundlage neu beurteilt; sein Alter oder eine Wiederholung allein erzeugt keinen neuen Mitarbeiterprüfgrund.

Status, Prozessfreigabe, offene Prüfgründe und Entscheidungsgrundlage werden unmittelbar vor einer automatischen Veröffentlichung und nochmals bei der Abschlussspeicherung gegen den aktuellen Fallstand geprüft. Prüfung und Speicherung müssen konkurrierende Änderungen gemeinsam absichern. Wird die vorgeschlagene Aktion inzwischen von einer Mitarbeiterentscheidung oder einem anderen Prozessschritt überholt, darf sie diesen nicht verdrängen. Ein bereits erfolgreich gespeicherter identischer Abschluss bleibt bei Wiederholung idempotent.

#### Abschlussgrund «Problem behoben»

Alle folgenden Bedingungen müssen belegt sein:

1. **Tatsächlich eingetretene Behebung:** Eine gespeicherte Mieternachricht bestätigt im Zusammenhang des aktuellen Falls eindeutig, dass das gemeldete Problem nicht mehr besteht. Vermutungen, vorläufige Besserung, eine angekündigte Reparatur oder eine erst geplante Handlung genügen nicht.
2. **Kein weiterer Hilfebedarf:** Aus der Nachricht ergibt sich ausdrücklich oder im Fallzusammenhang eindeutig, dass keine weitere Hilfe benötigt wird. Eine bestimmte Formulierung ist nicht vorgeschrieben. «Danke», Schweigen oder die blosse Aufforderung «Bitte schliessen» belegen für sich keine Behebung.
3. **Gesamter offener Sachverhalt erledigt:** Bei mehreren Teilproblemen muss die Bestätigung alle noch offenen Anliegen abdecken. Verbleibende Störungen, Folgeschäden, zusätzliche Forderungen oder sonstiger Bearbeitungsbedarf verhindern den automatischen Abschluss.
4. **Kein aktueller Widerspruch:** Die Einordnung berücksichtigt den Nachrichtenverlauf. Eine positive Einzelaussage darf keine gleichzeitig oder später gemeldete Einschränkung überdecken.

| Mieternachricht | Einordnung des Abschlussgrundes |
|---|---|
| «Die Heizung funktioniert wieder. Sie müssen nichts mehr unternehmen.» | Behebung und fehlender Hilfebedarf sind belegt, sofern dies den gesamten offenen Sachverhalt betrifft. Die gemeinsamen Voraussetzungen bleiben zu prüfen. |
| «Im Moment funktioniert sie wieder. Ich beobachte es noch.» | Keine eindeutige Behebung bestätigt; kein automatischer Abschluss. |
| «Das Tropfen hat aufgehört, aber die Decke ist noch beschädigt.» | Weiterer Bearbeitungsbedarf; kein automatischer Abschluss. |
| «Der Techniker kommt morgen.» | Massnahme angekündigt, Behebung nicht bestätigt; kein automatischer Abschluss. |

Ist das ganze Anliegen eindeutig erledigt, müssen dadurch gegenstandslos gewordene Rückfragen nicht künstlich beantwortet werden. Ihr offener Antwortbedarf endet erst mit dem erfolgreichen Abschluss gemäss KOM-04; die Fragen werden ohne passende Antwort nicht als beantwortet ausgegeben. Eine weiterhin relevante offene Frage darf dagegen nicht durch den Abschluss übergangen werden.

#### Abschlussgrund «Kein Bearbeitungsbedarf der Verwaltung»

Alle folgenden Bedingungen müssen belegt sein:

1. **Ausdrücklich freigegebene Fachregel:** Eine hinterlegte Regel mit Kennung, Version und festgelegtem Geltungsbereich erlaubt für diesen Sachverhalt einen automatischen Abschluss. Allgemeines Modellwissen, ein beliebiger gefundener Text oder lediglich eine thematisch ähnliche Quelle genügt nicht. Die Regel muss für den konkreten Fall gültig und anwendbar sein.
2. **Voraussetzungen durch Fallangaben belegt:** Alle von der Regel verlangten Angaben sind vorhanden und nachvollziehbar belegt, beispielsweise Gegenstand, Ort und Art der Störung. Fehlende Angaben dürfen weder als erfüllt noch als Beleg für das Fehlen einer Ausnahme behandelt werden.
3. **Keine Ausnahme und kein Widerspruch:** Abweichende Umstände, zusätzliche Schäden, widersprüchliche Regeln oder ein begründeter Einwand des Mieters gegen die Zuordnung verhindern die automatische Anwendung und führen zur Mitarbeiterprüfung. Ungeklärte Ausschlussumstände gelten nicht als ausgeräumt.
4. **Gesamtes Anliegen abgedeckt:** Die Regel deckt den vollständigen noch offenen Sachverhalt ab. Bleibt ein Teilproblem in der Verantwortung der Verwaltung oder ungeklärt, darf der Fall nicht automatisch abgeschlossen werden.

Beispiel zur Regelanwendung: Falls eine ausdrücklich freigegebene Fachregel einen bestimmten Leuchtmittelwechsel der Eigenverantwortung zuordnet, müssen die Angaben genau zu dieser Regel passen. «Licht defekt» allein reicht nicht. Eine beschädigte Fassung oder ein anderer Defekt darf nicht ohne passende Regel gleichgesetzt werden. Dieses Beispiel gibt selbst keine Zuständigkeitsregel frei. Solange keine geeignete freigegebene Regel vorliegt, ist dieser Systemabschlussgrund nicht anwendbar. Der Abschluss dokumentiert fehlenden Verwaltungsbedarf und behauptet keine ausgeführte Reparatur.

#### Prüfung, Nachweis und Fortsetzung

Das LLM liefert den vorgeschlagenen Grund, zugehörige Nachrichten beziehungsweise Belegstellen und bei regelbasiertem Abschluss die Regelreferenz. Der Dienst prüft vorhandene und zum Fall gehörende Quellen, Regelkennung und -version, Geltungsbereich, notwendige Voraussetzungen sowie die aktuellen Ausführungsbedingungen. Eine formal gültige Ausgabe beweist keine semantische Richtigkeit. Die inhaltliche Erkennung und Regelzuordnung benötigen eine Evaluation mit positiven, negativen und mehrdeutigen Fällen, bevor sie automatisch wirksam werden. Für die Generierung von Kommunikation gilt weiterhin KOM-02.

Beim erfolgreichen Systemabschluss bleiben Grund, Belegbezug, geprüfter Fallstand, Prozessreferenz und gegebenenfalls Regelkennung/-version nachvollziehbar. Bereits bekannte Belege oder erfolgreiche Wiederholungen erzeugen keine zweite fachliche Wirkung und keinen zusätzlichen logischen Abschlussmailauftrag.

Ohne belegten Grund erfolgt kein automatischer Abschluss. Unklare oder widersprüchliche fachliche Einordnung benötigt Mitarbeiterprüfung. Für gezielt erfragbare fehlende Sachangaben bleiben die bestehenden Katalogrückfrageregeln aus KOM-05 anwendbar; die vollständige Beantwortung früherer Rückfragen folgt weiterhin FALL-05. Ein anderer aktueller Status, eine doppelte Verarbeitung oder ein bloss veraltetes Ergebnis darf nicht pauschal eine zusätzliche Mitarbeiteraufgabe erzeugen. Die technische Koordination der Fortsetzung bleibt vor der ausführbaren Umsetzung festzulegen.

Der automatische Abschluss erzeugt eine individuelle LLM-Nachricht nach [KOM-06](fallkommunikation.md#kom-06-automatische-antworten-vor-fallabschluss). Der Worker prüft Inhalt und Aktualität, speichert die Nachricht und beauftragt zuverlässig den Versand. Danach wird der Abschluss erneut geprüft und gespeichert; keine zusätzliche Abschlussmail. Mitarbeiter dürfen ohne Nachricht abschliessen und können bei Bedarf vorher selbst senden. Technische Fehler verwenden Job-Retries/Incidents; inhaltlich unzulässige LLM-Nachrichten führen zur Mitarbeiterprüfung.

### Mitarbeiterabschluss während laufender KI-Auswertung

**Bestätigt am 15.11.2026:** Eine laufende KI-Auswertung allein blockiert keinen bewussten Mitarbeiterabschluss. Der Mitarbeiter beurteilt den aktuellen Fallstand einschliesslich bereits gespeicherter neuer Mieternachrichten und bestätigt, dass keine weitere Bearbeitung nötig ist. Ein veralteter Entscheidungsstand blockiert den Abschluss hingegen. Die Entscheidung bleibt an die konkrete aktuelle Mitarbeiteraufgabe und die geprüfte fachliche Grundlage gebunden; ein bloss ausstehender Modellaufruf ist kein neuer Prüfgrund.

PropertyFlow prüft diese Grundlage bei der Annahme der Mitarbeiteraktion und nochmals unmittelbar bei der fachlichen Abschlussspeicherung. Prüfung und Speicherung müssen konkurrierende fachliche Änderungen gemeinsam absichern. Eine neue Nachricht oder eine inzwischen wirksam gespeicherte, relevante Auswertung darf nicht unbemerkt durch eine ältere Abschlussentscheidung übergangen werden. Rein technische Job- oder Retry-Zustände gelten für sich nicht als geänderte fachliche Entscheidungsgrundlage.

- **Konflikt vor Abschluss der Mitarbeiteraufgabe:** Die veraltete Aktion wird abgewiesen. Die bestehende Aufgabe bleibt offen; der Mitarbeiter muss den aktualisierten Fallstand prüfen und bewusst erneut entscheiden.
- **Konflikt nach Abschluss der Mitarbeiteraufgabe, aber vor Speicherung von «Abgeschlossen»:** Camunda unterbricht den Abschlussweg und führt zurück zu «Mitarbeiterprüfung erforderlich». Die alte Abschlussfreigabe gilt nicht weiter. Für den aktuellen Fallstand wird genau eine neue Mitarbeiteraufgabe mit neuem Aufgabenschlüssel bereitgestellt; die bereits erledigte Aufgabe wird nicht reaktiviert. Wiederholte Konfliktmeldungen dürfen keine zusätzlichen Aufgaben erzeugen. Interner Hinweis: «Fallstand seit Abschlussbestätigung geändert».
- **Folgen des Konflikts:** Der Fall bleibt aktiv. Es entstehen weder ein erfolgreicher Abschlussnachweis noch ein Abschlussmailauftrag. Der durchgängige Mieternachrichtenempfang bleibt bestehen. Bereits gespeicherte Nachrichten und eine zuvor veröffentlichte Abschlussmitteilung bleiben erhalten. Dieser Konflikt ist keine Wiedereröffnung, weil der fachliche Abschluss noch nicht stattgefunden hat.
- **Technischer Speicherfehler:** Er ist von einem festgestellten fachlichen Konflikt zu unterscheiden. Ein technischer Retry verwendet dieselbe Entscheidung und prüft deren Gültigkeit erneut; er bestätigt keinen Abschluss und erzeugt nicht allein eine neue Mitarbeiterprüfung. Ein bereits erfolgreich gespeicherter identischer Abschluss wird bei Wiederholung idempotent bestätigt und darf nicht als Konflikt zurück in die aktive Bearbeitung führen.

Nach erfolgreicher Abschlussspeicherung endet der aktive Prozessbereich samt laufenden Nachrichtenauswertungen und Empfang; es wird keine zusätzliche Abschlussbenachrichtigung veranlasst. Ein bereits gestarteter externer Modellaufruf kann trotzdem verspätet antworten. Vor einer Ergebnisübernahme prüft der Dienst deshalb erneut den aktuellen Status und den Bezug zur Bearbeitung. Das alte Ergebnis darf weder Status, Dringlichkeit, Antwortbedarf oder Kommunikation ändern noch eine Mitarbeiterprüfung oder Wiedereröffnung auslösen. Diese Wirkung muss auch bei gleichzeitigem Abschluss und Ergebniszugriff abgesichert sein.

Der fachliche Rückweg ist im [BPMN-Entwurf](../../src/main/resources/bpmn/propertyflow-fallprozess-entwurf.bpmn) vorgesehen. Technische Versionsbindung, Transaktionsschutz und Wiederholungskoordination sind vor der ausführbaren Umsetzung zu konkretisieren.

### Direkter Mitarbeiterabschluss während Warten auf Mieterantwort

**Bestätigt am 15.11.2026:** Der Mitarbeiter kann aus «Wartet auf Mieterantwort»
«Fall abschliessen» bestätigen, ohne vorher Antwortbedarf aufheben zu müssen.
Keine Nachricht, kein Kommentar und keine erneute KI-Analyse sind Voraussetzung.
Der Dienst prüft Berechtigung, den bewusst bestätigten aktuellen Fallstand und die
Zuordnung zum aktuellen Mieterwarte-Aufruf der führenden Prozessinstanz. Dieser
Wartepfad hat keine Mitarbeiter-User-Task; die Freigabe wird an seinen aktuellen
Prozessaufruf gebunden, nicht an eine erfundene oder erledigte Aufgabe.

| Prüfung | Verbindlicher Ablauf |
|---|---|
| Auftrag vor Übernahme unberechtigt, veraltet oder falscher Prozessbezug | Ablehnen, aktuellen Prozesspfad unverändert lassen. Keine Unterbrechung, kein Abschluss. Mitarbeiter muss den aktuellen Stand prüfen und gegebenenfalls erneut bestätigen. |
| Auftrag gültig übernommen | Mitarbeiterentscheidung nachweisen, passenden Mieterwarte-Aufruf unterbrechen und direkt zur bestehenden Abschlussprüfung gehen. Keine automatische Antwort davor. |
| Entscheidungsgrundlage nach Übernahme, vor Speicherung überholt | Kein Abschluss; bestehender Konfliktpfad führt genau einmal zur Mitarbeiterprüfung am aktuellen Fallstand. Alte Bestätigung ist keine Freigabe für die neue Prüfung. |
| Abschluss erfolgreich gespeichert | «Abgeschlossen», offenen Antwortbedarf beenden und aktive Verarbeitung beenden; bestehende Nachrichten bleiben erhalten. |

Während der Prüfung und bei Ablehnung bleibt offener Antwortbedarf bestehen.
Eine laufende KI allein sperrt den bewussten Abschluss nicht; verspätete Ergebnisse
dürfen ihn nicht zurücknehmen. Technische Fehler folgen den bestehenden
Retry-/Incident-Regeln, nicht automatisch dem fachlichen Konfliktpfad.
Wiederholung eines bereits erfolgreich gespeicherten identischen Abschlusses ist
idempotenter Erfolg ohne neue Nachricht, zweite Aufgabe oder Konflikt.
Konkurrierende manuelle Aufhebung, neue Nachrichten, automatische Veröffentlichung
und Wechsel des Warteaufrufs müssen anhand der aktuellen Zuordnung geschützt sein.

### Neuer Prozessdurchlauf bei Wiedereröffnung

**Bestätigt am 15.11.2026:** Wiedereröffnung startet eine neue Instanz des
Fallprozesses für denselben bestehenden Fall. Die bisherige Instanz bleibt
beendet und historisch zugeordnet; sie wird nicht reaktiviert. Case-ID,
Ursprungsdaten, Nachrichten und bisheriger Abschlussnachweis bleiben erhalten.
Keine neue Fallanlage, Annahmebestätigung oder automatische Erstprüfung.

Die berechtigte Mitarbeiterbestätigung erzeugt einen eigenen nachvollziehbaren
Wiedereröffnungsauftrag mit Bezug zum abgeschlossenen Bearbeitungsdurchlauf.
Die neue Instanz prüft den Auftrag und den aktuellen Fallstand. Nur ein weiterhin
abgeschlossener Fall mit beendeter Vorgängerinstanz darf übernommen werden.
Aktuelle führende Instanz, neuer Bearbeitungsdurchlauf, Zielstatus, Mitarbeiter-
und Zeitnachweis sowie Auftragserledigung werden konsistent gespeichert.
Bis zur erfolgreichen Speicherung bleibt «Abgeschlossen» mit Nachrichtensperre.
Der neue Nachrichteneingang muss vor fachlicher Aktivierung empfangsbereit sein;
öffentliche Korrelation verwendet erst danach die neue serverseitige Zuordnung.

Ohne aktuellen Prüfbedarf geht es direkt zu «In Bearbeitung» und zur Aufgabe
«Weiteres Vorgehen umsetzen». Bei aktuellem Prüfbedarf folgt «Mitarbeiterprüfung
erforderlich» und «Fall prüfen und Vorgehen entscheiden». Der Eintritt ist
serverseitig aus der geprüften Wiedereröffnung abzuleiten, kein frei gewählter
Client-Status. Ein inzwischen neu auftretender Prüfbedarf bleibt vorrangig.
Alte Wiedervorlagen, beendeter Antwortbedarf und erledigte User Tasks werden nicht
reaktiviert. Fachliche Historie und manuelle Dringlichkeit bleiben erhalten.

Wiederholungen desselben Auftrags dürfen nur einen neuen führenden Durchlauf
wirksam machen. Eine doppelt gestartete oder fachlich überholte Instanz darf die
gewählte neue Zuordnung nicht überschreiben. Sie endet ohne fachliche Wirkung;
keine weitere Mitarbeiteraufgabe, keine Nachricht und kein fingierter Abschluss.
Technische Fehler folgen Retries/Incidents. Alte Aufträge, Timer, KI-Ergebnisse
und User-Task-Aktionen werden auch nach Wiedereröffnung anhand ihres Durchlaufs
zurückgewiesen. Ein neuer aktiver Status allein macht alte Arbeit nicht gültig.

Diese Entscheidung präzisiert die Ausnahme zur unveränderlichen Erststart-
Zuordnung aus ADR-002: Austausch ausschliesslich über den geprüften
Wiedereröffnungsauftrag, niemals durch einen beliebigen zweiten Start. Exakte
Transaktions-/Startschnittstellen und Engine-Abstimmung stehen vor Ausführung
noch aus. Die bestehende Statusbenachrichtigung für Wiedereröffnung folgt BEN-01;
es entsteht keine erneute Fallannahmebestätigung.

Bei der Wiedereröffnung bleibt die Case-ID gleich. Der neue Durchlauf
übernimmt den Fall erst, wenn sein Nachrichteneingang bereit ist und
PropertyFlow die neue Zuordnung mit dem Zielstatus gespeichert hat.

```mermaid
flowchart TB
    ALT["Abgeschlossen<br/>Bisherige Instanz beendet"]
    ALT -->|Wiedereröffnung bestätigt| NEU["Neue Instanz prüft Auftrag,<br/>Vorgänger und Fallstand"]
    NEU -->|Überholter oder doppelter Start| STOPP["Keine Änderung an der<br/>führenden Zuordnung"]
    NEU -->|Übernahme zulässig| BEREIT["Nachrichteneingang vorbereiten"]
    BEREIT --> GRUND{"Aktueller Prüfbedarf?"}
    GRUND -->|Ja · Zuordnung speichern| REVIEW["Mitarbeiterprüfung<br/>erforderlich"]
    GRUND -->|Nein · Zuordnung speichern| WORK["In Bearbeitung"]
```

### Verspätete automatische Ergebnisse nach Wiedereröffnung

**Bestätigt am 10.10.2026:** Verspätete automatische Ergebnisse aus der Bearbeitung vor dem letzten Fallabschluss dürfen nach einer Wiedereröffnung keine Änderungen am aktuellen Fall bewirken. Das gilt insbesondere für einen alten Abschlussvorschlag, Status- oder Dringlichkeitsänderungen, automatische Nachrichten und frühere Timerereignisse. Der wiedereröffnete Fall wird anhand seines aktuellen Fallstands weiterbearbeitet. Case-ID und bereits gespeicherter Verlauf bleiben erhalten; historische Einträge werden nicht gelöscht.

Diese Regel beschreibt die fachlich erforderliche Wirkung. Die technische Zuordnung von Ergebnissen zur aktuellen Bearbeitung, die Camunda-Prozessfortsetzung und die konkrete LLM-Logik werden später ausgearbeitet. Die bestätigte UI3-Bedienung zur Wiedereröffnung und zum Erhalt laufender Formulierungs-Streams bleibt bestehen; ein erhaltener Vorschlag bewirkt weiterhin keine automatische Veröffentlichung oder Falländerung.

Automatischer Abschluss nach veröffentlichter Antwort: Der bestätigte Rückweg
bei `AUTO_CLOSURE_STALE`, Erhalt der Antwort und Wiederholungsschutz stehen in
[KOM-06-Ergänzung](fallkommunikation.md#veralteter-automatischer-abschluss-nach-veröffentlichter-antwort).
KOM-AK-26 beschreibt die späteren Prüffälle; der Mitarbeiterkonflikt bleibt getrennt.

## FALL-08: Nachvollziehbarkeit

Case-ID, Eingangszeitpunkt und die gespeicherten Ursprungsdaten müssen die ursprüngliche Annahme eindeutig erkennbar machen. Die Nachrichtenhistorie folgt [KOM-01](fallkommunikation.md#kom-01-interne-und-externe-nachrichten); interne Änderungen werden dadurch nicht automatisch mieteröffentlich.

**Review-Vorschlag für den Statusverlauf:** Für einen fachlichen Statuswechsel werden vorheriger und neuer Status, Serverzeitpunkt, auslösender Akteur bzw. Prozessschritt und eine geeignete Referenz nachvollziehbar festgehalten. Fachliche Änderungen durch Wiederholungen dürfen nicht mehrfach wirksam werden. Datenminimierung und die bestehenden Auditregeln gelten weiterhin.

Zeitpunkte werden in UTC gespeichert; ihre Darstellung ist Sache der jeweiligen Oberfläche. Interne Aktualisierungen und der Zeitpunkt der letzten mieteröffentlichen Änderung bleiben unterscheidbar.

**Vereinbartes Zeitmodell für «Letzte Aktion des Mieters»:** Massgeblich ist der serverseitige Speicherzeitpunkt der letzten angenommenen Mieter-Nachricht; ohne weitere Nachricht gilt der Zeitpunkt der ursprünglichen Einreichung. Ein wiederholter Request für dieselbe Nachricht erzeugt keinen neuen Kontaktzeitpunkt. Lesen, Polling, interne Memos sowie Nachrichten oder Verarbeitungsschritte von Verwaltung und System verändern diesen Wert nicht. Die [Mitarbeiterliste](../frontend/ansicht-02-mitarbeiter-falluebersicht.md) verwendet ihn für Anzeige und Sortierung. Er ist vom Eingang des Falls und von der letzten mieteröffentlichen Änderung zu unterscheiden.

Für wirksame Dringlichkeitsänderungen gilt die bereits vereinbarte dauerhafte Historie nach [DRING-07](dringlichkeitsbewertung.md#dring-07-änderungshistorie-und-mietertransparenz); der obige Review-Vorschlag zum Statusverlauf stellt diese Regel nicht wieder zur Entscheidung.

## FALL-09: Fehler und Grenzfälle

| Ereignis | Fachliches Ergebnis |
|---|---|
| Ungültige Eingabe | Keine erfolgreiche Annahme; Eingabe korrigieren. |
| Fehler vor bestätigtem Commit | Kein Erfolg bestätigen; keine unbestätigte Fallanlage als angenommen darstellen. |
| Antwort geht nach Commit verloren | Fall kann bereits existieren; Wiederholung muss sein vorhandenes Ergebnis liefern. |
| Camunda beim Prozessstart vorübergehend nicht erreichbar | Angenommener Fall bleibt gespeichert, noch nicht aktiv und auf «Eingegangen». PropertyFlow holt die Registrierung des führenden Prozesses zuverlässig nach. Erst deren Bestätigung eröffnet die aktive Phase. |
| KI-Analyse fehlgeschlagen | Camunda veranlasst für den aktiven Fall «Mitarbeiterprüfung erforderlich» mit dem jeweiligen Hinweis nach FALL-05. Gespeicherte Daten bleiben erhalten. Die Mitarbeiterprüfung läuft bei verfügbarem Camunda über die zugehörige Prozessaufgabe. |
| RAG oder andere externe Komponente fällt aus | Fall bleibt gespeichert; soweit dadurch eine fehlgeschlagene KI-Analyse oder offene Zuordnung vorliegt, gilt FALL-05. Weitere technische Zustände sind im Integrationsvertrag zuzuordnen. |
| E-Mail-Versand ist klärungsbedürftig | Aktiver Fall erhält «Mitarbeiterprüfung erforderlich» und den Versandhinweis; abgeschlossener Fall bleibt abgeschlossen. Fall, Nachrichten und Case-ID bleiben bestehen. |
| Zusätzliche Nachricht bei aktivem Fall | Bestehenden Fall ergänzen; keinen neuen Fall und keinen zweiten führenden Prozess anlegen. |
| Nachricht trifft während oder nach Abschluss ein | Konsistente Durchsetzung der Nachrichtensperre gemäss KOM-04. |
| Fall-Link ersetzt | Der neue Link öffnet denselben Fall mit dem aktuellen fachlichen Status. Der alte Link ist ab dem Ersatz gesperrt. |
| Ähnliche neue Meldung | Keine automatische Zusammenführung ohne gesondert festgelegte Regel. |

## FALL-10: Automatisierung und menschliche Freigabe

**Umfang präzisiert am 10.10.2026:** PropertyFlow konzentriert sich auf Fallbearbeitung und Kommunikation zwischen Immobilienverwaltung und Mieter. Es gibt keine Anbindung zur automatischen externen Beauftragung und keine Aktion, die einen Auftrag an einen Techniker oder Dienstleister sendet. Die Verwaltung entscheidet und organisiert solche Massnahmen ausserhalb von PropertyFlow. Die nachfolgenden menschlichen Entscheidungsgrenzen bleiben gültig; sie führen zu fachlichem Prüfbedarf, nicht zu einer externen Auftragsausführung durch PropertyFlow. Eine Nachricht wie «Techniker aufgeboten» informiert über eine tatsächlich ausserhalb organisierte Massnahme. Eine Nachricht oder ihre KI-Formulierung ersetzt diese nicht. **Bestätigt am 10.10.2026:** Mitarbeitende nutzen interne Memos zur Dokumentation ihrer Prüfungen, Abklärungen und ausserhalb organisierten Massnahmen. Eine separate UI3-Aktion «Prüfung erledigt» ist nicht vorgesehen. Das Speichern eines Memos bewirkt allein keine Statusänderung und keine automatische Erledigung eines Prüfgrundes. Mitarbeitende übermitteln fachliche Entscheidungen nach FALL-06 an den Fallprozess.

**Vereinbart am 09.10.2026:** Das System darf fachliche Schritte innerhalb der ausdrücklich vereinbarten und serverseitig geprüften Regeln automatisch ausführen. Eine endgültige Entscheidung erfordert einen Mitarbeiter, sobald mindestens einer der folgenden Gründe vorliegt:

| Grund | Verbindliche Grenze |
|---|---|
| **Kosten oder verbindliche externe Beauftragung** | Die Entscheidung über eine kostenwirksame Massnahme oder einen verbindlichen Auftrag, beispielsweise ein Technikeraufgebot, liegt beim Mitarbeiter. Beauftragung und Ausführung werden ausserhalb von PropertyFlow organisiert; PropertyFlow löst keine solche Beauftragung aus. Ein unbekannter Preis erlaubt keine automatische Entscheidung. |
| **Sehr dringlicher oder schwerwiegender Fall** | Bei sehr hoher Dringlichkeit oder schwerwiegenden Auswirkungen, etwa unmittelbarer Gefahr oder drohendem erheblichem Folgeschaden, trifft ein Mitarbeiter die endgültige fachliche Entscheidung über das Vorgehen und den Abschluss. |
| **Starke oder eskalierte Mieterbeschwerde** | Wenn sich der Mieter stark beschwert oder der Fall fachlich eskaliert, sind das weitere Vorgehen und der Abschluss durch einen Mitarbeiter zu entscheiden; dies gilt auch ohne hohe technische Dringlichkeit. |

Solange die notwendige menschliche Entscheidung aussteht, erhält ein aktiver Fall **«Mitarbeiterprüfung erforderlich»**. Der konkrete Prüfgrund bleibt intern nachvollziehbar und wird im Mitarbeiterdetail dargestellt. Screen 02 zeigt weiterhin ausschliesslich den Bearbeitungsstatus und keine Problemhinweise. Die Mieteransicht erhält keine internen Prüfgründe oder Freigaben.

Das System darf Daten erfassen, analysieren und Vorschläge vorbereiten. Es darf die erforderliche menschliche Entscheidung nicht selbst freigeben. Eine spätere Nachricht wie «behoben, keine weitere Hilfe nötig» hebt einen noch offenen Prüfbedarf nicht automatisch auf. Die Systemabschlussregeln aus FALL-07 gelten nur, wenn keine verpflichtende menschliche Entscheidung mehr aussteht.

Unabhängig von den vorstehenden FALL-10-Gründen schützt [FALL-06](#vorrang-einer-laufenden-mitarbeiterprüfung) jeden Fall im Status «Mitarbeiterprüfung erforderlich». Die Herkunft des Prüfbedarfs gibt dem System kein Recht, diesen Status selbstständig zu verlassen.

Eine Entscheidung bezieht sich auf den konkret geprüften Fallstand. Sie ist keine pauschale Erlaubnis für weitere Kosten, weitere Aufträge oder einen späteren Fallabschluss. Entscheid, handelnder Mitarbeiter, Zeitpunkt, geprüfte Aufgabe und fachlicher Grund bleiben intern nachvollziehbar. **Entschieden am 25.11.2026:** Der Mitarbeiter trifft die Entscheidung in der Mitarbeiterprüfung über «Bearbeitung fortsetzen» und hält sein Vorgehen als Begründung oder internes Memo fest. Ein eigenständiger Freigabeablauf und ein Vier-Augen-Prinzip sind nicht vorgesehen. [UC-027](../use_cases/UC-027-kritische-fallentscheidung-treffen.md)

**Dringlichkeit und Prüfbedarf bleiben getrennt:** Eine starke Beschwerde führt nicht allein wegen ihres Tons zur Stufe «Kritisch». Umgekehrt beseitigt eine manuell niedrig gesetzte Dringlichkeit keinen anderweitig bestehenden menschlichen Prüfbedarf. Der Schutz manueller Einstufungen nach DRING-06 bleibt bestehen; das System darf sie auch in diesen Fällen nicht überschreiben.

Ausserhalb dieser Grenzen bleiben die ausdrücklich vereinbarten automatischen Schritte und Systemabschlüsse zulässig. Konkrete Erkennungsregeln und Grenzfallbeispiele, Prozessübergänge und die technische Durchsetzung werden im Service-/Prozessentwurf ergänzt. Diese Konkretisierung eröffnet die vereinbarten menschlichen Entscheidungsgrenzen nicht erneut und führt keine unbestätigten Kostenschwellen ein.

## FALL-11: Wiedervorlage

**Vereinbart am 10.10.2026:** Ein Mitarbeiter kann für einen aktiven Fall in UI3 eine optionale Wiedervorlage setzen: als Anzahl Tage, beispielsweise «in 3 Tagen», oder als festes Datum. Der daraus bestimmte Termin wird am Fall in PropertyFlow gespeichert und in UI3 angezeigt. UI2 zeigt das Wiedervorlagedatum als zusätzliche, auf- und absteigend sortierbare Spalte. Setzen einer Wiedervorlage führt zum achten Bearbeitungsstatus «Wartet auf Wiedervorlage».

Camunda verwaltet die Wartezeit als Timer im bestehenden führenden Fallprozess gemäss ADR-002. Beim Erreichen des wirksamen Wiedervorlagetermins endet die Wartezeit. Camunda veranlasst für den aktiven Fall «Mitarbeiterprüfung erforderlich». Der Mitarbeiter kann den Termin in UI3 ändern oder löschen, wenn der Fallprozess die Aktion zulässt. Eine Änderung setzt die Wartezeit auf den neuen Termin und führt zu «Wartet auf Wiedervorlage». Löschen entfernt den aktuellen Termin, beendet die zugehörige Wartezeit und setzt «In Bearbeitung». Die bisherige Termin- und Statushistorie bleibt nachvollziehbar. Beim Fallabschluss entfällt die offene Wiedervorlage; ein später eintreffendes Timerereignis darf den Fall weder wiedereröffnen noch seinen Abschlussstatus ändern.

| Aktion oder Ereignis | Folge für Termin und Status |
|---|---|
| Mitarbeiter setzt oder ändert die Wiedervorlage | Termin speichern, Camunda-Timer entsprechend führen; «Wartet auf Wiedervorlage». |
| Mitarbeiter löscht die Wiedervorlage | Aktuellen Termin entfernen, Timer beenden; «In Bearbeitung». |
| Mitarbeiter veröffentlicht eine Rückfrage während laufender Wiedervorlage | Rückfrage als offen veröffentlichen. Termin und Camunda-Timer gelten weiter. Der Fall bleibt auf «Wartet auf Wiedervorlage». [FALL-05](#fall-05-fachlicher-lebenszyklus) · [UC-010](../use_cases/UC-010-externe-fallnachricht-veroeffentlichen.md) |
| Wirksamer Termin erreicht | Den Fall zur Mitarbeiterprüfung vorlegen. |
| Neue Mieternachricht gespeichert | Wiedervorlage und Timer aufheben, Termin aus dem aktuellen Fallstand entfernen und den Fall sofort zur Mitarbeiterprüfung vorlegen. |
| Fall wird abgeschlossen | Offene Wiedervorlage beenden; «Abgeschlossen». |

«Wartet auf Wiedervorlage» setzt einen gespeicherten Termin voraus. Camunda veranlasst den Wartezustand über die fachliche Aktion zum Setzen der Wiedervorlage. Die Aktion führt Datum und Status gemeinsam nach. Konflikte mit zwischenzeitlichen Termin-, Status- oder Dringlichkeitsänderungen werden wie die Einstellungsänderungen aus FALL-06 geprüft; dies gilt auch beim Löschen. Ein alter Timer darf nach Änderung, Löschung oder Aufhebung keinen Statuswechsel mehr auslösen.

**Vereinbart am 13.11.2026:** Jede neu gespeicherte Mieternachricht hebt eine laufende Wiedervorlage auf. PropertyFlow übergibt den Nachrichteneingang an den bestehenden Camunda-Fallprozess. Camunda beendet die Wartezeit und veranlasst sofort «Mitarbeiterprüfung erforderlich». PropertyFlow entfernt den aktuellen Termin und speichert den Status gemeinsam. Die Nachricht ist im Fallverlauf verfügbar. Die Vorlage erfolgt unabhängig vom Inhalt der Nachricht und vom Ergebnis der automatischen Auswertung. Die weitere Auswertung nach DRING-05 und KOM-03 unterliegt der Bearbeitungsfreigabe nach FALL-06. Ein verspätetes Ergebnis darf die Mitarbeiterentscheidung weder vorwegnehmen noch den Fall während der Prüfung ändern.

Die Wiedervorlage dokumentiert die bewusste Mitarbeiterentscheidung, den aktuellen Fallstand bis zum Termin zurückzustellen; Löschen dokumentiert die Wiederaufnahme der Bearbeitung. Die bisherigen Prüfgründe bleiben intern nachvollziehbar. **Präzisiert am 13.10.2026:** Setzen, Ändern und Löschen der Wiedervorlage übernehmen die zu diesem Zeitpunkt offenen Prüfgründe als berücksichtigt in das interne Änderungsereignis. Sie verschwinden aus der Box «Prüfbedarf» und blockieren ohne neue Erkenntnisse keine spätere Statusfortsetzung. Offene Mieterfragen bleiben unverändert. Fehler, Versionskonflikte und wiederholte erfolgreiche Aufrufe erzeugen keinen zusätzlichen Berücksichtigungsnachweis. Bereits berücksichtigte Erkenntnisse setzen den Fall nach diesen Mitarbeiteraktionen nicht sofort wieder auf «Mitarbeiterprüfung erforderlich». Warten oder Wiederaufnehmen ist keine pauschale Freigabe von Kosten, Folgehandlungen oder Systemabschluss nach FALL-10 und erledigt keine offene Mieterfrage. Der manuelle Dringlichkeitsvorrang bleibt geschützt.

**Vereinbart am 10.10.2026 – optionale interne Begründung:** Beim manuellen Setzen, Ändern und Löschen der Wiedervorlage kann der Mitarbeiter eine Begründung angeben. Alle drei Aktionen bleiben ohne Begründung möglich. Eine eingegebene Begründung wird zusammen mit der erfolgreich bestätigten Aktion und deren Mitarbeiteridentität und Zeitpunkt gespeichert. Sie bleibt auch nach Löschung des aktuellen Termins der betreffenden Änderung zugeordnet. Für gemeinsame Speicherung, Fehler, Konflikte, Wiederholungen und ausschliesslich interne Verwendung gelten dieselben Regeln wie für [die Bearbeitungsentscheidung](#optionale-interne-begründung-der-bearbeitungsentscheidung). Es entsteht kein separates Memo; Mieteransicht, E-Mail und Kommunikations-LLM erhalten die Begründung nicht.

Terminsetzung, Terminänderung, Terminlöschung und automatische Aufhebung bleiben mit Zeitpunkt, Quelle und auslösender Grundlage nachvollziehbar. Treffen eine während der Wartezeit gespeicherte Mieternachricht und der Timerablauf zusammen, endet die Wiedervorlage. Camunda legt den Fall dafür nur einmal zur Mitarbeiterprüfung vor. Wird der Timer zuerst verarbeitet, gehört die Nachricht zur bereits ausgelösten Prüfung. PropertyFlow prüft dazu den aktuellen Fallstand. Wiederholte Nachrichtenereignisse oder überholte Timer dürfen weder eine zweite Mitarbeiteraufgabe auslösen noch eine später bewusst gesetzte Wiedervorlage aufheben. Bei konkurrierender Terminänderung, Löschung oder Abschluss bleiben die Regeln für den aktuellen Fallstand massgeblich.

### Direkte Wiedervorlage während «In Abklärung»

**Bestätigt am 15.11.2026 – Übergang 31:** Berechtigte Mitarbeitende können
am aktuellen Fallstand direkt einen zukünftigen Wiedervorlagetermin setzen.
Sie müssen weder das Ende der automatischen Abklärung abwarten noch zuvor
«In Bearbeitung» oder «Mitarbeiterprüfung erforderlich» durchlaufen.

- Camunda beauftragt die Prüfung und Speicherung. Berechtigung, führender
  Prozessdurchlauf, Status «In Abklärung», bestätigter Fallstand und Termin
  werden serverseitig geprüft. Für die Terminberechnung gelten Kalendertage
  und 08:00 Uhr Europe/Zurich; bei erstmaliger Annahme muss der Zeitpunkt
  strikt in der Zukunft liegen. Eine interne Begründung bleibt optional.
- Erfolgreiche Terminsetzung speichert Termin, Wiedervorlage-Version und Status
  «Wartet auf Wiedervorlage» konsistent. Die zu diesem Zeitpunkt bewusst
  berücksichtigten Prüfgründe werden wie bei den übrigen Wiedervorlageaktionen
  dokumentiert. Das erledigt keine Mieterfrage und erteilt keine Freigabe für
  Kosten, Aufträge oder einen Systemabschluss.
- Die automatische Abklärung wird kontrolliert abgelöst. Alte KI-Ergebnisse
  und automatische Freigaben dürfen danach keine Nachricht veröffentlichen,
  den Status verändern oder den Fall schliessen. Dieser Schutz gilt bereits
  ab Speicherung, auch bevor Camunda den bisherigen Schritt unterbrochen hat.
- Camunda führt die bestehende Wiedervorlage mit genau einem wirksamen Timer
  für den gespeicherten Termin weiter. Es entsteht kein neuer führender
  Fallprozess. Wiederholungen übernehmen dieselbe Version und denselben Termin;
  sie setzen weder die Wartezeit zurück noch erzeugen sie eine weitere Mailpflicht.
- Neue Mieternachrichten oder neue Erkenntnisse mit zwingendem Prüfbedarf nach
  Terminsetzung beenden die betroffene Wiedervorlage und führen zur
  Mitarbeiterprüfung. Das gilt auch während der Übergabe an den Warteprozess:
  Ein inzwischen aufgehobener Termin darf dort nicht wiederhergestellt werden.
  Bereits bewusst berücksichtigte Erkenntnisse allein lösen keine erneute Prüfung aus.
- Ist der bestätigte Fallstand vor Speicherung überholt oder die Eingabe ungültig,
  wird die Aktion ohne Status- oder Terminänderung abgelehnt. Der aktuelle Pfad
  bleibt bestehen; der Mitarbeiter muss den aktuellen Stand erneut prüfen.
  Technische Fehler folgen Retry/Incident. Nach erfolgreicher Speicherung wird
  die Prozessfortsetzung zuverlässig nachgeholt; ein inzwischen erreichter,
  ursprünglich gültiger Termin wird sofort fällig und nicht neu berechnet.

Terminablauf, Ändern, Löschen und Abschluss folgen unverändert den bestehenden
Wiedervorlageregeln. Die technische Umsetzung dieser Koordination steht noch aus.

### Direkte Wiedervorlage während «Wartet auf Mieterantwort»

**Bestätigt am 15.11.2026 – Übergang 32:** Ein berechtigter Mitarbeiter kann
am bestätigten aktuellen Fallstand direkt einen zukünftigen Wiedervorlagetermin
setzen. Camunda löst den bisherigen Mieterwartepfad ab und führt den Fall als
«Wartet auf Wiedervorlage» weiter. Offene Rückfragen und Antwortbedarfe bleiben
unverändert sichtbar; die Terminsetzung beantwortet oder erledigt sie nicht.

Es gelten dieselben Prüfungen, die konsistente Speicherung und die zuverlässige
Übergabe wie bei Übergang 31. Bereits laufende Antwortauswertungen verlieren ab
Speicherung ihre bisherige Wirkungsfreigabe. Verspätete Ergebnisse dürfen keine
Nachricht veröffentlichen, keinen Statuswechsel und keinen Abschluss auslösen.
Abgelehnte oder veraltete Aufträge lassen den aktuellen Prozesspfad unverändert.
Wiederholungen erzeugen weder einen zweiten Timer noch eine neue Terminversion.

Eine nach Terminsetzung gespeicherte Mieternachricht beendet die Wiedervorlage
und führt sofort zur Mitarbeiterprüfung, auch bei nur teilweiser Beantwortung.
Ohne Nachricht führt der wirksame Termin zur Mitarbeiterprüfung. Neuer zwingender
Prüfbedarf hat ebenfalls Vorrang; Kontakte und Prüfgründe während der Übergabe
werden zuverlässig berücksichtigt, ein aufgehobener Termin nicht wiederhergestellt.

**Termin löschen – Übergang 17:** Löscht der Mitarbeiter den Termin am aktuellen
Fallstand, entfernt Camunda Termin und Timer und führt zu «In Bearbeitung».
Das gilt ausdrücklich auch nach Einstieg aus «Wartet auf Mieterantwort» und bei
weiterhin offenen Rückfragen. Diese bleiben offen und sichtbar; sie bewirken
allein keinen automatischen Rückwechsel zu «Wartet auf Mieterantwort».
Neuer zwingender Prüfbedarf und konkurrierende Änderungen unterliegen weiterhin
den bestehenden Vorrang- und Fallstandsregeln. Der abgelöste Mieterwartepfad
wird durch die Terminlöschung nicht wieder aufgenommen.

### Terminberechnung: Kalendertage und Schweizer Zeit

**Bestätigt am 15.11.2026:** «In N Tagen» bedeutet: zum aktuellen lokalen Datum
in **Europe/Zurich** N Kalendertage addieren und am Zieldatum **08:00 Uhr** verwenden.
Ein fest gewähltes Datum wird ebenfalls um **08:00 Uhr Europe/Zurich** fällig.
Wochenenden und Feiertage verschieben den Termin nicht. Sommer- und Winterzeit
richten sich nach der Zeitzone am Zieldatum; keine feste UTC-Abweichung und keine
Berechnung als N mal 24 Stunden.

Beim erstmaligen Annehmen einer Setz- oder Änderungsaktion muss der berechnete
Zeitpunkt strikt in der Zukunft liegen. Vergangene Termine und ein bereits
erreichter Zeitpunkt werden abgelehnt; der Mitarbeiter muss einen zukünftigen
Termin wählen. Heute ist als festes Datum nur vor 08:00 Uhr zulässig. Eine
abgelehnte Änderung verändert weder den bestehenden Termin noch den Status oder
Timer. Massgeblich ist die serverseitige Zeitprüfung, nicht die Browseruhr.

Der geprüfte absolute Zeitpunkt wird an die bestätigte Aktion und Terminversion
gebunden und gespeichert. Wiederholungen desselben erfolgreich angenommenen
Auftrags berechnen «in N Tagen» nicht neu. Wird ein gültig angenommener Termin
wegen verzögerter Verarbeitung oder eines Ausfalls erst nach Fälligkeit vom
Prozess verarbeitet, ist das keine rückwirkend ungültige Eingabe: die aktuelle
Wiedervorlage wird bei Wiederaufnahme ohne weitere Tagesverschiebung fällig.
Versions-, Abschluss- und Konkurrenzschutz nach FALL-11 bleiben massgeblich.

Der BPMN-Timer verwendet den gespeicherten absoluten Zeitpunkt `followUpDueAt`
als ISO-8601-Zeitpunkt mit Offset oder UTC, nicht als relative Wartezeit. Der
zukünftige Dienst liefert ihn vor Timeraktivierung in der Wiedervorlage-Instanz;
bei bestätigter Änderung ersetzt er ihn versionsgebunden. Technische Umsetzung
der parallelen Verarbeitung bleibt offen.

 Die Timerentscheidung ändert die Verantwortung aus FALL-06 nicht: PropertyFlow hält die fachlichen Falldaten; Camunda führt den technischen Wartezustand.

### Zwingender Prüfbedarf während Bearbeitung und Wiedervorlage

**Bestätigt am 15.11.2026:** Neuer serverseitig festgestellter zwingender Prüfbedarf
beendet die aktuelle Bearbeitungsaufgabe beziehungsweise die laufende Wiedervorlage
samt Timer und führt zu «Mitarbeiterprüfung erforderlich». Es wird weder auf den
Termin noch auf eine Mieternachricht oder weitere KI-Auswertung gewartet.

Bei «In Bearbeitung» wird die bisherige Aufgabe abgelöst; Aktionen gegen ihren
alten Aufgabenschlüssel dürfen die neue Prüfung nicht erledigen. Bei Wiedervorlage
wird der betroffene Prozessaufruf samt Timer unterbrochen und der aktuelle
fachliche Termin entfernt. Termin- und Entscheidungshistorie bleiben erhalten.
Der neue Prüfgrund wird nachvollziehbar übernommen, nicht als Mieterkontakt
umgedeutet. Offener Mieterantwortbedarf bleibt bestehen.

Timerablauf, Mieterkontakt und neuer Prüfbedarf verwenden dieselbe logische
Prüfzuordnung: genau eine aktuelle Mitarbeiterprüfung. Eine bereits offene
Prüfung wird ergänzt. Derselbe bereits berücksichtigte Grund ohne neue Erkenntnis
beendet weder Bearbeitung noch Wiedervorlage erneut. Alte Meldungen dürfen keine
neuere bewusste Mitarbeiterentscheidung, Terminversion oder Wiedereröffnung
überschreiben. Nach Abschluss keine Reaktivierung.

Nach späterer Mitarbeiterentscheidung wird der aufgehobene Termin nicht
stillschweigend wiederhergestellt; eine erneute Wiedervorlage erfordert die
bestehende bewusste Terminaktion. Sichere Markerübergabe, Abbruch und Speicherung
sind vor ausführbarer Umsetzung zu koordinieren.

### Nachricht, Timer und neuere Terminentscheidung

**Bestätigt am 15.11.2026 – Fortsetzungstabelle, Zeile 5:**

| Situation | Verbindliche Fortsetzung |
|---|---|
| Nachricht während Wiedervorlage gespeichert | Betroffene Wiedervorlage samt Timer beenden, aktuellen Termin entfernen und sofort Mitarbeiterprüfung veranlassen; nicht auf KI warten. |
| KI-Auswertung später fertig | Aktuelle Grundlage an derselben Mitarbeiteraufgabe ergänzen. Kein automatischer Abschluss und keine Aufhebung der Prüfung. |
| Timer und Nachricht gleichzeitig | Genau eine logische Mitarbeiterprüfung für die betroffene Wiedervorlage; Wiederholungen erzeugen keine zusätzliche Aufgabe. |
| Mitarbeiter setzt inzwischen bewusst einen neuen Termin | Verspäteter Kontakt oder Timer zur alten Wiedervorlage darf weder den neuen Termin aufheben noch dessen Wartevorgang abbrechen. |
| Fall inzwischen abgeschlossen | Keine neue Aufgabe, Statusänderung oder Wiederaufnahme; alte Ergebnisse bleiben auch nach späterer Wiedereröffnung unwirksam. |

Das Beispiel zeigt zwei Ereignisse zum selben Termin. Die Mieternachricht
trifft zuerst ein. Eine spätere Auswertung ergänzt die laufende Prüfung.

```mermaid
sequenceDiagram
    participant P as PropertyFlow
    participant C as Camunda
    actor V as Verwaltung

    Note over P,C: Wiedervorlage mit aktivem Timer
    P->>C: Gespeicherte Mieternachricht zuordnen
    C->>P: Termin aufheben und<br/>Prüfstatus speichern
    C->>C: Eine Prüfaufgabe eröffnen
    P-->>V: Fall zur Prüfung anzeigen
    opt Verspäteter Timer
        C->>C: Keine zweite Prüfung eröffnen
    end
    Note over P,V: Die Prüfung läuft schon vor dem KI-Ergebnis.
    P-->>V: Auswertung in derselben Prüfung anzeigen
```

Kontakt und Timer sind an Fall, führende Bearbeitung, konkreten Wiedervorlage-Aufruf
und Terminversion zu binden. Die bei Nachrichtenspeicherung betroffene Version
muss nachvollziehbar bleiben; sie darf bei verzögerter Verarbeitung nicht einfach
auf den inzwischen aktuellen Termin umgebogen werden. Eine bewusste neuere
Terminentscheidung muss den aktuellen Fallstand einschliesslich bereits
vorliegender Nachrichten berücksichtigen. Ein tatsächlich erst danach gespeicherter
neuer Kontakt kann dagegen die neue Wiedervorlage aufheben.

Die Dienste hinter `NWake`, `SStopFollowUp`, `WClearTimer`, `WUpdate` und
`SReviewStatus` müssen konkurrierende Änderungen versionsgeprüft koordinieren.
Die Kontaktbereitstellung an die aktuelle Mitarbeiterinstanz erfolgt vor dem
LLM-Aufruf. Timer- und Kontaktweg verwenden dieselbe nachvollziehbare Erledigung
und Prüfzuordnung der betroffenen Wiedervorlage. Bestehende Prüfung wird ergänzt,
keine zweite Aufgabe erzeugt. Manuelle Dringlichkeit bleibt erhalten.

Die Schutzprüfung muss bereits vor dem unterbrechenden Randereignis gelten:
Eine Prüfung erst nach Abbruch des Calls reicht nicht zum Schutz eines neuen
Timers. Terminänderung und Kontaktzustellung sind deshalb auch über die
Instanzgrenze konsistent zu koordinieren. Bereits erfolgreiche Wiederholung
bleibt ohne zusätzliche Wirkung; technische Zustellfehler benötigen nachholbare
Bereitstellung. Konkretes Synchronisations- und Engine-Verfahren bleibt vor
Ausführung zu implementieren. Die fachliche Regel ist damit festgelegt, der
BPMN-Entwurf allein ist kein Nachweis dieser Nebenläufigkeitsgarantien.

## FALL-12: Warten auf externe Rückmeldung

**Bestätigt am 15.11.2026:** Aus «In Bearbeitung» kann ein Mitarbeiter bewusst
«Auf externe Rückmeldung warten» wählen. Camunda veranlasst den Status
«Wartet auf externe Rückmeldung». Aus offener Mitarbeiterprüfung führt der Weg
zuerst über «Bearbeitung fortsetzen» nach «In Bearbeitung»; die externe Wartephase
umgeht keine menschliche Entscheidung.

Beispiel: Ein Handwerker wurde ausserhalb von PropertyFlow kontaktiert und seine
Rückmeldung steht aus. Die Aktion löst weder einen externen Auftrag noch eine
inhaltliche Nachricht aus. Bestehende Statusbenachrichtigungen nach BEN-01 bleiben
unberührt. Ein internes Memo zum Anlass oder später zum Ergebnis ist optional,
separat erfassbar und kein Pflichtfeld. Es beendet die Wartephase nicht.

| Auslöser während der externen Wartephase | Fortsetzung |
|---|---|
| Mitarbeiter wählt «Bearbeitung fortsetzen» | «In Bearbeitung»; weitere Mitarbeiterbearbeitung. |
| Mitarbeiter setzt eine Wiedervorlage | «Wartet auf Wiedervorlage»; bestehende Terminregeln nach FALL-11. |
| Mitarbeiter bestätigt Abschluss | «Abgeschlossen» nach FALL-07/FALL-10; ohne Nachrichtenpflicht. |
| Neuer zwingender Prüfbedarf | «Mitarbeiterprüfung erforderlich»; bewusste Mitarbeiterentscheidung nötig. |
| Mitarbeiter veröffentlicht Rückfrage mit Mieterantwortbedarf | Nachricht und offenen Antwortbedarf speichern; externe Wartephase und dieselbe Aufgabe bleiben bestehen. |
| Mitarbeiter hebt den Antwortbedarf einer Rückfrage auf | Auch bei der letzten offenen Rückfrage bleiben Status und Warteaufgabe unverändert. [FALL-05](#status-nach-manuellem-aufheben-des-antwortbedarfs) |
| Externe Rückmeldung oder internes Memo allein | Keine Statusänderung; Mitarbeiter entscheidet über die Fortsetzung. |
| Neue Mieternachricht ohne neuen zwingenden Prüfbedarf | Nachricht verarbeiten; externe Wartephase bleibt bestehen. |

**Mitarbeiterrückfrage als Nebenaktion:** Auch mit «Mieterantwort erforderlich»
bleibt der Status «Wartet auf externe Rückmeldung». Nachricht und Antwortbedarf
werden gespeichert, ohne die offene Warteaufgabe zu beenden oder eine neue Aufgabe
anzulegen. Reine Informationsnachrichten bleiben ebenfalls Nebenaktionen.
Eine eingehende Mieterantwort beendet diese Wartephase nicht automatisch;
neuer zwingender Prüfbedarf führt weiterhin zur Mitarbeiterprüfung.

Will der Mitarbeiter stattdessen auf den Mieter warten, wählt er zuerst
«Bearbeitung fortsetzen» und veröffentlicht anschliessend aus «In Bearbeitung»
die Rückfrage mit Antwortbedarf. Es gibt keinen automatischen Wechsel allein
aufgrund einer bereits offenen Rückfrage.

Vor Veröffentlichung prüft der Dienst Berechtigung, führenden Durchlauf,
Kindinstanz, aktuelle Warteaufgabe und bestätigten Fallstand. Ein inzwischen
überholter, noch unveröffentlichter Auftrag wird ohne Wirkung abgelehnt.
Eine identische Wiederholung einer bereits gespeicherten Nachricht erzeugt
weder ein Duplikat noch eine zweite Mailpflicht. Nachricht und Mailpflicht
werden dauerhaft gemeinsam gesichert; Camunda beauftragt den Mail-Worker im
bestehenden Versandprozess. Technische Fehler folgen Retry/Incident.

Externe Kommunikation erfolgt weiterhin ausserhalb von PropertyFlow. Es gibt
keinen automatischen Handwerker-Eingang. Mieternachrichten werden über den
bestehenden zentralen Eingang verarbeitet. Ein neuer zwingender Prüfbedarf wird
serverseitig anhand der geltenden Fachregeln festgestellt; die LLM-Empfehlung
allein autorisiert keinen Übergang. Keine automatische Rückkehr zu «In Abklärung»,
keine automatische Rückfrage und kein Systemabschluss aus dieser Wartephase.

Mitarbeiteraktionen und Prüfbedarf sind an die aktuelle Wartephase, Fallversion,
Aufgabe und führende Prozessinstanz zu binden. Gleichzeitige Aktionen dürfen nur
eine wirksame Fortsetzung erzeugen; alte Ereignisse dürfen nach Abschluss oder
Wiedereröffnung keine Aufgabe reaktivieren. Technisch umgesetzt; Nachweise u. a.
`CaseWaitCamundaTest` und `WorkflowRestartCamundaTest`.

## Prüfkriterien

Diese Kriterien dienen der späteren Umsetzung und sind keine bereits ausgeführten Testnachweise. Die Prüfung fachlicher Services muss gemäss Projekt-Kontext ohne reale externe Systeme möglich sein.

### FALL-AK-01

Das Öffnen der Erfassung und eine abgewiesene Eingabe erzeugen keinen angenommenen Fall. Erst nach dauerhaftem Speichern wird die Case-ID mit Erfolg zurückgegeben; Ursprungsmeldung und fachlicher Eingang sind eindeutig nachvollziehbar.

Eine Beschreibung mit genau 2’000 UTF-16-Codeeinheiten nach Zeilenumbruchnormalisierung wird angenommen und vollständig gespeichert. Eine Beschreibung mit 2’001 Codeeinheiten wird auch bei direkter Übermittlung an den Server abgewiesen.

Bei direkter Übermittlung der Kontaktadresse `mıeter@example.test` mit punktlosem `ı` weist PropertyFlow die Eingabe ab. Es wird kein Fall angelegt.

### FALL-AK-02

Wiederholung derselben angenommenen Einreichung liefert dieselbe Case-ID. Doppelklick und verlorene HTTP-Antwort erzeugen weder einen zweiten Fall noch eine zweite Ursprungsnachricht. Abweichender Inhalt mit derselben Absende-ID wird als Konflikt behandelt.

### FALL-AK-03

Bei einem Ausfall von Camunda, Mail oder KI bleibt der angenommene Fall gespeichert. PropertyFlow wiederholt einen ausstehenden Prozessstart, ohne eine zweite unabhängige Bearbeitung zu erzeugen.

Vor bestätigter Registrierung in Camunda bleibt der Fall «Eingegangen» und noch nicht aktiv. Eine nur versendete Startanforderung oder unklare Camunda-Antwort aktiviert ihn nicht. Erst die bestätigte Registrierung des zugeordneten führenden Prozesses eröffnet die aktive Phase; Wiederholungen erzeugen keine zweite Registrierung. Ein späterer Camunda-Ausfall setzt einen bereits aktiven Fall nicht auf «Eingegangen» zurück.

Bei unerreichbarem Camunda zeigt die persönliche Fallansicht nach erfolgreicher Einreichung die Case-ID, die gespeicherten Angaben und «Eingegangen». Mitarbeitende können den zuletzt gespeicherten Stand lesen. Bearbeitungsaufrufe werden sowohl vor dem Start als auch bei Camunda-Ausfall während eines laufenden Falls serverseitig abgewiesen. Nach dem Wiederanlauf kann der Prozess einen zulässigen Statuswechsel veranlassen.

### FALL-AK-04

Eine unklare Objektzuordnung verhindert die Annahme nicht. Ursprüngliche Freitextangaben bleiben bei späterer Zuordnung nachvollziehbar. Eine syntaktisch gültige Kontaktadresse wird nicht als bestätigtes Mietverhältnis behandelt.

Ein Mitarbeiter kann in UI3 über «Ändern» einen Zuordnungsvorschlag auswählen oder Freitext eingeben und mit «Zuordnung bestätigen» bewusst speichern. Solange keine bestätigte Zuordnung vorliegt, ist das Feld mit der ursprünglichen Mieterangabe vorbelegt; bei späteren Änderungen mit der aktuellen bestätigten Zuordnung. Die Vorbelegung allein bestätigt nichts. Eine unveränderte ursprüngliche Mieterangabe kann direkt bestätigt werden. Beide Eingabewege erfüllen nach Entfernen äusserer Leerzeichen die Grenze von 1–200 Zeichen; innere Leerzeichen bleiben erhalten. Die Bestätigung oder Korrektur bleibt getrennt von der ursprünglichen Mieterangabe mit altem/neuem Wert, Mitarbeiter und Zeitpunkt nachvollziehbar. UI2 und UI3 zeigen die gespeicherte Zuordnung konsistent. Leere oder überlange Zuordnungen, ungültige strukturierte Objekt-/Wohnungsreferenzen und nicht berechtigte Schreibversuche werden abgewiesen. Zulässiger Freitext wird auch ohne Stammdatenreferenz akzeptiert. Abbruch vor dem Speichern, Speicherfehler und Konflikte überschreiben keine bestehende Zuordnung. Eingabe und laufender KI-Stream bleiben erhalten. Kontaktadresse, Empfänger, Mieterzugang und ursprünglicher Mieterkontakt werden durch die Zuordnung nicht geändert; andere Prüfgründe werden nicht erledigt.

### FALL-AK-05

Eine Ergänzung zu einem aktiven Fall behält Case-ID und Ursprungsdaten bei. Sie legt keinen neuen Fall an und startet keinen zweiten führenden Bearbeitungsprozess. Der aktuelle BPMN-Schritt bestimmt die weitere Verarbeitung.

### FALL-AK-06

Technische Retries, Incidents, KI-Ergebnisse und Mailzustände bewirken für sich allein keinen fachlichen Abschluss. Beim administrativen Ersatz des persönlichen Links bleibt der Fallstatus erhalten. Der Link gilt zeitlich unbegrenzt.

### FALL-AK-07

Der fachlich vorgesehene Abschluss wird in PropertyFlow konsistent übernommen. Die Nachrichtensperre wird nach [KOM-AK-07](fallkommunikation.md#kom-ak-07) auch bei gleichzeitigen Schreibversuchen geprüft. Eine gegebenenfalls gespeicherte Abschlussmitteilung umgeht diese Sperre nicht.

### FALL-AK-08

Mieteransicht und Backoffice lesen den fachlichen Status aus derselben PropertyFlow-Grundlage.
Direkte Statusänderungen über Web und MCP werden serverseitig abgewiesen. Nur der im zugehörigen Camunda-Schritt veranlasste Übergang ändert nach fachlicher Prüfung den gespeicherten Status.

### FALL-AK-09

Ein abgeschlossener Fall bleibt bei gültiger Berechtigung lesbar. 
Eine neue erfolgreiche Einreichung erzeugt einen separaten Fall; 
Screen 01 öffnet den alten Fall dabei nicht wieder.

### FALL-AK-10

Jeder der drei Gründe aus FALL-05 führt beim Eintritt in die erforderliche Prüfung eines aktiven Falls zu «Mitarbeiterprüfung erforderlich» mit passendem intern gespeichertem Hinweis, auch während automatischer Wiederholungen und bei mehreren gleichzeitigen Gründen. Eine anschliessende bewusste Mitarbeiterentscheidung zum direkten Wechsel auf «In Bearbeitung» folgt FALL-06, eine Entscheidung zur Wiedervorlage oder deren Löschung FALL-11. Derselbe bereits berücksichtigte Grund löst ohne neue Erkenntnisse keinen sofortigen Rückwechsel aus. Ein bloss ausstehender Versuch ohne Fehler erzeugt keinen Problemhinweis. Ein nach Abschluss festgestelltes Versandproblem eröffnet den Fall nicht wieder.

### FALL-AK-11

«Letzte Aktion des Mieters» folgt FALL-08. Neue angenommene Mieter-Nachrichten aktualisieren den Wert; Wiederholungen derselben Nachricht, reine Lesezugriffe und interne bzw. System-/Verwaltungsaktionen tun dies nicht.

### FALL-AK-12

Ein Mitarbeiter kann den fachlichen Abschluss nach FALL-07 bestätigen. Das System kann einen Fall ohne zusätzliche Einzelfreigabe abschliessen, wenn eine gespeicherte Mieter-Nachricht im aktuellen Fallzusammenhang eindeutig die Behebung und fehlenden weiteren Hilfebedarf bestätigt oder wenn eine hinterlegte Fachregel eindeutig keinen weiteren Bearbeitungsbedarf der Verwaltung ergibt. Bestehende verpflichtende menschliche Prüfungen bleiben wirksam. Beide Abschlussquellen führen zum selben Status «Abgeschlossen», erhalten Fall und Historie, sperren neue Nachrichten; der Abschlussstatus erzeugt keine Benachrichtigung. Quelle, Grund und auslösende Grundlage bleiben nachvollziehbar; Wiederholungen duplizieren den Abschluss nicht.

Ein Mitarbeiterabschluss ist ohne zusätzliches Begründungsfeld und ohne Pflichtmemo möglich. Der erfolgreiche Abschluss speichert intern «Vom Mitarbeiter geprüft: keine weitere Bearbeitung erforderlich.» mit Mitarbeiter, Zeitpunkt und Abschlussquelle; die bewusste Bestätigung ist die Grundlage. Der Vermerk erzeugt keine zusätzliche Nachricht oder Memo-Speicherung. Bei einem Systemabschluss werden der tatsächlich geprüfte Systemgrund und dessen Grundlage gespeichert. Ein freiwilliges Memo bleibt eine separate, vor dem Abschluss gespeicherte Dokumentation. Abbrechen oder ein fehlgeschlagener Abschluss erzeugen keinen erfolgreichen Abschlussnachweis.

### FALL-AK-13

Eine widersprüchliche Nachricht wie «Die erste Störung ist behoben, aber es läuft weiterhin Wasser aus» genügt nicht für «behoben, keine weitere Hilfe nötig». Das Wort «Glühbirne» ohne gesicherte Zuordnung zur Eigenverantwortung des Mieters, eine niedrige Dringlichkeit oder ein technischer Fehler genügt ebenfalls nicht zum Systemabschluss. Bei unklarer fachlicher Einordnung erfolgt Mitarbeiterprüfung. Der angenommene Fall wird bei fehlendem Verwaltungsbedarf abgeschlossen und nicht verworfen.

### FALL-AK-14

Kostenwirksame Massnahmen, verbindliche externe Aufträge wie ein Technikeraufgebot, sehr dringliche oder schwerwiegende Fälle sowie starke oder eskalierte Mieterbeschwerden lösen die menschliche Entscheidung nach FALL-10 aus. Ein aktiver Fall erhält bis zur Entscheidung «Mitarbeiterprüfung erforderlich» mit internem Grund. Ohne die erforderliche Mitarbeiterentscheidung erfolgen weder verbindliche Auslösung noch Systemabschluss. Ein unbekannter Preis und eine spätere Nachricht «behoben» umgehen den offenen Prüfbedarf nicht.

### FALL-AK-15

Eine starke Beschwerde kann Mitarbeiterprüfung erfordern, obwohl keine akute technische Gefahr vorliegt. Sie wird nicht allein aufgrund ihres Tons als «Kritisch» eingestuft. Eine manuelle Dringlichkeit bleibt geschützt; sie hebt einen unabhängigen Prüfbedarf nicht auf. Freigaben sind mit handelndem Mitarbeiter, Zeitpunkt, Grund und konkreter Handlung nachvollziehbar und gelten nicht pauschal für Folgehandlungen. Ohne verpflichtende menschliche Prüfung bleiben die vereinbarten Systemabschlüsse aus FALL-07 möglich.

### FALL-AK-16

Nur Mitarbeitende können die Wiedereröffnung über die vorgesehene UI3-Aktion anfordern. Versuche ohne berechtigte Mitarbeiterentscheidung werden abgelehnt. Camunda veranlasst die Rückkehr in die aktive Phase. Case-ID und bestehende Historie bleiben erhalten. Zeitpunkt und Mitarbeiteridentität sind nachvollziehbar. Bis zur bestätigten Wiedereröffnung bleibt die Nachrichtensperre wirksam. Danach gelten die Regeln für aktive Fälle.

Nach Abschluss und anschliessender Wiedereröffnung darf ein verspätetes automatisches Ergebnis aus der vorherigen Bearbeitung den Fall weder erneut abschliessen noch dessen Status, Dringlichkeit oder Kommunikation ändern. Auch ein altes Timerereignis bleibt unwirksam. Die Prüfung berücksichtigt den wiedereröffneten aktuellen Fallstand; bestehende historische Einträge bleiben erhalten. Die konkrete technische Durchsetzung wird im Integrationsvertrag festgelegt.

### FALL-AK-17

Ein berechtigter Mitarbeiter kann eine Wiedervorlage in Tagen oder als Datum setzen und später in UI3 ändern oder löschen. Setzen und Ändern führen zu «Wartet auf Wiedervorlage»; der gespeicherte Termin ist in UI3 und in der sortierbaren UI2-Spalte sichtbar. Löschen entfernt den aktuellen Termin, beendet die Wartezeit und führt zu «In Bearbeitung». Camunda führt den Timer im bestehenden Fallprozess. Am wirksamen Termin erhält der aktive Fall «Mitarbeiterprüfung erforderlich». Ein überholter, gelöschter oder wiederholter Timer löst keine zusätzliche Wiedervorlage aus. Nach Abschluss kann ein Timer den Fall nicht wiedereröffnen. Einstellungsänderungen werden gegen konkurrierende Änderungen geprüft; Historie und Mitarbeiteridentität bleiben nachvollziehbar.

### FALL-AK-18

Bei laufender Wiedervorlage eine Mieternachricht speichern und das Ergebnis der automatischen Auswertung zurückhalten. Camunda beendet die Wartezeit. Der Fall erhält ohne aktuellen Termin «Mitarbeiterprüfung erforderlich», und die Nachricht ist bereits im Verlauf sichtbar. Beim konkurrierenden Timerablauf und bei Wiederholung desselben Nachrichtenereignisses entsteht genau eine Mitarbeiteraufgabe für diese Wiedervorlage. Die Case-ID, der führende Fallprozess und eine bereits manuell gesetzte Dringlichkeit bleiben erhalten.

### FALL-AK-19

Bei der passenden Mitarbeiteraufgabe bestätigt der Mitarbeiter «Bearbeitung fortsetzen». Camunda veranlasst «In Bearbeitung». Die bestätigte Entscheidung ist mit Mitarbeiteridentität, Zeitpunkt, geprüftem Fallstand und den berücksichtigten Prüfgründen nachvollziehbar. Ein internes Memo oder eine verspätete Auswertung derselben Erkenntnisse ändert den Status nicht. Gleichzeitige oder wiederholte Bestätigungen derselben Aufgabe lösen höchstens einen wirksamen Übergang aus. Ein neuer Prüfgrund kann eine neue Mitarbeiteraufgabe auslösen.

### FALL-AK-20

«Bearbeitung fortsetzen» sowie Setzen, Ändern und Löschen der Wiedervorlage sind jeweils mit und ohne interne Begründung möglich. Eine eingegebene Begründung wird nur zusammen mit der erfolgreich bestätigten Aktion gespeichert und bleibt mit Änderung, Mitarbeiter und Zeitpunkt intern nachvollziehbar. Nach Terminlöschung bleibt die zugehörige Begründung erhalten. Abbrechen, Fehler und Konflikte speichern weder Aktion noch Begründung; wiederholte Aufrufe erzeugen keinen doppelten Nachweis. Die Begründung erzeugt keine separate Kommunikationsnachricht oder Memo-Speicherung und fehlt in sämtlichen Mieterausgaben, E-Mails und im Kommunikations-LLM-Kontext gemäss KOM-AK-11. Bestehende Status-, Timer- und menschliche Entscheidungsregeln gelten auch bei leerer Begründung.

### FALL-AK-21: Mitarbeiterprüfung bleibt unter menschlicher Kontrolle

Die folgenden Fälle werden jeweils mit ursprünglich systemseitigem Prüfbedarf und mit Prüfbedarf aus einer menschlichen Entscheidung geprüft:

1. Bei «Mitarbeiterprüfung erforderlich» eine neue Mieternachricht speichern. Neubewertung und gegebenenfalls Einzelprüfung offener Fragen finden statt; dieselbe Mitarbeiteraufgabe und der Status bleiben bestehen.
2. Der Mieter schreibt «Alles klar, der Fall ist abgeschlossen». Auch bei eindeutig erkannter Behebung oder fehlendem Verwaltungsbedarf bleiben Fall und Mitarbeiteraufgabe offen. Dasselbe gilt nach Beantwortung aller Rückfragen oder scheinbarem Wegfall des bisherigen Prüfgrundes.
3. Einen automatischen Abschluss vorbereiten, dann den Fall vor dessen Speicherung zur Mitarbeiterprüfung übergeben. Das verspätete Ergebnis darf weder den Status ändern noch die Aufgabe beenden. Wiederholungen und alte Timer umgehen den Schutz ebenfalls nicht.
4. Ein berechtigter Mitarbeiter bestätigt am aktuellen Fallstand Fortsetzung, Wiedervorlage oder Abschluss. Nur die bestätigte Aktion veranlasst den jeweiligen Übergang; Abbruch, veraltete Aufgabe oder Konflikt lassen die aktuelle Prüfung bestehen. Ein späteres Ergebnis darf die bestätigte Entscheidung nicht zurücknehmen.

KOM-AK-17 prüft den durchgängigen Nachrichtenempfang in allen aktiven Status. DRING-AK-09 und DRING-AK-10 prüfen die zulässige Neubewertung bei geschützter Mitarbeiterentscheidung.

### FALL-AK-22: Mitarbeiterabschluss bei laufender Auswertung und veraltetem Fallstand

1. Neue Mieternachricht speichern und deren KI-Auswertung anhalten. Ein Mitarbeiter bestätigt den Abschluss am aktuellen Fallstand einschliesslich dieser Nachricht. Der Abschluss gelingt ohne Warten auf das Modell; Nachricht und Verlauf bleiben erhalten, es entsteht kein Abschlussmailauftrag.
2. Dieselbe Abschlussaktion aus einem Stand vor der neuen Nachricht senden. Ablehnung vor dem User-Task-Abschluss: dieselbe Aufgabe bleibt offen, kein erfolgreicher Abschlussnachweis und kein Abschlussmailauftrag.
3. Nach bestätigtem User-Task-Abschluss, aber vor fachlichem Abschluss eine weitere Nachricht oder relevante Auswertung speichern. Der Abschluss wird nicht gespeichert; der Prozess erreicht erneut Mitarbeiterprüfung mit genau einer neuen Aufgabe und neuem Aufgabenschlüssel. Die alte Abschlussfreigabe und alte Browseraktionen dürfen sie nicht abschliessen. Die neue Aufgabe verlangt eine bewusste Entscheidung am aktualisierten Stand.
4. Konfliktmeldung beziehungsweise deren Verarbeitung wiederholen. Keine weitere Mitarbeiteraufgabe, kein zweiter Konfliktnachweis für denselben Vorgang, kein Abschlussmailauftrag. Empfang neuer Mieternachrichten bleibt möglich.
5. Abschluss und KI-Ergebnis gleichzeitig speichern lassen: Wird zuerst eine relevante Auswertung wirksam, muss die ältere Mitarbeiterentscheidung erneut geprüft werden; wird zuerst der Abschluss wirksam, darf das alte Ergebnis nichts mehr am Fall ändern. Dasselbe gilt für verspätete Ergebnisse nach Wiedereröffnung gemäss FALL-AK-16.
6. Vorübergehenden Speicherfehler und verlorene Job-Abschlussbestätigung getrennt prüfen. Der technische Fehler allein löst keinen fachlichen Konfliktpfad aus. Ein bereits gespeicherter identischer Abschluss wird beim Retry bestätigt, ohne erneute Mitarbeiterprüfung, Wiedereröffnung oder zusätzlichen logischen Mailauftrag.

Diese Prüffälle beschreiben Anforderungen an die spätere Backend-/Camunda-Integration, keine bereits ausgeführten Laufzeittests.

### FALL-AK-23: Gemeinsame Voraussetzungen des Systemabschlusses

Beide Gründe jeweils in «In Abklärung» und «Wartet auf Mieterantwort» mit vollständigen Belegen prüfen. Dieselben Vorschläge in jedem anderen Bearbeitungsstatus dürfen keinen automatischen Abschluss auslösen. Zusätzlich offene Mitarbeiterentscheidung nach FALL-10, offene Objektzuordnung, Analysefehler und klärungsbedürftigen Versand jeweils einzeln prüfen: keine Freigabe. Eine frühere Bearbeitungsentscheidung oder niedrige manuelle Dringlichkeit umgeht diese Grenzen nicht. Bestehende Mitarbeiteraufgaben und Wartephasen werden nicht dupliziert oder verdrängt.

### FALL-AK-24: Belegte Behebung des gesamten Anliegens

Die vier Beispiele zum Abschlussgrund «Problem behoben» sowie «Danke», Schweigen, «Bitte schliessen» und eine mehrdeutige Bestätigung gegen einen versionierten Evaluationsbestand prüfen. Nur eine eindeutige Behebung des gesamten offenen Sachverhalts ohne weiteren Hilfebedarf kann den Grund erfüllen. Bei zwei Teilproblemen genügt die Behebung eines Problems nicht. Spätere widersprechende Nachrichten verhindern den Abschluss auf alter Grundlage. Bei eindeutig erledigtem Gesamtanliegen dürfen gegenstandslos gewordene Rückfragen den erlaubten Abschluss nicht allein blockieren; ihr Antwortbedarf endet durch Abschluss, ohne eine inhaltliche Beantwortung zu erfinden.

### FALL-AK-25: Freigegebene und vollständig anwendbare Zuständigkeitsregel

Eine ausdrücklich für Systemabschluss freigegebene Testregel mit Kennung, Version und Geltungsbereich gegen passende sowie abweichende Fälle prüfen. Fehlende Voraussetzungen, unbekannte oder nicht mehr gültige Regelreferenz, anderer Geltungsbereich, widersprüchliche Quellen, eine Ausnahme, ein begründeter Mietereinwand und ein nicht abgedecktes Teilproblem erlauben keinen automatischen Abschluss. «Licht defekt» ohne weitere Angaben und eine beschädigte Fassung dürfen nicht allein wegen des Stichworts einer Leuchtmittelregel zugeordnet werden. Ohne geeignete freigegebene Regel ist der Grund nicht anwendbar. Erfolgreiche Anwendung hält Regel und Belege fest und behauptet keine Reparatur.

### FALL-AK-26: Aktualität, Nachweis und wiederholte Ausführung

Zwischen Empfehlung, automatischer Veröffentlichung und Abschlussspeicherung jeweils eine neue Mieternachricht, eine Mitarbeiterentscheidung oder eine Änderung der gültigen Regelgrundlage einspielen. Kein veralteter Vorschlag darf dadurch wirksam werden. Eine noch nicht ausgewertete neue Nachricht blockiert den Systemabschluss auf alter Grundlage; im Gegensatz dazu gelten für bewusste Mitarbeiterabschlüsse FALL-AK-22 und die dortige Aktualitätsprüfung. Doppelte und bereits erfolgreich verarbeitete Ergebnisse erzeugen weder zusätzlichen Abschluss noch Mailauftrag oder einen künstlichen Prüfgrund. Fremde, unbekannte oder unpassende Belegreferenzen und ein hoher Modell-Sicherheitswert ohne Beleg ersetzen keine gültige Grundlage. Nach erfolgreichem Abschluss gespeicherter Grund, Belege und gegebenenfalls Regelversion sind nachvollziehbar. Laufzeit- und Evaluationsergebnisse sind bei Umsetzung gesondert nachzuweisen; diese Prüfkriterien sind noch keine ausgeführten Tests.

### FALL-AK-27: Versionsgebundene Wiedervorlage bei Mieterkontakt

Nachricht bei blockiertem LLM speichern: Termin und Timer enden, genau eine
Mitarbeiterprüfung beginnt vor dem KI-Ergebnis. Späteres Ergebnis ergänzt
höchstens dieselbe Aufgabe. Timer und Kontakt in beiden Reihenfolgen sowie
wiederholt zustellen: eine logische Prüfung, keine doppelte Aufgabe.

Terminversion A durch eine bewusste Entscheidung am aktuellen Fallstand durch B
ersetzen; verzögerten Kontakt/Timer für A zustellen: B und sein Timer bleiben
bestehen. Kontaktzustellung und Terminänderung auch unmittelbar am Call-Abbruch
konkurrieren lassen; kein Abbruch von B durch A. Ein neuer Kontakt nach B hebt B
hingegen nach derselben Regel auf. Abschluss vor und während der Verarbeitung
sowie späteres Eintreffen nach Wiedereröffnung prüfen: keine Reaktivierung.
Dies sind künftige Integrationsprüfungen, keine bereits ausgeführten Laufzeittests.

### FALL-AK-28: Wiedereröffnung mit neuem Prozessdurchlauf

Berechtigte Wiedereröffnung jeweils mit und ohne aktuellen Prüfbedarf prüfen:
neue führende Instanz, gleiche Case-ID und erhaltene Historie; direkter Einstieg
in Mitarbeiterprüfung beziehungsweise Bearbeitung ohne Erstklassifikation.
Vor Commit bleibt der Fall geschlossen; danach ist der neue Nachrichteneingang
verfügbar. Doppelte Bestätigung, verlorene Startantwort und doppelte Instanzstarts
bewirken nur einen neuen aktiven Durchlauf. Unberechtigter Auftrag, aktiver Fall
oder nicht beendete Vorgängerinstanz darf keine Zuordnung überschreiben.

Alte Timer, Ergebnisse, User-Task-Aktionen und Antwortbedarfe bleiben unwirksam.
Abbruch/technischer Fehler erzeugt keine erfolgreiche Wiedereröffnung; wiederholter
Commit bleibt idempotent. Eingang einer neuen Nachricht direkt nach Aktivierung
verarbeitet nur die neue Instanz. Dies sind spätere Integrationsprüfungen,
keine bereits ausgeführten Laufzeittests.

### FALL-AK-29: Externe Wartephase

Eintritt nur durch berechtigte Mitarbeiteraktion aus «In Bearbeitung» prüfen;
keine Umgehung einer offenen Mitarbeiterprüfung. Kein externer Auftrag und keine
inhaltliche Nachricht durch den Eintritt, optionales Memo ohne Statuswirkung.
Fortsetzen, Wiedervorlage und Abschluss jeweils mit aktuellem Fallstand prüfen.
Neue Mieternachricht ohne zwingenden Prüfbedarf lässt die Wartephase bestehen;
neuer zwingender Prüfbedarf führt genau einmal zur Mitarbeiterprüfung.
Memo und externe Rückmeldung allein beenden keine Aufgabe. Systemabschluss und
automatische Rückkehr in Abklärung bleiben gesperrt. Gleichzeitige Mitarbeiter-
und Prüfaktionen sowie alte Ereignisse nach Abschluss/Wiedereröffnung prüfen.
Dies sind geplante Integrationsprüfungen, keine ausgeführten Laufzeittests.

### FALL-AK-30: Berechnung und Fälligkeit der Wiedervorlage

«In 3 Tagen» und festes Datum mit identischem Zieldatum ergeben denselben
08:00-Uhr-Termin in Europe/Zurich. Monats-/Jahreswechsel, Wochenende, Feiertag
sowie Wechsel zwischen Sommer- und Winterzeit prüfen. Keine Verschiebung auf
Arbeitstage und keine Berechnung als 72 Stunden. Heute vor 08:00 Uhr ist zulässig,
ab 08:00 Uhr nicht; vergangene Termine werden ohne Status-/Terminänderung abgelehnt.
Eine andere Browserzeitzone darf das Ergebnis nicht verändern.
Wiederholung nach Mitternacht behält den bereits angenommenen Zeitpunkt.
Verzögerte Aktivierung eines gültig angenommenen, inzwischen fälligen Termins
führt ohne neuen Aufschub zur versionsgeprüften Mitarbeiterprüfung; gelöschte,
ersetzte oder nach Fallabschluss verspätete Timer bleiben wirkungslos.
Dies sind geplante Integrationsprüfungen, keine ausgeführten Laufzeittests.

### FALL-AK-31: Direkter Mitarbeiterabschluss aus dem Mieterwartepfad

Mit offenem Antwortbedarf ohne vorherige Aufhebung, Nachricht oder Kommentar
abschliessen: aktueller Mitarbeiterentscheid führt ohne KI-Neuanalyse zur
Abschlussspeicherung. Erst dann endet Antwortbedarf. Unberechtigter, veralteter
oder falsch zugeordneter Auftrag vor Übernahme lässt den aktuellen Pfad bestehen.
Neue relevante Nachricht nach Übernahme vor Commit: kein Abschluss, genau eine
Mitarbeiterprüfung mit aktueller Grundlage. Laufende KI allein blockiert nicht;
späte Ergebnisse nach Commit bleiben unwirksam. Gleichzeitige Aufhebung,
Call-Wechsel, automatischer Abschluss und doppelte identische Abschlussaufträge
prüfen: keine doppelte Wirkung oder falsche Quellenzuordnung. Technische
Speicherfehler erzeugen nicht allein einen fachlichen Konflikt. Dies sind geplante
Integrationsprüfungen, keine ausgeführten Laufzeittests.

### FALL-AK-32: Prüfbedarf ohne Mieternachricht

Während «Wartet auf Mieterantwort» einen bestätigten neuen Prüfgrund ohne neue
Mieternachricht oder KI-Auswertung melden: genau eine Mitarbeiterprüfung, offener
Antwortbedarf bleibt erhalten. Bei bereits offener Prüfung dieselbe Aufgabe
anreichern. Doppelte Meldungen und bereits berücksichtigte Gründe ohne neue
Erkenntnis erzeugen keine neue Prüfung. Ein technischer Retry allein ändert den
Status nicht. Gleichzeitig eintreffende Gründe sowie Mitarbeiterabschluss,
Aufhebung, Call-Wechsel und spätere Wiedereröffnung prüfen: alte Zuordnungen
bleiben unwirksam. Nach Abschluss nur interner Hinweis, keine neue Prozessinstanz.
Dies sind geplante Integrationsprüfungen, keine ausgeführten Laufzeittests.

### FALL-AK-33: Prüfbedarf unterbricht Bearbeitung und Wiedervorlage

Neuen zwingenden Prüfbedarf in beiden Phasen ohne Mieternachricht melden:
Bearbeitungsaufgabe wird abgelöst beziehungsweise Wiedervorlage samt Timer beendet,
Termin entfernt und genau eine Mitarbeiterprüfung bereitgestellt. Antwortbedarf
und Historie bleiben erhalten. Alte Aufgabenaktionen und späterer Timerablauf
bleiben unwirksam. Gleichzeitigen Timer, Kontakt und Prüfbedarf sowie doppelte
Meldungen prüfen: dieselbe Prüfung ergänzen, keine zweite Aufgabe. Bereits
berücksichtigte Gründe ohne neue Erkenntnis ändern nichts. Neuere Terminversion,
Mitarbeiterentscheidung und abgeschlossener/wiedereröffneter Fall bleiben vor alten
Meldungen geschützt. Dies sind geplante Integrationsprüfungen, keine ausgeführten
Laufzeittests.

### FALL-AK-34: Daten ergänzen in allen aktiven Status

Jede der vier freigegebenen Aktionsarten in jedem der sechs aktiven Status prüfen:
fachliche Daten werden korrekt gespeichert, dieselbe Aufgabe beziehungsweise
Wartephase bleibt bestehen; Wiedervorlagetermin und Timer werden nicht beendet.
Informationsnachrichten erledigen keine offenen Fragen, Memos bleiben intern und
manuelle Dringlichkeit bleibt vor späteren KI-Ergebnissen geschützt. Neuen
zwingenden Prüfbedarf aus geänderten Daten separat prüfen: bestehender Prüfpfad,
keine pauschale Statusänderung durch jede Nebenaktion. Vor Aktivierung, nach
Abschluss, bei unerreichbarem Camunda, fehlender Berechtigung oder veraltetem
Fallstand werden unzulässige Aktionen auch bei direktem Zugriff abgewiesen.
Dies sind geplante Integrationsprüfungen, keine ausgeführten Laufzeittests.

## Offene Entscheidungen und Weiterentwicklung

- Konkrete Case-ID-Darstellung und Beziehung zur technischen Prozessreferenz.
- Technische Umsetzung der bestätigten Terminberechnung (Kalendertage, 08:00 Uhr Europe/Zurich), Zuordnung der bewussten Warteentscheidung zum geprüften Fallstand sowie Koordination von Timer, Nachrichteneingang, Terminänderung, Löschung und Abschluss nach FALL-11.
- Konkrete Übergangsbedingungen, technische Statuswerte und Mapping der vereinbarten Bearbeitungsstatus aus FALL-05 zum BPMN-Modell; Erkennungsregeln, Grenzfallbeispiele und technische Durchsetzung der menschlichen Entscheidungsgrenzen aus FALL-10.
- Technische Durchsetzung und Evaluation der bestätigten Systemabschlussregeln aus FALL-07, konkreter freigegebener Katalog für mieterseitige Eigenverantwortung sowie Veröffentlichungsregeln und Fehlerbehandlung bei automatischer Antwort vor Abschluss. Die beiden Gründe, ihre Nachweise und die Beschränkung auf «In Abklärung» beziehungsweise «Wartet auf Mieterantwort» sind bestätigt. Weitere automatische Gründe benötigen eine gesonderte fachliche Entscheidung.
- Technische Koordination von Annahme, Prozessstart, Übergabe der Mitarbeiterentscheidung, Statusübernahme und Nachrichtensperre. Dazu gehören Aufgabenzuordnung, Verhalten bei unklarer Camunda-Antwort, Wiederholungsschutz und Aufbewahrungsdauer.
- Technische Umsetzung der bestätigten UI3-Zuordnungsänderung nach FALL-04, einschliesslich Auswahlvorschlägen und Freitext, Berechtigungsprüfung, Konflikten und nachvollziehbarer Speicherung; weitere Backoffice-Korrekturen sind gesondert festzulegen.
- E-Mail-Eingangsvertrag sowie spätere Regelungen für Archivierung, Löschung oder Zusammenführung; technische Umsetzung des bestätigten neuen Prozessdurchlaufs bei mitarbeiterseitiger Wiedereröffnung; Bedienung, Zielstatus und optionale Begründung als Memo sind unter FALL-07 vereinbart.

Änderungen an diesen fachlichen Regeln werden hier gepflegt. Kommunikationsregeln bleiben in [fallkommunikation.md](fallkommunikation.md), Darstellung und Bedienung in den Screen-Spezifikationen. Bei Umsetzung eines bislang offenen Punktes werden die betroffenen Use-Cases und gegebenenfalls Architekturentscheidungen gezielt fortgeschrieben.

### Nachweis gelöschter Wiedervorlagen – Präzisierung vom 13.10.2026

Das interne Löschereignis enthält den vorherigen Termin und den neuen Zustand, beispielsweise «Wiedervorlage gelöscht: bisher 20.10.2026 → keine Wiedervorlage», mit Änderungszeitpunkt und optionaler interner Begründung. Dies gilt auch, wenn kein älteres Setzereignis vorhanden ist. Eine Wiederholung derselben erfolgreichen Aktion erzeugt keinen weiteren Eintrag; ohne vorhandenen Termin erzeugt eine neue Löschaktion keinen fingierten Löschvorgang.

### FALL-AK-35: Mitarbeiterrückfrage löst automatische Abklärung ab

Geplante Prüfungen, noch kein ausgeführter Backend-Test:

- Rückfrage mit Antwortbedarf in «In Abklärung»: genau eine externe Nachricht,
  offener Antwortbedarf, Status «Wartet auf Mieterantwort» und ein Versandauftrag;
  der Prozess setzt im Mieterwartepfad fort, ohne auf SMTP zu warten.
- Reine Information oder nicht veröffentlichter Entwurf: Status und Abklärung bleiben.
- Verzögerte KI-Ergebnisse nach Übernahme: keine Veröffentlichung und kein Abschluss;
  dies auch unmittelbar vor Katalogrückfrage, automatischer Antwort oder Abschluss prüfen.
- Automatische Veröffentlichung zuerst wirksam: veralteten Mitarbeiterauftrag
  ohne zusätzliche Nachricht zurückweisen; gespeicherte Nachricht erhalten.
- Zwingender Prüfbedarf vor beziehungsweise nach Veröffentlichung: kein Übergang
  entgegen der Mitarbeiterpriorität; bereits gespeicherte Nachricht bleibt erhalten.
- Retry, falsche Berechtigung, alter Durchlauf und konkurrierender Statuswechsel:
  keine doppelten Wirkungen und kein Überschreiben des aktuellen Zustands.

### FALL-AK-36: Direkter Mitarbeiterabschluss aus «In Abklärung»

Geplante Prüfungen, noch keine ausgeführten Backend-Tests:

- Aktuellen Fall ohne Nachricht oder Kommentar während laufender KI-Auswertung
  abschliessen: «Abgeschlossen», Antwortbedarf beendet, keine zusätzliche Mailpflicht.
- Neue Mieternachricht, Prüfhinweis, automatische Veröffentlichung oder andere
  Mitarbeiterentscheidung vor Abschlusscommit: veralteten Auftrag ablehnen,
  aktuellen Stand anzeigen und erneute bewusste Entscheidung verlangen.
- Mitarbeiterabschluss zuerst gespeichert: verspätete Analyse-, Veröffentlichungs-
  und Abschlussjobs bleiben wirkungslos, auch vor Beendigung der Camunda-Aktivitäten.
- Wiederholung nach erfolgreichem Commit und technischem Übergabefehler: genau ein
  Abschluss; Prozessbeendigung zuverlässig nachholen, keine Nachricht hinzufügen.
- Fehlende Berechtigung, falscher Prozessbezug oder alter Auftrag nach Wiedereröffnung:
  keine Änderung des aktuellen Falls; bestehende Nachrichten und Mailpflichten erhalten.

### FALL-AK-37: Direkte Wiedervorlage aus «In Abklärung»

Geplante Prüfungen, noch keine ausgeführten Backend-Tests:

- Während laufender KI einen gültigen Termin setzen: direkt «Wartet auf
  Wiedervorlage», genau eine Terminversion und ein wirksamer Camunda-Timer.
- Bekannte Prüfgründe bewusst berücksichtigen, offene Mieterfragen erhalten;
  daraus keine pauschale Handlungs- oder Abschlussfreigabe ableiten.
- Verspätete KI- und Veröffentlichungsjobs nach Terminsetzung: keine Wirkung.
- Ungültiger Termin, fehlende Berechtigung, falscher Durchlauf oder veralteter
  Fallstand: aktuelle Bearbeitung und Daten unverändert lassen.
- Neue Mieternachricht beziehungsweise neuer zwingender Prüfbedarf nach
  Termincommit, auch vor Aktivierung des Warteaufrufs: Termin aufheben und
  genau eine Mitarbeiterprüfung; keine Wiederherstellung beim Einstieg.
- Retry und verzögerte Übergabe: ursprünglichen Termin und Version übernehmen,
  keine doppelte Benachrichtigung; inzwischen fälligen Termin sofort behandeln.
- Timerablauf, Terminänderung, Löschen und Abschluss verwenden weiterhin die
  bestehenden Fortsetzungen; alte Marker wirken nicht auf spätere Wiedervorlagen.

### FALL-AK-38: Wiedervorlage aus Mieterwartephase und Terminlöschung

Geplante Prüffälle; noch kein ausgeführter Laufzeitnachweis:

- Bei offenen Rückfragen einen gültigen zukünftigen Termin setzen: Status
  «Wartet auf Wiedervorlage», ein Timer, unveränderte Antwortbedarfe.
- Termin löschen: «In Bearbeitung», kein Termin/Timer, Rückfragen weiterhin offen;
  kein automatischer Rückwechsel und keine Wiederaufnahme des alten Wartepfads.
- Mieternachricht nach Terminsetzung (auch während der Übergabe): Termin aufheben,
  genau eine Mitarbeiterprüfung; nicht auf vollständige Antwort oder KI warten.
- Terminablauf ohne Nachricht und neuer zwingender Prüfbedarf führen gemäss FALL-11
  zur Mitarbeiterprüfung. Alte Timer dürfen nach Löschung nicht mehr wirken.
- Veralteten Auftrag vor Speicherung ablehnen, bisherigen Pfad erhalten.
  Erfolgreiche Wiederholung ohne doppelte Wirkung; technische Fehler Retry/Incident.
- Auswertung vor Terminsetzung starten und erst danach beenden: keine alte
  Publikation, kein Statuswechsel und kein Abschluss. Ereignisse zwischen Commit
  und Ablösung des Reply-Calls dürfen weder verloren gehen noch den Termin erneuern.

### FALL-AK-39: Mitarbeiterrückfrage während externer Wartephase

Geplante Prüffälle; noch kein ausgeführter Laufzeitnachweis:

- Rückfrage mit Antwortbedarf veröffentlichen: Nachricht und Antwortbedarf sind
  gespeichert; Status, Schlüssel und offene externe Warteaufgabe bleiben erhalten.
- Danach den letzten offenen Antwortbedarf aufheben. Der Status bleibt «Wartet auf externe Rückmeldung».
  Die offene Warteaufgabe hat weiterhin denselben Schlüssel.
- Reine Information senden: kein neuer Antwortbedarf und keine Statusänderung.
- Mieter antwortet ohne neuen zwingenden Prüfbedarf: externe Wartephase bleibt.
  Neuer zwingender Prüfbedarf führt über den bestehenden Weg zur Mitarbeiterprüfung.
- Bewusst «Bearbeitung fortsetzen», danach Rückfrage veröffentlichen:
  «In Bearbeitung» und anschliessend «Wartet auf Mieterantwort», sofern kein
  vorrangiger Prüfbedarf besteht. Alte offene Fragen allein lösen keinen Wechsel aus.
- Konkurrierende Fortsetzung oder Abschluss: alten unveröffentlichten Auftrag
  ablehnen; eine zuvor gespeicherte Nachricht erhalten. Wiederholung ohne Duplikat
  oder zusätzliche Mailpflicht. Kein Abschluss der Warteaufgabe durch Senden.

### FALL-AK-40: Direkte Mitarbeiterübernahme aus Abklärung

Geplante Prüffälle; noch kein ausgeführter Laufzeitnachweis:

- Ohne zwingenden Prüfbedarf übernehmen: «In Bearbeitung», genau eine aktuelle
  Bearbeitungsaufgabe, automatische Abklärung abgelöst.
- Mit zwingendem Prüfbedarf übernehmen: «Mitarbeiterprüfung erforderlich»;
  Gründe bleiben offen, keine direkte Bearbeitungsfreigabe.
- Neuer zwingender Prüfbedarf zwischen Speicherung und Mitarbeitereintritt:
  Mitarbeiterprüfung statt Bearbeitung, keine verlorene Meldung/doppelte Aufgabe.
- Alte KI-Auswertung nach Übernahme abschliessen lassen: keine Nachricht,
  kein Statuswechsel und kein Abschluss; Schutz bereits ab Speicherung.
- Veralteten/unberechtigten Auftrag ablehnen, laufenden Pfad erhalten.
  Erfolgreichen Auftrag wiederholen: keine doppelte Wirkung und keine neue Mailpflicht.
- Offene Rückfragen und manuelle Dringlichkeit erhalten; späteren Fallstand nicht
  mit einem alten Übernahmeauftrag überschreiben.

### FALL-AK-41: Prüfbedarf unterbricht laufende oder blockierte Automatik

Geplante Prüffälle; noch kein ausgeführter Laufzeitnachweis:

- Bei laufendem «Vorgehen bestimmen» neuen zwingenden Prüfbedarf bestätigen:
  automatische Aktivität abbrechen und genau eine Mitarbeiterprüfung erreichen.
- Denselben Ablauf bei technischem Retry und bei Incident/blockiertem KI-Job
  prüfen: kein Warten auf LLM-Ergebnis, Retry oder technische Reparatur.
- Nach Bestätigung verspätete Worker-Ergebnisse zustellen: keine Veröffentlichung,
  kein automatischer Statuswechsel oder Abschluss; bereits veröffentlichte
  Nachrichten und zugehörige Mailpflicht bleiben bestehen.
- Grund während eines Aktivitätswechsels bestätigen: Unterbrechung geht nicht
  verloren. Wiederholungen und gleichzeitig eintreffende Gründe ergänzen dieselbe
  Prüfung; kein zweiter Staff-Call und keine zweite Aufgabe.
- Bestehende Mitarbeiterprüfung ergänzen; alte/bereits berücksichtigte Erkenntnis
  ohne neue Grundlage und technischer Fehler allein erzeugen keine neue Prüfung.
- Konkurrierenden Abschluss prüfen: bestätigt gespeicherter Prüfbedarf sperrt
  automatischen Abschluss; bereits wirksamer Abschluss bleibt abgeschlossen.
  Alte Marker wirken nach Wiedereröffnung nicht auf den neuen Durchlauf.

### FALL-AK-42: Gemeinsamer Automatik-Teilprozess und Unterbrechung

Strukturelle Vereinfachung 0.31, keine Änderung fachlicher Statusregeln.
Geplante Laufzeitprüfungen zusätzlich zu FALL-AK-35 bis FALL-AK-41:

- INITIAL führt nach Registrierung zur Abklärung; erneuter Einstieg nach
  Mieterantwort (QUESTION/CLOSE) erhält den Status und prüft aktuelle Grundlage.
- Während jedes automatischen Schritts einschliesslich Publikation und Abschluss
  bestätigte Rückfrage, Übernahme, Wiedervorlage oder neuen zwingenden Prüfbedarf
  zustellen: gemeinsames Randereignis beendet genau den zugehörigen Call.
  Prüfvorrang und bestehende Fortsetzungen gelten auch bei Retry/Incident.
- Nachrichteneingang bleibt im Hauptprozess aktiv; aktuelle Auswertung wird an
  die registrierte Kindinstanz geliefert, auch wenn die Nachricht vorher eintraf.
- Call-Abbruch liefert keine normalen Outputs; Fortsetzung lädt persistierten
  Entscheid. Bereits gespeicherte Antwort und Mailpflicht bleiben erhalten.
- Rennen mit Aktivierung und normalem Call-Ende sowie verspätete Marker prüfen:
  keine verlorene Prüfung, kein zweiter Staff-Call, keine Wirkung auf späteren Lauf.
- Fachlicher Fehler bei Triage oder Vorgehensbestimmung erreicht gemeinsamen
  Prüfpfad. Technischer Fehler allein bleibt Retry/Incident. Veraltete Grundlage
  verwendet weiterhin den lokalen Rückweg; keine automatische Mitarbeiterprüfung
  allein wegen Versionskonflikt im Systempfad.
- Erfolgreicher Systemabschluss beendet nach Rückgabe den aktiven Elternbereich;
  Mitarbeiterabschluss bleibt separat ohne Nachricht möglich. Beide verwenden
  denselben fachlichen Abschlussvertrag mit unterschiedlichen Freigabequellen.

Die 32 wiederholten bedingten Randereignisse an einzelnen Automatikschritten
werden durch ein gemeinsames bedingtes Randereignis am Aufruf ersetzt.
Berechtigungen, Fallversionen und Sperren verspäteter Worker bleiben Dienstregeln;
der BPMN-Abbruch allein garantiert keine Unterbrechung externer Aufrufe.

### Präzisierung: Manuelles Nachfragen in der Mieterwartephase (0.32)

Eine manuelle Rückfrage oder Information während «Wartet auf Mieterantwort»
bleibt eine Nebenaktion: kein Statuswechsel, kein Ende oder Neustart des Reply-Aufrufs.
Neuer bestätigter Antwortbedarf ergänzt die offenen Fragen; eine reine Information
ändert sie nicht. Die bestehende Nachrichtenfunktion genügt. Versand, Konflikt-
und Wiederholungsregeln stehen zentral in [KOM-03](fallkommunikation.md#manuelles-nachfragen-während-wartet-auf-mieterantwort),
geplante Prüfungen in KOM-AK-30. Keine automatische Erinnerung oder Antwortfrist.

### Präzisierung: Informationsversand als Nebenaktion (0.33)

Die bestehende Freigabe «Daten ergänzen» wird für reine externe Informationen
über die vorhandenen Sendewege angebunden: StaffQuestionSide während Abklärung,
SMessageSide während Bearbeitung/Prüfung/externer Wartephase, RStaffMessageSide
während Mieterwartephase und WQuestionSide während Wiedervorlage. Ohne neuen
Antwortbedarf bleiben Aufgaben, Status und Wartephasen bestehen. Bestehende
Rückfrageübergänge und separater zwingender Prüfbedarf bleiben unverändert.
Verbindliche Versand-/Konfliktregeln: [KOM-03-Ergänzung](fallkommunikation.md#reine-informationsnachrichten-über-bestehende-sendewege-033)
mit Prüfplan KOM-AK-31. Kein neuer fachlicher Statusübergang.

### FALL-AK-43: Gemeinsamer Auftrag «Falldaten ergänzen»

Geplante Laufzeitprüfungen, keine ausgeführten Nachweise:

- Alle drei Aktionsarten in jedem der sechs aktiven Status: zulässige Änderung,
  gleiche Aufgabe/Status/Wartephase/Timer; keine User-Task-Completion erforderlich.
- Memo bleibt intern und ausserhalb des Kommunikations-LLM-Kontexts; keine Mail.
  Zuordnung wird validiert; relevante alte Auswertungen dürfen nicht weiterwirken.
  Manuelle Dringlichkeit bleibt gegen verspätete Systembewertung geschützt.
- Fehlende Berechtigung, fremder Fall, ungültige Aktionsdaten, falscher Durchlauf,
  ausstehende Aktivierung oder abgeschlossener Fall: keine neue Änderung.
- Veraltete Fallversion/konkurrierender Abschluss: ohne Wirkung ablehnen,
  Eingabe erhalten. Unveränderte Werte gemäss bestehenden Fachregeln behandeln.
- Gleichen erfolgreichen Auftrag wiederholen: kein zweiter Nachweis oder Versand;
  gleiche Operations-ID mit anderen Daten ablehnen. Fremde Identität darf die
  Operations-ID nicht zur Übernahme oder zum Lesen eines fremden Ergebnisses nutzen.
- Timeout nach Commit mit identischer ID wiederholen: gespeichertes Ergebnis erkennen;
  keine falsche Erfolgsmeldung ohne Bestätigung und kein zweiter Schreibvorgang.
- Neuer zwingender Prüfbedarf und erforderliche Mailpflicht werden zuverlässig
  über bestehende Wege nachgeholt. Keine globale Variablenüberschreibung und
  keine Wiederbelebung einer bereits beendeten Bearbeitung durch alte Worker.

### FALL-AK-44: Einmalige Fortsetzung bei konkurrierenden Aktionen

Geplante Laufzeitprüfungen, keine ausgeführten Nachweise:

- Timer und Mieternachricht gleichzeitig: eine Mitarbeiterprüfung, beide Auslöser berücksichtigt.
- Zwei unterschiedliche neue Prüfgründe und wiederholte Zustellung: dieselbe Aufgabe
  ergänzen, kein zweiter Staff-Call; alte berücksichtigte Erkenntnis nicht erneut prüfen.
- Absturz nach Fach-Commit, vor Zustellung: dauerhaften Auftrag nachholen.
  Timeout nach Engine-Annahme: denselben Auftrag wiederholen, keine Doppelwirkung.
- Eigene Übernahme nach Worker-Retry: gleicher START-Anspruch. Andere unbestätigte
  Reservierung: abgleichen statt neuen Call oder fingierten EXISTING-Erfolg erzeugen.
- EXISTING/SUPERSEDED nur bei gesichertem anderem zuständigem Pfad beenden;
  ohne solchen Pfad technische Klärung, kein versehentliches Ende von ActiveCase.
- Veralteten Mitarbeiterentscheid ablehnen; neuen gespeicherten zwingenden Prüfgrund
  nach Versionskonflikt am aktuellen Stand erneut einordnen und zuverlässig zustellen.
- Relevante Änderung gegen Mitarbeiterabschluss und verspätetes KI-Ergebnis prüfen:
  gültiger Abschluss bleibt wirksam, überholte Abschlussgrundlage wird abgelehnt.
- Alter Call-/Durchlauf-/Timerbezug nach Wiedereröffnung darf die neue Bearbeitung
  nicht unterbrechen. Offene Zustellpflichten dürfen bei Phasenwechsel nicht verschwinden.
