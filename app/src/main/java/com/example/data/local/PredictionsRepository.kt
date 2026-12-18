package com.example.data.local

import com.example.domain.MatchItem
import com.example.domain.MatchStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.sign

@OptIn(ExperimentalCoroutinesApi::class)
class PredictionsRepository(
    private val userDao: UserDao,
    private val predictionDao: PredictionDao,
    private val sessionPreferences: SessionPreferences
) {
    val currentUser: Flow<UserEntity?> = sessionPreferences.activeUserIdFlow.flatMapLatest { userId ->
        if (userId == null) flowOf(null) else userDao.observeUserById(userId)
    }

    val currentUserPredictions: Flow<List<PredictionEntity>> =
        sessionPreferences.activeUserIdFlow.flatMapLatest { userId ->
            if (userId == null) flowOf(emptyList()) else predictionDao.observePredictionsForUser(userId)
        }

    suspend fun register(
        username: String,
        displayName: String,
        password: String,
        favoriteTeam: String
    ): Result<UserEntity> {
        val cleanUsername = username.trim()
        val cleanDisplayName = displayName.trim().ifEmpty { cleanUsername }
        if (cleanUsername.length < 3) {
            return Result.failure(IllegalArgumentException("اسم المستخدم يجب أن يكون 3 أحرف على الأقل"))
        }
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون 4 أحرف على الأقل"))
        }
        val existing = userDao.getUserByUsername(cleanUsername)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("اسم المستخدم مسجل بالفعل"))
        }

        val salt = generateSalt()
        val hash = hashPassword(password, salt)
        val entity = UserEntity(
            username = cleanUsername,
            displayName = cleanDisplayName,
            passwordHash = hash,
            salt = salt,
            favoriteTeam = favoriteTeam.trim()
        )
        val newId = userDao.insertUser(entity)
        sessionPreferences.setActiveUserId(newId)
        return Result.success(entity.copy(id = newId))
    }

    suspend fun login(username: String, password: String): Result<UserEntity> {
        val cleanUsername = username.trim()
        if (cleanUsername.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("يرجى إدخال اسم المستخدم وكلمة المرور"))
        }
        val user = userDao.getUserByUsername(cleanUsername)
            ?: return Result.failure(IllegalArgumentException("اسم المستخدم غير موجود"))

        val attemptHash = hashPassword(password, user.salt)
        if (attemptHash != user.passwordHash) {
            return Result.failure(IllegalArgumentException("كلمة المرور غير صحيحة"))
        }

        sessionPreferences.setActiveUserId(user.id)
        return Result.success(user)
    }

    suspend fun logout() {
        sessionPreferences.setActiveUserId(null)
    }

    suspend fun savePrediction(
        match: MatchItem,
        predictedHome: Int,
        predictedAway: Int
    ): Result<Unit> {
        val userId = sessionPreferences.activeUserIdFlow.first()
            ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً"))

        if (match.status == MatchStatus.FINISHED || match.status == MatchStatus.POSTPONED) {
            return Result.failure(IllegalStateException("لا يمكن توقع مباراة منتهية أو مؤجلة"))
        }

        val existing = predictionDao.getPredictionForMatch(userId, match.id)
        val entity = PredictionEntity(
            id = existing?.id ?: 0L,
            userId = userId,
            matchId = match.id,
            leagueSlug = match.leagueSlug,
            leagueName = match.leagueArabicName,
            homeTeam = match.homeTeam,
            awayTeam = match.awayTeam,
            homeLogo = match.homeLogo,
            awayLogo = match.awayLogo,
            kickoffTime = match.kickoffTimeFormatted,
            predictedHomeScore = predictedHome.coerceIn(0, 20),
            predictedAwayScore = predictedAway.coerceIn(0, 20),
            actualHomeScore = existing?.actualHomeScore,
            actualAwayScore = existing?.actualAwayScore,
            matchFinished = existing?.matchFinished ?: false,
            pointsEarned = existing?.pointsEarned ?: 0,
            updatedAt = System.currentTimeMillis()
        )
        predictionDao.upsertPrediction(entity)
        return Result.success(Unit)
    }

    suspend fun syncOutcomes(matches: List<MatchItem>) {
        val userId = sessionPreferences.activeUserIdFlow.first() ?: return
        val predictions = predictionDao.observePredictionsForUser(userId).first()
        val matchById = matches.associateBy { it.id }

        for (prediction in predictions) {
            val match = matchById[prediction.matchId] ?: continue
            if (match.status == MatchStatus.FINISHED &&
                match.homeScore != null &&
                match.awayScore != null
            ) {
                val points = calculatePoints(
                    predHome = prediction.predictedHomeScore,
                    predAway = prediction.predictedAwayScore,
                    actualHome = match.homeScore,
                    actualAway = match.awayScore
                )
                if (!prediction.matchFinished ||
                    prediction.actualHomeScore != match.homeScore ||
                    prediction.actualAwayScore != match.awayScore ||
                    prediction.pointsEarned != points
                ) {
                    predictionDao.updatePredictionOutcome(
                        predictionId = prediction.id,
                        actualHome = match.homeScore,
                        actualAway = match.awayScore,
                        points = points
                    )
                }
            }
        }
    }

    private fun calculatePoints(
        predHome: Int,
        predAway: Int,
        actualHome: Int,
        actualAway: Int
    ): Int {
        if (predHome == actualHome && predAway == actualAway) return 3
        val predOutcome = (predHome - predAway).sign
        val actualOutcome = (actualHome - actualAway).sign
        return if (predOutcome == actualOutcome) 1 else 0
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
