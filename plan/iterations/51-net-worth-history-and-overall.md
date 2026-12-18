# plan/iterations/51-net-worth-history-and-overall.md

Stage: Build. Status: approved 2026-12-18; not built. On iter-51-net-worth-history-and-overall from main (3823ef6); Plan and Design committed as 8c6ea6b. Agent: Claude Code. Built and released in one iteration, with two pull requests (CR13 Constraints; CLAUDE.md section 6): the build with the version raise, then the release's records.
Source: plan.md section 4 (row 51); intent/intent-cr-13-net-worth-history-and-overall.md (CR13, accepted 2026-12-18); spec/spec.md v15: C15, C35 to C38, 4.8 (Unrealized gain/loss of net worth; Net worth on a past day), 4.10, section 6 (views 1 and 2, More and Settings entry, Date fields, Number format and color, Accessibility, Error, empty and loading states), 7 (Price history), 8 (Format version, the `close` row, Restore steps, Rejection reasons, Releases and the format version), 9 (Nothing leaves the phone; Last backup), 13 (D5, D11), 14 (K2, K3, K4, K6, K9), AC-35, AC-38, AC-61, AC-63, AC-64, AC-73, AC-75 to AC-81; wireframes 01 (markers 2, 3), 02 (markers 1, 6 to 9), 10e (markers 1, 6), 10f (markers 1, 4); plan/release.md. "My reading" is an interpretation, not a test.

## 1. Outcome
Your app is the signed release 2.0.0. Net Worth (Total) shows your net worth over time as a chart since 2024-01-01, moved by drag, pinch and spread, with a month-end list; days Massive's free plan cannot price (before 2024-12-18) are valued at cost and dashed. The net worth card shows the unrealized gain/loss, Overall's allocation starts on Sector, and the last backup shows its time with seconds. The five Dependabot updates are in. Your data is kept: the schema migrates, and the backup file moves to format 2 with the kept closes.

## 2. Spec refs
- 4.8 and K3: the unrealized gain/loss of net worth (sum of the portfolios', its percentage over their cost, "no price" left out); net worth on each past day (cash at the end of the day plus shares held that day × that day's close as traded, the latest earlier close on a day without one, cost where there is none); the month-end values and their changes; exact, rounded once (4.10).
- 7 and K4: the history source (Massive, Stocks Basic), daily bars with `adjusted=false`; every ticker with a buy, from the later of its first buy and the source's earliest date to yesterday; only missing dates fetched, a kept close never changed; paced one ticker at a time; the bar's date read from both timestamp forms; a failure keeps what is stored; the ticker and dates only, the key in a header.
- 3, 8, 14 and K2, K6: the kept closes stored; format 2 with the `close` row (written by ticker, then date; read, checked and loaded; a version 1 file read as before); the restore replaces the closes and deletes the history key; the schema raised with its migration.
- Section 6 and K9: the card's unrealized line on Overall and Net Worth (Total); "Allocation by" starting on Sector; the chart and month-end list on Net Worth (Total); the history key in Settings, Prices; the last backup with hh:mm:ss on More, Backup and restore, the banner and the restore wizard.
- 9: requests to the history source allowed; nothing logged.
- C35 to C38; D11 resolved; C15.
- AC-75 to AC-81; AC-61 (d) and (e); AC-73; AC-35 (install over 1.4.1); AC-38 (the request tests and LicenceListTest).
- The release: AC-63, AC-64, C17, C21, C22; section 8 (Releases and the format version: schema and backup format raised, so a backup on 1.4.1 is kept until the next release); plan/release.md.
- Standing checks: AC-09, AC-35, AC-39 to AC-42 on the development app (CLAUDE.md section 7).

## 3. Out of scope
- Other performance figures (a return without deposits and withdrawals, C11; spec section 10).
- A paid history plan, or a second history source for the days before 2024-12-18 (C36, your A).
- The price key after a restore: no change. Design's reading (2026-12-18) that the running session keeps using a deleted key was wrong; step 1 found that the restore's `readAll` loads the key again (AppViewModel.kt:1477), finds none and calls `useKey(null)`, so the key is gone from the store and the session together, as spec v15 section 8 says. No open item (step 1 record).
- Open items 48 and 69, except a screen this iteration changes anyway; the lifecycle 2.11.1 lint notice (no Dependabot pull request).

## 4. Analysis (2026-12-18, by reading the code)
- Versions: versionCode 59, versionName 1.4.1 (app/build.gradle.kts:25); schema 16 (AtsDatabase.kt:619, AutoMigration 15 to 16 at :636); backup format 1 (core BackupFile.kt:45).
- Past-day shares: core `Holdings.holdings(transactions, asOf)` and `Ledger.lots(asOf)` (Holdings.kt:165) already give each lot's remaining quantity in the units of the end of `asOf`, splits counted only up to that date: the shares as held that day, which meet a close as traded. One `Ledger` per run serves every date; HoldingsScaleTest guards the scale.
- Past-day value: `Valuation.netWorthOf(entries, holdings, prices, day)` (Valuation.kt:48) values cash as of the day plus each holding at a price or at cost. The history passes that day's closes as the prices; a holding with no close falls to cost, which is the rule of 4.8.
- Unrealized total: `UnrealizedGain` (core) already gives a portfolio's gain and percentage with the "no price" rule (CR6); the net worth total sums over all portfolios the same way.
- Allocation start: `AppState.allocationBy = AllocationBy.ASSET_TYPE` (AppViewModel.kt:602) and its reset at unlock (:1690).
- Last backup: `Backups.lastBackup` (BackupModel.kt:78) shows the date and the zone; the moment is already stored to the millisecond (`SettingsRow.lastBackupAt`), so only the model and its text change.
- Network: FinnhubSource uses `HttpURLConnection` (prices/finnhub/FinnhubSource.kt), no HTTP library; a Massive adapter in prices/massive/ does the same, so no release library is added for it. Massive's JSON holds "T" and "t", which differ only by case; kotlinx-serialization reads keys by exact case (my reading; a test holds both).
- Keys: the price key is a column of the settings row (`SettingsRow.priceKey`), checked by core `PriceKey`; the history key is a second nullable column under the same rules. A restore writes a new settings row without either key (RestoreRows.kt:61).
- Dependabot: the three red builds fail only in LicenceListTest (1 of 1,082 tests), the reviewed list of release libraries (CR12). SQLCipher is open item 43 ("upgrade in its own change, with its release notes looked up on the day"); biometric drives the app lock.

## 5. Files
- gradle/libs.versions.toml, gradle/wrapper/gradle-wrapper.properties (and the wrapper jar if Gradle's own update changes it); app/src/test/resources/ac38-allowed-release-libraries.txt (each changed line reviewed).
- core/: a new NetWorthHistory.kt (past days, month-end values, valued-at-cost marks); a `DailyClose` type and the RecordStore calls for closes and the history key; Valuation or UnrealizedGain for the net worth's unrealized total; BackupFile.kt, BackupReader.kt, BackupRows.kt, BackupCheck.kt (format 2, the `close` row); PriceSource.kt (a `HistorySource` port); their tests.
- app/ prices/: a new massive/MassiveSource.kt (the only code that knows Massive's URL, header and fields); a history fetch (the missing dates, the pacing, the failures) beside PriceRefresh.
- app/ data/: AtsDatabase.kt (a closes table, the history key column, version 17 with its AutoMigration), RoomRecordStore.kt, RestoreRows.kt; app/schemas/…/17.json (written by Room, LF, not converted).
- app/ ui/: AppViewModel.kt; BackupModel.kt (the time); the net worth card's model and composable (the unrealized line); AllocationModel or AppState (Sector first); a new NetWorthHistoryModel.kt (builder: points, the range in view, the tapped day, the month-end rows, the spoken sentence) and a new NetWorthChart composable (Compose Canvas, gestures); NetWorthScreen; the Settings key entry for the history key; strings.xml.
- app/build.gradle.kts: versionCode 60, versionName 2.0.0.
- Tests: unit tests for core, MassiveSource (the spike's answers as fixtures: AAPL's two timestamp forms, ORLY's split), the history fetch, RowMapping, the backup round trip and the models; ViewModel wiring tests; MigrationFrom16Test (androidTest); screen tests (AC-61).
- Documents: this file; plan.md (sections 2, 4, 11 and 12); plan/open-items.md (item 43 if step 5 passes); CLAUDE.md (lint line, versions, the uid line if it changes) and its Copilot copy; spec/example-backup.csv and spec/example-backup-expected.md only if a format 2 sample is needed (my reading: the version 1 sample stays valid, AC-80).

## 6. Order of work
Each build step ends with spotlessCheck, build, tests and lint, all with --rerun-tasks, plus `:app:compileDebugAndroidTestKotlin`, and the report. Then I stop. Tests first and shown red for every behaviour step. Branch iter-51-net-worth-history-and-overall; two pull requests (the version raise merged first, so the tag sits on main's merge commit; then the release records; CLAUDE.md section 6).
Pull request 1 (the build and the version raise):
1. This file and the plan.md lines (section 2, row 51, section 11, the change log); the price key after a restore checked (section 3: no open item needed). Baseline run: test total and `@Test` lines in androidTest.
2. Dependabot, the two green ones: #277 Gradle wrapper 9.9.4 and #275 KSP 2.3.15, applied here (not merged from their branches). Full run; the debug APK's dex compared with step 1's.
3. Dependabot #273, the kotlin group (Kotlin 2.4.21 to 2.5.0, the JVM and Compose plugins): LicenceListTest red first as on #273's run, then each changed line of the allowed list reviewed for analytics, crash reporting and networking and named in the commit (CLAUDE.md, LicenceListTest pitfall).
4. Dependabot #274, androidx.biometric 1.1.0 to 1.4.0: its release notes looked up first (a web fetch, shown to you before; the lock is security code), then as step 3. The lock flows rechecked on the phone in step 15.
5. Dependabot #276, SQLCipher 4.19.1 to 4.21.0 (open item 43): its release notes looked up first (as step 4), then as step 3. The encrypted database opening on the phone with existing data is checked in step 15 (AC-35, AC-36).
6. The small changes: the last backup with hh:mm:ss (Backups.lastBackup and every place that shows it; AC-77, with `ZoneId.of("Asia/Tokyo")`); "Allocation by" starting on Sector (AC-78); the net worth's unrealized gain/loss in K3 and on the card of Overall and Net Worth (Total) (AC-79). Tests first and shown red. Screen tests for the card's line ((d) and (e)) and for Sector first.
7. Closes and the history key in storage (K2): core `DailyClose` and the RecordStore calls; the closes table and the history key column; schema 17 with its AutoMigration; MigrationFrom16Test (a version 16 row migrates; no closes; no history key). 17.json compared with 16.json. Tests first and shown red.
8. The history source (K4): MassiveSource (`/v2/aggs/ticker/{T}/range/1/day/{from}/{to}?adjusted=false`, the key in the Authorization header, no redirect followed with the key, a case-exact JSON read, exact decimals), the bar's date from both timestamp forms; the history fetch (which tickers, from which date, missing dates only, paced, failures kept, no key: nothing). Tests first and shown red, with fixtures from the 2026-12-18 calls (no key in them) and a fake source that counts calls.
9. Net worth on a past day (K3): NetWorthHistory over one Ledger; AC-75's figures (Example A with its closes; with none; Example B across its split; a reversal from its own date); the month-end values and changes; valued-at-cost marks; a scale check that 1,080 days over a large history stay within HoldingsScaleTest's bounds. Tests first and shown red.
10. Backup format 2 (K6): the writer (format 2, `close` rows by ticker then date); the reader and checks (the row, its rejection reasons, a version 1 file as before, a `close` row in a version 1 file refused); the restore loads the closes and the new settings row has no history key; round trip. Tests first and shown red; spec/example-backup.csv still restores (AC-80).
11. The history key in Settings, Prices (C37; wireframe 10f marker 4): the same entry as the price key, the last 4 characters, saving starts a fetch when online. Tests first and shown red (ViewModel wiring).
12. The chart and month-end list on Net Worth (Total) (wireframe 02 markers 7 to 9): NetWorthHistoryModel and its builder (CR2): the points, the range in view, opening on the last 3 months with today at the right edge, the limits (1 month to the whole range), the tapped day, valued-at-cost, the updating, failed and no-key lines, the month-end rows, the spoken sentence; the NetWorthChart composable drawn with Compose Canvas, drag, pinch and spread (Build decision 3), only theme colors and fonts (C38). Tests first and shown red for the model and its wiring.
13. The screen tests (AC-61, AC-81): (d) the chart's and a month-end row's TalkBack text; (e) the look of the card's line, the chart's labels and the rows; the chart at the largest font, upright and turned; drag and pinch change the range in view. Existing screen tests of these screens follow, none weakened.
14. versionCode 60 and versionName 2.0.0 (MAJOR: the milestone, and the backup format raised, CLAUDE.md section 4); the wording shown (D9); open item 43 closed if step 5 passes.
15. The phone check on ATS Dev (`2.0.0-dev.60`, installed over `1.4.1-dev.59` with test data): the migration to 17 and SQLCipher's database opening (AC-35, AC-36); the lock with biometric 1.4.0 (every auto-lock choice, the screenshot window); the history key saved and the chart filling (real calls to Massive from the phone); AC-75 to AC-81 by hand; a backup, then a restore of it on a fresh ATS Dev (closes back, key gone); a version 1 file restoring; largest font upright and turned; TalkBack; light and dark (AC-73); Logcat by uid clean (spec 9).
16. The Deploy review of 51 against the spec refs (Ruleset A rule 6), findings by severity; the pull request draft.
Release (plan/release.md section 2, after pull request 1 is merged):
17. The Deploy review since v1.4.1, the tag message and the release notes (schema 16 to 17, backup format 1 to 2, a 1.x release cannot read a new backup: rollback means restoring the backup taken on 1.4.1) drafted for your approval.
18. You: the tag `v2.0.0` on main's merge commit, signed and pushed. release.yml on the tag, read by me; the artifact downloaded outside the repo.
19. You: the APK signed; I check it (the certificate's SHA-256 equal to 1.4.1's, C21; zipalign; badging; its SHA-256).
20. You: a backup on 1.4.1, kept until the next release (section 8), and the figures noted; `adb install -r` over 1.4.1 (C17, AC-35); the smoke check (AC-64); the history key entered and the chart seen; the AC-38 log check (plan/release.md step 10; CR12).
21. You: the GitHub Release `v2.0.0` with the approved notes (`--verify-tag`).
Pull request 2 (the records):
22. This file's records, plan.md section 11 and the change log, CLAUDE.md's uid and lint lines if they change; the pull request draft. Then the merge record.

## 7. Stubs
None planned.

## 8. Risks
1. SQLCipher 4.19.1 to 4.21.0 touches the encryption of your data. A newer SQLCipher can change its defaults or migrate the file format. Its release notes are read first (step 5); ATS Dev opens its existing database on the phone (step 15); your app moves only after a backup on 1.4.1 (step 20), which is the way back (C22).
2. Biometric 1.1.0 to 1.4.0 changes the lock's library. Release notes first (step 4); every lock path checked on the phone (step 15).
3. The backup format rises to 2: a 1.x release refuses new backups. The backup taken on 1.4.1 before the install is the rollback's data (C22, AC-80); the release notes say so.
4. Two schema changes in one step (a table and a column): one AutoMigration 16 to 17; MigrationFrom16Test on the emulator and ATS Dev's data on the phone prove it first.
5. Massive's rate limit is unverified (C37): the fetch is paced one ticker at a time with a pause, and a refusal (429) keeps what is stored and stops the round; the first fill on the phone shows how long it takes.
6. Massive's free plan or terms can change (C35): the chart falls back to cost and nothing else depends on it.
7. Performance: ~1,080 days × the holdings on each. One Ledger per run; computed off the main thread; a scale test in step 9. If it is slow on the phone, the month-end and visible-range values are computed first (a Build choice asked then).
8. The chart's gestures inside a scrolling screen: a vertical scroll must still scroll the screen, and a horizontal drag must move the chart. A screen test and the phone check it.
9. The release: an R8 fault shows only when the release runs (C23); CI's class check covers one kind. The smoke check is on your data, after a backup on 1.4.1.
10. The two pull requests: nothing else is merged to main between pull request 1's merge and the tag (AC-63).

## 9. Proof
- Commands: spotlessCheck, `.\gradlew.bat :core:assemble :app:assembleDebug`, the test command of CLAUDE.md section 3, `:app:lintDebug`, all with --rerun-tasks, and `:app:compileDebugAndroidTestKotlin`. Test totals from the result files (taken in step 1). The screen tests on the pull request, counted from the three shard artifacts; MigrationFrom16Test among them.
- Before the phone check: 17.json compared with 16.json (each table's SQL); the APK's dex sizes compared with the previous build and a name each step added found in the dex (CLAUDE.md section 6).
- The phone check (step 15) and the release (steps 18 to 21) as listed; the GitHub Release `v2.0.0` with the schema line "17 (was 16)" and the backup format "2 (was 1)".

## 10. Research
- Steps 4 and 5: the release notes of androidx.biometric 1.2.0 to 1.4.0 and of SQLCipher 4.20.0 and 4.21.0. Each fetch, its URL and its reason are shown to you first (CLAUDE.md section 8). developer.android.com may not be fetchable (CLAUDE.md pitfall); then you paste the page, or the library is read with javap.
- No more calls to Massive or Finnhub from this PC are planned; the phone's own calls in step 15 are the proof.

## 11. Decisions (Build)
- Decision 1 (2026-12-18, CR13): one iteration for the build and the release, two pull requests (your decision in Plan).
- Decision 2 (2026-12-18): Claude Code works this iteration.
- Decision 3 (to ask in step 12, before writing it): the chart drawn with Compose Canvas (no new library) or a chart library; weighed by maintainability, test run time and APK size (CLAUDE.md section 8). My leaning: Canvas, as no release library is added (AC-38's list) and the chart has one line.
Others are asked in a step only if two ways of writing the code differ for you.

## 12. Wording to approve (D9)
Proposed in the steps that add it, approved on the phone in step 15: the card's unrealized label; the chart's title, its valued-at-cost legend, the updating, failed and no-key lines, the tapped day's line; the month-end heading and its "valued at cost"; the TalkBack sentences; the history key's row and entry; the last backup's line keeps its approved form with the time added.

## 13. Status and notes
- Draft 2026-12-18.
- Approved 2026-12-18 (your "iteration 51 approved"); committed as e1bfbac.
- Step 1 (2026-12-18): the price key after a restore checked in the code (section 3): no open item. Baseline, all with --rerun-tasks, green in 2 m 51 s: core 589 tests (1 skipped), app debug 1,082, app release 1; 272 `@Test` lines in androidTest; the debug APK 49,368,244 bytes, 12 dex files (classes.dex 18,999,244, classes11.dex 13,868,224, classes8.dex 2,882,004). Lint 8 findings: the 7 listed and a new GradleDependency for androidx.core:core-ktx 1.19.1 (1.20.0 available; lint's index, no Dependabot pull request; listed in CLAUDE.md, not updated here).
- Step 2 (2026-12-18): #277 and #275 applied by hand (gh pr diff: two lines in gradle-wrapper.properties, one in libs.versions.toml). Your A for three reads: Gradle's published SHA-256 of gradle-9.9.4-bin.zip (services.gradle.org 301 to downloads.gradle.org) is b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b, equal to #277's `distributionSha256Sum`; its wrapper jar's is 621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8, equal to the committed jar, so the jar and scripts stay. KSP 2.3.15's notes (gh api): a minimum Gradle 8.13 and Kotlin Gradle plugin 2.2.10 enforced, incremental-build skips, a Java backing-field fix. `gradlew --version`: Gradle 9.9.4. Full run with --rerun-tasks green in 2 m 56 s: 589 (1 skipped), 1,082, 1, as step 1. The debug APK 49,368,244 bytes, every dex the same size as step 1. Lint 8, as step 1, but SQLCipher's notice now names 4.22.0 (#276 offers 4.21.0): step 5 settles which.
- Step 3 (2026-12-18): #273 applied by hand (gh pr diff: `kotlin = "2.5.0"`, the one line for the group). Red first, as on #273's run: LicenceListTest, the only change in the release classpath `org.jetbrains.kotlin:kotlin-stdlib` 2.4.21 to 2.5.0 (no module added or removed). Reviewed: JetBrains' Kotlin standard library, no analytics, no crash reporting, no networking of its own; the same module the list held, a new version; the list's line changed. In the same red run HoldingsScaleTest failed on check 11 (history, SPREAD: under 3 ms, growth 11.0 against 3.0, 3 of 3 tries) while lint and the app tests ran beside it; `:core:test` alone passed (growth 1.8). Green run with --rerun-tasks in 1 m 54 s: 589 (1 skipped), 1,082, 1; HoldingsScaleTest passed with retries (check 11 on its third try, growth 4.7 after 17.7 and 8.4; checks 5, 6 and 7 on their second). The debug APK 49,417,428 bytes (+49,184; 8 dex files changed, Kotlin 2.5.0's standard library). Lint 6: the two Kotlin notices cleared; CLAUDE.md's lint line updated (and SQLCipher's newest named 4.22.0).
