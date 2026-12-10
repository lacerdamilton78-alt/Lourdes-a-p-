package com.example.data.model

enum class LourdesRegion(
  val title: String,
  val subtitle: String,
  val centerLat: Double,
  val centerLng: Double,
  val defaultZoom: Float,
  val hubPointId: String,
  val minLat: Double,
  val maxLat: Double,
  val minLng: Double,
  val maxLng: Double,
) {
  LOURDES_FRANCE(
    title = "Sanctuaire • FR",
    subtitle = "Lourdes, France",
    centerLat = 43.0975,
    centerLng = -0.0560,
    defaultZoom = 16.3f,
    hubPointId = "fr_esplanade",
    minLat = 43.0935,
    maxLat = 43.1025,
    minLng = -0.0625,
    maxLng = -0.0410,
  ),
  BELO_HORIZONTE(
    title = "Lourdes • BH",
    subtitle = "Belo Horizonte, Brésil",
    centerLat = -19.9306,
    centerLng = -43.9428,
    defaultZoom = 16.0f,
    hubPointId = "bh_basilica",
    minLat = -19.9375,
    maxLat = -19.9220,
    minLng = -43.9515,
    maxLng = -43.9325,
  ),
}

enum class MobilityProfile(
  val label: String,
  val shortLabel: String,
  val description: String,
) {
  ALL(
    label = "Tous les équipements",
    shortLabel = "Tous",
    description = "Affiche tous les points, rampes, bandes podotactiles et obstacles.",
  ),
  WHEELCHAIR(
    label = "Fauteuil roulant",
    shortLabel = "Fauteuil",
    description = "Privilégie les trajets sans marches, les pentes douces et les sanitaires adaptés.",
  ),
  LOW_VISION(
    label = "Basse vision / Tactile",
    shortLabel = "Basse vision",
    description = "Met en avant le guidage podotactile, les feux sonores et la lecture vocale.",
  ),
  REDUCED_MOBILITY(
    label = "Mobilité réduite",
    shortLabel = "Mob. réduite",
    description = "Privilégie les faibles pentes, les bancs de repos et les zones ombragées.",
  ),
}

enum class AccessibilityLevel(val label: String) {
  FULL("Totalement accessible"),
  PARTIAL("Attention / Partiel"),
  BARRIER("Obstacle / À éviter"),
}

enum class PointCategory(val label: String) {
  LANDMARK("Lieu d’intérêt"),
  RAMP("Rampe / Bateaux"),
  TACTILE("Bande tactile / Sonore"),
  RESTROOM("Toilettes adaptées"),
  ELEVATOR("Ascenseur / Plateforme"),
  REST_STOP("Repos / Ombre"),
  BARRIER("Obstacle / Escalier"),
}

enum class SurfaceType(val label: String) {
  SMOOTH_PAVING("Trottoir lisse et nivelé"),
  TACTILE_GUIDANCE("Trottoir avec guidage tactile"),
  GENTLE_RAMP("Rampe accessible"),
  COBBLESTONE("Pavés / surface irrégulière"),
  STAIRS("Escalier / Dénivelé"),
}

data class AccessibilityPoint(
  val id: String,
  val region: LourdesRegion,
  val name: String,
  val address: String,
  val category: PointCategory,
  val accessibilityLevel: AccessibilityLevel,
  val latitude: Double,
  val longitude: Double,
  val slopePercent: Float,
  val surfaceType: SurfaceType,
  val hasRamp: Boolean,
  val hasTactilePaving: Boolean,
  val hasAdaptedRestroom: Boolean,
  val hasAudioBeacon: Boolean,
  val hasElevator: Boolean,
  val hasShadeAndBench: Boolean,
  val stepFree: Boolean,
  val description: String,
  val accessibilityTips: String,
  val isUserReported: Boolean = false,
  val sourceTag: String = "Vérifié",
)

data class StreetSegment(
  val id: String,
  val region: LourdesRegion,
  val streetName: String,
  val points: List<Pair<Double, Double>>,
  val isMainAvenue: Boolean,
  val slopePercent: Float,
  val hasTactilePaving: Boolean,
  val isPedestrianPriority: Boolean = false,
)

data class ParkArea(
  val id: String,
  val region: LourdesRegion,
  val name: String,
  val polygon: List<Pair<Double, Double>>,
  val isWater: Boolean = false,
)

data class RouteGraphNode(
  val id: String,
  val region: LourdesRegion,
  val name: String,
  val latitude: Double,
  val longitude: Double,
)

data class RouteGraphEdge(
  val fromId: String,
  val toId: String,
  val streetName: String,
  val distanceMeters: Int,
  val slopePercent: Float,
  val surfaceType: SurfaceType,
  val hasTactilePaving: Boolean,
  val hasCurbRamps: Boolean,
  val hasAudioCrosswalk: Boolean,
  val hasRestBench: Boolean,
  val hasStairs: Boolean,
  val tip: String,
)

data class RouteStep(
  val order: Int,
  val instruction: String,
  val streetName: String,
  val distanceMeters: Int,
  val slopePercent: Float,
  val surfaceType: SurfaceType,
  val hasTactilePaving: Boolean,
  val hasAudioCrosswalk: Boolean,
  val hasRestBench: Boolean,
  val accessibilityNote: String,
  val latitude: Double,
  val longitude: Double,
)

data class AccessibleRoute(
  val id: String,
  val region: LourdesRegion,
  val title: String,
  val summary: String,
  val totalDistanceMeters: Int,
  val estimatedMinutes: Int,
  val maxSlopePercent: Float,
  val stepFree: Boolean,
  val tactileCoveragePercent: Int,
  val pathCoordinates: List<Pair<Double, Double>>,
  val stepSlopes: List<Float>,
  val steps: List<RouteStep>,
  val highlightTags: List<String>,
  val isDynamic: Boolean = false,
)

data class AccessibilityPreferences(
  val selectedRegion: LourdesRegion = LourdesRegion.LOURDES_FRANCE,
  val mobilityProfile: MobilityProfile = MobilityProfile.WHEELCHAIR,
  val highContrast: Boolean = false,
  val largeTextScale: Boolean = false,
  val largeTouchTargets: Boolean = false,
  val autoSpeakSelection: Boolean = false,
  val showOsmTiles: Boolean = true,
  val maxSlopePercent: Float = 6.0f,
  val darkThemeOverride: Boolean? = null,
)

data class AccessibilityAuditSummary(
  val totalPoints: Int,
  val fullyAccessibleCount: Int,
  val partialCount: Int,
  val barrierCount: Int,
  val tactileCount: Int,
  val adaptedRestroomCount: Int,
  val elevatorCount: Int,
  val stepFreePercent: Int,
  val userReportedCount: Int,
  val osmSyncedCount: Int,
)
