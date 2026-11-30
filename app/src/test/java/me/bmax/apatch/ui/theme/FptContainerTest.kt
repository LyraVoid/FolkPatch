package me.bmax.apatch.ui.theme

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherOutputStream
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FptContainerTest {
    @Test
    fun roundTripsThemeJsonAndFlatResources() {
        val root = Files.createTempDirectory("fpt-roundtrip").toFile()
        try {
            val source = File(root, "source").apply { mkdirs() }
            val image = File(source, "background.webp").apply {
                writeBytes(byteArrayOf(1, 3, 5, 7, 9))
            }
            val json = JSONObject().put("meta_name", "Round trip")
            val bytes = FptContainer.write(json, mapOf(image.name to image))
            val target = File(root, "unpacked")

            val (restored, files) = FptContainer.read(ByteArrayInputStream(bytes), target)

            assertEquals("Round trip", restored.getString("meta_name"))
            assertEquals(setOf("background.webp"), files.keys)
            assertArrayEquals(image.readBytes(), files.getValue("background.webp").readBytes())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsUnsafeAndReservedEntryNames() {
        val root = Files.createTempDirectory("fpt-unsafe").toFile()
        try {
            val file = File(root, "payload").apply { writeText("data") }
            assertThrows(IllegalArgumentException::class.java) {
                FptContainer.write(JSONObject(), mapOf("../escape.png" to file))
            }
            assertThrows(IllegalArgumentException::class.java) {
                FptContainer.write(JSONObject(), mapOf("applied.json" to file))
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsContainerWithoutThemeJson() {
        val root = Files.createTempDirectory("fpt-missing-json").toFile()
        try {
            val bytes = encryptedZip(mapOf("background.webp" to "data".toByteArray()))
            assertThrows(IllegalStateException::class.java) {
                FptContainer.read(ByteArrayInputStream(bytes), File(root, "out"))
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsReservedControlEntryInsideContainer() {
        val root = Files.createTempDirectory("fpt-reserved").toFile()
        try {
            val bytes = encryptedZip(
                mapOf(
                    "theme.json" to "{}".toByteArray(),
                    "original.json" to "{}".toByteArray(),
                ),
            )
            assertThrows(IllegalArgumentException::class.java) {
                FptContainer.read(ByteArrayInputStream(bytes), File(root, "out"))
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun boundsCiphertextReads() {
        val input = BoundedInputStream(ByteArrayInputStream(ByteArray(32)), 10)
        assertThrows(IllegalArgumentException::class.java) {
            input.readBytes()
        }
    }

    private fun encryptedZip(entries: Map<String, ByteArray>): ByteArray {
        val key = SecretKeySpec(
            MessageDigest.getInstance("SHA-256")
                .digest("FolkPatchThemeSecretKey2025".toByteArray()),
            "AES",
        )
        val iv = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding").apply {
            init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(iv))
        }
        return ByteArrayOutputStream().also { output ->
            output.write(iv)
            CipherOutputStream(output, cipher).use { encrypted ->
                ZipOutputStream(encrypted).use { zip ->
                    entries.forEach { (name, bytes) ->
                        zip.putNextEntry(ZipEntry(name))
                        zip.write(bytes)
                        zip.closeEntry()
                    }
                }
            }
        }.toByteArray()
    }
}
