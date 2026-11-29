package dev.qlutch.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import dev.qlutch.app.home.HomeArt
import dev.qlutch.app.home.HomeScreen
import dev.qlutch.app.home.HomeTabIcon
import dev.qlutch.contract.QlutchClient

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val accessToken = intent.getStringExtra(EXTRA_ACCESS).orEmpty()
        setContent {
            MaterialTheme {
                Shell(accessToken)
            }
        }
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
    val selected = remember { mutableStateOf(0) }
    val health = remember { mutableStateOf("尚未检查") }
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
    Scaffold(
        containerColor = colorResource(R.color.page_background),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selected.value == 0,
                    onClick = { selected.value = 0 },
                    icon = { HomeTabIcon(HomeArt.tabHome, Modifier.size(28.dp)) },
                    label = { Text("首页") },
                )
                NavigationBarItem(
                    selected = selected.value == 1,
                    onClick = { selected.value = 1 },
                    icon = { HomeTabIcon(HomeArt.tabPractice, Modifier.size(28.dp)) },
                    label = { Text("做题") },
                )
                NavigationBarItem(
                    selected = selected.value == 2,
                    onClick = { selected.value = 2 },
                    icon = { HomeTabIcon(HomeArt.tabPk, Modifier.size(28.dp)) },
                    label = { Text("PK") },
                )
                NavigationBarItem(
                    selected = selected.value == 3,
                    onClick = { selected.value = 3 },
                    icon = { HomeTabIcon(HomeArt.tabFriends, Modifier.size(28.dp)) },
                    label = { Text("好友") },
                )
                NavigationBarItem(
                    selected = selected.value == 4,
                    onClick = { selected.value = 4 },
                    icon = { HomeTabIcon(HomeArt.tabMe, Modifier.size(28.dp)) },
                    label = { Text("我的") },
                )
            }
        },
    ) { padding ->
        val tab = tabs[selected.value]
        if (selected.value == 0) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                HomeScreen(accessToken)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
            ) {
                Text(tab.title, style = MaterialTheme.typography.headlineLarge)
                Text("占位")
                Text("指向 ${ApiConfig.BASE_URL}")
                Text("探针 ${health.value}")
                Text("这里没有进度，也没有业务数据。")
            }
        }
    }
}
