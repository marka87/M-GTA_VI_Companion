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

## 3. Nächste Datenquelle (noch nicht übernommen)

[providers.json](providers.json) verweist auf GTA Atlas (CC BY-SA 4.0) für vollständigeres Fahrzeug-/Waffen-/Immobilien- und Missionswissen. Der Manifest-Endpunkt und die ersten Datensätze wurden öffentlich eingesehen, aber nicht als vollständiger Datenimport validiert. Separates, lizenziertes Datenpaket statt Verschmelzen ohne Herkunft.

## 4. Importregeln / überprüfbare Tests

- Manifest schemaVersion und Dateiliste prüfen. Alle Part-Dateien vollständig lesen und Anzahl, stabile IDs, Kategoriebezug, Koordinaten und Aliasreferenzen validieren.
- Transaktionale Aktualisierung; bei Fehler alte Daten behalten. Nutzerfortschritt getrennt. IDs niemals aus Name/Index ableiten.
- 10.324 Datensätze mit 10.324 eindeutigen IDs erwartet; null/fehlende Werte nicht erfinden.
- Marker zählen, nicht unterschiedliche Modelle; gleiche Koordinaten können verschiedene Inhalte sein.
- Kennzeichne Berichte als Community/Unbestätigt; Code und Handlungsdetails erst bewusst aufklappen. Strenger Spoilermodus zeigt Daten mit unbekannten Story-Voraussetzungen nicht in automatischen Empfehlungen; freie Erkundung nach bewusstem Moduswechsel möglich.
- Versions-/Lizenzhinweise in Einstellungen und Detailseite sichtbar. Lizenz-/Quellpakete separat halten.
- Für den ersten UI-Test genügt ein neutraler Koordinatengrid mit echten Fundortpunkten. Noch keine finale Kartenhintergrundgrafik oder PMTiles-Datei im Repo.
