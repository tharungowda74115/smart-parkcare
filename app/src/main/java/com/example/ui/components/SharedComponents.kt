package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppRole
import com.example.data.ComplaintStatus
import com.example.data.PublicTab
import com.example.data.SmartParkConstants
import com.example.ui.theme.ParkTheme
import com.example.ui.theme.RedHatTextFontFamily

@Composable
fun SmartParkTopBar(
  title: String,
  subtitle: String,
  leadingIcon: ImageVector,
  activeRole: AppRole,
  onSelectRole: (AppRole) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    color = colors.surfaceContainerLowest,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f, fill = false),
        ) {
          Box(
            modifier =
              Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = leadingIcon,
              contentDescription = null,
              tint = colors.onPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.padding(end = 6.dp)) {
            Text(
              text = title,
              fontFamily = RedHatTextFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              lineHeight = 19.sp,
              color = colors.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 11.sp,
              lineHeight = 14.sp,
              color = colors.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Role Switcher Pill (Public | Guard | Admin)
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(colors.surfaceContainerLow)
              .border(1.dp, colors.outlineVariant, RoundedCornerShape(999.dp))
              .padding(3.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          RolePillButton(
            label = stringResource(R.string.role_public),
            selected = activeRole == AppRole.PUBLIC,
            onClick = { onSelectRole(AppRole.PUBLIC) },
            testTag = "role_public_btn",
          )
          RolePillButton(
            label = stringResource(R.string.role_guard),
            selected = activeRole == AppRole.GUARD,
            onClick = { onSelectRole(AppRole.GUARD) },
            testTag = "role_guard_btn",
          )
          RolePillButton(
            label = stringResource(R.string.role_admin),
            selected = activeRole == AppRole.ADMIN,
            onClick = { onSelectRole(AppRole.ADMIN) },
            testTag = "role_admin_btn",
          )
        }
      }
      HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
    }
  }
}

@Composable
private fun RolePillButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = MaterialTheme.colorScheme
  val bg = if (selected) colors.primary else Color.Transparent
  val fg = if (selected) colors.onPrimary else colors.onSurfaceVariant
  Box(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(999.dp))
        .background(bg)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          role = Role.Tab,
          onClick = onClick,
        )
        .semantics { this.selected = selected }
        .testTag(testTag)
        .padding(horizontal = 9.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      maxLines = 1,
    )
  }
}

@Composable
fun PublicBottomNav(
  activeTab: PublicTab,
  onSelectTab: (PublicTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    color = colors.surfaceContainerLowest,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.navigationBarsPadding()) {
      HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PublicNavItem(
          label = stringResource(R.string.nav_report_issue),
          icon =
            if (activeTab == PublicTab.REPORT) Icons.Filled.AddCircle
            else Icons.Outlined.AddCircleOutline,
          selected = activeTab == PublicTab.REPORT,
          onClick = { onSelectTab(PublicTab.REPORT) },
          testTag = "nav_report_issue",
          modifier = Modifier.weight(1f),
        )
        PublicNavItem(
          label = stringResource(R.string.nav_my_complaints),
          icon =
            if (activeTab == PublicTab.COMPLAINTS) Icons.Filled.TrackChanges
            else Icons.Outlined.TrackChanges,
          selected = activeTab == PublicTab.COMPLAINTS,
          onClick = { onSelectTab(PublicTab.COMPLAINTS) },
          testTag = "nav_my_complaints",
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun PublicNavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val bg =
    if (selected) colors.secondaryContainer.copy(alpha = 0.55f) else Color.Transparent
  val fg = if (selected) colors.primary else colors.onSurfaceVariant

  Column(
    modifier =
      modifier
        .heightIn(min = 52.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(bg)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          role = Role.Tab,
          onClick = onClick,
        )
        .semantics { this.selected = selected }
        .testTag(testTag)
        .padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = fg,
      modifier = Modifier.size(22.dp),
    )
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      maxLines = 1,
    )
  }
}

@Composable
fun SegmentedTabBar(
  tabs: List<String>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "tab",
) {
  val colors = MaterialTheme.colorScheme
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(colors.surfaceContainerLow)
        .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
        .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    tabs.forEachIndexed { index, label ->
      val selected = index == selectedIndex
      Box(
        modifier =
          Modifier
            .weight(1f)
            .heightIn(min = 40.dp)
            .minimumInteractiveComponentSize()
            .then(
              if (selected) {
                Modifier
                  .shadow(1.dp, RoundedCornerShape(8.dp))
                  .clip(RoundedCornerShape(8.dp))
                  .background(colors.surfaceContainerLowest)
              } else {
                Modifier.clip(RoundedCornerShape(8.dp))
              }
            )
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(bounded = true),
              role = Role.Tab,
              onClick = { onSelect(index) },
            )
            .semantics { this.selected = selected }
            .testTag("${testTagPrefix}_$index")
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = if (selected) colors.onSurface else colors.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun StatusBadge(
  status: String,
  showIcon: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val statusColors = ParkTheme.status
  val (container, content, icon) =
    when (status) {
      ComplaintStatus.RESOLVED ->
        Triple(
          statusColors.successContainer,
          statusColors.onSuccessContainer,
          Icons.Filled.CheckCircle,
        )
      ComplaintStatus.IN_PROGRESS ->
        Triple(
          statusColors.warningContainer,
          statusColors.onWarningContainer,
          Icons.Filled.Engineering,
        )
      else ->
        Triple(
          statusColors.infoContainer,
          statusColors.onInfoContainer,
          Icons.Filled.Schedule,
        )
    }

  Surface(
    color = container,
    shape = RoundedCornerShape(999.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (showIcon) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = content,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = status,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun ParkCard(
  modifier: Modifier = Modifier,
  borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
  containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
  content: @Composable () -> Unit,
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier.fillMaxWidth(),
  ) {
    content()
  }
}

@Composable
fun ParkPhoto(
  photoRef: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
  cornerRadius: Int = 12,
) {
  val model = SmartParkConstants.resolvePhotoModel(photoRef)
  val fallbackRes =
    when (photoRef) {
      SmartParkConstants.RES_PLAYGROUND -> R.drawable.img_issue_playground
      SmartParkConstants.RES_BENCH -> R.drawable.img_issue_bench
      SmartParkConstants.RES_RESOLVED_BENCH -> R.drawable.img_resolved_bench
      else -> R.drawable.img_issue_dustbin
    }
  val previewPainter =
    if (LocalInspectionMode.current) painterResource(fallbackRes) else null

  AsyncImage(
    model = model,
    contentDescription = contentDescription,
    placeholder = previewPainter,
    error = painterResource(fallbackRes),
    contentScale = ContentScale.Crop,
    modifier =
      modifier
        .clip(RoundedCornerShape(cornerRadius.dp))
        .border(1.dp, borderColor, RoundedCornerShape(cornerRadius.dp)),
  )
}

fun topBarIconForRole(role: AppRole): ImageVector =
  when (role) {
    AppRole.PUBLIC -> Icons.Filled.Park
    AppRole.GUARD -> Icons.Filled.Shield
    AppRole.ADMIN -> Icons.Filled.AdminPanelSettings
  }
