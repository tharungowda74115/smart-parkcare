package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NotificationEntity
import com.example.util.EmergencyNotificationHelper

@Composable
fun EmergencyAlertBanner(
  title: String,
  notifications: List<NotificationEntity>,
  onOpenSheet: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "emergency_alert_banner",
) {
  val context = LocalContext.current
  val colors = MaterialTheme.colorScheme
  var hasPermission by remember {
    mutableStateOf(EmergencyNotificationHelper.hasNotificationPermission(context))
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
    }

  val unreadCount = notifications.count { it.unread }
  val badgeCount = if (unreadCount > 0) unreadCount else notifications.size.coerceAtLeast(0)
  val latest = notifications.firstOrNull()

  ParkCard(
    containerColor = if (unreadCount > 0) colors.errorContainer else colors.surfaceContainerLow,
    borderColor =
      if (unreadCount > 0) colors.error.copy(alpha = 0.35f) else colors.outlineVariant,
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onOpenSheet)
        .testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Icon(
          imageVector =
            if (unreadCount > 0) Icons.Filled.NotificationsActive
            else Icons.Filled.NotificationsNone,
          contentDescription = null,
          tint = if (unreadCount > 0) colors.onErrorContainer else colors.onSurfaceVariant,
          modifier = Modifier.size(22.dp).padding(top = 2.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              color = if (unreadCount > 0) colors.onErrorContainer else colors.onSurface,
            )
            if (badgeCount > 0) {
              Surface(
                color = if (unreadCount > 0) colors.error else colors.secondaryContainer,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = badgeCount.toString(),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (unreadCount > 0) colors.onError else colors.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              latest?.message
                ?: "No active emergency alerts. Tap to review alert history.",
            style = MaterialTheme.typography.bodySmall,
            color = if (unreadCount > 0) colors.onErrorContainer else colors.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tap to view all alerts",
          style = MaterialTheme.typography.labelSmall,
          color =
            if (unreadCount > 0) colors.onErrorContainer.copy(alpha = 0.85f)
            else colors.primary,
        )
        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          Surface(
            color = colors.error,
            shape = RoundedCornerShape(999.dp),
            modifier =
              Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable {
                  notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                .testTag("enable_alerts_btn"),
          ) {
            Text(
              text = stringResource(R.string.enable_push_alerts),
              style = MaterialTheme.typography.labelSmall,
              color = colors.onError,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyAlertsBottomSheet(
  roleLabel: String,
  notifications: List<NotificationEntity>,
  onMarkAllRead: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = colors.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = stringResource(R.string.emergency_alerts_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
          )
          Text(
            text = "Live dispatch & hazard feed · $roleLabel",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.clip(CircleShape).background(colors.surfaceContainerLow),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close alerts",
            tint = colors.onSurface,
          )
        }
      }

      if (notifications.any { it.unread }) {
        TextButton(
          onClick = onMarkAllRead,
          modifier = Modifier.align(Alignment.End).testTag("mark_alerts_read_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.DoneAll,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = stringResource(R.string.mark_all_read),
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary,
          )
        }
      }

      HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

      if (notifications.isEmpty()) {
        Text(
          text = "No alerts yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 20.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(notifications, key = { it.id }) { item ->
            val isUrgent = item.message.contains("URGENT", ignoreCase = true)
            ParkCard(
              containerColor =
                if (item.unread && isUrgent) colors.errorContainer.copy(alpha = 0.65f)
                else if (item.unread) colors.surfaceContainerLow
                else colors.surfaceContainerLowest,
              borderColor =
                if (item.unread && isUrgent) colors.error.copy(alpha = 0.4f)
                else colors.outlineVariant,
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "To: ${item.guard}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUrgent) colors.onErrorContainer else colors.primary,
                  )
                  if (isUrgent) {
                    Surface(
                      color = colors.error,
                      shape = RoundedCornerShape(999.dp),
                    ) {
                      Text(
                        text = "EMERGENCY",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onError,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                Text(
                  text = item.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.onSurface,
                )
              }
            }
          }
        }
      }
    }
  }
}
