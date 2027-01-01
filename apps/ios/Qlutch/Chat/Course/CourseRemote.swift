import Foundation

enum CourseRemote {
    struct ExplainBlockPayload: Equatable {
        var type: String
        var text: String = ""
        var title: String = ""
        var underlines: [String] = []
        var items: [CourseListItemPayload] = []
    }

    struct AnswerResultPayload: Equatable {
        var correct: Bool = false
        var selectedId: String = ""
        var wrongIds: [String] = []
        var showedAnswer: Bool = false
        var hintUsed: Int = 0
        var everWrong: Bool = false
        var settledCorrect: Bool = false
    }

    struct EnsureResult {
        var ok: Bool
        var courseId: String = ""
        var courseTitle: String = ""
        var nodeId: String = ""
        var content: CourseContentPayload? = nil
        var accentColor: String = "#6C5CE7"
        var deletedStepIndexes: [Int] = []
        var learnedExplains: [String] = []
        var practicedQuestions: [String] = []
        var answerResults: [String: AnswerResultPayload] = [:]
        var courseXp: Int = 0
        var combo: Int = 0
        var maxCombo: Int = 0
        var yellowHearts: Int = 0
        var hintRemaining: Int = 5
        var hintInventory: Int = 0
        var blocksByStep: [Int: [ExplainBlockPayload]] = [:]
        var s03PromptMismatch: String = ""
        var message: String = ""
    }

    struct CourseContentPayload: Equatable {
        var courseTitle: String
        var steps: [CourseStepPayload]
    }

    struct CourseListItemPayload: Equatable {
        var index: Int
        var title: String
        var body: String
    }

    struct CourseChoicePayload: Equatable {
        var id: String
        var text: String
        var correct: Bool
    }

    struct CourseFollowBulletPayload: Equatable {
        var lead: String
        var text: String
    }

    struct CourseStepPayload: Equatable {
        var index: Int
        var title: String
        var explainLead: String
        var listTitle: String
        var items: [CourseListItemPayload]
        var closing: String
        var questions: [CourseQuestionPayload]
        var explainMoreLead: String
        var explainMoreBullets: [CourseFollowBulletPayload]
        var moreDetailsLead: String
        var moreDetailsBullets: [CourseFollowBulletPayload]
    }

    struct CourseQuestionPayload: Equatable {
        var id: String
        var question: String
        var choices: [CourseChoicePayload]
        var explanation: String
        var hintMode: String
        var hintRemoveOptionId: String
        var hintFirstLetter: String
        var cardType: String = "single_choice"
    }


    /// 带登录会话：先取有效 access token；401 AUTH_EXPIRED 时再刷新并重试一次。
    private static func authorizedData(accessToken: String, request: URLRequest) async -> (Data, Int) {
        let effective = await AuthSession.shared.validBearer(accessToken)
        func once(_ token: String) async -> (Data, Int) {
            var req = request
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            do {
                let (data, resp) = try await URLSession.shared.data(for: req)
                let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
                return (data, code)
            } catch {
                return (Data(), 0)
            }
        }
        let first = await once(effective)
        let body = String(data: first.0, encoding: .utf8) ?? ""
        guard first.1 == 401, body.contains("AUTH_EXPIRED") else { return first }
        guard let fresh = await AuthSession.shared.refresh(stale: effective) else {
            return AuthSession.shared.hasSession ? (Data(), 0) : first
        }
        return await once(fresh)
    }

    static func ensure(accessToken: String, packId: String, nodeId: String) async -> EnsureResult {
        guard let encoded = packId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) else {
            return EnsureResult(ok: false, message: "课程生成失败")
        }
        var req = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/knowledge/packs").appendingPathComponent(encoded).appendingPathComponent("step-courses"))
        req.httpMethod = "POST"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: ["node_id": nodeId])
        do {
            let (data, code) = await authorizedData(accessToken: accessToken, request: req)
            guard (200...299).contains(code),
                  let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let contentObj = root["content"] as? [String: Any],
                  let payload = parseContent(contentObj) else {
                return EnsureResult(ok: false, message: "课程生成失败")
            }
            let deleted = (root["deleted_step_indexes"] as? [Any])?.compactMap { $0 as? Int } ?? []
            let progress = root["progress"] as? [String: Any] ?? [:]
            let learned = (progress["learned_explains"] as? [Any])?.compactMap { $0 as? String } ?? []
            let practiced = (progress["practiced_questions"] as? [Any])?.compactMap { $0 as? String } ?? []
            let answersObj = root["answer_results"] as? [String: Any] ?? [:]
            var answers: [String: AnswerResultPayload] = [:]
            for (k, v) in answersObj {
                guard let item = v as? [String: Any] else { continue }
                answers[k] = AnswerResultPayload(
                    correct: item["correct"] as? Bool ?? false,
                    selectedId: item["selected_id"] as? String ?? "",
                    wrongIds: (item["wrong_ids"] as? [Any])?.compactMap { $0 as? String } ?? [],
                    showedAnswer: item["showed_answer"] as? Bool ?? false,
                    hintUsed: item["hint_used"] as? Int ?? 0,
                    everWrong: item["ever_wrong"] as? Bool ?? false,
                    settledCorrect: item["settled_correct"] as? Bool ?? false
                )
            }
            return EnsureResult(
                ok: true,
                courseId: root["course_id"] as? String ?? "",
                courseTitle: (root["course_title"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? payload.courseTitle,
                nodeId: root["node_id"] as? String ?? "",
                content: payload,
                accentColor: (root["accent_color"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "#6C5CE7",
                deletedStepIndexes: deleted,
                learnedExplains: learned,
                practicedQuestions: practiced,
                answerResults: answers,
                courseXp: progress["course_xp"] as? Int ?? 0,
                combo: progress["combo"] as? Int ?? 0,
                maxCombo: progress["max_combo"] as? Int ?? 0,
                yellowHearts: progress["yellow_hearts"] as? Int ?? 0,
                hintRemaining: Self.jsonInt(root["hint_remaining_today"], fallback: 5),
                hintInventory: Self.jsonInt(root["hint_inventory"], fallback: 0),
                blocksByStep: parseBlocksByStep(payload: payload, root: root),
                s03PromptMismatch: root["s03_prompt_mismatch"] as? String ?? ""
            )
        } catch {
            return EnsureResult(ok: false, message: "课程生成失败")
        }
    }

    static func ensureNewVersion(accessToken: String, packId: String, courseTitle: String) async -> EnsureResult {
        guard let encoded = packId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) else {
            return EnsureResult(ok: false, message: "课程生成失败")
        }
        var req = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/knowledge/packs").appendingPathComponent(encoded).appendingPathComponent("step-courses"))
        req.httpMethod = "POST"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: ["node_id": "", "new_version": true, "course_title": courseTitle])
        do {
            let (data, code) = await authorizedData(accessToken: accessToken, request: req)
            guard (200...299).contains(code),
                  let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let contentObj = root["content"] as? [String: Any],
                  let payload = parseContent(contentObj) else {
                return EnsureResult(ok: false, message: "课程生成失败")
            }
            let deleted = (root["deleted_step_indexes"] as? [Any])?.compactMap { $0 as? Int } ?? []
            let progress = root["progress"] as? [String: Any] ?? [:]
            let learned = (progress["learned_explains"] as? [Any])?.compactMap { $0 as? String } ?? []
            let practiced = (progress["practiced_questions"] as? [Any])?.compactMap { $0 as? String } ?? []
            let answersObj = root["answer_results"] as? [String: Any] ?? [:]
            var answers: [String: AnswerResultPayload] = [:]
            for (k, v) in answersObj {
                guard let item = v as? [String: Any] else { continue }
                answers[k] = AnswerResultPayload(
                    correct: item["correct"] as? Bool ?? false,
                    selectedId: item["selected_id"] as? String ?? "",
                    wrongIds: (item["wrong_ids"] as? [Any])?.compactMap { $0 as? String } ?? [],
                    showedAnswer: item["showed_answer"] as? Bool ?? false,
                    hintUsed: item["hint_used"] as? Int ?? 0,
                    everWrong: item["ever_wrong"] as? Bool ?? false,
                    settledCorrect: item["settled_correct"] as? Bool ?? false
                )
            }
            return EnsureResult(
                ok: true,
                courseId: root["course_id"] as? String ?? "",
                courseTitle: (root["course_title"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? payload.courseTitle,
                nodeId: root["node_id"] as? String ?? "",
                content: payload,
                accentColor: (root["accent_color"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "#6C5CE7",
                deletedStepIndexes: deleted,
                learnedExplains: learned,
                practicedQuestions: practiced,
                answerResults: answers,
                courseXp: progress["course_xp"] as? Int ?? 0,
                combo: progress["combo"] as? Int ?? 0,
                maxCombo: progress["max_combo"] as? Int ?? 0,
                yellowHearts: progress["yellow_hearts"] as? Int ?? 0,
                hintRemaining: Self.jsonInt(root["hint_remaining_today"], fallback: 5),
                hintInventory: Self.jsonInt(root["hint_inventory"], fallback: 0),
                blocksByStep: parseBlocksByStep(payload: payload, root: root),
                s03PromptMismatch: root["s03_prompt_mismatch"] as? String ?? ""
            )
        } catch {
            return EnsureResult(ok: false, message: "课程生成失败")
        }
    }

    static func ask(accessToken: String, packId: String, courseId: String, stepIndex: Int, question: String) async -> (Bool, String, [CourseFollowBulletPayload]) {
        guard let p = packId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let c = courseId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) else {
            return (false, "", [])
        }
        var req = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/knowledge/packs").appendingPathComponent(p).appendingPathComponent("step-courses").appendingPathComponent(c).appendingPathComponent("asks"))
        req.httpMethod = "POST"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: ["step_index": stepIndex, "question": question])
        do {
            let (data, resp) = try await URLSession.shared.data(for: req)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            guard (200...299).contains(code),
                  let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let lead = root["lead"] as? String, !lead.isEmpty else {
                return (false, "", [])
            }
            var bullets: [CourseFollowBulletPayload] = []
            if let arr = root["bullets"] as? [[String: Any]] {
                for o in arr {
                    bullets.append(CourseFollowBulletPayload(lead: o["lead"] as? String ?? "", text: o["text"] as? String ?? ""))
                }
            }
            return (true, lead, bullets)
        } catch {
            return (false, "", [])
        }
    }

    private static func parseContent(_ obj: [String: Any]) -> CourseContentPayload? {
        guard let stepsArr = obj["steps"] as? [[String: Any]], !stepsArr.isEmpty else { return nil }
        var steps: [CourseStepPayload] = []
        for (i, s) in stepsArr.enumerated() {
            let explain = s["explain"] as? [String: Any] ?? [:]
            var items: [CourseListItemPayload] = []
            if let arr = explain["items"] as? [[String: Any]] {
                for (j, it) in arr.enumerated() {
                    items.append(CourseListItemPayload(
                        index: it["index"] as? Int ?? j + 1,
                        title: it["title"] as? String ?? "",
                        body: it["body"] as? String ?? ""
                    ))
                }
            }
            var qs: [CourseQuestionPayload] = []
            if let qarr = s["questions"] as? [[String: Any]] {
                for (j, q) in qarr.enumerated() {
                    let correctIds = Set(q["correct_option_ids"] as? [String] ?? [])
                    let rawType = (q["card_type"] as? String) ?? (q["type"] as? String) ?? ""
                    let cardType: String = {
                        switch rawType {
                        case "multiple_choice", "multi": return "multiple_choice"
                        case "true_false", "truefalse", "judge": return "true_false"
                        default: return "single_choice"
                        }
                    }()
                    var choices: [CourseChoicePayload] = []
                    if let carr = q["choices"] as? [[String: Any]] {
                        for c in carr {
                            let id = c["option_id"] as? String ?? ""
                            choices.append(CourseChoicePayload(id: id, text: c["text"] as? String ?? "", correct: correctIds.contains(id)))
                        }
                    }
                    let hint = q["hint"] as? [String: Any] ?? [:]
                    let stepIndex = s["index"] as? Int ?? i + 1
                    qs.append(CourseQuestionPayload(
                        id: "s\(stepIndex)-q\(j)",
                        question: q["question"] as? String ?? "",
                        choices: choices,
                        explanation: q["explanation"] as? String ?? "",
                        hintMode: hint["mode"] as? String ?? "",
                        hintRemoveOptionId: hint["remove_option_id"] as? String ?? "",
                        hintFirstLetter: hint["answer_first_letter"] as? String ?? "",
                        cardType: cardType
                    ))
                }
            }
            let follow = s["followups"] as? [String: Any] ?? [:]
            let em = follow["explain_more"] as? [String: Any] ?? [:]
            let md = follow["more_details"] as? [String: Any] ?? [:]
            func bullets(_ o: [String: Any]) -> [CourseFollowBulletPayload] {
                var out: [CourseFollowBulletPayload] = []
                if let arr = o["bullets"] as? [[String: Any]] {
                    for b in arr {
                        out.append(CourseFollowBulletPayload(lead: b["lead"] as? String ?? "", text: b["text"] as? String ?? ""))
                    }
                }
                return out
            }
            steps.append(CourseStepPayload(
                index: s["index"] as? Int ?? i + 1,
                title: s["title"] as? String ?? "",
                explainLead: explain["lead"] as? String ?? "",
                listTitle: explain["list_title"] as? String ?? "",
                items: items,
                closing: explain["closing"] as? String ?? "",
                questions: qs,
                explainMoreLead: em["lead"] as? String ?? "",
                explainMoreBullets: bullets(em),
                moreDetailsLead: md["lead"] as? String ?? "",
                moreDetailsBullets: bullets(md)
            ))
        }
        return CourseContentPayload(courseTitle: obj["course_title"] as? String ?? "", steps: steps)
    }


    struct AnswerRemoteResult {
        var ok: Bool
        var correct: Bool = false
        var alreadySettled: Bool = false
        var xpDelta: Int = 0
        var coinsDelta: Int = 0
        var combo: Int = 0
        var maxCombo: Int = 0
        var courseXp: Int = 0
        var focusRemaining: Int = 0
        var yellowHeartCount: Int = 0
        var hintRemaining: Int = 0
        var hintInventory: Int = 0
        var checkIn: Bool = false
        var eggDropped: Bool = false
        var yellowDropped: Bool = false
        var streakDayCount: Int? = nil
        var practiceDay: String = ""
        var streakDayTextShown: Bool = false
        var focusExhausted: Bool = false
        var message: String = ""
    }

    struct HintRemoteResult {
        var ok: Bool
        var mode: String = ""
        var removeOptionId: String = ""
        var answerFirstLetter: String = ""
        var text: String = ""
        var hintRemaining: Int = 0
        var hintInventory: Int = 0
        var message: String = ""
    }

    private static func courseURL(packId: String, courseId: String, suffix: String = "") -> URL? {
        guard let p = packId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let c = courseId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) else { return nil }
        var url = ApiConfig.baseURL
            .appendingPathComponent("v1/knowledge/packs")
            .appendingPathComponent(p)
            .appendingPathComponent("step-courses")
            .appendingPathComponent(c)
        if !suffix.isEmpty {
            url = url.appendingPathComponent(suffix)
        }
        return url
    }

    static func delete(accessToken: String, packId: String, courseId: String) async -> EnsureResult {
        guard let url = courseURL(packId: packId, courseId: courseId) else {
            return EnsureResult(ok: false, message: "删除失败")
        }
        var req = URLRequest(url: url)
        req.httpMethod = "DELETE"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        do {
            let (_, resp) = try await URLSession.shared.data(for: req)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            return EnsureResult(ok: (200...299).contains(code), message: (200...299).contains(code) ? "" : "删除失败")
        } catch {
            return EnsureResult(ok: false, message: "删除失败")
        }
    }

    static func regenerate(accessToken: String, packId: String, courseId: String) async -> EnsureResult {
        guard let url = courseURL(packId: packId, courseId: courseId, suffix: "regenerate") else {
            return EnsureResult(ok: false, message: "课程生成失败")
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = Data("{}".utf8)
        return await parseEnsureResponse(accessToken: accessToken, req)
    }

    static func saveDeletedSteps(accessToken: String, packId: String, courseId: String, indexes: [Int]) async -> EnsureResult {
        guard let url = courseURL(packId: packId, courseId: courseId, suffix: "deleted-steps") else {
            return EnsureResult(ok: false, message: "保存失败")
        }
        var req = URLRequest(url: url)
        req.httpMethod = "PUT"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: ["deleted_step_indexes": indexes])
        return await parseEnsureResponse(accessToken: accessToken, req)
    }

    static func saveProgress(
        accessToken: String,
        packId: String,
        courseId: String,
        learned: [String],
        practiced: [String],
        courseXp: Int,
        combo: Int,
        maxCombo: Int,
        yellowHearts: Int
    ) async -> EnsureResult {
        guard let url = courseURL(packId: packId, courseId: courseId, suffix: "progress") else {
            return EnsureResult(ok: false, message: "保存失败")
        }
        var req = URLRequest(url: url)
        req.httpMethod = "PUT"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        let body: [String: Any] = [
            "learned_explains": learned,
            "practiced_questions": practiced,
            "course_xp": courseXp,
            "combo": combo,
            "max_combo": maxCombo,
            "yellow_hearts": yellowHearts,
        ]
        req.httpBody = try? JSONSerialization.data(withJSONObject: body)
        return await parseEnsureResponse(accessToken: accessToken, req)
    }

    static func answer(
        accessToken: String,
        packId: String,
        courseId: String,
        stepIndex: Int,
        questionIndex: Int,
        selectedId: String,
        showAnswer: Bool
    ) async -> AnswerRemoteResult {
        guard let url = courseURL(packId: packId, courseId: courseId, suffix: "answers") else {
            return AnswerRemoteResult(ok: false, message: "答题失败")
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: [
            "step_index": stepIndex,
            "question_index": questionIndex,
            "selected_id": selectedId,
            "show_answer": showAnswer,
        ])
        do {
            let (data, resp) = try await URLSession.shared.data(for: req)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            guard (200...299).contains(code),
                  let root = try JSONSerialization.jsonObject(with: data) as? [String: Any] else {
                return AnswerRemoteResult(ok: false, message: "答题失败")
            }
            return AnswerRemoteResult(
                ok: true,
                correct: root["correct"] as? Bool ?? false,
                alreadySettled: root["already_settled"] as? Bool ?? false,
                xpDelta: root["xp_delta"] as? Int ?? 0,
                coinsDelta: root["coins_delta"] as? Int ?? 0,
                combo: root["combo"] as? Int ?? 0,
                maxCombo: root["max_combo"] as? Int ?? 0,
                courseXp: root["course_xp"] as? Int ?? 0,
                focusRemaining: root["focus_remaining"] as? Int ?? 0,
                yellowHeartCount: root["yellow_heart_count"] as? Int ?? 0,
                hintRemaining: root["hint_remaining_today"] as? Int ?? 0,
                hintInventory: root["hint_inventory"] as? Int ?? 0,
                checkIn: root["check_in"] as? Bool ?? false,
                eggDropped: root["egg_dropped"] as? Bool ?? false,
                yellowDropped: root["yellow_dropped"] as? Bool ?? false,
                streakDayCount: {
                    if let n = root["streak_day_count"] as? Int { return n }
                    if let n = root["streak_day_count"] as? NSNumber { return n.intValue }
                    return nil
                }(),
                practiceDay: root["practice_day"] as? String ?? "",
                streakDayTextShown: root["streak_day_text_shown"] as? Bool ?? false,
                focusExhausted: root["focus_exhausted"] as? Bool ?? false
            )
        } catch {
            return AnswerRemoteResult(ok: false, message: "答题失败")
        }
    }

    static func confirmRewardDayTextShown(accessToken: String, practiceDay: String) async -> Bool {
        guard !accessToken.isEmpty, !practiceDay.isEmpty else { return false }
        var url = ApiConfig.baseURL.appendingPathComponent("v1/economy/reward-day-text-shown")
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: ["practice_day": practiceDay])
        do {
            let (_, resp) = try await URLSession.shared.data(for: req)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            return (200...299).contains(code)
        } catch {
            return false
        }
    }

    static func hint(accessToken: String, packId: String, courseId: String, stepIndex: Int, questionIndex: Int) async -> HintRemoteResult {
        guard let url = courseURL(packId: packId, courseId: courseId, suffix: "hints") else {
            return HintRemoteResult(ok: false, message: "提示失败")
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: [
            "step_index": stepIndex,
            "question_index": questionIndex,
        ])
        do {
            let (data, resp) = try await URLSession.shared.data(for: req)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            guard (200...299).contains(code),
                  let root = try JSONSerialization.jsonObject(with: data) as? [String: Any] else {
                return HintRemoteResult(ok: false, message: "提示失败")
            }
            let hint = root["hint"] as? [String: Any] ?? [:]
            return HintRemoteResult(
                ok: true,
                mode: hint["mode"] as? String ?? "",
                removeOptionId: hint["remove_option_id"] as? String ?? "",
                answerFirstLetter: hint["answer_first_letter"] as? String ?? "",
                text: hint["text"] as? String ?? "",
                hintRemaining: root["hint_remaining_today"] as? Int ?? 0,
                hintInventory: root["hint_inventory"] as? Int ?? 0
            )
        } catch {
            return HintRemoteResult(ok: false, message: "提示失败")
        }
    }

    private static func parseEnsureResponse(accessToken: String, _ req: URLRequest) async -> EnsureResult {
        do {
            let (data, code) = await authorizedData(accessToken: accessToken, request: req)
            guard (200...299).contains(code),
                  let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let contentObj = root["content"] as? [String: Any],
                  let payload = parseContent(contentObj) else {
                return EnsureResult(ok: false, message: "课程生成失败")
            }
            let deleted = (root["deleted_step_indexes"] as? [Any])?.compactMap { $0 as? Int } ?? []
            let progress = root["progress"] as? [String: Any] ?? [:]
            let learned = (progress["learned_explains"] as? [Any])?.compactMap { $0 as? String } ?? []
            let practiced = (progress["practiced_questions"] as? [Any])?.compactMap { $0 as? String } ?? []
            return EnsureResult(
                ok: true,
                courseId: root["course_id"] as? String ?? "",
                courseTitle: (root["course_title"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? payload.courseTitle,
                nodeId: root["node_id"] as? String ?? "",
                content: payload,
                accentColor: (root["accent_color"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "#6C5CE7",
                deletedStepIndexes: deleted,
                learnedExplains: learned,
                practicedQuestions: practiced,
                courseXp: progress["course_xp"] as? Int ?? 0,
                combo: progress["combo"] as? Int ?? 0,
                maxCombo: progress["max_combo"] as? Int ?? 0,
                yellowHearts: progress["yellow_hearts"] as? Int ?? 0,
                hintRemaining: Self.jsonInt(root["hint_remaining_today"], fallback: 5),
                hintInventory: Self.jsonInt(root["hint_inventory"], fallback: 0),
                blocksByStep: parseBlocksByStep(payload: payload, root: root),
                s03PromptMismatch: root["s03_prompt_mismatch"] as? String ?? ""
            )
        } catch {
            return EnsureResult(ok: false, message: "课程生成失败")
        }
    }


    private static func jsonInt(_ value: Any?, fallback: Int) -> Int {
        if let n = value as? Int { return n }
        if let n = value as? NSNumber { return n.intValue }
        return fallback
    }

    private static func parseBlocksByStep(payload: CourseContentPayload, root: [String: Any]) -> [Int: [ExplainBlockPayload]] {
        // Prefer content.steps[].explain.blocks from raw root
        var out: [Int: [ExplainBlockPayload]] = [:]
        guard let content = root["content"] as? [String: Any],
              let steps = content["steps"] as? [[String: Any]] else { return out }
        for (i, s) in steps.enumerated() {
            let idx = s["index"] as? Int ?? i + 1
            let explain = s["explain"] as? [String: Any] ?? [:]
            guard let blocks = explain["blocks"] as? [[String: Any]], !blocks.isEmpty else { continue }
            var list: [ExplainBlockPayload] = []
            for b in blocks {
                var items: [CourseListItemPayload] = []
                if let arr = b["items"] as? [[String: Any]] {
                    for (j, it) in arr.enumerated() {
                        items.append(CourseListItemPayload(
                            index: it["index"] as? Int ?? j + 1,
                            title: it["title"] as? String ?? "",
                            body: it["body"] as? String ?? ""
                        ))
                    }
                }
                list.append(ExplainBlockPayload(
                    type: b["type"] as? String ?? "",
                    text: b["text"] as? String ?? "",
                    title: b["title"] as? String ?? "",
                    underlines: ((b["underlines"] as? [Any]) ?? []).compactMap { item -> String? in
                        if let s = item as? String { return s }
                        if let obj = item as? [String: Any] {
                            let t = obj["text"] as? String ?? ""
                            return t.isEmpty ? nil : t
                        }
                        return nil
                    },
                    items: items
                ))
            }
            out[idx] = list
        }
        return out
    }
}
