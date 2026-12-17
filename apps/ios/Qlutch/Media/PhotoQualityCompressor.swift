import Foundation
import UIKit

enum PhotoQualityCompressor {
    static let maxBytes = 1_048_576
    static let maxShots = 5
    nonisolated(unsafe) static var blurVarianceThreshold: Double = 40.0

    enum Reason { case blurry, empty, decodeFailed, compressFailed }

    struct Result {
        let ok: Bool
        let bytes: Data
        let reason: Reason?
    }

    static func compressOrReject(_ original: Data) -> Result {
        if original.isEmpty { return Result(ok: false, bytes: Data(), reason: .empty) }
        guard let image = UIImage(data: original) else {
            return Result(ok: false, bytes: Data(), reason: .decodeFailed)
        }
        let variance = laplacianVariance(image)
        if variance < blurVarianceThreshold {
            return Result(ok: false, bytes: Data(), reason: .blurry)
        }
        guard var compressed = compressPreserving(image, original: original) else {
            return Result(ok: false, bytes: Data(), reason: .compressFailed)
        }
        compressed = retryIfUnclear(originalImage: image, compressed: compressed)
        return Result(ok: true, bytes: compressed, reason: nil)
    }

    static func canAddShot(currentCount: Int) -> Bool { currentCount < maxShots }

    static func laplacianVariance(_ image: UIImage) -> Double {
        guard let cg = image.cgImage else { return 0 }
        return fallbackVariance(cg)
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
        if original.count <= maxBytes, max(image.size.width, image.size.height) <= 1600 {
            return original
        }
        var quality: CGFloat = 0.92
        var longSide = min(1600, max(image.size.width, image.size.height))
        for _ in 0..<8 {
            let scaled = scale(image, longSide: longSide)
            if let data = scaled.jpegData(compressionQuality: quality), data.count <= maxBytes {
                return data
            }
            if quality > 0.55 { quality -= 0.1 } else { longSide = max(640, longSide * 0.85) }
        }
        let scaled = scale(image, longSide: 640)
        return scaled.jpegData(compressionQuality: 0.45)
    }

    private static func retryIfUnclear(originalImage: UIImage, compressed: Data) -> Data {
        guard let compact = UIImage(data: compressed) else { return compressed }
        let before = laplacianVariance(originalImage)
        let after = laplacianVariance(compact)
        if before <= 0 || after >= before * 0.45 { return compressed }
        var quality: CGFloat = 0.95
        var longSide = min(1920, max(originalImage.size.width, originalImage.size.height))
        for _ in 0..<6 {
            let scaled = scale(originalImage, longSide: longSide)
            if let data = scaled.jpegData(compressionQuality: quality), data.count <= maxBytes {
                return data
            }
            if quality > 0.6 { quality -= 0.05 } else { longSide = max(720, longSide * 0.9) }
        }
        return compressed
    }

    private static func scale(_ image: UIImage, longSide: CGFloat) -> UIImage {
        let current = max(image.size.width, image.size.height)
        if current <= longSide { return image }
        let scale = longSide / current
        let size = CGSize(width: max(1, image.size.width * scale), height: max(1, image.size.height * scale))
        let renderer = UIGraphicsImageRenderer(size: size)
        return renderer.image { _ in image.draw(in: CGRect(origin: .zero, size: size)) }
    }
}
