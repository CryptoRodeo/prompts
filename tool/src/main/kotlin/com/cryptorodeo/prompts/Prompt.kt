package com.cryptorodeo.prompts

/**
 * A writing prompt.
 *
 * Built-in prompts keep the fixed ID from prompts.txt (e.g. "b001"). The user's own prompts are
 * identified by where they were read from: [sourceFile] and the 0-based [line] in it.
 */
data class Prompt(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val sourceFile: String? = null,
    val line: Int? = null,
)
