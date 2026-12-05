package dev.qlutch.app.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.qlutch.app.ui.PhosphorIcon
import dev.qlutch.app.ui.PublicTone
import dev.qlutch.app.ui.drawPhosphor

/**
 * Home import marks. The slot is already the page scale, so these marks
 * fit the official Phosphor Regular viewBox into that slot and do not scale again.
 * Plus stays in the accepted 20 slot. File, photo, and more stay in the 18 slot.
 */
internal object HomeImportGlyph {
    const val quickSlot = 18f
    const val plusSlot = 20f
}

internal enum class HomeQuickIcon { File, Photo, More }

@Composable
internal fun HomeImportPlusMark(modifier: Modifier = Modifier, tint: Color = PublicTone.navy) {
    Canvas(modifier) { drawPhosphor(PhosphorIcon.Plus, tint) }
}

@Composable
internal fun HomeQuickIconMark(kind: HomeQuickIcon, modifier: Modifier = Modifier, tint: Color = PublicTone.navy) {
    val icon = when (kind) {
        HomeQuickIcon.File -> PhosphorIcon.TrayArrowUp
        HomeQuickIcon.Photo -> PhosphorIcon.Camera
        HomeQuickIcon.More -> PhosphorIcon.CaretDown
    }
    Canvas(modifier) { drawPhosphor(icon, tint) }
}
