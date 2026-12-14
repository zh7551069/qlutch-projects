package cn.com.qlutch.app.ui

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Overhead faceted tube. Locked constants match the rectangular-section ring:
 * the caller passes an already converted square side, and progress is an integer percent.
 * One is 1% of the ring, not a full turn. Nothing here reads page width.
 */
internal object FacetedProgressRingMath {
    const val H = 0.64
    const val W = 0.47
    const val CH_OUT = 0.0
    const val CH_IN = 0.040
    const val CAP_BIAS = 22.0
    const val TILT = -32.0
    const val AZIMUTH = 0.0
    const val PHASE = 18.0
    const val N = 10
    const val HOME_DESIGN_DIAMETER = 52f
    const val LABEL_FRACTION = 0.255
    const val LABEL_RED = 18
    const val LABEL_GREEN = 23
    const val LABEL_BLUE = 39

    private const val R = 1.0
    private const val PAD = 0.03
    private const val LIGHT_AZ = 40.0
    private const val LIGHT_EL = 48.0
    private const val CAM_DIST = 8.0
    private const val TAU = Math.PI * 2.0

    fun clampProgress(progress: Int): Int = progress.coerceIn(0, 100)

    fun displayLabel(progress: Int, label: String): String =
        if (label.isEmpty()) "${clampProgress(progress)}%" else label

    fun centerLabel(progress: Int, showsLabel: Boolean, label: String): String? =
        if (showsLabel) displayLabel(progress, label) else null

    fun accessibilityLabel(progress: Int): String = "进度 ${clampProgress(progress)}%"

    fun project(progress: Int, side: Float): FacetedRingModel {
        val clamped = clampProgress(progress)
        val fraction = clamped / 100.0
        val profile = tubeProfile()
        val (thetas, cut1) = buildThetas(fraction)
        val thetasC = ArrayList<Double>(thetas.size + 1)
        thetasC.addAll(thetas)
        thetasC.add(thetas[0] + TAU)
        val rings = ArrayList<List<Vec3>>(thetasC.size)
        val ringsBiased = ArrayList<List<Vec3>>(thetasC.size)
        for (theta in thetasC) {
            rings.add(profileRing(theta, profile, 0.0))
            val bias = if (cut1 != null && near(theta, cut1)) CAP_BIAS else 0.0
            ringsBiased.add(profileRing(theta, profile, bias))
        }

        var greenArc = 0.0
        val raw = ArrayList<RawFace>()
        for (index in thetas.indices) {
            val start = thetasC[index]
            val end = thetasC[index + 1]
            val green = isGreen(0.5 * (start + end), fraction)
            if (green) greenArc += end - start
            var ringA = rings[index]
            var ringB = rings[index + 1]
            if (cut1 != null && green) {
                if (near(start, cut1)) ringA = ringsBiased[index]
                if (near(end, cut1)) ringB = ringsBiased[index + 1]
            }
            for (k in profile.indices) {
                val k2 = (k + 1) % profile.size
                if (profileDistance(profile[k], profile[k2]) < 1e-12) continue
                val kind = kindFor(k)
                if (!green) {
                    val outerWall = k == 1
                    if (kind != FacetedFaceKind.Top && kind != FacetedFaceKind.OuterChamfer && !outerWall) continue
                    if (cut1 != null && near(start, cut1)) ringA = ringsBiased[index]
                    if (kind == FacetedFaceKind.Top) {
                        val biasA = if (cut1 != null && near(start, cut1)) CAP_BIAS else 0.0
                        raw.add(
                            RawFace(
                                listOf(
                                    lidPoint(start, -W / 2.0, biasA),
                                    lidPoint(end, -W / 2.0, 0.0),
                                    lidPoint(end, W / 2.0, 0.0),
                                    lidPoint(start, W / 2.0, biasA),
                                ),
                                progress = false,
                                kind = FacetedFaceKind.Top,
                            ),
                        )
                        continue
                    }
                }
                raw.add(
                    RawFace(
                        listOf(ringA[k], ringB[k], ringB[k2], ringA[k2]),
                        progress = green,
                        kind = kind,
                    ),
                )
            }
        }
        if (cut1 != null) {
            raw.add(RawFace(uniqueRing(profileRing(0.0, profile, 0.0)), progress = true, kind = FacetedFaceKind.Cap))
            raw.add(RawFace(uniqueRing(profileRing(cut1, profile, CAP_BIAS)), progress = true, kind = FacetedFaceKind.Cap))
        }

        val faces = if (side.isFinite() && side > 0f) shade(raw, side) else emptyList()
        return FacetedRingModel(
            progress = clamped,
            sweepDegrees = greenArc * 180.0 / Math.PI,
            faces = faces,
        )
    }

    private fun shade(raw: List<RawFace>, side: Float): List<FacetedRingFace> {
        val light = lightDirection()
        val cam = camera()
        val scale = (side / 2.0) / (R + W / 2.0 + H * 0.25) * (1.0 - PAD)
        val body = ArrayList<Drawn>()
        val caps = ArrayList<Drawn>()
        for (face in raw) {
            var verts = face.verts
            if (verts.size < 3) continue
            var normal = (verts[1] - verts[0]).cross(verts[2] - verts[0])
            if (normal.length() < 1e-12 && verts.size > 3) {
                normal = (verts[2] - verts[0]).cross(verts.last() - verts[0])
            }
            if (normal.length() < 1e-12) continue
            val toward = -cam.forward
            if (normal.dot(toward) < 0.0) {
                normal = -normal
                verts = verts.asReversed()
            }
            if (normal.dot(toward) < 0.0) continue
            val (points, depth) = projectPoints(verts, cam, scale, side)
            val drawn = Drawn(depth, faceColor(normal, face.progress, face.kind, light).toArgb(), points, face.kind, face.progress)
            if (face.kind == FacetedFaceKind.Cap) caps.add(drawn) else body.add(drawn)
        }
        body.sortByDescending { it.depth }
        caps.sortByDescending { it.depth }
        return (body + caps).map { FacetedRingFace(it.kind, it.progress, it.argb, it.points) }
    }

    private fun buildThetas(fraction: Double): Pair<List<Double>, Double?> {
        val thetas = ArrayList<Double>(N + 2)
        val phase = Math.toRadians(PHASE)
        for (index in 0 until N) {
            thetas.add(floorMod(phase + TAU * index / N, TAU))
        }
        val cut1 = if (fraction > 0.0 && fraction < 1.0) floorMod(TAU * fraction, TAU) else null
        if (cut1 != null) {
            for (cut in doubleArrayOf(0.0, cut1)) {
                if (thetas.all { angularGap(cut, it) > 1e-5 }) thetas.add(cut)
            }
        }
        thetas.sort()
        return thetas to cut1
    }

    private fun isGreen(mid: Double, fraction: Double): Boolean {
        if (fraction >= 1.0) return true
        if (fraction <= 0.0) return false
        return floorMod(mid, TAU) <= TAU * fraction + 1e-9
    }

    private fun kindFor(index: Int): FacetedFaceKind = when (index) {
        0 -> FacetedFaceKind.OuterChamfer
        1 -> if (CH_OUT < 1e-9) FacetedFaceKind.Body else FacetedFaceKind.OuterChamfer
        5, 6 -> FacetedFaceKind.Inner
        7 -> FacetedFaceKind.Top
        else -> FacetedFaceKind.Body
    }

    private fun tubeProfile(): List<Pair<Double, Double>> {
        val outer = W / 2.0
        val inner = -W / 2.0
        val top = H / 2.0
        val bottom = -H / 2.0
        return listOf(
            outer - CH_OUT to top,
            outer to top - CH_OUT,
            outer to bottom + 0.25 * CH_OUT,
            outer - CH_OUT to bottom,
            inner + CH_IN to bottom,
            inner to bottom + CH_IN,
            inner to top - CH_IN,
            inner + CH_IN to top,
        )
    }

    private fun ringPoint(theta: Double, radial: Double, z: Double): Vec3 {
        val radius = R + radial
        return Vec3(radius * sin(theta), radius * cos(theta), z)
    }

    private fun profileRing(theta: Double, profile: List<Pair<Double, Double>>, bias: Double): List<Vec3> {
        val wrapped = floorMod(theta, TAU)
        val points = profile.map { (radial, z) -> ringPoint(wrapped, radial, z) }
        if (kotlin.math.abs(bias) < 1e-9) return points
        return rotateVertical(points, R * sin(wrapped), R * cos(wrapped), bias)
    }

    private fun lidPoint(theta: Double, radial: Double, bias: Double): Vec3 {
        val wrapped = floorMod(theta, TAU)
        val point = ringPoint(wrapped, radial, H / 2.0)
        if (kotlin.math.abs(bias) < 1e-9) return point
        return rotateVertical(listOf(point), R * sin(wrapped), R * cos(wrapped), bias)[0]
    }

    private fun rotateVertical(points: List<Vec3>, pivotX: Double, pivotY: Double, angleDeg: Double): List<Vec3> {
        if (kotlin.math.abs(angleDeg) < 1e-9) return points
        val angle = Math.toRadians(angleDeg)
        val c = cos(angle)
        val s = sin(angle)
        return points.map { point ->
            val dx = point.x - pivotX
            val dy = point.y - pivotY
            Vec3(pivotX + c * dx - s * dy, pivotY + s * dx + c * dy, point.z)
        }
    }

    private fun uniqueRing(points: List<Vec3>): List<Vec3> {
        if (points.isEmpty()) return points
        val out = ArrayList<Vec3>()
        out.add(points[0])
        for (index in 1 until points.size) {
            if ((points[index] - out.last()).length() >= 1e-12) out.add(points[index])
        }
        if (out.size > 1 && (out[0] - out.last()).length() < 1e-12) out.removeAt(out.lastIndex)
        return out
    }

    private fun camera(): Camera {
        val tilt = Math.toRadians(TILT)
        val azimuth = Math.toRadians(AZIMUTH)
        val ca = cos(azimuth)
        val sa = sin(azimuth)
        val posDir = Vec3(0.0, -sin(tilt), cos(tilt))
        val dir = Vec3(ca * posDir.x - sa * posDir.y, sa * posDir.x + ca * posDir.y, posDir.z)
        val forward = unitEps(-dir)
        val worldUp = Vec3(0.0, 0.0, 1.0)
        var right = unitEps(forward.cross(worldUp))
        var up = unitEps(right.cross(forward))
        val position = dir * CAM_DIST
        val rel = Vec3(0.0, 1.0, 0.0) - position
        val x = rel.dot(right)
        val y = rel.dot(up)
        val phi = atan2(x, y)
        val c = cos(phi)
        val s = sin(phi)
        val turnedRight = right * c - up * s
        val turnedUp = right * s + up * c
        return Camera(forward, turnedRight, turnedUp, position)
    }

    private fun lightDirection(): Vec3 {
        val azimuth = Math.toRadians(LIGHT_AZ)
        val elevation = Math.toRadians(LIGHT_EL)
        return Vec3(sin(azimuth) * cos(elevation), cos(azimuth) * cos(elevation), sin(elevation)).unit()
    }

    private fun faceColor(normal: Vec3, green: Boolean, kind: FacetedFaceKind, light: Vec3): Rgb {
        val n = unitEps(normal)
        val ndl = max(0.0, n.dot(light))
        val up = max(0.0, n.z)
        if (kind == FacetedFaceKind.Inner) {
            return if (green) ramp(GREEN_INNER_DK, GREEN_INNER, ndl * 0.7 + 0.15)
            else ramp(GRAY_SHADOW * 0.92, GRAY_SHADOW, ndl)
        }
        if (kind == FacetedFaceKind.OuterChamfer) {
            val base = if (green) ramp(GREEN_MID, GREEN_LIT, ndl) else ramp(GRAY_SHADOW, GRAY_LIT, ndl)
            val rim = min(1.0, ndl.pow(1.6) * 0.35 + up * 0.05)
            return (base * (1.0 - rim * 0.28) + RIM * rim).clamped()
        }
        if (kind == FacetedFaceKind.Top) {
            return if (green) ramp(GREEN_SHADOW, GREEN_LIT, 0.25 + 0.75 * ndl)
            else ramp(GRAY_SHADOW, GRAY_TOP, 0.45 + 0.55 * ndl)
        }
        if (kind == FacetedFaceKind.Cap) return ramp(GREEN_CAP_DK, GREEN_CAP, 0.35 + 0.5 * ndl)
        return if (green) ramp(GREEN_SHADOW, GREEN_MID, ndl) else ramp(GRAY_SHADOW, GRAY_LIT, ndl)
    }

    private fun ramp(shadow: Rgb, lit: Rgb, t: Double): Rgb {
        val x = t.coerceIn(0.0, 1.0)
        val smooth = x * x * (3.0 - 2.0 * x)
        return shadow * (1.0 - smooth) + lit * smooth
    }

    private fun projectPoints(verts: List<Vec3>, cam: Camera, scale: Double, side: Float): Pair<List<FacetedPoint>, Double> {
        val cx = side / 2.0
        val cy = side / 2.0
        var depth = 0.0
        val points = verts.map { point ->
            val rel = point - cam.position
            val x = rel.dot(cam.right)
            val y = rel.dot(cam.up)
            depth += rel.dot(cam.forward)
            FacetedPoint((cx + x * scale).toFloat(), (cy - y * scale).toFloat())
        }
        return points to depth / verts.size
    }

    private fun near(a: Double, b: Double): Boolean = angularGap(a, b) < 1e-7

    private fun angularGap(a: Double, b: Double): Double =
        min(floorMod(a - b, TAU), floorMod(b - a, TAU))

    private fun floorMod(value: Double, mod: Double): Double {
        val remainder = value % mod
        return if (remainder < 0.0) remainder + mod else remainder
    }

    private fun profileDistance(a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
        val dx = a.first - b.first
        val dy = a.second - b.second
        return sqrt(dx * dx + dy * dy)
    }

    private fun unitEps(v: Vec3): Vec3 = v * (1.0 / (v.length() + 1e-9))
}

internal data class FacetedRingModel(
    val progress: Int,
    val sweepDegrees: Double,
    val faces: List<FacetedRingFace>,
)

internal data class FacetedRingFace(
    val kind: FacetedFaceKind,
    val progress: Boolean,
    val argb: Int,
    val points: List<FacetedPoint>,
)

internal data class FacetedPoint(val x: Float, val y: Float)

internal enum class FacetedFaceKind { OuterChamfer, Body, Inner, Top, Cap }

private data class Vec3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scale: Double) = Vec3(x * scale, y * scale, z * scale)
    operator fun unaryMinus() = Vec3(-x, -y, -z)
    fun dot(other: Vec3) = x * other.x + y * other.y + z * other.z
    fun cross(other: Vec3) = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x,
    )
    fun length() = sqrt(x * x + y * y + z * z)
    fun unit() = this * (1.0 / length())
}

private data class Rgb(val r: Double, val g: Double, val b: Double) {
    operator fun times(scale: Double) = Rgb(r * scale, g * scale, b * scale)
    operator fun plus(other: Rgb) = Rgb(r + other.r, g + other.g, b + other.b)
    fun clamped() = Rgb(r.coerceIn(0.0, 1.0), g.coerceIn(0.0, 1.0), b.coerceIn(0.0, 1.0))
    fun toArgb(): Int {
        fun channel(value: Double) = (value * 255.0).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }
}

private data class Camera(val forward: Vec3, val right: Vec3, val up: Vec3, val position: Vec3)

private data class RawFace(val verts: List<Vec3>, val progress: Boolean, val kind: FacetedFaceKind)

private data class Drawn(
    val depth: Double,
    val argb: Int,
    val points: List<FacetedPoint>,
    val kind: FacetedFaceKind,
    val progress: Boolean,
)

private val GREEN_SHADOW = Rgb(16.0 / 255.0, 145.0 / 255.0, 78.0 / 255.0)
private val GREEN_MID = Rgb(34.0 / 255.0, 176.0 / 255.0, 104.0 / 255.0)
private val GREEN_LIT = Rgb(48.0 / 255.0, 196.0 / 255.0, 124.0 / 255.0)
private val GREEN_INNER = Rgb(14.0 / 255.0, 150.0 / 255.0, 88.0 / 255.0)
private val GREEN_INNER_DK = Rgb(10.0 / 255.0, 130.0 / 255.0, 78.0 / 255.0)
private val GREEN_CAP = Rgb(36.0 / 255.0, 170.0 / 255.0, 98.0 / 255.0)
private val GREEN_CAP_DK = Rgb(22.0 / 255.0, 148.0 / 255.0, 84.0 / 255.0)
private val GRAY_SHADOW = Rgb(190.0 / 255.0, 202.0 / 255.0, 214.0 / 255.0)
private val GRAY_LIT = Rgb(226.0 / 255.0, 232.0 / 255.0, 240.0 / 255.0)
private val GRAY_TOP = Rgb(220.0 / 255.0, 227.0 / 255.0, 237.0 / 255.0)
private val RIM = Rgb(210.0 / 255.0, 250.0 / 255.0, 236.0 / 255.0)
