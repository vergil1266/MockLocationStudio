# Mitwirken

Danke für dein Interesse an MockLocationStudio.

## Entwicklungsumgebung

- JDK 17
- Android SDK Platform 35, Build-Tools 35.0.0
- Gradle Wrapper (nicht global installieren nötig)

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Für die UI-Tests wird ein Emulator oder Gerät mit API 26+ benötigt:

```bash
./gradlew :app:connectedDebugAndroidTest
```

## Pull Requests

- Kleine, thematisch getrennte Änderungen bevorzugen.
- Neue Logik in `simulation/` möglichst ohne Android-Abhängigkeiten halten und mit
  Unit-Tests abdecken.
- Verhalten an Android-Berechtigungen oder am Foreground Service nur mit Begründung und
  Test auf API 34/35 ändern.
- Keine Signing-Dateien, Keystores, Passwörter oder lokale `local.properties` committen.
- `CHANGELOG.md` unter `[Unreleased]` aktualisieren, wenn das Verhalten sichtbar geändert
  wird.
- Die CI muss grün sein.

## Code-Stil

- Kotlin, offizieller Code-Stil (`kotlin.code.style=official`).
- Keine unnötigen Bibliotheken; die App soll klein und offline bleiben.
- Keine Netzwerkberechtigung hinzufügen.
- Keine Hintergrunddienste, Alarme oder Boot-Receiver ohne ausdrückliche Benutzeraktion.
- System- und Herstellergrenzen respektieren.

## Sicherheitsrelevante Änderungen

Änderungen an Signierung, Release-Workflows, Berechtigungen oder am Foreground Service
werden besonders geprüft. Bitte im Pull Request beschreiben:

- welche Android-Versionen betroffen sind,
- ob neue Berechtigungen nötig sind,
- wie der Fallback bei fehlenden Berechtigungen aussieht,
- wie die Änderung getestet wurde.

## Lizenz

Mit dem Einreichen eines Beitrags stimmst du zu, dass dein Beitrag unter der MIT-Lizenz
dieses Projekts veröffentlicht wird.
