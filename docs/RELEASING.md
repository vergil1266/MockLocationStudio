# Releases veröffentlichen

Die Release-Pipeline läuft vollständig in GitHub Actions. Ein lokaler Android-Studio- oder
Gradle-Build ist für ein offizielles Release nicht erforderlich. Die Pipeline bricht bei
jedem fehlgeschlagenen Prüfschritt ab und veröffentlicht kein fehlerhaftes Release.

## Einmalige Einrichtung

### 1. Signing-Keystore erzeugen

Der Keystore gehört **niemals** ins Repository. Erzeuge ihn lokal in einem sicheren
Verzeichnis:

```bash
export KEYSTORE_PASSWORD='ein-sehr-langes-passwort'
export KEY_PASSWORD='ein-weiteres-langes-passwort'
bash scripts/create-keystore.sh
```

Das Skript legt standardmäßig `.signing/mocklocationstudio.jks` an. Dieses Verzeichnis ist
per `.gitignore` ausgeschlossen. Bewahre den Keystore und die Passwörter an einem sicheren Ort
auf. Ohne denselben Key können spätere Versionen nicht als Update über eine bestehende
Installation installiert werden.

### 2. GitHub Secrets anlegen

Repository → **Settings → Secrets and variables → Actions → New repository secret**:

| Secret | Wert |
|---|---|
| `MOCKLOCATION_KEYSTORE_BASE64` | Ausgabe von `base64 -w0 .signing/mocklocationstudio.jks` |
| `MOCKLOCATION_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `MOCKLOCATION_KEY_ALIAS` | z. B. `mocklocationstudio` |
| `MOCKLOCATION_KEY_PASSWORD` | Key-Passwort |

Unter Windows kann Base64 so erzeugt werden:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes(".signing\mocklocationstudio.jks"))
```

Die Werte werden von GitHub maskiert. Der Workflow gibt sie nicht aus und löscht die
temporäre Keystore-Datei am Ende des Build-Jobs.

### 3. Actions-Berechtigungen prüfen

Unter **Settings → Actions → General → Workflow permissions** reicht
**Read repository contents and packages permissions**. Der Publish-Job fordert
`contents: write` nur für sich selbst an. Wenn die Organisation Workflow-Berechtigungen
zentral einschränkt, muss `contents: write` für dieses Repository erlaubt sein.

## Ein Release veröffentlichen

### 1. Changelog aktualisieren

In `CHANGELOG.md` einen Abschnitt mit exakt dieser Form ergänzen:

```markdown
## [1.1.0] - 2026-01-15

### Hinzugefügt
- ...
```

Der Workflow sucht `## [1.1.0]` bzw. `## [v1.1.0]`. Release Notes werden automatisch aus
diesem Abschnitt erzeugt.

### 2. Version taggen

Semantic Versioning, Tag-Format mit führendem `v`:

```bash
git tag -a v1.1.0 -m "MockLocationStudio 1.1.0"
git push origin v1.1.0
```

Der `versionCode` wird automatisch berechnet:
`major * 10000 + minor * 100 + patch`. Für `v1.1.0` ist das `10100`.

### 3. Pipeline beobachten

Der Workflow **Release** startet automatisch. Die Schritte:

1. **Validate** – Tag-Format, Changelog, README-Latest-Link, Unit-Tests, Lint.
2. **Build and verify signed APK** – signierter Build, `apksigner`-Verifikation,
   `aapt2`-Metadatenprüfung, SHA-256-Summen.
3. **Verify APK installs on Android 15** – Installation und Start auf einem frischen
   Emulator.
4. **Publish GitHub Release** – Release mit APK, Alias, Prüfsummen und Changelog.

Erst nach erfolgreichem Install-Test wird veröffentlicht. Schlägt ein Schritt fehl, bleibt
der Tag bestehen, aber es entsteht kein Release. Nach der Korrektur kann der fehlgeschlagene
Workflow über **Actions → Release → fehlgeschlagenen Lauf → Re-run failed jobs** erneut
gestartet oder ein neuer Patch-Tag (`v1.0.1`) verwendet werden.

## Release-Assets

Jedes Release enthält:

| Asset | Zweck |
|---|---|
| `MockLocationStudio-vX.X.X.apk` | signierte, installierbare Release-APK |
| `MockLocationStudio.apk` | stabiler Alias für `releases/latest/download/MockLocationStudio.apk` |
| `SHA256SUMS.txt` | SHA-256-Prüfsummen für beide APK-Dateien |
| `CHANGELOG.md` | vollständiger Changelog zum Release-Zeitpunkt |

Die README verlinkt auf `/releases/latest`. Dadurch zeigt sie nach jedem Release automatisch
auf die neueste Version, ohne dass ein Commit nötig ist.

## Prüfungen vor der Veröffentlichung

Die Pipeline prüft automatisch:

- APK existiert und ist nicht leer.
- `apksigner verify` ist erfolgreich; mindestens ein modernes Signaturschema (v2/v3/v4) ist
  vorhanden.
- Die APK ist nicht mit dem Android-Debug-Zertifikat signiert.
- Paketname `de.mocklocationstudio.app`, `versionCode` und `versionName` passen zum Tag.
- `minSdkVersion` 26, `targetSdkVersion` 35.
- SHA-256-Summen stimmen.
- Die APK lässt sich auf einem Android-15-Emulator installieren und starten.
- Unit-Tests und Lint sind grün.

## Lokal verifizieren

```bash
export ANDROID_HOME=/pfad/zum/android/sdk
./gradlew :app:testReleaseUnitTest :app:lintRelease -PversionName=1.0.0 -PversionCode=10000
bash scripts/verify-apk.sh app/build/outputs/apk/release/app-release.apk 1.0.0 10000
```

Auf Windows kann `scripts/build-release.ps1` den signierten Build und das Bundle erzeugen:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-release.ps1 -Version 1.0.0
```

Für einen lokalen signierten Build entweder `keystore.properties` (ignoriert) oder die
Umgebungsvariablen `MOCKLOCATION_KEYSTORE_PATH`, `MOCKLOCATION_KEYSTORE_PASSWORD`,
`MOCKLOCATION_KEY_ALIAS` und `MOCKLOCATION_KEY_PASSWORD` setzen.

## Signing-Key rotieren

Eine Rotation bedeutet für bestehende Installationen einen neuen Signaturschlüssel. Android
erlaubt Updates nur mit demselben Zertifikat. Eine Rotation erfordert daher entweder eine
neue App-ID oder eine bewusste Neuinstallation. Für dieses Projekt ist die einfachste
Variante:

1. Neuen Keystore erzeugen.
2. Alle vier Secrets aktualisieren.
3. Neue Version mit neuer App-ID veröffentlichen, falls echte Update-Kompatibilität benötigt
   wird.
4. Alten Keystore sicher archivieren, solange alte Versionen unterstützt werden.

## Fehlerbehebung

| Fehler | Ursache / Lösung |
|---|---|
| `Required secret ... is not configured` | Secret fehlt oder ist leer; Namen exakt prüfen |
| `Keystore was tampered with, or password was incorrect` | `MOCKLOCATION_KEYSTORE_PASSWORD` falsch |
| `Failed to read key ...` | `MOCKLOCATION_KEY_ALIAS` oder `MOCKLOCATION_KEY_PASSWORD` falsch |
| `APK is signed with the Android debug certificate` | Signing-Konfiguration wurde nicht geladen; Secrets prüfen |
| `APK package/version metadata does not match the tag` | Tag und `-PversionName` passen nicht; Build neu starten |
| Install-Test scheitert | APK ist beschädigt, falsch signiert oder Emulator-Start fehlgeschlagen; Logs prüfen |
| `CHANGELOG.md has no '## [x.y.z]' section` | Changelog-Abschnitt fehlt oder Schreibweise weicht ab |
| README-Prüfung scheitert | Der stabile Latest-Link wurde entfernt |
| Release existiert bereits | `gh release create` schlägt fehl; Release erst löschen oder neuen Patch-Tag verwenden |

## Sicherheitsregeln

- Keystore, Passwörter und `keystore.properties` niemals committen.
- Keine Secrets in Issue-Kommentare, Logs oder Screenshots schreiben.
- Keine unsignierten oder debug-signierten APKs als Release veröffentlichen.
- Actions nur mit SHA-Pinning aktualisieren; Dependabot erstellt dafür Pull Requests.
- Release-Workflow nicht auf `pull_request_target` umstellen.
