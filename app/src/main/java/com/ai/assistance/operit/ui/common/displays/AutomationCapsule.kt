package com.ai.assistance.operit.ui.common.displays

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.ai.assistance.operit.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

private val PanelColor = Color(0xF2141418)
private val SubtleColor = Color(0xFF2A2A30)
private val GrayText = Color(0xFF9A9AA2)
private val GlowBrush = Brush.horizontalGradient(
    listOf(Color(0xFF7C6CF2), Color(0xFF4FA8FF), Color(0xFF7C6CF2))
)

/** 自动操作时顶部的胶囊浮窗：可展开插话、停止，或收成小球。 */
@Composable
internal fun AutomationCapsule(
    info: UIAutomationProgressOverlay.ProgressInfo,
    isPaused: Boolean,
    expanded: Boolean,
    isBall: Boolean,
    startedAt: Long,
    onExpanded: (Boolean) -> Unit,
    onBall: (Boolean) -> Unit,
    onPause: (Boolean) -> Unit,
    onStop: () -> Unit,
    onReturn: () -> Unit,
    onInterject: (String) -> Unit,
    onDragBy: (Float) -> Unit
) {
    val context = LocalContext.current
    val app = remember(info.targetApp) { resolveApp(context, info.targetApp) }
    var seconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(startedAt) {
        while (true) {
            seconds = (SystemClock.elapsedRealtime() - startedAt) / 1000
            delay(1000)
        }
    }
    var draft by remember { mutableStateOf("") }
    var resumeAfterTyping by remember { mutableStateOf(false) }
    val finishTyping = {
        if (resumeAfterTyping) {
            resumeAfterTyping = false
            onPause(false)
        }
        onExpanded(false)
    }

    if (isBall) {
        Box(
            modifier = Modifier
                .padding(8.dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(PanelColor)
                .pointerInput(Unit) { detectDragGestures { change, drag -> change.consume(); onDragBy(drag.y) } }
                .tapOrHold(onTap = { onBall(false) }, onHold = onStop),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(app.second, 32)
        }
        return
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) { detectDragGestures { change, drag -> change.consume(); onDragBy(drag.y) } },
        shape = RoundedCornerShape(34.dp),
        color = PanelColor,
        contentColor = Color.White,
        border = BorderStroke(2.dp, GlowBrush)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(app.second, 40)
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { if (expanded) finishTyping() else onExpanded(true) }
                ) {
                    Text(info.statusText, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val time = "%d:%02d".format(seconds / 60, seconds % 60)
                    Text(
                        "${app.first} · ${stringResource(R.string.automation_step, info.currentStep)} · $time",
                        fontSize = 12.sp,
                        color = GrayText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = GrayText,
                    modifier = Modifier.clickable { if (expanded) finishTyping() else onExpanded(true) }
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SubtleColor)
                        .tapOrHold(onTap = { onPause(!isPaused) }, onHold = onStop),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = stringResource(
                            if (isPaused) R.string.common_resume_agent else R.string.common_take_over
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onReturn, modifier = Modifier.clip(CircleShape).background(SubtleColor)) {
                    Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.automation_return))
                }
            }

            if (expanded) {
                if (info.thinking.isNotBlank()) {
                    Text(
                        info.thinking,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .padding(12.dp)
                            .heightIn(max = 160.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SubtleColor)
                        .padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (draft.isEmpty()) {
                            Text(stringResource(R.string.automation_interject_hint), color = GrayText, fontSize = 14.sp)
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                // 打字时先暂停，免得下一步操作把浮窗藏起来
                                .onFocusChanged {
                                    if (it.isFocused && !isPaused) {
                                        resumeAfterTyping = true
                                        onPause(true)
                                    }
                                }
                        )
                    }
                    IconButton(
                        enabled = draft.isNotBlank(),
                        onClick = {
                            onInterject(draft.trim())
                            draft = ""
                            finishTyping()
                        }
                    ) {
                        Icon(Icons.Default.ArrowUpward, stringResource(R.string.send), tint = Color.White)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { finishTyping(); onBall(true) }, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.automation_to_ball), color = Color.White)
                            Text(stringResource(R.string.automation_hold_to_stop), fontSize = 11.sp, color = GrayText)
                        }
                    }
                    TextButton(onClick = onStop) {
                        Text(stringResource(R.string.automation_stop), color = Color(0xFFFF8A80))
                    }
                }
            }
        }
    }
}

/** 点一下触发 [onTap]，按住 1 秒触发 [onHold]。 */
@Composable
private fun Modifier.tapOrHold(onTap: () -> Unit, onHold: () -> Unit): Modifier {
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    return pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                var released = false
                val finished = withTimeoutOrNull(1000) { released = tryAwaitRelease(); true }
                if (finished == null) hold() else if (released) tap()
            }
        )
    }
}

@Composable
private fun AppIcon(icon: ImageBitmap?, size: Int) {
    if (icon != null) {
        Image(icon, contentDescription = null, modifier = Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)))
    }
}

/** [target] 可以是包名或应用名，找不到时显示本应用。 */
private fun resolveApp(context: Context, target: String): Pair<String, ImageBitmap?> {
    val packageManager = context.packageManager
    val info =
        runCatching { packageManager.getApplicationInfo(target, 0) }.getOrNull()
            ?: target.takeIf { it.isNotBlank() }?.let { name ->
                packageManager.getInstalledApplications(0).firstOrNull {
                    packageManager.getApplicationLabel(it).toString().equals(name, ignoreCase = true)
                }
            }
            ?: context.applicationInfo
    val icon = runCatching { packageManager.getApplicationIcon(info).toBitmap(96, 96).asImageBitmap() }.getOrNull()
    return packageManager.getApplicationLabel(info).toString() to icon
}
