package com.cryptorodeo.prompts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

const val WRITE_FOOTER = "Write for 10 minutes. Keep your hand moving."
const val DUPLICATE_MESSAGE = "Already in your prompts."
const val EMPTY_MESSAGE = "All prompts are hidden. Restore some in All."
const val CHANGED_MESSAGE = "This prompt changed. Go back and try again."
const val SAVE_ERROR_MESSAGE = "Could not save. Try again."
const val READ_ERROR_MESSAGE = "Could not read your prompts."

/** The layout every screen shares: a title bar, with a back arrow if [onBack] is set, over a scrolling column. */
@Composable
internal fun PromptsPage(
    title: String,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val themeColors by LightThemeController.colors.collectAsState()
    LightTheme(colors = themeColors) {
        Column(Modifier.fillMaxSize().background(LightThemeTokens.colors.background)) {
            LightTopBar(
                leftButton = onBack?.let { LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = it) },
                center = LightTopBarCenter.Text(title),
                modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
            )
            LightScrollView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 1f.gridUnitsAsDp()),
                content = content,
            )
        }
    }
}

/** A prompt in large type, with the reminder to keep writing underneath. */
@Composable
internal fun PromptText(prompt: Prompt) {
    LightText(text = prompt.text, variant = LightTextVariant.Heading)
    LightText(
        text = WRITE_FOOTER,
        variant = LightTextVariant.Detail,
        modifier = Modifier.padding(top = 1f.gridUnitsAsDp()),
    )
}

@Composable
internal fun Note(text: String) {
    LightText(
        text = text,
        variant = LightTextVariant.Copy,
        modifier = Modifier.padding(top = 1f.gridUnitsAsDp()),
    )
}

@Composable
internal fun ActionRow(label: String, onClick: () -> Unit) {
    LightText(
        text = label,
        variant = LightTextVariant.Copy,
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(vertical = 0.75f.gridUnitsAsDp()),
    )
}

/** A prompt in a list; the user's own prompts are marked "Mine:". */
@Composable
internal fun PromptRow(prompt: Prompt, onClick: () -> Unit) =
    ActionRow(if (prompt.isUser) "Mine: ${prompt.text}" else prompt.text, onClick)
