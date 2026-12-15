# Oberflächen

Spezifikationen der vier Ansichten von PropertyFlow. Die fachlichen Regeln stehen in den
[Spezifikationen](../specifications/); den technischen Umsetzungsstand zeigt die
[Umsetzungsmatrix](../use_cases/umsetzungsstand-2026-11-16.md).

| Ansicht | Inhalt |
|---|---|
| [Screen 01 – Mieter-Fallansicht](ansicht-01-mieter-fallansicht.md) | Neuerfassung, aktiver und abgeschlossener Fall aus Sicht der Mieterin oder des Mieters |
| [Screen 02 – Mitarbeiter-Fallübersicht](ansicht-02-mitarbeiter-falluebersicht.md) | Fallliste mit Sortierung, Filtern und Dringlichkeit |
| [Screen 03 – Mitarbeiter-Falldetailansicht](ansicht-03-mitarbeiter-falldetail.md) | Verlauf, Mitarbeiteraktionen, Nachrichten, Memos und KI-Formulierung |
| [Screen 04 – Anmeldung per E-Mail-Einmalcode](ansicht-04-login.md) | Anmeldung für Mitarbeitende und Mieter |

## Gestaltungsentwürfe

Die Bilder unter [`design/`](design/) sind die am 10.–12.11.2026 bestätigten **Gestaltungsentwürfe**
(Desktop, Tablet, Mobile). Sie sind keine Screenshots der laufenden Anwendung. Seither ergänzte
Elemente, etwa die Verarbeitungsanzeige der KI-Kette (#61, #62), sind darin nicht enthalten.

## Gemeinsame Gestaltung der Fallansichten

Die am 10.10.2026 bestätigten Werte gelten für die Mieter-Fallansicht (UI1),
die Fallübersicht (UI2) und das Mitarbeiter-Falldetail (UI3). Massgeblich
sind die Grössen in CSS-Pixeln und die Farbcodes in den Tabellen. Die Ansichten
verwenden weisse Karten mit abgerundeten Ecken und dezenten Rahmen auf hellem
Hintergrund, dunkle Schrift und Blau für Aktionen. Die JPGs veranschaulichen
die Gestaltung. Layout, Scrollverhalten und Abläufe sind je Ansicht beschrieben.

### Schriftgrössen

Die Schriftfamilie ist Inter mit der Systemschrift des Geräts als Ersatz.
Das Schriftgewicht 400 entspricht normaler Schrift, 600 halbfetter Schrift.

| Textelement | Ab 768 px Breite | Unter 768 px Breite | Gewicht |
|---|---|---|---|
| Allgemeine Seitentitel | 30 px | 24 px | 600 |
| Kompakte Falltitel in UI1 und UI3 | 24 px | 22 px | 600 |
| Kartenüberschrift | 20 px | 20 px | 600 |
| Nachrichtentext, Formulare und Tabellen | 16 px | 16 px | 400 |
| Buttons und Feldbeschriftungen | 14 px | 14 px | 600 |
| Zeitangaben und ergänzende Informationen | 14 px | 14 px | 400 |

Bei geringer Fensterhöhe hat die
[Ausnahme für den Seitentitel der Fallübersicht (UI2)](ansicht-02-mitarbeiter-falluebersicht.md#bestätigte-schriftgrössen-abstände-und-farben) Vorrang.

Nachrichtentexte erhalten einen Zeilenabstand von 1,5.

### Abstände und Formen

| Abstand / Form | Wert |
|---|---|
| Seitenrand Desktop / Mobil | 24 px / 16 px |
| Abstand zwischen Karten | 16 px |
| Innenabstand Karten | 20 px |
| Innenabstand Nachrichtenblasen | 16 px |
| Abstand zwischen Nachrichten | 12 px |
| Abstand Feldlabel zum Feld | 8 px |
| Mindesthöhe der Bedienelemente (auch Buttons und Eingabefelder) | 44 px |
| Eckenradius Karten | 10 px |
| Eckenradius Felder und Buttons | 6 px |
| Rahmenstärke | 1 px |

### Grundfarben

| Grundfarbe | Farbcode |
|---|---|
| Seitenhintergrund | `#F2F8FC` |
| Karten und Eingabefelder | `#FFFFFF` |
| Haupttext | `#172033` |
| Ergänzende Texte und Zeitangaben | `#52627A` |
| Kartenrahmen | `#DCE5EF` |
| Eingabefeldrahmen | `#8292A8` |
| Aktionen und Links | `#006FBB` |
| Button bei Hover | `#005A99` |
| Text auf primären Buttons | `#FFFFFF` |
| Neutrale Statusanzeige | Hintergrund `#E9EEF5`, Text `#42536B` |

[DRING-04](../specifications/dringlichkeitsbewertung.md#dring-04-farbkennzeichnung)
legt die Farbfamilien, Hintergrund- und Textfarben sowie die Verlaufskreise für
die Dringlichkeit fest. Die Farben und Kennzeichnungen der Nachrichtenblasen
richten sich nach der [Mieter-Fallansicht (UI1)](ansicht-01-mieter-fallansicht.md#bestätigte-schriftgrössen-abstände-und-farben)
oder dem [Mitarbeiter-Falldetail (UI3)](ansicht-03-mitarbeiter-falldetail.md#bestätigte-schriftgrössen-abstände-und-farben).

Die Kontrastprüfung an den umgesetzten Komponenten steht noch aus.
