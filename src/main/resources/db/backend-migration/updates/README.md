# Weitere Schemaänderungen

Hier liegen die Migrationen ab V6. Sie bauen auf den fünf
[Initialdateien der Module](../README.md) auf. Die Versionsnummern gelten für
das gesamte Backend.

Die [Migrationsübersicht](../../../../../../docs/architecture/datenbankmigrationen.md#weitere-schemaänderungen)
beschreibt die Änderungen je Version und nennt die nächste freie Nummer.
Prüfe vor dem Anlegen einer neuen Migration die höchste Versionsnummer der
SQL-Dateien in diesem Ordner. Verwende die nächste Nummer nach dem Muster
`V<Nummer>__<Beschreibung>.sql` und aktualisiere die Migrationsübersicht.
Ein Beispiel ist [V13 für den Wissensindex](V13__recommendation_knowledge_index.sql).

Bereits angewendete Initialdateien und Updates bleiben unverändert. Seit dem
freigegebenen Hard Reset gibt es keine Legacy-Kette und keine reservierten
historischen Versionsnummern mehr.
