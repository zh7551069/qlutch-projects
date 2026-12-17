package cn.com.qlutch.app.chat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ui.showCapsule
import kotlinx.coroutines.delay

class AiChatActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val fromFlow = intent.getBooleanExtra(EXTRA_FROM_FLOW, false)
        setContent {
            AiChatScreen(
                fromFlow = fromFlow,
                onBack = { finish() },
                onDeletedHome = {
                    setResult(RESULT_OK, Intent().putExtra(EXTRA_DELETE_HOME, true))
                    finish()
                },
            )
        }
    }

    companion object {
        const val EXTRA_FROM_FLOW = "from_flow"
        const val EXTRA_DELETE_HOME = "delete_home"
        fun intent(context: Context, fromFlow: Boolean = false): Intent =
            Intent(context, AiChatActivity::class.java).putExtra(EXTRA_FROM_FLOW, fromFlow)
    }
}

@Composable
internal fun AiChatScreen(
    fromFlow: Boolean,
    onBack: () -> Unit,
    onDeletedHome: () -> Unit,
) {
    var state by remember { mutableStateOf(AiChatLogic.State(title = "AI 聊天")) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(900)
        state = AiChatLogic.afterFirstThought(state, "未命名知识包")
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FA))
            .statusBarsPadding()
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) { Text("返回") }
            Text(state.title, modifier = Modifier.weight(1f), fontSize = 18.sp)
            TextButton(onClick = { showDelete = true }) { Text("更多") }
        }

        when (state.phase) {
            AiChatLogic.Phase.ThinkingFirst -> Text("思考中…")
            AiChatLogic.Phase.Landing -> {
                Text("学习方式")
                TextButton(onClick = { state = state.copy(mode = AiChatLogic.LearningMode.Memory) }) {
                    Text("记忆模式 / 生成题卡")
                }
                TextButton(onClick = {
                    state = state.copy(mode = AiChatLogic.LearningMode.Notes)
                    showCapsule(AiChatLogic.TOAST_CLOSED)
                }) { Text("笔记 / 生成笔记") }
                TextButton(onClick = {
                    state = state.copy(mode = AiChatLogic.LearningMode.StepByStep)
                    showCapsule(AiChatLogic.TOAST_CLOSED)
                }) { Text("逐步讲解") }
                AiChatLogic.primaryLabel(state.mode)?.let { label ->
                    Button(onClick = {
                        if (AiChatLogic.notesOrStepToast(state.mode)) {
                            showCapsule(AiChatLogic.TOAST_CLOSED)
                        } else {
                            state = AiChatLogic.onStartMemory(state)
                        }
                    }) { Text(label) }
                }
                Text(state.packName)
            }
            AiChatLogic.Phase.SaveSheet -> {
                Text("保存题卡到")
                Text("新知识包名称：" + state.packName)
                Button(onClick = {
                    state = AiChatLogic.onSaved(state, jobId = "pending", packId = "pending")
                }) { Text("保存") }
                TextButton(onClick = { state = AiChatLogic.onCancelSave(state) }) { Text("关闭") }
            }
            AiChatLogic.Phase.GeneratingCards -> {
                Text("我们来学习 " + state.packName + "！")
                Text("正在生成题卡")
                Text("已生成 " + state.generatedCount + " 张题卡")
                Text(state.latestCardTitle)
            }
            AiChatLogic.Phase.MapReady -> {
                Text("知识地图（公共组件接入中）")
                Button(onClick = onBack) { Text("查看知识包") }
            }
            AiChatLogic.Phase.Failed -> Text(AiChatLogic.FAIL_GENERATE)
        }

        if (showDelete) {
            Box(Modifier.padding(top = 24.dp)) {
                Column {
                    Text(AiChatLogic.DELETE_CONFIRM)
                    Row {
                        TextButton(onClick = { showDelete = false }) { Text("取消") }
                        TextButton(onClick = onDeletedHome) { Text("删除") }
                    }
                }
            }
        }
        if (fromFlow) {
            Text("来自注册拍照（首包引导完成时机待辉确认）", fontSize = 12.sp, color = Color.Gray)
        }
    }
}
