#!/usr/bin/env bash
set -euo pipefail

apk="${1:?usage: release-ac38-check.sh APK}"
if [[ ! -f "$apk" ]]; then
  echo "FAIL: release APK not found." >&2
  exit 1
fi

apkanalyzer="${APK_ANALYZER:-}"
if [[ -z "$apkanalyzer" ]]; then
  sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [[ -n "$sdk" && -d "$sdk/cmdline-tools" ]]; then
    candidates=()
    for candidate in "$sdk"/cmdline-tools/*/bin/apkanalyzer "$sdk"/cmdline-tools/*/bin/apkanalyzer.bat; do
      if [[ -f "$candidate" ]]; then
        candidates+=("$candidate")
      fi
    done
    if ((${#candidates[@]})); then
      apkanalyzer="$(printf '%s\n' "${candidates[@]}" | sort -V | tail -n 1)"
    fi
  fi
fi
if [[ -z "$apkanalyzer" || ! -f "$apkanalyzer" ]]; then
  echo "FAIL: apkanalyzer not found (set APK_ANALYZER or ANDROID_HOME)." >&2
  exit 1
fi
if [[ "$apkanalyzer" != *.bat && ! -x "$apkanalyzer" ]]; then
  echo "FAIL: apkanalyzer is not executable." >&2
  exit 1
fi

if ! manifest="$("$apkanalyzer" manifest print "$apk")"; then
  echo "FAIL: could not read release APK manifest." >&2
  exit 1
fi
if grep -Fq 'android:networkSecurityConfig=' <<<"$manifest"; then
  echo "FAIL: release APK configures network security; cleartext policy cannot be checked by this guard." >&2
  exit 1
fi
if ! grep -Fq 'android:usesCleartextTraffic="false"' <<<"$manifest"; then
  echo "FAIL: release APK does not explicitly deny cleartext traffic." >&2
  exit 1
fi

echo "PASS: release APK explicitly denies cleartext traffic."
