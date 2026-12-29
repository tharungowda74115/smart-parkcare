package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AdminTab
import com.example.data.AppRole
import com.example.data.ComplaintEntity
import com.example.data.ComplaintFilter
import com.example.data.ComplaintStatus
import com.example.data.GuardEntity
import com.example.data.GuardQueueTab
import com.example.data.NotificationEntity
import com.example.data.ParkCareRepository
import com.example.data.PublicTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubmissionFeedback(
  val complaintId: String,
  val park: String,
  val assignedGuard: String,
)

class SmartParkViewModel(private val repository: ParkCareRepository) : ViewModel() {

  val complaints: StateFlow<List<ComplaintEntity>> =
    repository.complaints.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val guards: StateFlow<List<GuardEntity>> =
    repository.guards.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val notifications: StateFlow<List<NotificationEntity>> =
    repository.notifications.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _activeRole = MutableStateFlow(AppRole.PUBLIC)
  val activeRole: StateFlow<AppRole> = _activeRole.asStateFlow()

  private val _publicTab = MutableStateFlow(PublicTab.REPORT)
  val publicTab: StateFlow<PublicTab> = _publicTab.asStateFlow()

  private val _complaintFilter = MutableStateFlow(ComplaintFilter.ALL)
  val complaintFilter: StateFlow<ComplaintFilter> = _complaintFilter.asStateFlow()

  private val _trackingQuery = MutableStateFlow("")
  val trackingQuery: StateFlow<String> = _trackingQuery.asStateFlow()

  private val _guardTab = MutableStateFlow(GuardQueueTab.NEW_URGENT)
  val guardTab: StateFlow<GuardQueueTab> = _guardTab.asStateFlow()

  private val _adminTab = MutableStateFlow(AdminTab.COMPLAINTS)
  val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

  private val _adminParkFilter = MutableStateFlow("all")
  val adminParkFilter: StateFlow<String> = _adminParkFilter.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _lastSubmission = MutableStateFlow<SubmissionFeedback?>(null)
  val lastSubmission: StateFlow<SubmissionFeedback?> = _lastSubmission.asStateFlow()

  private val _adminDispatchMessage = MutableStateFlow<String?>(null)
  val adminDispatchMessage: StateFlow<String?> = _adminDispatchMessage.asStateFlow()

  private val _reportSnapshotMessage = MutableStateFlow<String?>(null)
  val reportSnapshotMessage: StateFlow<String?> = _reportSnapshotMessage.asStateFlow()

  init {
    viewModelScope.launch { repository.ensureSeeded() }
  }

  fun selectRole(role: AppRole) {
    _activeRole.value = role
  }

  fun markAllAlertsRead() {
    viewModelScope.launch { repository.markNotificationsRead() }
  }

  fun selectPublicTab(tab: PublicTab) {
    _activeRole.value = AppRole.PUBLIC
    _publicTab.value = tab
  }

  fun selectComplaintFilter(filter: ComplaintFilter) {
    _complaintFilter.value = filter
  }

  fun setTrackingQuery(query: String) {
    _trackingQuery.value = query
  }

  fun selectGuardTab(tab: GuardQueueTab) {
    _guardTab.value = tab
  }

  fun selectAdminTab(tab: AdminTab) {
    _adminTab.value = tab
  }

  fun setAdminParkFilter(park: String) {
    _adminParkFilter.value = park
  }

  fun clearAdminDispatchMessage() {
    _adminDispatchMessage.value = null
  }

  fun submitComplaint(
    park: String,
    category: String,
    description: String,
    lat: Double,
    lng: Double,
    photoUri: String,
    urgent: Boolean,
    onSubmittedEntity: (ComplaintEntity) -> Unit = {},
    onComplete: () -> Unit,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      delay(280)
      val created =
        repository.submitComplaint(
          park = park,
          category = category,
          description = description,
          lat = lat,
          lng = lng,
          photoUri = photoUri,
          urgent = urgent,
        )
      _lastSubmission.value =
        SubmissionFeedback(
          complaintId = created.id,
          park = created.park,
          assignedGuard = created.assignedGuard,
        )
      _isSubmitting.value = false
      onSubmittedEntity(created)
      onComplete()
    }
  }

  fun clearSubmissionFeedback() {
    _lastSubmission.value = null
  }

  fun startRepair(complaintId: String) {
    viewModelScope.launch {
      repository.startRepair(complaintId)
      _guardTab.value = GuardQueueTab.IN_PROGRESS
    }
  }

  fun resolveComplaint(
    complaintId: String,
    beforePhotoUri: String,
    afterPhotoUri: String,
    note: String,
  ) {
    viewModelScope.launch {
      repository.resolveComplaint(complaintId, beforePhotoUri, afterPhotoUri, note)
      _guardTab.value = GuardQueueTab.RESOLVED
    }
  }

  fun assignGuard(
    complaintId: String,
    guardName: String,
    onAssigned: (ComplaintEntity) -> Unit = {},
  ) {
    viewModelScope.launch {
      val updated = repository.assignGuard(complaintId, guardName)
      if (updated != null) {
        _adminDispatchMessage.value =
          "Dispatched $guardName to ${updated.id} (${updated.category}). Alert sent."
        onAssigned(updated)
      }
    }
  }

  fun toggleGuardDuty(guard: GuardEntity) {
    viewModelScope.launch { repository.toggleGuardDuty(guard.id, guard.onDuty) }
  }

  fun generateReportSnapshot() {
    val all = complaints.value
    val open = all.count { it.status != ComplaintStatus.RESOLVED }
    val resolved = all.count { it.status == ComplaintStatus.RESOLVED }
    val cleanliness = computeCleanlinessIndex(all)
    _reportSnapshotMessage.value =
      "Report compiled: ${all.size} total complaints ($open open, $resolved resolved) tracked across 4 municipal parks ($cleanliness% cleanliness index)."
  }

  fun computeCleanlinessIndex(list: List<ComplaintEntity>): Int {
    if (list.isEmpty()) return 100
    val resolvedCount = list.count { it.status == ComplaintStatus.RESOLVED }
    val ratio = resolvedCount.toFloat() / list.size.toFloat()
    return (88 + (ratio * 12)).toInt().coerceIn(75, 100)
  }

  class Factory(private val repository: ParkCareRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return SmartParkViewModel(repository) as T
    }
  }
}
