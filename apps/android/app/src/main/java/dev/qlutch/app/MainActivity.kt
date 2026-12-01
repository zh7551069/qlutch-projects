package dev.qlutch.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.qlutch.app.home.BridgeTab
import dev.qlutch.app.home.HomeArt
import dev.qlutch.app.home.PackLink
import dev.qlutch.app.home.PackPage
import dev.qlutch.app.home.HomeDockMetrics
import dev.qlutch.app.home.HomeScreen
import dev.qlutch.app.home.TabIconLayout
import dev.qlutch.app.home.TabKind
import dev.qlutch.app.home.bridgeDropShadow
import dev.qlutch.contract.QlutchClient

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

private data class Tab(val title: String)

private val tabs = listOf(
    Tab("首页"),
    Tab("做题"),
    Tab("PK"),
    Tab("好友"),
    Tab("我的"),
)

@Composable
private fun Shell(accessToken: String) {
    var selected by remember { mutableStateOf(0) }
    var homeDrawer by remember { mutableStateOf(false) }
    var homeImport by remember { mutableStateOf(false) }
    val linked = PackLink.packId
    val health = remember { mutableStateOf("尚未检查") }
    val density = LocalDensity.current
    val threeButton = WindowInsets.tappableElement.getBottom(density) > 0
    val bottomInset = if (threeButton) {
        with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    } else {
        0.dp
    }
    DisposableEffect(Unit) {
        val worker = Thread {
            val text = try {
                val result = QlutchClient(ApiConfig.BASE_URL).getHealth()
                "${result.statusCode} ${result.body.status}"
            } catch (_: Exception) {
                "不可达"
            }
            Handler(Looper.getMainLooper()).post { health.value = text }
        }
        worker.start()
        onDispose { worker.interrupt() }
    }
    Box(Modifier.fillMaxSize().background(colorResource(R.color.page_background))) {
        if (!linked.isNullOrEmpty() && accessToken.isNotEmpty()) {
            PackPage(accessToken, linked, onLeave = { PackLink.clear() })
        } else if (selected == 0) {
            HomeScreen(
                accessToken = accessToken,
                bottomInset = bottomInset,
                onDrawerChange = { homeDrawer = it },
                onImportChange = { homeImport = it },
            )
        } else {
            val tab = tabs[selected]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(24.dp)
                    .padding(bottom = HomeDockMetrics.footerHeight + bottomInset),
            ) {
                Text(tab.title, style = MaterialTheme.typography.headlineLarge)
                Text("占位")
                Text("指向 ${ApiConfig.BASE_URL}")
                Text("探针 ${health.value}")
                Text("这里没有进度，也没有业务数据。")
            }
        }
        if (!homeDrawer && !homeImport && linked.isNullOrEmpty()) {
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
            .width(358.dp)
            .height(HomeDockMetrics.footerHeight),
    ) {
        Box(
            Modifier
                .offset(y = HomeDockMetrics.footerTop)
                .fillMaxWidth()
                .height(HomeDockMetrics.islandHeight)
                .bridgeDropShadow(island, 20.dp, 6.dp)
                .background(Color.White, island),
        )
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            val y = HomeDockMetrics.footerTop
            val slot = TabIconLayout.slotX
            BridgeTab("首页", HomeArt.tabHome, selected == 0, TabKind.Home, { onSelect(0) }, Modifier.offset(x = slot[0].dp, y = y))
            BridgeTab("做题", HomeArt.tabPractice, selected == 1, TabKind.Practice, { onSelect(1) }, Modifier.offset(x = slot[1].dp, y = y))
            BridgeTab("PK", HomeArt.tabPk, selected == 2, TabKind.Center, { onSelect(2) }, Modifier.offset(x = slot[2].dp, y = y))
            BridgeTab("好友", HomeArt.tabFriends, selected == 3, TabKind.Friends, { onSelect(3) }, Modifier.offset(x = slot[3].dp, y = y))
            BridgeTab("我的", HomeArt.tabMe, selected == 4, TabKind.Profile, { onSelect(4) }, Modifier.offset(x = slot[4].dp, y = y))
        }
    }
}
