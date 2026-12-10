package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.LourdesSeedData
import com.example.data.local.PreferencesRepository
import com.example.data.model.AccessibilityAuditSummary
import com.example.data.model.AccessibilityLevel
import com.example.data.model.AccessibilityPoint
import com.example.data.model.AccessibilityPreferences
import com.example.data.model.AccessibleRoute
import com.example.data.model.LourdesRegion
import com.example.data.model.MobilityProfile
import com.example.data.model.PointCategory
import com.example.data.model.SurfaceType
import com.example.data.remote.AccessibilityRepository
import com.example.util.AccessibilityVoiceHelper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MapViewportState(
  val centerLat: Double = LourdesRegion.LOURDES_FRANCE.centerLat,
  val centerLng: Double = LourdesRegion.LOURDES_FRANCE.centerLng,
  val zoom: Float = LourdesRegion.LOURDES_FRANCE.defaultZoom,
)

data class LourdesUiState(
  val preferences: AccessibilityPreferences = AccessibilityPreferences(),
  val allPoints: List<AccessibilityPoint> = emptyList(),
  val filteredPoints: List<AccessibilityPoint> = emptyList(),
  val selectedPoint: AccessibilityPoint? = null,
  val curatedRoutes: List<AccessibleRoute> = emptyList(),
  val activeRoute: AccessibleRoute? = null,
  val activeRouteStepIndex: Int = 0,
  val viewport: MapViewportState = MapViewportState(),
  val searchQuery: String = "",
  val selectedCategory: PointCategory? = null,
  val userLatLng: Pair<Double, Double>? = null,
  val locationMessage: String? = null,
  val isSyncingOsm: Boolean = false,
  val statusMessage: String? = null,
  val auditSummary: AccessibilityAuditSummary = AccessibilityAuditSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
)

class LourdesViewModel(application: Application) : AndroidViewModel(application) {
  private val db = AppDatabase.getInstance(application)
  private val repository = AccessibilityRepository(db.accessibilityPointDao())
  private val prefsRepo = PreferencesRepository(application)
  private val voiceHelper = AccessibilityVoiceHelper(application)

  private val searchQuery = MutableStateFlow("")
  private val selectedCategory = MutableStateFlow<PointCategory?>(null)
  private val selectedPointId = MutableStateFlow<String?>(null)
  private val activeRoute = MutableStateFlow<AccessibleRoute?>(null)
  private val activeRouteStepIndex = MutableStateFlow(0)
  private val viewport = MutableStateFlow(MapViewportState())
  private val userLatLng = MutableStateFlow<Pair<Double, Double>?>(null)
  private val locationMessage = MutableStateFlow<String?>(null)
  private val isSyncingOsm = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  private val pointsForRegion = prefsRepo.preferences
    .flatMapLatest { prefs -> repository.observePoints(prefs.selectedRegion) }

  private val baseState = combine(
    prefsRepo.preferences,
    pointsForRegion,
    searchQuery,
    selectedCategory,
    selectedPointId,
  ) { prefs, points, query, category, selId ->
    val filtered = filterPoints(points, query, category, prefs.mobilityProfile)
    val selected = points.find { it.id == selId }
    BaseSlice(prefs, points, filtered, selected, query, category)
  }

  private val navSlice = combine(
    activeRoute,
    activeRouteStepIndex,
    viewport,
    userLatLng,
    locationMessage,
  ) { route, stepIdx, vp, gps, locMsg ->
    NavSlice(route, stepIdx, vp, gps, locMsg)
  }

  val uiState: StateFlow<LourdesUiState> = combine(
    baseState,
    navSlice,
    isSyncingOsm,
    statusMessage,
  ) { base, nav, syncing, msg ->
    val curated = LourdesSeedData.curatedRoutes.filter { it.region == base.prefs.selectedRegion }
    LourdesUiState(
      preferences = base.prefs,
      allPoints = base.allPoints,
      filteredPoints = base.filteredPoints,
      selectedPoint = base.selectedPoint,
      curatedRoutes = curated,
      activeRoute = nav.activeRoute,
      activeRouteStepIndex = nav.activeRouteStepIndex,
      viewport = nav.viewport,
      searchQuery = base.searchQuery,
      selectedCategory = base.selectedCategory,
      userLatLng = nav.userLatLng,
      locationMessage = nav.locationMessage,
      isSyncingOsm = syncing,
      statusMessage = msg,
      auditSummary = repository.computeAuditSummary(base.allPoints),
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = LourdesUiState(),
  )

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
    }
    viewModelScope.launch {
      prefsRepo.preferences.collect { prefs ->
        val currentRegion = prefs.selectedRegion
        if (!AccessibilityRepository.isInsideRegion(viewport.value.centerLat, viewport.value.centerLng, currentRegion)) {
          viewport.value = MapViewportState(
            centerLat = currentRegion.centerLat,
            centerLng = currentRegion.centerLng,
            zoom = currentRegion.defaultZoom,
          )
        }
      }
    }
  }

  private fun filterPoints(
    points: List<AccessibilityPoint>,
    query: String,
    category: PointCategory?,
    profile: MobilityProfile,
  ): List<AccessibilityPoint> {
    return points.filter { p ->
      val matchesQuery = query.isBlank() ||
        p.name.contains(query, ignoreCase = true) ||
        p.address.contains(query, ignoreCase = true) ||
        p.description.contains(query, ignoreCase = true)
      val matchesCat = category == null || p.category == category
      val matchesProfile = when (profile) {
        MobilityProfile.ALL -> true
        MobilityProfile.WHEELCHAIR -> true
        MobilityProfile.LOW_VISION -> p.hasTactilePaving || p.hasAudioBeacon || p.category == PointCategory.BARRIER || p.category == PointCategory.LANDMARK
        MobilityProfile.REDUCED_MOBILITY -> p.slopePercent <= 4.5f || p.hasShadeAndBench || p.hasElevator || p.category == PointCategory.BARRIER
      }
      matchesQuery && matchesCat && matchesProfile
    }
  }

  fun selectRegion(region: LourdesRegion) {
    viewModelScope.launch {
      prefsRepo.setSelectedRegion(region)
      selectedPointId.value = null
      activeRoute.value = null
      activeRouteStepIndex.value = 0
      viewport.value = MapViewportState(region.centerLat, region.centerLng, region.defaultZoom)
      statusMessage.value = "Carte centrée sur ${region.title} (${region.subtitle})"
    }
  }

  fun setMobilityProfile(profile: MobilityProfile) {
    viewModelScope.launch {
      prefsRepo.setMobilityProfile(profile)
      val currentSelected = uiState.value.selectedPoint
      if (currentSelected != null && uiState.value.activeRoute?.isDynamic == true) {
        routeToPoint(currentSelected)
      }
    }
  }

  fun setHighContrast(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setHighContrast(enabled) }
  }

  fun setLargeTextScale(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setLargeTextScale(enabled) }
  }

  fun setLargeTouchTargets(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setLargeTouchTargets(enabled) }
  }

  fun setAutoSpeakSelection(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAutoSpeakSelection(enabled) }
  }

  fun setShowOsmTiles(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setShowOsmTiles(enabled) }
  }

  fun setMaxSlopePercent(slope: Float) {
    viewModelScope.launch { prefsRepo.setMaxSlopePercent(slope) }
  }

  fun setDarkThemeOverride(override: Boolean?) {
    viewModelScope.launch { prefsRepo.setDarkThemeOverride(override) }
  }

  fun onSearchQueryChange(query: String) {
    searchQuery.value = query
  }

  fun onCategorySelect(category: PointCategory?) {
    selectedCategory.value = if (selectedCategory.value == category) null else category
  }

  fun selectPoint(point: AccessibilityPoint?, centerMap: Boolean = true) {
    selectedPointId.value = point?.id
    if (point != null && centerMap) {
      viewport.update { it.copy(centerLat = point.latitude, centerLng = point.longitude) }
    }
    if (point != null && uiState.value.preferences.autoSpeakSelection) {
      speakPointDetails(point)
    }
  }

  fun stepPoint(forward: Boolean) {
    val list = uiState.value.filteredPoints.sortedBy { it.longitude }
    if (list.isEmpty()) return
    val currentIdx = list.indexOfFirst { it.id == selectedPointId.value }
    val nextIdx = when {
      currentIdx == -1 -> 0
      forward -> (currentIdx + 1) % list.size
      else -> (currentIdx - 1 + list.size) % list.size
    }
    val nextPoint = list[nextIdx]
    selectPoint(nextPoint, centerMap = true)
    speakPointDetails(nextPoint)
  }

  fun zoomIn() {
    viewport.update { it.copy(zoom = (it.zoom + 0.6f).coerceIn(14.5f, 18.5f)) }
  }

  fun zoomOut() {
    viewport.update { it.copy(zoom = (it.zoom - 0.6f).coerceIn(14.5f, 18.5f)) }
  }

  fun updateViewport(newLat: Double, newLng: Double, newZoom: Float) {
    val region = uiState.value.preferences.selectedRegion
    viewport.value = MapViewportState(
      centerLat = newLat.coerceIn(region.minLat - 0.005, region.maxLat + 0.005),
      centerLng = newLng.coerceIn(region.minLng - 0.005, region.maxLng + 0.005),
      zoom = newZoom.coerceIn(14.5f, 18.5f),
    )
  }

  fun routeToPoint(point: AccessibilityPoint) {
    val prefs = uiState.value.preferences
    val route = repository.buildAccessibleRouteToPoint(
      region = prefs.selectedRegion,
      destination = point,
      profile = prefs.mobilityProfile,
      maxSlopePercent = prefs.maxSlopePercent,
      userLatLng = userLatLng.value,
    )
    activeRoute.value = route
    activeRouteStepIndex.value = 0
    selectedPointId.value = point.id
    viewport.update {
      it.copy(centerLat = point.latitude, centerLng = point.longitude, zoom = 16.0f)
    }
    if (prefs.autoSpeakSelection) {
      speakRouteSummary(route)
    }
  }

  fun selectCuratedRoute(route: AccessibleRoute) {
    activeRoute.value = route
    activeRouteStepIndex.value = 0
    val mid = route.pathCoordinates.getOrNull(route.pathCoordinates.size / 2)
    if (mid != null) {
      viewport.value = MapViewportState(mid.first, mid.second, 15.8f)
    }
  }

  fun clearActiveRoute() {
    activeRoute.value = null
    activeRouteStepIndex.value = 0
  }

  fun setRouteStepIndex(index: Int) {
    val route = activeRoute.value ?: return
    if (index in route.steps.indices) {
      activeRouteStepIndex.value = index
      val step = route.steps[index]
      viewport.update { it.copy(centerLat = step.latitude, centerLng = step.longitude) }
      voiceHelper.speak("Étape ${step.order} : ${step.instruction}. Pente de ${"%.1f".format(step.slopePercent)} pour cent. ${step.accessibilityNote}")
    }
  }

  fun speakPointDetails(point: AccessibilityPoint) {
    val distText = userLatLng.value?.let { (uLat, uLng) ->
      val d = AccessibilityRepository.haversineMeters(uLat, uLng, point.latitude, point.longitude)
      "Distance approximative de $d mètres."
    }.orEmpty()

    val flags = buildList {
      if (point.stepFree) add("sans marches") else add("attention aux marches ou dénivelé")
      if (point.hasRamp) add("rampe présente")
      if (point.hasTactilePaving) add("avec guidage podotactile")
      if (point.hasAdaptedRestroom) add("toilettes adaptées")
      if (point.hasElevator) add("ascenseur disponible")
    }.joinToString(", ")

    val text = "${point.name}. ${point.accessibilityLevel.label}. Pente de ${"%.1f".format(point.slopePercent)} pour cent. $flags. $distText ${point.accessibilityTips}"
    voiceHelper.speak(text)
  }

  fun speakRouteSummary(route: AccessibleRoute) {
    val text = "${route.title}. Distance de ${route.totalDistanceMeters} mètres, environ ${route.estimatedMinutes} minutes. " +
      "Pente maximale de ${"%.1f".format(route.maxSlopePercent)} pour cent. ${route.summary}"
    voiceHelper.speak(text)
  }

  fun speakText(text: String) {
    voiceHelper.speak(text)
  }

  fun syncOpenStreetMap() {
    if (isSyncingOsm.value) return
    val region = uiState.value.preferences.selectedRegion
    viewModelScope.launch {
      isSyncingOsm.value = true
      val result = repository.syncOsmAccessibilityNodes(region)
      isSyncingOsm.value = false
      result.onSuccess { count ->
        statusMessage.value = if (count > 0) {
          "$count points accessibles synchronisés depuis OpenStreetMap (${region.title})."
        } else {
          "La carte est déjà à jour avec les données vérifiées de ${region.title}."
        }
      }.onFailure {
        statusMessage.value = "Connexion Overpass API indisponible ; affichage de la base locale vérifiée."
      }
    }
  }

  fun reportAccessibilityPoint(
    name: String,
    address: String,
    category: PointCategory,
    level: AccessibilityLevel,
    slopePercent: Float,
    hasRamp: Boolean,
    hasTactilePaving: Boolean,
    hasAdaptedRestroom: Boolean,
    tips: String,
  ) {
    val region = uiState.value.preferences.selectedRegion
    val vp = viewport.value
    val lat = if (AccessibilityRepository.isInsideRegion(vp.centerLat, vp.centerLng, region)) {
      vp.centerLat
    } else {
      region.centerLat
    }
    val lng = if (AccessibilityRepository.isInsideRegion(vp.centerLat, vp.centerLng, region)) {
      vp.centerLng
    } else {
      region.centerLng
    }

    val newPoint = AccessibilityPoint(
      id = "user_${UUID.randomUUID().toString().take(8)}",
      region = region,
      name = name.trim(),
      address = address.trim().ifBlank { "${region.title} (centre de la carte)" },
      category = category,
      accessibilityLevel = level,
      latitude = lat,
      longitude = lng,
      slopePercent = slopePercent,
      surfaceType = when {
        level == AccessibilityLevel.BARRIER -> SurfaceType.COBBLESTONE
        hasTactilePaving -> SurfaceType.TACTILE_GUIDANCE
        hasRamp -> SurfaceType.GENTLE_RAMP
        else -> SurfaceType.SMOOTH_PAVING
      },
      hasRamp = hasRamp,
      hasTactilePaving = hasTactilePaving,
      hasAdaptedRestroom = hasAdaptedRestroom,
      hasAudioBeacon = false,
      hasElevator = category == PointCategory.ELEVATOR,
      hasShadeAndBench = category == PointCategory.REST_STOP,
      stepFree = level != AccessibilityLevel.BARRIER,
      description = "Signalement collaboratif ajouté sur la carte pour améliorer l’accessibilité locale.",
      accessibilityTips = tips.trim().ifBlank { "Vérifiez l’état du trottoir lors de votre passage." },
      isUserReported = true,
      sourceTag = "Collaboratif",
    )

    viewModelScope.launch {
      repository.addUserPoint(newPoint)
      selectedPointId.value = newPoint.id
      statusMessage.value = "Point « ${newPoint.name} » ajouté à la carte accessible."
    }
  }

  fun deleteUserPoint(id: String) {
    viewModelScope.launch {
      repository.deleteUserPoint(id)
      if (selectedPointId.value == id) selectedPointId.value = null
      statusMessage.value = "Point collaboratif supprimé."
    }
  }

  fun clearStatusMessage() {
    statusMessage.value = null
  }

  @SuppressLint("MissingPermission")
  fun fetchDeviceLocation(context: Context) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    val tokenSource = CancellationTokenSource()
    client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
      .addOnSuccessListener { location ->
        if (location != null) {
          val lat = location.latitude
          val lng = location.longitude
          userLatLng.value = lat to lng
          val region = uiState.value.preferences.selectedRegion
          if (AccessibilityRepository.isInsideRegion(lat, lng, region)) {
            viewport.update { it.copy(centerLat = lat, centerLng = lng, zoom = 16.5f) }
            locationMessage.value = "GPS actif dans ${region.title}."
          } else {
            val distKm = AccessibilityRepository.haversineMeters(lat, lng, region.centerLat, region.centerLng) / 1000
            locationMessage.value = "GPS actif (vous êtes à $distKm km de ${region.title}). Carte maintenue sur la zone."
          }
        } else {
          locationMessage.value = "Signal GPS indisponible pour le moment ; carte centrée sur Lourdes."
        }
      }
      .addOnFailureListener {
        locationMessage.value = "Impossible d’obtenir la position GPS actuellement."
      }
  }

  override fun onCleared() {
    super.onCleared()
    voiceHelper.shutdown()
  }

  private data class BaseSlice(
    val prefs: AccessibilityPreferences,
    val allPoints: List<AccessibilityPoint>,
    val filteredPoints: List<AccessibilityPoint>,
    val selectedPoint: AccessibilityPoint?,
    val searchQuery: String,
    val selectedCategory: PointCategory?,
  )

  private data class NavSlice(
    val activeRoute: AccessibleRoute?,
    val activeRouteStepIndex: Int,
    val viewport: MapViewportState,
    val userLatLng: Pair<Double, Double>?,
    val locationMessage: String?,
  )
}
