# Projektstatus · 17.12.2026

**Phase 1 umgesetzt.** Installierbare Debug-APK 0.1 ab Android 8 (API 26), Ziel-API 36. Build und Bedienung siehe [README.md](README.md). Lokales Artefakt unter `app/build/outputs/apk/debug/app-debug.apk`, nicht versioniert.

## Umsetzung
- Kotlin, Compose Material 3, fünf Hauptbereiche und dunkles Design. Keine Anmeldung, Internet- oder Standortberechtigung.
- Ein Android-Modul mit getrennten Dateien für Import, Room, App-Zustand, Ansichten und Grid. Spielkatalog in game.db, Profile, Positionen und Missionsstatus in users.db. Aktive Profil-ID in lokalen Einstellungen.
- Starterpakete aus [data/](data/README.md) mit Lizenzen und Quellen. Validierung vor transaktionalem Austausch bei geänderten Upstream-Commits. Suche über den lokalen Katalog im Speicher.
- 55 Kategorien, 10.324 eindeutige Punkt-IDs, davon zwei Aliase. 10.322 wählbare Marker. Detailansicht mit Quellenstatus und Kartenaktion, Codes erst nach Klick. Keine Modellzuordnung aus Fundorten.
- 5 Kapitel, 91 Hauptmissionen und 2 optionale Einträge, 23 Spielziele, 4 Cheat-Namen ohne Eingaben. Storydaten nach Freigabe sichtbar. Status pro Profil manuell wählbar.

## Verifikation
- JDK 21, Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, Room 2.8.4. Clean-Build sowie `testDebugUnitTest assembleDebug lintDebug --offline` mit lokalem Cache erfolgreich.
- 5 Tests bestanden. Snapshot und fehlerhafte Eingaben, App-Start, Room-Rollback, Reimport und Profiltrennung, Compose-Ablauf mit Suche, Detail, Karte, Position setzen/löschen und Missionsabschluss unter Robolectric API 35.
- Lint meldet 0 Fehler und 13 Warnungen (12 Versionshinweise und ein Hinweis auf ältere Backup-Regeln trotz deaktiviertem Backup). Gradle meldet veraltete Funktionen für Gradle 9.
- APK-Signatur v2 mit apksigner bestätigt. Paket und Start-Activity mit aapt geprüft. Alle 23 Asset-Dateien stimmen per SHA-256 mit den Originaldateien überein.

## Grenzen und nächster Schritt
- Kein angeschlossenes Gerät und kein lokaler Emulator. Installation, Bedienung, Performance des dichten Grids und Kaltstart auf echter Hardware bleiben zu testen.
- Community-Daten sind nicht unabhängig im Spiel geprüft. Keine echten Kartenbilder, automatischen Freischaltungen, gestaffelten Hinweise, externen Updates oder weiteren Provider. Quellenprüfung siehe [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md).
- Zuerst APK auf einem Smartphone im Flugmodus prüfen, einschließlich Profilwechsel und Neustart. Für Phase 2 Kartenrechte und Offline-Größe vor jeder Asset-Integration klären.
