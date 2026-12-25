#!/usr/bin/env bash
# Build, test, sign, verify, and publish a Release APK directly to /var/www/alarm.nex11.me/downloads/.
# Signing credentials live outside git (default: /home/ubuntu/.keys/nexalarm/signing.env).
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SIGNING_ENV="${SIGNING_ENV:-/home/ubuntu/.keys/nexalarm/signing.env}"
PUBLISH_DIR="${PUBLISH_DIR:-/var/www/alarm.nex11.me/downloads}"
RELEASE_NOTES="${RELEASE_NOTES:-}"

if [[ ! -f "$SIGNING_ENV" ]]; then
  echo "Missing signing config: $SIGNING_ENV" >&2
  exit 1
fi

# shellcheck disable=SC1090
source "$SIGNING_ENV"
: "${KEYSTORE_PATH:?KEYSTORE_PATH is required}"
: "${KEY_ALIAS:?KEY_ALIAS is required}"
: "${STORE_PASSWORD:?STORE_PASSWORD is required}"
: "${KEY_PASSWORD:?KEY_PASSWORD is required}"

if [[ ! -f "$KEYSTORE_PATH" ]]; then
  echo "Keystore not found: $KEYSTORE_PATH" >&2
  exit 1
fi

if [[ -z "${JAVA_HOME:-}" || ! -x "${JAVA_HOME}/bin/javac" ]]; then
  for jvm in /usr/lib/jvm/java-17-openjdk-arm64 /usr/lib/jvm/java-17-openjdk-amd64 /usr/lib/jvm/java-17-openjdk; do
    if [[ -x "$jvm/bin/javac" ]]; then
      export JAVA_HOME="$jvm"
      export PATH="$JAVA_HOME/bin:$PATH"
      break
    fi
  done
fi

if [[ -z "${ANDROID_HOME:-}" ]]; then
  for candidate in "$HOME/.local/share/android-sdk" "/home/ubuntu/android-sdk" "$HOME/android-sdk" "/tmp/nexalarm-android-sdk"; do
    if [[ -d "$candidate/platforms" ]]; then
      export ANDROID_HOME="$candidate"
      break
    fi
  done
fi
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"

WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

SDK_BUILD_TOOLS="$(find "${ANDROID_HOME}/build-tools" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -V | tail -1 || true)"
APKSIGNER="${APKSIGNER:-$([[ -n "$SDK_BUILD_TOOLS" && -x "$SDK_BUILD_TOOLS/apksigner" ]] && echo "$SDK_BUILD_TOOLS/apksigner" || command -v apksigner)}"
ZIPALIGN="${ZIPALIGN:-$(command -v zipalign || echo "$SDK_BUILD_TOOLS/zipalign")}"

GRADLE_COMMON_ARGS=(--no-daemon)

if [[ "$(uname -m)" == "aarch64" && -x "/usr/bin/qemu-x86_64-static" && -n "$SDK_BUILD_TOOLS" && -x "$SDK_BUILD_TOOLS/aapt2" ]]; then
  AAPT2_WRAPPER="$WORK_DIR/aapt2"
  cat > "$AAPT2_WRAPPER" <<EOF
#!/bin/sh
exec /usr/bin/qemu-x86_64-static -L /usr/x86_64-linux-gnu -E LD_LIBRARY_PATH=/usr/x86_64-linux-gnu/lib "$SDK_BUILD_TOOLS/aapt2" "\$@"
EOF
  chmod +x "$AAPT2_WRAPPER"
  GRADLE_COMMON_ARGS+=("-Pandroid.aapt2FromMavenOverride=$AAPT2_WRAPPER")

  AAPT_WRAPPER="$WORK_DIR/aapt"
  cat > "$AAPT_WRAPPER" <<EOF
#!/bin/sh
exec /usr/bin/qemu-x86_64-static -L /usr/x86_64-linux-gnu -E LD_LIBRARY_PATH=/usr/x86_64-linux-gnu/lib "$SDK_BUILD_TOOLS/aapt" "\$@"
EOF
  chmod +x "$AAPT_WRAPPER"
  AAPT="${AAPT:-$AAPT_WRAPPER}"
else
  AAPT="${AAPT:-$([[ -n "$SDK_BUILD_TOOLS" && -x "$SDK_BUILD_TOOLS/aapt" ]] && echo "$SDK_BUILD_TOOLS/aapt" || command -v aapt)}"
fi

cd "$REPO_ROOT"

echo "==> Running unit tests and debug build..."
./gradlew testDebugUnitTest assembleDebug "${GRADLE_COMMON_ARGS[@]}"

echo "==> Building release APK..."
./gradlew assembleRelease -x uploadCrashlyticsMappingFileRelease "${GRADLE_COMMON_ARGS[@]}"

UNSIGNED_APK="$REPO_ROOT/app/build/outputs/apk/release/app-release-unsigned.apk"
if [[ ! -f "$UNSIGNED_APK" ]]; then
  echo "Unsigned release APK not found: $UNSIGNED_APK" >&2
  exit 1
fi

ALIGNED_APK="$WORK_DIR/aligned.apk"
SIGNED_TMP="$WORK_DIR/signed.apk"

echo "==> Aligning and signing release APK..."
"$ZIPALIGN" -p -f 4 "$UNSIGNED_APK" "$ALIGNED_APK"
STORE_PASSWORD="$STORE_PASSWORD" KEY_PASSWORD="$KEY_PASSWORD" "$APKSIGNER" sign \
  --ks "$KEYSTORE_PATH" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "env:STORE_PASSWORD" \
  --key-pass "env:KEY_PASSWORD" \
  --out "$SIGNED_TMP" \
  "$ALIGNED_APK"

echo "==> Verifying APK signature..."
"$APKSIGNER" verify --verbose --print-certs "$SIGNED_TMP"

META_JSON="$WORK_DIR/latest.json"
python3 "$REPO_ROOT/scripts/release_metadata.py" "$SIGNED_TMP" "$APKSIGNER" "$AAPT" "$META_JSON"

VERSION_NAME="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["version_name"])' "$META_JSON")"
APK_NAME="NexAlarm-v${VERSION_NAME}.apk"
FINAL_APK="$WORK_DIR/$APK_NAME"
mv "$SIGNED_TMP" "$FINAL_APK"
(cd "$WORK_DIR" && sha256sum "$APK_NAME" > "${APK_NAME}.sha256")

python3 - "$META_JSON" "$APK_NAME" "$RELEASE_NOTES" <<'PY'
import datetime, json, sys
meta_path, apk_name, notes = sys.argv[1:4]
data = json.load(open(meta_path, encoding="utf-8"))
data["apk_filename"] = apk_name
data["published_at"] = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
if notes:
    data["notes"] = notes
with open(meta_path, "w", encoding="utf-8") as fh:
    json.dump(data, fh, ensure_ascii=False, indent=2)
    fh.write("\n")
PY

echo "==> Publishing $APK_NAME to $PUBLISH_DIR..."
if [[ -w "$PUBLISH_DIR" ]] || [[ ! -e "$PUBLISH_DIR" && -w "$(dirname "$PUBLISH_DIR")" ]]; then
  SUDO=""
else
  SUDO="sudo"
fi

$SUDO mkdir -p "$PUBLISH_DIR"
$SUDO install -m 0644 "$FINAL_APK" "$PUBLISH_DIR/${APK_NAME}.tmp"
$SUDO mv -f "$PUBLISH_DIR/${APK_NAME}.tmp" "$PUBLISH_DIR/$APK_NAME"
$SUDO install -m 0644 "$WORK_DIR/${APK_NAME}.sha256" "$PUBLISH_DIR/${APK_NAME}.sha256"
$SUDO ln -sfn "$APK_NAME" "$PUBLISH_DIR/NexAlarm-latest.apk"
# Publish latest.json last so API & website never observe a partial APK.
$SUDO install -m 0644 "$META_JSON" "$PUBLISH_DIR/latest.json.tmp"
$SUDO mv -f "$PUBLISH_DIR/latest.json.tmp" "$PUBLISH_DIR/latest.json"

echo "==> Published successfully:"
cat "$PUBLISH_DIR/latest.json"
