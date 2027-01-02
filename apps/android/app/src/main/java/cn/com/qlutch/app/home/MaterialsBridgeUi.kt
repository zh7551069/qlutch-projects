package cn.com.qlutch.app.home

import cn.com.qlutch.app.ui.PackMenuPositionProvider

import androidx.compose.ui.window.PopupProperties

import androidx.compose.ui.window.Popup

import androidx.compose.ui.platform.LocalDensity

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ui.HeaderBackChevron
import cn.com.qlutch.app.ui.PackMoreDots
import cn.com.qlutch.app.ui.PACK_DOTS_DOT
import cn.com.qlutch.app.ui.PACK_DOTS_PITCH
import cn.com.qlutch.app.ui.PACK_DOTS_BOX

internal fun bridgeDp(px: Float, scale: Float) = (px * scale).dp
internal fun bridgeSp(px: Float, scale: Float) = (px * scale).sp

internal val BridgeInk = Color(0xFF000000)
internal val BridgeCardShadow = Color(0x0D000000)

@Composable
internal fun BridgeImage(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        runCatching {
            context.assets.open("materials-bridge/$name.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
    } else {
        Box(modifier)
    }
}

@Composable
internal fun BridgeSectionTitle(text: String, scale: Float) {
    Text(text, color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
}

@Composable
internal fun BridgeCircleButton(
    scale: Float,
    icon: String,
    size: Float = 42f,
    elevated: Boolean = true,
    onClick: () -> Unit,
) {
    // 关闭钮按设计稿（D8-Magic-Import：closex h-[18px] w-[18px]）= 裸 18 盒 X 线性图标，无白圆底、无阴影；
    // 36dp 只作透明点击热区。学习材料弹框家族所有场景共用本组件，此处一处修改全部生效。其余图标保持调用方尺寸。
    val isClose = icon == "close"
    val circle = if (isClose) 36f else size
    val mark = if (isClose) 18f else size * 0.42f
    val base = Modifier
        .size(bridgeDp(circle, scale))
        .then(if (elevated && !isClose) Modifier.shadow(bridgeDp(4f, scale), CircleShape) else Modifier)
        .clip(CircleShape)
        .background(if (isClose) Color.Transparent else cn.com.qlutch.app.ui.qlutchSurface())
        .clickable(onClick = onClick)
    Box(base, contentAlignment = Alignment.Center) {
        when {
            !elevated && icon == "back" -> HeaderBackChevron(
                Modifier.size(bridgeDp(20f, scale)),
                scale = scale,
                box = 20f,
            )
            !elevated && icon == "more" -> PackMoreDots(
                tint = cn.com.qlutch.app.ui.qlutchInk(BridgeInk),
                dot = bridgeDp(PACK_DOTS_DOT, scale),
                pitch = bridgeDp(PACK_DOTS_PITCH, scale),
                modifier = Modifier.size(bridgeDp(PACK_DOTS_BOX, scale)),
            )
            else -> BridgeImage(icon, Modifier.size(bridgeDp(mark, scale)))
        }
    }
}

@Composable
internal fun BridgePrimaryButton(
    label: String,
    scale: Float,
    enabled: Boolean = true,
    color: Color = Color(0xFF0B1220),
    icon: String? = null,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(bridgeDp(25f, scale))
    val navyPrimary = color == Color(0xFF0B1220) || color == Color(0xFF101428) || color == Color(0xFF0D1429)
    val themed = enabled && navyPrimary && cn.com.qlutch.app.ui.qlutchDarkActive()
    Row(
        Modifier
            .fillMaxWidth()
            .height(bridgeDp(50f, scale))
            .clip(shape)
            .background(if (!enabled) Color(0xFF66758F) else if (themed) cn.com.qlutch.app.ui.QlutchDarkTheme.page else color)
            .then(if (themed) Modifier.border(bridgeDp(2f, scale), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(bridgeDp(8f, scale)))
        } else if (icon != null) {
            BridgeImage(icon, Modifier.size(bridgeDp(22f, scale)))
            Spacer(Modifier.width(bridgeDp(8f, scale)))
        }
        Text(label, color = if (themed) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun Modifier.bridgeCard(scale: Float, radius: Float = 22f): Modifier {
    val shape = RoundedCornerShape(bridgeDp(radius, scale))
    return this
        .dropShadow(
            shape,
            Shadow(
                radius = bridgeDp(10f, scale),
                spread = 0.dp,
                offset = DpOffset(0.dp, bridgeDp(2f, scale)),
                color = Color.Black,
                alpha = 0.05f,
            ),
        )
        .clip(shape)
        .background(cn.com.qlutch.app.ui.qlutchSurface())
}

@Composable
internal fun BridgeShortcut(
    label: String,
    art: String?,
    scale: Float,
    width: Float,
    height: Float,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .width(bridgeDp(width, scale))
            .height(bridgeDp(height, scale))
            .bridgeCard(scale, 22f)
            .clickable(onClick = onClick)
            .padding(top = bridgeDp(22f, scale), bottom = bridgeDp(16f, scale)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (art != null) {
            BridgeImage(art, Modifier.size(bridgeDp(50f, scale)))
        } else {
            Spacer(Modifier.size(bridgeDp(50f, scale)))
        }
        Text(label, color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk), fontSize = bridgeSp(15f, scale), fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
internal fun BridgeShareCard(scale: Float, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(bridgeDp(72f, scale))
            .bridgeCard(scale, 16f)
            .clickable(onClick = onClick)
            .padding(horizontal = bridgeDp(17f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BridgeImage("coin", Modifier.size(bridgeDp(34f, scale)))
        Spacer(Modifier.width(bridgeDp(10f, scale)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(bridgeDp(2f, scale))) {
            Text("分享知识包，赚金币", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000000)), fontSize = bridgeSp(12.5f, scale), fontWeight = FontWeight.Medium, fontFamily = cn.com.qlutch.app.shell.meSc)
            Text("每次保存 +250 金币", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF676E7D)), fontSize = bridgeSp(11f, scale), fontWeight = FontWeight.Normal, fontFamily = cn.com.qlutch.app.shell.meSc)
        }
        BridgeImage("share-arrow", Modifier.size(bridgeDp(24f, scale)))
    }
}

@Composable
internal fun BridgeCardFace(
    question: String,
    answer: String?,
    scale: Float,
    selected: Boolean? = null,
    onMore: (() -> Unit)? = null,
    onToggle: (() -> Unit)? = null,
    menuExpanded: Boolean = false,
    onDismissMenu: () -> Unit = {},
    menuContent: (@Composable () -> Unit)? = null,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .bridgeCard(scale, 22f)
            .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(start = bridgeDp(17f, scale), end = bridgeDp(12f, scale), top = bridgeDp(10f, scale), bottom = bridgeDp(12f, scale)),
    ) {
        Column(Modifier.fillMaxWidth().padding(end = bridgeDp(28f, scale))) {
            Text(
                question,
                color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk),
                fontSize = bridgeSp(14f, scale),
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(bridgeDp(8f, scale)))
            Box(Modifier.fillMaxWidth().height(bridgeDp(1f, scale)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8EBEF))))
            Spacer(Modifier.height(bridgeDp(8f, scale)))
            if (!answer.isNullOrBlank()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(bridgeDp(4f, scale)))
                        .background(Color(0xFFDCFCE7))
                        .padding(horizontal = bridgeDp(6f, scale), vertical = bridgeDp(2f, scale)),
                ) {
                    Text(answer, color = Color(0xFF245C3E), fontSize = bridgeSp(12f, scale), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Spacer(Modifier.height(bridgeDp(18f, scale)))
            }
        }
        if (onMore != null) {
            Box(
                Modifier.align(Alignment.TopEnd).size(bridgeDp(24f, scale)).clickable(onClick = onMore),
                contentAlignment = Alignment.Center,
            ) {
                BridgeImage("more-vert", Modifier.size(bridgeDp(18f, scale)))
                if (menuExpanded && menuContent != null) {
                    val density = LocalDensity.current
                    val gapY = with(density) { bridgeDp(8f, scale).roundToPx() }
                    Popup(
                        popupPositionProvider = remember(gapY) { PackMenuPositionProvider(gapX = 0, gapY = gapY) },
                        onDismissRequest = onDismissMenu,
                        properties = PopupProperties(focusable = true),
                    ) {
                        menuContent()
                    }
                }
            }
        }
        if (selected != null) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(bridgeDp(23f, scale))
                    .clip(RoundedCornerShape(bridgeDp(6f, scale)))
                    .background(if (selected) (if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFF0F1729)) else cn.com.qlutch.app.ui.qlutchSurface())
                    .border(bridgeDp(1.6f, scale), if (selected) (if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke else Color(0xFF0F1729)) else Color(0xFF384254), RoundedCornerShape(bridgeDp(6f, scale))),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) BridgeImage("check", Modifier.size(bridgeDp(14f, scale)))
            }
        }
    }
}

@Composable
internal fun BridgeMenu(
    scale: Float,
    rows: List<Pair<String, String?>>,
    onPick: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(bridgeDp(16f, scale))
    Column(
        Modifier
            .width(bridgeDp(213f, scale))
            .dropShadow(
                shape,
                Shadow(
                    radius = bridgeDp(24f, scale),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, bridgeDp(8f, scale)),
                    color = Color.Black,
                    alpha = 0.12f,
                ),
            )
            .clip(shape)
            .background(cn.com.qlutch.app.ui.qlutchSurface()),
    ) {
        rows.forEachIndexed { index, row ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(bridgeDp(1f, scale)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFF1F2F5))))
            Row(
                Modifier.fillMaxWidth().height(bridgeDp(42f, scale)).clickable { onPick(index) }.padding(horizontal = bridgeDp(16f, scale)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(row.first, modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F172A)), fontSize = bridgeSp(16f, scale))
                val icon = row.second
                if (icon != null) {
                    if (icon.startsWith("card-")) BridgeCardMenuGlyph(icon, scale)
                    else BridgeImage(icon, Modifier.size(bridgeDp(22f, scale)))
                }
            }
        }
    }
}

@Composable
internal fun BridgeSheetHeader(
    title: String,
    scale: Float,
    onClose: () -> Unit,
    leading: String = "close",
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BridgeCircleButton(scale, leading, 42f, onClick = onClose)
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726)),
            fontSize = bridgeSp(17f, scale),
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (trailing != null) trailing() else Spacer(Modifier.size(bridgeDp(42f, scale)))
    }
}

@Composable
internal fun BridgeSettingRow(label: String, on: Boolean, scale: Float, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(bridgeDp(36f, scale)), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(15f, scale), fontWeight = FontWeight.Medium)
        Box(
            Modifier.width(bridgeDp(50f, scale)).height(bridgeDp(32f, scale)).clip(RoundedCornerShape(bridgeDp(16f, scale))).background(if (on) Color(0xFF23C560) else if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.border else Color(0xFFE5E7EB)).clickable(onClick = onToggle).padding(bridgeDp(3f, scale)),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(bridgeDp(26f, scale)).clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
internal fun BridgeImportRow(label: String, icon: String, scale: Float, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(bridgeDp(78f, scale)).clickable(onClick = onClick).padding(horizontal = bridgeDp(16f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(bridgeDp(38f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF4F6F8))), contentAlignment = Alignment.Center) {
            BridgeImage(icon, Modifier.size(bridgeDp(22f, scale)))
        }
        Spacer(Modifier.width(bridgeDp(14f, scale)))
        Text(label, modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF050D1F)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.SemiBold)
        BridgeImage("chevron", Modifier.size(bridgeDp(18f, scale)))
    }
}

@Composable
internal fun BridgeOptionList(scale: Float, labels: List<String>, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bridgeDp(24f, scale))).border(bridgeDp(1.5f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE1E8EF)), RoundedCornerShape(bridgeDp(24f, scale)))) {
        labels.forEachIndexed { index, label ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(bridgeDp(1f, scale)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE9EEF2))))
            BridgeImportRow(label, if (index == 2) "src-files" else if (index == 1) "src-photos" else "src-camera", scale) { onPick(index) }
        }
    }
}

private data class BridgeMenuGlyphPart(
    val data: String,
    val viewW: Float,
    val viewH: Float,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val color: Color,
    val stroke: Float = 0f,
)

private val BridgeMenuInk = Color(0xFF0F172A)
private val BridgeMenuMoveInk = Color(0xFF1F2938)
private val BridgeMenuStarFill = Color(0xFFF49E0B)

private const val BridgeStarOutlinePath = "M19.1789 6.98316C19.093 6.71893 18.9307 6.48604 18.7127 6.31384C18.4946 6.14164 18.2304 6.03784 17.9534 6.01551L12.8831 5.60644L10.9255 0.872146C10.8196 0.614177 10.6394 0.393516 10.4078 0.238218C10.1762 0.0829201 9.90367 0 9.62482 0C9.34597 0 9.07342 0.0829201 8.84181 0.238218C8.61021 0.393516 8.43002 0.614177 8.32415 0.872146L6.36821 5.60558L1.29532 6.01551C1.0179 6.03897 0.753565 6.14378 0.535442 6.31681C0.31732 6.48984 0.15511 6.72338 0.0691337 6.98819C-0.0168421 7.253 -0.0227596 7.5373 0.0521225 7.80545C0.127005 8.07361 0.279356 8.31371 0.49009 8.49566L4.35728 11.8326L3.17907 16.8221C3.11318 17.0932 3.12931 17.3778 3.22543 17.6396C3.32154 17.9015 3.4933 18.1289 3.7189 18.293C3.9445 18.4571 4.21377 18.5505 4.49252 18.5613C4.77128 18.572 5.04695 18.4997 5.28454 18.3536L9.62439 15.6826L13.9668 18.3536C14.2045 18.498 14.4796 18.5689 14.7575 18.5573C15.0354 18.5457 15.3036 18.4522 15.5285 18.2885C15.7533 18.1247 15.9247 17.8981 16.021 17.6372C16.1173 17.3763 16.1342 17.0927 16.0697 16.8221L14.8872 11.8318L18.7544 8.4948C18.9668 8.31315 19.1206 8.07254 19.1961 7.80343C19.2717 7.53433 19.2657 7.24885 19.1789 6.98316ZM17.8606 7.45324L13.6755 11.0626C13.58 11.1449 13.509 11.2518 13.4702 11.3717C13.4314 11.4916 13.4263 11.6198 13.4555 11.7424L14.7342 17.1393C14.7375 17.1467 14.7379 17.1551 14.7351 17.1628C14.7324 17.1705 14.7269 17.1768 14.7196 17.1805C14.7042 17.1925 14.6999 17.19 14.687 17.1805L9.98446 14.2887C9.87616 14.2221 9.75152 14.1869 9.62439 14.1869C9.49725 14.1869 9.37261 14.2221 9.26431 14.2887L4.56181 17.1822C4.54892 17.19 4.54548 17.1925 4.52915 17.1822C4.5219 17.1785 4.51634 17.1722 4.51362 17.1645C4.5109 17.1568 4.51123 17.1484 4.51454 17.141L5.79329 11.7441C5.82244 11.6215 5.81733 11.4933 5.77853 11.3734C5.73973 11.2535 5.66873 11.1466 5.57329 11.0643L1.38814 7.45496C1.37782 7.44636 1.36837 7.43863 1.37696 7.41199C1.38556 7.38535 1.39243 7.38879 1.40532 7.38707L6.89845 6.94363C7.02444 6.93282 7.14501 6.88748 7.2469 6.81258C7.34879 6.73768 7.42804 6.63613 7.47595 6.5191L9.59173 1.39636C9.59861 1.38176 9.60118 1.37488 9.62181 1.37488C9.64243 1.37488 9.64501 1.38176 9.65189 1.39636L11.7728 6.5191C11.8212 6.63617 11.9009 6.73761 12.0033 6.81222C12.1057 6.88683 12.2266 6.93171 12.3529 6.94191L17.846 7.38535C17.8589 7.38535 17.8667 7.38535 17.8744 7.41027C17.8821 7.43519 17.8744 7.44465 17.8606 7.45324Z"
private const val BridgeStarFilledPath = "M17.5361 7.94239L13.92 11.0627L15.0217 15.729C15.0825 15.9823 15.0668 16.248 14.9767 16.4924C14.8866 16.7368 14.7261 16.949 14.5154 17.1023C14.3047 17.2555 14.0534 17.3428 13.7931 17.3533C13.5328 17.3637 13.2752 17.2968 13.053 17.161L8.99493 14.6635L4.93448 17.161C4.71224 17.296 4.45499 17.3623 4.19515 17.3515C3.9353 17.3407 3.68447 17.2532 3.47423 17.1001C3.264 16.947 3.10377 16.7351 3.01371 16.4911C2.92365 16.2471 2.9078 15.982 2.96814 15.729L4.07386 11.0627L0.457785 7.94239C0.261149 7.77244 0.118939 7.54833 0.0489135 7.29804C-0.0211117 7.04775 -0.0158481 6.78238 0.0640469 6.53507C0.143942 6.28775 0.294927 6.06946 0.498147 5.90744C0.701367 5.74543 0.947815 5.64687 1.20671 5.62408L5.94778 5.24158L7.77671 0.815513C7.87571 0.574295 8.0442 0.367963 8.26076 0.222749C8.47732 0.0775357 8.73218 0 8.99292 0C9.25366 0 9.50851 0.0775357 9.72508 0.222749C9.94164 0.367963 10.1101 0.574295 10.2091 0.815513L12.0372 5.24158L16.7783 5.62408C17.0377 5.64602 17.2849 5.74403 17.4889 5.90582C17.6928 6.06761 17.8445 6.286 17.9249 6.53361C18.0053 6.78122 18.0108 7.04706 17.9408 7.2978C17.8708 7.54855 17.7283 7.77305 17.5313 7.94319L17.5361 7.94239Z"
private const val BridgeEditPath = "M16.7845 4.24339L12.9448 0.402839C12.8171 0.275125 12.6655 0.173816 12.4987 0.104696C12.3318 0.0355758 12.153 0 11.9724 0C11.7918 0 11.613 0.0355758 11.4461 0.104696C11.2793 0.173816 11.1277 0.275125 11 0.402839L0.403054 11.0007C0.274817 11.1279 0.173148 11.2793 0.103956 11.4462C0.0347642 11.613 -0.000570143 11.792 0.0000069566 11.9726V15.8132C0.0000069566 16.1778 0.144873 16.5276 0.402735 16.7854C0.660598 17.0433 1.01033 17.1882 1.37501 17.1882H5.21555C5.39619 17.1887 5.57513 17.1534 5.74199 17.0842C5.90885 17.015 6.06029 16.9133 6.18751 16.7851L16.7845 6.18815C16.9122 6.06047 17.0135 5.90887 17.0826 5.74203C17.1517 5.57519 17.1873 5.39636 17.1873 5.21577C17.1873 5.03517 17.1517 4.85635 17.0826 4.68951C17.0135 4.52266 16.9122 4.37107 16.7845 4.24339ZM5.21555 15.8132H1.37501V11.9726L8.93751 4.4101L12.7781 8.25065L5.21555 15.8132ZM13.75 7.27784L9.90946 3.43815L11.972 1.37565L15.8125 5.21534L13.75 7.27784Z"
private const val BridgeSharePath = "M15.125 8.25054V16.5005C15.125 16.8652 14.9801 17.2149 14.7223 17.4728C14.4644 17.7307 14.1147 17.8755 13.75 17.8755H1.375C1.01033 17.8755 0.660591 17.7307 0.402728 17.4728C0.144866 17.2149 0 16.8652 0 16.5005V8.25054C0 7.88587 0.144866 7.53613 0.402728 7.27827C0.660591 7.02041 1.01033 6.87554 1.375 6.87554H3.4375C3.61984 6.87554 3.7947 6.94797 3.92364 7.07691C4.05257 7.20584 4.125 7.3807 4.125 7.56304C4.125 7.74538 4.05257 7.92025 3.92364 8.04918C3.7947 8.17811 3.61984 8.25054 3.4375 8.25054H1.375V16.5005H13.75V8.25054H11.6875C11.5052 8.25054 11.3303 8.17811 11.2014 8.04918C11.0724 7.92025 11 7.74538 11 7.56304C11 7.3807 11.0724 7.20584 11.2014 7.07691C11.3303 6.94797 11.5052 6.87554 11.6875 6.87554H13.75C14.1147 6.87554 14.4644 7.02041 14.7223 7.27827C14.9801 7.53613 15.125 7.88587 15.125 8.25054ZM4.61141 4.61195L6.875 2.34749V10.313C6.875 10.4954 6.94743 10.6702 7.07636 10.7992C7.2053 10.9281 7.38016 11.0005 7.5625 11.0005C7.74484 11.0005 7.91971 10.9281 8.04864 10.7992C8.17757 10.6702 8.25 10.4954 8.25 10.313V2.34749L10.5136 4.61195C10.6426 4.74095 10.8176 4.81342 11 4.81342C11.1824 4.81342 11.3574 4.74095 11.4864 4.61195C11.6154 4.48294 11.6879 4.30798 11.6879 4.12554C11.6879 3.9431 11.6154 3.76814 11.4864 3.63913L8.04891 0.201635C7.98506 0.137713 7.90923 0.0870039 7.82577 0.0524059C7.74231 0.017808 7.65285 0 7.5625 0C7.47215 0 7.38269 0.017808 7.29923 0.0524059C7.21577 0.0870039 7.13994 0.137713 7.07609 0.201635L3.63859 3.63913C3.50959 3.76814 3.43712 3.9431 3.43712 4.12554C3.43712 4.30798 3.50959 4.48294 3.63859 4.61195C3.7676 4.74095 3.94256 4.81342 4.125 4.81342C4.30744 4.81342 4.4824 4.74095 4.61141 4.61195Z"
private const val BridgeDeletePath = "M15.8125 2.75H12.375V2.0625C12.375 1.51549 12.1577 0.990886 11.7709 0.604092C11.3841 0.217299 10.8595 0 10.3125 0H6.1875C5.64049 0 5.11589 0.217299 4.72909 0.604092C4.3423 0.990886 4.125 1.51549 4.125 2.0625V2.75H0.6875C0.505164 2.75 0.330295 2.82243 0.201364 2.95136C0.072433 3.0803 0 3.25516 0 3.4375C0 3.61984 0.072433 3.7947 0.201364 3.92364C0.330295 4.05257 0.505164 4.125 0.6875 4.125H1.375V16.5C1.375 16.8647 1.51987 17.2144 1.77773 17.4723C2.03559 17.7301 2.38533 17.875 2.75 17.875H13.75C14.1147 17.875 14.4644 17.7301 14.7223 17.4723C14.9801 17.2144 15.125 16.8647 15.125 16.5V4.125H15.8125C15.9948 4.125 16.1697 4.05257 16.2986 3.92364C16.4276 3.7947 16.5 3.61984 16.5 3.4375C16.5 3.25516 16.4276 3.0803 16.2986 2.95136C16.1697 2.82243 15.9948 2.75 15.8125 2.75ZM5.5 2.0625C5.5 1.88016 5.57243 1.7053 5.70136 1.57636C5.8303 1.44743 6.00516 1.375 6.1875 1.375H10.3125C10.4948 1.375 10.6697 1.44743 10.7986 1.57636C10.9276 1.7053 11 1.88016 11 2.0625V2.75H5.5V2.0625ZM13.75 16.5H2.75V4.125H13.75V16.5ZM6.875 7.5625V13.0625C6.875 13.2448 6.80257 13.4197 6.67364 13.5486C6.5447 13.6776 6.36984 13.75 6.1875 13.75C6.00516 13.75 5.8303 13.6776 5.70136 13.5486C5.57243 13.4197 5.5 13.2448 5.5 13.0625V7.5625C5.5 7.38016 5.57243 7.2053 5.70136 7.07636C5.8303 6.94743 6.00516 6.875 6.1875 6.875C6.36984 6.875 6.5447 6.94743 6.67364 7.07636C6.80257 7.2053 6.875 7.38016 6.875 7.5625ZM11 7.5625V13.0625C11 13.2448 10.9276 13.4197 10.7986 13.5486C10.6697 13.6776 10.4948 13.75 10.3125 13.75C10.1302 13.75 9.95529 13.6776 9.82636 13.5486C9.69743 13.4197 9.625 13.2448 9.625 13.0625V7.5625C9.625 7.38016 9.69743 7.2053 9.82636 7.07636C9.95529 6.94743 10.1302 6.875 10.3125 6.875C10.4948 6.875 10.6697 6.94743 10.7986 7.07636C10.9276 7.2053 11 7.38016 11 7.5625Z"
private const val BridgeMoveLinePath = "M0.850006 0.850098H8.18334"
private const val BridgeMoveFolderPath = "M0.850006 6.35019V2.68352C0.850006 2.19729 1.04316 1.73097 1.38698 1.38716C1.73079 1.04334 2.19711 0.850186 2.68334 0.850186H6.25834C6.56495 0.84718 6.86742 0.921125 7.13806 1.06525C7.40871 1.20938 7.63888 1.41909 7.80751 1.67519L8.55001 2.77519C8.71694 3.02867 8.9442 3.23675 9.21138 3.38074C9.47857 3.52473 9.77732 3.60014 10.0808 3.60019H17.35C17.8362 3.60019 18.3026 3.79334 18.6464 4.13716C18.9902 4.48097 19.1833 4.94729 19.1833 5.43352V14.6002C19.1833 15.0864 18.9902 15.5527 18.6464 15.8965C18.3026 16.2404 17.8362 16.4335 17.35 16.4335H2.68334C2.19711 16.4335 1.73079 16.2404 1.38698 15.8965C1.04316 15.5527 0.850006 15.0864 0.850006 14.6002V13.6835"
private const val BridgeMoveArrowPath = "M0.850006 6.3501L3.60001 3.6001L0.850006 0.850098"

private fun bridgeCardMenuParts(kind: String): List<BridgeMenuGlyphPart> = when (kind) {
    "card-star-outline" -> listOf(
        BridgeMenuGlyphPart(BridgeStarOutlinePath, 20f, 19f, 1.38f, 1.38f, 19.25f, 18.56f, BridgeMenuInk),
    )
    "card-star-filled" -> {
        val frame = (22f - 20.57f) / 2f
        listOf(
            BridgeMenuGlyphPart(BridgeStarFilledPath, 18f, 18f, frame + 1.29f, frame + 1.29f, 17.99f, 17.35f, BridgeMenuStarFill),
        )
    }
    "card-edit" -> listOf(
        BridgeMenuGlyphPart(BridgeEditPath, 18f, 18f, 2.75f, 2.06f, 17.19f, 17.19f, BridgeMenuInk),
    )
    "card-share" -> listOf(
        BridgeMenuGlyphPart(BridgeSharePath, 16f, 18f, 3.44f, 1.37f, 15.13f, 17.88f, BridgeMenuInk),
    )
    "card-delete" -> listOf(
        BridgeMenuGlyphPart(BridgeDeletePath, 17f, 18f, 2.75f, 1.38f, 16.5f, 17.88f, BridgeMenuInk),
    )
    "card-move" -> listOf(
        BridgeMenuGlyphPart(BridgeMoveLinePath, 10f, 2f, 0.98f, 11.07f, 9.03f, 1.7f, BridgeMenuMoveInk, 1.7f),
        BridgeMenuGlyphPart(BridgeMoveFolderPath, 21f, 18f, 0.98f, 1.9f, 20.03f, 17.28f, BridgeMenuMoveInk, 1.7f),
        BridgeMenuGlyphPart(BridgeMoveArrowPath, 5f, 8f, 5.57f, 8.32f, 4.45f, 7.2f, BridgeMenuMoveInk, 1.7f),
    )
    else -> emptyList()
}

@Composable
internal fun BridgeCardMenuGlyph(kind: String, scale: Float, tint: Color? = null) {
    val parts = bridgeCardMenuParts(kind)
    val parsed = remember(kind) {
        parts.map { it to PathParser().parsePathString(it.data).toPath() }
    }
    Canvas(Modifier.size(bridgeDp(22f, scale))) {
        val unit = size.width / 22f
        parsed.forEach { (part, path) ->
            translate(left = part.left * unit, top = part.top * unit) {
                scale(scaleX = part.width / part.viewW * unit, scaleY = part.height / part.viewH * unit, pivot = Offset.Zero) {
                    val color = tint ?: part.color
                    if (part.stroke > 0f) {
                        drawPath(path, color, style = Stroke(width = part.stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    } else {
                        drawPath(path, color)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BridgeTitleFilledStar(scale: Float) {
    val path = remember { PathParser().parsePathString(BridgeStarFilledPath).toPath() }
    Canvas(Modifier.width(bridgeDp(22f, scale)).height(bridgeDp(21f, scale))) {
        val unit = size.width / 22f
        val glyph = 19f
        val left = (22f - glyph) / 2f
        val top = (21f - glyph) / 2f
        translate(left = left * unit, top = top * unit) {
            scale(scaleX = glyph / 18f * unit, scaleY = glyph / 18f * unit, pivot = Offset.Zero) {
                drawPath(path, BridgeMenuStarFill)
            }
        }
    }
}

// D3/D4/D5 右上关闭。只给这三页用，不改 BridgeSheetHeader 默认的左侧裸叉，也不改 BridgeCircleButton 对 close 的画法。
private const val BridgeSheetCloseXSmallPath = "M10.2826 9.22193C10.4234 9.36282 10.5026 9.55392 10.5026 9.75318C10.5026 9.95243 10.4234 10.1435 10.2826 10.2844C10.1417 10.4253 9.95056 10.5045 9.7513 10.5045C9.55204 10.5045 9.36095 10.4253 9.22005 10.2844L5.25193 6.31505L1.28255 10.2832C1.14165 10.4241 0.950558 10.5032 0.751301 10.5032C0.552044 10.5032 0.360947 10.4241 0.220051 10.2832C0.0791548 10.1423 2.96917e-09 9.95118 0 9.75193C-2.96917e-09 9.55267 0.0791548 9.36157 0.220051 9.22068L4.18943 5.25255L0.221301 1.28318C0.0804046 1.14228 0.00125003 0.951183 0.00125003 0.751926C0.00125003 0.552669 0.0804046 0.361572 0.221301 0.220676C0.362197 0.0797797 0.553293 0.000624897 0.752551 0.000624895C0.951808 0.000624893 1.1429 0.0797797 1.2838 0.220676L5.25193 4.19005L9.2213 0.220051C9.3622 0.0791546 9.55329 -3.31963e-09 9.75255 0C9.95181 3.31963e-09 10.1429 0.0791546 10.2838 0.220051C10.4247 0.360947 10.5039 0.552043 10.5039 0.751301C10.5039 0.950558 10.4247 1.14165 10.2838 1.28255L6.31443 5.25255L10.2826 9.22193Z"
private const val BridgeSheetCloseXBoldPath = "M11.5679 10.3747C11.7264 10.5332 11.8154 10.7482 11.8154 10.9723C11.8154 11.1965 11.7264 11.4115 11.5679 11.57C11.4094 11.7285 11.1944 11.8175 10.9702 11.8175C10.746 11.8175 10.5311 11.7285 10.3726 11.57L5.90842 7.10443L1.44287 11.5686C1.28436 11.7271 1.06938 11.8161 0.845214 11.8161C0.621049 11.8161 0.406066 11.7271 0.247557 11.5686C0.0890491 11.4101 3.34031e-09 11.1951 0 10.9709C-3.34031e-09 10.7468 0.0890492 10.5318 0.247557 10.3733L4.7131 5.90912L0.248963 1.44357C0.0904552 1.28506 0.00140628 1.07008 0.00140628 0.845917C0.00140628 0.621752 0.0904552 0.406769 0.248963 0.24826C0.407472 0.0897521 0.622455 0.000703009 0.84662 0.000703007C1.07078 0.000703005 1.28577 0.0897521 1.44428 0.24826L5.90842 4.71381L10.374 0.247557C10.5325 0.0890489 10.7475 -3.73458e-09 10.9716 0C11.1958 3.73458e-09 11.4108 0.0890489 11.5693 0.247557C11.7278 0.406065 11.8168 0.621049 11.8168 0.845213C11.8168 1.06938 11.7278 1.28436 11.5693 1.44287L7.10373 5.90912L11.5679 10.3747Z"

@Composable
private fun BridgeSheetCloseGlyph(data: String, view: Float, box: Float, color: Color, scale: Float) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(Modifier.size(bridgeDp(box, scale))) {
        val unit = size.width / box
        val inset = (box - view) / 2f
        translate(left = inset * unit, top = inset * unit) {
            scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero) {
                drawPath(path, color)
            }
        }
    }
}

/** D3 删除题卡、D4 移动题卡：标题居中，右上 36×36 浅灰圆 #F6F6F7 加叉 #111827。圆距右 20，相对弹层顶 17（内容 padding 16）。 */
@Composable
internal fun BridgeSheetHeaderCloseEnd(title: String, scale: Float, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(bridgeDp(36f, scale)).offset(y = bridgeDp(1f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(bridgeDp(40f, scale)))
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726)),
            fontSize = bridgeSp(17f, scale),
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Box(
            Modifier
                .padding(end = bridgeDp(4f, scale))
                .size(bridgeDp(36f, scale))
                .clip(CircleShape)
                .background(Color(0xFFF6F6F7))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            BridgeSheetCloseGlyph(BridgeSheetCloseXSmallPath, 11f, 16f, Color(0xFF111827), scale)
        }
    }
}

/** D5 选择卡组：标题居中，右上 42×42 白圆、描边 #ECEDF0、叉 #111420。圆距右 16，相对弹层顶 9。 */
@Composable
internal fun BridgeSheetHeaderCloseEndCircle(title: String, scale: Float, insetFromEdge: Boolean, onClose: () -> Unit) {
    val endPad = if (insetFromEdge) 16f else 0f
    Box(Modifier.fillMaxWidth().height(bridgeDp(42f, scale))) {
        Text(
            title,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = bridgeDp(42f + endPad, scale)),
            color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726)),
            fontSize = bridgeSp(17f, scale),
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(y = bridgeDp(if (insetFromEdge) 9f else -7f, scale))
                .padding(end = bridgeDp(endPad, scale))
                .size(bridgeDp(42f, scale))
                .clip(CircleShape)
                .background(Color.White)
                .border(bridgeDp(1f, scale), Color(0xFFECEDF0), CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            BridgeSheetCloseGlyph(BridgeSheetCloseXBoldPath, 12f, 18f, Color(0xFF111420), scale)
        }
    }
}

/** D4 底部「移动」文字左侧的 22×22 白色移动图标，路径与菜单 card-move 相同。 */
@Composable
internal fun BridgeMoveButtonGlyph(scale: Float) {
    BridgeCardMenuGlyph("card-move", scale, tint = Color.White)
}
