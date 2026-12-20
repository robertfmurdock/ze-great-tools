package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Listing
import com.zegreatrob.tools.workcards.TestWorkspace

class ListWorkCardFieldsSettingsFileCliTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: TestWorkspace

    private lateinit var configuredFields: String

    override fun configure(fields: List<Field>) {
        configuredFields = fields.joinToString(", ", "[", "]") { it.toJson() }
        workspace.writeSettingsFile("fields" to configuredFields)
    }

    override fun sortedListing(status: String, sort: String, direction: String?): Listing {
        workspace.writeSettingsFile(
            "fields" to configuredFields,
            "status" to "\"$status\"",
            "sort" to "\"$sort\"",
            *listOfNotNull(direction?.let { "direction" to "\"$it\"" }).toTypedArray(),
        )
        return runPackagedCli(workspace, "list").listing()
    }

    override fun orderedListing(status: String, completion: String, direction: String?): Listing {
        workspace.writeSettingsFile(
            "fields" to configuredFields,
            "status" to "\"$status\"",
            "completion" to "\"$completion\"",
            *listOfNotNull(direction?.let { "direction" to "\"$it\"" }).toTypedArray(),
        )
        return runPackagedCli(workspace, "list").listing()
    }

    override fun list(): String = runPackagedCli(workspace, "list").successfulReport()

    override fun listFiltered(field: String, value: String, operator: String?): String = filtered(field, value, operator).successfulReport()

    override fun filterFailure(field: String, value: String, operator: String?): String = filtered(field, value, operator).let {
        if (it.exitCode == 0) "" else it.stderr
    }

    private fun filtered(field: String, value: String, operator: String?): CliRun {
        workspace.writeSettingsFile(
            "fields" to configuredFields,
            "filterField" to "\"$field\"",
            "filterValue" to "\"$value\"",
            *listOfNotNull(operator?.let { "filterOperator" to "\"$it\"" }).toTypedArray(),
        )
        return runPackagedCli(workspace, "list")
    }
}
