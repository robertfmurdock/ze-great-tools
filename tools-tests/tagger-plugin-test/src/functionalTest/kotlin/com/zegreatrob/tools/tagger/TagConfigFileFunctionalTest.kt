package com.zegreatrob.tools.tagger

import java.io.File

class TagConfigFileFunctionalTest : TagTestSpec {

    override lateinit var projectDir: String

    override val addFileNames: Set<String>
        get() = ConfigFileFunctionalTestSupport.addFileNames()

    override fun configureWithDefaults() {
        ConfigFileFunctionalTestSupport.setupConfigFileBuild(projectDir)
        ConfigFileFunctionalTestSupport.writeTaggerFile(projectDir, listOf("\"releaseBranch\": \"master\""))
    }

    override fun configureWithOverrides(
        releaseBranch: String?,
        userName: String?,
        userEmail: String?,
        warningsAsErrors: Boolean?,
        allowDetachedHead: Boolean?,
        pushScope: String?,
        failOnTagConflict: Boolean?,
        provenance: String?,
    ) {
        ConfigFileFunctionalTestSupport.setupConfigFileBuild(projectDir)
        ConfigFileFunctionalTestSupport.writeTaggerFile(
            projectDir,
            listOfNotNull(
                ConfigFileFunctionalTestSupport.quoted("releaseBranch", releaseBranch),
                ConfigFileFunctionalTestSupport.quoted("userName", userName),
                ConfigFileFunctionalTestSupport.quoted("userEmail", userEmail),
                ConfigFileFunctionalTestSupport.bool("warningsAsErrors", warningsAsErrors),
                ConfigFileFunctionalTestSupport.bool("allowDetachedHead", allowDetachedHead),
                ConfigFileFunctionalTestSupport.quoted("pushScope", pushScope),
                ConfigFileFunctionalTestSupport.bool("failOnTagConflict", failOnTagConflict),
                ConfigFileFunctionalTestSupport.quoted("provenance", provenance),
            ),
        )
    }

    override fun injectWarning(message: String) {
        File("$projectDir/build.gradle.kts").appendText(
            """

            tasks.named<com.zegreatrob.tools.tagger.TagVersion>("tag") {
                @OptIn(com.zegreatrob.tools.InternalToolsApi::class)
                configurationWarnings.add("$message")
            }
            """.trimIndent(),
        )
    }

    override fun calculate(): TestResult = ConfigFileFunctionalTestSupport.gradleOutput(projectDir, "calculateVersion")
        .fold({ TestResult.Success(it) }, { TestResult.Failure(it.message.orEmpty()) })

    override fun execute(version: String): TestResult {
        val output = ConfigFileFunctionalTestSupport.gradleOutput(projectDir, "tag", "-Pversion=$version")
        return output.fold(
            onSuccess = { TestResult.Success(it.trim()) },
            onFailure = { TestResult.Failure(it.message!!.trim()) },
        )
    }
}
