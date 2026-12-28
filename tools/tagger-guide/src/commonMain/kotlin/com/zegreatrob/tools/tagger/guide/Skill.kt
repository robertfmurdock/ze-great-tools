package com.zegreatrob.tools.tagger.guide

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
fun taggerSkill(gradle: Boolean): String = """
    ---
    name: tagger
    description: Calculate the next project version from Git history, explain a snapshot, or diagnose a blocked release. Skip dependency upgrades and unrelated version edits.
    ---

    Run from the project root using its release policy.

        ${if (gradle) "./gradlew calculateVersion -q --console=plain" else "tagger calculate-version --format=json"}

    Check exit status first. On failure report the diagnostic, even if a version
    was printed. ${if (gradle) "Read the version from stdout and snapshot reasons and warnings from stderr." else "Read data.version, data.snapshot, data.snapshotReasons and data.warnings from the success response."}
    Report the version and explain only the reasons given. Check branch, tags
    and history if the result is unexpected. Missing history limits confidence.
    Keep strict settings. Never tag, push, publish or edit configuration for a
    version inquiry. A stable calculation alone does not authorize release.
""".trimIndent()
