package com.cryptorodeo.prompts

import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightContext
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State that outlives any one screen. Only touch it inside [PromptsViewModel.withRepository],
 * which runs everything on one background thread.
 */
internal object AppState {
    private var repository: PromptRepository? = null

    /** The prompt on Home. Kept here so it is still there after the tool is closed and reopened. */
    var homePrompt: Prompt? = null

    fun repository(context: SealedLightContext): PromptRepository =
        repository ?: PromptRepository(
            builtinsText = String(context.readAsset("prompts.txt")),
            store = FileSharePromptStore(context.fileShare),
        ).also { repository = it }
}

@OptIn(ExperimentalCoroutinesApi::class)
private val promptsThread = Dispatchers.IO.limitedParallelism(1)

/** Base for every screen's view model: repository access, error handling, and a message line. */
abstract class PromptsViewModel(private val context: SealedLightContext) : LightViewModel<Unit>() {
    protected val _message = MutableStateFlow<String?>(null)

    /** A short note under the content, such as an error or "Already in your prompts." */
    val message: StateFlow<String?> = _message

    /** Runs [block] on the single thread that owns the repository and [AppState]. */
    protected suspend fun <T> withRepository(block: (PromptRepository) -> T): T =
        withContext(promptsThread) { block(AppState.repository(context)) }

    /** Starts [work]; if a file can't be read or written, shows [errorMessage] instead of crashing. */
    protected fun launchCatching(errorMessage: String, work: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                work()
            } catch (e: IOException) {
                _message.value = errorMessage
            }
        }
    }

    /** Clears the message, except a read error, which stays until a reload succeeds. */
    protected fun clearMessage() {
        if (_message.value != READ_ERROR_MESSAGE) _message.value = null
    }

    /** Shows or clears the read error after a reload, leaving any other message alone. */
    protected fun showReadResult(readFailed: Boolean) {
        if (readFailed) _message.value = READ_ERROR_MESSAGE
        else if (_message.value == READ_ERROR_MESSAGE) _message.value = null
    }
}
