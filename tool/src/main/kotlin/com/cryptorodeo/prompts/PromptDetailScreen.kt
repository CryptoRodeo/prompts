package com.cryptorodeo.prompts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SealedLightContext
import com.thelightphone.sdk.SimpleLightScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PromptDetailViewModel(
    context: SealedLightContext,
    private val prompt: Prompt,
) : PromptsViewModel(context) {
    private val _confirmingDelete = MutableStateFlow(false)
    val confirmingDelete: StateFlow<Boolean> = _confirmingDelete

    private val _done = MutableStateFlow(false)

    /** True once an action has succeeded; the screen is about to close. */
    val done: StateFlow<Boolean> = _done

    private var busy = false

    fun askDelete() {
        if (busy || _done.value) return
        clearMessage()
        _confirmingDelete.value = true
    }

    fun cancelDelete() {
        _confirmingDelete.value = false
    }

    fun hide(screen: SimpleLightScreen<Unit>) = act(screen) { it.hide(prompt); true }

    fun restore(screen: SimpleLightScreen<Unit>) = act(screen) { it.restore(prompt); true }

    fun delete(screen: SimpleLightScreen<Unit>) = act(screen) { it.delete(prompt) }

    /**
     * Runs one action and closes the screen. [action] returns false if the prompt changed on disk.
     * Taps while an action is running are ignored, so a double tap can't close two screens.
     */
    private fun act(screen: SimpleLightScreen<Unit>, action: (PromptRepository) -> Boolean) {
        if (busy || _done.value) return
        busy = true
        _message.value = null
        _confirmingDelete.value = false
        launchCatching(SAVE_ERROR_MESSAGE) {
            try {
                if (withRepository(action)) {
                    _done.value = true
                    screen.goBack()
                } else {
                    _message.value = CHANGED_MESSAGE
                }
            } finally {
                busy = false
            }
        }
    }
}

/** One prompt, with Hide, Restore or Delete. [isHidden] is true when opened from the Hidden list. */
class PromptDetailScreen(
    sealedActivity: SealedLightActivity,
    private val prompt: Prompt,
    private val isHidden: Boolean = false,
) : LightScreen<Unit, PromptDetailViewModel>(sealedActivity) {

    override val viewModelClass = PromptDetailViewModel::class.java

    override fun createViewModel() = PromptDetailViewModel(lightContext, prompt)

    @Composable
    override fun Content() {
        val confirmingDelete by viewModel.confirmingDelete.collectAsState()
        val message by viewModel.message.collectAsState()
        val done by viewModel.done.collectAsState()

        PromptsPage(title = "Prompt", onBack = { goBack() }) {
            PromptText(prompt)
            message?.let { Note(it) }
            when {
                done -> Unit
                confirmingDelete -> {
                    Note("Delete this prompt?")
                    ActionRow("YES") { viewModel.delete(this@PromptDetailScreen) }
                    ActionRow("NO") { viewModel.cancelDelete() }
                }
                prompt.isUser -> ActionRow("DELETE") { viewModel.askDelete() }
                isHidden -> ActionRow("RESTORE") { viewModel.restore(this@PromptDetailScreen) }
                else -> ActionRow("HIDE") { viewModel.hide(this@PromptDetailScreen) }
            }
        }
    }
}
