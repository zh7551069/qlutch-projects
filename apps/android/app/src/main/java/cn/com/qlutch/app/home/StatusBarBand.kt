package cn.com.qlutch.app.home

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity

/**
 * 首页列被父级 statusBarsPadding 推到状态栏下方。
 * 只把这一页的背景向上画进状态栏，不改变布局，页头和正文仍留在原位。
 */
@Composable
internal fun Modifier.drawStatusBarBand(color: Color): Modifier {
    val top = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    return drawBehind {
        if (top > 0f) {
            drawRect(
                color = color,
                topLeft = Offset(0f, -top),
                size = Size(size.width, top),
            )
        }
    }
}
