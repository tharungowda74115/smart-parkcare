package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppRole
import com.example.data.ParkCareDatabase
import com.example.data.ParkCareRepository
import com.example.data.PublicTab
import com.example.ui.SmartParkViewModel
import com.example.ui.components.PublicBottomNav
import com.example.ui.components.SmartParkTopBar
import com.example.ui.components.topBarIconForRole
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.GuardDashboardScreen
import com.example.ui.screens.MyComplaintsScreen
import com.example.ui.screens.ReportProblemScreen
import com.example.ui.theme.SmartParkCareTheme
import com.example.util.EmergencyNotificationHelper

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    EmergencyNotificationHelper.ensureChannel(applicationContext)

    val database = ParkCareDatabase.getDatabase(applicationContext)
    val repository = ParkCareRepository(database.parkCareDao())

    setContent {
      SmartParkCareTheme {
        val vm: SmartParkViewModel =
          viewModel(factory = SmartParkViewModel.Factory(repository))
        SmartParkCareApp(viewModel = vm)
      }
    }
  }
}

@Composable
fun SmartParkCareApp(viewModel: SmartParkViewModel) {
  val context = LocalContext.current
  val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
  val publicTab by viewModel.publicTab.collectAsStateWithLifecycle()
  val complaints by viewModel.complaints.collectAsStateWithLifecycle()
  val guards by viewModel.guards.collectAsStateWithLifecycle()
  val notifications by viewModel.notifications.collectAsStateWithLifecycle()
  val complaintFilter by viewModel.complaintFilter.collectAsStateWithLifecycle()
  val trackingQuery by viewModel.trackingQuery.collectAsStateWithLifecycle()
  val guardTab by viewModel.guardTab.collectAsStateWithLifecycle()
  val adminTab by viewModel.adminTab.collectAsStateWithLifecycle()
  val adminParkFilter by viewModel.adminParkFilter.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
  val lastSubmission by viewModel.lastSubmission.collectAsStateWithLifecycle()
  val adminDispatchMessage by viewModel.adminDispatchMessage.collectAsStateWithLifecycle()
  val reportSnapshotMessage by viewModel.reportSnapshotMessage.collectAsStateWithLifecycle()

  BackHandler(enabled = activeRole != AppRole.PUBLIC || publicTab != PublicTab.REPORT) {
    if (activeRole != AppRole.PUBLIC) {
      viewModel.selectRole(AppRole.PUBLIC)
    } else if (publicTab != PublicTab.REPORT) {
      viewModel.selectPublicTab(PublicTab.REPORT)
    }
  }

  val topBarTitle =
    when (activeRole) {
      AppRole.PUBLIC -> stringResource(R.string.app_name)
      AppRole.GUARD -> stringResource(R.string.header_guard_title)
      AppRole.ADMIN -> stringResource(R.string.header_admin_title)
    }

  val topBarSubtitle =
    when (activeRole) {
      AppRole.PUBLIC ->
        if (publicTab == PublicTab.REPORT) {
          stringResource(R.string.header_public_report_subtitle)
        } else {
          stringResource(R.string.header_public_tracking_subtitle)
        }
      AppRole.GUARD -> stringResource(R.string.header_guard_subtitle)
      AppRole.ADMIN -> stringResource(R.string.header_admin_subtitle)
    }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      SmartParkTopBar(
        title = topBarTitle,
        subtitle = topBarSubtitle,
        leadingIcon = topBarIconForRole(activeRole),
        activeRole = activeRole,
        onSelectRole = viewModel::selectRole,
      )
    },
    bottomBar = {
      if (activeRole == AppRole.PUBLIC) {
        PublicBottomNav(
          activeTab = publicTab,
          onSelectTab = viewModel::selectPublicTab,
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val contentModifier = Modifier.fillMaxSize().widthIn(max = 600.dp)
      when (activeRole) {
        AppRole.PUBLIC -> {
          when (publicTab) {
            PublicTab.REPORT -> {
              ReportProblemScreen(
                complaints = complaints,
                isSubmitting = isSubmitting,
                lastSubmission = lastSubmission,
                onSubmitComplaint = { park, category, desc, lat, lng, photoUri, urgent, onReset ->
                  viewModel.submitComplaint(
                    park = park,
                    category = category,
                    description = desc,
                    lat = lat,
                    lng = lng,
                    photoUri = photoUri,
                    urgent = urgent,
                    onSubmittedEntity = { created ->
                      if (created.urgent) {
                        EmergencyNotificationHelper.sendEmergencyAlerts(
                          context = context,
                          complaintId = created.id,
                          category = created.category,
                          park = created.park,
                          assignedGuard = created.assignedGuard,
                        )
                      } else {
                        EmergencyNotificationHelper.sendDispatchNotification(
                          context = context,
                          complaintId = created.id,
                          category = created.category,
                          park = created.park,
                          assignedGuard = created.assignedGuard,
                          urgent = false,
                        )
                      }
                    },
                    onComplete = onReset,
                  )
                },
                onClearSubmissionFeedback = viewModel::clearSubmissionFeedback,
                onNavigateToMyComplaints = { viewModel.selectPublicTab(PublicTab.COMPLAINTS) },
                onNavigateToGuardDashboard = { viewModel.selectRole(AppRole.GUARD) },
                modifier = contentModifier,
              )
            }
            PublicTab.COMPLAINTS -> {
              MyComplaintsScreen(
                complaints = complaints,
                activeFilter = complaintFilter,
                trackingQuery = trackingQuery,
                onSelectFilter = viewModel::selectComplaintFilter,
                onTrackingQueryChange = viewModel::setTrackingQuery,
                onNavigateToReport = { viewModel.selectPublicTab(PublicTab.REPORT) },
                modifier = contentModifier,
              )
            }
          }
        }
        AppRole.GUARD -> {
          GuardDashboardScreen(
            complaints = complaints,
            notifications = notifications,
            activeTab = guardTab,
            onSelectTab = viewModel::selectGuardTab,
            onStartRepair = viewModel::startRepair,
            onResolveComplaint = viewModel::resolveComplaint,
            onMarkAllAlertsRead = viewModel::markAllAlertsRead,
            modifier = contentModifier,
          )
        }
        AppRole.ADMIN -> {
          AdminDashboardScreen(
            complaints = complaints,
            guards = guards,
            notifications = notifications,
            cleanlinessIndex = viewModel.computeCleanlinessIndex(complaints),
            activeTab = adminTab,
            parkFilter = adminParkFilter,
            dispatchMessage = adminDispatchMessage,
            reportSnapshotMessage = reportSnapshotMessage,
            onSelectTab = viewModel::selectAdminTab,
            onSetParkFilter = viewModel::setAdminParkFilter,
            onAssignGuard = { id, guardName ->
              viewModel.assignGuard(id, guardName) { updated ->
                EmergencyNotificationHelper.sendDispatchNotification(
                  context = context,
                  complaintId = updated.id,
                  category = updated.category,
                  park = updated.park,
                  assignedGuard = updated.assignedGuard,
                  urgent = updated.urgent,
                )
              }
            },
            onToggleGuardDuty = viewModel::toggleGuardDuty,
            onMarkAllAlertsRead = viewModel::markAllAlertsRead,
            onGenerateReport = viewModel::generateReportSnapshot,
            modifier = contentModifier,
          )
        }
      }
    }
  }
}
