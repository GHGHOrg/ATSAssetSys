# plan/iterations/50-ac38-check-method.md

Stage: Build. Status: Approved 2026-12-08; steps 1 to 4 complete (step 4's runner proof on pull request #271, CI run 47997295990); step 5's records written, awaiting your approval of its commit. CR12 implementation files were started before this plan was approved and carried uncommitted from iteration 49. Agent: Copilot (steps 1 and 2, step 2 committed as bb6eebf); Claude Code from step 3's commit on (Copilot's monthly credit limit, your decision 2026-12-08; decision 7).
Source: intent/intent-cr-12-ac38-check-method.md (accepted revision 2); spec/spec.md v14, C34 and AC-38 (approved).

## 1. Outcome
Establish AC-38's accepted method: prove the traffic part from request-building code, focused tests and CI; check the release manifest and the reviewed release runtime-classpath module dependencies in CI; and make the UID-filtered log/crash check a hand check on the signed app at each release.

The first phone check is on the already-installed signed 1.4.1 app, after this iteration is merged. It belongs to iteration 49's Deploy stage and is not performed in this iteration.

## 2. Spec refs
- C34 and AC-38, spec v14.
- Spec section 9: no amounts, tickers, quantities, notes, portfolio names or price-key content in requests or logs.
- AC-38 requires the phone log/crash check at every release; the accepted method replaces a traffic capture with code, tests and CI evidence.

## 3. Scope and limitations
- Audit every request the app builds. Tests cover HTTPS, the allowed host/path/query, request parameters, headers (including the token header), and redirect behavior using synthetic values. Add only missing cases; do not change request behavior.
- CI checks the effective manifest of the newly built release APK. The signed 1.4.1 APK has no `usesCleartextTraffic` attribute. My reading, not verified against Android documentation, is that targetSdk 37 relies on a platform default that denies cleartext. The explicit `android:usesCleartextTraffic="false"` attribute is added now and first ships in the next release; it changes that APK's manifest, even though no runtime behavior change is intended.
- The manifest guard rejects any `android:networkSecurityConfig` attribute. It must not pass based only on `usesCleartextTraffic="false"` when a network security configuration could take precedence.
- The library allowlist is generated from Gradle's resolved `releaseRuntimeClasspath`, not inspected from the APK. It lists module coordinates; non-module dependencies, including file dependencies, are skipped. Do not describe this as an APK contents scan or as proof about skipped dependencies.
- No traffic capture, release signing, tag, install, or phone check in iteration 50. No change to the already accepted spec or CR12 intent.
- Iteration 49 remains at Deploy. After this iteration merges, its only remaining work is the first AC-38 phone check on 1.4.1: back up, buy, sell, restore that backup, then back up again, while reading the app's system log by its exact UID throughout. Keep the merge record open until that result is recorded.

## 4. Files
- `app/src/test/java/app/ghghorg/atsassets/prices/finnhub/FinnhubSourceTest.kt`: only if the request audit finds a test gap.
- `app/build.gradle.kts`: expose resolved release runtime-classpath module coordinates for the allowlist test.
- `app/src/main/AndroidManifest.xml`: explicitly deny cleartext for the next release APK.
- `app/src/test/java/app/ghghorg/atsassets/ui/LicenceListTest.kt`: compare the release runtime-classpath groups and exact module coordinates; correct the line 9 comment to name the `runtimeLibraries` task, not `runtimeGroups`.
- `app/src/test/resources/ac38-allowed-release-libraries.txt`: reviewed module-coordinate allowlist.
- `.github/scripts/release-ac38-check.sh` and `.github/scripts/release-ac38-check-test.sh`: effective release manifest policy and focused tests, including rejection of a network security configuration.
- `.github/workflows/ci.yml`: verify `apkanalyzer` exists and is executable on the runner before using it; run manifest policy tests and inspect the release APK. Ensure the file ends with a newline.
- `plan/iterations/49-dependabot-resolution.md`: the Deploy record correction was made during planning—original release step 5 preserved, AC-38 phone check added as step 6. Name this record change in the iteration 50 PR description.
- `plan/open-items.md`: close item 39 only after the method's request tests and CI proof pass; retain any limitation that the classpath list is not an APK inventory.
- `plan/plan.md`: record the method and item 39's proof condition.
- `plan/release.md`: add the AC-38 phone/log step for every release.
- `CLAUDE.md`: section 5 lists spec v14, CR11 and CR12; section 7 includes AC-38 among each release's checks. Regenerate `.github/copilot-instructions.md`; never edit the generated copy directly.

## 5. Order of work
Each numbered step ends with the fresh style check, build, unit tests, lint and Android-test compilation required by CLAUDE.md section 8. Report the actual output and wait for your go-ahead before starting the next step. Do not run `assembleRelease` without its normal explicit approval.

1. Audit `FinnhubSourceTest` against every app-built request. Add only missing focused assertions for the URL, parameters, headers and redirect; run the focused request tests and the required fresh local checks.
2. Record that 1.4.1 has no explicit cleartext attribute. Mark the claim that targetSdk 37's platform default denies cleartext as my reading, not verified; no Android documentation fetch is included. Add the explicit false attribute for the next release and extend the script to reject `networkSecurityConfig`. Test false, true, absent, and network-security-config cases; exercise the installed local `apkanalyzer` against the rebuilt debug APK. Hosted-runner analyzer proof is handled in step 4. Run the required fresh local checks.
3. Inventory the actual `releaseRuntimeClasspath` output. Confirm that the allowlist compares module coordinates and that non-module/file dependencies are excluded. Fix the stale `runtimeGroups` comment, preserve the existing About group check, and run the focused allowlist test and required fresh local checks.
4. Wire the script tests and release APK manifest check into CI after release assembly. Confirm the workflow has a final newline. Validate the script tests locally and verify in the CI run that `apkanalyzer` is present and the built APK manifest has the expected policy. The hosted-runner proof was moved from step 2 to this step (plan change approved 2026-12-08) and is mandatory before step 4 is complete. Run the required local checks.
5. Record the approved method and the limitation of the runtime-classpath allowlist in plan.md; close open item 39 only after request tests and CI proof pass. Add the release phone/log procedure to plan/release.md. The iteration 49 Deploy record was corrected during planning by preserving its original release step 5 and adding the post-CR12 phone check as step 6; do not repeat that edit. Name it in the iteration 50 PR description. Update CLAUDE.md sections 5 and 7, regenerate and check `.github/copilot-instructions.md`, and run the instruction and hook tests. Run the required local checks.
6. Review CI and the completed changes against C34 and AC-38. Do not perform the phone check here. Hand off to iteration 49, which remains at Deploy until the owner completes and records its 1.4.1 phone check after this iteration merges.

## 6. Stubs
None.

## 7. Risks
1. The 1.4.1 APK predates the explicit cleartext attribute. My claim that targetSdk 37's platform default denies cleartext is an unverified reading, not an Android-documentation citation. The explicit attribute only applies to the next release.
2. A `networkSecurityConfig` could override the cleartext attribute; the CI check must reject it.
3. The library allowlist is based on `releaseRuntimeClasspath`, not the packaged APK, and skips non-module/file dependencies. CI and documentation must not overstate what this proves.
4. The GitHub Actions runner may not have `apkanalyzer` at the SDK path assumed by the script. Check actual availability and fail explicitly if missing; do not silently skip the manifest check.
5. The manual log check must use the exact installed release package UID and report only sanitized counts/message kinds. Never print or retain prohibited user data in the repository.

## 8. Proof
- Focused request and allowlist tests pass.
- The manifest script test accepts only an explicit cleartext denial with no network security configuration, and rejects missing/true cleartext settings, a configured network security file, missing APKs, and an unavailable analyzer.
- On the CI runner, prove `apkanalyzer` exists and is executable; run it against the release APK produced by that same workflow. The effective manifest must explicitly deny cleartext and have no network security configuration.
- The reviewed exact-coordinate allowlist matches the resolved release runtime classpath. State that this is not an APK inventory and file dependencies are excluded.
- Run the repository's fresh style, build, unit-test, lint and Android-test-compilation commands, plus the Copilot-instructions and hook tests after editing CLAUDE.md.
- No phone check in iteration 50. The first 1.4.1 AC-38 phone check is performed after this iteration merges and recorded under iteration 49, using its prescribed backup/buy/sell/restore/backup sequence and UID-filtered system log throughout.

## 9. Decisions
- The CR12 Build is its own iteration 50, owned by Copilot.
- The first AC-38 check on 1.4.1 runs after CR12 merges and is recorded in iteration 49; iteration 49's merge record waits for the result.
- The cleartext attribute changes the next release APK; the 1.4.1 APK has no explicit attribute. The targetSdk 37 platform-default behavior is recorded as my unverified reading.
- The manifest guard rejects `networkSecurityConfig`.
- The library allowlist describes resolved release runtime-classpath module coordinates, not APK contents; non-module/file dependencies are skipped.
- On 2026-12-08, moved hosted-runner `apkanalyzer` proof from step 2 to step 4; it remains mandatory before step 4 is complete.
- Decision 7 (2026-12-08, your A): Copilot reached its monthly credit limit (reset 2027-01-01) after committing step 2. Claude Code takes over iteration 50 from step 3's commit on, as a recorded exception to one agent per iteration (CLAUDE.md section 4). Steps 1 and 2 stay Copilot's (bb6eebf ends with Copilot's co-author line); later commits end with Claude Code's. Rejected: waiting for the reset or upgrading (B), and closing 50 at step 2 for a new iteration 51 (C).
- Decision 8 (2026-12-08, Claude Code's review of bb6eebf): release-ac38-check-test.sh runs the check as `"$check"`, which needs the executable bit; git stores every script in .github/scripts/ as 100644, so on the Linux runner each call would end in "Permission denied" (126) and the test would fail, while Windows' Git Bash ran it. The fix (`bash "$check"`, as the other script tests call theirs) is made in step 4, with the CI wiring.

## 10. Status and notes
- Approved 2026-12-08 on `iter-50-ac38-check-method`. The existing uncommitted CR12 implementation files were carried from `iter-49-dependabot-resolution`; they were started before this iteration plan was approved.
- Step 1 audit: existing tests cover lookup, quote, profile and key-check requests; exact HTTPS URLs/queries, token headers, redirect behavior and synthetic values. No test gap or test-source change was needed. Focused `FinnhubSourceTest` passed (40s).
- Step 1 fresh checks passed: spotlessCheck (19s); core assemble and debug assemble (46s); 1,672 unit tests, 0 failures/errors, 1 skipped (core 589, debug 1,082, release 1; 58s); lint (1m 26s, fresh report 2026-12-08 12:13:49, 7 existing findings); Android-test compilation (38s).
- Step 2 local implementation and checks: the effective-manifest script tests passed for cleartext allowed/denied/absent, `networkSecurityConfig`, missing APK, and unavailable analyzer. The missing-APK assertion was added in a follow-up before step 4 after review found it was absent from the initial test run; the script suite was rerun and passed. The local checker passed on `app/build/outputs/apk/debug/app-debug.apk`, built 2026-12-08 12:30:51 (file last-write time), using `D:\AndroidSdk\cmdline-tools\latest\bin\apkanalyzer.bat`; its manifest reports target SDK 37, `usesCleartextTraffic="false"`, and no `networkSecurityConfig`. The local release APK, `app/build/outputs/apk/release/app-release-unsigned.apk`, has file last-write time 2026-11-22 18:00:17; its manifest reports target SDK 37 but no explicit cleartext attribute, so it predates this change and does not verify the new policy. The hosted-runner analyzer proof was moved from step 2 to step 4 by plan change approved 2026-12-08; it remains mandatory before step 4 is complete. Fresh checks passed: spotlessCheck (17s); core and debug assemble (37s); 1,672 unit tests, 0 failures/errors, 1 skipped (core 589, debug 1,082, release 1; 54s); lint (1m 20s, fresh report 2026-12-08 12:33:06, 7 existing findings); Android-test compilation (35s). No CI run was triggered.
- Step 3 inventory: `:app:runtimeLibraries --rerun-tasks` generated 127 coordinates, exactly matching all 127 allowlist entries; every entry has `group:module:version` form. `RuntimeLibraryCoordinates.of` traverses `releaseRuntimeClasspath`, emits only `ModuleComponentIdentifier` values, and omits platform components, so project and file/non-module dependencies are excluded. The About group comparison remains in `everyGroupTheReleaseShips_isListed_andNoOther`; the stale `runtimeGroups` comment now names `runtimeLibraries` and explains the exclusion. Focused `LicenceListTest` passed (4 tests, 0 failures/errors). Fresh checks passed: spotlessCheck (20s); core and debug assemble (36s); 1,672 unit tests, 0 failures/errors, 1 skipped (core 589, debug 1,082, release 1; 54s); lint (1m 31s, fresh report 2026-12-08 13:23:02, 7 existing findings); Android-test compilation (36s).
- 1.4.1's first AC-38 phone check is explicitly deferred to iteration 49 after this iteration merges. No phone check is part of CR12.
- Step 2 committed by Copilot as bb6eebf (signed): the two scripts and the manifest attribute. Copilot then reached its credit limit; Claude Code continues from step 3's commit (decision 7).
- Step 3 committed as b964ad3 and the records as 5654f9e (both signed), after Claude Code's own fresh run of the five checks (13:34 to 13:37): 1,672 unit tests (core 589 with 1 skipped, debug 1,082, release 1; 0 failures, 0 errors; counted from the result files), lint 7 known findings (report 13:37:08).
- Step 4, local part (Claude Code): release-ac38-check-test.sh calls the check through `bash "$check"` in all three places (decision 8), and the missing-analyzer case also requires its "FAIL: apkanalyzer not found" message, so an exit 126 cannot pass it. ci.yml gains its final line break; its "Release AC-38 manifest policy" step (the script test, then the check on the release APK, after the release build) is unchanged. The script test passed (exit 0) in Git Bash, also with `GIT_CONFIG_GLOBAL=/dev/null GIT_CONFIG_NOSYSTEM=1`. Fresh checks, 13:43 to 13:47, all exit 0: spotlessCheck (16s); core and debug assemble (35s); 1,672 unit tests (core 589 with 1 skipped, debug 1,082, release 1; 0 failures, 0 errors; 52s); lint (1m 18s, report 13:46:23, the 7 known findings); Android-test compilation (33s). Not run locally: the release build and the check on a fresh release APK (the release hook asks; CI builds it). Pending: the hosted run on the pull request, which must show `apkanalyzer` found and PASS on the release APK. Committed as 3abb343 (signed).
- Step 4, runner proof: pushed once and pull request #271 created once at your request (reviewer msfsgh). All checks passed at the first attempt: Analyze (actions), CodeQL, build (run 47997295990, 7m58s), screen tests shards 0 to 2 and the count job (run 47997296004). The build job's "Release AC-38 manifest policy" step, on ubuntu-26.04 with Java 25.0.5, printed "PASS: release AC-38 manifest check accepts only explicit cleartext denial." (05:57:36) and "PASS: release APK explicitly denies cleartext traffic." (05:57:41): the runner's apkanalyzer was found and read the release APK built in that run. The screen-test artifacts were not downloaded; the count job passed. Step 4 is complete.
- Step 5, records: plan.md section 3 holds AC-38's method (with its limits and 1.4.1's missing attribute), section 2's file list names 50, section 9 item 4 names the AC-38 log check, section 11's row 50 and the change log are updated. Open item 39 closed in plan/open-items.md. plan/release.md gains step 10, the AC-38 log check at every release (appended, not inserted, so earlier records' step numbers stay right), and an AC-38 line in the release notes template. CLAUDE.md section 5 names spec v14 and CR11 and CR12; section 7 names the AC-38 log check. `.github/copilot-instructions.md` regenerated; `copilot-instructions.sh check` exit 0; copilot-instructions-test.sh 8 of 8 ok; hooks-test.sh exit 0.
