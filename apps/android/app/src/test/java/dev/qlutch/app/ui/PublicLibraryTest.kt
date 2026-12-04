package dev.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PublicLibraryTest {
    @Test
    fun scaleIsAppliedOnceAndCapsAt430() {
        assertEquals(1f, publicContentScale(390f), 0.0001f)
        assertEquals(360f / 390f, publicContentScale(360f), 0.0001f)
        assertEquals(430f / 390f, publicContentScale(800f), 0.0001f)
        assertEquals(publicContentScale(430f), publicContentScale(900f), 0.0001f)
    }

    @Test
    fun knowledgePackMetaCountsExamPoints() {
        assertEquals("7 考点", knowledgePackMeta(7))
        assertFalse(knowledgePackMeta(71).contains("张"))
    }

    @Test
    fun publicSourcesDoNotRescaleOrHardcodeManuscriptNames() {
        val library = source("PublicLibrary.kt")
        val cards = source("PublicCards.kt")
        val joined = library + cards
        assertFalse(joined.contains("tabDesignDp"))
        assertFalse(joined.contains("Modifier.scale"))
        assertFalse(joined.contains("scaleEffect"))
        assertFalse(joined.contains("林小夏"))
        assertFalse(joined.contains("星河大学"))
        assertFalse(joined.contains("开始学习"))
        assertTrue(cards.contains("ctaLabel: String = \"开打\""))
        assertTrue(library.contains("enum class ResourceChipKind"))
        assertTrue(library.contains("Friends"))
        assertTrue(library.contains("StreakZero"))
        assertTrue(cards.contains("KnowledgePackProgressReference"))
        assertFalse(cards.contains("drawArc"))
    }

    private fun source(name: String): String {
        val relative = "apps/android/app/src/main/java/dev/qlutch/app/ui/$name"
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate.readText()
            val module = File(dir, "src/main/java/dev/qlutch/app/ui/$name")
            if (module.exists()) return module.readText()
            dir = dir.parentFile ?: break
        }
        error("Missing $name")
    }
}
