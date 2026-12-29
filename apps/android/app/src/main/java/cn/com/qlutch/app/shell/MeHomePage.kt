package cn.com.qlutch.app.shell

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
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
import cn.com.qlutch.app.ui.KnowledgePack
import cn.com.qlutch.app.ui.PackLayout
import cn.com.qlutch.app.ui.PackOwner
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.MomentCard
import cn.com.qlutch.app.ui.MomentCardKind
import cn.com.qlutch.app.ui.MomentReaction
import cn.com.qlutch.app.ui.MomentReactionSheet
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.SectionHeader
import cn.com.qlutch.app.ui.SectionTrailing
import cn.com.qlutch.app.ui.SkeletonBlock
import cn.com.qlutch.app.ui.ZooFace
import cn.com.qlutch.app.ui.PublicRasterImage
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.ui.showCapsule
import cn.com.qlutch.app.ui.zooFaceRes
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
    onLogout: () -> Unit = {},
    openSettingsToken: Int = 0,
    onBackToHome: () -> Unit = {},
    onOpenLive: () -> Unit = {},
    // 首页金币或连胜日历冰晶进入的商城点「前往设置」时递增。设置返回不落到「我的」商城，而是交回壳层回到原商城。
    shopSettingsToken: Int = 0,
    onShopSettingsBack: () -> Unit = {},
) {
    // 切 tab 回来页面会被重建：先用进程内缓存同步回填账号（不再弹骨架屏），同时在后台照常发请求静态刷新。
    val cachedAccount = remember(accessToken) { ShellCache.accountFor(accessToken) }
    var account by remember { mutableStateOf(cachedAccount ?: ShellAccount.empty()) }
    // 仅首次加载（无缓存）时，我的首页头部与页签内容用骨架屏占位。
    var accountLoaded by remember { mutableStateOf(cachedAccount != null) }
    var tab by remember { mutableStateOf(MeTab.Activity) }
    var place by remember { mutableStateOf(MePlace.Root) }
    // 我的首页顶部搜索态（参考知识包首页：点搜索圆钮 → [ShellSearchField + 取消] + ShellKeyboard，过滤「知识包」tab）。
    var searchOn by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchKeyboard by remember { mutableStateOf(false) }
    // 页面滚动状态提升到根：我的首页固定顶栏按 scroll.value 计算「昵称 ↔ 小头像+昵称」交叉淡入淡出进度。
    val pageScroll = rememberScrollState()
    LaunchedEffect(openSettingsToken) {
        if (openSettingsToken > 0) place = MePlace.Settings
    }
    var shopReturn by remember { mutableStateOf(false) }
    var shopSettingsExternal by remember { mutableStateOf(false) }
    LaunchedEffect(shopSettingsToken) {
        if (shopSettingsToken > 0) {
            shopReturn = true
            shopSettingsExternal = true
            place = MePlace.Settings
        }
    }
    var darkBusy by remember { mutableStateOf(false) }
    val darkScope = rememberCoroutineScope()
    LaunchedEffect(place, accessToken) {
        if (place == MePlace.Settings && accessToken.isNotEmpty()) {
            val res = withContext(Dispatchers.IO) { ShopRemote.load(accessToken) }
            if (res.ok && res.snapshot != null) DarkModeCenter.apply(res.snapshot)
        }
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
    // 头像：大头像（Header）与固定顶栏的小头像（滚动遮挡态）共用同一份 face。
    val face = MeHomeRules.displayedAvatar(account.avatarSlug, account.userId, SavedMeAvatar.read(context, accessToken))
    var schoolName by remember(accessToken) { mutableStateOf(SavedSchool.read(context, accessToken)) }
    var showWordmark by remember { mutableStateOf(true) }
    var deleteText by remember { mutableStateOf("") }
    val density = LocalDensity.current
    val dockPad = if (MeHomeRules.hidesDock(place)) bottomInset else HomeDockMetrics.footerHeight() + bottomInset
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
                val applied = ShellCache.storeAccount(accessToken, next)
                account = applied
                if (!localeTouched) locale = applied.locale
                accountLoaded = true
            }
        }
        worker.start()
        onDispose { worker.interrupt() }
    }
    val walletRevision = WalletCoinsCenter.revision
    // 只响应本页仍在组合期间发生的同步。再次进入时不重放上一次商城余额。
    var seenWalletRevision by remember { mutableIntStateOf(walletRevision) }
    LaunchedEffect(walletRevision, accessToken) {
        if (walletRevision == seenWalletRevision) return@LaunchedEffect
        seenWalletRevision = walletRevision
        val synced = WalletCoinsCenter.coins
        if (walletRevision > 0 && WalletCoinsCenter.token == accessToken && synced != null) {
            account = account.copy(coins = synced)
        }
    }
    val pending = { showCapsule(ShellCopy.pending) }
    // 动态记录点赞 / 表情选择 / 表情弹框索引：提升到页面根部，弹框全屏固定底部（不随内容滚动）。
    val momentLiked = remember { mutableStateListOf(false, false, false, false) }
    val momentPicked = remember { mutableStateListOf<PublicRaster?>(null, null, null, null) }
    var reactionSheetFor by remember { mutableIntStateOf(-1) }
    // 弹层打开时同样隐藏底部 Tab（否则 Tab 会盖在弹层上方，比如「添加表情」被 dock 遮住）。
    // 首页搜索态弹出公共 ShellKeyboard 时同样隐藏底部 dock，避免 dock 盖住键盘还有「取消/关闭」行。
    val dockHidden = MeHomeRules.hidesDock(place) || sheet != MeSheet.None || reactionSheetFor >= 0 ||
        (place == MePlace.Root && searchOn && searchKeyboard)
    LaunchedEffect(dockHidden) { onDockHidden(dockHidden) }
    // 二级页页头固定在顶部（不随滚动内容滚动），只有内容区滚动。
    val navTitle: String? = when (place) {
        MePlace.Notice -> "通知"
        MePlace.Edit -> "编辑资料"
        MePlace.Settings -> "设置"
        MePlace.Contact -> "联系"
        MePlace.Account -> "账号信息"
        MePlace.Creator -> "创作者设置"
        MePlace.Security, MePlace.SecurityBound -> "登录与安全"
        else -> null
    }
    val navBack: () -> Unit = {
        place = when (place) {
            MePlace.Contact, MePlace.Account -> MePlace.Settings
            MePlace.Creator -> MePlace.Account
            MePlace.Security -> MePlace.Settings
            MePlace.SecurityBound -> MePlace.Security
            MePlace.Settings -> if (shopSettingsExternal) {
                shopSettingsExternal = false
                shopReturn = false
                onShopSettingsBack()
                MePlace.Root
            } else if (shopReturn) MePlace.Shop else MePlace.Root
            MePlace.Shop -> MePlace.Root
            else -> MePlace.Root
        }
    }
    // 系统返回（含左右边缘侧滑返回手势）与左上返回钮同一条路径：先关弹层/表情弹框，再逐级退回上一页；
    // 我的首页根页搜索态先退搜索，否则回首页 tab——不能让系统返回直接结束 Activity 掉到登录页/桌面。
    BackHandler {
        when {
            reactionSheetFor >= 0 -> reactionSheetFor = -1
            sheet != MeSheet.None -> sheet = MeSheet.None
            place != MePlace.Root -> navBack()
            searchOn -> {
                searchOn = false
                searchQuery = ""
                searchKeyboard = false
            }
            else -> onBackToHome()
        }
    }
    CompositionScale(density, MeHomeRules.typeScale(typeSize)) {
        // 通知页（附件版）：纯白底 + 顶部固定渐变 header（overlay），其余页保持 ShellTone.page。
        Box(Modifier.fillMaxSize().background(when { place == MePlace.Notice && !DarkModeCenter.active -> Color.White; else -> ShellTone.page })) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(pageScroll)
                        .padding(bottom = dockPad + if (MeHomeRules.showsPlus(place)) 88.dp else 24.dp),
                ) {
                // 二级页固定渐变顶栏（overlay）在滚动列内的占位：56 栏高（通知页正文自带 68 = 56 + 12 渐隐区）。
                if (navTitle != null && place != MePlace.Notice) {
                    MePageWidth { width -> Spacer(Modifier.height(meDesignDp(56f, width).dp)) }
                }
                when (place) {
                    MePlace.Root -> RootBody(
                        account = account,
                        loading = !accountLoaded,
                        accessToken = accessToken,
                        face = face,
                        tab = tab,
                        onTab = { next ->
                            tab = next
                            if (next != MeTab.Packs) {
                                searchOn = false
                                searchQuery = ""
                                searchKeyboard = false
                            }
                        },
                        searching = searchOn,
                        searchQuery = searchQuery,
                        onEdit = { place = MePlace.Edit },
                        onLogout = onLogout,
                        schoolLine = MeHomeRules.headerSchoolLine(schoolName, grade, account.age),
                        liked = momentLiked,
                        picked = momentPicked,
                        onMomentLike = { momentLiked[it] = !momentLiked[it] },
                        onAddReaction = { reactionSheetFor = it },
                        onPending = pending,
                        onShop = { shopReturn = false; place = MePlace.Shop },
                    )
                    MePlace.Notice -> MePageWidth { width -> NoticeBody(width, pending) }
                    MePlace.Edit -> MePageWidth { width ->
                        EditBody(
                            width,
                            account,
                            privatePage,
                            country,
                            grade,
                            schoolName,
                            { privatePage = it },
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
                            onLanguage = { sheet = MeSheet.Language },
                            onType = { sheet = MeSheet.Type },
                            onContact = { place = MePlace.Contact },
                            onAccount = { place = MePlace.Account },
                            onSecurity = { place = MePlace.Security },
                            onDelete = { sheet = MeSheet.Delete },
                            onLogout = onLogout,
                            onPending = pending,
                            darkPurchased = DarkModeCenter.purchased,
                            darkEnabled = DarkModeCenter.active,
                            onDarkToggle = { want ->
                                if (!DarkModeCenter.purchased || darkBusy) return@SettingsBody
                                darkBusy = true
                                darkScope.launch {
                                    val res = withContext(Dispatchers.IO) { ShopRemote.setDarkMode(accessToken, want) }
                                    darkBusy = false
                                    if (res.authExpired) onAuthExpired("登录已失效")
                                    else if (res.ok && res.snapshot != null) DarkModeCenter.apply(res.snapshot)
                                }
                            },
                        )
                    }
                    MePlace.Contact -> MePageWidth { width -> ContactBody(width, pending) }
                    MePlace.Account -> MePageWidth { width -> AccountBody(width, account.userId, versionName, versionCode, { place = MePlace.Creator }, pending) }
                    MePlace.Creator -> MePageWidth { width -> CreatorBody(width, showWordmark, MeHomeRules.typeLabel(typeSize), { showWordmark = it }, { sheet = MeSheet.Type }, pending) }
                    MePlace.Security -> MePageWidth { width ->
                        SecurityBody(
                            width,
                            account.regionCode,
                            bound = false,
                            forgotBanner = forgotBanner,
                            onBanner = { forgotBanner = it },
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
                            { sheet = it },
                            pending,
                        )
                    }
                    else -> Unit
                }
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
            if (place == MePlace.Shop) {
                Box(Modifier.fillMaxSize()) {
                    ShopFlow(
                        accessToken = accessToken,
                        onBack = { place = MePlace.Root },
                        onOpenSettings = { shopReturn = true; place = MePlace.Settings },
                        onOpenLive = onOpenLive,
                        onAuthExpired = onAuthExpired,
                    )
                }
            }
            // 二级页固定渐变顶栏（参考附件）：叠在滚动内容之上，内容从顶栏下方滚过。
            // 通知页 = 白底渐变；设置及所有子页、编辑资料 = 页面底色 ShellTone.page 渐变（返回钮均贴左 16，与内容区对齐）。
            if (navTitle != null) {
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()) {
                    MePageWidth { width ->
                        if (place == MePlace.Notice) MeNoticeTopBar(navTitle, width, navBack)
                        else MeNavBar(navTitle, width, navBack)
                    }
                }
            }
            // 我的首页固定顶栏（参考附件）：页面底色渐变透明背景，叠在滚动内容之上；滚动到顶栏遮住大头像时，
            // 左侧昵称淡出、交叉淡入「小头像 + 昵称」，再露出头像时恢复；搜索态整行换成搜索胶囊 + 取消。
            if (place == MePlace.Root) {
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()) {
                    MePageWidth { width ->
                        MeRootTopBar(
                            account = account,
                            face = face,
                            loading = !accountLoaded,
                            contentWidthDp = width,
                            scrollPx = pageScroll.value,
                            searching = searchOn,
                            query = searchQuery,
                            onSearchQuery = { searchQuery = it },
                            onSearch = {
                                tab = MeTab.Packs
                                searchQuery = ""
                                searchOn = true
                                searchKeyboard = true
                            },
                            onSearchClose = {
                                searchOn = false
                                searchQuery = ""
                                searchKeyboard = false
                            },
                            onNotice = { place = MePlace.Notice },
                            onSettings = { place = MePlace.Settings },
                        )
                    }
                }
            }
            // 公共组件 MomentReactionSheet：贴页面根部渲染，全屏遮罩 + 固定底部浮动弹框。
            if (reactionSheetFor >= 0) {
                MomentReactionSheet(
                    reactions = LiveHomeRules.reactionOptions,
                    onDismiss = { reactionSheetFor = -1 },
                    onPick = { asset ->
                        momentPicked[reactionSheetFor] = asset
                        reactionSheetFor = -1
                    },
                    scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat()),
                )
            }
            // 我的首页搜索态：公共 ShellKeyboard 贴底（与知识包首页搜索、组团学习搜索同一套），输入实时过滤「知识包」tab。
            if (place == MePlace.Root && searchOn && searchKeyboard) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                    ShellKeyboard(
                        onInsert = { searchQuery += it },
                        onDelete = { if (searchQuery.isNotEmpty()) searchQuery = searchQuery.dropLast(1) },
                        onDone = { searchKeyboard = false },
                    )
                }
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
    loading: Boolean,
    accessToken: String,
    face: String,
    tab: MeTab,
    onTab: (MeTab) -> Unit,
    searching: Boolean,
    searchQuery: String,
    onEdit: () -> Unit,
    onLogout: () -> Unit,
    schoolLine: String,
    liked: List<Boolean>,
    picked: List<PublicRaster?>,
    onMomentLike: (Int) -> Unit,
    onAddReaction: (Int) -> Unit,
    onPending: () -> Unit,
    onShop: () -> Unit,
) {
    val context = LocalContext.current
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
            if (loading) {
                MeHeaderSkeleton(contentWidth)
            } else {
                Header(
                    face = face,
                    contentWidthDp = contentWidth,
                    schoolLine = schoolLine,
                    onEdit = onEdit,
                    onPending = onPending,
                    searching = searching,
                )
            }
            Tabs(tab, onTab, contentWidth)
            if (loading) {
                MeTabSkeleton(contentWidth)
            } else when (tab) {
                MeTab.Activity -> ActivityTab(liked, picked, onMomentLike, onAddReaction, onPending, contentWidth)
                MeTab.Data -> DataTab(account.coins, onPending, contentWidth, onShop)
                MeTab.Packs -> PacksTab(onPending, contentWidth, searchQuery, searching)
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
        // 二级页内容本身就是一列（MeNavBar/Spacer/卡片…），必须放在 Column 里；
        // 放进 Box 会让所有子项在顶部重叠（设置页/登录与安全整页错乱的根因）。
        Column(Modifier.width(columnWidth).align(Alignment.TopCenter)) {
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
    diameter: Float = MeDynamicSpec.iconButtonDp.toFloat(),
) {
    CircleIconButton(
        onClick = onClick,
        scale = meDesignDp(1f, contentWidthDp),
        diameter = diameter,
        showEdge = DarkModeCenter.active,
        modifier = Modifier.semantics { contentDescription = description },
        icon = { ChatHeaderAlignedCircleMark(kind, Modifier.fillMaxSize()) },
    )
}

/**
 * 我的首页固定顶栏（参考附件 4d1edb02）：常驻页面顶部、页面底色 [ShellTone.page] → 透明竖向渐变（底部多留 10 渐隐区），
 * 内容从下方滚过并渐隐。
 * - 普通态：左侧昵称（28 bold），右侧 查找/通知/设置 三圆钮（Ø40）。
 * - 滚动遮挡态：大头像顶缘被顶栏遮住（[MeCompactHeader.alpha] 0→1）时，左侧昵称淡出、交叉淡入「小头像 Ø36 + 昵称」；
 *   再滑回露出头像时反向恢复。
 * - 搜索态：整行换成公共 [ShellSearchField]（「搜索我的知识包…」）+「取消」（与知识包首页搜索态一致）。
 */
@Composable
private fun MeRootTopBar(
    account: ShellAccount,
    face: String,
    loading: Boolean,
    contentWidthDp: Float,
    scrollPx: Int,
    searching: Boolean,
    query: String,
    onSearchQuery: (String) -> Unit,
    onSearch: () -> Unit,
    onSearchClose: () -> Unit,
    onNotice: () -> Unit,
    onSettings: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    val density = LocalDensity.current
    // 内容坐标：顶栏占位 48（nickTop 8 + 圆钮 40）+ 头像上间距 13.5 → 大头像顶缘 61.5；固定顶栏底缘 48。
    val avatarTopPx = with(density) { px(MeDynamicSpec.nickTopDp + MeDynamicSpec.iconButtonDp + MeDynamicSpec.avatarTopGapDp).toPx() }
    val barBottomPx = with(density) { px(MeDynamicSpec.nickTopDp + MeDynamicSpec.iconButtonDp.toFloat()).toPx() }
    val fadeRangePx = with(density) { px(MeCompactHeader.FADE_RANGE_DP).toPx() }
    val compact = MeCompactHeader.alpha(scrollPx.toFloat(), avatarTopPx, barBottomPx, fadeRangePx)
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(ShellTone.page, ShellTone.page.copy(alpha = 0f))))
            .padding(bottom = 10.dp),
    ) {
        if (searching) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()), vertical = px(8f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) { ShellSearchField(query, "搜索我的知识包…", onSearchQuery, submitState = true) }
                Text(
                    "取消",
                    style = meStyle(meSc, FontWeight.SemiBold, 15, 20, ShellTone.brand, contentWidthDp),
                    modifier = rememberQuietClick(onSearchClose).padding(start = px(12f)),
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
                    .padding(top = px(MeDynamicSpec.nickTopDp.toFloat()))
                    .height(px(MeDynamicSpec.iconButtonDp.toFloat())),
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().padding(end = px(MeDynamicSpec.iconGapDp.toFloat())),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    if (loading) {
                        SkeletonBlock(
                            Modifier.width(px(132f)).height(px(30f)),
                            cornerRadius = px(10f).value,
                        )
                    } else {
                    // 未遮挡：纯昵称（原样，底部对齐）。
                    Text(
                        account.nickname,
                        style = MeDynamicType.nick(contentWidthDp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer { alpha = 1f - compact },
                    )
                    // 遮挡态：小头像 Ø36 + 昵称，与纯昵称交叉淡入淡出。
                    Row(
                        Modifier.graphicsLayer { alpha = compact },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(px(8f)),
                    ) {
                        ZooFace(face, Modifier.requiredSize(px(36f)).clip(CircleShape))
                        Text(
                            account.nickname,
                            style = MeDynamicType.nick(contentWidthDp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.iconGapDp.toFloat()))) {
                    MeCircleIcon(CircleIconKind.Search, "查找", contentWidthDp, onSearch)
                    MeCircleIcon(CircleIconKind.Bell, "通知", contentWidthDp, onNotice)
                    MeCircleIcon(CircleIconKind.Settings, "设置", contentWidthDp, onSettings)
                }
            }
        }
    }
}

@Composable
private fun Header(
    face: String,
    contentWidthDp: Float,
    schoolLine: String,
    onEdit: () -> Unit,
    onPending: () -> Unit,
    searching: Boolean,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    // 顶部昵称行已改为固定顶栏 MeRootTopBar（overlay 在页面根部）：滚动列内保留同高占位——
    // 普通态 48（nickTop 8 + 圆钮 40），搜索态 60（ShellSearchField 44 + 上下 8）。
    Spacer(Modifier.height(px(if (searching) 60f else MeDynamicSpec.nickTopDp + MeDynamicSpec.iconButtonDp.toFloat())))
    Row(
        Modifier.padding(
            start = px(MeDynamicSpec.pageInsetDp.toFloat()),
            top = px(MeDynamicSpec.avatarTopGapDp.toFloat()),
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.requiredSize(px(MeDynamicSpec.avatarDp.toFloat()))) {
            ZooFace(face, Modifier.requiredSize(px(MeDynamicSpec.avatarDp.toFloat())).clip(CircleShape).then(rememberQuietClick(onEdit)))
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
            Modifier.padding(start = px(MeDynamicSpec.metaStartDp.toFloat())),
            verticalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.metaGapDp.toFloat())),
        ) {
            // 标准版：两行文案相对头像垂直居中（原始 APP 头像 96.6、顶缘 61.5 内容坐标）。
            val school = schoolLine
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
            },
        horizontalArrangement = Arrangement.spacedBy(px(MeDynamicSpec.tabLabelGapDp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 原始 APP：四项从左侧起按固定间距排（原始 ink 间隙 26pt），当前项仅加粗、无下划线。
        listOf(MeTab.Activity, MeTab.Data, MeTab.Packs, MeTab.School).forEachIndexed { index, item ->
            val selected = item == tab
            Box(
                rememberQuietClick { onTab(item) }.fillMaxHeight(),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    MeHomeRules.tabs[index],
                    style = if (selected) MeDynamicType.tabOn(contentWidthDp) else MeDynamicType.tabOff(contentWidthDp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun ActivityTab(
    liked: List<Boolean>,
    picked: List<PublicRaster?>,
    onMomentLike: (Int) -> Unit,
    onAddReaction: (Int) -> Unit,
    onPending: () -> Unit,
    contentWidthDp: Float,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    val scale = publicContentScale(contentWidthDp)
    val removed = remember { mutableStateListOf(false, false) }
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
            // 原始 APP（01 动态）：邀请横幅紧跟头部为第 1 段（figma 稿挪到了第 6 段、学习组之后）。
            MeInviteCard(contentWidthDp) { ShareFlowCenter.openInvite() }
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            SectionHeader(title = "好友（1）", onAction = onPending, scale = scale, trailing = SectionTrailing.ViewAll)
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            MeFriendCard(contentWidthDp, onPending)
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            Box(rememberQuietClick(onPending)) {
                SectionHeader(title = "排行榜", scale = scale, trailing = SectionTrailing.None)
            }
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            MeRankCard(contentWidthDp, onPending)
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            SectionHeader(title = "可能认识的人", onAction = onPending, scale = scale, trailing = SectionTrailing.ViewAll)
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
            SectionHeader(title = "学校里的知识包", onAction = onPending, scale = scale, trailing = SectionTrailing.ViewAll)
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
            SectionHeader(title = "你的学习组", onAction = onPending, scale = scale, trailing = SectionTrailing.Plus)
            Spacer(Modifier.height(px(MeDynamicSpec.friendCardGapDp)))
            MeGroupRow(contentWidthDp, onPending)
            Spacer(Modifier.height(px(MeDynamicSpec.sectionGapDp.toFloat())))
            SectionHeader(title = "动态记录", scale = scale, trailing = SectionTrailing.None)
            Spacer(Modifier.height(px(16f)))
            // 动态记录：与 Live 首页共用公共组件 MomentCard（figma 动态卡），不再维护私有卡片。
            Column(verticalArrangement = Arrangement.spacedBy(px(16f))) {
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
                        onLike = { onMomentLike(index) },
                        onAddReaction = { onAddReaction(index) },
                        avatar = { ShellImage(LiveHomeRules.portrait(moment.name), Modifier.fillMaxSize(), crop = true) },
                        scale = scale,
                    )
                }
            }
        }
    }
}

/** 01 稿卡片阴影：0 7px 18px 5% + 0 1px 3px 3% + 1px 发丝描边。 */
@Composable
private fun Modifier.meFeedCard(contentWidthDp: Float, radius: Float): Modifier {
    val px = { designPx: Float -> meDesignDp(designPx, contentWidthDp).dp }
    val shape = RoundedCornerShape(px(radius))
    return this
        .dropShadow(shape, Shadow(radius = px(18f), spread = 0.dp, offset = DpOffset(0.dp, px(7f)), color = Color(0x0D0F172A)))
        .dropShadow(shape, Shadow(radius = px(3f), spread = 0.dp, offset = DpOffset(0.dp, px(1f)), color = Color(0x080F172A)))
        .clip(shape)
        .border(px(1f), Color(0x0FE1E8F0), shape)
        .background(cn.com.qlutch.app.ui.qlutchSurface())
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
                .background(cn.com.qlutch.app.ui.qlutchSurface())
                .border(px(1.5f), cn.com.qlutch.app.ui.qlutchBorder(MeV2Tone.pillLine), RoundedCornerShape(px(20f))),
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

@Composable
private fun DataTab(coins: Long?, onPending: () -> Unit, contentWidthDp: Float, onShop: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
            .padding(top = px(12f)),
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
                        rememberQuietClick(onShop)
                            .height(px(36f))
                            .clip(RoundedCornerShape(px(18f)))
                            .background(cn.com.qlutch.app.ui.qlutchSurface())
                            .border(px(1.5f), ShellTone.line, RoundedCornerShape(px(18f)))
                            .padding(horizontal = px(12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("商店", style = meStyle(meSc, FontWeight.Bold, 14, 20, ShellTone.ink, contentWidthDp))
                    }
                }
            }
        }
        // 原始 APP：等级卡→横幅 0.0191H=16.1pt；横幅高 0.1195H=100.9pt（figma 稿 72pt）。
        Spacer(Modifier.height(px(16.1f)))
        // 新芽联赛横幅 358×100.9 r20 紫渐变。
        Row(
            rememberQuietClick(onPending)
                .fillMaxWidth()
                .height(px(100.9f))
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
            MeIconMark(MeIcon.RowArrow, Color.White, Modifier.requiredSize(px(8.36f), px(15.17f)))
        }
        Spacer(Modifier.height(px(26f)))
        // 萌宠图鉴标题行 + 横滚卡 128.4 宽（原始 APP：第三卡右缘出屏）。
        Row(Modifier.fillMaxWidth().height(px(24f)), verticalAlignment = Alignment.CenterVertically) {
            Text("萌宠图鉴", style = MeV2Type.section(contentWidthDp), modifier = Modifier.weight(1f))
            Text("查看全部", style = MeV2Type.cardSub(contentWidthDp), modifier = rememberQuietClick(onPending))
        }
        Spacer(Modifier.height(px(8.67f)))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(px(8.4f)),
        ) {
            Box(Modifier.requiredSize(px(128.4f), px(112f)).meFeedCard(contentWidthDp, 18f), contentAlignment = Alignment.Center) {
                Box(Modifier.requiredSize(px(88f))) {
                    MeProgressRing(0.75f, px(88f), px(3f))
                    PublicRasterImage(PublicRaster.PetEgg, Modifier.requiredSize(px(80f)).align(Alignment.Center))
                }
            }
            Box(Modifier.requiredSize(px(128.4f), px(112f)).meFeedCard(contentWidthDp, 18f), contentAlignment = Alignment.Center) {
                PublicRasterImage(PublicRaster.PetDolphin, Modifier.requiredSize(px(88f)))
            }
            Box(Modifier.requiredSize(px(128.4f), px(112f)).meFeedCard(contentWidthDp, 18f), contentAlignment = Alignment.Center) {
                PublicRasterImage(PublicRaster.PetDeer, Modifier.requiredSize(px(88f)))
            }
        }
        // ---- 02 数据-完整滚动 下半部分（specs/31 尾部）：热门收藏 3 卡 + 徽章 3 卡（112×146 r18）----
        Spacer(Modifier.height(px(24f)))
        Text("热门收藏", style = MeV2Type.section(contentWidthDp))
        Spacer(Modifier.height(px(4f)))
        // 原始 APP：热门收藏卡 415px=128.4 宽、gap 27px=8.4，横滚（第三卡右缘出屏）。
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(px(8.4f)),
        ) {
            MeHomeRules.favorites.forEach { fav ->
                MeDataCell(contentWidthDp, meFavRaster(fav.name), fav.name, fav.days, widthPx = 128.4f, heightPx = 146f)
            }
        }
        Spacer(Modifier.height(px(25f)))
        Text("徽章", style = MeV2Type.section(contentWidthDp))
        Spacer(Modifier.height(px(4f)))
        // 原始 APP 徽章为两列大卡（565×494px=174.9×152.9pt，行/列 gap 8.2），3 项排成 2 行（第二行右侧留空）。
        Column(verticalArrangement = Arrangement.spacedBy(px(8.2f))) {
            listOf(0, 2).forEach { start ->
                Row(horizontalArrangement = Arrangement.spacedBy(px(8.2f))) {
                    for (i in start until minOf(start + 2, MeHomeRules.badges.size)) {
                        val badge = MeHomeRules.badges[i]
                        MeDataCell(
                            contentWidthDp,
                            meBadgeRaster(badge.name),
                            badge.name,
                            badge.detail,
                            widthPx = 174.9f,
                            heightPx = 152.9f,
                            iconPx = 88f,
                        )
                    }
                }
            }
        }
    }
}

/** 数据 tab 收藏/徽章卡 r18：图标 + 14 bold 标题 + 12 灰副标（尺寸按原始 APP 实测传入）。 */
@Composable
private fun MeDataCell(
    contentWidthDp: Float,
    asset: PublicRaster,
    title: String,
    sub: String,
    widthPx: Float,
    heightPx: Float,
    iconPx: Float = 72f,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    MeCard(contentWidthDp, Modifier.requiredSize(px(widthPx), px(heightPx)), radius = 18f) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(px(14f)))
            PublicRasterImage(asset, Modifier.requiredSize(px(iconPx)))
            Spacer(Modifier.height(px(8f)))
            Text(title, style = meStyle(meSc, FontWeight.Bold, 14, 20, ShellTone.ink, contentWidthDp), maxLines = 1)
            Spacer(Modifier.height(px(2f)))
            Text(sub, style = meStyle(meSc, FontWeight.Normal, 12, 16, ShellTone.muted, contentWidthDp), maxLines = 1)
        }
    }
}

private fun meFavRaster(name: String): PublicRaster = when (name) {
    "龙" -> PublicRaster.FavDragon
    "海豚" -> PublicRaster.FavDolphin
    "小鸡" -> PublicRaster.FavChick
    else -> PublicRaster.Star
}

private fun meBadgeRaster(name: String): PublicRaster = when (name) {
    "最长连续学习" -> PublicRaster.BadgeFlame
    "知识卡" -> PublicRaster.BadgeCap
    "皇冠" -> PublicRaster.BadgeCrown
    else -> PublicRaster.Star
}



@Composable
private fun PacksTab(onPending: () -> Unit, contentWidthDp: Float, query: String = "", filtering: Boolean = false) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    val scale = publicContentScale(contentWidthDp)
    // 知识包卡片统一复用知识包首页的公共组件 KnowledgePack(ListRow, Mine)：白卡 r24 + 左侧色条 16 + 标题 17 bold / 副标 14
    // + 右侧 ⋮/立体进度环一列（贴右 10）；原私有 76 高色条卡已删除。
    // 原始 APP 实测卡间距 40px=13.9pt（figma 稿 10pt）。
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = px(MeDynamicSpec.pageInsetDp.toFloat()))
            .padding(top = px(12f)),
        verticalArrangement = Arrangement.spacedBy(px(13.9f)),
    ) {
        MeHomeRules.demoPacks.forEachIndexed { index, pack ->
            // 搜索态：与知识包首页搜索一致，按标题实时过滤（忽略大小写）；不命中不渲染。
            if (filtering && !pack.title.contains(query, ignoreCase = true)) return@forEachIndexed
            KnowledgePack(
                layout = PackLayout.ListRow,
                owner = PackOwner.Mine,
                title = pack.title,
                meta = pack.cards,
                accent = mePackBars[index % mePackBars.size],
                onOpen = { if (!MeHomeRules.demoPackOpensPage(pack)) onPending() },
                // ⋮ 弹框在公共 KnowledgePack 内部（编辑/分享/移动/复制/归档）；本页示例数据无真实操作，选中后走待开放提示。
                onMenuAction = { onPending() },
                progressPercent = mePackProgress[index % mePackProgress.size],
                scale = scale,
            )
        }
    }
}

@Composable
private fun SchoolTab(contentWidthDp: Float, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    if (!MeHomeRules.schoolHasAccountData()) {
        // 原始 APP 空态：浅色圆底 Ø96.6pt（0.2476W，色 rgb(241,244,249)）+ 内螺旋 ~50pt，圆底底→文案 22.6pt。
        Box(Modifier.fillMaxWidth().padding(top = px(53.5f)), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(px(22.6f)),
            ) {
                Box(
                    Modifier.requiredSize(px(96.6f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF1F4F9))),
                    contentAlignment = Alignment.Center,
                ) {
                    PublicRasterImage(PublicRaster.EmptySpiral, Modifier.requiredSize(px(50f)))
                }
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
private fun NoticeBody(contentWidthDp: Float, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    // 附件版通知页：通栏白底列表，固定顶栏占位 68（56 栏高 + 12 渐隐区），行间 1pt 分隔线（左右缩进 16）。
    // 行由内部通知消息行组件 MeNoticeRow 按状态值渲染（回关 / 被超越 / 请求回关 / 关注了你 / 好友消息）。
    Column(Modifier.fillMaxWidth().background(cn.com.qlutch.app.ui.qlutchSurface())) {
        Spacer(Modifier.height(px(68f)))
        // 顶栏下方首条分隔线（附件 y≈115.7 设计，位于顶栏下 12）：与行间分隔线同规格。
        Box(Modifier.padding(horizontal = px(16f)).fillMaxWidth().height(px(1f)).background(MeV2Tone.noticeDivider))
        meNoticeDemoItems.forEachIndexed { index, item ->
            MeNoticeRow(
                item = item,
                contentWidthDp = contentWidthDp,
                onFollowBack = onPending,
                onWave = onPending,
                onChat = onPending,
                showDivider = index != meNoticeDemoItems.lastIndex,
            )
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
    onSheet: (MeSheet) -> Unit,
    onClearSchool: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Spacer(Modifier.height(px(12f)))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredSize(px(96f))) {
            ZooFace(account.avatarSlug, Modifier.requiredSize(px(96f)).clip(CircleShape).then(rememberQuietClick { onSheet(MeSheet.Avatar) }))
            Box(
                rememberQuietClick { onSheet(MeSheet.Avatar) }
                    .align(Alignment.BottomEnd)
                    .offset(x = px(2f), y = px(2f))
                    .requiredSize(px(32f))
                    .clip(RoundedCornerShape(px(16f)))
                    .background(cn.com.qlutch.app.ui.qlutchSurface())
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
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        MeGhostButton("移除教育信息", contentWidthDp, widthPx = 326f) {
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
    // 原始 APP：键值行分隔线通栏（figma 稿两侧内缩 16pt）。
    Box(
        Modifier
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
            // 原始 APP（07 编辑资料）：每行「小标签上 + 大值下」两行堆叠，行高 84.8pt（figma 稿 65 单行）。
            .height(px(84.8f))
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
        Column(Modifier.weight(1f)) {
            Text(title, style = meStyle(meSc, FontWeight.Normal, 13, 18, ShellTone.muted, contentWidthDp))
            Spacer(Modifier.height(px(2f)))
            Text(value, style = meStyle(meSc, FontWeight.Medium, 18, 24, ShellTone.ink, contentWidthDp))
        }
        Spacer(Modifier.width(px(10f)))
        MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.requiredSize(px(16f), px(16f)))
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
    onLanguage: () -> Unit,
    onType: () -> Unit,
    onContact: () -> Unit,
    onAccount: () -> Unit,
    onSecurity: () -> Unit,
    onDelete: () -> Unit,
    onLogout: () -> Unit,
    onPending: () -> Unit,
    darkPurchased: Boolean = false,
    darkEnabled: Boolean = false,
    onDarkToggle: (Boolean) -> Unit = {},
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Spacer(Modifier.height(px(8f)))
    MePlanCard(contentWidthDp, onPending)
    // 原始 APP：方案卡→快捷卡 31pt（figma 稿 14pt）。
    Spacer(Modifier.height(px(31f)))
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
    // 原始 APP：语言是独立白卡（行高 91、标题+值两行左对齐+chevron，卡高 91），与下方大卡间距仅 5.9pt。
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        MeSettingRow(
            MeRowData(icon = MeIcon.LetterA, title = "语言", subtitle = localeLabel, onClick = onLanguage),
            contentWidthDp,
            showDivider = false,
            rowHeightPx = 91f,
        )
    }
    Spacer(Modifier.height(px(5.9f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            val accountRows = listOf(
                MeRowData(icon = MeIcon.Speaker, title = "声音", trailing = MeTrailing.Toggle, checked = sound, onToggle = onSound),
                MeRowData(icon = MeIcon.MusicNote, title = "音乐", trailing = MeTrailing.Toggle, checked = music, onToggle = onMusic),
                MeRowData(icon = MeIcon.Vibrate, title = "触感", trailing = MeTrailing.Toggle, checked = haptic, onToggle = onHaptic),
                if (darkPurchased) MeRowData(icon = MeIcon.Moon, title = "深色模式", trailing = MeTrailing.Toggle, checked = darkEnabled, onToggle = onDarkToggle)
                else MeRowData(icon = MeIcon.Moon, title = "深色模式", value = "从商店解锁", trailing = MeTrailing.Value, onClick = {}),
                MeRowData(icon = MeIcon.BellSlash, title = "免打扰", trailing = MeTrailing.Toggle, checked = dnd, onToggle = onDnd),
                MeRowData(icon = MeIcon.Envelope, title = "邮件提醒", trailing = MeTrailing.Toggle, checked = mailNotice, onToggle = onMail),
                MeRowData(icon = MeIcon.Envelope, title = "知识卡复习提醒", trailing = MeTrailing.Toggle, checked = reviewNotice, onToggle = onReview),
                MeRowData(icon = MeIcon.Broadcast, title = "知识包公开", trailing = MeTrailing.Toggle, checked = packPublic, onToggle = onPublic),
                // 原始 APP：字号的值也在标题下方第二行（非行右侧）。
                MeRowData(icon = MeIcon.LetterA, title = "字号", subtitle = typeLabel, onClick = onType),
                MeRowData(icon = MeIcon.Info, title = "账号信息", onClick = onAccount),
                MeRowData(icon = MeIcon.Lock, title = "登录与安全", onClick = onSecurity),
                // 退出登录：真实登出（AuthSession.logout 清本地会话 + 后台 revoke 服务端会话 → 回登录页）。
                MeRowData(icon = MeIcon.SignOut, title = "退出登录", onClick = onLogout),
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
    // 原始 APP：删除卡→法务链接 47.9pt（figma 稿 26pt）、页底留白 83.3pt（figma 稿 49pt）。
    Spacer(Modifier.height(px(48f)))
    Column(
        Modifier.fillMaxWidth().padding(bottom = px(58f)),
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
            // 原始 APP：第三条要点与 CTA 之间有虚线分隔（figma 稿缺）。
            Spacer(Modifier.height(px(9f)))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(px(1f))
                    .drawBehind {
                        drawLine(
                            color = MeV2Tone.navy.copy(alpha = 0.28f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = px(1f).toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(px(4f).toPx(), px(3f).toPx()), 0f),
                        )
                    },
            )
            Spacer(Modifier.height(px(9f)))
            Row(
                rememberQuietClick(onPending)
                    .fillMaxWidth()
                    .height(px(48f))
                    .clip(RoundedCornerShape(px(24f)))
                    .background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else MeV2Tone.navy)
                    .then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(px(2f), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(px(24f))) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(px(8f), Alignment.CenterHorizontally),
            ) {
                PublicRasterImage(PublicRaster.Rocket, Modifier.requiredSize(px(22f)))
                Text("试用无限版", style = meStyle(meSc, FontWeight.Bold, 16, 22, if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, contentWidthDp))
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
private fun ContactBody(contentWidthDp: Float, onPending: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var email by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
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
    // 原始 APP（18）：邮箱框底→「你的留言」标签 29.7pt（figma 稿 10pt）；留言框高 0.2507H=211.6pt（figma 140）；留言框底→发送按钮 42.7pt（figma 16）。
    Spacer(Modifier.height(px(30f)))
    Text("你的留言", style = MeV2Type.labelSm(contentWidthDp), modifier = Modifier.padding(horizontal = px(16f)))
    Spacer(Modifier.height(px(8f)))
    MeField(
        note,
        "把你想说的写在这里…",
        contentWidthDp,
        Modifier.padding(horizontal = px(16f)),
        gray = false,
        heightDp = 211.6f,
        singleLine = false,
        onValue = { note = it },
    )
    Spacer(Modifier.height(px(42.7f)))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        MePrimaryButton("发送留言", contentWidthDp, widthPx = 358f) {
            onPending()
        }
    }
}

@Composable
private fun AccountBody(
    contentWidthDp: Float,
    userId: String,
    versionName: String,
    versionCode: String,
    onCreator: () -> Unit,
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Spacer(Modifier.height(px(8f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        MeSettingRow(MeRowData(icon = MeIcon.Ticket, title = "创作者设置", onClick = onCreator), contentWidthDp, showDivider = false)
    }
    // 原始 APP：创作者卡→应用信息标题 0.0976W≈38pt（字形口径），figma 稿 8pt。
    Spacer(Modifier.height(px(30f)))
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
        // 原始 APP：键值行距 0.1675W=65.3pt（figma 稿 52pt）。
        Modifier.fillMaxWidth().height(px(65.3f)).padding(horizontal = px(16f)),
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
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Spacer(Modifier.height(px(8f)))
    MeCard(contentWidthDp, Modifier.padding(horizontal = px(16f))) {
        Column {
            // 原始 APP（20 创作者设置）：行高 84.7/105/105（figma 稿 65）；字号值在标题下方（非行右侧）。
            MeSettingRow(
                MeRowData(icon = MeIcon.LetterA, title = "字号", subtitle = typeLabel, onClick = onType),
                contentWidthDp,
                showDivider = true,
                rowHeightPx = 84.7f,
            )
            MeSettingRow(
                MeRowData(icon = MeIcon.WordmarkIcon, title = "显示词标", subtitle = "在答题顶栏显示 Qlutch 词标", trailing = MeTrailing.Toggle, checked = showWordmark, onToggle = onWordmark),
                contentWidthDp,
                showDivider = true,
                rowHeightPx = 105f,
            )
            MeSettingRow(
                MeRowData(icon = MeIcon.GradCap, title = "加入创作者学校", subtitle = "面向 UGC 创作者的非公开学校", onClick = onPending),
                contentWidthDp,
                showDivider = false,
                rowHeightPx = 105f,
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
    onSheet: (MeSheet) -> Unit,
    onPending: () -> Unit,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    if (forgotBanner) {
        Spacer(Modifier.height(px(4f)))
        MeForgotBanner(contentWidthDp) { onBanner(false) }
    }
    // 原始 APP（21）：段间距 7.24%H=61pt（figma 稿 43pt）→ 标签上下各 21 + 标签行高 28 约 61。
    Spacer(Modifier.height(px(8f)))
    MeSectionLabel("手机", contentWidthDp)
    MeSecurityCard(contentWidthDp, MeIcon.Phone, region.ifBlank { "+86" }, "修改或移除", showArrow = true) {
        onSheet(MeSheet.Phone)
    }
    Spacer(Modifier.height(px(21f)))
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
    Spacer(Modifier.height(px(21f)))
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
    Spacer(Modifier.height(px(21f)))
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
                // 原始 APP：登录与安全页卡片高 0.1000H=84.4pt（figma 稿 69pt）。
                .height(px(84.4f))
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
                MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.requiredSize(px(16f), px(16f)))
            }
        }
    }
}

@Composable
private fun MeSocialRow(contentWidthDp: Float, google: Boolean, onBind: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Row(
        // 原始 APP：社交卡 0.1919H（两行）→ 每行 80.5pt（figma 稿 58pt）。
        Modifier.fillMaxWidth().height(px(80.5f)).padding(horizontal = px(16f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 原始 APP（21）：社交行图标底圆 d≈34.4（9.74% 卡宽，figma 28）；文本列左缘 66（figma 54）。
        if (google) {
            Box(
                Modifier
                    .requiredSize(px(34.4f))
                    .clip(CircleShape)
                    .background(MeV2Tone.iconCircle),
                contentAlignment = Alignment.Center,
            ) {
                Text("G", style = meStyle(meSc, FontWeight.Bold, 15, 18, MeV2Tone.googleBlue, contentWidthDp))
            }
        } else {
            Box(
                Modifier
                    .requiredSize(px(34.4f))
                    .clip(CircleShape)
                    .background(MeV2Tone.appleBlack),
                contentAlignment = Alignment.Center,
            ) {
                MeIconMark(MeIcon.AppleLogo, Color.White, Modifier.requiredSize(px(18f), px(18f)))
            }
        }
        Spacer(Modifier.width(px(15.6f)))
        Text(if (google) "Google" else "Apple", style = MeV2Type.rowTitle(contentWidthDp), modifier = Modifier.weight(1f))
        Box(
            rememberQuietClick(onBind)
                // 原始 APP：Link 按钮 0.2476W=96.6pt 宽 × 40.3pt 高（figma 稿 64×34）。
                .requiredSize(px(96.6f), px(40.3f))
                .clip(RoundedCornerShape(px(20.1f)))
                .background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else MeV2Tone.navy)
                .then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(px(2f), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(px(20.1f))) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text("绑定", style = meStyle(meSc, FontWeight.Bold, 14, 20, if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, contentWidthDp))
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
                .background(cn.com.qlutch.app.ui.qlutchSurface())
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
        MeSheet.Avatar -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> AvatarSheet(width, account.avatarSlug, onClose, onPending) }
        MeSheet.Name -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> FieldSheet(width, "姓名", account.nickname.ifBlank { "" }, onClose) }
        MeSheet.Age -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> FieldSheet(width, "年龄", account.age.ifBlank { "" }, onClose) }
        MeSheet.Country -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> CountrySheet(width, country, onCountry, onClose) }
        MeSheet.School -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> SchoolSheet(width, onSchool) }
        MeSheet.Grade -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> GradeSheet(width, grade, onGrade) }
        MeSheet.Language -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> LanguageSheet(width, locale, onLocale) }
        MeSheet.Type -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> TypeSheet(width, typeSize, onType) }
        MeSheet.Phone -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> PhoneSheet(width, account.regionCode, onPending) }
        MeSheet.AddEmail -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> AddEmailSheet(width, onSent) }
        MeSheet.EditEmail -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> EditEmailSheet(width, onPending) }
        MeSheet.EmailSent -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> SentSheet(width) }
        MeSheet.AddPassword -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> PasswordSheet(width, changing = false, onClose, onPending, onForgotBanner) }
        MeSheet.ChangePassword -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> PasswordSheet(width, changing = true, onClose, onPending, onForgotBanner) }
        MeSheet.Delete -> MeSheetChrome(meSheetTitle(sheet), onClose) { width -> DeleteSheet(width, deleteText, onDeleteText) }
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
    // 原始 APP（08/09）：页签顺序「自定义 | 头像」；无选中下划线，页签下一条整宽浅灰分隔线。
    Row(Modifier.fillMaxWidth().height(px(44f))) {
        listOf(true, false).forEach { isCustom ->
            val selected = customTab == isCustom
            Box(
                rememberQuietClick { customTab = isCustom }
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Text(
                    if (isCustom) "自定义" else "头像",
                    style = meStyle(meSc, if (selected) FontWeight.Bold else FontWeight.Normal, 16, 22, if (selected) ShellTone.ink else if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else Color(0xFF9298BC), contentWidthDp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
    Box(Modifier.padding(horizontal = px(16f)).fillMaxWidth().height(px(1f)).background(MeV2Tone.divider))
    if (!customTab) {
        Spacer(Modifier.height(px(16f)))
        // 原始 APP（08）：滚动裁切容器可见 ≈4.5 行（网格区占 44.41%H）；圆形头像格 Ø67.8（17.38%W），
        // 左右边距 34.7（8.89%W，内容区已缩 20 → 再缩 14.7）、列节距 84.4（gap 16.6）、行节距 84.7（gap 16.9）。
        Box(Modifier.fillMaxWidth().height(px(374.8f)).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = px(14.7f)),
                verticalArrangement = Arrangement.spacedBy(px(16.9f)),
            ) {
            meAvatarGrid.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(px(16.6f))) {
                    row.forEach { slug ->
                        val selected = slug != null && picked == slug
                        Box(
                            rememberQuietClick { if (slug != null) picked = slug }
                                .requiredSize(px(67.8f))
                                .clip(CircleShape)
                                .background(MeV2Tone.iconCircle)
                                .then(
                                    if (selected) {
                                        Modifier.border(px(2f), ShellTone.ink, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            val res = slug?.let(::zooFaceRes)
                            if (res != null) {
                                Image(
                                    painterResource(res),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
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
        }
        Spacer(Modifier.height(px(16f)))
        // 原始 APP（08）：色点 Ø39（10%W，figma 32）；节距 52.5（gap 13.5）；选中同尺寸加环。
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(px(13.5f))) {
            meAvatarPalette.forEachIndexed { index, color ->
                val selected = pickedColor == index
                Box(contentAlignment = Alignment.Center) {
                    if (selected) {
                        Box(
                            Modifier
                                .requiredSize(px(47f))
                                .clip(CircleShape)
                                .background(color ?: Color.White)
                                .then(if (color == null) Modifier.border(px(1.5f), cn.com.qlutch.app.ui.qlutchBorder(MeV2Tone.fieldBorder), CircleShape) else Modifier),
                        )
                        Box(Modifier.requiredSize(px(43f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()))
                        Box(Modifier.requiredSize(px(39f)).clip(CircleShape).background(color ?: Color.White))
                    } else {
                        Box(
                            Modifier
                                .requiredSize(px(39f))
                                .clip(CircleShape)
                                .background(color ?: Color.White)
                                .then(
                                    if (color == null) {
                                        Modifier.border(px(1.5f), cn.com.qlutch.app.ui.qlutchBorder(MeV2Tone.fieldBorder), CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                    if (selected) {
                        Box(
                            rememberQuietClick { pickedColor = index }
                                .requiredSize(px(47f)),
                        )
                    } else {
                        Box(
                            rememberQuietClick { pickedColor = index }
                                .requiredSize(px(39f)),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(px(24f)))
        // 原始 APP（08）：保存/取消同为 91.67%W=358pt 宽；取消是描边胶囊（figma 稿纯文字）。
        MePrimaryButton("保存", contentWidthDp, widthPx = 358f) { onClose() }
        Spacer(Modifier.height(px(12f)))
        MeGhostButton("取消", contentWidthDp, widthPx = 358f) { onClose() }
    } else {
        // 原始 APP（09）：两行居中大标题（L1 小 + L2 大字）、预览 170 r36、纵向节奏整体下移（预览顶 sheet-rel 0.383、
        // 预览→自拍 0.1031 sheet、上传→关闭 0.0344 sheet）；按钮宽 358（0.9167W）、间距 9。
        Spacer(Modifier.height(px(104f)))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("生成一个", style = meStyle(meSc, FontWeight.SemiBold, 17, 24, ShellTone.ink, contentWidthDp))
            Spacer(Modifier.height(px(4f)))
            Text("自定义头像", style = meStyle(meSc, FontWeight.Bold, 38, 46, ShellTone.ink, contentWidthDp))
        }
        Spacer(Modifier.height(px(26f)))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val res = current?.let(::zooFaceRes)
            if (res != null) {
                Image(
                    painterResource(res),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(px(170f)).clip(RoundedCornerShape(px(36f))),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier
                        .requiredSize(px(170f))
                        .clip(RoundedCornerShape(px(36f)))
                        .background(MeV2Tone.iconCircle),
                )
            }
        }
        Spacer(Modifier.height(px(84f)))
        // 原始 APP（09）：自拍/上传按钮宽 0.9167W=358pt、左右边距 16（figma 稿 350 / 20）。
        MePrimaryButton("自拍", contentWidthDp, widthPx = 358f) { onPending() }
        Spacer(Modifier.height(px(9f)))
        MeGhostButton("上传", contentWidthDp, widthPx = 358f) { onPending() }
        Spacer(Modifier.height(px(22f)))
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
    // 原始 APP（10/11）：标题与输入框之间无小标签、纯留白 34pt（figma 稿多一行 label）。
    Spacer(Modifier.height(px(34f)))
    MeField(text, label, contentWidthDp, onValue = { text = it })
    Spacer(Modifier.height(px(16f)))
    MePrimaryButton("保存", contentWidthDp) { onClose() }
}

@Composable
private fun CountrySheet(contentWidthDp: Float, picked: String, onPick: (String) -> Unit, onClose: () -> Unit) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    var query by remember { mutableStateOf("") }
    Spacer(Modifier.height(px(12f)))
    MeSearchField(query, "搜索国家或代码", contentWidthDp, { query = it }, height = cn.com.qlutch.app.ui.SearchCapsuleHeight.Size52, submitState = true)
    Spacer(Modifier.height(px(12f)))
    val list = MeHomeRules.filterCountries(query)
    list.forEachIndexed { index, name ->
        Row(
            rememberQuietClick {
                onPick(name)
                onClose()
            }
                .fillMaxWidth()
                .height(px(76.9f)),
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
    MeSearchField(query, "搜索你的学校", contentWidthDp, { query = it }, height = cn.com.qlutch.app.ui.SearchCapsuleHeight.Size52, submitState = true)
    Spacer(Modifier.height(px(12f)))
    val list = MeHomeRules.filterSchools(query)
    list.forEachIndexed { index, school ->
        Row(
            rememberQuietClick { onPick(school.name) }
                .fillMaxWidth()
                .height(px(85f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 原始 APP（13）：校徽 46.3（figma 36）；文本左缘 79.2（figma 72）→ 校徽 46.3 + 间隙 12.9。
            Box(
                Modifier
                    .requiredSize(px(46.3f))
                    .clip(RoundedCornerShape(px(13f)))
                    .background(MeV2Tone.schoolBadgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(school.mark, style = meStyle(meSc, FontWeight.Bold, 18, 22, ShellTone.brand, contentWidthDp))
            }
            Spacer(Modifier.width(px(12.9f)))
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
                    .background(if (selected) (if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else MeV2Tone.navy) else cn.com.qlutch.app.ui.qlutchSurface())
                    .then(
                        if (selected) {
                            if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(px(2f), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(px(24f))) else Modifier
                        } else {
                            Modifier.border(px(1.5f), cn.com.qlutch.app.ui.qlutchBorder(MeV2Tone.fieldBorder), RoundedCornerShape(px(24f)))
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    grade,
                    style = meStyle(meSc, FontWeight.Bold, 15, 22, if (selected) (if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White) else ShellTone.ink, contentWidthDp),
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
    MeSearchField(query, "搜索", contentWidthDp, { query = it }, height = cn.com.qlutch.app.ui.SearchCapsuleHeight.Size52, submitState = true)
    Spacer(Modifier.height(px(12f)))
    val list = MeHomeRules.filterLanguages(query)
    list.forEachIndexed { index, row ->
        val selected = row.code != null && row.code == locale
        Row(
            rememberQuietClick {
                if (MeHomeRules.localeCanApply(row.code) && row.code != null) onLocale(row.code)
            }
                .fillMaxWidth()
                .height(px(78.2f)),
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
    Spacer(Modifier.height(px(6f)))
    // 原始 APP（17）：行距 70.3→76.3 递增（figma 稿等距 56）。
    val typeRowHeights = floatArrayOf(70.3f, 72.1f, 74.2f, 76.3f)
    MeHomeRules.typeSizes.forEachIndexed { index, size ->
        Row(
            rememberQuietClick { onType(size) }
                .fillMaxWidth()
                .height(px(typeRowHeights[index.coerceAtMost(typeRowHeights.lastIndex)])),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 原始 APP（17）：选项标签是预览式字号阶梯（逐行放大，figma 稿统一 16）。
            val typeFontSp = intArrayOf(15, 17, 20, 24)[index.coerceAtMost(3)]
            Text(
                MeHomeRules.typeLabel(size),
                style = meStyle(meSc, FontWeight.Normal, typeFontSp, typeFontSp + 6, ShellTone.ink, contentWidthDp),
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
    Spacer(Modifier.height(px(4f)))
    Text("请输入新的手机号。我们会发一条验证码到你的手机，用来确认这是你的号码。", style = MeV2Type.body(contentWidthDp))
    Spacer(Modifier.height(px(10f)))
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
                    MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.requiredSize(px(16f), px(16f)))
                }
            }
        }
        Box(Modifier.weight(1f)) {
            MeField(number, "", contentWidthDp, onValue = { number = it })
        }
    }
    Spacer(Modifier.height(px(12f)))
    MePrimaryButton("发送验证码", contentWidthDp, enabled = number.isNotEmpty()) {
        onPending()
    }
    Spacer(Modifier.height(px(8f)))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "移除手机号",
            style = meStyle(meSc, FontWeight.Bold, 16, 22, ShellTone.muted, contentWidthDp),
            modifier = rememberQuietClick(onPending),
        )
        Spacer(Modifier.height(px(2f)))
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
    Spacer(Modifier.height(px(6f)))
    Text("当前邮箱地址", style = MeV2Type.labelSm(contentWidthDp))
    Spacer(Modifier.height(px(4f)))
    MeField("已绑定邮箱", "", contentWidthDp, readOnly = true, onValue = {})
    Spacer(Modifier.height(px(6f)))
    Text("新邮箱地址", style = MeV2Type.labelSm(contentWidthDp))
    Spacer(Modifier.height(px(4f)))
    MeField(text, "请输入新邮箱", contentWidthDp, onValue = { text = it })
    Spacer(Modifier.height(px(12f)))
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
    Spacer(Modifier.height(px(6f)))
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
        // 原始 APP（30）：警告块→提示行 39.3pt（figma 稿 21）；输入框高 65pt（figma 48）。
        Spacer(Modifier.height(px(32f)))
        Text(
            "请输入「删除我的账号」以确认",
            style = meStyle(meSc, FontWeight.Normal, 15, 22, ShellTone.muted, contentWidthDp),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(px(8f)))
        MeField(text, "删除我的账号", contentWidthDp, heightDp = 65f, onValue = onText)
        Spacer(Modifier.height(px(16f)))
        MePrimaryButton("删除账号", contentWidthDp, enabled = MeHomeRules.deleteCanSubmit(text)) { }
    }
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
private val mePackProgress = listOf(35, 60, 50, 80)

/** 05 稿学校热门包（author=null 即 by 官方）。 */
private data class MeHotPack(val title: String, val meta: String, val author: String?, val bar: Color)

private val meSchoolHotPacks = listOf(
    MeHotPack("力学基础", "71 张知识卡", null, Color(0xFF00BFA6)),
    MeHotPack("细胞与代谢", "105 张知识卡", "阿哲", Color(0xFF6C5CE7)),
    MeHotPack("英语词汇", "48 张知识卡", null, Color(0xFFFFC93C)),
    MeHotPack("阅读第一节", "12 张知识卡", "小周", Color(0xFFFF6B4A)),
    // 05 学校-有数据-完整滚动（specs/31 尾部）：再 6 张，共 10 张。
    MeHotPack("代数入门", "36 张知识卡", null, Color(0xFF3B6BFF)),
    MeHotPack("世界地理", "22 张知识卡", "陈默", Color(0xFF00BFA6)),
    MeHotPack("化学基础", "64 张知识卡", null, Color(0xFF6C5CE7)),
    MeHotPack("中国历史", "18 张知识卡", "林小夏", Color(0xFFFFC93C)),
    MeHotPack("阅读进阶", "27 张知识卡", null, Color(0xFFFF6B4A)),
    MeHotPack("生物实验", "19 张知识卡", "苏秋", Color(0xFF3B6BFF)),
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

/**
 * 圆形按钮对齐聊天页头：只给首页菜单、导入区「+」和「我的」五个圆钮用。
 * 仍画原来的 Phosphor regular 轮廓，再沿轮廓描 0.35 设计点（20 盒），可见线宽从约 1.25 到 1.6。
 * 不改公共 CircleIconMark 的默认绘制。
 */
@Composable
private fun ChatHeaderAlignedCircleMark(
    kind: CircleIconKind,
    modifier: Modifier = Modifier,
    tint: Color = cn.com.qlutch.app.ui.qlutchInk(cn.com.qlutch.app.ui.PublicTone.ink),
) {
    Canvas(modifier) {
        val side = size.minDimension
        val iconScale = side / cn.com.qlutch.app.ui.PhosphorRegular.VIEW
        val path = cn.com.qlutch.app.ui.phosphorOutline(
            cn.com.qlutch.app.ui.PhosphorRegular.spec(cn.com.qlutch.app.ui.circleIconPhosphor(kind)),
            iconScale,
            iconScale,
        )
        val dx = (size.width - side) / 2f
        val dy = (size.height - side) / 2f
        val extra = side * (0.35f / 20f)
        translate(dx, dy) {
            drawPath(path, tint)
            drawPath(
                path,
                tint,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = extra,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round,
                ),
            )
        }
    }
}
