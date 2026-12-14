# Benachrichtigungen und Zustellung

**Status:** Zentrale Spezifikation der vereinbarten E-Mail-Benachrichtigungen. Die technische Zustellung ist im integrierten Backend umgesetzt; produktive Betriebsparameter sind noch zu konkretisieren.  
**Stand:** 09.10.2026  
**Geltungsbereich:** Fallanlage, externe Fallkommunikation, sichtbare Status- und Dringlichkeitsänderungen sowie Fallabschluss; PropertyFlow-Services, Versandfunktion und Camunda-Integration.

## Zweck und fachliche Grundlage

Der Mieter erhält eine E-Mail, wenn sich der für ihn sichtbare Fallverlauf ändert. Die E-Mail informiert kurz über die Änderung und führt mit dem persönlichen Link zur Fallansicht. Der vollständige Nachrichtentext bleibt dort. Dies gilt auch für eigene Nachrichten des Mieters. Der Statuswechsel zu «Abgeschlossen» ist ausdrücklich ausgenommen (BEN-05).

Dieses Dokument definiert Auslöser, Mailinhalt und die erforderliche Zuverlässigkeit. Die Architektur des wiederverwendbaren Mieterlinks und seiner Speicherung begründet [ADR-004](../architecture/adr/ADR-004-tokenbasierter-mieterzugriff.md). [Fallverwaltung](fallverwaltung.md) definiert Annahme und Lebenszyklus, [Fallkommunikation](fallkommunikation.md) Sichtbarkeit und Veröffentlichung, [Fallzugriff und Sicherheit](fallzugriff-und-sicherheit.md) den persönlichen Link und seine geschützte Speicherung. Die [Mieteransicht](../frontend/ansicht-01-mieter-fallansicht.md) bildet diese Regeln ab.

PropertyFlow bleibt Eigentümer der fachlichen Daten. Camunda 8 orchestriert die Hintergrundverarbeitung gemäss [ADR-002](../architecture/adr/ADR-002-camunda8-workflow-orchestrierung.md); Browser und Mailversand schaffen keine direkte KI-Chatsitzung. Die [Modulgrenzen](../architecture/module-structure.md) bleiben bestehen. Dieses Dokument bestätigt keine implementierte Zustellung oder ausgeführten Tests.

## BEN-01: Auslöser und Ausschlüsse

Für jedes nachstehend als Auslöser bezeichnete dauerhaft gespeicherte Änderungsereignis wird eine E-Mail-Benachrichtigung veranlasst. Auslöser ist die fachliche Änderung, nicht das Öffnen der Ansicht oder ein technischer Worker-Aufruf.

| Ereignis | E-Mail | Zeitpunkt |
|---|---|---|
| Neues Anliegen angenommen | Ja, Bestätigung mit persönlichem Link | Nach dauerhafter Annahme nach FALL-02. Die Ursprungsmeldung gehört zu dieser Bestätigung und erzeugt keine zusätzliche Nachrichteneingangsmail. |
| Weitere Nachricht des Mieters gespeichert | Ja, auch wenn er sie selbst abgeschickt hat | Nach dauerhafter Speicherung. |
| Externe KI-/Systemnachricht veröffentlicht | Ja | Erst wenn die vollständige Nachricht gespeichert und für den Mieter veröffentlicht ist. |
| Externe Mitarbeiternachricht veröffentlicht | Ja | Nach Speicherung und ausdrücklicher Veröffentlichung. |
| Für den Mieter sichtbarer fachlicher Status geändert, ausser Abschluss | Ja | Nach dauerhaftem Statuswechsel in PropertyFlow. Unveränderte Statuswerte erzeugen kein Ereignis. |
| Mieteröffentliche Dringlichkeit erstmals bewertet oder geändert | Ja | Nach gespeicherter Stufenänderung mit Historieneintrag gemäss [DRING-07](dringlichkeitsbewertung.md#dring-07-änderungshistorie-und-mietertransparenz). Ein unverändertes Bewertungsergebnis erzeugt keine Änderungsmail. |
| Fall fachlich abgeschlossen | Nein | Weder Abschlussmail noch generische Statusmail. Automatischer Abschluss benötigt vorher die individuelle Nachricht samt Versandauftrag; Mitarbeiterabschluss benötigt keine Nachricht. |
| Internes Memo angelegt oder geändert | Nein | Auch keine Hinweise oder Metadaten dazu versenden. |
| Externer Entwurf oder KI-Teilantwort | Nein | Eine spätere Veröffentlichung ist dagegen ein Auslöser. |
| Technischer Camunda-Schritt, Wiederholung oder Incident | Nein | Nur ein daraus resultierendes sichtbares fachliches Ereignis kann auslösen. |
| Fallansicht geöffnet oder neu geladen | Nein | GET verändert keine fachlichen Daten. |

Die Benachrichtigung ist unabhängig davon, ob der Mieter die Ansicht bereits geöffnet hat. Ein geöffnetes Browserfenster ersetzt die vereinbarte E-Mail nicht. Jede weitere eigene Nachricht wird bestätigt. Eine zusätzliche Empfängerliste oder ein separater Zugang für Personen, an die der Mieter den Link weiterleitet, ist nicht vorgesehen.

## BEN-02: Empfänger, Inhalt und persönlicher Link

Empfänger ist die dem Fall zugeordnete Kontaktadresse. Eine technisch beliebig übermittelte Empfängeradresse darf diese Zuordnung nicht überschreiben. Kontaktprüfung und geprüfte Adressänderungen folgen ZUG-02 und ZUG-05; die ursprüngliche Formulareingabe gilt nicht allein als Identitätsnachweis.

**Geprüfte Adresskorrektur:** Wird die Kontaktadresse desselben Mieters vor dem ersten Versandversuch einer Statusmail von A auf B korrigiert, lädt der Mail-Worker beim Versand die aktuell bestätigte Adresse B und den aktuell gültigen persönlichen Fall-Link über den zuständigen PropertyFlow-Anwendungsdienst aus der Falldatenbank. Die Mail beschreibt weiterhin den ursprünglich gespeicherten Statuswechsel. Bei fehlendem gültigem Zugang oder unklarem Ausgang eines früheren Versandversuchs gelten die Regeln aus [BEN-04](#ben-04-wiederholungen-und-zustellnachweis). [UC-025](../use_cases/UC-025-fall-kontaktadresse-aendern.md)

Die E-Mail enthält:

- Eine kurze, zum Ereignis passende Information, beispielsweise «Ihre Nachricht wurde gespeichert», «Eine neue Nachricht liegt vor».
- Die lesbare Case-ID als Referenz.
- Den persönlichen Link zur Fallansicht, solange der zugehörige Zugang gültig ist.
- Den Hinweis: «Dieser Link ermöglicht Zugriff auf Ihren Fall. Bitte behandeln Sie ihn vertraulich.»

Betreff und Text enthalten keine vollständigen Nachrichten, internen Memos, sensiblen Freitextbetreffe oder technischen Fehlerdetails. Für die kurzen Benachrichtigungstexte genügen feste Vorlagen; eine zusätzliche LLM-Generierung ist dafür nicht erforderlich. Die Inhaltsgrenzen nach KOM-01 und KOM-02 gelten auch hier.

Jede normale E-Mail verwendet denselben gültigen Link `/mieter/fall/zugang/<geheimer-token>`. PropertyFlow zeigt den Fall direkt unter dieser Adresse. Der Link hat keine zeitliche Ablauffrist. Mailversand, Öffnen und Wiederholung erzeugen keinen neuen Token; eine Verlängerung entfällt. Hash, verschlüsselte Versandkopie und getrennte Schlüsselverwaltung sind in [ZUG-06](fallzugriff-und-sicherheit.md#speicherung-und-wiederverwendung-für-e-mails) geregelt.

Wer den Link weiterleitet, gibt die bestehenden Mieterrechte weiter. Der zusätzliche Besitzer wird dadurch weder als Person identifiziert noch automatisch zum Benachrichtigungsempfänger.

**Bestätigt am 10.10.2026 – Antwortbedarf:** Die Benachrichtigung zu einer externen Mitarbeiternachricht unterscheidet ausdrücklich eine Information von einer erforderlichen Mieterantwort. Bei gesetztem Antwortbedarf muss bereits in der E-Mail klar ersichtlich sein, dass der Mieter handeln und über seine Fallansicht antworten soll; der vollständige Auftrag steht in der veröffentlichten Nachricht. Bei einer reinen Information wird keine erforderliche Antwort behauptet. Eine ältere offene Rückfrage wird durch eine neue Informationsnachricht nicht aufgehoben. Kurze feste Vorlagen, Case-ID, persönlicher Link und die bisherigen Inhaltsgrenzen bleiben gültig; vollständige Nachrichten werden nicht in die E-Mail kopiert. Die konkrete Formulierung von Betreff und Hinweis bleibt noch zu besprechen.

## BEN-03: Speicherung und zuverlässige Übergabe

Die gespeicherte fachliche Änderung ist die Grundlage der Benachrichtigung. Vor dauerhafter Speicherung wird keine Erfolgsmail gesendet. Die Änderung und die Pflicht zur Benachrichtigung müssen so koordiniert werden, dass ein Neustart zwischen Speicherung und Versand keinen Auftrag dauerhaft verlieren lässt.

Ein Versandauftrag referenziert mindestens den Fall, das eindeutige Änderungsereignis, den Benachrichtigungstyp und seinen Bearbeitungszustand. Pro Ereignis und vorgesehenem Empfänger wird nur ein logischer Auftrag erzeugt. Wiederholte HTTP-Anfragen, Worker-Ausführungen oder Ereignisübernahmen erzeugen weder eine zweite fachliche Änderung noch einen zusätzlichen Auftrag für dasselbe Ereignis.

**Bestätigt am 15.11.2026 – Camunda beauftragt den Mail-Worker:** PropertyFlow
speichert die fachliche Änderung und die zugehörige Mailpflicht dauerhaft mit
Ereignisreferenz, Benachrichtigungstyp und eindeutiger Auftragskennung. Ein
dauerhafter Starter übergibt die Referenz `mailOrderRef` an den eigenständigen
Camunda-Prozess [Fallbenachrichtigung versenden](../../src/main/resources/bpmn/fallbenachrichtigung-versenden.bpmn).
Dessen Send-Tasks beauftragen denselben wiederverwendbaren Mail-Worker. Nur dieser
lädt Versanddaten über die zuständigen Anwendungsdienste und sendet über SMTP;
lokal wird Mailpit verwendet. Der Starter versendet selbst keine E-Mail.

Der Versandprozess gehört fachlich zum Fallereignis, ist aber kein zweiter
führender Fallprozess und kein synchroner Call im abbrechbaren `ActiveCase`.
Damit bleibt die Versandpflicht beim Fallabschluss und bei einem SMTP-Ausfall
erhalten; der fachliche Ablauf wartet nicht auf SMTP. Dies konkretisiert die
bisherige Formulierung «Send-Task aus dem Fallprozess»: Die Änderung entsteht dort,
die Versandausführung findet im unabhängigen Camunda-Versandprozess statt.

Das gilt für Status-/Dringlichkeitsänderungen, Annahmebestätigung und weitere
veröffentlichte externe Nachrichten nach BEN-01. Annahme und weitere
Mieternachrichten erzeugen ihre Mailpflicht bereits bei dauerhafter Speicherung,
nicht erst nach einer erfolgreichen KI-Auswertung. Ein Camunda-Ausfall darf die
Annahme nicht verhindern; der Starter holt gespeicherte Aufträge nach. Keine
Doppelmail für die Ursprungsmeldung und keine Mail für den Abschlussstatus.

Pro Ereignis und Empfänger bleibt dieselbe Auftragskennung erhalten. Wiederholte
Starts/Jobs müssen im Versanddienst gegen parallelen Versand abgesichert werden.
Ein bereits erfolgreich abgewickelter Auftrag wird nicht erneut versendet.
Ein unbekannter SMTP-Ausgang bleibt gemäss BEN-04 ausdrücklich unklar; eine
Exactly-once-Zustellung wird nicht versprochen. Adressen, Nachrichtentexte,
Zugangstokens und SMTP-Geheimnisse werden nicht als Prozessvariablen übertragen.

Klärungsbedürftiger Versand führt über den bestehenden unabhängigen Prüfbedarf-
Eingang zur Prüfung eines aktiven Falls; bei bereits offenem Review dieselbe
Aufgabe ergänzen. Nach Abschluss nur interner Hinweis. Technischer Retry allein
ist kein fachlicher Prüfgrund. Ereignis- und Grund-Deduplizierung verhindern eine
Schleife aus identischer Statusmail und wiederholtem Prüfbedarf. Retry-Abstände,
Grenzen und Incident-Behandlung bleiben technische Umsetzungspunkte. Backend und
Versandprozess sind umgesetzt (`CaseMailService`, `MailProcessDispatcher`,
`fallbenachrichtigung-versenden.bpmn`).

Der Versand erfolgt nachgelagert. Ein Mailausfall nimmt weder die Fallannahme noch eine gespeicherte Nachricht oder einen Statuswechsel zurück. Die Ansicht liest weiterhin den fachlichen Stand aus PropertyFlow. Ein Mailauftrag startet keinen zweiten führenden Fallprozess.

Am Beispiel einer veröffentlichten Antwort zeigt sich, wann PropertyFlow
die Versanddaten lädt. Eine vor dem ersten Versuch korrigierte Adresse
gilt bereits für diesen Auftrag.

```mermaid
sequenceDiagram
    participant P as PropertyFlow
    participant C as Camunda
    participant W as Mail-Worker
    participant S as Maildienst

    P->>P: Antwort und Mailpflicht<br/>dauerhaft speichern
    Note over P,C: Die Antwort ist im<br/>Fall sichtbar.
    P->>C: Versandprozess mit<br/>mailOrderRef starten
    W->>C: Versandjob abrufen
    C-->>W: Auftragsreferenz
    W->>P: Aktuelle Adresse und<br/>gültigen Link laden
    P-->>W: Versanddaten zum Ereignis
    W->>S: Kurzhinweis und Link übergeben
    alt Maildienst bestätigt die Annahme
        S-->>W: Angenommen
        W->>P: Übergabe vermerken
    else Ausgang nach Übergabe unklar
        W->>P: Unklaren Ausgang festhalten
    end
```

Die Bestätigung des Maildiensts belegt die Übergabe. Ob die E-Mail im
Posteingang ankommt und gelesen wird, bleibt offen.

## BEN-04: Wiederholungen und Zustellnachweis

| Zustand beziehungsweise Situation | Erforderliches Verhalten |
|---|---|
| Auftrag gespeichert, noch nicht versendet | Auftrag bleibt nach Neustart auffindbar und ausführbar. |
| Vorübergehender Fehler bei Maildienst oder Netzwerk | Auftrag mit demselben Ereignis und gültigen Zugang erneut versuchen; keine neuen Falldaten oder Tokens erzeugen. |
| Maildienst bestätigt die Annahme | Als an den Maildienst übergeben vermerken. Dies beweist weder Posteingangszustellung noch Lesen. |
| Übermittlungsausgang unklar, etwa bei Timeout nach Übergabe | Den Ausgang als unklar festhalten. Der Mail-Worker sendet die E-Mail in diesem Fall nicht automatisch erneut. Soweit vom Maildienst unterstützt, kann dieselbe Versandkennung für einen Abgleich oder eine idempotente Wiederholung verwendet werden. Eine doppelte E-Mail kann bei fehlender Dienstunterstützung nicht vollständig ausgeschlossen werden. |
| Dauerhafter Fehler oder Wiederholungsgrenze erreicht | Für berechtigte interne Bearbeitung sichtbar machen; Auftrag nicht stillschweigend als erfolgreich markieren oder verlieren. |
| Verspäteter Rückläufer nach bestätigter Annahme | Verarbeitung offen. |
| Aktueller Link kann technisch nicht bereitgestellt werden | Versand mit persönlichem Link blockieren und zur Klärung sichtbar machen. Die Versandfunktion verwendet ausschliesslich den aktuell gültigen Link. |

Die fachliche Vorgabe «immer eine E-Mail» bedeutet: Jeder vereinbarte Auslöser erzeugt eine nachvollziehbare Versandpflicht. Eine tatsächliche Zustellung in den Posteingang kann PropertyFlow nicht allein garantieren. Der Versandnachweis erfasst die Annahme durch den E-Mail-Dienst und gegebenenfalls dessen Zustellbestätigung getrennt von Fallstatus und Nachrichtenveröffentlichung. Tracking zur Lesebestätigung ist nicht vorgesehen.

Wiederholungen eines alten Auftrags dürfen keinen neueren Fallstand überschreiben. Die E-Mail beschreibt ihr auslösendes Ereignis; die Fallansicht zeigt beim Öffnen den aktuellen Stand. Technische Versand- und Empfangsverzögerungen können die Reihenfolge der E-Mails beeinflussen. Keine Zusammenfassung oder Drosselung darf vereinbarte Ereignisse ohne Benachrichtigung verwerfen.

Konkrete Wiederholungsabstände, Grenzen und interne Zuständigkeiten bleiben offen. Nach einem bestätigten Linkersatz lädt die Versandfunktion für ausstehende Aufträge den neuen gültigen Link. Technische Fehler beim Laden oder Entschlüsseln bleiben als Versandproblem nachvollziehbar. [ZUG-05](fallzugriff-und-sicherheit.md#zug-05-dauerhafte-gültigkeit-und-direkter-ersatz)

**Abgleich mit FALL-05:** Bei einem klärungsbedürftigen E-Mail-Versand veranlasst der führende Camunda-Prozess für aktive Fälle den Status «Mitarbeiterprüfung erforderlich» gemäss [FALL-06](fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow). Der Prüfgrund «E-Mail-Versand klären» bleibt intern nachvollziehbar. Die Mitarbeiterliste zeigt den Bearbeitungsstatus, aber keine Versand- oder sonstigen Problemhinweise; ihre interne Darstellung wird bei Screen 03 konkretisiert. Eine technische Wiederholung allein löst keine Mitarbeiterprüfung aus. Ein erst nach Abschluss festgestelltes Versandproblem bleibt ein interner Hinweis am abgeschlossenen Fall. Der Versandzustand bleibt technisch getrennt; er wird nicht selbst als Bearbeitungsstatus angezeigt. Wiederholungen bei unverändertem fachlichem Status erzeugen weder einen erneuten Statuswechsel noch weitere Statusmailaufträge.

Bei dauerhafter Ablehnung oder unklarem SMTP-Ausgang speichert der Mail-Worker
zuerst das Ergebnis. Danach meldet er dem Versandprozess den BPMN-Fehler
`MAIL_CLARIFICATION_REQUIRED`. Der Schritt «Versandproblem festhalten»
sichert den Prüfbedarf für den führenden Fallprozess oder bei einem bereits
abgeschlossenen Fall einen internen Hinweis. Bei erneuter Zustellung desselben
Jobs verwendet der Worker das gespeicherte Ergebnis und sendet keine weitere
E-Mail. [SS-002](../architecture/schnittstellenentwurf-block-3.md#ss-002--versand-von-fallbenachrichtigungen) ·
[UC-019](../use_cases/UC-019-fallbenachrichtigung-zustellen.md#business-rules-und-prüfkriterien)

In Version 1 gilt dieser Ablauf für die direkte dauerhafte Ablehnung beim Versand. Die Verarbeitung von Rückläufern nach bestätigter Annahme durch den E-Mail-Dienst bleibt offen.

## BEN-05: Fallabschluss und Sicherheit

**Vereinfacht am 15.11.2026:** Der Statuswechsel zu «Abgeschlossen» erzeugt
keine Abschlussmail und keine generische Statusmail, unabhängig von seiner Quelle.

Beim automatischen Abschluss wird vorher eine individuelle LLM-Nachricht nach
[KOM-06](fallkommunikation.md#kom-06-automatische-antworten-vor-fallabschluss)
geprüft, extern gespeichert und ihr Versand zuverlässig beauftragt. Danach wird
der aktuelle Fallstand erneut geprüft und abgeschlossen. Es gibt keinen zweiten
Mailauftrag nach dem Abschluss. Die E-Mail zur veröffentlichten Nachricht folgt
BEN-02; der vollständige individuelle Text steht im Fallverlauf.

Beim Mitarbeiterabschluss ist keine Nachricht erforderlich. Der Mitarbeiter kann
vorher freiwillig über das bestehende UI senden. Der Abschluss selbst erzeugt
keine Kommunikationsnachricht und keine E-Mail; der interne Nachweis bleibt erhalten.

Ein gültiger persönlicher Link öffnet den abgeschlossenen Fall lesend. Abschluss
widerruft keinen Token; noch offener Antwortbedarf endet gemäss KOM-04.
Versandaufträge und Fehlerdaten folgen ZUG-06. Tokens gehören nicht in Logs,
Camunda-Variablen oder KI-Kontexte; interne Memos beeinflussen keine Kommunikation.

## Prüfkriterien

Die folgenden Kriterien sind Anforderungen an spätere Tests, keine bereits erbrachten Nachweise.

- **BEN-AK-01:** Fallannahme erzeugt einen Bestätigungsauftrag. Eine sichere Einreichungswiederholung erzeugt weder einen neuen Fall noch eine zweite logische Bestätigung.
- **BEN-AK-02:** Eine eigene weitere Mieter-Nachricht sowie jede veröffentlichte externe Mitarbeiter- oder KI-Nachricht erzeugen je eine Benachrichtigungspflicht. Speicherung, Veröffentlichung und Ereigniswiederholungen werden getrennt geprüft.
- **BEN-AK-03:** Interne Memos, externe Entwürfe, KI-Teilantworten, GET-Aufrufe und rein technische Workflow-Schritte erzeugen keine Mieter-E-Mail und keine Hinweise auf interne Inhalte.
- **BEN-AK-04:** Abschluss durch Mitarbeiter erzeugt keine Nachricht und keine Mail. Automatischer Abschluss setzt eine vorher gespeicherte individuelle Nachricht mit einem logischen Versandauftrag voraus; danach keine zusätzliche Abschluss- oder generische Statusmail. Andere sichtbare Statuswechsel behalten ihre Benachrichtigungsregel.
- **BEN-AK-05:** Mails enthalten kurze Vorlageninformation, Case-ID, gültigen persönlichen Link und Vertraulichkeitshinweis; vollständige Nachrichten, sensible Freitexte und interne Inhalte fehlen. Wiederholungen verwenden denselben gültigen Token.
- **BEN-AK-06:** Ein Neustart nach fachlicher Speicherung verliert keine Versandpflicht. Vorübergehende Fehler sind wiederholbar; dauerhafte oder unklare Ergebnisse bleiben nachvollziehbar. Mailausfälle nehmen weder Fallannahme noch Nachrichten oder andere bestätigte Änderungen zurück. Bei klärungsbedürftigem Versand gelten Status und Hinweis nach FALL-05; abgeschlossene Fälle werden nicht wiedereröffnet. Unveränderte Statuswerte erzeugen auch bei Versandwiederholungen keine neuen Statusmailaufträge.
- **BEN-AK-07:** Einen Fall-Link ersetzen, während eine E-Mail aussteht. Die E-Mail enthält den neuen gültigen Link. Ein unverändert gültiger Token bleibt auch lange nach Ausstellung für spätere Benachrichtigungen nutzbar. Fehlende Schlüssel und Entschlüsselungsfehler führen zu sichtbarer Klärung, niemals zu automatischem Tokenersatz oder einer falschen Erfolgsmarkierung.
- **BEN-AK-08:** Die Annahme durch den Maildienst wird nicht als bestätigte Zustellung oder Lesen ausgegeben. Ein Timeout nach möglicher Annahme prüft den Umgang mit potenziellen Doppelzustellungen.
- **BEN-AK-09:** Die erste wirksame Dringlichkeitseinstufung und jede spätere wirksame Stufenänderung erzeugen je einen logischen Mailauftrag. Unveränderte Neubewertungen, Wiederholungen desselben Ereignisses und getrennte Systembewertungen bei geschützter manueller Einstufung erzeugen keine zusätzliche Dringlichkeitsmail.
- **BEN-AK-10:** Einen Statuswechsel speichern und den Send Task vor dem ersten Versand anhalten. Die Kontaktadresse desselben Mieters geprüft von A auf B korrigieren. Den Send Task ausführen und genau eine Übergabe an den Maildienst für B mit dem aktuell gültigen Fall-Link und dem ursprünglichen Statuswechsel nachweisen.

## Offene Umsetzungsentscheidungen und Abschluss des Spezifikationsstands

- Maildienst für den produktiven Betrieb und dessen Unterstützung für Idempotenz und Rückläufer.
- Wiederholungsabstände und -grenzen, interne Fehlerzuständigkeit, Aufbewahrung und Bereinigung von Versandnachweisen.
- Konkrete Versandvorlagen für die verbleibenden Benachrichtigungsauslöser. Der Abschlussstatus ist kein eigener Versandauslöser; BEN-05 ist entschieden.

Die vereinbarten Benachrichtigungsregeln gelten für Screen 01 und die interne Versandbearbeitung. Screen 02 zeigt bei aktivem Prüfbedarf den fachlichen Status nach FALL-05, aber keine Versandhinweise. Die offenen Punkte betreffen die Konkretisierung beziehungsweise Umsetzung und werden nicht als bereits beschlossen dargestellt. Der [Geltungsbereich von Streaming und Abbruch](fallkommunikation.md#abgleich-mit-bestehenden-dokumenten) ist geklärt: Diese Funktionen gehören zum Mitarbeiterdetail gemäss ADR-003 und UC-004. Die Mieteransicht bleibt eine asynchrone Fallansicht. Gemeinsame JPG-Entwürfe folgen erst nach den drei Screen-Spezifikationen samt technischen Wireframes.

### BEN-AK-CAMUNDA: Geplante Prüfung der Versandbeauftragung

Fachliche Änderung und Mailpflicht gemeinsam dauerhaft speichern; Neustart vor
Camunda-Start und verlorene Startantwort prüfen. Pro Ereignis bleibt ein logischer
Auftrag. Alle BEN-01-Auslöser erzeugen den passenden Send-Task; unveränderter Status,
Memo und Abschlussstatus erzeugen keinen Versand. Vorzeitiger Fallabschluss
beendet den Versandprozess nicht. Camunda-/SMTP-Ausfall verhindert weder Annahme
noch fachlichen Commit. Doppelte Jobs/Starts, SMTP-Annahme mit verlorener Antwort,
Adresskorrektur, ungültigen Link und fachlichen Klärbedarf prüfen. Keine zweite
Prüfaufgabe und keine Wiedereröffnung nach Abschluss. Dies sind geplante Prüfungen,
keine ausgeführten Laufzeittests.
