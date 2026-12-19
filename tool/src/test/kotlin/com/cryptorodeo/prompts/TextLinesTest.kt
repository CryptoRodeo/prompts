package com.cryptorodeo.prompts

import kotlin.test.Test
import kotlin.test.assertEquals

class TextLinesTest {
    private val windowsFile = "\uFEFFone\r\n\r\nthree\r\nfour"

    @Test
    fun linesIgnoreBomAndLineEndings() {
        assertEquals(listOf("one", "", "three", "four"), linesOf(windowsFile))
        assertEquals(emptyList(), linesOf(null))
    }

    @Test
    fun removeLinesCountsLinesTheSameWayAsLinesOf() {
        assertEquals("\uFEFFone\r\nthree\r\nfour", removeLines(windowsFile) { i, _ -> i == 1 })
        assertEquals("\uFEFFone\r\n\r\nfour", removeLines(windowsFile) { i, _ -> i == 2 })
        assertEquals("\uFEFFone\r\n\r\nthree\r\n", removeLines(windowsFile) { i, _ -> i == 3 })
    }

    @Test
    fun removeLinesMatchesOnLineTextWithoutItsEnding() {
        assertEquals("a\r\nc", removeLines("a\r\nb\r\nc") { _, line -> line == "b" })
        assertEquals("a\rc", removeLines("a\rb\rc") { _, line -> line == "b" })
    }

    @Test
    fun appendLineStartsANewLineOnlyWhenNeeded() {
        assertEquals("x\n", appendLine(null, "x"))
        assertEquals("a\nx\n", appendLine("a", "x"))
        assertEquals("a\r\nx\n", appendLine("a\r\n", "x"))
    }
}
