package dev.qlutch.app.shell

import java.awt.Font
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MeDynamicTypeTest {
    @Test
    fun dynamicFrameUsesFullNotoAtTheDesignMeasures() {
        assertEquals(390, MeDynamicSpec.designWidthDp)
        assertEquals(358, MeDynamicSpec.inviteWidthAt390Dp)
        assertEquals(322, MeDynamicSpec.inviteButtonWidthAt390Dp)
        assertEquals(28, MeDynamicSpec.nickFontSp)
        assertEquals(36, MeDynamicSpec.nickLineSp)
        assertEquals(-0.03f, MeDynamicSpec.nickTrackingEm)
        assertEquals(80, MeDynamicSpec.avatarDp)
        assertEquals(114, MeDynamicSpec.findWidthDp)
        assertEquals(44, MeDynamicSpec.findHeightDp)
        assertEquals(22, MeDynamicSpec.findRadiusDp)
        assertEquals(44, MeDynamicSpec.roundButtonDp)
        assertEquals(175, MeDynamicSpec.inviteHeightDp)
        assertEquals(22, MeDynamicSpec.inviteRadiusDp)
        assertEquals(44, MeDynamicSpec.inviteButtonHeightDp)
        assertEquals(36, MeDynamicSpec.numberFontSp)
        assertEquals(40, MeDynamicSpec.numberLineSp)
        assertEquals(-0.03f, MeDynamicSpec.numberTrackingEm)
        assertEquals(16, MeDynamicSpec.tabFontSp)
        assertEquals(22, MeDynamicSpec.tabLineSp)
        assertEquals(12, MeDynamicSpec.cardTopGapDp)
        assertEquals(18, MeDynamicSpec.profileTailDp)
        assertEquals(4, MeDynamicSpec.tabInsetDp)
        assertEquals(8.67f, MeDynamicSpec.friendCardGapDp)
        assertEquals(168, MeDynamicSpec.friendCardWidthDp)
        assertEquals(139, MeDynamicSpec.friendCardHeightDp)
        assertEquals(358, MeDynamicSpec.dockIslandWidthDp)
        assertEquals(68, MeDynamicSpec.dockIslandHeightDp)
        assertEquals(700, MeDynamicSpec.boldWeight)
        assertEquals(700, FontWeightBold)

        val page = source("src/main/java/dev/qlutch/app/shell/MeHomePage.kt")
        val type = source("src/main/java/dev/qlutch/app/shell/MeDynamicType.kt")
        val header = slice(page, "Header")
        val tabs = slice(page, "Tabs")
        val activity = slice(page, "ActivityTab")
        val data = slice(page, "DataTab")
        val packs = slice(page, "PacksTab")
        val school = slice(page, "SchoolTab")
        val settings = slice(page, "SettingsBody")
        assertTrue(header.contains("MeDynamicType.nick"))
        assertTrue(header.contains("requiredSize(MeDynamicSpec.avatarDp.dp)"))
        assertTrue(header.contains("MeDynamicSpec.avatarDp"))
        assertTrue(header.contains("requiredSize"))
        assertTrue(header.contains("MeFindFriendsButton"))
        assertTrue(header.contains("MeDynamicSpec.roundButtonDp"))
        assertFalse(header.contains("shellBold"))
        assertFalse(header.contains("22.sp"))
        assertFalse(header.contains("72.dp"))
        assertFalse(header.contains("ShellPrimaryButton"))
        assertTrue(tabs.contains("MeDynamicType.tabOn"))
        assertTrue(tabs.contains("MeDynamicType.tabOff"))
        assertFalse(tabs.contains("15.sp"))
        assertFalse(tabs.contains("shellBold"))
        assertTrue(activity.contains("MeDynamicSpec.profileTailDp"))
        assertTrue(activity.contains("MeInviteCard"))
        assertTrue(activity.contains("MeFriendCard"))
        assertTrue(activity.contains("好友（1）"))
        assertTrue(activity.contains("查看全部"))
        assertTrue(activity.contains("排行榜"))
        assertFalse(activity.contains("ShellPrimaryButton"))
        assertFalse(activity.contains("ShellTone.mint"))
        assertFalse(activity.contains("shellBold"))
        assertTrue(data.contains("老兵"))
        assertTrue(data.contains("shellBold"))
        assertTrue(packs.contains("shellBold"))
        assertTrue(school.contains("还没有学校"))
        assertTrue(settings.contains("字号"))
        assertTrue(settings.contains("ShellPrimaryButton"))
        assertFalse(page.contains("BOARD_WIDTH"))
        assertFalse(page.contains("382f"))
        assertFalse(page.contains("375"))
        assertFalse(type.contains("ExtraBold"))
        assertFalse(type.contains("noto_sans_sc_extrabold"))
        assertFalse(type.contains("shellBold"))
        assertTrue(type.contains("FontVariation.weight"))
        assertTrue(type.contains("FontWeight.Bold"))
        assertTrue(type.contains("FontWeight.SemiBold"))
        assertTrue(type.contains("FontWeight.Medium"))
        assertTrue(type.contains("FontWeight.Normal"))
        assertTrue(type.contains("FontSynthesis.None"))
        assertTrue(type.contains("includeFontPadding = false"))
        assertTrue(type.contains("R.font.me_noto_sans_sc"))
        assertTrue(type.contains("R.font.me_noto_sans_italic"))
        assertTrue(type.contains("0.45f to MeDynamicTone.inviteMid"))
        assertTrue(type.contains("Math.toRadians(135.0)"))
        assertTrue(type.contains("R.drawable.me_mcp_coin"))
        assertTrue(type.contains("R.drawable.me_mcp_friend"))
        assertTrue(type.contains("R.drawable.me_mcp_gamepad"))
        assertTrue(type.contains("R.drawable.me_icon_fab_plus"))
        assertFalse(type.contains("39c2e44e"))
        assertFalse(type.contains("TransformOrigin(0f, 0f)"))
        assertFalse(page.contains("林小夏"))
        assertFalse(page.contains("星河中学"))
        assertTrue(page.contains("if (tab == MeTab.Activity) MeActivityFab(pending) else PageFab(pending)"))
        assertTrue(type.contains("requiredSize(width = MeDynamicSpec.friendCardWidthDp.dp, height = MeDynamicSpec.friendCardHeightDp.dp)"))
        val footer = source("src/main/java/dev/qlutch/app/MainActivity.kt")
        val island = footer.substringAfter("private fun BoxScope.TabFooter")
        assertTrue(island.contains("requiredWidth(TabIconLayout.barWidth.dp)"))
        assertTrue(island.contains("requiredSize(width = TabIconLayout.barWidth.dp, height = TabIconLayout.slotHeight.dp)"))
        assertFalse(island.contains("fillMaxWidth"))
        assertEquals(358f, dev.qlutch.app.home.TabIconLayout.barWidth)
        assertEquals(68f, dev.qlutch.app.home.TabIconLayout.slotHeight)

        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.0\""))
        assertTrue(gradle.contains("versionCode = 100"))
        val api = source("src/main/java/dev/qlutch/app/ApiConfig.kt")
        assertTrue(api.contains("BuildConfig.API_BASE_URL"))
    }

    @Test
    fun missingAvatarStaysOnOneZooFaceAndANamedAvatarWins() {
        assertEquals("panda", MeHomeRules.knownAvatarSlug("熊猫"))
        assertEquals("panda", MeHomeRules.knownAvatarSlug(" 熊猫 "))
        assertEquals("panda", MeHomeRules.knownAvatarSlug("panda"))
        assertEquals("lion", MeHomeRules.knownAvatarSlug("狮子"))
        assertEquals("flamingo", MeHomeRules.knownAvatarSlug("火烈鸟"))
        assertEquals(null, MeHomeRules.knownAvatarSlug("dragon"))
        assertEquals(null, MeHomeRules.knownAvatarSlug("小松鼠"))
        assertEquals(null, MeHomeRules.knownAvatarSlug("小鸡"))
        assertEquals(null, MeHomeRules.knownAvatarSlug(null))
        val named = MeHomeRules.profile("曾辉", listOf(StepFill("avatar", "completed", "熊猫")))
        assertEquals("panda", named.avatarSlug)
        assertEquals("panda", MeHomeRules.displayedAvatar(named.avatarSlug, "acct-other", "lion"))
        val none = MeHomeRules.profile("曾辉", emptyList())
        assertEquals(null, none.avatarSlug)
        assertEquals("", MeHomeRules.headerSchoolLine())
        assertEquals("", MeHomeRules.headerFollowLine())
        val first = MeHomeRules.displayedAvatar(none.avatarSlug, "acct-1", null)
        val again = MeHomeRules.displayedAvatar(null, "acct-1", "lion")
        assertEquals(first, again)
        assertTrue(first in MeHomeRules.avatarSlugs)
        assertEquals(MeHomeRules.stableAvatarIndex("acct-1"), MeHomeRules.stableAvatarIndex("acct-1"))
        assertEquals("panda", MeHomeRules.displayedAvatar("panda", "acct-1", "lion"))
        assertEquals("tiger", MeHomeRules.displayedAvatar(null, "", "tiger"))
        val pending = MeHomeRules.profile("", listOf(StepFill("avatar", "pending", "lion")))
        assertEquals(null, pending.avatarSlug)
        assertTrue(MeHomeRules.displayedAvatar(pending.avatarSlug, "acct-1", null) in MeHomeRules.avatarSlugs)
    }

    @Test
    fun fullFontsCoverTheSpotCheckAndKeepTheWelcomeSubset() {
        val fontDir = moduleFile("src/main/res/font")
        val sc = File(fontDir, "me_noto_sans_sc.ttf")
        val italic = File(fontDir, "me_noto_sans_italic.ttf")
        assertEquals(
            "a3041811a78c361b1de50f953c805e0244951c21c5bd412f7232ef0d899af0da",
            sha256(sc.readBytes()),
        )
        assertEquals(
            "58e6e0ebd1931b29a365aa2d3e2ee9a9e831a3af7cf3ad1462d4e72154f0b291",
            sha256(italic.readBytes()),
        )
        val scFace = Font.createFont(Font.TRUETYPE_FONT, sc)
        assertTrue(scFace.numGlyphs > 20000)
        val spot = "曾辉动态邀请好友打开排行榜"
        for (ch in spot) assertTrue("$ch missing from Noto Sans SC", scFace.canDisplay(ch))
        val scAxis = axis(sc, "wght")
        assertTrue(scAxis.min <= 400f)
        assertTrue(scAxis.max >= 700f)
        val italicFace = Font.createFont(Font.TRUETYPE_FONT, italic)
        for (ch in "1,000") assertTrue(italicFace.canDisplay(ch))
        assertFalse(italicFace.canDisplay('曾'))
        val italicWeight = axis(italic, "wght")
        val italicWidth = axis(italic, "wdth")
        assertTrue(italicWeight.min <= 400f && italicWeight.max >= 700f)
        assertTrue(italicWidth.min <= 100f && italicWidth.max >= 100f)
        assertEquals(
            "02164502387d433048804340d3b5bfd4ec8e99d4b4faa50d7e6968cb8bdcf7e2",
            sha256(File(fontDir, "noto_sans_sc_regular.ttf").readBytes()),
        )
        val iosSubset = repoFile("apps/ios/Qlutch/Resources/fonts/noto_sans_sc_regular.ttf")
        assertEquals(
            sha256(File(fontDir, "noto_sans_sc_regular.ttf").readBytes()),
            sha256(iosSubset.readBytes()),
        )
    }

    @Test
    fun mcpReferencePackKeepsLocalAssetsAndDropsFigmaUrls() {
        val root = repoFile("design/figma-mcp/me-home-dynamic-20261203")
        assertTrue(root.isDirectory)
        val jsx = File(root, "mcp-reference-01-动态-默认.jsx").readText()
        assertTrue(jsx.contains("const assetPathPrefix = \"./assets\";"))
        assertTrue(jsx.contains("开打"))
        assertFalse(jsx.contains("figma.com"))
        assertFalse(jsx.contains("https://"))
        val note = File(root, "说明.md").readText()
        assertTrue(note.contains("431:5"))
        assertFalse(note.contains("figma.com"))
        assertFalse(note.contains("http"))
        assertTrue(File(root, "assets/86ad6.png").isFile)
        assertTrue(File(root, "figma-screenshot-431-5-390x844.png").isFile)
    }

    @Test
    fun bridgeExportIsTheAttachedOfficialPackage() {
        val html = repoFile("design/bridge-export/me-home-dynamic/index.html").readBytes()
        val css = repoFile("design/bridge-export/me-home-dynamic/styles.css").readBytes()
        assertEquals(1323702, html.size)
        assertEquals(34437, css.size)
        assertEquals("6d70e997b72edfd1cd020e6bb602d7120a74e657e581e712f448544cac153c21", sha256(html))
        assertEquals("e4ad7c13f1a20d54adace190f3f6686c1cde34001e71f5c3d494b7edae8e5a49", sha256(css))
        assertTrue(repoFile("design/bridge-export/me-home-dynamic/images").isDirectory)
        assertTrue(repoFile("design/bridge-export/me-home-dynamic/svgs").isDirectory)
    }

    private fun slice(text: String, name: String): String {
        val start = text.indexOf("private fun $name(")
        assertTrue("$name missing", start >= 0)
        val next = text.indexOf("\nprivate fun ", start + 1)
        return text.substring(start, if (next < 0) text.length else next)
    }

    private data class Axis(val min: Float, val default: Float, val max: Float)

    private fun axis(file: File, tag: String): Axis {
        val bytes = file.readBytes()
        val tables = u16(bytes, 4)
        var offset = -1
        var cursor = 12
        repeat(tables) {
            val name = String(bytes, cursor, 4, Charsets.US_ASCII)
            val at = u32(bytes, cursor + 8)
            if (name == "fvar") offset = at
            cursor += 16
        }
        assertTrue("missing fvar", offset >= 0)
        val count = u16(bytes, offset + 8)
        val size = u16(bytes, offset + 10)
        var at = offset + u16(bytes, offset + 4)
        repeat(count) {
            val name = String(bytes, at, 4, Charsets.US_ASCII)
            if (name == tag) {
                return Axis(fixed(bytes, at + 4), fixed(bytes, at + 8), fixed(bytes, at + 12))
            }
            at += size
        }
        error("missing axis $tag")
    }

    private fun fixed(bytes: ByteArray, at: Int): Float = u32(bytes, at) / 65536f

    private fun u16(bytes: ByteArray, at: Int): Int =
        ((bytes[at].toInt() and 0xff) shl 8) or (bytes[at + 1].toInt() and 0xff)

    private fun u32(bytes: ByteArray, at: Int): Int =
        ((bytes[at].toInt() and 0xff) shl 24) or
            ((bytes[at + 1].toInt() and 0xff) shl 16) or
            ((bytes[at + 2].toInt() and 0xff) shl 8) or
            (bytes[at + 3].toInt() and 0xff)

    private fun sha256(bytes: ByteArray): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
        return hash.joinToString("") { "%02x".format(it) }
    }

    private fun source(relative: String): String = moduleFile(relative).readText()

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

    companion object {
        private const val FontWeightBold = 700
    }
}
