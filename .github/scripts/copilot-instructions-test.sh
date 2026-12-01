#!/usr/bin/env bash
# 45 step 2 (CR8, Constraint 1): proves copilot-instructions.sh in a scratch folder, never on the repo's own files.
# Each case prints "ok" or "FAILED"; the script exits 1 when any case failed.
set -uo pipefail

script="$(cd "$(dirname "$0")" && pwd)/copilot-instructions.sh"
scratch="$(mktemp -d)"
trap 'rm -rf "$scratch"' EXIT
failed=0

expect() { # expect <case> <wanted exit code> <command...>
  local name="$1" wanted="$2"
  shift 2
  "$@" > /dev/null 2>&1
  local got=$?
  if [ "$got" -eq "$wanted" ]; then
    echo "ok      $name (exit $got)"
  else
    echo "FAILED  $name (exit $got, wanted $wanted)"
    failed=1
  fi
}

printf '# Rules\r\nLine one.\r\nLine two.\r\n' > "$scratch/CLAUDE.md"

expect "check without a copy fails" 1 bash "$script" check "$scratch"
expect "generate writes the copy" 0 bash "$script" generate "$scratch"
expect "check after generate passes" 0 bash "$script" check "$scratch"

printf '# Rules\nLine one.\nLine two.\n' > "$scratch/.github/copilot-instructions.md"
expect "check ignores line endings (LF copy of a CRLF source)" 0 bash "$script" check "$scratch"

printf '# Rules\r\nLine one.\r\nLine 2.\r\n' > "$scratch/.github/copilot-instructions.md"
expect "check fails on a changed line" 1 bash "$script" check "$scratch"

bash "$script" generate "$scratch" > /dev/null
printf 'Added by hand.\r\n' >> "$scratch/.github/copilot-instructions.md"
expect "check fails on an added line" 1 bash "$script" check "$scratch"

bash "$script" generate "$scratch" > /dev/null
printf 'A new rule.\r\n' >> "$scratch/CLAUDE.md"
expect "check fails when CLAUDE.md changed and the copy did not" 1 bash "$script" check "$scratch"

expect "an unknown mode is refused" 2 bash "$script" copy "$scratch"

exit "$failed"
