package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.data.model.AccessibilityLevel
import com.example.data.model.AccessibilityPoint
import com.example.data.model.LourdesRegion
import com.example.data.model.PointCategory
import com.example.data.model.SurfaceType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "accessibility_points")
data class AccessibilityPointEntity(
  @PrimaryKey val id: String,
  val regionName: String,
  val name: String,
  val address: String,
  val categoryName: String,
  val accessibilityLevelName: String,
  val latitude: Double,
  val longitude: Double,
  val slopePercent: Float,
  val surfaceTypeName: String,
  val hasRamp: Boolean,
  val hasTactilePaving: Boolean,
  val hasAdaptedRestroom: Boolean,
  val hasAudioBeacon: Boolean,
  val hasElevator: Boolean,
  val hasShadeAndBench: Boolean,
  val stepFree: Boolean,
  val description: String,
  val accessibilityTips: String,
  val isUserReported: Boolean,
  val sourceTag: String,
) {
  fun toDomain(): AccessibilityPoint {
    val region = runCatching { LourdesRegion.valueOf(regionName) }
      .getOrDefault(LourdesRegion.BELO_HORIZONTE)
    val category = runCatching { PointCategory.valueOf(categoryName) }
      .getOrDefault(PointCategory.LANDMARK)
    val level = runCatching { AccessibilityLevel.valueOf(accessibilityLevelName) }
      .getOrDefault(AccessibilityLevel.PARTIAL)
    val surface = runCatching { SurfaceType.valueOf(surfaceTypeName) }
      .getOrDefault(SurfaceType.SMOOTH_PAVING)

    return AccessibilityPoint(
      id = id,
      region = region,
      name = name,
      address = address,
      category = category,
      accessibilityLevel = level,
      latitude = latitude,
      longitude = longitude,
      slopePercent = slopePercent,
      surfaceType = surface,
      hasRamp = hasRamp,
      hasTactilePaving = hasTactilePaving,
      hasAdaptedRestroom = hasAdaptedRestroom,
      hasAudioBeacon = hasAudioBeacon,
      hasElevator = hasElevator,
      hasShadeAndBench = hasShadeAndBench,
      stepFree = stepFree,
      description = description,
      accessibilityTips = accessibilityTips,
      isUserReported = isUserReported,
      sourceTag = sourceTag,
    )
  }

  companion object {
    fun fromDomain(point: AccessibilityPoint): AccessibilityPointEntity =
      AccessibilityPointEntity(
        id = point.id,
        regionName = point.region.name,
        name = point.name,
        address = point.address,
        categoryName = point.category.name,
        accessibilityLevelName = point.accessibilityLevel.name,
        latitude = point.latitude,
        longitude = point.longitude,
        slopePercent = point.slopePercent,
        surfaceTypeName = point.surfaceType.name,
        hasRamp = point.hasRamp,
        hasTactilePaving = point.hasTactilePaving,
        hasAdaptedRestroom = point.hasAdaptedRestroom,
        hasAudioBeacon = point.hasAudioBeacon,
        hasElevator = point.hasElevator,
        hasShadeAndBench = point.hasShadeAndBench,
        stepFree = point.stepFree,
        description = point.description,
        accessibilityTips = point.accessibilityTips,
        isUserReported = point.isUserReported,
        sourceTag = point.sourceTag,
      )
  }
}

@Dao
interface AccessibilityPointDao {
  @Query("SELECT * FROM accessibility_points WHERE regionName = :regionName ORDER BY name ASC")
  fun observeByRegion(regionName: String): Flow<List<AccessibilityPointEntity>>

  @Query("SELECT COUNT(*) FROM accessibility_points")
  suspend fun countAll(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(points: List<AccessibilityPointEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(point: AccessibilityPointEntity)

  @Query("DELETE FROM accessibility_points WHERE id = :id")
  suspend fun deleteById(id: String)
}
