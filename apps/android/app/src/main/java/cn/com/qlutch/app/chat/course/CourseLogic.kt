package cn.com.qlutch.app.chat.course

/**
 * Static AI-tutor course flow for deliver-v9.
 * Mock content mirrors the locked preview frames; no new API this round.
 */
internal object CourseLogic {
    enum class Screen {
        OutlineGenerating,
        OutlineDone,
        CourseLoading,
        StepExplain,
        Quiz,
        QuizWrong,
        QuizCorrectReward,
        QuizExplained,
        AskFollowup,
        AskInput,
        Hint,
        ShowAnswer,
        ExplainWhy,
    }

    data class OutlineStep(val index: Int, val title: String)

    data class StageItem(val index: Int, val title: String, val body: String)

    data class QuizChoice(val id: String, val text: String, val correct: Boolean)

    data class State(
        val courseTitle: String,
        val screen: Screen = Screen.OutlineGenerating,
        val stepIndex: Int = 1,
        val keys: Int = 5,
        val hearts: Int = 15,
        val xp: Int = 0,
        val selectedChoiceId: String? = null,
        val lastXpGain: Int = 0,
        /** Ask-input draft; display only. */
        val askDraft: String = "",
    )

    val outlineSteps = listOf(
        OutlineStep(1, "Badcase 自动化修复流程概览"),
        OutlineStep(2, "Badcase 采集与分析"),
        OutlineStep(3, "Coding Agentic Loop"),
        OutlineStep(4, "持续评估"),
        OutlineStep(5, "持续部署"),
    )

    val stageItems = listOf(
        StageItem(
            1,
            "Badcase 采集与分析",
            "多渠道 Badcase 采集，Agent 自动根因分析、建单，人工确认后再进入自动化。",
        ),
        StageItem(
            2,
            "Coding Agentic Loop",
            "Agent Team 设计修复方案、编码、部署测试环境并自测。",
        ),
        StageItem(
            3,
            "持续评估",
            "发布前与灰度测试，输出门禁决策摘要报告。",
        ),
        StageItem(
            4,
            "持续部署",
            "代码 PR、灰度、监控、生产发布；异常时人工介入。",
        ),
    )

    val quizQuestion =
        "灰度发布期间，监控发现新版本错误率明显上升。按照流程设计，下一步应该怎么做？"
    val quizChoices = listOf(
        QuizChoice("a", "立即全量发布到生产", false),
        QuizChoice("b", "继续观察等待自动恢复", false),
        QuizChoice("c", "提示人工介入处理", true),
        QuizChoice("d", "自动回滚到旧版本", false),
    )
    const val correctChoiceId = "c"
    const val hardLabel = "困难"
    const val explainBody =
        "灰度期错误率上升时，流程要求先提示人工介入，而不是自动全量或盲目回滚。"
    const val hintBody = "想想灰度发布的安全闸门：异常时谁来做最终判断？"
    const val followupReply = "灰度监控告警后，值班同学会先确认影响面，再决定回滚或修复热补丁。"
    const val moreDetailPrompt = "告诉我更多细节"

    fun initial(courseTitle: String): State =
        State(courseTitle = courseTitle.ifBlank { "Badcase 自动化修复流程" })

    fun afterOutlineReady(state: State): State = state.copy(screen = Screen.OutlineDone)

    fun startCourse(state: State): State = state.copy(screen = Screen.CourseLoading)

    fun afterCourseLoaded(state: State): State =
        state.copy(screen = Screen.StepExplain, stepIndex = 1)

    fun continueFromExplain(state: State): State =
        state.copy(
            screen = Screen.Quiz,
            stepIndex = 5,
            selectedChoiceId = null,
            xp = 0,
        )

    fun selectChoice(state: State, id: String): State {
        if (state.screen != Screen.Quiz && state.screen != Screen.Hint &&
            state.screen != Screen.ShowAnswer && state.screen != Screen.ExplainWhy
        ) {
            return state
        }
        val correct = id == correctChoiceId
        return if (correct) {
            state.copy(
                screen = Screen.QuizCorrectReward,
                selectedChoiceId = id,
                lastXpGain = 10,
                xp = state.xp + 10,
            )
        } else {
            state.copy(
                screen = Screen.QuizWrong,
                selectedChoiceId = id,
                hearts = (state.hearts - 1).coerceAtLeast(0),
            )
        }
    }

    fun dismissReward(state: State): State =
        if (state.screen == Screen.QuizCorrectReward) state.copy(screen = Screen.QuizExplained) else state

    fun openAskFollowup(state: State): State = state.copy(screen = Screen.AskFollowup)

    fun openAskInput(state: State): State = state.copy(screen = Screen.AskInput)

    fun closeAskInput(state: State): State = state.copy(screen = Screen.AskFollowup, askDraft = "")

    fun openHint(state: State): State = state.copy(screen = Screen.Hint)

    fun openShowAnswer(state: State): State =
        state.copy(screen = Screen.ShowAnswer, selectedChoiceId = correctChoiceId)

    fun openExplainWhy(state: State): State = state.copy(screen = Screen.ExplainWhy)

    fun undo(state: State): State = when (state.screen) {
        Screen.QuizWrong, Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
        Screen.QuizExplained, Screen.AskFollowup, Screen.AskInput,
        Screen.QuizCorrectReward -> state.copy(
            screen = Screen.Quiz,
            selectedChoiceId = null,
        )
        Screen.Quiz -> state.copy(screen = Screen.StepExplain, stepIndex = 1)
        else -> state
    }

    fun redo(state: State): State = when (state.screen) {
        Screen.Quiz -> continueFromExplain(state.copy(screen = Screen.StepExplain))
        Screen.StepExplain -> continueFromExplain(state)
        else -> state
    }

    fun showsUndo(screen: Screen): Boolean = screen in setOf(
        Screen.StepExplain, Screen.Quiz, Screen.QuizWrong, Screen.QuizCorrectReward,
        Screen.QuizExplained, Screen.AskFollowup, Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
    )

    fun showsRedo(screen: Screen): Boolean = screen in setOf(
        Screen.Quiz, Screen.QuizWrong, Screen.QuizCorrectReward,
        Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
    )

    fun showsChatBubble(screen: Screen): Boolean = screen == Screen.StepExplain

    fun showsSquareTrail(screen: Screen): Boolean =
        screen == Screen.QuizExplained || screen == Screen.AskFollowup
}
