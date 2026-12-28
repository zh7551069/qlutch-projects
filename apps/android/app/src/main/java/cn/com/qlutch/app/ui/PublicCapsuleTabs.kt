package cn.com.qlutch.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 公共胶囊分段菜单（知识包详情粘性页头等）：
 * - 选中：近黑底 + 白字
 * - 未选：白底 + 黑字 + 浅灰描边
 * 不要在业务页各自手绘一套。
 */
internal data class PublicCapsuleTab(
    val id: String,
    val label: String,
)

private val CapsuleSelectedBg = Color(0xFF111827)
private val CapsuleOutline = Color(0xFFD1D5DB)
private val CapsuleInk = Color(0xFF0F172A)

@Composable
internal fun PublicCapsuleTabs(
    tabs: List<PublicCapsuleTab>,
    selectedId: String,
    scale: Float,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        modifier.padding(horizontal = d(16f), vertical = d(8f)),
        horizontalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
        tabs.forEach { tab ->
            val on = tab.id == selectedId
            Text(
                tab.label,
                color = if (on) Color.White else qlutchInk(CapsuleInk),
                fontFamily = if (on) PublicBold else PublicRegular,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = (13f * scale).sp,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (on) CapsuleSelectedBg else qlutchSurface())
                    .border(
                        width = d(1f),
                        color = if (on) CapsuleSelectedBg else qlutchBorder(CapsuleOutline),
                        shape = RoundedCornerShape(999.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onSelect(tab.id) },
                    )
                    .padding(horizontal = d(14f), vertical = d(8f)),
            )
        }
    }
}
