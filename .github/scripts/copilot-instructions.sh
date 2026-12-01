#!/usr/bin/env bash
# 45 step 2 (CR8, Constraint 1): CLAUDE.md is the only place the rules are written. Copilot in VS Code does not read it,
# so .github/copilot-instructions.md is an exact copy, made by this script and never edited by hand.
#   bash .github/scripts/copilot-instructions.sh generate [ROOT]   writes the copy from CLAUDE.md
#   bash .github/scripts/copilot-instructions.sh check [ROOT]      exit 0 when the copy equals CLAUDE.md, 1 when not
# ROOT defaults to the repository's top folder. The comparison ignores only line endings: the working copy on Windows
# has CRLF, git and CI have LF.
set -euo pipefail

mode="${1:-}"
root="${2:-$(git rev-parse --show-toplevel)}"
source_file="$root/CLAUDE.md"
copy_file="$root/.github/copilot-instructions.md"

if [ ! -f "$source_file" ]; then
  echo "copilot-instructions: $source_file is missing." >&2
  exit 1
fi

case "$mode" in
  generate)
    mkdir -p "$root/.github"
    cp "$source_file" "$copy_file"
    echo "copilot-instructions: wrote .github/copilot-instructions.md from CLAUDE.md."
    ;;
  check)
    if [ ! -f "$copy_file" ]; then
      echo "copilot-instructions: .github/copilot-instructions.md is missing. Run: bash .github/scripts/copilot-instructions.sh generate" >&2
      exit 1
    fi
    if cmp -s <(tr -d '\r' < "$source_file") <(tr -d '\r' < "$copy_file"); then
      echo "copilot-instructions: .github/copilot-instructions.md equals CLAUDE.md."
    else
      echo "copilot-instructions: .github/copilot-instructions.md differs from CLAUDE.md. Edit CLAUDE.md only, then run: bash .github/scripts/copilot-instructions.sh generate" >&2
      exit 1
    fi
    ;;
  *)
    echo "Usage: bash .github/scripts/copilot-instructions.sh generate|check [ROOT]" >&2
    exit 2
    ;;
esac
