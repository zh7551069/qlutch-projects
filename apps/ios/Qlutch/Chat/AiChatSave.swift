import Foundation

enum AiChatSave {
    struct JobSnapshot {
        let jobId: String
        let packId: String
        let status: String
        let mapReady: Bool
        let progressMessage: String?
    }

    struct Prepared {
        let packId: String
        let firstMaterialId: String
        let title: String
    }

    static func prepareAndRecognize(photoURLs: [URL]) async -> Prepared? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            let pack = try await client.createKnowledgePack(bearer: bearer)
            guard (200..<300).contains(pack.statusCode) else { return nil }
            let packId = pack.body.pack_id
            var firstMaterial = ""
            for url in photoURLs.prefix(5) {
                guard let bytes = try? Data(contentsOf: url), !bytes.isEmpty else { continue }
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
                guard (200..<300).contains(upload.statusCode), let putURL = URL(string: upload.body.upload_url) else { return nil }
                var req = URLRequest(url: putURL)
                req.httpMethod = upload.body.upload_method.isEmpty ? "PUT" : upload.body.upload_method
                for (k, v) in upload.body.upload_headers { req.setValue(v, forHTTPHeaderField: k) }
                req.httpBody = bytes
                let (_, resp) = try await URLSession.shared.data(for: req)
                guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else { return nil }
                if firstMaterial.isEmpty { firstMaterial = upload.body.material_id }
            }
            guard !firstMaterial.isEmpty else { return nil }
            guard let title = try await recognizeTitle(packId: packId, bearer: bearer) else { return nil }
            return Prepared(packId: packId, firstMaterialId: firstMaterial, title: title)
        } catch {
            return nil
        }
    }

    static func save(photoURLs: [URL], packName: String, packId: String, firstMaterialId: String) async -> (jobId: String, packId: String)? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            var usePackId = packId
            var useMaterial = firstMaterialId
            if usePackId.isEmpty || useMaterial.isEmpty {
                let pack = try await client.createKnowledgePack(bearer: bearer)
                guard (200..<300).contains(pack.statusCode) else { return nil }
                usePackId = pack.body.pack_id
                for url in photoURLs.prefix(5) {
                    guard let bytes = try? Data(contentsOf: url), !bytes.isEmpty else { continue }
                    let upload = try await client.createKnowledgeMaterialUploadUrl(
                        body: MaterialUploadUrlRequest(
                            pack_id: usePackId,
                            source: MaterialSourceCamera,
                            content_type: "image/jpeg",
                            byte_size: bytes.count,
                            filename: url.lastPathComponent
                        ),
                        bearer: bearer
                    )
                    guard (200..<300).contains(upload.statusCode), let putURL = URL(string: upload.body.upload_url) else { return nil }
                    var req = URLRequest(url: putURL)
                    req.httpMethod = upload.body.upload_method.isEmpty ? "PUT" : upload.body.upload_method
                    for (k, v) in upload.body.upload_headers { req.setValue(v, forHTTPHeaderField: k) }
                    req.httpBody = bytes
                    let (_, resp) = try await URLSession.shared.data(for: req)
                    guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else { return nil }
                    if useMaterial.isEmpty { useMaterial = upload.body.material_id }
                }
            } else {
                _ = try await setPackTitle(packId: usePackId, title: packName, bearer: bearer)
            }
            let job = try await client.createKnowledgeImport(
                idempotencyKey: UUID().uuidString,
                body: ImportRequest(pack_id: usePackId, material_id: useMaterial, learning_mode: "memory"),
                bearer: bearer
            )
            guard (200..<300).contains(job.statusCode) else { return nil }
            return (job.body.job_id, job.body.pack_id)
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

    static func loadMapNodes(packId: String) async -> [PackNodeView] {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return [] }
        let client = QlutchClient(baseURL: ApiConfig.baseURL)
        do {
            let map = try await client.getKnowledgePackMap(pack_id: packId, bearer: bearer)
            guard (200..<300).contains(map.statusCode) else { return [] }
            return map.body.nodes.map {
                PackNodeView(
                    id: $0.node_id,
                    kind: $0.kind,
                    title: $0.title,
                    crystal: $0.crystal_state,
                    cardCount: $0.practice_card_count ?? 0,
                    isCurrent: $0.is_current == true,
                    parentId: $0.parent_id ?? "",
                    progress: $0.progress_percent
                )
            }
        } catch {
            return []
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

    private static func recognizeTitle(packId: String, bearer: String) async throws -> String? {
        var req = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/knowledge/recognize-title"))
        req.httpMethod = "POST"
        req.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try JSONSerialization.data(withJSONObject: ["pack_id": packId])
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
