package dev.qlutch.app.home

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun tone(argb: Int) = Color(argb)

@Composable
fun SchoolHomeBlock(onOpenSchool: () -> Unit, onPending: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text(
            SchoolBoard.title,
            color = tone(SchoolBoard.ink),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 16.dp),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(end = 16.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(tone(SchoolBoard.white))
                .clickable(onClick = onOpenSchool)
                .padding(horizontal = 16.dp)
                .semantics { contentDescription = SchoolBoard.school },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SchoolCrest(48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(SchoolBoard.school, color = tone(SchoolBoard.ink), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(SchoolBoard.subtitle, color = tone(SchoolBoard.muted), fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(SchoolBoard.count, color = tone(SchoolBoard.ink), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(SchoolBoard.classmates, color = tone(SchoolBoard.muted), fontSize = 11.sp)
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(SchoolBoard.popularTitle, color = tone(SchoolBoard.ink), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                SchoolBoard.seeAll,
                color = tone(SchoolBoard.muted),
                fontSize = 14.sp,
                modifier = Modifier.clickable(onClick = onPending),
            )
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).height(108.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SchoolBoard.packs.forEach { pack -> PopularPackCard(pack, onPending) }
            Spacer(Modifier.width(16.dp))
        }
    }
}

@Composable
private fun PopularPackCard(pack: PopularPack, onPending: () -> Unit) {
    Row(
        Modifier
            .width(280.dp)
            .height(108.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(tone(SchoolBoard.white))
            .clickable(onClick = onPending),
    ) {
        Box(Modifier.width(16.dp).fillMaxHeight().background(tone(pack.bar)))
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(pack.title, color = tone(SchoolBoard.ink), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(pack.cards, color = tone(SchoolBoard.muted), fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeAsset(pack.avatar, Modifier.size(24.dp).clip(CircleShape), crop = true)
                Text(pack.author, color = tone(SchoolBoard.ink), fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun SchoolLockedPage(onBack: () -> Unit, onPending: () -> Unit) {
    val eat = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxSize()
            .background(tone(SchoolBoard.page))
            .clickable(interactionSource = eat, indication = null, onClick = {})
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(40.dp)) {
            Text(
                SchoolBoard.title,
                color = tone(SchoolBoard.ink),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tone(SchoolBoard.white))
                    .clickable(onClick = onBack)
                    .semantics { contentDescription = SchoolBoard.back },
                contentAlignment = Alignment.Center,
            ) {
                BackChevron()
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(tone(SchoolBoard.white)),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SchoolCrest(52.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(SchoolBoard.school, color = tone(SchoolBoard.ink), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(SchoolBoard.onQlutch, color = tone(SchoolBoard.ink), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    SchoolBoard.unlockLead + "\n" + SchoolBoard.unlockTail,
                    color = tone(SchoolBoard.ink),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp,
                )
                Column(
                    Modifier.padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GhostMark()
                    Text(SchoolBoard.ghost, color = tone(SchoolBoard.muted), fontSize = 13.sp)
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(tone(SchoolBoard.ink))
                        .clickable(onClick = onPending),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(SchoolBoard.invite, color = tone(SchoolBoard.white), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.5.dp, tone(SchoolBoard.buttonLine), RoundedCornerShape(26.dp))
                        .background(tone(SchoolBoard.white))
                        .clickable(onClick = onPending),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HomeAsset(SchoolBoard.coin, Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(SchoolBoard.coinUnlock, color = tone(SchoolBoard.ink), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            BlurredBoard(Modifier.weight(1f).fillMaxWidth())
            YouRow()
        }
    }
}

@Composable
private fun BlurredBoard(modifier: Modifier) {
    Box(
        modifier
            .background(tone(SchoolBoard.blurWash))
            .clipToBounds(),
    ) {
        val rows = @Composable {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp)) {
                SchoolBoard.ranks.forEach { BlurredRankRow(it) }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Box(Modifier.blur(5.dp)) { rows() }
        } else {
            Box(Modifier.offset(2.dp, 0.dp).graphicsLayer { alpha = 0.35f }) { rows() }
            Box(Modifier.offset((-2).dp, 0.dp).graphicsLayer { alpha = 0.35f }) { rows() }
            Box(Modifier.offset(0.dp, 1.dp).graphicsLayer { alpha = 0.35f }) { rows() }
            Box(Modifier.graphicsLayer { alpha = 0.55f }) { rows() }
        }
    }
}

@Composable
private fun BlurredRankRow(rank: BlurredRank) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (rank.medalOuter != null && rank.medalInner != null) {
            Medal(rank.medalOuter, rank.medalInner)
        } else {
            Spacer(Modifier.size(28.dp))
        }
        HomeAsset(rank.avatar, Modifier.size(36.dp).clip(CircleShape), crop = true)
        Text(
            rank.name,
            color = tone(SchoolBoard.ink),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tone(SchoolBoard.xpWash))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(rank.experience, color = tone(SchoolBoard.xpInk), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun YouRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(tone(SchoolBoard.xpWash))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            SchoolBoard.youRank,
            color = tone(SchoolBoard.youRankInk),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(22.dp),
        )
        HomeAsset(SchoolBoard.youAvatar, Modifier.size(36.dp).clip(CircleShape), crop = true)
        Text(
            SchoolBoard.you,
            color = tone(SchoolBoard.ink),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tone(SchoolBoard.barChapter))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(SchoolBoard.youExperience, color = tone(SchoolBoard.white), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Medal(outer: Int, inner: Int) {
    Box(Modifier.size(28.dp)) {
        Box(
            Modifier
                .offset(3.dp, 6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(tone(outer)),
        )
        Box(
            Modifier
                .offset(6.5.dp, 9.5.dp)
                .size(15.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tone(inner)),
        )
    }
}

@Composable
private fun GhostMark() {
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(tone(SchoolBoard.ghostPlate)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(36.dp)) {
            val s = size.width / 36f
            drawCircle(
                color = tone(SchoolBoard.ghostMark),
                radius = 6.5f * s,
                center = Offset((11.5f + 6.5f) * s, (6.5f + 6.5f) * s),
            )
            val left = 8f * s
            val top = 19.5f * s
            val w = 20f * s
            val h = 9.5f * s
            val path = Path().apply {
                moveTo(left, top + h)
                cubicTo(left, top + h * 0.43f, left + w * 0.225f, top, left + w / 2f, top)
                cubicTo(left + w * 0.775f, top, left + w, top + h * 0.43f, left + w, top + h)
                close()
            }
            drawPath(path, tone(SchoolBoard.ghostMark))
        }
    }
}

@Composable
private fun BackChevron() {
    Canvas(Modifier.size(18.dp)) {
        val s = size.minDimension / 18f
        val path = Path().apply {
            moveTo((5.17f + 5.7f * 6.53f / 7f) * s, (3.3f + 0.825f * 11.4f / 12f) * s)
            lineTo((5.17f + 0.825f * 6.53f / 7f) * s, (3.3f + 5.7f * 11.4f / 12f) * s)
            lineTo((5.17f + 5.7f * 6.53f / 7f) * s, (3.3f + 10.575f * 11.4f / 12f) * s)
        }
        drawPath(
            path,
            color = tone(SchoolBoard.ink),
            style = Stroke(width = 1.65f * 6.53f / 7f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun SchoolCrest(side: Dp) {
    Canvas(Modifier.size(side)) {
        val s = size.width / 48f
        fun box(x: Float, y: Float, w: Float, h: Float) = Offset(x * s, y * s) to Size(w * s, h * s)
        val shield = box(10.5f, 3.25f, 27f, 41.25f)
        drawPath(
            shieldPath(shield.first, shield.second),
            brush = Brush.linearGradient(
                colors = listOf(tone(SchoolBoard.shieldLight), tone(SchoolBoard.shieldDark)),
                start = shield.first,
                end = shield.first + Offset(shield.second.width, shield.second.height),
            ),
        )
        val rim = box(11.3f, 4.15f, 25.4f, 38.85f)
        drawPath(
            shieldPath(rim.first, rim.second),
            color = tone(SchoolBoard.shieldRim).copy(alpha = 0.9f),
            style = Stroke(width = 2.2f * s),
        )
        val star = box(14f, 14f, 20f, 20f)
        drawPath(
            starPath(star.first, star.second, floatArrayOf(10f, 0f, 12.3f, 7.7f, 20f, 10f, 12.3f, 12.3f, 10f, 20f, 7.7f, 12.3f, 0f, 10f, 7.7f, 7.7f), 20f, 20f),
            brush = Brush.linearGradient(
                colors = listOf(tone(SchoolBoard.starLight), tone(SchoolBoard.starDark)),
                start = star.first,
                end = star.first + Offset(star.second.width, star.second.height),
            ),
        )
        val glint = box(17.7f, 17f, 12.6f, 14f)
        drawPath(
            starPath(glint.first, glint.second, floatArrayOf(6.3f, 0f, 7.7f, 4.9f, 12.6f, 7f, 7.7f, 9.1f, 6.3f, 14f, 4.9f, 9.1f, 0f, 7f, 4.9f, 4.9f), 13f, 14f),
            color = tone(SchoolBoard.starGlint).copy(alpha = 0.55f),
        )
    }
}

private fun shieldPath(origin: Offset, size: Size): Path {
    fun x(v: Float) = origin.x + v / 27f * size.width
    fun y(v: Float) = origin.y + v / 41.25f * size.height
    return Path().apply {
        moveTo(x(13.5f), y(0f))
        lineTo(x(26.25f), y(5f))
        cubicTo(x(27f), y(5.75f), x(27f), y(7f), x(27f), y(7f))
        cubicTo(x(27f), y(16f), x(23.75f), y(27.5f), x(13.5f), y(41.25f))
        cubicTo(x(3.25f), y(27.5f), x(0f), y(16f), x(0f), y(7f))
        cubicTo(x(0f), y(5.75f), x(0.75f), y(5f), x(0.75f), y(5f))
        close()
    }
}

private fun starPath(origin: Offset, size: Size, points: FloatArray, vw: Float, vh: Float): Path {
    fun x(v: Float) = origin.x + v / vw * size.width
    fun y(v: Float) = origin.y + v / vh * size.height
    return Path().apply {
        moveTo(x(points[0]), y(points[1]))
        var i = 2
        while (i < points.size) {
            lineTo(x(points[i]), y(points[i + 1]))
            i += 2
        }
        close()
    }
}
