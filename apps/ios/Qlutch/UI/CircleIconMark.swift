import SwiftUI

/// The 11 linear icons from the 03 circle-icon Bridge, drawn in an 18×18 box.
/// Each piece is one Bridge svg placed at its manuscript left/top/width/height.
/// Stroke width stays 1.5 in that svg's viewBox, then the piece scale maps it once.
enum CircleIconKind {
    case Back, Close, Search, Bell, Settings, Edit, Share, More, Menu, Plus, Camera
}

struct CircleIconPiece {
    let left: CGFloat
    let top: CGFloat
    let width: CGFloat
    let height: CGFloat
    let viewWidth: CGFloat
    let viewHeight: CGFloat
    let d: String
}

func circleIconPieces(_ kind: CircleIconKind) -> [CircleIconPiece] {
    switch kind {
        case .Back:
            return [
            CircleIconPiece(left: 5.25, top: 3.38, width: 6.38, height: 11.25, viewWidth: 7.0, viewHeight: 12.0, d: "M5.625 0.75L0.75 5.625L5.625 10.5"),
            ]
        case .Close:
            return [
            CircleIconPiece(left: 3.75, top: 3.75, width: 10.5, height: 10.5, viewWidth: 11.0, viewHeight: 11.0, d: "M0.75 0.75L9.75 9.75"),
            CircleIconPiece(left: 3.75, top: 3.75, width: 10.5, height: 10.5, viewWidth: 11.0, viewHeight: 11.0, d: "M9.75 0.75L0.75 9.75"),
            ]
        case .Search:
            return [
            CircleIconPiece(left: 2.81, top: 2.81, width: 10.88, height: 10.88, viewWidth: 11.0, viewHeight: 11.0, d: "M10.125 5.4375C10.125 8.02633 8.02633 10.125 5.4375 10.125C2.84867 10.125 0.75 8.02633 0.75 5.4375C0.75 2.84867 2.84867 0.75 5.4375 0.75C8.02633 0.75 10.125 2.84867 10.125 5.4375Z"),
            CircleIconPiece(left: 11.55, top: 11.55, width: 4.57, height: 4.57, viewWidth: 5.0, viewHeight: 5.0, d: "M0.75 0.75L3.825 3.825"),
            ]
        case .Bell:
            return [
            CircleIconPiece(left: 2.85, top: 1.8, width: 12.3, height: 10.05, viewWidth: 13.0, viewHeight: 11.0, d: "M1.80001 5.1C1.80001 3.94631 2.25832 2.83987 3.0741 2.02409C3.88988 1.2083 4.99632 0.75 6.15002 0.75C7.30371 0.75 8.41015 1.2083 9.22593 2.02409C10.0417 2.83987 10.5 3.94631 10.5 5.1C10.5 8.25 11.55 9.3 11.55 9.3H0.750015C0.750015 9.3 1.80001 8.25 1.80001 5.1Z"),
            CircleIconPiece(left: 6.75, top: 12.9, width: 4.5, height: 3.0, viewWidth: 5.0, viewHeight: 3.0, d: "M0.75 0.75C0.75 1.14782 0.908036 1.52936 1.18934 1.81066C1.47064 2.09196 1.85218 2.25 2.25 2.25C2.64782 2.25 3.02936 2.09196 3.31066 1.81066C3.59196 1.52936 3.75 1.14782 3.75 0.75"),
            ]
        case .Settings:
            return [
            CircleIconPiece(left: 1.49, top: 0.75, width: 15.03, height: 16.5, viewWidth: 16.0, viewHeight: 17.0, d: "M7.67819 0.75H7.34818C6.95036 0.75 6.56883 0.908035 6.28752 1.18934C6.00622 1.47064 5.84818 1.85218 5.84818 2.25V2.385C5.84792 2.64804 5.77848 2.90639 5.64684 3.13413C5.5152 3.36186 5.32599 3.55098 5.09818 3.6825L4.77569 3.87C4.54766 4.00165 4.28899 4.07096 4.02568 4.07096C3.76238 4.07096 3.50371 4.00165 3.27568 3.87L3.16318 3.81C2.81898 3.61145 2.41006 3.55758 2.02619 3.66023C1.64231 3.76288 1.31485 4.01365 1.11569 4.3575L0.950685 4.6425C0.752132 4.9867 0.698268 5.39562 0.800916 5.7795C0.903564 6.16338 1.15434 6.49084 1.49819 6.69L1.61069 6.765C1.83739 6.89588 2.0259 7.08382 2.15747 7.31012C2.28905 7.53643 2.35911 7.79323 2.36069 8.055V8.4375C2.36173 8.70182 2.29292 8.96171 2.16122 9.19088C2.02951 9.42005 1.83959 9.61034 1.61069 9.7425L1.49819 9.81C1.15434 10.0092 0.903564 10.3366 0.800916 10.7205C0.698268 11.1044 0.752132 11.5133 0.950685 11.8575L1.11569 12.1425C1.31485 12.4863 1.64231 12.7371 2.02619 12.8398C2.41006 12.9424 2.81898 12.8886 3.16318 12.69L3.27568 12.63C3.50371 12.4983 3.76238 12.429 4.02568 12.429C4.28899 12.429 4.54766 12.4983 4.77569 12.63L5.09818 12.8175C5.32599 12.949 5.5152 13.1381 5.64684 13.3659C5.77848 13.5936 5.84792 13.852 5.84818 14.115V14.25C5.84818 14.6478 6.00622 15.0294 6.28752 15.3107C6.56883 15.592 6.95036 15.75 7.34818 15.75H7.67819C8.07601 15.75 8.45754 15.592 8.73885 15.3107C9.02015 15.0294 9.17819 14.6478 9.17819 14.25V14.115C9.17846 13.852 9.24789 13.5936 9.37953 13.3659C9.51117 13.1381 9.70038 12.949 9.92819 12.8175L10.2507 12.63C10.4787 12.4983 10.7374 12.429 11.0007 12.429C11.264 12.429 11.5227 12.4983 11.7507 12.63L11.8632 12.69C12.2074 12.8886 12.6163 12.9424 13.0002 12.8398C13.3841 12.7371 13.7115 12.4863 13.9107 12.1425L14.0757 11.85C14.2742 11.5058 14.3281 11.0969 14.2255 10.713C14.1228 10.3291 13.872 10.0017 13.5282 9.8025L13.4157 9.7425C13.1868 9.61034 12.9969 9.42005 12.8652 9.19088C12.7334 8.96171 12.6646 8.70182 12.6657 8.4375V8.0625C12.6646 7.79818 12.7334 7.53829 12.8652 7.30912C12.9969 7.07995 13.1868 6.88966 13.4157 6.7575L13.5282 6.69C13.872 6.49084 14.1228 6.16338 14.2255 5.7795C14.3281 5.39562 14.2742 4.9867 14.0757 4.6425L13.9107 4.3575C13.7115 4.01365 13.3841 3.76288 13.0002 3.66023C12.6163 3.55758 12.2074 3.61145 11.8632 3.81L11.7507 3.87C11.5227 4.00165 11.264 4.07096 11.0007 4.07096C10.7374 4.07096 10.4787 4.00165 10.2507 3.87L9.92819 3.6825C9.70038 3.55098 9.51117 3.36186 9.37953 3.13413C9.24789 2.90639 9.17846 2.64804 9.17819 2.385V2.25C9.17819 1.85218 9.02015 1.47064 8.73885 1.18934C8.45754 0.908035 8.07601 0.75 7.67819 0.75Z"),
            CircleIconPiece(left: 6.0, top: 6.0, width: 6.0, height: 6.0, viewWidth: 6.0, viewHeight: 6.0, d: "M5.25 3C5.25 4.24264 4.24264 5.25 3 5.25C1.75736 5.25 0.75 4.24264 0.75 3C0.75 1.75736 1.75736 0.75 3 0.75C4.24264 0.75 5.25 1.75736 5.25 3Z"),
            ]
        case .Edit:
            return [
            CircleIconPiece(left: 9.15, top: 3.45, width: 5.4, height: 5.4, viewWidth: 6.0, viewHeight: 6.0, d: "M0.75 0.75L4.65 4.65"),
            CircleIconPiece(left: 2.85, top: 1.21, width: 13.94, height: 13.79, viewWidth: 14.0, viewHeight: 14.0, d: "M0.75 12.5907L1.875 8.24068L9 1.11568C9.1119 1 9.24592 0.908017 9.39409 0.845195C9.54226 0.782374 9.70156 0.75 9.8625 0.75C10.0234 0.75 10.1827 0.782374 10.3309 0.845195C10.4791 0.908017 10.6131 1 10.725 1.11568L12.825 3.21568C12.9407 3.32757 13.0327 3.4616 13.0955 3.60977C13.1583 3.75794 13.1907 3.91724 13.1907 4.07818C13.1907 4.23912 13.1583 4.39841 13.0955 4.54659C13.0327 4.69476 12.9407 4.82878 12.825 4.94068L5.85 11.9157L1.5 13.0407L0.75 12.2907V12.5907Z"),
            CircleIconPiece(left: 8.77, top: 3.82, width: 5.4, height: 5.4, viewWidth: 6.0, viewHeight: 6.0, d: "M0.75 0.75L4.65 4.65"),
            ]
        case .Share:
            return [
            CircleIconPiece(left: 8.25, top: 3.0, width: 1.5, height: 8.63, viewWidth: 2.0, viewHeight: 9.0, d: "M0.75 7.875V0.75"),
            CircleIconPiece(left: 5.4, top: 2.63, width: 7.2, height: 4.27, viewWidth: 8.0, viewHeight: 5.0, d: "M0.75 3.525L3.6 0.75L6.45 3.525"),
            CircleIconPiece(left: 3.75, top: 9.15, width: 10.5, height: 5.85, viewWidth: 11.0, viewHeight: 6.0, d: "M0.75 0.75V3.975C0.75 4.27337 0.868526 4.55952 1.0795 4.7705C1.29048 4.98147 1.57663 5.1 1.875 5.1H8.625C8.92337 5.1 9.20952 4.98147 9.42049 4.7705C9.63147 4.55952 9.75 4.27337 9.75 3.975V0.75"),
            ]
        case .More:
            return [
            CircleIconPiece(left: 8.25, top: 4.13, width: 1.5, height: 1.51, viewWidth: 2.0, viewHeight: 2.0, d: "M0.75 0.75V0.7575"),
            CircleIconPiece(left: 8.25, top: 8.25, width: 1.5, height: 1.51, viewWidth: 2.0, viewHeight: 2.0, d: "M0.75 0.75V0.7575"),
            CircleIconPiece(left: 8.25, top: 12.38, width: 1.5, height: 1.51, viewWidth: 2.0, viewHeight: 2.0, d: "M0.75 0.75V0.7575"),
            ]
        case .Menu:
            return [
            CircleIconPiece(left: 3.0, top: 4.5, width: 12.0, height: 1.5, viewWidth: 12.0, viewHeight: 2.0, d: "M0.75 0.75H11.25"),
            CircleIconPiece(left: 3.0, top: 8.25, width: 12.0, height: 1.5, viewWidth: 12.0, viewHeight: 2.0, d: "M0.75 0.75H11.25"),
            CircleIconPiece(left: 3.0, top: 12.0, width: 12.0, height: 1.5, viewWidth: 12.0, viewHeight: 2.0, d: "M0.75 0.75H11.25"),
            ]
        case .Plus:
            return [
            CircleIconPiece(left: 8.25, top: 3.0, width: 1.5, height: 12.0, viewWidth: 2.0, viewHeight: 12.0, d: "M0.75 0.75V11.25"),
            CircleIconPiece(left: 3.0, top: 8.25, width: 12.0, height: 1.5, viewWidth: 12.0, viewHeight: 2.0, d: "M0.75 0.75H11.25"),
            ]
        case .Camera:
            return [
            CircleIconPiece(left: 2.02, top: 3.3, width: 13.95, height: 11.7, viewWidth: 14.0, viewHeight: 12.0, d: "M4.125 2.1L4.875 0.75H9.075L9.825 2.1H11.85C12.208 2.1 12.5514 2.24223 12.8046 2.49541C13.0578 2.74858 13.2 3.09196 13.2 3.45V9.6C13.2 9.95804 13.0578 10.3014 12.8046 10.5546C12.5514 10.8078 12.208 10.95 11.85 10.95H2.1C1.74196 10.95 1.39858 10.8078 1.14541 10.5546C0.892232 10.3014 0.75 9.95804 0.75 9.6V3.45C0.75 3.09196 0.892232 2.74858 1.14541 2.49541C1.39858 2.24223 1.74196 2.1 2.1 2.1H4.125Z"),
            CircleIconPiece(left: 5.92, top: 6.68, width: 6.15, height: 6.15, viewWidth: 7.0, viewHeight: 7.0, d: "M5.4 3.075C5.4 4.35906 4.35906 5.4 3.075 5.4C1.79094 5.4 0.75 4.35906 0.75 3.075C0.75 1.79094 1.79094 0.75 3.075 0.75C4.35906 0.75 5.4 1.79094 5.4 3.075Z"),
            ]
    }
}

/// Shell text marks that correspond to one of the 11 Bridge icons.
func circleIconKind(for mark: String) -> CircleIconKind? {
    switch mark {
    case "‹": return .Back
    case "×": return .Close
    case "⌕": return .Search
    case "铃": return .Bell
    case "⚙": return .Settings
    case "✎": return .Edit
    case "↗": return .Share
    case "+": return .Plus
    case "⋮": return .More
    default: return nil
    }
}

struct CircleIconMark: View {
    let kind: CircleIconKind
    var tint: Color = PublicTone.ink

    var body: some View {
        Canvas { context, size in
            let unit = min(size.width, size.height) / 18
            for piece in circleIconPieces(kind) {
                var layer = context
                layer.translateBy(x: piece.left * unit, y: piece.top * unit)
                layer.scaleBy(x: piece.width / piece.viewWidth * unit, y: piece.height / piece.viewHeight * unit)
                layer.stroke(
                    circleIconPath(piece.d),
                    with: .color(tint),
                    style: StrokeStyle(lineWidth: 1.5, lineCap: .round, lineJoin: .round)
                )
            }
        }
    }
}

func circleIconDraw(_ context: GraphicsContext, _ kind: CircleIconKind, _ tint: Color, _ size: CGSize) {
    let side = min(size.width, size.height)
    let unit = side / 18
    var layer = context
    layer.translateBy(x: (size.width - side) / 2, y: (size.height - side) / 2)
    for piece in circleIconPieces(kind) {
        var pieceLayer = layer
        pieceLayer.translateBy(x: piece.left * unit, y: piece.top * unit)
        pieceLayer.scaleBy(x: piece.width / piece.viewWidth * unit, y: piece.height / piece.viewHeight * unit)
        pieceLayer.stroke(
            circleIconPath(piece.d),
            with: .color(tint),
            style: StrokeStyle(lineWidth: 1.5, lineCap: .round, lineJoin: .round)
        )
    }
}

func circleIconPath(_ d: String) -> Path {
    var path = Path()
    let tokens = circleIconTokens(d)
    var index = 0
    var cx: CGFloat = 0
    var cy: CGFloat = 0
    var startX: CGFloat = 0
    var startY: CGFloat = 0
    var command: Character = "M"
    func number() -> CGFloat {
        let value = CGFloat(Double(tokens[index]) ?? 0)
        index += 1
        return value
    }
    while index < tokens.count {
        let token = tokens[index]
        if token.count == 1, let letter = token.first, "MLHVCZ".contains(letter) {
            command = letter
            index += 1
            if command == "Z" {
                path.closeSubpath()
                cx = startX
                cy = startY
            }
            continue
        }
        switch command {
        case "M":
            cx = number()
            cy = number()
            startX = cx
            startY = cy
            path.move(to: CGPoint(x: cx, y: cy))
            command = "L"
        case "L":
            cx = number()
            cy = number()
            path.addLine(to: CGPoint(x: cx, y: cy))
        case "H":
            cx = number()
            path.addLine(to: CGPoint(x: cx, y: cy))
        case "V":
            cy = number()
            path.addLine(to: CGPoint(x: cx, y: cy))
        case "C":
            let x1 = number()
            let y1 = number()
            let x2 = number()
            let y2 = number()
            let x = number()
            let y = number()
            path.addCurve(to: CGPoint(x: x, y: y), control1: CGPoint(x: x1, y: y1), control2: CGPoint(x: x2, y: y2))
            cx = x
            cy = y
        default:
            index += 1
        }
    }
    return path
}

func circleIconTokens(_ d: String) -> [String] {
    var out: [String] = []
    var number = ""
    func flush() {
        if !number.isEmpty {
            out.append(number)
            number = ""
        }
    }
    for ch in d {
        if ch == " " || ch == "," || ch == "\n" {
            flush()
        } else if "MLHVCZ".contains(ch) {
            flush()
            out.append(String(ch))
        } else if ch == "-" {
            if number.isEmpty {
                number.append(ch)
            } else {
                flush()
                number.append(ch)
            }
        } else {
            number.append(ch)
        }
    }
    flush()
    return out
}
