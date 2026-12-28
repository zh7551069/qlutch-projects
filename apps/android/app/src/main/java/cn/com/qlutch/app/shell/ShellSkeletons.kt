package cn.com.qlutch.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cn.com.qlutch.app.home.HomeDockMetrics
import cn.com.qlutch.app.ui.SkeletonBlock

/**
 * Live 首页首屏（账号金币等）返回前的骨架屏：按真实区块顺序与高度占位，
 * 避免进入 Live tab 时资源芯片数字突然跳出来。
 */
@Composable
internal fun LiveHomeSkeleton(bottomInset: Dp, modifier: Modifier = Modifier) {
    val dock = HomeDockMetrics.footerHeight() + bottomInset
    Box(modifier.fillMaxSize().background(ShellTone.page)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = dock + 24.dp),
        ) {
            // 顶部资源芯片：4 枚（彩蛋 / 金币 / 连胜 / Live）
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(70f, 84f, 62f, 72f).forEach { w ->
                    SkeletonBlock(Modifier.width(w.dp).height(34.dp), cornerRadius = 17f)
                }
            }
            // 主卡：wordmark + 比分芯片 + 双方头像 + VS + 在线人数 + 挑战按钮
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cn.com.qlutch.app.ui.qlutchSurface())
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(Modifier.width(142.dp).height(24.dp), cornerRadius = 6f)
                    Spacer(Modifier.weight(1f))
                    SkeletonBlock(Modifier.width(66.dp).height(30.dp), cornerRadius = 15f)
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBlock(Modifier.size(88.dp), shape = CircleShape)
                    Spacer(Modifier.width(18.dp))
                    SkeletonBlock(Modifier.width(28.dp).height(20.dp), cornerRadius = 6f)
                    Spacer(Modifier.width(18.dp))
                    SkeletonBlock(Modifier.size(88.dp), shape = CircleShape)
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SkeletonBlock(Modifier.width(150.dp).height(14.dp), cornerRadius = 6f)
                }
                Spacer(Modifier.height(12.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(52.dp), cornerRadius = 26f)
            }
            // 线上挑战：标题 + 挑战卡
            Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                SkeletonBlock(Modifier.width(84.dp).height(18.dp), cornerRadius = 6f)
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(139.dp), cornerRadius = 24f)
            }
            // 好友推荐：标题行 + 横滑两卡
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBlock(Modifier.width(84.dp).height(18.dp), cornerRadius = 6f)
                    Spacer(Modifier.weight(1f))
                    SkeletonBlock(Modifier.width(56.dp).height(14.dp), cornerRadius = 5f)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(2) {
                        Column(
                            Modifier
                                .width(200.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(cn.com.qlutch.app.ui.qlutchSurface())
                                .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SkeletonBlock(Modifier.size(48.dp), shape = CircleShape)
                                Spacer(Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SkeletonBlock(Modifier.width(72.dp).height(15.dp), cornerRadius = 5f)
                                    SkeletonBlock(Modifier.width(56.dp).height(12.dp), cornerRadius = 5f)
                                }
                            }
                            Spacer(Modifier.height(13.dp))
                            SkeletonBlock(Modifier.fillMaxWidth().height(35.dp), cornerRadius = 17.5f)
                        }
                    }
                }
            }
            // 好友战绩榜：标题 + 周/全时 + 4 行榜单 + 查找好友按钮
            Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(Modifier.width(110.dp).height(18.dp), cornerRadius = 6f)
                    Spacer(Modifier.weight(1f))
                    SkeletonBlock(Modifier.width(28.dp).height(18.dp), cornerRadius = 6f)
                    Spacer(Modifier.width(10.dp))
                    SkeletonBlock(Modifier.width(28.dp).height(18.dp), cornerRadius = 6f)
                }
                Spacer(Modifier.height(10.dp))
                repeat(4) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cn.com.qlutch.app.ui.qlutchSurface())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SkeletonBlock(Modifier.size(40.dp), shape = CircleShape)
                            Spacer(Modifier.width(10.dp))
                            SkeletonBlock(Modifier.width(84.dp).height(14.dp), cornerRadius = 5f)
                            Spacer(Modifier.weight(1f))
                            SkeletonBlock(Modifier.width(56.dp).height(24.dp), cornerRadius = 12f)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(52.dp), cornerRadius = 26f)
            }
            // 你的学习组：标题 + 空态卡 + 群行
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(Modifier.width(110.dp).height(18.dp), cornerRadius = 6f)
                    Spacer(Modifier.weight(1f))
                    SkeletonBlock(Modifier.size(40.dp), shape = CircleShape)
                }
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(196.dp), cornerRadius = 20f)
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(68.dp), cornerRadius = 16f)
            }
            // 新芽联赛行
            Box(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                SkeletonBlock(Modifier.fillMaxWidth().height(72.dp), cornerRadius = 20f)
            }
            // 动态
            Column(Modifier.padding(horizontal = 16.dp)) {
                SkeletonBlock(Modifier.width(44.dp).height(18.dp), cornerRadius = 6f)
                Spacer(Modifier.height(10.dp))
                repeat(2) {
                    SkeletonBlock(Modifier.fillMaxWidth().height(152.dp), cornerRadius = 20f)
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

/**
 * 知识包首页列表骨架：标题栏与页签保持真实可切，仅把请求返回前的列表区换成占位。
 * [mineTab] = true 时按「我的」78 高卡片排；否则按「公开」筛选行 + 94 高卡片排。
 */
@Composable
internal fun PackHomeSkeleton(mineTab: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        if (mineTab) {
            repeat(5) {
                Box(
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(cn.com.qlutch.app.ui.qlutchSurface()),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonBlock(Modifier.width(6.dp).height(46.dp), cornerRadius = 3f)
                        Column(
                            Modifier.weight(1f).padding(start = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SkeletonBlock(Modifier.fillMaxWidth(0.52f).height(16.dp), cornerRadius = 6f)
                            SkeletonBlock(Modifier.fillMaxWidth(0.32f).height(12.dp), cornerRadius = 5f)
                        }
                        SkeletonBlock(Modifier.size(28.dp), shape = CircleShape)
                    }
                }
            }
        } else {
            // 筛选行：水平 / 科目 / 学校
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(78f, 78f, 78f).forEach { w ->
                    SkeletonBlock(Modifier.width(w.dp).height(34.dp), cornerRadius = 17f)
                }
            }
            repeat(4) {
                Box(
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .fillMaxWidth()
                        .height(94.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(cn.com.qlutch.app.ui.qlutchSurface()),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonBlock(Modifier.width(6.dp).height(46.dp), cornerRadius = 3f)
                        Column(
                            Modifier.weight(1f).padding(start = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SkeletonBlock(Modifier.fillMaxWidth(0.46f).height(16.dp), cornerRadius = 6f)
                            SkeletonBlock(Modifier.fillMaxWidth(0.28f).height(12.dp), cornerRadius = 5f)
                        }
                        SkeletonBlock(Modifier.width(56.dp).height(24.dp), cornerRadius = 12f)
                    }
                }
            }
        }
    }
}

/** 我的首页头部（头像行 + 操作行）骨架；固定顶栏与页签保持真实。 */
@Composable
internal fun MeHeaderSkeleton(contentWidthDp: Float, modifier: Modifier = Modifier) {
    val d = { design: Float -> meDesignDp(design, contentWidthDp).dp }
    Column(modifier.fillMaxWidth()) {
        Spacer(Modifier.height(d(MeDynamicSpec.nickTopDp + MeDynamicSpec.iconButtonDp.toFloat())))
        Row(
            Modifier.padding(start = d(MeDynamicSpec.pageInsetDp.toFloat()), top = d(MeDynamicSpec.avatarTopGapDp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonBlock(Modifier.size(d(MeDynamicSpec.avatarDp)), shape = CircleShape)
            Column(
                Modifier.padding(start = d(MeDynamicSpec.metaStartDp)),
                verticalArrangement = Arrangement.spacedBy(d(MeDynamicSpec.metaGapDp.toFloat())),
            ) {
                SkeletonBlock(Modifier.width(d(104f)).height(d(14f)), cornerRadius = d(5f).value)
                SkeletonBlock(Modifier.width(d(136f)).height(d(15f)), cornerRadius = d(5f).value)
            }
        }
        Row(
            Modifier.padding(start = d(MeDynamicSpec.pageInsetDp.toFloat()), top = d(MeDynamicSpec.actionTopGapDp.toFloat())),
            horizontalArrangement = Arrangement.spacedBy(d(MeDynamicSpec.actionGapDp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonBlock(
                Modifier.width(d(MeDynamicSpec.findWidthDp.toFloat())).height(d(MeDynamicSpec.findHeightDp.toFloat())),
                cornerRadius = d(MeDynamicSpec.findRadiusDp.toFloat()).value,
            )
            SkeletonBlock(Modifier.size(d(MeDynamicSpec.iconButtonDp.floatValue())), shape = CircleShape)
            SkeletonBlock(Modifier.size(d(MeDynamicSpec.iconButtonDp.floatValue())), shape = CircleShape)
        }
    }
}

/** 我的首页页签内容（动态 tab 默认布局：邀请卡 / 好友 / 排行榜 / 可能认识的人）。 */
@Composable
internal fun MeTabSkeleton(contentWidthDp: Float, modifier: Modifier = Modifier) {
    val d = { design: Float -> meDesignDp(design, contentWidthDp).dp }
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = d(MeDynamicSpec.profileTrailDp.toFloat())),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = d(MeDynamicSpec.pageInsetDp.toFloat()))
                .padding(top = d(MeDynamicSpec.cardTopGapDp.toFloat())),
        ) {
            SkeletonBlock(
                Modifier.fillMaxWidth().height(d(MeDynamicSpec.inviteHeightDp.toFloat())),
                cornerRadius = d(MeDynamicSpec.inviteRadiusDp.toFloat()).value,
            )
            Spacer(Modifier.height(d(MeDynamicSpec.sectionGapDp.toFloat())))
            MeSkeletonSectionTitle(contentWidthDp, titleWidth = 84f, trailing = true)
            Spacer(Modifier.height(d(MeDynamicSpec.friendCardGapDp)))
            SkeletonBlock(
                Modifier
                    .width(d(MeDynamicSpec.friendCardWidthDp.toFloat()))
                    .height(d(MeDynamicSpec.friendCardHeightDp.toFloat())),
                cornerRadius = d(20f).value,
            )
            Spacer(Modifier.height(d(MeDynamicSpec.sectionGapDp.toFloat())))
            MeSkeletonSectionTitle(contentWidthDp, titleWidth = 64f, trailing = false)
            Spacer(Modifier.height(d(MeDynamicSpec.friendCardGapDp)))
            SkeletonBlock(Modifier.fillMaxWidth().height(d(181f)), cornerRadius = d(18f).value)
            Spacer(Modifier.height(d(MeDynamicSpec.sectionGapDp.toFloat())))
            MeSkeletonSectionTitle(contentWidthDp, titleWidth = 110f, trailing = true)
            Spacer(Modifier.height(d(MeDynamicSpec.friendCardGapDp)))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(d(10f)),
            ) {
                SkeletonBlock(
                    Modifier.weight(1f).height(d(MeDynamicSpec.friendCardHeightDp.toFloat())),
                    cornerRadius = d(20f).value,
                )
                SkeletonBlock(
                    Modifier.weight(1f).height(d(MeDynamicSpec.friendCardHeightDp.toFloat())),
                    cornerRadius = d(20f).value,
                )
            }
            Spacer(Modifier.height(d(MeDynamicSpec.sectionGapDp.toFloat())))
            MeSkeletonSectionTitle(contentWidthDp, titleWidth = 110f, trailing = false)
            Spacer(Modifier.height(d(MeDynamicSpec.friendCardGapDp)))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(d(12f)),
            ) {
                repeat(2) {
                    Column(
                        Modifier
                            .weight(1f)
                            .height(d(132f))
                            .clip(RoundedCornerShape(d(18f)))
                            .background(cn.com.qlutch.app.ui.qlutchSurface())
                            .padding(d(14f)),
                        verticalArrangement = Arrangement.spacedBy(d(8f)),
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(d(15f)), cornerRadius = d(5f).value)
                        SkeletonBlock(Modifier.fillMaxWidth(0.4f).height(d(12f)), cornerRadius = d(5f).value)
                    }
                }
            }
        }
    }
}

@Composable
private fun MeSkeletonSectionTitle(contentWidthDp: Float, titleWidth: Float, trailing: Boolean) {
    val d = { design: Float -> meDesignDp(design, contentWidthDp).dp }
    Row(
        Modifier.fillMaxWidth().height(d(MeDynamicSpec.sectionHeightDp.toFloat())),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SkeletonBlock(Modifier.width(d(titleWidth)).height(d(20f)), cornerRadius = d(6f).value)
        if (trailing) SkeletonBlock(Modifier.width(d(56f)).height(d(14f)), cornerRadius = d(5f).value)
    }
}

private fun Int.floatValue(): Float = this.toFloat()
