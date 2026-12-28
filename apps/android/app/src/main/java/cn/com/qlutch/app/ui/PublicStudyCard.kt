package cn.com.qlutch.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import cn.com.qlutch.app.home.ContinueCard
import cn.com.qlutch.app.home.HomePresentation
import cn.com.qlutch.app.home.HomeRules

/**
 * 「继续学」卡片（Jump back in / 继续学习弹框「接着学」共用）：
 * 白卡高 92、圆角 24、1 设计 px 描边 #E4E5E7 + 柔和投影；左侧 64 图形槽 + 标题 17/24 SemiBold、
 * 副标 14/20 Regular（均 #0F172A），槽与文字间距 10、两行间距 1（Noto 行盒墨迹偏下，按原始截图实测
 * 两行墨迹间距 10.2 校准）、左右内边距 14。
 *
 * 左侧图形两种类型（[StudyArt]）：
 * - [StudyArt.Ring]：进度环（代表刷题卡进度），用立体进度环公共组件 [FacetedProgressRing]，
 *   环盒 70 设计 px（实测渲染外径 ≈ 60.3，与课程卡片图标等大）；
 * - [StudyArt.Node]：课程卡片，用知识包详情「知识地图」节点图标（[StudyNodeArt]，四种状态）。
 * 可直接点选时（[selectable]）选中态为 2 设计 px 薄荷绿描边 #00BFA6（继续学习弹框选中项）。
 */
internal sealed interface StudyArt {
    /** 进度环（刷题卡进度）：[percent] 0..100；[showsLabel] false 时只画环不显示百分比。 */
    data class Ring(val percent: Int, val showsLabel: Boolean = true) : StudyArt

    /** 课程卡片：知识地图节点图标状态（已完成对勾 / 进行中嫩芽 / 未开始灰芽 / 进行中进度环）。 */
    data class Node(val face: StudyNodeFace, val percent: Int? = null) : StudyArt
}

/** 知识地图节点图标的四种状态（与知识包详情 PathFace 一一对应）。 */
internal enum class StudyNodeFace { Done, Sprout, SproutMuted, Progress }

/** 「继续学」列表的一条：左侧 [art] 决定卡片类型，点击回到对应知识包。 */
internal data class StudyResumeItem(
    val id: String,
    val packId: String,
    val title: String,
    val subtitle: String,
    val art: StudyArt,
)

/**
 * 把首页「接着学」（study_continue）折成选择课程弹框里的「继续学」卡片：
 * - 刷题卡进行中（half_cleared / dusty，或未给状态时按进度 0<p<100）→ 进度环，带百分比；
 * - mastered → 课程卡片·已完成（对勾）；sprout → 课程卡片·进行中（嫩芽）；unlearned / 空 → 课程卡片·未开始（灰芽）。
 * 最多 [MAX_ITEMS] 条。
 */
internal object StudyResumeLogic {
    const val TITLE = "继续学"
    const val MAX_ITEMS = 4

    fun jumpBackIn(continues: List<ContinueCard>): List<StudyResumeItem> =
        continues.filter { it.kind != "course" && it.packId.isNotBlank() }.take(MAX_ITEMS).mapIndexed { index, card ->
            val percent = card.percent.coerceIn(0, 100)
            StudyResumeItem(
                id = "${card.title}#$index",
                packId = card.packId,
                title = card.title,
                subtitle = card.activity,
                art = art(card.state, percent),
            )
        }

    fun art(state: String?, percent: Int): StudyArt = when (resolve(state, percent)) {
        "mastered" -> StudyArt.Node(StudyNodeFace.Done, percent)
        "sprout" -> StudyArt.Node(StudyNodeFace.Sprout, percent)
        "unlearned" -> StudyArt.Node(StudyNodeFace.SproutMuted, percent)
        else -> StudyArt.Ring(percent)
    }

    /**
     * 选择课程弹框「继续学」的数据：
     * - 首页快照来自服务端（origin = server）时只用真实「接着学」条目（空则不显示模块）；
     * - 离线演示 / 快照不可用（无缓存或传输失败）时用 [demo] 示例数据，覆盖多种卡片类型与节点状态。
     */
    fun resume(presentation: HomePresentation?): List<StudyResumeItem> {
        val real = jumpBackIn(presentation?.continues.orEmpty())
        return if (real.isNotEmpty() || presentation?.origin == HomeRules.ORIGIN_SERVER) real else demo()
    }

    /** 多种卡片类型的示例数据：进度环（4% / 82%）与课程卡片（嫩芽 / 对勾 / 灰芽 / 知识地图进度环节点 62%）。 */
    fun demo(): List<StudyResumeItem> = listOf(
        StudyResumeItem("demo_sprout", "", "辅助编程到自主交付", "Step-by-step lesson", StudyArt.Node(StudyNodeFace.Sprout, 40)),
        StudyResumeItem("demo_ring_small", "", "辅助编程到自主交付", "Step-by-step lesson", StudyArt.Ring(4)),
        StudyResumeItem("demo_done", "", "量子力学入门", "练习 · 力学", StudyArt.Node(StudyNodeFace.Done, 100)),
        StudyResumeItem("demo_muted", "", "英语词汇", "练习 · 词汇", StudyArt.Node(StudyNodeFace.SproutMuted, 0)),
        StudyResumeItem("demo_node_progress", "", "线性代数", "练习 · 矩阵", StudyArt.Node(StudyNodeFace.Progress, 62)),
        StudyResumeItem("demo_ring_large", "", "概率论与数理统计", "练习 · 随机变量", StudyArt.Ring(82)),
    )

    private fun resolve(state: String?, percent: Int): String = when (state) {
        "mastered", "sprout", "unlearned", "half_cleared", "dusty" -> state
        else -> when {
            percent >= 100 -> "mastered"
            percent <= 0 -> "unlearned"
            percent < 40 -> "dusty"
            else -> "half_cleared"
        }
    }
}

internal val StudyInk = Color(0xFF0F172A)
internal val StudyLine = Color(0xFFE4E5E7)
internal val StudySelected = Color(0xFF00BFA6)
/** 进度环中心百分比：原始截图 = 绿色 #17A34A、墨迹高 ≈9 设计 px（字号 12.5）。 */
internal val StudyRingLabel = Color(0xFF17A34A)
internal const val STUDY_RING_LABEL = 12.5f
internal val StudySemi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

internal const val STUDY_CARD_HEIGHT = 92f
internal const val STUDY_CARD_RADIUS = 24f
internal const val STUDY_CARD_PAD = 14f
internal const val STUDY_CARD_GAP = 10f

/** 左侧图形槽 64 设计 px；课程卡片图标 60.4（原素材铺满盒）；进度环盒 70（渲染外径 ≈ 60.3）。 */
internal const val STUDY_ICON_SLOT = 64f
internal const val STUDY_NODE_ICON = 60.4f
internal const val STUDY_RING_BOX = 70f

/** 知识地图节点图标的原始画布 68.4（与 PackPage.NodeArt 一致：素材铺满该盒）。 */
private const val STUDY_NODE_CANVAS = 68.4f

@Composable
internal fun StudyResumeCard(
    art: StudyArt,
    title: String,
    subtitle: String,
    scale: Float,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    selectable: Boolean = false,
    onClick: () -> Unit = {},
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(STUDY_CARD_RADIUS))
    val active = selectable && selected
    Row(
        modifier
            .fillMaxWidth()
            .height(d(STUDY_CARD_HEIGHT))
            .dropShadow(
                shape,
                Shadow(
                    radius = d(18f),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, d(6f)),
                    color = qlutchInk(StudyInk),
                    alpha = 0.06f,
                ),
            )
            .clip(shape)
            .background(qlutchSurface())
            .border(d(if (active) 2f else 1f), if (active) StudySelected else qlutchBorder(StudyLine), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = d(STUDY_CARD_PAD)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(STUDY_CARD_GAP)),
    ) {
        val slot = Modifier.size(d(STUDY_ICON_SLOT))
        when (art) {
            is StudyArt.Ring -> Box(slot, contentAlignment = Alignment.Center) {
                FacetedProgressRing(
                    size = d(STUDY_RING_BOX),
                    progress = art.percent,
                    showsLabel = art.showsLabel,
                    labelColor = StudyRingLabel,
                    labelFontSize = (STUDY_RING_LABEL * scale).sp,
                )
            }
            is StudyArt.Node -> StudyNodeArt(art.face, art.percent, scale, slot)
        }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(d(1f)),
        ) {
            Text(
                title,
                style = publicText(17f * scale, if (qlutchDarkActive()) qlutchInk(StudyInk) else StudyInk, StudySemi, TextAlign.Start, 24f * scale),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = publicText(14f * scale, if (qlutchDarkActive()) qlutchInk(StudyInk) else StudyInk, PublicRegular, TextAlign.Start, 20f * scale),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 知识包详情「知识地图」节点图标的公共组件（多状态）：
 * - Done：check.png（已完成紫晶对勾）；
 * - Sprout：ripple.png（底部涟漪，宽 95/68.4、高 40/68.4 盒）+ sprout.png（进行中嫩芽绿晶）；
 * - SproutMuted：sprout-muted.png（未开始灰芽晶）；
 * - Progress：FacetedProgressRing（进行中进度环，[percent] 为 null 时不显示百分比）。
 * 图标按 [STUDY_NODE_ICON] 绘制并居中于 [STUDY_ICON_SLOT] 槽内。
 */
@Composable
internal fun StudyNodeArt(
    face: StudyNodeFace,
    percent: Int?,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val d = { px: Float -> designDp(px, scale) }
    val icon = d(STUDY_NODE_ICON)
    Box(modifier, contentAlignment = Alignment.Center) {
        when (face) {
            StudyNodeFace.Done -> StudyNodeImage("check", Modifier.size(icon))
            StudyNodeFace.Sprout -> {
                StudyNodeImage(
                    "ripple",
                    Modifier
                        .width(icon * (95f / STUDY_NODE_CANVAS))
                        .height(icon * (40f / STUDY_NODE_CANVAS))
                        .align(Alignment.BottomCenter),
                )
                StudyNodeImage("sprout", Modifier.size(icon))
            }
            StudyNodeFace.SproutMuted -> StudyNodeImage("sprout-muted", Modifier.size(icon))
            StudyNodeFace.Progress -> FacetedProgressRing(
                size = d(STUDY_RING_BOX),
                progress = percent ?: 0,
                showsLabel = percent != null,
                labelColor = StudyRingLabel,
                labelFontSize = (STUDY_RING_LABEL * scale).sp,
            )
        }
    }
}

@Composable
private fun StudyNodeImage(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        runCatching {
            context.assets.open("pack-detail-v1/$name.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
    }
}
