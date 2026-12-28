package com.zegreatrob.tools.workcards

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option

@UntrackedTask(because = "The task prints to the console")
abstract class ListWorkCardsTask : WorkCardsTask() {
    @get:Input
    @get:Option(option = "card-status", description = "Which work cards to list: active, archived, or all")
    abstract val status: Property<WorkCardListStatus>

    @get:Input
    @get:Optional
    @get:Option(option = "limit", description = "Show the first N matches after sorting. Use all for every match (default).")
    val limit: Property<String> = project.objects.property(String::class.java)

    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    abstract val activeDirectory: Property<String>

    @get:Input
    abstract val archivedDirectory: Property<String>

    @get:Nested
    abstract val fields: ListProperty<WorkCardFieldSpec>

    @get:Input
    @get:Optional
    @get:Option(option = "filter-field", description = "Configured field name to filter")
    abstract val filterField: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "filter-value", description = "Exact field value or decimal threshold")
    abstract val filterValue: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "filter-operator", description = "Numeric comparison: lt, lte, gt or gte")
    abstract val filterOperator: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "sort", description = "Order by id (default), created, entered or field:NAME (UTC). Unknown dates last.")
    abstract val sort: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "completion", description = "Deprecated archive order. Use --sort=entered or --sort=field:NAME.")
    abstract val completion: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "direction", description = "Date order: newest (default) or oldest")
    abstract val direction: Property<String>

    @TaskAction
    fun list() {
        val selection = status.get()
        val maximum = workCardLimit(limit.orNull)
        val filter = workCardFilter(filterField.orNull, filterValue.orNull, filterOperator.orNull)
        val cards = layout().sortedWorkCards(
            selection,
            sort.orNull,
            fields.get().map(WorkCardFieldSpec::toField),
            filter,
            direction.orNull,
            completion.orNull,
            warn = ::warn,
        )
        report(cards.toText(selection, limit = maximum))
    }

    private fun layout() = WorkCardLayout(
        workspace.get().asFile,
        activeDirectory.get(),
        archivedDirectory.get(),
    )
}
