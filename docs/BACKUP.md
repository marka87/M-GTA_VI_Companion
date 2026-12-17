# JSON-Sicherung

Ab 0.5 unter **Mein Spiel → Sicherung**. Export und Wiederherstellung laufen über die Android-Dateiauswahl (Storage Access Framework). Die App braucht dafür keine Speicherrechte und keinen Internetzugang.

## Inhalt

Eine Datei `m-gta-vi-sicherung-JJJJ-MM-TT.json` mit:

- `format` = `m-gta-vi-companion-backup`, `formatVersion` = 1, `appVersion`, `created` (ISO-8601), `gameData` (Datenversion der installierten Spieldaten), `selectedProfile`.
- `profiles[]`: `id`, `name`, Spielerposition `x`/`y` (Grid 0–1024, optional), `spoilers`, `progress[]` (`mission`, `status`), `marks[]` (`content`, favorite, found, owned, completed, auch bestätigte 100-%-Kriterien), `pins[]` (eigene Marker mit Kategorie, Farbe, Koordinaten, Datum, erledigt), `history[]` (`content`, `time`).
- `mapPackages`: nur ein Hinweis. PMTiles-Kartenpakete sind nicht enthalten.

Alle Verweise nutzen die stabilen IDs der Datenpakete (`shipmind:…`, `open-map:…`, `atlas:…`, `databank:…`). Keine Zugangsdaten, Schlüssel oder Kartendateien.

## Wiederherstellen

1. Datei wählen. Die App liest höchstens 20 MB und prüft Format, Version und jeden Eintrag (Status, Kategorien, Farben, Koordinaten, doppelte IDs), bevor etwas geändert wird. Neuere Formatversionen werden abgelehnt.
2. Eine Vorschau zeigt Profile, Missionsstände, Markierungen, Marker, Verlauf und die Zahl der IDs, die in den installierten Spieldaten fehlen. Solche Einträge bleiben erhalten und werden nicht gelöscht.
3. Erst nach **Wiederherstellen** sichert die App den aktuellen Stand in `files/backups/` (die letzten 5) und ersetzt dann alle persönlichen Daten in einer einzigen Datenbanktransaktion. Bei einem Fehler bleibt der alte Stand vollständig erhalten.
4. **Stand vor der letzten Wiederherstellung zurückholen** stellt die automatische Sicherung wieder her.

Spieldaten (`game.db`) und Kartenpakete bleiben unberührt.

## Nach einer Neuinstallation

1. APK installieren und einmal starten.
2. **Mein Spiel → Sicherung → Wiederherstellen** und die exportierte Datei wählen.
3. Kartenpakete unter **Mein Spiel → Kartenverwaltung** erneut importieren. Bis dahin zeigt die Karte das Koordinatengrid.
