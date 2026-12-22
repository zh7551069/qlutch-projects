import Foundation
import UIKit

/// Standalone checks for photo-import memory behavior.
/// Compile with PhotoQualityCompressor.swift. Not part of the app target.

@main
struct PhotoQualityCompressorCheckRunner {
    static func main() {
        runPhotoQualityCompressorChecks()
    }
}

func check(_ condition: Bool, _ message: String) {
    if !condition {
        let line = "FAIL \(message)\n"
        FileHandle.standardError.write(Data(line.utf8))
        exit(1)
    }
}

func runPhotoQualityCompressorChecks() {
    check(PhotoQualityCompressor.maxShots == 5, "max shots is 5")
    check(PhotoQualityCompressor.maxBytes == 307_200, "300 KB cap")
    check(PhotoQualityCompressor.decodeMaxPixelSize == 2048, "quality decode cap 2048")
    check(PhotoQualityCompressor.displayMaxPixelSize == 1400, "display cap 1400")
    check(PhotoQualityCompressor.blurVarianceThreshold == 40.0, "blur threshold stays 40")

    check(PhotoQualityCompressor.canAddShot(currentCount: 0), "can add first shot")
    check(PhotoQualityCompressor.canAddShot(currentCount: 4), "can add fifth shot")
    check(!PhotoQualityCompressor.canAddShot(currentCount: 5), "cannot add sixth shot")
    check(!PhotoQualityCompressor.canAddShot(currentCount: 6), "cannot add past max")

    let empty = PhotoQualityCompressor.compressOrReject(Data())
    check(!empty.ok, "empty rejected")
    check(empty.reason == .empty, "empty reason")
    check(empty.bytes.isEmpty, "empty bytes")
    check(empty.display == nil, "empty has no display image")

    let garbage = PhotoQualityCompressor.compressOrReject(Data([0x00, 0x01, 0x02, 0x03]))
    check(!garbage.ok, "undecodable rejected")
    check(garbage.reason == .decodeFailed, "decodeFailed reason")

    let sharp = stripedJPEG(width: 320, height: 240)
    let accepted = PhotoQualityCompressor.compressOrReject(sharp)
    check(accepted.ok, "sharp jpeg accepted")
    check(accepted.bytes.count <= PhotoQualityCompressor.maxBytes, "compressed within 300 KB")
    check(accepted.display != nil, "success includes display image")
    if let display = accepted.display {
        let longSide = max(display.size.width, display.size.height) * display.scale
        check(longSide <= CGFloat(PhotoQualityCompressor.displayMaxPixelSize), "display long side <= 1400")
    }

    let large = stripedJPEG(width: 2400, height: 1800)
    if let working = PhotoQualityCompressor.decodeThumbnail(large, maxPixelSize: PhotoQualityCompressor.decodeMaxPixelSize),
       let cg = working.cgImage {
        check(max(cg.width, cg.height) <= PhotoQualityCompressor.decodeMaxPixelSize, "working decode long side <= 2048")
    } else {
        check(false, "large jpeg working decode")
    }
    if let preview = PhotoQualityCompressor.displayImage(from: large), let cg = preview.cgImage {
        check(max(cg.width, cg.height) <= PhotoQualityCompressor.displayMaxPixelSize, "preview decode long side <= 1400")
    } else {
        check(false, "large jpeg preview decode")
    }

    let compressorSource = readRepoFile("apps/ios/Qlutch/Media/PhotoQualityCompressor.swift")
    check(!compressorSource.contains("UIImage(data:"), "compressor source does not UIImage(data:) the original")
    check(!compressorSource.contains("UIImage(data: original)"), "compressOrReject no longer UIImage(data: original)")
    check(compressorSource.contains("2048"), "source contains 2048 cap")
    check(compressorSource.contains("1400"), "source contains 1400 cap")
    check(compressorSource.contains("kCGImageSourceCreateThumbnailFromImageAlways"), "ImageIO thumbnail always")
    check(compressorSource.contains("kCGImageSourceCreateThumbnailWithTransform"), "ImageIO applies orientation")
    check(compressorSource.contains("kCGImageSourceThumbnailMaxPixelSize"), "ImageIO max pixel size")

    let sheetSource = readRepoFile("apps/ios/Qlutch/Home/ImportSheet.swift")
    check(!sheetSource.contains("UIImage(data:"), "ImportSheet does not decode with UIImage(data:)")
    check(sheetSource.contains("prepareIncoming"), "ImportSheet prepares photos off the accept path")
    check(sheetSource.contains("Task.detached"), "ImportSheet processes images on a background task")
    check(!acceptBody(sheetSource).contains("compressOrReject"), "accept does not compress")

    let cameraSource = readRepoFile("apps/ios/Qlutch/Home/ImportCamera.swift")
    check(cameraSource.contains("sessionPreset = .photo"), "camera keeps .photo preset")
    check(cameraSource.contains("fileDataRepresentation"), "camera still reads capture bytes")
    check(sheetSource.contains("Task.detached"), "decode and compress stay off the main actor")

    let pdf = Data("%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".utf8)
    check(!PhotoQualityCompressor.isImageData(pdf), "PDF is not classified as image")
    check(PhotoQualityCompressor.isImageData(sharp), "JPEG magic bytes count as image")

    print("photo quality compressor checks passed")
}

func stripedJPEG(width: Int, height: Int) -> Data {
    let size = CGSize(width: width, height: height)
    let renderer = UIGraphicsImageRenderer(size: size)
    let image = renderer.image { ctx in
        UIColor.white.setFill()
        ctx.fill(CGRect(origin: .zero, size: size))
        UIColor.black.setFill()
        var x = 0
        while x < width {
            ctx.fill(CGRect(x: x, y: 0, width: 3, height: height))
            x += 8
        }
    }
    return image.jpegData(compressionQuality: 0.9) ?? Data()
}

func acceptBody(_ source: String) -> String {
    guard let start = source.range(of: "private func accept(bytes:") else { return source }
    let rest = source[start.lowerBound...]
    if let end = rest.range(of: "private func removeShot") {
        return String(rest[..<end.lowerBound])
    }
    return String(rest)
}

func readRepoFile(_ relative: String) -> String {
    let fileURL = URL(fileURLWithPath: #filePath)
    let repoFromTests = fileURL
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .deletingLastPathComponent()
        .appendingPathComponent(relative)
    let candidates = [
        URL(fileURLWithPath: relative),
        repoFromTests,
    ]
    for url in candidates {
        if let text = try? String(contentsOf: url, encoding: .utf8), !text.isEmpty {
            return text
        }
    }
    check(false, "missing \(relative)")
    return ""
}
