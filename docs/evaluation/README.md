# Evaluation und Prüfkriterien

Dieser Ordner beschreibt, **was PropertyFlow erfüllen soll und wie dieses Verhalten geprüft wird**. Er enthält die Evaluations- und Sicherheitsbasis sowie geplante Prüffälle für KI-Funktionen und den Fallprozess.

Prüfkriterien und geplante Tests sind noch keine bestandenen Nachweise. Die Dokumente unterscheiden zwischen erwartetem Verhalten, vorhandenen Tests und tatsächlich ausgeführten Prüfungen. Verbindliche Fachregeln bleiben in den jeweils verlinkten Spezifikationen massgebend.

## Dokumente

| Datei | Zweck |
|---|---|
| [Evaluations- und Sicherheitsbasis](evaluationsgrundlage.md) | Qualitative KI-Prüffälle, Akzeptanzkriterien, Vertrauensgrenzen, Guardrails und menschliche Freigaben; ergänzt um die Einordnung der Frontend-Testabdeckung. |
| [Prüffälle zum Fallprozess](fallprozess-prueffaelle.md) | Geplante Integrationstests für PropertyFlow und Camunda: private Lampe, Lüftungsfilter und unklare Zuständigkeit; einschliesslich erwarteter Zustände und Wiederholungsprüfungen. |

## Prüfberichte und Messungen

| Datei | Inhalt |
|---|---|
| [Integrierter Devbetrieb ohne KI](devbetrieb-2026-11-16.md) | Prüfung des Devbetriebs vom 16.11.2026 |
| [Formulierung und Konsolidierung](ki-formulierung-2026-11-16.md) | Technische Prüfung der KI-Formulierung vom 16.11.2026 |
| [Konten und Fallzugänge](konten-und-zugriffe-2026-11-16.md) | Technischer Nachweis vom 16.11.2026 |
| [Findings und technische Regression](regression-2026-11-25.md) | Regression vom 25.11.2026; kein vollständig grüner Gesamtlauf |
| [Retrieval-Spike](retrieval/retrieval-spike.md) | Semantische Suche: Messungen und Integrationsentscheid (Block 4) |
| [Abschlussbeurteilung mit Antwortschema](abschlussbeurteilung-schema-2026-12-14.md) | Analyse der 6 Fehlfälle im Nachtlauf, Evaluation auf produktives Schema umgestellt: 45/51 → 49/51 (14.12.2026) |
| [Nachtlauf KI-Evaluation](nachtlauf/) | [Ergebnisse der einzelnen Prüfungen lesen](#nachtlauf-ki-evaluation) |

### Nachtlauf KI-Evaluation

Der [Nachtlauf](../../dev/nightly-evaluation.ps1) meldet Wissenssuche,
Abschlussbewertung und Abschlussmitteilungen getrennt. Im
[Bericht vom 14.12.2026](nachtlauf/2026-12-14.md) lief nur die Wissenssuche.
Die damalige Erfolgsmeldung gilt nur für diesen Test. Für die vier
Abschlusskorpora enthält der Bericht keine Ergebnisse.

- `-SkipClosure` lässt beide Abschlussprüfungen aus. `-SkipRetrieval` lässt die Wissenssuche aus.
- Exitcode `0` gilt für die ausgewählten Prüfungen. Alle müssen vollständig bestanden sein.
  Die Abschlussbewertung umfasst drei Korpora, die Abschlussmitteilungen einen.
- Exitcode `1` meldet Fehler oder unvollständige Nachweise, etwa übersprungene Tests
  oder Zwischenstände. Exitcode `2` meldet fehlende Voraussetzungen oder eine leere Auswahl.

Auch ein vollständig bestandener Nachtlauf erteilt keine
[fachliche Freigabe für automatische Fallabschlüsse](automatischer-abschluss.md#technisch-umgesetzt-fachliche-freigabe-weiterhin-gesperrt).
Die [Berichtstests](../../src/test/powershell/nightly-evaluation.test.ps1) laufen
mit `pwsh -NoProfile -File src/test/powershell/nightly-evaluation.test.ps1` ohne Ollama und Datenbank.

## Historische Nachweise aus Block 2

Die folgenden Dateien dokumentieren lokale Demo-Prüfungen vom 12.10.2026. Sie belegen keinen aktuellen Produktivstand. Messbedingungen, Ergebnisse und Grenzen sind im [Block-2-Prüfprotokoll](../ai-usage/block2-oberflaechen-pruefung.md) erläutert.

| Datei | Inhalt |
|---|---|
| [Browserbericht](evidence/block2/browser.json) | Ergebnisse der Browserprüfungen, unter anderem zur Barrierefreiheit. |
| [Performance-Messbericht](evidence/block2/performance.json) | Einzelmessungen und Messprofil der Performance-Prüfung. |
| [Screenshot der sicheren Textausgabe](evidence/block2/stream-safe-text.png) | Visueller Nachweis zur Darstellung gestreamter Inhalte als Text. |

## Abgrenzung zu AI Usage

[AI Usage](../ai-usage/README.md) dokumentiert den KI-Einsatz bei der Entwicklung, Reviews, Korrekturen, Erkenntnisse und ausgeführte Nachweise. Hier stehen die Prüfgrundlagen und erwarteten Ergebnisse. Erkenntnisse aus einer Prüfung werden im passenden Prüfprotokoll festgehalten; daraus abgeleitete Änderungen an Fachregeln oder Prüfkriterien werden in deren zuständigen Dokumenten nachgeführt.


## Automatische Abschlussgründe

[Abschlussprüfung und Modellevaluation](automatischer-abschluss.md) beschreibt
Format-/Quellenprüfung, zusätzliche Regelfreigabe und den versionierten synthetischen
Bestände für Abschlussbewertung, synthetische Regeln und individuelle Mitteilung.
Echte Generierung, kontrollierte Entwurfsprüfung und zusätzliche Textsichtung werden
getrennt ausgewiesen. Ein technischer Vertragsnachweis ist keine semantische Freigabe.
Ergebnisse stehen im [Entwicklungsbericht](../ai-usage/abschluss-evaluation-2026-11-16.md).
