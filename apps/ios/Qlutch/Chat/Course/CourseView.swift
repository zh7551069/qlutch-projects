import SwiftUI
import UIKit

struct CourseFlowView: View {
    let courseTitle: String
    let scale: CGFloat
    var onClose: () -> Void
    // 课程进度由聊天页持有，关闭课程不丢进度。
    @Binding var state: CourseState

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
        let purple = state.screen != .outlineGenerating && state.screen != .outlineDone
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
            VStack(spacing: 0) {
                topBar
                VStack(spacing: 0) {
                    statsCapsule.padding(.horizontal, 16 * scale).padding(.vertical, 12 * scale)
                    Group {
                        switch state.screen {
                        case .courseLoading: Text("加载课程…").foregroundStyle(muted).frame(maxWidth: .infinity, maxHeight: .infinity)
                        case .stepExplain: stepExplain
                        case .askInput: askInput
                        default: quizBody
                        }
                    }
                    bottomBar
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(contentBg.clipShape(UnevenRoundedRectangle(cornerRadii: .init(topLeading: 22 * scale, bottomLeading: 0, bottomTrailing: 0, topTrailing: 22 * scale))))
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

    private var topBar: some View {
        HStack {
            CircleIconButton(action: onClose) { CircleIconMark(kind: .Close) }
            Spacer()
            HStack(spacing: 4 * scale) {
                Text("第 \(state.stepIndex) 步").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(.white)
                Image(systemName: "chevron.down").font(.system(size: 12 * scale, weight: .semibold)).foregroundStyle(.white)
            }
            .padding(.horizontal, 14 * scale).padding(.vertical, 8 * scale)
            .background(Capsule().fill(Color.white.opacity(0.22)))
            Spacer()
            CircleIconButton(action: {}) { CircleIconMark(kind: .Share) }
        }
        .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
    }

    private var statsCapsule: some View {
        HStack(spacing: 4 * scale) {
            CourseAssetImage(name: "key").frame(width: 18 * scale, height: 18 * scale)
            Text("\(state.keys)").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(ink)
            Spacer().frame(width: 8 * scale)
            CourseAssetImage(name: "red-heart").frame(width: 18 * scale, height: 18 * scale)
            Text("\(state.hearts)").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(ink)
            Spacer()
            CourseAssetImage(name: "xp-badge").frame(width: 20 * scale, height: 20 * scale)
            Text("\(state.xp)").font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(ink)
        }
        .padding(.horizontal, 14 * scale).padding(.vertical, 8 * scale)
        .background(Capsule().fill(Color.white))
    }

    private var stepExplain: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12 * scale) {
                Text("整个流程有 4 个真实阶段：").font(.system(size: 16 * scale, weight: .semibold)).foregroundStyle(ink)
                VStack(alignment: .leading, spacing: 12 * scale) {
                    Text("Badcase 自动化修复四阶段").font(.system(size: 15 * scale, weight: .bold)).foregroundStyle(ink)
                    ForEach(CourseLogic.stageItems, id: \.index) { item in
                        HStack(alignment: .top, spacing: 8 * scale) {
                            Text("\(item.index).").font(.system(size: 14 * scale, weight: .bold)).foregroundStyle(theme)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(item.title).font(.system(size: 14 * scale, weight: .semibold)).foregroundStyle(ink)
                                Text(item.body).font(.system(size: 13 * scale)).foregroundStyle(muted)
                            }
                        }
                    }
                }
                .padding(14 * scale).background(RoundedRectangle(cornerRadius: 16 * scale).fill(lavender))
                Text("流程通过 ADS 跑通，ADS 用 PPL 编排全流程自动化任务，并提供发布、环境、测试与监控能力。").font(.system(size: 14 * scale)).foregroundStyle(ink)
                HStack(spacing: 8 * scale) {
                    ForEach(["讲解", "提问", "更多细节"], id: \.self) { label in
                        Text(label).font(.system(size: 13 * scale, weight: .semibold)).foregroundStyle(theme)
                            .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
                            .overlay(Capsule().stroke(theme.opacity(0.35)))
                    }
                }
            }
            .padding(.horizontal, 16 * scale)
        }
    }

    private var askInput: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12 * scale) {
                Text(CourseLogic.explainBody).font(.system(size: 15 * scale)).foregroundStyle(ink)
                HStack(spacing: 8 * scale) {
                    ForEach(["讲解", "提问", "更多细节"], id: \.self) { label in
                        Text(label).font(.system(size: 13 * scale, weight: .semibold)).foregroundStyle(theme)
                            .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
                            .overlay(Capsule().stroke(theme.opacity(0.35)))
                    }
                }
                HStack {
                    TextField("想问什么…", text: Binding(get: { state.askDraft }, set: { state.askDraft = $0 }))
                    CircleIconButton(style: .Ghost, diameter: 32, showEdge: false, iconSize: 16, action: { state = CourseLogic.closeAskInput(state) }) { CircleIconMark(kind: .Close, tint: muted) }
                }
                .padding(.horizontal, 10 * scale).padding(.vertical, 4 * scale)
                .background(RoundedRectangle(cornerRadius: 14 * scale).fill(pageGray))
            }
            .padding(.horizontal, 16 * scale)
        }
    }

    private var quizBody: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12 * scale) {
                Text("⚠ \(CourseLogic.hardLabel)").font(.system(size: 12 * scale, weight: .semibold)).foregroundStyle(Color(red: 138/255, green: 90/255, blue: 0))
                    .padding(.horizontal, 8 * scale).padding(.vertical, 4 * scale)
                    .background(RoundedRectangle(cornerRadius: 8 * scale).fill(Color(red: 245/255, green: 230/255, blue: 200/255)))
                Text(CourseLogic.quizQuestion).font(.system(size: 17 * scale, weight: .semibold)).foregroundStyle(ink)
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10 * scale) {
                    ForEach(CourseLogic.quizChoices, id: \.id) { choice in
                        let selected = state.selectedChoiceId == choice.id
                        let wrong = state.screen == .quizWrong && selected
                        let correctHighlight = choice.correct && [.quizCorrectReward, .quizExplained, .showAnswer, .askFollowup, .explainWhy].contains(state.screen)
                        Button {
                            if state.screen == .quiz || state.screen == .hint { state = CourseLogic.selectChoice(state, id: choice.id) }
                        } label: {
                            Text(choice.text).font(.system(size: 14 * scale)).foregroundStyle(wrong ? wrongText : ink)
                                .frame(maxWidth: .infinity, alignment: .leading).padding(14 * scale)
                                .background(RoundedRectangle(cornerRadius: 14 * scale).fill(wrong ? wrongFill : (correctHighlight ? correctFill : Color.white)))
                                .overlay(RoundedRectangle(cornerRadius: 14 * scale).stroke(wrong ? Color.clear : (correctHighlight ? correctStroke : cardLine), lineWidth: 1.5 * scale))
                        }
                        .buttonStyle(.plain)
                    }
                }
                if state.screen == .hint { Text(CourseLogic.hintBody).font(.system(size: 14 * scale)).foregroundStyle(muted) }
                if [.explainWhy, .quizExplained, .askFollowup].contains(state.screen) { Text(CourseLogic.explainBody).font(.system(size: 14 * scale)).foregroundStyle(ink) }
                if state.screen == .askFollowup {
                    Text(CourseLogic.followupReply).font(.system(size: 14 * scale)).foregroundStyle(ink)
                    HStack {
                        Spacer()
                        Button { state = CourseLogic.openAskInput(state) } label: {
                            Text(CourseLogic.moreDetailPrompt).font(.system(size: 13 * scale, weight: .semibold)).foregroundStyle(theme)
                                .padding(.horizontal, 12 * scale).padding(.vertical, 8 * scale)
                                .overlay(Capsule().stroke(theme.opacity(0.35)))
                        }.buttonStyle(.plain)
                    }
                }
                HStack(spacing: 8 * scale) {
                    quizTool("提示", "key") { state = CourseLogic.openHint(state) }
                    quizTool("显示答案", "answer") { state = CourseLogic.openShowAnswer(state) }
                    quizTool("讲解", "explain") { state = CourseLogic.openExplainWhy(state) }
                }
            }
            .padding(.horizontal, 16 * scale)
            .padding(.bottom, 80 * scale)
        }
    }

    private func quizTool(_ label: String, _ icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 4 * scale) {
                CourseAssetImage(name: icon).frame(width: 18 * scale, height: 18 * scale)
                Text(label).font(.system(size: 13 * scale, weight: .medium)).foregroundStyle(ink).lineLimit(1)
            }
            .frame(maxWidth: .infinity).frame(height: 44 * scale)
            .background(Capsule().stroke(cardLine).background(Capsule().fill(Color.white)))
        }.buttonStyle(.plain)
    }

    private var bottomBar: some View {
        HStack {
            if CourseLogic.showsUndo(state.screen) {
                CircleIconButton(diameter: 36, iconSize: 18, action: { state = CourseLogic.undo(state) }) { BoldArcArrow(left: true) }
            } else { Color.clear.frame(width: 36 * scale, height: 36 * scale) }
            if state.screen == .stepExplain {
                ActionButton(type: .Primary, label: "继续", scale: scale, widthPx: nil, action: { state = CourseLogic.continueFromExplain(state) })
                CircleIconButton(diameter: 36, iconSize: 18, action: { state = CourseLogic.openAskInput(state) }) {
                    PhosphorIconView(icon: .chatCircle, tint: .black)
                }
            } else {
                Spacer()
                if CourseLogic.showsSquareTrail(state.screen) {
                    RoundedRectangle(cornerRadius: 10 * scale).stroke(cardLine, lineWidth: 1.5 * scale)
                        .frame(width: 36 * scale, height: 36 * scale)
                        .onTapGesture { state = CourseLogic.openAskFollowup(state) }
                } else if CourseLogic.showsRedo(state.screen) {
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

