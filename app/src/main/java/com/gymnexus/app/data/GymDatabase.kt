package com.gymnexus.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BusinessProfile::class, GymLocation::class, Member::class,
        Plan::class, Subscription::class, Payment::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun dao(): GymDao

    companion object {
        @Volatile private var INSTANCE: GymDatabase? = null

        fun get(context: Context): GymDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext, GymDatabase::class.java, "gymnexus.db"
            ).build().also { INSTANCE = it }
        }
    }
}
