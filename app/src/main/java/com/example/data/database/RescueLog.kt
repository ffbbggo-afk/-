package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rescue_logs")
data class RescueLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalProblem: String,
    val availableIngredients: String,
    val disasterLevel: String, // "SIMPLE" (بسيطة), "MODERATE" (متوسطة), "CATASTROPHIC" (كارثية)
    val solutionText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isRecycled: Boolean = false // If it's a recycled failure dish
)
