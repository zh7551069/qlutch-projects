package cn.com.qlutch.app.chat

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStartTimingTest {
    private fun source(name: String): String {
        val candidates = listOf(
            File("src/main/java/cn/com/qlutch/app/chat/$name"),
            File("app/src/main/java/cn/com/qlutch/app/chat/$name"),
            File("apps/android/app/src/main/java/cn/com/qlutch/app/chat/$name"),
        )
        return candidates.first { it.isFile }.readText()
    }

    @Test
    fun modeCardsDoNotCreateSessionAndStartButtonsDo() {
        val chat = source("AiChatActivity.kt")
        val memoryCard = chat.substringAfter("title = \"记忆模式\"").substringBefore("title = \"笔记\"")
        val stepCard = chat.substringAfter("title = \"分步课程\"").substringBefore("AiChatLogic.primaryLabel")
        assertFalse(memoryCard.contains("ensureForImport"))
        assertFalse(stepCard.contains("ensureForImport"))
        assertTrue(chat.contains("rememberSessionOnStart(\"memory\")"))
        assertTrue(chat.contains("rememberSessionOnStart(\"course\")"))
        val notesButton = chat.substringAfter("AiChatLogic.notesOrStepToast(state.mode)").substringBefore("state.mode == AiChatLogic.LearningMode.StepByStep")
        assertFalse(notesButton.contains("rememberSessionOnStart"))
    }

    @Test
    fun linkedPackDetailDoesNotDrawTabsOnTop() {
        val main = File("src/main/java/cn/com/qlutch/app/MainActivity.kt").takeIf { it.isFile }
            ?: File("app/src/main/java/cn/com/qlutch/app/MainActivity.kt")
        val text = main.readText()
        val linked = text.indexOf("if (!linked.isNullOrEmpty() && accessToken.isNotEmpty())")
        val guard = text.indexOf("if (linked.isNullOrEmpty())")
        val home = text.indexOf("HomeV1Screen(")
        assertTrue(linked >= 0 && guard > linked && home > guard)
    }
}
