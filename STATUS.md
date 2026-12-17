# Projektstatus · 17.12.2026

**Phase 3 · Debug-APK 0.3.1 (versionCode 4)** ab Android 8, Ziel-API 36. Installation als Update über 0.3 ohne Deinstallation. Artefakt `app/build/outputs/apk/debug/app-debug.apk`. [Build und Kartenimport](README.md).

## Änderungen in 0.3.1

- Bei offenen früheren Hauptmissionen zeigt die Detailansicht vor Aktivierung oder Abschluss eine Auswahl nach Kapiteln. Bestätigung speichert die Auswahl und den Zielstatus gemeinsam. Abschließen lässt andere aktive Missionen außerhalb der Auswahl unverändert. Das erneute Öffnen erledigter Missionen erfordert Bestätigung.
- Kleinere Marker mit 24 dp Trefferradius, kompakter Filterdialog und Gesamtansicht der gefilterten Orte. Technische Details sind ausklappbar, Attribution bleibt sichtbar. Keine Änderung an Room-Schemata, Spieldaten, Projektion oder PMTiles-Import.

## Stand

- Entdecken mit acht Hauptgruppen, Untertypen, gruppierter Suche, Sortierung, Details und profilbezogenen Sammlungen. 10.322 wählbare Open-Map-Orte nach Abzug zweier Aliase. [Atlas-Paket](data/README.md#3-gta-atlas) mit 801 Einträgen. 332 mögliche Fundortverweise für 154 Einträge anhand gleicher Namen und passender Kategorien. Kein bestätigter Spawn.
- Story behält fünf Kapitel, 91 Hauptmissionen und zwei optionale Einträge. Nur bestätigte Vorgänger werden erledigt. Die 88 Atlas-Missionen bleiben getrennt. Room-Migration für Nutzerdaten von 1 auf 2, Spieldatenschema bleibt auf 1.
- Grid und optionales MapLibre-Raster teilen Kamera, Marker, Mehrfachfilter, Cluster und manuelle Position. Geräteweite lokale Kartenverwaltung mit Import, Abbruch, Auswahl, Umbenennen und Löschen. Keine Kartenarchive mitgeliefert.

## Prüfung

- JDK 21, Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, Room 2.8.4, MapLibre 13.8.0. Gezielte Datenbank- und Navigationstests sowie abschließend `gradlew.bat --offline testDebugUnitTest assembleDebug lintDebug --continue` mit lokalem Cache erfolgreich. 16 Tests bestanden. Lint ohne Fehler, 12 Versionshinweise und eine Empfehlung zur Speicherplatzabfrage. Gradle meldet veraltete Funktionen für Gradle 9.
- JVM und Robolectric API 35 prüfen Datenimport, Verweise, Migration, Profiltrennung, Persistenz, Lückenauswahl über Kapitelgrenzen, Abbruch, Einzelkorrektur, Schutz erledigter Missionen, Spoilerschutz, Kategorien, Favoriten, Scrollen bei 320 × 568 dp, Grid-Zeichnung, Mehrfachfilter, Positionswechsel und Projektion aller 10.322 Punkte. Synthetische PMTiles prüfen Import, beschädigte Dateien, Speichergrenze, Abbruch, Neustart, Kartenwechsel und Löschen.
- APK-Signatur v2, Zertifikat wie 0.3, Paket-ID und Start-Activity geprüft. 27 Assets bytegleich zu den Eingabedateien, keine PMTiles. Keine Internet-, GPS- oder allgemeinen Speicherrechte.

## Nächster Schritt

Kein Gerät über ADB verbunden. Update mit realem Spielstand, Dateiauswahl, Offline-Kaltstart, Day/Night-Darstellung, exakte Markerüberlagerung, Gesten, große Schrift und Leistung auf dem Smartphone prüfen. Keine echten Kartenpakete abgerufen oder getestet. Rechte zur Weitergabe fremder Kartenkunst bleiben ungeklärt. Eigene freie Marker sind weiterhin nicht implementiert. Dashboard, Missionshilfen, Datenupdates und Smart Nearby bleiben spätere Schritte.
