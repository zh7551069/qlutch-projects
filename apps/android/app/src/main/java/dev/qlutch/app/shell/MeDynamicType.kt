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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
import androidx.compose.ui.text.style.TextOverflow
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
 * Design pixels for「我的 · 动态」, frame width 390.
 * [meDesignDp] is the only conversion. Every size on this page is one of these
 * numbers times min(contentWidth, 430) / 390.
 */
internal object MeDynamicSpec {
    const val designWidthDp = 390
    const val scaleCapDp = 430f
    const val pageInsetDp = 16
    const val nickTopDp = 8
    const val nickTextNudgeDp = 4
    const val nickFontSp = 28
    const val nickLineSp = 36
    const val nickTrackingEm = -0.03f
    const val iconButtonDp = 40
    const val iconGapDp = 8
    const val iconGlyphDp = 18
    const val iconBorderDp = 1.5f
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
    const val tabRowHeightDp = 43
    const val tabFontSp = 16
    const val tabLineSp = 22
    const val tabUnderlineWidthDp = 56
    const val tabUnderlineHeightDp = 2.5f
    const val tabUnderlineDropDp = 1.5f
    const val tabUnderlineRadiusDp = 2
    const val tabStripPadDp = 4
    const val tabDividerDp = 1
    const val profileTrailDp = 18
    const val cardTopGapDp = 12
    const val dockIslandWidthDp = 358
    const val dockIslandHeightDp = 54.4f
    const val dockIslandRadiusDp = 27.2f
    const val inviteHeightDp = 175
    const val inviteRadiusDp = 22
    const val inviteWidthAt390Dp = designWidthDp - pageInsetDp * 2
    const val inviteInsetDp = 18
    const val inviteButtonHeightDp = 44
    const val inviteButtonBottomDp = 14
    const val inviteCopyTopDp = 16
    const val inviteAfterKickerDp = 4
    const val inviteAfterFigureDp = 6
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
    const val friendCardPadHDp = 12
    const val friendCardPadTopDp = 14
    const val friendCardPadBottomDp = 13
    const val friendRowHeightDp = 64
    const val friendRowPadHDp = 16
    const val friendRowPadVDp = 14
    const val friendFaceDp = 36
    const val friendRowGapDp = 8
    const val friendPlayHeightDp = 36
    const val friendPlayGapDp = 6
    const val friendPlayIconDp = 18
    const val friendFontSp = 15
    const val friendLineSp = 22
    const val playFontSp = 14
    const val playLineSp = 20
    const val boldWeight = 700
    const val coin = "39c2e44eaa789c72289aea0e185702ddc750a606"
    const val friendFace = "742500dca9c0576cf9cc83fb6cdced388988a72e"
    const val gamepad = "bf95226a365a1b8d5e995f5a7b2bbff831ed46c1"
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
    fun nick(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.nickFontSp, MeDynamicSpec.nickLineSp, ShellTone.ink, contentWidthDp, MeDynamicSpec.nickTrackingEm)
    fun school(contentWidthDp: Float) = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.schoolFontSp, MeDynamicSpec.schoolLineSp, ShellTone.ink, contentWidthDp)
    fun follow(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.followFontSp, MeDynamicSpec.followLineSp, ShellTone.ink, contentWidthDp)
    fun find(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.findFontSp, MeDynamicSpec.findLineSp, Color.White, contentWidthDp)
    fun tabOn(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.tabFontSp, MeDynamicSpec.tabLineSp, ShellTone.ink, contentWidthDp, align = TextAlign.Center)
    fun tabOff(contentWidthDp: Float) = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.tabFontSp, MeDynamicSpec.tabLineSp, MeDynamicTone.tabIdle, contentWidthDp, align = TextAlign.Center)
    fun kicker(contentWidthDp: Float) = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.kickerFontSp, MeDynamicSpec.kickerLineSp, MeDynamicTone.white95, contentWidthDp, align = TextAlign.Center)
    fun figure(contentWidthDp: Float) = meStyle(meNumber, FontWeight.Bold, MeDynamicSpec.numberFontSp, MeDynamicSpec.numberLineSp, Color.White, contentWidthDp, MeDynamicSpec.numberTrackingEm, italic = true, align = TextAlign.Center)
    fun inviteSub(contentWidthDp: Float) = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.inviteSubFontSp, MeDynamicSpec.inviteSubLineSp, MeDynamicTone.white95, contentWidthDp, align = TextAlign.Center)
    fun inviteButton(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.findFontSp, MeDynamicSpec.findLineSp, ShellTone.ink, contentWidthDp)
    fun section(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.sectionFontSp, MeDynamicSpec.sectionLineSp, ShellTone.ink, contentWidthDp)
    fun more(contentWidthDp: Float) = meStyle(meSc, FontWeight.Normal, MeDynamicSpec.moreFontSp, MeDynamicSpec.moreLineSp, ShellTone.muted, contentWidthDp)
    fun friend(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.friendFontSp, MeDynamicSpec.friendLineSp, ShellTone.ink, contentWidthDp)
    fun play(contentWidthDp: Float) = meStyle(meSc, FontWeight.Bold, MeDynamicSpec.playFontSp, MeDynamicSpec.playLineSp, ShellTone.ink, contentWidthDp)
}

/**
 * The only design-pixel conversion on this page.
 * factor = min(contentWidth, 430) / 390. At a 390-wide page, 1 design pixel = 1 dp.
 * A non-positive width uses 390 so the first frame does not collapse.
 */
internal fun meDesignDp(designPx: Float, contentWidthDp: Float): Float {
    val safe = if (contentWidthDp.isFinite() && contentWidthDp > 0f) contentWidthDp else MeDynamicSpec.designWidthDp.toFloat()
    val capped = if (safe > MeDynamicSpec.scaleCapDp) MeDynamicSpec.scaleCapDp else safe
    return designPx * capped / MeDynamicSpec.designWidthDp
}

private fun meStyle(
    family: FontFamily,
    weight: FontWeight,
    sizePx: Int,
    linePx: Int,
    color: Color,
    contentWidthDp: Float,
    trackingEm: Float = 0f,
    italic: Boolean = false,
    align: TextAlign = TextAlign.Start,
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    fontSynthesis = FontSynthesis.None,
    fontSize = meDesignDp(sizePx.toFloat(), contentWidthDp).sp,
    lineHeight = meDesignDp(linePx.toFloat(), contentWidthDp).sp,
    letterSpacing = trackingEm.em,
    color = color,
    textAlign = align,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

internal fun Modifier.meInviteGradient(): Modifier = drawBehind {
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

private fun Modifier.meHairline(shape: Shape, color: Color, drop: Dp): Modifier = dropShadow(
    shape = shape,
    shadow = Shadow(
        radius = 0.dp,
        spread = 0.dp,
        offset = DpOffset(0.dp, drop),
        color = color,
    ),
)

@Composable
internal fun MeRoundIconButton(
    icon: Int,
    designSizePx: Float,
    contentWidthDp: Float,
    description: String,
    onClick: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Box(
        rememberQuietClick(onClick)
            .requiredSize(px(designSizePx))
            .meHairline(CircleShape, MeDynamicTone.hairline, px(1f))
            .clip(CircleShape)
            .background(Color.White)
            .border(px(MeDynamicSpec.iconBorderDp), ShellTone.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(icon),
            contentDescription = description,
            modifier = Modifier.size(px(MeDynamicSpec.iconGlyphDp.toFloat())),
        )
    }
}

@Composable
internal fun MeFindFriendsButton(contentWidthDp: Float, onClick: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        rememberQuietClick(onClick)
            .requiredSize(
                width = px(MeDynamicSpec.findWidthDp.toFloat()),
                height = px(MeDynamicSpec.findHeightDp.toFloat()),
            )
            .clip(RoundedCornerShape(px(MeDynamicSpec.findRadiusDp.toFloat())))
            .background(ShellTone.button)
            .padding(
                start = px(MeDynamicSpec.findPadStartDp.toFloat()),
                end = px(MeDynamicSpec.findPadEndDp.toFloat()),
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.findGapDp.toFloat()), Alignment.CenterHorizontally),
    ) {
        Image(
            painterResource(R.drawable.me_icon_add_friend),
            contentDescription = null,
            modifier = Modifier.size(px(MeDynamicSpec.iconGlyphDp.toFloat())),
        )
        Text("查找好友", style = MeDynamicType.find(contentWidthDp))
    }
}

/**
 * Invite card. The column locks horizontal inset and a 14-design-pixel bottom
 * inset. The button is the column's last child, so that inset stays under it.
 * Copy lives in the weighted region above and cannot push the button down.
 */
@Composable
internal fun MeInviteCard(contentWidthDp: Float, onInvite: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    val shape = RoundedCornerShape(px(MeDynamicSpec.inviteRadiusDp.toFloat()))
    Box(
        Modifier
            .fillMaxWidth()
            .height(px(MeDynamicSpec.inviteHeightDp.toFloat()))
            .clip(shape)
            .meInviteGradient(),
    ) {
        InviteCoin(end = false, x = -12f, y = 16f, size = 56f, rotation = -16f, alpha = 0.95f, contentWidthDp = contentWidthDp)
        InviteCoin(end = true, x = -70f, y = 8f, size = 44f, rotation = -8f, alpha = 0.85f, contentWidthDp = contentWidthDp)
        InviteCoin(end = true, x = 8f, y = -10f, size = 72f, rotation = 18f, alpha = 1f, contentWidthDp = contentWidthDp)
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = px(MeDynamicSpec.inviteInsetDp.toFloat()))
                .padding(bottom = px(MeDynamicSpec.inviteButtonBottomDp.toFloat())),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = px(MeDynamicSpec.inviteCopyTopDp.toFloat()))
                    .clipToBounds(),
            ) {
                Text("邀请好友", style = MeDynamicType.kicker(contentWidthDp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(px(MeDynamicSpec.inviteAfterKickerDp.toFloat())))
                Text("1,000", style = MeDynamicType.figure(contentWidthDp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(px(MeDynamicSpec.inviteAfterFigureDp.toFloat())))
                Text(
                    "每次邀请一位好友，即可获得 1,000 枚免费金币",
                    style = MeDynamicType.inviteSub(contentWidthDp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                rememberQuietClick(onInvite)
                    .fillMaxWidth()
                    .height(px(MeDynamicSpec.inviteButtonHeightDp.toFloat()))
                    .clip(RoundedCornerShape(px(MeDynamicSpec.findRadiusDp.toFloat())))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Text("邀请好友", style = MeDynamicType.inviteButton(contentWidthDp))
            }
        }
    }
}

@Composable
private fun BoxScope.InviteCoin(
    end: Boolean,
    x: Float,
    y: Float,
    size: Float,
    rotation: Float,
    alpha: Float,
    contentWidthDp: Float,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Box(
        Modifier
            .align(if (end) Alignment.TopEnd else Alignment.TopStart)
            .offset(x = px(x), y = px(y))
            .size(px(size)),
    ) {
        ShellImage(
            MeDynamicSpec.coin,
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotation
                    this.alpha = alpha
                },
        )
    }
}

/**
 * Friend card. Bottom padding holds the play control off the card edge.
 * The spacer between the name row and the button is the leftover height.
 */
@Composable
internal fun MeFriendCard(contentWidthDp: Float, onPlay: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    val shape = RoundedCornerShape(px(MeDynamicSpec.friendCardRadiusDp.toFloat()))
    val playShape = RoundedCornerShape(px(MeDynamicSpec.friendCardRadiusDp.toFloat()))
    Column(
        Modifier
            .requiredSize(
                width = px(MeDynamicSpec.friendCardWidthDp.toFloat()),
                height = px(MeDynamicSpec.friendCardHeightDp.toFloat()),
            )
            .meHairline(shape, MeDynamicTone.cardHairline, px(1f))
            .clip(shape)
            .background(Color.White)
            .padding(horizontal = px(MeDynamicSpec.friendCardPadHDp.toFloat()))
            .padding(
                top = px(MeDynamicSpec.friendCardPadTopDp.toFloat()),
                bottom = px(MeDynamicSpec.friendCardPadBottomDp.toFloat()),
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(px(MeDynamicSpec.friendRowHeightDp.toFloat()))
                .drawBehind {
                    val stroke = px(MeDynamicSpec.tabDividerDp.toFloat()).toPx()
                    drawLine(
                        color = ShellTone.line,
                        start = Offset(0f, size.height - stroke / 2f),
                        end = Offset(size.width, size.height - stroke / 2f),
                        strokeWidth = stroke,
                    )
                }
                .padding(
                    horizontal = px(MeDynamicSpec.friendRowPadHDp.toFloat()),
                    vertical = px(MeDynamicSpec.friendRowPadVDp.toFloat()),
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.friendRowGapDp.toFloat())),
        ) {
            ShellImage(
                MeDynamicSpec.friendFace,
                Modifier.size(px(MeDynamicSpec.friendFaceDp.toFloat())).clip(CircleShape),
                crop = true,
            )
            Text(
                "阿哲",
                style = MeDynamicType.friend(contentWidthDp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            rememberQuietClick(onPlay)
                .fillMaxWidth()
                .height(px(MeDynamicSpec.friendPlayHeightDp.toFloat()))
                .clip(playShape)
                .border(px(MeDynamicSpec.iconBorderDp), ShellTone.line, playShape),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                px(MeDynamicSpec.friendPlayGapDp.toFloat()),
                Alignment.CenterHorizontally,
            ),
        ) {
            ShellImage(MeDynamicSpec.gamepad, Modifier.size(px(MeDynamicSpec.friendPlayIconDp.toFloat())))
            Text("开打", style = MeDynamicType.play(contentWidthDp))
        }
    }
}
