package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object EmergencyNotificationHelper {
  const val CHANNEL_EMERGENCY_ID = "park_emergency_alerts"
  private const val CHANNEL_EMERGENCY_NAME = "Park Emergency Alerts"
  private const val CHANNEL_EMERGENCY_DESC =
    "Urgent safety hazard and dispatch notifications for Park Guards and Park Admins."

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_EMERGENCY_ID,
            CHANNEL_EMERGENCY_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = CHANNEL_EMERGENCY_DESC
            enableVibration(true)
          }
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      nm?.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun sendEmergencyAlerts(
    context: Context,
    complaintId: String,
    category: String,
    park: String,
    assignedGuard: String,
  ) {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        complaintId.hashCode(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val manager = NotificationManagerCompat.from(context)

    // Guard emergency notification
    val guardNotif =
      NotificationCompat.Builder(context, CHANNEL_EMERGENCY_ID)
        .setSmallIcon(R.drawable.ic_launcher_emblem)
        .setContentTitle("🚨 Guard Emergency Alert ($complaintId)")
        .setContentText("$assignedGuard: Urgent $category reported at $park. Tap to respond.")
        .setStyle(
          NotificationCompat.BigTextStyle()
            .bigText(
              "URGENT dispatch for $assignedGuard: $category reported at $park ($complaintId). Immediate on-site inspection required."
            )
        )
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    // Admin emergency notification
    val adminNotif =
      NotificationCompat.Builder(context, CHANNEL_EMERGENCY_ID)
        .setSmallIcon(R.drawable.ic_launcher_emblem)
        .setContentTitle("🚨 Admin Emergency Alert ($complaintId)")
        .setContentText("New urgent $category at $park assigned to $assignedGuard.")
        .setStyle(
          NotificationCompat.BigTextStyle()
            .bigText(
              "Park Admin escalation: Urgent $category reported at $park ($complaintId). Currently assigned to $assignedGuard."
            )
        )
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    try {
      manager.notify((complaintId + "_guard").hashCode(), guardNotif)
      manager.notify((complaintId + "_admin").hashCode(), adminNotif)
    } catch (_: SecurityException) {
      // Permission revoked concurrently
    }
  }

  fun sendDispatchNotification(
    context: Context,
    complaintId: String,
    category: String,
    park: String,
    assignedGuard: String,
    urgent: Boolean,
  ) {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        (complaintId + assignedGuard).hashCode(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val prefix = if (urgent) "🚨 Urgent Task Assigned" else "Task Assigned"
    val notif =
      NotificationCompat.Builder(context, CHANNEL_EMERGENCY_ID)
        .setSmallIcon(R.drawable.ic_launcher_emblem)
        .setContentTitle("$prefix ($complaintId)")
        .setContentText("Park Admin assigned $assignedGuard to $category at $park.")
        .setPriority(
          if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
        )
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    try {
      NotificationManagerCompat.from(context).notify((complaintId + "_assign").hashCode(), notif)
    } catch (_: SecurityException) {
      // Permission revoked concurrently
    }
  }

  fun openNearbyParksInMaps(context: Context, lat: Double, lng: Double) {
    val mapsUrl =
      Uri.parse("https://www.google.com/maps/search/parks+near+me/@$lat,$lng,14z")
    val geoUri = Uri.parse("geo:$lat,$lng?q=parks")
    val geoIntent =
      Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
      }
    try {
      context.startActivity(geoIntent)
    } catch (_: Exception) {
      try {
        context.startActivity(Intent(Intent.ACTION_VIEW, mapsUrl))
      } catch (_: Exception) {
        // No maps or browser available
      }
    }
  }

  fun openCoordinatesInMaps(context: Context, lat: Double, lng: Double, label: String) {
    val encodedLabel = Uri.encode(label)
    val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
    val geoIntent =
      Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
      }
    val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
    try {
      context.startActivity(geoIntent)
    } catch (_: Exception) {
      try {
        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
      } catch (_: Exception) {
        // No maps or browser available
      }
    }
  }
}
