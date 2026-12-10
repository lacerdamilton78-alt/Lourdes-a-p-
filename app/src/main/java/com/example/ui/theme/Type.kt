package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSansFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val AtkinsonHyperlegibleFamily = FontFamily(
  Font(R.font.atkinson_hyperlegible, FontWeight.Normal),
  Font(R.font.atkinson_hyperlegible, FontWeight.Bold),
)

fun buildAppTypography(largeScale: Boolean = false): Typography {
  val mult = if (largeScale) 1.15f else 1.0f
  return Typography(
    displaySmall = TextStyle(
      fontFamily = PlusJakartaSansFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (28 * mult).sp,
      lineHeight = (34 * mult).sp,
      letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = PlusJakartaSansFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (24 * mult).sp,
      lineHeight = (30 * mult).sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = PlusJakartaSansFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (20 * mult).sp,
      lineHeight = (26 * mult).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = PlusJakartaSansFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (19 * mult).sp,
      lineHeight = (25 * mult).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = PlusJakartaSansFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (16 * mult).sp,
      lineHeight = (22 * mult).sp,
    ),
    titleSmall = TextStyle(
      fontFamily = AtkinsonHyperlegibleFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (14 * mult).sp,
      lineHeight = (20 * mult).sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = AtkinsonHyperlegibleFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (16 * mult).sp,
      lineHeight = (24 * mult).sp,
      letterSpacing = 0.2.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = AtkinsonHyperlegibleFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (14 * mult).sp,
      lineHeight = (21 * mult).sp,
      letterSpacing = 0.15.sp,
    ),
    bodySmall = TextStyle(
      fontFamily = AtkinsonHyperlegibleFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (12.5f * mult).sp,
      lineHeight = (18 * mult).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = AtkinsonHyperlegibleFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (14 * mult).sp,
      lineHeight = (20 * mult).sp,
    ),
    labelMedium = TextStyle(
      fontFamily = AtkinsonHyperlegibleFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (12 * mult).sp,
      lineHeight = (16 * mult).sp,
    ),
    labelSmall = TextStyle(
      fontFamily = AtkinsonHyperlegibleFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (11 * mult).sp,
      lineHeight = (15 * mult).sp,
    ),
  )
}

val Typography = buildAppTypography(largeScale = false)
