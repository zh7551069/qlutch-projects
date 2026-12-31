import Foundation

struct LivePlayer: Equatable {
    var userId: String
    var name: String
    var avatar: String = ""
    var online: Bool = true
    var isHost: Bool = false
    var raceXp: Int = 0
    var questionTimeMs: Int64 = 0
    var choice: Int? = nil
    var correct: Bool? = nil
}

struct LiveQuestion: Equatable {
    var index: Int
    var stem: String
    var options: [String]
}

struct LiveConfig: Equatable {
    var packId: String = ""
    var packTitle: String = ""
    var questionCount: Int = 10
    var skipInterruptions: Bool = false
    var anyTopic: String = ""
    var packCardTotal: Int = 0
}

struct LiveLeaderRow: Equatable {
    var rank: Int
    var userId: String
    var name: String
    var raceXp: Int
}

struct LivePowerUp: Equatable {
    var deadlineMs: Int64
    var selected: [String: String]
}

struct LiveBet: Equatable {
    var deadlineMs: Int64
    var defaultAmount: Int
    var minAmount: Int
    var maxAmount: Int
    var step: Int
    var targetUserId: String
    var targetName: String
    var targetRank: Int
}

struct LiveProgress: Equatable {
    var percent: Int
    var remaining: Int
    var showRemaining: Bool
}

struct LiveAnswerMarker: Equatable {
    var userId: String
    var name: String
    var avatar: String = ""
    var timeMs: Int64
}

struct LiveAnswerReview: Equatable {
    var index: Int
    var stem: String
    var options: [String]
    var yourChoice: Int?
    var correctIndex: Int
    var correct: Bool
    var xp: Int
    var timeMs: Int64 = 0
}

struct LiveResults: Equatable {
    var rows: [LiveLeaderRow]
    var yourAnswers: [LiveAnswerReview]
    var correctCount: Int
    var wrongCount: Int
}

struct LiveLeaveNotice: Equatable {
    var name: String
    var atMs: Int64
    var text: String
}

struct LiveChatMessage: Equatable {
    var id: String
    var userId: String
    var name: String
    var kind: String
    var text: String
    var atMs: Int64
}

struct LiveReaction: Equatable {
    var id: String
    var userId: String
    var name: String
    var emoji: String
    var atMs: Int64
}

struct LiveRoom: Equatable {
    var roomId: String
    var code: String
    var phase: String
    var config: LiveConfig
    var players: [LivePlayer]
    var hostUserId: String
    var questionIndex: Int
    var questionTotal: Int
    var question: LiveQuestion?
    var deadlineMs: Int64
    var leaderboard: [LiveLeaderRow]
    var powerUp: LivePowerUp?
    var bet: LiveBet?
    var progress: LiveProgress?
    var results: LiveResults?
    var leaveNotices: [LiveLeaveNotice]
    var serverTimeMs: Int64
    var inviteUrl: String
    var greyedOptions: [Int]
    var shuffleSeed: Int64
    var questionXp: Int = 0
    var canAdvance: Bool = false
    var answerMarkers: [LiveAnswerMarker] = []
    var viewerUserId: String
    var eventSeq: Int64
    var revealAnswer: Int?
    var abortMessage: String
    var messages: [LiveChatMessage] = []
    var reactions: [LiveReaction] = []
}

struct LiveCall {
    var status: Int
    var text: String
    var room: LiveRoom? = nil
    var code: String = ""
    var message: String = ""
}

enum LiveJSON {
    static func room(from text: String) -> LiveRoom? {
        guard let data = text.data(using: .utf8),
              let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        let obj: [String: Any]
        if let nested = root["room"] as? [String: Any] { obj = nested }
        else if root["room_id"] != nil { obj = root }
        else { return nil }
        return parseRoom(obj)
    }

    private static func parseRoom(_ o: [String: Any]) -> LiveRoom {
        let cfg = o["config"] as? [String: Any] ?? [:]
        let q = o["question"] as? [String: Any]
        let power = o["power_up"] as? [String: Any]
        let bet = o["bet"] as? [String: Any]
        let progress = o["team_progress"] as? [String: Any]
        let results = o["results"] as? [String: Any]
        return LiveRoom(
            roomId: o["room_id"] as? String ?? "",
            code: o["code"] as? String ?? "",
            phase: o["phase"] as? String ?? "",
            config: LiveConfig(
                packId: cfg["pack_id"] as? String ?? "",
                packTitle: cfg["pack_title"] as? String ?? "",
                questionCount: cfg["question_count"] as? Int ?? 10,
                skipInterruptions: cfg["skip_interruptions"] as? Bool ?? false,
                anyTopic: cfg["any_topic"] as? String ?? "",
                packCardTotal: cfg["pack_card_total"] as? Int ?? 0
            ),
            players: (o["players"] as? [[String: Any]] ?? []).map { p in
                LivePlayer(
                    userId: p["user_id"] as? String ?? "",
                    name: p["name"] as? String ?? "",
                    avatar: p["avatar"] as? String ?? "",
                    online: p["online"] as? Bool ?? true,
                    isHost: p["is_host"] as? Bool ?? false,
                    raceXp: p["race_xp"] as? Int ?? 0,
            questionTimeMs: int64(p["question_time_ms"]),
                    choice: p["choice"] as? Int,
                    correct: p["correct"] as? Bool
                )
            },
            hostUserId: o["host_user_id"] as? String ?? "",
            questionIndex: o["question_index"] as? Int ?? 0,
            questionTotal: o["question_total"] as? Int ?? 0,
            question: q.map {
                LiveQuestion(index: $0["index"] as? Int ?? 0, stem: $0["stem"] as? String ?? "", options: $0["options"] as? [String] ?? [])
            },
            deadlineMs: int64(o["deadline_ms"]),
            leaderboard: (o["leaderboard"] as? [[String: Any]] ?? []).map {
                LiveLeaderRow(rank: $0["rank"] as? Int ?? 0, userId: $0["user_id"] as? String ?? "", name: $0["name"] as? String ?? "", raceXp: $0["race_xp"] as? Int ?? 0)
            },
            powerUp: power.map { LivePowerUp(deadlineMs: int64($0["deadline_ms"]), selected: $0["selected"] as? [String: String] ?? [:]) },
            bet: bet.map {
                LiveBet(
                    deadlineMs: int64($0["deadline_ms"]),
                    defaultAmount: $0["default_amount"] as? Int ?? 50,
                    minAmount: $0["min_amount"] as? Int ?? 10,
                    maxAmount: $0["max_amount"] as? Int ?? 100,
                    step: $0["step"] as? Int ?? 10,
                    targetUserId: $0["target_user_id"] as? String ?? "",
                    targetName: $0["target_name"] as? String ?? "",
                    targetRank: $0["target_rank"] as? Int ?? 0
                )
            },
            progress: progress.map {
                LiveProgress(percent: $0["percent"] as? Int ?? 0, remaining: $0["remaining_questions"] as? Int ?? 0, showRemaining: $0["show_remaining"] as? Bool ?? false)
            },
            results: results.map { parseResults($0) },
            leaveNotices: (o["leave_notices"] as? [[String: Any]] ?? []).map {
                LiveLeaveNotice(name: $0["name"] as? String ?? "", atMs: int64($0["at_ms"]), text: $0["text"] as? String ?? "")
            },
            serverTimeMs: int64(o["server_time_ms"]),
            inviteUrl: o["invite_url"] as? String ?? "",
            greyedOptions: o["greyed_options"] as? [Int] ?? [],
            shuffleSeed: int64(o["shuffle_seed"]),
            questionXp: o["question_xp"] as? Int ?? 0,
            canAdvance: o["can_advance"] as? Bool ?? false,
            answerMarkers: Self.parseAnswerMarkers(o["answer_markers"] as? [[String: Any]]),
            viewerUserId: o["viewer_user_id"] as? String ?? "",
            eventSeq: int64(o["event_seq"]),
            revealAnswer: o["reveal_answer"] as? Int,
            abortMessage: o["abort_message"] as? String ?? "",
            messages: ((o["messages"] as? [[String: Any]]) ?? []).map { m in LiveChatMessage(id: m["id"] as? String ?? "", userId: m["user_id"] as? String ?? "", name: m["name"] as? String ?? "", kind: m["kind"] as? String ?? "", text: m["text"] as? String ?? "", atMs: int64(m["at_ms"])) },
            reactions: ((o["reactions"] as? [[String: Any]]) ?? []).map { m in LiveReaction(id: m["id"] as? String ?? "", userId: m["user_id"] as? String ?? "", name: m["name"] as? String ?? "", emoji: m["emoji"] as? String ?? "", atMs: int64(m["at_ms"])) }
        )
    }

    private static func parseResults(_ o: [String: Any]) -> LiveResults {
        let answers = (o["your_answers"] as? [[String: Any]] ?? []).map {
            LiveAnswerReview(
                index: $0["index"] as? Int ?? 0,
                stem: $0["stem"] as? String ?? "",
                options: $0["options"] as? [String] ?? [],
                yourChoice: $0["your_choice"] as? Int,
                correctIndex: $0["correct_index"] as? Int ?? 0,
                correct: $0["correct"] as? Bool ?? false,
                xp: $0["xp"] as? Int ?? 0, timeMs: int64($0["time_ms"])
            )
        }
        let rows = (o["rows"] as? [[String: Any]] ?? []).map {
            LiveLeaderRow(rank: $0["rank"] as? Int ?? 0, userId: $0["user_id"] as? String ?? "", name: $0["name"] as? String ?? "", raceXp: $0["race_xp"] as? Int ?? 0)
        }
        return LiveResults(rows: rows, yourAnswers: answers, correctCount: o["correct_count"] as? Int ?? 0, wrongCount: o["wrong_count"] as? Int ?? 0)
    }

    private static func parseAnswerMarkers(_ rows: [[String: Any]]?) -> [LiveAnswerMarker] {
        guard let rows else { return [] }
        return rows.map {
            LiveAnswerMarker(
                userId: $0["user_id"] as? String ?? "",
                name: $0["name"] as? String ?? "",
                avatar: $0["avatar"] as? String ?? "",
                timeMs: int64($0["time_ms"])
            )
        }
    }

    private static func int64(_ v: Any?) -> Int64 {
        if let i = v as? Int64 { return i }
        if let i = v as? Int { return Int64(i) }
        if let i = v as? NSNumber { return i.int64Value }
        return 0
    }
}
