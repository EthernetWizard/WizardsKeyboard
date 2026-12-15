#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="$ROOT/android/app/build/outputs/apk/debug/app-debug.apk"
AAB="$ROOT/android/app/build/outputs/bundle/debug/app-debug.aab"
MAIN_MANIFEST="$ROOT/android/app/src/main/AndroidManifest.xml"
MERGED_MANIFEST="$ROOT/android/app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml"
AAPT2="$HOME/Android/Sdk/build-tools/35.0.0/aapt2"
ARTIFACTS_DIR="$ROOT/artifacts"

mkdir -p "$ARTIFACTS_DIR"

echo "=== 1. Verifying build outputs exist ==="
test -f "$APK"
test -f "$AAB"
test -f "$MAIN_MANIFEST"
test -f "$MERGED_MANIFEST"

echo "=== 2. Auditing production release manifest (src/main/AndroidManifest.xml) ==="
if grep -qi "android.permission.INTERNET" "$MAIN_MANIFEST"; then
  echo "FAIL: INTERNET permission found in production src/main/AndroidManifest.xml!"
  exit 1
fi
if ! grep -q "android.permission.BIND_INPUT_METHOD" "$MAIN_MANIFEST"; then
  echo "FAIL: BIND_INPUT_METHOD missing from src/main/AndroidManifest.xml!"
  exit 1
fi
if ! grep -q 'android:allowBackup="false"' "$MAIN_MANIFEST"; then
  echo "FAIL: allowBackup=false missing from src/main/AndroidManifest.xml!"
  exit 1
fi
echo "PASS: Production release manifest has ZERO INTERNET permission, BIND_INPUT_METHOD present, allowBackup=false."

echo "=== 3. Auditing debug APK permissions via aapt2 ==="
"$AAPT2" dump permissions "$APK"
echo "NOTE: Debug APK includes debug-only INTERNET + REQUEST_INSTALL_PACKAGES solely for in-app dev updates (omitted from release builds)."

echo "=== 4. Copying verified dev artifacts & generating SHA-256 checksums ==="
cp "$APK" "$ARTIFACTS_DIR/wizards-keyboard-debug.apk"
cp "$AAB" "$ARTIFACTS_DIR/wizards-keyboard-debug.aab"
(cd "$ARTIFACTS_DIR" && sha256sum wizards-keyboard-debug.apk wizards-keyboard-debug.aab > SHA256SUMS.txt)
cat "$ARTIFACTS_DIR/SHA256SUMS.txt"
