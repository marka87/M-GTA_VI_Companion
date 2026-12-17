# M-GTA VI Companion

Unabhängiger Android-Spielbegleiter für GTA VI (APK). Version 0.2 läuft lokal ab Android 8.0. Der aktuelle Umfang steht in [STATUS.md](STATUS.md).

## Debug-Build unter Windows

JDK 21, Android SDK 36 und Build Tools 35.0.0 verwenden. Den SDK-Pfad per ANDROID_HOME oder sdk.dir in local.properties setzen. Beim ersten Build werden Abhängigkeiten heruntergeladen.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

Die signierte APK liegt unter `app/build/outputs/apk/debug/app-debug.apk`. Für die Installation auf einem angeschlossenen Testgerät mit aktiviertem USB-Debugging dient `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

## Bedienung

- Unter **Entdecken** nach Name, Typ oder Gebiet suchen und die Kategorie wählen. Die Karte übernimmt die Filter. **Gesamt** setzt sie zurück.
- Die waagerechte Filterleiste gruppiert Fundorte. Zahlen zeigen Gruppen. Antippen öffnet die Liste, mit zwei Fingern zoomen. Langes Drücken setzt oder verschiebt die Position. Koordinaten antippen zum Zentrieren, **Nähe** für die relative Sortierung.
- **Story & Spoiler anzeigen** schaltet die Storydaten auch für die Suche frei. Für **Spielstand übernehmen** die aktuelle Hauptmission wählen, zutreffende Vorgänger markieren und bestätigen. Bisher aktive Hauptmissionen wechseln auf offen, wenn sie nicht zum Abschließen ausgewählt wurden. Jede Mission lässt sich einzeln korrigieren. Unter **Mein Spiel** sind Profile und Lizenzen verfügbar.

## Entwicklungsstand

[PROJECT.md](PROJECT.md) · [ROADMAP.md](ROADMAP.md) · [STATUS.md](STATUS.md) · [AGENTS.md](AGENTS.md)

## Starterdaten

[data/README.md](data/README.md) beschreibt die importierbaren, quellengebundenen Datensätze. [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md) dokumentiert Lizenzen, ausgewählte Provider und offene Prüfungen.

Kein offizielles Rockstar-Produkt. Marken und Spielmaterial gehören ihren Rechteinhabern. Es werden keine Original-Spielgrafiken, Screenshots oder Spielarchive mitgeliefert.
