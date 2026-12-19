package com.cryptorodeo.prompts

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SealedLightContext
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the All screen shows. [total] counts every visible prompt, not just the matches. */
data class PromptList(
    val matches: List<Prompt> = emptyList(),
    val total: Int = 0,
    val hiddenCount: Int = 0,
)

class AllPromptsViewModel(context: SealedLightContext) : PromptsViewModel(context) {
    private val _list = MutableStateFlow(PromptList())
    val list: StateFlow<PromptList> = _list

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) = refresh(reload = true)

    fun search(screen: SimpleLightScreen<Unit>) {
        screen.editText(title = "Search", text = _query.value) { result ->
            if (result is LightTextEditResult.Submitted) {
                _query.value = result.text.trim()
                refresh(reload = false)
            }
        }
    }

    fun clearSearch() {
        _query.value = ""
        refresh(reload = false)
    }

    private fun refresh(reload: Boolean) = launchCatching(READ_ERROR_MESSAGE) {
        val query = _query.value
        val (list, readFailed) = withRepository { repo ->
            if (reload) repo.reload()
            PromptList(repo.search(query), repo.all().size, repo.hidden().size) to repo.readFailed
        }
        _list.value = list
        if (reload) showReadResult(readFailed)
    }
}

class AllPromptsScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, AllPromptsViewModel>(sealedActivity) {

    override val viewModelClass = AllPromptsViewModel::class.java

    override fun createViewModel() = AllPromptsViewModel(lightContext)

    @Composable
    override fun Content() {
        val list by viewModel.list.collectAsState()
        val query by viewModel.query.collectAsState()
        val message by viewModel.message.collectAsState()

        PromptsPage(title = "All prompts (${list.total})", onBack = { goBack() }) {
            ActionRow("SEARCH") { viewModel.search(this@AllPromptsScreen) }
            if (query.isNotEmpty()) {
                LightText(
                    text = "Search: $query",
                    variant = LightTextVariant.Detail,
                    modifier = Modifier.padding(vertical = 0.5f.gridUnitsAsDp()),
                )
                ActionRow("CLEAR SEARCH") { viewModel.clearSearch() }
            }
            message?.let { Note(it) }
            list.matches.forEach { prompt ->
                PromptRow(prompt) { navigateTo({ PromptDetailScreen(it, prompt) }) }
            }
            if (query.isNotEmpty() && list.matches.isEmpty()) Note("No matches.")
            if (list.hiddenCount > 0) {
                ActionRow("Hidden (${list.hiddenCount})") { navigateTo(::HiddenPromptsScreen) }
            }
        }
    }
}
