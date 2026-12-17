package com.ai.assistance.operit.core.tools

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.ai.assistance.operit.data.model.AITool
import com.ai.assistance.operit.ui.common.displays.UIAutomationProgressOverlay
import com.ai.assistance.operit.util.AppLogger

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

    private val hideRunnable = Runnable {
        shown = false
        step = 0
        paused = false
        note = null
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
            step += 1
            val text = describe(tool)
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
                targetApp = tool.parameters.firstOrNull { it.name == "package_name" }?.value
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
