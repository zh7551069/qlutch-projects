package cn.com.qlutch.app.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 四个 tab 首页（首页 / Live / 知识包 / 我的）首屏加载骨架屏：
 * 公共 SkeletonBlock（扫光 + 减弱动态效果时静止）在各页首屏请求返回前占位，拿到首个结果后撤掉。
 */
class SkeletonScreenTest {
    @Test
    fun sharedSkeletonBlockShimmersAndRestsUnderReduceMotion() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicSkeleton.kt").readText()
        assertTrue(android.contains("internal object SkeletonTone"))
        assertTrue(android.contains("val base = Color(0xFFE6EAF2)"))
        assertTrue(android.contains("val highlight = Color(0xFFF5F7FB)"))
        assertTrue(android.contains("internal fun SkeletonBlock("))
        assertTrue(android.contains("ReduceMotion.isEnabled(context)"))
        assertTrue(android.contains("rememberInfiniteTransition(label = \"skeleton\")"))
        assertTrue(android.contains("tween(1300, easing = LinearEasing)"))
        assertTrue(android.contains("drawRect(SkeletonTone.base)"))
        assertTrue(android.contains("listOf(SkeletonTone.base, SkeletonTone.highlight, SkeletonTone.base)"))

        val ios = repoFile("apps/ios/Qlutch/UI/PublicSkeleton.swift").readText()
        assertTrue(ios.contains("enum SkeletonTone"))
        assertTrue(ios.contains("static let base = Color(red: 230 / 255, green: 234 / 255, blue: 242 / 255)"))
        assertTrue(ios.contains("static let highlight = Color(red: 245 / 255, green: 247 / 255, blue: 251 / 255)"))
        assertTrue(ios.contains("struct SkeletonBlock: View"))
        assertTrue(ios.contains("@Environment(\\.accessibilityReduceMotion) private var reduceMotion"))
        assertTrue(ios.contains("withAnimation(.linear(duration: 1.3).repeatForever(autoreverses: false)) { phase = 1 }"))
        assertTrue(ios.contains("shape.fill(SkeletonTone.base)"))
        assertTrue(ios.contains("colors: [SkeletonTone.base, SkeletonTone.highlight, SkeletonTone.base]"))
    }

    @Test
    fun homeShowsSkeletonUntilTheFirstHomeSnapshotArrives() {
        val screen = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        assertTrue(screen.contains("val cachedHome = remember(accessToken) { HomeV1Cache.peek(accessToken) }"))
        assertTrue(screen.contains("var initialLoading by remember { mutableStateOf(cachedHome == null) }"))
        assertTrue(screen.contains("HomeV1Cache.store(accessToken, next.presentation, next.packs)"))
        assertTrue(screen.contains("if (initialLoading) {\n            HomeV1Skeleton(scale, bottomInset)\n        }"))
        assertEquals(1, Regex("initialLoading = false").findAll(screen).count())
        val skeleton = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Skeleton.kt").readText()
        assertTrue(skeleton.contains("internal fun HomeV1Skeleton(scale: Float, bottomInset: Dp, modifier: Modifier = Modifier)"))
        assertTrue(skeleton.contains("SkeletonBlock("))
        assertTrue(skeleton.contains("HomeV1Spec.learnCapsuleWidth()"))
        assertTrue(skeleton.contains("HomeV1Spec.CHALLENGE_SLIDE_ROW_H"))

        val iosScreen = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(iosScreen.contains("@State private var initialLoading = true"))
        assertTrue(iosScreen.contains("if initialLoading {\n                HomeV1Skeleton(scale: scale, tabSafeBottom: tabSafeBottom)\n            }"))
        assertEquals(2, Regex("initialLoading = false").findAll(iosScreen).count())
        val iosSkeleton = repoFile("apps/ios/Qlutch/Home/HomeV1Skeleton.swift").readText()
        assertTrue(iosSkeleton.contains("struct HomeV1Skeleton: View"))
        assertTrue(iosSkeleton.contains("SkeletonBlock("))
        assertTrue(iosSkeleton.contains("HomeV1Spec.learnCapsuleWidth()"))
        assertTrue(iosSkeleton.contains("HomeV1Spec.challengeSlideRowH"))
    }

    @Test
    fun liveAndPackPagesCoverTheirFirstLoadWithSkeletons() {
        val live = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LiveHomePage.kt").readText()
        assertTrue(live.contains("val cachedAccount = remember(accessToken) { ShellCache.accountFor(accessToken) }"))
        assertTrue(live.contains("var loaded by remember { mutableStateOf(cachedAccount != null) }"))
        assertTrue(live.contains("loaded = true"))
        assertTrue(live.contains("if (!loaded) {\n            LiveHomeSkeleton(bottomInset)\n        }"))
        val pack = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt").readText()
        assertTrue(pack.contains("val cachedPacks = remember(accessToken) { ShellCache.packsFor(accessToken) }"))
        assertTrue(pack.contains("var initialLoading by remember(accessToken) { mutableStateOf(cachedPacks == null) }"))
        assertTrue(pack.contains("if (initialLoading) {\n                PackHomeSkeleton(mineTab = tab == PackTab.Mine)\n            } else if (tab == PackTab.Mine) {"))
        assertTrue(pack.contains("initialLoading = false"))
        val skeletons = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellSkeletons.kt").readText()
        assertTrue(skeletons.contains("internal fun LiveHomeSkeleton(bottomInset: Dp, modifier: Modifier = Modifier)"))
        assertTrue(skeletons.contains("internal fun PackHomeSkeleton(mineTab: Boolean, modifier: Modifier = Modifier)"))

        val iosLive = repoFile("apps/ios/Qlutch/Shell/LiveHomePage.swift").readText()
        assertTrue(iosLive.contains("@State private var loaded = false"))
        assertTrue(iosLive.contains("if !loaded {\n                LiveHomeSkeleton()\n            }"))
        val iosPack = repoFile("apps/ios/Qlutch/Shell/PackHomePage.swift").readText()
        assertTrue(iosPack.contains("@State private var initialLoading = true"))
        assertTrue(iosPack.contains("if initialLoading {\n                        PackHomeSkeleton(mineTab: tab == .mine)\n                    } else if tab == .mine {"))
        assertTrue(iosPack.contains("initialLoading = false"))
        val iosSkeletons = repoFile("apps/ios/Qlutch/Shell/ShellSkeletons.swift").readText()
        assertTrue(iosSkeletons.contains("struct LiveHomeSkeleton: View"))
        assertTrue(iosSkeletons.contains("struct PackHomeSkeleton: View"))
    }

    @Test
    fun mePageUsesHeaderTabAndTopBarSkeletonsUntilAccountArrives() {
        val me = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        assertTrue(me.contains("val cachedAccount = remember(accessToken) { ShellCache.accountFor(accessToken) }"))
        assertTrue(me.contains("var accountLoaded by remember { mutableStateOf(cachedAccount != null) }"))
        assertTrue(me.contains("accountLoaded = true"))
        assertEquals(2, Regex("loading = !accountLoaded,").findAll(me).count())
        assertTrue(me.contains("if (loading) {\n                MeHeaderSkeleton(contentWidth)\n            } else {"))
        assertTrue(me.contains("if (loading) {\n                MeTabSkeleton(contentWidth)\n            } else when (tab) {"))
        assertTrue(me.contains("SkeletonBlock(\n                            Modifier.width(px(132f)).height(px(30f)),"))
        val skeletons = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellSkeletons.kt").readText()
        assertTrue(skeletons.contains("internal fun MeHeaderSkeleton(contentWidthDp: Float, modifier: Modifier = Modifier)"))
        assertTrue(skeletons.contains("internal fun MeTabSkeleton(contentWidthDp: Float, modifier: Modifier = Modifier)"))

        val iosMe = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        assertTrue(iosMe.contains("@State private var accountLoaded = false"))
        assertTrue(iosMe.contains("accountLoaded = true"))
        assertTrue(iosMe.contains("if accountLoaded {\n                MeHeader("))
        assertTrue(iosMe.contains("} else {\n                MeHeaderSkeleton()\n            }"))
        assertTrue(iosMe.contains("if !accountLoaded {\n                MeTabSkeleton()\n            } else {"))
        assertTrue(iosMe.contains("SkeletonBlock(cornerRadius: 10).frame(width: 132, height: 30)"))
        val iosSkeletons = repoFile("apps/ios/Qlutch/Shell/ShellSkeletons.swift").readText()
        assertTrue(iosSkeletons.contains("struct MeHeaderSkeleton: View"))
        assertTrue(iosSkeletons.contains("struct MeTabSkeleton: View"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("missing $relative")
    }
}
