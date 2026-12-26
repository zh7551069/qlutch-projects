package cn.com.qlutch.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakChatSessionRestoreTest {
    @Test
    fun primaryLabelsFollowWhetherModeAlreadyGenerated() {
        assertEquals("开始记忆", AiChatLogic.primaryLabel(AiChatLogic.LearningMode.Memory, memoryGenerated = false, courseGenerated = false))
        assertEquals("重新生成", AiChatLogic.primaryLabel(AiChatLogic.LearningMode.Memory, memoryGenerated = true, courseGenerated = false))
        assertEquals("开始课程", AiChatLogic.primaryLabel(AiChatLogic.LearningMode.StepByStep, memoryGenerated = true, courseGenerated = false))
        assertEquals("重新生成", AiChatLogic.primaryLabel(AiChatLogic.LearningMode.StepByStep, memoryGenerated = false, courseGenerated = true))
        assertEquals("生成笔记", AiChatLogic.primaryLabel(AiChatLogic.LearningMode.Notes, memoryGenerated = true, courseGenerated = true))
    }

    @Test
    fun restoredCompletedSessionKeepsModesInteractive() {
        val ready = AiChatLogic.State(phase = AiChatLogic.Phase.MapReady, landingPinned = true)
        assertTrue(AiChatLogic.landingInteractive(ready))
        val generating = AiChatLogic.State(phase = AiChatLogic.Phase.GeneratingCards, landingPinned = true)
        assertTrue(AiChatLogic.landingInteractive(generating))
        assertTrue(AiChatLogic.memoryGenerated(ready))
        assertFalse(AiChatLogic.memoryGenerated(generating))
    }

    @Test
    fun versionSuffixUsesBaseNameAndNextIndex() {
        assertEquals("名称_V1", AiChatLogic.nextVersionName("名称", emptyList()))
        assertEquals("名称_V2", AiChatLogic.nextVersionName("名称_V1", listOf("名称", "名称_V1")))
        assertEquals("名称_V3", AiChatLogic.nextVersionName("名称_V2", listOf("名称", "名称_V1", "名称_V2")))
        assertEquals("名称", AiChatLogic.versionBaseName("名称_V1"))
    }

    @Test
    fun aiMarkerOnlyOnAiMessages() {
        assertTrue(AiChatLogic.showsAiMarker(fromUser = false))
        assertFalse(AiChatLogic.showsAiMarker(fromUser = true))
    }
}
