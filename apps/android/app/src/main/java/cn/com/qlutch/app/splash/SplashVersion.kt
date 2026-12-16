package cn.com.qlutch.app.splash

/**
 * Splash copy of the package version. The visible name is the leading X.Y.Z
 * segment, so a local suffix such as `-http-ip-11` stays off the screen.
 * The number in parentheses is the machine code, not part of the name.
 */
internal fun splashShortVersion(versionName: String): String {
    val match = SHORT_VERSION.find(versionName)
    if (match != null) return match.groupValues[1]
    return versionName.substringBefore('-').substringBefore('+').trim()
}

internal fun splashVersionLabel(versionName: String, versionCode: Long): String {
    return "${splashShortVersion(versionName)} ($versionCode)"
}

/** 12/15 of the slogan, the same step down the other clients use. */
internal const val VERSION_SIZE_OVER_SLOGAN = 12f / 15f

/**
 * Gap under the slogan, as a fraction of the slogan size. 2/15 keeps the
 * line tight to the slogan and still inside the 9:16 frame.
 */
internal const val VERSION_GAP_OVER_SLOGAN = 2f / 15f

internal data class VersionDrawPlacement(
    val slotLeft: Float,
    val slotWidth: Float,
    val fontSizePx: Float,
    val viewTop: Float,
)

/**
 * Version line under [slogan]. Playback time is not an input, so the line
 * appears with the slogan and stays put while the clip plays.
 * If the preferred size would leave the frame, it shrinks; it never grows.
 */
internal fun versionDrawPlacement(
    slogan: SloganDrawPlacement,
    sloganLineHeightPx: Float,
    frameHeight: Float,
    measuredLineHeight: (fontSizePx: Float) -> Float,
): VersionDrawPlacement {
    val preferred = slogan.fontSizePx * VERSION_SIZE_OVER_SLOGAN
    val gap = slogan.fontSizePx * VERSION_GAP_OVER_SLOGAN
    val top = slogan.viewTop + sloganLineHeightPx + gap
    var font = preferred
    if (preferred > 0f && frameHeight > top) {
        val line = measuredLineHeight(preferred)
        val room = frameHeight - top
        if (line > room && line > 0f) {
            font = preferred * room / line
        }
    }
    return VersionDrawPlacement(
        slotLeft = slogan.slotLeft,
        slotWidth = slogan.slotWidth,
        fontSizePx = font,
        viewTop = top,
    )
}

private val SHORT_VERSION = Regex("""(\d+\.\d+\.\d+)""")
