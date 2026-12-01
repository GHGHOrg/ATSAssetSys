# intent-cr-08-copilot-agent-setup.md (CR8, final)

Change request CR8, 2026-12-01: Copilot's agent mode in VS Code works on ATS under the same rules as Claude Code.
Base: intent.md v52, CR1 to CR7, spec.md v10, CLAUDE.md as on main at b936870. Discussion: the Plan interview of 2026-12-01 (questions 1 to 12; accepted 2026-12-01, question 12, A). An earlier CR8 draft was never committed and is lost; this one starts again from that interview.

## Problem
- Claude Code is the only agent that works on ATS. I want GitHub Copilot's agent mode in VS Code as a second agent for the same work (question 1, A).
- It must follow exactly what CLAUDE.md says: the SDLC playbook (Ruleset A), the question rules (Ruleset B), the conventions, the pitfalls and the working model of section 8.
- Section 8's guards are kept only by Claude Code: its permission rules in .claude/settings.json and the release hook run before Claude Code's own tool calls, not before Copilot's. A command Copilot runs passes none of them. Without CR8, Copilot would work with no guard and no rules.

## Outcome
1. **Copilot gets the rules**: it is pointed to CLAUDE.md and follows it (question 2, C).
2. **Copilot gets the guards**: it asks first, or is blocked, wherever section 8 makes Claude Code ask or refuse: the ask-first list (commit, push, delete, branch, web search and fetch, reading outside the repo, edits of intent.md and spec.md, and the rest of that list), the never-read files, and the release hook's commands.
3. **Every gap is written down**: a guard Copilot cannot keep is recorded in CLAUDE.md, with what follows from it (see Open questions, 2).
4. **A proof run** shows how Copilot behaves before I rely on it: it does one real task under the rules (see Constraints, 5), and I check that it states the stage, asks one tagged question at a time, stops at the gates and asks where it must.

## Users
- Me, on this PC, in the working copy E:\GHRepo\ATSAssetSys, in VS Code (question 3, A).

## Constraints
1. **One source of rules**: CLAUDE.md stays the only place the rules are written. Copilot reads them from .github/copilot-instructions.md, an exact copy that a script generates from CLAUDE.md; a check, run locally and in CI, fails when the two differ, and the copy is never edited by hand (question 4, A; amended at Design, questions 18, A, and 19, A, 2026-12-01: Copilot in VS Code does not read CLAUDE.md, a link in an instruction file is not guaranteed to be followed, and Claude Code does not read Copilot's file).
2. **One agent per iteration**: the agent that starts an iteration finishes it; I switch agents only between iterations (question 5, B).
3. **The records name the agent**: an iteration file's header names the agent that did it, and each commit carries that agent's own co-author line (question 7, A).
4. **No extra cost**: only the Copilot access I have today. Whatever needs more is a gap (Outcome 3) (question 8, A).
5. **The proof run**: Copilot does open item 79 (unused imports in BuyScreen) as a whole iteration on a `throw-away-NN-…` branch whose draft pull request is closed unmerged (CLAUDE.md section 4). Nothing it does reaches main, and open item 79 stays open (questions 9, C, and 10, B).
6. Nothing in the app changes: no screen, figure, rule, stored value or backup field. CR8 is about how the work is done, not what the app does (my reading; intent.md says nothing about development tools).
7. **One prompt per guard**: while one agent works, each guard asks me once, from that agent only. The same rule, guard or hook never prompts from both agents, nor twice from one (for example from Copilot's own setting and from Claude Code's hook if Copilot also runs that hook; see Deferred to Design, 3). Git's own GPG pinentry on a commit is not an agent's prompt (stated 2026-12-01, after question 11).

## Open questions (Plan)
None remaining. Question 6 of the interview was moved to Design, because it rested on an assumption (see below, 2).

## Deferred to Design
Every fact about Copilot below is unchecked. Design checks each against Copilot's current version, with web searches I approve first (Ruleset B).
1. Answered 2026-12-01 (questions 18, A, and 19, A): Copilot in VS Code reads .github/copilot-instructions.md, .github/instructions/ and AGENTS.md, not CLAUDE.md, and a link is not guaranteed to be followed (code.visualstudio.com, custom instructions reference, 2026-11-25; docs.github.com, custom instructions support). The copy is .github/copilot-instructions.md, Copilot's own file, not AGENTS.md, which Claude Code may read as a fallback. See Constraints, 1.
2. Each guard of CLAUDE.md section 8 against what Copilot can do: the ask-first list, the never-read files, the release hook, never pushing. Where one cannot be matched, I decide then, with the facts (question 6, A). Decided 2026-12-01 (question 21, B): the guards are set from the documents, not measured first; the proof run finds what is wrong, and a guard found missing is recorded in CLAUDE.md.
3. Does Copilot read Claude Code's .claude/settings.json or its hooks by itself, and would that be wanted? If it does, the setup must keep Constraint 7: one prompt per guard.
4. What Copilot's co-author line looks like (Constraints, 3).
5. What my current Copilot access includes (Constraints, 4).
6. Where Copilot's settings live: in the repo or in my user settings. Constraint 1 points to the repo where possible.
7. Answered 2026-12-01 (question 22, A): spec.md does not change, as for CR2. CR8's design, its risks and its checks are recorded in the iteration file, plan.md and CLAUDE.md.

## Deferred to Build
- The iterations and their order (plan.md), the proof run's iteration file and its throw-away number.
- The Copilot instruction file and settings, and the CLAUDE.md edits (section 8 for a second agent, the gaps, the pitfalls found).
