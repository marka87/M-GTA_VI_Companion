# Roadmap

Status: Phase 5 implementiert (0.5), als Update auf dem Gerät installiert, Sichtprüfung offen. Phase 3 auf dem Gerät visuell geprüft. Exakter Fundortabgleich, vollständige Offline-Prüfung und die Rechtefreigabe für eine Basiskarte bleiben offen.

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

## Phase 6 — Datenupdates, Abschluss-QA und Release
- Kontrollierte Online-Datenupdates, Release-Signatur, abschließende Qualitätsprüfung.

Jede Phase mit Tests und STATUS.md-Update abschließen. Umfang nur nach verfügbaren verifizierten Daten freischalten.
