# UI-Konzept

Gestaltung gemäß [DESIGN.md](DESIGN.md).

## Navigation
1. **Home:** globale Suche, eigene Position, aktuelle Mission, zuletzt angesehen, Schnellzugriff.
2. **Karte:** Vollbild, manuelle Position per Long-Press, Marker/Kategorien, Filter, Detail-Bottom-Sheet und Zielmarkierung.
3. **Entdecken:** Kategorien Fahrzeuge, Waffen, Garagen/Immobilien, Geld/Safes, Geheimnisse, Sammelobjekte, Geschäfte, Aktivitäten, Cheats; Such- und Sortieransichten.
4. **Story:** Missionsliste, aktive Mission, Statuswechsel, gestaffelte Hinweise, Spoilerstufen.
5. **Mein Spiel:** Favoriten, Besitz/Funde, Profile, Marker und Verlauf. Einstellungen bündeln Karten, Sicherung, Updates, Spoiler und Quellen.

## Kern-Workflows
- `kostenlose Garage` suchen → Eigenschaften filtern → Detail öffnen → Auf Karte anzeigen; bei ungesicherten Bedingungen Warnung.
- `Waffe` suchen → Erwerbsarten/Fundorte → verfügbaren Marker anzeigen → gefunden markieren.
- Aktuelle Mission auswählen → Status aktiv → kleiner Hinweis → konkreter Hinweis → Komplettlösung erst nach bewusstem Klick.
- Kartenposition lang drücken → lokales Nearby-Ranking → Kategorien oder nicht abgeschlossene Fundorte anzeigen.
- Kategorien auch ohne gewählte Story-Mission frei durchstöbern.

## Visuelle Leitlinien
Eigenständiger Dark Mode, klare Typografie und Kontraste, wenig UI-Chrom, keine offiziellen GTA-Logos/geschützten Artworks als eigenes Branding, große Touch-Ziele, responsives Layout; Deutsch zuerst, Englisch nach Bedarf.

## Designprinzipien
- Suche überall schnell erreichbar.
- Nicht belegte Preise, Orte und Verfügbarkeit als unbekannt anzeigen.
- Keine Spoiler ohne Zustimmung.
- Erste Kerninteraktion auch offline möglich.
- Klare Attribution für eingebundene Daten und Bildquellen.
