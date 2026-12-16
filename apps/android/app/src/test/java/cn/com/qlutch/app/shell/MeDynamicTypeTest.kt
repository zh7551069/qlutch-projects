package cn.com.qlutch.app.shell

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
        // 原始 APP 实测（2026-12-16 对比报告）：头像 0.2476W×390=96.6pt；圆钮 0.1032W=40.2pt。
        assertEquals(96.6f, MeDynamicSpec.avatarDp, 0.01f)
        assertEquals(114, MeDynamicSpec.findWidthDp)
        assertEquals(44, MeDynamicSpec.findHeightDp)
        assertEquals(22, MeDynamicSpec.findRadiusDp)
        assertEquals(40.2f, MeDynamicSpec.roundButtonDp, 0.01f)
        assertEquals(8.4f, MeDynamicSpec.actionGapDp, 0.01f)
        assertEquals(13.5f, MeDynamicSpec.avatarTopGapDp, 0.01f)
        assertEquals(10f, MeDynamicSpec.avatarDotDp, 0.01f)
        assertEquals(26f, MeDynamicSpec.tabLabelGapDp, 0.01f)
        assertEquals(175, MeDynamicSpec.inviteHeightDp)
        assertEquals(22, MeDynamicSpec.inviteRadiusDp)
        assertEquals(44, MeDynamicSpec.inviteButtonHeightDp)
        assertEquals(36, MeDynamicSpec.numberFontSp)
        assertEquals(40, MeDynamicSpec.numberLineSp)
        assertEquals(-0.03f, MeDynamicSpec.numberTrackingEm)
        assertEquals(16, MeDynamicSpec.tabFontSp)
        assertEquals(22, MeDynamicSpec.tabLineSp)
        assertEquals(12, MeDynamicSpec.cardTopGapDp)
        assertEquals(14, MeDynamicSpec.inviteButtonBottomDp)
        assertEquals(18, MeDynamicSpec.profileTrailDp)
        assertEquals(430f, MeDynamicSpec.scaleCapDp, 0f)
        assertEquals(8.67f, MeDynamicSpec.friendCardGapDp, 0.001f)
        assertEquals(168, MeDynamicSpec.friendCardWidthDp)
        assertEquals(139, MeDynamicSpec.friendCardHeightDp)
        assertEquals(13, MeDynamicSpec.friendCardPadBottomDp)
        assertEquals(358, MeDynamicSpec.dockIslandWidthDp)
        assertEquals(54.4f, MeDynamicSpec.dockIslandHeightDp, 0.001f)
        assertEquals(27.2f, MeDynamicSpec.dockIslandRadiusDp, 0.001f)
        assertEquals(700, MeDynamicSpec.boldWeight)
        assertEquals(700, FontWeightBold)

        val page = source("src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt")
        val type = source("src/main/java/cn/com/qlutch/app/shell/MeDynamicType.kt")
        val header = slice(page, "Header")
        val rootTopBar = slice(page, "MeRootTopBar")
        val circleIcon = slice(page, "MeCircleIcon")
        val findFriends = sliceFun(type, "MeFindFriendsButton")
        val tabs = slice(page, "Tabs")
        val activity = slice(page, "ActivityTab")
        val data = slice(page, "DataTab")
        val packs = slice(page, "PacksTab")
        val school = slice(page, "SchoolTab")
        val settings = slice(page, "SettingsBody")
        // 昵称与顶栏三圆钮已挪到固定顶栏 MeRootTopBar（滚动遮挡时昵称 ↔ 小头像+昵称 交叉淡入淡出）；Header 只剩头像行与按钮行。
        assertTrue(rootTopBar.contains("MeDynamicType.nick"))
        assertTrue(header.contains("requiredSize(px(MeDynamicSpec.avatarDp.toFloat()))"))
        assertTrue(header.contains("MeDynamicSpec.avatarDp"))
        assertTrue(header.contains("meDesignDp"))
        assertTrue(header.contains("requiredSize"))
        assertTrue(header.contains("MeFindFriendsButton"))
        assertTrue(header.contains("CircleIconKind.Edit"))
        assertTrue(header.contains("CircleIconKind.Share"))
        assertTrue(rootTopBar.contains("CircleIconKind.Search"))
        assertTrue(rootTopBar.contains("CircleIconKind.Bell"))
        assertTrue(rootTopBar.contains("CircleIconKind.Settings"))
        assertFalse(header.contains("MeRoundIconButton"))
        // 圆形线性图标全局一致：编辑/分享与顶栏三圆钮同为 Ø40 默认（不再传 40.2 覆盖）。
        assertFalse(header.contains("roundButtonDp"))
        assertFalse(rootTopBar.contains("diameter ="))
        assertTrue(header.contains("if (school.isNotEmpty())"))
        assertTrue(header.contains("if (follow.isNotEmpty())"))
        assertFalse(header.contains("林小夏"))
        assertFalse(header.contains("星河中学"))
        assertFalse(header.contains("shellBold"))
        assertFalse(header.contains("22.sp"))
        assertFalse(header.contains("72.dp"))
        assertFalse(header.contains("ShellPrimaryButton"))
        assertTrue(tabs.contains("MeDynamicType.tabOn"))
        assertTrue(tabs.contains("MeDynamicType.tabOff"))
        assertFalse(tabs.contains("15.sp"))
        assertFalse(tabs.contains("shellBold"))
        // 01 稿动态 tab：好友 → 排行榜 → 可能认识的人 → 学校里的知识包 → 你的学习组 → 邀请 → 动态记录。
        assertTrue(activity.contains("MeInviteCard"))
        assertTrue(activity.contains("MeFriendCard"))
        assertTrue(activity.contains("MeRankCard"))
        assertTrue(activity.contains("MePersonCard"))
        assertTrue(activity.contains("MeMiniPackCard"))
        assertTrue(activity.contains("MeGroupRow"))
        assertTrue(activity.contains("MomentCard("))
        assertTrue(activity.contains("MomentCardKind"))
        assertTrue(activity.contains("MeHomeRules.moments"))
        assertTrue(activity.contains("profileTrailDp"))
        assertTrue(activity.contains("cardTopGapDp"))
        assertTrue(activity.contains("好友（1）"))
        assertTrue(activity.contains("SectionHeader("))
        assertTrue(activity.contains("SectionTrailing.ViewAll"))
        assertTrue(activity.contains("SectionTrailing.Plus"))
        assertTrue(activity.contains("SectionTrailing.None"))
        assertTrue(activity.contains("排行榜"))
        assertTrue(activity.contains("可能认识的人"))
        assertTrue(activity.contains("学校里的知识包"))
        assertTrue(activity.contains("你的学习组"))
        assertTrue(activity.contains("动态记录"))
        assertFalse(activity.contains("MeMomentFeed"))
        assertFalse(activity.contains("MomentReactionSheet"))
        assertTrue(activity.contains("开打") || type.contains("开打"))
        assertFalse(activity.contains("ShellPrimaryButton"))
        assertFalse(activity.contains("ShellTone.mint"))
        assertFalse(activity.contains("shellBold"))
        // 02 稿数据 tab：等级金币卡 + 新芽联赛 + 萌宠图鉴。
        assertTrue(data.contains("老兵"))
        assertTrue(data.contains("新芽联赛"))
        assertTrue(data.contains("萌宠图鉴"))
        assertTrue(data.contains("ShieldBlue"))
        assertTrue(data.contains("Sprout"))
        assertTrue(data.contains("PetEgg"))
        assertTrue(data.contains("PetDolphin"))
        assertTrue(data.contains("PetDeer"))
        assertTrue(data.contains("MeProgressRing"))
        assertFalse(data.contains("shellBold"))
        // 02 数据-完整滚动（specs/31 尾部）：热门收藏 3 卡 + 徽章 3 卡（112×146 r18），不能只做首屏。
        assertTrue(data.contains("热门收藏"))
        assertTrue(data.contains("徽章"))
        assertTrue(data.contains("MeHomeRules.favorites"))
        assertTrue(data.contains("MeHomeRules.badges"))
        assertTrue(data.contains("MeDataCell"))
        assertTrue(page.contains("PublicRaster.FavDragon"))
        assertTrue(page.contains("PublicRaster.BadgeCrown"))
        assertEquals("2 天", MeHomeRules.badges.first().detail)
        assertEquals(3, MeHomeRules.favorites.size)
        assertEquals(3, MeHomeRules.badges.size)
        // 05 学校-有数据-完整滚动（specs/31 尾部）：热门包共 10 张（首屏 4 + 追加 6）。
        for (hot in listOf("代数入门", "世界地理", "化学基础", "中国历史", "阅读进阶", "生物实验")) {
            assertTrue(hot, page.contains(hot))
        }
        assertEquals(10, Regex("MeHotPack\\(\"").findAll(page).count())
        val library = source("src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt")
        for (asset in listOf("fav-dragon.png", "fav-dolphin.png", "fav-chick.png", "badge-flame.png", "badge-cap.png", "badge-crown.png")) {
            assertTrue(asset, library.contains(asset))
        }
        val iosMeData = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        assertTrue(iosMeData.contains("ForEach(MeHomeRules.favorites, id: \\.name)"))
        assertTrue(iosMeData.contains("MeHomeRules.badges[i]"))
        assertTrue(iosMeData.contains("MeDataCell(asset: meFavRaster(fav.name)"))
        assertTrue(iosMeData.contains("MeDataCell(asset: meBadgeRaster(badge.name)"))
        val iosLib = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        for (asset in listOf("fav-dragon", "fav-dolphin", "fav-chick", "badge-flame", "badge-cap", "badge-crown")) {
            assertTrue(asset, iosLib.contains(asset))
        }
        // 03 稿知识包 tab：知识包卡片统一复用知识包首页的公共组件 KnowledgePack(ListRow, Mine)。
        assertTrue(packs.contains("demoPacks"))
        assertTrue(packs.contains("KnowledgePack("))
        assertTrue(packs.contains("PackLayout.ListRow"))
        assertTrue(packs.contains("PackOwner.Mine"))
        assertFalse(packs.contains("shellBold"))
        assertFalse(packs.contains("MeProgressRing"))
        assertFalse(packs.contains("MeDots"))
        // 04 稿学校 tab 空态。
        assertTrue(school.contains("还没有学校"))
        assertTrue(school.contains("EmptySpiral"))
        // 15 稿设置主列表：方案卡 + MeV2 设置行。
        assertTrue(settings.contains("MePlanCard"))
        assertTrue(settings.contains("MeSettingRow"))
        assertTrue(settings.contains("删除账号"))
        assertTrue(settings.contains("退出登录"))
        assertFalse(settings.contains("shellBold"))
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
        assertTrue(type.contains("fun meDesignDp"))
        assertFalse(type.contains("Modifier.scale"))
        assertFalse(type.contains("LocalDensity"))
        assertTrue(type.contains("MeDynamicSpec.friendCardWidthDp.toFloat()"))
        assertTrue(type.contains("MeDynamicSpec.friendCardHeightDp.toFloat()"))
        assertTrue(type.contains("inviteButtonBottomDp"))
        // 二级页内容是一列：MePageWidth 必须用 Column 承载，放进 Box 会让所有子项在顶部重叠（截图回归）。
        val pageWidth = slice(page, "MePageWidth")
        assertTrue(pageWidth.contains("Column("))
        assertFalse(pageWidth.contains("Box(Modifier.width(columnWidth)"))
        // 图标注册表：每段 path 已按 figma 容器框烘焙；Phosphor 补齐项必须是有尺寸的 Spec（曾因 0×0 被跳过而空白）。
        val icons = source("src/main/java/cn/com/qlutch/app/shell/MeIcons.kt")
        assertTrue(icons.contains("internal class MeIconSpec(val w: Float, val h: Float, val parts: List<MeIconPart>)"))
        assertTrue(icons.contains("MeIcon.Trash to MeIconSpec(18f, 18f"))
        assertTrue(icons.contains("MeIcon.Vibrate to MeIconSpec(18f, 18f"))
        assertFalse(icons.contains("MeIconSpec(0f"))
        assertTrue(icons.contains("MeIcon.Chevron to MeIconSpec(16f, 16f"))
        assertTrue(icons.contains("MeIcon.AppleLogo to MeIconSpec(16f, 16f, listOf(\n        MeIconPart(true, null"))
        val meV2 = source("src/main/java/cn/com/qlutch/app/shell/MeV2.kt")
        assertTrue(meV2.contains("val sx = size.width / spec.w"))
        assertTrue(meV2.contains("val spec = meIconSpecs[icon] ?: return"))
        // 弹层打开时隐藏底部 Tab，避免 dock 盖在弹层（添加表情）上。
        assertTrue(page.contains("sheet != MeSheet.None || reactionSheetFor >= 0"))
        // 二级页页头：所有 navTitle 页共用一个固定渐变顶栏（overlay 在滚动内容之上，返回钮贴左 16）；MeNavBar 只渲染一次，各 body 内不得再画。
        assertTrue(page.contains("else MeNavBar(navTitle, width, navBack)"))
        assertEquals(1, Regex("MeNavBar\\(").findAll(page).count())
        // 02/03/05 标准版头部：编辑/分享圆钮 44×44，顶栏三圆钮 40×40，查找好友 114×44。
        assertEquals(40, MeDynamicSpec.iconButtonDp)
        assertEquals(18, MeDynamicSpec.iconGlyphDp)
        assertTrue(circleIcon.contains("CircleIconButton("))
        assertTrue(circleIcon.contains("diameter = diameter"))
        assertTrue(circleIcon.contains("diameter: Float = MeDynamicSpec.iconButtonDp.toFloat()"))
        assertFalse(header.contains("diameter ="))
        assertTrue(header.contains("MeCircleIcon(CircleIconKind.Edit, \"编辑\", contentWidthDp, onEdit)"))
        assertTrue(header.contains("MeCircleIcon(CircleIconKind.Share, \"分享\", contentWidthDp, onPending)"))
        assertTrue(rootTopBar.contains("MeCircleIcon(CircleIconKind.Search, \"查找\", contentWidthDp, onSearch)"))
        assertTrue(rootTopBar.contains("MeCircleIcon(CircleIconKind.Bell, \"通知\", contentWidthDp, onNotice)"))
        assertTrue(rootTopBar.contains("MeCircleIcon(CircleIconKind.Settings, \"设置\", contentWidthDp, onSettings)"))
        assertFalse(rootTopBar.contains("CircleIconKind.Search, \"查找\", contentWidthDp, onPending, diameter"))
        assertFalse(rootTopBar.contains("CircleIconKind.Bell, \"通知\", contentWidthDp, onNotice, diameter"))
        assertFalse(rootTopBar.contains("CircleIconKind.Settings, \"设置\", contentWidthDp, onSettings, diameter"))
        assertTrue(findFriends.contains("height = px(MeDynamicSpec.findHeightDp.toFloat())"))
        assertTrue(findFriends.contains("width = px(MeDynamicSpec.findWidthDp.toFloat())"))
        assertTrue(findFriends.contains("RoundedCornerShape(px(MeDynamicSpec.findRadiusDp.toFloat()))"))
        val iosMe = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        // 原始 APP 为准（2026-12-16 结构对比）：页签左聚拢无下划线；知识包色条 16.1/⋮环上下堆叠；数据页横幅 100.9、横滚卡 128.4、徽章两列大卡 174.9；学校空态浅色圆底 96.6。
        assertTrue(tabs.contains("tabLabelGapDp"))
        assertFalse(tabs.contains("tabUnderline"))
        assertFalse(tabs.contains("weight(1f).fillMaxHeight()"))
        // 知识包 tab 卡片改走公共 KnowledgePack：只保留列表间距 13.9 与公共 scale；色条/⋮/进度环由公共组件负责。
        assertTrue(packs.contains("spacedBy(px(13.9f))"))
        assertTrue(packs.contains("publicContentScale(contentWidthDp)"))
        assertTrue(data.contains("height(px(100.9f))"))
        assertTrue(data.contains("128.4f"))
        assertTrue(data.contains("174.9f"))
        assertTrue(school.contains("0xFFF1F4F9"))
        assertTrue(school.contains("96.6f"))
        assertTrue(iosMe.contains("width: 96.6, height: 96.6"))
        assertTrue(iosMe.contains("frame(height: 100.9)"))
        // 我的—知识包（iOS）同样改走公共 PublicKnowledgePack(ListRow, Mine)，不再私有绘制色条卡。
        assertTrue(iosMe.contains("PublicKnowledgePack("))
        assertTrue(iosMe.contains("progressPercent: progress["))
        assertTrue(iosMe.contains("width: 174.9, height: 152.9"))
        assertTrue(iosMe.contains("MeNavBar(title: navTitle, onBack: navBack)"))
        assertEquals(1, Regex("MeNavBar\\(").findAll(iosMe).count())
        val card = sliceFun(type, "MeInviteCard")
        assertTrue(card.contains("padding(bottom = px(MeDynamicSpec.inviteButtonBottomDp.toFloat()))"))
        assertTrue(card.contains(".weight(1f)"))
        assertFalse(card.contains("19.dp"))
        assertTrue(type.contains("开打"))
        assertFalse(page.contains("Modifier.scale"))
        val footer = source("src/main/java/cn/com/qlutch/app/MainActivity.kt")
        val island = footer.substringAfter("private fun BoxScope.TabFooter")
        assertTrue(island.contains("padding(bottom = bottomInset)"))
        assertTrue(island.contains("height(px(TabBarSpec.frameHeight))"))
        assertTrue(island.contains("width(px(TabBarSpec.frameWidth))"))
        assertTrue(island.contains("TabBarSpec.markBottomInset()"))
        assertFalse(island.contains("Modifier.scale"))
        assertEquals(358f, cn.com.qlutch.app.home.TabBarSpec.islandWidth, 0.01f)
        assertEquals(54.4f, cn.com.qlutch.app.home.TabBarSpec.islandHeight, 0.01f)

        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.29\""))
        assertTrue(gradle.contains("versionCode = 129"))
        val api = source("src/main/java/cn/com/qlutch/app/ApiConfig.kt")
        assertFalse(api.contains("BuildConfig.API_BASE_URL"))
    }

    @Test
    fun designPixelConvertsOnceAndInviteGapScalesWithContentWidth() {
        assertEquals(1f, meDesignDp(1f, 390f), 0.0001f)
        assertEquals(14f, meDesignDp(MeDynamicSpec.inviteButtonBottomDp.toFloat(), 390f), 0.0001f)
        assertEquals(96.6f, meDesignDp(MeDynamicSpec.avatarDp.toFloat(), 390f), 0.0001f)
        assertEquals(175f, meDesignDp(MeDynamicSpec.inviteHeightDp.toFloat(), 390f), 0.0001f)
        val narrow = 360f
        assertEquals(80f * narrow / 390f, meDesignDp(80f, narrow), 0.0001f)
        assertEquals(80f / 390f, meDesignDp(80f, narrow) / narrow, 0.0001f)
        val wide = 420f
        val inviteGap = meDesignDp(MeDynamicSpec.inviteButtonBottomDp.toFloat(), wide)
        assertEquals(14f * wide / 390f, inviteGap, 0.0001f)
        assertEquals(14f / 390f, inviteGap / wide, 0.0001f)
        assertEquals(390f, meDesignDp(390f, 390f), 0.0001f)
        assertEquals(420f, meDesignDp(390f, wide), 0.0001f)
        assertEquals(430f, meDesignDp(390f, 430f), 0.0001f)
        assertEquals(430f, meDesignDp(390f, 800f), 0.0001f)
        assertEquals(14f * 430f / 390f, meDesignDp(14f, 800f), 0.0001f)
        assertEquals(meDesignDp(14f, 800f), meDesignDp(14f, 430f), 0.0001f)
        val capped = meDesignDp(390f, 800f)
        assertEquals(80f / 390f, meDesignDp(80f, capped) / capped, 0.0001f)
        assertEquals(14f, meDesignDp(14f, 0f), 0.0001f)
        assertEquals(14f, meDesignDp(14f, -20f), 0.0001f)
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
        assertEquals("0 位关注者 · 0 个正在关注", MeHomeRules.headerFollowLine())
        assertEquals("星河中学 · 十年级（15-16 岁）", MeHomeRules.headerSchoolLine("星河中学", "十年级（15-16 岁）", "16"))
        assertEquals("星河中学 · 16 岁", MeHomeRules.headerSchoolLine("星河中学", "", "16"))
        assertEquals("星河中学", MeHomeRules.headerSchoolLine("星河中学", "", ""))
        assertEquals("", MeHomeRules.headerSchoolLine("", "十年级（15-16 岁）", "16"))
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

    private fun slice(text: String, name: String): String = sliceFun(text, name)

    private fun sliceFun(text: String, name: String): String {
        val privateStart = text.indexOf("private fun $name(")
        val anyStart = text.indexOf("fun $name(")
        val start = if (privateStart >= 0) privateStart else anyStart
        assertTrue("$name missing", start >= 0)
        val internalNext = text.indexOf("\ninternal fun ", start + 1)
        val privateNext = text.indexOf("\nprivate fun ", start + 1)
        val next = listOf(internalNext, privateNext).filter { it >= 0 }.minOrNull() ?: -1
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
