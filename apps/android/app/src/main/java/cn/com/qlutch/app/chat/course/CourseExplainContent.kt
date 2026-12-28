package cn.com.qlutch.app.chat.course

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.designDp
import cn.com.qlutch.app.ui.drawPhosphor

/** 章节讲解内容区公共组件：步骤标题 + 按 blocks 顺序出现的模块。追问不在此组件内。 */
internal object CourseExplainContentLogic {
    private val emptyTitleDefaults = mapOf(
        "cause" to "原因",
        "worked_example" to "例题",
        "comparison" to "对比",
        "misconception" to "常见错误",
        "case" to "案例",
        "objective" to "本步目标",
        "analogy" to "类比",
        "summary" to "小结",
    )

    fun displayTitle(type: String, title: String): String {
        if (title.isNotBlank()) return title
        return emptyTitleDefaults[type].orEmpty()
    }

    fun usesLegacyFallback(blocks: List<*>): Boolean = blocks.isEmpty()

    fun isKnownType(type: String): Boolean = when (type) {
        "knowledge_point", "case", "process",
        "objective", "definition", "cause", "worked_example",
        "comparison", "misconception", "analogy", "summary" -> true
        else -> false
    }

    /** 对比保持左右两列；有几项显示几项，不补空列。 */
    fun comparisonColumns(items: List<CourseLogic.StageItem>): List<CourseLogic.StageItem> = items

    /** 标题后的第一段或本步目标、知识要点段落之间为 14；卡片与上一块为 22。 */
    fun gapBefore(index: Int, type: String, hasTitle: Boolean): Float {
        val followsSomething = index > 0 || hasTitle
        if (!followsSomething) return 0f
        if (type == "knowledge_point" || type == "objective") return 14f
        if (!isKnownType(type)) return 14f
        return 22f
    }
}

private val ExplainInk = Color(0xFF0F172A)
private val ExplainMuted = Color(0xFF64748B)

@Composable
internal fun CourseExplainContent(
    stepTitle: String,
    blocks: List<CourseLogicExt.ExplainBlock>,
    legacyLead: String,
    legacyListTitle: String,
    legacyItems: List<CourseLogic.StageItem>,
    legacyClosing: String,
    scale: Float,
) {
    val d = { px: Float -> designDp(px, scale) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = d(20f)),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        if (stepTitle.isNotBlank()) {
            Text(
                stepTitle,
                color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
                fontSize = (26f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (36f * scale).sp,
                letterSpacing = (-0.2f * scale).sp,
                modifier = Modifier
                    .padding(top = d(24f))
                    .widthIn(max = d(350f)),
            )
        }
        if (CourseExplainContentLogic.usesLegacyFallback(blocks)) {
            Column(
                Modifier.padding(top = if (stepTitle.isNotBlank()) d(14f) else 0.dp),
                verticalArrangement = Arrangement.spacedBy(d(12f)),
            ) {
                LegacyExplainFallback(legacyLead, legacyListTitle, legacyItems, legacyClosing, scale)
            }
        } else {
            blocks.forEachIndexed { index, block ->
                val gap = CourseExplainContentLogic.gapBefore(index, block.type, stepTitle.isNotBlank())
                Column(Modifier.padding(top = d(gap))) {
                when (block.type) {
                    "knowledge_point" -> KnowledgePointBlock(block, scale)
                    "case" -> CaseBlock(block, scale)
                    "process" -> ProcessBlock(block, scale)
                    "objective" -> ObjectiveBlock(block, scale)
                    "definition" -> DefinitionBlock(block, scale)
                    "cause" -> TintedTextModule(
                        title = CourseExplainContentLogic.displayTitle("cause", block.title),
                        body = block.text,
                        accent = Color(0xFFC2410C),
                        background = Color(0xFFFFF7ED),
                        icon = PhosphorIcon.ArrowElbowDownRight,
                        scale = scale,
                    )
                    "worked_example" -> BorderedTextModule(
                        title = CourseExplainContentLogic.displayTitle("worked_example", block.title),
                        body = block.text,
                        accent = Color(0xFF1D4ED8),
                        border = Color(0xFF93C5FD),
                        icon = PhosphorIcon.PencilSimple,
                        scale = scale,
                    )
                    "comparison" -> ComparisonBlock(block, scale)
                    "misconception" -> TintedTextModule(
                        title = CourseExplainContentLogic.displayTitle("misconception", block.title),
                        body = block.text,
                        accent = Color(0xFFDC2626),
                        background = Color(0xFFFEF2F2),
                        icon = PhosphorIcon.WarningCircle,
                        scale = scale,
                    )
                    "analogy" -> TintedTextModule(
                        title = "类比",
                        body = block.text,
                        accent = Color(0xFFA16207),
                        background = Color(0xFFFFFBEB),
                        icon = PhosphorIcon.Quotes,
                        scale = scale,
                    )
                    "summary" -> TintedTextModule(
                        title = "小结",
                        body = block.text,
                        accent = Color(0xFF15803D),
                        background = Color(0xFFF0FDF4),
                        icon = PhosphorIcon.Checks,
                        scale = scale,
                    )
                    else -> UnknownBlock(block, scale)
                }
                }
            }
        }
    }
}

@Composable
private fun LegacyExplainFallback(
    lead: String,
    listTitle: String,
    items: List<CourseLogic.StageItem>,
    closing: String,
    scale: Float,
) {
    val d = { px: Float -> designDp(px, scale) }
    if (lead.isNotBlank()) {
        Text(lead, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (15f * scale).sp, lineHeight = (24f * scale).sp, modifier = Modifier.widthIn(max = d(350f)))
    }
    if (listTitle.isNotBlank()) {
        Text(listTitle, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (15f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(max = d(350f)))
    }
    items.forEach { item ->
        Column(Modifier.fillMaxWidth().widthIn(max = d(350f)).padding(vertical = d(4f))) {
            Text(item.title, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (15f * scale).sp, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)
            if (item.body.isNotBlank()) {
                Spacer(Modifier.height(d(4f)))
                Text(item.body, color = ExplainMuted, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
            }
        }
    }
    if (closing.isNotBlank()) {
        Text(closing, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (15f * scale).sp, lineHeight = (24f * scale).sp, modifier = Modifier.widthIn(max = d(350f)))
    }
}

@Composable
private fun KnowledgePointBlock(block: CourseLogicExt.ExplainBlock, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val text = block.text.ifBlank { block.title }
    if (text.isBlank()) return
    val annotated = buildAnnotatedString {
        if (block.underlines.isEmpty()) {
            append(text)
            return@buildAnnotatedString
        }
        var cursor = 0
        val frags = block.underlines.filter { it.isNotBlank() }
        while (cursor < text.length) {
            var nextAt = -1
            var nextFrag = ""
            for (frag in frags) {
                val at = text.indexOf(frag, cursor)
                if (at >= 0 && (nextAt < 0 || at < nextAt)) {
                    nextAt = at
                    nextFrag = frag
                }
            }
            if (nextAt < 0) {
                append(text.substring(cursor))
                break
            }
            if (nextAt > cursor) append(text.substring(cursor, nextAt))
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Bold)) {
                append(nextFrag)
            }
            cursor = nextAt + nextFrag.length
        }
    }
    Text(
        annotated,
        color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
        fontSize = (17f * scale).sp,
        fontWeight = FontWeight.Normal,
        lineHeight = (31f * scale).sp,
        modifier = Modifier.widthIn(max = d(350f)),
    )
}

@Composable
private fun CaseBlock(block: CourseLogicExt.ExplainBlock, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val caseBlue = Color(0xFF2563EB)
    val caseBg = Color(0xFFEFF6FF)
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = d(350f))
            .clip(RoundedCornerShape(d(22f)))
            .background(caseBg)
            .padding(start = d(18f), end = d(18f), top = d(18f), bottom = d(20f)),
        verticalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
            ModuleIconCircle(caseBlue, PhosphorIcon.BookOpen, scale)
            Text(
                CourseExplainContentLogic.displayTitle("case", block.title),
                color = caseBlue,
                fontSize = (19f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (28f * scale).sp,
            )
        }
        if (block.text.isNotBlank()) {
            Text(
                block.text,
                color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
                fontSize = (17f * scale).sp,
                fontWeight = FontWeight.Normal,
                lineHeight = (30f * scale).sp,
                modifier = Modifier.padding(start = d(40f)),
            )
        }
        block.items.forEach { item ->
            Column(Modifier.padding(start = d(40f))) {
                Text(item.title, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (17f * scale).sp, fontWeight = FontWeight.SemiBold)
                if (item.body.isNotBlank()) {
                    Text(item.body, color = ExplainMuted, fontSize = (15f * scale).sp, lineHeight = (24f * scale).sp)
                }
            }
        }
    }
}

@Composable
private fun ProcessBlock(block: CourseLogicExt.ExplainBlock, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val processPurple = Color(0xFF7C3AED)
    val processBg = Color(0xFFF5F3FF)
    val processLine = Color(0xFFDDD6FE)
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = d(350f))
            .clip(RoundedCornerShape(d(22f)))
            .background(processBg)
            .padding(start = d(18f), end = d(18f), top = d(18f), bottom = d(20f)),
        verticalArrangement = Arrangement.spacedBy(d(10f)),
    ) {
        if (block.title.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                ModuleIconCircle(processPurple, PhosphorIcon.ListNumbers, scale)
                Text(
                    block.title,
                    color = processPurple,
                    fontSize = (19f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = (28f * scale).sp,
                )
            }
        }
        if (block.text.isNotBlank()) {
            Text(block.text, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (17f * scale).sp, lineHeight = (29f * scale).sp)
        }
        block.items.forEachIndexed { idx, item ->
            val last = idx == block.items.lastIndex
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(14f))) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(d(28f))) {
                    Box(
                        Modifier.size(d(28f)).clip(CircleShape).background(processPurple),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text((idx + 1).toString(), color = Color.White, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
                    }
                    if (!last) {
                        Box(Modifier.width(d(2f)).height(d(36f)).background(processLine))
                    }
                }
                Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else d(14f))) {
                    Text(
                        item.title.ifBlank { item.body },
                        color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
                        fontSize = (17f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (29f * scale).sp,
                        textDecoration = TextDecoration.Underline,
                    )
                    if (item.title.isNotBlank() && item.body.isNotBlank()) {
                        Spacer(Modifier.height(d(2f)))
                        Text(item.body, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (17f * scale).sp, lineHeight = (29f * scale).sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ObjectiveBlock(block: CourseLogicExt.ExplainBlock, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val accent = Color(0xFF7C3AED)
    Column(Modifier.fillMaxWidth().widthIn(max = d(350f)), verticalArrangement = Arrangement.spacedBy(d(8f))) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
            ModuleIconCircle(accent, PhosphorIcon.Target, scale)
            Text("本步目标", color = accent, fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold, lineHeight = (24f * scale).sp)
        }
        val body = block.text.ifBlank { block.title }
        if (body.isNotBlank()) {
            Text(body, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (17f * scale).sp, lineHeight = (31f * scale).sp)
        }
    }
}

@Composable
private fun DefinitionBlock(block: CourseLogicExt.ExplainBlock, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val border = cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5))
    val iconBg = Color(0xFF334155)
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = d(350f))
            .clip(RoundedCornerShape(d(22f)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1.5f), border, RoundedCornerShape(d(22f)))
            .padding(start = d(18f), end = d(18f), top = d(16f), bottom = d(18f)),
        verticalArrangement = Arrangement.spacedBy(d(2f)),
    ) {
        Text(
            "定义",
            color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF64748B)),
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.Medium,
            lineHeight = (18f * scale).sp,
            modifier = Modifier.padding(start = d(40f)),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
            ModuleIconCircle(iconBg, PhosphorIcon.BookBookmark, scale)
            if (block.title.isNotBlank()) {
                Text(block.title, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (19f * scale).sp, fontWeight = FontWeight.Bold, lineHeight = (28f * scale).sp)
            }
        }
        if (block.text.isNotBlank()) {
            Text(
                block.text,
                color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
                fontSize = (17f * scale).sp,
                lineHeight = (30f * scale).sp,
                modifier = Modifier.padding(start = d(40f), top = d(6f)),
            )
        }
    }
}

@Composable
private fun TintedTextModule(
    title: String,
    body: String,
    accent: Color,
    background: Color,
    icon: PhosphorIcon,
    scale: Float,
) {
    val d = { px: Float -> designDp(px, scale) }
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = d(350f))
            .clip(RoundedCornerShape(d(22f)))
            .background(background)
            .padding(start = d(18f), end = d(18f), top = d(18f), bottom = d(20f)),
        verticalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
            ModuleIconCircle(accent, icon, scale)
            if (title.isNotBlank()) {
                Text(title, color = accent, fontSize = (19f * scale).sp, fontWeight = FontWeight.Bold, lineHeight = (28f * scale).sp)
            }
        }
        if (body.isNotBlank()) {
            Text(
                body,
                color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
                fontSize = (17f * scale).sp,
                lineHeight = (30f * scale).sp,
                modifier = Modifier.padding(start = d(40f)),
            )
        }
    }
}

@Composable
private fun BorderedTextModule(
    title: String,
    body: String,
    accent: Color,
    border: Color,
    icon: PhosphorIcon,
    scale: Float,
) {
    val d = { px: Float -> designDp(px, scale) }
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = d(350f))
            .clip(RoundedCornerShape(d(22f)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1.5f), border, RoundedCornerShape(d(22f)))
            .padding(start = d(18f), end = d(18f), top = d(18f), bottom = d(20f)),
        verticalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
            ModuleIconCircle(accent, icon, scale)
            if (title.isNotBlank()) {
                Text(title, color = accent, fontSize = (19f * scale).sp, fontWeight = FontWeight.Bold, lineHeight = (28f * scale).sp)
            }
        }
        if (body.isNotBlank()) {
            Text(
                body,
                color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
                fontSize = (17f * scale).sp,
                lineHeight = (30f * scale).sp,
                modifier = Modifier.padding(start = d(40f)),
            )
        }
    }
}

@Composable
private fun ComparisonBlock(block: CourseLogicExt.ExplainBlock, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val accent = Color(0xFF4338CA)
    val bg = Color(0xFFEEF2FF)
    val columns = CourseExplainContentLogic.comparisonColumns(block.items)
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = d(350f))
            .clip(RoundedCornerShape(d(22f)))
            .background(bg)
            .padding(horizontal = d(16f), vertical = d(18f)),
        verticalArrangement = Arrangement.spacedBy(d(14f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(10f)),
            modifier = Modifier.padding(horizontal = d(2f)),
        ) {
            ModuleIconCircle(accent, PhosphorIcon.Columns, scale)
            Text(
                CourseExplainContentLogic.displayTitle("comparison", block.title),
                color = accent,
                fontSize = (19f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (28f * scale).sp,
            )
        }
        if (columns.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                columns.forEach { item ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(d(16f)))
                            .background(cn.com.qlutch.app.ui.qlutchSurface())
                            .padding(start = d(12f), end = d(12f), top = d(12f), bottom = d(14f)),
                    ) {
                        if (item.title.isNotBlank()) {
                            Text(item.title, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold, lineHeight = (24f * scale).sp)
                        }
                        if (item.body.isNotBlank()) {
                            Spacer(Modifier.height(d(4f)))
                            Text(item.body, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (15f * scale).sp, lineHeight = (24f * scale).sp)
                        }
                    }
                }
            }
        }
        if (block.text.isNotBlank()) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("差别：") }
                    append(block.text.removePrefix("差别：").removePrefix("差别:"))
                },
                color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk),
                fontSize = (17f * scale).sp,
                lineHeight = (30f * scale).sp,
                modifier = Modifier.padding(horizontal = d(2f)),
            )
        }
    }
}

@Composable
private fun UnknownBlock(block: CourseLogicExt.ExplainBlock, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val text = block.text.ifBlank { block.title }
    if (text.isNotBlank()) {
        Text(text, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (15f * scale).sp, lineHeight = (24f * scale).sp, modifier = Modifier.widthIn(max = d(350f)))
    }
    block.items.forEach { item ->
        Column(Modifier.fillMaxWidth().widthIn(max = d(350f)).padding(vertical = d(4f))) {
            Text(item.title, color = cn.com.qlutch.app.ui.qlutchInk(ExplainInk), fontSize = (15f * scale).sp, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)
            if (item.body.isNotBlank()) {
                Spacer(Modifier.height(d(4f)))
                Text(item.body, color = ExplainMuted, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
            }
        }
    }
}

@Composable
private fun ModuleIconCircle(background: Color, icon: PhosphorIcon, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    Box(
        Modifier.size(d(30f)).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(d(18f))) {
            drawPhosphor(icon, Color.White)
        }
    }
}
