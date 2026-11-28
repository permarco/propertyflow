# Retrieval-Spike (Block 4)

Lauffähiger Spike für semantische Suche mit pgvector über freigegebene Wissensdokumente.
Ergebnisse und Integrationsentscheid: [Retrieval-Spike](../../docs/evaluation/retrieval/retrieval-spike.md).

Der Spike liegt bewusst ausserhalb des Produktcodes und der Flyway-Migrationen. Er nutzt
eine eigene PostgreSQL-Instanz und berührt die Entwicklungsdatenbank nicht.

## Voraussetzungen

- Docker Desktop
- Python 3.12 oder neuer
- [Ollama](https://ollama.com) lokal mit dem Embedding-Modell `embeddinggemma:300m`
- Die Korpus-PDFs lokal unter `src/test/resources/retrieval/corpus/`. Sie sind
  urheberrechtlich geschützt und deshalb nicht im Repository. Welche Dateien in welcher
  Fassung gemeint sind, legt das [Manifest](../../src/test/resources/retrieval/corpus-manifest.json)
  mit SHA-256-Prüfsummen fest.

## Einrichten

Alle Befehle ab der Repository-Wurzel in PowerShell.

```powershell
ollama pull embeddinggemma:300m
```

```powershell
docker compose -f dev/compose.retrieval.yaml up -d --wait
```

```powershell
python -m venv dev/retrieval/.venv
```

```powershell
dev/retrieval/.venv/Scripts/python.exe -m pip install -r dev/retrieval/requirements.txt
```

## Ausführen

```powershell
dev/retrieval/.venv/Scripts/python.exe dev/retrieval/spike.py ingest
```

Liest nur Dateien, die im Manifest stehen und deren Prüfsumme stimmt. Unveränderte
Dokumente werden übersprungen, geänderte neu eingebettet, nicht mehr freigegebene samt
Chunks gelöscht.

```powershell
dev/retrieval/.venv/Scripts/python.exe dev/retrieval/spike.py evaluate
```

Misst alle Varianten aus [variants.json](variants.json) gegen das
[Testset](../../src/test/resources/retrieval/queries-v1.json) und schreibt
`docs/evaluation/retrieval/results-config<N>-queries<M>.json`.

```powershell
dev/retrieval/.venv/Scripts/python.exe dev/retrieval/spike.py reindex-check
```

Prüft Löschweg und Reindexierung mit einem temporär reduzierten bzw. manipulierten Manifest.

## Dateien

| Datei | Zweck |
|---|---|
| [schema.sql](schema.sql) | Tabellen, HNSW- und Volltextindex; wird beim ersten Containerstart geladen |
| [variants.json](variants.json) | Versionierte Pipeline-Parameter: Modell, Distanz, Chunking-Profile, Varianten, Top-k |
| [spike.py](spike.py) | Textextraktion, Chunking, Embeddings, Suche, Evaluation, Reindex-Prüfung |
| [build-corpus-manifest.py](build-corpus-manifest.py) | Erzeugt das Korpus-Manifest neu |

Zurücksetzen der Spike-Datenbank (löscht nur den Spike-Index):

```powershell
docker compose -f dev/compose.retrieval.yaml down -v
```
