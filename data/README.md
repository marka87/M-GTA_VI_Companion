# Starterdaten — Importvertrag (Schema v1)

Stand: 17.12.2026. Tatsächlich aus den angegebenen Upstream-Commits abgerufen und strukturell geprüft. Community-Daten, nicht durch eigene Spieltests bestätigt.

## 1. Open GTA 6 Map — Kartenpunkte (CC BY 4.0)

- Einstieg: [open-map/manifest.json](open-map/manifest.json), 14 Punktdateien (10.324 Zeilen/Objekte insgesamt), 55 Kategorien (auch leere Kategorien).
- 9.305 Datensätze aus locations.json und 1.019 aus places.json. 849 Fahrzeugmarker, 362 Waffenmarker, 334 Safe-Marker, 31 Safehouse/Immobilienmarker (davon 21 Einträge mit Typ Garage).
- 17 Safe-Marker mit explizit gekennzeichnetem numerischem Code, 8 Immobilienmarker mit explizitem Preis und 13 mit expliziter Stellplatzanzahl.
- 4.103 Quellen als community markiert, 1 press, 6 unverified, bei 6.214 fehlt ein Confidence-Feld. Fehlend = unbekannt, keinesfalls bestätigt.
- 2 Einträge verweisen mittels sameAs auf einen anderen Datensatz. Bei Auswahl/Statistik als Alias behandeln, nicht doppelt zählen.

Punktdateien sind JSON-Arrays mit stabiler id `open-map:<Upstream-ID>`, sourceId, sourceFile, kind, name, x, y, sourceConfidence (null bei fehlendem Wert), optional nameDe, type, typeDe, area, region, edition, sourceUrls, sameAs, reportedSafeCodes, reportedPrice und reportedParkingSpots. Code bleibt String (führende Nullen!). Kategorie-ID = kind.

Koordinaten: 0 bis 1024, X nach Osten, Y nach Süden. Quelle dokumentiert gx = 32*x-16384, gy = 16384-32*y. Darstellungskoordinaten nicht mit GPS verwechseln. Nur relative Entfernungen verwenden, solange keine Spielmeter-Skalierung verifiziert ist.

Keine freierfundene Freischaltung, kein automatisches Fahrzeugmodell-Matching, keine Garantie für Spawn, kostenlos oder verfügbar. Unbekannte Preise nicht als null Euro interpretieren. Safe-Code/Preise sind Quellenangaben (nicht verifiziert). Eine einzige Datenart für Marker unterscheidet noch kein Fahrzeugmodell vom Fundort; in der App sind diese getrennte Entitäten.

Quelle im Detail anzeigen: upstreamCommit + public/data/ + sourceFile + sourceId; optional sourceUrls als zusätzliche Referenzen. Das Manifest enthält Blob-SHAs der Quelldateien. Für die spätere Originalreferenz kann der Artikel-Link `https://gta6.fbritoferreira.com/l/<sourceId>/` angeboten werden; Existenz der einzelnen Seite ist nicht geprüft.

Attribution: Map data from Open GTA 6 Map (fbritoferreira and contributors), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), [upstream](https://github.com/fbritoferreira/gta6). Änderungen: Projektion auf Faktenfelder, DE-Labels, Namensräume und Extraktion eindeutiger Zahlen. Lizenztext siehe [open-map/LICENSE.txt](open-map/LICENSE.txt). Keine Fotos, Originalgrafiken, realen Adressen, Kartenformen oder langen Beschreibungstexte übernommen.

## 2. Story — Shipmind Labs (MIT)

[story/manifest.json](story/manifest.json): 5 Kapitel, 91 Hauptmissionen + 2 optionale Einträge, 23 teilweise vollständige Completion-Ziele, 4 Cheat-Namen mit **unbestätigter Eingabesequenz**.

[chapters.json](story/chapters.json), [missions.json](story/missions.json), [completion.json](story/completion.json), [cheats.json](story/cheats.json).

Missionstitel und Reihenfolge stammen aus dem genannten Guide; keine bestätigten Abhängigkeiten oder Komplettlösungen. Kapitel-/Missionstitel können Spoiler sein. Manuelle Auswahl/Aktiv/Erledigt ermöglichen; keine automatischen Unlocks aus der Reihenfolge ableiten; Story und Online strikt trennen. Keine Cheat-Sequenz erfinden. Quellenlinks und MIT-Lizenzhinweis ([story/LICENSE.txt](story/LICENSE.txt)) bei Weitergabe erhalten.

## 3. GTA Atlas

[Manifest](atlas/manifest.json) und [Lizenz](atlas/LICENSE.txt) zur getrennten CC-BY-SA-4.0-Projektion. 801 eindeutige IDs nach dem Muster `atlas:<Dateistamm>:<slug>` (Cheats verwenden id). 324 Fahrzeuge, 198 Waffen, 19 Immobilien, 88 Missionen, 61 Cheats (19 mit gemeldeter Sequenz), 39 Sammel-Einträge, 35 Ziele und 37 Innenräume. Seit 0.4 zusätzlich `order`, `chapterNumber` und `objectives` bei Missionen, `sequence` und `sequenceSource` bei Cheats sowie `order`, `weightPercent`, `targetCount`, `targetTotal` und `requiresAll` bei Zielen. Atlas-Missionen bleiben ein eigener Suchindex ohne Einfluss auf Shipmind. Bei Cheats entsprechen confidence und last_verified den Feldern status und last_checked, Quellenlink aus unlock_source. Originalnamen bleiben erhalten.

154 Katalogeinträge verweisen über 332 feste IDs auf mögliche Fundorte. [Zuordnungsliste](../tools/atlas-links.json) nach Abgleich identischer Originalnamen und passender Kategorie (vehicle, weapon, safehouse). Keine Aliasziele oder unscharfen Treffer, keine automatische Erweiterung bei Datenupdates. Preis und Stellplätze stimmen überein, soweit beidseitig angegeben. Keine Bestätigung von Verfügbarkeit oder Spawn.

Reproduktion vom Projektstamm mit PowerShell und Python 3.13, ausschließlich zur manuellen Datenpflege. Bei abweichendem Hash aktualisierte Datei und Rechte separat prüfen. Das Skript überschreibt die Projektion nur nach erfolgreichem Prüfsummenvergleich.

```powershell
$dir = New-Item -ItemType Directory -Path (Join-Path $env:TEMP ([guid]::NewGuid().ToString()))
$manifest = Get-Content -Raw data/atlas/manifest.json | ConvertFrom-Json
foreach ($file in $manifest.files.PSObject.Properties) {
    Invoke-WebRequest $file.Value.url -OutFile (Join-Path $dir ($file.Name + '.json'))
}
python tools/import_atlas.py $dir
```

## 4. GTA 6 Databank — Missionsfakten (CC BY-SA 4.0)

[Manifest](databank/manifest.json), [Lizenzhinweis](databank/LICENSE.txt), [missions.json](databank/missions.json): 59 Einträge `databank:missions:<slug>` mit name, aliases, confirmed, chapter, chapterNumber, giver, protagonists, location, target, reward, rewardContent, rewardAbilities, rewardAchievements, unlocks, unlockedBy, sourceUrl, sourceLicense und updated. Nur kurze Infobox-Fakten, keine Zusammenfassungen. Quellwerte bleiben englisch. Reproduktion:

```powershell
$dir = New-Item -ItemType Directory -Path (Join-Path $env:TEMP ([guid]::NewGuid().ToString()))
New-Item -ItemType Directory -Path (Join-Path $dir m) | Out-Null
Invoke-WebRequest https://gta6databank.com/api/v1/groups/missions -OutFile (Join-Path $dir missions.json)
foreach ($e in (Get-Content -Raw (Join-Path $dir missions.json) | ConvertFrom-Json).entities) {
    Invoke-WebRequest $e.api -OutFile (Join-Path $dir "m/$($e.id.Split('/')[1]).json")
}
python tools/import_databank.py $dir
```

Bei geänderter Prüfsumme bricht das Skript ab. Änderungen dann prüfen, Manifest bewusst aktualisieren und die Zuordnung neu erzeugen.

## 5. Missionszuordnung und Kurzfassungen

`python tools/match_missions.py` erzeugt [story/mission-map.json](story/mission-map.json) aus Shipmind, Atlas und Databank: Zuordnungen mit Status und Belegen, nicht zuordenbare Einträge, Beziehungen `unlocks` mit Quellen, Missionsorte und Konflikte. Kriterien: normalisierter Name und gleiches Kapitel (eindeutig), eindeutiger Titel ohne Kapitelangabe (eindeutig), ähnlicher Name im gleichen Kapitel (unsicher, ohne Anreicherung). Listenpositionen nur als Bestätigung. Beziehungen nur zwischen eindeutig zugeordneten Databank-Missionen, Orte nur bei genau einem kanonischen Kartenpunkt gleichen Namens im genannten Gebiet. Die App validiert die Datei beim Import.

[guide/notes.json](guide/notes.json) enthält eigene deutsche Kurzfassungen zu Cheats und 100 % mit Quellen sowie die Verknüpfung von 7 Kriterien mit Fundortkategorien gleicher Gesamtzahl.

## 6. Deutsche Übersetzungen

[translations/de.json](translations/de.json) enthält Regeln (Quelle, Feld, Modus), exakte Übersetzungen und wenige Muster mit Platzhaltern (`{1}`) für gleich aufgebaute Sätze. `python -I tools/translations.py` liest alle Quelltexte, meldet fehlende Übersetzungen (neue oder geänderte Quelltexte) und veraltete (Quelltext entfallen, `--prune` entfernt sie) und schreibt [translations/manifest.json](translations/manifest.json) mit Prüfsumme und Abdeckung. Die App lehnt eine Übersetzungsdatei mit abweichender Prüfsumme ab. Fehlende Texte listet `python -I tools/translations.py --missing fehlend.json`.

## 7. Datenupdates

Jedes Quellpaket hat ein Manifest mit Schemaversion, Dateiliste und SHA-256. [pack.json](pack.json) fasst alle Dateien zu einem versionierten Datenpaket zusammen (`python -I tools/build_pack.py`). Daraus entstehen `updates/packs/gamedata-<v>.zip` und `updates/latest.json` für Online-Updates und lokalen Import. Die App prüft jedes Paket vollständig in einem Prüfordner und installiert erst nach Bestätigung. Dann ersetzt sie `game.db` in einer Transaktion und behält die vorherige Version für ein Rollback. Nutzerdaten bleiben unverändert, auch Einträge zu entfallenen IDs. Ablauf und Regeln: [docs/DATA_UPDATES.md](../docs/DATA_UPDATES.md).

## 8. Importregeln / überprüfbare Tests

- Manifest schemaVersion und Dateiliste prüfen. Alle Part-Dateien vollständig lesen und Anzahl, stabile IDs, Kategoriebezug, Koordinaten und Aliasreferenzen validieren.
- Transaktionale Aktualisierung; bei Fehler alte Daten behalten. Nutzerfortschritt getrennt. IDs niemals aus Name/Index ableiten.
- 10.324 Datensätze mit 10.324 eindeutigen IDs erwartet; null/fehlende Werte nicht erfinden.
- Marker zählen, nicht unterschiedliche Modelle; gleiche Koordinaten können verschiedene Inhalte sein.
- Kennzeichne Berichte als Community/Unbestätigt; Code und Handlungsdetails erst bewusst aufklappen. Strenger Spoilermodus zeigt Daten mit unbekannten Story-Voraussetzungen nicht in automatischen Empfehlungen; freie Erkundung nach bewusstem Moduswechsel möglich.
- Versions-/Lizenzhinweise in Einstellungen und Detailseite sichtbar. Lizenz-/Quellpakete separat halten.
- Für den ersten UI-Test genügt ein neutraler Koordinatengrid mit echten Fundortpunkten. Noch keine finale Kartenhintergrundgrafik oder PMTiles-Datei im Repo.
