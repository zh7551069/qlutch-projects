import SwiftUI
import UIKit
import ImageIO

struct CourseFlowView: View {
    var accessToken: String = ""
    var packId: String = ""
    var nodeId: String = ""
    let courseTitle: String
    let scale: CGFloat
    var onClose: () -> Void
    var fromChatEntry: Bool = true
    /// 聊天和首页接着学把课程页铺进安全区外。只有这两处的课程加载页要把公共 loading 页放回安全区。
    /// 知识包私教没有这层忽略，保持默认 false，避免重复留白。
    var restoreLoadingSafeArea: Bool = false
    var onDeleted: () -> Void = {}
    var onFinishedGoHome: (() -> Void)? = nil
    @State private var streakReminderSnap: StreakSnapshot? = nil
    // 课程进度由聊天页持有，关闭课程不丢进度。
    @Binding var state: CourseState
    @FocusState private var askFocused: Bool
    @State private var pendingAnswerKey: String? = nil
    @State private var outlineScrollY: CGFloat = 0
    @State private var explainScrollY: CGFloat = 0
    @State private var explainTopBarHeight: CGFloat = 0
    @State private var explainBottomBarHeight: CGFloat = 0
    @State private var explainAtBottom = false
    @State private var explainRawAtBottom = false
    @State private var explainUnderHeader = false
    @State private var explainAskOpen = false
    @State private var explainUserScrolling = false
    @State private var explainScrollPosition = ScrollPosition()
    private var explainChipsShown: Bool { explainAtBottom }

    init(courseTitle: String, scale: CGFloat, state: Binding<CourseState>, onClose: @escaping () -> Void, accessToken: String = "", packId: String = "", nodeId: String = "", fromChatEntry: Bool = true, restoreLoadingSafeArea: Bool = false, onDeleted: @escaping () -> Void = {}, onFinishedGoHome: (() -> Void)? = nil) {
        self.courseTitle = courseTitle
        self.scale = scale
        self._state = state
        self.onClose = onClose
        self.accessToken = accessToken
        self.packId = packId
        self.nodeId = nodeId
        self.fromChatEntry = fromChatEntry
        self.restoreLoadingSafeArea = restoreLoadingSafeArea
        self.onDeleted = onDeleted
        self.onFinishedGoHome = onFinishedGoHome
    }

    private let theme = Color(red: 108/255, green: 92/255, blue: 231/255)
    private var contentBg: Color { QlutchDarkTheme.page(Color(red: 1, green: 1, blue: 254/255)) }
    private let ink = Color(red: 15/255, green: 23/255, blue: 42/255)
    private let muted = Color(red: 100/255, green: 116/255, blue: 139/255)
    private let lavender = Color(red: 244/255, green: 240/255, blue: 1)
    private let wrongFill = Color(red: 252/255, green: 196/255, blue: 205/255)
    private let wrongText = Color(red: 178/255, green: 58/255, blue: 82/255)
    private let correctFill = Color(red: 216/255, green: 248/255, blue: 239/255)
    private let correctStroke = Color(red: 0, green: 191/255, blue: 166/255)
    private let correctText = Color(red: 0, green: 125/255, blue: 104/255)
    private var pageGray: Color { QlutchDarkTheme.page(Color(red: 243/255, green: 244/255, blue: 248/255)) }
    private let cardLine = Color(red: 230/255, green: 231/255, blue: 233/255)

    private var themeColor: Color {
        let hex = state.accentColor.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var int: UInt64 = 0
        Scanner(string: hex).scanHexInt64(&int)
        guard hex.count == 6 else { return theme }
        let r = Double((int >> 16) & 0xFF) / 255
        let g = Double((int >> 8) & 0xFF) / 255
        let b = Double(int & 0xFF) / 255
        return Color(red: r, green: g, blue: b)
    }

    var body: some View {
        ZStack {
            courseMainBody
            if let snap = streakReminderSnap {
                StreakReminderPage(
                    streakCount: snap.streakCount,
                    tier: snap.pendingUpgradeTier.isEmpty ? snap.currentTier : snap.pendingUpgradeTier,
                    weekDays: StreakCalendarLayout.utcWeekDays(days: snap.days, practiceDay: snap.practiceDay),
                    practiceDay: snap.practiceDay,
                    onContinue: {
                        Task { await StreakRemote.ackUpgrade(accessToken: accessToken, roundId: state.courseId) }
                        streakReminderSnap = nil
                        (onFinishedGoHome ?? onClose)()
                    }
                )
                .background(QlutchDarkTheme.surface(Color.white).ignoresSafeArea())
            }
        }
        .onChange(of: state.courseFinished) { _, finished in
            // courseFinished flips only after last-screen Continue.
            guard finished else { return }
            Task {
                let roundId = state.courseId
                let got = await StreakRemote.get(accessToken: accessToken, roundId: roundId)
                let snap = got?.snapshot
                if StreakCalendarLayout.shouldShowReminder(snapshot: snap, roundId: roundId) {
                    await MainActor.run { streakReminderSnap = snap }
                } else {
                    await MainActor.run { (onFinishedGoHome ?? onClose)() }
                }
            }
        }
    }

    @ViewBuilder private var courseMainBody: some View {
        let purple = ![.outlineGenerating, .outlineDone, .courseLoading].contains(state.screen)
        ZStack {
            (purple ? themeColor : pageGray).ignoresSafeArea()
            switch state.screen {
            case .outlineGenerating, .outlineDone: outline
            default: lesson
            }
        }
        .task(id: accessToken) {
            while !Task.isCancelled {
                let day = RewardDayTextPending.pendingDay(accountKey: accessToken)
                if !day.isEmpty {
                    let ok = await CourseRemote.confirmRewardDayTextShown(accessToken: accessToken, practiceDay: day)
                    if ok { RewardDayTextPending.clear(accountKey: accessToken, practiceDay: day) }
                }
                try? await Task.sleep(nanoseconds: 3_000_000_000)
            }
        }
        .task(id: state.screen) {
            if state.screen == .outlineGenerating {
                if !accessToken.isEmpty && !packId.isEmpty && state.remoteSteps.isEmpty {
                        // 上次失败后 loadError 非空，点被隐藏。聊天页再次进入并重新请求时先清掉，请求期间重新播放动效。
                        // loadError 不在 .task(id:) 里，清空不会取消或重发请求。
                        if !state.loadError.isEmpty {
                            state.loadError = ""
                        }
                        let result = await CourseRemote.ensure(accessToken: accessToken, packId: packId, nodeId: nodeId)
                        if result.ok, let content = result.content {
                            state = CourseLogic.bindContent(state, courseId: result.courseId, nodeId: result.nodeId, content: content, result: result)
                        } else {
                            state.loadError = result.message
                            // 生成失败：用已有顶部胶囊提示，大纲页的标题和黑点不改，保留返回。
                            TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)
                        }
                    }
                    // 没有登录或知识包时不展示样例大纲，停在大纲生成中，保留返回。
            } else if state.screen == .courseLoading {
                try? await Task.sleep(nanoseconds: 700_000_000)
                state = CourseLogic.afterCourseLoaded(state)
            }
        }
    }

    private var outline: some View {
      Group {
        if state.screen == .outlineGenerating {
        // 生成中页面与 5bccd908 一致。
        ZStack(alignment: .topTrailing) {
            VStack(alignment: .leading, spacing: 12 * scale) {
                HStack {
                    let generating = state.screen == .outlineGenerating
                    if generating {
                        CircleIconButton(showEdge: false, action: onClose) { HeaderBackChevron(scale: scale) }
                    } else {
                        CircleIconButton(action: onClose) { CircleIconMark(kind: .Close) }
                    }
                    Text(generating ? "课程内容" : "课程").font(.system(size: 17 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink)).frame(maxWidth: .infinity)
                    CircleIconButton(showEdge: false, action: {
                        if !generating {
                            state.showMoreMenu.toggle()
                            state.showDeleteConfirm = false
                        }
                    }) {
                        PackMoreDots(tint: QlutchDarkTheme.ink(ink), dot: 3.8 * scale, pitch: 5.9 * scale)
                            .frame(width: 28 * scale, height: 28 * scale)
                    }
                }
                HStack(alignment: .center, spacing: 8 * scale) {
                    Text(state.courseTitle).font(.system(size: 26 * scale, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                    if state.screen == .outlineGenerating {
                        // 生成中与 5bccd908 一致：标题旁铅笔空点按，不进入编辑。
                        CircleIconButton(style: .Ghost, diameter: 28, showEdge: false, iconSize: 16, action: {}) {
                            CircleIconMark(kind: .Edit, tint: QlutchDarkTheme.muted(muted))
                        }
                    } else {
                        CircleIconButton(style: .Ghost, diameter: 28, showEdge: false, iconSize: 16, action: {
                            if state.editingOutline { state.editingOutline = false }
                            else { state = CourseLogic.toggleEditOutline(state) }
                        }) {
                            CircleIconMark(kind: state.editingOutline ? .Close : .Edit, tint: QlutchDarkTheme.muted(muted))
                        }
                    }
                }
                if state.screen == .outlineGenerating {
                    if state.loadError.isEmpty {
                        PublicMorphLoading(scale: scale, color: QlutchDarkTheme.ink(ink))
                    } else {
                        Color.clear.frame(width: 16 * scale, height: 16 * scale)
                    }
                    Spacer()
                }
            }
            .padding(.horizontal, 16 * scale)
            .background(QlutchDarkTheme.surface(Color.white).ignoresSafeArea())
        }
        } else {
        // 章节页（OutlineDone）：课程标题和铅笔放进滚动内容，向上滑进固定页头一带时按 Bridge 帧 02 变淡为 rgb(217,219,224)。
        let titleFade = Double(min(max(outlineScrollY / (72 * scale), 0), 1))
        let titleStart = QlutchDarkTheme.active ? (247.0, 248.0, 255.0) : (15.0, 23.0, 42.0)
        let titleColor = Color(red: (titleStart.0 + (217 - titleStart.0) * titleFade) / 255, green: (titleStart.1 + (219 - titleStart.1) * titleFade) / 255, blue: (titleStart.2 + (224 - titleStart.2) * titleFade) / 255)
        ZStack(alignment: .topTrailing) {
            VStack(alignment: .leading, spacing: 12 * scale) {
                ScrollView {
                    VStack(alignment: .leading, spacing: 10 * scale) {
                        Color.clear.frame(height: 52 * scale)
                        HStack(alignment: .center, spacing: 8 * scale) {
                            Text(state.courseTitle).font(.system(size: 26 * scale, weight: .bold)).foregroundStyle(titleColor)
                            CircleIconButton(style: .Ghost, diameter: 28, showEdge: false, iconSize: 16, action: {
                                if state.editingOutline { state.editingOutline = false }
                                else { state = CourseLogic.toggleEditOutline(state) }
                            }) {
                                CircleIconMark(kind: state.editingOutline ? .Close : .Edit, tint: QlutchDarkTheme.muted(muted))
                            }
                        }
                        Color.clear.frame(height: 6 * scale)
                            ForEach(CourseLogic.outlineVisibleSteps(state), id: \.originalIndex) { step in
                                let checked = !state.uncheckedOriginalIndexes.contains(step.originalIndex)
                                Button {
                                    if state.editingOutline {
                                        state = CourseLogic.toggleStepChecked(state, originalIndex: step.originalIndex)
                                    } else {
                                        state = CourseLogic.openStepFromOutline(state, originalIndex: step.originalIndex)
                                    }
                                } label: {
                                    HStack {
                                        VStack(alignment: .leading, spacing: 4 * scale) {
                                            Text("步骤 \(step.index)").font(.system(size: 13 * scale, weight: .semibold)).foregroundStyle(themeColor)
                                            Text(step.title).font(.system(size: 16 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                                        }
                                        Spacer()
                                        if state.editingOutline {
                                            ZStack {
                                                RoundedRectangle(cornerRadius: 6 * scale)
                                                    .fill(checked ? themeColor : QlutchDarkTheme.surface(Color.white))
                                                    .overlay(RoundedRectangle(cornerRadius: 6 * scale).stroke(checked ? themeColor : QlutchDarkTheme.border(cardLine), lineWidth: 1.5))
                                                    .frame(width: 22 * scale, height: 22 * scale)
                                                if checked {
                                                    Text("✓").font(.system(size: 13 * scale, weight: .bold)).foregroundStyle(.white)
                                                }
                                            }
                                        } else {
                                            Image(systemName: "chevron.right").foregroundStyle(QlutchDarkTheme.muted(muted))
                                        }
                                    }
                                    .padding(14 * scale)
                                    .background(
                                        RoundedRectangle(cornerRadius: 14 * scale)
                                            .stroke(state.editingOutline ? themeColor : QlutchDarkTheme.border(cardLine), lineWidth: state.editingOutline ? 2 : 1)
                                            .background(RoundedRectangle(cornerRadius: 14 * scale).fill(QlutchDarkTheme.surface(Color.white)))
                                    )
                                }
                                .buttonStyle(.plain)
                            }
                            if CourseLogic.remainingHiddenCount(state) > 0 {
                                ActionButton(type: .Secondary, label: "还有 \(CourseLogic.remainingHiddenCount(state)) 步", scale: scale, widthPx: nil, action: {
                                    state = CourseLogic.expandOutline(state)
                                })
                            }
                            ActionButton(type: .Secondary, label: "重新生成", scale: scale, widthPx: nil, action: {
                                Task { await regenerateCourse() }
                            })
                        }
                    }
                .onScrollGeometryChange(for: CGFloat.self) { geo in geo.contentOffset.y + geo.contentInsets.top } action: { _, y in outlineScrollY = y }
                    ActionButton(
                        type: .Primary,
                        label: "开始课程",
                        enabled: CourseLogic.canStartCourse(state),
                        scale: scale,
                        widthPx: nil,
                        action: { Task { await startCourseTapped() } }
                    )
                }
            }
            .padding(.horizontal, 16 * scale)
            .background(QlutchDarkTheme.surface(Color.white).ignoresSafeArea())
            VStack(alignment: .leading, spacing: 0) {
                    HStack {
                        let generating = state.screen == .outlineGenerating
                        CircleIconButton(action: onClose) { CircleIconMark(kind: .Close) }
                        Text("课程").font(.system(size: 17 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink)).frame(maxWidth: .infinity)
                        CircleIconButton(showEdge: false, action: {
                            if true {
                                state.showMoreMenu.toggle()
                                state.showDeleteConfirm = false
                            }
                        }) {
                            PackMoreDots(tint: QlutchDarkTheme.ink(ink), dot: 3.8 * scale, pitch: 5.9 * scale)
                                .frame(width: 28 * scale, height: 28 * scale)
                        }
                    }
            }
            .padding(.horizontal, 16 * scale)
            .frame(maxWidth: .infinity, alignment: .topLeading)
            .background(QlutchDarkTheme.surface(Color.white).ignoresSafeArea(edges: .top))


            if state.showMoreMenu && state.screen != .outlineGenerating {
                Color.black.opacity(0.4).ignoresSafeArea().onTapGesture { state.showMoreMenu = false }
                VStack(alignment: .leading, spacing: 0) {
                    Button {
                        state.showMoreMenu = false
                        state.showDeleteConfirm = true
                    } label: {
                        HStack {
                            Text("删除会话").font(.system(size: 15 * scale, weight: .semibold)).foregroundStyle(Color(red: 225/255, green: 29/255, blue: 72/255))
                            Spacer()
                            Image(systemName: "trash").foregroundStyle(Color(red: 225/255, green: 29/255, blue: 72/255))
                        }
                        .padding(.horizontal, 16 * scale)
                        .padding(.vertical, 14 * scale)
                        .frame(minWidth: 160 * scale)
                    }
                    .buttonStyle(.plain)
                }
                .background(RoundedRectangle(cornerRadius: 14 * scale).fill(QlutchDarkTheme.surface(Color.white)).overlay(RoundedRectangle(cornerRadius: 14 * scale).stroke(QlutchDarkTheme.border(cardLine))))
                .padding(.top, 52 * scale)
                .padding(.trailing, 16 * scale)
            }
        }
      }
        .confirmationDialog("删除这个会话？课程内容会一起删除，删除后无法恢复。", isPresented: Binding(
                get: { state.showDeleteConfirm && state.screen != .outlineGenerating },
                set: { state.showDeleteConfirm = $0 }
            ), titleVisibility: .visible) {
            Button("删除", role: .destructive) { Task { await deleteCourse() } }
            Button("取消", role: .cancel) {}
        }
    }

    private func regenerateCourse() async {
        guard !accessToken.isEmpty, !packId.isEmpty, !state.courseId.isEmpty else { return }
        let keepAccent = state.accentColor
        state.screen = .outlineGenerating
        state.loadError = ""
        state.remoteSteps = []
        state.outlineExpanded = false
        state.editingOutline = false
        let result = await CourseRemote.regenerate(accessToken: accessToken, packId: packId, courseId: state.courseId)
        if result.ok, let content = result.content {
            var next = CourseLogic.bindContent(state, courseId: result.courseId.isEmpty ? state.courseId : result.courseId, nodeId: result.nodeId.isEmpty ? state.nodeId : result.nodeId, content: content, result: result)
            next.accentColor = keepAccent.isEmpty ? next.accentColor : keepAccent
            next.deletedOriginalIndexes = []
            next.learnedExplains = []
            next.practicedQuestions = []
            next.courseXp = 0
            next.xp = 0
            state = next
        } else {
            state.loadError = result.message.isEmpty ? "生成失败，请重试" : result.message
            TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)
        }
    }

    private func startCourseTapped() async {
        guard CourseLogic.canStartCourse(state) else { return }
        var next = state
        if state.editingOutline && !state.uncheckedOriginalIndexes.isEmpty {
            let committed = CourseLogic.commitOutlineDeletes(state)
            let saved = await CourseRemote.saveDeletedSteps(accessToken: accessToken, packId: packId, courseId: state.courseId, indexes: Array(committed.deletedOriginalIndexes))
            guard saved.ok else {
                TopToastCenter.shared.showCapsule("保存失败，请稍后再试")
                return
            }
            next = committed
        } else if state.editingOutline {
            next.editingOutline = false
        }
        state = CourseLogic.startCourse(next)
    }



    private func saveLearnedProgress(_ next: CourseState) async {
        guard !accessToken.isEmpty, !packId.isEmpty, !next.courseId.isEmpty else { return }
        // 保存失败不回退已经显示的进度。
        _ = await CourseRemote.saveProgress(
            accessToken: accessToken,
            packId: packId,
            courseId: next.courseId,
            learned: Array(next.learnedExplains),
            practiced: Array(next.practicedQuestions),
            courseXp: next.courseXp,
            combo: next.combo,
            maxCombo: next.maxCombo,
            yellowHearts: next.yellowHearts
        )
    }

    private func requestHint() async {
        if accessToken.isEmpty || packId.isEmpty || state.courseId.isEmpty {
            state = CourseLogic.openHint(state)
            return
        }
        let result = await CourseRemote.hint(
            accessToken: accessToken,
            packId: packId,
            courseId: state.courseId,
            stepIndex: state.stepIndex,
            questionIndex: state.questionIndex
        )
        guard result.ok else {
            TopToastCenter.shared.showCapsule(result.message.isEmpty ? "提示失败" : result.message)
            return
        }
        PracticeSound.play("hint_reveal")
        var next = state
        next.hintRemaining = result.hintRemaining
        next.hintInventory = result.hintInventory
        next.keys = result.hintRemaining + result.hintInventory
        next.screen = .hint
        if !result.removeOptionId.isEmpty {
            next.eliminatedOptionIds.insert(result.removeOptionId)
        }
        if !result.answerFirstLetter.isEmpty {
            next.hintLetter = result.answerFirstLetter
        }
        state = next
    }

    private func requestShowAnswer() async {
        if accessToken.isEmpty || packId.isEmpty || state.courseId.isEmpty {
            state = CourseLogic.openShowAnswer(state)
            return
        }
        let result = await CourseRemote.answer(
            accessToken: accessToken,
            packId: packId,
            courseId: state.courseId,
            stepIndex: state.stepIndex,
            questionIndex: state.questionIndex,
            selectedId: "",
            showAnswer: true
        )
        guard result.ok else {
            TopToastCenter.shared.showCapsule(result.message.isEmpty ? "显示答案失败" : result.message)
            return
        }
        let correctId = CourseLogic.currentQuestion(state).choices.first { $0.correct }?.id ?? ""
        state = CourseLogic.applyAnswerRemote(
            state,
            selectedId: correctId,
            correct: true,
            xpDelta: result.xpDelta,
            coinsDelta: result.coinsDelta,
            combo: result.combo,
            maxCombo: result.maxCombo,
            courseXp: result.courseXp,
            focusRemaining: result.focusRemaining,
            yellowHearts: result.yellowHeartCount,
            hintRemaining: result.hintRemaining, hintInventory: result.hintInventory,
            checkIn: result.checkIn,
            eggDropped: result.eggDropped,
            focusExhausted: result.focusExhausted,
            alreadySettled: result.alreadySettled,
            showAnswer: true
        )
    }

    private func answerChoice(_ selectedId: String) async {
        let answerKey = "step:\(state.stepIndex):q:\(state.questionIndex)"
        if pendingAnswerKey == answerKey { return }
        if accessToken.isEmpty || packId.isEmpty || state.courseId.isEmpty {
            let next = CourseLogic.selectChoice(state, id: selectedId)
            if next.screen == .quizCorrectReward {
                PracticeSound.play("correct")
            } else if next.screen == .quizWrong {
                PracticeSound.play("wrong")
                await PracticeSound.vibrateWrong()
            }
            var offline = next
            offline.rewardAwaitingSettlement = false
            offline.rewardSettlementReady = false
            state = offline
            return
        }
        let beforeAnswer = state
        let shown = CourseLogic.applyLocalAnswerFeedback(state, id: selectedId)
        if shown == state { return }
        let localCorrect = shown.screen == .quizCorrectReward
        if CourseLogic.isMultiPartialCorrect(before: beforeAnswer, after: shown) {
            PracticeSound.play("multi_partial")
        } else if localCorrect {
            PracticeSound.play("correct")
        } else {
            PracticeSound.play("wrong")
            await PracticeSound.vibrateWrong()
        }
        let sentStep = state.stepIndex
        let sentQuestion = state.questionIndex
        let sentCourse = state.courseId
        var shownReward = shown
        if shown.screen == .quizCorrectReward {
            shownReward.rewardAwaitingSettlement = true
            shownReward.rewardSettlementReady = false
        } else {
            shownReward.rewardAwaitingSettlement = false
            shownReward.rewardSettlementReady = false
        }
        state = shownReward
        if !CourseLogic.shouldSettleAnswer(shown) {
            return
        }
        pendingAnswerKey = answerKey
        let result = await CourseRemote.answer(
            accessToken: accessToken,
            packId: packId,
            courseId: sentCourse,
            stepIndex: sentStep,
            questionIndex: sentQuestion,
            selectedId: selectedId,
            showAnswer: false
        )
        if pendingAnswerKey == answerKey { pendingAnswerKey = nil }
        guard result.ok else {
            TopToastCenter.shared.showCapsule(result.message.isEmpty ? "答题失败" : result.message)
            state.rewardAwaitingSettlement = false
            state.rewardSettlementReady = false
            return
        }
        let stillOnQuestion = state.stepIndex == sentStep && state.questionIndex == sentQuestion &&
            [.quiz, .quizWrong, .quizCorrectReward, .quizExplained, .hint, .showAnswer, .explainWhy].contains(state.screen)
        if stillOnQuestion && localCorrect && PublicRewardCardFactory.comboBreakpoint(result.combo) {
            PracticeSound.play("combo")
        }
        state = CourseLogic.applyAnswerSettlement(
            state,
            stepIndex: sentStep,
            questionIndex: sentQuestion,
            selectedId: selectedId,
            correct: localCorrect,
            xpDelta: result.xpDelta,
            coinsDelta: result.coinsDelta,
            combo: result.combo,
            maxCombo: result.maxCombo,
            courseXp: result.courseXp,
            focusRemaining: result.focusRemaining,
            yellowHearts: result.yellowHeartCount,
            hintRemaining: result.hintRemaining, hintInventory: result.hintInventory,
            checkIn: result.checkIn,
            eggDropped: result.eggDropped,
            focusExhausted: result.focusExhausted,
            yellowDropped: result.yellowDropped,
            streakDayCount: result.streakDayCount,
            practiceDay: result.practiceDay,
            streakDayTextShown: result.streakDayTextShown
        )
    }

    private func deleteCourse() async {
        guard !accessToken.isEmpty, !packId.isEmpty, !state.courseId.isEmpty else { return }
        let result = await CourseRemote.delete(accessToken: accessToken, packId: packId, courseId: state.courseId)
        if result.ok {
            onDeleted()
        } else {
            TopToastCenter.shared.showCapsule(result.message.isEmpty ? "删除失败" : result.message)
        }
    }

    private var lesson: some View {
        ZStack {
            if state.screen == .courseLoading {
                courseLoadingPage
            } else if CourseLogic.isConversation(state.screen) {
                conversation
            } else if state.screen == .stepExplain {
                explainShell
            } else {
                courseShell
            }
            ShareFlowHost()
            if state.showStepPicker {
                stepPickerOverlay
            }
            if state.focusExhausted {
                courseFocusSheet
            }
            if state.screen == .quizCorrectReward {
                courseRewardOverlay
            }
        }
    }

    @ViewBuilder private var courseLoadingPage: some View {
        let page = PublicReadingLoadingPage(loadingText: "加载中", onBack: onClose)
        if restoreLoadingSafeArea {
            let insets = Self.keyWindowSafeAreaInsets()
            ZStack {
                QlutchTone.page.ignoresSafeArea()
                page
                    .padding(.top, insets.top)
                    .padding(.bottom, insets.bottom)
            }
        } else {
            page
        }
    }

    private static func keyWindowSafeAreaInsets() -> UIEdgeInsets {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let window = scenes.flatMap(\.windows).first(where: \.isKeyWindow) ?? scenes.first?.windows.first
        return window?.safeAreaInsets ?? .zero
    }

    @ViewBuilder
    private var courseRewardOverlay: some View {
        if state.rewardAwaitingSettlement {
            // 结算成功前不出小鸡或小蓝鲸，也不提前关掉答对奖励屏。
            Color.clear
        } else if !state.rewardSettlementReady {
            Color.clear.onAppear {
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) {
                    if !state.rewardAwaitingSettlement && !state.rewardSettlementReady {
                        state = CourseLogic.dismissReward(state)
                    }
                }
            }
        } else {
            let practiceDay = state.rewardPracticeDay
            let dayTextAlreadyShown = state.rewardStreakDayTextShown ||
                RewardDayTextPending.has(accountKey: accessToken, practiceDay: practiceDay)
            let spec = PublicRewardCardFactory.fromPracticeSignals(
                combo: state.rewardCombo,
                yellowDropped: state.rewardYellowDropped,
                checkIn: state.rewardShowCheckIn,
                eggDropped: state.rewardShowEgg,
                xpDelta: state.lastXpGain,
                coinsDelta: state.lastCoinsGain,
                streakDayCount: state.rewardStreakDayCount,
                dayTextAlreadyShown: dayTextAlreadyShown
            )
            if let spec {
                PublicRewardCardOverlay(spec: spec, reduceMotion: false) {
                    state = CourseLogic.dismissReward(state)
                }
                .task(id: "\(practiceDay)-\(accessToken)-\(state.rewardCombo)-\(state.rewardShowEgg)") {
                    let isCheckInCard = !state.rewardShowEgg && !PublicRewardCardFactory.comboBreakpoint(state.rewardCombo)
                    guard isCheckInCard, !practiceDay.isEmpty else { return }
                    if !dayTextAlreadyShown {
                        RewardDayTextPending.save(accountKey: accessToken, practiceDay: practiceDay)
                    }
                    let ok = await CourseRemote.confirmRewardDayTextShown(accessToken: accessToken, practiceDay: practiceDay)
                    if ok { RewardDayTextPending.clear(accountKey: accessToken, practiceDay: practiceDay) }
                }
            } else {
                Color.clear.onAppear {
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) {
                        state = CourseLogic.dismissReward(state)
                    }
                }
            }
        }
    }


    private var stepPickerOverlay: some View {
        ZStack(alignment: .bottom) {
            Color.black.opacity(0.4).ignoresSafeArea().onTapGesture { state.showStepPicker = false }
            VStack(alignment: .leading, spacing: 12 * scale) {
                HStack {
                    Text("课程").font(.system(size: 17 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink)).frame(maxWidth: .infinity)
                    CircleIconButton(action: { state.showStepPicker = false }) { CircleIconMark(kind: .Close) }
                }
                Text("课程").font(.system(size: 12 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.muted(muted))
                Text(state.courseTitle).font(.system(size: 16 * scale, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                ScrollView {
                    VStack(spacing: 8 * scale) {
                        ForEach(CourseLogic.outlineStepsFor(state), id: \.originalIndex) { step in
                            let learned = state.learnedExplains.contains("step:\(step.originalIndex)")
                            let current = step.originalIndex == state.stepIndex
                            Button {
                                if current && state.screen == .stepExplain {
                                    state.showStepPicker = false
                                } else {
                                    state = CourseLogic.openStepFromOutline(state, originalIndex: step.originalIndex)
                                    state.showStepPicker = false
                                }
                            } label: {
                                HStack {
                                    VStack(alignment: .leading, spacing: 2 * scale) {
                                        Text("步骤 \(step.index)").font(.system(size: 12 * scale, weight: .semibold)).foregroundStyle(themeColor)
                                        Text(step.title).font(.system(size: 15 * scale, weight: .semibold)).foregroundStyle((learned || current) ? ink : QlutchDarkTheme.ink(ink))
                                    }
                                    Spacer()
                                    if learned {
                                        Text("✓").font(.system(size: 16 * scale, weight: .bold))
                                            .foregroundStyle(Color(red: 0, green: 191/255, blue: 166/255))
                                    } else if !current {
                                        Image(systemName: "chevron.right").foregroundStyle(QlutchDarkTheme.muted(muted))
                                    }
                                }
                                .padding(12 * scale)
                                .background(
                                    RoundedRectangle(cornerRadius: 14 * scale)
                                        .fill(learned ? Color(red: 232/255, green: 248/255, blue: 242/255) : (current ? Color(red: 241/255, green: 243/255, blue: 249/255) : QlutchDarkTheme.surface(Color.white)))
                                        .overlay(
                                            RoundedRectangle(cornerRadius: 14 * scale)
                                                .stroke(learned ? Color(red: 0, green: 191/255, blue: 166/255) : (current ? Color.clear : QlutchDarkTheme.border(cardLine)))
                                        )
                                )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
                .frame(maxHeight: 420 * scale)
            }
            .padding(16 * scale)
            .background(
                UnevenRoundedRectangle(cornerRadii: .init(topLeading: 22 * scale, bottomLeading: 0, bottomTrailing: 0, topTrailing: 22 * scale))
                    .fill(QlutchDarkTheme.surface(Color.white))
            )
        }
    }

    private var courseFocusSheet: some View {
        PublicSheet(
            onDismiss: { state.focusExhausted = false },
            onClose: { state.focusExhausted = false },
            title: AnyView(Text(PracticeRules.focusTitle).font(qlutchFont("NotoSansSC-SemiBold", 18)))
        ) {
            VStack(spacing: 12) {
                Text("0").font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 55/255, green: 65/255, blue: 81/255)))
                Text(PracticeRules.cooldown).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
                ZStack(alignment: .leading) {
                    Capsule().fill(Color(red: 229/255, green: 231/255, blue: 235/255)).frame(height: 8)
                    Capsule().fill(Color(red: 248/255, green: 90/255, blue: 90/255)).frame(width: 100, height: 8)
                }
                .frame(maxWidth: .infinity)
                .padding(.horizontal, 24)
                Text("开通VIP，进入无限制专注心模式")
                    .font(qlutchFont("NotoSansSC-Regular", 12))
                    .foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
                Button(action: { state.focusExhausted = false }) {
                    Text(PracticeRules.skipCoins)
                        .font(qlutchFont("NotoSansSC-SemiBold", 14))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                        .frame(maxWidth: .infinity).frame(height: 52)
                        .background(Capsule().fill(QlutchDarkTheme.surface(Color.white)).overlay(Capsule().stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 242/255)), lineWidth: 1.5)))
                }
                .buttonStyle(.plain)
                Button(action: { state.focusExhausted = false }) {
                    Text(PracticeRules.openVip)
                        .font(qlutchFont("NotoSansSC-SemiBold", 14))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity).frame(height: 52)
                        .background(Capsule().fill(Color(red: 108/255, green: 92/255, blue: 231/255)))
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var courseShell: some View {
        return VStack(spacing: 0) {
            topBar()
            statsCapsule.padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
            VStack(spacing: 0) {
                quizBody
                bottomBar
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(contentBg.clipShape(UnevenRoundedRectangle(cornerRadii: .init(topLeading: 22 * scale, bottomLeading: 0, bottomTrailing: 0, topTrailing: 22 * scale))))
        }
    }

    /// 讲解页：奖励胶囊随内容滚动。滚到固定页头下用知识包详情首页渐变；真正滑到底才出追问按钮并隐藏奖励。
    private var explainShell: some View {
        let pageHeaderBg = Color(red: 249/255, green: 250/255, blue: 252/255)
        return GeometryReader { outer in
            ZStack(alignment: .top) {
                VStack(spacing: 0) {
                    ScrollView {
                        VStack(spacing: 0) {
                            Color.clear.frame(height: explainTopBarHeight)
                            if !explainAtBottom {
                                statsCapsule
                                    .padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
                            } else {
                                Color.clear.frame(height: 12 * scale)
                            }
                            VStack(spacing: 0) {
                                stepExplain
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .frame(minHeight: max(0, outer.size.height - explainTopBarHeight - explainBottomBarHeight), alignment: .top)
                            .background(contentBg.clipShape(UnevenRoundedRectangle(cornerRadii: .init(topLeading: 22 * scale, bottomLeading: 0, bottomTrailing: 0, topTrailing: 22 * scale))))
                        }
                    }
                    .onScrollGeometryChange(for: Int.self) { geo in
                        let offset = geo.contentOffset.y + geo.contentInsets.top
                        let maxOffset = geo.contentSize.height - geo.containerSize.height + geo.contentInsets.bottom
                        let atBottom = maxOffset > 1 && maxOffset - offset <= 1
                        let underHeader = offset > 1
                        return (atBottom ? 1 : 0) | (underHeader ? 2 : 0)
                    } action: { _, flags in
                        let atBottom = (flags & 1) != 0
                        explainUnderHeader = (flags & 2) != 0
                        explainRawAtBottom = atBottom
                        if atBottom {
                            explainAtBottom = true
                        } else if explainUserScrolling {
                            explainAtBottom = false
                        }
                    }
                    .onScrollPhaseChange { oldPhase, phase in
                        let userScrolling = phase == .interacting || phase == .tracking || phase == .decelerating
                        explainUserScrolling = userScrolling
                        if phase == .idle && oldPhase != .idle && !explainRawAtBottom {
                            explainAtBottom = false
                        }
                    }
                    .onAppear { explainAskOpen = false }
                    .onChange(of: state.stepIndex) { _, _ in explainAskOpen = false }
                    .scrollPosition($explainScrollPosition)
                    Group {
                        if explainAskOpen {
                            explainAskBar
                                .background(contentBg)
                                .background(GeometryReader { g in Color.clear.onAppear { explainBottomBarHeight = g.size.height }.onChange(of: g.size.height) { _, h in explainBottomBarHeight = h } })
                        } else {
                            bottomBar
                                .background(contentBg)
                                .background(GeometryReader { g in Color.clear.onAppear { explainBottomBarHeight = g.size.height }.onChange(of: g.size.height) { _, h in explainBottomBarHeight = h } })
                        }
                    }
                }
                if explainUnderHeader {
                    LinearGradient(
                        colors: [pageHeaderBg, pageHeaderBg.opacity(0)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .frame(height: 118 * scale)
                    .frame(maxWidth: .infinity)
                    .ignoresSafeArea(edges: .top)
                    .allowsHitTesting(false)
                }
                topBar(scrolledUnder: explainUnderHeader)
                    .background(GeometryReader { g in Color.clear.onAppear { explainTopBarHeight = g.size.height }.onChange(of: g.size.height) { _, h in explainTopBarHeight = h } })
            }
        }
    }

    private var explainAskBar: some View {
        HStack(spacing: 8 * scale) {
            TextField("提个问题…", text: Binding(get: { state.askDraft }, set: { state.askDraft = $0 }))
                .font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink))
                .focused($askFocused)
                .submitLabel(.send)
                .padding(.horizontal, 20 * scale).padding(.vertical, 14 * scale)
                .background(Capsule().fill(QlutchDarkTheme.surface(Color.white)))
                .overlay(Capsule().stroke(lineColor, lineWidth: 1.5 * scale))
                .onSubmit { Task { await sendExplainAsk() } }
            CircleIconButton(diameter: 46, iconSize: 22, action: {
                askFocused = false
                explainAskOpen = false
                state.askDraft = ""
            }) { CircleIconMark(kind: .Close) }
        }
        .padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
        .onAppear { askFocused = true }
    }

    private func openCourseShare() {
        ShareFlowCenter.shared.openPackShare(SharePackRequest(title: state.courseTitle, sheets: "", packId: packId))
    }

    private func topBar(scrolledUnder: Bool = false) -> some View {
        HStack {
            CircleIconButton(action: onClose) { CircleIconMark(kind: .Close) }
            Spacer()
            HStack(spacing: 6 * scale) {
                CourseFilledIcon(path: CourseFramePaths.route, color: scrolledUnder ? Color(red: 15/255, green: 23/255, blue: 42/255) : QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255))).frame(width: 16 * scale, height: 16 * scale)
                Text("步骤 \(CourseLogic.displayStep(state))").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(scrolledUnder ? Color(red: 32/255, green: 36/255, blue: 74/255) : QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                Image(systemName: "chevron.down").font(.system(size: 12 * scale, weight: .semibold)).foregroundStyle(scrolledUnder ? Color(red: 91/255, green: 97/255, blue: 133/255) : QlutchDarkTheme.muted(Color(red: 91/255, green: 97/255, blue: 133/255)))
            }
            .padding(.horizontal, 14 * scale).padding(.vertical, 8 * scale)
            .background(Capsule().fill(scrolledUnder ? Color(red: 241/255, green: 242/255, blue: 245/255) : QlutchDarkTheme.surface(Color.white)))
            .overlay(Capsule().stroke(scrolledUnder ? Color.clear : lineColor, lineWidth: 1 * scale))
            .onTapGesture { state.showStepPicker = true }
            Spacer()
            CircleIconButton(action: openCourseShare) { CircleIconMark(kind: .Share) }
        }
        .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
    }

    /// deliver-v9 帧 11/12 浅色顶栏：关闭、白底描边「第 5 步」、分享。
    private var lightTopBar: some View {
        let dark = Color(red: 32/255, green: 36/255, blue: 74/255)
        let ink2 = Color(red: 91/255, green: 97/255, blue: 133/255)
        return HStack {
            CircleIconButton(action: onClose) { CircleIconMark(kind: .Close) }
            Spacer()
            HStack(spacing: 6 * scale) {
                CourseStrokeIcon(paths: [CourseFramePaths.stack], color: ink2, size: 14 * scale, strokeUnits: 14)
                Text("步骤 \(CourseLogic.displayStep(state))").font(.system(size: 13 * scale, weight: .medium)).foregroundStyle(dark)
                Image(systemName: "chevron.down").font(.system(size: 11 * scale, weight: .semibold)).foregroundStyle(ink2)
            }
            .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
            .background(Capsule().fill(QlutchDarkTheme.surface(Color.white)))
            .overlay(Capsule().stroke(lineColor, lineWidth: 1 * scale))
            .onTapGesture { /* 步骤下拉点按结果未定义 */ }
            Spacer()
            CircleIconButton(action: openCourseShare) { CircleIconMark(kind: .Share) }
        }
        .padding(.horizontal, 12 * scale).padding(.vertical, 4 * scale)
    }

    private var lineColor: Color { Color(red: 228/255, green: 232/255, blue: 245/255) }

    private var statsCapsule: some View {
        let frac = CourseLogic.progressFraction(state)
        return HStack(spacing: 10 * scale) {
            HStack(spacing: 4 * scale) {
                CourseAssetImage(name: "key").frame(width: 18 * scale, height: 18 * scale)
                Text("\(state.keys)").font(.system(size: 13 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
            }
            HStack(spacing: 4 * scale) {
                CourseAssetImage(name: "red-heart").frame(width: 18 * scale, height: 18 * scale)
                Text("\(state.hearts)").font(.system(size: 13 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
            }
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule().fill(Color(red: 228/255, green: 232/255, blue: 245/255))
                    Capsule().fill(Color(red: 108/255, green: 92/255, blue: 231/255)).frame(width: max(0, geo.size.width * frac))
                }
            }
            .frame(height: 6 * scale)
            CourseAssetImage(name: "xp-badge").frame(width: 18 * scale, height: 18 * scale)
            Text(CourseLogic.xpLabel(state.xp))
                .font(.system(size: 13 * scale, weight: .semibold))
                .foregroundStyle(state.xp > 0 ? Color(red: 5/255, green: 150/255, blue: 105/255) : QlutchDarkTheme.muted(muted))
        }
        .padding(.horizontal, 12 * scale)
        .padding(.vertical, 10 * scale)
        .background(RoundedRectangle(cornerRadius: 18 * scale).fill(QlutchDarkTheme.surface(Color.white)).overlay(RoundedRectangle(cornerRadius: 18 * scale).stroke(QlutchDarkTheme.border(cardLine))))
    }



    private var stepExplain: some View {
            VStack(alignment: .leading, spacing: 12 * scale) {
                CourseExplainContent(
                    stepTitle: CourseLogic.currentStep(state)?.title ?? "",
                    blocks: state.blocksByStep[state.stepIndex] ?? [],
                    legacyLead: CourseLogic.stageLead(state),
                    legacyListTitle: CourseLogic.stageListTitleFor(state),
                    legacyItems: CourseLogic.stageItemsFor(state),
                    legacyClosing: CourseLogic.stageClosingFor(state),
                    scale: scale,
                    theme: theme
                )
                if explainChipsShown {
                    HStack(spacing: 8 * scale) {
                        conversationChip("讲得简单一点") { state = CourseLogic.applyStepFollowup(state, moreDetails: false) }
                        conversationChip("提个问题") { explainAskOpen = true }
                        conversationChip("更多细节") { state = CourseLogic.applyStepFollowup(state, moreDetails: true) }
                    }
                    .padding(.horizontal, 16 * scale)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func conversationChip(_ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 5 * scale) {
                if label == "更多细节" {
                    CourseStrokeIcon(paths: [CourseFramePaths.lines], color: QlutchDarkTheme.muted(Color(red: 91/255, green: 97/255, blue: 133/255)), size: 14 * scale, strokeUnits: 14)
                } else if label == "讲解" || label == "讲得简单一点" {
                    CourseStrokeIcon(paths: [CourseFramePaths.bubbleSquare], color: QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)), size: 14 * scale, strokeUnits: 14)
                } else if label == "提问" || label == "提个问题" {
                    CourseStrokeIcon(paths: [CourseFramePaths.bubbleSquare], color: QlutchDarkTheme.muted(Color(red: 91/255, green: 97/255, blue: 133/255)), size: 14 * scale, strokeUnits: 14)
                }
                Text(label).font(.system(size: 13 * scale, weight: .medium)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 91/255, green: 97/255, blue: 133/255)))
            }
                .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
                .background(Capsule().fill(QlutchDarkTheme.surface(Color.white)))
                .overlay(Capsule().stroke(lineColor, lineWidth: 1 * scale))
        }.buttonStyle(.plain)
    }

    private func aiWho(copy: Bool = false) -> some View {
        HStack(spacing: 8 * scale) {
            Image("ai_chat_avatar").resizable().scaledToFill().frame(width: 24 * scale, height: 24 * scale).clipShape(Circle())
            Text("Qlutch AI").font(.system(size: 14 * scale, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(ink))
            Spacer()
            if copy {
                CourseStrokeIcon(paths: [CourseFramePaths.copyFront, CourseFramePaths.copyBack], color: QlutchDarkTheme.muted(Color(red: 146/255, green: 152/255, blue: 188/255)), size: 14 * scale, strokeUnits: 14)
            }
        }
    }

    /// deliver-v9 帧 10 / 15 的 Qlutch AI 讲解块。
    private func aiExplainBlock(_ text: String) -> some View {
        VStack(alignment: .leading, spacing: 8 * scale) {
            aiWho(copy: true)
            (Text(text) + Text(" ") + Text(Image(uiImage: CourseCheckImage.image)).baselineOffset(-2 * scale))
                .font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
        }
        .padding(.top, 2 * scale)
    }

    /// deliver-v9 帧 11 / 12：浅色顶栏下的追问会话。
    private var conversation: some View {
        let input = state.screen == .askInput
        return VStack(spacing: 0) {
            topBar()
            VStack(spacing: 0) {
            statsCapsule.padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
            ScrollView {
                VStack(alignment: .leading, spacing: 12 * scale) {
                    Text(CourseLogic.conversationIntro).font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                    HStack {
                        Spacer(minLength: 40 * scale)
                        Text(state.askUser.isEmpty ? CourseLogic.conversationUser : state.askUser).font(.system(size: 14 * scale, weight: .medium)).foregroundStyle(ink)
                            .padding(.horizontal, 14 * scale).padding(.vertical, 10 * scale)
                            .background(UnevenRoundedRectangle(cornerRadii: .init(topLeading: 16 * scale, bottomLeading: 16 * scale, bottomTrailing: 4 * scale, topTrailing: 16 * scale)).fill(Color(red: 239/255, green: 235/255, blue: 1)))
                    }
                    VStack(alignment: .leading, spacing: 8 * scale) {
                        aiWho(copy: true)
                        Text(state.askReplied ? state.askLead : CourseLogic.conversationReplyLead).font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                        VStack(alignment: .leading, spacing: 2 * scale) {
                            if !state.askReplied {
                                ForEach(CourseLogic.conversationBullets, id: \.0) { bullet in
                                    HStack(alignment: .top, spacing: 6 * scale) {
                                        Text("•").font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink))
                                        (Text(bullet.0).fontWeight(.bold) + Text(bullet.1)).font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                                    }
                                    .padding(.leading, 6 * scale)
                                }
                            } else {
                                ForEach(Array(state.askBullets.enumerated()), id: \.offset) { _, bullet in
                                    HStack(alignment: .top, spacing: 6 * scale) {
                                        Text("•").font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink))
                                        (Text(bullet.lead).fontWeight(.bold) + Text(bullet.text)).font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                                    }
                                    .padding(.leading, 6 * scale)
                                }
                            }
                        }
                        .padding(.top, 6 * scale)
                    }
                    HStack(spacing: 8 * scale) {
                        conversationChip("讲得简单一点") { state = CourseLogic.applyStepFollowup(state, moreDetails: false) }
                        conversationChip("提个问题") { state = CourseLogic.openAskInput(state) }
                        conversationChip("更多细节") { state = CourseLogic.applyStepFollowup(state, moreDetails: true) }
                    }
                }
                .padding(.horizontal, 16 * scale).padding(.top, 10 * scale).padding(.bottom, 12 * scale)
            }
            if input {
                HStack(spacing: 8 * scale) {
                    TextField(CourseLogic.askPlaceholder, text: Binding(get: { state.askDraft }, set: { state.askDraft = $0 }))
                        .font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink))
                        .focused($askFocused)
                        .padding(.horizontal, 14 * scale).padding(.vertical, 10 * scale)
                        .background(Capsule().fill(QlutchDarkTheme.surface(Color.white)))
                        .overlay(Capsule().stroke(lineColor, lineWidth: 1 * scale))
                        .onSubmit { Task { await sendAsk() } }
                    CircleIconButton(diameter: 36, iconSize: 16, action: {
                        if state.askDraft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                            state = CourseLogic.closeAskInput(state)
                        } else {
                            Task { await sendAsk() }
                        }
                    }) { CircleIconMark(kind: .Close, tint: QlutchDarkTheme.muted(muted)) }
                }
                .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
                .onAppear { askFocused = true }
            } else {
                bottomBar
            }
        }
            .background(contentBg.clipShape(UnevenRoundedRectangle(cornerRadii: .init(topLeading: 22 * scale, bottomLeading: 0, bottomTrailing: 0, topTrailing: 22 * scale))))
            }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(themeColor.ignoresSafeArea())
    }


    @MainActor
    private func sendExplainAsk() async {
        let q = state.askDraft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        askFocused = false
        if accessToken.isEmpty || packId.isEmpty || state.courseId.isEmpty {
            var n = CourseLogic.bindAskReply(state, user: q, lead: "", bullets: [])
            n.askReplied = false
            state = n
            return
        }
        let result = await CourseRemote.ask(accessToken: accessToken, packId: packId, courseId: state.courseId, stepIndex: state.stepIndex, question: q)
        if result.0 {
            state = CourseLogic.bindAskReply(state, user: q, lead: result.1, bullets: result.2)
        } else {
            state = CourseLogic.bindAskReply(state, user: q, lead: "暂时没法回答，请稍后再试。", bullets: [])
        }
    }

    @MainActor
    private func sendAsk() async {
        let q = state.askDraft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        if accessToken.isEmpty || packId.isEmpty || state.courseId.isEmpty {
            var n = CourseLogic.bindAskReply(state, user: q, lead: "", bullets: [])
            n.askReplied = false
            state = n
            return
        }
        let result = await CourseRemote.ask(accessToken: accessToken, packId: packId, courseId: state.courseId, stepIndex: state.stepIndex, question: q)
        if result.0 {
            state = CourseLogic.bindAskReply(state, user: q, lead: result.1, bullets: result.2)
        } else {
            state = CourseLogic.bindAskReply(state, user: q, lead: "暂时没法回答，请稍后再试。", bullets: [])
        }
    }

    private var quizBody: some View {
        let mock = CourseLogic.currentQuestion(state)
        let isTrueFalse = mock.cardType == "true_false"
        let multi = mock.cardType == "multiple_choice"
        let answerKey = "step:\(state.stepIndex):q:\(state.questionIndex)"
        let multiSelected: Set<String> = {
            let raw = state.answerResults[answerKey]?.selectedId ?? ""
            return Set(raw.split(separator: ",").map { String($0).trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty })
        }()
        let visible = mock.choices.filter { !state.eliminatedOptionIds.contains($0.id) }
        let userChose = state.selectedChoiceId != nil || !multiSelected.isEmpty || !state.wrongChoiceIds.isEmpty
        let trueFalseCenter = isTrueFalse && (state.screen == .showAnswer || !userChose)
        let options: [PublicQuestionOptionUi] = visible.enumerated().map { index, choice in
            let wrong = state.wrongChoiceIds.contains(choice.id)
            let multiPickedCorrect = multi && multiSelected.contains(choice.id) && choice.correct
            let correctHighlight = (choice.correct && [.quizCorrectReward, .quizExplained, .showAnswer, .explainWhy].contains(state.screen)) || multiPickedCorrect
            let selected = multi
                ? (multiSelected.contains(choice.id) || choice.id == state.selectedChoiceId)
                : (choice.id == state.selectedChoiceId && state.screen != .quizWrong)
            let bg: Color = {
                if wrong { return PublicQuestionTone.wrongBg }
                if correctHighlight || (selected && state.screen == .quizCorrectReward) { return PublicQuestionTone.correctBg }
                if selected { return PublicQuestionTone.brandSoft }
                return PublicQuestionTone.optionBg
            }()
            let textColor: Color = {
                if wrong { return PublicQuestionTone.wrong }
                if correctHighlight { return PublicQuestionTone.correct }
                if isTrueFalse { return PublicQuestionTone.trueFalseInk }
                return PublicQuestionTone.ink
            }()
            let clickable = [.quiz, .hint, .quizWrong].contains(state.screen) && !wrong
            return PublicQuestionOptionUi(
                id: choice.id,
                text: choice.text,
                letter: isTrueFalse ? nil : Character(UnicodeScalar(65 + index)!),
                background: bg,
                contentColor: textColor,
                enabled: clickable,
                showCorrectMark: correctHighlight,
                showWrongMark: wrong,
                isTrueFalse: isTrueFalse,
                trueFalseCenter: trueFalseCenter,
                trueFalseIsTrue: choice.text == "正确" || choice.id == "opt_right"
            )
        }
        func courseToolIcon(_ name: String) -> UIImage? {
            UIImage(named: "PracticeRun/" + name)
                ?? UIImage(named: "PracticeRun/icons/" + name)
                ?? UIImage(contentsOfFile: Bundle.main.path(forResource: name, ofType: "png", inDirectory: "PracticeRun/icons") ?? "")
        }
        let tools: [PublicQuestionToolUi] = CourseLogic.showsQuizTools(state.screen) ? [
            PublicQuestionToolUi(id: "hint", label: "提示", icon: courseToolIcon("key"), active: state.screen == .hint, muted: state.screen == .quizWrong, enabled: state.screen != .quizWrong),
            PublicQuestionToolUi(id: "answer", label: "显示答案", icon: courseToolIcon("answer"), active: state.screen == .showAnswer),
            PublicQuestionToolUi(id: "explain", label: "讲解", icon: courseToolIcon("explain"), active: state.screen == .explainWhy),
        ] : []
        return ScrollView {
            VStack(alignment: .leading, spacing: 12 * scale) {
                PublicQuestionCardBody(
                    stem: mock.question,
                    options: options,
                    tools: tools,
                    scale: scale,
                    toolsLayout: .singleRow,
                    typeBadge: CourseLogic.typeLabel(mock.cardType),
                    typeBadgeColor: theme,
                    onOptionClick: { id in
                        if let choice = mock.choices.first(where: { $0.id == id }),
                           [.quiz, .hint, .quizWrong].contains(state.screen),
                           !state.wrongChoiceIds.contains(choice.id) {
                            Task { await answerChoice(choice.id) }
                        }
                    },
                    onToolClick: { id in
                        switch id {
                        case "hint":
                            if state.screen != .quizWrong { Task { await requestHint() } }
                        case "answer":
                            Task { await requestShowAnswer() }
                        case "explain":
                            state = CourseLogic.openExplainWhy(state)
                        default: break
                        }
                    }
                )
                if state.screen == .quizExplained {
                    aiExplainBlock(mock.explanation)
                    HStack {
                        Spacer()
                        conversationChip(CourseLogic.moreDetailPrompt) { state = CourseLogic.openAskInput(state) }
                    }
                }
                if state.screen == .explainWhy { aiExplainBlock(mock.explanation) }
                if state.screen == .hint && !state.hintLetter.isEmpty {
                    Text("正确答案首字母：\(state.hintLetter)").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(theme)
                }
            }
            .padding(.horizontal, 16 * scale)
            .padding(.top, 24 * scale)
            .padding(.bottom, 80 * scale)
        }
    }
    private func quizTool(_ label: String, _ icon: String, active: Bool = false, muted: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 4 * scale) {
                CourseAssetImage(name: icon).frame(width: 18 * scale, height: 18 * scale)
                Text(label).font(.system(size: 13 * scale, weight: .medium)).foregroundStyle(active ? theme : QlutchDarkTheme.ink(ink)).lineLimit(1)
            }
            .frame(maxWidth: .infinity).frame(height: 44 * scale)
            .background(Capsule().fill(active ? Color(red: 239/255, green: 235/255, blue: 1) : QlutchDarkTheme.surface(Color.white)))
            .overlay(Capsule().stroke(active ? theme : QlutchDarkTheme.border(cardLine), lineWidth: 1.5 * scale))
            .opacity(muted ? 0.4 : 1)
        }.buttonStyle(.plain)
    }

    private var bottomBar: some View {
        HStack(spacing: 0) {
            if CourseLogic.canPageBack(state) {
                CircleIconButton(diameter: 36, iconSize: 18, action: { state = CourseLogic.pageBack(state) }) { BoldArcArrow(left: true) }
                if CourseLogic.showsContinue(state.screen) {
                    Spacer().frame(width: 12 * scale)
                }
            }
            if CourseLogic.showsContinue(state.screen) {
                ActionButton(type: .Primary, label: state.screen == .stepExplain ? "我明白了" : "继续", scale: scale, widthPx: nil, action: {
                    switch state.screen {
                    case .stepExplain:
                        let before = state
                        let next = CourseLogic.continueFromExplain(before)
                        state = next
                        if CourseLogic.stayedOnExplainWithoutQuestions(before: before, after: next) {
                            TopToastCenter.shared.showCapsule("这一步没有练习题")
                        }
                        Task { await saveLearnedProgress(next) }
                    case .quizExplained:
                        state = CourseLogic.continueAfterQuestion(state)
                    case .quiz, .hint, .quizWrong, .showAnswer, .explainWhy:
                        state = CourseLogic.continueOrSkipQuestion(state)
                    default:
                        break
                    }
                })
                Spacer().frame(width: 12 * scale)
                if CourseLogic.canPageForward(state) {
                    CircleIconButton(diameter: 36, iconSize: 18, action: { state = CourseLogic.pageForward(state) }) { BoldArcArrow(left: false) }
                } else if state.screen == .stepExplain {
                    CircleIconButton(diameter: 36, iconSize: 20, action: { explainAskOpen = true }) {
                        CourseFilledIcon(path: CourseFramePaths.bubbleDots, color: QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                    }
                } else {
                    CircleIconButton(diameter: 36, iconSize: 16, action: { state = CourseLogic.openAskFollowup(state) }) {
                        CourseStrokeIcon(paths: [CourseFramePaths.bubbleSquare], color: QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)), size: 16 * scale, strokeUnits: 14)
                    }
                }
            } else {
                Spacer()
                if CourseLogic.canPageForward(state) {
                    CircleIconButton(diameter: 36, iconSize: 18, action: { state = CourseLogic.pageForward(state) }) { BoldArcArrow(left: false) }
                } else { Color.clear.frame(width: 36 * scale, height: 36 * scale) }
            }
        }
        .padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
        .animation(.easeInOut(duration: 0.24), value: CourseLogic.canPageBack(state))
    }

}

private struct BoldArcArrow: View {
    let left: Bool
    var body: some View {
        let spec = left ? CourseLogic.arrowArcLeft : CourseLogic.arrowArcRight
        Canvas { ctx, size in
            let side = min(size.width, size.height)
            let s = side / 256
            var path = phosphorOutline(spec, sx: s, sy: s)
            let dx = (size.width - side) / 2
            let dy = (size.height - side) / 2
            path = path.applying(CGAffineTransform(translationX: dx, y: dy))
            ctx.fill(path, with: .color(QlutchDarkTheme.ink(.black)))
        }
    }
}


private struct CourseAssetImage: View {
    let name: String
    var body: some View {
        if let ui = UIImage(named: "PracticeRun/" + name)
            ?? UIImage(named: "PracticeRun/icons/" + name)
            ?? UIImage(contentsOfFile: Bundle.main.path(forResource: name, ofType: "png", inDirectory: "PracticeRun") ?? "")
            ?? UIImage(contentsOfFile: Bundle.main.path(forResource: name, ofType: "png", inDirectory: "PracticeRun/icons") ?? "") {
            Image(uiImage: ui).resizable().scaledToFit()
        } else {
            Color.clear
        }
    }
}


/// deliver-v9 渲染源中的线性图标路径（256 视框，已转为绝对 M/L/C/Z）。
enum CourseFramePaths {
    static let stack = "M 128 40 L 224 88 L 128 136 L 32 88 L 128 40 Z M 32 128 L 128 176 L 224 128 M 32 168 L 128 216 L 224 168"
    static let bubbleSquare = "M 48 56 L 208 56 C 216.837 56 224 63.1634 224 72 L 224 160 C 224 168.837 216.837 176 208 176 L 96 176 L 56 208 L 56 72 C 56 63.1634 63.1634 56 72 56 Z"
    static let bubbleDots = "M 140 128 C 140 134.627 134.627 140 128 140 C 121.373 140 116 134.627 116 128 C 116 121.373 121.373 116 128 116 C 134.627 116 140 121.373 140 128 Z M 84 116 C 77.3726 116 72 121.373 72 128 C 72 134.627 77.3726 140 84 140 C 90.6274 140 96 134.627 96 128 C 96 121.373 90.6274 116 84 116 Z M 172 116 C 165.373 116 160 121.373 160 128 C 160 134.627 165.373 140 172 140 C 178.627 140 184 134.627 184 128 C 184 121.373 178.627 116 172 116 Z M 232 128 C 232.008 164.523 212.857 198.373 181.547 217.178 C 150.237 235.983 111.358 236.986 79.12 219.82 L 45.07 231.17 C 39.3201 233.088 32.9804 231.591 28.6945 227.305 C 24.4086 223.02 22.9125 216.68 24.83 210.93 L 36.18 176.88 C 15.8586 138.673 21.3199 91.8754 49.893 59.3747 C 78.466 26.874 124.179 15.4633 164.674 30.7234 C 205.169 45.9836 231.982 84.7251 232 128 Z M 216 128 C 215.989 91.0031 192.84 57.9635 158.069 45.3217 C 123.299 32.6799 84.3352 43.1359 60.5654 71.4867 C 36.7956 99.8375 33.2968 140.028 51.81 172.06 C 52.9568 174.045 53.1971 176.426 52.47 178.6 L 40 216 L 77.4 203.53 C 78.2146 203.252 79.0693 203.11 79.93 203.11 C 81.335 203.112 82.7146 203.485 83.93 204.19 C 111.158 219.944 144.725 219.965 171.974 204.246 C 199.222 188.526 216.007 159.457 216 128 Z"
    static let doc = "M 64 40 L 154 40 L 192 78 L 192 216 C 192 220.418 188.418 224 184 224 L 64 224 C 59.5817 224 56 220.418 56 216 L 56 48 C 56 43.5817 59.5817 40 64 40 Z M 152 40 L 152 80 L 192 80"
    static let route = "M 207.06 156.24 C 198.71 156.24 190.60 159.02 184.01 164.13 C 177.40 169.24 172.69 176.39 170.59 184.47 H 56.47 C 46.49 184.47 36.91 180.50 29.85 173.44 C 22.79 166.38 18.82 156.81 18.82 146.82 C 18.82 136.84 22.79 127.26 29.85 120.20 C 36.91 113.14 46.49 109.18 56.47 109.18 H 169.41 C 181.89 109.18 193.86 104.22 202.69 95.39 C 211.51 86.57 216.47 74.60 216.47 62.12 C 216.47 49.64 211.51 37.67 202.69 28.84 C 193.86 20.02 181.89 15.06 169.41 15.06 H 56.47 C 53.97 15.06 51.58 16.05 49.82 17.82 C 48.05 19.58 47.06 21.97 47.06 24.47 C 47.06 26.97 48.05 29.36 49.82 31.13 C 51.58 32.89 53.97 33.88 56.47 33.88 H 169.41 C 176.90 33.88 184.08 36.86 189.38 42.15 C 194.67 47.45 197.65 54.63 197.65 62.12 C 197.65 69.61 194.67 76.79 189.38 82.08 C 184.08 87.38 176.90 90.35 169.41 90.35 H 56.47 C 41.49 90.35 27.13 96.30 16.54 106.89 C 5.95 117.48 0.00 131.85 0.00 146.82 C 0.00 161.80 5.95 176.16 16.54 186.76 C 27.13 197.34 41.49 203.29 56.47 203.29 H 170.59 C 172.35 210.11 175.98 216.30 181.08 221.15 C 186.18 226.01 192.54 229.33 199.44 230.75 C 206.33 232.18 213.49 231.63 220.09 229.19 C 226.70 226.75 232.48 222.51 236.80 216.94 C 241.11 211.38 243.78 204.72 244.49 197.71 C 245.21 190.71 243.95 183.64 240.85 177.32 C 237.75 171.00 232.94 165.67 226.97 161.94 C 221.00 158.22 214.10 156.24 207.06 156.24 Z M 207.06 212.71 C 203.34 212.71 199.70 211.60 196.60 209.53 C 193.51 207.47 191.09 204.53 189.67 201.09 C 188.24 197.65 187.87 193.86 188.60 190.21 C 189.32 186.56 191.12 183.20 193.75 180.57 C 196.38 177.94 199.74 176.15 203.39 175.42 C 207.04 174.69 210.82 175.07 214.26 176.49 C 217.70 177.92 220.64 180.33 222.71 183.42 C 224.78 186.52 225.88 190.16 225.88 193.88 C 225.88 198.87 223.90 203.66 220.37 207.19 C 216.84 210.72 212.05 212.71 207.06 212.71 Z"
    static let lines = "M 64 64 L 192 64 M 64 128 L 192 128 M 64 192 L 144 192"
    static let copyBack = "M 64 184 L 52 184 C 45.3726 184 40 178.627 40 172 L 40 44 C 40 37.3726 45.3726 32 52 32 L 180 32 C 186.627 32 192 37.3726 192 44 L 192 56"
    static let copyFront = "M 84 72 L 180 72 C 186.627 72 192 77.3726 192 84 L 192 200 C 192 206.627 186.627 212 180 212 L 84 212 C 77.3726 212 72 206.627 72 200 L 72 84 C 72 77.3726 77.3726 72 84 72 Z"
    static let check = "M 48 136 L 96 184 L 208 72"
}

struct CourseStrokeIcon: View {
    let paths: [String]
    let color: Color
    let size: CGFloat
    let strokeUnits: CGFloat
    var body: some View {
        Canvas { ctx, sz in
            let side = min(sz.width, sz.height)
            let s = side / 256
            for spec in paths {
                var p = phosphorOutline(spec, sx: s, sy: s)
                p = p.applying(CGAffineTransform(translationX: (sz.width - side) / 2, y: (sz.height - side) / 2))
                ctx.stroke(p, with: .color(color), style: StrokeStyle(lineWidth: strokeUnits * s, lineCap: .round, lineJoin: .round))
            }
        }
        .frame(width: size, height: size)
    }
}

struct CourseFilledIcon: View {
    let path: String
    let color: Color
    var body: some View {
        Canvas { ctx, sz in
            let side = min(sz.width, sz.height)
            let s = side / 256
            var p = phosphorOutline(path, sx: s, sy: s)
            p = p.applying(CGAffineTransform(translationX: (sz.width - side) / 2, y: (sz.height - side) / 2))
            ctx.fill(p, with: .color(color))
        }
    }
}

/// deliver-v9 帧 10 / 15 讲解末尾的绿色对勾（设计路径），用于随文字行内排版。
enum CourseCheckImage {
    static let image: UIImage = {
        let side: CGFloat = 14
        let format = UIGraphicsImageRendererFormat.default()
        format.opaque = false
        return UIGraphicsImageRenderer(size: CGSize(width: side, height: side), format: format).image { c in
            let s = side / 256
            let path = phosphorOutline(CourseFramePaths.check, sx: s, sy: s)
            let ctx = c.cgContext
            ctx.addPath(path.cgPath)
            ctx.setStrokeColor(UIColor(red: 0, green: 191/255, blue: 166/255, alpha: 1).cgColor)
            ctx.setLineWidth(18 * s)
            ctx.setLineCap(.round)
            ctx.setLineJoin(.round)
            ctx.strokePath()
        }
    }()
}

