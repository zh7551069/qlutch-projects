import Foundation

/// Overhead faceted tube. Locked constants match the rectangular-section ring.
/// The caller passes an already converted square side. Progress is an integer percent.
/// One is 1% of the ring, not a full turn. This type does not read page width.
enum FacetedProgressRingMath {
    static let H = 0.64
    static let W = 0.47
    static let CH_OUT = 0.0
    static let CH_IN = 0.040
    static let CAP_BIAS = 22.0
    static let TILT = -32.0
    static let AZIMUTH = 0.0
    static let PHASE = 18.0
    static let N = 10
    static let homeDesignDiameter = 52.0
    static let labelFraction = 0.255
    static let labelRed = 18
    static let labelGreen = 23
    static let labelBlue = 39

    private static let tubeRadius = 1.0
    private static let pad = 0.03
    private static let lightAzimuth = 40.0
    private static let lightElevation = 48.0
    private static let cameraDistance = 8.0
    private static let tau = Double.pi * 2.0

    static func clampProgress(_ progress: Int) -> Int { min(100, max(0, progress)) }

    static func displayLabel(progress: Int, label: String) -> String {
        label.isEmpty ? "\(clampProgress(progress))%" : label
    }

    static func centerLabel(progress: Int, showsLabel: Bool, label: String) -> String? {
        showsLabel ? displayLabel(progress: progress, label: label) : nil
    }

    static func accessibilityLabel(progress: Int) -> String { "进度 \(clampProgress(progress))%" }

    static func project(progress: Int, side: Double) -> FacetedRingModel {
        let clamped = clampProgress(progress)
        let fraction = Double(clamped) / 100.0
        let profile = tubeProfile()
        let built = buildThetas(fraction)
        let thetas = built.thetas
        let cut1 = built.cut1
        var thetasC = thetas
        thetasC.append(thetas[0] + tau)
        var rings: [[Vec3]] = []
        var ringsBiased: [[Vec3]] = []
        rings.reserveCapacity(thetasC.count)
        ringsBiased.reserveCapacity(thetasC.count)
        for theta in thetasC {
            rings.append(profileRing(theta, profile, 0.0))
            let bias = (cut1 != nil && near(theta, cut1!)) ? CAP_BIAS : 0.0
            ringsBiased.append(profileRing(theta, profile, bias))
        }

        var greenArc = 0.0
        var raw: [RawFace] = []
        for index in thetas.indices {
            let start = thetasC[index]
            let end = thetasC[index + 1]
            let green = isGreen(0.5 * (start + end), fraction)
            if green { greenArc += end - start }
            var ringA = rings[index]
            var ringB = rings[index + 1]
            if let cut1, green {
                if near(start, cut1) { ringA = ringsBiased[index] }
                if near(end, cut1) { ringB = ringsBiased[index + 1] }
            }
            for k in profile.indices {
                let k2 = (k + 1) % profile.count
                if profileDistance(profile[k], profile[k2]) < 1e-12 { continue }
                let kind = kindFor(k)
                if !green {
                    let outerWall = k == 1
                    if kind != .top && kind != .outerChamfer && !outerWall { continue }
                    if let cut1, near(start, cut1) { ringA = ringsBiased[index] }
                    if kind == .top {
                        let biasA = (cut1 != nil && near(start, cut1!)) ? CAP_BIAS : 0.0
                        raw.append(RawFace(verts: [
                            lidPoint(start, -W / 2.0, biasA),
                            lidPoint(end, -W / 2.0, 0.0),
                            lidPoint(end, W / 2.0, 0.0),
                            lidPoint(start, W / 2.0, biasA),
                        ], progress: false, kind: .top))
                        continue
                    }
                }
                raw.append(RawFace(
                    verts: [ringA[k], ringB[k], ringB[k2], ringA[k2]],
                    progress: green,
                    kind: kind
                ))
            }
        }
        if let cut1 {
            raw.append(RawFace(verts: uniqueRing(profileRing(0.0, profile, 0.0)), progress: true, kind: .cap))
            raw.append(RawFace(verts: uniqueRing(profileRing(cut1, profile, CAP_BIAS)), progress: true, kind: .cap))
        }

        let faces = (side.isFinite && side > 0) ? shade(raw, side) : []
        return FacetedRingModel(progress: clamped, sweepDegrees: greenArc * 180.0 / Double.pi, faces: faces)
    }

    private static func shade(_ raw: [RawFace], _ side: Double) -> [FacetedRingFace] {
        let light = lightDirection()
        let cam = camera()
        let scale = (side / 2.0) / (tubeRadius + W / 2.0 + H * 0.25) * (1.0 - pad)
        var body: [Drawn] = []
        var caps: [Drawn] = []
        for face in raw {
            var verts = face.verts
            if verts.count < 3 { continue }
            var normal = (verts[1] - verts[0]).cross(verts[2] - verts[0])
            if normal.length() < 1e-12 && verts.count > 3 {
                normal = (verts[2] - verts[0]).cross(verts[verts.count - 1] - verts[0])
            }
            if normal.length() < 1e-12 { continue }
            let toward = -cam.forward
            if normal.dot(toward) < 0 {
                normal = -normal
                verts.reverse()
            }
            if normal.dot(toward) < 0 { continue }
            let projected = projectPoints(verts, cam, scale, side)
            let color = faceColor(normal, face.progress, face.kind, light)
            let drawn = Drawn(
                depth: projected.depth,
                red: color.redByte,
                green: color.greenByte,
                blue: color.blueByte,
                points: projected.points,
                kind: face.kind,
                progress: face.progress
            )
            if face.kind == .cap { caps.append(drawn) } else { body.append(drawn) }
        }
        body.sort { $0.depth > $1.depth }
        caps.sort { $0.depth > $1.depth }
        return (body + caps).map {
            FacetedRingFace(kind: $0.kind, progress: $0.progress, red: $0.red, green: $0.green, blue: $0.blue, points: $0.points)
        }
    }

    private static func buildThetas(_ fraction: Double) -> (thetas: [Double], cut1: Double?) {
        var thetas: [Double] = []
        thetas.reserveCapacity(N + 2)
        let phase = PHASE * Double.pi / 180.0
        for index in 0..<N {
            thetas.append(floorMod(phase + tau * Double(index) / Double(N), tau))
        }
        let cut1: Double? = (fraction > 0 && fraction < 1) ? floorMod(tau * fraction, tau) : nil
        if let cut1 {
            for cut in [0.0, cut1] {
                if thetas.allSatisfy({ angularGap(cut, $0) > 1e-5 }) { thetas.append(cut) }
            }
        }
        thetas.sort()
        return (thetas, cut1)
    }

    private static func isGreen(_ mid: Double, _ fraction: Double) -> Bool {
        if fraction >= 1 { return true }
        if fraction <= 0 { return false }
        return floorMod(mid, tau) <= tau * fraction + 1e-9
    }

    private static func kindFor(_ index: Int) -> FacetedFaceKind {
        switch index {
        case 0: return .outerChamfer
        case 1: return CH_OUT < 1e-9 ? .body : .outerChamfer
        case 5, 6: return .inner
        case 7: return .top
        default: return .body
        }
    }

    private static func tubeProfile() -> [(Double, Double)] {
        let outer = W / 2.0
        let inner = -W / 2.0
        let top = H / 2.0
        let bottom = -H / 2.0
        return [
            (outer - CH_OUT, top),
            (outer, top - CH_OUT),
            (outer, bottom + 0.25 * CH_OUT),
            (outer - CH_OUT, bottom),
            (inner + CH_IN, bottom),
            (inner, bottom + CH_IN),
            (inner, top - CH_IN),
            (inner + CH_IN, top),
        ]
    }

    private static func ringPoint(_ theta: Double, _ radial: Double, _ z: Double) -> Vec3 {
        let radius = tubeRadius + radial
        return Vec3(radius * sin(theta), radius * cos(theta), z)
    }

    private static func profileRing(_ theta: Double, _ profile: [(Double, Double)], _ bias: Double) -> [Vec3] {
        let wrapped = floorMod(theta, tau)
        let points = profile.map { item in ringPoint(wrapped, item.0, item.1) }
        if abs(bias) < 1e-9 { return points }
        return rotateVertical(points, tubeRadius * sin(wrapped), tubeRadius * cos(wrapped), bias)
    }

    private static func lidPoint(_ theta: Double, _ radial: Double, _ bias: Double) -> Vec3 {
        let wrapped = floorMod(theta, tau)
        let point = ringPoint(wrapped, radial, H / 2.0)
        if abs(bias) < 1e-9 { return point }
        return rotateVertical([point], tubeRadius * sin(wrapped), tubeRadius * cos(wrapped), bias)[0]
    }

    private static func rotateVertical(_ points: [Vec3], _ pivotX: Double, _ pivotY: Double, _ angleDeg: Double) -> [Vec3] {
        if abs(angleDeg) < 1e-9 { return points }
        let angle = angleDeg * Double.pi / 180.0
        let c = cos(angle)
        let s = sin(angle)
        return points.map { point in
            let dx = point.x - pivotX
            let dy = point.y - pivotY
            return Vec3(pivotX + c * dx - s * dy, pivotY + s * dx + c * dy, point.z)
        }
    }

    private static func uniqueRing(_ points: [Vec3]) -> [Vec3] {
        if points.isEmpty { return points }
        var out = [points[0]]
        for index in 1..<points.count {
            if (points[index] - out[out.count - 1]).length() >= 1e-12 { out.append(points[index]) }
        }
        if out.count > 1 && (out[0] - out[out.count - 1]).length() < 1e-12 { out.removeLast() }
        return out
    }

    private static func camera() -> Camera {
        let tilt = TILT * Double.pi / 180.0
        let azimuth = AZIMUTH * Double.pi / 180.0
        let ca = cos(azimuth)
        let sa = sin(azimuth)
        let posDir = Vec3(0.0, -sin(tilt), cos(tilt))
        let dir = Vec3(ca * posDir.x - sa * posDir.y, sa * posDir.x + ca * posDir.y, posDir.z)
        let forward = unitEps(-dir)
        let worldUp = Vec3(0.0, 0.0, 1.0)
        let right = unitEps(forward.cross(worldUp))
        let up = unitEps(right.cross(forward))
        let position = dir * cameraDistance
        let rel = Vec3(0.0, 1.0, 0.0) - position
        let x = rel.dot(right)
        let y = rel.dot(up)
        let phi = atan2(x, y)
        let c = cos(phi)
        let s = sin(phi)
        return Camera(forward, right * c - up * s, right * s + up * c, position)
    }

    private static func lightDirection() -> Vec3 {
        let azimuth = lightAzimuth * Double.pi / 180.0
        let elevation = lightElevation * Double.pi / 180.0
        return Vec3(sin(azimuth) * cos(elevation), cos(azimuth) * cos(elevation), sin(elevation)).unit()
    }

    private static func faceColor(_ normal: Vec3, _ green: Bool, _ kind: FacetedFaceKind, _ light: Vec3) -> Rgb {
        let n = unitEps(normal)
        let ndl = max(0.0, n.dot(light))
        let up = max(0.0, n.z)
        if kind == .inner {
            return green ? ramp(greenInnerDark, greenInner, ndl * 0.7 + 0.15) : ramp(grayShadow * 0.92, grayShadow, ndl)
        }
        if kind == .outerChamfer {
            let base = green ? ramp(greenMid, greenLit, ndl) : ramp(grayShadow, grayLit, ndl)
            let rim = min(1.0, pow(ndl, 1.6) * 0.35 + up * 0.05)
            return (base * (1.0 - rim * 0.28) + rimLight * rim).clamped()
        }
        if kind == .top {
            return green ? ramp(greenShadow, greenLit, 0.25 + 0.75 * ndl) : ramp(grayShadow, trackLid, 0.45 + 0.55 * ndl)
        }
        if kind == .cap { return ramp(greenCapDark, greenCap, 0.35 + 0.5 * ndl) }
        return green ? ramp(greenShadow, greenMid, ndl) : ramp(grayShadow, grayLit, ndl)
    }

    private static func ramp(_ shadow: Rgb, _ lit: Rgb, _ t: Double) -> Rgb {
        let x = min(1.0, max(0.0, t))
        let smooth = x * x * (3.0 - 2.0 * x)
        return shadow * (1.0 - smooth) + lit * smooth
    }

    private static func projectPoints(_ verts: [Vec3], _ cam: Camera, _ scale: Double, _ side: Double) -> (points: [FacetedPoint], depth: Double) {
        let cx = side / 2.0
        let cy = side / 2.0
        var depth = 0.0
        let points = verts.map { point -> FacetedPoint in
            let rel = point - cam.position
            let x = rel.dot(cam.right)
            let y = rel.dot(cam.up)
            depth += rel.dot(cam.forward)
            return FacetedPoint(x: cx + x * scale, y: cy - y * scale)
        }
        return (points, depth / Double(verts.count))
    }

    private static func near(_ a: Double, _ b: Double) -> Bool { angularGap(a, b) < 1e-7 }

    private static func angularGap(_ a: Double, _ b: Double) -> Double {
        min(floorMod(a - b, tau), floorMod(b - a, tau))
    }

    private static func floorMod(_ value: Double, _ mod: Double) -> Double {
        let remainder = value.truncatingRemainder(dividingBy: mod)
        return remainder < 0 ? remainder + mod : remainder
    }

    private static func profileDistance(_ a: (Double, Double), _ b: (Double, Double)) -> Double {
        let dx = a.0 - b.0
        let dy = a.1 - b.1
        return sqrt(dx * dx + dy * dy)
    }

    private static func unitEps(_ v: Vec3) -> Vec3 { v * (1.0 / (v.length() + 1e-9)) }
}

struct FacetedRingModel: Equatable {
    var progress: Int
    var sweepDegrees: Double
    var faces: [FacetedRingFace]
}

struct FacetedRingFace: Equatable {
    var kind: FacetedFaceKind
    var progress: Bool
    var red: Int
    var green: Int
    var blue: Int
    var points: [FacetedPoint]
}

struct FacetedPoint: Equatable {
    var x: Double
    var y: Double
}

enum FacetedFaceKind: Equatable { case outerChamfer, body, inner, top, cap }

private struct Vec3 {
    var x: Double
    var y: Double
    var z: Double
    init(_ x: Double, _ y: Double, _ z: Double) {
        self.x = x
        self.y = y
        self.z = z
    }
    static func + (lhs: Vec3, rhs: Vec3) -> Vec3 { Vec3(lhs.x + rhs.x, lhs.y + rhs.y, lhs.z + rhs.z) }
    static func - (lhs: Vec3, rhs: Vec3) -> Vec3 { Vec3(lhs.x - rhs.x, lhs.y - rhs.y, lhs.z - rhs.z) }
    static prefix func - (value: Vec3) -> Vec3 { Vec3(-value.x, -value.y, -value.z) }
    static func * (lhs: Vec3, rhs: Double) -> Vec3 { Vec3(lhs.x * rhs, lhs.y * rhs, lhs.z * rhs) }
    func dot(_ other: Vec3) -> Double { x * other.x + y * other.y + z * other.z }
    func cross(_ other: Vec3) -> Vec3 {
        Vec3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
    }
    func length() -> Double { sqrt(x * x + y * y + z * z) }
    func unit() -> Vec3 { self * (1.0 / length()) }
}

private struct Rgb {
    var r: Double
    var g: Double
    var b: Double
    init(_ r: Double, _ g: Double, _ b: Double) {
        self.r = r
        self.g = g
        self.b = b
    }
    static func * (lhs: Rgb, rhs: Double) -> Rgb { Rgb(lhs.r * rhs, lhs.g * rhs, lhs.b * rhs) }
    static func + (lhs: Rgb, rhs: Rgb) -> Rgb { Rgb(lhs.r + rhs.r, lhs.g + rhs.g, lhs.b + rhs.b) }
    func clamped() -> Rgb { Rgb(min(1, max(0, r)), min(1, max(0, g)), min(1, max(0, b))) }
    var redByte: Int { channel(r) }
    var greenByte: Int { channel(g) }
    var blueByte: Int { channel(b) }
    private func channel(_ value: Double) -> Int {
        let clamped = min(1.0, max(0.0, value))
        return Int((clamped * 255.0).rounded())
    }
}

private struct Camera {
    var forward: Vec3
    var right: Vec3
    var up: Vec3
    var position: Vec3
    init(_ forward: Vec3, _ right: Vec3, _ up: Vec3, _ position: Vec3) {
        self.forward = forward
        self.right = right
        self.up = up
        self.position = position
    }
}

private struct RawFace {
    var verts: [Vec3]
    var progress: Bool
    var kind: FacetedFaceKind
}

private struct Drawn {
    var depth: Double
    var red: Int
    var green: Int
    var blue: Int
    var points: [FacetedPoint]
    var kind: FacetedFaceKind
    var progress: Bool
}

private let greenShadow = Rgb(16.0 / 255.0, 145.0 / 255.0, 78.0 / 255.0)
private let greenMid = Rgb(34.0 / 255.0, 176.0 / 255.0, 104.0 / 255.0)
private let greenLit = Rgb(48.0 / 255.0, 196.0 / 255.0, 124.0 / 255.0)
private let greenInner = Rgb(14.0 / 255.0, 150.0 / 255.0, 88.0 / 255.0)
private let greenInnerDark = Rgb(10.0 / 255.0, 130.0 / 255.0, 78.0 / 255.0)
private let greenCap = Rgb(36.0 / 255.0, 170.0 / 255.0, 98.0 / 255.0)
private let greenCapDark = Rgb(22.0 / 255.0, 148.0 / 255.0, 84.0 / 255.0)
private let grayShadow = Rgb(190.0 / 255.0, 202.0 / 255.0, 214.0 / 255.0)
private let grayLit = Rgb(226.0 / 255.0, 232.0 / 255.0, 240.0 / 255.0)
private let trackLid = Rgb(220.0 / 255.0, 227.0 / 255.0, 237.0 / 255.0)
private let rimLight = Rgb(210.0 / 255.0, 250.0 / 255.0, 236.0 / 255.0)
