package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [ComplaintEntity::class, GuardEntity::class, NotificationEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class ParkCareDatabase : RoomDatabase() {
  abstract fun parkCareDao(): ParkCareDao

  companion object {
    @Volatile private var instance: ParkCareDatabase? = null

    fun getDatabase(context: Context): ParkCareDatabase {
      return instance
        ?: synchronized(this) {
          val db =
            Room.databaseBuilder(
                context.applicationContext,
                ParkCareDatabase::class.java,
                "smart_park_care.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
          instance = db
          db
        }
    }
  }
}
