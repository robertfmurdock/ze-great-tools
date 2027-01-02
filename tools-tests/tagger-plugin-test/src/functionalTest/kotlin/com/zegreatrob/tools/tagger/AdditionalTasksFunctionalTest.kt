package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.test.git.addCommitWithMessage
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.removeDirectory
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import kotlin.test.Test

class AdditionalTasksFunctionalTest {
    @Test
    fun projectInstallsOnlyAppliedSkillsAndPreservesTeamEdits() = setup(object : TemporaryProject() {
        val skills = File(projectDir, ".claude/skills")
        val teamSkill = skills.resolve("tagger/SKILL.md")
    }) {
        writeBuildFileWithDigger(projectDir)
        teamSkill.parentFile.mkdirs()
        teamSkill.writeText("Team instructions")
    } exercise {
        pluginRunner(projectDir)
            .withArguments("installToolsSkills", "--target=claude", "--configuration-cache", "--no-watch-fs")
            .buildAndFail().output
    } verify { output ->
        output.contains("Installed .claude/skills/digger/SKILL.md").assertIsEqualTo(true, output)
        output.contains(".claude/skills/tagger/SKILL.md differs").assertIsEqualTo(true, output)
        teamSkill.readText().assertIsEqualTo("Team instructions")
        skills.resolve("digger/SKILL.md").readLines().filter { it.startsWith("    ") }.assertIsEqualTo(
            listOf("    ./gradlew currentContributionData -q --console=plain", "    ./gradlew diggerRelease --tag=v1 -q --console=plain"),
        )
        skills.list()?.sorted().assertIsEqualTo(listOf("digger", "tagger"))
    }

    @Test
    fun eachProjectInstallsItsOwnSkillsRegardlessOfPluginOrder() = setup(object : TemporaryProject() {
        val child = File(projectDir, "versioning")
    }) {
        child.mkdirs()
        File(projectDir, "settings.gradle").writeText("include 'versioning'")
        File(projectDir, "build.gradle").writeText(
            """
            plugins {
                id 'com.zegreatrob.tools.digger'
                id 'com.zegreatrob.tools.tagger'
            }
            """.trimIndent(),
        )
        child.resolve("build.gradle").writeText("plugins { id 'com.zegreatrob.tools.tagger' }")
    } exercise {
        pluginRunner(projectDir)
            .withArguments("installToolsSkills", "--configuration-cache", "--no-watch-fs")
            .build()
    } verify {
        val rootSkills = File(projectDir, ".agents/skills")
        rootSkills.list()?.sorted().assertIsEqualTo(listOf("digger", "tagger"))
        child.resolve(".agents/skills").list()?.toList().assertIsEqualTo(listOf("tagger"))
        rootSkills.resolve("tagger/SKILL.md").readLines().filter { it.startsWith("    ") }
            .assertIsEqualTo(listOf("    ./gradlew calculateVersion -q --console=plain"))
    }

    private open class TemporaryProject : AutoCloseable {
        val projectDir = createTempDirectory().also { File(it, "settings.gradle").writeText("") }

        override fun close() {
            removeDirectory(projectDir)
        }
    }

    private data class ConfigurationCacheRun(
        val first: BuildResult,
        val reused: BuildResult,
        val firstArguments: List<String>,
    )

    private data class PublicationRetryRun(
        val firstAttempt: BuildResult,
        val retry: BuildResult,
    )

    private val view = "release|view|1.2.3|--json|isDraft|--jq|.isDraft"
    private val edit = "release|edit|1.2.3|--draft=false"

    @Test
    fun conflictingDraftOrIncompletePublicationStopsWithoutWrites() = setup(object : TemporaryProject() {
        val writes = File(projectDir, "writes")
        val sha = "a".repeat(40)
        val uploaded = """{"name":"report","id":3,"state":"uploaded","size":8}"""
        val wrongDigest = uploaded.dropLast(1) + ""","digest":"sha256:${"0".repeat(64)}"}"""
        val starter = """{"name":"report","id":3,"state":"starter","size":0}"""
        val local = File(projectDir, "report")
        val inventory = File(projectDir, "pages")
        val release = File(projectDir, "release")
        val commit = File(projectDir, "commit")
        val repository = File(projectDir, "repository")
    }) {
        File(projectDir, "gh").apply {
            writeText(
                """
                #!/bin/sh
                case "$1 $2" in
                  "release view") cat release ;;
                  "repo view") cat repository ;;
                  "api repos/sample/project/git/ref/tags/1.2.3") printf '{"object":{"type":"commit","sha":"%s"}}' "$(cat commit)" ;;
                  "api repos/sample/project/releases/9/assets") cat pages ;;
                  "api repos/sample/project/releases/assets/3") cat remote ;;
                  *) echo "$@" >> writes ;;
                esac
                """.trimIndent(),
            )
            setExecutable(true)
        }
        writeVerifiedDraftBuild(File(projectDir), sha, "report")
    } exercise {
        val runner = pluginRunner(projectDir)
            .withArguments("githubReleasePublish", "-x", "githubRelease", "-Pversion=1.2.3", "--configuration-cache", "--no-watch-fs")
        fun refusal(
            pages: String = "[[]]",
            id: Int = 9,
            draft: Boolean = true,
            target: String = sha,
            host: String = "github.com",
            content: String = "complete",
            remote: String = "complete",
            notes: String = "downloads",
            body: String = "downloads",
        ): String {
            repository.writeText("https://$host/sample/project")
            File(projectDir, "notes").writeText(notes)
            local.writeText(content)
            File(projectDir, "remote").writeText(remote)
            commit.writeText(target)
            release.writeText("""{"databaseId":$id,"tagName":"1.2.3","isDraft":$draft,"body":"$body"}""")
            inventory.writeText(pages)
            return runner.buildAndFail().output
        }
        object {
            val incomplete = refusal("[[$starter]]")
            val wrongBytes = refusal("[[$uploaded]]", remote = "modified")
            val missingDigest = refusal("[[$uploaded]]")
            val changedDigest = refusal("[[$wrongDigest]]")
            val duplicate = refusal("[[$uploaded],[$uploaded]]")
            val movedTag = refusal(target = "b".repeat(40))
            val replacedRelease = refusal(id = 10)
            val published = refusal(draft = false)
            val changedNotes = refusal(notes = "new links")
            val wrongBody = refusal(draft = false, body = "old links")
            val changedInput = refusal("[[$uploaded]]", content = "modified")
            val wrongHost = refusal(host = "enterprise.example")
        }
    } verify { result ->
        result.incomplete.contains("Incomplete GitHub asset report").assertIsEqualTo(true, result.incomplete)
        result.wrongBytes.contains("Different GitHub asset report").assertIsEqualTo(true, result.wrongBytes)
        result.missingDigest.contains("Missing GitHub digest for report").assertIsEqualTo(true, result.missingDigest)
        result.changedDigest.contains("Different GitHub digest for report").assertIsEqualTo(true, result.changedDigest)
        result.duplicate.contains("Duplicate GitHub asset").assertIsEqualTo(true, result.duplicate)
        result.movedTag.contains("Remote tag mismatch").assertIsEqualTo(true, result.movedTag)
        result.replacedRelease.contains("GitHub release attempt changed").assertIsEqualTo(true, result.replacedRelease)
        result.published.contains("Incomplete published release").assertIsEqualTo(true, result.published)
        result.changedNotes.contains("GitHub release attempt changed").assertIsEqualTo(true, result.changedNotes)
        result.wrongBody.contains("Different GitHub release notes").assertIsEqualTo(true, result.wrongBody)
        result.changedInput.contains("GitHub release attempt changed").assertIsEqualTo(true, result.changedInput)
        result.wrongHost.contains("Expected a github.com repository").assertIsEqualTo(true, result.wrongHost)
        writes.exists().assertIsEqualTo(false)
    }

    @Test
    fun interruptedDraftResumesOnlyMissingUploadAndConfirmsPublishedNotesAfterLostReply() = setup(object : TemporaryProject() {
        val first = File(projectDir, "first")
        val fresh = File(projectDir, "fresh")
        val notes = "Download both files"
        val writes = File(projectDir, "writes")
        val publishedReads = File(projectDir, "published-reads")
    }) {
        val sha = "a".repeat(40)
        for (project in listOf(first, fresh)) {
            project.mkdirs()
            interruptSecondUploadAndLoseEditReply(project, sha)
            project.resolve("settings.gradle").writeText("")
            project.resolve("report").writeText("summary")
            project.resolve("archive").writeText("contents")
            project.resolve("notes").writeText(notes)
            writeVerifiedDraftBuild(project, sha, "report", "archive", resume = project == fresh)
        }
    } exercise {
        val args = listOf("githubReleasePublish", "-Pversion=1.2.3", "--configuration-cache", "--no-watch-fs")
        val interrupted = pluginRunner(first.path).withArguments(args + listOf("-x", "githubRelease")).buildAndFail()
        val beforeRetry = writes.readLines()
        first.resolve("attempt").copyTo(fresh.resolve("attempt"))
        val resumed = pluginRunner(fresh.path).withArguments(args).build()
        object {
            val failure = interrupted
            val interruptedWrites = beforeRetry
            val retry = resumed
        }
    } verify { result ->
        result.failure.task(":githubReleaseUpload")?.outcome.assertIsEqualTo(TaskOutcome.FAILED)
        result.interruptedWrites.assertIsEqualTo(listOf("upload report", "upload archive"))
        result.retry.task(":githubReleasePublish")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        result.retry.output.lines().filter { it.startsWith("npm: ") }.assertIsEqualTo(listOf("npm: recovery"))
        writes.readLines().assertIsEqualTo(listOf("upload report", "upload archive", "upload archive", "publish $notes"))
        publishedReads.readLines().sorted().assertIsEqualTo(listOf("archive", "notes $notes", "report"))
    }

    @Test
    fun repeatingCombinedDeliveryCannotAuthorizeAnotherUploadFromAnAlreadyPublishedRelease() = setup(object : TemporaryProject() {
        val project = File(projectDir, "fresh")
        val notes = "Download both files"
        val writes = File(projectDir, "writes")
    }) {
        val sha = "a".repeat(40)
        project.mkdirs()
        interruptSecondUploadAndLoseEditReply(project, sha)
        project.resolve("settings.gradle").writeText("")
        project.resolve("report").writeText("summary")
        File(projectDir, "allow-patch").writeText("")
        project.resolve("notes").writeText(notes)
        writeVerifiedDraftBuild(project, sha, "report")
    } exercise {
        val build = pluginRunner(project.path).withArguments("releaseAndDistribute", "--stacktrace", "-x", "githubRelease", "-Pversion=1.2.3", "--configuration-cache", "--no-watch-fs")
        build.build() to build.build()
    } verify { (first, replay) ->
        writes.readLines().assertIsEqualTo(listOf("upload report", "publish $notes"))
        first.output.lines().filter { it.startsWith("npm: ") }.assertIsEqualTo(listOf("npm: fresh"))
        replay.output.lines().filter { it.startsWith("npm: ") }.assertIsEqualTo(listOf("npm: recovery"))
    }

    private fun writeVerifiedDraftBuild(project: File, sha: String, vararg assets: String, resume: Boolean = false) {
        val resumeOption = if (resume) ", resume = true" else ""
        File(project, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            tagger {
                githubReleaseEnabled.set(true)
                githubReleaseDraft.set(true)
                githubReleaseAssets.from(${assets.joinToString { "\"$it\"" }})
                verifyGithubRelease("$sha", file("attempt")$resumeOption)
                requireGithubAssetDigests.set(true)
                verifiedGithubReleaseNotes.set(providers.fileContents(layout.projectDirectory.file("notes")).asText)
            }
            tasks.withType<Exec>().configureEach { environment("PATH", "${'$'}projectDir:" + System.getenv("PATH")) }
            tasks.named<com.zegreatrob.tools.tagger.GithubAssetsTask>("githubReleasePublish") {
                val publication = promotedReleaseId
                doLast {
                    val promoted = publication.orNull
                    println(if (promoted == 9L) "npm: fresh" else "npm: recovery")
                }
            }
            tasks.register("releaseAndDistribute") { dependsOn("githubReleasePublish") }
            """.trimIndent(),
        )
    }

    private fun interruptSecondUploadAndLoseEditReply(directory: File, sha: String) {
        directory.resolve("gh").apply {
            writeText(
                $$"""
                #!/bin/sh
                set -eu
                cd ..
                case "$1 $2" in
                  "repo view") echo https://github.com/sample/project ;;
                  "api repos/sample/project/git/ref/tags/1.2.3") echo '{"object":{"type":"commit","sha":"$$sha"}}' ;;
                  "release view")
                    draft=true
                    body=placeholder
                    if test -f published; then
                      draft=false
                      body=$(cat published)
                      echo "notes $body" >> published-reads
                    fi
                    printf '{"databaseId":9,"tagName":"1.2.3","isDraft":%s,"body":"%s"}' "$draft" "$body" ;;
                  "api https://uploads.github.com/repos/sample/project/releases/9/assets?name="*)
                    test "$5 $7 $8" = "--input -X POST"
                    name=${2##*=}
                    case "$name" in report|archive) ;; *) exit 2 ;; esac
                    echo "upload $name" >> writes
                    if test "$name" = archive && ! test -f interrupted; then touch interrupted; exit 1; fi
                    cp "$6" "$name" ;;
                  "api repos/sample/project/releases/9/assets")
                    printf '[[]'
                    for name in report archive; do
                      test -f "$name" || continue
                      if test "$name" = report; then id=3; else id=4; fi
                      printf ',[{"id":%s,"name":"%s","state":"uploaded","size":%s,"digest":"sha256:%s"}]' \
                        "$id" "$name" "$(wc -c < "$name")" "$(shasum -a 256 "$name" | cut -d' ' -f1)"
                    done
                    echo ']' ;;
                  "api repos/sample/project/releases/assets/"*)
                    case "${2##*/}" in 3) name=report ;; 4) name=archive ;; *) exit 2 ;; esac
                    if test -f published; then echo "$name" >> published-reads; fi
                    cat "$name" ;;
                  "api repos/sample/project/releases/9")
                    test "$3 $4 $5 $6" = '-X PATCH -F draft=false'
                    case "$7 $8" in
                      "-f body="*) body=${8#body=} ;;
                      "--hostname github.com") body=placeholder ;;
                      *) exit 2 ;;
                    esac
                    echo "publish $body" >> writes
                    echo "$body" > published
                    test ! -f allow-patch && exit 1
                    exit 0 ;;
                  *) echo "Unexpected gh $*" >&2; exit 2 ;;
                esac
                """.trimIndent(),
            )
            setExecutable(true)
        }
    }

    @Test
    fun failedEditConfirmedPublished() = publicationWithGeneratedDraftSetting(
        true,
        "SUCCESS",
        listOf(view, edit, view),
        afterFailedEdit = "false",
    )

    @Test
    fun alreadyPublishedReleaseSkipsEdit() = publicationWithGeneratedDraftSetting(
        true,
        "SUCCESS",
        listOf(view),
        initiallyDraft = false,
    )

    @Test
    fun stillDraftPreservesEditFailure() = unconfirmedPublication("true")

    @Test
    fun failedLookupEvenWithFalseOutputPreservesEditFailure() = unconfirmedPublication("false", lookupExit = 9)

    @Test
    fun emptyLookupPreservesEditFailure() = unconfirmedPublication("")

    @Test
    fun unexpectedLookupPreservesEditFailure() = unconfirmedPublication("unexpected false")

    private fun unconfirmedPublication(output: String, lookupExit: Int = 0) = publicationWithGeneratedDraftSetting(
        true,
        "FAILED",
        listOf(view, edit, view),
        afterFailedEdit = output,
        lookupExit = lookupExit,
    )

    @Test
    fun generatedNonDraftSettingSkipsDraftPublication() = publicationWithGeneratedDraftSetting(
        false,
        "SKIPPED",
        emptyList(),
    )

    @Test
    fun generatedDraftSettingEnablesDraftPublication() = publicationWithGeneratedDraftSetting(
        true,
        "SUCCESS",
        listOf(view, edit),
    )

    private fun publicationWithGeneratedDraftSetting(
        draft: Boolean,
        expectedOutcome: String,
        expectedArguments: List<String>,
        initiallyDraft: Boolean = true,
        afterFailedEdit: String? = null,
        lookupExit: Int = 0,
    ) = setup(object : TemporaryProject() {
        val output = File(projectDir, "gh-called.txt")
    }) {
        val bin = File(projectDir, "bin").apply { mkdirs() }
        File(bin, "gh").apply {
            writeText(
                """
                #!/bin/sh
                IFS="|"
                echo "$*" >> "${output.absolutePath}"
                if [ "$2" = "view" ]; then
                    if [ -f edited ]; then
                        echo "$afterFailedEdit"
                        exit $lookupExit
                    else
                        echo $initiallyDraft
                    fi
                else
                    touch edited
                    ${if (afterFailedEdit == null) "exit 0" else "echo 'edit failed: HTTP 500' >&2; exit 17"}
                fi
                """.trimIndent(),
            )
            setExecutable(true)
        }
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            val setting = layout.buildDirectory.file("draft-setting.txt")
            val generateSetting = tasks.register<WriteProperties>("generateDraftSetting") {
                destinationFile.set(setting)
                property("draft", "$draft")
            }
            tagger {
                releaseBranch = "master"
                githubReleaseEnabled.set(true)
                githubReleaseDraft.set(providers.fileContents(setting).asText.map { it.contains("draft=true") })
            }
            tasks.named<Exec>("githubReleasePublish") {
                dependsOn(generateSetting)
                environment("PATH", "$projectDir/bin:" + System.getenv("PATH"))
            }
            """.trimIndent(),
        )
    } exercise {
        val runner = pluginRunner(projectDir)
            .withArguments("githubReleasePublish", "-x", "githubReleaseUpload", "-Pversion=1.2.3", "--configuration-cache", "--console=plain")
        if (expectedOutcome == "FAILED") runner.buildAndFail() else runner.build()
    } verify { result ->
        result.task(":generateDraftSetting")?.outcome?.name.assertIsEqualTo("SUCCESS")
        result.task(":githubReleasePublish")?.outcome?.name.assertIsEqualTo(expectedOutcome)
        (output.takeIf { it.exists() }?.readLines() ?: emptyList()).assertIsEqualTo(expectedArguments)
        if (expectedOutcome == "FAILED") {
            result.output.contains("edit failed: HTTP 500").assertIsEqualTo(true)
            result.output.contains("non-zero exit value 17").assertIsEqualTo(true)
        } else if (afterFailedEdit != null) {
            result.output.contains("GitHub confirmed release 1.2.3 was published after the edit failed").assertIsEqualTo(true)
        }
    }

    @Test
    fun generatedDraftSettingControlsReleaseCreation() = setup(object : TemporaryProject() {
        val output = File(projectDir, "gh-create-arguments.txt")
    }) {
        val bin = File(projectDir, "bin").apply { mkdirs() }
        File(bin, "gh").apply {
            writeText(
                """
                #!/bin/sh
                if [ "$2" = "view" ]; then echo "release not found" >&2; exit 1; fi
                printf '%s\n' "$@" >> "${output.absolutePath}"
                """.trimIndent(),
            )
            setExecutable(true)
        }
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            val setting = layout.buildDirectory.file("draft-setting.txt")
            val generateSetting = tasks.register<WriteProperties>("generateDraftSetting") {
                destinationFile.set(setting)
                property("draft", "true")
            }
            tagger {
                releaseBranch = "master"
                releaseVersion.set(providers.gradleProperty("candidate"))
                githubReleaseEnabled.set(true)
                githubReleaseDraft.set(providers.fileContents(setting).asText.map { it.contains("draft=true") })
            }
            tasks.named<Exec>("githubRelease") {
                dependsOn(generateSetting)
                environment("PATH", "$projectDir/bin:" + System.getenv("PATH"))
            }
            """.trimIndent(),
        )
    } exercise {
        val runner = pluginRunner(projectDir)
            .withArguments("githubRelease", "-x", "tag", "-Pversion=1.2.0", "-Pcandidate=1.2.3", "--configuration-cache", "--console=plain")
        val first = runner.build()
        val firstArguments = output.takeIf { it.exists() }?.readLines().orEmpty()
        ConfigurationCacheRun(first, runner.build(), firstArguments)
    } verify { (first, second, firstArguments) ->
        first.task(":generateDraftSetting")?.outcome?.name.assertIsEqualTo("SUCCESS")
        second.output.contains("Reusing configuration cache.").assertIsEqualTo(true)
        val expectedArguments = listOf("release", "create", "1.2.3", "--verify-tag", "--draft", "--title", "1.2.3", "--notes", "1.2.3")
        firstArguments.assertIsEqualTo(expectedArguments)
        output.takeIf { it.exists() }?.readLines().orEmpty().drop(firstArguments.size)
            .assertIsEqualTo(expectedArguments)
    }

    @Test
    fun uploadSkipsWhenNoReleaseAssetsExist() = setup(TemporaryProject()) {
        File(projectDir, "distributions").apply { mkdirs() }
            .resolve("unmatched.txt").writeText("unmatched")
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            tagger {
                releaseBranch = "master"
                githubReleaseEnabled.set(true)
                githubReleaseAssets.from(fileTree("distributions") { include("*.zip") })
            }
            """.trimIndent(),
        )
    } exercise {
        pluginRunner(projectDir)
            .withArguments("githubReleaseUpload", "-x", "githubRelease", "-Pversion=1.2.3", "--console=plain")
            .build()
    } verify { result ->
        result.task(":validateGithubReleaseAssets")?.outcome?.name.assertIsEqualTo("SUCCESS")
        result.output.contains("No GitHub release assets configured").assertIsEqualTo(true, result.output)
        result.task(":githubReleaseUpload")?.outcome?.name.assertIsEqualTo("SKIPPED")
    }

    @Test
    fun generatedReleaseAssetIsUploaded() = setup(object : TemporaryProject() {
        val output = File(projectDir, "gh-arguments.txt")
    }) {
        val bin = File(projectDir, "bin").apply { mkdirs() }
        File(bin, "gh").apply {
            writeText(
                """
                #!/bin/sh
                if [ "$2" = "view" ]; then exit 0; fi
                printf '%s\n' "$@" >> "${output.absolutePath}"
                """.trimIndent(),
            )
            setExecutable(true)
        }
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            val generateAsset = tasks.register("generateReleaseAsset") {
                val asset = layout.buildDirectory.file("assets/generated asset.zip")
                outputs.file(asset)
                doLast {
                    asset.get().asFile.apply {
                        parentFile.mkdirs()
                        writeText("generated asset")
                    }
                }
            }
            tagger {
                releaseBranch = "master"
                githubReleaseEnabled.set(true)
                githubReleaseAssets.from(files(fileTree("build/assets")).builtBy(generateAsset))
            }
            tasks.named<Exec>("githubReleaseUpload") {
                environment("PATH", "$projectDir/bin:" + System.getenv("PATH"))
            }
            """.trimIndent(),
        )
    } exercise {
        val runner = pluginRunner(projectDir)
            .withArguments("githubReleaseUpload", "-x", "githubRelease", "-Pversion=1.2.3", "--configuration-cache", "--console=plain")
        val first = runner.build()
        val firstArguments = output.takeIf { it.exists() }?.readLines().orEmpty()
        ConfigurationCacheRun(first, runner.build(), firstArguments)
    } verify { (first, second, firstArguments) ->
        first.task(":generateReleaseAsset")?.outcome?.name.assertIsEqualTo("SUCCESS")
        first.task(":githubReleaseUpload")?.outcome?.name.assertIsEqualTo("SUCCESS")
        second.output.contains("Reusing configuration cache.").assertIsEqualTo(true)
        val expectedArguments = listOf("release", "upload", "1.2.3", "build/assets/generated asset.zip")
        firstArguments.assertIsEqualTo(expectedArguments)
        output.takeIf { it.exists() }?.readLines().orEmpty().drop(firstArguments.size)
            .assertIsEqualTo(expectedArguments)
    }

    @Test
    @OptIn(com.zegreatrob.tools.InternalToolsApi::class)
    fun requiredCalculationSurvivesCleanInLinkedWorktreeWithoutTouchingPrimaryRecord() = setup(object : TemporaryProject() {
        val linked = File(projectDir, "linked")
        val primary = File(projectDir, ".git/tagger-calculation")
    }) {
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            tagger {
                releaseBranch = "linked"
                provenance.set("required")
            }
            """.trimIndent(),
        )
        writeGitIgnore(projectDir)
        initializeGitRepo(
            projectDir,
            addFileNames = setOf("build.gradle.kts", "settings.gradle", ".gitignore"),
            initialTag = "1.2.0",
            commits = listOf("init", "[minor] feature"),
        )
        runProcess(listOf("git", "worktree", "add", "-b", "linked", "linked", "origin/master"), projectDir)
        primary.writeText("other attempt")
    } exercise {
        pluginRunner(linked.path).withArguments("calculateVersion", "clean").build()
    } verify { result ->
        val record = File(GitAdapter(linked.path).calculationPath(null))
        result.output.contains("Calculation record: ${record.path}").assertIsEqualTo(true, result.output)
        record.readText().assertIsEqualTo("version=1.3.0\ncommit=${GitAdapter(linked.path).headCommitId()}\n")
        primary.readText().assertIsEqualTo("other attempt")
        runProcess(listOf("git", "status", "--porcelain"), linked.path).trim().assertIsEqualTo("")
    }

    @Test
    fun requiredVerificationBlocksReleaseFinalizersAfterCheckoutMoves() = setup(object : TemporaryProject() {
        val events = File(projectDir, "events")
        lateinit var git: GitAdapter
    }) {
        File(projectDir, "gh").apply {
            writeText("#!/bin/sh\necho github >> events\n")
            setExecutable(true)
        }
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            tagger {
                releaseBranch = "master"
                provenance.set("required")
                githubReleaseEnabled.set(true)
                userName = "Test"
                userEmail = "test@example.org"
                println("query=" + calculateVersion())
            }
            tasks.register("publish") {
                doLast { file("events").appendText("published") }
            }
            tasks.named<Exec>("githubRelease") {
                environment("PATH", "$projectDir:" + System.getenv("PATH"))
            }
            """.trimIndent(),
        )
        writeGitIgnore(projectDir)
        git = initializeGitRepo(
            projectDir,
            addFileNames = setOf("build.gradle.kts", "settings.gradle", ".gitignore", "gh"),
            initialTag = "1.2.0",
            commits = listOf("init", "[minor] feature"),
        )
    } exercise {
        val calculation = pluginRunner(projectDir).withArguments("calculateVersion").build()
        val original = git.headCommitId()
        git.addCommitWithMessage("[patch] fix")
        git.push()
        val release = pluginRunner(projectDir).withArguments("release", "-Pversion=1.3.0", "--continue").buildAndFail()
        Triple(calculation, original, release)
    } verify { (calculation, original, release) ->
        calculation.output.contains("Calculation record:").assertIsEqualTo(true, calculation.output)
        release.output.contains("query=Success(version=1.3.0").assertIsEqualTo(true, release.output)
        release.output.contains("Expected 1.3.0 at $original").assertIsEqualTo(true, release.output)
        release.task(":tag")?.outcome?.name.assertIsEqualTo("FAILED")
        release.task(":publish").assertIsEqualTo(null)
        release.task(":githubRelease").assertIsEqualTo(null)
        events.exists().assertIsEqualTo(false)
    }

    @Test
    fun githubReleaseWaitsForDistributionsAndRunsAfterPublicationRetry() = setup(object : TemporaryProject() {
        val events = File(projectDir, "events.txt")
        val createArguments = File(projectDir, "create-arguments")
    }) {
        val bin = File(projectDir, "bin").apply { mkdirs() }
        File(bin, "gh").apply {
            writeText(
                """
                #!/bin/sh
                if [ "$2" = "view" ]; then echo "release not found" >&2; exit 1; fi
                printf '%s\n' "$@" > "${createArguments.absolutePath}"
                printf 'github\n' >> "${events.absolutePath}"
                """.trimIndent(),
            )
            setExecutable(true)
        }
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            version = "1.2.3"
            tagger {
                releaseBranch = "master"
                githubReleaseEnabled.set(true)
            }
            val failedOnce = layout.projectDirectory.file("publication-failed-once").asFile
            val events = layout.projectDirectory.file("events.txt").asFile
            val maven = tasks.register("closeAndReleaseSonatypeStagingRepository") {
                doLast {
                    if (!failedOnce.exists()) {
                        failedOnce.writeText("failed")
                        events.appendText("maven-failure\n")
                        throw GradleException("simulated Maven publication failure")
                    }
                    events.appendText("maven\n")
                }
            }
            val npm = tasks.register("jsPublish") {
                mustRunAfter(maven)
                doLast { events.appendText("npm\n") }
            }
            val portal = tasks.register("publishPlugins") {
                mustRunAfter(npm)
                doLast { events.appendText("portal\n") }
            }
            tasks.register("mockRelease") {
                dependsOn(maven, npm, portal)
                finalizedBy("githubRelease")
            }
            tasks.named<Exec>("githubRelease") {
                environment("PATH", "${bin.absolutePath}:" + System.getenv("PATH"))
            }
            """.trimIndent(),
        )
    } exercise {
        val runner = pluginRunner(projectDir)
            .withArguments("mockRelease", "-x", "tag", "--console=plain")
        val firstAttempt = runner.buildAndFail()
        val retry = runner.build()
        PublicationRetryRun(firstAttempt, retry)
    } verify { (firstAttempt, retry) ->
        firstAttempt.output.contains("simulated Maven publication failure")
            .assertIsEqualTo(true, "Expected the first attempt to fail at the simulated Maven publication")
        retry.task(":githubRelease")?.outcome?.name.assertIsEqualTo("SUCCESS")
        createArguments.readLines().assertIsEqualTo(listOf("release", "create", "1.2.3", "--verify-tag", "--title", "1.2.3", "--notes", "1.2.3"))
        events.readLines().assertIsEqualTo(listOf("maven-failure", "maven", "npm", "portal", "github"))
    }

    @Test
    fun versionAndReportTasksReadTheConfiguredRepository() = setup(object : TemporaryProject() {
        val initialTag = "1.2.3"
    }) {
        File(projectDir, "build.gradle.kts").writeText(
            """
            import com.zegreatrob.tools.tagger.core.lastVersionAndTag

            plugins { id("com.zegreatrob.tools.tagger") }

            tagger {
                @Suppress("DEPRECATION")
                println("legacy=" + core.lastVersionAndTag()?.second)
                println("extension=" + lastVersionAndTag()?.second)
            }
            """.trimIndent(),
        )
        writeGitIgnore(projectDir)
        initializeGitRepo(
            directory = projectDir,
            remoteUrl = projectDir,
            addFileNames = setOf("build.gradle.kts", "settings.gradle", ".gitignore"),
            initialTag = initialTag,
            commits = listOf("init", "[patch] commit 1"),
        )
    } exercise {
        pluginRunner(projectDir)
            .withArguments("previousVersion", "commitReport", "-q", "--console=plain")
            .buildCapturingStreams()
    } verify { quiet ->
        val report = quiet.stdout.replace(Regex("""\d{4} Week \d{2}"""), "<tag week>")
        quiet.copy(stdout = report).assertIsEqualTo(
            Streams(
                stdout = """
                    legacy=$initialTag
                    extension=$initialTag
                    $initialTag
                    COMMIT REPORT-------
                    --------------------<tag week> has 1 tags [$initialTag]
                    COMMIT REPORT OVAH--

                """.trimIndent(),
                stderr = "",
            ),
        )
    }

    @Test
    fun releaseDryRunAvoidsImplicitGitHeadDependency() = setup(object : TemporaryProject() {
        val addFileNames = setOf("build.gradle.kts", "settings.gradle", ".gitignore")
    }) {
        writeBuildFileWithDigger(projectDir)
        writeGitIgnore(projectDir)
        initializeGitRepo(
            directory = projectDir,
            remoteUrl = projectDir,
            addFileNames = addFileNames,
            initialTag = "1.0.0",
            commits = listOf("init"),
        )
    } exercise {
        pluginRunner(projectDir)
            .withArguments("release", "--offline", "--dry-run", "--warning-mode=all", "--console=plain")
            .build()
            .output
    } verify { output ->
        output.contains("implicit dependency")
            .assertIsEqualTo(false, "Unexpected implicit dependency warning.\n$output")
        output.contains("validation_problems")
            .assertIsEqualTo(false, "Unexpected validation problems output.\n$output")
    }

    private fun pluginRunner(projectDir: String) = GradleRunner.create()
        .withProjectDir(File(projectDir))
        .withPluginClasspath()

    private fun writeBuildFile(projectDir: String) {
        File("$projectDir/build.gradle.kts").writeText(
            """
            plugins {
                id("com.zegreatrob.tools.tagger")
            }
            tagger {
                releaseBranch = "master"
            }
            """.trimIndent(),
        )
    }

    private fun writeBuildFileWithDigger(projectDir: String) {
        File("$projectDir/build.gradle.kts").writeText(
            """
            plugins {
                id("com.zegreatrob.tools.tagger")
                id("com.zegreatrob.tools.digger")
            }
            version = "1.2.3"
            tagger {
                releaseBranch = "master"
            }
            """.trimIndent(),
        )
    }

    private fun writeGitIgnore(projectDir: String) {
        File("$projectDir/.gitignore").writeText(".gradle")
    }

    @Test
    fun failedUploadStopsBeforeTheNextAsset() = setup(object : TemporaryProject() {
        val uploads = File(projectDir, "uploads.txt")
    }) {
        File(projectDir, "first.zip").writeText("first")
        File(projectDir, "second.zip").writeText("second")
        File(projectDir, "bin/gh").apply {
            parentFile.mkdirs()
            writeText(
                """
                #!/bin/sh
                if [ "$2" = "view" ]; then exit 0; fi
                echo "$4" >> "${uploads.absolutePath}"
                test "$4" != "first.zip"
                """.trimIndent(),
            )
            setExecutable(true)
        }
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            tagger {
                githubReleaseEnabled.set(true)
                githubReleaseAssets.from("first.zip", "second.zip")
            }
            tasks.named<Exec>("githubReleaseUpload") {
                environment("PATH", "$projectDir/bin:" + System.getenv("PATH"))
            }
            """.trimIndent(),
        )
    } exercise {
        pluginRunner(projectDir)
            .withArguments("githubReleaseUpload", "-x", "githubRelease", "-Pversion=1.2.3", "--console=plain")
            .buildAndFail()
    } verify { result ->
        result.task(":githubReleaseUpload")?.outcome?.name.assertIsEqualTo("FAILED")
        uploads.readLines().assertIsEqualTo(listOf("first.zip"))
    }

    @Test
    fun missingReleaseAssetBlocksUpload() = setup(object : TemporaryProject() {
        val missingAsset = File(projectDir, "missing.zip")
        val invocations = File(projectDir, "gh-invocations.txt")
    }) {
        val bin = File(projectDir, "bin").apply { mkdirs() }
        File(bin, "gh").apply {
            writeText(
                """
                #!/bin/sh
                printf '%s\n' "$*" >> "${invocations.absolutePath}"
                """.trimIndent(),
            )
            setExecutable(true)
        }
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.tagger") }
            tagger {
                githubReleaseEnabled.set(true)
                githubReleaseAssets.from(file("${missingAsset.name}"))
            }
            tasks.named<Exec>("githubReleaseUpload") {
                environment("PATH", "$projectDir/bin:" + System.getenv("PATH"))
            }
            """.trimIndent(),
        )
    } exercise {
        val runner = pluginRunner(projectDir)
            .withArguments("githubReleaseUpload", "-x", "githubRelease", "-Pversion=1.2.3", "--console=plain")
        runCatching { runner.buildAndFail() }
    } verify { build ->
        val result = build.getOrThrow()
        result.task(":validateGithubReleaseAssets")?.outcome?.name.assertIsEqualTo("FAILED")
        result.output.contains(missingAsset.absolutePath).assertIsEqualTo(true, result.output)
        result.task(":githubReleaseUpload").assertIsEqualTo(null)
        invocations.exists().assertIsEqualTo(false)
    }
}
