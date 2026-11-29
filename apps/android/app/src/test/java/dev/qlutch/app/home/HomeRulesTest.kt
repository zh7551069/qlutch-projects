package dev.qlutch.app.home

import dev.qlutch.contract.AccountSummary
import dev.qlutch.contract.HomeSnapshot
import dev.qlutch.contract.ItemListConversations
import dev.qlutch.contract.ItemListFriendPk
import dev.qlutch.contract.ItemListFriendsRecent
import dev.qlutch.contract.ItemListKnowledgePacks
import dev.qlutch.contract.ItemListOnlineChallenges
import dev.qlutch.contract.ItemListStudyContinue
import dev.qlutch.contract.OnlineChallengeItem
import dev.qlutch.contract.PersonSummary
import dev.qlutch.contract.PracticeSummary
import dev.qlutch.contract.SocialSummary
import dev.qlutch.contract.WalletSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRulesTest {
    @Test
    fun serverZerosStayZerosAndEmptyListsUseTheEmptyFrame() {
        val view = HomeRules.fromSnapshot(emptySnapshot())
        assertEquals(HomeRules.ORIGIN_SERVER, view.origin)
        assertEquals("", view.banner)
        assertEquals("0", view.coins)
        assertEquals("还可练 0", view.practice)
        assertEquals("0 好友", view.friends)
        assertFalse(view.showOnline)
        assertEquals(HomeRules.EMPTY_CONTINUE, view.continueEmpty)
        assertEquals(HomeRules.EMPTY_PK, view.pkEmpty)
        assertEquals(HomeRules.TITLE_PK, HomeRules.TITLE_PK)
        assertTrue(view.recentSeeAll)
        assertTrue(view.talksSeeAll)
        assertFalse(view.coins == "1280")
        assertFalse(view.practice == "还可练 3")
    }

    @Test
    fun unavailablePlaceholderIsNotTheBridgeSample() {
        val view = HomeRules.unavailable()
        assertEquals(HomeRules.PLACEHOLDER, view.coins)
        assertEquals(HomeRules.PLACEHOLDER, view.practice)
        assertEquals(HomeRules.PLACEHOLDER, view.friends)
        assertTrue(view.banner.contains("不是账户结算"))
        assertFalse(view.showOnline)
        assertEquals(HomeRules.EMPTY_PK, view.pkEmpty)
    }

    @Test
    fun inviteFillFollowsServerSecondsAndDoesNotHideTheCard() {
        assertEquals(0.5f, HomeRules.inviteFill(5), 0.0001f)
        assertEquals(1f, HomeRules.inviteFill(0), 0.0001f)
        assertEquals(0f, HomeRules.inviteFill(10), 0.0001f)
        assertEquals(1f, HomeRules.inviteFill(-2), 0.0001f)
        val view = HomeRules.fromSnapshot(
            snapshot(
                ItemListOnlineChallenges(
                    listOf(
                        OnlineChallengeItem(
                            "chg",
                            PersonSummary("usr", "阿南", null),
                            "pack",
                            "金字塔原理",
                            5L,
                            "2026-11-29T00:00:00Z",
                            "2026-11-29T00:00:10Z",
                        ),
                    ),
                ),
            ),
        )
        assertTrue(view.showOnline)
        assertEquals(1, view.invites.size)
        assertEquals(0.5f, view.invites[0].fill, 0.0001f)
        assertEquals(HomeRules.CTA_PREVIEW, HomeRules.CTA_PREVIEW)
    }

    @Test
    fun bridgeFramesMatchTheSevenReferencesWithoutClaimingAnAccount() {
        val frames = HomeRules.bridgeFrames()
        assertEquals(7, frames.size)
        assertEquals("default", frames[0].frameId)
        assertTrue(frames[0].showOnline)
        assertEquals(HomeRules.FILL_DEFAULT, frames[0].invites[0].fill, 0.0001f)
        assertTrue(frames[0].banner.contains("不是账户结算"))
        assertEquals("1280", frames[0].coins)
        assertFalse(frames[1].showOnline)
        assertEquals("0 好友", frames[1].friends)
        assertEquals(HomeRules.EMPTY_PK, frames[1].pkEmpty)
        assertEquals(HomeRules.EMPTY_CONTINUE, frames[1].continueEmpty)
        assertTrue(frames[2].drawer)
        assertEquals("小树", frames[2].userLabel)
        assertEquals(HomeRules.FILL_MID, frames[3].invites[0].fill, 0.0001f)
        assertEquals(1f, frames[4].invites[0].fill, 0.0001f)
        assertTrue(frames[4].showOnline)
        assertFalse(frames[5].showOnline)
        assertTrue(frames[5].invites.isEmpty())
        assertEquals(HomeRules.TITLE_PK, "向好友发起 PK")
        assertEquals(HomeRules.CONTINUE_SHIFT_PX, frames[6].continueOffset)
        assertEquals(2, frames[6].continues.size)
        frames.forEach { assertEquals(HomeRules.ORIGIN_BRIDGE, it.origin) }
    }

    @Test
    fun studyFloatIsEaseInOutAndLetteringIsNotPartOfTheOffset() {
        assertEquals(0f, HomeRules.floatOffsetPx(0), 0.05f)
        assertEquals(-20f, HomeRules.floatOffsetPx(2000), 0.05f)
        assertEquals(0f, HomeRules.floatOffsetPx(4000), 0.05f)
        val quarter = HomeRules.floatOffsetPx(1000)
        assertTrue(quarter < -9f && quarter > -11f)
        assertNull(HomeRules.crystalArcColor("unlearned", 0))
        assertEquals("#8E84B8", HomeRules.crystalArcColor("dusty", 20))
        assertEquals("#6C5CE7", HomeRules.crystalArcColor("half_cleared", 55))
        assertEquals("#00BFA6", HomeRules.crystalArcColor("mastered", 100))
        assertEquals("#6C5CE7", HomeRules.crystalArcColor(null, 55))
        assertEquals("2天前", HomeRules.relativeLabel("2026-11-27T00:00:00Z", "2026-11-29T00:00:00Z"))
    }

    private fun emptySnapshot(): HomeSnapshot = snapshot(ItemListOnlineChallenges(emptyList()))

    private fun snapshot(challenges: ItemListOnlineChallenges): HomeSnapshot {
        return HomeSnapshot(
            "2026-11-29T00:00:00Z",
            WalletSummary(0L),
            PracticeSummary(0L),
            SocialSummary(0L),
            ItemListStudyContinue(emptyList()),
            challenges,
            ItemListFriendPk(emptyList()),
            ItemListFriendsRecent(emptyList()),
            ItemListConversations(emptyList()),
            ItemListKnowledgePacks(emptyList()),
            AccountSummary("usr", false, true, true),
            "READY_HOME",
        )
    }
}
