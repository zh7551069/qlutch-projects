import Foundation
import UIKit

/// Same home rules as Android and Harmony. Empty online challenges hide that
/// section. Friend PK keeps its empty state. Fill uses server remaining seconds.
enum HomeRules {
    static let originServer = "server"
    static let originUnavailable = "unavailable"
    static let originBridge = "bridge"
    static let inviteWindow = 10
    static let floatPeriod: Double = 4
    static let floatAmplitude: Double = 20
    static let canvasWidth: Double = 1920
    static let canvasHeight: Double = 1080
    static let studySlotWidth: Double = 358
    static let continueShift = 198
    static let fillDefault = 232.7 / 358.0
    static let fillMid = 179.0 / 358.0
    static let placeholder = "占位"
    static let bannerUnavailable = "占位：首页接口不可用，这些数字不是账户结算"
    static let bannerBridge = "稿面对照，不是账户结算"
    static let emptyContinue = "还没有进行中的练习"
    static let emptyPk = "还没有好友，邀请后就可以一起 PK"
    static let emptyRecent = "好友还没有最近练习"
    static let emptyPacks = "还没有知识包，先导入一份教材"
    static let emptyTalks = "还没有对话"
    static let titleOnline = "线上挑战"
    static let titlePk = "向好友发起 PK"
    static let ctaPreview = "接受邀约"

    /// Home "+" circle and the bottom search chip. Each glyph is half its parent.
    static let addParent: CGFloat = 40
    static let searchParent: CGFloat = 44
    static let glyphParentFraction: CGFloat = 0.5
    static func glyphHeight(_ parent: CGFloat) -> CGFloat { parent * glyphParentFraction }

    static func inviteFill(_ remainingSeconds: Int) -> Double {
        let left = max(0, remainingSeconds)
        return min(1, max(0, 1 - Double(left) / Double(inviteWindow)))
    }

    /// The bar uses the server's remaining seconds. A card with no time left, or
    /// one whose expires_at is not after server_time, is not drawn. The device
    /// clock is not consulted.
    static func inviteVisible(remainingSeconds: Int, expiresAt: String, serverTime: String) -> Bool {
        if remainingSeconds <= 0 { return false }
        guard let expires = parse(expiresAt), let server = parse(serverTime) else { return true }
        return expires > server
    }

    /// Vertical offset of the whole character layer. Each half of the 4s loop
    /// uses CSS ease-in-out, cubic-bezier(0.42, 0, 0.58, 1): rest at 0% and
    /// 100%, peak translateY(-amplitude) at 50%. `amplitude` is canvas pixels
    /// unless the caller passes `floatAmplitudeForSlot`.
    static func floatOffset(elapsed: Double, amplitude: Double = floatAmplitude) -> Double {
        let period = floatPeriod
        var wrapped = elapsed.truncatingRemainder(dividingBy: period)
        if wrapped < 0 { wrapped += period }
        let half = period / 2
        let rising = wrapped <= half
        let u = rising ? wrapped / half : (wrapped - half) / half
        let eased = easeInOut(u)
        let progress = rising ? eased : 1 - eased
        return -amplitude * progress
    }

    static func floatAmplitudeForSlot(_ slotWidth: Double) -> Double {
        floatAmplitude * slotWidth / canvasWidth
    }

    static func studyPlacement(slotWidth: Double) -> StudyPlacement {
        let scale = slotWidth / canvasWidth
        return StudyPlacement(
            slotWidth: slotWidth,
            slotHeight: canvasHeight * scale,
            characterX: 142 * scale,
            characterY: 166 * scale,
            characterW: 807 * scale,
            characterH: 784 * scale,
            letteringX: 1077 * scale,
            letteringY: 224 * scale,
            letteringW: 743 * scale,
            letteringH: 249 * scale,
            letteringInkBottom: 465 * scale,
            boardTop: 509 * scale
        )
    }

    /// CSS ease-in-out. Solves cubic-bezier(0.42, 0, 0.58, 1) for y at x.
    private static func easeInOut(_ x: Double) -> Double {
        if x <= 0 { return 0 }
        if x >= 1 { return 1 }
        var t = x
        for _ in 0..<8 {
            let xEst = cubicBezier(t, 0.42, 0.58)
            let dx = cubicBezierDerivative(t, 0.42, 0.58)
            if dx == 0 { break }
            t = min(1, max(0, t - (xEst - x) / dx))
        }
        return cubicBezier(t, 0, 1)
    }

    private static func cubicBezier(_ t: Double, _ c1: Double, _ c2: Double) -> Double {
        let u = 1 - t
        return 3 * u * u * t * c1 + 3 * u * t * t * c2 + t * t * t
    }

    private static func cubicBezierDerivative(_ t: Double, _ c1: Double, _ c2: Double) -> Double {
        let u = 1 - t
        return 3 * u * u * c1 + 6 * u * t * (c2 - c1) + 3 * t * t * (1 - c2)
    }

    static func crystalArcColor(state: String?, percent: Int) -> String? {
        let resolved: String
        if let state, ["unlearned", "dusty", "half_cleared", "mastered"].contains(state) {
            resolved = state
        } else if percent <= 0 {
            resolved = "unlearned"
        } else if percent < 40 {
            resolved = "dusty"
        } else if percent < 100 {
            resolved = "half_cleared"
        } else {
            resolved = "mastered"
        }
        switch resolved {
        case "dusty": return "#8E84B8"
        case "half_cleared": return "#6C5CE7"
        case "mastered": return "#00BFA6"
        default: return nil
        }
    }

    static func relativeLabel(lastIso: String, nowIso: String) -> String {
        guard let last = parse(lastIso), let now = parse(nowIso) else { return "时间待定" }
        let seconds = max(0, Int(now.timeIntervalSince(last)))
        if seconds < 60 { return "刚刚" }
        if seconds < 3600 { return "\(seconds / 60)分钟前" }
        if seconds < 86400 { return "\(seconds / 3600)小时前" }
        return "\(seconds / 86400)天前"
    }

    static func unavailable() -> HomePresentation {
        HomePresentation(
            origin: originUnavailable,
            banner: bannerUnavailable,
            coins: placeholder,
            practice: placeholder,
            friends: placeholder,
            continueEmpty: emptyContinue,
            pkEmpty: emptyPk,
            recentEmpty: emptyRecent,
            recentSeeAll: true,
            packsEmpty: emptyPacks,
            talksEmpty: emptyTalks,
            talksSeeAll: true,
            userLabel: "当前用户",
            frameId: "unavailable"
        )
    }

    static func fromSnapshot(_ snapshot: HomeSnapshot) -> HomePresentation {
        let invites = snapshot.online_challenges.items.compactMap { item -> InviteCard? in
            guard inviteVisible(remainingSeconds: item.remaining_seconds, expiresAt: item.expires_at, serverTime: snapshot.server_time) else { return nil }
            return InviteCard(name: item.initiator.display_name, title: item.title, fill: inviteFill(item.remaining_seconds), avatar: HomeArt.avatarAnan)
        }
        let continues = snapshot.study_continue.items.map { ContinueCard(title: $0.title, activity: $0.activity_label ?? "", percent: min(100, max(0, $0.progress_percent)), state: $0.crystal_state, image: HomeArt.crystalQuantum, packId: $0.pack_id, kind: $0.item_kind.isEmpty ? "pack" : $0.item_kind, courseId: $0.course_id ?? "", nodeId: $0.node_id ?? "") }
        let pk = snapshot.friend_pk.items.map { PkCard(name: $0.peer.display_name, title: $0.title, avatar: HomeArt.avatarLin) }
        let recent = snapshot.friends_recent.items.map { RecentCard(title: $0.title, name: $0.peer.display_name, percent: min(100, max(0, $0.progress_percent ?? 0)), avatar: HomeArt.avatarZhou) }
        let progressByPack = snapshot.study_continue.items.reduce(into: [String: Int]()) { map, item in
            map[item.pack_id] = min(100, max(0, item.progress_percent))
        }
        let packs = snapshot.knowledge_packs.items.map { item in
            PackCard(
                packId: item.pack_id,
                title: item.title.isEmpty ? "未命名知识包" : item.title,
                points: "\(item.exam_point_count) 考点",
                mapReady: item.map_ready,
                image: HomeArt.pack,
                progressPercent: progressByPack[item.pack_id] ?? 0
            )
        }
        let talks = snapshot.conversations.items.map { TalkCard(title: $0.title, whenLabel: relativeLabel(lastIso: $0.last_activity_at, nowIso: snapshot.server_time), image: HomeArt.chat) }
        return HomePresentation(
            origin: originServer,
            banner: "",
            coins: "\(snapshot.wallet.coins)",
            practice: "还可练 \(snapshot.practice.remaining_today)",
            friends: "\(snapshot.social.friend_count) 好友",
            continues: continues,
            continueEmpty: continues.isEmpty ? emptyContinue : nil,
            showOnline: !invites.isEmpty,
            invites: invites,
            pk: pk,
            pkEmpty: pk.isEmpty ? emptyPk : nil,
            recent: recent,
            recentEmpty: recent.isEmpty ? emptyRecent : nil,
            recentSeeAll: recent.isEmpty,
            packs: packs,
            packsEmpty: packs.isEmpty ? emptyPacks : nil,
            talks: talks,
            talksEmpty: talks.isEmpty ? emptyTalks : nil,
            talksSeeAll: talks.isEmpty,
            userLabel: "当前用户",
            frameId: "server"
        )
    }

    static func bridgeFrames() -> [HomePresentation] {
        let populated = populatedBridge(fill: fillDefault, showOnline: true, shift: 0, id: "default")
        var empty = unavailable()
        empty.origin = originBridge
        empty.banner = bannerBridge
        empty.coins = "1280"
        empty.practice = "还可练 3"
        empty.friends = "0 好友"
        empty.frameId = "empty"
        var sidebar = populated
        sidebar.drawer = true
        sidebar.frameId = "sidebar"
        sidebar.userLabel = "小树"
        var mid = populated
        mid.frameId = "invite-50"
        mid.invites = [sampleInvite(fillMid)]
        var full = populated
        full.frameId = "invite-100"
        full.invites = [sampleInvite(1)]
        var gone = populated
        gone.frameId = "invite-gone"
        gone.showOnline = false
        gone.invites = []
        var shifted = populated
        shifted.frameId = "continue-second"
        shifted.continueOffset = continueShift
        return [populated, empty, sidebar, mid, full, gone, shifted]
    }

    private static func populatedBridge(fill: Double, showOnline: Bool, shift: Int, id: String) -> HomePresentation {
        HomePresentation(
            origin: originBridge,
            banner: bannerBridge,
            coins: "1280",
            practice: "还可练 3",
            friends: "1 好友",
            continues: [
                ContinueCard(title: "量子力学入门", activity: "练习 · 力学", percent: 55, state: "half_cleared", image: HomeArt.crystalQuantum),
                ContinueCard(title: "英语词汇", activity: "练习 · 词汇", percent: 20, state: "dusty", image: HomeArt.crystalVocab),
            ],
            showOnline: showOnline,
            invites: showOnline ? [sampleInvite(fill)] : [],
            pk: [
                PkCard(name: "小林", title: "英语词汇", avatar: HomeArt.avatarLin),
                PkCard(name: "小周", title: "量子力学入门", avatar: HomeArt.avatarZhou),
            ],
            recent: [RecentCard(title: "碳水化合物与脂质", name: "小周", percent: 55, avatar: HomeArt.avatarZhou)],
            packs: [PackCard(title: "量子力学入门", points: "18 考点", mapReady: true, image: HomeArt.pack)],
            talks: [TalkCard(title: "讲解「量子力学入门」", whenLabel: "2天前", image: HomeArt.chat)],
            continueOffset: shift,
            userLabel: "小树",
            frameId: id
        )
    }

    private static func sampleInvite(_ fill: Double) -> InviteCard {
        InviteCard(name: "阿南", title: "金字塔原理", fill: fill, avatar: HomeArt.avatarAnan)
    }

    private static func parse(_ value: String) -> Date? {
        let fractional = ISO8601DateFormatter()
        fractional.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = fractional.date(from: value) { return date }
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime]
        return formatter.date(from: value)
    }
}

struct HomePresentation {
    var origin: String
    var banner: String
    var coins: String
    var practice: String
    var friends: String
    var continues: [ContinueCard] = []
    var continueEmpty: String?
    var showOnline = false
    var invites: [InviteCard] = []
    var pk: [PkCard] = []
    var pkEmpty: String?
    var recent: [RecentCard] = []
    var recentEmpty: String?
    var recentSeeAll = false
    var packs: [PackCard] = []
    var packsEmpty: String?
    var talks: [TalkCard] = []
    var talksEmpty: String?
    var talksSeeAll = false
    var continueOffset = 0
    var drawer = false
    var userLabel = "当前用户"
    var frameId = ""
}

struct ContinueCard: Identifiable {
    var id: String { title + activity + kind + courseId }
    var title: String
    var activity: String
    var percent: Int
    var state: String?
    var image: String
    /// 来源知识包 id：选择课程弹框「继续学」卡片点击后据此打开对应知识包。
    var packId: String = ""
    var kind: String = "pack"
    var courseId: String = ""
    var nodeId: String = ""
}

struct InviteCard: Identifiable {
    var id: String { name + title }
    var name: String
    var title: String
    var fill: Double
    var avatar: String
}

struct PkCard: Identifiable {
    var id: String { name + title }
    var name: String
    var title: String
    var avatar: String
}

struct RecentCard: Identifiable {
    var id: String { title + name }
    var title: String
    var name: String
    var percent: Int
    var avatar: String
}

struct PackCard: Identifiable {
    var packId: String = ""
    var title: String
    var points: String
    var mapReady: Bool
    var image: String
    var progressPercent: Int = 0
    var id: String { packId.isEmpty ? title : packId }
}

struct TalkCard: Identifiable {
    var id: String { title }
    var title: String
    var whenLabel: String
    var image: String
}

struct StudyPlacement {
    var slotWidth: Double
    var slotHeight: Double
    var characterX: Double
    var characterY: Double
    var characterW: Double
    var characterH: Double
    var letteringX: Double
    var letteringY: Double
    var letteringW: Double
    var letteringH: Double
    var letteringInkBottom: Double
    var boardTop: Double
    var letteringGapAboveBoard: Double { boardTop - letteringInkBottom }
}

enum HomeArt {
    static let coin = "82df80522c20b06fd7988e3da2e4c2ec4d78f139"
    static let map = "a1a5b23c12d3a9077a13a2e4ad15888e99059b2e"
    static let character = "e2ca6590a03c2884b849e71577e903d5dbe1ac86"
    static let lettering = "f11531856037986e6a614d743e06c457965813d9"
    static let crystalQuantum = "97641af6a8dd95a41dd81cdee52837f8d46b1225"
    static let crystalVocab = "f1eed52a46d70ccba7077bea639c23d90cbaf277"
    static let avatarAnan = "f6e3537bc60f2c3496ebba88a5c7294ee1bdc27a"
    static let joystick = "7dd9771bb137758099adc74ad2c5accc148c7ce8"
    static let avatarLin = "462e1707b824012d5a551e5295da2c21475360a9"
    static let avatarZhou = "8ba9bd54ced9c250776c8d22fedc215cf13d8231"
    static let pack = "eb337d8e347cf13157181645938a8b3f4affba08"
    static let chat = "81e5b41a6107990cdf25f88f3132f891cb630b8f"
    static let fabGamepad = "bf95226a365a1b8d5e995f5a7b2bbff831ed46c1"
    static let livePk = "acca67e209a08a73d66cb1e2a49bbda6db496dd9"
    static let wave = "46b9320985fcb6fcbbbf5ebec6fa4f2a72462157"
    static let pkChat = "7a451af7829688c7143ffb75b1d164f195866f96"
    static let tabHome = "8ea0508bbe1f6e1f0647d5777ed87cb5667e5d53"
    /// 底部 Tab 第二个（Live）：摇杆图标（3bca…，与首页/知识包卡的摇杆同一张；原刷题书本图标 acca… 已替换）。
    static let tabPractice = "3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a"
    static let tabPk = "49de48c16b816206a89237b46541430db82d6b7e"
    static let tabFriends = "c8db8e573889665fad2420d3a6588512bfea8498"
    static let tabMe = "464f6ee06cbf30d6aca59a0926319f0b390af797"
    static let sidebarAvatar = "0439dfd9f8b0a8991894aea6a213f010515d6eee"
    static let wordmark = "7866c0fdad9eb55d70e77d4196b111c998fb6d18"
}

enum HomeImage {
    static func uiImage(_ name: String) -> UIImage? {
        if let image = UIImage(named: name) { return image }
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "HomeAssets") {
            return UIImage(contentsOfFile: url.path)
        }
        if let url = Bundle.main.url(forResource: name, withExtension: "png") {
            return UIImage(contentsOfFile: url.path)
        }
        return nil
    }
}
