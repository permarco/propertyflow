# ADR-007 - Vektorsuche mit pgvector für freigegebenes Wissen

## Status

**Entschieden am 28.11.2026. Umsetzung im Backend vorhanden; produktive Aktivierung erst nach
Bewertung der Antwortqualität.**

## Kontext

Die Zuständigkeits- und Handlungsempfehlung (`RecommendationService`) stützt sich auf freigegebene
Wissensquellen hinter der Schnittstelle `KnowledgeSearch`. Die bisherige Umsetzung
`ApprovedFileKnowledge` sucht über gemeinsame Stichwörter. Mieter beschreiben Anliegen jedoch
umgangssprachlich («Die Glühbirne in der Küche ist kaputt»), während die Quellen Fachbegriffe
verwenden («Auswechseln von Leuchtmitteln», «kleiner Unterhalt»).

Der [Retrieval-Spike](../../evaluation/retrieval/retrieval-spike.md) hat mit 29 Fachdokumenten und
37 geprüften Testfragen gemessen: Die Vektorsuche findet bei allen 32 Fragen mit Evidenz ein
relevantes Dokument unter den ersten fünf, die Volltextsuche bei 84 %, bei umgangssprachlichen
Fragen 100 % gegenüber 57 %. Eine Hybridsuche brachte keinen Vorteil.

## Entscheidung

1. **pgvector als Erweiterung der bestehenden PostgreSQL.** Das Modul `recommendation` erhält
   eigene Tabellen für Wissensdokumente und Abschnitte (Migration V13). Kein zusätzlicher
   Vektor-Datenbankdienst. Alle PostgreSQL-Instanzen von PropertyFlow verwenden das Image
   `pgvector/pgvector` derselben Hauptversion 16.
2. **Zweiter Adapter hinter `KnowledgeSearch`.** `VectorKnowledgeSearch` ersetzt die
   Stichwortsuche nur, wenn `propertyflow.recommendation.knowledge.mode=vector` gesetzt ist.
   Standard bleibt `file`. `RecommendationService` und sein Vertrag bleiben unverändert.
3. **Parameter aus dem Spike (Konfiguration V2):** Abschnitte nach Überschriften bis etwa
   250 Wörter, Gesetzestext ein Abschnitt pro Artikel; Embedding-Modell `embeddinggemma:300m`
   (768 Dimensionen) mit den Modellpräfixen; Kosinusdistanz; die fünf besten Dokumente mit ihrem
   jeweils besten Abschnitt.
4. **Lokale Embeddings.** Embeddings werden über eine lokale, OpenAI-kompatible Schnittstelle
   (Ollama) berechnet. Wissensdokumente und Fallanfragen verlassen dafür den Betrieb nicht.
5. **Freigabe über ein Manifest.** Indexiert wird nur, was im Manifest mit passender SHA-256-Prüfsumme
   steht. Entzug löscht Dokument und Abschnitte; eine geänderte Prüfsumme ersetzt alle Abschnitte.
   Der Abgleich läuft beim Start im Hintergrund und blockiert weder Start noch Fallannahme.
6. **Fallanfragen werden nicht gespeichert.** Das Embedding der Anfrage wird nur für die Suche
   berechnet, weder persistiert noch geloggt.

### Wie gelangt ein Abschnitt in die Empfehlung?

Im Modus `vector` gleicht PropertyFlow beim Start den Wissensindex im
Hintergrund ab. Eine Fallanfrage nutzt den vorhandenen Index. Ollama
berechnet die Vektoren für beide Wege lokal.

```mermaid
flowchart TB
    QUELLE["Freigegebenes Dokument<br/>mit passender Prüfsumme"]
    QUELLE --> TEIL["In Abschnitte aufteilen"]
    TEIL --> DOC["Vektor je Abschnitt<br/>berechnen"]
    DOC --> INDEX[("PostgreSQL mit pgvector<br/>Abschnitte und Vektoren")]

    TEXT["Externe Nachrichten<br/>im Fall"]
    TEXT --> FRAGE["Anfragevektor berechnen<br/>und nur für die Suche nutzen"]
    FRAGE --> SUCHE["Ähnliche Abschnitte suchen"]
    INDEX --> SUCHE
    SUCHE -->|Treffer| AUSWAHL["Bis zu fünf Dokumente<br/>mit je einem Abschnitt"]
    AUSWAHL --> EMPF["Quellen für die Empfehlung"]
    SUCHE -->|Keine Quellen verfügbar| PRUEF["Mitarbeiterprüfung<br/>über Camunda"]

    classDef primary fill:#164e73,stroke:#60a5fa,color:#ffffff
    classDef secondary fill:#334155,stroke:#94a3b8,color:#ffffff
    class INDEX,SUCHE,EMPF primary
    class QUELLE,TEIL,DOC,TEXT,FRAGE,AUSWAHL,PRUEF secondary
```

## Grenzen

- Ein Treffer der Vektorsuche ist keine Freigabe. Automatische Abschlüsse brauchen weiterhin eine
  ausdrücklich freigegebene Regel (`ApprovedClosureRules`, FALL-07).
- Fehlende Evidenz ist über die Ähnlichkeit nicht zuverlässig erkennbar. Das Empfehlungsmodell
  muss sie erkennen; vor der produktiven Aktivierung ist die Antwortqualität zu bewerten.
- Ist Index oder Embedding-Dienst nicht verfügbar, liefert die Suche keine Quellen. Die Empfehlung
  scheitert dann mit `APPROVED_KNOWLEDGE_MISSING` bzw. `RECOMMENDATION_UNAVAILABLE`, und der
  laufende Camunda-Prozess führt den Fall zur Mitarbeiterprüfung.
- `CREATE EXTENSION vector` braucht im Zielbetrieb entsprechende Datenbankrechte; das ist bei der
  Betriebsabnahme zu klären.

## Alternativen und Konsequenzen

- **Eigener Vektordienst (Qdrant, Chroma):** zusätzlicher Container, eigene Sicherung und eigener
  Konsistenzweg zwischen Wissensstand und Index. Für einige hundert Abschnitte nicht gerechtfertigt.
- **Stichwortsuche beibehalten:** keine neue Abhängigkeit, aber deutlich schlechtere Treffer genau
  bei den häufigen Alltagsanliegen.
- **Externer Embedding-Dienst:** besseres Modell möglich, aber Fallanfragen würden an Dritte gehen.

Konsequenz: Alle Compose-Dateien und die CI verwenden das Image `pgvector/pgvector:0.8.1-pg16-trixie`.
Das Datenverzeichnis bleibt kompatibel, weil PostgreSQL-Hauptversion **und glibc-Version** gleich
bleiben. Die Variante `trixie` ist Pflicht: Das ältere Image `0.8.0-pg16` basiert auf Debian bookworm
(glibc 2.36), während bestehende Datenbanken mit `postgres:16` auf trixie (glibc 2.41) angelegt wurden.
Ein Wechsel der glibc-Version ändert die Sortierung von Text und kann Indizes inkonsistent machen;
PostgreSQL meldet das als «collation version mismatch». Wer bereits mit dem bookworm-Image gestartet
hat, führt nach dem Wechsel `REINDEX DATABASE` aus.
