import SwiftUI

struct PublicCapsuleTabItem: Identifiable, Equatable {
    var id: String
    var label: String
}

/// 公共胶囊分段菜单：选中近黑底白字，未选白底黑字浅灰描边。
struct PublicCapsuleTabs: View {
    let tabs: [PublicCapsuleTabItem]
    var selectedId: String
    var scale: CGFloat = 1
    var onSelect: (String) -> Void

    private let selectedBg = Color(red: 17/255, green: 24/255, blue: 39/255)
    private let outline = Color(red: 209/255, green: 213/255, blue: 219/255)
    private let ink = Color(red: 15/255, green: 23/255, blue: 42/255)

    var body: some View {
        HStack(spacing: 8 * scale) {
            ForEach(tabs) { tab in
                let on = tab.id == selectedId
                Text(tab.label)
                    .font(qlutchFont(on ? "NotoSansSC-Bold" : "NotoSansSC-Medium", 13 * scale))
                    .foregroundStyle(on ? Color.white : QlutchDarkTheme.ink(ink))
                    .padding(.horizontal, 14 * scale)
                    .padding(.vertical, 8 * scale)
                    .background(on ? selectedBg : QlutchDarkTheme.surface(Color.white), in: Capsule())
                    .overlay(Capsule().stroke(on ? selectedBg : outline, lineWidth: 1 * scale))
                    .onTapGesture { onSelect(tab.id) }
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 16 * scale)
        .padding(.vertical, 8 * scale)
    }
}
