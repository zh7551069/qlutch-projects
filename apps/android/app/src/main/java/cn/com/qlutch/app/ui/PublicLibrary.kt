package cn.com.qlutch.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R

/**
 * Public component library for the home-facing kit.
 *
 * Callers convert once: scale = min(contentWidth, 430) / 390, then pass [scale].
 * These composables multiply design pixels by that factor and do not read the screen.
 *
 * Written API (both clients use the same names and defaults):
 * - [CircleIconStyle] Default / Ghost. [CircleIconButton]: style, icon, badge (default off),
 *   diameter (default 40), iconSize (default 18), onClick, scale, showEdge (default true, Default only).
 *   Default showEdge is an inset 1.5 stroke #E6E7E9 and no drop shadow. The badge is 8×8
 *   at left 28 top 2, fill #FF3B30, white stroke 1.5.
 * - [SearchCapsule]: text, placeholder, onChange, onClear, onDismiss, showClear (default on),
 *   showDismiss (default on only when onDismiss is set), width (default 318),
 *   height [SearchCapsuleHeight] Size44 / Size52 (default Size44), showEdge (default true).
 *   The clear control is mounted only when showClear is on and the text is non-empty.
 *   onClear empties the text and leaves the search area open. onDismiss closes the area.
 *   An empty field keeps the caret at offset 0. The placeholder is an overlay, not the value.
 * - [SectionTrailing] ViewAll / Plus / None. [SectionHeader]: title, trailing,
 *   viewAllLabel default "查看全部", onAction. Row is 358 by 24.
 * - [ResourceChipKind] Friends / Coins / Streak / StreakZero / Live.
 *   [ResourceChip]: kind, value, optional icon, badge (default off), onClick. Height 40.
 * - [AvatarShape] Circle / Octagon. [AvatarSize] S40 / S56 / S80.
 *   [PublicAvatar]: shape, size, image, badge, edit, onEdit, onClick.
 *   Faces come from the locked 10 zoo slugs via [zooFaceRes].
 * - [ActionButtonType] Primary / Secondary / Text. [ActionButton]: type, label,
 *   enabled (default true), optional icon (Secondary default none), iconSize (default 24),
 *   heightPx (default 52), onClick, showEdge (default true, Secondary only).
 *   Primary and Secondary default 358 by 52. Text height 52, width follows the label,
 *   with 12 horizontal padding and no fill, stroke, or shadow.
 *   Primary default shadow is offset 0 8, blur 20, rgba(15,23,42,0.16). Disabled primary has none.
 *
 * CircleIconButton Default with showEdge draws the inset 1.5 stroke and no drop shadow.
 * false drops that stroke and keeps the white fill. Ghost ignores it.
 * SearchCapsule and Secondary ActionButton still use showEdge for the PublicTone.line stroke.
 * Primary ignores it, so a caller cannot turn the primary shadow off through this flag.
 */

internal object PublicTone {
    val ink = Color(0xFF20244A)
    val muted = Color(0xFF5B6185)
    val placeholder = Color(0xFF9298BC)
    val white = Color(0xFFFFFFFF)
    val ghost = Color(0xFFF4F6FB)
    val line = Color(0xFFE4E8F5)
    val navy = Color(0xFF0F172A)
    val disabledFill = Color(0xFF9298BC)
    val badge = Color(0xFFDE2910)
    val brand = Color(0xFF6C5CE7)
    val progressTrack = Color(0xFFE6E0FF)
    val xpWash = Color(0xFFEDE9FE)
    val xpInk = Color(0xFF5B4BDB)
    val teal = Color(0xFF00BFA6)
    val green = Color(0xFF22C55E)
    val lemon = Color(0xFFF4C430)
    val lavender = Color(0xFFEDE9FE)
    val talkTeal = Color(0xFFD8F8F3)
    val cardShadow = Color(0x14201C30)
    val primaryShadow = Color(0x290F172A)
}

internal val PublicRegular = FontFamily(Font(R.font.noto_sans_sc_regular))
internal val PublicBold = FontFamily(Font(R.font.noto_sans_sc_extrabold, FontWeight.ExtraBold))

/** Single conversion for callers. Components do not call this. */
internal fun publicContentScale(contentWidthDp: Float): Float {
    val safe = if (contentWidthDp.isFinite() && contentWidthDp > 0f) contentWidthDp else 390f
    val capped = if (safe > 430f) 430f else safe
    return capped / 390f
}

internal fun designDp(px: Float, scale: Float): Dp = (px * scale).dp

internal enum class PublicRaster(val file: String) {
    Coin("coin.png"),
    Egg("egg.png"),
    FaceSad("face-sad.png"),
    FaceStarEyes("face-stareyes.png"),
    Flame("flame.png"),
    FlameZero("flame-zero.png"),
    Gamepad("gamepad.png"),
    HeartRed("heart-red.png"),
    Joystick("joystick.png"),
    Sprout("sprout.png"),
    Star("star.png"),
    StudyGroup("study-group.png"),
    ChatBubbles("chat-bubbles.png"),
    HistChat("hist-chat.png"),
    Pack("pack.png"),
    Lion("lion.png"),
    Tiger("tiger.png"),
    Panda("panda.png"),
    Elephant("elephant.png"),
    Giraffe("giraffe.png"),
    Zebra("zebra.png"),
    Penguin("penguin.png"),
    Monkey("monkey.png"),
    Hippo("hippo.png"),
    Flamingo("flamingo.png"),
    ShieldBlue("shield-blue.png"),
    PetEgg("pet-egg.png"),
    PetDolphin("pet-dolphin.png"),
    PetDeer("pet-deer.png"),
    Rocket("rocket.png"),
    TrashCan("trash-can.png"),
    EmptySpiral("empty-spiral.png"),
    EmptyPack("empty-pack.png"),
    WaveHand("wave-hand.png"),
    SendMessage("send-message.png"),
    Heart3D("heart-3d.png"),
    FavDragon("fav-dragon.png"),
    FavDolphin("fav-dolphin.png"),
    FavChick("fav-chick.png"),
    BadgeFlame("badge-flame.png"),
    BadgeCap("badge-cap.png"),
    BadgeCrown("badge-crown.png"),
    Wordmark("wordmark.png"),
}

/** Locked zoo faces. Unknown slugs, including anything outside these ten, resolve to null. */
internal fun zooFaceRes(slug: String?): Int? = when (slug) {
    "lion" -> R.drawable.flow_zoo_0
    "tiger" -> R.drawable.flow_zoo_1
    "panda" -> R.drawable.flow_zoo_2
    "elephant" -> R.drawable.flow_zoo_3
    "giraffe" -> R.drawable.flow_zoo_4
    "zebra" -> R.drawable.flow_zoo_5
    "penguin" -> R.drawable.flow_zoo_6
    "monkey" -> R.drawable.flow_zoo_7
    "hippo" -> R.drawable.flow_zoo_8
    "flamingo" -> R.drawable.flow_zoo_9
    else -> null
}

internal fun knowledgePackMeta(count: Long): String = "$count 考点"

@Composable
internal fun PublicRasterImage(
    asset: PublicRaster,
    modifier: Modifier = Modifier,
    crop: Boolean = false,
) {
    val context = LocalContext.current
    val bitmap = remember(asset) {
        runCatching {
            context.assets.open("public/${asset.file}").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = if (crop) ContentScale.Crop else ContentScale.Fit,
        )
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(cn.com.qlutch.app.ui.qlutchSurface(PublicTone.ghost)))
    }
}

@Composable
internal fun ZooFace(slug: String?, modifier: Modifier = Modifier) {
    val res = zooFaceRes(slug)
    if (res != null) {
        Image(
            painterResource(res),
            contentDescription = slug,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier.background(cn.com.qlutch.app.ui.qlutchSurface(PublicTone.ghost)))
    }
}

internal enum class PublicIcon {
    Back, Close, Menu, Plus, Search, Chevron, More, Edit, People, Flame, Settings, Message, Note,
    Bell, Share, Camera, Refresh, Heart, AddReaction,
}

/// 动态卡「添加表情」线性图标（figma 动态卡 svgs/1o0l39j 弧 + hicedd 眼嘴加号）。
/// 坐标已按 figma 容器框烘焙进 24×24 画布（chip 内容区）：弧 left 2.78/top 3.35，五官 left 7.65/top 2.25；
/// 线宽 1.456 / 1.46（源 1.5 × 缩放）。生成脚本见 figma-files/我的首页/extract_icons.py。
private const val MOMENT_ADD_ARC_D =
    "M 19.006 12.532 C 18.874 14.016 18.318 15.431 17.405 16.608 C 16.492 17.785 15.261 18.675 13.857 19.171 C 12.454 19.667 10.937 19.749 9.489 19.406 C 8.04 19.064 6.72 18.312 5.687 17.24 C 4.653 16.168 3.948 14.821 3.658 13.36 C 3.367 11.899 3.502 10.384 4.046 8.997 C 4.59 7.611 5.522 6.41 6.728 5.538 C 7.935 4.666 9.367 4.159 10.853 4.079"
private const val MOMENT_ADD_FACE_D =
    "M 8.38 13.929 C 8.749 14.515 9.259 14.997 9.863 15.331 C 10.467 15.665 11.146 15.84 11.835 15.84 C 12.525 15.84 13.204 15.665 13.808 15.331 C 14.412 14.997 14.922 14.515 15.291 13.929 M 8.964 9.824 L 8.974 9.824 M 13.841 9.824 L 13.85 9.824 M 18.211 2.983 L 18.211 8.847 M 15.291 5.915 L 21.131 5.915"

/** Header back chevron stroke in design points; absolute, not icon-box/24. */
internal const val HEADER_BACK_STROKE = 2.5f

/** Left chevron for unified page-header back buttons. Stroke is [HEADER_BACK_STROKE] * scale. */
@Composable
internal fun HeaderBackChevron(
    modifier: Modifier = Modifier,
    tint: Color = qlutchInk(PublicTone.ink),
    scale: Float = 1f,
    box: Float = 20f,
) {
    val strokeDp = designDp(HEADER_BACK_STROKE, scale)
    // [box] documents intended icon-box; canvas fills [modifier]. Stroke is absolute design points.
    @Suppress("UNUSED_PARAMETER")
    val ignoredBox = box
    Canvas(modifier) {
        val s = size.minDimension
        fun p(x: Float, y: Float) = Offset(x / 24f * s, y / 24f * s)
        val path = Path().apply {
            moveTo(p(14.5f, 5f).x, p(14.5f, 5f).y)
            lineTo(p(8f, 12f).x, p(8f, 12f).y)
            lineTo(p(14.5f, 19f).x, p(14.5f, 19f).y)
        }
        drawPath(
            path,
            tint,
            style = Stroke(width = strokeDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun PublicIconMark(icon: PublicIcon, modifier: Modifier = Modifier, tint: Color = qlutchInk(PublicTone.ink)) {
    Canvas(modifier) {
        val s = size.minDimension
        val stroke = Stroke(width = s * (1.5f / 24f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x / 24f * s, y / 24f * s)
        when (icon) {
            PublicIcon.Back -> {
                val path = Path().apply {
                    moveTo(p(14.5f, 5f).x, p(14.5f, 5f).y)
                    lineTo(p(8f, 12f).x, p(8f, 12f).y)
                    lineTo(p(14.5f, 19f).x, p(14.5f, 19f).y)
                }
                drawPath(path, tint, style = stroke)
            }
            PublicIcon.Close -> drawPhosphor(PhosphorIcon.X, tint)
            PublicIcon.Menu -> drawPhosphor(PhosphorIcon.List, tint)
            PublicIcon.Plus -> drawPhosphor(PhosphorIcon.Plus, tint)
            PublicIcon.Search -> drawPhosphor(PhosphorIcon.MagnifyingGlass, tint)
            PublicIcon.Chevron -> drawPhosphor(PhosphorIcon.CaretRight, tint)
            PublicIcon.More -> drawPhosphor(PhosphorIcon.DotsThreeVertical, tint)
            PublicIcon.Edit -> {
                val path = Path().apply {
                    moveTo(p(14f, 5f).x, p(14f, 5f).y)
                    lineTo(p(19f, 10f).x, p(19f, 10f).y)
                    lineTo(p(9f, 20f).x, p(9f, 20f).y)
                    lineTo(p(4f, 20f).x, p(4f, 20f).y)
                    lineTo(p(4f, 15f).x, p(4f, 15f).y)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            PublicIcon.People -> drawPhosphor(PhosphorIcon.Users, tint)
            PublicIcon.Flame -> {
                val path = Path().apply {
                    moveTo(p(12f, 3f).x, p(12f, 3f).y)
                    cubicTo(p(12f, 3f).x, p(12f, 3f).y, p(18.5f, 9f).x, p(18.5f, 9f).y, p(16f, 15f).x, p(16f, 15f).y)
                    cubicTo(p(20f, 15f).x, p(20f, 15f).y, p(18f, 21f).x, p(18f, 21f).y, p(12f, 21f).x, p(12f, 21f).y)
                    cubicTo(p(6f, 21f).x, p(6f, 21f).y, p(4.5f, 15f).x, p(4.5f, 15f).y, p(8f, 14f).x, p(8f, 14f).y)
                    cubicTo(p(6f, 10f).x, p(6f, 10f).y, p(12f, 3f).x, p(12f, 3f).y, p(12f, 3f).x, p(12f, 3f).y)
                    close()
                }
                drawPath(path, tint)
            }
            PublicIcon.Settings -> drawPhosphor(PhosphorIcon.Gear, tint)
            PublicIcon.Message -> drawPhosphor(PhosphorIcon.ChatCircle, tint)
            PublicIcon.Note -> drawPhosphor(PhosphorIcon.Note, tint)
            PublicIcon.Bell -> drawCircleIcon(CircleIconKind.Bell, tint)
            PublicIcon.Share -> drawCircleIcon(CircleIconKind.Share, tint)
            PublicIcon.Camera -> drawCircleIcon(CircleIconKind.Camera, tint)
            PublicIcon.Refresh -> drawPhosphor(PhosphorIcon.ArrowsClockwise, tint)
            PublicIcon.Heart -> drawPhosphor(PhosphorIcon.Heart, tint)
            PublicIcon.AddReaction -> {
                val style = Stroke(width = s * 1.456f / 24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(phosphorOutline(MOMENT_ADD_ARC_D, s / 24f, s / 24f), tint, style = style)
                drawPath(phosphorOutline(MOMENT_ADD_FACE_D, s / 24f, s / 24f), tint, style = Stroke(width = s * 1.46f / 24f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

internal val CircleIconEdge = Color(0xFFE6E7E9)
internal val CircleIconBadge = Color(0xFFFF3B30)

internal enum class CircleIconStyle { Default, Ghost }

@Composable
internal fun CircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: CircleIconStyle = CircleIconStyle.Default,
    badge: Boolean = false,
    diameter: Float = 40f,
    scale: Float = 1f,
    showEdge: Boolean = true,
    // 圆形线性图标：外圆 Ø40 + 20 盒官方 Phosphor（可见笔画高约 12.5–16.4dp，约占圆钮 1/3～2/5；24 盒偏大）。
    iconSize: Float = 20f,
    icon: @Composable () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = CircleShape
    val fill = if (style == CircleIconStyle.Default) qlutchSurface() else qlutchSurface(PublicTone.ghost)
    Box(modifier.size(d(diameter))) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(fill)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
        ) {
            if (style == CircleIconStyle.Default && showEdge) {
                val edge = qlutchBorder(CircleIconEdge)
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = size.minDimension * (1.5f / diameter)
                    drawCircle(
                        color = edge,
                        radius = size.minDimension / 2f - stroke / 2f,
                        style = Stroke(width = stroke),
                    )
                }
            }
            Box(
                Modifier.align(Alignment.Center).size(d(iconSize)),
                contentAlignment = Alignment.Center,
            ) { icon() }
            if (badge) {
                Canvas(
                    Modifier
                        .align(Alignment.TopStart)
                        .offset(x = d(28f), y = d(2f))
                        .size(d(8f)),
                ) {
                    val stroke = size.minDimension * (1.5f / 8f)
                    val outer = size.minDimension / 2f
                    drawCircle(CircleIconBadge, radius = outer - stroke)
                    drawCircle(
                        color = PublicTone.white,
                        radius = outer - stroke / 2f,
                        style = Stroke(width = stroke),
                    )
                }
            }
        }
    }
}

/** Clear control is absent whenever the field has no characters, even if [showClear] is on. */
internal fun searchCapsuleMountsClear(showClear: Boolean, text: String): Boolean =
    showClear && text.isNotEmpty()

/** Submit is caller-opened. Text alone does not replace the clear control. */
internal fun searchCapsuleMountsSubmit(submitState: Boolean, text: String): Boolean =
    submitState && text.isNotEmpty()

/** Submit replaces clear. Callers that do not open submit keep the existing clear control. */
internal fun searchCapsuleShowsClear(showClear: Boolean, submitState: Boolean, text: String): Boolean =
    !searchCapsuleMountsSubmit(submitState, text) && searchCapsuleMountsClear(showClear, text)

internal fun searchCapsuleSubmitSide(height: SearchCapsuleHeight): Float = when (height) {
    SearchCapsuleHeight.Size44 -> 28f
    SearchCapsuleHeight.Size52 -> 32f
}

internal fun searchCapsuleSubmitInset(height: SearchCapsuleHeight): Float = when (height) {
    SearchCapsuleHeight.Size44 -> 8f
    SearchCapsuleHeight.Size52 -> 10f
}

/** Outer X is drawn only when the caller both allows it and supplies [onDismiss]. */
internal fun searchCapsuleMountsDismiss(hasDismiss: Boolean, showDismiss: Boolean): Boolean =
    hasDismiss && showDismiss

/** Only Size44 and Size52. There is no free height. */
internal enum class SearchCapsuleHeight { Size44, Size52 }

internal data class SearchCapsuleMetrics(
    val height: Float,
    val radius: Float,
    val paddingX: Float,
    val icon: Float,
    val gap: Float,
    val font: Float,
    val placeholderRgb: Int,
    val textRgb: Int,
    val iconRgb: Int,
    val insetRgb: Int,
)

internal fun searchCapsuleMetrics(height: SearchCapsuleHeight): SearchCapsuleMetrics = when (height) {
    SearchCapsuleHeight.Size44 -> SearchCapsuleMetrics(
        height = 44f,
        radius = 22f,
        paddingX = 20f,
        icon = 17f,
        gap = 11f,
        font = 14f,
        placeholderRgb = 0xFF9298BC.toInt(),
        textRgb = 0xFF20244A.toInt(),
        iconRgb = 0xFF20244A.toInt(),
        insetRgb = 0xFFE6E7E9.toInt(),
    )
    SearchCapsuleHeight.Size52 -> SearchCapsuleMetrics(
        height = 52f,
        radius = 26f,
        paddingX = 23f,
        icon = 22f,
        gap = 10f,
        font = 14f,
        placeholderRgb = 0xFF6E7B8E.toInt(),
        textRgb = 0xFF20244A.toInt(),
        iconRgb = 0xFF6E7B8E.toInt(),
        insetRgb = 0xFFECECEC.toInt(),
    )
}

/** Empty text always reports caret offset 0. A non-empty selection stays inside the text. */
internal fun searchCapsuleCursor(text: String, selectionEnd: Int): Int =
    if (text.isEmpty()) 0 else selectionEnd.coerceIn(0, text.length)

@Composable
private fun SearchClearMark(modifier: Modifier = Modifier, tint: Color = PublicTone.ink) {
    Canvas(modifier) {
        val s = size.minDimension
        val stroke = Stroke(width = s * (1.4f / 18f), cap = StrokeCap.Round)
        val center = Offset(s / 2f, s / 2f)
        drawCircle(tint, radius = s / 2f - stroke.width / 2f, center = center, style = stroke)
        val inset = s * (5.2f / 18f)
        drawLine(tint, Offset(inset, inset), Offset(s - inset, s - inset), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(s - inset, inset), Offset(inset, s - inset), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

@Composable
private fun SearchDismissMark(modifier: Modifier = Modifier, tint: Color = PublicTone.ink) {
    Canvas(modifier) {
        val s = size.minDimension
        val width = s * (1.6f / 15f)
        val inset = s * (1.2f / 15f)
        drawLine(tint, Offset(inset, inset), Offset(s - inset, s - inset), strokeWidth = width, cap = StrokeCap.Round)
        drawLine(tint, Offset(s - inset, inset), Offset(inset, s - inset), strokeWidth = width, cap = StrokeCap.Round)
    }
}

@Composable
internal fun SearchCapsule(
    text: String,
    onChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    showClear: Boolean = true,
    onDone: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    showDismiss: Boolean = onDismiss != null,
    scale: Float = 1f,
    widthPx: Float = 318f,
    height: SearchCapsuleHeight = SearchCapsuleHeight.Size44,
    showEdge: Boolean = true,
    submitState: Boolean = false,
    onSubmit: (() -> Unit)? = null,
    fillWidth: Boolean = false,
) {
    val d = { px: Float -> designDp(px, scale) }
    val metrics = searchCapsuleMetrics(height)
    val shape = RoundedCornerShape(d(metrics.radius))
    val typed = text.isNotEmpty()
    var field by remember {
        mutableStateOf(TextFieldValue(text, TextRange(searchCapsuleCursor(text, text.length))))
    }
    if (text.isEmpty()) {
        val cursor = searchCapsuleCursor(text, field.selection.end)
        val pinned = TextFieldValue("", TextRange(cursor))
        if (field != pinned) field = pinned
    } else if (field.text != text) {
        field = TextFieldValue(
            text,
            TextRange(
                field.selection.start.coerceIn(0, text.length),
                searchCapsuleCursor(text, field.selection.end),
            ),
        )
    }
    val placeholderColor = Color(metrics.placeholderRgb)
    val textColor = qlutchInk(Color(metrics.textRgb))
    val edge = if (showEdge) Modifier.border(d(1f), qlutchBorder(Color(metrics.insetRgb)), shape) else Modifier
    val fieldStyle = publicText(metrics.font * scale, textColor, PublicRegular, TextAlign.Start)
    val drawDismiss = searchCapsuleMountsDismiss(onDismiss != null, showDismiss)
    val mountsSubmit = searchCapsuleMountsSubmit(submitState, text)
    val endPad = if (mountsSubmit) searchCapsuleSubmitInset(height) else metrics.paddingX
    Row(
        modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(18f)),
    ) {
        Row(
            Modifier
                .then(if (fillWidth) Modifier.weight(1f) else Modifier.width(d(widthPx)))
                .height(d(metrics.height))
                .dropShadow(
                    shape,
                    Shadow(
                        radius = d(8f),
                        spread = 0.dp,
                        offset = DpOffset(0.dp, d(2f)),
                        color = Color(0xFF1F2433),
                        alpha = 0.08f,
                    ),
                )
                .clip(shape)
                .background(qlutchSurface())
                .then(edge)
                .padding(start = d(metrics.paddingX), end = d(endPad)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(metrics.gap)),
        ) {
            PublicIconMark(PublicIcon.Search, Modifier.size(d(metrics.icon)), Color(metrics.iconRgb))
            BasicTextField(
                value = field,
                onValueChange = { next ->
                    val resolved = if (next.text.isEmpty()) {
                        TextFieldValue("", TextRange(searchCapsuleCursor(next.text, next.selection.end)))
                    } else {
                        next
                    }
                    field = resolved
                    if (resolved.text != text) onChange(resolved.text)
                },
                singleLine = true,
                textStyle = fieldStyle,
                cursorBrush = SolidColor(textColor),
                keyboardOptions = KeyboardOptions(imeAction = if (onDone == null) ImeAction.Default else ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        if (!typed && placeholder.isNotEmpty()) {
                            Text(
                                placeholder,
                                style = publicText(metrics.font * scale, placeholderColor, PublicRegular, TextAlign.Start),
                                maxLines = 1,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        Box(Modifier.fillMaxWidth()) { inner() }
                    }
                },
            )
            if (searchCapsuleShowsClear(showClear, submitState, text)) {
                Box(
                    Modifier
                        .size(d(18f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onClear,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SearchClearMark(Modifier.size(d(18f)), textColor)
                }
            }
            if (mountsSubmit) {
                val side = searchCapsuleSubmitSide(height)
                Box(
                    Modifier
                        .size(d(side))
                        .clip(CircleShape)
                        .background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFF12182C))
                        .then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(2f), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, CircleShape) else Modifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { (onSubmit ?: onDone)?.invoke() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(d(side * 16f / 28f))) {
                        drawPhosphor(PhosphorIcon.ArrowUp, Color.White)
                    }
                }
            }
        }
        if (drawDismiss) {
            Box(
                Modifier
                    .size(d(15f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onDismiss?.invoke() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                SearchDismissMark(Modifier.size(d(15f)), textColor)
            }
        }
    }
}

internal enum class SectionTrailing { ViewAll, Plus, None }

@Composable
internal fun SectionHeader(
    title: String,
    onAction: () -> Unit = {},
    modifier: Modifier = Modifier,
    trailing: SectionTrailing = SectionTrailing.ViewAll,
    viewAllLabel: String = "查看全部",
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        modifier.width(d(358f)).height(d(24f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            title,
            style = publicText(17f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start, 24f * scale),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        when (trailing) {
            SectionTrailing.ViewAll -> Text(
                viewAllLabel,
                style = publicText(13f * scale, PublicTone.muted, PublicRegular, TextAlign.Start),
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onAction,
                ),
            )
            SectionTrailing.Plus -> Box(
                Modifier
                    .size(d(28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onAction,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PublicIconMark(PublicIcon.Plus, Modifier.size(d(18f)))
            }
            SectionTrailing.None -> Spacer(Modifier.size(d(1f)))
        }
    }
}

internal enum class ActionButtonType { Primary, Secondary, Text }

@Composable
internal fun ActionButton(
    type: ActionButtonType,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    scale: Float = 1f,
    widthPx: Float? = if (type == ActionButtonType.Text) null else 358f,
    showEdge: Boolean = true,
    iconSize: Float = 24f,
    heightPx: Float = 52f,
    hugWidth: Boolean = false,
) {
    val d = { px: Float -> designDp(px, scale) }
    val height = d(heightPx)
    val shape = RoundedCornerShape(height / 2)
    val dark = qlutchDarkActive()
    val textColor = when {
        type == ActionButtonType.Primary && dark -> QlutchDarkTheme.ink
        type == ActionButtonType.Primary -> PublicTone.white
        !enabled -> (if (dark) QlutchDarkTheme.muted else PublicTone.muted)
        else -> (if (dark) QlutchDarkTheme.ink else PublicTone.ink)
    }
    var plate = modifier.height(height)
    // 横向内边距放在底色之后，落在按钮底色内部（此前在底色之前，hugWidth 时内边距跑到底色外面，按钮左右没有留白）。
    val innerPad: Float? = when {
        hugWidth -> 28f
        widthPx == null -> 12f
        else -> null
    }
    if (innerPad == null && widthPx != null) {
        plate = plate.width(d(widthPx))
    }
    plate = when (type) {
        ActionButtonType.Primary -> {
            if (dark) {
                val fill = if (enabled) QlutchDarkTheme.page else PublicTone.disabledFill
                val edged = plate.clip(shape).background(fill)
                if (enabled) edged.border(d(2f), QlutchDarkTheme.primaryStroke, shape) else edged
            } else {
                val fill = if (enabled) PublicTone.navy else PublicTone.disabledFill
                val shadowed = if (enabled) {
                    plate.dropShadow(
                        shape,
                        Shadow(
                            radius = d(20f),
                            spread = 0.dp,
                            offset = DpOffset(0.dp, d(8f)),
                            color = PublicTone.navy,
                            alpha = 0.16f,
                        ),
                    )
                } else {
                    plate
                }
                shadowed.clip(shape).background(fill)
            }
        }
        ActionButtonType.Secondary -> {
            val fill = if (dark) QlutchDarkTheme.page else PublicTone.white
            val edge = if (dark) QlutchDarkTheme.border else PublicTone.line
            val filled = plate.clip(shape).background(fill)
            if (showEdge) filled.border(d(1.5f), edge, shape) else filled
        }
        ActionButtonType.Text -> plate
    }
    Row(
        plate
            .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            enabled = enabled && !loading,
            role = Role.Button,
            onClick = onClick,
        )
            .then(if (innerPad != null) Modifier.padding(horizontal = d(innerPad)) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(d(8f), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A request in flight replaces the leading icon with the spinner, left of the label.
        if (loading) {
            Box(Modifier.size(d(iconSize)), contentAlignment = Alignment.Center) {
                LoadingSpinner(color = textColor, size = d(18f), strokeWidth = d(2f))
            }
        } else if (icon != null) {
            Box(Modifier.size(d(iconSize)), contentAlignment = Alignment.Center) { icon() }
        }
        Text(label, style = publicText(16f * scale, textColor, PublicBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal enum class ResourceChipKind(val label: String) {
    Friends("好友"),
    Coins("金币"),
    Streak("连续"),
    StreakZero("连续为零"),
    Egg("彩蛋"),
    Live("Live"),
    Score("战绩"),
}

/** Kind stays on the caller's choice. A value of "0" does not switch Streak to StreakZero. */
internal fun resourceChipResolvedKind(kind: ResourceChipKind, value: String): ResourceChipKind {
    if (value.isEmpty()) return kind
    return kind
}

/** The red dot is independent of the value. */
internal fun resourceChipShowsBadge(badge: Boolean): Boolean = badge

@Composable
internal fun ResourceChip(
    kind: ResourceChipKind,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Boolean = false,
    scale: Float = 1f,
    icon: (@Composable () -> Unit)? = null,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(20f))
    val resolved = resourceChipResolvedKind(kind, value)
    Box(modifier) {
        Row(
            Modifier
                .height(d(40f))
                .widthIn(min = d(55f))
                .dropShadow(
                    shape,
                    Shadow(
                        radius = 0.dp,
                        spread = 0.dp,
                        offset = DpOffset(0.dp, d(1f)),
                        color = Color(0xFF0F172A),
                        alpha = 0.04f,
                    ),
                )
                .clip(shape)
                .background(qlutchSurface())
                .border(d(1.5f), qlutchBorder(PublicTone.line), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                )
                .padding(start = d(6f), end = d(10f))
                .semantics { contentDescription = resolved.label + value },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(4f)),
        ) {
            Box(Modifier.size(d(24f)), contentAlignment = Alignment.Center) {
                if (icon != null) icon() else ChipGlyph(resolved, Modifier.fillMaxSize())
            }
            Text(value, style = publicText(13f * scale, qlutchInk(PublicTone.ink), PublicBold), maxLines = 1)
        }
        if (resourceChipShowsBadge(badge)) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .size(d(7f))
                    .clip(CircleShape)
                    .background(PublicTone.badge),
            )
        }
    }
}

@Composable
private fun ChipGlyph(kind: ResourceChipKind, modifier: Modifier) {
    when (kind) {
        ResourceChipKind.Friends -> PublicIconMark(PublicIcon.People, modifier)
        ResourceChipKind.Coins -> PublicRasterImage(PublicRaster.Coin, modifier)
        ResourceChipKind.Streak -> PublicRasterImage(PublicRaster.Flame, modifier)
        ResourceChipKind.StreakZero -> PublicRasterImage(PublicRaster.FlameZero, modifier)
        ResourceChipKind.Egg -> PublicRasterImage(PublicRaster.Egg, modifier)
        ResourceChipKind.Live -> PublicRasterImage(PublicRaster.Joystick, modifier)
        ResourceChipKind.Score -> PublicRasterImage(PublicRaster.Star, modifier)
    }
}

internal enum class AvatarShape { Circle, Octagon }

internal enum class AvatarSize(val content: Float) {
    S40(40f),
    S56(56f),
    S80(80f),
}

@Composable
internal fun PublicAvatar(
    image: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    shape: AvatarShape = AvatarShape.Circle,
    size: AvatarSize = AvatarSize.S40,
    badge: Boolean = false,
    edit: Boolean = false,
    onEdit: () -> Unit = {},
    onClick: (() -> Unit)? = null,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val outer = size.content + 8f
    val clip = if (shape == AvatarShape.Circle) CircleShape else OctagonShape
    var face = Modifier
        .size(d(size.content))
        .clip(clip)
        .background(qlutchSurface())
    if (onClick != null) {
        face = face.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    }
    Box(modifier.size(d(outer))) {
        Box(face.align(Alignment.Center)) { image() }
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = d(-2f), y = d(0f))
                    .size(width = d(10f), height = d(12f))
                    .clip(CircleShape)
                    .background(PublicTone.badge),
            )
        }
        if (edit) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(d(22f))
                    .shadow(d(1f), CircleShape)
                    .clip(CircleShape)
                    .background(qlutchSurface())
                    .border(d(1.5f), qlutchBorder(PublicTone.line), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onEdit,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PublicIconMark(PublicIcon.Edit, Modifier.size(d(12f)))
            }
        }
    }
}

private object OctagonShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): Outline {
        val cut = size.minDimension * 0.2929f
        val path = Path().apply {
            moveTo(cut, 0f)
            lineTo(size.width - cut, 0f)
            lineTo(size.width, cut)
            lineTo(size.width, size.height - cut)
            lineTo(size.width - cut, size.height)
            lineTo(cut, size.height)
            lineTo(0f, size.height - cut)
            lineTo(0f, cut)
            close()
        }
        return Outline.Generic(path)
    }
}

internal fun publicText(
    sizeSp: Float,
    color: Color,
    family: FontFamily,
    align: TextAlign = TextAlign.Center,
    lineSp: Float = sizeSp,
): TextStyle = TextStyle(
    color = color,
    fontFamily = family,
    fontSize = sizeSp.sp,
    lineHeight = lineSp.sp,
    textAlign = align,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)
