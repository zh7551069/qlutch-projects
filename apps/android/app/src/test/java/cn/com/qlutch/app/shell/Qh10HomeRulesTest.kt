package cn.com.qlutch.app.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Qh10HomeRulesTest {
    @Test
    fun opponentRefreshTogglesAndDoesNotLeaveThePair() {
        assertEquals(Opponent.Zhe, LiveHomeRules.nextOpponent(Opponent.Zhou))
        assertEquals(Opponent.Zhou, LiveHomeRules.nextOpponent(Opponent.Zhe))
        assertEquals("小周", LiveHomeRules.opponentName(Opponent.Zhou))
        assertEquals("阿哲", LiveHomeRules.opponentName(Opponent.Zhe))
    }

    @Test
    fun boardExperienceStaysZeroAndTheFourthRowHasNoRank() {
        for (span in listOf(BoardSpan.Week, BoardSpan.All)) {
            val rows = LiveHomeRules.board(span)
            assertEquals(4, rows.size)
            assertFalse(rows[3].ranked)
            assertEquals(null, LiveHomeRules.rankArt(3))
            assertTrue(rows[0].ranked && rows[1].ranked && rows[2].ranked)
        }
        assertEquals(listOf("我", "林小夏", "小周", "陈默"), LiveHomeRules.board(BoardSpan.Week).map { it.name })
        assertEquals(listOf("林小夏", "我", "小周", "阿哲"), LiveHomeRules.board(BoardSpan.All).map { it.name })
        assertEquals(0, LiveHomeRules.experience)
        assertEquals("0 经验", LiveHomeRules.experienceText())
        assertEquals("0 经验", MeHomeRules.experienceText())
    }

    @Test
    fun missingReadsStayEmptyInsteadOfPictureNumbers() {
        assertEquals("", LiveHomeRules.coinsText(null))
        assertEquals("", MeHomeRules.coinsText(null))
        assertEquals("12", LiveHomeRules.coinsText(12))
        assertEquals("", LiveHomeRules.cooldownText())
        assertEquals("0", LiveHomeRules.eggText())
        assertEquals("0", LiveHomeRules.scoreText())
        assertEquals("", MeHomeRules.headerSchoolLine())
        assertEquals("0 位关注者 · 0 个正在关注", MeHomeRules.headerFollowLine())
    }

    @Test
    fun profileFillUsesOnlyCompletedOfficialValues() {
        val empty = MeHomeRules.profile(null, emptyList())
        assertEquals("", empty.nickname)
        assertEquals(null, empty.avatarSlug)
        assertEquals("", empty.age)
        val filled = MeHomeRules.profile(
            " 小林 ",
            listOf(
                StepFill("avatar", "completed", "panda"),
                StepFill("age", "completed", "16"),
                StepFill("nickname", "completed", "忽略"),
            ),
        )
        assertEquals("小林", filled.nickname)
        assertEquals("panda", filled.avatarSlug)
        assertEquals("16", filled.age)
        val pending = MeHomeRules.profile(
            "",
            listOf(StepFill("avatar", "pending", "lion"), StepFill("age", "completed", "  ")),
        )
        assertEquals(null, pending.avatarSlug)
        assertEquals("", pending.age)
        val dragon = MeHomeRules.profile("阿青", listOf(StepFill("avatar", "completed", "dragon")))
        assertEquals(null, dragon.avatarSlug)
        assertFalse(MeHomeRules.avatarSlugs.contains("dragon"))
        assertEquals(10, MeHomeRules.avatarSlugs.size)
    }

    @Test
    fun localeAndRegionStayInsideTheOpenEnums() {
        assertEquals("zh-Hans", MeHomeRules.keptLocale("zh-Hans"))
        assertEquals("zh-Hant", MeHomeRules.keptLocale("zh-Hant"))
        assertEquals("", MeHomeRules.keptLocale("en"))
        assertEquals("", MeHomeRules.keptLocale(null))
        assertEquals("简体中文", MeHomeRules.localeLabel("zh-Hans"))
        assertEquals("繁体中文", MeHomeRules.localeLabel("zh-Hant"))
        assertEquals("", MeHomeRules.localeLabel("en"))
        assertEquals("", MeHomeRules.localeLabel(""))
        assertTrue(MeHomeRules.localeCanApply("zh-Hans"))
        assertFalse(MeHomeRules.localeCanApply(null))
        assertFalse(MeHomeRules.languages.filter { it.title.startsWith("英语") }.any { MeHomeRules.localeCanApply(it.code) })
        assertEquals("+86", MeHomeRules.keptRegion("+86"))
        assertEquals("+852", MeHomeRules.keptRegion("+852"))
        assertEquals("", MeHomeRules.keptRegion("+1"))
    }

    @Test
    fun deleteStaysDisabledAndSettingsChromeFollowsThePlace() {
        assertFalse(MeHomeRules.deleteCanSubmit(""))
        assertFalse(MeHomeRules.deleteCanSubmit("删除我的账号"))
        assertFalse(MeHomeRules.deleteCanSubmit("删除我的账号 "))
        assertEquals(139, MeHomeRules.deleteRed)
        assertEquals(147, MeHomeRules.deleteGreen)
        assertEquals(176, MeHomeRules.deleteBlue)
        assertFalse(MeHomeRules.hidesDock(MePlace.Root))
        assertFalse(MeHomeRules.hidesDock(MePlace.Notice))
        assertFalse(MeHomeRules.hidesDock(MePlace.Edit))
        assertTrue(MeHomeRules.hidesDock(MePlace.Settings))
        assertTrue(MeHomeRules.hidesDock(MePlace.Delete))
        assertTrue(MeHomeRules.showsPlus(MePlace.Root))
        assertFalse(MeHomeRules.showsPlus(MePlace.Notice))
        assertFalse(MeHomeRules.showsPlus(MePlace.Edit))
        assertFalse(MeHomeRules.showsPlus(MePlace.Settings))
    }

    @Test
    fun demoPacksDoNotOpenThePackPageAndSchoolStartsEmpty() {
        assertEquals(4, MeHomeRules.demoPacks.size)
        assertTrue(MeHomeRules.demoPacks.all { !MeHomeRules.demoPackOpensPage(it) })
        assertFalse(MeHomeRules.schoolHasAccountData())
        assertEquals("小", MeHomeRules.typeLabel(TypeSize.Small))
        assertEquals("默认", MeHomeRules.typeLabel(TypeSize.Default))
        assertEquals("大", MeHomeRules.typeLabel(TypeSize.Large))
        assertEquals("特大", MeHomeRules.typeLabel(TypeSize.Extra))
        assertEquals("数学", LiveHomeRules.demoGroupName)
        assertEquals("还没有消息", LiveHomeRules.demoGroupSub)
        assertTrue(MeHomeRules.filterSchools("数学").isEmpty())
        assertEquals(listOf("星河中学"), MeHomeRules.filterSchools("星河").map { it.name })
    }

    @Test
    fun phonePagesDoNotCallWritesOrBorrowPictureAccountNumbers() {
        val android = listOf(
            "src/main/java/cn/com/qlutch/app/shell/LiveHomePage.kt",
            "src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt",
            "src/main/java/cn/com/qlutch/app/shell/ShellAccount.kt",
            "src/main/java/cn/com/qlutch/app/shell/LiveHomeRules.kt",
            "src/main/java/cn/com/qlutch/app/shell/MeHomeRules.kt",
            "src/main/java/cn/com/qlutch/app/MainActivity.kt",
        ).joinToString("\n") { source(it) }
        val ios = listOf(
            "Qlutch/Shell/LiveHomePage.swift",
            "Qlutch/Shell/MeHomePage.swift",
            "Qlutch/Shell/LiveHomeRules.swift",
            "Qlutch/Shell/MeHomeRules.swift",
            "Qlutch/ContentView.swift",
        ).joinToString("\n") { iosSource(it) }
        for (text in listOf(android, ios)) {
            assertFalse(text.contains("功能待开始"))
            assertFalse(text.contains("putIdentityOnboarding"))
            assertFalse(text.contains("putIdentityProfile"))
            assertFalse(text.contains("revokeIdentitySession"))
            assertFalse(text.contains("knowledge_packs"))
            assertFalse(text.contains("exam_point_count"))
            assertFalse(text.contains("leaderboard"))
            assertFalse(text.contains("4d312eb07763f836c833e0e66b667478f158a435"))
            assertFalse(text.contains("10086001"))
            assertFalse(text.contains("1.4.2"))
            assertFalse(text.contains("140200"))
            assertFalse(text.contains("abc12def"))
            assertFalse(text.contains("紫龙"))
        }
        assertTrue(android.contains("\"/v1/home\""))
        assertTrue(android.contains("\"/v1/identity/onboarding\""))
        assertTrue(android.contains("\"/v1/identity/profile\""))
        assertTrue(android.contains("LiveHomePage"))
        assertTrue(android.contains("MeHomePage"))
        assertTrue(ios.contains("getHome"))
        assertTrue(ios.contains("getIdentityOnboarding"))
        assertTrue(ios.contains("getIdentityProfile"))
        assertEquals(listOf("首页", "Live", "知识包", "好友", "我的"), tabLabels(source("src/main/java/cn/com/qlutch/app/MainActivity.kt")))
        assertEquals(listOf("首页", "Live", "知识包", "好友", "我的"), tabLabels(iosSource("Qlutch/ContentView.swift")))
    }

    private fun tabLabels(text: String): List<String> {
        val pattern = Regex("BridgeTab\\((?:title: )?\"([^\"]+)\"")
        return pattern.findAll(text).map { it.groupValues[1] }.toList()
    }

    private fun source(relative: String): String = moduleFile(relative).readText()

    private fun iosSource(relative: String): String {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val candidates = listOf(
            File(cwd, "../../ios/$relative"),
            File(cwd, "../ios/$relative"),
            File(cwd, "apps/ios/$relative"),
        )
        return (candidates.firstOrNull { it.exists() } ?: error("missing ios $relative")).readText()
    }

    private fun moduleFile(relative: String): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val candidates = listOf(File(cwd, relative), File(cwd, "app/$relative"), File(cwd, "apps/android/app/$relative"))
        return candidates.firstOrNull { it.exists() } ?: error("missing $relative from ${cwd.absolutePath}")
    }
}
