# Projektstatus

Stand: 17.12.2026

**Phase 0: Starterdaten verfügbar; Kartenhintergrund, Vollkatalog und tiefere Spielhilfe noch offen. Phase 1 kann mit den vorhandenen Daten und neutralem Grid starten.**

## Erledigt
- Projektdokumentation, Architektur und UI-Konzept.
- Upstream-Dateien von Open GTA 6 Map und Shipmind Labs abgerufen; tatsächliche JSON-Daten geparst und strukturell validiert.
- Importfähiger Faktensnapshot: 10.324 Kartenpunkteinträge, 55 Kategorien, deutsche Labels; 849 Fahrzeugmarker, 362 Waffenmarker, 334 Safes (17 explizite Code-Meldungen), 31 Immobilien/Safehouses (21 Garagen); 8 explizite Preise, 13 Stellplatzangaben.
- Story-Snapshot: 5 Kapitel, 91 Hauptmissionen, 2 optionale Einträge, 23 Completion-Kriterien, 4 nicht vollständig verifizierte Cheats.
- Lizenztexte, Attribution, Commit-Referenzen, Quellmanifest und Importregeln unter data/.
- GTA Atlas als nächster Vollkatalog-Kandidat ausgewählt; Manifest und erste JSON-Zeilen eingesehen, genaue URLs dokumentiert. Kein vollständiger GTA-Atlas-Dump.

## Offen
- Kein unabhängiger In-Game-Test der Community-Daten; fehlendes Confidence-Feld bedeutet unbekannt.
- Detaillierte Fahrzeug-/Waffen-/Immobilienkataloge, zuverlässige Missionsabhängigkeiten, gestaffelte Hinweise, vollständige Safe-Codes und echte Freischaltbedingungen.
- Basiskarte/PMTiles noch nicht eingebunden; Rechte an konkretem Bildmaterial, Datei-/Offline-Größe und Android-Kompatibilität ausstehend.
- Android-Code, Tests, APK und echte Update-Implementierung existieren noch nicht.

## Nächster Schritt
Codex Phase 1: Dokumentation lesen, Kotlin/Compose-Projekt, Room, Starterdatenimport, Navigation und erste lauffähige APK; neutraler Grid statt ungeprüfter Grafik. Keine vollständige Roadmap implementieren. Phase 2: rechtmäßig nutzbare Hintergrundkarte testen; GTA Atlas erst nach vollständiger Prüfung als getrenntes Datenpaket ergänzen.

Siehe [data/README.md](data/README.md), [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md).
