# Tagger dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). A useful observation might explain how the skill helped you trace a snapshot version to its cause or what you still had to look up to understand a blocked release. Keep private repository data and full command dumps out of the log.

- **2027-01-01** — TOOL-344 and TOOL-343. The existing Tagger operations intentionally tolerate some replays. A successful task could mean that a release was already public or that the local tag already existed. For npm submission Tools now uses the ID returned by a verified draft promotion in that invocation. For coordinated releases verify the remote tag target before proceeding.
