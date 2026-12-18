package com.ai.assistance.operit.ui.features.chat.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.ai.assistance.operit.R
import com.ai.assistance.operit.ui.common.markdown.MessageTextSelection
import kotlin.math.roundToInt

/**
 * 消息文字划选后的两个拖动圆点和"复制 / 分享 / 全选"工具条。
 * 放在消息外层 Box 里，坐标和 [MessageTextSelection] 一致。
 */
@Composable
internal fun MessageSelectionOverlay(
    selection: MessageTextSelection,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    if (!selection.active) return
    val start = selection.startHandle
    val end = selection.endHandle
    val top = selection.toolbarTop

    if (start != null) {
        SelectionHandle(position = start, onDragTo = { selection.dragStart(it) })
    }
    if (end != null) {
        SelectionHandle(position = end, onDragTo = { selection.dragEnd(it) })
    }
    if (top != null) {
        val belowY = (end?.y ?: top.y)
        SelectionToolbar(
            anchorTop = top,
            anchorBottomY = belowY,
            onCopy = onCopy,
            onShare = onShare,
            onSelectAll = { selection.selectAll() },
        )
    }
}

@Composable
private fun SelectionHandle(
    position: Offset,
    onDragTo: (Offset) -> Unit,
) {
    val density = LocalDensity.current
    val touchPx = with(density) { 40.dp.toPx() }
    val aboveLinePx = with(density) { 10.dp.toPx() }
    val latestPosition by rememberUpdatedState(position)
    val latestOnDragTo by rememberUpdatedState(onDragTo)
    var base by remember { mutableStateOf(Offset.Zero) }
    var total by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .offset { IntOffset((position.x - touchPx / 2f).roundToInt(), position.y.roundToInt()) }
            .size(40.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        base = latestPosition
                        total = Offset.Zero
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        total += amount
                        latestOnDragTo(Offset(base.x + total.x, base.y - aboveLinePx + total.y))
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(18.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
    }
}

@Composable
private fun SelectionToolbar(
    anchorTop: Offset,
    anchorBottomY: Float,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSelectAll: () -> Unit,
) {
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.toPx() }
    val minTopPx = with(density) { 96.dp.toPx() }
    val positionProvider = remember(anchorTop, anchorBottomY) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = (anchorBounds.left + anchorTop.x - popupContentSize.width / 2f)
                    .roundToInt()
                    .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                var y = (anchorBounds.top + anchorTop.y - popupContentSize.height - gapPx).roundToInt()
                if (y < minTopPx) {
                    // 上面放不下（贴着屏幕顶）就放到选区下面
                    y = (anchorBounds.top + anchorBottomY + gapPx * 4).roundToInt()
                }
                return IntOffset(x, y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
            }
        }
    }
    Popup(
        popupPositionProvider = positionProvider,
        properties = PopupProperties(focusable = false),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
        ) {
            Row(modifier = Modifier.padding(horizontal = 4.dp)) {
                TextButton(onClick = onCopy) { Text(stringResource(R.string.chat_action_copy)) }
                TextButton(onClick = onShare) { Text(stringResource(R.string.chat_action_share)) }
                TextButton(onClick = onSelectAll) { Text(stringResource(R.string.chat_action_select_all)) }
            }
        }
    }
}
