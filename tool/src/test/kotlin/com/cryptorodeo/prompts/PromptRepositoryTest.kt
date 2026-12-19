package com.cryptorodeo.prompts

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FakePromptStore(initial: Map<String, String> = emptyMap()) : PromptStore {
    val files = initial.toMutableMap()
    override fun txtFiles(): List<String> = files.keys.filter { it.endsWith(".txt") }.sorted()
    override fun read(name: String): String? = files[name]
    override fun write(name: String, text: String) {
        files[name] = text
    }
}

class PromptRepositoryTest {
    private val builtins =
        "# comment\n\nb001|Write about a door.\n  b002 |  Trim me  \r\n\nb003|Third one\n"

    private fun repo(files: Map<String, String> = emptyMap(), b: String = builtins) =
        PromptRepository(b, FakePromptStore(files))

    @Test
    fun builtinsParsedSkippingCommentsAndBlanks() {
        val all = repo().all()
        assertEquals(listOf("b001", "b002", "b003"), all.map { it.id })
        assertEquals("Trim me", all[1].text)
        assertTrue(all.none { it.isUser })
    }

    @Test
    fun userFilesReadAfterBuiltinsOrderedByFileThenLine() {
        val r = repo(mapOf("b.txt" to "b1\nb2", "a.txt" to "a1\n\n a2 "))
        val all = r.all()
        assertEquals(listOf("b001", "b002", "b003", "a1", "a2", "b1", "b2"), all.map { it.id.takeIf { id -> id.startsWith("b0") } ?: it.text })
        val a2 = all.first { it.text == "a2" }
        assertEquals("u:a.txt:2", a2.id)
        assertEquals("a.txt", a2.sourceFile)
        assertEquals(2, a2.line)
        assertTrue(a2.isUser)
    }

    @Test
    fun crlfAndBomStripped() {
        val r = repo(mapOf("my-prompts.txt" to "\uFEFFfirst\r\nsecond\r\n", "hidden.txt" to "\uFEFFb001\r\nb002\r\n"))
        assertEquals(listOf("b003", "first", "second"), r.all().map { it.id.takeIf { i -> i == "b003" } ?: it.text })
        assertEquals(listOf("b001", "b002"), r.hidden().map { it.id })
    }

    @Test
    fun hiddenTxtNotReadAsUserPrompts() {
        val r = repo(mapOf("hidden.txt" to "b001"))
        assertTrue(r.all().none { it.isUser })
        assertEquals(2, r.all().size)
    }

    @Test
    fun duplicatesKept() {
        val r = repo(mapOf("my-prompts.txt" to "same\nsame"))
        assertEquals(2, r.all().count { it.text == "same" })
    }

    @Test
    fun userLineLookingLikeBuiltinStaysUserText() {
        val r = repo(mapOf("my-prompts.txt" to "b001|x"))
        val p = r.all().last()
        assertTrue(p.isUser)
        assertEquals("b001|x", p.text)
    }

    @Test
    fun unknownAndJunkHiddenIgnored() {
        val r = repo(mapOf("hidden.txt" to "nope\n\n|||\n  b003  \n\u0000junk\nb003"))
        assertEquals(listOf("b003"), r.hidden().map { it.id })
        assertEquals(listOf("b001", "b002"), r.all().map { it.id })
    }

    @Test
    fun searchCaseInsensitiveSubstring() {
        val r = repo(mapOf("my-prompts.txt" to "A DOOR in the wall"))
        assertEquals(2, r.search("door").size)
        assertEquals(1, r.search("  TRIM ").size)
        assertEquals(0, r.search("zzz").size)
    }

    @Test
    fun blankSearchReturnsAll() {
        val r = repo()
        assertEquals(r.all(), r.search("   "))
        assertEquals(r.all(), r.search(""))
    }

    @Test
    fun reloadRereadsStore() {
        val store = FakePromptStore()
        val r = PromptRepository(builtins, store)
        assertEquals(3, r.all().size)
        store.write("my-prompts.txt", "new")
        assertEquals(3, r.all().size)
        r.reload()
        assertEquals(4, r.all().size)
    }

    // ---- Task 3: mutations ----

    private fun storeRepo(files: Map<String, String> = emptyMap()): Pair<FakePromptStore, PromptRepository> {
        val store = FakePromptStore(files)
        return store to PromptRepository(builtins, store)
    }

    @Test
    fun addCreatesFileAndReloads() {
        val (store, r) = storeRepo()
        val res = r.add("  My new prompt  ")
        assertTrue(res is AddResult.Added)
        assertEquals("My new prompt", (res as AddResult.Added).prompt.text)
        assertEquals("My new prompt\n", store.files["my-prompts.txt"])
        assertEquals("My new prompt", r.all().last().text)
    }

    @Test
    fun addAppendsPreservingContentAndMissingTrailingNewline() {
        val (store, r) = storeRepo(mapOf("my-prompts.txt" to "one\ntwo"))
        r.add("three")
        assertEquals("one\ntwo\nthree\n", store.files["my-prompts.txt"])
        r.add("four")
        assertEquals("one\ntwo\nthree\nfour\n", store.files["my-prompts.txt"])
    }

    @Test
    fun addRejectsBlank() {
        val (store, r) = storeRepo()
        assertEquals(AddResult.Blank, r.add("   \n "))
        assertTrue(store.files.isEmpty())
    }

    @Test
    fun addRejectsCaseInsensitiveDuplicates() {
        val (store, r) = storeRepo(mapOf("my-prompts.txt" to "Hello World\n", "hidden.txt" to "b002"))
        assertEquals(AddResult.Duplicate, r.add(" hello world "))
        assertEquals(AddResult.Duplicate, r.add("WRITE ABOUT A DOOR."))
        assertEquals(AddResult.Duplicate, r.add("trim me"))
        assertEquals("Hello World\n", store.files["my-prompts.txt"])
    }

    @Test
    fun deleteRemovesOnlyThatLine() {
        val (store, r) = storeRepo(mapOf("my-prompts.txt" to "a\n\nb\nc\n"))
        val b = r.all().first { it.text == "b" }
        assertTrue(r.delete(b))
        assertEquals("a\n\nc\n", store.files["my-prompts.txt"])
        assertEquals(listOf("a", "c"), r.all().filter { it.isUser }.map { it.text })
    }

    @Test
    fun deleteReturnsFalseAndReloadsWhenLineChanged() {
        val (store, r) = storeRepo(mapOf("my-prompts.txt" to "a\nb\n"))
        val b = r.all().first { it.text == "b" }
        store.files["my-prompts.txt"] = "x\ny\nb\n"
        assertFalse(r.delete(b))
        assertEquals("x\ny\nb\n", store.files["my-prompts.txt"])
        assertEquals(listOf("x", "y", "b"), r.all().filter { it.isUser }.map { it.text })
    }

    @Test
    fun deleteReturnsFalseWhenFileGoneOrShort() {
        val (store, r) = storeRepo(mapOf("my-prompts.txt" to "a\nb\n"))
        val b = r.all().first { it.text == "b" }
        store.files["my-prompts.txt"] = "a"
        assertFalse(r.delete(b))
        store.files.remove("my-prompts.txt")
        assertFalse(r.delete(b))
        assertTrue(r.all().none { it.isUser })
    }

    @Test
    fun deleteWorksWithBomAndCrlf() {
        val (store, r) = storeRepo(mapOf("my-prompts.txt" to "\uFEFFfirst\r\nsecond\r\n"))
        val first = r.all().first { it.isUser }
        assertEquals("u:my-prompts.txt:0", first.id)
        assertEquals(0, first.line)
        assertTrue(r.delete(first))
        assertEquals(listOf("second"), r.all().filter { it.isUser }.map { it.text })
        assertTrue(store.files["my-prompts.txt"]!!.contains("second"))
        assertFalse(store.files["my-prompts.txt"]!!.contains("first"))
    }

    @Test
    fun deleteAndHideRejectWrongKind() {
        val (_, r) = storeRepo(mapOf("my-prompts.txt" to "a"))
        val builtin = r.all().first { !it.isUser }
        val user = r.all().first { it.isUser }
        assertFailsWith<IllegalArgumentException> { r.delete(builtin) }
        assertFailsWith<IllegalArgumentException> { r.hide(user) }
        assertFailsWith<IllegalArgumentException> { r.restore(user) }
    }

    @Test
    fun hideAndRestoreRoundTrip() {
        val (store, r) = storeRepo()
        val b1 = r.all().first()
        r.hide(b1)
        r.hide(b1)
        assertEquals(listOf("b001"), r.hidden().map { it.id })
        assertTrue(r.all().none { it.id == "b001" })
        assertEquals(1, store.files["hidden.txt"]!!.lines().count { it == "b001" })
        r.restore(b1)
        assertTrue(r.hidden().isEmpty())
        assertTrue(r.all().any { it.id == "b001" })
    }

    @Test
    fun hiddenFileNameCaseInsensitive() {
        val (store, r) = storeRepo(mapOf("Hidden.txt" to "b001\n"))
        assertTrue(r.all().none { it.isUser })
        assertEquals(listOf("b001"), r.hidden().map { it.id })
        r.hide(r.all().first())
        assertEquals(setOf("Hidden.txt"), store.files.keys)
        assertEquals(listOf("b001", "b002"), r.hidden().map { it.id })
    }

    @Test
    fun addCollapsesInteriorLineBreaks() {
        val (store, r) = storeRepo(mapOf("my-prompts.txt" to "one\ntwo\n"))
        val res = r.add("  alpha \r\n\n  beta\rgamma\n ")
        assertTrue(res is AddResult.Added)
        val p = (res as AddResult.Added).prompt
        assertEquals("alpha beta gamma", p.text)
        assertEquals("one\ntwo\nalpha beta gamma\n", store.files["my-prompts.txt"])
        assertEquals("u:my-prompts.txt:2", p.id)
        assertEquals(2, p.line)
        assertEquals(p, r.all().last())
        assertEquals(AddResult.Duplicate, r.add("ALPHA\nBETA gamma"))
        assertTrue(r.delete(p))
        assertEquals("one\ntwo\n", store.files["my-prompts.txt"])
    }

    private fun drawRepo(files: Map<String, String> = emptyMap(), seed: Int = 42): Pair<FakePromptStore, PromptRepository> {
        val store = FakePromptStore(files)
        return store to PromptRepository(builtins, store, kotlin.random.Random(seed))
    }

    @Test
    fun drawsCoverEveryPromptWithoutRepeats() {
        val (_, r) = drawRepo(mapOf("my-prompts.txt" to "u1\nu2"))
        val n = r.all().size
        val drawn = (1..n).map { r.next()!!.id }
        assertEquals(n, drawn.toSet().size)
    }

    @Test
    fun bagRefillsAfterEmptyWithoutImmediateRepeat() {
        for (seed in 0..50) {
            val (_, r) = drawRepo(seed = seed)
            val n = r.all().size
            val first = (1..n).map { r.next()!!.id }
            val second = (1..n).map { r.next()!!.id }
            assertEquals(n, second.toSet().size)
            assertTrue(first.last() != second.first(), "repeat across refill, seed $seed")
        }
    }

    @Test
    fun singlePromptRepeatsAfterRefill() {
        val (_, r) = drawRepo(mapOf("hidden.txt" to "b001\nb002"))
        assertEquals("b003", r.next()!!.id)
        assertEquals("b003", r.next()!!.id)
    }

    @Test
    fun plainReloadDoesNotRefillBag() {
        val (_, r) = drawRepo()
        val a = r.next()!!.id
        r.reload()
        val b = r.next()!!.id
        r.reload()
        val c = r.next()!!.id
        assertEquals(3, setOf(a, b, c).size)
    }

    @Test
    fun bagRefillsWhenVisibleTextsChange() {
        val (store, r) = drawRepo()
        r.next()
        store.files["my-prompts.txt"] = "new one\n"
        r.reload()
        val rest = (1..4).map { r.next()!!.text }
        assertEquals(4, rest.toSet().size)
        assertTrue("new one" in rest)
    }

    @Test
    fun nextNullWhenNothingVisible() {
        val (_, r) = drawRepo(mapOf("hidden.txt" to "b001\nb002\nb003"))
        assertEquals(null, r.next())
        assertEquals(null, r.keepOrDraw(null))
    }

    @Test
    fun keepOrDrawKeepsExistingWithoutConsumingBag() {
        val (_, r) = drawRepo()
        val cur = r.all()[1]
        assertEquals(cur, r.keepOrDraw(cur))
        assertEquals(cur, r.keepOrDraw(cur))
        assertEquals(3, (1..3).map { r.next()!!.id }.toSet().size)
    }

    @Test
    fun keepOrDrawKeepsUserPromptAfterEarlierLineDeleted() {
        val store = FakePromptStore(mapOf("my-prompts.txt" to "one\ntwo\nthree\n"))
        val r = PromptRepository(builtins, store)
        val three = r.all().first { it.text == "three" }
        r.delete(r.all().first { it.text == "one" })
        val got = r.keepOrDraw(three)!!
        assertEquals("three", got.text)
        assertEquals(1, got.line)
        assertEquals("u:my-prompts.txt:1", got.id)
    }

    @Test
    fun keepOrDrawDuplicateUserTextsReturnsFirstMatch() {
        val r = repo(mapOf("my-prompts.txt" to "same\nsame\n"))
        val second = r.all().last { it.text == "same" }
        assertEquals(0, r.keepOrDraw(second)!!.line)
    }

    @Test
    fun keepOrDrawReplacesDeletedHiddenOrEditedPrompt() {
        val (store, r) = drawRepo(mapOf("my-prompts.txt" to "mine\nother"))
        val mine = r.all().first { it.text == "mine" }
        store.files["my-prompts.txt"] = "changed\nother"
        r.reload()
        val got = r.keepOrDraw(mine)!!
        assertTrue(got != mine && got in r.all())
        val b1 = r.all().first { it.id == "b001" }
        r.hide(b1)
        assertTrue(r.keepOrDraw(b1)!!.id != "b001")
        assertEquals(null, PromptRepository(builtins, FakePromptStore(mapOf("hidden.txt" to "b001\nb002\nb003"))).keepOrDraw(b1))
    }

    @Test
    fun unreadableUserFileIsSkippedAndFlagged() {
        val store = object : PromptStore {
            val files = mapOf("bad.txt" to "x1", "good.txt" to "g1", "hidden.txt" to "b001")
            override fun txtFiles() = files.keys.sorted()
            override fun read(name: String): String? =
                if (name == "bad.txt") throw IOException("boom") else files[name]
            override fun write(name: String, text: String) = Unit
        }
        val r = PromptRepository(builtins, store)
        assertEquals(listOf("b002", "b003", "g1"), r.all().map { it.id.takeIf { i -> i.startsWith("b0") } ?: it.text })
        assertTrue(r.readFailed)
    }

    @Test
    fun readFailedClearsAfterSuccessfulReload() {
        val r = repo(mapOf("a.txt" to "a1"))
        assertFalse(r.readFailed)
    }
}
