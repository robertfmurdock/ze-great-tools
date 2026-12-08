package com.zegreatrob.tools.digger

import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.json.ConventionFileException
import com.zegreatrob.tools.digger.json.loadDiggerConfig
import org.gradle.api.GradleException
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import java.io.File

open class DiggerExtension(objectFactory: ObjectFactory) {
    @Input
    var label: Property<String> = objectFactory.property(String::class.java)

    @Input
    var workingDirectory: Property<File> = objectFactory.property(File::class.java)

    internal val fileConfig = workingDirectory.map { directory ->
        try {
            loadDiggerConfig { fileName -> File(directory, fileName).takeIf(File::isFile)?.readText() }
        } catch (exception: ConventionFileException) {
            throw GradleException(exception.message ?: "", exception)
        }
    }

    @Input
    var majorRegex: Property<Regex> = objectFactory.property(Regex::class.java).convention(fileConfig.map { it.majorRegex?.let(::Regex) ?: MessageDigger.Defaults.majorRegex })

    @Input
    var minorRegex: Property<Regex> = objectFactory.property(Regex::class.java).convention(fileConfig.map { it.minorRegex?.let(::Regex) ?: MessageDigger.Defaults.minorRegex })

    @Input
    var patchRegex: Property<Regex> = objectFactory.property(Regex::class.java).convention(fileConfig.map { it.patchRegex?.let(::Regex) ?: MessageDigger.Defaults.patchRegex })

    @Input
    var noneRegex: Property<Regex> = objectFactory.property(Regex::class.java).convention(fileConfig.map { it.noneRegex?.let(::Regex) ?: MessageDigger.Defaults.noneRegex })

    @Input
    var storyIdRegex: Property<Regex> = objectFactory.property(Regex::class.java).convention(fileConfig.map { it.storyIdRegex?.let(::Regex) ?: MessageDigger.Defaults.storyIdRegex })

    @Input
    var easeRegex: Property<Regex> = objectFactory.property(Regex::class.java).convention(fileConfig.map { it.easeRegex?.let(::Regex) ?: MessageDigger.Defaults.easeRegex })

    @Input
    var tagRegex: Property<Regex> = objectFactory.property(Regex::class.java).convention(fileConfig.map { it.tagRegex?.let(::Regex) ?: DiggerCore.Defaults.tagRegex })

    @Input
    val showCommands: Property<Boolean> = objectFactory.property(Boolean::class.java).convention(false)

    var logger: ((String) -> Unit)? = null

    private val gitWrapper
        get() = GitAdapter(
            workingDirectory = workingDirectory.get().absolutePath,
            commandLogger = if (showCommands.get()) logger else null,
        )
    private val core
        get() = DiggerCore(
            label = label.get().ifBlank { null },
            tagRegex = tagRegex.get(),
            gitWrapper = gitWrapper,
            messageDigger = MessageDigger(
                majorRegex = majorRegex.get(),
                minorRegex = minorRegex.get(),
                patchRegex = patchRegex.get(),
                noneRegex = noneRegex.get(),
                storyIdRegex = storyIdRegex.get(),
                easeRegex = easeRegex.get(),
            ),
        )

    fun allContributionData() = core.allContributionData()

    fun currentContributionData() = core.currentContributionData()

    fun headId(): String = gitWrapper.headCommitId()
}
