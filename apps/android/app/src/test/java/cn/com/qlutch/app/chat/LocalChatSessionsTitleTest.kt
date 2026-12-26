package cn.com.qlutch.app.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalChatSessionsTitleTest {
    @Test
    fun recognizedTitleWins() {
        assertEquals(
            "识别标题",
            LocalChatSessions.listTitle("识别标题", "知识包", "课程", courseMode = true),
        )
    }

    @Test
    fun missingNamesShowConversation() {
        assertEquals("对话", LocalChatSessions.listTitle("", "", "", courseMode = false))
        assertEquals("对话", LocalChatSessions.listTitle("Qlutch AI", "Qlutch AI", "Qlutch AI", courseMode = true))
    }

    @Test
    fun bothNamesUseModeTieBreak() {
        assertEquals("知识包", LocalChatSessions.listTitle("", "知识包", "课程", courseMode = false))
        assertEquals("课程", LocalChatSessions.listTitle("", "知识包", "课程", courseMode = true))
    }

    @Test
    fun singleNameIsUsed() {
        assertEquals("知识包", LocalChatSessions.listTitle("", "知识包", "", courseMode = true))
        assertEquals("课程", LocalChatSessions.listTitle("", "", "课程", courseMode = false))
    }
}
