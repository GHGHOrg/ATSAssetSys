#!/usr/bin/env bash
# 47 step 6 (CR9): tests of design-pin.sh in scratch folders. A made-up design system repository holds tags on trees
# (CLAUDE.md pitfall: a tag on a tree needs no commit, so nothing is signed), and a made-up app folder pins them.
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/design-pin.sh"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
passed=0
failed=0

expect() { # expect EXIT_CODE NAME COMMAND...
  local want="$1" name="$2"; shift 2
  local got=0
  "$@" > "$work/out.txt" 2>&1 || got=$?
  if [ "$got" = "$want" ]; then
    echo "ok      $name (exit $got)"; passed=$((passed + 1))
  else
    echo "FAILED  $name (exit $got, wanted $want)"; sed 's/^/        /' "$work/out.txt"; failed=$((failed + 1))
  fi
}
says() { # says NAME TEXT: the last command's output holds TEXT
  if grep -qF -- "$2" "$work/out.txt"; then
    echo "ok      $1"; passed=$((passed + 1))
  else
    echo "FAILED  $1: no \"$2\""; sed 's/^/        /' "$work/out.txt"; failed=$((failed + 1))
  fi
}

# The made-up design system: every pinned path, a check that passes, and a binary font.
up="$work/up"
git init -q "$up"
git -C "$up" config core.autocrlf false
mkdir -p "$up/tokens" "$up/icons" "$up/fonts" "$up/scripts"
printf 'readme\n' > "$up/README.md"
printf 'decisions\n' > "$up/decisions.md"
printf '{"a": 1}\n' > "$up/tokens/base.tokens.json"
printf '<svg/>\n' > "$up/icons/x.svg"
printf '<svg>spaced</svg>\n' > "$up/icons/a b.svg"
printf '<svg>accent</svg>\n' > "$up/icons/é.svg"
printf '\000\001\002font' > "$up/fonts/f.ttf"
printf 'import { test } from "node:test";\ntest("ok", () => {});\n' > "$up/scripts/ok.test.mjs"
printf 'not pinned\n' > "$up/CLAUDE.md"
tag_tree() { git -C "$up" add -A && git -C "$up" tag "$1" "$(git -C "$up" write-tree)"; }
tag_tree v1.0.0
printf 'readme 2\n' > "$up/README.md"
tag_tree v1.1.0
printf 'import { test } from "node:test";\ntest("broken", () => { throw new Error("broken token"); });\n' > "$up/scripts/ok.test.mjs"
tag_tree v1.2.0
export DESIGN_REPO_URL="file://$up"

# The made-up app.
app="$work/app"
git init -q "$app"

# 47 step 8 (review, Medium 1): the made-up tags are unsigned, so refresh refuses them unless the test says otherwise.
expect 1 "refresh refuses an unsigned tag" bash "$script" refresh v1.0.0 "$app"
says "it says why, before running anything" "v1.0.0 is not a tag with a good signature; nothing of it was run"
[ -e "$app/design" ] && { echo "FAILED  design/ was written for an unsigned tag"; failed=$((failed + 1)); } || { echo "ok      nothing written for an unsigned tag"; passed=$((passed + 1)); }
export DESIGN_PIN_UNSIGNED_FOR_TEST=1

expect 0 "refresh v1.0.0" bash "$script" refresh v1.0.0 "$app"
expect 0 "check passes on a fresh copy" bash "$script" check "$app"
says "check counts the pinned files" "design/ equals v1.0.0 (7 files)"
printf '<svg>edited</svg>\n' > "$app/design/icons/a b.svg"
expect 1 "check fails on a changed file whose name has a space" bash "$script" check "$app"
says "it names that file whole" "design/icons/a b.svg differs from v1.0.0"
printf '<svg>spaced</svg>\n' > "$app/design/icons/a b.svg"
expect 0 "check passes on non-ASCII and spaced names once restored" bash "$script" check "$app"
expect 0 "PIN.json names the tag's tree" grep -q '"tree": "[0-9a-f]\{40\}"' "$app/design/PIN.json"
expect 0 "PIN.json has no commit for a tag on a tree" grep -q '"commit": ""' "$app/design/PIN.json"
[ -f "$app/design/CLAUDE.md" ] && { echo "FAILED  CLAUDE.md is not pinned"; failed=$((failed + 1)); } || { echo "ok      CLAUDE.md and scripts/ are not pinned"; passed=$((passed + 1)); }
[ -d "$app/design/scripts" ] && { echo "FAILED  scripts/ is not pinned"; failed=$((failed + 1)); } || true
cmp -s "$up/fonts/f.ttf" "$app/design/fonts/f.ttf" && { echo "ok      the font is copied byte for byte"; passed=$((passed + 1)); } || { echo "FAILED  font bytes"; failed=$((failed + 1)); }

git -C "$app" config core.autocrlf true
printf 'readme\r\n' > "$app/design/README.md"
expect 0 "check ignores CRLF in the working copy" bash "$script" check "$app"
git -C "$app" config --unset core.autocrlf
# 47 step 8 (CI on #260): restore the file, or a runner without a global core.autocrlf sees the CRLF as a change.
printf 'readme\n' > "$app/design/README.md"

printf 'edited\n' > "$app/design/decisions.md"
expect 1 "check fails on a changed file" bash "$script" check "$app"
says "it names the changed file" "design/decisions.md differs from v1.0.0"
printf 'decisions\n' > "$app/design/decisions.md"

rm "$app/design/icons/x.svg"
expect 1 "check fails on a missing file" bash "$script" check "$app"
says "it names the missing file" "design/icons/x.svg is missing"
printf '<svg/>\n' > "$app/design/icons/x.svg"

printf 'extra\n' > "$app/design/tokens/extra.json"
expect 1 "check fails on an extra file" bash "$script" check "$app"
says "it names the extra file" "design/tokens/extra.json is not in v1.0.0"
rm "$app/design/tokens/extra.json"
expect 0 "check passes again once restored" bash "$script" check "$app"

git -C "$up" tag -f v1.0.0 "$(git -C "$up" rev-parse 'v1.1.0^{tree}')" > /dev/null
expect 1 "check fails when the tag was moved to other content" bash "$script" check "$app"
says "it names the moved tag" "v1.0.0 is now tree"

expect 0 "refresh v1.1.0" bash "$script" refresh v1.1.0 "$app"
expect 0 "check passes on v1.1.0" bash "$script" check "$app"
before="$(cat "$app/design/PIN.json")"
expect 1 "refresh refuses a tag whose own checks fail" bash "$script" refresh v1.2.0 "$app"
says "it says why" "v1.2.0's own checks fail; design/ is unchanged"
[ "$(cat "$app/design/PIN.json")" = "$before" ] && grep -q 'readme 2' "$app/design/README.md" \
  && { echo "ok      design/ is unchanged after the refusal"; passed=$((passed + 1)); } \
  || { echo "FAILED  design/ changed after the refusal"; failed=$((failed + 1)); }

# 53 step 2 (CR15): a real release's tag names a commit, and since v1.4.0 one of the design system's own checks reads a
# file at HEAD. commit-tree makes the commit in the made-up repository only, so nothing of yours is signed or skipped.
printf 'readme 3\n' > "$up/README.md"
printf '%s\n' 'import { test } from "node:test";' 'import { execFileSync } from "node:child_process";' \
  'test("reads a file at HEAD", () => { execFileSync("git", ["cat-file", "blob", "HEAD:README.md"]); });' > "$up/scripts/ok.test.mjs"
git -C "$up" add -A
commit="$(git -C "$up" -c user.name=test -c user.email=test@example.invalid commit-tree -m 'made up' "$(git -C "$up" write-tree)")"
git -C "$up" tag v1.3.0 "$commit"
expect 0 "refresh runs a tag's checks that read files at HEAD" bash "$script" refresh v1.3.0 "$app"
expect 0 "PIN.json names the tag's commit" grep -q "\"commit\": \"$commit\"" "$app/design/PIN.json"
expect 0 "check passes on v1.3.0" bash "$script" check "$app"

expect 2 "refresh refuses a TAG that is not vN.N.N" bash "$script" refresh main "$app"
expect 1 "refresh fails on a tag that does not exist" bash "$script" refresh v9.9.9 "$app"
expect 2 "an unknown mode is refused" bash "$script" pin "$app"

echo "design-pin-test: $passed passed, $failed failed."
[ "$failed" -eq 0 ]
