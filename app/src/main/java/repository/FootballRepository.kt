package com.example.footballzone.repository

import com.example.footballzone.api.RetrofitClient
import com.example.footballzone.api.FootballMatch
import com.example.footballzone.api.TableEntry
import com.example.footballzone.api.TeamInfo

class FootballRepository {

    private val api = RetrofitClient.api

    suspend fun getMatches(
        competitionCode: String = "PL",
        dateFrom: String? = null,
        dateTo: String? = null
    ): List<FootballMatch> {
        val response = api.getMatches(
            competitionCode = competitionCode,
            dateFrom = dateFrom,
            dateTo = dateTo
        )

        if (response.isSuccessful) {
            return response.body()?.matches ?: emptyList()
        }

        throw Exception("Ошибка загрузки матчей: ${response.code()}")
    }

    suspend fun getStandings(competitionCode: String = "PL"): List<TableEntry> {
        val response = api.getStandings(competitionCode)

        if (response.isSuccessful) {
            return response.body()?.standings
                ?.firstOrNull { it.type == "TOTAL" }
                ?.table ?: emptyList()
        }

        throw Exception("Ошибка загрузки таблицы: ${response.code()}")
    }

    suspend fun getTeams(competitionCode: String = "PL"): List<TeamInfo> {
        val response = api.getTeams(competitionCode)

        if (response.isSuccessful) {
            return response.body()?.teams ?: emptyList()
        }

        throw Exception("Ошибка загрузки команд: ${response.code()}")
    }
}
