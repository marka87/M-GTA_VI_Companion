# Projektstatus · 20.12.2026

**0.9.1 (11) · Testversion** · [APK direkt herunterladen](https://github.com/marka87/M-GTA_VI_Companion/releases/download/v0.9.1/M-GTA-VI-Companion-0.9.1.apk)

Erwerbsarten, Verfügbarkeit und persönlicher Status sind getrennt. Entdecken, Karte und Smart Nearby speichern ihre neuen Filter separat. 36 Waffen und 2 Fahrzeuge im Katalog haben mehrere Arten. [Datenbericht](docs/DATA_SOURCES.md) mit offenen Fragen zu Kosten, Freischaltungen und Besitzdauer. Keine neuen Spieldaten oder Migrationen. Feature- und Design-Freeze wieder aktiv.

49/49 Tests bestanden. Lint meldet zwei Warnungen und keine Fehler. Testsignatur geprüft. Keine Geräteprüfung möglich. [Prüfprotokoll](docs/RELEASE_CHECKLIST.md).

# Projektstatus · 17.12.2026

**Phase 8 · 0.9.0 (10) · RC-Prüfstand mit Testsignatur**

[APK direkt herunterladen](https://github.com/marka87/M-GTA_VI_Companion/releases/download/v0.9.0/M-GTA-VI-Companion-0.9.0.apk) · GitHub-Pre-Release `v0.9.0` auf `dae464b`. Anonymer Download und SHA-256 gegen die lokale APK geprüft.

- Feature- und Design-Freeze. Kartenfilter, Anzeigenamen, Kapitelstatus und Community-Hinweise präzisiert. Adaptives Icon und Versionsangabe ergänzt.
- Backup-Eingabe begrenzt, fehlerhafte optionale Felder und unbrauchbare Missionsreihenfolgen abgewiesen. LF-Normalisierung beim Build. Keine Datenmigration.
- 46/46 Tests, Lint 0 Fehler und 2 Warnungen, APK gebaut und Zertifikat bestätigt. [Checkliste und Messwerte](docs/RELEASE_CHECKLIST.md).
- Wiederholungsprüfung mit lokalen Gradle-Abhängigkeiten erfolgreich. 46 Tests erneut ausgeführt und unveränderte APK gegen GitHub-Asset geprüft.
- Kein ADB-Gerät oder Emulator in Phase 8. Update über 0.7.1 und persönliche Daten auf dem Gerät zuerst prüfen. Keine Freigabe für 1.0 oder öffentliche Verteilung.

## Vorversion 0.7.1

**0.7.1 · VersionCode 9 · signierte Debug-APK** · Feature Freeze

- Fünf Smartphone-Screenshots von 0.7 und vier Referenzentwürfe ausgewertet. Kompaktere Übersichten, differenzierte Illustrationen, Story-Kapitel mit Fortschritt, Kartensteuerung und gruppierte Einstellungen. Siehe [DESIGN.md](docs/DESIGN.md).
- Alle drei Fortschrittsansichten verwenden denselben Room-Datenstrom. Bis zur ersten Antwort zeigt die App einen Ladezustand. Ein dauerhafter Unterschied durch Spoilerschutz war nicht reproduzierbar. Regressionstest mit 34/91 und 0/2 bei verborgener Story bestanden.
- Ursache des gemeldeten Einstellungsverlusts auf dem Gerät offen. Reguläre Updates behalten die bestehenden Speicherorte für Profilwahl, Room-Daten (Position, Spoilerschutz, Favoriten, Fortschritt, Marker, Verlauf), Ebene und Datenpaketauswahl. Kartenfilter und Kamera waren nur UI-Zustand und werden jetzt dauerhaft gespeichert. [Backup v1](docs/BACKUP.md) enthält optional die Kartenansicht. Eine Neuinstallation kann lokale Daten verlieren. Eine JSON-Wiederherstellung ersetzt Profildaten und installiert keine Pakete.
- `gradlew.bat testDebugUnitTest lintDebug` erfolgreich, 42 Tests inklusive 11 Navigationstests. Lint 0 Fehler und 2 Warnungen zu Gradle-Version und Speicherplatzabfrage.
- Auf ausdrücklichen Wunsch den vorhandenen Schlüssel der installierten 0.7 als festes Testzertifikat übernommen. SHA-256 `77168c282939d629f59b2d54a88ada0fac5f72d2a6df757f8b3dbd8f5ce6d896`. Kein neuer Schlüssel. Frühere Installationen mit anderem Zertifikat sind inkompatibel.
- `assembleDebug` erfolgreich, APK `app/build/outputs/apk/debug/app-debug.apk` mit apksigner geprüft. Update mit `adb install -r` auf dem Testgerät erfolgreich. Android meldet 0.7.1 (9) bei unveränderter Erstinstallation. Inhaltliche Prüfung des Spielstands und visuelle Abnahme offen.

## Vorversion

**Phase 7 · Debug-APK 0.7 (versionCode 8)** · `at.mgta.companion` · `app/build/outputs/apk/debug/app-debug.apk`. Feature Freeze bleibt bestehen.

## Änderungen in 0.7

- [Designsystem](docs/DESIGN.md) mit eigenen Canvas-Illustrationen, adaptiven Kacheln und getrennten Fortschrittsanzeigen. Home begrenzt Nähe und Verlauf auf je drei Einträge. Story behält Kapitel und bestätigte Übernahme.
- Karte mit Suche, Ebenenwahl, Zoom, Kategoriezeile und Fundstatus im Einzel-Sheet. Entdecken trennt Katalog und Fundorte. Mein Spiel bündelt technische Funktionen unter Einstellungen. Keine Datenmigration oder neuen Berechtigungen.
- `gradlew.bat testDebugUnitTest lintDebug assembleDebug --continue` erfolgreich. 41 Tests einschließlich 11 Navigationstests bestanden. Lint meldet 0 Fehler und 2 Warnungen zu Gradle-Version und Speicherplatzabfrage.
- APK mit apksigner verifiziert. SHA-256 des Zertifikats `77168c282939d629f59b2d54a88ada0fac5f72d2a6df757f8b3dbd8f5ce6d896` stimmt mit der zuvor lokal vorhandenen APK überein. Der dokumentierte Schlüssel aus [SIGNING.md](docs/SIGNING.md) fehlt lokal. Kein Update über eine mit `0785f952…46d4` signierte Installation möglich.
- Ohne Gerät oder Emulator. Offen bleiben Screenshots, visueller Vergleich, importierte PMTiles, Offline-Kaltstart und Update-Installation. Für den dokumentierten 0.6-Build zuerst mit dessen Schlüssel neu bauen.

## Historie bis 0.6

## Änderungen in 0.6

- **Datenpakete.** Spieldaten sind ein versioniertes Paket (`data/pack.json`: packVersion, dataSchema, minAppVersion, Quellen mit Revision und Lizenz, Übersetzungsstand, Änderungen, SHA-256 jeder Datei). Mitgelieferte, heruntergeladene und lokal importierte Daten laufen durch denselben Importer. Format, Prüfungen und Regeln: [docs/DATA_UPDATES.md](docs/DATA_UPDATES.md).
- **Veröffentlichung.** Paket 1 (vorhandener Datenbestand, 34 Datendateien plus pack.json, 461.879 Bytes) liegt als `updates/packs/gamedata-1.zip` mit `updates/latest.json` im öffentlichen Repository und wird über `raw.githubusercontent.com` ohne Anmeldung ausgeliefert. Nach dem Push (Commit `0e21498`) geprüft: `latest.json` und `gamedata-1.zip` liefern HTTP 200 ohne Weiterleitung, 461.879 Bytes, SHA-256 `ef3f6ec6…2e40` wie im Manifest. Keine Zugangsdaten in der App, kein eigener Server.
- **Mein Spiel → Datenupdates.** Installierte Datenversion, Datum und Herkunft (mitgeliefert, Download, lokaler Import), letzte Prüfung, verfügbare Version mit Größe, Kompatibilität und Änderungsübersicht. Aktionen: **Nach Updates suchen**, **Update herunterladen**, **Abbrechen**, **Erneut versuchen**, Vorschau mit **Installieren** oder **Verwerfen**, **Lokal importieren** (ZIP über die Dateiauswahl), **Vorherige Version wiederherstellen**, **Mitgelieferte Daten verwenden**. Alles nur auf Knopfdruck, ohne Hintergrunddienst.
- **Prüfung vor der Installation.** Größe, SHA-256, Manifest und Schema, App-Kompatibilität, vollständige Dateiliste mit Prüfsummen, Lizenzdateien, zulässige Pfade (kein Path Traversal), Grenzen für Einträge und entpackte Bytes (ZIP-Bomben), beschädigte und abgeschnittene Archive. Danach der vollständige Import mit JSON, eindeutigen IDs, Beziehungen, Koordinaten und Übersetzungsmanifest. Die Vorschau zählt neue, geänderte und entfernte Einträge je Gruppe nach stabilen IDs, ohne Titel und damit ohne Spoiler.
- **Installation und Rollback.** Prüfordner → Paketordner → atomar ersetzte `state.json`. Ein Abbruch an jeder Stelle hinterlässt den alten oder den neuen Stand, Reste entfernt der nächste Start. Die vorherige Version bleibt wiederherstellbar. `users.db` (Profile, Fortschritt, Favoriten, Besitz, Marker, Notizen, Verlauf, Position, Spoiler-Einstellung) und Kartenpakete werden nie berührt.
- **Startregeln.** Ein installiertes Paket gilt, solange es kompatibel und nicht älter als die APK-Daten ist, auch nach Neustart und APK-Update. Eine APK mit neueren mitgelieferten Daten hat Vorrang, das ältere Paket bleibt wiederherstellbar. Inkompatible Pakete werden nicht installiert. Lässt sich ein installiertes Paket nicht laden, nutzt die App die mitgelieferten Daten und zeigt einen Hinweis.
- **Netzwerk.** INTERNET-Berechtigung nur für die beiden Update-Schaltflächen. HTTPS-Pflicht, Klartext gesperrt, nur `raw.githubusercontent.com`, keine Weiterleitungen, Timeouts 15/20 s, verständliche Meldung ohne Netz. Beim Start keine Verbindung, keine Analyse, keine Übertragung persönlicher Daten. Die SHA-256-Prüfsumme ist keine Herausgeber-Authentifizierung (dokumentiert).
- **Werkzeuge.** `tools/build_pack.py` validiert die Daten, erhöht packVersion nur bei Änderungen, baut ein reproduzierbares ZIP und schreibt Manifest, Prüfsumme und Änderungszahlen gegenüber dem Vorgängerpaket. `--check` prüft nur. `tools/check_sources.py` vergleicht die Quellrevisionen. `tools/translations.py` meldet neue Quelltexte als fehlend und entfallene als veraltet (`--prune`), statt abzubrechen.
- **Datenquellen.** Alle vier Quellen am 17.12.2026 unverändert (Open Map `0f16daf`, Shipmind `6afa7a5`, Atlas 8/8 Dateien, Databank 59 Missionen). Der Datenbestand und die 441/441 Übersetzungen bleiben unverändert, keine neuen Abhängigkeiten, Belohnungen, Orte, Safe-Codes oder Cheat-Eingaben.
- **Stabilität.** Die Detailansicht sucht ihren Eintrag über eine gemerkte ID-Tabelle statt bei jeder Neuzeichnung linear über rund 11.000 Zeilen. Die Datenversion enthält die Prüfsumme von `pack.json`, so löst jede Dateiänderung einen Neuimport aus (vorher nicht bei Projektionsänderungen ohne neuen Quell-Commit). `.gitattributes` erzwingt LF für `data/`, damit Prüfsummen in jedem Checkout stimmen. Wählt man in der Sicherung ein Datenpaket oder im Datenimport eine Sicherung, erklärt eine eindeutige Meldung den Unterschied.

## Geprüfte Schwerpunkte ohne Änderung

Kaltstart, Suche, Cluster und Profilwechsel wie in 0.5: `game.db` wird nur bei geänderter Datenversion neu importiert, Suche und Nearby laufen auf dem gemerkten Index, Nearby außerhalb des UI-Threads (Test mit 12.000 Punkten). Ohne Gerätemessung gab es dort keinen belegten Engpass, deshalb keine weiteren Optimierungen.

## Stand

- `users.db` Version 3 unverändert, `game.db` Schema 1 unverändert. Die Datenversion ändert sich einmal (Prüfsumme von `pack.json`), dadurch beim ersten Start von 0.6 ein Neuimport.
- Unveränderte Kernfunktionen: Home, Karte mit PMTiles und Grid, Entdecken, Story, Missionshilfe, Cheats, 100 %, Marker, Verlauf, Sicherung.

## Prüfung

Ergebnis 17.12.2026: `gradlew.bat testDebugUnitTest assembleDebug lintDebug --continue` erfolgreich. **41 Tests bestanden** (DatabaseTest 4, GridTest 2, GuideTest 5, MapPackagesTest 2, NavigationTest 11, PackTest 10, PersonalTest 5, StarterTest 2). Lint ohne Fehler, 1 Warnung (Speicherplatzabfrage beim Kartenimport, wie bisher). `python -I tools/build_pack.py --check` aktuell, `python -I tools/translations.py` 441/441 und 0 veraltet, `python -I tools/check_sources.py` ohne neue Quellstände.

- PackTest: mitgeliefertes `pack.json` passt zu `data/` und deckt genau die gelesenen Dateien ab. Das veröffentlichte Paket und `latest.json` sind gültig (Größe, SHA-256, Import). Manifestfehler werden abgelehnt (HTTP, fremder Host, Größe, Prüfsumme, Schema, Format, Lizenz) ebenso wie inkompatible App- und Datenversionen. Abgelehnt werden beschädigte, abgeschnittene und fremde Dateien (auch eine JSON-Sicherung), fehlende, zusätzliche und falsch gehashte Dateien, falsche Reihenfolge, unzulässige Pfade (`..`, absolut, Backslash, Verzeichnis, `.so`), eine 17-MB-ZIP-Bombe, zu viele Einträge, defektes JSON, doppelte IDs, Koordinaten außerhalb, ungültige Kapitelbeziehung und eine nicht passende Übersetzung. Ein abgelehntes Paket hinterlässt nichts.
- Installation, zweite Installation, Rollback, mitgelieferte Daten, Neustart mit erhaltenem neueren Paket, APK mit neueren und älteren mitgelieferten Daten, Paket mit fremdem Datenschema. Unterbrechungen nach dem Entpacken, nach dem Verschieben, während des Downloads und bei defekter Zustandsdatei. Download unvollständig, zu groß, falsche Prüfsumme, Abbruch ohne Reste, Meldungen ohne Netz und bei Zeitüberschreitung.
- Update mit geändertem Fundort: Vorschau „Fundorte: 1 geändert“ ohne Titel. Nach Installation und Rollback sind Profile, Fortschritt, Markierungen, Marker und Verlauf identisch. Eine Sicherung nach dem Update ist gültig, ein ZIP als Sicherung wird abgelehnt.
- NavigationTest: Datenupdates zeigen Paket 1, „Mitgeliefert“ und „noch nie“ geprüft, ohne Verbindungsaufbau.

APK geprüft: Paket `at.mgta.companion`, versionCode 7, versionName 0.6, `pack.json` und Übersetzungen in den Assets, keine PMTiles. Berechtigungen: INTERNET (neu, nur Datenupdates), Netzwerkstatus durch MapLibre. Signatur SHA-256 `0785f95220af6e3f2f54636c57d9d142a44e33f19e0eb2fd94e1b61813f346d4`, gleich 0.5.

## Gerät

Bei der Prüfung war kein Smartphone per ADB verbunden (`adb devices` leer). Das Update 0.5 → 0.6 auf dem Gerät, die Kontrolle des Spielstands, Online-Prüfung und Rollback auf dem Gerät, Karte, Smart Nearby, Marker, Flugmodus-Kaltstart und Sicherung auf dem Gerät sind deshalb nicht durchgeführt. Vor dem Update die App-Daten wie in 0.5 per ADB sichern.

## Nicht geprüft

Gerätetests (siehe oben). Ein echter Download mit Installation auf dem Gerät ist erst mit einem neueren Paket 2 möglich, bis dahin meldet die Prüfung „aktuell“. Ein echter Netzabbruch während eines laufenden Downloads ist nur mit simuliertem Datenstrom getestet. Keine Herausgeber-Signatur der Pakete. Ob MapLibre mit der Internetberechtigung beim Kartenaufbau Verbindungen öffnet, ist nicht gemessen: der Stil enthält nur die lokale PMTiles-Datei, ohne Glyphen, Sprites oder Online-Quellen. Die Übersetzungen sind KI-gestützt und nicht im Spiel geprüft, die Community-Angaben ebenfalls nicht.

## Nächster Schritt

Gerätetest von 0.6 (Update, Spielstand, „Nach Updates suchen“, Flugmodus, Rollback, Karte). Danach Phase 7 (UX/UI-Redesign) als eigener Auftrag.
