package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class SchoolBoardTest {
    @Test
    fun manuscriptUsesTheBridgeSampleAndDoesNotInventASettlement() {
        assertEquals("功能待开放", SchoolBoard.pending)
        assertFalse(SchoolBoard.pending.contains("开始"))
        assertEquals("星河大学", SchoolBoard.school)
        assertEquals("看看你排第几", SchoolBoard.subtitle)
        assertEquals("850", SchoolBoard.count)
        assertEquals("位同学", SchoolBoard.classmates)
        assertEquals("850 位同学在 Qlutch", SchoolBoard.onQlutch)
        assertEquals("星河大学最受欢迎知识包", SchoolBoard.popularTitle)
        assertEquals("邀请好友，解锁你的", SchoolBoard.unlockLead)
        assertEquals("学校排行榜", SchoolBoard.unlockTail)
        assertEquals("???", SchoolBoard.ghost)
        assertEquals("邀请解锁", SchoolBoard.invite)
        assertEquals("用 200 金币解锁", SchoolBoard.coinUnlock)
        assertEquals("你", SchoolBoard.you)
        assertEquals("?", SchoolBoard.youRank)
        assertEquals("674 经验", SchoolBoard.youExperience)
        assertEquals(SchoolBoard.channel(108, 92, 231), SchoolBoard.barChapter)
        assertEquals(SchoolBoard.channel(210, 228, 51), SchoolBoard.barVocab)
        assertEquals(listOf("第 5 章", "英语词汇"), SchoolBoard.packs.map { it.title })
        assertEquals(listOf("40 张卡片", "48 张卡片"), SchoolBoard.packs.map { it.cards })
        assertEquals(listOf("小林", "阿哲"), SchoolBoard.packs.map { it.author })
        assertEquals(listOf(SchoolBoard.barChapter, SchoolBoard.barVocab), SchoolBoard.packs.map { it.bar })
        assertEquals(listOf("阿哲", "小周", "小林", "小阅", "阿南", "林夏"), SchoolBoard.ranks.map { it.name })
        assertEquals(
            listOf("1250 经验", "986 经验", "812 经验", "740 经验", "701 经验", "688 经验"),
            SchoolBoard.ranks.map { it.experience },
        )
        assertTrue(SchoolBoard.ranks.take(3).all { it.medalOuter != null && it.medalInner != null })
        assertTrue(SchoolBoard.ranks.drop(3).all { it.medalOuter == null && it.medalInner == null })
        assertNull(SchoolBoard.ranks[3].medalOuter)
        assertEquals(HomeArt.avatarAnan, SchoolBoard.youAvatar)
        assertTrue(SchoolBoard.visibleCopy.all { !it.contains("XP") && !it.contains("功能待开始") })
        assertTrue(SchoolBoard.hidesChrome(true))
        assertFalse(SchoolBoard.hidesChrome(false))
    }

    @Test
    fun newHomeKeepsTheSchoolEntry() {
        val android = source("src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt")
        val ios = iosSource("Qlutch/Home/HomeV1Screen.swift")
        assertTrue(android.contains("SchoolBand("))
        assertTrue(android.contains("SchoolLockedPage("))
        assertTrue(ios.contains("schoolCard("))
        assertTrue(ios.contains("SchoolLockedPage("))
        assertTrue(android.contains("SchoolBoard.pending"))
        assertTrue(ios.contains("SchoolBoard.pending"))
        assertFalse(source("src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").contains("SchoolHomeBlock"))
        assertFalse(iosSource("Qlutch/Home/HomeScreen.swift").contains("SchoolCardSection"))
        val shellAndroid = source("src/main/java/cn/com/qlutch/app/MainActivity.kt")
        val shellIos = iosSource("Qlutch/ContentView.swift")
        assertTrue(shellAndroid.contains("!homeSchool"))
        assertTrue(shellIos.contains("!homeSchool"))
        assertTrue(shellAndroid.contains("onSchoolChange"))
        assertTrue(shellIos.contains("onSchoolChange"))
    }

    @Test
    fun schoolPagesStayOnTheManuscriptAndDoNotCallTheNetwork() {
        val android = listOf(
            "src/main/java/cn/com/qlutch/app/home/SchoolBoard.kt",
            "src/main/java/cn/com/qlutch/app/home/SchoolBoardRules.kt",
        ).joinToString("\n") { source(it) }
        val ios = iosSource("Qlutch/Home/SchoolBoard.swift")
        for (text in listOf(android, ios)) {
            assertFalse(text.contains("QlutchClient"))
            assertFalse(text.contains("功能待开始"))
            assertFalse(text.contains("XP"))
            assertFalse(text.contains("leaderboard"))
            assertTrue(text.contains("功能待开放"))
            assertTrue(text.contains("674 经验"))
            assertTrue(text.contains("用 200 金币解锁"))
        }
        for (line in SchoolBoard.visibleCopy) {
            assertTrue(ios.contains(line))
        }
        assertTrue(ios.contains("barChapterRgb = (108, 92, 231)"))
        assertTrue(ios.contains("barVocabRgb = (210, 228, 51)"))
        assertFalse(source("src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").contains("星河大学"))
        assertFalse(iosSource("Qlutch/Shell/LearnFlowSheet.swift").contains("星河大学"))
    }

    @Test
    fun bridgeExportMatchesTheOfficialHashes() {
        val root = repoFile("design/bridge-export/首页-学校相关模块")
        val files = root.walkTopDown().filter { it.isFile }.toList()
        assertEquals(56, files.size)
        assertEquals(22, File(root, "images").listFiles()?.count { it.isFile })
        assertEquals(32, File(root, "svgs").listFiles()?.count { it.isFile })
        val html = File(root, "index.html").readBytes()
        val css = File(root, "styles.css").readBytes()
        assertEquals(84699, html.size)
        assertEquals(8903, css.size)
        assertEquals("1102e7ee4b23304cc64e73e96d9cb631", md5(html))
        assertEquals("eeee6eb846bea20aa8971aabeae41cc6", md5(css))
        assertEquals("51d6d7a413c52a14a0dbfca9c3311e738119119a3c600a334a9be58535d1f204", sha256(html))
        assertEquals("762f991894def6de5d8eacfb84597a8734c7fb002819daf30c317e5ef8a5ea81", sha256(css))
        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.29\""))
        assertTrue(gradle.contains("versionCode = 129"))
        val api = source("src/main/java/cn/com/qlutch/app/ApiConfig.kt")
        assertFalse(api.contains("BuildConfig.API_BASE_URL"))
    }

    private fun assertOrder(text: String, vararg needles: String) {
        var at = -1
        for (needle in needles) {
            val next = text.indexOf(needle)
            assertTrue("$needle missing or out of order", next > at)
            at = next
        }
    }

    private fun md5(bytes: ByteArray) = digest("MD5", bytes)

    private fun sha256(bytes: ByteArray) = digest("SHA-256", bytes)

    private fun digest(algorithm: String, bytes: ByteArray): String {
        val hash = MessageDigest.getInstance(algorithm).digest(bytes)
        return hash.joinToString("") { "%02x".format(it) }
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

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("missing $relative")
    }
}
