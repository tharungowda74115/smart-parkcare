package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ParkCareDao {
  @Query("SELECT * FROM complaints ORDER BY sortOrder DESC")
  fun observeComplaints(): Flow<List<ComplaintEntity>>

  @Query("SELECT COUNT(*) FROM complaints")
  suspend fun countComplaints(): Int

  @Query("SELECT * FROM complaints WHERE id = :id LIMIT 1")
  suspend fun getComplaintById(id: String): ComplaintEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertComplaint(complaint: ComplaintEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertComplaints(complaints: List<ComplaintEntity>)

  @Query("UPDATE complaints SET status = :status WHERE id = :id")
  suspend fun updateComplaintStatus(id: String, status: String)

  @Query("UPDATE complaints SET assignedGuard = :guardName, status = :status WHERE id = :id")
  suspend fun assignGuard(id: String, guardName: String, status: String)

  @Query(
    "UPDATE complaints SET status = :status, beforePhotoUri = :beforePhotoUri, afterPhotoUri = :afterPhotoUri, resolutionNote = :note WHERE id = :id"
  )
  suspend fun resolveComplaint(
    id: String,
    status: String,
    beforePhotoUri: String,
    afterPhotoUri: String,
    note: String,
  )

  @Query("SELECT * FROM guards ORDER BY id ASC")
  fun observeGuards(): Flow<List<GuardEntity>>

  @Query("SELECT * FROM guards ORDER BY id ASC")
  suspend fun getGuardsOnce(): List<GuardEntity>

  @Query("SELECT COUNT(*) FROM guards")
  suspend fun countGuards(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGuards(guards: List<GuardEntity>)

  @Query("UPDATE guards SET onDuty = :onDuty WHERE id = :id")
  suspend fun updateGuardDuty(id: String, onDuty: Boolean)

  @Query("UPDATE guards SET resolvedCount = resolvedCount + 1 WHERE name = :guardName")
  suspend fun incrementGuardResolvedCount(guardName: String)

  @Query("SELECT * FROM notifications ORDER BY createdAtMillis DESC")
  fun observeNotifications(): Flow<List<NotificationEntity>>

  @Query("SELECT COUNT(*) FROM notifications")
  suspend fun countNotifications(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: NotificationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotifications(notifications: List<NotificationEntity>)

  @Query("UPDATE notifications SET unread = 0")
  suspend fun markAllNotificationsRead()
}
