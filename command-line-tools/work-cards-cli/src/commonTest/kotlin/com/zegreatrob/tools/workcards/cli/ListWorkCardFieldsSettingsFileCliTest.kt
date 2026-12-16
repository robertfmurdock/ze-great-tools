package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.TestWorkspace

class ListWorkCardFieldsSettingsFileCliTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: TestWorkspace

    private lateinit var configuredFields: String

    override fun configure(fields: List<Field>) {
        configuredFields = fields.joinToString(", ", "[", "]") { it.toJson() }
        workspace.writeSettingsFile("fields" to configuredFields)
    }

    override fun ordered(status: String, completion: String, direction: String?): String {
        workspace.writeSettingsFile(
            "fields" to configuredFields,
            "status" to "\"$status\"",
            "completion" to "\"$completion\"",
            *listOfNotNull(direction?.let { "direction" to "\"$it\"" }).toTypedArray(),
        )
        return list()
    }

    override fun list(): String = runPackagedCli(workspace, "list").stdout.trimEnd()

    override fun listFiltered(field: String, value: String): String = runPackagedCli(workspace, "list", "--filter-field", field, "--filter-value", value).stdout.trimEnd()

    override fun filterFailure(field: String, value: String): String = runPackagedCli(workspace, "list", "--filter-field", field, "--filter-value", value).let {
        if (it.exitCode == 0) "" else it.stderr
    }
}
