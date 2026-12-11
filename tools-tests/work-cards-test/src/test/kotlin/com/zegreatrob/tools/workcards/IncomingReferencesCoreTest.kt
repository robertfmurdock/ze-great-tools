package com.zegreatrob.tools.workcards

import java.io.File

class IncomingReferencesCoreTest : IncomingReferencesTestSpec {
    override lateinit var workspace: File
    private lateinit var layout: WorkCardLayout
    override fun configure(active: String, archived: String) {
        layout = WorkCardLayout(workspace, active, archived)
    }
    override fun references(id: String): IncomingReferencesTestSpec.Outcome = when (val lookup = layout.findWorkCard(id)) {
        is WorkCardLookup.Found -> IncomingReferencesTestSpec.Outcome.Report(layout.incomingReferences(lookup.card).toText())
        is WorkCardLookup.Failure -> IncomingReferencesTestSpec.Outcome.Failure(lookup.message)
    }
}
