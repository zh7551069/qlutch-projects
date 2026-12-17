import SwiftUI

struct PublicKnowledgeMap: View {
    let titles: [String]
    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            ForEach(Array(titles.enumerated()), id: \.offset) { index, title in
                HStack(spacing: 12) {
                    Circle().fill(Color(red: 0.91, green: 0.93, blue: 0.98)).frame(width: 52, height: 52)
                        .overlay(Text("\(index + 1)").font(.caption))
                    VStack(alignment: .leading, spacing: 4) {
                        Text(title).font(.system(size: 14, weight: .semibold))
                        Text("知识点").font(.system(size: 12)).foregroundStyle(.secondary)
                    }
                    Spacer()
                }
                .padding(.leading, CGFloat([0, 24, 73, 93, 73, 24][index % 6]))
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
