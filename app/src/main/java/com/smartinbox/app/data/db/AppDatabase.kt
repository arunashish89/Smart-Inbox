package com.smartinbox.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.smartinbox.app.data.model.Message
import com.smartinbox.app.data.model.MessageCategory

@Database(entities = [Message::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_inbox.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class Converters {
    @androidx.room.TypeConverter
    fun fromCategory(category: MessageCategory): String = category.name

    @androidx.room.TypeConverter
    fun toCategory(value: String): MessageCategory = 
        try { MessageCategory.valueOf(value) } catch (e: Exception) { MessageCategory.UNKNOWN }
}
