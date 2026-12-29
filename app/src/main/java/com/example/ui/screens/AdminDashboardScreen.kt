package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminTab
import com.example.data.ComplaintEntity
import com.example.data.ComplaintStatus
import com.example.data.GuardEntity
import com.example.data.NotificationEntity
import com.example.data.SmartParkConstants
import com.example.ui.components.EmergencyAlertBanner
import com.example.ui.components.EmergencyAlertsBottomSheet
import com.example.ui.components.ParkCard
import com.example.ui.components.SegmentedTabBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.ParkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  complaints: List<ComplaintEntity>,
  guards: List<GuardEntity>,
  notifications: List<NotificationEntity>,
  cleanlinessIndex: Int,
  activeTab: AdminTab,
  parkFilter: String,
  dispatchMessage: String?,
  reportSnapshotMessage: String?,
  onSelectTab: (AdminTab) -> Unit,
  onSetParkFilter: (String) -> Unit,
  onAssignGuard: (complaintId: String, guardName: String) -> Unit,
  onToggleGuardDuty: (GuardEntity) -> Unit,
  onMarkAllAlertsRead: () -> Unit,
  onGenerateReport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val statusColors = ParkTheme.status

  val openCount = remember(complaints) { complaints.count { it.status != ComplaintStatus.RESOLVED } }
  val resolvedCount = remember(complaints) { complaints.count { it.status == ComplaintStatus.RESOLVED } }

  var parkMenuExpanded by remember { mutableStateOf(false) }
  var showAlertsSheet by remember { mutableStateOf(false) }

  val filteredComplaints =
    remember(complaints, parkFilter) {
      if (parkFilter == "all") complaints else complaints.filter { it.park == parkFilter }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().navigationBarsPadding(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Admin Emergency Alert Notification Banner
    item {
      EmergencyAlertBanner(
        title = stringResource(R.string.admin_emergency_alert),
        notifications = notifications,
        onOpenSheet = { showAlertsSheet = true },
        testTag = "admin_alert_banner",
      )
    }

    // 2. Glanceable KPI Metrics Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KpiMetricCard(
          label = stringResource(R.string.kpi_open),
          value = openCount.toString(),
          valueColor = colors.onSurface,
          modifier = Modifier.weight(1f),
        )
        KpiMetricCard(
          label = stringResource(R.string.kpi_resolved),
          value = resolvedCount.toString(),
          valueColor = statusColors.success,
          modifier = Modifier.weight(1f),
        )
        KpiMetricCard(
          label = stringResource(R.string.kpi_cleanliness),
          value = "$cleanlinessIndex%",
          valueColor = colors.primary,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // 3. Admin Dispatch Feedback Banner
    item {
      AnimatedVisibility(visible = dispatchMessage != null) {
        dispatchMessage?.let { msg ->
          ParkCard(
            containerColor = statusColors.successContainer,
            borderColor = statusColors.success.copy(alpha = 0.35f),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = statusColors.onSuccessContainer,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = statusColors.onSuccessContainer,
              )
            }
          }
        }
      }
    }

    // 4. Admin Section Tabs
    item {
      SegmentedTabBar(
        tabs =
          listOf(
            stringResource(R.string.admin_tab_complaints),
            stringResource(R.string.admin_tab_guards),
            stringResource(R.string.admin_tab_reports),
          ),
        selectedIndex = activeTab.ordinal,
        onSelect = { onSelectTab(AdminTab.entries[it]) },
        testTagPrefix = "admin_tab",
      )
    }

    when (activeTab) {
      AdminTab.COMPLAINTS -> {
        item {
          ExposedDropdownMenuBox(
            expanded = parkMenuExpanded,
            onExpandedChange = { parkMenuExpanded = it },
          ) {
            OutlinedTextField(
              value =
                if (parkFilter == "all") stringResource(R.string.all_parks) else parkFilter,
              onValueChange = {},
              readOnly = true,
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = parkMenuExpanded)
              },
              shape = RoundedCornerShape(12.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = colors.surfaceContainerLowest,
                  unfocusedContainerColor = colors.surfaceContainerLowest,
                  focusedBorderColor = colors.primary,
                  unfocusedBorderColor = colors.outlineVariant,
                ),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                  .testTag("admin_park_filter"),
            )
            ExposedDropdownMenu(
              expanded = parkMenuExpanded,
              onDismissRequest = { parkMenuExpanded = false },
              containerColor = colors.surfaceContainerLowest,
            ) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.all_parks)) },
                onClick = {
                  onSetParkFilter("all")
                  parkMenuExpanded = false
                },
              )
              SmartParkConstants.PARKS.forEach { park ->
                DropdownMenuItem(
                  text = { Text(park) },
                  onClick = {
                    onSetParkFilter(park)
                    parkMenuExpanded = false
                  },
                )
              }
            }
          }
        }

        items(filteredComplaints, key = { it.id }) { complaint ->
          AdminComplaintCard(
            complaint = complaint,
            guards = guards,
            onAssignGuard = { guardName -> onAssignGuard(complaint.id, guardName) },
          )
        }
      }

      AdminTab.GUARDS -> {
        items(guards, key = { it.id }) { guard ->
          GuardRosterCard(
            guard = guard,
            onToggleDuty = { onToggleGuardDuty(guard) },
          )
        }
      }

      AdminTab.REPORTS -> {
        item {
          ParkCard {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = stringResource(R.string.monthly_report_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
              )

              Column {
                SmartParkConstants.MONTHLY_REPORTS.forEachIndexed { index, metric ->
                  Row(
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = metric.parkName,
                      style = MaterialTheme.typography.bodyMedium,
                      color = colors.onSurface,
                    )
                    Text(
                      text = "${metric.cleanlinessPercent}% · ${metric.avgResolutionHours}h avg",
                      style = MonoTextStyle,
                      color = if (metric.highlightSuccess) statusColors.success else colors.primary,
                    )
                  }
                  if (index < SmartParkConstants.MONTHLY_REPORTS.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                  }
                }
              }

              Button(
                onClick = onGenerateReport,
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                  ),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("generate_report_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Summarize,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                  text = stringResource(R.string.generate_report_btn),
                  style = MaterialTheme.typography.labelLarge,
                )
              }

              AnimatedVisibility(visible = reportSnapshotMessage != null) {
                reportSnapshotMessage?.let { msg ->
                  Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColors.onSuccessContainer,
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColors.successContainer)
                        .padding(12.dp)
                        .testTag("report_status_banner"),
                  )
                }
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }

  if (showAlertsSheet) {
    EmergencyAlertsBottomSheet(
      roleLabel = "Park Admin",
      notifications = notifications,
      onMarkAllRead = onMarkAllAlertsRead,
      onDismiss = { showAlertsSheet = false },
    )
  }
}

@Composable
private fun KpiMetricCard(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  ParkCard(modifier = modifier) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineLarge,
        color = valueColor,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminComplaintCard(
  complaint: ComplaintEntity,
  guards: List<GuardEntity>,
  onAssignGuard: (String) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  var expanded by remember { mutableStateOf(false) }
  val borderColor =
    if (complaint.urgent && complaint.status != ComplaintStatus.RESOLVED) colors.error
    else colors.outlineVariant

  ParkCard(
    borderColor = borderColor,
    modifier = Modifier.testTag("admin_complaint_card_${complaint.id}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
              text = "${complaint.id} · ${complaint.park}",
              style = MonoTextStyle,
              color = colors.onSurfaceVariant,
            )
            if (complaint.urgent && complaint.status != ComplaintStatus.RESOLVED) {
              Surface(
                color = colors.errorContainer,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "Urgent",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.onErrorContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = complaint.category,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
          )
          Text(
            text = complaint.description,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusBadge(status = complaint.status, showIcon = false)
      }

      HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.assign_guard_to_solve),
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
        )
        ExposedDropdownMenuBox(
          expanded = expanded,
          onExpandedChange = { expanded = it },
          modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
        ) {
          OutlinedTextField(
            value = complaint.assignedGuard,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = MaterialTheme.typography.labelMedium,
            trailingIcon = {
              ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            shape = RoundedCornerShape(8.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLow,
                unfocusedContainerColor = colors.surfaceContainerLow,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outlineVariant,
              ),
            modifier =
              Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag("assign_guard_${complaint.id}"),
          )
          ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surfaceContainerLowest,
          ) {
            guards.forEach { guard ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = if (guard.onDuty) "${guard.name} (On Duty)" else "${guard.name} (Off Duty)"
                  )
                },
                onClick = {
                  onAssignGuard(guard.name)
                  expanded = false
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
private fun GuardRosterCard(
  guard: GuardEntity,
  onToggleDuty: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val statusColors = ParkTheme.status

  ParkCard(modifier = Modifier.testTag("guard_roster_card_${guard.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = guard.name,
          style = MaterialTheme.typography.titleMedium,
          color = colors.onSurface,
        )
        Text(
          text = "${guard.park} · ${guard.resolvedCount} resolved",
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
        )
      }

      Surface(
        color =
          if (guard.onDuty) statusColors.successContainer else colors.surfaceContainerHigh,
        shape = RoundedCornerShape(999.dp),
        modifier =
          Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onToggleDuty)
            .testTag("toggle_guard_duty_${guard.id}"),
      ) {
        Box(
          modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text =
              if (guard.onDuty) stringResource(R.string.on_duty)
              else stringResource(R.string.off_duty),
            style = MaterialTheme.typography.labelSmall,
            color =
              if (guard.onDuty) statusColors.onSuccessContainer else colors.onSurfaceVariant,
          )
        }
      }
    }
  }
}
