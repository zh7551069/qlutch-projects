package cn.com.qlutch.app.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.PublicTone
import cn.com.qlutch.app.ui.drawPhosphor

/**
 * Home import marks. The slot is already the page scale, so these marks
 * fit the official Phosphor Regular viewBox into that slot and do not scale again.
 * File, photo, and more fill an 18 slot. plusSlot keeps the earlier 20 measure.
 * The home circle button uses CircleIconMark Plus; this phosphor plus stays for other callers.
 */
internal object HomeImportGlyph {
    const val quickSlot = 18f
    const val plusSlot = 20f
}

internal enum class HomeQuickIcon { File, Photo, More }

@Composable
internal fun HomeImportPlusMark(modifier: Modifier = Modifier, tint: Color = cn.com.qlutch.app.ui.qlutchInk(PublicTone.navy)) {
    Canvas(modifier) { drawPhosphor(PhosphorIcon.Plus, tint) }
}

@Composable
internal fun HomeQuickIconMark(kind: HomeQuickIcon, modifier: Modifier = Modifier, tint: Color = cn.com.qlutch.app.ui.qlutchInk(PublicTone.navy)) {
    val icon = when (kind) {
        HomeQuickIcon.File -> PhosphorIcon.TrayArrowUp
        HomeQuickIcon.Photo -> PhosphorIcon.Camera
        HomeQuickIcon.More -> PhosphorIcon.CaretDown
    }
    Canvas(modifier) { drawPhosphor(icon, tint) }
}
