# GTA VI — Quellenentscheidung und Datenpakete

Stand: 17.12.2026.

Rockstar meldet Veröffentlichung für PS5 und Xbox Series X|S am 19.11.2026: https://www.rockstargames.com/VI/out-now.

## Ausgewählt / tatsächlich importiert

| Quelle | Rolle | Lizenz / Status |
| --- | --- | --- |
| [Open GTA 6 Map](https://github.com/fbritoferreira/gta6) | Karte, Fundorte, POIs, DE-Labels | Originaldaten CC BY 4.0; Faktenprojektion aus 4 Dateien, 10.324 Punkte, 55 Kategorien. |
| [Shipmind Labs](https://github.com/shipmindlabs/gta6-companion) | Story-/Completion-Index | MIT; 5 Kapitel, 93 Missionsdatensätze, 23 Completion-Kriterien, 4 Cheat-Namen ohne verifizierte Eingaben. |

Die Upstream-Repositories, festen Commit- und Blob-IDs sowie Lizenzen liegen in den Manifesten unter [data/](../data/README.md). Eingabe-JSON tatsächlich geparst, IDs/Kategorien/Koordinaten/Aliase geprüft. Kein unabhängiger Spieltest. Die Open-Map-Lizenz schließt fremde Rockstar-Spielgrafik, Screenshots und Marken aus; nur Faktenfelder übernommen, keine Map-Geometrie und keine Bilder. Ausführliche Bedienungs-/Story-Texte und automatisch behauptete Verfügbarkeit bleiben offen.

## GTA Atlas · Phase 3

[Downloadbedingungen](https://atlasgta.com/data/), [Index](https://atlasgta.com/data/index.json) und Lizenzblöcke am 17.12.2026 geprüft. Die acht in providers.json vorgesehenen Dateien vollständig als JSON gelesen und gegen die deklarierten Anzahlen geprüft. Ergebnis und Reproduktion siehe [Importvertrag](../data/README.md#3-gta-atlas). Andere Indexdateien bleiben außerhalb des Pakets.

Der Anbieter erlaubt Bearbeitung und Weitergabe unter [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Die separate Faktenprojektion einschließlich Typübersetzungen und Verweisen steht unter derselben Lizenz. [Lizenztext und Credits](../data/atlas/LICENSE.txt) sowie [Manifest](../data/atlas/manifest.json) mit Änderungsnachweis in der Lizenzdatei mitliefern. Drittquellen pro Zeile erhalten. Keine Übernahme von Bildern, Prosa-Feldern, Tastensequenzen, Kartengeometrie oder Atlas-Koordinaten. Kartenpunkte bleiben bei Open GTA 6 Map. Die Lizenzangabe des Anbieters garantiert weder Rechte Dritter noch Richtigkeit der Angaben.

## Kartenhintergrund · 17.12.2026

**Keine Freigabe zur Bündelung.** Die [Lizenz](https://github.com/fbritoferreira/gta6/blob/0f16daf685b1d44721646d3d6f722050aad71c61/LICENSE) nennt eigene Kacheln unter CC BY 4.0 und schließt Rockstar-Kartenkunst aus. Laut [Upstream-README](https://github.com/fbritoferreira/gta6/blob/0f16daf685b1d44721646d3d6f722050aad71c61/README.md#use-the-data) stammen Landflächen und Schienen aus Nachzeichnungen der Rockstar-Druckkarte, Straßen aus In-Game-Kacheln. Eine Erlaubnis für diese Vorlagen ist aus den Quellen nicht ersichtlich. Vor Integration Rechte klären oder eine unabhängig erstellte Alternative prüfen. Keine PMTiles, Sprites oder Zusatzgeometrien übernommen.

- [Versionsmanifest](https://gta6.fbritoferreira.com/mobile/version.json) vom 16.12.2026, beide Styles und [Release-Metadaten](https://github.com/fbritoferreira/gta6/releases/tag/tiles) geprüft. Day 73.406.858 Byte, Night 57.120.645 Byte. Veränderliche Releases. Archive wegen fehlender Rechtefreigabe weder heruntergeladen noch auf Pixelgenauigkeit geprüft.
- [Mobile-Dokumentation](https://github.com/fbritoferreira/gta6/blob/main/docs/mobile.md) nennt WebP, Zoom 3–10 und Android ab MapLibre Native 11.8.0. [MapLibre](https://maplibre.org/maplibre-native/android/examples/data/PMTiles/) dokumentiert PMTiles ab 11.7.0 und lokale Datei-URLs. Version 0.3 nutzt [MapLibre Native Android 13.8.0](https://github.com/maplibre/maplibre-native/releases/tag/android-v13.8.0) und einen lokalen Rasterstil mit tileSize 512. Die verlinkten Styles laden externe Sprites und GeoJSON. Offline-Packs für PMTiles werden nicht unterstützt.
- [Koordinaten](https://github.com/fbritoferreira/gta6/blob/main/src/coords.ts) nutzen für Web Mercator (x+3072)/8192 und (y+3072)/8192. Das Offline-Grid bleibt direkt im System open-map-1024 mit X nach rechts und Y nach unten. Abstände sind euklidische Grid-Einheiten.

### Benutzerimport in Phase 3

Die App übernimmt ausschließlich manuell gewählte Dateien. Der [Upstream-Generator](https://github.com/fbritoferreira/gta6/blob/main/scripts/build-pmtiles.ts) liefert das unterstützte Format mit PMTiles v3, geordneten WebP-Daten, gzip-komprimierten Verzeichnissen und Metadaten vom Typ baselayer. Vor Freigabe der Kopie werden Speicherplatz, Header, Abschnitte, Verzeichnisse und WebP-Container geprüft. Die Prüfung umfasst keine vollständige Bilddekodierung und keinen Nachweis von Herkunft oder Rechten. Andere Formate und künftige Änderungen können abgelehnt werden.

Der Rasterstil referenziert nur die interne Datei über `pmtiles://file://`. Die Kamera verwendet die inverse Web-Mercator-Projektion und Zoom `log2(Grid-Pixelskala × 8192 / (512 × pixelRatio))`. Das SDK liest den Netzwerkstatus. Die APK enthält keine Internet-, Standort- oder allgemeine Speicherberechtigung. Der BSD-Lizenztext liegt in den App-Assets.

## Alternativen / nicht für v1 ausgewählt

- [GTA 6 Databank](https://gta6databank.com/developers): freie JSON-API CC BY-SA 4.0, keine Authentifizierung; Quellen-/Lizenzhinweise und Links erhalten. Completion basiert auf Shipmind (MIT). Reserve für zusätzliche Abdeckung, nicht doppelt importieren.
- [Vice City API](https://vice-city.app/developers): Free Key nichtkommerziell mit Attribution; vollständige Exporte mit Developer-Tarif (€39/Jahr oder €4,99/Monat laut [Preisübersicht](https://vice-city.app/pricing)); Exportdateien dürfen nicht unverändert neu publiziert werden. Keine Pflicht für MVP.
- [GTA Town](https://gtatown.com/creators/data): kostenlose App-Nutzung mit Attribution, aber Dataset-Rehosting ausdrücklich ausgeschlossen. Daher kein Dump in öffentliche GitHub-Dateien.
- Andere ältere Recherchekandidaten (GTA6Help, FullSweepMap, GTADB) sind nicht als integrierte Provider freigegeben. Keine ungeklärten Drittanbieter-Pakete herunterladen.

## Qualitätsanforderungen

Quellen und Datensatz-IDs erhalten; Confidence nicht hochstufen. Datensätze aus unterschiedlichem Koordinatensystem nur nach bestätigter Transformation zusammenführen; fehlende Werte bleiben unbekannt. Keine Version, Sprache, Varianten-, Preis-, Code- oder Verfügbarkeitsangabe erfinden. Lizenz-/Attributionsregeln auch bei APK-Verteilung beachten. Source manifest prüfen, optional Dateiprüfsummen für Updates ergänzen.
