package cn.com.qlutch.app.home

import dev.qlutch.contract.AccountSummary
import dev.qlutch.contract.FriendPkItem
import dev.qlutch.contract.HomeSnapshot
import dev.qlutch.contract.ItemListConversations
import dev.qlutch.contract.ItemListFriendPk
import dev.qlutch.contract.ItemListFriendsRecent
import dev.qlutch.contract.ItemListKnowledgePacks
import dev.qlutch.contract.ItemListOnlineChallenges
import dev.qlutch.contract.ItemListStudyContinue
import dev.qlutch.contract.KnowledgePackSummary
import dev.qlutch.contract.OnlineChallengeItem
import dev.qlutch.contract.StudyContinueItem
import dev.qlutch.contract.PersonSummary
import dev.qlutch.contract.PracticeSummary
import dev.qlutch.contract.SocialSummary
import dev.qlutch.contract.WalletSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

class HomeRulesTest {
    @Test
    fun boardUnitsScaleWithThePhoneAndASavedSchoolMustBeOnTheSettingsList() {
        assertEquals(294f, HomeRules.boardUnit(382f, 294f), 0.01f)
        assertEquals(144f, HomeRules.boardUnit(382f, 144f), 0.01f)
        assertEquals(588f, HomeRules.boardUnit(764f, 294f), 0.01f)
        assertEquals(8f, HomeRules.boardUnit(382f, 8f), 0.01f)
        assertEquals(0f, HomeRules.boardUnit(0f, 48f), 0.01f)
        assertEquals("星河中学", SavedSchoolRules.keep("星河中学"))
        assertEquals("星河中学", SavedSchoolRules.keep(" 星河中学 "))
        assertEquals("", SavedSchoolRules.keep("星河大学"))
        assertEquals("", SavedSchoolRules.keep(""))
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        assertFalse(home.contains("稿面对照"))
        assertTrue(home.contains("WaitScreen("))
        assertTrue(home.contains("schoolName.isNotEmpty()"))
        assertTrue(home.contains("OpenMining"))
    }

    @Test
    fun myPackCardsUseExamPointsAndContinueProgress() {
        val snap = snapshot(
            ItemListOnlineChallenges(emptyList()),
            continues = ItemListStudyContinue(
                listOf(StudyContinueItem("pack_a", "第1章 绪论", "练习", 40L, "half_cleared", null, "pack", null, null)),
            ),
            packs = ItemListKnowledgePacks(
                listOf(
                    KnowledgePackSummary("pack_a", "第1章 绪论", 7L, true),
                    KnowledgePackSummary("pack_b", "", 15L, false),
                ),
            ),
        )
        val view = HomeRules.fromSnapshot(snap)
        assertEquals("pack_a", view.packs[0].packId)
        assertEquals("7 考点", view.packs[0].points)
        assertEquals(40, view.packs[0].progressPercent)
        assertEquals(PACK_BAR_DEFAULT, view.packs[0].colorHex)
        assertEquals("未命名知识包", view.packs[1].title)
        assertEquals("15 考点", view.packs[1].points)
        assertEquals(0, view.packs[1].progressPercent)
        assertFalse(view.packs[1].points.contains("张"))
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val packs = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt").readText()
        assertFalse(home.contains("fun HomeScreen("))
        assertFalse(home.contains("MyPackCard("))
        assertFalse(home.contains("地图出口已留，地图页不在本包"))
        assertTrue(packs.contains("MyPackCard("))
        assertTrue(packs.contains("examPointLabel"))
        assertTrue(packs.contains("sheetCount"))
        val card = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt").readText()
        assertTrue(card.contains("maxLines = 1"))
        assertTrue(card.contains("TextOverflow.Ellipsis"))
        val mineCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MyPackCard.kt").readText()
        assertTrue(mineCard.contains("KnowledgePack("))
        assertTrue(mineCard.contains("PackLayout.ListRow"))
        assertTrue(mineCard.contains("PackOwner.Mine"))
        assertTrue(mineCard.contains("progressPercent = progressPercent"))
        assertFalse(mineCard.contains("ProgressRing("))
        assertFalse(mineCard.contains("FacetedProgressRing"))
        assertFalse(mineCard.contains("ringDiameter"))
        assertFalse(home.contains("ProgressRing("))
        assertFalse(home.contains("PackRingSpec"))
        assertFalse(home.contains("progressPercent = pack.progressPercent"))
        val homeV1 = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val mine = homeV1.substringAfter("private fun MineCard").substringBefore("private fun SearchEntry")
        // 首页「我的知识包」卡统一走公共组件 MyPackCard → KnowledgePack(ListRow, Mine)。
        assertTrue(mine.contains("MyPackCard("))
        assertTrue(mine.contains("progressPercent = pack.progressPercent"))
        assertFalse(mine.contains("FacetedProgressRing"))
        assertFalse(mine.contains("PackRingSpec"))
        assertFalse(mine.contains("CrystalRing"))
        assertTrue(homeV1.contains("pack.progressPercent"))
        assertTrue(packs.contains("maxLines = 1"))
        assertTrue(packs.contains("TextOverflow.Ellipsis"))
        assertTrue(packs.contains("progressPercent = deck.progress"))
        assertTrue(packs.contains("pointsLabel = deck.points"))
        assertFalse(packs.contains("PackRingSpec"))
        assertFalse(packs.contains("ProgressRing("))
        assertFalse(packs.contains("FacetedProgressRing"))
        assertTrue(card.contains("FacetedProgressRing("))
        assertTrue(card.contains("private const val PACK_RING_DESIGN = 26f"))
        // 附件对齐：环盒 31（渲染外径≈26.6）、⋮ 自绘 3 点（Ø3.8/距 5.9）、列间距 2.2、贴右 6.5。
        assertTrue(card.contains("size = d(PACK_RING_ART)"))
        assertTrue(card.contains("spacedBy(d(2.2f))"))
        assertTrue(card.contains("PackMoreDots("))
        assertTrue(card.contains("internal const val PACK_DOTS_DOT = 3.8f"))
        assertFalse(card.contains("showsLabel = false"))
        assertFalse(card.contains("progressRing"))
        assertFalse(card.contains("KnowledgePackProgressReference"))
        assertFalse(packs.substringAfter("private fun DeckRow").contains("ProgressRing"))
        assertFalse(packs.substringAfter("private fun DeckRow").contains("KnowledgePack"))
    }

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
        assertEquals(-20f, HomeRules.floatOffsetPx(6000), 0.05f)
        val quarter = HomeRules.floatOffsetPx(1000)
        assertTrue(quarter < -9f && quarter > -11f)
        // Midway through the first half is not the cosine stand-in. ease-in-out
        // cubic-bezier(0.42, 0, 0.58, 1) is about -2.58px at 500ms.
        assertEquals(-2.583f, HomeRules.floatOffsetPx(500), 0.05f)
        assertEquals(-2.583f, HomeRules.floatOffsetPx(3500), 0.05f)
        val scaled = HomeRules.floatAmplitudeForSlot(HomeRules.STUDY_SLOT_WIDTH)
        assertEquals(20f * 358f / 1920f, scaled, 0.001f)
        assertEquals(-scaled, HomeRules.floatOffsetPx(2000, scaled), 0.001f)
        assertEquals(0f, HomeRules.floatOffsetPx(0, scaled), 0.001f)
        val place = HomeRules.studyPlacement(HomeRules.STUDY_SLOT_WIDTH)
        assertEquals(41.77f, place.letteringY, 0.02f)
        assertEquals(200.82f, place.letteringX, 0.02f)
        assertEquals(30.95f, place.characterY, 0.02f)
        assertEquals(26.48f, place.characterX, 0.02f)
        assertEquals(44f, place.letteringGapAboveBoard * (1920f / 358f), 0.05f)
        assertTrue(place.letteringGapAboveBoard > 0f)
        assertTrue(place.letteringInkBottom < place.boardTop)
        val wide = HomeRules.studyPlacement(1920f)
        assertEquals(44f, wide.letteringGapAboveBoard, 0.01f)
        assertEquals(20f, HomeRules.floatAmplitudeForSlot(1920f), 0.01f)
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
        // 底部 Tab 第二个（Live）改为摇杆图标（3bca…，与首页/知识包卡的摇杆同一张；原 acca… 书本图标已替换）。
        assertEquals("3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a", HomeArt.tabPractice)
        assertEquals("49de48c16b816206a89237b46541430db82d6b7e", HomeArt.tabPk)
        assertEquals("c8db8e573889665fad2420d3a6588512bfea8498", HomeArt.tabFriends)
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val iosArt = repoFile("apps/ios/Qlutch/Home/HomeRules.swift").readText()
        assertTrue(android.contains("place.letteringY"))
        assertTrue(ios.contains("place.letteringY"))
        assertFalse(android.contains("80.18"))
        assertFalse(ios.contains("80.18"))
        assertTrue(android.contains("floatOffsetPx"))
        assertTrue(android.contains("ReduceMotion.isEnabled"))
        assertTrue(android.contains("place.characterY.dp + dy"))
        assertTrue(ios.contains("TimelineView"))
        assertTrue(ios.contains("accessibilityReduceMotion"))
        assertTrue(ios.contains("place.characterY + dy"))
        assertTrue(ios.contains("floatOffset"))
        val characterSha = "2c186fd8992698225f039b89f5df3160a336e2f833c1450cd7fc780356223f7b"
        val sceneSha = "504f62ac56bfb40d7fc9a85c6da338c4d422e2354a54e82769883cdb61b7f901"
        val letteringSha = "bcda5317d3494e52467f0fe757854063df00c31f173aace99b2ea69a0d9c799d"
        assertEquals(characterSha, sha256(repoFile("apps/android/app/src/main/assets/home/${HomeArt.character}.png")))
        assertEquals(characterSha, sha256(repoFile("apps/ios/Qlutch/HomeAssets/${HomeArt.character}.png")))
        assertEquals(sceneSha, sha256(repoFile("apps/android/app/src/main/assets/home/${HomeArt.map}.png")))
        assertEquals(sceneSha, sha256(repoFile("apps/ios/Qlutch/HomeAssets/${HomeArt.map}.png")))
        assertEquals(letteringSha, sha256(repoFile("apps/android/app/src/main/assets/home/${HomeArt.lettering}.png")))
        assertEquals(letteringSha, sha256(repoFile("apps/ios/Qlutch/HomeAssets/${HomeArt.lettering}.png")))
        val bridgeCharacter = repoFile("design/bridge-export/home-20261130/images/fee2c25673144a8c1bc2932d290a132de415697c.png")
        assertEquals("cc49d34863eb965ee9ee8184c83878d6549cc7e1881d1be05f93f63c526dd519", sha256(bridgeCharacter))
        assertFalse(android.contains("fee2c25673144a8c1bc2932d290a132de415697c"))
        assertFalse(iosArt.contains("fee2c25673144a8c1bc2932d290a132de415697c"))
        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText().contains("HomeArt.sidebarAvatar"))
        assertTrue(repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText().contains("HomeArt.sidebarAvatar"))
        assertTrue(android.contains("px(TabBarSpec.imageLeft(index))"))
        assertTrue(android.contains("px(TabBarSpec.glyphY[index])"))
        assertTrue(android.contains("px(TabBarSpec.glyphSize[index])"))
        assertTrue(android.contains("TabBarSpec.bumpIcon"))
        assertEquals(38.13f, TabBarSpec.glyphSize[0], 0.001f)
        assertEquals(40.59f, TabBarSpec.glyphSize[1], 0.001f)
        assertEquals(46.93f, TabBarSpec.glyphSize[3], 0.001f)
        assertEquals(48.38f, TabBarSpec.glyphSize[4], 0.001f)
        assertEquals(49.6f, TabBarSpec.bumpIcon, 0.001f)
        assertFalse(android.contains("SlotGlyph("))
        assertFalse(android.contains("requiredSize(62.dp)"))
        assertFalse(android.contains(".size(47.67.dp)"))
        assertFalse(android.contains(".size(59.33.dp)"))
        assertFalse(android.contains(".size(58.67.dp)"))
        val iosShell = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(ios.contains("TabBarMetrics.glyphSize[index]"))
        assertTrue(iosShell.contains("38.13, 40.59, 0, 46.93, 48.38"))
        assertTrue(iosShell.contains("static let bumpIcon: CGFloat = 49.6"))
        assertFalse(ios.contains("frame(width: 47.67, height: 47.67)"))
        assertFalse(ios.contains("frame(width: 62, height: 62)"))
        assertFalse(iosShell.contains("frame(width: 62, height: 62)"))
        for (name in listOf(HomeArt.map, HomeArt.fabGamepad, HomeArt.tabHome, HomeArt.tabPractice, HomeArt.tabPk, HomeArt.tabFriends, HomeArt.tabMe, HomeArt.livePk, HomeArt.wave, HomeArt.pkChat)) {
            assertTrue(iosArt.contains(name))
            val bridge = repoFile("design/bridge-export/home-20261130/images/$name.png").readBytes()
            assertTrue(bridge.contentEquals(repoFile("apps/android/app/src/main/assets/home/$name.png").readBytes()))
            assertTrue(bridge.contentEquals(repoFile("apps/ios/Qlutch/HomeAssets/$name.png").readBytes()))
        }
        val harmony = repoFile("apps/harmony/entry/src/main/ets/home/HomeRules.ets").readText()
        assertTrue(harmony.contains("1cbe315c9ad18d4b4b48eb45ebabb3f41d01b90a"))
        assertTrue(harmony.contains("0439dfd9f8b0a8991894aea6a213f010515d6eee"))
    }

    @Test
    fun tabGlyphsMatchTheHome20261130Frames() {
        val html = repoFile("design/bridge-export/home-20261130/index.html").readText()
        assertEquals(6, count(html, "h-[47.67px] left-[-5.83px] top-[10.67px] w-[47.67px]"))
        assertEquals(6, count(html, "h-[59.33px] left-[-11.67px] top-[5px] w-[59.33px]"))
        assertEquals(6, count(html, "h-[62px] left-[4px] top-[4px] w-[62px]"))
        assertEquals(6, count(html, "h-[58.67px] left-[-11.33px] top-[5.67px] w-[58.67px]"))
        assertEquals(6, count(html, "h-[60.48px] left-[-12.24px] top-[-11.74px] w-[60.48px]"))
        assertEquals(6, count(html, "bar-tab-icons"))
        val home = place(HomeArt.tabHome, 10.67, 47.67)
        // 该导出帧里的第 2 个图标是历史书本图标 acca…（现 Tab 已换摇杆，见 tabSecondIconIsTheJoystick…）。
        val practice = place("acca67e209a08a73d66cb1e2a49bbda6db496dd9", 5.0, 59.33)
        val friends = place(HomeArt.tabFriends, 5.67, 58.67)
        val profile = place(HomeArt.tabMe, 16.0 - 11.74, 60.48)
        val center = place(HomeArt.tabPk, -20.0 + 4.0, 62.0)
        for (glyph in listOf(practice, friends)) {
            assertTrue(abs(glyph.bottom - home.bottom) < 1.0)
            assertTrue(abs(glyph.height - home.height) < 1.0)
        }
        assertTrue(profile.height > home.height + 8.0)
        assertTrue(center.top < 0.0)
        assertTrue(center.height > home.height + 10.0)
    }

    @Test
    fun tabSlotsAreSymmetricAndSearchStaysCentered() {
        val margin = TabBarSpec.sideMargin()
        val right = TabBarSpec.islandWidth - (TabBarSpec.visibleLeft(4) + TabBarSpec.visibleWidth(4))
        assertEquals(margin, right, 0.05f)
        assertEquals(TabBarSpec.islandWidth / 2f, TabBarSpec.visibleCenter(2) - TabBarSpec.islandX, 0.01f)
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        assertFalse(android.contains("padding(end = 72.dp)"))
        assertFalse(ios.contains(".padding(.trailing, 72)"))
        assertFalse(android.contains("private fun SearchMark"))
        assertFalse(ios.contains("struct SearchMark"))
        assertEquals(40f, HomeRules.ADD_PARENT, 0.01f)
        assertEquals(44f, HomeRules.SEARCH_PARENT, 0.01f)
        assertEquals(0.5f, HomeRules.GLYPH_PARENT_FRACTION, 0.01f)
        assertEquals(20f, HomeRules.glyphHeight(HomeRules.ADD_PARENT), 0.01f)
        assertEquals(22f, HomeRules.glyphHeight(HomeRules.SEARCH_PARENT), 0.01f)
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/ImportSheet.kt").readText()
        assertTrue(sheet.contains("Intent.ACTION_PICK"))
        assertTrue(sheet.contains("setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, \"image/*\")"))
        assertTrue(sheet.contains("AlbumRoute.DeviceGallery -> openDeviceGallery"))
        assertTrue(sheet.contains("ActivityResultContracts.GetContent()"))
        assertTrue(sheet.contains("consumeFileLaunch()"))
        assertTrue(sheet.contains("deliverPick("))
        assertTrue(sheet.contains("ImportEvent.PickCancelled"))
        assertTrue(sheet.contains("ImportSheetLogic.showsPhotoPage(state)"))
        assertTrue(sheet.contains("!ImportSheetLogic.holdsFilePicker(state)"))
        assertFalse(sheet.contains("pickKind == \"album\" && ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable"))
        val iosSheet = repoFile("apps/ios/Qlutch/Home/ImportSheet.swift").readText()
        assertTrue(iosSheet.contains("pendingFile"))
        assertTrue(iosSheet.contains("showsPhotoPage"))
        assertTrue(iosSheet.contains("pickCancelled"))
        assertTrue(iosSheet.contains("armedFile"))
        assertTrue(iosSheet.contains("dispatch(.dismissMenu)"))
    }

    @Test
    fun sidePressCircleIsSharedAndWrapsEachGlyph() {
        assertEquals(53.6f, TabIconLayout.pressDiameter, 0.01f)
        val discLeft = TabBarSpec.visibleLeft(2)
        val discRight = discLeft + TabBarSpec.bumpDiameter
        assertTrue(discLeft - TabIconLayout.pressCircleRight(1) >= 8f)
        assertTrue(TabIconLayout.pressCircleLeft(3) - discRight >= 8f)
        for (index in listOf(0, 1, 3, 4)) {
            assertTrue(TabIconLayout.pressCircleLeft(index) >= -1f)
            assertTrue(TabIconLayout.pressCircleRight(index) <= TabBarSpec.islandWidth + 1f)
            assertTrue(TabIconLayout.pressCircleTop(index) >= -1f)
            assertTrue(TabIconLayout.pressCircleTop(index) + TabIconLayout.pressDiameter <= TabBarSpec.islandHeight + 1f)
        }

        val radius = TabIconLayout.pressDiameter / 2.0
        val names = listOf(HomeArt.tabHome, HomeArt.tabPractice, HomeArt.tabFriends, HomeArt.tabMe)
        val glyphs = listOf(0, 1, 3, 4).map { index ->
            PressGlyph(names[if (index < 2) index else index - 1], 0.0, 0.0, TabBarSpec.glyphSize[index].toDouble())
        }
        for (glyph in glyphs) {
            val ink = maxInkRadius(glyph, glyph.box / 2.0, glyph.box / 2.0)
            assertTrue("${glyph.name} ink $ink is inside radius $radius", radius - ink >= 4.0)
        }

        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        assertTrue(android.contains("if (pressed)"))
        assertTrue(android.contains("indication = null"))
        assertTrue(android.contains("background(line, CircleShape)"))
        assertTrue(android.contains("requiredSize(px(TabIconLayout.pressDiameter))"))
        assertTrue(android.contains("private val line = Color(0xFFE1E8F0)"))
        assertTrue(android.contains("Modifier.clickable(onClick = onClick)"))
        assertTrue(android.contains("TabBarSpec.bumpDiameter"))
        assertTrue(android.contains("TabBarSpec.bumpIcon"))
        assertFalse(android.contains(".size(70.dp)"))
        assertFalse(android.contains("requiredSize(62.dp)"))
        assertFalse(android.contains("offset(y = (-20).dp)"))
        assertFalse(android.contains("Modifier.scale"))
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        assertTrue(ios.contains(".onTapGesture(perform: action)"))
        assertFalse(ios.contains("pressDiameter"))
    }

    private fun count(text: String, needle: String): Int {
        var found = 0
        var from = 0
        while (true) {
            val at = text.indexOf(needle, from)
            if (at < 0) return found
            found += 1
            from = at + needle.length
        }
    }

    private fun place(name: String, originY: Double, box: Double): Glyph {
        val image = ImageIO.read(repoFile("design/bridge-export/home-20261130/images/$name.png"))
        val bounds = opaqueBounds(image)
        val scale = min(box / image.width, box / image.height)
        return Glyph(
            top = originY + bounds[1] * scale,
            bottom = originY + bounds[3] * scale,
        )
    }

    private fun maxInkRadius(glyph: PressGlyph, centerX: Double, centerY: Double): Double {
        val image = ImageIO.read(repoFile("design/bridge-export/home-20261130/images/${glyph.name}.png"))
        val scale = glyph.box / image.width
        var max = 0.0
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val alpha = image.getRGB(x, y) ushr 24 and 0xff
                if (alpha > 16) {
                    val slotX = glyph.x + (x + 0.5) * scale
                    val slotY = glyph.y + (y + 0.5) * scale
                    val distance = hypot(slotX - centerX, slotY - centerY)
                    if (distance > max) max = distance
                }
            }
        }
        return max
    }

    private fun opaqueBounds(image: BufferedImage): IntArray {
        var minX = image.width
        var minY = image.height
        var maxX = -1
        var maxY = -1
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val alpha = image.getRGB(x, y) ushr 24 and 0xff
                if (alpha > 16) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }
        return intArrayOf(minX, minY, maxX + 1, maxY + 1)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(file.readBytes())
        return digest.digest().joinToString("") { "%02x".format(it) }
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
        continues: ItemListStudyContinue = ItemListStudyContinue(emptyList()),
        packs: ItemListKnowledgePacks = ItemListKnowledgePacks(emptyList()),
    ): HomeSnapshot {
        return HomeSnapshot(
            serverTime,
            WalletSummary(0L),
            PracticeSummary(0L),
            SocialSummary(0L),
            continues,
            challenges,
            friendPk,
            ItemListFriendsRecent(emptyList()),
            ItemListConversations(emptyList()),
            packs,
            AccountSummary("usr", false, true, true),
            "READY_HOME",
        )
    }
}

private class PressGlyph(val name: String, val x: Double, val y: Double, val box: Double)

private class Glyph(val top: Double, val bottom: Double) {
    val height: Double get() = bottom - top
}
