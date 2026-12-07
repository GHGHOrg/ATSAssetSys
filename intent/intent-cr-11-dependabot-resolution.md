# intent-cr-11-dependabot-resolution.md (CR11, draft)

Change request CR11, 2026-12-07: resolve active Dependabot updates and their linked branches.
Base: intent.md v52, CR1 to CR10, spec.md v12.

## Problem
- Dependabot has outstanding updates or issues, and their related branches need an intentional disposition.
- It is not yet clear which active items can be safely updated, which need compatibility work, or which are already superseded.

## Identified items
GitHub inventory on 2026-12-07 found these open Dependabot pull requests and linked branches:

| Pull request | Update | Branch |
|---|---|---|
| [#259](https://github.com/GHGHOrg/ATSAssetSys/pull/259) | `com.android.application` 9.4.1 to 9.5.3 | `dependabot/gradle/com.android.application-9.5.3` |
| [#258](https://github.com/GHGHOrg/ATSAssetSys/pull/258) | Gradle wrapper 9.9.2 to 9.9.3 | `dependabot/gradle/gradle-wrapper-9.9.3` |
| [#238](https://github.com/GHGHOrg/ATSAssetSys/pull/238) | `kotlinx-serialization-json` 1.12.0 to 1.13.0 | `dependabot/gradle/org.jetbrains.kotlinx-kotlinx-serialization-json-1.13.0` |
| [#237](https://github.com/GHGHOrg/ATSAssetSys/pull/237) | Compose BOM 2026.09.00 to 2026.12.00 | `dependabot/gradle/androidx.compose-compose-bom-2026.11.01` |

An open GitHub issue search for “Dependabot” returned no results. The open Dependabot security-alert inventory also returned no results.

## Compatibility evidence
PR metadata and checks reviewed on 2026-12-07:
- #259 changes only the AGP version in `gradle/libs.versions.toml`; its build and all three screen-test shards pass.
- #258 changes only the Gradle wrapper version; its build and all three screen-test shards pass.
- #238 changes only the serialization JSON version in `gradle/libs.versions.toml`; its build and all three screen-test shards pass.
- #237 changes only the Compose BOM version. Its build fails at `:app:checkDebugAarMetadata`, and its screen-test shards run zero tests. The six Compose 1.13.1 artifacts reported by Gradle require compile SDK 37.1 or later; the app currently compiles against API 37.0 (`release(37)`), with minSdk 33 and targetSdk 37.
- The PRs do not conflict by file or version key. Existing checks show #259, #258 and #238 independently pass; only #237 requires a companion compile-SDK alignment. The evidence does not require changing Kotlin with AGP.

## Outcome
1. Inventory all currently open Dependabot pull requests and issues in this repository, open Dependabot security alerts, and the pull requests' linked branches.
2. Resolve the four listed update PRs, including the compile-SDK alignment needed by #237, in one iteration, with compatibility reviewed and required checks passing. Do not split this change request across iterations. Record any item that cannot safely be resolved and why.
3. Give each linked branch a clear disposition. Do not push, merge pull requests, or delete remote branches; those actions remain with the owner.
4. Leave merged, closed, and unrelated branches out of scope.

## Users
- Me.

## Constraints
- Follow the repository's Plan -> Design -> Build -> Test -> Deploy gates. No dependency or application code changes before an approved iteration file and plan.
- Complete this change request in one numbered iteration and one pull request; the owner pushes and creates or merges the pull request.
- Preserve compatibility with the app's supported Android and Java levels, its pinned toolchain, and existing tests.
- Keep minSdk 33 and targetSdk 37 unchanged. If Design finds that either must change, stop for the owner's decision before Build.
- Use the repository's dependency-upgrade process and checks; do not make blanket version bumps without verifying compatibility.
- Do not change application behavior or weaken tests to make an update pass.
- Do not expose credentials or introduce new network/data flows.
- Report branch disposition without pushing, merging, or deleting remote branches.

## Open questions (Plan)
None remaining. The scope includes the #237 compile-SDK alignment, and minSdk/targetSdk remain unchanged (owner's decision, 2026-12-07).

## Deferred to Design
- The exact compile-SDK alignment supported by the selected AGP and available in local/CI SDKs.
- The single iteration's ordered work and validation sequence for all four updates.
- The acceptance criteria and checks for each item, including how unresolved items and their branches are reported.

## Deferred to Build
- The iteration branch, files, and ordered steps.
- Dependency changes, tests, and how any existing Dependabot PR branches are handled locally.
