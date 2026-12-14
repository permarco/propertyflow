# Lokale integrierte Entwicklung

Stand: 16.11.2026. Alle Befehle ab der Repository-Wurzel in **PowerShell 7**.
Voraussetzungen: Java 23 oder neuer, Docker Desktop mit Compose, Node.js 22 oder neuer.
Der Maven Wrapper ist enthalten. Für den separaten Browsertest zusätzlich die
[vorhandenen Playwright-Testwerkzeuge](../src/test/README.md) installieren.

## Starten und stoppen

```powershell
pwsh -File dev/start.ps1
```

Der Befehl startet die bestehende PropertyFlow-PostgreSQL-Datenbank, eine getrennte
Camunda-PostgreSQL-Datenbank, Camunda 8.9.19 mit Operate/Tasklist und Mailpit. Er deployt
alle acht kanonischen BPMN-Modelle, baut das Backend, richtet das erste Mitarbeiterkonto
idempotent ein, startet PropertyFlow im Hintergrund und erzeugt einmalig sieben
synthetische Beispiele über echte HTTP-Befehle und Camunda-Worker.

| Oberfläche | Adresse / Zugang |
|---|---|
| Dev-Einstieg | <http://127.0.0.1:8081/> |
| Mieter: neues Anliegen | <http://127.0.0.1:8081/mieter/fall> |
| Mitarbeiter | <http://127.0.0.1:8081/mitarbeiter/faelle> |
| Camunda Operate | <http://127.0.0.1:8080/operate> – `demo` / `demo` |
| Camunda Tasklist | <http://127.0.0.1:8080/tasklist> – `demo` / `demo` |
| Mailpit | <http://127.0.0.1:8025> – keine Anmeldung |

Mitarbeiteradresse: `.propertyflow-local/staff-bootstrap.properties`.
Eine bestehende Konfiguration bleibt erhalten. Auf einer neuen Umgebung ist die
synthetische Adresse `verwaltung@example.test` voreingestellt. Die Dev-Anmeldeseite
zeigt die tatsächlich eingerichtete Mitarbeiteradresse unmittelbar an. Den angeforderten
Einmalcode in Mailpit lesen. Mieter erhalten einen persönlichen Fall-Link in der
Eingangsbestätigung und können darüber lesen und antworten; kein Konto erforderlich.

```powershell
# Nur das Backend beenden, beispielsweise vor einem Start aus IntelliJ:
pwsh -File dev/stop.ps1 -ApplicationOnly

# Alle zugehörigen Devdienste stoppen; Daten und Container erhalten:
pwsh -File dev/stop.ps1

# Ohne erneuten Paketbau starten:
pwsh -File dev/start.ps1 -SkipBuild

# Ohne Beispieldaten starten:
pwsh -File dev/start.ps1 -SkipSeed
```

Ein zweiter Start beendet keinen fremden Prozess und dupliziert keine fertigen Seeds.
Ist Port 8081 durch einen anderen Start belegt, diesen gezielt beenden. Für geänderten
Java-Code den eigenen Backendprozess stoppen und ohne `-SkipBuild` neu starten.
Logs: `.propertyflow-local/application.log` und `application-error.log`.

## Lokale Dienste und Datenbanken

Die Zahlen an den Pfeilen bezeichnen die lokalen Ports beim Start mit
`dev/start.ps1`. Mit `-LocalAi` kommt [Ollama](#lokale-ki-und-wissenssuche-adr-007)
für Chat und Embeddings hinzu.

```mermaid
flowchart TB
    WEB["Browser"] -->|8080| C["Camunda 8<br/>Operate und Tasklist"]
    WEB -->|8081| PF["PropertyFlow"]
    WEB -->|8025| MAIL["Mailpit"]
    PF -->|Client und Worker| C
    PF -->|JDBC · 5433| DATA[("PostgreSQL<br/>Fälle, Konten und<br/>Wissensindex")]
    PF -.->|mit -LocalAi| AI["Ollama"]
    PF -->|SMTP · 1025| MAIL
    C --> INDEX[("Eigene PostgreSQL-DB<br/>Suche und Web-Apps")]
    C --> ENGINE[("Camunda-Volumes<br/>Prozesszustand")]

    classDef primary fill:#164e73,stroke:#60a5fa,color:#ffffff
    classDef secondary fill:#334155,stroke:#94a3b8,color:#ffffff
    class PF,DATA primary
    class C,MAIL,INDEX,ENGINE,WEB,AI secondary
```

## Prozessstand im Camunda-Web-Interface

1. Im Mitarbeiterbereich einen Fall öffnen.
2. **Prozess in Camunda anzeigen** wählen. Der Link ermittelt die aktuell führende
   Instanz serverseitig, auch nach einer Wiedereröffnung.
3. In Operate mit `demo` / `demo` anmelden. Falls die Anmeldung zur Übersicht führt,
   den Fall-Link erneut öffnen.
4. Im BPMN-Diagramm den kleinen Pfeil **Open Aktiven Fall bearbeiten** am
   eingeklappten Teilprozess wählen, danach bei Bedarf **Reset diagram zoom**.
   Das Diagramm zeigt die aktuelle Position. Die Aktivität für die
   Mitarbeiterbearbeitung oder das Mieterwarten führt zum zugehörigen Unterprozess;
   dort ist die konkrete Aufgabe bzw. Warteposition sichtbar.

Fachliche Entscheidungen erfolgen in **PropertyFlow**. Native Aufgaben nicht direkt
in Tasklist abschliessen: PropertyFlow prüft und speichert Entscheidungsbezug,
Fallversion und Berechtigungen vor der Camunda-Bestätigung.

Unmittelbar nach einer Einreichung bleibt der Fall kurz «Eingegangen», während der
Startauftrag verarbeitet wird. Danach registrieren die Worker die führende Instanz.
Ohne KI führt die Abklärung zur Mitarbeiterprüfung. Operate kann Änderungen wegen
asynchroner Indexierung kurz verzögert anzeigen.

## Beispielsfälle und manuelle Prüfung

Die sieben `[Dev]`-Fälle liegen in folgenden Zuständen vor:

| Beispiel | Zielzustand |
|---|---|
| Heizung bleibt kalt | Mitarbeiterprüfung erforderlich |
| Fenstergriff klemmt | In Bearbeitung |
| Offerte für Gegensprechanlage | Wartet auf externe Rückmeldung |
| Termin für Kellerbesichtigung | Wartet auf Wiedervorlage, in sieben Tagen |
| Geräusch an der Lüftung | Wartet auf Mieterantwort |
| Briefkastenschloss ersetzt | Abgeschlossen |
| Türschliesser erneut auffällig | Nach Abschluss wiedereröffnet, In Bearbeitung |

Abgeschlossene Fälle über den entsprechenden Filter einblenden. Die privaten
Mieter-Links stehen zusätzlich in `.propertyflow-local/dev-cases.json`.
Diese Datei enthält Zugangslinks und gehört nicht in Git. Bereits fertig angelegte
Beispiele werden bei späteren Starts nicht zurückgesetzt oder überschrieben.
Manuelle Änderungen an den Fällen bleiben erhalten.

Für einen eigenen Durchlauf:

1. Mieteranliegen einreichen und Eingangsbestätigung in Mailpit öffnen.
2. Als Mitarbeiter den Fall öffnen, Prüfgrund lesen und «Bearbeitung fortsetzen» wählen.
3. Dringlichkeit setzen, ein internes Memo speichern und eine selbst formulierte
   Rückfrage mit «Antwort des Mieters erforderlich» senden.
4. Über den Mieter-Link antworten. Ohne KI führt die Antwort zur manuellen Prüfung.
5. Externes Warten oder Wiedervorlage setzen und den Unterprozess in Operate prüfen.
6. Vor einem manuellen Abschluss eine individuelle externe Abschlussmitteilung senden;
   danach den Abschluss separat bestätigen. Anschliessend bei Bedarf wiedereröffnen.

Die KI bleibt standardmässig deaktiviert; alle Beispiele funktionieren ohne Modell.
Automatische Abschlüsse bleiben fest gesperrt. Die fachliche Modellevaluation wird
nicht durch Devstarts ausgeführt. Siehe [KI-Tools und manueller Ersatzbetrieb](../docs/specifications/ki-tools.md).

## Speicherung und Konfiguration

| Daten | Speicher |
|---|---|
| Konten, Fälle, Nachrichten, Entscheidungen, Start- und Versandaufträge | bestehendes Volume `propertyflow-backend_backend-data`, PostgreSQL 16, Port 5433 |
| Camunda-Ausführungszustand | `propertyflow-dev_camunda-engine` und `propertyflow-dev_camunda-data` |
| Camunda-Suche und Web-Apps | `propertyflow-dev_camunda-postgres`, separate PostgreSQL-Datenbank |
| Abgefangene E-Mails | `propertyflow-dev_mailpit-data`, lokale SQLite-Datei |
| Passwörter, stabiler Link-Schlüssel, aktuelle Definitionsschlüssel, PID, Seed-Links | ignoriertes Verzeichnis `.propertyflow-local/` |

Alle veröffentlichten Ports sind ausschliesslich an Loopback gebunden. SMTP verwendet
`127.0.0.1:1025` ohne Relay; es werden keine externen E-Mails versendet. Die
Camunda-Client-API ist für diese lokale Umgebung ohne Anmeldung erreichbar. Der
Demo-Zugang und diese API-Konfiguration sind keine Konfiguration für öffentlichen Betrieb.

Das Startskript erzeugt fehlende private Dateien nur bei der Ersteinrichtung. Bestehende
Datenbankkennwörter und der Link-Schlüssel werden nicht verändert. Kein Reset, kein
`down -v`, keine nachträgliche Änderung angewandter Flyway-Migrationen.
Das Deployment verwendet die ausführbaren Quellen unter `src/main/resources/bpmn`
unverändert. Unveränderte Modelle behalten ihre Camunda-Version.

Für Camundas PostgreSQL-Anbindung siehe die [offizielle Konfiguration](https://docs.camunda.io/docs/8.9/self-managed/concepts/databases/relational-db/database-configuration/).
Mailpit verwendet den dokumentierten [dauerhaften SQLite-Speicher](https://mailpit.axllent.org/docs/configuration/email-storage/).

## IDE und getrennte Testumgebung

In IntelliJ lässt sich alles über die geteilten Startkonfigurationen in `.run/`
starten und stoppen:

| Startkonfiguration | Wirkung |
|---|---|
| **PropertyFlow - Dev (PostgreSQL + Camunda)** | Startet zuerst die Infrastruktur, dann das Backend auf Port 8081 |
| **PropertyFlow - Dev mit MCP (Claude Code)** | Wie oben, zusätzlich mit MCP-Zugang für Claude Code |
| **PropertyFlow - Infrastruktur starten** | `dev/start.ps1 -InfrastructureOnly`: PostgreSQL, Camunda, Mailpit und BPMN-Deployment |
| **PropertyFlow - Infrastruktur stoppen** | `dev/stop.ps1`: stoppt alle Devcontainer, Daten bleiben erhalten |

Die beiden Backend-Konfigurationen führen «Infrastruktur starten» vor jedem Start
aus. Laufende Container bleiben dabei unverändert, und unveränderte BPMN-Modelle
behalten ihre Definition. Das Backend wird mit dem roten Stopp-Knopf beendet,
die Container danach mit «Infrastruktur stoppen». Die Shell-Konfigurationen
erwarten PowerShell 7 unter `C:\Program Files\PowerShell\7\pwsh.exe`; bei
anderem Installationsort den Interpreter in der Konfiguration anpassen.

Die IDE liest die Zugangsdaten aus `.propertyflow-local/` im Projektordner. In
einem zweiten Checkout oder Worktree derselben Volumes vorher diese Dateien aus
dem ursprünglichen Checkout übernehmen; sonst erzeugt der Start neue Passwörter,
die nicht zu den bestehenden Datenbanken passen. Die lokale Kontoeinrichtung muss
bereits erfolgt sein, einmalig über `dev/start.ps1`. Läuft noch ein Skriptstart,
belegt er Port 8081; vorher `dev/stop.ps1 -ApplicationOnly` ausführen.

Die Browserregression startet ihren eigenen integrierten Teststack auf Port 8084.
Die frühere Frontend-Demo-Startkonfiguration wurde nach der Testübertragung entfernt.

Die isolierten Testprojekte auf PostgreSQL 5434, Camunda 8085/26505 und Mailpit
1027/8027 bleiben unverändert. Integrationstests mit Tabellenbereinigung dürfen
niemals auf die Entwicklungsdatenbank 5433 zeigen.

```powershell
.\mvnw.cmd test '-Dtest=DevelopmentControllerTest'
$env:PROPERTYFLOW_DEV_SMOKE = 'true'
node --test src/test/browser/dev-runtime.test.mjs
```

Der bewusst aktivierte Browsertest verwendet die laufende Devumgebung, erzeugt einen
zusätzlichen synthetischen Fall und prüft den Dialog ohne KI sowie Operate. Er löscht
keine Daten. Ergebnis und Screenshots liegen unter `target/dev-verification/`.

## Noch getrennt zu betrachten

Mieterkonten, Kontenverwaltung und geprüfte Fallzugänge sind inzwischen im
integrierten Backend umgesetzt; die Bedienung steht im folgenden Abschnitt.
Die interaktive KI-Formulierung ist im Backend integriert; die fachliche
Modellqualität bleibt ungeprüft. Ohne konfigurierten Provider erscheint der Fehlerpfad. Die manuelle individuelle Nachricht vor dem Abschluss funktioniert.
Eine vollständige Produktionsabnahme aller Prozess- und Ausfallpfade steht weiterhin aus.


## Konten und administrative Fallzugänge

Mieter können unter <http://127.0.0.1:8081/registrieren> ein dauerhaftes Konto eröffnen
und sich später unter <http://127.0.0.1:8081/mieter/anmelden> anmelden. Codes liegen
in Mailpit. «Meine Fälle» zeigt ausschliesslich die Fälle mit der aktuell verifizierten
Kontaktadresse, einschliesslich früherer Gastfälle. Konten überstehen einen Neustart;
Browsersitzungen und ausstehende Codes werden danach neu angefordert.

Die berechtigte Verwaltung öffnet «Kontoverwaltung» im Mitarbeiterkopf. Neue Konten
erhalten ausschliesslich die Mitarbeiterrolle. Sperren und Rollenentzug wirken ab
der nächsten Anfrage auch in bereits offenen Sitzungen. Das letzte Verwaltungskonto
kann nicht gesperrt werden.

«Fallzugänge» ist die separate Verwaltung für Linkersatz und Adresskorrektur. Fall-ID
angeben, die unabhängige Identitätsprüfung dokumentieren, Code an die bestätigte
Kontaktadresse senden und mit diesem Code anwenden. In der lokalen Testumgebung liegt
auch dieser Code in Mailpit. Danach ist der alte Link gesperrt; der neue Link wird
an die bestätigte Adresse gesendet. Für synthetische Tests die Prüfung entsprechend
als Test dokumentieren. Es findet keine automatische Identitätsprüfung durch KI statt.

[Umsetzungsmatrix](../docs/use_cases/umsetzungsstand-2026-11-16.md) ·
[Annahmen](../docs/architecture/konten-und-zugangsverwaltung-2026-11-16.md)

Zusätzlicher Browsernachweis:

```powershell
$env:PROPERTYFLOW_DEV_SMOKE = 'true'
node --test src/test/browser/dev-accounts.test.mjs
```

Im Devprofil (`propertyflow-dev`) gibt es keine Wartezeit zwischen Codeanforderungen und
ein Stundenlimit von 100 Codes je Adresse (Entscheid Projektinhaber 28.11.2026). Im Betrieb
gelten weiterhin 1 Minute Wartezeit und 5 Codes pro Stunde.

## MCP-Fallstand mit OAuth

Für den ersten Test ein verifiziertes Mieterkonto und synthetische Fälle
verwenden. Der MCP-Zugang wird je Start eingeschaltet. Einträge
`propertyflow.mcp.*` in `.propertyflow-local/backend.properties` haben Vorrang
vor Umgebungsvariablen und Startkonfigurationen; dort keine MCP-Werte ablegen. Die Redirect-URI muss
exakt zum vorregistrierten OAuth-Client passen. Für einen lokalen Client auf
demselben Rechner kann ein Loopback-Callback verwendet werden.

```powershell
pwsh -File dev/stop.ps1 -ApplicationOnly
$env:PROPERTYFLOW_MCP_ENABLED = 'true'
$env:PROPERTYFLOW_MCP_ISSUER = 'http://127.0.0.1:8081'
$env:PROPERTYFLOW_MCP_CLIENT_ID = 'propertyflow-local-test'
$env:PROPERTYFLOW_MCP_REDIRECT_URI = 'http://127.0.0.1:8787/callback'
pwsh -File dev/start.ps1
```

Den lokalen OAuth-Client mit diesem Clientnamen und Callback-Port konfigurieren
und `http://127.0.0.1:8081/mcp` hinzufügen. Er muss Authorization Code mit
PKCE (`S256`) für öffentliche Clients unterstützen. Der Browser führt zur
Mieteranmeldung und anschliessend zur Freigabe. Unter «Meine Fälle» steht
«Verbundene Apps» für den Widerruf bereit.

### Claude Code als lokaler MCP-Client

Claude Code läuft auf demselben Rechner und braucht keinen Tunnel. Es meldet
als Callback fest `http://localhost:<Port>/callback`. PropertyFlow nimmt
`localhost` nur an, wenn genau diese URI konfiguriert ist; ein anderer Port,
Pfad oder die Schreibweise `127.0.0.1` wird abgewiesen.

In IntelliJ **PropertyFlow - Dev mit MCP (Claude Code)** starten. Die
Konfiguration setzt die folgenden Werte bereits. Ohne IDE:

```powershell
pwsh -File dev/stop.ps1 -ApplicationOnly
$env:PROPERTYFLOW_MCP_ENABLED = 'true'
$env:PROPERTYFLOW_MCP_ISSUER = 'http://127.0.0.1:8081'
$env:PROPERTYFLOW_MCP_CLIENT_ID = 'propertyflow-claude-code'
$env:PROPERTYFLOW_MCP_REDIRECT_URI = 'http://localhost:8787/callback'
$env:PROPERTYFLOW_MCP_CLIENT_NAME = 'Claude Code'
$env:PROPERTYFLOW_MCP_ROLE = 'tenant'
pwsh -File dev/start.ps1
```

```powershell
claude mcp add --transport http --client-id propertyflow-claude-code --callback-port 8787 propertyflow http://127.0.0.1:8081/mcp
```

In Claude Code mit `/mcp` den Server `propertyflow` anmelden. Der Browser führt
zur Mieteranmeldung und zur Freigabe der Mieterscopes. Claude Code fordert alle in
den Metadaten angebotenen Scopes zugleich an; `PROPERTYFLOW_MCP_ROLE=tenant`
beschränkt das Angebot auf die Mieterscopes, sonst endet die Anmeldung mit
`invalid_scope`. Für einen Mitarbeiterzugang `staff` setzen.

Die Claude-Desktop-App öffnet eine Anmeldeseite über HTTP nicht; die Anmeldung
deshalb in Claude Code im Terminal durchführen. Prüft eine Sicherheitssoftware
die MCP-Verbindungen von KI-Programmen, kann sie die Antworten verändern
(«InvalidHTTPResponse»). Mit `curl` ausserhalb von Claude lässt sich prüfen,
ob PropertyFlow korrekt antwortet.

**Sicherheitsabwägung:** Die OAuth-Richtlinie für native Apps
([RFC 8252, Abschnitt 8.3](https://datatracker.ietf.org/doc/html/rfc8252#section-8.3))
empfiehlt `127.0.0.1` statt `localhost`, weil `localhost` theoretisch umgeleitet
werden kann. Zulässig ist `localhost` dennoch. Weil nur die eine konfigurierte
Adresse gilt und PKCE weiterhin Pflicht ist, bleibt das Risiko für die lokale
Entwicklung klein. Der Issuer bleibt auf HTTPS oder `127.0.0.1` beschränkt.

### ChatGPT

Für ChatGPT die erreichbare HTTPS-Adresse oder den sicheren MCP-Tunnel
verwenden und die Client-ID und exakte Redirect-URI aus der Einrichtung
eintragen. Das Backend unterstützt Streamable HTTP für `2025-11-25` und
`2026-07-28`. Für Nachrichten ist `2026-07-28` mit URL-Elicitation erforderlich.

| Konto | OAuth-Scopes in der ChatGPT-App |
| --- | --- |
| Mieter | `tenant:cases:read`, für Kommentare `tenant:messages:write`, für neue Meldungen `tenant:cases:create` |
| Bewirtschaftung | `staff:cases:read`, für Kommentare und Nachrichten `staff:messages:write`, für Statuswechsel `staff:cases:transition` |

Je Verbindung die Scopes einer Rolle anfordern. Nach einer Änderung der
Scopes die App erneut verbinden und die gewünschte Freigabe erteilen.
Schreibaktionen werden in PropertyFlow geprüft und bestätigt. Die Bestätigung
läuft nach zehn Minuten ab. Flyway legt die Bestätigungs- und Audit-Tabellen
mit V10 an und ergänzt mit V11 Felder für Meldungen und Statuswechsel.

## KI-Formulierung im Mitarbeiterdetail

Eine kurze externe Sachanweisung eingeben und «Mit KI formulieren» wählen.
«Abbrechen» beendet den Versuch; nur ein vollständiger Vorschlag lässt sich
übernehmen. Vor dem separaten Senden den Text prüfen. Interne Memos werden nicht
an das Modell übertragen. Bei standardmässig deaktivierter KI erscheint
«Die Nachricht konnte nicht formuliert werden.»; manuelles Senden funktioniert weiter.

Die Funktion nutzt den vorhandenen Spring-AI-Chat-Provider. Dessen bewusste Aktivierung
über `PROPERTYFLOW_TRIAGE_PROVIDER=openai` sowie die bestehenden
`spring.ai.openai`-Einstellungen betrifft auch die anderen KI-Dienste.
Für diese technische Umsetzung wurde kein realer Modellanbieter aktiviert.
[Grenzen und Annahmen](../docs/architecture/ki-formulierung-2026-11-16.md)

## Lokale KI und Wissenssuche (ADR-007)

```powershell
pwsh -File dev/start.ps1 -LocalAi
```

Startet wie oben, aktiviert aber alle KI-Dienste über das lokale
[Ollama](https://ollama.com) mit seiner OpenAI-kompatiblen Schnittstelle. Kein Text
verlässt den Rechner. Voraussetzungen:

```powershell
ollama pull qwen3.5:35b-a3b
```

```powershell
ollama pull embeddinggemma:300m
```

`qwen3.5:35b-a3b` (22 GB, Mixture of Experts mit 3 Mrd. aktiven Parametern) braucht rund
24 GB freien Arbeitsspeicher und ist auf der CPU schneller und zuverlässiger als `qwen3.5:9b`
(Messung in [Block 4](../docs/abgabe/block-4-persistenz.md)). Ein kleineres Chatmodell wählt
`$env:PROPERTYFLOW_LOCAL_CHAT_MODEL = 'qwen3.5:9b'` vor dem Start.

Mit `-LocalAi` nutzt die Zuständigkeitsempfehlung die
[Vektorsuche](../docs/architecture/adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md)
statt der Stichwortsuche. Beim Start gleicht PropertyFlow im Hintergrund den Index in
PostgreSQL (pgvector, Migration V13) mit dem Manifest
`src/test/resources/retrieval/corpus-manifest.json` und den PDFs unter
`src/test/resources/retrieval/corpus/` ab. Die PDFs sind urheberrechtlich geschützt und
nicht im Repository; ohne sie bleibt der Index leer und die Empfehlung führt zur
Mitarbeiterprüfung. Der erste Abgleich bettet 29 Dokumente ein und dauert etwa eine Minute,
spätere Starts überspringen unveränderte Dokumente. Im Log steht
`Wissensindex abgeglichen: Summary[...]`.

KI-Schritte laufen asynchron über Camunda und dürfen lange dauern. Auf einem Rechner ohne
GPU braucht die Empfehlung rund 1–2 Minuten; `-LocalAi` erlaubt 5 Minuten pro Modellaufruf
(Obergrenze im Code 10 Minuten). Die Entscheidung ist in
[Block 4, Abschnitt 6](../docs/abgabe/block-4-persistenz.md) begründet.

Prüfen: als Mieter ein Anliegen wie «Die Glühbirne in der Küche ist kaputt.» erfassen,
dann im Mitarbeiterdetail die Empfehlung mit Zuständigkeit und zitierten Quellen ansehen.
Seit V13 verwendet die PropertyFlow-PostgreSQL das Image `pgvector/pgvector:0.8.1-pg16-trixie`.
Das bestehende Datenverzeichnis bleibt gültig, weil die Hauptversion 16 gleich bleibt.

### KI-Aufrufe nachvollziehen

```powershell
pwsh -File dev/start.ps1 -LocalAi -LogAi
```

`-LogAi` schreibt für jeden Modellaufruf den gesendeten Prompt (Systemanweisung und Fallkontext)
und die rohe Modellantwort in `.propertyflow-local/application.log`. Grundlage sind die
Spring-AI-Observations `spring.ai.chat.observations.log-prompt` und `log-completion`. Mitlesen:

```powershell
Get-Content .propertyflow-local/application.log -Wait | Select-String 'Prompt Content|Completion'
```

Das Log enthält Mietertexte im Klartext. Der Schalter ist nur für die lokale Entwicklung mit
synthetischen Fällen gedacht und wird im Betrieb nicht gesetzt.

## Isolierte CI-Prüfung

Die manuelle Demo läuft im integrierten Backend mit PostgreSQL, Camunda und Mailpit.
Für die Pipeline steht zusätzlich `node src/test/browser/run-integrated-regression.mjs`
bereit; Voraussetzungen und getrennte Ports stehen in [der Testanleitung](../src/test/README.md#isolierte-integrierte-browserprüfung-für-ci).
Die UI-Regressionen und der MCP-HTTP-Test verwenden das integrierte Backend.
Die [Übertragungsmatrix](../docs/architecture/frontend-demo-ablosung-2026-11-16.md)
dokumentiert die Ablösung des früheren Demo-Profils.

Camunda-Adressen werden als `camunda.client.rest-address` beziehungsweise
`camunda.client.grpc-address` konfiguriert. Die Backendprofile übernehmen dafür
`PROPERTYFLOW_CAMUNDA_URL` und `PROPERTYFLOW_CAMUNDA_GRPC_URL`. Das frühere
`camunda.client.base-url` war für den verwendeten Starter unwirksam.
