package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TaskAlt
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ComplaintEntity
import com.example.data.ComplaintStatus
import com.example.data.GuardQueueTab
import com.example.data.NotificationEntity
import com.example.ui.components.EmergencyAlertBanner
import com.example.ui.components.EmergencyAlertsBottomSheet
import com.example.ui.components.ParkCard
import com.example.ui.components.ParkPhoto
import com.example.ui.components.SegmentedTabBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.ParkTheme
import com.example.util.EmergencyNotificationHelper
import com.example.util.PhotoUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuardDashboardScreen(
  complaints: List<ComplaintEntity>,
  notifications: List<NotificationEntity>,
  activeTab: GuardQueueTab,
  onSelectTab: (GuardQueueTab) -> Unit,
  onStartRepair: (String) -> Unit,
  onResolveComplaint: (
    complaintId: String,
    beforePhotoUri: String,
    afterPhotoUri: String,
    note: String,
  ) -> Unit,
  onMarkAllAlertsRead: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = MaterialTheme.colorScheme

  var navModalComplaint by remember { mutableStateOf<ComplaintEntity?>(null) }
  var resolveModalComplaint by remember { mutableStateOf<ComplaintEntity?>(null) }
  var showAlertsSheet by remember { mutableStateOf(false) }

  val filteredTasks =
    remember(complaints, activeTab) {
      when (activeTab) {
        GuardQueueTab.NEW_URGENT ->
          complaints.filter {
            it.status == ComplaintStatus.SUBMITTED || it.status == ComplaintStatus.ASSIGNED
          }
        GuardQueueTab.IN_PROGRESS ->
          complaints.filter { it.status == ComplaintStatus.IN_PROGRESS }
        GuardQueueTab.RESOLVED ->
          complaints.filter { it.status == ComplaintStatus.RESOLVED }
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().navigationBarsPadding(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Emergency Alert Banner (tap to view all + enable push alerts)
    item {
      EmergencyAlertBanner(
        title = stringResource(R.string.urgent_dispatch_alert),
        notifications = notifications,
        onOpenSheet = { showAlertsSheet = true },
        testTag = "guard_alert_banner",
      )
    }

    // 2. Task Filter Tabs
    item {
      SegmentedTabBar(
        tabs =
          listOf(
            stringResource(R.string.tab_new_urgent),
            stringResource(R.string.tab_in_progress),
            stringResource(R.string.tab_resolved),
          ),
        selectedIndex = activeTab.ordinal,
        onSelect = { onSelectTab(GuardQueueTab.entries[it]) },
        testTagPrefix = "guard_tab",
      )
    }

    // 3. Task Cards or Empty Queue
    if (filteredTasks.isEmpty()) {
      item {
        ParkCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = stringResource(R.string.empty_guard_title),
              style = MaterialTheme.typography.titleMedium,
              color = colors.onSurface,
              textAlign = TextAlign.Center,
            )
            Text(
              text = stringResource(R.string.empty_guard_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      items(filteredTasks, key = { it.id }) { task ->
        GuardTaskCard(
          task = task,
          onNavigate = { navModalComplaint = task },
          onStartRepair = { onStartRepair(task.id) },
          onMarkResolved = { resolveModalComplaint = task },
        )
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }

  // Alerts History Sheet
  if (showAlertsSheet) {
    EmergencyAlertsBottomSheet(
      roleLabel = "Park Guard",
      notifications = notifications,
      onMarkAllRead = onMarkAllAlertsRead,
      onDismiss = { showAlertsSheet = false },
    )
  }

  // Navigation Directions Modal Bottom Sheet
  navModalComplaint?.let { target ->
    ModalBottomSheet(
      onDismissRequest = { navModalComplaint = null },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = colors.surfaceContainerLowest,
      shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.nav_modal_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
          )
          IconButton(
            onClick = { navModalComplaint = null },
            modifier = Modifier.clip(CircleShape).background(colors.surfaceContainerLow),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close navigation",
              tint = colors.onSurface,
            )
          }
        }

        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(colors.surfaceContainerLow)
              .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "${target.category} — ${target.park}",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
          )
          Text(
            text = PhotoUtils.formatCoordinates(target.lat, target.lng),
            style = MonoTextStyle,
            color = colors.primary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = stringResource(R.string.nav_route_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
          )
        }

        Button(
          onClick = {
            EmergencyNotificationHelper.openCoordinatesInMaps(
              context = context,
              lat = target.lat,
              lng = target.lng,
              label = "${target.category} - ${target.park}",
            )
            navModalComplaint = null
          },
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
              .testTag("open_google_maps_btn"),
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

  // Resolution Proof Modal Bottom Sheet (Camera + Gallery for BOTH Before & After)
  resolveModalComplaint?.let { target ->
    ResolutionProofSheet(
      complaint = target,
      onDismiss = { resolveModalComplaint = null },
      onSubmitResolution = { beforeUri, afterUri, note ->
        onResolveComplaint(target.id, beforeUri, afterUri, note)
        resolveModalComplaint = null
      },
    )
  }
}

@Composable
private fun GuardTaskCard(
  task: ComplaintEntity,
  onNavigate: () -> Unit,
  onStartRepair: () -> Unit,
  onMarkResolved: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val statusColors = ParkTheme.status
  val borderColor =
    if (task.urgent && task.status != ComplaintStatus.RESOLVED) colors.error
    else colors.outlineVariant

  ParkCard(
    borderColor = borderColor,
    modifier = Modifier.testTag("guard_task_card_${task.id}"),
  ) {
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
              text = task.id,
              style = MonoTextStyle,
              color = colors.onSurfaceVariant,
            )
            if (task.urgent) {
              Surface(
                color = colors.errorContainer,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "Urgent",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.onErrorContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = task.category,
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
          )
          Text(
            text = "${task.park} · ${task.locationNote}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
          )
        }
        StatusBadge(status = task.status, showIcon = false)
      }

      ParkPhoto(
        photoRef = task.photoUri,
        contentDescription = "Complaint evidence photo",
        cornerRadius = 12,
        modifier = Modifier.fillMaxWidth().height(150.dp),
      )

      Text(
        text = task.description,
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
          text = PhotoUtils.formatCoordinates(task.lat, task.lng),
          style = MonoTextStyle,
          color = colors.onSurface,
        )
        Text(
          text = task.createdAt,
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
        )
      }

      if (task.status != ComplaintStatus.RESOLVED) {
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
                .clickable(onClick = onNavigate)
                .testTag("guard_navigate_${task.id}"),
          ) {
            Row(
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Directions,
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(
                text = stringResource(R.string.action_navigate),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSecondaryContainer,
              )
            }
          }

          if (task.status == ComplaintStatus.IN_PROGRESS) {
            Button(
              onClick = onMarkResolved,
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
                  .testTag("guard_resolve_${task.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.TaskAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(
                text = stringResource(R.string.action_mark_resolved),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          } else {
            Button(
              onClick = onStartRepair,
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
                  .testTag("guard_start_${task.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Engineering,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(
                text = stringResource(R.string.action_start_repair),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (task.afterPhotoUri.isNotBlank()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                ParkPhoto(
                  photoRef = task.beforePhotoUri,
                  contentDescription = "Before proof photo",
                  cornerRadius = 8,
                  modifier = Modifier.fillMaxWidth().height(92.dp),
                )
                Text(
                  text = stringResource(R.string.before_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.onSurfaceVariant,
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                ParkPhoto(
                  photoRef = task.afterPhotoUri,
                  contentDescription = "After proof photo",
                  borderColor = statusColors.success,
                  cornerRadius = 8,
                  modifier = Modifier.fillMaxWidth().height(92.dp),
                )
                Text(
                  text = stringResource(R.string.after_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = statusColors.success,
                )
              }
            }
          }
          Text(
            text =
              buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Resolved: ") }
                append(task.resolutionNote)
              },
            style = MaterialTheme.typography.bodySmall,
            color = statusColors.onSuccessContainer,
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(statusColors.successContainer.copy(alpha = 0.65f))
                .padding(10.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResolutionProofSheet(
  complaint: ComplaintEntity,
  onDismiss: () -> Unit,
  onSubmitResolution: (beforePhotoUri: String, afterPhotoUri: String, note: String) -> Unit,
) {
  val context = LocalContext.current
  val colors = MaterialTheme.colorScheme

  var beforePhotoUri by remember { mutableStateOf(complaint.beforePhotoUri) }
  var afterPhotoUri by remember { mutableStateOf("") }
  var resolutionNote by remember { mutableStateOf("") }
  var showError by remember { mutableStateOf(false) }

  var pendingBeforeCameraUri by remember { mutableStateOf<Uri?>(null) }
  var pendingAfterCameraUri by remember { mutableStateOf<Uri?>(null) }

  val beforeCameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      if (success && pendingBeforeCameraUri != null) {
        beforePhotoUri = PhotoUtils.persistUriLocally(context, pendingBeforeCameraUri!!)
      }
    }

  val beforeGalleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        beforePhotoUri = PhotoUtils.persistUriLocally(context, uri)
      }
    }

  val afterCameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      if (success && pendingAfterCameraUri != null) {
        afterPhotoUri = PhotoUtils.persistUriLocally(context, pendingAfterCameraUri!!)
        showError = false
      }
    }

  val afterGalleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        afterPhotoUri = PhotoUtils.persistUriLocally(context, uri)
        showError = false
      }
    }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.resolve_modal_title),
          style = MaterialTheme.typography.headlineSmall,
          color = colors.onSurface,
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.clip(CircleShape).background(colors.surfaceContainerLow),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close resolution form",
            tint = colors.onSurface,
          )
        }
      }

      Text(
        text = "${complaint.id} · ${complaint.category} (${complaint.park})",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
      )

      // Before & After Photo Upload Columns (BOTH with Camera + Gallery)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // BEFORE PHOTO
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.before_photo_label),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurface,
          )
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerLow)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(8.dp))
                .clickable {
                  try {
                    val uri = PhotoUtils.createTempCameraUri(context)
                    pendingBeforeCameraUri = uri
                    beforeCameraLauncher.launch(uri)
                  } catch (_: Exception) {
                    beforeGalleryLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                }
                .testTag("capture_before_photo_box"),
            contentAlignment = Alignment.Center,
          ) {
            if (beforePhotoUri.isNotBlank()) {
              ParkPhoto(
                photoRef = beforePhotoUri,
                contentDescription = "Before work photo",
                cornerRadius = 8,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.AddAPhoto,
                  contentDescription = null,
                  tint = colors.primary,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Capture Before",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.primary,
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CompactMediaButton(
              icon = Icons.Filled.PhotoCamera,
              label = "Camera",
              onClick = {
                try {
                  val uri = PhotoUtils.createTempCameraUri(context)
                  pendingBeforeCameraUri = uri
                  beforeCameraLauncher.launch(uri)
                } catch (_: Exception) {
                  beforeGalleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              },
              testTag = "before_camera_btn",
              modifier = Modifier.weight(1f),
            )
            CompactMediaButton(
              icon = Icons.Filled.PhotoLibrary,
              label = stringResource(R.string.gallery_short),
              onClick = {
                beforeGalleryLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              testTag = "before_gallery_btn",
              modifier = Modifier.weight(1f),
            )
          }
        }

        // AFTER PHOTO
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.after_photo_label),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurface,
          )
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerLow)
                .border(1.5.dp, colors.primary, RoundedCornerShape(8.dp))
                .clickable {
                  try {
                    val uri = PhotoUtils.createTempCameraUri(context)
                    pendingAfterCameraUri = uri
                    afterCameraLauncher.launch(uri)
                  } catch (_: Exception) {
                    afterGalleryLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                }
                .testTag("capture_after_photo_box"),
            contentAlignment = Alignment.Center,
          ) {
            if (afterPhotoUri.isNotBlank()) {
              ParkPhoto(
                photoRef = afterPhotoUri,
                contentDescription = "After work photo",
                cornerRadius = 8,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.AddAPhoto,
                  contentDescription = null,
                  tint = colors.primary,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = stringResource(R.string.capture_after),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.primary,
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CompactMediaButton(
              icon = Icons.Filled.PhotoCamera,
              label = "Camera",
              onClick = {
                try {
                  val uri = PhotoUtils.createTempCameraUri(context)
                  pendingAfterCameraUri = uri
                  afterCameraLauncher.launch(uri)
                } catch (_: Exception) {
                  afterGalleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              },
              testTag = "after_camera_btn",
              modifier = Modifier.weight(1f),
            )
            CompactMediaButton(
              icon = Icons.Filled.PhotoLibrary,
              label = stringResource(R.string.gallery_short),
              onClick = {
                afterGalleryLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              testTag = "pick_after_gallery_btn",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.resolution_note_label),
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurface,
        )
        OutlinedTextField(
          value = resolutionNote,
          onValueChange = {
            resolutionNote = it
            if (it.trim().length >= 6 && afterPhotoUri.isNotBlank()) showError = false
          },
          placeholder = {
            Text(
              text = stringResource(R.string.resolution_note_placeholder),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onSurfaceVariant,
            )
          },
          minLines = 3,
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = colors.surfaceContainerLowest,
              unfocusedContainerColor = colors.surfaceContainerLowest,
              focusedBorderColor = colors.primary,
              unfocusedBorderColor = colors.outlineVariant,
            ),
          modifier = Modifier.fillMaxWidth().testTag("resolution_note_input"),
        )
        if (showError) {
          Text(
            text = stringResource(R.string.resolve_error),
            style = MaterialTheme.typography.bodySmall,
            color = colors.error,
          )
        }
      }

      Button(
        onClick = {
          if (afterPhotoUri.isBlank() || resolutionNote.trim().length < 6) {
            showError = true
          } else {
            onSubmitResolution(beforePhotoUri, afterPhotoUri, resolutionNote)
          }
        },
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
            .testTag("submit_resolution_btn"),
      ) {
        Icon(
          imageVector = Icons.Filled.TaskAlt,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
          text = stringResource(R.string.mark_resolved_notify),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun CompactMediaButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    color = colors.surfaceContainerLow,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, colors.outlineVariant),
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = colors.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurface,
        maxLines = 1,
      )
    }
  }
}
