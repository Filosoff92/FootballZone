package com.example.footballzone.api

import com.google.gson.annotations.SerializedName

data class MatchesResponse(
    val matches: List<FootballMatch>
)

data class FootballMatch(
    val id: Int,
    val utcDate: String,
    val status: String,
    val homeTeam: TeamInfo,
    val awayTeam: TeamInfo,
    val score: MatchScore
)

data class MatchScore(
    val fullTime: FullTimeScore?
)

data class FullTimeScore(
    val home: Int?,
    val away: Int?
)

data class TeamInfo(
    val id: Int,
    val name: String,
    val shortName: String?,
    val crest: String?
)

data class StandingsResponse(
    val standings: List<Standing>
)

data class Standing(
    val type: String,
    val table: List<TableEntry>
)

data class TableEntry(
    val position: Int,
    val team: TeamInfo,
    val playedGames: Int,
    val won: Int,
    val draw: Int,
    val lost: Int,
    val points: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val goalDifference: Int
)

data class TeamsResponse(
    val teams: List<TeamInfo>
)
