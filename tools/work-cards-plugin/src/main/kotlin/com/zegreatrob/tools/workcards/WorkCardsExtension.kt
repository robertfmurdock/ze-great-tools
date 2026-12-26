package com.zegreatrob.tools.workcards

import org.gradle.api.Action
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import javax.inject.Inject

abstract class WorkCardsExtension @Inject constructor(private val objects: ObjectFactory) {
    abstract val activeDirectory: Property<String>
    abstract val archivedDirectory: Property<String>
    abstract val exampleFile: Property<String>

    /** Fails every Work Cards task that warns. Defaults to false. */
    abstract val warningsAsErrors: Property<Boolean>

    /** `listWorkCards` fields, reported in declaration order. */
    abstract val fields: ListProperty<WorkCardFieldSpec>

    fun field(name: String, action: Action<WorkCardFieldSpec>) {
        fields.add(objects.newInstance(WorkCardFieldSpec::class.java, name).also(action::execute))
    }

    internal val rules = objects.listProperty(WorkCardRuleSpec::class.java)

    /** Check an existing [field] during verification. Omit this rule to keep the field display-only. */
    fun checkField(name: String, action: Action<WorkCardRuleSpec>) {
        rules.add(objects.newInstance(WorkCardRuleSpec::class.java, name).also(action::execute))
    }
}
