# Sicherheit

## Melden von Sicherheitsproblemen

Bitte Sicherheitslücken nicht öffentlich als Issue melden. Nutze stattdessen die
GitHub-Funktion **Security → Report a vulnerability** (private Vulnerability Reporting) oder
kontaktiere den Maintainer direkt. Bitte beschreibe:

- betroffene Version
- Reproduktionsschritte
- erwartetes und tatsächliches Verhalten
- mögliche Auswirkungen

Es gibt kein Bug-Bounty-Programm. Bemühungen um verantwortungsvolle Offenlegung werden
ausdrücklich begrüßt.

## Sicherheitsmodell der App

- Keine `INTERNET`-Berechtigung: Die App kann keine Standort- oder Nutzungsdaten übertragen.
- Keine Konten, keine Werbung, keine Analyse-SDKs.
- Mock-Location wird nur nach ausdrücklicher Benutzeraktion gestartet.
- Der Foreground Service ist `exported="false"`; andere Apps können ihn nicht starten.
- Die App umgeht keine Android- oder Samsung-Energiespargrenzen.
- Beim Beenden/Pausieren wird der Test-Provider entfernt.
- Die App ist für Tests und Entwicklung gedacht und darf nicht zur Täuschung Dritter
  verwendet werden.

## Sicherheit der Build- und Release-Pipeline

- Signing-Keystores und Passwörter sind per `.gitignore` ausgeschlossen.
- GitHub Actions Secrets werden ausschließlich zur Build-Zeit in temporäre Dateien
  geschrieben und am Job-Ende gelöscht.
- Keine Ausgabe von Secrets oder privaten Schlüsseln in Logs.
- Alle externen Actions sind auf Commit-SHAs gepinnt.
- Minimale Workflow-Berechtigungen: `contents: read` als Standard, Schreibrechte nur im
  Publish-Job.
- Der Release-Workflow verwendet kein `pull_request_target`.
- Release-Gates: Unit-Tests, Lint, Signaturprüfung, Metadatenprüfung, SHA-256-Prüfung und
  Installation auf einem Android-15-Emulator.
- Der Gradle Wrapper ist über `distributionSha256Sum` und eine in der CI geprüfte
  Wrapper-JAR-Summe verifiziert.
- Dependabot überwacht Gradle- und GitHub-Actions-Abhängigkeiten.

## Umgang mit dem Signing-Key

- Keystore außerhalb des Repositories aufbewahren (z. B. Passwortmanager, verschlüsseltes
  Backup).
- Vier separate GitHub-Secrets für Base64-Keystore, Keystore-Passwort, Alias und
  Key-Passwort verwenden.
- Bei Verdacht auf Kompromittierung: Keystore rotieren, Secrets aktualisieren und
  dokumentieren, dass bestehende Installationen nicht per Update migriert werden können.
- Alte Releases nicht nachträglich mit einem neuen Key überschreiben.

## Unterstuetzte Versionen

Sicherheitsupdates werden für die jeweils letzte veröffentlichte Version bereitgestellt.
Ältere Versionen sollten auf die neueste Version aktualisiert werden.
