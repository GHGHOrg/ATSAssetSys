#!/usr/bin/env bash
# 45 step 3 (CR8): a PreToolUse hook that refuses any read, search or shell command naming a file CLAUDE.md section 8
# says is never read: keystore.properties, signing.properties, *.jks, *.keystore, .env, .env.*.
# It reads the whole tool call (JSON on stdin) and matches it as text, as release-ask.sh does. A refusal is exit 2 with
# the reason on stderr, which both Claude Code and Copilot in VS Code treat as "deny"; it shows no prompt.
# Claude Code's permissions.deny list stays as well; this hook is the guard Copilot gets (Copilot reads only the hooks
# of .claude/settings.json, as far as its documents say).
input="$(cat)"

if printf '%s' "$input" | grep -Eiq \
  -e '(keystore|signing)\.properties' \
  -e '\.(jks|keystore)([^[:alnum:]_]|$)' \
  -e '(^|[^[:alnum:]_])\.env([^[:alnum:]_]|$)'; then
  echo 'Never-read file (45 hook): keystore.properties, signing.properties, *.jks, *.keystore, .env and .env.* are never read (CLAUDE.md section 8).' >&2
  exit 2
fi
exit 0
