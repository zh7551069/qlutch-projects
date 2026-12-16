package cn.com.qlutch.app.welcome

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.flow.FlowActivity
import cn.com.qlutch.app.flow.FlowLogic

/** P02 welcome. No session check: splash always lands here, and the buttons stay. */
class WelcomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApiConfig.install(applicationContext)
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
        setContent {
            cn.com.qlutch.app.ui.QlutchSurface {
            WelcomeScreen(
                onStart = {
                    startActivity(FlowActivity.intent(this, FlowLogic.PURPOSE_REGISTER))
                    // 进注册/登录流程后欢迎页出栈：登录成功回首页后按返回不会再落回欢迎页。
                    finish()
                },
                onExistingAccount = {
                    startActivity(FlowActivity.intent(this, FlowLogic.PURPOSE_LOGIN))
                    finish()
                },
            )
            }
        }
    }
}
