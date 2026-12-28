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
        if (aiCalls.get() <= 0) return true // 不是 AI 发起的调用（插件、后台检查等）不显示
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

    // ---- 按聊天分开保存，终端只显示当前聊天的 A/B ----
    private val histories = HashMap<String, ArrayDeque<String>>()
    private var lastParser: Any? = null
    private var displayedChat: String? = null
    private val historyDir by lazy { java.io.File(appContext.filesDir, "terminal_mirror").also { it.mkdirs() } }

    private fun fileFor(chat: String) =
        java.io.File(historyDir, chat.filter { it.isLetterOrDigit() || it == '-' || it == '_' } + ".log")

    private fun historyOf(chat: String): ArrayDeque<String> = histories.getOrPut(chat) {
        val q = ArrayDeque<String>()
        runCatching {
            val file = fileFor(chat)
            if (file.exists()) file.readLines().takeLast(MAX_HISTORY).forEach { q.addLast(it.replace('\u0001', '\n')) }
        }
        q
    }

    private fun remember(chat: String, line: String) {
        synchronized(histories) {
            val q = historyOf(chat)
            q.addLast(line)
            while (q.size > MAX_HISTORY) q.removeFirst()
            runCatching { fileFor(chat).writeText(q.joinToString("\n") { it.replace('\n', '\u0001') }) }
        }
    }

    /** 让终端显示和「当前查看的聊天」一致：换了聊天就清屏并补回该聊天的记录 */
    private fun syncDisplay(session: com.ai.assistance.operit.terminal.data.TerminalSessionData) {
        synchronized(histories) {
            val chat = viewedChat ?: return
            val parser = session.ansiParser
            val parserChanged = lastParser !== parser
            if (!parserChanged && displayedChat == chat) return
            if (!parserChanged) parser.parse("\u001b[2J\u001b[3J\u001b[H")
            lastParser = parser
            displayedChat = chat
            val q = historyOf(chat)
            if (q.isNotEmpty()) parser.parse(q.joinToString("") { "\r\n$it\r\n" })
        }
    }

    private fun localSession(terminal: Terminal): com.ai.assistance.operit.terminal.data.TerminalSessionData? {
        val session = terminal.terminalState.value.sessions.firstOrNull { it.title == "Local" } ?: return null
        if (session.initState != com.ai.assistance.operit.terminal.data.SessionInitState.READY) return null
        return session
    }

    /** 用户切换聊天：只在终端已经存在时才动它，绝不在这里初始化终端 */
    fun onViewedChatChanged(chatId: String?) {
        viewedChat = chatId
        scope.launch {
            try {
                val terminal = Terminal.peekInstance() ?: return@launch
                val session = localSession(terminal) ?: return@launch
                if (!session.isFullscreen) syncDisplay(session)
            } catch (e: Exception) {
                AppLogger.w("TerminalMirrorHook", "切换聊天同步终端失败", e)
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
                terminal.terminalState.collect {
                    val session = localSession(terminal) ?: return@collect
                    if (!session.isFullscreen) syncDisplay(session)
                }
            } catch (e: Exception) {
                AppLogger.w("TerminalMirrorHook", "监听终端失败", e)
            }
        }
    }

    private fun write(line: String) {
        val chat = aiChatId ?: viewedChat ?: "default"
        scope.launch {
            try {
                if (viewedChat == null) viewedChat = chat
                if (chat != viewedChat) { // 后台聊天的记录只存档，不上屏
                    remember(chat, line)
                    return@launch
                }
                val terminal = Terminal.getInstance(appContext)
                startObserving(terminal)
                val session = localSession(terminal)
                if (session == null || session.isFullscreen) {
                    remember(chat, line)
                    return@launch
                }
                synchronized(histories) {
                    syncDisplay(session) // 先补回本聊天已有的记录
                    // 直接写入终端显示，不经过 pty，不会被 shell 回显或执行
                    session.ansiParser.parse("\r\n$line\r\n")
                    remember(chat, line)
                }
            } catch (e: Exception) {
                AppLogger.w("TerminalMirrorHook", "写入终端失败", e)
            }
        }
    }

    companion object {
        /** 正在执行的 AI 工具调用批次数，>0 时才镜像到终端 */
        val aiCalls = java.util.concurrent.atomic.AtomicInteger(0)
        @Volatile var aiChatId: String? = null
        @Volatile var viewedChat: String? = null
        @Volatile private var instance: TerminalMirrorHook? = null
        private const val MAX_HISTORY = 200

        fun onChatChanged(chatId: String?) {
            instance?.onViewedChatChanged(chatId) ?: run { viewedChat = chatId }
        }
    }

    init {
        instance = this
    }
}
