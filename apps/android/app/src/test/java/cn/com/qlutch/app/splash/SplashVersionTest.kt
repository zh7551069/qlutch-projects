package cn.com.qlutch.app.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SplashVersionTest {
    @Test
    fun labelIsShortVersionSpaceAndParenthesizedBuild() {
        assertEquals("0.1.0 (100)", splashVersionLabel("0.1.0", 100))
        assertEquals("0.0.0 (11)", splashVersionLabel("0.0.0", 11))
        assertTrue(splashVersionLabel("1.2.3", 4).matches(Regex("""\d+\.\d+\.\d+ \(\d+\)""")))
        assertTrue(splashVersionLabel("0.1.0", 100).matches(Regex("""\d+\.\d+\.\d+ \(\d+\)""")))
    }

    @Test
    fun suffixedVersionNameShowsOnlyTheShortSegment() {
        assertEquals("0.1.0 (100)", splashVersionLabel("0.1.0-http-ip-11", 100))
        assertEquals("0.0.0 (8)", splashVersionLabel("0.0.0-http-ip-11", 8))
        assertEquals("1.2.3 (100)", splashVersionLabel("v1.2.3+sha", 100))
        val suffixed = splashVersionLabel("0.1.0-http-ip-11", 100)
        assertFalse(suffixed.contains("http-ip"))
        assertFalse(suffixed.contains("sha"))
        assertFalse(suffixed.contains("v1"))
        assertTrue(suffixed.matches(Regex("""\d+\.\d+\.\d+ \(\d+\)""")))
    }

    @Test
    fun shippedClientVersionsAreZeroOneZeroBuildOneHundred() {
        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.29\""))
        assertTrue(gradle.contains("versionCode = 129"))
        assertFalse(gradle.contains("versionName = \"0.0.0\""))
        assertFalse(gradle.contains("http-ip"))

        val pbx = repoFile("apps/ios/Qlutch.xcodeproj/project.pbxproj").readText()
        assertEquals(3, pbx.split("MARKETING_VERSION = 0.1.0;").size - 1)
        assertEquals(3, pbx.split("CURRENT_PROJECT_VERSION = 100;").size - 1)
        assertFalse(pbx.contains("MARKETING_VERSION = 0.0.0;"))
        assertFalse(pbx.contains("CURRENT_PROJECT_VERSION = 1;"))

        for (name in listOf("apps/ios/Info.plist", "apps/ios/Info-E1.plist")) {
            val plist = repoFile(name).readText()
            assertTrue(plist.contains("<key>CFBundleShortVersionString</key>"))
            assertTrue(plist.contains("<string>0.1.0</string>"))
            assertTrue(plist.contains("<key>CFBundleVersion</key>"))
            assertTrue(plist.contains("<string>100</string>"))
            assertFalse(plist.contains("http-ip"))
        }

        val harmony = repoFile("apps/harmony/AppScope/app.json5").readText()
        assertTrue(harmony.contains("\"versionName\": \"0.1.0\""))
        assertTrue(harmony.contains("\"versionCode\": 100"))
        assertFalse(harmony.contains("http-ip"))

        val changelog = repoFile("CHANGELOG.md").readText()
        assertTrue(changelog.contains("## [0.1.0] - 2026-11-29"))
        assertTrue(changelog.contains("启动页 slogan 下方展示版本号，格式为 `0.1.0 (构建号)`"))

        val strings = repoFile("apps/android/app/src/main/res/values/strings.xml").readText()
        assertTrue(strings.contains("<string name=\"splash_slogan\">让记知识，更轻松有趣</string>"))
        val ios = repoFile("apps/ios/Qlutch/Splash/SplashView.swift").readText()
        assertTrue(ios.contains("Text(\"让记知识，变得轻松有趣\")"))
        assertTrue(ios.contains("SplashVersion.installedLabel()"))
        assertTrue(ios.contains("qlutchFont(\"NotoSansSC-Regular\", 12)"))
        val iosVersion = repoFile("apps/ios/Qlutch/Splash/SplashVersion.swift").readText()
        assertTrue(iosVersion.contains("CFBundleShortVersionString"))
        assertTrue(iosVersion.contains("CFBundleVersion"))
        assertTrue(iosVersion.contains("\\(shortVersion(versionName)) (\\(code))"))
        val harmonySplash = repoFile("apps/harmony/entry/src/main/ets/splash/SplashView.ets").readText()
        assertTrue(harmonySplash.contains("Text('让记知识，变得轻松有趣')"))
        assertTrue(harmonySplash.contains("this.versionLabel"))
        assertTrue(harmonySplash.contains(".fontSize(12)"))
        val harmonyVersion = repoFile("apps/harmony/entry/src/main/ets/splash/SplashVersion.ets").readText()
        assertTrue(harmonyVersion.contains("\${splashShortVersion(versionName)} (\${versionCode})"))
        assertTrue(harmonyVersion.contains("info.versionName"))
        assertTrue(harmonyVersion.contains("info.versionCode"))
    }

    @Test
    fun versionLineStaysSmallerThanTheSloganAndInsideTheFrame() {
        val slogan = sloganDrawPlacement(
            720f,
            1280f,
            measuredTextWidth = { fontSize -> fontSize * SplashLayout.SLOGAN_ADVANCE_EMS },
            inkInsetPx = { 12.35f },
        )
        val lineScale = 1.448f
        val version = versionDrawPlacement(
            slogan,
            sloganLineHeightPx = slogan.fontSizePx * lineScale,
            frameHeight = 1280f,
            measuredLineHeight = { fontSize -> fontSize * lineScale },
        )
        assertTrue(version.fontSizePx < slogan.fontSizePx)
        assertEquals(slogan.fontSizePx * VERSION_SIZE_OVER_SLOGAN, version.fontSizePx, 0.05f)
        assertTrue(version.viewTop > slogan.viewTop + slogan.fontSizePx)
        assertEquals(slogan.slotLeft, version.slotLeft, 0.001f)
        assertEquals(slogan.slotWidth, version.slotWidth, 0.001f)
        assertTrue(version.viewTop + version.fontSizePx * lineScale < 1280f)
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
}
