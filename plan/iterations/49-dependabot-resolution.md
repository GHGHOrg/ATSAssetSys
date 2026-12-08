# plan/iterations/49-dependabot-resolution.md

Stage: Deploy. Status: Done: iteration PR #268 merged as b03d5862cec27ad4c4022a220c638b3f7536563f; v1.4.1 (versionCode 59) signed and installed over 1.4.0 2026-12-07 (uid 10455 kept), AC-64 passed; release-record PR #269 merged as 098aac8348325f8c5624111baf9e3017200c9048; AC-38 passed on 1.4.1 on 2026-12-08 (step 6, after CR12's iteration 50 merged as 4cd471e): the app's log, captured live for uid 10455 during a backup, a buy, a sell, a restore of that backup and a fresh backup, held none of 10 terms and no crash. Agent: Copilot (steps 1 to 5); step 6 and this record by Claude Code (Copilot's credit limit; iteration 50 decision 7).
Source: intent/intent-cr-11-dependabot-resolution.md (CR11, accepted); spec/spec.md v13, C33 (approved); the four open Dependabot pull requests and their checks reviewed 2026-12-07. One iteration PR for dependency/version changes; release record is a follow-up PR under plan/release.md. At your explicit request, Copilot may push this branch once and create the iteration PR once with reviewer `msfsgh`; merge, release actions and remote branch cleanup remain owner-only. CR12's accepted method (intent/intent-cr-12-ac38-check-method.md, revision 2; spec v14, C34) is the prerequisite for 49's remaining Deploy check, not implementation work in this iteration.

## 1. Outcome
Resolve the four active Dependabot updates in one iteration, give each source branch a clear disposition, and include a productive release after the iteration PR is merged. The iteration branch includes the four Dependabot PR heads as ancestors, so when you merge the iteration PR, GitHub should mark those source PRs merged. Proposed release: 1.4.1 (PATCH), versionCode 59; the installed ATS Dev build has versionCode 58. No app behavior or schema change.

## 2. Spec refs
- C33: compile against API 37.1 or later for Compose 1.13.1 while preserving minSdk 33 and targetSdk 37; stop if that cannot be done without changing either level.
- AC-35: install/update ATS Dev over its previous development build and verify its data remains.
- AC-09 and AC-39 to AC-42: complete the standing phone checks on ATS Dev with test data.
- AC-65 and AC-70: verify ATS Dev stays separate and displays its installed development version; the prior check confirmed About showed `1.4.0-dev.58`. The productive release must display `1.4.1`.
- AC-38: check release-build network traffic and system logs on the phone for prohibited record data.
- AC-61: all screen-test shards pass; no screen tests are weakened.
- AC-63 and AC-64: the release build and class check pass in CI, and the productive release passes its phone smoke check.
- No product acceptance criterion or other part of the spec changes.

## 3. Out of scope
- Any dependency update outside PRs #259, #258, #238 and #237; any Dependabot item discovered after the 2026-12-07 inventory unless you approve a scope change.
- Changes to minSdk, targetSdk, product behavior or schema.
- Other open items and unrelated security or dependency work. The inventory found no open Dependabot issues or Dependabot security alerts.
- Merging the iteration PR, manually closing source PRs, or deleting remote branches. You explicitly authorized Copilot on 2026-12-07 to push this branch once and create one iteration PR with reviewer `msfsgh`.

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
- `app/build.gradle.kts`: compile API 37.1; minSdk and targetSdk unchanged; set the proposed release versionName to `1.4.1` and versionCode to 59 so the development build is `1.4.1-dev.59`. Recheck the installed-build inventory before finalizing versionCode.
- `.github/workflows/ci.yml` and `.github/workflows/screen-tests.yml`: only if a workflow that compiles the app lacks the API 37 compile platform; do not change the emulator image.
- `plan/open-items.md`: close item 31 only if fresh lint confirms the AGP notice it tracks is resolved.
- `CLAUDE.md` and generated `.github/copilot-instructions.md`: update the known lint findings only to match the verified result; regenerate the copy, never edit it directly.
- `spec/spec.md`: close C33 only after compatibility and required CI evidence pass.
- `plan/plan.md` sections 2, 4, 11 and 12; this iteration file.
- No new tests are planned for version-only changes. Add a focused test only if implementation uncovers a specific regression.

## 6. Order of work
Each numbered step ends with the repository's fresh style check, build, unit tests and lint, plus `:app:compileDebugAndroidTestKotlin`; report real output and wait for your go-ahead before the next step. Do not commit until the step is green and you approve its proposed commit.

1. **Local work complete; largest-font phone check unconfirmed:** capture the main baseline, verify the Dependabot inventory and exact heads, merge the four verified heads locally, set compile API 37.1 and versionCode 58, and run local checks. The four reported phone checks passed: app opens, data remains, About shows 1.4.0-dev.58, and Overall/Cash are usable. Do not claim a largest-font check; the current release plan relies on CI screen tests and the release-build phone checks. The changes are in commit 450e30b; nothing was pushed.
2. After this plan revision is approved, complete AC-09, AC-39 to AC-42 and AC-65/70 on the currently installed ATS Dev 1.4.0-dev.58 with test data. The four previously reported smoke checks do not substitute for these criteria. Run the required local checks, report the results, and wait for your go-ahead.
3. Set versionName to 1.4.1 and versionCode to 59 (or higher if the installed-build inventory requires it). Keep minSdk 33 and targetSdk 37. Run all local style, build, unit-test, lint and androidTest-compilation checks; compare test counts, lint findings and APK contents. Do not install the debug build with code 59 before the release: the signed release must be higher than every installed build, including ATS Dev 58. The current ATS Dev remains on the phone; CI exercises the updated debug build. Stop with the step report and proposed commit; wait for approval.
4. At your explicit request on 2026-12-07, push the branch once and create one non-draft PR to `main` with reviewer `msfsgh`. Proposed title: `Iteration 49: Dependabot updates and productive release 1.4.1`. Include the four Dependabot PR heads, API 37.1 compatibility, version 1.4.1 / code 59, local checks and the fact the signed release remains after merge. Then watch CI in the background: build, unit tests, lint, all three screen-test shards, release build and release class check. Do not merge, delete branches or re-run a failed shard without your approval.
5. After the iteration PR is merged, complete the Deploy review and follow plan/release.md for the 1.4.1 release. Confirm the installed-build versionCode requirement, tag the main merge commit, verify the release workflow, sign and verify the APK, make and retain the required backup, install over the existing productive app, and complete AC-35, AC-38 and AC-64 on the release build. The owner performs the tag, signing, install and publication. The release record is a separate follow-up PR, as required by the release process. No release command or remote action by me.
6. **AC-38's first complete 1.4.1 phone check, after CR12 merges:** on the signed 1.4.1 daily app, back up, make a buy, make a sell, restore that backup (replacing the test trades), then back up again. Read the system log for the app's exact UID throughout. Do not enter other data between the first backup and restore. Record only sanitized results. Keep iteration 49 at Deploy until this check is recorded; its merge record closes on that result. No CR12 implementation is done in 49; this check is performed after iteration 50 merges.

## 7. Stubs
None.

## 8. Risks
1. CI may not have the API 37 compile platform needed by `minorApiLevel = 1`. Verify the package in the actual workflows; install the compile platform if absent, without changing the screen-test emulator image.
2. The Compose BOM can affect layout even without app source changes. The three screen-test shards and the ATS Dev smoke check must pass; preserve the existing user data and do not release this change.
3. If the combined branch or selected AGP cannot compile against API 37.1 while preserving minSdk 33 and targetSdk 37, stop and ask as required by C33.
4. The source Dependabot PRs remain open until you merge the iteration PR. Their status and any branch cleanup must be confirmed on GitHub after your action.
5. Local validation cannot establish the iteration PR's CI status; keep C33 Approved until that evidence is available.
6. VersionCode 58 is installed for ATS Dev. The proposed release code is 59, but recheck every installed build before release; the signed release must be higher than all of them.
7. Release installation and signing are owner-controlled under plan/release.md. Preserve the existing signing certificate and user data; stop if any backup, signature, install or smoke check fails.

## 9. Proof
- On each local step, run with `--rerun-tasks`: `.\gradlew.bat spotlessCheck`, `.\gradlew.bat :core:assemble :app:assembleDebug`, `.\gradlew.bat :core:test :app:testDebugUnitTest :app:testReleaseUnitTest --tests "*BackupDueReleaseTest"`, `.\gradlew.bat :app:lintDebug`, and `.\gradlew.bat :app:compileDebugAndroidTestKotlin`. Record test totals from result files and confirm the lint report timestamp is fresh.
- If `CLAUDE.md` changes, run `bash .github/scripts/copilot-instructions.sh generate`, `bash .github/scripts/copilot-instructions.sh check`, `bash .github/scripts/copilot-instructions-test.sh`, and `bash .claude/hooks/hooks-test.sh`.
- On the iteration PR created at your request, verify required CI, count all screen tests across the three shard artifacts, and verify the release class check. Read current PR state; do not push again, merge, delete branches or rerun a failed shard without your approval.
- On the currently installed ATS Dev 1.4.0-dev.58 with test data, complete AC-09, AC-39 to AC-42 and AC-65/70. AC-35 data retention and the four focused smoke checks were reported as passed; they do not substitute for these standing checks. Do not install a debug APK with code 59 before the productive release.
- After the iteration PR merges, follow plan/release.md. For the productive app, check AC-35 and AC-64, and complete AC-38 on the release build: verify encrypted traffic only to the selected source with no record data, and inspect the UID-filtered system log during a buy, sell and restore. The owner performs the gated release commands and publication; inspect results without exposing record data.
- Report `git diff --stat`, `git diff --check`, document line/byte counts and SHA-256, and raw CR/LF counts. Compare APK dex entries/sizes before and after as a diagnostic; a dependency-version change alone does not justify a release.

## 10. Research
- Android AGP 9.5 release notes and the AGP 9.5 `CompileSdkSpec` / `CompileSdkReleaseSpec` reference were checked on 2026-12-07. Their URLs are recorded in the session evidence; no new web research is planned.

## 11. Decisions (Build)
- Decision 1 (2026-12-07, your A): all four active updates and the compile-SDK alignment are one iteration.
- Decision 2 (2026-12-07, your A): integrate the verified Dependabot PR heads into the single iteration branch so their commits become ancestors of the iteration PR.
- Decision 3 (Design, 2026-12-07): compile against API 37.1 or later and preserve minSdk 33 and targetSdk 37; stop if not feasible.
- Decision 4 (original plan, 2026-12-07; superseded by the requested plan revision): versionCode rises for each installed build; the debug build becomes 58 / `1.4.0-dev.58`, while the release versionName remains `1.4.0` and no release is made.
- Decision 5 (2026-12-07, your A): include a productive 1.4.1 PATCH release with proposed versionCode 59; keep ATS Dev code 58 installed until release so code 59 remains higher than every installed build; the release-record PR follows plan/release.md.
- Agent: Copilot, as named in this file's header.

## 12. Wording to approve
None. No user-facing wording is changed.

## 13. Status and notes
- The original plan was approved 2026-12-07. The owner requested a productive release in the same iteration; the revised plan was approved 2026-12-07 (your A). Step 2 standing checks and Step 3 local checks pass. The owner authorized one push and one PR creation with reviewer `msfsgh`; no remote action had occurred when this plan revision was recorded.
- Main baseline: CI, Push on main and Screen tests all passed on commit e59b84e (runs 47749537878, 47749537627 and 47749537972). Iteration 48 records 1,671 unit tests and 272 screen tests on main.
- Current PR inventory: only #259, #258, #238 and #237; no open Dependabot-related issues or security alerts. Current heads verified and merged locally: #258 88c7eba (merge fe501df), #259 190cde7 (merge 7b06e3b), #238 6a7ea8e (merge 5555776), #237 00152d0 (merge a9263cb). Remote PRs/branches remain open and untouched.
- The API 37.1 SDK platform was installed automatically by the local build. No CI workflow change made; the iteration PR must verify the hosted runner can resolve it.
- Local final checks after versionCode 58: core/debug build green (42s); 1,671 unit tests, 0 failures/errors, 1 skipped (core 589, debug 1,081, release 1); spotlessCheck green (16s); lint green (1m 19s), fresh report 2026-12-07 13:33:50 with 7 findings; `compileDebugAndroidTestKotlin` green (37s). Copilot-instructions check, instruction tests and hook tests passed.
- Lint resolved the AGP, Compose BOM and serialization notices. The 7 current notices and new Compose deprecation warnings are recorded in CLAUDE.md; item 31 is fixed on this branch, awaiting the owner's merge.
- The installed debug output is versionCode 58 / `1.4.0-dev.58`. APK size changed from 45,754,165 to 49,368,220 bytes (+3,614,055, about 7.9%); dex entries changed from 11 to 12. The previous and new dex entries were compared; no app source files changed, so no source class was expected to be added. The increase is likely from the updated libraries; the release APK size remains unverified. The next signed release must use a versionCode higher than 58 (plan/release.md section 2).
- The four focused ATS Dev smoke checks passed (your A). On 2026-12-07, you reported all Step 2 standing checks (AC-09, AC-39 to AC-42, AC-65/70) as okay on the installed 1.4.0-dev.58; detailed per-check notes were not provided. The revised plan adds the 1.4.1 productive release and its release-build checks; the debug build with code 59 must not be installed before the release, which is proposed as code 59.
- Step 2 local checks after the plan update: spotlessCheck passed (20s); core/debug assemble passed (1m 4s); unit tests passed (1,671 total: core 589 with 1 skipped, debug 1,081, release 1; zero failures/errors, 59s); lint passed (7 findings, fresh report 2026-12-07 15:54:00, 1m 18s); `compileDebugAndroidTestKotlin` passed (35s).
- Step 3 after setting versionName 1.4.1 and versionCode 59: spotlessCheck passed (22s); core/debug assemble passed (44s); unit tests passed (1,671 total, 1 skipped, zero failures/errors, 57s); lint passed (7 findings, fresh report 2026-12-07 16:03:48, 1m 19s); `compileDebugAndroidTestKotlin` passed (35s). The debug APK metadata is `1.4.1-dev.59`, versionCode 59, package `app.ghghorg.atsassets.debug`; it was not installed. APK size is unchanged at 49,368,220 bytes and all 12 dex entry sizes match the pre-change APK. No release APK was built locally.
- At the end of Step 3, the work was local only: hosted CI, the release APK/class check, and the 1.4.1 production release were pending; no remote action had occurred yet.
- Iteration PR #268 merged as b03d5862cec27ad4c4022a220c638b3f7536563f. Main CI and screen tests passed; the four Dependabot PRs #237, #238, #258 and #259 merged.
- Productive release (2026-12-07): signed tag v1.4.1 points to b03d5862cec27ad4c4022a220c638b3f7536563f; signature verified. Release workflow 47786620441 passed version check, release build and class check. The signed APK passed certificate, alignment and package/version checks; SHA-256 9FF8E0F7C9BD017F13D61DACCAE0E1E8D230923E0D8B4494FBB4DC251EEF93BE. mapping.txt SHA-256 BB98A7C1118FFDFAB6070BB4D094555AA5D385563CB44CA5F7212A53BA8AFCF2. Installed over 1.4.0 with versionCode 59; uid 10455 retained. AC-64 passed by your report (unlock, figures, holding, price update, backup export). Schema 16 and backup format 1 unchanged.
- AC-38 partial check (2026-12-07): after `adb devices` confirmed the phone and `pm list packages -U` returned uid 10455 for the exact release package, `adb logcat -d -v time --uid=10455` captured the smoke-check window (17:19:52 to 17:22:03 +08:00). The timestamped message bodies had no currency/decimal-like matches, quote/Finnhub/key-related terms or crash indicators. This is not the required buy/sell/restore Logcat check and does not verify network traffic; AC-38 remains unverified.
- Release notes wording approved; the GitHub Release v1.4.1 was published 2026-12-07 (owner report). Release-record PR #269 merged as 098aac8348325f8c5624111baf9e3017200c9048.
- CR12's accepted Build belongs to iteration 50. After it merges, 49's only remaining work is the first AC-38 check on 1.4.1 described in step 6; the merge record must wait for that result.
- Step 6, AC-38 on 1.4.1 (2026-12-08, by plan/release.md step 10; Claude Code, as Copilot had reached its credit limit; iteration 50 decision 7). Iteration 50 merged as 4cd471e first, main green. `adb devices` listed the phone; `pm list packages -U` gave uid 10455 for the exact id `app.ghghorg.atsassets` (ATS Dev 10448, not used). You wrote a terms file of 10 lines in the scratchpad (the test buy's and sell's values, each portfolio's name, held tickers, the Cash balance in both forms, the key's last 4 characters); I did not read it.
  - First run, not counted: the log was cleared at 16:05:18 and dumped at 16:11:56 (`logcat -d`). All 10 terms 0, no crash line; but the phone's `main` buffer (256 KiB, all apps) then reached back only to 16:10:49, so the app's lines of most of the sequence were lost, while the dump's first line (16:06:08, from the `system` buffer) looked early enough. The dump was deleted. plan/release.md step 10 now uses a live capture and explains why.
  - Second run, counted: the log cleared and a live capture (`logcat -v time --uid=10455`) started at 16:13:21, stopped at 16:16:48 after your second backup. You did the backup, a buy, a sell, the restore of that backup and a fresh backup, and the Cash balance and each portfolio's cost matched before and after ("done, figures matched"). The capture held 316 lines (16:13:50 to 16:16:28), no "chatty", "expire" or "dropped" notice; levels D 233, I 69, W 11, E 3 (all three `BiometricPromptCompat`, the unlock prompt); tags WindowOnBackDispatcher 180, ImeTracker 50, InsetsController 34, VRI[MainActivity] 16, Surface 10, System 9, AssistStructure 4, BiometricPromptCompat 3, HWUI 3, AutofillManager 3, floating_toolbar 2, ghorg.atsassets 1, libbinder.BpBinder 1. Terms 1 to 10: 0 matches each. Crash lines (`FATAL EXCEPTION`, `AndroidRuntime`): 0; no crash occurred. Self-test: the same search found a present tag 180 times.
  - Both files (the capture and the terms) were deleted after the counts. AC-38's traffic part was shown by iteration 50 (code, request tests, CI run 47997295990's release APK manifest check), not on the phone (spec v14, C34). 1.4.1 has no explicit cleartext attribute and relies on targetSdk 37's default (an unverified reading); the attribute ships with the next release.
  - AC-38 passed for 1.4.1. Iteration 49 done.
