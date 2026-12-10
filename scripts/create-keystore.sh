#!/usr/bin/env bash
# Creates an upload keystore for GitHub Actions. The key stays outside the
# repository; the script never prints passwords.
#
# Required environment variables:
#   KEYSTORE_PASSWORD  password for the keystore
#   KEY_PASSWORD       password for the private key
# Optional:
#   KEY_ALIAS          key alias (default: mocklocationstudio)
#   KEYSTORE_PATH      output path (default: .signing/mocklocationstudio.jks)
#   KEY_DNAME          distinguished name (default: CN=MockLocationStudio,O=MockLocationStudio,C=DE)
set -euo pipefail

: "${KEYSTORE_PASSWORD:?KEYSTORE_PASSWORD is required}"
: "${KEY_PASSWORD:?KEY_PASSWORD is required}"
key_alias="${KEY_ALIAS:-mocklocationstudio}"
keystore_path="${KEYSTORE_PATH:-.signing/mocklocationstudio.jks}"
key_dname="${KEY_DNAME:-CN=MockLocationStudio,O=MockLocationStudio,C=DE}"

if [[ -e "${keystore_path}" ]]; then
  echo "Refusing to overwrite existing keystore: ${keystore_path}" >&2
  exit 1
fi
mkdir -p "$(dirname "${keystore_path}")"
umask 077

keytool -genkeypair \
  -keystore "${keystore_path}" \
  -storetype JKS \
  -storepass "${KEYSTORE_PASSWORD}" \
  -keypass "${KEY_PASSWORD}" \
  -alias "${key_alias}" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -dname "${key_dname}"

cat <<EOF
Keystore created: ${keystore_path}
Key alias: ${key_alias}

Add these repository secrets in GitHub (never commit the keystore):
  MOCKLOCATION_KEYSTORE_BASE64    base64 -w0 "${keystore_path}"
  MOCKLOCATION_KEYSTORE_PASSWORD  <KEYSTORE_PASSWORD>
  MOCKLOCATION_KEY_ALIAS          ${key_alias}
  MOCKLOCATION_KEY_PASSWORD       <KEY_PASSWORD>

For local release builds create a git-ignored keystore.properties:
  storeFile=${keystore_path}
  storePassword=<KEYSTORE_PASSWORD>
  keyAlias=${key_alias}
  keyPassword=<KEY_PASSWORD>
EOF
