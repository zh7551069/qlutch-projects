package dev.qlutch.app.ui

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.R

/**
 * Public component library for the home-facing kit.
 *
 * Callers convert once: scale = min(contentWidth, 430) / 390, then pass [scale].
 * These composables multiply design pixels by that factor and do not read the screen.
 *
 * Written API (both clients use the same names and defaults):
 * - [CircleIconStyle] Default / Ghost. [CircleIconButton]: style, icon, badge (default off),
 *   diameter (default 40), iconSize (default 18), onClick, scale, showEdge (default true, Default only).
 * - [SearchCapsule]: text, placeholder, onChange, onClear, showClear (default on),
 *   width (default 318), height 44, showEdge (default true).
 *   The clear control is mounted only when showClear is on and the text is non-empty.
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
 *   Primary and Secondary default 358 by 52. Text height 52, width follows the label.
 *
 * showEdge true keeps the current outer stroke and outer shadow. false drops both and
 * keeps the white fill. Ghost and Primary ignore it, so a caller cannot turn the
 * primary shadow off through this flag.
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
    Gamepad("gamepad.png"),
    Joystick("joystick.png"),
    Sprout("sprout.png"),
    StudyGroup("study-group.png"),
    ChatBubbles("chat-bubbles.png"),
    Pack("pack.png"),
    Lion("lion.png"),
    Panda("panda.png"),
    Penguin("penguin.png"),
    Monkey("monkey.png"),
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
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(PublicTone.ghost))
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
        Box(modifier.background(PublicTone.ghost))
    }
}

internal enum class PublicIcon {
    Back, Close, Menu, Plus, Search, Chevron, More, Edit, People, Flame, Settings, Message, Note,
}

@Composable
internal fun PublicIconMark(icon: PublicIcon, modifier: Modifier = Modifier, tint: Color = PublicTone.ink) {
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
            PublicIcon.Close -> {
                drawLine(tint, p(6f, 6f), p(18f, 18f), stroke.width, StrokeCap.Round)
                drawLine(tint, p(18f, 6f), p(6f, 18f), stroke.width, StrokeCap.Round)
            }
            PublicIcon.Menu -> {
                listOf(7f, 12f, 17f).forEach { y ->
                    drawLine(tint, p(5f, y), p(19f, y), stroke.width, StrokeCap.Round)
                }
            }
            PublicIcon.Plus -> {
                drawLine(tint, p(12f, 5f), p(12f, 19f), stroke.width, StrokeCap.Round)
                drawLine(tint, p(5f, 12f), p(19f, 12f), stroke.width, StrokeCap.Round)
            }
            PublicIcon.Search -> {
                drawCircle(tint, radius = s * (6.5f / 24f), center = p(10.5f, 10.5f), style = stroke)
                drawLine(tint, p(15.2f, 15.2f), p(19f, 19f), stroke.width, StrokeCap.Round)
            }
            PublicIcon.Chevron -> {
                val path = Path().apply {
                    moveTo(p(9f, 6f).x, p(9f, 6f).y)
                    lineTo(p(15f, 12f).x, p(15f, 12f).y)
                    lineTo(p(9f, 18f).x, p(9f, 18f).y)
                }
                drawPath(path, tint, style = stroke)
            }
            PublicIcon.More -> {
                val r = s * (1.6f / 24f)
                listOf(6.5f, 12f, 17.5f).forEach { y -> drawCircle(tint, r, p(12f, y)) }
            }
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
            PublicIcon.People -> {
                drawCircle(tint, radius = s * (3.2f / 24f), center = p(9f, 8f), style = stroke)
                drawCircle(tint, radius = s * (2.6f / 24f), center = p(16f, 9f), style = stroke)
                val body = Path().apply {
                    moveTo(p(3.5f, 19f).x, p(3.5f, 19f).y)
                    quadraticTo(p(9f, 13.5f).x, p(9f, 13.5f).y, p(14f, 19f).x, p(14f, 19f).y)
                }
                drawPath(body, tint, style = stroke)
                val second = Path().apply {
                    moveTo(p(13f, 19f).x, p(13f, 19f).y)
                    quadraticTo(p(17f, 14.5f).x, p(17f, 14.5f).y, p(21.5f, 19f).x, p(21.5f, 19f).y)
                }
                drawPath(second, tint, style = stroke)
            }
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
            PublicIcon.Settings -> {
                drawPath(settingsGear(s), tint, style = stroke)
                drawCircle(tint, radius = s * (2.7f / 24f), center = p(12f, 12f), style = stroke)
            }
            PublicIcon.Message -> drawPath(messageBubble(s), tint, style = stroke)
            PublicIcon.Note -> drawPath(noteGlyph(s), tint, style = stroke)
        }
    }
}

/** Outer cog of the line settings icon: one outline, inner hole drawn separately. */
private fun settingsGear(s: Float): Path {
    val path = Path()
    val cx = s / 2f
    val cy = s / 2f
    val teeth = 8
    val valley = s * (6.35f / 24f)
    val peak = s * (9.2f / 24f)
    val step = (Math.PI * 2.0 / teeth).toFloat()
    val shoulder = step * 0.16f
    var moved = false
    for (i in 0 until teeth) {
        val mid = -Math.PI.toFloat() / 2f + i * step
        val samples = arrayOf(
            mid - step / 2f + shoulder to valley,
            mid - shoulder to valley,
            mid - shoulder to peak,
            mid + shoulder to peak,
            mid + shoulder to valley,
            mid + step / 2f - shoulder to valley,
        )
        for ((angle, radius) in samples) {
            val x = cx + cos(angle) * radius
            val y = cy + sin(angle) * radius
            if (!moved) {
                path.moveTo(x, y)
                moved = true
            } else {
                path.lineTo(x, y)
            }
        }
    }
    path.close()
    return path
}

/** Single speech-bubble contour. Bounds follow the line message icon, about 17.6 by 14.7 in a 24 box. */
private fun messageBubble(s: Float): Path {
    fun q(x: Float, y: Float) = Offset(x / 24f * s, y / 24f * s)
    return Path().apply {
        moveTo(q(7.2f, 4.6f).x, q(7.2f, 4.6f).y)
        lineTo(q(16.8f, 4.6f).x, q(16.8f, 4.6f).y)
        quadraticTo(q(20.8f, 4.6f).x, q(20.8f, 4.6f).y, q(20.8f, 8.4f).x, q(20.8f, 8.4f).y)
        lineTo(q(20.8f, 12.4f).x, q(20.8f, 12.4f).y)
        quadraticTo(q(20.8f, 16.2f).x, q(20.8f, 16.2f).y, q(16.8f, 16.2f).x, q(16.8f, 16.2f).y)
        lineTo(q(12.4f, 16.2f).x, q(12.4f, 16.2f).y)
        lineTo(q(8.2f, 19.4f).x, q(8.2f, 19.4f).y)
        lineTo(q(9.4f, 16.2f).x, q(9.4f, 16.2f).y)
        lineTo(q(7.2f, 16.2f).x, q(7.2f, 16.2f).y)
        quadraticTo(q(3.2f, 16.2f).x, q(3.2f, 16.2f).y, q(3.2f, 12.4f).x, q(3.2f, 12.4f).y)
        lineTo(q(3.2f, 8.4f).x, q(3.2f, 8.4f).y)
        quadraticTo(q(3.2f, 4.6f).x, q(3.2f, 4.6f).y, q(7.2f, 4.6f).x, q(7.2f, 4.6f).y)
        close()
    }
}

/**
 * Note page, folded corner, and two writing lines.
 * The drawer export stacks three vectors for this glyph and does not name a line icon.
 */
private fun noteGlyph(s: Float): Path {
    fun q(x: Float, y: Float) = Offset(x / 24f * s, y / 24f * s)
    return Path().apply {
        moveTo(q(6.5f, 4.5f).x, q(6.5f, 4.5f).y)
        lineTo(q(14f, 4.5f).x, q(14f, 4.5f).y)
        lineTo(q(18f, 8.5f).x, q(18f, 8.5f).y)
        lineTo(q(18f, 19.5f).x, q(18f, 19.5f).y)
        lineTo(q(6.5f, 19.5f).x, q(6.5f, 19.5f).y)
        close()
        moveTo(q(14f, 4.5f).x, q(14f, 4.5f).y)
        lineTo(q(14f, 8.5f).x, q(14f, 8.5f).y)
        lineTo(q(18f, 8.5f).x, q(18f, 8.5f).y)
        moveTo(q(9.2f, 12.4f).x, q(9.2f, 12.4f).y)
        lineTo(q(15.4f, 12.4f).x, q(15.4f, 12.4f).y)
        moveTo(q(9.2f, 15.8f).x, q(9.2f, 15.8f).y)
        lineTo(q(13.2f, 15.8f).x, q(13.2f, 15.8f).y)
    }
}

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
    iconSize: Float = 18f,
    icon: @Composable () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    Box(modifier.size(d(diameter))) {
        val shape = CircleShape
        val plate = when {
            style != CircleIconStyle.Default -> Modifier.fillMaxSize().clip(shape).background(PublicTone.ghost)
            showEdge -> Modifier
                .fillMaxSize()
                .shadow(d(1f), shape, ambientColor = PublicTone.primaryShadow, spotColor = PublicTone.primaryShadow)
                .clip(shape)
                .background(PublicTone.white)
                .border(d(1.5f), PublicTone.line, shape)
            else -> Modifier.fillMaxSize().clip(shape).background(PublicTone.white)
        }
        Box(
            plate.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(d(iconSize)), contentAlignment = Alignment.Center) { icon() }
        }
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = d(-4f), y = d(2f))
                    .size(d(8f))
                    .clip(CircleShape)
                    .background(PublicTone.badge),
            )
        }
    }
}

/** Clear control is absent whenever the field has no characters, even if [showClear] is on. */
internal fun searchCapsuleMountsClear(showClear: Boolean, text: String): Boolean =
    showClear && text.isNotEmpty()

/** Empty text always reports caret offset 0. A non-empty selection stays inside the text. */
internal fun searchCapsuleCursor(text: String, selectionEnd: Int): Int =
    if (text.isEmpty()) 0 else selectionEnd.coerceIn(0, text.length)

@Composable
internal fun SearchCapsule(
    text: String,
    onChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    showClear: Boolean = true,
    onDone: (() -> Unit)? = null,
    scale: Float = 1f,
    widthPx: Float = 318f,
    showEdge: Boolean = true,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(22f))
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
    val edge = if (showEdge) Modifier.border(d(1.5f), PublicTone.line, shape) else Modifier
    val fieldStyle = publicText(14f * scale, PublicTone.ink, PublicRegular, TextAlign.Start)
    Row(
        modifier
            .width(d(widthPx))
            .height(d(44f))
            .clip(shape)
            .background(PublicTone.white)
            .then(edge)
            .padding(horizontal = d(16f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
        PublicIconMark(PublicIcon.Search, Modifier.size(d(16f)), PublicTone.placeholder)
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
            cursorBrush = SolidColor(PublicTone.ink),
            keyboardOptions = KeyboardOptions(imeAction = if (onDone == null) ImeAction.Default else ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (!typed && placeholder.isNotEmpty()) {
                        Text(
                            placeholder,
                            style = publicText(14f * scale, PublicTone.placeholder, PublicRegular, TextAlign.Start),
                            maxLines = 1,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                    Box(Modifier.fillMaxWidth()) { inner() }
                }
            },
        )
        if (searchCapsuleMountsClear(showClear, text)) {
            Box(
                Modifier
                    .size(d(16f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClear,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PublicIconMark(PublicIcon.Close, Modifier.size(d(16f)), PublicTone.placeholder)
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
            style = publicText(17f * scale, PublicTone.ink, PublicBold, TextAlign.Start, 24f * scale),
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
    icon: (@Composable () -> Unit)? = null,
    scale: Float = 1f,
    widthPx: Float? = if (type == ActionButtonType.Text) null else 358f,
    showEdge: Boolean = true,
    iconSize: Float = 24f,
    heightPx: Float = 52f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val height = d(heightPx)
    val shape = RoundedCornerShape(height / 2)
    val textColor = when {
        type == ActionButtonType.Primary -> PublicTone.white
        !enabled -> PublicTone.muted
        else -> PublicTone.ink
    }
    var plate = modifier.height(height)
    plate = if (widthPx == null) plate.padding(horizontal = d(12f)) else plate.width(d(widthPx))
    plate = when (type) {
        ActionButtonType.Primary -> {
            val fill = if (enabled) PublicTone.navy else PublicTone.disabledFill
            plate
                .shadow(if (enabled) d(8f) else 0.dp, shape, ambientColor = PublicTone.primaryShadow, spotColor = PublicTone.primaryShadow)
                .clip(shape)
                .background(fill)
        }
        ActionButtonType.Secondary -> {
            val filled = plate.clip(shape).background(PublicTone.white)
            if (showEdge) filled.border(d(1.5f), PublicTone.line, shape) else filled
        }
        ActionButtonType.Text -> plate
    }
    Row(
        plate.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        ),
        horizontalArrangement = Arrangement.spacedBy(d(8f), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Box(Modifier.size(d(iconSize)), contentAlignment = Alignment.Center) { icon() }
        Text(label, style = publicText(16f * scale, textColor, PublicBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal enum class ResourceChipKind(val label: String) {
    Friends("好友"),
    Coins("金币"),
    Streak("连续"),
    StreakZero("连续为零"),
    Live("Live"),
}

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
    Box(modifier) {
        Row(
            Modifier
                .height(d(40f))
                .widthIn(min = d(55f))
                .shadow(d(1f), shape, ambientColor = PublicTone.primaryShadow, spotColor = PublicTone.primaryShadow)
                .clip(shape)
                .background(PublicTone.white)
                .border(d(1.5f), PublicTone.line, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                )
                .padding(start = d(6f), end = d(10f))
                .semantics { contentDescription = kind.label + value },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(4f)),
        ) {
            Box(Modifier.size(d(24f)), contentAlignment = Alignment.Center) {
                if (icon != null) icon() else ChipGlyph(kind, Modifier.fillMaxSize())
            }
            Text(value, style = publicText(13f * scale, PublicTone.ink, PublicBold), maxLines = 1)
        }
        if (badge) {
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
        ResourceChipKind.Streak -> PublicIconMark(PublicIcon.Flame, modifier, PublicTone.ink)
        ResourceChipKind.StreakZero -> PublicIconMark(PublicIcon.Flame, modifier, PublicTone.muted)
        ResourceChipKind.Live -> PublicRasterImage(PublicRaster.Gamepad, modifier)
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
        .background(PublicTone.white)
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
                    .background(PublicTone.white)
                    .border(d(1.5f), PublicTone.line, CircleShape)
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
