package com.ip_23_4.dunets_ivan.bmipredictor

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface BmiDao {
    @Insert
    fun insertRecord(record: BmiRecord)

    // НОВЕ: видалення конкретного запису
    @Delete
    fun deleteRecord(record: BmiRecord)

    // НОВЕ: оновлення (редагування) існуючого запису
    @Update
    fun updateRecord(record: BmiRecord)

    @Query("SELECT * FROM bmi_records ORDER BY timestamp DESC")
    fun getAllRecords(): List<BmiRecord>

    @Query("SELECT * FROM bmi_records WHERE name LIKE :searchQuery ORDER BY timestamp DESC")
    fun searchRecordsByName(searchQuery: String): List<BmiRecord>
}