# Vice City · Designsystem 0.7

## Palette
Design.kt definiert Hintergrund #11101B, Fläche #201C2D, erhöhte Fläche #30263C, Koralle #FF6B78, Sunset Pink #F34F9B, Text #FFF2DF, Sekundärtext #B9B2C5 und Linien #3D3549.

| Kategorie | Farbe |
|---|---|
| Story | #FFD166 |
| Fahrzeuge | #56C7F5 |
| Waffen | #FF6574 |
| Immobilien und Garagen | #FFA65C |
| Safes und Geld | #77D98B |
| Sammelobjekte | #F472B6 |
| Geheimnisse | #B78AFF |
| Aktivitäten | #45D9C8 |
| Dienste und Einstellungen | #A1A1B5 |

Kategorie über Symbol und Farbe erhalten. Persönlichen Status getrennt anzeigen. Grün mit Haken für erledigt oder gefunden, Koralle mit Pfeil für aktiv, Raute für verfügbar, Schloss für gesperrt, Fragezeichen für unbekannt. Fehler mit Text und Rot #FF5965.

## Aufbau und Komponenten
- Sunset zeichnet Sonne, Küste, Skyline und Palmen hinter geneigten, kräftigen Titeln. Hero bündelt Profil, aktive Mission oder Fortschritt. Lange Texte auf ruhigen Flächen.
- Categories verteilt Kacheln abhängig von Breite und Schriftmaß auf eine bis vier Spalten. Tile ist die kompakte Listenzeile. Section, Heading, Field und Expandable strukturieren Details und Quellen.
- ProgressBlock und Meter zeigen getrennte Ringe und Balken mit Zählern. Kein errechneter Gesamtabschluss. Home zeigt höchstens drei Nearby-Treffer und drei Verlaufseinträge.
- Material-3-Aktionen, Chips, Dialoge und Karten-Sheet verwenden das gemeinsame dunkle Theme. Die Karte behält die Projektion und nutzt die importierten Ebenen oder das neutrale Grid.

## Herkunft und Grenzen
Eigene Compose-Zeichenpfade und Verläufe in Design.kt und Sunset.kt. Keine fremden Grafik- oder Schriftdateien eingebettet. Android stellt die Systemschrift bereit. Bestehende Compose-Material-Symbole über AndroidX (Apache 2.0). Keine Bilddownloads.

Vier Entwürfe für Karte, Entdecken, Story und Mein Spiel dienten als Stilvorlage. Home folgt der Beschreibung. Die Illustrationen sind stilisierte Vektoren. Gerätesichtprüfung, PMTiles-Darstellung, extreme Schriftgrößen und tatsächliche Touchflächen bleiben zu prüfen.
