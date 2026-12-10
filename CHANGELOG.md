# Changelog

Alle nennenswerten Änderungen an MockLocationStudio. Das Format orientiert sich an
[Keep a Changelog](https://keepachangelog.com/de/1.1.0/), die Versionierung an
[Semantic Versioning](https://semver.org/lang/de/).

## [Unreleased]

## [1.0.1] - 2026-12-10

### Behoben

- MockLocationStudio erscheint jetzt im Systemdialog **Entwickleroptionen →
  Mock-Location-App auswählen**. Die App deklariert dafür die von Android
  gefilterte `ACCESS_MOCK_LOCATION`-Berechtigung; der eigentliche Zugriff bleibt
  weiterhin ausschließlich über die Benutzerauswahl im App-Op geschützt.

## [1.0.0] - 2026-12-10

### Hinzugefügt

- Mock-Location-Simulation über den Android-`LocationManager`-GPS-Test-Provider.
- Drei Demo-Routen (Berlin, München, Hamburg) und eine frei wählbare Startkoordinate.
- Einstellbares Tempo von 5 bis 50 km/h mit Positionsaktualisierung jede Sekunde.
- Foreground Service mit dauerhafter Benachrichtigung und Aktionen für Pause, Fortsetzen
  und Stopp.
- Korrekte Foreground-Service-Typisierung für Android 14/15
  (`FOREGROUND_SERVICE_LOCATION`, Standortberechtigung, Timeout-Schutz).
- Persistenter Simulationsstatus mit bewusster Wiederherstellung als **pausiert** nach einer
  Prozess-Unterbrechung – niemals ein automatischer Neustart der Simulation.
- Compose-Oberfläche mit Statuskarte, Routenauswahl, Temporegler und Einrichtungs-Checkliste.
- Verständliche Anleitung für Mock-Location, Benachrichtigungen und Samsung-Galaxy-A35-
  Akku-/Hintergrundregeln.
- Unit-Tests für Geodäsie, Routenberechnung, Engine und Zustandsmodell.
- Instrumentation-Tests für die Oberfläche und die lokale Persistenz.
- GitHub-Actions-CI mit Debug-Build, Unit-Tests, Lint und UI-/Integrationstests auf einem
  Android-15-Emulator.
- Tag-basierte Release-Pipeline mit signierter APK, SHA-256-Prüfsummen, Changelog,
  Signaturprüfung, Installationsprüfung und automatischer GitHub-Release-Erstellung.
- Stabile README-Downloadlinks über `/releases/latest`.

### Sicherheit

- Keine `INTERNET`-Berechtigung; keine Cloud, keine Analyse, kein Konto.
- Keine Signing-Keys im Repository; Release-Signierung ausschließlich über GitHub Secrets.
- GitHub Actions auf SHA gepinnt und mit minimalen Berechtigungen ausgeführt.
- Release wird bei fehlender Signatur, fehlgeschlagener Signaturprüfung, fehlgeschlagenem
  Installations-/Integrationstest oder ungültigen Metadaten abgebrochen.

### Bekannte Grenzen

- Mock-Location setzt die Auswahl der App in den Android-Entwickleroptionen voraus.
- Samsung-Energiesparregeln können den Service trotz Foreground-Status beenden; die App
  umgeht diese Grenzen nicht.
