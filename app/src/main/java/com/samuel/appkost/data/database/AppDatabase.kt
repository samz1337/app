package com.samuel.appkost.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.samuel.appkost.data.dao.AppDao
import com.samuel.appkost.data.entity.User
import com.samuel.appkost.data.entity.Kost
import com.samuel.appkost.data.entity.Booking
import com.samuel.appkost.data.entity.Transaction
import com.samuel.appkost.data.entity.TopUp
import com.samuel.appkost.data.entity.ChatMessage
import com.samuel.appkost.data.entity.Review
import com.samuel.appkost.data.entity.AuditLog
import com.samuel.appkost.data.entity.SystemSettings

@Database(
    entities = [
        User::class,
        Kost::class,
        Booking::class,
        Transaction::class,
        TopUp::class,
        ChatMessage::class,
        Review::class,
        AuditLog::class,
        SystemSettings::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kostvibe_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
