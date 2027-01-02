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
        if (icon != null) {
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
                if (row.second != null) BridgeImage(row.second!!, Modifier.size(bridgeDp(22f, scale)))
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
