---
purpose: Bootstrap instructions for AI agents working in this repository
audience: software engineering agents (Claude Code, Codex, custom agents)
override: all default behaviors
---

# Agent Instructions

## Execution Protocol
- **Context**: BEFORE starting work, load `agents.d/context/index.md` and any task-gated documents that match current work
- **Work card lookup**: For a card walkthrough, run `./gradlew explainWorkCard --card=TOOL-65 -q --console=plain` with the requested ID. Use the card and its references as evidence. Check current implementation or delivery separately when the question calls for it.
- **Work card list**: Run `./gradlew listWorkCards -q --console=plain` to survey active cards. Add `--card-status=archived` or `--card-status=all` to select another status.
- **Git history** — Reach for Digger first when summarizing what landed, identifying who worked on it, or looking up story IDs or version markers from commits. Load [Digger usage and dogfooding](agents.d/context/DIGGER_USAGE.md) when choosing how to inspect Git history.
- **Build tool**: Use `./gradlew` for build and test tasks — no ad hoc shell scripts
- **Automation**: Express repository automation as Gradle tasks. Before adding, retaining, or removing tooling, apply [tooling lifetime](agents.d/context/TOOLING_LIFETIME.md)
- **Scope**: Start module-scoped, expand only if needed
- **Validation**: Run `./gradlew check -q --console=plain` before completing changes that can affect tool behavior or the build. Skip the Gradle check for read-only research and documentation-only changes unless requested.
- **Test review**: When writing or reviewing tests, invoke the `testmints` skill (Claude Code: Skill tool `testmints`; Codex: `$testmints`). A delegated review (subagent) must be told to invoke it; reading `TESTING.md` alone does not satisfy this. If not installed, install the [upstream Testmints skill](https://github.com/robertfmurdock/testmints/tree/master/skills/testmints) (Codex: `$skill-installer`)
- **Agent flags**: `-q --console=plain` minimize output tokens (errors only, no ANSI); omit if diagnostics needed

## Documentation Protocol
**Human-facing markdown** (READMEs, guides, planning docs):
- **Link verification**: All links must be verified to work (see `agents.d/context/DOCUMENTATION.md`)
- Grammar check: `mcp__idea__get_file_problems`
- Format: `mcp__idea__reformat_file`

**Agent-facing markdown** (`agents.d/` hierarchy, work cards):
- Do NOT apply IDEA formatting — token-optimized structure takes precedence
- Maintain existing format conventions
