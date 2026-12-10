# Hintergrundbetrieb auf Android und Samsung Galaxy A35

Dieses Dokument erklärt, wie MockLocationStudio im Hintergrund arbeitet, warum der Service
trotz Bildschirm-aus weiterlaufen kann, wo Android 14/15 Grenzen setzen und wie du den
Betrieb auf einem Samsung Galaxy A35 zuverlässig einrichtest. Es beschreibt ausschließlich
offizielle, vom Benutzer bestätigte Systemeinstellungen. Die App versucht nicht, Energiespar-
oder Sicherheitsmechanismen zu umgehen.

## 1. Architektur des Foreground Service

`LocationSimulationService` ist ein **Foreground Service** mit dem Typ `location`:

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission
    android:name="android.permission.ACCESS_MOCK_LOCATION"
    tools:ignore="ProtectedPermissions" />

<service
    android:name=".simulation.LocationSimulationService"
    android:exported="false"
    android:foregroundServiceType="location"
    android:stopWithTask="false" />
```

`ACCESS_MOCK_LOCATION` ist eine Signatur-Berechtigung und wird normalen Apps nicht
erteilt. Sie wird ausschließlich deklariert, weil der Android-Systemdialog
„Mock-Location-App auswählen“ nur Apps anzeigt, die diese Berechtigung im Manifest
anfragen. Der tatsächliche Zugriff auf den Test-Provider wird weiterhin allein durch die
Benutzerauswahl im geschützten App-Op `android:mock_location` freigegeben.

Der Service wird ausschließlich gestartet durch:

- den Button **Simulation starten** in der App,
- **Fortsetzen** in der dauerhaften Benachrichtigung,
- einen ausdrücklichen Benutzer-Tap auf eine Benachrichtigungsaktion.

Es gibt keinen `BOOT_COMPLETED`-Receiver, keinen Alarm, keinen JobScheduler und keinen
automatischen Start beim Öffnen der App. Ohne eine dieser ausdrücklichen Aktionen werden
keine Mock-Positionen erzeugt.

Während der Simulation:

- wird der GPS-Test-Provider mit `LocationManager.addTestProvider(...)` angelegt,
- jede Sekunde eine Position mit Geschwindigkeit und Richtung gesetzt,
- ein **partieller WakeLock** gehalten, damit die Ein-Sekunden-Aktualisierung auch bei
  ausgeschaltetem Bildschirm weiterläuft; er wird bei Pause, Stopp, Fehler und im
  `onDestroy` freigegeben,
- die Benachrichtigung aktualisiert und der Status lokal persistiert.

Bei **Pause**, **Stopp** und Fehlern wird der Test-Provider wieder entfernt. Andere Apps
erhalten danach wieder die reguläre Standortquelle. Bei einem Prozess-Tod entfernt Android
den Test-Provider mit dem Prozess.

## 2. Benachrichtigung und Steuerung
Die Benachrichtigung ist dauerhaft (`setOngoing(true)`), hat niedrige Wichtigkeit, keinen Ton
und keine Vibration. Sie zeigt Route, Tempo und Fortschritt. Die Aktionen sind:

| Status | Aktionen |
|---|---|
| Läuft | **Pause**, **Stopp** |
| Pausiert | **Fortsetzen**, **Stopp** |
| Startet | **Stopp** |
| Fehler | keine (Antippen öffnet die App) |

Die Aktionen werden als `PendingIntent.getForegroundService(...)` mit
`FLAG_IMMUTABLE` umgesetzt. Ein Benutzer-Tap auf eine Benachrichtigung ist eine ausdrückliche
Benutzeraktion; daher darf Android den Service auch aus dem Hintergrund fortsetzen.

## 3. Android 13, 14 und 15

### Android 13 (API 33)

- `POST_NOTIFICATIONS` ist eine Laufzeitberechtigung. Ohne sie läuft der Foreground Service
  zwar weiter, die Benachrichtigung wird aber nicht angezeigt. MockLocationStudio verlangt
  die Berechtigung deshalb vor dem Start und erklärt, warum sie nötig ist.
- Die App fragt erst beim Start einer Simulation danach, nicht beim ersten Öffnen.

### Android 14 (API 34)

- Der Service deklariert `foregroundServiceType="location"` und ruft
  `ServiceCompat.startForeground(..., FOREGROUND_SERVICE_TYPE_LOCATION)` auf.
- Dafür sind `FOREGROUND_SERVICE_LOCATION` und die Laufzeitberechtigung
  `ACCESS_FINE_LOCATION` erforderlich.
- Ein Standort-Foreground-Service darf nicht aus dem Hintergrund gestartet werden. Die App
  startet ihn nur aus einer sichtbaren Activity oder per Benutzer-Tap auf die
  Benachrichtigung.
- Wenn die Standortberechtigung fehlt, bricht der Service kontrolliert ab und meldet den
  Fehler in der App, statt im Hintergrund weiterzulaufen.

### Android 15 (API 35)

- Für kurze Service-Typen (z. B. `dataSync`, `mediaProcessing`) gibt es Zeitlimits. Der Typ
  `location` ist davon nicht betroffen. Trotzdem implementiert der Service
  `onTimeout(startId)` defensiv: Er pausiert, entfernt den Test-Provider und beendet sich
  sauber, falls Android ihn jemals aufruft.
- Die App zielt auf API 35 und ist edge-to-edge; die Benachrichtigungs- und
  Berechtigungslogik bleibt abwärtskompatibel bis API 26.

## 4. Wiederherstellung nach einer Unterbrechung

Der Status wird in `SharedPreferences` gespeichert:

- Status (`IDLE`, `STARTING`, `RUNNING`, `PAUSED`, `ERROR`)
- Route, Geschwindigkeit und Intervall
- Distanz und letzte Position
- Fehlermeldung und Zeitstempel

Beim Prozessstart gilt:

- `RUNNING` oder `STARTING` wird zu **`PAUSED`** mit `interrupted = true`.
- Der Service wird bei einem System-Restart mit einer pausierten Benachrichtigung
  wiederhergestellt.
- **Es werden keine Positionen automatisch weiter gesendet.** Der Benutzer muss
  **Fortsetzen** wählen.
- Bei einem ausdrücklichen **Stopp** wird der Status auf `IDLE` gesetzt; der Service wird
  nicht erneut gestartet.

Damit sind die Anforderungen „Status wiederherstellen“ und „keine automatische Simulation
ohne Benutzeraktion“ gleichzeitig erfüllt.

## 5. Samsung Galaxy A35: empfohlene Einrichtung

Samsung One UI kann zusätzlich zu Android Apps im Hintergrund einschränken. Die Bezeichnungen
können je nach One-UI-Version leicht abweichen.

### 5.1 Akku-Optimierung

1. **Einstellungen → Apps → MockLocationStudio → Akku**
2. **Nicht eingeschränkt** wählen.
3. Falls vorhanden: **App im Ruhezustand deaktivieren** aktivieren.

### 5.2 Hintergrundnutzungslimits

1. **Einstellungen → Akku und Gerätewartung → Akku**
2. **Hintergrundnutzungslimits** öffnen.
3. Unter **Apps im Standby** MockLocationStudio entfernen, falls es dort auftaucht.
4. Prüfen, dass die App nicht unter **Tief schlafende Apps** liegt.

### 5.3 Systemdialog zur Akku-Ausnahme

Die App bietet in der Einrichtungs-Checkliste **Akku-Ausnahme anfragen**. Dadurch öffnet sich
der offizielle Android-Dialog:

> „Akku-Optimierung für MockLocationStudio deaktivieren?“

Das ist eine freiwillige, vom Benutzer bestätigte Ausnahme. Die App setzt sie nicht selbst
und umgeht keine Systemrichtlinie.

### 5.4 Benachrichtigungen

- **Einstellungen → Apps → MockLocationStudio → Benachrichtigungen** aktivieren.
- Den Kanal **Standort-Simulation** nicht stummschalten.
- Die dauerhafte Benachrichtigung ist die sichtbare Kontrolle des Service. Wenn sie fehlt,
  prüfe die Benachrichtigungsberechtigung und den Kanal.

### 5.5 Nicht erzwingen

Bitte keine „App-Killer“, „Battery-Doctor“-Tools oder manuelle Prozess-Kills einsetzen, um
den Service am Leben zu halten. Das ist weder nötig noch zuverlässig und kann andere
Systemfunktionen beeinträchtigen. Wenn Samsung den Dienst beendet, stellt MockLocationStudio
den letzten Status beim nächsten Start als **pausiert** wieder her.

## 6. Verhalten bei typischen Unterbrechungen

| Ereignis | Verhalten |
|---|---|
| App minimiert | Service läuft weiter, Benachrichtigung bleibt sichtbar |
| Bildschirm aus | Service läuft weiter, sofern Android/Samsung es zulassen |
| Gerät gesperrt | Benachrichtigung bleibt sichtbar (private Lockscreen-Visibility) |
| Andere App im Vordergrund | Service läuft weiter, solange nicht vom System beendet |
| Task aus letzter-Apps-Liste gewischt | Service läuft weiter (`stopWithTask="false"`) |
| Prozess vom System beendet | Status als **pausiert** wiederhergestellt; kein automatischer Neustart |
| Benutzer tippt **Stopp** | WakeLock und Test-Provider entfernt, Benachrichtigung entfernt, Service beendet |
| Standortberechtigung entzogen | kontrollierter Fehler, Service endet, App zeigt Hinweis |
| Mock-Location-App-Auswahl entzogen | kontrollierter Fehler, Service endet, App zeigt Hinweis |
| Benachrichtigungen verweigert | App verlangt sie vor dem Start; ohne sie kein transparenter Betrieb |

## 7. Fehlerbehebung

| Symptom | Ursache / Lösung |
|---|---|
| App meldet „Mock-Location ist nicht freigegeben“ | Entwickleroptionen → Mock-Location-App auswählen → MockLocationStudio; danach **Status prüfen** |
| Keine Benachrichtigung sichtbar | `POST_NOTIFICATIONS` erlauben, Kanal prüfen, App-Benachrichtigungen prüfen |
| Service startet nicht | Standortberechtigung erteilen; App muss im Vordergrund sein; Android 14/15 erlaubt keinen Start aus dem Hintergrund |
| Simulation stoppt nach einiger Zeit | Samsung-Akku-/Standby-Regeln prüfen; Status wird als pausiert wiederhergestellt, nicht automatisch fortgesetzt |
| Position wird von einer anderen App ignoriert | Manche Apps verwerfen Mock-Positionen (`Location.isMock`). Das ist erwartetes Plattformverhalten |
| Test-Provider nach Absturz noch aktiv | Der Prozess-Tod entfernt ihn; andernfalls **Stopp** in der App oder App neu starten |
| Build/Release scheitert | Siehe [RELEASING.md](RELEASING.md); CI bricht bewusst ab, statt ein fehlerhaftes Release zu veröffentlichen |

## 8. Manuelle Prüfung mit adb

```bash
# Installierte Version prüfen
adb shell dumpsys package de.mocklocationstudio.app | grep versionName

# Mock-Location-App-Auswahl (nur zur Diagnose; auf Produktionsgeräten nicht nötig)
adb shell appops get de.mocklocationstudio.app android:mock_location

# Laufenden Service und Benachrichtigung prüfen
adb shell dumpsys activity services de.mocklocationstudio.app | grep -E 'isForeground|startRequested'
adb shell dumpsys notification --noredact | grep -A3 'de.mocklocationstudio.app'

# Letzte Mock-Position prüfen (nur Diagnose)
adb shell dumpsys location | grep 'last mock location'
```

Für automatisierte lokale Tests kann die Auswahl auf einem Testgerät per
`adb shell appops set de.mocklocationstudio.app android:mock_location allow` gesetzt werden.
Das ersetzt keine echte Benutzerauswahl und gehört nicht in die App.
