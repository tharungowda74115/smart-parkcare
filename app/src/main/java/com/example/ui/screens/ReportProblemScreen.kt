package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ComplaintEntity
import com.example.data.ComplaintStatus
import com.example.data.IssueCategory
import com.example.data.SmartParkConstants
import com.example.ui.SubmissionFeedback
import com.example.ui.components.InteractiveParkMap
import com.example.ui.components.ParkCard
import com.example.ui.components.ParkPhoto
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.ParkTheme
import com.example.util.EmergencyNotificationHelper
import com.example.util.PhotoUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportProblemScreen(
  complaints: List<ComplaintEntity>,
  isSubmitting: Boolean,
  lastSubmission: SubmissionFeedback?,
  onSubmitComplaint: (
    park: String,
    category: String,
    description: String,
    lat: Double,
    lng: Double,
    photoUri: String,
    urgent: Boolean,
    onReset: () -> Unit,
  ) -> Unit,
  onClearSubmissionFeedback: () -> Unit,
  onNavigateToMyComplaints: () -> Unit,
  onNavigateToGuardDashboard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = MaterialTheme.colorScheme
  val statusColors = ParkTheme.status

  var selectedPark by remember { mutableStateOf(SmartParkConstants.PARKS.first()) }
  var parkDropdownExpanded by remember { mutableStateOf(false) }

  var selectedCategoryId by remember { mutableStateOf("") }
  var showCategoryError by remember { mutableStateOf(false) }
  var duplicateDismissed by remember { mutableStateOf(false) }

  val baseCoords = SmartParkConstants.PARK_BASE_COORDS[selectedPark] ?: (37.7694 to -122.4862)
  var currentLat by remember { mutableDoubleStateOf(baseCoords.first) }
  var currentLng by remember { mutableDoubleStateOf(baseCoords.second) }
  var pinX by remember { mutableFloatStateOf(0.52f) }
  var pinY by remember { mutableFloatStateOf(0.58f) }
  var gpsStatusText by remember { mutableStateOf("Pin locked") }

  var photoUri by remember { mutableStateOf("") }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

  var description by remember { mutableStateOf("") }
  var showDescriptionError by remember { mutableStateOf(false) }
  var isUrgent by remember { mutableStateOf(false) }

  // Active duplicate detection
  val duplicateMatch =
    remember(complaints, selectedPark, selectedCategoryId, duplicateDismissed) {
      if (selectedCategoryId.isBlank() || duplicateDismissed) {
        null
      } else {
        complaints.firstOrNull {
          it.park == selectedPark &&
            it.category == selectedCategoryId &&
            it.status != ComplaintStatus.RESOLVED
        }
      }
    }

  // Camera capture launcher
  val cameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      if (success && pendingCameraUri != null) {
        photoUri = PhotoUtils.persistUriLocally(context, pendingCameraUri!!)
      }
    }

  // Zero-permission Photo Picker launcher
  val galleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        photoUri = PhotoUtils.persistUriLocally(context, uri)
      }
    }

  // Notification permission launcher (for API 33+ urgent alerts)
  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  // Location permission launcher
  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
      val granted =
        result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        val loc = readLastKnownLocation(context)
        if (loc != null) {
          pinX = 0.50f
          pinY = 0.55f
          currentLat = loc.first
          currentLng = loc.second
          gpsStatusText = "GPS locked"
        } else {
          val coords = SmartParkConstants.PARK_BASE_COORDS[selectedPark] ?: (37.7694 to -122.4862)
          pinX = 0.52f
          pinY = 0.58f
          currentLat = coords.first
          currentLng = coords.second
          gpsStatusText = "Park GPS locked"
        }
      } else {
        val coords = SmartParkConstants.PARK_BASE_COORDS[selectedPark] ?: (37.7694 to -122.4862)
        pinX = 0.52f
        pinY = 0.58f
        currentLat = coords.first
        currentLng = coords.second
        gpsStatusText = "Park GPS locked"
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Intro & GPS Ready badge
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = stringResource(R.string.report_headline),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.report_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
          )
        }
        Surface(
          color = statusColors.successContainer,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(statusColors.success),
            )
            Text(
              text = stringResource(R.string.gps_ready),
              style = MaterialTheme.typography.labelSmall,
              color = statusColors.onSuccessContainer,
            )
          }
        }
      }
    }

    // 2. Park Selector Dropdown
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.select_park_label),
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurface,
        )
        ExposedDropdownMenuBox(
          expanded = parkDropdownExpanded,
          onExpandedChange = { parkDropdownExpanded = it },
        ) {
          OutlinedTextField(
            value = selectedPark,
            onValueChange = {},
            readOnly = true,
            trailingIcon = {
              ExposedDropdownMenuDefaults.TrailingIcon(expanded = parkDropdownExpanded)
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
                .testTag("park_selector_dropdown"),
          )
          ExposedDropdownMenu(
            expanded = parkDropdownExpanded,
            onDismissRequest = { parkDropdownExpanded = false },
            containerColor = colors.surfaceContainerLowest,
          ) {
            SmartParkConstants.PARKS.forEach { park ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = park,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                  )
                },
                onClick = {
                  selectedPark = park
                  parkDropdownExpanded = false
                  duplicateDismissed = false
                  val coords = SmartParkConstants.PARK_BASE_COORDS[park] ?: (37.7694 to -122.4862)
                  currentLat = coords.first
                  currentLng = coords.second
                  pinX = 0.52f
                  pinY = 0.58f
                  gpsStatusText = "Pin locked"
                },
              )
            }
          }
        }
      }
    }

    // 3. All 11 Issue Categories Grid (2 columns)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.category_section_label),
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurface,
        )
        val rows = SmartParkConstants.CATEGORIES.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          rows.forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              pair.forEach { category ->
                CategoryChipCard(
                  category = category,
                  selected = selectedCategoryId == category.id,
                  onClick = {
                    selectedCategoryId = category.id
                    showCategoryError = false
                    duplicateDismissed = false
                  },
                  modifier = Modifier.weight(1f),
                )
              }
              if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
        AnimatedVisibility(visible = showCategoryError) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Error,
              contentDescription = null,
              tint = colors.error,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.category_error),
              style = MaterialTheme.typography.bodySmall,
              color = colors.error,
            )
          }
        }
      }
    }

    // 4. Duplicate Prevention Warning Banner
    item {
      AnimatedVisibility(visible = duplicateMatch != null) {
        duplicateMatch?.let { match ->
          ParkCard(
            containerColor = statusColors.warningContainer,
            borderColor = statusColors.warning.copy(alpha = 0.35f),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = statusColors.onWarningContainer,
                modifier = Modifier.size(20.dp).padding(top = 2.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = stringResource(R.string.duplicate_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = statusColors.onWarningContainer,
                )
                Text(
                  text = "${match.id} (${match.status}) was already reported at ${match.park}.",
                  style = MaterialTheme.typography.bodySmall,
                  color = statusColors.onWarningContainer,
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TextButton(
                    onClick = onNavigateToMyComplaints,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("duplicate_track_btn"),
                  ) {
                    Text(
                      text = stringResource(R.string.duplicate_track_link),
                      style = MaterialTheme.typography.labelMedium,
                      color = statusColors.onWarningContainer,
                      textDecoration = TextDecoration.Underline,
                    )
                  }
                  TextButton(
                    onClick = { duplicateDismissed = true },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("duplicate_dismiss_btn"),
                  ) {
                    Text(
                      text = stringResource(R.string.duplicate_dismiss),
                      style = MaterialTheme.typography.labelMedium,
                      color = statusColors.onWarningContainer.copy(alpha = 0.85f),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 5. Exact GPS Location & Interactive Map Card
    item {
      ParkCard {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.gps_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
              )
              Text(
                text = stringResource(R.string.gps_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
              )
            }
            Surface(
              color = colors.secondaryContainer,
              shape = RoundedCornerShape(999.dp),
              modifier =
                Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = {
                      gpsStatusText = "Locating..."
                      val fineGranted =
                        ContextCompat.checkSelfPermission(
                          context,
                          Manifest.permission.ACCESS_FINE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                      val coarseGranted =
                        ContextCompat.checkSelfPermission(
                          context,
                          Manifest.permission.ACCESS_COARSE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                      if (fineGranted || coarseGranted) {
                        val loc = readLastKnownLocation(context)
                        if (loc != null) {
                          pinX = 0.50f
                          pinY = 0.55f
                          currentLat = loc.first
                          currentLng = loc.second
                          gpsStatusText = "GPS locked"
                        } else {
                          val coords =
                            SmartParkConstants.PARK_BASE_COORDS[selectedPark]
                              ?: (37.7694 to -122.4862)
                          pinX = 0.52f
                          pinY = 0.58f
                          currentLat = coords.first
                          currentLng = coords.second
                          gpsStatusText = "Park GPS locked"
                        }
                      } else {
                        locationPermissionLauncher.launch(
                          arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                          )
                        )
                      }
                    },
                  )
                  .testTag("use_gps_btn"),
            ) {
              Row(
                modifier =
                  Modifier
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.MyLocation,
                  contentDescription = null,
                  tint = colors.onSecondaryContainer,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.use_gps),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.onSecondaryContainer,
                )
              }
            }
          }

          InteractiveParkMap(
            pinXFraction = pinX,
            pinYFraction = pinY,
            onPinMoved = { xFrac, yFrac ->
              pinX = xFrac
              pinY = yFrac
              val coords =
                SmartParkConstants.PARK_BASE_COORDS[selectedPark] ?: (37.7694 to -122.4862)
              val latOffset = (0.50 - yFrac) * 0.012
              val lngOffset = (xFrac - 0.50) * 0.015
              currentLat = coords.first + latOffset
              currentLng = coords.second + lngOffset
              gpsStatusText = "Pin adjusted"
            },
          )

          // Coordinates readout row + View Pin in Maps link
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
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.PinDrop,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = PhotoUtils.formatCoordinates(currentLat, currentLng),
                style = MonoTextStyle,
                color = colors.onSurface,
              )
            }
            Text(
              text = gpsStatusText,
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurfaceVariant,
            )
          }

          // Search Nearby Parks in Google Maps (GPS option)
          Surface(
            color = colors.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
            modifier =
              Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  EmergencyNotificationHelper.openNearbyParksInMaps(
                    context = context,
                    lat = currentLat,
                    lng = currentLng,
                  )
                }
                .testTag("search_nearby_parks_maps_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Map,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text(
                text = stringResource(R.string.search_nearby_parks_maps),
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
              )
              Spacer(modifier = Modifier.size(4.dp))
              Icon(
                imageVector = Icons.Filled.Directions,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }

    // 6. Camera & Photo Evidence
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.photo_evidence_label),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface,
          )
          Text(
            text = stringResource(R.string.photo_evidence_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PhotoActionButton(
            label = stringResource(R.string.take_photo),
            icon = Icons.Filled.PhotoCamera,
            onClick = {
              try {
                val uri = PhotoUtils.createTempCameraUri(context)
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
              } catch (_: Exception) {
                galleryLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
            },
            testTag = "take_photo_btn",
            modifier = Modifier.weight(1f),
          )
          PhotoActionButton(
            label = stringResource(R.string.upload_gallery),
            icon = Icons.Filled.PhotoLibrary,
            onClick = {
              galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            testTag = "upload_gallery_btn",
            modifier = Modifier.weight(1f),
          )
        }

        AnimatedVisibility(visible = photoUri.isNotBlank()) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(176.dp),
          ) {
            ParkPhoto(
              photoRef = photoUri,
              contentDescription = "Uploaded problem photo",
              modifier = Modifier.fillMaxSize(),
              cornerRadius = 14,
            )
            Box(
              modifier =
                Modifier
                  .align(Alignment.TopEnd)
                  .padding(6.dp),
            ) {
              IconButton(
                onClick = { photoUri = "" },
                modifier =
                  Modifier
                    .clip(CircleShape)
                    .background(colors.inverseSurface.copy(alpha = 0.85f))
                    .testTag("remove_photo_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = stringResource(R.string.remove_photo),
                  tint = colors.inverseOnSurface,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }

    // 7. Short Description & Character Counter
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.description_label),
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurface,
        )
        OutlinedTextField(
          value = description,
          onValueChange = {
            if (it.length <= 240) {
              description = it
              if (it.trim().length >= 10) {
                showDescriptionError = false
              }
            }
          },
          placeholder = {
            Text(
              text = stringResource(R.string.description_placeholder),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onSurfaceVariant,
            )
          },
          minLines = 3,
          maxLines = 5,
          shape = RoundedCornerShape(12.dp),
          isError = showDescriptionError,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = colors.surfaceContainerLowest,
              unfocusedContainerColor = colors.surfaceContainerLowest,
              focusedBorderColor = colors.primary,
              unfocusedBorderColor = colors.outlineVariant,
            ),
          modifier = Modifier.fillMaxWidth().testTag("description_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (showDescriptionError) {
            Text(
              text = stringResource(R.string.description_error),
              style = MaterialTheme.typography.bodySmall,
              color = colors.error,
            )
          } else {
            Spacer(modifier = Modifier.widthIn(min = 1.dp))
          }
          Text(
            text = "${description.length}/240",
            style = MonoTextStyle,
            color = colors.onSurfaceVariant,
          )
        }
      }
    }

    // 8. Urgent Safety Hazard Checkbox
    item {
      Surface(
        color = colors.surfaceContainerLowest,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isUrgent) colors.error else colors.outlineVariant),
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { isUrgent = !isUrgent }
            .testTag("urgent_hazard_row"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Checkbox(
            checked = isUrgent,
            onCheckedChange = { isUrgent = it },
            colors = CheckboxDefaults.colors(checkedColor = colors.error),
            modifier = Modifier.testTag("urgent_checkbox"),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.urgent_title),
              style = MaterialTheme.typography.titleSmall,
              color = colors.onSurface,
            )
            Text(
              text = stringResource(R.string.urgent_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurfaceVariant,
            )
          }
        }
      }
    }

    // 9. Submit Complaint Button
    item {
      Button(
        onClick = {
          onClearSubmissionFeedback()
          val catValid = selectedCategoryId.isNotBlank()
          val descValid = description.trim().length >= 10
          showCategoryError = !catValid
          showDescriptionError = !descValid
          if (catValid && descValid) {
            if (isUrgent &&
              Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
              !EmergencyNotificationHelper.hasNotificationPermission(context)
            ) {
              notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onSubmitComplaint(
              selectedPark,
              selectedCategoryId,
              description,
              currentLat,
              currentLng,
              photoUri,
              isUrgent,
            ) {
              selectedCategoryId = ""
              description = ""
              photoUri = ""
              isUrgent = false
              duplicateDismissed = false
            }
          }
        },
        enabled = !isSubmitting,
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
          ),
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("submit_complaint_btn"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            color = colors.onPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = stringResource(R.string.submitting),
            style = MaterialTheme.typography.labelLarge,
          )
        } else {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = stringResource(R.string.submit_complaint),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }

    // 10. Success Banner Card
    item {
      AnimatedVisibility(visible = lastSubmission != null) {
        lastSubmission?.let { feedback ->
          ParkCard(
            containerColor = statusColors.successContainer,
            borderColor = statusColors.success.copy(alpha = 0.35f),
            modifier = Modifier.testTag("submission_success_banner"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = statusColors.onSuccessContainer,
                  modifier = Modifier.size(24.dp),
                )
                Text(
                  text = stringResource(R.string.complaint_submitted_title),
                  style = MaterialTheme.typography.titleLarge,
                  color = statusColors.onSuccessContainer,
                )
              }
              Text(
                text =
                  "${feedback.complaintId} registered for ${feedback.park}. Guard ${feedback.assignedGuard} has been notified.",
                style = MaterialTheme.typography.bodyMedium,
                color = statusColors.onSuccessContainer,
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(
                  onClick = onNavigateToMyComplaints,
                  shape = RoundedCornerShape(10.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = statusColors.success,
                      contentColor = statusColors.onSuccess,
                    ),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("success_track_btn"),
                ) {
                  Text(
                    text = stringResource(R.string.track_status),
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
                Surface(
                  color = colors.surfaceContainerLowest,
                  shape = RoundedCornerShape(10.dp),
                  modifier =
                    Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .clickable(onClick = onNavigateToGuardDashboard)
                      .testTag("success_view_guard_btn"),
                ) {
                  Box(
                    modifier =
                      Modifier
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = stringResource(R.string.view_in_guard_app),
                      style = MaterialTheme.typography.labelMedium,
                      color = statusColors.onSuccessContainer,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(8.dp)) }
  }
}

@Composable
private fun CategoryChipCard(
  category: IssueCategory,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val bg = if (selected) colors.primary else colors.surfaceContainerLowest
  val fg = if (selected) colors.onPrimary else colors.onSurface
  val border = if (selected) colors.primary else colors.outlineVariant

  Surface(
    color = bg,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, border),
    modifier =
      modifier
        .heightIn(min = 52.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          role = Role.Button,
          onClick = onClick,
        )
        .semantics { this.selected = selected }
        .testTag("category_${category.label.lowercase().replace(" ", "_").replace("&", "and")}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = category.icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = category.label,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PhotoActionButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    color = colors.surfaceContainerLowest,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, colors.outlineVariant),
    modifier =
      modifier
        .heightIn(min = 50.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          role = Role.Button,
          onClick = onClick,
        )
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.primary,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.size(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurface,
        maxLines = 1,
      )
    }
  }
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
  return try {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = lm.getProviders(true)
    val best =
      providers
        .mapNotNull { lm.getLastKnownLocation(it) }
        .minByOrNull { it.accuracy }
    best?.let { it.latitude to it.longitude }
  } catch (_: Exception) {
    null
  }
}
