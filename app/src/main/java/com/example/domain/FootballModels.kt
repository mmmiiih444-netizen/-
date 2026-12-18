package com.example.domain

enum class MatchStatus {
    LIVE,
    HALFTIME,
    FINISHED,
    UPCOMING,
    POSTPONED
}

enum class MatchEventType {
    GOAL,
    YELLOW_CARD,
    RED_CARD,
    SUBSTITUTION,
    OTHER
}

data class MatchEventItem(
    val eventKey: String,
    val minute: String,
    val type: MatchEventType,
    val playerName: String,
    val teamName: String,
    val descriptionArabic: String
)

data class MatchItem(
    val id: String,
    val leagueSlug: String,
    val leagueArabicName: String,
    val leagueRank: Int,
    val homeTeamId: String?,
    val awayTeamId: String?,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogo: String?,
    val awayLogo: String?,
    val homeScore: Int?,
    val awayScore: Int?,
    val status: MatchStatus,
    val statusText: String,
    val kickoffTimeFormatted: String,
    val kickoffEpochMillis: Long,
    val venueName: String?,
    val isBigMatch: Boolean = false,
    val events: List<MatchEventItem> = emptyList()
)

data class LeagueMatchesGroup(
    val slug: String,
    val strengthRank: Int,
    val arabicName: String,
    val englishName: String,
    val countryArabic: String,
    val tierArabic: String,
    val logoUrl: String?,
    val matches: List<MatchItem>
)

data class LineupPlayer(
    val name: String,
    val jersey: String,
    val position: String,
    val positionGroup: PositionGroup,
    val isStarter: Boolean
)

enum class PositionGroup {
    GK,
    DEF,
    MID,
    FWD
}

data class TeamLineup(
    val teamName: String,
    val formation: String?,
    val isProbable: Boolean,
    val starters: List<LineupPlayer>,
    val substitutes: List<LineupPlayer>
)

data class MatchStatRow(
    val labelArabic: String,
    val homeValue: String,
    val awayValue: String,
    val homeRatio: Float
)

data class MatchDetails(
    val matchId: String,
    val homeLineup: TeamLineup?,
    val awayLineup: TeamLineup?,
    val statistics: List<MatchStatRow>,
    val timelineEvents: List<MatchEventItem>,
    val homeRecord: String?,
    val awayRecord: String?,
    val homeForm: String?,
    val awayForm: String?,
    val attendance: Int?,
    val venueCity: String?
)

enum class NewsCategory {
    ALL,
    TRANSFERS,
    LEAGUES
}

data class NewsArticleItem(
    val id: String,
    val headline: String,
    val description: String,
    val imageUrl: String?,
    val articleUrl: String?,
    val sourceLabel: String,
    val publishedLabel: String,
    val publishedEpochMillis: Long,
    val isTransferNews: Boolean,
    val leagueTag: String
)
