#!/usr/bin/env bash
# 45 step 5 (CR8, your A to question 32): a PreToolUse hook for the file-editing tools. An edit of intent/intent.md or
# spec/spec.md asks every time (CLAUDE.md section 8's ask-first list), in Claude Code and in Copilot in VS Code.
# It replaces Claude Code's Edit(spec/spec.md) and Edit(intent/intent.md) ask rules, so each agent asks once.
# Unlike release-ask.sh it matches only the tool call's path field (file_path, filePath or path), never the edit's
# text, so an edit of another file that mentions spec/spec.md does not ask. Anything else: exit 0, no output.
input="$(cat)"

if printf '%s' "$input" | grep -Eiq \
  -e '"(file_path|filePath|path)"[[:space:]]*:[[:space:]]*"([^"]*[\\/])?(spec[\\/]+spec|intent[\\/]+intent)\.md"'; then
  reason='Edit of intent/intent.md or spec/spec.md (45 hook): answer it yourself.'
  printf '{"permissionDecision":"ask","permissionDecisionReason":"%s","hookSpecificOutput":{"hookEventName":"PreToolUse","permissionDecision":"ask","permissionDecisionReason":"%s"}}\n' "$reason" "$reason"
fi
exit 0
