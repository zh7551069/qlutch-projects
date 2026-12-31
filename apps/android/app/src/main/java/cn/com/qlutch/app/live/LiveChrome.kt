package cn.com.qlutch.app.live

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Card = Color.White
private val Accent = Color(0xFF5B6CFF)
private val Muted = Color(0xFF8B90A8)
private val Ink = Color(0xFF20244A)
private val Soft = Color(0xFFE8EAF5)
private val Bad = Color(0xFFE85D5D)

@Composable
internal fun LiveRoomChrome(
    room: LiveRoom,
    chatOpen: Boolean,
    emojiOpen: Boolean,
    draft: String,
    onDraft: (String) -> Unit,
    onToggleChat: () -> Unit,
    onToggleEmoji: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSendReaction: (String) -> Unit,
    onCloseChat: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            room.reactions.takeLast(5).forEach { rx ->
                Text(rx.name + " " + rx.emoji, color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Soft).clickable(onClick = onToggleChat),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (chatOpen) "关闭" else "消息", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                if (room.messages.isNotEmpty() && !chatOpen) {
                    Box(
                        Modifier.align(Alignment.TopEnd).size(16.dp).clip(CircleShape).background(Bad),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("" + minOf(room.messages.size, 9), color = Color.White, fontSize = 9.sp)
                    }
                }
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Soft).clickable(onClick = onToggleEmoji),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (emojiOpen) "关闭" else "表情", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (emojiOpen) {
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 72.dp)
                    .clip(RoundedCornerShape(16.dp)).background(Card).padding(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("👍", "❤️", "😂", "🔥", "👏", "🎉").forEach { e ->
                        Text(e, fontSize = 22.sp, modifier = Modifier.clickable { onSendReaction(e) }.padding(4.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                listOf("加油！", "好快！", "再来！").forEach { phrase ->
                    Text(phrase, color = Ink, modifier = Modifier.clickable { onSendReaction(phrase) }.padding(vertical = 4.dp))
                }
            }
        }
        if (chatOpen) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(320.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(Card).padding(16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("消息", color = Ink, fontWeight = FontWeight.Bold)
                    Text("关闭", color = Accent, modifier = Modifier.clickable(onClick = onCloseChat))
                }
                Spacer(Modifier.height(8.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    room.messages.takeLast(50).forEach { m ->
                        val label = if (m.kind == "system") m.text else (m.name + ": " + m.text)
                        Text(
                            label,
                            color = if (m.kind == "system") Muted else Ink,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("图片", color = Muted, modifier = Modifier.padding(end = 8.dp))
                    Text("语音", color = Muted, modifier = Modifier.padding(end = 8.dp))
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraft,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Soft).padding(10.dp),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (draft.isEmpty()) Text("Type message", color = Muted, fontSize = 13.sp)
                            inner()
                        },
                    )
                    Text(
                        "发送",
                        color = Accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            val text = draft.trim()
                            if (text.isNotEmpty()) onSendMessage(text)
                        }.padding(8.dp),
                    )
                }
            }
        }
    }
}
