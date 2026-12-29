package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChairAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Flood
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Toys
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Wc
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class AppRole {
  PUBLIC,
  GUARD,
  ADMIN,
}

enum class PublicTab {
  REPORT,
  COMPLAINTS,
}

enum class ComplaintFilter {
  ALL,
  ACTIVE,
  HISTORY,
}

enum class GuardQueueTab {
  NEW_URGENT,
  IN_PROGRESS,
  RESOLVED,
}

enum class AdminTab {
  COMPLAINTS,
  GUARDS,
  REPORTS,
}

object ComplaintStatus {
  const val SUBMITTED = "Submitted"
  const val ASSIGNED = "Assigned"
  const val IN_PROGRESS = "In Progress"
  const val RESOLVED = "Resolved"

  val ALL_STEPS = listOf(SUBMITTED, ASSIGNED, IN_PROGRESS, RESOLVED)
}

data class IssueCategory(
  val id: String,
  val label: String,
  val icon: ImageVector,
)

data class ParkReportMetric(
  val parkName: String,
  val cleanlinessPercent: Int,
  val avgResolutionHours: Double,
  val highlightSuccess: Boolean,
)

object SmartParkConstants {
  val PARKS = listOf(
    "Central Botanical Park",
    "Oakwood Kids Zone",
    "Riverside Meadow",
    "Eastgate Trailhead",
  )

  val PARK_BASE_COORDS = mapOf(
    "Central Botanical Park" to (37.7694 to -122.4862),
    "Oakwood Kids Zone" to (37.7712 to -122.4815),
    "Riverside Meadow" to (37.7678 to -122.4901),
    "Eastgate Trailhead" to (37.7705 to -122.4789),
  )

  val CATEGORIES = listOf(
    IssueCategory("Garbage and waste accumulation", "Garbage & waste", Icons.Outlined.DeleteSweep),
    IssueCategory("Overflowing dustbins", "Overflowing dustbins", Icons.Outlined.Delete),
    IssueCategory("Damaged benches", "Damaged benches", Icons.Outlined.ChairAlt),
    IssueCategory("Broken playground equipment", "Playground equipment", Icons.Outlined.Toys),
    IssueCategory("Damaged walking paths", "Walking paths", Icons.Outlined.DirectionsWalk),
    IssueCategory("Water leakage", "Water leakage", Icons.Outlined.WaterDrop),
    IssueCategory("Damaged streetlights", "Streetlights", Icons.Outlined.Lightbulb),
    IssueCategory("Unclean toilets", "Unclean toilets", Icons.Outlined.Wc),
    IssueCategory("Waterlogging", "Waterlogging", Icons.Outlined.Flood),
    IssueCategory("Fallen trees or branches", "Fallen trees", Icons.Outlined.Forest),
    IssueCategory("Other maintenance issues", "Other issues", Icons.Outlined.Build),
  )

  val MONTHLY_REPORTS = listOf(
    ParkReportMetric("Central Botanical Park", 95, 1.8, highlightSuccess = true),
    ParkReportMetric("Oakwood Kids Zone", 91, 2.1, highlightSuccess = false),
    ParkReportMetric("Riverside Meadow", 89, 2.5, highlightSuccess = false),
  )

  const val RES_DUSTBIN = "res:img_issue_dustbin"
  const val RES_PLAYGROUND = "res:img_issue_playground"
  const val RES_BENCH = "res:img_issue_bench"
  const val RES_RESOLVED_BENCH = "res:img_resolved_bench"

  fun resolvePhotoModel(photoRef: String): Any {
    return when (photoRef) {
      RES_DUSTBIN -> R.drawable.img_issue_dustbin
      RES_PLAYGROUND -> R.drawable.img_issue_playground
      RES_BENCH -> R.drawable.img_issue_bench
      RES_RESOLVED_BENCH -> R.drawable.img_resolved_bench
      else -> if (photoRef.isNotBlank()) photoRef else R.drawable.img_issue_dustbin
    }
  }
}
