#!/usr/bin/env bash
# 47 step 6 (CR9; spec C30; 47 decisions 1 and 5): design/ is a read-only copy of one tagged version of the Corporate
# Design System (GHGHOrg/corporate-design-system), named in design/PIN.json. Nothing in design/ is edited here.
#   bash .github/scripts/design-pin.sh refresh TAG [ROOT]   fetches TAG, runs its own checks (node --test), and only if
#                                                           they pass writes its pinned files into design/ and PIN.json
#   bash .github/scripts/design-pin.sh check [ROOT]         exit 0 when design/ equals the pinned tag, file for file
#                                                           (changed, missing or extra files fail), 1 when not
# ROOT defaults to the repository's top folder. DESIGN_REPO_URL replaces the repository's address (the test uses it).
# 47 step 8 (review, Medium 1): refresh runs code from the tag, so it first verifies the tag's signature (git verify-tag,
# with your keyring) and refuses an unsigned or badly signed tag. Only design-pin-test.sh sets
# DESIGN_PIN_UNSIGNED_FOR_TEST=1, for its made-up tags on trees; check runs no fetched code and needs no key.
# Files are compared as git blobs (git hash-object in ROOT), so CRLF in a Windows working copy does not matter. The
# tag's tree is pinned, so a tag moved to other content fails the check.
set -euo pipefail

mode="${1:-}"
url="${DESIGN_REPO_URL:-https://github.com/GHGHOrg/corporate-design-system.git}"
pinned=(README.md decisions.md tokens icons fonts)

usage() {
  echo "Usage: bash .github/scripts/design-pin.sh refresh TAG [ROOT] | check [ROOT]" >&2
  exit 2
}

scratch=""
cleanup() { if [ -n "$scratch" ]; then rm -rf "$scratch"; fi; }
trap cleanup EXIT

# Fetches refs/tags/$1 into a new scratch repository; sets tree and commit (empty when the tag names a tree).
fetch_tag() {
  scratch="$(mktemp -d)"
  git init -q "$scratch"
  if ! git -C "$scratch" fetch -q --no-tags "$url" "refs/tags/$1:refs/tags/$1"; then
    echo "design-pin: cannot fetch tag $1 from $url." >&2
    exit 1
  fi
  tree="$(git -C "$scratch" rev-parse "refs/tags/$1^{tree}")"
  commit="$(git -C "$scratch" rev-parse -q --verify "refs/tags/$1^{commit}" 2> /dev/null || true)"
}

pin_field() { sed -n "s/^ *\"$1\": *\"\([^\"]*\)\".*/\1/p" "$design/PIN.json"; }

case "$mode" in
  refresh)
    tag="${2:-}"
    [[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "design-pin: TAG must look like v1.2.3." >&2; usage; }
    root="${3:-$(git rev-parse --show-toplevel)}"
    design="$root/design"
    fetch_tag "$tag"
    if [ "${DESIGN_PIN_UNSIGNED_FOR_TEST:-}" != "1" ]; then
      if ! git -C "$scratch" verify-tag "refs/tags/$tag" > "$scratch/.verify.txt" 2>&1; then
        cat "$scratch/.verify.txt" >&2
        echo "design-pin: $tag is not a tag with a good signature; nothing of it was run, design/ is unchanged." >&2
        exit 1
      fi
    fi
    # 53 step 2 (CR15): since v1.4.0 a check of the design system reads files at HEAD, so the scratch repository's HEAD is
    # the tag's commit. Only after the signature check; a tag on a tree (the test's) has no commit and keeps no HEAD.
    if [ -n "$commit" ]; then git -C "$scratch" update-ref --no-deref HEAD "$commit"; fi
    git -C "$scratch" read-tree "$tree"
    git -C "$scratch" checkout-index -a -f
    if [ ! -d "$scratch/scripts" ]; then
      echo "design-pin: $tag has no scripts/ with its checks; not pinned." >&2
      exit 1
    fi
    if ! (cd "$scratch" && node --test "scripts/*.test.mjs" > "$scratch/.checks.txt" 2>&1); then
      cat "$scratch/.checks.txt" >&2
      echo "design-pin: $tag's own checks fail; design/ is unchanged." >&2
      exit 1
    fi
    mkdir -p "$design"
    for path in "${pinned[@]}"; do
      [ -e "$scratch/$path" ] || { echo "design-pin: $tag has no $path; design/ is unchanged." >&2; exit 1; }
    done
    for path in "${pinned[@]}"; do
      rm -rf "${design:?}/$path"
      cp -R "$scratch/$path" "$design/$path"
    done
    printf '{\n  "repository": "%s",\n  "tag": "%s",\n  "tree": "%s",\n  "commit": "%s"\n}\n' \
      "${url%.git}" "$tag" "$tree" "$commit" > "$design/PIN.json"
    echo "design-pin: design/ is $tag (tree $tree), its checks passed."
    ;;
  check)
    root="${2:-$(git rev-parse --show-toplevel)}"
    design="$root/design"
    [ -f "$design/PIN.json" ] || { echo "design-pin: design/PIN.json is missing." >&2; exit 1; }
    tag="$(pin_field tag)"
    pinned_tree="$(pin_field tree)"
    fetch_tag "$tag"
    if [ "$tree" != "$pinned_tree" ]; then
      echo "design-pin: $tag is now tree $tree, but PIN.json pins $pinned_tree." >&2
      exit 1
    fi
    # 47 step 8 (review, Low 3): names are read NUL-separated, so a space or a non-ASCII letter never splits or quotes one.
    declare -A expected=() actual=()
    while IFS= read -r -d '' entry; do
      meta="${entry%%$'\t'*}"
      blob="${meta##* }"
      expected["${entry#*$'\t'}"]="$blob"
    done < <(git -C "$scratch" ls-tree -r -z "$tree" -- "${pinned[@]}")
    while IFS= read -r -d '' file; do
      file="${file#./}"
      actual["$file"]="$(git -C "$root" hash-object -- "design/$file")"
    done < <(cd "$design" && find . -type f ! -path ./PIN.json -print0)
    problems=0
    for file in "${!expected[@]}"; do
      if [ -z "${actual[$file]+set}" ]; then echo "design-pin: design/$file is missing." >&2; problems=$((problems + 1))
      elif [ "${actual[$file]}" != "${expected[$file]}" ]; then echo "design-pin: design/$file differs from $tag." >&2; problems=$((problems + 1)); fi
    done
    for file in "${!actual[@]}"; do
      if [ -z "${expected[$file]+set}" ]; then echo "design-pin: design/$file is not in $tag." >&2; problems=$((problems + 1)); fi
    done
    if [ "$problems" -gt 0 ]; then
      echo "design-pin: design/ differs from $tag in $problems file(s). Never edit design/; change the design system and raise the pin." >&2
      exit 1
    fi
    echo "design-pin: design/ equals $tag (${#expected[@]} files)."
    ;;
  *)
    usage
    ;;
esac
