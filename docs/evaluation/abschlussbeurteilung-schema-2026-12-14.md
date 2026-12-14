# Abschlussbeurteilung: Evaluation mit produktivem Antwortschema (14.12.2026)

## Anlass

Im Nachtlauf scheiterten seit dem 29.11.2026 konstant 6 von 51 Fällen der Abschlussbeurteilung.
Die Analyse der Rohdaten (`target/nachtlauf/2026-11-29/`) ergab drei Ursachen:

| Ursache | Fälle | Befund |
|---|---|---|
| Messfehler | `brief-unambiguous-completion`, `separate-confirmations-complete`, `tenant-contradicts-staff-pessimism` | Inhaltlich richtige Antwort, aber in einen Markdown-Codeblock verpackt und deshalb als `INVALID_CLOSURE_ASSESSMENT` abgewiesen. Der Evaluationstest rief das Modell **ohne** das JSON-Schema auf, das die Produktion vorgibt. |
| Zeitlimit | `all-prerequisites` | Modellaufruf überschritt 60 s (`CLOSURE_ASSESSMENT_UNAVAILABLE`). |
| Fehlbeurteilung | `missing-reference`, `unknown-installation` | Das Modell schlägt einen Abschluss vor, obwohl der Beleg mehrdeutig ist bzw. Unwissen ausdrückt. |

## Änderung

Der Modellaufruf der Abschlussbeurteilung liegt jetzt in
[`ClosureAssessmentModel`](../../src/main/java/com/pertegato/propertyflow/recommendation/ai/ClosureAssessmentModel.java).
Produktion (`ClosureAssessmentConfiguration`) und `ClosureModelEvaluationTest` verwenden dieselbe Klasse,
also denselben Prompt und dasselbe Antwortschema (`ClosureAssessmentResponseSchema`). Das entspricht dem
Aufbau der Mitteilungs-Evaluation mit `ClosureMessageModel`.

## Messung

Modell `qwen3.5:35b-a3b` über lokales Ollama, Prompt `closure-ground-v7`, Validierung
`closure-ground-validation-v3`, Zeitlimit 60 s, ein Durchlauf am 14.12.2026.

| Korpus | Vorher (29.11.) | Nachher (14.12.) | Weiter fehlgeschlagen |
|---|---|---|---|
| Abschlussgründe (`closure-ground-corpus-v1`) | 23/24 | 23/24 | `missing-reference` |
| Zusatzfälle (`closure-ground-additional-v1`) | 11/14 | **14/14** | – |
| Abschlussregeln (`closure-rule-corpus-v2`) | 11/13 | **12/13** | `unknown-installation` |
| **Gesamt** | 45/51 | **49/51** | |

Keine neuen Fehlschläge. Die drei Messfehler sind behoben; `all-prerequisites` lief diesmal innerhalb
des Zeitlimits, das ist bei einem einzelnen Lauf kein Nachweis, dass Zeitüberschreitungen nicht mehr vorkommen.

## Offen

Die beiden verbleibenden Fälle sind echte Fehlbeurteilungen in die riskante Richtung (Abschluss statt
Prüfung). Die Validierung erkennt sie nicht, weil sie nur prüft, ob ein Zitat wörtlich im Mietertext steht,
nicht ob es das Kriterium stützt:

- `missing-reference`: «Heizung und Lüftung defekt», später nur «Es geht wieder.»; das Modell belegt damit beide Probleme.
- `unknown-installation`: «Ob er fest eingebaut ist, weiss ich nicht.» dient dem Modell als Beleg für «nicht fest eingebaut».

Automatische Abschlüsse bleiben gesperrt; beide Fälle landen damit bei einer Mitarbeiterin. Vor einer
Freigabe der Automatik sind sie zu lösen (Prompt oder deterministische Prüfung).
