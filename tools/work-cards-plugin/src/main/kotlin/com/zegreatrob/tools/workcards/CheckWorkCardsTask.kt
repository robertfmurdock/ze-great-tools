package com.zegreatrob.tools.workcards

import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option

@UntrackedTask(because = "Each check reads the current cards and prints its findings")
abstract class CheckWorkCardsTask : WorkCardsTask() {
    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    abstract val activeDirectory: Property<String>

    @get:Input
    abstract val archivedDirectory: Property<String>

    @get:Nested
    abstract val fields: ListProperty<WorkCardFieldSpec>

    @get:Nested
    abstract val rules: ListProperty<WorkCardRuleSpec>

    @get:Input
    @get:Option(option = "json", description = "Print missing fields as a JSON array.")
    abstract val json: Property<Boolean>

    @TaskAction
    fun checkCards() {
        val failure = findings().reportFindings(json.get(), { logger.quiet(it) }, ::warn)
        failIfEscalated()
        failure?.let { throw GradleException(it) }
    }

    private fun findings(): List<WorkCardFinding> {
        val checks = rules.get().map(WorkCardRuleSpec::toRule)
        if (checks.isEmpty()) return emptyList()
        val layout = WorkCardLayout(workspace.get().asFile, activeDirectory.get(), archivedDirectory.get())
        return layout.checkWorkCards(fields.get().map(WorkCardFieldSpec::toField), checks)
    }
}
