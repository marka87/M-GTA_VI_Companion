# M-GTA VI Companion

Inoffizieller, unabhängiger Android-Spielbegleiter für GTA VI. Keine Verbindung zu Rockstar Games oder Take-Two. Der [Prüfstand 0.9.1](docs/RELEASE_CHECKLIST.md) läuft lokal ab Android 8.0 und braucht kein Internet. Nur die Datenupdates nutzen es auf Knopfdruck. Der aktuelle Umfang steht in [STATUS.md](STATUS.md).
**Erwerb & Status** in Entdecken, Kartenfilter und Smart Nearby speichert die Auswahl je Ansicht. Mehrere Arten gelten alternativ. Verfügbarkeit und persönliche Markierung müssen zusätzlich passen. Fund / Spawn sagt nichts über Kosten oder dauerhaften Besitz aus. Die [Datenabdeckung](docs/DATA_SOURCES.md) erklärt leere Filterergebnisse.


[Designsystem](docs/DESIGN.md) · VersionCode 11. Vor einer Update-Installation das Zertifikat mit dem bisherigen Build vergleichen. Das direkte Update von 0.7 auf 0.7.1 wurde auf dem Testgerät bestätigt.

## Debug-Build unter Windows

JDK 21, Android SDK 36 und Build Tools 35.0.0 verwenden. Den SDK-Pfad per ANDROID_HOME oder sdk.dir in local.properties setzen. Beim ersten Build werden Abhängigkeiten heruntergeladen.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

Der Build benötigt den [festen Testschlüssel](docs/SIGNING.md). Ohne diesen Schlüssel sind Tests und Lint separat möglich. Eine bestehende APK im Ausgabeordner kann von einem früheren Build stammen.

Nach erfolgreichem Build liegt die signierte APK unter `app/build/outputs/apk/debug/app-debug.apk`. Für Updates ohne Datenverlust muss sie mit dem festen Testschlüssel signiert sein, siehe [docs/SIGNING.md](docs/SIGNING.md). Für die Installation auf einem angeschlossenen Testgerät mit aktiviertem USB-Debugging dient `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

## Bedienung

- **Home** zeigt Profil, Story-Fortschritt, aktuelle Mission, Inhalte in der Nähe, Sammlungen und zuletzt Angesehenes. **Alle anzeigen** öffnet Smart Nearby mit Kategorien, Favoriten, eigenen Markern und relativem Abstand. Die Position wird nur manuell auf der Karte gesetzt.
- Die **Karte** merkt sich Filter, Ansicht und Ebene. Für die Spielerposition oder eigene Marker die Karte gedrückt halten und eine Aktion wählen. **Spielerposition setzen** oder **Eigenen Marker erstellen**. Marker antippen zum Bearbeiten, Verschieben oder Löschen. Unter **Mein Spiel** liegen Marker, Verlauf, Cheats und Abschlusskriterien. **Mein Spiel → Einstellungen** enthält die **Sicherung** ([docs/BACKUP.md](docs/BACKUP.md)) und die installierte Datenversion mit **Datenupdates**: **Nach Updates suchen**, **Update herunterladen**, Vorschau, **Installieren**, **Lokal importieren** (ZIP-Datenpaket), **Vorherige Version wiederherstellen** und **Mitgelieferte Daten verwenden** ([docs/DATA_UPDATES.md](docs/DATA_UPDATES.md)).

- Unter **Entdecken** eine Kategorie und einen Typ wählen oder global suchen. Katalog und Fundorte sind getrennt. Treffer nach Name und je nach Daten nach Preis oder Nähe sortieren. Neue Suchfilter übernimmt die Karte. In den Details öffnet **Daten & Quellen anzeigen** die Grid-Koordinaten und Quellenangaben.
- **Gesamtansicht** passt den Ausschnitt an die gefilterten Fundorte an. Unter **Filter** zeigt **Alle** sämtliche Kategorien. Mehrere Kategorien sind kombinierbar. **Keine** leert die Auswahl, **Nur offene** verbirgt gefundene und abgeschlossene Orte. Gruppen antippen zum Vergrößern, Einzelmarker oder Gruppen am Zoomlimit für die Liste antippen. Mit zwei Fingern zoomen. Langes Drücken setzt oder verschiebt die Position. Koordinaten antippen zum Zentrieren, **Nähe** für die relative Sortierung.
- **Story & Spoiler anzeigen** schaltet die Storydaten auch für die Suche frei. Für **Spielstand übernehmen** die aktuelle Hauptmission wählen, frühere Hauptmissionen gesammelt oder einzeln auswählen, Ausnahmen abwählen und die Anzahl vor der Bestätigung prüfen. Beim Aktivieren oder Abschließen einer Hauptmission mit offenen Vorgängern erscheint dieselbe Auswahl. Kapitel oder frühere Missionen des aktuellen Kapitels markieren und einzelne Ausnahmen abwählen. Ohne Auswahl ändert die Bestätigung nur den Zielstatus und gegebenenfalls die bisher aktive Mission. Nur bei Aktivierung wechseln bisher aktive Hauptmissionen auf offen, wenn sie nicht zum Abschließen ausgewählt wurden. Jede Mission lässt sich einzeln korrigieren. Unter **Mein Spiel** sind Profile und Lizenzen verfügbar.
- Missionsdetails zeigen Kapitel, Auftraggeber, belegte Voraussetzungen und den daraus berechneten Status. Die **Missionshilfe** öffnet Stufe für Stufe einen kleinen Hinweis, konkrete Hilfe sowie Belohnungen und Freischaltungen, soweit Daten vorliegen. Aus „Auf Karte zeigen" führt **Zurück** wieder zur Detailansicht. Bei freigegebener Story enthält **Mein Spiel → Spielinformationen** die Cheats mit aufdeckbaren gemeldeten Eingaben und die 100-%-Kriterien zum manuellen Bestätigen.

## Day und Night offline importieren

1. Die APK als Update installieren. Die bisherige App für den Erhalt der Spielstände installiert lassen.
2. Nutzungsrechte vorab klären. Der Import erteilt keine Erlaubnis für fremde Spielgrafiken. Technische Referenzen für eigene Downloads auf dem Smartphone sind [leonida-day.pmtiles](https://github.com/fbritoferreira/gta6/releases/download/tiles/leonida-day.pmtiles) und [leonida-night.pmtiles](https://github.com/fbritoferreira/gta6/releases/download/tiles/leonida-night.pmtiles). Genug freien Speicher für eine zusätzliche lokale Kopie vorsehen.
3. **Mein Spiel → Einstellungen → Kartenverwaltung → Kartenpaket importieren** öffnen. Über die Android-Dateiauswahl die lokale Day-Datei wählen und bis zur Bestätigung in der Ansicht bleiben. Bei Bedarf **Import abbrechen** wählen.
4. Den Vorgang mit Night wiederholen. Der letzte erfolgreiche Import wird aktiv. Die installierten Kopien gelten für alle Profile. Über **Aktivieren** zwischen ihnen wechseln oder **Zum Koordinatengrid** wählen. Umbenennen und Löschen betreffen nur die interne Kopie.
5. Unter **Karte** im Flugmodus beide Pakete, Marker und Zoom prüfen. Bei Darstellungsfehlern zum Grid wechseln. Unterstützt wird das [Leonida-Rasterformat](docs/DATA_SOURCES.md), keine beliebigen PMTiles.

**Mein Spiel** enthält außerdem Favoriten, gefundene Orte, Besitz, Aktivitäten und Sammelfortschritt pro Profil. Die gemeldeten Fundorte der Katalogmodelle sind mögliche Treffer. Spielversion und tatsächliche Verfügbarkeit wurden nicht geprüft.

## Entwicklungsstand

[PROJECT.md](PROJECT.md) · [ROADMAP.md](ROADMAP.md) · [STATUS.md](STATUS.md) · [AGENTS.md](AGENTS.md)

## Starterdaten

[data/README.md](data/README.md) beschreibt die importierbaren, quellengebundenen Datensätze. Neue Datenpakete entstehen mit `python -I tools/build_pack.py`, siehe [docs/DATA_UPDATES.md](docs/DATA_UPDATES.md). [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md) dokumentiert Lizenzen, ausgewählte Provider und offene Prüfungen.

Kein offizielles Rockstar-Produkt. Marken und Spielmaterial gehören ihren Rechteinhabern. Es werden keine Original-Spielgrafiken, Screenshots oder Spielarchive mitgeliefert.
