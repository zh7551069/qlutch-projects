package dev.qlutch.app.shell

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.R
import dev.qlutch.app.home.HomeDockMetrics

internal object ShellTone {
    val page = Color(0xFFF6F8FF)
    val ink = Color(0xFF20244A)
    val muted = Color(0xFF5B6185)
    val line = Color(0xFFE4E8F5)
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
}

internal val shellRegular = FontFamily(Font(R.font.noto_sans_sc_regular))
internal val shellSemi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))
internal val shellBold = FontFamily(Font(R.font.noto_sans_sc_extrabold, FontWeight.ExtraBold))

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
    Box(
        Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(ShellTone.button)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(message, color = ShellTone.white, fontFamily = shellSemi, fontSize = 14.sp)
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
internal fun ShellPrimaryButton(label: String, onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(ShellTone.button),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = ShellTone.white, fontFamily = shellBold, fontSize = 17.sp)
    }
}

@Composable
internal fun ShellSecondaryButton(label: String, onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, RoundedCornerShape(26.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
    }
}

@Composable
internal fun ShellSearchField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onDone: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(22.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = TextStyle(color = ShellTone.ink, fontFamily = shellRegular, fontSize = 15.sp),
        cursorBrush = SolidColor(ShellTone.ink),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = if (onDone == null) ImeAction.Default else ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, shape)
            .padding(horizontal = 16.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 15.sp)
                }
                inner()
            }
        },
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
        else -> ShellTone.key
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
    Box(
        rememberQuietClick(onDismiss)
            .fillMaxSize()
            .background(ShellTone.dim),
    )
}

@Composable
internal fun ShellSheet(
    tall: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ShellScrim(onDismiss)
        val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        if (tall) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .clip(shape)
                    .background(ShellTone.white),
            ) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
                ) {
                    content()
                }
            }
        } else {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(ShellTone.white)
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun SheetTitle(title: String, onClose: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f), textAlign = if (onClose == null) TextAlign.Center else TextAlign.Start)
        if (onClose != null) {
            Box(
                rememberQuietClick(onClose).size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("×", color = ShellTone.ink, fontSize = 22.sp, fontFamily = shellRegular)
            }
        }
    }
}

@Composable
internal fun ShellActionMenu(rows: List<String>, onPick: (String) -> Unit) {
    Column(
        Modifier
            .width(210.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(ShellTone.white)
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
            .background(ShellTone.white)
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
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        Spacer(Modifier.width(4.dp))
        Text("▾", color = ShellTone.muted, fontSize = 12.sp)
    }
}

@Composable
internal fun LiveChip(label: String, art: String, onClick: () -> Unit) {
    Row(
        rememberQuietClick(onClick)
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, RoundedCornerShape(20.dp))
            .padding(start = 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ShellImage(art, Modifier.size(22.dp))
        Text(label, color = ShellTone.ink, fontFamily = shellBold, fontSize = 14.sp)
    }
}

/** Cooldown has no OpenAPI field. The chip stays, and the number stays empty. */
@Composable
internal fun CooldownChip() {
    Row(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShellImage(ShellArt.torch, Modifier.size(26.dp))
    }
}

@Composable
internal fun IconButton(mark: String, onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick)
            .size(40.dp)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(mark, color = ShellTone.ink, fontSize = 16.sp)
    }
}

@Composable
internal fun PageFab(onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick)
            .size(56.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(ShellTone.button),
        contentAlignment = Alignment.Center,
    ) {
        Text("+", color = ShellTone.white, fontSize = 28.sp, fontFamily = shellRegular)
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
