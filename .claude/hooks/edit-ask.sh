#!/usr/bin/env bash
# 45 step 5 (CR8, your A to question 32): a PreToolUse hook for the file-editing tools. An edit of intent/intent.md or
# spec/spec.md asks every time (CLAUDE.md section 8's ask-first list), in Claude Code and in Copilot in VS Code.
# It replaces Claude Code's Edit(spec/spec.md) and Edit(intent/intent.md) ask rules, so each agent asks once.
# Unlike release-ask.sh it matches only the tool call's path field (file_path, filePath or path), never the edit's
# text, so an edit of another file that mentions spec/spec.md does not ask. Anything else: exit 0, no output.
# Copilot in VS Code sends its edit tool's input as a JSON string, not an object (45 step 6, the diagnostic log), so
# the field's quotes arrive escaped (\"filePath\":\"…\"); the pattern takes both forms. A string that is patch text
# (apply_patch, reported as Edit) names its file in a line "*** Update File: <path>" (or Add, Delete); that line is
# matched too, never the patch's changed lines, and so is a patch's "*** Move to: <path>" line.
# 45 step 8 (Deploy finding 1, your A; departure 5): an edit, a new file, a delete or a move of anything in
# .claude/hooks/ asks too, with its own reason: the guards' own scripts change only with your yes, in both agents.
input="$(cat)"

ask() {
  printf '{"permissionDecision":"ask","permissionDecisionReason":"%s","hookSpecificOutput":{"hookEventName":"PreToolUse","permissionDecision":"ask","permissionDecisionReason":"%s"}}\n' "$1" "$1"
  exit 0
}

if printf '%s' "$input" | grep -Eiq \
  -e '\\?"(file_path|filePath|path)\\?"[[:space:]]*:[[:space:]]*\\?"([^"]*[\\/])?(spec[\\/]+spec|intent[\\/]+intent)\.md\\?"' \
  -e '((Update|Add|Delete) File|Move to):[[:space:]]*([^"[:space:]]*[\\/])?(spec[\\/]+spec|intent[\\/]+intent)\.md([^[:alnum:]_.-]|$)'; then
  ask 'Edit of intent/intent.md or spec/spec.md (45 hook): answer it yourself.'
fi
if printf '%s' "$input" | grep -Eiq \
  -e '\\?"(file_path|filePath|path)\\?"[[:space:]]*:[[:space:]]*\\?"([^"]*[\\/])?\.claude[\\/]+hooks[\\/]' \
  -e '((Update|Add|Delete) File|Move to):[[:space:]]*([^"[:space:]]*[\\/])?\.claude[\\/]+hooks[\\/]'; then
  ask 'Edit of a guard script in .claude/hooks/ (45 hook, step 8): answer it yourself.'
fi
# 45 step 8 (Deploy finding 2, your A): Copilot's apply_patch deletes or moves a file with no prompt (measured: a
# rename went through), though deleting and moving are on CLAUDE.md's ask-first list. Any patch that deletes or moves
# a file asks. Claude Code sends no patch text; it deletes and moves through the shell, which asks.
if printf '%s' "$input" | grep -Eq -e '"tool_input"[[:space:]]*:[[:space:]]*"\*\*\* Begin Patch.*\*\*\* (Delete File|Move to):'; then
  ask 'Delete or move of a file (45 hook, step 8): answer it yourself.'
fi
exit 0
