"""Erzeugt das versionierte Manifest des lokalen Retrieval-Korpus.

Die PDFs selbst sind urheberrechtlich geschützt und werden nicht eingecheckt.
Das Manifest legt den Testkorpus trotzdem eindeutig fest (Dateiname, Grösse,
SHA-256), damit Evaluationsergebnisse einem exakten Dokumentstand zugeordnet
werden können. Herausgeber und Quell-URL werden von Hand gepflegt und bei
einem Neuaufbau aus dem bestehenden Manifest übernommen.

Aufruf aus dem Repository-Wurzelverzeichnis:
    python -I dev/retrieval/build-corpus-manifest.py
"""

import hashlib
import json
import sys
from pathlib import Path

CORPUS_DIRECTORY = Path("src/test/resources/retrieval/corpus")
MANIFEST_FILE = Path("src/test/resources/retrieval/corpus-manifest.json")
MANIFEST_VERSION = 1


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(65536), b""):
            digest.update(block)
    return digest.hexdigest()


def main() -> int:
    if not CORPUS_DIRECTORY.is_dir():
        print(f"Korpus-Ordner fehlt: {CORPUS_DIRECTORY}", file=sys.stderr)
        return 1

    previous = {}
    if MANIFEST_FILE.exists():
        for entry in json.loads(MANIFEST_FILE.read_text(encoding="utf-8"))["documents"]:
            previous[entry["file"]] = entry

    documents = []
    seen_hashes = {}
    for path in sorted(CORPUS_DIRECTORY.iterdir(), key=lambda item: item.name.lower()):
        if not path.is_file() or path.is_symlink() or path.suffix.lower() != ".pdf":
            continue
        checksum = sha256(path)
        known = previous.get(path.name, {})
        documents.append({
            "file": path.name,
            "sha256": checksum,
            "bytes": path.stat().st_size,
            "publisher": known.get("publisher", ""),
            "origin": known.get("origin", "Originaldokument"),
            "sourceUrl": known.get("sourceUrl", ""),
        })
        if checksum in seen_hashes:
            print(f"Warnung: {path.name} ist identisch mit {seen_hashes[checksum]}", file=sys.stderr)
        seen_hashes.setdefault(checksum, path.name)

    manifest = {
        "manifestVersion": MANIFEST_VERSION,
        "description": "Lokaler Retrieval-Testkorpus; Dateien nicht im Repository (Urheberrecht).",
        "documents": documents,
    }
    MANIFEST_FILE.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"{len(documents)} Dokumente in {MANIFEST_FILE} geschrieben.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
