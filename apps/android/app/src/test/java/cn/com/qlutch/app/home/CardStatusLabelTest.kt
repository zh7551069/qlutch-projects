package cn.com.qlutch.app.home

import androidx.compose.ui.graphics.Color
import cn.com.qlutch.app.ui.PhosphorIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardStatusLabelTest {
    @Test
    fun statusTableMatchesDesignerPreview() {
        assertEquals(CardStatusStyle("新题", PhosphorIcon.Plant, Color(0xFF00BFA6)), cardStatusStyle(CardStatus.New))
        assertEquals(CardStatusStyle("学习中", PhosphorIcon.GraduationCap, Color(0xFF6C5CE7)), cardStatusStyle(CardStatus.Learning))
        assertEquals(CardStatusStyle("已掌握", PhosphorIcon.Trophy, Color(0xFF279B52)), cardStatusStyle(CardStatus.Mastered))
        assertEquals(CardStatusStyle("重做", PhosphorIcon.ArrowsCounterClockwise, Color(0xFFFF6B4A)), cardStatusStyle(CardStatus.Retry))
        assertEquals(CardStatusStyle("已遗忘", PhosphorIcon.ClockCounterClockwise, Color(0xFF737783)), cardStatusStyle(CardStatus.Forgotten))
        assertEquals(5, CardStatus.entries.size)
        assertEquals(5, CardStatus.entries.map { cardStatusStyle(it).color }.toSet().size)
    }

    @Test
    fun existingBadgeMappingOnlyNewAndRetry() {
        assertEquals(CardStatus.New, cardStatusForExistingBadge("新题"))
        assertEquals(CardStatus.Retry, cardStatusForExistingBadge("重做"))
        assertNull(cardStatusForExistingBadge("翻看"))
        assertNull(cardStatusForExistingBadge("阅题"))
    }
}

