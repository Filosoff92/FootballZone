package com.example.footballzone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.footballzone.api.FootballMatch
import com.example.footballzone.repository.FootballRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MatchesUiState(
    val matches: List<FootballMatch> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MatchesViewModel : ViewModel() {

    private val repository = FootballRepository()

    private val _uiState = MutableStateFlow(MatchesUiState())
    val uiState: StateFlow<MatchesUiState> = _uiState.asStateFlow()

    fun loadMatches() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val matches = repository.getMatches()
                _uiState.value = MatchesUiState(matches = matches)
            } catch (e: Exception) {
                _uiState.value = MatchesUiState(
                    errorMessage = e.message ?: "Не удалось загрузить матчи"
                )
            }
        }
    }
}
