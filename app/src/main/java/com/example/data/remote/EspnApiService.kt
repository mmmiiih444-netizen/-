package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface EspnApiService {
    @GET("apis/site/v2/sports/soccer/{league}/scoreboard")
    suspend fun getScoreboard(
        @Path("league") league: String,
        @Query("dates") dates: String
    ): EspnScoreboardResponse

    @GET("apis/site/v2/sports/soccer/{league}/summary")
    suspend fun getMatchSummary(
        @Path("league") league: String,
        @Query("event") eventId: String
    ): EspnSummaryResponse

    @GET("apis/site/v2/sports/soccer/{league}/teams/{teamId}/roster")
    suspend fun getTeamRoster(
        @Path("league") league: String,
        @Path("teamId") teamId: String
    ): EspnTeamRosterResponse

    @GET("apis/site/v2/sports/soccer/{league}/news")
    suspend fun getNews(
        @Path("league") league: String,
        @Query("limit") limit: Int = 25
    ): EspnNewsResponse
}
