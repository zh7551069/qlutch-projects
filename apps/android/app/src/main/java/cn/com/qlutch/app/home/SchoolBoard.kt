package cn.com.qlutch.app.home

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.PageTopBar
import cn.com.qlutch.app.ui.PublicRasterImage
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.qlutchPage
import cn.com.qlutch.app.ui.RankEntryCard
import cn.com.qlutch.app.ui.RankKind
import cn.com.qlutch.app.ui.RankRow
import cn.com.qlutch.app.ui.SectionHeader
import cn.com.qlutch.app.ui.SectionTrailing
import cn.com.qlutch.app.ui.HeaderBackChevron
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.designDp
import cn.com.qlutch.app.ui.publicText
import cn.com.qlutch.app.ui.PublicBold
import cn.com.qlutch.app.ui.PublicTone
import cn.com.qlutch.app.ui.qlutchInk
import androidx.compose.ui.text.style.TextOverflow

private fun tone(argb: Int) = Color(argb)

@Composable
fun SchoolHomeBlock(schoolName: String, onOpenSchool: () -> Unit) {
    if (schoolName.isEmpty()) return
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        SectionHeader(title = SchoolBoard.title, trailing = SectionTrailing.None, scale = scale)
        RankEntryCard(
            schoolName = schoolName,
            subtitle = SchoolBoard.subtitle,
            countText = SchoolBoard.count,
            unitText = SchoolBoard.classmates,
            onClick = onOpenSchool,
            scale = scale,
            emblem = { SchoolCrest((48f * scale).dp) },
        )
    }
}

@Composable
fun SchoolLockedPage(schoolName: String, onBack: () -> Unit, onPending: () -> Unit) {
    val eat = remember { MutableInteractionSource() }
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Column(
        Modifier
            .fillMaxSize()
            .background(qlutchPage(tone(SchoolBoard.page)))
            .drawStatusBarBand(qlutchPage(tone(SchoolBoard.page)))
            .clickable(interactionSource = eat, indication = null, onClick = {})
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            Modifier.width(designDp(358f, scale)).height(designDp(56f, scale)).padding(horizontal = designDp(16f, scale)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(designDp(8f, scale)),
        ) {
            CircleIconButton(
                onClick = onBack,
                scale = scale,
                showEdge = false,
                icon = { HeaderBackChevron(Modifier.fillMaxSize(), scale = scale) },
            )
            Text(
                SchoolBoard.title,
                style = publicText(17f * scale, qlutchInk(PublicTone.ink), PublicBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Box(Modifier.size(designDp(40f, scale)), contentAlignment = Alignment.Center) {}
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
                    Text(schoolName, color = tone(SchoolBoard.ink), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(SchoolBoard.subtitle, color = tone(SchoolBoard.ink), fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
                ActionButton(ActionButtonType.Primary, SchoolBoard.invite, onPending, scale = scale)
                ActionButton(
                    ActionButtonType.Secondary,
                    SchoolBoard.coinUnlock,
                    onPending,
                    scale = scale,
                    icon = { HomeAsset(SchoolBoard.coin, Modifier.fillMaxSize()) },
                )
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
                SchoolBoard.ranks.forEachIndexed { index, rank -> BlurredRankRow(rank, index + 1) }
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
private fun BlurredRankRow(rank: BlurredRank, place: Int) {
    val kind = when (rank.medalOuter) {
        SchoolBoard.goldOuter -> RankKind.Medal1
        SchoolBoard.silverOuter -> RankKind.Medal2
        SchoolBoard.bronzeOuter -> RankKind.Medal3
        else -> RankKind.Rank
    }
    RankRow(
        kind = kind,
        name = rank.name,
        experience = rank.experience,
        rankLabel = place.toString(),
        avatar = { HomeAsset(rank.avatar, Modifier.fillMaxSize(), crop = true) },
    )
}

@Composable
private fun YouRow() {
    RankRow(
        kind = RankKind.Self,
        name = SchoolBoard.you,
        experience = SchoolBoard.youExperience,
        rankLabel = SchoolBoard.youRank,
        avatar = { HomeAsset(SchoolBoard.youAvatar, Modifier.fillMaxSize(), crop = true) },
    )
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
