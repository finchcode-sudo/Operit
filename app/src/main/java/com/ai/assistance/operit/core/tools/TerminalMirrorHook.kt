package com.ai.assistance.operit.core.tools

import android.content.Context
import com.ai.assistance.operit.core.tools.system.Terminal
import com.ai.assistance.operit.data.model.AITool
import com.ai.assistance.operit.data.model.ToolResult
import com.ai.assistance.operit.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 把 AI 的工具调用(A)和结果(B)像对话一样打印到终端页的 Local 标签：
 *   A delete_file /storage/...        （AI 的输入）
 *   B Successfully deleted ...        （工具输出）
 * 直接写入终端显示，终端类工具本身就在 Local 标签里跑，不重复打印。
 */
class TerminalMirrorHook(context: Context) : AIToolHook {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val busy = AtomicBoolean(false)

    override fun onToolExecutionStarted(tool: AITool) {
        if (skip(tool.name)) return
        val keys = listOf("path", "file_path", "url", "command", "query", "package_name", "text", "name")
        val key = tool.parameters.firstOrNull { p -> p.name.lowercase() in keys && p.value.isNotBlank() }
            ?: tool.parameters.firstOrNull { it.value.isNotBlank() }
        val params = key?.value.orEmpty()
        write("\u001b[1;36mA\u001b[0m \u001b[36m${tool.name} ${oneLine(params, 200)}\u001b[0m".trimEnd())
    }

    override fun onToolExecutionResult(tool: AITool, result: ToolResult) {
        if (skip(tool.name)) return
        val ok = result.success
        val body = if (ok) result.result.toString() else (result.error ?: result.result.toString())
        val color = if (ok) "32" else "31"
        write("\u001b[1;${color}mB\u001b[0m \u001b[${color}m${multiLine(body, 1200, 20)}\u001b[0m")
    }

    private fun skip(name: String): Boolean {
        val n = name.lowercase()
        // 终端类工具的命令和输出本来就显示在终端里
        return n.contains("terminal")
    }

    private fun oneLine(text: String, max: Int): String {
        val flat = text
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .filter { it >= ' ' && it != '\u007f' }
            .trim()
        return if (flat.length > max) flat.take(max) + "…" else flat
    }

    private fun multiLine(text: String, maxChars: Int, maxLines: Int): String {
        val clean = text.replace("\r", "").filter { it == '\n' || (it >= ' ' && it != '\u007f') }.trim()
        val lines = clean.lines()
        var out = lines.take(maxLines).joinToString("\r\n  ")
        if (out.length > maxChars) out = out.take(maxChars) + "…"
        else if (lines.size > maxLines) out += "…"
        return out
    }

    private fun write(line: String) {
        scope.launch {
            try {
                val terminal = Terminal.getInstance(appContext)
                val session = terminal.terminalState.value.sessions.firstOrNull { it.title == "Local" } ?: return@launch
                if (session.isFullscreen) return@launch
                // 直接写入终端显示，不经过 pty，不会被 shell 回显或执行
                session.ansiParser.parse("\r\n$line\r\n")
            } catch (e: Exception) {
                AppLogger.w("TerminalMirrorHook", "写入终端失败", e)
            }
        }
    }
}
