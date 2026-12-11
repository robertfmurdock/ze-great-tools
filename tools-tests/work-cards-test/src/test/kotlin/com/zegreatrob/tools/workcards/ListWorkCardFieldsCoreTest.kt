package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import java.io.File

class ListWorkCardFieldsCoreTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: File
    private lateinit var fields: List<WorkCardField>

    override fun configure(fields: List<Field>) {
        this.fields = fields.map { WorkCardField.from(it.name, it.missing, it.section, it.pattern, it.frontmatterKey) }
    }

    override fun list(): String = WorkCardLayout(
        workspace,
        WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
    ).listWorkCards(WorkCardListStatus.ACTIVE, fields).toText(WorkCardListStatus.ACTIVE)

    override fun listFiltered(field: String, value: String): String = WorkCardLayout(
        workspace,
        WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
    ).listWorkCards(WorkCardListStatus.ACTIVE, fields, WorkCardFilter(field, value)).toText(WorkCardListStatus.ACTIVE)

    override fun filterFailure(field: String, value: String): String = runCatching { listFiltered(field, value) }.exceptionOrNull()?.message.orEmpty()
}
