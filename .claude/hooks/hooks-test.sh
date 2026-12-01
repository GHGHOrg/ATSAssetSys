#!/usr/bin/env bash
# 45 step 3 (CR8): feeds made-up tool calls to release-ask.sh and never-read.sh and checks each answer. The protected
# names are built from parts, so no command that runs this test names one itself.
# Each case prints "ok" or "FAILED"; the script exits 1 when any case failed.
set -uo pipefail

dir="$(cd "$(dirname "$0")" && pwd)"
failed=0

check() { # check <case> <hook> <tool call JSON> <wanted exit code> <wanted text in stdout, or "" for none>
  local name="$1" hook="$2" input="$3" wanted_exit="$4" wanted_out="$5" out got
  out="$(printf '%s' "$input" | bash "$dir/$hook" 2>/dev/null)"
  got=$?
  if [ "$got" -ne "$wanted_exit" ]; then
    echo "FAILED  $name (exit $got, wanted $wanted_exit)"; failed=1; return
  fi
  if [ -z "$wanted_out" ] && [ -n "$out" ]; then
    echo "FAILED  $name (answered, wanted no answer)"; failed=1; return
  fi
  if [ -n "$wanted_out" ] && [[ "$out" != *"$wanted_out"* ]]; then
    echo "FAILED  $name (answer lacks $wanted_out)"; failed=1; return
  fi
  echo "ok      $name"
}

ks="key""store"
env=".""env"
both='"permissionDecision":"ask","permissionDecisionReason"'
claude='"hookSpecificOutput":{"hookEventName":"PreToolUse","permissionDecision":"ask"'

for cmd in 'git tag --list' 'git -C x tag -s v9' 'gh release view' 'adb install -r a.apk' './gradlew :app:assembleRelease'; do
  check "release asks, top level: $cmd" release-ask.sh "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"$cmd\"}}" 0 "$both"
  check "release asks, Claude format: $cmd" release-ask.sh "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"$cmd\"}}" 0 "$claude"
done
for cmd in 'git status' 'git log --oneline' 'gh pr checks 1' './gradlew :app:assembleDebug'; do
  check "release silent: $cmd" release-ask.sh "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"$cmd\"}}" 0 ""
done

for path in "$ks.properties" "signing.properties" "app/ats-release.$ks" "upload.jks" "$env" "$env.local" 'E:\\GHRepo\\'"$env"; do
  check "never-read refuses: $path" never-read.sh "{\"tool_name\":\"Read\",\"tool_input\":{\"file_path\":\"$path\"}}" 2 ""
done
check "never-read refuses a shell read" never-read.sh "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"cat $ks.properties\"}}" 2 ""
for path in "CLAUDE.md" "app/build.gradle.kts" "gradle.properties" "README.md"; do
  check "never-read lets through: $path" never-read.sh "{\"tool_name\":\"Read\",\"tool_input\":{\"file_path\":\"$path\"}}" 0 ""
done
check "never-read lets through \$env: in PowerShell" never-read.sh '{"tool_name":"PowerShell","tool_input":{"command":"& \"$env:ANDROID_HOME\\platform-tools\\adb.exe\" devices"}}' 0 ""

exit "$failed"
