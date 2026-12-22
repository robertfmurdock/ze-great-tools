package com.zegreatrob.tools

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest
import java.util.UUID

internal class CentralGroup(private val directory: File, private val service: CentralService) {
    private val start = directory.resolve("start")
    private val repository = directory.resolve("repository")
    private val close = directory.resolve("close")
    private val promote = directory.resolve("promote")

    fun submit(profile: String, stage: File, paths: List<String>) {
        service.requireCredentials()
        directory.mkdirs()
        val id = repositoryId(profile)
        when {
            promote.exists() -> checkState(id, "released")

            close.exists() -> release(id)

            else -> {
                checkState(id, "open")
                paths.forEachIndexed { index, path ->
                    val payload = stage.resolve(path).readBytes()
                    upload(id, index * 4, path, payload)
                    upload(id, index * 4 + 1, "$path.asc", stage.resolve("$path.asc").readBytes())
                    upload(id, index * 4 + 2, "$path.md5", payload.sum("MD5"))
                    upload(id, index * 4 + 3, "$path.sha1", payload.sum("SHA-1"))
                }
                close.save(id)
                service.transition("close", id, start.readText())
                release(id)
            }
        }
    }

    private fun repositoryId(profile: String): String {
        val id = when {
            repository.exists() -> repository.readText()

            start.exists() -> service.discover(profile, start.readText())

            else -> {
                start.save("selective-${UUID.randomUUID()}")
                service.start(profile, start.readText())
            }
        }
        require(id.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]*")))
        if (!repository.exists()) repository.save(id)
        return id
    }

    private fun upload(id: String, index: Int, path: String, bytes: ByteArray) {
        val intent = directory.resolve("upload-$index")
        if (intent.exists()) {
            check(intent.readText() == path && service.matches(id, path, bytes)) { "Conflicting upload $id/$path" }
        } else {
            intent.save(path)
            service.upload(id, path, bytes)
        }
    }

    private fun release(id: String) {
        checkState(id, "closed")
        promote.save(id)
        service.transition("promote", id, start.readText())
        checkState(id, "released")
    }

    private fun checkState(id: String, expected: String) {
        val actual = service.state(id)
        check(actual == expected) { "Repository $id is $actual, expected $expected. Check validation and deployment history." }
    }

    private fun ByteArray.sum(algorithm: String) = MessageDigest.getInstance(algorithm).digest(this).toHexString().toByteArray()
}

internal fun File.save(text: String) {
    val temp = File.createTempFile("pending", null, parentFile)
    FileOutputStream(temp).use {
        it.write(text.toByteArray())
        it.fd.sync()
    }
    Files.move(temp.toPath(), toPath(), ATOMIC_MOVE)
}
