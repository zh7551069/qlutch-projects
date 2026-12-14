package cn.com.qlutch.app.shell

import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.parseApiProblem
import cn.com.qlutch.app.wireRequest
import dev.qlutch.contract.parseHomeSnapshot
import dev.qlutch.contract.parseIdentityProfile
import dev.qlutch.contract.parseOnboardingState

/**
 * The only network calls for Live and Me. Three existing reads.
 * Coins come from wallet.coins. A failed home read leaves coins null.
 * AUTH_EXPIRED keeps the server copy so the shell can return to login.
 */
internal fun loadShellAccount(accessToken: String): ShellAccount {
    if (accessToken.isEmpty()) return ShellAccount.empty()
    val home = readHome(accessToken)
    if (home.auth != null) return ShellAccount.empty().copy(authMessage = home.auth)
    val filled = readOnboarding(accessToken)
    if (filled.auth != null) return ShellAccount.empty().copy(coins = home.coins, userId = home.userId, authMessage = filled.auth)
    val identity = readIdentity(accessToken)
    if (identity.auth != null) {
        return ShellAccount(home.coins, home.userId, filled.value.nickname, filled.value.avatarSlug, filled.value.age, "", "", identity.auth)
    }
    return ShellAccount(
        coins = home.coins,
        userId = home.userId,
        nickname = filled.value.nickname,
        avatarSlug = filled.value.avatarSlug,
        age = filled.value.age,
        locale = identity.locale,
        regionCode = identity.region,
    )
}

private data class HomeRead(val coins: Long?, val userId: String, val auth: String?)

private data class OnboardingRead(val value: ProfileFill, val auth: String?)

private data class IdentityRead(val locale: String, val region: String, val auth: String?)

private fun readHome(token: String): HomeRead {
    val raw = wireRequest(ApiConfig.BASE_URL, "GET", "/v1/home", token) ?: return HomeRead(null, "", null)
    if (raw.status != 200) return HomeRead(null, "", authOf(raw.status, raw.text))
    return runCatching {
        val body = parseHomeSnapshot(raw.text)
        HomeRead(body.wallet.coins, body.account.user_id, null)
    }.getOrDefault(HomeRead(null, "", null))
}

private fun readOnboarding(token: String): OnboardingRead {
    val empty = ProfileFill("", null, "")
    val raw = wireRequest(ApiConfig.BASE_URL, "GET", "/v1/identity/onboarding", token) ?: return OnboardingRead(empty, null)
    if (raw.status != 200) return OnboardingRead(empty, authOf(raw.status, raw.text))
    return runCatching {
        val body = parseOnboardingState(raw.text)
        val steps = body.steps.map { step -> StepFill(step.step_id, step.status, step.answer) }
        OnboardingRead(MeHomeRules.profile(body.nickname, steps), null)
    }.getOrDefault(OnboardingRead(empty, null))
}

private fun readIdentity(token: String): IdentityRead {
    val raw = wireRequest(ApiConfig.BASE_URL, "GET", "/v1/identity/profile", token) ?: return IdentityRead("", "", null)
    if (raw.status != 200) return IdentityRead("", "", authOf(raw.status, raw.text))
    return runCatching {
        val body = parseIdentityProfile(raw.text)
        IdentityRead(MeHomeRules.keptLocale(body.locale), MeHomeRules.keptRegion(body.region_code), null)
    }.getOrDefault(IdentityRead("", "", null))
}

private fun authOf(status: Int, text: String): String? {
    val problem = parseApiProblem(status, text)
    return if (problem.authExpired) problem.displayMessage else null
}
