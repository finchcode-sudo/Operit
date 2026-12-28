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

    private val history = ArrayDeque<String>()
    private var lastParser: Any? = null
    private val historyFile by lazy { java.io.File(appContext.filesDir, "terminal_mirror.log") }

    init {
        runCatching {
            if (historyFile.exists()) {
                historyFile.readLines().takeLast(MAX_HISTORY).forEach { history.addLast(it.replace('\u0001', '\n')) }
            }
        }
    }

    private var observing = false

    /**
     * 第一次真正要写终端时才去碰 Terminal：终端初始化会短暂替换系统的 BC 安全提供者，
     * 如果在应用启动时就初始化，会和主线程创建 OkHttpClient 撞上，导致 BKS not found 崩溃。
     */
    private fun startObserving(terminal: Terminal) {
        if (observing) return
        observing = true
        scope.launch {
            try {
                terminal.terminalState.collect { state ->
                    val session = state.sessions.firstOrNull { it.title == "Local" } ?: return@collect
                    if (session.initState != com.ai.assistance.operit.terminal.data.SessionInitState.READY) return@collect
                    ensureReplayed(session)
                }
            } catch (e: Exception) {
                AppLogger.w("TerminalMirrorHook", "监听终端失败", e)
            }
        }
    }

    private fun ensureReplayed(session: com.ai.assistance.operit.terminal.data.TerminalSessionData) {
        synchronized(history) {
            val parser = session.ansiParser
            if (lastParser === parser) return
            lastParser = parser
            if (history.isNotEmpty()) {
                parser.parse(history.joinToString("") { "\r\n$it\r\n" })
            }
        }
    }

    private fun remember(line: String) {
        synchronized(history) {
            history.addLast(line)
            while (history.size > MAX_HISTORY) history.removeFirst()
            runCatching { historyFile.writeText(history.joinToString("\n") { it.replace('\n', '\u0001') }) }
        }
    }

    private fun write(line: String) {
        scope.launch {
            try {
                val terminal = Terminal.getInstance(appContext)
                startObserving(terminal)
                val session = terminal.terminalState.value.sessions.firstOrNull { it.title == "Local" } ?: return@launch
                if (session.isFullscreen || session.initState != com.ai.assistance.operit.terminal.data.SessionInitState.READY) {
                    remember(line)
                    return@launch
                }
                synchronized(history) {
                    if (lastParser !== session.ansiParser) {
                        // 新的终端显示：先把之前的历史补回
                        lastParser = session.ansiParser
                        if (history.isNotEmpty()) {
                            session.ansiParser.parse(history.joinToString("") { "\r\n$it\r\n" })
                        }
                    }
                    // 直接写入终端显示，不经过 pty，不会被 shell 回显或执行
                    session.ansiParser.parse("\r\n$line\r\n")
                }
                remember(line)
            } catch (e: Exception) {
                AppLogger.w("TerminalMirrorHook", "写入终端失败", e)
            }
        }
    }

    companion object {
        private const val MAX_HISTORY = 200
    }
}
