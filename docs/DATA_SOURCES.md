# GTA VI — Datenquellen und Lizenzen

Recherche: 2026-12-17. Diese Liste ist **keine Freigabe zur Übernahme** aller Daten.

## Bestätigter Veröffentlichungsstand
- Rockstar Games meldet GTA VI seit **19.11.2026** als erhältlich für PS5 und Xbox Series X|S: https://www.rockstargames.com/newswire/article/39akk424a9oo53/grand-theft-auto-vi-now-available

## Kartenquelle — bevorzugter Prüfkandidat
**Open GTA 6 Map** — https://github.com/fbritoferreira/gta6
- README nennt Karten-/Ortsdaten, Kategorien, Pins, Tag/Nacht-Kacheln, Offline- und Mobile-Exports, JSON.
- Beispiel: https://fbritoferreira.github.io/gta6/data/locations.json
- Mobile-Anleitung: https://github.com/fbritoferreira/gta6/blob/main/docs/mobile.md
- Mobile-Versionsmanifest: https://fbritoferreira.github.io/gta6/mobile/version.json
- Das README gibt **CC BY 4.0** für das Projekt an und fordert Attribution inkl. Projektlink, Lizenzlink und Änderungshinweis.
- Vorsicht: Rockstar-/Take-Two-Rechte an Spielgrafik/Screenshots separat. Genaues Material, Redistributability, Offline-Bundling und Attribution pro Asset vor Nutzung prüfen.
- Kartenkoordinaten im Projekt: x/y in 1024er Basissystem; Spielkoordinaten-Umrechnung im README dokumentiert. Nicht mit fremden Koordinatensystemen vermischen.
- Status: dokumentierte Schnittstellen und Lizenzhinweise gefunden; Datei-Inhalte, Format und reale Vollständigkeit noch nicht technisch geprüft.

## API-Kandidaten für Inhalte
1. https://vice-city.app/developers — bezeichnet JSON-API für Missionen, Orte, Immobilien, Waffen, Fahrzeuge, Geheimnisse, Codes und Sammlerstücke. Nutzungsrechte, Auth, Rate-Limits, Felder, Bulk-/Offline-Verwendung noch zu prüfen.
2. https://gta6databank.com/developers — beschreibt API-Endpunkte, unter anderem Completion. Attribution und unterschiedliche Quellenrechte prüfen; keine pauschale Übernahme.
3. https://gta6help.com/map/data/ — bietet laut Beschreibung JSON/CSV-Koordinaten und Verifikationsstufen. Lizenz kann Drittanbieterrechte einschränken.
4. https://www.fullsweepmap.com/developers/ — API mit Map-Koordinaten in Pixeln; Karten-Basismaterial nach eigenen Angaben nicht selbst lizenzierbar.
5. https://map.gtadb.org — Community-Kartenmaterial, Lizenzbedingungen und tatsächliche konkrete Asset-Rechte separat prüfen.

## Regeln für Quellenübernahme
- Pro Quelle: Lizenztext, Änderungsversion, Attribution, API-Limits, Caching, Bundling, Aktualisierung und Löschpflichten dokumentieren.
- Pro Datensatz: source_id, source_url, imported_at, verified_at, confidence, license_tag und stabile externe ID soweit verfügbar.
- Lizenztypen und Rechte von Text, Koordinaten, Fotos, Spielkarten und Marken getrennt prüfen.
- Keine freie Nutzung aus technischer Abrufbarkeit ableiten.
- Behauptungen über Missionsbedingungen nur mit Quellennachweis; fehlende Werte als unbekannt kennzeichnen.
- Bei Konflikten Quellen nebeneinander dokumentieren und kuratieren, nicht stillschweigend mischen.

## Phase-0-Verifikationscheck
- [ ] Lizenz des konkret verwendeten Karten-Basismaterials prüfen.
- [ ] Versionsmanifest und mindestens einen echten JSON-Datensatz abrufen, Feldschema testen.
- [ ] Mission-/Waffen-/Fahrzeug-/Garagendatensätze auf Geokoordinaten und Abdeckung prüfen.
- [ ] Verfügbarkeit in deutscher Sprache prüfen.
- [ ] Offline-Packgröße und erlaubte Weitergabe testen.
- [ ] Attribution in der App sichtbar platzieren.
