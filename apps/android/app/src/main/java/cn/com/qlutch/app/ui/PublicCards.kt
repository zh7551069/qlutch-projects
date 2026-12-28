package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/**
 * Cards and rows. Same scale rule as [publicContentScale]: the caller passes [scale].
 *
 * - [RankEntryCard]: emblem, schoolName, subtitle, countText, unitText, onClick. 358 by 84.
 * - [PackLayout] HorizontalCard / ListRow / ChatPreview / ListRowRing. [PackOwner] Mine / Others.
 *   [KnowledgePack]: layout, owner, title, meta, accent, author, onOpen, onMenu, onClose,
 *   progressPercent. ListRow + Mine draws [FacetedProgressRing] at design size 26, under the
 *   more mark. ListRowRing draws only that ring at 64, vertically centered, 16 from the right edge;
 *   row height 92 (ListRow stays 78). [accent] is the left bar.
 *   [scale] is the caller's one conversion. Meta is the caller's string; use [knowledgePackMeta].
 * - [ChallengeCard]: mode Online draws the bottom bar (0 fill still shows the track);
 *   Initiate draws none. Default mode is Initiate. ctaLabel default "开打" on a Secondary
 *   ActionButton. progress is deprecated and mutually exclusive with mode.
 * - [EmptyKind] Friends / SingleAction / TitleOnly. [EmptyState]: kind, title, subtitle,
 *   illustration, primary and secondary labels and clicks. Stacked in a 358 column.
 * - [ContinueTone] Teal / Green / Lemon. [ContinueLearnCard]: tone, title, meta, cover, onClick.
 *   Default cover is the sprout cutout. 280 by 80.
 * - [TalkTone] Lavender / Teal. [RecentTalkCard]: tone, title, meta, illustration, onClick. 358 by 68.
 * - [ListRowKind] Chevron / ChevronSub. [PublicListRow]: kind, icon, title, subtitle, showChevron, onClick.
 * - [PageTopBar]: title, leading circle button, trailing 40 slot. 358 by 56.
 * - [RankKind] Medal1 / Medal2 / Medal3 / Rank / Self. [RankRow]: kind, name, experience,
 *   avatar, rankLabel, onClick. Self is 64 tall on a lavender ground; the others are 52.
 * - [PublicSidebar]: accountName, avatar, items, historyTitle, history items, onSearch, onClose. Width 312. Flat rows (no chevron / row stroke). History scrolls; account chip stays put; chip has inset stroke only.
 */

internal enum class PackLayout { HorizontalCard, ListRow, ChatPreview, ListRowRing }

internal enum class PackOwner { Mine, Others }

/** 05 list-row slot. The caller converts this once through [scale]. */
private const val PACK_RING_DESIGN = 26f

/** ListRow+Mine 进度环绘制盒：faceted 环只占盒 ~0.859 → 31 盒渲染外径 ≈26.6pt（附件实测）。 */
private const val PACK_RING_ART = 31f

/** ListRow+Mine ⋮：3 点 Ø3.8 / 点距 5.9（附件实测；原 Phosphor 细点 Ø2.4 / 间距 6.9）。 */
internal const val PACK_DOTS_BOX = 28f
internal const val PACK_DOTS_DOT = 3.8f
internal const val PACK_DOTS_PITCH = 5.9f

/** ListRowRing frame. Matches continue-learn NextPointCard left ring (64). */
private const val PACK_RING_LARGE = 64f

@Composable
internal fun RankEntryCard(
    schoolName: String,
    subtitle: String,
    countText: String,
    unitText: String,
    onClick: () -> Unit,
    emblem: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(22f))
    Row(
        modifier
            .width(d(358f))
            .requiredHeight(d(84f))
            .shadow(d(4f), shape, ambientColor = PublicTone.cardShadow, spotColor = PublicTone.cardShadow)
            .clip(shape)
            .background(qlutchSurface(PublicTone.white))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = d(16f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        Box(Modifier.size(d(48f)), contentAlignment = Alignment.Center) { emblem() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(1f))) {
            Text(schoolName, style = publicText(16f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start, 22f * scale), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = publicText(13f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start, 18f * scale), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(d(1f))) {
            Text(countText, style = publicText(20f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.End, 24f * scale), maxLines = 1)
            Text(unitText, style = publicText(11f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.End, 14f * scale), maxLines = 1)
        }
    }
}

@Composable
internal fun KnowledgePack(
    layout: PackLayout,
    owner: PackOwner,
    title: String,
    meta: String,
    accent: Color,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    authorName: String? = null,
    authorAvatar: (@Composable () -> Unit)? = null,
    /** ⋮ 菜单（公共 [PackActionMenu] 弹框）选中某一项时回调；弹框在卡片组件内部，三处场景一致。 */
    onMenuAction: (PackMenuAction) -> Unit = {},
    onClose: () -> Unit = {},
    progressPercent: Int? = null,
    cornerRadius: Float? = null,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val packLine = qlutchBorder(PublicTone.line)
    var menuOpen by remember { mutableStateOf(false) }
    val width = if (layout == PackLayout.HorizontalCard) 280f else 358f
    val height = when (layout) {
        PackLayout.HorizontalCard -> 96f
        PackLayout.ListRow -> 78f
        PackLayout.ListRowRing -> 92f
        PackLayout.ChatPreview -> 64f
    }
    // 圆角：默认 ChatPreview 20 / 其余 24；首页「我的知识包」卡沿用原 16（传 cornerRadius 覆盖）。
    val radius = cornerRadius ?: if (layout == PackLayout.ChatPreview) 20f else 24f
    val shape = RoundedCornerShape(d(radius))
    val titleSize = if (layout == PackLayout.ChatPreview) 15f else 17f
    val titleLine = if (layout == PackLayout.ChatPreview) 19f else 23f
    val metaSize = if (layout == PackLayout.ChatPreview) 13f else 14f
    val metaLine = if (layout == PackLayout.ChatPreview) 17f else 19f
    val author = authorName?.takeIf { it.isNotEmpty() }
    val showAuthor = owner == PackOwner.Others && layout != PackLayout.ChatPreview && author != null
    val avatar = if (layout == PackLayout.HorizontalCard) 22f else 18f
    val authorGap = if (layout == PackLayout.HorizontalCard) 8f else 4f
    Row(
        modifier
            .width(d(width))
            .requiredHeight(d(height))
            .dropShadow(
                shape,
                Shadow(
                    radius = d(15f),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, d(4f)),
                    color = Color(0xFF141C30),
                    alpha = 0.06f,
                ),
            )
            .clip(shape)
            .background(qlutchSurface(PublicTone.white))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpen,
            )
            .drawWithContent {
                drawContent()
                val strokePx = d(1f).toPx()
                val inset = strokePx / 2f
                drawRoundRect(
                    color = packLine,
                    topLeft = Offset(inset, inset),
                    size = Size(
                        (size.width - strokePx).coerceAtLeast(0f),
                        (size.height - strokePx).coerceAtLeast(0f),
                    ),
                    cornerRadius = CornerRadius((d(radius).toPx() - inset).coerceAtLeast(0f)),
                    style = Stroke(width = strokePx),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(d(16f)).fillMaxHeight().background(accent))
        Column(
            Modifier
                .weight(1f)
                .padding(start = d(16f), end = d(16f)),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                title,
                style = publicText(titleSize * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start, titleLine * scale),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                meta,
                modifier = Modifier.padding(top = d(2f)),
                style = publicText(metaSize * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start, metaLine * scale),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showAuthor && author != null) {
                Row(
                    Modifier.padding(top = d(authorGap)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(6f)),
                ) {
                    if (authorAvatar != null) {
                        Box(Modifier.size(d(avatar)).clip(CircleShape)) {
                            authorAvatar()
                        }
                    }
                    Text(
                        author,
                        style = publicText(12f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start, 16f * scale),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        when {
            layout == PackLayout.ListRowRing -> Box(
                Modifier.padding(end = d(16f)),
                contentAlignment = Alignment.Center,
            ) {
                FacetedProgressRing(
                    size = d(PACK_RING_LARGE),
                    progress = progressPercent ?: 0,
                )
            }
            layout == PackLayout.ListRow && owner == PackOwner.Mine -> Column(
                // 参考附件：⋮（3 点 Ø3.8/距 5.9）在上、faceted 环（盒 31 → 渲染外径≈26.6）在下，
                // 整列中心距卡右 ~22pt（列宽 31 + 贴右 6.5），点↔环中心距 ~32。
                Modifier.padding(end = d(6.5f)).width(d(PACK_RING_ART)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(d(2.2f)),
            ) {
                Box(
                    Modifier
                        .size(d(PACK_RING_ART), d(PACK_DOTS_BOX))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { menuOpen = true },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PackMoreDots(
                        tint = qlutchMuted(PublicTone.muted),
                        dot = d(PACK_DOTS_DOT),
                        pitch = d(PACK_DOTS_PITCH),
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (menuOpen) {
                        // 公共 ⋮ 弹框：锚在 ⋮ 盒正下方（右缘 = ⋮ 盒右缘 − 3.5 ≈ 卡右内 10，顶缘 = ⋮ 盒底 + 6），
                        // 用 Popup 独立窗口渲染，不被卡片/列表滚动裁剪；点外部或返回键自动关闭。
                        val density = LocalDensity.current
                        val gapX = with(density) { d(3.5f).roundToPx() }
                        val gapY = with(density) { d(6f).roundToPx() }
                        Popup(
                            popupPositionProvider = remember(gapX, gapY) { PackMenuPositionProvider(gapX, gapY) },
                            onDismissRequest = { menuOpen = false },
                            properties = PopupProperties(focusable = true),
                        ) {
                            PackActionMenu(scale = scale) { action ->
                                menuOpen = false
                                onMenuAction(action)
                            }
                        }
                    }
                }
                FacetedProgressRing(
                    size = d(PACK_RING_ART),
                    progress = progressPercent ?: 0,
                )
            }
            layout == PackLayout.ChatPreview -> Box(
                Modifier
                    .padding(end = d(16f))
                    .size(d(16f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClose,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PublicIconMark(PublicIcon.Close, Modifier.size(d(16f)), qlutchInk(PublicTone.ink))
            }
        }
    }
}

/** 知识包卡片 ⋮ 菜单项（附件：编辑 / 分享 / 移动 / 复制 / 归档）。 */
internal enum class PackMenuAction(val label: String) {
    Edit("编辑"),
    Share("分享"),
    Move("移动"),
    Duplicate("复制"),
    Archive("归档"),
}

/** ⋮ 菜单项 → 官方 Phosphor regular 线性图标（24 盒，笔画 1.5，与附件右侧图标大小/粗细一致）。 */
internal fun packMenuPhosphor(action: PackMenuAction): PhosphorIcon = when (action) {
    PackMenuAction.Edit -> PhosphorIcon.PencilSimple
    PackMenuAction.Share -> PhosphorIcon.UploadSimple
    PackMenuAction.Move -> PhosphorIcon.ArrowsOutCardinal
    PackMenuAction.Duplicate -> PhosphorIcon.Copy
    PackMenuAction.Archive -> PhosphorIcon.Archive
}

/**
 * 菜单弹框定位：锚点是按钮盒（[anchorBounds]），弹框放其正下方——
 * - [alignEnd] = true（默认，知识包 ⋮ 菜单）：右缘 = 锚点右缘 − [gapX]，顶缘 = 锚点底 + [gapY]；
 * - [alignEnd] = false（选择课程「+」来源菜单）：左缘 = 锚点左缘 + [gapX]，顶缘 = 锚点底 + [gapY]；
 * 越界时夹回窗口内（四周留 [gapY] 边距）。
 */
internal class PackMenuPositionProvider(
    private val gapX: Int,
    private val gapY: Int,
    private val alignEnd: Boolean = true,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val margin = gapY
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)
        val rawX = if (alignEnd) anchorBounds.right - gapX - popupContentSize.width else anchorBounds.left + gapX
        val x = rawX.coerceIn(margin, maxX)
        val y = (anchorBounds.bottom + gapY).coerceIn(margin, maxY)
        return IntOffset(x, y)
    }
}

/**
 * 知识包卡片 ⋮ 弹框（参考附件 37f57737）：白卡 210 宽 r16 + 阴影，行高 44，行间 1pt 通栏分隔线（#EDEEF2）；
 * 左侧 16 regular 文案，右侧 24 盒官方 Phosphor regular 线性图标（ink，笔画 1.5）。
 * 由公共 [KnowledgePack] 内部持有并弹出——知识包首页、首页「我的知识包」、我的—知识包三处同一套 UI/交互。
 */
@Composable
internal fun PackActionMenu(
    scale: Float = 1f,
    modifier: Modifier = Modifier,
    onPick: (PackMenuAction) -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(16f))
    Column(
        modifier
            .width(d(210f))
            .dropShadow(
                shape,
                Shadow(
                    radius = d(18f),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, d(6f)),
                    color = Color(0xFF0F172A),
                    alpha = 0.16f,
                ),
            )
            .clip(shape)
            .background(qlutchSurface(PublicTone.white)),
    ) {
        PackMenuAction.entries.forEachIndexed { index, action ->
            if (index > 0) {
                Box(Modifier.fillMaxWidth().height(d(1f)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFEDEEF2))))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(d(44f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onPick(action) },
                    )
                    .padding(horizontal = d(16f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    action.label,
                    style = publicText(16f * scale, if (qlutchDarkActive()) qlutchInk(PublicTone.ink) else PublicTone.ink, PublicRegular, TextAlign.Start, 20f * scale),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                val menuInk = qlutchInk(PublicTone.ink) // PublicTone.ink
                Canvas(Modifier.size(d(24f))) { drawPhosphor(packMenuPhosphor(action), if (menuInk == PublicTone.ink) PublicTone.ink else menuInk) }
            }
        }
    }
}

internal enum class ChallengeMode { Online, Initiate }

/**
 * Online always shows the track. Initiate shows none.
 * A non-null [legacyProgress] must agree with [mode]; the two are mutually exclusive.
 * [legacyProgress] is deprecated. New calls pass [mode] only.
 */
internal fun challengeShowsProgress(mode: ChallengeMode, legacyProgress: Boolean?): Boolean {
    if (legacyProgress != null) {
        val legacyMode = if (legacyProgress) ChallengeMode.Online else ChallengeMode.Initiate
        check(mode == legacyMode) { "ChallengeCard mode and progress are mutually exclusive" }
    }
    return mode == ChallengeMode.Online
}

/** Missing or non-finite progress fills 0. Values outside 0–1 clamp. */
internal fun challengeProgressFill(value: Float): Float {
    if (!value.isFinite()) return 0f
    return value.coerceIn(0f, 1f)
}

internal fun Modifier.bridgeCardShadow(shape: Shape, scale: Float): Modifier {
    val d = { px: Float -> designDp(px, scale) }
    val tone = Color(0xFF141C30)
    return dropShadow(
        shape,
        Shadow(
            radius = d(15f),
            spread = 0.dp,
            offset = DpOffset(0.dp, d(4f)),
            color = tone,
            alpha = 0.06f,
        ),
    ).dropShadow(
        shape,
        Shadow(
            radius = d(3f),
            spread = d(1f),
            offset = DpOffset(0.dp, 0.dp),
            color = tone,
            alpha = 0.12f,
        ),
    )
}

@Composable
internal fun ChallengeCard(
    name: String,
    packName: String,
    onCta: () -> Unit,
    avatar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    badge: Boolean = true,
    badgeLabel: String = "",
    mode: ChallengeMode = ChallengeMode.Initiate,
    /** Deprecated. Mutually exclusive with [mode]. New calls pass [mode] only. */
    progress: Boolean? = null,
    progressValue: Float = 0f,
    ctaLabel: String = "开打",
    scale: Float = 1f,
    /**
     * 卡片高度：默认 139（Live「线上挑战」原规格）。首页「好友挑战」行按参考图把邀请卡校准为 161，
     * 与同排主动挑战卡（ChallengeFriendCard）同高；多出的高度落在头像排与底部按钮之间。
     */
    heightPx: Float = 139f,
    /** 底部内边距：默认 11.96；高卡（161）按参考图取 16（与主动挑战卡一致，进度条 3.7 叠在底部）。 */
    bottomPadPx: Float = 11.96f,
    /** Optional card width. Default 292. Home friend-challenge vertical uses fill parent via matchParentWidth. */
    widthPx: Float = 292f,
    matchParentWidth: Boolean = false,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(16f))
    val showBar = challengeShowsProgress(mode, progress)
    val fill = challengeProgressFill(progressValue)
    val widthMod = if (matchParentWidth) Modifier.fillMaxWidth() else Modifier.width(d(widthPx))
    Box(
        modifier
            .then(widthMod)
            .height(d(heightPx))
            .bridgeCardShadow(shape, scale)
            .clip(shape)
            .background(qlutchSurface(PublicTone.white)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(
                    start = d(16.1f),
                    end = d(16.1f),
                    top = d(if (badge) 24.42f else 16f),
                    bottom = d(bottomPadPx),
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(9.3f)),
            ) {
                Box(Modifier.size(d(50.1f)).clip(CircleShape)) { avatar() }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(2f))) {
                    Text(name, style = publicText(16f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(packName, style = publicText(14f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // 头像排贴顶、按钮贴底：默认 139 卡两排间距 12.3（原 12）；161 高卡按参考图拉开到 34.3。
            Spacer(Modifier.weight(1f))
            ActionButton(
                type = ActionButtonType.Secondary,
                label = ctaLabel,
                onClick = onCta,
                scale = scale,
                widthPx = 259.8f,
                showEdge = true,
                heightPx = 40.24f,
                icon = { PublicRasterImage(PublicRaster.Joystick, Modifier.fillMaxSize()) },
            )
        }
        if (badge) {
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .height(d(20.12f))
                    .clip(RoundedCornerShape(bottomEnd = d(16f)))
                    .background(PublicTone.brand)
                    .padding(start = d(10f), end = d(14f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(6f)),
            ) {
                Box(Modifier.size(d(8f)).clip(CircleShape).background(PublicTone.white))
                if (badgeLabel.isNotEmpty()) {
                    Text(badgeLabel, style = publicText(11f * scale, PublicTone.white, PublicBold))
                }
            }
        }
        if (showBar) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(d(3.7f))
                    .background(PublicTone.progressTrack),
            ) {
                if (fill > 0f) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(PublicTone.brand))
                }
            }
        }
    }
}

internal enum class PersonCardLayout { HorizontalCard, ListRow }

internal fun personCardWidth(layout: PersonCardLayout): Float = when (layout) {
    PersonCardLayout.HorizontalCard -> 280f
    PersonCardLayout.ListRow -> 358f
}

internal fun personCardRowHeight(layout: PersonCardLayout): Float? =
    if (layout == PersonCardLayout.ListRow) 72f else null

internal fun personCardAvatar(layout: PersonCardLayout): Float =
    if (layout == PersonCardLayout.HorizontalCard) 56f else 52f

internal fun personCardDrawsClose(layout: PersonCardLayout): Boolean =
    layout == PersonCardLayout.HorizontalCard

internal fun personCardNameSize(layout: PersonCardLayout): Float =
    if (layout == PersonCardLayout.HorizontalCard) 18f else 16f

internal fun personCardSubtitleSize(layout: PersonCardLayout): Float =
    if (layout == PersonCardLayout.HorizontalCard) 15f else 13f

@Composable
private fun PersonCloseMark(modifier: Modifier = Modifier) {
    val closeInk = qlutchInk(PublicTone.ink)
    Canvas(modifier) {
        val s = size.minDimension
        val width = s * (1.5f / 18f)
        drawLine(
            closeInk,
            Offset(s * 4.5f / 18f, s * 4.5f / 18f),
            Offset(s * 13.5f / 18f, s * 13.5f / 18f),
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
        drawLine(
            closeInk,
            Offset(s * 13.5f / 18f, s * 4.5f / 18f),
            Offset(s * 4.5f / 18f, s * 13.5f / 18f),
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun RowScope.PersonIdentity(
    layout: PersonCardLayout,
    name: String,
    subtitle: String,
    scale: Float,
    avatar: @Composable () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    Box(
        Modifier.size(d(personCardAvatar(layout))).clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) { avatar() }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(2f))) {
        Text(
            name,
            style = publicText(personCardNameSize(layout) * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotEmpty()) {
            Text(
                subtitle,
                style = publicText(personCardSubtitleSize(layout) * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun PersonCard(
    layout: PersonCardLayout,
    name: String,
    ctaLabel: String,
    onCta: () -> Unit,
    avatar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    onClick: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    ctaStyle: ActionButtonType = ActionButtonType.Secondary,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val blank = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    val ctaWidth = if (layout == PersonCardLayout.HorizontalCard) personCardWidth(layout) - 32f else null
    if (layout == PersonCardLayout.HorizontalCard) {
        val shape = RoundedCornerShape(d(24f))
        Column(
            modifier
                .width(d(personCardWidth(layout)))
                .bridgeCardShadow(shape, scale)
                .clip(shape)
                .background(qlutchSurface(PublicTone.white))
                .padding(d(16f)),
            verticalArrangement = Arrangement.spacedBy(d(16f)),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Row(
                    Modifier.weight(1f).then(blank),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(12f)),
                ) {
                    PersonIdentity(layout, name, subtitle, scale, avatar)
                }
                Box(
                    Modifier
                        .size(d(18f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onClose?.invoke() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PersonCloseMark(Modifier.size(d(18f)))
                }
            }
            ActionButton(
                type = ctaStyle,
                label = ctaLabel,
                onClick = onCta,
                scale = scale,
                widthPx = ctaWidth,
            )
        }
    } else {
        Row(
            modifier
                .width(d(personCardWidth(layout)))
                .height(d(personCardRowHeight(layout) ?: 72f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(12f)),
        ) {
            Row(
                Modifier.weight(1f).then(blank),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(12f)),
            ) {
                PersonIdentity(layout, name, subtitle, scale, avatar)
            }
            ActionButton(
                type = ctaStyle,
                label = ctaLabel,
                onClick = onCta,
                scale = scale,
                widthPx = ctaWidth,
                hugWidth = true,
            )
        }
    }
}

internal enum class EmptyKind { Friends, SingleAction, TitleOnly }

@Composable
internal fun EmptyState(
    kind: EmptyKind,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    illustration: PublicRaster? = null,
    primaryLabel: String = "",
    onPrimary: () -> Unit = {},
    secondaryLabel: String = "",
    onSecondary: () -> Unit = {},
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val art = illustration ?: when (kind) {
        EmptyKind.Friends -> PublicRaster.StudyGroup
        EmptyKind.SingleAction -> PublicRaster.ChatBubbles
        EmptyKind.TitleOnly -> PublicRaster.Pack
    }
    Column(
        modifier.width(d(358f)).padding(top = d(24f), bottom = d(8f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        Box(
            Modifier.size(d(96f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(PublicTone.ghost)),
            contentAlignment = Alignment.Center,
        ) {
            PublicRasterImage(art, Modifier.size(d(72f)))
        }
        Text(title, style = publicText(28f * scale, qlutchInk(PublicTone.ink), PublicBold), textAlign = TextAlign.Center)
        Text(subtitle, style = publicText(15f * scale, qlutchMuted(PublicTone.muted), PublicRegular), textAlign = TextAlign.Center)
        if (kind != EmptyKind.TitleOnly && primaryLabel.isNotEmpty()) {
            ActionButton(ActionButtonType.Primary, primaryLabel, onPrimary, scale = scale)
        }
        if (kind == EmptyKind.Friends && secondaryLabel.isNotEmpty()) {
            ActionButton(ActionButtonType.Secondary, secondaryLabel, onSecondary, scale = scale)
        }
    }
}

internal enum class ContinueTone(val ground: Color) {
    Teal(PublicTone.teal),
    Green(PublicTone.green),
    Lemon(PublicTone.lemon),
}

@Composable
internal fun ContinueLearnCard(
    tone: ContinueTone,
    title: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: PublicRaster = PublicRaster.Sprout,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(22f))
    Row(
        modifier
            .width(d(280f))
            .requiredHeight(d(80f))
            .shadow(d(4f), shape, ambientColor = PublicTone.cardShadow, spotColor = PublicTone.cardShadow)
            .clip(shape)
            .background(qlutchSurface(PublicTone.white))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(start = d(12f), end = d(16f), top = d(12f), bottom = d(12f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        Box(
            Modifier.size(d(48f)).clip(RoundedCornerShape(d(16f))).background(tone.ground),
            contentAlignment = Alignment.Center,
        ) {
            PublicRasterImage(cover, Modifier.size(d(36f)))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(4f))) {
            Text(title, style = publicText(14f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = publicText(12f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal enum class TalkTone(val ground: Color) {
    Lavender(PublicTone.lavender),
    Teal(PublicTone.talkTeal),
}

@Composable
internal fun RecentTalkCard(
    tone: TalkTone,
    title: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    illustration: PublicRaster = PublicRaster.Pack,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(22f))
    Row(
        modifier
            .width(d(358f))
            .requiredHeight(d(68f))
            .shadow(d(4f), shape, ambientColor = PublicTone.cardShadow, spotColor = PublicTone.cardShadow)
            .clip(shape)
            .background(qlutchSurface(PublicTone.white))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(start = d(14f), end = d(16f), top = d(14f), bottom = d(14f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        Box(
            Modifier.size(d(40f)).clip(RoundedCornerShape(d(14f))).background(tone.ground),
            contentAlignment = Alignment.Center,
        ) {
            PublicRasterImage(illustration, Modifier.size(d(32f)))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(4f))) {
            Text(title, style = publicText(14f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = publicText(12f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal enum class ListRowKind { Chevron, ChevronSub }

@Composable
internal fun PublicListRow(
    kind: ListRowKind,
    title: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showChevron: Boolean = true,
    matchParentWidth: Boolean = false,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val rowLine = qlutchBorder(PublicTone.line)
    val sized = if (matchParentWidth) modifier.fillMaxWidth() else modifier.width(d(358f))
    Row(
        sized
            .background(qlutchSurface(PublicTone.white))
            .drawWithContent {
                drawContent()
                val stroke = d(1f).toPx()
                drawRect(
                    color = rowLine,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke),
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = d(16f), vertical = d(14f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        Box(
            Modifier.size(d(36f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(PublicTone.ghost)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(d(18f))) { icon() }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(2f))) {
            Text(title, style = publicText(16f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start, 22f * scale), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (kind == ListRowKind.ChevronSub && !subtitle.isNullOrEmpty()) {
                Text(subtitle, style = publicText(12f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (showChevron) {
            PublicIconMark(PublicIcon.Chevron, Modifier.size(d(16f)), qlutchInk(PublicTone.ink).copy(alpha = 0.5f))
        }
    }
}

@Composable
internal fun PageTopBar(
    title: String,
    onLeadingClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingStyle: CircleIconStyle = CircleIconStyle.Ghost,
    leading: @Composable () -> Unit = { CircleIconMark(CircleIconKind.Back, Modifier.fillMaxSize()) },
    trailing: @Composable () -> Unit = {},
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        modifier.width(d(358f)).height(d(56f)).padding(horizontal = d(16f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
        CircleIconButton(onClick = onLeadingClick, style = leadingStyle, scale = scale, icon = leading)
        Text(
            title,
            style = publicText(17f * scale, qlutchInk(PublicTone.ink), PublicBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        Box(Modifier.size(d(40f)), contentAlignment = Alignment.Center) { trailing() }
    }
}

internal enum class RankKind { Medal1, Medal2, Medal3, Rank, Self }

@Composable
internal fun RankRow(
    kind: RankKind,
    name: String,
    experience: String,
    avatar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    rankLabel: String = "",
    onClick: (() -> Unit)? = null,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val self = kind == RankKind.Self
    var row = modifier
        .width(d(358f))
        .requiredHeight(d(if (self) 64f else 52f))
        .background(if (self) PublicTone.xpWash else qlutchSurface(PublicTone.white))
        .padding(horizontal = d(16f))
    if (onClick != null) {
        row = row.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    }
    Row(
        row,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(10f)),
    ) {
        Box(Modifier.size(d(28f)), contentAlignment = Alignment.Center) {
            when (kind) {
                RankKind.Medal1 -> MedalMark(Color(0xFFF4C430), Color(0xFFFFE58A), Modifier.size(d(28f)))
                RankKind.Medal2 -> MedalMark(Color(0xFFC5CCD6), Color(0xFFE8EDF3), Modifier.size(d(28f)))
                RankKind.Medal3 -> MedalMark(Color(0xFFD4924A), Color(0xFFF0C08A), Modifier.size(d(28f)))
                RankKind.Rank, RankKind.Self -> Text(
                    rankLabel,
                    style = publicText(16f * scale, if (self) PublicTone.muted else qlutchMuted(PublicTone.muted), PublicBold),
                )
            }
        }
        Box(Modifier.size(d(36f)).clip(CircleShape)) { avatar() }
        Text(
            name,
            style = publicText((if (self) 16f else 15f) * scale, if (self) PublicTone.ink else qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .height(d(if (self) 28f else 26f))
                .clip(RoundedCornerShape(d(13f)))
                .background(if (self) PublicTone.brand else PublicTone.xpWash)
                .padding(horizontal = d(if (self) 12f else 10f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                experience,
                style = publicText(13f * scale, if (self) PublicTone.white else PublicTone.xpInk, PublicBold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MedalMark(outer: Color, inner: Color, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize(0.86f).clip(CircleShape).background(outer))
        Box(Modifier.fillMaxSize(0.5f).clip(CircleShape).background(inner))
    }
}

internal data class SidebarEntry(
    val title: String,
    val subtitle: String? = null,
    val onClick: () -> Unit,
    val icon: @Composable () -> Unit,
)

/**
 * Pixels of a system inset that are still inside this view.
 * [edgeOnScreenPx] is how far the view's edge already sits inside the screen,
 * so a view that starts below the status bar does not pad that inset again.
 */
internal fun sidebarSafeExtra(systemInsetPx: Int, edgeOnScreenPx: Int): Int =
    (systemInsetPx - edgeOnScreenPx.coerceAtLeast(0)).coerceAtLeast(0)

@Composable
internal fun PublicSidebar(
    accountName: String,
    onSearch: () -> Unit,
    onClose: () -> Unit,
    avatar: @Composable () -> Unit,
    wordmark: @Composable () -> Unit,
    items: List<SidebarEntry>,
    historyTitle: String,
    history: List<SidebarEntry>,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    safeTop: Dp = 0.dp,
    safeBottom: Dp = 0.dp,
) {
    val d = { px: Float -> designDp(px, scale) }
    val sideLine = qlutchBorder(PublicTone.line)
    val chipShape = RoundedCornerShape(d(22f))
    val historyScroll = rememberScrollState()
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x660F172A))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .width(d(312f))
                .fillMaxHeight()
                .dropShadow(
                    RectangleShape,
                    Shadow(
                        radius = d(24f),
                        spread = 0.dp,
                        offset = DpOffset(d(8f), 0.dp),
                        color = PublicTone.navy,
                        alpha = 0.16f,
                    ),
                )
                .background(qlutchSurface(PublicTone.white))
                .padding(start = d(16f), end = d(12f), top = d(20f) + safeTop, bottom = d(20f) + safeBottom),
            horizontalAlignment = Alignment.Start,
        ) {
            Box(Modifier.height(d(28f)).width(d(111f))) { wordmark() }
            Spacer(Modifier.height(d(25f)))
            items.forEach { entry ->
                SidebarFlatRow(entry = entry, scale = scale)
            }
            Spacer(Modifier.height(d(15f)))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    historyTitle,
                    style = publicText(16f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(d(20f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onSearch,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PublicIconMark(PublicIcon.Search, Modifier.fillMaxSize())
                }
            }
            Column(
                Modifier
                    .weight(1f, fill = true)
                    .fillMaxWidth()
                    .verticalScroll(historyScroll),
            ) {
                history.forEach { entry ->
                    SidebarFlatRow(entry = entry, scale = scale)
                }
            }
            Row(
                Modifier
                    .background(qlutchSurface(PublicTone.white), chipShape)
                    .drawWithContent {
                        drawContent()
                        val stroke = d(1.5f).toPx()
                        val inset = stroke / 2f
                        drawRoundRect(
                            color = sideLine,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - stroke, size.height - stroke),
                            cornerRadius = CornerRadius((d(22f).toPx() - inset).coerceAtLeast(0f)),
                            style = Stroke(width = stroke),
                        )
                    }
                    .padding(start = d(8f), end = d(14f), top = d(8f), bottom = d(8f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(8f)),
            ) {
                Box(Modifier.size(d(28f)).clip(CircleShape)) { avatar() }
                Text(
                    accountName,
                    modifier = Modifier.weight(1f, fill = false),
                    style = publicText(14f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SidebarFlatRow(
    entry: SidebarEntry,
    scale: Float,
) {
    val d = { px: Float -> designDp(px, scale) }
    val hasSub = !entry.subtitle.isNullOrEmpty()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = entry.onClick,
            )
            .padding(vertical = d(12f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        Box(Modifier.size(d(36f)), contentAlignment = Alignment.Center) { entry.icon() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(2f))) {
            Text(
                entry.title,
                style = publicText(16f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start, 22f * scale),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hasSub) {
                Text(
                    entry.subtitle!!,
                    style = publicText(12f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start, 16f * scale),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal enum class MomentCardKind { Upgrade, Streak }

/** 表情胶囊数据：icon 资产 + 次数（空串不显示）。 */
internal data class MomentReaction(val asset: PublicRaster, val count: String)

private val MomentBodyBg = Color(0xFFF6F8FF)
private val MomentBodyLine = Color(0xFFEEF1FA)
private val MomentLikeBg = Color(0xFFFFF0EB)
private val MomentLikeLine = Color(0xFFFFD8CC)
private val MomentLikeCount = Color(0xFFFF6B4A)
private val MomentShieldOuter = Color(0xFF3B82F6)
private val MomentShieldInner = Color(0xFF60A5FA)

/**
 * 动态卡（figma 动态卡）：40 头像 + 名 15 Bold / 时间 12；内容块 #F6F8FF 圆角 16 内描边 #EEF1FA，
 * 右侧 64 图：Upgrade=蓝盾徽带级数、Streak=火焰；底部互动行：点赞胶囊（未赞线性心 / 已赞红心 + 计数 #FF6B4A）、
 * 表情胶囊（icon + 次数）、添加表情胶囊（线性笑脸+加号）。
 */
@Composable
internal fun MomentCard(
    name: String,
    time: String,
    body: String,
    kind: MomentCardKind,
    level: String = "",
    liked: Boolean,
    likeCount: String = "",
    reactions: List<MomentReaction> = emptyList(),
    onLike: () -> Unit = {},
    onAddReaction: () -> Unit = {},
    avatar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(22f))
    Column(
        modifier
            .fillMaxWidth()
            // 阴影必须先于白底：dropShadow 画在后续 background 之下，否则会把整张卡压成灰色。
            .bridgeCardShadow(shape, scale)
            .clip(shape)
            .background(qlutchSurface(PublicTone.white))
            .padding(start = d(14f), end = d(14f), top = d(14f), bottom = d(12f)),
        verticalArrangement = Arrangement.spacedBy(d(10f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
            Box(Modifier.size(d(40f)).clip(CircleShape)) { avatar() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(1f))) {
                Text(name, style = publicText(15f * scale, qlutchInk(PublicTone.ink), PublicBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(time, style = publicText(12f * scale, qlutchMuted(PublicTone.muted), PublicRegular), maxLines = 1)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(d(16f)))
                .background(MomentBodyBg)
                .border(1.dp, qlutchBorder(MomentBodyLine), RoundedCornerShape(d(16f)))
                .padding(horizontal = d(14f), vertical = d(16f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(8f)),
        ) {
            Text(
                body,
                style = publicText(18f * scale, PublicTone.ink, PublicBold, TextAlign.Start, 24f * scale),
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.size(d(64f))) {
                when (kind) {
                    MomentCardKind.Upgrade -> MomentShield(level, scale)
                    MomentCardKind.Streak -> PublicRasterImage(PublicRaster.Flame, Modifier.fillMaxSize())
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            MomentChip(
                onClick = onLike,
                container = if (liked) MomentLikeBg else qlutchSurface(PublicTone.white),
                line = if (liked) MomentLikeLine else qlutchBorder(PublicTone.line),
                scale = scale,
            ) {
                Box(Modifier.size(d(24f)), contentAlignment = Alignment.Center) {
                    if (liked) {
                        PublicRasterImage(PublicRaster.HeartRed, Modifier.fillMaxSize())
                    } else {
                        PublicIconMark(PublicIcon.Heart, Modifier.fillMaxSize(), tint = qlutchInk(PublicTone.ink))
                    }
                }
                if (likeCount.isNotEmpty()) {
                    Text(likeCount, style = publicText(12f * scale, MomentLikeCount, PublicBold), maxLines = 1)
                }
            }
            reactions.forEach { reaction ->
                MomentChip(container = qlutchSurface(PublicTone.white), line = qlutchBorder(PublicTone.line), scale = scale, onClick = {}) {
                    Box(Modifier.size(d(24f)), contentAlignment = Alignment.Center) {
                        PublicRasterImage(reaction.asset, Modifier.fillMaxSize())
                    }
                    if (reaction.count.isNotEmpty()) {
                        Text(reaction.count, style = publicText(12f * scale, qlutchInk(PublicTone.ink), PublicBold), maxLines = 1)
                    }
                }
            }
            MomentChip(container = qlutchSurface(PublicTone.white), line = qlutchBorder(PublicTone.line), scale = scale, onClick = onAddReaction) {
                // 动态卡 figma 的添加表情图标是 24 画布（弧 17.5 + 右上加号越出 18 框），chip 内容高正好 24。
                Box(Modifier.size(d(24f))) {
                    PublicIconMark(PublicIcon.AddReaction, Modifier.fillMaxSize(), tint = qlutchInk(PublicTone.ink))
                }
            }
        }
    }
}

/** 互动行胶囊：高 36、圆角 18、横 12 纵 6、icon/文字 gap 4、内描边 1.5。 */
@Composable
private fun MomentChip(
    container: Color,
    line: Color,
    scale: Float,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        Modifier
            .height(d(36f))
            .clip(RoundedCornerShape(d(18f)))
            .background(container)
            .border(d(1.5f), line, RoundedCornerShape(d(18f)))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = d(12f), vertical = d(6f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(4f)),
        content = content,
    )
}

/** 升级蓝盾徽（figma svgs/fng7bl #3B82F6 + 76zopj #60A5FA 35%）+ 级数，64 框。 */
@Composable
private fun MomentShield(level: String, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    Canvas(Modifier.size(d(64f))) {
        val k = size.width / 64f
        translate(8f * k, 4f * k) {
            drawPath(
                Path().apply {
                    moveTo(24f * k, 0f)
                    lineTo(48f * k, 10.5f * k)
                    lineTo(48f * k, 28.5f * k)
                    cubicTo(48f * k, 41.2f * k, 37.6f * k, 51.6f * k, 24f * k, 56.5f * k)
                    cubicTo(10.4f * k, 51.6f * k, 0f, 41.2f * k, 0f, 28.5f * k)
                    lineTo(0f, 10.5f * k)
                    close()
                },
                MomentShieldOuter,
            )
        }
        translate(12f * k, 8.2f * k) {
            drawPath(
                Path().apply {
                    moveTo(20f * k, 0f)
                    lineTo(40f * k, 8f * k)
                    lineTo(40f * k, 24f * k)
                    cubicTo(40f * k, 34.6f * k, 31.4f * k, 43.4f * k, 20f * k, 47.6f * k)
                    cubicTo(8.6f * k, 43.4f * k, 0f, 34.6f * k, 0f, 24f * k)
                    lineTo(0f, 8f * k)
                    close()
                },
                MomentShieldInner.copy(alpha = 0.35f),
            )
        }
    }
    Box(Modifier.size(d(64f)), contentAlignment = Alignment.Center) {
        Text(level, style = publicText(18f * scale, Color.White, PublicBold), maxLines = 1)
    }
}



/** ListRow+Mine 的 ⋮：竖排 3 点（Ø [dot]、点距 [pitch]，附件实测 3.8 / 5.9），居中绘制。 */
@Composable
internal fun PackMoreDots(
    tint: Color,
    dot: Dp,
    pitch: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val r = dot.toPx() / 2f
        val gap = pitch.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(tint, radius = r, center = Offset(cx, cy - gap))
        drawCircle(tint, radius = r, center = Offset(cx, cy))
        drawCircle(tint, radius = r, center = Offset(cx, cy + gap))
    }
}

/**
 * 好友挑战 · 主动发起卡（参考首页「Challenge friends」首卡，附件实测）：
 * 白卡 292×161 r24；上排头像 50.1（右下在线绿点 Ø11）+ 姓名 16 bold / 学校 15 muted / 知识包 15 muted；
 * 底部 [开打] 描边胶囊（摇杆图标，211.4×40.24）+ [挥手] 圆钮 Ø40.24，间距 8.4，内边距 左右 16 / 上 24 / 下 16。
 */
@Composable
internal fun ChallengeFriendCard(
    name: String,
    school: String,
    packName: String,
    onCta: () -> Unit,
    onWave: () -> Unit,
    avatar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    online: Boolean = true,
    ctaLabel: String = "开打",
    scale: Float = 1f,
    widthPx: Float = 292f,
    matchParentWidth: Boolean = false,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(24f))
    val widthMod = if (matchParentWidth) Modifier.fillMaxWidth() else Modifier.width(d(widthPx))
    Box(
        modifier
            .then(widthMod)
            .height(d(161f))
            .bridgeCardShadow(shape, scale)
            .clip(shape)
            .background(qlutchSurface(PublicTone.white)),
    ) {
        Column(
            Modifier.fillMaxSize().padding(start = d(16f), end = d(16f), top = d(24f), bottom = d(16f)),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(d(12f))) {
                Box(Modifier.size(d(50.1f))) {
                    Box(Modifier.fillMaxSize().clip(CircleShape)) { avatar() }
                    if (online) {
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(d(11f))
                                .clip(CircleShape)
                                .background(PublicTone.green)
                                .border(d(1.5f), PublicTone.white, CircleShape),
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(2f))) {
                    Text(name, style = publicText(16f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(school, style = publicText(15f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(packName, style = publicText(15f * scale, qlutchMuted(PublicTone.muted), PublicRegular, TextAlign.Start), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8.4f))) {
                ActionButton(
                    type = ActionButtonType.Secondary,
                    label = ctaLabel,
                    onClick = onCta,
                    scale = scale,
                    widthPx = 211.4f,
                    showEdge = true,
                    heightPx = 40.24f,
                    icon = { PublicRasterImage(PublicRaster.Joystick, Modifier.fillMaxSize()) },
                )
                Box(
                    Modifier
                        .size(d(40.24f))
                        .clip(CircleShape)
                        .background(qlutchSurface(PublicTone.white))
                        .border(d(1.5f), qlutchBorder(PublicTone.line), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onWave,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PublicRasterImage(PublicRaster.WaveHand, Modifier.size(d(24f)))
                }
            }
        }
    }
}
