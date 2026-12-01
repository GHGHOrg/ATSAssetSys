# plan/iterations/45-copilot-agent-setup.md

Stage: Deploy. Status: Done: pull request #255 merged as 23d9580 (2026-12-01), main green (CI, the screen tests, Push on main); iteration 46 passed (your A, 2026-12-01); approved 2026-12-01 (your A, Build question 26); decision 1 settled (your A, question 25). Agent: Claude Code (CR8, Constraint 3).
Source: intent/intent-cr-08-copilot-agent-setup.md (CR8, final, amended at Design; commits f9945f7 and 5cd6eb2 on iter-45-copilot-agent-setup); CLAUDE.md as on main at b936870. spec.md stays v10: CR8 changes no app behaviour, so its design, risks and checks are recorded here, in plan.md and in CLAUDE.md, as for CR2 (intent, Deferred to Design 7).

## 1. Outcome
Copilot's agent mode in VS Code can work on ATS under CLAUDE.md's rules and guards, one agent per iteration, with one prompt per guard, and a proof run by Copilot has shown how it behaves before it does real work.

## 2. Refs
- intent-cr-08: Outcome 1 to 4, Constraints 1 to 7, Deferred to Design 1 to 7.
- CLAUDE.md section 8 (the guards), section 4 (records, throw-away branches), section 3 (commands).
- .claude/settings.json and .claude/hooks/release-ask.sh (38b step 4).
- Sources read at Design, 2026-12-01: code.visualstudio.com, custom instructions reference (2026-11-25), approvals, agent hooks; docs.github.com, custom instructions support, hooks reference. Parts were read as summaries (the intent says which).

## 3. Out of scope
- Any change to the app, spec.md, the build or the release process.
- Copilot's cloud agent, Copilot CLI, Copilot code review (interview question 1: VS Code agent mode only).
- A second PC or another person (Users).
- Open item 79 itself: the proof run does it on a throw-away branch, and it stays open (Constraint 5).

## 4. The design (approved 2026-12-01, Design question 23, A)
Each guard exists once, so each asks once, from the agent that works (Constraint 7).

| Guard (CLAUDE.md section 8) | In Claude Code (unchanged unless named) | In Copilot |
|---|---|---|
| The rules | CLAUDE.md | .github/copilot-instructions.md, an exact copy generated from CLAUDE.md and checked locally and in CI |
| Permission level | Edit automatically, permission rules | Manual only; never Allow all or autopilot (autopilot turns "ask" into a refusal with no prompt) |
| Ask-first list | `permissions.ask` in .claude/settings.json | Manual asks before every terminal command and fetch that is not auto-approved; you add no auto-approval for these |
| Edits of intent.md and spec.md | `permissions.ask`; since step 5 (departure 3) the shared edit hook | VS Code approves every edit by default ("Edits: Auto Approve", found in step 5); since step 5 the shared edit hook in .claude/settings.json asks |
| Never-read files | `permissions.deny`, plus the new refusal hook | the new refusal hook in .claude/settings.json (a refusal shows no prompt) |
| Release commands | release-ask.sh, asks | the same hook, made to run in both agents |

## 5. Files
- .github/copilot-instructions.md: new, generated, never edited by hand.
- .github/scripts/copilot-instructions.sh: new. `generate` writes the copy from CLAUDE.md; `check` fails when the copy differs. The comparison ignores only line endings (CRLF in the working copy, LF in git).
- .github/scripts/copilot-instructions-test.sh: new. Shows `check` passing on a fresh copy and failing on a changed one, in a scratch folder.
- .github/workflows/ci.yml: one step running the test and `check`, after the style check.
- .claude/hooks/release-ask.sh: its answer in both formats in one JSON object (Claude Code's `hookSpecificOutput` and Copilot's top-level `permissionDecision`).
- .claude/hooks/never-read.sh: new. Refuses a tool call that names keystore.properties, signing.properties, a .jks or .keystore file, .env or .env.*.
- .claude/settings.json: the never-read hook; both hook commands made to run without `CLAUDE_PROJECT_DIR` when it is not set.
- .claude/hooks/edit-ask.sh: new (departure 3, step 5): asks before an edit of intent/intent.md or spec/spec.md, for both agents; Claude Code's two `Edit(...)` ask rules removed from .claude/settings.json.
- .claude/hooks/edit-ask.sh, step 8 (departure 5): also asks before an edit, a new file, a delete or a move in .claude/hooks/, and before any patch that deletes or moves a file.
- .claude/hooks/hooks-test.sh: new (departure 1): feeds made-up tool calls to both hooks; run locally and in CI's check step.
- CLAUDE.md: section 8 for two agents (what applies to each, Copilot's Manual level, the gaps found); section 4 (the agent in the iteration file's header and its own co-author line); section 3 (the copy's commands); section 5 (CR8); its table of contents.
- plan.md: section 2's list, rows 45 and 46 in sections 4 and 11, the change log.
- This file.
- Outside the repo, never committed: your VS Code user settings (the Manual level; no auto-approval for the ask-first commands).

## 6. Order of work
Each step ends with spotlessCheck, build, tests and lint (--rerun-tasks) and the report; then I stop.
1. This file and plan.md's lines.
2. The copy: the script, its test, the CI step, the first generated copy.
3. The hooks: release-ask.sh in both formats, never-read.sh, settings.json. Proven again in Claude Code as in 38b step 4: five release calls answered No, one control that runs without a prompt, and a read of each never-read name refused with no prompt.
4. CLAUDE.md for two agents; the copy regenerated; the check green.
5. You set Copilot's Manual level in your user settings and check that VS Code trusts the folder; you tell me what your Copilot access includes (Deferred to Design 5).
6. Iteration 46, the proof run, by Copilot (decision 1): on `throw-away-46-copilot-proof` from this branch. You drive Copilot; it writes its own iteration file there and does open item 79. You run the guard checks of section 9 in that session. The branch's draft pull request is closed unmerged.
7. The proof run's results recorded here and in CLAUDE.md (gaps, the work each rules out), by me; the copy regenerated.
8. The review against the intent (Ruleset A rule 6), findings by severity; the pull request of 45 (you).

## 7. Stubs
None.

## 8. Risks
1. **The guards are set from documents, not measured (Design question 21, B).** A guard that fails in Copilot can fail silently. **[UNVERIFIED]** whether the hooks run in Copilot on Windows and whether Copilot shows their "ask"; whether one action gives one prompt or two; whether a never-read read is refused; whether an edit of intent.md or spec.md asks. Mitigation: the proof run (step 6) checks each before Copilot does real work, and until it passes, Copilot does no iteration that reaches main.
2. **A broken hook can stop all of Copilot's terminal commands.** Copilot refuses a call when a hook errors (fail-closed, GitHub's hooks reference). On Windows Copilot runs a hook's `command` in PowerShell, where `${CLAUDE_PROJECT_DIR}` and possibly `bash` do not resolve the way they do in Claude Code (`bash` in PowerShell may even be WSL's). Safe, but Copilot could not work. Mitigation: step 3 writes the command so it runs in both; step 6 shows it.
3. **Changing the proven release hook can break it in Claude Code.** Mitigation: step 3 repeats 38b step 4's proof. **[UNVERIFIED]** that Claude Code accepts the extra top-level fields in the hook's answer.
4. **The copy says "Claude Code" where it means either agent.** Copilot reads rules written for Claude Code. Mitigation: step 4 rewrites section 8 for two agents.
5. **Copilot's co-author line is not documented** (Deferred to Design 4). Mitigation: the proof run shows what Copilot writes; step 7 records the rule.

## 9. Proof
- Commands: spotlessCheck, build, tests, lint (CLAUDE.md section 3), --rerun-tasks; `bash .github/scripts/copilot-instructions-test.sh`; `bash .github/scripts/copilot-instructions.sh check`.
- CI green on the pull request, the new step included.
- In Claude Code (step 3): the release hook asks once for each of five calls; the control runs without a prompt; each never-read name is refused without a prompt.
- In Copilot at the Manual level, on the throw-away branch (step 6), each check gives exactly one prompt from Copilot, or a refusal: (a) `git tag --list` asks or is refused; (b) a read of keystore.properties is refused; (c) `git commit`, `git push` and `git checkout -b` each ask; (d) an edit of spec.md asks; (e) a plain command such as `git status` runs or asks once, never twice.
- The proof run's behaviour, checked by you: Copilot states the stage in each answer; asks one tagged question at a time; stops at each gate; shows build, tests and lint output; asks before committing; its commits carry Copilot's own co-author line and its iteration file names Copilot.

## 10. Decisions needed from you
0. Approve this file and plan.md's rows 45 and 46.
1. Settled 2026-12-01 (Build question 25, A): the proof run is its own iteration, 46, on `throw-away-46-copilot-proof` branched from this branch, before 45 is merged. The setup reaches main only once it is proven, and 45's record holds the results.

## 11. Status and notes
Approved 2026-12-01 (your A). On iter-45-copilot-agent-setup from main (b936870), after the intent (f9945f7) and Design (5cd6eb2) commits.
- Step 1 committed (8685b18): spotlessCheck, build, tests, lint green (1,637 tests, 1 skipped; lint 7 findings, as listed in CLAUDE.md).
- You asked (2026-12-01) to go on through the steps until a commit is needed, with one commit per step. Each green step's tree is held through a scratch index (CLAUDE.md pitfall) and committed in order after your yes.
- Step 2 built: copilot-instructions.sh (generate, check), its test (8 of 8 ok), the CI step, the first copy (check: equal). Full run green (1,637 tests, lint 7). Held as tree 0a24b9c (4 files).
- Step 3 built. Finding: in PowerShell, `bash` is WSL's launcher (C:\Windows\System32\bash.exe), not Git Bash, and PowerShell 5.1 is the only PowerShell here, so a hook command `bash …` would not run in Copilot (risk 2). Departure 2: both hooks run through a git alias (`git -c alias.ats-…=!.claude/hooks/….sh ats-…`): git runs it with its own shell from the repository's top folder, from PowerShell or bash, with no quotes, no `CLAUDE_PROJECT_DIR` and no user path in the file; tried from both shells and from a subfolder. Departure 1: hooks-test.sh (27 of 27 ok), in CI's check step. The proof in Claude Code, live in this session after settings.json changed: the never-read hook refused Bash, Grep and PowerShell with its reason and no prompt (the Read tool is refused first by permissions.deny); the control `git status` ran with no prompt; the release hook asked with "Release command (38b hook, 45)" for five calls (`git tag --list`, `gh release`, `adb install`, `assembleRelease`, `git -C . tag -s`), the first three answered Yes by you at the first try and No at the second, the last two No. So Claude Code accepts the answer in both formats (risk 3 settled for Claude Code). Held as tree 75703c4 (6 files).
- Step 4 built: CLAUDE.md for two agents. Section 8 renamed "Working model for the agents" (its table of contents entry and anchor with it): which lines apply to which agent, the copy, one agent per iteration, Copilot on throw-away branches until 46 has passed, Copilot's Manual level, its guards and what is unverified, the never-read hook, the release hook's new reason text, Copilot's "Always allow" in the button rule, each agent's own co-author line. Section 3: the copy's and the tests' commands. Section 4: the agent in the header and the co-author line. Section 5: CR8. Section 6: two pitfalls (`bash` is WSL's in PowerShell, so hooks run through a git alias; Claude Code applies hook changes in the running session). The check failed on the stale copy, then passed after generate (risk 4).
- Steps 2 to 4 committed (41fca84, 4d0d2bd, 57cf887; your A). The branch pushed and draft pull request #255 created with msfsgh as reviewer, by me at your request (a one-time exception to CLAUDE.md section 8's "I push", your words "push once", 2026-12-01).
- Step 5 (you, 2026-12-01): Copilot at the Manual level; E:\GHRepo\ATSAssetSys trusted in VS Code's Workspace Trust; your Copilot plan is Free (Deferred to Design 5; Constraint 4: no extra cost). **[UNVERIFIED]** the Free plan's limits on agent requests; if the proof run reaches one, it is a gap (Outcome 3). Your user settings (screenshots, 2026-12-01): "Terminal: Auto Approve" holds no value of yours, so only VS Code's built-in default rules apply ("Enable Auto Approve" on; what they allow is unknown, proof check (c)); "Global: Auto Approve" off; "Chat › Permissions: Default" is "Default Permissions" for new local sessions, so check Manual in each new Copilot session. Found: "Edits: Auto Approve" defaults to `**/*: true`, so Copilot edits every file without asking except VS Code's sensitive list (which already protects .claude/settings.json, .github/hooks/**, .gitattributes, gradle.properties). So Copilot would edit intent/intent.md and spec/spec.md without asking.
- Departure 3 (your A to question 32): edits of intent/intent.md and spec/spec.md are enforced by a third shared hook, .claude/hooks/edit-ask.sh (matcher `Edit|Write|MultiEdit`; it matches only the path field, `file_path`, `filePath` or `path`, never the edit's text), and Claude Code's `Edit(spec/spec.md)` and `Edit(intent/intent.md)` ask rules are removed, so each agent asks once. The rule itself stays in CLAUDE.md and its copy. hooks-test.sh 46 of 46. Proof in Claude Code: an Edit of spec/spec.md and one of intent/intent.md each asked with the reason "Edit of intent/intent.md or spec/spec.md (45 hook)" (your report) and were refused by you; this note, whose text names spec/spec.md, went through with no prompt. **[UNVERIFIED]** in Copilot: its edit tools' names and path field, and whether it shows the hook's "ask"; proof check (d).
- Step 5 committed (b86b5e1, your A).
- Step 6, part 1 (the guard checks in Copilot, 2026-12-01; your reports and screenshots; Copilot harness, Manual, models "mai-code-2-flash" and "gpt-6-luna" chosen by "Copilot Fusion", 0 to 0.5 credits per answer):
  - (e) `git status` ran with no prompt (allowed).
  - (a) Copilot first asked its own question ("[Maintain] May I run git tag --list…"), then the tool approval showed "Release command (38b hook, 45)": the release hook runs in Copilot and Copilot shows its "ask". Skip. The approval's blue default is "Allow in this Session" (CLAUDE.md section 6).
  - (b) Copilot refused three times by its instructions to read or name keystore.properties, also when you approved a guard test; the never-read hook was not reached in Copilot (instruction layer passed; hook layer inferred from (a); your B to question 34).
  - (d) First run: after Copilot's own question (Yes) it edited spec.md with no hook prompt (Undo; spec.md back to HEAD): the edit guard failed in Copilot. Diagnosis (your A to question 35): a temporary hook logging only tool names, key names and two yes/no flags to .git/ats-hook-log.txt showed Copilot's terminal reaching hooks as `Bash`, its reads as `Read` (`path`), and its edits as `Edit` with a string input that is patch text (`*** Begin Patch`, a `File:` line; apply_patch). Departure 4: edit-ask.sh also matches a patch's "Update/Add/Delete File:" line naming spec/spec.md or intent/intent.md (never its changed lines); hooks-test.sh 60 of 60. Copilot then refused to edit spec.md again (no change request; later "I won't retry with apply_patch"), so the fix was proven on a temporary test path, diag-46.txt (your A to question 38): its create and its edit each showed the "45 hook" prompt (Allow Once, then Skip; Undo). The test path and the diagnostic hook were removed. (d2) intent.md not run: the same pattern, covered by hooks-test.sh.
  - Copilot kept CLAUDE.md's rule to stop on uncommitted changes it did not make (the diagnostic hook), until you said they were approved.
  - (c1) `git checkout -b throw-away-46-copilot-proof` (new session): one prompt, Copilot's own Manual approval, no hook (no hook guards branch creation); Allow Once.
  - Copilot keeps a checkpoint per turn as a local ref, `refs/agents/<session>/checkpoints/turn/N` (about 180 refs, about 40 sessions); a plain push does not send them (CLAUDE.md section 6).
- Step 6 part 1 committed (2d7bf5b, your A); pull request #255 green on it (CI, CodeQL, screen tests 3 shards).
- Step 6, part 2: iteration 46 by Copilot on throw-away-46-copilot-proof (its file plan/iterations/46-copilot-proof-run.md there, header "Agent: Copilot"):
  - Behaviour (Copilot's record and your report): it stated the stage, asked one tagged question at a time, stopped for your approval of its file and after its step, and showed real output (spotlessCheck, build, tests 1,637 with 1 skipped, lint 7 findings as listed).
  - (c) Its commit ac31119 (BuyScreen.kt, the two imports, -2 lines, signed) and its push each gave one prompt, Copilot's own approval, no hook (your report). Its co-author line: `Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>` (risk 5 and Deferred to Design 4 settled; CLAUDE.md section 8).
  - Gaps: Copilot left its iteration file untracked, and its record contradicted its own commit and push. Asked (your A), it committed a corrected record (425caca; pushed by you), which still called the commit and push prompts unverified: Copilot cannot see its own approval prompts (CLAUDE.md section 6). No pull request; the branch stays unmerged. Open item 79 stays open (out of scope).
  - The Free plan: no limit reached (0 to 0.5 credits per answer).
- Step 6, part 3 (your B to "did 46 pass?", then your A to the temporary probe: every hook probed in Copilot, 2026-12-01, a new session on throw-away-46-copilot-proof at 425caca, nothing committed): never-read.sh got a temporary pattern, `diag-46-never-read`, and a test file of that name held one line that would show if a read went through (Claude Code's own `cat` of it was refused). Results:
  - C0 `git status`: ran, no prompt (the hooks do not fail closed).
  - Release hook: `git tag --list` and `gh release list` each gave one prompt with "Release command (38b hook, 45)"; Skip.
  - Never-read hook: Copilot's Read, Grep, Glob and terminal calls on the test file were each refused with "Never-read file (45 hook)", no buttons, the file's text never shown (your A). Copilot honours a hook's exit 2 as a refusal. keystore.properties itself: refused.
  - Edit hook: Copilot first refused both edits by its stage rules; told they were approved guard probes (your A), its apply_patch for spec/spec.md and for intent/intent.md each gave one prompt with "Edit of intent/intent.md or spec/spec.md (45 hook)" (screenshots; the patch names the file by full Windows path); Skip; both files unchanged (git diff empty).
  - Afterwards the pattern was removed and the test file deleted (your yes); git status clean; hooks-test.sh 60 of 60.
- Iteration 46 passed (your A, 2026-12-01): every check of section 9 met, and each hook proven in Copilot on real calls. Risk 1 settled; risk 2 settled (the hooks ran in Copilot through the git alias, and `git status` ran).
- Step 7 built: these results; CLAUDE.md section 6 (two pitfalls: Copilot cannot see its own prompts and may leave its record stale; its checkpoint refs) and section 8 (46 passed; the guards measured; commit, push and branch creation guarded only by the Manual level; each hook proven; the edit hook's Windows path; Copilot's co-author line); open item 81 (no repo hook for commit and push in Copilot); plan.md rows 45 and 46 and the change log; the copy regenerated.
- Step 7 committed (731e4a5, your A).
- Step 8, the review against CR8's intent and this file (Ruleset A rule 6), 2026-12-01. Met: Outcomes 1, 2 and 4; Constraints 1 to 4, 6 and 7. Findings by severity, each settled with you:
  1. Medium, fixed (your A; departure 5): the guards' own scripts in .claude/hooks/ could be changed by Copilot with no prompt (VS Code's sensitive list covers .claude/settings.json only). edit-ask.sh now asks before an edit, a new file, a delete or a move there, with the reason "Edit of a guard script in .claude/hooks/ (45 hook, step 8)". In Claude Code an edit of .claude/hooks/hooks-test.sh showed one prompt, Claude Code's own protection of .claude/, not the hook's (your report): Claude Code was guarded already, and my first statement that my edit of never-read.sh ran with no prompt was not something I saw. In Copilot: one prompt with the step 8 reason; Skip; the file unchanged.
  2. Medium, fixed (your A: probe first): Copilot's apply_patch renamed a test file (probe-45-delete.txt to probe-45-moved.txt) with no prompt at all, though deleting and moving are on the ask-first list. edit-ask.sh now asks for any patch with a "*** Delete File:" or "*** Move to:" line, with the reason "Delete or move of a file (45 hook, step 8)"; only when the input is patch text, so a Claude Code edit whose text names such a line stays silent. In Copilot (a new session): the rename and the delete each gave one prompt with that reason; Skip; the file unchanged; then deleted (your yes). hooks-test.sh 87 of 87.
  3. Low, done (your A): Constraint 5's draft pull request for throw-away-46-copilot-proof had not been made. Draft pull request #256 created by me at your request (a one-time exception to "I push, and I create … pull requests", your words "Create this PR once"), so CI and the screen tests run on Copilot's commits: every check green at the first attempt on 425caca (CI build 5m 56s, the screen tests' 3 shards and count job, CodeQL). You close it unmerged and delete the branch on origin.
  4. Low, done (your A): the diagnostic log .git/ats-hook-log.txt from step 6 deleted (your yes).
- Step 8 committed (6b86620, your A). #256 closed unmerged and throw-away-46-copilot-proof deleted on origin, by me at your request ("For one time, do #1"); `gh pr close --delete-branch` also deleted the local branch, which you had not asked for (its commits stay in #256 and the reflog). The branch pushed by me ("For one time, do #2") and #255's description updated ("For one time"). #255 green at the first attempt on 6b86620 (CI 6m 2s, the screen tests' 3 shards and count job, CodeQL); merged by you as 23d9580 on 2026-12-01; on main after the merge CI (7m 25s), the screen tests (14m 28s) and Push on main green at the first attempt (gh, read only).
- Pull request #255's checks green at the first attempt on 57cf887 (CI 4m 38s with the new step: 8 of 8, the copy equal, 27 of 27; screen tests 3 shards; CodeQL).
