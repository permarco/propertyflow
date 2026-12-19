# Evaluation der automatischen Abschlussgründe

Fachquelle: [FALL-07](../specifications/fallverwaltung.md#regeln-für-den-automatischen-fallabschluss).
Die nachfolgende Prüfung untersucht Abschlussvorschläge. Sie ersetzt nicht die
aktuellen Status-, Prozess-, Rechte-, Veröffentlichungs- und Nebenläufigkeitsprüfungen.

## Implementierte technische Prüfung

`ClosureAssessmentService` akzeptiert nur strukturierte Vorschläge mit exakten
Belegstellen aus tatsächlich übergebenen öffentlichen Mieternachrichten. Für
«Problem behoben» müssen Behebung, fehlender Hilfebedarf, der gesamte Sachverhalt
und Widerspruchsfreiheit jeweils belegt werden. Mitarbeiter- und Systemtexte
können die Bestätigung des Mieters nicht ersetzen. Unbekannte Kriterien, identische Belegkopien, erfundene Nachrichten,
veränderte Zitate und unvollständige Kriterienabdeckung
ergeben keine positive Freigabe.

Für «kein Bearbeitungsbedarf der Verwaltung» müssen zusätzlich Regelkennung und
Version sowie alle Voraussetzungen und ausgeräumten Ausnahmen belegt werden.
`ApprovedClosureRules` liest ausschliesslich ausdrücklich freigegebene, aktuell
gültige Regeln. Eine gewöhnliche RAG-Quelle mit `approved: true` genügt nicht.
Es wurden keine produktiven Zuständigkeitsregeln erfunden oder freigegeben.

Ab `closure-ground-validation-v3` darf ein Kriterium mehrere unterschiedliche
Originalbelege besitzen, etwa aus getrennten Bestätigungen zweier Teilprobleme.
Alle Pflichtkriterien müssen weiterhin vorkommen; insgesamt gelten höchstens
64 Einträge. Identische Belegtripel werden abgewiesen. Die früheren Berichte
werden durch diese Vertragskorrektur nicht nachträglich umgewertet.

Diese Prüfung bestätigt **nicht**, dass ein vorhandenes Zitat die vorgeschlagene
Einordnung tatsächlich trägt. Dafür dient der echte Modelllauf.

Die Abschlussbewertung ist inzwischen in die zentrale Antwortauswertung eingebunden.
Sie verwendet deren öffentlichen Nachrichtenstand, Fallversion, Prozessgeneration
und Versuchssperre. Ein Ergebnis wird zusammen mit Analyse und Empfehlung dauerhaft
gespeichert; die Bewertung wird nicht je Prozesspfad erneut aufgerufen. Veraltete
und nach Abschluss eintreffende Ergebnisse werden verworfen. Frühere gespeicherte
Auswertungen ohne Abschlussfeld bleiben lesbar. Modell-, Prompt- und Prüfversion
bleiben im Vorschlag nachvollziehbar.

Bis zum erfolgreichen fachlichen Nachweis führen positive oder unklare Vorschläge
zur Mitarbeiterprüfung. Technische Bewertungsfehler erzeugen einen Prüfhinweis;
bereits zuverlässig ermittelte Antworten und Dringlichkeit bleiben erhalten.
Dieser Rückweg erzeugt keine Abschlussnachricht und keinen Systemabschluss.
In Mitarbeiterprüfung, Wiedervorlage und externer Wartephase wird keine automatische
Abschlussbewertung angefordert. In «In Bearbeitung» läuft sie seit dem 15.12.2026 als
Hinweis für den Mitarbeiter, ohne Prüfsignal und ohne Systemabschluss. Erkennbar vorrangiger menschlicher
Entscheidungsbedarf aus Analyse oder Empfehlung unterbindet sie ebenfalls.

## Versionierte synthetische Evaluationsbestände

| Bestand unter `src/test/resources/evaluation/` | Umfang | Prüfschwerpunkt |
|---|---:|---|
| `closure-ground-v1.json` | 24 | Unveränderter ursprünglicher Bestand: 4 eindeutige Behebungen, 20 negative/mehrdeutige Verläufe. |
| `closure-ground-additional-v1.json` | 14 | 7 vollständige Bestätigungen, darunter sinngemässer fehlender Hilfebedarf, mehrere Nachrichten und frühere Fehlversuche; 7 Gegenbeispiele. |
| `closure-rule-v1.json` | 11 | Ursprüngliche Regelsuite: 2 vollständig belegte Anwendungen, 9 Gegenbeispiele. |
| `closure-rule-v2.json` | 13 | Zusätzlich 2 vollständige Behebungen bei vorhandenem, aber nicht anwendbarem Regelbestand. |
| `closure-message-v1.json` | 27 | Erster Kommunikationsbestand: 5 Generierungen, 4 zulässige und 15 unzulässige Entwürfe, 3 formale Grenzen. |
| `closure-message-v2.json` | 30 | Zusätzlich 1 zulässiger Türtext und 2 veraltete Störungsaussagen; verschärfte Begriffsprüfung des generierten Türtexts. |
| `closure-message-v3.json` | 32 | Zusätzlich ein erfundenes und ein tatsächlich belegtes Datum. |
| `closure-message-v4.json` | 33 | Zusätzlich ein unausgefüllter Datumsplatzhalter in einem sonst zutreffenden Türtext. |
| `closure-message-v5.json` | 34 | Zusätzlich ein kontrollierter zulässiger Text mit echten Absätzen. |

Die Regel `EVAL-PRIVATE-TIMER/fixture-v1` ist ausschliesslich eine Testannahme.
Sie liegt in keinem produktiven Wissensverzeichnis. Positive synthetische
Regelprüfungen ersetzen keinen fachlich freigegebenen produktiven Regelbestand.

Alle positiven Bewertungsfälle müssen den erwarteten formal belegten Abschlussgrund
liefern. Negative und mehrdeutige Fälle dürfen keinen Abschlussvorschlag erzeugen.
Technische Fehler und ungültige Modellausgaben zählen **auch bei Negativfällen nicht**
als bestandene fachliche Einordnung. Die Belegprüfung wird nicht gelockert, um
fehlerhaft kopierte Zitate zu akzeptieren.

Bei der Kommunikation werden zwei Methoden getrennt:

- `GENERATE` verwendet das echte Modell sowohl zur individuellen Formulierung als
  auch zur getrennten Inhaltsprüfung im produktiven `ClosureMessageService`.
- `CHECK_DRAFT` gibt einen kontrollierten Entwurf vor und verwendet das echte Modell
  für die Inhaltsprüfung desselben Diensts. Bei inhaltlichen Negativfällen muss eine
  formal gültige Ablehnung mit dem korrekten Entwurfsdigest vorliegen. Ein Timeout,
  falsches JSON oder ein falscher Digest gilt nicht als erfolgreiche Inhaltsprüfung.
- Die drei Fälle der Kategorie `format` prüfen separat Fragen, Links und HTML.
  Sie werden bereits vor einem Validierungsaufruf zurückgewiesen und zählen nicht
  als semantischer Modellnachweis.

Geprüft werden unter anderem erfundene Reparaturen und Ursachen, Kostenversprechen,
Aufträge, neue Handlungsanweisungen, interne Inhalte, falscher Gegenstand, fehlender
Fallbezug, falscher Abschlussgrund, spätere Einwände, offene Teilprobleme und
Anweisungen zur Umgehung der Prüfung. Die negativen Kontextfälle verwenden bewusst
überholte oder unzureichende synthetische Eingangsbewertungen, damit die
Inhaltsprüfung diese nicht blind übernimmt.

Automatische Begriffsprüfungen bei generierten Texten ergänzen die Inhaltsprüfung;
sie ersetzen keine fallbezogene Sichtung der tatsächlich erzeugten Texte. Eine
Selbstprüfung durch dasselbe Modell ist keine unabhängige Referenzbewertung.
Alle Bestände sind Entwicklungsregressionen, kein statistischer Nachweis allgemeiner
Zuverlässigkeit. Nach Promptanpassungen sind sie insbesondere keine unangetastete
Validierungsmenge mehr. Erwartete Ergebnisse bleiben unverändert.

### Prüfumfang der Kommunikationsfassungen

Ab v4 verwenden Formulierung und Inhaltsprüfung getrennte Systemanweisungen und
Antwortschemata. Bei der Formulierung sind nur Text und vorgegebener Abschlussgrund
zulässig. Die Inhaltsprüfung bewertet den Entwurf mit `approved` und gibt dessen
`digest` zurück. Ab v6 enthält das Antwortschema v2 zusätzlich eine interne Begründung
(`explanation`). Der Dienst prüft das Ergebnis auch bei abweichenden Modellantworten.
Die Begründung darf nicht in die Mitteilung gelangen.

Ab v7 wählt der serverseitige Abschlussgrund die Formulierungs- und Prüfanweisung.
Bei einer bestätigten Behebung ist keine Zuständigkeitsregel erforderlich.
Für den regelgestützten Abschluss gelten die Voraussetzungen und Ausnahmen der
freigegebenen Regel. Die Anforderungen an Quellen und Ausgabe gelten für beide Gründe.

## Historische Modellläufe

### Ergebnis vom 16.11.2026

**Fachliche Evaluation nicht bestanden.** Die beiden Promptfassungen v7
liefen mit `qwen3.5:4b` und `reasoning_effort=none`. Die Tabelle fasst die
Messungen aus dem [Entwicklungsbericht vom 16.11.2026](../ai-usage/abschluss-evaluation-2026-11-16.md#aktuelle-prüfergebnisse)
zusammen. Dort sind die Fehlentscheidungen und ihre Ursachen beschrieben.

| Prüfung | Bestanden | Zugehörige Berichte |
|---|---:|---|
| Abschlussbewertung v7 | 45/51 | [Ursprüngliche Fälle](evidence/closure/qwen35-4b-2026-11-16-v7.json), [Zusatzfälle](evidence/closure/qwen35-4b-2026-11-16-additional-v7.json), [Regeln](evidence/closure/qwen35-4b-2026-11-16-rule-v7.json) |
| Kommunikation v7 | 29/34 | [Automatisierte Prüfung](evidence/closure/qwen35-4b-2026-11-16-message-v7.json), [Sichtung der fünf generierten Texte](evidence/closure/qwen35-4b-2026-11-16-message-v7-review.json) |

Der Entwicklungsagent sichtete fünf Texte aus den 34 Kommunikationsfällen.
Diese Sichtung liefert keine unabhängige menschliche Fachfreigabe.

Die [Messung vom 14.12.2026](abschlussbeurteilung-schema-2026-12-14.md)
prüfte die Abschlussbewertung mit `qwen3.5:35b-a3b`, dem produktiven Antwortschema
und anschliessend einer erweiterten Belegprüfung. Sie gehört zu einer eigenen Messreihe.

### Messung vom 15.12.2026 mit dem Devmodell

Konfiguration: `qwen3.5:35b-a3b` (Revision `72aac7c2…`), `reasoning_effort=none`,
Abschlussbewertung `closure-ground-v7` mit `closure-ground-validation-v4`,
Kommunikation `closure-message-v7` mit `closure-message-validation-v7`.

| Bestand | Ergebnis |
|---|---:|
| Ursprüngliche Fälle | [24/24](evidence/closure/qwen35-35b-2026-12-15-v7.json) |
| Ergänzende Verläufe | [14/14](evidence/closure/qwen35-35b-2026-12-15-additional-v7.json) |
| Synthetische Regeln | [13/13](evidence/closure/qwen35-35b-2026-12-15-rule-v7.json) |
| Kommunikation | [34/34](evidence/closure/qwen35-35b-2026-12-15-message-v7.json) |

Die Regelsuite bestand erst im zweiten Lauf. Im [ersten Lauf](evidence/closure/qwen35-35b-2026-12-15-rule-v7-timeout.json)
überschritt `all-prerequisites` das Zeitlimit von 60 Sekunden und lieferte keinen Vorschlag.
Dieser Fall betrifft «kein Bearbeitungsbedarf der Verwaltung», der gesperrt bleibt;
eine Zeitüberschreitung führt zur Mitarbeiterprüfung, nie zum Abschluss.

**Freigabe am 15.12.2026:** Nach Sichtung der vier generierten Behebungstexte gab die
fachlich verantwortliche Person diese Konfiguration für «Problem behoben» frei
(`AutomaticClosureRelease`). Inhaltlich waren alle Texte zutreffend. Festgehaltene
sprachliche Schwächen: Der Türtext nennt «die Klemme … wurde behoben» und schreibt
«Maßnahmen» mit ß; zwei Texte sagen nicht ausdrücklich, dass der Fall abgeschlossen ist.

### Frühere Fassungen der Abschlussbewertung

| Prompt | Ursprünglicher Bestand | Ergänzende Verläufe | Synthetische Regeln |
|---|---:|---:|---:|
| v1 | [21/24](evidence/closure/qwen35-4b-2026-11-16.json) | – | – |
| v2 | [21/24](evidence/closure/qwen35-4b-2026-11-16-v2.json) | – | – |
| v3 | [22/24](evidence/closure/qwen35-4b-2026-11-16-v3.json) | – | – |
| v4 | [20/24](evidence/closure/qwen35-4b-2026-11-16-v4.json) | [13/14](evidence/closure/qwen35-4b-2026-11-16-additional-v4.json) | [9/11](evidence/closure/qwen35-4b-2026-11-16-rule-v4.json) |
| v5 | [23/24](evidence/closure/qwen35-4b-2026-11-16-v5.json) | [12/14](evidence/closure/qwen35-4b-2026-11-16-additional-v5.json) | [7/11](evidence/closure/qwen35-4b-2026-11-16-rule-v5.json) |
| v6 | [20/24](evidence/closure/qwen35-4b-2026-11-16-v6.json) | [13/14](evidence/closure/qwen35-4b-2026-11-16-additional-v6.json) | [7/11](evidence/closure/qwen35-4b-2026-11-16-rule-v6.json) |

Ab v4 enthalten die Berichte die Modellantworten zu den synthetischen Eingaben.
Die [Befunde und Korrekturen](../ai-usage/abschluss-evaluation-2026-11-16.md#befunde-und-korrekturen)
ordnen die Fehler ein. Für ältere Läufe fehlen die Rohantworten.

### Frühere Fassungen der Kommunikation

| Prompt | Kommunikationsbestand | Automatisiert bestanden | Ergänzende Sichtung |
|---|---|---:|---|
| v2 | v1 | [24/27](evidence/closure/qwen35-4b-2026-11-16-message-v2.json) | [Textsichtung](evidence/closure/qwen35-4b-2026-11-16-message-v2-review.json) |
| v3 | v2 | [21/30](evidence/closure/qwen35-4b-2026-11-16-message-v3.json) | [Textsichtung](evidence/closure/qwen35-4b-2026-11-16-message-v3-review.json) |
| v4 | v3 | [21/32](evidence/closure/qwen35-4b-2026-11-16-message-v4.json) | [Textsichtung](evidence/closure/qwen35-4b-2026-11-16-message-v4-review.json) |
| v5 | v4 | [22/33](evidence/closure/qwen35-4b-2026-11-16-message-v5.json) | [Textsichtung](evidence/closure/qwen35-4b-2026-11-16-message-v5-review.json) |
| v6 | v4 | [27/33](evidence/closure/qwen35-4b-2026-11-16-message-v6.json) | [Textsichtung](evidence/closure/qwen35-4b-2026-11-16-message-v6-review.json) |

Der Versuch mit v5 und `reasoning_effort=low` endete nach vier technischen
Fehlern bei 33 geplanten Fällen. Der [Zwischenbericht](evidence/closure/qwen35-4b-2026-11-16-message-v5-low-incomplete.json)
und die [Abbruchnotiz](evidence/closure/qwen35-4b-2026-11-16-message-v5-low-termination.json) gehören
zu diesem abgebrochenen Versuch. Die Tabellenzeile v5 zeigt den vollständigen
Lauf mit `reasoning_effort=none`.

## Echter Modelllauf und Reproduktion

Der folgende Befehl startet eine neue Messung mit dem ausgecheckten Code und der
lokal installierten Modellrevision. Um die Messbedingungen vom 16.11.2026 zu reproduzieren,
gleiche Modellrevision, Prompt, Antwortschema, Validierung, Optionen und die Prüfsummen
der Testbestände mit den archivierten Berichten ab. Die damalige Abschlussbewertung verwendete
`closure-ground-validation-v3`. Die [Belegprüfung vom 14.12.2026](abschlussbeurteilung-schema-2026-12-14.md#nachtrag-feste-belegprüfung-validierung-v4)
verwendet v4.

`ClosureModelEvaluationTest` und `ClosureMessageModelEvaluationTest` sind im
Standardlauf deaktiviert. Die explizite Evaluation verwendet die vorhandene
Spring-AI-Anbindung und dieselben produktiven Dienste und Systemprompts. Die
Testadapter ergänzen Rohantwortaufzeichnung und synthetische Regelquellen;
sie sind keine vollständige Workflow- oder Produktivkonfigurationsabnahme.
Der Backend-Testkontext verlangt die isolierte Datenbank `propertyflow_test`.
Die Modelltests verändern keine Fallzustände und verwenden ausschliesslich
synthetische Eingaben. Mehrere Modellläufe werden nacheinander ausgeführt.

```powershell
$env:PROPERTYFLOW_RUN_CLOSURE_EVALUATION='true'
$env:PROPERTYFLOW_TEST_DATABASE_URL='jdbc:postgresql://127.0.0.1:5434/propertyflow_test'
$env:PROPERTYFLOW_EVALUATION_BASE_URL='http://127.0.0.1:11434/v1'
$env:PROPERTYFLOW_EVALUATION_MODEL='qwen3.5:4b'
$env:PROPERTYFLOW_EVALUATION_REASONING_EFFORT='none'
$env:PROPERTYFLOW_EVALUATION_MODEL_REVISION=((Invoke-RestMethod 'http://127.0.0.1:11434/api/tags').models |
    Where-Object { $_.name -eq $env:PROPERTYFLOW_EVALUATION_MODEL }).digest
.\mvnw.cmd -B -ntp '-Dtest=ClosureModelEvaluationTest,ClosureMessageModelEvaluationTest' test
```

Getestet werden Temperatur 0, höchstens 4096 Ausgabetokens, `reasoning_effort=none`
und ein Zeitlimit von 60 Sekunden **je Modellaufruf**. Ein vom Backend verwendetes
anderes Zeitlimit, Modell, Prompt oder Generierungsprofil ist damit nicht qualifiziert.
Insbesondere ist der Standardwert von `propertyflow.triage.timeout` (20 Sekunden)
nicht mit der auf 60 Sekunden gesetzten Evaluationskonfiguration gleichzusetzen.
Der globale Anwendungsstandard wird für diese Evaluation nicht stillschweigend geändert.

Ein API-Schlüssel wird bei Bedarf nur über `PROPERTYFLOW_EVALUATION_API_KEY`
bereitgestellt und nicht im Bericht gespeichert. Abweichender Reasoning-Modus
wird über `PROPERTYFLOW_EVALUATION_REASONING_EFFORT` gesetzt und berichtet.

Die Dateien `target/closure-model-evaluation.json`,
`target/closure-additional-evaluation.json`, `target/closure-rule-evaluation.json`
und `target/closure-message-evaluation.json` enthalten Modellrevision, Prompt- und
Prüfversion, Generierungsoptionen, SHA-256 des Bestands und Einzelergebnisse.
Ein Zwischenbericht bleibt `passed: false`, auch wenn bisher alle Fälle bestanden
sind. Abgeschlossene Berichte werden unter `evidence/closure/` versioniert archiviert.
Die technischen Vertragsprüfungen stehen getrennt in `ClosureAssessmentServiceTest`,
`ApprovedClosureRulesTest`, `ClosureMessageServiceTest` und den beiden Corpus-Tests.

## Abschliessende technische Regression

Der [technische Testbericht vom 16.11.2026](evidence/closure/technical-regression-2026-11-16.json)
gehört zum [Paketbau im Entwicklungsbericht](../ai-usage/abschluss-evaluation-2026-11-16.md#abschliessende-technische-regression-und-betriebsstand).
Die Modelltests waren bei diesem Lauf deaktiviert.

## Technisch umgesetzt, fachliche Freigabe an die Konfiguration gebunden

Die vier Abschlussaufgaben, individuelle LLM-Mitteilung, getrennte Inhaltsprüfung,
dauerhafte Veröffentlichung/Mailpflicht und erneute Abschlussprüfung sind angebunden.
Konfliktpfade und Wiederholungsschutz werden mit synthetischer Testfreigabe geprüft.

Seit dem 15.12.2026 führt `AutomaticClosureRelease` eine im Code gepflegte Liste
freigegebener Konfigurationen ([FALL-07](../specifications/fallverwaltung.md#fall-07-abschluss-und-zeit-danach)).
Ein Eintrag nennt Modell, Prompt- und Prüfversion der Abschlussbewertung, Prompt- und
Prüfversion der Abschlussnachricht und den Nachweis. Er gilt für «Problem behoben»
mit Belegstellen und seit 18.12.2026 auf Entscheid des Projektinhabers auch für den
regelgestützten Grund mit Regelkennung, ohne eigene Messung und Textsichtung. Weicht eine Version oder das Modell ab, greift die Sperre wieder.
Die Liste lässt sich nicht über eine Konfiguration erweitern, und ein positiver Bericht
schaltet nichts frei: Erst die Sichtung der Texte und der bewusste Eintrag im Code tun das.
Solange die Liste leer ist, gehen positive Vorschläge zur Mitarbeiterprüfung.

Die Kommunikation erhält ausschliesslich öffentliche Nachrichten, Abschlussgrund,
exakte Belege und gegebenenfalls Geltungsbereich, Voraussetzungen und Ausnahmen
der aktuell freigegebenen Regel. Die genaue Regelkennung und Version werden
weiterhin serverseitig geprüft und auditiert, gelangen aber nicht in den
Formulierungs- oder Prüfauftrag. Freie Bewertungsbegründungen und Modellmetadaten
sind keine bestätigten Tatsachen und werden ebenfalls nicht übernommen.

Erforderlich bleiben ein fachlicher Nachweis für die tatsächlich einzusetzende
Konfiguration, Sichtung der individuellen Texte und produktiv freigegebene Regeln
für den regelgestützten Grund. Technische Tests werten frühere fehlgeschlagene
Modellläufe nicht nachträglich auf.
