package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val username: String,
    val displayName: String,
    val passwordHash: String,
    val salt: String,
    val favoriteTeam: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "predictions",
    indices = [Index(value = ["userId", "matchId"], unique = true)]
)
data class PredictionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val matchId: String,
    val leagueSlug: String,
    val leagueName: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogo: String?,
    val awayLogo: String?,
    val kickoffTime: String,
    val predictedHomeScore: Int,
    val predictedAwayScore: Int,
    val actualHomeScore: Int? = null,
    val actualAwayScore: Int? = null,
    val matchFinished: Boolean = false,
    val pointsEarned: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
