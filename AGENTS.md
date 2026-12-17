# Arbeitsanweisungen für Codex

Lies vor Änderungen PROJECT.md, ROADMAP.md, STATUS.md und relevante docs/.

- Verwende den lokal installierten Skill [$app-development](C:\\Users\\littl\\.agents\\skills\\app-development\\SKILL.md), soweit in Codex verfügbar.
- Arbeite ausschließlich am explizit beauftragten Entwicklungsschritt, nicht an der kompletten Roadmap.
- Erhalte Architekturentscheidungen, dokumentiere begründete Abweichungen.
- Keine erfundenen GTA-VI-Inhalte, Missionsabläufe, Safe-Codes, Kartenkoordinaten, API-Antworten oder Lizenzzusagen.
- Fremddaten/Bildmaterial nur nach dokumentierter rechtlicher Prüfung einbinden. Demo-Inhalte unmissverständlich als Demo kennzeichnen.
- Bevorzuge Kotlin/Jetpack Compose, einfache wartbare Struktur, robuste lokale Persistenz und reproduzierbare Builds.
- Nutzerdaten und aktualisierbare Spieldaten separat halten; stabile IDs und Provenienz.
- Nach jeder Phase Tests/Build dokumentieren und STATUS.md, bei notwendigen Planänderungen auch PROJECT.md/ROADMAP.md aktualisieren.
- Keine automatische Verbindung zur laufenden Konsole, kein GPS zur Bestimmung der In-Game-Position.

- Lies data/README.md und die Datenmanifeste. Importiere die vorhandenen, quellengebundenen Starterdaten vor der Erstellung weiterer Demo-Inhalte. Keine automatisch freigegebenen externen Provider; Datenquellregeln einhalten. Fehlende Grafiken in Phase 1 durch neutrales Koordinatengrid ersetzen.

## Verbindlicher Abschluss jedes Entwicklungsauftrags

1. Relevante Tests und Build durchführen.
2. Projektdokumentation aktualisieren.
3. Git-Diff und Git-Status kontrollieren.
4. Zugangsdaten, private Schlüssel, lokale Konfigurationen, fremde Kartenpakete und unnötige Build-Artefakte vom Commit ausschließen.
5. Zusammengehörige Änderungen mit aussagekräftiger Nachricht committen.
6. Commit zum vorgesehenen GitHub-Branch pushen.
7. Push anhand des Remote-Commits überprüfen.
8. Commit-ID, Branch, Testergebnisse und Push-Status in der Abschlussmeldung nennen.

Kein Force-Push. Keine fremden oder ungesicherten lokalen Änderungen überschreiben. Bei Konflikten oder fehlgeschlagenem Push den tatsächlichen Zustand dokumentieren.
