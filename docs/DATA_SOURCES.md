# GTA VI — Quellenentscheidung und Datenpakete

Stand: 17.12.2026.

Rockstar meldet Veröffentlichung für PS5 und Xbox Series X|S am 19.11.2026: https://www.rockstargames.com/VI/out-now.

## Ausgewählt / tatsächlich importiert

| Quelle | Rolle | Lizenz / Status |
| --- | --- | --- |
| [Open GTA 6 Map](https://github.com/fbritoferreira/gta6) | Karte, Fundorte, POIs, DE-Labels | Originaldaten CC BY 4.0; Faktenprojektion aus 4 Dateien, 10.324 Punkte, 55 Kategorien. |
| [Shipmind Labs](https://github.com/shipmindlabs/gta6-companion) | Story-/Completion-Index | MIT; 5 Kapitel, 93 Missionsdatensätze, 23 Completion-Kriterien, 4 Cheat-Namen ohne verifizierte Eingaben. |
| [GTA 6 Databank](https://gta6databank.com/developers) | Missionsfakten | CC BY-SA 4.0, Fakten aus dem GTA Wiki (CC BY-SA 3.0); 59 Missionen, Abruf 17.12.2026, Datenstand 29.11.2026. |

Die Upstream-Repositories, festen Commit- und Blob-IDs sowie Lizenzen liegen in den Manifesten unter [data/](../data/README.md). Eingabe-JSON tatsächlich geparst, IDs/Kategorien/Koordinaten/Aliase geprüft. Kein unabhängiger Spieltest. Die Open-Map-Lizenz schließt fremde Rockstar-Spielgrafik, Screenshots und Marken aus; nur Faktenfelder übernommen, keine Map-Geometrie und keine Bilder. Ausführliche Bedienungs-/Story-Texte und automatisch behauptete Verfügbarkeit bleiben offen.

## GTA Atlas · Phase 3

[Downloadbedingungen](https://atlasgta.com/data/), [Index](https://atlasgta.com/data/index.json) und Lizenzblöcke am 17.12.2026 geprüft. Die acht in providers.json vorgesehenen Dateien vollständig als JSON gelesen und gegen die deklarierten Anzahlen geprüft. Ergebnis und Reproduktion siehe [Importvertrag](../data/README.md#3-gta-atlas). Andere Indexdateien bleiben außerhalb des Pakets.

Der Anbieter erlaubt Bearbeitung und Weitergabe unter [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Die separate Faktenprojektion einschließlich Typübersetzungen und Verweisen steht unter derselben Lizenz. [Lizenztext und Credits](../data/atlas/LICENSE.txt) sowie [Manifest](../data/atlas/manifest.json) mit Änderungsnachweis in der Lizenzdatei mitliefern. Drittquellen pro Zeile erhalten. Keine Übernahme von Bildern, Prosa-Feldern, Kartengeometrie oder Atlas-Koordinaten. Tastensequenzen seit 0.4 nur als gemeldete, aufdeckbare Quellangabe (siehe Phase 4). Kartenpunkte bleiben bei Open GTA 6 Map. Die Lizenzangabe des Anbieters garantiert weder Rechte Dritter noch Richtigkeit der Angaben.

## Phase 4 · Missionsdaten und Spielinformationen

**GTA Atlas, erweitert.** Die acht Quelldateien erneut geladen, Prüfsummen unverändert. Neu projiziert: Kapitelnummer und Reihenfolge der Missionen, Missionsziele für 6 Missionen (englisch, mit Videoquellen), 19 Steuerkreuzfolgen mit Quellenangabe sowie Gewichtung und Zielwerte der 35 Kriterien. Laut Atlas stammen alle Folgen aus einem GamesRadar-Guide und wurden nicht getestet. Weiterhin keine Prosa, Bilder oder Koordinaten. Atlas-Startkoordinaten und Voraussetzungen sind bei allen Missionen leer.

**GTA 6 Databank.** [API-Bedingungen](https://gta6databank.com/api/v1) am 17.12.2026 gelesen: CC BY-SA 4.0, Nennung „GTA 6 Databank, with data from the GTA Wiki (gta.fandom.com) and Wikipedia contributors, and gtadb.org and all contributors", Lizenzlink, `sourceUrl` je Datensatz, Weitergabe unter gleicher Lizenz. Die Missionsfakten stammen aus dem GTA Wiki (CC BY-SA 3.0, nach 4.0 bearbeitbar). Übernommen: Kapitel, Auftraggeber, spielbare Charaktere, Ort, Ziel, Belohnungen, Freischaltungen. Nicht übernommen: Zusammenfassungen, verwandte Links, reale Adressen, Cheats und Listen aus gta6wiki.eu (vom Anbieter selbst ausgeschlossen). Verlässlichkeit: Wiki-Angaben, für Kapitel 1 detailliert, ab Kapitel 4 kaum vorhanden. Die eigene Completion-Liste der Databank ist Shipmind und wird nicht doppelt importiert.

**Zuordnung.** Ergebnis und Konflikte in [mission-map.json](../data/story/mission-map.json), Zahlen in [STATUS.md](../STATUS.md). Widersprüche bleiben sichtbar: abweichende Schreibweisen, fehlende Missionen je Quelle, nicht auflösbare Orte. Shipmind und Atlas widersprechen sich bei der Freischaltung von Cycle Weather (Story-Abschluss bzw. gesamte Karte aufdecken).

**Eigene Kurzfassungen.** [data/guide/notes.json](../data/guide/notes.json) fasst Hinweise zu Cheats und 100 % auf Deutsch zusammen, jeweils mit Quellen. Keine KI-generierten Spielinformationen.

## Phase 5 · Deutsche Übersetzungen

[data/translations/de.json](../data/translations/de.json) übersetzt 441 englische Quelltexte aus GTA Atlas, GTA 6 Databank und Shipmind. Die Übersetzungen wurden während der Entwicklung KI-gestützt erstellt und gegen die Originale gelesen, aber nicht im Spiel geprüft. Sie fügen keine Information hinzu. Eigennamen und Missionsnamen bleiben im Original. Die Originale bleiben im Datenpaket und sind in der App einsehbar. Lizenz: Bearbeitungen der Atlas- und Databank-Texte stehen unter CC BY-SA 4.0 mit Nennung der Quellen und Kennzeichnung der Änderung ([LICENSE.txt](../data/translations/LICENSE.txt)). Keine Übersetzung zur Laufzeit, kein Übersetzungsdienst in der App.

**Geprüft, nicht übernommen.** Vice City API und GTA Town wegen der Weitergabebedingungen (siehe unten). Weitere Komplettlösungen ohne freie Lizenz nicht verwendet. Datenlücken: Missionsbeschreibungen, Lösungswege, Abhängigkeiten ab Kapitel 2, Missionsorte, Freischaltungen von Fahrzeugen, Waffen und Immobilien, Safe-Voraussetzungen.

## Kartenhintergrund · 17.12.2026

**Keine Freigabe zur Bündelung.** Die [Lizenz](https://github.com/fbritoferreira/gta6/blob/0f16daf685b1d44721646d3d6f722050aad71c61/LICENSE) nennt eigene Kacheln unter CC BY 4.0 und schließt Rockstar-Kartenkunst aus. Laut [Upstream-README](https://github.com/fbritoferreira/gta6/blob/0f16daf685b1d44721646d3d6f722050aad71c61/README.md#use-the-data) stammen Landflächen und Schienen aus Nachzeichnungen der Rockstar-Druckkarte, Straßen aus In-Game-Kacheln. Eine Erlaubnis für diese Vorlagen ist aus den Quellen nicht ersichtlich. Vor Integration Rechte klären oder eine unabhängig erstellte Alternative prüfen. Keine PMTiles, Sprites oder Zusatzgeometrien übernommen.

- [Versionsmanifest](https://gta6.fbritoferreira.com/mobile/version.json) vom 16.12.2026, beide Styles und [Release-Metadaten](https://github.com/fbritoferreira/gta6/releases/tag/tiles) geprüft. Day 73.406.858 Byte, Night 57.120.645 Byte. Veränderliche Releases. Archive wegen fehlender Rechtefreigabe weder heruntergeladen noch auf Pixelgenauigkeit geprüft.
- [Mobile-Dokumentation](https://github.com/fbritoferreira/gta6/blob/main/docs/mobile.md) nennt WebP, Zoom 3–10 und Android ab MapLibre Native 11.8.0. [MapLibre](https://maplibre.org/maplibre-native/android/examples/data/PMTiles/) dokumentiert PMTiles ab 11.7.0 und lokale Datei-URLs. Version 0.3 nutzt [MapLibre Native Android 13.8.0](https://github.com/maplibre/maplibre-native/releases/tag/android-v13.8.0) und einen lokalen Rasterstil mit tileSize 512. Die verlinkten Styles laden externe Sprites und GeoJSON. Offline-Packs für PMTiles werden nicht unterstützt.
- [Koordinaten](https://github.com/fbritoferreira/gta6/blob/main/src/coords.ts) nutzen für Web Mercator (x+3072)/8192 und (y+3072)/8192. Das Offline-Grid bleibt direkt im System open-map-1024 mit X nach rechts und Y nach unten. Abstände sind euklidische Grid-Einheiten.

### Benutzerimport in Phase 3

Die App übernimmt ausschließlich manuell gewählte Dateien. Der [Upstream-Generator](https://github.com/fbritoferreira/gta6/blob/main/scripts/build-pmtiles.ts) liefert das unterstützte Format mit PMTiles v3, geordneten WebP-Daten, gzip-komprimierten Verzeichnissen und Metadaten vom Typ baselayer. Vor Freigabe der Kopie werden Speicherplatz, Header, Abschnitte, Verzeichnisse und WebP-Container geprüft. Die Prüfung umfasst keine vollständige Bilddekodierung und keinen Nachweis von Herkunft oder Rechten. Andere Formate und künftige Änderungen können abgelehnt werden.

Der Rasterstil referenziert nur die interne Datei über `pmtiles://file://`. Die Kamera verwendet die inverse Web-Mercator-Projektion und Zoom `log2(Grid-Pixelskala × 8192 / (512 × pixelRatio))`. Das SDK liest den Netzwerkstatus. Ab 0.6 hat die APK die Internetberechtigung nur für manuell ausgelöste Datenupdates (HTTPS, nur raw.githubusercontent.com), aber keine Standort- oder allgemeine Speicherberechtigung. Der BSD-Lizenztext liegt in den App-Assets.

## Alternativen / nicht für v1 ausgewählt

- [Vice City API](https://vice-city.app/developers): Free Key nichtkommerziell mit Attribution; vollständige Exporte mit Developer-Tarif (€39/Jahr oder €4,99/Monat laut [Preisübersicht](https://vice-city.app/pricing)); Exportdateien dürfen nicht unverändert neu publiziert werden. Keine Pflicht für MVP.
- [GTA Town](https://gtatown.com/creators/data): kostenlose App-Nutzung mit Attribution, aber Dataset-Rehosting ausdrücklich ausgeschlossen. Daher kein Dump in öffentliche GitHub-Dateien.
- Andere ältere Recherchekandidaten (GTA6Help, FullSweepMap, GTADB) sind nicht als integrierte Provider freigegeben. Keine ungeklärten Drittanbieter-Pakete herunterladen.

## Qualitätsanforderungen

Quellen und Datensatz-IDs erhalten; Confidence nicht hochstufen. Datensätze aus unterschiedlichem Koordinatensystem nur nach bestätigter Transformation zusammenführen; fehlende Werte bleiben unbekannt. Keine Version, Sprache, Varianten-, Preis-, Code- oder Verfügbarkeitsangabe erfinden. Lizenz-/Attributionsregeln auch bei APK-Verteilung beachten. Source manifest prüfen; Dateiprüfsummen je Datenpaket stehen in `data/pack.json`.

## Quellenprüfung und Veröffentlichung (0.6)

`python -I tools/check_sources.py` vergleicht die erfassten Revisionen mit dem öffentlichen Stand: Git-HEAD von Open GTA 6 Map und Shipmind, SHA-256 der acht Atlas-Dateien, Missionsliste der Databank. Ergebnis am 17.12.2026: alle Quellen unverändert (Open Map `0f16daf`, Shipmind `6afa7a5`, Atlas 8/8 Dateien gleich, Databank 59 Missionen ohne neue oder entfernte). Der Datenbestand bleibt deshalb unverändert. Missionsabhängigkeiten ab Kapitel 2, Belohnungen, Freischaltungen, Missionsorte, Safe-Codes und Cheat-Eingaben sind gegenüber 0.5 nicht erweitert, weil keine neuen belegten Angaben vorliegen.

Veröffentlicht werden die Daten als Paket in diesem öffentlichen Repository (`updates/`), unter denselben Lizenzen wie in `data/`. Jedes Paket enthält die fünf Lizenzdateien, und `latest.json` nennt Quelle, Revision und Lizenz. Fremddaten ohne Weitergabeerlaubnis (Vice City API, GTA Town, Kartengrafik) bleiben ausgeschlossen.

## Datenqualität 0.9.1 · Paket 1

Auswertung mit PersonalTest.acquisitionCoverage über den importierten Index ohne Aliaszeilen. Katalog und Karte zählen unterschiedliche IDs, auch bei möglichen Treffern. Mehrfach bedeutet mindestens zwei verschiedene Arten. Die Spalten der Erwerbsarten überschneiden sich. Alle Angaben stammen aus der Community und wurden nicht unabhängig im Spiel bestätigt.

| Kategorie | Gesamt | Bekannt | Kauf | Fund ohne Kostenzusage | Sonstige | Mehrfach | Unbekannt | Preise | Bedingungen |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Immobilien und Garagen, Katalog | 19 | 8 | 8 | 0 | 0 | 0 | 11 | 8 | 0 |
| Immobilien und Garagen, Karte | 31 | 8 | 8 | 0 | 0 | 0 | 23 | 8 | 0 |
| Waffen, Katalog | 198 | 194 | 76 | 150 | 5 | 36 | 4 | 65 | 5 |
| Waffen, Karte | 362 | 247 | 0 | 247 | 0 | 0 | 115 | 0 | 0 |
| Fahrzeuge, Katalog | 324 | 322 | 0 | 251 | 73 | 2 | 2 | 0 | 12 |
| Fahrzeuge, Karte | 849 | 10 | 0 | 10 | 0 | 0 | 839 | 0 | 0 |
| Sammelobjekte, Katalog | 39 | 0 | 0 | 0 | 0 | 0 | 39 | 0 | 0 |
| Sammelobjekte, Karte | 2149 | 0 | 0 | 0 | 0 | 0 | 2149 | 0 | 0 |
| Geld, Karte | 1501 | 0 | 0 | 0 | 0 | 0 | 1501 | 0 | 0 |
| Geheimnisse, Karte | 665 | 0 | 0 | 0 | 0 | 0 | 665 | 0 | 0 |

In **jeder Zeile** sind explizit kostenlose Funde, eindeutig zugeordnete Missionsbelohnungen, Story- und Herausforderungsfreischaltungen sowie maschinell prüfbare Missionsbedingungen jeweils 0. Bedingungen zählen Editions-, Vorbesteller- und Mitgliedschaftshinweise auch für Varianten. Die Verfügbarkeit bleibt unbekannt.

- GTA Atlas und import_atlas.py liefern 401 Fund-, 76 Kauf-, 63 Diebstahl-, 24 Bonus- und 3 Missionszeilen. Letztere beschreiben Story-Ausrüstung ohne belegte Belohnung. Ammu-Nation ist in allen Kaufzeilen genannt. 11 davon ohne Preis. Bei Immobilien gilt ein positiver Objektpreis als Kaufhinweis.
- Open GTA 6 Map belegt mit Weapon pickup und Vehicle spawn konkrete Fundarten sowie mit reportedPrice acht Garagenpreise. Ein Parkhaus unter Verkehr, ein Safehouse, ein auffälliges Fahrzeug oder ein eindeutiger Waffenname allein belegen keinen Erwerb. Dauer, Wiederholung und Nutzungsrechte sind nicht zuverlässig dokumentiert.
- Shipmind liefert die Missions-IDs. GTA 6 Databank und import_databank.py liefern unter anderem vier reward-Texte und Missionsbeziehungen. Der Missionsabgleich liefert keine belastbare Zuordnung dieser Belohnungen zu Objekt-IDs. Die Texte bleiben bei den Missionen. Keine zusätzliche Quelle oder Rechtefreigabe.
