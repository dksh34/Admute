package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class MuteBeatTypeConverters {
    @TypeConverter
    fun fromMatchField(field: MatchField): String = field.name

    @TypeConverter
    fun toMatchField(value: String): MatchField =
        runCatching { MatchField.valueOf(value) }.getOrDefault(MatchField.ANY)
}

@Database(
    entities = [AdEventEntity::class, DetectionRuleEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(MuteBeatTypeConverters::class)
abstract class MuteBeatDatabase : RoomDatabase() {
    abstract fun adEventDao(): AdEventDao
    abstract fun detectionRuleDao(): DetectionRuleDao

    companion object {
        @Volatile
        private var instance: MuteBeatDatabase? = null

        fun getInstance(context: Context): MuteBeatDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MuteBeatDatabase::class.java,
                    "mutebeat.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
