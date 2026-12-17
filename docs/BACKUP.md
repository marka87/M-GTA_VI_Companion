# JSON-Sicherung

Seit 0.7 unter **Mein Spiel → Einstellungen → Sicherung**. Export und Wiederherstellung laufen über die Android-Dateiauswahl (Storage Access Framework). Die App braucht dafür keine Speicherrechte und keinen Internetzugang.

Seit 0.9.0 gilt das Limit von 20 MiB in UTF-8 schon beim Einlesen und auch beim Export. Fehlende optionale Felder bleiben für ältere Sicherungen zulässig. Beschädigte Marker- und Verlaufslisten sowie ungültige Spoilerschalter brechen die Vorschau ab.

## Inhalt

Eine Datei `m-gta-vi-sicherung-JJJJ-MM-TT.json` mit:

- `format` = `m-gta-vi-companion-backup`, `formatVersion` = 1, `appVersion`, `created` (ISO-8601), `gameData` (Datenversion der installierten Spieldaten), `selectedProfile`.
- `profiles[]`: `id`, `name`, Spielerposition `x`/`y` (Grid 0–1024, optional), `spoilers`, `progress[]` (`mission`, `status`), `marks[]` (`content`, favorite, found, owned, completed, auch bestätigte 100-%-Kriterien), `pins[]` (eigene Marker mit Kategorie, Farbe, Koordinaten, Datum, erledigt), `history[]` (`content`, `time`).
- Ab 0.7.1 optional `mapView` für die gemeinsame Kartenansicht mit Kategorien, Offen-Filter, Marker-Sichtbarkeit, Mittelpunkt, Zoom und lokaler Paket-ID. Bei älteren Sicherungen bleiben die Karteneinstellungen erhalten. Eine unbekannte Paket-ID führt zum Grid. Nach erneutem Import die Ebene auswählen.
- Die installierte Spieldatenversion ist Metadatum. Eine JSON-Wiederherstellung installiert kein Datenpaket. Suche und Detailfokus sind temporär.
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
2. **Mein Spiel → Einstellungen → Sicherung → Wiederherstellen** und die exportierte Datei wählen.
3. Kartenpakete unter **Mein Spiel → Einstellungen → Kartenverwaltung** erneut importieren. Bis dahin zeigt die Karte das Koordinatengrid.

## Nach Datenupdates (0.6)

Die Sicherung enthält nur Nutzerdaten und die Kennung des Spieldatenstands (`gameData`). Ein Datenupdate, ein Rollback oder **Mitgelieferte Daten verwenden** ändert `users.db` nicht. Eine Sicherung aus einem anderen Datenstand lässt sich wiederherstellen. IDs, die der installierte Stand nicht kennt, werden unverändert übernommen und gezählt. Wählt man beim Wiederherstellen ein ZIP-Datenpaket, lehnt die App es mit einem Hinweis ab. Umgekehrt weist der Datenpaket-Import JSON-Sicherungen zurück.
