# Dringlichkeitsbewertung

**Status:** Stufen, Farben, Bewertungsablauf, manuelle Anpassung und transparente Änderungshistorie vereinbart; technische Umsetzung und konkurrierende Änderungen noch zu konkretisieren.  
**Stand:** 14.11.2026 (Neubewertung während Mitarbeiterprüfung präzisiert)<br>
**Geltungsbereich:** Triage, fachliche Fallbearbeitung und Darstellung der Dringlichkeit in PropertyFlow.

## Zweck und Verbindlichkeit

Dieses Dokument ist die zentrale Quelle für die vereinbarten Dringlichkeitsstufen, ihre Bedeutung und sämtliche Dringlichkeitsfarben. Screen-Spezifikationen verlinken diese Regeln und beschreiben Darstellung, Sortierung und Filter. Die Stufen sind eine fachliche Festlegung, keine Architekturentscheidung.

Die [Vision](../vision.md) sieht KI-gestützte Dringlichkeitsbewertung unter fachlicher Verantwortung der Immobilienbewirtschaftung vor. Gemäss [Modulstruktur](../architecture/module-structure.md) verantwortet `triage` die Dringlichkeitsbewertung. Fachlicher Fallstatus und technische Analyse-/Workflow-Zustände bleiben gemäss [FALL-06](fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow) getrennt. Die Bedingungen für Mitarbeiter- und Systemabschlüsse werden gesondert unter FALL-07 geführt.

## DRING-01: Fachliche Stufen

**Vereinbart mit Marco am 09.10.2026:**

| Stufe | Bedeutung |
|---|---|
| **Kritisch** | Unmittelbare Gefahr oder drohender erheblicher Folgeschaden. |
| **Hoch** | Wesentliche Beeinträchtigung, die rasche Bearbeitung erfordert. |
| **Normal** | Reguläres Anliegen ohne erkennbare akute Gefahr. |
| **Niedrig** | Geringfügiges Anliegen ohne wesentliche Beeinträchtigung. |

Die fachliche Rangfolge lautet **Kritisch > Hoch > Normal > Niedrig**. Die Stufen legen keine konkreten Bearbeitungsfristen, SLA, automatische Beauftragung oder Abschlussberechtigung fest.

## DRING-02: Noch nicht bewertet

**«Noch nicht bewertet» ist ein eigener Bewertungszustand, keine fünfte Dringlichkeitsstufe.** Ohne fachlich verwendbare Bewertung wird keine niedrige Dringlichkeit angenommen. Bei einem technischen Analysefehler bleiben vorhandene fachliche Daten erhalten. Der laufende Camunda-Prozess kann eine Mitarbeiterprüfung veranlassen. Für die Fallbearbeitung gilt [FALL-06](fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow).

Die Platzierung unbewerteter Fälle und der zweite Sortierwert der Mitarbeiterliste sind in [Screen 02](../frontend/ansicht-02-mitarbeiter-falluebersicht.md) vereinbart. Diese Darstellungsentscheidung ändert nicht die fachliche Rangfolge der vier Stufen.

## DRING-03: Menschliche Prüfung und Darstellung

Menschliche Entscheidungen sind bei Kosten bzw. verbindlicher externer Beauftragung, sehr dringlichen oder schwerwiegenden Fällen sowie starken oder eskalierten Mieterbeschwerden gemäss [FALL-10](fallverwaltung.md#fall-10-automatisierung-und-menschliche-freigabe) verpflichtend. Ausserhalb dieser Grenzen sind die ausdrücklich vereinbarten automatischen Schritte und Systemabschlüsse zulässig. LLM-Ausgaben sind nicht vertrauenswürdig und müssen vor fachlicher Verwendung validiert werden; relevante Empfehlungen bleiben gemäss Projekt-Kontext und ADR-001 nachvollziehbar.

Prüfbedarf und Dringlichkeitsstufe sind getrennte Angaben. Eine starke Beschwerde wird nicht allein wegen ihres Tons «Kritisch»; eine manuell niedrigere Einstufung beseitigt umgekehrt keine verpflichtende menschliche Prüfung. Der Vorrang manueller Einstufungen nach DRING-06 bleibt erhalten.

Dringlichkeit wird gemäss [UC-002](../use_cases/UC-002-mieteranliegen-anzeigen.md) textlich dargestellt und nicht ausschliesslich über Farbe vermittelt. **Darstellung in UI2 präzisiert am 10.10.2026:** Die Fallübersicht zeigt nur die wirksame Stufe mit Farbe und Text, ohne Bewertungsquelle. Die Quelle bleibt gespeichert und in der Detailansicht bzw. freigegebenen Änderungshistorie nachvollziehbar. Die aktuelle Stufe und ihre Änderungsquelle werden fachlich weiterhin unterschieden: «System» für die automatische Prozessbewertung, «Immobilienverwaltung» für die manuelle Anpassung durch einen berechtigten Mitarbeiter. Eine automatisch gespeicherte Dringlichkeit ist keine abschliessende menschliche Entscheidung über die weitere Bearbeitung oder den Fallabschluss.

## DRING-04: Farbkennzeichnung

**Zentrale Farbdefinition für alle Ansichten:** Die Farbfamilien wurden am 09.10.2026 vereinbart; die in UI1, UI2 und UI3 bestätigten Hintergrund-/Textfarben werden seit 21.10.2026 ausschliesslich hier gepflegt. Die Kreisfarben übernehmen den bestehenden Stand der gemeinsamen Frontend-Demo.

| Stufe / Bewertungszustand | Farbfamilie | Hintergrund der Kennzeichnung | Text der Kennzeichnung | Kreis im Änderungsverlauf |
|---|---|---|---|---|
| Kritisch | Rot | `#FEE2E2` | `#B91C1C` | `#DC2626` |
| Hoch | Orange | `#FFEDD5` | `#9A3412` | `#F97316` |
| Normal | Gelb | `#FEF3C7` | `#854D0E` | `#EAB308` |
| Niedrig | Grün | `#DCFCE7` | `#166534` | `#16A34A` |
| Noch nicht bewertet | Blau | `#DBEAFE` | `#1D4ED8` | `#1D4ED8` |

Diese Werte gelten einheitlich für Fallköpfe, Fallübersicht, manuelle Stufenauswahl und Änderungshistorie in allen Ansichten, einschliesslich schmaler Darstellung. Hintergrund und Text werden als festes Paar verwendet; die Kreisfarbe ist für die ergänzenden Kreise im Änderungsverlauf vorgesehen, nicht als Ersatz für die Textfarbe. «Noch nicht bewertet» bleibt ein Bewertungszustand und keine fünfte Dringlichkeitsstufe.

Die Kennzeichnung ergänzt immer den sichtbaren Stufentext. Status, Prüfbedarf und Antwortbedarf müssen von der Dringlichkeit unterscheidbar bleiben. Die Kontraste sind an den tatsächlich umgesetzten Komponenten zu prüfen; die Festlegung der Farbwerte ist kein ausgeführter Kontrastnachweis.

**Pflege und Umsetzung:** Andere Dokumente und Wireframes verlinken DRING-04, statt Farbnamen oder Farbcodes erneut festzulegen. Die gemeinsame [CSS-Datei](../../src/main/resources/static/css/propertyflow.css) setzt diese Vorgabe für alle Ansichten mit `urgency-*` und `urgency-dot-*` um (Index 0: noch nicht bewertet, 1: kritisch, 2: hoch, 3: normal, 4: niedrig). Änderungen der Farbdefinition werden hier vorgenommen und in dieser gemeinsamen Umsetzung nachgeführt; ansichtsspezifische Farbabweichungen werden nicht eingeführt. Allgemeine Aktions-, Status- und Nachrichtenfarben gehören nicht zur Dringlichkeitspalette.

## DRING-05: Erst- und Neubewertung im Prozess

**Vereinbart:** Nach dauerhafter Annahme der ursprünglichen Mieter-Mitteilung wird die Dringlichkeit erstmals im Camunda-gesteuerten Ablauf berechnet. Jede weitere dauerhaft gespeicherte Mieter-Nachricht veranlasst erneut eine Bewertung im bestehenden Camunda-Fallprozess. PropertyFlow-Worker und fachliche Services führen die Bewertung aus, validieren das Ergebnis und speichern die fachlich verwendete Stufe in PropertyFlow. Eine Nachricht eröffnet keinen zweiten führenden Fallprozess (FALL-06, KOM-03).

Die Erstbewertung verwendet die ursprüngliche Fallbeschreibung. Für jede Neubewertung übergibt Camunda die Case-ID und die ID der auslösenden gespeicherten Mieternachricht. Der Worker lädt aus der Falldatenbank die ursprüngliche Beschreibung und den für die Dringlichkeit relevanten Nachrichtenverlauf bis einschliesslich dieser Nachricht. Er kennzeichnet sie in der Eingabe an Triage als Auslöser. Später gespeicherte Nachrichten gehören zu ihren jeweiligen Neubewertungen. [UC-016](../use_cases/UC-016-dringlichkeit-automatisch-bewerten.md) · [SS-003](../architecture/schnittstellenentwurf-block-3.md#ss-003--camunda-integrationsvertrag)

**Bestätigt am 14.11.2026:** Die Neubewertung findet auch während «Mitarbeiterprüfung erforderlich» statt. Ein zulässiges aktuelles Ergebnis darf unter Wahrung des manuellen Vorrangs nach DRING-06 gespeichert werden. Dringlichkeit und Bearbeitungsstatus bleiben getrennt: Eine geänderte Dringlichkeit oder eine erkannte Behebung beendet die Mitarbeiterprüfung nicht. Der Status bleibt bis zu einer bewussten Mitarbeiterentscheidung erhalten, unabhängig davon, wer den Prüfbedarf ausgelöst hat. Veraltete Ergebnisse überschreiben keine spätere Mitarbeiterentscheidung. [FALL-06](fallverwaltung.md#vorrang-einer-laufenden-mitarbeiterprüfung)

Die Grenze von 2’000 UTF-16-Codeeinheiten gilt je Fallbeschreibung und je Mieternachricht. Für den zusammengesetzten Modellkontext sind eine eigene Grenze und die Auswahl des relevanten Verlaufs bei längeren Fällen festzulegen. [FALL-02](fallverwaltung.md#fall-02-erfolgreiche-annahme) · [KOM-03](fallkommunikation.md#kom-03-asynchrone-fallkommunikation)

Solange weder eine erfolgreiche Systembewertung noch eine manuelle Einstufung vorliegt, gilt «Noch nicht bewertet». Eine im Fallprozess zugelassene manuelle Einstufung kann bereits vor dem ersten Systemergebnis wirksam sein und ist gemäss DRING-06 geschützt. Während einer Neubewertung bleibt die bisher gespeicherte Stufe sichtbar. Ein fehlgeschlagener Versuch ersetzt sie nicht durch eine erfundene Stufe und erzeugt keine erfolgreiche Stufenänderung. Bei aktivem Fall gilt für den Bearbeitungsstatus und den Analysehinweis FALL-05.

## DRING-06: Manuelle Anpassung

**Vereinbart:** Ein berechtigter Mitarbeiter kann im Falldetail eine Dringlichkeitsstufe festlegen, wenn der laufende Camunda-Fallprozess diese Aktion erlaubt. PropertyFlow leitet die fachliche Einstufung an Camunda weiter und übernimmt die bestätigte Änderung gemäss [FALL-06](fallverwaltung.md#fall-06-fachlicher-status-und-technischer-workflow). Die Mieteransicht bleibt bezüglich Dringlichkeit ausschliesslich lesend gemäss ZUG-04.

Die manuelle Anpassung wird in PropertyFlow gespeichert und mit der Änderungsquelle «Immobilienverwaltung» nachvollziehbar.

**Bedienung in UI3 bestätigt am 10.10.2026:** «Dringlichkeit ändern» im rechten Bereich, Auswahl einer der vier fachlichen Stufen und bewusste Übernahme mit «Speichern». Die Auswahl allein verändert keine Einstufung. «Noch nicht bewertet» ist keine auswählbare Stufe. **Bestätigt am 10.10.2026:** Eine kurze Begründung ist optional und wird bei der Speicherung intern mit der Änderung nachvollziehbar festgehalten. Sie erscheint weder beim Mieter noch in Benachrichtigungen und ist keine zulässige Grundlage der KI-Kommunikationsformulierung. **Konfliktverhalten in UI3 bestätigt am 10.10.2026:** Vor dem Speichern prüft das System serverseitig auf zwischenzeitliche Einstellungsänderungen. Bei Konflikt wird keine manuelle Änderung übernommen; die aktuellen Einstellungen werden neu geladen und «konnte nicht erfolgreich gespeichert werden» angezeigt. Nachrichteneingabe und laufender KI-Stream bleiben erhalten. Prüfung und Speicherung müssen konsistent gegen gleichzeitige Änderungen abgesichert sein. Weitere Rückmeldungen und technische Versionierung bleiben zu konkretisieren.

**Vereinbart:** Eine manuell gesetzte Dringlichkeitsstufe hat Vorrang und darf vom System nicht überschrieben werden. Dies gilt auch nach weiteren Mieter-Nachrichten und bei gleichzeitig oder verspätet eintreffenden automatischen Ergebnissen. Eine weitere manuelle Anpassung durch berechtigte Mitarbeitende bleibt möglich und wird erneut historisiert.

Die automatische Neubewertung nach jeder Mieter-Nachricht bleibt bestehen. Ihr Ergebnis wird getrennt von der wirksamen manuellen Stufe als Systembewertung geführt und ersetzt diese nicht. Ohne Änderung der wirksamen Stufe entsteht kein mieteröffentlicher Stufenwechsel und keine Änderungsmail. Die Darstellung eines abweichenden Systemergebnisses im Mitarbeiterdetail bleibt zu konkretisieren. Ein Zurücksetzen auf automatische Einstufung ist nicht vereinbart; eine solche Funktion wird nicht stillschweigend eingeführt. Persönlich angemeldete Mitarbeitende haben diese Berechtigung über die Mitarbeiterrolle gemäss ZUG-04. Die technische Synchronisierung bleibt festzulegen.

### Wann ändert eine Systembewertung die sichtbare Stufe?

Das Beispiel setzt ein gültiges, aktuelles Ergebnis für einen aktiven
Fall voraus. PropertyFlow prüft beim Speichern, welche Einstufung gilt.

```mermaid
flowchart TB
    MANUELL{"Manuelle Stufe<br/>gesetzt?"}
    MANUELL -->|Ja| SEPARAT["Systembewertung<br/>getrennt speichern"]
    MANUELL -->|Nein| NEU{"Erste Einstufung<br/>oder andere Stufe?"}
    NEU -->|Nein| UNVERAENDERT["Bewertung intern<br/>festhalten"]
    SEPARAT --> STILL["Stufe bleibt gleich<br/>Keine Dringlichkeitsmail"]
    UNVERAENDERT --> STILL
    NEU -->|Ja| WIRKSAM["Stufe und Änderungshistorie<br/>gemeinsam speichern"]
    WIRKSAM --> MAIL["Änderung anzeigen und<br/>E-Mail beauftragen"]
```

## DRING-07: Änderungshistorie und Mietertransparenz

**Vereinbart:** Jede gespeicherte Änderung der Dringlichkeit wird in einer dauerhaften, chronologischen Änderungshistorie festgehalten. Dazu gehört auch die erste Einstufung aus «Noch nicht bewertet». Frühere Einträge werden durch eine Neubewertung oder manuelle Anpassung nicht überschrieben.

Jeder Eintrag enthält mindestens vorherigen Bewertungszustand bzw. vorherige Stufe, neue Stufe, serverseitigen Zeitpunkt und Änderungsquelle (System oder Mitarbeiter). Intern muss die tatsächliche Mitarbeiteridentität bzw. die auslösende Prozess-/Bewertungsreferenz nachvollziehbar bleiben. Die externe Anzeige verwendet die Rollenbezeichnungen «System» und «Immobilienverwaltung»; persönliche Mitarbeiternamen werden dadurch nicht automatisch veröffentlicht. Speicherung erfolgt in UTC, Anzeige in Europe/Zurich.

Die aktuelle Stufe und alle fachlichen Stufenänderungen werden dem berechtigten Mieter in [Screen 01](../frontend/ansicht-01-mieter-fallansicht.md) transparent angezeigt. Diese Einträge sind eigene strukturierte fachliche Ereignisse, keine nachträglich generierten Kommunikationsnachrichten. Interne Memos, interne Begründungen, Prompts und technische Prozessdaten bleiben ausgeschlossen. Die Historie bestätigt die gespeicherte Änderung, nicht die Zustellung einer E-Mail.

Eine erneute Bewertung mit unveränderter Stufe erzeugt keine fingierte Stufenänderung; die Nachvollziehbarkeit des Bewertungsversuchs bleibt intern erforderlich. Wiederholungen derselben Änderung erzeugen keinen zweiten Historieneintrag. Historie und aktuelle Stufe müssen konsistent gespeichert werden. Mieteröffentliche Stufenänderungen lösen eine Benachrichtigung gemäss [BEN-01](benachrichtigungen-und-zustellung.md#ben-01-auslöser-und-ausschlüsse) aus.

## DRING-08: Dringlichkeit bei abgeschlossenen Fällen

**Vereinbart am 10.10.2026:** Bei einem abgeschlossenen Fall bleibt die wirksame Dringlichkeit nur lesbar. Weder Mitarbeitende noch Systembewertungen dürfen sie im abgeschlossenen Zustand ändern. Eine manuelle Anpassung setzt die vorherige bestätigte Wiedereröffnung durch einen Mitarbeiter nach FALL-07 voraus. Die serverseitige Prüfung muss auch gleichzeitige Abschlüsse und verspätete Bewertungsergebnisse berücksichtigen; solche Ergebnisse dürfen die Sperre nicht umgehen. Nach Wiedereröffnung gelten weiterhin der manuelle Vorrang und die Historisierungsregeln.

## Offene Konkretisierungen

- Kriterien und repräsentative Grenzfälle zur Einordnung in die vereinbarten Stufen.
- Konkrete Validierung und Übernahme einer automatischen Bewertung; die manuelle Anpassung ist für angemeldete Mitarbeitende mit Mitarbeiterrolle vorgesehen.
- Technische Synchronisierung konkurrierender Bewertungen und manueller Änderungen, veralteter Ergebnisse sowie mehrerer rasch aufeinanderfolgender Mieter-Nachrichten. Der vereinbarte Vorrang manueller Einstufungen muss auch bei gleichzeitigem Speichern wirksam bleiben.
- Technische Durchsetzung der bestätigten Änderungssperre im abgeschlossenen Zustand, einschliesslich konkurrierender Abschlüsse und verspäteter Systembewertungen.
- Technische Werte, Validierung und Service-/Persistenzverträge.

Diese offenen Umsetzungs- und Konfliktregeln ändern die vereinbarten Auslöser, die manuelle Anpassung und die Transparenz der Historie nicht. Konkrete Fristen benötigen bei Bedarf eine separate fachliche Vereinbarung.

## Prüfkriterien für die spätere Umsetzung

- **DRING-AK-01:** Die vier Stufen werden mit den vereinbarten Bedeutungen und der Rangfolge aus DRING-01 verwendet.
- **DRING-AK-02:** Fehlende Bewertung bleibt von Niedrig unterscheidbar; Analysefehler und Fallstatus werden nicht als Dringlichkeitsstufe behandelt.
- **DRING-AK-03:** Die Anzeige bleibt ohne Farbwahrnehmung verständlich; eine KI-Empfehlung wird nicht als abschliessende menschliche Entscheidung ausgegeben.
- **DRING-AK-04:** Die Farbkennzeichnung folgt der bestätigten Zuordnung aus DRING-04 und enthält immer die textliche Bezeichnung. Die bei der Gestaltung gewählten Kombinationen werden auf ausreichende Kontraste geprüft.
- **DRING-AK-05:** Die ursprüngliche Einreichung und jede weitere gespeicherte Mieter-Nachricht veranlassen eine Bewertung im bestehenden Camunda-Prozess. Wiederholungen eröffnen keinen zweiten führenden Prozess und duplizieren keine Stufenänderung.
- **DRING-AK-06:** Ein berechtigter Mitarbeiter kann die Stufe im Detail ändern, wenn der laufende Fallprozess die Aktion erlaubt. Ein direkter Backend-Aufruf bei ausstehendem Prozessstart, unerreichbarem Camunda oder mit Mieterberechtigung wird abgewiesen. Die erfolgreiche Änderung bleibt intern einem konkreten Mitarbeiter zugeordnet.
- **DRING-AK-07:** Erstbewertung und spätere Stufenänderungen erhalten eine konsistente Historie mit altem/neuem Wert, Zeitpunkt und Quelle. Der Mieter sieht diese strukturierten Änderungen, jedoch keine internen Memos, Begründungen oder Prozessreferenzen.
- **DRING-AK-08:** Bei fehlgeschlagener Neubewertung bleibt die bisherige Stufe erhalten. Unveränderte Neubewertung erzeugt keinen Stufenwechsel oder zusätzliche Änderungsmail. Konkurrenz- und Wiederholungsfälle werden nach dem noch festzulegenden Vertrag geprüft.
- **DRING-AK-09:** Eine manuelle Einstufung bleibt nach neuen Mieter-Nachrichten und automatischen Neubewertungen wirksam. Ein gezielter Konkurrenztest mit verspätetem Systemergebnis weist nach, dass das System die manuelle Stufe nicht überschreibt. Das getrennte Systemergebnis erzeugt keinen mieteröffentlichen Stufenwechsel oder Änderungs-Mailauftrag. Eine weitere berechtigte manuelle Änderung wird historisiert.

- **DRING-AK-10:** Während «Mitarbeiterprüfung erforderlich» eine Mieternachricht speichern und die Neubewertung ausführen. Ohne manuelle Einstufung kann die neue zulässige Systembewertung wirksam werden; mit manueller Einstufung bleibt deren Vorrang erhalten. In beiden Fällen bleiben Bearbeitungsstatus und dieselbe Mitarbeiteraufgabe unverändert, auch bei erkannter Behebung oder niedrigerer Dringlichkeit. Die Herkunft des Prüfbedarfs erlaubt keine Ausnahme.

Dies sind Anforderungen an spätere Prüfungen, keine ausgeführten Testnachweise.

### Unveränderte manuelle Einstufung – Präzisierung vom 13.10.2026

Wird eine bereits manuell gesetzte Stufe erneut unverändert gespeichert, entstehen weder ein weiterer Historieneintrag noch eine neue Fallversion; eine dabei eingegebene Begründung wird nicht separat gespeichert. Die erfolgreiche Operations-ID bleibt für Wiederholungsschutz vermerkt. Versions- und Abschlusssperren gelten weiterhin. Wird dagegen eine Systembewertung bei gleicher Stufe erstmals manuell bestätigt, wechselt die Quelle auf «Immobilienverwaltung». Diese Bestätigung wird mit Zeitpunkt und optionaler Begründung intern dokumentiert und aktiviert den manuellen Vorrang. Sie erzeugt keinen mieteröffentlichen Stufenwechsel und keine Dringlichkeitsänderungsmail. Die aktuelle Quelle bleibt in der Detailansicht sichtbar.
