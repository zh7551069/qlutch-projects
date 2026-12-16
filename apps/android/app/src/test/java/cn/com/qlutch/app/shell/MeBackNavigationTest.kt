package cn.com.qlutch.app.shell

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 我的首页及二级页（设置 / 账号信息 / 登录与安全 / 编辑资料…）的系统返回（含左右边缘侧滑返回手势）：
 * 走与左上返回钮相同的逐级回退路径，而不是直接结束 Activity 掉到登录页或桌面。
 */
class MeBackNavigationTest {
    @Test
    fun mePagesHandleSystemBackLikeTheTopBarBackButton() {
        val page = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        assertTrue(page.contains("import androidx.activity.compose.BackHandler"))
        assertTrue(page.contains("onBackToHome: () -> Unit = {},"))

        val back = page.substring(page.indexOf("val navBack: () -> Unit = {"), page.indexOf("CompositionScale(density"))
        // 左上返回钮与系统返回共用同一套层级：设置→我的首页；联系/账号信息→设置；创作者设置→账号信息；登录与安全→设置；绑定→登录与安全
        assertTrue(back.contains("MePlace.Contact, MePlace.Account -> MePlace.Settings"))
        assertTrue(back.contains("MePlace.Creator -> MePlace.Account"))
        assertTrue(back.contains("MePlace.Security -> MePlace.Settings"))
        assertTrue(back.contains("MePlace.SecurityBound -> MePlace.Security"))
        assertTrue(back.contains("else -> MePlace.Root"))
        // 系统返回：先关表情弹框/弹层，再逐级退回上一页；根页搜索态先退搜索，否则回首页 tab
        assertTrue(back.contains("BackHandler {"))
        assertTrue(back.contains("reactionSheetFor >= 0 -> reactionSheetFor = -1"))
        assertTrue(back.contains("sheet != MeSheet.None -> sheet = MeSheet.None"))
        assertTrue(back.contains("place != MePlace.Root -> navBack()"))
        assertTrue(back.contains("searchOn -> {\n                searchOn = false"))
        assertTrue(back.contains("else -> onBackToHome()"))

        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        assertTrue(activity.contains("onBackToHome = { selected = 0 },"))

        // iOS 左上返回钮层级保持同口径（iOS 无系统边缘返回手势）
        val ios = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        assertTrue(ios.contains("case .security: place = .settings"))
        assertTrue(ios.contains("case .securityBound: place = .security"))
        assertTrue(ios.contains("case .contact, .account: place = .settings"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("missing $relative")
    }
}
