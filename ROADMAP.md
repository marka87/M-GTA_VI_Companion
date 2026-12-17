# Roadmap

Status: Plan, noch keine Software implementiert.

## Phase 0 — Quellen und Rechte
- Datenprovider, Endpunkte, Attribution, Lizenz, Offline-Redistribution prüfen.
- Legal nutzbare Basiskarte und Beispieldaten auswählen.
- Ein paar echte Beispiel-Datensätze pro Kategorie prüfen und Datenmodell gegen sie testen.
- Gate: Keine Implementation mit ungeklärten Drittanbieterrechten.

## Phase 1 — Android-Grundgerüst (Codex Auftrag 1)
- Kotlin/Compose-Projekt, Navigation, Theme, Tests/Build-Konfiguration, persistente Benutzerprofile.
- Room-Schema und interne Repositories mit kleinen eindeutig als Demo gekennzeichneten Testdaten.
- Erste installierbare Debug-APK.

## Phase 2 — Karte und Datenimport
- Kartenansicht, Offline-Basiskarte, Marker, manuelle Position, Importvalidierung und Quellenattribution.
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
