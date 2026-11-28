# Retrieval-Spike: semantische Suche mit pgvector

Stand: 28.11.2026 · Block 4, Auftrag Punkte 3 und 4 ·
Ergebnisdaten: [results-config2-queries1.json](results-config2-queries1.json) ·
Setup: [dev/retrieval/README.md](../../../dev/retrieval/README.md)

## Frage des Spikes

Heute liefert [`ApprovedFileKnowledge`](../../../src/main/java/com/pertegato/propertyflow/recommendation/knowledge/ApprovedFileKnowledge.java)
die Quellen für die Zuständigkeitsempfehlung (`RecommendationService`) über
Stichwortüberlappung. Der Spike prüft, ob eine Vektorsuche die passenden Wissensdokumente
zuverlässiger findet, besonders bei umgangssprachlichen Mieteranliegen wie «Die Glühbirne
in der Küche ist kaputt». Kategorisierung und Dringlichkeitsbewertung nutzen kein Retrieval
und sind nicht betroffen.

## Pipeline und Parameter

Alle Parameter sind in [variants.json](../../../dev/retrieval/variants.json) versioniert
(Konfiguration 2); jede Ergebnisdatei nennt Konfigurations-, Testset- und Manifestversion.

| Parameter | Wert | Begründung |
|---|---|---|
| Korpus | 29 PDFs (MV, HEV Luzern, BAG, Immo Wettige AG, IEMT, Mietrecht OR Art. 253–273c, 2 eigene KI-gestützte Zusammenfassungen); Manifest mit SHA-256 | Reale Fachdokumente aus Mieter- und Vermieterperspektive; PDFs wegen Urheberrecht nur lokal |
| Textextraktion | `pypdf`, Lesereihenfolge des PDFs; Silbentrennung zusammengeführt; Seitenköpfe, Fussnoten und HEV-Kopfzeile entfernt | Zweispaltige Merkblätter bleiben lesbar; wiederkehrende Kopfzeilen würden alle Embeddings angleichen |
| Chunking A `fix200` | 200 Wörter, 40 Wörter Überlappung → 259 Chunks, Ø 192 Wörter | Einfache Referenz |
| Chunking B `struct` | Abschnitte nach erkannten Überschriften, zusammengelegt bis ~250 Wörter, an Satzgrenzen geteilt → 249 Chunks, Ø 162 Wörter; **Mietrecht: ein Chunk pro Artikel** (77) | Fachlich zusammenhängende Einheiten; Artikel sind zitierbar («Art. 259 OR») |
| Embedding-Modell | `embeddinggemma:300m`, lokal über Ollama, 768 Dimensionen | Kein Text verlässt den Rechner; mehrsprachig, klein |
| Präfixe | Frage: `task: search result \| query: `, Dokument: `title: none \| text: ` | Vom Modell vorgesehen; Titel bewusst «none», weil Dateinamen irreführen können |
| Distanzmass | Kosinusdistanz, pgvector-Operator `<=>`, HNSW-Index `vector_cosine_ops` | Üblich für normalisierte Text-Embeddings |
| Volltext | PostgreSQL `tsvector('german')`, ODER-verknüpfte Suchbegriffe, `ts_rank_cd` | Basislinie nahe an der heutigen Stichwortsuche |
| Hybrid | Reciprocal Rank Fusion (k = 60) aus Vektor- und Volltextrangliste | Verbreitetes Verfahren ohne Gewichtungsparameter |
| Top-k | 50 Kandidaten-Chunks → Dokumentrangliste (bester Chunk je Dokument); berichtet k = 1, 3, 5, 10; **primär k = 5** | Fünf Quellen passen in den Recommendation-Prompt |

## Evaluation

Testset [queries-v1.json](../../../src/test/resources/retrieval/queries-v1.json): 37 Fragen
(KI-Vorschlag, vom Projektinhaber geprüft und übernommen), davon 32 mit relevanten Dokumenten
und 5 ohne Evidenz. Relevanz auf Dokumentebene. Kennzahlen: **Hit@k** (mindestens ein
relevantes Dokument unter den ersten k) und **MRR@10**.

| Variante | Hit@1 | Hit@3 | **Hit@5** | Hit@10 | MRR |
|---|---:|---:|---:|---:|---:|
| B0 Volltext (Basislinie) | 0.531 | 0.688 | 0.844 | 0.906 | 0.643 |
| V1 Vektor fix200 | 0.844 | 0.906 | 0.969 | 1.000 | 0.896 |
| **V2 Vektor strukturiert** | 0.812 | **0.969** | **1.000** | 1.000 | 0.892 |
| V3 Vektor strukturiert ohne Präfix | 0.781 | 0.906 | 0.969 | 1.000 | 0.858 |
| V4 Hybrid strukturiert | 0.688 | 0.781 | 0.969 | 0.969 | 0.778 |
| V5 Hybrid ohne KI-Zusammenfassungen | 0.594 | 0.750 | 0.875 | 0.969 | 0.703 |
| V6 Vektor strukturiert ohne KI-Zusammenfassungen | 0.812 | 0.969 | 0.969 | 1.000 | 0.891 |

Hit@5 nach Kategorie: Die Volltextsuche erreicht bei umgangssprachlichen Fragen nur 0.571,
alle Vektorvarianten mit Präfix 1.000. Bei 32 Fragen entspricht eine Frage 3.1 Prozentpunkten;
die Unterschiede zwischen V1, V2 und V6 liegen innerhalb von ein bis zwei Fragen und sind
nicht belastbar. Belastbar ist der Abstand zwischen Volltext und Vektorsuche.

## Fehleranalyse

1. **Keine Ähnlichkeitsschwelle für «keine Evidenz».** Die beste Ähnlichkeit relevanter
   Fragen reicht bis 0.283 hinab (Q35 Waschmaschine), Fragen ohne Evidenz erreichen bis 0.478
   (Q27 Sozialamt → «Amtliche Hinterlegung des Mietzinses»). Jede Schwelle verwirft entweder
   echte Anliegen oder lässt Fehltreffer durch. Fehlende Evidenz muss deshalb das
   Empfehlungs-LLM erkennen; Retrieval allein kann das nicht absichern.
2. **Bedeutungsnähe statt Fachnähe (Q32 Badezimmerlüfter).** Alle Varianten bevorzugen das
   BAG-Kapitel zur Raumluftfeuchtigkeit (Lüften) vor dem Satz «Filter bei Badlüftung … kleine
   Ausbesserungen» im HEV-Merkblatt zur Wohnungsabnahme. Dieser Satz geht in einem Chunk über die
   ganze Abnahme unter (Verwässerung durch zu grobe Chunks).
3. **Hub-Abschnitt.** «Schönheitsfehler oder Mangel?» (MV, Einzug) steht bei Q07, Q08, Q09,
   Q18 und Q37 auf Rang 1. Er ist allgemein formuliert und passt zu vielen Schadensfragen; bei
   Q18 (Werkmängel als Bauherr) ist das fachlich falsch.
4. **Erzählende Passagen (Q35 Waschmaschine).** Rang 1 ist «Wieder einmal ein Wochenende im
   Wintermantel!» aus dem Merkblatt zur Heizung. Einleitende Fallbeispiele erzeugen Treffer
   ohne Regelinhalt. Die fachlich passende Stelle (Mangel an mitvermieteten Geräten) folgt auf Rang 3.
5. **Hybrid verschlechtert Rang 1.** Die ODER-Volltextsuche bevorzugt lange Chunks mit vielen
   gemeinsamen Wörtern, etwa den Gesetzesanhang des Nebenkosten-Merkblatts («Bewachungskosten»)
   oder den Briefkopf der Immo Wettige AG. RRF gewichtet dieses Rauschen gleich wie die Vektorsuche;
   V4 ist bei 7 Fragen schlechter als V2 (z. B. Q20, Q22).
6. **Präfixe wirken.** Ohne die Modellpräfixe (V3) sinkt MRR von 0.892 auf 0.858; Q08 fällt auf Rang 6.
7. **KI-Zusammenfassungen sind nicht tragend.** Sie stehen nur bei 2 von 37 Fragen auf Rang 1;
   ohne sie (V6) ändert sich nur Q32 (Rang 5 → 6). Der befürchtete Verdrängungseffekt ist klein.
8. **Formulare.** Das Garagenformular mit kaum Fliesstext wird von allen reinen Vektorvarianten
   auf Rang 1 gefunden (Q22), von der Volltextsuche gar nicht und von Hybrid erst auf Rang 13.

## Datenherkunft, Berechtigung, Löschen, Datenklassifikation

| Thema | Umsetzung im Spike | Nachweis |
|---|---|---|
| Datenherkunft | Manifest mit Datei, SHA-256, Herausgeber, Herkunft («Originaldokument», «Amtlicher Erlass», «Eigene KI-gestützte Zusammenfassung»), Quell-URL; jede Ergebnisdatei speichert die Manifest-Prüfsumme | `corpus-manifest.json`, Ergebnisdatei Feld `manifestSha256` |
| Dokumentberechtigung | Indexiert wird nur, was im Manifest steht und dessen Prüfsumme stimmt; andere Dateien im Ordner werden abgewiesen. Alle Dokumente sind öffentlich zugänglich und für alle Fälle gleich freigegeben; es gibt keine mandanten- oder fallbezogenen Dokumente | `approved_documents()` in `spike.py` |
| Löschen / Reindexieren | Entzug im Manifest löscht Dokument und Chunks (`ON DELETE CASCADE`); geänderte Prüfsumme ersetzt alle Chunks; unveränderte Dokumente werden nicht neu eingebettet | `reindex-check`: 13 Chunks → 0 nach Entzug → 0 bei falscher Prüfsumme → 13 nach Freigabe (bestanden) |
| Embeddings | Nur aus öffentlichen Wissensdokumenten; lokal berechnet, kein externer Anbieter | `variants.json` |
| Logs und Ergebnisse | Ergebnisdateien enthalten Fragen-IDs, Dateinamen, Abschnittstitel und Werte, keine Dokumenttexte. Fragen sind synthetisch | Ergebnisdatei |
| Produktivbetrieb (offen) | Mieteranliegen sind personenbezogene Daten. Abfrage-Embeddings dürften nur flüchtig berechnet, nicht gespeichert und nicht geloggt werden; das Modell muss lokal oder vertraglich abgesichert laufen | Vor einer Übernahme festzulegen |

Ausführungsplan der Vektorabfrage (249 Chunks im Profil): PostgreSQL wählt einen
**Seq Scan** mit Top-N-Heapsort (1.3 ms) statt des HNSW-Index, weil der Filter auf das Profil
und die geringe Tabellengrösse den Scan günstiger machen. Bei einem produktiven Korpus mit
nur einem Profil und deutlich mehr Chunks wird der HNSW-Index relevant; sein Nutzen ist hier
nicht nachgewiesen.

## Integrationsentscheid

**Entscheid: Retrieval übernehmen, Aktivierung erst nach Bewertung der Antwortqualität.**
Von der KI vorgeschlagen, vom Projektinhaber am 28.11.2026 bestätigt.

- **Dafür:** Die Vektorsuche (V2) findet in allen 32 Fällen ein relevantes Dokument unter den
  ersten fünf (Volltext: 84 %), bei Mieterformulierungen ohne Fachbegriffe 100 % statt 57 %.
  Genau dort liegen die Zuständigkeitsfragen zum kleinen Unterhalt.
- **Wie:** als zweiter Adapter hinter der bestehenden Schnittstelle `KnowledgeSearch`
  (Konfiguration V2: strukturiertes Chunking, Präfixe, Kosinusdistanz, k = 5). Keine Hybridsuche.
  pgvector als Erweiterung der bestehenden PostgreSQL statt eines zusätzlichen Vektor-Containers;
  das braucht eine ADR.
- **Noch nicht produktiv**, weil (a) fehlende Evidenz nicht über eine Schwelle erkennbar ist
  und das Empfehlungs-LLM das nachweislich leisten muss, (b) die Antwortqualität
  (Korrektheit, Gestütztheit, Vollständigkeit, Verhalten ohne Evidenz) noch nicht bewertet ist und
  (c) der Korpus allgemeine Rechtsinformation enthält, keine freigegebenen Regeln der Verwaltung.
- **Umsetzung (28.11.2026):** [ADR-007](../../architecture/adr/ADR-007-vektorsuche-fuer-freigegebenes-wissen.md),
  Migration V13, `VectorKnowledgeSearch` und `KnowledgeIndexer` im Modul `recommendation`,
  aktiviert mit `propertyflow.recommendation.knowledge.mode=vector` (lokal: `dev/start.ps1 -LocalAi`).
  Der opt-in Test `KnowledgeRetrievalLiveTest` misst das Testset gegen die Java-Umsetzung:
  **Hit@5 1.000, MRR 0.886** (Spike V2: 1.000 / 0.892). Unterschiede entstehen durch die
  Textextraktion mit PDFBox statt pypdf.
- **Unverändert gilt:** Ein Retrieval-Treffer ersetzt keine ausdrücklich freigegebene
  Abschlussregel (`ApprovedClosureRules`, FALL-07); automatische Abschlüsse bleiben davon unberührt.

## Grenzen

Ein Embedding-Modell; Testset von 37 Fragen, vom selben KI-Werkzeug vorgeschlagen, das den
Spike gebaut hat (geprüft, aber nicht unabhängig erstellt); Relevanz nur auf Dokumentebene;
Überschriftenerkennung heuristisch (beim Leitfaden keine Überschriften erkannt).
