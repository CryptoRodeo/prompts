package com.cryptorodeo.prompts

import java.io.IOException
import kotlin.random.Random

sealed interface AddResult {
    data class Added(val prompt: Prompt) : AddResult
    data object Duplicate : AddResult
    data object Blank : AddResult
}

/**
 * Everything the app knows about prompts: the built-ins, the user's .txt files, which built-ins
 * are hidden (hidden.txt), and random draws. Plain Kotlin with no Android code, and not
 * thread-safe: the app only calls it through [PromptsViewModel.withRepository].
 */
class PromptRepository(
    builtinsText: String,
    private val store: PromptStore,
    random: Random = Random.Default,
) {
    private val builtins = parseBuiltins(builtinsText)
    private val bag = ShuffleBag(random)
    private var visible = emptyList<Prompt>()
    private var hiddenBuiltins = emptyList<Prompt>()

    /** True when the last [reload] had to skip a file it couldn't read. */
    var readFailed = false
        private set

    init {
        reload()
    }

    /** Visible built-ins in file order, then the user's prompts by file name and line. */
    fun all(): List<Prompt> = visible

    fun hidden(): List<Prompt> = hiddenBuiltins

    fun search(query: String): List<Prompt> {
        val words = query.trim()
        return if (words.isEmpty()) visible else visible.filter { it.text.contains(words, ignoreCase = true) }
    }

    /** Re-reads the user's files, which may have changed through the Tool Manager. */
    fun reload() {
        readFailed = false
        val hiddenIds = linesOf(readOrSkip(hiddenFile())).map { it.trim() }.toSet()
        val userPrompts = store.txtFiles()
            .filterNot { it.isHiddenFile() }
            .sorted()
            .flatMap { file -> parseUserFile(file, readOrSkip(file)) }
        hiddenBuiltins = builtins.filter { it.id in hiddenIds }
        visible = builtins.filter { it.id !in hiddenIds } + userPrompts
    }

    fun next(): Prompt? = bag.draw(visible)

    /**
     * [current] again (as freshly loaded) if it is still visible, otherwise the next random prompt.
     * User prompts are matched by file and text, since their line moves when earlier lines go.
     */
    fun keepOrDraw(current: Prompt?): Prompt? =
        current?.let { visible.firstOrNull { prompt -> prompt.isSameAs(it) } } ?: next()

    /** Saves [text] as one line in my-prompts.txt, unless it is blank or already a prompt. */
    fun add(text: String): AddResult {
        val oneLine = text.replace(LINE_BREAKS, " ").trim()
        if (oneLine.isEmpty()) return AddResult.Blank
        if ((visible + hiddenBuiltins).any { it.text.equals(oneLine, ignoreCase = true) }) {
            return AddResult.Duplicate
        }
        store.write(USER_FILE, appendLine(store.read(USER_FILE), oneLine))
        reload()
        return AddResult.Added(visible.last { it.sourceFile == USER_FILE && it.text == oneLine })
    }

    /**
     * Deletes a user prompt. Returns false and changes nothing if its line no longer holds that
     * prompt, e.g. because the file was edited on a computer since it was loaded.
     */
    fun delete(prompt: Prompt): Boolean {
        require(prompt.isUser) { "Only user prompts can be deleted" }
        val file = requireNotNull(prompt.sourceFile)
        val line = requireNotNull(prompt.line)
        val text = store.read(file)
        if (text == null || linesOf(text).getOrNull(line)?.trim() != prompt.text) {
            reload()
            return false
        }
        store.write(file, removeLines(text) { index, _ -> index == line })
        reload()
        return true
    }

    fun hide(prompt: Prompt) {
        require(!prompt.isUser) { "Only built-in prompts can be hidden" }
        val file = hiddenFile()
        val text = store.read(file)
        if (linesOf(text).none { it.trim() == prompt.id }) store.write(file, appendLine(text, prompt.id))
        reload()
    }

    fun restore(prompt: Prompt) {
        require(!prompt.isUser) { "Only built-in prompts can be restored" }
        val file = hiddenFile()
        val text = store.read(file)
        if (text != null) {
            val updated = removeLines(text) { _, line -> line.trim() == prompt.id }
            if (updated != text) store.write(file, updated)
        }
        reload()
    }

    private fun readOrSkip(file: String): String? =
        try {
            store.read(file)
        } catch (e: IOException) {
            readFailed = true
            null
        }

    /** hidden.txt as it is actually spelled in the folder, e.g. "Hidden.txt". */
    private fun hiddenFile(): String = store.txtFiles().firstOrNull { it.isHiddenFile() } ?: HIDDEN_FILE

    private fun String.isHiddenFile() = equals(HIDDEN_FILE, ignoreCase = true)

    private fun Prompt.isSameAs(other: Prompt): Boolean =
        text == other.text && if (other.isUser) isUser && sourceFile == other.sourceFile else id == other.id

    private companion object {
        const val HIDDEN_FILE = "hidden.txt"
        const val USER_FILE = "my-prompts.txt"
        val LINE_BREAKS = Regex("\\s*[\\r\\n]+\\s*")
    }
}

/** Built-ins are "ID|text" lines; blank lines and # comments are skipped. */
private fun parseBuiltins(text: String): List<Prompt> =
    linesOf(text)
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { line ->
            val id = line.substringBefore('|', missingDelimiterValue = "").trim()
            val prompt = line.substringAfter('|', missingDelimiterValue = "").trim()
            if (id.isEmpty() || prompt.isEmpty()) null else Prompt(id, prompt, isUser = false)
        }

/** Every non-blank line of a user file is a prompt, taken exactly as written. */
private fun parseUserFile(file: String, text: String?): List<Prompt> =
    linesOf(text).mapIndexedNotNull { line, raw ->
        val prompt = raw.trim()
        if (prompt.isEmpty()) null
        else Prompt("u:$file:$line", prompt, isUser = true, sourceFile = file, line = line)
    }
