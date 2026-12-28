package cn.com.qlutch.app.shell

import android.graphics.BitmapFactory
import cn.com.qlutch.app.ui.showCapsule
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import cn.com.qlutch.app.home.HomeDockMetrics
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.ResourceChip
import cn.com.qlutch.app.ui.circleIconKindForMark
import cn.com.qlutch.app.ui.ResourceChipKind
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.ui.PublicScrim
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.splash.ReduceMotion
import cn.com.qlutch.app.ui.HeaderBackChevron

internal object ShellTone {
    // Light literals kept; getters follow DarkModeCenter.active (purchased && enabled).
    private val pageLight = Color(0xFFF6F8FF)
    private val inkLight = Color(0xFF20244A)
    private val mutedLight = Color(0xFF5B6185)
    private val lineLight = Color(0xFFE4E8F5)

    val page: Color
        get() = if (DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageLight
    val ink: Color
        get() = if (DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else inkLight
    val muted: Color
        get() = if (DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else mutedLight
    val line: Color
        get() = if (DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.border else lineLight
    val brand = Color(0xFF6C5CE7)
    val mint = Color(0xFFE4FAF5)
    val mintLine = Color(0xFF00BFA6)
    val button = Color(0xFF0F172A)
    val dim = Color(0x660F172A)
    val chip = Color(0xFFF4F6FB)
    val kbd = Color(0xFFD6D9E2)
    val key = Color(0xFFFFFFFF)
    val keyAlt = Color(0xFFC0C5D1)
    val classmate = Color(0xFF2B6CFF)
    val greenBar = Color(0xFF7ED957)
    val white = Color(0xFFFFFFFF)
}

internal object ShellArt {
    const val memory = "969677789c98b35ff1e6d3a726b7d7ab2522be39"
    const val tutor = "ba1309acf46ffd6886073a27b435909af18ead7d"
    const val practice = "53d3fe53fb959b0072dc7472ab5e57321bb5bc70"
    const val dino = "8e6b21326c66710e61b09cd697ed431b9e77f88d"
    const val avatarZhe = "8bf1ab56f590b4b157a5037c1c9ae2759e496410"
    const val torch = "73c9951962f3f4335ad03efce038de51a15cf233"
    // C 契约 · 开始学习流程 v0.1.0-C 新增：弹层D Learn 头部水晶插画。
    const val sproutIdle = "989d78ec4972a792ea7480dc9c50148a32816eac"
    const val sproutActive = "d3436bc9282098d3c0663b631d8d8f568b91624a"
    const val halo = "fedc8924d7216f96f5c9dbf5773fa6c12678c624"
    // t737 复习蓝循环图标，透明底。继续学习弹层「间隔重复」卡左侧，槽位 56。
    const val review = "review-icon-blue-cycle-t737-transparent-1024"
}

internal object ShellCopy {
    const val pending = "功能待开放"
    const val notStarted = "功能待开始"
    const val memory = "记忆模式"
    const val memorySub = "主动回忆，巩固记忆"
    const val tutor = "AI私教"
    const val tutorSub = "一步一步讲解"
    const val live = "Qlutch Live"
    const val liveSub = "和好友一起对战"
    const val moreModes = "更多学习方式"
    const val practice = "练习模式"
    const val practiceSub = "再答 N 题即可解锁"
    const val start = "开始学习"
    const val friendsTitle = "组团学习"
    const val onlinePk = "线上PK"
    const val packTitle = "知识包"
    const val mineTab = "我的知识包"
    const val publicTab = "公共知识包"
    const val cardCreate = "知识卡"
    const val cardCreateSub = "创建知识卡"
    const val noteCreate = "笔记"
    const val noteCreateSub = "创建自由笔记"
    const val packCreate = "知识包"
    const val packCreateSub = "创建新知识包"
    const val schoolTitle = "你在哪里上学？"
    const val schoolSearch = "搜索你的大学"
    const val classmatesSuffix = "位同学"
    // C 契约 · 开始学习流程 v0.1.0-C 新增文案。
    const val pendingDev = "功能待开发"
    const val pickPack = "选择知识包"
    const val searchPack = "搜索知识包"
    const val continueLearn = "继续学习"
    const val nextUp = "接下来"
    const val spacedRepeat = "间隔重复"
    const val dueReviews = "待复习"
    const val allCards = "全部卡片"
    const val learnTitle = "Learn"

    fun cardLine(count: Int): String = LearnFlowLogic.cardLine(count)
}

internal val shellRegular = FontFamily(Font(R.font.noto_sans_sc_regular))
// 2026-12-15 全局字重降一档：标题 800→600、次级 600→500（正文 400 不变），字体文件保留便于回退。
internal val shellSemi = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))
internal val shellBold = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

@Composable
internal fun rememberQuietClick(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return Modifier.clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
internal fun ShellImage(name: String, modifier: Modifier = Modifier, crop: Boolean = false) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        val candidates = listOf("shell/$name.png", "home/$name.png")
        candidates.firstNotNullOfOrNull { path ->
            runCatching {
                context.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = if (crop) ContentScale.Crop else ContentScale.Fit,
        )
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(ShellTone.line))
    }
}

@Composable
internal fun PendingToast(message: String = ShellCopy.pending) {
    LaunchedEffect(message) {
        showCapsule(message)
    }
}

@Composable
internal fun PendingSlot(bottomInset: Dp) {
    Box(
        Modifier
            .fillMaxSize()
            .background(ShellTone.page)
            .padding(bottom = HomeDockMetrics.footerHeight() + bottomInset),
        contentAlignment = Alignment.Center,
    ) {
        PendingToast()
    }
}

@Composable
internal fun ShellPrimaryButton(label: String, onClick: () -> Unit, icon: (@Composable () -> Unit)? = null) {
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    ActionButton(ActionButtonType.Primary, label, onClick, scale = scale, icon = icon)
}

@Composable
internal fun ShellSecondaryButton(label: String, onClick: () -> Unit) {
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    ActionButton(ActionButtonType.Secondary, label, onClick, scale = scale)
}

@Composable
internal fun ShellSearchField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onDone: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    submitState: Boolean = false,
    onSubmit: (() -> Unit)? = null,
) {
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    SearchCapsule(
        text = value,
        placeholder = placeholder,
        onChange = onValueChange,
        onClear = { onValueChange("") },
        showClear = value.isNotEmpty(),
        onDone = onDone,
        onDismiss = onDismiss,
        scale = scale,
        submitState = submitState,
        onSubmit = onSubmit ?: onDone,
    )
}

@Composable
internal fun ShellKeyboard(onInsert: (String) -> Unit, onDelete: () -> Unit, onDone: () -> Unit) {
    val rows = listOf(
        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
        listOf("Z", "X", "C", "V", "B", "N", "M"),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .background(ShellTone.kbd)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEachIndexed { index, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                if (index == 2) KeyCap("↑", alt = true) {}
                row.forEach { letter -> KeyCap(letter) { onInsert(letter.lowercase()) } }
                if (index == 2) KeyCap("⌫", alt = true, onClick = onDelete)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KeyCap("符号", alt = true, wide = true) {}
            KeyCap("中/英", alt = true, wide = true) {}
            Box(Modifier.weight(1f)) { KeyCap("空格", onClick = { onInsert(" ") }) }
            KeyCap("123", alt = true, wide = true) {}
            KeyCap("完成", done = true, wide = true, onClick = onDone)
        }
    }
}

@Composable
private fun KeyCap(
    label: String,
    alt: Boolean = false,
    done: Boolean = false,
    wide: Boolean = false,
    onClick: () -> Unit,
) {
    val fill = when {
        done -> ShellTone.brand
        alt -> ShellTone.keyAlt
        else -> if (DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else ShellTone.key
    }
    val color = if (done) ShellTone.white else ShellTone.ink
    Box(
        rememberQuietClick(onClick)
            .then(if (wide) Modifier else Modifier.width(32.dp))
            .height(42.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(fill)
            .padding(horizontal = if (wide) 10.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = color, fontFamily = shellSemi, fontSize = 14.sp)
    }
}

@Composable
internal fun ShellScrim(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val reduce = remember { ReduceMotion.isEnabled(context) }
    PublicScrim(onDismiss = onDismiss, reduceMotion = reduce)
}

@Composable
internal fun ShellSheet(
    tall: Boolean = false,
    onDismiss: () -> Unit,
    onClose: (() -> Unit)? = null,
    title: String? = null,
    titleSize: Float = 17f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val reduce = remember { ReduceMotion.isEnabled(context) }
    PublicSheet(
        onDismiss = onDismiss,
        reduceMotion = reduce,
        onClose = onClose,
        title = title?.let { label ->
            {
                Text(
                    label,
                    color = ShellTone.ink,
                    fontFamily = shellBold,
                    fontSize = titleSize.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = if (onClose == null) TextAlign.Center else TextAlign.Start,
                )
            }
        },
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
    if (tall) Unit
}

@Composable
internal fun ShellActionMenu(rows: List<String>, onPick: (String) -> Unit) {
    Column(
        Modifier
            .width(210.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
            .padding(vertical = 6.dp),
    ) {
        rows.forEach { label ->
            Row(
                rememberQuietClick { onPick(label) }
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(menuMark(label), color = ShellTone.muted, fontSize = 16.sp)
            }
        }
    }
}

private fun menuMark(label: String): String = when (label) {
    "编辑" -> "✎"
    "分享" -> "↗"
    "移动" -> "⇄"
    "复制" -> "⧉"
    "归档" -> "↓"
    "文件" -> "▤"
    "照片" -> "▣"
    "知识包" -> "▦"
    "公式" -> "∑"
    "生成题目" -> "✦"
    else -> "›"
}

@Composable
internal fun PlusMenu(rows: List<Pair<String, String>>, onPick: (String) -> Unit) {
    Column(
        Modifier
            .width(280.dp)
            .shadow(16.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
            .padding(vertical = 6.dp),
    ) {
        rows.forEach { (title, sub) ->
            Row(
                rememberQuietClick { onPick(title) }
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
                    if (sub.isNotEmpty()) {
                        Text(sub, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
                    }
                }
                Text("›", color = ShellTone.muted, fontSize = 18.sp)
            }
        }
    }
}

@Composable
internal fun FilterChip(label: String, onClick: () -> Unit) {
    Row(
        rememberQuietClick(onClick)
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
            .border(1.5.dp, ShellTone.line, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        Spacer(Modifier.width(4.dp))
        Text("▾", color = ShellTone.muted, fontSize = 12.sp)
    }
}

/** Live 资源芯片：与首页一致的默认图标（ResourceChipKind.Live = 摇杆），不再用 fabGamepad 覆盖。 */
@Composable
internal fun LiveChip(label: String, onClick: () -> Unit) {
    ResourceChip(
        kind = ResourceChipKind.Live,
        value = label,
        onClick = onClick,
    )
}

/** 连续学习芯片（知识包首页）：图标与首页一致（火焰/灰火焰），右侧显示数字（默认 0），数据走本地连胜记录。 */
@Composable
internal fun CooldownChip(streak: Int = 0) {
    ResourceChip(
        kind = if (streak > 0) ResourceChipKind.Streak else ResourceChipKind.StreakZero,
        value = streak.toString(),
        onClick = {},
    )
}

@Composable
internal fun IconButton(mark: String, onClick: () -> Unit) {
    if (mark == "‹") {
        CircleIconButton(onClick = onClick, showEdge = false) {
            HeaderBackChevron(Modifier.fillMaxSize())
        }
        return
    }
    val kind = circleIconKindForMark(mark)
    CircleIconButton(onClick = onClick) {
        if (kind == null) {
            Text(mark, color = ShellTone.ink, fontSize = 16.sp)
        } else {
            CircleIconMark(kind, Modifier.fillMaxSize())
        }
    }
}

/** 公共 FAB「+」尺寸（参考附件 4d1edb02 实测）：圆 Ø64，内部「+」可见 ink 24（占圆 37.5%）、笔画 2.8、圆头。 */
internal object PageFabSpec {
    const val DIAMETER = 64f
    const val PLUS_INK = 24f
    const val PLUS_STROKE = 2.8f
}

/**
 * 右下角「+」圆形按钮（Ø64）：原用 28sp 字体字符「+」，字形 ink 仅约 13.5（占圆 22%），比附件明显偏小；
 * 现按附件用两笔圆头线段绘制「+」：ink 24 × 笔画 2.8（居中，端点各含半个笔画 → 总长 = half*2 + stroke = 24）。
 */
@Composable
internal fun PageFab(onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick)
            .size(PageFabSpec.DIAMETER.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else ShellTone.button)
            .then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(2.dp, cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(PageFabSpec.PLUS_INK.dp)) {
            val stroke = PageFabSpec.PLUS_STROKE.dp.toPx()
            val half = (size.minDimension - stroke) / 2f
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawLine(ShellTone.white, Offset(cx - half, cy), Offset(cx + half, cy), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(ShellTone.white, Offset(cx, cy - half), Offset(cx, cy + half), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(text, color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
internal fun ChoiceRow(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = if (selected) ShellTone.brand else ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp, modifier = Modifier.weight(1f))
        if (selected) Text("●", color = ShellTone.brand, fontSize = 12.sp)
    }
}

@Composable
internal fun ShellToggle(on: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        rememberQuietClick { onChange(!on) }
            .width(46.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (on) ShellTone.mintLine else ShellTone.line)
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(ShellTone.white))
    }
}

internal data class SchoolRow(val name: String, val street: String?, val classmates: Int?, val mark: String, val tint: Color)

internal fun schoolRows(): List<SchoolRow> = listOf(
    SchoolRow("King George V School (KGV)", "Tin Kwong Road", 848, "K", Color(0xFF8B1E3F)),
    SchoolRow("South Island School", "Nam Fung Road", 654, "S", Color(0xFF1F7A4D)),
    SchoolRow("Kellett School (Kowloon Bay Campus)", "Lam Hing Street", 581, "K", Color(0xFF8C1D2C)),
    SchoolRow("The University of Hong Kong (HKU)", null, 542, "H", Color(0xFF1B4F9C)),
    SchoolRow("Island School", "Borrett Road", 533, "I", Color(0xFFE23B2F)),
    SchoolRow("YMCA of Hong Kong Christian College", "Chung Yat Street", null, "Y", Color(0xFF1A3F73)),
)

internal fun classmateLabel(count: Int?): String? = count?.let { "$it ${ShellCopy.classmatesSuffix}" }
