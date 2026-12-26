package cn.com.qlutch.app.flow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class FlowLogicTest {
    @Test
    fun optionKeysAreTheBridgeLabels() {
        val age = FlowLogic.question(2)
        assertEquals("age", age.stepId)
        assertEquals(listOf("18 岁以下", "18–25 岁", "26–35 岁", "35 岁以上"), age.choices)
        age.choices.forEach { assertEquals(it, FlowLogic.answerKey(it)) }
        assertEquals("建档完成，上传第一份材料", FlowLogic.question(7).finishLabel)
        assertEquals(null, FlowLogic.question(6).finishLabel)
        assertEquals(7, FlowLogic.questions.size)
    }

    @Test
    fun skipFollowsTheServerNextStep() {
        assertEquals(FlowRoute.HOME, FlowLogic.placeAfterSession(FlowLogic.NEXT_HOME, true).route)
        val unfinished = FlowLogic.placeAfterSession(FlowLogic.NEXT_ONBOARDING, true)
        assertEquals(FlowRoute.NICKNAME, unfinished.route)
        assertFalse(unfinished.route == FlowRoute.HOME)
        assertFalse(unfinished.route == FlowRoute.WAIT)
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_ACCEPTED))
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_RUNNING))
    }

    @Test
    fun h3RoutesStayAnImplementationHypothesis() {
        assertEquals(FlowRoute.NICKNAME, FlowLogic.placeAfterSession(FlowLogic.NEXT_ONBOARDING, false).route)
        assertEquals(FlowRoute.PERMISSIONS_CONTACTS, FlowLogic.placeAfterSession(FlowLogic.NEXT_FIRST_PACK, false).route)
        assertEquals(FlowRoute.PACK, FlowLogic.placeAfterSession(FlowLogic.NEXT_FIRST_PACK, true).route)
        assertEquals(FlowRoute.HOME, FlowLogic.placeAfterSession(FlowLogic.NEXT_HOME, false).route)
        assertEquals(FlowRoute.QUESTION, FlowLogic.placeForOnboarding("exam_track").route)
        assertEquals(6, FlowLogic.placeForOnboarding("exam_track").stepIndex)
        assertEquals(FlowRoute.AVATAR, FlowLogic.placeForOnboarding("avatar").route)
        assertEquals(
            listOf("lion", "tiger", "panda", "elephant", "giraffe", "zebra", "penguin", "monkey", "hippo", "flamingo"),
            FlowLogic.avatarChoices.map { it.slug },
        )
        assertEquals("panda", FlowLogic.avatarSlug("熊猫"))
        assertEquals(null, FlowLogic.avatarSlug("熊猫 "))
        assertEquals(null, FlowLogic.avatarSlug("panda"))
        FlowLogic.avatarChoices.forEach { choice ->
            assertFalse(choice.slug == choice.label)
            assertEquals(choice.slug, FlowLogic.avatarSlug(choice.label))
        }
    }

    @Test
    fun otpAndMapGate() {
        assertFalse(FlowLogic.otpContinueEnabled("12345"))
        assertTrue(FlowLogic.otpContinueEnabled("123456"))
        assertFalse(FlowLogic.otpContinueEnabled("12345a"))
        assertEquals("138 0013 8000", FlowLogic.formatPhone("+86", "13800138000"))
        val phone = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").readText()
        val field = phone.substringAfter("fun PhoneField(").substringBefore("fun LanguageChip(")
        assertTrue(field.contains("请输入手机号"))
        assertFalse(field.contains("138 0013 8000"))
        assertEquals("1234 5", FlowLogic.formatPhone("+852", "12345"))
        assertEquals("1234 5678", FlowLogic.formatPhone("+852", "12345678"))
        assertTrue(FlowLogic.waitReleasesHome(FlowLogic.JOB_MAP_READY))
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_ACCEPTED))
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_RUNNING))
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_FAILED_RETRYABLE))
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_FAILED_TERMINAL))
        assertFalse(FlowLogic.waitReleasesHome(""))
        assertTrue(FlowLogic.waitAllowsRetry(FlowLogic.JOB_FAILED_RETRYABLE, true))
        assertFalse(FlowLogic.waitAllowsRetry(FlowLogic.JOB_FAILED_TERMINAL, false))
        assertFalse(FlowLogic.waitAllowsRetry(FlowLogic.JOB_FAILED_RETRYABLE, false))
        assertFalse(FlowLogic.waitAllowsRetry(FlowLogic.JOB_ACCEPTED, false))
        assertEquals(0, FlowLogic.readingLoopFrame(0L))
        assertEquals(0, FlowLogic.readingLoopFrame(FlowLogic.READING_LOOP_MILLIS))
        assertEquals(1, FlowLogic.readingLoopFrame(FlowLogic.READING_LOOP_MILLIS + 40L))
        assertTrue(FlowLogic.waitMeterFraction() < 1f)
        assertEquals(99f / 248f, FlowLogic.waitMeterFraction(), 0.0001f)
        val key = FlowLogic.newIdempotencyKey()
        assertTrue(key.isNotEmpty())
        assertTrue(key.length <= 200)
        assertTrue(key.all { it.code in 32..126 })
    }

    @Test
    fun mainlandPhoneStaysThreeFourFourAndCaretStaysAfterTheLastDigit() {
        val expect = listOf(
            "1",
            "13",
            "138",
            "138 0",
            "138 00",
            "138 001",
            "138 0013",
            "138 0013 8",
            "138 0013 80",
            "138 0013 800",
            "138 0013 8000",
        )
        var shown = ""
        val typed = "13800138000"
        for (index in typed.indices) {
            val after = shown + typed[index]
            val proposed = FlowLogic.cursorAfterReplacement(shown, after)
            val edit = FlowLogic.editPhoneField(FlowLogic.REGION_MAINLAND, after, proposed)
            assertEquals(expect[index], edit.text)
            assertEquals(edit.text.length, edit.cursor)
            assertEquals(typed.substring(0, index + 1), edit.digits)
            assertFalse(edit.digits.contains(" "))
            shown = edit.text
        }
    }

    @Test
    fun mainlandCaretStaysOnTheEditedDigitAcrossSpaces() {
        val full = "138 0013 8000"
        val withoutMiddleOne = full.removeRange(6, 7)
        val deleted = FlowLogic.editPhoneField(
            "+86",
            withoutMiddleOne,
            FlowLogic.cursorAfterReplacement(full, withoutMiddleOne),
        )
        assertEquals("1380038000", deleted.digits)
        assertEquals("138 0038 000", deleted.text)
        assertEquals(FlowLogic.phoneCursor(deleted.text, 5), deleted.cursor)

        val grouped = "138 4567"
        val withoutSpace = grouped.removeRange(3, 4)
        val crossed = FlowLogic.editPhoneField(
            "+86",
            withoutSpace,
            FlowLogic.cursorAfterReplacement(grouped, withoutSpace),
        )
        assertEquals("1384567", crossed.digits)
        assertEquals("138 4567", crossed.text)
        assertEquals(3, FlowLogic.digitsBeforeCursor(crossed.text, crossed.cursor))

        val inserted = crossed.text.substring(0, crossed.cursor) + "9" + crossed.text.substring(crossed.cursor)
        val typed = FlowLogic.editPhoneField("+86", inserted, crossed.cursor + 1)
        assertEquals("13894567", typed.digits)
        assertEquals("138 9456 7", typed.text)
        assertEquals(4, FlowLogic.digitsBeforeCursor(typed.text, typed.cursor))
        assertFalse(typed.digits.contains(" "))
    }

    @Test
    fun authChannelsKeepFiftyDpAndScrollInsteadOfCompressing() {
        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").readText()
        val channel = ui.substringAfter("fun ClosedChannel(").substringBefore("fun WeChatMark(")
        assertTrue(channel.contains("requiredHeight(50.dp)"))
        assertFalse(channel.contains(".height(50.dp)"))
        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val auth = activity.substringAfter("private fun AuthScreen(").substringBefore("private fun TabChip(")
        assertTrue(auth.contains("verticalScroll(rememberScrollState())"))
        assertTrue(auth.contains("AuthBody("))
        val body = activity.substringAfter("private fun AuthBody(").substringBefore("private fun AuthScreen(")
        assertTrue(body.contains("Constraints.Infinity"))
        assertTrue(activity.contains("使用微信登录"))
        assertTrue(activity.contains("使用支付宝登录"))
        assertTrue(activity.contains("FlowLogic.TOAST_CLOSED") || activity.contains("onClosed"))
    }

    @Test
    fun progressFollowsNavProgress8() {
        assertEquals(40, FlowLogic.progressFillDp(1))
        assertEquals(80, FlowLogic.progressFillDp(2))
        assertEquals(119, FlowLogic.progressFillDp(3))
        assertEquals(159, FlowLogic.progressFillDp(4))
        assertEquals(199, FlowLogic.progressFillDp(5))
        assertEquals(239, FlowLogic.progressFillDp(6))
        assertEquals(278, FlowLogic.progressFillDp(7))
        assertEquals(318, FlowLogic.progressFillDp(8))
        assertEquals(1, FlowLogic.profileProgress(1))
        assertEquals(3, FlowLogic.profileProgress(2))
        assertEquals(8, FlowLogic.profileProgress(7))
    }

    @Test
    fun avatarShellIsLocalAndPermissionsDropTheProfileBar() {
        assertEquals(10, FlowLogic.ZOO_FACE_COUNT)
        assertEquals(
            listOf("狮子", "老虎", "熊猫", "大象", "长颈鹿", "斑马", "企鹅", "猴子", "河马", "火烈鸟"),
            (0 until FlowLogic.ZOO_FACE_COUNT).map { FlowLogic.zooFaceLabel(it) },
        )
        assertEquals("熊猫", FlowLogic.zooFaceLabel(2))
        assertEquals("大象", FlowLogic.zooFaceLabel(3))
        assertFalse(FlowLogic.avatarContinueEnabled(false))
        assertTrue(FlowLogic.avatarContinueEnabled(true))
        assertEquals("建档完成，上传第一份材料", FlowLogic.question(7).finishLabel)
        assertFalse(FlowLogic.question(7).finishLabel == "建档完成，去开权限（可跳过）")

        val pack = repoFile("design/bridge-export/onboarding-8step-20261129/index.html")
        val css = repoFile("design/bridge-export/onboarding-8step-20261129/styles.css")
        assertEquals(138567, pack.length())
        assertEquals("39934c8b72a69ec673f11bab8581bdbe", md5(pack.readBytes()))
        assertEquals(6806, css.length())
        assertEquals("c2e30fa208a91e6535a9395e8e319eb2", md5(css.readBytes()))
        val bridgeTiger = repoFile("design/bridge-export/onboarding-8step-20261129/images/742500dca9c0576cf9cc83fb6cdced388988a72e.png")
        val bridgePanda = repoFile("design/bridge-export/onboarding-8step-20261129/images/f6e3537bc60f2c3496ebba88a5c7294ee1bdc27a.png")
        val bridgeElephant = repoFile("design/bridge-export/onboarding-8step-20261129/images/462e1707b824012d5a551e5295da2c21475360a9.png")
        val bridgeGiraffe = repoFile("design/bridge-export/onboarding-8step-20261129/images/0439dfd9f8b0a8991894aea6a213f010515d6eee.png")
        assertEquals(md5(bridgeTiger.readBytes()), md5(repoFile("apps/android/app/src/main/res/drawable-nodpi/flow_zoo_1.png").readBytes()))
        assertEquals(md5(bridgePanda.readBytes()), md5(repoFile("apps/android/app/src/main/res/drawable-nodpi/flow_zoo_2.png").readBytes()))
        assertEquals(md5(bridgeElephant.readBytes()), md5(repoFile("apps/android/app/src/main/res/drawable-nodpi/flow_zoo_3.png").readBytes()))
        assertEquals(md5(bridgeGiraffe.readBytes()), md5(repoFile("apps/android/app/src/main/res/drawable-nodpi/flow_zoo_4.png").readBytes()))

        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val routes = activity.substringAfter("when (place.route)").substringBefore("private fun runOnUi")
        val nick = routes.substringAfter("FlowRoute.NICKNAME ->").substringBefore("FlowRoute.AVATAR ->")
        val avatarRoute = routes.substringAfter("FlowRoute.AVATAR ->").substringBefore("FlowRoute.QUESTION ->")
        assertTrue(nick.contains("writeOnboarding(bearer, \"nickname\""))
        assertTrue(nick.contains("advanceOnboarding"))
        assertFalse(nick.contains("FlowRoute.QUESTION"))
        assertTrue(avatarRoute.contains("writeOnboarding(bearer, \"avatar\""))
        assertTrue(avatarRoute.contains("FlowLogic.avatarSlug(FlowLogic.zooFaceLabel(avatarCenter))"))
        assertTrue(avatarRoute.contains("advanceOnboarding"))
        assertFalse(avatarRoute.contains("FlowRoute.QUESTION"))
        assertFalse(avatarRoute.contains("openHome"))
        assertFalse(avatarRoute.contains("onboarding_completed"))
        assertFalse(avatarRoute.contains("NEED_FIRST_PACK"))
        assertEquals(
            FlowLogic.avatarChoices.map { it.slug },
            listOf("lion", "tiger", "panda", "elephant", "giraffe", "zebra", "penguin", "monkey", "hippo", "flamingo"),
        )
        assertEquals(
            FlowLogic.avatarChoices.map { it.label },
            (0 until FlowLogic.ZOO_FACE_COUNT).map { FlowLogic.zooFaceLabel(it) },
        )
        val avatar = activity.substringAfter("private fun AvatarScreen(").substringBefore("private fun ZooSwiper(")
        assertTrue(avatar.contains("先选一个头像"))
        assertTrue(avatar.contains("让好友一眼认出你"))
        assertTrue(avatar.contains("左右滑动切换"))
        assertTrue(avatar.contains("继续"))
        assertTrue(avatar.contains("FlowTopBar(2"))
        assertFalse(avatar.contains("跳过"))
        assertFalse(avatar.contains("writeOnboarding"))
        for (screen in listOf(
            "PermissionContactsScreen(",
            "PermissionLocationScreen(",
            "PackScreen(",
            "MoreScreen(",
            "PasteScreen(",
            "WaitScreen(",
        )) {
            val body = activity.substringAfter("private fun $screen")
            val head = body.substringBefore("FlowTopBar(").substringBefore("private fun ")
            assertTrue(screen, head.contains("BackOnlyTopBar"))
            assertFalse(screen, head.contains("StepProgress"))
        }
        assertTrue(activity.contains("建档完成，上传第一份材料").not())
        assertTrue(activity.contains("FlowLogic.profileProgress(step.index)"))
        assertFalse(activity.contains("建档完成，去开权限（可跳过）"))
        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").readText()
        assertTrue(ui.contains("PROFILE_STEPS"))
        assertFalse(ui.contains("/ 7f"))

        val ios = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        val iosAvatar = ios.substringAfter("private var avatarScreen").substringBefore("private var zooSwiper")
        assertTrue(iosAvatar.contains("先选一个头像"))
        assertTrue(iosAvatar.contains("write(stepId: \"avatar\""))
        assertTrue(iosAvatar.contains("FlowLogic.avatarSlug"))
        assertFalse(iosAvatar.contains("push(.question(2))"))
        assertFalse(ios.contains("push(.avatar)"))
        assertFalse(iosAvatar.contains("跳过"))
        assertFalse(ios.contains("FlowTopBar(step: 7"))
        assertTrue(ios.contains("BackOnlyTopBar"))
        assertTrue(ios.contains("FlowLogic.profileProgress(step.index)"))

        val harmony = repoFile("apps/harmony/entry/src/main/ets/flow/FlowHost.ets").readText()
        val harmonyAvatar = harmony.substringAfter("avatarPage() {").substringBefore("zooFace(index: number")
        assertTrue(harmonyAvatar.contains("先选一个头像"))
        assertTrue(harmonyAvatar.contains("this.writeStep('avatar', '', slug)"))
        assertTrue(harmonyAvatar.contains("FlowLogic.avatarSlug"))
        assertFalse(harmonyAvatar.contains("this.push('question', 2)"))
        assertFalse(harmony.contains("this.push('avatar', 2)"))
        assertTrue(harmony.contains("current_step_id"))
        assertFalse(harmonyAvatar.contains("跳过"))
        assertFalse(harmony.contains("this.top(7)"))
        assertTrue(harmony.contains("this.backOnly()"))
        assertTrue(harmony.contains("FlowLogic.profileProgress(this.step)"))
        val controls = repoFile("apps/harmony/entry/src/main/ets/ui/Controls.ets").readText()
        assertTrue(controls.contains("/ 8) * 100"))
        assertFalse(controls.contains("/ 7) * 100"))
    }

    @Test
    fun waitCopyAndGifBytes() {
        assertEquals("正在挖掘知识点", FlowLogic.WAIT_TITLE)
        assertEquals("生成知识地图需要一点时间，完成后才会进入首页", FlowLogic.WAIT_CAPTION)
        assertEquals("请先在这一页等完，不能提前进入首页", FlowLogic.WAIT_FOOTNOTE)
        assertFalse(FlowLogic.WAIT_TITLE == "正在挖掘")
        val pack = repoFile("design/bridge-export/onboarding-20261125/index.html")
        assertEquals(403695, pack.length())
        assertEquals("e6aae9f3ffd6cf52253725b2279d31c5", md5(pack.readBytes()))
        val android = repoFile("apps/android/app/src/main/res/raw/reading_2s.webp")
        val bytes = android.readBytes()
        assertEquals("RIFF", bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII))
        assertEquals("WEBP", bytes.copyOfRange(8, 12).toString(Charsets.US_ASCII))
        assertTrue(hasTransparentPixels(bytes))
        val ios = repoFile("apps/ios/Qlutch/Resources/reading_2s.webp")
        assertEquals(md5(bytes), md5(ios.readBytes()))
        assertTrue(hasTransparentPixels(ios.readBytes()))
        val harmony = repoFile("apps/harmony/entry/src/main/resources/rawfile/reading_2s.gif")
        assertEquals("681cab961700fa5138eb5485a97baba3", md5(harmony.readBytes()))
    }

    @Test
    fun sheetsOnlyListTheLockedChoices() {
        assertEquals(listOf("+86", "+852"), FlowLogic.regions.map { it.code })
        assertEquals(listOf("zh-Hans", "zh-Hant"), FlowLogic.languages.map { it.locale })
        assertEquals(listOf("香港"), FlowLogic.filterRegions("852").map { it.name })
        assertEquals(listOf("繁体中文"), FlowLogic.filterLanguages("繁").map { it.label })
        assertEquals("功能尚未开放", FlowLogic.TOAST_CLOSED)
    }

    @Test
    fun waitFailureStaysOnTheWaitPageAndHidesRawStatus() {
        assertFalse(FlowLogic.waitFailed(FlowLogic.JOB_ACCEPTED))
        assertFalse(FlowLogic.waitFailed(FlowLogic.JOB_RUNNING))
        assertFalse(FlowLogic.waitFailed(FlowLogic.JOB_MAP_READY))
        assertTrue(FlowLogic.waitFailed(FlowLogic.JOB_FAILED_RETRYABLE))
        assertTrue(FlowLogic.waitFailed(FlowLogic.JOB_FAILED_TERMINAL))
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_FAILED_RETRYABLE))
        assertFalse(FlowLogic.waitReleasesHome(FlowLogic.JOB_FAILED_TERMINAL))
        assertTrue(FlowLogic.waitAllowsRetry(FlowLogic.JOB_FAILED_RETRYABLE, true))
        assertFalse(FlowLogic.waitAllowsRetry(FlowLogic.JOB_FAILED_TERMINAL, true))

        assertEquals(
            "地图暂时没有生成，可以用同一份材料再试一次",
            FlowLogic.waitFailureMessage(FlowLogic.JOB_FAILED_RETRYABLE, null),
        )
        assertEquals(
            "这份材料已经无法读取，请重新上传",
            FlowLogic.waitFailureMessage(FlowLogic.JOB_FAILED_TERMINAL, "  "),
        )
        assertEquals(
            "地图暂时没有生成，可以用同一份材料再试一次",
            FlowLogic.waitFailureMessage(FlowLogic.JOB_FAILED_RETRYABLE, "failed_retryable"),
        )
        assertEquals("服务暂时不可用", FlowLogic.waitFailureMessage(FlowLogic.JOB_FAILED_TERMINAL, "服务暂时不可用"))
        assertEquals("", FlowLogic.waitFailureMessage(FlowLogic.JOB_RUNNING, null))
        assertFalse(FlowLogic.WAIT_FAIL_TITLE == FlowLogic.WAIT_TITLE)
        assertEquals("", FlowLogic.sourcePageError("failed_retryable"))
        assertEquals("", FlowLogic.sourcePageError(" failed_terminal "))
        assertEquals("", FlowLogic.sourcePageError("map_ready"))
        assertEquals("VALIDATION_MATERIAL_NOT_UPLOADED", FlowLogic.sourcePageError("VALIDATION_MATERIAL_NOT_UPLOADED"))

        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val wait = activity.substringAfter("private fun WaitScreen(").substringBefore("private fun ReadingGif(")
        assertTrue(wait.contains("FlowLogic.WAIT_FAIL_TITLE"))
        assertTrue(wait.contains("failure_message"))
        assertTrue(wait.contains("if (failed)"))
        assertTrue(wait.contains("if (retryable)"))
        assertTrue(wait.contains("再试一次"))
        assertFalse(wait.contains("failure_code"))
        assertFalse(wait.contains("JOB_FAILED_RETRYABLE"))
        val paste = activity.substringAfter("private fun PasteScreen(").substringBefore("private fun WaitScreen(")
        val more = activity.substringAfter("private fun MoreScreen(").substringBefore("private fun PasteScreen(")
        assertTrue(paste.contains("FlowLogic.sourcePageError"))
        assertTrue(more.contains("FlowLogic.sourcePageError"))
        val retry = activity.substringAfter("fun retryImport()").substringBefore("fun skipFirstPack()")
        assertTrue(retry.contains("FlowLogic.newIdempotencyKey()"))
        assertTrue(retry.contains("packId, materialId"))
        assertFalse(retry.contains("createUploadUrl"))
        val overlay = activity.substringAfter("overlay = {").substringBefore("when (place.route)")
        assertFalse(overlay.contains("ClosedToast"))
        assertTrue(activity.contains("showCapsule(FlowLogic.TOAST_CLOSED)"))
        val auth = activity.substringAfter("FlowRoute.AUTH ->").substringBefore("FlowRoute.OTP ->")
        assertTrue(auth.contains("onClosed = { showCapsule(FlowLogic.TOAST_CLOSED) }"))

        val ios = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        val iosLogic = repoFile("apps/ios/Qlutch/Flow/FlowLogic.swift").readText()
        val iosControls = repoFile("apps/ios/Qlutch/UI/Controls.swift").readText()
        assertTrue(iosLogic.contains("func waitFailureMessage"))
        assertTrue(iosLogic.contains("func sourcePageError"))
        assertTrue(ios.contains("OtpCaptureField"))
        assertTrue(ios.contains("otpFocused = true"))
        assertTrue(ios.contains("FlowLogic.waitFailTitle"))
        assertTrue(ios.contains("FlowLogic.sourcePageError"))
        assertTrue(ios.contains("showCapsule(FlowLogic.toastClosed)"))
        assertFalse(ios.contains("ClosedToast(visible: true)"))
        assertTrue(ios.contains("使用微信登录"))
        assertTrue(ios.contains("使用支付宝登录"))
        assertFalse(ios.substringAfter("private var wait:").substringBefore("private var regionSheet:").contains("failure_code"))
        val iosRetry = ios.substringAfter("private func retryImport()").substringBefore("private func callError")
        assertTrue(iosRetry.contains("FlowLogic.newIdempotencyKey()"))
        assertTrue(iosRetry.contains("packId: packId, materialId: materialId"))
        assertFalse(iosRetry.contains("createUploadURL"))
        assertTrue(iosControls.contains("becomeFirstResponder()"))
        assertTrue(iosControls.contains("keyboardType = .numberPad"))
        assertFalse(ios.contains(".frame(width: 1, height: 1)"))

        val harmony = repoFile("apps/harmony/entry/src/main/ets/flow/FlowHost.ets").readText()
        val harmonyLogic = repoFile("apps/harmony/entry/src/main/ets/flow/FlowLogic.ets").readText()
        assertTrue(harmonyLogic.contains("static waitFailureMessage"))
        assertTrue(harmonyLogic.contains("static sourcePageError"))
        assertTrue(harmony.contains("FlowLogic.waitFailTitle"))
        assertTrue(harmony.contains("FlowLogic.sourcePageError"))
        assertTrue(harmony.contains("failure_message"))
        assertTrue(harmony.contains("ClosedToast({ visible: true })"))
        assertTrue(harmony.contains("使用微信登录"))
        assertTrue(harmony.contains("使用支付宝登录"))
        val harmonyWait = harmony.substringAfter("waitPage()").substringBefore("top(stepIndex: number)")
        assertFalse(harmonyWait.contains("failure_code"))
        assertTrue(harmonyWait.contains("this.waitFailed"))
        assertTrue(harmonyWait.contains("再试一次"))
        val harmonyRetry = harmony.substringAfter("private retryImport()").substringBefore("private pickFile()")
        assertTrue(harmonyRetry.contains("FlowLogic.newIdempotencyKey()"))
        assertTrue(harmonyRetry.contains("this.packId, this.materialId"))
        assertFalse(harmonyRetry.contains("createUploadUrl"))
    }

    @Test
    fun otpScreenShowsNumericKeyboardOnEnterAndTap() {
        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val routes = activity.substringAfter("when (place.route)").substringBefore("private fun runOnUi")
        // Register, login, and the no-account create path all open this one screen.
        assertEquals(1, routes.split("OtpScreen(").size - 1)
        // 图形验证码（a0726c7）之后，验证码通过才统一 push 验证码页：注册、登录、无账号创建都先开验证码。
        assertEquals(0, routes.split("FlowPlace(FlowRoute.OTP)").size - 1)
        val captchaOk = activity.substringAfter("onSuccess = { response ->").substringBefore("onAccountMissing")
        assertTrue(captchaOk.contains("if (gate.pushOtp) push(FlowPlace(FlowRoute.OTP))"))
        assertTrue(routes.contains("captcha = CaptchaGate(mode, pushOtp = true)"))
        assertTrue(routes.contains("captcha = CaptchaGate(FlowLogic.PURPOSE_REGISTER, pushOtp = true)"))

        val otp = activity.substringAfter("private fun OtpScreen(").substringBefore("private fun NoAccountScreen(")
        val cells = otp.substringAfter("查看你的短信").substringBefore("Text(line")
        assertTrue(cells.contains("OtpCells(code)"))
        assertTrue(cells.indexOf("OtpCells(code)") < cells.indexOf("OtpCaptureField("))
        assertTrue(cells.contains("matchParentSize()"))
        assertFalse(otp.contains("size(1.dp)"))
        assertTrue(otp.contains("FocusRequester()"))
        assertTrue(otp.contains("requestFocus()"))
        assertTrue(otp.contains("LaunchedEffect(laidOut)"))
        assertTrue(otp.contains("onGloballyPositioned"))
        assertTrue(otp.contains("KeyboardType.Number"))
        assertTrue(otp.contains("keyboard?.show()"))
        assertTrue(otp.contains("showSoftInput(view, 0)"))
        assertTrue(otp.contains("FlowLogic.otpContinueEnabled(code)"))
        assertTrue(otp.contains("BasicTextField("))
    }

    @Test
    fun authSheetsOverlayThePageAndOnlyTouchLocalChoice() {
        val source = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val overlay = source.substringAfter("overlay = {").substringBefore("when (place.route)")
        assertTrue(overlay.contains("if (sheet == \"region\")"))
        assertTrue(overlay.contains("if (sheet == \"language\")"))
        assertTrue(overlay.contains("region = choice.code"))
        assertTrue(overlay.contains("locale = choice.locale"))
        assertTrue(overlay.contains("sheet = \"\""))
        assertFalse(overlay.contains("api."))
        val page = source.substringAfter("when (place.route)").substringBefore("private fun runOnUi")
        assertFalse(page.contains("OptionSheet("))
        val board = source.substringAfter("private fun Board(").substringBefore("private fun AuthScreen")
        val column = board.substringAfter("Column(").substringBefore("overlay()")
        assertTrue(column.contains("content()"))
        assertFalse(column.contains("OptionSheet("))
    }

    @Test
    fun packAndMoreImportUseBridgeIcons() {
        val names = listOf(
            "flow_icon_camera.png",
            "flow_icon_upload.png",
            "flow_icon_douyin.png",
            "flow_icon_bilibili.png",
            "flow_icon_paste.png",
        )
        names.forEach { name ->
            val android = repoFile("apps/android/app/src/main/res/drawable-nodpi/$name").readBytes()
            val ios = repoFile("apps/ios/Qlutch/Resources/$name").readBytes()
            val harmony = repoFile("apps/harmony/entry/src/main/resources/rawfile/$name").readBytes()
            assertEquals(md5(android), md5(ios))
            assertEquals(md5(android), md5(harmony))
            val wide = if (name == "flow_icon_camera.png" || name == "flow_icon_upload.png") 112 else 80
            assertEquals(wide, pngSize(android).first)
            assertEquals(wide, pngSize(android).second)
        }

        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val pack = activity.substringAfter("private fun PackScreen(").substringBefore("private fun MoreScreen(")
        val more = activity.substringAfter("private fun MoreScreen(").substringBefore("private fun PasteScreen(")
        assertTrue(pack.contains("R.drawable.flow_icon_camera"))
        assertFalse(pack.contains("TakePicturePreview"))
        assertTrue(pack.contains("ActivityResultContracts.TakePicture()"))
        assertTrue(pack.contains("launchFullResCamera"))
        assertTrue(pack.contains("spacedBy(16.dp)"))
        assertFalse(pack.contains("\"拍\""))
        assertTrue(more.contains("R.drawable.flow_icon_upload"))
        assertTrue(more.contains("R.drawable.flow_icon_douyin"))
        assertTrue(more.contains("R.drawable.flow_icon_bilibili"))
        assertTrue(more.contains("R.drawable.flow_icon_paste"))
        assertTrue(more.contains("shadowOffsetY = 0.dp"))
        assertTrue(more.contains("spacedBy(4.dp)"))
        assertFalse(more.contains("\"传\""))

        val ios = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        val iosPack = ios.substringAfter("private var pack:").substringBefore("private var more:")
        val iosMore = ios.substringAfter("private var more:").substringBefore("private var paste:")
        assertTrue(iosPack.contains("flow_icon_camera"))
        assertFalse(iosPack.contains("\"拍\""))
        assertTrue(iosMore.contains("flow_icon_upload"))
        assertTrue(iosMore.contains("flow_icon_douyin"))
        assertTrue(iosMore.contains("flow_icon_bilibili"))
        assertTrue(iosMore.contains("flow_icon_paste"))
        assertTrue(iosMore.contains("offsetY: 0"))
        assertFalse(iosMore.contains("\"传\""))

        val harmony = repoFile("apps/harmony/entry/src/main/ets/flow/FlowHost.ets").readText()
        val harmonyPack = harmony.substringAfter("packPage() {").substringBefore("morePage() {")
        val harmonyMore = harmony.substringAfter("morePage() {").substringBefore("pastePage() {")
        assertTrue(harmonyPack.contains("flow_icon_camera.png"))
        assertTrue(harmonyPack.contains("lineHeight(22)"))
        assertTrue(harmonyPack.contains("lineHeight(18)"))
        assertFalse(harmonyPack.contains("'拍'"))
        assertTrue(harmonyMore.contains("flow_icon_upload.png"))
        assertTrue(harmonyMore.contains("flow_icon_douyin.png"))
        assertTrue(harmonyMore.contains("flow_icon_bilibili.png"))
        assertTrue(harmonyMore.contains("flow_icon_paste.png"))
        assertTrue(harmonyMore.contains("offsetY: 0"))
        assertTrue(harmonyMore.contains("space: 4"))
        assertFalse(harmonyMore.contains("'传'"))
    }

    @Test
    fun bridgeDropZoneKeepsItsFrameAndTheDashSitsInside() {
        val html = repoFile("design/bridge-export/onboarding-20261125/index.html").readText()
        for (layer in listOf("34:143", "43:170")) {
            val marker = "data-layer-id=\"$layer\""
            val at = html.indexOf(marker)
            assertTrue(at > 0)
            val tagStart = html.lastIndexOf("<div", at)
            val tag = html.substring(tagStart, html.indexOf('>', at) + 1)
            assertTrue(tag.contains("class=\"frame drop-zone"))
            assertTrue(tag.contains("w-[358px]"))
            assertTrue(tag.contains("h-[190px]"))
            assertTrue(tag.contains("rounded-[24px]"))
            assertTrue(tag.contains("gap-[16px]"))
            assertTrue(tag.contains("items-center"))
            assertTrue(tag.contains("justify-center"))
            assertTrue(tag.contains("overflow-hidden"))
            assertFalse(tag.contains("style="))
            assertFalse(tag.contains("border-"))
            assertFalse(tag.contains("bg-"))
        }

        assertEquals(358, DropZoneFrame.WIDTH_DP)
        assertEquals(190, DropZoneFrame.HEIGHT_DP)
        assertEquals(24.0, DropZoneFrame.RADIUS_DP, 0.0)
        assertEquals(1.5, DropZoneFrame.STROKE_DP, 0.0)
        assertEquals(6.0, DropZoneFrame.DASH_ON_DP, 0.0)
        assertEquals(6.0, DropZoneFrame.DASH_OFF_DP, 0.0)
        assertEquals(0xFFE1E8F0, DropZoneFrame.COLOR)
        assertEquals(0.75, DropZoneFrame.centerlineInsetDp(), 0.0)
        assertEquals(23.25, DropZoneFrame.centerlineRadiusDp(), 0.0)

        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val draw = activity.substringAfter("private fun DrawScope.drawDropZoneDash()").substringBefore("private fun PackScreen(")
        val pack = activity.substringAfter("private fun PackScreen(").substringBefore("private fun MoreScreen(")
        val more = activity.substringAfter("private fun MoreScreen(").substringBefore("private fun PasteScreen(")
        assertTrue(draw.contains("strokePx / 2f"))
        assertTrue(draw.contains("centerlineRadiusDp()"))
        assertTrue(draw.contains("DropZoneFrame.COLOR"))
        assertTrue(draw.contains("DASH_ON_DP"))
        assertTrue(draw.contains("DASH_OFF_DP"))
        assertTrue(draw.contains("StrokeCap.Butt"))
        assertTrue(draw.contains("drawBehind"))
        assertFalse(draw.contains(".border("))
        assertTrue(pack.contains(".width(358.dp)"))
        assertTrue(pack.contains(".height(190.dp)"))
        assertTrue(pack.contains("dropZoneDash()"))
        assertTrue(pack.contains(".clip(RoundedCornerShape(24.dp))"))
        assertTrue(pack.indexOf("dropZoneDash()") < pack.indexOf(".clip(RoundedCornerShape(24.dp))"))
        assertTrue(more.contains(".width(358.dp)"))
        assertTrue(more.contains(".height(190.dp)"))
        assertTrue(more.contains("dropZoneDash()"))
        assertTrue(more.contains(".clickable { picker.launch(\"*/*\") }"))
        val moreZone = more.substringAfter(".width(358.dp)").substringBefore("horizontalAlignment")
        assertTrue(moreZone.contains("dropZoneDash()"))
        assertFalse(moreZone.contains(".clip("))

        val ios = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        val iosPack = ios.substringAfter("private var pack:").substringBefore("private var more:")
        val iosMore = ios.substringAfter("private var more:").substringBefore("private var paste:")
        val iosDash = ios.substringAfter("struct DropZoneDash").substringBefore("private extension")
        assertTrue(iosPack.contains(".frame(width: 358, height: 190)"))
        assertTrue(iosPack.contains("DropZoneDash()"))
        assertTrue(iosMore.contains(".frame(width: 358, height: 190)"))
        assertTrue(iosMore.contains("DropZoneDash()"))
        assertTrue(iosMore.contains("showImporter = true"))
        assertTrue(iosDash.contains("cornerRadius: 24, style: .circular"))
        assertTrue(iosDash.contains("strokeBorder"))
        assertTrue(iosDash.contains("QlutchTone.line"))
        val tone = repoFile("apps/ios/Qlutch/UI/Controls.swift").readText()
        assertTrue(tone.contains("static let line = Color(red: 225 / 255, green: 232 / 255, blue: 240 / 255)"))
        assertTrue(iosDash.contains("lineWidth: 1.5"))
        assertTrue(iosDash.contains("dash: [6, 6]"))
        assertTrue(iosDash.contains("allowsHitTesting(false)"))

        val harmony = repoFile("apps/harmony/entry/src/main/ets/flow/FlowHost.ets").readText()
        val harmonyPack = harmony.substringAfter("packPage() {").substringBefore("morePage() {")
        val harmonyMore = harmony.substringAfter("morePage() {").substringBefore("pastePage() {")
        val harmonyDash = harmony.substringAfter("struct DropZoneDash {")
        assertTrue(harmonyPack.contains(".width(358)"))
        assertTrue(harmonyPack.contains(".height(190)"))
        assertTrue(harmonyPack.contains("DropZoneDash()"))
        assertTrue(harmonyMore.contains(".width(358)"))
        assertTrue(harmonyMore.contains(".height(190)"))
        assertTrue(harmonyMore.contains("DropZoneDash()"))
        assertTrue(harmonyMore.contains("this.pickFile()"))
        assertTrue(harmonyDash.contains("lineWidth = stroke"))
        assertTrue(harmonyDash.contains("const stroke = 1.5"))
        assertTrue(harmonyDash.contains("const inset = stroke / 2"))
        assertTrue(harmonyDash.contains("strokeStyle = '#E1E8F0'"))
        assertTrue(harmonyDash.contains("setLineDash([6, 6])"))
        assertTrue(harmonyDash.contains("roundRect(inset, inset, 358 - stroke, 190 - stroke, 24 - inset)"))
        assertTrue(harmonyDash.contains("HitTestMode.None"))
        assertTrue(harmonyDash.contains(".width(358)"))
        assertTrue(harmonyDash.contains(".height(190)"))
    }

    @Test
    fun welcomeNicknameAvatarAndSystemPermissions() {
        assertEquals(16, FlowLogic.LOCATION_CAPTION_SP)
        assertEquals(148f, AvatarMotion.STRIDE_DP, 0f)
        assertEquals(168f, AvatarMotion.imageDp(1f), 0f)
        assertEquals(104f, AvatarMotion.imageDp(0f), 0f)
        assertEquals(136f, AvatarMotion.imageDp(0.5f), 0f)
        assertEquals(4f, AvatarMotion.ringDp(1f), 0f)
        assertEquals(0f, AvatarMotion.ringDp(0f), 0f)
        assertEquals(1f, AvatarMotion.alpha(1f), 0f)
        assertEquals(0.4f, AvatarMotion.alpha(0f), 0f)
        assertEquals(0.7f, AvatarMotion.alpha(0.5f), 0.0001f)

        val stride = AvatarMotion.STRIDE_DP
        val previousRest = AvatarMotion.imageDp(AvatarMotion.prominence(-stride, stride))
        val currentRest = AvatarMotion.imageDp(AvatarMotion.prominence(0f, stride))
        val right = stride * 0.5f
        val previousMid = AvatarMotion.imageDp(AvatarMotion.prominence(-stride + right, stride))
        val currentMid = AvatarMotion.imageDp(AvatarMotion.prominence(right, stride))
        assertTrue(previousMid > previousRest)
        assertTrue(currentMid < currentRest)
        assertTrue(AvatarMotion.alpha(AvatarMotion.prominence(-stride + right, stride)) > AvatarMotion.ALPHA_SIDE)
        assertTrue(AvatarMotion.alpha(AvatarMotion.prominence(right, stride)) < AvatarMotion.ALPHA_SELECTED)

        val left = -right
        val nextRest = AvatarMotion.imageDp(AvatarMotion.prominence(stride, stride))
        val nextMid = AvatarMotion.imageDp(AvatarMotion.prominence(stride + left, stride))
        val currentLeft = AvatarMotion.imageDp(AvatarMotion.prominence(left, stride))
        assertTrue(nextMid > nextRest)
        assertTrue(currentLeft < currentRest)

        assertEquals(1, AvatarMotion.settleIndex(1, 10, stride / 2f, stride))
        assertEquals(1, AvatarMotion.settleIndex(1, 10, -stride / 2f, stride))
        assertEquals(0, AvatarMotion.settleIndex(1, 10, stride / 2f + 0.01f, stride))
        assertEquals(2, AvatarMotion.settleIndex(1, 10, -(stride / 2f + 0.01f), stride))
        assertEquals(0, AvatarMotion.settleIndex(0, 10, stride, stride))
        assertEquals(9, AvatarMotion.settleIndex(9, 10, -stride, stride))
        assertEquals(0f, AvatarMotion.clampDrag(0, 10, stride, stride), 0f)
        assertEquals(-stride, AvatarMotion.clampDrag(0, 10, -stride * 2, stride), 0f)
        assertEquals(stride, AvatarMotion.clampDrag(9, 10, stride * 2, stride), 0f)
        assertEquals(0f, AvatarMotion.clampDrag(9, 10, -stride, stride), 0f)

        assertEquals(
            listOf(FlowLogic.PERMISSION_READ_CONTACTS),
            FlowLogic.runtimePermissions(contacts = true, notices = false, sdkInt = 33),
        )
        assertEquals(
            listOf(FlowLogic.PERMISSION_POST_NOTIFICATIONS),
            FlowLogic.runtimePermissions(contacts = false, notices = true, sdkInt = 33),
        )
        assertEquals(
            listOf(FlowLogic.PERMISSION_READ_CONTACTS, FlowLogic.PERMISSION_POST_NOTIFICATIONS),
            FlowLogic.runtimePermissions(contacts = true, notices = true, sdkInt = 34),
        )
        assertEquals(
            listOf(FlowLogic.PERMISSION_READ_CONTACTS),
            FlowLogic.runtimePermissions(contacts = true, notices = true, sdkInt = 32),
        )
        assertEquals(emptyList<String>(), FlowLogic.runtimePermissions(contacts = false, notices = true, sdkInt = 28))
        assertEquals(emptyList<String>(), FlowLogic.runtimePermissions(contacts = false, notices = false, sdkInt = 37))
        assertEquals(
            listOf(FlowLogic.PERMISSION_ACCESS_COARSE_LOCATION, FlowLogic.PERMISSION_ACCESS_FINE_LOCATION),
            FlowLogic.locationPermissions(),
        )

        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val nick = activity.substringAfter("private fun NicknameScreen(").substringBefore("private fun AvatarScreen(")
        assertTrue(nick.contains("LineField(nickname, onNickname, \"\")"))
        assertFalse(nick.contains("小辉"))
        val swiper = activity.substringAfter("private fun ZooSwiper(").substringBefore("private suspend fun animateSettle(")
        assertTrue(swiper.contains("AvatarMotion.settleIndex"))
        assertTrue(swiper.contains("AvatarMotion.clampDrag"))
        assertTrue(swiper.contains("AvatarMotion.prominence"))
        assertTrue(swiper.contains("offsetPx = total"))
        val face = activity.substringAfter("private fun ZooFace(").substringBefore("private fun zooDrawable(")
        assertTrue(face.contains("AvatarMotion.imageDp"))
        assertTrue(face.contains("AvatarMotion.alpha"))
        val contacts = activity.substringAfter("private fun PermissionContactsScreen(").substringBefore("private fun PermissionLine(")
        assertTrue(contacts.contains("开启授权"))
        assertTrue(contacts.contains("ActivityResultContracts.RequestPermission()"))
        assertTrue(contacts.contains("FlowLogic.runtimePermissions"))
        assertTrue(contacts.contains("BackOnlyTopBar"))
        assertFalse(contacts.contains("PrimaryButton(\"继续\")"))
        val location = activity.substringAfter("private fun PermissionLocationScreen(").substringBefore("private fun DrawScope.drawDropZoneDash()")
        assertTrue(location.contains("开启定位"))
        assertTrue(location.contains("FlowLogic.LOCATION_CAPTION_SP"))
        assertTrue(location.contains("Color.Black"))
        assertTrue(location.contains("TextAlign.Center"))
        assertTrue(location.contains("padding(top = 8.dp)"))
        assertTrue(location.contains("找附近的学校或同学"))
        assertTrue(location.contains("定位只用来找附近的学校或同学"))
        assertFalse(location.contains("查找附近的学校或同学"))
        assertFalse(location.contains("QlutchTone.footer"))
        assertTrue(location.contains("FlowLogic.locationPermissions()"))
        assertTrue(location.contains("RequestMultiplePermissions"))
        assertFalse(location.contains("PrimaryButton(\"继续\")"))
        val manifest = repoFile("apps/android/app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android.permission.READ_CONTACTS"))
        assertTrue(manifest.contains("android.permission.POST_NOTIFICATIONS"))
        assertTrue(manifest.contains("android.permission.ACCESS_COARSE_LOCATION"))
        assertTrue(manifest.contains("android.permission.ACCESS_FINE_LOCATION"))

        val ios = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        val iosNick = ios.substringAfter("private var nicknameScreen").substringBefore("private var avatarScreen")
        assertTrue(iosNick.contains("TextField(\"\", text: \$nickname)"))
        assertFalse(iosNick.contains("小辉"))
        val iosSwiper = ios.substringAfter("private var zooSwiper").substringBefore("private func settleAvatar(")
        assertTrue(iosSwiper.contains("AvatarMotion.settleIndex"))
        assertTrue(iosSwiper.contains("AvatarMotion.clampDrag"))
        assertTrue(iosSwiper.contains("AvatarMotion.prominence"))
        assertTrue(iosSwiper.contains("offset(x: distance)"))
        val iosContacts = ios.substringAfter("private var contactsScreen").substringBefore("private var permissionCard")
        assertTrue(iosContacts.contains("开启授权"))
        assertTrue(iosContacts.contains("requestChecked"))
        assertFalse(iosContacts.contains("label: \"继续\""))
        val iosAsk = ios.substringAfter("private func requestChecked()").substringBefore("private struct DropZoneDash")
        assertTrue(iosAsk.contains("Task { @MainActor in"))
        assertTrue(iosAsk.contains("contactAccess.request()"))
        assertTrue(iosAsk.contains("requestAuthorization(options:"))
        assertTrue(iosAsk.contains("store.requestAccess(for: .contacts)"))
        val iosLocation = ios.substringAfter("private var locationScreen").substringBefore("private var pack:")
        assertTrue(iosLocation.contains("开启定位"))
        assertTrue(iosLocation.contains("FlowLogic.locationCaptionSize"))
        assertTrue(iosLocation.contains("Color.black"))
        assertTrue(iosLocation.contains("multilineTextAlignment(.center)"))
        assertTrue(iosLocation.contains("padding(.top, 8)"))
        assertTrue(iosLocation.contains("找附近的学校或同学"))
        assertTrue(iosLocation.contains("定位只用来找附近的学校或同学"))
        assertFalse(iosLocation.contains("查找附近的学校或同学"))
        assertFalse(iosLocation.contains("QlutchTone.footer"))
        assertTrue(iosLocation.contains("location.ask"))
        assertTrue(ios.contains("requestWhenInUseAuthorization()"))
        val iosLogic = repoFile("apps/ios/Qlutch/Flow/FlowLogic.swift").readText()
        assertTrue(iosLogic.contains("static let locationCaptionSize: CGFloat = 16"))
        assertTrue(iosLogic.contains("static let imageSelected: CGFloat = 168"))
        assertTrue(iosLogic.contains("static let imageSide: CGFloat = 104"))
        assertTrue(iosLogic.contains("static let alphaSide: CGFloat = 0.4"))
        assertTrue(iosLogic.contains("static func settleIndex"))
        assertTrue(iosLogic.contains("drag > half"))
        assertTrue(iosLogic.contains("drag < -half"))
        val plist = repoFile("apps/ios/Info.plist").readText()
        val plistE1 = repoFile("apps/ios/Info-E1.plist").readText()
        for (text in listOf(plist, plistE1)) {
            assertTrue(text.contains("<key>NSContactsUsageDescription</key>"))
            assertTrue(text.contains("<string>帮你找到也在用的同学</string>"))
            assertTrue(text.contains("<key>NSLocationWhenInUseUsageDescription</key>"))
            assertTrue(text.contains("<string>定位只用来找附近的学校或同学</string>"))
        }
        val lineField = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").readText()
        assertTrue(lineField.contains("placeholder.isNotEmpty()"))
    }

    private fun pngSize(bytes: ByteArray): Pair<Int, Int> {
        assertEquals("PNG", bytes.copyOfRange(1, 4).toString(Charsets.US_ASCII))
        val width = ((bytes[16].toInt() and 0xFF) shl 24) or
            ((bytes[17].toInt() and 0xFF) shl 16) or
            ((bytes[18].toInt() and 0xFF) shl 8) or
            (bytes[19].toInt() and 0xFF)
        val height = ((bytes[20].toInt() and 0xFF) shl 24) or
            ((bytes[21].toInt() and 0xFF) shl 16) or
            ((bytes[22].toInt() and 0xFF) shl 8) or
            (bytes[23].toInt() and 0xFF)
        return width to height
    }

    private fun md5(bytes: ByteArray): String {
        return MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("Missing $relative")
    }

    private fun hasTransparentPixels(bytes: ByteArray): Boolean {
        if (bytes.size < 21) return false
        if (bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII) != "RIFF") return false
        if (bytes.copyOfRange(8, 12).toString(Charsets.US_ASCII) != "WEBP") return false
        if (bytes.copyOfRange(12, 16).toString(Charsets.US_ASCII) != "VP8X") return false
        // VP8X flags: alpha bit is 0x10.
        return (bytes[20].toInt() and 0x10) != 0
    }
}
