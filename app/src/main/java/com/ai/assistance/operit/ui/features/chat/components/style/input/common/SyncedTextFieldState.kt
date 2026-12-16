package com.ai.assistance.operit.ui.features.chat.components.style.input.common

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Bridges a [TextFieldValue] owner to a [TextFieldState]. Only state-based text fields
 * accept images committed by the IME.
 */
@Composable
fun rememberSyncedTextFieldState(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(value.text, value.selection)
    val latestOnChange by rememberUpdatedState(onValueChange)
    // Values sent upward but not yet echoed back, so a late echo can't undo newer typing.
    val pending = remember { ArrayDeque<Pair<String, TextRange>>() }

    LaunchedEffect(value.text, value.selection) {
        val length = value.text.length
        val selection = TextRange(
            value.selection.start.coerceIn(0, length),
            value.selection.end.coerceIn(0, length),
        )
        val echoed = pending.indexOf(value.text to value.selection)
        if (echoed >= 0) {
            repeat(echoed + 1) { pending.removeFirst() }
            return@LaunchedEffect
        }
        pending.clear()
        if (state.text.toString() != value.text || state.selection != selection) {
            state.edit {
                replace(0, this.length, value.text)
                this.selection = selection
            }
        }
    }

    val latestValue by rememberUpdatedState(value)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() to state.selection }
            .collect { (text, selection) ->
                if (text != latestValue.text || selection != latestValue.selection) {
                    pending.addLast(text to selection)
                    latestOnChange(TextFieldValue(text, selection))
                }
            }
    }
    return state
}
