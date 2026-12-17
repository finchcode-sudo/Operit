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

    // 最近实际调用过的工具，展开浮条可以看到
    private val history = ArrayDeque<String>()

    // 上一次读到的屏幕，用来把点击坐标换成按钮文字
    @Volatile private var lastPage: SimplifiedUINode? = null

    private val hideRunnable = Runnable {
        shown = false
        step = 0
        paused = false
        note = null
        lastAction = null
        targetApp = null
        synchronized(history) { history.clear() }
        overlay.setBorderEnabled(false)
        overlay.hide()
    }

    private fun isActionTool(name: String) = name in ACTION_TOOLS

    override fun onToolCallIntercept(tool: AITool): AIToolHookDecision {
        val shellInput = shellInput(tool)
        if (!isActionTool(tool.name) && shellInput == null) {
            // 浮条已经出来时，其他工具也显示名字；不算一步，也不拦截
            if (shown) showOtherTool(tool)
            return AIToolHookDecision.Allow
        }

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
                lastAction = shellInput ?: actionText(tool)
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
                thinking = record(tool),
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
        lastPage = page.uiElements
        overlay.updateProgress(
            step,
            0,
            lastAction ?: appContext.getString(R.string.automation_looking),
            targetApp = targetApp
        )
    }

    private fun showOtherTool(tool: AITool) {
        handler.removeCallbacks(hideRunnable)
        overlay.updateProgress(
            step,
            0,
            appContext.getString(R.string.automation_action_tool, tool.name),
            thinking = record(tool),
            targetApp = targetApp
        )
    }

    /** 记一条调用记录，返回最新在前的整段文字。 */
    private fun record(tool: AITool): String = synchronized(history) {
        val detail = tool.param("command")?.let { " $it" }.orEmpty()
        history.addFirst((tool.name + detail).take(80))
        while (history.size > HISTORY_SIZE) history.removeLast()
        history.joinToString("\n")
    }

    /** shell / 终端里用 input、am start 操作手机时，返回动作文字；否则返回 null。 */
    private fun shellInput(tool: AITool): String? {
        val command = tool.param("command") ?: return null
        val match = SHELL_ACTION.find(command) ?: return null
        val id = when (match.groupValues[1]) {
            "tap" -> {
                val at = Regex("""tap\s+(\d+)\s+(\d+)""").find(command)?.groupValues
                return tapText(at?.get(1)?.toIntOrNull(), at?.get(2)?.toIntOrNull(), longPress = false)
            }
            "swipe" -> {
                val n = Regex("""swipe\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)""").find(command)
                    ?.groupValues?.drop(1)?.map { it.toFloat() }
                when {
                    n == null -> R.string.automation_action_swipe_up
                    abs(n[2] - n[0]) > abs(n[3] - n[1]) ->
                        if (n[2] < n[0]) R.string.automation_action_swipe_left
                        else R.string.automation_action_swipe_right
                    n[3] < n[1] -> R.string.automation_action_swipe_up
                    else -> R.string.automation_action_swipe_down
                }
            }
            "text" -> return appContext.getString(
                R.string.automation_action_input,
                command.substringAfter("input text").trim().take(20)
            )
            "keyevent" -> return appContext.getString(
                R.string.automation_action_key,
                command.substringAfter("keyevent").trim().take(20)
            )
            else -> R.string.automation_action_open_app
        }
        return appContext.getString(id)
    }

    private fun AITool.param(name: String) =
        parameters.firstOrNull { it.name == name }?.value?.takeIf { it.isNotBlank() }

    /** "点「发送」"；找不到文字时取最近的文字，再不行只说大致位置，不显示数字。 */
    private fun tapText(x: Int?, y: Int?, longPress: Boolean): String {
        val plain = if (longPress) R.string.automation_action_long_press else R.string.automation_action_tap
        if (x == null || y == null) return appContext.getString(plain)
        val (label, pos) = labelAt(x, y)
        return if (label != null) {
            appContext.getString(
                if (longPress) R.string.automation_action_long_press_on else R.string.automation_action_tap_on,
                label.short()
            )
        } else if (pos != null) {
            appContext.getString(plain) + " " + pos
        } else {
            appContext.getString(plain)
        }
    }

    /** 返回 (控件文字, 大致位置)。先找包含该点的最小控件，再找最近的文字控件。 */
    private fun labelAt(x: Int, y: Int): Pair<String?, String?> {
        val root = lastPage ?: return null to null
        val hits = mutableListOf<Pair<Long, SimplifiedUINode>>()
        val texts = mutableListOf<Triple<Long, Int, String>>()
        var screen = 0L
        var maxX = 0
        var maxY = 0
        fun walk(node: SimplifiedUINode) {
            bounds(node.bounds)?.let { b ->
                val area = (b[2] - b[0]).toLong() * (b[3] - b[1])
                screen = maxOf(screen, area)
                maxX = maxOf(maxX, b[2])
                maxY = maxOf(maxY, b[3])
                if (x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) hits.add(area to node)
                val own = node.text?.takeIf { it.isNotBlank() } ?: node.contentDesc?.takeIf { it.isNotBlank() }
                if (own != null) {
                    val dx = (x - (b[0] + b[2]) / 2).toLong()
                    val dy = (y - (b[1] + b[3]) / 2).toLong()
                    texts.add(Triple(dx * dx + dy * dy, maxOf(b[2] - b[0], b[3] - b[1]), own))
                }
            }
            node.children.forEach(::walk)
        }
        walk(root)
        val inside = hits.sortedBy { it.first }
            .takeWhile { it.first <= screen / 6 }
            .firstNotNullOfOrNull { firstLabel(it.second) }
        if (inside != null) return inside to null
        val near = texts.minByOrNull { it.first }
        val limit = if (maxX > 0) (maxX / 6L) else 200L
        if (near != null && near.first <= limit * limit) return near.third to null
        if (maxX <= 0 || maxY <= 0) return null to null
        val v = when { y * 3 < maxY -> R.string.automation_pos_top; y * 3 < maxY * 2 -> R.string.automation_pos_mid; else -> R.string.automation_pos_bottom }
        val h = when { x * 3 < maxX -> R.string.automation_pos_left; x * 3 < maxX * 2 -> R.string.automation_pos_center; else -> R.string.automation_pos_right }
        return null to (appContext.getString(v) + appContext.getString(h))
    }

    private fun firstLabel(node: SimplifiedUINode): String? =
        node.text?.takeIf { it.isNotBlank() }
            ?: node.contentDesc?.takeIf { it.isNotBlank() }
            ?: node.children.firstNotNullOfOrNull { firstLabel(it) }

    private fun bounds(text: String?): List<Int>? =
        text?.let { Regex("-?\\d+").findAll(it).map { m -> m.value.toInt() }.toList() }
            ?.takeIf { it.size == 4 }

    private fun String.short() = replace('\n', ' ').let { if (it.length > 12) it.take(12) + "…" else it }

    private fun actionText(tool: AITool): String {
        fun s(id: Int, vararg args: Any) = appContext.getString(id, *args)
        return when (tool.name) {
            "tap", "long_press" -> tapText(
                tool.param("x")?.toFloatOrNull()?.toInt(),
                tool.param("y")?.toFloatOrNull()?.toInt(),
                longPress = tool.name == "long_press"
            )
            "click_element" -> {
                val own = tool.param("text") ?: tool.param("contentDesc")
                val at = bounds(tool.param("bounds"))
                when {
                    own != null -> s(R.string.automation_action_tap_on, own.short())
                    at != null -> tapText((at[0] + at[2]) / 2, (at[1] + at[3]) / 2, longPress = false)
                    else -> tool.param("resourceId")?.let {
                        s(R.string.automation_action_tap_on, it.substringAfterLast('/').short())
                    } ?: s(R.string.automation_action_tap)
                }
            }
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
        if (!shown || paused) return
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, IDLE_HIDE_MS)
    }

    private companion object {
        const val TAG = "AgentActionOverlayHook"
        // 模型两步之间常常要想十几秒，太短会把上一个动作清掉
        const val IDLE_HIDE_MS = 45_000L
        const val HISTORY_SIZE = 20
        val SHELL_ACTION =
            Regex("""\b(?:input\s+(?:touchscreen\s+)?(tap|swipe|text|keyevent)|(am\s+start|monkey\s+-p))\b""")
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
