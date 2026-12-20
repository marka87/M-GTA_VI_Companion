# M-GTA VI Companion — Projektdefinition

Stand: 2026-12-20. Phase 8 (0.9.1) prüft den Release Candidate bei Feature- und Design-Freeze. Freigabe durch den Nutzer steht aus. Aktueller Umfang siehe STATUS.md.
Erwerbswege, spielstandsabhängige Verfügbarkeit und persönliche Markierungen werden getrennt ausgewertet. Für die Karte zählt der konkrete Ort.


## Ziel
Eine unabhängig entwickelte Android-APK als All-in-One-Second-Screen-Begleiter für GTA VI. Nutzer sollen Orte, Fahrzeuge, Waffen, Garagen, Immobilien, Safes, Geheimnisse, Sammelobjekte, Aktivitäten und Missionen finden und ihren persönlichen Fortschritt pflegen. Die Story ist ein Modul unter mehreren.

## Beschlossene Anforderungen
- Android-APK, mobil bedienbar; kein Desktop-Client erforderlich.
- Interaktive Karte mit manuell gesetzter Spielerposition und wählbaren Kartenmarkern. Zoomabhängige Cluster, Kategoriegruppen und relative Entfernungssortierung.
- Globales Entdecken/Suchen über alle Kategorien; Standort- und Filteransichten.
- Kategorien für Fahrzeuge, Garagen/Immobilien, Waffen, Safes, Geld, Geheimnisse, Sammelobjekte, Aktivitäten und Story — nur tatsächlich belegte Inhalte anzeigen.
- Spielstandübernahme pro Profil anhand der Quellenreihenfolge. Bei Lücken vor dem Aktivieren oder Abschließen eine kapitelweise Auswahl anbieten. Nur ausdrücklich gewählte frühere Hauptmissionen nach Bestätigung abschließen. Höchstens eine neu aktivierte Hauptmission, Nebenmissionen separat behandeln.
- Missionen manuell als offen/verfügbar/aktiv/erledigt führen; Hinweise in mehreren Spoilerstufen.
- Missionsdaten mehrerer Quellen nur über einen reproduzierbaren Namens- und Kapitelabgleich zusammenführen. Shipmind-IDs bleiben Grundlage des Fortschritts. Verfügbarkeit nur aus belegten Voraussetzungen berechnen, nie aus der Listenposition.
- Gefunden/Besessen/Favorit unabhängig vom Story-Fortschritt speichern.
- Keine automatische Minimap-, Kamera- oder GPS-Erkennung der Spielfigur.
- Spieldaten und Nutzerdaten strikt getrennt, kein erfundener Inhalt.

## Architektur
- Kotlin, Jetpack Compose, Room/SQLite, lokaler Textfilter im Arbeitsspeicher. Kein WorkManager: Datenupdates laufen nur auf Knopfdruck.
- MapLibre Native Android als optionaler Rasterhintergrund für private PMTiles-Importe. Compose steuert Kamera, Marker und Gesten auch im neutralen Grid. Keine gebündelten Kartengrafiken.
- Gemeinsames Datenmodell, Importadapter je Quelle, Validierung, Provenienz und Konfidenz je Datensatz.
- Offline-first: nutzbare Basisdaten bei Installation. Datenupdates als versionierte, geprüfte Pakete aus diesem Repository (statische HTTPS-Dateien), auf Knopfdruck oder per lokalem Import, mit Vorschau und Rollback (docs/DATA_UPDATES.md). Keine Konten, kein eigener Server, keine Community-API zur Laufzeit.
- Persönliche Daten auf dem Gerät; JSON-Sicherung und transaktionale Wiederherstellung (docs/BACKUP.md). Test-APKs mit festem Schlüssel (docs/SIGNING.md).
- Deutsche Texte als getrennte Übersetzungsdatei zu den Originalen, beim Import angewendet, keine Übersetzung zur Laufzeit.
- Story-Modus zunächst priorisiert; Online-Daten separat modellieren, Unterstützung nicht zugesagt.

## UI-Konzept

Verbindliche Vorgaben für die lokale Compose-Oberfläche stehen in [DESIGN.md](docs/DESIGN.md).
Fünf Hauptbereiche: Home, Karte, Entdecken, Story, Mein Spiel. Zentrale Suche, Kategorien, kontextbezogene Detailseiten, Marker- und Favoritenaktionen; zentrale Farbpalette und Kategoriezeichen in Design.kt, Fortschritt mit eigenen Symbolen ohne kopierte Rockstar-Markenassets.

## Technische Grundprinzipien
- Externe Quellen nicht zur Laufzeit als unveränderliche Wahrheit voraussetzen.
- Quellen-/Lizenzhinweise und Status geprüft/unbestätigt je Datensatz.
- Keine Inhalte von Drittseiten ohne nachweisbare Erlaubnis in APK oder Repo bündeln.
- Entwicklungsphasen klein, überprüfbar, dokumentiert; Codex implementiert erst nach Auftrag.

## Akzeptanzkriterien MVP
1. APK startet auf Android und funktioniert ohne Anmeldung.
2. Offline-Karte mit Quellenangabe zeigt importierte, lizenzierte Marker; Spielerposition kann manuell gesetzt, verändert und gelöscht werden.
3. Suche und Kategorien führen zur Detailseite und Kartendarstellung derselben Daten-ID.
4. Missionen lassen sich pro Profil als aktiv oder abgeschlossen markieren; Story-Hinweise respektieren Spoilerstufen.
5. Favoriten und gefundene/gekaufte Inhalte bleiben nach App-Neustart erhalten.
6. Import toleriert fehlende Felder, erkennt Duplikate und überschreibt niemals Nutzerdaten.
7. Keine unüberprüften Spielinhalte werden als sicher ausgegeben.

## Offen
Die Startdatensätze Open GTA 6 Map (Fakten, CC BY 4.0), Shipmind Labs (MIT), GTA Atlas (CC BY-SA 4.0) und GTA 6 Databank (Missionsfakten, CC BY-SA 4.0) sind vorhanden. Offen: Lizenz- und Bildrechte für Kartenassets, Geräteabgleich der Fundorte, Herausgeber-Signatur der Datenpakete, Release-Signatur, GTA-Online-Abdeckung, Missionsabhängigkeiten ab Kapitel 2, deutsche Missionsbeschreibungen und vollständige Lösungswege. Siehe docs/DATA_SOURCES.md.
