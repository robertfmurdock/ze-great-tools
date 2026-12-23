package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.core.WarningsEscalated
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFailsWith

// A synthetic warning keeps these escalation checks independent of any real warning Digger raises today.
private const val SYNTHETIC = "WARNING: synthetic warning for escalation"
private const val ESCALATED = "Warnings are errors because warningsAsErrors is enabled. Resolve the warnings above or set warningsAsErrors to false."

class WarningsAsErrorsChannelTest {
    private val projectDir = createTempDirectory()

    @AfterTest
    fun cleanup() = removeDirectory(projectDir)

    private fun digger(): DiggerExtension = ProjectBuilder.builder().withProjectDir(File(projectDir)).build()
        .also { it.plugins.apply("com.zegreatrob.tools.digger") }
        .extensions.getByType(DiggerExtension::class.java)

    private fun DiggerExtension.reportWithSyntheticWarning() = reportingWarnings { warn ->
        warn(SYNTHETIC)
        "report"
    }

    @Test
    fun byDefaultTheReportContinuesPastTheWarning() = setup(object {
        val digger = digger()
    }) exercise {
        digger.reportWithSyntheticWarning()
    } verify { result ->
        result.assertIsEqualTo("report")
    }

    @Test
    fun extensionSettingFailsTheReportNamingTheWarning() = setup(object {
        val digger = digger().apply { warningsAsErrors.set(true) }
    }) exercise {
        assertFailsWith<GradleException> { digger.reportWithSyntheticWarning() }
    } verify { failure ->
        failure.message.assertIsEqualTo(ESCALATED)
        (failure.cause as? WarningsEscalated)?.warnings.assertIsEqualTo(listOf(SYNTHETIC))
    }

    @Test
    fun settingsFileEnablesEscalationAndAnExplicitFalseOverridesIt() = setup(object {}) {
        File(projectDir, ".digger").writeText("""{"warningsAsErrors":true}""")
    } exercise {
        val fromFile = runCatching { digger().reportWithSyntheticWarning() }
        val overridden = digger().apply { warningsAsErrors.set(false) }.reportWithSyntheticWarning()
        fromFile.exceptionOrNull() to overridden
    } verify { (fromFile, overridden) ->
        (fromFile as? GradleException)?.message.assertIsEqualTo(ESCALATED)
        overridden.assertIsEqualTo("report")
    }
}
