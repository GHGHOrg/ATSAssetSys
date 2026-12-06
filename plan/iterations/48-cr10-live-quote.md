# plan/iterations/48-cr10-live-quote.md

Stage: Build. Status: approved 2026-12-06 (your instruction to continue through the steps); on iter-48-cr10-live-quote from main (9afa0ba). Agent: Claude Code. Built and released in one iteration (Build decision 1, your B): the release 1.4.0 follows the build, through plan/release.md, with two pull requests.
Source: plan.md section 4 (row 48); intent/intent-cr-10-live-quote.md (CR10, final); spec/spec.md v12: C31, C32, 3 (Instrument), 4.3, 4.10, section 6 (Buy and sell entry, Reverse and re-enter entry, Number format and color, Accessibility, Error, empty and loading states), 7 (Day's high and low; Quote on entry), 8 (Releases and the format version), 14 (K4, K5), AC-35, AC-61, AC-63, AC-64, AC-73, AC-74; wireframes 10a (markers 2, 6, 19 to 22, frame H) and 10c (marker 13); plan/release.md. "My reading" is an interpretation, not a test.

## 1. Outcome
While you enter a buy or a sell, you see the ticker's market quote under the ticker: "Market $160.00 +$2.00 (+1.27%)" over "High $161.20, low $157.90, as of 14:32 ET", fetched when the ticker is filled in, again on the review, and by a swipe down, and kept as the ticker's latest price. Then your app is the signed release 1.4.0 with it, installed over 1.3.0 with your data kept and moved from schema 15 to 16.

## 2. Spec refs
- 3 and 7: the day's high and low kept with the price, replaced with it (refresh, sweep, quote on entry), kept stale on a failure, none when the quote has none.
- 4.3: on a buy, the ticker check when the ticker is filled in; its result reused at Review and Confirm while the ticker is unchanged; no check against the market price.
- Section 6, Buy and sell entry: the quote line under the ticker (on a sell above the lot list), no fixed part; filled in on leaving the field, at once when picked or prefilled; the review's line under the price per share, fetched as it opens; a swipe down for this ticker only. Reverse and re-enter: the same on its buy and sell screens and in part 2 of its combined review.
- Section 6, Number format and color: the change in $ and % (2 decimals), green "+", red "−", none at zero; price, high and low with 2 decimals, or 4 under $1; the time with "ET", and the date when not today in New York.
- Section 6, error states (2): offline or failed, the stored price, high and low marked stale, or "no price", and the quiet refresh-failed line; entry and save never wait or block.
- 14: K4 fetches and keeps one ticker's quote; K5 asks for it and runs the check.
- C31 (calls, partly checked fields), C32 (existing styles only).
- AC-74 (the figures and behaviour); AC-61 (d) and (e); AC-73 (the look); AC-35 (install over the previous build, the migration).
- The release: AC-63, AC-64, C17, C21, C22; section 8 (Releases and the format version: schema raised, so a backup on 1.3.0 is kept until the next release); plan/release.md sections 2 and 3.
- Standing checks: AC-09, AC-35, AC-39 to AC-42 on the development app (CLAUDE.md section 7).

## 3. Out of scope
- Any other screen: Holding detail, a portfolio, Overall and the rest show the kept price as they do today, with no high, low or change of their own (CR10 Outcome 1).
- A timed refresh; a "market closed" label; any comparison of the quote with the typed price.
- Split and cash entries (no quote line).
- Open items 48 and 69, except a screen this iteration changes anyway; Dependabot pull requests.

## 4. Analysis (2026-12-06, by reading the code)
- Quote: core `Quote.Priced` (PriceSource.kt:42) carries price, time and previous close; `FinnhubSource` reads `c`, `t` and `pc` (FinnhubSource.kt:72 to 82). It gains `high` and `low` from `h` and `l`, null when missing or 0 (my reading: Finnhub sends 0 for no data, as it does for `c` on an unknown ticker, PriceSource.kt:48).
- Storage: `InstrumentRow` (AtsDatabase.kt:88) has price, time, previous close and stale; `setPrice` (:407) writes them together. Two new nullable columns, high and low, kept as text like the price (exact, 4.10); schema 15 to 16 by `AutoMigration(from = 15, to = 16)` (:607), as every step since 1 to 2. The backup file has no prices, so its format stays 1.
- Refresh: `PriceRefresh.refresh` (prices/PriceRefresh.kt) asks each held ticker and `applied` keeps the fresh ones; a one-ticker fetch reuses it with one ticker, so stale and failure handling stay one rule.
- Buy check: today `TickerVerifier.verify` runs only at Review (AppViewModel.kt:5036); `onBuyTickerChange` (:4947) only stores the text. The check moves to leaving the field, its result held with the ticker text it was for.
- Screens: BuyScreen.kt (entry and review), SellScreen.kt (entry, lot list and review), ReplaceReviewScreen.kt (Reverse and re-enter's combined review); the prefilled screens are BuyScreen and SellScreen.
- My reading: a tap on Review may not move the focus out of the ticker field, so "filled in" also happens on Review; the check then runs there as today, and the quote is fetched as the review opens.

## 5. Files
- core/: PriceSource.kt (`Quote.Priced` with high and low), Instrument (high and low), a quote line's figures if they belong in core (the change against the previous close, exact); their tests.
- app/ prices/: finnhub/FinnhubSource.kt (`h`, `l`), PriceRefresh.kt (keep high and low; one ticker).
- app/ data/: AtsDatabase.kt (two columns, version 16, the AutoMigration, `setPrice`), RoomRecordStore.kt; app/schemas/…/16.json (written by Room, LF, not converted).
- app/ ui/: a new QuoteLineModel.kt (builder and model: the figures, the date or time, stale, no price, the spoken text); AppViewModel.kt (the check on leaving the ticker, the quote on filled in, on the review, on a swipe; the unheld ticker's quote kept on save); BuyScreen.kt, SellScreen.kt, ReplaceReviewScreen.kt; a shared QuoteLine composable; strings.xml.
- app/build.gradle.kts: versionCode 57, versionName 1.4.0 (step 7).
- Tests: unit tests for core, FinnhubSource, PriceRefresh, RowMapping and the models; ViewModel flow tests with a fake source that counts calls; MigrationFrom15Test (androidTest, Room's MigrationTestHelper, as 41's MigrationFrom14Test); screen tests (AC-61).
- Documents: this file, plan.md (sections 2, 4, 11 and 12), plan/release.md section 3 if its schema line needs a word, open-items.md if an item is found.

## 6. Order of work
Each build step ends with spotlessCheck, build, tests and lint, all with --rerun-tasks, plus `:app:compileDebugAndroidTestKotlin`, and the report. Then I stop. Branch iter-48-cr10-live-quote; two pull requests (the version raise merged first, so the tag sits on main's merge commit; then the release records; CLAUDE.md section 6).
Pull request 1 (the build and the version raise):
1. This file and the plan.md lines (section 2, row 48, section 11, the change log). Baseline run: test total and `@Test` lines in androidTest.
2. The quote's high and low, end to end in storage (K4, K2): `Quote.Priced` with high and low; FinnhubSource reads `h` and `l` (missing or 0 gives none); `InstrumentRow` and the instrument with high and low; schema 16 with its AutoMigration; refresh and sweep keep them, a failure keeps them stale. Tests first and shown red: FinnhubSourceTest (the spike's AAPL answer: 351.43 and 347.3; one without `h`), PriceRefreshTest, RowMappingTest; MigrationFrom15Test (a row at 15 keeps its price and previous close, high and low null).
3. The one-ticker quote and the buy check (K4, K5): a fetch of one ticker that keeps its quote as a refresh of one ticker; an unheld ticker's quote held until the buy is saved, then kept, and dropped if not; in AppViewModel, the 4.3 check on leaving the buy ticker (and on Review if it was not left), its result reused while the text is unchanged; the quote on filled in (typed, picked or prefilled), on the review opening and on a swipe; offline, no key, no answer and too many calls fall back to the stored quote, stale, or "no price". Tests first and shown red, with a fake source counting calls: typing A, A, P, L sends nothing until the field is left, then AAPL only; a refused ticker gets no quote call; a verified ticker skips the check; the review fetches again; a swipe fetches one ticker; Holding detail's header shows the kept price afterwards; the save never waits for a quote.
4. The quote line's model (CR2): QuoteLineModel and its builder: "$160.00", "+$2.00", "+1.27%", "$161.20", "$157.90", "14:32" or "2026-12-04 16:00", stale, "no price", the sign for the color, and the spoken text; built for buy, sell, both reviews and Reverse and re-enter's screens. Tests first and shown red: AC-74's figures; a fall −$2.00 (−1.27%); zero with no sign; a price under $1 with 4 decimals (AABB's 0.0089); a missing high or low; a quote dated an earlier day; stale; no price; rounding up and down.
5. The screens: the quote line under the ticker on buy and sell (above the sell's lot list), under the price per share on both reviews and in part 2 of the combined review; the swipe down on these screens; the refusal under the buy's ticker; the TalkBack sentence and the labels (D9, proposed); no color, font, size or spacing of its own (C32, K9).
6. The screen tests (AC-61): (d) the line's TalkBack text on buy, sell and a review; (e) its colors and fonts through the text layout; the line at the largest font, upright and turned, not cut off (the line-by-line check, CLAUDE.md section 6); the sell screen still scrolls to its lot list. Existing screen tests of these screens follow, none weakened.
7. versionCode 57 and versionName 1.4.0 (MINOR: a feature and a schema change, CLAUDE.md section 4); the wording shown (D9); the phone check on ATS Dev (`1.4.0-dev.57`, installed over `1.3.0-dev.56`, the migration to 16 seen on test data); the Deploy review of 48 against the spec refs (Ruleset A rule 6), findings by severity; the pull request draft.
Release (plan/release.md section 2, after pull request 1 is merged):
8. The Deploy review since v1.3.0, the tag message and the release notes (schema 15 to 16, backup format 1 unchanged) drafted for your approval.
9. You: the tag `v1.4.0` on main's merge commit, signed and pushed. release.yml on the tag, read by me; the artifact downloaded outside the repo.
10. You: the APK signed; I check it (the certificate's SHA-256 equal to 1.3.0's, C21; zipalign; badging; its SHA-256).
11. You: a backup on 1.3.0, kept until the next release (section 8), and the figures noted; `adb install -r` over 1.3.0 (C17, AC-35); the smoke check (AC-64); Logcat by uid clean (spec 9).
12. You: the GitHub Release `v1.4.0` with the approved notes (`--verify-tag`).
Pull request 2 (the records):
13. This file's records, plan.md section 11 and the change log, CLAUDE.md's uid line if it changes; the pull request draft. Then the merge record.

## 7. Stubs
None planned.

## 8. Risks
1. The migration to 16 runs on your real data at step 11. It is an AutoMigration that adds two nullable columns; MigrationFrom15Test and the install over `1.3.0-dev.56` prove it first, and the backup on 1.3.0 is the way back (C22).
2. "Filled in": a tap on Review or on a lot may not take the focus from the ticker field (section 4, my reading). Review then counts as filling in, so no buy is ever saved without the check; a test covers it.
3. Calls (C31): a ticker typed, changed and typed again sends one check and one quote each time it is left; 60 a minute leaves room, and a refusal (429) falls back stale and never blocks.
4. Finnhub's `h` and `l` are checked for seven tickers only (C31, [PARTLY CHECKED]); a quote without them shows the rest of the line (step 4 tests it). Checked on the phone with real tickers in step 7.
5. The swipe down on a scrolling form with a lot list: pull-to-refresh must not take the list's scroll. Checked by a screen test and on the phone.
6. An unheld ticker's quote must not create an instrument before the buy is saved (K4 writes only instruments; nothing for a buy not made). A test covers a buy left without saving.
7. The release: an R8 fault shows only when the release runs (C23); CI's class check covers one kind. The smoke check is on your data, after a backup on 1.3.0.
8. The two pull requests: nothing else is merged to main between pull request 1's merge and the tag (AC-63).

## 9. Proof
- Commands: spotlessCheck, `.\gradlew.bat :core:assemble :app:assembleDebug`, the test command of CLAUDE.md section 3, `:app:lintDebug`, all with --rerun-tasks, and `:app:compileDebugAndroidTestKotlin`. Test totals from the result files (taken in step 1). The screen tests on the pull request, counted from the three shard artifacts; MigrationFrom15Test among them.
- Before the phone check: schema 16.json compared with 15.json (each table's SQL); the APK's dex sizes compared with the previous build and a name step 3 added found in the dex (CLAUDE.md section 6).
- The phone check on ATS Dev with test data, installed over `1.3.0-dev.56` (AC-35): the migration (data kept, no unreadable-data screen); AC-74 on buy, sell, both reviews and Reverse and re-enter's buy and sell, against a real quote and its figures worked by hand; typing a ticker sends nothing until the field is left; a refused ticker; a swipe; Holding detail afterwards; offline (stale, the quiet line, the save still works); a quote from an earlier day (outside market hours); largest font upright and turned; TalkBack; light and dark (AC-73); Logcat by uid clean (spec 9).
- The release: release.yml green on the tag; the signed APK's certificate equal to 1.3.0's; your app at 1.4.0 (versionCode 57) with its uid kept; the smoke check (AC-64); the GitHub Release `v1.4.0` with the schema line "16 (was 15)" and the backup format "1 (unchanged)".

## 10. Research
None planned. If a Finnhub field needs a new check, the call and its reason are shown to you first (CLAUDE.md section 8; the market-hours pitfall applies).

## 11. Decisions (Build)
- Decision 1 (2026-12-06, your B): one iteration for the build and the release.
- Decision 2 (2026-12-06, your A): Claude Code works this iteration.
Others are asked in a step only if two ways of writing the code differ for you (CLAUDE.md section 8: maintainability, test run time, APK size).

## 12. Wording to approve (D9)
Shown in step 5, approved on the phone in step 7: the line's label ("Market"), "High … , low … , as of … ET", the stale and "no price" forms, the refusal under the ticker (the existing 4.3 messages), and the TalkBack sentence (for example "Market price 160 dollars, up 2 dollars, 1.27 percent, high 161.20, low 157.90, as of 14:32 Eastern Time").

## 13. Status and notes
- Draft 2026-12-06; approved the same day: you asked to continue through the steps until a commit is needed, keeping each step's commit separate. So each green step's tree is held through a temporary index and its commit message written (as 43); the commits come together, in order, when one is needed (the screen tests run only on GitHub, so step 6 needs a pushed commit).
- Step 1 (2026-12-06): this file and plan.md (sections 2, 4, 11 and 12). Baseline full run green (BUILD SUCCESSFUL in 2m 36s): 1,639 tests (core 589, app debug 1,049, release 1), 0 failures, 1 skipped; spotlessCheck and the androidTest compile passed; `@Test` lines in androidTest 260. Lint 8 findings: the 7 CLAUDE.md lists, and a new GradleDependency notice for androidx.biometric 1.1.0 ("1.4.0 is available", gradle/libs.versions.toml:3), from lint's index, not from this branch; listed, not silenced (CLAUDE.md's lint line to follow, proposed with the commits). TypographyDashes now at strings.xml:93.
- Step 2 (2026-12-06): the day's high and low, end to end in storage. core: `Price` and `Quote.Priced` gain `high` and `low` (null by default). FinnhubSource reads `h` and `l` like `pc`: a number above 0, otherwise none, each on its own. PriceRefresh carries them into the fresh price (`Quote.Priced.toPrice`). data: `InstrumentRow.priceHigh` and `priceLow` (exact text), `StoredPrice` with both, `setPrice` writes them with the price (replaced, never kept from an older quote), `toRow`, `toInstrument` (a high or low without a price, or not above 0, is unreadable, no value in the message) and `withStoredOf` (kept when an instrument is saved again). Schema 16: `AutoMigration(from = 15, to = 16)`; 16.json compared with 15.json: only `instruments` changed, two nullable TEXT columns `priceHigh` and `priceLow`; the other nine tables the same. Tests first, shown red against a stub (the types and columns there, nothing filling them): 7 of 7 failed (FinnhubSourceTest 3, RowMappingTest 3, PriceRefreshTest 1). New: FinnhubSourceTest 2 (the spike's AAPL 351.43 and 347.3, AABB's 0.0095 and 0.0083, BRK.B's 548.7694 and a scale kept; none when missing, null, text, 0 or below, and one without the other), RowMappingTest 3, PriceRefreshTest 1; FinnhubSourceTest's first quote test follows the new type with AAPL's h and l. MigrationFrom15Test (androidTest, MigrationTestHelper): a version 15 row with its previous close migrates to 16, validated against 16.json, read back with no high or low; then the DAO's save writes them and a quote without them clears them. It runs on GitHub only; not run yet. Two ktlint layout refusals of a multi-line `when` branch, fixed by keeping each branch on one line. Full run green (BUILD SUCCESSFUL in 1m 32s): 1,645 tests, 0 failures, 1 skipped; lint the same 8 findings; spotlessCheck and the androidTest compile passed; `@Test` lines 261.

## 14. Departures from the plan
None yet.
