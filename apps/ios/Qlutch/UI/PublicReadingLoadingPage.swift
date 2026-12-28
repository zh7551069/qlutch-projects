import SwiftUI

/// 注册「正在挖掘知识点」成功态的看书 loading 页。
/// 其他场景只需传入 loadingText，它替换顶部标题。
/// 副标题和脚注固定为挖掘页原文。动画复用 ReadingStage 的 358×626 完整画幅，不裁切。
/// 不负责轮询，也不负责失败页。statusText 只给挖掘等待页沿用原来的轮询错误，默认不显示。
struct PublicReadingLoadingPage: View {
    let loadingText: String
    let onBack: () -> Void
    var statusText: String = ""

    var body: some View {
        ZStack {
            QlutchTone.page.ignoresSafeArea()
            VStack(spacing: 0) {
                BackOnlyTopBar(onBack: onBack)
                PromptRow(title: loadingText, subtitle: FlowLogic.waitCaption)
                Spacer()
                ReadingStage()
                Text(FlowLogic.waitFootnote)
                    .font(qlutchFont("NotoSansSC-Medium", 16))
                    .foregroundStyle(QlutchDarkTheme.muted(QlutchTone.slate))
                    .multilineTextAlignment(.center)
                    .frame(width: 358)
                    .padding(.top, 20)
                Capsule()
                    .fill(QlutchTone.line)
                    .frame(width: 248, height: 8)
                    .overlay(alignment: .leading) {
                        Capsule()
                            .fill(LinearGradient(colors: [QlutchTone.brand, Color(red: 210 / 255, green: 68 / 255, blue: 238 / 255)], startPoint: .leading, endPoint: .trailing))
                            .frame(width: 248 * FlowLogic.waitMeterFraction(), height: 8)
                    }
                    .padding(.top, 20)
                if !statusText.isEmpty {
                    Text(statusText)
                        .font(qlutchFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(QlutchDarkTheme.muted(QlutchTone.footer))
                        .padding(.top, 12)
                }
                Spacer()
            }
        }
    }
}
