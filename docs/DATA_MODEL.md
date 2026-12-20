# Datenmodell

## Implementiert in Version 0.5

- `users.db` Version 3. Migration 2 → 3: `Profile.spoilers` (INTEGER, Standard 0), Tabelle `Pin` (id autoincrement, profile, name, note, kind, color, x, y, created, updated, done; Index auf profile) und `Visit` (profile, content, time; Primärschlüssel profile + content, höchstens 30 je Profil). Alle Daten pro Profil, keine Änderung an Spieldaten.
- `Pin.kind` ist der Name einer festen Kategorie (Ort, Fahrzeug, Waffe, Sammelobjekt, Geheimnis, Erinnerung, Sonstiges), `color` ein Index in eine feste Palette. Koordinaten im Grid `open-map-1024`.
- Übersetzungen: beim Import ergänzt die App die Payloads um `<feld>De` neben dem unveränderten Original (wie `nameDe` der Open GTA 6 Map), bei Missionszielen `textDe` je Ziel. Einige Regeln setzen auch den Anzeigetitel (100-%-Kriterien) und ergänzen den Suchtext. Regeln, Texte und Muster in `data/translations/de.json`, Prüfsumme in `manifest.json`. Die Datenversion enthält diese Prüfsumme.
- Sicherung: JSON-Format Version 1 ([BACKUP.md](BACKUP.md)). Wiederherstellung ersetzt alle fünf Nutzertabellen in einer Transaktion (`Players.replaceAll`).
- Smart Nearby rechnet im Speicher: euklidischer Abstand im Grid, Nähestufen unter 12, 40 und 120 Einheiten. Verfügbarkeit für Fundorte ist mangels Belegen immer „unbekannt“.

## Implementiert in Version 0.4

- Kein neues Room-Schema. `game.db` v1 speichert zusätzlich 59 Databank-Einträge (`databank:missions:<slug>`). Die Datenversion enthält die SHA-256 des Databank-Pakets und von `story/mission-map.json`. Eine Änderung ersetzt nur die Spieldaten in einer Transaktion. `users.db` bleibt Version 2.
- Beim Import validiert `linkMissions` die Zuordnungsdatei und ergänzt die Shipmind-Payloads um `matches` (id, status exact/uncertain), `requires`, `unlocks`, `disputed`, `locations` und `conflicts`. Die Shipmind-ID bleibt der Schlüssel des Fortschritts.
- `DiscoverIndex.counterparts` bildet Atlas- oder Databank-IDs auf die Shipmind-Mission ab. Eindeutige Duplikate sind aus der Suche ausgeblendet, aber per ID erreichbar.
- `StoryGraph` berechnet im Speicher Verfügbarkeit aus `requires` und dem Profilfortschritt: alle erledigt = erfüllt, einige = teilweise, keine = gesperrt. Ohne belegte Voraussetzung, bei Zyklen oder umstrittenen Beziehungen: unbekannt. Der manuelle Status bleibt davon getrennt.
- Bestätigte 100-%-Kriterien nutzen das vorhandene Flag `Mark.completed` der Atlas-ID. App-Zählungen für Kriterien stammen aus `Mark.found` der verknüpften Fundortkategorie (`data/guide/notes.json`), nur bei identischer Gesamtzahl.

## Implementiert in Version 0.3

- `game.db` v1 enthält Entry und Snapshot. Zur Versionskennung beider Starter-Commits kommt der SHA-256 des Atlas-Katalogs. Ein geänderter Stand ersetzt nur den validierten Spieldatenbestand in einer Transaktion.
- Atlas-Einträge haben eine eigene ID und keine eigenen Grid-Koordinaten. Das optionale Feld `locationIds` verweist auf kanonische Punkte. Der Suchindex erstellt die Gegenrichtung im Speicher. Die Verweise bezeichnen mögliche Treffer. Die 88 Atlas-Missionen haben keine Kapitelreferenz und ändern die 93 Shipmind-Missionen nicht.
- `users.db` v2 behält Profile mit X/Y und Progress. Migration 1 → 2 ergänzt ausschließlich Mark mit zusammengesetztem Primärschlüssel (profile, content) und unabhängigen Flags favorite, found, owned und completed. Die IDs stammen aus den jeweiligen Datenpaketen. Kein Besitz wird aus einem Fund abgeleitet.
- Geräteweite Kopien in `files/maps/<UUID>.pmtiles`, Namen und aktive Datei in SharedPreferences „maps“. Eine fehlende oder ungültige Auswahl ergibt das Grid. Die Kamera arbeitet stets in Grid-Einheiten.

## Zielmodell für weitere Phasen

## GameData (aktualisierbar)
- Source: id, url, licenseId, attribution, retrievedAt.
- Category: id, parentId?, name, iconKey.
- Location: id, name, categoryId, mapX?, mapY?, coordinateSystemId, region?, description?, provenanceId, verificationStatus.
- Item: id, type (vehicle/weapon/property/safe/collectible/activity/...), name, description?, attributes (typisiert/erweiterbar), sourceId.
- Availability: itemId, requirementType, referencedMissionId?, details?, status (verified/unknown).
- ItemLocation: itemId, locationId, acquisitionType (find/buy/reward/unknown), price?, conditions?, confidence.
- Mission: id, title, chapterId?, previousIds, prerequisites, startLocationId?, description?, verified.
- Hint: missionId, stepLevel (1/2/3), order, text, spoilerLevel, sourceId.
- ContentRelation: fromId, toId, type (in_location/requires/unlocks/related). In 0.4 als Missionsbeziehungen `unlocks` und Missionsorte in `story/mission-map.json` mit Quellen und Status umgesetzt.
- MapSource: id, coordinateSystemId, tilesInfo, attribution, licenseId.

## UserData (niemals durch Spieldatenupdates ersetzen)
- Profile: id, name, gameMode, createdAt.
- CurrentPosition: profileId, mapX, mapY, coordinateSystemId, updatedAt.
- MissionProgress: profileId, missionId, state (unknown/available/active/completed), updatedAt.
- ContentProgress: profileId, itemId, state (found/owned/completed), updatedAt.
- Favorite: profileId, contentId.
- CustomMarker: id, profileId, mapX, mapY, label, note?.
- Settings: profileId, spoilerMode, language, categoryFilters.

## Wichtige Regeln
- Alle IDs stabil, externe IDs mit Namensraum; übernommene Starter-IDs open-map:<sourceId> bzw. shipmind:<sourceId> unverändert halten.
- Nicht jedes Fahrzeug hat genau einen Ort: ItemLocation ist n:m.
- Unbekannt nicht mit false, kostenlos oder verfügbar gleichsetzen.
- Kein Kauf-/Besitzstatus aus Fundort allein ableiten.
- Ein Missionsnetz kann verzweigen; keine künstlich lineare Chapter-Sperre.
- Distanzberechnung nur für Koordinaten im gleichen bekannten Referenzsystem.
- Import in Staging validieren, atomar freigeben; Nutzerdaten unverändert lassen. Ab 0.6 für Datenpakete umgesetzt: `files/gamedata/staging` → `packs/<name>`, `state.json` atomar ersetzen (docs/DATA_UPDATES.md).
- Feldnennung bedeutet nicht, dass die Quelle diesen Inhalt tatsächlich liefert.

## Konkretes Importformat
Siehe [data/README.md](../data/README.md). Die Starterdaten sind ein reiner Positionskatalog plus Story-Index. `reportedSafeCodes`, `reportedPrice`, `reportedParkingSpots` und `sourceConfidence` speichern nur berichtete Quellwerte. `sameAs` stellt Aliasreferenz dar, nicht zweite Sammelaufgabe. Das Datenmodell sollte getrennte Items/Fundorte vorsehen, jedoch keine Modell-Zuordnung oder Missionsabhängigkeiten ohne Nachweis erzeugen. Unknown ist ein eigenständiger Zustand; availability und Preis bleiben nullable. Das native Kartenkoordinatensystem ist `open-map-1024`. GTA Atlas besitzt ein eigenes Manifest und eine eigene Lizenz.

## Datenpakete (0.6)

Spieldaten sind ein versioniertes Paket: `data/pack.json` (packVersion, dataSchema, minAppVersion, Quellen mit Revision und Lizenz, Übersetzungsstand, Änderungen, SHA-256 jeder Datei) und die gelisteten Dateien. Mitgeliefert in der APK, heruntergeladen und lokal importiert gilt dieselbe Struktur mit demselben Importer (`Starter`). `game.db` speichert als Datenversion die Quellrevisionen plus die Prüfsumme von `pack.json`. Jede Dateiänderung löst so genau einen Neuimport aus. `users.db` bleibt Version 3 und wird von Datenupdates nie geändert. Format, Prüfungen und Startregeln stehen in [DATA_UPDATES.md](DATA_UPDATES.md).

## Erwerb und Verfügbarkeit ab 0.9.1

Der DiscoverIndex bildet pro stabiler Eintrags-ID eine Liste von Acquisition ab. Kartenpunkte sind eigenständige ItemLocations. Mögliche Katalogtreffer übertragen weder Kaufpreis noch Erwerbsart oder Besitz. FIND bezeichnet eine Fundangabe ohne Kostenzusage. FREE_FIND erfordert einen expliziten Beleg. Für die Filter genügt eine passende Option, die sowohl die gewählte Art als auch die Verfügbarkeit erfüllt. Der persönliche Status kommt ausschließlich aus Mark.

Das optionale JSON-Feld acquisitions ist ein Array. Jede Option enthält method (PURCHASE, FIND, FREE_FIND, MISSION_REWARD, STORY_UNLOCK, CHALLENGE_REWARD, OTHER oder UNKNOWN) und source (Quellenreferenz). Optional sind quality, price (nichtnegativ, nur für Kauf), currency, place, description, condition, missions (Shipmind-IDs) und availability (Verfügbar, Teilweise, Gesperrt, Unbekannt). missions darf nur vollständige belegte Voraussetzungssätze enthalten. Alle erledigt ergibt verfügbar, einige teilweise, keine gesperrt. Ohne Missionsliste gilt der dokumentierte Status, standardmäßig unbekannt. Freitext und Kapitel lösen keine Freischaltung aus.

Die geräteweiten Filter liegen je Ansicht unter mapView.filters im bestehenden JSON-Backup. Fehlende Filter lassen alle Einträge zu. Room, Profile und Fortschritt bleiben unverändert.
