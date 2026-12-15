import SwiftUI

struct MeHomePage: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    let accessToken: String
    @Binding var hidesDock: Bool
    var openSettingsToken: Int = 0
    @State private var account = ShellAccount.empty
    @State private var tab = MeTab.activity
    @State private var place = MePlace.root
    @State private var sheet = MeSheet.none
    @State private var typeSize = TypeSize.normal
    @State private var locale = ""
    @State private var localeTouched = false
    @State private var sound = true
    @State private var music = true
    @State private var haptic = true
    @State private var dnd = false
    @State private var mailNotice = false
    @State private var reviewNotice = false
    @State private var packPublic = false
    @State private var privatePage = false
    @State private var showWordmark = true
    @State private var deleteText = ""
    @State private var nameDraft = ""
    @State private var ageDraft = ""
    @State private var countryQuery = ""
    @State private var schoolQuery = ""
    @State private var languageQuery = ""
    @State private var phoneDraft = ""
    @State private var momentLiked: [Bool] = [false, false]
    @State private var momentPicked: [PublicRaster?] = [nil, nil]
    @State private var momentSheetFor = -1
    @State private var emailDraft = ""
    @State private var noteDraft = ""
    @State private var gradePick = ""
    @State private var avatarCustom = false
    @State private var avatarPick: String? = nil

    private var versionName: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""
    }
    private var versionCode: String {
        let value = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion")
        if let text = value as? String { return text }
        if let number = value as? Int { return String(number) }
        return ""
    }
    private var dockPad: CGFloat { MeHomeRules.hidesDock(place) ? 24 : 130 }

    var body: some View {
        ZStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    bodyForPlace
                }
                .padding(.bottom, dockPad + (MeHomeRules.showsPlus(place) ? 72 : 12))
            }
            .background(ShellTone.page)
            if MeHomeRules.showsPlus(place) {
                VStack {
                    Spacer()
                    HStack { Spacer(); PageFab { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.padding(.trailing, 16).padding(.bottom, dockPad) }
                }
            }
            if sheet != .none { sheetHost }
        }
        .onChange(of: place) { _, next in hidesDock = MeHomeRules.hidesDock(next) }
        .onChange(of: openSettingsToken) { _, token in
            if token > 0 { place = .settings }
        }
        .onDisappear { hidesDock = false }
        .task(id: accessToken) {
            let next = await loadShellAccount(accessToken: accessToken)
            account = next
            if !localeTouched { locale = next.locale }
        }
    }

    private func ink(_ text: String, _ weight: String = "NotoSansSC-Medium", _ size: CGFloat = 16) -> some View {
        Text(text).font(qlutchFont(weight, size * MeHomeRules.typeScale(typeSize))).foregroundStyle(ShellTone.ink)
    }
    private func muted(_ text: String, _ size: CGFloat = 13) -> some View {
        Text(text).font(qlutchFont("NotoSansSC-Regular", size * MeHomeRules.typeScale(typeSize))).foregroundStyle(ShellTone.muted)
    }

    @ViewBuilder private var bodyForPlace: some View {
        switch place {
        case .root: rootBody
        case .notice: noticeBody
        case .edit: editBody
        case .settings: settingsBody
        case .contact: contactBody
        case .account: accountBody
        case .creator: creatorBody
        case .security: securityBody(false)
        case .securityBound: securityBody(true)
        case .deleteAccount: deleteBody
        }
    }

    private var rootBody: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                ink(account.nickname, "NotoSansSC-SemiBold", 22)
                Spacer()
                IconButton(mark: "⌕") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                IconButton(mark: "铃") { place = .notice }
                IconButton(mark: "⚙") { place = .settings }
            }
            HStack {
                zooFace(account.avatarSlug, 72).onTapGesture { place = .edit }
                VStack(alignment: .leading) {
                    if !MeHomeRules.headerSchoolLine().isEmpty { ink(MeHomeRules.headerSchoolLine(), "NotoSansSC-Medium", 13) }
                    if !MeHomeRules.headerFollowLine().isEmpty { muted(MeHomeRules.headerFollowLine()) }
                }
            }
            HStack {
                ShellPrimaryButton(label: "查找好友") { ShareFlowCenter.shared.openFind() }
                IconButton(mark: "✎") { place = .edit }
                IconButton(mark: "↗") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            }
            HStack {
                ForEach(Array(MeTab.allCases.enumerated()), id: \.offset) { index, item in
                    Button { tab = item } label: {
                        VStack(spacing: 6) {
                            Text(MeHomeRules.tabs[index])
                                .font(qlutchFont(tab == item ? "NotoSansSC-SemiBold" : "NotoSansSC-Regular", 15 * MeHomeRules.typeScale(typeSize)))
                                .foregroundStyle(tab == item ? ShellTone.ink : ShellTone.muted)
                            Capsule().fill(tab == item ? ShellTone.brand : Color.clear).frame(width: 18, height: 3)
                        }
                        .frame(maxWidth: .infinity)
                    }.buttonStyle(.plain)
                }
            }
            switch tab {
            case .activity: activityTab
            case .data: dataTab
            case .packs: packsTab
            case .school: schoolTab
            }
        }
        .padding(.horizontal, 16)
    }

    @ViewBuilder private var activityTab: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading, spacing: 6) {
                ink("邀请好友", "NotoSansSC-SemiBold", 16)
                ink("1,000", "NotoSansSC-SemiBold", 28)
                muted("每次邀请一位好友，即可获得 1,000 枚免费金币")
                ShellPrimaryButton(label: "邀请好友") { ShareFlowCenter.shared.openInvite() }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(ShellTone.mint)
            .clipShape(RoundedRectangle(cornerRadius: 18))
            HStack {
                ink("好友（1）", "NotoSansSC-SemiBold", 17)
                Spacer()
                Button("查看全部") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted).buttonStyle(.plain)
            }
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    ShellAsset(name: "742500dca9c0576cf9cc83fb6cdced388988a72e", crop: true).frame(width: 36, height: 36).clipShape(Circle())
                    ink("阿哲", "NotoSansSC-SemiBold", 15)
                }
                Button("开打") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                    .font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.ink)
                    .frame(maxWidth: .infinity).frame(height: 36)
                    .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
                    .buttonStyle(.plain)
            }
            .padding(12)
            .frame(width: 168, alignment: .leading)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 18))
            Button("排行榜") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink).buttonStyle(.plain)
        }
        VStack(alignment: .leading, spacing: 6) {
            Text("动态").font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
            ForEach(Array(MeHomeRules.moments.enumerated()), id: \.offset) { index, moment in
                MomentCard(
                    name: moment.name,
                    time: moment.whenLabel,
                    text: moment.title,
                    kind: moment.mark.isEmpty ? .Streak : .Upgrade,
                    level: moment.mark,
                    liked: momentLiked[index],
                    likeCount: LiveHomeRules.localLikeCount(momentLiked[index]),
                    reactions: momentPicked[index].map { [MomentReaction(asset: $0, count: "1")] } ?? [],
                    onLike: { momentLiked[index].toggle() },
                    onAddReaction: { momentSheetFor = index },
                    avatar: { ShellAsset(name: LiveHomeRules.portrait(moment.name), crop: true) }
                )
            }
        }
        if momentSheetFor >= 0 {
            MomentReactionSheet(
                reactions: LiveHomeRules.reactionOptions,
                onDismiss: { momentSheetFor = -1 },
                onPick: { asset in
                    momentPicked[momentSheetFor] = asset
                    momentSheetFor = -1
                }
            )
        }
    }

    private var dataTab: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading) {
                ink("7", "NotoSansSC-SemiBold", 36).foregroundStyle(ShellTone.brand)
                ink("老兵", "NotoSansSC-SemiBold", 16)
                muted("等级 7")
                Text(MeHomeRules.experienceText()).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.mintLine)
            }
            .padding(16).frame(maxWidth: .infinity, alignment: .leading).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 20))
            HStack {
                VStack(alignment: .leading) {
                    ink(MeHomeRules.coinsText(account.coins), "NotoSansSC-SemiBold", 22)
                    muted("金币")
                }
                Spacer()
                Button("商店") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(.white)
                    .padding(.horizontal, 16).padding(.vertical, 8).background(ShellTone.button).clipShape(Capsule()).buttonStyle(.plain)
            }
            .padding(16).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 20))
            Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: {
                VStack(alignment: .leading) {
                    ink("新芽联赛", "NotoSansSC-SemiBold", 16)
                    muted("剩余 6 天")
                }.frame(maxWidth: .infinity, alignment: .leading).padding(16).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 20))
            }.buttonStyle(.plain)
            HStack {
                ink("萌宠图鉴", "NotoSansSC-SemiBold", 17)
                Spacer()
                Button("查看全部") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.buttonStyle(.plain).foregroundStyle(ShellTone.muted)
            }
            ink("热门收藏", "NotoSansSC-SemiBold", 17)
            ForEach(MeHomeRules.favorites, id: \.name) { item in
                HStack { ink(item.name, "NotoSansSC-SemiBold", 15); Spacer(); muted(item.days) }
                    .padding(14).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 14))
            }
            ink("徽章", "NotoSansSC-SemiBold", 17)
            ForEach(MeHomeRules.badges, id: \.name) { item in
                HStack { ink(item.name); Spacer(); if !item.detail.isEmpty { muted(item.detail) } }
                    .padding(14).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 14))
            }
        }
    }

    private var packsTab: some View {
        let colors = [ShellTone.brand, ShellTone.mintLine, ShellTone.classmate, Color(red: 1, green: 0.54, blue: 0.36)]
        let scale = PublicScale.of(tabContentWidth)
        return VStack(spacing: 10) {
            ForEach(Array(MeHomeRules.demoPacks.enumerated()), id: \.offset) { index, pack in
                PublicKnowledgePack(
                    layout: .ListRow,
                    owner: .Others,
                    title: pack.title,
                    meta: pack.cards,
                    accent: colors[index],
                    scale: scale,
                    onOpen: {
                        if !MeHomeRules.demoPackOpensPage(pack) { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                    }
                )
            }
        }
    }

    private var schoolTab: some View {
        Group {
            if !MeHomeRules.schoolHasAccountData() {
                muted("还没有学校", 16).frame(maxWidth: .infinity).padding(.top, 80)
            }
        }
    }

    private var noticeBody: some View {
        VStack(alignment: .leading) {
            nav("通知") { place = .root }
            noticeRow("阿哲", "想请你回关", "回关对方", "2 周前")
            noticeRow("小周", "关注了你！", "", "")
        }
    }

    private func noticeRow(_ name: String, _ body: String, _ action: String, _ time: String) -> some View {
        HStack {
            VStack(alignment: .leading) {
                ink(name, "NotoSansSC-SemiBold", 15)
                muted(body)
                if !time.isEmpty { muted(time, 12) }
            }
            Spacer()
            if !action.isEmpty {
                Button(action) { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(.white)
                    .padding(.horizontal, 12).padding(.vertical, 8).background(ShellTone.button).clipShape(Capsule()).buttonStyle(.plain)
            }
        }.padding(.horizontal, 16)
    }

    private var editBody: some View {
        VStack(alignment: .leading, spacing: 4) {
            nav("编辑资料") { place = .root }
            zooFace(account.avatarSlug, 88).frame(maxWidth: .infinity).onTapGesture { avatarPick = account.avatarSlug; sheet = .avatar }
            editRow("姓名", account.nickname) { nameDraft = account.nickname; sheet = .name }
            editRow("年龄", account.age) { ageDraft = account.age; sheet = .age }
            editRow("国家", "") { sheet = .country }
            editRow("学校", "") { sheet = .school }
            editRow("年级", "") { sheet = .grade }
            Button("移除教育信息") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.font(qlutchFont("NotoSansSC-Medium", 15)).foregroundStyle(Color(red: 0.89, green: 0.23, blue: 0.18)).padding(.horizontal, 16).buttonStyle(.plain)
            HStack {
                ink("私密主页")
                Spacer()
                ShellToggle(on: $privatePage)
            }.padding(.horizontal, 16)
        }
    }

    private func editRow(_ title: String, _ value: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack {
                ink(title)
                Spacer()
                muted(value, 15)
                Text("›").foregroundStyle(ShellTone.muted)
            }.padding(.horizontal, 16).padding(.vertical, 14)
        }.buttonStyle(.plain)
    }

    private var settingsBody: some View {
        VStack(alignment: .leading, spacing: 8) {
            nav("设置") { place = .root }
            VStack(alignment: .leading, spacing: 4) {
                muted("当前方案", 12)
                ink("基础版", "NotoSansSC-SemiBold", 18)
                ink("知识卡、知识包和测验不限量", "NotoSansSC-Regular", 14)
                ink("测验中失去 15 颗专注心，会进入 10 分钟冷却", "NotoSansSC-Regular", 14)
                ink("每日 AI 建议和加题次数有限", "NotoSansSC-Regular", 14)
                ShellPrimaryButton(label: "试用无限版") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            }.padding(16).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 18)).padding(.horizontal, 16)
            let scale = PublicScale.of(tabContentWidth)
            GroupedListSection(scale: scale) {
                GroupedListRow(title: "邀请好友", trailing: .Chevron, subtitle: "每邀请一位好友，即可获得 1,000 金币", showLeading: false, scale: scale, onClick: { ShareFlowCenter.shared.openInvite() })
                GroupedListRow(title: "联系我们", trailing: .Chevron, showLeading: false, scale: scale, onClick: { place = .contact })
                GroupedListRow(title: "帮助", trailing: .Chevron, showLeading: false, scale: scale, onClick: { TopToastCenter.shared.showCapsule(ShellCopy.pending) })
                GroupedListRow(title: "加入我们的 Discord", trailing: .Chevron, showLeading: false, showDivider: false, scale: scale, onClick: { TopToastCenter.shared.showCapsule(ShellCopy.pending) })
            }
            .frame(maxWidth: .infinity)
            muted("账号设置").padding(.horizontal, 16)
            GroupedListSection(scale: scale) {
                GroupedListRow(title: "语言", trailing: .Value, valueText: MeHomeRules.localeLabel(locale), showLeading: false, scale: scale, onClick: { sheet = .language })
                GroupedListRow(title: "声音", trailing: .Toggle, toggleOn: sound, showLeading: false, scale: scale, onToggle: { sound = $0 })
                GroupedListRow(title: "音乐", trailing: .Toggle, toggleOn: music, showLeading: false, scale: scale, onToggle: { music = $0 })
                GroupedListRow(title: "触感", trailing: .Toggle, toggleOn: haptic, showLeading: false, scale: scale, onToggle: { haptic = $0 })
                GroupedListRow(title: "深色模式", trailing: .Value, valueText: "从商店解锁", showLeading: false, scale: scale, onClick: { TopToastCenter.shared.showCapsule(ShellCopy.pending) })
                GroupedListRow(title: "免打扰", trailing: .Toggle, toggleOn: dnd, showLeading: false, scale: scale, onToggle: { dnd = $0 })
                GroupedListRow(title: "邮件提醒", trailing: .Toggle, toggleOn: mailNotice, showLeading: false, scale: scale, onToggle: { mailNotice = $0 })
                GroupedListRow(title: "知识卡复习提醒", trailing: .Toggle, toggleOn: reviewNotice, showLeading: false, scale: scale, onToggle: { reviewNotice = $0 })
                GroupedListRow(title: "知识包公开", trailing: .Toggle, toggleOn: packPublic, showLeading: false, scale: scale, onToggle: { packPublic = $0 })
                GroupedListRow(title: "字号", trailing: .Value, valueText: MeHomeRules.typeLabel(typeSize), showLeading: false, scale: scale, onClick: { sheet = .type })
                GroupedListRow(title: "账号信息", trailing: .Chevron, showLeading: false, scale: scale, onClick: { place = .account })
                GroupedListRow(title: "登录与安全", trailing: .Chevron, showLeading: false, scale: scale, onClick: { place = .security })
                GroupedListRow(title: "退出登录", trailing: .Chevron, showLeading: false, showDivider: false, scale: scale, onClick: { TopToastCenter.shared.showCapsule(ShellCopy.pending) })
            }
            .frame(maxWidth: .infinity)
            GroupedListSection(scale: scale) {
                GroupedListRow(title: "删除账号", trailing: .Danger, showDivider: false, scale: scale, onClick: { place = .deleteAccount })
            }
            .frame(maxWidth: .infinity)
            HStack {
                Button("隐私政策") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                Spacer()
                Button("使用条款") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                Spacer()
                Button("恢复购买") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            }
            .font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted).buttonStyle(.plain).padding(16)
        }
    }

    private var contactBody: some View {
        VStack(alignment: .leading, spacing: 12) {
            nav("联系我们") { place = .settings }
            muted("我们很想听到你的声音。欢迎把反馈、问题或建议发给我们。").padding(.horizontal, 16)
            ink("你的邮箱", "NotoSansSC-Medium", 14).padding(.horizontal, 16)
            ShellSearchField(placeholder: "请输入邮箱地址", text: $emailDraft).padding(.horizontal, 16)
            ink("你的留言", "NotoSansSC-Medium", 14).padding(.horizontal, 16)
            ShellSearchField(placeholder: "把你想说的写在这里…", text: $noteDraft).padding(.horizontal, 16)
            ShellPrimaryButton(label: "发送留言") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.padding(.horizontal, 16)
        }
    }

    private var accountBody: some View {
        VStack(alignment: .leading, spacing: 4) {
            nav("账号信息") { place = .settings }
            GroupedListSection(scale: PublicScale.of(tabContentWidth)) {
                GroupedListRow(title: "创作者设置", trailing: .Chevron, showLeading: false, showDivider: false, scale: PublicScale.of(tabContentWidth), onClick: { place = .creator })
            }
            .frame(maxWidth: .infinity)
            muted("应用信息").padding(.horizontal, 16)
            info("用户 ID", account.userId)
            info("已安装应用版本", versionName)
            info("原生构建号", versionCode)
            info("正在运行的源版本", "")
            info("提交", "")
            info("测验引擎", "")
            info("源", "")
            info("更新", "")
            info("运行时版本", "")
            info("通道", "")
            info("更新 ID", "")
            info("更新组", "")
            info("OTA 操作", "")
            info("OTA 发布", "")
        }
    }

    private func info(_ title: String, _ value: String) -> some View {
        HStack { muted(title, 14); Spacer(); ink(value, "NotoSansSC-Medium", 14) }.padding(.horizontal, 16).padding(.vertical, 6)
    }

    private var creatorBody: some View {
        VStack(alignment: .leading, spacing: 8) {
            nav("创作者设置") { place = .account }
            GroupedListSection(scale: PublicScale.of(tabContentWidth)) {
                GroupedListRow(title: "字号", trailing: .Value, valueText: MeHomeRules.typeLabel(typeSize), showLeading: false, showDivider: false, scale: PublicScale.of(tabContentWidth), onClick: { sheet = .type })
            }
            .frame(maxWidth: .infinity)
            HStack {
                VStack(alignment: .leading) {
                    ink("显示词标")
                    muted("在答题顶栏显示 Qlutch 词标")
                }
                Spacer()
                ShellToggle(on: $showWordmark)
            }.padding(.horizontal, 16)
            Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: {
                VStack(alignment: .leading) {
                    ink("加入创作者学校")
                    muted("面向 UGC 创作者的非公开学校")
                }
            }.buttonStyle(.plain).padding(.horizontal, 16)
        }
    }

    private func securityBody(_ bound: Bool) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            nav("登录与安全") { place = bound ? .security : .settings }
            securityRow("手机", account.regionCode, "修改或移除") { sheet = .phone }
            if !bound {
                securityRow("邮箱", "还没有邮箱", "添加") { sheet = .addEmail }
                Button("修改") { place = .securityBound }.font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(ShellTone.brand).padding(.horizontal, 16).buttonStyle(.plain)
                securityRow("密码", "请先添加邮箱", "") { sheet = .addPassword }
            } else {
                securityRow("邮箱", "", "修改") { sheet = .editEmail }
                securityRow("密码", "", "添加") { sheet = .addPassword }
                Button("修改密码") { sheet = .changePassword }.font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(ShellTone.brand).padding(.horizontal, 16).buttonStyle(.plain)
            }
            muted("社交账号").padding(.horizontal, 16)
            securityRow("Google", "", "绑定") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            securityRow("Apple", "", "绑定") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
        }
    }

    private func securityRow(_ title: String, _ value: String, _ action: String, _ tap: @escaping () -> Void) -> some View {
        Button(action: tap) {
            HStack {
                VStack(alignment: .leading) {
                    ink(title)
                    if !value.isEmpty { muted(value) }
                }
                Spacer()
                if !action.isEmpty { Text(action).font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(ShellTone.brand) }
            }.padding(.horizontal, 16).padding(.vertical, 10)
        }.buttonStyle(.plain)
    }

    private var deleteBody: some View {
        VStack(alignment: .leading, spacing: 12) {
            nav("删除账号") { place = .settings }
            ink("删除你的账号", "NotoSansSC-SemiBold", 20).padding(.horizontal, 16)
            muted("确定要删除账号吗？这将移除全部知识卡和全部知识包。").padding(.horizontal, 16)
            ink("请输入「删除我的账号」以确认", "NotoSansSC-Medium", 14).padding(.horizontal, 16)
            ShellSearchField(placeholder: "删除我的账号", text: $deleteText).padding(.horizontal, 16)
            Text("删除账号")
                .font(qlutchFont("NotoSansSC-SemiBold", 17))
                .foregroundStyle(.white)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(Color(red: Double(MeHomeRules.deleteRed) / 255, green: Double(MeHomeRules.deleteGreen) / 255, blue: Double(MeHomeRules.deleteBlue) / 255))
                .clipShape(RoundedRectangle(cornerRadius: 26))
                .padding(.horizontal, 16)
                .accessibilityLabel(MeHomeRules.deleteCanSubmit(deleteText) ? "删除账号" : "删除账号不可提交")
        }
    }

    private func nav(_ title: String, _ back: @escaping () -> Void) -> some View {
        HStack {
            Button(action: back) { Text("‹").font(.system(size: 28)).foregroundStyle(ShellTone.ink).frame(width: 40, height: 40) }.buttonStyle(.plain)
            Spacer()
            ink(title, "NotoSansSC-SemiBold", 17)
            Spacer()
            Color.clear.frame(width: 40, height: 40)
        }
    }

    private func zooFace(_ slug: String?, _ side: CGFloat) -> some View {
        Group {
            if let slug, let index = MeHomeRules.avatarSlugs.firstIndex(of: slug), let image = bundled("flow_zoo_\(index)", "png") {
                Image(uiImage: image).resizable().scaledToFill()
            } else {
                ShellTone.line
            }
        }
        .frame(width: side, height: side)
        .clipShape(Circle())
    }

    private var meSheetTitle: String {
        switch sheet {
        case .none: return ""
        case .avatar: return "编辑头像"
        case .name: return "姓名"
        case .age: return "年龄"
        case .country: return "国家"
        case .school: return "你在哪所学校就读？"
        case .grade: return "年级"
        case .language: return "语言"
        case .type: return "字号"
        case .phone: return "手机号"
        case .addEmail: return "添加邮箱"
        case .editEmail: return "修改邮箱"
        case .emailSent, .forgotPassword: return "登录与安全"
        case .addPassword: return "添加密码"
        case .changePassword: return "修改密码"
        }
    }

    private var sheetHost: some View {
        ShellSheet(
            tall: sheet == .avatar || sheet == .country || sheet == .school || sheet == .language || sheet == .grade,
            onDismiss: { sheet = .none },
            onClose: { sheet = .none },
            title: meSheetTitle
        ) {
            switch sheet {
            case .none: EmptyView()
            case .avatar: avatarSheet
            case .name: fieldSheet("姓名", $nameDraft)
            case .age: fieldSheet("年龄", $ageDraft)
            case .country: listSheet("搜索国家或代码", MeHomeRules.filterCountries(countryQuery), $countryQuery)
            case .school: schoolSheet
            case .grade: gradeSheet
            case .language: languageSheet
            case .type: typeSheet
            case .phone: phoneSheet
            case .addEmail: addEmailSheet
            case .editEmail: editEmailSheet
            case .emailSent: sentSheet("我们已向 linxiaoxia@example.com 发送邮件。请打开那封邮件完成确认。在你确认之前，这个地址不会添加到账号。")
            case .addPassword: passwordSheet(false)
            case .changePassword: passwordSheet(true)
            case .forgotPassword: sentSheet("我们已向 linxiaoxia@example.com 发送了重置密码链接")
            }
        }
    }

    private var avatarSheet: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 16) {
                Button("自定义") { avatarCustom = true }.foregroundStyle(avatarCustom ? ShellTone.ink : ShellTone.muted).buttonStyle(.plain)
                Button("头像") { avatarCustom = false }.foregroundStyle(avatarCustom ? ShellTone.muted : ShellTone.ink).buttonStyle(.plain)
            }
            if !avatarCustom {
                LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 5), spacing: 8) {
                    ForEach(Array(MeHomeRules.avatarSlugs.enumerated()), id: \.offset) { index, slug in
                        Button { avatarPick = slug } label: {
                            VStack {
                                zooFace(slug, 56).overlay(Circle().stroke(avatarPick == slug ? ShellTone.brand : Color.clear, lineWidth: 2))
                                Text(MeHomeRules.avatarLabels[index]).font(qlutchFont("NotoSansSC-Regular", 11)).foregroundStyle(ShellTone.ink)
                            }
                        }.buttonStyle(.plain)
                    }
                }
                ShellPrimaryButton(label: "保存") { sheet = .none }
                ShellSecondaryButton(label: "取消") { sheet = .none }
            } else {
                Button("生成自定义头像") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.buttonStyle(.plain)
                zooFace(account.avatarSlug, 120).frame(maxWidth: .infinity)
                ShellSecondaryButton(label: "自拍") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                ShellSecondaryButton(label: "上传") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                ShellSecondaryButton(label: "关闭") { sheet = .none }
            }
        }
    }

    private func fieldSheet(_ title: String, _ text: Binding<String>) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                ShellSearchField(placeholder: title, text: text)
                Button("×") { text.wrappedValue = "" }.buttonStyle(.plain)
            }
            ShellPrimaryButton(label: "保存") { sheet = .none }
        }
    }

    private func listSheet(_ placeholder: String, _ rows: [String], _ query: Binding<String>) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            ShellSearchField(placeholder: placeholder, text: query)
            ForEach(rows, id: \.self) { row in
                Button(row) { sheet = .none }.font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(ShellTone.ink).frame(maxWidth: .infinity, alignment: .leading).buttonStyle(.plain)
            }
        }
    }

    private var schoolSheet: some View {
        VStack(alignment: .leading, spacing: 8) {
            ShellSearchField(placeholder: "搜索你的学校", text: $schoolQuery)
            ForEach(MeHomeRules.filterSchools(schoolQuery), id: \.name) { school in
                Button { sheet = .none } label: {
                    VStack(alignment: .leading) {
                        ink(school.name, "NotoSansSC-SemiBold", 16)
                        muted(school.address)
                        Text(school.classmates).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.classmate)
                    }.frame(maxWidth: .infinity, alignment: .leading)
                }.buttonStyle(.plain)
            }
        }
    }

    private var gradeSheet: some View {
        VStack(alignment: .leading) {
            ForEach(MeHomeRules.grades, id: \.self) { grade in
                ShellChoiceRow(title: grade, selected: gradePick == grade) { gradePick = grade }
            }
        }
    }

    private var languageSheet: some View {
        VStack(alignment: .leading, spacing: 4) {
            ShellSearchField(placeholder: "搜索", text: $languageQuery)
            ForEach(MeHomeRules.filterLanguages(languageQuery), id: \.title) { row in
                ShellChoiceRow(title: row.title, selected: row.code == locale && row.code != nil) {
                    if MeHomeRules.localeCanApply(row.code), let code = row.code {
                        localeTouched = true
                        locale = code
                    }
                }
                if !row.subtitle.isEmpty { muted(row.subtitle, 12) }
            }
        }
    }

    private var typeSheet: some View {
        VStack(alignment: .leading) {
            ForEach(MeHomeRules.typeSizes, id: \.self) { size in
                ShellChoiceRow(title: MeHomeRules.typeLabel(size), selected: size == typeSize) { typeSize = size }
            }
        }
    }

    private var phoneSheet: some View {
        VStack(alignment: .leading, spacing: 8) {
            muted("请输入新的手机号。我们会发一条验证码到你的手机，用来确认这是你的号码。")
            HStack {
                if !account.regionCode.isEmpty { ink(account.regionCode, "NotoSansSC-SemiBold", 16) }
                ShellSearchField(placeholder: "", text: $phoneDraft)
                Button("×") { phoneDraft = "" }.buttonStyle(.plain)
            }
            ShellPrimaryButton(label: "发送验证码") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            Button("移除手机号") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.foregroundStyle(Color(red: 0.89, green: 0.23, blue: 0.18)).buttonStyle(.plain)
            muted("请先添加密码、Google 或 Apple 登录，再移除手机号。", 12)
        }
    }

    private var addEmailSheet: some View {
        VStack(alignment: .leading, spacing: 8) {
            ink("邮箱地址", "NotoSansSC-Medium", 14)
            ShellSearchField(placeholder: "请输入邮箱", text: $emailDraft)
            ShellPrimaryButton(label: "发送确认链接") { sheet = .emailSent }
        }
    }

    private var editEmailSheet: some View {
        VStack(alignment: .leading, spacing: 8) {
            muted("当前邮箱地址")
            ink("新邮箱地址", "NotoSansSC-Medium", 14)
            ShellSearchField(placeholder: "请输入新邮箱", text: $emailDraft)
            ShellPrimaryButton(label: "发送确认链接") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
        }
    }

    private func sentSheet(_ sentence: String) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            ink(sentence, "NotoSansSC-Regular", 15)
            ShellSecondaryButton(label: "关闭") { sheet = .none }
        }
    }

    private func passwordSheet(_ changing: Bool) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            muted(changing ? "请输入当前密码，并设置新密码。" : "设置密码后，也可以用邮箱登录。")
            if changing {
                ink("当前密码", "NotoSansSC-Medium", 14)
                ShellSearchField(placeholder: "请输入当前密码", text: $noteDraft)
                Button("我忘记了密码") { sheet = .forgotPassword }.foregroundStyle(ShellTone.brand).buttonStyle(.plain)
                ink("新密码", "NotoSansSC-Medium", 14)
                ShellSearchField(placeholder: "请输入新密码", text: $phoneDraft)
                ShellPrimaryButton(label: "更新") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            } else {
                muted("请输入密码")
                ShellSearchField(placeholder: "请输入密码", text: $phoneDraft)
                ink("确认密码", "NotoSansSC-Medium", 14)
                ShellSearchField(placeholder: "请再输入一次", text: $noteDraft)
                ShellPrimaryButton(label: "添加") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                Button("修改密码") { sheet = .changePassword }.foregroundStyle(ShellTone.brand).buttonStyle(.plain)
            }
        }
    }
}
