package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.core.WarningsEscalated
import com.zegreatrob.tools.digger.core.reportWarnings
import kotlin.test.Test
import kotlin.test.assertFailsWith

class WarningsTest {
    private val emitted = mutableListOf<String>()

    private fun report(warningsAsErrors: Boolean, vararg warnings: String) = reportWarnings(warningsAsErrors, emitted::add) { warn ->
        warnings.forEach(warn)
        "report"
    }

    @Test
    fun whenOffEachWarningIsEmittedInOrderAndTheReportIsReturned() = setup(object {}) exercise {
        report(false, "first", "second")
    } verify { result ->
        result.assertIsEqualTo("report")
        emitted.assertIsEqualTo(listOf("WARNING: first", "WARNING: second"))
    }

    @Test
    fun whenOnAnyWarningFailsTheReportAfterEmittingEveryWarning() = setup(object {}) exercise {
        assertFailsWith<WarningsEscalated> { report(true, "first", "second") }
    } verify { failure ->
        failure.warnings.assertIsEqualTo(listOf("first", "second"))
        failure.message.assertIsEqualTo("Warnings escalated to errors because warningsAsErrors is enabled: first; second")
        emitted.assertIsEqualTo(listOf("WARNING: first", "WARNING: second"))
    }

    @Test
    fun whenOnWithoutWarningsTheReportIsReturned() = setup(object {}) exercise {
        report(true)
    } verify { result ->
        result.assertIsEqualTo("report")
    }
}
