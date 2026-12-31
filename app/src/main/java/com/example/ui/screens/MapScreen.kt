package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Article
import com.example.data.model.L
import com.example.data.model.VolumeId
import com.example.ui.components.VolumeBadge
import com.example.ui.components.safeOpenUrl
import com.example.ui.theme.MaritimeTheme
import kotlin.math.hypot

private data class ChokePoint(val name: String, val lat: Double, val lon: Double)

private val chokePoints = listOf(
    ChokePoint("Gibraltar", 36.14, -5.35),
    ChokePoint("Tanger Med", 35.88, -5.50),
    ChokePoint("Dakhla", 23.68, -15.95),
    ChokePoint("Suez", 30.58, 32.27),
    ChokePoint("Bab el-Mandeb", 12.58, 43.33),
    ChokePoint("Ormuz", 26.56, 56.25),
    ChokePoint("Malacca", 2.5, 101.2)
)

// Simplified equirectangular continent polygons (lat, lon) for offline tactical ECDIS maritime chart
private val europePoly = listOf(
    36.0 to -9.5, 43.5 to -9.0, 48.0 to -4.5, 51.0 to 2.0, 54.5 to 9.0,
    59.5 to 10.5, 68.0 to 16.0, 70.0 to 28.0, 62.0 to 32.0, 56.0 to 30.0,
    46.0 to 30.0, 41.0 to 29.0, 38.0 to 23.5, 40.5 to 18.0, 44.0 to 13.0,
    43.5 to 7.0, 41.5 to 2.0, 36.5 to -2.0, 36.0 to -5.5
)

private val africaPoly = listOf(
    35.8 to -5.8, 35.2 to -1.5, 36.8 to 3.0, 37.0 to 10.5, 32.5 to 13.0,
    31.5 to 25.0, 31.2 to 32.5, 22.0 to 36.8, 12.5 to 43.5, 11.8 to 51.2,
    -1.0 to 41.5, -15.0 to 40.5, -34.0 to 25.5, -34.0 to 18.3, -18.0 to 11.8,
    -5.0 to 11.5, 4.5 to 9.2, 5.0 to 0.0, 6.0 to -10.5, 14.7 to -17.5,
    21.0 to -17.0, 23.7 to -15.9, 27.2 to -13.2, 30.4 to -9.6, 33.6 to -7.6
)

private val arabiaAsiaPoly = listOf(
    31.2 to 34.0, 36.8 to 36.0, 41.0 to 29.5, 41.5 to 41.5, 38.0 to 50.0,
    40.0 to 65.0, 32.0 to 72.0, 25.0 to 66.0, 22.0 to 69.0, 8.0 to 77.0,
    18.0 to 84.0, 22.0 to 91.0, 12.0 to 99.0, 2.0 to 103.5, 15.0 to 109.0,
    24.0 to 118.0, 38.0 to 122.0, 50.0 to 130.0, 58.0 to 110.0, 62.0 to 60.0,
    48.0 to 45.0, 30.0 to 48.0, 26.5 to 56.3, 22.5 to 59.5, 12.8 to 45.0,
    15.0 to 42.5, 21.0 to 39.0, 28.0 to 35.0
)

private val americasPoly = listOf(
    60.0 to -140.0, 50.0 to -125.0, 34.0 to -120.0, 20.0 to -105.0, 9.0 to -80.0,
    -5.0 to -81.0, -25.0 to -71.0, -54.0 to -68.0, -35.0 to -56.0, -15.0 to -39.0,
    -3.0 to -35.0, 8.0 to -55.0, 10.0 to -75.0, 25.0 to -80.0, 40.0 to -74.0,
    47.0 to -55.0, 58.0 to -65.0, 68.0 to -90.0
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapScreen(
    articles: List<Article>,
    isArabic: Boolean
) {
    val mc = MaritimeTheme.colors
    val context = LocalContext.current
    var filterVolume by remember { mutableStateOf<VolumeId?>(null) }
    var selectedArticle by remember { mutableStateOf<Article?>(null) }
    var zoom by remember { mutableFloatStateOf(2.1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val pulseTransition = rememberInfiniteTransition(label = "alert_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )

    val geoArticles = remember(articles, filterVolume) {
        articles.filter {
            it.latitude != null && it.longitude != null &&
                (filterVolume == null || it.volumeEnum == filterVolume)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, mc.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FilterChip(
                        selected = filterVolume == null,
                        onClick = { filterVolume = null },
                        label = { Text(L("Tous", "الكل", isArabic)) }
                    )
                    VolumeId.entries.forEach { vol ->
                        FilterChip(
                            selected = filterVolume == vol,
                            onClick = { filterVolume = if (filterVolume == vol) null else vol },
                            label = { Text(vol.code.removePrefix("VOL. ")) }
                        )
                    }
                }
                IconButton(
                    onClick = {
                        zoom = 2.1f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier.testTag("map_reset_btn")
                ) {
                    Icon(
                        Icons.Outlined.CenterFocusStrong,
                        contentDescription = L("Recentrer", "إعادة التمركز", isArabic),
                        tint = mc.goldHighlight
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(mc.mapOcean)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        zoom = (zoom * zoomChange).coerceIn(1f, 6f)
                        panOffset += pan
                    }
                }
                .pointerInput(geoArticles, zoom, panOffset) {
                    detectTapGestures { tap ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val hit = geoArticles.firstOrNull { art ->
                            val pos = project(art.latitude ?: 0.0, art.longitude ?: 0.0, w, h, zoom, panOffset)
                            hypot(pos.x - tap.x, pos.y - tap.y) <= 44f
                        }
                        selectedArticle = hit
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Latitude / Longitude graticule
                for (lat in -60..60 step 15) {
                    val p1 = project(lat.toDouble(), -180.0, w, h, zoom, panOffset)
                    val p2 = project(lat.toDouble(), 180.0, w, h, zoom, panOffset)
                    drawLine(mc.mapGrid.copy(alpha = 0.45f), p1, p2, strokeWidth = 1f)
                }
                for (lon in -180..180 step 20) {
                    val p1 = project(-75.0, lon.toDouble(), w, h, zoom, panOffset)
                    val p2 = project(75.0, lon.toDouble(), w, h, zoom, panOffset)
                    drawLine(mc.mapGrid.copy(alpha = 0.45f), p1, p2, strokeWidth = 1f)
                }

                // Draw continent polygons
                drawContinent(europePoly, w, h, zoom, panOffset, mc.mapLand, mc.mapCoast)
                drawContinent(africaPoly, w, h, zoom, panOffset, mc.mapLand, mc.mapCoast)
                drawContinent(arabiaAsiaPoly, w, h, zoom, panOffset, mc.mapLand, mc.mapCoast)
                drawContinent(americasPoly, w, h, zoom, panOffset, mc.mapLand, mc.mapCoast)

                // Draw key maritime choke-points
                chokePoints.forEach { cp ->
                    val pt = project(cp.lat, cp.lon, w, h, zoom, panOffset)
                    drawCircle(
                        color = mc.gold.copy(alpha = 0.25f),
                        radius = 12f * (0.7f + zoom * 0.12f),
                        center = pt
                    )
                    drawCircle(
                        color = mc.goldHighlight,
                        radius = 3.5f,
                        center = pt
                    )
                }

                // Draw geolocated intelligence article markers
                geoArticles.forEach { art ->
                    val pt = project(art.latitude ?: 0.0, art.longitude ?: 0.0, w, h, zoom, panOffset)
                    val markerColor = if (art.breaking) mc.alertRed else art.volumeEnum.accent
                    if (art.breaking) {
                        drawCircle(
                            color = mc.alertRed.copy(alpha = (1f - pulse) * 0.6f),
                            radius = 10f + pulse * 26f,
                            center = pt,
                            style = Stroke(width = 2.5f)
                        )
                    }
                    drawCircle(
                        color = markerColor.copy(alpha = 0.28f),
                        radius = 15f,
                        center = pt
                    )
                    drawCircle(
                        color = markerColor,
                        radius = 7.5f,
                        center = pt
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.5f,
                        center = pt
                    )
                }
            }

            // Choke point legend chip overlay
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, mc.border),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = L(
                        "${geoArticles.size} événement(s) géolocalisé(s) • Points clés: Gibraltar, Tanger Med, Dakhla, Suez, Ormuz",
                        "${geoArticles.size} حدث محدد الموقع • جبل طارق، طنجة المتوسط، الداخلة، السويس، هرمز",
                        isArabic
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = mc.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Selected pin popup card
            selectedArticle?.let { art ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, mc.gold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp)
                        .fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VolumeBadge(art.volumeEnum, isArabic)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { selectedArticle = null }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = L(art.titleFr, art.titleAr, isArabic),
                            style = MaterialTheme.typography.titleSmall,
                            color = mc.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${art.sourceName} • ${art.country}",
                            style = MaterialTheme.typography.labelSmall,
                            color = mc.goldHighlight
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { safeOpenUrl(context, art.url) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L("Ouvrir la source originale", "فتح المصدر الأصلي", isArabic))
                        }
                    }
                }
            }
        }
    }
}

private fun project(
    lat: Double,
    lon: Double,
    width: Float,
    height: Float,
    zoom: Float,
    pan: Offset
): Offset {
    // Default centered on Morocco / Mediterranean / Atlantic Europe-Africa (lat ~28, lon ~5)
    val baseLon = ((lon + 180.0) / 360.0) * width
    val baseLat = ((90.0 - lat) / 180.0) * height
    val centerLon = ((5.0 + 180.0) / 360.0) * width
    val centerLat = ((90.0 - 28.0) / 180.0) * height
    return Offset(
        x = width / 2f + (baseLon.toFloat() - centerLon.toFloat()) * zoom + pan.x,
        y = height / 2f + (baseLat.toFloat() - centerLat.toFloat()) * zoom + pan.y
    )
}

private fun DrawScope.drawContinent(
    points: List<Pair<Double, Double>>,
    width: Float,
    height: Float,
    zoom: Float,
    pan: Offset,
    fill: Color,
    stroke: Color
) {
    if (points.isEmpty()) return
    val path = Path()
    points.forEachIndexed { idx, (lat, lon) ->
        val p = project(lat, lon, width, height, zoom, pan)
        if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, fill)
    drawPath(path, stroke, style = Stroke(width = 1.2f))
}
