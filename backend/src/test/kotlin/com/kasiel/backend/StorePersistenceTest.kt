package com.kasiel.backend

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StorePersistenceTest {

    @Test
    fun `usuarios e mensagens sobrevivem ao reinicio`() {
        val file = Files.createTempFile("kasiel-state", ".json").toFile()
        val store = Store(file)

        val anderson = assertNotNull(store.findUser("u_anderson"))
        assertEquals("Anderson", anderson.name)
        store.sendMessage(
            anderson,
            "c_anderson_kaua",
            SendMessageRequest(clientMessageId = "persist-1", body = "Mensagem persistida"),
        )

        // Simula reinício do backend lendo o mesmo arquivo.
        val restarted = Store(file)
        assertEquals("Anderson", restarted.findUser("u_anderson")?.name)
        assertEquals("Kauã", restarted.findUser("u_kaua")?.name)

        val messages = restarted.messages(anderson, "c_anderson_kaua", 0, 0, 50)
        assertNotNull(messages)
        assertTrue(messages.items.any { it.body == "Mensagem persistida" })
    }
}
