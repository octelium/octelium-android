#!/usr/bin/env bash

set -euo pipefail

case "${1:-}" in
  :app:assembleRelease|:app:bundleRelease) ;;
  *) echo "Expected a release APK or bundle task" >&2; exit 1 ;;
esac

for name in KEYSTORE_BASE64 OCTELIUM_ANDROID_KEYSTORE_PASSWORD OCTELIUM_ANDROID_KEY_ALIAS OCTELIUM_ANDROID_KEY_PASSWORD; do
  if [ -z "${!name:-}" ]; then
    echo "Missing ${name} for $1" >&2
    exit 1
  fi
done

OCTELIUM_ANDROID_KEYSTORE="$(mktemp "${RUNNER_TEMP:?}/octelium.XXXXXXXX")"
export OCTELIUM_ANDROID_KEYSTORE
trap 'rm -f "$OCTELIUM_ANDROID_KEYSTORE"' EXIT
printf '%s' "$KEYSTORE_BASE64" | base64 --decode > "$OCTELIUM_ANDROID_KEYSTORE"
unset KEYSTORE_BASE64

./gradlew --no-daemon --no-configuration-cache "$1"
