package cn.com.qlutch.app.shell

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.phosphorOutline
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.PublicSheetSpec
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import cn.com.qlutch.app.ui.bridgeCardShadow
import cn.com.qlutch.app.ui.designDp
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.ui.publicSheetScreenCapHeight
import cn.com.qlutch.app.ui.showCapsule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// MARK: - 数据模型（E10 分享模块演示数据）

internal data class SharePerson(val id: String, val name: String, val subtitle: String = "")

internal object ShareDemoData {
    val inviteContacts = listOf(
        SharePerson("inv-zhou", "周晚晚", "7 位共同好友"),
        SharePerson("inv-chen1", "陈一舟", "7 位共同好友"),
        SharePerson("inv-su", "苏小北", "6 位共同好友"),
        SharePerson("inv-azhe", "阿哲", "5 位共同好友"),
        SharePerson("inv-chenq", "陈青", "5 位共同好友"),
    )
    val schoolPeople = listOf(
        SharePerson("sch-lin", "林小夏", "十年级（15–16 岁）"),
        SharePerson("sch-azhe", "阿哲", "十年级（15–16 岁）"),
        SharePerson("sch-chenq", "陈青", "十年级（15–16 岁）"),
    )
    const val schoolMoreCount = 46
    const val contactMoreCount = 46
    val groups = listOf(SharePerson("grp-math", "数学"))
    val packContacts = listOf(SharePerson("pc-lin", "林小夏"), SharePerson("pc-azhe", "阿哲"))
    val following = listOf(SharePerson("fo-chenq", "陈青"))
}

internal data class SharePackRequest(val title: String, val sheets: String, val packId: String = "", val packIds: List<String> = emptyList(), val materialsClose: Boolean = false)

// MARK: - 全局分享流程（任意页面上方可弹出）

internal object ShareFlowCenter {
    var inviteOpen by mutableStateOf(false)
    var findOpen by mutableStateOf(false)
    var packShare by mutableStateOf<SharePackRequest?>(null)
    var accessToken: String = ""
    var hasSchool: Boolean = true

    fun openInvite() { inviteOpen = true }
    fun openFind() { findOpen = true }
    fun openPackShare(request: SharePackRequest) { packShare = request }
}

@Composable
internal fun ShareFlowHost() {
    val token = ShareFlowCenter.accessToken
    if (ShareFlowCenter.inviteOpen) {
        InviteFriendsSheet(token) { ShareFlowCenter.inviteOpen = false }
    }
    if (ShareFlowCenter.findOpen) {
        FindFriendsPage(token, ShareFlowCenter.hasSchool) { ShareFlowCenter.findOpen = false }
    }
    ShareFlowCenter.packShare?.let { request ->
        SharePackSheet(request) { ShareFlowCenter.packShare = null }
    }
}

// MARK: - 公共组件

internal enum class ShareActionKind(val label: String) {
    CopyLink("复制链接"),
    Qr("显示二维码"),
    Sms("短信"),
    ShareTo("分享到"),
}

@Composable
private fun ShareGlyph(kind: ShareActionKind, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val sw = 1.9f * u
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, p(x1, y1), p(x2, y2), strokeWidth = sw, cap = StrokeCap.Round)
        }
        when (kind) {
            ShareActionKind.CopyLink -> {
                rotate(-45f) {
                    drawRoundRect(tint, topLeft = p(4f, 8f), size = Size(9f * u, 5.6f * u), cornerRadius = CornerRadius(2.8f * u), style = stroke)
                    drawRoundRect(tint, topLeft = p(11f, 10.4f), size = Size(9f * u, 5.6f * u), cornerRadius = CornerRadius(2.8f * u), style = stroke)
                }
            }
            ShareActionKind.Qr -> {
                fun finder(x: Float, y: Float) {
                    drawRoundRect(tint, topLeft = p(x, y), size = Size(7f * u, 7f * u), cornerRadius = CornerRadius(1.6f * u), style = stroke)
                    drawRoundRect(tint, topLeft = p(x + 2.2f, y + 2.2f), size = Size(2.6f * u, 2.6f * u), cornerRadius = CornerRadius(0.6f * u))
                }
                finder(3f, 3f)
                finder(14f, 3f)
                finder(3f, 14f)
                drawRect(tint, topLeft = p(14f, 14f), size = Size(3f * u, 3f * u))
                drawRect(tint, topLeft = p(18.4f, 16f), size = Size(2.6f * u, 2.6f * u))
                drawRect(tint, topLeft = p(14.8f, 18.4f), size = Size(2.6f * u, 2.6f * u))
                drawRect(tint, topLeft = p(10.8f, 10.8f), size = Size(2.4f * u, 2.4f * u))
            }
            ShareActionKind.Sms -> {
                drawRoundRect(tint, topLeft = p(3f, 4.5f), size = Size(18f * u, 13.5f * u), cornerRadius = CornerRadius(4f * u), style = stroke)
                val tail = Path().apply {
                    moveTo(7f * u, 18f * u)
                    lineTo(6f * u, 21.5f * u)
                    lineTo(11f * u, 18f * u)
                }
                drawPath(tail, tint, style = stroke)
                drawCircle(tint, radius = 1.05f * u, center = p(8.2f, 11.2f))
                drawCircle(tint, radius = 1.05f * u, center = p(12f, 11.2f))
                drawCircle(tint, radius = 1.05f * u, center = p(15.8f, 11.2f))
            }
            ShareActionKind.ShareTo -> {
                val box = Path().apply {
                    moveTo(8f * u, 4.2f * u)
                    lineTo(5f * u, 4.2f * u)
                    lineTo(5f * u, 19.8f * u)
                    lineTo(19f * u, 19.8f * u)
                    lineTo(19f * u, 4.2f * u)
                    lineTo(16f * u, 4.2f * u)
                }
                drawPath(box, tint, style = stroke)
                line(12f, 15.2f, 12f, 4f)
                line(8.2f, 7.6f, 12f, 4f)
                line(15.8f, 7.6f, 12f, 4f)
            }
        }
    }
}

/// E10 四圆入口：复制链接 / 显示二维码 / 短信（绿高亮）/ 分享到。三个场景复用。
@Composable
internal fun ShareActionRow(scale: Float = 1f, onTap: (ShareActionKind) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().height(d(112f)), verticalAlignment = Alignment.Top) {
        ShareActionKind.entries.forEach { kind ->
            val highlighted = kind == ShareActionKind.Sms
            Column(
                Modifier.weight(1f).then(rememberQuietClick { onTap(kind) }),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                    Box(
                        Modifier
                            .size(d(56f))
                            .clip(CircleShape)
                            .background(if (highlighted) ShellTone.mintLine else cn.com.qlutch.app.ui.qlutchSurface(ShellTone.chip)),
                        contentAlignment = Alignment.Center,
                    ) {
                        ShareIconMark(
                            when (kind) {
                                ShareActionKind.CopyLink -> ShareIconGlyph.CopyLink
                                ShareActionKind.Qr -> ShareIconGlyph.Qr
                                ShareActionKind.Sms -> ShareIconGlyph.Sms
                                ShareActionKind.ShareTo -> ShareIconGlyph.ShareTo
                            },
                            if (highlighted) Color.White else ShellTone.ink,
                            scale,
                        )
                    }
                Spacer(Modifier.height(d(8f)))
                Text(
                    kind.label,
                    color = ShellTone.muted,
                    fontFamily = shellRegular,
                    fontSize = (11f * scale).sp,
                    maxLines = 1,
                )
            }
        }
    }
}

internal object ShareQr {
    fun bitmap(payload: String): androidx.compose.ui.graphics.ImageBitmap? {
        if (payload.isEmpty()) return null
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8")
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 512, 512, hints)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    pixels[y * w + x] = if (matrix[x, y]) 0xFF20244A.toInt() else 0xFFFFFFFF.toInt()
                }
            }
            Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
}

/// 二维码大卡：白卡 + 阴影 + 200 二维码。
@Composable
internal fun QrCard(payload: String, scale: Float = 1f) {
    val d = { px: Float -> designDp(px, scale) }
    val bitmap = remember(payload) { ShareQr.bitmap(payload) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(d(236f))
            .shadow(d(8f), RoundedCornerShape(d(20f)))
            .clip(RoundedCornerShape(d(20f)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1f), ShellTone.line, RoundedCornerShape(d(20f))),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.size(d(200f)),
                contentScale = ContentScale.Fit,
            )
        } else {
            Text("空", color = ShellTone.muted, fontFamily = shellRegular, fontSize = (14f * scale).sp)
        }
    }
}

/// 稿件里的下拉箭头：10×6 chevron，描边 1.5 圆端点，ink。
@Composable
internal fun ShareChevronDown(scale: Float = 1f) {
    Canvas(Modifier.size(designDp(18f, scale))) {
        val u = size.width / 18f
        fun pt(x: Float, y: Float) = Offset((4.13f + x * 0.975f) * u, (6.38f + y * 0.9383f) * u)
        val path = Path().apply {
            moveTo(pt(0.75f, 0.75f).x, pt(0.75f, 0.75f).y)
            lineTo(pt(4.875f, 4.875f).x, pt(4.875f, 4.875f).y)
            lineTo(pt(9f, 0.75f).x, pt(9f, 0.75f).y)
        }
        drawPath(path, ShellTone.ink, style = Stroke(width = 1.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/// 稿件导出的四圆入口线性图标：按 svg 原始路径分段绘制（复制链接 3 段 / 二维码 4 段 / 短信 1 段 / 分享到 3 段）。
internal enum class ShareIconGlyph { CopyLink, Qr, Sms, ShareTo }

internal class ShareIconPiece(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val viewW: Float,
    val viewH: Float,
    val d: String,
)

internal fun shareIconPieces(glyph: ShareIconGlyph): List<ShareIconPiece> {
    val finder = "M2.25 0.75L8.55 0.75C9.37843 0.75 10.05 1.42157 10.05 2.25L10.05 8.55C10.05 9.37843 9.37843 10.05 8.55 10.05L2.25 10.05C1.42157 10.05 0.75 9.37843 0.75 8.55L0.75 2.25C0.75 1.42157 1.42157 0.75 2.25 0.75Z"
    return when (glyph) {
        ShareIconGlyph.CopyLink -> listOf(
            ShareIconPiece(17.58f, 16.67f, 8.83f, 8.83f, 9f, 9f, "M0.75 8.08333L8.08333 0.75"),
            ShareIconPiece(10.27f, 19.78f, 14.86f, 14.86f, 15f, 15f, "M5.86462 0.75L2.93128 3.68333C2.29104 4.20025 1.76671 4.84607 1.39233 5.57884C1.01796 6.31162 0.801928 7.11495 0.758265 7.93666C0.714602 8.75836 0.844288 9.58007 1.1389 10.3484C1.43351 11.1167 1.88645 11.8145 2.46831 12.3963C3.05016 12.9782 3.74791 13.4311 4.51623 13.7257C5.28455 14.0203 6.10625 14.15 6.92796 14.1064C7.74967 14.0627 8.553 13.8467 9.28577 13.4723C10.0185 13.0979 10.6644 12.5736 11.1813 11.9333L14.1146 9"),
            ShareIconPiece(18.87f, 9.35f, 14.86f, 14.86f, 15f, 15f, "M9 14.1146L11.9333 11.1813C12.5736 10.6644 13.0979 10.0185 13.4723 9.28577C13.8467 8.553 14.0627 7.74967 14.1064 6.92796C14.15 6.10625 14.0203 5.28455 13.7257 4.51623C13.4311 3.74791 12.9782 3.05016 12.3963 2.46831C11.8145 1.88645 11.1167 1.43351 10.3484 1.1389C9.58007 0.844288 8.75836 0.714602 7.93666 0.758265C7.11495 0.801928 6.31162 1.01796 5.57884 1.39233C4.84607 1.76671 4.20025 2.29104 3.68333 2.93128L0.75 5.86462"),
        )
        ShareIconGlyph.Qr -> listOf(
            ShareIconPiece(5.25f, 5.25f, 10.8f, 10.8f, 11f, 11f, finder),
            ShareIconPiece(19.95f, 5.25f, 10.8f, 10.8f, 11f, 11f, finder),
            ShareIconPiece(5.25f, 19.95f, 10.8f, 10.8f, 11f, 11f, finder),
            ShareIconPiece(20.25f, 20.25f, 10.5f, 10.5f, 11f, 11f, "M0.75 0.75L4.05 0.75L4.05 4.05L0.75 4.05L0.75 0.75ZM6.45 0.75L9.75 0.75L9.75 5.55L6.45 5.55L6.45 0.75ZM0.75 6.45L5.55 6.45L5.55 9.75L0.75 9.75L0.75 6.45ZM7.95 7.95L9.75 7.95L9.75 9.75L7.95 9.75L7.95 7.95Z"),
        )
        ShareIconGlyph.Sms -> listOf(
            ShareIconPiece(5.25f, 9f, 26.7f, 22.05f, 27f, 23f, "M2.25 0.750003L23.25 0.750003C23.6046 0.750003 23.9557 0.819841 24.2832 0.955528C24.6108 1.09122 24.9085 1.2901 25.1592 1.54081C25.4099 1.79153 25.6088 2.08918 25.7445 2.41676C25.8802 2.74434 25.95 3.09543 25.95 3.45L25.95 14.25C25.95 14.6046 25.8802 14.9557 25.7445 15.2832C25.6088 15.6108 25.4099 15.9085 25.1592 16.1592C24.9085 16.4099 24.6108 16.6088 24.2832 16.7445C23.9557 16.8802 23.6046 16.95 23.25 16.95L7.5 16.95L0.75 21.3L0.75 3.3C0.788379 2.61023 1.0897 1.96141 1.59195 1.48706C2.0942 1.01272 2.75916 0.748936 3.45 0.750003L2.25 0.750003Z"),
        )
        ShareIconGlyph.ShareTo -> listOf(
            // 路径只用 M/L/C/Z（phosphorOutline 不支持 V/H）。
            ShareIconPiece(19.25f, 7.58f, 1.5f, 17.33f, 2f, 18f, "M0.75 16.5833L0.75 0.75"),
            ShareIconPiece(12.92f, 6.75f, 14.17f, 7.67f, 15f, 8f, "M0.75 6.91667L7.08333 0.75L13.4167 6.91667"),
            ShareIconPiece(9.25f, 21.25f, 21.5f, 11.17f, 22f, 12f, "M0.75 0.75L0.75 7.91667C0.75 8.57971 1.01339 9.21559 1.48223 9.68443C1.95107 10.1533 2.58696 10.4167 3.25 10.4167L18.25 10.4167C18.913 10.4167 19.5489 10.1533 20.0178 9.68443C20.4866 9.21559 20.75 8.57971 20.75 7.91667L20.75 0.75"),
        )
    }
}

/// 稿件线性图标绘制：以「复制链接」字形外接框为统一基准，四个图标等比缩放后都居中于 44 盒的 (22, 22)，
/// 保证四圆入口的图标视觉尺寸一致且水平/垂直居中。
@Composable
internal fun ShareIconMark(glyph: ShareIconGlyph, tint: Color = ShellTone.ink, scale: Float = 1f) {
    Canvas(Modifier.size(designDp(44f, scale))) {
        val s = size.width / 44f
        val pieces = shareIconPieces(glyph)
        val ref = shareIconPieces(ShareIconGlyph.CopyLink)
        val refW = ref.maxOf { it.left + it.width } - ref.minOf { it.left }
        val refH = ref.maxOf { it.top + it.height } - ref.minOf { it.top }
        val minX = pieces.minOf { it.left }
        val minY = pieces.minOf { it.top }
        val maxX = pieces.maxOf { it.left + it.width }
        val maxY = pieces.maxOf { it.top + it.height }
        val k = minOf(refW / (maxX - minX), refH / (maxY - minY))
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        pieces.forEach { piece ->
            val sx = piece.width / piece.viewW * s * k
            val sy = piece.height / piece.viewH * s * k
            val path = phosphorOutline(piece.d, sx, sy)
            val left = (22f + (piece.left - cx) * k) * s
            val top = (22f + (piece.top - cy) * k) * s
            withTransform({ translate(left, top) }) {
                drawPath(path, tint, style = Stroke(width = 1.5f * (sx + sy) / 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/// 知识包卡（稿内层）：76 高圆角 16，绿条 10px 通高贴左，标题 17 Bold，张数 14 muted。
@Composable
internal fun PackShareCard(title: String, sheets: String, scale: Float = 1f) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(76f))
            .clip(RoundedCornerShape(d(16f)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1f), ShellTone.line, RoundedCornerShape(d(16f))),
    ) {
        Box(Modifier.width(d(10f)).fillMaxHeight().background(Color(0xFFA3E636)))
        Column(
            Modifier.fillMaxHeight().padding(start = d(14f), end = d(16f)),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                title,
                color = ShellTone.ink,
                fontFamily = shellBold,
                fontSize = (17f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(d(4f)))
            Text(
                sheets,
                color = ShellTone.muted,
                fontFamily = shellRegular,
                fontSize = (14f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/// 知识包面板（稿外层）：圆角 24 白卡 + 投影，内含知识包卡与「允许对方编辑」开关行。
@Composable
internal fun PackSharePanel(
    title: String,
    sheets: String,
    allowEdit: Boolean,
    onAllow: (Boolean) -> Unit,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val panelShape = RoundedCornerShape(d(24f))
    Column(
        Modifier
            .fillMaxWidth()
            .bridgeCardShadow(panelShape, scale)
            .clip(panelShape)
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1f), ShellTone.line, panelShape)
            .padding(d(12f)),
        verticalArrangement = Arrangement.spacedBy(d(10f)),
    ) {
        PackShareCard(title, sheets, scale)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = d(4f), vertical = d(8f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "允许对方编辑",
                color = ShellTone.ink,
                fontFamily = shellRegular,
                fontSize = (16f * scale).sp,
                modifier = Modifier.weight(1f),
            )
            ShellToggle(allowEdit, onAllow)
        }
    }
}

/// 分享模块统一人物行：头像 44 + 名称 16 + 副标题 13 + 34h 胶囊按钮（高34 圆角17 左右18 14 Bold）。
@Composable
internal fun SharePersonRow(
    person: SharePerson,
    cta: String,
    scale: Float = 1f,
    done: Boolean = false,
    onCta: () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = d(10f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(d(44f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.chip)),
            contentAlignment = Alignment.Center,
        ) {
            Text(person.name.take(1), color = ShellTone.ink, fontFamily = shellBold, fontSize = (16f * scale).sp)
        }
        Spacer(Modifier.width(d(12f)))
        Column(Modifier.weight(1f)) {
            Text(
                person.name,
                color = ShellTone.ink,
                fontFamily = shellBold,
                fontSize = (16f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (person.subtitle.isNotEmpty()) {
                Text(
                    person.subtitle,
                    color = ShellTone.muted,
                    fontFamily = shellRegular,
                    fontSize = (13f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(d(8f)))
        val pill = RoundedCornerShape(d(17f))
        Box(
            Modifier
                .height(d(34f))
                .clip(pill)
                .background(cn.com.qlutch.app.ui.qlutchSurface())
                .border(d(1.5f), ShellTone.line, pill)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !done,
                ) { onCta() }
                .padding(horizontal = d(18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                cta,
                color = if (done) ShellTone.muted else ShellTone.ink,
                fontFamily = shellBold,
                fontSize = (14f * scale).sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun ShareEmptyLabel(scale: Float = 1f) {
    Text(
        "空",
        color = ShellTone.muted,
        fontFamily = shellRegular,
        fontSize = (14f * scale).sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = designDp(36f, scale)),
    )
}

/// 分享到… 贴底面板（「无法使用直接分享功能」自绘面板）。
@Composable
internal fun ShareToSheet(urlString: String, scale: Float = 1f, onDismiss: () -> Unit, onPlaceholder: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    val clipboard = LocalClipboardManager.current
    PublicSheet(onDismiss = onDismiss, onClose = null, title = null) {
        Column(Modifier.fillMaxWidth().padding(top = d(4f)), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                urlString,
                color = ShellTone.ink,
                fontFamily = shellRegular,
                fontSize = (14f * scale).sp,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(d(12f)))
            Box(
                Modifier
                    .height(d(34f))
                    .clip(RoundedCornerShape(d(17f)))
                    .background(cn.com.qlutch.app.ui.qlutchSurface())
                    .border(d(1.5f), ShellTone.line, RoundedCornerShape(d(17f)))
                    .then(rememberQuietClick {
                        clipboard.setText(AnnotatedString(urlString))
                        TopToastCenter.show("已复制", TopToastKind.Success)
                    })
                    .padding(horizontal = d(16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("复制", color = ShellTone.ink, fontFamily = shellBold, fontSize = (14f * scale).sp)
            }
            Spacer(Modifier.height(d(12f)))
            Text("无法使用直接分享功能", color = ShellTone.muted, fontFamily = shellRegular, fontSize = (13f * scale).sp)
            Spacer(Modifier.height(d(12f)))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                val channels = listOf(
                    Triple("微信", "发送给朋友", true),
                    Triple("微信", "添加到微信…", true),
                    Triple("信息", "", false),
                    Triple("其他", "", false),
                )
                channels.forEachIndexed { index, (title, sub, green) ->
                    Column(
                        Modifier.weight(1f).then(rememberQuietClick(onPlaceholder)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(d(56f)).clip(RoundedCornerShape(d(14f)))
                                .background(if (green) ShellTone.mintLine else cn.com.qlutch.app.ui.qlutchSurface(ShellTone.chip)),
                            contentAlignment = Alignment.Center,
                        ) {
                            ShareGlyph(
                                if (index <= 2) ShareActionKind.Sms else ShareActionKind.ShareTo,
                                if (green) Color.White else ShellTone.ink,
                                Modifier.size(d(24f)),
                            )
                        }
                        Spacer(Modifier.height(d(8f)))
                        Text(title, color = ShellTone.ink, fontFamily = shellRegular, fontSize = (11f * scale).sp)
                        if (sub.isNotEmpty()) {
                            Text(
                                sub,
                                color = ShellTone.ink,
                                fontFamily = shellRegular,
                                fontSize = (11f * scale).sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 链接工具

private object ShareLink {
    const val FALLBACK = "https://share.qlutch.app/s/demo?s=o"
}

/** 分享模块三弹层统一固定高度（80% 屏高），内容在弹层滚动窗内滚动。 */
@Composable
private fun shareSheetCap(): androidx.compose.ui.unit.Dp {
    val heightDp = LocalConfiguration.current.screenHeightDp.toFloat().coerceAtLeast(1f)
    return publicSheetScreenCapHeight(heightDp).dp
}

@Composable
private fun shareSheetScale(): Float =
    publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f))

// MARK: - 场景 1：邀请好友（全局半弹框）

@Composable
internal fun InviteFriendsSheet(accessToken: String, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var invited by remember { mutableStateOf(setOf<String>()) }
    var qrPayload by remember { mutableStateOf<String?>(null) }
    var shareUrl by remember { mutableStateOf(ShareLink.FALLBACK) }
    var shareToOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val remote = remember { ShellRemote() }
    val scale = shareSheetScale()
    val sheetCap = shareSheetCap()

    fun fetchLink(onOk: (String, String) -> Unit) {
        if (accessToken.isEmpty()) {
            onOk(ShareLink.FALLBACK, ShareLink.FALLBACK)
            return
        }
        scope.launch {
            val load = withContext(Dispatchers.IO) { remote.inviteLink(accessToken) }
            val link = load.value
            if (load.ok && link != null) {
                onOk(link.url, link.qr_payload)
            } else if (load.message.isNotEmpty()) {
                showCapsule(load.message)
            }
        }
    }

    fun handle(kind: ShareActionKind) {
        when (kind) {
            ShareActionKind.CopyLink -> fetchLink { url, _ ->
                clipboard.setText(AnnotatedString(url))
                TopToastCenter.show("已复制链接", TopToastKind.Success)
            }
            ShareActionKind.Qr -> fetchLink { _, qr ->
                qrPayload = if (qrPayload == qr) null else qr
            }
            ShareActionKind.Sms -> fetchLink { url, _ ->
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", url),
                    )
                }
            }
            ShareActionKind.ShareTo -> fetchLink { url, _ ->
                shareUrl = url
                shareToOpen = true
            }
        }
    }

    val people = ShareDemoData.inviteContacts.filter {
        query.isEmpty() || it.name.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true)
    }

    Box(Modifier.fillMaxSize()) {
        PublicSheet(
            onDismiss = onClose,
            onClose = onClose,
            minHeight = sheetCap,
            heightCap = sheetCap,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("邀请好友", color = ShellTone.ink, fontFamily = shellBold, fontSize = (16f * scale).sp)
                    Text(
                        "每邀请一位好友加入 Qlutch，可得 1,000 金币",
                        color = ShellTone.muted,
                        fontFamily = shellRegular,
                        fontSize = (12f * scale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        // 单行兜底：两侧各留 44dp，避免极端宽度下与右上角关闭按钮重叠。
                        modifier = Modifier.fillMaxWidth().padding(horizontal = designDp(44f, scale)),
                    )
                }
            },
        ) {
            Column(Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(designDp(16f, scale)))
                ShareActionRow(scale) { handle(it) }
                qrPayload?.let {
                    QrCard(it, scale)
                    Spacer(Modifier.height(designDp(4f, scale)))
                }
                Spacer(Modifier.height(designDp(4f, scale)))
                SearchCapsule(
                    text = query,
                    placeholder = "搜索好友",
                    onChange = { query = it },
                    onClear = { query = "" },
                    showClear = query.isNotEmpty(),
                    scale = scale,
                    widthPx = 350f,
                    submitState = true,
                )
                Spacer(Modifier.height(designDp(14f, scale)))
                Text("联系人", color = ShellTone.ink, fontFamily = shellBold, fontSize = (16f * scale).sp)
                Spacer(Modifier.height(designDp(2f, scale)))
                if (people.isEmpty()) {
                    ShareEmptyLabel(scale)
                } else {
                    people.forEach { person ->
                        val done = invited.contains(person.id)
                        SharePersonRow(person, if (done) "已邀请" else "邀请", scale, done) {
                            if (!invited.contains(person.id)) {
                                invited = invited + person.id
                                TopToastCenter.show("已邀请", TopToastKind.Success)
                            }
                        }
                    }
                }
            }
        }
        if (shareToOpen) {
            ShareToSheet(
                shareUrl,
                scale,
                onDismiss = { shareToOpen = false },
                onPlaceholder = { showCapsule(ShellCopy.pendingDev) },
            )
        }
    }
}

// MARK: - 场景 2：查找好友（半弹框）

@Composable
internal fun FindFriendsPage(accessToken: String, hasSchool: Boolean, onClose: () -> Unit) {
    val followScope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var qrPayload by remember { mutableStateOf<String?>(null) }
    var shareUrl by remember { mutableStateOf(ShareLink.FALLBACK) }
    var shareToOpen by remember { mutableStateOf(false) }
    var followed by remember { mutableStateOf(setOf<String>()) }
    var invited by remember { mutableStateOf(setOf<String>()) }
    var schoolExpanded by remember { mutableStateOf(false) }
    var contactExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val remote = remember { ShellRemote() }
    val scale = shareSheetScale()
    val sheetCap = shareSheetCap()

    fun fetchLink(onOk: (String, String) -> Unit) {
        if (accessToken.isEmpty()) {
            onOk(ShareLink.FALLBACK, ShareLink.FALLBACK)
            return
        }
        scope.launch {
            val load = withContext(Dispatchers.IO) { remote.inviteLink(accessToken) }
            val link = load.value
            if (load.ok && link != null) {
                onOk(link.url, link.qr_payload)
            } else if (load.message.isNotEmpty()) {
                showCapsule(load.message)
            }
        }
    }

    fun handle(kind: ShareActionKind) {
        when (kind) {
            ShareActionKind.CopyLink -> fetchLink { url, _ ->
                clipboard.setText(AnnotatedString(url))
                TopToastCenter.show("已复制链接", TopToastKind.Success)
            }
            ShareActionKind.Qr -> fetchLink { _, qr -> qrPayload = if (qrPayload == qr) null else qr }
            ShareActionKind.Sms -> fetchLink { url, _ ->
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", url),
                    )
                }
            }
            ShareActionKind.ShareTo -> fetchLink { url, _ ->
                shareUrl = url
                shareToOpen = true
            }
        }
    }

    val schoolShown = if (!hasSchool) emptyList() else {
        val base = if (schoolExpanded) ShareDemoData.schoolPeople else ShareDemoData.schoolPeople.take(1)
        if (query.isEmpty()) base else ShareDemoData.schoolPeople.filter { it.name.contains(query, ignoreCase = true) }
    }
    val contactsShown = run {
        val base = if (contactExpanded) ShareDemoData.inviteContacts else ShareDemoData.inviteContacts.take(2)
        if (query.isEmpty()) base
        else ShareDemoData.inviteContacts.filter {
            it.name.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true)
        }
    }

    val padX = designDp(PublicSheetSpec.PAD_X, scale)
    @Composable
    fun Padded(content: @Composable () -> Unit) {
        Box(Modifier.fillMaxWidth().padding(horizontal = padX)) { content() }
    }

    Box(Modifier.fillMaxSize()) {
        PublicSheet(
            onDismiss = onClose,
            onClose = onClose,
            minHeight = sheetCap,
            heightCap = sheetCap,
            horizontalPadding = 0.dp,
            title = {
                Text(
                    "查找好友",
                    color = ShellTone.ink,
                    fontFamily = shellBold,
                    fontSize = (16f * scale).sp,
                )
            },
        ) {
            Column(Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(designDp(16f, scale)))
                Padded { ShareActionRow(scale) { handle(it) } }
                qrPayload?.let { payload -> Padded { QrCard(payload, scale) } }
                Spacer(Modifier.height(designDp(8f, scale)))
                Padded {
                    SearchCapsule(
                        text = query,
                        placeholder = "查找好友",
                        onChange = { query = it },
                        onClear = { query = "" },
                        showClear = query.isNotEmpty(),
                        scale = scale,
                        widthPx = 350f,
                        submitState = true,
                    )
                }
                if (hasSchool && schoolShown.isNotEmpty()) {
                    SectionBar("来自学校", big = true, scale = scale)
                    schoolShown.forEach { person ->
                        val done = followed.contains(person.id)
                        Padded {
                            SharePersonRow(person, if (done) "已关注" else "关注", scale, done) {
                                if (!followed.contains(person.id)) {
                                    followScope.launch {
                                        val res = withContext(Dispatchers.IO) { ShopRemote.follow(accessToken, person.id) }
                                        if (res.ok) {
                                            followed = followed + person.id
                                            TopToastCenter.show("已关注", TopToastKind.Success)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (!schoolExpanded && query.isEmpty()) {
                        Padded {
                            ExpandPill("查看另外 ${ShareDemoData.schoolMoreCount} 人", scale) { schoolExpanded = true }
                        }
                    }
                }
                SectionBar("剩余邀请 3/3", big = false, scale = scale)
                contactsShown.forEach { person ->
                    val done = invited.contains(person.id)
                    Padded {
                        SharePersonRow(person, if (done) "已邀请" else "邀请", scale, done) {
                            if (!invited.contains(person.id)) {
                                invited = invited + person.id
                                TopToastCenter.show("已邀请", TopToastKind.Success)
                            }
                        }
                    }
                }
                if (contactsShown.isEmpty()) Padded { ShareEmptyLabel(scale) }
                if (!contactExpanded && query.isEmpty()) {
                    Padded {
                        ExpandPill("查看另外 ${ShareDemoData.contactMoreCount} 人", scale) { contactExpanded = true }
                    }
                }
            }
        }
        if (shareToOpen) {
            ShareToSheet(
                shareUrl,
                scale,
                onDismiss = { shareToOpen = false },
                onPlaceholder = { showCapsule(ShellCopy.pendingDev) },
            )
        }
    }
}

@Composable
private fun SectionBar(title: String, big: Boolean, scale: Float) {
    // 通栏灰底（查找好友页整页无横向内边距），文字仍对齐内容列（20 + 16）。
    Text(
        title,
        color = ShellTone.ink,
        fontFamily = shellBold,
        fontSize = ((if (big) 16f else 14f) * scale).sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = designDp(8f, scale))
            .background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF4F6FB)))
            .padding(
                start = designDp(PublicSheetSpec.PAD_X + 16f, scale),
                end = designDp(16f, scale),
                top = designDp(8f, scale),
                bottom = designDp(8f, scale),
            ),
    )
}

@Composable
private fun ExpandPill(title: String, scale: Float, onClick: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Box(
        Modifier.fillMaxWidth().padding(top = d(8f), bottom = d(12f)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .height(d(40f))
                .clip(RoundedCornerShape(d(22f)))
                .background(cn.com.qlutch.app.ui.qlutchSurface())
                .border(d(1f), ShellTone.line, RoundedCornerShape(d(22f)))
                .then(rememberQuietClick(onClick))
                .padding(horizontal = d(16f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(4f)),
        ) {
            Text(title, color = ShellTone.ink, fontFamily = shellRegular, fontSize = (14f * scale).sp)
            ShareChevronDown(scale)
        }
    }
}

// MARK: - 场景 3：分享知识包

@Composable
internal fun SharePackSheet(request: SharePackRequest, onClose: () -> Unit) {
    var allowEdit by remember { mutableStateOf(false) }
    val shareScope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var shared by remember { mutableStateOf(setOf<String>()) }
    val scale = shareSheetScale()
    val sheetCap = shareSheetCap()

    fun filter(rows: List<SharePerson>) =
        if (query.isEmpty()) rows else rows.filter { it.name.contains(query, ignoreCase = true) }

    val groups = filter(ShareDemoData.groups)
    val contacts = filter(ShareDemoData.packContacts)
    val following = filter(ShareDemoData.following)
    val empty = groups.isEmpty() && contacts.isEmpty() && following.isEmpty()

    PublicSheet(
        onDismiss = onClose,
        onClose = onClose,
        useMaterialsClose = request.materialsClose,
        minHeight = sheetCap,
        heightCap = sheetCap,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("分享知识包", color = ShellTone.ink, fontFamily = shellBold, fontSize = (16f * scale).sp)
                Text(
                    request.title,
                    color = ShellTone.muted,
                    fontFamily = shellRegular,
                    fontSize = (12f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    // 单行兜底：两侧各留 44dp，避免极端宽度下与右上角关闭按钮重叠。
                    modifier = Modifier.fillMaxWidth().padding(horizontal = designDp(44f, scale)),
                )
            }
        },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(designDp(16f, scale)))
            PackSharePanel(
                title = request.title,
                sheets = request.sheets,
                allowEdit = allowEdit,
                onAllow = { allowEdit = it },
                scale = scale,
            )
            Spacer(Modifier.height(designDp(16f, scale)))
            ShareActionRow(scale) { showCapsule(ShellCopy.pendingDev) }
            Spacer(Modifier.height(designDp(10f, scale)))
            SearchCapsule(
                text = query,
                placeholder = "搜索好友或学习组",
                onChange = { query = it },
                onClear = { query = "" },
                showClear = query.isNotEmpty(),
                scale = scale,
                widthPx = 350f,
                submitState = true,
            )
            Spacer(Modifier.height(designDp(6f, scale)))
            if (empty) {
                ShareEmptyLabel(scale)
            } else {
                @Composable fun section(title: String, rows: List<SharePerson>) {
                    if (rows.isEmpty()) return
                    Text(
                        title,
                        color = ShellTone.ink,
                        fontFamily = shellBold,
                        fontSize = (16f * scale).sp,
                        modifier = Modifier.padding(top = designDp(10f, scale), bottom = designDp(2f, scale)),
                    )
                    rows.forEach { row ->
                        val done = shared.contains(row.id)
                        SharePersonRow(row, if (done) "已分享" else "分享", scale, done) {
                            if (!shared.contains(row.id)) {
                                val ids = request.packIds
                                if (ids.isEmpty()) {
                                    shared = shared + row.id
                                    TopToastCenter.show("已分享", TopToastKind.Success)
                                } else {
                                    val permission = if (allowEdit) "edit" else "view"
                                    shareScope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            if (ids.size == 1) ShopRemote.shareOne(ShareFlowCenter.accessToken, ids.first(), permission, ShopRemote.freshKey())
                                            else ShopRemote.shareMany(ShareFlowCenter.accessToken, ids, permission, ShopRemote.freshKey())
                                        }
                                        if (res.ok) {
                                            shared = shared + row.id
                                            TopToastCenter.show("已分享", TopToastKind.Success)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                section("学习组", groups)
                section("联系人", contacts)
                section("已关注", following)
            }
        }
    }
}
