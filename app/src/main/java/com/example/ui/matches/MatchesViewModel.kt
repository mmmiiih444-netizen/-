package com.example.ui.matches

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.NotificationSettings
import com.example.data.local.PredictionsRepository
import com.example.data.local.SessionPreferences
import com.example.data.remote.FootballRepository
import com.example.data.remote.MatchDayOption
import com.example.domain.LeagueMatchesGroup
import com.example.domain.MatchDetails
import com.example.domain.MatchItem
import com.example.domain.MatchStatus
import com.example.sync.LiveMatchBus
import com.example.sync.LiveMatchEventDetector
import com.example.sync.LiveMatchSyncService
import com.example.sync.MatchNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MatchStatusFilter {
    ALL,
    LIVE,
    FINISHED,
    UPCOMING
}

sealed interface MatchesContentState {
    data object Loading : MatchesContentState
    data class Success(
        val groups: List<LeagueMatchesGroup>,
        val featuredBigMatches: List<MatchItem>,
        val liveCount: Int,
        val totalCount: Int
    ) : MatchesContentState
    data class Error(val message: String) : MatchesContentState
}

sealed interface MatchDetailsUiState {
    data object Idle : MatchDetailsUiState
    data object Loading : MatchDetailsUiState
    data class Success(val details: MatchDetails) : MatchDetailsUiState
    data class Error(val message: String) : MatchDetailsUiState
}

data class MatchesUiState(
    val selectedDay: MatchDayOption = MatchDayOption.TODAY,
    val selectedFilter: MatchStatusFilter = MatchStatusFilter.ALL,
    val searchQuery: String = "",
    val lastUpdatedEpochMillis: Long? = null,
    val contentState: MatchesContentState = MatchesContentState.Loading
)

class MatchesViewModel(
    private val appContext: Context,
    private val footballRepository: FootballRepository,
    private val predictionsRepository: PredictionsRepository,
    private val sessionPreferences: SessionPreferences
) : ViewModel() {

    private val selectedDay = MutableStateFlow(MatchDayOption.TODAY)
    private val selectedFilter = MutableStateFlow(MatchStatusFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private val rawGroups = MutableStateFlow<List<LeagueMatchesGroup>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val lastUpdatedMillis = MutableStateFlow<Long?>(null)

    private val _selectedMatch = MutableStateFlow<MatchItem?>(null)
    val selectedMatch: StateFlow<MatchItem?> = _selectedMatch.asStateFlow()

    private val _detailsState = MutableStateFlow<MatchDetailsUiState>(MatchDetailsUiState.Idle)
    val detailsState: StateFlow<MatchDetailsUiState> = _detailsState.asStateFlow()

    private val _permissionDeniedWarning = MutableStateFlow(false)
    val permissionDeniedWarning: StateFlow<Boolean> = _permissionDeniedWarning.asStateFlow()

    private val foregroundEventDetector = LiveMatchEventDetector.shared

    val notificationSettings: StateFlow<NotificationSettings> =
        sessionPreferences.notificationSettingsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NotificationSettings()
        )

    val uiState: StateFlow<MatchesUiState> = combine(
        selectedDay,
        selectedFilter,
        searchQuery,
        rawGroups,
        isLoading,
        errorMessage,
        lastUpdatedMillis
    ) { values ->
        val day = values[0] as MatchDayOption
        val filter = values[1] as MatchStatusFilter
        val query = values[2] as String
        @Suppress("UNCHECKED_CAST")
        val groups = values[3] as List<LeagueMatchesGroup>
        val loading = values[4] as Boolean
        val error = values[5] as String?
        val updatedAt = values[6] as Long?

        val content = when {
            loading && groups.isEmpty() -> MatchesContentState.Loading
            error != null && groups.isEmpty() -> MatchesContentState.Error(error)
            else -> {
                val filteredGroups = applyFilters(groups, filter, query)
                val allMatches = groups.flatMap { it.matches }
                val featured = allMatches
                    .filter { it.isBigMatch }
                    .sortedWith(
                        compareBy<MatchItem>(
                            { if (it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME) 0 else 1 },
                            { it.leagueRank },
                            { it.kickoffEpochMillis }
                        )
                    )
                    .take(5)
                val liveCount = allMatches.count {
                    it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
                }
                MatchesContentState.Success(
                    groups = filteredGroups,
                    featuredBigMatches = featured,
                    liveCount = liveCount,
                    totalCount = allMatches.size
                )
            }
        }

        MatchesUiState(
            selectedDay = day,
            selectedFilter = filter,
            searchQuery = query,
            lastUpdatedEpochMillis = updatedAt,
            contentState = content
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MatchesUiState()
    )

    init {
        loadMatches(MatchDayOption.TODAY, showSpinner = true)
        observeLiveBus()
        startForegroundAutoRefreshLoop()
    }

    private fun observeLiveBus() {
        viewModelScope.launch {
            LiveMatchBus.todayGroups.collect { busGroups ->
                if (busGroups != null && selectedDay.value == MatchDayOption.TODAY) {
                    applyFreshGroups(busGroups)
                }
            }
        }
    }

    private fun startForegroundAutoRefreshLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                if (selectedDay.value == MatchDayOption.TODAY) {
                    // If background service is not running, foreground loop keeps matches & notifications updated
                    loadMatches(MatchDayOption.TODAY, showSpinner = false)
                }
                _selectedMatch.value?.let { activeMatch ->
                    if (activeMatch.status == MatchStatus.LIVE ||
                        activeMatch.status == MatchStatus.HALFTIME ||
                        activeMatch.status == MatchStatus.UPCOMING
                    ) {
                        loadMatchDetails(activeMatch, showSpinner = false)
                    }
                }
            }
        }
    }

    fun selectDay(day: MatchDayOption) {
        if (selectedDay.value != day) {
            selectedDay.value = day
            loadMatches(day, showSpinner = true)
        }
    }

    fun selectFilter(filter: MatchStatusFilter) {
        selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun refresh() {
        loadMatches(selectedDay.value, showSpinner = rawGroups.value.isEmpty())
    }

    fun openMatchDetails(match: MatchItem) {
        _selectedMatch.value = match
        loadMatchDetails(match, showSpinner = true)
    }

    fun reloadSelectedMatchDetails() {
        _selectedMatch.value?.let { loadMatchDetails(it, showSpinner = true) }
    }

    fun closeMatchDetails() {
        _selectedMatch.value = null
        _detailsState.value = MatchDetailsUiState.Idle
    }

    fun setLiveNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                if (!MatchNotificationHelper.hasNotificationPermission(appContext)) {
                    _permissionDeniedWarning.value = true
                    sessionPreferences.setLiveNotificationsEnabled(false)
                    return@launch
                }
                _permissionDeniedWarning.value = false
                sessionPreferences.setLiveNotificationsEnabled(true)
                LiveMatchSyncService.start(appContext)
            } else {
                _permissionDeniedWarning.value = false
                sessionPreferences.setLiveNotificationsEnabled(false)
                LiveMatchSyncService.stop(appContext)
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            _permissionDeniedWarning.value = false
            setLiveNotificationsEnabled(true)
        } else {
            _permissionDeniedWarning.value = true
            setLiveNotificationsEnabled(false)
        }
    }

    fun updateNotificationFilters(
        notifyGoals: Boolean? = null,
        notifyCards: Boolean? = null,
        notifyStatusChanges: Boolean? = null
    ) {
        viewModelScope.launch {
            sessionPreferences.updateNotificationFilters(notifyGoals, notifyCards, notifyStatusChanges)
        }
    }

    private fun loadMatchDetails(match: MatchItem, showSpinner: Boolean) {
        viewModelScope.launch {
            if (showSpinner) {
                _detailsState.value = MatchDetailsUiState.Loading
            }
            footballRepository.fetchMatchDetails(match).fold(
                onSuccess = { details ->
                    _detailsState.value = MatchDetailsUiState.Success(details)
                },
                onFailure = { throwable ->
                    if (showSpinner) {
                        _detailsState.value = MatchDetailsUiState.Error(
                            throwable.message ?: "تعذر تحميل بيانات المباراة حالياً"
                        )
                    }
                }
            )
        }
    }

    private fun loadMatches(day: MatchDayOption, showSpinner: Boolean) {
        viewModelScope.launch {
            if (showSpinner) {
                isLoading.value = true
            }
            errorMessage.value = null
            footballRepository.fetchMatchesForDay(day).fold(
                onSuccess = { groups ->
                    isLoading.value = false
                    applyFreshGroups(groups)
                    if (day == MatchDayOption.TODAY) {
                        LiveMatchBus.publishTodayGroups(groups)
                        val settings = notificationSettings.value
                        if (settings.enabled && MatchNotificationHelper.hasNotificationPermission(appContext)) {
                            // Foreground detector fires if background service hasn't emitted yet
                            val alerts = foregroundEventDetector.processGroups(groups, settings)
                            alerts.forEach { alert ->
                                MatchNotificationHelper.postMatchEventNotification(appContext, alert)
                            }
                        }
                    }
                },
                onFailure = { throwable ->
                    isLoading.value = false
                    if (rawGroups.value.isEmpty()) {
                        errorMessage.value = throwable.message ?: "تعذر تحميل نتائج المباريات، تأكد من الاتصال بالإنترنت."
                    }
                }
            )
        }
    }

    private suspend fun applyFreshGroups(groups: List<LeagueMatchesGroup>) {
        rawGroups.value = groups
        lastUpdatedMillis.value = System.currentTimeMillis()
        val allMatches = groups.flatMap { it.matches }
        predictionsRepository.syncOutcomes(allMatches)

        val currentSelected = _selectedMatch.value
        if (currentSelected != null) {
            val updated = allMatches.firstOrNull { it.id == currentSelected.id }
            if (updated != null) {
                _selectedMatch.value = updated
            }
        }
    }

    private fun applyFilters(
        groups: List<LeagueMatchesGroup>,
        filter: MatchStatusFilter,
        query: String
    ): List<LeagueMatchesGroup> {
        val cleanQuery = query.trim().lowercase()
        return groups.mapNotNull { group ->
            val leagueMatchesQuery = cleanQuery.isEmpty() ||
                group.arabicName.lowercase().contains(cleanQuery) ||
                group.englishName.lowercase().contains(cleanQuery) ||
                group.countryArabic.lowercase().contains(cleanQuery)

            val filteredMatches = group.matches.filter { match ->
                val matchesFilter = when (filter) {
                    MatchStatusFilter.ALL -> true
                    MatchStatusFilter.LIVE -> match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME
                    MatchStatusFilter.FINISHED -> match.status == MatchStatus.FINISHED
                    MatchStatusFilter.UPCOMING -> match.status == MatchStatus.UPCOMING
                }
                val matchesSearch = leagueMatchesQuery ||
                    match.homeTeam.lowercase().contains(cleanQuery) ||
                    match.awayTeam.lowercase().contains(cleanQuery)

                matchesFilter && matchesSearch
            }

            if (filteredMatches.isEmpty()) null else group.copy(matches = filteredMatches)
        }.sortedBy { it.strengthRank }
    }

    class Factory(
        private val context: Context,
        private val footballRepository: FootballRepository,
        private val predictionsRepository: PredictionsRepository,
        private val sessionPreferences: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MatchesViewModel(
                appContext = context.applicationContext,
                footballRepository = footballRepository,
                predictionsRepository = predictionsRepository,
                sessionPreferences = sessionPreferences
            ) as T
        }
    }
}
