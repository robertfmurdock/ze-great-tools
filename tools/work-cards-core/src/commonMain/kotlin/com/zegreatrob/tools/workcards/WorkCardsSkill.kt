package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

// Previously published Gradle plugins can resolve this core through another Tools plugin.
@InternalToolsApi
fun workCardsSkill(
    explain: String,
    section: String,
    references: String,
    list: String,
    archived: String,
    recent: String,
    filter: String,
    next: String,
    example: String,
): String = workCardsSkill(explain, section, references, list, archived, recent, filter, null, null, next, example)

@InternalToolsApi
fun workCardsSkill(
    explain: String,
    section: String,
    references: String,
    list: String,
    archived: String,
    recent: String,
    filter: String,
    check: String?,
    checkScope: String?,
    next: String,
    example: String,
): String = """
    ---
    name: work-cards
    description: Read Markdown work cards by ID or section, find incoming links${if (check == null) "" else " or missing fields"}, trace recent work, filter cards or choose the next card ID. Skip general Markdown edits.
    ---

    # Work cards

    Follow project instructions. Run only the reports needed from the project root.
    Substitute the project's ID, heading, field, value and prefix in the examples.
    These commands read files. Check implementation separately for delivery claims.

    ## Known ID, active or archived

    Go straight to the requested section when you know the full heading.

        $section

    For the whole card and its outgoing links, omit the section option.
    If project defaults still select a section, read the reported file for
    the remaining lines. Cite the path and line numbers.

        $explain

    For links **to** a card, use the incoming reference report. It scans
    inline Markdown links and can miss other formats.
    Before a move, also check relative links **from** the card with the whole-card
    report if their targets could change. Reuse it for any section you need.

        $references

    ## Find cards without an ID

    Choose the default list (normally active), archived list, or an exact
    match on a configured field.

        $list
        $archived
        $filter${listingAdvice(check, checkScope)}

    ## What just finished and where can I help?

    Sort by when cards last entered the archive.

        $recent

    Newest comes first by default. Check configured filters and direction.
    If the command fails, check the launcher's options and configured sort or
    completion settings before claiming recency. Leave settings unchanged.
    Report unknown dates. Use the active list for open work or a trusted project
    date field for chronology. ID order cannot establish recency.

    Explain a relevant card without a section. Follow its local links and run
    the incoming reference report on the same ID to find work linking back.
    Explain each candidate card to confirm active status and cite its next
    action by path and line. Links alone establish no dependency, readiness
    or permission to start.

    ## Prepare a new card

    Suggest the next ID across both directories. This does not reserve it.

        $next

    Read the project's configured example when you need its format.

        $example

    If settings are missing, consult project guidance or report what is missing.
    Do not invent a field, template or workflow.
""".trimIndent()

private fun listingAdvice(check: String?, scope: String?) = if (check == null) {
    ""
} else {
    """

    For a few cards, set the requested limit. Use `--limit=all` when checking every match.

    ## Missing estimates or reviews

    $scope

        $check

    With no applicable rule, an empty result proves nothing. Check status and
    `fromId` (same prefix, inclusive number). Verify policy dates separately.
    A blank or absent value is missing. Filtering for the displayed fallback
    finds cards that literally contain it."""
}
