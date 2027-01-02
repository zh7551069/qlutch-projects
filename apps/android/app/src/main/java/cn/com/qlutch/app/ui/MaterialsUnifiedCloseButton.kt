package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

private const val MaterialsCloseXPath =
    "M11.0858 10.2898C11.138 10.3421 11.1795 10.4042 11.2078 10.4724C11.2361 10.5407 11.2506 10.6139 11.2506 10.6878C11.2506 10.7617 11.2361 10.8349 11.2078 10.9032C11.1795 10.9715 11.138 11.0335 11.0858 11.0858C11.0335 11.138 10.9715 11.1795 10.9032 11.2078C10.8349 11.2361 10.7617 11.2506 10.6878 11.2506C10.6139 11.2506 10.5407 11.2361 10.4724 11.2078C10.4042 11.1795 10.3421 11.138 10.2898 11.0858L5.62531 6.42055L0.960781 11.0858C0.855234 11.1913 0.71208 11.2506 0.562813 11.2506C0.413546 11.2506 0.270392 11.1913 0.164844 11.0858C0.0592961 10.9802 2.94241e-09 10.8371 0 10.6878C-2.94241e-09 10.5385 0.0592961 10.3954 0.164844 10.2898L4.83008 5.62531L0.164844 0.960781C0.0592961 0.855234 0 0.71208 0 0.562813C0 0.413546 0.0592961 0.270392 0.164844 0.164844C0.270392 0.0592961 0.413546 0 0.562813 0C0.71208 0 0.855234 0.0592961 0.960781 0.164844L5.62531 4.83008L10.2898 0.164844C10.3954 0.0592961 10.5385 -2.94241e-09 10.6878 0C10.8371 2.94241e-09 10.9802 0.0592961 11.0858 0.164844C11.1913 0.270392 11.2506 0.413546 11.2506 0.562813C11.2506 0.71208 11.1913 0.855234 11.0858 0.960781L6.42055 5.62531L11.0858 10.2898Z"

private val MaterialsCloseInk = Color(0xFF141828)
private val MaterialsCloseShadow = Color(0xFF1A1F2E)

/** 学习材料弹框统一关闭：42 白底圆、淡阴影、#141828 叉。供学习材料与 PublicSheet 学习材料入口共用。 */
@Composable
fun MaterialsUnifiedCloseButton(
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val path = remember { PathParser().parsePathString(MaterialsCloseXPath).toPath() }
    Box(
        modifier
            .size(designDp(42f, scale))
            .dropShadow(
                CircleShape,
                Shadow(
                    radius = designDp(8f, scale),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, designDp(2f, scale)),
                    color = MaterialsCloseShadow,
                    alpha = 0.08f,
                ),
            )
            .clip(CircleShape)
            .background(qlutchSurface(Color.White))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(designDp(18f, scale))) {
            val unit = size.minDimension / 12f
            val left = (size.minDimension - 12f * unit) / 2f
            val top = (size.minDimension - 12f * unit) / 2f
            translate(left = left, top = top) {
                scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero) {
                    drawPath(path, MaterialsCloseInk)
                }
            }
        }
    }
}
