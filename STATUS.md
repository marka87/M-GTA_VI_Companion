# Projektstatus · 17.12.2026

**Phase 5 · Debug-APK 0.5 (versionCode 6)** ab Android 8, Ziel-API 36. Installation als Update über 0.4 ohne Deinstallation, signiert mit dem festen Testschlüssel ([docs/SIGNING.md](docs/SIGNING.md)). Artefakt `app/build/outputs/apk/debug/app-debug.apk`. [Build und Kartenimport](README.md).

## Änderungen in 0.5

- **Home-Dashboard.** Kopf mit aktivem Profil, Profilwechsel, Kapitel der aktiven Hauptmission (nur bei freigegebener Story) und getrennten Balken für Haupt- und Nebenmissionen. Aktuelle Mission mit Status, Missionshilfe und Kartenort, sonst „Keine aktive Hauptmission“ mit **Mission auswählen**. Es wird nie automatisch eine Mission aktiviert. „In meiner Nähe“ mit je drei offenen Sammelobjekten, Fahrzeugen und Waffen, Safes und Aktivitäten sowie Favoriten und **Alle anzeigen**, ohne Position nur **Position setzen**. „Meine Sammlungen“ zeigt nur vorhandene Zähler, keine Mischsumme. Dazu zuletzt angesehene Einträge und, bei freigegebener Story, die Abschlusskriterien. Leere Bereiche bleiben kurz. Die großen Karten „Karte öffnen“ und „Alles durchsuchen“ entfallen (Navigation unten).
- **Smart Nearby.** Offline, Position nur manuell auf der Karte. Sortierung nach relativem Abstand im Grid mit Nähestufen (direkt, nah, mittel, weit), ohne Meter, Fahrzeiten oder Routen. Mehrfachauswahl der Kategorien, Erledigte ausblenden, Favoriten zuerst oder nur Favoriten, eigene Marker, gesperrte ausblenden. Ranking: Filter, dann optional Favoriten, dann Abstand. Für Fundorte sind keine Freischaltbedingungen belegt, sie bleiben „Verfügbarkeit unbekannt“ und werden durch „gesperrte ausblenden“ nicht entfernt. **Auf Karte zeigen** übergibt die nächsten 200 Treffer als Kartenfilter. Die Berechnung läuft außerhalb des UI-Threads (Test mit 12.000 Punkten). Auf der Karte markiert ein Ring den Bereich „nah“ um die Position.
- **Eigene Kartenmarker.** Gedrückt halten auf der Karte → **Spielerposition setzen** oder **Eigenen Marker erstellen**. Name, Notiz, Kategorie (Interessanter Ort, Fahrzeug, Waffe, Sammelobjekt, Geheimnis, Erinnerung, Sonstiges), Farbe, Koordinaten, Erstell- und Änderungsdatum, erledigt. Bearbeiten, verschieben, auf der Karte fokussieren, löschen mit Rückfrage. Eigene Form (Raute) und eigener Filter, getrennt von Community-Punkten. Gespeichert pro Profil in `users.db`, gezeichnet in der Compose-Ebene und damit auf Grid und PMTiles-Raster gleich.
- **Zuletzt angesehen.** Missionen, Fahrzeuge, Waffen, Immobilien, Orte, Cheats und weitere Details pro Profil, ohne Duplikate, neueste oben, höchstens 30. Einzeln entfernen oder ganz löschen. Story-Einträge sind bei aktivem Spoilerschutz in Verlauf und Home ausgeblendet. Der Spoilerschutz ist jetzt pro Profil gespeichert.
- **Deutsche Spielinformationen.** 441 von 441 übersetzbaren Quelltexten (Cheat-Wirkung und -Freischaltung, 100-%-Kriterien und Hinweise, Missionsziele, Databank-Ziele, -Orte und -Belohnungen, Shipmind-Hinweise, Erwerbswege von Fahrzeugen und Waffen, Sammelobjekt-Hinweise). Originale bleiben unverändert im Payload und sind unter **Daten & Quellen anzeigen → Originaltexte** sichtbar. Übersetzungen liegen getrennt in [data/translations/de.json](data/translations/de.json) mit Manifest, Prüfsumme und Lizenzhinweis. Englisch bleiben Eigennamen (Missionen, Fahrzeuge, Waffen, Cheats, Sammelreihen), 38 Kartenpunkte ohne deutschen Namen in der Quelle, Orts- und Innenraumnamen sowie Auftraggeber und Figuren.
- **Cheats.** Übersicht mit Zusammenfassung (61 Cheats · 19 mit gemeldeter Eingabe · 42 unvollständig), Suche, Filtern (alle, mit/ohne Eingabe, Favoriten, verfügbar, Kategorie), nach Kategorie gruppiert, allgemeine Hinweise eingeklappt. Details: Wirkung, Freischaltung (Story-Voraussetzung und einzelne Herausforderung getrennt, bestätigbar), persönlicher Status, Eingabe als Richtungssymbole mit lesbarem Text, PlayStation (L1 + R1) und Xbox (LB + RB), Hinweis „nicht unabhängig bestätigt“, Quellenabgleich. Freischaltlogik: Story nicht abgeschlossen = gesperrt; Story abgeschlossen und keine weitere Bedingung oder bestätigt = verfügbar; sonst teilweise. Keine erfundenen Folgen.
- **100 %.** Gruppiert (Story und Aufgaben, Erkundung und Aktivitäten, Entdeckungen) mit erfüllten Kriterien je Gruppe. Je Kriterium deutsches Ziel laut Quelle, Fortschrittsbalken nur für messbare Werte („Fundorte in der App als gefunden markiert“, „Hauptmissionen erledigt“) und separat „Erfüllt (bestätigt)“ oder „Nicht bestätigt“. Ein gefundener Ort gilt nie als abgeschlossene Aktivität. Gewichtung und Quellenangabe eingeklappt. Kein Gesamtprozentwert.
- **Detailansichten.** Gemeinsame Bausteine (Abschnitt, Feld, Status mit Symbol und Text, einklappbarer Bereich, Fortschrittsbalken). Lange Texte unter eigener Überschrift statt hinter Inline-Label. Grün für erledigt oder bestätigt, Orange für aktiv, neutral für unbekannt, Rosa nur für echte Einschränkungen. Kategorienfarben, Graphit-Orange-Design und die fünf Bereiche bleiben.
- **JSON-Sicherung.** Unter **Mein Spiel → Sicherung** Export und Wiederherstellung über die Dateiauswahl. Validierung vor jeder Änderung, Vorschau, automatische Sicherung des aktuellen Stands, eine Transaktion, keine stillen Löschungen. Details in [docs/BACKUP.md](docs/BACKUP.md).
- **Signatur.** Fester Testschlüssel über `local.properties` oder Umgebungsvariablen, Prüfung per `apksigner`. Siehe [docs/SIGNING.md](docs/SIGNING.md).
- **Datenversion.** **Mein Spiel → Installierte Spieldaten** zeigt Commit, Datum oder Prüfsumme jedes Pakets und die Übersetzungsabdeckung. Persönliche Einträge zu IDs, die in den installierten Spieldaten fehlen, werden gezählt und behalten.

## Datenupdates

Spieldaten kommen weiterhin nur aus den mitgelieferten, versionierten Paketen mit Manifest und SHA-256. Beim Start vergleicht die App die Datenversion (Commits und Prüfsummen aller Pakete, inklusive Übersetzungen). Bei Abweichung validiert sie alle Pakete und ersetzt `game.db` in einer Transaktion. Bei einem Fehler bleiben die alten Spieldaten. `users.db` wird dabei nie verändert. Entfallene oder geänderte IDs bleiben in den Nutzerdaten erhalten und erscheinen wieder, sobald ein Paket sie liefert. Kein automatischer Download, keine Internetberechtigung.

## Stand

- Entdecken, Story, Karte, Kartenverwaltung und Missionshilfe wie in 0.4.
- `users.db` Version 3: Migration 2 → 3 ergänzt `Profile.spoilers` (Standard aus), Tabellen `Pin` und `Visit`. Keine destruktive Migration. `game.db` Schema 1 unverändert, Datenversion geändert.

## Prüfung

Ergebnis 17.12.2026: `gradlew.bat testDebugUnitTest assembleDebug lintDebug --continue` erfolgreich. **31 Tests bestanden** (DatabaseTest 4, GridTest 2, GuideTest 5, MapPackagesTest 2, NavigationTest 11, PersonalTest 5, StarterTest 2). Lint ohne Fehler, 12 Warnungen (Versionshinweise, Speicherplatzabfrage) wie in 0.4.

- Neu: Übersetzungen mit erhaltenen Originalen und Mustern, Nearby-Sortierung, Filter, Nähestufen und unbekannte Verfügbarkeit (auch mit 12.000 Punkten), Verlauf mit Grenze 30, Duplikaten und Profiltrennung, Marker pro Profil, JSON-Export und -Wiederherstellung mit Rundlauf, abgelehnten defekten, fremden und neueren Sicherungen und vollständigem Rückfall bei Fehler, Migration 2 → 3 mit erhaltenen Daten, Dashboard ohne aktive Mission und ohne/mit Position, Marker anlegen auf der Karte, Smart Nearby mit Marker, Verlauf entfernen, Cheat-Eingabe mit Plattformwechsel und Originaltext, 100 % mit getrennter Fundort- und Abschlussanzeige.
- Angepasst: bestehende Oberflächentests an das neue Home, den Positionsdialog und deutsche Titel. Ein gefundener Fehler: gestapelte Dialoge (Positionsdialog → Marker-Editor) liefen in Robolectric in eine Mess-Endlosschleife. Der Marker-Editor ist deshalb ein eigenes Formular statt eines Dialogs.

APK geprüft: Paket `at.mgta.companion`, versionCode 6, versionName 0.5. Übersetzungsdateien in den Assets, keine PMTiles. Berechtigungen unverändert (nur Netzwerkstatus durch MapLibre). Signatur SHA-256 `0785f95220af6e3f2f54636c57d9d142a44e33f19e0eb2fd94e1b61813f346d4`, gleich dem Zertifikat der installierten 0.4.

## Gerät

17.12.2026, Samsung-Smartphone per ADB: App-Daten von 0.4 vor dem Update außerhalb des Repos gesichert (SHA-256 von `users.db` gleich zum Gerät). 0.5 mit `adb install -r` als Update über 0.4 installiert, ohne Deinstallation, Signatur akzeptiert. Nach dem Start: kein Absturz, `users.db` auf Version 3 migriert, integrity_check ok, 1 Profil, 36 erledigte Missionen erhalten, Tabellen `Pin` und `Visit` angelegt, Kartenpaket und Kartenauswahl unverändert vorhanden. Der Spoilerschutz steht nach der Migration für das Profil auf aus und muss einmal freigegeben werden.

## Nicht geprüft

Das Smartphone war während der Prüfung gesperrt, die Oberfläche wurde deshalb nicht bedient. Nicht geprüft: Darstellung des Dashboards auf dem Gerät, PMTiles-Karte mit Smart Nearby und Markern, Offline-Kaltstart im Flugmodus, JSON-Export und Wiederherstellung auf dem Gerät, TalkBack, Leistung auf dem Gerät. Die Übersetzungen sind KI-gestützt erstellt und nicht im Spiel geprüft. Die Richtigkeit der Community-Angaben ist nicht im Spiel geprüft.

## Nächster Schritt

Sichtprüfung von 0.5 auf dem Gerät (Dashboard, Karte mit Nearby und Markern, Sicherung, Flugmodus). Danach Online-Datenupdates, Abschluss-QA und Release-Signatur als eigene Aufträge.
