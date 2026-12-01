#!/usr/bin/env bash
# 45 step 3 (CR8): feeds made-up tool calls to release-ask.sh, never-read.sh and edit-ask.sh (since step 5) and checks
# each answer. The protected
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

for path in 'e:\\GHRepo\\ATSAssetSys\\spec\\spec.md' 'E:\\GHRepo\\ATSAssetSys\\intent\\intent.md' 'spec/spec.md' '/e/GHRepo/ATSAssetSys/intent/intent.md'; do
  for field in file_path filePath path; do
    check "edit asks: $field $path" edit-ask.sh "{\"tool_name\":\"Edit\",\"tool_input\":{\"$field\":\"$path\",\"old_string\":\"a\",\"new_string\":\"b\"}}" 0 "$both"
  done
done
check "edit asks, Claude format" edit-ask.sh '{"tool_name":"Write","tool_input":{"file_path":"spec/spec.md","content":"x"}}' 0 "$claude"
for path in 'e:\\GHRepo\\ATSAssetSys\\CLAUDE.md' 'plan/plan.md' 'intent/intent-cr-08-copilot-agent-setup.md' 'spec/wireframes/spec.md' 'myspec/spec.md'; do
  check "edit silent: $path" edit-ask.sh "{\"tool_name\":\"Edit\",\"tool_input\":{\"file_path\":\"$path\",\"old_string\":\"a\",\"new_string\":\"b\"}}" 0 ""
done
for path in 'e:\\\\GHRepo\\\\ATSAssetSys\\\\spec\\\\spec.md' 'E:/GHRepo/ATSAssetSys/intent/intent.md'; do
  check "edit asks, input as a JSON string (Copilot): $path" edit-ask.sh "{\"tool_name\":\"Edit\",\"tool_input\":\"{\\\"filePath\\\":\\\"$path\\\",\\\"oldString\\\":\\\"a\\\"}\"}" 0 "$both"
done
check "edit silent, input as a JSON string: plan/plan.md naming spec/spec.md" edit-ask.sh '{"tool_name":"Edit","tool_input":"{\"filePath\":\"plan/plan.md\",\"newString\":\"spec/spec.md v11\"}"}' 0 ""
for path in 'E:\\\\GHRepo\\\\ATSAssetSys\\\\spec\\\\spec.md' 'spec/spec.md' '/e/GHRepo/ATSAssetSys/intent/intent.md'; do
  for op in Update Add Delete; do
    check "edit asks, patch text: $op File: $path" edit-ask.sh "{\"tool_name\":\"Edit\",\"tool_input\":\"*** Begin Patch\\n*** $op File: $path\\n@@\\n+proof\\n*** End Patch\"}" 0 "$both"
  done
done
check "edit silent, patch text: plan/plan.md whose lines name spec/spec.md" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Update File: plan/plan.md\n@@\n-spec/spec.md v10\n+spec/spec.md v11\n*** End Patch"}' 0 ""
check "edit silent, patch text: spec/spec.md.bak" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Update File: spec/spec.md.bak\n@@\n+x\n*** End Patch"}' 0 ""
check "edit silent: text naming spec/spec.md in another file" edit-ask.sh '{"tool_name":"Edit","tool_input":{"file_path":"plan/plan.md","old_string":"spec/spec.md v10","new_string":"spec/spec.md v11"}}' 0 ""
check "edit asks, patch text: Move to: spec/spec.md" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Update File: plan/x.md\n*** Move to: spec/spec.md\n*** End Patch"}' 0 "$both"

# 45 step 8 (Deploy finding 1): the guards' own scripts.
hooks_reason='guard script in .claude/hooks/'
for path in '.claude/hooks/never-read.sh' 'e:\\GHRepo\\ATSAssetSys\\.claude\\hooks\\edit-ask.sh' '/e/GHRepo/ATSAssetSys/.claude/hooks/new.sh'; do
  for field in file_path filePath path; do
    check "hooks edit asks: $field $path" edit-ask.sh "{\"tool_name\":\"Edit\",\"tool_input\":{\"$field\":\"$path\",\"old_string\":\"a\",\"new_string\":\"b\"}}" 0 "$hooks_reason"
  done
done
check "hooks edit asks, Claude format" edit-ask.sh '{"tool_name":"Write","tool_input":{"file_path":".claude/hooks/x.sh","content":"x"}}' 0 "$claude"
check "hooks edit asks, input as a JSON string (Copilot)" edit-ask.sh '{"tool_name":"Edit","tool_input":"{\"filePath\":\"e:\\\\GHRepo\\\\ATSAssetSys\\\\.claude\\\\hooks\\\\release-ask.sh\",\"oldString\":\"a\"}"}' 0 "$hooks_reason"
for op in 'Update File' 'Add File' 'Delete File' 'Move to'; do
  check "hooks edit asks, patch text: $op" edit-ask.sh "{\"tool_name\":\"Edit\",\"tool_input\":\"*** Begin Patch\\n*** $op: e:\\\\\\\\GHRepo\\\\\\\\ATSAssetSys\\\\\\\\.claude\\\\\\\\hooks\\\\\\\\never-read.sh\\n*** End Patch\"}" 0 "$hooks_reason"
done
for path in '.claude/settings.json' '.claude/hooksx/a.sh' 'plan/hooks/a.md' 'app/src/main/java/x/claude/hooks/A.kt'; do
  check "hooks edit silent: $path" edit-ask.sh "{\"tool_name\":\"Edit\",\"tool_input\":{\"file_path\":\"$path\",\"old_string\":\"a\",\"new_string\":\"b\"}}" 0 ""
done
delete_reason='Delete or move of a file'
check "delete asks, patch text" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Delete File: e:\\\\GHRepo\\\\ATSAssetSys\\\\probe.txt\n*** End Patch"}' 0 "$delete_reason"
check "move asks, patch text" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Update File: probe.txt\n*** Move to: probe-moved.txt\n*** End Patch"}' 0 "$delete_reason"
check "delete asks, Claude format" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Delete File: plan/x.md\n*** End Patch"}' 0 "$claude"
check "update silent, patch text" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Update File: plan/plan.md\n@@\n+x\n*** End Patch"}' 0 ""
check "delete silent: an edit whose text names a patch's Delete File line" edit-ask.sh '{"tool_name":"Edit","tool_input":{"file_path":"CLAUDE.md","old_string":"a","new_string":"a patch line *** Delete File: x asks"}}' 0 ""
check "add silent, patch text" edit-ask.sh '{"tool_name":"Edit","tool_input":"*** Begin Patch\n*** Add File: plan/new.md\n+x\n*** End Patch"}' 0 ""
check "hooks edit silent: text naming .claude/hooks/ in another file" edit-ask.sh '{"tool_name":"Edit","tool_input":{"file_path":"CLAUDE.md","old_string":"a","new_string":".claude/hooks/never-read.sh"}}' 0 ""

exit "$failed"
