#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
check="$script_dir/release-ac38-check.sh"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

apk="$work/fake.apk"
: > "$apk"
cat > "$work/apkanalyzer" <<'STUB'
#!/usr/bin/env bash
set -euo pipefail
[[ "$#" -eq 3 && "$1" == "manifest" && "$2" == "print" && "$3" == "$EXPECTED_APK" ]]
printf '%s\n' "$MANIFEST_OUTPUT"
STUB
chmod +x "$work/apkanalyzer"

expect_status() {
  expected="$1"
  manifest="$2"
  if APK_ANALYZER="$work/apkanalyzer" EXPECTED_APK="$apk" MANIFEST_OUTPUT="$manifest" bash "$check" "$apk" > "$work/output" 2>&1; then
    actual=0
  else
    actual=$?
  fi
  if [[ "$actual" -ne "$expected" ]]; then
    cat "$work/output" >&2
    echo "Expected exit $expected, got $actual." >&2
    exit 1
  fi
}

if APK_ANALYZER="$work/apkanalyzer" EXPECTED_APK="$work/missing.apk" bash "$check" "$work/missing.apk" > "$work/output" 2>&1; then
  echo "Expected a missing APK to fail." >&2
  exit 1
fi
if ! grep -Fq 'FAIL: release APK not found.' "$work/output"; then
  cat "$work/output" >&2
  echo "Missing APK did not report the expected failure." >&2
  exit 1
fi

expect_status 0 '<manifest><application android:usesCleartextTraffic="false" /></manifest>'
expect_status 1 '<manifest><application android:usesCleartextTraffic="true" /></manifest>'
expect_status 1 '<manifest><application /></manifest>'
expect_status 1 '<manifest><application android:usesCleartextTraffic="false" android:networkSecurityConfig="@xml/network_security_config" /></manifest>'

if APK_ANALYZER="" ANDROID_HOME="" ANDROID_SDK_ROOT="" bash "$check" "$apk" > "$work/output" 2>&1; then
  echo "Expected a missing apkanalyzer to fail." >&2
  exit 1
fi
if ! grep -Fq 'FAIL: apkanalyzer not found' "$work/output"; then
  cat "$work/output" >&2
  echo "Missing apkanalyzer did not report the expected failure." >&2
  exit 1
fi
echo "PASS: release AC-38 manifest check accepts only explicit cleartext denial."
