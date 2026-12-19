package com.cryptorodeo.prompts

// Line handling for prompt files. Users edit these files on any computer, so they may start with
// a byte order mark and use any line ending. Edits keep every other line exactly as it was.

private const val BOM = "\uFEFF"
private val LINE_WITH_ENDING = Regex("[^\r\n]*(\r\n|\n|\r)|[^\r\n]+")

/** The lines of [text], whatever its line endings. Indexes match [removeLines]. */
internal fun linesOf(text: String?): List<String> =
    text?.removePrefix(BOM)?.split("\r\n", "\n", "\r").orEmpty()

/** [text] with [line] added as its new last line. */
internal fun appendLine(text: String?, line: String): String {
    val existing = text.orEmpty()
    val endsOpen = existing.isNotEmpty() && !existing.endsWith("\n") && !existing.endsWith("\r")
    return existing + (if (endsOpen) "\n" else "") + line + "\n"
}

/** [text] without the lines matching [shouldRemove]; everything else is left untouched. */
internal fun removeLines(text: String, shouldRemove: (index: Int, line: String) -> Boolean): String {
    val bom = if (text.startsWith(BOM)) BOM else ""
    return bom + LINE_WITH_ENDING.findAll(text.removePrefix(bom))
        .map { it.value }
        .filterIndexed { index, line -> !shouldRemove(index, line.trimEnd('\r', '\n')) }
        .joinToString("")
}
