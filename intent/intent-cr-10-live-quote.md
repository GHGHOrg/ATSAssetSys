# intent-cr-10-live-quote.md (CR10, final)

Change request CR10, 2026-12-06: a live market quote on the buy and sell screens and their reviews.
Base: intent.md v52, CR1 to CR9, spec.md v11. Discussion: the session of 2026-12-06 (not written to a file).

## Problem
- While I enter a buy, I can't see the market price. The buy screen shows only the price per share worked out from what I type (total ÷ quantity, spec 4.3). A ticker I don't hold yet has no price in the app at all.
- A held ticker's stored price can be hours old: prices refresh only on unlock, pull-to-refresh or when the network comes back. Only Holding detail shows a per-share price.

## Outcome
1. **Screens** (decided 2026-12-06, open questions 2 (C), 7 (A) and 11 (A)): the buy screen, the sell screen and their review screens, including the prefilled screens and the combined review of Reverse and re-enter on a buy or sell (wireframes 10a, 10c). No other screen changes.
2. **What the quote line shows** (open question 4, C): the latest price, its change against the previous close in dollars and percent, the day's high and low, and the quote's time. For example "Market $160.00 +$2.00 (+1.27%), high $161.20, low $157.90, as of 14:32 ET". The change uses the gain/loss colors and signs of spec section 6, Number format and color, and color never carries the meaning alone.
3. **When it is fetched** (open questions 3 and 10, A): once when the ticker is filled in, again when the review opens, and by pull-to-refresh (swipe down) on each of these screens. No timed refresh.
4. **Kept** (open question 5, A): a fetched quote becomes that ticker's latest price everywhere, the same as a refresh of one ticker, so other screens agree with it. A ticker not held yet is kept once the buy is saved.
5. **No judgement of my price** (open question 6, A): the review shows the quote beside my price per share. Nothing is flagged or blocked, and spec 4.3's "No check against market price" stays.
6. **When it can't be fetched** (open question 8, A): offline, no key, a source failure or the rate limit: the line shows the stored price marked stale with its age, or "no price" for a ticker never priced, and the screen's quiet refresh-failed line. Entry and save work exactly as today.
7. **Outside market hours** (open question 9, A): the time shows with the quote's own date when it isn't today in New York ("as of 2026-12-04 16:00 ET"), and the time only when it is today. No "market closed" label.

## Users
- Me.

## Constraints
- Free tier only: Finnhub's free plan, 60 calls a minute (plan/spikes/price-source.md, section 11). At most about three calls per trade (the ticker, the review, each swipe).
- Only ticker symbols and the key header leave the phone; nothing is logged (spec section 9; K4 is the only caller of the source).
- K4 only writes prices and instrument data (spec section 14, dependency rule 2). The ticker check of spec 4.3 is unchanged.
- Exact arithmetic, rounded once (spec 4.10). Number format and color as spec section 6.
- Nothing is cut off at the largest font or in landscape, and TalkBack reads the line in full (spec section 6, Accessibility; AC-61).
- Each changed screen gets a screen model (CR2) and the screen tests that apply (CR3, AC-61).
- Wording that spec.md does not give (the line's labels, its TalkBack text) is D9: shown to me and approved.
- A new feature: the next release is 1.4.0 (CLAUDE.md section 4), shipped through the release process (CR4, plan/release.md).

## Open questions (Plan)
None remaining. All were answered on 2026-12-06:
1. What is missing today: "during buying process, user cannot see live price". See Problem.
2. Answered (C): see Outcome 1.
3. Answered (a fetch when the ticker is filled in, plus pull-to-refresh): see Outcome 3.
4. Answered (C): see Outcome 2.
5. Answered (A): see Outcome 4.
6. Answered (A): see Outcome 5.
7. Answered (A): see Outcome 1.
8. Answered (A): see Outcome 6.
9. Answered (A): see Outcome 7.
10. Answered (A): see Outcome 3.
11. Answered (A): see Outcome 1.

## Deferred to Design
- The spec edits: 4.3 (the quote on entry, the check unchanged), 4.8 and section 7 (a one-ticker fetch, what is kept), section 6 (buy and sell entry, the review, Reverse and re-enter, Number format and color: a price's own change, shown here only), wireframes 10a and 10c, and new or changed acceptance criteria.
- Whether the day's high and low are stored with the price (a database schema change) or held only while the screen is open; whether the backup format changes (expected: no, prices are not in the file, spec section 8).
- **[UNVERIFIED]** Whether Finnhub's /quote gives the high and low (`h`, `l`) for every ticker, and for which session outside market hours.
- Where the line sits on the sell screen (above the lot list), and how swipe-down works on a scrolling form.

## Deferred to Build
- The iterations and their order (plan.md): one iteration with its release, as 43, or two, as 44a and 44b.
- Screen models, screen tests and D9 wording.
