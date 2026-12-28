package cn.com.qlutch.app.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 知识包卡片 ⋮ 弹框（附件 37f57737）：公共 KnowledgePack 内部持有，Phosphor 线性图标，三处场景同一套。 */
class PackMenuTest {
    @Test
    fun packMenuUsesPhosphorIconsMatchingTheAttachment() {
        assertEquals(listOf("编辑", "分享", "移动", "复制", "归档"), PackMenuAction.entries.map { it.label })
        assertEquals(PhosphorIcon.PencilSimple, packMenuPhosphor(PackMenuAction.Edit))
        assertEquals(PhosphorIcon.UploadSimple, packMenuPhosphor(PackMenuAction.Share))
        assertEquals(PhosphorIcon.ArrowsOutCardinal, packMenuPhosphor(PackMenuAction.Move))
        assertEquals(PhosphorIcon.Copy, packMenuPhosphor(PackMenuAction.Duplicate))
        assertEquals(PhosphorIcon.Archive, packMenuPhosphor(PackMenuAction.Archive))
        assertEquals("054d4c05a40abfcaddfa3348eadca7ef", PhosphorRegular.COPY_D_MD5)
        assertEquals("189fb85e0f9feef4cf64b04c55561087", PhosphorRegular.ARCHIVE_D_MD5)
        assertEquals("dc656231dc9b13cd3a1c4ec6ead734aa", PhosphorRegular.ARROWSOUTCARDINAL_D_MD5)
        for (action in PackMenuAction.entries) {
            assertTrue(action.name, PhosphorRegular.spec(packMenuPhosphor(action)).startsWith("M "))
        }
        val cards = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt").readText()
        // 弹框在公共 KnowledgePack 内部：卡片持有 menuOpen → Popup + PackActionMenu；24 盒官方 Phosphor（笔画 1.5）。
        val pack = cards.substring(cards.indexOf("internal fun KnowledgePack("), cards.indexOf("internal enum class PackMenuAction"))
        assertTrue(pack.contains("var menuOpen by remember { mutableStateOf(false) }"))
        assertTrue(pack.contains("onClick = { menuOpen = true }"))
        assertTrue(pack.contains("Popup("))
        assertTrue(pack.contains("PackMenuPositionProvider(gapX, gapY)"))
        assertTrue(pack.contains("PackActionMenu(scale = scale) { action ->"))
        assertTrue(pack.contains("onMenuAction(action)"))
        assertTrue(pack.contains("onMenuAction: (PackMenuAction) -> Unit = {}"))
        assertFalse(pack.contains("onMenu: () -> Unit"))
        val menu = cards.substring(cards.indexOf("internal fun PackActionMenu("), cards.indexOf("internal enum class ChallengeMode"))
        assertTrue(menu.contains(".width(d(210f))"))
        assertTrue(menu.contains(".height(d(44f))"))
        assertTrue(menu.contains("Color(0xFFEDEEF2)"))
        assertTrue(menu.contains("drawPhosphor(packMenuPhosphor(action), if (menuInk == PublicTone.ink) PublicTone.ink else menuInk)"))
        assertTrue(menu.contains("PublicTone.ink, PublicRegular"))
        // iOS 同构：PublicKnowledgePack 内部 @State menuOpen + 系统 popover 弹出 PublicPackActionMenu。
        val ios = repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText()
        assertTrue(ios.contains("enum PackMenuAction: CaseIterable {"))
        assertTrue(ios.contains("func packMenuPhosphor(_ action: PackMenuAction) -> PhosphorIcon"))
        assertTrue(ios.contains("struct PublicPackActionMenu: View"))
        assertTrue(ios.contains("@State private var menuOpen = false"))
        assertTrue(ios.contains("Button(action: { menuOpen = true })"))
        assertTrue(ios.contains(".popover("))
        assertTrue(ios.contains("PublicPackActionMenu(scale: scale) { action in"))
        assertTrue(ios.contains("onMenuAction: (PackMenuAction) -> Void = { _ in }"))
        val iosMenu = ios.substring(ios.indexOf("struct PublicPackActionMenu: View"), ios.indexOf("enum ChallengeMode"))
        assertTrue(iosMenu.contains(".frame(width: 210 * scale)"))
        assertTrue(iosMenu.contains(".frame(height: 44 * scale)"))
        assertTrue(iosMenu.contains(".frame(width: 24 * scale, height: 24 * scale)"))
        assertTrue(iosMenu.contains("phosphorFill(context, packMenuPhosphor(action), QlutchDarkTheme.ink(PublicTone.ink), size)"))
        val iosPh = repoFile("apps/ios/Qlutch/UI/PhosphorRegular.swift").readText()
        assertTrue(iosPh.contains("static let copyDMd5 = \"054d4c05a40abfcaddfa3348eadca7ef\""))
        assertTrue(iosPh.contains("case .arrowsOutCardinal: return"))
    }

    @Test
    fun knowledgePackContextsAllUseTheInternalMenuAction() {
        // 三处场景（知识包首页 / 首页我的卡组 / 我的—知识包）都只通过公共卡片的 onMenuAction 接选中项，不再自己搭菜单。
        val packHome = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt").readText()
        assertTrue(packHome.contains("onMenuAction = { action ->"))
        assertTrue(packHome.contains("PackMenuAction.Edit -> PackOverlay.Edit"))
        assertTrue(packHome.contains("PackMenuAction.Duplicate -> PackOverlay.Copy"))
        assertFalse(packHome.contains("ShellActionMenu(listOf(\"编辑\", \"分享\", \"移动\", \"复制\", \"归档\"))"))
        assertFalse(packHome.contains("PackOverlay.Menu"))
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val mineCard = home.substring(home.indexOf("private fun MineCard("), home.indexOf("private fun LiveEntry"))
        assertTrue(mineCard.contains("onMenuAction = onMenuAction"))
        assertTrue(home.contains("onMenuAction = { flash(PACK_MENU_NOTE) }"))
        val me = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        val packs = me.substringAfter("private fun PacksTab").substringBefore("private fun SchoolTab")
        assertTrue(packs.contains("onMenuAction = { onPending() }"))
        val iosPack = repoFile("apps/ios/Qlutch/Shell/PackHomePage.swift").readText()
        assertTrue(iosPack.contains("onMenuAction: { action in"))
        assertTrue(iosPack.contains("case .duplicate: open(.copyPack)"))
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(iosHome.contains("onMenuAction: { _ in raise(HomeV1Copy.packMenu) }"))
        val iosMe = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        assertTrue(iosMe.contains("onMenuAction: { _ in pending() }"))
    }

    @Test
    fun packMenuAnchorsBelowTheDotsAndClampsToTheWindow() {
        val provider = PackMenuPositionProvider(gapX = 10, gapY = 16)
        // 弹框右缘 = ⋮ 盒右缘 − gapX；顶缘 = ⋮ 盒底 + gapY。
        assertEquals(
            IntOffset(1031 - 10 - 210, 128 + 16),
            provider.calculatePosition(IntRect(1000, 100, 1031, 128), IntSize(1080, 2400), LayoutDirection.Ltr, IntSize(210, 220)),
        )
        // 靠近窗口底部：夹回窗口内（留 gapY 边距）。
        assertEquals(
            IntOffset(511, 2400 - 220 - 16),
            provider.calculatePosition(IntRect(700, 2300, 731, 2328), IntSize(1080, 2400), LayoutDirection.Ltr, IntSize(210, 220)),
        )
        // 窗口过窄/靠右：左缘不小于边距。
        assertEquals(
            IntOffset(16, 144),
            provider.calculatePosition(IntRect(100, 100, 131, 128), IntSize(200, 400), LayoutDirection.Ltr, IntSize(210, 220)),
        )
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
