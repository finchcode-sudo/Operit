package com.ai.assistance.operit.ui.features.chat.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ai.assistance.operit.core.tools.UserQuestionBus

/** 显示 AI 提出的问题，用户点选项即可回答，不必在输入框里打字。 */
@Composable
fun UserQuestionDialog() {
    val question by UserQuestionBus.pending.collectAsState()
    val q = question ?: return

    var selected by remember(q.id) { mutableStateOf<String?>(null) }
    var custom by remember(q.id) { mutableStateOf("") }
    val customChosen = selected == CUSTOM_KEY
    val answer = if (customChosen) custom.trim() else selected

    AlertDialog(
        onDismissRequest = {},
        title = { Text("有个问题想问你") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(q.question, style = MaterialTheme.typography.bodyLarge)
                q.options.forEach { option ->
                    Row(
                        modifier =
                            Modifier.fillMaxWidth().selectable(
                                selected = selected == option,
                                onClick = { selected = option },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == option, onClick = { selected = option })
                        Text(option, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                if (q.allowCustom || q.options.isEmpty()) {
                    Row(
                        modifier =
                            Modifier.fillMaxWidth().selectable(
                                selected = customChosen,
                                onClick = { selected = CUSTOM_KEY },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = customChosen, onClick = { selected = CUSTOM_KEY })
                        Text("其他回答", modifier = Modifier.padding(start = 4.dp))
                    }
                    if (customChosen) {
                        OutlinedTextField(
                            value = custom,
                            onValueChange = { custom = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("输入你的回答") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !answer.isNullOrBlank(),
                onClick = { UserQuestionBus.answer(q.id, answer) },
            ) {
                Text("提交")
            }
        },
        dismissButton = {
            TextButton(onClick = { UserQuestionBus.answer(q.id, null) }) { Text("不回答") }
        },
    )
}

private const val CUSTOM_KEY = "\u0000custom"
