package com.ai.assistance.operit.core.tools

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.ai.assistance.operit.R
import com.ai.assistance.operit.data.model.AITool
import com.ai.assistance.operit.data.model.ToolResult
import com.ai.assistance.operit.ui.common.displays.UIAutomationProgressOverlay
import com.ai.assistance.operit.util.AppLogger
import kotlin.math.abs

/**
 * 当 AI 直接调用点击 / 滑动 / 输入等手机操作工具时，在屏幕上方显示悬浮条：
 * 第几步、下一步要做什么，并提供"暂停"和"停止"。
 */
class AgentActionOverlayHook(
    context: Context,
    private val describe: (AITool) -> String,
) : AIToolHook {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val overlay get() = UIAutomationProgressOverlay.getInstance(appContext)

    @Volatile private var step = 0
    @Volatile private var shown = false
    @Volatile private var paused = false
    @Volatile private var blockUntil = 0L
    @Volatile private var note: String? = null
    @Volatile private var lastAction: String? = null
    @Volatile private var targetApp: String? = null

    private val hideRunnable = Runnable {
        shown = false
        step = 0
        paused = false
        note = null
        lastAction = null
        targetApp = null
        overlay.setBorderEnabled(false)
        overlay.hide()
    }

    private fun isActionTool(name: String) = name in ACTION_TOOLS

    override fun onToolCallIntercept(tool: AITool): AIToolHookDecision {
        if (!isActionTool(tool.name)) return AIToolHookDecision.Allow

        if (System.currentTimeMillis() < blockUntil) {
            return AIToolHookDecision.Block(
                "The user stopped the automation from the floating bar. Stop all phone actions now and tell the user you stopped."
            )
        }
        if (!Settings.canDrawOverlays(appContext)) return AIToolHookDecision.Allow

        try {
            handler.removeCallbacks(hideRunnable)
            // 读屏幕 / 截图不算一步，也不覆盖上一个动作的文字
            val observing = tool.name in OBSERVE_TOOLS
            if (!observing) {
                step += 1
                lastAction = actionText(tool)
            }
            val text = lastAction ?: appContext.getString(R.string.automation_looking)
            tool.param("package_name")?.let { targetApp = it }
            if (!shown) {
                shown = true
                overlay.show(
                    totalSteps = 0,
                    initialStatus = text,
                    onCancel = {
                        blockUntil = System.currentTimeMillis() + STOP_WINDOW_MS
                        hideRunnable.run()
                    },
                    onToggleTakeOver = { p ->
                        paused = p
                        // 暂停期间浮条不能自己消失
                        handler.removeCallbacks(hideRunnable)
                        if (!p) handler.postDelayed(hideRunnable, IDLE_HIDE_MS)
                    },
                    onInterject = { note = it },
                )
                overlay.setBorderEnabled(true)
            }
            overlay.updateProgress(
                step,
                0,
                text,
                targetApp = targetApp
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to show action overlay", e)
        }

        // 暂停：等用户点继续或停止（最长 10 分钟）
        var waited = 0L
        while (paused && waited < PAUSE_MAX_MS) {
            if (System.currentTimeMillis() < blockUntil) break
            try {
                Thread.sleep(200)
            } catch (_: InterruptedException) {
                break
            }
            waited += 200
        }
        if (System.currentTimeMillis() < blockUntil) {
            return AIToolHookDecision.Block(
                "The user stopped the automation from the floating bar. Stop all phone actions now and tell the user you stopped."
            )
        }
        note?.let {
            note = null
            return AIToolHookDecision.Block(
                "The user sent this message from the floating bar, so this action was not run: $it\nFollow it and continue."
            )
        }
        return AIToolHookDecision.Allow
    }

    override fun onToolExecutionResult(tool: AITool, result: ToolResult) {
        if (!isActionTool(tool.name) || !shown) return
        // 读屏结果里带有当前应用的包名，用来显示它的名字和图标
        val page = result.result as? UIPageResultData ?: return
        targetApp = page.packageName
        overlay.updateProgress(
            step,
            0,
            lastAction ?: appContext.getString(R.string.automation_looking),
            targetApp = targetApp
        )
    }

    private fun AITool.param(name: String) =
        parameters.firstOrNull { it.name == name }?.value?.takeIf { it.isNotBlank() }

    private fun actionText(tool: AITool): String {
        fun s(id: Int, vararg args: Any) = appContext.getString(id, *args)
        return when (tool.name) {
            "tap", "click_element" -> s(R.string.automation_action_tap)
            "long_press" -> s(R.string.automation_action_long_press)
            "swipe" -> {
                val dx = (tool.param("end_x")?.toFloatOrNull() ?: 0f) -
                    (tool.param("start_x")?.toFloatOrNull() ?: 0f)
                val dy = (tool.param("end_y")?.toFloatOrNull() ?: 0f) -
                    (tool.param("start_y")?.toFloatOrNull() ?: 0f)
                s(
                    if (abs(dx) > abs(dy)) {
                        if (dx < 0) R.string.automation_action_swipe_left
                        else R.string.automation_action_swipe_right
                    } else {
                        if (dy < 0) R.string.automation_action_swipe_up
                        else R.string.automation_action_swipe_down
                    }
                )
            }
            "set_input_text" -> s(R.string.automation_action_input, tool.param("text").orEmpty())
            "press_key" -> s(R.string.automation_action_key, tool.param("key_code").orEmpty())
            "start_app" -> s(R.string.automation_action_open_app)
            else -> describe(tool)
        }
    }

    override fun onToolExecutionFinished(tool: AITool) {
        if (!isActionTool(tool.name) || !shown) return
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, IDLE_HIDE_MS)
    }

    private companion object {
        const val TAG = "AgentActionOverlayHook"
        const val IDLE_HIDE_MS = 8000L
        const val STOP_WINDOW_MS = 20000L
        const val PAUSE_MAX_MS = 10 * 60 * 1000L
        val OBSERVE_TOOLS = setOf("get_page_info", "capture_screenshot")
        val ACTION_TOOLS =
            setOf(
                "tap",
                "long_press",
                "swipe",
                "click_element",
                "set_input_text",
                "press_key",
                "start_app",
                "get_page_info",
                "capture_screenshot",
            )
    }
}
