import AVFoundation
import SwiftUI

enum RecordFrame: Equatable { case permission, capture, generating, insufficient, saved, failed }

struct RecordDraft: Equatable {
    var id: String
    var packId: String
    var path: String
    var elapsedSec: Int
    var phase: String
    var materialId: String = ""
    var jobId: String = ""
    var failureCode: String = ""
    var filePresent: Bool = true
}

struct RecordState: Equatable {
    var packId: String
    var packTitle: String
    var frame: RecordFrame
    var micGranted: Bool
    var denied = false
    var paused = false
    var menu = false
    var elapsedSec = 0
    var draftId: String
    var jobId = ""
    var failureCode = ""
    var savedCount = 0
    var path = ""
    var hasAudio = false
    var notice = ""
}

enum RecordCommand: Equatable {
    case requestMic, openSettings, leaveHome, startCapture, pauseCapture, resumeCapture, stopAndSubmit, toastClosed
}

enum RecordEvent {
    case continueTap, later, close, dim, back
    case mic(Bool)
    case pause
    case tick(Int)
    case generate
    case submitted(String)
    case submitFailed
    case job(String, Bool, String)
    case transport
    case openMenu, dismissMenu, quiz, delete
    case again(String)
    case settings
}

enum RecordPageLogic {
    static let framePermission = "237:6"
    static let frameCapture = "237:36"
    static let frameGenerating = "237:93"
    static let frameInsufficient = "237:112"
    static let frameMenu = "237:137"
    static let codeInsufficient = "NOTES_CONTENT_INSUFFICIENT"
    static let source = "recording"
    static let contentType = "audio/mp4"
    static let copySegment = "1 段录音"
    static let copyInsufficient = "当前内容没有足够的信息来生成学习笔记，请提供具体的学习主题或再录一段。"
    static let copyGenerating = "正在生成学习笔记"
    static let copyGenerate = "生成学习笔记"
    static let copyAgain = "再录一段"
    static let copyQuiz = "生成刷题卡"
    static let copyDelete = "删除"
    static let copyContinue = "继续"
    static let copyLater = "暂不"
    static let copySheetTitle = "开始录音"
    static let copyTitle = "未命名"
    static let copyHint = "准备开始录音…"
    static let copyPrivacy = "教材不用于训练模型"
    static let toastClosed = "功能尚未开放"
    static let copyFailed = "这次没有生成学习笔记，请再试一次"
    static let copyRestore = "没能恢复未上传的录音"
    static let copySettings = "需要麦克风权限才能录音。可以到系统设置里打开。"
    static let phaseLocal = "local"
    static let phaseGenerating = "generating"
    static let phaseReady = "notes_ready"
    static let phaseInsufficient = "insufficient"
    static let phaseFailed = "failed"

    static func permissionCopy(_ packTitle: String) -> String {
        "Qlutch 需要使用麦克风来录制音频。录音会先保存在本机，上传后才会归入「\(packTitle)」的学习笔记。"
    }

    static func packLine(_ packTitle: String) -> String { "归入「\(packTitle)」" }

    static func clock(_ seconds: Int) -> String {
        let safe = max(0, seconds)
        return String(format: "%02d:%02d", safe / 60, safe % 60)
    }

    static func open(packId: String, packTitle: String, micGranted: Bool, draft: RecordDraft?, freshId: String) -> (RecordState, RecordCommand?) {
        var fresh = RecordState(packId: packId, packTitle: packTitle, frame: .permission, micGranted: micGranted, draftId: freshId)
        if packId.isEmpty {
            fresh.frame = .failed
            fresh.notice = copyFailed
            return (fresh, nil)
        }
        if let draft, draft.packId == packId {
            var kept = fresh
            kept.draftId = draft.id
            kept.path = draft.path
            kept.elapsedSec = draft.elapsedSec
            kept.jobId = draft.jobId
            kept.failureCode = draft.failureCode
            switch draft.phase {
            case phaseReady:
                kept.frame = .saved
                kept.savedCount = 1
                kept.failureCode = ""
                kept.notice = ""
                return (kept, nil)
            case phaseGenerating where !draft.jobId.isEmpty:
                kept.frame = .generating
                kept.notice = ""
                return (kept, nil)
            case phaseInsufficient where draft.failureCode == codeInsufficient:
                kept.frame = .insufficient
                kept.notice = copyInsufficient
                return (kept, nil)
            case phaseFailed:
                kept.frame = .failed
                kept.notice = copyFailed
                return (kept, nil)
            case phaseLocal:
                if !draft.filePresent {
                    kept.frame = .failed
                    kept.notice = copyRestore
                    kept.hasAudio = false
                    return (kept, nil)
                }
                kept.hasAudio = true
                kept.paused = true
                kept.frame = micGranted ? .capture : .permission
                return (kept, nil)
            default:
                break
            }
        }
        if micGranted {
            fresh.frame = .capture
            return (fresh, .startCapture)
        }
        return (fresh, nil)
    }

    static func reduce(_ state: RecordState, _ event: RecordEvent) -> (RecordState, RecordCommand?) {
        switch event {
        case .continueTap:
            return state.frame == .permission ? (state, .requestMic) : (state, nil)
        case .later, .close, .dim:
            return state.frame == .permission ? (state, .leaveHome) : (state, nil)
        case .back:
            return state.frame == .permission ? (state, nil) : (state, .leaveHome)
        case .mic(let granted):
            return onMic(state, granted)
        case .pause:
            return onPause(state)
        case .tick(let seconds):
            guard state.frame == .capture, !state.paused else { return (state, nil) }
            var next = state
            next.elapsedSec = max(0, seconds)
            next.hasAudio = seconds > 0 || state.hasAudio
            return (next, nil)
        case .generate:
            return state.frame == .capture && state.hasAudio && state.micGranted ? (state, .stopAndSubmit) : (state, nil)
        case .submitted(let jobId):
            if jobId.isEmpty { return (failed(state), nil) }
            var next = state
            next.frame = .generating
            next.jobId = jobId
            next.menu = false
            next.notice = ""
            next.failureCode = ""
            return (next, nil)
        case .submitFailed, .transport:
            return (failed(state), nil)
        case .job(let status, let notesReady, let code):
            return (applyJob(state, status, notesReady, code), nil)
        case .openMenu:
            guard state.frame == .saved || state.frame == .insufficient else { return (state, nil) }
            var next = state
            next.menu = true
            return (next, nil)
        case .dismissMenu:
            var next = state
            next.menu = false
            return (next, nil)
        case .quiz:
            guard state.menu else { return (state, nil) }
            var next = state
            next.menu = false
            return (next, .toastClosed)
        case .delete:
            guard state.menu else { return (state, nil) }
            var next = state
            next.menu = false
            return (next, nil)
        case .again(let draftId):
            return onAgain(state, draftId)
        case .settings:
            return (state, .openSettings)
        }
    }

    static func frameId(_ state: RecordState) -> String {
        if state.menu && (state.frame == .saved || state.frame == .insufficient) { return frameMenu }
        switch state.frame {
        case .permission: return framePermission
        case .capture: return frameCapture
        case .generating: return frameGenerating
        case .insufficient: return frameInsufficient
        case .saved: return "saved-entry"
        case .failed: return "failed"
        }
    }

    static func showsInsufficient(_ state: RecordState) -> Bool { state.frame == .insufficient }
    static func showsSegment(_ state: RecordState) -> Bool { state.frame == .saved || state.frame == .insufficient }

    static func snapshot(_ state: RecordState) -> RecordDraft {
        let phase: String
        switch state.frame {
        case .saved: phase = phaseReady
        case .generating: phase = phaseGenerating
        case .insufficient: phase = phaseInsufficient
        case .failed: phase = phaseFailed
        default: phase = phaseLocal
        }
        return RecordDraft(
            id: state.draftId,
            packId: state.packId,
            path: state.path,
            elapsedSec: state.elapsedSec,
            phase: phase,
            jobId: state.jobId,
            failureCode: state.failureCode,
            filePresent: !(state.frame == .failed && state.notice == copyRestore)
        )
    }

    private static func onMic(_ state: RecordState, _ granted: Bool) -> (RecordState, RecordCommand?) {
        if !granted {
            var next = state
            next.micGranted = false
            next.denied = true
            next.frame = .permission
            return (next, nil)
        }
        let keep = state.hasAudio && !state.path.isEmpty
        var next = state
        next.micGranted = true
        next.denied = false
        next.frame = .capture
        next.paused = keep
        return (next, keep ? nil : .startCapture)
    }

    private static func onPause(_ state: RecordState) -> (RecordState, RecordCommand?) {
        guard state.frame == .capture, state.micGranted else { return (state, nil) }
        var next = state
        next.paused.toggle()
        return (next, next.paused ? .pauseCapture : .resumeCapture)
    }

    private static func onAgain(_ state: RecordState, _ draftId: String) -> (RecordState, RecordCommand?) {
        guard !draftId.isEmpty, state.frame == .insufficient || state.frame == .saved else { return (state, nil) }
        var next = state
        next.frame = state.micGranted ? .capture : .permission
        next.draftId = draftId
        next.path = ""
        next.elapsedSec = 0
        next.hasAudio = false
        next.paused = false
        next.menu = false
        next.jobId = ""
        next.failureCode = ""
        next.savedCount = 0
        next.notice = ""
        return (next, state.micGranted ? .startCapture : nil)
    }

    private static func applyJob(_ state: RecordState, _ status: String, _ notesReady: Bool, _ code: String) -> RecordState {
        if notesReady || status == "notes_ready" {
            var next = state
            next.frame = .saved
            next.savedCount = 1
            next.failureCode = ""
            next.notice = ""
            next.menu = false
            return next
        }
        if status == "failed_terminal" && code == codeInsufficient {
            var next = state
            next.frame = .insufficient
            next.failureCode = code
            next.notice = copyInsufficient
            next.menu = false
            return next
        }
        if status == "accepted" || status == "running" {
            var next = state
            next.frame = .generating
            next.notice = ""
            next.failureCode = ""
            return next
        }
        var next = failed(state)
        next.failureCode = code
        return next
    }

    private static func failed(_ state: RecordState) -> RecordState {
        var next = state
        next.frame = .failed
        next.notice = copyFailed
        next.menu = false
        next.failureCode = ""
        return next
    }
}

struct RecordPage: View {
    let accessToken: String
    let packId: String
    let packTitle: String
    var onLeave: () -> Void
    var onToast: (String) -> Void

    @State private var state: RecordState
    @State private var session = IosRecordSession()
    @Environment(\.tabContentWidth) private var tabContentWidth
    @State private var uploadNonce = 0
    @State private var uploadPath = ""
    private let directory: URL
    private let openedCommand: RecordCommand?

    init(accessToken: String, packId: String, packTitle: String, onLeave: @escaping () -> Void, onToast: @escaping (String) -> Void) {
        self.accessToken = accessToken
        self.packId = packId
        self.packTitle = packTitle
        self.onLeave = onLeave
        self.onToast = onToast
        let dir = RecordDraftStore.directory()
        directory = dir
        let granted = AVAudioSession.sharedInstance().recordPermission == .granted
        let stored = RecordDraftStore.load(dir, packId)
        let fresh = UUID().uuidString
        let opened = RecordPageLogic.open(packId: packId, packTitle: packTitle, micGranted: granted, draft: stored, freshId: fresh)
        _state = State(initialValue: opened.0)
        openedCommand = opened.1
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            pageBody
            if state.frame == .permission { permissionSheet }
            if state.menu { menu }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(RecordTone.page.ignoresSafeArea())
        .task { await boot() }
        .task(id: "\(state.frame)-\(state.paused)-\(state.draftId)-\(session.running)") { await ticks() }
        .task(id: uploadNonce) { await submitIfNeeded() }
        .task(id: state.jobId + state.frameId) { await poll() }
        .onChange(of: snapshotKey) { _, _ in RecordDraftStore.save(directory, RecordPageLogic.snapshot(state)) }
        .onDisappear { session.release() }
    }

    private var frameToken: String { RecordPageLogic.frameId(state) }
    private var snapshotKey: String { "\(state.draftId)|\(state.frame)|\(state.elapsedSec)|\(state.jobId)|\(state.path)" }

    private var pageBody: some View {
        VStack(alignment: .leading, spacing: 0) {
            nav
            VStack(alignment: .leading, spacing: 8) {
                Text(RecordPageLogic.copyTitle).font(qlutchFont("NotoSansSC-SemiBold", 20)).foregroundStyle(QlutchDarkTheme.ink(RecordTone.ink))
                Text(RecordPageLogic.packLine(state.packTitle)).font(qlutchFont("NotoSansSC-Regular", 14)).foregroundStyle(QlutchDarkTheme.muted(RecordTone.slate))
                if state.frame == .permission {
                    Text(RecordPageLogic.copyHint).font(qlutchFont("NotoSansSC-Regular", 16)).foregroundStyle(QlutchDarkTheme.muted(RecordTone.muted))
                }
                if RecordPageLogic.showsInsufficient(state) {
                    Text(RecordPageLogic.copyInsufficient)
                        .font(qlutchFont("NotoSansSC-Regular", 16))
                        .foregroundStyle(RecordTone.ink)
                        .padding(12)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(RecordTone.dock, in: RoundedRectangle(cornerRadius: 12))
                }
                if state.frame == .failed {
                    Text(state.notice).font(qlutchFont("NotoSansSC-Regular", 16)).foregroundStyle(QlutchDarkTheme.ink(RecordTone.ink))
                }
                Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            footer
        }
    }

    private var nav: some View {
        HStack {
            CircleIconButton(showEdge: false, action: { apply(.back) }) { HeaderBackChevron() }
            Spacer()
            if RecordPageLogic.showsSegment(state) {
                Text(RecordPageLogic.copySegment)
                    .font(qlutchFont("NotoSansSC-Medium", 13))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 8)
                    .background(RecordTone.brand, in: Capsule())
            } else {
                Text(state.packTitle).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchDarkTheme.ink(RecordTone.ink))
            }
            Spacer()
            if state.frame == .permission {
                Color.clear.frame(width: 40, height: 40)
            } else {
                CircleIconButton(showEdge: false, action: { apply(.openMenu) }) {
                    PackMoreDots(tint: QlutchDarkTheme.ink(RecordTone.ink), dot: 3.8, pitch: 5.9)
                        .frame(width: 28, height: 28)
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 16)
        .padding(.bottom, 8)
    }

    @ViewBuilder private var footer: some View {
        VStack(spacing: 12) {
            switch state.frame {
            case .capture:
                VStack(spacing: 8) {
                    HStack(spacing: 12) {
                        Button { apply(.pause) } label: {
                            Text(state.paused ? "▶" : "❚❚").font(.system(size: 12, weight: .bold)).foregroundStyle(RecordTone.brand)
                                .frame(width: 40, height: 40)
                                .background(.white, in: Circle())
                        }
                        HStack(alignment: .center, spacing: 2) {
                            ForEach([6, 10, 18, 28, 16, 8, 22, 12], id: \.self) { height in
                                RoundedRectangle(cornerRadius: 1.5).fill(.white.opacity(state.paused ? 0.45 : 1)).frame(width: 3, height: CGFloat(height))
                            }
                        }
                        .frame(maxWidth: .infinity)
                        Text(RecordPageLogic.clock(state.elapsedSec)).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(.white)
                    }
                    .padding(.leading, 8)
                    .padding(.trailing, 16)
                    .frame(height: 56)
                    .background(RecordTone.brand, in: RoundedRectangle(cornerRadius: 24))
                    action(RecordPageLogic.copyGenerate, enabled: state.hasAudio) { apply(.generate) }
                }
                .padding(8)
                .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 28))
            case .generating:
                Text(RecordPageLogic.copyGenerating)
                    .font(qlutchFont("NotoSansSC-Medium", 16))
                    .foregroundStyle(RecordTone.brand)
                    .frame(maxWidth: .infinity)
                    .frame(height: 64)
                    .background(RecordTone.dock, in: RoundedRectangle(cornerRadius: 28))
            case .insufficient, .saved:
                HStack(spacing: 12) {
                    Circle().fill(QlutchDarkTheme.surface(Color.white)).frame(width: 40, height: 40).overlay(Circle().stroke(QlutchDarkTheme.border(RecordTone.line), lineWidth: 1))
                    action(RecordPageLogic.copyAgain, enabled: true) { apply(.again(UUID().uuidString)) }
                }
            case .failed:
                if state.denied {
                    action("去设置打开", enabled: true) { apply(.settings) }
                }
            default:
                EmptyView()
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 16)
        .padding(.bottom, 24)
    }

    private var permissionSheet: some View {
        let scale = PublicScale.of(tabContentWidth)
        return PublicSheet(
            onDismiss: { apply(.dim) },
            onClose: { apply(.close) },
            title: AnyView(
                Text(RecordPageLogic.copySheetTitle)
                    .font(qlutchFont("NotoSansSC-SemiBold", 17))
                    .foregroundStyle(QlutchDarkTheme.ink(RecordTone.ink))
                    .frame(maxWidth: .infinity, alignment: .center)
            )
        ) {
            VStack(alignment: .leading, spacing: 16) {
                Text(RecordPageLogic.permissionCopy(state.packTitle)).font(qlutchFont("NotoSansSC-Regular", 16)).foregroundStyle(QlutchDarkTheme.ink(RecordTone.ink))
                if state.denied {
                    Text(RecordPageLogic.copySettings).font(qlutchFont("NotoSansSC-Regular", 14)).foregroundStyle(QlutchDarkTheme.muted(RecordTone.slate))
                    Button("去设置打开") { apply(.settings) }.font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(RecordTone.brand)
                }
                Text(RecordPageLogic.copyPrivacy).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(QlutchDarkTheme.muted(RecordTone.muted)).frame(maxWidth: .infinity)
                action(RecordPageLogic.copyContinue, enabled: true) { apply(.continueTap) }
                ActionButton(type: .Text, label: RecordPageLogic.copyLater, scale: scale, action: { apply(.later) })
                    .frame(maxWidth: .infinity)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var menu: some View {
        ZStack(alignment: .topTrailing) {
            Color.clear.contentShape(Rectangle()).onTapGesture { apply(.dismissMenu) }
            VStack(spacing: 0) {
                menuRow(RecordPageLogic.copyQuiz) { apply(.quiz) }
                Rectangle().fill(QlutchDarkTheme.border(RecordTone.line)).frame(height: 1)
                menuRow(RecordPageLogic.copyDelete) { apply(.delete) }
            }
            .frame(width: 220)
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 16))
            .padding(.top, 64)
            .padding(.trailing, 16)
        }
    }

    private func action(_ label: String, enabled: Bool, onClick: @escaping () -> Void) -> some View {
        Button(action: { if enabled { onClick() } }) {
            Text(label).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(.white).frame(maxWidth: .infinity).frame(height: 50)
        }
        .background(RecordTone.brand.opacity(enabled ? 1 : 0.4), in: Capsule())
        .disabled(!enabled)
    }

    private func menuRow(_ label: String, onClick: @escaping () -> Void) -> some View {
        Button(action: onClick) {
            Text(label).font(qlutchFont("NotoSansSC-Medium", 15)).foregroundStyle(QlutchDarkTheme.ink(RecordTone.ink)).frame(maxWidth: .infinity, alignment: .leading).padding(.horizontal, 16).padding(.vertical, 14)
        }
    }

    private func apply(_ event: RecordEvent) {
        let (next, command) = RecordPageLogic.reduce(state, event)
        var resolved = next
        switch command {
        case .startCapture:
            let url = directory.appendingPathComponent("\(next.draftId).m4a")
            resolved.path = url.path
            if !session.start(url) {
                resolved.frame = .failed
                resolved.notice = RecordPageLogic.copyFailed
            }
        case .pauseCapture:
            session.pause()
        case .resumeCapture:
            session.resume()
        case .stopAndSubmit:
            session.stop()
            uploadPath = resolved.path
            uploadNonce += 1
        case .requestMic:
            AVAudioSession.sharedInstance().requestRecordPermission { granted in
                Task { @MainActor in apply(.mic(granted)) }
            }
        case .openSettings:
            if let url = URL(string: UIApplication.openSettingsURLString) {
                UIApplication.shared.open(url)
            }
        case .leaveHome:
            session.release()
            onLeave()
        case .toastClosed:
            onToast(RecordPageLogic.toastClosed)
        case nil:
            break
        }
        state = resolved
    }

    private func boot() async {
        if openedCommand == .startCapture {
            let url = directory.appendingPathComponent("\(state.draftId).m4a")
            if session.start(url) {
                state.path = url.path
            } else {
                state.frame = .failed
                state.notice = RecordPageLogic.copyFailed
                state.path = url.path
            }
        }
    }

    private func ticks() async {
        while !Task.isCancelled && state.frame == .capture && !state.paused && session.running {
            try? await Task.sleep(nanoseconds: 200_000_000)
            let seconds = session.elapsed()
            if seconds != state.elapsedSec { apply(.tick(seconds)) }
        }
    }

    private func submitIfNeeded() async {
        guard uploadNonce > 0 else { return }
        let path = uploadPath
        let result = await RecordRemoteClient.submit(accessToken: accessToken, packId: packId, file: URL(fileURLWithPath: path))
        if case .accepted(let jobId) = result { apply(.submitted(jobId)) } else { apply(.submitFailed) }
    }

    private func poll() async {
        guard state.frame == .generating, !state.jobId.isEmpty else { return }
        let jobId = state.jobId
        while !Task.isCancelled {
            let snap = await RecordRemoteClient.poll(accessToken: accessToken, jobId: jobId)
            if snap.transport {
                apply(.transport)
                return
            }
            apply(.job(snap.status, snap.notesReady, snap.failureCode))
            if snap.notesReady || snap.status == "notes_ready" || snap.status.hasPrefix("failed") { return }
            try? await Task.sleep(nanoseconds: 1_500_000_000)
        }
    }
}

private extension RecordState {
    var frameId: String { RecordPageLogic.frameId(self) }
}

private enum RecordTone {
    private static let pageLight = Color(red: 246 / 255, green: 248 / 255, blue: 255 / 255)
    static var page: Color { QlutchDarkTheme.page(pageLight) }
    static let ink = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
    static let muted = Color(red: 124 / 255, green: 132 / 255, blue: 143 / 255)
    static let slate = Color(red: 100 / 255, green: 116 / 255, blue: 139 / 255)
    static let brand = Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255)
    static let dock = Color(red: 239 / 255, green: 235 / 255, blue: 255 / 255)
    static let line = Color(red: 225 / 255, green: 232 / 255, blue: 240 / 255)
    static let ring = Color(red: 226 / 255, green: 227 / 255, blue: 231 / 255)
    static let well = Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)
}

private enum RecordRemoteResult { case accepted(String), failed }

private struct RecordJobSnapshot {
    var status = ""
    var notesReady = false
    var failureCode = ""
    var transport = false
}

private enum RecordRemoteClient {
    static func submit(accessToken: String, packId: String, file: URL) async -> RecordRemoteResult {
        guard !accessToken.isEmpty, !packId.isEmpty, let bytes = try? Data(contentsOf: file), !bytes.isEmpty else { return .failed }
        do {
            // 带登录会话：过期先用 refresh_token 换新（当前有效 access token）。
            let token = await AuthSession.shared.validBearer(accessToken)
            let upload = try await QlutchClient(baseURL: ApiConfig.baseURL).createKnowledgeRecordingUploadUrl(
                body: RecordingUploadUrlRequest(pack_id: packId, source: RecordingSourceRecording, content_type: RecordPageLogic.contentType, byte_size: bytes.count, filename: file.lastPathComponent),
                bearer: token
            )
            guard (200..<300).contains(upload.statusCode), let url = URL(string: upload.body.upload_url), !upload.body.upload_url.isEmpty else { return .failed }
            var request = URLRequest(url: url)
            request.httpMethod = upload.body.upload_method.isEmpty ? "PUT" : upload.body.upload_method
            request.httpBody = bytes
            for (name, value) in upload.body.upload_headers where !value.isEmpty {
                request.setValue(value, forHTTPHeaderField: name)
            }
            let (_, response) = try await URLSession.shared.data(for: request)
            guard let status = (response as? HTTPURLResponse)?.statusCode, (200..<300).contains(status) else { return .failed }
            let notes = try await QlutchClient(baseURL: ApiConfig.baseURL).createKnowledgeRecordingNotes(
                idempotencyKey: FlowLogic.newIdempotencyKey(),
                body: RecordingNotesRequest(pack_id: upload.body.pack_id, material_id: upload.body.material_id),
                bearer: token
            )
            guard notes.statusCode == 202, !notes.body.job_id.isEmpty else { return .failed }
            return .accepted(notes.body.job_id)
        } catch {
            return .failed
        }
    }

    static func poll(accessToken: String, jobId: String) async -> RecordJobSnapshot {
        guard !accessToken.isEmpty, !jobId.isEmpty else { return RecordJobSnapshot(transport: true) }
        do {
            let job = try await QlutchClient(baseURL: ApiConfig.baseURL).getKnowledgeRecordingJob(id: jobId, bearer: await AuthSession.shared.validBearer(accessToken))
            guard (200..<300).contains(job.statusCode) else { return RecordJobSnapshot() }
            return RecordJobSnapshot(status: job.body.status, notesReady: job.body.notes_ready, failureCode: job.body.failure_code ?? "")
        } catch {
            return RecordJobSnapshot(transport: true)
        }
    }
}

private enum RecordDraftStore {
    static func directory() -> URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first ?? FileManager.default.temporaryDirectory
        let dir = base.appendingPathComponent("recordings", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }

    static func load(_ dir: URL, _ packId: String) -> RecordDraft? {
        let file = dir.appendingPathComponent("drafts.txt")
        guard let text = try? String(contentsOf: file, encoding: .utf8) else { return nil }
        guard var match = decode(text).last(where: { $0.packId == packId }) else { return nil }
        if match.path.isEmpty { return match }
        let audio = URL(fileURLWithPath: match.path)
        let present = FileManager.default.fileExists(atPath: audio.path) && ((try? Data(contentsOf: audio))?.isEmpty == false)
        match.filePresent = present && match.filePresent
        return match
    }

    static func save(_ dir: URL, _ draft: RecordDraft) {
        let file = dir.appendingPathComponent("drafts.txt")
        let existing = (try? String(contentsOf: file, encoding: .utf8)).map(decode) ?? []
        let kept = existing.filter { $0.id != draft.id && $0.packId != draft.packId }
        try? encode(kept + [draft]).write(to: file, atomically: true, encoding: .utf8)
    }

    private static func encode(_ items: [RecordDraft]) -> String {
        items.map { item in
            [item.id, item.packId, item.path, String(item.elapsedSec), item.phase, item.materialId, item.jobId, item.failureCode, item.filePresent ? "1" : "0"].joined(separator: "\u{1f}")
        }.joined(separator: "\n")
    }

    private static func decode(_ text: String) -> [RecordDraft] {
        text.split(separator: "\n", omittingEmptySubsequences: true).compactMap { line in
            let parts = line.split(separator: "\u{1f}", omittingEmptySubsequences: false).map(String.init)
            guard parts.count == 9, !parts[0].isEmpty, !parts[1].isEmpty else { return nil }
            return RecordDraft(id: parts[0], packId: parts[1], path: parts[2], elapsedSec: Int(parts[3]) ?? 0, phase: parts[4], materialId: parts[5], jobId: parts[6], failureCode: parts[7], filePresent: parts[8] == "1")
        }
    }
}

private final class IosRecordSession {
    private var recorder: AVAudioRecorder?
    private var anchor = Date()
    private var banked = 0
    var running = false

    func start(_ url: URL) -> Bool {
        release()
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .default, options: [])
            try session.setActive(true)
            let recorder = try AVAudioRecorder(url: url, settings: [
                AVFormatIDKey: kAudioFormatMPEG4AAC,
                AVSampleRateKey: 44_100,
                AVNumberOfChannelsKey: 1,
                AVEncoderBitRateKey: 128_000,
            ])
            guard recorder.prepareToRecord(), recorder.record() else { return false }
            self.recorder = recorder
            anchor = Date()
            banked = 0
            running = true
            return true
        } catch {
            return false
        }
    }

    func pause() {
        recorder?.pause()
        if running { banked += Int(Date().timeIntervalSince(anchor)) }
        running = false
    }

    func resume() {
        guard recorder?.record() == true else { return }
        anchor = Date()
        running = true
    }

    func stop() {
        if running { banked += Int(Date().timeIntervalSince(anchor)) }
        recorder?.stop()
        recorder = nil
        running = false
    }

    func elapsed() -> Int {
        let live = running ? Int(Date().timeIntervalSince(anchor)) : 0
        return max(0, banked + live)
    }

    func release() {
        recorder?.stop()
        recorder = nil
        running = false
    }
}
