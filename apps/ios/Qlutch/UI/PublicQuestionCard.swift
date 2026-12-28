import SwiftUI

/// 题卡公共组件：题干、竖排答题项，以及下方提示 / 显示答案 / 讲解等按钮。
/// 答题卡页面和分步课程练习题卡共用。求助好友由页面自行决定是否传入 tools。
enum PublicQuestionToolsLayout {
    /// 课程练习：一行三个按钮。
    case singleRow
    /// 答题卡：两行，每行两个。
    case twoByTwo
}

struct PublicQuestionOptionUi: Identifiable {
    let id: String
    let text: String
    var letter: Character? = nil
    var background: Color
    var contentColor: Color
    var enabled: Bool = true
    var opacity: Double = 1
    var showCorrectMark: Bool = false
    var showWrongMark: Bool = false
    var isTrueFalse: Bool = false
    var trueFalseCenter: Bool = false
    var trueFalseIsTrue: Bool = false
}

struct PublicQuestionToolUi: Identifiable {
    let id: String
    let label: String
    var icon: UIImage? = nil
    var active: Bool = false
    var muted: Bool = false
    var enabled: Bool = true
}

enum PublicQuestionTone {
    static let optionBg = Color(red: 243/255, green: 241/255, blue: 250/255)
    static let correctBg = Color(red: 217/255, green: 247/255, blue: 239/255)
    static let wrongBg = Color(red: 1, green: 232/255, blue: 232/255)
    static let brandSoft = Color(red: 228/255, green: 222/255, blue: 1)
    static let ink = Color(red: 32/255, green: 36/255, blue: 74/255)
    static let muted = Color(red: 146/255, green: 152/255, blue: 188/255)
    static let line = Color(red: 228/255, green: 232/255, blue: 245/255)
    static let theme = Color(red: 108/255, green: 92/255, blue: 231/255)
    static let soft = Color(red: 239/255, green: 235/255, blue: 1)
    static let correct = Color(red: 16/255, green: 185/255, blue: 129/255)
    static let wrong = Color(red: 239/255, green: 68/255, blue: 68/255)
    static let trueFalseInk = Color(red: 91/255, green: 95/255, blue: 122/255)
    static let trueFalseLeading = Color(red: 109/255, green: 114/255, blue: 160/255)
}

struct PublicQuestionCardBody: View {
    let stem: String
    let options: [PublicQuestionOptionUi]
    let tools: [PublicQuestionToolUi]
    let scale: CGFloat
    var hintText: String? = nil
    var toolsLayout: PublicQuestionToolsLayout = .singleRow
    var compact: Bool = false
    /// 题干前的题型徽章。nil 或空串时不显示。答题卡页面不传。
    var typeBadge: String? = nil
    var typeBadgeColor: Color = PublicQuestionTone.theme
    let onOptionClick: (String) -> Void
    let onToolClick: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: (compact ? 4 : 12) * scale) {
            if let typeBadge, !typeBadge.isEmpty {
                Text(typeBadge)
                    .font(qlutchFont("NotoSansSC-SemiBold", 11 * scale))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 8 * scale)
                    .padding(.vertical, 3 * scale)
                    .background(typeBadgeColor, in: RoundedRectangle(cornerRadius: 6 * scale))
            }
            Text(stem)
                .font(qlutchFont("NotoSansSC-SemiBold", 20 * scale))
                .foregroundStyle(QlutchDarkTheme.ink(PublicQuestionTone.ink))
            if let hintText, !hintText.isEmpty {
                Text(hintText)
                    .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                    .foregroundStyle(QlutchDarkTheme.muted(PublicQuestionTone.muted))
            }
            ForEach(options) { option in
                PublicQuestionOptionRow(option: option, scale: scale) {
                    onOptionClick(option.id)
                }
            }
            if !tools.isEmpty {
                switch toolsLayout {
                case .singleRow:
                    HStack(spacing: 8 * scale) {
                        ForEach(tools) { tool in
                            PublicQuestionToolChip(tool: tool, scale: scale) {
                                onToolClick(tool.id)
                            }
                        }
                    }
                    .padding(.top, compact ? 0 : 4 * scale)
                case .twoByTwo:
                    VStack(spacing: (compact ? 6 : 10) * scale) {
                        ForEach(Array(stride(from: 0, to: tools.count, by: 2)), id: \.self) { start in
                            HStack(spacing: 10 * scale) {
                                ForEach(tools[start..<min(start + 2, tools.count)]) { tool in
                                    PublicQuestionToolChip(tool: tool, scale: scale) {
                                        onToolClick(tool.id)
                                    }
                                }
                                if start + 1 >= tools.count {
                                    Spacer(minLength: 0)
                                }
                            }
                        }
                    }
                    .padding(.top, compact ? 0 : 4 * scale)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct PublicQuestionOptionRow: View {
    let option: PublicQuestionOptionUi
    let scale: CGFloat
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(alignment: .center, spacing: 12 * scale) {
                if option.isTrueFalse {
                    if option.trueFalseCenter { Spacer(minLength: 0) }
                    TrueFalseLeadingGlyphPublic(isTrue: option.trueFalseIsTrue, scale: scale)
                    Text(option.text)
                        .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(PublicQuestionTone.trueFalseInk))
                        .fixedSize(horizontal: false, vertical: true)
                    if option.trueFalseCenter {
                        Spacer(minLength: 0)
                    } else {
                        Spacer(minLength: 0)
                        if option.showCorrectMark {
                            PublicQuestionVerdictMark(correct: true, scale: scale)
                        } else if option.showWrongMark {
                            PublicQuestionVerdictMark(correct: false, scale: scale)
                        }
                    }
                } else {
                    if let letter = option.letter {
                        Text(String(letter))
                            .font(qlutchFont("NotoSansSC-SemiBold", 15 * scale))
                            .foregroundStyle(option.contentColor)
                    }
                    Text(option.text)
                        .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                        .foregroundStyle(option.contentColor)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if option.showCorrectMark {
                        PublicQuestionVerdictMark(correct: true, scale: scale)
                    } else if option.showWrongMark {
                        PublicQuestionVerdictMark(correct: false, scale: scale)
                    }
                }
            }
            .padding(.horizontal, 16 * scale)
            .padding(.vertical, 14 * scale)
            .frame(maxWidth: .infinity, minHeight: 64 * scale, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 16 * scale).fill(option.background))
            .opacity(option.opacity)
        }
        .buttonStyle(.plain)
        .disabled(!option.enabled)
    }
}

private struct PublicQuestionToolChip: View {
    let tool: PublicQuestionToolUi
    let scale: CGFloat
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 4 * scale) {
                if let icon = tool.icon {
                    Image(uiImage: icon)
                        .resizable()
                        .scaledToFit()
                        .frame(width: 18 * scale, height: 18 * scale)
                }
                Text(tool.label)
                    .font(qlutchFont("NotoSansSC-Medium", 13 * scale))
                    .foregroundStyle(tool.active ? PublicQuestionTone.theme : QlutchDarkTheme.ink(PublicQuestionTone.ink))
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity)
            .frame(height: 44 * scale)
            .background(Capsule().fill(tool.active ? PublicQuestionTone.soft : QlutchDarkTheme.surface(Color.white)))
            .overlay(Capsule().stroke(tool.active ? PublicQuestionTone.theme : PublicQuestionTone.line, lineWidth: 1.5 * scale))
            .opacity(tool.muted ? 0.4 : 1)
        }
        .buttonStyle(.plain)
        .disabled(!tool.enabled)
    }
}

private struct PublicQuestionVerdictMark: View {
    let correct: Bool
    let scale: CGFloat
    var body: some View {
        ZStack {
            Circle().fill(.white)
            Canvas { context, size in
                let w = size.width
                let h = size.height
                let color = correct ? PublicQuestionTone.correct : PublicQuestionTone.wrong
                if correct {
                    var path = Path()
                    path.move(to: CGPoint(x: 0.12 * w, y: 0.52 * h))
                    path.addLine(to: CGPoint(x: 0.40 * w, y: 0.78 * h))
                    path.addLine(to: CGPoint(x: 0.88 * w, y: 0.22 * h))
                    context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: 0.12 * w, lineCap: .round, lineJoin: .round))
                } else {
                    var a = Path()
                    a.move(to: CGPoint(x: 0.18 * w, y: 0.18 * h))
                    a.addLine(to: CGPoint(x: 0.82 * w, y: 0.82 * h))
                    var b = Path()
                    b.move(to: CGPoint(x: 0.82 * w, y: 0.18 * h))
                    b.addLine(to: CGPoint(x: 0.18 * w, y: 0.82 * h))
                    context.stroke(a, with: .color(color), style: StrokeStyle(lineWidth: 0.12 * w, lineCap: .round))
                    context.stroke(b, with: .color(color), style: StrokeStyle(lineWidth: 0.12 * w, lineCap: .round))
                }
            }
            .frame(width: 9 * scale, height: 9 * scale)
        }
        .frame(width: 24 * scale, height: 24 * scale)
    }
}

private struct TrueFalseLeadingGlyphPublic: View {
    let isTrue: Bool
    let scale: CGFloat
    var body: some View {
        Canvas { context, size in
            let color = PublicQuestionTone.trueFalseLeading
            if isTrue {
                var path = Path()
                path.move(to: CGPoint(x: 0.12 * size.width, y: 0.52 * size.height))
                path.addLine(to: CGPoint(x: 0.40 * size.width, y: 0.78 * size.height))
                path.addLine(to: CGPoint(x: 0.88 * size.width, y: 0.22 * size.height))
                context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: 0.12 * size.width, lineCap: .round, lineJoin: .round))
            } else {
                var a = Path()
                a.move(to: CGPoint(x: 0.18 * size.width, y: 0.18 * size.height))
                a.addLine(to: CGPoint(x: 0.82 * size.width, y: 0.82 * size.height))
                var b = Path()
                b.move(to: CGPoint(x: 0.82 * size.width, y: 0.18 * size.height))
                b.addLine(to: CGPoint(x: 0.18 * size.width, y: 0.82 * size.height))
                context.stroke(a, with: .color(color), style: StrokeStyle(lineWidth: 0.12 * size.width, lineCap: .round))
                context.stroke(b, with: .color(color), style: StrokeStyle(lineWidth: 0.12 * size.width, lineCap: .round))
            }
        }
        .frame(width: 18 * scale, height: 18 * scale)
    }
}
