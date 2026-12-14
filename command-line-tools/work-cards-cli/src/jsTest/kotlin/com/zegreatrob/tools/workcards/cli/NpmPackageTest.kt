package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

class NpmPackageTest {
    @Test
    fun installedPackageAllowsPublicationFromTheReleaseRepository() = setup(object {
        val launcher = js("process.env.WORK_CARDS_LAUNCHER") as String
    }) exercise {
        js("require('node:module')").createRequire(launcher)("@continuous-excellence/work-cards/package.json")
    } verify { manifest: dynamic ->
        (manifest.private as Boolean? ?: false).assertIsEqualTo(false)
        (manifest.repository.url as String).assertIsEqualTo("git+https://github.com/robertfmurdock/ze-great-tools.git")
    }
}
