import SwiftUI

/// 知识包首页「我的知识包」空状态。稿面按 390 宽量：圆底 156、插画 148、
/// 圆底到标题 26、标题到副文案 12。调用方先用 PublicScale 换成当前屏宽比例。
enum PackHomeEmptySpec {
    static let title = "还没有知识包"
    static let subtitle = "创建第一个知识包开始学习"
    static let circle: CGFloat = 156
    static let art: CGFloat = 148
    static let titleSize: CGFloat = 20
    static let subtitleSize: CGFloat = 14
    static let circleToTitle: CGFloat = 26
    static let titleToSubtitle: CGFloat = 12
    static let circleFill = Color(red: 233 / 255, green: 236 / 255, blue: 246 / 255)
    static let subtitleColor = Color(red: 100 / 255, green: 106 / 255, blue: 140 / 255)
}

enum PackHomeEmptyRules {
    static func visible(
        initialLoading: Bool,
        mineReady: Bool,
        mineCount: Int,
        mineTab: Bool
    ) -> Bool {
        mineTab && !initialLoading && mineReady && mineCount == 0
    }
}

struct PackMineEmptyState: View {
    var scale: CGFloat
    var minHeight: CGFloat

    var body: some View {
        VStack(spacing: 0) {
            ZStack {
                Circle()
                    .fill(PackHomeEmptySpec.circleFill)
                    .frame(width: PackHomeEmptySpec.circle * scale, height: PackHomeEmptySpec.circle * scale)
                PublicRasterImage(asset: .emptyPack)
                    .frame(width: PackHomeEmptySpec.art * scale, height: PackHomeEmptySpec.art * scale)
            }
            Text(PackHomeEmptySpec.title)
                .font(qlutchFont("NotoSansSC-SemiBold", PackHomeEmptySpec.titleSize * scale))
                .foregroundStyle(ShellTone.ink)
                .multilineTextAlignment(.center)
                .padding(.top, PackHomeEmptySpec.circleToTitle * scale)
            Text(PackHomeEmptySpec.subtitle)
                .font(qlutchFont("NotoSansSC-Regular", PackHomeEmptySpec.subtitleSize * scale))
                .foregroundStyle(PackHomeEmptySpec.subtitleColor)
                .multilineTextAlignment(.center)
                .padding(.top, PackHomeEmptySpec.titleToSubtitle * scale)
        }
        .frame(maxWidth: .infinity, minHeight: minHeight)
    }
}
