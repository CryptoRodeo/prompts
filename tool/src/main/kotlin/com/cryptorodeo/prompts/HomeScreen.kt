package com.cryptorodeo.prompts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SealedLightContext
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.textentry.LightTextEditResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class HomeViewModel(context: SealedLightContext) : PromptsViewModel(context) {
    private val _prompt = MutableStateFlow<Prompt?>(null)
    val prompt: StateFlow<Prompt?> = _prompt

    private val _loaded = MutableStateFlow(false)

    /** False until the first load, so "all hidden" isn't shown before anything was read. */
    val loaded: StateFlow<Boolean> = _loaded

    /**
     * Runs whenever Home appears, including on return from the keyboard or another app. It keeps
     * the same prompt so the user can come back mid-write to re-read it.
     */
    override fun onScreenShow(screen: SimpleLightScreen<Unit>) = launchCatching(READ_ERROR_MESSAGE) {
        val (prompt, readFailed) = withRepository { repo ->
            repo.reload()
            AppState.homePrompt = repo.keepOrDraw(AppState.homePrompt)
            AppState.homePrompt to repo.readFailed
        }
        _prompt.value = prompt
        showReadResult(readFailed)
        _loaded.value = true
    }

    fun another() = launchCatching(READ_ERROR_MESSAGE) {
        clearMessage()
        _prompt.value = withRepository { repo -> repo.next().also { AppState.homePrompt = it } }
    }

    fun add(screen: SimpleLightScreen<Unit>) {
        screen.editText(title = "New prompt", text = "") { result ->
            if (result is LightTextEditResult.Submitted) save(result.text)
        }
    }

    private fun save(text: String) = launchCatching(SAVE_ERROR_MESSAGE) {
        clearMessage()
        val result = withRepository { repo ->
            repo.add(text).also { if (it is AddResult.Added) AppState.homePrompt = it.prompt }
        }
        when (result) {
            is AddResult.Added -> _prompt.value = result.prompt
            AddResult.Duplicate -> _message.value = DUPLICATE_MESSAGE
            AddResult.Blank -> Unit
        }
    }
}

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, HomeViewModel>(sealedActivity) {

    override val viewModelClass = HomeViewModel::class.java

    override fun createViewModel() = HomeViewModel(lightContext)

    @Composable
    override fun Content() {
        val prompt by viewModel.prompt.collectAsState()
        val message by viewModel.message.collectAsState()
        val loaded by viewModel.loaded.collectAsState()

        PromptsPage(title = "Prompts") {
            prompt?.let { PromptText(it) }
            if (prompt == null && loaded && message != READ_ERROR_MESSAGE) Note(EMPTY_MESSAGE)
            message?.let { Note(it) }
            ActionRow("ANOTHER") { viewModel.another() }
            ActionRow("ALL") { navigateTo(::AllPromptsScreen) }
            ActionRow("ADD") { viewModel.add(this@HomeScreen) }
        }
    }
}
