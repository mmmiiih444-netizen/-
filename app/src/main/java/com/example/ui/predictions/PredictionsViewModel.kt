package com.example.ui.predictions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PredictionEntity
import com.example.data.local.PredictionsRepository
import com.example.data.local.UserEntity
import com.example.data.remote.FootballRepository
import com.example.data.remote.MatchDayOption
import com.example.domain.MatchItem
import com.example.domain.MatchStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PredictionsUiState(
    val currentUser: UserEntity? = null,
    val predictions: List<PredictionEntity> = emptyList(),
    val predictableMatches: List<MatchItem> = emptyList(),
    val isLoadingMatches: Boolean = true,
    val authError: String? = null,
    val isSubmittingAuth: Boolean = false,
    val snackbarMessage: String? = null,
    val totalPoints: Int = 0,
    val exactHits: Int = 0,
    val winnerHits: Int = 0
)

class PredictionsViewModel(
    private val predictionsRepository: PredictionsRepository,
    private val footballRepository: FootballRepository
) : ViewModel() {

    private val predictableMatches = MutableStateFlow<List<MatchItem>>(emptyList())
    private val isLoadingMatches = MutableStateFlow(true)
    private val authError = MutableStateFlow<String?>(null)
    private val isSubmittingAuth = MutableStateFlow(false)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PredictionsUiState> = combine(
        predictionsRepository.currentUser,
        predictionsRepository.currentUserPredictions,
        predictableMatches,
        isLoadingMatches,
        authError,
        isSubmittingAuth,
        snackbarMessage
    ) { values ->
        val user = values[0] as UserEntity?
        @Suppress("UNCHECKED_CAST")
        val predictions = values[1] as List<PredictionEntity>
        @Suppress("UNCHECKED_CAST")
        val matches = values[2] as List<MatchItem>
        val loading = values[3] as Boolean
        val error = values[4] as String?
        val submitting = values[5] as Boolean
        val feedback = values[6] as String?

        PredictionsUiState(
            currentUser = user,
            predictions = predictions,
            predictableMatches = matches,
            isLoadingMatches = loading,
            authError = error,
            isSubmittingAuth = submitting,
            snackbarMessage = feedback,
            totalPoints = predictions.sumOf { it.pointsEarned },
            exactHits = predictions.count { it.matchFinished && it.pointsEarned == 3 },
            winnerHits = predictions.count { it.matchFinished && it.pointsEarned == 1 }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PredictionsUiState()
    )

    init {
        loadPredictableMatches()
    }

    fun loadPredictableMatches() {
        viewModelScope.launch {
            isLoadingMatches.value = true
            val today = footballRepository.fetchMatchesForDay(MatchDayOption.TODAY).getOrDefault(emptyList())
            val tomorrow = footballRepository.fetchMatchesForDay(MatchDayOption.TOMORROW).getOrDefault(emptyList())
            val all = (today + tomorrow).flatMap { it.matches }
            predictionsRepository.syncOutcomes(all)

            val openToPredict = all
                .filter { it.status == MatchStatus.UPCOMING }
                .distinctBy { it.id }
                .sortedWith(compareBy({ it.leagueRank }, { it.kickoffEpochMillis }))

            predictableMatches.value = openToPredict
            isLoadingMatches.value = false
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            authError.value = null
            isSubmittingAuth.value = true
            predictionsRepository.login(username, password).fold(
                onSuccess = {
                    isSubmittingAuth.value = false
                    loadPredictableMatches()
                },
                onFailure = { throwable ->
                    isSubmittingAuth.value = false
                    authError.value = throwable.message ?: "تعذر تسجيل الدخول"
                }
            )
        }
    }

    fun register(
        username: String,
        displayName: String,
        password: String,
        favoriteTeam: String
    ) {
        viewModelScope.launch {
            authError.value = null
            isSubmittingAuth.value = true
            predictionsRepository.register(username, displayName, password, favoriteTeam).fold(
                onSuccess = {
                    isSubmittingAuth.value = false
                    loadPredictableMatches()
                },
                onFailure = { throwable ->
                    isSubmittingAuth.value = false
                    authError.value = throwable.message ?: "تعذر إنشاء الحساب"
                }
            )
        }
    }

    fun clearAuthError() {
        authError.value = null
    }

    fun logout() {
        viewModelScope.launch {
            predictionsRepository.logout()
        }
    }

    fun savePrediction(match: MatchItem, homeScore: Int, awayScore: Int) {
        viewModelScope.launch {
            predictionsRepository.savePrediction(match, homeScore, awayScore).fold(
                onSuccess = {
                    snackbarMessage.value = "تم حفظ توقعك لمباراة ${match.homeTeam} × ${match.awayTeam}"
                },
                onFailure = { throwable ->
                    snackbarMessage.value = throwable.message ?: "تعذر حفظ التوقع"
                }
            )
        }
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    class Factory(
        private val predictionsRepository: PredictionsRepository,
        private val footballRepository: FootballRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PredictionsViewModel(predictionsRepository, footballRepository) as T
        }
    }
}
