package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Listing

class ListWorkCardFieldsCoreTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: TestWorkspace
    private lateinit var settings: List<Field>

    override fun configure(fields: List<Field>) {
        settings = fields
    }

    private fun fields() = settings.map { WorkCardField.from(it.name, it.missing, it.section, it.pattern, it.frontmatterKey) }

    override fun sortedListing(status: String, sort: String, direction: String?): Listing {
        val warnings = mutableListOf<String>()
        val selection = WorkCardListStatus.valueOf(status.uppercase())
        return WorkCardLayout(WorkspaceFile(workspace.path), "agents.d/work", "agents.d/work_completed")
            .sortedWorkCards(selection, sort, fields(), direction = direction, warn = warnings::add)
            .toText(selection).let { Listing(it, warnings) }
    }

    @Suppress("DEPRECATION")
    override fun orderedListing(status: String, completion: String, direction: String?): Listing {
        val warnings = mutableListOf<String>()
        val selection = WorkCardListStatus.valueOf(status.uppercase())
        return WorkCardLayout(WorkspaceFile(workspace.path), "agents.d/work", "agents.d/work_completed")
            .listWorkCards(selection, fields(), completion = completion, direction = direction, warn = warnings::add)
            .toText(selection).let { Listing(it, warnings) }
    }

    override fun list(): String = WorkCardLayout(
        WorkspaceFile(workspace.path),
        WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
    ).listWorkCards(WorkCardListStatus.ACTIVE, fields()).toText(WorkCardListStatus.ACTIVE)

    override fun listFiltered(field: String, value: String, operator: String?): String {
        val filter = workCardFilter(field, value, operator)
        return WorkCardLayout(
            WorkspaceFile(workspace.path),
            WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
            WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
        ).listWorkCards(WorkCardListStatus.ACTIVE, fields(), filter).toText(WorkCardListStatus.ACTIVE)
    }

    override fun filterFailure(field: String, value: String, operator: String?): String = runCatching { listFiltered(field, value, operator) }.exceptionOrNull()?.message.orEmpty()
}
