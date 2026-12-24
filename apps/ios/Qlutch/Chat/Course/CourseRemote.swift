import Foundation

enum CourseRemote {
    struct EnsureResult {
        var ok: Bool
        var courseId: String = ""
        var courseTitle: String = ""
        var nodeId: String = ""
        var content: CourseContentPayload? = nil
        var message: String = ""
    }

    struct CourseContentPayload {
        var courseTitle: String
        var steps: [CourseStepPayload]
    }

    struct CourseStepPayload {
        var index: Int
        var title: String
        var explainLead: String
        var listTitle: String
        var items: [(Int, String, String)]
        var closing: String
        var questions: [CourseQuestionPayload]
        var explainMoreLead: String
        var moreDetailsLead: String
    }

    struct CourseQuestionPayload {
        var id: String
        var question: String
        var choices: [(String, String, Bool)]
        var explanation: String
        var hintMode: String
        var hintRemoveOptionId: String
        var hintFirstLetter: String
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
            let (data, resp) = try await URLSession.shared.data(for: req)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            guard (200...299).contains(code),
                  let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let contentObj = root["content"] as? [String: Any],
                  let payload = parseContent(contentObj) else {
                return EnsureResult(ok: false, message: "课程生成失败")
            }
            return EnsureResult(
                ok: true,
                courseId: root["course_id"] as? String ?? "",
                courseTitle: (root["course_title"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? payload.courseTitle,
                nodeId: root["node_id"] as? String ?? "",
                content: payload
            )
        } catch {
            return EnsureResult(ok: false, message: "课程生成失败")
        }
    }

    static func ask(accessToken: String, packId: String, courseId: String, stepIndex: Int, question: String) async -> (Bool, String, [(String, String)]) {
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
            var bullets: [(String, String)] = []
            if let arr = root["bullets"] as? [[String: Any]] {
                for o in arr {
                    bullets.append((o["lead"] as? String ?? "", o["text"] as? String ?? ""))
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
            var items: [(Int, String, String)] = []
            if let arr = explain["items"] as? [[String: Any]] {
                for (j, it) in arr.enumerated() {
                    items.append((it["index"] as? Int ?? j + 1, it["title"] as? String ?? "", it["body"] as? String ?? ""))
                }
            }
            var qs: [CourseQuestionPayload] = []
            if let qarr = s["questions"] as? [[String: Any]] {
                for (j, q) in qarr.enumerated() {
                    let correctIds = q["correct_option_ids"] as? [String] ?? []
                    let correct = correctIds.first ?? ""
                    var choices: [(String, String, Bool)] = []
                    if let carr = q["choices"] as? [[String: Any]] {
                        for c in carr {
                            let id = c["option_id"] as? String ?? ""
                            choices.append((id, c["text"] as? String ?? "", id == correct))
                        }
                    }
                    let hint = q["hint"] as? [String: Any] ?? [:]
                    qs.append(CourseQuestionPayload(
                        id: "s\(s["index"] as? Int ?? i + 1)-q\(j)",
                        question: q["question"] as? String ?? "",
                        choices: choices,
                        explanation: q["explanation"] as? String ?? "",
                        hintMode: hint["mode"] as? String ?? "",
                        hintRemoveOptionId: hint["remove_option_id"] as? String ?? "",
                        hintFirstLetter: hint["answer_first_letter"] as? String ?? ""
                    ))
                }
            }
            let follow = s["followups"] as? [String: Any] ?? [:]
            let em = follow["explain_more"] as? [String: Any] ?? [:]
            let md = follow["more_details"] as? [String: Any] ?? [:]
            steps.append(CourseStepPayload(
                index: s["index"] as? Int ?? i + 1,
                title: s["title"] as? String ?? "",
                explainLead: explain["lead"] as? String ?? "",
                listTitle: explain["list_title"] as? String ?? "",
                items: items,
                closing: explain["closing"] as? String ?? "",
                questions: qs,
                explainMoreLead: em["lead"] as? String ?? "",
                moreDetailsLead: md["lead"] as? String ?? ""
            ))
        }
        return CourseContentPayload(courseTitle: obj["course_title"] as? String ?? "", steps: steps)
    }
}
