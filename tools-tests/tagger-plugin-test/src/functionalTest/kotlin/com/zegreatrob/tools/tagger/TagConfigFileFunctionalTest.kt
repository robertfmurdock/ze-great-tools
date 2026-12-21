package com.zegreatrob.tools.tagger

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
            ),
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
