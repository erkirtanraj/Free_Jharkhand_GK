package com.example.features.map

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.local.JharkhandDistrictPolygons
import com.example.data.local.MapGeometry
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.DistrictGkInfo
import com.example.models.MapPoint
import com.example.widgets.AppDesignTokens
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive vector map Canvas of Jharkhand's 24 districts with:
 * - Cartographically accurate 96-vertex state outline & zero-gap shared-arc district polygons
 * - Accurate point-in-polygon tap hit-testing + pinch-to-zoom & pan gestures
 * - Division color coding with subtle per-district shade contrast, outer state shadow & border,
 *   Ganga River accent along Sahibganj, Ranchi capital star, Dumka sub-capital dot, and all 5 neighboring states
 */
@Composable
fun JharkhandMapCanvas(
    allDistricts: List<DistrictGkInfo>,
    highlightedDistrictIds: Set<String>,
    selectedDistrictId: String?,
    language: AppLanguage,
    onDistrictTapped: (DistrictGkInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val latestAllDistricts by rememberUpdatedState(allDistricts)
    val latestOnTap by rememberUpdatedState(onDistrictTapped)

    val bgTop = MaterialTheme.colorScheme.surfaceContainerLow
    val bgBottom = MaterialTheme.colorScheme.surfaceContainer
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
    val internalBorderColor = if (isDark) {
        Color(0xFF0E1712)
    } else {
        Color.White
    }
    val outerStateBorderColor = if (isDark) {
        Color(0xFFD2E5D8)
    } else {
        Color(0xFF1A3A28)
    }
    val stateShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.42f)
    } else {
        Color(0xFF10301E).copy(alpha = 0.16f)
    }
    val selectedOutlineColor = if (isDark) Color.White else Color(0xFF0B1F14)
    val gangaRiverColor = if (isDark) Color(0xFF56B4E9) else Color(0xFF1D74B8)
    val neighborLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.64f)
    val districtLabelColor = if (isDark) Color(0xFFF4F7F4) else Color(0xFF12231A)
    val districtLabelHaloColor = if (isDark) Color(0xCC0C1711) else Color(0xE6FFFFFF)
    val capitalStarColor = Color(0xFFD9381E)
    val subCapitalDotColor = Color(0xFFE5A01D)

    fun clampPan(rawPan: Offset, targetZoom: Float, size: IntSize): Offset {
        if (targetZoom <= 1.01f || size.width == 0 || size.height == 0) return Offset.Zero
        val maxX = (size.width * (targetZoom - 1f)) / 2f + size.width * 0.14f
        val maxY = (size.height * (targetZoom - 1f)) / 2f + size.height * 0.14f
        return Offset(
            x = rawPan.x.coerceIn(-maxX, maxX),
            y = rawPan.y.coerceIn(-maxY, maxY)
        )
    }

    fun screenToMapPoint(tapOffset: Offset, size: IntSize, currentZoom: Float, currentPan: Offset): MapPoint? {
        if (size.width <= 0 || size.height <= 0) return null
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val padding = min(w, h) * 0.03f
        val availW = (w - padding * 2f).coerceAtLeast(1f)
        val availH = (h - padding * 2f).coerceAtLeast(1f)
        val baseScale = min(
            availW / JharkhandDistrictPolygons.VIEWPORT_WIDTH,
            availH / JharkhandDistrictPolygons.VIEWPORT_HEIGHT
        )
        val drawW = JharkhandDistrictPolygons.VIEWPORT_WIDTH * baseScale
        val drawH = JharkhandDistrictPolygons.VIEWPORT_HEIGHT * baseScale
        val baseOffsetX = (w - drawW) / 2f
        val baseOffsetY = (h - drawH) / 2f

        val cx = w / 2f
        val cy = h / 2f
        val unzoomedX = (tapOffset.x - cx - currentPan.x) / currentZoom + cx
        val unzoomedY = (tapOffset.y - cy - currentPan.y) / currentZoom + cy

        val mapX = (unzoomedX - baseOffsetX) / baseScale
        val mapY = (unzoomedY - baseOffsetY) / baseScale
        return MapPoint(mapX, mapY)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.28f)
            .testTag("jharkhand_interactive_map"),
        shape = AppDesignTokens.BlockShape,
        color = bgTop,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(AppDesignTokens.BlockShape)
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, gesturePan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 3.0f)
                        val nextPan = clampPan(pan + gesturePan, nextZoom, canvasSize)
                        zoom = nextZoom
                        pan = nextPan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val mapPt = screenToMapPoint(tapOffset, canvasSize, zoom, pan) ?: return@detectTapGestures
                        val hit = MapGeometry.findDistrictAtPoint(
                            point = mapPt,
                            districts = latestAllDistricts,
                            fallbackRadius = 32f / zoom.coerceAtLeast(1f)
                        )
                        if (hit != null) {
                            latestOnTap(hit)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                // Subtle cartographic graticule lines
                val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                for (i in 1..4) {
                    val y = h * (i / 5f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                        pathEffect = gridDash
                    )
                }
                for (i in 1..5) {
                    val x = w * (i / 6f)
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f,
                        pathEffect = gridDash
                    )
                }

                val padding = min(w, h) * 0.03f
                val availW = (w - padding * 2f).coerceAtLeast(1f)
                val availH = (h - padding * 2f).coerceAtLeast(1f)
                val baseScale = min(
                    availW / JharkhandDistrictPolygons.VIEWPORT_WIDTH,
                    availH / JharkhandDistrictPolygons.VIEWPORT_HEIGHT
                )
                val drawW = JharkhandDistrictPolygons.VIEWPORT_WIDTH * baseScale
                val drawH = JharkhandDistrictPolygons.VIEWPORT_HEIGHT * baseScale
                val baseOffsetX = (w - drawW) / 2f
                val baseOffsetY = (h - drawH) / 2f

                val cx = w / 2f
                val cy = h / 2f

                fun toScreen(pt: MapPoint, dx: Float = 0f, dy: Float = 0f): Offset {
                    val bx = baseOffsetX + pt.x * baseScale
                    val by = baseOffsetY + pt.y * baseScale
                    return Offset(
                        x = (bx - cx) * zoom + cx + pan.x + dx,
                        y = (by - cy) * zoom + cy + pan.y + dy
                    )
                }

                fun buildClosedPath(points: List<MapPoint>, dx: Float = 0f, dy: Float = 0f): Path {
                    return Path().apply {
                        val first = toScreen(points.first(), dx, dy)
                        moveTo(first.x, first.y)
                        for (i in 1 until points.size) {
                            val pt = toScreen(points[i], dx, dy)
                            lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                }

                // 1. Soft atlas drop shadow beneath Jharkhand's true outer silhouette
                val shadowOffset = (4.5f * baseScale * zoom).coerceIn(3f, 10f)
                val stateOutline = JharkhandDistrictPolygons.stateOutline
                if (stateOutline.size >= 3) {
                    drawPath(
                        path = buildClosedPath(stateOutline, dx = shadowOffset * 0.65f, dy = shadowOffset),
                        color = stateShadowColor
                    )
                }

                // 2. Neighboring state labels positioned accurately outside each real border
                drawIntoCanvas { canvas ->
                    val neighborPaint = Paint().apply {
                        isAntiAlias = true
                        color = neighborLabelColor.toArgb()
                        textSize = (13.5f * baseScale * (0.95f + 0.10f * zoom)).coerceIn(19f, 34f)
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                        letterSpacing = 0.14f
                    }
                    val neighbors = listOf(
                        MapPoint(455f, 122f) to if (language == AppLanguage.HINDI) "बिहार" else "BIHAR",
                        MapPoint(44f, 198f) to if (language == AppLanguage.HINDI) "उ.प्र." else "U.P.",
                        MapPoint(108f, 478f) to if (language == AppLanguage.HINDI) "छत्तीसगढ़" else "CHHATTISGARH",
                        MapPoint(760f, 464f) to if (language == AppLanguage.HINDI) "पश्चिम बंगाल" else "WEST BENGAL",
                        MapPoint(478f, 744f) to if (language == AppLanguage.HINDI) "ओडिशा" else "ODISHA"
                    )
                    neighbors.forEach { (pt, label) ->
                        val pos = toScreen(pt)
                        canvas.nativeCanvas.drawText(label, pos.x, pos.y, neighborPaint)
                    }
                }

                // 3. Draw all 24 district fills + crisp internal borders (subtle shade variance per district)
                val indexById = allDistricts.mapIndexed { idx, d -> d.id to idx }.toMap()
                val nonSelectedDistricts = allDistricts.filter { it.id != selectedDistrictId }
                val selectedDistrict = allDistricts.firstOrNull { it.id == selectedDistrictId }

                nonSelectedDistricts.forEach { district ->
                    if (district.polygon.size < 3) return@forEach
                    val isHighlighted = district.id in highlightedDistrictIds
                    val path = buildClosedPath(district.polygon)

                    val divisionBase = Color(
                        if (isDark) district.division.darkFillHex else district.division.lightFillHex
                    )
                    val accent = Color(district.division.accentHex)
                    val shadeIndex = (indexById[district.id] ?: 0) % 3
                    val shadedFill = when (shadeIndex) {
                        0 -> divisionBase
                        1 -> lerp(divisionBase, accent, if (isDark) 0.16f else 0.14f)
                        else -> lerp(divisionBase, if (isDark) Color.Black else Color.White, if (isDark) 0.14f else 0.22f)
                    }

                    val fillColor = if (isHighlighted) shadedFill else shadedFill.copy(alpha = 0.26f)
                    drawPath(path = path, color = fillColor)
                    drawPath(
                        path = path,
                        color = internalBorderColor.copy(alpha = if (isHighlighted) 0.92f else 0.42f),
                        style = Stroke(
                            width = (1.35f * zoom).coerceIn(1.1f, 2.8f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 4. Crisp outer state border around Jharkhand's real silhouette
                if (stateOutline.size >= 3) {
                    drawPath(
                        path = buildClosedPath(stateOutline),
                        color = outerStateBorderColor.copy(alpha = 0.82f),
                        style = Stroke(
                            width = (2.2f * zoom).coerceIn(1.8f, 4.2f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 5. Subtle Ganga River ribbon along northern Sahibganj bend
                val gangaPts = JharkhandDistrictPolygons.gangaRiverPath
                if (gangaPts.size >= 2) {
                    val riverPath = Path().apply {
                        val start = toScreen(gangaPts.first())
                        moveTo(start.x, start.y)
                        for (i in 1 until gangaPts.size) {
                            val pt = toScreen(gangaPts[i])
                            lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = riverPath,
                        color = gangaRiverColor.copy(alpha = 0.82f),
                        style = Stroke(
                            width = (3.0f * zoom).coerceIn(2.4f, 6.0f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 6. Selected district elevated on top with vibrant fill + crisp outline
                if (selectedDistrict != null && selectedDistrict.polygon.size >= 3) {
                    val path = buildClosedPath(selectedDistrict.polygon)
                    val accent = Color(selectedDistrict.division.accentHex)
                    drawPath(
                        path = path,
                        color = accent.copy(alpha = if (isDark) 0.94f else 0.88f)
                    )
                    drawPath(
                        path = path,
                        color = accent.copy(alpha = 0.34f),
                        style = Stroke(
                            width = (7.2f * zoom).coerceIn(6.0f, 12.0f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawPath(
                        path = path,
                        color = selectedOutlineColor,
                        style = Stroke(
                            width = (2.6f * zoom).coerceIn(2.2f, 4.8f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 7. Adaptive district labels + Capital Star (Ranchi) + Sub-Capital Dot (Dumka)
                drawIntoCanvas { canvas ->
                    val baseLabelPx = (14.2f * baseScale * (0.94f + 0.16f * zoom)).coerceIn(17f, 34f)
                    val haloPaint = Paint().apply {
                        isAntiAlias = true
                        color = districtLabelHaloColor.toArgb()
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                        style = Paint.Style.STROKE
                    }
                    val textPaint = Paint().apply {
                        isAntiAlias = true
                        color = districtLabelColor.toArgb()
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    val selectedHaloPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color(0xCC0A1810).toArgb()
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                        style = Paint.Style.STROKE
                    }
                    val selectedTextPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.White.toArgb()
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }

                    // Draw non-selected labels first, selected district label on top
                    val orderedForLabels = allDistricts.sortedBy { it.id == selectedDistrictId }
                    orderedForLabels.forEach { district ->
                        val isSelected = district.id == selectedDistrictId
                        val isHighlighted = district.id in highlightedDistrictIds
                        val pos = toScreen(district.labelPoint)
                        val clearance = JharkhandDistrictPolygons.labelClearanceById[district.id] ?: 40f
                        val clearanceFactor = when {
                            clearance < 28f -> 0.80f
                            clearance < 36f -> 0.88f
                            clearance > 56f -> 1.05f
                            else -> 0.96f
                        }
                        val labelSize = (baseLabelPx * clearanceFactor).coerceIn(14.5f, 35f)

                        if (district.isCapital) {
                            val starCenter = Offset(pos.x, pos.y - labelSize * 0.92f)
                            val starPath = createStarPath(
                                center = starCenter,
                                outerRadius = (6.4f * zoom).coerceIn(5.8f, 11f),
                                innerRadius = (3.0f * zoom).coerceIn(2.8f, 5.4f)
                            )
                            drawPath(starPath, color = capitalStarColor)
                            drawPath(starPath, color = Color.White, style = Stroke(width = 1.4f))
                        } else if (district.isSubCapital) {
                            val dotCenter = Offset(pos.x, pos.y - labelSize * 0.86f)
                            val r = (4.2f * zoom).coerceIn(3.8f, 7f)
                            drawCircle(color = subCapitalDotColor, radius = r, center = dotCenter)
                            drawCircle(color = Color.White, radius = r, center = dotCenter, style = Stroke(width = 1.3f))
                        }

                        val shortLabel = shortMapLabelFor(district, language)
                        val alpha = if (isSelected || isHighlighted) 255 else 105
                        if (isSelected) {
                            val selSize = (labelSize * 1.10f).coerceAtMost(38f)
                            selectedHaloPaint.textSize = selSize
                            selectedHaloPaint.strokeWidth = (selSize * 0.22f).coerceIn(3.5f, 6.5f)
                            selectedTextPaint.textSize = selSize
                            canvas.nativeCanvas.drawText(shortLabel, pos.x, pos.y + selSize * 0.25f, selectedHaloPaint)
                            canvas.nativeCanvas.drawText(shortLabel, pos.x, pos.y + selSize * 0.25f, selectedTextPaint)
                        } else {
                            haloPaint.textSize = labelSize
                            haloPaint.strokeWidth = (labelSize * 0.20f).coerceIn(3.0f, 5.5f)
                            haloPaint.alpha = alpha
                            textPaint.textSize = labelSize
                            textPaint.alpha = alpha
                            canvas.nativeCanvas.drawText(shortLabel, pos.x, pos.y + labelSize * 0.25f, haloPaint)
                            canvas.nativeCanvas.drawText(shortLabel, pos.x, pos.y + labelSize * 0.25f, textPaint)
                        }
                    }
                }
            }

            // Minimalist North Compass badge (top-left)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "▲",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (language == AppLanguage.HINDI) "उ" else "N",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Compact Capital & Sub-Capital Legend Pill (bottom-start)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = StringsProvider.pickInline(language, "★ रांची", "★ Capital"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = capitalStarColor
                    )
                    Text(
                        text = StringsProvider.pickInline(language, "● दुमका", "● Sub-Cap"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = subCapitalDotColor
                    )
                }
            }

            // Zoom & Reset Controls (bottom-end)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (zoom - 0.35f).coerceIn(1f, 3.0f)
                            zoom = next
                            pan = clampPan(pan, next, canvasSize)
                        },
                        enabled = zoom > 1.02f,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_zoom_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Zoom out map",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            zoom = 1f
                            pan = Offset.Zero
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_reset_zoom_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CenterFocusStrong,
                            contentDescription = "Reset map view",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = (zoom + 0.35f).coerceIn(1f, 3.0f)
                            zoom = next
                            pan = clampPan(pan, next, canvasSize)
                        },
                        enabled = zoom < 2.95f,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_zoom_in_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Zoom in map",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun shortMapLabelFor(district: DistrictGkInfo, language: AppLanguage): String {
    if (language == AppLanguage.HINDI) {
        return when (district.id) {
            "west_singhbhum" -> "प. सिंहभूम"
            "east_singhbhum" -> "पू. सिंहभूम"
            "seraikela_kharsawan" -> "सरायकेला"
            else -> district.nameHi
        }
    }
    return when (district.id) {
        "west_singhbhum" -> "W. Singhbhum"
        "east_singhbhum" -> "E. Singhbhum"
        "seraikela_kharsawan" -> "Seraikela"
        else -> district.nameEn
    }
}

private fun createStarPath(center: Offset, outerRadius: Float, innerRadius: Float): Path {
    val path = Path()
    val angleStep = Math.PI / 5.0
    var angle = -Math.PI / 2.0
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        angle += angleStep
    }
    path.close()
    return path
}
