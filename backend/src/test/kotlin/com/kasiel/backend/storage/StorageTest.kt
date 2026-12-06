package com.kasiel.backend.storage

import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LocalAttachmentStorageTest {

    @Test
    fun `grava e le bytes com content type`() = runBlocking {
        val dir = Files.createTempDirectory("kasiel-storage").toFile()
        val storage = LocalAttachmentStorage(dir)

        val targets = storage.targets("uploads/a.png", "image/png", "http://localhost:8085")
        assertEquals("http://localhost:8085/mock-upload/uploads/a.png", targets.uploadUrl)
        assertEquals(targets.uploadUrl, targets.downloadUrl)

        storage.put("uploads/a.png", byteArrayOf(1, 2, 3), "image/png")
        val stored = storage.get("uploads/a.png")
        assertContentEquals(byteArrayOf(1, 2, 3), stored?.bytes)
        assertEquals("image/png", stored?.contentType)

        // Reabrir o storage simula reinício do backend no mesmo diretório.
        val reopened = LocalAttachmentStorage(dir)
        val persisted = reopened.get("uploads/a.png")
        assertContentEquals(byteArrayOf(1, 2, 3), persisted?.bytes)

        storage.delete("uploads/a.png")
        assertEquals(null, storage.get("uploads/a.png"))
    }

    @Test
    fun `rejeita path traversal`(): Unit = runBlocking {
        val storage = LocalAttachmentStorage(Files.createTempDirectory("kasiel-storage").toFile())
        assertFailsWith<IllegalArgumentException> {
            storage.put("../fora.png", byteArrayOf(1), "image/png")
        }
    }
}

class StorageFactoryTest {

    @Test
    fun `padrao e local em disco`() {
        val storage = StorageFactory.fromEnv(emptyMap())
        assertEquals("local", storage.mode)
    }

    @Test
    fun `s3 exige configuracao`() {
        assertFailsWith<IllegalStateException> {
            StorageFactory.fromEnv(mapOf("STORAGE_MODE" to "s3"))
        }
    }
}
