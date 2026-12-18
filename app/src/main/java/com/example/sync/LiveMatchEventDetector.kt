package com.example.sync

import com.example.data.local.NotificationSettings
import com.example.domain.LeagueMatchesGroup
import com.example.domain.MatchEventType
import com.example.domain.MatchStatus

data class MatchAlertNotification(
    val id: Int,
    val title: String,
    val message: String
)

class LiveMatchEventDetector {
    private val seenEventKeys = mutableSetOf<String>()
    private val lastStatuses = mutableMapOf<String, MatchStatus>()
    private val lastScoreSums = mutableMapOf<String, Int>()
    private var isSeeded = false
    private var nextNotificationId = 2000

    @Synchronized
    fun processGroups(
        groups: List<LeagueMatchesGroup>,
        settings: NotificationSettings
    ): List<MatchAlertNotification> {
        val allMatches = groups.flatMap { it.matches }
        if (!isSeeded) {
            allMatches.forEach { match ->
                match.events.forEach { seenEventKeys.add(it.eventKey) }
                lastStatuses[match.id] = match.status
                lastScoreSums[match.id] = (match.homeScore ?: 0) + (match.awayScore ?: 0)
            }
            isSeeded = true
            return emptyList()
        }

        val alerts = mutableListOf<MatchAlertNotification>()
        for (match in allMatches) {
            var emittedGoalViaEvent = false

            // 1. Detect individual match events (goals, yellow cards, red cards, substitutions)
            for (event in match.events) {
                if (seenEventKeys.add(event.eventKey)) {
                    val minutePrefix = if (event.minute.isNotBlank()) "الدقيقة ${event.minute} • " else ""
                    when (event.type) {
                        MatchEventType.GOAL -> {
                            emittedGoalViaEvent = true
                            if (settings.notifyGoals) {
                                alerts.add(
                                    MatchAlertNotification(
                                        id = nextNotificationId++,
                                        title = "⚽ هدف! ${match.homeTeam} ${match.homeScore ?: 0} - ${match.awayScore ?: 0} ${match.awayTeam}",
                                        message = "${minutePrefix}${event.descriptionArabic} • ${match.leagueArabicName}"
                                    )
                                )
                            }
                        }

                        MatchEventType.YELLOW_CARD -> {
                            if (settings.notifyCards) {
                                alerts.add(
                                    MatchAlertNotification(
                                        id = nextNotificationId++,
                                        title = "🟨 إنذار في مباراة ${match.homeTeam} × ${match.awayTeam}",
                                        message = "${minutePrefix}${event.descriptionArabic} • ${match.leagueArabicName}"
                                    )
                                )
                            }
                        }

                        MatchEventType.RED_CARD -> {
                            if (settings.notifyCards) {
                                alerts.add(
                                    MatchAlertNotification(
                                        id = nextNotificationId++,
                                        title = "🟥 بطاقة حمراء! ${match.homeTeam} × ${match.awayTeam}",
                                        message = "${minutePrefix}${event.descriptionArabic} • ${match.leagueArabicName}"
                                    )
                                )
                            }
                        }

                        MatchEventType.SUBSTITUTION -> {
                            if (settings.notifyStatusChanges) {
                                alerts.add(
                                    MatchAlertNotification(
                                        id = nextNotificationId++,
                                        title = "🔄 تبديل في مباراة ${match.homeTeam} × ${match.awayTeam}",
                                        message = "${minutePrefix}${event.descriptionArabic}"
                                    )
                                )
                            }
                        }

                        MatchEventType.OTHER -> {
                            if (settings.notifyStatusChanges) {
                                alerts.add(
                                    MatchAlertNotification(
                                        id = nextNotificationId++,
                                        title = "${match.homeTeam} × ${match.awayTeam}",
                                        message = "${minutePrefix}${event.descriptionArabic}"
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Fallback goal detection when score changes before details list populates
            val newScoreSum = (match.homeScore ?: 0) + (match.awayScore ?: 0)
            val prevScoreSum = lastScoreSums[match.id]
            if (prevScoreSum != null && newScoreSum > prevScoreSum && !emittedGoalViaEvent && settings.notifyGoals) {
                alerts.add(
                    MatchAlertNotification(
                        id = nextNotificationId++,
                        title = "⚽ هدف! ${match.homeTeam} ${match.homeScore ?: 0} - ${match.awayScore ?: 0} ${match.awayTeam}",
                        message = "تحديث النتيجة المباشرة • ${match.leagueArabicName}"
                    )
                )
            }
            lastScoreSums[match.id] = newScoreSum

            // 3. Match status transitions (kickoff, halftime, full-time)
            val prevStatus = lastStatuses[match.id]
            if (prevStatus != null && prevStatus != match.status && settings.notifyStatusChanges) {
                when (match.status) {
                    MatchStatus.LIVE -> if (prevStatus == MatchStatus.UPCOMING) {
                        alerts.add(
                            MatchAlertNotification(
                                id = nextNotificationId++,
                                title = "🔴 انطلقت المباراة الآن",
                                message = "${match.homeTeam} × ${match.awayTeam} • ${match.leagueArabicName}"
                            )
                        )
                    }

                    MatchStatus.HALFTIME -> {
                        alerts.add(
                            MatchAlertNotification(
                                id = nextNotificationId++,
                                title = "⏸️ استراحة الشوط الأول",
                                message = "${match.homeTeam} ${match.homeScore ?: 0} - ${match.awayScore ?: 0} ${match.awayTeam}"
                            )
                        )
                    }

                    MatchStatus.FINISHED -> {
                        alerts.add(
                            MatchAlertNotification(
                                id = nextNotificationId++,
                                title = "🏁 انتهت المباراة",
                                message = "${match.homeTeam} ${match.homeScore ?: 0} - ${match.awayScore ?: 0} ${match.awayTeam} • ${match.leagueArabicName}"
                            )
                        )
                    }

                    else -> Unit
                }
            }
            lastStatuses[match.id] = match.status
        }
        return alerts
    }

    @Synchronized
    fun reset() {
        seenEventKeys.clear()
        lastStatuses.clear()
        lastScoreSums.clear()
        isSeeded = false
    }

    companion object {
        val shared = LiveMatchEventDetector()
    }
}
