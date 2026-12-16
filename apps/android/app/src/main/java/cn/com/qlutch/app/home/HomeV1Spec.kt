package cn.com.qlutch.app.home

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import cn.com.qlutch.app.ui.publicContentScale

/**
 * Home v1 frame 859:2 is 390 wide. One scale for the page:
 * min(contentWidth, 430) / 390. Callers pass that scale through; this file
 * does not read the screen a second time.
 *
 * The compare bar is not part of the frame, so none of these numbers include it.
 */
internal object HomeV1Spec {
    const val WIDTH = 390f
    const val STATUS = 54.5f
    const val FAB_TOP_IN_FRAME = 1103.4f
    const val FAB_SIZE = 63.76f
    const val FAB_LEFT = 302f

    const val PAD = 16.1f
    const val LEARN_GAP = 8.05f
    const val LEARN_CIRCLE = 40f
    const val QUICK_HEIGHT = 42f
    const val QUICK_ICON = 18f
    const val PLUS_ICON = 20f

    const val CONTINUE_CARD_W = 291.3f
    const val CONTINUE_CARD_H = 82.6f
    const val CONTINUE_ROW_H = 102f
    const val CONTINUE_GAP = 8.7f
    /** 接着学卡左侧立体进度环的绘制盒（faceted 环占盒 ~0.859 → 渲染外径 ≈50）。 */
    const val CONTINUE_RING = 58f

    const val HOT_CARD_W = 289.4f
    const val HOT_CARD_H = 110.5f
    const val HOT_ROW_H = 128f
    const val HOT_GAP = 8f

    const val RECENT_CARD_W = 291.6f
    const val RECENT_CARD_H = 92.6f
    const val RECENT_ROW_H = 111f
    const val RECENT_GAP = 8f

    const val CHALLENGE_W = 292f
    const val CHALLENGE_H = 139f
    const val CHALLENGE_ROW_H = 138.7f
    /** 好友挑战横滑行：主动挑战卡 292×161（附件实测），卡间距 8.4，行高 161。 */
    const val CHALLENGE_SLIDE_ROW_H = 161f
    const val CHALLENGE_SLIDE_GAP = 8.4f
    /** 邀请卡在首页横滑行里的高度与底部内边距（参考图：与主动挑战卡同高 161，按钮底距卡底 16）。 */
    const val CHALLENGE_INVITE_H = CHALLENGE_SLIDE_ROW_H
    const val CHALLENGE_INVITE_BOTTOM = 16f
    /**
     * 好友挑战横滑行的阴影出血：两张卡用公共 bridgeCardShadow（blur 15 + 下移 4；blur 3 spread 1），
     * 阴影画在卡外（上方约 11、下方约 19、左右约 15）。行高若等于卡高 161，上下阴影会被横滑行的裁剪硬切
     * （参考图实测阴影上约 10、下约 17）→ 行内上下各留出血，行高 = 161 + 26 = 187。
     */
    const val CHALLENGE_SHADOW_BLEED_TOP = 10f
    const val CHALLENGE_SHADOW_BLEED_BOTTOM = 16f
    /** 行外与「好友挑战」标题 / 下一节标题的可见间距仍为 20：相邻 Gap 扣掉出血（20-10=10、20-16=4）。 */
    const val CHALLENGE_SLIDE_TOP_GAP = 20f - CHALLENGE_SHADOW_BLEED_TOP
    const val CHALLENGE_SLIDE_BOTTOM_GAP = 20f - CHALLENGE_SHADOW_BLEED_BOTTOM
    const val CHALLENGE_PAD_TOP = 24.42f
    const val BADGE_H = 20.12f
    const val BADGE_W = 65f
    const val AVATAR = 50.1f
    const val PROGRESS_H = 3.7f
    const val PROGRESS_FILL = 62.21f

    const val SCHOOL = "英皇书院"
    const val SCHOOL_SUB = "看看你排第几"
    const val SCHOOL_COUNT = "854"
    const val SCHOOL_UNIT = "位同学"

    const val HOT_CLIPPED_TITLE = "All pa"
    const val HOT_CLIPPED_META = "1,090 张"
    const val COIN_PLACEHOLDER = "796"
    const val STREAK_PLACEHOLDER = "0"
    const val LIVE_LABEL = "直播"
    const val LIVE_TITLE = "玩 Qlutch Live"
    const val LIVE_PLAYERS = "10,880,155 位玩家"
    const val LIVE_GAP = 41f
    const val LIVE_SEARCH_GAP = 23f
    const val OVERFLOW_SLOT = 16f
    const val DECK_PLUS = 17f

    /** 接着学、我的卡组、最近聊天 are the only personal modules. */
    fun personalEmpty(continues: Int, packs: Int, talks: Int): Boolean =
        continues == 0 && packs == 0 && talks == 0

    /** Badge bottom to avatar top, locked by the card's top padding. */
    const val BADGE_TO_AVATAR = CHALLENGE_PAD_TOP - BADGE_H

    /** FAB y inside the scroll column, which starts under the system status bar. */
    const val FAB_TOP_IN_CONTENT = FAB_TOP_IN_FRAME - STATUS

    fun scale(contentWidth: Float): Float = publicContentScale(contentWidth)

    /** Design width of the learn field after the locked 40 circle and the row insets. */
    fun learnCapsuleWidth(): Float = WIDTH - PAD * 2f - LEARN_CIRCLE - LEARN_GAP

    /** Equal design width of 文件 / 照片 / 更多. */
    fun quickWidth(): Float = (WIDTH - PAD * 2f - LEARN_GAP * 2f) / 3f

    /** How much of the next equal-width card the resting row still shows. */
    fun visibleRemainder(rowWidth: Float, insetStart: Float, cardWidth: Float, gap: Float): Float =
        rowWidth - insetStart - cardWidth - gap
}

internal object HomeV1Art {
    const val coin = "cbd2034f4718fbd4326aa1ee4db4ce233e27c4b1"
    const val flame = "da15ffe422e5587ee353d5d12b8529eaec0f18ad"
    const val joystick = "3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a"
    const val cover = "d9664dfee83cc57631fbb0ce0d130ec20f6b217b"
    const val squirrel = "f10a009e021f6567ad7beb7946a135882c8284cf"
    const val school = "e9779181e16d5720f4bf3aecffe5de2097cb449a"
    const val hotFace = "5c407ad6ea86da78b7af47796e9395bd4a9e494b"
    const val hotFace2 = "03d14870e98db76f6bcd5c5210e19df6524cd6dc"
    const val chat = "5f2a00d9bd73c939d33a10c13c94a9c3666f85bb"
    const val globe = "f6f91de673eb5000e175a8e396cb378e56f51db6"
    const val fab = "9686df0e410545ea290500bd442ccc0eaf04e18a"
}

/** Badge path from svgs/1dz6j2n.svg, node 877:7. */
internal const val HOME_V1_BADGE_PATH =
    "M14.55 0C6.51 0 0 2.77 0 6.19C0 13.88 6.51 20.12 14.55 20.12H50.5" +
        "C54.3456 20.12 58.0338 18.5923 60.753 15.873C63.4723 13.1538 65 9.46564 65 5.62V0H14.55Z"

internal fun v1DesignPath(spec: String, sx: Float, sy: Float, evenOdd: Boolean = false): Path {
    val path = Path()
    if (evenOdd) path.fillType = PathFillType.EvenOdd
    val tokens = v1PathTokens(spec)
    var index = 0
    var cx = 0f
    var cy = 0f
    var startX = 0f
    var startY = 0f
    fun number(): Float = tokens[index++].toFloat()
    while (index < tokens.size) {
        when (tokens[index++]) {
            "M" -> {
                cx = number() * sx
                cy = number() * sy
                startX = cx
                startY = cy
                path.moveTo(cx, cy)
            }
            "L" -> {
                cx = number() * sx
                cy = number() * sy
                path.lineTo(cx, cy)
            }
            "H" -> {
                cx = number() * sx
                path.lineTo(cx, cy)
            }
            "V" -> {
                cy = number() * sy
                path.lineTo(cx, cy)
            }
            "C" -> {
                val x1 = number() * sx
                val y1 = number() * sy
                val x2 = number() * sx
                val y2 = number() * sy
                val x = number() * sx
                val y = number() * sy
                path.cubicTo(x1, y1, x2, y2, x, y)
                cx = x
                cy = y
            }
            "Z" -> {
                path.close()
                cx = startX
                cy = startY
            }
        }
    }
    return path
}

internal fun v1PathTokens(spec: String): List<String> {
    val out = ArrayList<String>()
    val number = StringBuilder()
    fun flush() {
        if (number.isNotEmpty()) {
            out.add(number.toString())
            number.setLength(0)
        }
    }
    for (ch in spec) {
        when {
            ch == ' ' || ch == ',' || ch == '\n' -> flush()
            ch in "MLHVZCQ" -> {
                flush()
                out.add(ch.toString())
            }
            ch == '-' -> {
                if (number.isEmpty()) number.append(ch) else {
                    flush()
                    number.append(ch)
                }
            }
            else -> number.append(ch)
        }
    }
    flush()
    return out
}
