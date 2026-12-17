# Projektstatus · 17.12.2026

**Phase 2 umgesetzt mit neutralem Grid.** Debug-APK 0.2 (versionCode 2) ab Android 8, Ziel-API 36. Lokales Artefakt `app/build/outputs/apk/debug/app-debug.apk`. Build und Bedienung siehe [README.md](README.md).

## Stand
- Nutzer bestätigt Smartphone-Start der Version 0.1. Paket-ID und lokales Signaturzertifikat für 0.2 unverändert. Als Update installieren, keine Deinstallation. Room-Schemata von game.db und users.db bleiben auf Version 1, keine Migration nötig.
- 10.322 wählbare Fundorte aus 10.324 Einträgen mit zwei Aliasen. Compose-Grid mit automatischem Ausschnitt, Zoom, Verschieben, Clustern pro Zoomstufe, Gruppenfiltern, Markerlisten im Bottom Sheet und relativer Sortierung. Position durch langes Drücken setzen oder verschieben. Keine GPS- oder Internetberechtigung.
- Fünf Kapitel, 91 Hauptmissionen und zwei optionale Einträge. Separate Zähler, einklappbare Kapitel, Spoilerfreigabe. Übernahme nach Kapitelnummer und Quellreihenfolge mit leerer Vorauswahl. Nur gewählte frühere Hauptmissionen werden nach Bestätigung erledigt. Andere aktive Hauptmissionen im Profil werden offen. Die gewählte Mission wird aktiv. Nebenmissionen bleiben unverändert. Alle Zustände sind korrigierbar.
- Zentrale Palette und eigene Kategoriezeichen in Design.kt. Status zusätzlich per Text, Rahmen und Symbolen. Kompakte Listen, separate Quellenansicht, fünf Hauptbereiche und bisherige Home-Struktur erhalten.

## Prüfung
- JDK 21, Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, Room 2.8.4. `gradlew.bat --offline testDebugUnitTest assembleDebug lintDebug` mit lokalem Cache erfolgreich. 9 Tests bestanden, Lint ohne Fehler mit 12 Versionshinweisen. Gradle meldet veraltete Funktionen für Gradle 9.
- JVM und Robolectric API 35 prüfen Import, Datenbankneustart, Rollback, Profiltrennung, Übernahme mit Auslassung, Abbruch, Bestätigung und Korrektur, unveränderte Nebenmissionen, Spoilerschutz, Marker-Detail, Filterwechsel und Position. Gerendertes Grid mit fokussiertem Immobilienmarker geprüft.
- Alle 10.322 Positionen im Startausschnitt und im Hin- und Rückweg zwischen Grid und Bildschirm geprüft. Im lokalen JVM-Test bei 1080 × 1920 und 16-fachem Zoom brauchten 1.000 Sichtbereichsabfragen im vorbereiteten Index rund 9,3 ms insgesamt. Einzelmessung ohne Aufbauzeit, Zeichnen und Geräteleistung.
- APK-Signatur v2, Paket und Start-Activity geprüft. Alle 23 Asset-Dateien stimmen per SHA-256 mit den Originaldateien überein.

## Offen
- Die [Kartenquellenprüfung](docs/DATA_SOURCES.md) belegt keine ausreichenden Rechte für die nachgezeichneten Geometrien. Keine PMTiles oder fremden Spielgrafiken integriert. Community-Daten bleiben unbestätigt.
- Kein Gerät über ADB verbunden. Update über 0.1, Kaltstart im Flugmodus, Profilwechsel, Gesten, hohe Schriftvergrößerung und Bildrate auf dem Smartphone prüfen.
- Unabhängig lizenzierte Basiskarte oder Freigabe klären. Dashboard-Umbau, erweiterte Kataloge und Missionshilfen bleiben spätere Schritte.
