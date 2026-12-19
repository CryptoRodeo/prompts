package com.cryptorodeo.prompts

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

class BuiltinPromptsTest {
    private val file = File("src/main/assets/prompts.txt")

    private fun rawBytes(): ByteArray {
        if (!file.isFile) fail("Built-in prompts not found at ${file.absolutePath}")
        return file.readBytes()
    }

    private fun loaded(): List<Prompt> =
        PromptRepository(String(rawBytes(), Charsets.US_ASCII), FakePromptStore()).all()

    @Test
    fun fileIsAsciiOnly() {
        rawBytes().forEachIndexed { i, b ->
            assertTrue(b.toInt() and 0xFF < 0x80, "Non-ASCII byte 0x%02x at offset %d".format(b, i))
        }
    }

    @Test
    fun loadsExactly100PromptsWithIdsInOrder() {
        val prompts = loaded()
        assertEquals(100, prompts.size)
        val expected = (1..100).map { "b%03d".format(it) }
        assertEquals(expected, prompts.map { it.id })
        assertEquals(100, prompts.map { it.id }.toSet().size)
        prompts.forEach { assertFalse(it.isUser, "${it.id} should be built-in") }
    }

    @Test
    fun textsAreNonEmptyAndShort() {
        loaded().forEach {
            assertTrue(it.text.isNotBlank(), "${it.id} has empty text")
            assertTrue(it.text.length < 100, "${it.id} is ${it.text.length} chars")
            assertFalse(it.text.contains('|'), "${it.id} contains '|'")
        }
    }

    @Test
    fun textsAreUnique() {
        val texts = loaded().map { it.text.lowercase() }
        assertEquals(texts.size, texts.toSet().size, "Duplicate prompt text")
    }
}
