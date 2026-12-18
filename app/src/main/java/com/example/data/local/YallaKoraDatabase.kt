package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, PredictionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class YallaKoraDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun predictionDao(): PredictionDao

    companion object {
        @Volatile
        private var INSTANCE: YallaKoraDatabase? = null

        fun getInstance(context: Context): YallaKoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YallaKoraDatabase::class.java,
                    "yalla_kora_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
