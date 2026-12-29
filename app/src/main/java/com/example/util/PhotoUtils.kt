package com.example.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs

object PhotoUtils {
  fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "photos").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
  }

  fun persistUriLocally(context: Context, sourceUri: Uri): String {
    return try {
      val dir = File(context.filesDir, "photos").apply { mkdirs() }
      val destFile = File(dir, "issue_${System.currentTimeMillis()}.jpg")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(destFile).use { output -> input.copyTo(output) }
      }
      Uri.fromFile(destFile).toString()
    } catch (_: Exception) {
      sourceUri.toString()
    }
  }

  fun formatCoordinates(lat: Double, lng: Double): String {
    val latDir = if (lat >= 0) "N" else "S"
    val lngDir = if (lng >= 0) "E" else "W"
    return String.format(Locale.US, "%.4f° %s, %.4f° %s", abs(lat), latDir, abs(lng), lngDir)
  }
}
