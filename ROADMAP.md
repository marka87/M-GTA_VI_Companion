# Roadmap

Status: Phase 1 umfasst laut Auftrag auch erste Grid-, Such-, Detail- und Missionsfunktionen aus den Phasen 2–4. Die weiterführenden Aufgaben bleiben offen.

## Phase 0 — Quellen und Rechte
- Datenprovider, Endpunkte, Attribution, Lizenz, Offline-Redistribution prüfen.
- Gesamte Faktenprojektion und Story-Index als lizenzierte Starterdaten abgelegt (siehe data/README.md).
- Weiterhin offen: vollständiger GTA-Atlas-Import, Kartengrafik- und Assetrechte, Vollständigkeit sowie unabhängige In-Game-Prüfung.
- Gate: Phase 1 mit vorhandenen Fakten und neutralem Grid zulässig, keine Integration ungeklärter Assets.

## Phase 1 — Android-Grundgerüst (Codex Auftrag 1)
- Kotlin/Compose-Projekt, Navigation, Theme, Tests/Build-Konfiguration, persistente Benutzerprofile.
- Room-Schema und interne Repositories; Starterdaten aus data/ importieren (Community-Daten, nicht unabhängig im Spiel geprüft). Kleine synthetische Testfixtures nur für Tests.
- Erste installierbare Debug-APK.

## Phase 2 — Karte und Datenimport
- Kartenansicht, Marker, manuelle Position, Importvalidierung und Quellenattribution. Basiskarte/Offline-Paket erst nach Assetprüfung; zuvor neutrales Koordinatengrid.
- Persistenz und gefilterte Darstellung.

## Phase 3 — Universelles Entdecken
- Suche, Kategorien, Detailansichten; Fahrzeuge, Waffen, Garagen/Immobilien und Fundorte.
- Favoriten, gefunden/besessen, Kartenaktion.

## Phase 4 — Story und Hinweise
- Missionsstatus, Voraussetzungsketten soweit belegt, aktueller Auftrag, progressive Hinweise und Spoilerschutz.

## Phase 5 — Smart Nearby und Qualität
- Entfernungsranking und verfügbare Inhalte unter explizit dokumentierten Bedingungen.
- JSON-Backup, robuste Updates, Offline-Tests, Bedienbarkeit, Release-APK.

Jede Phase mit Tests und STATUS.md-Update abschließen. Umfang nur nach verfügbaren verifizierten Daten freischalten.
