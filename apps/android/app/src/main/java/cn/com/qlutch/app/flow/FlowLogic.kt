package cn.com.qlutch.app.flow

import java.util.UUID
import kotlin.math.roundToInt

/**
 * Navigation and copy for the new-user flow. Option keys are the Bridge frame
 * labels. H3 (`NEED_ONBOARDING` / `NEED_FIRST_PACK` / `READY_HOME`) is only the
 * routing hypothesis already implemented by the identity service.
 */
internal object FlowLogic {
    /** Length of one pass of the reading GIF. Looping uses this; it does not open home. */
    const val READING_LOOP_MILLIS = 2_000L

    const val JOB_ACCEPTED = "accepted"
    const val JOB_RUNNING = "running"
    const val JOB_MAP_READY = "map_ready"
    const val JOB_FAILED_RETRYABLE = "failed_retryable"
    const val JOB_FAILED_TERMINAL = "failed_terminal"

    /**
     * How often the wait page reads GET /v1/knowledge/jobs/{id}.
     * A4-O2 is still open, so this is an implementation default, not a locked product interval.
     */
    const val JOB_POLL_INTERVAL_MILLIS = 3_000L
    const val PROGRESS_TRACK_DP = 318
    /** Nav / Progress 8. Nickname is 1, the local avatar page is 2, then the six questions. */
    const val PROFILE_STEPS = 8
    const val ZOO_FACE_COUNT = 10
    /** Bridge wait meter is 248 wide with a 99-wide hold. It is not a countdown. */
    const val WAIT_TRACK_DP = 248
    const val WAIT_METER_HOLD_DP = 99

    const val REGION_MAINLAND = "+86"
    const val REGION_HONG_KONG = "+852"
    const val LOCALE_HANS = "zh-Hans"
    const val LOCALE_HANT = "zh-Hant"

    const val PURPOSE_REGISTER = "register"
    const val PURPOSE_LOGIN = "login"

    const val NEXT_ONBOARDING = "NEED_ONBOARDING"
    const val NEXT_FIRST_PACK = "NEED_FIRST_PACK"
    const val NEXT_HOME = "READY_HOME"

    const val TOAST_CLOSED = "功能尚未开放"
    const val WAIT_TITLE = "正在挖掘知识点"
    const val WAIT_CAPTION = "生成知识地图需要一点时间，完成后才会进入首页"
    const val WAIT_FOOTNOTE = "请先在这一页等完，不能提前进入首页"
    const val WAIT_FAIL_TITLE = "挖掘没有完成"
    const val WAIT_FAIL_RETRYABLE = "地图暂时没有生成，可以用同一份材料再试一次"
    const val WAIT_FAIL_TERMINAL = "这份材料已经无法读取，请重新上传"

    val regions = listOf(
        RegionChoice("中国大陆", REGION_MAINLAND),
        RegionChoice("香港", REGION_HONG_KONG),
    )

    val languages = listOf(
        LanguageChoice("简体中文", LOCALE_HANS),
        LanguageChoice("繁体中文", LOCALE_HANT),
    )

    val questions = listOf(
        QuestionStep(
            stepId = "nickname",
            index = 1,
            title = "先给自己起个昵称",
            choices = emptyList(),
            finishLabel = null,
        ),
        QuestionStep(
            stepId = "age",
            index = 2,
            title = "你多大啦？",
            choices = listOf("18 岁以下", "18–25 岁", "26–35 岁", "35 岁以上"),
            finishLabel = null,
        ),
        QuestionStep(
            stepId = "study_or_work",
            index = 3,
            title = "现在是学生还是在职？",
            choices = listOf("在校学生", "在职备考", "自由职业", "待业备考"),
            finishLabel = null,
        ),
        QuestionStep(
            stepId = "identity",
            index = 4,
            title = "你的身份是？",
            choices = listOf("本科生", "研究生", "上班族", "其他"),
            finishLabel = null,
        ),
        QuestionStep(
            stepId = "how_to_address",
            index = 5,
            title = "怎么称呼你？",
            choices = listOf("叫我同学", "叫我老师", "直接开始吧", "随便"),
            finishLabel = null,
        ),
        QuestionStep(
            stepId = "exam_track",
            index = 6,
            title = "备考方向是？",
            choices = listOf("自考专升本", "考研", "公考", "职业资格"),
            finishLabel = null,
        ),
        QuestionStep(
            stepId = "daily_time",
            index = 7,
            title = "每天能投入多久？",
            choices = listOf("15 分钟", "30 分钟", "1 小时", "越多越好"),
            finishLabel = "建档完成，上传第一份材料",
        ),
    )

    fun question(index: Int): QuestionStep = questions.first { it.index == index }

    /** On-screen name for one zoo face. The written answer is avatarSlug of this label. */
    fun zooFaceLabel(index: Int): String = avatarChoices[index.coerceIn(0, avatarChoices.lastIndex)].label

    /** Continue stays off until the person swipes or taps. There is no stored default face. */
    fun avatarContinueEnabled(chosen: Boolean): Boolean = chosen

    /** Nickname stays 1/8. Avatar occupies 2/8, so each later question moves one step right. */
    fun profileProgress(questionIndex: Int): Int {
        return if (questionIndex <= 1) 1 else (questionIndex + 1).coerceAtMost(PROFILE_STEPS)
    }

    fun answerKey(label: String): String = label

    fun newIdempotencyKey(): String = UUID.randomUUID().toString()

    fun phoneDigits(raw: String): String = raw.filter { it in '0'..'9' }

    fun formatPhone(region: String, digits: String): String {
        val body = phoneDigits(digits)
        if (region == REGION_MAINLAND) {
            return formatMainlandPhone(body)
        }
        return body.chunked(4).joinToString(" ")
    }

    /** +86 stays 3-4-4 for the whole entry. */
    private fun formatMainlandPhone(digits: String): String {
        if (digits.length <= 3) return digits
        if (digits.length <= 7) return digits.substring(0, 3) + " " + digits.substring(3)
        return digits.substring(0, 3) + " " + digits.substring(3, 7) + " " + digits.substring(7)
    }

    fun digitsBeforeCursor(text: String, cursor: Int): Int {
        val end = cursor.coerceIn(0, text.length)
        var count = 0
        for (index in 0 until end) {
            if (text[index] in '0'..'9') count += 1
        }
        return count
    }

    /** Offset in [formatted] sitting just after [digitCount] digits. The full count lands after the last digit. */
    fun phoneCursor(formatted: String, digitCount: Int): Int {
        if (digitCount <= 0) return 0
        var seen = 0
        for (index in formatted.indices) {
            if (formatted[index] in '0'..'9') {
                seen += 1
                if (seen == digitCount) return index + 1
            }
        }
        return formatted.length
    }

    fun editPhoneField(region: String, proposedText: String, proposedCursor: Int): PhoneFieldEdit {
        val digits = phoneDigits(proposedText)
        val text = formatPhone(region, digits)
        val cursor = phoneCursor(text, digitsBeforeCursor(proposedText, proposedCursor))
        return PhoneFieldEdit(digits, text, cursor)
    }

    /** Caret in [after] after one contiguous insert, delete, or replace of [before]. */
    fun cursorAfterReplacement(before: String, after: String): Int {
        var prefix = 0
        val shared = minOf(before.length, after.length)
        while (prefix < shared && before[prefix] == after[prefix]) prefix += 1
        var suffix = 0
        while (
            suffix < before.length - prefix &&
            suffix < after.length - prefix &&
            before[before.length - 1 - suffix] == after[after.length - 1 - suffix]
        ) {
            suffix += 1
        }
        return after.length - suffix
    }

    fun otpContinueEnabled(code: String): Boolean = code.length == 6 && code.all { it in '0'..'9' }

    fun phoneContinueEnabled(digits: String): Boolean = digits.isNotEmpty() && digits.length <= 32

    fun nicknameContinueEnabled(nickname: String): Boolean {
        val trimmed = nickname.trim()
        return trimmed.isNotEmpty() && trimmed.codePointCount(0, trimmed.length) <= 32
    }

    fun notesContinueEnabled(notes: String): Boolean = notes.trim().isNotEmpty()

    fun progressFillDp(stepIndex: Int, trackDp: Int = PROGRESS_TRACK_DP): Int {
        val clamped = stepIndex.coerceIn(0, PROFILE_STEPS)
        return (trackDp * clamped / PROFILE_STEPS.toFloat()).roundToInt()
    }

    /** Home opens only when the job status is map_ready. Elapsed time is not that signal. */
    fun waitReleasesHome(status: String): Boolean = status == JOB_MAP_READY

    /** Retry is a new import of the same material, and only for a retryable failure. */
    fun waitAllowsRetry(status: String, retryable: Boolean): Boolean {
        return status == JOB_FAILED_RETRYABLE && retryable
    }

    fun waitFailed(status: String): Boolean {
        return status == JOB_FAILED_RETRYABLE || status == JOB_FAILED_TERMINAL
    }

    fun isRawJobStatus(value: String): Boolean {
        return value == JOB_ACCEPTED ||
            value == JOB_RUNNING ||
            value == JOB_MAP_READY ||
            value == JOB_FAILED_RETRYABLE ||
            value == JOB_FAILED_TERMINAL
    }

    /** Paste, upload, and the other source pages must not render a job status enum. */
    fun sourcePageError(raw: String): String = if (isRawJobStatus(raw.trim())) "" else raw

    /**
     * Sentence shown on the wait page after a failed job.
     * Uses failure_message when the job has one. Never the status enum.
     */
    fun waitFailureMessage(status: String, failureMessage: String?): String {
        val message = failureMessage?.trim().orEmpty()
        if (message.isNotEmpty() && !isRawJobStatus(message)) return message
        return when (status) {
            JOB_FAILED_RETRYABLE -> WAIT_FAIL_RETRYABLE
            JOB_FAILED_TERMINAL -> WAIT_FAIL_TERMINAL
            else -> ""
        }
    }

    fun waitMeterFraction(): Float = WAIT_METER_HOLD_DP.toFloat() / WAIT_TRACK_DP.toFloat()

    /** Frame inside the looping 2s reading clip. The index wraps; it does not finish the wait. */
    fun readingLoopFrame(elapsedMillis: Long, frameCount: Int = 50, frameMillis: Long = 40L): Int {
        val count = frameCount.coerceAtLeast(1).toLong()
        val frame = frameMillis.coerceAtLeast(1L)
        return (elapsedMillis.coerceAtLeast(0L) / frame).mod(count).toInt()
    }

    fun placeAfterSession(nextStep: String, permissionsSeen: Boolean): FlowPlace {
        return when (nextStep) {
            NEXT_ONBOARDING -> FlowPlace(FlowRoute.NICKNAME, stepIndex = 1)
            NEXT_FIRST_PACK -> if (permissionsSeen) {
                FlowPlace(FlowRoute.PACK, stepIndex = 7)
            } else {
                FlowPlace(FlowRoute.PERMISSIONS_CONTACTS, stepIndex = 7)
            }
            NEXT_HOME -> FlowPlace(FlowRoute.HOME, stepIndex = 7)
            else -> FlowPlace(FlowRoute.NICKNAME, stepIndex = 1)
        }
    }

    val avatarChoices = listOf(
        AvatarChoice("狮子", "lion"),
        AvatarChoice("老虎", "tiger"),
        AvatarChoice("熊猫", "panda"),
        AvatarChoice("大象", "elephant"),
        AvatarChoice("长颈鹿", "giraffe"),
        AvatarChoice("斑马", "zebra"),
        AvatarChoice("企鹅", "penguin"),
        AvatarChoice("猴子", "monkey"),
        AvatarChoice("河马", "hippo"),
        AvatarChoice("火烈鸟", "flamingo"),
    )

    fun avatarSlug(label: String): String? = avatarChoices.firstOrNull { it.label == label }?.slug

    fun placeForOnboarding(stepId: String?): FlowPlace {
        if (stepId == "avatar") {
            return FlowPlace(FlowRoute.AVATAR, stepIndex = 2)
        }
        val step = questions.firstOrNull { it.stepId == stepId } ?: questions.first()
        return if (step.index == 1) {
            FlowPlace(FlowRoute.NICKNAME, stepIndex = 1)
        } else {
            FlowPlace(FlowRoute.QUESTION, stepIndex = step.index)
        }
    }

    fun filterRegions(query: String): List<RegionChoice> {
        val needle = query.trim()
        if (needle.isEmpty()) return regions
        return regions.filter { choice ->
            choice.name.contains(needle) || choice.code.contains(needle)
        }
    }

    fun filterLanguages(query: String): List<LanguageChoice> {
        val needle = query.trim()
        if (needle.isEmpty()) return languages
        return languages.filter { it.label.contains(needle) }
    }

    fun sentToLine(hint: String?, region: String, digits: String): String {
        val target = if (!hint.isNullOrBlank()) hint else region + " " + formatPhone(region, digits)
        return "验证码已发送至 $target"
    }

    /** Nearby-page caption. Was 13; 16 stays under the 22 page title and matches the subtitle tier. */
    const val LOCATION_CAPTION_SP = 16

    const val PERMISSION_READ_CONTACTS = "android.permission.READ_CONTACTS"
    const val PERMISSION_POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
    const val PERMISSION_ACCESS_COARSE_LOCATION = "android.permission.ACCESS_COARSE_LOCATION"
    const val PERMISSION_ACCESS_FINE_LOCATION = "android.permission.ACCESS_FINE_LOCATION"

    /** POST_NOTIFICATIONS is a runtime permission from API 33. Older releases have no system dialog. */
    const val NOTIFICATION_PERMISSION_SDK = 33

    fun runtimePermissions(contacts: Boolean, notices: Boolean, sdkInt: Int): List<String> {
        val names = ArrayList<String>(2)
        if (contacts) names += PERMISSION_READ_CONTACTS
        if (notices && sdkInt >= NOTIFICATION_PERMISSION_SDK) names += PERMISSION_POST_NOTIFICATIONS
        return names
    }

    fun locationPermissions(): List<String> = listOf(
        PERMISSION_ACCESS_COARSE_LOCATION,
        PERMISSION_ACCESS_FINE_LOCATION,
    )
}

/**
 * Avatar carousel. Resting centers are one stride apart.
 * Positive drag moves the row right (toward the previous face).
 * Release past half a stride settles on that neighbor; otherwise it returns.
 */
internal object AvatarMotion {
    const val IMAGE_SELECTED_DP = 168f
    const val IMAGE_SIDE_DP = 104f
    const val RING_DP = 4f
    const val GAP_DP = 8f
    const val ALPHA_SELECTED = 1f
    const val ALPHA_SIDE = 0.4f
    const val STRIDE_DP = (IMAGE_SELECTED_DP + RING_DP * 2f) / 2f + GAP_DP + IMAGE_SIDE_DP / 2f

    fun prominence(distancePx: Float, stridePx: Float): Float {
        if (stridePx <= 0f) return 0f
        return (1f - kotlin.math.abs(distancePx) / stridePx).coerceIn(0f, 1f)
    }

    fun imageDp(prominence: Float): Float {
        return IMAGE_SIDE_DP + (IMAGE_SELECTED_DP - IMAGE_SIDE_DP) * prominence
    }

    fun ringDp(prominence: Float): Float = RING_DP * prominence

    fun alpha(prominence: Float): Float {
        return ALPHA_SIDE + (ALPHA_SELECTED - ALPHA_SIDE) * prominence
    }

    fun clampDrag(center: Int, count: Int, dragPx: Float, stridePx: Float): Float {
        val min = if (center < count - 1) -stridePx else 0f
        val max = if (center > 0) stridePx else 0f
        return dragPx.coerceIn(min, max)
    }

    fun settleIndex(center: Int, count: Int, dragPx: Float, stridePx: Float): Int {
        if (count <= 0 || stridePx <= 0f) return center.coerceAtLeast(0)
        val half = stridePx / 2f
        val next = when {
            dragPx > half -> center - 1
            dragPx < -half -> center + 1
            else -> center
        }
        return next.coerceIn(0, count - 1)
    }
}

internal data class PhoneFieldEdit(
    val digits: String,
    val text: String,
    val cursor: Int,
)

internal data class RegionChoice(val name: String, val code: String)

internal data class LanguageChoice(val label: String, val locale: String)

internal data class AvatarChoice(val label: String, val slug: String)

internal data class QuestionStep(
    val stepId: String,
    val index: Int,
    val title: String,
    val choices: List<String>,
    val finishLabel: String?,
)

internal enum class FlowRoute {
    AUTH,
    OTP,
    NO_ACCOUNT,
    NICKNAME,
    AVATAR,
    QUESTION,
    PERMISSIONS_CONTACTS,
    PERMISSIONS_LOCATION,
    PACK,
    MORE,
    PASTE,
    WAIT,
    HOME,
}

internal data class FlowPlace(
    val route: FlowRoute,
    val stepIndex: Int = 1,
    val waitSource: FlowRoute = FlowRoute.PACK,
)
