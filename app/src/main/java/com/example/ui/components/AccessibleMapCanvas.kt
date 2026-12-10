package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.LourdesSeedData
import com.example.data.model.AccessibilityLevel
import com.example.data.model.AccessibilityPoint
import com.example.data.model.AccessibleRoute
import com.example.data.model.LourdesRegion
import com.example.data.model.PointCategory
import com.example.ui.MapViewportState
import com.example.ui.theme.LocalAccessibilityTokens
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

private const val TILE_SIZE = 256.0

private fun latLngToWorldPixel(lat: Double, lng: Double, zoom: Double): Pair<Double, Double> {
  val scale = TILE_SIZE * 2.0.pow(zoom)
  val x = (lng + 180.0) / 360.0 * scale
  val sinLat = sin(Math.toRadians(lat)).coerceIn(-0.9999, 0.9999)
  val y = (0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)) * scale
  return x to y
}

private fun worldPixelToLatLng(worldX: Double, worldY: Double, zoom: Double): Pair<Double, Double> {
  val scale = TILE_SIZE * 2.0.pow(zoom)
  val lng = worldX / scale * 360.0 - 180.0
  val n = PI - 2.0 * PI * worldY / scale
  val lat = Math.toDegrees(atan(0.5 * (exp(n) - exp(-n))))
  return lat to lng
}

@Composable
fun AccessibleMapCanvas(
  region: LourdesRegion,
  viewport: MapViewportState,
  points: List<AccessibilityPoint>,
  selectedPoint: AccessibilityPoint?,
  activeRoute: AccessibleRoute?,
  userLatLng: Pair<Double, Double>?,
  showOsmTiles: Boolean,
  largeTouchTargets: Boolean,
  onSelectPoint: (AccessibilityPoint) -> Unit,
  onViewportChanged: (Double, Double, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val accTokens = LocalAccessibilityTokens.current
  val highContrast = accTokens.highContrast
  val colorScheme = MaterialTheme.colorScheme
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current

  val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
  val pulseScale by pulseTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.8f,
    animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Restart),
    label = "pulse_scale",
  )

  val streets = LourdesSeedData.streetSegments.filter { it.region == region }
  val parks = LourdesSeedData.parkAreas.filter { it.region == region }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(if (highContrast) colorScheme.background else Color(0xFFF2EFE6))
      .pointerInput(viewport.centerLat, viewport.centerLng, viewport.zoom) {
        detectTransformGestures { _, pan, zoomChange, _ ->
          val newZoom = (viewport.zoom + (zoomChange - 1f) * 1.8f).coerceIn(14.5f, 18.5f)
          val (cx, cy) = latLngToWorldPixel(viewport.centerLat, viewport.centerLng, newZoom.toDouble())
          val (newLat, newLng) = worldPixelToLatLng(
            worldX = cx - pan.x.toDouble() / density.density,
            worldY = cy - pan.y.toDouble() / density.density,
            zoom = newZoom.toDouble(),
          )
          onViewportChanged(newLat, newLng, newZoom)
        }
      },
  ) {
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }
    val zoomD = viewport.zoom.toDouble()
    val (centerWorldX, centerWorldY) = latLngToWorldPixel(viewport.centerLat, viewport.centerLng, zoomD)

    fun toScreenOffset(lat: Double, lng: Double): Offset {
      val (wx, wy) = latLngToWorldPixel(lat, lng, zoomD)
      val dx = (wx - centerWorldX) * density.density
      val dy = (wy - centerWorldY) * density.density
      return Offset((widthPx / 2f + dx).toFloat(), (heightPx / 2f + dy).toFloat())
    }

    // Optional live OpenStreetMap / CartoDB Voyager tile underlay when online and not in High Contrast
    if (showOsmTiles && !highContrast) {
      OsmTileUnderlay(
        centerLat = viewport.centerLat,
        centerLng = viewport.centerLng,
        zoomInt = viewport.zoom.roundToInt().coerceIn(14, 18),
        zoomFloat = zoomD,
        widthPx = widthPx,
        heightPx = heightPx,
      )
    }

    // Crisp Accessible Vector Map Layer (streets, tactile walkways, parks, route slopes, GPS beacon)
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Subtle grid lines in High Contrast mode for spatial orientation
      if (highContrast) {
        val step = 72.dp.toPx()
        var gx = 0f
        while (gx < size.width) {
          drawLine(colorScheme.outline.copy(alpha = 0.16f), Offset(gx, 0f), Offset(gx, size.height), 1f)
          gx += step
        }
        var gy = 0f
        while (gy < size.height) {
          drawLine(colorScheme.outline.copy(alpha = 0.16f), Offset(0f, gy), Offset(size.width, gy), 1f)
          gy += step
        }
      }

      // Parks and water polygons
      parks.forEach { park ->
        if (park.polygon.size >= 3) {
          val path = Path()
          park.polygon.forEachIndexed { idx, (lat, lng) ->
            val pt = toScreenOffset(lat, lng)
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
          }
          path.close()
          val fill = when {
            park.isWater && highContrast -> Color(0xFF004F9E).copy(alpha = 0.45f)
            park.isWater -> Color(0xFF9ACBE3).copy(alpha = 0.65f)
            highContrast -> accTokens.accessibleColor.copy(alpha = 0.18f)
            else -> Color(0xFFCDE2C5).copy(alpha = 0.65f)
          }
          drawPath(path, color = fill)
          drawPath(
            path,
            color = if (highContrast) colorScheme.outline else Color(0xFF84A97C),
            style = Stroke(width = if (highContrast) 3f else 1.5f),
          )
        }
      }

      // Street segments + tactile paving indicators
      streets.forEach { street ->
        if (street.points.size >= 2) {
          val path = Path()
          street.points.forEachIndexed { idx, (lat, lng) ->
            val pt = toScreenOffset(lat, lng)
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
          }
          val baseWidth = if (street.isMainAvenue) 14.dp.toPx() else 9.dp.toPx()
          val casingColor = when {
            highContrast -> colorScheme.outline
            else -> Color(0xFFD0C9B8)
          }
          val roadFill = when {
            highContrast -> colorScheme.surface
            street.isPedestrianPriority -> Color(0xFFFFF8E5)
            else -> Color(0xFFFFFFFF)
          }

          drawPath(
            path = path,
            color = casingColor,
            style = Stroke(width = baseWidth + 4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = path,
            color = roadFill.copy(alpha = if (showOsmTiles && !highContrast) 0.72f else 0.96f),
            style = Stroke(width = baseWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )

          // Tactile paving overlay (gold dashed line) along streets equipped with piso tátil
          if (street.hasTactilePaving) {
            drawPath(
              path = path,
              color = accTokens.tactileColor.copy(alpha = if (highContrast) 0.95f else 0.75f),
              style = Stroke(
                width = 2.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                cap = StrokeCap.Round,
              ),
            )
          }

          // Street label in the middle segment
          val midIdx = street.points.size / 2
          val p1 = toScreenOffset(street.points[midIdx - 1].first, street.points[midIdx - 1].second)
          val p2 = toScreenOffset(street.points[midIdx].first, street.points[midIdx].second)
          val labelPos = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
          if (labelPos.x in 20f..(size.width - 120f) && labelPos.y in 40f..(size.height - 40f)) {
            drawStreetLabel(
              textMeasurer = textMeasurer,
              text = street.streetName,
              position = labelPos,
              textColor = if (highContrast) colorScheme.onSurface else Color(0xFF333937),
              bgColor = if (highContrast) colorScheme.surface else Color(0xFFFDFBF6).copy(alpha = 0.88f),
            )
          }
        }
      }

      // Active Accessible Route Polyline (slope-coded + patterned for color-blind accessibility)
      if (activeRoute != null && activeRoute.pathCoordinates.size >= 2) {
        val coords = activeRoute.pathCoordinates
        for (i in 0 until coords.size - 1) {
          val a = toScreenOffset(coords[i].first, coords[i].second)
          val b = toScreenOffset(coords[i + 1].first, coords[i + 1].second)
          val segSlope = activeRoute.stepSlopes.getOrElse(i) { activeRoute.maxSlopePercent }
          val segColor = when {
            segSlope <= 3.5f -> accTokens.accessibleColor
            segSlope <= 6.0f -> accTokens.cautionColor
            else -> accTokens.barrierColor
          }
          val effect = when {
            segSlope <= 3.5f -> null
            segSlope <= 6.0f -> PathEffect.dashPathEffect(floatArrayOf(20f, 12f), 0f)
            else -> PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
          }
          // Outer contrast halo
          drawLine(
            color = if (highContrast) colorScheme.background else Color.White,
            start = a,
            end = b,
            strokeWidth = 10.dp.toPx(),
            cap = StrokeCap.Round,
          )
          drawLine(
            color = segColor,
            start = a,
            end = b,
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = effect,
          )
        }
      }

      // User GPS Position Marker
      if (userLatLng != null) {
        val gpsPt = toScreenOffset(userLatLng.first, userLatLng.second)
        drawCircle(
          color = accTokens.infoColor.copy(alpha = 0.22f),
          radius = (14.dp.toPx() * pulseScale),
          center = gpsPt,
        )
        drawCircle(
          color = Color.White,
          radius = 10.dp.toPx(),
          center = gpsPt,
        )
        drawCircle(
          color = accTokens.infoColor,
          radius = 7.dp.toPx(),
          center = gpsPt,
        )
      }
    }

    // Semantic Accessible Map Pins (each pin is a real Compose accessible node >= 48dp!)
    points.forEach { point ->
      val pos = toScreenOffset(point.latitude, point.longitude)
      val pinSize = if (largeTouchTargets) 56.dp else 48.dp
      val halfPinPx = with(density) { (pinSize / 2).toPx() }

      if (pos.x in -halfPinPx..(widthPx + halfPinPx) && pos.y in -halfPinPx..(heightPx + halfPinPx)) {
        val isSelected = selectedPoint?.id == point.id
        AccessibleMapPin(
          point = point,
          isSelected = isSelected,
          largeTouchTargets = largeTouchTargets,
          showTitlePill = isSelected || viewport.zoom >= 16.5f,
          onClick = { onSelectPoint(point) },
          modifier = Modifier.offset {
            IntOffset(
              x = (pos.x - halfPinPx).roundToInt(),
              y = (pos.y - halfPinPx).roundToInt(),
            )
          },
        )
      }
    }
  }
}

@Composable
private fun OsmTileUnderlay(
  centerLat: Double,
  centerLng: Double,
  zoomInt: Int,
  zoomFloat: Double,
  widthPx: Float,
  heightPx: Float,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val (centerWorldX, centerWorldY) = latLngToWorldPixel(centerLat, centerLng, zoomFloat)
  val scaleRatio = 2.0.pow(zoomFloat - zoomInt)
  val renderedTilePx = (TILE_SIZE * scaleRatio * density.density).toFloat()

  val centerTileX = ((centerLng + 180.0) / 360.0 * (1 shl zoomInt)).toInt()
  val latRad = Math.toRadians(centerLat)
  val centerTileY = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * (1 shl zoomInt)).toInt()
  val maxIndex = (1 shl zoomInt) - 1

  Box(modifier = Modifier.fillMaxSize()) {
    for (dx in -1..1) {
      for (dy in -2..2) {
        val tx = (centerTileX + dx).coerceIn(0, maxIndex)
        val ty = (centerTileY + dy).coerceIn(0, maxIndex)
        val tileWorldX = tx * TILE_SIZE * scaleRatio
        val tileWorldY = ty * TILE_SIZE * scaleRatio
        val screenX = widthPx / 2f + ((tileWorldX - centerWorldX) * density.density).toFloat()
        val screenY = heightPx / 2f + ((tileWorldY - centerWorldY) * density.density).toFloat()

        val url = "https://a.basemaps.cartocdn.com/rastertiles/voyager/$zoomInt/$tx/$ty.png"
        AsyncImage(
          model = ImageRequest.Builder(context)
            .data(url)
            .addHeader("User-Agent", "LourdesAPe-AccessibilityApp/1.0")
            .crossfade(true)
            .build(),
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          alpha = 0.52f,
          modifier = Modifier
            .offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
            .size(with(density) { renderedTilePx.toDp() }),
        )
      }
    }
  }
}

@Composable
private fun AccessibleMapPin(
  point: AccessibilityPoint,
  isSelected: Boolean,
  largeTouchTargets: Boolean,
  showTitlePill: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accTokens = LocalAccessibilityTokens.current
  val colorScheme = MaterialTheme.colorScheme

  val pinColor = when (point.accessibilityLevel) {
    AccessibilityLevel.FULL -> when (point.category) {
      PointCategory.TACTILE -> accTokens.tactileColor
      PointCategory.RESTROOM, PointCategory.ELEVATOR -> accTokens.infoColor
      else -> accTokens.accessibleColor
    }
    AccessibilityLevel.PARTIAL -> accTokens.cautionColor
    AccessibilityLevel.BARRIER -> accTokens.barrierColor
  }

  // Distinct geometric shapes so status is never communicated by color alone
  val pinShape = when (point.accessibilityLevel) {
    AccessibilityLevel.BARRIER -> CutCornerShape(10.dp)
    AccessibilityLevel.PARTIAL -> RoundedCornerShape(8.dp)
    AccessibilityLevel.FULL -> when (point.category) {
      PointCategory.LANDMARK -> CircleShape
      else -> RoundedCornerShape(14.dp)
    }
  }

  val icon = when (point.category) {
    PointCategory.LANDMARK -> Icons.Filled.Place
    PointCategory.RAMP -> Icons.AutoMirrored.Filled.Accessible
    PointCategory.TACTILE -> Icons.Filled.Hearing
    PointCategory.RESTROOM -> Icons.Filled.Wc
    PointCategory.ELEVATOR -> Icons.Filled.Elevator
    PointCategory.REST_STOP -> Icons.Filled.Chair
    PointCategory.BARRIER -> Icons.Filled.Warning
  }

  val semanticDesc = buildString {
    append(point.name)
    append(", ")
    append(point.accessibilityLevel.label)
    append(", pente ")
    append("%.1f".format(point.slopePercent))
    append(" pour cent")
    if (point.hasTactilePaving) append(", avec bande podotactile")
    if (point.hasAdaptedRestroom) append(", toilettes adaptées")
  }

  val touchSize = if (largeTouchTargets) 56.dp else 48.dp
  val badgeSize = if (isSelected) 42.dp else if (largeTouchTargets) 38.dp else 34.dp

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier,
  ) {
    Surface(
      onClick = onClick,
      shape = pinShape,
      color = pinColor,
      border = BorderStroke(
        width = if (isSelected) 3.dp else 2.dp,
        color = if (isSelected) colorScheme.onSurface else Color.White,
      ),
      shadowElevation = if (isSelected) 8.dp else 4.dp,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .size(touchSize)
        .padding((touchSize - badgeSize) / 2)
        .testTag("map_pin_${point.id}")
        .semantics {
          contentDescription = semanticDesc
          role = Role.Button
        },
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (point.category == PointCategory.TACTILE && point.accessibilityLevel == AccessibilityLevel.FULL) {
            Color.Black
          } else {
            Color.White
          },
          modifier = Modifier.size(if (isSelected) 22.dp else 18.dp),
        )
      }
    }

    if (showTitlePill) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, if (isSelected) pinColor else colorScheme.outline.copy(alpha = 0.5f)),
        shadowElevation = 2.dp,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .offset(y = 20.dp),
      ) {
        Text(
          text = point.name,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStreetLabel(
  textMeasurer: TextMeasurer,
  text: String,
  position: Offset,
  textColor: Color,
  bgColor: Color,
) {
  val style = TextStyle(
    color = textColor,
    fontSize = 10.sp,
    fontWeight = FontWeight.SemiBold,
  )
  val layoutResult = textMeasurer.measure(text = text, style = style)
  val padX = 6.dp.toPx()
  val padY = 2.dp.toPx()
  val topLeft = Offset(
    x = position.x - layoutResult.size.width / 2f - padX,
    y = position.y - layoutResult.size.height / 2f - padY,
  )
  drawRoundRect(
    color = bgColor,
    topLeft = topLeft,
    size = androidx.compose.ui.geometry.Size(
      width = layoutResult.size.width + padX * 2f,
      height = layoutResult.size.height + padY * 2f,
    ),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
  )
  drawText(
    textLayoutResult = layoutResult,
    topLeft = Offset(topLeft.x + padX, topLeft.y + padY),
  )
}
