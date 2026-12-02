# intent-cr-09-design-system-repo.md (CR9, final)

Change request CR9, 2026-12-02: the Corporate Design System moves from the ATS repo into a repository of its own, so other apps can use it.
Base: intent.md v52, CR1 to CR8, spec.md v10, CLAUDE.md as on main at 8af5f58. Discussion: the Plan questions of 2026-12-02 (question 1: platforms; question 2: visibility, C), and design/decisions.md D-21, which chose option C (a repository of its own) to follow once option B (in the ATS repo) was built. Accepted 2026-12-02.

## Problem
- The Corporate Design System sits inside one app's repo, under design/ (CR7, iteration 44a, released in 1.3.0). A second app could only copy it, and copies drift apart.
- I want to use it in other apps later, Android and web (question 1), without making this move complicated.
- The system does not hold all of its own source: the Asap font files exist only as ATS resources (app/src/main/res/font/), and the Component Catalog drawing sits among ATS's screen drawings (spec/wireframes/design/component-catalog.html).
- ATS's build reads design/tokens/ and design/icons/ straight from its own repo (app/build.gradle.kts, DesignTokensKotlin; TokenFilesTest, ThemeTokensTest), so the move must not break ATS.

## Outcome
1. **A repository of its own**: the Corporate Design System has its own GitHub repository, with the same visibility as the ATS repo (question 2, C). It leads: every change to the system starts there (D-22's "the repo leads" moves with it).
2. **Only the platform-neutral source moves**: README.md, decisions.md (D-01 to D-47, its history kept), the three DTCG token files, the Lucide icons with LICENSE-lucide and icons.json, the Asap font files with fonts.json and OFL-asap.txt, and the Component Catalog drawing.
3. **Versions**: the system is released as tagged versions, so an app pins one.
4. **ATS uses a pinned version, read-only**: nothing of the system is edited in the ATS repo. ATS's look, figures and behaviour do not change: the same tokens, the same generated theme, the same icons and fonts in the APK.
5. **ATS keeps its own use of the system**: the conversion to Kotlin (DesignTokensKotlin), the vector drawables, the font resources, TokenFilesTest and ThemeTokensTest (or what remains of them), its screen drawings in spec/wireframes/design/ (all but the catalog), and its own choices within the system (for example D-37, ATS's bottom bar).
6. **design/ leaves the ATS repo**, or only a pointer to the new repository stays there (Design decides).

## Not in this change
Each becomes its own change request when a second app needs it:
- a web output (CSS variables or similar);
- a shared Android theme library;
- writing the Figma set (D-23) and the figma-workflow spike (draft pull request #196).

## Users
- Me, for ATS and my later apps.

## Constraints
- ATS's CI keeps running on ubuntu-26.04, with no new secret if one can be avoided.
- Nothing is fetched while the app runs: fonts and icons stay files in the APK (spec section 9; CR7 Constraints).
- The licence notices (SIL OFL 1.1 for Asap; ISC and MIT for Lucide) travel with the files, and ATS's About keeps listing them (D-45).
- One agent per iteration (CLAUDE.md section 4).
- If the APK does not change, no release is needed (Design confirms).
- Every rule that names design/ is updated: CLAUDE.md (sections 5 and 6, and its copy for Copilot), spec section 14 (K9) and section 6, and the iteration records that point there only where they are still in force.

## Open questions (Plan)
None remaining.

## Deferred to Design
- How ATS gets the pinned version (a git submodule, a copy refreshed by a script, a package), and how its CI reads it.
- Whether design/ stays in ATS as a pointer.
- The new repository's name, its own CLAUDE.md and CI, and which of TokenFilesTest's checks move there.
- The spec edits: section 14 (K9) and section 6's visual identity paragraph.
- How decisions are numbered from here: the system's D-numbers in the new repository, ATS's own choices in ATS.

## Deferred to Build
- The iterations and their order (plan.md).
- How the files move: with their git history or as a plain copy.
- The CI changes in both repositories.
