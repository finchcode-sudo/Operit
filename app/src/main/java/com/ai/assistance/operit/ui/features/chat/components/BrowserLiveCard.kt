package com.ai.assistance.operit.ui.features.chat.components

import android.content.Context
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.collectAsState
import com.ai.assistance.operit.R
import com.ai.assistance.operit.core.tools.defaultTool.standard.StandardBrowserSessionTools
import com.ai.assistance.operit.core.tools.defaultTool.websession.browser.BrowserLiveState
import com.ai.assistance.operit.core.tools.defaultTool.websession.browser.WebSessionBrowserHost

/** AI 用浏览器时显示在输入框上方的卡片，点开是实时画面。 */
@Composable
fun BrowserLiveCard(modifier: Modifier = Modifier) {
    val state by BrowserLiveState.state.collectAsState()
    var showPanel by remember { mutableStateOf(false) }
    if (!state.hasSession) {
        showPanel = false
        return
    }

    val page = state.title.ifBlank { state.url }
    val action = state.runningTool?.let { stringResource(browserActionLabel(it)) }
    val headline =
        if (action != null) stringResource(R.string.browser_live_using, action)
        else stringResource(R.string.browser_live_idle)

    if (!state.dismissed) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clickable { showPanel = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Language, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(headline, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Text(
                        page,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { BrowserLiveState.dismiss() }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                }
            }
        }
    }

    val host = StandardBrowserSessionTools.browserHost
    if (showPanel && host != null) {
        BrowserLivePanel(host, headline, state.url, onDismiss = { showPanel = false })
    }
}

@Composable
private fun BrowserLivePanel(
    host: WebSessionBrowserHost,
    headline: String,
    url: String,
    onDismiss: () -> Unit
) {
    var controllable by remember { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(headline, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(
                            url,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                AndroidView(
                    factory = { context ->
                        LiveBrowserFrame(context).also { host.attachExternalContainer(it) }
                    },
                    update = { it.controllable = controllable },
                    onRelease = { host.detachExternalContainer(it) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(onClick = { controllable = !controllable }) {
                        Text(
                            stringResource(
                                if (controllable) R.string.browser_live_watch_only
                                else R.string.browser_live_take_control
                            )
                        )
                    }
                    TextButton(
                        onClick = {
                            host.setExpanded(true)
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(R.string.browser_live_full))
                    }
                }
            }
        }
    }
}

/** 默认只看：拦住手指触摸。AI 的点击直接发给 WebView，不受影响。 */
private class LiveBrowserFrame(context: Context) : FrameLayout(context) {
    var controllable: Boolean = false
        set(value) {
            field = value
            descendantFocusability =
                if (value) ViewGroup.FOCUS_AFTER_DESCENDANTS else ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }

    init {
        controllable = false
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean =
        !controllable || super.onInterceptTouchEvent(event)

    override fun onTouchEvent(event: MotionEvent): Boolean =
        !controllable || super.onTouchEvent(event)
}

private fun browserActionLabel(toolName: String): Int =
    when (toolName) {
        "browser_navigate", "browser_navigate_back" -> R.string.browser_live_action_open
        "browser_click" -> R.string.browser_live_action_click
        "browser_type", "browser_fill_form", "browser_press_key" -> R.string.browser_live_action_type
        "browser_snapshot", "browser_take_screenshot" -> R.string.browser_live_action_view
        else -> R.string.browser_live_action_other
    }
