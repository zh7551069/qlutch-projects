import SwiftUI

/// 章节讲解内容区公共组件：步骤标题 + 按 blocks 顺序出现的模块。追问不在此组件内。
enum CourseExplainContentLogic {
    private static let emptyTitleDefaults: [String: String] = [
        "cause": "原因",
        "worked_example": "例题",
        "comparison": "对比",
        "misconception": "常见错误",
        "case": "案例",
        "objective": "本步目标",
        "analogy": "类比",
        "summary": "小结",
    ]

    static func displayTitle(type: String, title: String) -> String {
        if !title.isEmpty { return title }
        return emptyTitleDefaults[type] ?? ""
    }

    static func usesLegacyFallback(blocks: [CourseRemote.ExplainBlockPayload]) -> Bool {
        blocks.isEmpty
    }

    static func isKnownType(_ type: String) -> Bool {
        switch type {
        case "knowledge_point", "case", "process",
             "objective", "definition", "cause", "worked_example",
             "comparison", "misconception", "analogy", "summary":
            return true
        default:
            return false
        }
    }

    static func comparisonColumns(_ items: [CourseRemote.CourseListItemPayload]) -> [CourseRemote.CourseListItemPayload] {
        items
    }

    /// 标题后的第一段或本步目标、知识要点段落之间为 14；卡片与上一块为 22。
    static func gapBefore(index: Int, type: String, hasTitle: Bool) -> CGFloat {
        let followsSomething = index > 0 || hasTitle
        if !followsSomething { return 0 }
        if type == "knowledge_point" || type == "objective" { return 14 }
        if !isKnownType(type) { return 14 }
        return 22
    }
}

struct CourseExplainContent: View {
    let stepTitle: String
    let blocks: [CourseRemote.ExplainBlockPayload]
    let legacyLead: String
    let legacyListTitle: String
    let legacyItems: [CourseStageItem]
    let legacyClosing: String
    let scale: CGFloat
    var theme: Color = Color(red: 124/255, green: 58/255, blue: 237/255)

    private var ink: Color { Color(red: 15/255, green: 23/255, blue: 42/255) }
    private var muted: Color { Color(red: 100/255, green: 116/255, blue: 139/255) }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if !stepTitle.isEmpty {
                Text(stepTitle)
                    .font(.system(size: 26 * scale, weight: .bold))
                    .foregroundStyle(QlutchDarkTheme.ink(ink))
                    .tracking(-0.2 * scale)
                    .lineSpacing(10 * scale)
                    .frame(maxWidth: 350 * scale, alignment: .leading)
                    .padding(.top, 24 * scale)
            }
            if CourseExplainContentLogic.usesLegacyFallback(blocks: blocks) {
                legacyFallback
                    .padding(.top, stepTitle.isEmpty ? 0 : 14 * scale)
            } else {
                ForEach(Array(blocks.enumerated()), id: \.offset) { index, block in
                    blockView(block)
                        .padding(.top, CourseExplainContentLogic.gapBefore(index: index, type: block.type, hasTitle: !stepTitle.isEmpty) * scale)
                }
            }
        }
        .padding(.horizontal, 20 * scale)
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private var legacyFallback: some View {
        if !legacyLead.isEmpty {
            Text(legacyLead).font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                .frame(maxWidth: 350 * scale, alignment: .leading)
        }
        if !legacyItems.isEmpty {
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 6 * scale) {
                    CourseStrokeIcon(paths: [CourseFramePaths.doc], color: theme, size: 14 * scale, strokeUnits: 14)
                    Text(legacyListTitle).font(.system(size: 16 * scale, weight: .bold)).foregroundStyle(theme)
                }
                .padding(.bottom, 10 * scale)
                ForEach(Array(legacyItems.enumerated()), id: \.element.index) { i, item in
                    let last = i == legacyItems.count - 1
                    HStack(alignment: .top, spacing: 10 * scale) {
                        VStack(spacing: 0) {
                            Text("\(item.index)").font(.system(size: 12 * scale, weight: .bold)).foregroundStyle(.white)
                                .frame(width: 24 * scale, height: 24 * scale)
                                .background(Circle().fill(theme))
                            if !last {
                                Rectangle().fill(Color(red: 217/255, green: 212/255, blue: 247/255)).frame(width: 2 * scale).frame(maxHeight: .infinity)
                            }
                        }
                        .frame(width: 24 * scale)
                        VStack(alignment: .leading, spacing: 4 * scale) {
                            Text(item.title).font(.system(size: 14 * scale, weight: .bold)).underline().foregroundStyle(QlutchDarkTheme.ink(ink))
                            Text(item.body).font(.system(size: 13 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                        }
                        .padding(.top, 1)
                        .padding(.bottom, last ? 0 : 14 * scale)
                        Spacer(minLength: 0)
                    }
                    .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(EdgeInsets(top: 14 * scale, leading: 14 * scale, bottom: 16 * scale, trailing: 14 * scale))
            .background(RoundedRectangle(cornerRadius: 16 * scale).fill(Color(red: 245/255, green: 243/255, blue: 255/255)))
            .frame(maxWidth: 350 * scale, alignment: .leading)
        }
        if !legacyClosing.isEmpty {
            Text(legacyClosing).font(.system(size: 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                .frame(maxWidth: 350 * scale, alignment: .leading)
        }
    }

    @ViewBuilder
    private func blockView(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        switch block.type {
        case "knowledge_point":
            knowledgePointText(block)
        case "case":
            caseBlock(block)
        case "process":
            processBlock(block)
        case "objective":
            objectiveBlock(block)
        case "definition":
            definitionBlock(block)
        case "cause":
            tintedTextModule(
                title: CourseExplainContentLogic.displayTitle(type: "cause", title: block.title),
                body: block.text,
                accent: Color(red: 194/255, green: 65/255, blue: 12/255),
                background: Color(red: 255/255, green: 247/255, blue: 237/255),
                icon: .arrowElbowDownRight
            )
        case "worked_example":
            borderedTextModule(
                title: CourseExplainContentLogic.displayTitle(type: "worked_example", title: block.title),
                body: block.text,
                accent: Color(red: 29/255, green: 78/255, blue: 216/255),
                border: Color(red: 147/255, green: 197/255, blue: 253/255),
                icon: .pencilSimple
            )
        case "comparison":
            comparisonBlock(block)
        case "misconception":
            tintedTextModule(
                title: CourseExplainContentLogic.displayTitle(type: "misconception", title: block.title),
                body: block.text,
                accent: Color(red: 220/255, green: 38/255, blue: 38/255),
                background: Color(red: 254/255, green: 242/255, blue: 242/255),
                icon: .warningCircle
            )
        case "analogy":
            tintedTextModule(
                title: "类比",
                body: block.text,
                accent: Color(red: 161/255, green: 98/255, blue: 7/255),
                background: Color(red: 255/255, green: 251/255, blue: 235/255),
                icon: .quotes
            )
        case "summary":
            tintedTextModule(
                title: "小结",
                body: block.text,
                accent: Color(red: 21/255, green: 128/255, blue: 61/255),
                background: Color(red: 240/255, green: 253/255, blue: 244/255),
                icon: .checks
            )
        default:
            unknownBlock(block)
        }
    }

    private func knowledgePointText(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        let text = block.text.isEmpty ? block.title : block.text
        var attributed = AttributedString(text)
        attributed.font = .system(size: 17 * scale, weight: .regular)
        for frag in block.underlines where !frag.isEmpty {
            if let range = attributed.range(of: frag) {
                attributed[range].font = .system(size: 17 * scale, weight: .bold)
                attributed[range].underlineStyle = .single
            }
        }
        return Text(attributed)
            .foregroundStyle(QlutchDarkTheme.ink(ink))
            .lineSpacing(14 * scale)
            .frame(maxWidth: 350 * scale, alignment: .leading)
    }

    private func caseBlock(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        let caseBlue = Color(red: 37/255, green: 99/255, blue: 235/255)
        let caseBg = Color(red: 239/255, green: 246/255, blue: 255/255)
        return VStack(alignment: .leading, spacing: 8 * scale) {
            HStack(spacing: 10 * scale) {
                moduleIconCircle(caseBlue, .bookOpen)
                Text(CourseExplainContentLogic.displayTitle(type: "case", title: block.title))
                    .font(.system(size: 19 * scale, weight: .bold))
                    .foregroundStyle(caseBlue)
                    .lineSpacing(9 * scale)
            }
            if !block.text.isEmpty {
                Text(block.text)
                    .font(.system(size: 17 * scale))
                    .foregroundStyle(QlutchDarkTheme.ink(ink))
                    .lineSpacing(13 * scale)
                    .padding(.leading, 40 * scale)
            }
            ForEach(Array(block.items.enumerated()), id: \.offset) { _, item in
                VStack(alignment: .leading, spacing: 2 * scale) {
                    Text(item.title).font(.system(size: 17 * scale, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                    if !item.body.isEmpty {
                        Text(item.body).font(.system(size: 15 * scale)).foregroundStyle(muted)
                    }
                }
                .padding(.leading, 40 * scale)
            }
        }
        .padding(EdgeInsets(top: 18 * scale, leading: 18 * scale, bottom: 20 * scale, trailing: 18 * scale))
        .frame(maxWidth: 350 * scale, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 22 * scale).fill(caseBg))
    }

    private func processBlock(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        let processPurple = Color(red: 124/255, green: 58/255, blue: 237/255)
        let processBg = Color(red: 245/255, green: 243/255, blue: 255/255)
        let processLine = Color(red: 221/255, green: 214/255, blue: 254/255)
        return VStack(alignment: .leading, spacing: 10 * scale) {
            if !block.title.isEmpty {
                HStack(spacing: 10 * scale) {
                    moduleIconCircle(processPurple, .listNumbers)
                    Text(block.title)
                        .font(.system(size: 19 * scale, weight: .bold))
                        .foregroundStyle(processPurple)
                        .lineSpacing(9 * scale)
                }
            }
            if !block.text.isEmpty {
                Text(block.text).font(.system(size: 17 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(12 * scale)
            }
            ForEach(Array(block.items.enumerated()), id: \.offset) { idx, item in
                let last = idx == block.items.count - 1
                HStack(alignment: .top, spacing: 14 * scale) {
                    VStack(spacing: 0) {
                        Text("\(idx + 1)")
                            .font(.system(size: 14 * scale, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 28 * scale, height: 28 * scale)
                            .background(Circle().fill(processPurple))
                        if !last {
                            Rectangle().fill(processLine).frame(width: 2 * scale, height: 36 * scale)
                        }
                    }
                    .frame(width: 28 * scale)
                    VStack(alignment: .leading, spacing: 4 * scale) {
                        Text(item.title.isEmpty ? item.body : item.title)
                            .font(.system(size: 17 * scale, weight: .bold))
                            .underline()
                            .foregroundStyle(QlutchDarkTheme.ink(ink))
                            .lineSpacing(12 * scale)
                        if !item.title.isEmpty && !item.body.isEmpty {
                            Text(item.body).font(.system(size: 17 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(12 * scale)
                        }
                    }
                    .padding(.bottom, last ? 0 : 14 * scale)
                    Spacer(minLength: 0)
                }
            }
        }
        .padding(EdgeInsets(top: 18 * scale, leading: 18 * scale, bottom: 20 * scale, trailing: 18 * scale))
        .frame(maxWidth: 350 * scale, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 22 * scale).fill(processBg))
    }

    private func objectiveBlock(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        let accent = Color(red: 124/255, green: 58/255, blue: 237/255)
        let body = block.text.isEmpty ? block.title : block.text
        return VStack(alignment: .leading, spacing: 8 * scale) {
            HStack(spacing: 10 * scale) {
                moduleIconCircle(accent, .target)
                Text("本步目标").font(.system(size: 16 * scale, weight: .bold)).foregroundStyle(accent)
            }
            if !body.isEmpty {
                Text(body).font(.system(size: 17 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(14 * scale)
            }
        }
        .frame(maxWidth: 350 * scale, alignment: .leading)
    }

    private func definitionBlock(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        let border = Color(red: 228/255, green: 232/255, blue: 245/255)
        let iconBg = Color(red: 51/255, green: 65/255, blue: 85/255)
        return VStack(alignment: .leading, spacing: 2 * scale) {
            Text("定义")
                .font(.system(size: 13 * scale, weight: .medium))
                .foregroundStyle(QlutchDarkTheme.muted(Color(red: 100/255, green: 116/255, blue: 139/255)))
                .padding(.leading, 40 * scale)
            HStack(spacing: 10 * scale) {
                moduleIconCircle(iconBg, .bookBookmark)
                if !block.title.isEmpty {
                    Text(block.title).font(.system(size: 19 * scale, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                }
            }
            if !block.text.isEmpty {
                Text(block.text)
                    .font(.system(size: 17 * scale))
                    .foregroundStyle(QlutchDarkTheme.ink(ink))
                    .lineSpacing(13 * scale)
                    .padding(.leading, 40 * scale)
                    .padding(.top, 6 * scale)
            }
        }
        .padding(EdgeInsets(top: 16 * scale, leading: 18 * scale, bottom: 18 * scale, trailing: 18 * scale))
        .frame(maxWidth: 350 * scale, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 22 * scale)
                .fill(QlutchDarkTheme.surface(Color.white))
                .overlay(RoundedRectangle(cornerRadius: 22 * scale).stroke(border, lineWidth: 1.5 * scale))
        )
    }

    private func tintedTextModule(title: String, body: String, accent: Color, background: Color, icon: PhosphorIcon) -> some View {
        VStack(alignment: .leading, spacing: 8 * scale) {
            HStack(spacing: 10 * scale) {
                moduleIconCircle(accent, icon)
                if !title.isEmpty {
                    Text(title).font(.system(size: 19 * scale, weight: .bold)).foregroundStyle(accent)
                }
            }
            if !body.isEmpty {
                Text(body)
                    .font(.system(size: 17 * scale))
                    .foregroundStyle(QlutchDarkTheme.ink(ink))
                    .lineSpacing(13 * scale)
                    .padding(.leading, 40 * scale)
            }
        }
        .padding(EdgeInsets(top: 18 * scale, leading: 18 * scale, bottom: 20 * scale, trailing: 18 * scale))
        .frame(maxWidth: 350 * scale, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 22 * scale).fill(background))
    }

    private func borderedTextModule(title: String, body: String, accent: Color, border: Color, icon: PhosphorIcon) -> some View {
        VStack(alignment: .leading, spacing: 8 * scale) {
            HStack(spacing: 10 * scale) {
                moduleIconCircle(accent, icon)
                if !title.isEmpty {
                    Text(title).font(.system(size: 19 * scale, weight: .bold)).foregroundStyle(accent)
                }
            }
            if !body.isEmpty {
                Text(body)
                    .font(.system(size: 17 * scale))
                    .foregroundStyle(QlutchDarkTheme.ink(ink))
                    .lineSpacing(13 * scale)
                    .padding(.leading, 40 * scale)
            }
        }
        .padding(EdgeInsets(top: 18 * scale, leading: 18 * scale, bottom: 20 * scale, trailing: 18 * scale))
        .frame(maxWidth: 350 * scale, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 22 * scale)
                .fill(QlutchDarkTheme.surface(Color.white))
                .overlay(RoundedRectangle(cornerRadius: 22 * scale).stroke(border, lineWidth: 1.5 * scale))
        )
    }

    private func comparisonBlock(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        let accent = Color(red: 67/255, green: 56/255, blue: 202/255)
        let bg = Color(red: 238/255, green: 242/255, blue: 255/255)
        let columns = CourseExplainContentLogic.comparisonColumns(block.items)
        let diff = block.text.hasPrefix("差别：") || block.text.hasPrefix("差别:")
            ? String(block.text.drop(while: { $0 != "：" && $0 != ":" }).dropFirst())
            : block.text
        return VStack(alignment: .leading, spacing: 14 * scale) {
            HStack(spacing: 10 * scale) {
                moduleIconCircle(accent, .columns)
                Text(CourseExplainContentLogic.displayTitle(type: "comparison", title: block.title))
                    .font(.system(size: 19 * scale, weight: .bold))
                    .foregroundStyle(accent)
            }
            .padding(.horizontal, 2 * scale)
            if !columns.isEmpty {
                HStack(alignment: .top, spacing: 10 * scale) {
                    ForEach(Array(columns.enumerated()), id: \.offset) { _, item in
                        VStack(alignment: .leading, spacing: 4 * scale) {
                            if !item.title.isEmpty {
                                Text(item.title).font(.system(size: 16 * scale, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(ink))
                            }
                            if !item.body.isEmpty {
                                Text(item.body).font(.system(size: 15 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(9 * scale)
                            }
                        }
                        .padding(EdgeInsets(top: 12 * scale, leading: 12 * scale, bottom: 14 * scale, trailing: 12 * scale))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(RoundedRectangle(cornerRadius: 16 * scale).fill(QlutchDarkTheme.surface(Color.white)))
                    }
                }
            }
            if !block.text.isEmpty {
                (Text("差别：").font(.system(size: 17 * scale, weight: .bold)) + Text(diff).font(.system(size: 17 * scale)))
                    .foregroundStyle(QlutchDarkTheme.ink(ink))
                    .lineSpacing(13 * scale)
                    .padding(.horizontal, 2 * scale)
            }
        }
        .padding(.horizontal, 16 * scale)
        .padding(.vertical, 18 * scale)
        .frame(maxWidth: 350 * scale, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 22 * scale).fill(bg))
    }

    @ViewBuilder
    private func unknownBlock(_ block: CourseRemote.ExplainBlockPayload) -> some View {
        let text = block.text.isEmpty ? block.title : block.text
        if !text.isEmpty {
            Text(text).font(.system(size: 15 * scale)).foregroundStyle(QlutchDarkTheme.ink(ink)).lineSpacing(3 * scale)
                .frame(maxWidth: 350 * scale, alignment: .leading)
        }
        ForEach(Array(block.items.enumerated()), id: \.offset) { _, item in
            VStack(alignment: .leading, spacing: 4 * scale) {
                Text(item.title).font(.system(size: 15 * scale, weight: .semibold)).underline().foregroundStyle(QlutchDarkTheme.ink(ink))
                if !item.body.isEmpty {
                    Text(item.body).font(.system(size: 14 * scale)).foregroundStyle(muted)
                }
            }
            .frame(maxWidth: 350 * scale, alignment: .leading)
        }
    }

    private func moduleIconCircle(_ background: Color, _ icon: PhosphorIcon) -> some View {
        ZStack {
            Circle().fill(background).frame(width: 30 * scale, height: 30 * scale)
            PhosphorMark(icon: icon, tint: .white)
                .frame(width: 18 * scale, height: 18 * scale)
        }
    }
}
