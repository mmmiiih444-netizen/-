package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class EspnScoreboardResponse(
    val leagues: List<EspnLeagueDto>? = null,
    val events: List<EspnEventDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnLeagueDto(
    val id: String? = null,
    val name: String? = null,
    val abbreviation: String? = null,
    val slug: String? = null,
    val logos: List<EspnLogoDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnLogoDto(
    val href: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnEventDto(
    val id: String? = null,
    val date: String? = null,
    val name: String? = null,
    val shortName: String? = null,
    val competitions: List<EspnCompetitionDto>? = null,
    val status: EspnStatusDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnCompetitionDto(
    val id: String? = null,
    val date: String? = null,
    val venue: EspnVenueDto? = null,
    val competitors: List<EspnCompetitorDto>? = null,
    val details: List<EspnMatchDetailEventDto>? = null,
    val status: EspnStatusDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnMatchDetailEventDto(
    val type: EspnEventTypeDto? = null,
    val clock: EspnClockDto? = null,
    val team: EspnTeamDto? = null,
    val athletesInvolved: List<EspnAthleteDto>? = null,
    val scoringPlay: Boolean? = null,
    val yellowCard: Boolean? = null,
    val redCard: Boolean? = null,
    val penaltyKick: Boolean? = null,
    val ownGoal: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class EspnEventTypeDto(
    val id: String? = null,
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnClockDto(
    val value: Double? = null,
    val displayValue: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnVenueDto(
    val fullName: String? = null,
    val address: EspnAddressDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnAddressDto(
    val city: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnCompetitorDto(
    val id: String? = null,
    val homeAway: String? = null,
    val winner: Boolean? = null,
    val score: String? = null,
    val form: String? = null,
    val records: List<EspnRecordDto>? = null,
    val statistics: List<EspnTeamStatDto>? = null,
    val team: EspnTeamDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnRecordDto(
    val name: String? = null,
    val type: String? = null,
    val summary: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnTeamDto(
    val id: String? = null,
    val displayName: String? = null,
    val shortDisplayName: String? = null,
    val abbreviation: String? = null,
    val logo: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnStatusDto(
    val displayClock: String? = null,
    val type: EspnStatusTypeDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnStatusTypeDto(
    val id: String? = null,
    val name: String? = null,
    val state: String? = null,
    val completed: Boolean? = null,
    val description: String? = null,
    val detail: String? = null,
    val shortDetail: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnSummaryResponse(
    val boxscore: EspnBoxscoreDto? = null,
    val rosters: List<EspnRosterEntryDto>? = null,
    val header: EspnSummaryHeaderDto? = null,
    val gameInfo: EspnGameInfoDto? = null,
    val keyEvents: List<EspnKeyEventDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnKeyEventDto(
    val id: String? = null,
    val clock: EspnClockDto? = null,
    val type: EspnEventTypeDto? = null,
    val text: String? = null,
    val shortText: String? = null,
    val team: EspnTeamDto? = null,
    val scoringPlay: Boolean? = null,
    val participants: List<EspnParticipantDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnParticipantDto(
    val athlete: EspnAthleteDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnBoxscoreDto(
    val teams: List<EspnBoxscoreTeamDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnBoxscoreTeamDto(
    val homeAway: String? = null,
    val team: EspnTeamDto? = null,
    val statistics: List<EspnTeamStatDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnTeamStatDto(
    val name: String? = null,
    val displayValue: String? = null,
    val label: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnRosterEntryDto(
    val homeAway: String? = null,
    val formation: String? = null,
    val team: EspnTeamDto? = null,
    val roster: List<EspnRosterPlayerDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnRosterPlayerDto(
    val starter: Boolean? = null,
    val jersey: String? = null,
    val athlete: EspnAthleteDto? = null,
    val position: EspnPositionDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnAthleteDto(
    val displayName: String? = null,
    val shortName: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnPositionDto(
    val abbreviation: String? = null,
    val displayName: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnTeamRosterResponse(
    val team: EspnTeamDto? = null,
    val athletes: List<EspnSquadAthleteDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnSquadAthleteDto(
    val displayName: String? = null,
    val shortName: String? = null,
    val jersey: String? = null,
    val position: EspnPositionDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnSummaryHeaderDto(
    val competitions: List<EspnCompetitionDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnGameInfoDto(
    val attendance: Int? = null,
    val venue: EspnVenueDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnNewsResponse(
    val articles: List<EspnArticleDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnArticleDto(
    val id: Long? = null,
    val headline: String? = null,
    val description: String? = null,
    val published: String? = null,
    val byline: String? = null,
    val images: List<EspnArticleImageDto>? = null,
    val links: EspnArticleLinksDto? = null,
    val categories: List<EspnArticleCategoryDto>? = null
)

@JsonClass(generateAdapter = true)
data class EspnArticleImageDto(
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null
)

@JsonClass(generateAdapter = true)
data class EspnArticleLinksDto(
    val web: EspnWebLinkDto? = null
)

@JsonClass(generateAdapter = true)
data class EspnWebLinkDto(
    val href: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnArticleCategoryDto(
    val type: String? = null,
    val description: String? = null
)
