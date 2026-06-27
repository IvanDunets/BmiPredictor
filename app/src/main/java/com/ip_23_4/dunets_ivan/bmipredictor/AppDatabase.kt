package com.ip_23_4.dunets_ivan.bmipredictor

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [BmiRecord::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bmiDao(): BmiDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bmi_database"
                )
                    .allowMainThreadQueries() // Для спрощення в навчальному проєкті дозволимо запити в головному потоці
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}