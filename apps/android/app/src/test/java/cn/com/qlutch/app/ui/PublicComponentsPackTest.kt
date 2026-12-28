package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Minimum pack checks from the component API, plus source fixtures for both clients. */
class PublicComponentsPackTest {
    @Test
    fun searchCapsuleHeightsClearAndDismiss() {
        val short = searchCapsuleMetrics(SearchCapsuleHeight.Size44)
        val tall = searchCapsuleMetrics(SearchCapsuleHeight.Size52)
        assertEquals(44f, short.height, 0f)
        assertEquals(22f, short.radius, 0f)
        assertEquals(52f, tall.height, 0f)
        assertEquals(26f, tall.radius, 0f)
        assertEquals(0xFF9298BC.toInt(), short.placeholderRgb)
        assertEquals(0xFF6E7B8E.toInt(), tall.placeholderRgb)
        assertEquals(0xFF20244A.toInt(), short.textRgb)
        assertEquals(short.textRgb, tall.textRgb)
        assertEquals(2, SearchCapsuleHeight.entries.size)
        assertFalse(searchCapsuleMountsClear(true, ""))
        assertTrue(searchCapsuleMountsClear(true, "数学"))
        assertFalse(searchCapsuleMountsClear(false, "数学"))
        assertFalse(searchCapsuleMountsDismiss(false, true))
        assertFalse(searchCapsuleMountsDismiss(true, false))
        assertTrue(searchCapsuleMountsDismiss(true, true))

        val android = source("PublicLibrary.kt")
        val capsule = android.substring(android.indexOf("fun SearchCapsule("), android.indexOf("internal enum class SectionTrailing"))
        assertTrue(capsule.contains("onClick = onClear"))
        assertTrue(capsule.contains("onDismiss?.invoke()"))
        assertFalse(capsule.contains("onChange(\"\")"))
        assertTrue(capsule.contains("SearchCapsuleHeight.Size44"))
        assertTrue(android.contains("SearchCapsuleHeight.Size52 ->"))
        assertFalse(capsule.contains("heightPx"))
        val ios = repo("apps/ios/Qlutch/UI/PublicLibrary.swift")
        assertTrue(ios.contains("func searchCapsuleMetrics"))
        assertTrue(ios.contains("func searchCapsuleMountsDismiss"))
        assertTrue(ios.contains("showClear && !text.isEmpty"))
        assertTrue(ios.contains("height: 44 * scale"))
        assertTrue(ios.contains("height: 52 * scale"))
        assertTrue(ios.contains("146 / 255, green: 152 / 255, blue: 188 / 255"))
        assertTrue(ios.contains("110 / 255, green: 123 / 255, blue: 142 / 255"))
        assertFalse(ios.contains("取消"))
    }

    @Test
    fun challengeModeClampsProgressAndUsesSecondaryCta() {
        assertFalse(challengeShowsProgress(ChallengeMode.Initiate, null))
        assertTrue(challengeShowsProgress(ChallengeMode.Online, null))
        assertTrue(challengeShowsProgress(ChallengeMode.Online, true))
        assertFalse(challengeShowsProgress(ChallengeMode.Initiate, false))
        var rejected = false
        try {
            challengeShowsProgress(ChallengeMode.Initiate, true)
        } catch (error: IllegalStateException) {
            rejected = error.message?.contains("mutually exclusive") == true
        }
        assertTrue(rejected)
        assertEquals(0f, challengeProgressFill(Float.NaN), 0f)
        assertEquals(0f, challengeProgressFill(-0.4f), 0f)
        assertEquals(1f, challengeProgressFill(3f), 0f)
        assertEquals(0.25f, challengeProgressFill(0.25f), 0f)

        val cards = source("PublicCards.kt")
        val challenge = cards.substring(cards.indexOf("fun ChallengeCard("), cards.indexOf("internal enum class PersonCardLayout"))
        assertTrue(challenge.contains("ActionButtonType.Secondary"))
        assertTrue(challenge.contains("ctaLabel: String = \"开打\""))
        assertTrue(challenge.contains("ChallengeMode.Initiate"))
        assertTrue(challenge.contains("bridgeCardShadow"))
        assertTrue(cards.contains("radius = d(15f)"))
        assertTrue(cards.contains("radius = d(3f)"))
        assertTrue(cards.contains("alpha = 0.06f"))
        assertTrue(cards.contains("alpha = 0.12f"))
        val ios = repo("apps/ios/Qlutch/UI/PublicCards.swift")
        assertTrue(ios.contains("func challengeShowsProgress"))
        assertTrue(ios.contains("func challengeProgressFill"))
        assertTrue(ios.contains("type: .Secondary"))
        assertTrue(ios.contains("radius: 7.5 * scale"))
        assertTrue(ios.contains("radius: 1.5 * scale"))
        assertTrue(ios.contains("enum ChallengeMode"))
    }

    @Test
    fun momentCardLocksTheFigmaSpec() {
        val cards = source("PublicCards.kt")
        val moment = cards.substring(cards.indexOf("internal fun MomentCard("), cards.indexOf("/** 互动行胶囊"))
        assertTrue(moment.contains("MomentCardKind.Upgrade"))
        assertTrue(moment.contains("MomentCardKind.Streak"))
        assertTrue(cards.contains("0xFFFFF0EB"))
        assertTrue(cards.contains("0xFFFFD8CC"))
        assertTrue(cards.contains("0xFFFF6B4A"))
        assertTrue(cards.contains("0xFF3B82F6"))
        assertTrue(cards.contains("0xFF60A5FA"))
        assertTrue(moment.contains("PublicRaster.HeartRed"))
        assertTrue(moment.contains("PublicIcon.Heart"))
        assertTrue(moment.contains("PublicIcon.AddReaction"))
        assertTrue(cards.contains("internal enum class MomentCardKind"))
        val sheetFile = source("PublicSheet.kt")
        assertTrue(sheetFile.contains("internal fun MomentReactionSheet("))
        assertFalse(cards.contains("PublicSheet("))
        val ios = repo("apps/ios/Qlutch/UI/PublicCards.swift")
        assertTrue(ios.contains("struct MomentCard"))
        assertTrue(ios.contains("MomentCardKind"))
        assertTrue(ios.contains("asset: .heartRed"))
        assertTrue(repo("apps/ios/Qlutch/UI/PublicSheet.swift").contains("struct MomentReactionSheet"))
        val library = source("PublicLibrary.kt")
        assertTrue(library.contains("HeartRed(\"heart-red.png\")"))
        assertTrue(library.contains("FaceSad(\"face-sad.png\")"))
        assertTrue(library.contains("FaceStarEyes(\"face-stareyes.png\")"))
        val phosphor = repo("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PhosphorRegular.kt")
        assertTrue(phosphor.contains("PhosphorIcon.Heart ->"))
        val iosPhosphor = repo("apps/ios/Qlutch/UI/PhosphorRegular.swift")
        assertTrue(iosPhosphor.contains("case .heart: return"))
        val live = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LiveHomePage.kt")
        assertTrue(live.contains("MomentCard("))
        assertTrue(live.contains("MomentReactionSheet("))
        // 我的首页动态记录与 Live 首页共用公共 MomentCard（不再私造 feed 卡）。
        val meHome = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt")
        assertTrue(meHome.contains("MomentCard("))
        assertFalse(meHome.contains("MeMomentFeed"))
        val iosMeHome = repo("apps/ios/Qlutch/Shell/MeHomePage.swift")
        assertTrue(iosMeHome.contains("MomentCard("))
        assertFalse(iosMeHome.contains("MeMomentFeed"))
        // 弹框必须挂在页面根部（全局固定底部）：Live 首页与我的首页都不再把 MomentReactionSheet 放进滚动列表。
        val liveRoot = live.substringBefore("private fun ChipRow")
        assertTrue(liveRoot.contains("MomentReactionSheet("))
        val feed = live.substring(live.indexOf("private fun FeedBlock"), live.length)
        assertFalse(feed.contains("MomentReactionSheet("))
        val meRoot = meHome.substringBefore("private fun CompositionScale")
        assertTrue(meRoot.contains("MomentReactionSheet("))
        val iosLive = repo("apps/ios/Qlutch/Shell/LiveHomePage.swift")
        val iosLiveBody = iosLive.substringBefore("private var chipRow")
        assertTrue(iosLiveBody.contains("MomentReactionSheet("))
        val iosFeed = iosLive.substring(iosLive.indexOf("private var feedBlock"), iosLive.length)
        assertFalse(iosFeed.contains("MomentReactionSheet("))
        // 阴影必须先于白底：dropShadow 叠在白底之上会把动态卡整张压成灰色（截图回归）。
        val shadowAt = moment.indexOf("bridgeCardShadow")
        val whiteAt = moment.indexOf("qlutchSurface(PublicTone.white)")
        assertTrue(shadowAt in 0 until whiteAt)
        // 添加表情图标：24 画布（弧 + 右上加号按 figma 容器框烘焙），不能退回 18 框或 0×0 画布。
        assertTrue(moment.contains("Box(Modifier.size(d(24f)))"))
        val lib = repo("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt")
        assertTrue(lib.contains("s * 1.456f / 24f"))
        assertTrue(lib.contains("phosphorOutline(MOMENT_ADD_FACE_D, s / 24f, s / 24f)"))
        val iosLib = repo("apps/ios/Qlutch/UI/PublicLibrary.swift")
        assertTrue(iosLib.contains("sx: s / 24, sy: s / 24"))
        val iosCards = repo("apps/ios/Qlutch/UI/PublicCards.swift")
        assertTrue(iosCards.contains("width: 24 * scale"))
    }

    @Test
    fun personCardLayoutsAndFreeCtaLabel() {
        assertEquals(280f, personCardWidth(PersonCardLayout.HorizontalCard), 0f)
        assertEquals(24f, 24f, 0f)
        assertEquals(358f, personCardWidth(PersonCardLayout.ListRow), 0f)
        assertEquals(72f, personCardRowHeight(PersonCardLayout.ListRow))
        assertEquals(null, personCardRowHeight(PersonCardLayout.HorizontalCard))
        assertEquals(56f, personCardAvatar(PersonCardLayout.HorizontalCard), 0f)
        assertEquals(52f, personCardAvatar(PersonCardLayout.ListRow), 0f)
        assertTrue(personCardDrawsClose(PersonCardLayout.HorizontalCard))
        assertFalse(personCardDrawsClose(PersonCardLayout.ListRow))
        val cards = source("PublicCards.kt")
        assertTrue(cards.contains("fun PersonCard("))
        assertTrue(cards.contains("ctaLabel: String,"))
        assertTrue(cards.contains("onClose: (() -> Unit)? = null"))
        assertTrue(cards.contains("PersonCloseMark"))
        assertFalse(cards.contains("enum class PersonCta"))
        val ios = repo("apps/ios/Qlutch/UI/PublicCards.swift")
        assertTrue(ios.contains("enum PersonCardLayout"))
        assertTrue(ios.contains("struct PersonCloseMark"))
        assertTrue(ios.contains("func personCardDrawsClose"))
        for (label in listOf("关注", "开打", "打招呼", "邀请")) {
            assertFalse(cards.contains("ctaLabel = \"$label\""))
        }
    }

    @Test
    fun friendsGreetingButtonReusesTheSharedWaveHandRaster() {
        // 组团学习好友列表「打招呼」按钮（设计稿 btn-hi）：wave-20 手势图 + 文字，手势图与挑战卡/通知页动作钮共用公共资产 PublicRaster.WaveHand。
        val friends = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/FriendsPage.kt")
        val chatRow = friends.substringAfter("private fun ChatRow(").substringBefore("private fun Hero(")
        assertTrue(chatRow.contains("PublicRasterImage(PublicRaster.WaveHand, Modifier.size(20.dp))"))
        assertTrue(chatRow.contains("打招呼"))
        assertTrue(chatRow.contains("padding(start = 10.dp, end = 14.dp)"))
        assertTrue(chatRow.contains("spacedBy(6.dp)"))
        val iosFriends = repo("apps/ios/Qlutch/Shell/FriendsPage.swift")
        val iosRow = iosFriends.substringAfter("private func chatRow(").substringBefore("private func hero(")
        assertTrue(iosRow.contains("PublicRasterImage(asset: .waveHand).frame(width: 20, height: 20)"))
        assertTrue(iosRow.contains("HStack(spacing: 6)"))
        val cards = source("PublicCards.kt")
        assertTrue(cards.contains("PublicRasterImage(PublicRaster.WaveHand, Modifier.size(d(24f)))"))
    }

    @Test
    fun resourceChipKeepsIconSlotBadgeAndStreakZeroSeparate() {
        assertEquals(ResourceChipKind.Streak, resourceChipResolvedKind(ResourceChipKind.Streak, "0"))
        assertEquals(ResourceChipKind.StreakZero, resourceChipResolvedKind(ResourceChipKind.StreakZero, "2"))
        assertFalse(resourceChipShowsBadge(false))
        assertTrue(resourceChipShowsBadge(true))
        assertEquals(
            listOf("Friends", "Coins", "Streak", "StreakZero", "Egg", "Live", "Score"),
            ResourceChipKind.entries.map { it.name },
        )
        val library = source("PublicLibrary.kt")
        assertTrue(library.contains("icon: (@Composable () -> Unit)? = null"))
        assertTrue(library.contains("ResourceChipKind.Egg"))
        val ios = repo("apps/ios/Qlutch/UI/PublicLibrary.swift")
        assertTrue(ios.contains("func resourceChipResolvedKind"))
        assertTrue(ios.contains("func resourceChipShowsBadge"))
        assertTrue(ios.contains("case Egg = \"彩蛋\""))
        val chrome = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt")
        assertTrue(chrome.contains("fun LiveChip"))
        assertTrue(chrome.contains("fun CooldownChip"))
        assertTrue(chrome.substring(chrome.indexOf("fun LiveChip"), chrome.indexOf("fun CooldownChip")).contains("ResourceChip("))
        assertTrue(chrome.substring(chrome.indexOf("fun CooldownChip"), chrome.indexOf("fun IconButton")).contains("ResourceChip("))
    }

    @Test
    fun groupedListTrailingDangerAndSectionStayApartFromTheDrawer() {
        assertEquals(20f, GroupedListSectionRadius, 0f)
        assertEquals(1f, GroupedListDangerWell.red, 0.01f)
        assertEquals(240f / 255f, GroupedListDangerWell.green, 0.01f)
        assertEquals(235f / 255f, GroupedListDangerWell.blue, 0.01f)
        for (trailing in GroupedListTrailing.entries) {
            assertEquals(trailing == GroupedListTrailing.Danger, groupedListWellColor(trailing) == GroupedListDangerWell)
        }
        assertTrue(groupedListShowsWell(GroupedListTrailing.Danger, false))
        assertFalse(groupedListShowsWell(GroupedListTrailing.ReadOnly, true))
        assertFalse(groupedListShowsWell(GroupedListTrailing.Chevron, false))
        assertTrue(groupedListShowsChevron(GroupedListTrailing.Chevron))
        assertTrue(groupedListShowsChevron(GroupedListTrailing.Value))
        assertTrue(groupedListShowsChevron(GroupedListTrailing.Danger))
        assertFalse(groupedListShowsChevron(GroupedListTrailing.Toggle))
        assertFalse(groupedListShowsChevron(GroupedListTrailing.ReadOnly))
        assertTrue(groupedListShowsValue(GroupedListTrailing.Value))
        assertTrue(groupedListShowsValue(GroupedListTrailing.ReadOnly))
        assertFalse(groupedListShowsValue(GroupedListTrailing.Chevron))
        val grouped = source("GroupedList.kt")
        assertTrue(grouped.contains("PublicTone.ink"))
        assertTrue(grouped.contains("RoundedCornerShape(d(GroupedListSectionRadius))"))
        assertFalse(grouped.contains("PublicListRow"))
        val ios = repo("apps/ios/Qlutch/UI/GroupedList.swift")
        assertTrue(ios.contains("enum GroupedListTrailing"))
        assertTrue(ios.contains("255 / 255, green: 240 / 255, blue: 235 / 255"))
        assertTrue(ios.contains("groupedListSectionRadius"))
        assertTrue(ios.contains("struct GroupedListSection"))
        assertTrue(ios.contains("struct GroupedListRow"))
        val drawer = source("PublicCards.kt")
        assertTrue(drawer.contains("fun PublicListRow("))
        assertFalse(drawer.contains("GroupedListRow"))
    }

    @Test
    fun callSitesFollowTheAcceptanceAndLeaveExclusionsAlone() {
        val friends = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/FriendsPage.kt")
        val iosFriends = repo("apps/ios/Qlutch/Shell/FriendsPage.swift")
        val search = friends.substring(friends.indexOf("private fun SearchBody"), friends.indexOf("private fun CreateSheet"))
        val iosSearch = iosFriends.substring(iosFriends.indexOf("private var searchBody"), iosFriends.indexOf("private var findBody"))
        assertFalse(search.contains("取消"))
        assertFalse(iosSearch.contains("取消"))
        assertTrue(search.contains("onDismiss = onClose"))
        assertTrue(iosSearch.contains("onDismiss:"))
        assertTrue(friends.contains("IconButton(\"⌕\", onSearch)"))
        assertTrue(iosFriends.contains("IconButton(mark: \"⌕\")"))
        val shareFlows = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShareFlows.kt")
        val find = shareFlows.substring(shareFlows.indexOf("internal fun FindFriendsPage"), shareFlows.indexOf("private fun SectionBar"))
        assertTrue(find.contains("SharePersonRow"))
        assertTrue(find.contains("\"邀请\""))
        val iosShareFlows = repo("apps/ios/Qlutch/Shell/ShareFlows.swift")
        val iosFind = iosShareFlows.substring(iosShareFlows.indexOf("struct FindFriendsPage"), iosShareFlows.indexOf("struct SharePackSheet"))
        assertTrue(iosFind.contains("SharePersonRow"))
        assertTrue(iosFind.contains("\"邀请\""))
        assertTrue(friends.contains("private fun ToggleLine"))

        val home = repo("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt")
        val iosHome = repo("apps/ios/Qlutch/Home/HomeScreen.swift")
        assertFalse(home.contains("private fun InviteCardView"))
        assertFalse(home.contains("private fun PkCardView"))
        assertFalse(iosHome.contains("private struct PkCardView"))
        assertFalse(iosHome.contains("mode: .Online"))

        val live = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LiveHomePage.kt")
        val iosLive = repo("apps/ios/Qlutch/Shell/LiveHomePage.swift")
        val online = live.substring(live.indexOf("private fun OnlineChallenge"), live.indexOf("private fun RecommendBlock"))
        assertTrue(online.contains("mode = ChallengeMode.Online"))
        assertTrue(online.contains("ctaLabel = LiveHomeRules.acceptInvite"))
        assertTrue(online.contains("ChallengeCard("))
        val recommend = live.substring(live.indexOf("private fun RecommendBlock"), live.indexOf("private fun BoardBlock"))
        assertFalse(recommend.contains("PersonCard"))
        assertTrue(recommend.contains("关注"))
        assertTrue(iosLive.contains("mode: .Online"))
        assertTrue(iosLive.contains("ctaLabel: LiveHomeRules.acceptInvite"))
        val iosRecommend = iosLive.substring(iosLive.indexOf("private var recommendBlock"), iosLive.indexOf("private var boardBlock"))
        assertFalse(iosRecommend.contains("PersonCard"))

        val me = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt")
        val iosMe = repo("apps/ios/Qlutch/Shell/MeHomePage.swift")
        val settings = me.substring(me.indexOf("private fun SettingsBody"), me.indexOf("private fun ContactBody"))
        assertTrue(settings.contains("MePlanCard"))
        assertTrue(settings.contains("MeSettingRow"))
        assertTrue(settings.contains("删除账号"))
        assertFalse(settings.contains("ReadOnly"))
        assertFalse(settings.contains("PublicListRow"))
        assertFalse(me.contains("fun SettingRow"))
        assertFalse(me.contains("fun ToggleRow"))
        assertTrue(iosMe.contains("MePlanCard"))
        assertTrue(iosMe.contains("MeSettingRow"))
        assertFalse(iosMe.contains("ReadOnly"))
        assertFalse(iosMe.contains("func setting("))
        assertFalse(iosMe.contains("func toggleRow"))
        assertTrue(home.contains("PublicListRow"))

        val homeV1 = repo("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt")
        val entry = homeV1.substring(homeV1.indexOf("private fun SearchEntry"), homeV1.indexOf("private fun FabButton"))
        assertFalse(entry.contains("SearchCapsule"))
        assertTrue(repo("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").contains("fun LanguageChip"))
        assertTrue(repo("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").contains("fun ImportChip"))
        assertTrue(repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt").contains("fun FilterChip"))
        val gradle = repo("apps/android/app/build.gradle.kts")
        assertTrue(gradle.contains("versionName = \"0.1.29\""))
        assertTrue(gradle.contains("versionCode = 129"))
    }

    private fun source(name: String): String = repo("apps/android/app/src/main/java/cn/com/qlutch/app/ui/$name")

    private fun repo(relative: String): String {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var remaining = 8
        while (remaining > 0) {
            remaining -= 1
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate.readText()
            dir = dir.parentFile ?: break
        }
        error("Missing $relative")
    }

    @Test
    fun meModuleReusesPublicComponentsInsteadOfPrivateClones() {
        val meV2 = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeV2.kt")
        val nav = meV2.substring(meV2.indexOf("internal fun MeNavBar("), meV2.indexOf("internal fun MeCard("))
        // 二级页顶栏（设置及所有子页）与通知页同一套通栏渐变顶栏 MeGradientTopBar：页面底色渐变 + 公共 CircleIconButton(.Default) 返回钮贴左 16。
        assertTrue(nav.contains("MeGradientTopBar(title, contentWidthDp, onBack, ShellTone.page)"))
        val topBar = meV2.substring(meV2.indexOf("internal fun MeGradientTopBar("), meV2.indexOf("/**\n * 通知页内部「通知消息行」组件"))
        assertTrue(topBar.contains("CircleIconButton("))
        assertTrue(topBar.contains("style = CircleIconStyle.Default"))
        assertTrue(topBar.contains("CircleIconMark(CircleIconKind.Back, Modifier.fillMaxSize())"))
        assertTrue(topBar.contains("Brush.verticalGradient(listOf(background, background.copy(alpha = 0f)))"))
        assertTrue(topBar.contains(".padding(horizontal = d(16f))"))
        assertFalse(topBar.contains("CircleIconStyle.Ghost"))
        assertFalse(topBar.contains("MeIconMark(MeIcon.NavBack"))
        assertFalse(topBar.contains("PageTopBar("))
        val primary = meV2.substring(meV2.indexOf("internal fun MePrimaryButton("), meV2.indexOf("internal fun MeSectionLabel("))
        assertTrue(primary.contains("ActionButton(") && primary.contains("ActionButtonType.Primary"))
        val ghost = meV2.substring(meV2.indexOf("internal fun MeGhostButton("), meV2.indexOf("internal fun MeCheckBadge("))
        assertTrue(ghost.contains("ActionButton(") && ghost.contains("ActionButtonType.Secondary"))
        val search = meV2.substring(meV2.indexOf("internal fun MeSearchField("), meV2.indexOf("internal fun MeGhostButton("))
        assertTrue(search.contains("SearchCapsule("))
        val ring = meV2.substring(meV2.indexOf("internal fun MeProgressRing("), meV2.indexOf("meV2BannerGradient"))
        assertTrue(ring.contains("ProgressRing(") && ring.contains("ProgressRingProgress.fraction"))
        val me = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt")
        assertTrue(me.contains("SectionHeader(title = \"好友（1）\""))
        assertTrue(me.contains("SectionHeader(title = \"你的学习组\", onAction = onPending, scale = scale, trailing = SectionTrailing.Plus)"))
        assertFalse(me.contains("private fun ZooFace("))
        assertFalse(me.contains("private fun zooRes("))
        assertFalse(me.contains("textColor = MeV2Tone.danger"))
        assertTrue(me.contains("MeGhostButton(\"移除教育信息\", contentWidthDp, widthPx = 326f)"))
        val iosV2 = repo("apps/ios/Qlutch/Shell/MeV2.swift")
        // iOS 二级页顶栏同样改走通栏渐变 MeGradientTopBar（页面底色渐变 + 公共 CircleIconButton(.Default) 返回钮贴左 16）。
        assertTrue(iosV2.contains("MeGradientTopBar(title: title, onBack: onBack, background: ShellTone.page)"))
        assertTrue(iosV2.contains("CircleIconButton(style: .Default, scale: 1, action: onBack) { CircleIconMark(kind: .Back) }"))
        val meType = repo("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeDynamicType.kt")
        assertTrue(meType.contains("PublicRasterImage(PublicRaster.Joystick, Modifier.size(px(MeDynamicSpec.friendPlayIconDp.toFloat())))"))
        assertFalse(meType.contains("ShellImage(MeDynamicSpec.gamepad"))
        val iosMeHome = repo("apps/ios/Qlutch/Shell/MeHomePage.swift")
        assertTrue(iosMeHome.contains("PublicRasterImage(asset: .joystick).frame(width: 18, height: 18)"))
        assertFalse(iosMeHome.contains("ShellAsset(name: MeDynamicArt.gamepad)"))
        assertTrue(iosV2.contains("ActionButton(type: .Primary, label: label"))
        assertTrue(iosV2.contains("ActionButton(type: .Secondary, label: label"))
        assertTrue(iosV2.contains("SearchCapsule("))
        assertTrue(iosV2.contains("ProgressRing("))
        val iosMe = repo("apps/ios/Qlutch/Shell/MeHomePage.swift")
        assertTrue(iosMe.contains("SectionHeader(title: \"好友（1）\""))
        assertTrue(iosMe.contains("SectionHeader(title: \"你的学习组\", trailing: .Plus, onAction: onPending)"))
        assertFalse(iosMe.contains("private func zooImage"))
        assertFalse(iosMe.contains("textColor: MeV2Tone.danger"))
        assertTrue(iosMe.contains("MeGhostButton(\"移除教育信息\", width: 326)"))
    }

}
