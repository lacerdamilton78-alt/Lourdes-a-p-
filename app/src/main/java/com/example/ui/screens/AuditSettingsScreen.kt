package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.model.LourdesRegion
import com.example.data.model.MobilityProfile
import com.example.ui.LourdesUiState
import com.example.ui.LourdesViewModel
import com.example.ui.theme.LocalAccessibilityTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuditSettingsScreen(
  uiState: LourdesUiState,
  viewModel: LourdesViewModel,
  contentPadding: PaddingValues,
) {
  val colorScheme = MaterialTheme.colorScheme
  val accTokens = LocalAccessibilityTokens.current
  val audit = uiState.auditSummary
  val prefs = uiState.preferences

  LazyColumn(
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp,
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
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          Text(
            text = "Analyse d’accessibilité de la carte",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
          )
          Text(
            text = "Diagnostic en temps réel du réseau cartographié sur ${prefs.selectedRegion.title} et des aides actives.",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            AuditStatTile(
              value = "${audit.stepFreePercent} %",
              label = "Sans marches",
              color = accTokens.accessibleColor,
              modifier = Modifier.weight(1f),
            )
            AuditStatTile(
              value = "${audit.tactileCount}",
              label = "Podotactile",
              color = accTokens.tactileColor,
              modifier = Modifier.weight(1f),
            )
            AuditStatTile(
              value = "${audit.adaptedRestroomCount}",
              label = "Toilettes",
              color = accTokens.infoColor,
              modifier = Modifier.weight(1f),
            )
            AuditStatTile(
              value = "${audit.barrierCount}",
              label = "Obstacles",
              color = accTokens.barrierColor,
              modifier = Modifier.weight(1f),
            )
          }

          LinearProgressIndicator(
            progress = { (audit.stepFreePercent / 100f).coerceIn(0f, 1f) },
            color = accTokens.accessibleColor,
            trackColor = colorScheme.surfaceVariant,
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp),
          )

          Text(
            text = "${audit.totalPoints} points sur la carte (${audit.fullyAccessibleCount} totalement accessibles, ${audit.elevatorCount} ascenseurs, ${audit.osmSyncedCount} via OpenStreetMap, ${audit.userReportedCount} collaboratifs).",
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
          )

          Button(
            onClick = { viewModel.syncOpenStreetMap() },
            enabled = !uiState.isSyncingOsm,
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("audit_sync_osm_button"),
          ) {
            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (uiState.isSyncingOsm) "Synchronisation OpenStreetMap…" else "Synchroniser les points OpenStreetMap")
          }
        }
      }
    }

    item {
      ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          Text(
            text = "Améliorations d’accessibilité appliquées à la carte",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )
          ImprovementRow(
            title = "Marqueurs sémantiques & TalkBack (≥ 48 dp)",
            detail = "Chaque repère est un bouton accessible avec description vocale complète (pente, bande podotactile, toilettes PMR) et navigation Précédent/Suivant sans glisser le doigt.",
          )
          ImprovementRow(
            title = "Formes + Couleurs sûres (Daltonisme & WCAG AAA)",
            detail = "Les obstacles utilisent des formes octogonales et lignes pointillées ; les accès conformes utilisent des cercles/carrés et un mode Contraste Élevé dédié.",
          )
          ImprovementRow(
            title = "Calcul d’itinéraire pondéré par pente et profil",
            detail = "L’algorithme Dijkstra écarte les escaliers et pentes au-delà du seuil choisi, en privilégiant le guidage tactile ou les bancs de repos.",
          )
          ImprovementRow(
            title = "Typographie Atkinson Hyperlegible & Synthèse vocale",
            detail = "Police conçue pour la basse vision associée à la lecture vocale en français des lieux, alertes et étapes de marche.",
          )
        }
      }
    }

    item {
      ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          Text(
            text = "Préférences d’accessibilité",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )

          Text("Zone de la carte", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LourdesRegion.entries.forEach { region ->
              FilterChip(
                selected = prefs.selectedRegion == region,
                onClick = { viewModel.selectRegion(region) },
                label = { Text(region.title) },
              )
            }
          }

          Text("Profil de mobilité par défaut", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MobilityProfile.entries.forEach { profile ->
              FilterChip(
                selected = prefs.mobilityProfile == profile,
                onClick = { viewModel.setMobilityProfile(profile) },
                label = { Text(profile.label) },
              )
            }
          }

          HorizontalDivider()

          PreferenceToggleRow(
            title = "Mode Contraste Élevé (WCAG AAA)",
            subtitle = "Renforce le contraste des rues, marqueurs, bordures et textes sur la carte.",
            checked = prefs.highContrast,
            testTag = "pref_high_contrast",
            onCheckedChange = { viewModel.setHighContrast(it) },
          )
          PreferenceToggleRow(
            title = "Police agrandie (+15 %)",
            subtitle = "Agrandit les textes de la carte, des fiches et des instructions.",
            checked = prefs.largeTextScale,
            testTag = "pref_large_text",
            onCheckedChange = { viewModel.setLargeTextScale(it) },
          )
          PreferenceToggleRow(
            title = "Zones tactiles élargies (56 dp)",
            subtitle = "Facilite l’appui précis sur les repères et boutons de la carte.",
            checked = prefs.largeTouchTargets,
            testTag = "pref_large_targets",
            onCheckedChange = { viewModel.setLargeTouchTargets(it) },
          )
          PreferenceToggleRow(
            title = "Lecture vocale automatique (TTS)",
            subtitle = "Lit à voix haute lors de la sélection d’un point ou du calcul d’un trajet.",
            checked = prefs.autoSpeakSelection,
            testTag = "pref_auto_speak",
            onCheckedChange = { viewModel.setAutoSpeakSelection(it) },
          )
          PreferenceToggleRow(
            title = "Fond de carte OpenStreetMap (En ligne)",
            subtitle = "Affiche les tuiles de rues réelles sous la couche vectorielle accessible.",
            checked = prefs.showOsmTiles,
            testTag = "pref_osm_tiles",
            onCheckedChange = { viewModel.setShowOsmTiles(it) },
          )

          HorizontalDivider()

          Text(
            text = "Pente maximale tolérée : ${prefs.maxSlopePercent.toInt()} %",
            style = MaterialTheme.typography.labelLarge,
          )
          Slider(
            value = prefs.maxSlopePercent,
            onValueChange = { viewModel.setMaxSlopePercent(it) },
            valueRange = 3f..12f,
            steps = 8,
          )
          Text(
            text = "Les normes d’accessibilité recommandent jusqu’à 5 % pour un cheminement plat et 8 % pour une rampe.",
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
          )

          Text("Apparence", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = prefs.darkThemeOverride == null,
              onClick = { viewModel.setDarkThemeOverride(null) },
              label = { Text("Système") },
            )
            FilterChip(
              selected = prefs.darkThemeOverride == false,
              onClick = { viewModel.setDarkThemeOverride(false) },
              label = { Text("Clair") },
            )
            FilterChip(
              selected = prefs.darkThemeOverride == true,
              onClick = { viewModel.setDarkThemeOverride(true) },
              label = { Text("Sombre") },
            )
          }

          Button(
            onClick = {
              viewModel.speakText(
                "Test du guide vocal Lourdes à Pied. Il y a actuellement ${audit.fullyAccessibleCount} lieux totalement accessibles et ${audit.barrierCount} obstacles signalés dans ${prefs.selectedRegion.title}.",
              )
            },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("test_tts_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tester le guide vocal")
          }
        }
      }
    }
  }
}

@Composable
private fun AuditStatTile(
  value: String,
  label: String,
  color: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = color.copy(alpha = 0.13f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = color,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun ImprovementRow(title: String, detail: String) {
  val accTokens = LocalAccessibilityTokens.current
  Row(verticalAlignment = Alignment.Top) {
    Icon(
      Icons.Filled.CheckCircle,
      contentDescription = null,
      tint = accTokens.accessibleColor,
      modifier = Modifier
        .padding(top = 2.dp)
        .size(18.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(
        detail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PreferenceToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag(testTag),
    )
  }
}
