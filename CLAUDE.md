# Claude Code – Projektanweisungen

@AGENTS.md

## Gemeinsame Arbeitsgrundlage

AGENTS.md ist die verbindliche, gemeinsame Quelle der Entwicklungsregeln für Claude Code und Codex. Vor Änderungen PROJECT.md, ROADMAP.md, STATUS.md, README.md, relevante docs/ und Datenmanifeste lesen. Der aktuelle Repository-Stand hat Vorrang vor früheren Chat-Angaben.

Der in AGENTS.md genannte lokale Codex-Skill ist werkzeugspezifisch. Falls er in Claude Code nicht verfügbar ist, die übrigen Regeln direkt befolgen; keine Installation oder Übertragung des Skills voraussetzen.

Vor Beginn Git-Status prüfen und den vorgesehenen Branch synchronisieren, sofern keine lokalen Konflikte bestehen. Nur den ausdrücklich beauftragten Entwicklungsschritt umsetzen. Bestehende Architektur, stabile IDs, Nutzerdaten und lokale Karten erhalten. Keine parallelen Änderungen anderer Werkzeuge überschreiben.

Die Abschlussregeln aus AGENTS.md gelten unverändert: Tests und Build, aktuelle Dokumentation, Git-Diff-Prüfung, Commit, Push und Verifikation des Remote-Commits. Tatsächliche Ergebnisse und offene Blocker melden.

## Verbindliche APK-Bereitstellung

- Jede fertig gebaute App-Version zusätzlich als GitHub-Release-Asset zum Tag `v<versionName>` am zugehörigen Build-Commit bereitstellen. Testversionen und Release Candidates als Pre-Release kennzeichnen. Die Freigabe stabiler Versionen bleibt dem Nutzer vorbehalten.
- Die geprüfte APK unverändert als `M-GTA-VI-Companion-<versionName>.apk` hochladen. Paket-ID, Version und bestehende Signatur gemäß `docs/SIGNING.md` prüfen. Keine APK ins Git-Repository aufnehmen und bestehende Tags oder Assets nicht überschreiben.
- Den direkten Download ohne Anmeldung prüfen, SHA-256 mit dem lokalen Build vergleichen und den direkten APK-Link in der Abschlussmeldung ausgeben. Bei Fehlern den tatsächlichen Bereitstellungsstand melden.
