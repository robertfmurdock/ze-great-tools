---
name: tagger
description: Calculate the next project version from Git history, explain a snapshot, or diagnose a blocked release. Skip dependency upgrades and unrelated version edits.
---

Use the project's configured Tagger. If its Gradle plugin is applied,
read `./gradlew showTaggerSkill -q --console=plain`. For the installed
CLI, read `tagger skill` through the project launcher instead.
Follow the available version's guidance. For older versions, check
calculateVersion task or calculate-version command help.
If neither interface is present, report the missing prerequisite.
Do not install software, change settings, bypass checks, tag or push.
