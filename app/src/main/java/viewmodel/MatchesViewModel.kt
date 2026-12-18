package com.example.footballzone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.footballzone.api.FootballMatch
import com.example.footballzone.repository.FootballRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MatchesUiState(
    val matches: List<FootballMatch> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val errorMessage: String? = null
)

class MatchesViewModel : ViewModel() {

    private val repository = FootballRepository()

    private val _uiState = MutableStateFlow(MatchesUiState())
    val uiState: StateFlow<MatchesUiState> = _uiState.asStateFlow()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private var oldestLoadedDate: Calendar = Calendar.getInstance()

    private fun formatDate(calendar: Calendar): String {
        return dateFormat.format(calendar.time)
    }

    fun loadMatches() {
        if (_uiState.value.isLoading || _uiState.value.matches.isNotEmpty()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val today = Calendar.getInstance()

                val fromDate = today.clone() as Calendar
                fromDate.add(Calendar.DAY_OF_YEAR, -90)

                val toDate = today.clone() as Calendar
                toDate.add(Calendar.DAY_OF_YEAR, 90)

                val matches = repository.getMatches(
                    dateFrom = formatDate(fromDate),
                    dateTo = formatDate(toDate)
                )

                oldestLoadedDate = fromDate

                _uiState.value = MatchesUiState(
                    matches = matches,
                    hasMore = true
                )
            } catch (e: Exception) {
                _uiState.value = MatchesUiState(
                    errorMessage = e.message ?: "Не удалось загрузить матчи"
                )
            }
        }
    }

    fun loadOlderMatches() {
        val currentState = _uiState.value

        if (currentState.isLoading ||
            currentState.isLoadingMore ||
            !currentState.hasMore
        ) return

        viewModelScope.launch {
            _uiState.value = currentState.copy(isLoadingMore = true)

            try {
                val toDate = oldestLoadedDate.clone() as Calendar
                toDate.add(Calendar.DAY_OF_YEAR, -1)

                val fromDate = toDate.clone() as Calendar
                fromDate.add(Calendar.DAY_OF_YEAR, -30)

                val olderMatches = repository.getMatches(
                    dateFrom = formatDate(fromDate),
                    dateTo = formatDate(toDate)
                )

                oldestLoadedDate = fromDate

                _uiState.value = _uiState.value.copy(
                    matches = _uiState.value.matches + olderMatches,
                    isLoadingMore = false,
                    hasMore = olderMatches.isNotEmpty()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    errorMessage = e.message ?: "Не удалось загрузить старые матчи"
                )
            }
        }
    }
}
