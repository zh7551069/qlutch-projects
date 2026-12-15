package cn.com.qlutch.app.shell

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.MomentReaction
import cn.com.qlutch.app.ui.MomentReactionSheet
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.PublicRasterImage
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.ui.showCapsule
import cn.com.qlutch.app.home.HomeDockMetrics
import cn.com.qlutch.app.home.SavedSchool

@Composable
internal fun MeHomePage(
    accessToken: String,
    bottomInset: Dp,
    versionName: String,
    versionCode: String,
    onDockHidden: (Boolean) -> Unit,
    onAuthExpired: (String) -> Unit = {},
    openSettingsToken: Int = 0,
) {
    var account by remember { mutableStateOf(ShellAccount.empty()) }
    var tab by remember { mutableStateOf(MeTab.Activity) }
    var place by remember { mutableStateOf(MePlace.Root) }
    LaunchedEffect(openSettingsToken) {
        if (openSettingsToken > 0) place = MePlace.Settings
    }
    var sheet by remember { mutableStateOf(MeSheet.None) }
    var typeSize by remember { mutableStateOf(TypeSize.Default) }
    var locale by remember { mutableStateOf("") }
    var localeTouched by remember { mutableStateOf(false) }
    var sound by remember { mutableStateOf(true) }
    var music by remember { mutableStateOf(true) }
    var haptic by remember { mutableStateOf(true) }
    var dnd by remember { mutableStateOf(false) }
    var mailNotice by remember { mutableStateOf(false) }
    var reviewNotice by remember { mutableStateOf(false) }
    var packPublic by remember { mutableStateOf(false) }
    var privatePage by remember { mutableStateOf(false) }
    var country by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var forgotBanner by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var schoolName by remember(accessToken) { mutableStateOf(SavedSchool.read(context, accessToken)) }
    var showWordmark by remember { mutableStateOf(true) }
    var deleteText by remember { mutableStateOf("") }
    val density = LocalDensity.current
    val dockPad = if (MeHomeRules.hidesDock(place)) bottomInset else HomeDockMetrics.footerHeight() + bottomInset
    LaunchedEffect(place) { onDockHidden(MeHomeRules.hidesDock(place)) }
    DisposableEffect(Unit) { onDispose { onDockHidden(false) } }
    DisposableEffect(accessToken) {
        val worker = Thread {
            val next = loadShellAccount(accessToken)
            Handler(Looper.getMainLooper()).post {
                val expired = next.authMessage
                if (!expired.isNullOrEmpty()) {
                    onAuthExpired(expired)
                    return@post
                }
                account = next
                if (!localeTouched) locale = next.locale
            }
        }
        worker.start()
        onDispose { worker.interrupt() }
    }
    val pending = { showCapsule(ShellCopy.pending) }
    CompositionScale(density, MeHomeRules.typeScale(typeSize)) {
        Box(Modifier.fillMaxSize().background(ShellTone.page)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = dockPad + if (MeHomeRules.showsPlus(place)) 88.dp else 24.dp),
            ) {
                when (place) {
                    MePlace.Root -> RootBody(account, accessToken, tab, { tab = it }, { place = MePlace.Notice }, { place = MePlace.Edit }, { place = MePlace.Settings }, pending)
                    MePlace.Notice -> MePageWidth { width -> NoticeBody(width, { place = MePlace.Root }, pending) }
                    MePlace.Edit -> MePageWidth { width ->
                        EditBody(
                            width,
                            account,
                            privatePage,
                            country,
                            grade,
                            schoolName,
                            { privatePage = it },
                            { place = MePlace.Root },
                            { sheet = it },
                            {
                                SavedSchool.clear(context, accessToken)
                                schoolName = ""
                            },
                        )
                    }
                    MePlace.Settings -> MePageWidth { width ->
                        SettingsBody(
                            width,
                            localeLabel = MeHomeRules.localeLabel(locale),
                            typeLabel = MeHomeRules.typeLabel(typeSize),
                            sound = sound,
                            music = music,
                            haptic = haptic,
                            dnd = dnd,
                            mailNotice = mailNotice,
                            reviewNotice = reviewNotice,
                            packPublic = packPublic,
                            onSound = { sound = it },
                            onMusic = { music = it },
                            onHaptic = { haptic = it },
                            onDnd = { dnd = it },
                            onMail = { mailNotice = it },
                            onReview = { reviewNotice = it },
                            onPublic = { packPublic = it },
                            onBack = { place = MePlace.Root },
                            onLanguage = { sheet = MeSheet.Language },
                            onType = { sheet = MeSheet.Type },
                            onContact = { place = MePlace.Contact },
                            onAccount = { place = MePlace.Account },
                            onSecurity = { place = MePlace.Security },
                            onDelete = { sheet = MeSheet.Delete },
                            onPending = pending,
                        )
                    }
                    MePlace.Contact -> MePageWidth { width -> ContactBody(width, { place = MePlace.Settings }, pending) }
                    MePlace.Account -> MePageWidth { width -> AccountBody(width, account.userId, versionName, versionCode, { place = MePlace.Settings }, { place = MePlace.Creator }, pending) }
                    MePlace.Creator -> MePageWidth { width -> CreatorBody(width, showWordmark, MeHomeRules.typeLabel(typeSize), { showWordmark = it }, { sheet = MeSheet.Type }, { place = MePlace.Account }, pending) }
                    MePlace.Security -> MePageWidth { width ->
                        SecurityBody(
                            width,
                            account.regionCode,
                            bound = false,
                            forgotBanner = forgotBanner,
                            onBanner = { forgotBanner = it },
                            { place = MePlace.Settings },
                            { sheet = it },
                            pending,
                        )
                    }
                    MePlace.SecurityBound -> MePageWidth { width ->
                        SecurityBody(
                            width,
                            account.regionCode,
                            bound = true,
                            forgotBanner = forgotBanner,
                            onBanner = { forgotBanner = it },
                            { place = MePlace.Security },
                            { sheet = it },
                            pending,
                        )
                    }
                    else -> Unit
                }
            }
            if (MeHomeRules.showsPlus(place)) {
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = dockPad + 12.dp)) {
                    PageFab(pending)
                }
            }
            if (sheet != MeSheet.None) {
                SheetHost(
                    sheet = sheet,
                    account = account,
                    locale = locale,
                    typeSize = typeSize,
                    country = country,
                    grade = grade,
                    deleteText = deleteText,
                    onCountry = { country = it },
                    onGrade = { grade = it },
                    onDeleteText = { deleteText = it },
                    onLocale = { localeTouched = true; locale = it },
                    onType = { typeSize = it },
                    onSchool = { name ->
                        SavedSchool.write(context, accessToken, name)
                        schoolName = SavedSchool.read(context, accessToken)
                        sheet = MeSheet.None
                    },
                    onClose = { sheet = MeSheet.None },
                    onPending = pending,
                    onSent = { sheet = MeSheet.EmailSent },
                    onForgotBanner = {
                        forgotBanner = true
                        sheet = MeSheet.None
                    },
                )
            }
        }
    }
}

@Composable
private fun CompositionScale(density: Density, scale: Float, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * scale),
        content = content,
    )
}

@Composable
private fun RootBody(
    account: ShellAccount,
    accessToken: String,
    tab: MeTab,
    onTab: (MeTab) -> Unit,
    onNotice: () -> Unit,
    onEdit: () -> Unit,
    onSettings: () -> Unit,
    onPending: () -> Unit,
) {
    val context = LocalContext.current
    val remembered = SavedMeAvatar.read(context, accessToken)
    val face = MeHomeRules.displayedAvatar(account.avatarSlug, account.userId, remembered)
    LaunchedEffect(account.userId, account.avatarSlug, accessToken) {
        if (account.userId.isNotEmpty() && MeHomeRules.knownAvatarSlug(account.avatarSlug) == null) {
            SavedMeAvatar.remember(context, accessToken, MeHomeRules.assignedAvatar(account.userId))
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val rawWidth = maxWidth.value
        val contentWidth = meDesignDp(MeDynamicSpec.designWidthDp.toFloat(), rawWidth)
        // Within the 430 cap, use the parent width so float rounding cannot overflow it.
        val columnWidth = if (contentWidth + 0.05f >= rawWidth) maxWidth else contentWidth.dp
        Column(
            Modifier
                .width(columnWidth)
                .align(Alignment.TopCenter),
        ) {
            Header(account, face, contentWidth, onNotice, onSettings, onEdit, onPending)
            Tabs(tab, onTab, contentWidth)
            when (tab) {
                MeTab.Activity -> ActivityTab(onPending, contentWidth)
                MeTab.Data -> DataTab(account.coins, onPending, contentWidth)
                MeTab.Packs -> PacksTab(onPending, contentWidth)
                MeTab.School -> SchoolTab(contentWidth, onPending)
            }
        }
    }
}

/** 二级页（通知/编辑/设置…）的 390 设计稿宽度包裹，与 RootBody 同一换算。 */
@Composable
private fun MePageWidth(content: @Composable (Float) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val rawWidth = maxWidth.value
        val contentWidth = meDesignDp(MeDynamicSpec.designWidthDp.toFloat(), rawWidth)
        val columnWidth = if (contentWidth + 0.05f >= rawWidth) maxWidth else contentWidth.dp
        Box(Modifier.width(columnWidth).align(Alignment.TopCenter)) {
            content(contentWidth)
        }
    }
}

@Composable
private fun MeCircleIcon(
    kind: CircleIconKind,
    description: String,
    contentWidthDp: Float,
    onClick: () -> Unit,
) {
    CircleIconButton(
        onClick = onClick,
        scale = meDesignDp(1f, contentWidthDp),
        modifier = Modifier.semantics { contentDescription = description },
        icon = { CircleIconMark(kind, Modifier.fillMaxSize()) },
    )
}

@Composable
private fun Header(
    account: ShellAccount,
    face: String,
    contentWidthDp: Float,
    onNotice: () -> Unit,
    onSettings: () -> Unit,
    onEdit: () -> Unit,
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
            .padding(top = px(MeDynamicSpec.nickTopDp.toFloat()))
            .height(px(MeDynamicSpec.iconButtonDp.toFloat())),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            account.nickname,
            style = MeDynamicType.nick(contentWidthDp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = px(MeDynamicSpec.iconGapDp.toFloat())),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.iconGapDp.toFloat()))) {
            MeCircleIcon(CircleIconKind.Search, "查找", contentWidthDp, onPending)
            MeCircleIcon(CircleIconKind.Bell, "通知", contentWidthDp, onNotice)
            MeCircleIcon(CircleIconKind.Settings, "设置", contentWidthDp, onSettings)
        }
    }
    Row(
        Modifier.padding(
            start = px(MeDynamicSpec.pageInsetDp.toFloat()),
            top = px(MeDynamicSpec.avatarTopGapDp.toFloat()),
        ),
    ) {
        Box(Modifier.requiredSize(px(MeDynamicSpec.avatarDp.toFloat()))) {
            ZooFace(face, px(MeDynamicSpec.avatarDp.toFloat()), rememberQuietClick(onEdit))
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = px(MeDynamicSpec.avatarDotXDp.toFloat()),
                        y = px(MeDynamicSpec.avatarDotYDp.toFloat()),
                    )
                    .size(px(MeDynamicSpec.avatarDotDp.toFloat()))
                    .clip(CircleShape)
                    .background(MeDynamicTone.dot)
                    .border(px(MeDynamicSpec.avatarDotRingDp.toFloat()), ShellTone.page, CircleShape),
            )
        }
        Column(
            Modifier.padding(
                start = px(MeDynamicSpec.metaStartDp.toFloat()),
                top = px(MeDynamicSpec.metaTopDp.toFloat()),
            ),
            verticalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.metaGapDp.toFloat())),
        ) {
            val school = MeHomeRules.headerSchoolLine()
            val follow = MeHomeRules.headerFollowLine()
            if (school.isNotEmpty()) Text(school, style = MeDynamicType.school(contentWidthDp))
            if (follow.isNotEmpty()) Text(follow, style = MeDynamicType.follow(contentWidthDp))
        }
    }
    Row(
        Modifier.padding(
            start = px(MeDynamicSpec.pageInsetDp.toFloat()),
            top = px(MeDynamicSpec.actionTopGapDp.toFloat()),
        ),
        horizontalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.actionGapDp.toFloat())),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MeFindFriendsButton(contentWidthDp) { ShareFlowCenter.openFind() }
        MeCircleIcon(CircleIconKind.Edit, "编辑", contentWidthDp, onEdit)
        MeCircleIcon(CircleIconKind.Share, "分享", contentWidthDp, onPending)
    }
}

@Composable
private fun Tabs(tab: MeTab, onTab: (MeTab) -> Unit, contentWidthDp: Float) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
            .padding(top = px(MeDynamicSpec.tabTopGapDp.toFloat()))
            .height(px(MeDynamicSpec.tabRowHeightDp.toFloat()))
            .drawBehind {
                val stroke = px(MeDynamicSpec.tabDividerDp.toFloat()).toPx()
                drawLine(
                    color = ShellTone.line,
                    start = Offset(0f, size.height - stroke / 2f),
                    end = Offset(size.width, size.height - stroke / 2f),
                    strokeWidth = stroke,
                )
            }
            .padding(horizontal = px(MeDynamicSpec.tabStripPadDp.toFloat())),
    ) {
        listOf(MeTab.Activity, MeTab.Data, MeTab.Packs, MeTab.School).forEachIndexed { index, item ->
            val selected = item == tab
            Box(
                rememberQuietClick { onTab(item) }.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    MeHomeRules.tabs[index],
                    style = if (selected) MeDynamicType.tabOn(contentWidthDp) else MeDynamicType.tabOff(contentWidthDp),
                )
                if (selected) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = px(MeDynamicSpec.tabUnderlineDropDp))
                            .requiredSize(
                                width = px(MeDynamicSpec.tabUnderlineWidthDp.toFloat()),
                                height = px(MeDynamicSpec.tabUnderlineHeightDp),
                            )
                            .clip(RoundedCornerShape(px(MeDynamicSpec.tabUnderlineRadiusDp.toFloat())))
                            .background(ShellTone.ink),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityTab(onPending: () -> Unit, contentWidthDp: Float) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    val scale = publicContentScale(contentWidthDp)
    val liked = remember { mutableStateListOf(false, false, false, false) }
    val picked = remember { mutableStateListOf<PublicRaster?>(null, null, null, null) }
    val removed = remember { mutableStateListOf(false, false) }
    var sheetFor by remember { mutableIntStateOf(-1) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = px(MeDynamicSpec.profileTrailDp.toFloat())),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
                .padding(top = px(MeDynamicSpec.cardTopGapDp.toFloat())),
        ) {
            Row(
                Modifier.fillMaxWidth().height(px(MeDynamicSpec.sectionHeightDp.toFloat())),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("好友（1）", style = MeDynamicType.section(contentWidthDp), modifier = Modifier.weight(1f))
                Text("查看全部", style = MeDynamicType.more(contentWidthDp), modifier = rememberQuietClick(onPending))
            }
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            MeFriendCard(contentWidthDp, onPending)
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Row(
                Modifier.fillMaxWidth().height(px(MeDynamicSpec.sectionHeightDp.toFloat())),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("排行榜", style = MeDynamicType.section(contentWidthDp), modifier = rememberQuietClick(onPending))
            }
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            MeRankCard(contentWidthDp, onPending)
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Row(
                Modifier.fillMaxWidth().height(px(MeDynamicSpec.sectionHeightDp.toFloat())),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("可能认识的人", style = MeDynamicType.section(contentWidthDp), modifier = Modifier.weight(1f))
                Text("查看全部", style = MeDynamicType.more(contentWidthDp), modifier = rememberQuietClick(onPending))
            }
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(px(8f)),
            ) {
                mePeopleMayKnow.forEachIndexed { index, person ->
                    if (!removed[index]) {
                        MePersonCard(contentWidthDp, person, onDismiss = { removed[index] = true })
                    }
                }
            }
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Row(
                Modifier.fillMaxWidth().height(px(MeDynamicSpec.sectionHeightDp.toFloat())),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("学校里的知识包", style = MeDynamicType.section(contentWidthDp), modifier = Modifier.weight(1f))
                Text("查看全部", style = MeDynamicType.more(contentWidthDp), modifier = rememberQuietClick(onPending))
            }
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(px(8f)),
            ) {
                meMiniPackCards.forEach { pack ->
                    MeMiniPackCard(contentWidthDp, pack) { onPending() }
                }
            }
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Row(
                Modifier.fillMaxWidth().height(px(MeDynamicSpec.sectionHeightDp.toFloat())),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("你的学习组", style = MeDynamicType.section(contentWidthDp), modifier = Modifier.weight(1f))
                Box(rememberQuietClick(onPending).requiredSize(px(20f)), contentAlignment = Alignment.Center) {
                    MeIconMark(MeIcon.PlusTiny, ShellTone.ink, Modifier.requiredSize(px(20f)))
                }
            }
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            MeGroupRow(contentWidthDp, onPending)
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            MeInviteCard(contentWidthDp) { ShareFlowCenter.openInvite() }
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Text("动态记录", style = MeDynamicType.section(contentWidthDp))
            Spacer(Modifier.height(px(16f)))
            Column(verticalArrangement = Arrangement.spacedBy(px(16f))) {
                MeHomeRules.moments.forEachIndexed { index, moment ->
                    MeMomentFeed(
                        contentWidthDp,
                        moment,
                        liked = liked[index],
                        reaction = picked[index],
                        onLike = { liked[index] = !liked[index] },
                        onAddReaction = { sheetFor = index },
                    )
                }
            }
        }
    }
    if (sheetFor >= 0) {
        MomentReactionSheet(
            reactions = LiveHomeRules.reactionOptions,
            onDismiss = { sheetFor = -1 },
            onPick = { asset ->
                picked[sheetFor] = asset
                sheetFor = -1
            },
            scale = scale,
        )
    }
}

/** 01 稿卡片阴影：0 7px 18px 5% + 0 1px 3px 3% + 1px 发丝描边。 */
private fun Modifier.meFeedCard(contentWidthDp: Float, radius: Float): Modifier {
    val px = { designPx: Float -> meDesignDp(designPx, contentWidthDp).dp }
    val shape = RoundedCornerShape(px(radius))
    return this
        .dropShadow(shape, Shadow(radius = px(18f), spread = 0.dp, offset = DpOffset(0.dp, px(7f)), color = Color(0x0D0F172A)))
        .dropShadow(shape, Shadow(radius = px(3f), spread = 0.dp, offset = DpOffset(0.dp, px(1f)), color = Color(0x080F172A)))
        .clip(shape)
        .border(px(1f), Color(0x0FE1E8F0), shape)
        .background(Color.White)
}

/** 排行榜卡 358×181：行1 heart-3d 我的好友/第 1 名，行2 圆徽 星 星河中学/看看你排第几。 */
@Composable
private fun MeRankCard(contentWidthDp: Float, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Box(Modifier.fillMaxWidth().height(px(181f)).meFeedCard(contentWidthDp, 18f)) {
        Row(
            rememberQuietClick(onPending)
                .fillMaxWidth()
                .height(px(90f))
                .padding(start = px(19f), end = px(18f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PublicRasterImage(PublicRaster.Heart3D, Modifier.requiredSize(px(40f)))
            Spacer(Modifier.width(px(14f)))
            Column(Modifier.weight(1f)) {
                Text("我的好友", style = MeV2Type.rowTitle(contentWidthDp))
                Text("第 1 名", style = MeV2Type.cardSub(contentWidthDp))
            }
            MeIconMark(MeIcon.RowArrow, ShellTone.ink, Modifier.requiredSize(px(8.36f), px(15.17f)))
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = px(90f))
                .fillMaxWidth()
                .height(px(1f))
                .padding(horizontal = px(16f))
                .background(ShellTone.line),
        )
        Row(
            rememberQuietClick(onPending)
                .fillMaxWidth()
                .height(px(90f))
                .padding(start = px(19f), end = px(18f))
                .offset(y = px(91f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .requiredSize(px(36f))
                    .clip(RoundedCornerShape(px(18f)))
                    .background(MeV2Tone.badgeLavender),
                contentAlignment = Alignment.Center,
            ) {
                Text("星", style = meStyle(meSc, FontWeight.Medium, 16, 20, MeV2Tone.starPurple, contentWidthDp))
            }
            Spacer(Modifier.width(px(21f)))
            Column(Modifier.weight(1f)) {
                Text("星河中学", style = MeV2Type.rowTitle(contentWidthDp))
                Text("看看你排第几", style = MeV2Type.cardSub(contentWidthDp))
            }
            MeIconMark(MeIcon.RowArrow, ShellTone.ink, Modifier.requiredSize(px(8.36f), px(15.17f)))
        }
    }
}

/** 可能认识的人卡 193×116：头像+姓名/年级、关注胶囊、右上关闭。 */
@Composable
private fun MePersonCard(contentWidthDp: Float, person: MePerson, onDismiss: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var followed by remember { mutableStateOf(false) }
    Box(Modifier.requiredSize(px(193f), px(116f)).meFeedCard(contentWidthDp, 18f)) {
        Row(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = px(16f), top = px(14f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShellImage(LiveHomeRules.portrait(person.name), Modifier.requiredSize(px(36f)).clip(CircleShape), crop = true)
            Spacer(Modifier.width(px(8f)))
            Column {
                Text(person.name, style = meStyle(meSc, FontWeight.Medium, 13, 18, ShellTone.ink, contentWidthDp))
                Text(person.grade, style = MeV2Type.noteSm(contentWidthDp))
            }
        }
        Box(
            rememberQuietClick(onDismiss)
                .align(Alignment.TopEnd)
                .padding(end = px(19f), top = px(18f))
                .requiredSize(px(11.45f)),
            contentAlignment = Alignment.Center,
        ) {
            MeIconMark(MeIcon.CloseSmall, ShellTone.muted, Modifier.fillMaxSize())
        }
        Box(
            rememberQuietClick { followed = !followed }
                .align(Alignment.BottomStart)
                .padding(start = px(16f), bottom = px(14f))
                .requiredSize(px(160f), px(40f))
                .clip(RoundedCornerShape(px(20f)))
                .background(Color.White)
                .border(px(1.5f), MeV2Tone.pillLine, RoundedCornerShape(px(20f))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (followed) "已关注" else "关注",
                style = meStyle(meSc, FontWeight.Medium, 13, 18, if (followed) ShellTone.muted else ShellTone.ink, contentWidthDp),
            )
        }
    }
}

/** 学校里的知识包横滑卡 290×95：左色条 16 + 标题/知识点数 + 作者行。 */
@Composable
private fun MeMiniPackCard(contentWidthDp: Float, pack: MeMiniPack, onOpen: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        rememberQuietClick(onOpen)
            .requiredSize(px(290f), px(95f))
            .meFeedCard(contentWidthDp, 18f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.fillMaxHeight().width(px(16f)).background(pack.bar))
        Column(Modifier.weight(1f).fillMaxHeight().padding(start = px(14f), top = px(16f), bottom = px(16f))) {
            Text(pack.title, style = meStyle(meSc, FontWeight.Medium, 16, 20, ShellTone.ink, contentWidthDp))
            Text(pack.meta, style = MeV2Type.cardSub(contentWidthDp))
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(6f))) {
                ShellImage(LiveHomeRules.portrait(pack.author), Modifier.requiredSize(px(18f)).clip(CircleShape), crop = true)
                Text(pack.author, style = MeV2Type.tinyInk(contentWidthDp))
            }
        }
        Spacer(Modifier.width(px(16f)))
    }
}

/** 你的学习组行卡 358×91：组头像 + 周末温习组/还没有消息 + 右箭头。 */
@Composable
private fun MeGroupRow(contentWidthDp: Float, onOpen: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        rememberQuietClick(onOpen)
            .fillMaxWidth()
            .height(px(91f))
            .meFeedCard(contentWidthDp, 18f)
            .padding(horizontal = px(16f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PublicRasterImage(PublicRaster.StudyGroup, Modifier.requiredSize(px(36f)).clip(CircleShape))
        Spacer(Modifier.width(px(12f)))
        Column(Modifier.weight(1f)) {
            Text("周末温习组", style = MeV2Type.rowTitle(contentWidthDp))
            Text("还没有消息", style = MeV2Type.cardSub(contentWidthDp))
        }
        MeIconMark(MeIcon.RowArrow, ShellTone.ink, Modifier.requiredSize(px(8.36f), px(15.17f)))
    }
}

/** 动态记录 feed 卡 229 高：头像行 + 成就内卡 93（盾牌/火焰）+ 回应行。 */
@Composable
private fun MeMomentFeed(
    contentWidthDp: Float,
    moment: MeHomeRules.Moment,
    liked: Boolean,
    reaction: PublicRaster?,
    onLike: () -> Unit,
    onAddReaction: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Box(Modifier.fillMaxWidth().height(px(229f)).meFeedCard(contentWidthDp, 18f)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = px(16f))
                .padding(top = px(16f), bottom = px(27f)),
        ) {
            Row(Modifier.fillMaxWidth().height(px(36f)), verticalAlignment = Alignment.CenterVertically) {
                ShellImage(LiveHomeRules.portrait(moment.name), Modifier.requiredSize(px(36f)).clip(CircleShape), crop = true)
                Spacer(Modifier.width(px(8f)))
                Column {
                    Text(moment.name, style = MeV2Type.feedName(contentWidthDp))
                    Text(moment.whenLabel, style = MeV2Type.feedTime(contentWidthDp))
                }
            }
            Spacer(Modifier.height(px(12f)))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(px(93f))
                    .clip(RoundedCornerShape(px(18f)))
                    .background(Color.White)
                    .border(px(1f), MeV2Tone.pillLine.copy(alpha = 0.55f), RoundedCornerShape(px(18f))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    moment.title,
                    style = MeV2Type.feedTitle(contentWidthDp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = px(16f)),
                )
                if (moment.mark.isNotEmpty()) {
                    Box(Modifier.requiredSize(px(60f), px(70f))) {
                        PublicRasterImage(PublicRaster.ShieldBlue, Modifier.fillMaxSize())
                        Text(
                            moment.mark,
                            style = meStyle(meSc, FontWeight.SemiBold, 16, 20, Color.White, contentWidthDp),
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = px(20f)),
                        )
                    }
                    Spacer(Modifier.width(px(16f)))
                } else {
                    PublicRasterImage(PublicRaster.Flame, Modifier.requiredSize(px(60f)))
                    Spacer(Modifier.width(px(16f)))
                }
            }
            Spacer(Modifier.height(px(17f)))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(8f))) {
                Box(
                    rememberQuietClick(onLike)
                        .requiredSize(px(41f), px(28f))
                        .clip(RoundedCornerShape(px(14f)))
                        .background(MeV2Tone.pillLine),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(3f))) {
                        Text("❤", style = meStyle(meSc, FontWeight.Normal, 11, 12, MeV2Tone.heartRed, contentWidthDp))
                        val count = LiveHomeRules.localLikeCount(liked)
                        if (count.isNotEmpty()) {
                            Text(count, style = meStyle(meSc, FontWeight.Medium, 11, 15, ShellTone.ink, contentWidthDp))
                        }
                    }
                }
                if (reaction != null) {
                    Box(
                        Modifier
                            .requiredSize(px(41f), px(28f))
                            .clip(RoundedCornerShape(px(14f)))
                            .background(MeV2Tone.pillLine),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(3f))) {
                            PublicRasterImage(reaction, Modifier.requiredSize(px(16f)))
                            Text("1", style = meStyle(meSc, FontWeight.Medium, 11, 15, ShellTone.ink, contentWidthDp))
                        }
                    }
                }
                Box(
                    rememberQuietClick(onAddReaction)
                        .requiredSize(px(40f), px(28f))
                        .clip(RoundedCornerShape(px(14f)))
                        .background(Color.White)
                        .border(px(1.5f), MeV2Tone.pillLine, RoundedCornerShape(px(14f))),
                    contentAlignment = Alignment.Center,
                ) {
                    MeIconMark(MeIcon.Smile, ShellTone.ink, Modifier.requiredSize(px(24f)))
                }
            }
        }
    }
}

@Composable
private fun DataTab(coins: Long?, onPending: () -> Unit, contentWidthDp: Float) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
            .padding(top = px(12f)),
        verticalArrangement = Arrangement.spacedBy(px(12f)),
    ) {
        // 等级/金币卡 358×136 r22 双列。
        Box(Modifier.fillMaxWidth().height(px(136f)).meFeedCard(contentWidthDp, 22f)) {
            Row(Modifier.fillMaxSize().padding(px(16f)), horizontalArrangement = Arrangement.spacedBy(px(16f))) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.requiredSize(px(48f), px(56f))) {
                            PublicRasterImage(PublicRaster.ShieldBlue, Modifier.fillMaxSize())
                            Text(
                                "7",
                                style = meStyle(meSc, FontWeight.Bold, 16, 20, Color.White, contentWidthDp),
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = px(13f)),
                            )
                        }
                        Spacer(Modifier.width(px(10f)))
                        Column {
                            Text("老兵", style = MeV2Type.rowTitle(contentWidthDp))
                            Text("等级 7", style = MeV2Type.rowValue(contentWidthDp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .height(px(36f))
                            .clip(RoundedCornerShape(px(18f)))
                            .background(MeV2Tone.mintChip)
                            .padding(horizontal = px(12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            MeHomeRules.experienceText(),
                            style = meStyle(meSc, FontWeight.Bold, 14, 20, Color(0xFF00BFA6), contentWidthDp),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PublicRasterImage(PublicRaster.Coin, Modifier.requiredSize(px(40f)))
                        Spacer(Modifier.width(px(10f)))
                        Column {
                            val coinText = coins?.let { MeHomeRules.coinsText(it) }?.takeIf { it.isNotEmpty() } ?: "0"
                            Text(coinText, style = meStyle(meSc, FontWeight.Bold, 20, 24, ShellTone.ink, contentWidthDp))
                            Text("金币", style = MeV2Type.rowValue(contentWidthDp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        rememberQuietClick(onPending)
                            .height(px(36f))
                            .clip(RoundedCornerShape(px(18f)))
                            .background(Color.White)
                            .border(px(1.5f), ShellTone.line, RoundedCornerShape(px(18f)))
                            .padding(horizontal = px(12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("商店", style = meStyle(meSc, FontWeight.Bold, 14, 20, ShellTone.ink, contentWidthDp))
                    }
                }
            }
        }
        // 新芽联赛横幅 358×72 r20 紫渐变。
        Row(
            rememberQuietClick(onPending)
                .fillMaxWidth()
                .height(px(72f))
                .clip(RoundedCornerShape(px(20f)))
                .drawBehind { meV2BannerGradient() }
                .padding(horizontal = px(16f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PublicRasterImage(PublicRaster.Sprout, Modifier.requiredSize(px(52f)))
            Spacer(Modifier.width(px(10f)))
            Column(Modifier.weight(1f)) {
                Text("新芽联赛", style = meStyle(meSc, FontWeight.Bold, 16, 22, Color.White, contentWidthDp))
                Spacer(Modifier.height(px(4f)))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(px(11f)))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = px(8f), vertical = px(3f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(px(4f)),
                ) {
                    MeClock(Color.White, contentWidthDp)
                    Text("剩余 6 天", style = meStyle(meSc, FontWeight.Normal, 12, 16, Color.White, contentWidthDp))
                }
            }
            MeIconMark(MeIcon.RowArrow, Color.White, Modifier.requiredSize(px(9f), px(16f)))
        }
        // 萌宠图鉴标题行 + 三卡 112×112。
        Row(Modifier.fillMaxWidth().height(px(24f)), verticalAlignment = Alignment.CenterVertically) {
            Text("萌宠图鉴", style = MeV2Type.section(contentWidthDp), modifier = Modifier.weight(1f))
            Text("查看全部", style = MeV2Type.cardSub(contentWidthDp), modifier = rememberQuietClick(onPending))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(px(10f))) {
            Box(Modifier.requiredSize(px(112f)).meFeedCard(contentWidthDp, 18f), contentAlignment = Alignment.Center) {
                Box(Modifier.requiredSize(px(88f))) {
                    MeProgressRing(0.75f, contentWidthDp, modifier = Modifier.requiredSize(px(88f)))
                    PublicRasterImage(PublicRaster.PetEgg, Modifier.requiredSize(px(80f)).align(Alignment.Center))
                }
            }
            Box(Modifier.requiredSize(px(112f)).meFeedCard(contentWidthDp, 18f), contentAlignment = Alignment.Center) {
                PublicRasterImage(PublicRaster.PetDolphin, Modifier.requiredSize(px(88f)))
            }
            Box(Modifier.requiredSize(px(112f)).meFeedCard(contentWidthDp, 18f), contentAlignment = Alignment.Center) {
                PublicRasterImage(PublicRaster.PetDeer, Modifier.requiredSize(px(88f)))
            }
        }
    }
}

@Composable
private fun PacksTab(onPending: () -> Unit, contentWidthDp: Float) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
            .padding(top = px(12f)),
        verticalArrangement = Arrangement.spacedBy(px(10f)),
    ) {
        MeHomeRules.demoPacks.forEachIndexed { index, pack ->
            val tint = mePackBars[index % mePackBars.size]
            val progress = mePackProgress[index % mePackProgress.size]
            Row(
                rememberQuietClick { if (!MeHomeRules.demoPackOpensPage(pack)) onPending() }
                    .fillMaxWidth()
                    .height(px(76f))
                    .meFeedCard(contentWidthDp, 18f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.fillMaxHeight().width(px(8f)).background(tint))
                Spacer(Modifier.width(px(14f)))
                Column(Modifier.weight(1f)) {
                    Text(pack.title, style = MeV2Type.rowTitle(contentWidthDp))
                    Spacer(Modifier.height(px(2f)))
                    Text(pack.cards, style = MeV2Type.cardSub(contentWidthDp))
                }
                MeDots(ShellTone.ink, Modifier.requiredSize(px(22f)))
                Spacer(Modifier.width(px(8f)))
                MeProgressRing(progress, contentWidthDp, modifier = Modifier.requiredSize(px(28f)))
                Spacer(Modifier.width(px(16f)))
            }
        }
    }
}

@Composable
private fun SchoolTab(contentWidthDp: Float, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    if (!MeHomeRules.schoolHasAccountData()) {
        Box(Modifier.fillMaxWidth().padding(top = px(80f)), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(px(16f)),
            ) {
                PublicRasterImage(PublicRaster.EmptySpiral, Modifier.requiredSize(px(120f)))
                Text("还没有学校", style = MeV2Type.emptyTitle(contentWidthDp))
            }
        }
    } else {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
                .padding(top = px(12f)),
            verticalArrangement = Arrangement.spacedBy(px(10f)),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(px(44f))
                    .meFeedCard(contentWidthDp, 22f)
                    .padding(horizontal = px(14f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PublicRasterImage(PublicRaster.Flame, Modifier.requiredSize(px(22f)))
                Spacer(Modifier.width(px(8f)))
                Text("在星河中学很受欢迎", style = MeV2Type.hotPill(contentWidthDp))
            }
            meSchoolHotPacks.forEach { pack ->
                Row(
                    rememberQuietClick(onPending)
                        .fillMaxWidth()
                        .height(px(92f))
                        .meFeedCard(contentWidthDp, 18f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.fillMaxHeight().width(px(8f)).background(pack.bar))
                    Column(Modifier.weight(1f).fillMaxHeight().padding(start = px(14f), top = px(14f), bottom = px(14f))) {
                        Text(pack.title, style = MeV2Type.rowTitle(contentWidthDp))
                        Text(pack.meta, style = MeV2Type.cardSub(contentWidthDp))
                        Spacer(Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(6f))) {
                            if (pack.author == null) {
                                Text("by 官方", style = MeV2Type.authorNote(contentWidthDp))
                            } else {
                                ShellImage(LiveHomeRules.portrait(pack.author), Modifier.requiredSize(px(18f)).clip(CircleShape), crop = true)
                                Text(pack.author, style = MeV2Type.authorNote(contentWidthDp))
                            }
                        }
                    }
                    MeDots(ShellTone.ink, Modifier.requiredSize(px(22f)))
                    Spacer(Modifier.width(px(16f)))
                }
            }
        }
    }
}

@Composable
private fun NoticeBody(contentWidthDp: Float, onBack: () -> Unit, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeNavBar("通知", contentWidthDp, onBack)
    Spacer(Modifier.height(px(8f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            Row(
                Modifier.fillMaxWidth().height(px(92f)).padding(horizontal = px(16f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PublicRasterImage(PublicRaster.Tiger, Modifier.requiredSize(px(48f)).clip(CircleShape))
                Spacer(Modifier.width(px(12f)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(px(2f))) {
                    Row {
                        Text("阿哲", style = MeV2Type.noticeName(contentWidthDp))
                        Text(" 想请你回关", style = MeV2Type.noticeRest(contentWidthDp))
                    }
                    Text("回关对方", style = MeV2Type.noticeNote(contentWidthDp))
                    Text("2 周前", style = MeV2Type.noticeTime(contentWidthDp))
                }
                PublicRasterImage(PublicRaster.WaveHand, Modifier.requiredSize(px(36f)))
            }
            Box(
                Modifier
                    .padding(horizontal = px(16f))
                    .fillMaxWidth()
                    .height(px(1f))
                    .background(MeV2Tone.divider),
            )
            Row(
                Modifier.fillMaxWidth().height(px(77f)).padding(horizontal = px(16f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PublicRasterImage(PublicRaster.Penguin, Modifier.requiredSize(px(48f)).clip(CircleShape))
                Spacer(Modifier.width(px(12f)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(px(2f))) {
                    Row {
                        Text("小周", style = MeV2Type.noticeName(contentWidthDp))
                        Text(" 关注了你！", style = MeV2Type.noticeRest(contentWidthDp))
                    }
                    Text("2 周前", style = MeV2Type.noticeTime(contentWidthDp))
                }
                PublicRasterImage(PublicRaster.WaveHand, Modifier.requiredSize(px(36f)))
                Spacer(Modifier.width(px(8f)))
                Box(
                    rememberQuietClick(onPending)
                        .requiredSize(px(36f))
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(px(1.5f), MeV2Tone.fieldBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    PublicRasterImage(PublicRaster.ChatBubbles, Modifier.requiredSize(px(22f)))
                }
            }
        }
    }
}

@Composable
private fun EditBody(
    contentWidthDp: Float,
    account: ShellAccount,
    privatePage: Boolean,
    country: String,
    grade: String,
    schoolName: String,
    onPrivate: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSheet: (MeSheet) -> Unit,
    onClearSchool: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeNavBar("编辑资料", contentWidthDp, onBack)
    Spacer(Modifier.height(px(12f)))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredSize(px(96f))) {
            ZooFace(account.avatarSlug, px(96f), rememberQuietClick { onSheet(MeSheet.Avatar) })
            Box(
                rememberQuietClick { onSheet(MeSheet.Avatar) }
                    .align(Alignment.BottomEnd)
                    .offset(x = px(2f), y = px(2f))
                    .requiredSize(px(32f))
                    .clip(RoundedCornerShape(px(16f)))
                    .background(Color.White)
                    .border(px(1f), Color(0x0FE1E8F0), RoundedCornerShape(px(16f))),
                contentAlignment = Alignment.Center,
            ) {
                MeCamera(ShellTone.ink, Modifier.requiredSize(px(18f)))
            }
        }
    }
    Spacer(Modifier.height(px(20f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            MeProfileRow(contentWidthDp, MeIcon.Contact, "", "姓名", account.nickname.ifBlank { "0" }) { onSheet(MeSheet.Name) }
            MeCardDivider(contentWidthDp)
            MeProfileRow(contentWidthDp, MeIcon.Info, "", "年龄", account.age.ifBlank { "0" }) { onSheet(MeSheet.Age) }
            MeCardDivider(contentWidthDp)
            MeProfileRow(contentWidthDp, null, MeHomeRules.countryFlag(country.ifBlank { "中国香港" }), "国家", country.ifBlank { "0" }) { onSheet(MeSheet.Country) }
        }
    }
    Spacer(Modifier.height(px(14f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            MeProfileRow(contentWidthDp, MeIcon.GradCap, "", "学校", schoolName.ifBlank { "0" }) { onSheet(MeSheet.School) }
            MeCardDivider(contentWidthDp)
            MeProfileRow(contentWidthDp, MeIcon.LetterA, "", "年级", grade.ifBlank { "0" }) { onSheet(MeSheet.Grade) }
        }
    }
    Spacer(Modifier.height(px(16f)))
    Box(Modifier.fillMaxWidth().padding(horizontal = px(32f))) {
        MeGhostButton("移除教育信息", contentWidthDp, Modifier.fillMaxWidth(), textColor = MeV2Tone.danger) {
            onClearSchool()
        }
    }
    Spacer(Modifier.height(px(16f)))
    Row(
        Modifier.fillMaxWidth().height(px(66f)).padding(horizontal = px(16f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .requiredSize(px(36f))
                .clip(RoundedCornerShape(px(18f)))
                .background(MeV2Tone.iconCircle),
            contentAlignment = Alignment.Center,
        ) {
            MeIconMark(MeIcon.Lock, ShellTone.ink, Modifier.requiredSize(px(18f)))
        }
        Spacer(Modifier.width(px(12f)))
        Text("私密主页", style = MeV2Type.rowTitle(contentWidthDp), modifier = Modifier.weight(1f))
        MeToggle(privatePage, onPrivate, contentWidthDp)
    }
}

@Composable
private fun MeCardDivider(contentWidthDp: Float) {
    Box(
        Modifier
            .padding(horizontal = meDesignDp(16f, contentWidthDp).dp)
            .fillMaxWidth()
            .height(meDesignDp(1f, contentWidthDp).dp)
            .background(MeV2Tone.divider),
    )
}

@Composable
private fun MeProfileRow(
    contentWidthDp: Float,
    icon: MeIcon?,
    flag: String,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(px(65f))
            .padding(horizontal = px(16f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .requiredSize(px(36f))
                    .clip(RoundedCornerShape(px(18f)))
                    .background(MeV2Tone.iconCircle),
                contentAlignment = Alignment.Center,
            ) {
                MeIconMark(icon, ShellTone.ink, Modifier.requiredSize(px(18f)))
            }
            Spacer(Modifier.width(px(12f)))
        } else if (flag.isNotEmpty()) {
            Text(flag, style = meStyle(meSc, FontWeight.Normal, 22, 26, ShellTone.ink, contentWidthDp))
            Spacer(Modifier.width(px(10f)))
        }
        Text(title, style = MeV2Type.rowTitle(contentWidthDp), modifier = Modifier.weight(1f))
        Text(value, style = MeV2Type.rowValue(contentWidthDp))
        Spacer(Modifier.width(px(10f)))
        MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.requiredSize(px(14f), px(16f)))
    }
}

@Composable
private fun SettingsBody(
    contentWidthDp: Float,
    localeLabel: String,
    typeLabel: String,
    sound: Boolean,
    music: Boolean,
    haptic: Boolean,
    dnd: Boolean,
    mailNotice: Boolean,
    reviewNotice: Boolean,
    packPublic: Boolean,
    onSound: (Boolean) -> Unit,
    onMusic: (Boolean) -> Unit,
    onHaptic: (Boolean) -> Unit,
    onDnd: (Boolean) -> Unit,
    onMail: (Boolean) -> Unit,
    onReview: (Boolean) -> Unit,
    onPublic: (Boolean) -> Unit,
    onBack: () -> Unit,
    onLanguage: () -> Unit,
    onType: () -> Unit,
    onContact: () -> Unit,
    onAccount: () -> Unit,
    onSecurity: () -> Unit,
    onDelete: () -> Unit,
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeNavBar("设置", contentWidthDp, onBack)
    Spacer(Modifier.height(px(8f)))
    MePlanCard(contentWidthDp, onPending)
    Spacer(Modifier.height(px(14f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            MeSettingRow(
                MeRowData(icon = MeIcon.Gift, title = "邀请好友", subtitle = "每邀请一位好友，即可获得 1,000 金币", onClick = { ShareFlowCenter.openInvite() }),
                contentWidthDp,
                showDivider = true,
            )
            MeSettingRow(MeRowData(icon = MeIcon.Contact, title = "联系我们", onClick = onContact), contentWidthDp, showDivider = true)
            MeSettingRow(MeRowData(icon = MeIcon.Help, title = "帮助", onClick = onPending), contentWidthDp, showDivider = true)
            MeSettingRow(MeRowData(icon = MeIcon.Discord, title = "加入我们的 Discord", onClick = onPending), contentWidthDp, showDivider = false)
        }
    }
    Spacer(Modifier.height(px(12f)))
    MeSectionLabel("账号设置", contentWidthDp)
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            val accountRows = listOf(
                MeRowData(icon = MeIcon.LetterA, title = "语言", value = localeLabel, trailing = MeTrailing.Value, onClick = onLanguage),
                MeRowData(icon = MeIcon.Speaker, title = "声音", trailing = MeTrailing.Toggle, checked = sound, onToggle = onSound),
                MeRowData(icon = MeIcon.MusicNote, title = "音乐", trailing = MeTrailing.Toggle, checked = music, onToggle = onMusic),
                MeRowData(icon = MeIcon.Vibrate, title = "触感", trailing = MeTrailing.Toggle, checked = haptic, onToggle = onHaptic),
                MeRowData(icon = MeIcon.Moon, title = "深色模式", value = "从商店解锁", trailing = MeTrailing.Value, onClick = onPending),
                MeRowData(icon = MeIcon.BellSlash, title = "免打扰", trailing = MeTrailing.Toggle, checked = dnd, onToggle = onDnd),
                MeRowData(icon = MeIcon.Envelope, title = "邮件提醒", trailing = MeTrailing.Toggle, checked = mailNotice, onToggle = onMail),
                MeRowData(icon = MeIcon.Envelope, title = "知识卡复习提醒", trailing = MeTrailing.Toggle, checked = reviewNotice, onToggle = onReview),
                MeRowData(icon = MeIcon.Broadcast, title = "知识包公开", trailing = MeTrailing.Toggle, checked = packPublic, onToggle = onPublic),
                MeRowData(icon = MeIcon.LetterA, title = "字号", value = typeLabel, trailing = MeTrailing.Value, onClick = onType),
                MeRowData(icon = MeIcon.Info, title = "账号信息", onClick = onAccount),
                MeRowData(icon = MeIcon.Lock, title = "登录与安全", onClick = onSecurity),
                MeRowData(icon = MeIcon.SignOut, title = "退出登录", onClick = onPending),
            )
            accountRows.forEachIndexed { index, row ->
                MeSettingRow(row, contentWidthDp, showDivider = index < accountRows.lastIndex)
            }
        }
    }
    Spacer(Modifier.height(px(12f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        MeSettingRow(
            MeRowData(icon = MeIcon.Trash, title = "删除账号", iconCircleBg = MeV2Tone.warnCircle, onClick = onDelete),
            contentWidthDp,
            showDivider = false,
        )
    }
    Spacer(Modifier.height(px(20f)))
    Column(
        Modifier.fillMaxWidth().padding(bottom = px(24f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(px(24f)),
    ) {
        MeFooterLink("隐私政策", contentWidthDp, onPending)
        MeFooterLink("使用条款", contentWidthDp, onPending)
        MeFooterLink("恢复购买", contentWidthDp, onPending)
    }
}

@Composable
private fun MePlanCard(contentWidthDp: Float, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Box(
        Modifier
            .padding(horizontal = px(16f))
            .fillMaxWidth()
            .height(px(248f))
            .clip(RoundedCornerShape(px(24f)))
            .mePlanGradient(),
    ) {
        PublicRasterImage(
            PublicRaster.Gamepad,
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = px(8f), end = px(16f))
                .requiredSize(px(92f)),
        )
        Column(Modifier.fillMaxSize().padding(px(16f))) {
            Text("当前方案", style = MeV2Type.planKicker(contentWidthDp))
            Spacer(Modifier.height(px(4f)))
            Text("基础版", style = MeV2Type.planTitle(contentWidthDp))
            Spacer(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(px(6f))) {
                MePlanLine("知识卡、知识包和测验不限量", contentWidthDp)
                MePlanLine("测验中失去 15 颗专注心，会进入 10 分钟冷却", contentWidthDp)
                MePlanLine("每日 AI 建议和加题次数有限", contentWidthDp)
            }
            Spacer(Modifier.height(px(14f)))
            Row(
                rememberQuietClick(onPending)
                    .fillMaxWidth()
                    .height(px(48f))
                    .clip(RoundedCornerShape(px(24f)))
                    .background(MeV2Tone.navy),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(px(8f), Alignment.CenterHorizontally),
            ) {
                PublicRasterImage(PublicRaster.Rocket, Modifier.requiredSize(px(22f)))
                Text("试用无限版", style = MeV2Type.button(contentWidthDp))
            }
        }
    }
}

@Composable
private fun MePlanLine(text: String, contentWidthDp: Float) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(8f))) {
        MeCheckBadge(contentWidthDp)
        Text(text, style = MeV2Type.planLine(contentWidthDp))
    }
}

@Composable
private fun MeFooterLink(label: String, contentWidthDp: Float, onClick: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Text(
        label,
        style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.ink, contentWidthDp),
        modifier = rememberQuietClick(onClick).padding(vertical = px(4f)),
    )
}

@Composable
private fun ContactBody(contentWidthDp: Float, onBack: () -> Unit, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var email by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    MeNavBar("联系", contentWidthDp, onBack)
    Spacer(Modifier.height(px(8f)))
    Text("联系我们", style = MeV2Type.bigTitle(contentWidthDp), modifier = Modifier.padding(horizontal = px(16f)))
    Spacer(Modifier.height(px(6f)))
    Text(
        "我们很想听到你的声音。欢迎把反馈、问题或建议发给我们。",
        style = MeV2Type.body(contentWidthDp),
        modifier = Modifier.padding(horizontal = px(16f)),
    )
    Spacer(Modifier.height(px(20f)))
    Text("你的邮箱", style = MeV2Type.labelSm(contentWidthDp), modifier = Modifier.padding(horizontal = px(16f)))
    Spacer(Modifier.height(px(8f)))
    MeField(email, "请输入邮箱地址", contentWidthDp, Modifier.padding(horizontal = px(16f)), onValue = { email = it })
    Spacer(Modifier.height(px(12f)))
    Text("你的留言", style = MeV2Type.labelSm(contentWidthDp), modifier = Modifier.padding(horizontal = px(16f)))
    Spacer(Modifier.height(px(8f)))
    MeField(
        note,
        "把你想说的写在这里…",
        contentWidthDp,
        Modifier.padding(horizontal = px(16f)),
        gray = false,
        heightDp = 140f,
        singleLine = false,
        onValue = { note = it },
    )
    Spacer(Modifier.height(px(16f)))
    MePrimaryButton("发送留言", contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        onPending()
    }
}

@Composable
private fun AccountBody(
    contentWidthDp: Float,
    userId: String,
    versionName: String,
    versionCode: String,
    onBack: () -> Unit,
    onCreator: () -> Unit,
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeNavBar("账号信息", contentWidthDp, onBack)
    Spacer(Modifier.height(px(8f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        MeSettingRow(MeRowData(icon = MeIcon.Ticket, title = "创作者设置", onClick = onCreator), contentWidthDp, showDivider = false)
    }
    Spacer(Modifier.height(px(12f)))
    MeSectionLabel("应用信息", contentWidthDp)
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            val rows = meAppInfoRows(userId, versionName, versionCode)
            rows.forEachIndexed { index, row ->
                MeInfoRow(contentWidthDp, row, onPending)
                if (index < rows.lastIndex) MeCardDivider(contentWidthDp)
            }
        }
    }
    Spacer(Modifier.height(px(20f)))
}

@Composable
private fun MeInfoRow(contentWidthDp: Float, row: MeInfoRow, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        Modifier.fillMaxWidth().height(px(52f)).padding(horizontal = px(16f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(row.key, style = MeV2Type.infoKey(contentWidthDp), modifier = Modifier.weight(1f))
        if (row.action) {
            Text(
                row.value,
                style = meStyle(meSc, FontWeight.Bold, 14, 20, ShellTone.ink, contentWidthDp),
                modifier = rememberQuietClick(onPending),
            )
        } else {
            Text(row.value, style = MeV2Type.infoValue(contentWidthDp))
        }
    }
}

@Composable
private fun CreatorBody(
    contentWidthDp: Float,
    showWordmark: Boolean,
    typeLabel: String,
    onWordmark: (Boolean) -> Unit,
    onType: () -> Unit,
    onBack: () -> Unit,
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeNavBar("创作者设置", contentWidthDp, onBack)
    Spacer(Modifier.height(px(8f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            MeSettingRow(
                MeRowData(icon = MeIcon.LetterA, title = "字号", value = typeLabel, trailing = MeTrailing.Value, onClick = onType),
                contentWidthDp,
                showDivider = true,
            )
            MeSettingRow(
                MeRowData(icon = MeIcon.WordmarkIcon, title = "显示词标", subtitle = "在答题顶栏显示 Qlutch 词标", trailing = MeTrailing.Toggle, checked = showWordmark, onToggle = onWordmark),
                contentWidthDp,
                showDivider = true,
            )
            MeSettingRow(
                MeRowData(icon = MeIcon.GradCap, title = "加入创作者学校", subtitle = "面向 UGC 创作者的非公开学校", onClick = onPending),
                contentWidthDp,
                showDivider = false,
            )
        }
    }
    Spacer(Modifier.height(px(20f)))
}

@Composable
private fun SecurityBody(
    contentWidthDp: Float,
    region: String,
    bound: Boolean,
    forgotBanner: Boolean,
    onBanner: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSheet: (MeSheet) -> Unit,
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeNavBar("登录与安全", contentWidthDp, onBack)
    if (forgotBanner) {
        Spacer(Modifier.height(px(4f)))
        MeForgotBanner(contentWidthDp) { onBanner(false) }
    }
    Spacer(Modifier.height(px(8f)))
    MeSectionLabel("手机", contentWidthDp)
    MeSecurityCard(contentWidthDp, MeIcon.Phone, region.ifBlank { "+86" }, "修改或移除", showArrow = true) {
        onSheet(MeSheet.Phone)
    }
    Spacer(Modifier.height(px(12f)))
    MeSectionLabel("邮箱", contentWidthDp)
    MeSecurityCard(
        contentWidthDp,
        MeIcon.Envelope,
        if (bound) "已绑定邮箱" else "还没有邮箱",
        if (bound) "修改" else "添加",
        showArrow = true,
    ) {
        onSheet(if (bound) MeSheet.EditEmail else MeSheet.AddEmail)
    }
    Spacer(Modifier.height(px(12f)))
    MeSectionLabel("密码", contentWidthDp)
    MeSecurityCard(
        contentWidthDp,
        MeIcon.PlusIcon,
        "密码",
        if (bound) "添加" else "请先添加邮箱",
        showArrow = bound,
    ) {
        onSheet(MeSheet.AddPassword)
    }
    Spacer(Modifier.height(px(12f)))
    MeSectionLabel("社交账号", contentWidthDp)
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            MeSocialRow(contentWidthDp, google = true) { onPending() }
            MeCardDivider(contentWidthDp)
            MeSocialRow(contentWidthDp, google = false) { onPending() }
        }
    }
    Spacer(Modifier.height(px(20f)))
}

@Composable
private fun MeSecurityCard(
    contentWidthDp: Float,
    icon: MeIcon,
    title: String,
    subtitle: String,
    showArrow: Boolean,
    onClick: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Row(
            rememberQuietClick(onClick)
                .fillMaxWidth()
                .height(px(69f))
                .padding(horizontal = px(16f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .requiredSize(px(36f))
                    .clip(RoundedCornerShape(px(18f)))
                    .background(MeV2Tone.iconCircle),
                contentAlignment = Alignment.Center,
            ) {
                MeIconMark(icon, ShellTone.ink, Modifier.requiredSize(px(18f)))
            }
            Spacer(Modifier.width(px(12f)))
            Column(Modifier.weight(1f)) {
                Text(title, style = MeV2Type.rowTitle(contentWidthDp))
                Text(subtitle, style = MeV2Type.rowValue(contentWidthDp))
            }
            if (showArrow) {
                MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.requiredSize(px(14f), px(16f)))
            }
        }
    }
}

@Composable
private fun MeSocialRow(contentWidthDp: Float, google: Boolean, onBind: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        Modifier.fillMaxWidth().height(px(58f)).padding(horizontal = px(16f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (google) {
            Box(
                Modifier
                    .requiredSize(px(28f))
                    .clip(RoundedCornerShape(px(14f)))
                    .background(MeV2Tone.iconCircle),
                contentAlignment = Alignment.Center,
            ) {
                Text("G", style = meStyle(meSc, FontWeight.Bold, 14, 18, MeV2Tone.googleBlue, contentWidthDp))
            }
        } else {
            Box(
                Modifier
                    .requiredSize(px(28f))
                    .clip(RoundedCornerShape(px(14f)))
                    .background(MeV2Tone.appleBlack),
                contentAlignment = Alignment.Center,
            ) {
                MeIconMark(MeIcon.AppleLogo, Color.White, Modifier.requiredSize(px(15f), px(13f)))
            }
        }
        Spacer(Modifier.width(px(12f)))
        Text(if (google) "Google" else "Apple", style = MeV2Type.rowTitle(contentWidthDp), modifier = Modifier.weight(1f))
        Box(
            rememberQuietClick(onBind)
                .requiredSize(px(64f), px(34f))
                .clip(RoundedCornerShape(px(17f)))
                .background(MeV2Tone.navy),
            contentAlignment = Alignment.Center,
        ) {
            Text("绑定", style = meStyle(meSc, FontWeight.Bold, 14, 20, Color.White, contentWidthDp))
        }
    }
}

/** 29 稿页内横幅 358×64 r16：成功绿圆白勾 + 文案 + 关闭。 */
@Composable
private fun MeForgotBanner(contentWidthDp: Float, onClose: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    val shape = RoundedCornerShape(px(16f))
    Box(Modifier.padding(horizontal = px(16f))) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(px(64f))
                .dropShadow(shape, Shadow(radius = px(28f), spread = 0.dp, offset = DpOffset(0.dp, px(8f)), color = Color(0x1F0F172A)))
                .clip(shape)
                .background(Color.White)
                .padding(horizontal = px(14f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .requiredSize(px(22f))
                    .clip(CircleShape)
                    .background(Color(0xFF00BFA6)),
                contentAlignment = Alignment.Center,
            ) {
                MeIconMark(MeIcon.CheckBadge, Color.White, Modifier.requiredSize(px(12f)))
            }
            Spacer(Modifier.width(px(10f)))
            Text(
                "我们已向 linxiaoxia@example.com 发送了重置密码链接",
                style = meStyle(meSc, FontWeight.Normal, 15, 20, ShellTone.muted, contentWidthDp),
                modifier = Modifier.weight(1f),
            )
            Box(
                rememberQuietClick(onClose).requiredSize(px(20f)),
                contentAlignment = Alignment.Center,
            ) {
                MeIconMark(MeIcon.CloseSmall, ShellTone.muted, Modifier.requiredSize(px(16f)))
            }
        }
    }
}

private fun meSheetTitle(sheet: MeSheet): String = when (sheet) {
    MeSheet.None -> ""
    MeSheet.Avatar -> "编辑头像"
    MeSheet.Name -> "姓名"
    MeSheet.Age -> "年龄"
    MeSheet.Country -> "国家"
    MeSheet.School -> "你在哪所学校就读？"
    MeSheet.Grade -> "年级"
    MeSheet.Language -> "语言"
    MeSheet.Type -> "字号"
    MeSheet.Phone -> "手机号"
    MeSheet.AddEmail -> "添加邮箱"
    MeSheet.EditEmail -> "修改邮箱"
    MeSheet.EmailSent -> "添加邮箱"
    MeSheet.AddPassword -> "添加密码"
    MeSheet.ChangePassword -> "修改密码"
    MeSheet.ForgotPassword -> "登录与安全"
    MeSheet.Delete -> "删除你的账号"
}

@Composable
private fun SheetHost(
    sheet: MeSheet,
    account: ShellAccount,
    locale: String,
    typeSize: TypeSize,
    country: String,
    grade: String,
    deleteText: String,
    onCountry: (String) -> Unit,
    onGrade: (String) -> Unit,
    onDeleteText: (String) -> Unit,
    onLocale: (String) -> Unit,
    onType: (TypeSize) -> Unit,
    onSchool: (String) -> Unit,
    onClose: () -> Unit,
    onPending: () -> Unit,
    onSent: () -> Unit,
    onForgotBanner: () -> Unit,
) {
    when (sheet) {
        MeSheet.None, MeSheet.ForgotPassword -> Unit
        MeSheet.Avatar -> MeSheetChrome(meSheetTitle(sheet), 792f, onClose) { width -> AvatarSheet(width, account.avatarSlug, onClose, onPending) }
        MeSheet.Name -> MeSheetChrome(meSheetTitle(sheet), 238f, onClose) { width -> FieldSheet(width, "姓名", account.nickname.ifBlank { "" }, onClose) }
        MeSheet.Age -> MeSheetChrome(meSheetTitle(sheet), 238f, onClose) { width -> FieldSheet(width, "年龄", account.age.ifBlank { "" }, onClose) }
        MeSheet.Country -> MeSheetChrome(meSheetTitle(sheet), 792f, onClose) { width -> CountrySheet(width, country, onCountry, onClose) }
        MeSheet.School -> MeSheetChrome(meSheetTitle(sheet), 792f, onClose) { width -> SchoolSheet(width, onSchool) }
        MeSheet.Grade -> MeSheetChrome(meSheetTitle(sheet), 485f, onClose) { width -> GradeSheet(width, grade, onGrade) }
        MeSheet.Language -> MeSheetChrome(meSheetTitle(sheet), 792f, onClose) { width -> LanguageSheet(width, locale, onLocale) }
        MeSheet.Type -> MeSheetChrome(meSheetTitle(sheet), 317f, onClose) { width -> TypeSheet(width, typeSize, onType) }
        MeSheet.Phone -> MeSheetChrome(meSheetTitle(sheet), 310f, onClose) { width -> PhoneSheet(width, account.regionCode, onPending) }
        MeSheet.AddEmail -> MeSheetChrome(meSheetTitle(sheet), 234f, onClose) { width -> AddEmailSheet(width, onSent) }
        MeSheet.EditEmail -> MeSheetChrome(meSheetTitle(sheet), 309f, onClose) { width -> EditEmailSheet(width, onPending) }
        MeSheet.EmailSent -> MeSheetChrome(meSheetTitle(sheet), 189f, onClose) { width -> SentSheet(width) }
        MeSheet.AddPassword -> MeSheetChrome(meSheetTitle(sheet), 355f, onClose) { width -> PasswordSheet(width, changing = false, onClose, onPending, onForgotBanner) }
        MeSheet.ChangePassword -> MeSheetChrome(meSheetTitle(sheet), 394f, onClose) { width -> PasswordSheet(width, changing = true, onClose, onPending, onForgotBanner) }
        MeSheet.Delete -> MeSheetChrome(meSheetTitle(sheet), 450f, onClose) { width -> DeleteSheet(width, deleteText, onDeleteText) }
    }
}

/** 08/09 编辑头像：双 tab（自定义/头像）+ 11 格头像网格 + 7 色板 + 保存/取消；自定义 tab 为预览+自拍/上传/关闭。 */
@Composable
private fun AvatarSheet(contentWidthDp: Float, current: String?, onClose: () -> Unit, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var customTab by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(current) }
    var pickedColor by remember { mutableIntStateOf(1) }
    Spacer(Modifier.height(px(12f)))
    Row(Modifier.fillMaxWidth().height(px(44f))) {
        listOf(false, true).forEach { isCustom ->
            val selected = customTab == isCustom
            Box(
                rememberQuietClick { customTab = isCustom }
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Text(
                    if (isCustom) "自定义" else "头像",
                    style = meStyle(meSc, if (selected) FontWeight.Bold else FontWeight.Normal, 16, 22, if (selected) ShellTone.ink else Color(0xFF9298BC), contentWidthDp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center),
                )
                if (selected) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(px(2f))
                            .background(ShellTone.ink),
                    )
                }
            }
        }
    }
    if (!customTab) {
        Spacer(Modifier.height(px(16f)))
        Column(verticalArrangement = Arrangement.spacedBy(px(12f))) {
            meAvatarGrid.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(px(14f))) {
                    row.forEach { slug ->
                        val selected = slug != null && picked == slug
                        Box(
                            rememberQuietClick { if (slug != null) picked = slug }
                                .requiredSize(px(78f))
                                .clip(RoundedCornerShape(px(18f)))
                                .background(MeV2Tone.iconCircle)
                                .then(
                                    if (selected) {
                                        Modifier.border(px(2f), ShellTone.ink, RoundedCornerShape(px(18f)))
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            val res = slug?.let(::zooRes)
                            if (res != null) {
                                Image(
                                    painterResource(res),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(px(18f))),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            if (selected) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = px(-2f), y = px(-2f))
                                        .requiredSize(px(20f))
                                        .clip(CircleShape)
                                        .background(ShellTone.ink),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MeIconMark(MeIcon.CheckBadge, Color.White, Modifier.requiredSize(px(12f)))
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(px(16f)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(px(19f))) {
            meAvatarPalette.forEachIndexed { index, color ->
                val selected = pickedColor == index
                Box(contentAlignment = Alignment.Center) {
                    if (selected) {
                        Box(
                            Modifier
                                .requiredSize(px(40f))
                                .clip(CircleShape)
                                .background(color ?: Color.White)
                                .then(if (color == null) Modifier.border(px(1.5f), MeV2Tone.fieldBorder, CircleShape) else Modifier),
                        )
                        Box(Modifier.requiredSize(px(36f)).clip(CircleShape).background(Color.White))
                    } else {
                        Box(
                            Modifier
                                .requiredSize(px(32f))
                                .clip(CircleShape)
                                .background(color ?: Color.White)
                                .then(
                                    if (color == null) {
                                        Modifier.border(px(1.5f), MeV2Tone.fieldBorder, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                    if (selected) {
                        Box(
                            rememberQuietClick { pickedColor = index }
                                .requiredSize(px(40f)),
                        )
                    } else {
                        Box(
                            rememberQuietClick { pickedColor = index }
                                .requiredSize(px(32f)),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(px(24f)))
        MePrimaryButton("保存", contentWidthDp) { onClose() }
        Spacer(Modifier.height(px(12f)))
        Text(
            "取消",
            style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.ink, contentWidthDp),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = px(8f)).then(rememberQuietClick(onClose)),
        )
    } else {
        Spacer(Modifier.height(px(16f)))
        Text("生成自定义头像", style = MeV2Type.rowTitle(contentWidthDp))
        Spacer(Modifier.height(px(16f)))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val res = current?.let(::zooRes)
            if (res != null) {
                Image(
                    painterResource(res),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(px(160f)).clip(RoundedCornerShape(px(36f))),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier
                        .requiredSize(px(160f))
                        .clip(RoundedCornerShape(px(36f)))
                        .background(MeV2Tone.iconCircle),
                )
            }
        }
        Spacer(Modifier.height(px(24f)))
        MePrimaryButton("自拍", contentWidthDp) { onPending() }
        Spacer(Modifier.height(px(12f)))
        MeGhostButton("上传", contentWidthDp, Modifier.fillMaxWidth(), heightDp = 48f, radiusDp = 24f) { onPending() }
        Spacer(Modifier.height(px(12f)))
        Text(
            "关闭",
            style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.ink, contentWidthDp),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = px(8f)).then(rememberQuietClick(onClose)),
        )
    }
}

@Composable
private fun FieldSheet(contentWidthDp: Float, label: String, initial: String, onClose: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var text by remember { mutableStateOf(initial) }
    Spacer(Modifier.height(px(12f)))
    Text(label, style = MeV2Type.labelSm(contentWidthDp))
    Spacer(Modifier.height(px(8f)))
    MeField(text, label, contentWidthDp, onValue = { text = it })
    Spacer(Modifier.height(px(16f)))
    MePrimaryButton("保存", contentWidthDp) { onClose() }
}

@Composable
private fun CountrySheet(contentWidthDp: Float, picked: String, onPick: (String) -> Unit, onClose: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var query by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    MeSearchField(query, "搜索国家或代码", contentWidthDp, { query = it })
    Spacer(Modifier.height(px(12f)))
    val list = MeHomeRules.filterCountries(query)
    list.forEachIndexed { index, name ->
        Row(
            rememberQuietClick {
                onPick(name)
                onClose()
            }
                .fillMaxWidth()
                .height(px(66f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(MeHomeRules.countryFlag(name), style = meStyle(meSc, FontWeight.Normal, 26, 26, ShellTone.ink, contentWidthDp))
            Spacer(Modifier.width(px(16f)))
            Text(name, style = MeV2Type.rowTitle(contentWidthDp), modifier = Modifier.weight(1f))
            MeRadio(picked == name, contentWidthDp)
        }
        if (index < list.lastIndex) MeCardDivider(contentWidthDp)
    }
}

@Composable
private fun SchoolSheet(contentWidthDp: Float, onPick: (String) -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var query by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    MeSearchField(query, "搜索你的学校", contentWidthDp, { query = it })
    Spacer(Modifier.height(px(12f)))
    val list = MeHomeRules.filterSchools(query)
    list.forEachIndexed { index, school ->
        Row(
            rememberQuietClick { onPick(school.name) }
                .fillMaxWidth()
                .height(px(85f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .requiredSize(px(36f))
                    .clip(RoundedCornerShape(px(10f)))
                    .background(MeV2Tone.schoolBadgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(school.mark, style = meStyle(meSc, FontWeight.Bold, 16, 20, ShellTone.brand, contentWidthDp))
            }
            Spacer(Modifier.width(px(16f)))
            Column(Modifier.weight(1f)) {
                Text(school.name, style = meStyle(meSc, FontWeight.Bold, 15, 20, ShellTone.ink, contentWidthDp))
                Text(school.address, style = MeV2Type.noteSm(contentWidthDp))
                Text(school.classmates, style = meStyle(meSc, FontWeight.Bold, 13, 18, MeV2Tone.classmates, contentWidthDp))
            }
        }
        if (index < list.lastIndex) MeCardDivider(contentWidthDp)
    }
}

@Composable
private fun GradeSheet(contentWidthDp: Float, picked: String, onPick: (String) -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Spacer(Modifier.height(px(16f)))
    Column(verticalArrangement = Arrangement.spacedBy(px(10f))) {
        MeHomeRules.grades.take(6).forEach { grade ->
            val selected = grade == picked
            Box(
                rememberQuietClick { onPick(grade) }
                    .fillMaxWidth()
                    .height(px(48f))
                    .clip(RoundedCornerShape(px(24f)))
                    .background(if (selected) MeV2Tone.navy else Color.White)
                    .then(
                        if (selected) {
                            Modifier
                        } else {
                            Modifier.border(px(1.5f), MeV2Tone.fieldBorder, RoundedCornerShape(px(24f)))
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    grade,
                    style = meStyle(meSc, FontWeight.Bold, 15, 22, if (selected) Color.White else ShellTone.ink, contentWidthDp),
                )
            }
        }
    }
    Spacer(Modifier.height(px(20f)))
    Text(
        "其他",
        style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.ink, contentWidthDp),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().then(rememberQuietClick { onPick("其他") }),
    )
}

@Composable
private fun LanguageSheet(contentWidthDp: Float, locale: String, onLocale: (String) -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var query by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    MeSearchField(query, "搜索", contentWidthDp, { query = it })
    Spacer(Modifier.height(px(12f)))
    val list = MeHomeRules.filterLanguages(query)
    list.forEachIndexed { index, row ->
        val selected = row.code != null && row.code == locale
        Row(
            rememberQuietClick {
                if (MeHomeRules.localeCanApply(row.code) && row.code != null) onLocale(row.code)
            }
                .fillMaxWidth()
                .height(px(67f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(MeHomeRules.languageFlag(row.title), style = meStyle(meSc, FontWeight.Normal, 26, 26, ShellTone.ink, contentWidthDp))
            Spacer(Modifier.width(px(14f)))
            Column(Modifier.weight(1f)) {
                Text(row.title, style = MeV2Type.rowTitle(contentWidthDp))
                if (row.subtitle.isNotEmpty()) {
                    Text(row.subtitle, style = MeV2Type.cardSub(contentWidthDp))
                }
            }
            MeRadio(selected, contentWidthDp)
        }
        if (index < list.lastIndex) MeCardDivider(contentWidthDp)
    }
}

@Composable
private fun TypeSheet(contentWidthDp: Float, current: TypeSize, onType: (TypeSize) -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Spacer(Modifier.height(px(8f)))
    MeHomeRules.typeSizes.forEachIndexed { index, size ->
        Row(
            rememberQuietClick { onType(size) }
                .fillMaxWidth()
                .height(px(56f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                MeHomeRules.typeLabel(size),
                style = meStyle(meSc, FontWeight.Normal, 16, 22, ShellTone.ink, contentWidthDp),
                modifier = Modifier.weight(1f),
            )
            MeRadio(current == size, contentWidthDp)
        }
        if (index < MeHomeRules.typeSizes.lastIndex) MeCardDivider(contentWidthDp)
    }
}

@Composable
private fun PhoneSheet(contentWidthDp: Float, region: String, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var number by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    Text("请输入新的手机号。我们会发一条验证码到你的手机，用来确认这是你的号码。", style = MeV2Type.body(contentWidthDp))
    Spacer(Modifier.height(px(12f)))
    Row(horizontalArrangement = Arrangement.spacedBy(px(8f)), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .requiredSize(px(94f), px(48f))
                .clip(RoundedCornerShape(px(16f)))
                .background(MeV2Tone.fieldBg),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(4f))) {
                Text("🇨🇳", style = meStyle(meSc, FontWeight.Normal, 16, 22, ShellTone.ink, contentWidthDp))
                Text(region.ifBlank { "+86" }, style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.ink, contentWidthDp))
                Box(Modifier.graphicsLayer { rotationZ = 90f }) {
                    MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.requiredSize(px(12f), px(14f)))
                }
            }
        }
        Box(Modifier.weight(1f)) {
            MeField(number, "", contentWidthDp, onValue = { number = it })
        }
    }
    Spacer(Modifier.height(px(16f)))
    MePrimaryButton("发送验证码", contentWidthDp, enabled = number.isNotEmpty()) {
        onPending()
    }
    Spacer(Modifier.height(px(14f)))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "移除手机号",
            style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.muted, contentWidthDp),
            modifier = rememberQuietClick(onPending),
        )
        Spacer(Modifier.height(px(4f)))
        Text(
            "请先添加密码、Google 或 Apple 登录，再移除手机号。",
            style = meStyle(meSc, FontWeight.Normal, 13, 20, ShellTone.muted, contentWidthDp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AddEmailSheet(contentWidthDp: Float, onSent: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var text by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    Text("邮箱地址", style = MeV2Type.labelSm(contentWidthDp))
    Spacer(Modifier.height(px(8f)))
    MeField(text, "请输入邮箱", contentWidthDp, onValue = { text = it })
    Spacer(Modifier.height(px(16f)))
    MePrimaryButton("发送确认链接", contentWidthDp) { onSent() }
}

@Composable
private fun EditEmailSheet(contentWidthDp: Float, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var text by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    Text("当前邮箱地址", style = MeV2Type.labelSm(contentWidthDp))
    Spacer(Modifier.height(px(8f)))
    MeField("已绑定邮箱", "", contentWidthDp, readOnly = true, onValue = {})
    Spacer(Modifier.height(px(12f)))
    Text("新邮箱地址", style = MeV2Type.labelSm(contentWidthDp))
    Spacer(Modifier.height(px(8f)))
    MeField(text, "请输入新邮箱", contentWidthDp, onValue = { text = it })
    Spacer(Modifier.height(px(16f)))
    MePrimaryButton("发送确认链接", contentWidthDp) { onPending() }
}

@Composable
private fun SentSheet(contentWidthDp: Float) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Spacer(Modifier.height(px(12f)))
    Text(
        "我们已向 linxiaoxia@example.com 发送邮件。请打开那封邮件完成确认。在你确认之前，这个地址不会添加到账号。",
        style = meStyle(meSc, FontWeight.Normal, 15, 22, ShellTone.ink, contentWidthDp),
    )
}

@Composable
private fun PasswordSheet(
    contentWidthDp: Float,
    changing: Boolean,
    onClose: () -> Unit,
    onPending: () -> Unit,
    onForgotBanner: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    if (changing) {
        Text("请输入当前密码，并设置新密码。", style = MeV2Type.body(contentWidthDp))
        Spacer(Modifier.height(px(12f)))
        Text("当前密码", style = MeV2Type.labelSm(contentWidthDp))
        Spacer(Modifier.height(px(8f)))
        MeField(current, "请输入当前密码", contentWidthDp, onValue = { current = it })
        Spacer(Modifier.height(px(12f)))
        Text(
            "我忘记了密码",
            style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.ink, contentWidthDp),
            modifier = rememberQuietClick(onForgotBanner),
        )
        Spacer(Modifier.height(px(12f)))
        Text("新密码", style = MeV2Type.labelSm(contentWidthDp))
        Spacer(Modifier.height(px(8f)))
        MeField(first, "请输入新密码", contentWidthDp, onValue = { first = it })
        Spacer(Modifier.height(px(16f)))
        MePrimaryButton("更新", contentWidthDp) { onPending() }
    } else {
        Text("设置密码后，也可以用邮箱登录。", style = MeV2Type.body(contentWidthDp))
        Spacer(Modifier.height(px(12f)))
        Text("密码", style = MeV2Type.labelSm(contentWidthDp))
        Spacer(Modifier.height(px(8f)))
        MeField(first, "请输入密码", contentWidthDp, onValue = { first = it })
        Spacer(Modifier.height(px(12f)))
        Text("确认密码", style = MeV2Type.labelSm(contentWidthDp))
        Spacer(Modifier.height(px(8f)))
        MeField(second, "请再输入一次", contentWidthDp, onValue = { second = it })
        Spacer(Modifier.height(px(16f)))
        MePrimaryButton("添加密码", contentWidthDp) { onPending() }
    }
}

/** 30 删除账号：半屏 sheet 450；确认输入 + 主按钮（deleteCanSubmit 恒 false，永不提交）。 */
@Composable
private fun DeleteSheet(contentWidthDp: Float, text: String, onText: (String) -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(px(16f)))
        PublicRasterImage(PublicRaster.TrashCan, Modifier.requiredSize(px(120f)))
        Spacer(Modifier.height(px(16f)))
        Text(
            "确定要删除账号吗？这将移除全部知识卡和全部知识包。",
            style = meStyle(meSc, FontWeight.Normal, 15, 22, ShellTone.muted, contentWidthDp),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = px(14f)),
        )
        Spacer(Modifier.height(px(14f)))
        Text(
            "请输入「删除我的账号」以确认",
            style = meStyle(meSc, FontWeight.Normal, 15, 22, ShellTone.muted, contentWidthDp),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(px(8f)))
        MeField(text, "删除我的账号", contentWidthDp, onValue = onText)
        Spacer(Modifier.height(px(16f)))
        MePrimaryButton("删除账号", contentWidthDp, enabled = MeHomeRules.deleteCanSubmit(text)) { }
    }
}

@Composable
private fun ZooFace(slug: String?, side: Dp, modifier: Modifier = Modifier) {
    val res = zooRes(slug)
    if (res != null) {
        Image(
            painterResource(res),
            contentDescription = MeHomeRules.avatarLabels[MeHomeRules.avatarSlugs.indexOf(slug)],
            modifier = modifier.size(side).clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier.size(side).clip(CircleShape).background(ShellTone.line))
    }
}

private fun zooRes(slug: String?): Int? = when (slug) {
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

/** 01 稿可能认识的人（横滑两张）。 */
private data class MePerson(val name: String, val grade: String)

private val mePeopleMayKnow = listOf(
    MePerson("陈默", "四年级"),
    MePerson("苏秋", "十年级"),
)

/** 01 稿学校里的知识包（横滑两张，左色条 16）。 */
private data class MeMiniPack(val title: String, val meta: String, val author: String, val bar: Color)

private val meMiniPackCards = listOf(
    MeMiniPack("力学基础", "24 个知识点", "林小夏", Color(0xFFF6E2F4)),
    MeMiniPack("细胞与代谢", "18 个知识点", "阿哲", Color(0xFFC3EC8E)),
)

/** 03 稿四包左色条（teal/紫/黄/橙）与演示进度。 */
private val mePackBars = listOf(Color(0xFF00BFA6), Color(0xFF6C5CE7), Color(0xFFFFC93C), Color(0xFFFF6B4A))
private val mePackProgress = listOf(0.35f, 0.6f, 0.5f, 0.8f)

/** 05 稿学校热门包（author=null 即 by 官方）。 */
private data class MeHotPack(val title: String, val meta: String, val author: String?, val bar: Color)

private val meSchoolHotPacks = listOf(
    MeHotPack("力学基础", "71 张知识卡", null, Color(0xFF00BFA6)),
    MeHotPack("细胞与代谢", "105 张知识卡", "阿哲", Color(0xFF6C5CE7)),
    MeHotPack("英语词汇", "48 张知识卡", null, Color(0xFFFFC93C)),
    MeHotPack("阅读第一节", "12 张知识卡", "小周", Color(0xFFFF6B4A)),
)

/** 08 稿头像网格 11 格（10 动物 + 1 空格）与 7 色板。 */
private val meAvatarGrid: List<String?> = MeHomeRules.avatarSlugs + listOf<String?>(null)
private val meAvatarPalette = listOf<Color?>(
    null,
    Color(0xFFFF4D6A),
    Color(0xFFFF8AB5),
    Color(0xFFFF8A3D),
    Color(0xFFFFC93C),
    Color(0xFF3DDC84),
    Color(0xFF2ED1C9),
)

/** 19 稿应用信息 13 行；无后端字段的值一律 "0"，源=更新 为可点动作。 */
private data class MeInfoRow(val key: String, val value: String, val action: Boolean = false)

private fun meAppInfoRows(userId: String, versionName: String, versionCode: String): List<MeInfoRow> = listOf(
    MeInfoRow("用户 ID", userId.ifBlank { "0" }),
    MeInfoRow("已安装应用版本", versionName.ifBlank { "0" }),
    MeInfoRow("原生构建号", versionCode.ifBlank { "0" }),
    MeInfoRow("正在运行的源版本", versionName.ifBlank { "0" }),
    MeInfoRow("提交", "0"),
    MeInfoRow("测验引擎", "0"),
    MeInfoRow("源", "更新", action = true),
    MeInfoRow("运行时版本", "0"),
    MeInfoRow("通道", "0"),
    MeInfoRow("更新 ID", "0"),
    MeInfoRow("更新组", "0"),
    MeInfoRow("OTA 操作", "0"),
    MeInfoRow("OTA 发布", "0"),
)
