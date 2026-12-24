import Foundation
import SwiftUI

enum CourseScreen: Equatable {
    case outlineGenerating, outlineDone, courseLoading, stepExplain, quiz, quizWrong, quizCorrectReward, quizExplained, askFollowup, askInput, hint, showAnswer, explainWhy
}

struct CourseOutlineStep: Equatable { let index: Int; let title: String }
struct CourseStageItem: Equatable { let index: Int; let title: String; let body: String }
struct CourseQuizChoice: Equatable { let id: String; let text: String; let correct: Bool }

struct CourseState: Equatable {
    var courseTitle: String
    var screen: CourseScreen = .outlineGenerating
    var stepIndex: Int = 1
    var keys: Int = 5
    var hearts: Int = 15
    var xp: Int = 0
    var selectedChoiceId: String? = nil
    var lastXpGain: Int = 0
    var askDraft: String = ""
}

enum CourseLogic {
    static let outlineSteps: [CourseOutlineStep] = [
        .init(index: 1, title: "Badcase 自动化修复流程概览"),
        .init(index: 2, title: "Badcase 采集与分析"),
        .init(index: 3, title: "Coding Agentic Loop"),
        .init(index: 4, title: "持续评估"),
        .init(index: 5, title: "持续部署"),
    ]
    static let stageItems: [CourseStageItem] = [
        .init(index: 1, title: "Badcase 采集与分析", body: "多渠道 Badcase 采集，Agent 自动根因分析、建单，人工确认后再进入自动化。"),
        .init(index: 2, title: "Coding Agentic Loop", body: "Agent Team 设计修复方案、编码、部署测试环境并自测。"),
        .init(index: 3, title: "持续评估", body: "发布前与灰度测试，输出门禁决策摘要报告。"),
        .init(index: 4, title: "持续部署", body: "代码 PR、灰度、监控、生产发布；异常时人工介入。"),
    ]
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
    static func afterCourseLoaded(_ s: CourseState) -> CourseState { var n = s; n.screen = .stepExplain; n.stepIndex = 1; return n }
    static func continueFromExplain(_ s: CourseState) -> CourseState { var n = s; n.screen = .quiz; n.stepIndex = 5; n.selectedChoiceId = nil; n.xp = 0; return n }
    static func selectChoice(_ s: CourseState, id: String) -> CourseState {
        guard s.screen == .quiz || s.screen == .hint || s.screen == .showAnswer || s.screen == .explainWhy else { return s }
        var n = s; n.selectedChoiceId = id
        if id == correctChoiceId { n.screen = .quizCorrectReward; n.lastXpGain = 10; n.xp += 10 }
        else { n.screen = .quizWrong; n.hearts = max(0, n.hearts - 1) }
        return n
    }
    static func dismissReward(_ s: CourseState) -> CourseState { guard s.screen == .quizCorrectReward else { return s }; var n = s; n.screen = .quizExplained; return n }
    static func openAskFollowup(_ s: CourseState) -> CourseState { var n = s; n.screen = .askFollowup; return n }
    static func openAskInput(_ s: CourseState) -> CourseState { var n = s; n.screen = .askInput; return n }
    static func closeAskInput(_ s: CourseState) -> CourseState { var n = s; n.screen = .askFollowup; n.askDraft = ""; return n }
    static func openHint(_ s: CourseState) -> CourseState { var n = s; n.screen = .hint; return n }
    static func openShowAnswer(_ s: CourseState) -> CourseState { var n = s; n.screen = .showAnswer; n.selectedChoiceId = correctChoiceId; return n }
    static func openExplainWhy(_ s: CourseState) -> CourseState { var n = s; n.screen = .explainWhy; return n }
    static func undo(_ s: CourseState) -> CourseState {
        var n = s
        switch s.screen {
        case .quizWrong, .hint, .showAnswer, .explainWhy, .quizExplained, .askFollowup, .askInput, .quizCorrectReward:
            n.screen = .quiz; n.selectedChoiceId = nil
        case .quiz: n.screen = .stepExplain; n.stepIndex = 1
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
}

