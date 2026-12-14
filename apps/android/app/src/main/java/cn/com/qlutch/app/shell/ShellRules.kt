package cn.com.qlutch.app.shell

import androidx.compose.ui.graphics.Color

/**
 * Decisions for the qh-9 increment. Demo counts and demo names are not account data.
 */
internal object ShellRules {
    val swatches = listOf("#7ED957", "#6C5CE7", "#2F6BFF", "#FF8A3D", "#E255A1", "#20244A")

    /** Drawn stepper starts here. The value is not a coin price and is not the only quantity. */
    const val giftStepperStart = 5

    fun sheetCount(cardCount: Long): String = "$cardCount 张"

    fun canOpenPack(packId: String?): Boolean = !packId.isNullOrEmpty()

    fun permissionCode(label: String): String = if (label == "编辑权限") "edit" else "view"

    fun copyTitle(title: String): String = "「$title」副本"

    fun insufficientCoins(code: String): Boolean = code == "WALLET_INSUFFICIENT_COINS"

    fun peerSubmittable(accountId: String?): Boolean = !accountId.isNullOrBlank()

    fun colorHex(index: Int): String = swatches.getOrElse(index) { swatches[1] }

    fun giftQuantity(current: Int): Int = if (current >= 1) current else 1

    fun clockLabel(updatedAt: String): String {
        val marker = updatedAt.indexOf('T')
        if (marker < 0 || updatedAt.length < marker + 6) return ""
        return updatedAt.substring(marker + 1, marker + 6)
    }

    fun barColor(hex: String): Color = runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(Color(0xFF6C5CE7))
}
