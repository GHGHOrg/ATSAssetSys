# intent-cr-15-design-system-1-8.md (CR15, accepted 2026-12-26)

Change request CR15, 2026-12-26: ATS moves its pinned version of the Corporate Design System from v1.0.0 to v1.8.0 and takes everything in the system's finance pack except the endorsement mark.
Base: intent.md v52, CR1 to CR14, spec.md v16, main at 655d9df. Input: the design system's brief of 2026-12-26 (GHGHOrg/corporate-design-system). The brief approves nothing here. Statements marked "brief" were not checked in ATS; those marked "tag" were read on 2026-12-26 in the signed tag v1.8.0 (commit acca6ba, good signature), without running its code.

## Problem
1. ATS is built on v1.0.0 of the design system (design/PIN.json). The latest release is v1.8.0 (brief), so ATS gets none of the changes since.
2. The pin cannot simply be raised:
   - design-pin.sh refuses v1.8.0: one of the system's own checks reads files at HEAD, and the script's scratch repository has none (brief).
   - The color files now also hold raw colors (hues) and slots that point to them (brief). The build turns every color token into a Kotlin name (app/build.gradle.kts, TokenFile.kotlin), and names with a dot in them do not compile.
   - The system's own colors are now grey surfaces and red errors (brief). In ATS red means a loss (spec section 6, Number format and color). The finance pack points the same roles back to navy and bronze.
   - TokenFilesTest and ThemeTokensTest read the system's color files directly. Both would compare the app with the wrong colors, and ThemeTokensTest would also expect the hues and slots in the theme.

## Outcome
1. **The pin is v1.8.0**, raised with design-pin.sh refresh, with the tag's signature and its own checks passed.
2. **ATS uses the finance pack, except the endorsement mark** (owner's choice C, 2026-12-26). The core's color roles take the pack's palette, so ATS keeps its navy surfaces and bronze errors, in light and dark. Gain and loss (also on the summary card), cash's slice, the donut's sizes, the split ratio field's width and the portfolio, allocation and cash icons come from the pack itself, no longer from the core's old names. Their values and icon files equal today's (tag), so none of them changes the look. The app's code uses color roles only, never a hue or a slot.
3. **One existing color changes** (tag: 1 of today's 47): the error bronze, light #7A541F to #7F5714 and dark #E2BF8D to #B7A182. In light it is barely visible; in dark it is visibly greyer and darker. Every other existing color, size, icon and font stays as it is.
4. **A wrong color source fails the build**: a missing finance file, or tokens that point at each other in a loop, stops the build with a clear message.
5. **Status icons get their own colors** (owner's choice A, 2026-12-26, after seeing both options drawn; values from the tag): the notice banner's info steel blue (#5185C7 light, #73B1FF dark), the warning line's triangle amber (#A5721B light, #BA7F14 dark), the done heading's check violet (#8B45FA light, #6E7CFD dark). Only the icons change; the words beside them keep the main text color.
6. **Production release.** The iteration ends with a production release: version 2.2.0, tag v2.2.0 (a change of style only is MINOR; CLAUDE.md section 4), signed with the release key and installed over my daily app with `adb install -r`, following plan/release.md, with the release checks (AC-35, AC-64 and the AC-38 log check) passed (owner's choice A, 2026-12-26).

## Users
- Me.

## Constraints
- Follow the Plan -> Design -> Build -> Test -> Deploy gates. No code before an approved spec and iteration file.
- This raise changes a value ATS uses, so it is a change request (C30). spec.md section 6 changes first, then the tests; no test is loosened.
- Nothing in design/ is edited by hand, and nothing changes in the design system's repository. The signature check of design-pin.sh stays as it is.
- Gain and loss keep their colors. Red stays for losses only, green for gains only (CR7).
- The contrast rules hold in both themes (spec section 6, Accessibility (4)): 4.5 to 1 for text, 3 to 1 for icons.
- No figure, wording, stored data or backup format changes. No new library, and nothing is fetched while the app runs (spec section 9).
- Any third-party licence that comes with values or files ATS newly ships is shown in About (C27, AC-70).
- One agent for the iteration (CR8). The owner pushes, creates and merges pull requests.

## Not in this change
- The group's endorsement mark on About, which the design system asks of an app on the finance pack since v1.7.0 (brief). It gets its own change request once the group's brand team has delivered the artwork and wording; until then ATS departs from that rule, and the departure is recorded (owner's choice A, 2026-12-26).
- Moving the core's other old names to their new ones (for example gold and slices 1 to 6) and renaming the icon drawables. The old names work until the design system's v2.0.0 (tag); a later change request does this before ATS moves to that version.
- The Dependabot updates and security alerts.

## Open questions (Plan)
None remaining. The endorsement mark in its own change request, the status icons in this one, a 2.2.0 release, and the whole finance pack except the mark (owner's answers, 2026-12-26).

## Deferred to Design
- The spec edits: section 6 (the error colors; the status icons' colors), C30 and K9 (the finance pack as a source of ATS's colors, sizes and icons), and the criteria touched.
- How spec section 6 words the amber warning icon beside the bronze error: in light the two are close, so shape and words tell them apart (Accessibility (5)). The values come from the design system and are not changed in ATS.
- Confirming that no licence row is added to About: the tag's README names only fonts and Lucide as third-party parts, and ATS takes none of its new script fonts.

## Deferred to Build
- How the build takes the finance pack: reading its files in the generator (the brief's leaning), the release's finished JSON files, or Android resources; and how the pack's own names appear in the theme.
- The net worth chart takes its height from the donut's size (NetWorthChart.kt), which moves to the pack; which token it uses then.
- The change to design-pin.sh and its test case, the iteration file and the order of steps.
