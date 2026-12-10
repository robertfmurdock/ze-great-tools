package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import java.io.File

class ListWorkCardFieldsCoreTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: File
    private lateinit var fields: List<WorkCardField>

    override fun configure(fields: List<Field>) {
        this.fields = fields.map { WorkCardField(it.name, it.source(), it.missing) }
    }

    private fun Field.source() = frontmatterKey?.let(WorkCardFieldSource::FrontmatterKey)
        ?: WorkCardFieldSource.SectionPattern(section!!, Regex(pattern!!))

    override fun list(): String = WorkCardLayout(
        workspace,
        WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
    ).listWorkCards(WorkCardListStatus.ACTIVE, fields).toText(WorkCardListStatus.ACTIVE)
}
