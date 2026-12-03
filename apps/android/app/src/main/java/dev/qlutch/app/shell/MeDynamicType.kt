package dev.qlutch.app.shell

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.qlutch.app.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Measures transcribed from the MCP JSX for node 431:5「手机 · 01 动态-默认」.
 * Design width is 390. One design pixel is one dp. Wide screens grow the
 * content column only; these sizes stay fixed. The mock status bar is not drawn.
 */
internal object MeDynamicSpec {
    const val designWidthDp = 390
    const val pageInsetDp = 16
    const val nickTopDp = 8
    const val nickTextNudgeDp = 4
    const val nickFontSp = 28
    const val nickLineSp = 36
    const val nickTrackingEm = -0.03f
    const val iconButtonDp = 40
    const val iconGapDp = 8
    const val iconGlyphDp = 18
    const val nickEndPadDp = iconButtonDp * 3 + iconGapDp * 2
    const val avatarTopGapDp = 24
    const val avatarDp = 80
    const val avatarDotDp = 14
    const val avatarDotXDp = 64
    const val avatarDotYDp = 2
    const val avatarDotRingDp = 2
    const val metaStartDp = 16
    const val metaTopDp = 19
    const val metaGapDp = 6
    const val schoolFontSp = 14
    const val schoolLineSp = 20
    const val followFontSp = 15
    const val followLineSp = 22
    const val actionTopGapDp = 16
    const val actionGapDp = 10
    const val findWidthDp = 114
    const val findHeightDp = 44
    const val findRadiusDp = 22
    const val findPadStartDp = 14
    const val findPadEndDp = 16
    const val findGapDp = 6
    const val findFontSp = 15
    const val findLineSp = 22
    const val roundButtonDp = 44
    const val tabTopGapDp = 18
    /** Inner inset of the tab labels. The hairline still spans the full row. */
    const val tabInsetDp = 4
    const val tabRowHeightDp = 43
    const val tabFontSp = 16
    const val tabLineSp = 22
    const val tabUnderlineWidthDp = 56
    const val tabUnderlineHeightDp = 2.5f
    const val tabUnderlineDropDp = 1.5f
    const val tabUnderlineRadiusDp = 2
    const val cardTopGapDp = 12
    /** Empty tail of the 291dp profile frame, below the 43dp tab row. */
    const val profileTailDp = 18
    const val dockIslandWidthDp = 358
    const val dockIslandHeightDp = 68
    const val dockIslandRadiusDp = 34
    const val inviteHeightDp = 175
    const val inviteRadiusDp = 22
    const val inviteWidthAt390Dp = designWidthDp - pageInsetDp * 2
    const val inviteInsetDp = 18
    const val inviteButtonHeightDp = 44
    const val inviteButtonWidthAt390Dp = inviteWidthAt390Dp - inviteInsetDp * 2
    const val kickerFontSp = 14
    const val kickerLineSp = 14
    const val numberFontSp = 36
    const val numberLineSp = 40
    const val numberTrackingEm = -0.03f
    const val inviteSubFontSp = 13
    const val inviteSubLineSp = 18
    const val sectionGapDp = 18
    const val sectionHeightDp = 24
    const val sectionFontSp = 17
    const val sectionLineSp = 22
    const val moreFontSp = 13
    const val moreLineSp = 18
    const val friendCardGapDp = 8.67f
    const val friendCardWidthDp = 168
    const val friendCardHeightDp = 139
    const val friendCardRadiusDp = 18
    const val friendFontSp = 15
    const val friendLineSp = 22
    const val playFontSp = 14
    const val playLineSp = 20
    const val boldWeight = 700
    const val fabSizeDp = 56
    const val fabIconDp = 24
    const val fabEndDp = 16
    const val fabAboveDockDp = 12
}

internal object MeDynamicTone {
    val inviteStart = Color(0xFF3B1FA0)
    val inviteMid = Color(0xFF6C5CE7)
    val inviteEnd = Color(0xFFA45CFF)
    val tabIdle = Color(0xFF9298BC)
    val dot = Color(0xFFFF4D4F)
    val white95 = Color.White.copy(alpha = 0.95f)
    val hairline = Color(0x050F172A)
    val cardHairline = Color(0x080F172A)
    val fabShadow = Color(0xFF0F172A).copy(alpha = 0.22f)
}

/**
 * Full Noto Sans SC (variable, default instance Thin) plus Noto Sans Italic
 * for the invite figure. CJK never uses the italic file, and bold on this
 * page is weight 700. The welcome-page subset is not referenced.
 */
private fun scFace(weight: FontWeight): Font = Font(
    resId = R.font.me_noto_sans_sc,
    weight = weight,
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

internal val meSc = FontFamily(
    scFace(FontWeight.Normal),
    scFace(FontWeight.Medium),
    scFace(FontWeight.SemiBold),
    scFace(FontWeight.Bold),
)

internal val meNumber = FontFamily(
    Font(
        resId = R.font.me_noto_sans_italic,
        weight = FontWeight.Bold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Bold.weight),
            FontVariation.width(100f),
        ),
    ),
)

internal object MeDynamicType {
    val nick = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.nickFontSp, MeDynamicSpec.nickLineSp, ShellTone.ink, MeDynamicSpec.nickTrackingEm)
    val school = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.schoolFontSp, MeDynamicSpec.schoolLineSp, ShellTone.ink)
    val follow = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.followFontSp, MeDynamicSpec.followLineSp, ShellTone.ink)
    val find = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.findFontSp, MeDynamicSpec.findLineSp, Color.White)
    val tabOn = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.tabFontSp, MeDynamicSpec.tabLineSp, ShellTone.ink, align = TextAlign.Center)
    val tabOff = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.tabFontSp, MeDynamicSpec.tabLineSp, MeDynamicTone.tabIdle, align = TextAlign.Center)
    val kicker = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.kickerFontSp, MeDynamicSpec.kickerLineSp, MeDynamicTone.white95, align = TextAlign.Center)
    val figure = meStyle(meNumber, FontWeight.Bold, MeDynamicSpec.numberFontSp, MeDynamicSpec.numberLineSp, Color.White, MeDynamicSpec.numberTrackingEm, italic = true, align = TextAlign.Center)
    val inviteSub = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.inviteSubFontSp, MeDynamicSpec.inviteSubLineSp, MeDynamicTone.white95, align = TextAlign.Center)
    val inviteButton = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.findFontSp, MeDynamicSpec.findLineSp, ShellTone.ink)
    val section = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.sectionFontSp, MeDynamicSpec.sectionLineSp, ShellTone.ink)
    val more = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.moreFontSp, MeDynamicSpec.moreLineSp, ShellTone.muted)
    val friend = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.friendFontSp, MeDynamicSpec.friendLineSp, ShellTone.ink)
    val play = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.playFontSp, MeDynamicSpec.playLineSp, ShellTone.ink)
}

private fun meStyle(
    family: FontFamily,
    weight: FontWeight,
    sizeSp: Int,
    lineSp: Int,
    color: Color,
    trackingEm: Float = 0f,
    italic: Boolean = false,
    align: TextAlign = TextAlign.Start,
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    fontSynthesis = FontSynthesis.None,
    fontSize = sizeSp.sp,
    lineHeight = lineSp.sp,
    letterSpacing = trackingEm.em,
    color = color,
    textAlign = align,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

internal fun Modifier.meInviteGradient(): Modifier = drawBehind {
    // CSS linear-gradient(135deg): 0deg points up and angles grow clockwise.
    val rad = Math.toRadians(135.0)
    val dx = sin(rad).toFloat()
    val dy = (-cos(rad)).toFloat()
    val half = (abs(dx) * size.width + abs(dy) * size.height) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0f to MeDynamicTone.inviteStart,
                0.45f to MeDynamicTone.inviteMid,
                1f to MeDynamicTone.inviteEnd,
            ),
            start = center - Offset(dx * half, dy * half),
            end = center + Offset(dx * half, dy * half),
        ),
    )
}

private fun Modifier.meHairline(shape: Shape, color: Color): Modifier = dropShadow(
    shape = shape,
    shadow = Shadow(
        radius = 0.dp,
        spread = 0.dp,
        offset = DpOffset(0.dp, 1.dp),
        color = color,
    ),
)

@Composable
internal fun MeRoundIconButton(icon: Int, sizeDp: Int, description: String, onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick)
            .requiredSize(sizeDp.dp)
            .meHairline(CircleShape, MeDynamicTone.hairline)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, ShellTone.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(icon),
            contentDescription = description,
            modifier = Modifier.size(MeDynamicSpec.iconGlyphDp.dp),
        )
    }
}

@Composable
internal fun MeFindFriendsButton(onClick: () -> Unit) {
    Row(
        rememberQuietClick(onClick)
            .requiredSize(width = MeDynamicSpec.findWidthDp.dp, height = MeDynamicSpec.findHeightDp.dp)
            .clip(RoundedCornerShape(MeDynamicSpec.findRadiusDp.dp))
            .background(ShellTone.button)
            .padding(start = MeDynamicSpec.findPadStartDp.dp, end = MeDynamicSpec.findPadEndDp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MeDynamicSpec.findGapDp.dp, Alignment.CenterHorizontally),
    ) {
        Image(
            painterResource(R.drawable.me_icon_add_friend),
            contentDescription = null,
            modifier = Modifier.size(MeDynamicSpec.iconGlyphDp.dp),
        )
        Text("查找好友", style = MeDynamicType.find)
    }
}

@Composable
internal fun MeInviteCard(onInvite: () -> Unit) {
    val shape = RoundedCornerShape(MeDynamicSpec.inviteRadiusDp.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .requiredHeight(MeDynamicSpec.inviteHeightDp.dp)
            .clip(shape)
            .meInviteGradient(),
    ) {
        // Slots from the JSX. Each coin rotates around the center of that slot.
        InviteCoin(x = (-12).dp, y = 16.dp, size = 56.dp, rotation = -16f, alpha = 0.95f)
        InviteCoin(x = 244.dp, y = 8.dp, size = 44.dp, rotation = -8f, alpha = 0.85f)
        InviteCoin(x = 294.dp, y = (-10).dp, size = 72.dp, rotation = 18f, alpha = 1f)
        Column(Modifier.fillMaxWidth().padding(horizontal = MeDynamicSpec.inviteInsetDp.dp)) {
            Spacer(Modifier.height(16.dp))
            Text("邀请好友", style = MeDynamicType.kicker, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Text("1,000", style = MeDynamicType.figure, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text("每次邀请一位好友，即可获得 1,000 枚免费金币", style = MeDynamicType.inviteSub, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(19.dp))
            Box(
                rememberQuietClick(onInvite)
                    .fillMaxWidth()
                    .requiredHeight(MeDynamicSpec.inviteButtonHeightDp.dp)
                    .clip(RoundedCornerShape(MeDynamicSpec.findRadiusDp.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Text("邀请好友", style = MeDynamicType.inviteButton)
            }
        }
    }
}

@Composable
private fun BoxScope.InviteCoin(x: Dp, y: Dp, size: Dp, rotation: Float, alpha: Float) {
    Image(
        painterResource(R.drawable.me_mcp_coin),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset(x = x, y = y)
            .size(size)
            .graphicsLayer {
                rotationZ = rotation
                this.alpha = alpha
                transformOrigin = TransformOrigin.Center
            },
    )
}

@Composable
internal fun MeFriendCard(onPlay: () -> Unit) {
    val shape = RoundedCornerShape(MeDynamicSpec.friendCardRadiusDp.dp)
    Box(
        Modifier
            .requiredSize(width = MeDynamicSpec.friendCardWidthDp.dp, height = MeDynamicSpec.friendCardHeightDp.dp)
            .meHairline(shape, MeDynamicTone.cardHairline)
            .clip(shape)
            .background(Color.White),
    ) {
        Row(
            Modifier
                .offset(x = 12.dp, y = 14.dp)
                .size(width = 144.dp, height = 64.dp)
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    drawLine(
                        color = ShellTone.line,
                        start = Offset(0f, size.height - stroke / 2f),
                        end = Offset(size.width, size.height - stroke / 2f),
                        strokeWidth = stroke,
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                painterResource(R.drawable.me_mcp_friend),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(36.dp).clip(CircleShape),
            )
            Text("阿哲", style = MeDynamicType.friend)
        }
        Row(
            Modifier
                .offset(x = 12.dp, y = 90.dp)
                .then(rememberQuietClick(onPlay))
                .size(width = 144.dp, height = 36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.5.dp, ShellTone.line, RoundedCornerShape(18.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Image(
                painterResource(R.drawable.me_mcp_gamepad),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(18.dp),
            )
            Text("开打", style = MeDynamicType.play)
        }
    }
}

/** Page-local plus. The shared PageFab stays as it is for the friends tab. */
@Composable
internal fun MeActivityFab(onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick)
            .requiredSize(MeDynamicSpec.fabSizeDp.dp)
            .dropShadow(
                shape = CircleShape,
                shadow = Shadow(
                    radius = 10.dp,
                    spread = 0.dp,
                    offset = DpOffset(0.dp, 8.dp),
                    color = MeDynamicTone.fabShadow,
                ),
            )
            .clip(CircleShape)
            .background(ShellTone.button),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(R.drawable.me_icon_fab_plus),
            contentDescription = "添加",
            modifier = Modifier.size(MeDynamicSpec.fabIconDp.dp),
        )
    }
}
