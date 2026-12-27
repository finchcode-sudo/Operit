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
 * 把 AI 的工具调用和结果以注释行的形式打印到终端页的 Local 标签：
 *   ~ $ # ▶ delete_file /storage/...
 *   ~ $ # ✓ Successfully deleted ...
 * 终端类工具本身就在 Local 标签里跑，不重复打印。
 * 只在终端没在跑命令、也不在交互输入时才写入，避免干扰正在运行的程序。
 */
class TerminalMirrorHook(context: Context) : AIToolHook {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val busy = AtomicBoolean(false)

    override fun onToolExecutionStarted(tool: AITool) {
        if (skip(tool.name)) return
        val firstParam = tool.parameters.firstOrNull()?.value.orEmpty()
        write("▶ ${tool.name} ${oneLine(firstParam, 120)}".trim())
    }

    override fun onToolExecutionResult(tool: AITool, result: ToolResult) {
        if (skip(tool.name)) return
        val text = if (result.success) {
            "✓ " + oneLine(result.result.toString(), 200)
        } else {
            "✗ " + oneLine(result.error ?: result.result.toString(), 200)
        }
        write(text)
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

    private fun write(line: String) {
        scope.launch {
            try {
                val terminal = Terminal.getInstance(appContext)
                val sessions = terminal.terminalState.value.sessions
                val session = sessions.firstOrNull { it.title == "Local" } ?: return@launch
                if (session.initState != com.ai.assistance.operit.terminal.data.SessionInitState.READY) return@launch
                if (session.isInteractiveMode || session.isWaitingForInteractiveInput) return@launch
                if (session.currentExecutingCommand?.isExecuting == true) return@launch
                if (session.commandQueue.isNotEmpty()) return@launch
                // 以 # 开头的一行，shell 只回显、不执行
                terminal.sendInput(session.id, "# $line\r")
            } catch (e: Exception) {
                AppLogger.w("TerminalMirrorHook", "写入终端失败", e)
            }
        }
    }
}
