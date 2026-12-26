# plan/iterations/53-design-system-1-8.md

Stage: Build. Status: approved 2026-12-26 (your A); in progress on iter-53-design-system-1-8 from main (655d9df). Agent: Claude Code. Built and released in one iteration, with two pull requests (CR15 Outcome 6; CLAUDE.md section 6): the build with the version raise, then the release's records.
Source: plan.md section 4 (row 53); intent/intent-cr-15-design-system-1-8.md (CR15, accepted 2026-12-26); spec/spec.md v17: C30, C40, C41, C42, section 6 (Visual design, Accessibility (4) and (5), Number format and color), 14 (K9), AC-35, AC-38, AC-61, AC-63, AC-64, AC-73, AC-84; plan/release.md. "My reading" is an interpretation, not a test.

## 1. Outcome
Your app is the signed release 2.2.0, built on the Corporate Design System v1.8.0 with its finance pack. You see new colors on the three status icons (a notice's info, a warning's triangle, a finished result's check) and a slightly different error bronze; nothing else in the look changes. Your data is kept; the schema (18) and the backup format (2) do not change.

## 2. Spec refs
- C30: the pin, the finance pack as part of what ATS takes, a missing pack file fails the build. C40: no endorsement mark and no placeholder. C41: the triangle only for warnings, the circle with an exclamation mark only for errors, only an error colors its words or its outline. C42: section 6 wins over the frozen drawings for the error color and the three status icons.
- Section 6, Visual design (4): the status icons' colors, the icon only. Number format and color: the error bronze. Accessibility (4): 3 to 1 for icons, 4.5 to 1 for text.
- K9: the theme is built from the token files and the finance pack; a screen sets no color, size or icon of its own.
- AC-84 (the whole iteration), AC-61 (e), AC-73.
- The release: AC-35, AC-38, AC-63, AC-64, C17, C21, C22; plan/release.md.
- Standing checks: AC-09, AC-35, AC-39 to AC-42 on the development app (CLAUDE.md section 7).

## 3. Out of scope
- The endorsement mark (C40; its own change request).
- The core's other old token names (for example gold and slices 1 to 6) and new names for the icon drawables, until the design system's v2.0.0 (CR15, Not in this change).
- Dependency updates (#281, #282, the lint notices) and the Dependabot alerts.

## 4. Analysis (2026-12-26, by reading the code and the signed tag v1.8.0, commit acca6ba, without running its code)
- Colors: 47 on v1.0.0; none is gone, and only `error` differs when the core is read through the pack's palette (60 slots). 15 roles are new. Without the palette, page, card, float, divider, text-secondary, icon-chevron and dark band differ too (the brief).
- The pack's own values equal the core's old ones: gain, loss, gain-on-summary, loss-on-summary, cash (the old slice-cash), donut size 168, ring 30, swatch 16, gap 2 and ratio-width 64.
- The core's 132 sizes and type values and both card shadows: unchanged, 22 added. The icon index lists the same 24 icons in the same order; every SVG and font file is unchanged, and the pack's briefcase, chart-pie and wallet are the core's files byte for byte.
- The generator (app/build.gradle.kts:158-335) takes every token of type color, follows references with no limit, and names a color by its text after `color.`; a hue or slot name holds a dot, which does not compile. A build script's code cannot be called from a unit test.
- design-pin.sh runs a tag's checks in a scratch repository without a HEAD; v1.8.0's release-files.test.mjs reads files at HEAD (`committedBlob`).
- Reads of the old names in the app: AllocationParts.kt, DayLineView.kt, NetWorthChart.kt (the chart's height is the donut's size), PortfolioScreen.kt, SplitScreen.kt, theme/Color.kt. The three status icons are each tinted in one place (design/Messages.kt).
- Contrast (worked out here): the tightest are the light info icon on a card, 3.06 against 3, and the dark error text on a layer, 4.57 against 4.5.

## 5. Files
- .github/scripts/design-pin.sh and design-pin-test.sh; design/ (written by design-pin.sh only).
- buildSrc/ (new): the generator (moved from app/build.gradle.kts) and its unit tests; build.gradle.kts (the style check covers buildSrc/); .github/workflows/ci.yml (runs its tests).
- app/: build.gradle.kts, the six files of section 4 that read old names, design/Messages.kt; TokenFilesTest, ThemeTokensTest, IconFilesTest; the screen tests that name an old token or check a status icon.
- Documents: this file; plan.md (sections 2, 4, 11 and 12); CLAUDE.md (commands, pitfalls) and its Copilot copy.

## 6. Order of work
Each build step ends with spotlessCheck, build, tests and lint, all with --rerun-tasks, plus `:app:compileDebugAndroidTestKotlin`, and the report. Tests first and shown red for every behaviour step. Each green step is held as its own tree and committed later, one commit per step (your instruction, 2026-12-26).
Pull request 1 (the build and the version raise):
1. This file and the plan.md lines. Baseline run.
2. The pin script (C30): a failing case first in design-pin-test.sh (a tag on a commit whose own check reads HEAD), then design-pin.sh gives the scratch repository a HEAD at the tag's commit after the signature check. The signature check stays as it is.
3. The generator moved to buildSrc/ with no change in behaviour, its tests run by the test command and CI. Proof: DesignTokens.kt identical byte for byte to step 1's.
4. The generator's rules, tests first: no hue or slot in the theme; the pack's palette over the core's slots; the pack's own colors and sizes under their own names (`financeGain`, `financeDonutSize`); a loop or a missing reference stops with a message naming the token. With no tokens/finance/ (v1.0.0) the core alone is read, and DesignTokens.kt stays identical.
5. The pin raised with `design-pin.sh refresh v1.8.0`, in one step with TokenFilesTest (spec section 6's values, through the pack), ThemeTokensTest and IconFilesTest (the pack's three icons), and the end of step 4's exception: a missing pack file stops the build. Proof: `design-pin.sh check`; every value of v1.0.0 kept but `error`; the generated colors equal to an independent reading of the tag.
6. The app takes gain, loss, both on the summary card, cash, the donut's sizes and the ratio field's width by the pack's names; a search shows no read of their old names in app/src/main.
7. The three status icons in their status colors (section 6, Visual design (4)), with screen tests (AC-61 (e)).
8. versionCode 62 and versionName 2.2.0 (MINOR: a change of style only). `release-version-check.sh` dry run.
9. The phone check on ATS Dev, installed over `2.1.0-dev.61`: data kept (AC-35); each screen with a status icon or an error; gain and loss, cash's slice, the donut, the chart; light and dark (AC-73); the largest font; TalkBack; Logcat by uid clean.
10. The Deploy review against the spec refs, findings by severity; the pull request draft.
Release (plan/release.md section 2, after pull request 1 is merged):
11. The Deploy review since v2.1.0, the tag message and the release notes for your approval.
12. You: the tag `v2.2.0` on main's merge commit, signed and pushed; release.yml read by me.
13. You: the APK signed; I check it (C21).
14. You: a backup on 2.1.0 and the figures noted; `adb install -r` over 2.1.0 (C17, AC-35); the smoke check (AC-64); the AC-38 log check.
15. You: the GitHub Release `v2.2.0` with the approved notes.
Pull request 2 (the records):
16. This file's records, plan.md section 11 and the change log, CLAUDE.md's lines that change; then the merge record.

## 7. Stubs
Step 4 reads the core alone while design/tokens/finance/ does not exist; step 5 ends that.

## 8. Risks
1. buildSrc/ is new in this project. Gradle 9.9.4 on Java 25 should build it and run its tests; not tried before step 3. If it does not work, I stop and ask (decision 2).
2. The core's colors read without the pack are grey surfaces and red errors. Steps 4 and 5 test it, and the phone check looks at every screen.
3. The screen tests run in CI only, so steps 6 and 7 are not fully proven before the push.
4. The light info icon has little room (3.06 against 3): a later change of its color or of the card's needs the contrast worked out again.
5. The release: an R8 fault shows only when the release runs (C23). A rollback to 2.1.0 needs no schema or backup route, as neither changes.

## 9. Proof
- Commands: CLAUDE.md section 3's, all with --rerun-tasks, buildSrc's tests, and `:app:compileDebugAndroidTestKotlin`. Test totals from the result files. The screen tests on the pull request, counted from the three shard artifacts.
- DesignTokens.kt compared between steps; the APK's dex sizes compared with the previous build before the install (CLAUDE.md section 6).
- The phone check (step 9) and the release (steps 12 to 15) as listed.

## 10. Research
v1.8.0 of the design system, fetched 2026-12-26 with your word (the check for CR15's Outcome 2): `git verify-tag` good, commit acca6ba, tree 07adaf3. Step 5 fetches it again through design-pin.sh. No other service is called.

## 11. Decisions (Build)
- Decision 1 (2026-12-26, your A): the generator reads the pack's pinned files. Not chosen: B, the release's finished JSON files (a second source the pin does not check); C, Android resources (replaces the Kotlin theme). Test run time: no real difference; APK size: A and B the same, C not measured.
- Decision 2 (2026-12-26, your A): the generator lives in buildSrc/ with unit tests. Not chosen: B, it stays in app/build.gradle.kts, where the loop and missing-file rules can be tried by hand only. Test run time: some seconds more per fresh run (measured in step 3); APK size: none.
- Decision 3 (2026-12-26, with your approval): the net worth chart's height keeps following the donut's size, now by the pack's name; 168, unchanged.

## 12. Wording to approve (D9)
None planned: no text changes.

## 13. Status and notes
- Approved 2026-12-26 (your A). Plan and Design (CR15, spec v17, CLAUDE.md section 5) held as step 0's tree.
- Step 1 (2026-12-26): this file and the plan.md lines. Baseline, all with --rerun-tasks (spotlessCheck, build, tests, lint, `:app:compileDebugAndroidTestKotlin`), green in 2 m 28 s: core 640 tests (1 skipped), app debug 1,190, app release 1; 303 `@Test` lines in androidTest; lint 5, the listed ones; the debug APK 50,408,236 bytes, 12 dex files (classes.dex 18,905,824, classes6.dex 267,056, classes8.dex 3,136,232, classes11.dex 14,096,020); DesignTokens.kt SHA-256 24BA38B2…712CF5.
- Step 2 (2026-12-26): the pin script (C30). Test first (design-pin-test.sh: a made-up tag on a commit whose own check reads `HEAD:README.md`), shown red ("invalid object name 'HEAD'", 32 passed, 2 failed); then design-pin.sh points the scratch repository's HEAD at the tag's commit, after the signature check, which is unchanged. 34 passed, 0 failed, on this PC and with the runner's git settings (no global or system config). Full run with --rerun-tasks green in 1 m 32 s: core 640 (1 skipped), app 1,190, release 1; lint 5; the APK equal to step 1's (SHA-256 E80544D0…B0A752C).
- Step 3 (2026-12-26): the generator in buildSrc/ (decision 2): `DesignTokensKotlin` and `TokenFile`, their text moved from app/build.gradle.kts, with three line wraps ktlint asks for there and imports; app/build.gradle.kts keeps the task's registration. buildSrc/ uses `kotlin-dsl` and the project's version catalog (JUnit only); the style check covers it; `:buildSrc:test` runs in CI's unit test step and in CLAUDE.md's test command. Risk 1 did not come true: Gradle 9.9.4 on Java 25 builds it and runs its tests. TokenFileTest (2) pins the behaviour before the change. Proof: DesignTokens.kt SHA-256 24BA38B2…712CF5 and the debug APK E80544D0…B0A752C, both equal to step 1's. The first run failed on the style check only (the wraps), fixed by hand. Full run with --rerun-tasks, from here on with --parallel, green in 1 m 52 s: buildSrc 2, core 640 (1 skipped; no timing check measured again), app 1,190, release 1; 303 `@Test` lines in androidTest; lint 5.
- Step 4 (2026-12-26): the generator's rules (C30, AC-84; decision 1). Tests first (TokenFileTest, +7), shown red (compile: no `readTheme`, `readBase`, `hex`, `colorRoles`). `TokenFile.readTheme` puts the pack's palette over the core's slots (a name that is no slot of the core is refused) and adds the pack's own colors; `readBase` adds its sizes; `colorRoles` leaves out hues and slots, the core's and the pack's, and names a pack's role after the pack (`finance.color.gain` is `financeGain`); a reference to no token, and references that do not end, each stop with a message naming the token; a missing pack file stops with its name. With no tokens/finance/ the core alone is read, until step 5. Proof on v1.0.0: DesignTokens.kt (24BA38B2…712CF5) and the debug APK (E80544D0…B0A752C) equal to step 1's. Full run with --rerun-tasks green in 1 m 59 s: buildSrc 9, core 640 (1 skipped), app 1,190, release 1; 303 `@Test` lines in androidTest; lint 5.
- Step 5 (2026-12-26): the pin raised to v1.8.0 (C30, AC-84). Tests first, against v1.0.0, shown red (8 of 22 in ui.theme: no finance pack): PinnedTokens (new, a reading of the pinned files through the pack that does not use the generator's code), TokenFilesTest (spec section 6's values with the new `error`, the status colors and the pack's gain and loss; the pack's own values equal to the core's old names; the contrast rules of AC-84, worked out in the test), ThemeTokensTest (no hue or slot expected; the pack's names), IconFilesTest (the pack's three icons equal the ones the app ships). `design-pin.sh refresh v1.8.0`: the signature good, the tag's own checks passed, tree 07adaf3, commit acca6ba, as read for CR15; `check`: 71 files equal. Step 4's exception ended: a missing pack stops the build (TokenFileTest `withoutAPack_theCoreAloneIsRead`, which pinned the exception, became `withoutAPack_theBuildStops`). Proof: DesignTokens.kt against step 4's: 47 colors, 74 sizes, 14 type roles and both card shadows kept, `error` alone changed (light #7F5714, dark #B7A182); 20 colors and 27 sizes added. Full run with --rerun-tasks green in 2 m 26 s: buildSrc 9, core 640 (1 skipped; one timing check, history, measured again and passed at its second try, probably from the tasks beside it: from here core's tests run alone first), app 1,194 (+4), release 1; 303 `@Test` lines in androidTest; lint 5. The debug APK 50,424,620 bytes (+16,384); classes7.dex 522,568 to 528,556, every other dex the same size.
- Step 6 (2026-12-26): the pack's names (C30, AC-84). Test first (ThemeTokensTest `theApp_takesThePacksValues_byThePacksNames`: no source of the app reads the core's old name of a value the pack holds), shown red with the 16 reads in six files; then AllocationParts, DayLineView, NetWorthChart, PortfolioScreen, SplitScreen and theme/Color.kt take `financeGain`, `financeLoss`, both on the summary card, `financeCash`, the donut's four sizes and `financeFieldRatioWidth`. The values are the same, so nothing looks different. Three screen tests name the new roles (MoneyListsDesignTest, OverviewDesignTest, QuoteLineScreenTest); compiled here, run in CI. Full run with --rerun-tasks green in 2 m 34 s (core's tests alone first, then the rest with --parallel): buildSrc 9, core 640 (1 skipped; no timing check measured again), app 1,195 (+1), release 1; 303 `@Test` lines in androidTest; lint 5; DesignTokens.kt equal to step 5's (667E4480...7F3A4B); the debug APK 50,424,620 bytes, classes8.dex 3,136,232 to 3,136,296, every other dex the size of step 5's.
- Step 7 (2026-12-26): the status icons (section 6, Visual design (4); C41; AC-61 (e); K9). In design/Messages.kt a notice's info takes `statusInfo`, a warning's triangle `statusWarning` and a finished result's circle-check `statusSuccess`, the icon only; their words stay in the text color, and a progress row's check keeps the icon color. Screen tests in ComponentsDesignTest (+2, light and dark): each icon's drawn pixels hold its own color and none of the others', the icon color's or the error's, and the words are in the text color. They were not shown red: screen tests run in CI only, so here they are compiled, not run; the pull request's run is their proof. Full run with --rerun-tasks green in 2 m 37 s: buildSrc 9, core 640 (1 skipped; no timing check measured again), app 1,195, release 1; 305 `@Test` lines in androidTest (+2); lint 5; DesignTokens.kt unchanged; the debug APK 50,424,620 bytes, classes6.dex 267,056 to 267,180, every other dex the size of step 6's.
- Step 8 (2026-12-26): versionCode 62, versionName 2.2.0 (MINOR, CLAUDE.md section 4: a change of style only). `release-version-check.sh` dry run: v2.2.0, 62 above v2.1.0's 61. The script checks CI runs (design-pin.sh check, 71 files; design-pin-test.sh, 34 passed; the Copilot copy and its test) passed. Full run with --rerun-tasks green in 2 m 43 s: buildSrc 9, core 640 (1 skipped; no timing check measured again), app 1,195, release 1; 305 `@Test` lines in androidTest; lint 5; the debug APK 2.2.0-dev.62, 50,424,620 bytes, every dex the size of step 7's, SHA-256 791A09E1...D44CD3. The screen tests need the push, so steps 0 to 8 are proposed as nine commits, one per step.
