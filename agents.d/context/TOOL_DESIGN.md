---
load_when: designing or changing a tool's user-facing behavior, configuration, or adapters
cost: ~300 tokens
brief: feature parity across adapters, CLI flags and settings files, outside users' conventions
---

# Tool Design

## Feature parity across adapters
- A user-facing feature lands in every form a tool ships (core library, Gradle plugin, CLI) in the same card. A shared spec in `tools-tests/<tool>-test` defines the behavior, and each adapter implements it.
- [Minimal surface](PLAYBOOK_CODE_STYLE.md#minimal-surface) applies to the feature, not to each adapter separately. A caller of the feature through one adapter justifies the setting in all of them.
- Put validation and other rules in the core so adapters report the same behavior and messages.

## CLI configuration
- Accept every CLI setting both as a flag and from the tool's settings file in the target directory (`.tagger`, `.digger`). A flag overrides the file.
- The option that locates the file, such as the repository or workspace directory, is flag-only.
- Pattern: Tagger's `ConfigFileSource` maps each option to a camel-case file key through a Clikt `ValueSource`.

## Outside users' conventions
- When a tool reads user-authored content, support the formats outside users commonly use, such as YAML frontmatter for Markdown metadata, not only this repository's own practice.

## Work card tooling
- The work card system is the plugin and CLI tooling for consistent engagement with tracked work in Git. Support good practices without prescribing a repository's work process; favor configurability and require structure when it enables a useful tool capability.
- This repository's [work card process](WORK_CHECKLIST.md) is one consumer's protocol, not a universal tool requirement. Preserve room for other repositories' workflows and guidance.
