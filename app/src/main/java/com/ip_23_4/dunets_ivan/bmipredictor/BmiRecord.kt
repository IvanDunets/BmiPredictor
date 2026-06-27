package com.ip_23_4.dunets_ivan.bmipredictor

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bmi_records")
data class BmiRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val height: Float,
    val weight: Float,
    val bmiValue: String,
    val aiPrediction: String,
    val timestamp: Long = System.currentTimeMillis()
)