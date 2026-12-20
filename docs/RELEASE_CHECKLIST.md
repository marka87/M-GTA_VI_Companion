# Prüfstand 0.9.1 · 20.12.2026

- [x] 10 gezielte PersonalTest-Tests. Abschließend gradlew.bat --offline :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue erfolgreich. 49/49 Tests einschließlich Sicherung, Import und Navigation. Lint ohne Fehler, bekannte Warnungen zu Gradle-Version und Speicherplatz.
- [x] python -I tools/build_pack.py --check meldet Paket 1 aktuell.
- [x] aapt bestätigt at.mgta.companion 0.9.1 (11). apksigner bestätigt den Testschlüssel aus SIGNING.md. APK-SHA-256 9d41d4abf08090bccd0120c68b63d6152468628122006d86b1e5f5fc7e27bb55.
- [ ] Kein Gerät in adb devices. Update über 0.9.0, Filterkombinationen, Sicherung und Wiederherstellung sowie Kartenansicht auf Android praktisch prüfen. Stabile Freigabe offen.

# RC-Prüfung 0.9.0 · 17.12.2026

**Stand** · Technischer Prüfbuild. Geräteabnahme und Freigabe durch den Nutzer offen.

## Build und automatisierte Prüfung

- [x] `gradlew.bat testDebugUnitTest lintDebug assembleDebug --continue` erfolgreich. 46/46 Tests. Room 4, Grid 2, Guide 5, Kartenpakete 3, Navigation 12, Datenpakete 10, persönliche Daten 7, Starter 3.
- [x] Lint ohne Fehler. Zwei Warnungen bleiben. Gradle 8.14.9 statt 8.14.3 separat testen. Die konservative Speicherprüfung beim Kartenimport kann bei löschbarem Cache zu früh ablehnen.
- [x] `app/build/outputs/apk/debug/app-debug.apk` · M-GTA VI Companion · `at.mgta.companion` · VersionCode 10. Zertifikat durch apksigner bestätigt, identisch mit der zuvor auf dem Testgerät geprüften 0.7.1. SHA-256 `77168c282939d629f59b2d54a88ada0fac5f72d2a6df757f8b3dbd8f5ce6d896`.
- [x] APK-Inhalt geprüft. 34/34 manifestierte Dateien bytegenau passend, fünf Datenlizenzdateien und MapLibre-Lizenz enthalten. Keine PMTiles oder Keystores. APK-SHA-256 `bf33742c81078b19b8eccf493a82a741c1ebbfd992c5d64aeb3d0d0fafdd6231`.
- [x] Navigation in Robolectric einschließlich 320 × 568 dp mit Schriftfaktor 1,5 und Kartenfilter bei 600 × 960 dp mit Faktor 1,3. Profilwechsel, 34/91 mit und ohne Spoiler, Übernahme, gestufte Hilfe, Suche, Favoriten, Verlauf, Cheats, Kriterien, Marker, Nearby, Kartenrücksprung und Einstellungen in Tests abgedeckt.
- [x] Isolierte Tests für Room-Migration, Wiederherstellung und Transaktionsfehler, alte Sicherung ohne Kartenansicht, fehlerhafte Felder, unbekannte IDs, PMTiles-Testarchive, Ebenenwechsel, gespeicherte Karteneinstellungen, Paketwechsel und Rollback. Keine produktiven Daten verändert.
- [x] Importprüfung und Tests zu HTTPS-Hostliste, Manifest, Kompatibilität, Prüfsummen, defekten ZIPs, Pfaden, Größenlimits, Downloadabbruch und unterbrochener Installation. Nur manuelle Updates über raw.githubusercontent.com. Prüfsummen belegen keine Herausgeberidentität. JSON-Backup bis 20 MiB, Karten separat sichern.
- [x] `python -I tools/build_pack.py --check` aktuell, `python -I tools/translations.py` 441/441. 11.364 eindeutige Einträge, 10.322 kanonische Punkte, 91 Haupt- und 2 Nebenmissionen. 14 dokumentierte Beziehungen ohne Zyklus. 13 Konflikte im Abgleich bleiben Quellenunsicherheiten. Inhaltliche Richtigkeit im Spiel offen.

## Messwerte

Lokale JVM, ein Durchlauf vor den Korrekturen und der abschließende Testlauf. Suche nach „auto“ und Nearby ab Grid-Mitte jeweils Median aus 11 Aufrufen. Andere Zeiten Einzelwerte. Die Schwankungen erlauben keine Aussage über einen Geschwindigkeitsgewinn.

| Messung | Ausgang | RC |
|---|---:|---:|
| Starterdaten parsen | 557,6 ms | 640,7 ms |
| Suchindex aufbauen | 80,7 ms | 86,7 ms |
| Suche | 8,0 ms | 5,5 ms |
| Nearby | 13,5 ms | 11,6 ms |
| 1.000 Sichtbereichsabfragen | 13,4 ms | 13,2 ms |
| APK in Byte | 62.917.546 | 63.618.129 |

## Wiederholungsprüfung des unveränderten RC

Bei Stand `18a49d5` gab es seit dem Tag `v0.9.0` ausschließlich Dokumentationsänderungen. Mit `gradlew.bat --offline :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug --continue` bestanden erneut 46 Tests. Die vorhandene APK war aktuell. Zertifikat, SHA-256 des GitHub-Assets und alle 34 gebündelten Dateien stimmen überein. Das prüft den Build mit lokalen Abhängigkeiten. Der Android-Flugmodus bleibt offen.

JVM-Wiederholung in ms · Parser 774,4 · Index 99,1 · Suche 7,9 · Nearby 16,2 · 1.000 Sichtbereichsabfragen 15,8. Keine belastbare Aussage zur Hardwareleistung.

## Vor 1.0 offen

Kein Gerät in ADB und kein lokaler Emulator. Die Screenshots zeigen 0.7.1. Keine bekannte kritische Regression aus den durchgeführten Tests. Die folgenden Punkte bleiben ungeprüft.

- [ ] Profilbestand vor und nach Update über 0.7.1 vergleichen. Fortschritt, Marker und Notizen, Favoriten, Besitz, Verlauf, Spoilerschutz, Position, Kartenfilter, Ebene und Kamera auch nach Prozess- und Geräteneustart prüfen.
- [ ] Alle fünf Bereiche, Detailrücksprünge, Sprache, Systemleisten, Touchflächen, Startsymbol und längere Navigation visuell prüfen. Flugmodus mit Kaltstart, Suche, Profilwechsel, Marker, Story, Nearby, Grid und realen Tag-/Nachtkarten prüfen. Startzeit, Room-Initialisierung, RAM, Re-Kompositionen und Zoom-Flüssigkeit auf Hardware messen.
- [ ] In isolierter Testinstallation Dateiauswahl und Abbruch, gültige Sicherung und Wiederherstellung, lokalen ZIP-Import, Netzverlust, Live-Update und Rollback prüfen. Keine Wiederherstellung über produktive Daten.
- [ ] [Quellen](DATA_SOURCES.md), Attribution, Share-Alike, Marken- und Kartenrechte sowie vollständige transitive Bibliothekshinweise vor öffentlicher Verteilung prüfen. Open GTA 6 Map CC BY 4.0, Shipmind MIT, Atlas, Databank und Übersetzungen laut Manifest CC BY-SA 4.0. Eigene Illustrationen und Vektoren, Systemschrift, bestehende AndroidX-/Material-Symbole, Room und MapLibre. Keine Rechtefreigabe für fremde Basiskarten. Inoffiziell und unabhängig.
- [ ] [Testschlüssel](SIGNING.md) extern sichern und Wiederherstellung prüfen. Produktionssignatur, Sicherheitsfreigabe und endgültige Abnahme durch den Nutzer stehen aus.
