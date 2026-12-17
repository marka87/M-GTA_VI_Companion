# Roadmap

Status: Phase 3 implementiert, Prüfung der importierten Rasterkarten auf dem Gerät offen. Die Rechtefreigabe für eine Basiskarte bleibt offen.

## Phase 0 — Quellen und Rechte
- Datenprovider, Endpunkte, Attribution, Lizenz, Offline-Redistribution prüfen.
- Gesamte Faktenprojektion und Story-Index als lizenzierte Starterdaten abgelegt (siehe data/README.md).
- Weiterhin offen: Kartengrafik- und Assetrechte, Vollständigkeit sowie unabhängige In-Game-Prüfung.
- Gate: Phase 1 mit vorhandenen Fakten und neutralem Grid zulässig, keine Integration ungeklärter Assets.

## Phase 1 — Android-Grundgerüst (Codex Auftrag 1)
- Kotlin/Compose-Projekt, Navigation, Theme, Tests/Build-Konfiguration, persistente Benutzerprofile.
- Room-Schema und interne Repositories; Starterdaten aus data/ importieren (Community-Daten, nicht unabhängig im Spiel geprüft). Kleine synthetische Testfixtures nur für Tests.
- Erste installierbare Debug-APK.

## Phase 2 — Karte, Spielstandübernahme und Design
- Offline-Grid mit Clustern, Gruppenfiltern, Marker-Details und Sortierung nach relativer Entfernung. Prüfung der PMTiles dokumentiert, Basiskarte zurückgestellt.
- Einklappbare Kapitel, getrennte Fortschrittsanzeigen, aktive Hauptmission und bestätigte manuelle Übernahme. Gemeinsames Designsystem, kompakte Listen und Quellenansicht.
- Geräteprüfung für Version 0.2 und weitere Klärung der Grafikrechte offen.

## Phase 3 — Universelles Entdecken und Offline-Karten (0.3)
- Suche, Kategorien, Detailansichten; Fahrzeuge, Waffen, Garagen/Immobilien und Fundorte.
- Profilbezogene Sammlungen, bestätigte Sammelauswahl früherer Hauptmissionen und getrenntes Atlas-Paket.
- Mehrfachfilter, gemeinsames Grid und Raster-Overlay, SAF-Import und Verwaltung lokaler PMTiles. Keine Verteilung der Kartenpakete.

## Phase 4 — Story und Hinweise
- Voraussetzungsketten soweit belegt, progressive Hinweise und Spoilerschutz.

## Phase 5 — Smart Nearby und Qualität
- Entfernungsranking und verfügbare Inhalte unter explizit dokumentierten Bedingungen.
- JSON-Backup, robuste Updates, Offline-Tests, Bedienbarkeit, Release-APK.

Jede Phase mit Tests und STATUS.md-Update abschließen. Umfang nur nach verfügbaren verifizierten Daten freischalten.
