package com.example.ui.matches

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LineupPlayer
import com.example.domain.MatchDetails
import com.example.domain.MatchEventItem
import com.example.domain.MatchEventType
import com.example.domain.MatchItem
import com.example.domain.MatchStatRow
import com.example.domain.MatchStatus
import com.example.domain.PositionGroup
import com.example.domain.TeamLineup
import com.example.ui.components.LeagueRankBadge
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.TeamCrest
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchNavyDeep
import com.example.ui.theme.ScoreboardFontFamily

@Composable
fun MatchDetailsScreen(
    match: MatchItem,
    detailsState: MatchDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPredictClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "التشكيلات",
        "الأحداث",
        "الإحصائيات",
        "التفاصيل"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MatchCenterHeader(
                    match = match,
                    onBack = onBack,
                    onRefresh = onRetry
                )
            }

            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selectedTab == index) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        )
                    }
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    when (selectedTab) {
                        0 -> LineupsCenterContent(
                            detailsState = detailsState,
                            onRetry = onRetry
                        )

                        1 -> MatchEventsTimelineContent(
                            match = match,
                            detailsState = detailsState,
                            onRetry = onRetry
                        )

                        2 -> StatisticsCenterContent(
                            match = match,
                            detailsState = detailsState,
                            onRetry = onRetry
                        )

                        else -> OverviewCenterContent(
                            match = match,
                            detailsState = detailsState
                        )
                    }
                }
            }

            if (match.status == MatchStatus.UPCOMING) {
                item {
                    Button(
                        onClick = onPredictClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(52.dp)
                            .testTag("match_center_predict_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.predict_this_match),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchEventsTimelineContent(
    match: MatchItem,
    detailsState: MatchDetailsUiState,
    onRetry: () -> Unit
) {
    val events: List<MatchEventItem> = when (detailsState) {
        is MatchDetailsUiState.Success -> {
            detailsState.details.timelineEvents.ifEmpty { match.events }
        }
        else -> match.events
    }

    if (detailsState is MatchDetailsUiState.Loading && events.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    if (events.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timeline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = if (match.status == MatchStatus.UPCOMING) {
                        "لم تنطلق المباراة بعد — ستظهر هنا الأهداف والإنذارات لحظة بلحظة فور البداية."
                    } else {
                        "لا توجد أحداث مسجلة لهذه المباراة حتى الآن."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (detailsState is MatchDetailsUiState.Error) {
                    Button(onClick = onRetry) { Text(stringResource(R.string.retry_button)) }
                }
            }
        }
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "أحداث المباراة لحظة بلحظة",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            events.forEachIndexed { index, event ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
                MatchEventRow(event = event)
            }
        }
    }
}

@Composable
private fun MatchEventRow(event: MatchEventItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.width(46.dp)
        ) {
            Text(
                text = event.minute.ifBlank { "•" },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = ScoreboardFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 5.dp)
            )
        }

        when (event.type) {
            MatchEventType.GOAL -> Icon(
                imageVector = Icons.Filled.SportsSoccer,
                contentDescription = "هدف",
                tint = PitchEmerald,
                modifier = Modifier.size(22.dp)
            )

            MatchEventType.YELLOW_CARD -> Box(
                modifier = Modifier
                    .size(width = 14.dp, height = 19.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ChampionshipGold)
            )

            MatchEventType.RED_CARD -> Box(
                modifier = Modifier
                    .size(width = 14.dp, height = 19.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(LiveCrimson)
            )

            MatchEventType.SUBSTITUTION -> Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = "تبديل",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )

            MatchEventType.OTHER -> Icon(
                imageVector = Icons.Filled.Timeline,
                contentDescription = "حدث",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.descriptionArabic,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            if (event.teamName.isNotBlank()) {
                Text(
                    text = event.teamName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MatchCenterHeader(
    match: MatchItem,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_stadium_hero_1797431004080),
            contentDescription = match.leagueArabicName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PitchNavyDeep.copy(alpha = 0.72f),
                            PitchNavyDeep.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = PitchNavyDeep.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, IceWhite.copy(alpha = 0.25f))
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("match_center_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = IceWhite
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LeagueRankBadge(rank = match.leagueRank)
                    Text(
                        text = match.leagueArabicName,
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = PitchNavyDeep.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, IceWhite.copy(alpha = 0.25f))
                ) {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.refresh_button),
                            tint = PitchEmerald
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TeamCrest(logoUrl = match.homeLogo, teamName = match.homeTeam, size = 62.dp)
                    Text(
                        text = match.homeTeam,
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (match.status) {
                        MatchStatus.LIVE, MatchStatus.HALFTIME -> {
                            Text(
                                text = "${match.homeScore ?: 0} : ${match.awayScore ?: 0}",
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = ScoreboardFontFamily),
                                color = IceWhite
                            )
                            LivePulseBadge(label = match.statusText)
                        }

                        MatchStatus.FINISHED -> {
                            Text(
                                text = "${match.homeScore ?: 0} : ${match.awayScore ?: 0}",
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = ScoreboardFontFamily),
                                color = PitchEmerald
                            )
                            Text(
                                text = stringResource(R.string.status_finished),
                                style = MaterialTheme.typography.labelMedium,
                                color = IceWhite.copy(alpha = 0.75f)
                            )
                        }

                        MatchStatus.POSTPONED -> {
                            Text(
                                text = "--",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ScoreboardFontFamily),
                                color = LiveCrimson
                            )
                            Text(
                                text = stringResource(R.string.status_postponed),
                                style = MaterialTheme.typography.labelMedium,
                                color = LiveCrimson
                            )
                        }

                        MatchStatus.UPCOMING -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PitchEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = match.kickoffTimeFormatted,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = ScoreboardFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ChampionshipGold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.egypt_time_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = IceWhite.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TeamCrest(logoUrl = match.awayLogo, teamName = match.awayTeam, size = 62.dp)
                    Text(
                        text = match.awayTeam,
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }

            if (match.isBigMatch) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ChampionshipGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = ChampionshipGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.big_match_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionshipGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineupsCenterContent(
    detailsState: MatchDetailsUiState,
    onRetry: () -> Unit
) {
    when (detailsState) {
        MatchDetailsUiState.Idle, MatchDetailsUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "جاري تجهيز التشكيلات والتشكيلة المتوقعة...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is MatchDetailsUiState.Error -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = detailsState.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onRetry) { Text(stringResource(R.string.retry_button)) }
                }
            }
        }

        is MatchDetailsUiState.Success -> {
            val details = detailsState.details
            if (details.homeLineup == null && details.awayLineup == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = stringResource(R.string.no_lineups_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                var showHome by remember { mutableStateOf(true) }
                val activeLineup = if (showHome) {
                    details.homeLineup ?: details.awayLineup
                } else {
                    details.awayLineup ?: details.homeLineup
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        details.homeLineup?.let { home ->
                            TeamSelectorPill(
                                teamName = home.teamName,
                                formation = home.formation,
                                selected = showHome,
                                onClick = { showHome = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        details.awayLineup?.let { away ->
                            TeamSelectorPill(
                                teamName = away.teamName,
                                formation = away.formation,
                                selected = !showHome,
                                onClick = { showHome = false },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    activeLineup?.let { lineup ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (lineup.isProbable) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (lineup.isProbable) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (lineup.isProbable) {
                                    "التشكيلة المتوقعة (تُحدّث للتشكيلة الرسمية قبل المباراة بحوالي ساعة)"
                                } else {
                                    "التشكيلة الرسمية المعتمدة للمباراة"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (lineup.isProbable) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        TacticalPitchCard(lineup = lineup)

                        LineupPlayersListCard(lineup = lineup)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamSelectorPill(
    teamName: String,
    formation: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = teamName,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!formation.isNullOrBlank()) {
                Text(
                    text = "${stringResource(R.string.formation_label)}: $formation",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreboardFontFamily),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun TacticalPitchCard(lineup: TeamLineup) {
    val gks = lineup.starters.filter { it.positionGroup == PositionGroup.GK }
    val defs = lineup.starters.filter { it.positionGroup == PositionGroup.DEF }
    val mids = lineup.starters.filter { it.positionGroup == PositionGroup.MID }
    val fwds = lineup.starters.filter { it.positionGroup == PositionGroup.FWD }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, Color(0xFF15803D))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stripeCount = 8
                val stripeHeight = size.height / stripeCount
                for (i in 0 until stripeCount) {
                    drawRect(
                        color = if (i % 2 == 0) Color(0xFF0D5C2E) else Color(0xFF116D37),
                        topLeft = Offset(0f, i * stripeHeight),
                        size = Size(size.width, stripeHeight)
                    )
                }
                val lineColor = Color.White.copy(alpha = 0.35f)
                val stroke = Stroke(width = 3f)
                drawRect(
                    color = lineColor,
                    topLeft = Offset(18f, 18f),
                    size = Size(size.width - 36f, size.height - 36f),
                    style = stroke
                )
                drawLine(
                    color = lineColor,
                    start = Offset(18f, size.height / 2f),
                    end = Offset(size.width - 18f, size.height / 2f),
                    strokeWidth = 3f
                )
                drawCircle(
                    color = lineColor,
                    radius = size.width * 0.14f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = stroke
                )
                val boxWidth = size.width * 0.48f
                val boxHeight = size.height * 0.16f
                drawRect(
                    color = lineColor,
                    topLeft = Offset((size.width - boxWidth) / 2f, 18f),
                    size = Size(boxWidth, boxHeight),
                    style = stroke
                )
                drawRect(
                    color = lineColor,
                    topLeft = Offset((size.width - boxWidth) / 2f, size.height - 18f - boxHeight),
                    size = Size(boxWidth, boxHeight),
                    style = stroke
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                PitchLineRow(players = fwds)
                PitchLineRow(players = mids)
                PitchLineRow(players = defs)
                PitchLineRow(players = gks)
            }
        }
    }
}

@Composable
private fun PitchLineRow(players: List<LineupPlayer>) {
    if (players.isEmpty()) {
        Spacer(modifier = Modifier.height(48.dp))
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        players.forEach { player ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 78.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = if (player.positionGroup == PositionGroup.GK) ChampionshipGold else PitchNavyDeep,
                    border = BorderStroke(1.5.dp, IceWhite)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = player.jersey.ifBlank { "•" },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ScoreboardFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (player.positionGroup == PositionGroup.GK) PitchNavyDeep else IceWhite
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PitchNavyDeep.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = player.name.substringAfterLast(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LineupPlayersListCard(lineup: TeamLineup) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (lineup.isProbable) "التشكيل المتوقع (11 لاعب)" else stringResource(R.string.starting_xi),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            lineup.starters.forEach { player ->
                PlayerRow(player = player, muted = false)
            }

            if (lineup.substitutes.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Text(
                    text = if (lineup.isProbable) "أبرز البدلاء المتاحين" else stringResource(R.string.substitutes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                lineup.substitutes.forEach { player ->
                    PlayerRow(player = player, muted = true)
                }
            }
        }
    }
}

@Composable
private fun PlayerRow(player: LineupPlayer, muted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.width(36.dp)
            ) {
                Text(
                    text = player.jersey.ifBlank { "-" },
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = ScoreboardFontFamily),
                    color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            Text(
                text = player.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
        }
        if (player.position.isNotBlank()) {
            Text(
                text = player.position,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatisticsCenterContent(
    match: MatchItem,
    detailsState: MatchDetailsUiState,
    onRetry: () -> Unit
) {
    when (detailsState) {
        MatchDetailsUiState.Idle, MatchDetailsUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        is MatchDetailsUiState.Error -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = detailsState.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onRetry) { Text(stringResource(R.string.retry_button)) }
                }
            }
        }

        is MatchDetailsUiState.Success -> {
            val details = detailsState.details
            val hasFormOrRecord = !details.homeRecord.isNullOrBlank() ||
                !details.awayRecord.isNullOrBlank() ||
                !details.homeForm.isNullOrBlank() ||
                !details.awayForm.isNullOrBlank()

            if (details.statistics.isEmpty() && !hasFormOrRecord) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = stringResource(R.string.no_stats_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (hasFormOrRecord) {
                        TeamFormComparisonCard(match = match, details = details)
                    }
                    if (details.statistics.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = if (match.isBigMatch) "إحصائيات القمة المباشرة" else "إحصائيات المباراة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                details.statistics.forEach { stat ->
                                    StatComparisonRow(stat = stat)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamFormComparisonCard(match: MatchItem, details: MatchDetails) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "مستوى وسجل الفريقين قبل اللقاء",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            if (!details.homeRecord.isNullOrBlank() || !details.awayRecord.isNullOrBlank()) {
                StatComparisonRow(
                    stat = MatchStatRow(
                        labelArabic = "سجل الموسم (ف-ت-خ)",
                        homeValue = details.homeRecord ?: "-",
                        awayValue = details.awayRecord ?: "-",
                        homeRatio = 0.5f
                    )
                )
            }
            if (!details.homeForm.isNullOrBlank() || !details.awayForm.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FormStrip(teamName = match.homeTeam, form = details.homeForm.orEmpty())
                    FormStrip(teamName = match.awayTeam, form = details.awayForm.orEmpty())
                }
            }
        }
    }
}

@Composable
private fun FormStrip(teamName: String, form: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = teamName,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            form.takeLast(5).forEach { ch ->
                val (label, bgColor) = when (ch.uppercaseChar()) {
                    'W' -> "ف" to PitchEmerald
                    'D' -> "ت" to ChampionshipGold
                    else -> "خ" to LiveCrimson
                }
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = CircleShape,
                    color = bgColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = PitchNavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatComparisonRow(stat: MatchStatRow) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stat.homeValue,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = ScoreboardFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stat.labelArabic,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stat.awayValue,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = ScoreboardFontFamily),
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(stat.homeRatio)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f - stat.homeRatio)
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }
    }
}

@Composable
private fun OverviewCenterContent(
    match: MatchItem,
    detailsState: MatchDetailsUiState
) {
    val details = (detailsState as? MatchDetailsUiState.Success)?.details
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoRowItem(
                icon = Icons.Outlined.Schedule,
                tint = MaterialTheme.colorScheme.primary,
                text = "موعد المباراة: ${match.kickoffTimeFormatted} (${stringResource(R.string.egypt_time_label)})"
            )
            if (!match.venueName.isNullOrBlank()) {
                InfoRowItem(
                    icon = Icons.Filled.Stadium,
                    tint = MaterialTheme.colorScheme.secondary,
                    text = "الملعب: ${match.venueName}"
                )
            }
            if (!details?.venueCity.isNullOrBlank()) {
                InfoRowItem(
                    icon = Icons.Filled.LocationCity,
                    tint = MaterialTheme.colorScheme.primary,
                    text = "المدينة: ${details?.venueCity}"
                )
            }
            if (details?.attendance != null && details.attendance > 0) {
                InfoRowItem(
                    icon = Icons.Filled.People,
                    tint = MaterialTheme.colorScheme.secondary,
                    text = "الحضور الجماهيري: ${details.attendance} متفرج"
                )
            }
            InfoRowItem(
                icon = Icons.Filled.EmojiEvents,
                tint = MaterialTheme.colorScheme.secondary,
                text = "تصنيف البطولة عالمياً: #${match.leagueRank} • ${match.leagueArabicName}"
            )
        }
    }
}

@Composable
private fun InfoRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
