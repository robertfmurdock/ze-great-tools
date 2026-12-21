package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi
import kotlin.time.Instant

class GitAdapter @InternalToolsApi constructor(
    private val workingDirectory: String,
    private val env: Map<String, String> = emptyMap(),
    private val commandLogger: ((String) -> Unit)? = null,
) {

    fun calculationPath(file: String?): String = when {
        file == null -> runProcess(listOf("git", "rev-parse", "--path-format=absolute", "--git-path", "tagger-calculation")).trimEnd()
        file.startsWith("/") || Regex("^[A-Za-z]:[/\\\\]").containsMatchIn(file) -> file
        else -> "$workingDirectory/$file"
    }

    @InternalToolsApi
    fun repositoryDepth(): RepositoryDepth = repositoryDepth { runProcess(listOf("git") + it) }

    @InternalToolsApi
    fun historyIds(head: String): Sequence<String> = historyIds(head, pageSize = 8192)

    internal fun historyIds(head: String, pageSize: Int): Sequence<String> = sequence {
        require(pageSize > 0)
        var skip = 0
        do {
            val page = runProcess(listOf("git", "rev-list", "--date-order", "--skip=$skip", "--max-count=$pageSize", head))
                .lineSequence().filter(String::isNotEmpty).toList()
            yieldAll(page)
            skip += page.size
        } while (page.size == pageSize)
    }

    fun headCommitId(): String = runProcess(
        listOf(
            "git",
            "--no-pager",
            "rev-parse",
            "HEAD",
        ),
    ).trim()

    private fun runProcess(args: List<String>, env: Map<String, String> = emptyMap()): String {
        val command = args.joinToString(" ")
        commandLogger?.invoke(command)
        return try {
            runProcess(args, workingDirectory, env.plus(this.env))
        } catch (e: ProcessError) {
            throw parseGitError(e)
        }
    }

    fun newAnnotatedTag(name: String, ref: String, userName: String?, userEmail: String?) {
        runProcess(
            listOf("git") + inlineConfig("user.name", userName) + inlineConfig("user.email", userEmail) +
                listOf(
                    "tag",
                    "--annotate",
                    "--message=$name",
                    name,
                    ref,
                ),
            env = emptyMap<String, String>()
                .plus(
                    if (userName != null) {
                        mapOf("GIT_COMMITTER_NAME" to userName)
                    } else {
                        emptyMap()
                    },
                )
                .plus(
                    if (userEmail != null) {
                        mapOf("GIT_COMMITTER_EMAIL" to userEmail)
                    } else {
                        emptyMap()
                    },
                ),
        )
    }

    private fun inlineConfig(property: String, value: String?) = if (value != null) listOf("-c", "$property=$value") else emptyList()

    fun pushTags() {
        runProcess(listOf("git", "push", "--tags"))
    }

    @InternalToolsApi
    fun pushTag(name: String, remote: String) {
        val ref = "refs/tags/$name"
        runProcess(listOf("git", "push", "--no-follow-tags", "--", remote, "$ref:$ref"))
    }

    @InternalToolsApi
    fun pushRemote(branch: String?): String? {
        val destination = branch?.let { configValue("branch.$it.pushRemote") }
            ?: configValue("remote.pushDefault")
            ?: branch?.let { configValue("branch.$it.remote") }
            ?: remoteNames().let { it.singleOrNull() ?: it.find { name -> name == "origin" } }
        return destination?.ifEmpty { null }
    }

    // An explicitly empty value stops lookup. Only an absent key permits fallback.
    private fun configValue(key: String): String? = try {
        runProcess(listOf("git", "config", "--get", key)).removeSuffix("\n")
    } catch (error: GitException) {
        if (error.exitCode == 1 && error.stderr.isEmpty()) null else throw error
    }

    @InternalToolsApi
    fun remoteNames() = runProcess(listOf("git", "remote")).lines().filter(String::isNotEmpty)

    @InternalToolsApi
    fun advertisedTags(remote: String, timeoutMillis: Int = 30_000): List<TagObject> {
        val args = listOf("git", "ls-remote", "--tags", "--", remote)
        commandLogger?.invoke(args.joinToString(" "))
        val nonInteractive = env + mapOf(
            "GIT_TERMINAL_PROMPT" to "0",
            "GIT_ASKPASS" to "false",
            "GCM_INTERACTIVE" to "never",
            "SSH_ASKPASS_REQUIRE" to "never",
            "GIT_SSH_COMMAND" to "ssh -o BatchMode=yes -o StrictHostKeyChecking=yes",
            "LC_ALL" to "C",
        )
        val output = runPublisher(args, workingDirectory, nonInteractive, timeoutMillis)
        val refs = output.lineSequence().filter(String::isNotEmpty).associate { line ->
            val (id, ref) = line.split('\t')
            require(ref.startsWith("refs/tags/") && id.isNotBlank())
            ref.removePrefix("refs/tags/") to id
        }
        return refs.mapNotNull { (name, id) ->
            if (name.endsWith("^{}")) null else TagObject(name, id, "$name^{}" in refs)
        }
    }

    @InternalToolsApi
    fun releaseTags(): List<ReleaseTag> = runProcess(
        listOf(
            "git",
            "tag",
            "--list",
            "--sort=refname",
            "--sort=-taggerdate",
            "--format=%(refname:strip=2)%09%(objectname)%09%(*objectname)%09%(taggerdate:iso-strict)%09%(objecttype)",
        ),
    ).lineSequence().filter(String::isNotEmpty).map { line ->
        val (name, id, target, date, type) = line.split('\t')
        ReleaseTag(
            ref = TagObject(name, id, type == "tag"),
            commitId = target.ifEmpty { id },
            dateTime = date.takeIf(String::isNotEmpty)?.let { Instant.parse(it) },
        )
    }.toList()

    fun listTags(): List<TagRef> = parseTagRefs(
        runProcess(
            listOf(
                "git",
                "--no-pager",
                "tag",
                "--list",
                "--sort=-taggerdate",
                "--format=%(refname:strip=2),%(*objectname),%(creatordate:iso-strict)",
            ),
        ),
    )

    fun listAllTagNames(): List<String> = runProcess(
        listOf(
            "git",
            "--no-pager",
            "tag",
            "--list",
        ),
    ).trim()
        .let { if (it.isEmpty()) emptyList() else it.split("\n") }

    private fun parseTagRefs(outputText: String): List<TagRef> {
        val output = outputText.split("\n").mapNotNull {
            val commaSplit = it.split(",")
            if (commaSplit.size >= 3) {
                TagRef(
                    name = commaSplit.subList(0, commaSplit.size - 2).joinToString(""),
                    commitId = commaSplit.reversed()[1],
                    dateTime = Instant.parse(commaSplit.last()),
                )
            } else {
                null
            }
        }
        return output
    }

    fun log(): List<CommitRef> = logInOrder(emptyList())

    @InternalToolsApi
    fun releaseHistory(): List<CommitRef> = logInOrder(listOf("--date-order"))

    private fun logInOrder(order: List<String>): List<CommitRef> = parseLog(
        runProcess(
            listOf(
                "git",
                "--no-pager",
                "log",
                "--format=$gitLogFormat",
            ) + order,
        ),
    )

    fun showTag(ref: String): TagRef? = runProcess(
        listOf(
            "git",
            "--no-pager",
            "tag",
            "--list",
            "--format=%(refname:strip=2),%(*objectname),%(creatordate:iso-strict)",
            "--points-at=$ref",
        ),
    ).let(::parseTagRefs)
        .firstOrNull()

    fun show(ref: String): CommitRef? = parseLog(
        runProcess(
            listOf(
                "git",
                "show",
                ref,
                "--format=$gitLogFormat",
                "--no-patch",
            ),
        ),
    ).firstOrNull()

    fun logWithRange(begin: String, end: String? = null): List<CommitRef> = parseLog(
        runProcess(
            listOf(
                "git",
                "--no-pager",
                "log",
                "--format=$gitLogFormat",
                begin,
            ) + if (end != null) listOf(end) else emptyList(),
        ),
    )

    private val commitSeparator = "--------!--------"
    private val gitLogFormat = "%H%n%ae%n%ce%n%aI%n%P%n%B%n$commitSeparator"

    private fun parseLog(outputText: String) = outputText
        .split("$commitSeparator\n")
        .filter(String::isNotBlank)
        .map { commitEntry ->
            val elements = commitEntry.split("\n")
            CommitRef(
                id = elements[0],
                authorEmail = elements[1],
                committerEmail = elements[2],
                dateTime = Instant.parse(elements[3]),
                parents = elements[4].split(" ").filter { it.isNotEmpty() },
                fullMessage = elements.subList(5, elements.size).joinToString("\n"),
            )
        }

    fun status(): GitStatus = runProcess(
        listOf(
            "git",
            "status",
            "--porcelain=2",
            "--branch",
            "--ahead-behind",
        ),
    )
        .let { output ->
            val lines = output.split("\n")
            val head = lines.findByPrefix("# branch.head ")
            val upstream = lines.findByPrefix("# branch.upstream ")
            val (a, b) = lines.findByPrefix("# branch.ab ")
                ?.split(" ")
                ?.map { it.substring(1) }
                ?: listOf("-1", "-1")
            GitStatus(
                isClean = lines
                    .filterNot { it.startsWith("#") }
                    .filterNot(String::isBlank)
                    .isEmpty(),
                ahead = a.toInt(),
                behind = b.toInt(),
                head = head ?: "",
                upstream = upstream ?: "",
            )
        }

    private fun List<String>.findByPrefix(prefix: String) = find { it.startsWith(prefix) }?.substring(prefix.length)

    fun describe(abbrev: Int): String? = describe(abbrev, "HEAD")

    fun describe(abbrev: Int, ref: String): String? = runCatching {
        runProcess(listOf("git", "describe", "--abbrev=$abbrev", ref))
            .trim()
    }.getOrNull()

    fun init() {
        runProcess(listOf("git", "init"))
    }

    fun config(name: String, value: String) {
        runProcess(listOf("git", "config", name, value))
    }

    fun add(vararg files: String) {
        runProcess(listOf("git", "add") + files)
    }

    fun commit(
        message: String,
        authorName: String,
        authorEmail: String,
        committerName: String,
        committerEmail: String,
    ) {
        runProcess(
            args = listOf(
                "git",
                "commit",
                "--message=$message",
                "--allow-empty",
            ),
            env = mapOf(
                "GIT_AUTHOR_NAME" to authorName,
                "GIT_AUTHOR_EMAIL" to authorEmail,
                "GIT_COMMITTER_NAME" to committerName,
                "GIT_COMMITTER_EMAIL" to committerEmail,
            ),
        )
    }

    fun addRemote(name: String, url: String) {
        runProcess(listOf("git", "remote", "add", name, url))
    }

    fun fetch() {
        runProcess(listOf("git", "fetch"))
    }

    fun merge(branch: String, noCommit: Boolean, ffOnly: Boolean) {
        runProcess(
            listOf("git", "merge") + inlineFlag("--no-commit", noCommit) + inlineFlag("--ff-only", ffOnly) + listOf(
                branch,
            ),
        )
    }

    private fun inlineFlag(flag: String, enabled: Boolean) = (if (enabled) listOf(flag) else emptyList())

    fun checkout(branch: String, newBranch: Boolean = false) {
        runProcess(
            listOf("git", "checkout") + (if (newBranch) listOf("-b") else emptyList()) + listOf(
                branch,
            ),
        )
    }

    fun push(force: Boolean = false, upstream: String? = null, branch: String? = null) {
        runProcess(
            listOf(
                "git",
                "push",
            ) + (if (force) listOf("-f") else emptyList()) + (
                if (upstream != null) {
                    listOf(
                        "--set-upstream",
                        upstream,
                    )
                } else {
                    emptyList()
                }
                ) + if (branch != null) {
                listOf(branch)
            } else {
                emptyList()
            },
        )
    }

    fun setBranchUpstream(upstream: String, branch: String) {
        runProcess(listOf("git", "branch", "--set-upstream-to=$upstream", branch))
    }
}
