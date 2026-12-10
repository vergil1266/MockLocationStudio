#!/usr/bin/env bash
# Verifies a locally built release APK and produces the same release bundle
# layout that the GitHub Actions workflow produces.
#
# Usage: bash scripts/verify-apk.sh <path-to-apk> <version> <version-code>
set -euo pipefail

apk="${1:?usage: verify-apk.sh <apk> <version> <version-code>}"
version="${2:?version missing}"
version_code="${3:?version code missing}"
if [[ ! -f "${apk}" ]]; then
  echo "APK not found: ${apk}" >&2
  exit 1
fi

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "${sdk}" || ! -d "${sdk}" ]]; then
  echo "Set ANDROID_HOME or ANDROID_SDK_ROOT to the Android SDK." >&2
  exit 1
fi
build_tools="$(find "${sdk}/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
[[ -n "${build_tools}" ]] || { echo "No build-tools found." >&2; exit 1; }

apksigner="${build_tools}/apksigner"
if [[ ! -x "${apksigner}" && -f "${build_tools}/apksigner.bat" ]]; then
  apksigner="${build_tools}/apksigner.bat"
fi

"${apksigner}" verify --verbose --print-certs "${apk}" | tee /tmp/apksigner.txt
if grep -qi 'CN=Android Debug' /tmp/apksigner.txt; then
  echo "ERROR: APK is debug-signed." >&2
  exit 1
fi

"${build_tools}/aapt2" dump badging "${apk}" > /tmp/badging.txt
grep -Fq "package: name='de.mocklocationstudio.app' versionCode='${version_code}' versionName='${version}'" /tmp/badging.txt
grep -Fq "minSdkVersion:'26'" /tmp/badging.txt
grep -Fq "targetSdkVersion:'35'" /tmp/badging.txt
if "${build_tools}/aapt2" dump permissions "${apk}" | grep -Fq 'android.permission.INTERNET'; then
  echo "ERROR: APK unexpectedly requests INTERNET permission." >&2
  exit 1
fi

mkdir -p release
cp "${apk}" "release/MockLocationStudio-v${version}.apk"
cp "${apk}" "release/MockLocationStudio.apk"
cp CHANGELOG.md release/CHANGELOG.md
(cd release && sha256sum "MockLocationStudio-v${version}.apk" "MockLocationStudio.apk" > SHA256SUMS.txt)
(cd release && sha256sum -c SHA256SUMS.txt)
echo "Verified release bundle in ./release"
