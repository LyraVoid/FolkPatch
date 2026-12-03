package me.bmax.apatch.data.backup

import java.io.File
import java.io.InputStream

sealed interface BackupContent {

    val sizeBytes: Long

    fun open(): InputStream

    class Bytes(private val bytes: ByteArray) : BackupContent {
        override val sizeBytes: Long get() = bytes.size.toLong()

        override fun open(): InputStream = bytes.inputStream()

        fun bytes(): ByteArray = bytes
    }

    class FileRef(private val file: File) : BackupContent {
        override val sizeBytes: Long get() = file.length()

        override fun open(): InputStream = file.inputStream()

        fun file(): File = file
    }
}

fun BackupContent.readBytes(): ByteArray = open().use { it.readBytes() }

fun BackupContent.sha256(): String = open().use { it.sha256() }
