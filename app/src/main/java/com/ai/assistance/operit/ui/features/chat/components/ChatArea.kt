package com.ai.assistance.operit.ui.features.chat.components

import android.os.SystemClock
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import android.content.Intent
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ai.assistance.operit.R
import com.ai.assistance.operit.data.model.AiReference
import com.ai.assistance.operit.data.model.ChatMessage
import com.ai.assistance.operit.data.model.ChatMessageDisplayMode
import com.ai.assistance.operit.data.model.ChatMessageLocatorPreview

import androidx.compose.ui.window.PopupProperties

import androidx.compose.material.icons.filled.AutoFixHigh

import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.ui.draw.alpha
import com.ai.assistance.operit.api.chat.llmprovider.MediaLinkParser
import com.ai.assistance.operit.plugins.chatmessage.ChatMessageMenuDialogRequest
import com.ai.assistance.operit.plugins.chatmessage.ChatMessageMenuItemDefinition
import com.ai.assistance.operit.plugins.chatmessage.ChatMessageMenuItemParams
import com.ai.assistance.operit.plugins.chatmessage.ChatMessageMenuItemRegistry
import com.ai.assistance.operit.ui.common.composedsl.ToolPkgComposeDslDialogHost
import com.ai.assistance.operit.ui.common.icons.MaterialIconNameResolver
import com.ai.assistance.operit.ui.common.markdown.LocalMessageTextSelection
import com.ai.assistance.operit.ui.common.markdown.MessageTextSelection
import com.ai.assistance.operit.ui.common.markdown.markdownToPlainTextForCopy
import com.ai.assistance.operit.ui.features.chat.components.style.cursor.CursorStyleChatMessage
import com.ai.assistance.operit.ui.features.chat.components.style.bubble.BubbleImageStyleConfig
import com.ai.assistance.operit.ui.features.chat.components.style.bubble.BubbleStyleChatMessage
import com.ai.assistance.operit.ui.theme.LocalThemePreferenceSnapshot
import com.ai.assistance.operit.util.AppLogger
import com.ai.assistance.operit.util.ChatMarkupRegex
import com.ai.assistance.operit.util.LatexMathMlConverter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 清理复制文本中的内部标记，保留Markdown格式和纯文本内容
 */
internal fun cleanMessageContentForCopy(content: String): String {
    return content
        // Provider元数据必须保留在消息中供后续轮次使用，但不能暴露在复制内容中
        .let(ChatMarkupRegex::removeGeminiThoughtSignatureMeta)
        .let(ChatMarkupRegex::removeOpenAiResponsesProtocolMeta)
        // 移除状态标签
        .replace(ChatMarkupRegex.statusTag, "")
        .replace(ChatMarkupRegex.statusSelfClosingTag, "")
        // 移除思考标签（包括 <think> 和 <thinking>）
        .replace(ChatMarkupRegex.thinkTag, "")
        .replace(ChatMarkupRegex.thinkSelfClosingTag, "")
        // 移除搜索来源标签
        .replace(ChatMarkupRegex.searchTag, "")
        .replace(ChatMarkupRegex.searchSelfClosingTag, "")
        // 移除工具标签
        .replace(ChatMarkupRegex.toolTag, "")
        .replace(ChatMarkupRegex.toolSelfClosingTag, "")
        // 移除工具结果标签
        .replace(ChatMarkupRegex.toolResultTag, "")
        .replace(ChatMarkupRegex.toolResultSelfClosingTag, "")
        // 移除emotion标签
        .replace(ChatMarkupRegex.emotionTag, "")
        // 移除附件与工作区上下文
        .replace(ChatMarkupRegex.workspaceAttachmentTag, "")
        .replace(ChatMarkupRegex.attachmentTag, "")
        .replace(ChatMarkupRegex.attachmentSelfClosingTag, "")
        // 移除多媒体链接标签
        .let(MediaLinkParser::removeImageLinks)
        .let(MediaLinkParser::removeMediaLinks)
        .trim()
}

/** 保留结构化标记用于复制，同时移除供应商协议元数据。 */
internal fun cleanMessageContentForXmlCopy(content: String): String {
    return content
        .let(ChatMarkupRegex::removeGeminiThoughtSignatureMeta)
        .let(ChatMarkupRegex::removeOpenAiResponsesProtocolMeta)
        .trim()
}

internal data class MessageCopyContent(
    val markdownSource: String,
    val xmlSource: String,
)

internal suspend fun buildSelectedMessagesPlainText(
    messages: List<ChatMessage>,
    markdownToPlainText: suspend (String) -> String,
): String {
    return messages
        .filter { message -> message.sender == "user" || message.sender == "ai" }
        .filterNot(::isHiddenUserPlaceholder)
        .mapNotNull { message ->
            markdownToPlainText(cleanMessageContentForCopy(message.content))
                .trim()
                .takeIf(String::isNotEmpty)
        }
        .joinToString("\n\n")
}

private fun isHiddenUserPlaceholder(message: ChatMessage): Boolean {
    return message.sender == "user" &&
        message.displayMode == ChatMessageDisplayMode.HIDDEN_PLACEHOLDER
}

enum class ChatStyle {
    CURSOR,
    BUBBLE
}

@Composable
fun ChatArea(
    chatHistory: List<ChatMessage>,
    currentChatId: String,
    scrollState: ScrollState,
    aiReferences: List<AiReference> = emptyList(),
    isLoading: Boolean,
    enableDialogs: Boolean = true,
    userMessageColor: Color,
    aiMessageColor: Color,
    userTextColor: Color,
    aiTextColor: Color,
    systemMessageColor: Color,
    systemTextColor: Color,
    thinkingBackgroundColor: Color,
    thinkingTextColor: Color,
    hasBackgroundImage: Boolean = false,
    modifier: Modifier = Modifier,
    onSelectMessageToEdit: ((Int, ChatMessage, String) -> Unit)? = null,
    onCopyMessage: ((ChatMessage) -> Unit)? = null,
    onDeleteMessage: ((Int) -> Unit)? = null,
    onDeleteCurrentMessageVariant: ((Int) -> Unit)? = null,
    onDeleteMessagesFrom: ((Int) -> Unit)? = null,
    onRollbackToMessage: ((Int) -> Unit)? = null, // 回滚到指定消息的回调
    onRegenerateMessage: ((Int) -> Unit)? = null,
    onSwitchMessageVariant: ((Int, Int) -> Unit)? = null,
    onSpeakMessage: ((String) -> Unit)? = null, // 添加朗读回调参数
    onAutoReadMessage: ((String) -> Unit)? = null, // 添加自动朗读回调参数
    onReplyToMessage: ((ChatMessage) -> Unit)? = null, // 添加回复回调参数
    onToggleFavoriteMessage: ((Long, Boolean) -> Unit)? = null,
    onCreateBranch: ((Long) -> Unit)? = null, // 添加创建分支回调参数
    onInsertSummary: ((ChatMessage) -> Unit)? = null, // 添加插入总结回调参数
    onMentionRoleFromAvatar: ((String) -> Unit)? = null, // 长按角色头像提及
    autoScrollToBottom: Boolean = true,
    onAutoScrollToBottomChange: ((Boolean) -> Unit)? = null,
    hasOlderDisplayHistory: Boolean = false,
    hasNewerDisplayHistory: Boolean = false,
    isLoadingDisplayWindow: Boolean = false,
    onLoadOlderDisplayWindow: (() -> Unit)? = null,
    onLoadNewerDisplayWindow: (() -> Unit)? = null,
    onShowLatestDisplayWindow: (() -> Unit)? = null,
    loadMessageLocatorEntries: (suspend (String, String) -> List<ChatMessageLocatorPreview>)? = null,
    onRevealMessageForLocator: (suspend (Long) -> Boolean)? = null,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    chatStyle: ChatStyle = ChatStyle.CURSOR, // 新增参数，默认为CURSOR风格
    cursorUserBubbleLiquidGlass: Boolean = false,
    cursorUserBubbleWaterGlass: Boolean = false,
    bubbleUserBubbleLiquidGlass: Boolean = false,
    bubbleUserBubbleWaterGlass: Boolean = false,
    bubbleAiBubbleLiquidGlass: Boolean = false,
    bubbleAiBubbleWaterGlass: Boolean = false,
    isMultiSelectMode: Boolean = false, // 是否处于多选模式
    selectedMessageIndices: Set<Int> = emptySet(), // 已选中的消息索引集合
    onToggleMultiSelectMode: ((Int?) -> Unit)? = null, // 切换多选模式的回调，可传入要初始选中的消息索引
    onToggleMessageSelection: ((Int) -> Unit)? = null, // 切换消息选中状态的回调
    horizontalPadding: Dp = 16.dp, // 水平内边距，可自定义
    bubbleUserImageStyle: BubbleImageStyleConfig? = null,
    bubbleAiImageStyle: BubbleImageStyleConfig? = null,
    bubbleUserRoundedCornersEnabled: Boolean = true,
    bubbleAiRoundedCornersEnabled: Boolean = true,
    bubbleUserContentPaddingLeft: Float = 12f,
    bubbleUserContentPaddingRight: Float = 12f,
    bubbleAiContentPaddingLeft: Float = 12f,
    bubbleAiContentPaddingRight: Float = 12f,
    showChatFloatingDotsAnimation: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val themeSnapshot = LocalThemePreferenceSnapshot.current
    val showMessageTokenStats = themeSnapshot.showMessageTokenStats
    val showMessageTimingStats = themeSnapshot.showMessageTimingStats
    val showMessageTokenSpeed = themeSnapshot.showMessageTokenSpeed
    val showMessageTimestamp = themeSnapshot.showMessageTimestamp
    var viewportHeightPx by remember { mutableStateOf(0) }
    val messageAnchors = remember(currentChatId) { mutableStateMapOf<Long, ChatScrollMessageAnchor>() }
    var pendingJumpToMessageTimestamp by remember(currentChatId) { mutableStateOf<Long?>(null) }
    // true = pending jump was scheduled by streaming auto-follow (not by an explicit user jump)
    var pendingJumpIsAutoFollow by remember(currentChatId) { mutableStateOf(false) }
    val isUserDragging by scrollState.interactionSource.collectIsDraggedAsState()
    val latestAutoScrollToBottom by rememberUpdatedState(autoScrollToBottom)
    LaunchedEffect(isUserDragging) {
        // A drag gesture always wins over a queued auto-follow jump; otherwise the queued
        // jump fires right after the finger is lifted and snaps the list back to bottom.
        if (isUserDragging && pendingJumpIsAutoFollow) {
            pendingJumpToMessageTimestamp = null
            pendingJumpIsAutoFollow = false
        }
    }
    val lastMessage = chatHistory.lastOrNull()
    val pendingTargetAnchor =
        pendingJumpToMessageTimestamp?.let { targetTimestamp -> messageAnchors[targetTimestamp] }
    var hasLastAiMessageStartedStreaming by remember(lastMessage?.timestamp) {
        mutableStateOf(lastMessage?.run { sender == "ai" && content.isNotBlank() } == true)
    }

    val messagesCount = chatHistory.size
    LaunchedEffect(currentChatId, chatHistory.isEmpty()) {
        if (chatHistory.isEmpty()) {
            pendingJumpToMessageTimestamp = null
            pendingJumpIsAutoFollow = false
        }
    }

    val lastMessageContentLength = lastMessage?.content?.length
    LaunchedEffect(
        autoScrollToBottom,
        messagesCount,
        hasNewerDisplayHistory,
        isLoadingDisplayWindow,
        lastMessageContentLength,
    ) {
        if (
            autoScrollToBottom &&
                hasNewerDisplayHistory &&
                !isLoadingDisplayWindow &&
                onShowLatestDisplayWindow != null
        ) {
            onShowLatestDisplayWindow.invoke()
        } else if (autoScrollToBottom && messagesCount > 0 && !isUserDragging) {
            pendingJumpIsAutoFollow = true
            pendingJumpToMessageTimestamp = lastMessage?.timestamp
        }
    }

    LaunchedEffect(
        pendingJumpToMessageTimestamp,
        messagesCount,
        chatHistory.firstOrNull()?.timestamp,
        chatHistory.lastOrNull()?.timestamp,
        pendingTargetAnchor,
        scrollState.maxValue,
    ) {
        val targetTimestamp = pendingJumpToMessageTimestamp ?: return@LaunchedEffect
        val targetIndex = chatHistory.indexOfFirst { it.timestamp == targetTimestamp }
        if (targetIndex < 0) {
            return@LaunchedEffect
        }

        val targetAnchor = pendingTargetAnchor ?: return@LaunchedEffect
        if (pendingJumpIsAutoFollow) {
            if (!latestAutoScrollToBottom || isUserDragging) {
                // User scrolled away (or is holding the list): drop the stale follow jump
                pendingJumpToMessageTimestamp = null
                pendingJumpIsAutoFollow = false
                return@LaunchedEffect
            }
        } else {
            val isActualLatestMessage =
                targetIndex == messagesCount - 1 && !hasNewerDisplayHistory
            onAutoScrollToBottomChange?.invoke(isActualLatestMessage)
        }

        if (targetIndex == messagesCount - 1) {
            scrollState.animateScrollTo(scrollState.maxValue)
        } else {
            val targetOffset =
                targetAnchor.absoluteTopPx.roundToInt().coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(targetOffset)
        }
        pendingJumpToMessageTimestamp = null
        pendingJumpIsAutoFollow = false
    }

    LaunchedEffect(lastMessage?.timestamp, lastMessage?.contentStream) {
        val lastAiMessageHasStaticContent =
            lastMessage?.let { it.sender == "ai" && it.content.isNotBlank() } == true
        hasLastAiMessageStartedStreaming = lastAiMessageHasStaticContent

        val shouldAwaitFirstChunk =
            lastMessage?.let {
                it.sender == "ai" && it.content.isBlank() && it.contentStream != null
            } == true
        val stream = lastMessage?.contentStream

        if (!lastAiMessageHasStaticContent && shouldAwaitFirstChunk && stream != null) {
            stream.collect { chunk ->
                if (!hasLastAiMessageStartedStreaming && chunk.isNotEmpty()) {
                    hasLastAiMessageStartedStreaming = true
                }
            }
        }
    }

    LaunchedEffect(
        messagesCount,
        chatHistory.firstOrNull()?.timestamp,
        chatHistory.lastOrNull()?.timestamp,
    ) {
        val visibleTimestamps = chatHistory.mapTo(mutableSetOf()) { it.timestamp }
        messageAnchors.keys
            .toList()
            .filterNot { it in visibleTimestamps }
            .forEach(messageAnchors::remove)
    }

    val isLatestMessageVisible = messagesCount > 0 && !hasNewerDisplayHistory
    val showLoadingIndicator =
        isLatestMessageVisible &&
            isLoading &&
            (
                lastMessage?.sender == "user" ||
                    lastMessage?.let {
                        it.sender == "ai" &&
                            it.content.isBlank() &&
                            !hasLastAiMessageStartedStreaming
                    } == true
            )
    val shouldHideLastAiMessage =
        isLatestMessageVisible &&
            showLoadingIndicator &&
            chatStyle == ChatStyle.BUBBLE &&
            lastMessage?.sender == "ai"
    Box(
        modifier =
            modifier
                .background(Color.Transparent)
                .onGloballyPositioned { coordinates ->
                    viewportHeightPx = coordinates.size.height
                },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .verticalScroll(scrollState)
                    .background(Color.Transparent)
                    .padding(top = topPadding, bottom = bottomPadding),
        ) {
            if (hasOlderDisplayHistory) {
                Text(
                    text = stringResource(id = R.string.load_more_history),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAutoScrollToBottomChange?.invoke(false)
                                if (!isLoadingDisplayWindow) {
                                    onLoadOlderDisplayWindow?.invoke()
                                }
                            }
                            .padding(vertical = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            val timestampKeyOccurrences = mutableMapOf<Long, Int>()
            chatHistory.forEachIndexed { actualIndex, message ->
                val isLastAiMessage = actualIndex == messagesCount - 1 && message.sender == "ai"
                val shouldHide = shouldHideLastAiMessage && isLastAiMessage
                val timestampKeyOccurrence = timestampKeyOccurrences[message.timestamp] ?: 0
                timestampKeyOccurrences[message.timestamp] = timestampKeyOccurrence + 1

                key(message.timestamp, timestampKeyOccurrence) {
                    Box(
                        modifier =
                            Modifier.onGloballyPositioned { coordinates ->
                                messageAnchors[message.timestamp] =
                                    ChatScrollMessageAnchor(
                                        absoluteTopPx = coordinates.positionInParent().y,
                                        heightPx = coordinates.size.height,
                                    )
                            },
                    ) {
                        MessageItem(
                            index = actualIndex,
                            currentChatId = currentChatId,
                            message = message,
                            enableDialogs = enableDialogs,
                            userMessageColor = userMessageColor,
                            aiMessageColor = aiMessageColor,
                            userTextColor = userTextColor,
                            aiTextColor = aiTextColor,
                            systemMessageColor = systemMessageColor,
                            systemTextColor = systemTextColor,
                            thinkingBackgroundColor = thinkingBackgroundColor,
                            thinkingTextColor = thinkingTextColor,
                            onSelectMessageToEdit = onSelectMessageToEdit,
                            onCopyMessage = onCopyMessage,
                            onDeleteMessage = onDeleteMessage,
                            onDeleteCurrentMessageVariant = onDeleteCurrentMessageVariant,
                            onDeleteMessagesFrom = onDeleteMessagesFrom,
                            onRollbackToMessage = onRollbackToMessage,
                            onRegenerateMessage = onRegenerateMessage,
                            onSwitchMessageVariant = onSwitchMessageVariant,
                            onSpeakMessage = onSpeakMessage,
                            onReplyToMessage = onReplyToMessage,
                            onToggleFavoriteMessage = onToggleFavoriteMessage,
                            onCreateBranch = onCreateBranch,
                            onInsertSummary = onInsertSummary,
                            onMentionRoleFromAvatar = onMentionRoleFromAvatar,
                            chatStyle = chatStyle,
                            showMessageTokenStats = showMessageTokenStats,
                            showMessageTimingStats = showMessageTimingStats,
                            showMessageTokenSpeed = showMessageTokenSpeed,
                            showMessageTimestamp = showMessageTimestamp,
                            cursorUserBubbleLiquidGlass = cursorUserBubbleLiquidGlass,
                            cursorUserBubbleWaterGlass = cursorUserBubbleWaterGlass,
                            bubbleUserBubbleLiquidGlass = bubbleUserBubbleLiquidGlass,
                            bubbleUserBubbleWaterGlass = bubbleUserBubbleWaterGlass,
                            bubbleAiBubbleLiquidGlass = bubbleAiBubbleLiquidGlass,
                            bubbleAiBubbleWaterGlass = bubbleAiBubbleWaterGlass,
                            isHidden = shouldHide,
                            isMultiSelectMode = isMultiSelectMode,
                            isSelected = selectedMessageIndices.contains(actualIndex),
                            onToggleSelection = { onToggleMessageSelection?.invoke(actualIndex) },
                            onToggleMultiSelectMode = onToggleMultiSelectMode,
                            messageIndex = actualIndex,
                            bubbleUserImageStyle = bubbleUserImageStyle,
                            bubbleAiImageStyle = bubbleAiImageStyle,
                            bubbleUserRoundedCornersEnabled = bubbleUserRoundedCornersEnabled,
                            bubbleAiRoundedCornersEnabled = bubbleAiRoundedCornersEnabled,
                            bubbleUserContentPaddingLeft = bubbleUserContentPaddingLeft,
                            bubbleUserContentPaddingRight = bubbleUserContentPaddingRight,
                            bubbleAiContentPaddingLeft = bubbleAiContentPaddingLeft,
                            bubbleAiContentPaddingRight = bubbleAiContentPaddingRight,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            if (hasNewerDisplayHistory) {
                Text(
                    text = stringResource(id = R.string.load_newer_history),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!isLoadingDisplayWindow) {
                                    onLoadNewerDisplayWindow?.invoke()
                                }
                            }
                            .padding(vertical = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (showLoadingIndicator) {
                when (chatStyle) {
                    ChatStyle.BUBBLE -> {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 0.dp)
                                    .offset(y = (-24).dp),
                        ) {
                            Box(modifier = Modifier.padding(start = 16.dp)) {
                                if (showChatFloatingDotsAnimation) {
                                    LoadingDotsIndicator(aiTextColor)
                                }
                            }
                        }
                    }

                    ChatStyle.CURSOR -> {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 0.dp),
                        ) {
                            Box(modifier = Modifier.padding(start = 16.dp)) {
                                if (showChatFloatingDotsAnimation) {
                                    LoadingDotsIndicator(aiTextColor)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        ChatScrollNavigator(
            chatHistory = chatHistory,
            currentChatId = currentChatId,
            scrollState = scrollState,
            messageAnchors = messageAnchors,
            viewportHeightPx = viewportHeightPx,
            autoScrollToBottom = autoScrollToBottom,
            hasNewerDisplayHistory = hasNewerDisplayHistory,
            loadLocatorEntries = loadMessageLocatorEntries,
            onRequestLatestMessages = onShowLatestDisplayWindow,
            onAutoScrollToBottomChange = onAutoScrollToBottomChange,
            onToggleFavoriteMessage = onToggleFavoriteMessage,
            onJumpToMessageTimestamp = { targetTimestamp ->
                pendingJumpIsAutoFollow = false
                pendingJumpToMessageTimestamp = targetTimestamp
                val targetIndex = chatHistory.indexOfFirst { it.timestamp == targetTimestamp }
                if (targetIndex >= 0) {
                    val isActualLatestMessage =
                        targetIndex == messagesCount - 1 && !hasNewerDisplayHistory
                    onAutoScrollToBottomChange?.invoke(isActualLatestMessage)
                } else if (onRevealMessageForLocator != null) {
                    onAutoScrollToBottomChange?.invoke(false)
                    coroutineScope.launch {
                        val didReveal = onRevealMessageForLocator.invoke(targetTimestamp)
                        if (
                            !didReveal &&
                            pendingJumpToMessageTimestamp == targetTimestamp &&
                            chatHistory.none { it.timestamp == targetTimestamp }
                        ) {
                            pendingJumpToMessageTimestamp = null
                        }
                    }
                } else {
                    pendingJumpToMessageTimestamp = null
                }
            },
            onJumpToMessage = { targetIndex ->
                chatHistory.getOrNull(targetIndex)?.let { targetMessage ->
                    val isActualLatestMessage =
                        targetIndex == messagesCount - 1 && !hasNewerDisplayHistory
                    onAutoScrollToBottomChange?.invoke(isActualLatestMessage)
                    pendingJumpIsAutoFollow = false
                    pendingJumpToMessageTimestamp = targetMessage.timestamp
                }
            },
            modifier =
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(y = (-56).dp)
                    .padding(end = 10.dp),
        )
    }
}

/** 单个消息项组件 将消息渲染逻辑提取到单独的组件，减少重组范围 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageItem(
    index: Int,
    currentChatId: String,
    message: ChatMessage,
    enableDialogs: Boolean,
    userMessageColor: Color,
    aiMessageColor: Color,
    userTextColor: Color,
    aiTextColor: Color,
    systemMessageColor: Color,
    systemTextColor: Color,
    thinkingBackgroundColor: Color,
    thinkingTextColor: Color,
    onSelectMessageToEdit: ((Int, ChatMessage, String) -> Unit)?,
    onCopyMessage: ((ChatMessage) -> Unit)?,
    onDeleteMessage: ((Int) -> Unit)?,
    onDeleteCurrentMessageVariant: ((Int) -> Unit)?,
    onDeleteMessagesFrom: ((Int) -> Unit)?,
    onRollbackToMessage: ((Int) -> Unit)? = null, // 回滚到指定消息的回调
    onRegenerateMessage: ((Int) -> Unit)? = null,
    onSwitchMessageVariant: ((Int, Int) -> Unit)? = null,
    onSpeakMessage: ((String) -> Unit)? = null, // 添加朗读回调
    onReplyToMessage: ((ChatMessage) -> Unit)? = null, // 添加回复回调
    onToggleFavoriteMessage: ((Long, Boolean) -> Unit)? = null,
    onCreateBranch: ((Long) -> Unit)? = null, // 添加创建分支回调
    onInsertSummary: ((ChatMessage) -> Unit)? = null, // 添加插入总结回调
    onMentionRoleFromAvatar: ((String) -> Unit)? = null, // 长按角色头像提及
    chatStyle: ChatStyle, // 新增参数
    showMessageTokenStats: Boolean = false,
    showMessageTimingStats: Boolean = false,
    showMessageTokenSpeed: Boolean = false,
    showMessageTimestamp: Boolean = false,
    cursorUserBubbleLiquidGlass: Boolean = false,
    cursorUserBubbleWaterGlass: Boolean = false,
    bubbleUserBubbleLiquidGlass: Boolean = false,
    bubbleUserBubbleWaterGlass: Boolean = false,
    bubbleAiBubbleLiquidGlass: Boolean = false,
    bubbleAiBubbleWaterGlass: Boolean = false,
    isHidden: Boolean = false, // 新增参数控制隐藏
    isMultiSelectMode: Boolean = false, // 是否处于多选模式
    isSelected: Boolean = false, // 是否被选中
    onToggleSelection: (() -> Unit)? = null, // 切换选中状态的回调
    onToggleMultiSelectMode: ((Int?) -> Unit)? = null, // 切换多选模式的回调，可传入要初始选中的消息索引
    messageIndex: Int, // 消息索引，用于进入多选时自动选中
    bubbleUserImageStyle: BubbleImageStyleConfig? = null,
    bubbleAiImageStyle: BubbleImageStyleConfig? = null,
    bubbleUserRoundedCornersEnabled: Boolean = true,
    bubbleAiRoundedCornersEnabled: Boolean = true,
    bubbleUserContentPaddingLeft: Float = 12f,
    bubbleUserContentPaddingRight: Float = 12f,
    bubbleAiContentPaddingLeft: Float = 12f,
    bubbleAiContentPaddingRight: Float = 12f,
) {
    var showContextMenu by remember { mutableStateOf(false) }
    var showUserQuickMenu by remember { mutableStateOf(false) }
    // AI 消息长按后原地变成可划选的文字；非 null 即处于选字状态
    val textSelection = remember { MessageTextSelection() }
    DisposableEffect(Unit) { onDispose { textSelection.clear() } }
    var pressPosition by remember { mutableStateOf(Offset.Zero) }
    var showMessageInfoDialog by remember { mutableStateOf(false) }
    var showHiddenUserMessageDialog by remember { mutableStateOf(false) }
    var showDeleteMessageConfirmDialog by remember { mutableStateOf(false) }
    var copyPreviewContent by remember { mutableStateOf<MessageCopyContent?>(null) }
    var toolPkgDialogRequest by remember(currentChatId, message.timestamp) {
        mutableStateOf<ChatMessageMenuDialogRequest?>(null)
    }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val messageInteractionSource = remember { MutableInteractionSource() }

    // 只有用户和AI的消息才能被操作
    val isActionable = message.sender == "user" || message.sender == "ai"
    val isHiddenUserMessage = isHiddenUserPlaceholder(message)
    var pluginMenuItems by remember(currentChatId, message.timestamp) {
        mutableStateOf<List<ChatMessageMenuItemDefinition>>(emptyList())
    }

    fun buildPluginMenuItemParams(): ChatMessageMenuItemParams =
        ChatMessageMenuItemParams(
            context = context,
            chatId = currentChatId,
            messageIndex = messageIndex,
            message = message
        )

    fun openMessageMenu() {
        pluginMenuItems =
            if (!isHiddenUserMessage) {
                ChatMessageMenuItemRegistry.createMenuItems(buildPluginMenuItemParams())
            } else {
                emptyList()
            }
        if (message.sender == "user" && !isHiddenUserMessage) {
            // 用户消息先弹 Claude 那样的简洁菜单，“更多”里才是完整菜单
            showUserQuickMenu = true
        } else {
            showContextMenu = true
        }
    }

    fun withPlainText(action: (String) -> Unit) {
        coroutineScope.launch {
            val source = cleanMessageContentForCopy(message.content)
            val text = withContext(Dispatchers.Default) {
                markdownToPlainTextForCopy(source) { formulas ->
                    LatexMathMlConverter.convertAll(context, formulas)
                }
            }
            action(text)
        }
    }

    val clipboardManager = LocalClipboardManager.current
    val copyFocusManager = LocalFocusManager.current
    val copyHostView = LocalView.current
    // 复制后输入框不要拿焦点、键盘不要弹出
    fun keepKeyboardClosedAfterCopy() {
        copyFocusManager.clearFocus()
        coroutineScope.launch {
            repeat(3) {
                delay(150)
                copyFocusManager.clearFocus()
                (copyHostView.context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                    as? android.view.inputmethod.InputMethodManager)
                    ?.hideSoftInputFromWindow(copyHostView.windowToken, 0)
            }
        }
    }
    fun copyPlainText() = withPlainText { text ->
        clipboardManager.setText(AnnotatedString(text))
        keepKeyboardClosedAfterCopy()
        onCopyMessage?.invoke(message)
        Toast.makeText(
            context,
            context.getString(R.string.message_copied_to_clipboard),
            Toast.LENGTH_SHORT
        ).show()
    }

    Box(
        modifier =
        Modifier
            .alpha(if (isHidden) 0f else 1f)
            .onGloballyPositioned { textSelection.ownerCoordinates = it }
            // 只记下按下的位置（不消费事件），选字时从这里开始
            .pointerInput(Unit) {
                awaitEachGesture {
                    pressPosition = awaitFirstDown(requireUnconsumed = false).position
                }
            }
            .then(
                if (isSelected) {
                    Modifier.background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    )
                } else Modifier
            )
            .then(
                Modifier.combinedClickable(
                interactionSource = messageInteractionSource,
                indication = null,
                onClick = {
                    if (textSelection.active) {
                        textSelection.clear()
                    } else if (isMultiSelectMode && isActionable) {
                        onToggleSelection?.invoke()
                    } else if (!isMultiSelectMode && enableDialogs && isHiddenUserMessage) {
                        showHiddenUserMessageDialog = true
                    }
                },
                onLongClick = { 
                    if (!isMultiSelectMode && isActionable) {
                        if (message.sender == "ai" && !isHiddenUserMessage &&
                            message.contentStream == null
                        ) {
                            // 在原消息上直接划选；按在非文字处（卡片等）就走原来的菜单
                            if (!textSelection.begin(pressPosition)) {
                                openMessageMenu()
                            }
                        } else {
                            openMessageMenu()
                        }
                    }
                },
            )
            ),
    ) {
        CompositionLocalProvider(LocalMessageTextSelection provides textSelection) {
        Column {
            when (chatStyle) {
                ChatStyle.CURSOR -> {
                    CursorStyleChatMessage(
                        message = message,
                        userMessageColor = userMessageColor,
                        userMessageLiquidGlassEnabled = cursorUserBubbleLiquidGlass,
                        userMessageWaterGlassEnabled = cursorUserBubbleWaterGlass,
                        aiMessageColor = aiMessageColor,
                        userTextColor = userTextColor,
                        aiTextColor = aiTextColor,
                        systemMessageColor = systemMessageColor,
                        systemTextColor = systemTextColor,
                        thinkingBackgroundColor = thinkingBackgroundColor,
                        thinkingTextColor = thinkingTextColor,
                        supportToolMarkup = true,
                        initialThinkingExpanded = false,
                        onDeleteMessage = onDeleteMessage,
                        index = index,
                        enableDialogs = enableDialogs,
                        onEditSummary = { summaryMessage ->
                            onSelectMessageToEdit?.invoke(index, summaryMessage, "summary")
                        }
                    )
                }

                ChatStyle.BUBBLE -> {
                    BubbleStyleChatMessage(
                        message = message,
                        userMessageColor = userMessageColor,
                        aiMessageColor = aiMessageColor,
                        userTextColor = userTextColor,
                        aiTextColor = aiTextColor,
                        systemMessageColor = systemMessageColor,
                        systemTextColor = systemTextColor,
                        userMessageLiquidGlassEnabled = bubbleUserBubbleLiquidGlass,
                        userMessageWaterGlassEnabled = bubbleUserBubbleWaterGlass,
                        aiMessageLiquidGlassEnabled = bubbleAiBubbleLiquidGlass,
                        aiMessageWaterGlassEnabled = bubbleAiBubbleWaterGlass,
                        userBubbleImageStyle = bubbleUserImageStyle,
                        aiBubbleImageStyle = bubbleAiImageStyle,
                        bubbleUserRoundedCornersEnabled = bubbleUserRoundedCornersEnabled,
                        bubbleAiRoundedCornersEnabled = bubbleAiRoundedCornersEnabled,
                        bubbleUserContentPaddingLeft = bubbleUserContentPaddingLeft,
                        bubbleUserContentPaddingRight = bubbleUserContentPaddingRight,
                        bubbleAiContentPaddingLeft = bubbleAiContentPaddingLeft,
                        bubbleAiContentPaddingRight = bubbleAiContentPaddingRight,
                        isHidden = isHidden,
                        onDeleteMessage = onDeleteMessage,
                        index = index,
                        enableDialogs = enableDialogs,
                        onRoleAvatarLongPress = onMentionRoleFromAvatar,
                        onEditSummary = { summaryMessage ->
                            onSelectMessageToEdit?.invoke(index, summaryMessage, "summary")
                        }
                    )
                }
            }

            if (message.sender == "ai" && message.contentStream == null &&
                !isMultiSelectMode && !isHidden
            ) {
                AiMessageActionBar(
                    messageKey = message.timestamp,
                    onCopy = { copyPlainText() },
                    onShare = {
                        withPlainText { text ->
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, text)
                            context.startActivity(
                                Intent.createChooser(send, null)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onSpeak = { onSpeakMessage?.invoke(message.content) },
                    onRegenerate = { onRegenerateMessage?.invoke(index) },
                    onMore = { openMessageMenu() },
                )
            }

            if (message.sender == "ai" &&
                (
                    message.variantCount > 1 ||
                        (showMessageTokenStats && hasDisplayableTokenStats(message)) ||
                        (showMessageTimingStats && hasDisplayableTimingStats(message)) ||
                        (showMessageTokenSpeed && hasDisplayableTokenSpeedStats(message)) ||
                        (showMessageTimestamp && hasDisplayableMessageTimestamp(message))
                )
            ) {
                MessageFooterBar(
                    message = message,
                    showMessageTokenStats = showMessageTokenStats,
                    showMessageTimingStats = showMessageTimingStats,
                    showMessageTokenSpeed = showMessageTokenSpeed,
                    showMessageTimestamp = showMessageTimestamp,
                    onSelectVariant = { targetVariantIndex ->
                        onSwitchMessageVariant?.invoke(index, targetVariantIndex)
                    },
                )
            }
        }

        MessageSelectionOverlay(
            selection = textSelection,
            onCopy = {
                clipboardManager.setText(AnnotatedString(textSelection.selectedText()))
                textSelection.clear()
                Toast.makeText(
                    context,
                    context.getString(R.string.message_copied_to_clipboard),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onShare = {
                val text = textSelection.selectedText()
                textSelection.clear()
                val send = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(
                    Intent.createChooser(send, null)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
        )
        }

        if (showUserQuickMenu) {
            UserMessageQuickMenu(
                timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
                onDismiss = { showUserQuickMenu = false },
                onCopy = {
                    showUserQuickMenu = false
                    clipboardManager.setText(AnnotatedString(cleanMessageContentForCopy(message.content)))
                    Toast.makeText(
                        context,
                        context.getString(R.string.message_copied_to_clipboard),
                        Toast.LENGTH_SHORT
                    ).show()
                    keepKeyboardClosedAfterCopy()
                },
                onSelectText = {
                    showUserQuickMenu = false
                    copyPreviewContent = MessageCopyContent(
                        markdownSource = cleanMessageContentForCopy(message.content),
                        xmlSource = cleanMessageContentForXmlCopy(message.content),
                    )
                },
                onEdit = {
                    showUserQuickMenu = false
                    onSelectMessageToEdit?.invoke(index, message, "user")
                },
                onMore = {
                    showUserQuickMenu = false
                    showContextMenu = true
                },
            )
        }

        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            modifier = Modifier
                .width(180.dp)
                .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(6.dp)),
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            // AI 消息的复制、朗读、重新生成已经在操作栏上
            if (!isHiddenUserMessage && message.sender != "ai") {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(id = R.string.copy_message),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        copyPreviewContent = MessageCopyContent(
                            markdownSource = cleanMessageContentForCopy(message.content),
                            xmlSource = cleanMessageContentForXmlCopy(message.content),
                        )
                        onCopyMessage?.invoke(message)
                        showContextMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(id = R.string.copy_message),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.height(36.dp)
                )

                // 朗读消息选项
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(R.string.read_message),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onSpeakMessage?.invoke(message.content)
                        showContextMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.read_message),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.height(36.dp)
                )
            }

            if (isActionable && !isHiddenUserMessage && pluginMenuItems.isNotEmpty()) {
                pluginMenuItems.forEach { pluginMenuItem ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                pluginMenuItem.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            val clickParams = buildPluginMenuItemParams()
                            showContextMenu = false
                            coroutineScope.launch {
                                try {
                                    val result = pluginMenuItem.onClick(clickParams)
                                    val dialogRequest = result?.dialog
                                    if (dialogRequest != null && enableDialogs) {
                                        toolPkgDialogRequest = dialogRequest
                                    }
                                } catch (error: Exception) {
                                    AppLogger.e(
                                        "ChatArea",
                                        "chat message menu item failed: ${pluginMenuItem.id}",
                                        error
                                    )
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.operation_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector =
                                    MaterialIconNameResolver.resolveOrDefault(
                                        pluginMenuItem.icon,
                                        Icons.Default.Extension
                                    ),
                                contentDescription = pluginMenuItem.title,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.height(36.dp)
                    )
                }
            }

            // 根据消息发送者显示不同的操作
            if (message.sender == "user") {
                if (!isHiddenUserMessage) {
                    // 编辑并重发选项
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(id = R.string.edit_and_resend),
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            onSelectMessageToEdit?.invoke(index, message, "user")
                            showContextMenu = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(id = R.string.edit_and_resend),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.height(36.dp)
                    )
                }
                // 回滚到此处
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(id = R.string.rollback_to_here),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onRollbackToMessage?.invoke(index)
                        showContextMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = stringResource(id = R.string.rollback_to_here),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.height(36.dp)
                )
            } else if (message.sender == "ai") {
                // 修改记忆选项
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(id = R.string.modify_memory),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onSelectMessageToEdit?.invoke(index, message, "ai")
                        showContextMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = stringResource(id = R.string.modify_memory),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.height(36.dp)
                )
            }

            if (message.sender == "ai" && message.variantCount > 1) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(id = R.string.chat_delete_single_variant),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp,
                        )
                    },
                    onClick = {
                        onDeleteCurrentMessageVariant?.invoke(index)
                        showContextMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(id = R.string.chat_delete_single_variant),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.height(36.dp),
                )
            }

            // 删除
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(id = R.string.delete),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp
                    )
                },
                onClick = {
                    showContextMenu = false
                    showDeleteMessageConfirmDialog = true
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(id = R.string.delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.height(36.dp)
            )

            // 回复选项
            if (message.sender == "ai") {
                DropdownMenuItem(
                text = {
                        Text(
                            stringResource(R.string.reply_message),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp
                       )
                },
                onClick = {
                        onReplyToMessage?.invoke(message)
                        showContextMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Reply,
                            contentDescription = stringResource(R.string.reply_message),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.height(36.dp)
                )
            }

            if (message.sender == "user" || message.sender == "ai") {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(id = R.string.insert_summary),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onInsertSummary?.invoke(message)
                        showContextMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Summarize,
                            contentDescription = stringResource(id = R.string.insert_summary),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.height(36.dp)
                )
            }

            // 创建分支
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(id = R.string.create_branch),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp
                    )
                },
                onClick = {
                    onCreateBranch?.invoke(message.timestamp)
                    showContextMenu = false
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.AccountTree,
                        contentDescription = stringResource(id = R.string.create_branch),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.height(36.dp)
            )

            // 信息
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(id = R.string.info),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp
                    )
                },
                onClick = {
                    showContextMenu = false
                    showMessageInfoDialog = true
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = stringResource(id = R.string.info),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.height(36.dp)
            )

            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(id = R.string.multi_select),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp
                    )
                },
                onClick = {
                    onToggleMultiSelectMode?.invoke(messageIndex) // 传入消息索引
                    showContextMenu = false
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(id = R.string.multi_select),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.height(36.dp)
            )
        }

        if (enableDialogs && isHiddenUserMessage && showHiddenUserMessageDialog) {
            AlertDialog(
                onDismissRequest = { showHiddenUserMessageDialog = false },
                title = { Text(text = stringResource(R.string.chat_hidden_user_message_badge)) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showHiddenUserMessageDialog = false }) {
                        Text(text = stringResource(R.string.floating_close))
                    }
                },
            )
        }

        if (showMessageInfoDialog) {
            MessageInfoDialog(
                message = message,
                onDismiss = { showMessageInfoDialog = false }
            )
        }

        if (showDeleteMessageConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteMessageConfirmDialog = false },
                title = { Text(text = stringResource(R.string.confirm_delete)) },
                text = { Text(text = stringResource(R.string.chat_delete_message_confirm_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteMessage?.invoke(index)
                            showDeleteMessageConfirmDialog = false
                        }
                    ) {
                        Text(text = stringResource(R.string.confirm_delete_action))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteMessageConfirmDialog = false }) {
                        Text(text = stringResource(R.string.cancel))
                    }
                },
            )
        }

        copyPreviewContent?.let { previewContent ->
            MessageCopyPreviewBottomSheet(
                content = previewContent,
                onDismiss = { copyPreviewContent = null }
            )
        }

        toolPkgDialogRequest?.let { dialogRequest ->
            ToolPkgComposeDslDialogHost(
                request = dialogRequest,
                onDismiss = { toolPkgDialogRequest = null }
            )
        }
    }
}

/** AI 回复下方的操作栏：复制、分享、朗读、赞、踩、重新生成、更多。 */
@Composable
private fun AiMessageActionBar(
    messageKey: Long,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSpeak: () -> Unit,
    onRegenerate: () -> Unit,
    onMore: () -> Unit,
) {
    // 1 = 赞，-1 = 踩；只在界面上记录
    var vote by rememberSaveable(messageKey) { mutableStateOf(0) }
    val tint = MaterialTheme.colorScheme.onSurfaceVariant

    @Composable
    fun Action(icon: ImageVector, label: Int, onClick: () -> Unit) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick),
        ) {
            Icon(icon, stringResource(label), tint = tint, modifier = Modifier.size(18.dp))
        }
    }

    Row(modifier = Modifier.padding(start = 8.dp, top = 2.dp)) {
        Action(Icons.Outlined.ContentCopy, R.string.chat_action_copy, onCopy)
        Action(Icons.Outlined.Share, R.string.chat_action_share, onShare)
        Action(Icons.AutoMirrored.Outlined.VolumeUp, R.string.read_message, onSpeak)
        Action(
            if (vote == 1) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
            R.string.chat_action_like,
        ) { vote = if (vote == 1) 0 else 1 }
        Action(
            if (vote == -1) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
            R.string.chat_action_dislike,
        ) { vote = if (vote == -1) 0 else -1 }
        Action(Icons.Outlined.Refresh, R.string.chat_regenerate_single, onRegenerate)
        Action(Icons.Outlined.MoreVert, R.string.chat_action_more, onMore)
    }
}

/**
 * 用系统 TextView 原地显示消息文字，自带拖动光标和"复制 / 全选"工具条。
 * 正文平时是画在 Canvas 上的，没法直接划选。工具条关掉且没有选区时自动变回排版。
 */
@Composable
private fun SelectableMessageText(
    text: String,
    color: Color,
    pressPosition: Offset,
    onDone: () -> Unit,
) {
    val fontSize = MaterialTheme.typography.bodyMedium.fontSize.value
    val selFocusManager = LocalFocusManager.current
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { context ->
            TextView(context).apply {
                val side = (16 * resources.displayMetrics.density).toInt()
                setPadding(side, 0, side, 0)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize)
                setLineSpacing(0f, 1.3f)
                setTextColor(color.toArgb())
                this.text = text
                val view = this
                // 等挂到窗口、排好版后打开可选，再模拟一次长按：系统会选中该处的词并弹出工具条
                postDelayed({
                    view.setTextIsSelectable(true)
                    view.customSelectionActionModeCallback = object : ActionMode.Callback {
                        override fun onCreateActionMode(mode: ActionMode, menu: Menu) = true
                        override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false
                        override fun onActionItemClicked(mode: ActionMode, item: MenuItem) = false
                        override fun onDestroyActionMode(mode: ActionMode) {
                            // 复制/关闭工具条后，焦点会落回输入框并弹出键盘：反复收掉
                            fun closeKeyboard() {
                                selFocusManager.clearFocus()
                                (view.context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                                    as? android.view.inputmethod.InputMethodManager)
                                    ?.hideSoftInputFromWindow(view.windowToken, 0)
                            }
                            closeKeyboard()
                            listOf(100L, 300L, 600L).forEach { view.postDelayed({ closeKeyboard() }, it) }
                            view.postDelayed({ if (!view.hasSelection()) onDone() }, 300)
                        }
                    }
                    view.setOnClickListener { if (!view.hasSelection()) onDone() }
                    view.requestFocus()
                    view.post {
                        val x = pressPosition.x.coerceIn(0f, (view.width - 1).coerceAtLeast(0).toFloat())
                        val y = pressPosition.y.coerceIn(0f, (view.height - 1).coerceAtLeast(0).toFloat())
                        val start = SystemClock.uptimeMillis()
                        fun send(action: Int) {
                            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
                            view.dispatchTouchEvent(event)
                            event.recycle()
                        }
                        send(MotionEvent.ACTION_DOWN)
                        view.postDelayed(
                            { send(MotionEvent.ACTION_UP) },
                            ViewConfiguration.getLongPressTimeout() + 100L,
                        )
                    }
                }, 150)
            }
        },
    )
}

private enum class MessageCopyMode {
    PLAIN_TEXT,
    MARKDOWN_SOURCE,
    XML_SOURCE,
}

private const val COPY_PREVIEW_SHEET_HEIGHT_FRACTION = 0.7f

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageCopyPreviewBottomSheet(
    content: MessageCopyContent,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val sheetMaxHeight =
        remember(screenHeightDp) {
            (screenHeightDp * COPY_PREVIEW_SHEET_HEIGHT_FRACTION).coerceIn(200.dp, 720.dp)
        }
    var copyMode by remember(content) { mutableStateOf(MessageCopyMode.PLAIN_TEXT) }
    var plainText by remember(content.markdownSource) { mutableStateOf<String?>(null) }
    LaunchedEffect(content.markdownSource, context) {
        plainText =
            withContext(Dispatchers.Default) {
                markdownToPlainTextForCopy(content.markdownSource) { formulas ->
                    LatexMathMlConverter.convertAll(context, formulas)
                }
            }
    }
    val displayedText = when (copyMode) {
        MessageCopyMode.PLAIN_TEXT -> plainText.orEmpty()
        MessageCopyMode.MARKDOWN_SOURCE -> content.markdownSource
        MessageCopyMode.XML_SOURCE -> content.xmlSource
    }
    val copyButtonText = when (copyMode) {
        MessageCopyMode.PLAIN_TEXT -> stringResource(R.string.copy_plain_text)
        MessageCopyMode.MARKDOWN_SOURCE -> stringResource(R.string.copy_markdown_source)
        MessageCopyMode.XML_SOURCE -> stringResource(R.string.copy_xml_source)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight)
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            Text(
                text = stringResource(id = R.string.copy_message),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                FilterChip(
                    selected = copyMode == MessageCopyMode.PLAIN_TEXT,
                    onClick = { copyMode = MessageCopyMode.PLAIN_TEXT },
                    label = { Text(stringResource(R.string.plain_text)) }
                )
                FilterChip(
                    selected = copyMode == MessageCopyMode.MARKDOWN_SOURCE,
                    onClick = { copyMode = MessageCopyMode.MARKDOWN_SOURCE },
                    label = { Text(stringResource(R.string.markdown_source)) }
                )
                FilterChip(
                    selected = copyMode == MessageCopyMode.XML_SOURCE,
                    onClick = { copyMode = MessageCopyMode.XML_SOURCE },
                    label = { Text(stringResource(R.string.xml_source)) }
                )
            }
            if (copyMode == MessageCopyMode.PLAIN_TEXT && plainText == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .padding(bottom = 12.dp)
                ) {
                    CircularProgressIndicator()
                }
            } else {
                BasicTextField(
                    value = displayedText,
                    onValueChange = {},
                    readOnly = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    // BasicTextField owns selection dragging, so it scrolls itself while a
                    // handle is dragged past an edge and keeps the selection in sync.
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    enabled = copyMode != MessageCopyMode.PLAIN_TEXT || plainText != null,
                    onClick = {
                        clipboardManager.setText(AnnotatedString(displayedText))
                        Toast.makeText(
                            context,
                            context.getString(R.string.message_copied_to_clipboard),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(text = copyButtonText)
                }
            }
        }
    }
}

private fun hasDisplayableTokenStats(message: ChatMessage): Boolean {
    return message.inputTokens > 0 || message.cachedInputTokens > 0 || message.outputTokens > 0
}

internal fun calculateMessageTokenSpeed(outputTokens: Long, outputDurationMs: Long): Double? {
    if (outputTokens <= 0L || outputDurationMs <= 0L) return null
    return outputTokens.toDouble() * 1000.0 / outputDurationMs.toDouble()
}

private fun hasDisplayableTokenSpeedStats(message: ChatMessage): Boolean {
    return calculateMessageTokenSpeed(message.outputTokens, message.outputDurationMs) != null
}

private fun hasDisplayableTimingStats(message: ChatMessage): Boolean {
    return message.waitDurationMs > 0L || message.outputDurationMs > 0L
}

private fun hasDisplayableMessageTimestamp(message: ChatMessage): Boolean {
    return message.completedAt > 0L
}

private fun formatCompactDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "0ms"
    return if (durationMs >= 1000L) {
        if (durationMs >= 10_000L) {
            String.format(Locale.getDefault(), "%.0fs", durationMs / 1000f)
        } else {
            String.format(Locale.getDefault(), "%.1fs", durationMs / 1000f)
        }
    } else {
        "${durationMs}ms"
    }
}

private fun formatCompactTokenSpeed(tokenSpeed: Double): String {
    return String.format(Locale.getDefault(), "%.1f", tokenSpeed)
}

private fun formatCompactTimestamp(completedAt: Long): String {
    if (completedAt <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(completedAt))
}

@Composable
private fun MessageFooterBar(
    message: ChatMessage,
    showMessageTokenStats: Boolean,
    showMessageTimingStats: Boolean,
    showMessageTokenSpeed: Boolean,
    showMessageTimestamp: Boolean,
    onSelectVariant: (Int) -> Unit,
) {
    val hasPrevious = message.selectedVariantIndex > 0
    val hasNext = message.selectedVariantIndex < message.variantCount - 1
    val context = LocalContext.current
    val tokenSummary =
        remember(message.inputTokens, message.cachedInputTokens, message.outputTokens) {
            val totalTokens = message.inputTokens + message.outputTokens
            context.getString(
                R.string.chat_message_token_stats_compact,
                totalTokens,
                message.cachedInputTokens,
                message.inputTokens,
                message.outputTokens,
                formatCacheHitRate(message.cachedInputTokens, message.inputTokens),
            )
        }
    val timeSummary =
        remember(message.waitDurationMs, message.outputDurationMs) {
            val totalDuration = (message.waitDurationMs + message.outputDurationMs).coerceAtLeast(0L)
            context.getString(
                R.string.chat_message_timing_stats_compact,
                formatCompactDuration(totalDuration),
                formatCompactDuration(message.waitDurationMs),
                formatCompactDuration(message.outputDurationMs),
            )
        }
    val tokenSpeedSummary =
        remember(message.outputTokens, message.outputDurationMs) {
            calculateMessageTokenSpeed(
                message.outputTokens,
                message.outputDurationMs,
            )?.let { tokenSpeed ->
                context.getString(
                    R.string.chat_message_token_speed_compact,
                    formatCompactTokenSpeed(tokenSpeed),
                )
            }
        }
    val messageTimeSummary =
        remember(message.completedAt) {
            context.getString(
                R.string.chat_message_timestamp_compact,
                formatCompactTimestamp(message.completedAt),
            )
        }
    val statsTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)

    Column(
        modifier = Modifier.padding(start = 16.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (message.variantCount > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.chat_previous_variant),
                    tint =
                        if (hasPrevious) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                    modifier =
                        Modifier
                            .size(16.dp)
                            .clickable(enabled = hasPrevious) {
                                onSelectVariant(message.selectedVariantIndex - 1)
                            },
                )
                Text(
                    text =
                        stringResource(
                            R.string.chat_message_variant_counter,
                            message.selectedVariantIndex + 1,
                            message.variantCount,
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.chat_next_variant),
                    tint =
                        if (hasNext) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                    modifier =
                        Modifier
                            .size(16.dp)
                            .clickable(enabled = hasNext) {
                                onSelectVariant(message.selectedVariantIndex + 1)
                            },
                )
            }
        }

        if (showMessageTokenStats && hasDisplayableTokenStats(message)) {
            Text(
                text = tokenSummary,
                style = MaterialTheme.typography.labelSmall,
                color = statsTextColor,
            )
        }

        if (showMessageTimingStats && hasDisplayableTimingStats(message)) {
            Text(
                text = timeSummary,
                style = MaterialTheme.typography.labelSmall,
                color = statsTextColor,
            )
        }

        if (showMessageTokenSpeed && tokenSpeedSummary != null) {
            Text(
                text = tokenSpeedSummary,
                style = MaterialTheme.typography.labelSmall,
                color = statsTextColor,
            )
        }

        if (showMessageTimestamp && hasDisplayableMessageTimestamp(message)) {
            Text(
                text = messageTimeSummary,
                style = MaterialTheme.typography.labelSmall,
                color = statsTextColor,
            )
        }
    }
}

@Composable
private fun LoadingDotsIndicator(textColor: Color) {
    val infiniteTransition = rememberInfiniteTransition()

    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val jumpHeight = -5f
        val animationDelay = 160

        (0..2).forEach { index ->
            val offsetY by
            infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = jumpHeight,
                animationSpec =
                infiniteRepeatable(
                    animation =
                    keyframes {
                        durationMillis = 600
                        0f at 0
                        jumpHeight * 0.4f at 100
                        jumpHeight * 0.8f at 200
                        jumpHeight at 300
                        jumpHeight * 0.8f at 400
                        jumpHeight * 0.4f at 500
                        0f at 600
                    },
                    repeatMode = RepeatMode.Restart,
                    initialStartOffset = StartOffset(index * animationDelay),
                ),
                label = "",
            )

            Box(
                modifier =
                Modifier
                    .size(6.dp)
                    .offset(y = offsetY.dp)
                    .background(
                        color = textColor.copy(alpha = 0.6f),
                        shape = CircleShape,
                    ),
            )
        }
    }
}
