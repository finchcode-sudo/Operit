package com.ai.assistance.operit.core.tools

import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** AI 向用户提问（选择题 / 自由回答）的总线：工具侧阻塞等待，界面侧展示并回传答案。 */
object UserQuestionBus {
    data class Question(
        val id: String,
        val question: String,
        val options: List<String>,
        val allowCustom: Boolean,
        val deferred: CompletableDeferred<String?>,
    )

    private val askLock = Mutex()
    private val _pending = MutableStateFlow<Question?>(null)
    val pending: StateFlow<Question?> = _pending.asStateFlow()

    /** 返回用户的回答；用户选择"不回答"返回 null；超时返回 null。 */
    fun ask(
        question: String,
        options: List<String>,
        allowCustom: Boolean,
        timeoutMs: Long = 10 * 60 * 1000L,
    ): String? =
        runBlocking(Dispatchers.IO) {
            askLock.withLock {
                val q =
                    Question(
                        id = UUID.randomUUID().toString(),
                        question = question,
                        options = options,
                        allowCustom = allowCustom,
                        deferred = CompletableDeferred(),
                    )
                _pending.value = q
                try {
                    withTimeoutOrNull(timeoutMs) { q.deferred.await() }
                } finally {
                    if (_pending.value?.id == q.id) _pending.value = null
                }
            }
        }

    fun answer(id: String, text: String?) {
        val q = _pending.value ?: return
        if (q.id != id) return
        q.deferred.complete(text)
        _pending.value = null
    }
}
