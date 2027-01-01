import SwiftUI

struct AiChatView: View {
    @ObservedObject private var darkMode = DarkModeCenter.shared
    let fromFlow: Bool
    let photoURLs: [URL]
    var initialSessionId: String = ""
    var lessonPackId: String = ""
    var selectStepCourse: Bool = false
    var openRegenConfirm: Bool = false
    var lessonCourseId: String = ""
    var onBack: () -> Void
    var onDeletedHome: () -> Void
    var onOpenPack: (String) -> Void
    /// 注册路径需要进入首页时调用（保存成功后的返回、确认删除）。首页路径不使用。
    var onGoHome: () -> Void = {}

    @State private var state = AiChatState()
    @State private var draft = ""
    @State private var showDelete = false
    @State private var racingOpen = false
    @State private var showMore = false
    @State private var showGear = false
    @State private var saving = false
    @State private var retrying = false
    @State private var recognizing = true // set false when restoring a session
    @State private var lessonFailToasted = false
    @State private var mapNodes: [PackNodeView] = []
    // 题卡生成的开始时间（服务端 created_at）与用户是否点了停止。
    @State private var practiceStartedAt: Date?
    @State private var generationShownAt: Date?
    @State private var stopRequested = false
    @State private var stopping = false
    @State private var previewURL: URL?
    /// 保存面板「保存」成功后为 true。
    @State private var savedSuccessfully = false
    @State private var firstPackMarked = false
    @State private var leaving = false
    @State private var showCourse = false
    @State private var courseTitle = ""
    /// 课程进度保存在聊天页：关闭课程只收起界面，再点「开始课程」从原进度继续；聊天页不显示进度。
    @State private var courseState: CourseState?
    @State private var courseAccessToken = ""
    /// 照片导入后还没有知识包时，点「开始课程」先建包并上传材料。准备期间「开始课程」和三张模式卡片都不可点。
    @State private var preparingCourse = false
    @State private var chatSessionId = ""
    @State private var importSessionKey = ""
    @State private var restoredFromSession = false
    @State private var storedCourseProgress = 0
    @State private var suppressSessionPersist = false
    @State private var sessionUserId = ""
    /// 已 PUT 成功的照片：本地 URL 字符串 → material_id。部分成功时 firstMaterialId 保持为空，重试只补没记录的照片。
    @State private var uploadedPhotos: [String: String] = [:]
    /// 课程准备建出的知识包当前标题；记忆模式保存复用该包时用来判断面板名称是否改过。保存写回标题成功后更新为写回后的名称。
    @State private var preparedPackTitle = ""
    @State private var shownPhotoURLs: [URL] = []
    @State private var photosReady = false
    @State private var showRegenConfirm = false
    @State private var lessonEntryApplied = false
    @State private var regenerating = false
    @State private var courseRefs: [LocalChatSessions.SessionCourseRef] = []
    @State private var activeCourseId = ""
    @State private var activeCoursePackId = ""
    @State private var versionNames: [String] = []
    @State private var pendingCourseDisplayTitle = ""
    @State private var keyboardOverlap: CGFloat = 0
    @State private var pageBottomY: CGFloat = 0
    @State private var keyboardFrame: CGRect = .null

    private var pageBg: Color { QlutchDarkTheme.page(Color(red: 246 / 255, green: 248 / 255, blue: 255 / 255)) }
    private let ink = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
    private let muted = Color(red: 100 / 255, green: 116 / 255, blue: 139 / 255)
    private let cardLine = Color(red: 228 / 255, green: 232 / 255, blue: 245 / 255)
    private let selectedFill = Color(red: 228 / 255, green: 250 / 255, blue: 245 / 255)
    private let selectedStroke = Color(red: 0 / 255, green: 191 / 255, blue: 166 / 255)
    private let noteMuted = Color(red: 91 / 255, green: 97 / 255, blue: 133 / 255)
    private let modeTitle = Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255)

    private var displayPhotos: [URL] {
        photosReady ? shownPhotoURLs : photoURLs
    }

    var body: some View {
        rootBody
            .preferredColorScheme(darkMode.active ? .dark : nil)
    }

    @ViewBuilder
    private var rootBody: some View {
        GeometryReader { proxy in
            let scale = PublicScale.of(proxy.size.width)
            let bottomY = proxy.frame(in: .global).maxY
            ZStack(alignment: .bottom) {
                pageBg.ignoresSafeArea()
                Color.clear.onAppear {
                    guard !lessonEntryApplied else { return }
                    lessonEntryApplied = true
                    if selectStepCourse {
                        state.mode = .stepByStep
                        if !lessonPackId.isEmpty { state.packId = lessonPackId }
                        if !lessonCourseId.isEmpty { activeCourseId = lessonCourseId }
                    }
                    if openRegenConfirm { showRegenConfirm = true }
                }
                Color.clear
                    .onAppear { pageBottomY = bottomY }
                    .onChange(of: bottomY) { _, next in
                        pageBottomY = next
                        keyboardOverlap = chatKeyboardOverlap(pageBottom: next, keyboard: keyboardFrame)
                    }
                if showCourse {
                    CourseFlowView(
                        courseTitle: courseTitle,
                        scale: scale,
                        state: Binding(
                            get: { courseState ?? CourseLogic.initial(courseTitle: courseTitle) },
                            set: { courseState = $0 }
                        ),
                        onClose: { showCourse = false },
                        accessToken: courseAccessToken,
                        packId: activeCoursePackId.isEmpty ? state.packId : activeCoursePackId,
                        nodeId: "",
                        fromChatEntry: true,
                        restoreLoadingSafeArea: true,
                        onDeleted: {
                            showCourse = false
                            courseState = nil
                            state = AiChatLogic.clearCourseSession(state)
                            if !chatSessionId.isEmpty {
                                LocalChatSessions.remove(userId: sessionUserId.isEmpty ? AuthSession.shared.storageKey() : sessionUserId, sessionId: chatSessionId)
                                chatSessionId = ""
                            }
                        },
                        onFinishedGoHome: {
                            showCourse = false
                            onGoHome()
                        }
                    )
                        .ignoresSafeArea()
                        .zIndex(50)
                }
                // 聊天页（首页导入和注册流程）以 fullScreenCover 呈现，ContentView 的 TopToastHost 在其下方。
                // 整个聊天页只放一个已有 TopToastHost，落地页失败胶囊和课程页失败胶囊都由它显示，不会叠出两条。
                TopToastHost()
                .fullScreenCover(isPresented: $racingOpen) {
                LiveHostView(accessToken: AuthSession.shared.currentAccess(), mode: .host, onClose: { racingOpen = false })
            }
                    .zIndex(60)

                VStack(alignment: .leading, spacing: 12) {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 12) {
                            if !displayPhotos.isEmpty { userPhotoMessage }
                            avatarHeader(scale: scale)
                            // Rows follow the order they appeared (state.timeline): history stays in place,
                            // a retry card is appended at the end, and content after a retry goes below it.
                            ForEach(Array(state.timeline.enumerated()), id: \.offset) { _, entry in
                                timelineRow(entry, scale: scale)
                            }
                        }
                    }
                    composer(scale: scale)
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 8)
                .padding(.top, 56)
                .padding(.bottom, keyboardOverlap)
                .overlay(alignment: .top) {
                    topBar(scale: scale)
                }

                if state.phase == .saveSheet {
                    // Bridge「保存题卡到知识包」：头部一行，左 40 关闭、中间魔杖 + 标题、右 40 设置；底部只留通栏「保存」。
                    // 不传 title / onClose，公共 PublicSheet 不画默认头（默认关闭在右侧），头部在内容里自己画。
                    PublicSheet(
                        onDismiss: { state = AiChatLogic.onCancelSave(state) },
                        footer: AnyView(
                            ActionButton(type: .Primary, label: saving ? "保存中…" : "保存", enabled: !saving, loading: saving, scale: scale, widthPx: nil, action: { Task { await save() } })
                                .frame(maxWidth: .infinity)
                                .padding(.top, 14)
                        )
                    ) {
                        VStack(spacing: 14) {
                            saveSheetHeader(
                                scale: scale,
                                onClose: { state = AiChatLogic.onCancelSave(state) },
                                onSettings: { showGear = true }
                            )
                            VStack(alignment: .leading, spacing: 10) {
                                Text("新知识包名称")
                                    .font(.system(size: 13, weight: .bold))
                                    .foregroundStyle(QlutchDarkTheme.ink(Color(red: 50 / 255, green: 65 / 255, blue: 80 / 255)))
                                saveNameField(scale: scale)
                            }
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            Color.clear.frame(height: 48)
                        }
                    }
                }

                if showGear {
                    PublicSheet(
                        onDismiss: { showGear = false },
                        onClose: { showGear = false },
                        title: AnyView(Text("保存到知识包").font(.system(size: 17, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))),
                        footer: AnyView(
                            ActionButton(type: .Primary, label: saving ? "保存中…" : "保存", enabled: !saving, loading: saving, scale: scale, widthPx: nil, action: { Task { await save() } })
                                .frame(maxWidth: .infinity)
                                .padding(.top, 12)
                        )
                    ) {
                        gearBody(scale: scale)
                    }
                }
            }
        }
        .overlay(alignment: .topTrailing) {
            if showMore {
                Color.black.opacity(0.001).ignoresSafeArea().onTapGesture { showMore = false }
                VStack {
                    HStack {
                        Spacer()
                        moreMenu
                            .padding(.trailing, 16)
                            .padding(.top, 56)
                    }
                    Spacer()
                }
            }
        }
        .task {
            sessionUserId = AuthSession.shared.storageKey()
            if chatSessionId.isEmpty { chatSessionId = initialSessionId }
            if !initialSessionId.isEmpty && !restoredFromSession {
                if let stored = LocalChatSessions.get(userId: sessionUserId, sessionId: initialSessionId) {
                    chatSessionId = stored.id
                    importSessionKey = stored.importKey
                    storedCourseProgress = max(0, min(100, stored.courseProgress))
                    if let restored = LocalChatSessions.decodeState(stored.snapshotJson) {
                        state = restored
                        recognizing = false
                        if !stored.courseTitle.isEmpty { courseTitle = stored.courseTitle }
                        storedCourseProgress = max(0, min(100, stored.courseProgress))
                        if stored.hasCourseCard && !stored.courseId.isEmpty {
                            state = AiChatLogic.withCourseCard(state, courseId: stored.courseId)
                        }
                    } else if !stored.title.isEmpty {
                        state.title = stored.title
                        state.packId = stored.packId
                        state.phase = .landing
                        state.landingPinned = true
                        recognizing = false
                    } else {
                        recognizing = false
                    }
                    let copies = LocalChatSessions.sessionPhotoURLs(sessionId: stored.id)
                    if !copies.isEmpty {
                        shownPhotoURLs = copies
                    } else if !photoURLs.isEmpty {
                        let copied = LocalChatSessions.copyPhotosForSession(sessionId: stored.id, sourceURLs: photoURLs)
                        shownPhotoURLs = copied.isEmpty ? photoURLs : copied
                    } else {
                        shownPhotoURLs = []
                    }
                    photosReady = true
                    courseRefs = LocalChatSessions.loadCourseRefs(sessionId: stored.id)
                    for ref in courseRefs {
                        state = AiChatLogic.withCourseCard(state, courseId: ref.courseId)
                    }
                    versionNames = LocalChatSessions.loadVersionNames(sessionId: stored.id)
                    if !stored.courseId.isEmpty { activeCourseId = stored.courseId }
                } else {
                    recognizing = false
                }
                restoredFromSession = true
                suppressSessionPersist = true
                if state.phase == .mapReady && !state.packId.isEmpty {
                    mapNodes = await AiChatSave.loadMapNodes(packId: state.packId)
                }
            } else if initialSessionId.isEmpty {
                if !lessonPackId.isEmpty {
                    recognizing = false
                    state = AiChatLogic.afterFirstThought(state, packName: state.packName)
                } else {
                    await recognizeOnEnter()
                }
            }
        }
        .onChange(of: state.title) { _, _ in persistSnapshot() }
        .onChange(of: state.phase) { _, _ in persistSnapshot() }
        .onChange(of: state.timeline.count) { _, _ in persistSnapshot() }
        .onChange(of: state.bubbles.count) { _, _ in persistSnapshot() }
        .onChange(of: state.retryCards.count) { _, _ in persistSnapshot() }
        .onChange(of: state.packId) { _, _ in persistSnapshot() }
        .onChange(of: state.landingPinned) { _, _ in persistSnapshot() }
        .onChange(of: courseState) { _, _ in
            guard let st = courseState, !st.courseId.isEmpty, !chatSessionId.isEmpty else { return }
            guard !st.remoteSteps.isEmpty else { return }
            let cid = st.courseId
            let contentCourse = st.remoteSteps.isEmpty ? "" : st.courseTitle
            let courseName = contentCourse.isEmpty ? courseTitle : contentCourse
            let title = LocalChatSessions.listTitle(
                recognizedTitle: state.packName,
                packName: preparedPackTitle,
                courseName: courseName,
                courseMode: state.mode == .stepByStep
            )
            let frac = CourseLogic.progressFraction(st)
            let pct = max(0, min(100, Int(frac * 100)))
            storedCourseProgress = pct
            LocalChatSessions.attachCourseCard(
                userId: sessionUserId.isEmpty ? AuthSession.shared.storageKey() : sessionUserId,
                sessionId: chatSessionId,
                courseId: cid,
                courseTitle: courseName,
                progress: pct
            )
            state = AiChatLogic.withCourseCard(state, courseId: cid)
            let packForCourse = activeCoursePackId.isEmpty ? state.packId : activeCoursePackId
            let existingTitle = courseRefs.first(where: { $0.courseId == cid })?.title ?? courseName
            let display = pendingCourseDisplayTitle.isEmpty ? existingTitle : pendingCourseDisplayTitle
            if !courseRefs.contains(where: { $0.courseId == cid }) {
                courseRefs.append(LocalChatSessions.SessionCourseRef(courseId: cid, packId: packForCourse, title: display))
                LocalChatSessions.saveCourseRefs(sessionId: chatSessionId, refs: courseRefs)
            }
            if !pendingCourseDisplayTitle.isEmpty { pendingCourseDisplayTitle = "" }
            if activeCourseId.isEmpty { activeCourseId = cid }
            LocalChatSessions.updateTitle(
                userId: sessionUserId.isEmpty ? AuthSession.shared.storageKey() : sessionUserId,
                sessionId: chatSessionId,
                title: title
            )
            persistSnapshot()
        }

        .overlay {
            if showRegenConfirm {
                PublicConfirmDialog(
                    title: "重新生成",
                    message: "确认将覆盖老版，不可恢复",
                    topLabel: "生成新版",
                    bottomLabel: "确认覆盖",
                    onTop: {
                        showRegenConfirm = false
                        Task {
                            if state.mode == .stepByStep { await regenerateCourse(newVersion: true) }
                            else { await regenerateMemory(newVersion: true) }
                        }
                    },
                    onBottom: {
                        showRegenConfirm = false
                        Task {
                            if state.mode == .stepByStep { await regenerateCourse(newVersion: false) }
                            else { await regenerateMemory(newVersion: false) }
                        }
                    },
                    onDismiss: { showRegenConfirm = false },
                    scale: 1
                )
            }
        }
        .confirmationDialog(AiChatLogic.deleteConfirm, isPresented: $showDelete, titleVisibility: .visible) {
            Button("删除", role: .destructive) {
                if !chatSessionId.isEmpty {
                    LocalChatSessions.remove(userId: sessionUserId, sessionId: chatSessionId)
                    chatSessionId = ""
                }
                if AiChatLogic.deleteGoesHome(fromFlow: fromFlow) {
                    leave(toHome: true)
                } else {
                    onDeletedHome()
                }
            }
            Button("取消", role: .cancel) {}
        }
        .ignoresSafeArea(.keyboard, edges: .bottom)
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillChangeFrameNotification)) { note in
            guard let frame = note.userInfo?[UIResponder.keyboardFrameEndUserInfoKey] as? CGRect else { return }
            // Use this page's own bottom. The keyboard frame top includes the candidate bar.
            // Do not subtract the bottom safe area: that leaves the candidate bar over the input.
            keyboardFrame = frame
            keyboardOverlap = chatKeyboardOverlap(pageBottom: pageBottomY, keyboard: frame)
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillHideNotification)) { _ in
            keyboardOverlap = 0
        }
        .task(id: state.jobId + String(describing: state.phase)) { await pollIfNeeded() }
        .fullScreenCover(item: Binding(
            get: { previewURL.map { IdentifiedURL(url: $0) } },
            set: { previewURL = $0?.url }
        )) { item in
            AiChatImagePreview(url: item.url, onClose: { previewURL = nil })
        }
    }

    private var moreMenu: some View {
        VStack(spacing: 0) {
            Button {
                showMore = false
                showDelete = true
            } label: {
                HStack {
                    Text("删除聊天").foregroundStyle(QlutchDarkTheme.ink(ink))
                    Spacer()
                }
                .padding(.horizontal, 16)
                .frame(height: 44)
            }
            .buttonStyle(.plain)
        }
        .frame(width: 210)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .shadow(color: ink.opacity(0.16), radius: 18, x: 0, y: 6)
    }


    private func openRacingLive() {
        Task {
            let token = await AuthSession.shared.validBearer(AuthSession.shared.currentAccess())
            let mine = await ShellRemote.mine(bearer: token)
            let count = mine.ok ? (mine.value?.count ?? 0) : -1
            await MainActor.run {
                switch LiveRules.hasOwnedPack(count: count < 0 ? nil : count, catalogReady: count >= 0) {
                case .ok: racingOpen = true
                case .none, .notReady: TopToastCenter.shared.show(message: LiveRules.noPack, kind: .warning)
                }
            }
        }
    }

    private func topBar(scale: CGFloat) -> some View {
        ZStack {
            HStack(spacing: 8) {
            CircleIconButton(scale: scale, showEdge: false, action: {
                leave(toHome: AiChatLogic.backGoesHome(fromFlow: fromFlow, savedSuccessfully: savedSuccessfully))
            }) {
                HeaderBackChevron(tint: QlutchDarkTheme.ink(PublicTone.ink), scale: scale)
            }
            Spacer()
            ResourceChip(kind: .Live, value: "Live", scale: scale) { openRacingLive() }
            // Match PackPage: 40 white circle, no edge, PackMoreDots.
            Button(action: { showMore = true }) {
                ZStack {
                    Circle().fill(QlutchDarkTheme.surface(Color.white)).frame(width: 40 * scale, height: 40 * scale)
                    PackMoreDots(tint: QlutchDarkTheme.ink(ink), dot: 3.8 * scale, pitch: 5.9 * scale)
                        .frame(width: 28 * scale, height: 28 * scale)
                }
            }
            .buttonStyle(.plain)
            .accessibilityLabel("更多")
            }
            Text("聊天")
                .font(.system(size: 16, weight: .semibold))
                .foregroundStyle(QlutchDarkTheme.ink(ink))
        }
        .padding(.vertical, 8)
        .background(
            LinearGradient(colors: [pageBg, pageBg.opacity(0)], startPoint: .top, endPoint: .bottom)
        )
    }

    private var userPhotoMessage: some View {
        HStack {
            Spacer(minLength: 40)
            // User-sent photos sit on the right, like Android. The horizontal ScrollView fills the
            // width, so the inner row is at least viewport-wide and aligns its photos to the trailing edge;
            // when the photos are wider than the viewport, it still scrolls horizontally.
            GeometryReader { geo in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(displayPhotos.prefix(5).enumerated()), id: \.offset) { _, url in
                        if let data = try? Data(contentsOf: url), let ui = UIImage(data: data) {
                            ZStack(alignment: .bottomTrailing) {
                                Image(uiImage: ui).resizable().scaledToFill()
                                    .frame(width: 64, height: 64)
                                    .clipShape(RoundedRectangle(cornerRadius: 12))
                                Circle().fill(Color.white.opacity(0.92)).frame(width: 18, height: 18)
                                    .overlay(PublicIconMark(icon: .Search, tint: PublicTone.ink).frame(width: 12, height: 12))
                                    .padding(4)
                            }
                            .onTapGesture { previewURL = url }
                        }
                    }
                }
                .frame(minWidth: geo.size.width, alignment: .trailing)
            }
            }
            .frame(height: 64)
        }
    }

    private func avatarHeader(scale: CGFloat) -> some View {
        // 学习方式尚未出现、标题识别仍在进行时，头像下方放课程圆与五边形 loading。
        let titlePending = AiChatLogic.titleSummaryPending(state, recognizing: recognizing)
        let waiting = titlePending && !AiChatLogic.showLandingBlock(state)
        return VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                Image("ai_chat_avatar")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 36, height: 36)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                Text("Qlutch AI").font(.system(size: 14, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                Spacer()
            }
            if waiting {
                PublicMorphLoading(scale: scale, color: QlutchDarkTheme.ink(ink))
                    .padding(.leading, 7)
            }
        }
    }

    @ViewBuilder private func timelineRow(_ entry: AiChatTimelineEntry, scale: CGFloat) -> some View {
        switch entry.kind {
        case .landing:
            if AiChatLogic.showLandingBlock(state) {
                landingBlock(scale: scale)
            }
        case .generation:
            generationBlock(scale: scale)
        case .retry:
            if let card = state.retryCards.first(where: { $0.id == entry.id }) {
                retryCardView(card, scale: scale)
            }
        case .bubble:
            if let bubble = state.bubbles.first(where: { $0.id == entry.id }) {
                bubbleView(bubble, scale: scale)
            }
        case .courseCard:
            sessionCourseCard(courseId: entry.id, scale: scale)
        }
    }

    private func sessionCourseCard(courseId: String, scale: CGFloat) -> some View {
        let refTitle = courseRefs.first(where: { $0.courseId == courseId })?.title ?? ""
        let title = !refTitle.isEmpty ? refTitle : (courseTitle.isEmpty ? (state.packName.isEmpty ? "分步课程" : state.packName) : courseTitle)
        let progress: Int = {
            if let st = courseState, !st.remoteSteps.isEmpty {
                let frac = CourseLogic.progressFraction(st)
                return max(0, min(100, Int(frac * 100)))
            }
            return max(0, min(100, storedCourseProgress))
        }()
        return HStack(spacing: 12 * scale) {
            FacetedProgressRing(size: 56 * scale, progress: progress)
            VStack(alignment: .leading, spacing: 4 * scale) {
                Text("分步课程")
                    .font(.system(size: 13 * scale))
                    .foregroundStyle(QlutchDarkTheme.muted(Color(red: 139/255, green: 144/255, blue: 178/255)))
                Text(title)
                    .font(.system(size: 16 * scale, weight: .semibold))
                    .foregroundStyle(QlutchDarkTheme.ink(ink))
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            CircleIconButton(scale: scale, action: { }) {
                CircleIconMark(kind: .Share)
            }
        }
        .padding(.horizontal, 14 * scale)
        .padding(.vertical, 12 * scale)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 20 * scale))
        .shadow(color: Color.black.opacity(0.08), radius: 8, y: 3)
        .onTapGesture {
            Task {
                let ref = courseRefs.first(where: { $0.courseId == courseId })
                let pack = (ref?.packId.isEmpty == false) ? (ref?.packId ?? state.packId) : state.packId
                if !activeCourseId.isEmpty && activeCourseId != courseId {
                    courseState = nil
                }
                activeCourseId = courseId
                activeCoursePackId = pack
                courseAccessToken = await AuthSession.shared.validBearer("")
                showCourse = true
            }
        }
    }


    private func bubbleView(_ bubble: AiChatBubble, scale: CGFloat) -> some View {
        VStack(alignment: bubble.fromUser ? .trailing : .leading, spacing: 8) {
            if AiChatLogic.showsAiMarker(fromUser: bubble.fromUser) {
                HStack(spacing: 8) {
                    Image("ai_chat_avatar")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 36, height: 36)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                    Text("Qlutch AI").font(.system(size: 14, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                    Spacer()
                }
            }
            HStack {
                if bubble.fromUser { Spacer(minLength: 40) }
                if bubble.thinking {
                    PublicMorphLoading(scale: scale, color: QlutchDarkTheme.ink(ink))
                } else {
                    Text(bubble.text)
                        .padding(12)
                        .background(bubble.fromUser ? ink : QlutchDarkTheme.surface(Color.white))
                        .foregroundStyle(bubble.fromUser ? Color.white : QlutchDarkTheme.ink(ink))
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                }
                if !bubble.fromUser { Spacer(minLength: 40) }
            }
        }
    }

    @ViewBuilder private func landingBlock(scale: CGFloat) -> some View {
            let interactive = AiChatLogic.landingInteractive(state)
            modeButton("记忆模式", "生成题卡", .memory, icon: "ai_chat_mode_memory", scale: scale, enabled: interactive && !preparingCourse)
            modeButton("笔记", "生成笔记", .notes, icon: "ai_chat_mode_notes", scale: scale, enabled: interactive && !preparingCourse)
            modeButton("分步课程", state.packName.isEmpty ? nil : state.packName, .stepByStep, icon: "ai_chat_mode_step", scale: scale, enabled: interactive && !preparingCourse)
            if interactive, let label = AiChatLogic.primaryLabel(
                state.mode,
                memoryGenerated: AiChatLogic.memoryGenerated(state),
                courseGenerated: AiChatLogic.courseGenerated(state, storedCourse: !courseRefs.isEmpty)
            ) {
                ActionButton(type: .Primary, label: label, loading: (preparingCourse && state.mode == .stepByStep) || regenerating, scale: scale, widthPx: nil, action: {
                    if label == "重新生成" {
                        showRegenConfirm = true
                        return
                    }
                    if AiChatLogic.notesOrStepToast(state.mode) {
                        TopToastCenter.shared.showCapsule(AiChatLogic.toastClosed)
                    } else if state.mode == .stepByStep {
                        rememberSessionOnStart("course")
                        courseTitle = state.packName.isEmpty ? state.title : state.packName
                        if !lessonPackId.isEmpty {
                            if !preparingCourse && !saving {
                                preparingCourse = true
                                Task {
                                    let token = await AuthSession.shared.validBearer("")
                                    let ensured = token.isEmpty ? nil : await CourseRemote.ensure(accessToken: token, packId: lessonPackId, nodeId: "")
                                    preparingCourse = false
                                    if ensured == nil || ensured?.ok != true || (ensured?.courseId ?? "").isEmpty {
                                        TopToastCenter.shared.showCapsule("生成失败")
                                    } else {
                                        onBack()
                                    }
                                }
                            }
                        } else if !state.packId.isEmpty && !state.firstMaterialId.isEmpty {
                            // 已有知识包且材料已全部上传：保持原来的进入方式。
                            Task {
                                courseAccessToken = await AuthSession.shared.validBearer("")
                                showCourse = true
                            }
                        } else if !preparingCourse && !saving {
                            // 还没有知识包，或已建出知识包但材料没传完：先准备，成功后再打开课程。
                            // 不创建记忆模式导入作业，不改聊天页阶段，不标记首包引导。
                            preparingCourse = true
                            let name = state.packName.isEmpty ? "未命名知识包" : state.packName
                            let existingPack = state.packId
                            let done = uploadedPhotos
                            Task {
                                let prepared = await AiChatSave.prepareCoursePack(
                                    photoURLs: displayPhotos,
                                    packName: name,
                                    existingPackId: existingPack,
                                    uploaded: done
                                )
                                preparingCourse = false
                                uploadedPhotos = prepared.uploaded
                                if !prepared.packId.isEmpty {
                                    state.packId = prepared.packId
                                    // 只有本次新建且标题写入成功时才记录；复用时不写标题，也不改记录。
                                    if prepared.titleWritten { preparedPackTitle = name }
                                }
                                // 只有这次需要上传的照片全部成功，才把首个 materialId 写入状态。
                                if prepared.allUploaded && !prepared.firstMaterialId.isEmpty {
                                    state.firstMaterialId = prepared.firstMaterialId
                                    courseAccessToken = await AuthSession.shared.validBearer("")
                                    showCourse = true
                                } else {
                                    TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)
                                }
                            }
                        }
                    } else {
                        rememberSessionOnStart("memory")
                        state = AiChatLogic.onStartMemory(state)
                    }
                })
                .frame(maxWidth: .infinity)
            }
            if AiChatLogic.titleSummaryPending(state, recognizing: recognizing) && AiChatLogic.showLandingBlock(state) {
                PublicMorphLoading(scale: scale, color: QlutchDarkTheme.ink(ink))
            } else if !state.packName.isEmpty {
                shareNoteRow(state.packName, scale: scale)
            }
    }

    @ViewBuilder private func generationBlock(scale: CGFloat) -> some View {
        if state.phase == .generatingCards {
            avatarHeader(scale: scale)
            Text("我们来学习 \(state.packName)！").font(.system(size: 16, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
            // 思考过程卡：外层白色圆角卡片，内嵌灰色圆角框承载动态主标题、思考明细与题卡数量。
            VStack(alignment: .leading, spacing: 10) {
                HStack(spacing: 8) {
                    Image("ai_chat_file")
                        .resizable()
                        .frame(width: 16, height: 16)
                    Text("正在生成题卡")
                        .font(.system(size: 15, weight: .bold))
                        .foregroundStyle(QlutchDarkTheme.ink(ink))
                        .lineLimit(1)
                    Spacer(minLength: 8)
                    if let startedAt = practiceStartedAt ?? generationShownAt {
                        TimelineView(.periodic(from: .now, by: 1)) { context in
                            Text(AiChatLogic.elapsedLabel(Int(context.date.timeIntervalSince(startedAt))))
                                .font(.system(size: 13))
                                .foregroundStyle(QlutchDarkTheme.muted(muted))
                                .lineLimit(1)
                        }
                    }
                    Button {
                        stopRequested = true
                        stopping = true
                    } label: {
                        Text(stopping ? "停止中…" : "停止")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(stopping ? QlutchDarkTheme.muted(muted) : QlutchDarkTheme.ink(ink))
                            .lineLimit(1)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 5)
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(QlutchDarkTheme.border(cardLine), lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .disabled(stopping)
                }
                VStack(alignment: .leading, spacing: 8) {
                    Text(AiChatLogic.thinkingHeadline(state))
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(QlutchDarkTheme.ink(ink))
                        .fixedSize(horizontal: false, vertical: true)
                    ForEach(Array(AiChatLogic.thinkingDetails(state).enumerated()), id: \.offset) { _, step in
                        HStack(alignment: .top, spacing: 8) {
                            Text("✓").font(.system(size: 13, weight: .semibold)).foregroundStyle(QlutchDarkTheme.muted(muted))
                            Text(step.text)
                                .font(.system(size: 13))
                                .foregroundStyle(QlutchDarkTheme.muted(muted))
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }
                    if state.generatedCount > 0 || !state.latestCardTitle.isEmpty {
                        Text(AiChatLogic.progressLabel(cards: state.generatedCount, failed: state.failedCount)).font(.system(size: 13, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                        if !state.latestCardTitle.isEmpty {
                            Text("最近生成：\(state.latestCardTitle)")
                                .font(.system(size: 12))
                                .foregroundStyle(QlutchDarkTheme.muted(muted))
                                .lineLimit(2)
                        }
                    }
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 14)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(QlutchDarkTheme.surface(Color(red: 242 / 255, green: 244 / 255, blue: 250 / 255)))
                .clipShape(RoundedRectangle(cornerRadius: 14))
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(QlutchDarkTheme.surface(Color.white))
            .clipShape(RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(QlutchDarkTheme.border(cardLine), lineWidth: 1))
        }

        if state.phase == .mapReady {
            Text("我们来学习 \(state.packName)！").font(.system(size: 16, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
            let backgroundGenerating = mapNodes.filter { !($0.cardGeneration ?? "").isEmpty }.count
            if backgroundGenerating > 0 {
                Text("其余 \(backgroundGenerating) 个知识点正在后台继续生成题卡，可先查看知识包")
                    .font(.system(size: 13))
                    .foregroundStyle(QlutchDarkTheme.muted(muted))
            }
            PublicKnowledgeMap(nodes: mapNodes, scale: scale, showAdd: false, onOpen: { _ in })
            ActionButton(type: .Primary, label: "查看知识包", scale: scale, widthPx: nil, action: { onOpenPack(state.packId) })
                .frame(maxWidth: .infinity)
        }
    }

    @ViewBuilder private func retryCardView(_ card: AiChatRetryCard, scale: CGFloat) -> some View {
        if !lessonPackId.isEmpty {
            Color.clear.frame(height: 0).onAppear {
                if !lessonFailToasted {
                    lessonFailToasted = true
                    TopToastCenter.shared.showCapsule("生成失败")
                }
            }
        } else {
            VStack(alignment: .leading, spacing: 12) {
                Text(AiChatLogic.failGenerate)
                    .foregroundStyle(card.enabled ? QlutchDarkTheme.ink(ink) : muted)
                ActionButton(
                    type: .Primary,
                    label: (card.enabled && retrying) ? "重试中…" : "重试",
                    enabled: card.enabled && !retrying,
                    loading: card.enabled && retrying,
                    scale: scale,
                    widthPx: nil,
                    action: { if card.enabled { Task { await retry() } } }
                )
                .frame(maxWidth: .infinity)
            }
            .padding(16)
            .background(card.enabled ? QlutchDarkTheme.surface(Color.white) : Color(red: 243/255, green: 244/255, blue: 246/255))
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(QlutchDarkTheme.border(cardLine), lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 14))
        }
    }

    private func modeButton(_ title: String, _ subtitle: String?, _ mode: AiChatMode, icon: String, scale: CGFloat, enabled: Bool = true) -> some View {
        let selected = state.mode == mode
        return Button {
            guard enabled else { return }
            state.mode = mode
            if AiChatLogic.notesOrStepToast(mode) {
                TopToastCenter.shared.showCapsule(AiChatLogic.toastClosed)
            }
        } label: {
            HStack(spacing: 14 * scale) {
                Image(icon)
                    .resizable()
                    .scaledToFit()
                    .frame(width: 48 * scale, height: 48 * scale)
                VStack(alignment: .leading, spacing: 2 * scale) {
                    Text(title).font(.system(size: 17 * scale, weight: .bold)).foregroundStyle(selected ? modeTitle : QlutchDarkTheme.ink(modeTitle)).lineSpacing(max(0, 24 * scale - 17 * scale * 1.2))
                    if let subtitle, !subtitle.isEmpty {
                        Text(subtitle).font(.system(size: 13 * scale)).foregroundStyle(selected ? noteMuted : QlutchDarkTheme.muted(noteMuted))
                    }
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 14 * scale)
            .padding(.vertical, 12 * scale)
            .frame(maxWidth: .infinity, minHeight: 76 * scale, alignment: .leading)
            .background(selected ? selectedFill : QlutchDarkTheme.surface(Color.white))
            .overlay(
                RoundedRectangle(cornerRadius: 22 * scale)
                    .stroke(selected ? selectedStroke : QlutchDarkTheme.border(cardLine), lineWidth: selected ? 2 : 1.5)
            )
            .clipShape(RoundedRectangle(cornerRadius: 22 * scale))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }

    private func composer(scale: CGFloat) -> some View {
        SearchCapsule(
            text: draft,
            placeholder: "我想学...",
            onChange: { draft = $0 },
            onClear: { draft = "" },
            showClear: false,
            scale: 1,
            height: .Size44,
            submitState: !draft.isEmpty,
            onSubmit: {
                guard !state.composerThinking else { return }
                Task { await sendDraft() }
            },
            fillWidth: true
        )
        .frame(maxWidth: .infinity)
    }

    @ViewBuilder private func gearBody(scale: CGFloat) -> some View {
        Text("新知识包名称").font(.system(size: 13)).foregroundStyle(QlutchDarkTheme.muted(muted))
        saveNameField(scale: scale)
        gearSwitch("目标题卡数", state.gear.targetCardsOn) { state.gear.targetCardsOn = $0 }
        if state.gear.targetCardsOn {
            TextField("输入数字", text: Binding(
                get: { state.gear.targetCards },
                set: { state.gear.targetCards = $0.filter(\.isNumber) }
            ))
            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
            .padding(12)
            .background(QlutchDarkTheme.surface(Color.white))
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(QlutchDarkTheme.border(cardLine), lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 12))
        }
        gearSwitch("给 AI 添加说明", state.gear.aiNoteOn) { state.gear.aiNoteOn = $0 }
        if state.gear.aiNoteOn {
            TextField("可填写希望关注的主题等补充说明", text: Binding(
                get: { state.gear.aiNote },
                set: { state.gear.aiNote = $0 }
            ), axis: .vertical)
            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
            .frame(minHeight: 96, alignment: .top)
            .padding(12)
            .background(QlutchDarkTheme.surface(Color.white))
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(QlutchDarkTheme.border(cardLine), lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 12))
        }
        gearSwitch("保留原文", state.gear.keepOriginal) { state.gear.keepOriginal = $0 }
    }

    private func gearSwitch(_ label: String, _ on: Bool, _ onChange: @escaping (Bool) -> Void) -> some View {
        Toggle(isOn: Binding(get: { on }, set: onChange)) {
            Text(label).foregroundStyle(QlutchDarkTheme.ink(ink))
        }
        .tint(ink)
        .padding(.vertical, 4)
    }

    private func saveNameField(scale: CGFloat) -> some View {
        // Bridge：高 48、圆角 24、底 rgb(250,250,250)、无描边；左 16 右 8；清空钮 24 圆、描边 rgb(15,23,42) 1.5。
        HStack {
            TextField("新知识包名称", text: Binding(
                get: { state.packName },
                set: { state.packName = $0 }
            ))
            .font(.system(size: 15))
            .foregroundStyle(QlutchDarkTheme.ink(ink))
            if !state.packName.isEmpty {
                CircleIconButton(diameter: 24, scale: 1, iconSize: 12, action: { state.packName = "" }) {
                    CircleIconMark(kind: .Close)
                }
                .accessibilityLabel("清空")
            }
        }
        .padding(.leading, 16)
        .padding(.trailing, 8)
        .frame(height: 48)
        .background(QlutchDarkTheme.surface(Color(red: 250 / 255, green: 250 / 255, blue: 250 / 255)))
        .clipShape(RoundedRectangle(cornerRadius: 24))
    }

    private func saveSheetHeader(scale: CGFloat, onClose: @escaping () -> Void, onSettings: @escaping () -> Void) -> some View {
        HStack {
            CircleIconButton(scale: scale, action: onClose) {
                CircleIconMark(kind: .Close)
            }
            .accessibilityLabel("关闭")
            Spacer()
            HStack(spacing: 6) {
                Image("ai_chat_wand")
                    .resizable()
                    .frame(width: 24, height: 24)
                    .frame(width: 20, height: 20)
                Text("保存题卡到").font(.system(size: 17, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(ink))
            }
            Spacer()
            CircleIconButton(scale: scale, action: onSettings) {
                CircleIconMark(kind: .Settings)
            }
            .accessibilityLabel("设置")
        }
        .frame(height: 40)
    }

    private func shareNoteRow(_ packName: String, scale: CGFloat) -> some View {
        // Bridge recognition-note：16 文件图标（svgs/1in8idd + k20kr7 + cmmim5）+ 间距 6；文字 15 rgb(15,23,42)，材料名 semibold。
        let trimmed = packName.trimmingCharacters(in: .whitespacesAndNewlines)
        let name = trimmed.isEmpty ? "这份材料" : trimmed
        return HStack(alignment: .top, spacing: 6 * scale) {
            Image("ai_chat_file")
                .resizable()
                .frame(width: 16 * scale, height: 16 * scale)
                .padding(.top, 2 * scale)
            (
                Text("看起来你分享了关于 ")
                    + Text(name).fontWeight(.semibold)
                    + Text(" 的幻灯片！")
            )
            .font(.system(size: 15 * scale))
            .foregroundStyle(QlutchDarkTheme.ink(ink))
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }


    private func rememberSessionOnStart(_ sessionMode: String) {
        // 从列表恢复的会话若没有 importKey，沿用已有 chatSessionId，不另建。
        if !chatSessionId.isEmpty && importSessionKey.isEmpty {
            let copies = LocalChatSessions.copyPhotosForSession(sessionId: chatSessionId, sourceURLs: displayPhotos.isEmpty ? photoURLs : displayPhotos)
            if !copies.isEmpty {
                shownPhotoURLs = copies
                photosReady = true
            }
            return
        }
        if importSessionKey.isEmpty {
            importSessionKey = "import_\(Int(Date().timeIntervalSince1970))_\(photoURLs.count)"
        }
        let titleSeed = sessionListTitle()
        if let created = LocalChatSessions.ensureForImport(
            userId: sessionUserId.isEmpty ? AuthSession.shared.storageKey() : sessionUserId,
            importKey: importSessionKey,
            mode: sessionMode,
            title: titleSeed,
            packId: state.packId
        ) {
            chatSessionId = created.id
            let copies = LocalChatSessions.copyPhotosForSession(sessionId: created.id, sourceURLs: displayPhotos.isEmpty ? photoURLs : displayPhotos)
            if !copies.isEmpty {
                shownPhotoURLs = copies
                photosReady = true
            }
            persistSnapshot()
        } else if !chatSessionId.isEmpty {
            let copies = LocalChatSessions.copyPhotosForSession(sessionId: chatSessionId, sourceURLs: displayPhotos.isEmpty ? photoURLs : displayPhotos)
            if !copies.isEmpty {
                shownPhotoURLs = copies
                photosReady = true
            }
        }
    }

    private func sessionListTitle() -> String {
        let contentCourse = (courseState?.remoteSteps.isEmpty == false) ? (courseState?.courseTitle ?? "") : ""
        let courseName = contentCourse.isEmpty ? courseTitle : contentCourse
        return LocalChatSessions.listTitle(
            recognizedTitle: state.packName,
            packName: preparedPackTitle,
            courseName: courseName,
            courseMode: state.mode == .stepByStep
        )
    }

    private func persistSnapshot() {
        guard !chatSessionId.isEmpty else { return }
        if !initialSessionId.isEmpty && !restoredFromSession { return }
        if suppressSessionPersist {
            suppressSessionPersist = false
            return
        }
        let uid = sessionUserId.isEmpty ? AuthSession.shared.storageKey() : sessionUserId
        let title = sessionListTitle()
        LocalChatSessions.saveSnapshot(
            userId: uid,
            sessionId: chatSessionId,
            snapshotJson: LocalChatSessions.encodeState(state),
            title: title,
            packId: state.packId,
            touchActivity: true
        )
    }

    private func recognizeOnEnter() async {
        recognizing = true
        defer { recognizing = false }
        state = AiChatLogic.beginTitleRecognition(state)
        guard let prepared = await AiChatSave.prepareAndRecognize(photoURLs: photoURLs) else {
            TopToastCenter.shared.showCapsule(AiChatLogic.recognizeFail)
            state = AiChatLogic.onFailed(state)
            return
        }
        state = AiChatLogic.afterFirstThought(state, packName: prepared.title)
    }

    private func save() async {
        saving = true
        defer { saving = false }
        let name = state.packName.isEmpty ? "未命名知识包" : state.packName
        let progress = AiChatSave.UploadProgress(uploadedPhotos)
        let result = await AiChatSave.save(
            photoURLs: displayPhotos,
            packName: name,
            existingPackId: state.packId,
            existingMaterialId: state.firstMaterialId,
            uploaded: uploadedPhotos,
            existingPackTitle: preparedPackTitle,
            progress: progress
        )
        uploadedPhotos = progress.uploaded
        // 标题已写回（即使之后上传或建作业失败），比较用的当前标题更新为写回后的名称。
        if let written = progress.writtenTitle { preparedPackTitle = written }
        guard let result else {
            state = AiChatLogic.onFailed(state)
            return
        }
        savedSuccessfully = true
        if AiChatLogic.shouldMarkFirstPackDone(fromFlow: fromFlow, savedSuccessfully: true) {
            firstPackMarked = await AiChatSave.markFirstPackDone()
        }
        state.packName = name
        state = AiChatLogic.onSaved(
            state,
            jobId: result.jobId,
            packId: result.packId,
            firstMaterialId: result.materialId,
            photoCount: min(displayPhotos.count, 5)
        )
        showGear = false
    }

    private func leave(toHome: Bool) {
        guard toHome else {
            onBack()
            return
        }
        guard !leaving else { return }
        leaving = true
        Task {
            // 保存成功时的标记若失败，离开首页前再试一次，保证再次打开 App 按已完成进入首页。
            if AiChatLogic.shouldMarkFirstPackDone(fromFlow: fromFlow, savedSuccessfully: savedSuccessfully), !firstPackMarked {
                firstPackMarked = await AiChatSave.markFirstPackDone()
            }
            onGoHome()
        }
    }

    private func retry() async {
        if retrying { return }
        if !AiChatLogic.canRetryExistingJob(state) {
            retrying = true
            defer { retrying = false }
            state = AiChatLogic.onRetry(state)
            await recognizeOnEnter()
            return
        }
        retrying = true
        defer { retrying = false }
        let mapReady = state.importMapReady
        state = AiChatLogic.onRetry(state)
        if mapReady { return }
        guard let jobId = await AiChatSave.retryImport(packId: state.packId, materialId: state.firstMaterialId) else {
            state = AiChatLogic.onFailed(state)
            return
        }
        state.jobId = jobId
        state.phase = .generatingCards
    }

    private func applyPracticeJob(_ state: AiChatState, _ job: AiChatSave.PracticeJobSnapshot) -> AiChatState {
        AiChatLogic.onPracticeJob(
            state,
            message: job.progressMessage,
            nodeCounts: job.nodeCounts,
            currentNodeTitle: job.currentNodeTitle,
            nodeIndex: job.nodeIndex,
            nodeTotal: job.nodeTotal
        )
    }

    private func pollIfNeeded() async {
        guard state.phase == .generatingCards, !state.jobId.isEmpty else { return }
        // New generation attempt: restart the elapsed clock and clear an earlier stop.
        practiceStartedAt = nil
        generationShownAt = Date()
        stopRequested = false
        stopping = false
        if !state.importMapReady {
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_200_000_000)
                guard let job = await AiChatSave.pollJob(jobId: state.jobId) else { continue }
                if job.status.contains("failed") {
                    state = AiChatLogic.onFailed(state)
                    return
                }
                if AiChatLogic.isImportMapReady(mapReady: job.mapReady, status: job.status) {
                    state.importMapReady = true
                    let outline = await AiChatSave.loadMapOutline(packId: state.packId)
                    state = AiChatLogic.onMapLoaded(state, chapters: outline.chapters, pointTitles: outline.points)
                    break
                }
            }
        }
        if Task.isCancelled { return }
        var practiceJobId = state.practiceJobId
        if practiceJobId.isEmpty {
            let targetCards: Int? = {
                if state.gear.targetCardsOn, let n = Int(state.gear.targetCards), n > 0 { return n }
                return nil
            }()
            guard let started = await AiChatSave.startPracticeGeneration(packId: state.packId, targetCards: targetCards) else {
                if Task.isCancelled { return }
                state = AiChatLogic.onFailed(state)
                return
            }
            practiceStartedAt = started.createdAt
            if AiChatLogic.isPracticeFailed(started.status) {
                state = AiChatLogic.onFailed(state)
                return
            }
            if AiChatLogic.shouldShowMap(started.status) {
                mapNodes = await AiChatSave.loadMapNodes(packId: state.packId)
                state = AiChatLogic.onMapReady(state)
                return
            }
            practiceJobId = started.jobId
            state.practiceJobId = practiceJobId
            state = applyPracticeJob(state, started)
            if stopRequested {
                stopRequested = false
                if let stopped = await AiChatSave.cancelPracticeGeneration(jobId: practiceJobId) {
                    if AiChatLogic.shouldShowMap(stopped.status) {
                        mapNodes = await AiChatSave.loadMapNodes(packId: state.packId)
                        state = AiChatLogic.onMapReady(state)
                    } else {
                        state = AiChatLogic.onFailed(state)
                    }
                    return
                }
                stopRequested = true
            }
        }
        while !Task.isCancelled {
            try? await Task.sleep(nanoseconds: 1_200_000_000)
            guard let polled = await AiChatSave.pollPracticeGeneration(jobId: practiceJobId) else { continue }
            if let created = polled.createdAt { practiceStartedAt = created }
            var job = polled
            state = applyPracticeJob(state, job)
            if stopRequested, !AiChatLogic.shouldShowMap(job.status), !AiChatLogic.isPracticeFailed(job.status) {
                guard let stopped = await AiChatSave.cancelPracticeGeneration(jobId: practiceJobId) else { continue }
                stopRequested = false
                job = stopped
            }
            if AiChatLogic.shouldShowMap(job.status) {
                mapNodes = await AiChatSave.loadMapNodes(packId: job.packId)
                state = AiChatLogic.onMapReady(state)
                return
            }
            if AiChatLogic.isPracticeFailed(job.status) {
                state = AiChatLogic.onFailed(state)
                return
            }
        }
    }


    private func rememberVersions(_ extra: String) {
        let base = state.packName.isEmpty ? (courseTitle.isEmpty ? "未命名知识包" : courseTitle) : state.packName
        var merged = versionNames
        for name in [base, extra] where !name.isEmpty {
            if !merged.contains(name) { merged.append(name) }
        }
        versionNames = merged
        if !chatSessionId.isEmpty { LocalChatSessions.saveVersionNames(sessionId: chatSessionId, names: merged) }
    }

    private func regenerateMemory(newVersion: Bool) async {
        if regenerating || saving { return }
        regenerating = true
        defer { regenerating = false }
        let photos = displayPhotos
        let base = state.packName.isEmpty ? "未命名知识包" : state.packName
        let names = versionNames + [base, preparedPackTitle] + courseRefs.map { $0.title }
        let nextName = newVersion ? AiChatLogic.nextVersionName(currentName: base, existingNames: names) : base
        let result: AiChatSave.SaveResult?
        if newVersion {
            result = await AiChatSave.save(photoURLs: photos, packName: nextName)
        } else {
            result = await AiChatSave.save(
                photoURLs: photos,
                packName: base,
                existingPackId: state.packId,
                existingMaterialId: state.firstMaterialId,
                uploaded: uploadedPhotos,
                existingPackTitle: preparedPackTitle
            )
        }
        guard let result else {
            TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)
            return
        }
        if newVersion {
            rememberVersions(nextName)
            state.packName = nextName
            uploadedPhotos = [:]
        }
        mapNodes = []
        state = AiChatLogic.onSaved(
            state,
            jobId: result.jobId,
            packId: result.packId,
            firstMaterialId: result.materialId,
            photoCount: min(photos.count, 5)
        )
    }

    private func regenerateCourse(newVersion: Bool) async {
        if regenerating || preparingCourse { return }
        regenerating = true
        defer { regenerating = false }
        let photos = displayPhotos
        let base = courseTitle.isEmpty ? (state.packName.isEmpty ? "未命名知识包" : state.packName) : courseTitle
        let names = versionNames + [base, state.packName] + courseRefs.map { $0.title }
        let token = await AuthSession.shared.validBearer("")
        if !newVersion {
            let oldCourseId = !activeCourseId.isEmpty ? activeCourseId : (courseState?.courseId ?? courseRefs.last?.courseId ?? "")
            let oldPackId = !activeCoursePackId.isEmpty ? activeCoursePackId : (!state.packId.isEmpty ? state.packId : lessonPackId)
            guard !oldCourseId.isEmpty, !oldPackId.isEmpty, !token.isEmpty else {
                TopToastCenter.shared.showCapsule(lessonPackId.isEmpty ? AiChatLogic.failGenerate : "生成失败")
                return
            }
            let result = await CourseRemote.regenerate(accessToken: token, packId: oldPackId, courseId: oldCourseId)
            guard result.ok, let content = result.content else {
                TopToastCenter.shared.showCapsule(lessonPackId.isEmpty ? AiChatLogic.failGenerate : "生成失败")
                return
            }
            let current = courseState ?? CourseLogic.initial(courseTitle: base)
            courseState = CourseLogic.bindContent(current, courseId: result.courseId.isEmpty ? oldCourseId : result.courseId, nodeId: result.nodeId, content: content, result: result)
            activeCourseId = result.courseId.isEmpty ? oldCourseId : result.courseId
            activeCoursePackId = oldPackId
            courseAccessToken = token
            if !lessonPackId.isEmpty { onBack() } else { showCourse = true }
            return
        }
        let nextName = AiChatLogic.nextVersionName(currentName: base, existingNames: names)
        let prepared = lessonPackId.isEmpty
            ? await AiChatSave.prepareCoursePack(photoURLs: photos, packName: nextName, existingPackId: "", uploaded: [:])
            : AiChatSave.CoursePackResult(packId: lessonPackId, uploaded: [:], allUploaded: true, firstMaterialId: "", titleWritten: false)
        guard prepared.allUploaded, !prepared.packId.isEmpty, !token.isEmpty else {
            TopToastCenter.shared.showCapsule(lessonPackId.isEmpty ? AiChatLogic.failGenerate : "生成失败")
            return
        }
        let ensured = lessonPackId.isEmpty
            ? await CourseRemote.ensure(accessToken: token, packId: prepared.packId, nodeId: "")
            : await CourseRemote.ensureNewVersion(accessToken: token, packId: prepared.packId, courseTitle: nextName)
        guard ensured.ok, !ensured.courseId.isEmpty else {
            TopToastCenter.shared.showCapsule(lessonPackId.isEmpty ? AiChatLogic.failGenerate : "生成失败")
            return
        }
        if !lessonPackId.isEmpty {
            onBack()
            return
        }
        rememberVersions(nextName)
        pendingCourseDisplayTitle = nextName
        let ref = LocalChatSessions.SessionCourseRef(courseId: ensured.courseId, packId: prepared.packId, title: nextName)
        courseRefs.removeAll { $0.courseId == ref.courseId }
        courseRefs.append(ref)
        if !chatSessionId.isEmpty { LocalChatSessions.saveCourseRefs(sessionId: chatSessionId, refs: courseRefs) }
        state = AiChatLogic.withCourseCard(state, courseId: ensured.courseId)
        activeCourseId = ensured.courseId
        activeCoursePackId = prepared.packId
        if let content = ensured.content {
            courseState = CourseLogic.bindContent(CourseLogic.initial(courseTitle: nextName), courseId: ensured.courseId, nodeId: ensured.nodeId, content: content, result: ensured)
        } else {
            courseState = CourseLogic.initial(courseTitle: nextName)
        }
        courseAccessToken = token
        showCourse = true
    }

    private func sendDraft() async {
        let text = draft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { return }
        draft = ""
        let thinkingId = UUID().uuidString
        state = AiChatLogic.appendBubbles(state, [
            AiChatBubble(id: UUID().uuidString, fromUser: true, text: text),
            AiChatBubble(id: thinkingId, fromUser: false, text: "", thinking: true),
        ])
        state.composerThinking = true
        let reply = await AiChatSave.aiReply(message: text, packId: state.packId)
        state.composerThinking = false
        state = AiChatLogic.replaceBubble(
            state,
            oldId: thinkingId,
            with: AiChatBubble(id: UUID().uuidString, fromUser: false, text: reply ?? AiChatLogic.failGenerate)
        )
    }
}

private struct AiChatImagePreview: View {
    let url: URL
    var onClose: () -> Void

    @State private var scale: CGFloat = 1
    @State private var baseScale: CGFloat = 1
    @State private var offset: CGSize = .zero
    @State private var baseOffset: CGSize = .zero

    var body: some View {
        ZStack(alignment: .topTrailing) {
            Color.black.ignoresSafeArea()
            if let data = try? Data(contentsOf: url), let ui = UIImage(data: data) {
                Image(uiImage: ui)
                    .resizable()
                    .scaledToFit()
                    .frame(maxWidth: .infinity)
                    .scaleEffect(scale)
                    .offset(offset)
                    .gesture(
                        SimultaneousGesture(
                            MagnificationGesture()
                                .onChanged { value in
                                    scale = max(1, min(5, baseScale * value))
                                }
                                .onEnded { _ in
                                    baseScale = scale
                                    if scale <= 1 {
                                        offset = .zero
                                        baseOffset = .zero
                                    }
                                },
                            DragGesture()
                                .onChanged { value in
                                    if scale > 1 {
                                        offset = CGSize(
                                            width: baseOffset.width + value.translation.width,
                                            height: baseOffset.height + value.translation.height
                                        )
                                    }
                                }
                                .onEnded { _ in
                                    baseOffset = offset
                                }
                        )
                    )
            }
            CircleIconButton(scale: 1, action: onClose) {
                CircleIconMark(kind: .Close)
            }
            .padding(.top, 16)
            .padding(.trailing, 16)
        }
    }
}

struct IdentifiedURL: Identifiable {
    let url: URL
    var id: String { url.absoluteString }
}

private func chatKeyboardOverlap(pageBottom: CGFloat, keyboard: CGRect) -> CGFloat {
    if keyboard.isNull || keyboard.isEmpty || pageBottom <= 0 { return 0 }
    let keyboardTop = keyboard.minY
    if keyboardTop >= pageBottom - 0.5 { return 0 }
    return max(0, pageBottom - keyboardTop)
}
