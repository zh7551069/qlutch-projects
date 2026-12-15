import SwiftUI
import UIKit

/// Callers convert once: scale = min(contentWidth, 430) / 390, then pass `scale`.
/// These views multiply design pixels by that factor and do not read the screen.
///
/// Written API matches Android `PublicLibrary` / `PublicCards`:
/// CircleIconStyle Default/Ghost, CircleIconButton (iconSize default 18, showEdge default true on Default;
/// Default edge is an inset 1.5 stroke #E6E7E9 with no drop shadow; badge is 8×8 at left 28 top 2,
/// fill #FF3B30 with a white 1.5 stroke),
/// SearchCapsule (width default 318, height Size44 or Size52, showEdge default true; clear control only when text is non-empty;
/// onClear empties the text, onDismiss closes the area; empty caret stays at offset 0 and the placeholder is not the value),
/// SectionTrailing, SectionHeader, ActionButtonType,
/// ActionButton (iconSize default 24, heightPx default 52, showEdge default true on Secondary), ResourceChipKind, ResourceChip,
/// AvatarShape, AvatarSize, PublicAvatar, RankEntryCard, PackLayout, PackOwner,
/// KnowledgePack, ChallengeCard (cta default 开打), EmptyKind, EmptyState,
/// ContinueTone, ContinueLearnCard, TalkTone, RecentTalkCard, ListRowKind,
/// PublicListRow, PageTopBar, RankKind, RankRow, PublicSidebar.

enum PublicTone {
    static let ink = Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255)
    static let muted = Color(red: 91 / 255, green: 97 / 255, blue: 133 / 255)
    static let placeholder = Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255)
    static let white = Color.white
    static let ghost = Color(red: 244 / 255, green: 246 / 255, blue: 251 / 255)
    static let line = Color(red: 228 / 255, green: 232 / 255, blue: 245 / 255)
    static let navy = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
    static let disabledFill = Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255)
    static let badge = Color(red: 222 / 255, green: 41 / 255, blue: 16 / 255)
    static let brand = Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255)
    static let progressTrack = Color(red: 230 / 255, green: 224 / 255, blue: 255 / 255)
    static let xpWash = Color(red: 237 / 255, green: 233 / 255, blue: 254 / 255)
    static let xpInk = Color(red: 91 / 255, green: 75 / 255, blue: 219 / 255)
    static let teal = Color(red: 0 / 255, green: 191 / 255, blue: 166 / 255)
    static let green = Color(red: 34 / 255, green: 197 / 255, blue: 94 / 255)
    static let lemon = Color(red: 244 / 255, green: 196 / 255, blue: 48 / 255)
    static let lavender = Color(red: 237 / 255, green: 233 / 255, blue: 254 / 255)
    static let talkTeal = Color(red: 216 / 255, green: 248 / 255, blue: 243 / 255)
}

enum PublicScale {
    /// Single conversion for callers. Components do not call this.
    static func of(_ contentWidth: CGFloat) -> CGFloat {
        let safe = contentWidth.isFinite && contentWidth > 0 ? contentWidth : 390
        return min(safe, 430) / 390
    }
}

func knowledgePackMeta(_ count: Int) -> String { "\(count) 考点" }

enum PublicRaster: String {
    case coin, gamepad, joystick, sprout
    case egg, flame, star
    case heartRed = "heart-red"
    case faceSad = "face-sad"
    case faceStarEyes = "face-stareyes"
    case flameZero = "flame-zero"
    case studyGroup = "study-group"
    case chatBubbles = "chat-bubbles"
    case histChat = "hist-chat"
    case pack, lion, panda, penguin, monkey, wordmark
    case tiger, elephant, giraffe, zebra, hippo, flamingo
    case shieldBlue = "shield-blue"
    case petEgg = "pet-egg"
    case petDolphin = "pet-dolphin"
    case petDeer = "pet-deer"
    case rocket, trashCan = "trash-can"
    case emptySpiral = "empty-spiral"
    case waveHand = "wave-hand"
    case heart3D = "heart-3d"
}

enum ZooFace {
    static let slugs = ["lion", "tiger", "panda", "elephant", "giraffe", "zebra", "penguin", "monkey", "hippo", "flamingo"]
    static func index(of slug: String?) -> Int? {
        guard let slug else { return nil }
        return slugs.firstIndex(of: slug)
    }
}

struct PublicRasterImage: View {
    let asset: PublicRaster
    var body: some View {
        if let image = publicRasterUIImage(asset.rawValue) {
            Image(uiImage: image).resizable().scaledToFit()
        } else {
            RoundedRectangle(cornerRadius: 8).fill(PublicTone.ghost)
        }
    }
}

struct ZooFaceImage: View {
    let slug: String?
    var body: some View {
        if let index = ZooFace.index(of: slug), let image = bundled("flow_zoo_\(index)", "png") {
            Image(uiImage: image).resizable().scaledToFill()
        } else {
            PublicTone.ghost
        }
    }
}

func publicRasterUIImage(_ name: String) -> UIImage? {
    if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "PublicAssets") {
        return UIImage(contentsOfFile: url.path)
    }
    return UIImage(named: name)
}

enum PublicIcon { case Back, Close, Menu, Plus, Search, Chevron, More, Edit, People, Flame, Settings, Message, Note, Bell, Share, Camera, Refresh, Heart, AddReaction }

/// 动态卡「添加表情」线性图标（figma 动态卡 svgs/1o0l39j + hicedd，18/15 grid，stroke 1.5）。
private let MomentAddArcD =
    "M 16.7183 9.45002 C 16.5819 10.9775 16.0093 12.4335 15.0688 13.6448 C 14.1282 14.8561 12.8594 15.7715 11.4133 16.282 C 9.96719 16.7925 8.40489 16.8767 6.91236 16.5244 C 5.41982 16.1722 4.05998 15.3983 2.99479 14.2951 C 1.9296 13.1919 1.20394 11.8057 0.904251 10.3017 C 0.604561 8.79781 0.743461 7.23932 1.3044 5.81209 C 1.86535 4.38482 2.8247 3.14885 4.06821 2.25139 C 5.31172 1.35392 6.78697 0.832765 8.31829 0.750015"
private let MomentAddFaceD =
    "M 0.750122 11.95 C 1.12882 12.549 1.65292 13.0424 2.27363 13.3843 C 2.89433 13.7263 3.59143 13.9056 4.30013 13.9056 C 5.00873 13.9056 5.70593 13.7263 6.32663 13.3843 C 6.94733 13.0424 7.47143 12.549 7.85013 11.95 M 1.35012 7.75 L 1.36012 7.75 M 6.36013 7.75 L 6.37013 7.75"
private let MomentAddPlusD =
    "M 10.8501 0.75 L 10.8501 6.75 M 7.85013 3.75 L 13.8501 3.75"

let CircleIconEdge = Color(red: 230 / 255, green: 231 / 255, blue: 233 / 255)
let CircleIconBadge = Color(red: 255 / 255, green: 59 / 255, blue: 48 / 255)

struct PublicIconMark: View {
    let icon: PublicIcon
    var tint: Color = PublicTone.ink
    var body: some View {
        Canvas { context, size in
            let s = min(size.width, size.height)
            func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x / 24 * s, y: y / 24 * s) }
            let stroke = StrokeStyle(lineWidth: s * 1.5 / 24, lineCap: .round, lineJoin: .round)
            var path = Path()
            switch icon {
            case .Back:
                path.move(to: p(14.5, 5)); path.addLine(to: p(8, 12)); path.addLine(to: p(14.5, 19))
                context.stroke(path, with: .color(tint), style: stroke)
            case .Close: phosphorFill(context, .x, tint, size)
            case .Menu: phosphorFill(context, .list, tint, size)
            case .Plus: phosphorFill(context, .plus, tint, size)
            case .Search: phosphorFill(context, .magnifyingGlass, tint, size)
            case .Chevron: phosphorFill(context, .caretRight, tint, size)
            case .More: phosphorFill(context, .dotsThreeVertical, tint, size)
            case .Edit:
                path.move(to: p(14, 5)); path.addLine(to: p(19, 10)); path.addLine(to: p(9, 20))
                path.addLine(to: p(4, 20)); path.addLine(to: p(4, 15)); path.closeSubpath()
                context.stroke(path, with: .color(tint), style: stroke)
            case .People: phosphorFill(context, .users, tint, size)
            case .Flame:
                path.move(to: p(12, 3))
                path.addCurve(to: p(16, 15), control1: p(12, 3), control2: p(18.5, 9))
                path.addCurve(to: p(12, 21), control1: p(20, 15), control2: p(18, 21))
                path.addCurve(to: p(8, 14), control1: p(6, 21), control2: p(4.5, 15))
                path.addCurve(to: p(12, 3), control1: p(6, 10), control2: p(12, 3))
                path.closeSubpath()
                context.fill(path, with: .color(tint))
            case .Settings: phosphorFill(context, .gear, tint, size)
            case .Message: phosphorFill(context, .chatCircle, tint, size)
            case .Note: phosphorFill(context, .note, tint, size)
            case .Bell: circleIconDraw(context, .Bell, tint, size)
            case .Share: circleIconDraw(context, .Share, tint, size)
            case .Camera: circleIconDraw(context, .Camera, tint, size)
            case .Refresh: phosphorFill(context, .arrowsClockwise, tint, size)
            case .Heart: phosphorFill(context, .heart, tint, size)
            case .AddReaction:
                let stroke = StrokeStyle(lineWidth: s * 1.95 / 24, lineCap: .round, lineJoin: .round)
                var arcContext = context
                arcContext.translateBy(x: 0.35 * s / 24, y: 0.35 * s / 24)
                arcContext.stroke(phosphorOutline(MomentAddArcD, sx: s * 1.2941 / 24, sy: s * 1.2941 / 24), with: .color(tint), style: stroke)
                var faceContext = context
                faceContext.translateBy(x: 5.82 * s / 24, y: 1.48 * s / 24)
                faceContext.stroke(phosphorOutline(MomentAddFaceD, sx: s * 1.2978 / 24, sy: s * 1.2978 / 24), with: .color(tint), style: stroke)
                var plusContext = context
                plusContext.translateBy(x: 1.77 * s / 24, y: 0.33 * s / 24)
                plusContext.stroke(phosphorOutline(MomentAddPlusD, sx: s * 1.2978 / 24, sy: s * 1.2978 / 24), with: .color(tint), style: stroke)
            }
        }
    }
}

private func phosphorFill(_ context: GraphicsContext, _ icon: PhosphorIcon, _ tint: Color, _ size: CGSize) {
    let side = min(size.width, size.height)
    let scale = side / PhosphorRegular.view
    let path = phosphorOutline(PhosphorRegular.spec(icon), sx: scale, sy: scale)
        .applying(CGAffineTransform(translationX: (size.width - side) / 2, y: (size.height - side) / 2))
    context.fill(path, with: .color(tint))
}

enum CircleIconStyle { case Default, Ghost }

struct CircleIconButton<Icon: View>: View {
    var style: CircleIconStyle = .Default
    var badge = false
    var diameter: CGFloat = 40
    var scale: CGFloat = 1
    var showEdge = true
    var iconSize: CGFloat = 18
    let action: () -> Void
    @ViewBuilder var icon: () -> Icon

    var body: some View {
        let side = diameter * scale
        Button(action: action) {
            ZStack {
                if style == .Default && showEdge {
                    Circle().fill(PublicTone.white)
                        .overlay(Circle().strokeBorder(CircleIconEdge, lineWidth: 1.5 * scale))
                } else if style == .Default {
                    Circle().fill(PublicTone.white)
                } else {
                    Circle().fill(PublicTone.ghost)
                }
                icon().frame(width: iconSize * scale, height: iconSize * scale)
            }
            .frame(width: side, height: side)
            .overlay(alignment: .topLeading) {
                if badge {
                    Circle().fill(CircleIconBadge)
                        .overlay(Circle().strokeBorder(Color.white, lineWidth: 1.5 * scale))
                        .frame(width: 8 * scale, height: 8 * scale)
                        .offset(x: 28 * scale, y: 2 * scale)
                }
            }
        }
        .buttonStyle(.plain)
    }
}

enum SearchCapsuleHeight { case Size44, Size52 }

struct SearchCapsuleMetrics {
    var height: CGFloat
    var radius: CGFloat
    var paddingX: CGFloat
    var icon: CGFloat
    var gap: CGFloat
    var font: CGFloat
    var placeholder: Color
    var placeholderUI: UIColor
    var text: Color
    var iconTint: Color
    var inset: Color
}

func searchCapsuleMetrics(_ height: SearchCapsuleHeight) -> SearchCapsuleMetrics {
    switch height {
    case .Size44:
        return SearchCapsuleMetrics(
            height: 44, radius: 22, paddingX: 20, icon: 17, gap: 11, font: 14,
            placeholder: Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255),
            placeholderUI: UIColor(red: 146 / 255, green: 152 / 255, blue: 188 / 255, alpha: 1),
            text: PublicTone.ink,
            iconTint: PublicTone.ink,
            inset: Color(red: 230 / 255, green: 231 / 255, blue: 233 / 255)
        )
    case .Size52:
        return SearchCapsuleMetrics(
            height: 52, radius: 26, paddingX: 23, icon: 22, gap: 10, font: 14,
            placeholder: Color(red: 110 / 255, green: 123 / 255, blue: 142 / 255),
            placeholderUI: UIColor(red: 110 / 255, green: 123 / 255, blue: 142 / 255, alpha: 1),
            text: PublicTone.ink,
            iconTint: Color(red: 110 / 255, green: 123 / 255, blue: 142 / 255),
            inset: Color(red: 236 / 255, green: 236 / 255, blue: 236 / 255)
        )
    }
}

func searchCapsuleMountsClear(_ showClear: Bool, _ text: String) -> Bool {
    showClear && !text.isEmpty
}

func searchCapsuleMountsDismiss(hasDismiss: Bool, showDismiss: Bool) -> Bool {
    hasDismiss && showDismiss
}

struct SearchClearMark: View {
    var body: some View {
        Canvas { context, size in
            let side = min(size.width, size.height)
            let width = side * 1.4 / 18
            let rect = CGRect(x: width / 2, y: width / 2, width: side - width, height: side - width)
            context.stroke(Path(ellipseIn: rect), with: .color(PublicTone.ink), style: StrokeStyle(lineWidth: width, lineCap: .round))
            let inset = side * 5.2 / 18
            var path = Path()
            path.move(to: CGPoint(x: inset, y: inset))
            path.addLine(to: CGPoint(x: side - inset, y: side - inset))
            path.move(to: CGPoint(x: side - inset, y: inset))
            path.addLine(to: CGPoint(x: inset, y: side - inset))
            context.stroke(path, with: .color(PublicTone.ink), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
    }
}

struct SearchDismissMark: View {
    var body: some View {
        Canvas { context, size in
            let side = min(size.width, size.height)
            let width = side * 1.6 / 15
            let inset = side * 1.2 / 15
            var path = Path()
            path.move(to: CGPoint(x: inset, y: inset))
            path.addLine(to: CGPoint(x: side - inset, y: side - inset))
            path.move(to: CGPoint(x: side - inset, y: inset))
            path.addLine(to: CGPoint(x: inset, y: side - inset))
            context.stroke(path, with: .color(PublicTone.ink), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
    }
}

struct SearchCapsule: View {
    var text: String
    var placeholder: String = ""
    var onChange: (String) -> Void
    var onClear: () -> Void
    var showClear = true
    var scale: CGFloat = 1
    var widthPx: CGFloat = 318
    var showEdge = true
    var onDone: (() -> Void)? = nil
    var onDismiss: (() -> Void)? = nil
    var showDismiss: Bool? = nil
    var height: SearchCapsuleHeight = .Size44

    var body: some View {
        let metrics = searchCapsuleMetrics(height)
        let drawDismiss = searchCapsuleMountsDismiss(hasDismiss: onDismiss != nil, showDismiss: showDismiss ?? true)
        HStack(spacing: 18 * scale) {
            shell(metrics)
            if drawDismiss {
                Button(action: { onDismiss?() }) {
                    SearchDismissMark().frame(width: 15 * scale, height: 15 * scale)
                }
                .buttonStyle(.plain)
            }
        }
    }

    @ViewBuilder
    private func shell(_ metrics: SearchCapsuleMetrics) -> some View {
        let stack = HStack(spacing: metrics.gap * scale) {
            PublicIconMark(icon: .Search, tint: metrics.iconTint)
                .frame(width: metrics.icon * scale, height: metrics.icon * scale)
            SearchCapsuleField(
                text: text,
                placeholder: placeholder,
                fontSize: metrics.font * scale,
                placeholderColor: metrics.placeholderUI,
                onChange: onChange,
                onDone: onDone
            )
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            if searchCapsuleMountsClear(showClear, text) {
                Button(action: onClear) {
                    SearchClearMark().frame(width: 18 * scale, height: 18 * scale)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, metrics.paddingX * scale)
        if height == .Size44 {
            stack
                .frame(width: widthPx * scale, height: 44 * scale)
                .background(PublicTone.white, in: RoundedRectangle(cornerRadius: metrics.radius * scale))
                .overlay {
                    if showEdge {
                        RoundedRectangle(cornerRadius: metrics.radius * scale).strokeBorder(metrics.inset, lineWidth: 1 * scale)
                    }
                }
                .shadow(color: Color(red: 31 / 255, green: 36 / 255, blue: 51 / 255).opacity(0.08), radius: 4 * scale, y: 2 * scale)
        } else {
            stack
                .frame(width: widthPx * scale, height: 52 * scale)
                .background(PublicTone.white, in: RoundedRectangle(cornerRadius: metrics.radius * scale))
                .overlay {
                    if showEdge {
                        RoundedRectangle(cornerRadius: metrics.radius * scale).strokeBorder(metrics.inset, lineWidth: 1 * scale)
                    }
                }
                .shadow(color: Color(red: 31 / 255, green: 36 / 255, blue: 51 / 255).opacity(0.08), radius: 4 * scale, y: 2 * scale)
        }
    }
}

/// Placeholder stays on the field, never as the value. An empty field keeps the caret at the start.
private struct SearchCapsuleField: UIViewRepresentable {
    var text: String
    var placeholder: String
    var fontSize: CGFloat
    var placeholderColor: UIColor = SearchCapsuleInk.placeholder
    var onChange: (String) -> Void
    var onDone: (() -> Void)?

    func makeUIView(context: Context) -> UITextField {
        let field = UITextField()
        field.borderStyle = .none
        field.backgroundColor = .clear
        field.textAlignment = .left
        field.contentVerticalAlignment = .center
        field.tintColor = SearchCapsuleInk.ink
        field.textColor = SearchCapsuleInk.ink
        field.autocorrectionType = .default
        field.setContentHuggingPriority(.defaultLow, for: .horizontal)
        field.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        field.delegate = context.coordinator
        field.addTarget(context.coordinator, action: #selector(Coordinator.changed(_:)), for: .editingChanged)
        apply(text, placeholder: placeholder, fontSize: fontSize, placeholderColor: placeholderColor, onDone: onDone, to: field)
        return field
    }

    func updateUIView(_ field: UITextField, context: Context) {
        context.coordinator.onChange = onChange
        context.coordinator.onDone = onDone
        apply(text, placeholder: placeholder, fontSize: fontSize, placeholderColor: placeholderColor, onDone: onDone, to: field)
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: UITextField, context: Context) -> CGSize? {
        CGSize(
            width: proposal.width ?? UIView.layoutFittingExpandedSize.width,
            height: proposal.height ?? uiView.intrinsicContentSize.height
        )
    }

    func makeCoordinator() -> Coordinator {
        Coordinator(onChange: onChange, onDone: onDone)
    }

    private func apply(_ text: String, placeholder: String, fontSize: CGFloat, placeholderColor: UIColor, onDone: (() -> Void)?, to field: UITextField) {
        let font = UIFont(name: "NotoSansSC-Regular", size: fontSize) ?? .systemFont(ofSize: fontSize)
        field.font = font
        field.returnKeyType = onDone == nil ? .default : .done
        field.attributedPlaceholder = NSAttributedString(
            string: placeholder,
            attributes: [
                .foregroundColor: placeholderColor,
                .font: font,
            ]
        )
        let parentCleared = text.isEmpty
        let idle = !field.isFirstResponder && field.markedTextRange == nil
        if field.text != text && (parentCleared || idle) {
            field.text = text
        }
        if text.isEmpty {
            let start = field.beginningOfDocument
            field.selectedTextRange = field.textRange(from: start, to: start)
        }
    }

    final class Coordinator: NSObject, UITextFieldDelegate {
        var onChange: (String) -> Void
        var onDone: (() -> Void)?

        init(onChange: @escaping (String) -> Void, onDone: (() -> Void)?) {
            self.onChange = onChange
            self.onDone = onDone
        }

        @objc func changed(_ field: UITextField) {
            let next = field.text ?? ""
            if next.isEmpty {
                let start = field.beginningOfDocument
                field.selectedTextRange = field.textRange(from: start, to: start)
            }
            onChange(next)
        }

        func textFieldDidBeginEditing(_ textField: UITextField) {
            guard (textField.text ?? "").isEmpty else { return }
            let start = textField.beginningOfDocument
            textField.selectedTextRange = textField.textRange(from: start, to: start)
        }

        func textFieldShouldReturn(_ textField: UITextField) -> Bool {
            onDone?()
            if onDone != nil { textField.resignFirstResponder() }
            return true
        }
    }
}

private enum SearchCapsuleInk {
    static let ink = UIColor(red: 32 / 255, green: 36 / 255, blue: 74 / 255, alpha: 1)
    static let placeholder = UIColor(red: 146 / 255, green: 152 / 255, blue: 188 / 255, alpha: 1)
}

enum SectionTrailing { case ViewAll, Plus, None }

struct SectionHeader: View {
    let title: String
    var trailing: SectionTrailing = .ViewAll
    var viewAllLabel = "查看全部"
    var onAction: () -> Void = {}
    var scale: CGFloat = 1

    var body: some View {
        HStack {
            Text(title)
                .font(qlutchFont("NotoSansSC-SemiBold", 17 * scale))
                .foregroundStyle(PublicTone.ink)
                .lineLimit(1)
            Spacer(minLength: 8)
            switch trailing {
            case .ViewAll:
                Button(viewAllLabel, action: onAction)
                    .font(qlutchFont("NotoSansSC-Regular", 13 * scale))
                    .foregroundStyle(PublicTone.muted)
                    .buttonStyle(.plain)
            case .Plus:
                Button(action: onAction) {
                    PublicIconMark(icon: .Plus).frame(width: 18 * scale, height: 18 * scale)
                        .frame(width: 28 * scale, height: 28 * scale)
                }
                .buttonStyle(.plain)
            case .None:
                EmptyView()
            }
        }
        .frame(width: 358 * scale, height: 24 * scale)
    }
}

enum ActionButtonType { case Primary, Secondary, Text }

struct ActionButton<Icon: View>: View {
    let type: ActionButtonType
    let label: String
    var enabled = true
    var scale: CGFloat = 1
    var widthPx: CGFloat? = nil
    var showEdge = true
    var iconSize: CGFloat = 24
    var heightPx: CGFloat = 52
    var hugWidth = false
    let action: () -> Void
    let showsIcon: Bool
    @ViewBuilder var icon: () -> Icon

    init(
        type: ActionButtonType,
        label: String,
        enabled: Bool = true,
        scale: CGFloat = 1,
        widthPx: CGFloat? = nil,
        showEdge: Bool = true,
        iconSize: CGFloat = 24,
        heightPx: CGFloat = 52,
        hugWidth: Bool = false,
        action: @escaping () -> Void,
        @ViewBuilder icon: @escaping () -> Icon
    ) {
        self.type = type
        self.label = label
        self.enabled = enabled
        self.scale = scale
        self.widthPx = widthPx
        self.showEdge = showEdge
        self.iconSize = iconSize
        self.heightPx = heightPx
        self.hugWidth = hugWidth
        self.action = action
        self.showsIcon = true
        self.icon = icon
    }

    var body: some View {
        let height = heightPx * scale
        let resolvedWidth: CGFloat? = hugWidth ? nil : (widthPx ?? (type == .Text ? nil : 358))
        let designWidth = resolvedWidth ?? 358
        // Wide buttons keep the 28 inset. A narrow icon button (the home 114 row) uses 12 so the label is not clipped.
        let insetDesign: CGFloat = hugWidth ? 28 : (type == .Text ? 12 : (showsIcon && designWidth < 200 ? 12 : 28))
        Button(action: { if enabled { action() } }) {
            HStack(spacing: 8 * scale) {
                if showsIcon { icon().frame(width: iconSize * scale, height: iconSize * scale) }
                Text(label)
                    .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                    .foregroundStyle(textColor)
                    .lineLimit(1)
            }
            .padding(.horizontal, insetDesign * scale)
            .frame(width: resolvedWidth.map { $0 * scale }, height: height)
            .background(fill, in: Capsule())
            .overlay {
                if type == .Secondary && showEdge {
                    Capsule().stroke(PublicTone.line, lineWidth: 1.5 * scale)
                }
            }
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .shadow(
            color: type == .Primary && enabled ? PublicTone.navy.opacity(0.16) : .clear,
            radius: 10 * scale,
            x: 0,
            y: 8 * scale
        )
    }

    private var fill: Color {
        switch type {
        case .Primary: return enabled ? PublicTone.navy : PublicTone.disabledFill
        case .Secondary: return PublicTone.white
        case .Text: return .clear
        }
    }

    private var textColor: Color {
        if type == .Primary { return PublicTone.white }
        return enabled ? PublicTone.ink : PublicTone.muted
    }
}

extension ActionButton where Icon == EmptyView {
    init(type: ActionButtonType, label: String, enabled: Bool = true, scale: CGFloat = 1, widthPx: CGFloat? = nil, showEdge: Bool = true, iconSize: CGFloat = 24, heightPx: CGFloat = 52, hugWidth: Bool = false, action: @escaping () -> Void) {
        self.type = type
        self.label = label
        self.enabled = enabled
        self.scale = scale
        self.widthPx = widthPx
        self.showEdge = showEdge
        self.iconSize = iconSize
        self.heightPx = heightPx
        self.hugWidth = hugWidth
        self.action = action
        self.showsIcon = false
        self.icon = { EmptyView() }
    }
}

enum ResourceChipKind: String {
    case Friends = "好友"
    case Coins = "金币"
    case Streak = "连续"
    case StreakZero = "连续为零"
    case Egg = "彩蛋"
    case Live = "Live"
    case Score = "战绩"
}

/// Kind stays on the caller's choice. A value of "0" does not switch Streak to StreakZero.
func resourceChipResolvedKind(_ kind: ResourceChipKind, _ value: String) -> ResourceChipKind {
    if value.isEmpty { return kind }
    return kind
}

func resourceChipShowsBadge(_ badge: Bool) -> Bool { badge }

struct ResourceChip<Icon: View>: View {
    let kind: ResourceChipKind
    let value: String
    var badge = false
    var scale: CGFloat = 1
    let action: () -> Void
    @ViewBuilder var icon: () -> Icon

    init(kind: ResourceChipKind, value: String, badge: Bool = false, scale: CGFloat = 1, action: @escaping () -> Void, @ViewBuilder icon: @escaping () -> Icon) {
        self.kind = kind
        self.value = value
        self.badge = badge
        self.scale = scale
        self.action = action
        self.icon = icon
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 4 * scale) {
                icon().frame(width: 24 * scale, height: 24 * scale)
                Text(value)
                    .font(qlutchFont("NotoSansSC-SemiBold", 13 * scale))
                    .foregroundStyle(PublicTone.ink)
                    .lineLimit(1)
            }
            .padding(.leading, 6 * scale)
            .padding(.trailing, 10 * scale)
            .frame(minWidth: 55 * scale, minHeight: 40 * scale)
            .background(PublicTone.white, in: Capsule())
            .overlay(Capsule().stroke(PublicTone.line, lineWidth: 1.5 * scale))
            .shadow(color: PublicTone.navy.opacity(0.04), radius: 0, x: 0, y: 1 * scale)
        }
        .buttonStyle(.plain)
        .overlay(alignment: .topLeading) {
            if resourceChipShowsBadge(badge) { Circle().fill(PublicTone.badge).frame(width: 7 * scale, height: 7 * scale) }
        }
        .accessibilityLabel(resourceChipResolvedKind(kind, value).rawValue + value)
    }
}

extension ResourceChip where Icon == ChipGlyph {
    init(kind: ResourceChipKind, value: String, badge: Bool = false, scale: CGFloat = 1, action: @escaping () -> Void) {
        self.init(kind: kind, value: value, badge: badge, scale: scale, action: action) { ChipGlyph(kind: kind) }
    }
}

struct ChipGlyph: View {
    let kind: ResourceChipKind
    var body: some View {
        switch kind {
        case .Friends: PublicIconMark(icon: .People)
        case .Coins: PublicRasterImage(asset: .coin)
        case .Streak: PublicRasterImage(asset: .flame)
        case .StreakZero: PublicRasterImage(asset: .flameZero)
        case .Egg: PublicRasterImage(asset: .egg)
        case .Live: PublicRasterImage(asset: .joystick)
        case .Score: PublicRasterImage(asset: .star)
        }
    }
}

enum AvatarShape { case Circle, Octagon }
enum AvatarSize: CGFloat { case S40 = 40, S56 = 56, S80 = 80 }

struct Octagon: Shape {
    func path(in rect: CGRect) -> Path {
        let cut = min(rect.width, rect.height) * 0.2929
        var path = Path()
        path.move(to: CGPoint(x: rect.minX + cut, y: rect.minY))
        path.addLine(to: CGPoint(x: rect.maxX - cut, y: rect.minY))
        path.addLine(to: CGPoint(x: rect.maxX, y: rect.minY + cut))
        path.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY - cut))
        path.addLine(to: CGPoint(x: rect.maxX - cut, y: rect.maxY))
        path.addLine(to: CGPoint(x: rect.minX + cut, y: rect.maxY))
        path.addLine(to: CGPoint(x: rect.minX, y: rect.maxY - cut))
        path.addLine(to: CGPoint(x: rect.minX, y: rect.minY + cut))
        path.closeSubpath()
        return path
    }
}

struct PublicAvatar<Face: View>: View {
    var shape: AvatarShape = .Circle
    var size: AvatarSize = .S40
    var badge = false
    var edit = false
    var scale: CGFloat = 1
    var onEdit: () -> Void = {}
    var onClick: (() -> Void)? = nil
    @ViewBuilder var image: () -> Face

    var body: some View {
        let content = size.rawValue * scale
        let outer = content + 8 * scale
        ZStack(alignment: .bottomTrailing) {
            Group {
                if shape == .Circle {
                    image().frame(width: content, height: content).clipShape(Circle())
                } else {
                    image().frame(width: content, height: content).clipShape(Octagon())
                }
            }
            .frame(width: outer, height: outer)
            .contentShape(Rectangle())
            .onTapGesture { onClick?() }
            if badge {
                Circle().fill(PublicTone.badge)
                    .frame(width: 10 * scale, height: 12 * scale)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
            }
            if edit {
                Button(action: onEdit) {
                    PublicIconMark(icon: .Edit).frame(width: 12 * scale, height: 12 * scale)
                        .frame(width: 22 * scale, height: 22 * scale)
                        .background(PublicTone.white, in: Circle())
                        .overlay(Circle().stroke(PublicTone.line, lineWidth: 1.5 * scale))
                }
                .buttonStyle(.plain)
            }
        }
        .frame(width: outer, height: outer)
    }
}
