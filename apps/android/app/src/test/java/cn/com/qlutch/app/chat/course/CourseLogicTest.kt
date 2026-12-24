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
}
