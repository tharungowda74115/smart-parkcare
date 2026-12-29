package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ComplaintEntity
import com.example.data.ComplaintFilter
import com.example.data.ComplaintStatus
import com.example.ui.components.ParkCard
import com.example.ui.components.ParkPhoto
import com.example.ui.components.SegmentedTabBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.ParkTheme
import com.example.util.EmergencyNotificationHelper
import com.example.util.PhotoUtils

@Composable
fun MyComplaintsScreen(
  complaints: List<ComplaintEntity>,
  activeFilter: ComplaintFilter,
  trackingQuery: String,
  onSelectFilter: (ComplaintFilter) -> Unit,
  onTrackingQueryChange: (String) -> Unit,
  onNavigateToReport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = MaterialTheme.colorScheme
  var selectedDetailComplaint by remember { mutableStateOf<ComplaintEntity?>(null) }

  val filteredItems =
    remember(complaints, activeFilter, trackingQuery) {
      val byTab =
        when (activeFilter) {
          ComplaintFilter.ALL -> complaints
          ComplaintFilter.ACTIVE -> complaints.filter { it.status != ComplaintStatus.RESOLVED }
          ComplaintFilter.HISTORY -> complaints.filter { it.status == ComplaintStatus.RESOLVED }
        }
      val q = trackingQuery.trim()
      if (q.isEmpty()) {
        byTab
      } else {
        byTab.filter {
          it.id.contains(q, ignoreCase = true) ||
            it.category.contains(q, ignoreCase = true) ||
            it.park.contains(q, ignoreCase = true) ||
            it.assignedGuard.contains(q, ignoreCase = true) ||
            it.status.contains(q, ignoreCase = true)
        }
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Heading, Ticket Tracking Search Bar, & Filter Tabs
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.my_complaints_title),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onSurface,
          )
          Text(
            text = stringResource(R.string.my_complaints_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
          )
        }

        // Ticket ID / Keyword Tracking Search Bar
        OutlinedTextField(
          value = trackingQuery,
          onValueChange = onTrackingQueryChange,
          singleLine = true,
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = colors.onSurfaceVariant,
            )
          },
          trailingIcon = {
            if (trackingQuery.isNotEmpty()) {
              IconButton(onClick = { onTrackingQueryChange("") }) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Clear search",
                  tint = colors.onSurfaceVariant,
                )
              }
            }
          },
          placeholder = {
            Text(
              text = stringResource(R.string.tracking_search_placeholder),
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = colors.surfaceContainerLowest,
              unfocusedContainerColor = colors.surfaceContainerLowest,
              focusedBorderColor = colors.primary,
              unfocusedBorderColor = colors.outlineVariant,
            ),
          modifier = Modifier.fillMaxWidth().testTag("tracking_search_input"),
        )

        SegmentedTabBar(
          tabs =
            listOf(
              stringResource(R.string.tab_all),
              stringResource(R.string.tab_active),
              stringResource(R.string.tab_history),
            ),
          selectedIndex = activeFilter.ordinal,
          onSelect = { onSelectFilter(ComplaintFilter.entries[it]) },
          testTagPrefix = "complaints_filter",
        )
      }
    }

    if (filteredItems.isEmpty()) {
      item {
        ParkCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Inbox,
              contentDescription = null,
              tint = colors.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = stringResource(R.string.empty_complaints_title),
              style = MaterialTheme.typography.titleMedium,
              color = colors.onSurface,
            )
            TextButton(onClick = onNavigateToReport) {
              Text(
                text = stringResource(R.string.empty_complaints_cta),
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
                textDecoration = TextDecoration.Underline,
              )
            }
          }
        }
      }
    } else {
      items(filteredItems, key = { it.id }) { complaint ->
        ComplaintTrackingCard(
          complaint = complaint,
          onOpenDetails = { selectedDetailComplaint = complaint },
          onOpenInMaps = {
            EmergencyNotificationHelper.openCoordinatesInMaps(
              context = context,
              lat = complaint.lat,
              lng = complaint.lng,
              label = "${complaint.category} - ${complaint.park}",
            )
          },
        )
      }
    }

    item { Spacer(modifier = Modifier.height(8.dp)) }
  }

  selectedDetailComplaint?.let { detail ->
    TrackingDetailsBottomSheet(
      complaint = detail,
      onOpenInMaps = {
        EmergencyNotificationHelper.openCoordinatesInMaps(
          context = context,
          lat = detail.lat,
          lng = detail.lng,
          label = "${detail.category} - ${detail.park}",
        )
      },
      onDismiss = { selectedDetailComplaint = null },
    )
  }
}

@Composable
private fun ComplaintTrackingCard(
  complaint: ComplaintEntity,
  onOpenDetails: () -> Unit,
  onOpenInMaps: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val statusColors = ParkTheme.status

  ParkCard(modifier = Modifier.testTag("complaint_card_${complaint.id}")) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = complaint.id,
              style = MonoTextStyle,
              color = colors.onSurfaceVariant,
            )
            Text(
              text = "· ${complaint.createdAt}",
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = complaint.category,
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
          )
          Text(
            text = "${complaint.park} · ${complaint.locationNote}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
          )
        }
        StatusBadge(status = complaint.status)
      }

      Text(
        text = complaint.description,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
      )

      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = PhotoUtils.formatCoordinates(complaint.lat, complaint.lng),
          style = MonoTextStyle,
          color = colors.onSurface,
        )
        Text(
          text = "Guard: ${complaint.assignedGuard}",
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      StatusTimeline(currentStatus = complaint.status)

      if (complaint.status == ComplaintStatus.RESOLVED && complaint.afterPhotoUri.isNotBlank()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
          Text(
            text = stringResource(R.string.resolution_proof_title),
            style = MaterialTheme.typography.labelMedium,
            color = statusColors.onSuccessContainer,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              ParkPhoto(
                photoRef = complaint.beforePhotoUri,
                contentDescription = "Before repair photo",
                cornerRadius = 8,
                modifier = Modifier.fillMaxWidth().height(100.dp),
              )
              Text(
                text = stringResource(R.string.before_label),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
              )
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              ParkPhoto(
                photoRef = complaint.afterPhotoUri,
                contentDescription = "After repair photo",
                borderColor = statusColors.success,
                cornerRadius = 8,
                modifier = Modifier.fillMaxWidth().height(100.dp),
              )
              Text(
                text = stringResource(R.string.after_label),
                style = MaterialTheme.typography.labelSmall,
                color = statusColors.success,
              )
            }
          }
          if (complaint.resolutionNote.isNotBlank()) {
            Text(
              text = complaint.resolutionNote,
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurface,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(statusColors.successContainer.copy(alpha = 0.55f))
                  .padding(10.dp),
            )
          }
        }
      } else {
        ParkPhoto(
          photoRef = complaint.photoUri,
          contentDescription = "Reported issue photo",
          cornerRadius = 12,
          modifier = Modifier.fillMaxWidth().height(150.dp),
        )
      }

      // Citizen tracking actions
      HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = colors.secondaryContainer,
          shape = RoundedCornerShape(10.dp),
          modifier =
            Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onOpenInMaps)
              .testTag("citizen_maps_${complaint.id}"),
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Directions,
              contentDescription = null,
              tint = colors.onSecondaryContainer,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
              text = stringResource(R.string.open_in_maps_short),
              style = MaterialTheme.typography.labelMedium,
              color = colors.onSecondaryContainer,
              maxLines = 1,
            )
          }
        }
        Button(
          onClick = onOpenDetails,
          shape = RoundedCornerShape(10.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = colors.primary,
              contentColor = colors.onPrimary,
            ),
          modifier =
            Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("tracking_details_${complaint.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.TrackChanges,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = stringResource(R.string.tracking_details_btn),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackingDetailsBottomSheet(
  complaint: ComplaintEntity,
  onOpenInMaps: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val statusColors = ParkTheme.status
  val currentIdx = ComplaintStatus.ALL_STEPS.indexOf(complaint.status).coerceAtLeast(0)

  val stepDescriptions =
    listOf(
      "Reported by citizen at ${complaint.park} (${complaint.createdAt}).",
      "Assigned to park guard ${complaint.assignedGuard} for inspection.",
      "Guard is actively repairing and verifying site safety.",
      if (complaint.status == ComplaintStatus.RESOLVED)
        complaint.resolutionNote.ifBlank { "Issue resolved and proof photos uploaded." }
      else "Awaiting guard completion photo and safety sign-off.",
    )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = colors.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.tracking_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
          )
          Text(
            text = "${complaint.id} · ${complaint.park}",
            style = MonoTextStyle,
            color = colors.primary,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.clip(CircleShape).background(colors.surfaceContainerLow),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close tracking details",
            tint = colors.onSurface,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = complaint.category,
          style = MaterialTheme.typography.titleLarge,
          color = colors.onSurface,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        StatusBadge(status = complaint.status)
      }

      // Vertical step-by-step live tracker
      ParkCard(containerColor = colors.surfaceContainerLow) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ComplaintStatus.ALL_STEPS.forEachIndexed { index, step ->
            val reached = index <= currentIdx
            Row(
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                  modifier =
                    Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(
                        if (reached) {
                          if (step == ComplaintStatus.RESOLVED) statusColors.success
                          else colors.primary
                        } else {
                          colors.surfaceContainerHigh
                        }
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (reached) {
                    Icon(
                      imageVector = Icons.Filled.CheckCircle,
                      contentDescription = null,
                      tint = colors.onPrimary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                if (index < ComplaintStatus.ALL_STEPS.lastIndex) {
                  Box(
                    modifier =
                      Modifier
                        .width(2.dp)
                        .height(28.dp)
                        .background(
                          if (index < currentIdx) colors.primary else colors.outlineVariant
                        )
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = step,
                  style = MaterialTheme.typography.titleSmall,
                  color = if (reached) colors.onSurface else colors.onSurfaceVariant,
                )
                Text(
                  text = stepDescriptions[index],
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      Button(
        onClick = onOpenInMaps,
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Directions,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
          text = stringResource(R.string.open_google_maps),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun StatusTimeline(currentStatus: String) {
  val colors = MaterialTheme.colorScheme
  val currentIdx = ComplaintStatus.ALL_STEPS.indexOf(currentStatus).coerceAtLeast(0)

  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    ComplaintStatus.ALL_STEPS.forEachIndexed { index, step ->
      val done = index <= currentIdx
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(if (done) colors.primary else colors.surfaceContainerHigh),
        )
        Text(
          text = step,
          style = MaterialTheme.typography.labelSmall,
          color = if (done) colors.primary else colors.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
