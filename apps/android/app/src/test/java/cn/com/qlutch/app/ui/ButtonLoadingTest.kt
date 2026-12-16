package cn.com.qlutch.app.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 注册登录流程按钮 loading 态：公共按钮组件承担文案左侧的 loading 图标（请求发起→响应期间），
 * 四个按钮（注册登录页继续 / 验证页继续 / 验证页没有收到验证码 / 图形验证码弹框确认）全部走公共组件并接线到各自请求状态。
 */
class ButtonLoadingTest {
    @Test
    fun sharedActionButtonDrawsTheSpinnerLeftOfTheLabel() {
        val library = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt").readText()
        val action = library.substringAfter("internal fun ActionButton(").substringBefore("internal enum class ResourceChipKind")
        assertTrue(action.contains("enabled: Boolean = true,\n    loading: Boolean = false,"))
        assertTrue(action.contains("enabled = enabled && !loading"))
        assertTrue(action.contains("if (loading) {"))
        assertTrue(action.contains("LoadingSpinner(color = textColor, size = d(18f), strokeWidth = d(2f))"))
        assertTrue(action.indexOf("LoadingSpinner(") < action.indexOf("Text(label"))

        val spinner = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicSpinner.kt").readText()
        assertTrue(spinner.contains("internal fun LoadingSpinner("))
        assertTrue(spinner.contains("ReduceMotion.isEnabled(context)"))
        assertTrue(spinner.contains("rememberInfiniteTransition"))
        assertTrue(spinner.contains("drawArc("))
        assertTrue(spinner.contains("sweepAngle = 270f"))

        val ios = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        val iosAction = ios.substringAfter("struct ActionButton<Icon: View>: View").substringBefore("enum ResourceChipKind")
        assertTrue(iosAction.contains("var loading = false"))
        assertTrue(iosAction.contains("loading: Bool = false,"))
        assertTrue(iosAction.contains("if enabled && !loading { action() }"))
        assertTrue(iosAction.contains(".disabled(!enabled || loading)"))
        assertTrue(iosAction.contains("if loading {"))
        assertTrue(iosAction.contains("LoadingSpinner(color: textColor, size: 18 * scale, lineWidth: 2 * scale)"))
        assertTrue(iosAction.indexOf("LoadingSpinner(") < iosAction.indexOf("Text(label"))
        val iosEmpty = ios.substringAfter("extension ActionButton where Icon == EmptyView").substringBefore("enum ResourceChipKind")
        assertTrue(iosEmpty.contains("loading: Bool = false"))
        assertTrue(iosEmpty.contains("self.loading = loading"))

        val iosSpinner = repoFile("apps/ios/Qlutch/UI/PublicSpinner.swift").readText()
        assertTrue(iosSpinner.contains("struct LoadingSpinner: View"))
        assertTrue(iosSpinner.contains("accessibilityReduceMotion"))
        assertTrue(iosSpinner.contains("repeatForever(autoreverses: false)"))
        assertTrue(iosSpinner.contains(".trim(from: 0, to: 0.75)"))
    }

    @Test
    fun primaryAndSecondaryButtonsPassLoadingThrough() {
        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").readText()
        val qlutch = ui.substringAfter("internal fun QlutchButton(").substringBefore("internal fun PrimaryButton(")
        assertTrue(qlutch.contains("loading: Boolean = false,"))
        assertTrue(qlutch.contains("enabled = enabled && !loading"))
        assertTrue(qlutch.contains("if (loading) LoadingSpinner(color = Color(labelColor), size = 18.dp, strokeWidth = 2.dp)"))
        val primary = ui.substringAfter("internal fun PrimaryButton(").substringBefore("internal fun SecondaryButton(")
        assertTrue(primary.contains("loading: Boolean = false,"))
        assertTrue(primary.contains("ActionButton(ActionButtonType.Primary, label, onClick, enabled = enabled, loading = loading, scale = scale)"))
        assertTrue(primary.contains("loading = loading,"))
        val secondary = ui.substringAfter("internal fun SecondaryButton(").substringBefore("internal fun TextAction(")
        assertTrue(secondary.contains("loading: Boolean = false"))
        assertTrue(secondary.contains("ActionButton(ActionButtonType.Secondary, label, onClick, enabled = enabled, loading = loading, scale = scale)"))

        val controls = repoFile("apps/ios/Qlutch/UI/Controls.swift").readText()
        val iosPrimary = controls.substringAfter("struct PrimaryButton: View").substringBefore("struct SecondaryButton: View")
        assertTrue(iosPrimary.contains("var loading: Bool = false"))
        assertTrue(iosPrimary.contains("ActionButton(type: .Primary, label: label, enabled: enabled, loading: loading, scale: PublicScale.of(tabContentWidth), action: action)"))
        assertTrue(iosPrimary.contains("if loading { LoadingSpinner(color: QlutchTone.white, size: 18, lineWidth: 2) }"))
        assertTrue(iosPrimary.contains(".disabled(!enabled || loading)"))
        val iosSecondary = controls.substringAfter("struct SecondaryButton: View").substringBefore("struct BackButton: View")
        assertTrue(iosSecondary.contains("var loading: Bool = false"))
        assertTrue(iosSecondary.contains("ActionButton(type: .Secondary, label: label, enabled: enabled, loading: loading, scale: PublicScale.of(tabContentWidth), action: action)"))
    }

    @Test
    fun authAndOtpScreensWireLoadingToTheRequestInFlight() {
        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        assertTrue(activity.contains("var captchaLoading by remember { mutableStateOf(false) }"))
        assertTrue(activity.contains("onLoadingChange = { captchaLoading = it }"))
        assertTrue(activity.contains("PrimaryButton(\"继续\", enabled = FlowLogic.phoneContinueEnabled(phone) && !busy, loading = captchaLoading, onClick = onContinue)"))
        assertTrue(activity.contains("PrimaryButton(\"继续\", enabled = FlowLogic.otpContinueEnabled(code) && !busy, loading = busy, onClick = onContinue)"))
        assertTrue(activity.contains("SecondaryButton(\"没有收到验证码\", enabled = !busy, loading = captchaLoading, onClick = onResend)"))
        val auth = activity.substringAfter("private fun AuthScreen(").substringBefore("private fun TabChip(")
        assertTrue(auth.contains("captchaLoading: Boolean,"))
        val otp = activity.substringAfter("private fun OtpScreen(").substringBefore("private fun NoAccountScreen(")
        assertTrue(otp.contains("captchaLoading: Boolean,"))
        // 验证页「继续」的接口请求就是 verify：busy 由它置位并在回调里复位。
        val routes = activity.substringAfter("when (place.route)").substringBefore("private fun runOnUi")
        assertTrue(routes.contains("val outcome = api.verify(FlowLogic.newIdempotencyKey(), region, phone, mode, code, locale)"))

        val flow = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        assertTrue(flow.contains("@State private var captchaLoading = false"))
        assertTrue(flow.contains("onLoadingChange: { captchaLoading = $0 }"))
        assertTrue(flow.contains("PrimaryButton(label: \"继续\", enabled: FlowLogic.phoneContinueEnabled(phone) && !busy && captcha == nil, loading: captchaLoading)"))
        assertTrue(flow.contains("PrimaryButton(label: \"继续\", enabled: FlowLogic.otpContinueEnabled(code) && !busy, loading: busy, action: verify)"))
        assertTrue(flow.contains("SecondaryButton(label: \"没有收到验证码\", enabled: !busy && captcha == nil, loading: captchaLoading)"))
    }

    @Test
    fun captchaConfirmReusesTheSharedActionButtonWithLoading() {
        val captcha = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/CaptchaSheet.kt").readText()
        assertTrue(captcha.contains("onLoadingChange: (Boolean) -> Unit = {}"))
        assertTrue(captcha.contains("LaunchedEffect(loading) { loadingChange.value(loading) }"))
        assertTrue(captcha.contains("onDispose { loadingChange.value(false) }"))
        val confirm = captcha.substringAfter("Spacer(Modifier.height(16.dp))\n        ActionButton(").substringBefore("LaunchedEffect(Unit)")
        assertTrue(confirm.contains("ActionButtonType.Primary"))
        assertTrue(confirm.contains("\"确认\""))
        assertTrue(confirm.contains("enabled = !busy && !loading"))
        assertTrue(confirm.contains("loading = busy"))
        assertTrue(confirm.contains("widthPx = 350f"))
        assertTrue(confirm.contains("heightPx = 50f"))
        assertTrue(confirm.contains("val outcome = api.send("))
        assertTrue(confirm.contains("return@ActionButton"))
        assertFalse(captcha.contains("QlutchTone.slate else QlutchTone.ink"))
        assertFalse(captcha.contains("return@clickable"))

        val ios = repoFile("apps/ios/Qlutch/Flow/CaptchaSheet.swift").readText()
        assertTrue(ios.contains("var onLoadingChange: (Bool) -> Void = { _ in }"))
        assertTrue(ios.contains("ActionButton(\n                    type: .Primary,\n                    label: \"确认\",\n                    enabled: !busy && !loading,\n                    loading: busy,"))
        assertTrue(ios.contains("widthPx: 350,"))
        assertTrue(ios.contains("heightPx: 50,"))
        assertTrue(ios.contains("action: confirm"))
        assertTrue(ios.contains(".onChange(of: loading) { _, now in onLoadingChange(now) }"))
        assertTrue(ios.contains(".onDisappear { onLoadingChange(false) }"))
        assertFalse(ios.contains("background(busy || loading ? QlutchTone.slate : QlutchTone.ink)"))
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
