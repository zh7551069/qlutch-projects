import SwiftUI

struct LiveRoomChromeOverlay: View {
    let room: LiveRoom
    @Binding var chatOpen: Bool
    @Binding var emojiOpen: Bool
    @Binding var chatDraft: String
    let accessToken: String
    var onRoom: (LiveRoom) -> Void
    var onFail: (LiveCall) -> Void

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack {
                HStack {
                    Spacer()
                    VStack(alignment: .trailing) {
                        ForEach(Array(room.reactions.suffix(5)), id: \.id) { rx in
                            Text("\(rx.name) \(rx.emoji)")
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(Color.white.opacity(0.92), in: Capsule())
                        }
                    }
                }
                .padding(.top, 8)
                .padding(.trailing, 12)
                Spacer()
                    .allowsHitTesting(false)
            }
            .allowsHitTesting(!room.reactions.isEmpty)

            HStack {
                Button(chatOpen ? "关闭" : "消息") {
                    chatOpen.toggle()
                    if chatOpen { emojiOpen = false }
                }
                .frame(width: 48, height: 48)
                .background(Color(white: 0.93), in: Circle())
                Spacer().allowsHitTesting(false)
                Button(emojiOpen ? "关闭" : "表情") {
                    emojiOpen.toggle()
                    if emojiOpen { chatOpen = false }
                }
                .frame(width: 48, height: 48)
                .background(Color(white: 0.93), in: Circle())
            }
            .padding(16)

            if emojiOpen {
                VStack(alignment: .trailing, spacing: 8) {
                    HStack {
                        ForEach(["👍", "❤️", "😂", "🔥", "👏", "🎉"], id: \.self) { e in
                            Button(e) { sendReaction(e) }
                        }
                    }
                    ForEach(["加油！", "好快！", "再来！"], id: \.self) { phrase in
                        Button(phrase) { sendReaction(phrase) }
                    }
                }
                .padding()
                .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
                .padding(.trailing, 16)
                .padding(.bottom, 72)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
            }

            if chatOpen {
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        Text("消息").fontWeight(.bold)
                        Spacer()
                        Button("关闭") { chatOpen = false }
                    }
                    ScrollView {
                        VStack(alignment: .leading, spacing: 6) {
                            ForEach(Array(room.messages.suffix(50)), id: \.id) { m in
                                Text(m.kind == "system" ? m.text : "\(m.name): \(m.text)")
                                    .foregroundStyle(m.kind == "system" ? .secondary : .primary)
                                    .font(.footnote)
                            }
                        }
                    }
                    HStack {
                        Text("图片").foregroundStyle(.secondary)
                        Text("语音").foregroundStyle(.secondary)
                        TextField("Type message", text: $chatDraft)
                            .textFieldStyle(.roundedBorder)
                        Button("发送") {
                            let text = chatDraft.trimmingCharacters(in: .whitespacesAndNewlines)
                            guard !text.isEmpty else { return }
                            chatDraft = ""
                            Task {
                                let call = await LiveRemote.postMessage(accessToken: accessToken, roomId: room.roomId, text: text)
                                await MainActor.run {
                                    if let next = call.room { onRoom(next) } else { onFail(call) }
                                }
                            }
                        }
                    }
                }
                .padding()
                .frame(maxWidth: .infinity)
                .frame(height: 320)
                .background(Color.white)
            }
        }
    }

    private func sendReaction(_ emoji: String) {
        Task {
            let call = await LiveRemote.postReaction(accessToken: accessToken, roomId: room.roomId, emoji: emoji)
            if let next = call.room {
                await MainActor.run { onRoom(next) }
            }
        }
    }
}
