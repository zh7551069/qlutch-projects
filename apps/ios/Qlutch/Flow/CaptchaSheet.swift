import SwiftUI
import UIKit

/// Failure copy sits under the field. The wording is an unlocked default:
/// the server message when it sent one, otherwise a short local line.
func captchaFailureLine(code: String, serverMessage: String) -> String {
    if !serverMessage.isEmpty { return serverMessage }
    switch code {
    case "AUTH_CAPTCHA_INVALID": return "图形验证不正确"
    case "AUTH_CAPTCHA_EXPIRED": return "图形验证已失效"
    case "AUTH_CAPTCHA_MAX_ATTEMPTS": return "图形验证次数已用尽"
    case "VALIDATION_CAPTCHA_REQUIRED": return "请先完成图形验证"
    case "RATE_LIMITED": return "操作过于频繁"
    default: return "没有通过验证"
    }
}

struct CaptchaSheet: View {
    let api: IdentityClient
    let region: String
    let phone: String
    let purpose: String
    let locale: String
    let onDismiss: () -> Void
    let onSuccess: (OtpSendResponse) -> Void
    let onAccountMissing: () -> Void
    let onAccountExists: () -> Void

    @State private var captchaId = ""
    @State private var image: UIImage?
    @State private var answer = ""
    @State private var message = ""
    @State private var loading = true
    @State private var busy = false
    @State private var reload = 0
    @State private var keyboardOverlap: CGFloat = 0
    @FocusState private var focused: Bool

    private let field = Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)
    private let placeholder = Color(red: 135 / 255, green: 148 / 255, blue: 166 / 255)
    private let errorColor = Color(red: 220 / 255, green: 38 / 255, blue: 38 / 255)

    var body: some View {
        PublicSheet(
            onDismiss: { if !busy { onDismiss() } },
            onClose: { if !busy { onDismiss() } },
            topRadius: 26,
            bottomInset: keyboardOverlap,
            title: AnyView(
                Text("安全验证")
                    .font(qlutchFont("NotoSansSC-SemiBold", 17))
                    .foregroundStyle(QlutchTone.ink)
                    .frame(maxWidth: .infinity, alignment: .center)
            )
        ) {
            VStack(spacing: 0) {
                Text("为避免频繁发送短信，请先完成图形验证")
                    .font(qlutchFont("NotoSansSC-Regular", 14))
                    .foregroundStyle(QlutchTone.slate)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity, minHeight: 20)
                    .padding(.top, 8)
                HStack(spacing: 8) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 12)
                            .fill(QlutchTone.white)
                            .overlay(RoundedRectangle(cornerRadius: 12).stroke(QlutchTone.line, lineWidth: 1))
                        if let image {
                            Image(uiImage: image)
                                .resizable()
                                .scaledToFill()
                                .frame(width: 168, height: 52)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                    }
                    .frame(width: 168, height: 52)
                    Button {
                        guard !busy, !loading else { return }
                        message = ""
                        loading = true
                        reload += 1
                    } label: {
                        HStack(spacing: 6) {
                            RefreshGlyph()
                            Text("换一张")
                                .font(qlutchFont("NotoSansSC-Medium", 15))
                                .foregroundStyle(QlutchTone.ink)
                        }
                        .frame(width: 99, height: 40)
                        .background(field)
                        .clipShape(Capsule())
                    }
                    .buttonStyle(.plain)
                    .disabled(busy || loading)
                }
                .frame(maxWidth: .infinity)
                .padding(.top, 20)
                TextField(
                    "",
                    text: $answer,
                    prompt: Text("请输入图中字符").foregroundStyle(placeholder)
                )
                .focused($focused)
                .textInputAutocapitalization(.characters)
                .autocorrectionDisabled()
                .font(qlutchFont("NotoSansSC-Regular", 16))
                .foregroundStyle(QlutchTone.ink)
                .padding(.horizontal, 20)
                .frame(height: 50)
                .background(field)
                .clipShape(Capsule())
                .padding(.top, 16)
                .onChange(of: answer) { _, next in
                    let filtered = String(next.filter { $0.isLetter || $0.isNumber }.prefix(8))
                    if filtered != next { answer = filtered }
                    if !next.isEmpty, !message.isEmpty { message = "" }
                }
                if !message.isEmpty {
                    Text(message)
                        .font(qlutchFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(errorColor)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.top, 8)
                }
                Button(action: confirm) {
                    Text("确认")
                        .font(qlutchFont("NotoSansSC-SemiBold", 16))
                        .foregroundStyle(QlutchTone.white)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(busy || loading ? QlutchTone.slate : QlutchTone.ink)
                        .clipShape(Capsule())
                }
                .buttonStyle(.plain)
                .disabled(busy || loading)
                .padding(.top, 16)
            }
        }
        .task(id: reload) { await load() }
        .onAppear { focused = true }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillChangeFrameNotification)) { note in
            guard let frame = note.userInfo?[UIResponder.keyboardFrameEndUserInfoKey] as? CGRect else { return }
            let covered = UIScreen.main.bounds.maxY - frame.minY
            keyboardOverlap = max(0, covered)
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillHideNotification)) { _ in
            keyboardOverlap = 0
        }
    }

    private func load() async {
        loading = true
        let previous = captchaId.isEmpty ? nil : captchaId
        let outcome = await api.challenge(region: region, phone: phone, purpose: purpose, previousCaptchaId: previous)
        loading = false
        switch outcome {
        case .ok(let body):
            captchaId = body.captcha_id
            answer = ""
            if let data = Data(base64Encoded: body.image_base64), let decoded = UIImage(data: data) {
                image = decoded
            } else {
                image = nil
                message = "图形验证加载失败，请换一张"
            }
        case .err(_, let code, let serverMessage):
            message = captchaFailureLine(code: code, serverMessage: serverMessage)
        case .transport:
            message = "网络异常，请重试"
        }
    }

    private func confirm() {
        let typed = answer.trimmingCharacters(in: .whitespacesAndNewlines)
        if typed.isEmpty {
            message = "请输入图中字符"
            return
        }
        if captchaId.isEmpty {
            message = "请先换一张"
            return
        }
        busy = true
        message = ""
        let id = captchaId
        let key = FlowLogic.newIdempotencyKey()
        Task {
            let outcome = await api.send(
                key: key,
                region: region,
                phone: phone,
                purpose: purpose,
                locale: locale,
                captchaId: id,
                captchaAnswer: typed
            )
            await MainActor.run {
                busy = false
                switch outcome {
                case .ok(let body):
                    onSuccess(body)
                case .err(_, let code, let serverMessage):
                    if code == "AUTH_ACCOUNT_NOT_FOUND" {
                        onAccountMissing()
                    } else if code == "AUTH_ACCOUNT_EXISTS" {
                        onAccountExists()
                    } else if code == "RATE_LIMITED" || code == "AUTH_CAPTCHA_EXPIRED" || code == "AUTH_CAPTCHA_MAX_ATTEMPTS" {
                        message = captchaFailureLine(code: code, serverMessage: serverMessage)
                        loading = true
                        reload += 1
                    } else {
                        message = captchaFailureLine(code: code, serverMessage: serverMessage)
                    }
                case .transport:
                    message = "网络异常，请重试"
                }
            }
        }
    }
}

private struct RefreshGlyph: View {
    var body: some View {
        Canvas { context, size in
            var path = Path()
            path.addArc(
                center: CGPoint(x: size.width / 2, y: size.height / 2),
                radius: size.width * 0.34,
                startAngle: .degrees(40),
                endAngle: .degrees(290),
                clockwise: false
            )
            context.stroke(path, with: .color(QlutchTone.ink), style: StrokeStyle(lineWidth: 1.6, lineCap: .round))
            let tip = CGPoint(x: size.width * 0.78, y: size.height * 0.28)
            var arrow = Path()
            arrow.move(to: CGPoint(x: tip.x - 5, y: tip.y - 1))
            arrow.addLine(to: tip)
            arrow.addLine(to: CGPoint(x: tip.x + 1, y: tip.y + 5))
            context.stroke(arrow, with: .color(QlutchTone.ink), style: StrokeStyle(lineWidth: 1.6, lineCap: .round, lineJoin: .round))
        }
        .frame(width: 18, height: 18)
    }
}
