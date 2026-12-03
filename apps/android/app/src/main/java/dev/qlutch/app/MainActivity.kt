package dev.qlutch.app

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.qlutch.app.flow.FlowActivity
import dev.qlutch.app.flow.FlowLogic
import dev.qlutch.app.home.BridgeTab
import dev.qlutch.app.home.HomeArt
import dev.qlutch.app.home.PackLink
import dev.qlutch.app.home.PackPage
import dev.qlutch.app.home.HomeDockMetrics
import dev.qlutch.app.home.HomeScreen
import dev.qlutch.app.home.TabIconLayout
import dev.qlutch.app.home.TabKind
import dev.qlutch.app.home.bridgeDropShadow
import dev.qlutch.app.shell.BeginLearnSheet
import dev.qlutch.app.shell.FriendsPage
import dev.qlutch.app.shell.LearnMode
import dev.qlutch.app.shell.LiveHomePage
import dev.qlutch.app.shell.MeHomePage
import dev.qlutch.app.shell.PackHomePage
import dev.qlutch.app.shell.PendingToast
import dev.qlutch.app.shell.ShellCopy

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
        )
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        val accessToken = intent.getStringExtra(EXTRA_ACCESS).orEmpty()
        PackLink.offer(intent)
        if (accessToken.isEmpty() && PackLink.packId != null) {
            startActivity(Intent(this, dev.qlutch.app.splash.SplashActivity::class.java))
            finish()
            return
        }
        setContent {
            MaterialTheme {
                Shell(accessToken)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PackLink.offer(intent)
    }

    companion object {
        const val EXTRA_ACCESS = "access_token"
    }
}

@Composable
private fun Shell(accessToken: String) {
    var selected by remember { mutableStateOf(0) }
    var homeDrawer by remember { mutableStateOf(false) }
    var homeImport by remember { mutableStateOf(false) }
    var homeSchool by remember { mutableStateOf(false) }
    var beginOpen by remember { mutableStateOf(false) }
    var beginExpanded by remember { mutableStateOf(false) }
    var beginNotice by remember { mutableStateOf(false) }
    var learnMode by remember { mutableStateOf(LearnMode.Memory) }
    var openedPack by remember { mutableStateOf<String?>(null) }
    var hideDock by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val onAuthExpired: (String) -> Unit = { message ->
        if (!leaving) {
            leaving = true
            val text = message.ifBlank { "登录已失效" }
            context.startActivity(
                FlowActivity.intent(context, FlowLogic.PURPOSE_LOGIN)
                    .putExtra(FlowActivity.EXTRA_NOTICE, text)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
            (context as? Activity)?.finish()
        }
    }
    val openPack: (String) -> Unit = { id ->
        if (id.isNotEmpty()) openedPack = id
    }
    val linked = PackLink.packId
    LaunchedEffect(homeDrawer, homeImport, homeSchool, selected) {
        if (homeDrawer || homeImport || homeSchool || selected != 0) beginOpen = false
        if (selected != 4) hideDock = false
    }
    val density = LocalDensity.current
    val threeButton = WindowInsets.tappableElement.getBottom(density) > 0
    val bottomInset = if (threeButton) {
        with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    } else {
        0.dp
    }
    Box(Modifier.fillMaxSize().background(colorResource(R.color.page_background))) {
        if (!linked.isNullOrEmpty() && accessToken.isNotEmpty()) {
            PackPage(accessToken, linked, onLeave = { PackLink.clear() }, onAuthExpired = onAuthExpired)
        } else if (!openedPack.isNullOrEmpty() && accessToken.isNotEmpty()) {
            PackPage(accessToken, openedPack.orEmpty(), onLeave = { openedPack = null }, onAuthExpired = onAuthExpired)
        } else if (selected == 0) {
            HomeScreen(
                accessToken = accessToken,
                bottomInset = bottomInset,
                onDrawerChange = { homeDrawer = it },
                onImportChange = { homeImport = it },
                onSchoolChange = { homeSchool = it },
                onBeginLearn = { if (!homeDrawer && !homeImport && !homeSchool) beginOpen = true },
                onOpenPack = openPack,
                onAuthExpired = onAuthExpired,
            )
        } else if (selected == 1) {
            LiveHomePage(accessToken, bottomInset, onAuthExpired)
        } else if (selected == 4) {
            MeHomePage(
                accessToken = accessToken,
                bottomInset = bottomInset,
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE.toString(),
                onDockHidden = { hideDock = it },
                onAuthExpired = onAuthExpired,
            )
        } else if (selected == 2) {
            PackHomePage(bottomInset, accessToken, onLive = { selected = 1 }, onOpenPack = openPack, onAuthExpired = onAuthExpired)
        } else if (selected == 3) {
            FriendsPage(bottomInset, accessToken, onLive = { selected = 1 }, onAuthExpired = onAuthExpired)
        }
        if (beginOpen && selected == 0 && !homeSchool && linked.isNullOrEmpty() && openedPack.isNullOrEmpty()) {
            BeginLearnSheet(
                expanded = beginExpanded,
                mode = learnMode,
                onMode = { learnMode = it },
                onExpand = { beginExpanded = true },
                onStart = { beginNotice = true },
                onLive = { selected = 1 },
                onDismiss = { beginOpen = false; beginNotice = false },
            )
        }
        if (beginNotice && beginOpen) {
            Box(Modifier.align(Alignment.Center)) { PendingToast(ShellCopy.notStarted) }
        }
        if (!homeDrawer && !homeImport && !homeSchool && linked.isNullOrEmpty() && openedPack.isNullOrEmpty() && !hideDock) {
            TabFooter(selected, bottomInset) { selected = it }
        }
    }
}

@Composable
private fun BoxScope.TabFooter(selected: Int, bottomInset: Dp, onSelect: (Int) -> Unit) {
    val island = RoundedCornerShape(34.dp)
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = bottomInset)
            .requiredWidth(TabIconLayout.barWidth.dp)
            .height(HomeDockMetrics.footerHeight),
    ) {
        Box(
            Modifier
                .offset(y = HomeDockMetrics.footerTop)
                .requiredSize(width = TabIconLayout.barWidth.dp, height = TabIconLayout.slotHeight.dp)
                .bridgeDropShadow(island, 20.dp, 6.dp)
                .background(Color.White, island),
        )
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            val y = HomeDockMetrics.footerTop
            val slot = TabIconLayout.slotX
            BridgeTab("首页", HomeArt.tabHome, selected == 0, TabKind.Home, { onSelect(0) }, Modifier.offset(x = slot[0].dp, y = y))
            BridgeTab("Live", HomeArt.tabPractice, selected == 1, TabKind.Practice, { onSelect(1) }, Modifier.offset(x = slot[1].dp, y = y))
            BridgeTab("知识包", HomeArt.tabPk, selected == 2, TabKind.Center, { onSelect(2) }, Modifier.offset(x = slot[2].dp, y = y))
            BridgeTab("好友", HomeArt.tabFriends, selected == 3, TabKind.Friends, { onSelect(3) }, Modifier.offset(x = slot[3].dp, y = y))
            BridgeTab("我的", HomeArt.tabMe, selected == 4, TabKind.Profile, { onSelect(4) }, Modifier.offset(x = slot[4].dp, y = y))
        }
    }
}
