package cn.com.qlutch.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cn.com.qlutch.app.ui.SkeletonBlock

private val homeSkeletonPageLight = Color(0xFFF2F5F7)
private val homeSkeletonPage: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else homeSkeletonPageLight

/**
 * 首页首屏数据（/v1/home 等）返回前的骨架屏：按首页实际模块与几何占位，
 * 避免先闪一下「接口不可用」的空态（Live/搜索入口）再跳成完整首页。
 */
@Composable
internal fun HomeV1Skeleton(scale: Float, bottomInset: Dp, modifier: Modifier = Modifier) {
    val d = { px: Float -> (px * scale).dp }
    Box(modifier.fillMaxSize().background(homeSkeletonPage)) {
        Box(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                Modifier
                    .width(d(HomeV1Spec.WIDTH))
                    .heightIn(min = d(HomeV1Spec.FAB_TOP_IN_CONTENT + HomeV1Spec.FAB_SIZE + 17f + 81.6f) + bottomInset),
            ) {
                Column(Modifier.width(d(HomeV1Spec.WIDTH)), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(d(75f)))
                    Spacer(Modifier.height(d(9f)))
                    // 主视觉（旧版 StudyFloat 槽位 358×201.4）
                    SkeletonBlock(
                        Modifier.width(d(HomeRules.STUDY_SLOT_WIDTH)).height(d(HomeRules.STUDY_SLOT_WIDTH * HomeRules.CANVAS_HEIGHT / HomeRules.CANVAS_WIDTH)),
                        cornerRadius = 24f * scale,
                    )
                    Spacer(Modifier.height(d(19.2f)))
                    // 学习输入行：圆钮 40 + 胶囊
                    Row(
                        Modifier.fillMaxWidth().height(d(77f)).padding(horizontal = d(HomeV1Spec.PAD)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(HomeV1Spec.LEARN_GAP)),
                    ) {
                        SkeletonBlock(Modifier.size(d(HomeV1Spec.LEARN_CIRCLE)), shape = CircleShape)
                        SkeletonBlock(Modifier.width(d(HomeV1Spec.learnCapsuleWidth())).height(d(48f)), cornerRadius = 24f * scale)
                    }
                    // 快捷导入：文件 / 照片 / 更多 三枚胶囊
                    Row(
                        Modifier.fillMaxWidth().height(d(66f)).padding(horizontal = d(HomeV1Spec.PAD)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(HomeV1Spec.LEARN_GAP)),
                    ) {
                        repeat(3) {
                            SkeletonBlock(
                                Modifier.width(d(HomeV1Spec.quickWidth())).height(d(HomeV1Spec.QUICK_HEIGHT)),
                                cornerRadius = HomeV1Spec.QUICK_HEIGHT / 2f * scale,
                            )
                        }
                    }
                    // 接着学：标题 + 横滑卡
                    Spacer(Modifier.height(d(22f)))
                    HomeSkeletonSectionTitle(scale)
                    Spacer(Modifier.height(d(13f)))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = d(HomeV1Spec.PAD)),
                        horizontalArrangement = Arrangement.spacedBy(d(HomeV1Spec.CONTINUE_GAP)),
                    ) {
                        repeat(2) {
                            SkeletonBlock(
                                Modifier.width(d(HomeV1Spec.CONTINUE_CARD_W)).height(d(HomeV1Spec.CONTINUE_ROW_H)),
                                cornerRadius = 20f * scale,
                            )
                        }
                    }
                    // 好友挑战：标题 + 两张 292×161 卡
                    Spacer(Modifier.height(d(20f)))
                    HomeSkeletonSectionTitle(scale)
                    Spacer(Modifier.height(d(HomeV1Spec.CHALLENGE_SLIDE_TOP_GAP)))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = d(HomeV1Spec.PAD)),
                        horizontalArrangement = Arrangement.spacedBy(d(HomeV1Spec.CHALLENGE_SLIDE_GAP)),
                    ) {
                        repeat(2) {
                            SkeletonBlock(
                                Modifier.width(d(HomeV1Spec.CHALLENGE_W)).height(d(HomeV1Spec.CHALLENGE_SLIDE_ROW_H)),
                                cornerRadius = 24f * scale,
                            )
                        }
                    }
                    // 学校排行榜：标题 + 学校卡
                    Spacer(Modifier.height(d(HomeV1Spec.CHALLENGE_SLIDE_BOTTOM_GAP)))
                    HomeSkeletonSectionTitle(scale, trailing = false)
                    Spacer(Modifier.height(d(22f)))
                    SkeletonBlock(
                        Modifier.width(d(HomeV1Spec.WIDTH - HomeV1Spec.PAD * 2f)).height(d(90.1f)),
                        cornerRadius = 16f * scale,
                    )
                    // 热门卡组：标题 + 横滑卡
                    Spacer(Modifier.height(d(34f)))
                    HomeSkeletonSectionTitle(scale)
                    Spacer(Modifier.height(d(18f)))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = d(HomeV1Spec.PAD)),
                        horizontalArrangement = Arrangement.spacedBy(d(HomeV1Spec.HOT_GAP)),
                    ) {
                        repeat(2) {
                            SkeletonBlock(
                                Modifier.width(d(HomeV1Spec.HOT_CARD_W)).height(d(HomeV1Spec.HOT_CARD_H)),
                                cornerRadius = 16f * scale,
                            )
                        }
                    }
                    Spacer(Modifier.height(d(17f + 81.6f) + bottomInset))
                }
            }
        }
        // 顶部资源芯片栏（固定悬浮）：菜单圆钮 + 三枚资源芯片。
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .width(d(HomeV1Spec.WIDTH))
                .height(d(75f))
                .padding(start = d(HomeV1Spec.PAD), end = d(HomeV1Spec.PAD), top = d(7.9f)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            SkeletonBlock(Modifier.size(d(HomeV1Spec.LEARN_CIRCLE)), shape = CircleShape)
            Row(horizontalArrangement = Arrangement.spacedBy(d(8f)), verticalAlignment = Alignment.CenterVertically) {
                SkeletonBlock(Modifier.width(d(76f)).height(d(34f)), cornerRadius = 17f * scale)
                SkeletonBlock(Modifier.width(d(58f)).height(d(34f)), cornerRadius = 17f * scale)
                SkeletonBlock(Modifier.width(d(72f)).height(d(34f)), cornerRadius = 17f * scale)
            }
        }
    }
}

@Composable
private fun HomeSkeletonSectionTitle(scale: Float, trailing: Boolean = true) {
    val d = { px: Float -> (px * scale).dp }
    Row(
        Modifier.fillMaxWidth().height(d(22f)).padding(horizontal = d(HomeV1Spec.PAD)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SkeletonBlock(Modifier.width(d(92f)).height(d(18f)), cornerRadius = 6f * scale)
        if (trailing) SkeletonBlock(Modifier.width(d(52f)).height(d(14f)), cornerRadius = 5f * scale)
    }
}
