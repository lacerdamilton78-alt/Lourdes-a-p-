package com.example

import com.example.data.local.AccessibilityPointDao
import com.example.data.local.AccessibilityPointEntity
import com.example.data.local.LourdesSeedData
import com.example.data.model.LourdesRegion
import com.example.data.model.MobilityProfile
import com.example.data.remote.AccessibilityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  private val fakeDao = object : AccessibilityPointDao {
    override fun observeByRegion(regionName: String): Flow<List<AccessibilityPointEntity>> = flowOf(emptyList())
    override suspend fun countAll(): Int = 0
    override suspend fun insertAll(points: List<AccessibilityPointEntity>) {}
    override suspend fun insert(point: AccessibilityPointEntity) {}
    override suspend fun deleteById(id: String) {}
  }

  @Test
  fun wheelchairRouteAvoidsSteepBarrier() {
    val repo = AccessibilityRepository(fakeDao)
    val ccbb = LourdesSeedData.initialPoints.first { it.id == "bh_ccbb" }

    val route = repo.buildAccessibleRouteToPoint(
      region = LourdesRegion.BELO_HORIZONTE,
      destination = ccbb,
      profile = MobilityProfile.WHEELCHAIR,
      maxSlopePercent = 6.0f,
      userLatLng = null,
    )

    assertTrue("Route should be step-free", route.stepFree)
    assertTrue("Route max slope should stay <= 6%", route.maxSlopePercent <= 6.0f)
    assertTrue("Route should have steps", route.steps.isNotEmpty())
  }

  @Test
  fun auditSummaryCountsAccessibilityMetricsCorrectly() {
    val repo = AccessibilityRepository(fakeDao)
    val bhPoints = LourdesSeedData.initialPoints.filter { it.region == LourdesRegion.BELO_HORIZONTE }
    val summary = repo.computeAuditSummary(bhPoints)

    assertEquals(bhPoints.size, summary.totalPoints)
    assertTrue(summary.barrierCount >= 2)
    assertTrue(summary.tactileCount >= 5)
    assertTrue(summary.stepFreePercent in 1..100)
  }
}
