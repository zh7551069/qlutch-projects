package cn.com.qlutch.app.shell

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.requiredHeight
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.GroupedListRow
import cn.com.qlutch.app.ui.GroupedListSection
import cn.com.qlutch.app.ui.GroupedListTrailing
import cn.com.qlutch.app.ui.MomentCard
import cn.com.qlutch.app.ui.MomentCardKind
import cn.com.qlutch.app.ui.MomentReaction
import cn.com.qlutch.app.ui.MomentReactionSheet
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.KnowledgePack
import cn.com.qlutch.app.ui.PackLayout
import cn.com.qlutch.app.ui.PackOwner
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
    val pending = { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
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
                    MePlace.Notice -> NoticeBody({ place = MePlace.Root }, pending)
                    MePlace.Edit -> EditBody(
                        account,
                        privatePage,
                        schoolName,
                        { privatePage = it },
                        { place = MePlace.Root },
                        { sheet = it },
                        {
                            SavedSchool.clear(context, accessToken)
                            schoolName = ""
                        },
                    )
                    MePlace.Settings -> SettingsBody(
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
                        onDelete = { place = MePlace.Delete },
                        onPending = pending,
                    )
                    MePlace.Contact -> ContactBody({ place = MePlace.Settings }, pending)
                    MePlace.Account -> AccountBody(account.userId, versionName, versionCode, { place = MePlace.Settings }, { place = MePlace.Creator })
                    MePlace.Creator -> CreatorBody(showWordmark, MeHomeRules.typeLabel(typeSize), { showWordmark = it }, { sheet = MeSheet.Type }, { place = MePlace.Account }, pending)
                    MePlace.Security -> SecurityBody(account.regionCode, bound = false, { place = MePlace.Settings }, { sheet = it }, { place = MePlace.SecurityBound }, pending)
                    MePlace.SecurityBound -> SecurityBody(account.regionCode, bound = true, { place = MePlace.Security }, { sheet = it }, {}, pending)
                    MePlace.Delete -> DeleteBody(deleteText, { deleteText = it }, { place = MePlace.Settings })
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
                    bottom = dockPad,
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
                    onForgot = { sheet = MeSheet.ForgotPassword },
                    onChangePassword = { sheet = MeSheet.ChangePassword },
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
                MeTab.Data -> DataTab(account.coins, onPending)
                MeTab.Packs -> PacksTab(onPending, contentWidth)
                MeTab.School -> SchoolTab()
            }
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
    val liked = remember { mutableStateListOf(false, false) }
    val picked = remember { mutableStateListOf<PublicRaster?>(null, null) }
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
            MeInviteCard(contentWidthDp) { ShareFlowCenter.openInvite() }
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Row(
                Modifier.fillMaxWidth().height(px(MeDynamicSpec.sectionHeightDp.toFloat())),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("好友（1）", style = MeDynamicType.section(contentWidthDp))
                Text("查看全部", style = MeDynamicType.more(contentWidthDp), modifier = rememberQuietClick(onPending))
            }
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            MeFriendCard(contentWidthDp, onPending)
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Row(
                Modifier.fillMaxWidth().height(px(MeDynamicSpec.sectionHeightDp.toFloat())),
                verticalAlignment = Alignment.Top,
            ) {
                Text("排行榜", style = MeDynamicType.section(contentWidthDp), modifier = rememberQuietClick(onPending))
            }
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Text("动态", style = MeDynamicType.section(contentWidthDp))
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp.toFloat())))
            MeHomeRules.moments.forEachIndexed { index, moment ->
                MomentCard(
                    name = moment.name,
                    time = moment.whenLabel,
                    body = moment.title,
                    kind = if (moment.mark.isNotEmpty()) MomentCardKind.Upgrade else MomentCardKind.Streak,
                    level = moment.mark,
                    liked = liked[index],
                    likeCount = LiveHomeRules.localLikeCount(liked[index]),
                    reactions = picked[index]?.let { listOf(MomentReaction(it, "1")) } ?: emptyList(),
                    onLike = { liked[index] = !liked[index] },
                    onAddReaction = { sheetFor = index },
                    avatar = { ShellImage(LiveHomeRules.portrait(moment.name), Modifier.fillMaxSize(), crop = true) },
                    modifier = Modifier.padding(bottom = px(12f)),
                    scale = scale,
                )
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

@Composable
private fun DataTab(coins: Long?, onPending: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ShellTone.white).padding(16.dp)) {
            Text("7", color = ShellTone.brand, fontFamily = shellBold, fontSize = 36.sp)
            Text("老兵", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
            Text("等级 7", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            Text(MeHomeRules.experienceText(), color = ShellTone.mintLine, fontFamily = shellBold, fontSize = 16.sp)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ShellTone.white).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(MeHomeRules.coinsText(coins), color = ShellTone.ink, fontFamily = shellBold, fontSize = 22.sp)
                Text("金币", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            }
            Box(rememberQuietClick(onPending).clip(RoundedCornerShape(16.dp)).background(ShellTone.button).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("商店", color = ShellTone.white, fontFamily = shellBold, fontSize = 14.sp)
            }
        }
        Row(rememberQuietClick(onPending).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ShellTone.white).padding(16.dp)) {
            Column {
                Text("新芽联赛", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
                Text("剩余 6 天", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            }
        }
        Row {
            Text("萌宠图鉴", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text("查看全部", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = rememberQuietClick(onPending))
        }
        Text("热门收藏", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
        MeHomeRules.favorites.forEach { item ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ShellTone.white).padding(14.dp)) {
                Text(item.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(item.days, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            }
        }
        Text("徽章", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
        MeHomeRules.badges.forEach { item ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ShellTone.white).padding(14.dp)) {
                Text(item.name, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 15.sp, modifier = Modifier.weight(1f))
                if (item.detail.isNotEmpty()) Text(item.detail, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PacksTab(onPending: () -> Unit, contentWidthDp: Float) {
    val scale = meDesignDp(1f, contentWidthDp)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MeHomeRules.demoPacks.forEachIndexed { index, pack ->
            val tint = listOf(Color(0xFF6C5CE7), Color(0xFF00BFA6), Color(0xFF2B6CFF), Color(0xFFFF8A5B))[index]
            KnowledgePack(
                layout = PackLayout.ListRow,
                owner = PackOwner.Others,
                title = pack.title,
                meta = pack.cards,
                accent = tint,
                onOpen = {
                    if (MeHomeRules.demoPackOpensPage(pack)) Unit else onPending()
                },
                scale = scale,
            )
        }
    }
}

@Composable
private fun SchoolTab() {
    if (!MeHomeRules.schoolHasAccountData()) {
        Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
            Text("还没有学校", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 16.sp)
        }
    }
}

@Composable
private fun NoticeBody(onBack: () -> Unit, onPending: () -> Unit) {
    NavBar("通知", onBack)
    NoticeRow("阿哲", "想请你回关", "回关对方", "2 周前", onPending)
    NoticeRow("小周", "关注了你！", "", "", onPending)
}

@Composable
private fun NoticeRow(name: String, body: String, action: String, time: String, onPending: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
            Text(body, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            if (time.isNotEmpty()) Text(time, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
        }
        if (action.isNotEmpty()) {
            Box(rememberQuietClick(onPending).clip(RoundedCornerShape(14.dp)).background(ShellTone.button).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(action, color = ShellTone.white, fontFamily = shellBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun EditBody(
    account: ShellAccount,
    privatePage: Boolean,
    schoolName: String,
    onPrivate: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSheet: (MeSheet) -> Unit,
    onClearSchool: () -> Unit,
) {
    NavBar("编辑资料", onBack)
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        ZooFace(account.avatarSlug, 88.dp, rememberQuietClick { onSheet(MeSheet.Avatar) })
    }
    EditRow("姓名", account.nickname) { onSheet(MeSheet.Name) }
    EditRow("年龄", account.age) { onSheet(MeSheet.Age) }
    EditRow("国家", "") { onSheet(MeSheet.Country) }
    EditRow("学校", schoolName) { onSheet(MeSheet.School) }
    EditRow("年级", "") { onSheet(MeSheet.Grade) }
    Row(
        rememberQuietClick(onClearSchool).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("移除教育信息", color = Color(0xFFE23B2F), fontFamily = shellSemi, fontSize = 15.sp)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("私密主页", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 15.sp, modifier = Modifier.weight(1f))
        ShellToggle(privatePage, onPrivate)
    }
}

@Composable
private fun EditRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        rememberQuietClick(onClick).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 15.sp)
        Text(" ›", color = ShellTone.muted, fontSize = 16.sp)
    }
}

@Composable
private fun SettingsBody(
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
    NavBar("设置", onBack)
    Column(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(ShellTone.white).padding(16.dp)) {
        Text("当前方案", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
        Text("基础版", color = ShellTone.ink, fontFamily = shellBold, fontSize = 18.sp)
        Text("知识卡、知识包和测验不限量", color = ShellTone.ink, fontFamily = shellRegular, fontSize = 14.sp)
        Text("测验中失去 15 颗专注心，会进入 10 分钟冷却", color = ShellTone.ink, fontFamily = shellRegular, fontSize = 14.sp)
        Text("每日 AI 建议和加题次数有限", color = ShellTone.ink, fontFamily = shellRegular, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        ShellPrimaryButton("试用无限版", onPending)
    }
    Spacer(Modifier.height(12.dp))
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GroupedListSection(scale = scale) {
                GroupedListRow("邀请好友", GroupedListTrailing.Chevron, subtitle = "每邀请一位好友，即可获得 1,000 金币", onClick = { ShareFlowCenter.openInvite() }, showLeading = false, scale = scale)
                GroupedListRow("联系我们", GroupedListTrailing.Chevron, onClick = onContact, showLeading = false, scale = scale)
                GroupedListRow("帮助", GroupedListTrailing.Chevron, onClick = onPending, showLeading = false, scale = scale)
                GroupedListRow("加入我们的 Discord", GroupedListTrailing.Chevron, onClick = onPending, showLeading = false, showDivider = false, scale = scale)
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { SectionLabel("账号设置") }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GroupedListSection(scale = scale) {
                GroupedListRow("语言", GroupedListTrailing.Value, valueText = localeLabel, onClick = onLanguage, showLeading = false, scale = scale)
                GroupedListRow("声音", GroupedListTrailing.Toggle, toggleOn = sound, onToggle = onSound, showLeading = false, scale = scale)
                GroupedListRow("音乐", GroupedListTrailing.Toggle, toggleOn = music, onToggle = onMusic, showLeading = false, scale = scale)
                GroupedListRow("触感", GroupedListTrailing.Toggle, toggleOn = haptic, onToggle = onHaptic, showLeading = false, scale = scale)
                GroupedListRow("深色模式", GroupedListTrailing.Value, valueText = "从商店解锁", onClick = onPending, showLeading = false, scale = scale)
                GroupedListRow("免打扰", GroupedListTrailing.Toggle, toggleOn = dnd, onToggle = onDnd, showLeading = false, scale = scale)
                GroupedListRow("邮件提醒", GroupedListTrailing.Toggle, toggleOn = mailNotice, onToggle = onMail, showLeading = false, scale = scale)
                GroupedListRow("知识卡复习提醒", GroupedListTrailing.Toggle, toggleOn = reviewNotice, onToggle = onReview, showLeading = false, scale = scale)
                GroupedListRow("知识包公开", GroupedListTrailing.Toggle, toggleOn = packPublic, onToggle = onPublic, showLeading = false, scale = scale)
                GroupedListRow("字号", GroupedListTrailing.Value, valueText = typeLabel, onClick = onType, showLeading = false, scale = scale)
                GroupedListRow("账号信息", GroupedListTrailing.Chevron, onClick = onAccount, showLeading = false, scale = scale)
                GroupedListRow("登录与安全", GroupedListTrailing.Chevron, onClick = onSecurity, showLeading = false, scale = scale)
                GroupedListRow("退出登录", GroupedListTrailing.Chevron, onClick = onPending, showLeading = false, showDivider = false, scale = scale)
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GroupedListSection(scale = scale) {
                GroupedListRow("删除账号", GroupedListTrailing.Danger, onClick = onDelete, showDivider = false, scale = scale)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        Text("隐私政策", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = rememberQuietClick(onPending))
        Text("使用条款", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = rememberQuietClick(onPending))
        Text("恢复购买", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = rememberQuietClick(onPending))
    }
}

@Composable
private fun ContactBody(onBack: () -> Unit, onPending: () -> Unit) {
    NavBar("联系我们", onBack)
    Text(
        "我们很想听到你的声音。欢迎把反馈、问题或建议发给我们。",
        color = ShellTone.muted,
        fontFamily = shellRegular,
        fontSize = 14.sp,
        modifier = Modifier.padding(16.dp),
    )
    var email by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text("你的邮箱", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        ShellSearchField(email, "请输入邮箱地址", { email = it })
        Spacer(Modifier.height(12.dp))
        Text("你的留言", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        ShellSearchField(note, "把你想说的写在这里…", { note = it })
        Spacer(Modifier.height(16.dp))
        ShellPrimaryButton("发送留言", onPending)
    }
}

@Composable
private fun AccountBody(userId: String, versionName: String, versionCode: String, onBack: () -> Unit, onCreator: () -> Unit) {
    NavBar("账号信息", onBack)
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        GroupedListSection(scale = scale) {
            GroupedListRow("创作者设置", GroupedListTrailing.Chevron, onClick = onCreator, showLeading = false, showDivider = false, scale = scale)
        }
    }
    SectionLabel("应用信息")
    InfoRow("用户 ID", userId)
    InfoRow("已安装应用版本", versionName)
    InfoRow("原生构建号", versionCode)
    InfoRow("正在运行的源版本", "")
    InfoRow("提交", "")
    InfoRow("测验引擎", "")
    InfoRow("源", "")
    InfoRow("更新", "")
    InfoRow("运行时版本", "")
    InfoRow("通道", "")
    InfoRow("更新 ID", "")
    InfoRow("更新组", "")
    InfoRow("OTA 操作", "")
    InfoRow("OTA 发布", "")
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
    }
}

@Composable
private fun CreatorBody(
    showWordmark: Boolean,
    typeLabel: String,
    onWordmark: (Boolean) -> Unit,
    onType: () -> Unit,
    onBack: () -> Unit,
    onPending: () -> Unit,
) {
    NavBar("创作者设置", onBack)
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        GroupedListSection(scale = scale) {
            GroupedListRow("字号", GroupedListTrailing.Value, valueText = typeLabel, onClick = onType, showLeading = false, showDivider = false, scale = scale)
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("显示词标", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp)
            Text("在答题顶栏显示 Qlutch 词标", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
        ShellToggle(showWordmark, onWordmark)
    }
    Column(rememberQuietClick(onPending).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("加入创作者学校", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp)
        Text("面向 UGC 创作者的非公开学校", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
    }
}

@Composable
private fun SecurityBody(
    region: String,
    bound: Boolean,
    onBack: () -> Unit,
    onSheet: (MeSheet) -> Unit,
    onBound: () -> Unit,
    onPending: () -> Unit,
) {
    NavBar("登录与安全", onBack)
    SecurityRow("手机", region, "修改或移除") { onSheet(MeSheet.Phone) }
    if (!bound) {
        SecurityRow("邮箱", "还没有邮箱", "添加") { onSheet(MeSheet.AddEmail) }
        Text(
            "修改",
            color = ShellTone.brand,
            fontFamily = shellSemi,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 16.dp).then(rememberQuietClick(onBound)),
        )
        SecurityRow("密码", "请先添加邮箱", "") { onSheet(MeSheet.AddPassword) }
    } else {
        SecurityRow("邮箱", "", "修改") { onSheet(MeSheet.EditEmail) }
        SecurityRow("密码", "", "添加") { onSheet(MeSheet.AddPassword) }
        Text(
            "修改密码",
            color = ShellTone.brand,
            fontFamily = shellSemi,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 16.dp).then(rememberQuietClick { onSheet(MeSheet.ChangePassword) }),
        )
    }
    SectionLabel("社交账号")
    SecurityRow("Google", "", "绑定", onPending)
    SecurityRow("Apple", "", "绑定", onPending)
}

@Composable
private fun SecurityRow(title: String, value: String, action: String, onClick: () -> Unit) {
    Row(
        rememberQuietClick(onClick).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp)
            if (value.isNotEmpty()) Text(value, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
        if (action.isNotEmpty()) Text(action, color = ShellTone.brand, fontFamily = shellSemi, fontSize = 14.sp)
    }
}

@Composable
private fun DeleteBody(text: String, onText: (String) -> Unit, onBack: () -> Unit) {
    NavBar("删除账号", onBack)
    Column(Modifier.padding(16.dp)) {
        Text("删除你的账号", color = ShellTone.ink, fontFamily = shellBold, fontSize = 20.sp)
        Spacer(Modifier.height(8.dp))
        Text("确定要删除账号吗？这将移除全部知识卡和全部知识包。", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Text("请输入「删除我的账号」以确认", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        ShellSearchField(text, "删除我的账号", { onText(it) })
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Color(
                        red = MeHomeRules.deleteRed.toFloat() / 255f,
                        green = MeHomeRules.deleteGreen.toFloat() / 255f,
                        blue = MeHomeRules.deleteBlue.toFloat() / 255f,
                    ),
                )
                .semantics {
                    contentDescription = if (MeHomeRules.deleteCanSubmit(text)) "删除账号" else "删除账号不可提交"
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("删除账号", color = ShellTone.white, fontFamily = shellBold, fontSize = 17.sp)
        }
    }
}

@Composable
private fun NavBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(rememberQuietClick(onBack).size(40.dp), contentAlignment = Alignment.Center) {
            Text("‹", color = ShellTone.ink, fontSize = 28.sp)
        }
        Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Spacer(Modifier.size(40.dp))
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
    MeSheet.EmailSent, MeSheet.ForgotPassword -> "登录与安全"
    MeSheet.AddPassword -> "添加密码"
    MeSheet.ChangePassword -> "修改密码"
}

@Composable
private fun SheetHost(
    sheet: MeSheet,
    account: ShellAccount,
    locale: String,
    typeSize: TypeSize,
    bottom: Dp,
    onLocale: (String) -> Unit,
    onType: (TypeSize) -> Unit,
    onSchool: (String) -> Unit,
    onClose: () -> Unit,
    onPending: () -> Unit,
    onSent: () -> Unit,
    onForgot: () -> Unit,
    onChangePassword: () -> Unit,
) {
    val tall = sheet == MeSheet.Avatar || sheet == MeSheet.Country || sheet == MeSheet.School || sheet == MeSheet.Language || sheet == MeSheet.Grade
    Box(Modifier.fillMaxSize().padding(bottom = bottom)) {
        ShellSheet(tall = tall, onDismiss = onClose, onClose = onClose, title = meSheetTitle(sheet)) {
            when (sheet) {
                MeSheet.None -> Unit
                MeSheet.Avatar -> AvatarSheet(account.avatarSlug, onClose, onPending)
                MeSheet.Name -> FieldSheet("姓名", account.nickname, onClose)
                MeSheet.Age -> FieldSheet("年龄", account.age, onClose)
                MeSheet.Country -> CountrySheet(onClose)
                MeSheet.School -> SchoolSheet(onSchool, onClose)
                MeSheet.Grade -> GradeSheet(onClose)
                MeSheet.Language -> LanguageSheet(locale, onLocale, onClose)
                MeSheet.Type -> TypeSheet(typeSize, onType, onClose)
                MeSheet.Phone -> PhoneSheet(account.regionCode, onClose, onPending)
                MeSheet.AddEmail -> AddEmailSheet(onClose, onSent)
                MeSheet.EditEmail -> EditEmailSheet(onClose, onPending)
                MeSheet.EmailSent -> SentSheet("我们已向 linxiaoxia@example.com 发送邮件。请打开那封邮件完成确认。在你确认之前，这个地址不会添加到账号。", onClose)
                MeSheet.AddPassword -> PasswordSheet("设置密码后，也可以用邮箱登录。", false, onClose, onPending, onForgot, onChangePassword)
                MeSheet.ChangePassword -> PasswordSheet("请输入当前密码，并设置新密码。", true, onClose, onPending, onForgot, onChangePassword)
                MeSheet.ForgotPassword -> SentSheet("我们已向 linxiaoxia@example.com 发送了重置密码链接", onClose)
            }
        }
    }
}

@Composable
private fun AvatarSheet(current: String?, onClose: () -> Unit, onPending: () -> Unit) {
    var custom by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(current) }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("自定义", color = if (custom) ShellTone.ink else ShellTone.muted, fontFamily = if (custom) shellBold else shellRegular, fontSize = 15.sp, modifier = rememberQuietClick { custom = true })
        Text("头像", color = if (!custom) ShellTone.ink else ShellTone.muted, fontFamily = if (!custom) shellBold else shellRegular, fontSize = 15.sp, modifier = rememberQuietClick { custom = false })
    }
    if (!custom) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Color(0xFFFFE08A), Color(0xFFB7F0D8), Color(0xFFD9D2FF), Color(0xFFFFD0E0)).forEach { tint ->
                Box(Modifier.size(28.dp).clip(CircleShape).background(tint))
            }
        }
        MeHomeRules.avatarSlugs.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { slug ->
                    val index = MeHomeRules.avatarSlugs.indexOf(slug)
                    Column(rememberQuietClick { picked = slug }, horizontalAlignment = Alignment.CenterHorizontally) {
                        ZooFace(slug, 56.dp, Modifier.border(if (picked == slug) 2.dp else 0.dp, ShellTone.brand, CircleShape))
                        Text(MeHomeRules.avatarLabels[index], color = ShellTone.ink, fontFamily = shellRegular, fontSize = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ShellPrimaryButton("保存", onClick = { onClose() })
        Spacer(Modifier.height(8.dp))
        ShellSecondaryButton("取消", onClose)
    } else {
        Text("生成自定义头像", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, modifier = rememberQuietClick(onPending))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ZooFace(current, 120.dp)
        }
        Spacer(Modifier.height(8.dp))
        ShellSecondaryButton("自拍", onPending)
        Spacer(Modifier.height(8.dp))
        ShellSecondaryButton("上传", onPending)
        Spacer(Modifier.height(8.dp))
        ShellSecondaryButton("关闭", onClose)
    }
}

@Composable
private fun FieldSheet(title: String, initial: String, onClose: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { ShellSearchField(text, title, { text = it }) }
        Text("×", color = ShellTone.muted, fontSize = 20.sp, modifier = rememberQuietClick { text = "" }.padding(start = 8.dp))
    }
    Spacer(Modifier.height(12.dp))
    ShellPrimaryButton("保存", onClick = { onClose() })
}

@Composable
private fun CountrySheet(onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    ShellSearchField(query, "搜索国家或代码", { query = it })
    MeHomeRules.filterCountries(query).forEach { name ->
        Text(name, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).then(rememberQuietClick(onClose)))
    }
}

@Composable
private fun SchoolSheet(onPick: (String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    ShellSearchField(query, "搜索你的学校", { query = it })
    MeHomeRules.filterSchools(query).forEach { school ->
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).then(rememberQuietClick { onPick(school.name) })) {
            Text(school.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
            Text(school.address, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            Text(school.classmates, color = ShellTone.classmate, fontFamily = shellRegular, fontSize = 13.sp)
        }
    }
}

@Composable
private fun GradeSheet(onClose: () -> Unit) {
    var picked by remember { mutableStateOf("") }
    MeHomeRules.grades.forEach { grade ->
        ChoiceRow(grade, picked == grade) { picked = grade }
    }
}

@Composable
private fun LanguageSheet(locale: String, onLocale: (String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    ShellSearchField(query, "搜索", { query = it })
    MeHomeRules.filterLanguages(query).forEach { row ->
        val selected = row.code != null && row.code == locale
        ChoiceRow(row.title, selected) {
            if (MeHomeRules.localeCanApply(row.code) && row.code != null) onLocale(row.code)
        }
        if (row.subtitle.isNotEmpty()) {
            Text(row.subtitle, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TypeSheet(current: TypeSize, onType: (TypeSize) -> Unit, onClose: () -> Unit) {
    MeHomeRules.typeSizes.forEach { size ->
        ChoiceRow(MeHomeRules.typeLabel(size), size == current) { onType(size) }
    }
    Spacer(Modifier.height(8.dp))
    ShellPrimaryButton("完成", onClose)
}

@Composable
private fun PhoneSheet(region: String, onClose: () -> Unit, onPending: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Text("请输入新的手机号。我们会发一条验证码到你的手机，用来确认这是你的号码。", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (region.isNotEmpty()) Text(region, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, modifier = Modifier.padding(end = 8.dp))
        Box(Modifier.weight(1f)) { ShellSearchField(text, "", { text = it }) }
        Text("×", modifier = rememberQuietClick { text = "" }.padding(start = 8.dp))
    }
    Spacer(Modifier.height(12.dp))
    ShellPrimaryButton("发送验证码", onPending)
    Spacer(Modifier.height(8.dp))
    Text("移除手机号", color = Color(0xFFE23B2F), fontFamily = shellSemi, fontSize = 15.sp, modifier = rememberQuietClick(onPending))
    Text("请先添加密码、Google 或 Apple 登录，再移除手机号。", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
}

@Composable
private fun AddEmailSheet(onClose: () -> Unit, onSent: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Text("邮箱地址", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
    ShellSearchField(text, "请输入邮箱", { text = it })
    Spacer(Modifier.height(12.dp))
    ShellPrimaryButton("发送确认链接", onSent)
}

@Composable
private fun EditEmailSheet(onClose: () -> Unit, onPending: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Text("当前邮箱地址", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
    Text("新邮箱地址", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
    ShellSearchField(text, "请输入新邮箱", { text = it })
    Spacer(Modifier.height(12.dp))
    ShellPrimaryButton("发送确认链接", onPending)
}

@Composable
private fun SentSheet(sentence: String, onClose: () -> Unit) {
    Text(sentence, color = ShellTone.ink, fontFamily = shellRegular, fontSize = 15.sp)
    Spacer(Modifier.height(12.dp))
    ShellSecondaryButton("关闭", onClose)
}

@Composable
private fun PasswordSheet(
    intro: String,
    changing: Boolean,
    onClose: () -> Unit,
    onPending: () -> Unit,
    onForgot: () -> Unit,
    onChangePassword: () -> Unit,
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    Text(intro, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
    if (changing) {
        Text("当前密码", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        ShellSearchField(current, "请输入当前密码", { current = it })
        Text("我忘记了密码", color = ShellTone.brand, fontFamily = shellSemi, fontSize = 14.sp, modifier = rememberQuietClick(onForgot))
        Text("新密码", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        ShellSearchField(first, "请输入新密码", { first = it })
        Spacer(Modifier.height(12.dp))
        ShellPrimaryButton("更新", onPending)
    } else {
        Text("请输入密码", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        ShellSearchField(first, "请输入密码", { first = it })
        Text("确认密码", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp)
        ShellSearchField(second, "请再输入一次", { second = it })
        Spacer(Modifier.height(12.dp))
        ShellPrimaryButton("添加", onPending)
        Text("修改密码", color = ShellTone.brand, fontFamily = shellSemi, fontSize = 14.sp, modifier = rememberQuietClick(onChangePassword).padding(top = 8.dp))
    }
}
