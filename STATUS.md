# Projektstatus · 17.12.2026

**Phase 4 · Debug-APK 0.4 (versionCode 5)** ab Android 8, Ziel-API 36. Installation als Update über 0.3.1 ohne Deinstallation. Artefakt `app/build/outputs/apk/debug/app-debug.apk`. [Build und Kartenimport](README.md).

## Änderungen in 0.4

- **Missionszuordnung.** [tools/match_missions.py](tools/match_missions.py) erzeugt reproduzierbar [data/story/mission-map.json](data/story/mission-map.json). Regel: normalisierter Name und gleiches Kapitel ergeben eine eindeutige Zuordnung. Ohne Kapitelangabe genügt ein eindeutiger Titel. Ein ähnlicher Name im gleichen Kapitel gilt als unsicher. Die Listenposition dient nur zur Bestätigung. Die App prüft die Datei beim Import erneut und lehnt abweichende Namen, doppelte Ziele und falsche Zählwerte ab.
  - GTA Atlas: 88 Einträge, **86 eindeutig, 2 unsicher** (Car Services, Steal the Zorruso for Randy), 0 nicht zuordenbar. Bei allen 86 stimmt die Atlas-Reihenfolge mit Shipmind überein.
  - GTA 6 Databank: 59 Einträge, **58 eindeutig** (2 davon ohne Kapitelangabe über eindeutigen Titel), 0 unsicher, **1 nicht zuordenbar** (Clonin' Keys, Makin' Gs, getrennt geführt).
  - Shipmind: alle 93 IDs unverändert. 88 Missionen angereichert. Ohne eindeutige Zuordnung: Thrillbillies, Twist Wrist, Smash, Grab, Steal the Zorrusso for Randy, Starting From Zero, The End of the Road.
  - Eindeutig zugeordnete Atlas- und Databank-Einträge erscheinen nicht mehr doppelt in der Suche. Unsichere und nicht zugeordnete Einträge bleiben getrennt und verweisen in beide Richtungen.
- **Abhängigkeiten.** 14 belegte Freischaltungen zwischen 13 Missionen in Kapitel 1 aus Databank-Fakten (GTA Wiki). 0 umstritten, 0 Zyklen. Mission → Fahrzeug, Waffe oder Immobilie: keine Beziehung ausreichend belegt. 2 Missionsorte über eindeutige Ortsnamen (Prologue → Leonida Penitentiary, Pipework → Mandy's House). Verfügbarkeit: erfüllt, teilweise erfüllt, gesperrt oder unbekannt, nur aus belegten Voraussetzungen und dem Spielstand des Profils. Ohne belegte Voraussetzung oder bei Zyklen bleibt sie unbekannt.
- **Missionsdetails und Hilfe.** Abschnitte Allgemein, Voraussetzungen, Missionshilfe und Quellenabgleich. Auftraggeber für 57, spielbare Charaktere für 12 Missionen. Stufe 0 ohne Spoiler, jede weitere Stufe einzeln geöffnet und nur bei vorhandenen Daten angeboten: Stufe 1 (Ziel) 4 Missionen, Stufe 2 (Atlas-Missionsziele, Orte) 13, Stufe 3 (Belohnungen, Freischaltungen) 11. Insgesamt 15 Missionen mit Hilfe, 78 ohne. Quelltexte bleiben englisch und gekennzeichnet. Keine Missionsbeschreibungen oder Lösungswege ergänzt.
- **Cheats und 100 %.** Unter **Mein Spiel → Spielinformationen** bei freigegebener Story. 61 Atlas-Cheats mit Wirkung und Freischaltbedingung, **19 gemeldete Steuerkreuzfolgen** (nur GamesRadar über Atlas, nicht getestet, bewusst aufzudecken), 42 als unvollständig gekennzeichnet. Hinweise zu Eingabe, Plattformen und Auswirkungen auf Trophäen und Speichern. Widerspruch bei Cycle Weather sichtbar. 100 %: 35 Atlas-Kriterien mit Quellengewicht, Story-Kriterium automatisch aus den Hauptmissionen, 7 Kriterien mit App-Zählung der gefundenen Fundorte, alle übrigen manuell bestätigbar. Kein Gesamtprozentwert.
- **Navigation.** „Auf Karte zeigen" aus einer Detailansicht führt mit Zurück wieder zur Detailansicht mit vorheriger Historie.

## Untersuchung Home und Story

Nicht reproduziert. Home, Story, Details und Mein Spiel lesen denselben Room-Flow des aktiven Profils. Eine Mission hat pro Profil genau einen Status (Primärschlüssel Profil + Mission). Die Screenshots passen zu zwei Zeitpunkten: Übernahme mit Welcome to Vice City als aktiver Mission (35 erledigt), danach Abschluss in den Details (36). Korrigiert wurden zwei echte Unterschiede: Der Home-Balken zählte Nebenmissionen mit, und Home zeigte aktive Nebenmissionen als „Aktiv" in derselben Liste. Home und Story nutzen nun dieselbe Funktion für aktive Hauptmissionen und zeigen „Keine aktive Hauptmission", wenn keine aktiv ist. Es wird keine nächste Mission automatisch aktiviert. Regressionstest `homeAndStoryShareProgress`.

## Stand

- Entdecken mit acht Hauptgruppen, Suche und profilbezogenen Sammlungen. 10.322 wählbare Open-Map-Orte. Atlas-Paket mit 801 Einträgen, 332 mögliche Fundortverweise für 154 Einträge. Databank-Paket mit 59 Missionsfakten. Kein bestätigter Spawn.
- Story mit fünf Kapiteln, 91 Hauptmissionen und zwei optionalen Einträgen. `users.db` bleibt Version 2, `game.db` Schema 1. Neue Spieldaten werden über die geänderte Datenversion transaktional neu importiert. Nutzerdaten bleiben unverändert.
- Grid, MapLibre-Raster, Kartenverwaltung, Filter, Cluster und manuelle Position unverändert.

## Prüfung

- JDK 17.0.21 (lokal vorhanden, Zielbytecode 17), Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, Room 2.8.4, MapLibre 13.8.0. Ergebnis von `gradlew.bat testDebugUnitTest assembleDebug lintDebug --continue` siehe unten.
- Neue Tests: Zuordnungszahlen und erhaltene IDs, Ablehnung positionsbasierter oder manipulierter Zuordnungen, Zählwertprüfung, Abhängigkeiten und Verfügbarkeit, unbekannte Voraussetzungen, Zyklen und umstrittene Beziehungen, Cheats und Gewichtung, Normalisierung, Spoilerschutz in der Suche, Home/Story-Konsistenz, gestufte Hilfe, Rücksprung von der Karte, Cheats und 100-%-Bestätigung, Missionsdetails bei 320 × 568 dp mit Schriftgröße 150 %.
- Bestehende Tests für Migration 1 → 2, Profiltrennung, Kapitelübernahme, unveränderte Nebenmissionen, PMTiles-Import, Grid und Filter laufen weiter.

Ergebnis 17.12.2026: `gradlew.bat testDebugUnitTest assembleDebug lintDebug --continue` erfolgreich. 25 Tests bestanden (DatabaseTest 4, GridTest 2, GuideTest 5, MapPackagesTest 2, NavigationTest 10, StarterTest 2). Lint ohne Fehler, 12 Warnungen (Versionshinweise, Speicherplatzabfrage) wie in 0.3.1. Ein erster Lauf mit `clean` scheiterte an einer Windows-Dateisperre des Gradle-Daemons, nicht am Code.

APK geprüft: Paket `at.mgta.companion`, versionCode 5, versionName 0.4, Start-Activity unverändert. 32 Assets, neue Dateien bytegleich zu `data/`, keine PMTiles. Berechtigungen unverändert (nur Netzwerkstatus durch MapLibre, keine Internet-, Standort- oder Speicherrechte). Signatur v2 mit lokalem Debug-Zertifikat SHA-256 `0785f95220af6e3f2f54636c57d9d142a44e33f19e0eb2fd94e1b61813f346d4`. Ob es dem Zertifikat der installierten 0.3.1 entspricht, war ohne deren APK nicht prüfbar. Schlägt die Installation als Update fehl, die App nicht deinstallieren, da sonst die lokalen Spielstände verloren gehen.

Installation auf dem Gerät 17.12.2026: Das Update über 0.3.1 wurde wegen eines anderen Signaturschlüssels abgelehnt (0.3.1 stammt von einem anderen Rechner). Vorgehen per ADB (debuggable Build, `run-as`): App beendet, App-Datenverzeichnis außerhalb des Repos gesichert, Sicherung geprüft (SHA-256 gleich zum Gerät, `users.db` integrity_check ok, 1 Profil, 36 Fortschrittseinträge), 0.3.1 deinstalliert, 0.4 installiert, `users.db`, `shared_prefs` (`local`, `maps`) und `files/maps` vor dem ersten Start zurückgespielt; `game.db` importiert 0.4 selbst. Nach dem Start: kein Absturz, Home zeigt Haupt 36/91 · Neben 0/2, Kartenpaket bytegleich vorhanden. Künftige Updates müssen mit dem Debug-Schlüssel dieses Rechners signiert werden.

## Nicht geprüft

Nicht geprüft: Anzeige des zurückgespielten Kartenpakets im Karten-Tab, Offline-Kaltstart, Darstellung und Leistung auf dem Smartphone, TalkBack. Die Richtigkeit der Community-Angaben (Zuordnungen, Freischaltungen, Cheat-Folgen, Gewichtung) ist nicht im Spiel geprüft.

## Nächster Schritt

Phase 5: Dashboard-Überarbeitung, Smart Nearby, JSON-Sicherung und Datenupdates. Datenlücken: Abhängigkeiten und Belohnungen ab Kapitel 2, Missionsorte, Freischaltungen von Fahrzeugen, Waffen und Immobilien durch Missionen, deutsche Kurzbeschreibungen.
