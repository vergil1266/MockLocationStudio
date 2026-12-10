#!/usr/bin/env bash
# Installs the downloaded release artifact on a booted emulator/device and
# verifies that the app starts. Invoked by the Android emulator runner in CI.
set -euo pipefail

apk="$(find release -type f -name 'MockLocationStudio-*.apk' | head -n 1)"
if [[ -z "${apk}" ]]; then
  echo "No versioned release APK found in release/." >&2
  find release -maxdepth 3 -type f -print || true
  exit 1
fi

echo "Installing ${apk}"
adb install -r "${apk}"
adb shell pm list packages | grep -Fq 'de.mocklocationstudio.app'
adb shell am start -W -n de.mocklocationstudio.app/.MainActivity
sleep 3
adb shell dumpsys activity activities | grep -Fq 'de.mocklocationstudio.app/.MainActivity'

expected_version="$(basename "${apk}" | sed -E 's/^MockLocationStudio-v(.*)\.apk$/\1/')"
adb shell dumpsys package de.mocklocationstudio.app | grep -Fq "versionName=${expected_version}"

echo "Signed APK ${apk} installed and launched successfully."
