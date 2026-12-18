package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long
}

@Dao
interface PredictionDao {
    @Query("SELECT * FROM predictions WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observePredictionsForUser(userId: Long): Flow<List<PredictionEntity>>

    @Query("SELECT * FROM predictions WHERE userId = :userId AND matchId = :matchId LIMIT 1")
    suspend fun getPredictionForMatch(userId: Long, matchId: String): PredictionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrediction(prediction: PredictionEntity)

    @Query(
        """
        UPDATE predictions 
        SET actualHomeScore = :actualHome, 
            actualAwayScore = :actualAway, 
            matchFinished = 1, 
            pointsEarned = :points 
        WHERE id = :predictionId
        """
    )
    suspend fun updatePredictionOutcome(
        predictionId: Long,
        actualHome: Int,
        actualAway: Int,
        points: Int
    )
}
