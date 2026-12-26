package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PublicSheetTest {
    @Test
    fun scrimFadesByLayerOpacityAndSheetRisesOnTheBridgeCurve() {
        assertEquals(0f, publicScrimLayerAlpha(0, reduceMotion = false), 0.0001f)
        assertEquals(0.513f, publicScrimLayerAlpha(60, reduceMotion = false), 0.01f)
        assertEquals(1f, publicScrimLayerAlpha(200, reduceMotion = false), 0.0001f)
        assertEquals(1f, publicScrimLayerAlpha(240, reduceMotion = false), 0.0001f)
        assertEquals(1f, publicSheetTravel(0, reduceMotion = false), 0.0001f)
        assertEquals(133.6f, 574f * publicSheetTravel(60, reduceMotion = false), 1.5f)
        assertEquals(0f, publicSheetTravel(240, reduceMotion = false), 0.0001f)
        assertEquals(1f, publicScrimLayerAlpha(0, reduceMotion = true), 0.0001f)
        assertEquals(0f, publicSheetTravel(0, reduceMotion = true), 0.0001f)
        assertEquals(0f, publicSheetTravel(60, reduceMotion = true), 0.0001f)
    }

    @Test
    fun scaleIsAppliedOnceAndTheSheetStopsAtTheCanvas() {
        assertEquals(390f, 390f * publicContentScale(390f), 0.01f)
        assertEquals(360f, 390f * publicContentScale(360f), 0.01f)
        assertEquals(430f, 390f * publicContentScale(800f), 0.01f)
        assertEquals(844f, publicSheetMaxHeight(390f, 900f), 0.01f)
        assertEquals(800f, publicSheetMaxHeight(390f, 800f), 0.01f)
        assertEquals(844f * 430f / 390f, publicSheetMaxHeight(800f, 2000f), 0.05f)
        assertEquals(publicSheetMaxHeight(430f, 2000f), publicSheetMaxHeight(900f, 2000f), 0.01f)
    }

    @Test
    fun namedSheetsUseThePublicShellAndExcludedSurfacesStayPut() {
        val sheet = source("ui/PublicSheet.kt")
        val ios = repoFile("apps/ios/Qlutch/UI/PublicSheet.swift").readText()
        assertTrue(sheet.contains("0x660F172A"))
        assertTrue(sheet.contains("graphicsLayer { alpha = layer }"))
        assertTrue(sheet.contains("alpha = 1f"))
        assertTrue(sheet.contains("CircleIconKind.Close"))
        assertTrue(sheet.contains("verticalScroll"))
        assertTrue(sheet.contains("footer: (@Composable () -> Unit)? = null"))
        assertTrue(ios.contains("opacity(0.4)"))
        assertTrue(ios.contains(".opacity(layer)"))
        assertTrue(ios.contains("transformEffect"))
        assertTrue(ios.contains("CircleIconMark(kind: .Close)"))
        assertTrue(ios.contains("scrollDisabled"))
        for (token in listOf("0.2", "0.8", "cubicBezierEase", "844")) {
            assertTrue(token, sheet.contains(token))
            assertTrue(token, ios.contains(token))
        }

        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt").readText().contains("PublicSheet("))
        assertTrue(repoFile("apps/ios/Qlutch/Shell/ShellChrome.swift").readText().contains("PublicSheet("))
        val me = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        val meIos = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        assertTrue(me.contains("MeSheetChrome("))
        assertTrue(me.contains("meSheetTitle"))
        assertTrue(meIos.contains("MeSheetChrome("))
        // 我的半弹框必须走公共 PublicSheet（公共关闭钮 CircleIconKind.Close + r32 面板 + 居中标题），不得私搭壳。
        val meV2 = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeV2.kt").readText()
        val chrome = meV2.substring(meV2.indexOf("internal fun MeSheetChrome("), meV2.indexOf("internal fun MeSearchField("))
        assertTrue(chrome.contains("PublicSheet("))
        assertTrue(chrome.contains("onClose = onDismiss"))
        // 半弹框内容自适应：不再把稿件固定高度写死为 minHeight/heightCap（避免按钮被裁/被底部遮挡）。
        assertFalse(chrome.contains("minHeight"))
        assertFalse(chrome.contains("heightCap"))
        assertFalse(chrome.contains("0x660F172A"))
        assertFalse(chrome.contains("MeIcon.CloseSmall"))
        assertFalse(chrome.contains("topStart = px(24f)"))
        val iosV2 = repoFile("apps/ios/Qlutch/Shell/MeV2.swift").readText()
        val iosChrome = iosV2.substring(iosV2.indexOf("struct MeSheetChrome"))
        assertTrue(iosChrome.contains("PublicSheet("))
        assertTrue(iosChrome.contains("onClose: onDismiss"))
        assertFalse(iosChrome.contains("minHeight"))
        assertFalse(iosChrome.contains("heightCap"))
        assertFalse(iosChrome.contains("MeIconMark(.closeSmall"))
        assertFalse(iosChrome.contains("topLeadingRadius: 24"))
        assertFalse(Regex("\\bSheetTitle\\(").containsMatchIn(me))
        assertFalse(Regex("\\bSheetTitle\\(").containsMatchIn(meIos))
        val friends = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/FriendsPage.kt").readText()
        assertTrue(friends.contains("title = \"给学习组起个名\""))
        assertFalse(friends.contains("onClose = onDismiss, title = \"给学习组起个名\""))

        val imports = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/ImportSheet.kt").readText()
        val importsIos = repoFile("apps/ios/Qlutch/Home/ImportSheet.swift").readText()
        assertTrue(imports.contains("PublicSheet("))
        assertTrue(importsIos.contains("PublicSheet("))
        assertFalse(imports.contains("fun Handle("))
        assertFalse(imports.contains("topStart = 28.dp"))
        assertFalse(importsIos.contains("sheetChrome"))
        assertFalse(importsIos.contains("height: 4)"))

        val option = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").readText()
        val optionIos = repoFile("apps/ios/Qlutch/UI/Controls.swift").readText()
        assertTrue(option.substring(option.indexOf("fun OptionSheet("), option.indexOf("fun SheetRow(")).contains("PublicSheet("))
        assertFalse(option.substring(option.indexOf("fun OptionSheet("), option.indexOf("fun SheetRow(")).contains("topStart = 28.dp"))
        assertTrue(optionIos.substring(optionIos.indexOf("struct OptionSheet"), optionIos.indexOf("func bundled(")).contains("PublicSheet("))
        assertFalse(optionIos.substring(optionIos.indexOf("struct OptionSheet"), optionIos.indexOf("func bundled(")).contains("cornerRadius: 28"))

        val record = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/RecordScreen.kt").readText()
        val recordIos = repoFile("apps/ios/Qlutch/Home/RecordPage.swift").readText()
        assertTrue(record.contains("PublicSheet("))
        assertFalse(record.contains("0x73171733"))
        assertFalse(record.contains("topStart = 28.dp"))
        assertTrue(recordIos.contains("PublicSheet("))
        assertFalse(recordIos.substring(recordIos.indexOf("private var permissionSheet"), recordIos.indexOf("private var menu")).contains("cornerRadius: 28"))

        val focus = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt").readText()
        val focusIos = repoFile("apps/ios/Qlutch/Home/PracticeFlow.swift").readText()
        // 旧 ComboCard 已在 97701f7 移除；FocusSheet 之后的函数是 HintShopSheet。
        val focusFn = focus.substring(focus.indexOf("fun FocusSheet("), focus.indexOf("private fun HintShopSheet("))
        assertTrue(focusFn.contains("PublicSheet("))
        assertFalse(focusFn.contains("0x73000000"))
        assertTrue(focusIos.substring(focusIos.indexOf("private var focusSheet"), focusIos.indexOf("private var comboCard")).contains("PublicSheet("))
        assertFalse(focusIos.substring(focusIos.indexOf("private var comboCard"), focusIos.indexOf("private var back")).contains("PublicSheet("))

        val learn = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val learnIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        val pick = learn.substring(learn.indexOf("fun PackPickSheet("), learn.indexOf("private fun PackPickCard("))
        val pickIos = learnIos.substring(learnIos.indexOf("struct PackPickSheet"), learnIos.indexOf("private struct PackPickCard"))
        assertTrue(pick.contains("PublicSheet("))
        assertTrue(pick.contains("SearchCapsule("))
        assertTrue(pickIos.contains("PublicSheet("))
        assertTrue(pickIos.contains("SearchCapsule("))
        assertTrue(learn.contains("ShellScrim("))
        assertTrue(learnIos.contains("PublicScrim("))
        val mode = learn.substring(learn.indexOf("fun NodeModeSheet("), learn.indexOf("internal data class PackPickItem"))
        assertTrue(mode.contains("LearnFlowCard("))
        assertFalse(mode.contains("PublicSheet("))

        val knowledge = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        val knowledgeIos = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        assertTrue(knowledge.contains("0x4D000000") || knowledge.contains("scrim"))
        assertFalse(knowledge.contains("PublicSheet("))
        assertTrue(knowledgeIos.contains("Color.black.opacity(0.3)"))
        assertFalse(knowledgeIos.contains("PublicSheet("))

        val sidebar = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt").readText()
        assertTrue(sidebar.contains("fun PublicSidebar("))
        assertFalse(sidebar.contains("PublicSheet("))
        val toast = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/TopToast.kt").readText()
        assertFalse(toast.contains("PublicSheet("))
    }

    @Test
    fun captchaSheetKeepsTheGlobalRadiusAndHarmonyFlowUntouched() {
        assertEquals(32f, PublicSheetSpec.RADIUS, 0.001f)
        val sheet = source("ui/PublicSheet.kt")
        val ios = repoFile("apps/ios/Qlutch/UI/PublicSheet.swift").readText()
        assertTrue(sheet.contains("const val RADIUS = 32f"))
        assertTrue(ios.contains("static let radius: CGFloat = 32"))
        val captcha = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/CaptchaSheet.kt").readText()
        val captchaIos = repoFile("apps/ios/Qlutch/Flow/CaptchaSheet.swift").readText()
        assertFalse(captcha.contains("topRadius"))
        assertFalse(captchaIos.contains("topRadius"))
        assertFalse(sheet.contains("topRadius"))
        assertFalse(ios.contains("topRadius"))
        assertTrue(sheet.contains("designDp(PublicSheetSpec.RADIUS, scale)"))
        assertTrue(ios.contains("PublicSheetSpec.radius * scale"))
        assertTrue(captcha.contains("bottomInset = keyboardPad"))
        assertTrue(captchaIos.contains("bottomInset: keyboardOverlap"))
        assertTrue(captcha.contains("PhosphorIcon.ArrowsClockwise"))
        assertTrue(captchaIos.contains(".arrowsClockwise"))
        assertFalse(captcha.contains("RefreshGlyph"))
        assertFalse(captchaIos.contains("RefreshGlyph"))
        assertEquals("305c64582f9bd9d2969b07f3104b1d9f", cn.com.qlutch.app.ui.PhosphorRegular.ARROWSCLOCKWISE_D_MD5)
        assertTrue(cn.com.qlutch.app.ui.PhosphorRegular.spec(cn.com.qlutch.app.ui.PhosphorIcon.ArrowsClockwise).startsWith("M 224 48"))
        val phosphorIos = repoFile("apps/ios/Qlutch/UI/PhosphorRegular.swift").readText()
        assertTrue(phosphorIos.contains("arrowsClockwiseDMd5 = \"305c64582f9bd9d2969b07f3104b1d9f\""))
        assertTrue(phosphorIos.contains("case .arrowsClockwise:"))
        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val flow = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        assertTrue(activity.contains("tween(220, easing = FastOutSlowInEasing)"))
        assertTrue(flow.contains(".easeInOut(duration: 0.22)"))
        val harmony = repoFile("apps/harmony/entry/src/main/ets/flow/FlowHost.ets").readText()
        val harmonyApi = repoFile("apps/harmony/entry/src/main/ets/flow/IdentityApi.ets").readText()
        assertFalse(harmony.contains("安全验证"))
        assertFalse(harmony.contains("captcha_id"))
        assertFalse(harmonyApi.contains("captcha_id"))
    }

    @Test
    fun footerIsReservedWhenNoMinHeightSoTheBodyScrollsAndTheFooterStaysVisible() {
        val sheet = source("ui/PublicSheet.kt")
        // No minHeight but a footer (PackPick with heightCap): body gets weight(fill = false),
        // so it is capped by the space left after header + footer, yet still shrinks to its content.
        assertTrue(sheet.contains("val reserveFooter = !expandBody && footer != null"))
        assertTrue(sheet.contains("reserveFooter -> Modifier.weight(1f, fill = false)"))
        // minHeight path unchanged: body still fills remaining space.
        assertTrue(sheet.contains("val expandBody = minSheet != null"))
        assertTrue(sheet.contains("expandBody -> Modifier.weight(1f, fill = true)"))
        // PackPick、AI 聊天「保存题卡到知识包」和连胜打卡日历传 footer，其余 PublicSheet 调用方保持普通内容区。
        val callers = repoFile("apps/android/app/src/main/java").walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "PublicSheet.kt" }
            .filter { f ->
                val t = f.readText()
                val i = t.indexOf("PublicSheet(")
                i >= 0 && t.substring(i, minOf(t.length, i + 1500)).contains("footer = {")
            }
            .map { it.name }
            .sorted()
            .toList()
        assertEquals(listOf("AiChatActivity.kt", "LearnFlowSheet.kt", "StreakCalendarSheet.kt"), callers)
        val pick = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        assertTrue(pick.contains("heightCap = sheetCap"))
        assertFalse(pick.contains("minHeight = sheetMin"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var remaining = 8
        while (remaining > 0) {
            remaining -= 1
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("Missing $relative")
    }

    private fun source(name: String): String = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/$name").readText()

    @Test
    fun heightCapLimitsSheetAndNeverRaisesMaxToFullViewport() {
        assertEquals(764f, tallFlowVisibleHeight(390f, 844f), 0.01f)
        assertEquals(720f, publicSheetScreenCapHeight(900f), 0.01f)
        assertEquals(675.2f, publicSheetScreenCapHeight(844f), 0.01f)
        assertEquals(null to 844f, publicSheetClampHeight(390f, 900f, null))
        assertEquals(764f to 844f, publicSheetClampHeight(390f, 900f, 764f))
        // min taller than canvas max: keep max at canvas, clamp min down
        assertEquals(844f to 844f, publicSheetClampHeight(390f, 900f, 880f))
        assertEquals(844f to 844f, publicSheetClampHeight(390f, 900f, 1200f))
        // PackPick 80% screen cap
        assertEquals(null to 720f, publicSheetClampHeight(390f, 900f, null, 720f))
        assertEquals(700f to 720f, publicSheetClampHeight(390f, 900f, 700f, 720f))
        assertEquals(720f to 720f, publicSheetClampHeight(390f, 900f, 800f, 720f))
        val sheet = source("ui/PublicSheet.kt")
        val ios = repoFile("apps/ios/Qlutch/UI/PublicSheet.swift").readText()
        assertTrue(sheet.contains("heightCap: Dp? = null"))
        assertTrue(sheet.contains("publicSheetScreenCapHeight"))
        assertTrue(sheet.contains("publicSheetClampHeight"))
        assertTrue(ios.contains("var heightCap: CGFloat? = nil"))
        assertTrue(ios.contains("publicSheetScreenCapHeight"))
        assertTrue(ios.contains("publicSheetClampHeight"))
        val pick = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val pickIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        assertTrue(pick.contains("heightCap = sheetCap"))
        assertTrue(pickIos.contains("heightCap: sheetCap"))
        assertTrue(pick.contains("publicSheetScreenCapHeight"))
        assertTrue(pickIos.contains("publicSheetScreenCapHeight"))
        assertFalse(pick.contains("minHeight = sheetMin"))
        assertFalse(pickIos.contains("minHeight: sheetMin"))
        val tall = pick.substring(pick.indexOf("fun TallFlowCard("), pick.indexOf("fun LearnModeRows("))
        val tallIos = pickIos.substring(pickIos.indexOf("struct TallFlowCard"), pickIos.indexOf("struct LearnModeRows"))
        assertTrue(tall.contains("fillMaxWidth()"))
        assertTrue(tall.contains("heightDp * 0.8f"))
        assertTrue(tallIos.contains("proxy.size.width"))
        assertTrue(tallIos.contains("proxy.size.height * 0.8"))
    }
}
