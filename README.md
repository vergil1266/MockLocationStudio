# MockLocationStudio

**Kontrollierte Mock-Location für Android-Tests – lokal, transparent und ohne Cloud.**

MockLocationStudio ist eine schlanke Android-App für Entwickler und Tester, die eine
Testposition über den Android-`LocationManager` bereitstellen möchte. Eine Simulation läuft
ausschließlich nach einer ausdrücklichen Benutzeraktion, zeigt eine dauerhafte
Foreground-Service-Benachrichtigung und lässt sich von dort aus pausieren, fortsetzen und
beenden. Es gibt keine Netzwerkberechtigung, kein Konto, keine Analyse und keine Cloud.

Built for the **Samsung Galaxy A35**, Android 8.0+ (API 26+), targetSdk 35 (Android 15).

---

## Download

- **Aktuelles Release:** [GitHub Releases – immer die neueste Version](../../releases/latest)
- **Direkter APK-Download (letztes Release):**
  [MockLocationStudio.apk](../../releases/latest/download/MockLocationStudio.apk)
- **Prüfsummen:** [`SHA256SUMS.txt`](../../releases/latest/download/SHA256SUMS.txt)
- **Änderungen:** [`CHANGELOG.md`](CHANGELOG.md)

Die Links verwenden bewusst die stabile GitHub-Adresse `/releases/latest`. Damit verweist
die README nach jedem veröffentlichten Release automatisch auf die aktuelle Version, ohne
dass ein Bot die README-Datei ändern muss. Jedes Release enthält zusätzlich die versionierte
Datei `MockLocationStudio-vX.X.X.apk`.

> Vor der Installation: In den Android-Entwickleroptionen muss MockLocationStudio als
> **Mock-Location-App** ausgewählt werden. Die App kann diese Systemeinstellung nicht selbst
> setzen und versucht das auch nicht.

## Screenshots

| Bereit | Simulation läuft | Pausiert |
|---|---|---|
| ![Bereit](docs/screenshots/01-home.png) | ![Läuft](docs/screenshots/02-running.png) | ![Pausiert](docs/screenshots/03-paused.png) |

## Funktionen

- **Foreground Service nach aktuellen Android-Standards**
  - dauerhafte, verständliche Benachrichtigung mit Standort-Symbol
  - Start-/Pause-/Fortsetzen-/Stop-Steuerung direkt aus der Benachrichtigung
  - `foregroundServiceType="location"` inklusive `FOREGROUND_SERVICE_LOCATION`
  - korrekte Behandlung von Android 13 (Benachrichtigungsberechtigung), Android 14
    (Foreground-Service-Typ und Standortberechtigung) und Android 15 (Timeout-Schutz)
- **Kontrollierte Simulation**
  - drei Demo-Routen (Berlin, München, Hamburg) und eigene Startkoordinate
  - einstellbares Tempo zwischen 5 und 50 km/h
  - Aktualisierung jede Sekunde, mit realistischer Geschwindigkeit und Richtung
  - GPS-Test-Provider wird nur während der Simulation angelegt und danach entfernt
- **Robuster Hintergrundbetrieb**
  - läuft weiter, wenn die App minimiert wird, der Bildschirm ausgeht oder das Gerät
    gesperrt ist – solange Android und Samsung den Service zulassen
  - hält während einer laufenden Simulation einen partiellen WakeLock und gibt ihn bei
    Pause/Stopp sofort wieder frei
  - Wiederherstellung nach einer Prozess-Unterbrechung: Der letzte Status wird gespeichert,
    eine vorher laufende Simulation wird aber **pausiert** wiederhergestellt
  - kein Boot-Receiver, kein automatischer Start, keine stillen Hintergrunddienste
- **Transparente Einrichtung**
  - Checkliste für Mock-Location-Freigabe, Standort, Benachrichtigungen und Akku-Optimierung
  - verständliche Samsung-Galaxy-A35-Anleitung direkt in der App und in
    [docs/BACKGROUND.md](docs/BACKGROUND.md)
- **Keine Netzwerkberechtigung**
  - die App besitzt bewusst keinen `INTERNET`-Permission-Eintrag
  - alle Einstellungen und der Simulationsstatus bleiben lokal

## Voraussetzungen

- Android 8.0 (API 26) oder neuer, targetSdk 35
- Entwickleroptionen auf dem Gerät aktiviert
- MockLocationStudio in **Entwickleroptionen → Mock-Location-App auswählen** ausgewählt
- Berechtigungen für **Standort (genau)** und **Benachrichtigungen**
- Optional, aber für zuverlässigen Betrieb empfohlen: Akku-Ausnahme für die App und
  passende Samsung-Hintergrundregeln

Mock-Location ist eine geschützte Systemfunktion. Ohne die Auswahl in den Entwickleroptionen
kann keine App Testpositionen einspeisen. Das ist beabsichtigt und wird nicht umgangen.

> **Hinweis zur Verteilung:** Die App ist für Sideloading, Entwicklung und interne Tests
> gedacht. Sie fordert die sensible Berechtigung `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` nur
> für den optionalen, vom Benutzer bestätigten Akku-Dialog an. Eine Veröffentlichung über
> Google Play würde eine zusätzliche Policy-Prüfung erfordern.

## Schnellstart

1. APK installieren (siehe [Download](#download)).
2. In den Entwickleroptionen **Mock-Location-App auswählen** öffnen und
   **MockLocationStudio** auswählen.
3. App starten, Route und Tempo wählen.
4. Auf **Simulation starten** tippen und die Berechtigungsdialoge bestätigen.
5. Die Benachrichtigung erscheint; darüber lässt sich die Simulation pausieren, fortsetzen
   oder beenden. Die App zeigt denselben Status an.
6. Zum Beenden **Beenden** in der App oder **Stopp** in der Benachrichtigung wählen.

Nach dem Beenden wird der Test-Provider entfernt. Andere Apps sehen anschließend wieder
den echten Standort (bzw. den Standort, den das System gerade liefert).

## Hintergrundbetrieb und Samsung Galaxy A35

Der Service ist ein echter Foreground Service mit Standorttyp. Android darf ihn – anders als
einen normalen Hintergrunddienst – auch bei ausgeschaltetem Bildschirm weiterlaufen lassen.
Trotzdem können Samsung-Geräte Apps zusätzlich einschränken.

Empfohlene Einrichtung auf dem Galaxy A35:

1. **Einstellungen → Apps → MockLocationStudio → Akku** auf **Nicht eingeschränkt** stellen.
2. **Einstellungen → Akku und Gerätewartung → Akku → Hintergrundnutzungslimits** öffnen und
   MockLocationStudio aus **Apps im Standby** entfernen.
3. In **Einstellungen → Apps → MockLocationStudio → Akku** die Option
   **App im Ruhezustand deaktivieren** (Bezeichnung kann je nach One UI variieren).
4. Optional die Systemnachfrage **„Akku-Optimierung für MockLocationStudio deaktivieren?“**
   bestätigen. Die App öffnet dafür nur den offiziellen Systemdialog.

Wichtig: Das sind Empfehlungen für einen zuverlässigen Testbetrieb, keine Umgehung der
Samsung-Energiesparmechanismen. Wenn Samsung den Prozess dennoch beendet, wird beim nächsten
Start der letzte Status als **pausiert** wiederhergestellt. Es werden niemals automatisch
neue Mock-Positionen gesendet.

Ausführliche Erklärung, Android-14/15-Details und eine Troubleshooting-Tabelle:
[docs/BACKGROUND.md](docs/BACKGROUND.md).

## Tests

```bash
# Unit-Tests (reine Kotlin-Logik: Geodäsie, Routen, Zustandsmodell, Codec)
./gradlew :app:testDebugUnitTest

# UI-/Integrationstests (benötigt Emulator oder Gerät)
./gradlew :app:connectedDebugAndroidTest

# Statische Prüfung
./gradlew :app:lintDebug
```

Die Unit-Tests laufen ohne Emulator. Die Instrumentation-Tests prüfen die Compose-Oberfläche
und die Persistenz des Simulationsstatus. In GitHub Actions laufen beide Testarten
automatisch; die UI-Tests auf einem frischen Android-15-Emulator.

## Lokal bauen

Voraussetzungen: JDK 17 und Android SDK 35. `local.properties` mit `sdk.dir=...` anlegen
(oder `ANDROID_HOME` setzen).

```bash
./gradlew :app:assembleDebug
# Debug-APK: app/build/outputs/apk/debug/app-debug.apk
```

Signierter Release-Build:

```bash
# Keystore außerhalb des Repositories erzeugen (einmalig)
export KEYSTORE_PASSWORD='...'
export KEY_PASSWORD='...'
bash scripts/create-keystore.sh

# Signing-Daten lokal in eine ignorierte Datei schreiben
cat > keystore.properties <<'EOF'
storeFile=.signing/mocklocationstudio.jks
storePassword=...
keyAlias=mocklocationstudio
keyPassword=...
EOF

./gradlew :app:assembleRelease -PversionName=1.0.0 -PversionCode=10000
```

Das Release-Skript `scripts/build-release.ps1` bündelt APK, `SHA256SUMS.txt` und
`CHANGELOG.md` auf Windows. `keystore.properties`, `.signing/` und alle `*.jks`-Dateien sind
per `.gitignore` ausgeschlossen.

## CI/CD: automatische Builds und Releases

### Continuous Integration (`.github/workflows/ci.yml`)

Bei jedem Push auf `main`/`master` und bei jedem Pull Request:

- Gradle-Build der Debug-APK
- alle Unit-Tests
- Android Lint (Kotlin-/Gradle-/Manifest-Probleme)
- Instrumentation-/UI-Tests auf einem Android-15-Emulator
- Upload der Testberichte und der Debug-APK als Artefakt

Alle verwendeten Actions sind auf konkrete Commit-SHAs festgelegt. Der Workflow hat nur
`contents: read`-Rechte und benötigt keine Secrets.

### Release (`/.github/workflows/release.yml`)

Ein Push eines Tags im Format `v1.0.0` startet die vollständige Release-Pipeline:

1. **Validate** – Tag-Format prüfen, Changelog-Eintrag und README-Release-Link prüfen,
   Release-Unit-Tests und Lint ausführen.
2. **Build** – Keystore aus GitHub-Secrets decodieren, signierte Release-APK bauen,
   Signatur mit `apksigner` prüfen, Paketname/Version/mindest-/Ziel-SDK mit `aapt2` prüfen,
   SHA-256-Summen berechnen.
3. **Install Test** – die signierte APK auf einem frischen Android-15-Emulator installieren,
   starten und die laufende Activity prüfen. Schlägt das fehl, wird nicht veröffentlicht.
4. **Publish** – GitHub Release mit folgenden Assets anlegen:
   - `MockLocationStudio-vX.X.X.apk`
   - `MockLocationStudio.apk` (stabiler Alias für den Latest-Link)
   - `SHA256SUMS.txt`
   - `CHANGELOG.md`

Die Release Notes werden automatisch aus dem passenden Abschnitt in `CHANGELOG.md` erzeugt.
Die README verweist über `/releases/latest` dauerhaft auf das neueste Release.

### Benötigte GitHub-Secrets

Im Repository unter **Settings → Secrets and variables → Actions** anlegen:

| Secret | Inhalt |
|---|---|
| `MOCKLOCATION_KEYSTORE_BASE64` | `base64 -w0 .signing/mocklocationstudio.jks` |
| `MOCKLOCATION_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `MOCKLOCATION_KEY_ALIAS` | Key-Alias, z. B. `mocklocationstudio` |
| `MOCKLOCATION_KEY_PASSWORD` | Key-Passwort |

Fehlt eines dieser Secrets, bricht der Release-Build mit einer verständlichen Meldung ab.
Es wird kein unsigniertes oder debug-signiertes Release veröffentlicht. Private Schlüssel,
Passwörter und Keystore-Inhalte werden weder geloggt noch als Artefakt hochgeladen.

### Release veröffentlichen

```bash
git tag -a v1.0.0 -m "MockLocationStudio 1.0.0"
git push origin v1.0.0
```

Vorher `CHANGELOG.md` um einen Abschnitt `## [1.0.0] - YYYY-MM-DD` ergänzen. Weitere Details,
Keystore-Rotation und Fehlerbehebung: [docs/RELEASING.md](docs/RELEASING.md).

## Sicherheit

- Keine Signing-Keys, Passwörter oder Keystores im Repository; `.gitignore` blockiert sie.
- Release-Secrets ausschließlich über GitHub Actions Secrets.
- Minimale Workflow-Berechtigungen (`contents: read`, Schreibrechte nur im Publish-Job).
- Alle Actions auf SHA gepinnt.
- Signatur- und Metadatenprüfung als Pflicht-Gate vor der Veröffentlichung.
- Keine `INTERNET`-Berechtigung in der App.
- Mock-Location wird niemals ohne ausdrückliche Benutzeraktion gestartet.
- System- und Samsung-Energiespargrenzen werden respektiert, nicht umgangen.

Mehr zu verantwortungsvoller Offenlegung: [SECURITY.md](SECURITY.md).

## Projektstruktur

```text
app/src/main/java/de/mocklocationstudio/app/
├── MainActivity.kt                    # Berechtigungen, Einstellungen, Compose-Einstieg
├── MockLocationStudioApp.kt           # Notification-Channel + Status-Restore
├── simulation/
│   ├── LocationSimulationService.kt   # Foreground Service, Pause/Resume/Stop
│   ├── NotificationFactory.kt         # dauerhafte Benachrichtigung + Aktionen
│   ├── MockLocationProviderController.kt
│   ├── SimulationRoute.kt             # reine Routen-Geometrie
│   ├── SimulationEngine.kt
│   ├── SimulationStateStore.kt        # lokale Persistenz
│   ├── SimulationStateHolder.kt       # UI-StateFlow
│   └── SimulationModels.kt
├── ui/MainScreen.kt                   # Compose-Oberfläche
└── util/DeviceChecks.kt               # Berechtigungs-/Akku-Checks
```

## Grenzen und Hinweise

- Mock-Location funktioniert nur, wenn die App in den Entwickleroptionen ausgewählt wurde.
- Manche Apps erkennen Mock-Positionen (`Location.isMock`) und ignorieren sie. Das ist
  korrektes Plattformverhalten.
- Eine Simulation ist kein Ersatz für echte Standorttests und darf nicht zur Täuschung
  Dritter verwendet werden.
- Der Service läuft nur, solange Android und der Gerätehersteller es zulassen. Die App
  versucht nicht, Herstellergrenzen zu umgehen oder sich neu zu starten, wenn der Benutzer
  die App ausdrücklich beendet hat.
- Die App ist für Tests und Entwicklung gedacht, nicht für den produktiven Einsatz als
  Standortquelle.

## Lizenz

[MIT](LICENSE) – siehe auch [CONTRIBUTING.md](CONTRIBUTING.md).
