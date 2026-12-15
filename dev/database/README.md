# Datenbank nach dem Hard Reset

Am 16.11.2026 wurde der Neuaufbau ohne Sicherung ausdrücklich freigegeben.
Die Legacy-Migrationen und das vorher vorbereitete Werkzeug zur verlustfreien
Historienumstellung werden nicht mehr benötigt und sind entfernt.

| Umgebung | PostgreSQL | Datenbank |
|---|---|---|
| [Entwicklung und manuelle Demo](../README.md#starten-und-stoppen) | `127.0.0.1:5433` | `propertyflow` |
| [Java-Integrationstests](../README.md#ide-und-getrennte-testumgebung) | `127.0.0.1:5434` | `propertyflow_test` |
| [Isolierte Browserprüfung](../../src/test/README.md#isolierte-integrierte-browserprüfung-für-ci) | `127.0.0.1:5440` | `propertyflow_e2e` |

Die manuelle Demo läuft im integrierten Backend. Tests, die Tabellen bereinigen,
dürfen niemals auf die Entwicklungsdatenbank zeigen. Die Java-Workflowtests
nutzen Camunda auf Port 8085. Die isolierte Browserprüfung startet eine eigene
Instanz auf Port 8086.

Alle drei Datenbanken benötigen PostgreSQL mit pgvector. Flyway führt zuerst die
fünf [Initialdateien](../../src/main/resources/db/backend-migration/README.md)
und danach die [Updates](../../src/main/resources/db/backend-migration/updates/README.md) aus.
Die [nächste freie Version](../../docs/architecture/datenbankmigrationen.md#weitere-schemaänderungen)
gilt für alle Module. Flyway wechselt nicht auf die frühere Migrationskette
und schreibt die bestehende Historie nicht automatisch um.

Die Verbindung zur Entwicklungsdatenbank und der Link-Schlüssel stehen in
`.propertyflow-local/backend.properties` und werden nicht in Git aufgenommen.
Der vorher nicht zuordenbare PostgreSQL-Dienst auf Port 5432 wurde nicht verändert.

Siehe [Datenbankmigrationen nach Modulen](../../docs/architecture/datenbankmigrationen.md).
