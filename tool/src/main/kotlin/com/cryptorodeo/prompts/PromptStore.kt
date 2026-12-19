package com.cryptorodeo.prompts

import com.thelightphone.sdk.LightFileShare

/** The text files in the user's prompts folder. Names are relative to that folder. */
interface PromptStore {
    fun txtFiles(): List<String>

    /** The file's contents, or null if it doesn't exist. */
    fun read(name: String): String?

    fun write(name: String, text: String)
}

/**
 * The "prompts" folder of the LightOS file share: the folder the Tool Manager shows and backs up.
 * Writes are atomic, so a backup never sees a half-written file.
 */
class FileSharePromptStore(private val fileShare: LightFileShare) : PromptStore {
    override fun txtFiles(): List<String> =
        fileShare.list(FOLDER)
            .filter { it.isFile && it.name.endsWith(".txt", ignoreCase = true) }
            .map { it.name }
            .filterNot { it.startsWith(".") } // temp files from atomic writes

    override fun read(name: String): String? = fileShare.read("$FOLDER/$name") { it.readText() }

    override fun write(name: String, text: String) {
        fileShare.writeStream("$FOLDER/$name") { it.write(text.toByteArray()) }
    }

    private companion object {
        const val FOLDER = "prompts"
    }
}
