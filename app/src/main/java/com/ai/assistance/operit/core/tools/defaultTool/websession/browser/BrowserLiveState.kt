package com.ai.assistance.operit.core.tools.defaultTool.websession.browser

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 聊天页“正在使用浏览器”卡片的数据。只在本机使用，不会发给模型。 */
internal object BrowserLiveState {
    data class State(
        val hasSession: Boolean = false,
        val title: String = "",
        val url: String = "",
        val runningTool: String? = null,
        val dismissed: Boolean = false
    )

    private val mutableState = MutableStateFlow(State())
    val state = mutableState.asStateFlow()

    fun begin(toolName: String) = mutableState.update { it.copy(runningTool = toolName, dismissed = false) }

    fun end() = mutableState.update { it.copy(runningTool = null) }

    fun dismiss() = mutableState.update { it.copy(dismissed = true) }

    fun page(hasSession: Boolean, title: String, url: String) =
        mutableState.update { it.copy(hasSession = hasSession, title = title, url = url) }
}
