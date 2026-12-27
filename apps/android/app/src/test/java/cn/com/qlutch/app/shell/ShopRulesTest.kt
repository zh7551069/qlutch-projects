package cn.com.qlutch.app.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopRulesTest {
    private fun quest(id: String, status: String, action: String) = ShopQuest(id, id, 0, 1, 50, status, action)

    @Test
    fun claimedCardsLeaveTheDailyList() {
        val quests = listOf(
            quest("streak_5", "claimed", "study_today"),
            quest("live_win", "incomplete", "live"),
        )
        assertEquals(listOf("live_win"), ShopRules.visibleQuests(quests).map { it.questId })
    }

    @Test
    fun claimableCountIgnoresIncomplete() {
        val quests = listOf(
            quest("a", "claimable", "live"),
            quest("b", "incomplete", "live"),
            quest("c", "claimed", "live"),
        )
        assertEquals(1, ShopRules.claimableCount(quests))
    }

    @Test
    fun insufficientWhenPriceMissingOrBalanceLow() {
        val priced = ShopSku("hint_5", "hint", 5, 75, true)
        val unpriced = ShopSku("essence_legendary_75", "essence_legendary", 75, null, false)
        assertFalse(ShopRules.showsNotEnough(75, priced))
        assertTrue(ShopRules.showsNotEnough(74, priced))
        assertTrue(ShopRules.showsNotEnough(99999, unpriced))
    }

    @Test
    fun chestOpensOnlyWhenCountPositive() {
        assertFalse(ShopRules.chestButtonOpens(0))
        assertTrue(ShopRules.chestButtonOpens(1))
    }

    @Test
    fun threeTapsOnlyAdvancePresentation() {
        assertEquals(1, ShopRules.nextChestStep(0))
        assertEquals(2, ShopRules.nextChestStep(1))
        assertEquals(3, ShopRules.nextChestStep(2))
        assertEquals(3, ShopRules.nextChestStep(3))
        assertEquals("chest_tap", ShopRules.chestSound(1))
        assertEquals("chest_tap", ShopRules.chestSound(2))
        assertEquals("chest_tap", ShopRules.chestSound(3))
    }

    @Test
    fun holdNeedsFullDuration() {
        assertFalse(ShopRules.holdCompleted(1199))
        assertTrue(ShopRules.holdCompleted(1200))
    }

    @Test
    fun multiShareJoinsNamesAndSumsSheets() {
        assertEquals("agent-sub + AI Agent Value Proposition", ShopRules.shareTitle(listOf("agent-sub", "AI Agent Value Proposition")))
        assertEquals("37 张", ShopRules.shareSheets(listOf(27, 10)))
        assertFalse(ShopRules.shareEnabled(0))
        assertTrue(ShopRules.shareEnabled(1))
        assertTrue(ShopRules.shareEnabled(2))
    }

    @Test
    fun liveStaysIncompleteButtonAndStreakIncompleteHasNoInventedButton() {
        assertEquals("开始直播", ShopRules.questButton(quest("live_win", "incomplete", "live")))
        assertEquals("查找好友", ShopRules.questButton(quest("follow_3", "incomplete", "find_friends")))
        assertEquals("分享卡组", ShopRules.questButton(quest("share_deck", "incomplete", "share_deck")))
        assertEquals("", ShopRules.questButton(quest("streak_5", "incomplete", "study_today")))
        assertEquals("领取", ShopRules.questButton(quest("streak_5", "claimable", "study_today")))
    }

    @Test
    fun prizeTextDoesNotRewriteNonCoinPrizeAsPlus47() {
        assertEquals("+47", ShopRules.prizeText(ShopPrize("coins", "", 47)))
        assertEquals("提示 ×5", ShopRules.prizeText(ShopPrize("item", "hint", 5)))
    }
}
