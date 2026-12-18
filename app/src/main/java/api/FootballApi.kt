package com.example.footballzone.api

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface FootballApi {

    @GET("competitions/{code}/matches")
    suspend fun getMatches(
        @Path("code") competitionCode: String,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): Response<MatchesResponse>

    @GET("competitions/{code}/standings")
    suspend fun getStandings(
        @Path("code") competitionCode: String
    ): Response<StandingsResponse>

    @GET("competitions/{code}/teams")
    suspend fun getTeams(
        @Path("code") competitionCode: String
    ): Response<TeamsResponse>
}
