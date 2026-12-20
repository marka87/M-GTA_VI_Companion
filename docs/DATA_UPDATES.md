# Datenupdates (ab 0.6)

Spieldaten lassen sich unabhängig von der APK aktualisieren. Die einzige Online-Quelle ist dieses Repository. Die App fragt keine Community-APIs ab.

```
Externe Quellen → tools/import_*.py, match_missions.py → Prüfung → data/ (normalisiert, stabile IDs)
  → tools/translations.py → tools/build_pack.py → updates/ (Paket + Manifest) → git push
  → raw.githubusercontent.com → App (nur auf Knopfdruck)
```

## Veröffentlichung

| Datei | Adresse |
|---|---|
| Update-Manifest | `https://raw.githubusercontent.com/marka87/M-GTA_VI_Companion/main/updates/latest.json` |
| Datenpaket | `updates/packs/gamedata-<packVersion>.zip`, relativ zum Manifest |

Statische HTTPS-Dateien aus dem öffentlichen Repository: kein eigener Server, keine Kosten, keine Zugangsdaten in der App. Die App kontaktiert nur `raw.githubusercontent.com` (Liste `UPDATE_HOSTS` in `Packs.kt`) und folgt keinen Weiterleitungen. Für GitHub-Release-Assets müssten deren Weiterleitungsziele erst freigegeben werden. Das ist derzeit nicht vorgesehen.

**Prüfsummen sind keine Herausgeber-Authentifizierung.** Die SHA-256-Prüfsumme im Manifest erkennt beschädigte oder unvollständige Downloads. Wer das Repository oder die Auslieferung kontrolliert, kann Manifest und Paket gemeinsam austauschen. Schutz bieten HTTPS, der feste Host und die vollständige Inhaltsprüfung. Eine Signatur der Pakete ist nicht umgesetzt.

## Manifest `updates/latest.json`

| Feld | Bedeutung |
|---|---|
| `format` | `mgta-gamedata-index` |
| `schemaVersion` | Manifestschema, derzeit 1 |
| `packVersion` | Datenpaketversion, ganzzahlig und steigend, unabhängig von der APK-Version |
| `released` | Veröffentlichungsdatum |
| `minAppVersion` | kleinster kompatibler versionCode der App (7 = 0.6) |
| `dataSchema` | Layout der Datendateien, muss `DATA_SCHEMA` der App entsprechen |
| `size`, `sha256` | Paketgröße in Bytes und Prüfsumme der ZIP-Datei |
| `url` | Download-Referenz, relativ zum Manifest |
| `sources` | Datenquellen mit Revision (Commit oder Prüfsumme), Abrufdatum, Lizenz und Adresse |
| `translations` | Sprache, Texte, übersetzt, veraltet |
| `changes` | kurze Änderungsübersicht |
| `counts` | Änderungen je Gruppe nach stabilen IDs (neu, geändert, entfernt) gegenüber dem Vorgängerpaket |

## Paketformat `gamedata-<v>.zip`

- `pack.json` als erste Datei. Sie enthält dieselben Felder ohne `size`, `sha256` und `url`, dazu `format: mgta-gamedata` und `files` (Pfad → SHA-256 jeder Datei).
- Danach genau die Dateien, die der Import liest: Manifeste, Kartenpunkte, Kategorien, Story, Missionszuordnung, Atlas, Databank, Missionshinweise, Übersetzungen, dazu fünf Lizenzdateien. Die Pfade entsprechen `data/`.
- Nicht enthalten: Nutzerdaten, Profile, Zugangsdaten, Schlüssel, PMTiles oder andere Kartengrafik, ausführbarer Code.
- Reproduzierbar: sortierte Einträge, feste Zeitstempel, LF-Zeilenenden. Gleiche Daten ergeben ein bytegleiches Paket.

Die APK enthält `data/pack.json` als Beschreibung der mitgelieferten Daten. `copyStarter` übernimmt genau die dort gelisteten Dateien in die Assets.

## Prüfung vor der Installation

Online-Update und lokaler Import laufen über dieselbe Funktion (`unpack` in `Packs.kt`):

1. Download: nur HTTPS und freigegebener Host. Größe bis 20 MB. Der Download geht in eine `.part`-Datei und wird erst nach passender Größe und SHA-256 umbenannt. Abbruch ist zwischen den Blöcken möglich, Timeouts 15 s für den Verbindungsaufbau und 20 s je Lesevorgang.
2. Archiv: höchstens 200 Einträge, je Datei höchstens 16 MB und entpackt zusammen höchstens 64 MB. Gezählt werden die tatsächlich gelesenen Bytes, nicht die Angaben im Archiv, so greift der Schutz auch gegen ZIP-Bomben. Erlaubt sind nur Pfade der Form `ordner/datei.json|txt`, keine `..`, keine absoluten Pfade, keine Backslashes, keine Verzeichnisse und keine doppelten Namen. Ein beschädigtes oder abgeschnittenes Archiv wird abgelehnt.
3. Manifest: Format, Schema, `dataSchema`, `minAppVersion`, Quellen mit Lizenz und Revision.
4. Vollständigkeit: Dateiliste gleich `files`, jede Prüfsumme passt, Lizenzdateien vorhanden, keine Datei, die der Import nicht liest.
5. Inhalt: vollständiger Import wie beim Start. Er prüft JSON, eindeutige stabile IDs, Beziehungen (Kapitel, Missionszuordnung, Aliase), Koordinaten im Raster 0–1024, Zählungen laut Quellmanifest sowie Übersetzungsdatei gegen ihr Manifest.

Erst danach erscheint die Vorschau. Bei jedem Fehler wird das Prüfverzeichnis gelöscht, die installierten Daten bleiben unverändert.

## Vorschau

Die Vorschau vergleicht nach stabilen IDs mit den installierten Daten. Sie zählt je Gruppe (Fundorte, Missionen, Fahrzeuge, Waffen, Cheats, Spielziele, Kapitel, Kategorien, Katalog) neue, geänderte und entfernte Einträge und zeigt die Übersetzungsabdeckung sowie die Änderungsübersicht des Pakets. Titel werden nie angezeigt, damit die Vorschau keine Story-Inhalte verrät.

## Installation, Rollback, Start

Ablage in `files/gamedata/` der App:

| Pfad | Inhalt |
|---|---|
| `packs/<name>/` | installierte Pakete (aktiv und vorherige Version) |
| `state.json` | Namen des aktiven und des vorherigen Pakets und ihre Herkunft (Download, Lokaler Import) |
| `staging/` | geprüftes, noch nicht installiertes Paket |
| `download.zip(.part)` | Download oder Kopie der importierten Datei |

Bei der Installation wird `staging/` nach `packs/` verschoben und `state.json` atomar ersetzt (temporäre Datei, dann `ATOMIC_MOVE`). Bricht der Vorgang an irgendeiner Stelle ab, gilt der alte oder der neue Stand. Reste wie `staging`, `.part`-Dateien und nicht referenzierte Paketordner entfernt der nächste Start. Danach lädt die App die Daten neu in `game.db`, wie bisher in einer Transaktion. `users.db` und die Kartenpakete werden nie berührt.

Regeln beim Start:

| Fall | Verwendet |
|---|---|
| Kein Paket installiert | mitgelieferte Daten der APK |
| Installiertes Paket (Download oder Import), kompatibel, Version ≥ mitgeliefert | installiertes Paket, auch nach Neustart und APK-Update |
| Neuere APK mit älteren mitgelieferten Daten | weiterhin das neuere installierte Paket |
| APK mit neueren mitgelieferten Daten als das installierte Paket | mitgelieferte Daten. Das Paket bleibt gespeichert und wiederherstellbar. |
| Inkompatibles Paket (`dataSchema`, `minAppVersion`) | wird nicht installiert. Ein bereits installiertes wird übergangen, dann gelten die mitgelieferten Daten. |
| Installiertes Paket lässt sich nicht laden | mitgelieferte Daten, mit Hinweis unter Datenupdates |
| **Vorherige Version wiederherstellen** | tauscht aktives und vorheriges Paket. Ist dieses älter als die mitgelieferten Daten, gelten die mitgelieferten. |
| **Mitgelieferte Daten verwenden** | mitgelieferte Daten. Das bisher aktive Paket wird zur vorherigen Version. |

Persönliche Einträge zu IDs, die eine Datenversion nicht mehr enthält, bleiben gespeichert und werden gezählt (siehe [BACKUP.md](BACKUP.md)).

## Netzwerk

Die INTERNET-Berechtigung dient nur den Schaltflächen **Nach Updates suchen** und **Update herunterladen**. Beim Start gibt es keine Verbindung, ebenso keine Hintergrundprüfung, keine Benachrichtigungen, keine Analyse und keine Konten. Übertragen wird nur die HTTP-Anfrage selbst, ohne Spielstände, Positionen oder Profile. Klartext-HTTP ist gesperrt (`usesCleartextTraffic=false`, die App prüft zusätzlich das Schema). Ohne Netz erscheint „Keine Internetverbindung oder Server nicht erreichbar“, die installierten Daten bleiben nutzbar.

## Neues Datenpaket veröffentlichen

1. `python -I tools/check_sources.py`: vergleicht die erfassten Quellrevisionen mit dem aktuellen Stand der Quellen und ändert nichts.
2. Bei neuen Quelldaten: Rohdaten laden und prüfen, dann das passende Werkzeug ausführen (`import_atlas.py`, `import_databank.py`, Open-Map- und Shipmind-Übernahme wie in [data/README.md](../data/README.md)). Danach `python -I tools/match_missions.py`. Bestehende IDs bleiben erhalten. Lizenz und Revision kommen ins Quellmanifest.
3. `python -I tools/translations.py`: zeigt neue oder geänderte Quelltexte als fehlend und Übersetzungen ohne Quelltext als veraltet. Neue Texte von Hand übersetzen. `--prune` entfernt veraltete Einträge. Vorhandene Übersetzungen bleiben unverändert.
4. `python -I tools/build_pack.py --note "Kurzbeschreibung"` prüft die Daten (JSON, eindeutige IDs, Koordinaten, Übersetzungsmanifest). Bei geänderten Dateien erhöht es `packVersion` und schreibt `data/pack.json`, `updates/packs/gamedata-<v>.zip` und `updates/latest.json` mit Prüfsumme und Änderungszahlen gegenüber dem Vorgängerpaket. Ohne Änderungen bleibt alles bytegleich. `--check` prüft nur.
5. `gradlew.bat testDebugUnitTest`: `PackTest` validiert das veröffentlichte Paket mit dem Importer der App.
6. Commit und Push nach `main`. Danach prüfen, ob `latest.json` und Paket unter den Adressen oben erreichbar sind und die Prüfsumme stimmt.
7. Ältere Pakete unter `updates/packs/` dürfen entfernt werden, sobald niemand mehr auf sie verweist. Ein Rollback in der App nutzt die lokale Kopie.

Ändert sich das Datenlayout so, dass ältere Apps es nicht lesen können, `DATA_SCHEMA` in `Packs.kt` und `build_pack.py` gemeinsam erhöhen. Braucht ein Paket eine neuere App, `MIN_APP` erhöhen.

## Kompatibilität mit 0.9.1

Paket 1 bleibt unverändert. Die App wertet vorhandene Felder lokal aus. Ohne dokumentierte Erwerbsmöglichkeit gilt UNKNOWN. Für zukünftige Pakete mit dem optionalen Feld acquisitions gilt das [Datenmodell](DATA_MODEL.md). Der Import prüft die Methoden und Missionsreferenzen. Für Pakete, die diese neue Auswertung voraussetzen, minAppVersion auf mindestens 11 setzen. Beim Rollback wird der Index aus den jeweils aktiven Daten erstellt. Filter und Fortschritt verbleiben in den Nutzerdaten.
