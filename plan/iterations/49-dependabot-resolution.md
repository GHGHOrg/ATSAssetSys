# plan/iterations/49-dependabot-resolution.md

Stage: Build/Test. Status: Step 1 in progress; local validation is green, phone smoke check and owner-created PR CI pending. Branch iter-49-dependabot-resolution from main (e59b84e90eee08d04f191e8e30590e901f7efc80). Plan approved 2026-12-07 (your A). Agent: Copilot.
Source: intent/intent-cr-11-dependabot-resolution.md (CR11, accepted); spec/spec.md v13, C33 (approved); the four open Dependabot pull requests and their checks reviewed 2026-12-07. One iteration, one pull request; no push, remote merge or remote branch deletion by me.

## 1. Outcome
Resolve the four active Dependabot updates in one iteration and give each source branch a clear disposition. The iteration branch includes the four Dependabot PR heads as ancestors, so when you merge the iteration PR, GitHub should mark those source PRs merged. No app behavior, schema, release version or release change; the installed ATS Dev build advances to versionCode 58 (`1.4.0-dev.58`).

## 2. Spec refs
- C33: compile against API 37.1 or later for Compose 1.13.1 while preserving minSdk 33 and targetSdk 37; stop if that cannot be done without changing either level.
- AC-35: install/update ATS Dev over its previous development build and verify its data remains.
- AC-65 and AC-70: ATS Dev stays separate and displays the installed development version (`1.4.0-dev.58`).
- AC-61: all screen-test shards pass; no screen tests are weakened.
- AC-63: the release build and class check remain part of CI.
- No product acceptance criterion or other part of the spec changes.

## 3. Out of scope
- Any dependency update outside PRs #259, #258, #238 and #237; any Dependabot item discovered after the 2026-12-07 inventory unless you approve a scope change.
- Changes to minSdk, targetSdk, product behavior, schema, release version or release.
- Other open items and unrelated security or dependency work. The inventory found no open Dependabot issues or Dependabot security alerts.
- Pushing, creating or merging the iteration PR, closing PRs manually, or deleting remote branches.

## 4. Analysis (2026-12-07)
- #259 updates AGP 9.4.1 to 9.5.3; its build and all three screen-test shards passed.
- #258 updates the Gradle wrapper 9.9.2 to 9.9.3; its build and all three screen-test shards passed.
- #238 updates kotlinx-serialization-json 1.12.0 to 1.13.0; its build and all three screen-test shards passed.
- #237 updates the Compose BOM 2026.09.00 to 2026.12.00. Compose 1.13.1 fails `:app:checkDebugAarMetadata` at the current API 37.0 compile SDK and requires API 37.1 or later. Its screen-test shards ran zero tests.
- The AGP 9.5 release notes say it supports API 37 and requires Gradle 9.6 or later; wrapper 9.9.3 meets that minimum. The documented compile SDK DSL is `release(37) { minorApiLevel = 1 }`.
- The PRs were reported as non-conflicting by file/version key on 2026-12-07. Re-check the current heads before integrating; stop for unexpected changes or conflicts.

## 5. Files
- `gradle/libs.versions.toml`: AGP, serialization JSON and Compose BOM updates from the verified Dependabot heads.
- `gradle/wrapper/gradle-wrapper.properties`: Gradle wrapper update from #258.
- `app/build.gradle.kts`: compile API 37.1; minSdk and targetSdk unchanged; advance versionCode from 57 to 58 so the installed development build is `1.4.0-dev.58` (the release versionName remains `1.4.0`).
- `.github/workflows/ci.yml` and `.github/workflows/screen-tests.yml`: only if a workflow that compiles the app lacks the API 37 compile platform; do not change the emulator image.
- `plan/open-items.md`: close item 31 only if fresh lint confirms the AGP notice it tracks is resolved.
- `CLAUDE.md` and generated `.github/copilot-instructions.md`: update the known lint findings only to match the verified result; regenerate the copy, never edit it directly.
- `spec/spec.md`: close C33 only after compatibility and required CI evidence pass.
- `plan/plan.md` sections 2, 4, 11 and 12; this iteration file.
- No new tests are planned for version-only changes. Add a focused test only if implementation uncovers a specific regression.

## 6. Order of work
Each numbered step ends with the repository's fresh style check, build, unit tests and lint, plus `:app:compileDebugAndroidTestKotlin`; report real output and wait for your go-ahead before the next step. Do not commit until the step is green and you approve its proposed commit.

1. Capture the current main baseline and recheck the Dependabot inventory and exact heads. Create this approved iteration branch from main, locally merge the four verified PR heads, set the compile SDK to API 37.1 with the documented AGP DSL, and advance versionCode to 58 so the installed debug app reports `1.4.0-dev.58`; the release versionName stays `1.4.0`. Keep minSdk 33 and targetSdk 37. Confirm compile-platform availability in CI; add SDK installation only if required. Update the lint/open-item documentation only from actual findings. Run the full local checks, compare test counts and lint findings with the baseline, and perform the development-app smoke check after the checks pass. Ask before any gated install command. Stop with the step report.
2. After you push the branch and create the iteration PR, inspect its CI: build, unit tests, lint, all three screen-test shards, release build and release class check. Do not re-run a failed shard without your approval. If the required checks and the phone check pass, close C33, update the final iteration and plan status and record the source-PR/branch disposition. Rerun local checks after the documentation changes and report the proposed commit. No remote action by me.

## 7. Stubs
None.

## 8. Risks
1. CI may not have the API 37 compile platform needed by `minorApiLevel = 1`. Verify the package in the actual workflows; install the compile platform if absent, without changing the screen-test emulator image.
2. The Compose BOM can affect layout even without app source changes. The three screen-test shards and the ATS Dev smoke check must pass; preserve the existing user data and do not release this change.
3. If the combined branch or selected AGP cannot compile against API 37.1 while preserving minSdk 33 and targetSdk 37, stop and ask as required by C33.
4. The source Dependabot PRs remain open until you merge the iteration PR. Their status and any branch cleanup must be confirmed on GitHub after your action.
5. Local validation cannot establish the owner-created PR's CI status; keep C33 Approved until that evidence is available.
6. VersionCode 58 is now installed for ATS Dev. Under plan/release.md section 2, the next signed release must use a higher versionCode; no release is part of this iteration.

## 9. Proof
- On each local step, run with `--rerun-tasks`: `.\gradlew.bat spotlessCheck`, `.\gradlew.bat :core:assemble :app:assembleDebug`, `.\gradlew.bat :core:test :app:testDebugUnitTest :app:testReleaseUnitTest --tests "*BackupDueReleaseTest"`, `.\gradlew.bat :app:lintDebug`, and `.\gradlew.bat :app:compileDebugAndroidTestKotlin`. Record test totals from result files and confirm the lint report timestamp is fresh.
- If `CLAUDE.md` changes, run `bash .github/scripts/copilot-instructions.sh generate`, `bash .github/scripts/copilot-instructions.sh check`, `bash .github/scripts/copilot-instructions-test.sh`, and `bash .claude/hooks/hooks-test.sh`.
- On the owner-created PR, verify required CI, count all screen tests across the three shard artifacts, and verify the release class check. Read current PR state; do not push, merge, or rerun a failed shard.
- On ATS Dev with test data, install versionCode 58 (`1.4.0-dev.58`) over the current development build and check AC-35 plus a focused UI smoke check at normal and largest font; check the app remains usable and data is retained. No release APK is installed.
- Report `git diff --stat`, `git diff --check`, document line/byte counts and SHA-256, and raw CR/LF counts. Compare APK dex entries/sizes before and after as a diagnostic; a dependency-version change alone does not justify a release.

## 10. Research
- Android AGP 9.5 release notes and the AGP 9.5 `CompileSdkSpec` / `CompileSdkReleaseSpec` reference were checked on 2026-12-07. Their URLs are recorded in the session evidence; no new web research is planned.

## 11. Decisions (Build)
- Decision 1 (2026-12-07, your A): all four active updates and the compile-SDK alignment are one iteration.
- Decision 2 (2026-12-07, your A): integrate the verified Dependabot PR heads into the single iteration branch so their commits become ancestors of the iteration PR.
- Decision 3 (Design, 2026-12-07): compile against API 37.1 or later and preserve minSdk 33 and targetSdk 37; stop if not feasible.
- Decision 4 (2026-12-07): versionCode rises for each installed build (CLAUDE.md section 4); the debug build becomes 58 / `1.4.0-dev.58`, while the release versionName remains `1.4.0` and no release is made.
- Agent: Copilot, as named in this file's header.

## 12. Wording to approve
None. No user-facing wording is changed.

## 13. Status and notes
- Plan approved 2026-12-07. Step 1 local and device validation is complete (your A, 2026-12-07); step 2 awaits the owner-created PR and CI. The four planned local source-PR merge commits exist; no additional step commit has been proposed or made, and nothing has been pushed.
- Main baseline: CI, Push on main and Screen tests all passed on commit e59b84e (runs 47749537878, 47749537627 and 47749537972). Iteration 48 records 1,671 unit tests and 272 screen tests on main.
- Current PR inventory: only #259, #258, #238 and #237; no open Dependabot-related issues or security alerts. Current heads verified and merged locally: #258 88c7eba (merge fe501df), #259 190cde7 (merge 7b06e3b), #238 6a7ea8e (merge 5555776), #237 00152d0 (merge a9263cb). Remote PRs/branches remain open and untouched.
- The API 37.1 SDK platform was installed automatically by the local build. No CI workflow change made; the owner-created PR must verify the hosted runner can resolve it.
- Local final checks after versionCode 58: core/debug build green (42s); 1,671 unit tests, 0 failures/errors, 1 skipped (core 589, debug 1,081, release 1); spotlessCheck green (16s); lint green (1m 19s), fresh report 2026-12-07 13:33:50 with 7 findings; `compileDebugAndroidTestKotlin` green (37s). Copilot-instructions check, instruction tests and hook tests passed.
- Lint resolved the AGP, Compose BOM and serialization notices. The 7 current notices and new Compose deprecation warnings are recorded in CLAUDE.md; item 31 is fixed on this branch, awaiting the owner's merge.
- The installed debug output is versionCode 58 / `1.4.0-dev.58`. APK size changed from 45,754,165 to 49,368,220 bytes (+3,614,055, about 7.9%); dex entries changed from 11 to 12. The previous and new dex entries were compared; no app source files changed, so no source class was expected to be added. The increase is likely from the updated libraries; the release APK size remains unverified. The next signed release must use a versionCode higher than 58 (plan/release.md section 2).
- The phone smoke check passed (your A): ATS Dev opens, prior development data remains, More > About shows `1.4.0-dev.58`, and Overall/Cash are usable. C33 remains Approved until the owner-created PR's required CI passes.
