package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessibilityLevel
import com.example.data.model.PointCategory
import com.example.ui.theme.LocalAccessibilityTokens

fun openInExternalGoogleMaps(context: Context, lat: Double, lng: Double, label: String) {
  val encoded = Uri.encode(label)
  val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
  val intent = Intent(Intent.ACTION_VIEW, geoUri)
  runCatching {
    context.startActivity(intent)
  }.onFailure {
    val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
  }
}

@Composable
fun AccessibilityBadgePill(
  level: AccessibilityLevel,
  modifier: Modifier = Modifier,
) {
  val accTokens = LocalAccessibilityTokens.current
  val (color, icon) = when (level) {
    AccessibilityLevel.FULL -> accTokens.accessibleColor to Icons.Filled.CheckCircle
    AccessibilityLevel.PARTIAL -> accTokens.cautionColor to Icons.Filled.Info
    AccessibilityLevel.BARRIER -> accTokens.barrierColor to Icons.Filled.Warning
  }

  Surface(
    color = color.copy(alpha = 0.14f),
    contentColor = color,
    border = BorderStroke(1.dp, color),
    shape = RoundedCornerShape(50),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = level.label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun SlopeProfileChart(
  slopes: List<Float>,
  modifier: Modifier = Modifier,
) {
  val accTokens = LocalAccessibilityTokens.current
  val colorScheme = MaterialTheme.colorScheme
  val safeSlopes = if (slopes.size >= 2) slopes else listOf(slopes.firstOrNull() ?: 2.0f, slopes.firstOrNull() ?: 2.0f)

  Column(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Profil de pente du trajet",
        style = MaterialTheme.typography.labelLarge,
        color = colorScheme.onSurface,
      )
      val maxVal = safeSlopes.maxOrNull() ?: 0f
      Text(
        text = "Max. ${"%.1f".format(maxVal)} %",
        style = MaterialTheme.typography.labelMedium,
        color = if (maxVal <= 4f) accTokens.accessibleColor else if (maxVal <= 6.5f) accTokens.cautionColor else accTokens.barrierColor,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(64.dp),
    ) {
      val maxScale = (safeSlopes.maxOrNull() ?: 6f).coerceAtLeast(8f)
      val w = size.width
      val h = size.height
      val stepX = w / (safeSlopes.size - 1).coerceAtLeast(1)

      val thresholdY = h - (5f / maxScale) * (h - 12.dp.toPx()) - 6.dp.toPx()
      drawLine(
        color = accTokens.cautionColor.copy(alpha = 0.45f),
        start = Offset(0f, thresholdY),
        end = Offset(w, thresholdY),
        strokeWidth = 1.5.dp.toPx(),
      )

      val strokePath = Path()
      val fillPath = Path()
      safeSlopes.forEachIndexed { idx, s ->
        val x = idx * stepX
        val y = h - (s / maxScale) * (h - 12.dp.toPx()) - 6.dp.toPx()
        if (idx == 0) {
          strokePath.moveTo(x, y)
          fillPath.moveTo(x, h)
          fillPath.lineTo(x, y)
        } else {
          strokePath.lineTo(x, y)
          fillPath.lineTo(x, y)
        }
        if (idx == safeSlopes.lastIndex) {
          fillPath.lineTo(x, h)
          fillPath.close()
        }
      }

      drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
          colors = listOf(
            accTokens.accessibleColor.copy(alpha = 0.35f),
            Color.Transparent,
          ),
        ),
      )
      drawPath(
        path = strokePath,
        color = accTokens.accessibleColor,
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      safeSlopes.forEachIndexed { idx, s ->
        val x = idx * stepX
        val y = h - (s / maxScale) * (h - 12.dp.toPx()) - 6.dp.toPx()
        val dotColor = when {
          s <= 3.5f -> accTokens.accessibleColor
          s <= 6.0f -> accTokens.cautionColor
          else -> accTokens.barrierColor
        }
        drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(x, y))
        drawCircle(color = dotColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
      }
    }
    Text(
      text = "Ligne de référence : 5 % (seuil cheminement accessible)",
      style = MaterialTheme.typography.labelSmall,
      color = colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun AccessibilityLegendDialog(onDismiss: () -> Unit) {
  val accTokens = LocalAccessibilityTokens.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Légende accessible de la carte") },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      ) {
        LegendRow(
          color = accTokens.accessibleColor,
          title = "Cercle / Carré Vert • Totalement accessible",
          desc = "Accès sans marches, pente douce et passage dégagé.",
        )
        LegendRow(
          color = accTokens.tactileColor,
          title = "Ligne dorée pointillée & Icône oreille",
          desc = "Trottoir équipé de bande podotactile et/ou feu sonore.",
        )
        LegendRow(
          color = accTokens.infoColor,
          title = "Repère Bleu • Toilettes adaptées / Ascenseur",
          desc = "Équipement assisté avec barres d’appui, ascenseur ou cabine PMR.",
        )
        LegendRow(
          color = accTokens.cautionColor,
          title = "Pointillé Ambre • Attention (3,5 % à 6 %)",
          desc = "Pente modérée ou affluence importante ; prudence recommandée.",
        )
        LegendRow(
          color = accTokens.barrierColor,
          title = "Octogone Rouge • Obstacle / Escalier (> 6 %)",
          desc = "Tronçon avec marches, pavés instables ou forte pente évité par l’itinéraire.",
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("close_legend_button"),
      ) {
        Text("Compris")
      }
    },
  )
}

@Composable
private fun LegendRow(color: Color, title: String, desc: String) {
  Row(verticalAlignment = Alignment.Top) {
    Surface(
      color = color,
      shape = RoundedCornerShape(6.dp),
      modifier = Modifier
        .padding(top = 3.dp)
        .size(14.dp),
    ) {}
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportAccessibilityDialog(
  onDismiss: () -> Unit,
  onSubmit: (
    name: String,
    address: String,
    category: PointCategory,
    level: AccessibilityLevel,
    slopePercent: Float,
    hasRamp: Boolean,
    hasTactilePaving: Boolean,
    hasAdaptedRestroom: Boolean,
    tips: String,
  ) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(PointCategory.RAMP) }
  var level by remember { mutableStateOf(AccessibilityLevel.FULL) }
  var slope by remember { mutableFloatStateOf(3.0f) }
  var hasRamp by remember { mutableStateOf(true) }
  var hasTactile by remember { mutableStateOf(false) }
  var hasRestroom by remember { mutableStateOf(false) }
  var tips by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.AutoMirrored.Filled.Accessible, contentDescription = null) },
    title = { Text("Contribuer à la carte accessible") },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      ) {
        Text(
          "Le point sera ajouté au centre actuel de la carte et enregistré localement.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Nom du lieu ou de l’obstacle") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("report_name_input"),
        )
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text("Repère / Rue") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Type de signalement", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            PointCategory.RAMP,
            PointCategory.TACTILE,
            PointCategory.RESTROOM,
            PointCategory.ELEVATOR,
            PointCategory.BARRIER,
          ).forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = {
                category = cat
                if (cat == PointCategory.BARRIER) {
                  level = AccessibilityLevel.BARRIER
                  hasRamp = false
                  slope = 8.5f
                } else {
                  level = AccessibilityLevel.FULL
                }
              },
              label = { Text(cat.label) },
            )
          }
        }
        Text(
          "Pente estimée : ${"%.1f".format(slope)} %",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = slope,
          onValueChange = { slope = it },
          valueRange = 0f..15f,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = hasRamp, onCheckedChange = { hasRamp = it })
          Text("Dispose d’une rampe / bateau piéton", style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = hasTactile, onCheckedChange = { hasTactile = it })
          Text("Dispose de bandes podotactiles", style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = hasRestroom, onCheckedChange = { hasRestroom = it })
          Text("Toilettes adaptées sur place", style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
          value = tips,
          onValueChange = { tips = it },
          label = { Text("Conseil d’accessibilité") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        enabled = name.isNotBlank(),
        onClick = {
          onSubmit(name, address, category, level, slope, hasRamp, hasTactile, hasRestroom, tips)
        },
        modifier = Modifier.testTag("submit_report_button"),
      ) {
        Text("Enregistrer sur la carte")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}
