package dev.qlutch.app.home

import dev.qlutch.contract.AccountSummary
import dev.qlutch.contract.FriendPkItem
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
import java.io.File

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
    fun serverRemainingSyncsTheBarAndExpiredCardsAreNotDrawn() {
        assertEquals(HomeRules.FILL_MID, HomeRules.inviteFill(5), 0.0001f)
        assertEquals(1f, HomeRules.inviteFill(0), 0.0001f)
        assertTrue(HomeRules.inviteVisible(5, "2030-01-01T00:00:10Z", "2030-01-01T00:00:05Z"))
        assertTrue(HomeRules.inviteVisible(5, "2020-01-01T00:00:10Z", "2020-01-01T00:00:05Z"))
        assertTrue(HomeRules.inviteVisible(5, "not-a-time", "also-not"))
        assertFalse(HomeRules.inviteVisible(0, "2030-01-01T00:00:10Z", "2030-01-01T00:00:05Z"))
        assertFalse(HomeRules.inviteVisible(4, "2030-01-01T00:00:10Z", "2030-01-01T00:00:10Z"))

        val live = HomeRules.fromSnapshot(
            snapshot(
                ItemListOnlineChallenges(listOf(invite(5, "2030-01-01T00:00:00Z", "2030-01-01T00:00:10Z"))),
                serverTime = "2030-01-01T00:00:05Z",
            ),
        )
        assertTrue(live.showOnline)
        assertEquals(1, live.invites.size)
        assertEquals(HomeRules.FILL_MID, live.invites[0].fill, 0.0001f)

        val zero = HomeRules.fromSnapshot(
            snapshot(
                ItemListOnlineChallenges(listOf(invite(0, "2030-01-01T00:00:00Z", "2030-01-01T00:00:10Z"))),
                serverTime = "2030-01-01T00:00:09Z",
            ),
        )
        assertFalse(zero.showOnline)
        assertTrue(zero.invites.isEmpty())
        assertEquals(HomeRules.EMPTY_PK, zero.pkEmpty)

        val ended = HomeRules.fromSnapshot(
            snapshot(
                ItemListOnlineChallenges(
                    listOf(
                        invite(4, "2030-01-01T00:00:00Z", "2030-01-01T00:00:10Z"),
                        invite(6, "2030-01-01T00:00:00Z", "2030-01-01T00:00:16Z"),
                    ),
                ),
                serverTime = "2030-01-01T00:00:10Z",
            ),
        )
        assertTrue(ended.showOnline)
        assertEquals(1, ended.invites.size)
        assertEquals(HomeRules.inviteFill(6), ended.invites[0].fill, 0.0001f)
    }

    @Test
    fun emptyFriendPkKeepsItsTitleAndHasNoTenSecondField() {
        val empty = HomeRules.fromSnapshot(emptySnapshot())
        assertFalse(empty.showOnline)
        assertTrue(empty.invites.isEmpty())
        assertTrue(empty.pk.isEmpty())
        assertEquals(HomeRules.EMPTY_PK, empty.pkEmpty)
        assertEquals("向好友发起 PK", HomeRules.TITLE_PK)

        val withPk = HomeRules.fromSnapshot(
            snapshot(
                ItemListOnlineChallenges(emptyList()),
                ItemListFriendPk(
                    listOf(FriendPkItem("card", PersonSummary("peer", "小林", null), "pack", "英语词汇")),
                ),
            ),
        )
        assertFalse(withPk.showOnline)
        assertTrue(withPk.invites.isEmpty())
        assertNull(withPk.pkEmpty)
        assertEquals(1, withPk.pk.size)
        assertEquals("小林", withPk.pk[0].name)
        assertEquals("英语词汇", withPk.pk[0].title)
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

    @Test
    fun homeBridgeIconsStayOnTheLockedHashes() {
        assertEquals("a1a5b23c12d3a9077a13a2e4ad15888e99059b2e", HomeArt.map)
        assertEquals("bf95226a365a1b8d5e995f5a7b2bbff831ed46c1", HomeArt.fabGamepad)
        assertEquals("8ea0508bbe1f6e1f0647d5777ed87cb5667e5d53", HomeArt.tabHome)
        assertEquals("464f6ee06cbf30d6aca59a0926319f0b390af797", HomeArt.tabMe)
        assertEquals("acca67e209a08a73d66cb1e2a49bbda6db496dd9", HomeArt.livePk)
        assertEquals("46b9320985fcb6fcbbbf5ebec6fa4f2a72462157", HomeArt.wave)
        assertEquals("7a451af7829688c7143ffb75b1d164f195866f96", HomeArt.pkChat)
        assertEquals("0439dfd9f8b0a8991894aea6a213f010515d6eee", HomeArt.sidebarAvatar)
        assertEquals("014eb2025aafe9adf122ce75b292de0fe966130e", HomeArt.tabPractice)
        assertEquals("6a573e2bfae477d986b3cb18a5c54b29fa96cbdc", HomeArt.tabPk)
        assertEquals("81e5b41a6107990cdf25f88f3132f891cb630b8f", HomeArt.tabFriends)
        val android = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val iosArt = repoFile("apps/ios/Qlutch/Home/HomeRules.swift").readText()
        assertTrue(android.contains("y = 41.77.dp"))
        assertTrue(ios.contains("y: 41.77"))
        assertFalse(android.contains("rememberInfiniteTransition"))
        assertFalse(ios.contains("TimelineView"))
        assertTrue(android.contains("HomeArt.sidebarAvatar"))
        assertTrue(ios.contains("HomeArt.sidebarAvatar"))
        for (name in listOf(HomeArt.map, HomeArt.fabGamepad, HomeArt.tabHome, HomeArt.tabMe, HomeArt.livePk, HomeArt.wave, HomeArt.pkChat)) {
            assertTrue(iosArt.contains(name))
            val bridge = repoFile("design/bridge-export/home-20261130/images/$name.png").readBytes()
            assertTrue(bridge.contentEquals(repoFile("apps/android/app/src/main/assets/home/$name.png").readBytes()))
            assertTrue(bridge.contentEquals(repoFile("apps/ios/Qlutch/HomeAssets/$name.png").readBytes()))
        }
        val harmony = repoFile("apps/harmony/entry/src/main/ets/home/HomeRules.ets").readText()
        assertTrue(harmony.contains("1cbe315c9ad18d4b4b48eb45ebabb3f41d01b90a"))
        assertTrue(harmony.contains("0439dfd9f8b0a8991894aea6a213f010515d6eee"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("Missing $relative")
    }

    private fun emptySnapshot(): HomeSnapshot = snapshot(ItemListOnlineChallenges(emptyList()))

    private fun invite(remaining: Long, presented: String, expires: String) = OnlineChallengeItem(
        "chg",
        PersonSummary("usr", "阿南", null),
        "pack",
        "金字塔原理",
        remaining,
        presented,
        expires,
    )

    private fun snapshot(
        challenges: ItemListOnlineChallenges,
        friendPk: ItemListFriendPk = ItemListFriendPk(emptyList()),
        serverTime: String = "2026-11-29T00:00:00Z",
    ): HomeSnapshot {
        return HomeSnapshot(
            serverTime,
            WalletSummary(0L),
            PracticeSummary(0L),
            SocialSummary(0L),
            ItemListStudyContinue(emptyList()),
            challenges,
            friendPk,
            ItemListFriendsRecent(emptyList()),
            ItemListConversations(emptyList()),
            ItemListKnowledgePacks(emptyList()),
            AccountSummary("usr", false, true, true),
            "READY_HOME",
        )
    }
}
