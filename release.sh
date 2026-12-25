#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

NO_BUMP=0
BUMP_ARGS=()
for arg in "$@"; do
  case "$arg" in
    --no-bump) NO_BUMP=1 ;;
    --minor) BUMP_ARGS+=("--minor") ;;
    --major) BUMP_ARGS+=("--major") ;;
    -h|--help)
      echo "Usage: ./release.sh [--no-bump] [--minor|--major]"
      echo "  default: bump patch + versionCode, then build, sign, verify"
      echo "  --no-bump: build the current version.properties as-is"
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
      exit 2
      ;;
  esac
done

if [[ "$NO_BUMP" -eq 0 ]]; then
  python3 tools/bump_version.py "${BUMP_ARGS[@]}"
fi

VERSION_NAME="$(sed -n 's/^versionName=//p' version.properties)"
VERSION_CODE="$(sed -n 's/^versionCode=//p' version.properties)"

GRADLE="./gradlew"
if [[ ! -x "$GRADLE" ]]; then
  GRADLE="$(find "$HOME/.gradle/wrapper/dists" -path '*/gradle-*/bin/gradle' -type f 2>/dev/null | sort -V | tail -1)"
fi
if [[ -z "${GRADLE:-}" || ! -x "$GRADLE" ]]; then
  echo "Gradle not found. Run 'gradle wrapper' once or install Gradle 9.9.3." >&2
  exit 1
fi

echo "Building Shouj ${VERSION_NAME} (${VERSION_CODE})"
"$GRADLE" --no-daemon --console=plain :app:clean :app:assembleRelease

SRC_APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
[[ -f "$SRC_APK" ]] || { echo "Release APK missing" >&2; exit 1; }

SDK_DIR="$(sed -n 's/^sdk.dir=//p' local.properties)"
BUILD_TOOLS="$(find "$SDK_DIR/build-tools" -maxdepth 1 -mindepth 1 -type d 2>/dev/null | sort -V | tail -1)"
APKSIGNER="$BUILD_TOOLS/apksigner"
[[ -x "$APKSIGNER" ]] || { echo "Missing build tool: $APKSIGNER" >&2; exit 1; }

AAPT2="$BUILD_TOOLS/aapt2"
if ! "$AAPT2" version >/dev/null 2>&1; then
  AAPT2="/usr/lib/android-sdk/build-tools/debian/aapt2"
fi
[[ -x "$AAPT2" ]] || { echo "Missing aapt2 for this architecture" >&2; exit 1; }

mkdir -p dist
DIST_APK="$ROOT/dist/Shouj-v${VERSION_NAME}.apk"
cp "$SRC_APK" "$DIST_APK"

echo "Verifying alignment and signature"
python3 tools/check_zip_align.py "$DIST_APK" | tee "dist/Shouj-v${VERSION_NAME}.zipalign.txt"
"$APKSIGNER" verify --verbose --print-certs "$DIST_APK" | tee "dist/Shouj-v${VERSION_NAME}.verify.txt"

CERT_SHA256="$(grep -m1 -E 'certificate SHA-256 digest:' "dist/Shouj-v${VERSION_NAME}.verify.txt" | sed 's/.*: //' | tr 'A-F' 'a-f')"
if [[ -z "$CERT_SHA256" ]]; then
  echo "Could not read signing certificate" >&2
  exit 1
fi
CERT_PIN="$ROOT/signing/cert.sha256"
if [[ -f "$CERT_PIN" ]]; then
  PINNED_SHA256="$(tr -d '[:space:]' < "$CERT_PIN" | tr 'A-F' 'a-f')"
  if [[ "$PINNED_SHA256" != "$CERT_SHA256" ]]; then
    echo "Signing certificate mismatch! Refusing to ship." >&2
    echo "Expected: $PINNED_SHA256" >&2
    echo "Found:    $CERT_SHA256" >&2
    exit 1
  fi
else
  printf '%s\n' "$CERT_SHA256" > "$CERT_PIN"
fi

"$AAPT2" dump badging "$DIST_APK" | grep -E '^(package:|sdkVersion:|targetSdkVersion:|application-label:)' | tee "dist/Shouj-v${VERSION_NAME}.badging.txt"

( cd dist && sha256sum "Shouj-v${VERSION_NAME}.apk" > "Shouj-v${VERSION_NAME}.sha256" )

DELIVERY_DIR="/sdcard/Download/DSH-Go"
mkdir -p "$DELIVERY_DIR"
cp "$DIST_APK" "$DELIVERY_DIR/Shouj-v${VERSION_NAME}.apk"
cp "dist/Shouj-v${VERSION_NAME}.verify.txt" "$DELIVERY_DIR/Shouj-v${VERSION_NAME}.verify.txt"
cp "dist/Shouj-v${VERSION_NAME}.sha256" "$DELIVERY_DIR/Shouj-v${VERSION_NAME}.sha256"

echo
echo "Shouj ${VERSION_NAME} (${VERSION_CODE}) is signed and verified."
echo "Certificate SHA-256: $CERT_SHA256"
echo "APK: $DIST_APK"
echo "Copy: $DELIVERY_DIR/Shouj-v${VERSION_NAME}.apk"
