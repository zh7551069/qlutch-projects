import CoreGraphics
import Foundation

enum MeTab: Int, CaseIterable { case activity, data, packs, school }
enum MePlace { case root, notice, edit, settings, contact, account, creator, security, securityBound, shop }
enum MeSheet { case none, avatar, name, age, country, school, grade, language, type, phone, addEmail, editEmail, emailSent, addPassword, changePassword, forgotPassword, delete }
enum TypeSize { case small, normal, large, extra }

struct ProfileFill {
    var nickname: String
    var avatarSlug: String?
    var age: String
}

struct StepFill {
    var stepId: String
    var status: String
    var answer: String?
}

struct DemoPack {
    var title: String
    var cards: String
}

struct SchoolDemo {
    var name: String
    var address: String
    var classmates: String
    var mark: String
}

struct LanguageRow {
    var title: String
    var subtitle: String
    var code: String?
}

struct Favorite {
    var name: String
    var days: String
}

struct Badge {
    var name: String
    var detail: String
}

struct ShellAccount {
    var coins: Int?
    var userId: String
    var nickname: String
    var avatarSlug: String?
    var age: String
    var locale: String
    var regionCode: String
    static let empty = ShellAccount(coins: nil, userId: "", nickname: "", avatarSlug: nil, age: "", locale: "", regionCode: "")
}

/// 我的首页固定顶栏「昵称 ↔ 小头像 + 昵称」交叉淡入淡出（参考附件 4d1edb02）：
/// 页面上滑到大头像顶缘被固定顶栏遮挡（scrollY > 头像顶缘 − 顶栏底缘）开始淡入小头像+昵称，
/// 继续上滑 `fadeRange` 后完全切换；滑回露出头像时反向淡出恢复。
enum MeCompactHeader {
    /// 过渡区间（滚动设计 dp）。
    static let fadeRange: CGFloat = 16
    /// 顶栏底缘 = 顶栏占位高（nickTop 8 + 圆钮 40）。
    static let barBottom: CGFloat = 48
    /// 大头像顶缘（内容坐标）= 48 + 头像上间距 13.5。
    static let avatarTop: CGFloat = 61.5
    /// 顶栏小头像直径与图文间距。
    static let avatarSide: CGFloat = 36
    static let avatarGap: CGFloat = 8

    /// 进度：0 = 未遮挡（纯昵称），1 = 头像被顶栏遮挡（小头像 + 昵称）。
    static func alpha(scrollY: CGFloat, avatarTop: CGFloat, barBottom: CGFloat, fadeRange: CGFloat) -> CGFloat {
        let start = avatarTop - barBottom
        if fadeRange <= 0 { return scrollY > start ? 1 : 0 }
        return min(1, max(0, (scrollY - start) / fadeRange))
    }
}

enum MeHomeRules {
    static let pending = "功能待开放"
    static let experience = 0
    static let deletePhrase = "删除我的账号"
    static let deleteRed = 139
    static let deleteGreen = 147
    static let deleteBlue = 176
    static let tabs = ["动态", "数据", "知识包", "学校"]

    /// 动态 tab 底部活动卡占位数据（接真实数据后替换）。
    struct Moment {
        let name: String
        let whenLabel: String
        let title: String
        let mark: String
    }

    static let moments: [Moment] = [
        Moment(name: "林小夏", whenLabel: "昨天", title: "升到 6 级！", mark: "6"),
        Moment(name: "林小夏", whenLabel: "昨天", title: "连续学习 2 天！", mark: ""),
        Moment(name: "阿哲", whenLabel: "10 天前", title: "连续学习 1 天！", mark: ""),
        Moment(name: "苏秋", whenLabel: "5 天前", title: "升到 5 级！", mark: "5"),
    ]
    static let avatarSlugs = ["lion", "tiger", "panda", "elephant", "giraffe", "zebra", "penguin", "monkey", "hippo", "flamingo"]
    static let avatarLabels = ["狮子", "老虎", "熊猫", "大象", "长颈鹿", "斑马", "企鹅", "猴子", "河马", "火烈鸟"]

    static func experienceText() -> String { "\(experience) 经验" }
    static func coinsText(_ coins: Int?) -> String {
        guard let coins, coins >= 0 else { return "" }
        return "\(coins)"
    }
    /// 关注 / 正在关注数：无后端读，按约定默认 0。
    static let followers = 0
    static let following = 0

    /// 头部学校行（02/03/05 稿「星河中学 · 十年级（15-16 岁）」）：无学校时不显示（04 稿无学校态只有关注行）。
    /// 年级选项自带年龄区间（如「十年级（15-16 岁）」），未选年级时退回年龄字段。
    static func headerSchoolLine(school: String = "", grade: String = "", age: String = "") -> String {
        let s = school.trimmingCharacters(in: .whitespacesAndNewlines)
        if s.isEmpty { return "" }
        let g = grade.trimmingCharacters(in: .whitespacesAndNewlines)
        if !g.isEmpty { return "\(s) · \(g)" }
        let a = age.trimmingCharacters(in: .whitespacesAndNewlines)
        if !a.isEmpty { return "\(s) · \(a) 岁" }
        return s
    }

    /// 头部关注行（02-05 稿「1 位关注者 · 2 个正在关注」）：始终显示，数值默认 0。
    static func headerFollowLine() -> String { "\(followers) 位关注者 · \(following) 个正在关注" }

    static func profile(nickname: String?, steps: [StepFill]) -> ProfileFill {
        let name = nickname?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let avatar = steps.first { $0.stepId == "avatar" && $0.status == "completed" }?.answer
        let age = steps.first { $0.stepId == "age" && $0.status == "completed" }?.answer?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return ProfileFill(nickname: name, avatarSlug: avatar.flatMap { avatarSlugs.contains($0) ? $0 : nil }, age: age)
    }

    static func keptLocale(_ raw: String?) -> String {
        raw == "zh-Hans" || raw == "zh-Hant" ? (raw ?? "") : ""
    }

    static func keptRegion(_ raw: String?) -> String {
        raw == "+86" || raw == "+852" ? (raw ?? "") : ""
    }

    static func localeLabel(_ locale: String) -> String {
        switch locale {
        case "zh-Hans": return "简体中文"
        case "zh-Hant": return "繁体中文"
        default: return ""
        }
    }

    static func localeCanApply(_ code: String?) -> Bool { code == "zh-Hans" || code == "zh-Hant" }
    static func deleteCanSubmit(_ typed: String) -> Bool { false }

    static func hidesDock(_ place: MePlace) -> Bool {
        switch place {
        case .root, .notice, .edit: return false
        default: return true
        }
    }

    static func showsPlus(_ place: MePlace) -> Bool { place == .root }

    static func typeScale(_ size: TypeSize) -> CGFloat {
        switch size {
        case .small: return 0.9
        case .normal: return 1
        case .large: return 1.12
        case .extra: return 1.28
        }
    }

    static func typeLabel(_ size: TypeSize) -> String {
        switch size {
        case .small: return "小"
        case .normal: return "默认"
        case .large: return "大"
        case .extra: return "特大"
        }
    }

    static let typeSizes: [TypeSize] = [.small, .normal, .large, .extra]
    static let demoPacks = [
        DemoPack(title: "力学基础", cards: "71 张知识卡"),
        DemoPack(title: "细胞与代谢", cards: "105 张知识卡"),
        DemoPack(title: "英语词汇", cards: "48 张知识卡"),
        DemoPack(title: "阅读第一节", cards: "12 张知识卡"),
    ]

    static func demoPackOpensPage(_ pack: DemoPack) -> Bool { false }
    static func schoolHasAccountData() -> Bool { false }

    static let countries = [
        "阿富汗", "阿尔巴尼亚", "阿尔及利亚", "安道尔", "安哥拉", "阿根廷", "亚美尼亚",
        "澳大利亚", "奥地利", "阿塞拜疆", "巴哈马", "巴林", "孟加拉国", "比利时", "巴西",
        "加拿大", "中国", "中国香港", "中国澳门", "中国台湾", "法国", "德国", "日本", "韩国", "美国", "英国",
    ]

    static let schools = [
        SchoolDemo(name: "星河中学", address: "示例路 128 号", classmates: "849 位同学", mark: "星"),
        SchoolDemo(name: "临江中学", address: "临江路 56 号", classmates: "326 位同学", mark: "临"),
        SchoolDemo(name: "云启书院", address: "云启街 8 号", classmates: "210 位同学", mark: "云"),
        SchoolDemo(name: "示例大学", address: "学府大道 1 号", classmates: "1,024 位同学", mark: "示"),
        SchoolDemo(name: "江湾中学", address: "江湾路 18 号", classmates: "157 位同学", mark: "江"),
        SchoolDemo(name: "南岸小学", address: "南岸街 3 号", classmates: "88 位同学", mark: "南"),
    ]

    static let grades = [
        "七年级（12-13 岁）", "八年级（13-14 岁）", "九年级（14-15 岁）", "十年级（15-16 岁）",
        "十一年级（16-17 岁）", "十二年级（17-18 岁）", "其他",
    ]

    static let languages = [
        LanguageRow(title: "简体中文", subtitle: "", code: "zh-Hans"),
        LanguageRow(title: "繁体中文", subtitle: "", code: "zh-Hant"),
        LanguageRow(title: "英语（英国）", subtitle: "English (UK)", code: nil),
        LanguageRow(title: "英语（澳大利亚）", subtitle: "English (Australia)", code: nil),
        LanguageRow(title: "英语（加拿大）", subtitle: "English (Canada)", code: nil),
        LanguageRow(title: "英语（美国）", subtitle: "English (US)", code: nil),
        LanguageRow(title: "南非荷兰语", subtitle: "Afrikaans", code: nil),
        LanguageRow(title: "印度尼西亚语", subtitle: "Bahasa Indonesia", code: nil),
        LanguageRow(title: "马来语", subtitle: "Bahasa Melayu", code: nil),
        LanguageRow(title: "西班牙语", subtitle: "Español", code: nil),
        LanguageRow(title: "法语", subtitle: "Français", code: nil),
        LanguageRow(title: "德语", subtitle: "Deutsch", code: nil),
        LanguageRow(title: "日语", subtitle: "日本語", code: nil),
        LanguageRow(title: "韩语", subtitle: "한국어", code: nil),
        LanguageRow(title: "葡萄牙语", subtitle: "Português", code: nil),
        LanguageRow(title: "意大利语", subtitle: "Italiano", code: nil),
        LanguageRow(title: "荷兰语", subtitle: "Nederlands", code: nil),
        LanguageRow(title: "阿拉伯语", subtitle: "العربية", code: nil),
    ]

    /// 16 稿语言行旗帜 emoji（按行标题）。
    static func languageFlag(_ title: String) -> String { languageFlags[title] ?? "🌐" }

    static let languageFlags: [String: String] = [
        "简体中文": "🇨🇳", "繁体中文": "🇨🇳",
        "英语（英国）": "🇬🇧", "英语（澳大利亚）": "🇦🇺", "英语（加拿大）": "🇨🇦",
        "英语（美国）": "🇺🇸", "南非荷兰语": "🇿🇦", "印度尼西亚语": "🇮🇩",
        "马来语": "🇲🇾", "西班牙语": "🇪🇸", "法语": "🇫🇷", "德语": "🇩🇪",
        "日语": "🇯🇵", "韩语": "🇰🇷", "葡萄牙语": "🇵🇹", "意大利语": "🇮🇹",
        "荷兰语": "🇳🇱", "阿拉伯语": "🇸🇦",
    ]

    static func filterLanguages(_ query: String) -> [LanguageRow] {
        let needle = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if needle.isEmpty { return languages }
        return languages.filter { $0.title.contains(needle) || $0.subtitle.contains(needle) }
    }

    static func filterCountries(_ query: String) -> [String] {
        let needle = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if needle.isEmpty { return countries }
        return countries.filter { $0.contains(needle) }
    }

    /// 12 稿国家行旗帜 emoji（与 countries 同序）。
    static func countryFlag(_ name: String) -> String { countryFlags[name] ?? "🌐" }

    static let countryFlags: [String: String] = [
        "阿富汗": "🇦🇫", "阿尔巴尼亚": "🇦🇱", "阿尔及利亚": "🇩🇿", "安道尔": "🇦🇩",
        "安哥拉": "🇦🇴", "阿根廷": "🇦🇷", "亚美尼亚": "🇦🇲", "澳大利亚": "🇦🇺",
        "奥地利": "🇦🇹", "阿塞拜疆": "🇦🇿", "巴哈马": "🇧🇸", "巴林": "🇧🇭",
        "孟加拉国": "🇧🇩", "比利时": "🇧🇪", "巴西": "🇧🇷", "加拿大": "🇨🇦",
        "中国": "🇨🇳", "中国香港": "🇭🇰", "中国澳门": "🇲🇴", "中国台湾": "🇹🇼",
        "法国": "🇫🇷", "德国": "🇩🇪", "日本": "🇯🇵", "韩国": "🇰🇷",
        "美国": "🇺🇸", "英国": "🇬🇧",
    ]

    static func filterSchools(_ query: String) -> [SchoolDemo] {
        let needle = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if needle.isEmpty { return schools }
        return schools.filter { $0.name.contains(needle) || $0.address.contains(needle) }
    }

    static let favorites = [
        Favorite(name: "龙", days: "30 天"),
        Favorite(name: "海豚", days: "2 天"),
        Favorite(name: "小鸡", days: "1 天"),
    ]

    static let badges = [
        Badge(name: "最长连续学习", detail: "2 天"),
        Badge(name: "知识卡", detail: "29 张"),
        Badge(name: "皇冠", detail: "0 枚"),
    ]
}

func loadShellAccount(accessToken: String) async -> ShellAccount {
    guard !accessToken.isEmpty else { return .empty }
    let client = QlutchClient(baseURL: ApiConfig.baseURL)
    // 带登录会话：过期先用 refresh_token 换新（当前有效 access token）。
    let token = await AuthSession.shared.validBearer(accessToken)
    let home = await readHome(client, token)
    let filled = await readOnboarding(client, token)
    let identity = await readIdentity(client, token)
    return ShellAccount(
        coins: home.0,
        userId: home.1,
        nickname: filled.nickname,
        avatarSlug: filled.avatarSlug,
        age: filled.age,
        locale: identity.0,
        regionCode: identity.1
    )
}

private func readHome(_ client: QlutchClient, _ token: String) async -> (Int?, String) {
    do {
        let response = try await client.getHome(bearer: token)
        guard response.statusCode == 200 else { return (nil, "") }
        return (response.body.wallet.coins, response.body.account.user_id)
    } catch {
        return (nil, "")
    }
}

private func readOnboarding(_ client: QlutchClient, _ token: String) async -> ProfileFill {
    do {
        let response = try await client.getIdentityOnboarding(bearer: token)
        guard response.statusCode == 200 else { return ProfileFill(nickname: "", avatarSlug: nil, age: "") }
        let steps = response.body.steps.map { StepFill(stepId: $0.step_id, status: $0.status, answer: $0.answer) }
        return MeHomeRules.profile(nickname: response.body.nickname, steps: steps)
    } catch {
        return ProfileFill(nickname: "", avatarSlug: nil, age: "")
    }
}

private func readIdentity(_ client: QlutchClient, _ token: String) async -> (String, String) {
    do {
        let response = try await client.getIdentityProfile(bearer: token)
        guard response.statusCode == 200 else { return ("", "") }
        return (MeHomeRules.keptLocale(response.body.locale), MeHomeRules.keptRegion(response.body.region_code))
    } catch {
        return ("", "")
    }
}
