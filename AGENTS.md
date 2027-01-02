---
purpose: Bootstrap instructions for AI agents working in this repository
audience: software engineering agents (Claude Code, Codex, custom agents)
override: all default behaviors
---

# Agent Instructions

## Execution Protocol
- **Context**: BEFORE starting work, load `agents.d/context/index.md` and any task-gated documents that match current work
- **Work cards** — Use the `work-cards` skill for card requests. If discovery is unavailable, read the [project skill](.agents/skills/work-cards/SKILL.md). Use the requested card and its references as evidence for walkthroughs. Check current implementation or delivery separately when the question calls for it.
- **Git history** — Reach for Digger first when summarizing what landed, identifying who worked on it, or looking up story IDs or version markers from commits. Load [Digger usage and dogfooding](agents.d/context/DIGGER_USAGE.md) when choosing how to inspect Git history.
- **Dogfooding** — When Deliverer, Digger, Fingerprint, Tagger, Work Cards or one of their skills helped, got in the way or was hard to find, [record the observation](agents.d/context/WORK_CHECKLIST.md#agent-tool-dogfooding) in the tool's log.
- **Build tool**: Use `./gradlew` for build and test tasks — no ad hoc shell scripts
- **Automation**: Express repository automation as Gradle tasks. Before adding, retaining, or removing tooling, apply [tooling lifetime](agents.d/context/TOOLING_LIFETIME.md)
- **Scope**: Start module-scoped, expand only if needed
- **Significant misses** — Surface consequential agent mistakes promptly and document them in the [failure log](agents.d/failure-log.md) before handoff, even if already corrected. Do this without waiting for the maintainer to ask.
- **Validation**: Run `./gradlew check -q --console=plain` before completing changes that can affect tool behavior or the build. Skip the Gradle check for read-only research and documentation-only changes unless requested.
- **Test review**: When writing or reviewing tests, invoke the `testmints` skill (Claude Code: Skill tool `testmints`; Codex: `$testmints`). A delegated review (subagent) must be told to invoke it; reading `TESTING.md` alone does not satisfy this. If not installed, install the [upstream Testmints skill](https://github.com/robertfmurdock/testmints/tree/master/skills/testmints) (Codex: `$skill-installer`)
- **Agent flags**: `-q --console=plain` minimize output tokens (errors only, no ANSI); omit if diagnostics needed

## Documentation Protocol
Before adding a detail, ask what it helps the reader decide, do, or verify. If a count, date, version, or list could change without changing the advice, describe the rule or link to the source of truth. Keep exact values where they establish compatibility, make an example reproducible, or document evidence.

**Human-facing markdown** (READMEs, guides, planning docs):
- **Link verification**: All links must be verified to work (see `agents.d/context/DOCUMENTATION.md`)
- Grammar check: `mcp__idea__get_file_problems`
- Format: `mcp__idea__reformat_file`

**Agent-facing markdown** (`agents.d/` hierarchy, work cards):
- Do NOT apply IDEA formatting — token-optimized structure takes precedence
- Maintain existing format conventions
