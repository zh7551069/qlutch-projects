import SwiftUI
import UniformTypeIdentifiers

private enum FriendsSurface {
    case entry, search, create, emoji, find, chat, files, quiz, share, gift
}

private struct ChatPreview: Identifiable {
    let id: String
    let name: String
    let preview: String
    let time: String
    let art: String
    let peerId: String?
}

private struct FriendInvite: Identifiable {
    var id: String { name }
    let name: String
    let mutual: String
}

private let invitesCollapsed = [
    FriendInvite(name: "周晚晚", mutual: "7 位共同好友"),
    FriendInvite(name: "陈一舟", mutual: "7 位共同好友"),
    FriendInvite(name: "苏小北", mutual: "6 位共同好友"),
]
private let invitesMore = [
    FriendInvite(name: "何清欢", mutual: "5 位共同好友"),
    FriendInvite(name: "顾南山", mutual: "5 位共同好友"),
    FriendInvite(name: "叶明亮", mutual: "5 位共同好友"),
]
private let quizTopics = [
    "金字塔结构的表达方式", "决策中的层级规则", "记忆曲线与间隔复习",
    "古代文化中的象征", "工具如何接入智能系统", "规则系统与自适应架构",
]
private let emojiBoard = ["😀","😁","😂","🤣","😊","😍","😘","😎","🤔","😴","🤗","🤩","🥳","😇","🤓","😈","👍","👏","🙏","💪","🔥","✨","🎉","❤️","📚","✏️","🧠","🎯","🏆","⭐","🌈","🍀"]

/// Friends frames 01–16. Read-only: no messages, groups, shares, gifts, or friend writes.
struct FriendsPage: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    @Environment(\.tabSafeBottom) private var tabSafeBottom
    var accessToken: String = ""
    var onLive: () -> Void
    @State private var surface = FriendsSurface.entry
    @State private var query = ""
    @State private var keyboard = true
    @State private var groupName = ""
    @State private var emoji = "😊"
    @State private var privateGroup = true
    @State private var membersInvite = true
    @State private var membersSpeak = true
    @State private var findExpanded = false
    @State private var quizOnTopics = false
    @State private var permission = "查看权限"
    @State private var permissionOpen = false
    @State private var packPicked = false
    @State private var attached = false
    @State private var draft = ""
    @State private var plus = false
    @State private var notice = ""

    private func raise(_ text: String) {
        notice = text
        TopToastCenter.shared.showCapsule(text)
    }

    @State private var chats: [ChatPreview] = []
    @State private var packs: [CatalogPack] = []
    @State private var conversationId = ""
    @State private var conversationTitle = ""
    @State private var messages: [ChatMessage] = []
    @State private var sendKind = "text"
    @State private var pickedTopic = ""
    @State private var pickFile = false
    @State private var pickImage = false
    @State private var pickedPack = ""
    @State private var giftQty = ShellRules.giftStepperStart
    @State private var coins: Int? = nil
    @State private var giftShort = false
    @State private var writeKey = ""

    var body: some View {
        ZStack(alignment: .bottom) {
            ShellTone.page.ignoresSafeArea()
            page
            overlays
            if plus && surface == .chat {
                ShellActionMenu(rows: ["文件", "照片", "知识包", "公式", "生成题目"]) { item in
                    plus = false
                    if item == "知识包" { go(.share) }
                    else if item == "生成题目" { go(.quiz) }
                    else if item == "公式" { sendKind = "formula" }
                    else if item == "文件" { pickFile = true }
                    else if item == "照片" { pickImage = true }
                    else { pending() }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
                .padding(.leading, 12)
                .padding(.bottom, 180)
            }
            if !notice.isEmpty {
                PendingToast(message: notice).padding(.bottom, 120)
            }
        }
        .task(id: accessToken) { await reloadChats() }
        .fileImporter(isPresented: $pickFile, allowedContentTypes: [.data]) { result in
            Task { await uploadImport(result, kind: "file") }
        }
        .fileImporter(isPresented: $pickImage, allowedContentTypes: [.image]) { result in
            Task { await uploadImport(result, kind: "image") }
        }
    }

    @ViewBuilder private var page: some View {
        switch surface {
        case .entry, .create, .emoji:
            entryBody
        case .search:
            searchBody
        case .find:
            findBody
        case .chat, .quiz, .share, .gift:
            chatBody
        case .files:
            filesBody
        }
    }

    @ViewBuilder private var overlays: some View {
        if surface == .create || surface == .emoji {
            createSheet
        }
        if surface == .emoji {
            emojiSheet
        }
        if surface == .quiz { quizSheet }
        if surface == .share { shareSheet }
        if surface == .gift { giftSheet }
    }

    private func pending() { raise(ShellCopy.notStarted)}
    private func go(_ next: FriendsSurface) {
        raise("")
        plus = false
        surface = next
    }

    private func reloadChats() async {
        guard !accessToken.isEmpty else { return }
        let loaded = await ShellRemote.chats(bearer: accessToken)
        if loaded.ok {
            chats = (loaded.value ?? []).map {
                ChatPreview(id: $0.conversation_id, name: $0.title, preview: $0.preview, time: ShellRules.clockLabel($0.updated_at), art: HomeArt.avatarLin, peerId: nil)
            }
        } else { raise(loaded.message)}
        let catalog = await ShellRemote.mine(bearer: accessToken)
        if catalog.ok { packs = catalog.value ?? [] }
    }

    private func uploadImport(_ result: Result<URL, Error>, kind: String) async {
        guard !conversationId.isEmpty else { raise("找不到对应内容"); return }
        guard case .success(let url) = result else { raise("服务暂时不可用"); return }
        let accessed = url.startAccessingSecurityScopedResource()
        defer { if accessed { url.stopAccessingSecurityScopedResource() } }
        guard let data = try? Data(contentsOf: url), !data.isEmpty else { raise("服务暂时不可用"); return }
        let type = UTType(filenameExtension: url.pathExtension)?.preferredMIMEType ?? (kind == "image" ? "image/jpeg" : "text/plain")
        struct Ticket: Encodable { let kind: String; let content_type: String; let byte_size: Int }
        let issued = await ShellRemote.post("/v1/chats/\(conversationId)/attachments/upload-url", key: ShellRemote.freshKey(), bearer: accessToken, body: Ticket(kind: kind, content_type: type, byte_size: data.count))
        guard issued.ok, let raw = issued.value,
              let root = try? JSONSerialization.jsonObject(with: raw) as? [String: Any],
              let uploadURL = root["upload_url"] as? String,
              let attachmentId = root["attachment_id"] as? String,
              let target = URL(string: uploadURL) else {
            raise(issued.message.isEmpty ? "服务暂时不可用" : issued.message)
            return
        }
        var headers: [String: String] = [:]
        if let listed = root["upload_headers"] as? [String: Any] {
            for (key, value) in listed { headers[key] = "\(value)" }
        }
        guard await ShellRemote.put(target, headers: headers, data: data) else { raise("服务暂时不可用"); return }
        struct Attach: Encodable { let attachment_id: String }
        await submit("/v1/chats/\(conversationId)/attachments", Attach(attachment_id: attachmentId))
    }

    private func submit<T: Encodable & Sendable>(_ path: String, _ body: T, then: @escaping () -> Void = {}) async {
        if writeKey.isEmpty { writeKey = ShellRemote.freshKey() }
        let result = await ShellRemote.post(path, key: writeKey, bearer: accessToken, body: body)
        if result.ok {
            writeKey = ""
            raise("")
            then()
        } else if ShellRules.insufficientCoins(result.code) {
            giftShort = true
        } else {
            raise(result.message.isEmpty ? "服务暂时不可用" : result.message)
        }
    }

    private var entryBody: some View {
        ZStack(alignment: .bottomTrailing) {
            ScrollView {
                VStack(spacing: 0) {
                    friendsHeader
                    ForEach(chats) { chat in chatRow(chat) }
                    hero
                }
                .padding(.bottom, 180)
            }
            PageFab { go(.create) }.padding(.trailing, 16).padding(.bottom, 120)
        }
    }

    private var friendsHeader: some View {
        HStack {
            Text(ShellCopy.friendsTitle).font(qlutchFont("NotoSansSC-ExtraBold", 26)).foregroundStyle(ShellTone.ink)
            Spacer()
            LiveChip(label: ShellCopy.onlinePk, art: HomeArt.livePk, action: onLive)
            IconButton(mark: "⌕") { keyboard = true; go(.search) }
        }
        .padding(.horizontal, 16)
        .frame(height: 56)
    }

    private func chatRow(_ chat: ChatPreview) -> some View {
        HStack {
            ShellAsset(name: chat.art, crop: true).frame(width: 52, height: 52).clipShape(Circle())
            VStack(alignment: .leading, spacing: 2) {
                Text(chat.name).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
                Text(chat.preview).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            }
            Spacer()
            if ShellRules.peerSubmittable(chat.peerId) {
                Button {
                    guard let peer = chat.peerId else { raise("找不到对应内容"); return }
                    Task { await submit("/v1/social/greetings", SocialGreetingRequest(peer_account_id: peer)) }
                } label: {
                    Text("打招呼").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.ink)
                        .padding(.horizontal, 12).frame(height: 36)
                        .background(Color.white).clipShape(Capsule())
                        .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
                }.buttonStyle(.plain)
            } else {
                Text(chat.time).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
            }
        }
        .padding(.horizontal, 16)
        .frame(height: 72)
        .contentShape(Rectangle())
        .onTapGesture {
            conversationId = chat.id
            conversationTitle = chat.name
            Task {
                let loaded = await ShellRemote.messages(bearer: accessToken, conversationId: chat.id)
                if loaded.ok { messages = loaded.value ?? [] } else { raise(loaded.message)}
                go(.chat)
            }
        }
    }

    private var hero: some View {
        VStack(spacing: 8) {
            ShellAsset(name: ShellArt.dino).frame(width: 148, height: 148)
            Text("开个团吧").font(qlutchFont("NotoSansSC-ExtraBold", 22)).foregroundStyle(ShellTone.ink)
            Text("你可以与相互关注的好友学习、聊天、PK")
                .font(qlutchFont("NotoSansSC-Regular", 14)).foregroundStyle(ShellTone.muted).multilineTextAlignment(.center)
            ShellPrimaryButton(label: "创建学习组") { go(.create) }.padding(.top, 8)
            ShellSecondaryButton(label: "查找朋友") { findExpanded = false; go(.find) }
        }
        .padding(16)
    }

    private var searchBody: some View {
        VStack {
            HStack {
                ShellSearchField(placeholder: "搜索聊天", text: $query)
                Button("取消") { query = ""; go(.entry) }.font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(ShellTone.brand)
            }.padding(.horizontal, 16)
            ScrollView {
                ForEach(chats.filter { query.isEmpty || $0.name.contains(query) || $0.preview.contains(query) }) { chatRow($0) }
            }
            if keyboard {
                ShellKeyboard(onInsert: { query += $0 }, onDelete: { if !query.isEmpty { query.removeLast() } }, onDone: { keyboard = false })
            }
        }
    }

    private var findBody: some View {
        let people = findExpanded ? invitesCollapsed + invitesMore : invitesCollapsed
        return ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                HStack {
                    IconButton(mark: "‹") { go(.entry) }
                    Text("查找朋友").font(qlutchFont("NotoSansSC-ExtraBold", 20)).foregroundStyle(ShellTone.ink)
                }.padding(.horizontal, 8).frame(height: 56)
                HStack {
                    ForEach(["复制链接", "显示二维码", "短信", "分享到"], id: \.self) { label in
                        Button {
                            Task {
                                let link = await ShellRemote.inviteLink(bearer: accessToken)
                                guard link.ok, let url = link.value?.url else { raise(link.message); return }
                                if label == "复制链接" { UIPasteboard.general.string = url }
                                else if label == "短信" { if let sms = URL(string: "sms:&body=\(url.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? url)") { await UIApplication.shared.open(sms) } }
                                else if label == "分享到" { raise(url)}
                                else { raise(link.value?.qr_payload ?? url)}
                            }
                        } label: {
                            VStack {
                                Text(String(label.prefix(1))).frame(width: 48, height: 48).background(Color.white).clipShape(Circle()).overlay(Circle().stroke(ShellTone.line, lineWidth: 1.5))
                                Text(label).font(qlutchFont("NotoSansSC-Regular", 11)).foregroundStyle(ShellTone.muted)
                            }
                        }.buttonStyle(.plain)
                        if label != "分享到" { Spacer() }
                    }
                }.padding(.horizontal, 16)
                Text("查找好友").font(qlutchFont("NotoSansSC-ExtraBold", 16)).padding(.horizontal, 16).padding(.top, 12)
                Text("剩余邀请 3/3").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted).padding(.horizontal, 16)
                ForEach(people) { person in
                    HStack {
                        Text(String(person.name.prefix(1))).frame(width: 44, height: 44).background(ShellTone.chip).clipShape(Circle())
                        VStack(alignment: .leading) {
                            Text(person.name).font(qlutchFont("NotoSansSC-ExtraBold", 16))
                            Text(person.mutual).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                        }
                        Spacer()
                        Button("邀请") { raise("找不到对应内容")}
                            .font(qlutchFont("NotoSansSC-SemiBold", 13))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 14).frame(height: 32)
                            .background(ShellTone.brand).clipShape(Capsule())
                    }.padding(.horizontal, 16).frame(height: 64)
                }
                if !findExpanded {
                    Button("查看另外 12 人") { findExpanded = true }
                        .font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.brand).padding(16)
                }
            }
        }
    }

    private var createSheet: some View {
        ShellSheet(onDismiss: { go(.entry) }) {
            SheetTitle(title: "给学习组起个名")
            HStack {
                Button { go(.emoji) } label: {
                    Text(emoji).font(.system(size: 22)).frame(width: 44, height: 44).background(ShellTone.chip).clipShape(Circle())
                }.buttonStyle(.plain)
                ShellSearchField(placeholder: "学习组名称（选填）", text: $groupName)
            }
            toggleLine("私密小组", "仅受邀的人可加入", $privateGroup)
            toggleLine("成员可邀请", "任意成员都可加人", $membersInvite)
            toggleLine("成员可发言", "任何人都可以在群里发消息", $membersSpeak)
            ShellPrimaryButton(label: "创建学习组") {
                Task {
                    let name = groupName.isEmpty ? nil : groupName
                    await submit("/v1/social/study-groups", StudyGroupCreateRequest(name: name, `private`: privateGroup, members_can_invite: membersInvite, members_can_speak: membersSpeak)) {
                        go(.entry)
                        Task { await reloadChats() }
                    }
                }
            }
        }
    }

    private func toggleLine(_ title: String, _ sub: String, _ on: Binding<Bool>) -> some View {
        HStack {
            VStack(alignment: .leading) {
                Text(title).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
                Text(sub).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            }
            Spacer()
            ShellToggle(on: on)
        }
    }

    private var emojiSheet: some View {
        ShellSheet(tall: true, onDismiss: { go(.create) }) {
            SheetTitle(title: "选择表情", onClose: { go(.create) })
            let columns = Array(repeating: GridItem(.flexible()), count: 8)
            LazyVGrid(columns: columns) {
                ForEach(emojiBoard, id: \.self) { item in
                    Button(item) { emoji = item; go(.create) }.font(.system(size: 24)).buttonStyle(.plain)
                }
            }
        }
    }

    private var chatBody: some View {
        VStack(spacing: 0) {
            HStack {
                IconButton(mark: "‹") { attached = false; plus = false; go(.entry) }
                ShellAsset(name: HomeArt.avatarLin, crop: true).frame(width: 36, height: 36).clipShape(Circle())
                Text(conversationTitle).font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
                Spacer()
                IconButton(mark: "+") { pending() }
                IconButton(mark: "▤") { go(.files) }
            }.padding(.horizontal, 8).frame(height: 56)
            ScrollView {
                VStack(spacing: 8) {
                    Text("2026年11月21日").font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                    Text("13:54").font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                    Text("今天").font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted).padding(.vertical, 8)
                    ForEach(messages, id: \.message_id) { message in
                        Text(message.body).font(qlutchFont("NotoSansSC-Regular", 16)).padding(.horizontal, 14).padding(.vertical, 10)
                            .background(Color.white).clipShape(RoundedRectangle(cornerRadius: 16))
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    Text("15:05").font(qlutchFont("NotoSansSC-Regular", 11)).foregroundStyle(ShellTone.muted).frame(maxWidth: .infinity, alignment: .leading)
                    Text("15:09").font(qlutchFont("NotoSansSC-Regular", 11)).foregroundStyle(ShellTone.muted).frame(maxWidth: .infinity, alignment: .leading)
                }.padding(16)
            }
            VStack(spacing: 8) {
                HStack {
                    pill("出题") { go(.quiz) }
                    pill("分享") { permissionOpen = false; go(.share) }
                    Spacer()
                    IconButton(mark: "🎁") {
                        Task {
                            let wallet = await ShellRemote.coins(bearer: accessToken)
                            coins = wallet.ok ? wallet.value : nil
                            giftShort = false
                            go(.gift)
                        }
                    }
                    IconButton(mark: "♡") { pending() }
                }
                if attached {
                    HStack {
                        RoundedRectangle(cornerRadius: 2).fill(ShellTone.greenBar).frame(width: 4, height: 36)
                        VStack(alignment: .leading) {
                            Text("金字塔原理").font(qlutchFont("NotoSansSC-ExtraBold", 15))
                            Text("71 张卡片").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                        }
                        Spacer()
                    }
                    .padding(12).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 16))
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(ShellTone.line, lineWidth: 1.5))
                }
                HStack {
                    IconButton(mark: plus ? "×" : "+") { plus.toggle(); raise("")}
                    ShellSearchField(placeholder: "输入消息", text: $draft)
                        .onSubmit {
                            let body = draft.trimmingCharacters(in: .whitespacesAndNewlines)
                            guard !body.isEmpty, !conversationId.isEmpty else { return }
                            let kind = sendKind
                            Task {
                                await submit("/v1/chats/\(conversationId)/messages", ChatMessageCreateRequest(kind: kind, body: body)) {
                                    draft = ""
                                    sendKind = "text"
                                    Task {
                                        let loaded = await ShellRemote.messages(bearer: accessToken, conversationId: conversationId)
                                        if loaded.ok { messages = loaded.value ?? [] }
                                    }
                                }
                            }
                        }
                }
            }
            .padding(.horizontal, 12).padding(.vertical, 8).padding(.bottom, TabBarMetrics.px(TabBarMetrics.frameHeight, tabContentWidth) + tabSafeBottom).background(ShellTone.page)
        }
    }

    private func pill(_ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label).font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.ink)
                .padding(.horizontal, 14).frame(height: 36)
                .background(Color.white).clipShape(Capsule())
                .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
        }.buttonStyle(.plain)
    }

    private var filesBody: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    IconButton(mark: "‹") { go(.chat) }
                    Text(conversationTitle).font(qlutchFont("NotoSansSC-ExtraBold", 17))
                }.frame(height: 56)
                fileBlock("每日测验", "设置每日测验", "设置") {
                    Task {
                        await submit("/v1/chats/\(conversationId)/daily-quizzes", ChatDailyQuizRequest(enabled: true, pack_id: pickedPack.isEmpty ? nil : pickedPack))
                    }
                }
                fileBlock("共享知识包", "暂无共享知识包", "分享知识包") { go(.share) }
                fileBlock("文件", "暂无文件", "上传文件") { pickFile = true }
                fileBlock("图片", "暂无图片", "添加图片") { pickImage = true }
            }.padding(.horizontal, 16).padding(.bottom, 120)
        }
    }

    private func fileBlock(_ title: String, _ empty: String, _ action: String, _ tap: @escaping () -> Void) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title).font(qlutchFont("NotoSansSC-ExtraBold", 16))
            Text(empty).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            Button(action, action: tap).font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.brand).buttonStyle(.plain)
        }
        .padding(16).frame(maxWidth: .infinity, alignment: .leading).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private var quizSheet: some View {
        ShellSheet(tall: true, onDismiss: { go(.chat) }) {
            SheetTitle(title: "生成题目", onClose: { go(.chat) })
            Text("出题范围").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.muted)
            HStack {
                pill("知识包") { quizOnTopics = false }
                pill("主题") { quizOnTopics = true }
                Spacer()
            }
            if quizOnTopics {
                Text("推荐主题").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.muted)
                ForEach(quizTopics, id: \.self) { topic in
                    Button(topic) { pickedTopic = topic }
                        .font(qlutchFont("NotoSansSC-Regular", 15)).frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, 6)
                }
            } else {
                ForEach(packs, id: \.pack_id) { pack in
                    Button(pack.title) { pickedPack = pack.pack_id }
                        .font(qlutchFont("NotoSansSC-SemiBold", 16)).frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, 8)
                }
            }
            ShellPrimaryButton(label: "生成") {
                Task {
                    if quizOnTopics {
                        guard !pickedTopic.isEmpty else { raise("缺少必填字段"); return }
                        await submit("/v1/chats/\(conversationId)/quizzes", ChatQuizCreateRequest(scope: "topic", pack_id: nil, topic: pickedTopic)) { pending() }
                    } else if ShellRules.canOpenPack(pickedPack) {
                        await submit("/v1/chats/\(conversationId)/quizzes", ChatQuizCreateRequest(scope: "pack", pack_id: pickedPack, topic: nil)) { pending() }
                    } else {
                        raise("缺少必填字段")
                    }
                }
            }
        }
    }

    private var shareSheet: some View {
        ShellSheet(tall: true, onDismiss: { go(.chat) }) {
            SheetTitle(title: "选择知识包", onClose: { go(.chat) })
            HStack {
                Text("以").font(qlutchFont("NotoSansSC-Regular", 15))
                pill(permission) { permissionOpen.toggle() }
                Spacer()
                Button("分享") {
                    guard ShellRules.canOpenPack(pickedPack) else { raise("缺少必填字段"); return }
                    Task {
                        await submit("/v1/chats/\(conversationId)/pack-shares", ChatPackShareRequest(pack_id: pickedPack, permission: ShellRules.permissionCode(permission))) {
                            attached = true
                            go(.chat)
                        }
                    }
                }.foregroundStyle(ShellTone.brand).buttonStyle(.plain)
            }
            if permissionOpen {
                VStack(alignment: .leading) {
                    Button("查看权限") { permission = "查看权限"; permissionOpen = false }.frame(maxWidth: .infinity, alignment: .leading).padding(12)
                    Button("编辑权限") { permission = "编辑权限"; permissionOpen = false }.frame(maxWidth: .infinity, alignment: .leading).padding(12)
                }.background(ShellTone.chip).clipShape(RoundedRectangle(cornerRadius: 12))
            }
            ForEach(packs, id: \.pack_id) { pack in
                Button {
                    pickedPack = pack.pack_id
                    packPicked = true
                } label: {
                    HStack {
                        Text(pack.title).foregroundStyle(pickedPack == pack.pack_id ? ShellTone.brand : ShellTone.ink)
                        Spacer()
                        if pickedPack == pack.pack_id { Text("✓").foregroundStyle(ShellTone.brand) }
                    }
                }.buttonStyle(.plain)
            }
            ShellPrimaryButton(label: "分享知识包") {
                guard ShellRules.canOpenPack(pickedPack) else { raise("缺少必填字段"); return }
                Task {
                    await submit("/v1/chats/\(conversationId)/pack-shares", ChatPackShareRequest(pack_id: pickedPack, permission: ShellRules.permissionCode(permission))) {
                        attached = true
                        go(.chat)
                    }
                }
            }
        }
    }

    private var giftSheet: some View {
        ShellSheet(onDismiss: { go(.chat) }) {
            Text(coins.map(String.init) ?? "").font(qlutchFont("NotoSansSC-ExtraBold", 28)).frame(maxWidth: .infinity)
            Text("给\(conversationTitle)送超级小心心！").font(qlutchFont("NotoSansSC-ExtraBold", 18)).frame(maxWidth: .infinity).multilineTextAlignment(.center)
            HStack {
                Button("−") { giftQty = ShellRules.giftQuantity(giftQty - 1) }
                Text("\(ShellRules.giftQuantity(giftQty))").font(qlutchFont("NotoSansSC-ExtraBold", 32)).foregroundStyle(ShellTone.brand)
                Button("+") { giftQty += 1 }
            }.frame(maxWidth: .infinity)
            if giftShort {
                Text("金币不足").font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(ShellTone.muted).frame(maxWidth: .infinity)
            } else {
                ShellPrimaryButton(label: "赠送") {
                    Task {
                        await submit("/v1/chats/\(conversationId)/gifts", ChatGiftCreateRequest(kind: "super_heart", quantity: ShellRules.giftQuantity(giftQty))) {
                            go(.chat)
                        }
                    }
                }
            }
            ShellSecondaryButton(label: "取消") { go(.chat) }
        }
    }
}
