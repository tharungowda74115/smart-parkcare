package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "complaints")
data class ComplaintEntity(
  @PrimaryKey val id: String,
  val category: String,
  val park: String,
  val locationNote: String,
  val lat: Double,
  val lng: Double,
  val description: String,
  val photoUri: String,
  val beforePhotoUri: String,
  val afterPhotoUri: String,
  val resolutionNote: String,
  val status: String,
  val urgent: Boolean,
  val assignedGuard: String,
  val createdAt: String,
  val sortOrder: Long,
)

@Entity(tableName = "guards")
data class GuardEntity(
  @PrimaryKey val id: String,
  val name: String,
  val park: String,
  val onDuty: Boolean,
  val resolvedCount: Int,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
  @PrimaryKey val id: String,
  val guard: String,
  val message: String,
  val unread: Boolean,
  val createdAtMillis: Long,
)
