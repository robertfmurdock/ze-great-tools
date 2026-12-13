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

    /** `listWorkCards` fields, reported in declaration order. */
    abstract val fields: ListProperty<WorkCardFieldSpec>

    fun field(name: String, action: Action<WorkCardFieldSpec>) {
        fields.add(objects.newInstance(WorkCardFieldSpec::class.java, name).also(action::execute))
    }
}
