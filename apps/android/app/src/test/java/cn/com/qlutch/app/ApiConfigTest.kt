package cn.com.qlutch.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ApiConfigTest {
    @Test
    fun sharedFileIsTheTestAndProductionRoots() {
        val text = repoFile("config/environments.json").readText()
        assertTrue(text.contains("\"defaultEnvironment\": \"test\""))
        assertTrue(text.contains("\"apiBaseUrl\": \"https://qlutch-test.strict-rabbit.com\""))
        assertTrue(text.contains("\"apiBaseUrl\": \"https://qlutch.strict-rabbit.com\""))
        assertTrue(text.contains("\"reserved\": {}"))
        val api = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ApiConfig.kt").readText()
        assertTrue(api.contains("environments.json"))
        assertFalse(api.contains("BuildConfig.API_BASE_URL"))
        assertFalse(api.contains("BuildConfig.QLUTCH_E1_API"))
        assertFalse(api.contains("47.93.180.37"))
        assertFalse(api.contains("127.0.0.1"))
        assertFalse(api.contains("10.0.2.2"))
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
