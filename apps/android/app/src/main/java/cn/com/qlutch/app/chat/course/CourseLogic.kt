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

    data class OutlineStep(val index: Int, val title: String, val originalIndex: Int = index)

    data class CourseContent(
        val courseTitle: String,
        val steps: List<CourseStep>,
    )

    data class CourseStep(
        val index: Int,
        val title: String,
        val explainLead: String,
        val listTitle: String,
        val items: List<StageItem>,
        val closing: String,
        val questions: List<CourseQuestion>,
        val explainMoreLead: String,
        val explainMoreBullets: List<Pair<String, String>>,
        val moreDetailsLead: String,
        val moreDetailsBullets: List<Pair<String, String>>,
    )

    data class StageItem(val index: Int, val title: String, val body: String)

    data class QuizChoice(val id: String, val text: String, val correct: Boolean)

    data class State(
        val courseFinished: Boolean = false,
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
        /** 当前题目：同一道题贯穿作答、答错、答对奖励、提示、显示答案与讲解，不随状态换成别帧的样例题。 */
        val questionId: String = QUESTION_Q07,
        val courseId: String = "",
        val nodeId: String = "",
        val content: CourseContent? = null,
        val questionIndex: Int = 0,
        val eliminatedOptionIds: Set<String> = emptySet(),
        /** 本题已点错的选项；保持粉红，直到本题结束或点左下撤销。 */
        val wrongChoiceIds: Set<String> = emptySet(),
        val hintLetter: String = "",
        val askUser: String = "",
        val askLead: String = "",
        val askBullets: List<Pair<String, String>> = emptyList(),
        /** 已有一次真实追问/讲解回复；为 true 时空 bullets 不再回落到样例。 */
        val askReplied: Boolean = false,
        val loadError: String = "",
        val accentColor: String = "#6C5CE7",
        val editingOutline: Boolean = false,
        val uncheckedOriginalIndexes: Set<Int> = emptySet(),
        val deletedOriginalIndexes: Set<Int> = emptySet(),
        val outlineExpanded: Boolean = false,
        val learnedExplains: Set<String> = emptySet(),
        val practicedQuestions: Set<String> = emptySet(),
        val answerResults: Map<String, CourseLogicExt.AnswerResult> = emptyMap(),
        val viewedScreens: List<CourseLogicExt.ViewedScreen> = emptyList(),
        val viewPos: Int = -1,
        val combo: Int = 0,
        val maxCombo: Int = 0,
        val courseXp: Int = 0,
        val hintRemaining: Int = 5,
        val hintInventory: Int = 0,
        val yellowHearts: Int = 0,
        val focusExhausted: Boolean = false,
        val showStepPicker: Boolean = false,
        val showMoreMenu: Boolean = false,
        val showDeleteConfirm: Boolean = false,
        val askComposerOpen: Boolean = false,
        val rewardCombo: Int = 0,
        val rewardShowEgg: Boolean = false,
        val rewardShowCheckIn: Boolean = false,
        val rewardYellowDropped: Boolean = false,
        val rewardStreakDayCount: Int? = null,
        val rewardPracticeDay: String = "",
        val rewardStreakDayTextShown: Boolean = false,
        val rewardSettlementReady: Boolean = false,
        val rewardAwaitingSettlement: Boolean = false,
        val lastCoinsGain: Int = 0,
        val blocksByStep: Map<Int, List<CourseLogicExt.ExplainBlock>> = emptyMap(),
    )

    fun outlineStepsFor(state: State): List<OutlineStep> {
        val content = state.content ?: return outlineSteps
        return CourseLogicExt.renumberedOutline(content.steps, state.deletedOriginalIndexes)
    }

    fun outlineCollapsedLimit(): Int = 4

    fun remainingHiddenCount(state: State): Int {
        val all = outlineStepsFor(state)
        if (state.outlineExpanded) return 0
        return (all.size - outlineCollapsedLimit()).coerceAtLeast(0)
    }

    fun outlineVisibleSteps(state: State): List<OutlineStep> {
        val all = outlineStepsFor(state)
        if (state.outlineExpanded) return all
        return all.take(outlineCollapsedLimit())
    }

    fun canStartCourse(state: State): Boolean {
        val vis = outlineStepsFor(state)
        if (vis.isEmpty()) return false
        if (!state.editingOutline) return true
        val kept = vis.filter { it.originalIndex !in state.uncheckedOriginalIndexes }
        return kept.isNotEmpty()
    }

    fun openStepFromOutline(state: State, originalIndex: Int): State {
        val outlineView = CourseLogicExt.ViewedScreen("outline", 0, 0, Screen.OutlineDone)
        val explainView = CourseLogicExt.ViewedScreen("explain", originalIndex, 0, Screen.StepExplain)
        return state.copy(
            screen = Screen.StepExplain,
            stepIndex = originalIndex,
            questionIndex = 0,
            selectedChoiceId = null,
            wrongChoiceIds = emptySet(),
            eliminatedOptionIds = emptySet(),
            hintLetter = "",
            askComposerOpen = false,
            editingOutline = false,
            viewedScreens = listOf(outlineView, explainView),
            viewPos = 1,
        )
    }

    fun jumpToStepFromPicker(state: State, originalIndex: Int): State {
        if (originalIndex == state.stepIndex && state.screen == Screen.StepExplain) {
            return state.copy(showStepPicker = false)
        }
        val prev = CourseLogicExt.ViewedScreen(
            kind = "prev",
            originalStepIndex = state.stepIndex,
            questionIndex = state.questionIndex,
            screen = state.screen,
        )
        val list = state.viewedScreens + prev + CourseLogicExt.ViewedScreen("explain", originalIndex, 0, Screen.StepExplain)
        return state.copy(
            showStepPicker = false,
            screen = Screen.StepExplain,
            stepIndex = originalIndex,
            questionIndex = 0,
            selectedChoiceId = null,
            wrongChoiceIds = emptySet(),
            eliminatedOptionIds = emptySet(),
            hintLetter = "",
            askComposerOpen = false,
            viewedScreens = list,
            viewPos = list.lastIndex,
        )
    }

    fun applyAnswerRemote(
        state: State,
        selectedId: String,
        correct: Boolean,
        xpDelta: Int,
        coinsDelta: Int,
        combo: Int,
        maxCombo: Int,
        courseXp: Int,
        focusRemaining: Int,
        yellowHearts: Int,
        hintRemaining: Int,
        hintInventory: Int,
        checkIn: Boolean,
        eggDropped: Boolean,
        focusExhausted: Boolean,
        alreadySettled: Boolean,
        showAnswer: Boolean,
    ): State {
        val key = CourseLogicExt.questionKey(state.stepIndex, state.questionIndex)
        val prev = state.answerResults[key] ?: CourseLogicExt.AnswerResult()
        val wrongIds = if (!correct && selectedId.isNotBlank()) prev.wrongIds + selectedId else prev.wrongIds
        val updated = prev.copy(
            correct = correct || prev.correct,
            selectedId = if (selectedId.isNotBlank()) selectedId else prev.selectedId,
            wrongIds = wrongIds,
            showedAnswer = prev.showedAnswer || showAnswer,
            everWrong = prev.everWrong || (!correct && !showAnswer),
            settledCorrect = prev.settledCorrect || correct,
        )
        val practiced = state.practicedQuestions + key
        return if (showAnswer) {
            state.copy(
                screen = Screen.ShowAnswer,
                selectedChoiceId = if (selectedId.isNotBlank()) selectedId else state.selectedChoiceId,
                practicedQuestions = practiced,
                answerResults = state.answerResults + (key to updated),
                courseXp = courseXp,
                combo = 0,
                maxCombo = maxCombo,
                hearts = focusRemaining,
                yellowHearts = yellowHearts,
                hintRemaining = hintRemaining,
                hintInventory = hintInventory,
                keys = hintRemaining + hintInventory,
                xp = courseXp,
                focusExhausted = focusExhausted,
                lastXpGain = xpDelta,
                lastCoinsGain = coinsDelta,
                rewardCombo = combo,
                rewardShowEgg = eggDropped,
                rewardShowCheckIn = checkIn,
            )
        } else if (correct) {
            state.copy(
                screen = Screen.QuizCorrectReward,
                selectedChoiceId = selectedId,
                practicedQuestions = practiced,
                answerResults = state.answerResults + (key to updated),
                courseXp = courseXp,
                combo = combo,
                maxCombo = maxCombo,
                hearts = focusRemaining,
                yellowHearts = yellowHearts,
                hintRemaining = hintRemaining,
                hintInventory = hintInventory,
                keys = hintRemaining + hintInventory,
                xp = courseXp,
                focusExhausted = focusExhausted,
                lastXpGain = xpDelta,
                lastCoinsGain = coinsDelta,
                rewardCombo = combo,
                rewardShowEgg = eggDropped,
                rewardShowCheckIn = checkIn,
            )
        } else {
            state.copy(
                screen = Screen.QuizWrong,
                selectedChoiceId = selectedId,
                wrongChoiceIds = state.wrongChoiceIds + selectedId,
                practicedQuestions = practiced,
                answerResults = state.answerResults + (key to updated),
                courseXp = courseXp,
                combo = 0,
                maxCombo = maxCombo,
                hearts = focusRemaining,
                yellowHearts = yellowHearts,
                hintRemaining = hintRemaining,
                hintInventory = hintInventory,
                keys = hintRemaining + hintInventory,
                xp = courseXp,
                focusExhausted = focusExhausted,
                lastXpGain = 0,
                lastCoinsGain = 0,
                rewardCombo = 0,
                rewardShowEgg = false,
                rewardShowCheckIn = false,
            )
        }
    }


    fun currentStep(state: State): CourseStep? =
        state.content?.steps?.firstOrNull { it.index == state.stepIndex }

    fun stageLead(state: State): String =
        if (state.content != null) currentStep(state)?.explainLead.orEmpty()
        else "先从整体上看，Badcase 自动化修复被拆成几个连续阶段。"

    fun stageItemsFor(state: State): List<StageItem> =
        if (state.content != null) currentStep(state)?.items.orEmpty() else stageItems

    fun stageListTitleFor(state: State): String {
        if (state.content == null) return "Badcase 自动化修复四阶段"
        val step = currentStep(state)
        return step?.listTitle?.takeIf { it.isNotBlank() } ?: step?.title.orEmpty()
    }

    fun stageClosingFor(state: State): String =
        if (state.content != null) currentStep(state)?.closing.orEmpty() else stageClosing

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
            "多渠道收集 Badcase，由 Agent 自动归因分析并创建 issue，人工确认后启动。",
        ),
        StageItem(
            2,
            "Coding Agentic Loop",
            "Agent Team 设计修复方案、编码、部署测试环境并自测。",
        ),
        StageItem(
            3,
            "持续评估",
            "预发测试、灰度测试，由门禁决策汇总报告。",
        ),
        StageItem(
            4,
            "持续部署",
            "代码 PR、灰度发布、监控与生产部署，异常时提示人工介入。",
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

    fun afterCourseLoaded(state: State): State {
        val explain = CourseLogicExt.ViewedScreen("explain", 1, 0, Screen.StepExplain)
        return state.copy(
            screen = Screen.StepExplain,
            stepIndex = 1,
            viewedScreens = listOf(explain),
            viewPos = 0,
        )
    }

    fun continueFromExplain(state: State): State {
        val learned = state.learnedExplains + CourseLogicExt.explainKey(state.stepIndex)
        val leaving = CourseLogicExt.ViewedScreen("explain", state.stepIndex, 0, Screen.StepExplain)
        val viewed = if (state.viewedScreens.lastOrNull() == leaving) state.viewedScreens else state.viewedScreens + leaving
        val base = state.copy(
            learnedExplains = learned,
            viewedScreens = if (state.viewPos == viewed.lastIndex - 1 || state.viewPos < 0) viewed else state.viewedScreens,
            viewPos = if (state.viewPos < 0) viewed.lastIndex else (if (state.viewPos == viewed.lastIndex - 1) viewed.lastIndex else state.viewPos),
            askComposerOpen = false,
        )
        val step = currentStep(base)
        if (step == null) {
            // Mock / no content: keep legacy path into quiz (frame quiz uses step 5).
            return recordQuizView(
                restoreAnsweredQuestion(
                    base.copy(
                        screen = Screen.Quiz,
                        stepIndex = 5,
                        questionIndex = 0,
                        selectedChoiceId = null,
                        wrongChoiceIds = emptySet(),
                        eliminatedOptionIds = emptySet(),
                        hintLetter = "",
                    ),
                ),
            )
        }
        return if (step.questions.isEmpty()) {
            recordShownScreen(state, advanceAfterExplainOnly(base))
        } else {
            val next = restoreAnsweredQuestion(
                base.copy(
                    screen = Screen.Quiz,
                    questionIndex = 0,
                    selectedChoiceId = null,
                    wrongChoiceIds = emptySet(),
                    eliminatedOptionIds = emptySet(),
                    hintLetter = "",
                ),
            )
            recordQuizView(next)
        }
    }


    /** 进入已做题时按 answerResults 恢复，判定与 restoreViewed 的 quiz 分支一致。没有记录则保持未作答。 */
    private fun restoreAnsweredQuestion(state: State): State {
        val key = CourseLogicExt.questionKey(state.stepIndex, state.questionIndex)
        val result = state.answerResults[key] ?: return state
        val lockedCorrect = result.settledCorrect || result.correct
        return state.copy(
            screen = if (lockedCorrect) Screen.QuizExplained else Screen.Quiz,
            selectedChoiceId = result.selectedId.ifBlank { null },
            wrongChoiceIds = result.wrongIds,
            eliminatedOptionIds = emptySet(),
            hintLetter = "",
        )
    }

    private fun quizScreen(screen: Screen): Boolean = screen in setOf(
        Screen.Quiz, Screen.QuizWrong, Screen.QuizCorrectReward, Screen.QuizExplained,
        Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
    )

    /** 点选当下按本地 correct 显示对错，并写入 answerResults。不改红心、经验和奖励，奖励等结算返回。
     *  多选：点中正确项但未选全时留在本题，不进入已答对；选全正确项才进入答对。 */
    fun applyLocalAnswerFeedback(state: State, id: String): State {
        if (state.screen != Screen.Quiz && state.screen != Screen.Hint &&
            state.screen != Screen.ShowAnswer && state.screen != Screen.ExplainWhy &&
            state.screen != Screen.QuizWrong
        ) {
            return state
        }
        if (id in state.wrongChoiceIds) return state
        val q = currentQuestion(state)
        val multi = q.cardType == "multiple_choice"
        val correctIds = q.choices.filter { it.correct }.map { it.id }.toSet()
        val optionCorrect = id in correctIds
        val key = CourseLogicExt.questionKey(state.stepIndex, state.questionIndex)
        val prev = state.answerResults[key] ?: CourseLogicExt.AnswerResult()
        val priorSelected = if (multi) {
            prev.selectedId.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        } else {
            mutableSetOf()
        }
        if (optionCorrect) priorSelected.add(id)
        val selectedIds: Set<String> = if (multi) priorSelected else setOf(id)
        val wrongIds = if (!optionCorrect && id.isNotBlank()) prev.wrongIds + id else prev.wrongIds
        val multiComplete = multi && correctIds.isNotEmpty() && selectedIds.containsAll(correctIds)
        val settledNow = if (multi) multiComplete else optionCorrect
        val updated = prev.copy(
            correct = settledNow || prev.correct,
            selectedId = if (multi) selectedIds.joinToString(",") else id,
            wrongIds = wrongIds,
            everWrong = prev.everWrong || !optionCorrect,
            settledCorrect = prev.settledCorrect || settledNow,
        )
        val practiced = state.practicedQuestions + key
        return when {
            multi && optionCorrect && !multiComplete -> state.copy(
                screen = Screen.Quiz,
                selectedChoiceId = id,
                practicedQuestions = practiced,
                answerResults = state.answerResults + (key to updated),
            )
            settledNow -> state.copy(
                screen = Screen.QuizCorrectReward,
                selectedChoiceId = id,
                practicedQuestions = practiced,
                answerResults = state.answerResults + (key to updated),
                lastXpGain = 0,
                lastCoinsGain = 0,
                rewardCombo = 0,
                rewardShowEgg = false,
                rewardShowCheckIn = false,
                rewardYellowDropped = false,
                rewardSettlementReady = false,
                rewardAwaitingSettlement = false,
            )
            else -> state.copy(
                screen = Screen.QuizWrong,
                selectedChoiceId = id,
                wrongChoiceIds = state.wrongChoiceIds + id,
                practicedQuestions = practiced,
                answerResults = state.answerResults + (key to updated),
            )
        }
    }

    /** 本次点选是否需要立刻发结算。多选未选全正确项时不发。 */
    fun shouldSettleAnswer(afterLocal: State): Boolean =
        afterLocal.screen == Screen.QuizCorrectReward || afterLocal.screen == Screen.QuizWrong

    fun isMultiPartialCorrect(before: State, after: State): Boolean {
        val q = currentQuestion(before)
        return q.cardType == "multiple_choice" && after.screen == Screen.Quiz
    }

    /** 结算返回只写结算数据。仍停在发出请求的那道题时，才补上奖励展示；已经离开的页面不改。 */
    fun applyAnswerSettlement(
        latest: State,
        stepIndex: Int,
        questionIndex: Int,
        selectedId: String,
        correct: Boolean,
        xpDelta: Int,
        coinsDelta: Int,
        combo: Int,
        maxCombo: Int,
        courseXp: Int,
        focusRemaining: Int,
        yellowHearts: Int,
        hintRemaining: Int,
        hintInventory: Int,
        checkIn: Boolean,
        eggDropped: Boolean,
        focusExhausted: Boolean,
        yellowDropped: Boolean = false,
        streakDayCount: Int? = null,
        practiceDay: String = "",
        streakDayTextShown: Boolean = false,
    ): State {
        val totals = latest.copy(
            courseXp = courseXp,
            maxCombo = maxCombo,
            hearts = focusRemaining,
            yellowHearts = yellowHearts,
            hintRemaining = hintRemaining,
            keys = hintRemaining + hintInventory,
            xp = courseXp,
            focusExhausted = focusExhausted,
            combo = if (correct) combo else 0,
        )
        val onQuestion = latest.stepIndex == stepIndex &&
            latest.questionIndex == questionIndex &&
            quizScreen(latest.screen)
        if (!onQuestion) return totals
        val key = CourseLogicExt.questionKey(stepIndex, questionIndex)
        val recorded = latest.answerResults[key]
        val localCorrect = if (recorded != null) recorded.settledCorrect || recorded.correct else correct
        return if (localCorrect) {
            totals.copy(
                screen = Screen.QuizCorrectReward,
                selectedChoiceId = if (selectedId.isNotBlank()) selectedId else totals.selectedChoiceId,
                lastXpGain = xpDelta,
                lastCoinsGain = coinsDelta,
                rewardCombo = combo,
                rewardShowEgg = eggDropped,
                rewardShowCheckIn = checkIn,
                rewardYellowDropped = yellowDropped,
                rewardStreakDayCount = streakDayCount ?: totals.rewardStreakDayCount,
                rewardPracticeDay = practiceDay.ifEmpty { totals.rewardPracticeDay },
                // 换了 UTC 练习日时，用这一次回包的已展示标记，不能把上一天的 true 粘过来。
                // 同一天后续结算若没带回标记，仍保留当天已经看到的已展示。
                rewardStreakDayTextShown = if (practiceDay.isNotEmpty() && practiceDay != totals.rewardPracticeDay) {
                    streakDayTextShown
                } else {
                    streakDayTextShown || totals.rewardStreakDayTextShown
                },
                rewardSettlementReady = true,
                rewardAwaitingSettlement = false,
                combo = combo,
            )
        } else {
            totals.copy(
                lastXpGain = 0,
                lastCoinsGain = 0,
                rewardCombo = 0,
                rewardShowEgg = false,
                rewardShowCheckIn = false,
                rewardYellowDropped = false,
                rewardSettlementReady = false,
                rewardAwaitingSettlement = false,
                combo = 0,
            )
        }
    }

    private fun recordQuizView(state: State): State {
        val vs = CourseLogicExt.ViewedScreen("quiz", state.stepIndex, state.questionIndex, Screen.Quiz)
        val list = state.viewedScreens
        val nextList = if (list.isEmpty() || list.last() != vs) list + vs else list
        return state.copy(viewedScreens = nextList, viewPos = nextList.lastIndex)
    }

    private fun advanceAfterExplainOnly(state: State): State {
        val vis = state.content?.steps?.filter { it.index !in state.deletedOriginalIndexes }.orEmpty()
        val idx = vis.indexOfFirst { it.index == state.stepIndex }
        if (idx < 0 || idx >= vis.lastIndex) {
            return state.copy(courseFinished = true)
        }
        val nextStep = vis[idx + 1]
        return state.copy(screen = Screen.StepExplain, stepIndex = nextStep.index, questionIndex = 0)
    }

    
    fun continueAfterQuestion(state: State): State {
        val content = state.content ?: return openAskFollowup(state)
        val step = content.steps.firstOrNull { it.index == state.stepIndex } ?: return state
        val nextQ = state.questionIndex + 1
        val advanced = if (nextQ < step.questions.size) {
            restoreAnsweredQuestion(
                state.copy(screen = Screen.Quiz, questionIndex = nextQ, selectedChoiceId = null, eliminatedOptionIds = emptySet(), hintLetter = "", wrongChoiceIds = emptySet()),
            )
        } else {
            advanceAfterStep(state)
        }
        return recordShownScreen(state, advanced)
    }

    fun advanceAfterStep(state: State): State {
        val vis = state.content?.steps?.filter { it.index !in state.deletedOriginalIndexes }.orEmpty()
        if (vis.isEmpty()) return state
        val idx = vis.indexOfFirst { it.index == state.stepIndex }
        if (idx < 0 || idx >= vis.lastIndex) {
            // Last step finished — leave (home / streak reminder). Path 6/7.
            return state.copy(courseFinished = true)
        }
        val nextStep = vis[idx + 1]
        return state.copy(
            screen = Screen.StepExplain,
            stepIndex = nextStep.index,
            questionIndex = 0,
            selectedChoiceId = null,
            eliminatedOptionIds = emptySet(),
            hintLetter = "",
            wrongChoiceIds = emptySet(),
        )
    }

    fun pageBack(state: State): State {
        if (state.viewPos <= 0 || state.viewedScreens.isEmpty()) return state
        val pos = state.viewPos - 1
        val vs = state.viewedScreens[pos]
        return restoreViewed(state, vs, pos)
    }

    fun pageForward(state: State): State {
        if (state.viewedScreens.isEmpty()) return state
        if (state.viewPos >= state.viewedScreens.lastIndex) return state
        val pos = state.viewPos + 1
        val vs = state.viewedScreens[pos]
        return restoreViewed(state, vs, pos)
    }

    fun canPageBack(state: State): Boolean = state.viewedScreens.isNotEmpty() && state.viewPos > 0

    fun canPageForward(state: State): Boolean =
        state.viewedScreens.isNotEmpty() && state.viewPos >= 0 && state.viewPos < state.viewedScreens.lastIndex

    /** 正常推进产生的新屏追加到看过的记录末尾。翻页只查看，不走这里。 */
    private fun recordShownScreen(before: State, after: State): State {
        if (after.screen == before.screen && after.stepIndex == before.stepIndex && after.questionIndex == before.questionIndex) {
            return after
        }
        val atLatest = before.viewPos < 0 || before.viewedScreens.isEmpty() || before.viewPos == before.viewedScreens.lastIndex
        if (!atLatest) return after
        val kind = when (after.screen) {
            Screen.Quiz, Screen.QuizWrong, Screen.QuizCorrectReward, Screen.QuizExplained, Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy -> "quiz"
            Screen.OutlineDone -> "outline"
            else -> "explain"
        }
        val vs = CourseLogicExt.ViewedScreen(kind, after.stepIndex, after.questionIndex, after.screen)
        val list = if (after.viewedScreens.size >= before.viewedScreens.size) after.viewedScreens else before.viewedScreens
        val nextList = if (list.isEmpty() || list.last() != vs) list + vs else list
        return after.copy(viewedScreens = nextList, viewPos = nextList.lastIndex)
    }

    private fun restoreViewed(state: State, vs: CourseLogicExt.ViewedScreen, pos: Int): State {
        val key = CourseLogicExt.questionKey(vs.originalStepIndex, vs.questionIndex)
        val result = state.answerResults[key]
        if (vs.kind == "outline") {
            return state.copy(viewPos = pos, screen = Screen.OutlineDone)
        }
        return when (vs.kind) {
            "quiz" -> {
                val lockedCorrect = result?.settledCorrect == true || result?.correct == true
                state.copy(
                    viewPos = pos,
                    stepIndex = vs.originalStepIndex,
                    questionIndex = vs.questionIndex,
                    screen = if (lockedCorrect) Screen.QuizExplained else Screen.Quiz,
                    selectedChoiceId = result?.selectedId?.ifBlank { null },
                    wrongChoiceIds = result?.wrongIds.orEmpty(),
                    eliminatedOptionIds = emptySet(),
                )
            }
            else -> state.copy(
                viewPos = pos,
                stepIndex = vs.originalStepIndex,
                questionIndex = vs.questionIndex,
                screen = if (vs.screen == Screen.OutlineDone || vs.screen == Screen.OutlineGenerating) Screen.StepExplain else vs.screen,
                selectedChoiceId = null,
                wrongChoiceIds = emptySet(),
            )
        }
    }

    fun toggleEditOutline(state: State): State =
        state.copy(editingOutline = !state.editingOutline, uncheckedOriginalIndexes = emptySet())

    fun toggleStepChecked(state: State, originalIndex: Int): State {
        if (!state.editingOutline) return state
        val set = state.uncheckedOriginalIndexes.toMutableSet()
        if (originalIndex in set) set.remove(originalIndex) else set.add(originalIndex)
        return state.copy(uncheckedOriginalIndexes = set)
    }

    fun commitOutlineDeletes(state: State): State {
        val merged = state.deletedOriginalIndexes + state.uncheckedOriginalIndexes
        val vis = state.content?.steps?.filter { it.index !in merged }.orEmpty()
        if (vis.isEmpty()) return state // cannot delete all
        return state.copy(
            deletedOriginalIndexes = merged,
            uncheckedOriginalIndexes = emptySet(),
            editingOutline = false,
        )
    }

    fun expandOutline(state: State): State = state.copy(outlineExpanded = true)

    fun markPracticedLocal(state: State, stepIndex: Int, questionIndex: Int): State {
        val key = CourseLogicExt.questionKey(stepIndex, questionIndex)
        return state.copy(practicedQuestions = state.practicedQuestions + key)
    }

    fun canRetakeQuestion(state: State): Boolean {
        val key = CourseLogicExt.questionKey(state.stepIndex, state.questionIndex)
        val r = state.answerResults[key]
        if (r == null) return true
        if (r.settledCorrect || r.correct) return false
        return true
    }

    fun bindContent(
        state: State,
        courseId: String,
        nodeId: String,
        content: CourseContent,
        accentColor: String = state.accentColor,
        deletedOriginalIndexes: Set<Int> = state.deletedOriginalIndexes,
        learnedExplains: Set<String> = state.learnedExplains,
        practicedQuestions: Set<String> = state.practicedQuestions,
        answerResults: Map<String, CourseLogicExt.AnswerResult> = state.answerResults,
        courseXp: Int = state.courseXp,
        combo: Int = state.combo,
        maxCombo: Int = state.maxCombo,
        yellowHearts: Int = state.yellowHearts,
        hintRemaining: Int = state.hintRemaining,
        hintInventory: Int = state.hintInventory,
        blocksByStep: Map<Int, List<CourseLogicExt.ExplainBlock>> = state.blocksByStep,
    ): State {
        val title = content.courseTitle.ifBlank { state.courseTitle }
        val accent = accentColor.ifBlank { "#6C5CE7" }
        return state.copy(
            courseId = courseId,
            nodeId = nodeId,
            content = content,
            courseTitle = title,
            screen = Screen.OutlineDone,
            loadError = "",
            accentColor = accent,
            deletedOriginalIndexes = deletedOriginalIndexes,
            learnedExplains = learnedExplains,
            practicedQuestions = practicedQuestions,
            answerResults = answerResults,
            courseXp = courseXp,
            xp = courseXp,
            combo = combo,
            maxCombo = maxCombo,
            yellowHearts = yellowHearts,
            hintRemaining = hintRemaining,
            hintInventory = hintInventory,
            blocksByStep = blocksByStep,
            keys = hintRemaining + hintInventory,
            hearts = state.hearts,
        )
    }

    fun bindLoadError(state: State, message: String): State =
        state.copy(loadError = message.ifBlank { "课程生成失败" }, screen = Screen.OutlineGenerating)



    fun bindAskReply(state: State, user: String, lead: String, bullets: List<Pair<String, String>>): State =
        state.copy(
            askUser = user,
            askLead = lead,
            askBullets = bullets,
            askReplied = true,
            askDraft = "",
            screen = Screen.AskFollowup,
        )

    fun applyStepFollowup(state: State, moreDetails: Boolean): State {
        val step = currentStep(state) ?: return openAskFollowup(state)
        return if (moreDetails) {
            state.copy(
                askUser = moreDetailPrompt,
                askLead = step.moreDetailsLead,
                askBullets = step.moreDetailsBullets,
                askReplied = true,
                screen = Screen.AskFollowup,
            )
        } else {
            state.copy(
                askUser = "讲解",
                askLead = step.explainMoreLead,
                askBullets = step.explainMoreBullets,
                askReplied = true,
                screen = Screen.AskFollowup,
            )
        }
    }

    fun selectChoice(state: State, id: String): State {
        val after = applyLocalAnswerFeedback(state, id)
        if (after == state) return state
        return when (after.screen) {
            Screen.QuizCorrectReward -> after.copy(lastXpGain = 10, xp = after.xp + 10)
            Screen.QuizWrong -> after.copy(hearts = (after.hearts - 1).coerceAtLeast(0))
            else -> after
        }
    }


    fun dismissReward(state: State): State =
        if (state.screen == Screen.QuizCorrectReward) state.copy(screen = Screen.QuizExplained) else state

    fun openAskFollowup(state: State): State = state.copy(screen = Screen.AskFollowup)

    fun openAskInput(state: State): State = state.copy(screen = Screen.AskInput)

    fun closeAskInput(state: State): State = state.copy(screen = Screen.AskFollowup, askDraft = "")

    fun openHint(state: State): State {
        val q = currentQuestion(state)
        return when (q.hintMode) {
            "remove_option" -> state.copy(
                screen = Screen.Hint,
                eliminatedOptionIds = if (q.hintRemoveOptionId.isNotBlank()) setOf(q.hintRemoveOptionId) else state.eliminatedOptionIds,
            )
            "first_letter" -> state.copy(screen = Screen.Hint, hintLetter = q.hintFirstLetter)
            else -> state.copy(screen = Screen.Hint)
        }
    }


    fun openShowAnswer(state: State): State {
        val key = CourseLogicExt.questionKey(state.stepIndex, state.questionIndex)
        val prev = state.answerResults[key] ?: CourseLogicExt.AnswerResult()
        val updated = prev.copy(showedAnswer = true, everWrong = true)
        return state.copy(
            screen = Screen.ShowAnswer,
            selectedChoiceId = currentQuestion(state).choices.firstOrNull { it.correct }?.id,
            practicedQuestions = state.practicedQuestions + key,
            answerResults = state.answerResults + (key to updated),
            combo = 0,
        )
    }

    fun openExplainWhy(state: State): State = state.copy(screen = Screen.ExplainWhy)

    fun undo(state: State): State = when (state.screen) {
        Screen.QuizWrong, Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
        Screen.QuizExplained, Screen.AskFollowup, Screen.AskInput,
        Screen.QuizCorrectReward -> state.copy(
            screen = Screen.Quiz,
            selectedChoiceId = null,
            wrongChoiceIds = emptySet(),
        )
        Screen.Quiz -> state.copy(screen = Screen.StepExplain)
        else -> state
    }

    // 右侧重做按钮：点按结果未定义，界面保留按钮、点按不做任何事。

    fun showsUndo(screen: Screen): Boolean = screen in setOf(
        Screen.StepExplain, Screen.Quiz, Screen.QuizWrong, Screen.QuizExplained,
        Screen.AskFollowup, Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
    )

    fun showsRedo(screen: Screen): Boolean = screen in setOf(
        Screen.StepExplain, Screen.Quiz, Screen.QuizWrong, Screen.QuizExplained,
        Screen.AskFollowup, Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
    )

    fun showsChatBubble(screen: Screen): Boolean = screen == Screen.StepExplain

    fun showsSquareTrail(screen: Screen): Boolean =
        screen == Screen.QuizExplained || screen == Screen.AskFollowup

    const val stageClosing =
        "贯穿全程的是 ADS：它通过 PPL 编排全流程自动化任务，并提供发布、环境、测试与监控等底层技能。"

    const val QUESTION_Q07 = "q07"
    const val QUESTION_Q08 = "q08"
    const val QUESTION_CHANNELS = "channels"
    const val QUESTION_Q10 = "q10"

    /** 一道题的静态 mock：题干、选项、难度标记与本题讲解。 */
    data class CourseQuestion(
        val id: String,
        val hard: Boolean,
        val question: String,
        val choices: List<QuizChoice>,
        val explanation: String,
        val hintMode: String = "",
        val hintRemoveOptionId: String = "",
        val hintFirstLetter: String = "",
        val hintText: String = "",
        /** single_choice | multiple_choice | true_false；旧课程缺省按单选。 */
        val cardType: String = "single_choice",
    )

    /** 各帧样例题的静态 mock。帧 10 的样例题与帧 07 同为「困难」；讲解文案取自各帧。 */
    val questions: Map<String, CourseQuestion> by lazy {
        mapOf(
            QUESTION_Q07 to CourseQuestion(QUESTION_Q07, true, quizQuestion, quizChoices, explainBody),
            QUESTION_Q08 to CourseQuestion(QUESTION_Q08, false, quiz08Mock.question, quiz08Mock.choices, ""),
            QUESTION_CHANNELS to CourseQuestion(QUESTION_CHANNELS, false, channelsQuestion, channelsChoices, channelsExplainBody),
            QUESTION_Q10 to CourseQuestion(QUESTION_Q10, true, quiz10Mock.question, quiz10Mock.choices, explainedBody),
        )
    }

    fun currentQuestion(state: State): CourseQuestion {
        val content = state.content
        if (content != null) {
            val step = content.steps.firstOrNull { it.index == state.stepIndex }
            val list = step?.questions.orEmpty()
            if (list.isNotEmpty()) {
                val q = list.getOrElse(state.questionIndex) { list.first() }
                val filtered = if (state.eliminatedOptionIds.isEmpty()) q.choices else q.choices.filterNot { it.id in state.eliminatedOptionIds }
                return q.copy(choices = filtered.ifEmpty { q.choices }, hard = false)
            }
        }
        return questions[state.questionId] ?: questions.getValue(QUESTION_Q07)
    }


    /** 每个课程状态对应 deliver-v9 一帧的静态 mock（仅作各帧样例记录；实时流程的题目、爱心与经验取自会话状态）。 */
    data class FrameMock(
        val step: Int,
        val keys: Int,
        val hearts: Int,
        val xp: Int,
        val hard: Boolean,
        val question: String,
        val choices: List<QuizChoice>,
        val wrongChoiceId: String? = null,
    )

    private val quiz07Mock = FrameMock(5, 5, 15, 0, true, quizQuestion, quizChoices)
    private val quiz08Mock = FrameMock(
        2, 5, 14, 0, false,
        "在 Badcase 的自动化归因分析流程中，哪个步骤在完成前需要人工确认，以防止误判的 Badcase 浪费后续修复资源？",
        listOf(
            QuizChoice("a", "跟踪 issue 状态", false),
            QuizChoice("b", "自动化分析", false),
            QuizChoice("c", "创建 issue", true),
            QuizChoice("d", "主动获取 Badcase", false),
        ),
        wrongChoiceId = "a",
    )
    private val channelsQuestion = "Badcase 可以从哪些渠道流入系统？"
    private val channelsChoices = listOf(
        QuizChoice("a", "仅测试报告", false),
        QuizChoice("b", "线上反馈和测试报告", true),
        QuizChoice("c", "仅线上反馈", false),
        QuizChoice("d", "仅内部评审", false),
    )
    private val quiz10Mock = FrameMock(
        5, 5, 7, 220, true,
        "在发布流程中，Agent 自动完成了代码合并、灰度流量开启和生产发布确认。哪一步操作违背了流程中人工负责的原则？",
        listOf(
            QuizChoice("a", "灰度环境更新", false),
            QuizChoice("b", "灰度流量开启", false),
            QuizChoice("c", "生产发布确认", true),
            QuizChoice("d", "代码合并", false),
        ),
    )

    fun frameMock(screen: Screen): FrameMock = when (screen) {
        Screen.QuizWrong -> quiz08Mock
        Screen.QuizCorrectReward -> FrameMock(2, 5, 15, 10, false, channelsQuestion, channelsChoices)
        Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy -> FrameMock(2, 5, 15, 0, false, channelsQuestion, channelsChoices)
        Screen.QuizExplained -> quiz10Mock
        Screen.StepExplain -> FrameMock(1, 5, 15, 0, false, "", emptyList())
        Screen.AskFollowup, Screen.AskInput -> FrameMock(5, 5, 15, 0, false, "", emptyList())
        else -> quiz07Mock
    }

    fun displayStep(state: State): Int {
        val content = state.content ?: return state.stepIndex
        return CourseLogicExt.displayStepNumber(content.steps, state.deletedOriginalIndexes, state.stepIndex)
    }

    fun progressFraction(state: State): Float {
        val content = state.content ?: return 0f
        return CourseLogicExt.progressFraction(
            content.steps,
            state.deletedOriginalIndexes,
            state.learnedExplains,
            state.practicedQuestions,
        )
    }
    fun displayHearts(screen: Screen): Int = frameMock(screen).hearts
    fun displayXp(screen: Screen): Int = frameMock(screen).xp
    fun xpLabel(xp: Int): String = "+ " + xp

    fun correctChoiceIdFor(screen: Screen): String? = frameMock(screen).choices.firstOrNull { it.correct }?.id

    const val explainedBody =
        "发布流程把人工确认留在最后一道关口。代码合并和灰度流量开启可以由 Agent 自动完成；生产发布确认必须由人把关，Agent 代替确认就违背了人工负责的原则。"
    const val channelsExplainBody =
        "Badcase 会从线上反馈和测试报告多个渠道流入系统，而不是单一来源。只看测试报告或只看线上反馈都会漏掉另一类问题。"

    const val conversationIntro = "通过这种「先试水、后推广」的方式，我们把线上故障的风险降到了最低！还有哪个环节让你觉得好奇吗？ ✨"
    const val conversationUser = "像给5岁孩子一样讲解"
    const val conversationReplyLead = "把新软件放出来的时候，不能一下子让所有小朋友都玩。万一有大怪兽（Bug）怎么办？所以我们要分三步走："
    val conversationBullets = listOf(
        "试玩一下下（灰度发布）" to "：先只让 5% 的流量去玩新游戏。",
        "旁边观察（监控报警）" to "：发现不对就马上停下来。",
        "大家一起玩（生产发布）" to "：确认没问题后再全量开放。",
    )
    const val askPlaceholder = "提问..."

    fun isConversation(screen: Screen): Boolean = screen == Screen.AskFollowup || screen == Screen.AskInput
    fun showsContinue(screen: Screen): Boolean = screen in setOf(
        Screen.StepExplain,
        Screen.Quiz,
        Screen.Hint,
        Screen.QuizWrong,
        Screen.ShowAnswer,
        Screen.ExplainWhy,
        Screen.QuizExplained,
        Screen.AskFollowup,
    )
    fun showsQuizTools(screen: Screen): Boolean = screen in setOf(
        Screen.Quiz, Screen.QuizWrong, Screen.QuizCorrectReward, Screen.QuizExplained, Screen.Hint, Screen.ShowAnswer, Screen.ExplainWhy,
    )

    /** 未作答、答错、显示答案后的跳过或推进。不把跳过写成答对。最后一屏时 advanceAfterStep / 下一题逻辑会留在当前题。 */
    fun continueOrSkipQuestion(state: State): State = continueAfterQuestion(state)

    fun typeLabel(cardType: String): String = when (cardType) {
        "multiple_choice" -> "多选题"
        "true_false" -> "判断题"
        else -> "单选题"
    }

    fun isLastCourseScreen(state: State): Boolean {
        val vis = state.content?.steps?.filter { it.index !in state.deletedOriginalIndexes }.orEmpty()
        if (vis.isEmpty()) return true
        val step = vis.firstOrNull { it.index == state.stepIndex } ?: return true
        val stepIdx = vis.indexOf(step)
        val lastStep = stepIdx >= vis.lastIndex
        if (!lastStep) return false
        if (state.screen == Screen.StepExplain) return step.questions.isEmpty()
        return state.questionIndex >= step.questions.lastIndex
    }

    /** 讲解点「我明白了」后若仍停在同一步讲解，说明这一步没有练习题可进。 */
    fun stayedOnExplainWithoutQuestions(before: State, after: State): Boolean {
        if (before.screen != Screen.StepExplain || after.screen != Screen.StepExplain) return false
        if (before.stepIndex != after.stepIndex) return false
        val step = currentStep(after) ?: return false
        return step.questions.isEmpty()
    }
}
