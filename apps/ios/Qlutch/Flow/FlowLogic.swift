import Foundation

struct PhoneFieldEdit: Equatable {
    let digits: String
    let text: String
    let cursor: Int
}

indirect enum FlowRoute: Equatable {
    case auth
    case otp
    case noAccount
    case nickname
    case avatar
    case question(Int)
    case permissionsContacts
    case permissionsLocation
    case pack
    case more
    case paste
    case wait(FlowRoute)
    case home
}

struct RegionChoice: Equatable {
    let name: String
    let code: String
}

struct LanguageChoice: Equatable {
    let label: String
    let locale: String
}

struct AvatarChoice: Equatable {
    let label: String
    let slug: String
}

struct QuestionStep: Equatable {
    let stepId: String
    let index: Int
    let title: String
    let choices: [String]
    let finishLabel: String?
}

enum FlowLogic {
    /// One pass of the reading GIF. The clip loops; this is not a release gate.
    static let readingLoopMillis: Double = 2_000
    static let jobAccepted = "accepted"
    static let jobRunning = "running"
    static let jobMapReady = "map_ready"
    static let jobFailedRetryable = "failed_retryable"
    static let jobFailedTerminal = "failed_terminal"
    /// A4-O2 is still open. This poll interval is an implementation default, not a locked product number.
    static let jobPollIntervalMillis: Double = 3_000
    /// Bridge wait meter holds at 99 of 248. It does not fill to the end on a timer.
    static let waitMeterHold: Double = 99
    static let waitMeterTrack: Double = 248
    /// Nav / Progress 8. Nickname is 1, the local avatar page is 2, then the six questions.
    static let profileSteps = 8
    static let zooFaceCount = 10
    static let regionMainland = "+86"
    static let regionHongKong = "+852"
    static let localeHans = "zh-Hans"
    static let localeHant = "zh-Hant"
    static let purposeRegister = "register"
    static let purposeLogin = "login"
    static let nextOnboarding = "NEED_ONBOARDING"
    static let nextFirstPack = "NEED_FIRST_PACK"
    static let nextHome = "READY_HOME"
    static let toastClosed = "功能尚未开放"
    static let waitTitle = "正在挖掘知识点"
    static let waitCaption = "生成知识地图需要一点时间，完成后才会进入首页"
    static let waitFootnote = "请先在这一页等完，不能提前进入首页"
    static let waitFailTitle = "挖掘没有完成"
    static let waitFailRetryable = "地图暂时没有生成，可以用同一份材料再试一次"
    static let waitFailTerminal = "这份材料已经无法读取，请重新上传"

    static let regions = [
        RegionChoice(name: "中国大陆", code: regionMainland),
        RegionChoice(name: "香港", code: regionHongKong),
    ]
    static let languages = [
        LanguageChoice(label: "简体中文", locale: localeHans),
        LanguageChoice(label: "繁体中文", locale: localeHant),
    ]
    static let questions: [QuestionStep] = [
        QuestionStep(stepId: "nickname", index: 1, title: "先给自己起个昵称", choices: [], finishLabel: nil),
        QuestionStep(stepId: "age", index: 2, title: "你多大啦？", choices: ["18 岁以下", "18–25 岁", "26–35 岁", "35 岁以上"], finishLabel: nil),
        QuestionStep(stepId: "study_or_work", index: 3, title: "现在是学生还是在职？", choices: ["在校学生", "在职备考", "自由职业", "待业备考"], finishLabel: nil),
        QuestionStep(stepId: "identity", index: 4, title: "你的身份是？", choices: ["本科生", "研究生", "上班族", "其他"], finishLabel: nil),
        QuestionStep(stepId: "how_to_address", index: 5, title: "怎么称呼你？", choices: ["叫我同学", "叫我老师", "直接开始吧", "随便"], finishLabel: nil),
        QuestionStep(stepId: "exam_track", index: 6, title: "备考方向是？", choices: ["自考专升本", "考研", "公考", "职业资格"], finishLabel: nil),
        QuestionStep(stepId: "daily_time", index: 7, title: "每天能投入多久？", choices: ["15 分钟", "30 分钟", "1 小时", "越多越好"], finishLabel: "建档完成，上传第一份材料"),
    ]

    static func question(_ index: Int) -> QuestionStep {
        questions.first { $0.index == index } ?? questions[0]
    }

    /// On-screen name for one zoo face. The written answer is avatarSlug of this label.
    static func zooFaceLabel(_ index: Int) -> String {
        let safe = min(max(index, 0), avatarChoices.count - 1)
        return avatarChoices[safe].label
    }

    /// Continue stays off until the person swipes or taps. There is no stored default face.
    static func avatarContinueEnabled(_ chosen: Bool) -> Bool { chosen }

    /// Nickname stays 1/8. Avatar occupies 2/8, so each later question moves one step right.
    static func profileProgress(_ questionIndex: Int) -> Int {
        if questionIndex <= 1 { return 1 }
        return min(profileSteps, questionIndex + 1)
    }

    static func newIdempotencyKey() -> String { UUID().uuidString }

    static func phoneDigits(_ raw: String) -> String { raw.filter(\.isNumber) }

    static func formatPhone(region: String, digits: String) -> String {
        let body = phoneDigits(digits)
        if region == regionMainland {
            return formatMainlandPhone(body)
        }
        var parts: [String] = []
        var rest = body
        while !rest.isEmpty {
            parts.append(String(rest.prefix(4)))
            rest = String(rest.dropFirst(4))
        }
        return parts.joined(separator: " ")
    }

    /// +86 stays 3-4-4 for the whole entry, matching the 138 0013 8000 placeholder.
    private static func formatMainlandPhone(_ digits: String) -> String {
        if digits.count <= 3 { return digits }
        let chars = Array(digits)
        if digits.count <= 7 {
            return String(chars[0..<3]) + " " + String(chars[3...])
        }
        return String(chars[0..<3]) + " " + String(chars[3..<7]) + " " + String(chars[7...])
    }

    static func digitsBeforeCursor(_ text: String, _ cursor: Int) -> Int {
        let end = min(max(cursor, 0), text.utf16.count)
        var count = 0
        for (offset, unit) in text.utf16.enumerated() {
            if offset >= end { break }
            if unit >= 48 && unit <= 57 { count += 1 }
        }
        return count
    }

    /// UTF-16 offset in `formatted` just after `digitCount` digits. The full count lands after the last digit.
    static func phoneCursor(_ formatted: String, _ digitCount: Int) -> Int {
        if digitCount <= 0 { return 0 }
        var seen = 0
        for (offset, unit) in formatted.utf16.enumerated() {
            if unit >= 48 && unit <= 57 {
                seen += 1
                if seen == digitCount { return offset + 1 }
            }
        }
        return formatted.utf16.count
    }

    static func editPhoneField(region: String, proposedText: String, proposedCursor: Int) -> PhoneFieldEdit {
        let digits = phoneDigits(proposedText)
        let text = formatPhone(region: region, digits: digits)
        let cursor = phoneCursor(text, digitsBeforeCursor(proposedText, proposedCursor))
        return PhoneFieldEdit(digits: digits, text: text, cursor: cursor)
    }

    /// Caret in `after` after one contiguous insert, delete, or replace of `before`.
    static func cursorAfterReplacement(before: String, after: String) -> Int {
        let beforeUnits = Array(before.utf16)
        let afterUnits = Array(after.utf16)
        var prefix = 0
        let shared = min(beforeUnits.count, afterUnits.count)
        while prefix < shared && beforeUnits[prefix] == afterUnits[prefix] { prefix += 1 }
        var suffix = 0
        while suffix < beforeUnits.count - prefix &&
            suffix < afterUnits.count - prefix &&
            beforeUnits[beforeUnits.count - 1 - suffix] == afterUnits[afterUnits.count - 1 - suffix] {
            suffix += 1
        }
        return afterUnits.count - suffix
    }

    static func otpContinueEnabled(_ code: String) -> Bool {
        code.count == 6 && code.allSatisfy(\.isNumber)
    }

    static func phoneContinueEnabled(_ digits: String) -> Bool {
        !digits.isEmpty && digits.count <= 32
    }

    static func nicknameContinueEnabled(_ nickname: String) -> Bool {
        let trimmed = nickname.trimmingCharacters(in: .whitespacesAndNewlines)
        return !trimmed.isEmpty && trimmed.count <= 32
    }

    static func notesContinueEnabled(_ notes: String) -> Bool {
        !notes.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    /// Home opens only when the job status is map_ready. Elapsed time is not that signal.
    static func waitReleasesHome(_ status: String) -> Bool { status == jobMapReady }

    static func waitAllowsRetry(_ status: String, retryable: Bool) -> Bool {
        status == jobFailedRetryable && retryable
    }

    static func waitFailed(_ status: String) -> Bool {
        status == jobFailedRetryable || status == jobFailedTerminal
    }

    static func isRawJobStatus(_ value: String) -> Bool {
        value == jobAccepted || value == jobRunning || value == jobMapReady ||
            value == jobFailedRetryable || value == jobFailedTerminal
    }

    /// Paste, upload, and the other source pages must not render a job status enum.
    static func sourcePageError(_ raw: String) -> String {
        isRawJobStatus(raw.trimmingCharacters(in: .whitespacesAndNewlines)) ? "" : raw
    }

    /// Sentence shown on the wait page after a failed job. Uses failure_message when present. Never the status enum.
    static func waitFailureMessage(_ status: String, failureMessage: String?) -> String {
        let message = failureMessage?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        if !message.isEmpty && !isRawJobStatus(message) { return message }
        if status == jobFailedRetryable { return waitFailRetryable }
        if status == jobFailedTerminal { return waitFailTerminal }
        return ""
    }

    static func waitMeterFraction() -> Double { waitMeterHold / waitMeterTrack }

    static func placeAfterSession(_ nextStep: String, permissionsSeen: Bool) -> FlowRoute {
        switch nextStep {
        case nextOnboarding: return .nickname
        case nextFirstPack: return permissionsSeen ? .pack : .permissionsContacts
        case nextHome: return .home
        default: return .nickname
        }
    }

    static let avatarChoices: [AvatarChoice] = [
        AvatarChoice(label: "狮子", slug: "lion"),
        AvatarChoice(label: "老虎", slug: "tiger"),
        AvatarChoice(label: "熊猫", slug: "panda"),
        AvatarChoice(label: "大象", slug: "elephant"),
        AvatarChoice(label: "长颈鹿", slug: "giraffe"),
        AvatarChoice(label: "斑马", slug: "zebra"),
        AvatarChoice(label: "企鹅", slug: "penguin"),
        AvatarChoice(label: "猴子", slug: "monkey"),
        AvatarChoice(label: "河马", slug: "hippo"),
        AvatarChoice(label: "火烈鸟", slug: "flamingo"),
    ]

    static func avatarSlug(_ label: String) -> String? {
        avatarChoices.first { $0.label == label }?.slug
    }

    static func placeForOnboarding(_ stepId: String?) -> FlowRoute {
        if stepId == "avatar" { return .avatar }
        let step = questions.first { $0.stepId == stepId } ?? questions[0]
        return step.index == 1 ? .nickname : .question(step.index)
    }

    static func filterRegions(_ query: String) -> [RegionChoice] {
        let needle = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if needle.isEmpty { return regions }
        return regions.filter { $0.name.contains(needle) || $0.code.contains(needle) }
    }

    static func filterLanguages(_ query: String) -> [LanguageChoice] {
        let needle = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if needle.isEmpty { return languages }
        return languages.filter { $0.label.contains(needle) }
    }

    static func sentToLine(hint: String?, region: String, digits: String) -> String {
        let target = (hint?.isEmpty == false) ? hint! : region + " " + formatPhone(region: region, digits: digits)
        return "验证码已发送至 \(target)"
    }

    /// Nearby-page caption. Was 13; 16 stays under the 22 page title and matches the subtitle tier.
    static let locationCaptionSize: CGFloat = 16
}

/// Avatar carousel. Resting centers are one stride apart.
/// Positive drag moves the row right (toward the previous face).
/// Release past half a stride settles on that neighbor; otherwise it returns.
enum AvatarMotion {
    static let imageSelected: CGFloat = 168
    static let imageSide: CGFloat = 104
    static let ring: CGFloat = 4
    static let gap: CGFloat = 8
    static let alphaSelected: CGFloat = 1
    static let alphaSide: CGFloat = 0.4
    static var stride: CGFloat {
        (imageSelected + ring * 2) / 2 + gap + imageSide / 2
    }

    static func prominence(distance: CGFloat, stride: CGFloat) -> CGFloat {
        if stride <= 0 { return 0 }
        return min(1, max(0, 1 - abs(distance) / stride))
    }

    static func imageSize(_ prominence: CGFloat) -> CGFloat {
        imageSide + (imageSelected - imageSide) * prominence
    }

    static func ringSize(_ prominence: CGFloat) -> CGFloat { ring * prominence }

    static func alpha(_ prominence: CGFloat) -> CGFloat {
        alphaSide + (alphaSelected - alphaSide) * prominence
    }

    static func clampDrag(center: Int, count: Int, drag: CGFloat, stride: CGFloat) -> CGFloat {
        let minDrag: CGFloat = center < count - 1 ? -stride : 0
        let maxDrag: CGFloat = center > 0 ? stride : 0
        return min(maxDrag, max(minDrag, drag))
    }

    static func settleIndex(center: Int, count: Int, drag: CGFloat, stride: CGFloat) -> Int {
        if count <= 0 || stride <= 0 { return max(center, 0) }
        let half = stride / 2
        let next: Int
        if drag > half {
            next = center - 1
        } else if drag < -half {
            next = center + 1
        } else {
            next = center
        }
        return min(count - 1, max(0, next))
    }
}
