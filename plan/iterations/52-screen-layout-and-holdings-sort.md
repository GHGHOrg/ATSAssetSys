# plan/iterations/52-screen-layout-and-holdings-sort.md

Stage: Build. Status: Approved 2026-12-23 (your A); step 1 next. On iter-52-screen-layout-and-holdings-sort from main (3196a58); Plan and Design committed as 021243d. Agent: Claude Code. Built and released in one iteration, with two pull requests (CR14 Outcome 7 and Constraints; CLAUDE.md section 6): the build with the version raise, then the release's records.
Source: plan.md section 4 (row 52); intent/intent-cr-14-screen-layout-and-holdings-sort.md (CR14, accepted 2026-12-23); spec/spec.md v16: C39, 3 (Settings: the holdings sort order as app state), 4.8, 4.10, section 6 (views 1, 2, 3 and 6, Visual design (7), Accessibility, Number format and color), 8 (Restore steps, step 7; Releases and the format version), 14 (K2, K9), AC-35, AC-38, AC-45, AC-61, AC-63, AC-64, AC-73, AC-81, AC-82, AC-83; wireframes 01 (markers 2 to 4), 02 (markers 2, 7, 8, frame D), 03 (markers 4, 5, 8, 9, frame C), 06 (marker 1); plan/release.md. "My reading" is an interpretation, not a test.

## 1. Outcome
Your app is the signed release 2.1.0. Overall shows your portfolios before the allocation; Net Worth (Total) shows the composition right under the card, then the chart with Month-end collapsed until you tap it, then the breakdowns; the 1-day line on the net worth card, a portfolio's card and Holding detail's header is as large as the lines above it. A portfolio's holdings are in three columns (ticker and shares; 1-day $ and %; value with its gain/loss), sorted by a tap on a heading or a choice in its menu, one order for every portfolio, kept on the phone. Your data is kept: the schema migrates (17 to 18), and the backup format stays 2.

## 2. Spec refs
- Section 3 and K2: the holdings sort order is app state, like the last-backup moment: kept in the encrypted store, not a setting, not in the backup file.
- Section 8, Restore steps, step 7: a restore resets the order to ticker A to Z. The backup format stays 2 (C39); 2.0.0 reads 2.1.0's backups.
- View 1 (Overall): the card, the portfolio rows, then "Allocation by" with its donut and rows; the card's 1-day line indented and in body size.
- View 2 (Net Worth (Total)): the card, the composition, Net worth over time, Month-end (collapsed each time the screen opens, a heading with an expand chevron, read by TalkBack as a button that says collapsed or expanded, the state not kept), then the five breakdowns; the $0.00 screen unchanged.
- View 3 (Portfolios and holdings): a portfolio's card with the 1-day line indented and in body size; the holdings list in three columns with headings; sorting by the ticker heading (A to Z, again Z to A), the 1-day heading's menu (by percent, by value) and the third heading's menu (market value, gain/loss by percent, gain/loss by value); a figure's order starts largest first; choosing the order in force reverses it; arrows on the heading in force, a check on its menu's choice; exact comparison (4.10), ties by ticker A to Z; a row without the figure last in either direction, in ticker order; the menus inside the app's window (Visual design (7), AC-61 (b)); TalkBack's heading and row texts.
- View 6 (Holding detail): the header's 1-day line indented and in body size; the header still fixed only while it takes at most half the screen's height (CLAUDE.md, known pitfalls).
- 4.8 and 4.10: no figure, rule, rounding or color changes; only where figures sit and the holdings' order.
- AC-45 (the three columns), AC-81 (the chart under the composition, Month-end collapsed), AC-82 (layout, Month-end, the 1-day line in four places), AC-83 (the holdings list, every order and its reverse, kept, reset by a restore, no backup row); AC-61 (a), (b), (d), (e); AC-73.
- The release: AC-35, AC-38, AC-63, AC-64, C17, C21, C22; section 8 (Releases and the format version: the schema raised, the backup format not); plan/release.md.
- Standing checks: AC-09, AC-35, AC-39 to AC-42 on the development app (CLAUDE.md section 7).

## 3. Out of scope
- The Portfolios list's order (creation order, view 3) and the order of any other list.
- The 1-day figures in rows (Overall's portfolio rows, the Portfolios list): unchanged (CR14 Outcome 6).
- Keeping the Month-end state or the chart's range (not kept, by spec).
- A sort order per portfolio, or one carried by the backup (C39; a setting would need backup format 3).
- Open items 88 to 92 (51's Deploy review) and open items 48 and 69, except a screen this iteration changes anyway.
- The lint notices for core-ktx 1.20.0 and lifecycle 2.11.1 (no Dependabot pull request).

## 4. Analysis (2026-12-23, by reading the code)
- Versions: versionCode 60, versionName 2.0.0 (app/build.gradle.kts:26-27); schema 17 (AtsDatabase.kt:655, AutoMigration 16 to 17 at :674); backup format 2.
- App state in storage: the last-backup moment is a nullable column of the settings row (`SettingsRow.lastBackupAt`, AtsDatabase.kt:172), and a restore writes a new settings row without it (RestoreRows.kt). A nullable `holdingsOrder` column there gets section 8 step 7's reset (ticker A to Z) from the same new row, with no restore code of its own; null and an unreadable value both mean ticker A to Z.
- The holdings list: `AppState.portfolioHoldingRows` (AppViewModel.kt:1180) builds the rows with `PortfolioFigures.rows` (PortfolioFigures.kt) from `holdingsOf(portfolioId)`, which comes in ticker order (core Holdings.kt:210). `PortfolioHoldingRowModel` holds shown texts only; the sort needs the exact figures, so the builder sorts before it turns figures into text.
- The rows' composable: `HoldingsCard`, `HoldingRow` and `HoldingFigures` (PortfolioScreen.kt:124-432), one heading "Unrealized gain/loss" over the right column today, the row read as one TalkBack sentence (`clearAndSetSemantics`). The ⋮ menu is `AtsMenu` drawn inside the window over a scrim (PortfolioScreen.kt:81), the model for the two sort menus.
- The 1-day line on the cards: `DayLineRow(…, indented = true, onSummary = true)` draws it on the net worth card (OverallScreen.kt:230, shared by Net Worth (Total)), in Holding detail's header (HoldingDetailScreen.kt:455) and through `DaySummaryLine` on a portfolio's card (PortfolioScreen.kt:250), all in `typeStyle("oneDay")` (DayLineView.kt:61, :67). Only these four use `indented = true`, so the body size is one change there; `DayRowText` (the rows) stays.
- Overall's order: NetWorthCard, `AllocationSummary` (OverallScreen.kt:85), then `PortfolioRows` (:89). Net Worth (Total): NetWorthCard, `NetWorthHistorySection` (the chart with Month-end; NetWorthScreen.kt:74, its rows at NetWorthChart.kt:84), then `Composition` (:79) and the breakdowns (:80), or at $0.00 the one plain line (:77) in their place; the chart moves between the composition (or that line) and the breakdowns (wireframe 02's $0.00 order).
- Icons: `LucideIcon.ARROW_UP`, `ARROW_DOWN`, `CHEVRON_DOWN`, `CHEVRON_UP` and `CHECK` are already in the app's list (ui/theme/Icons.kt:29-46), so no icon is added and the pin is not raised.
- My reading (sorting a fully sold holding): it shows $0.00 and no gain/loss or 1-day figure (11 wording 4), so it sorts by market value as $0.00, and has no figure for the gain/loss and 1-day orders (last, in ticker order). A cost of $0.00 has no percentage (spec view 3), so it is last by gain/loss percent.

## 5. Files
- core/: a new HoldingsOrder.kt (the six orders and their direction, the stored text and its reading, the choice rules: a tap or a menu choice and the order in force give the next order; the comparison over exact figures with ties and missing figures); `RecordStore` gains `loadHoldingsOrder` and `saveHoldingsOrder`; their tests.
- app/ data/: AtsDatabase.kt (`SettingsRow.holdingsOrder`, version 18 with AutoMigration(17, 18)), RoomRecordStore.kt; app/schemas/…/18.json (written by Room, LF, not converted).
- app/ ui/: PortfolioFigures.kt (the rows sorted by the order; the row model with the 1-day figure and its percentage as two lines; the headings' model: label, arrow, spoken text; the menus' choices and check); AppViewModel.kt (the order loaded at start and after a restore, saved on each change, the open menu, Month-end's open state reset when Net Worth (Total) opens); PortfolioScreen.kt (the holdings card in three columns, the headings, the two menus); OverallScreen.kt and NetWorthScreen.kt (the order of sections); NetWorthChart.kt (Month-end's heading and collapse); DayLineView.kt (the cards' line in body size); strings.xml.
- app/build.gradle.kts: versionCode 61, versionName 2.1.0.
- Tests: core HoldingsOrderTest (AC-83's orders); RowMappingTest (the column's round trip and unreadable values); the builder's and ViewModel wiring tests (the order kept in a new ViewModel on the same store, across an unlock, reset by a restore; Month-end closed on each opening); a backup test that the written file has no row for the order; MigrationFrom17Test (androidTest), with the first three migration tests reaching 18 (plan/release.md section 3: tests from 14, 15, 16 and 17); screen tests (AC-61, AC-82, AC-83).
- Documents: this file; plan.md (sections 2, 4, 11 and 12); plan/release.md section 3 (schema 18) in the records; CLAUDE.md (lint line and uid lines if they change) and its Copilot copy.

## 6. Order of work
Each build step ends with spotlessCheck, build, tests and lint, all with --rerun-tasks, plus `:app:compileDebugAndroidTestKotlin`, and the report. Then I stop. Tests first and shown red for every behaviour step. Branch iter-52-screen-layout-and-holdings-sort; two pull requests (the version raise merged first, so the tag sits on main's merge commit; then the release records; CLAUDE.md section 6).
Pull request 1 (the build and the version raise):
1. This file and the plan.md lines (sections 2, 4, 11, the change log). Baseline run: test totals from the result files, `@Test` lines in androidTest, the debug APK's size and dex sizes, lint findings.
2. The sort order in storage (K2; section 3; C39): core `HoldingsOrder` (ticker, 1-day by percent, 1-day by value, market value, gain/loss by percent, gain/loss by value; each with its direction) and its stored text; `RecordStore.loadHoldingsOrder` and `saveHoldingsOrder`; `SettingsRow.holdingsOrder` (null and unreadable read as ticker A to Z); schema 18 with AutoMigration(17, 18); the restore's new row has none (section 8 step 7); the backup writer unchanged (a test that the file has no row for it). MigrationFrom17Test: a version 17 database with a settings row opens as 18 with every column kept and no order; MigrationFrom14Test, 15 and 16 reach 18 with the app's builder. 18.json compared with 17.json (each table's SQL: `settings` gains one column, every other table the same). Tests first and shown red.
3. The sort rules (core): the next order from a tap on the ticker heading or a menu choice and the order in force (a new order starts A to Z for the ticker and largest first for a figure; the same choice reverses); the comparison by exact figures (4.10; a percentage as an exact ratio, not as shown), ties by ticker A to Z, a row without the figure last in either direction in ticker order, a fully sold holding as section 4 reads it. AC-83's every order and its reverse as tests, plus ties, two rows without a figure, and percentages equal as shown but not exactly (CLAUDE.md, exact fractions pitfall). Tests first and shown red.
4. The holdings screen model and its wiring (CR2): `PortfolioFigures.rows` sorted by the order; the row model with the ticker and shares, the 1-day figure over its percentage, the value over the gain/loss and its percentage, the stale or "no price" flag; the headings' model (label, arrow up, down or none, the spoken text with the order in force); the menus' model (choices, the check). ViewModel: the order loaded at start, saved on each change, the same in every portfolio, kept across an unlock, reset after a restore (read again from the store); a menu open or closed, Back closing it first. Tests first and shown red (builder tests with AC-83's figures; ViewModel wiring tests with a store that outlives one ViewModel).
5. The holdings card (view 3; wireframe 03 markers 5, 8 and 9): three columns under their headings, the arrow on the heading in force, the two menus with `AtsMenu` inside the window over a scrim, a check on the choice in force; TalkBack: each heading a button with its order, each row one sentence with every figure in full. Only the theme's tokens (C30). Wording proposed here (D9), approved on the phone in step 9: the three headings, the five menu choices, the headings' and rows' spoken texts.
6. The layout and the cards' line (views 1, 2, 3, 6; AC-82): Overall's portfolio rows before the allocation; Net Worth (Total)'s composition before the chart; Month-end collapsed each time the screen opens, its heading with chevron-down or chevron-up toggling the rows, read as a button collapsed or expanded (the open state in the screen's state, reset on opening, not saved); the 1-day line on the four cards in body size, indented, colors unchanged. Tests first and shown red for Month-end's state (ViewModel wiring). Wording proposed (D9): Month-end's spoken heading, collapsed and expanded.
7. The screen tests (AC-61, AC-82, AC-83): (b) both sort menus keep MainActivity's window focus and take a tap; (d) each heading's and a row's TalkBack text (AAPL, MSFT and ZETA), Month-end's heading collapsed and expanded; (e) the three columns and the arrows at the largest font, upright and turned, the 1-day line's size on the cards and the order of the sections on Overall and Net Worth (Total); (a) Holding detail's header with the larger line at the largest font in landscape. Existing screen tests that rely on the old order (Overall's allocation above the portfolios, Month-end's rows shown, the holdings heading "Unrealized gain/loss") follow the new layout, with a scroll or a tap on Month-end first; none weakened, and each changed one is named in the step's record.
8. versionCode 61 and versionName 2.1.0 (MINOR: a new feature and a schema change the app migrates; the backup format unchanged, CLAUDE.md section 4). `release-version-check.sh` dry run.
9. The phone check on ATS Dev (`2.1.0-dev.61`, installed over `2.0.0-dev.60` with test data): the migration to 18 with all data (AC-35); AC-82 by hand (the order of sections, Month-end collapsed, opened, closed, collapsed again after leaving, the 1-day line in four places); AC-83 by hand on test data like its example (every heading and menu choice and its reverse, the arrows and checks, the order in another portfolio, after closing the app, after an unlock; a backup with no row for the order; a restore putting the list back in ticker order); the largest font upright and turned; TalkBack; light and dark (AC-73); Logcat by uid clean (spec 9); the wording approved (D9).
10. The Deploy review of 52 against the spec refs (Ruleset A rule 6), findings by severity; the pull request draft.
Release (plan/release.md section 2, after pull request 1 is merged):
11. The Deploy review since v2.0.0, the tag message and the release notes (schema 17 to 18, backup format 2 unchanged; the rollback route of plan/release.md) drafted for your approval.
12. You: the tag `v2.1.0` on main's merge commit, signed and pushed. release.yml on the tag, read by me; the artifact downloaded outside the repo.
13. You: the APK signed; I check it (the certificate's SHA-256 equal to 2.0.0's, C21; zipalign; badging; its SHA-256).
14. You: a backup on 2.0.0, kept until the next release (section 8, a schema raise), and the figures noted; `adb install -r` over 2.0.0 (C17, AC-35); the smoke check (AC-64); a sort chosen and kept after closing the app; the AC-38 log check (plan/release.md step 10; CR12).
15. You: the GitHub Release `v2.1.0` with the approved notes (`--verify-tag`).
Pull request 2 (the records):
16. This file's records, plan.md section 11 and the change log, plan/release.md section 3 (schema 18), CLAUDE.md's uid and lint lines if they change; the pull request draft. Then the merge record.

## 7. Stubs
None planned.

## 8. Risks
1. The schema change (17 to 18): one nullable column with an AutoMigration. MigrationFrom17Test and the three earlier tests on the emulator, then ATS Dev's data on the phone (step 9), then your app only after a backup on 2.0.0 (step 14), which is the way back (C22).
2. Three columns at the largest font in portrait: the 1-day and value columns may not fit side by side with the ticker. The row must give way as the C26 rows do (the figures under the ticker rather than cut); a screen test at the largest font, upright and turned, and the phone check (step 9) prove it. If it cannot fit without breaking the three columns, I stop and ask (a Build question if the spec's layout holds, a change request if not).
3. The menus: a Compose DropdownMenu or Popup would take the focus and loop with the cover screen (CLAUDE.md, known pitfalls). Both menus use `AtsMenu` inside the window, as the ⋮ menu; a screen test checks the focus (AC-61 (b)).
4. Holding detail's fixed header grows with the larger 1-day line: at the largest font in landscape it must still scroll as one once it takes over half the screen's height (10, phone check 6a). A screen test (a) and the phone check.
5. Existing screen tests rely on the old layout (step 7): each change is shown and named, none weakened; a red screen-tests run is not merged.
6. The sort compares exact figures, while the screen shows rounded ones: two percentages equal as shown can sort in their exact order, which looks like an arbitrary order. That is what the spec says (4.10); tested in step 3.
7. The release: an R8 fault shows only when the release runs (C23); CI's class check covers one kind. The smoke check is on your data, after a backup on 2.0.0. A rollback to 2.0.0 cannot open schema 18 and needs the route of plan/release.md with a restore; any backup in format 2, from 2.0.0 or 2.1.0, restores there.
8. The two pull requests: nothing else is merged to main between pull request 1's merge and the tag (AC-63).

## 9. Proof
- Commands: spotlessCheck, `.\gradlew.bat :core:assemble :app:assembleDebug`, the test command of CLAUDE.md section 3, `:app:lintDebug`, all with --rerun-tasks, and `:app:compileDebugAndroidTestKotlin`. Test totals from the result files (taken in step 1). The screen tests on the pull request, counted from the three shard artifacts; MigrationFrom17Test among them.
- Before the phone check: 18.json compared with 17.json (each table's SQL); the APK's dex sizes compared with the previous build and a name each step added found in the dex (CLAUDE.md section 6).
- The phone check (step 9) and the release (steps 12 to 15) as listed; the GitHub Release `v2.1.0` with the schema line "18 (was 17)" and the backup format "2 (unchanged)".

## 10. Research
None planned: no library is added or updated, and no outside service is called. If one becomes needed, its fetch, URL and reason are shown to you first (CLAUDE.md section 8).

## 11. Decisions (Build)
- Decision 1 (2026-12-23, CR14): one iteration for the build and the release, two pull requests (your decision in Plan, CR14 Outcome 7).
- Decision 2 (2026-12-23): Claude Code works this iteration.
Others are asked in a step only if two ways of writing the code differ for you.

## 12. Wording to approve (D9)
Proposed in the steps that add it, approved on the phone in step 9: the three column headings; the five menu choices; each heading's spoken text with the order in force (spec view 3's example: "1-day gain/loss, sorted by value, largest first"); the row's spoken text with the 1-day figure in its own column; Month-end's spoken heading, collapsed and expanded.

## 13. Status and notes
- Draft 2026-12-23.
- Approved 2026-12-23 (your A).
