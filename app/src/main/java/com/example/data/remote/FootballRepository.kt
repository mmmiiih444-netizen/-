package com.example.data.remote

import com.example.domain.LeagueMatchesGroup
import com.example.domain.LineupPlayer
import com.example.domain.MatchDetails
import com.example.domain.MatchEventItem
import com.example.domain.MatchEventType
import com.example.domain.MatchItem
import com.example.domain.MatchStatRow
import com.example.domain.MatchStatus
import com.example.domain.NewsArticleItem
import com.example.domain.PositionGroup
import com.example.domain.TeamLineup
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class MatchDayOption(val offsetDays: Int) {
    YESTERDAY(-1),
    TODAY(0),
    TOMORROW(1)
}

class FootballRepository(
    private val apiService: EspnApiService = createDefaultApiService()
) {
    private val egyptTimeZone: TimeZone = TimeZone.getTimeZone("Africa/Cairo")

    suspend fun fetchMatchesForDay(dayOption: MatchDayOption): Result<List<LeagueMatchesGroup>> =
        withContext(Dispatchers.IO) {
            try {
                val queryDate = formatQueryDateInEgypt(dayOption.offsetDays)
                val results = coroutineScope {
                    WorldLeagueRegistry.leagues.map { leagueInfo ->
                        async {
                            try {
                                val response = apiService.getScoreboard(leagueInfo.slug, queryDate)
                                val leagueLogo = response.leagues?.firstOrNull()?.logos?.firstOrNull()?.href
                                val mappedMatches = (response.events ?: emptyList()).mapNotNull { event ->
                                    mapEventToMatch(event, leagueInfo)
                                }.sortedWith(
                                    compareBy<MatchItem>(
                                        { statusSortOrder(it.status) },
                                        { it.kickoffEpochMillis }
                                    )
                                )
                                if (mappedMatches.isEmpty()) null
                                else LeagueMatchesGroup(
                                    slug = leagueInfo.slug,
                                    strengthRank = leagueInfo.strengthRank,
                                    arabicName = leagueInfo.arabicName,
                                    englishName = leagueInfo.englishName,
                                    countryArabic = leagueInfo.countryArabic,
                                    tierArabic = leagueInfo.tierArabic,
                                    logoUrl = leagueLogo,
                                    matches = mappedMatches
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }.awaitAll()
                }
                val orderedGroups = results.filterNotNull().sortedBy { it.strengthRank }
                Result.success(orderedGroups)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchMatchDetails(match: MatchItem): Result<MatchDetails> =
        withContext(Dispatchers.IO) {
            try {
                val summary = runCatching {
                    apiService.getMatchSummary(match.leagueSlug, match.id)
                }.getOrNull()

                val rosters = summary?.rosters ?: emptyList()
                val homeRoster = rosters.firstOrNull { it.homeAway.equals("home", ignoreCase = true) }
                    ?: rosters.getOrNull(0)
                val awayRoster = rosters.firstOrNull { it.homeAway.equals("away", ignoreCase = true) }
                    ?: rosters.getOrNull(1)

                var homeLineup = homeRoster?.let(::mapOfficialLineup)
                var awayLineup = awayRoster?.let(::mapOfficialLineup)

                if (homeLineup == null || awayLineup == null) {
                    coroutineScope {
                        val probableHomeDeferred = if (homeLineup == null && !match.homeTeamId.isNullOrBlank()) {
                            async { fetchProbableLineup(match.leagueSlug, match.homeTeamId, match.homeTeam) }
                        } else null
                        val probableAwayDeferred = if (awayLineup == null && !match.awayTeamId.isNullOrBlank()) {
                            async { fetchProbableLineup(match.leagueSlug, match.awayTeamId, match.awayTeam) }
                        } else null

                        if (homeLineup == null) homeLineup = probableHomeDeferred?.await()
                        if (awayLineup == null) awayLineup = probableAwayDeferred?.await()
                    }
                }

                val boxTeams = summary?.boxscore?.teams ?: emptyList()
                val homeBox = boxTeams.firstOrNull { it.homeAway.equals("home", ignoreCase = true) }
                    ?: boxTeams.getOrNull(0)
                val awayBox = boxTeams.firstOrNull { it.homeAway.equals("away", ignoreCase = true) }
                    ?: boxTeams.getOrNull(1)

                val comp = summary?.header?.competitions?.firstOrNull()
                val headerHome = comp?.competitors?.firstOrNull { it.homeAway.equals("home", ignoreCase = true) }
                val headerAway = comp?.competitors?.firstOrNull { it.homeAway.equals("away", ignoreCase = true) }

                val stats = buildStatisticsRows(
                    homeBox?.statistics ?: headerHome?.statistics,
                    awayBox?.statistics ?: headerAway?.statistics
                )

                val keyTimeline = (summary?.keyEvents ?: emptyList()).mapIndexedNotNull { idx, keyEvent ->
                    mapKeyEventToItem(match.id, idx, keyEvent, match.homeTeam, match.awayTeam)
                }
                val compDetailsTimeline = (comp?.details ?: emptyList()).mapIndexedNotNull { idx, detail ->
                    mapDetailDtoToEvent(match.id, idx, detail, match.homeTeamId, match.homeTeam, match.awayTeam)
                }
                val timeline = when {
                    keyTimeline.isNotEmpty() -> keyTimeline
                    compDetailsTimeline.isNotEmpty() -> compDetailsTimeline
                    else -> match.events
                }

                Result.success(
                    MatchDetails(
                        matchId = match.id,
                        homeLineup = homeLineup,
                        awayLineup = awayLineup,
                        statistics = stats,
                        timelineEvents = timeline,
                        homeRecord = headerHome?.records?.firstOrNull()?.summary,
                        awayRecord = headerAway?.records?.firstOrNull()?.summary,
                        homeForm = headerHome?.form,
                        awayForm = headerAway?.form,
                        attendance = summary?.gameInfo?.attendance,
                        venueCity = summary?.gameInfo?.venue?.address?.city
                            ?: comp?.venue?.address?.city
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private suspend fun fetchProbableLineup(
        leagueSlug: String,
        teamId: String,
        fallbackTeamName: String
    ): TeamLineup? {
        return try {
            val rosterResponse = apiService.getTeamRoster(leagueSlug, teamId)
            val athletes = rosterResponse.athletes ?: return null
            if (athletes.isEmpty()) return null

            val mapped = athletes.mapNotNull { athlete ->
                val name = athlete.shortName ?: athlete.displayName ?: return@mapNotNull null
                val rawPos = athlete.position?.abbreviation ?: athlete.position?.displayName
                val group = classifyPositionGroup(rawPos)
                LineupPlayer(
                    name = name,
                    jersey = athlete.jersey ?: "",
                    position = translatePosition(rawPos),
                    positionGroup = group,
                    isStarter = false
                )
            }

            val gks = mapped.filter { it.positionGroup == PositionGroup.GK }.take(1)
            val defs = mapped.filter { it.positionGroup == PositionGroup.DEF }.take(4)
            val mids = mapped.filter { it.positionGroup == PositionGroup.MID }.take(3)
            val fwds = mapped.filter { it.positionGroup == PositionGroup.FWD }.take(3)

            val selectedStarters = (gks + defs + mids + fwds).map { it.copy(isStarter = true) }.toMutableList()
            if (selectedStarters.size < 11) {
                val chosenNames = selectedStarters.map { it.name }.toSet()
                val extras = mapped.filterNot { it.name in chosenNames }.take(11 - selectedStarters.size)
                selectedStarters.addAll(extras.map { it.copy(isStarter = true) })
            }
            val starterNames = selectedStarters.map { it.name }.toSet()
            val subs = mapped.filterNot { it.name in starterNames }.take(7)

            TeamLineup(
                teamName = rosterResponse.team?.shortDisplayName ?: rosterResponse.team?.displayName ?: fallbackTeamName,
                formation = "4-3-3",
                isProbable = true,
                starters = selectedStarters,
                substitutes = subs
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchNewsAndTransfers(): Result<List<NewsArticleItem>> =
        withContext(Dispatchers.IO) {
            try {
                val sources = listOf(
                    "all" to "عالمي",
                    "uefa.champions" to "أبطال أوروبا",
                    "eng.1" to "البريميرليج",
                    "esp.1" to "الليغا",
                    "ita.1" to "الكالتشيو"
                )
                val allArticles = coroutineScope {
                    sources.map { (slug, tag) ->
                        async {
                            try {
                                val response = apiService.getNews(slug, limit = 20)
                                (response.articles ?: emptyList()).mapNotNull { dto ->
                                    mapArticle(dto, tag)
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                    }.awaitAll().flatten()
                }

                val deduplicated = allArticles
                    .distinctBy { it.id }
                    .sortedByDescending { it.publishedEpochMillis }

                if (deduplicated.isEmpty()) {
                    Result.failure(IllegalStateException("لم يتم العثور على أخبار حالياً"))
                } else {
                    Result.success(deduplicated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun mapDetailDtoToEvent(
        matchId: String,
        index: Int,
        dto: EspnMatchDetailEventDto,
        homeTeamId: String?,
        homeTeamName: String,
        awayTeamName: String
    ): MatchEventItem? {
        val typeText = dto.type?.text.orEmpty()
        val minute = dto.clock?.displayValue?.takeIf { it.isNotBlank() } ?: ""
        val player = dto.athletesInvolved?.firstOrNull()?.let { it.shortName ?: it.displayName }.orEmpty()
        val teamName = dto.team?.shortDisplayName ?: dto.team?.displayName
            ?: if (dto.team?.id != null && dto.team.id == homeTeamId) homeTeamName else awayTeamName

        val eventType = classifyEventType(
            typeText = typeText,
            scoringPlay = dto.scoringPlay == true,
            yellowCard = dto.yellowCard == true,
            redCard = dto.redCard == true
        )

        val desc = buildArabicEventDescription(
            eventType = eventType,
            rawType = typeText,
            playerName = player,
            teamName = teamName,
            isPenalty = dto.penaltyKick == true,
            isOwnGoal = dto.ownGoal == true
        )
        val key = "$matchId|${eventType.name}|$minute|$player|$index"
        return MatchEventItem(
            eventKey = key,
            minute = minute,
            type = eventType,
            playerName = player,
            teamName = teamName,
            descriptionArabic = desc
        )
    }

    private fun mapKeyEventToItem(
        matchId: String,
        index: Int,
        dto: EspnKeyEventDto,
        homeTeamName: String,
        awayTeamName: String
    ): MatchEventItem? {
        val typeText = dto.type?.text.orEmpty()
        val rawText = dto.shortText ?: dto.text ?: typeText
        if (rawText.isBlank() && typeText.isBlank()) return null

        val minute = dto.clock?.displayValue?.takeIf { it.isNotBlank() } ?: ""
        val player = dto.participants?.firstOrNull()?.athlete?.let { it.shortName ?: it.displayName }.orEmpty()
        val teamName = dto.team?.shortDisplayName ?: dto.team?.displayName ?: "$homeTeamName × $awayTeamName"

        val eventType = classifyEventType(
            typeText = "$typeText $rawText",
            scoringPlay = dto.scoringPlay == true,
            yellowCard = typeText.contains("yellow", ignoreCase = true) || rawText.contains("yellow card", ignoreCase = true),
            redCard = typeText.contains("red", ignoreCase = true) || rawText.contains("red card", ignoreCase = true)
        )

        val desc = buildArabicEventDescription(
            eventType = eventType,
            rawType = typeText.ifBlank { rawText },
            playerName = player,
            teamName = teamName,
            isPenalty = rawText.contains("penalty", ignoreCase = true),
            isOwnGoal = rawText.contains("own goal", ignoreCase = true)
        )
        val key = "$matchId|${dto.id ?: index}|${eventType.name}|$minute|$player"
        return MatchEventItem(
            eventKey = key,
            minute = minute,
            type = eventType,
            playerName = player,
            teamName = teamName,
            descriptionArabic = desc
        )
    }

    private fun classifyEventType(
        typeText: String,
        scoringPlay: Boolean,
        yellowCard: Boolean,
        redCard: Boolean
    ): MatchEventType {
        val lower = typeText.lowercase(Locale.ROOT)
        return when {
            redCard || lower.contains("red card") || lower.contains("second yellow") -> MatchEventType.RED_CARD
            yellowCard || lower.contains("yellow card") -> MatchEventType.YELLOW_CARD
            scoringPlay || lower.contains("goal") || lower.contains("penalty - scored") -> MatchEventType.GOAL
            lower.contains("substitution") || lower.contains("sub") -> MatchEventType.SUBSTITUTION
            else -> MatchEventType.OTHER
        }
    }

    private fun buildArabicEventDescription(
        eventType: MatchEventType,
        rawType: String,
        playerName: String,
        teamName: String,
        isPenalty: Boolean,
        isOwnGoal: Boolean
    ): String {
        val playerSuffix = if (playerName.isNotBlank()) "لـ $playerName " else ""
        val teamSuffix = if (teamName.isNotBlank()) "($teamName)" else ""
        return when (eventType) {
            MatchEventType.GOAL -> when {
                isOwnGoal -> "هدف بالخطأ في مرماه ${playerSuffix}$teamSuffix".trim()
                isPenalty -> "هدف من ركلة جزاء ${playerSuffix}$teamSuffix".trim()
                else -> "هدف ${playerSuffix}$teamSuffix".trim()
            }
            MatchEventType.YELLOW_CARD -> "إنذار (بطاقة صفراء) ${playerSuffix}$teamSuffix".trim()
            MatchEventType.RED_CARD -> "طرد (بطاقة حمراء) ${playerSuffix}$teamSuffix".trim()
            MatchEventType.SUBSTITUTION -> "تبديل ${playerSuffix}$teamSuffix".trim()
            MatchEventType.OTHER -> {
                val base = rawType.ifBlank { "حدث في المباراة" }
                "$base ${playerSuffix}$teamSuffix".trim()
            }
        }
    }

    private fun mapOfficialLineup(dto: EspnRosterEntryDto): TeamLineup? {
        val players = (dto.roster ?: emptyList()).mapNotNull { player ->
            val name = player.athlete?.shortName ?: player.athlete?.displayName ?: return@mapNotNull null
            val rawPos = player.position?.abbreviation ?: player.position?.displayName
            LineupPlayer(
                name = name,
                jersey = player.jersey ?: "",
                position = translatePosition(rawPos),
                positionGroup = classifyPositionGroup(rawPos),
                isStarter = player.starter == true
            )
        }
        if (players.isEmpty()) return null
        return TeamLineup(
            teamName = dto.team?.shortDisplayName ?: dto.team?.displayName ?: "",
            formation = dto.formation,
            isProbable = false,
            starters = players.filter { it.isStarter },
            substitutes = players.filter { !it.isStarter }
        )
    }

    private fun classifyPositionGroup(pos: String?): PositionGroup {
        val p = pos?.uppercase(Locale.ROOT).orEmpty()
        return when {
            p == "G" || p == "GK" || p.contains("GOAL") -> PositionGroup.GK
            p == "D" || p == "DF" || p.contains("BACK") || p.contains("DEF") -> PositionGroup.DEF
            p == "M" || p == "MF" || p.contains("MID") -> PositionGroup.MID
            else -> PositionGroup.FWD
        }
    }

    private fun buildStatisticsRows(
        homeStats: List<EspnTeamStatDto>?,
        awayStats: List<EspnTeamStatDto>?
    ): List<MatchStatRow> {
        if (homeStats.isNullOrEmpty() || awayStats.isNullOrEmpty()) return emptyList()
        val awayByName = awayStats.associateBy { it.name ?: it.label ?: "" }
        val preferredOrder = listOf(
            "possessionPct",
            "totalShots",
            "shotsOnTarget",
            "wonCorners",
            "accuratePasses",
            "passPct",
            "foulsCommitted",
            "offsides",
            "saves",
            "yellowCards",
            "redCards"
        )

        val sortedHome = homeStats.sortedBy { stat ->
            val idx = preferredOrder.indexOf(stat.name ?: "")
            if (idx == -1) 999 else idx
        }

        return sortedHome.mapNotNull { hStat ->
            val key = hStat.name ?: hStat.label ?: return@mapNotNull null
            val aStat = awayByName[key] ?: return@mapNotNull null
            val homeVal = hStat.displayValue ?: return@mapNotNull null
            val awayVal = aStat.displayValue ?: return@mapNotNull null

            val hNum = homeVal.replace("%", "").trim().toFloatOrNull() ?: 0f
            val aNum = awayVal.replace("%", "").trim().toFloatOrNull() ?: 0f
            val total = hNum + aNum
            val ratio = if (total > 0f) (hNum / total).coerceIn(0.05f, 0.95f) else 0.5f

            MatchStatRow(
                labelArabic = translateStatLabel(hStat.name, hStat.label),
                homeValue = homeVal,
                awayValue = awayVal,
                homeRatio = ratio
            )
        }
    }

    private fun translateStatLabel(name: String?, fallbackLabel: String?): String = when (name) {
        "possessionPct" -> "الاستحواذ"
        "totalShots" -> "إجمالي التسديدات"
        "shotsOnTarget" -> "تسديدات على المرمى"
        "wonCorners" -> "الركنيات"
        "accuratePasses" -> "التمريرات الصحيحة"
        "passPct" -> "دقة التمرير"
        "foulsCommitted" -> "الأخطاء"
        "offsides" -> "التسلل"
        "saves" -> "التصديات"
        "yellowCards" -> "بطاقات صفراء"
        "redCards" -> "بطاقات حمراء"
        else -> fallbackLabel ?: name ?: "إحصائية"
    }

    private fun translatePosition(pos: String?): String = when (pos?.uppercase(Locale.ROOT)) {
        "G", "GK", "GOALKEEPER" -> "حارس"
        "D", "DF", "CB", "LB", "RB", "WB", "DEFENDER" -> "دفاع"
        "M", "MF", "CM", "CDM", "CAM", "LM", "RM", "MIDFIELDER" -> "وسط"
        "F", "FW", "ST", "CF", "LW", "RW", "FORWARD", "ATTACKER" -> "هجوم"
        else -> pos.orEmpty()
    }

    private fun mapEventToMatch(event: EspnEventDto, leagueInfo: WorldLeagueInfo): MatchItem? {
        val id = event.id ?: return null
        val comp = event.competitions?.firstOrNull() ?: return null
        val competitors = comp.competitionsOrNullSafe() ?: return null
        val home = competitors.firstOrNull { it.homeAway.equals("home", ignoreCase = true) }
            ?: competitors.getOrNull(0) ?: return null
        val away = competitors.firstOrNull { it.homeAway.equals("away", ignoreCase = true) }
            ?: competitors.getOrNull(1) ?: return null

        val statusDto = comp.status ?: event.status
        val statusType = statusDto?.type
        val state = statusType?.state?.lowercase(Locale.ROOT).orEmpty()
        val typeName = statusType?.name?.uppercase(Locale.ROOT).orEmpty()
        val shortDetail = statusType?.shortDetail.orEmpty()

        val status = when {
            typeName.contains("POSTPONED") || typeName.contains("CANCELED") -> MatchStatus.POSTPONED
            typeName.contains("HALFTIME") || shortDetail.equals("HT", ignoreCase = true) -> MatchStatus.HALFTIME
            state == "in" -> MatchStatus.LIVE
            state == "post" || statusType?.completed == true -> MatchStatus.FINISHED
            else -> MatchStatus.UPCOMING
        }

        val epochMillis = parseIsoDateMillis(comp.date ?: event.date)
        val formattedTime = formatEgyptTime(epochMillis)

        val statusText = when (status) {
            MatchStatus.LIVE -> statusDto?.displayClock?.takeIf { it.isNotBlank() } ?: "مباشر"
            MatchStatus.HALFTIME -> "استراحة"
            MatchStatus.FINISHED -> "انتهت"
            MatchStatus.POSTPONED -> "مؤجلة"
            MatchStatus.UPCOMING -> formattedTime
        }

        val homeScore = if (status == MatchStatus.UPCOMING || status == MatchStatus.POSTPONED) {
            null
        } else {
            home.score?.toIntOrNull()
        }
        val awayScore = if (status == MatchStatus.UPCOMING || status == MatchStatus.POSTPONED) {
            null
        } else {
            away.score?.toIntOrNull()
        }

        val homeTeamId = home.team?.id ?: home.id
        val awayTeamId = away.team?.id ?: away.id
        val homeName = home.team?.shortDisplayName ?: home.team?.displayName ?: "الفريق 1"
        val awayName = away.team?.shortDisplayName ?: away.team?.displayName ?: "الفريق 2"

        val isBigMatch = leagueInfo.strengthRank <= 6 ||
            isMajorClub(homeName) || isMajorClub(awayName)

        val matchEvents = (comp.details ?: emptyList()).mapIndexedNotNull { idx, detail ->
            mapDetailDtoToEvent(id, idx, detail, homeTeamId, homeName, awayName)
        }

        return MatchItem(
            id = id,
            leagueSlug = leagueInfo.slug,
            leagueArabicName = leagueInfo.arabicName,
            leagueRank = leagueInfo.strengthRank,
            homeTeamId = homeTeamId,
            awayTeamId = awayTeamId,
            homeTeam = homeName,
            awayTeam = awayName,
            homeLogo = home.team?.logo,
            awayLogo = away.team?.logo,
            homeScore = homeScore,
            awayScore = awayScore,
            status = status,
            statusText = statusText,
            kickoffTimeFormatted = formattedTime,
            kickoffEpochMillis = epochMillis,
            venueName = comp.venue?.fullName,
            isBigMatch = isBigMatch,
            events = matchEvents
        )
    }

    private fun isMajorClub(teamName: String): Boolean {
        val normalized = teamName.lowercase(Locale.ROOT)
        return MAJOR_CLUB_KEYWORDS.any { normalized.contains(it) }
    }

    private fun EspnCompetitionDto.competitionsOrNullSafe(): List<EspnCompetitorDto>? =
        competitors?.takeIf { it.size >= 2 }

    private fun mapArticle(dto: EspnArticleDto, defaultTag: String): NewsArticleItem? {
        val headline = dto.headline?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val description = dto.description?.trim().orEmpty()
        val id = dto.id?.toString() ?: headline.hashCode().toString()
        val epochMillis = parseIsoDateMillis(dto.published)
        val combinedText = "$headline $description ${dto.categories?.joinToString(" ") { it.description.orEmpty() }}".lowercase(Locale.ROOT)
        val isTransfer = TRANSFER_KEYWORDS.any { combinedText.contains(it) }
        val imageUrl = dto.images
            ?.sortedByDescending { (it.width ?: 0) * (it.height ?: 0) }
            ?.firstOrNull { !it.url.isNullOrBlank() }
            ?.url

        return NewsArticleItem(
            id = id,
            headline = headline,
            description = description,
            imageUrl = imageUrl,
            articleUrl = dto.links?.web?.href,
            sourceLabel = dto.byline?.takeIf { it.isNotBlank() } ?: "ESPN Soccer",
            publishedLabel = formatRelativeDate(epochMillis),
            publishedEpochMillis = epochMillis,
            isTransferNews = isTransfer,
            leagueTag = defaultTag
        )
    }

    private fun statusSortOrder(status: MatchStatus): Int = when (status) {
        MatchStatus.LIVE -> 0
        MatchStatus.HALFTIME -> 1
        MatchStatus.UPCOMING -> 2
        MatchStatus.FINISHED -> 3
        MatchStatus.POSTPONED -> 4
    }

    private fun formatQueryDateInEgypt(offsetDays: Int): String {
        val cal = Calendar.getInstance(egyptTimeZone)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = egyptTimeZone
        }
        return sdf.format(cal.time)
    }

    private fun parseIsoDateMillis(iso: String?): Long {
        if (iso.isNullOrBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return System.currentTimeMillis()
    }

    private fun formatEgyptTime(epochMillis: Long): String {
        val cal = Calendar.getInstance(egyptTimeZone).apply {
            timeInMillis = epochMillis
        }
        val sdf = SimpleDateFormat("hh:mm", Locale.US).apply {
            timeZone = egyptTimeZone
        }
        val period = if (cal.get(Calendar.AM_PM) == Calendar.PM) "م" else "ص"
        return "${sdf.format(Date(epochMillis))} $period"
    }

    private fun formatRelativeDate(epochMillis: Long): String {
        val diffMinutes = ((System.currentTimeMillis() - epochMillis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMinutes < 60L -> "منذ $diffMinutes دقيقة"
            diffMinutes < 1440L -> "منذ ${diffMinutes / 60L} ساعة"
            else -> SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                timeZone = egyptTimeZone
            }.format(Date(epochMillis))
        }
    }

    companion object {
        private val TRANSFER_KEYWORDS = listOf(
            "transfer", "sign", "signing", "loan", "deal", "bid", "target",
            "contract", "move", "window", "rumour", "rumor", "swap", "join",
            "exit", "free agent", "offer", "fee", "release clause", "linked",
            "want", "chase", "extend", "extension", "depart", "sale"
        )

        private val MAJOR_CLUB_KEYWORDS = listOf(
            "real madrid", "barcelona", "atletico", "liverpool", "arsenal",
            "man city", "manchester city", "man united", "manchester united",
            "chelsea", "tottenham", "bayern", "dortmund", "leverkusen",
            "psg", "paris saint-germain", "inter", "milan", "juventus", "napoli",
            "roma", "alahly", "al ahly", "ahly", "zamalek", "pyramids",
            "hilal", "al hilal", "nassr", "al nassr", "ittihad", "al ittihad",
            "benfica", "porto", "ajax", "feyenoord", "boca", "river plate", "flamengo"
        )

        fun createDefaultApiService(): EspnApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl("https://site.api.espn.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(EspnApiService::class.java)
        }
    }
}
