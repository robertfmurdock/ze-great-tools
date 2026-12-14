package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory

class TestWorkspace(val path: String = createTempDirectory().replace("\\", "/")) {
    val parentFile get() = TestWorkspace(path.substringBeforeLast("/"))
    val name get() = path.substringAfterLast("/")
    fun resolve(child: String) = TestWorkspace("$path/$child")
    fun deleteRecursively() = removeDirectory(path)
}

expect fun TestWorkspace.mkdirs()
expect fun TestWorkspace.writeText(content: String)
expect fun TestWorkspace.linkTo(target: TestWorkspace)

expect fun TestWorkspace.readText(): String
