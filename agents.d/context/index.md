# Context Index

Load cost: tokens shown are approximate full file size.

## Task-Type Gates
- [WORK_CHECKLIST.md](WORK_CHECKLIST.md) (~3200t) — card format, investigation scope and decision ownership, delivery slices, acceptance evidence, and closeout review. Load when creating, executing, or reviewing work cards.
- [TESTING.md](TESTING.md) (~1000t) — TDD cycle, TestMints, assertions and [maintainer-only rehearsal decisions](TESTING.md#tests-and-temporary-experiments). Load when planning verification, writing/modifying tests or adding behavior.
- [DOCUMENTATION.md](DOCUMENTATION.md) (~400t) — user-facing docs standards, link verification, grammar/formatting. Load when modifying README, guides, or user-facing markdown.
- [PLAYBOOK_CODE_STYLE.md](PLAYBOOK_CODE_STYLE.md) (~1000t) — decision ownership, type safety, data flow, minimal surface, deprecation, formatting. Load when designing or modifying production code.
- [TOOL_DESIGN.md](TOOL_DESIGN.md) (~1100t) — design and rollout, supported API boundaries, Kotlin Multiplatform defaults, adapter parity, CLI configuration, warnings as errors. Load when comparing designs or defaults, investigating adoption, planning a tool, choosing modules or targets, or changing a tool's APIs, behavior, adapters, or shared specs.
- [GRADLE_PLAYBOOK.md](GRADLE_PLAYBOOK.md) (~2000t) — task graph ownership, invocation boundaries, build logic and Tools BOM maintenance. Load when designing automation, changing CI steps or modifying build files, the version catalog or Maven publications.
- [GRADLE_PLUGIN_ARCHITECTURE.md](GRADLE_PLUGIN_ARCHITECTURE.md) (~800t) — plugin types, commit-triggered stable release wiring, coordinate rules, and publication traps. Load when designing, adding, moving, or publishing a Gradle plugin.
- [GITHUB_ACTIONS_PLAYBOOK.md](GITHUB_ACTIONS_PLAYBOOK.md) (~1800t) — GitHub integration and release operations. Load alongside the Gradle playbook when adding or changing workflows.
- [GIT_WORKFLOW.md](GIT_WORKFLOW.md) (~1500t) — feedback time and commit standards. Load when planning a commit-sized slice, creating commits, or analyzing Git history.
- [REFACTOR_AGENT.md](REFACTOR_AGENT.md) (~400t) — before repeating mechanical edits or archiving a card.
- [SUBAGENTS.md](SUBAGENTS.md) (~900t) — when delegation pays, briefs, checkpoints, independent review and integration. Load before starting a subagent or reporting a large change as done.
- [TOOLING_LIFETIME.md](TOOLING_LIFETIME.md) (~250t) — when tooling earns a permanent home; remove it with its last use. Load when adding, retaining, or removing tooling or dependencies.

## Situational
- [PERSONA.md](PERSONA.md) (~500t) — values, constraints, decision heuristics. Load when facing ambiguity or needing project philosophy guidance.
- [PERSONA_EXTENDED.md](PERSONA_EXTENDED.md) (~500t) — extended context on collaboration, decision heuristics. Load when facing ambiguity, architectural risk, or conflicting constraints.
- [CLI_EXECUTION.md](CLI_EXECUTION.md) (~800t) — tagger-cli and digger-cli execution patterns, build tasks, working methods. Load when executing, testing, or debugging CLI tools.
- [DIGGER_USAGE.md](DIGGER_USAGE.md) — reusable agent guidance for Git contribution queries and this repo's dogfooding workflow. Load when choosing how to inspect Git history.

## Maintaining guidance
Each rule has one home in these documents; link rather than copy. A work card is never that home: when card work establishes a convention, add it to the owning document (or a new one indexed here) in the same change. Archived cards record past decisions, not current instructions.
