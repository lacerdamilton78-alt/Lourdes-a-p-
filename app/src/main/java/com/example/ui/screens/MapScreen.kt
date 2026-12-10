package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AccessibilityPoint
import com.example.data.model.LourdesRegion
import com.example.data.model.MobilityProfile
import com.example.data.remote.AccessibilityRepository
import com.example.ui.LourdesUiState
import com.example.ui.LourdesViewModel
import com.example.ui.components.AccessibilityBadgePill
import com.example.ui.components.AccessibilityLegendDialog
import com.example.ui.components.AccessibleMapCanvas
import com.example.ui.components.ReportAccessibilityDialog
import com.example.ui.components.openInExternalGoogleMaps
import com.example.ui.theme.LocalAccessibilityTokens

@Composable
fun MapScreen(
  uiState: LourdesUiState,
  viewModel: LourdesViewModel,
  contentPadding: PaddingValues,
) {
  val context = LocalContext.current
  val accTokens = LocalAccessibilityTokens.current
  val colorScheme = MaterialTheme.colorScheme

  var showLegend by remember { mutableStateOf(false) }
  var showReportDialog by remember { mutableStateOf(false) }
  var showPermissionNotice by remember { mutableStateOf(false) }

  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { grants ->
    val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      showPermissionNotice = false
      viewModel.fetchDeviceLocation(context)
    } else {
      showPermissionNotice = true
    }
  }

  fun requestLocationOrCenter() {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    if (fine || coarse) {
      viewModel.fetchDeviceLocation(context)
    } else {
      locationLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
      )
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(bottom = contentPadding.calculateBottomPadding()),
  ) {
    AccessibleMapCanvas(
      region = uiState.preferences.selectedRegion,
      viewport = uiState.viewport,
      points = uiState.filteredPoints,
      selectedPoint = uiState.selectedPoint,
      activeRoute = uiState.activeRoute,
      userLatLng = uiState.userLatLng,
      showOsmTiles = uiState.preferences.showOsmTiles,
      largeTouchTargets = uiState.preferences.largeTouchTargets,
      onSelectPoint = { viewModel.selectPoint(it) },
      onViewportChanged = { lat, lng, zoom -> viewModel.updateViewport(lat, lng, zoom) },
      modifier = Modifier.fillMaxSize(),
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = contentPadding.calculateTopPadding() + 8.dp, start = 12.dp, end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(if (accTokens.highContrast) 2.dp else 1.dp, colorScheme.outline.copy(alpha = 0.4f)),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = uiState.searchQuery,
              onValueChange = { viewModel.onSearchQueryChange(it) },
              placeholder = {
                Text(
                  stringResource(R.string.search_places_hint),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  style = MaterialTheme.typography.bodyMedium,
                )
              },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                  IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Effacer la recherche")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.45f),
                unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.35f),
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("map_search_input"),
            )

            FilledTonalIconButton(
              onClick = { viewModel.setHighContrast(!uiState.preferences.highContrast) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("toggle_high_contrast_map"),
            ) {
              Icon(
                Icons.Filled.Contrast,
                contentDescription = stringResource(R.string.btn_high_contrast),
                tint = if (uiState.preferences.highContrast) colorScheme.primary else colorScheme.onSurfaceVariant,
              )
            }

            FilledTonalIconButton(
              onClick = { viewModel.syncOpenStreetMap() },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("sync_osm_button"),
            ) {
              if (uiState.isSyncingOsm) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
              } else {
                Icon(
                  Icons.Filled.Sync,
                  contentDescription = stringResource(R.string.btn_sync_osm),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
          ) {
            LourdesRegion.entries.forEach { region ->
              val selected = uiState.preferences.selectedRegion == region
              FilterChip(
                selected = selected,
                onClick = { viewModel.selectRegion(region) },
                label = { Text(region.title, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = colorScheme.primary,
                  selectedLabelColor = colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("region_chip_${region.name}"),
              )
            }

            MobilityProfile.entries.forEach { profile ->
              val selected = uiState.preferences.mobilityProfile == profile
              FilterChip(
                selected = selected,
                onClick = { viewModel.setMobilityProfile(profile) },
                leadingIcon = {
                  Icon(
                    Icons.AutoMirrored.Filled.Accessible,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text(profile.shortLabel) },
                modifier = Modifier.testTag("profile_chip_${profile.name}"),
              )
            }
          }
        }
      }

      if (showPermissionNotice) {
        Surface(
          color = colorScheme.secondaryContainer,
          contentColor = colorScheme.onSecondaryContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = stringResource(R.string.location_permission_rationale),
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showPermissionNotice = false }) {
              Icon(Icons.Filled.Close, contentDescription = "Fermer l’avis")
            }
          }
        }
      }

      uiState.locationMessage?.let { locMsg ->
        Surface(
          color = colorScheme.tertiaryContainer.copy(alpha = 0.94f),
          contentColor = colorScheme.onTertiaryContainer,
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text = locMsg,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.End,
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = 12.dp),
    ) {
      val btnSize = if (uiState.preferences.largeTouchTargets) 54.dp else 48.dp
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f)),
        shadowElevation = 5.dp,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(
            onClick = { viewModel.zoomIn() },
            modifier = Modifier
              .size(btnSize)
              .testTag("map_zoom_in"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.btn_zoom_in))
          }
          IconButton(
            onClick = { viewModel.zoomOut() },
            modifier = Modifier
              .size(btnSize)
              .testTag("map_zoom_out"),
          ) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.btn_zoom_out))
          }
        }
      }

      Surface(
        shape = CircleShape,
        color = colorScheme.primary,
        contentColor = colorScheme.onPrimary,
        shadowElevation = 5.dp,
      ) {
        IconButton(
          onClick = { requestLocationOrCenter() },
          modifier = Modifier
            .size(btnSize)
            .testTag("map_my_location"),
        ) {
          Icon(Icons.Filled.MyLocation, contentDescription = stringResource(R.string.btn_my_location))
        }
      }

      Surface(
        shape = CircleShape,
        color = colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
      ) {
        IconButton(
          onClick = { showLegend = true },
          modifier = Modifier
            .size(btnSize)
            .testTag("map_legend_button"),
        ) {
          Icon(Icons.Filled.Info, contentDescription = "Ouvrir la légende accessible de la carte")
        }
      }

      Surface(
        shape = CircleShape,
        color = colorScheme.secondary,
        contentColor = colorScheme.onSecondary,
        shadowElevation = 4.dp,
      ) {
        IconButton(
          onClick = { showReportDialog = true },
          modifier = Modifier
            .size(btnSize)
            .testTag("map_report_button"),
        ) {
          Icon(Icons.Filled.AddLocationAlt, contentDescription = stringResource(R.string.btn_report_point))
        }
      }
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.4f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
          FilledTonalButton(
            onClick = { viewModel.stepPoint(forward = false) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("stepper_prev_point"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
            Text("Précédent", style = MaterialTheme.typography.labelMedium)
          }

          Text(
            text = "${uiState.filteredPoints.size} points sur la carte",
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.onSurface,
          )

          FilledTonalButton(
            onClick = { viewModel.stepPoint(forward = true) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("stepper_next_point"),
          ) {
            Text("Suivant", style = MaterialTheme.typography.labelMedium)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
          }
        }
      }

      AnimatedVisibility(visible = uiState.activeRoute != null) {
        uiState.activeRoute?.let { route ->
          Surface(
            color = colorScheme.primaryContainer,
            contentColor = colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Icon(Icons.Filled.Directions, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = route.title,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${route.totalDistanceMeters} m • ~${route.estimatedMinutes} min • Max. ${"%.1f".format(route.maxSlopePercent)} %",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              IconButton(
                onClick = { viewModel.speakRouteSummary(route) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Écouter le résumé de l’itinéraire")
              }
              IconButton(
                onClick = { viewModel.clearActiveRoute() },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("clear_route_button"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Effacer l’itinéraire")
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = uiState.selectedPoint != null) {
        uiState.selectedPoint?.let { point ->
          SelectedPointBottomCard(
            point = point,
            userLatLng = uiState.userLatLng,
            onDismiss = { viewModel.selectPoint(null, centerMap = false) },
            onSpeak = { viewModel.speakPointDetails(point) },
            onRouteTo = { viewModel.routeToPoint(point) },
            onOpenGoogleMaps = {
              openInExternalGoogleMaps(context, point.latitude, point.longitude, point.name)
            },
          )
        }
      }
    }
  }

  if (showLegend) {
    AccessibilityLegendDialog(onDismiss = { showLegend = false })
  }

  if (showReportDialog) {
    ReportAccessibilityDialog(
      onDismiss = { showReportDialog = false },
      onSubmit = { name, address, cat, level, slope, hasRamp, hasTactile, hasRestroom, tips ->
        viewModel.reportAccessibilityPoint(
          name = name,
          address = address,
          category = cat,
          level = level,
          slopePercent = slope,
          hasRamp = hasRamp,
          hasTactilePaving = hasTactile,
          hasAdaptedRestroom = hasRestroom,
          tips = tips,
        )
        showReportDialog = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedPointBottomCard(
  point: AccessibilityPoint,
  userLatLng: Pair<Double, Double>?,
  onDismiss: () -> Unit,
  onSpeak: () -> Unit,
  onRouteTo: () -> Unit,
  onOpenGoogleMaps: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val distanceMeters = userLatLng?.let { (uLat, uLng) ->
    AccessibilityRepository.haversineMeters(uLat, uLng, point.latitude, point.longitude)
  }

  ElevatedCard(
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("selected_point_card"),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = point.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
          )
          Text(
            text = point.address + (distanceMeters?.let { " • ${it} m" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onSpeak,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("speak_point_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = stringResource(R.string.btn_speak),
            tint = colorScheme.primary,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Fermer la fiche du point")
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AccessibilityBadgePill(level = point.accessibilityLevel)
        Surface(
          color = colorScheme.surfaceVariant,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "Pente ${"%.1f".format(point.slopePercent)} % • ${point.surfaceType.label}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (point.stepFree) AssistChip(onClick = {}, label = { Text("Sans marches") })
        if (point.hasRamp) AssistChip(onClick = {}, label = { Text("Rampe") })
        if (point.hasTactilePaving) AssistChip(onClick = {}, label = { Text("Podotactile") })
        if (point.hasAdaptedRestroom) AssistChip(onClick = {}, label = { Text("Toilettes PMR") })
        if (point.hasElevator) AssistChip(onClick = {}, label = { Text("Ascenseur") })
        if (point.hasAudioBeacon) AssistChip(onClick = {}, label = { Text("Balise sonore") })
      }

      Text(
        text = point.accessibilityTips,
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSurface,
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Button(
          onClick = onRouteTo,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("route_to_point_button"),
        ) {
          Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.btn_route_to), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onOpenGoogleMaps,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("open_external_maps_button"),
        ) {
          Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Maps")
        }
      }
    }
  }
}
