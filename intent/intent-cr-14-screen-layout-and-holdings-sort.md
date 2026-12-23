# intent-cr-14-screen-layout-and-holdings-sort.md (CR14, accepted 2026-12-23)

Change request CR14, 2026-12-23: a new order of sections on Overall and on Net Worth (Total), a collapsible Month-end list, a larger 1-day line on the net worth card, a portfolio's card and Holding detail's header, and a portfolio's holdings list in three sortable columns. One change request and one iteration, ending in a production release (owner's decision, 2026-12-23).
Base: intent.md v52, CR1 to CR13, spec.md v15.

## Problem
1. On Overall the allocation summary comes before the portfolio rows. I look at my portfolios more often than at the allocation, so I have to scroll past the donut to reach them.
2. On Net Worth (Total) the chart "Net worth over time" comes before the composition (CR13). I want the composition, the plain list of what adds up to net worth, right under the card.
3. On Net Worth (Total) the Month-end list under the chart is always open. It grows by one row each month and pushes the breakdowns further down.
4. In a portfolio's holdings list the 1-day gain/loss sits under the unrealized gain/loss in the right column. It is hard to compare the holdings' 1-day moves at a glance.
5. The holdings list is always in ticker order (Holdings.kt; spec view 3 names no order). I cannot see the biggest holdings, or the biggest movers of the day, first.
6. On the net worth card (Overall and Net Worth (Total)) on a portfolio's card (its value, cost and gain/loss at the top of its screen) and in Holding detail's header the 1-day gain/loss line is in a smaller font than the lines above it (spec view 1; wireframe 03 marker 4) and is hard to read.

## Outcome
1. **Overall.** The portfolio rows come before the allocation summary ("Allocation by" and its donut). Nothing else on Overall changes.
2. **Net Worth (Total).** The composition comes right after the net worth card, then Net worth over time with its Month-end list, then the five breakdowns.
3. **Month-end.** The Month-end list is collapsed each time Net Worth (Total) opens; tapping its heading opens it, and tapping again collapses it. Its state is not kept (owner's choice B, 2026-12-23).
4. **Holdings list.** A portfolio's holdings list has three columns, each with a heading:
   - the ticker, with the shares as a smaller line under it (owner's choice A, 2026-12-23);
   - the 1-day gain/loss in dollars, with its percentage under it, both colored as today (owner's choice A, 2026-12-23);
   - the market value, with the unrealized gain/loss and its percentage under it.
   The stale or "no price" flag stays on the row.
5. **Sorting** (owner's answer, 2026-12-23).
   - Tapping the ticker heading sorts by ticker, A to Z; tapping it again reverses the order.
   - Tapping the 1-day heading opens a menu with two choices: by percent and by value (dollars).
   - Tapping the third column's heading opens a menu with three choices: market value, unrealized gain/loss by percent, unrealized gain/loss by value (dollars).
   - Choosing the order already in force reverses its direction.
   - One sort order applies to every portfolio. It is kept on the phone as app state, as the last-backup moment is (spec section 3): it survives closing, locking and restarting, it is not in the backup file, and a restore does not bring one (owner's choice A, 2026-12-23). The first time, the list is in ticker order, A to Z.
6. **The cards' 1-day line.** The 1-day gain/loss line is in body size, the same as the unrealized gain/loss line above it, and stays indented: on the net worth card on Overall and on Net Worth (Total) (owner's choice A, 2026-12-23), on a portfolio's card at the top of its screen (owner's request, 2026-12-23, given the same form), and in Holding detail's header (owner's choice A, 2026-12-23). The 1-day figures in rows (Overall's portfolio rows, the Portfolios list) are not changed by this item.
7. **Production release.** The iteration ends with a production release: version 2.1.0, tag v2.1.0 (a new feature and a database schema change the app migrates; CLAUDE.md section 4), signed with the release key and installed over my daily app with `adb install -r`, following plan/release.md, with the release checks (AC-35, AC-64 and the AC-38 log check) passed (owner's choice A, 2026-12-23).

## Users
- Me.

## Constraints
- Follow the Plan -> Design -> Build -> Test -> Deploy gates. No code before an approved spec and iteration file.
- No figure changes: every value shown keeps its rule, rounding and color (spec 4.8, 4.10; CR5, CR6). Only where it sits, and the holdings' order, change.
- The backup format stays 2: the sort order is app state, not a setting, so the file does not change and 2.0.0 still reads 2.1.0's backups.
- The sort menus are drawn inside MainActivity's window, as the portfolio screen's ⋮ menu is, so the cover screen does not take the focus from them (CLAUDE.md, known pitfalls).
- New and changed screens follow the screen-model and screen-test rules (CR2, CR3, AC-61): the largest font in landscape, TalkBack text with every figure, layers and menus kept in MainActivity's window. Colors, type, shapes, spacing and icons come from the design system's tokens only (CR7, CR9, C30).
- No new kind of data leaves the phone; nothing is logged (spec section 9).
- Keep minSdk 33 and targetSdk 37 unchanged.
- One iteration with two pull requests, as every release since 38c (AC-63): the build with the version raise, merged so the tag sits on main's merge commit; then the release's records.
- The owner pushes, creates and merges pull requests.

## Open questions (Plan)
None remaining. Shares under the ticker, the 1-day column in dollars and percent, the sort menus, the kept sort order, Month-end collapsed each time, the cards' 1-day line in body size and indented, and a 2.1.0 release (owner's answers, 2026-12-23).

## Deferred to Design
- The spec edits: section 3 (the sort order as app state), views 1, 2, 3 and 6, the navigation outline, the acceptance criteria touched (the holdings row's TalkBack text, AC-61) and new ones, and the wireframes 01, 02 and 03.
- Where the sort order is stored (a database schema change the app migrates), and that a restore leaves it as it is.
- How a heading shows the order in force and its direction within the design system's icons, the menus' look, and what TalkBack reads for each.
- How ties sort, and where rows with no price (4.8) and fully sold holdings with 0 shares go in each order.
- How the three columns fit at the largest font in landscape and in portrait, and Holding detail's fixed header with its larger line (it scrolls with the tabs once it takes over half the screen's height; CLAUDE.md, known pitfalls).
- Wording for every new label and menu choice (D9).

## Deferred to Build
- The iteration branch, files and ordered steps.
