package com.example.footballzone.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.example.footballzone.R
import com.example.footballzone.api.FootballMatch
import com.example.footballzone.databinding.FragmentMatchesBinding
import com.example.footballzone.databinding.ItemMatchBinding
import com.example.footballzone.favorites.FavoritesManager
import com.example.footballzone.viewmodel.MatchesViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MatchesFragment : Fragment() {

    private var _binding: FragmentMatchesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MatchesViewModel by viewModels()

    private lateinit var favoritesManager: FavoritesManager

    private var allMatches: List<FootballMatch> = emptyList()
    private var showUpcoming = false
    private var showFavoritesOnly = false

    private var displayedFinishedCount = 10
    private var displayedUpcomingCount = 10
    private var paginationRequestInProgress = false

    private val dateFormatter = DateTimeFormatter
        .ofPattern("dd.MM.yyyy HH:mm")
        .withZone(ZoneId.systemDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMatchesBinding.inflate(inflater, container, false)
        favoritesManager = FavoritesManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.matchesToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                showUpcoming = checkedId == binding.buttonUpcoming.id
                displayedFinishedCount = 10
                displayedUpcomingCount = 10
                displayMatches()
            }
        }

        binding.favoritesToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                showFavoritesOnly =
                    checkedId == binding.buttonFavoriteTeams.id

                displayedFinishedCount = 10
                displayedUpcomingCount = 10
                displayMatches()
            }
        }

        setupScrollListener()

        viewModel.loadMatches()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->

                    binding.progressBar.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE

                    paginationRequestInProgress = state.isLoadingMore

                    when {
                        state.isLoading -> {
                            binding.statusText.text = "Загружаем матчи..."
                        }

                        state.errorMessage != null && state.matches.isEmpty() -> {
                            binding.statusText.text =
                                "Ошибка: ${state.errorMessage}"
                            binding.matchesContainer.removeAllViews()
                        }

                        else -> {
                            allMatches = state.matches
                            displayMatches()

                            if (state.errorMessage != null) {
                                binding.statusText.append(
                                    "\n${state.errorMessage}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun setupScrollListener() {
        val scrollView = binding.matchesContainer.parent as? ScrollView ?: return

        scrollView.setOnScrollChangeListener {
                view: View,
                _: Int,
                scrollY: Int,
                _: Int,
                _: Int ->

            val contentHeight = binding.matchesContainer.height
            val visibleHeight = view.height

            if (scrollY + visibleHeight >= contentHeight - 200) {
                loadNextMatchesPage()
            }
        }
    }

    private fun loadNextMatchesPage() {
        if (paginationRequestInProgress) return

        val favoriteIds = favoritesManager.getFavorites()

        val matchesToDisplay = if (showFavoritesOnly) {
            allMatches.filter {
                it.homeTeam.id in favoriteIds ||
                        it.awayTeam.id in favoriteIds
            }
        } else {
            allMatches
        }

        if (showUpcoming) {
            val upcoming = matchesToDisplay
                .filter {
                    it.status !in listOf(
                        "FINISHED",
                        "AWARDED",
                        "IN_PLAY",
                        "PAUSED",
                        "SUSPENDED",
                        "EXTRA_TIME",
                        "PENALTY_SHOOTOUT"
                    )
                }
                .sortedBy {
                    parseDate(it.utcDate)
                }

            if (displayedUpcomingCount < upcoming.size) {
                displayedUpcomingCount += 10
                displayMatches()
            }
        } else {
            val finished = matchesToDisplay
                .filter {
                    it.status == "FINISHED" || it.status == "AWARDED"
                }
                .sortedByDescending {
                    parseDate(it.utcDate)
                }

            if (displayedFinishedCount < finished.size) {
                displayedFinishedCount += 10
                displayMatches()
            } else {
                paginationRequestInProgress = true
                viewModel.loadOlderMatches()
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (_binding != null) {
            displayMatches()
        }
    }

    private fun displayMatches() {
        val currentBinding = _binding ?: return

        val scrollView =
            currentBinding.matchesContainer.parent as? ScrollView

        val previousScrollY = scrollView?.scrollY ?: 0

        currentBinding.matchesContainer.removeAllViews()

        val favoriteIds = favoritesManager.getFavorites()

        val matchesToDisplay = if (showFavoritesOnly) {
            allMatches.filter {
                it.homeTeam.id in favoriteIds ||
                        it.awayTeam.id in favoriteIds
            }
        } else {
            allMatches
        }

        val finished = matchesToDisplay
            .filter {
                it.status == "FINISHED" || it.status == "AWARDED"
            }
            .sortedByDescending {
                parseDate(it.utcDate)
            }

        val live = matchesToDisplay
            .filter {
                it.status in listOf(
                    "IN_PLAY",
                    "PAUSED",
                    "SUSPENDED",
                    "EXTRA_TIME",
                    "PENALTY_SHOOTOUT"
                )
            }
            .sortedByDescending {
                parseDate(it.utcDate)
            }

        val upcoming = matchesToDisplay
            .filter {
                it.status !in listOf(
                    "FINISHED",
                    "AWARDED",
                    "IN_PLAY",
                    "PAUSED",
                    "SUSPENDED",
                    "EXTRA_TIME",
                    "PENALTY_SHOOTOUT"
                )
            }
            .sortedBy {
                parseDate(it.utcDate)
            }

        val filterDescription =
            if (showFavoritesOnly) "избранных команд" else "всех команд"

        if (showUpcoming) {
            val visibleUpcoming = upcoming.take(displayedUpcomingCount)

            currentBinding.statusText.text =
                "Предстоящие матчи $filterDescription: показано ${visibleUpcoming.size} из ${upcoming.size}"

            addMatchSection("ПРЕДСТОЯЩИЕ МАТЧИ", visibleUpcoming)

        } else {
            val visibleFinished = finished.take(displayedFinishedCount)

            currentBinding.statusText.text =
                "Результаты $filterDescription: показано ${visibleFinished.size} из ${finished.size} • Играют: ${live.size}"

            addMatchSection("ПОСЛЕДНИЕ МАТЧИ", visibleFinished)
            addMatchSection("СЕЙЧАС ИГРАЮТ", live)
        }

        val hasMoreToShow = if (showUpcoming) {
            displayedUpcomingCount < upcoming.size
        } else {
            displayedFinishedCount < finished.size ||
                    viewModel.uiState.value.hasMore
        }

        if (hasMoreToShow) {
            val moreText = TextView(requireContext()).apply {
                text = "Прокрути вниз, чтобы загрузить следующие матчи"
                textSize = 13f
                setPadding(8, 16, 8, 24)
                gravity = android.view.Gravity.CENTER
            }

            currentBinding.matchesContainer.addView(moreText)
        }

        if (currentBinding.matchesContainer.childCount == 0) {
            val emptyText = TextView(requireContext()).apply {
                text = when {
                    showFavoritesOnly && favoriteIds.isEmpty() ->
                        "У тебя пока нет избранных команд.\nДобавь их во вкладке «Команды»."

                    showFavoritesOnly ->
                        "Матчей избранных команд в этом списке пока нет."

                    showUpcoming ->
                        "Предстоящих матчей пока нет"

                    else ->
                        "Завершённых матчей пока нет"
                }

                textSize = 16f
                setPadding(16, 24, 16, 24)
            }

            currentBinding.matchesContainer.addView(emptyText)
        }

        scrollView?.post {
            scrollView.scrollTo(0, previousScrollY)
        }
    }

    private fun parseDate(date: String): Instant {
        return try {
            Instant.parse(date)
        } catch (e: Exception) {
            Instant.EPOCH
        }
    }

    private fun addMatchSection(
        title: String,
        matches: List<FootballMatch>
    ) {
        if (matches.isEmpty()) return

        val currentBinding = _binding ?: return

        val sectionTitle = TextView(requireContext()).apply {
            text = title
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(8, 24, 8, 12)
        }

        currentBinding.matchesContainer.addView(sectionTitle)

        matches.forEach { match ->

            val itemBinding = ItemMatchBinding.inflate(
                layoutInflater,
                currentBinding.matchesContainer,
                false
            )

            val home = match.homeTeam.shortName
                ?: match.homeTeam.name

            val away = match.awayTeam.shortName
                ?: match.awayTeam.name

            val score = match.score.fullTime

            val scoreText = if (
                score?.home != null && score.away != null
            ) {
                "${score.home} : ${score.away}"
            } else {
                "— : —"
            }

            val dateText = dateFormatter.format(
                parseDate(match.utcDate)
            )

            val statusText = when (match.status) {
                "FINISHED" -> "Завершён"
                "AWARDED" -> "Техническое поражение"
                "IN_PLAY" -> "Идёт матч"
                "PAUSED" -> "Перерыв"
                "SUSPENDED" -> "Приостановлен"
                "EXTRA_TIME" -> "Дополнительное время"
                "PENALTY_SHOOTOUT" -> "Серия пенальти"
                "POSTPONED" -> "Перенесён"
                "CANCELLED" -> "Отменён"
                else -> "Запланирован"
            }

            itemBinding.matchDate.text = dateText
            itemBinding.matchStatus.text = statusText
            itemBinding.homeTeamName.text = home
            itemBinding.awayTeamName.text = away
            itemBinding.matchScore.text = scoreText

            itemBinding.homeCrest.load(match.homeTeam.crest) {
                placeholder(R.drawable.ic_launcher_foreground)
                error(R.drawable.ic_launcher_foreground)
            }

            itemBinding.awayCrest.load(match.awayTeam.crest) {
                placeholder(R.drawable.ic_launcher_foreground)
                error(R.drawable.ic_launcher_foreground)
            }

            currentBinding.matchesContainer.addView(itemBinding.root)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
