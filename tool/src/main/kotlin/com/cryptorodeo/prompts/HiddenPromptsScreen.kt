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

class HiddenPromptsViewModel(context: SealedLightContext) : PromptsViewModel(context) {
    private val _hidden = MutableStateFlow<List<Prompt>?>(null)

    /** The hidden built-ins, or null until they have been loaded. */
    val hidden: StateFlow<List<Prompt>?> = _hidden

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) = launchCatching(READ_ERROR_MESSAGE) {
        val (hidden, readFailed) = withRepository { repo ->
            repo.reload()
            repo.hidden() to repo.readFailed
        }
        _hidden.value = hidden
        showReadResult(readFailed)
    }
}

class HiddenPromptsScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, HiddenPromptsViewModel>(sealedActivity) {

    override val viewModelClass = HiddenPromptsViewModel::class.java

    override fun createViewModel() = HiddenPromptsViewModel(lightContext)

    @Composable
    override fun Content() {
        val hidden by viewModel.hidden.collectAsState()
        val message by viewModel.message.collectAsState()

        PromptsPage(title = "Hidden (${hidden?.size ?: 0})", onBack = { goBack() }) {
            message?.let { Note(it) }
            if (hidden?.isEmpty() == true && message == null) Note("Nothing hidden.")
            hidden?.forEach { prompt ->
                PromptRow(prompt) { navigateTo({ PromptDetailScreen(it, prompt, isHidden = true) }) }
            }
        }
    }
}
