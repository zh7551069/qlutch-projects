import Foundation

/// Runtime API root. The address comes from the shared `environments.json`
/// resource. The saved choice is only `test` or `prod`.
enum ApiConfig {
    static let storageKey = "qlutch.environment"
    static let orderedIds = ["test", "prod"]
    private static let bundledFile = "environments.json"

    private struct File: Decodable {
        struct Entry: Decodable {
            let label: String
            let apiBaseUrl: String
        }

        let defaultEnvironment: String
        let environments: [String: Entry]
    }

    private static let file: File = {
        let name = bundledFile as NSString
        guard let url = Bundle.main.url(forResource: name.deletingPathExtension, withExtension: name.pathExtension),
              let data = try? Data(contentsOf: url),
              let decoded = try? JSONDecoder().decode(File.self, from: data),
              decoded.environments[decoded.defaultEnvironment] != nil else {
            preconditionFailure("environments.json is missing or invalid")
        }
        return decoded
    }()

    static var environment: String {
        if let stored = UserDefaults.standard.string(forKey: storageKey), orderedIds.contains(stored) {
            return stored
        }
        return file.defaultEnvironment
    }

    static var baseURL: URL {
        guard let raw = file.environments[environment]?.apiBaseUrl, let url = URL(string: raw) else {
            preconditionFailure("environments.json has no apiBaseUrl for \(environment)")
        }
        return url
    }

    static func label(for id: String) -> String {
        file.environments[id]?.label ?? id
    }

    static func select(_ id: String) {
        guard orderedIds.contains(id) else { return }
        UserDefaults.standard.set(id, forKey: storageKey)
    }
}
