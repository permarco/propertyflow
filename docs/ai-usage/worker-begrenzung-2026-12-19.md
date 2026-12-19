# Begrenzung der KI-Worker vom 19.12.2026

Branch `feat/abschluss-ohne-zuordnung`, Werkzeug: KI-Assistent (Claude). Auslöser war ein Handtest
des Projektinhabers mit Beispielfällen. Die Entscheidung über die Begrenzung hat der Projektinhaber
getroffen.

## Entscheid Projektinhaber: KI-Worker werden begrenzt, damit der normale Ablauf nicht stockt

**Entscheid (19.12.2026, Projektinhaber):** Die Worker, die das Sprachmodell aufrufen, dürfen nicht
mehr alle Worker-Threads belegen. Jeder KI-Jobtyp verarbeitet höchstens **einen Job gleichzeitig**.
Damit bleibt immer Kapazität für die kurzen Schritte des normalen Ablaufs, etwa «Abschluss
speichern», «Mail senden» oder «Fall registrieren».

**Begründung:** Alle 64 Jobtypen teilen sich die acht Threads aus `camunda.client.execution-threads`.
Ein KI-Schritt belegt einen Thread eine bis zwei Minuten. Ohne Grenze holt jeder Worker bis zu
32 Jobs. Laufen mehrere Fälle gleichzeitig, warten so alle acht Threads auf das Modell. Kurze
Schritte stehen dann hinten an. Mehr gleichzeitige Anfragen beschleunigen das lokale Modell nicht,
es arbeitet sie weitgehend nacheinander ab.

**Beobachtung, die zum Entscheid führte:** Beim Anlegen der sieben Beispielfälle
(`dev/seed.mjs`) wurde «Fall abschliessen» erst nach 5,8 s gespeichert. Gleichzeitig bewertete die
KI andere Fälle. Der Server wartete nur 2 s und meldete einen Fehler (HTTP 500), obwohl der Fall
abgeschlossen war.

### Umsetzung

| Stelle | Vorher | Nachher |
| --- | --- | --- |
| KI-Jobtypen `propertyflow.automatic.analyze`, `.advise`, `.assess-closure`, `.write-closure-message`, `.check-closure-message` | bis 32 gleichzeitig aktivierte Jobs je Worker (Standard) | `maxJobsActive = WorkflowJobs.AI_JOBS_ACTIVE` (1) |
| Threads für die übrigen 59 Jobtypen | keine Garantie | mindestens 3 von 8 |
| Wartezeit von «Fall abschliessen» auf die Speicherung (`StaffCaseDataController`) | 2 s | 15 s, wie bei der Wiedereröffnung |
| Fehlerbehandlung der Worker | zehn fast gleiche private `fail`/`retry`-Methoden | gemeinsame Klasse `WorkflowJobs`, gleiches Verhalten |

Nicht aktivierte KI-Jobs warten in Camunda. Ihr Job-Timeout von 15 min beginnt erst mit der
Aktivierung. Die Timeout-Kette aus den Camunda-Richtlinien (Modellaufruf < Job-Timeout < Lease)
bleibt unverändert.

### Verworfene Alternativen

| Vorschlag | Bewertung |
| --- | --- |
| Mehr Worker-Threads | verworfen: Mehr Threads lassen auch mehr gleichzeitige KI-Jobs zu und verschieben das Problem nur |
| Jobs zusammenlegen, um die Zahl der 64 Jobtypen zu senken | verworfen: Jeder Job ist ein einzeln wiederholbarer Speicherschritt; das Zusammenlegen kostet Nachvollziehbarkeit in Operate und Wiederholungssicherheit |
| Gemeinsame Sperre für alle KI-Jobs im Java-Code | verworfen: Ein wartender Job hielte trotzdem einen Thread |

## Prüfung und Veto

| # | Stelle | Generierung (KI) | Prüfung / Veto | Ergebnis |
| --- | --- | --- | --- | --- |
| 1 | Analyse der Worker | Bestandsaufnahme von 22 Klassen und 64 Jobtypen, Vorschlag: KI-Jobs begrenzen, Fehlerbehandlung vereinheitlichen, Jobs nicht zusammenlegen | Projektinhaber wählte «beides» und hielt fest, dass er die Begrenzung entschieden hat | übernommen |
| 2 | Höhe der Begrenzung | im Gespräch «zusammen 2–3 gleichzeitige KI-Jobs» genannt | Mit `maxJobsActive` lässt sich nur je Jobtyp begrenzen. Eine gemeinsame Grenze hätte einen Thread blockiert. Deshalb je Jobtyp 1, bei fünf Typen höchstens 5 | angepasst |
| 3 | Wartezeit «Fall abschliessen» | 2 s auf 15 s | gleich lang wie bei der Wiedereröffnung; ein Test belegt Erfolg bei Speicherung nach 3 s | übernommen |
| 4 | Seed-Skript | Wiedereröffnung erwartete nur HTTP 202 | Server antwortet heute mit 200; zudem meldet Camunda den beendeten Prozess verzögert (`PROCESS_UNAVAILABLE`). Das Skript wiederholt diesen Fall jetzt | übernommen |
| 5 | Wartezeit bei der Übernahme | Vereinheitlichung auf 5 s | `StaffTakeoverWorkers` behält 2 s, damit sich das Verhalten nicht ändert | angepasst |

## Grenzen

Die Wirkung im Betrieb ist erst nach dem nächsten Neuaufbau mit Beispielfällen beobachtbar.
Bei vielen gleichzeitigen Fällen werden die KI-Schritte nacheinander abgearbeitet. Ein einzelner
Fall kann deshalb länger in «In Abklärung» bleiben. Das ist die bewusste Folge des Entscheids: Der
übrige Ablauf hat Vorrang vor der Geschwindigkeit einzelner KI-Schritte.
