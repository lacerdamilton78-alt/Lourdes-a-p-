package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RouteStep
import com.example.ui.LourdesUiState
import com.example.ui.LourdesViewModel
import com.example.ui.components.SlopeProfileChart
import com.example.ui.components.openInExternalGoogleMaps
import com.example.ui.theme.LocalAccessibilityTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutesScreen(
  uiState: LourdesUiState,
  viewModel: LourdesViewModel,
  onOpenOnMap: () -> Unit,
  contentPadding: PaddingValues,
) {
  val context = LocalContext.current
  val colorScheme = MaterialTheme.colorScheme
  val accTokens = LocalAccessibilityTokens.current

  val routesList = buildList {
    uiState.activeRoute?.takeIf { it.isDynamic }?.let { add(it) }
    addAll(uiState.curatedRoutes)
  }

  LazyColumn(
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 20.dp,
      start = 16.dp,
      end = 16.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(145.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_lourdes_banner_1796914455975),
              contentDescription = "Illustration d’une promenade accessible à Lourdes avec bandes podotactiles et rampes",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Surface(
              color = colorScheme.surface.copy(alpha = 0.90f),
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            ) {
              Text(
                text = "${uiState.preferences.selectedRegion.title} • ${uiState.preferences.mobilityProfile.shortLabel}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(16.dp),
          ) {
            Text(
              text = "Itinéraires accessibles & Guide pas à pas",
              style = MaterialTheme.typography.headlineSmall,
              modifier = Modifier.semantics { heading() },
            )
            Text(
              text = "Parcours vérifiés sans escalier, avec pente contrôlée, guidage podotactile et assistance vocale.",
              style = MaterialTheme.typography.bodyMedium,
              color = colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    items(routesList, key = { it.id }) { route ->
      val isActive = uiState.activeRoute?.id == route.id
      ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("route_card_${route.id}"),
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              if (isActive) {
                Surface(
                  color = accTokens.accessibleColor.copy(alpha = 0.16f),
                  contentColor = accTokens.accessibleColor,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = "Itinéraire actif sur la carte",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
              }
              Text(
                text = route.title,
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = "${route.totalDistanceMeters} m • ~${route.estimatedMinutes} min • Podotactile ${route.tactileCoveragePercent} %",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.primary,
              )
            }
            IconButton(
              onClick = { viewModel.speakRouteSummary(route) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Écouter le résumé de l’itinéraire ${route.title}",
                tint = colorScheme.primary,
              )
            }
          }

          Text(
            text = route.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            route.highlightTags.forEach { tag ->
              AssistChip(onClick = {}, label = { Text(tag) })
            }
          }

          SlopeProfileChart(
            slopes = route.stepSlopes,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp)),
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Button(
              onClick = {
                viewModel.selectCuratedRoute(route)
                onOpenOnMap()
              },
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("activate_route_${route.id}"),
            ) {
              Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Voir sur la carte")
            }
            FilledTonalButton(
              onClick = {
                viewModel.selectCuratedRoute(route)
                viewModel.setRouteStepIndex(0)
              },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Guide vocal")
            }
          }

          if (route.steps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Instructions accessibles (${route.steps.size} étapes)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            route.steps.forEachIndexed { idx, step ->
              val isCurrentStep = isActive && uiState.activeRouteStepIndex == idx
              RouteStepItem(
                step = step,
                isCurrentStep = isCurrentStep,
                onSpeakStep = {
                  viewModel.selectCuratedRoute(route)
                  viewModel.setRouteStepIndex(idx)
                },
                onOpenStepInMaps = {
                  openInExternalGoogleMaps(context, step.latitude, step.longitude, step.streetName)
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RouteStepItem(
  step: RouteStep,
  isCurrentStep: Boolean,
  onSpeakStep: () -> Unit,
  onOpenStepInMaps: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val accTokens = LocalAccessibilityTokens.current

  Surface(
    color = if (isCurrentStep) colorScheme.primaryContainer.copy(alpha = 0.7f) else colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border = BorderStroke(
      width = if (isCurrentStep) 1.5.dp else 1.dp,
      color = if (isCurrentStep) colorScheme.primary else colorScheme.outline.copy(alpha = 0.25f),
    ),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Étape ${step.order} • ${step.streetName}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "${step.distanceMeters} m • ${"%.1f".format(step.slopePercent)} %",
          style = MaterialTheme.typography.labelMedium,
          color = if (step.slopePercent <= 3.5f) accTokens.accessibleColor else accTokens.cautionColor,
        )
      }
      Text(
        text = step.instruction,
        style = MaterialTheme.typography.bodyMedium,
      )
      Text(
        text = step.accessibilityNote,
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSurfaceVariant,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (step.hasTactilePaving) {
          Icon(Icons.Filled.Hearing, contentDescription = "Bande podotactile ou balise sonore", modifier = Modifier.size(16.dp), tint = accTokens.tactileColor)
        }
        if (step.hasRestBench) {
          Icon(Icons.Filled.Chair, contentDescription = "Banc de repos disponible", modifier = Modifier.size(16.dp), tint = accTokens.accessibleColor)
        }
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(
          onClick = onSpeakStep,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Écouter", style = MaterialTheme.typography.labelMedium)
        }
        IconButton(
          onClick = onOpenStepInMaps,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.OpenInNew, contentDescription = "Ouvrir l’étape dans Google Maps")
        }
      }
    }
  }
}
