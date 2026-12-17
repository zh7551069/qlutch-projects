import Foundation

enum AiChatSave {
    struct JobSnapshot {
        let jobId: String
        let packId: String
        let status: String
        let mapReady: Bool
        let progressMessage: String?
    }

    static func save(photoURLs: [URL], packName: String) async -> (jobId: String, packId: String)? {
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
                for (k, v) in upload.body.upload_headers where !v.isEmpty { req.setValue(v, forHTTPHeaderField: k) }
                req.httpBody = bytes
                let (_, resp) = try await URLSession.shared.data(for: req)
                guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else { return nil }
                if firstMaterial.isEmpty { firstMaterial = upload.body.material_id }
            }
            guard !firstMaterial.isEmpty else { return nil }
            let job = try await client.createKnowledgeImport(
                idempotencyKey: UUID().uuidString,
                body: ImportRequest(pack_id: packId, material_id: firstMaterial, learning_mode: "memory"),
                bearer: bearer
            )
            guard (200..<300).contains(job.statusCode) else { return nil }
            return (job.body.job_id, job.body.pack_id)
        } catch {
            return nil
        }
    }

    static func getJob(jobId: String) async -> JobSnapshot? {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return nil }
        do {
            let job = try await QlutchClient(baseURL: ApiConfig.baseURL).getKnowledgeJob(id: jobId, bearer: bearer)
            guard (200..<300).contains(job.statusCode) else { return nil }
            return JobSnapshot(
                jobId: job.body.job_id,
                packId: job.body.pack_id,
                status: String(describing: job.body.status),
                mapReady: job.body.map_ready,
                progressMessage: job.body.progress_message
            )
        } catch {
            return nil
        }
    }

    static func mapTitles(packId: String) async -> [String] {
        let bearer = await AuthSession.shared.validBearer("")
        guard !bearer.isEmpty else { return [] }
        do {
            let map = try await QlutchClient(baseURL: ApiConfig.baseURL).getKnowledgePackMap(pack_id: packId, bearer: bearer)
            guard (200..<300).contains(map.statusCode) else { return [] }
            return map.body.nodes.map(\.title)
        } catch {
            return []
        }
    }
}
