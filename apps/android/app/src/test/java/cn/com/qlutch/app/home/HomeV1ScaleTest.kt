package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class HomeV1ScaleTest {
    @Test
    fun scaleIsComputedOnceAndCapsAt430() {
        assertEquals(1f, HomeV1Spec.scale(390f), 0.0001f)
        assertEquals(360f / 390f, HomeV1Spec.scale(360f), 0.0001f)
        assertEquals(430f / 390f, HomeV1Spec.scale(800f), 0.0001f)
        assertEquals(HomeV1Spec.scale(430f), HomeV1Spec.scale(900f), 0.0001f)
    }

    @Test
    fun carouselCardsKeepTheirFullWidthInsideAClippingRow() {
        val continueRemainder = HomeV1Spec.visibleRemainder(390f, 16.1f, HomeV1Spec.CONTINUE_CARD_W, HomeV1Spec.CONTINUE_GAP)
        val hotRemainder = HomeV1Spec.visibleRemainder(390f, 16.1f, HomeV1Spec.HOT_CARD_W, HomeV1Spec.HOT_GAP)
        val recentRemainder = HomeV1Spec.visibleRemainder(390f, 16.1f, HomeV1Spec.RECENT_CARD_W, HomeV1Spec.RECENT_GAP)
        assertTrue(continueRemainder > 0f && continueRemainder < HomeV1Spec.CONTINUE_CARD_W)
        assertTrue(hotRemainder > 0f && hotRemainder < HomeV1Spec.HOT_CARD_W)
        assertTrue(recentRemainder > 0f && recentRemainder < HomeV1Spec.RECENT_CARD_W)
        assertEquals(291.3f, HomeV1Spec.CONTINUE_CARD_W, 0.001f)
        assertEquals(289.4f, HomeV1Spec.HOT_CARD_W, 0.001f)
        assertEquals(291.6f, HomeV1Spec.RECENT_CARD_W, 0.001f)
    }

    @Test
    fun challengeAndSchoolMatchTheLockedMeasurements() {
        assertEquals(4.3f, HomeV1Spec.BADGE_TO_AVATAR, 0.001f)
        assertEquals(50.1f, HomeV1Spec.AVATAR, 0.001f)
        assertEquals(3.7f, HomeV1Spec.PROGRESS_H, 0.001f)
        assertEquals(62.21f / 292f, HomeV1Spec.PROGRESS_FILL / HomeV1Spec.CHALLENGE_W, 0.0001f)
        assertEquals("英皇书院", HomeV1Spec.SCHOOL)
        assertEquals("看看你排第几", HomeV1Spec.SCHOOL_SUB)
        assertEquals("854", HomeV1Spec.SCHOOL_COUNT)
        assertEquals("位同学", HomeV1Spec.SCHOOL_UNIT)
        assertEquals("All pa", HomeV1Spec.HOT_CLIPPED_TITLE)
        assertEquals("1,090 张", HomeV1Spec.HOT_CLIPPED_META)
        assertEquals(1048.9f, HomeV1Spec.FAB_TOP_IN_CONTENT, 0.001f)
    }

    @Test
    fun challengeSlideRowKeepsBothCardsAtTheSameHeight() {
        // 参考图（首页 Challenge friends 行）：主动挑战卡与邀请卡同高 161、按钮同 y、邀请卡进度条（3.7）贴底。
        assertEquals(161f, HomeV1Spec.CHALLENGE_SLIDE_ROW_H, 0.001f)
        assertEquals(HomeV1Spec.CHALLENGE_SLIDE_ROW_H, HomeV1Spec.CHALLENGE_INVITE_H, 0.001f)
        assertEquals(16f, HomeV1Spec.CHALLENGE_INVITE_BOTTOM, 0.001f)
        assertEquals(139f, HomeV1Spec.CHALLENGE_H, 0.001f)
        // 两卡按钮底同 y（卡底 - 16 = 145，CTA 高 40.24 → 顶 104.76）；邀请卡按钮底到进度条顶留 12.3（16 - 3.7）。
        assertEquals(145f, HomeV1Spec.CHALLENGE_SLIDE_ROW_H - HomeV1Spec.CHALLENGE_INVITE_BOTTOM, 0.001f)
        assertEquals(12.3f, HomeV1Spec.CHALLENGE_INVITE_BOTTOM - HomeV1Spec.PROGRESS_H, 0.01f)
        // 默认 139 卡（Live）两排间距仍约 12：139 - 24.42(上) - 11.96(下) - 50.1(头像) - 40.24(按钮) = 12.28。
        assertEquals(12.28f, 139f - 24.42f - 11.96f - 50.1f - 40.24f, 0.01f)
        val cards = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt").readText()
        val challenge = cards.substring(cards.indexOf("fun ChallengeCard("), cards.indexOf("internal enum class PersonCardLayout"))
        assertTrue(challenge.contains("heightPx: Float = 139f"))
        assertTrue(challenge.contains("bottomPadPx: Float = 11.96f"))
        assertTrue(challenge.contains(".height(d(heightPx))"))
        assertTrue(challenge.contains("bottom = d(bottomPadPx)"))
        assertTrue(challenge.contains("Spacer(Modifier.weight(1f))"))
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        assertTrue(home.contains("heightPx = HomeV1Spec.CHALLENGE_INVITE_H"))
        assertTrue(home.contains("bottomPadPx = HomeV1Spec.CHALLENGE_INVITE_BOTTOM"))
        val ios = repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText()
        assertTrue(ios.contains("var heightPx: CGFloat = 139"))
        assertTrue(ios.contains("var bottomPadPx: CGFloat = 11.96"))
        assertTrue(ios.contains("height: heightPx * scale"))
        assertTrue(ios.contains(".padding(.bottom, bottomPadPx * scale)"))
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(iosHome.contains("heightPx: HomeV1Spec.challengeInviteH"))
        assertTrue(iosHome.contains("bottomPadPx: HomeV1Spec.challengeInviteBottom"))
    }

    @Test
    fun challengeSlideRowReservesShadowBleedSoCardShadowIsNotClipped() {
        // 卡片外阴影（bridgeCardShadow：blur 15 + 下移 4；blur 3 spread 1）画在卡外：横滑行高必须 = 卡高 + 上下出血，
        // 否则会被横滑容器的裁剪硬切（修复前 161 行高 = 卡高，卡底下一像素直接回到页面底色）。
        assertEquals(10f, HomeV1Spec.CHALLENGE_SHADOW_BLEED_TOP, 0.001f)
        assertEquals(16f, HomeV1Spec.CHALLENGE_SHADOW_BLEED_BOTTOM, 0.001f)
        assertEquals(187f, HomeV1Spec.CHALLENGE_SLIDE_ROW_H + HomeV1Spec.CHALLENGE_SHADOW_BLEED_TOP + HomeV1Spec.CHALLENGE_SHADOW_BLEED_BOTTOM, 0.001f)
        // 相邻 Gap 扣掉出血：可见间距仍为 20（保持参考图版式不变）。
        assertEquals(20f, HomeV1Spec.CHALLENGE_SLIDE_TOP_GAP + HomeV1Spec.CHALLENGE_SHADOW_BLEED_TOP, 0.001f)
        assertEquals(20f, HomeV1Spec.CHALLENGE_SLIDE_BOTTOM_GAP + HomeV1Spec.CHALLENGE_SHADOW_BLEED_BOTTOM, 0.001f)
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val band = home.substring(home.indexOf("private fun SlideBand("), home.indexOf("/** 「接着学」卡片"))
        assertTrue(band.contains("bleedTop: Float = 0f"))
        assertTrue(band.contains("bleedBottom: Float = 0f"))
        assertTrue(band.contains(".height(d(rowHeight + bleedTop + bleedBottom))"))
        assertTrue(band.contains(".padding(start = d(HomeV1Spec.PAD), top = d(bleedTop), bottom = d(bleedBottom))"))
        assertTrue(home.contains("Gap(HomeV1Spec.CHALLENGE_SLIDE_TOP_GAP, scale)"))
        assertTrue(home.contains("bleedTop = HomeV1Spec.CHALLENGE_SHADOW_BLEED_TOP"))
        assertTrue(home.contains("bleedBottom = HomeV1Spec.CHALLENGE_SHADOW_BLEED_BOTTOM"))
        assertTrue(home.contains("Gap(HomeV1Spec.CHALLENGE_SLIDE_BOTTOM_GAP, scale)"))
        val ios = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(ios.contains("bleedTop: CGFloat = 0, bleedBottom: CGFloat = 0"))
        assertTrue(ios.contains(".frame(height: (height + bleedTop + bleedBottom) * s)"))
        assertTrue(ios.contains(".padding(.top, bleedTop * s)"))
        assertTrue(ios.contains(".padding(.bottom, bleedBottom * s)"))
        assertTrue(ios.contains("static let challengeShadowBleedTop: CGFloat = 10"))
        assertTrue(ios.contains("static let challengeShadowBleedBottom: CGFloat = 16"))
        assertTrue(ios.contains("gap(HomeV1Spec.challengeSlideTopGap, s)"))
        assertTrue(ios.contains("bleedTop: HomeV1Spec.challengeShadowBleedTop"))
        assertTrue(ios.contains("bleedBottom: HomeV1Spec.challengeShadowBleedBottom"))
        assertTrue(ios.contains("gap(HomeV1Spec.challengeSlideBottomGap, s)"))
    }

    @Test
    fun importRowsKeepTheLockedCircleAndQuickSizes() {
        assertEquals(309.75f, HomeV1Spec.learnCapsuleWidth(), 0.01f)
        assertEquals(113.9f, HomeV1Spec.quickWidth(), 0.01f)
        assertEquals(40f, HomeV1Spec.LEARN_CIRCLE, 0.001f)
        assertEquals(42f, HomeV1Spec.QUICK_HEIGHT, 0.001f)
        assertEquals(18f, HomeV1Spec.QUICK_ICON, 0.001f)
        assertEquals(20f, HomeV1Spec.PLUS_ICON, 0.001f)
    }

    @Test
    fun shellMountsOnlyTheNewHome() {
        val host = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val shell = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(host.contains("HomeV1Screen("))
        assertFalse(host.contains("HomeEditionHost("))
        assertFalse(host.contains("HomeScreen("))
        assertTrue(shell.contains("HomeV1Screen("))
        assertFalse(shell.contains("HomeEditionSwitch("))
        assertFalse(shell.contains("HomeScreen("))
        assertFalse(android.contains("看老首页"))
        assertFalse(android.contains("看新首页"))
        assertFalse(android.contains("对稿验收"))
        assertFalse(ios.contains("看老首页"))
        assertFalse(ios.contains("看新首页"))
        assertFalse(ios.contains("对稿验收"))
        assertFalse(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText().contains("fun HomeScreen("))
        assertFalse(repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText().contains("struct HomeScreen"))
    }

    @Test
    fun pagesScaleOnceAndReuseTheLockedImportControls() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        val host = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val shell = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertEquals(1, count(android, "HomeV1Spec.scale("))
        assertEquals(1, count(ios, "PublicScale.of(tabContentWidth)"))
        assertFalse(android.contains("Modifier.scale"))
        assertFalse(ios.contains("scaleEffect"))
        assertFalse(shell.contains("scaleEffect"))
        assertTrue(android.contains("showEdge = false"))
        assertFalse(android.contains("iconSize = HomeV1Spec.PLUS_ICON"))
        assertFalse(android.contains("diameter = 40.2f"))
        assertTrue(android.contains("heightPx = HomeV1Spec.QUICK_HEIGHT"))
        assertTrue(android.contains("iconSize = HomeV1Spec.QUICK_ICON"))
        assertTrue(android.contains("CircleIconKind.Plus"))
        assertTrue(android.contains("SearchCapsule("))
        assertTrue(android.contains("ActionButtonType.Secondary"))
        assertTrue(ios.contains("showEdge: false"))
        assertFalse(ios.contains("iconSize: HomeV1Spec.plusIcon"))
        assertFalse(ios.contains("diameter: 40.2"))
        assertTrue(ios.contains("heightPx: HomeV1Spec.quickHeight"))
        assertTrue(ios.contains("CircleIconMark(kind: .Plus)"))
        assertTrue(ios.contains("SearchCapsule("))
        assertTrue(ios.contains("type: .Secondary"))
        assertFalse(android.contains("看老首页"))
        assertFalse(ios.contains("看老首页"))
        assertTrue(host.contains("HomeV1Screen("))
        assertTrue(shell.contains("HomeV1Screen("))
        assertFalse(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText().contains("fun HomeScreen("))
        assertFalse(repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText().contains("struct HomeScreen"))
    }

    @Test
    fun heroReusesTheLegacyStudyFloatOnTheLegacyPageColor() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        val legacyAndroid = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val legacyIos = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        assertTrue(android.contains("Color(0xFFF2F5F7)"))
        assertFalse(android.contains("0xFFF9FAFC"))
        assertFalse(android.contains("我们学点"))
        assertFalse(android.contains("HomeV1Art.hero"))
        assertTrue(android.contains("StudyFloat(slotWidth = HomeRules.STUDY_SLOT_WIDTH * scale)"))
        assertEquals(1, count(android, "HomeV1Spec.scale("))
        assertEquals(1, count(legacyAndroid, "fun StudyFloat("))
        assertFalse(legacyAndroid.contains("fun HomeScreen("))
        assertTrue(ios.contains("Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)"))
        assertFalse(ios.contains("249 / 255, green: 250 / 255, blue: 252 / 255"))
        assertFalse(ios.contains("我们学点"))
        assertFalse(ios.contains("HomeV1Art.hero"))
        assertTrue(ios.contains("StudyFloat(slotWidth: HomeRules.studySlotWidth * Double(s))"))
        assertEquals(1, count(ios, "PublicScale.of(tabContentWidth)"))
        assertEquals(1, count(legacyIos, "struct StudyFloat"))
        assertFalse(legacyIos.contains("struct HomeScreen"))
        val drawer = android.substring(android.indexOf("if (drawer)"), android.indexOf("val openRecording"))
        // A01 侧边栏（eb64b7c，Bridge v0.1.1）：邀请好友 + 设置，历史用对话图与进度环。
        assertTrue(drawer.contains("PublicIcon.Settings"))
        assertTrue(drawer.contains("PublicIcon.Share"))
        assertTrue(drawer.contains("PublicRaster.HistChat"))
        assertTrue(drawer.contains("FacetedProgressRing("))
        assertFalse(drawer.contains("PublicIcon.Menu"))
        assertFalse(drawer.contains("PublicIcon.Edit"))
        assertFalse(drawer.contains("PublicIcon.More"))
        val iosDrawer = ios.substring(ios.indexOf("private var sidebar"), ios.indexOf("private func setDrawer"))
        assertTrue(iosDrawer.contains("icon: .Settings"))
        assertTrue(iosDrawer.contains("icon: .Share"))
        assertTrue(iosDrawer.contains(".histChat"))
        assertFalse(iosDrawer.contains("icon: .Menu"))
        assertFalse(iosDrawer.contains("icon: .Edit"))
        assertFalse(iosDrawer.contains("icon: .More"))
    }

    @Test
    fun personalEmptyDropsDemoCardsAndKeepsTheLiveEntry() {
        assertTrue(HomeV1Spec.personalEmpty(0, 0, 0))
        assertFalse(HomeV1Spec.personalEmpty(1, 0, 0))
        assertFalse(HomeV1Spec.personalEmpty(0, 1, 0))
        assertFalse(HomeV1Spec.personalEmpty(0, 0, 1))
        assertEquals("玩 Qlutch Live", HomeV1Spec.LIVE_TITLE)
        assertEquals("10,880,155 位玩家", HomeV1Spec.LIVE_PLAYERS)
        assertEquals(41f, HomeV1Spec.LIVE_GAP, 0.001f)
        assertEquals(23f, HomeV1Spec.LIVE_SEARCH_GAP, 0.001f)
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertFalse(android.contains("自上而下表达与结论先行"))
        assertFalse(android.contains("智能体即工具架构"))
        assertFalse(ios.contains("自上而下表达与结论先行"))
        assertFalse(ios.contains("智能体即工具架构"))
        assertTrue(android.contains("HomeV1Art.joystick"))
        assertFalse(android.contains("HomeV1Art.fab") && android.contains("LiveEntry") && android.substring(android.indexOf("fun LiveEntry"), android.indexOf("fun MenuDots")).contains("HomeV1Art.fab"))
        assertTrue(android.substring(android.indexOf("fun LiveEntry"), android.indexOf("fun MenuDots")).contains("HomeV1Art.joystick"))
        assertTrue(android.contains("personalEmpty"))
        assertTrue(ios.contains("personalEmpty"))
        assertTrue(ios.contains("HomeV1Art.joystick"))
        assertTrue(android.contains("Color(0xFFF2F5F7)"))
        assertTrue(android.contains("StudyFloat(slotWidth = HomeRules.STUDY_SLOT_WIDTH * scale)"))
        assertEquals(1, count(android, "HomeV1Spec.scale("))
    }

    @Test
    fun emptyPhosphorBridgeMatchesTheAcceptedBytes() {
        val root = repoFile("design/bridge-export/home-empty-phosphor-20261205")
        val index = File(root, "index.html").readBytes()
        val styles = File(root, "styles.css").readBytes()
        assertEquals(151802, index.size)
        assertEquals(15102, styles.size)
        assertEquals("88d104fab3e209d26f8733768d1c8e5d", md5(index))
        assertEquals("e08580b41605940f1ddb9d345eb43930", md5(styles))
        assertFalse(String(index).contains("figma.com"))
        assertFalse(String(styles).contains("figma.com"))
        val screen = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertFalse(screen.contains("figma.com"))
        assertFalse(ios.contains("figma.com"))
        assertEquals(29, File(root, "images").listFiles { file -> file.isFile }!!.size)
        assertEquals(35, File(root, "svgs").listFiles { file -> file.isFile }!!.size)
        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.29\""))
        assertTrue(gradle.contains("versionCode = 129"))
    }

    @Test
    fun bridgePackageMatchesTheAcceptedBytes() {
        val root = repoFile("design/bridge-export/home-v1-20261205")
        val index = File(root, "index.html").readBytes()
        val styles = File(root, "styles.css").readBytes()
        assertEquals(51159, index.size)
        assertEquals(9267, styles.size)
        assertEquals("5a21a2e3a2ac7a96690e388caf53448d", md5(index))
        assertEquals("e89c9f5419014a9a632f7543831efcf4", md5(styles))
        assertFalse(String(index).contains("figma.com"))
        assertFalse(String(styles).contains("figma.com"))
        val frames = File(root, "FRAMES.md").readText()
        assertFalse(frames.contains("/Users/"))
        assertFalse(frames.contains("figma.com"))
        assertEquals(17, File(root, "images").listFiles { file -> file.isFile }!!.size)
        assertEquals(16, File(root, "svgs").listFiles { file -> file.isFile }!!.size)
    }

    private fun count(text: String, needle: String): Int {
        var found = 0
        var at = 0
        while (true) {
            val next = text.indexOf(needle, at)
            if (next < 0) return found
            found += 1
            at = next + needle.length
        }
    }

    private fun md5(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("MD5").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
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
