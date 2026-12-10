package com.example.data.remote

import com.example.data.local.AccessibilityPointDao
import com.example.data.local.AccessibilityPointEntity
import com.example.data.local.LourdesSeedData
import com.example.data.model.AccessibilityAuditSummary
import com.example.data.model.AccessibilityLevel
import com.example.data.model.AccessibilityPoint
import com.example.data.model.AccessibleRoute
import com.example.data.model.LourdesRegion
import com.example.data.model.MobilityProfile
import com.example.data.model.PointCategory
import com.example.data.model.RouteGraphEdge
import com.example.data.model.RouteStep
import com.example.data.model.SurfaceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class AccessibilityRepository(
  private val dao: AccessibilityPointDao,
  private val overpassApi: OverpassApiService = OverpassApiService.create(),
) {
  suspend fun ensureSeeded() {
    if (dao.countAll() == 0) {
      dao.insertAll(LourdesSeedData.initialPoints.map(AccessibilityPointEntity::fromDomain))
    }
  }

  fun observePoints(region: LourdesRegion): Flow<List<AccessibilityPoint>> {
    return dao.observeByRegion(region.name).map { list -> list.map { it.toDomain() } }
  }

  suspend fun addUserPoint(point: AccessibilityPoint) {
    dao.insert(AccessibilityPointEntity.fromDomain(point))
  }

  suspend fun deleteUserPoint(id: String) {
    dao.deleteById(id)
  }

  suspend fun syncOsmAccessibilityNodes(region: LourdesRegion): Result<Int> {
    return runCatching {
      val bbox = "${region.minLat},${region.minLng},${region.maxLat},${region.maxLng}"
      val query = """
        [out:json][timeout:12];
        (
          node["wheelchair"~"yes|limited"]($bbox);
          node["toilets:wheelchair"="yes"]($bbox);
          node["tactile_paving"="yes"]($bbox);
          node["highway"="elevator"]($bbox);
          node["kerb"="lowered"]($bbox);
        );
        out body 35;
      """.trimIndent()

      val response = overpassApi.queryAccessibilityNodes(query)
      val mapped = response.elements.mapNotNull { el ->
        val lat = el.lat ?: return@mapNotNull null
        val lon = el.lon ?: return@mapNotNull null
        val tags = el.tags.orEmpty()
        val rawName = tags["name"] ?: when {
          tags["highway"] == "elevator" -> "Ascenseur public (OSM)"
          tags["toilets:wheelchair"] == "yes" -> "Toilettes adaptées (OSM)"
          tags["kerb"] == "lowered" -> "Bateau piéton abaissé (OSM)"
          tags["tactile_paving"] == "yes" -> "Bande podotactile (OSM)"
          else -> "Lieu accessible (OSM)"
        }
        val category = when {
          tags["highway"] == "elevator" -> PointCategory.ELEVATOR
          tags["toilets:wheelchair"] == "yes" -> PointCategory.RESTROOM
          tags["tactile_paving"] == "yes" -> PointCategory.TACTILE
          tags["kerb"] == "lowered" || tags["ramp"] == "yes" -> PointCategory.RAMP
          else -> PointCategory.LANDMARK
        }
        val isFull = tags["wheelchair"] == "yes" ||
          tags["toilets:wheelchair"] == "yes" ||
          tags["highway"] == "elevator" ||
          tags["kerb"] == "lowered"

        AccessibilityPoint(
          id = "osm_${region.name}_${el.id}",
          region = region,
          name = rawName,
          address = tags["addr:street"]?.let { street ->
            listOfNotNull(street, tags["addr:housenumber"]).joinToString(", ")
          } ?: "${region.title} • OpenStreetMap",
          category = category,
          accessibilityLevel = if (isFull) AccessibilityLevel.FULL else AccessibilityLevel.PARTIAL,
          latitude = lat,
          longitude = lon,
          slopePercent = 2.5f,
          surfaceType = if (tags["tactile_paving"] == "yes") {
            SurfaceType.TACTILE_GUIDANCE
          } else {
            SurfaceType.SMOOTH_PAVING
          },
          hasRamp = tags["ramp"] == "yes" || tags["kerb"] == "lowered" || isFull,
          hasTactilePaving = tags["tactile_paving"] == "yes",
          hasAdaptedRestroom = tags["toilets:wheelchair"] == "yes",
          hasAudioBeacon = tags["traffic_signals:sound"] == "yes",
          hasElevator = tags["highway"] == "elevator",
          hasShadeAndBench = tags["bench"] == "yes",
          stepFree = isFull,
          description = "Point synchronisé via OpenStreetMap Overpass (${tags.entries.take(4).joinToString { "${it.key}=${it.value}" }}).",
          accessibilityTips = tags["wheelchair:description"]
            ?: "Données collaboratives OpenStreetMap ; vérifiez l’état local du trottoir.",
          isUserReported = false,
          sourceTag = "OpenStreetMap",
        )
      }

      if (mapped.isNotEmpty()) {
        dao.insertAll(mapped.map(AccessibilityPointEntity::fromDomain))
      }
      mapped.size
    }
  }

  fun computeAuditSummary(points: List<AccessibilityPoint>): AccessibilityAuditSummary {
    if (points.isEmpty()) {
      return AccessibilityAuditSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
    }
    val total = points.size
    val full = points.count { it.accessibilityLevel == AccessibilityLevel.FULL }
    val partial = points.count { it.accessibilityLevel == AccessibilityLevel.PARTIAL }
    val barrier = points.count { it.accessibilityLevel == AccessibilityLevel.BARRIER }
    val tactile = points.count { it.hasTactilePaving }
    val restroom = points.count { it.hasAdaptedRestroom }
    val elevator = points.count { it.hasElevator }
    val stepFreePct = ((points.count { it.stepFree }.toFloat() / total) * 100f).roundToInt()
    val userReported = points.count { it.isUserReported }
    val osmSynced = points.count { it.sourceTag == "OpenStreetMap" }
    return AccessibilityAuditSummary(
      totalPoints = total,
      fullyAccessibleCount = full,
      partialCount = partial,
      barrierCount = barrier,
      tactileCount = tactile,
      adaptedRestroomCount = restroom,
      elevatorCount = elevator,
      stepFreePercent = stepFreePct,
      userReportedCount = userReported,
      osmSyncedCount = osmSynced,
    )
  }

  fun buildAccessibleRouteToPoint(
    region: LourdesRegion,
    destination: AccessibilityPoint,
    profile: MobilityProfile,
    maxSlopePercent: Float,
    userLatLng: Pair<Double, Double>?,
  ): AccessibleRoute {
    val nodes = LourdesSeedData.graphNodes.filter { it.region == region }
    val edges = LourdesSeedData.graphEdges.filter { edge ->
      nodes.any { it.id == edge.fromId } && nodes.any { it.id == edge.toId }
    }

    val startNode = if (userLatLng != null && isInsideRegion(userLatLng.first, userLatLng.second, region)) {
      nodes.minByOrNull { haversineMeters(userLatLng.first, userLatLng.second, it.latitude, it.longitude) }
    } else {
      nodes.find { it.id == region.hubPointId } ?: nodes.firstOrNull()
    }

    val endNode = nodes.find { it.id == destination.id }
      ?: nodes.minByOrNull { haversineMeters(destination.latitude, destination.longitude, it.latitude, it.longitude) }

    if (startNode == null || endNode == null || startNode.id == endNode.id) {
      val hub = nodes.find { it.id == region.hubPointId } ?: startNode
      val sLat = userLatLng?.takeIf { isInsideRegion(it.first, it.second, region) }?.first
        ?: hub?.latitude ?: region.centerLat
      val sLng = userLatLng?.takeIf { isInsideRegion(it.first, it.second, region) }?.second
        ?: hub?.longitude ?: region.centerLng
      val dist = haversineMeters(sLat, sLng, destination.latitude, destination.longitude).coerceAtLeast(45)
      return AccessibleRoute(
        id = "dyn_${destination.id}",
        region = region,
        title = "Itinéraire vers ${destination.name}",
        summary = "Trajet direct accessible calculé pour ${profile.shortLabel}.",
        totalDistanceMeters = dist,
        estimatedMinutes = ((dist / 55.0).roundToInt()).coerceAtLeast(2),
        maxSlopePercent = destination.slopePercent,
        stepFree = destination.stepFree,
        tactileCoveragePercent = if (destination.hasTactilePaving) 100 else 50,
        pathCoordinates = listOf(sLat to sLng, destination.latitude to destination.longitude),
        stepSlopes = listOf(destination.slopePercent),
        steps = listOf(
          RouteStep(
            order = 1,
            instruction = "Dirigez-vous vers ${destination.name} (${destination.address}).",
            streetName = destination.address,
            distanceMeters = dist,
            slopePercent = destination.slopePercent,
            surfaceType = destination.surfaceType,
            hasTactilePaving = destination.hasTactilePaving,
            hasAudioCrosswalk = destination.hasAudioBeacon,
            hasRestBench = destination.hasShadeAndBench,
            accessibilityNote = destination.accessibilityTips,
            latitude = destination.latitude,
            longitude = destination.longitude,
          ),
        ),
        highlightTags = listOf(profile.shortLabel, "Max. ${destination.slopePercent}%"),
        isDynamic = true,
      )
    }

    val distMap = mutableMapOf<String, Double>().withDefault { Double.POSITIVE_INFINITY }
    val prevEdge = mutableMapOf<String, RouteGraphEdge>()
    val visited = mutableSetOf<String>()
    distMap[startNode.id] = 0.0

    val queue = java.util.PriorityQueue<Pair<String, Double>>(compareBy { it.second })
    queue.add(startNode.id to 0.0)

    while (queue.isNotEmpty()) {
      val (currentId, currentCost) = queue.poll() ?: break
      if (!visited.add(currentId)) continue
      if (currentId == endNode.id) break

      edges.filter { it.fromId == currentId }.forEach { edge ->
        val weight = computeAccessibilityEdgeCost(edge, profile, maxSlopePercent)
        val newCost = currentCost + weight
        if (newCost < distMap.getValue(edge.toId)) {
          distMap[edge.toId] = newCost
          prevEdge[edge.toId] = edge
          queue.add(edge.toId to newCost)
        }
      }
    }

    val pathEdges = mutableListOf<RouteGraphEdge>()
    var curr = endNode.id
    while (curr != startNode.id) {
      val edge = prevEdge[curr] ?: break
      pathEdges.add(0, edge)
      curr = edge.fromId
    }

    val nodeById = nodes.associateBy { it.id }
    val coords = mutableListOf<Pair<Double, Double>>()
    if (userLatLng != null && isInsideRegion(userLatLng.first, userLatLng.second, region)) {
      coords.add(userLatLng)
    }
    coords.add(startNode.latitude to startNode.longitude)
    pathEdges.forEach { edge ->
      nodeById[edge.toId]?.let { coords.add(it.latitude to it.longitude) }
    }
    if (coords.lastOrNull() != (destination.latitude to destination.longitude)) {
      coords.add(destination.latitude to destination.longitude)
    }

    val steps = pathEdges.mapIndexed { idx, edge ->
      val toNode = nodeById[edge.toId]
      RouteStep(
        order = idx + 1,
        instruction = "Suivez ${edge.streetName} en direction de ${toNode?.name ?: destination.name}.",
        streetName = edge.streetName,
        distanceMeters = edge.distanceMeters,
        slopePercent = edge.slopePercent,
        surfaceType = edge.surfaceType,
        hasTactilePaving = edge.hasTactilePaving,
        hasAudioCrosswalk = edge.hasAudioCrosswalk,
        hasRestBench = edge.hasRestBench,
        accessibilityNote = edge.tip,
        latitude = toNode?.latitude ?: destination.latitude,
        longitude = toNode?.longitude ?: destination.longitude,
      )
    }

    val totalDist = steps.sumOf { it.distanceMeters }.coerceAtLeast(60)
    val maxSlope = steps.maxOfOrNull { it.slopePercent } ?: destination.slopePercent
    val stepFree = pathEdges.none { it.hasStairs } && destination.stepFree
    val tactilePct = if (steps.isEmpty()) 0 else {
      ((steps.count { it.hasTactilePaving }.toFloat() / steps.size) * 100f).roundToInt()
    }

    return AccessibleRoute(
      id = "dyn_${destination.id}_${profile.name}",
      region = region,
      title = "Itinéraire accessible → ${destination.name}",
      summary = "Optimisé pour ${profile.label} : évite les escaliers et les pentes supérieures à ${maxSlopePercent.toInt()} %.",
      totalDistanceMeters = totalDist,
      estimatedMinutes = ((totalDist / 52.0).roundToInt()).coerceAtLeast(2),
      maxSlopePercent = maxSlope,
      stepFree = stepFree,
      tactileCoveragePercent = tactilePct,
      pathCoordinates = coords.distinct(),
      stepSlopes = steps.map { it.slopePercent }.ifEmpty { listOf(destination.slopePercent) },
      steps = steps,
      highlightTags = buildList {
        add(if (stepFree) "Sans marches" else "Dénivelé signalé")
        add("Max. ${"%.1f".format(maxSlope)} %")
        if (tactilePct >= 50) add("Podotactile $tactilePct %")
      },
      isDynamic = true,
    )
  }

  private fun computeAccessibilityEdgeCost(
    edge: RouteGraphEdge,
    profile: MobilityProfile,
    maxSlopePercent: Float,
  ): Double {
    var cost = edge.distanceMeters.toDouble()
    if (edge.hasStairs) {
      cost += if (profile == MobilityProfile.WHEELCHAIR || profile == MobilityProfile.REDUCED_MOBILITY) 50000.0 else 4000.0
    }
    if (edge.slopePercent > maxSlopePercent) {
      cost += (edge.slopePercent - maxSlopePercent) * 1800.0
    }
    if (edge.surfaceType == SurfaceType.COBBLESTONE) {
      cost += if (profile == MobilityProfile.WHEELCHAIR) 2500.0 else 400.0
    }
    if (profile == MobilityProfile.LOW_VISION) {
      if (edge.hasTactilePaving) cost *= 0.65 else cost += 650.0
      if (edge.hasAudioCrosswalk) cost *= 0.85
    }
    if (profile == MobilityProfile.REDUCED_MOBILITY) {
      if (edge.hasRestBench) cost *= 0.85
      if (edge.slopePercent > 4.0f) cost += 700.0
    }
    return cost
  }

  companion object {
    fun isInsideRegion(lat: Double, lng: Double, region: LourdesRegion): Boolean {
      return lat in region.minLat..region.maxLat && lng in region.minLng..region.maxLng
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
      val r = 6371000.0
      val dLat = Math.toRadians(lat2 - lat1)
      val dLon = Math.toRadians(lon2 - lon1)
      val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
      val c = 2 * atan2(sqrt(a), sqrt(1 - a))
      return (r * c).roundToInt()
    }
  }
}
