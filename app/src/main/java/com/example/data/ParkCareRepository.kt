package com.example.data

import kotlinx.coroutines.flow.Flow

class ParkCareRepository(private val dao: ParkCareDao) {
  val complaints: Flow<List<ComplaintEntity>> = dao.observeComplaints()
  val guards: Flow<List<GuardEntity>> = dao.observeGuards()
  val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()

  suspend fun ensureSeeded() {
    if (dao.countComplaints() == 0) {
      val now = System.currentTimeMillis()
      dao.insertComplaints(
        listOf(
          ComplaintEntity(
            id = "#PK-2048",
            category = "Overflowing dustbins",
            park = "Central Botanical Park",
            locationNote = "North Gate Fountain",
            lat = 37.7694,
            lng = -122.4862,
            description = "Two bins near the fountain walkway are overflowing onto the path.",
            photoUri = SmartParkConstants.RES_DUSTBIN,
            beforePhotoUri = SmartParkConstants.RES_DUSTBIN,
            afterPhotoUri = "",
            resolutionNote = "",
            status = ComplaintStatus.ASSIGNED,
            urgent = false,
            assignedGuard = "Marcus Chen",
            createdAt = "Today, 09:42 AM",
            sortOrder = now - 1000L,
          ),
          ComplaintEntity(
            id = "#PK-2047",
            category = "Broken playground equipment",
            park = "Oakwood Kids Zone",
            locationNote = "Swing Bay B",
            lat = 37.7712,
            lng = -122.4815,
            description = "Left swing chain detached from top crossbar. Needs immediate safety lock.",
            photoUri = SmartParkConstants.RES_PLAYGROUND,
            beforePhotoUri = SmartParkConstants.RES_PLAYGROUND,
            afterPhotoUri = "",
            resolutionNote = "",
            status = ComplaintStatus.IN_PROGRESS,
            urgent = true,
            assignedGuard = "Elena Rostova",
            createdAt = "Today, 08:15 AM",
            sortOrder = now - 2000L,
          ),
          ComplaintEntity(
            id = "#PK-2046",
            category = "Damaged benches",
            park = "Riverside Meadow",
            locationNote = "West Lawn Path",
            lat = 37.7678,
            lng = -122.4901,
            description = "Wooden bench slat cracked in half along the main lawn walkway.",
            photoUri = SmartParkConstants.RES_BENCH,
            beforePhotoUri = SmartParkConstants.RES_BENCH,
            afterPhotoUri = SmartParkConstants.RES_RESOLVED_BENCH,
            resolutionNote =
              "Replaced broken cedar slat, tightened carriage bolts, and sealed wood.",
            status = ComplaintStatus.RESOLVED,
            urgent = false,
            assignedGuard = "Elena Rostova",
            createdAt = "Yesterday, 04:20 PM",
            sortOrder = now - 3000L,
          ),
        )
      )
    }

    if (dao.countGuards() == 0) {
      dao.insertGuards(
        listOf(
          GuardEntity("G-1", "Marcus Chen", "Central Botanical Park", onDuty = true, resolvedCount = 18),
          GuardEntity("G-2", "Elena Rostova", "Oakwood Kids Zone", onDuty = true, resolvedCount = 24),
          GuardEntity("G-3", "David Okafor", "Eastgate Trailhead", onDuty = false, resolvedCount = 12),
        )
      )
    }

    if (dao.countNotifications() == 0) {
      val now = System.currentTimeMillis()
      dao.insertNotifications(
        listOf(
          NotificationEntity(
            id = "N-1",
            guard = "Elena Rostova & Park Admin",
            message = "URGENT: Broken playground equipment at Oakwood Kids Zone (#PK-2047)",
            unread = true,
            createdAtMillis = now,
          ),
          NotificationEntity(
            id = "N-2",
            guard = "Marcus Chen",
            message = "Assigned #PK-2048 (Overflowing dustbins) at Central Botanical Park",
            unread = false,
            createdAtMillis = now - 60000L,
          ),
        )
      )
    }
  }

  suspend fun submitComplaint(
    park: String,
    category: String,
    description: String,
    lat: Double,
    lng: Double,
    photoUri: String,
    urgent: Boolean,
  ): ComplaintEntity {
    val count = dao.countComplaints()
    val newId = "#PK-${2049 + count}"
    val guards = dao.getGuardsOnce()
    val assignedGuardObj =
      guards.firstOrNull { it.park == park && it.onDuty } ?: guards.firstOrNull()
    val guardName = assignedGuardObj?.name ?: "Marcus Chen"
    val effectivePhoto = photoUri.ifBlank { SmartParkConstants.RES_DUSTBIN }
    val now = System.currentTimeMillis()

    val entity =
      ComplaintEntity(
        id = newId,
        category = category,
        park = park,
        locationNote = "Adjusted Map Pin",
        lat = lat,
        lng = lng,
        description = description.trim(),
        photoUri = effectivePhoto,
        beforePhotoUri = effectivePhoto,
        afterPhotoUri = "",
        resolutionNote = "",
        status = ComplaintStatus.SUBMITTED,
        urgent = urgent,
        assignedGuard = guardName,
        createdAt = "Just now",
        sortOrder = now,
      )
    dao.insertComplaint(entity)

    if (urgent) {
      dao.insertNotifications(
        listOf(
          NotificationEntity(
            id = "N-${now}_guard",
            guard = guardName,
            message = "URGENT Guard Alert: $category at $park ($newId)",
            unread = true,
            createdAtMillis = now + 1L,
          ),
          NotificationEntity(
            id = "N-${now}_admin",
            guard = "Park Admin",
            message = "URGENT Admin Alert: $category at $park ($newId) — notified $guardName",
            unread = true,
            createdAtMillis = now,
          ),
        )
      )
    } else {
      dao.insertNotification(
        NotificationEntity(
          id = "N-$now",
          guard = "$guardName & Park Admin",
          message = "$category at $park ($newId)",
          unread = true,
          createdAtMillis = now,
        )
      )
    }
    return entity
  }

  suspend fun startRepair(complaintId: String) {
    dao.updateComplaintStatus(complaintId, ComplaintStatus.IN_PROGRESS)
  }

  suspend fun resolveComplaint(
    complaintId: String,
    beforePhotoUri: String,
    afterPhotoUri: String,
    resolutionNote: String,
  ) {
    val item = dao.getComplaintById(complaintId) ?: return
    val finalBefore = beforePhotoUri.ifBlank { item.beforePhotoUri }
    dao.resolveComplaint(
      id = complaintId,
      status = ComplaintStatus.RESOLVED,
      beforePhotoUri = finalBefore,
      afterPhotoUri = afterPhotoUri,
      note = resolutionNote.trim(),
    )
    dao.incrementGuardResolvedCount(item.assignedGuard)
    val now = System.currentTimeMillis()
    dao.insertNotification(
      NotificationEntity(
        id = "N-$now",
        guard = item.assignedGuard,
        message = "Resolved ${item.id} (${item.category}) at ${item.park} — proof uploaded",
        unread = false,
        createdAtMillis = now,
      )
    )
  }

  suspend fun assignGuard(complaintId: String, guardName: String): ComplaintEntity? {
    val item = dao.getComplaintById(complaintId) ?: return null
    val newStatus =
      if (item.status == ComplaintStatus.SUBMITTED) ComplaintStatus.ASSIGNED else item.status
    dao.assignGuard(complaintId, guardName, newStatus)
    val now = System.currentTimeMillis()
    val prefix = if (item.urgent) "URGENT Dispatch: " else "Assigned: "
    dao.insertNotification(
      NotificationEntity(
        id = "N-$now",
        guard = guardName,
        message = "$prefix${item.id} (${item.category}) at ${item.park}",
        unread = true,
        createdAtMillis = now,
      )
    )
    return item.copy(assignedGuard = guardName, status = newStatus)
  }

  suspend fun toggleGuardDuty(guardId: String, currentlyOnDuty: Boolean) {
    dao.updateGuardDuty(guardId, !currentlyOnDuty)
  }

  suspend fun markNotificationsRead() {
    dao.markAllNotificationsRead()
  }
}
