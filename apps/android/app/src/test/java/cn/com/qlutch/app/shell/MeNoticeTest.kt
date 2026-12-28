package cn.com.qlutch.app.shell

import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 通知页（附件版）：内部通知消息行组件 5 种状态、固定渐变顶栏、发消息图标透明底。 */
class MeNoticeTest {
    @Test
    fun noticeRowCoversFiveStatesOnBothPlatforms() {
        val kt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeV2.kt").readText()
        val swift = repoFile("apps/ios/Qlutch/Shell/MeV2.swift").readText()
        // 行状态枚举：回关 / 被超越 / 请求回关 / 关注了你 / 好友消息（附加以外新增：回关、好友消息）。
        assertTrue(kt.contains("internal enum class MeNoticeState { FollowBack, Overtook, FollowRequest, Followed, FriendMessage }"))
        assertTrue(kt.contains("internal data class MeNoticeItem("))
        assertTrue(kt.contains("internal fun MeNoticeRow("))
        for (state in listOf("FollowBack", "Overtook", "FollowRequest", "Followed", "FriendMessage")) {
            assertTrue("Android demo missing $state", kt.contains("MeNoticeItem(MeNoticeState.$state"))
        }
        assertTrue(swift.contains("enum MeNoticeState { case followBack, overtook, followRequest, followed, friendMessage }"))
        assertTrue(swift.contains("struct MeNoticeItem {"))
        assertTrue(swift.contains("struct MeNoticeRow: View {"))
        for (state in listOf("followBack", "overtook", "followRequest", "followed", "friendMessage")) {
            assertTrue("iOS demo missing $state", swift.contains("MeNoticeItem(state: .$state"))
        }
        // 好友消息行：右侧无任何图标（动作分支仅 回关/请求回关/关注了你 三种，其余走空分支）。
        assertTrue(kt.contains("MeNoticeState.FriendMessage -> {"))
        assertTrue(swift.contains("case .friendMessage:"))
        assertTrue(kt.contains("else -> Unit"))
        assertTrue(swift.contains("default:\n            EmptyView()"))
    }

    @Test
    fun noticeTopBarIsFixedWithGradientOnBothPlatforms() {
        val kt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeV2.kt").readText()
        val swift = repoFile("apps/ios/Qlutch/Shell/MeV2.swift").readText()
        val ktPage = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        val swiftPage = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        // 通知页顶栏：通栏（返回钮贴左 16）+ 白→透明竖向渐变，叠在滚动列之上（固定），滚动列 68 占位。
        assertTrue(kt.contains("internal fun MeNoticeTopBar(title: String, contentWidthDp: Float, onBack: () -> Unit)"))
        assertTrue(kt.contains("MeGradientTopBar(title, contentWidthDp, onBack, cn.com.qlutch.app.ui.qlutchSurface())"))
        assertTrue(kt.contains("Brush.verticalGradient(listOf(background, background.copy(alpha = 0f)))"))
        assertTrue(swift.contains("struct MeNoticeTopBar: View"))
        assertTrue(swift.contains("MeGradientTopBar(title: title, onBack: onBack, background: QlutchDarkTheme.surface(Color.white))"))
        assertTrue(swift.contains("LinearGradient(colors: [background, background.opacity(0)], startPoint: .top, endPoint: .bottom)"))
        assertTrue(ktPage.contains("if (place == MePlace.Notice) MeNoticeTopBar(navTitle, width, navBack)"))
        assertTrue(swiftPage.contains("MeNoticeTopBar(title: navTitle, onBack: navBack)"))
        assertTrue(ktPage.contains("Spacer(Modifier.height(px(68f)))"))
        assertTrue(swiftPage.contains("Spacer().frame(height: 68)"))
        // 常规 MeNavBar 仍只在固定头部渲染一次（通知页改走 overlay 顶栏，不新增 MeNavBar 调用）。
        assertEquals(1, Regex("MeNavBar\\(").findAll(ktPage).count())
        assertEquals(1, Regex("MeNavBar\\(").findAll(swiftPage).count())
        assertTrue(ktPage.contains("if (navTitle != null && place != MePlace.Notice)"))
    }

    @Test
    fun chatBubblesIconIsTransparentOnBothPlatforms() {
        val android = repoFile("apps/android/app/src/main/assets/public/chat-bubbles.png")
        val ios = repoFile("apps/ios/Qlutch/PublicAssets/chat-bubbles.png")
        assertEquals(android.readBytes().toList(), ios.readBytes().toList())
        val img = ImageIO.read(android)
        assertNotNull(img)
        assertEquals(88, img.width)
        assertEquals(88, img.height)
        assertTrue("chat-bubbles.png 需带 alpha 通道", img.colorModel.hasAlpha())
        // 原图整张铺满 (229,229,229) 不透明灰底：四角与边中点必须全透明，气泡主体仍不透明。
        for (p in listOf(0 to 0, 87 to 0, 0 to 87, 87 to 87, 44 to 0, 0 to 44, 87 to 44, 44 to 87)) {
            val alpha = (img.getRGB(p.first, p.second) ushr 24) and 0xFF
            assertEquals("corner/edge $p should be transparent", 0, alpha)
        }
        var opaque = 0
        for (y in 0 until img.height) for (x in 0 until img.width) {
            if (((img.getRGB(x, y) ushr 24) and 0xFF) > 200) opaque++
        }
        assertTrue("气泡主体应保留（不透明像素 > 2000，实际 $opaque）", opaque > 2000)
        assertTrue("图标内容不应铺满整张 88×88", opaque < 88 * 88 / 2)
    }

    @Test
    fun noticeSendMessageButtonUsesSendMessageAtSameHeightAsWaveHand() {
        val kt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeV2.kt").readText()
        val swift = repoFile("apps/ios/Qlutch/Shell/MeV2.swift").readText()
        // 「关注了你」行右侧：招手手势（24×24 盒）与发消息（附件 23-send-message，26×24 盒）可见高度同为 24。
        assertTrue(kt.contains("MeNoticeIconButton(PublicRaster.WaveHand, 24f, 24f, contentWidthDp, onWave)"))
        assertTrue(kt.contains("MeNoticeIconButton(PublicRaster.SendMessage, 26f, 24f, contentWidthDp, onChat)"))
        assertFalse(kt.contains("PublicRaster.SmsSend"))
        assertTrue(swift.contains("noticeIconButton(.waveHand, glyphW: 24, glyphH: 24, label: \"打招呼\", action: onWave)"))
        assertTrue(swift.contains("noticeIconButton(.sendMessage, glyphW: 26, glyphH: 24, label: \"发消息\", action: onChat)"))
        assertFalse(swift.contains(".smsSend"))
        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt").readText().contains("SendMessage(\"send-message.png\")"))
        assertTrue(repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText().contains("case sendMessage = \"send-message\""))
        assertFalse(java.io.File(repoFile("apps/android/app/src/main/assets/public/send-message.png").parentFile, "sms-send.png").exists())
        assertFalse(java.io.File(repoFile("apps/ios/Qlutch/PublicAssets/send-message.png").parentFile, "sms-send.png").exists())
        // 资产：双端同一张裁边 png（附件 23-send-message 裁掉透明边），宽高比 640:591 → 26×24 盒 Fit 后可见高度 = 24。
        val android = repoFile("apps/android/app/src/main/assets/public/send-message.png")
        val ios = repoFile("apps/ios/Qlutch/PublicAssets/send-message.png")
        assertEquals(android.readBytes().toList(), ios.readBytes().toList())
        val img = ImageIO.read(android)
        assertNotNull(img)
        assertEquals(640, img.width)
        assertEquals(591, img.height)
        fun alpha(im: java.awt.image.BufferedImage, x: Int, y: Int) = (im.getRGB(x, y) ushr 24) and 0xFF
        assertEquals("send-message 边角应透明", 0, alpha(img, 0, 0))
        assertTrue("send-message 应已裁边（顶/底边有内容）", (0 until img.width).any { x -> alpha(img, x, 0) > 0 || alpha(img, x, img.height - 1) > 0 })
        assertTrue("send-message 应已裁边（左/右边有内容）", (0 until img.height).any { y -> alpha(img, 0, y) > 0 || alpha(img, img.width - 1, y) > 0 })
        // 26×24 盒 Fit：等比缩放到高 24，宽 24 * 640/591 = 25.99 < 26 → 可见高度正好 24（与 wave-hand 24 盒等高）。
        assertTrue(24f * img.width / img.height <= 26f)
        assertTrue(24f * img.width / img.height >= 25.9f)
        val wave = ImageIO.read(repoFile("apps/android/app/src/main/assets/public/wave-hand.png"))
        assertNotNull(wave)
        assertTrue("wave-hand 应已裁边（顶边有内容）", (0 until wave.width).any { x -> alpha(wave, x, 0) > 0 })
    }

    @Test
    fun secondaryPageHeadersShareTheGradientTransparentTopBarOnBothPlatforms() {
        val kt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeV2.kt").readText()
        val swift = repoFile("apps/ios/Qlutch/Shell/MeV2.swift").readText()
        val ktPage = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        val swiftPage = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        // 设置及所有子页（联系/账号信息/创作者设置/登录与安全）与编辑资料同一套 MeNavBar → MeGradientTopBar：页面底色 → 透明渐变。
        assertTrue(kt.contains("MeGradientTopBar(title, contentWidthDp, onBack, ShellTone.page)"))
        assertTrue(swift.contains("MeGradientTopBar(title: title, onBack: onBack, background: ShellTone.page)"))
        assertTrue(kt.contains("internal fun MeGradientTopBar(title: String, contentWidthDp: Float, onBack: () -> Unit, background: Color)"))
        assertTrue(swift.contains("struct MeGradientTopBar: View"))
        // 不再是一块灰色实底：没有任何实色 header 背景；标题/返回钮行在 56 高顶栏内、返回钮贴左 16 与内容区左缩进一致。
        val topKt = kt.substring(kt.indexOf("internal fun MeGradientTopBar("), kt.indexOf("/**\n * 通知页内部「通知消息行」组件"))
        assertTrue(topKt.contains(".fillMaxWidth().height(d(56f)).padding(horizontal = d(16f))"))
        assertTrue(topKt.contains("CircleIconButton("))
        assertTrue(topKt.indexOf("CircleIconButton(") < topKt.indexOf("Text("))
        assertTrue(topKt.contains("Modifier.weight(1f),"))
        assertTrue(topKt.contains("textAlign = TextAlign.Center"))
        assertFalse(topKt.contains("contentAlignment = Alignment.Center"))
        val topSwift = swift.substring(swift.indexOf("struct MeGradientTopBar: View"), swift.indexOf("/// 通知页内部「通知消息行」组件"))
        assertTrue(topSwift.contains(".padding(.horizontal, 16)"))
        assertTrue(topSwift.contains(".frame(height: 56)"))
        assertTrue(topSwift.contains("CircleIconButton(style: .Default, scale: 1, action: onBack) { CircleIconMark(kind: .Back) }"))
        // 所有带标题的二级页都走 overlay 顶栏（在滚动内容之上），滚动列顶部留 56 占位（通知页正文自带 68）。
        assertTrue(ktPage.contains("if (navTitle != null) {\n                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()) {"))
        assertTrue(ktPage.contains("if (place == MePlace.Notice) MeNoticeTopBar(navTitle, width, navBack)\n                        else MeNavBar(navTitle, width, navBack)"))
        assertTrue(ktPage.contains("if (navTitle != null && place != MePlace.Notice) {\n                    MePageWidth { width -> Spacer(Modifier.height(meDesignDp(56f, width).dp)) }"))
        assertTrue(swiftPage.contains("if place != .root && place != .notice { Spacer().frame(height: 56) }"))
        assertTrue(swiftPage.contains("if place == .notice {\n                        MeNoticeTopBar(title: navTitle, onBack: navBack)\n                    } else {\n                        MeNavBar(title: navTitle, onBack: navBack)\n                    }"))
        // 旧的「静态栏 + 居中 358 框」实现已移除（返回钮不再落在 32）。
        assertFalse(ktPage.contains("MePageWidth { width -> MeNavBar(navTitle, width, navBack) }"))
        assertFalse(swiftPage.contains("if let navTitle {\n                    MeNavBar(title: navTitle, onBack: navBack)"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("missing $relative")
    }
}
