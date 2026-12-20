# Roadmap

Status: Phase 8 · 0.9.1 im RC-Test. Design Freeze aktiv. Es gilt ein **Feature Freeze**: keine großen funktionalen Erweiterungen ohne ausdrücklichen Auftrag. Offen bleiben die Sichtprüfung auf dem Gerät, der exakte Fundortabgleich und die Rechtefreigabe für eine Basiskarte.
Die genehmigte Ausnahme für Erwerbsfilter und Verfügbarkeit ist umgesetzt. Der Freeze gilt wieder. Offene Datenlücken siehe [Quellenbericht](docs/DATA_SOURCES.md).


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

## Phase 4 — Story, Missionshilfen und Spielinformationen (0.4)
- Reproduzierbare Zuordnung Shipmind/Atlas/Databank, belegte Freischaltketten, Verfügbarkeitsstatus, gestufte Missionshilfe mit Spoilerschutz.
- Cheats mit gemeldeten Eingaben, 100-%-Kriterien mit manueller Bestätigung, Rücksprung von der Karte zur Detailansicht.
- Offen: weitere belegte Abhängigkeiten, Belohnungen und Missionsorte ab Kapitel 2, deutsche Kurzbeschreibungen aus zulässigen Quellen.

## Phase 5 — Dashboard, Smart Nearby und Benutzerfreundlichkeit (0.5)
- Home-Dashboard, Smart Nearby mit relativem Abstand, eigene Kartenmarker, Verlauf pro Profil.
- Deutsche Spielinformationen mit getrennt gespeicherten Übersetzungen, überarbeitete Cheats, 100 % und Detailansichten.
- JSON-Sicherung, fester Testschlüssel, sichtbare Datenversion.
- Offen: Sichtprüfung der Oberfläche auf dem Gerät.

## Phase 6 — Datenupdates und funktionale Stabilität (0.6)
- Versionierte Datenpakete mit Manifest und SHA-256, veröffentlicht als statische Dateien in diesem Repository. Prüfung, Vorschau, Download und lokaler Import nur auf Knopfdruck, transaktionale Installation, Rollback, feste Startregeln gegenüber APK-Daten.
- Reproduzierbare Werkzeuge: Quellenprüfung, Übersetzungsabgleich mit veralteten Einträgen, Paketbau mit Änderungszahlen.
- Offen: Herausgeber-Signatur der Pakete, Download eines neueren Pakets auf dem Gerät (erst mit Paket 2 möglich).

## Phase 7 — Vollständiges UX/UI-Redesign (0.7)
- Sunset-Header, adaptive Kategorien, kompaktere Übersichten und getrennte Einstellungen umgesetzt. Visueller Gerätevergleich offen.

### 0.7.1 · UI-Politur
Kompaktere Ansichten, gemeinsame Fortschrittsanzeige und gespeicherte Karteneinstellungen. Signierter Build und Update über 0.7 bestätigt. Visuelle Prüfung offen. Nächster Schritt ist die Qualitätssicherung in 0.9.

## Phase 8 — Qualitätssicherung und Release-Vorbereitung (0.9)
- [RC-Prüfung](docs/RELEASE_CHECKLIST.md) mit bestehender Testsignatur. Geräteabnahme, Rechteprüfung und Entscheidung zur Produktionssignatur vor 1.0 offen.

## Version 1.0 — Stabile Release-Version

Jede Phase mit Tests und STATUS.md-Update abschließen. Umfang nur nach verfügbaren verifizierten Daten freischalten.
