@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field

class ListWorkCardFieldsCoreTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: TestWorkspace
    private lateinit var settings: List<Field>

    override fun configure(fields: List<Field>) {
        settings = fields
    }

    private fun fields() = settings.map { WorkCardField.from(it.name, it.missing, it.section, it.pattern, it.frontmatterKey) }

    override fun sorted(status: String, sort: String, direction: String?): String {
        val selection = WorkCardListStatus.valueOf(status.uppercase())
        return WorkCardLayout(WorkspaceFile(workspace.path), "agents.d/work", "agents.d/work_completed")
            .sortedWorkCards(selection, sort, fields(), direction = direction).toText(selection)
    }

    @Suppress("DEPRECATION")
    override fun ordered(status: String, completion: String, direction: String?): String {
        val selection = WorkCardListStatus.valueOf(status.uppercase())
        return WorkCardLayout(WorkspaceFile(workspace.path), "agents.d/work", "agents.d/work_completed")
            .listWorkCards(selection, fields(), completion = completion, direction = direction).toText(selection)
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
