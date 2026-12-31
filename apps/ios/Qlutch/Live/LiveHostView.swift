import SwiftUI

enum LiveEntryMode { case host, join }

struct LiveHostView: View {
    let accessToken: String
    let mode: LiveEntryMode
    var initialCode: String = ""
    var onClose: () -> Void
    var onAuthExpired: (String) -> Void = { _ in }

    @State private var room: LiveRoom?
    @State private var selfId = ""
    @State private var joining = false
    @State private var joinCode = ""
    @State private var editOpen = false
    @State private var leaveBanner: String?
    @State private var musicOn = true
    @State private var chatOpen = false
    @State private var emojiOpen = false
    @State private var chatDraft = ""
    @State private var packPickOpen = false
    @State private var packItems: [PackPickItem] = []
    @State private var selectedPackId: String? = nil
    @State private var practicePackId: String? = nil
    @State private var practiceState = CourseLogic.initial(courseTitle: "")
    @State private var answered = false
    @State private var betAmount = 50
    @State private var questionCount = 10
    @State private var skipInterruptions = false
    @State private var anyTopic = ""
    @State private var running = LockedFlag()
    private let page = Color(red: 0.957, green: 0.961, blue: 0.984)
    private let accent = Color(red: 0.357, green: 0.424, blue: 1.0)

    var body: some View {
        ZStack {
            page.ignoresSafeArea()
            content
            if let leaveBanner {
                VStack {
                    LiveLeaveBanner(text: leaveBanner, onDismiss: { self.leaveBanner = nil })
                    Spacer()
                }
            }
            if let room, practicePackId == nil {
                LiveRoomChromeOverlay(room: room, chatOpen: $chatOpen, emojiOpen: $emojiOpen, chatDraft: $chatDraft, accessToken: accessToken, onRoom: { applyRoom($0) }, onFail: { fail($0) })
            }
            if packPickOpen {
                PackPickSheet(packs: packItems, selectedId: selectedPackId, onSelect: { selectedPackId = $0 }, onStart: {
                    packPickOpen = false
                    if let id = selectedPackId, !id.isEmpty {
                        practiceState = CourseLogic.initial(courseTitle: "")
                        practicePackId = id
                    }
                }, onDismiss: { packPickOpen = false })
            }
            if let practicePackId {
                CourseFlowView(courseTitle: "分步课程", scale: 1, state: $practiceState, onClose: { self.practicePackId = nil }, accessToken: accessToken, packId: practicePackId, nodeId: "", fromChatEntry: false, restoreLoadingSafeArea: true, onDeleted: { self.practicePackId = nil }, onFinishedGoHome: { self.practicePackId = nil }).ignoresSafeArea().zIndex(50)
            }
        }
        .onAppear {
            joining = (mode == .join)
            joinCode = initialCode
            if mode == .host {
                Task { await createRoom() }
            } else if mode == .join, !initialCode.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Task { await joinRoom(closeOnFail: true) }
            }
        }
        .onDisappear {
            running.value = false
            LiveAudio.stop()
            if let id = room?.roomId {
                Task { _ = await LiveRemote.leave(accessToken: accessToken, roomId: id) }
            }
        }
        .onChange(of: room?.phase) { _, phase in
            guard musicOn, let phase, phase != "results", phase != "aborted" else {
                LiveAudio.stop(); return
            }
            LiveAudio.playLoop(answering: phase != "lobby")
        }
        .onChange(of: musicOn) { _, on in
            if !on { LiveAudio.stop(); return }
            guard let phase = room?.phase, phase != "results", phase != "aborted" else { return }
            LiveAudio.playLoop(answering: phase != "lobby")
        }
    }

    @ViewBuilder
    private var content: some View {
        if joining {
            joinPane
        } else if let room {
            switch room.phase {
            case "lobby": lobbyPane(room)
            case "question", "reveal": questionPane(room)
            case "leaderboard": listPane(title: "排行榜", rows: room.leaderboard.map { "#\($0.rank) \($0.name)  \($0.raceXp) XP" }, waiting: !room.canAdvance) {
                Task { await apply(await LiveRemote.advance(accessToken: accessToken, roomId: room.roomId)) }
            }
            case "power_up": powerPane(room)
            case "bet": betPane(room)
            case "team_progress": progressPane(room)
            case "results": resultsPane(room)
            case "aborted": abortedPane(room.abortMessage.isEmpty ? LiveRules.aborted : room.abortMessage)
            default: lobbyPane(room)
            }
        } else {
            ProgressView("加载中…")
        }
    }

    private var joinPane: some View {
        VStack(alignment: .leading, spacing: 16) {
            Button("←") { onClose() }.font(.title2)
            Text("加入 Qlutch Live").font(.title2.bold())
            Text("游戏代码").foregroundStyle(.secondary)
            TextField("CODE", text: $joinCode)
                .textInputAutocapitalization(.characters)
                .padding()
                .background(Color.white, in: RoundedRectangle(cornerRadius: 14))
            Spacer()
            Button("继续") { Task { await joinRoom() } }
                .buttonStyle(LivePrimaryStyle())
                .disabled(joinCode.trimmingCharacters(in: .whitespacesAndNewlines).count < 4)
        }
        .padding(20)
    }

    private func lobbyPane(_ room: LiveRoom) -> some View {
        let isHost = selfId == room.hostUserId || room.players.contains { $0.userId == selfId && $0.isHost }
        let others = LiveRules.onlineOthers(players: room.players, selfId: selfId)
        let canStart = LiveRules.canStart(onlineOthers: others, isHost: isHost)
        return ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Button("×") { onClose() }
                    Spacer()
                    Button(musicOn ? "音乐开" : "音乐关") { musicOn.toggle() }
                }
                Text(room.config.packTitle.isEmpty ? "竞速答题" : room.config.packTitle).font(.title3.bold())
                if isHost { Button("Edit") { editOpen = true; questionCount = room.config.questionCount; skipInterruptions = room.config.skipInterruptions; anyTopic = room.config.anyTopic } }
                VStack(alignment: .leading) {
                    Text("游戏代码").font(.caption).foregroundStyle(.secondary)
                    Text(room.code).font(.largeTitle.bold())
                    HStack(alignment: .center) {
                        Text(room.inviteUrl).font(.caption2).foregroundStyle(.secondary)
                        Spacer(minLength: 8)
                        let payload = room.inviteUrl.isEmpty ? room.code : room.inviteUrl
                        if !payload.isEmpty { QrCard(payload: payload, scale: 1) }
                    }
                }
                .padding()
                .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
                HStack {
                    Button("邀请好友") { ShareFlowCenter.shared.openInvite() }
                    Button("添加玩家") { ShareFlowCenter.shared.openInvite() }
                }
                Text("玩家 \(room.players.filter(\.online).count)").font(.headline)
                ForEach(room.players, id: \.userId) { p in
                    HStack {
                        Text(String(p.name.prefix(1)))
                            .frame(width: 36, height: 36)
                            .background(Color(white: 0.93), in: Circle())
                        VStack(alignment: .leading) {
                            Text(p.name + (p.isHost ? " · 房主" : ""))
                            Text(p.online ? "在线" : "离线").font(.caption).foregroundStyle(p.online ? .green : .secondary)
                        }
                    }
                }
                if others == 0 && isHost {
                    Button("等待好友时练习") {
                        Task {
                            let mine = await ShellRemote.mine(bearer: accessToken)
                            await MainActor.run {
                                packItems = (mine.value ?? []).map { PackPickItem(id: $0.pack_id, title: $0.title, barHex: $0.color, cardCount: Int($0.card_count)) }
                                selectedPackId = packItems.first?.id
                                packPickOpen = true
                            }
                        }
                    }.foregroundStyle(accent)
                }
                if isHost {
                    Button(canStart ? "开始" : "添加对手开始") {
                        Task { await apply(await LiveRemote.start(accessToken: accessToken, roomId: room.roomId)) }
                    }
                    .buttonStyle(LivePrimaryStyle())
                    .disabled(!canStart)
                } else {
                    Text("正在等待房主…").foregroundStyle(.secondary).frame(maxWidth: .infinity)
                }
                Button("输入游戏码加入其他房间") { joining = true }.font(.footnote).foregroundStyle(.secondary)
            }
            .padding(16)
        }
        .sheet(isPresented: $editOpen) { editSheet(room) }
    }

    private func questionPane(_ room: LiveRoom) -> some View {
        let q = room.question
        let selfPlayer = room.players.first { $0.userId == selfId }
        let reveal = room.phase == "reveal"
        return VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("\(room.questionIndex)/\(room.questionTotal)").fontWeight(.semibold)
                Spacer()
                Button(musicOn ? "音乐开" : "音乐关") { musicOn.toggle() }
                Button("分享") { ShareFlowCenter.shared.openInvite() }
                Text("\(selfPlayer?.raceXp ?? 0) XP").foregroundStyle(accent).fontWeight(.bold)
            }
            LiveQuestionTimerBar(room: room, accent: accent)
            if let q {
                TimelineView(.periodic(from: .now, by: 0.45)) { timeline in
                let shuffleTick = Int64(timeline.date.timeIntervalSince1970 * 1000)
                let order: [Int] = {
                    if room.shuffleSeed != 0 {
                        let seed = LiveRules.movingTargetSeed(base: room.shuffleSeed, tick: shuffleTick, phase: room.phase, answered: answered)
                        return LiveRules.shuffleIndices(count: q.options.count, seed: seed)
                    }
                    return Array(q.options.indices)
                }()
                let options: [PublicQuestionOptionUi] = order.map { idx in
                    let text = q.options[idx]
                    let greyed = room.greyedOptions.contains(idx)
                    let chosen = selfPlayer?.choice == idx
                    let isCorrect = room.revealAnswer == idx
                    return PublicQuestionOptionUi(
                        id: String(idx),
                        text: text,
                        letter: Character(UnicodeScalar(65 + idx)!),
                        background: reveal && isCorrect ? Color(red: 0.85, green: 0.96, blue: 0.91)
                            : (reveal && chosen && !isCorrect ? Color(red: 0.98, green: 0.87, blue: 0.87)
                               : (chosen ? Color(white: 0.93) : .white)),
                        contentColor: Color(red: 0.13, green: 0.14, blue: 0.29),
                        enabled: !answered && !reveal && !greyed,
                        opacity: greyed ? 0.4 : 1,
                        showCorrectMark: reveal && isCorrect,
                        showWrongMark: reveal && chosen && !isCorrect
                    )
                }
                PublicQuestionCardBody(stem: q.stem, options: options, tools: [], scale: 1, onOptionClick: { id in
                    guard !answered, !reveal, let choice = Int(id) else { return }
                    answered = true
                    Task { await apply(await LiveRemote.answer(accessToken: accessToken, roomId: room.roomId, choice: choice)) }
                }, onToolClick: { _ in })
                }
            }
            if reveal {
                Text((selfPlayer?.correct == true) ? "Correct" : "Incorrect")
                    .foregroundStyle((selfPlayer?.correct == true) ? .green : .red)
                    .fontWeight(.bold)
                let elapsed = selfPlayer?.questionTimeMs ?? 0
                Text(String(format: "用时 %.1fs · 本题 +%d XP", Double(elapsed)/1000.0, room.questionXp))
                    .foregroundStyle(.secondary).font(.footnote)
                if room.canAdvance {
                    Button("下一步") { Task { await apply(await LiveRemote.advance(accessToken: accessToken, roomId: room.roomId)) } }
                        .buttonStyle(LivePrimaryStyle())
                }
            } else if answered {
                Text("已提交").foregroundStyle(.secondary)
            }
            Spacer()
        }
        .padding(16)
    }

    private func powerPane(_ room: LiveRoom) -> some View {
        VStack(spacing: 16) {
            Text("选择道具").font(.title2.bold())
            Button("50/50") { Task { await apply(await LiveRemote.power(accessToken: accessToken, roomId: room.roomId, kind: "fifty_fifty")) } }
                .buttonStyle(LivePrimaryStyle())
            Button("移动目标") { Task { await apply(await LiveRemote.power(accessToken: accessToken, roomId: room.roomId, kind: "moving_target")) } }
                .buttonStyle(LivePrimaryStyle())
            Spacer()
        }.padding(16)
    }

    private func betPane(_ room: LiveRoom) -> some View {
        let bet = room.bet
        let minA = bet?.minAmount ?? 10
        let maxA = bet?.maxAmount ?? 100
        let step = bet?.step ?? 10
        return VStack(spacing: 16) {
            Text("下注").font(.title2.bold())
            Text("对 \(bet?.targetName ?? "") (#\(bet?.targetRank ?? 0))").foregroundStyle(.secondary)
            HStack(spacing: 20) {
                Button("−") { betAmount = max(minA, betAmount - step) }.font(.title)
                Text("\(betAmount)").font(.largeTitle.bold())
                Button("+") { betAmount = min(maxA, betAmount + step) }.font(.title)
            }
            Button("会答对") { Task { await apply(await LiveRemote.bet(accessToken: accessToken, roomId: room.roomId, amount: betAmount, predictCorrect: true)) } }
                .buttonStyle(LivePrimaryStyle())
            Button("会答错") { Task { await apply(await LiveRemote.bet(accessToken: accessToken, roomId: room.roomId, amount: betAmount, predictCorrect: false)) } }
                .buttonStyle(LivePrimaryStyle())
            Spacer()
        }.padding(16)
    }

    private func progressPane(_ room: LiveRoom) -> some View {
        VStack(spacing: 16) {
            Text("Team Deck Progress").font(.title3.bold())
            FacetedProgressRing(size: 160, progress: room.progress?.percent ?? 0)
            if room.progress?.showRemaining == true {
                Text("还差 \(room.progress?.remaining ?? 0) 题解锁下一阶段").foregroundStyle(.secondary)
            }
            Spacer()
            Button("继续") { Task { await apply(await LiveRemote.advance(accessToken: accessToken, roomId: room.roomId)) } }
                .buttonStyle(LivePrimaryStyle())
        }.padding(16)
    }

    private func resultsPane(_ room: LiveRoom) -> some View {
        ResultsFilterView(room: room, accent: accent, onRound2: {
            Task { await apply(await LiveRemote.round2(accessToken: accessToken, roomId: room.roomId)) }
        }, onClose: onClose)
    }

private func abortedPane(_ message: String) -> some View {
        VStack(spacing: 20) {
            Text(message).multilineTextAlignment(.center)
            Button("回到大厅") {
                Task {
                    guard let id = room?.roomId else { return }
                    await apply(await LiveRemote.returnLobby(accessToken: accessToken, roomId: id))
                }
            }.buttonStyle(LivePrimaryStyle())
        }.padding(24)
    }

    private func listPane(title: String, rows: [String], waiting: Bool = false, onNext: @escaping () -> Void) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title).font(.title2.bold())
            ForEach(rows, id: \.self) { Text($0).padding().frame(maxWidth: .infinity, alignment: .leading).background(Color.white, in: RoundedRectangle(cornerRadius: 12)) }
            Spacer()
            if !waiting {
                Button("下一步", action: onNext).buttonStyle(LivePrimaryStyle())
            }
        }.padding(16)
    }

    private func editSheet(_ room: LiveRoom) -> some View {
        NavigationStack {
            Form {
                Stepper("题数 \(questionCount)", value: $questionCount, in: 5...20)
                Toggle("跳过打断（无道具/下注）", isOn: $skipInterruptions)
                TextField("任意主题", text: $anyTopic)
                Button("保存") {
                    Task {
                        let call = await LiveRemote.patch(accessToken: accessToken, roomId: room.roomId, body: [
                            "question_count": LiveRules.clampQuestionCount(questionCount),
                            "skip_interruptions": skipInterruptions,
                            "any_topic": anyTopic,
                        ])
                        await apply(call)
                        editOpen = false
                    }
                }
            }
            .navigationTitle("Edit quiz")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("关闭") { editOpen = false } } }
        }
    }

    private func createRoom() async {
        let call = await LiveRemote.create(accessToken: accessToken)
        await apply(call, closeOnFail: true)
        if let room {
            selfId = room.viewerUserId.isEmpty ? room.hostUserId : room.viewerUserId
            LiveRemote.pollEvents(accessToken: accessToken, roomId: room.roomId, running: running) { r in
                self.applyRoom(r)
            }
        }
    }

    private func joinRoom(closeOnFail: Bool = false) async {
        let call = await LiveRemote.join(accessToken: accessToken, code: joinCode)
        if call.room == nil {
            fail(call)
            if closeOnFail { onClose() }
            return
        }
        joining = false
        await apply(call)
        if let room {
            selfId = room.viewerUserId
            LiveRemote.pollEvents(accessToken: accessToken, roomId: room.roomId, running: running) { r in
                self.applyRoom(r)
            }
        }
    }

    @MainActor
    private func apply(_ call: LiveCall, closeOnFail: Bool = false) async {
        if let room = call.room {
            applyRoom(room)
        } else {
            fail(call)
            if closeOnFail { onClose() }
        }
    }

    private func applyRoom(_ next: LiveRoom) {
        room = next
        if let notice = next.leaveNotices.last { leaveBanner = notice.text }
        if next.phase == "aborted" {
            TopToastCenter.shared.show(message: next.abortMessage.isEmpty ? LiveRules.aborted : next.abortMessage, kind: .warning)
        }
        answered = next.players.contains { $0.userId == selfId && $0.choice != nil }
    }

    private func fail(_ call: LiveCall) {
        if call.code == "AUTH_EXPIRED" {
            onAuthExpired(call.message.isEmpty ? "登录已失效" : call.message)
        } else {
            TopToastCenter.shared.show(message: LiveRules.toastForCode(call.code, fallback: call.message), kind: .warning)
        }
    }
}

private struct LivePrimaryStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .fontWeight(.bold)
            .foregroundStyle(.white)
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(Color(red: 0.357, green: 0.424, blue: 1.0), in: RoundedRectangle(cornerRadius: 16))
            .opacity(configuration.isPressed ? 0.85 : 1)
    }
}


private struct ResultsFilterView: View {
    let room: LiveRoom
    let accent: Color
    var onRound2: () -> Void
    var onClose: () -> Void
    @State private var filter = "all"

    var body: some View {
        let answers = (room.results?.yourAnswers ?? []).filter {
            switch filter {
            case "correct": return $0.correct
            case "incorrect": return !$0.correct
            default: return true
            }
        }
        return ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text("结果").font(.title2.bold())
                Text("对 \(room.results?.correctCount ?? 0) · 错 \(room.results?.wrongCount ?? 0)").foregroundStyle(.secondary)
                ForEach(room.results?.rows ?? [], id: \.userId) { row in
                    HStack {
                        Text("#\(row.rank) \(row.name)")
                        Spacer()
                        Text("\(row.raceXp) XP").foregroundStyle(accent).fontWeight(.bold)
                    }
                    .padding()
                    .background(Color.white, in: RoundedRectangle(cornerRadius: 12))
                }
                HStack(spacing: 8) {
                    ForEach([("all","全部"),("correct","正确"),("incorrect","错误")], id: \.0) { key, label in
                        Text(label)
                            .padding(.horizontal, 12).padding(.vertical, 6)
                            .background(filter == key ? accent : Color(white: 0.93), in: Capsule())
                            .foregroundStyle(filter == key ? Color.white : accent)
                            .onTapGesture { filter = key }
                    }
                }
                ForEach(answers, id: \.index) { a in
                    VStack(alignment: .leading, spacing: 4) {
                        Text("第 \(a.index) 题").font(.caption).foregroundStyle(.secondary)
                        Text(a.stem).fontWeight(.semibold)
                        let your = a.yourChoice.flatMap { a.options.indices.contains($0) ? a.options[$0] : nil } ?? "未作答"
                        let correct = a.options.indices.contains(a.correctIndex) ? a.options[a.correctIndex] : ""
                        Text("你的答案：\(your)")
                        Text("正确答案：\(correct)").foregroundStyle(.green)
                        Text(a.correct ? "+\(a.xp) XP · \(a.timeMs)ms" : "+0 XP · \(a.timeMs)ms")
                            .foregroundStyle(a.correct ? .green : .red)
                    }
                    .padding()
                    .background(Color.white, in: RoundedRectangle(cornerRadius: 14))
                }
                Button("开始第 2 轮", action: onRound2).buttonStyle(LivePrimaryStyle())
                Button("离开", action: onClose).frame(maxWidth: .infinity).foregroundStyle(.secondary)
            }.padding(16)
        }
    }
}


private struct LiveQuestionTimerBar: View {
    let room: LiveRoom
    let accent: Color
    @State private var nowMs = Int64(Date().timeIntervalSince1970 * 1000)

    var body: some View {
        let remain = LiveRules.remainingMs(deadlineMs: room.deadlineMs, serverTimeMs: room.serverTimeMs, nowMs: nowMs)
        let sec = Int((remain + 999) / 1000)
        let clamped = min(30, max(0, sec))
        return VStack(alignment: .leading, spacing: 4) {
            ZStack(alignment: .leading) {
                Capsule().fill(Color(white: 0.93)).frame(height: 10)
                Capsule().fill(accent).frame(width: UIScreen.main.bounds.width * CGFloat(clamped) / 30.0 * 0.85, height: 10)
                ForEach(room.answerMarkers, id: \.userId) { marker in
                    let frac = CGFloat(min(30000, max(0, marker.timeMs))) / 30000.0
                    HStack(spacing: 0) {
                        Spacer().frame(width: max(0, UIScreen.main.bounds.width * 0.85 * frac - 7))
                        Circle().fill(accent).frame(width: 14, height: 14)
                            .overlay(Text(String(marker.name.prefix(1))).font(.system(size: 8)).foregroundStyle(.white))
                        Spacer(minLength: 0)
                    }
                }
            }
            .frame(height: 14)
            HStack {
                Text("\(clamped)s").font(.caption).foregroundStyle(.secondary)
                Spacer()
            }
        }
        .onAppear { tick() }
    }

    private func tick() {
        nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) { tick() }
    }
}
