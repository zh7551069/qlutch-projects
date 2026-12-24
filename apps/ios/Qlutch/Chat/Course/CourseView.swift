import SwiftUI
import UIKit

struct CourseFlowView: View {
    let courseTitle: String
    let scale: CGFloat
    var onClose: () -> Void
    // 课程进度由聊天页持有，关闭课程不丢进度。
    @Binding var state: CourseState
    @FocusState private var askFocused: Bool

    init(courseTitle: String, scale: CGFloat, state: Binding<CourseState>, onClose: @escaping () -> Void) {
        self.courseTitle = courseTitle
        self.scale = scale
        self._state = state
        self.onClose = onClose
    }

    private let theme = Color(red: 108/255, green: 92/255, blue: 231/255)
    private let contentBg = Color(red: 1, green: 1, blue: 254/255)
    private let ink = Color(red: 15/255, green: 23/255, blue: 42/255)
    private let muted = Color(red: 100/255, green: 116/255, blue: 139/255)
    private let lavender = Color(red: 244/255, green: 240/255, blue: 1)
    private let wrongFill = Color(red: 252/255, green: 196/255, blue: 205/255)
    private let wrongText = Color(red: 178/255, green: 58/255, blue: 82/255)
    private let correctFill = Color(red: 216/255, green: 248/255, blue: 239/255)
    private let correctStroke = Color(red: 0, green: 191/255, blue: 166/255)
    private let pageGray = Color(red: 243/255, green: 244/255, blue: 248/255)
    private let cardLine = Color(red: 230/255, green: 231/255, blue: 233/255)

    var body: some View {
        let purple = ![.outlineGenerating, .outlineDone, .courseLoading, .askFollowup, .askInput].contains(state.screen)
        ZStack {
            (purple ? theme : pageGray).ignoresSafeArea()
            switch state.screen {
            case .outlineGenerating, .outlineDone: outline
            default: lesson
            }
        }
        .task(id: state.screen) {
            if state.screen == .outlineGenerating {
                try? await Task.sleep(nanoseconds: 900_000_000)
                state = CourseLogic.afterOutlineReady(state)
            } else if state.screen == .courseLoading {
                try? await Task.sleep(nanoseconds: 700_000_000)
                state = CourseLogic.afterCourseLoaded(state)
            }
        }
    }

    private var outline: some View {
        VStack(alignment: .leading, spacing: 12 * scale) {
            HStack {
                CircleIconButton(action: onClose) { CircleIconMark(kind: .Back) }
                Text("课程内容").font(.system(size: 17 * scale, weight: .semibold)).foregroundStyle(ink).frame(maxWidth: .infinity)
                CircleIconButton(action: {}) { CircleIconMark(kind: .More) }
            }
            HStack(alignment: .center, spacing: 8 * scale) {
                Text(state.courseTitle).font(.system(size: 26 * scale, weight: .bold)).foregroundStyle(ink)
                CircleIconButton(style: .Ghost, diameter: 28, showEdge: false, iconSize: 16, action: {}) { CircleIconMark(kind: .Edit, tint: muted) }
            }
            if state.screen == .outlineGenerating {
                Circle().fill(ink).frame(width: 8 * scale, height: 8 * scale)
                Spacer()
            } else {
                ScrollView {
                    VStack(spacing: 10 * scale) {
                        ForEach(CourseLogic.outlineSteps, id: \.index) { step in
                            HStack {
                                VStack(alignment: .leading, spacing: 4 * scale) {
                                    Text("第 \(step.index) 步").font(.system(size: 13 * scale, weight: .semibold)).foregroundStyle(theme)
                                    Text(step.title).font(.system(size: 16 * scale, weight: .semibold)).foregroundStyle(ink)
                                }
                                Spacer()
                                Image(systemName: "chevron.right").foregroundStyle(muted)
                            }
                            .padding(14 * scale)
                            .background(RoundedRectangle(cornerRadius: 14 * scale).stroke(cardLine).background(RoundedRectangle(cornerRadius: 14 * scale).fill(Color.white)))
                        }
                        ActionButton(type: .Secondary, label: "重新生成", scale: scale, widthPx: nil, action: {})
                    }
                }
                ActionButton(type: .Primary, label: "开始课程 (\(CourseLogic.outlineSteps.count) 个步骤)", scale: scale, widthPx: nil, action: { state = CourseLogic.startCourse(state) })
            }
        }
        .padding(.horizontal, 16 * scale)
        .background(Color.white.ignoresSafeArea())
    }

    private var lesson: some View {
        ZStack {
            if state.screen == .courseLoading {
                loadingScreen
            } else if CourseLogic.isConversation(state.screen) {
                conversation
            } else {
                courseShell
            }
            if state.screen == .quizCorrectReward {
                Color.black.opacity(0.6).ignoresSafeArea().onTapGesture { state = CourseLogic.dismissReward(state) }
                VStack(spacing: 8 * scale) {
                    CourseAssetImage(name: "chick").frame(width: 72 * scale, height: 72 * scale)
                    Text("正确").font(.system(size: 22 * scale, weight: .bold)).foregroundStyle(ink)
                    HStack(spacing: 4 * scale) {
                        CourseAssetImage(name: "xp-badge").frame(width: 22 * scale, height: 22 * scale)
                        Text("+ \(state.lastXpGain)").font(.system(size: 16 * scale, weight: .semibold)).foregroundStyle(ink)
                    }
                }
                .padding(24 * scale)
                .background(RoundedRectangle(cornerRadius: 20 * scale).fill(Color.white))
            }
        }
    }

    private var courseShell: some View {
        let mock = CourseLogic.frameMock(state.screen)
        return VStack(spacing: 0) {
            topBar
            VStack(spacing: 0) {
                statsCapsule(mock).padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
                Group {
                    switch state.screen {
                    case .stepExplain: stepExplain
                    default: quizBody
                    }
                }
                bottomBar
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(contentBg.clipShape(UnevenRoundedRectangle(cornerRadii: .init(topLeading: 22 * scale, bottomLeading: 0, bottomTrailing: 0, topTrailing: 22 * scale))))
        }
    }

    /// deliver-v9 帧 05：浅底，返回、「课程内容」、「加载中」、松鼠、转圈、加载条。
    private var loadingScreen: some View {
        VStack(spacing: 0) {
            HStack {
                CircleIconButton(action: onClose) { CircleIconMark(kind: .Back) }
                Spacer()
            }
            .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
            Spacer().frame(height: 72 * scale)
            Text("课程内容").font(.system(size: 16 * scale, weight: .medium)).foregroundStyle(Color(red: 91/255, green: 97/255, blue: 133/255))
            Text("加载中").font(.system(size: 28 * scale, weight: .bold)).kerning(1 * scale).foregroundStyle(ink).padding(.top, 6 * scale)
            CourseAssetImage(name: "squirrel-body-transparent").frame(width: 140 * scale, height: 140 * scale).padding(.top, 28 * scale)
            LoadingSpinner(color: theme, size: 36 * scale, lineWidth: 3 * scale).padding(.top, 28 * scale)
            ZStack(alignment: .leading) {
                RoundedRectangle(cornerRadius: 4 * scale).fill(Color(red: 228/255, green: 232/255, blue: 245/255))
                RoundedRectangle(cornerRadius: 3 * scale)
                    .fill(LinearGradient(colors: [Color(red: 139/255, green: 92/255, blue: 246/255), theme], startPoint: .leading, endPoint: .trailing))
                    .frame(width: 220 * 0.72 * scale)
            }
            .frame(width: 220 * scale, height: 8 * scale)
            .padding(.top, 12 * scale)
            Spacer()
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(contentBg.ignoresSafeArea())
    }

    private var topBar: some View {
        HStack {
            CircleIconButton(action: onClose) { CircleIconMark(kind: .Close) }
            Spacer()
            HStack(spacing: 4 * scale) {
                Text("第 \(CourseLogic.displayStep(state)) 步").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(.white)
                Image(systemName: "chevron.down").font(.system(size: 12 * scale, weight: .semibold)).foregroundStyle(.white)
            }
            .padding(.horizontal, 14 * scale).padding(.vertical, 8 * scale)
            .background(Capsule().fill(Color.white.opacity(0.22)))
            .onTapGesture { /* 步骤下拉点按结果未定义 */ }
            Spacer()
            CircleIconButton(action: {}) { CircleIconMark(kind: .Share) }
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
                Text("第 \(CourseLogic.displayStep(state)) 步").font(.system(size: 13 * scale, weight: .medium)).foregroundStyle(dark)
                Image(systemName: "chevron.down").font(.system(size: 11 * scale, weight: .semibold)).foregroundStyle(ink2)
            }
            .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
            .background(Capsule().fill(Color.white))
            .overlay(Capsule().stroke(lineColor, lineWidth: 1 * scale))
            .onTapGesture { /* 步骤下拉点按结果未定义 */ }
            Spacer()
            CircleIconButton(action: {}) { CircleIconMark(kind: .Share) }
        }
        .padding(.horizontal, 12 * scale).padding(.vertical, 4 * scale)
    }

    private var lineColor: Color { Color(red: 228/255, green: 232/255, blue: 245/255) }

    private func statsCapsule(_ mock: CourseLogic.FrameMock) -> some View {
        HStack(spacing: 4 * scale) {
            CourseAssetImage(name: "key").frame(width: 18 * scale, height: 18 * scale)
            Text("\(mock.keys)").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(ink)
            Spacer().frame(width: 8 * scale)
            CourseAssetImage(name: "red-heart").frame(width: 18 * scale, height: 18 * scale)
            Text("\(mock.hearts)").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(ink)
            Spacer()
            CourseAssetImage(name: "xp-badge").frame(width: 20 * scale, height: 20 * scale)
            Text(CourseLogic.xpLabel(mock.xp)).font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(ink)
        }
        .padding(.horizontal, 14 * scale).padding(.vertical, 8 * scale)
        .background(Capsule().fill(Color.white))
    }

    private var stepExplain: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12 * scale) {
                Text("整个流程有 4 个真实阶段：").font(.system(size: 14 * scale)).foregroundStyle(ink)
                VStack(alignment: .leading, spacing: 0) {
                    Text("Badcase 自动化修复四阶段").font(.system(size: 16 * scale, weight: .bold)).foregroundStyle(ink)
                        .padding(.bottom, 10 * scale)
                    ForEach(Array(CourseLogic.stageItems.enumerated()), id: \.element.index) { i, item in
                        let last = i == CourseLogic.stageItems.count - 1
                        HStack(alignment: .top, spacing: 10 * scale) {
                            VStack(spacing: 0) {
                                Text("\(item.index)").font(.system(size: 12 * scale, weight: .bold)).foregroundStyle(.white)
                                    .frame(width: 24 * scale, height: 24 * scale)
                                    .background(Circle().fill(theme))
                                if !last {
                                    Rectangle().fill(Color(red: 217/255, green: 212/255, blue: 247/255)).frame(width: 2 * scale).frame(maxHeight: .infinity)
                                }
                            }
                            .frame(width: 24 * scale)
                            VStack(alignment: .leading, spacing: 4 * scale) {
                                Text(item.title).font(.system(size: 14 * scale, weight: .bold)).underline().foregroundStyle(ink)
                                Text(item.body).font(.system(size: 13 * scale)).foregroundStyle(ink).lineSpacing(3 * scale)
                            }
                            .padding(.top, 1)
                            .padding(.bottom, last ? 0 : 14 * scale)
                            Spacer(minLength: 0)
                        }
                        .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .padding(EdgeInsets(top: 14 * scale, leading: 14 * scale, bottom: 16 * scale, trailing: 14 * scale))
                .background(RoundedRectangle(cornerRadius: 16 * scale).fill(lavender))
                Text(CourseLogic.stageClosing).font(.system(size: 14 * scale)).foregroundStyle(ink).lineSpacing(3 * scale)
                HStack(spacing: 8 * scale) {
                    ForEach(["讲解", "提问", "更多细节"], id: \.self) { label in conversationChip(label) {} }
                }
            }
            .padding(.horizontal, 16 * scale)
        }
    }

    private func conversationChip(_ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label).font(.system(size: 13 * scale, weight: .medium)).foregroundStyle(Color(red: 91/255, green: 97/255, blue: 133/255))
                .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
                .background(Capsule().fill(Color.white))
                .overlay(Capsule().stroke(lineColor, lineWidth: 1 * scale))
        }.buttonStyle(.plain)
    }

    private var aiWho: some View {
        HStack(spacing: 8 * scale) {
            Image("ai_chat_avatar").resizable().scaledToFill().frame(width: 24 * scale, height: 24 * scale).clipShape(Circle())
            Text("Qlutch AI").font(.system(size: 14 * scale, weight: .bold)).foregroundStyle(ink)
            Spacer()
        }
    }

    /// deliver-v9 帧 10 / 15 的 Qlutch AI 讲解块。
    private func aiExplainBlock(_ text: String) -> some View {
        VStack(alignment: .leading, spacing: 8 * scale) {
            aiWho
            Text(text).font(.system(size: 14 * scale)).foregroundStyle(ink).lineSpacing(3 * scale)
        }
        .padding(.top, 2 * scale)
    }

    /// deliver-v9 帧 11 / 12：浅色顶栏下的追问会话。
    private var conversation: some View {
        let input = state.screen == .askInput
        return VStack(spacing: 0) {
            lightTopBar
            ScrollView {
                VStack(alignment: .leading, spacing: 12 * scale) {
                    Text(CourseLogic.conversationIntro).font(.system(size: 14 * scale)).foregroundStyle(ink).lineSpacing(3 * scale)
                    HStack {
                        Spacer(minLength: 40 * scale)
                        Text(CourseLogic.conversationUser).font(.system(size: 14 * scale, weight: .medium)).foregroundStyle(ink)
                            .padding(.horizontal, 14 * scale).padding(.vertical, 10 * scale)
                            .background(UnevenRoundedRectangle(cornerRadii: .init(topLeading: 16 * scale, bottomLeading: 16 * scale, bottomTrailing: 4 * scale, topTrailing: 16 * scale)).fill(Color(red: 239/255, green: 235/255, blue: 1)))
                    }
                    VStack(alignment: .leading, spacing: 8 * scale) {
                        aiWho
                        Text(CourseLogic.conversationReplyLead).font(.system(size: 14 * scale)).foregroundStyle(ink).lineSpacing(3 * scale)
                        VStack(alignment: .leading, spacing: 2 * scale) {
                            ForEach(CourseLogic.conversationBullets, id: \.0) { bullet in
                                HStack(alignment: .top, spacing: 6 * scale) {
                                    Text("•").font(.system(size: 14 * scale)).foregroundStyle(ink)
                                    (Text(bullet.0).fontWeight(.bold) + Text(bullet.1)).font(.system(size: 14 * scale)).foregroundStyle(ink).lineSpacing(3 * scale)
                                }
                                .padding(.leading, 6 * scale)
                            }
                        }
                        .padding(.top, 6 * scale)
                    }
                    HStack(spacing: 8 * scale) {
                        conversationChip("讲解") {}
                        conversationChip("提问") { state = CourseLogic.openAskInput(state) }
                        conversationChip("更多细节") {}
                    }
                }
                .padding(.horizontal, 16 * scale).padding(.top, 10 * scale).padding(.bottom, 12 * scale)
            }
            if input {
                HStack(spacing: 8 * scale) {
                    TextField(CourseLogic.askPlaceholder, text: Binding(get: { state.askDraft }, set: { state.askDraft = $0 }))
                        .font(.system(size: 14 * scale)).foregroundStyle(ink)
                        .focused($askFocused)
                        .padding(.horizontal, 14 * scale).padding(.vertical, 10 * scale)
                        .background(Capsule().fill(Color.white))
                        .overlay(Capsule().stroke(lineColor, lineWidth: 1 * scale))
                    CircleIconButton(diameter: 36, iconSize: 16, action: { state = CourseLogic.closeAskInput(state) }) { CircleIconMark(kind: .Close, tint: muted) }
                }
                .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
                .onAppear { askFocused = true }
            } else {
                bottomBar
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(contentBg.ignoresSafeArea())
    }

    private var quizBody: some View {
        let mock = CourseLogic.frameMock(state.screen)
        let explained = state.screen == .quizExplained
        return ScrollView {
            VStack(alignment: .leading, spacing: 12 * scale) {
                if mock.hard {
                    Text("⚠ \(CourseLogic.hardLabel)").font(.system(size: 12 * scale, weight: .semibold)).foregroundStyle(Color(red: 138/255, green: 90/255, blue: 0))
                        .padding(.horizontal, 8 * scale).padding(.vertical, 4 * scale)
                        .background(RoundedRectangle(cornerRadius: 8 * scale).fill(Color(red: 245/255, green: 230/255, blue: 200/255)))
                }
                Text(mock.question).font(.system(size: 16 * scale, weight: .semibold)).foregroundStyle(ink)
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10 * scale) {
                    ForEach(mock.choices, id: \.id) { choice in
                        let wrong = state.screen == .quizWrong && choice.id == mock.wrongChoiceId
                        let correctHighlight = choice.correct && [.quizCorrectReward, .quizExplained, .showAnswer, .explainWhy].contains(state.screen)
                        Button {
                            if state.screen == .quiz || state.screen == .hint { state = CourseLogic.selectChoice(state, id: choice.id) }
                        } label: {
                            Text(choice.text).font(.system(size: 14 * scale, weight: .medium)).foregroundStyle(wrong ? wrongText : ink)
                                .multilineTextAlignment(.center)
                                .frame(maxWidth: .infinity).padding(14 * scale)
                                .background(RoundedRectangle(cornerRadius: 14 * scale).fill(wrong ? wrongFill : (correctHighlight ? correctFill : Color.white)))
                                .overlay(RoundedRectangle(cornerRadius: 14 * scale).stroke(wrong ? wrongFill : (correctHighlight ? correctStroke : cardLine), lineWidth: 1.5 * scale))
                        }
                        .buttonStyle(.plain)
                    }
                }
                if explained {
                    aiExplainBlock(CourseLogic.explainedBody)
                    HStack {
                        Spacer()
                        conversationChip(CourseLogic.moreDetailPrompt) { state = CourseLogic.openAskInput(state) }
                    }
                }
                if state.screen == .explainWhy { aiExplainBlock(CourseLogic.channelsExplainBody) }
                if CourseLogic.showsQuizTools(state.screen) {
                    HStack(spacing: 8 * scale) {
                        quizTool("提示", "key", active: state.screen == .hint, muted: state.screen == .quizWrong) { state = CourseLogic.openHint(state) }
                        quizTool("显示答案", "answer", active: state.screen == .showAnswer) { state = CourseLogic.openShowAnswer(state) }
                        quizTool("讲解", "explain", active: state.screen == .explainWhy) { state = CourseLogic.openExplainWhy(state) }
                    }
                }
            }
            .padding(.horizontal, 16 * scale)
            .padding(.bottom, 80 * scale)
        }
    }

    private func quizTool(_ label: String, _ icon: String, active: Bool = false, muted: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 4 * scale) {
                CourseAssetImage(name: icon).frame(width: 18 * scale, height: 18 * scale)
                Text(label).font(.system(size: 13 * scale, weight: .medium)).foregroundStyle(active ? theme : ink).lineLimit(1)
            }
            .frame(maxWidth: .infinity).frame(height: 44 * scale)
            .background(Capsule().fill(active ? Color(red: 239/255, green: 235/255, blue: 1) : Color.white))
            .overlay(Capsule().stroke(active ? theme : cardLine, lineWidth: 1.5 * scale))
            .opacity(muted ? 0.4 : 1)
        }.buttonStyle(.plain)
    }

    private var bottomBar: some View {
        HStack(spacing: 0) {
            if CourseLogic.showsUndo(state.screen) {
                CircleIconButton(diameter: 36, iconSize: 18, action: { state = CourseLogic.undo(state) }) { BoldArcArrow(left: true) }
            } else { Color.clear.frame(width: 36 * scale, height: 36 * scale) }
            if CourseLogic.showsContinue(state.screen) {
                Spacer().frame(width: 12 * scale)
                ActionButton(type: .Primary, label: "继续", scale: scale, widthPx: nil, action: {
                    switch state.screen {
                    case .stepExplain: state = CourseLogic.continueFromExplain(state)
                    case .quizExplained: state = CourseLogic.openAskFollowup(state)
                    default: break // 帧 11「继续」的点按结果未定义
                    }
                })
                Spacer().frame(width: 12 * scale)
                if state.screen == .stepExplain {
                    CircleIconButton(diameter: 36, iconSize: 18, action: { state = CourseLogic.openAskInput(state) }) {
                        PhosphorIconView(icon: .chatCircle, tint: .black)
                    }
                } else {
                    RoundedRectangle(cornerRadius: 10 * scale).stroke(cardLine, lineWidth: 1.5 * scale)
                        .frame(width: 36 * scale, height: 36 * scale)
                        .onTapGesture { state = CourseLogic.openAskFollowup(state) }
                }
            } else {
                Spacer()
                if CourseLogic.showsRedo(state.screen) {
                    CircleIconButton(diameter: 36, iconSize: 18, action: { /* 重做点按结果未定义 */ }) { BoldArcArrow(left: false) }
                } else { Color.clear.frame(width: 36 * scale, height: 36 * scale) }
            }
        }
        .padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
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
            ctx.fill(path, with: .color(.black))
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

