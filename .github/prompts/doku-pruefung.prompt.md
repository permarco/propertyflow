---
description: Gesamte Projektdokumentation auf Links, Kohärenz, Grafiken, Code-Abgleich, offene Punkte, veraltete Texte und Guideline-Kandidaten prüfen und korrigieren
---

Prüfe die gesamte Projektdokumentation von PropertyFlow (docs/**, README.md, AGENTS.md,
.github/copilot-instructions.md) auf Korrektheit und Aktualität und korrigiere die Befunde.
Antworte auf Deutsch (Schweizer Schreibweise, kein ß). Halte Befunde und Korrekturen in
einem Bericht unter docs/ai-usage/doku-pruefung-<Datum>.md fest.

Freigaberegeln:
- Gewöhnliche Dokumentationsbefunde (Links, veraltete Status- und «steht aus»-Angaben,
  falsche Zahlen, fehlende Inhaltsverzeichnisse, Hinweise «historisch», Alternativtexte,
  Demo-Reste usw.) korrigierst du direkt, ohne vorher zu fragen.
- Guidelines (docs/specifications/*_GUIDELINES.md) und .github/copilot-instructions.md
  steuern die Codegenerierung direkt. Sie änderst du NUR nach meiner ausdrücklichen
  Zustimmung zu jedem einzelnen Kandidaten (siehe Punkt 7).
- Gravierende Abweichungen legst du mir vor, statt sie selbst zu entscheiden. Gravierend ist:
  Code und Spezifikation/ADR widersprechen sich im fachlichen Verhalten und es ist nicht
  eindeutig, welche Seite gilt; eine Korrektur würde Code, BPMN oder Datenbank ändern;
  eine Fachregel oder ein ADR müsste inhaltlich geändert werden; Dokumente würden
  gelöscht oder grössere Abschnitte entfernt.

Prüfe in dieser Reihenfolge:

1. Links
   - Alle relativen Datei- und Ankerlinks. Anker nach GitHub-Regeln berechnen
     (Kleinbuchstaben, Umlaute bleiben erhalten, Satzzeichen entfernt, Leerzeichen → "-").
   - Bildverweise (![](...)) und eingebettete Grafiken: Datei vorhanden?
   - Verweise auf Code (Pfade, Klassen, Methoden, Properties, Testklassen, Skripte, Ports):
     existieren sie noch im Repository?

2. Kohärenz der Spezifikationen
   - Regel-IDs (KOM-, FALL-, ZUG-, DRI-, BEN-, MCP- usw.): eindeutig, keine Lücken ohne
     Begründung, überall gleicher Titel.
   - Use Cases (docs/use_cases) ↔ Specs (docs/specifications): Verweise in beide Richtungen
     vollständig und inhaltlich passend.
   - Fallstatus, Rollen, Fachbegriffe: identisch in Specs, Use Cases, BPMN-Doku und ADRs.
   - Widersprüche zu angenommenen ADRs (docs/architecture/adr) – das ADR ist massgebend.

3. Grafiken und Diagramme
   - Mermaid-Diagramme: syntaktisch gültig (rendern sie auf GitHub?), Knoten/Status/Pfeile
     passen zum Text desselben Dokuments und zum Code (Status, BPMN-Elemente, Module,
     Container, Abhängigkeiten).
   - C4-Diagramme ↔ module-structure.md ↔ tatsächliche Pakete unter src/main/java.
   - BPMN-Darstellungen in der Doku ↔ Modelle unter src/main/resources/bpmn
     (Element-IDs, Gateways, Fehlerpfade, Timer).
   - Bilder (docs/frontend/design, docs/abgabe/bilder, evidence): Zeigen Screenshots und
     Entwürfe noch den aktuellen Stand der Oberfläche oder sind sie als historisch markiert?
     Werden sie überhaupt verlinkt? Haben sie einen sinnvollen Alternativtext?
   - Doppelte Diagramme desselben Sachverhalts, die voneinander abweichen.

4. Abgleich mit dem Code (Code ist der Ist-Stand, Doku das Soll – Abweichungen nur melden)
   - Beschriebene Status, BPMN-Prozesse/Job-Typen (src/main/resources/bpmn,
     *BpmnConstants), Properties (application*.properties), CI-Jobs (.github/workflows),
     Dev-Skripte (dev/) und Testklassen.

5. Offene Punkte
   - Alle Stellen mit TODO, offen, noch nicht, folgt, geplant, Platzhalter, TBD.
   - Je Stelle einordnen: (a) erledigt – Text veraltet, (b) wirklich offen,
     (c) bewusst ausgeklammert. Bei (a) mit Beleg im Code oder in git log.

6. Veraltete oder überflüssige Texte
   - Datierte Prüfprotokolle, deren Aussagen heute als aktueller Stand gelesen würden.
   - Beschreibungen der frontend-demo statt des integrierten Backends.
   - Alte Branch-/Commit-/Versionsangaben, doppelte oder widersprüchliche Dokumente,
     verwaiste Dateien (von keiner anderen Datei verlinkt).

7. Kandidaten für die Guidelines (CAMUNDA_GUIDELINES.md, JAVA_GUIDELINES.md,
   MCP_GUIDELINES.md, .github/copilot-instructions.md)
   - Suche in Specs, ADRs, Architektur-Dokumenten, Prüfprotokollen und ai-usage nach
     Regeln und Erkenntnissen, die ALLGEMEIN gelten, nicht nur für einen Use Case,
     z. B. Idempotenz von Job-Workern, Timeout-Kette, Umgang mit Lease/Outbox,
     Teststrategie (PostgreSQL statt H2), Fehlerbehandlung, Kommentarsprache,
     KI-Aufrufe mit Structured Output, wiederkehrende Fehler aus Reviews.
   - Prüfe auch umgekehrt: Steht in einer Guideline etwas, das dem Code oder einem ADR
     widerspricht oder veraltet ist?
   - Je Kandidat angeben: Quelle (Datei:Zeile), vorgeschlagene Ziel-Guideline und
     Abschnitt, vorgeschlagener Wortlaut (kurz, als Regel formuliert), Begründung,
     erwartete Wirkung auf die Codegenerierung, Risiko (z. B. zu streng, widerspricht
     bestehendem Code an N Stellen).
   - WICHTIG: Guidelines und copilot-instructions.md werden in diesem Lauf NICHT geändert.
     Lege mir jeden Kandidaten einzeln zur Entscheidung vor (übernehmen / anpassen /
     verwerfen) und ändere eine Guideline erst nach meiner ausdrücklichen Zustimmung zu
     genau diesem Kandidaten.

8. Struktur und Form
   - README-Inhaltsverzeichnisse vollständig; Abgrenzung evaluation / ai-usage / abgabe
     eingehalten; docs/abgabe/block-N-*.md je Block vorhanden.
   - Sprache: Deutsch, Schweizer Schreibweise, einheitliche Begriffe.

Regeln:
- Nicht als Problem melden: historische Protokolle, die klar als historisch markiert sind.
  Datierte Prüfprotokolle inhaltlich nicht umschreiben; höchstens einen Hinweis ergänzen.
- Keine Inhalte erfinden; jede Feststellung mit Datei:Zeile belegen.
- Korrekturen minimal halten: Aussage an den belegten Ist-Stand angleichen, keine neuen
  Fachregeln, keine stilistischen Umbauten ganzer Dokumente.
- Korpus-PDFs und KI-generierte Daten nicht anfassen.
- Nach den Korrekturen alle Links erneut prüfen; es dürfen keine neuen toten Links entstehen.
- Nichts committen oder pushen, solange ich es nicht verlange.

Berichtsformat:
- Zusammenfassung mit Anzahl Befunde je Kategorie und Schwere
  (Fehler / veraltet / Hinweis) und wie viele davon korrigiert wurden.
- Je Befund: Datei:Zeile, Befund, Beleg, Status (korrigiert / offen, mit Grund).
- Abschnitt "Gravierende Abweichungen – Entscheidung nötig" mit Optionen und Empfehlung.
- Abschnitt "Guideline-Kandidaten" als nummerierte Liste zur Einzelentscheidung.

Ablauf am Schluss:
1. Kurz berichten, was korrigiert wurde.
2. Die gravierenden Abweichungen zur Entscheidung vorlegen.
3. Die Guideline-Kandidaten einzeln mit mir durchgehen und nur freigegebene übernehmen.
