package cn.com.qlutch.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.home.tabScale
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.PublicRasterImage

/**
 * 知识包首页「我的知识包」空状态。稿面按 390 宽量：圆底 156、插画 148、
 * 圆底到标题 26、标题到副文案 12。调用方先用 [tabScale] 换成当前屏宽比例。
 */
internal object PackHomeEmptySpec {
    const val TITLE = "还没有知识包"
    const val SUBTITLE = "创建第一个知识包开始学习"
    const val CIRCLE = 156f
    const val ART = 148f
    const val TITLE_SIZE = 20f
    const val SUBTITLE_SIZE = 14f
    const val CIRCLE_TO_TITLE = 26f
    const val TITLE_TO_SUBTITLE = 12f
    val circle = Color(0xFFE9ECF6)
    val subtitle = Color(0xFF646A8C)
}

internal object PackHomeEmptyRules {
    fun visible(
        initialLoading: Boolean,
        mineReady: Boolean,
        mineCount: Int,
        mineTab: Boolean,
    ): Boolean = mineTab && !initialLoading && mineReady && mineCount == 0

    fun designPx(designPx: Float, contentWidthDp: Float): Float = designPx * tabScale(contentWidthDp)
}

@Composable
internal fun PackMineEmptyState(
    scale: Float,
    minHeight: Dp,
    modifier: Modifier = Modifier,
) {
    fun d(px: Float) = (px * scale).dp
    Box(
        modifier.fillMaxWidth().height(minHeight),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Box(
                Modifier.size(d(PackHomeEmptySpec.CIRCLE)).clip(CircleShape).background(PackHomeEmptySpec.circle),
                contentAlignment = Alignment.Center,
            ) {
                PublicRasterImage(PublicRaster.EmptyPack, Modifier.size(d(PackHomeEmptySpec.ART)))
            }
            Spacer(Modifier.height(d(PackHomeEmptySpec.CIRCLE_TO_TITLE)))
            Text(
                PackHomeEmptySpec.TITLE,
                color = ShellTone.ink,
                fontFamily = shellBold,
                fontSize = (PackHomeEmptySpec.TITLE_SIZE * scale).sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(d(PackHomeEmptySpec.TITLE_TO_SUBTITLE)))
            Text(
                PackHomeEmptySpec.SUBTITLE,
                color = PackHomeEmptySpec.subtitle,
                fontFamily = shellRegular,
                fontSize = (PackHomeEmptySpec.SUBTITLE_SIZE * scale).sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
