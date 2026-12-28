package com.zegreatrob.tools.digger.guide

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
fun diggerSkill(gradle: Boolean): String = """
    ---
    name: digger
    description: Find who authored or co-authored a Git release, which ticket IDs shipped between tags, or what changed since the last release. Skip unrelated Git edits and arbitrary PR ranges.
    ---

    Start at the project root with complete history and matching release tags.
    Keep privacy settings and publisher verification. At a matching tag the
    current window covers that release. Beyond it the window covers pending work.

        ${if (gradle) "./gradlew currentContributionData -q --console=plain" else "digger current-contribution-data . --format=json"}

    ${if (gradle) "After success read digger/current.json under the configured build directory unless its output was overridden." else "Read the JSON success response on stdout."}
    For a named release, substitute its exact tag for v1 even if HEAD has moved.

        ${if (gradle) "./gradlew diggerRelease --tag=v1 -q --console=plain" else "digger release . --tag=v1 --format=json"}

    Read the named result on stdout. Use --only=authors or --only=stories for
    a single question. Stop on failure and ignore stale files. Flag shallow
    history or uncertain boundaries. Cite the selected release or HEAD and
    previous tag when available. Check Git for individual trailers, PR ranges
    or actual changes. Story IDs alone cannot prove delivery.
""".trimIndent()
