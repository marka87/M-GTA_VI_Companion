# GTA VI — Quellenentscheidung und Datenpakete

Stand: 17.12.2026.

Rockstar meldet Veröffentlichung für PS5 und Xbox Series X|S am 19.11.2026: https://www.rockstargames.com/VI/out-now.

## Ausgewählt / tatsächlich importiert

| Quelle | Rolle | Lizenz / Status |
| --- | --- | --- |
| [Open GTA 6 Map](https://github.com/fbritoferreira/gta6) | Karte, Fundorte, POIs, DE-Labels | Originaldaten CC BY 4.0; Faktenprojektion aus 4 Dateien, 10.324 Punkte, 55 Kategorien. |
| [Shipmind Labs](https://github.com/shipmindlabs/gta6-companion) | Story-/Completion-Index | MIT; 5 Kapitel, 93 Missionsdatensätze, 23 Completion-Kriterien, 4 Cheat-Namen ohne verifizierte Eingaben. |

Die Upstream-Repositories, festen Commit- und Blob-IDs sowie Lizenzen liegen in den Manifesten unter [data/](../data/README.md). Eingabe-JSON tatsächlich geparst, IDs/Kategorien/Koordinaten/Aliase geprüft. Kein unabhängiger Spieltest. Die Open-Map-Lizenz schließt fremde Rockstar-Spielgrafik, Screenshots und Marken aus; nur Faktenfelder übernommen, keine Map-Geometrie und keine Bilder. Ausführliche Bedienungs-/Story-Texte und automatisch behauptete Verfügbarkeit bleiben offen.

## Ausgewählt für den nächsten Datenimport: GTA Atlas

- [Lizenz und Downloads](https://atlasgta.com/data/) / [JSON-Manifest](https://atlasgta.com/data/index.json).
- CC BY-SA 4.0, Daten frei zur App-Nutzung; angepasste Daten unter derselben Lizenz weitergeben, getrennt vom App-Code halten. Drittquellenattribution und die separat CC BY 4.0 lizenzierte gtadb-Koordinaten-/Tile-Quelle beachten.
- Öffentlich zugängliche JSON-Dateien nach Manifest, Feld rows. Deklarierte Abdeckung: 324 Fahrzeuge, 198 Waffen, 19 Immobilien, 88 Missionen; zusätzlich Cheats, Collectibles, Completion und Interiors.
- Erste JSON-Datensätze der vier Kernkategorien tatsächlich angesehen. Enthalten u.a. slug, name, sources, confidence, last_verified, Preise bzw. acquisition/vehicle_capacity/objectives. Häufig fehlen Koordinaten und Missionsvoraussetzungen; niemals ergänzen ohne Beleg.
- Vollständige Dateien wurden hier nicht als JSON abgerufen/gespeichert; für Codex sind die URLs in [providers.json](../data/providers.json) hinterlegt. Vor Einbindung vollständiges JSON, Lizenzblock, Quelle pro Eintrag, Schema und Vollständigkeit prüfen. GTA-Atlas-Missionszahl weicht vom Shipmind-Index ab; manuelle Zuordnung statt Überschreiben anhand der Reihenfolge.
- Keine Game-Assets aus Feed einbinden. Erstmal nur Faktenfelder und klar eigene, lizenzierte Hilfeinformationen.

## Kartenhintergrund: bevorzugter Integrationskandidat

Open GTA 6 Map stellt laut [Mobile-Dokumentation](https://github.com/fbritoferreira/gta6/blob/main/docs/mobile.md) MapLibre-Styles, GeoJSON und PMTiles bereit. Aktuelle URLs in providers.json; Basisdomain seit Dezember 2026 https://gta6.fbritoferreira.com (alte GitHub-Pages-Adresse ersetzt). Upstream beschreibt ungefähr 60/75 MB pro PMTiles-Paket und MapLibre Native Android >= 11.8.0 für PMTiles. SDK-Version und tatsächliche Assets später prüfen. Erst nach überprüfter Herkunft/Ausnahme von Original-Spielkunst eine ausschließlich community-generierte und entsprechend lizenzierte Kartendarstellung einbinden; ansonsten neutraler Koordinatengrid, keine Kopie des offiziellen Kartenartworks. Keine Kartenbilder oder Binärpakete im Repo. Offline-Paket, Dateigröße, Prüfsummen und Darstellung auf Android noch nicht getestet.

## Alternativen / nicht für v1 ausgewählt

- [GTA 6 Databank](https://gta6databank.com/developers): freie JSON-API CC BY-SA 4.0, keine Authentifizierung; Quellen-/Lizenzhinweise und Links erhalten. Completion basiert auf Shipmind (MIT). Reserve für zusätzliche Abdeckung, nicht doppelt importieren.
- [Vice City API](https://vice-city.app/developers): Free Key nichtkommerziell mit Attribution; vollständige Exporte mit Developer-Tarif (€39/Jahr oder €4,99/Monat laut [Preisübersicht](https://vice-city.app/pricing)); Exportdateien dürfen nicht unverändert neu publiziert werden. Keine Pflicht für MVP.
- [GTA Town](https://gtatown.com/creators/data): kostenlose App-Nutzung mit Attribution, aber Dataset-Rehosting ausdrücklich ausgeschlossen. Daher kein Dump in öffentliche GitHub-Dateien.
- Andere ältere Recherchekandidaten (GTA6Help, FullSweepMap, GTADB) sind nicht als integrierte Provider freigegeben. Keine ungeklärten Drittanbieter-Pakete herunterladen.

## Qualitätsanforderungen

Quellen und Datensatz-IDs erhalten; Confidence nicht hochstufen. Datensätze aus unterschiedlichem Koordinatensystem nur nach bestätigter Transformation zusammenführen; fehlende Werte bleiben unbekannt. Keine Version, Sprache, Varianten-, Preis-, Code- oder Verfügbarkeitsangabe erfinden. Lizenz-/Attributionsregeln auch bei APK-Verteilung beachten. Source manifest prüfen, optional Dateiprüfsummen für Updates ergänzen.
