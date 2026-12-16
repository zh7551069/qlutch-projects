import SwiftUI

/// 首页首屏数据（/v1/home 等）返回前的骨架屏：按首页实际模块与几何占位，
/// 避免先闪一下「接口不可用」的空态（Live/搜索入口）再跳成完整首页。
struct HomeV1Skeleton: View {
    let scale: CGFloat
    var tabSafeBottom: CGFloat = 0

    private func gap(_ px: CGFloat) -> some View { Color.clear.frame(height: px * scale) }

    var body: some View {
        ZStack(alignment: .top) {
            QlutchTone.page.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 0) {
                    Color.clear.frame(height: 75 * scale)
                    gap(9)
                    // 主视觉（旧版 StudyFloat 槽位 358×201.4）
                    SkeletonBlock(cornerRadius: 24 * scale)
                        .frame(
                            width: CGFloat(HomeRules.studySlotWidth) * scale,
                            height: CGFloat(HomeRules.studySlotWidth * HomeRules.canvasHeight / HomeRules.canvasWidth) * scale
                        )
                    gap(19.2)
                    // 学习输入行：圆钮 40 + 胶囊
                    HStack(spacing: HomeV1Spec.learnGap * scale) {
                        SkeletonBlock(cornerRadius: 20 * scale).frame(width: 40 * scale, height: 40 * scale)
                        SkeletonBlock(cornerRadius: 24 * scale)
                            .frame(width: HomeV1Spec.learnCapsuleWidth() * scale, height: 48 * scale)
                    }
                    .padding(.horizontal, HomeV1Spec.pad * scale)
                    .frame(height: 77 * scale)
                    // 快捷导入：文件 / 照片 / 更多 三枚胶囊
                    HStack(spacing: HomeV1Spec.learnGap * scale) {
                        ForEach(0..<3, id: \.self) { _ in
                            SkeletonBlock(cornerRadius: HomeV1Spec.quickHeight / 2 * scale)
                                .frame(width: HomeV1Spec.quickWidth() * scale, height: HomeV1Spec.quickHeight * scale)
                        }
                    }
                    .padding(.horizontal, HomeV1Spec.pad * scale)
                    .frame(height: 66 * scale)
                    // 接着学：标题 + 横滑卡
                    gap(22)
                    sectionTitle
                    gap(13)
                    slideRow(spacing: HomeV1Spec.continueGap) {
                        ForEach(0..<2, id: \.self) { _ in
                            SkeletonBlock(cornerRadius: 20 * scale)
                                .frame(width: HomeV1Spec.continueCardW * scale, height: HomeV1Spec.continueRow * scale)
                        }
                    }
                    // 好友挑战：标题 + 两张 292×161 卡
                    gap(20)
                    sectionTitle
                    gap(HomeV1Spec.challengeSlideTopGap)
                    slideRow(spacing: HomeV1Spec.challengeSlideGap) {
                        ForEach(0..<2, id: \.self) { _ in
                            SkeletonBlock(cornerRadius: 24 * scale)
                                .frame(width: HomeV1Spec.challengeW * scale, height: HomeV1Spec.challengeSlideRowH * scale)
                        }
                    }
                    // 学校排行榜：标题 + 学校卡
                    gap(HomeV1Spec.challengeSlideBottomGap)
                    sectionTitle(trailing: false)
                    gap(22)
                    SkeletonBlock(cornerRadius: 16 * scale)
                        .frame(width: (HomeV1Spec.width - HomeV1Spec.pad * 2) * scale, height: 90.1 * scale)
                    // 热门卡组：标题 + 横滑卡
                    gap(34)
                    sectionTitle
                    gap(18)
                    slideRow(spacing: HomeV1Spec.hotGap) {
                        ForEach(0..<2, id: \.self) { _ in
                            SkeletonBlock(cornerRadius: 16 * scale)
                                .frame(width: HomeV1Spec.hotCardW * scale, height: HomeV1Spec.hotCardH * scale)
                        }
                    }
                    gap(17 + 81.6)
                    Color.clear.frame(height: tabSafeBottom)
                }
                .frame(width: HomeV1Spec.width * scale)
                .frame(maxWidth: .infinity)
            }
            // 顶部资源芯片栏（固定悬浮）：菜单圆钮 + 三枚资源芯片。
            HStack(alignment: .top) {
                SkeletonBlock(cornerRadius: 20 * scale).frame(width: 40 * scale, height: 40 * scale)
                Spacer()
                HStack(spacing: 8 * scale) {
                    SkeletonBlock(cornerRadius: 17 * scale).frame(width: 76 * scale, height: 34 * scale)
                    SkeletonBlock(cornerRadius: 17 * scale).frame(width: 58 * scale, height: 34 * scale)
                    SkeletonBlock(cornerRadius: 17 * scale).frame(width: 72 * scale, height: 34 * scale)
                }
            }
            .padding(.horizontal, HomeV1Spec.pad * scale)
            .padding(.top, 7.9 * scale)
            .frame(width: HomeV1Spec.width * scale)
            .frame(height: 75 * scale, alignment: .top)
            .frame(maxWidth: .infinity, alignment: .center)
            .background(
                LinearGradient(colors: [QlutchTone.page, QlutchTone.page.opacity(0)], startPoint: .top, endPoint: .bottom)
            )
        }
    }

    private var sectionTitle: some View { sectionTitle(trailing: true) }

    private func sectionTitle(trailing: Bool) -> some View {
        HStack {
            SkeletonBlock(cornerRadius: 6 * scale).frame(width: 92 * scale, height: 18 * scale)
            Spacer()
            if trailing {
                SkeletonBlock(cornerRadius: 5 * scale).frame(width: 52 * scale, height: 14 * scale)
            }
        }
        .padding(.horizontal, HomeV1Spec.pad * scale)
        .frame(height: 22 * scale)
    }

    private func slideRow<Content: View>(spacing: CGFloat, @ViewBuilder content: () -> Content) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: spacing * scale) { content() }
                .padding(.horizontal, HomeV1Spec.pad * scale)
        }
    }
}
