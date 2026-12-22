import Foundation
import ImageIO
import UIKit

enum PhotoQualityCompressor {
    static let maxBytes = 307_200
    static let maxShots = 5
    /// Quality-check decode long-side cap, matching Android `PhotoQualityCompressor.decode`.
    static let decodeMaxPixelSize = 2048
    /// Preview / thumbnail long-side cap, matching Android `decodePreview`.
    static let displayMaxPixelSize = 1400
    nonisolated(unsafe) static var blurVarianceThreshold: Double = 40.0

    enum Reason { case blurry, empty, decodeFailed, compressFailed }

    struct Result {
        let ok: Bool
        let bytes: Data
        let reason: Reason?
        let display: UIImage?
    }

    static func compressOrReject(_ original: Data) -> Result {
        if original.isEmpty { return Result(ok: false, bytes: Data(), reason: .empty, display: nil) }
        guard let image = decodeThumbnail(original, maxPixelSize: decodeMaxPixelSize) else {
            return Result(ok: false, bytes: Data(), reason: .decodeFailed, display: nil)
        }
        let variance = laplacianVariance(image)
        if variance < blurVarianceThreshold {
            return Result(ok: false, bytes: Data(), reason: .blurry, display: nil)
        }
        guard var compressed = compressPreserving(image, original: original) else {
            return Result(ok: false, bytes: Data(), reason: .compressFailed, display: nil)
        }
        compressed = retryIfUnclear(workingImage: image, compressed: compressed)
        let display = displayImage(from: compressed) ?? scale(image, longSide: CGFloat(displayMaxPixelSize))
        return Result(ok: true, bytes: compressed, reason: nil, display: display)
    }

    static func canAddShot(currentCount: Int) -> Bool { currentCount < maxShots }

    /// Magic-byte sniff. ImageIO also opens PDF, which must stay on the file channel.
    static func isImageData(_ data: Data) -> Bool {
        guard data.count >= 4 else { return false }
        let bytes = [UInt8](data.prefix(12))
        if bytes[0] == 0xFF && bytes[1] == 0xD8 { return true }
        if bytes[0] == 0x89 && bytes[1] == 0x50 { return true }
        func ascii(_ at: Int, _ text: String) -> Bool {
            let chars = Array(text.utf8)
            guard bytes.count >= at + chars.count else { return false }
            return chars.indices.allSatisfy { bytes[at + $0] == chars[$0] }
        }
        if ascii(0, "GIF8") { return true }
        if ascii(0, "RIFF") && ascii(8, "WEBP") { return true }
        if bytes[0] == 0x42 && bytes[1] == 0x4D { return true }
        if ascii(4, "ftyp") {
            return ["heic", "heix", "hevc", "mif1", "msf1"].contains { ascii(8, $0) }
        }
        return false
    }

    static func displayImage(from data: Data) -> UIImage? {
        decodeThumbnail(data, maxPixelSize: displayMaxPixelSize)
    }

    static func laplacianVariance(_ image: UIImage) -> Double {
        guard let cg = image.cgImage else { return 0 }
        return fallbackVariance(cg)
    }

    /// ImageIO thumbnail decode with orientation applied. Never expands the full original bitmap.
    static func decodeThumbnail(_ data: Data, maxPixelSize: Int) -> UIImage? {
        let sourceOptions = [kCGImageSourceShouldCache: false] as CFDictionary
        guard let source = CGImageSourceCreateWithData(data as CFData, sourceOptions) else { return nil }
        guard CGImageSourceGetCount(source) > 0 else { return nil }
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: maxPixelSize,
            kCGImageSourceShouldCacheImmediately: true,
        ]
        guard let cg = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary) else { return nil }
        return UIImage(cgImage: cg, scale: 1, orientation: .up)
    }

    private static func pixelLongSide(_ image: UIImage) -> CGFloat {
        if let cg = image.cgImage {
            return CGFloat(max(cg.width, cg.height))
        }
        return max(image.size.width, image.size.height) * image.scale
    }

    private static func fallbackVariance(_ cg: CGImage) -> Double {
        let w = cg.width
        let h = cg.height
        if w < 3 || h < 3 { return 0 }
        let bytesPerRow = w * 4
        var data = [UInt8](repeating: 0, count: bytesPerRow * h)
        guard let ctx = CGContext(
            data: &data,
            width: w,
            height: h,
            bitsPerComponent: 8,
            bytesPerRow: bytesPerRow,
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ) else { return 0 }
        ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
        func luma(_ x: Int, _ y: Int) -> Double {
            let i = y * bytesPerRow + x * 4
            let r = Double(data[i])
            let g = Double(data[i + 1])
            let b = Double(data[i + 2])
            return 0.299 * r + 0.587 * g + 0.114 * b
        }
        let stepX = max(1, w / 128)
        let stepY = max(1, h / 128)
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        var y = 1
        while y < h - 1 {
            var x = 1
            while x < w - 1 {
                let lap = luma(x, y - 1) + luma(x, y + 1) + luma(x - 1, y) + luma(x + 1, y) - 4 * luma(x, y)
                sum += lap
                sumSq += lap * lap
                n += 1
                x += stepX
            }
            y += stepY
        }
        if n == 0 { return 0 }
        let mean = sum / Double(n)
        return (sumSq / Double(n)) - mean * mean
    }

    private static func compressPreserving(_ image: UIImage, original: Data) -> Data? {
        if original.count <= maxBytes, pixelLongSide(image) <= 1600 {
            return original
        }
        var quality: CGFloat = 0.92
        var longSide = min(1600, pixelLongSide(image))
        for _ in 0..<8 {
            let scaled = scale(image, longSide: longSide)
            if let data = scaled.jpegData(compressionQuality: quality), data.count <= maxBytes {
                return data
            }
            if quality > 0.55 { quality -= 0.1 } else { longSide = max(640, longSide * 0.85) }
        }
        var side: CGFloat = 640
        while side >= 320 {
            let scaled = scale(image, longSide: side)
            if let data = scaled.jpegData(compressionQuality: 0.45), data.count <= maxBytes {
                return data
            }
            side *= 0.85
        }
        return nil
    }

    private static func retryIfUnclear(workingImage: UIImage, compressed: Data) -> Data {
        guard let compact = decodeThumbnail(compressed, maxPixelSize: decodeMaxPixelSize) else { return compressed }
        let before = laplacianVariance(workingImage)
        let after = laplacianVariance(compact)
        if before <= 0 || after >= before * 0.45 { return compressed }
        var quality: CGFloat = 0.95
        var longSide = min(1920, pixelLongSide(workingImage))
        for _ in 0..<6 {
            let scaled = scale(workingImage, longSide: longSide)
            if let data = scaled.jpegData(compressionQuality: quality), data.count <= maxBytes {
                return data
            }
            if quality > 0.6 { quality -= 0.05 } else { longSide = max(720, longSide * 0.9) }
        }
        return compressed
    }

    private static func scale(_ image: UIImage, longSide: CGFloat) -> UIImage {
        let current = pixelLongSide(image)
        if current <= longSide { return image }
        guard let cg = image.cgImage else { return image }
        let factor = longSide / current
        let width = max(1, Int((CGFloat(cg.width) * factor).rounded()))
        let height = max(1, Int((CGFloat(cg.height) * factor).rounded()))
        guard let ctx = CGContext(
            data: nil,
            width: width,
            height: height,
            bitsPerComponent: 8,
            bytesPerRow: 0,
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ) else { return image }
        ctx.interpolationQuality = .high
        ctx.draw(cg, in: CGRect(x: 0, y: 0, width: width, height: height))
        guard let scaled = ctx.makeImage() else { return image }
        return UIImage(cgImage: scaled, scale: 1, orientation: .up)
    }
}
