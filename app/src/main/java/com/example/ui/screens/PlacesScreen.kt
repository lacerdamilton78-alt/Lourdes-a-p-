package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PointCategory
import com.example.data.remote.AccessibilityRepository
import com.example.ui.LourdesUiState
import com.example.ui.LourdesViewModel
import com.example.ui.components.AccessibilityBadgePill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlacesScreen(
  uiState: LourdesUiState,
  viewModel: LourdesViewModel,
  onShowOnMap: () -> Unit,
  contentPadding: PaddingValues,
) {
  val colorScheme = MaterialTheme.colorScheme
  val sortedPoints = if (uiState.userLatLng != null) {
    uiState.filteredPoints.sortedBy { p ->
      AccessibilityRepository.haversineMeters(
        uiState.userLatLng.first,
        uiState.userLatLng.second,
        p.latitude,
        p.longitude,
      )
    }
  } else {
    uiState.filteredPoints
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(
        top = contentPadding.calculateTopPadding() + 10.dp,
        bottom = contentPadding.calculateBottomPadding(),
      ),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(horizontal = 16.dp),
    ) {
      Text(
        text = "Répertoire accessible (${sortedPoints.size})",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
      )
      Text(
        text = "Vue en liste entièrement compatible lecteur d’écran avec filtres par équipement.",
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = { viewModel.onSearchQueryChange(it) },
        placeholder = { Text("Filtrer par nom, rue ou équipement…") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
              Icon(Icons.Filled.Close, contentDescription = "Effacer le filtre")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("places_search_input"),
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
      ) {
        FilterChip(
          selected = uiState.selectedCategory == null,
          onClick = { viewModel.onCategorySelect(null) },
          label = { Text("Tous") },
        )
        PointCategory.entries.forEach { cat ->
          FilterChip(
            selected = uiState.selectedCategory == cat,
            onClick = { viewModel.onCategorySelect(cat) },
            label = { Text(cat.label) },
            modifier = Modifier.testTag("category_chip_${cat.name}"),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (sortedPoints.isEmpty()) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
          .fillMaxSize()
          .padding(32.dp),
      ) {
        Icon(
          Icons.Filled.Place,
          contentDescription = null,
          tint = colorScheme.onSurfaceVariant,
          modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Aucun lieu trouvé avec ce filtre",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "Effacez la recherche ou changez le profil de mobilité pour afficher tous les points.",
          style = MaterialTheme.typography.bodySmall,
          color = colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(sortedPoints, key = { it.id }) { point ->
          val distanceText = uiState.userLatLng?.let { (uLat, uLng) ->
            " • ${AccessibilityRepository.haversineMeters(uLat, uLng, point.latitude, point.longitude)} m"
          }.orEmpty()

          ElevatedCard(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("place_card_${point.id}"),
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
                  )
                  Text(
                    text = "${point.address}$distanceText",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { viewModel.speakPointDetails(point) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Écouter les détails de ${point.name}",
                    tint = colorScheme.primary,
                  )
                }
                if (point.isUserReported) {
                  IconButton(
                    onClick = { viewModel.deleteUserPoint(point.id) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.Filled.Delete,
                      contentDescription = "Supprimer le signalement collaboratif",
                      tint = colorScheme.error,
                    )
                  }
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
                    text = "${"%.1f".format(point.slopePercent)} % • ${point.sourceTag}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }

              Text(
                text = point.description,
                style = MaterialTheme.typography.bodyMedium,
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (point.stepFree) AssistChip(onClick = {}, label = { Text("Sans marches") })
                if (point.hasRamp) AssistChip(onClick = {}, label = { Text("Rampe") })
                if (point.hasTactilePaving) AssistChip(onClick = {}, label = { Text("Podotactile") })
                if (point.hasAdaptedRestroom) AssistChip(onClick = {}, label = { Text("Toilettes PMR") })
                if (point.hasElevator) AssistChip(onClick = {}, label = { Text("Ascenseur") })
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                FilledTonalButton(
                  onClick = {
                    viewModel.selectPoint(point, centerMap = true)
                    onShowOnMap()
                  },
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Voir sur carte")
                }
                Button(
                  onClick = {
                    viewModel.routeToPoint(point)
                    onShowOnMap()
                  },
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Itinéraire")
                }
              }
            }
          }
        }
      }
    }
  }
}
