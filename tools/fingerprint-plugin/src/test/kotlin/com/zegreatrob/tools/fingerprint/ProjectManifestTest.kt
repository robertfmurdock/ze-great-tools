package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class ProjectManifestTest {
    private val project = "sample\t:lib\tproject"
    private val header = "fingerprint-v1\t2\tlinuxX64"
    private val current = listOf(header, project)
    private val incompatible = "Project comparison unavailable: incompatible format, version or target selection (expected $header)"

    @Test
    fun `different version requires the current project header`() = setup(object {
        val baseline = listOf("fingerprint-v1\t1\tlinuxX64", project)
    }) exercise {
        compareProjects(current, baseline)
    } verify { result ->
        result.assertIsEqualTo(incompatible)
    }

    @Test
    fun `different target requires the current project header`() = setup(object {
        val baseline = listOf("fingerprint-v1\t2\tdefault", project)
    }) exercise {
        compareProjects(current, baseline)
    } verify { result ->
        result.assertIsEqualTo(incompatible)
    }

    @Test
    fun `matching headers and rows identify the unchanged project`() = setup(object {
        val baseline = listOf(header, project)
    }) exercise {
        compareProjects(current, baseline)
    } verify { result ->
        result.assertIsEqualTo("sample :lib unchanged")
    }
}
