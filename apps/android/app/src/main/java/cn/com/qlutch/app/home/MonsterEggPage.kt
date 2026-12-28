package cn.com.qlutch.app.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import kotlin.math.min
import kotlin.math.max

/**
 * 今日蛋页面：对照产品附件英文参考（You found a / Monster egg / Keep going!）。
 * 开蛋与孵出怪物不做；只展示蛋与孵化进度。
 */
@Composable
fun MonsterEggPage(
    remainingQuestions: Int,
    holdingEgg: Boolean,
    onClose: () -> Unit,
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val eggBitmap = remember {
        runCatching {
            context.assets.open("practice/dino-egg.png").use { input ->
                android.graphics.BitmapFactory.decodeStream(input)?.asImageBitmap()
            }
        }.getOrNull()
    }
    val paper = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFFF7F7F8)
    val ink = Color(0xFF1C1F33)
    val muted = Color(0xFF6B7280)
    val navy = Color(0xFF1C1F33)
    BoxWithConstraints(Modifier.fillMaxSize().background(paper)) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(Modifier.fillMaxWidth().height(d(48f))) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = d(16f))
                        .size(d(36f))
                        .clip(CircleShape)
                        .background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFE8E8EE))).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8E8EE)), CircleShape) else Modifier)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("×", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1C1F33)), fontSize = spx(22f), fontWeight = FontWeight.Bold)
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = d(24f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (holdingEgg) {
                    Text("You found a", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = spx(16f), fontWeight = FontWeight.Medium)
                    Text(
                        "Monster egg",
                        color = cn.com.qlutch.app.ui.qlutchInk(ink),
                        fontSize = spx(34f),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = d(6f), bottom = d(28f)),
                    )
                } else {
                    Text("Monster egg", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = spx(34f), fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = d(28f)))
                }
                if (eggBitmap != null) {
                    Image(
                        bitmap = eggBitmap,
                        contentDescription = null,
                        modifier = Modifier.size(d(168f)),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Box(Modifier.size(d(168f)).clip(CircleShape).background(Color(0xFF7FD4C8)))
                }
                Box(
                    Modifier
                        .padding(top = d(28f))
                        .fillMaxWidth()
                        .shadow(d(8f), RoundedCornerShape(d(18f)))
                        .clip(RoundedCornerShape(d(18f)))
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8E8EE)), RoundedCornerShape(d(18f)))
                        .padding(d(16f)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(12f))) {
                        Box {
                            if (eggBitmap != null) {
                                Image(eggBitmap, null, Modifier.size(d(48f)).clip(CircleShape), contentScale = ContentScale.Fit)
                            } else {
                                Box(Modifier.size(d(48f)).clip(CircleShape).background(Color(0xFF7FD4C8)))
                            }
                            if (holdingEgg) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(d(10f))
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E)),
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Keep going!", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = spx(17f), fontWeight = FontWeight.Bold)
                            val body = if (holdingEgg) {
                                val n = max(0, remainingQuestions)
                                "Answer " + n + " more questions to hatch your egg!"
                            } else {
                                "Answer questions to find your egg!"
                            }
                            Text(body, color = cn.com.qlutch.app.ui.qlutchMuted(muted), fontSize = spx(14f), modifier = Modifier.padding(top = d(4f)))
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = d(24f), vertical = d(16f))) {
                ActionButton(
                    type = ActionButtonType.Primary,
                    label = "Continue",
                    onClick = onContinue,
                    scale = scale,
                    widthPx = 358f,
                    heightPx = 50f,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
