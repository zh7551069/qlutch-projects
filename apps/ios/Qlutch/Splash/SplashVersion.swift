import Foundation

enum SplashVersion {
    /// Leading X.Y.Z. A local suffix is not part of the short version.
    static func shortVersion(_ versionName: String) -> String {
        if let range = versionName.range(of: #"\d+\.\d+\.\d+"#, options: .regularExpression) {
            return String(versionName[range])
        }
        let cut = versionName.split(whereSeparator: { $0 == "-" || $0 == "+" }).first.map(String.init) ?? versionName
        return cut.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    /// `0.1.0 (100)`. The parentheses hold the machine code, not the name.
    static func label(versionName: String, build: String) -> String {
        let code = build.trimmingCharacters(in: .whitespacesAndNewlines)
        return "\(shortVersion(versionName)) (\(code))"
    }

    static func installedLabel(bundle: Bundle = .main) -> String {
        label(
            versionName: bundleString(bundle, "CFBundleShortVersionString"),
            build: bundleString(bundle, "CFBundleVersion"),
        )
    }

    private static func bundleString(_ bundle: Bundle, _ key: String) -> String {
        if let value = bundle.object(forInfoDictionaryKey: key) as? String {
            return value
        }
        if let value = bundle.object(forInfoDictionaryKey: key) as? Int {
            return String(value)
        }
        return ""
    }
}
