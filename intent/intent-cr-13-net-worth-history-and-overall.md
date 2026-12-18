# intent-cr-13-net-worth-history-and-overall.md (CR13, accepted 2026-12-18)

Change request CR13, 2026-12-18: net worth over time as a chart, the open Dependabot updates, the backup time with seconds, Sector as the starting allocation on Overall, and the unrealized gain/loss on the net worth card. All five in one change request and one iteration, ending in a production release (owner's decisions, 2026-12-18).
Base: intent.md v52, CR1 to CR12, spec.md v14.

## Problem
1. The app shows net worth only as of today. I cannot see how it changed since the opening balance. Performance over time was deferred past v1 (spec section 1, "Planned for later versions", decision D11).
2. Dependabot has five open update pull requests; three of their builds are red (table below).
3. "Last backup" shows only the date and the zone. Two backups on one day cannot be told apart.
4. "Allocation by" on Overall starts on Asset type. I mostly want Sector.
5. The net worth card on Overall shows net worth, Investments and the 1-day gain/loss, but no unrealized gain/loss. That figure is shown only per portfolio and per holding.

## Identified items (Dependabot)
GitHub inventory on 2026-12-18: no open Dependabot security alerts; five open update pull requests.

| Pull request | Update | Branch | Checks on 2026-12-18 |
|---|---|---|---|
| [#277](https://github.com/GHGHOrg/ATSAssetSys/pull/277) | Gradle wrapper 9.9.3 to 9.9.4 | `dependabot/gradle/gradle-wrapper-9.9.4` | build and screen tests pass |
| [#276](https://github.com/GHGHOrg/ATSAssetSys/pull/276) | `net.zetetic:sqlcipher-android` 4.19.1 to 4.21.0 | `dependabot/gradle/net.zetetic-sqlcipher-android-4.21.0` | build fails, screen tests pass |
| [#275](https://github.com/GHGHOrg/ATSAssetSys/pull/275) | `com.google.devtools.ksp` 2.3.14 to 2.3.15 | `dependabot/gradle/com.google.devtools.ksp-2.3.15` | build and screen tests pass |
| [#274](https://github.com/GHGHOrg/ATSAssetSys/pull/274) | `androidx.biometric:biometric` 1.1.0 to 1.4.0 | `dependabot/gradle/androidx.biometric-biometric-1.4.0` | build fails, screen tests pass |
| [#273](https://github.com/GHGHOrg/ATSAssetSys/pull/273) | the kotlin group, 2 updates | `dependabot/gradle/kotlin-3d5f94fd7c` | build fails, screen tests pass |

The failed builds' logs were not read yet. A likely cause is LicenceListTest (AC-38, CR12), which turns red on any change of a release library until its list is reviewed and updated (CLAUDE.md, known pitfalls). Not verified.

## Outcome
1. **Net worth over time.** A chart of net worth with one point per day, from the opening balance's date to today. A day's value is the cash balance at the end of that day plus, for each holding, the shares held at the end of that day × that day's closing price: market value, not cost (owner's choice A, 2026-12-18). The chart scrolls horizontally and zooms in and out. It is a new section on Net Worth (Total), under the net worth card, reached as today by tapping net worth on Overall; Overall and the bottom bar do not change for it (owner's choice A, 2026-12-18).
2. **Dependabot.** The five pull requests above are resolved, with compatibility reviewed and the required checks passing. An item that cannot safely be resolved is recorded with the reason. Each linked branch gets a clear disposition.
3. **Backup time.** "Last backup" shows the date, the time as hh:mm:ss and the zone.
4. **Allocation by.** On Overall, "Allocation by" starts on Sector each time the app is opened or unlocked. The choice is still not saved.
5. **Unrealized gain/loss.** The net worth card on Overall shows the unrealized gain/loss of all open holdings in dollars and percent, in the same form and colors as a portfolio's (CR6), for example +$80.00 (+6.67%); the percent is that gain over the cost of all open holdings (owner's choice A, 2026-12-18).
6. **Production release.** The iteration ends with a production release of all five items: version 2.0.0, tag v2.0.0, signed with the release key and installed over my daily app with `adb install -r`, following plan/release.md, with the release checks (AC-35, AC-64 and the AC-38 log check) passed (owner's decision, 2026-12-18).

## Users
- Me.

## Constraints
- Follow the Plan -> Design -> Build -> Test -> Deploy gates. No code before an approved spec and iteration file.
- One iteration for all five items and the release, with two pull requests, as every release since 38c (CLAUDE.md, known pitfalls; AC-63): first the feature pull request, which carries the five items and the version raise to 2.0.0 and is merged so the tag sits on main's merge commit; then, after the release, a records pull request with the release steps' records. The Dependabot updates come first, each its own green step, before any feature work, so a failure can be traced to one change.
- Exact arithmetic (spec 4.10) for every figure the chart or the card shows.
- No new kind of data leaves the phone: a history request sends what a price request sends today, a ticker to the chosen price source, with the key in the header only (spec section 9; CLAUDE.md, known pitfalls). Nothing is logged.
- A new library, a chart library included, passes the AC-38 review (LicenceListTest). No analytics or crash reporting.
- New and changed screens follow the screen-model and screen-test rules (CR2, CR3, AC-61) and take colors, type, shapes, spacing and icons from the design system's tokens only (CR7, CR9, C30).
- Keep minSdk 33 and targetSdk 37 unchanged.
- Do not change application behaviour or weaken tests to make an update pass.
- Version: performance over time is a milestone, so the release is 2.0.0 (CLAUDE.md, section 4).
- The owner pushes, creates and merges pull requests, and deletes remote branches.

## Open questions (Plan)
None remaining. The chart sits on Net Worth (Total), and the card shows the unrealized gain/loss in dollars and percent (owner's answers, 2026-12-18).

## Deferred to Design
- The D11 checks: a free source with daily closing prices back to the first transaction, and how split-adjusted prices are turned back into as-traded values when splits are entered by hand (spec section 7, [UNVERIFIED]). Checking a source needs a web fetch, asked first.
- Where past prices are kept (a schema change the app migrates), whether a backup carries them (a backup format change would also be a breaking change), and how they are fetched: once and then day by day, within the source's rate limits, and offline.
- What a day without a closing price shows (a weekend, a holiday, a ticker not yet listed or no longer listed).
- The chart: drawn in Compose or with a library, its starting zoom, what TalkBack reads, and the largest font in landscape.
- Whether the unrealized gain/loss also shows on Net Worth (Total)'s card, which view 2 calls "the same net worth card as on Overall", and where it sits among the card's lines.
- Wording for every new label and message (D9).
- The spec edits: section 1 and "Planned for later versions", D11, views 1 and 2, section 9's "Last backup", AC-68, and new acceptance criteria.
- The compatibility work for each Dependabot update.

## Deferred to Build
- The iteration branch, files and ordered steps.
