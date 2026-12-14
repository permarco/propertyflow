# Initialschema nach Modulen

Die Tabelle zeigt den Stand nach V1–V5. Flyway durchsucht die Modulordner
und den gemeinsamen Ordner [`updates/`](updates/README.md) rekursiv.

| Modul | Initialdatei | Inhalt im Initialschema |
|---|---|---|
| `access` | [V1](access/V1__initial_schema.sql) | Mitarbeiterkonten und Einrichtung |
| `caseprocessing` | [V2](caseprocessing/V2__initial_schema.sql) | Fälle, Analysen, Empfehlungen, Kommunikation und Prozessaufträge |
| `intake` | [V3](intake/V3__initial_schema.sql) | Keine eigenen Tabellen |
| `triage` | [V4](triage/V4__initial_schema.sql) | Keine eigenen Tabellen |
| `recommendation` | [V5](recommendation/V5__initial_schema.sql) | Keine eigenen Tabellen |

Mit [V13](updates/V13__recommendation_knowledge_index.sql) erhält `recommendation`
zwei eigene Tabellen für den Wissensindex. Fallbezogene Empfehlungen speichert
weiterhin `caseprocessing`.

Nach dem freigegebenen Hard Reset existiert nur noch dieser Migrationsweg.
Legacy-Skripte und automatische Historienumschaltung sind entfernt.

Die [Migrationsübersicht](../../../../../docs/architecture/datenbankmigrationen.md#weitere-schemaänderungen)
beschreibt die Updates ab V6 und nennt die nächste freie Version.
