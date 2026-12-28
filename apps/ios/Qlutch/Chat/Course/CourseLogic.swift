import Foundation
import SwiftUI

enum CourseScreen: Equatable {
    case outlineGenerating, outlineDone, courseLoading, stepExplain, quiz, quizWrong, quizCorrectReward, quizExplained, askFollowup, askInput, hint, showAnswer, explainWhy
}

struct CourseOutlineStep: Equatable { let index: Int; let title: String; let originalIndex: Int }
struct CourseStageItem: Equatable { let index: Int; let title: String; let body: String }
struct CourseQuizChoice: Equatable { let id: String; let text: String; let correct: Bool }

struct CourseViewedScreen: Equatable {
    var kind: String
    var originalStepIndex: Int
    var questionIndex: Int = 0
    var screen: CourseScreen = .stepExplain
}

struct CourseAnswerRecord: Equatable {
    var correct: Bool = false
    var selectedId: String = ""
    var wrongIds: Set<String> = []
    var settledCorrect: Bool = false
}

struct CourseState: Equatable {
    var courseTitle: String
    var courseFinished: Bool = false
    var screen: CourseScreen = .outlineGenerating
    var stepIndex: Int = 1
    var keys: Int = 5
    var hearts: Int = 15
    var xp: Int = 0
    var selectedChoiceId: String? = nil
    var lastXpGain: Int = 0
    var askDraft: String = ""
    /// 当前题目：同一道题贯穿作答、答错、答对奖励、提示、显示答案与讲解，不随状态换成别帧的样例题。
    var questionId: String = CourseLogic.questionQ07
    var courseId: String = ""
    var nodeId: String = ""
    var questionIndex: Int = 0
    var eliminatedOptionIds: Set<String> = []
    /// 本题已点错的选项；保持粉红，直到本题结束或点左下撤销。
    var wrongChoiceIds: Set<String> = []
    var hintLetter: String = ""
    var loadError: String = ""
    var accentColor: String = "#6C5CE7"
    var deletedOriginalIndexes: Set<Int> = []
    var learnedExplains: Set<String> = []
    var practicedQuestions: Set<String> = []
    var courseXp: Int = 0
    var combo: Int = 0
    var maxCombo: Int = 0
    var yellowHearts: Int = 0
    var hintRemaining: Int = 5
    var hintInventory: Int = 0
    var editingOutline: Bool = false
    var uncheckedOriginalIndexes: Set<Int> = []
    var outlineExpanded: Bool = false
    var showStepPicker: Bool = false
    var showMoreMenu: Bool = false
    var showDeleteConfirm: Bool = false
    var focusExhausted: Bool = false
    var rewardCombo: Int = 0
    var rewardShowEgg: Bool = false
    var rewardShowCheckIn: Bool = false
    var rewardYellowDropped: Bool = false
    var rewardStreakDayCount: Int? = nil
    var rewardPracticeDay: String = ""
    var rewardStreakDayTextShown: Bool = false
    var rewardSettlementReady: Bool = false
    var rewardAwaitingSettlement: Bool = false
    var lastCoinsGain: Int = 0
    var blocksByStep: [Int: [CourseRemote.ExplainBlockPayload]] = [:]
    var remoteSteps: [CourseRemote.CourseStepPayload] = []
    var askUser: String = ""
    var askLead: String = ""
    var askBullets: [CourseRemote.CourseFollowBulletPayload] = []
    /// 已有一次真实追问/讲解回复；为 true 时空 bullets 表示回复没有要点，不再回落到样例。
    var askReplied: Bool = false
    var viewedScreens: [CourseViewedScreen] = []
    var viewPos: Int = -1
    var answerResults: [String: CourseAnswerRecord] = [:]
}

enum CourseLogic {
    static let outlineSteps: [CourseOutlineStep] = [
        .init(index: 1, title: "Badcase 自动化修复流程概览", originalIndex: 1),
        .init(index: 2, title: "Badcase 采集与分析", originalIndex: 2),
        .init(index: 3, title: "Coding Agentic Loop", originalIndex: 3),
        .init(index: 4, title: "持续评估", originalIndex: 4),
        .init(index: 5, title: "持续部署", originalIndex: 5),
    ]
    static let stageItems: [CourseStageItem] = [
        .init(index: 1, title: "Badcase 采集与分析", body: "多渠道收集 Badcase，由 Agent 自动归因分析并创建 issue，人工确认后启动。"),
        .init(index: 2, title: "Coding Agentic Loop", body: "Agent Team 设计修复方案、编码、部署测试环境并自测。"),
        .init(index: 3, title: "持续评估", body: "预发测试、灰度测试，由门禁决策汇总报告。"),
        .init(index: 4, title: "持续部署", body: "代码 PR、灰度发布、监控与生产部署，异常时提示人工介入。"),
    ]

    static func outlineStepsFor(_ s: CourseState) -> [CourseOutlineStep] {
        let steps = s.remoteSteps.isEmpty ? outlineSteps.map { ($0.originalIndex, $0.title) } : s.remoteSteps.map { ($0.index, $0.title) }
        let vis = steps.filter { !s.deletedOriginalIndexes.contains($0.0) }
        return vis.enumerated().map { CourseOutlineStep(index: $0.offset + 1, title: $0.element.1, originalIndex: $0.element.0) }
    }
    static func outlineVisibleSteps(_ s: CourseState) -> [CourseOutlineStep] {
        let all = outlineStepsFor(s)
        if s.outlineExpanded { return all }
        return Array(all.prefix(4))
    }
    static func remainingHiddenCount(_ s: CourseState) -> Int {
        if s.outlineExpanded { return 0 }
        return max(0, outlineStepsFor(s).count - 4)
    }
    static func canStartCourse(_ s: CourseState) -> Bool {
        let vis = outlineStepsFor(s)
        if vis.isEmpty { return false }
        if !s.editingOutline { return true }
        return vis.contains { !s.uncheckedOriginalIndexes.contains($0.originalIndex) }
    }
    static func progressFraction(_ s: CourseState) -> CGFloat {
        let steps = s.remoteSteps.filter { !s.deletedOriginalIndexes.contains($0.index) }
        if steps.isEmpty { return 0 }
        var total = 0
        var done = 0
        for step in steps {
            total += 1
            if s.learnedExplains.contains("step:\(step.index)") { done += 1 }
            for qi in step.questions.indices {
                total += 1
                if s.practicedQuestions.contains("step:\(step.index):q:\(qi)") { done += 1 }
            }
        }
        return total == 0 ? 0 : CGFloat(done) / CGFloat(total)
    }
    static func displayStep(_ s: CourseState) -> Int {
        let vis = outlineStepsFor(s)
        return vis.first(where: { $0.originalIndex == s.stepIndex })?.index ?? s.stepIndex
    }
    static func openStepFromOutline(_ s: CourseState, originalIndex: Int) -> CourseState {
        var n = s
        n.screen = .stepExplain
        n.stepIndex = originalIndex
        n.questionIndex = 0
        n.selectedChoiceId = nil
        n.wrongChoiceIds = []
        n.eliminatedOptionIds = []
        n.hintLetter = ""
        n.editingOutline = false
        n.viewedScreens = [
            CourseViewedScreen(kind: "outline", originalStepIndex: 0, questionIndex: 0, screen: .outlineDone),
            CourseViewedScreen(kind: "explain", originalStepIndex: originalIndex, questionIndex: 0, screen: .stepExplain),
        ]
        n.viewPos = 1
        return n
    }
    static func toggleEditOutline(_ s: CourseState) -> CourseState {
        var n = s
        n.editingOutline.toggle()
        n.uncheckedOriginalIndexes = []
        return n
    }
    static func toggleStepChecked(_ s: CourseState, originalIndex: Int) -> CourseState {
        guard s.editingOutline else { return s }
        var n = s
        if n.uncheckedOriginalIndexes.contains(originalIndex) { n.uncheckedOriginalIndexes.remove(originalIndex) }
        else { n.uncheckedOriginalIndexes.insert(originalIndex) }
        return n
    }
    static func commitOutlineDeletes(_ s: CourseState) -> CourseState {
        var n = s
        n.deletedOriginalIndexes.formUnion(s.uncheckedOriginalIndexes)
        let vis = outlineStepsFor(n)
        if vis.isEmpty { return s }
        n.uncheckedOriginalIndexes = []
        n.editingOutline = false
        return n
    }
    static func expandOutline(_ s: CourseState) -> CourseState {
        var n = s; n.outlineExpanded = true; return n
    }
    static func currentStep(_ s: CourseState) -> CourseRemote.CourseStepPayload? {
        s.remoteSteps.first(where: { $0.index == s.stepIndex })
    }
    static func stageLead(_ s: CourseState) -> String {
        if !s.remoteSteps.isEmpty { return currentStep(s)?.explainLead ?? "" }
        return "先从整体上看，Badcase 自动化修复被拆成几个连续阶段。"
    }
    static func stageItemsFor(_ s: CourseState) -> [CourseStageItem] {
        let items = currentStep(s)?.items ?? []
        if !s.remoteSteps.isEmpty {
            return items.map { CourseStageItem(index: $0.index, title: $0.title, body: $0.body) }
        }
        if items.isEmpty { return stageItems }
        return items.map { CourseStageItem(index: $0.index, title: $0.title, body: $0.body) }
    }
    static func stageListTitleFor(_ s: CourseState) -> String {
        guard !s.remoteSteps.isEmpty else { return "Badcase 自动化修复四阶段" }
        let step = currentStep(s)
        let listTitle = step?.listTitle ?? ""
        if !listTitle.isEmpty { return listTitle }
        return step?.title ?? ""
    }
    static func stageClosingFor(_ s: CourseState) -> String {
        if !s.remoteSteps.isEmpty { return currentStep(s)?.closing ?? "" }
        return stageClosing
    }
    static func bindAskReply(_ s: CourseState, user: String, lead: String, bullets: [CourseRemote.CourseFollowBulletPayload]) -> CourseState {
        var n = s
        n.askUser = user
        n.askLead = lead
        n.askBullets = bullets
        n.askReplied = true
        n.askDraft = ""
        n.screen = .askFollowup
        return n
    }
    static func applyStepFollowup(_ s: CourseState, moreDetails: Bool) -> CourseState {
        guard let step = currentStep(s) else { return openAskFollowup(s) }
        var n = s
        if moreDetails {
            n.askUser = moreDetailPrompt
            n.askLead = step.moreDetailsLead
            n.askBullets = step.moreDetailsBullets
        } else {
            n.askUser = "讲解"
            n.askLead = step.explainMoreLead
            n.askBullets = step.explainMoreBullets
        }
        n.askReplied = true
        n.screen = .askFollowup
        return n
    }

    static let quizQuestion = "灰度发布期间，监控发现新版本错误率明显上升。按照流程设计，下一步应该怎么做？"
    static let quizChoices: [CourseQuizChoice] = [
        .init(id: "a", text: "立即全量发布到生产", correct: false),
        .init(id: "b", text: "继续观察等待自动恢复", correct: false),
        .init(id: "c", text: "提示人工介入处理", correct: true),
        .init(id: "d", text: "自动回滚到旧版本", correct: false),
    ]
    static let correctChoiceId = "c"
    static let hardLabel = "困难"
    static let explainBody = "灰度期错误率上升时，流程要求先提示人工介入，而不是自动全量或盲目回滚。"
    static let hintBody = "想想灰度发布的安全闸门：异常时谁来做最终判断？"
    static let followupReply = "灰度监控告警后，值班同学会先确认影响面，再决定回滚或修复热补丁。"
    static let moreDetailPrompt = "告诉我更多细节"
    static let arrowArcLeft = "M236,184a12,12,0,0,1-24,0A84,84,0,0,0,68.6,124.6L53.11,140H88a12,12,0,0,1,0,24H24a12,12,0,0,1-12-12V88a12,12,0,0,1,24,0v35.16l15.66-15.55A108,108,0,0,1,236,184Z"
    static let arrowArcRight = "M244,88v64a12,12,0,0,1-12,12H168a12,12,0,0,1,0-24h34.9l-15.48-15.37A84,84,0,0,0,44,184a12,12,0,0,1-24,0,108,108,0,0,1,184.37-76.37L220,123.16V88a12,12,0,0,1,24,0Z"

    static func initial(courseTitle: String) -> CourseState { CourseState(courseTitle: courseTitle.isEmpty ? "Badcase 自动化修复流程" : courseTitle) }
    static func afterOutlineReady(_ s: CourseState) -> CourseState { var n = s; n.screen = .outlineDone; return n }
    static func startCourse(_ s: CourseState) -> CourseState { var n = s; n.screen = .courseLoading; return n }
    static func afterCourseLoaded(_ s: CourseState) -> CourseState {
        var n = s
        n.screen = .stepExplain
        n.stepIndex = 1
        n.viewedScreens = [CourseViewedScreen(kind: "explain", originalStepIndex: 1, questionIndex: 0, screen: .stepExplain)]
        n.viewPos = 0
        return n
    }
    static func continueFromExplain(_ s: CourseState) -> CourseState {
        var base = s
        base.learnedExplains.insert("step:\(s.stepIndex)")
        base = appendViewed(base, CourseViewedScreen(kind: "explain", originalStepIndex: s.stepIndex, questionIndex: 0, screen: .stepExplain))
        if base.remoteSteps.isEmpty {
            var n = base; n.screen = .quiz; n.stepIndex = 5; n.selectedChoiceId = nil
            n = restoreAnsweredQuestion(n)
            return recordShownScreen(before: s, after: n)
        }
        guard let step = base.remoteSteps.first(where: { $0.index == base.stepIndex }) else { return base }
        if step.questions.isEmpty { return recordShownScreen(before: s, after: advanceAfterStep(base)) }
        var n = base; n.screen = .quiz; n.questionIndex = 0; n.selectedChoiceId = nil; n.eliminatedOptionIds = []; n.hintLetter = ""; n.wrongChoiceIds = []
        n = restoreAnsweredQuestion(n)
        return recordShownScreen(before: s, after: n)
    }
    static func continueAfterQuestion(_ s: CourseState) -> CourseState {
        if s.remoteSteps.isEmpty { return openAskFollowup(s) }
        guard let step = s.remoteSteps.first(where: { $0.index == s.stepIndex }) else { return s }
        let nextQ = s.questionIndex + 1
        let advanced: CourseState
        if nextQ < step.questions.count {
            var n = s; n.screen = .quiz; n.questionIndex = nextQ; n.selectedChoiceId = nil; n.eliminatedOptionIds = []; n.hintLetter = ""; n.wrongChoiceIds = []
            advanced = restoreAnsweredQuestion(n)
        } else {
            advanced = advanceAfterStep(s)
        }
        return recordShownScreen(before: s, after: advanced)
    }

    static func canPageBack(_ s: CourseState) -> Bool { !s.viewedScreens.isEmpty && s.viewPos > 0 }

    static func canPageForward(_ s: CourseState) -> Bool {
        !s.viewedScreens.isEmpty && s.viewPos >= 0 && s.viewPos < s.viewedScreens.count - 1
    }

    static func pageBack(_ s: CourseState) -> CourseState {
        guard canPageBack(s) else { return s }
        let pos = s.viewPos - 1
        return restoreViewed(s, s.viewedScreens[pos], pos)
    }

    static func pageForward(_ s: CourseState) -> CourseState {
        guard canPageForward(s) else { return s }
        let pos = s.viewPos + 1
        return restoreViewed(s, s.viewedScreens[pos], pos)
    }

    private static func appendViewed(_ s: CourseState, _ vs: CourseViewedScreen) -> CourseState {
        let atLatest = s.viewPos < 0 || s.viewedScreens.isEmpty || s.viewPos == s.viewedScreens.count - 1
        if !atLatest { return s }
        var n = s
        if n.viewedScreens.last != vs { n.viewedScreens.append(vs) }
        n.viewPos = n.viewedScreens.count - 1
        return n
    }

    private static func recordShownScreen(before: CourseState, after: CourseState) -> CourseState {
        if after.screen == before.screen && after.stepIndex == before.stepIndex && after.questionIndex == before.questionIndex {
            return after
        }
        let kind: String
        switch after.screen {
        case .quiz, .quizWrong, .quizCorrectReward, .quizExplained, .hint, .showAnswer, .explainWhy:
            kind = "quiz"
        case .outlineDone:
            kind = "outline"
        default:
            kind = "explain"
        }
        return appendViewed(after, CourseViewedScreen(kind: kind, originalStepIndex: after.stepIndex, questionIndex: after.questionIndex, screen: after.screen))
    }


    private static func restoreAnsweredQuestion(_ s: CourseState) -> CourseState {
        let key = "step:\(s.stepIndex):q:\(s.questionIndex)"
        guard let result = s.answerResults[key] else { return s }
        var n = s
        let locked = result.settledCorrect || result.correct
        n.screen = locked ? .quizExplained : .quiz
        n.selectedChoiceId = result.selectedId.isEmpty ? nil : result.selectedId
        n.wrongChoiceIds = result.wrongIds
        n.eliminatedOptionIds = []
        n.hintLetter = ""
        return n
    }

    private static func recordLocalAnswer(_ s: CourseState, id: String, correct: Bool) -> CourseState {
        let key = "step:\(s.stepIndex):q:\(s.questionIndex)"
        var n = s
        var rec = n.answerResults[key] ?? CourseAnswerRecord()
        if !correct && !id.isEmpty { rec.wrongIds.insert(id) }
        rec.correct = correct || rec.correct
        if !id.isEmpty { rec.selectedId = id }
        rec.settledCorrect = rec.settledCorrect || correct
        n.answerResults[key] = rec
        n.practicedQuestions.insert(key)
        return n
    }

    private static func quizScreen(_ screen: CourseScreen) -> Bool {
        [.quiz, .quizWrong, .quizCorrectReward, .quizExplained, .hint, .showAnswer, .explainWhy].contains(screen)
    }

    static func applyLocalAnswerFeedback(_ s: CourseState, id: String) -> CourseState {
        guard s.screen == .quiz || s.screen == .hint || s.screen == .showAnswer || s.screen == .explainWhy || s.screen == .quizWrong else { return s }
        guard !s.wrongChoiceIds.contains(id) else { return s }
        let q = currentQuestion(s)
        let multi = q.cardType == "multiple_choice"
        let correctIds = Set(q.choices.filter { $0.correct }.map { $0.id })
        let optionCorrect = correctIds.contains(id)
        let key = "step:\(s.stepIndex):q:\(s.questionIndex)"
        var prev = s.answerResults[key] ?? CourseAnswerRecord()
        var priorSelected = Set(prev.selectedId.split(separator: ",").map { String($0).trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty })
        if optionCorrect { priorSelected.insert(id) }
        let selectedIds: Set<String> = multi ? priorSelected : [id]
        if !optionCorrect && !id.isEmpty { prev.wrongIds.insert(id) }
        let multiComplete = multi && !correctIds.isEmpty && correctIds.isSubset(of: selectedIds)
        let settledNow = multi ? multiComplete : optionCorrect
        prev.correct = settledNow || prev.correct
        prev.selectedId = multi ? selectedIds.sorted().joined(separator: ",") : id
        prev.settledCorrect = prev.settledCorrect || settledNow
        var n = s
        n.selectedChoiceId = id
        n.answerResults[key] = prev
        n.practicedQuestions.insert(key)
        if multi && optionCorrect && !multiComplete {
            n.screen = .quiz
            return n
        }
        if settledNow {
            n.screen = .quizCorrectReward
            n.lastXpGain = 0
            n.lastCoinsGain = 0
            n.rewardCombo = 0
            n.rewardShowEgg = false
            n.rewardShowCheckIn = false
            n.rewardYellowDropped = false
            n.rewardSettlementReady = false
            n.rewardAwaitingSettlement = false
            return n
        }
        n.screen = .quizWrong
        n.wrongChoiceIds.insert(id)
        return n
    }

    static func shouldSettleAnswer(_ afterLocal: CourseState) -> Bool {
        afterLocal.screen == .quizCorrectReward || afterLocal.screen == .quizWrong
    }

    static func isMultiPartialCorrect(before: CourseState, after: CourseState) -> Bool {
        currentQuestion(before).cardType == "multiple_choice" && after.screen == .quiz
    }


    static func applyAnswerSettlement(
        _ latest: CourseState,
        stepIndex: Int,
        questionIndex: Int,
        selectedId: String,
        correct: Bool,
        xpDelta: Int,
        coinsDelta: Int,
        combo: Int,
        maxCombo: Int,
        courseXp: Int,
        focusRemaining: Int,
        yellowHearts: Int,
        hintRemaining: Int,
        hintInventory: Int,
        checkIn: Bool,
        eggDropped: Bool,
        focusExhausted: Bool,
        yellowDropped: Bool = false,
        streakDayCount: Int? = nil,
        practiceDay: String = "",
        streakDayTextShown: Bool = false
    ) -> CourseState {
        var n = latest
        n.courseXp = courseXp
        n.maxCombo = maxCombo
        n.hearts = focusRemaining
        n.yellowHearts = yellowHearts
        n.hintRemaining = hintRemaining
        n.hintInventory = hintInventory
        n.keys = hintRemaining + hintInventory
        n.xp = courseXp
        n.focusExhausted = focusExhausted
        n.combo = correct ? combo : 0
        let onQuestion = latest.stepIndex == stepIndex && latest.questionIndex == questionIndex && quizScreen(latest.screen)
        if !onQuestion { return n }
        let key = "step:\(stepIndex):q:\(questionIndex)"
        let recorded = latest.answerResults[key]
        let localCorrect = recorded.map { $0.settledCorrect || $0.correct } ?? correct
        if localCorrect {
            n.screen = .quizCorrectReward
            if !selectedId.isEmpty { n.selectedChoiceId = selectedId }
            n.lastXpGain = xpDelta
            n.lastCoinsGain = coinsDelta
            n.rewardCombo = combo
            n.rewardShowEgg = eggDropped
            n.rewardShowCheckIn = checkIn
            n.rewardYellowDropped = yellowDropped
            if let streakDayCount { n.rewardStreakDayCount = streakDayCount }
            // 换了 UTC 练习日时，用这一次回包的已展示标记，不能把上一天的 true 粘过来。
            // 同一天后续结算若没带回标记，仍保留当天已经看到的已展示。
            if !practiceDay.isEmpty && practiceDay != n.rewardPracticeDay {
                n.rewardStreakDayTextShown = streakDayTextShown
            } else {
                n.rewardStreakDayTextShown = streakDayTextShown || n.rewardStreakDayTextShown
            }
            if !practiceDay.isEmpty { n.rewardPracticeDay = practiceDay }
            n.rewardSettlementReady = true
            n.rewardAwaitingSettlement = false
            n.combo = combo
        } else {
            n.lastXpGain = 0
            n.lastCoinsGain = 0
            n.rewardCombo = 0
            n.rewardShowEgg = false
            n.rewardShowCheckIn = false
            n.rewardYellowDropped = false
            n.rewardSettlementReady = false
            n.rewardAwaitingSettlement = false
            n.combo = 0
        }
        return n
    }

    private static func restoreViewed(_ s: CourseState, _ vs: CourseViewedScreen, _ pos: Int) -> CourseState {
        var n = s
        n.viewPos = pos
        if vs.kind == "outline" {
            n.screen = .outlineDone
            return n
        }
        n.stepIndex = vs.originalStepIndex
        n.questionIndex = vs.questionIndex
        n.eliminatedOptionIds = []
        if vs.kind == "quiz" {
            let key = "step:\(vs.originalStepIndex):q:\(vs.questionIndex)"
            let result = s.answerResults[key]
            let locked = result?.settledCorrect == true || result?.correct == true
            n.screen = locked ? .quizExplained : .quiz
            n.selectedChoiceId = (result?.selectedId.isEmpty == false) ? result?.selectedId : nil
            n.wrongChoiceIds = result?.wrongIds ?? []
            return n
        }
        n.screen = (vs.screen == .outlineDone || vs.screen == .outlineGenerating) ? .stepExplain : vs.screen
        n.selectedChoiceId = nil
        n.wrongChoiceIds = []
        return n
    }
    static func advanceAfterStep(_ s: CourseState) -> CourseState {
        let vis = s.remoteSteps.filter { !s.deletedOriginalIndexes.contains($0.index) }
        guard let idx = vis.firstIndex(where: { $0.index == s.stepIndex }), idx < vis.count - 1 else {
            var done = s
            done.courseFinished = true
            return done
        }
        let nextStep = vis[idx + 1]
        var n = s
        n.screen = .stepExplain
        n.stepIndex = nextStep.index
        n.questionIndex = 0
        n.selectedChoiceId = nil
        n.eliminatedOptionIds = []
        n.hintLetter = ""
        n.wrongChoiceIds = []
        return n
    }

    static func bindContent(_ s: CourseState, courseId: String, nodeId: String, content: CourseRemote.CourseContentPayload, result: CourseRemote.EnsureResult? = nil) -> CourseState {
        var n = s
        n.courseId = courseId
        n.nodeId = nodeId
        n.remoteSteps = content.steps
        if !content.courseTitle.isEmpty { n.courseTitle = content.courseTitle }
        n.screen = .outlineDone
        n.loadError = ""
        if let r = result {
            n.accentColor = r.accentColor.isEmpty ? "#6C5CE7" : r.accentColor
            n.deletedOriginalIndexes = Set(r.deletedStepIndexes)
            n.learnedExplains = Set(r.learnedExplains)
            n.practicedQuestions = Set(r.practicedQuestions)
            n.courseXp = r.courseXp
            n.xp = r.courseXp
            n.combo = r.combo
            n.maxCombo = r.maxCombo
            n.yellowHearts = r.yellowHearts
            n.blocksByStep = r.blocksByStep
            n.hintRemaining = r.hintRemaining
            n.hintInventory = r.hintInventory
            n.keys = r.hintRemaining + r.hintInventory
            var mapped: [String: CourseAnswerRecord] = [:]
            for (key, value) in r.answerResults {
                mapped[key] = CourseAnswerRecord(
                    correct: value.correct,
                    selectedId: value.selectedId,
                    wrongIds: Set(value.wrongIds),
                    settledCorrect: value.settledCorrect
                )
            }
            n.answerResults = mapped
        }
        return n
    }
    static func applyAnswerRemote(
        _ s: CourseState,
        selectedId: String,
        correct: Bool,
        xpDelta: Int,
        coinsDelta: Int,
        combo: Int,
        maxCombo: Int,
        courseXp: Int,
        focusRemaining: Int,
        yellowHearts: Int,
        hintRemaining: Int,
        hintInventory: Int,
        checkIn: Bool,
        eggDropped: Bool,
        focusExhausted: Bool,
        alreadySettled: Bool,
        showAnswer: Bool
    ) -> CourseState {
        let key = "step:\(s.stepIndex):q:\(s.questionIndex)"
        var n = s
        n.practicedQuestions.insert(key)
        var rec = n.answerResults[key] ?? CourseAnswerRecord()
        if !correct && !selectedId.isEmpty { rec.wrongIds.insert(selectedId) }
        rec.correct = correct || rec.correct
        if !selectedId.isEmpty { rec.selectedId = selectedId }
        rec.settledCorrect = rec.settledCorrect || correct
        n.answerResults[key] = rec
        n.courseXp = courseXp
        n.maxCombo = maxCombo
        n.hearts = focusRemaining
        n.yellowHearts = yellowHearts
        n.hintRemaining = hintRemaining
        n.hintInventory = hintInventory
        n.keys = hintRemaining + hintInventory
        n.xp = courseXp
        n.focusExhausted = focusExhausted
        n.lastXpGain = xpDelta
        n.lastCoinsGain = coinsDelta
        if showAnswer {
            n.screen = .showAnswer
            if !selectedId.isEmpty { n.selectedChoiceId = selectedId }
            n.combo = 0
            n.rewardCombo = combo
            n.rewardShowEgg = eggDropped
            n.rewardShowCheckIn = checkIn
            return n
        }
        if correct {
            n.screen = .quizCorrectReward
            n.selectedChoiceId = selectedId
            n.combo = combo
            n.rewardCombo = combo
            n.rewardShowEgg = eggDropped
            n.rewardShowCheckIn = checkIn
            return n
        }
        n.screen = .quizWrong
        n.selectedChoiceId = selectedId
        if !selectedId.isEmpty { n.wrongChoiceIds.insert(selectedId) }
        n.combo = 0
        n.rewardCombo = 0
        n.rewardShowEgg = false
        n.rewardShowCheckIn = false
        return n
    }

    static func selectChoice(_ s: CourseState, id: String) -> CourseState {
        let after = applyLocalAnswerFeedback(s, id: id)
        guard after != s else { return s }
        var n = after
        if after.screen == .quizCorrectReward {
            n.lastXpGain = 10
            n.xp += 10
        } else if after.screen == .quizWrong {
            n.hearts = max(0, n.hearts - 1)
        }
        return n
    }
    static func dismissReward(_ s: CourseState) -> CourseState { guard s.screen == .quizCorrectReward else { return s }; var n = s; n.screen = .quizExplained; return n }
    static func openAskFollowup(_ s: CourseState) -> CourseState { var n = s; n.screen = .askFollowup; return n }
    static func openAskInput(_ s: CourseState) -> CourseState { var n = s; n.screen = .askInput; return n }
    static func closeAskInput(_ s: CourseState) -> CourseState { var n = s; n.screen = .askFollowup; n.askDraft = ""; return n }
    static func openHint(_ s: CourseState) -> CourseState {
        var n = s
        let q = currentQuestion(s)
        switch q.hintMode {
        case "remove_option":
            n.screen = .hint
            if !q.hintRemoveOptionId.isEmpty { n.eliminatedOptionIds = [q.hintRemoveOptionId] }
        case "first_letter":
            n.screen = .hint
            n.hintLetter = q.hintFirstLetter
        default:
            n.screen = .hint
        }
        return n
    }
    static func openShowAnswer(_ s: CourseState) -> CourseState { var n = s; n.screen = .showAnswer; n.selectedChoiceId = currentQuestion(s).choices.first { $0.correct }?.id; return n }
    static func openExplainWhy(_ s: CourseState) -> CourseState { var n = s; n.screen = .explainWhy; return n }
    static func undo(_ s: CourseState) -> CourseState {
        var n = s
        switch s.screen {
        case .quizWrong, .hint, .showAnswer, .explainWhy, .quizExplained, .askFollowup, .askInput, .quizCorrectReward:
            n.screen = .quiz; n.selectedChoiceId = nil; n.wrongChoiceIds = []
        case .quiz: n.screen = .stepExplain
        default: break
        }
        return n
    }
    static func showsUndo(_ screen: CourseScreen) -> Bool {
        [.stepExplain, .quiz, .quizWrong, .quizCorrectReward, .quizExplained, .askFollowup, .hint, .showAnswer, .explainWhy].contains(screen)
    }
    static func showsRedo(_ screen: CourseScreen) -> Bool {
        [.quiz, .quizWrong, .quizCorrectReward, .hint, .showAnswer, .explainWhy].contains(screen)
    }
    static func showsChatBubble(_ screen: CourseScreen) -> Bool { screen == .stepExplain }
    static func showsSquareTrail(_ screen: CourseScreen) -> Bool { screen == .quizExplained || screen == .askFollowup }

    static let stageClosing = "贯穿全程的是 ADS：它通过 PPL 编排全流程自动化任务，并提供发布、环境、测试与监控等底层技能。"

    static let questionQ07 = "q07"
    static let questionQ08 = "q08"
    static let questionChannels = "channels"
    static let questionQ10 = "q10"

    /// 一道题的静态 mock：题干、选项、难度标记与本题讲解。
    struct CourseQuestion: Equatable {
        let id: String
        let hard: Bool
        let question: String
        let choices: [CourseQuizChoice]
        let explanation: String
        var hintMode: String = ""
        var hintRemoveOptionId: String = ""
        var hintFirstLetter: String = ""
        var cardType: String = "single_choice"
    }

    static let questions: [String: CourseQuestion] = [
        questionQ07: CourseQuestion(id: questionQ07, hard: true, question: quizQuestion, choices: quizChoices, explanation: explainBody),
        questionQ08: CourseQuestion(id: questionQ08, hard: false, question: quiz08Mock.question, choices: quiz08Mock.choices, explanation: ""),
        questionChannels: CourseQuestion(id: questionChannels, hard: false, question: channelsQuestion, choices: channelsChoices, explanation: channelsExplainBody),
        questionQ10: CourseQuestion(id: questionQ10, hard: true, question: quiz10Mock.question, choices: quiz10Mock.choices, explanation: explainedBody),
    ]

    static func currentQuestion(_ s: CourseState) -> CourseQuestion {
        if let step = currentStep(s), !step.questions.isEmpty {
            let idx = min(max(s.questionIndex, 0), step.questions.count - 1)
            let q = step.questions[idx]
            let choices = q.choices
                .filter { s.eliminatedOptionIds.isEmpty || !s.eliminatedOptionIds.contains($0.id) }
                .map { CourseQuizChoice(id: $0.id, text: $0.text, correct: $0.correct) }
            let finalChoices = choices.isEmpty ? q.choices.map { CourseQuizChoice(id: $0.id, text: $0.text, correct: $0.correct) } : choices
            return CourseQuestion(
                id: q.id,
                hard: false,
                question: q.question,
                choices: finalChoices,
                explanation: q.explanation,
                hintMode: q.hintMode,
                hintRemoveOptionId: q.hintRemoveOptionId,
                hintFirstLetter: q.hintFirstLetter,
                cardType: q.cardType
            )
        }
        return questions[s.questionId] ?? questions[questionQ07]!
    }

    /// 每个课程状态对应 deliver-v9 一帧的静态 mock（仅作各帧样例记录；实时流程的题目、爱心与经验取自会话状态）。
    struct FrameMock: Equatable {
        let step: Int
        let keys: Int
        let hearts: Int
        let xp: Int
        let hard: Bool
        let question: String
        let choices: [CourseQuizChoice]
        var wrongChoiceId: String? = nil
    }

    static let quiz07Mock = FrameMock(step: 5, keys: 5, hearts: 15, xp: 0, hard: true, question: quizQuestion, choices: quizChoices)
    static let quiz08Mock = FrameMock(
        step: 2, keys: 5, hearts: 14, xp: 0, hard: false,
        question: "在 Badcase 的自动化归因分析流程中，哪个步骤在完成前需要人工确认，以防止误判的 Badcase 浪费后续修复资源？",
        choices: [
            .init(id: "a", text: "跟踪 issue 状态", correct: false),
            .init(id: "b", text: "自动化分析", correct: false),
            .init(id: "c", text: "创建 issue", correct: true),
            .init(id: "d", text: "主动获取 Badcase", correct: false),
        ],
        wrongChoiceId: "a"
    )
    static let channelsQuestion = "Badcase 可以从哪些渠道流入系统？"
    static let channelsChoices: [CourseQuizChoice] = [
        .init(id: "a", text: "仅测试报告", correct: false),
        .init(id: "b", text: "线上反馈和测试报告", correct: true),
        .init(id: "c", text: "仅线上反馈", correct: false),
        .init(id: "d", text: "仅内部评审", correct: false),
    ]
    static let quiz10Mock = FrameMock(
        step: 5, keys: 5, hearts: 7, xp: 220, hard: true,
        question: "在发布流程中，Agent 自动完成了代码合并、灰度流量开启和生产发布确认。哪一步操作违背了流程中人工负责的原则？",
        choices: [
            .init(id: "a", text: "灰度环境更新", correct: false),
            .init(id: "b", text: "灰度流量开启", correct: false),
            .init(id: "c", text: "生产发布确认", correct: true),
            .init(id: "d", text: "代码合并", correct: false),
        ]
    )

    static func frameMock(_ screen: CourseScreen) -> FrameMock {
        switch screen {
        case .quizWrong: return quiz08Mock
        case .quizCorrectReward: return FrameMock(step: 2, keys: 5, hearts: 15, xp: 10, hard: false, question: channelsQuestion, choices: channelsChoices)
        case .hint, .showAnswer, .explainWhy: return FrameMock(step: 2, keys: 5, hearts: 15, xp: 0, hard: false, question: channelsQuestion, choices: channelsChoices)
        case .quizExplained: return quiz10Mock
        case .stepExplain: return FrameMock(step: 1, keys: 5, hearts: 15, xp: 0, hard: false, question: "", choices: [])
        case .askFollowup, .askInput: return FrameMock(step: 5, keys: 5, hearts: 15, xp: 0, hard: false, question: "", choices: [])
        default: return quiz07Mock
        }
    }

    static func xpLabel(_ xp: Int) -> String { "+ \(xp)" }
    static func correctChoiceId(for screen: CourseScreen) -> String? { frameMock(screen).choices.first { $0.correct }?.id }

    static let explainedBody = "发布流程把人工确认留在最后一道关口。代码合并和灰度流量开启可以由 Agent 自动完成；生产发布确认必须由人把关，Agent 代替确认就违背了人工负责的原则。"
    static let channelsExplainBody = "Badcase 会从线上反馈和测试报告多个渠道流入系统，而不是单一来源。只看测试报告或只看线上反馈都会漏掉另一类问题。"

    static let conversationIntro = "通过这种「先试水、后推广」的方式，我们把线上故障的风险降到了最低！还有哪个环节让你觉得好奇吗？ ✨"
    static let conversationUser = "像给5岁孩子一样讲解"
    static let conversationReplyLead = "把新软件放出来的时候，不能一下子让所有小朋友都玩。万一有大怪兽（Bug）怎么办？所以我们要分三步走："
    static let conversationBullets: [(String, String)] = [
        ("试玩一下下（灰度发布）", "：先只让 5% 的流量去玩新游戏。"),
        ("旁边观察（监控报警）", "：发现不对就马上停下来。"),
        ("大家一起玩（生产发布）", "：确认没问题后再全量开放。"),
    ]
    static let askPlaceholder = "提问..."

    static func isConversation(_ screen: CourseScreen) -> Bool { screen == .askFollowup || screen == .askInput }
    static func showsContinue(_ screen: CourseScreen) -> Bool {
        [.stepExplain, .quiz, .hint, .quizWrong, .showAnswer, .explainWhy, .quizExplained, .askFollowup].contains(screen)
    }
    static func showsQuizTools(_ screen: CourseScreen) -> Bool {
        [.quiz, .quizWrong, .quizCorrectReward, .quizExplained, .hint, .showAnswer, .explainWhy].contains(screen)
    }

    static func continueOrSkipQuestion(_ s: CourseState) -> CourseState { continueAfterQuestion(s) }

    static func typeLabel(_ cardType: String) -> String {
        switch cardType {
        case "multiple_choice": return "多选题"
        case "true_false": return "判断题"
        default: return "单选题"
        }
    }

    static func stayedOnExplainWithoutQuestions(before: CourseState, after: CourseState) -> Bool {
        guard before.screen == .stepExplain, after.screen == .stepExplain, before.stepIndex == after.stepIndex else { return false }
        guard let step = currentStep(after) else { return false }
        return step.questions.isEmpty
    }
}

