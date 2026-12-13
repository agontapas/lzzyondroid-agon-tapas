package com.clarity.wellbeing.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class AppWallpaperPreset(
    val id: Int,
    val name: String,
    val category: String
)

val APP_DOT_LINE_WALLPAPERS: List<AppWallpaperPreset> = listOf(
    // Flowers (0 - 6)
    AppWallpaperPreset(0, "Lotus Mandala", "Flowers"),
    AppWallpaperPreset(1, "Sakura Branch", "Flowers"),
    AppWallpaperPreset(2, "Sunflower Spiral", "Flowers"),
    AppWallpaperPreset(3, "Crimson Rose", "Flowers"),
    AppWallpaperPreset(4, "Dandelion Wish", "Flowers"),
    AppWallpaperPreset(5, "Tulip Trio", "Flowers"),
    AppWallpaperPreset(6, "Wildflower Meadow", "Flowers"),
    // Space (7 - 13)
    AppWallpaperPreset(7, "Ringed Saturn", "Space"),
    AppWallpaperPreset(8, "Spiral Galaxy", "Space"),
    AppWallpaperPreset(9, "Crescent & Stars", "Space"),
    AppWallpaperPreset(10, "Solar Eclipse", "Space"),
    AppWallpaperPreset(11, "Orion Constellation", "Space"),
    AppWallpaperPreset(12, "Halley Comet", "Space"),
    AppWallpaperPreset(13, "Accretion Singularity", "Space"),
    // Paintings (14 - 19)
    AppWallpaperPreset(14, "Starry Night Swirls", "Paintings"),
    AppWallpaperPreset(15, "The Great Wave", "Paintings"),
    AppWallpaperPreset(16, "Water Lilies Pond", "Paintings"),
    AppWallpaperPreset(17, "Seurat Vase Blooms", "Paintings"),
    AppWallpaperPreset(18, "Klimt Gold Spirals", "Paintings"),
    AppWallpaperPreset(19, "Mondrian Dot Grid", "Paintings")
)

private fun deterministicHash(seed: Int): Float {
    val s = sin(seed * 12.9898 + 78.233) * 43758.5453
    return (s - floor(s)).toFloat()
}

@Composable
fun AppDotLineWallpaper(
    styleIndex: Int,
    modifier: Modifier = Modifier,
    isThumbnail: Boolean = false
) {
    if (styleIndex < 0 || styleIndex >= APP_DOT_LINE_WALLPAPERS.size) return

    Canvas(modifier = modifier.fillMaxSize()) {
        drawDotArtPattern(styleIndex = styleIndex, isThumbnail = isThumbnail)
    }
}

private fun DrawScope.drawDotArtPattern(styleIndex: Int, isThumbnail: Boolean) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val minDim = minOf(w, h)
    val cx = w * 0.5f
    val cy = h * 0.5f
    val alphaScale = if (isThumbnail) 0.85f else 0.34f
    val dotUnit = if (isThumbnail) maxOf(1.1f, minDim * 0.022f) else maxOf(1.8f, minDim * 0.0046f)
    val dashEffect = PathEffect.dashPathEffect(
        if (isThumbnail) floatArrayOf(2f, 3f) else floatArrayOf(4f, 8f),
        0f
    )

    fun dot(x: Float, y: Float, r: Float, color: Color, a: Float = 1f) {
        drawCircle(
            color = color.copy(alpha = (a * alphaScale).coerceIn(0f, 1f)),
            radius = maxOf(0.6f, r),
            center = Offset(x, y)
        )
    }

    fun dashedSegment(x1: Float, y1: Float, x2: Float, y2: Float, color: Color, a: Float = 0.65f, stroke: Float = 1.2f) {
        drawLine(
            color = color.copy(alpha = (a * alphaScale).coerceIn(0f, 1f)),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = stroke,
            pathEffect = dashEffect
        )
    }

    when (styleIndex) {
        // ==================== FLOWERS (0 - 6) ====================
        0 -> { // Lotus Mandala
            val teal = Color(0xFF67E8F9)
            val pearl = Color(0xFFF4F4F5)
            val gold = Color(0xFFFDE047)
            val centerY = if (isThumbnail) cy else cy * 0.96f
            val layers = listOf(
                Triple(8, minDim * 0.22f, Pair(0.42f, pearl)),
                Triple(12, minDim * 0.33f, Pair(0.34f, teal)),
                Triple(16, minDim * 0.42f, Pair(0.26f, pearl))
            )
            val steps = if (isThumbnail) 10 else 20
            for ((petals, radius, meta) in layers) {
                val (widthFactor, col) = meta
                for (p in 0 until petals) {
                    val baseAngle = (p.toFloat() / petals) * 2.0 * PI - PI / 2.0
                    for (s in 1..steps) {
                        val t = s.toFloat() / steps
                        val r = radius * t
                        val spread = sin(t * PI) * widthFactor * (PI / petals) * 1.4
                        for (side in listOf(-1, 1)) {
                            val a = baseAngle + side * spread
                            dot(
                                cx + (cos(a) * r).toFloat(),
                                centerY + (sin(a) * r).toFloat(),
                                dotUnit * (0.75f + 0.35f * (1f - t)),
                                col,
                                0.88f
                            )
                        }
                    }
                }
            }
            val stamenCount = if (isThumbnail) 12 else 24
            for (i in 0 until stamenCount) {
                val a = (i.toDouble() / stamenCount) * 2.0 * PI
                dot(
                    cx + (cos(a) * minDim * 0.08f).toFloat(),
                    centerY + (sin(a) * minDim * 0.08f).toFloat(),
                    dotUnit * 0.9f,
                    gold,
                    0.95f
                )
            }
            dot(cx, centerY, dotUnit * 1.4f, gold, 1f)
        }

        1 -> { // Sakura Branch
            val sakura = Color(0xFFF9A8D4)
            val blossomCore = Color(0xFFFDBA74)
            val branch = Color(0xFFA1A1AA)
            val steps = if (isThumbnail) 18 else 42
            var prevPt: Offset? = null
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val bx = w * (0.04f + 0.88f * t)
                val by = h * (0.72f - 0.48f * t + sin(t * 5.2f) * 0.05f)
                val pt = Offset(bx, by)
                prevPt?.let { dashedSegment(it.x, it.y, pt.x, pt.y, branch, 0.55f) }
                if (i % 2 == 0) dot(bx, by, dotUnit * 0.85f, branch, 0.72f)
                prevPt = pt
            }
            val blossoms = listOf(
                Triple(w * 0.28f, h * 0.56f, minDim * 0.11f),
                Triple(w * 0.52f, h * 0.42f, minDim * 0.13f),
                Triple(w * 0.76f, h * 0.30f, minDim * 0.10f),
                Triple(w * 0.36f, h * 0.31f, minDim * 0.08f)
            )
            val pSteps = if (isThumbnail) 7 else 14
            for ((bx, by, br) in blossoms) {
                for (petal in 0 until 5) {
                    val pa = (petal / 5.0) * 2.0 * PI - PI / 2.0
                    for (s in 1..pSteps) {
                        val t = s.toFloat() / pSteps
                        val d = br * sin(t * PI * 0.85).toFloat()
                        val off = (t - 0.5) * 0.42
                        dot(bx + (cos(pa + off) * d).toFloat(), by + (sin(pa + off) * d).toFloat(), dotUnit * 0.85f, sakura, 0.92f)
                        dot(bx + (cos(pa - off) * d).toFloat(), by + (sin(pa - off) * d).toFloat(), dotUnit * 0.85f, sakura, 0.92f)
                    }
                }
                dot(bx, by, dotUnit * 1.25f, blossomCore, 1f)
            }
            val driftCount = if (isThumbnail) 10 else 28
            for (i in 0 until driftCount) {
                dot(deterministicHash(i * 17 + 1) * w, deterministicHash(i * 31 + 3) * h, dotUnit * 0.75f, sakura, 0.65f)
            }
        }

        2 -> { // Sunflower Spiral
            val gold = Color(0xFFFACC15)
            val amber = Color(0xFFD97706)
            val sage = Color(0xFF86EFAC)
            val flowerY = h * 0.44f
            val seeds = if (isThumbnail) 85 else 220
            val maxSeedR = minDim * 0.21f
            for (i in 0 until seeds) {
                val angle = i * 2.3999632
                val r = maxSeedR * sqrt(i.toFloat() / seeds)
                dot(
                    cx + (cos(angle) * r).toFloat(),
                    flowerY + (sin(angle) * r).toFloat(),
                    dotUnit * (0.72f + 0.38f * i / seeds),
                    amber,
                    0.92f
                )
            }
            val petals = if (isThumbnail) 16 else 24
            val petalSteps = if (isThumbnail) 6 else 12
            for (p in 0 until petals) {
                val pa = (p.toDouble() / petals) * 2.0 * PI
                for (s in 1..petalSteps) {
                    val t = s.toFloat() / petalSteps
                    val r = maxSeedR * 1.05f + t * minDim * 0.19f
                    val halfW = sin(t * PI) * 0.11
                    dot(cx + (cos(pa - halfW) * r).toFloat(), flowerY + (sin(pa - halfW) * r).toFloat(), dotUnit * 0.85f, gold, 0.9f)
                    dot(cx + (cos(pa + halfW) * r).toFloat(), flowerY + (sin(pa + halfW) * r).toFloat(), dotUnit * 0.85f, gold, 0.9f)
                }
            }
            val stemSteps = if (isThumbnail) 8 else 20
            for (s in 0..stemSteps) {
                val startY = flowerY + maxSeedR * 1.15f
                val sy = startY + (h - startY) * (s.toFloat() / stemSteps)
                val sx = cx + sin(s * 0.25f) * minDim * 0.02f
                dot(sx, sy, dotUnit * 0.9f, sage, 0.78f)
            }
        }

        3 -> { // Crimson Rose
            val rose = Color(0xFFFB7185)
            val deepRose = Color(0xFFF43F5E)
            val leaf = Color(0xFF4ADE80)
            val bloomY = h * 0.45f
            val pts = if (isThumbnail) 140 else 380
            for (i in 0 until pts) {
                val t = i.toFloat() / pts
                val theta = t * PI * 10.0
                val lobe = 1.0 + 0.22 * sin(theta * 2.5 + t * 4.0)
                val r = minDim * 0.34f * t.pow(0.72f) * lobe.toFloat()
                val col = if (t < 0.45f) deepRose else rose
                dot(cx + (cos(theta) * r).toFloat(), bloomY + (sin(theta) * r).toFloat(), dotUnit * (0.75f + 0.4f * t), col, 0.92f)
            }
            val stemPts = if (isThumbnail) 8 else 18
            for (s in 0..stemPts) {
                val startY = bloomY + minDim * 0.32f
                val sy = startY + (h * 0.94f - startY) * (s.toFloat() / stemPts)
                dot(cx, sy, dotUnit * 0.85f, leaf, 0.78f)
                if (s == (stemPts * 0.45f).toInt() || s == (stemPts * 0.7f).toInt()) {
                    val dir = if (s % 2 == 0) 1f else -1f
                    val leafSteps = if (isThumbnail) 5 else 10
                    for (l in 1..leafSteps) {
                        val lt = l.toFloat() / leafSteps
                        dot(cx + dir * lt * minDim * 0.16f, sy - sin(lt * PI).toFloat() * minDim * 0.06f, dotUnit * 0.8f, leaf, 0.82f)
                    }
                }
            }
        }

        4 -> { // Dandelion Wish
            val white = Color(0xFFF4F4F5)
            val mint = Color(0xFFA7F3D0)
            val headX = w * 0.38f
            val headY = h * 0.46f
            val headR = minDim * 0.25f
            val spokes = if (isThumbnail) 18 else 34
            for (i in 0 until spokes) {
                val a = (i.toDouble() / spokes) * 2.0 * PI
                val len = headR * (0.78f + 0.22f * deterministicHash(i + 11))
                val ex = headX + (cos(a) * len).toFloat()
                val ey = headY + (sin(a) * len).toFloat()
                if (i % 3 != 0) dashedSegment(headX, headY, ex, ey, white, 0.5f, 0.9f)
                dot(ex, ey, dotUnit * 0.95f, white, 0.95f)
                dot(ex + (cos(a - 0.3) * dotUnit * 2.1f).toFloat(), ey + (sin(a - 0.3) * dotUnit * 2.1f).toFloat(), dotUnit * 0.55f, mint, 0.7f)
                dot(ex + (cos(a + 0.3) * dotUnit * 2.1f).toFloat(), ey + (sin(a + 0.3) * dotUnit * 2.1f).toFloat(), dotUnit * 0.55f, mint, 0.7f)
            }
            dot(headX, headY, dotUnit * 1.5f, mint, 0.95f)
            val stemSteps = if (isThumbnail) 8 else 20
            for (s in 1..stemSteps) {
                val t = s.toFloat() / stemSteps
                dot(headX - t * minDim * 0.06f, headY + t * (h - headY) * 0.92f, dotUnit * 0.85f, mint, 0.72f)
            }
            val wishes = if (isThumbnail) 6 else 14
            for (i in 0 until wishes) {
                val t = (i + 1f) / wishes
                val wx = headX + headR * 0.7f + t * (w * 0.54f) + sin(i * 1.9f) * minDim * 0.04f
                val wy = headY - t * (h * 0.38f) + cos(i * 2.3f) * minDim * 0.05f
                dot(wx, wy, dotUnit * 0.85f, white, 0.88f)
                dot(wx - dotUnit * 2.2f, wy + dotUnit * 1.8f, dotUnit * 0.55f, mint, 0.65f)
            }
        }

        5 -> { // Tulip Trio
            val coral = Color(0xFFFB923C)
            val lavender = Color(0xFFC084FC)
            val rose = Color(0xFFF472B6)
            val stemGreen = Color(0xFF6EE7B7)
            val tulips = listOf(
                Triple(w * 0.28f, h * 0.36f, Pair(-0.14f, coral)),
                Triple(w * 0.50f, h * 0.25f, Pair(0.0f, rose)),
                Triple(w * 0.72f, h * 0.39f, Pair(0.15f, lavender))
            )
            val stemN = if (isThumbnail) 8 else 18
            val cupN = if (isThumbnail) 9 else 18
            for ((tx, topY, meta) in tulips) {
                val (tilt, col) = meta
                for (s in 0..stemN) {
                    val frac = s.toFloat() / stemN
                    val sx = tx + sin(frac * PI).toFloat() * tilt * minDim * 0.2f
                    val sy = topY + minDim * 0.14f + frac * (h * 0.92f - topY - minDim * 0.14f)
                    dot(sx, sy, dotUnit * 0.85f, stemGreen, 0.75f)
                }
                for (c in 0..cupN) {
                    val u = (c.toFloat() / cupN) * 2f - 1f
                    val bx = tx + u * minDim * 0.11f
                    val by = topY + minDim * 0.14f - (1f - u * u) * minDim * 0.02f - abs(u) * minDim * 0.14f
                    dot(bx, by, dotUnit * 0.95f, col, 0.95f)
                    if (c % 2 == 0) {
                        dot(tx + u * minDim * 0.06f, by + minDim * 0.04f, dotUnit * 0.85f, col, 0.82f)
                    }
                }
                dot(tx, topY - minDim * 0.02f, dotUnit, col, 0.95f)
            }
        }

        6 -> { // Wildflower Meadow
            val grass = Color(0xFF4ADE80)
            val daisy = Color(0xFFF4F4F5)
            val buttercup = Color(0xFFFACC15)
            val lilac = Color(0xFFA78BFA)
            val blades = if (isThumbnail) 14 else 36
            val segs = if (isThumbnail) 5 else 11
            val petals = if (isThumbnail) 6 else 8
            for (b in 0 until blades) {
                val bx = (w * (b + 0.5f)) / blades
                val height = h * (0.18f + 0.34f * deterministicHash(b * 7 + 2))
                val lean = (deterministicHash(b * 13 + 5) - 0.5f) * minDim * 0.12f
                for (s in 0..segs) {
                    val t = s.toFloat() / segs
                    dot(bx + lean * t * t, h * 0.96f - height * t, dotUnit * 0.72f, grass, 0.7f)
                }
                if (b % 3 == 0) {
                    val fx = bx + lean
                    val fy = h * 0.96f - height
                    val bloomCol = if (b % 6 == 0) lilac else daisy
                    for (p in 0 until petals) {
                        val a = (p.toDouble() / petals) * 2.0 * PI
                        dot(fx + (cos(a) * dotUnit * 3.1f).toFloat(), fy + (sin(a) * dotUnit * 3.1f).toFloat(), dotUnit * 0.8f, bloomCol, 0.95f)
                    }
                    dot(fx, fy, dotUnit * 0.9f, buttercup, 1f)
                }
            }
        }

        // ==================== SPACE (7 - 13) ====================
        7 -> { // Ringed Saturn
            val cream = Color(0xFFFDE68A)
            val ochre = Color(0xFFF59E0B)
            val skyBlue = Color(0xFF93C5FD)
            val rPlanet = minDim * 0.19f
            val tilt = -0.34
            val cosT = cos(tilt)
            val sinT = sin(tilt)
            val starCount = if (isThumbnail) 16 else 55
            for (i in 0 until starCount) {
                dot(deterministicHash(i * 19 + 3) * w, deterministicHash(i * 41 + 7) * h, dotUnit * (0.45f + 0.55f * deterministicHash(i)), skyBlue, 0.65f)
            }
            val ringBands = if (isThumbnail) 3 else 5
            val ringPts = if (isThumbnail) 44 else 90
            for (b in 0 until ringBands) {
                val rx = rPlanet * (1.55f + b * 0.2f)
                val ry = rx * 0.31f
                for (i in 0 until ringPts) {
                    val a = (i.toDouble() / ringPts) * 2.0 * PI
                    val lx = cos(a) * rx
                    val ly = sin(a) * ry
                    val px = cx + (lx * cosT - ly * sinT).toFloat()
                    val py = cy + (lx * sinT + ly * cosT).toFloat()
                    if (sin(a) < 0 && hypot((px - cx).toDouble(), (py - cy).toDouble()) < rPlanet * 0.96) continue
                    dot(px, py, dotUnit * 0.72f, if (b % 2 == 0) cream else skyBlue, 0.85f)
                }
            }
            val rings = if (isThumbnail) 7 else 13
            for (r in 0..rings) {
                val rad = (rPlanet * r) / rings
                val n = maxOf(1, (r * if (isThumbnail) 5 else 7).toFloat().roundToInt())
                for (k in 0 until n) {
                    val a = (k.toDouble() / n) * 2.0 * PI
                    val px = cx + (cos(a) * rad).toFloat()
                    val py = cy + (sin(a) * rad).toFloat()
                    val shade = 0.55f + 0.45f * (((px - cx) / rPlanet) * -0.5f + 0.5f)
                    dot(px, py, dotUnit * 0.82f, if (abs(py - cy) < rPlanet * 0.25f) ochre else cream, shade)
                }
            }
        }

        8 -> { // Spiral Galaxy
            val cyan = Color(0xFF38BDF8)
            val violet = Color(0xFFC084FC)
            val starWhite = Color(0xFFF4F4F5)
            val ptsPerArm = if (isThumbnail) 65 else 190
            val maxR = minDim * 0.45f
            for (arm in 0 until 2) {
                val armOffset = arm * PI
                for (i in 0 until ptsPerArm) {
                    val t = i.toFloat() / ptsPerArm
                    val r = maxR * t.pow(0.82f)
                    val scatter = (deterministicHash(i * 13 + arm * 97) - 0.5f) * minDim * (0.04f + 0.08f * t)
                    val theta = armOffset + t * PI * 2.8
                    val px = cx + (cos(theta) * (r + scatter)).toFloat()
                    val py = cy + (sin(theta) * (r + scatter) * 0.74).toFloat()
                    val col = when {
                        t < 0.25f -> starWhite
                        arm == 0 -> cyan
                        else -> violet
                    }
                    dot(px, py, dotUnit * (0.55f + 0.75f * (1f - t * 0.6f)), col, 0.92f - t * 0.25f)
                }
            }
            dot(cx, cy, dotUnit * 1.9f, starWhite, 1f)
        }

        9 -> { // Crescent Moon & Stars
            val silver = Color(0xFFE4E4E7)
            val goldStar = Color(0xFFFDE047)
            val moonX = cx - minDim * 0.06f
            val moonY = cy
            val moonR = minDim * 0.27f
            val cutX = moonX + moonR * 0.44f
            val cutY = moonY - moonR * 0.14f
            val cutR = moonR * 0.86f
            val step = if (isThumbnail) maxOf(2.4f, minDim * 0.06f) else maxOf(6f, minDim * 0.017f)
            var y = moonY - moonR
            while (y <= moonY + moonR) {
                var x = moonX - moonR
                while (x <= moonX + moonR) {
                    val inMoon = hypot((x - moonX).toDouble(), (y - moonY).toDouble()) <= moonR
                    val inCut = hypot((x - cutX).toDouble(), (y - cutY).toDouble()) <= cutR
                    if (inMoon && !inCut) dot(x, y, dotUnit * 0.82f, silver, 0.92f)
                    x += step
                }
                y += step
            }
            val stars = listOf(
                Triple(w * 0.74f, h * 0.28f, 1.3f),
                Triple(w * 0.82f, h * 0.56f, 1.0f),
                Triple(w * 0.22f, h * 0.24f, 0.95f),
                Triple(w * 0.64f, h * 0.76f, 1.1f)
            )
            for ((sx, sy, scale) in stars) {
                val arm = minDim * 0.06f * scale
                dot(sx, sy, dotUnit * 1.15f, goldStar, 1f)
                dashedSegment(sx - arm, sy, sx + arm, sy, goldStar, 0.75f, 1f)
                dashedSegment(sx, sy - arm, sx, sy + arm, goldStar, 0.75f, 1f)
            }
        }

        10 -> { // Solar Eclipse
            val gold = Color(0xFFFBBF24)
            val corona = Color(0xFFFEF3C7)
            val eclipseR = minDim * 0.17f
            val rays = if (isThumbnail) 24 else 48
            val steps = if (isThumbnail) 4 else 9
            for (i in 0 until rays) {
                val a = (i.toDouble() / rays) * 2.0 * PI
                val streamLen = eclipseR * (0.45f + 1.15f * deterministicHash(i * 19 + 5))
                for (s in 1..steps) {
                    val r = eclipseR * 1.04f + (streamLen * s) / steps
                    dot(
                        cx + (cos(a) * r).toFloat(),
                        cy + (sin(a) * r).toFloat(),
                        dotUnit * (1f - 0.45f * s / steps),
                        if (s <= 2) gold else corona,
                        0.95f - (s.toFloat() / steps) * 0.55f
                    )
                }
            }
            val flareN = if (isThumbnail) 16 else 36
            for (i in 0 until flareN) {
                val a = (i.toDouble() / flareN) * 2.0 * PI
                dot(cx + (cos(a) * eclipseR).toFloat(), cy + (sin(a) * eclipseR).toFloat(), dotUnit * 0.95f, gold, 0.95f)
            }
            dot(cx + (cos(-0.7) * eclipseR).toFloat(), cy + (sin(-0.7) * eclipseR).toFloat(), dotUnit * 2.1f, corona, 1f)
        }

        11 -> { // Orion Constellation
            val starCol = Color(0xFFE0F2FE)
            val warmStar = Color(0xFFFDBA74)
            val lineCol = Color(0xFF60A5FA)
            val bgCount = if (isThumbnail) 18 else 65
            for (i in 0 until bgCount) {
                dot(deterministicHash(i * 23 + 9) * w, deterministicHash(i * 53 + 2) * h, dotUnit * 0.5f, starCol, 0.45f)
            }
            val orion = listOf(
                Triple(w * 0.34f, h * 0.25f, true),
                Triple(w * 0.66f, h * 0.29f, false),
                Triple(w * 0.44f, h * 0.51f, false),
                Triple(w * 0.50f, h * 0.49f, false),
                Triple(w * 0.56f, h * 0.47f, false),
                Triple(w * 0.36f, h * 0.74f, false),
                Triple(w * 0.67f, h * 0.72f, false)
            )
            val edges = listOf(0 to 1, 0 to 2, 1 to 4, 2 to 3, 3 to 4, 2 to 5, 4 to 6, 5 to 6)
            for ((a, b) in edges) {
                dashedSegment(orion[a].first, orion[a].second, orion[b].first, orion[b].second, lineCol, 0.72f, 1f)
            }
            for ((sx, sy, isWarm) in orion) {
                dot(sx, sy, dotUnit * 1.65f, if (isWarm) warmStar else starCol, 1f)
            }
        }

        12 -> { // Halley Comet
            val ice = Color(0xFF7DD3FC)
            val tailTint = Color(0xFFE0F2FE)
            val headX = w * 0.26f
            val headY = h * 0.68f
            val tailDots = if (isThumbnail) 45 else 140
            for (i in 0 until tailDots) {
                val t = i.toFloat() / tailDots
                val spread = (deterministicHash(i * 19 + 4) - 0.5f) * (0.04f + 0.24f * t) * minDim
                val tx = headX + t * w * 0.64f + spread * 0.4f
                val ty = headY - t * h * 0.50f + spread
                dot(tx, ty, dotUnit * (1.0f - 0.55f * t), if (t < 0.25f) ice else tailTint, 0.9f - t * 0.65f)
            }
            for (r in 1..3) {
                val ringN = 8 * r
                for (k in 0 until ringN) {
                    val a = (k.toDouble() / ringN) * 2.0 * PI
                    dot(headX + (cos(a) * r * dotUnit * 1.4f).toFloat(), headY + (sin(a) * r * dotUnit * 1.4f).toFloat(), dotUnit * 0.8f, ice, 0.9f - r * 0.2f)
                }
            }
            dot(headX, headY, dotUnit * 1.8f, tailTint, 1f)
        }

        13 -> { // Black Hole Accretion Singularity
            val orange = Color(0xFFFB923C)
            val gold = Color(0xFFFEF08A)
            val coreR = minDim * 0.14f
            val ringN = if (isThumbnail) 28 else 60
            for (i in 0 until ringN) {
                val a = (i.toDouble() / ringN) * 2.0 * PI
                dot(cx + (cos(a) * coreR * 1.15f).toFloat(), cy + (sin(a) * coreR * 1.15f).toFloat(), dotUnit * 0.9f, gold, 0.95f)
                dot(cx + (cos(a) * coreR * 1.42f).toFloat(), cy + (sin(a) * coreR * 1.42f).toFloat(), dotUnit * 0.65f, orange, 0.65f)
            }
            val diskBands = if (isThumbnail) 4 else 8
            val diskPts = if (isThumbnail) 36 else 80
            for (b in 0 until diskBands) {
                val rx = coreR * (1.8f + b * 0.26f)
                val ry = rx * 0.24f
                for (i in 0 until diskPts) {
                    val a = (i.toDouble() / diskPts) * 2.0 * PI
                    val px = cx + (cos(a) * rx).toFloat()
                    val py = cy + (sin(a) * ry).toFloat()
                    if (sin(a) < 0 && hypot((px - cx).toDouble(), (py - cy).toDouble()) < coreR * 1.1) continue
                    dot(px, py, dotUnit * 0.75f, if (b < 3) gold else orange, 0.9f - b * 0.08f)
                }
            }
        }

        // ==================== PAINTINGS (14 - 19) ====================
        14 -> { // Starry Night Swirls (Van Gogh)
            val cobalt = Color(0xFF60A5FA)
            val starGold = Color(0xFFFACC15)
            val cypressCol = Color(0xFF34D399)
            val streams = if (isThumbnail) 4 else 7
            val steps = if (isThumbnail) 22 else 52
            for (s in 0 until streams) {
                val baseY = h * (0.14f + s * 0.085f)
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val sx = t * w
                    val sy = baseY + sin(t * PI * 3.2 + s * 0.9).toFloat() * minDim * 0.065f
                    dot(sx, sy, dotUnit * 0.85f, cobalt, 0.82f)
                }
            }
            val halos = listOf(
                Triple(w * 0.78f, h * 0.22f, minDim * 0.09f),
                Triple(w * 0.44f, h * 0.28f, minDim * 0.07f),
                Triple(w * 0.58f, h * 0.16f, minDim * 0.055f)
            )
            for ((hx, hy, hr) in halos) {
                dot(hx, hy, dotUnit * 1.3f, starGold, 1f)
                for (ring in 1..2) {
                    val count = 8 * ring
                    for (k in 0 until count) {
                        val a = (k.toDouble() / count) * 2.0 * PI
                        dot(hx + (cos(a) * hr * ring * 0.65f).toFloat(), hy + (sin(a) * hr * ring * 0.65f).toFloat(), dotUnit * 0.72f, starGold, 0.75f)
                    }
                }
            }
            val cyDots = if (isThumbnail) 16 else 42
            for (i in 0 until cyDots) {
                val t = i.toFloat() / cyDots
                val cyY = h * (0.94f - t * 0.68f)
                val width = (1f - t) * minDim * 0.08f
                val sway = sin(t * 7f) * minDim * 0.025f
                dot(w * 0.16f + sway - width * 0.5f, cyY, dotUnit * 0.9f, cypressCol, 0.85f)
                dot(w * 0.16f + sway + width * 0.5f, cyY, dotUnit * 0.9f, cypressCol, 0.85f)
            }
        }

        15 -> { // The Great Wave (Hokusai)
            val prussian = Color(0xFF3B82F6)
            val foam = Color(0xFFF4F4F5)
            val fujiX = w * 0.68f
            val fujiBaseY = h * 0.76f
            val fujiH = h * 0.22f
            val fujiSteps = if (isThumbnail) 6 else 12
            for (s in 0..fujiSteps) {
                val t = s.toFloat() / fujiSteps
                val col = if (s < 3) foam else prussian
                dot(fujiX - t * minDim * 0.18f, fujiBaseY - (1f - t) * fujiH, dotUnit * 0.8f, col, 0.85f)
                dot(fujiX + t * minDim * 0.18f, fujiBaseY - (1f - t) * fujiH, dotUnit * 0.8f, col, 0.85f)
            }
            val ribs = if (isThumbnail) 4 else 7
            val steps = if (isThumbnail) 22 else 48
            for (r in 0 until ribs) {
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val angle = PI * 1.15 - t * PI * 1.08
                    val rad = minDim * (0.28f + r * 0.035f) * (1f - t * 0.38f)
                    val wx = w * 0.44f + (cos(angle) * rad * 1.25).toFloat()
                    val wy = h * 0.66f - (sin(angle) * rad * 1.15).toFloat()
                    val isFoam = t > 0.78f
                    dot(wx, wy, dotUnit * (if (isFoam) 1.0f else 0.82f), if (isFoam) foam else prussian, 0.9f)
                }
            }
            val spray = if (isThumbnail) 10 else 28
            for (i in 0 until spray) {
                dot(w * (0.48f + 0.26f * deterministicHash(i * 11 + 2)), h * (0.26f + 0.22f * deterministicHash(i * 23 + 7)), dotUnit * 0.85f, foam, 0.92f)
            }
        }

        16 -> { // Water Lilies Pond (Monet)
            val waterBlue = Color(0xFF60A5FA)
            val padGreen = Color(0xFF4ADE80)
            val lilyPink = Color(0xFFF472B6)
            val rows = if (isThumbnail) 8 else 20
            val cols = if (isThumbnail) 8 else 22
            for (r in 1..rows) {
                val y = (h * r) / (rows + 1f)
                for (c in 1..cols) {
                    val x = (w * c) / (cols + 1f) + (r % 2) * 4f
                    if (deterministicHash(r * 31 + c) > 0.28f) dot(x, y, dotUnit * 0.72f, waterBlue, 0.55f)
                }
            }
            val pads = listOf(
                Triple(w * 0.28f, h * 0.62f, minDim * 0.12f),
                Triple(w * 0.66f, h * 0.44f, minDim * 0.14f),
                Triple(w * 0.48f, h * 0.78f, minDim * 0.10f)
            )
            val pts = if (isThumbnail) 12 else 24
            for ((px, py, pr) in pads) {
                for (i in 0 until pts) {
                    val a = (i.toDouble() / pts) * PI * 1.75 + 0.2
                    dot(px + (cos(a) * pr).toFloat(), py + (sin(a) * pr * 0.55).toFloat(), dotUnit * 0.85f, padGreen, 0.88f)
                }
                for (p in 0 until 5) {
                    val a = (p / 5.0) * 2.0 * PI
                    dot(px + (cos(a) * dotUnit * 2.6).toFloat(), py - dotUnit * 1.2f + (sin(a) * dotUnit * 1.6).toFloat(), dotUnit * 0.9f, lilyPink, 0.95f)
                }
            }
        }

        17 -> { // Seurat Vase Blooms
            val ochre = Color(0xFFFACC15)
            val coral = Color(0xFFFB923C)
            val vaseBlue = Color(0xFF7DD3FC)
            val vaseRows = if (isThumbnail) 7 else 15
            val dotsAcross = if (isThumbnail) 5 else 10
            for (r in 0..vaseRows) {
                val t = r.toFloat() / vaseRows
                val y = h * (0.56f + t * 0.34f)
                val halfW = minDim * (0.08f + sin(t * PI).toFloat() * 0.08f)
                for (k in 0..dotsAcross) {
                    val x = cx - halfW + (k.toFloat() / dotsAcross) * halfW * 2f
                    dot(x, y, dotUnit * 0.8f, vaseBlue, 0.8f)
                }
            }
            val blooms = listOf(
                Triple(cx - minDim * 0.14f, h * 0.38f, ochre),
                Triple(cx + minDim * 0.14f, h * 0.37f, coral),
                Triple(cx, h * 0.28f, ochre),
                Triple(cx - minDim * 0.06f, h * 0.45f, coral),
                Triple(cx + minDim * 0.08f, h * 0.46f, ochre)
            )
            val ringDots = if (isThumbnail) 8 else 14
            for ((bx, by, col) in blooms) {
                for (i in 0 until ringDots) {
                    val a = (i.toDouble() / ringDots) * 2.0 * PI
                    dot(bx + (cos(a) * minDim * 0.055f).toFloat(), by + (sin(a) * minDim * 0.055f).toFloat(), dotUnit * 0.9f, col, 0.95f)
                }
                dot(bx, by, dotUnit * 1.15f, coral, 1f)
            }
        }

        18 -> { // Klimt Gold Spirals
            val goldLeaf = Color(0xFFFACC15)
            val bronze = Color(0xFFF59E0B)
            val spirals = listOf(
                Triple(w * 0.28f, h * 0.30f, minDim * 0.16f),
                Triple(w * 0.70f, h * 0.36f, minDim * 0.18f),
                Triple(w * 0.42f, h * 0.66f, minDim * 0.20f),
                Triple(w * 0.76f, h * 0.74f, minDim * 0.13f)
            )
            val pts = if (isThumbnail) 22 else 48
            for ((sx, sy, sr) in spirals) {
                for (i in 0 until pts) {
                    val t = i.toFloat() / pts
                    val a = t * PI * 4.5
                    val rad = sr * t
                    dot(sx + (cos(a) * rad).toFloat(), sy + (sin(a) * rad).toFloat(), dotUnit * (0.7f + 0.35f * t), if (i % 2 == 0) goldLeaf else bronze, 0.9f)
                }
            }
            val blocks = if (isThumbnail) 6 else 16
            for (i in 0 until blocks) {
                val bx = w * (0.12f + 0.76f * deterministicHash(i * 11 + 9))
                val by = h * (0.14f + 0.74f * deterministicHash(i * 29 + 3))
                dot(bx, by, dotUnit * 1.1f, goldLeaf, 0.75f)
                dot(bx + dotUnit * 3f, by, dotUnit * 1.1f, bronze, 0.75f)
            }
        }

        19 -> { // Mondrian Dot Grid
            val gridWhite = Color(0xFFE4E4E7)
            val red = Color(0xFFF87171)
            val blue = Color(0xFF60A5FA)
            val yellow = Color(0xFFFACC15)
            for (vx in listOf(0.28f, 0.66f)) {
                dashedSegment(w * vx, 0f, w * vx, h, gridWhite, 0.85f, if (isThumbnail) 1f else 1.4f)
            }
            for (hy in listOf(0.32f, 0.68f)) {
                dashedSegment(0f, h * hy, w, h * hy, gridWhite, 0.85f, if (isThumbnail) 1f else 1.4f)
            }
            fun fillBlock(x1: Float, y1: Float, x2: Float, y2: Float, col: Color) {
                val n = if (isThumbnail) 4 else 9
                for (r in 1..n) {
                    for (c in 1..n) {
                        val px = w * (x1 + ((x2 - x1) * c) / (n + 1f))
                        val py = h * (y1 + ((y2 - y1) * r) / (n + 1f))
                        dot(px, py, dotUnit * 0.82f, col, 0.88f)
                    }
                }
            }
            fillBlock(0.04f, 0.04f, 0.25f, 0.29f, red)
            fillBlock(0.69f, 0.35f, 0.96f, 0.65f, yellow)
            fillBlock(0.31f, 0.71f, 0.63f, 0.96f, blue)
        }
    }
}
