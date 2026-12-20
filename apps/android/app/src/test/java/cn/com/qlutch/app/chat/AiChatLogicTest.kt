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
        val progress = AiChatLogic.parseProgress("cards=8|latest=辅助编程的主要形态和主导者是什么？")
        assertEquals(8, progress.cards)
        assertEquals(0, progress.failed)
        assertEquals("辅助编程的主要形态和主导者是什么？", progress.latest)
        assertFalse(progress.complete)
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
    fun prefetchCompleteDoesNotRevealMap() {
        assertTrue(AiChatLogic.isCardsComplete("cards=8|latest=题A|complete=1"))
        assertFalse(AiChatLogic.shouldShowMap(null))
        assertFalse(AiChatLogic.shouldShowMap("running"))
        var state = AiChatLogic.onSaved(AiChatLogic.State(), "job_1", "pack_1", firstMaterialId = "mat_1")
        state = AiChatLogic.onProgress(state, "cards=2|latest=预生成题干")
        assertEquals(AiChatLogic.Phase.GeneratingCards, state.phase)
        assertFalse(AiChatLogic.shouldShowMap("running"))
    }

    @Test
    fun practiceSuccessRevealsMapAndFailureDoesNot() {
        assertTrue(AiChatLogic.shouldShowMap("succeeded"))
        assertFalse(AiChatLogic.shouldShowMap("failed_retryable"))
        var state = AiChatLogic.onSaved(AiChatLogic.State(), "job_1", "pack_1", firstMaterialId = "mat_1")
        state = AiChatLogic.onProgress(state, "cards=3|latest=真实题干")
        assertEquals(3, state.generatedCount)
        assertEquals("真实题干", state.latestCardTitle)
        state = AiChatLogic.onMapReady(state)
        assertEquals(AiChatLogic.Phase.MapReady, state.phase)
        state = AiChatLogic.onFailed(state)
        assertEquals(AiChatLogic.Phase.Failed, state.phase)
        assertEquals(AiChatLogic.FAIL_GENERATE, "生成失败，请重试")
    }

    @Test
    fun retryAfterPracticeFailureKeepsReadyImportJob() {
        var state = AiChatLogic.onSaved(AiChatLogic.State(), "job_1", "pack_1", firstMaterialId = "mat_1")
        state = state.copy(importMapReady = true, practiceJobId = "pgn_1")
        state = AiChatLogic.onFailed(state)
        state = AiChatLogic.onRetry(state)
        assertEquals(AiChatLogic.Phase.GeneratingCards, state.phase)
        assertEquals("job_1", state.jobId)
        assertEquals("", state.practiceJobId)
        assertTrue(state.importMapReady)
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

    // 变更条 v0.1.0（2026-12-18）：注册拍照保存成功后完成首包引导。

    @Test
    fun registrationSaveSuccessMarksFirstPackDone() {
        // C1：注册路径保存成功 → 标记完成
        assertTrue(AiChatLogic.shouldMarkFirstPackDone(fromFlow = true, savedSuccessfully = true))
        // 保存成功后仍进入生成题卡，不离开聊天页
        var state = AiChatLogic.afterFirstThought(AiChatLogic.State(), "线性代数")
        state = AiChatLogic.onStartMemory(state)
        state = AiChatLogic.onSaved(state, "job_1", "pack_1")
        assertEquals(AiChatLogic.Phase.GeneratingCards, state.phase)
    }

    @Test
    fun registrationBackBeforeSaveReturnsToPhotoStep() {
        // C2：保存成功前顶栏返回 → 回注册拍照，不标记
        assertFalse(AiChatLogic.shouldMarkFirstPackDone(fromFlow = true, savedSuccessfully = false))
        assertFalse(AiChatLogic.backGoesHome(fromFlow = true, savedSuccessfully = false))
    }

    @Test
    fun registrationBackAfterSaveGoesHome() {
        // C3：保存成功后顶栏返回 → 首页
        assertTrue(AiChatLogic.backGoesHome(fromFlow = true, savedSuccessfully = true))
    }

    @Test
    fun closingSaveSheetWithoutSaveKeepsLandingAndNotDone() {
        // C4：关闭保存面板未保存 → 落地态，保留「开始记忆」，未完成
        var state = AiChatLogic.afterFirstThought(AiChatLogic.State(), "线性代数")
        state = AiChatLogic.onStartMemory(state)
        assertEquals(AiChatLogic.Phase.SaveSheet, state.phase)
        state = AiChatLogic.onCancelSave(state)
        assertEquals(AiChatLogic.Phase.Landing, state.phase)
        assertEquals("开始记忆", AiChatLogic.primaryLabel(state.mode))
        assertFalse(AiChatLogic.shouldMarkFirstPackDone(fromFlow = true, savedSuccessfully = false))
    }

    @Test
    fun deleteBeforeSaveGoesHomeWithoutMarkingDone() {
        // C5：确认删除 → 首页；保存前删除不标记完成（标记只看保存成功）
        assertTrue(AiChatLogic.deleteGoesHome(fromFlow = true))
        assertFalse(AiChatLogic.shouldMarkFirstPackDone(fromFlow = true, savedSuccessfully = false))
    }

    @Test
    fun homePhotoImportDoesNotChangeFirstPackGuide() {
        // C6：首页照片导入不标记首包引导，返回保持原行为
        assertFalse(AiChatLogic.shouldMarkFirstPackDone(fromFlow = false, savedSuccessfully = true))
        assertFalse(AiChatLogic.shouldMarkFirstPackDone(fromFlow = false, savedSuccessfully = false))
        assertFalse(AiChatLogic.backGoesHome(fromFlow = false, savedSuccessfully = true))
        assertFalse(AiChatLogic.deleteGoesHome(fromFlow = false))
    }

    @Test
    fun parseProgress_readsFailedCount() {
        val progress = AiChatLogic.parseProgress("cards=10|failed=2|latest=题干")
        assertEquals(10, progress.cards)
        assertEquals(2, progress.failed)
        assertEquals("题干", progress.latest)
        assertEquals("已生成10张卡，失败2张", AiChatLogic.progressLabel(10, 2))
    }

    @Test
    fun elapsedLabel_switchesFormatAtOneMinute() {
        assertEquals("已运行0秒", AiChatLogic.elapsedLabel(0))
        assertEquals("已运行59秒", AiChatLogic.elapsedLabel(59))
        assertEquals("已运行1分0秒", AiChatLogic.elapsedLabel(60))
        assertEquals("已运行2分5秒", AiChatLogic.elapsedLabel(125))
        assertEquals("已运行10分0秒", AiChatLogic.elapsedLabel(600))
    }

    @Test
    fun parseCreatedAtMs_readsServerTimestamp() {
        assertEquals(0L, AiChatLogic.parseCreatedAtMs("1970-01-01T00:00:00Z"))
        assertEquals(1500L, AiChatLogic.parseCreatedAtMs("1970-01-01T00:00:01.5Z"))
        assertNull(AiChatLogic.parseCreatedAtMs(null))
        assertNull(AiChatLogic.parseCreatedAtMs("not-a-time"))
    }
}
