import SwiftUI

struct LiveLeaveBanner: View {
    let text: String
    var onDismiss: () -> Void
    var body: some View {
        HStack(spacing: 12) {
            Text(text).foregroundStyle(.white).font(.system(size: 14, weight: .medium))
            Spacer(minLength: 8)
            Button(action: onDismiss) { Text("×").foregroundStyle(Color(red: 0.76, green: 0.78, blue: 0.91)).font(.system(size: 18)) }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .background(Color(red: 0.12, green: 0.16, blue: 0.22))
        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
    }
}
