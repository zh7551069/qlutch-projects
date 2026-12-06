import Foundation

/// Standalone checks for the faceted ring. Compile with FacetedProgressRingMath.swift.
/// Not part of the app target.

@main
struct FacetedProgressRingCheckRunner {
    static func main() {
        runFacetedProgressRingChecks()
    }
}

func runFacetedProgressRingChecks() {

func check(_ condition: Bool, _ message: String) {
    if !condition {
        let line = "FAIL \(message)\n"
        FileHandle.standardError.write(Data(line.utf8))
        exit(1)
    }
}

func near(_ actual: Double, _ expected: Double, _ tol: Double, _ message: String) {
    check(abs(actual - expected) <= tol, "\(message): \(actual) != \(expected)")
}

let side = 230.0
let samples = [0, 1, 50, 91, 100]
let sweeps = [0.0, 3.6, 180.0, 327.6, 360.0]
let faceCounts = [20, 30, 50, 66, 60]
let greenCounts = [0, 8, 38, 62, 60]
let capCounts = [0, 2, 2, 2, 0]

for index in samples.indices {
    let progress = samples[index]
    let model = FacetedProgressRingMath.project(progress: progress, side: side)
    check(model.progress == progress, "progress \(progress)")
    near(model.sweepDegrees, sweeps[index], 1e-6, "sweep \(progress)")
    check(model.faces.count == faceCounts[index], "faces \(progress)")
    check(model.faces.filter(\.progress).count == greenCounts[index], "green \(progress)")
    check(model.faces.filter { $0.kind == .cap }.count == capCounts[index], "caps \(progress)")
    check(FacetedProgressRingMath.centerLabel(progress: progress, showsLabel: true, label: "") == "\(progress)%", "label \(progress)")
    check(FacetedProgressRingMath.centerLabel(progress: progress, showsLabel: false, label: "") == nil, "hidden \(progress)")
    check(FacetedProgressRingMath.centerLabel(progress: progress, showsLabel: false, label: "完成") == nil, "hidden custom \(progress)")
    check(FacetedProgressRingMath.accessibilityLabel(progress: progress) == "进度 \(progress)%", "a11y \(progress)")
}

let one = FacetedProgressRingMath.project(progress: 1, side: side)
let full = FacetedProgressRingMath.project(progress: 100, side: side)
check(abs(one.sweepDegrees - full.sweepDegrees) > 1, "1% is not a full ring")
check(FacetedProgressRingMath.clampProgress(-1) == 0, "clamp low")
check(FacetedProgressRingMath.clampProgress(Int.min) == 0, "clamp min")
check(FacetedProgressRingMath.clampProgress(101) == 100, "clamp high")
check(FacetedProgressRingMath.clampProgress(Int.max) == 100, "clamp max")
check(FacetedProgressRingMath.project(progress: -20, side: side).faces.count == 20, "negative faces")
near(FacetedProgressRingMath.project(progress: 140, side: side).sweepDegrees, 360, 1e-6, "overflow sweep")
check(FacetedProgressRingMath.displayLabel(progress: -4, label: "") == "0%", "label clamp")
check(FacetedProgressRingMath.displayLabel(progress: 180, label: "") == "100%", "label clamp high")
check(FacetedProgressRingMath.centerLabel(progress: 91, showsLabel: true, label: "完成") == "完成", "custom label")
check(FacetedProgressRingMath.centerLabel(progress: -4, showsLabel: false, label: "9%") == nil, "hidden illegal")

check(FacetedProgressRingMath.H == 0.64, "H")
check(FacetedProgressRingMath.W == 0.47, "W")
check(FacetedProgressRingMath.CH_OUT == 0, "ch_out")
check(FacetedProgressRingMath.CH_IN == 0.040, "ch_in")
check(FacetedProgressRingMath.CAP_BIAS == 22, "cap_bias")
check(FacetedProgressRingMath.TILT == -32, "tilt")
check(FacetedProgressRingMath.AZIMUTH == 0, "azimuth")
check(FacetedProgressRingMath.PHASE == 18, "phase")
check(FacetedProgressRingMath.N == 10, "N")
check(FacetedProgressRingMath.homeDesignDiameter == 52, "home diameter")

let ring = FacetedProgressRingMath.project(progress: 91, side: side)
let caps = ring.faces.filter { $0.kind == .cap }
check(caps.count == 2, "two caps")
check(caps.allSatisfy { $0.points.count == 6 }, "cap hexagon")
let centroids = caps.map { face -> (Double, Double) in
    let x = face.points.map(\.x).reduce(0, +) / Double(face.points.count)
    let y = face.points.map(\.y).reduce(0, +) / Double(face.points.count)
    return (x, y)
}
check(centroids.contains { abs($0.0 - 76.38) < 0.05 && abs($0.1 - 60.31) < 0.05 }, "left cap")
check(centroids.contains { abs($0.0 - 115.00) < 0.05 && abs($0.1 - 51.59) < 0.05 }, "top cap")

func average(_ kind: FacetedFaceKind, _ progress: Bool) -> (Int, Int, Int) {
    let faces = ring.faces.filter { $0.kind == kind && $0.progress == progress }
    check(!faces.isEmpty, "missing \(kind)")
    let red = Int((Double(faces.map(\.red).reduce(0, +)) / Double(faces.count)).rounded())
    let green = Int((Double(faces.map(\.green).reduce(0, +)) / Double(faces.count)).rounded())
    let blue = Int((Double(faces.map(\.blue).reduce(0, +)) / Double(faces.count)).rounded())
    return (red, green, blue)
}

let greenTop = average(.top, true)
let grayTop = average(.top, false)
let greenBody = average(.body, true)
check(greenTop == (45, 191, 120), "green top \(greenTop)")
check(grayTop == (218, 226, 236), "gray top \(grayTop)")
check(greenBody == (26, 163, 93), "green body \(greenBody)")

let half = FacetedProgressRingMath.project(progress: 50, side: side)
let greenX = half.faces.filter(\.progress).flatMap(\.points).map(\.x).reduce(0, +) / Double(half.faces.filter(\.progress).flatMap(\.points).count)
let trackPoints = half.faces.filter { !$0.progress }.flatMap(\.points)
let trackX = trackPoints.map(\.x).reduce(0, +) / Double(trackPoints.count)
check(greenX > side / 2, "half ring grows clockwise")
check(trackX < side / 2, "remaining track stays on the left")

let sliver = FacetedProgressRingMath.project(progress: 1, side: side)
let sliverPoints = sliver.faces.filter(\.progress).flatMap(\.points)
let sliverY = sliverPoints.map(\.y).reduce(0, +) / Double(sliverPoints.count)
check(sliverY < side * 0.40, "1% sits at 12 o'clock")
check(FacetedProgressRingMath.project(progress: 0, side: side).faces.allSatisfy { !$0.progress }, "empty has no green")
check(FacetedProgressRingMath.project(progress: 100, side: side).faces.allSatisfy(\.progress), "full ring is green")

    print("faceted progress ring checks passed")
}
