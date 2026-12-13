package com.clarity.wellbeing.ui.launcher

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.GlobalUserRecord
import com.clarity.wellbeing.data.local.SolidPalette
import com.clarity.wellbeing.data.local.WallpaperMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.*

@StringRes
fun WallpaperMode.titleRes(): Int = when (this) {
    WallpaperMode.GLOBAL_FOCUS_EARTH -> R.string.wall_global_focus_earth
    WallpaperMode.EARTH -> R.string.wall_earth
    WallpaperMode.SOLID -> R.string.wall_solid
    WallpaperMode.SOLAR -> R.string.wall_solar
    WallpaperMode.NEPTUNE -> R.string.wall_neptune
    WallpaperMode.ECLIPSE -> R.string.wall_eclipse
    WallpaperMode.EARTH_MOON -> R.string.wall_earth_moon
    WallpaperMode.EUROPA -> R.string.wall_europa
    WallpaperMode.TITAN -> R.string.wall_titan
    WallpaperMode.PLUTO_CHARON -> R.string.wall_pluto_charon
    WallpaperMode.ISS_HORIZON -> R.string.wall_iss_horizon
    WallpaperMode.INNER_ORRERY -> R.string.wall_inner_orrery
    WallpaperMode.BINARY_SUNSET -> R.string.wall_binary_sunset
    WallpaperMode.NEBULA -> R.string.wall_nebula
    WallpaperMode.WIREFRAME_GLOBE -> R.string.wall_wireframe
}

@StringRes
fun WallpaperMode.descRes(): Int = when (this) {
    WallpaperMode.GLOBAL_FOCUS_EARTH -> R.string.wall_desc_global_focus_earth
    WallpaperMode.EARTH -> R.string.wall_desc_earth
    WallpaperMode.SOLID -> R.string.wall_desc_solid
    WallpaperMode.SOLAR -> R.string.wall_desc_solar
    WallpaperMode.NEPTUNE -> R.string.wall_desc_neptune
    WallpaperMode.ECLIPSE -> R.string.wall_desc_eclipse
    WallpaperMode.EARTH_MOON -> R.string.wall_desc_earth_moon
    WallpaperMode.EUROPA -> R.string.wall_desc_europa
    WallpaperMode.TITAN -> R.string.wall_desc_titan
    WallpaperMode.PLUTO_CHARON -> R.string.wall_desc_pluto_charon
    WallpaperMode.ISS_HORIZON -> R.string.wall_desc_iss_horizon
    WallpaperMode.INNER_ORRERY -> R.string.wall_desc_inner_orrery
    WallpaperMode.BINARY_SUNSET -> R.string.wall_desc_binary_sunset
    WallpaperMode.NEBULA -> R.string.wall_desc_nebula
    WallpaperMode.WIREFRAME_GLOBE -> R.string.wall_desc_wireframe
}

fun WallpaperMode.swatchColor(): Color = when (this) {
    WallpaperMode.GLOBAL_FOCUS_EARTH -> Color(0xFFF59E0B)
    WallpaperMode.EARTH -> Color(0xFF38BDF8)
    WallpaperMode.SOLID -> Color(0xFF71717A)
    WallpaperMode.SOLAR -> Color(0xFFFACC15)
    WallpaperMode.NEPTUNE -> Color(0xFF2563EB)
    WallpaperMode.ECLIPSE -> Color(0xFFE4E4E7)
    WallpaperMode.EARTH_MOON -> Color(0xFF60A5FA)
    WallpaperMode.EUROPA -> Color(0xFFBAE6FD)
    WallpaperMode.TITAN -> Color(0xFFF59E0B)
    WallpaperMode.PLUTO_CHARON -> Color(0xFFD6B89C)
    WallpaperMode.ISS_HORIZON -> Color(0xFF34D399)
    WallpaperMode.INNER_ORRERY -> Color(0xFFFBBF24)
    WallpaperMode.BINARY_SUNSET -> Color(0xFFFB7185)
    WallpaperMode.NEBULA -> Color(0xFF818CF8)
    WallpaperMode.WIREFRAME_GLOBE -> Color(0xFFF4F4F5)
}

private data class PlanetOrbitalElements(
    val name: String,
    val orbitFraction: Float,
    val meanLongitudeDegJ2000: Double,
    val dailyMotionDeg: Double,
    val radiusDp: Float,
    val color: Color,
    val hasRing: Boolean = false
)

// J2000.0 epoch (2000-01-01T12:00:00Z) in Unix epoch milliseconds
private const val J2000_EPOCH_MS = 946_728_000_000.0
private const val MS_PER_DAY = 86_400_000.0

private val SOLAR_PLANETS = listOf(
    PlanetOrbitalElements("Mercury", 0.14f, 252.25, 4.09233445, 2.5f, Color(0xFFA1A1AA)),
    PlanetOrbitalElements("Venus",   0.22f, 181.98, 1.60213034, 4.0f, Color(0xFFFDE68A)),
    PlanetOrbitalElements("Earth",   0.31f, 100.46, 0.98560767, 4.4f, Color(0xFF38BDF8)),
    PlanetOrbitalElements("Mars",    0.40f, 355.45, 0.52402068, 3.2f, Color(0xFFF87171)),
    PlanetOrbitalElements("Jupiter", 0.54f,  34.40, 0.08308529, 7.2f, Color(0xFFFDBA74)),
    PlanetOrbitalElements("Saturn",  0.68f,  49.94, 0.03344414, 6.2f, Color(0xFFE7D3A3), hasRing = true),
    PlanetOrbitalElements("Uranus",  0.82f, 313.23, 0.01172834, 4.5f, Color(0xFF67E8F9)),
    PlanetOrbitalElements("Neptune", 0.95f, 304.88, 0.00598103, 4.4f, Color(0xFF60A5FA))
)

private val INNER_ORRERY_PLANETS = listOf(
    PlanetOrbitalElements("Mercury", 0.24f, 252.25, 4.09233445, 3.8f, Color(0xFFD4D4D8)),
    PlanetOrbitalElements("Venus",   0.44f, 181.98, 1.60213034, 5.4f, Color(0xFFFDE68A)),
    PlanetOrbitalElements("Earth",   0.66f, 100.46, 0.98560767, 5.8f, Color(0xFF38BDF8)),
    PlanetOrbitalElements("Mars",    0.88f, 355.45, 0.52402068, 4.5f, Color(0xFFF87171))
)

// Simplified real geographic continent polygons [lat, lon]
private val CONTINENT_POLYGONS: List<List<Pair<Double, Double>>> = listOf(
    listOf( // North America
        70.0 to -165.0, 71.0 to -155.0, 69.0 to -135.0, 70.0 to -95.0, 63.0 to -78.0, 58.0 to -64.0,
        52.0 to -56.0, 45.0 to -67.0, 41.0 to -70.0, 35.0 to -76.0, 25.0 to -80.0, 30.0 to -85.0,
        29.0 to -95.0, 21.0 to -97.0, 21.0 to -87.0, 15.0 to -84.0, 9.0 to -79.0, 14.0 to -92.0,
        19.0 to -104.0, 24.0 to -107.0, 32.0 to -117.0, 38.0 to -123.0, 48.0 to -125.0, 58.0 to -137.0,
        61.0 to -150.0, 55.0 to -162.0, 63.0 to -166.0
    ),
    listOf( // Greenland
        83.0 to -35.0, 81.0 to -18.0, 74.0 to -20.0, 68.0 to -30.0, 60.0 to -44.0,
        66.0 to -53.0, 75.0 to -58.0, 79.0 to -68.0, 82.0 to -52.0
    ),
    listOf( // South America
        11.0 to -75.0, 10.0 to -62.0, 5.0 to -52.0, 0.0 to -50.0, -6.0 to -35.0, -13.0 to -38.0,
        -23.0 to -43.0, -34.0 to -53.0, -42.0 to -65.0, -54.0 to -68.0, -53.0 to -74.0,
        -43.0 to -74.0, -30.0 to -72.0, -18.0 to -71.0, -6.0 to -81.0, 2.0 to -79.0, 8.0 to -77.0
    ),
    listOf( // Africa
        36.0 to -6.0, 37.0 to 10.0, 32.0 to 15.0, 31.0 to 32.0, 22.0 to 37.0, 12.0 to 44.0,
        11.0 to 51.0, 2.0 to 45.0, -5.0 to 39.0, -15.0 to 40.0, -25.0 to 35.0, -34.0 to 26.0,
        -34.0 to 18.0, -22.0 to 14.0, -12.0 to 13.0, -2.0 to 9.0, 4.0 to 9.0, 5.0 to -4.0,
        10.0 to -15.0, 16.0 to -16.0, 24.0 to -16.0, 32.0 to -9.0
    ),
    listOf(-12.0 to 49.0, -16.0 to 50.0, -25.0 to 47.0, -25.0 to 44.0, -16.0 to 45.0), // Madagascar
    listOf( // Europe
        36.0 to -9.0, 43.0 to -9.0, 44.0 to -2.0, 48.0 to -4.0, 51.0 to 2.0, 54.0 to 8.0,
        58.0 to 10.0, 60.0 to 5.0, 65.0 to 11.0, 71.0 to 26.0, 69.0 to 32.0, 66.0 to 40.0,
        68.0 to 60.0, 55.0 to 60.0, 47.0 to 40.0, 45.0 to 35.0, 42.0 to 29.0, 40.0 to 26.0,
        38.0 to 22.0, 41.0 to 19.0, 45.0 to 14.0, 40.0 to 18.0, 38.0 to 15.0, 44.0 to 9.0,
        42.0 to 3.0, 38.0 to 0.0
    ),
    listOf(58.0 to -5.0, 57.0 to -2.0, 51.0 to 1.0, 50.0 to -5.0, 54.0 to -5.0), // UK
    listOf( // Asia
        42.0 to 29.0, 41.0 to 41.0, 36.0 to 36.0, 31.0 to 34.0, 27.0 to 35.0, 13.0 to 43.0,
        15.0 to 52.0, 22.0 to 60.0, 26.0 to 56.0, 25.0 to 62.0, 24.0 to 68.0, 20.0 to 73.0,
        8.0 to 77.0, 15.0 to 80.0, 22.0 to 89.0, 18.0 to 95.0, 10.0 to 98.0, 2.0 to 103.0,
        7.0 to 103.0, 12.0 to 109.0, 21.0 to 107.0, 23.0 to 116.0, 31.0 to 122.0, 35.0 to 120.0,
        39.0 to 122.0, 35.0 to 129.0, 41.0 to 131.0, 48.0 to 140.0, 54.0 to 141.0, 60.0 to 155.0,
        65.0 to 175.0, 66.0 to 179.0, 70.0 to 175.0, 72.0 to 135.0, 76.0 to 105.0, 73.0 to 75.0,
        69.0 to 60.0, 55.0 to 60.0, 47.0 to 40.0
    ),
    listOf(31.0 to 131.0, 34.0 to 136.0, 38.0 to 141.0, 44.0 to 145.0, 43.0 to 140.0, 36.0 to 136.0, 33.0 to 130.0), // Japan
    listOf(-6.0 to 106.0, -8.0 to 115.0, -7.0 to 108.0, -1.0 to 104.0, 4.0 to 117.0, -3.0 to 117.0, -3.0 to 111.0), // Indonesia
    listOf(-1.0 to 132.0, -5.0 to 140.0, -9.0 to 147.0, -6.0 to 147.0, -2.0 to 139.0), // New Guinea
    listOf( // Australia
        -12.0 to 131.0, -12.0 to 137.0, -15.0 to 136.0, -12.0 to 142.0, -18.0 to 146.0,
        -26.0 to 153.0, -34.0 to 151.0, -38.0 to 147.0, -38.0 to 140.0, -34.0 to 135.0,
        -32.0 to 128.0, -35.0 to 117.0, -32.0 to 115.0, -22.0 to 114.0, -16.0 to 123.0
    ),
    listOf(-35.0 to 173.0, -38.0 to 178.0, -46.0 to 168.0, -42.0 to 171.0), // New Zealand
    listOf( // Antarctica
        -65.0 to -179.0, -67.0 to -120.0, -72.0 to -60.0, -65.0 to -58.0, -71.0 to -10.0,
        -68.0 to 40.0, -66.0 to 100.0, -70.0 to 150.0, -75.0 to 179.0, -89.0 to 179.0, -89.0 to -179.0
    )
)

private val CITY_HUBS = listOf(
    Triple(40.7, -74.0, 1.0), Triple(34.0, -118.2, 0.9), Triple(19.4, -99.1, 0.9),
    Triple(-23.5, -46.6, 0.95), Triple(51.5, -0.1, 1.0), Triple(48.8, 2.3, 1.0),
    Triple(52.5, 13.4, 0.9), Triple(55.7, 37.6, 0.95), Triple(30.0, 31.2, 0.95),
    Triple(6.5, 3.4, 0.8), Triple(25.2, 55.3, 0.85), Triple(28.6, 77.2, 1.0),
    Triple(19.0, 72.8, 1.0), Triple(12.9, 77.6, 0.85), Triple(31.2, 121.4, 1.0),
    Triple(39.9, 116.4, 1.0), Triple(35.6, 139.7, 1.0), Triple(37.5, 127.0, 0.95),
    Triple(1.3, 103.8, 0.85), Triple(-6.2, 106.8, 0.9), Triple(-33.8, 151.2, 0.8)
)

private fun sphereNoise(latRad: Double, lonRad: Double): Double {
    val n1 = sin(latRad * 7.0 + cos(lonRad * 5.0) * 1.4) * cos(lonRad * 6.0)
    val n2 = sin(latRad * 15.0 - lonRad * 11.0) * 0.5
    val n3 = cos(latRad * 29.0 + lonRad * 23.0) * 0.25
    return (n1 + n2 + n3) * 0.5 + 0.5
}

private object EarthTextureCache {
    const val W = 360
    const val H = 180
    val dayR = IntArray(W * H)
    val dayG = IntArray(W * H)
    val dayB = IntArray(W * H)
    val isLand = BooleanArray(W * H)
    val cityLight = IntArray(W * H)
    val clouds = IntArray(W * H)
    @Volatile var initialized = false

    fun ensureInitialized() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            for (y in 0 until H) {
                val lat = 90.0 - ((y + 0.5) / H) * 180.0
                val absLat = abs(lat)
                for (x in 0 until W) {
                    val lon = ((x + 0.5) / W) * 360.0 - 180.0
                    val idx = y * W + x
                    val land = isPointOnLand(lat, lon)
                    val n = pseudoNoise(lat, lon)

                    if (land) {
                        isLand[idx] = true
                        when {
                            absLat > 67.0 || (lat > 62.0 && lon < -20.0 && lon > -65.0) -> {
                                dayR[idx] = 225; dayG[idx] = 234; dayB[idx] = 242
                            }
                            absLat in 15.0..34.0 &&
                                (lon in -18.0..62.0 || (lon in 115.0..145.0 && lat < 0.0) || (lon in -120.0..-100.0 && lat > 0.0)) -> {
                                val shade = (n * 28).toInt()
                                dayR[idx] = (168 + shade).coerceAtMost(255)
                                dayG[idx] = (140 + shade).coerceAtMost(255)
                                dayB[idx] = (98 + shade).coerceAtMost(255)
                            }
                            absLat < 16.0 -> {
                                val shade = (n * 22).toInt()
                                dayR[idx] = 34 + shade
                                dayG[idx] = 78 + shade
                                dayB[idx] = 42 + (shade / 2)
                            }
                            else -> {
                                val shade = (n * 28).toInt()
                                dayR[idx] = 56 + shade
                                dayG[idx] = 88 + shade
                                dayB[idx] = 52 + (shade * 3 / 5)
                            }
                        }
                    } else {
                        val shelf = n * 16.0
                        val polarIce = if (absLat > 78.0) ((absLat - 78.0) / 10.0).coerceAtMost(1.0) else 0.0
                        dayR[idx] = (8.0 + shelf * 0.5 + polarIce * 195.0).toInt()
                        dayG[idx] = (36.0 + shelf + polarIce * 185.0).toInt()
                        dayB[idx] = (82.0 + shelf * 1.4 + polarIce * 155.0).toInt()
                    }

                    val cloudVal = pseudoNoise(lat * 1.6 + 12.0, lon * 1.4 - 24.0)
                    clouds[idx] = if (cloudVal > 0.62) ((cloudVal - 0.62) * 520.0).toInt().coerceAtMost(255) else 0
                }
            }

            CITY_HUBS.forEach { (clat, clon, weight) ->
                for (dy in -4..4) {
                    for (dx in -5..5) {
                        val lat = clat + dy
                        if (lat < -89.0 || lat > 89.0) continue
                        val wrapLon = ((((clon + dx + 180.0) % 360.0) + 360.0) % 360.0) - 180.0
                        val x = (((wrapLon + 180.0) / 360.0) * W).toInt().coerceIn(0, W - 1)
                        val y = (((90.0 - lat) / 180.0) * H).toInt().coerceIn(0, H - 1)
                        val idx = y * W + x
                        if (isLand[idx]) {
                            val dist2 = (dx * dx + dy * dy).toDouble()
                            val intensity = (1.0 - dist2 / 18.0).coerceAtLeast(0.0) * weight
                            cityLight[idx] = max(cityLight[idx], (intensity * 255).toInt())
                        }
                    }
                }
            }
            initialized = true
        }
    }

    private fun isPointOnLand(lat: Double, lon: Double): Boolean {
        for (poly in CONTINENT_POLYGONS) {
            var inside = false
            var j = poly.lastIndex
            for (i in poly.indices) {
                val (yi, xi) = poly[i]
                val (yj, xj) = poly[j]
                val intersect = (yi > lat) != (yj > lat) &&
                    lon < ((xj - xi) * (lat - yi)) / (yj - yi + 1e-9) + xi
                if (intersect) inside = !inside
                j = i
            }
            if (inside) return true
        }
        return false
    }

    private fun pseudoNoise(lat: Double, lon: Double): Double {
        return sphereNoise(Math.toRadians(lat), Math.toRadians(lon))
    }
}

private fun computeSunDirectionVector(instant: Instant): Triple<Double, Double, Double> {
    val utcNow = ZonedDateTime.ofInstant(instant, ZoneOffset.UTC)
    val dayOfYearN = utcNow.dayOfYear.toDouble()
    val utcDecimalHours = utcNow.hour + utcNow.minute / 60.0 + utcNow.second / 3600.0
    val subsolarLonDeg = -15.0 * (utcDecimalHours - 12.0)
    val declinationDeg = 23.44 * sin(Math.toRadians((360.0 / 365.0) * (284.0 + dayOfYearN)))
    val sunLonRad = Math.toRadians(subsolarLonDeg)
    val declRad = Math.toRadians(declinationDeg)
    val cosDecl = cos(declRad)
    return Triple(
        cosDecl * sin(sunLonRad),
        sin(declRad),
        cosDecl * cos(sunLonRad)
    )
}

private fun renderRealisticEarthBitmap(
    instant: Instant,
    startMs: Long,
    sizePx: Int = 220,
    tiltAngle: Double = 0.26
): ImageBitmap {
    EarthTextureCache.ensureInitialized()
    val G = sizePx
    val halfG = G / 2.0
    val R = halfG - 10.0
    val pixels = IntArray(G * G)

    val (lx, ly, lz) = computeSunDirectionVector(instant)
    val elapsedSec = (instant.toEpochMilli() - startMs) / 1000.0
    val localOffsetHours = ZoneId.systemDefault().rules.getOffset(instant).totalSeconds / 3600.0
    val viewLonRad = Math.toRadians(localOffsetHours * 15.0) + elapsedSec * 0.045
    val viewLatRad = 0.22
    val cosVLat = cos(viewLatRad)
    val sinVLat = sin(viewLatRad)
    val cosVLon = cos(viewLonRad)
    val sinVLon = sin(viewLonRad)
    val cloudShift = (elapsedSec * 1.2).toInt() % EarthTextureCache.W

    val cosTilt = cos(tiltAngle)
    val sinTilt = sin(tiltAngle)

    for (py in 0 until G) {
        val sy = -(py - halfG) / R
        for (px in 0 until G) {
            val sx = (px - halfG) / R
            val outIdx = py * G + px
            val r2 = sx * sx + sy * sy

            if (r2 > 1.0) {
                val dist = sqrt(r2)
                if (dist < 1.08) {
                    val halo = ((1.0 - (dist - 1.0) / 0.08).pow(2) * 115.0).toInt().coerceIn(0, 255)
                    pixels[outIdx] = (halo shl 24) or (56 shl 16) or (148 shl 8) or 248
                }
                continue
            }

            val sz = sqrt(1.0 - r2)
            val tx = sx * cosTilt - sy * sinTilt
            val ty = sx * sinTilt + sy * cosTilt
            val tz = sz

            val ry = ty * cosVLat + tz * sinVLat
            val rz = -ty * sinVLat + tz * cosVLat
            val rx = tx

            val nx = rx * cosVLon + rz * sinVLon
            val ny = ry
            val nz = -rx * sinVLon + rz * cosVLon

            val lat = asin(ny.coerceIn(-1.0, 1.0))
            val lon = atan2(nx, nz)

            val u = (((lon / PI + 1.0) * 0.5) * EarthTextureCache.W).toInt().coerceIn(0, EarthTextureCache.W - 1)
            val v = ((0.5 - lat / PI) * EarthTextureCache.H).toInt().coerceIn(0, EarthTextureCache.H - 1)
            val tIdx = v * EarthTextureCache.W + u
            val cIdx = v * EarthTextureCache.W + ((u + cloudShift) % EarthTextureCache.W)

            val ndotl = nx * lx + ny * ly + nz * lz
            val dayFactor = ((ndotl + 0.08) / 0.16).coerceIn(0.0, 1.0)
            val twilight = (1.0 - abs(ndotl) / 0.09).coerceAtLeast(0.0)

            val baseR = EarthTextureCache.dayR[tIdx]
            val baseG = EarthTextureCache.dayG[tIdx]
            val baseB = EarthTextureCache.dayB[tIdx]
            val cloudA = (EarthTextureCache.clouds[cIdx] / 255.0) * 0.42

            var spec = 0.0
            if (!EarthTextureCache.isLand[tIdx] && ndotl > 0.0) {
                val vdotl = (ndotl * 0.7 + sz * 0.3).coerceAtLeast(0.0)
                spec = vdotl.pow(18.0) * 55.0 * dayFactor
            }

            val lambert = 0.22 + 0.92 * ndotl.coerceAtLeast(0.0)
            val litR = (baseR * (1.0 - cloudA) + 245.0 * cloudA) * lambert + spec + twilight * 28.0
            val litG = (baseG * (1.0 - cloudA) + 248.0 * cloudA) * lambert + spec + twilight * 12.0
            val litB = (baseB * (1.0 - cloudA) + 255.0 * cloudA) * lambert + spec * 1.1

            val city = EarthTextureCache.cityLight[tIdx] / 255.0
            val nightFade = 1.0 - dayFactor
            val nightR = baseR * 0.07 + city * 255.0 * nightFade
            val nightG = baseG * 0.09 + city * 195.0 * nightFade
            val nightB = baseB * 0.15 + city * 95.0 * nightFade

            val limb = (1.0 - sz).pow(3.2) * (0.15 + 0.85 * dayFactor)
            val r = (litR * dayFactor + nightR * (1.0 - dayFactor) + limb * 60.0).toInt().coerceIn(0, 255)
            val g = (litG * dayFactor + nightG * (1.0 - dayFactor) + limb * 145.0).toInt().coerceIn(0, 255)
            val b = (litB * dayFactor + nightB * (1.0 - dayFactor) + limb * 245.0).toInt().coerceIn(0, 255)

            pixels[outIdx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, G, 0, 0, G, G)
    return bmp.asImageBitmap()
}

private fun renderNeptuneBitmap(elapsedSec: Double): ImageBitmap {
    val G = 220
    val halfG = G / 2.0
    val R = halfG - 10.0
    val pixels = IntArray(G * G)

    val rot = elapsedSec * 0.12
    val cloudRot = elapsedSec * 0.21
    val cosTilt = cos(0.42)
    val sinTilt = sin(0.42)

    val lx = -0.68
    val ly = 0.28
    val lz = 0.68

    for (py in 0 until G) {
        val sy = -(py - halfG) / R
        for (px in 0 until G) {
            val sx = (px - halfG) / R
            val idx = py * G + px
            val r2 = sx * sx + sy * sy

            if (r2 > 1.0) {
                val dist = sqrt(r2)
                if (dist < 1.10) {
                    val halo = ((1.0 - (dist - 1.0) / 0.10).pow(2) * 130.0).toInt().coerceIn(0, 255)
                    pixels[idx] = (halo shl 24) or (37 shl 16) or (99 shl 8) or 235
                }
                continue
            }

            val sz = sqrt(1.0 - r2)
            val tx = sx * cosTilt - sy * sinTilt
            val ty = sx * sinTilt + sy * cosTilt
            val lat = asin(ty.coerceIn(-1.0, 1.0))
            val rawLon = atan2(tx, sz)
            val lon = rawLon + rot

            val band = sin(lat * 16.0) * 0.5 + cos(lat * 7.0 + sin(lon * 2.0) * 0.25) * 0.5
            // Great Dark Spot in southern hemisphere
            val dLat = (lat + 0.36) * 3.4
            val dLon = (((((lon - 0.8) + PI) % (2.0 * PI)) + 2.0 * PI) % (2.0 * PI) - PI) * 1.9
            val spotDist = dLat * dLat + dLon * dLon
            val darkSpot = if (spotDist < 0.45) (1.0 - spotDist / 0.45) * 0.42 else 0.0

            // High-altitude white methane cloud streaks
            val streakWave = sin(lat * 26.0 + cos(lon + cloudRot) * 1.8) *
                cos((lon + cloudRot) * 3.0 + lat * 9.0)
            val methaneStreak = if (streakWave > 0.68) ((streakWave - 0.68) / 0.32).pow(1.4) else 0.0

            val baseR = 16.0 + band * 12.0 - darkSpot * 10.0 + methaneStreak * 215.0
            val baseG = 66.0 + band * 24.0 - darkSpot * 32.0 + methaneStreak * 180.0
            val baseB = 184.0 + band * 34.0 - darkSpot * 58.0 + methaneStreak * 70.0

            val ndotl = sx * lx + sy * ly + sz * lz
            val light = 0.08 + 0.96 * ((ndotl + 0.12) / 1.12).coerceIn(0.0, 1.0).pow(0.85)
            val limb = (1.0 - sz).pow(2.6) * (0.2 + 0.8 * light)

            val r = (baseR * light + limb * 64.0).toInt().coerceIn(0, 255)
            val g = (baseG * light + limb * 155.0).toInt().coerceIn(0, 255)
            val b = (baseB * light + limb * 255.0).toInt().coerceIn(0, 255)
            pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, G, 0, 0, G, G)
    return bmp.asImageBitmap()
}

private fun renderMoonBitmap(lx: Double, ly: Double, lz: Double, elapsedSec: Double): ImageBitmap {
    val G = 96
    val halfG = G / 2.0
    val R = halfG - 3.0
    val pixels = IntArray(G * G)
    val rot = elapsedSec * 0.04

    for (py in 0 until G) {
        val sy = -(py - halfG) / R
        for (px in 0 until G) {
            val sx = (px - halfG) / R
            val idx = py * G + px
            val r2 = sx * sx + sy * sy
            if (r2 > 1.0) continue
            val sz = sqrt(1.0 - r2)
            val lat = asin(sy.coerceIn(-1.0, 1.0))
            val lon = atan2(sx, sz) + rot
            val n = sphereNoise(lat * 1.8, lon * 1.8)
            val craters = abs(sin(lat * 22.0 + lon * 14.0)) * 18.0
            val albedo = (142.0 + n * 58.0 - craters).coerceIn(75.0, 215.0)
            val ndotl = sx * lx + sy * ly + sz * lz
            val lit = 0.06 + 0.98 * ((ndotl + 0.06) / 1.06).coerceIn(0.0, 1.0)
            val v = (albedo * lit).toInt().coerceIn(0, 255)
            pixels[idx] = (0xFF shl 24) or (v shl 16) or (v shl 8) or (v * 1.03).toInt().coerceAtMost(255)
        }
    }
    val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, G, 0, 0, G, G)
    return bmp.asImageBitmap()
}

private fun renderEuropaBitmap(elapsedSec: Double): ImageBitmap {
    val G = 216
    val halfG = G / 2.0
    val R = halfG - 10.0
    val pixels = IntArray(G * G)
    val rot = elapsedSec * 0.075
    val lx = 0.62
    val ly = 0.25
    val lz = 0.74

    for (py in 0 until G) {
        val sy = -(py - halfG) / R
        for (px in 0 until G) {
            val sx = (px - halfG) / R
            val idx = py * G + px
            val r2 = sx * sx + sy * sy
            if (r2 > 1.0) {
                val dist = sqrt(r2)
                if (dist < 1.06) {
                    val halo = ((1.0 - (dist - 1.0) / 0.06).pow(2) * 70.0).toInt().coerceIn(0, 255)
                    pixels[idx] = (halo shl 24) or (186 shl 16) or (230 shl 8) or 253
                }
                continue
            }
            val sz = sqrt(1.0 - r2)
            val lat = asin(sy.coerceIn(-1.0, 1.0))
            val lon = atan2(sx, sz) + rot

            // Tectonic crisscrossing icy lineae ridges
            val l1 = abs(sin(lat * 9.0 + lon * 5.0 + sin(lon * 2.0) * 0.8))
            val l2 = abs(sin(lat * 11.0 - lon * 7.5 + cos(lat * 3.0) * 0.7))
            val l3 = abs(sin(lat * 4.5 + lon * 12.0 - 0.6))
            val crack = max(
                max(if (l1 < 0.09) 1.0 - l1 / 0.09 else 0.0, if (l2 < 0.08) 1.0 - l2 / 0.08 else 0.0),
                if (l3 < 0.07) 1.0 - l3 / 0.07 else 0.0
            )
            val frost = sphereNoise(lat * 2.0, lon * 2.0)
            val iceR = (212.0 + frost * 26.0) * (1.0 - crack * 0.38) + 158.0 * crack * 0.38
            val iceG = (224.0 + frost * 20.0) * (1.0 - crack * 0.56) + 92.0 * crack * 0.56
            val iceB = (228.0 + frost * 18.0) * (1.0 - crack * 0.72) + 64.0 * crack * 0.72

            val ndotl = sx * lx + sy * ly + sz * lz
            val light = 0.07 + 0.96 * ((ndotl + 0.1) / 1.1).coerceIn(0.0, 1.0)
            val r = (iceR * light).toInt().coerceIn(0, 255)
            val g = (iceG * light).toInt().coerceIn(0, 255)
            val b = (iceB * light).toInt().coerceIn(0, 255)
            pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, G, 0, 0, G, G)
    return bmp.asImageBitmap()
}

private fun renderTitanBitmap(elapsedSec: Double): ImageBitmap {
    val G = 224
    val halfG = G / 2.0
    val R = halfG - 16.0
    val pixels = IntArray(G * G)
    val rot = elapsedSec * 0.09
    val lx = -0.60
    val ly = 0.34
    val lz = 0.72

    for (py in 0 until G) {
        val sy = -(py - halfG) / R
        for (px in 0 until G) {
            val sx = (px - halfG) / R
            val idx = py * G + px
            val r2 = sx * sx + sy * sy
            if (r2 > 1.0) {
                val dist = sqrt(r2)
                if (dist < 1.16) {
                    val haze = (1.0 - (dist - 1.0) / 0.16).pow(1.8)
                    val a = (haze * 155.0).toInt().coerceIn(0, 255)
                    pixels[idx] = (a shl 24) or (245 shl 16) or (158 shl 8) or 11
                }
                continue
            }
            val sz = sqrt(1.0 - r2)
            val lat = asin(sy.coerceIn(-1.0, 1.0))
            val lon = atan2(sx, sz) + rot

            val band = sin(lat * 8.0 + sin(lon * 2.0) * 0.18) * 0.5 + 0.5
            val polarHood = if (lat > 0.85) ((lat - 0.85) / 0.72).coerceIn(0.0, 1.0) else 0.0
            val hazeLayer = sphereNoise(lat * 0.9, lon * 0.8)

            val baseR = 218.0 + hazeLayer * 22.0 - polarHood * 35.0
            val baseG = 132.0 + band * 26.0 + hazeLayer * 14.0 - polarHood * 42.0
            val baseB = 34.0 + band * 14.0 + polarHood * 30.0

            val ndotl = sx * lx + sy * ly + sz * lz
            val light = 0.12 + 0.92 * ((ndotl + 0.18) / 1.18).coerceIn(0.0, 1.0)
            val limb = (1.0 - sz).pow(2.0)
            val r = (baseR * light + limb * 95.0).toInt().coerceIn(0, 255)
            val g = (baseG * light + limb * 55.0).toInt().coerceIn(0, 255)
            val b = (baseB * light + limb * 10.0).toInt().coerceIn(0, 255)
            pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, G, 0, 0, G, G)
    return bmp.asImageBitmap()
}

private fun renderPlutoBitmap(elapsedSec: Double): ImageBitmap {
    val G = 200
    val halfG = G / 2.0
    val R = halfG - 8.0
    val pixels = IntArray(G * G)
    val rot = elapsedSec * 0.11
    val lx = -0.58
    val ly = 0.25
    val lz = 0.77

    for (py in 0 until G) {
        val sy = -(py - halfG) / R
        for (px in 0 until G) {
            val sx = (px - halfG) / R
            val idx = py * G + px
            val r2 = sx * sx + sy * sy
            if (r2 > 1.0) continue
            val sz = sqrt(1.0 - r2)
            val lat = asin(sy.coerceIn(-1.0, 1.0))
            val lon = ((((atan2(sx, sz) + rot) + PI) % (2.0 * PI)) + 2.0 * PI) % (2.0 * PI) - PI

            // Heart-shaped Tombaugh Regio centered near (lat=0.12, lon=0.0)
            val hx = lon * 2.5
            val hy = (lat - 0.10) * 2.7
            val absX = abs(hx)
            val heartCurve = (hx * hx + (hy - 0.5 * sqrt(absX)).pow(2))
            val inHeart = heartCurve < 0.42
            val n = sphereNoise(lat * 2.4, lon * 2.4)

            // Equatorial dark tholin Cthulhu Macula belt outside heart
            val tholinBelt = if (!inHeart && lat in -0.45..0.15 && lon in -1.9..-0.3) 0.55 else 0.0

            val colR = if (inHeart) 232.0 + n * 16.0 else 168.0 + n * 35.0 - tholinBelt * 75.0
            val colG = if (inHeart) 224.0 + n * 16.0 else 142.0 + n * 28.0 - tholinBelt * 70.0
            val colB = if (inHeart) 212.0 + n * 14.0 else 124.0 + n * 24.0 - tholinBelt * 65.0

            val ndotl = sx * lx + sy * ly + sz * lz
            val light = 0.08 + 0.94 * ((ndotl + 0.08) / 1.08).coerceIn(0.0, 1.0)
            val r = (colR * light).toInt().coerceIn(0, 255)
            val g = (colG * light).toInt().coerceIn(0, 255)
            val b = (colB * light).toInt().coerceIn(0, 255)
            pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, G, 0, 0, G, G)
    return bmp.asImageBitmap()
}

private fun renderBinarySunsetBitmap(elapsedSec: Double): ImageBitmap {
    val G = 216
    val halfG = G / 2.0
    val R = halfG - 10.0
    val pixels = IntArray(G * G)

    val phase = elapsedSec * 0.25
    // Warm amber sun & cool cyan sun orbiting slowly
    val lwX = cos(phase) * 0.85
    val lwY = 0.26 + sin(phase) * 0.14
    val lwZ = sin(phase) * 0.48
    val lwLen = sqrt(lwX * lwX + lwY * lwY + lwZ * lwZ)
    val lwx = lwX / lwLen; val lwy = lwY / lwLen; val lwz = lwZ / lwLen

    val coolAngle = phase + 2.35
    val lcX = cos(coolAngle) * 0.88
    val lcY = 0.22 - cos(phase) * 0.12
    val lcZ = sin(coolAngle) * 0.44
    val lcLen = sqrt(lcX * lcX + lcY * lcY + lcZ * lcZ)
    val lcx = lcX / lcLen; val lcy = lcY / lcLen; val lcz = lcZ / lcLen

    val planetRot = elapsedSec * 0.06
    for (py in 0 until G) {
        val sy = -(py - halfG) / R
        for (px in 0 until G) {
            val sx = (px - halfG) / R
            val idx = py * G + px
            val r2 = sx * sx + sy * sy
            if (r2 > 1.0) continue

            val sz = sqrt(1.0 - r2)
            val lat = asin(sy.coerceIn(-1.0, 1.0))
            val lon = atan2(sx, sz) + planetRot
            val rock = 0.45 + 0.55 * sphereNoise(lat * 2.5, lon * 2.5)

            val wDot = (sx * lwx + sy * lwy + sz * lwz).coerceAtLeast(0.0)
            val cDot = (sx * lcx + sy * lcy + sz * lcz).coerceAtLeast(0.0)
            val rim = (1.0 - sz).pow(3.0)

            val r = (12.0 + (wDot * 248.0 + cDot * 70.0) * rock + rim * (wDot * 120.0 + cDot * 35.0)).toInt().coerceIn(0, 255)
            val g = (12.0 + (wDot * 128.0 + cDot * 185.0) * rock + rim * (wDot * 60.0 + cDot * 95.0)).toInt().coerceIn(0, 255)
            val b = (18.0 + (wDot * 52.0 + cDot * 245.0) * rock + rim * (cDot * 155.0)).toInt().coerceIn(0, 255)
            pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, G, 0, 0, G, G)
    return bmp.asImageBitmap()
}

@Composable
fun MinimalistWallpaperBackground(
    mode: WallpaperMode,
    solidPalette: SolidPalette,
    globalUserDots: List<GlobalUserRecord> = emptyList(),
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isHomeVisible by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> isHomeVisible = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isHomeVisible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val startMs = remember { System.currentTimeMillis() }
    var tickMs by remember { mutableLongStateOf(startMs) }
    var primaryBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var secondaryBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    // Smooth lifecycle-aware rendering loop; pauses completely when home screen is hidden
    LaunchedEffect(mode, isHomeVisible) {
        if (!isHomeVisible || mode == WallpaperMode.SOLID) return@LaunchedEffect
        while (true) {
            val instant = Instant.now()
            val now = instant.toEpochMilli()
            tickMs = now
            val elapsedSec = (now - startMs) / 1000.0
            when (mode) {
                WallpaperMode.GLOBAL_FOCUS_EARTH -> {
                    primaryBitmap = withContext(Dispatchers.Default) {
                        renderRealisticEarthBitmap(instant, startMs, 240, Math.toRadians(23.44))
                    }
                    secondaryBitmap = null
                    delay(140L)
                }
                WallpaperMode.EARTH -> {
                    primaryBitmap = withContext(Dispatchers.Default) {
                        renderRealisticEarthBitmap(instant, startMs, 240, 0.26)
                    }
                    secondaryBitmap = null
                    delay(140L)
                }
                WallpaperMode.EARTH_MOON -> {
                    val (lx, ly, lz) = computeSunDirectionVector(instant)
                    val pair = withContext(Dispatchers.Default) {
                        renderRealisticEarthBitmap(instant, startMs, 192) to
                            renderMoonBitmap(lx, ly, lz, elapsedSec)
                    }
                    primaryBitmap = pair.first
                    secondaryBitmap = pair.second
                    delay(140L)
                }
                WallpaperMode.NEPTUNE -> {
                    primaryBitmap = withContext(Dispatchers.Default) { renderNeptuneBitmap(elapsedSec) }
                    secondaryBitmap = null
                    delay(120L)
                }
                WallpaperMode.EUROPA -> {
                    primaryBitmap = withContext(Dispatchers.Default) { renderEuropaBitmap(elapsedSec) }
                    secondaryBitmap = null
                    delay(130L)
                }
                WallpaperMode.TITAN -> {
                    primaryBitmap = withContext(Dispatchers.Default) { renderTitanBitmap(elapsedSec) }
                    secondaryBitmap = null
                    delay(130L)
                }
                WallpaperMode.PLUTO_CHARON -> {
                    val pair = withContext(Dispatchers.Default) {
                        renderPlutoBitmap(elapsedSec) to renderMoonBitmap(-0.55, 0.28, 0.78, elapsedSec * 1.4)
                    }
                    primaryBitmap = pair.first
                    secondaryBitmap = pair.second
                    delay(120L)
                }
                WallpaperMode.BINARY_SUNSET -> {
                    primaryBitmap = withContext(Dispatchers.Default) { renderBinarySunsetBitmap(elapsedSec) }
                    secondaryBitmap = null
                    delay(100L)
                }
                WallpaperMode.ECLIPSE,
                WallpaperMode.ISS_HORIZON,
                WallpaperMode.NEBULA,
                WallpaperMode.WIREFRAME_GLOBE -> {
                    primaryBitmap = null
                    secondaryBitmap = null
                    delay(50L)
                }
                WallpaperMode.SOLAR,
                WallpaperMode.INNER_ORRERY -> {
                    primaryBitmap = null
                    secondaryBitmap = null
                    delay(1000L)
                }
                WallpaperMode.SOLID -> Unit
            }
        }
    }

    val elapsedSec = ((tickMs - startMs) / 1000.0).toFloat()

    when (mode) {
        WallpaperMode.SOLID -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(solidPalette.hexColor))
            )
        }

        WallpaperMode.GLOBAL_FOCUS_EARTH,
        WallpaperMode.EARTH,
        WallpaperMode.NEPTUNE,
        WallpaperMode.TITAN -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                drawDeepSpaceStars(size = size, seedOffset = mode.ordinal * 17, elapsedSec = elapsedSec)
                if (mode == WallpaperMode.TITAN) {
                    // Faint distant ringed Saturn silhouette
                    val satCenter = Offset(size.width * 0.80f, size.height * 0.16f)
                    drawCircle(color = Color(0x28FCD34D), radius = 10.dp.toPx(), center = satCenter)
                    rotate(degrees = -22f, pivot = satCenter) {
                        drawOval(
                            color = Color(0x40FDE68A),
                            topLeft = Offset(satCenter.x - 24.dp.toPx(), satCenter.y - 6.dp.toPx()),
                            size = Size(48.dp.toPx(), 12.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
                primaryBitmap?.let { bmp ->
                    val diameter = (size.minDimension * 0.66f).toInt()
                    val left = ((size.width - diameter) * 0.5f).toInt()
                    val top = (size.height * 0.42f - diameter * 0.5f).toInt()
                    drawImage(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(diameter, diameter)
                    )
                    if (mode == WallpaperMode.GLOBAL_FOCUS_EARTH && globalUserDots.isNotEmpty()) {
                        val centerX = left + diameter * 0.5f
                        val centerY = top + diameter * 0.5f
                        val sphereR = diameter * 0.5f * ((240.0 - 20.0) / 240.0).toFloat()
                        val instantNow = Instant.ofEpochMilli(tickMs)
                        val localOffsetHrs = ZoneId.systemDefault().rules.getOffset(instantNow).totalSeconds / 3600.0
                        val viewLonRad = Math.toRadians(localOffsetHrs * 15.0) + elapsedSec * 0.045
                        val viewLatRad = 0.22
                        val tiltAngle = Math.toRadians(23.44)
                        val cosVLon = cos(viewLonRad)
                        val sinVLon = sin(viewLonRad)
                        val cosVLat = cos(viewLatRad)
                        val sinVLat = sin(viewLatRad)
                        val cosTilt = cos(tiltAngle)
                        val sinTilt = sin(tiltAngle)

                        globalUserDots.forEach { user ->
                            val latRad = Math.toRadians(user.lat)
                            val lonRad = Math.toRadians(user.lng)
                            val cosLat = cos(latRad)
                            val nx = cosLat * sin(lonRad)
                            val ny = sin(latRad)
                            val nz = cosLat * cos(lonRad)

                            // Inverse rotation of renderRealisticEarthBitmap
                            val rx = nx * cosVLon - nz * sinVLon
                            val ry = ny
                            val rz = nx * sinVLon + nz * cosVLon

                            val tx = rx
                            val ty = ry * cosVLat - rz * sinVLat
                            val tz = ry * sinVLat + rz * cosVLat

                            if (tz > 0.05) {
                                val sx = tx * cosTilt + ty * sinTilt
                                val sy = -tx * sinTilt + ty * cosTilt
                                val px = centerX + (sx * sphereR).toFloat()
                                val py = centerY - (sy * sphereR).toFloat()
                                drawCircle(
                                    color = Color(0x55FBBF24),
                                    radius = if (user.s >= 7) 5.5.dp.toPx() else 4.dp.toPx(),
                                    center = Offset(px, py)
                                )
                                drawCircle(
                                    color = Color(0xFFFDE68A),
                                    radius = if (user.s >= 7) 2.4.dp.toPx() else 1.8.dp.toPx(),
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }
            }
        }

        WallpaperMode.EUROPA -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                drawDeepSpaceStars(size = size, seedOffset = 41, elapsedSec = elapsedSec)
                // Huge looming dark-lit Jupiter in background
                val jupCenter = Offset(size.width * 0.14f, size.height * 0.24f)
                val jupR = size.minDimension * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x52B45309), Color(0x2678350F), Color(0x00000000)),
                        center = Offset(jupCenter.x + jupR * 0.28f, jupCenter.y + jupR * 0.15f),
                        radius = jupR
                    ),
                    radius = jupR,
                    center = jupCenter
                )
                for (band in -3..3) {
                    val yOff = band * (jupR * 0.14f)
                    drawLine(
                        color = Color(if (band % 2 == 0) 0x22FDBA74 else 0x189A3412),
                        start = Offset(jupCenter.x - jupR * 0.65f, jupCenter.y + yOff),
                        end = Offset(jupCenter.x + jupR * 0.72f, jupCenter.y + yOff + jupR * 0.08f),
                        strokeWidth = (jupR * 0.06f).coerceAtLeast(3f)
                    )
                }

                primaryBitmap?.let { bmp ->
                    val diameter = (size.minDimension * 0.58f).toInt()
                    val left = ((size.width - diameter) * 0.56f).toInt()
                    val top = (size.height * 0.47f - diameter * 0.5f).toInt()
                    drawImage(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(diameter, diameter)
                    )
                }
            }
        }

        WallpaperMode.EARTH_MOON,
        WallpaperMode.PLUTO_CHARON -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                drawDeepSpaceStars(size = size, seedOffset = 67, elapsedSec = elapsedSec)
                val primaryFrac = if (mode == WallpaperMode.EARTH_MOON) 0.52f else 0.44f
                val secondaryFrac = if (mode == WallpaperMode.EARTH_MOON) 0.15f else 0.21f
                val primaryCenter = Offset(size.width * 0.42f, size.height * 0.46f)
                val orbitRx = size.minDimension * 0.38f
                val orbitRy = size.minDimension * 0.16f
                val orbitAngle = elapsedSec * if (mode == WallpaperMode.EARTH_MOON) 0.18f else 0.32f
                val secX = primaryCenter.x + cos(orbitAngle) * orbitRx
                val secY = primaryCenter.y + sin(orbitAngle) * orbitRy - size.minDimension * 0.10f
                val drawMoonBehind = sin(orbitAngle) < 0f

                drawOval(
                    color = Color.White.copy(alpha = 0.08f),
                    topLeft = Offset(primaryCenter.x - orbitRx, primaryCenter.y - orbitRy - size.minDimension * 0.10f),
                    size = Size(orbitRx * 2f, orbitRy * 2f),
                    style = Stroke(width = 1f)
                )

                val drawPrimary = {
                    primaryBitmap?.let { bmp ->
                        val d = (size.minDimension * primaryFrac).toInt()
                        drawImage(
                            image = bmp,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(bmp.width, bmp.height),
                            dstOffset = IntOffset((primaryCenter.x - d * 0.5f).toInt(), (primaryCenter.y - d * 0.5f).toInt()),
                            dstSize = IntSize(d, d)
                        )
                    }
                }
                val drawSecondary = {
                    secondaryBitmap?.let { moon ->
                        val md = (size.minDimension * secondaryFrac).toInt()
                        drawImage(
                            image = moon,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(moon.width, moon.height),
                            dstOffset = IntOffset((secX - md * 0.5f).toInt(), (secY - md * 0.5f).toInt()),
                            dstSize = IntSize(md, md)
                        )
                    }
                }
                if (drawMoonBehind) {
                    drawSecondary()
                    drawPrimary()
                } else {
                    drawPrimary()
                    drawSecondary()
                }
            }
        }

        WallpaperMode.ECLIPSE -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                drawDeepSpaceStars(size = size, seedOffset = 99, elapsedSec = elapsedSec)
                val center = Offset(size.width * 0.5f, size.height * 0.40f)
                val moonR = size.minDimension * 0.24f

                // Outer corona glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x55E0F2FE), Color(0x227DD3FC), Color.Transparent),
                        center = center,
                        radius = moonR * 2.5f
                    ),
                    radius = moonR * 2.5f,
                    center = center
                )

                // Shimmering animated solar corona streamers
                for (i in 0 until 28) {
                    val baseAngle = (i / 28f) * (2f * PI.toFloat())
                    val shimmer = 0.55f + 0.45f * sin(elapsedSec * 1.9f + i * 1.7f)
                    val inner = moonR * 0.98f
                    val outer = moonR * (1.55f + 0.55f * shimmer)
                    drawLine(
                        color = Color(0xFFE0F2FE).copy(alpha = 0.14f + 0.16f * shimmer),
                        start = Offset(center.x + cos(baseAngle) * inner, center.y + sin(baseAngle) * inner),
                        end = Offset(center.x + cos(baseAngle) * outer, center.y + sin(baseAngle) * outer),
                        strokeWidth = (2.2f + shimmer * 1.5f)
                    )
                }

                // Subtle crimson solar prominence arc
                drawCircle(
                    color = Color(0x88FB7185),
                    radius = moonR * 1.015f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Diamond ring flare orbiting slowly on lunar limb
                val ringAngle = -0.75f + sin(elapsedSec * 0.35f) * 0.22f
                val flareCenter = Offset(
                    center.x + cos(ringAngle) * (moonR * 1.01f),
                    center.y + sin(ringAngle) * (moonR * 1.01f)
                )
                val pulse = 0.85f + 0.15f * sin(elapsedSec * 3.1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xAA93C5FD), Color.Transparent),
                        center = flareCenter,
                        radius = moonR * 0.55f * pulse
                    ),
                    radius = moonR * 0.55f * pulse,
                    center = flareCenter
                )
                // Diamond diffraction spikes
                val spike = moonR * 0.65f * pulse
                drawLine(Color.White.copy(alpha = 0.75f), Offset(flareCenter.x - spike, flareCenter.y), Offset(flareCenter.x + spike, flareCenter.y), 1.4f)
                drawLine(Color.White.copy(alpha = 0.75f), Offset(flareCenter.x, flareCenter.y - spike), Offset(flareCenter.x, flareCenter.y + spike), 1.4f)

                // Dark lunar silhouette
                drawCircle(color = Color.Black, radius = moonR, center = center)
                drawCircle(
                    color = Color(0xBBFFFFFF),
                    radius = moonR,
                    center = center,
                    style = Stroke(width = 1.6f)
                )
            }
        }

        WallpaperMode.ISS_HORIZON -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                drawDeepSpaceStars(size = size, seedOffset = 23, elapsedSec = elapsedSec)
                val horizonR = size.width * 1.52f
                val earthCenter = Offset(size.width * 0.5f, size.height * 0.62f + horizonR)

                // Dancing Polar Auroras along high-altitude polar horizon arc
                for (layer in 0..2) {
                    val path = Path()
                    val baseY = size.height * 0.56f - layer * 10.dp.toPx()
                    path.moveTo(0f, baseY)
                    val steps = 28
                    for (s in 0..steps) {
                        val frac = s / steps.toFloat()
                        val x = frac * size.width
                        val arch = (frac - 0.5f) * (frac - 0.5f) * size.height * 0.26f
                        val wave = sin(frac * 9f + elapsedSec * (0.9f + layer * 0.25f) + layer) * 14.dp.toPx()
                        path.lineTo(x, baseY + arch + wave)
                    }
                    val auroraColor = when (layer) {
                        0 -> Color(0x4434D399)
                        1 -> Color(0x3610B981)
                        else -> Color(0x28A855F7)
                    }
                    drawPath(path = path, color = auroraColor, style = Stroke(width = (18 - layer * 4).dp.toPx()))
                }

                // Rayleigh atmospheric glow along limb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x00000000), Color(0x7738BDF8), Color.Transparent),
                        center = earthCenter,
                        radius = horizonR + 26.dp.toPx()
                    ),
                    radius = horizonR + 26.dp.toPx(),
                    center = earthCenter
                )
                // Curved Earth surface
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0A2458), Color(0xFF061638), Color(0xFF020817)),
                        center = Offset(earthCenter.x, earthCenter.y - horizonR * 0.15f),
                        radius = horizonR
                    ),
                    radius = horizonR,
                    center = earthCenter
                )
                // Illuminated thin cyan limb arc
                drawCircle(
                    color = Color(0xCC7DD3FC),
                    radius = horizonR,
                    center = earthCenter,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                // Drifting orbital cloud & city light flecks near horizon
                for (i in 0 until 18) {
                    val angleDeg = -104f + ((i * 7f + elapsedSec * 1.4f) % 28f)
                    val rad = Math.toRadians(angleDeg.toDouble()).toFloat()
                    val rDist = horizonR - 14.dp.toPx() - (i % 4) * 12.dp.toPx()
                    val cx = earthCenter.x + cos(rad) * rDist
                    val cy = earthCenter.y + sin(rad) * rDist
                    drawCircle(
                        color = if (i % 3 == 0) Color(0x77FDE68A) else Color(0x38E0F2FE),
                        radius = if (i % 3 == 0) 1.8.dp.toPx() else 6.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        WallpaperMode.INNER_ORRERY,
        WallpaperMode.SOLAR -> {
            val isInner = mode == WallpaperMode.INNER_ORRERY
            val planets = if (isInner) INNER_ORRERY_PLANETS else SOLAR_PLANETS
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                val center = Offset(size.width * 0.5f, size.height * 0.43f)
                val maxR = size.minDimension * 0.45f
                val daysSinceJ2000 = (tickMs.toDouble() - J2000_EPOCH_MS) / MS_PER_DAY

                if (isInner) {
                    // Subtle astronomical crosshairs
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(center.x - maxR, center.y), Offset(center.x + maxR, center.y), 1f)
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(center.x, center.y - maxR), Offset(center.x, center.y + maxR), 1f)
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(if (isInner) 0x88FACC15 else 0x66FDE047), Color.Transparent),
                        center = center,
                        radius = if (isInner) 34.dp.toPx() else 28.dp.toPx()
                    ),
                    radius = if (isInner) 34.dp.toPx() else 28.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFDE047),
                    radius = if (isInner) 7.dp.toPx() else 6.dp.toPx(),
                    center = center
                )

                planets.forEach { planet ->
                    val orbitR = maxR * planet.orbitFraction
                    drawCircle(
                        color = Color.White.copy(alpha = if (isInner) 0.16f else 0.11f),
                        radius = orbitR,
                        center = center,
                        style = Stroke(width = 1f)
                    )

                    val longitudeDeg =
                        (planet.meanLongitudeDegJ2000 + planet.dailyMotionDeg * daysSinceJ2000) % 360.0
                    val angleRad = Math.toRadians(longitudeDeg).toFloat()
                    val px = center.x + cos(angleRad) * orbitR
                    val py = center.y + sin(angleRad) * orbitR
                    val pRadius = planet.radiusDp.dp.toPx()

                    if (planet.hasRing) {
                        drawOval(
                            color = planet.color.copy(alpha = 0.65f),
                            topLeft = Offset(px - pRadius * 1.9f, py - pRadius * 0.65f),
                            size = Size(pRadius * 3.8f, pRadius * 1.3f),
                            style = Stroke(width = 1.2f)
                        )
                    }

                    drawCircle(
                        color = planet.color,
                        radius = pRadius,
                        center = Offset(px, py)
                    )

                    if (isInner && planet.name == "Earth") {
                        // Orbiting Moon tick around Earth in Inner Orrery
                        val moonAngle = (daysSinceJ2000 * 13.176 % 360.0) * (PI / 180.0)
                        val mx = px + cos(moonAngle).toFloat() * (pRadius * 2.1f)
                        val my = py + sin(moonAngle).toFloat() * (pRadius * 2.1f)
                        drawCircle(color = Color(0xFFD4D4D8), radius = 1.6.dp.toPx(), center = Offset(mx, my))
                    }
                }
            }
        }

        WallpaperMode.BINARY_SUNSET -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                drawDeepSpaceStars(size = size, seedOffset = 55, elapsedSec = elapsedSec)
                val phase = elapsedSec * 0.25f
                // Warm amber K-dwarf star
                val warmCenter = Offset(
                    size.width * (0.5f + cos(phase) * 0.28f),
                    size.height * (0.20f - sin(phase) * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xAAF59E0B), Color(0x33FB7185), Color.Transparent),
                        center = warmCenter,
                        radius = 44.dp.toPx()
                    ),
                    radius = 44.dp.toPx(),
                    center = warmCenter
                )
                drawCircle(color = Color(0xFFFDE68A), radius = 8.dp.toPx(), center = warmCenter)

                // Cool blue-white companion star
                val coolAngle = phase + 2.35f
                val coolCenter = Offset(
                    size.width * (0.5f + cos(coolAngle) * 0.29f),
                    size.height * (0.22f + cos(phase) * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xAA38BDF8), Color(0x330284C7), Color.Transparent),
                        center = coolCenter,
                        radius = 38.dp.toPx()
                    ),
                    radius = 38.dp.toPx(),
                    center = coolCenter
                )
                drawCircle(color = Color(0xFFE0F2FE), radius = 6.dp.toPx(), center = coolCenter)

                primaryBitmap?.let { bmp ->
                    val diameter = (size.minDimension * 0.56f).toInt()
                    val left = ((size.width - diameter) * 0.5f).toInt()
                    val top = (size.height * 0.49f - diameter * 0.5f).toInt()
                    drawImage(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(diameter, diameter)
                    )
                }
            }
        }

        WallpaperMode.NEBULA -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                // Drifting cosmic dust nebula clouds
                val clouds = listOf(
                    Triple(0.32f, 0.34f, Color(0x2E312E81)),
                    Triple(0.68f, 0.44f, Color(0x2A0F766E)),
                    Triple(0.46f, 0.58f, Color(0x24881337)),
                    Triple(0.62f, 0.26f, Color(0x260369A1))
                )
                clouds.forEachIndexed { i, (fx, fy, col) ->
                    val cx = size.width * fx + sin(elapsedSec * 0.14f + i * 1.9f) * size.width * 0.06f
                    val cy = size.height * fy + cos(elapsedSec * 0.11f + i * 2.3f) * size.height * 0.05f
                    val r = size.minDimension * (0.48f + (i % 2) * 0.16f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(col, Color.Transparent),
                            center = Offset(cx, cy),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
                // Multi-layer twinkling parallax stars
                for (s in 0 until 75) {
                    val depth = (s % 3) + 1
                    val drift = (elapsedSec * depth * 2.2f) % size.width
                    val sx = (((s * 73 + 19) % 100) * 0.01f * size.width + drift) % size.width
                    val sy = ((s * 137 + 41) % 100) * 0.01f * size.height
                    val twinkle = 0.25f + 0.65f * (0.5f + 0.5f * sin(elapsedSec * (1.2f + (s % 4) * 0.4f) + s))
                    drawCircle(
                        color = Color.White.copy(alpha = twinkle),
                        radius = if (s % 9 == 0) 1.8f else if (s % 3 == 0) 1.2f else 0.8f,
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        WallpaperMode.WIREFRAME_GLOBE -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.43f
                val r = size.minDimension * 0.31f
                val spin = elapsedSec * 0.22f
                val tiltX = 0.32f
                val cosTx = cos(tiltX)
                val sinTx = sin(tiltX)

                fun project3D(lat: Float, lon: Float): Triple<Float, Float, Float> {
                    val clat = cos(lat)
                    val x0 = clat * sin(lon + spin)
                    val y0 = sin(lat)
                    val z0 = clat * cos(lon + spin)
                    val y1 = y0 * cosTx - z0 * sinTx
                    val z1 = y0 * sinTx + z0 * cosTx
                    return Triple(cx + x0 * r, cy - y1 * r, z1)
                }

                // Crisp outer globe silhouette
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2f)
                )

                // Latitude parallels (-60, -30, 0 equator, +30, +60)
                listOf(-60f, -30f, 0f, 30f, 60f).forEach { latDeg ->
                    val latRad = Math.toRadians(latDeg.toDouble()).toFloat()
                    val isEquator = latDeg == 0f
                    val steps = 48
                    var prev = project3D(latRad, 0f)
                    for (s in 1..steps) {
                        val lonRad = (s / steps.toFloat()) * (2f * PI.toFloat())
                        val next = project3D(latRad, lonRad)
                        val front = (prev.third + next.third) > 0f
                        drawLine(
                            color = Color.White.copy(
                                alpha = when {
                                    front && isEquator -> 0.65f
                                    front -> 0.36f
                                    else -> 0.10f
                                }
                            ),
                            start = Offset(prev.first, prev.second),
                            end = Offset(next.first, next.second),
                            strokeWidth = if (isEquator && front) 1.5f else 1f
                        )
                        prev = next
                    }
                }

                // Longitude meridians (every 30 degrees)
                for (m in 0 until 6) {
                    val lonBase = Math.toRadians((m * 30).toDouble()).toFloat()
                    val steps = 48
                    var prev = project3D((-PI * 0.5).toFloat(), lonBase)
                    for (s in 1..steps) {
                        val t = (-PI * 0.5 + (s / steps.toDouble()) * 2.0 * PI).toFloat()
                        val lonOffset = if (t > PI * 0.5f) lonBase + PI.toFloat() else lonBase
                        val latSample = if (t > PI * 0.5f) (PI - t).toFloat() else t
                        val next = project3D(latSample, lonOffset)
                        val front = (prev.third + next.third) > 0f
                        drawLine(
                            color = Color.White.copy(alpha = if (front) 0.36f else 0.10f),
                            start = Offset(prev.first, prev.second),
                            end = Offset(next.first, next.second),
                            strokeWidth = 1f
                        )
                        prev = next
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDeepSpaceStars(
    size: Size,
    seedOffset: Int,
    elapsedSec: Float
) {
    for (s in 0 until 52) {
        val sx = (((s * 73 + 19 + seedOffset * 11) % 100) * 0.01f) * size.width
        val sy = (((s * 137 + 41 + seedOffset * 7) % 100) * 0.01f) * size.height
        val baseAlpha = 0.14f + ((s * 29) % 45) * 0.01f
        val twinkle = baseAlpha * (0.75f + 0.25f * sin(elapsedSec * 1.4f + s))
        drawCircle(
            color = Color.White.copy(alpha = twinkle),
            radius = if (s % 5 == 0) 1.5f else 1f,
            center = Offset(sx, sy)
        )
    }
}
