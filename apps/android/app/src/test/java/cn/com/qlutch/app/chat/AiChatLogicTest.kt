package cn.com.qlutch.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiChatLogicTest {
    @Test
    fun primaryLabels() {
        assertEquals("开始记忆", AiChatLogic.primaryLabel(AiChatLogic.LearningMode.Memory))
        assertEquals("生成笔记", AiChatLogic.primaryLabel(AiChatLogic.LearningMode.Notes))
        assertNull(AiChatLogic.primaryLabel(AiChatLogic.LearningMode.StepByStep))
    }

    @Test
    fun parseProgress() {
        val (count, latest, complete) = AiChatLogic.parseProgress("cards=8|latest=辅助编程的主要形态和主导者是什么？")
        assertEquals(8, count)
        assertEquals("辅助编程的主要形态和主导者是什么？", latest)
        assertFalse(complete)
        assertTrue(AiChatLogic.isCardsComplete("cards=8|latest=题A|complete=1"))
    }

    @Test
    fun memorySaveFlowPhases() {
        var state = AiChatLogic.State()
        state = AiChatLogic.afterFirstThought(state, "线性代数", packId = "pack_x", firstMaterialId = "mat_x")
        assertEquals(AiChatLogic.Phase.Landing, state.phase)
        assertEquals("pack_x", state.packId)
        state = AiChatLogic.onStartMemory(state)
        assertEquals(AiChatLogic.Phase.SaveSheet, state.phase)
        state = AiChatLogic.onSaved(state, "job_1", "pack_1", firstMaterialId = "mat_1")
        assertEquals(AiChatLogic.Phase.GeneratingCards, state.phase)
        assertEquals("mat_1", state.firstMaterialId)
        state = AiChatLogic.onProgress(state, "cards=2|latest=题A")
        assertEquals(2, state.generatedCount)
        state = AiChatLogic.onMapReady(state)
        assertEquals(AiChatLogic.Phase.MapReady, state.phase)
        assertTrue(AiChatLogic.notesOrStepToast(AiChatLogic.LearningMode.Notes))
    }

    @Test
    fun gearDefaultsOff() {
        val gear = AiChatLogic.GearSettings()
        assertFalse(gear.targetCardsOn)
        assertFalse(gear.aiNoteOn)
        assertFalse(gear.keepOriginal)
        assertEquals("", gear.targetCards)
        assertEquals("", gear.aiNote)
    }

    @Test
    fun retryUsesExistingPackWithoutSaveSheet() {
        var state = AiChatLogic.State(packId = "pack_1", firstMaterialId = "mat_1", jobId = "job_old")
        state = AiChatLogic.onFailed(state)
        assertEquals(AiChatLogic.Phase.Failed, state.phase)
        assertTrue(AiChatLogic.canRetryExistingJob(state))
        state = AiChatLogic.onRetry(state)
        assertEquals(AiChatLogic.Phase.GeneratingCards, state.phase)
        assertEquals("pack_1", state.packId)
        assertEquals("mat_1", state.firstMaterialId)
        assertEquals("", state.jobId)
    }

    @Test
    fun retryWithoutPackReturnsToThinkingFirst() {
        var state = AiChatLogic.State()
        state = AiChatLogic.onFailed(state)
        assertFalse(AiChatLogic.canRetryExistingJob(state))
        state = AiChatLogic.onRetry(state)
        assertEquals(AiChatLogic.Phase.ThinkingFirst, state.phase)
    }


    @Test
    fun failedKeepsLandingAndAppendsRetryCard() {
        var state = AiChatLogic.afterFirstThought(AiChatLogic.State(), "材料A", packId = "p", firstMaterialId = "m")
        assertTrue(state.landingPinned)
        state = AiChatLogic.onFailed(state)
        assertTrue(AiChatLogic.showLandingBlock(state))
        assertEquals(1, state.retryCards.size)
        assertTrue(state.retryCards.single().enabled)
        state = AiChatLogic.onRetry(state)
        assertEquals(1, state.retryCards.size)
        assertFalse(state.retryCards.single().enabled)
        assertEquals(AiChatLogic.Phase.GeneratingCards, state.phase)
        state = AiChatLogic.onFailed(state)
        assertEquals(2, state.retryCards.size)
        assertFalse(state.retryCards[0].enabled)
        assertTrue(state.retryCards[1].enabled)
    }


    private fun kinds(state: AiChatLogic.State): List<String> =
        state.timeline.map { it.kind.name + ":" + it.id }

    @Test
    fun retryThenGeneratingPutsOldRetryBeforeNewProgress() {
        var state = AiChatLogic.afterFirstThought(AiChatLogic.State(), "材料A", packId = "p", firstMaterialId = "m")
        state = AiChatLogic.onSaved(state, "job_1", "p", firstMaterialId = "m")
        assertEquals(listOf("Landing:landing", "Generation:gen_1"), kinds(state))
        state = AiChatLogic.onFailed(state)
        assertEquals(listOf("Landing:landing", "Retry:retry_1"), kinds(state))
        state = AiChatLogic.onRetry(state)
        assertEquals(AiChatLogic.Phase.GeneratingCards, state.phase)
        assertEquals(listOf("Landing:landing", "Retry:retry_1", "Generation:gen_2"), kinds(state))
        assertFalse(state.retryCards.single().enabled)
        state = AiChatLogic.onMapReady(state)
        assertEquals(listOf("Landing:landing", "Retry:retry_1", "Generation:gen_2"), kinds(state))
    }

    @Test
    fun secondFailureAppendsNewRetryAtEndAndBubblesKeepSendOrder() {
        var state = AiChatLogic.afterFirstThought(AiChatLogic.State(), "材料A", packId = "p", firstMaterialId = "m")
        state = AiChatLogic.onSaved(state, "job_1", "p", firstMaterialId = "m")
        state = AiChatLogic.appendBubbles(state, AiChatLogic.ChatBubble("u1", true, "早一点的消息"))
        state = AiChatLogic.onFailed(state)
        assertEquals(listOf("Landing:landing", "Bubble:u1", "Retry:retry_1"), kinds(state))
        state = AiChatLogic.onRetry(state)
        state = AiChatLogic.appendBubbles(
            state,
            AiChatLogic.ChatBubble("u2", true, "重试后的消息"),
            AiChatLogic.ChatBubble("t2", false, "", thinking = true),
        )
        state = AiChatLogic.replaceBubble(state, "t2", AiChatLogic.ChatBubble("a2", false, "回复"))
        state = AiChatLogic.onFailed(state)
        assertEquals(
            listOf("Landing:landing", "Bubble:u1", "Retry:retry_1", "Bubble:u2", "Bubble:a2", "Retry:retry_2"),
            kinds(state),
        )
        assertFalse(state.retryCards[0].enabled)
        assertTrue(state.retryCards[1].enabled)
    }
}
