package dev.qlutch.app.shell

import dev.qlutch.app.ApiConfig
import dev.qlutch.contract.QlutchClient

/**
 * The only network calls for Live and Me. Three existing reads.
 * Coins come from wallet.coins. A failed home read leaves coins null.
 */
internal fun loadShellAccount(accessToken: String): ShellAccount {
    if (accessToken.isEmpty()) return ShellAccount.empty()
    val client = QlutchClient(ApiConfig.BASE_URL)
    val home = readHome(client, accessToken)
    val filled = readOnboarding(client, accessToken)
    val identity = readIdentity(client, accessToken)
    return ShellAccount(
        coins = home.first,
        userId = home.second,
        nickname = filled.nickname,
        avatarSlug = filled.avatarSlug,
        age = filled.age,
        locale = identity.first,
        regionCode = identity.second,
    )
}

private fun readHome(client: QlutchClient, token: String): Pair<Long?, String> {
    return try {
        val response = client.getHome(bearer = token)
        if (response.statusCode != 200) return null to ""
        response.body.wallet.coins to response.body.account.user_id
    } catch (_: Exception) {
        null to ""
    }
}

private fun readOnboarding(client: QlutchClient, token: String): ProfileFill {
    return try {
        val response = client.getIdentityOnboarding(bearer = token)
        if (response.statusCode != 200) return ProfileFill("", null, "")
        val steps = response.body.steps.map { step ->
            StepFill(step.step_id, step.status, step.answer)
        }
        MeHomeRules.profile(response.body.nickname, steps)
    } catch (_: Exception) {
        ProfileFill("", null, "")
    }
}

private fun readIdentity(client: QlutchClient, token: String): Pair<String, String> {
    return try {
        val response = client.getIdentityProfile(bearer = token)
        if (response.statusCode != 200) return "" to ""
        MeHomeRules.keptLocale(response.body.locale) to MeHomeRules.keptRegion(response.body.region_code)
    } catch (_: Exception) {
        "" to ""
    }
}
