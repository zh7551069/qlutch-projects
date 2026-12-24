import Foundation

enum AiChatSave {
    struct JobSnapshot {
        let jobId: String
        let packId: String
        let status: String
        let mapReady: Bool
        let progressMessage: String?
    }

    struct PracticeJobSnapshot {
        let jobId: String
        let packId: String
        let status: String
        let progressMessage: String?
        var createdAt: Date? = nil
        var nodeCounts: [AiChatNodeProgress] = []
        var currentNodeTitle: String = ""
        var nodeIndex: Int = 0
        var nodeTotal: Int = 0
    }

    private static func practiceSnapshot(_ job: PracticeCardGenerationJob, createdAt: Date?) -> PracticeJobSnapshot {
        PracticeJobSnapshot(
            jobId: job.job_id,
            packId: job.pack_id,
            status: job.status,
            progressMessage: job.progress_message,
            createdAt: createdAt,
            nodeCounts: job.node_counts.map { AiChatNodeProgress(nodeId: $0.node_id, cards: $0.practice_card_count) },
            currentNodeTitle: job.current_node_title ?? "",
            nodeIndex: job.node_index ?? 0,
            nodeTotal: job.node_total ?? 0
        )
    }

    private static func createdAt(from data: Data) -> Date? {
        guard let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        return AiChatLogic.parseCreatedAt(root["created_at"] as? String)
    }

    struct Prepared {
        let title: String
    }

    struct SaveResult {
        let jobId: String
        let packId: String
        let materialId: String
    }

    static func prepareAndRecognize(photoURLs: [URL]) async -> Prepared? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        var images: [[String: String]] = []
        for url in photoURLs.prefix(5) {
            guard let bytes = try? Data(contentsOf: url), !bytes.isEmpty else { continue }
            images.append([
                "content_type": "image/jpeg",
                "data_base64": bytes.base64EncodedString(),
            ])
        }
        guard !images.isEmpty else { return nil }
        guard let title = try? await recognizeTitle(images: images, bearer: bearer), !title.isEmpty else { return nil }
        return Prepared(title: title)
    }

    struct UploadOutcome {
        var uploaded: [String: String]
        var allUploaded: Bool
        var firstMaterialId: String
    }

    /// 保存失败时也能把已 PUT 成功的照片带回界面，下次保存或开始课程不重复上传。
    final class UploadProgress {
        var uploaded: [String: String]
        /// 本次保存成功写回知识包的标题；没写回则为 nil。
        var writtenTitle: String? = nil
        init(_ uploaded: [String: String]) { self.uploaded = uploaded }
    }

    /// 按顺序上传还没传成功的照片，跳过 uploaded 里已记录的本地 URL。
    /// 读不到的照片与原保存导入一样跳过；任一上传失败即停止，allUploaded 为 false。
    /// firstMaterialId 为列表中第一张已成功照片的 material_id；调用方只在 allUploaded 为 true 时写入状态。
    static func uploadMissingPhotos(
        photoURLs: [URL],
        packId: String,
        uploaded: [String: String],
        bearer: String,
        client: QlutchClient
    ) async -> UploadOutcome {
        let urls = Array(photoURLs.prefix(5))
        var done = uploaded
        var all = !urls.isEmpty
        for url in urls {
            let key = url.absoluteString
            if done[key] != nil { continue }
            guard let bytes = try? Data(contentsOf: url), !bytes.isEmpty else { continue }
            do {
                let upload = try await client.createKnowledgeMaterialUploadUrl(
                    body: MaterialUploadUrlRequest(
                        pack_id: packId,
                        source: MaterialSourceCamera,
                        content_type: "image/jpeg",
                        byte_size: bytes.count,
                        filename: url.lastPathComponent
                    ),
                    bearer: bearer
                )
                guard (200..<300).contains(upload.statusCode), let putURL = URL(string: upload.body.upload_url) else {
                    all = false
                    break
                }
                var req = URLRequest(url: putURL)
                req.httpMethod = upload.body.upload_method.isEmpty ? "PUT" : upload.body.upload_method
                for (k, v) in upload.body.upload_headers { req.setValue(v, forHTTPHeaderField: k) }
                req.httpBody = bytes
                let (_, resp) = try await URLSession.shared.data(for: req)
                guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
                    all = false
                    break
                }
                done[key] = upload.body.material_id
            } catch {
                all = false
                break
            }
        }
        let first = urls.compactMap { done[$0.absoluteString] }.first ?? ""
        return UploadOutcome(uploaded: done, allUploaded: all && !first.isEmpty, firstMaterialId: first)
    }

    struct CoursePackResult {
        let packId: String
        let uploaded: [String: String]
        let allUploaded: Bool
        let firstMaterialId: String
        /// 本次新建知识包且标题写入成功。复用已有知识包时不写标题，为 false。
        var titleWritten: Bool = false
    }

    /// 分步课程入口：还没有知识包时建包并写入标题，再上传照片；已有 existingPackId 时复用，只补没传成功的照片。
    /// 不创建记忆模式导入作业。失败时若知识包已建出仍返回 packId，便于重试复用。
    static func prepareCoursePack(
        photoURLs: [URL],
        packName: String,
        existingPackId: String = "",
        uploaded: [String: String] = [:]
    ) async -> CoursePackResult {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else {
            return CoursePackResult(packId: existingPackId, uploaded: uploaded, allUploaded: false, firstMaterialId: "")
        }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        var packId = existingPackId
        var titleWritten = false
        if packId.isEmpty {
            // 只在新建知识包时写标题；复用已有知识包时不写，避免改掉它当前的标题。
            guard let pack = try? await client.createKnowledgePack(bearer: bearer),
                  (200..<300).contains(pack.statusCode) else {
                return CoursePackResult(packId: "", uploaded: uploaded, allUploaded: false, firstMaterialId: "")
            }
            packId = pack.body.pack_id
            do {
                try await setPackTitle(packId: packId, title: packName, bearer: bearer)
                titleWritten = true
            } catch {
                return CoursePackResult(packId: packId, uploaded: uploaded, allUploaded: false, firstMaterialId: "")
            }
        }
        let outcome = await uploadMissingPhotos(photoURLs: photoURLs, packId: packId, uploaded: uploaded, bearer: bearer, client: client)
        return CoursePackResult(packId: packId, uploaded: outcome.uploaded, allUploaded: outcome.allUploaded, firstMaterialId: outcome.firstMaterialId, titleWritten: titleWritten)
    }

    static func save(
        photoURLs: [URL],
        packName: String,
        existingPackId: String = "",
        existingMaterialId: String = "",
        uploaded: [String: String] = [:],
        existingPackTitle: String = "",
        progress: UploadProgress? = nil
    ) async -> SaveResult? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            let usePackId: String
            let useMaterial: String
            if !existingPackId.isEmpty && !existingMaterialId.isEmpty {
                usePackId = existingPackId
                useMaterial = existingMaterialId
            } else if !existingPackId.isEmpty {
                // 课程准备已建出知识包但材料没传完：复用该包，只补没传成功的照片，不另建知识包。
                usePackId = existingPackId
                if packName != existingPackTitle {
                    // 保存面板改了名称：写回这个知识包；没改则保持原标题。
                    try await setPackTitle(packId: usePackId, title: packName, bearer: bearer)
                    progress?.writtenTitle = packName
                }
                let outcome = await uploadMissingPhotos(photoURLs: photoURLs, packId: usePackId, uploaded: uploaded, bearer: bearer, client: client)
                progress?.uploaded = outcome.uploaded
                guard outcome.allUploaded else { return nil }
                useMaterial = outcome.firstMaterialId
            } else {
                let pack = try await client.createKnowledgePack(bearer: bearer)
                guard (200..<300).contains(pack.statusCode) else { return nil }
                usePackId = pack.body.pack_id
                try await setPackTitle(packId: usePackId, title: packName, bearer: bearer)
                let outcome = await uploadMissingPhotos(photoURLs: photoURLs, packId: usePackId, uploaded: [:], bearer: bearer, client: client)
                progress?.uploaded = outcome.uploaded
                guard outcome.allUploaded else { return nil }
                useMaterial = outcome.firstMaterialId
            }
            let job = try await client.createKnowledgeImport(
                idempotencyKey: UUID().uuidString,
                body: ImportRequest(pack_id: usePackId, material_id: useMaterial, learning_mode: "memory"),
                bearer: bearer
            )
            guard (200..<300).contains(job.statusCode) else { return nil }
            return SaveResult(jobId: job.body.job_id, packId: job.body.pack_id, materialId: useMaterial)
        } catch {
            return nil
        }
    }

    /// 复用「跳过首包」接口：只把账号首包步骤记为完成（has_first_pack=true），不建包、不建作业；幂等。
    static func markFirstPackDone() async -> Bool {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return false }
        let outcome = await IdentityClient().skipFirstPack(key: UUID().uuidString, bearer: bearer)
        if case .ok = outcome { return true }
        return false
    }

    static func retryImport(packId: String, materialId: String) async -> String? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            let job = try await client.createKnowledgeImport(
                idempotencyKey: UUID().uuidString,
                body: ImportRequest(pack_id: packId, material_id: materialId, learning_mode: "memory"),
                bearer: bearer
            )
            guard (200..<300).contains(job.statusCode) else { return nil }
            return job.body.job_id
        } catch {
            return nil
        }
    }

    static func pollJob(jobId: String) async -> JobSnapshot? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            let job = try await client.getKnowledgeJob(id: jobId, bearer: bearer)
            guard (200..<300).contains(job.statusCode) else { return nil }
            return JobSnapshot(
                jobId: job.body.job_id,
                packId: job.body.pack_id,
                status: job.body.status,
                mapReady: job.body.map_ready,
                progressMessage: job.body.progress_message
            )
        } catch {
            return nil
        }
    }

    static func startPracticeGeneration(packId: String, targetCards: Int? = nil) async -> PracticeJobSnapshot? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let encoded = packId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? packId
        let bodyData: Data
        if let targetCards, targetCards > 0,
           let encodedBody = try? JSONSerialization.data(withJSONObject: ["target_cards": targetCards]) {
            bodyData = encodedBody
        } else {
            bodyData = Data("{}".utf8)
        }
        while !Task.isCancelled {
            guard let call = await practiceCall("POST", "/v1/knowledge/packs/\(encoded)/practice-card-generations", bodyData, bearer, UUID().uuidString) else {
                try? await Task.sleep(nanoseconds: 500_000_000)
                continue
            }
            if call.status == 409 {
                if let activeId = conflictPracticeJobId(call.data) {
                    if let job = await pollPracticeGeneration(jobId: activeId) {
                        return job
                    }
                    try? await Task.sleep(nanoseconds: 500_000_000)
                    continue
                }
                return nil
            }
            guard call.status == 200 || call.status == 202,
                  let job = try? JSONDecoder().decode(PracticeCardGenerationJob.self, from: call.data) else { return nil }
            return practiceSnapshot(job, createdAt: createdAt(from: call.data))
        }
        return nil
    }

    private static func conflictPracticeJobId(_ data: Data) -> String? {
        guard let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let error = root["error"] as? [String: Any],
              let details = error["details"] as? [String: Any],
              let jobId = details["job_id"] as? String,
              !jobId.isEmpty else { return nil }
        return jobId
    }

    static func pollPracticeGeneration(jobId: String) async -> PracticeJobSnapshot? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let encoded = jobId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? jobId
        guard let call = await practiceCall("GET", "/v1/knowledge/practice-card-generation-jobs/\(encoded)", nil, bearer, nil),
              call.status == 200,
              let job = try? JSONDecoder().decode(PracticeCardGenerationJob.self, from: call.data) else { return nil }
        return practiceSnapshot(job, createdAt: createdAt(from: call.data))
    }

    /// 用户手动停止：服务端停掉生成，已保存的题卡保留。
    static func cancelPracticeGeneration(jobId: String) async -> PracticeJobSnapshot? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let encoded = jobId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? jobId
        guard let call = await practiceCall("POST", "/v1/knowledge/practice-card-generation-jobs/\(encoded)/cancel", Data("{}".utf8), bearer, nil),
              call.status == 200,
              let job = try? JSONDecoder().decode(PracticeCardGenerationJob.self, from: call.data) else { return nil }
        return practiceSnapshot(job, createdAt: createdAt(from: call.data))
    }

    private static func practiceCall(_ method: String, _ path: String, _ body: Data?, _ bearer: String, _ idempotencyKey: String?) async -> (status: Int, data: Data)? {
        let root = ApiConfig.baseURL.absoluteString.hasSuffix("/") ? String(ApiConfig.baseURL.absoluteString.dropLast()) : ApiConfig.baseURL.absoluteString
        guard let url = URL(string: root + path) else { return nil }
        var req = URLRequest(url: url)
        req.httpMethod = method
        req.setValue("application/json", forHTTPHeaderField: "Accept")
        req.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
        if let idempotencyKey, !idempotencyKey.isEmpty {
            req.setValue(idempotencyKey, forHTTPHeaderField: "Idempotency-Key")
        }
        if let body {
            req.httpBody = body
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        guard let (data, resp) = try? await URLSession.shared.data(for: req), let http = resp as? HTTPURLResponse else { return nil }
        return (http.statusCode, data)
    }

    static func loadMapNodes(packId: String) async -> [PackNodeView] {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return [] }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            let map = try await client.getKnowledgePackMap(pack_id: packId, bearer: bearer)
            guard (200..<300).contains(map.statusCode) else { return [] }
            // 与知识包详情一致：知识地图只显示知识点，目录和章节不显示（否则会显示成「0% 0 题」）。
            return map.body.nodes.filter { $0.kind == "point" }.map {
                PackNodeView(
                    id: $0.node_id,
                    kind: $0.kind,
                    title: $0.title,
                    crystal: $0.crystal_state,
                    cardCount: $0.practice_card_count ?? 0,
                    isCurrent: $0.is_current == true,
                    parentId: $0.parent_id ?? "",
                    progress: $0.progress_percent,
                    cardGeneration: $0.card_generation_status
                )
            }
        } catch {
            return []
        }
    }

    /// 地图里的章节标题与知识点（node_id → 标题），供 AI 聊天页思考清单展示。
    static func loadMapOutline(packId: String) async -> (chapters: [String], points: [String: String]) {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return ([], [:]) }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            let map = try await client.getKnowledgePackMap(pack_id: packId, bearer: bearer)
            guard (200..<300).contains(map.statusCode) else { return ([], [:]) }
            let sorted = map.body.nodes.sorted { $0.position < $1.position }
            let chapters = sorted.filter { $0.kind == "chapter" }.map { $0.title }.filter { !$0.isEmpty }
            var points: [String: String] = [:]
            for node in sorted where node.kind == "point" {
                points[node.node_id] = node.title
            }
            return (chapters, points)
        } catch {
            return ([], [:])
        }
    }

    static func aiReply(message: String, packId: String) async -> String? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        var req = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/knowledge/ai-chat/reply"))
        req.httpMethod = "POST"
        req.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        var body: [String: String] = ["message": message]
        if !packId.isEmpty { body["pack_id"] = packId }
        req.httpBody = try? JSONSerialization.data(withJSONObject: body)
        do {
            let (data, resp) = try await URLSession.shared.data(for: req)
            guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else { return nil }
            let obj = try JSONSerialization.jsonObject(with: data) as? [String: Any]
            return obj?["reply"] as? String
        } catch {
            return nil
        }
    }

    private static func recognizeTitle(images: [[String: String]], bearer: String) async throws -> String? {
        var req = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/knowledge/recognize-title"))
        req.httpMethod = "POST"
        req.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try JSONSerialization.data(withJSONObject: ["images": images])
        let (data, resp) = try await URLSession.shared.data(for: req)
        guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else { return nil }
        let obj = try JSONSerialization.jsonObject(with: data) as? [String: Any]
        return obj?["title"] as? String
    }

    private static func setPackTitle(packId: String, title: String, bearer: String) async throws {
        let encoded = packId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? packId
        var req = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/knowledge/packs").appendingPathComponent(encoded).appendingPathComponent("title"))
        req.httpMethod = "POST"
        req.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try JSONSerialization.data(withJSONObject: ["title": title])
        let (_, resp) = try await URLSession.shared.data(for: req)
        guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw URLError(.badServerResponse)
        }
    }
}
