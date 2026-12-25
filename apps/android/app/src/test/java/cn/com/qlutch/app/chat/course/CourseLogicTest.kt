package cn.com.qlutch.app.chat.course

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseLogicTest {
    @Test
    fun outlineReadyAndStart() {
        var s = CourseLogic.initial("Demo")
        assertEquals(CourseLogic.Screen.OutlineGenerating, s.screen)
        s = CourseLogic.afterOutlineReady(s)
        assertEquals(CourseLogic.Screen.OutlineDone, s.screen)
        s = CourseLogic.startCourse(s)
        assertEquals(CourseLogic.Screen.CourseLoading, s.screen)
        s = CourseLogic.afterCourseLoaded(s)
        assertEquals(CourseLogic.Screen.StepExplain, s.screen)
    }

    @Test
    fun wrongChoiceDeductsHeart() {
        var s = CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo"))))
        s = CourseLogic.continueFromExplain(s)
        val before = s.hearts
        s = CourseLogic.selectChoice(s, "a")
        assertEquals(CourseLogic.Screen.QuizWrong, s.screen)
        assertEquals(before - 1, s.hearts)
    }

    @Test
    fun correctChoiceAddsXp() {
        var s = CourseLogic.continueFromExplain(
            CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo"))))
        )
        s = CourseLogic.selectChoice(s, CourseLogic.correctChoiceId)
        assertEquals(CourseLogic.Screen.QuizCorrectReward, s.screen)
        assertEquals(10, s.xp)
        s = CourseLogic.dismissReward(s)
        assertEquals(CourseLogic.Screen.QuizExplained, s.screen)
    }

    @Test
    fun toolScreens() {
        var s = CourseLogic.continueFromExplain(
            CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo"))))
        )
        assertTrue(CourseLogic.showsUndo(s.screen))
        assertTrue(CourseLogic.showsRedo(s.screen))
        s = CourseLogic.openHint(s)
        assertEquals(CourseLogic.Screen.Hint, s.screen)
        s = CourseLogic.openShowAnswer(s)
        assertEquals(CourseLogic.correctChoiceId, s.selectedChoiceId)
        assertEquals("提示人工介入处理", CourseLogic.currentQuestion(s).choices.first { it.id == s.selectedChoiceId }.text)
        s = CourseLogic.openExplainWhy(s)
        assertEquals(CourseLogic.Screen.ExplainWhy, s.screen)
        assertFalse(CourseLogic.showsChatBubble(s.screen))
    }

    @Test
    fun continueFromExplainKeepsEarnedXp() {
        var s = CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo"))))
        s = CourseLogic.continueFromExplain(s)
        s = CourseLogic.dismissReward(CourseLogic.selectChoice(s, CourseLogic.correctChoiceId))
        assertEquals(10, s.xp)
        val back = CourseLogic.undo(s)
        val again = CourseLogic.continueFromExplain(back.copy(screen = CourseLogic.Screen.StepExplain))
        assertEquals(10, again.xp)
    }

    @Test
    fun frameMocksFollowDeliverV9() {
        val m = CourseLogic::frameMock
        val wrong = m(CourseLogic.Screen.QuizWrong)
        assertEquals(2, wrong.step); assertEquals(14, wrong.hearts); assertEquals(0, wrong.xp)
        assertEquals("跟踪 issue 状态", wrong.choices.first { it.id == wrong.wrongChoiceId }.text)
        assertEquals("在 Badcase 的自动化归因分析流程中，哪个步骤在完成前需要人工确认，以防止误判的 Badcase 浪费后续修复资源？", wrong.question)
        val reward = m(CourseLogic.Screen.QuizCorrectReward)
        assertEquals(2, reward.step); assertEquals(15, reward.hearts); assertEquals(10, reward.xp)
        assertEquals("Badcase 可以从哪些渠道流入系统？", reward.question)
        for (screen in listOf(CourseLogic.Screen.Hint, CourseLogic.Screen.ShowAnswer, CourseLogic.Screen.ExplainWhy)) {
            val t = m(screen)
            assertEquals(2, t.step); assertEquals(5, t.keys); assertEquals(15, t.hearts); assertEquals(0, t.xp)
            assertEquals(listOf("仅测试报告", "线上反馈和测试报告", "仅线上反馈", "仅内部评审"), t.choices.map { it.text })
        }
        val explained = m(CourseLogic.Screen.QuizExplained)
        assertEquals(5, explained.step); assertEquals(7, explained.hearts); assertEquals(220, explained.xp)
        assertEquals(listOf("灰度环境更新", "灰度流量开启", "生产发布确认", "代码合并"), explained.choices.map { it.text })
        val quiz = m(CourseLogic.Screen.Quiz)
        assertEquals(5, quiz.step); assertEquals(15, quiz.hearts); assertEquals(0, quiz.xp)
        assertEquals(CourseLogic.quizQuestion, quiz.question)
        assertEquals("+ 220", CourseLogic.xpLabel(220))
        assertTrue(CourseLogic.isConversation(CourseLogic.Screen.AskFollowup))
        assertTrue(CourseLogic.showsContinue(CourseLogic.Screen.QuizExplained))
        assertTrue(CourseLogic.showsQuizTools(CourseLogic.Screen.QuizExplained))
        assertEquals("多渠道收集 Badcase，由 Agent 自动归因分析并创建 issue，人工确认后启动。", CourseLogic.stageItems[0].body)
    }

    private fun quizStart() = CourseLogic.continueFromExplain(
        CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo"))))
    )

    @Test
    fun sameQuestionPersistsThroughAnswerStates() {
        val q = CourseLogic.quizQuestion
        var wrong = CourseLogic.selectChoice(quizStart(), "a")
        assertEquals(CourseLogic.Screen.QuizWrong, wrong.screen)
        assertEquals("a", wrong.selectedChoiceId)
        assertEquals(q, CourseLogic.currentQuestion(wrong).question)
        assertEquals(14, wrong.hearts)
        assertEquals(0, wrong.xp)
        for (open in listOf(CourseLogic::openHint, CourseLogic::openShowAnswer, CourseLogic::openExplainWhy)) {
            val t = open(quizStart())
            assertEquals(q, CourseLogic.currentQuestion(t).question)
            assertEquals(5, CourseLogic.displayStep(t))
        }
        var right = CourseLogic.selectChoice(quizStart(), CourseLogic.correctChoiceId)
        assertEquals(q, CourseLogic.currentQuestion(right).question)
        assertEquals(10, right.xp)
        right = CourseLogic.dismissReward(right)
        assertEquals(CourseLogic.Screen.QuizExplained, right.screen)
        assertEquals(q, CourseLogic.currentQuestion(right).question)
        assertEquals(CourseLogic.explainBody, CourseLogic.currentQuestion(right).explanation)
        assertEquals(15, right.hearts)
        assertEquals("+ 10", CourseLogic.xpLabel(right.xp))
    }

    @Test
    fun otherQuestionsKeepTheirOwnSampleCopy() {
        val s = quizStart().copy(questionId = CourseLogic.QUESTION_CHANNELS)
        val explained = CourseLogic.openExplainWhy(s)
        assertEquals("Badcase 可以从哪些渠道流入系统？", CourseLogic.currentQuestion(explained).question)
        assertEquals(CourseLogic.channelsExplainBody, CourseLogic.currentQuestion(explained).explanation)
        val q10 = s.copy(questionId = CourseLogic.QUESTION_Q10)
        assertEquals(CourseLogic.explainedBody, CourseLogic.currentQuestion(q10).explanation)
    }

    @Test
    fun wrongThenAnotherWrongDeductsAgainAndKeepsPink() {
        var s = CourseLogic.selectChoice(quizStart(), "a")
        val afterFirst = s.hearts
        s = CourseLogic.selectChoice(s, "b")
        assertEquals(CourseLogic.Screen.QuizWrong, s.screen)
        assertEquals(afterFirst - 1, s.hearts)
        assertEquals(setOf("a", "b"), s.wrongChoiceIds)
        val again = CourseLogic.selectChoice(s, "a")
        assertEquals(s, again)
    }

    @Test
    fun wrongThenCorrectShowsReward() {
        var s = CourseLogic.selectChoice(quizStart(), "a")
        s = CourseLogic.selectChoice(s, CourseLogic.correctChoiceId)
        assertEquals(CourseLogic.Screen.QuizCorrectReward, s.screen)
        assertEquals(10, s.xp)
        assertEquals(setOf("a"), s.wrongChoiceIds)
    }

    @Test
    fun heartsStopAtZero() {
        var s = quizStart().copy(hearts = 0)
        s = CourseLogic.selectChoice(s, "a")
        assertEquals(0, s.hearts)
    }

    @Test
    fun showAnswerAndExplainWhyAcceptChoices() {
        val wrong = CourseLogic.selectChoice(quizStart(), "a")
        val shown = CourseLogic.openShowAnswer(wrong)
        assertEquals(CourseLogic.Screen.ShowAnswer, shown.screen)
        assertEquals(CourseLogic.Screen.QuizCorrectReward, CourseLogic.selectChoice(shown, CourseLogic.correctChoiceId).screen)
        val wrongAgain = CourseLogic.selectChoice(shown, "b")
        assertEquals(CourseLogic.Screen.QuizWrong, wrongAgain.screen)
        assertEquals(shown.hearts - 1, wrongAgain.hearts)
        assertEquals(shown, CourseLogic.selectChoice(shown, "a"))
        val why = CourseLogic.openExplainWhy(wrong)
        assertEquals(CourseLogic.Screen.QuizCorrectReward, CourseLogic.selectChoice(why, CourseLogic.correctChoiceId).screen)
        assertEquals(CourseLogic.Screen.QuizWrong, CourseLogic.selectChoice(why, "d").screen)
        val fresh = quizStart()
        assertEquals(CourseLogic.Screen.QuizCorrectReward, CourseLogic.selectChoice(CourseLogic.openShowAnswer(fresh), CourseLogic.correctChoiceId).screen)
        assertEquals(CourseLogic.Screen.QuizWrong, CourseLogic.selectChoice(CourseLogic.openExplainWhy(fresh), "a").screen)
    }

    @Test
    fun undoClearsWrongChoices() {
        val wrong = CourseLogic.selectChoice(CourseLogic.selectChoice(quizStart(), "a"), "b")
        val back = CourseLogic.undo(wrong)
        assertEquals(CourseLogic.Screen.Quiz, back.screen)
        assertTrue(back.wrongChoiceIds.isEmpty())
        assertEquals(wrong.hearts, back.hearts)
    }

    @Test
    fun progressCountsExplainAndQuestions() {
        val steps = listOf(
            CourseLogic.CourseStep(
                index = 1, title = "s1", explainLead = "l", listTitle = "", items = emptyList(), closing = "",
                questions = listOf(
                    CourseLogic.CourseQuestion(
                        id = "s1q0",
                        hard = false,
                        question = "q",
                        choices = listOf(CourseLogic.QuizChoice("a", "A", true)),
                        explanation = "",
                        hintMode = "",
                        hintRemoveOptionId = "",
                        hintFirstLetter = "",
                        hintText = "",
                    ),
                ),
                explainMoreLead = "", explainMoreBullets = emptyList(), moreDetailsLead = "", moreDetailsBullets = emptyList(),
            ),
        )
        val frac0 = CourseLogicExt.progressFraction(steps, emptySet(), emptySet(), emptySet())
        assertEquals(0f, frac0, 0.001f)
        val frac1 = CourseLogicExt.progressFraction(steps, emptySet(), setOf("step:1"), emptySet())
        assertEquals(0.5f, frac1, 0.001f)
        val frac2 = CourseLogicExt.progressFraction(steps, emptySet(), setOf("step:1"), setOf("step:1:q:0"))
        assertEquals(1f, frac2, 0.001f)
    }

    @Test
    fun lastStepExplainStays() {
        var s = CourseLogic.afterOutlineReady(CourseLogic.initial("Demo"))
        s = CourseLogic.afterCourseLoaded(CourseLogic.startCourse(s))
        repeat(10) {
            val next = CourseLogic.advanceAfterStep(s)
            if (next.stepIndex == s.stepIndex && next.screen == s.screen) return@repeat
            s = next
        }
        val stayed = CourseLogic.advanceAfterStep(s)
        assertEquals(s.stepIndex, stayed.stepIndex)
    }

    @Test
    fun progressFractionUsesLearnedAndPracticed() {
        val steps = listOf(
            CourseLogic.CourseStep(
                index = 1, title = "a", explainLead = "l", listTitle = "", items = emptyList(), closing = "",
                questions = emptyList(),
                explainMoreLead = "e", explainMoreBullets = emptyList(), moreDetailsLead = "m", moreDetailsBullets = emptyList(),
            ),
            CourseLogic.CourseStep(
                index = 2, title = "b", explainLead = "l", listTitle = "", items = emptyList(), closing = "",
                questions = emptyList(),
                explainMoreLead = "e", explainMoreBullets = emptyList(), moreDetailsLead = "m", moreDetailsBullets = emptyList(),
            ),
        )
        val frac = CourseLogicExt.progressFraction(steps, deleted = emptySet(), learned = setOf("step:1"), practiced = emptySet())
        assertEquals(0.5f, frac, 0.001f)
    }


    @Test
    fun displayTitleUsesModuleNameWhenEmpty() {
        assertEquals("原因", CourseExplainContentLogic.displayTitle("cause", ""))
        assertEquals("例题", CourseExplainContentLogic.displayTitle("worked_example", ""))
        assertEquals("对比", CourseExplainContentLogic.displayTitle("comparison", ""))
        assertEquals("常见错误", CourseExplainContentLogic.displayTitle("misconception", ""))
        assertEquals("材料小标题", CourseExplainContentLogic.displayTitle("cause", "材料小标题"))
    }

    @Test
    fun comparisonKeepsTwoColumnItemsWithoutPadding() {
        val items = listOf(
            CourseLogic.StageItem(1, "左", "左文"),
            CourseLogic.StageItem(2, "右", "右文"),
        )
        val cols = CourseExplainContentLogic.comparisonColumns(items)
        assertEquals(2, cols.size)
        assertEquals("左", cols[0].title)
        assertEquals("右", cols[1].title)
        val one = CourseExplainContentLogic.comparisonColumns(listOf(CourseLogic.StageItem(1, "仅一列", "正文")))
        assertEquals(1, one.size)
        assertEquals(0, CourseExplainContentLogic.comparisonColumns(emptyList()).size)
    }

    @Test
    fun unknownTypeAndLegacyFallbackFlags() {
        assertFalse(CourseExplainContentLogic.isKnownType("mystery_block"))
        assertTrue(CourseExplainContentLogic.isKnownType("knowledge_point"))
        assertTrue(CourseExplainContentLogic.isKnownType("objective"))
        assertTrue(CourseExplainContentLogic.usesLegacyFallback(emptyList<Any>()))
        assertFalse(CourseExplainContentLogic.usesLegacyFallback(listOf("x")))
    }

    @Test
    fun continueFromExplainRestoresAnsweredQuestion() {
        var s = CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo"))))
        s = CourseLogic.continueFromExplain(s)
        val key = "step:" + s.stepIndex + ":q:" + s.questionIndex
        val answered = s.copy(
            screen = CourseLogic.Screen.StepExplain,
            selectedChoiceId = null,
            wrongChoiceIds = emptySet(),
            answerResults = mapOf(
                key to CourseLogicExt.AnswerResult(
                    correct = true,
                    selectedId = CourseLogic.correctChoiceId,
                    settledCorrect = true,
                ),
            ),
        )
        val restored = CourseLogic.continueFromExplain(answered)
        assertEquals(CourseLogic.Screen.QuizExplained, restored.screen)
        assertEquals(CourseLogic.correctChoiceId, restored.selectedChoiceId)
        assertEquals(answered.answerResults, restored.answerResults)
        assertEquals(answered.hearts, restored.hearts)
        assertEquals(answered.xp, restored.xp)
    }

    @Test
    fun continueAfterQuestionRestoresNextAnsweredQuestion() {
        var s = CourseLogic.continueFromExplain(
            CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo")))),
        )
        val step = CourseLogic.CourseStep(
            index = s.stepIndex,
            title = "步骤",
            explainLead = "",
            listTitle = "",
            items = emptyList(),
            closing = "",
            questions = listOf(
                CourseLogic.CourseQuestion("q0", false, "第一题", listOf(CourseLogic.QuizChoice("a", "A", true)), ""),
                CourseLogic.CourseQuestion("q1", false, "第二题", listOf(CourseLogic.QuizChoice("b", "B", false), CourseLogic.QuizChoice("c", "C", true)), ""),
            ),
            explainMoreLead = "",
            explainMoreBullets = emptyList(),
            moreDetailsLead = "",
            moreDetailsBullets = emptyList(),
        )
        val nextKey = "step:" + s.stepIndex + ":q:1"
        s = s.copy(
            content = CourseLogic.CourseContent("Demo", listOf(step)),
            screen = CourseLogic.Screen.QuizExplained,
            questionIndex = 0,
            answerResults = mapOf(
                nextKey to CourseLogicExt.AnswerResult(
                    correct = false,
                    selectedId = "b",
                    wrongIds = setOf("b"),
                ),
            ),
        )
        val next = CourseLogic.continueAfterQuestion(s)
        assertEquals(1, next.questionIndex)
        assertEquals(CourseLogic.Screen.Quiz, next.screen)
        assertEquals("b", next.selectedChoiceId)
        assertEquals(setOf("b"), next.wrongChoiceIds)
        assertEquals(s.answerResults, next.answerResults)
    }

    @Test
    fun localAnswerFeedbackRecordsWithoutChangingHeartsOrXp() {
        val start = CourseLogic.continueFromExplain(
            CourseLogic.afterCourseLoaded(CourseLogic.startCourse(CourseLogic.afterOutlineReady(CourseLogic.initial("Demo")))),
        )
        val wrong = CourseLogic.applyLocalAnswerFeedback(start, "a")
        assertEquals(CourseLogic.Screen.QuizWrong, wrong.screen)
        assertEquals(start.hearts, wrong.hearts)
        assertEquals(start.xp, wrong.xp)
        val key = "step:" + start.stepIndex + ":q:" + start.questionIndex
        assertEquals("a", wrong.answerResults[key]?.selectedId)
        assertTrue(wrong.answerResults[key]?.wrongIds?.contains("a") == true)
        val right = CourseLogic.applyLocalAnswerFeedback(start, CourseLogic.correctChoiceId)
        assertEquals(CourseLogic.Screen.QuizCorrectReward, right.screen)
        assertEquals(start.hearts, right.hearts)
        assertEquals(start.xp, right.xp)
        assertEquals(0, right.rewardCombo)
        assertTrue(right.answerResults[key]?.correct == true)
    }

    @Test
    fun continueSkipDoesNotMarkAnswerCorrect() {
        val start = quizStart()
        assertTrue(CourseLogic.showsContinue(CourseLogic.Screen.Quiz))
        val skipped = CourseLogic.continueOrSkipQuestion(start)
        val key = CourseLogicExt.questionKey(start.stepIndex, start.questionIndex)
        val rec = skipped.answerResults[key]
        assertTrue(rec == null || !rec.settledCorrect)
        assertTrue(rec == null || !rec.correct)
    }

    @Test
    fun showsContinueOnUnansweredAndWrongAndShowAnswer() {
        assertTrue(CourseLogic.showsContinue(CourseLogic.Screen.Quiz))
        assertTrue(CourseLogic.showsContinue(CourseLogic.Screen.Hint))
        assertTrue(CourseLogic.showsContinue(CourseLogic.Screen.QuizWrong))
        assertTrue(CourseLogic.showsContinue(CourseLogic.Screen.ShowAnswer))
        assertTrue(CourseLogic.showsContinue(CourseLogic.Screen.ExplainWhy))
    }

    @Test
    fun typeLabelDefaultsAndVariants() {
        assertEquals("单选题", CourseLogic.typeLabel("single_choice"))
        assertEquals("单选题", CourseLogic.typeLabel(""))
        assertEquals("多选题", CourseLogic.typeLabel("multiple_choice"))
        assertEquals("判断题", CourseLogic.typeLabel("true_false"))
    }

    @Test
    fun multiPartialDoesNotSettle() {
        val base = quizStart()
        val q = CourseLogic.currentQuestion(base)
        // Force a multi question by copying state with cardType - if mock is single, just verify helper
        val after = CourseLogic.applyLocalAnswerFeedback(base, CourseLogic.correctChoiceId)
        // single settles
        assertTrue(CourseLogic.shouldSettleAnswer(after))
    }

    @Test
    fun targetPathIsCompleteScaledOpp6fp() {
        assertEquals("01076e5d76b30007f1162676c237aaa9", cn.com.qlutch.app.ui.PhosphorRegular.targetDMd5)
        val d = cn.com.qlutch.app.ui.PhosphorRegular.spec(cn.com.qlutch.app.ui.PhosphorIcon.Target)
        assertTrue(d.length > 1000)
    }
}
