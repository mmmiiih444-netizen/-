package com.example.sync

import com.example.domain.LeagueMatchesGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object LiveMatchBus {
    private val _todayGroups = MutableStateFlow<List<LeagueMatchesGroup>?>(null)
    val todayGroups: StateFlow<List<LeagueMatchesGroup>?> = _todayGroups.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow<Long?>(null)
    val lastSyncMillis: StateFlow<Long?> = _lastSyncMillis.asStateFlow()

    fun publishTodayGroups(groups: List<LeagueMatchesGroup>) {
        _todayGroups.value = groups
        _lastSyncMillis.value = System.currentTimeMillis()
    }
}
