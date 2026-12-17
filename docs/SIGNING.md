# APK-Signatur

Android installiert ein Update nur, wenn die neue APK mit demselben Schlüssel signiert ist wie die installierte App. Ein Signaturkonflikt blockiert die Update-Installation. Eine Deinstallation kann die lokalen Spielstände löschen. Deshalb wird jede Test-APK mit einem festen Schlüssel signiert.

## Aktueller Testschlüssel

- Verbindliches Testzertifikat seit dem bestätigten Update von 0.7 auf 0.7.1, SHA-256 `77168c282939d629f59b2d54a88ada0fac5f72d2a6df757f8b3dbd8f5ce6d896`.
- Eine Kopie des vorhandenen Schlüssels liegt außerhalb des Projekts unter `%USERPROFILE%\.mgta-signing\mgta-test.keystore`.
- Nur für Testversionen. Eine Release-Signatur mit eigenem Schlüssel folgt mit dem Release und braucht eine bewusste, dokumentierte Umstellung, weil installierte Testversionen danach nicht mehr aktualisiert werden können.

## Konfiguration für Codex und Claude Code

`app/build.gradle` liest die Signaturdaten aus Umgebungsvariablen oder aus `local.properties` (nicht in Git):

| Umgebungsvariable | local.properties |
|---|---|
| `MGTA_STORE_FILE` | `mgta.storeFile` |
| `MGTA_STORE_PASSWORD` | `mgta.storePassword` |
| `MGTA_KEY_ALIAS` | `mgta.keyAlias` |
| `MGTA_KEY_PASSWORD` | `mgta.keyPassword` |

Seit 0.7.1 bricht `verifyUpdateKey` vor dem Packen der Debug-APK bei fehlender Konfiguration oder falschem Zertifikat ab. Kein automatischer Ersatzschlüssel. Vorab mit `.\gradlew.bat :app:verifyUpdateKey` prüfen. Umgebungsvariablen haben Vorrang. Tests und Lint laufen ohne Schlüssel.

Der frühere Testschlüssel mit Fingerprint `0785f952…46d4` ist mit dieser Update-Linie inkompatibel. Vor der Installation auf anderen Geräten das Zertifikat vergleichen.

Auf einem anderen Rechner den Keystore sicher kopieren (nicht über Git, E-Mail oder Cloud-Ordner ohne Verschlüsselung) und die vier Werte setzen. Keystore-Dateien (`*.jks`, `*.keystore`) und `local.properties` sind in `.gitignore` ausgeschlossen.

## Prüfung nach jedem Build

```powershell
& "$env:ANDROID_HOME\build-tools\35.0.0\apksigner.bat" verify --print-certs app\build\outputs\apk\debug\app-debug.apk
```

Erwartet: `Signer #1 certificate SHA-256 digest: 77168c282939d629f59b2d54a88ada0fac5f72d2a6df757f8b3dbd8f5ce6d896`. Bei abweichendem Wert die APK nicht installieren.

## Wenn ein Update wegen der Signatur scheitert

Die installierte App nicht deinstallieren. Entweder mit dem passenden Schlüssel neu bauen oder zuerst unter **Mein Spiel → Einstellungen → Sicherung → Exportieren** eine JSON-Sicherung anlegen (ab 0.5), dann neu installieren und wiederherstellen. Kartenpakete danach erneut importieren.

## Schlüsselverwaltung ab 0.9.0

Den bestehenden Testschlüssel außerhalb des Repositorys verschlüsselt auf einem separaten Datenträger sichern. Zugangsdaten getrennt verwahren. Wiederherstellung an einer Kopie durch Zertifikatsvergleich und Testbuild prüfen. Eine externe Sicherung wurde in Phase 8 nicht durchgeführt. Bei Verlust keinen Ersatzschlüssel generieren.

Vor öffentlicher Verteilung Produktionsschlüssel und Aufbewahrung gesondert festlegen. Bei neuer Signatur ohne kompatible Signaturlinie scheitert das reguläre Update. Vor einem Wechsel Export und Wiederherstellung mit Testdaten prüfen und Kartenpakete separat aufbewahren. Keine Umstellung ohne ausdrückliche Freigabe.
