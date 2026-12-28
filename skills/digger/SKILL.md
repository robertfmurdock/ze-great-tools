---
name: digger
description: Find who authored or co-authored a Git release, which ticket IDs shipped between tags, or what changed since the last release. Skip unrelated Git edits and arbitrary PR ranges.
---

Use the project's configured Digger. If its Gradle plugin is applied,
read `./gradlew showDiggerSkill -q --console=plain`. For the installed
CLI, read `digger skill` through the project launcher instead.
Follow the available version's guidance. For older versions, check
currentContributionData task or current-contribution-data command help.
If neither interface is present, report the missing prerequisite.
Do not install software, change settings, bypass checks, tag or push.
