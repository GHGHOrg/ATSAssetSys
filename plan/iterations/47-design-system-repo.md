# plan/iterations/47-design-system-repo.md

Stage: Build. Status: approved 2026-12-02 (your A); step 1. Agent: Claude Code (CLAUDE.md section 4).
Source: intent/intent-cr-09-design-system-repo.md (CR9, final, 305b783); spec.md v11 (Design, 0df976e: C29, C30, section 6 Visual design, K9); CLAUDE.md as on main at 8af5f58 plus 0df976e's line in section 5.

## 1. Outcome
The Corporate Design System lives in its own public repository, GHGHOrg/corporate-design-system, which leads, with its own checks and a first tag v1.0.0. ATS's design/ becomes a read-only copy of that tag, with a pin file, checked in CI; ATS's generated theme and APK are unchanged.

## 2. Refs
- intent-cr-09: Outcome 1 to 6, Not in this change, Constraints, Deferred to Build.
- spec.md v11: C29, C30, section 6 (Visual design), section 14 (K9), section 9 (nothing fetched at run time), AC-73 (unchanged: spec/wireframes/design/ stays).
- design/decisions.md D-21 (option C), D-22 (the repo leads), D-47 (Lucide 1.72.0); design/fonts/fonts.json (each font's git blob).
- app/build.gradle.kts (DesignTokensKotlin, designTokens, designIcons); TokenFilesTest, IconFilesTest, ThemeTokensTest.

## 3. Out of scope
- Any change to the app's look, figures or behaviour; no release (C30: the APK is unchanged; intent Constraints).
- A web output, a shared Android theme library, the Figma set (D-23) and the figma-workflow spike (#196): intent, Not in this change.
- Hooks or permission rules for the new repository (CLAUDE.md section 8: no guard changes without asking; none asked for).

## 4. Build decisions (2026-12-02)
1. ATS gets the pinned version as a **copy in design/**, refreshed by a script from a tag, with a pin file; a CI check fails when the copy differs from the tag (your A). Gradle's paths and the four workflow checkouts stay as they are.
2. The files reach the new repository as a **plain copy**; its first commit names ATS at 0df976e as the source; the history stays in ATS (your A). So design/ stays in ATS, as the pinned copy (intent Outcome 6).
3. **Fonts**: res/font/ stays committed; a new unit test, FontFilesTest, checks each file's git blob against fonts.json and the pinned copy (your A).
4. The repository is **GHGHOrg/corporate-design-system**, public like ATS (your A; Plan question 2, C; ATS read as PUBLIC with `gh repo view`, 2026-12-02).
5. **Checks split** (your B): TokenFilesTest's four system checks (light and dark hold the same tokens; each hex matches its components; every reference resolves; the card shadow has two layers) move to a script in the new repository's CI; ATS keeps the two spec 6 checks (colors, sizes). They move, they are not dropped: the script runs them on every pull request and tag there, and ATS's refresh script runs them again on the fetched tag before it copies.
6. The script is **Node**, built-in modules and `node:test` only, no packages: Python and jq are not installed on this PC, Node v26.2.0 is (checked 2026-12-02), and GitHub's ubuntu runner has Node. The Node version and actions/setup-node's version are looked up on the day (CLAUDE.md section 8).

## 5. Layout
New repository (all LF in git; `.gitattributes`: `* text=auto`, `*.ttf binary`):
```
README.md            the system's README, its opening updated: this repository leads (D-48)
decisions.md         D-01 to D-47 unchanged, plus D-48 (the move)
CLAUDE.md            how to work here (section 7 of this file)
tokens/              the three DTCG files, unchanged
icons/               lucide/*.svg, LICENSE-lucide, icons.json, unchanged
fonts/               fonts.json, OFL-asap.txt, and the eight .ttf files under their original names (fonts.json "file")
catalog/             component-catalog.html (the working version; ATS keeps its frozen copy, C29, C30)
scripts/             token-check.mjs, token-check.test.mjs
.github/workflows/   check.yml: the checks on every pull request and tag, ubuntu-26.04
```
ATS's design/ after the move = exactly the pinned set (README.md, decisions.md, tokens/, icons/, fonts/) of the tag, plus `PIN.json` (repository URL, tag, commit). The catalog, CLAUDE.md, scripts and workflows are not copied.

## 6. Files (ATS)
- design/: replaced by the pinned copy of v1.0.0 (fonts/ gains the eight .ttf files; README.md and decisions.md as tagged); design/PIN.json new.
- .github/scripts/design-pin.sh: new. `refresh <tag>` fetches the tag into a scratch folder (depth 1, https, no token), runs the tag's own checks with Node, then writes the pinned set into design/ and PIN.json. `check` compares each file under design/ (but PIN.json) with the pinned tag's file by git blob (`git hash-object`, so line endings in the working copy don't matter), and fails on a changed, missing or extra file.
- Departure 5 (step 6): PIN.json records the tag's tree as well as its commit, and `check` compares the tag's tree with the pinned one, then each file. The tree proves the content, and it lets design-pin-test.sh use tags on trees (CLAUDE.md pitfall, 38b step 3), so its made-up versions need no commit and nothing is signed. ci.yml also gets actions/setup-node@v7 (Node 26) before the new step, since the test's refresh runs the made-up tags' checks with Node and the runner image's own Node is not verified.
- Departure 3 (step 3): the new repository gets .github/dependabot.yml for the github-actions ecosystem in step 5; its check workflow's actions are its only dependencies.
- Departure 2 (step 4), withdrawn the same day: the new repository was first created with SHA-256 object ids, which would have kept `check` from comparing blob ids with ATS's (SHA-1). At your request it was deleted locally and on GitHub and created again with SHA-1, so the plan above stands unchanged (section 13, step 4).
- .github/scripts/design-pin-test.sh: new. In a scratch folder with a made-up tagged repository: check passes on a fresh copy and fails on a changed, a missing and an extra file.
- .github/workflows/ci.yml: one step running the test and `check`, beside the copy check (section 3 of CLAUDE.md).
- app/src/test/…/ui/theme/FontFilesTest.kt: new.
- app/build.gradle.kts (departure 1, step 2): the unit tests get design/fonts/ as `atsassets.fonts`, beside the tokens and icons, and design/fonts/ and res/font/ are the test task's inputs, so a changed font runs the tests again.
- app/src/test/…/ui/theme/TokenFilesTest.kt: the four system checks removed (decision 5); the two spec 6 checks stay.
- CLAUDE.md: section 3 (the pin commands), section 5 (design/ is a pinned copy; the new repository), section 6 (the token-files pitfall names the new repository and the pin), and its copy regenerated.
- plan.md: section 2, rows 47 in sections 4 and 11, the change log.
- This file.

## 7. The new repository's CLAUDE.md (step 4; wording shown to you first)
Short: what the system is; the repository leads and every change starts here, by pull request; decisions continue at D-48; the version rule (section 12, decision 2); the checks' command (`node --test "scripts/*.test.mjs"`, departure 4); line endings; the same ask-first and never-push rules as ATS's CLAUDE.md section 8, with no hooks (out of scope). An app's own choices are recorded in the app, not here.

## 8. Order of work
Each ATS step ends with spotlessCheck, build, tests and lint (--rerun-tasks) and the report; then I stop. Steps in the new repository end with its checks and the same report.
1. This file and plan.md's lines; the branch iter-47-design-system-repo from this branch (asks).
2. ATS: FontFilesTest, first part: each res/font/ file's git blob equals fonts.json's `gitBlob`. Full run.
3. You: create the empty public repository GHGHOrg/corporate-design-system on GitHub (no README, licence or .gitignore) and clone it to E:\GHRepo\corporate-design-system.
4. New repository, first commit on main (a plain copy, decision 2): the layout of section 5 without scripts/ and .github/; README's opening and D-48; its CLAUDE.md (section 7). Each file written outside ATS asks. The eight .ttf files copied from res/font/ under their original names, each blob checked against fonts.json. You push.
5. New repository: token-check.mjs and its tests (the four checks, each shown failing on a broken made-up file), check.yml; on a branch, its pull request (you), green, merged (you). You tag v1.0.0 on main (the release hook asks if I run `git tag`; a signed tag is yours).
6. ATS: design-pin.sh and its test, the CI step; `refresh v1.0.0`; FontFilesTest's second part (the pinned copy's .ttf equal to res/font/); TokenFilesTest's four checks removed. Proof that nothing changed: DesignTokens.kt's SHA-256 and each classesN.dex's size in the debug APK before and after (CLAUDE.md pitfall).
7. ATS: CLAUDE.md (sections 3, 5, 6), its copy regenerated and checked.
8. The review against CR9 and spec v11 (Ruleset A rule 6), findings by severity; the pull request (you).

## 9. Stubs
None.

## 10. Risks
1. **The four moved checks no longer run in ATS's unit tests.** A tag made without them green could reach ATS. Mitigation: `refresh` runs the tag's own checks before it copies, so a broken tag is refused at the raise; the new repository's CI runs them on every pull request.
2. **Line endings differ between the two repositories' working copies.** A byte comparison would fail on CRLF against LF. Mitigation: `check` compares git blobs (`git hash-object`, which applies each file's line-ending rules); the test covers a CRLF working copy. **[UNVERIFIED]** until step 6 runs on Windows and on the runner.
3. **ATS's CI now needs github.com reachable for one step.** A GitHub outage turns that step red. Accepted: the rest of CI already depends on GitHub.
4. **Work in a second folder from this session.** ATS's hooks run on every call of this session, but the new repository has no hooks of its own when worked from its own session. Mitigation: its CLAUDE.md states the rules; hooks there are out of scope (section 3).
5. **design/README.md still describes ATS in places** ("The look today, read from the code"). Mitigation: only its opening changes now (D-48); a fuller app-neutral README comes with the second app's change request.

## 11. Proof
- ATS: spotlessCheck, build, tests, lint (--rerun-tasks); `bash .github/scripts/design-pin-test.sh`; `bash .github/scripts/design-pin.sh check`; CI green on the pull request with the new step.
- The generated theme unchanged: DesignTokens.kt's SHA-256 equal before and after step 6; the debug APK's classesN.dex sizes equal, and the font and drawable resources unchanged.
- New repository: `node --test "scripts/*.test.mjs"` green locally (departure 4: `node --test scripts/` runs the folder as a module in Node 26 and fails); check.yml green on its pull request and on main; each of the four checks shown red on a broken made-up file.
- `refresh v1.0.0` leaves `git diff` showing only design/fonts/*.ttf, README.md's opening, decisions.md's D-48 and PIN.json as changes under design/.

## 12. Decisions needed from you
0. Settled 2026-12-02 (your A): this file and plan.md's row 47 approved.
1. Settled 2026-12-02 (your A, A, A, A, B): decisions 1 to 5 of section 4.
2. Settled 2026-12-02 (your A): the new repository's version rule: MAJOR when a token, icon or font is removed or renamed, or the file format changes; MINOR when one is added or a value changes; PATCH for README, decisions and catalog only. An app pins a tag, so no change reaches it unasked (C30). The first tag is v1.0.0, the system as ATS 1.3.0 uses it.

## 13. Status and notes
Approved 2026-12-02 (your A). On iter-47-design-system-repo, branched from intent-cr-09-design-system-repo after the intent (305b783) and Design (0df976e) commits.
- Step 1 committed (362a101): spotlessCheck, build, tests, lint green (1,637 tests, 1 skipped; lint 7 findings, as listed in CLAUDE.md).
- You asked (2026-12-02) to go on through the steps until a commit is needed, with one commit per step; each green step's tree is held through a scratch index (CLAUDE.md pitfall) and committed in order after your yes.
- Step 2 built: FontFilesTest (5 tests: the index's eight files; each res/font/ file's git blob equal to fonts.json's `gitBlob`; res/font/ holds only those; the OFL notice; the blob helper against git's empty-file id). Before the run, `git hash-object` of each res/font/ file equalled its `gitBlob` (8 of 8). Departure 1: app/build.gradle.kts passes design/fonts/ (section 6). Full run green (1,642 tests, 1 skipped; lint 7 findings). Committed (027c459, your yes).
- Step 3 (you, 2026-12-02): GHGHOrg/corporate-design-system created, public, empty; cloned to E:\GHRepo\corporate-design-system. It was first created with SHA-256 object ids (departure 2, withdrawn), then deleted and created again with SHA-1 before anything was pushed. Its settings: as ATS's, with the ruleset after step 4's push and its own required checks after step 5 (the list given 2026-12-02); dependabot.yml for github-actions in step 5 (departure 3).
- Step 4 (new repository): its CLAUDE.md follows the full SDLC playbook (your B), with its own intent, spec and plan starting at its first change after v1.0.0 (your A), plus ATS's working rules, conventions and the pitfalls that apply (your A); texts approved. 44 files: every copied file's content equal to ATS's (40 of 40, hashed as SHA-1, fonts against fonts.json); README.md lines 3, 5, 7 and decisions.md D-48 and the Open note as approved. First committed as e5cea40 in the SHA-256 repository (never pushed; VS Code showed its id cut to the last 40 characters, 6ae323f…), which was then deleted with its folder (your request); the four approved texts were kept in the scratchpad and the step redone in the SHA-1 repository, CLAUDE.md's two SHA-256 lines reverted to the earlier approved one. Every copied file's blob id equal to ATS's (40 of 40). Committed on its main as d4b5c9e (d4b5c9ec1ef5e25228a1b8483c11c128574829ee, SHA-1, signed, your yes); pushed by you (ls-remote: main at d4b5c9e). Its ruleset "default branch protection" (28537080) set by you and read back: the same rules as ATS's (24172648) but the required status checks, which follow step 5.
- Step 5 (new repository, on iter-47-token-checks): versions looked up 2026-12-02 (your A to the searches and to the fetch): actions/setup-node v7.2.0 (published that day) and actions/checkout v7.0.1, both from GitHub's API, pinned as @v7; Node 26, LTS "Lithium" (nodejs.org/dist/index.json: v26.14.0, 2026-11-30; v24.23.0 "Krypton" the older LTS). scripts/token-check.mjs carries TokenFilesTest's four system checks (decision 5); scripts/token-check.test.mjs: 9 tests, the real files passing and each check failing on a made-up broken file; .github/workflows/check.yml (job `checks`, ubuntu-26.04, on pull requests, pushes to main and v* tags); .github/dependabot.yml (departure 3). Departure 4: `node --test scripts/` fails in Node 26 (the folder is run as a module); the command is `node --test "scripts/*.test.mjs"`, corrected in the new repository's CLAUDE.md rule 5 and here. Local run: 9 of 9 pass. Committed as 74d66e1 (74d66e1314ec4c39b91e91f6f61cfd6b166095a1, signed, your yes). Pushed and pull request #1 created by me with msfsgh as reviewer (a one-time exception to "I push", your words "push once", "Create this PR once, add a reviewer", 2026-12-02). Its `checks` job green at the first attempt on GitHub's runner (run 46806580219, 7 s; Node v26.13.1 there, 9 of 9 pass); no CodeQL check ran on it. Required status check set to `checks`. CodeQL's default setup is on but found no supported language on main (your screenshot, 2026-12-02): the JavaScript and the workflow reach main only with #1. Its checks are added as required once they first show on a pull request (open, to do then). #1 merged by you as 131634f (131634f4aae06d75e7bf4179c10e1f516d3f0119, 2026-12-02 04:08 UTC; verified signature; parents d4b5c9e and 74d66e1); on main: Checks green (run 46807702980) and Dependabot's first github-actions run green (46807711073). Local main pulled (fast-forward, at your request) and its checks 9 of 9. Tag v1.0.0 made and pushed by you: annotated, signed (git tag -v: good signature), tag object 43a3407c7616a791798a4437c01c1897dc86c578 on 131634f; Checks on the tag green (run 46808420767).
- Step 6 built (ATS): baseline taken first from step 2's build (DesignTokens.kt 11,475 bytes, SHA-256 44C936D5…32BE7313; the debug APK's 11 dex, 8 font and 24 icon entries, each size and SHA-256, in the scratchpad's step6-baseline.txt). design-pin.sh (refresh, check) and design-pin-test.sh (25 of 25: refresh and check pass; CRLF ignored; a changed, a missing and an extra file each fail and are named; a moved tag fails; a tag whose own checks fail is refused and design/ left unchanged; a bad TAG, a missing tag and an unknown mode refused); departure 5. `refresh v1.0.0` (asked, your yes): v1.0.0's own checks passed; design/PIN.json pins tree 35c651c9e945263a91fcd99a735980ff2ad79ac7, commit 131634f4aae06d75e7bf4179c10e1f516d3f0119; `check`: design/ equals v1.0.0 (41 files). git diff under design/: only the eight .ttf new, README.md lines 3, 5, 7, decisions.md lines 56 and 122, PIN.json new (proof, section 11). FontFilesTest: a test that each pinned .ttf has its gitBlob and equals res/font/'s file. TokenFilesTest: the four system checks moved out (decision 5), its two spec 6 checks kept. ci.yml: the step "Design system pin check".
- Step 6's full run (2026-12-02, 12:39 to 12:43): four runs, each ended by the Gradle daemon's JVM crashing (EXCEPTION_ACCESS_VIOLATION in jvm.dll, Android Studio's JBR 25.0.3, about 17 GB free) in a JIT compiler thread on unrelated methods: an R8 lambda (C2, after 3 h 15 min), a ktlint rule (C1, after 7 s), the JDK's XML parser (C2, 8 s; the same address as the first) and java.lang.invoke.VarHandle (C2, 0.76 s, before any project code). The first run also showed `ClassFormatError: Illegal UTF8 string in constant pool` in the Kotlin daemon. The same command was green at 02:15 and 09:42. My reading, not proven: the PC's JVM or system became unstable, not step 6's changes. The crash logs (hs_err and replay, pids 23288, 17172, 15156, 26620) were moved from the repository root to the scratchpad; none committed. Paused (your C), then a fifth run (your "re-run again", 13:16, no restart): green, BUILD SUCCESSFUL in 2m 27s, though the Kotlin daemon failed three times and Gradle compiled in its own process (kotlin.daemon.useFallbackStrategy). 1,639 tests (1,642 + FontFilesTest's new test − TokenFilesTest's four moved checks), 1 skipped; lint 7 findings. Proof (section 11): DesignTokens.kt 11,475 bytes with the baseline's SHA-256, the debug APK 45,665,025 bytes as before, and its 43 entries (11 dex, 8 fonts, 24 icons) equal to the baseline in size and SHA-256, so nothing reaching the app changed and the dex is complete (CLAUDE.md pitfall). design-pin-test.sh 25 of 25 and `check` (41 files) again. Held as tree 033e32d (17 files).
- Step 7 built: CLAUDE.md section 3 (the pin's commands), section 5 (design/ is the pinned, read-only copy), section 6 (the token-files pitfall names the design system's repository; the JVM-crash pitfall gets 47 step 6's runs); no heading changed; the copy regenerated and checked.
