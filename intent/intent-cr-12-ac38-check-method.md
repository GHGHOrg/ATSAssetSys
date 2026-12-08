# intent-cr-12-ac38-check-method.md (CR12, accepted 2026-12-08, revision 2)

Change request CR12, 2026-12-08: a check method for AC-38 that can pass, with the traffic part proven by code and tests instead of a traffic capture.
Base: intent.md v52, CR1 to CR11, spec.md v13.

## Problem
- AC-38 (spec section 11) has never fully passed on any release. 48 (1.4.0) read Logcat by uid only during the smoke check and recorded it as "spec 9"; 49 (1.4.1) did the same and recorded AC-38 as unverified (plan/iterations/49-dependabot-resolution.md, line 3).
- AC-38 says "How traffic and logs are inspected is decided in plan.md", and plan.md has never decided it. Network traffic has been listed as not verified since iteration 11 (open item 39).
- No record makes AC-38 a check for every release: CLAUDE.md section 7 and plan/release.md name only AC-35 and AC-64.
- A traffic capture on the phone (the PC's hotspot with `pktmon`, or PCAPdroid on the phone) is too complex for a per-release check (your decision, 2026-12-08).

## Outcome
1. AC-38's traffic part is proven by the app's code, unit tests of every request it builds, and CI checks, not by a traffic capture: the app connects only to the selected price source, over https, and its requests carry no amount, quantity, note or portfolio name.
2. AC-38's log and crash parts stay hand checks on the phone, on your daily app, the signed release (your A, 2026-12-08): back up, a buy, a sell, a restore of that backup (which replaces the test trades), then a fresh backup, with the system log read for the app's uid throughout.
3. The library part (no analytics or crash-reporting library) is checked on the release APK in CI.
4. plan.md records the method and closes open item 39; plan/release.md gets an AC-38 step for each release; CLAUDE.md section 7 names AC-38 among the checks of each release.
5. CR12 delivers AC-38's method only: the wording, the records, and the unit tests and CI checks the wording relies on. It runs no AC-38 phone check. The first AC-38 check, on 1.4.1, follows CR12 as Copilot's work, and iteration 49's merge record closes on its result.

## Users
- Me.

## Constraints
- Follow the Plan -> Design -> Build -> Test -> Deploy gates. AC-38's new wording is a Design change (spec v14) and needs your approval before Build.
- No app behaviour changes. The new tests and CI checks only read the code, the manifest and the APK.
- Nothing else is entered in your daily app between the backup and the restore, or the restore loses it.
- The system log is read into the scratchpad only. Reports name counts and message kinds, never a ticker, amount, quantity, note, portfolio name or any part of the price key (spec section 9).
- No new tool or app is installed on the phone.

## Decisions taken in Plan (2026-12-08)
1. The buy, sell and restore run on your daily app, the signed release, not on a probe build (your A). AC-38's "In the release build" stays.
2. No traffic capture (your decision: too complex).
3. The traffic part is proven by code, unit tests and CI checks, with AC-38's wording changed to say so (your B). The remaining risk, a connection opened by the platform or a library that the code does not show, is named in Design.
4. AC-38's phone check runs at every release, not only at a release that changes network code, logging or dependencies (your A).
5. 1.4.1, already on your phone, gets the first AC-38 check, without waiting for the next release (your A). It runs after CR12, not in CR12's iteration, and Copilot does it (your correction, 2026-12-08).
6. The iteration is Copilot's (`Agent: Copilot`; CLAUDE.md section 4, one agent per iteration).
7. The tests and CI checks that AC-38's new wording relies on are built in CR12's iteration, with the spec and the records: each request's URL holds only the ticker and exchange, the manifest allows no plain HTTP, and the release APK holds no analytics, crash-reporting or other networking library (your A). The key's header test exists already (FinnhubSourceTest.kt).
8. Iteration 49's merge record waits for the first AC-38 check (decision 5); it cannot say "Done" while AC-38 is unsettled (your correction, 2026-12-08).

## Open questions (Plan)
None remaining.

## Deferred to Design
- AC-38's new wording, and whether the remaining risk gets its own C-number in spec section 2.
- What counts as a request "the app builds", and what each test must show (the URL's parts, the header, the redirect).
- The terms the log scan looks for, and the pass rule.

## Deferred to Build
- The iteration (number, branch), its files and ordered steps.
- The unit tests, the CI checks (manifest, APK libraries) and where they run.
- The plan.md, plan/release.md and CLAUDE.md edits.
