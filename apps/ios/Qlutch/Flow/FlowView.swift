import SwiftUI
import PhotosUI
import UIKit
import Contacts
import UserNotifications
import CoreLocation
import AVFoundation
import UniformTypeIdentifiers

struct FlowView: View {
    let purpose: String
    let onHome: (String) -> Void
    let onLeave: () -> Void

    @State private var route: FlowRoute = .auth
    @State private var stack: [FlowRoute] = []
    @State private var mode: String
    @State private var region = FlowLogic.regionMainland
    @State private var locale = FlowLogic.localeHans
    @State private var phone = ""
    @State private var code = ""
    @State private var hint: String?
    @State private var nickname = ""
    @State private var avatarCenter = 0
    @State private var avatarChosen = false
    @State private var avatarDrag: CGFloat = 0
    @State private var gestureBase: CGFloat? = nil
    @State private var settleToken = 0
    @State private var selected = ""
    @State private var notes = "光合作用：绿色植物利用光能，把二氧化碳和水变成有机物，并放出氧气。\n这是本章要掌握的核心过程。"
    @State private var contacts = false
    @State private var notices = true
    @State private var askingPermission = false
    @State private var contactAccess = ContactAccess()
    @State private var permissionsSeen = false
    @State private var bearer = ""
    @State private var error = ""
    @State private var busy = false
    @State private var sheet = ""
    @State private var captcha: CaptchaGate?
    @State private var captchaLoading = false
    @State private var authTabWidths: [String: CGFloat] = [:]
    @State private var search = ""
    @State private var waitStart: Date?
    @State private var releasedHome = false
    @State private var waitEntry = 0
    @State private var jobId = ""
    @State private var packId = ""
    @State private var materialId = ""
    @State private var showAiChat = false
    @State private var aiChatPhotos: [URL] = []
    @State private var showCamera = false
    @State private var draftPhotos: [FlowDraftPhoto] = []
    @State private var draftSerial = 0
    @State private var showPackAlbum = false
    @State private var packAlbumItem: PhotosPickerItem? = nil
    @State private var waitRetryable = false
    @State private var waitFailed = false
    @State private var waitMessage = ""
    @State private var otpFocused = false
    @State private var showImporter = false
    @StateObject private var location = LocationAsk()
    @ObservedObject private var toasts = TopToastCenter.shared

    private let api = IdentityClient()

    init(purpose: String, onHome: @escaping (String) -> Void, onLeave: @escaping () -> Void) {
        self.purpose = purpose
        self.onHome = onHome
        self.onLeave = onLeave
        _mode = State(initialValue: purpose)
    }

    var body: some View {
        ZStack {
            QlutchTone.page.ignoresSafeArea()
            VStack(spacing: 0) {
                screen
            }
            .frame(maxWidth: 390)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            if sheet == "region" { regionSheet }
            if sheet == "language" { languageSheet }
            if sheet == "environment", route == .auth { environmentSheet }
            if let gate = captcha {
                CaptchaSheet(
                    api: api,
                    region: region,
                    phone: phone,
                    purpose: gate.purpose,
                    locale: locale,
                    onDismiss: { captcha = nil },
                    onSuccess: { body in
                        captcha = nil
                        hint = body.destination_hint
                        code = ""
                        error = ""
                        if gate.pushOtp { push(.otp) }
                    },
                    onAccountMissing: {
                        captcha = nil
                        push(.noAccount)
                    },
                    onAccountExists: {
                        captcha = nil
                        mode = FlowLogic.purposeLogin
                    },
                    onLoadingChange: { captchaLoading = $0 }
                )
                .ignoresSafeArea(.keyboard)
            }
        }
        .onAppear {
            TopToastCenter.shared.anchor = route == .auth ? .statusBar : .topBar
        }
        .onChange(of: route) { _, next in
            if next != .auth, sheet == "environment" { sheet = "" }
            TopToastCenter.shared.anchor = next == .auth ? .statusBar : .topBar
        }
        .onDisappear {
            TopToastCenter.shared.anchor = .topBar
        }
        .fileImporter(isPresented: $showImporter, allowedContentTypes: [.item]) { result in
            if case .success(let url) = result {
                let started = url.startAccessingSecurityScopedResource()
                defer { if started { url.stopAccessingSecurityScopedResource() } }
                if let data = try? Data(contentsOf: url) {
                    let type = url.pathExtension.isEmpty ? "application/octet-stream" : mimeType(url.pathExtension)
                    submitMaterial(source: "file", contentType: type, bytes: data, filename: url.lastPathComponent, waitSource: .more)
                }
            }
        }
        .sheet(isPresented: $showCamera) {
            CameraCapture { data in
                showCamera = false
                acceptPackPhoto(data)
            }
        }
        .photosPicker(isPresented: $showPackAlbum, selection: $packAlbumItem, matching: .images)
        .onChange(of: packAlbumItem) { _, item in
            guard let item else { return }
            Task {
                if let data = try? await item.loadTransferable(type: Data.self) {
                    await MainActor.run {
                        acceptPackPhoto(data)
                        packAlbumItem = nil
                    }
                } else {
                    await MainActor.run { packAlbumItem = nil }
                }
            }
        }
        .fullScreenCover(isPresented: $showAiChat) {
            AiChatView(
                fromFlow: true,
                photoURLs: aiChatPhotos,
                onBack: { showAiChat = false },
                onDeletedHome: { showAiChat = false },
                onOpenPack: { packId in
                    showAiChat = false
                    if let url = URL(string: "qlutch://pack/\(packId)") {
                        UIApplication.shared.open(url)
                    }
                },
                onGoHome: {
                    // 注册路径：保存成功后的返回，或确认删除聊天 → 进入首页。
                    showAiChat = false
                    onHome(bearer)
                }
            )
        }
    }

    @ViewBuilder private var screen: some View {
        switch route {
        case .auth: auth
        case .otp: otp
        case .noAccount: noAccount
        case .nickname: nicknameScreen
        case .avatar: avatarScreen
        case .question(let index): question(FlowLogic.question(index))
        case .permissionsContacts: contactsScreen
        case .permissionsLocation: locationScreen
        case .pack: pack
        case .more: more
        case .paste: paste
        case .wait: wait
        case .home: EmptyView()
        }
    }

    private var auth: some View {
        let login = mode == FlowLogic.purposeLogin
        return GeometryReader { proxy in
        ScrollView {
        VStack(spacing: 0) {
            VStack(spacing: 0) {
                bundledImage("wordmark_small", 111, 28).padding(.top, 48 + authLogoClearance(proxy.size.width))
                Text("把课件或教材上传给AI，挖掘知识点生成题卡，每天完成一组题卡或与好友PK抢答题卡，强化知识点记忆")
                    .font(qlutchFont("NotoSansSC-Regular", 13))
                    .foregroundStyle(QlutchTone.footer)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: 358)
                    .padding(.top, 12)
                Text("开始吧！").font(qlutchFont("NotoSansSC-SemiBold", 32)).foregroundStyle(QlutchTone.ink).padding(.top, 20)
                authTabs(login: login)
                    .padding(.top, 32)
                Text(login ? "用手机号登录" : "用手机号注册")
                    .font(qlutchFont("NotoSansSC-Medium", 16))
                    .padding(.top, 36)
                PhoneField(region: region, hongKong: region == FlowLogic.regionHongKong, digits: $phone) {
                    search = ""; sheet = "region"
                }
                .padding(.top, 16)
                PrimaryButton(label: "继续", enabled: FlowLogic.phoneContinueEnabled(phone) && !busy && captcha == nil, loading: captchaLoading) {
                    guard FlowLogic.phoneContinueEnabled(phone), !busy, captcha == nil else { return }
                    captcha = CaptchaGate(purpose: mode, pushOtp: true)
                }
                    .padding(.top, 16)
            }
            .padding(.horizontal, 16)
            Spacer(minLength: 0)
            VStack(spacing: 12) {
                Text("其他方式").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchTone.slate)
                ClosedChannel(label: "使用微信登录", mark: "微") { showClosed() }
                ClosedChannel(label: "使用支付宝登录", mark: "支") { showClosed() }
                LanguageChip(label: locale == FlowLogic.localeHant ? "繁体中文" : "简体中文") {
                    search = ""; sheet = "language"
                }
                .padding(.top, 8)
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 28)
        }
        .frame(width: proxy.size.width, alignment: .top)
        .frame(minHeight: proxy.size.height, alignment: .top)
        }
        .scrollDismissesKeyboard(.never)
        }
        .modifier(EnvironmentTapCatcher { sheet = "environment" })
    }

    private var otp: some View {
        VStack {
            HStack { BackButton { back() }; Spacer() }.padding(.horizontal, 16).padding(.top, 16)
            VStack(spacing: 20) {
                bundledImage("sms_send_on", UIScreen.main.bounds.width / 5, UIScreen.main.bounds.width / 5)
                Text("查看你的短信").font(qlutchFont("NotoSansSC-SemiBold", 32))
                ZStack {
                    OtpCells(code: code)
                    OtpCaptureField(code: $code, focused: otpFocused)
                        .frame(width: 328, height: 56)
                }
                .frame(width: 328, height: 56)
                Text(FlowLogic.sentToLine(hint: hint, region: region, digits: phone))
                    .font(qlutchFont("NotoSansSC-Regular", 14)).foregroundStyle(QlutchTone.slate)
            }
            .padding(.top, 88)
            Spacer()
            VStack(spacing: 16) {
                PrimaryButton(label: "继续", enabled: FlowLogic.otpContinueEnabled(code) && !busy, loading: busy, action: verify)
                SecondaryButton(label: "没有收到验证码", enabled: !busy && captcha == nil, loading: captchaLoading) {
                    guard !busy, captcha == nil else { return }
                    captcha = CaptchaGate(purpose: mode, pushOtp: false)
                }
            }
            .padding(.top, 16)
            .padding(.horizontal, 16).padding(.bottom, 28)
        }
        .onAppear { otpFocused = true }
        .onDisappear { otpFocused = false }
    }

    private var noAccount: some View {
        VStack {
            Spacer()
            Text("该手机号还没有账号").font(qlutchFont("NotoSansSC-SemiBold", 22))
            Text("用 \(region) \(FlowLogic.formatPhone(region: region, digits: phone)) 创建账号，\n或换一种方式登录。")
                .font(qlutchFont("NotoSansSC-Regular", 16))
                .multilineTextAlignment(.center)
                .padding(.top, 12)
            Spacer()
            VStack(spacing: 16) {
                PrimaryButton(label: "创建账号", enabled: !busy && captcha == nil) {
                    guard !busy, captcha == nil else { return }
                    mode = FlowLogic.purposeRegister
                    captcha = CaptchaGate(purpose: FlowLogic.purposeRegister, pushOtp: true)
                }
                SecondaryButton(label: "用其他方式登录") {
                    mode = FlowLogic.purposeLogin
                    route = .auth
                }
            }
            .padding(.horizontal, 16).padding(.bottom, 28)
        }
    }

    private var nicknameScreen: some View {
        VStack(alignment: .leading, spacing: 0) {
            FlowTopBar(step: 1, onBack: back)
            PromptRow(title: "先给自己起个昵称")
            TextField("", text: $nickname)
                .font(qlutchFont("NotoSansSC-Regular", 15))
                .padding(.horizontal, 20)
                .frame(height: 50)
                .background(QlutchTone.white)
                .clipShape(Capsule())
                .overlay(Capsule().stroke(QlutchTone.line, lineWidth: 1))
                .padding(.horizontal, 16)
                .padding(.top, 16)
            PrimaryButton(label: "继续", enabled: FlowLogic.nicknameContinueEnabled(nickname) && !busy) {
                Task { await write(stepId: "nickname", nickname: nickname.trimmingCharacters(in: .whitespacesAndNewlines), answer: nil) }
            }
            .padding(.horizontal, 16).padding(.top, 16)
            Spacer()
        }
    }

    private var avatarScreen: some View {
        VStack(spacing: 0) {
            FlowTopBar(step: 2, onBack: back)
            PromptRow(title: "先选一个头像", subtitle: "让好友一眼认出你")
            Spacer()
            zooSwiper
            VStack(spacing: 6) {
                Text(FlowLogic.zooFaceLabel(avatarCenter))
                    .font(qlutchFont("NotoSansSC-Medium", 16))
                    .foregroundStyle(QlutchTone.ink)
                Text("左右滑动切换")
                    .font(qlutchFont("NotoSansSC-Regular", 13))
                    .foregroundStyle(QlutchTone.slate)
                zooDots
            }
            .padding(.top, 16)
            Spacer()
            PrimaryButton(
                label: "继续",
                enabled: FlowLogic.avatarContinueEnabled(avatarChosen) && !busy,
                fill: QlutchTone.brand
            ) {
                if FlowLogic.avatarContinueEnabled(avatarChosen) && !busy,
                   let slug = FlowLogic.avatarSlug(FlowLogic.zooFaceLabel(avatarCenter)) {
                    Task { await write(stepId: "avatar", nickname: nil, answer: slug) }
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .padding(.bottom, 34)
        }
    }

    private var zooSwiper: some View {
        let stride = AvatarMotion.stride
        let count = FlowLogic.zooFaceCount
        let lower = max(0, avatarCenter - 2)
        let upper = min(count - 1, avatarCenter + 2)
        return ZStack {
            ForEach(lower...upper, id: \.self) { index in
                let distance = CGFloat(index - avatarCenter) * stride + avatarDrag
                let prominence = AvatarMotion.prominence(distance: distance, stride: stride)
                zooFace(index, prominence: prominence)
                    .offset(x: distance)
                    .zIndex(Double(prominence))
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: AvatarMotion.imageSelected + AvatarMotion.ring * 2)
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { value in
                    if gestureBase == nil {
                        settleToken += 1
                        gestureBase = avatarDrag
                    }
                    let raw = (gestureBase ?? 0) + value.translation.width
                    avatarDrag = AvatarMotion.clampDrag(center: avatarCenter, count: count, drag: raw, stride: stride)
                }
                .onEnded { _ in
                    let drag = avatarDrag
                    gestureBase = nil
                    let landed = AvatarMotion.settleIndex(center: avatarCenter, count: count, drag: drag, stride: stride)
                    let target: CGFloat
                    if landed > avatarCenter {
                        target = -stride
                    } else if landed < avatarCenter {
                        target = stride
                    } else {
                        target = 0
                    }
                    settleAvatar(landed: landed, target: target)
                }
        )
    }

    private func settleAvatar(landed: Int, target: CGFloat) {
        settleToken += 1
        let token = settleToken
        let start = avatarDrag
        let began = Date()
        Task { @MainActor in
            let duration = 0.22
            while true {
                if token != settleToken { return }
                let raw = Date().timeIntervalSince(began) / duration
                let t = min(1.0, raw)
                let eased = CGFloat(1 - (1 - t) * (1 - t))
                avatarDrag = start + (target - start) * eased
                if t >= 1 { break }
                try? await Task.sleep(nanoseconds: 16_000_000)
            }
            guard token == settleToken else { return }
            if landed != avatarCenter { avatarCenter = landed }
            avatarChosen = true
            avatarDrag = 0
        }
    }

    private func zooFace(_ index: Int, prominence: CGFloat) -> some View {
        let side = AvatarMotion.imageSize(prominence)
        let ring = AvatarMotion.ringSize(prominence)
        return Group {
            if let image = bundled("flow_zoo_\(index)", "png") {
                Image(uiImage: image).resizable().scaledToFill()
            } else {
                QlutchTone.slot
            }
        }
        .frame(width: side, height: side)
        .clipShape(Circle())
        .padding(ring)
        .background(QlutchTone.white)
        .clipShape(Circle())
        .shadow(color: QlutchTone.ink.opacity(0.12 * prominence), radius: 10 * prominence, y: 8 * prominence)
        .opacity(AvatarMotion.alpha(prominence))
    }

    private var zooDots: some View {
        HStack(spacing: 6) {
            ForEach(0..<FlowLogic.zooFaceCount, id: \.self) { index in
                Circle()
                    .fill(QlutchTone.brand.opacity(index == avatarCenter ? 1 : 0.35))
                    .frame(width: index == avatarCenter ? 8 : 6, height: index == avatarCenter ? 8 : 6)
            }
        }
    }

    private func question(_ step: QuestionStep) -> some View {
        VStack(spacing: 0) {
            FlowTopBar(step: FlowLogic.profileProgress(step.index), onBack: back)
            PromptRow(title: step.title)
            Spacer().frame(height: 152)
            VStack(spacing: 12) {
                ForEach(step.choices, id: \.self) { label in
                    ChoiceRow(label: label, selected: selected == label) {
                        selected = label
                        if step.finishLabel == nil && !busy {
                            Task { await write(stepId: step.stepId, nickname: nil, answer: label) }
                        }
                    }
                }
            }
            .padding(.horizontal, 16)
            Spacer()
            if let finish = step.finishLabel {
                PrimaryButton(label: finish, enabled: !selected.isEmpty && !busy) {
                    Task { await write(stepId: step.stepId, nickname: nil, answer: selected) }
                }
                .padding(.horizontal, 16).padding(.bottom, 34)
            }
        }
    }

    private var contactsScreen: some View {
        VStack(spacing: 0) {
            BackOnlyTopBar(onBack: back)
            PromptRow(title: "先开几个权限", subtitle: "开了学习更顺手，跳过也没问题")
            Spacer()
            bundledImage("perm_contacts", 358, 186)
            permissionCard
            Spacer()
            VStack(spacing: 16) {
                PrimaryButton(label: "开启授权", action: requestChecked)
                SecondaryButton(label: "跳过") { push(.permissionsLocation) }
            }
            .padding(.horizontal, 16).padding(.bottom, 34)
        }
    }

    private var permissionCard: some View {
        VStack(spacing: 0) {
            permLine("开启通讯录", "帮你找到也在用的同学", contacts) { contacts.toggle() }
            Rectangle().fill(QlutchTone.line).frame(height: 1)
            permLine("开启消息通知", "到点提醒你学习，别把计划忘了", notices) { notices.toggle() }
        }
        .background(QlutchTone.white)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).stroke(QlutchTone.line, lineWidth: 1))
        .padding(.horizontal, 16)
        .padding(.top, 28)
    }

    private func permLine(_ title: String, _ body: String, _ checked: Bool, _ toggle: @escaping () -> Void) -> some View {
        HStack(spacing: 12) {
            Text(title.contains("通讯录") ? "人" : "铃")
                .frame(width: 40, height: 40)
                .background(QlutchTone.slot)
                .clipShape(Circle())
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(qlutchFont("NotoSansSC-Medium", 16))
                Text(body).font(qlutchFont("NotoSansSC-Medium", 13)).foregroundStyle(QlutchTone.slate)
            }
            Spacer()
            PermissionCheck(checked: checked, action: toggle)
        }
        .padding(.horizontal, 16)
        .frame(height: 100)
    }

    private var locationScreen: some View {
        VStack(spacing: 0) {
            BackOnlyTopBar(onBack: back)
            PromptRow(title: "找附近的学校或同学", subtitle: "开一下定位就能看到，跳过也没问题")
            Spacer()
            bundledImage("perm_location", 358, 186)
            Text("定位只用来找附近的学校或同学")
                .font(qlutchFont("NotoSansSC-Medium", FlowLogic.locationCaptionSize))
                .foregroundStyle(Color.black)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.horizontal, 16)
                .padding(.top, 8)
            Spacer()
            VStack(spacing: 16) {
                PrimaryButton(label: "开启定位") {
                    location.ask { permissionsSeen = true; push(.pack) }
                }
                SecondaryButton(label: "跳过") { permissionsSeen = true; push(.pack) }
            }
            .padding(.horizontal, 16).padding(.bottom, 34)
        }
    }

    private var pack: some View {
        let canAdd = PhotoQualityCompressor.canAddShot(currentCount: draftPhotos.count)
        return VStack(spacing: 0) {
            BackOnlyTopBar(onBack: back)
            PromptRow(title: "创建第一个知识包", subtitle: "先把一份教材或课件交进来")
            Spacer()
            if draftPhotos.isEmpty {
                VStack(spacing: 16) {
                    ZStack {
                        if let image = bundled("flow_icon_camera", "png") {
                            Image(uiImage: image).resizable().scaledToFit().frame(width: 28, height: 28)
                        }
                    }
                    .frame(width: 64, height: 64)
                    .background(QlutchTone.slot)
                    .clipShape(Circle())
                    Text("拍摄教材或课件")
                        .font(qlutchFont("NotoSansSC-Medium", 16))
                        .foregroundStyle(QlutchTone.ink)
                }
                .frame(width: 358, height: 190)
                .overlay(DropZoneDash())
            } else {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 12) {
                        ForEach(draftPhotos) { shot in
                            ZStack(alignment: .topTrailing) {
                                Image(uiImage: shot.image)
                                    .resizable()
                                    .scaledToFill()
                                    .frame(width: 72, height: 72)
                                    .clipShape(RoundedRectangle(cornerRadius: 12))
                                Button {
                                    draftPhotos.removeAll { $0.id == shot.id }
                                } label: {
                                    Text("×")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundStyle(.white)
                                        .frame(width: 20, height: 20)
                                        .background(Color.black.opacity(0.55))
                                        .clipShape(Circle())
                                }
                                .padding(4)
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                }
            }
            Spacer()
            Text("教材不用于训练模型").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchTone.footer)
            VStack(spacing: 16) {
                if !draftPhotos.isEmpty {
                    PrimaryButton(label: "确认上传") {
                        aiChatPhotos = draftPhotos.map(\.url)
                        showAiChat = true
                    }
                }
                PrimaryButton(label: draftPhotos.isEmpty ? "拍照" : "继续拍照", enabled: canAdd) {
                    guard canAdd else { return }
                    AVCaptureDevice.requestAccess(for: .video) { granted in
                        if granted { DispatchQueue.main.async { showCamera = true } }
                    }
                }
                SecondaryButton(label: "从相册选择", enabled: canAdd) {
                    guard canAdd else { return }
                    showPackAlbum = true
                }
                SecondaryButton(label: "更多导入方式") { push(.more) }
            }
            .padding(.horizontal, 16).padding(.bottom, 34).padding(.top, 12)
        }
    }

    private func acceptPackPhoto(_ data: Data) {
        guard PhotoQualityCompressor.canAddShot(currentCount: draftPhotos.count) else { return }
        let gate = PhotoQualityCompressor.compressOrReject(data)
        guard gate.ok else {
            if gate.reason == .blurry {
                TopToastCenter.shared.showCapsule(AiChatLogic.blurToast)
            }
            return
        }
        draftSerial += 1
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("ai-chat-flow-\(draftSerial).jpg")
        try? gate.bytes.write(to: url)
        let image = UIImage(data: gate.bytes) ?? UIImage()
        draftPhotos.append(FlowDraftPhoto(id: draftSerial, url: url, image: image))
    }

    private var more: some View {
        VStack(spacing: 0) {
                BackOnlyTopBar(onBack: back)
                PromptRow(title: "用其他方式导入", subtitle: "把教材或课件交进来")
                VStack(spacing: 16) {
                    Button { showImporter = true } label: {
                        VStack(spacing: 16) {
                            ZStack {
                                if let image = bundled("flow_icon_upload", "png") {
                                    Image(uiImage: image).resizable().scaledToFit().frame(width: 28, height: 28)
                                }
                            }
                            .frame(width: 64, height: 64)
                            .background(QlutchTone.slot)
                            .clipShape(Circle())
                            VStack(spacing: 4) {
                                Text("上传文件").font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchTone.ink)
                                Text("PDF、PPT、Word、图片或音频").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchTone.footer)
                            }
                        }
                        .frame(width: 358, height: 190)
                        .overlay(DropZoneDash())
                    }
                    .buttonStyle(.plain)
                    HStack(spacing: 12) {
                        Rectangle().fill(QlutchTone.line).frame(height: 1).frame(maxWidth: .infinity)
                        Text("或").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchTone.footer)
                        Rectangle().fill(QlutchTone.line).frame(height: 1).frame(maxWidth: .infinity)
                    }
                    .frame(width: 358)
                    HStack(spacing: 12) {
                        chip("抖音", icon: "flow_icon_douyin", offsetY: 0) { showClosed() }
                        chip("B站", icon: "flow_icon_bilibili", offsetY: 4) { showClosed() }
                    }
                    .frame(width: 358)
                    chip("粘贴笔记", icon: "flow_icon_paste", offsetY: 4) { push(.paste) }.frame(width: 358)
                }
                .padding(.top, 24)
                Spacer()
                let shown = FlowLogic.sourcePageError(error)
                if !shown.isEmpty {
                    Text(shown)
                        .font(qlutchFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(QlutchTone.footer)
                        .padding(.horizontal, 16)
                }
                SecondaryButton(label: "我没有材料", enabled: !busy, action: skipNoMaterial)
                    .padding(.horizontal, 16).padding(.bottom, 34)
        }
    }

    private var paste: some View {
        VStack(spacing: 0) {
            BackOnlyTopBar(onBack: back)
            PromptRow(title: "把笔记粘过来", subtitle: "我会从里面挖掘知识点")
            TextEditor(text: $notes)
                .font(qlutchFont("NotoSansSC-Regular", 15))
                .scrollContentBackground(.hidden)
                .padding(12)
                .frame(height: 220)
                .background(QlutchTone.white)
                .clipShape(RoundedRectangle(cornerRadius: 22))
                .overlay(RoundedRectangle(cornerRadius: 22).stroke(QlutchTone.line, lineWidth: 1))
                .padding(.horizontal, 16)
                .padding(.top, 24)
            Spacer()
            let shown = FlowLogic.sourcePageError(error)
            if !shown.isEmpty {
                Text(shown)
                    .font(qlutchFont("NotoSansSC-Regular", 13))
                    .foregroundStyle(QlutchTone.footer)
            }
            PrimaryButton(label: "继续", enabled: FlowLogic.notesContinueEnabled(notes) && !busy) {
                submitMaterial(source: "paste_note", contentType: "text/plain", bytes: Data(notes.utf8), filename: nil, waitSource: .paste)
            }
                .padding(.horizontal, 16).padding(.bottom, 34)
        }
    }

    private var wait: some View {
        let shown = FlowLogic.sourcePageError(error)
        return VStack(spacing: 0) {
            BackOnlyTopBar(onBack: back)
            if waitFailed {
                PromptRow(title: FlowLogic.waitFailTitle, subtitle: waitMessage)
                Spacer()
                if !shown.isEmpty {
                    Text(shown)
                        .font(qlutchFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(QlutchTone.footer)
                        .padding(.horizontal, 16)
                        .padding(.bottom, 12)
                }
                if waitRetryable {
                    SecondaryButton(label: "再试一次", enabled: !busy, action: retryImport)
                        .padding(.horizontal, 16)
                        .padding(.bottom, 34)
                }
            } else {
                PromptRow(title: FlowLogic.waitTitle, subtitle: FlowLogic.waitCaption)
                Spacer()
                ReadingStage()
                    .id(waitEntry)
                Text(FlowLogic.waitFootnote)
                    .font(qlutchFont("NotoSansSC-Medium", 16))
                    .foregroundStyle(QlutchTone.slate)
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
                if !shown.isEmpty {
                    Text(shown)
                        .font(qlutchFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(QlutchTone.footer)
                        .padding(.top, 12)
                }
                Spacer()
            }
        }
        .onAppear {
            waitStart = Date()
            releasedHome = false
        }
        .onDisappear {
            waitStart = nil
            releasedHome = false
            waitRetryable = false
            waitFailed = false
            waitMessage = ""
        }
        .task(id: waitEntry) {
            guard !jobId.isEmpty else { return }
            while !Task.isCancelled {
                let outcome = await api.getJob(bearer: bearer, jobId: jobId)
                if Task.isCancelled { return }
                guard case .wait = route else { return }
                switch outcome {
                case .ok(let job):
                    if FlowLogic.waitReleasesHome(job.status) {
                        onHome(bearer)
                        return
                    }
                    if FlowLogic.waitFailed(job.status) {
                        waitFailed = true
                        waitRetryable = FlowLogic.waitAllowsRetry(job.status, retryable: job.retryable)
                        waitMessage = FlowLogic.waitFailureMessage(job.status, failureMessage: job.failure_message)
                        error = FlowLogic.sourcePageError(error)
                        return
                    }
                    waitFailed = false
                    waitRetryable = false
                    waitMessage = ""
                    error = ""
                case .err(_, let code, _, _):
                    error = FlowLogic.sourcePageError(code)
                case .transport(let reason):
                    error = reason
                }
                try? await Task.sleep(nanoseconds: UInt64(FlowLogic.jobPollIntervalMillis * 1_000_000))
            }
        }
    }

    private var regionSheet: some View {
        OptionSheet(title: "选择国家或地区", searchHint: "搜索国家或区号", query: $search, onClose: { sheet = "" }) {
            ForEach(FlowLogic.filterRegions(search), id: \.code) { choice in
                Button {
                    region = choice.code
                    sheet = ""
                } label: {
                    HStack {
                        FlagMark(hongKong: choice.code == FlowLogic.regionHongKong, large: true)
                        VStack(alignment: .leading) {
                            Text(choice.name).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchTone.ink)
                            Text(choice.code).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchTone.slate)
                        }
                        Spacer()
                        Image(systemName: region == choice.code ? "largecircle.fill.circle" : "circle")
                    }
                    .padding(.vertical, 12)
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var environmentSheet: some View {
        let current = ApiConfig.environment
        return PublicSheet(
            onDismiss: { sheet = "" },
            onClose: { sheet = "" },
            title: AnyView(
                Text("选择环境")
                    .font(qlutchFont("NotoSansSC-Medium", 17))
                    .foregroundStyle(QlutchTone.ink)
                    .frame(maxWidth: .infinity, alignment: .center)
            )
        ) {
            VStack(spacing: 12) {
                ForEach(ApiConfig.orderedIds, id: \.self) { id in
                    ChoiceRow(label: ApiConfig.label(for: id), selected: id == current) {
                        if id != current {
                            ApiConfig.select(id)
                            bearer = ""
                        }
                        sheet = ""
                    }
                }
            }
        }
    }

    private var languageSheet: some View {
        OptionSheet(title: "选择语言", searchHint: "搜索语言", query: $search, onClose: { sheet = "" }) {
            ForEach(FlowLogic.filterLanguages(search), id: \.locale) { choice in
                Button {
                    locale = choice.locale
                    sheet = ""
                } label: {
                    HStack {
                        Text(choice.label).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchTone.ink)
                        Spacer()
                        Image(systemName: locale == choice.locale ? "largecircle.fill.circle" : "circle")
                    }
                    .padding(.vertical, 16)
                }
                .buttonStyle(.plain)
            }
        }
    }

    /// Selected plate slides. 0.22s easeInOut is an unlocked default.
    private func authTabs(login: Bool) -> some View {
        let selectedWidth = login ? (authTabWidths["登录"] ?? 0) : (authTabWidths["注册"] ?? 0)
        let x = login ? (authTabWidths["注册"] ?? 0) : 0
        return HStack(spacing: 0) {
            authTab("注册", selected: !login) { mode = FlowLogic.purposeRegister }
            authTab("登录", selected: login) { mode = FlowLogic.purposeLogin }
        }
        .background(alignment: .leading) {
            if selectedWidth > 0 {
                RoundedRectangle(cornerRadius: 20, style: .continuous)
                    .fill(QlutchTone.white)
                    .shadow(color: Color.black.opacity(0.08), radius: 2, y: 1)
                    .frame(width: selectedWidth, height: 40)
                    .offset(x: x)
                    .animation(.easeInOut(duration: 0.22), value: login)
            }
        }
        .padding(4)
        .background(QlutchTone.line)
        .clipShape(Capsule())
        .onPreferenceChange(AuthTabWidthKey.self) { authTabWidths = $0 }
    }

    private func authTab(_ label: String, selected: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(qlutchFont("NotoSansSC-Medium", 16))
                .foregroundStyle(selected ? QlutchTone.ink : QlutchTone.slate)
                .padding(.horizontal, 22)
                .frame(height: 40)
                .background(
                    GeometryReader { geo in
                        Color.clear.preference(key: AuthTabWidthKey.self, value: [label: geo.size.width])
                    }
                )
        }
        .buttonStyle(.plain)
    }

    private func chip(_ label: String, icon: String, offsetY: CGFloat, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if let image = bundled(icon, "png") {
                    Image(uiImage: image).resizable().scaledToFit().frame(width: 20, height: 20)
                }
                Text(label)
                    .font(qlutchFont("NotoSansSC-Medium", 16))
                    .foregroundStyle(QlutchTone.ink)
            }
            .frame(maxWidth: .infinity)
            .frame(height: 50)
            .background(QlutchTone.white)
            .clipShape(Capsule())
            .shadow(color: QlutchTone.ink.opacity(0.08), radius: 8, y: offsetY)
        }
        .buttonStyle(.plain)
    }

    private func authLogoClearance(_ width: CGFloat) -> CGFloat {
        let visible = toasts.current != nil && toasts.anchor == .statusBar
        return TopToastLogic.authLogoClearance(
            visible: visible,
            heightDesign: toasts.laidOutHeight,
            scale: TopToastLogic.scale(width)
        )
    }

    private func bundledImage(_ name: String, _ width: CGFloat, _ height: CGFloat) -> some View {
        Group {
            if let image = bundled(name, "png") {
                Image(uiImage: image).resizable().scaledToFit()
            }
        }
        .frame(width: width, height: height)
    }

    private func resetWaitSession() {
        waitStart = nil
        releasedHome = false
        waitRetryable = false
        waitFailed = false
        waitMessage = ""
        jobId = ""
        packId = ""
        materialId = ""
        waitEntry += 1
    }

    private func openWait(source: FlowRoute, job: KnowledgeJob) {
        resetWaitSession()
        jobId = job.job_id
        packId = job.pack_id
        materialId = job.material_id
        push(.wait(source))
    }

    private func push(_ next: FlowRoute) {
        stack.append(route)
        route = next
        error = ""
    }

    private func back() {
        if case .wait = route {
            resetWaitSession()
            error = ""
        }
        if stack.isEmpty { onLeave() } else {
            route = stack.removeLast()
        }
    }

    private func showClosed() {
        TopToastCenter.shared.showCapsule(FlowLogic.toastClosed)
    }

    private func present(code: String, message: String, transport: Bool) {
        if transport {
            TopToastCenter.shared.show(TopToastLogic.transportToast())
            return
        }
        if let signal = TopToastLogic.authToast(code: code, serverMessage: message) {
            TopToastCenter.shared.show(signal)
        }
    }

    private func verify() {
        guard FlowLogic.otpContinueEnabled(code), !busy else { return }
        busy = true
        let key = FlowLogic.newIdempotencyKey()
        Task {
            let outcome = await api.verify(key: key, region: region, phone: phone, purpose: mode, code: code, locale: locale)
            await MainActor.run {
                busy = false
                switch outcome {
                case .ok(let session):
                    TopToastCenter.shared.show(TopToastLogic.loginSuccessToast())
                    bearer = session.access_token
                    // 落盘登录会话（access 15 分钟 + refresh 30 天）：关掉 App 再开直接进首页，access 过期可自动刷新。
                    AuthSession.shared.save(accessToken: session.access_token, refreshToken: session.refresh_token, expiresIn: TimeInterval(session.expires_in))
                    if session.next_step == FlowLogic.nextOnboarding {
                        Task {
                            let state = await api.onboarding(bearer: session.access_token)
                            await MainActor.run {
                                let step = (try? state.okStep()) ?? nil
                                stack = []
                                route = FlowLogic.placeForOnboarding(step)
                            }
                        }
                    } else {
                        follow(session.next_step)
                    }
                case .err(_, let codeName, let message, _):
                    if ["AUTH_OTP_INVALID", "AUTH_OTP_EXPIRED", "AUTH_OTP_MAX_ATTEMPTS"].contains(codeName) { code = "" }
                    present(code: codeName, message: message, transport: false)
                case .transport:
                    present(code: "", message: "", transport: true)
                }
            }
        }
    }

    private func write(stepId: String, nickname: String?, answer: String?) async {
        busy = true
        let outcome = await api.writeOnboarding(bearer: bearer, stepId: stepId, nickname: nickname, answer: answer)
        await MainActor.run {
            busy = false
            switch outcome {
            case .ok(let state):
                selected = ""
                if state.next_step != FlowLogic.nextOnboarding || state.current_step_id == nil {
                    follow(state.next_step)
                } else {
                    push(FlowLogic.placeForOnboarding(state.current_step_id))
                }
            case .err(_, let code, let message, _):
                present(code: code, message: message, transport: false)
            case .transport:
                present(code: "", message: "", transport: true)
            }
        }
    }

    private func submitMaterial(source: String, contentType: String, bytes: Data, filename: String?, waitSource: FlowRoute) {
        guard !busy, !bytes.isEmpty else { return }
        busy = true
        error = ""
        Task {
            let pack = await api.createPack(bearer: bearer)
            guard case .ok(let created) = pack else {
                await MainActor.run { busy = false; error = callError(pack) }
                return
            }
            let upload = await api.createUploadURL(bearer: bearer, packId: created.pack_id, source: source, contentType: contentType, byteSize: bytes.count, filename: filename)
            guard case .ok(let ticket) = upload, let uploadURL = URL(string: ticket.upload_url) else {
                await MainActor.run { busy = false; error = callError(upload) }
                return
            }
            let put = await api.putMaterial(url: uploadURL, method: ticket.upload_method, headers: ticket.upload_headers, bytes: bytes)
            guard case .ok = put else {
                await MainActor.run { busy = false; error = callError(put) }
                return
            }
            let job = await api.createImport(key: FlowLogic.newIdempotencyKey(), bearer: bearer, packId: ticket.pack_id, materialId: ticket.material_id)
            await MainActor.run {
                busy = false
                if case .ok(let createdJob) = job {
                    openWait(source: waitSource, job: createdJob)
                } else {
                    error = callError(job)
                }
            }
        }
    }

    private func retryImport() {
        guard !busy, !packId.isEmpty, !materialId.isEmpty else { return }
        busy = true
        error = ""
        let key = FlowLogic.newIdempotencyKey()
        Task {
            let job = await api.createImport(key: key, bearer: bearer, packId: packId, materialId: materialId)
            await MainActor.run {
                busy = false
                if case .ok(let created) = job {
                    jobId = created.job_id
                    packId = created.pack_id
                    materialId = created.material_id
                    waitRetryable = false
                    waitFailed = false
                    waitMessage = ""
                    error = ""
                    waitEntry += 1
                } else {
                    error = callError(job)
                }
            }
        }
    }

    private func callError<T>(_ result: CallResult<T>) -> String {
        switch result {
        case .ok: return ""
        case .err(_, let code, _, _): return code
        case .transport(let reason): return reason
        }
    }

    private func mimeType(_ ext: String) -> String {
        switch ext.lowercased() {
        case "jpg", "jpeg": return "image/jpeg"
        case "png": return "image/png"
        case "webp": return "image/webp"
        case "heic": return "image/heic"
        case "pdf": return "application/pdf"
        case "ppt": return "application/vnd.ms-powerpoint"
        case "pptx": return "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        case "doc": return "application/msword"
        case "docx": return "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        case "mp3": return "audio/mpeg"
        case "m4a": return "audio/mp4"
        case "wav": return "audio/wav"
        case "txt": return "text/plain"
        default: return "application/octet-stream"
        }
    }

    private func skipNoMaterial() {
        guard !busy else { return }
        busy = true
        error = ""
        let key = FlowLogic.newIdempotencyKey()
        Task {
            let outcome = await api.skipFirstPack(key: key, bearer: bearer)
            await MainActor.run {
                switch outcome {
                case .ok(let body):
                    applySkip(body.next_step)
                case .err(_, let code, _, _):
                    busy = false
                    error = code
                case .transport(let reason):
                    busy = false
                    error = reason
                }
            }
        }
    }

    private func applySkip(_ nextStep: String) {
        if nextStep == FlowLogic.nextOnboarding {
            Task {
                let state = await api.onboarding(bearer: bearer)
                await MainActor.run {
                    busy = false
                    switch state {
                    case .ok(let body):
                        stack = []
                        route = FlowLogic.placeForOnboarding(body.current_step_id)
                    case .err(_, let code, _, _):
                        error = code
                    case .transport(let reason):
                        error = reason
                    }
                }
            }
            return
        }
        busy = false
        follow(nextStep)
    }

    private func follow(_ nextStep: String) {
        let next = FlowLogic.placeAfterSession(nextStep, permissionsSeen: permissionsSeen)
        if next == .home { onHome(bearer) }
        else {
            stack = []
            route = next
        }
    }

    private func requestChecked() {
        if askingPermission { return }
        askingPermission = true
        Task { @MainActor in
            if contacts {
                _ = await contactAccess.request()
            }
            if notices {
                _ = try? await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge])
            }
            askingPermission = false
            push(.permissionsLocation)
        }
    }
}

@MainActor
final class ContactAccess {
    private let store = CNContactStore()

    func request() async -> Bool {
        do {
            return try await store.requestAccess(for: .contacts)
        } catch {
            return false
        }
    }
}

private struct DropZoneDash: View {
    var body: some View {
        RoundedRectangle(cornerRadius: 24, style: .circular)
            .strokeBorder(
                QlutchTone.line,
                style: StrokeStyle(lineWidth: 1.5, lineCap: .butt, dash: [6, 6])
            )
            .allowsHitTesting(false)
    }
}

private extension CallResult where T == OnboardingState {
    func okStep() throws -> String? {
        if case .ok(let state) = self { return state.current_step_id }
        return nil
    }
}

final class LocationAsk: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let manager = CLLocationManager()
    private var done: (() -> Void)?
    private var requested = false

    func ask(_ done: @escaping () -> Void) {
        let status = manager.authorizationStatus
        if status != .notDetermined {
            done()
            return
        }
        self.done = done
        requested = true
        manager.delegate = self
        manager.requestWhenInUseAuthorization()
    }

    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        guard requested else { return }
        guard manager.authorizationStatus != .notDetermined else { return }
        requested = false
        let finish = done
        self.done = nil
        finish?()
    }
}

private struct FlowDraftPhoto: Identifiable {
    let id: Int
    let url: URL
    let image: UIImage
}

private struct CameraCapture: UIViewControllerRepresentable {
    let onImage: (Data) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(onImage: onImage) }

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let onImage: (Data) -> Void
        init(onImage: @escaping (Data) -> Void) { self.onImage = onImage }
        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            let image = info[.originalImage] as? UIImage
            let data = image?.jpegData(compressionQuality: 0.9) ?? Data()
            onImage(data)
        }
        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            onImage(Data())
        }
    }
}

struct CaptchaGate: Identifiable {
    let id = UUID()
    let purpose: String
    let pushOtp: Bool
}

struct AuthTabWidthKey: PreferenceKey {
    static let defaultValue: [String: CGFloat] = [:]
    static func reduce(value: inout [String: CGFloat], nextValue: () -> [String: CGFloat]) {
        value.merge(nextValue(), uniquingKeysWith: { _, next in next })
    }
}
