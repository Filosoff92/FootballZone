package com.example.footballzone.fragments

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import coil.load
import com.example.footballzone.databinding.FragmentTeamsBinding
import com.example.footballzone.databinding.ItemTeamBinding
import com.example.footballzone.favorites.FavoritesManager
import com.example.footballzone.repository.FootballRepository
import kotlinx.coroutines.launch

class TeamsFragment : Fragment() {

    private var _binding: FragmentTeamsBinding? = null
    private val binding get() = _binding!!

    private val repository = FootballRepository()
    private lateinit var favoritesManager: FavoritesManager

    private var expandedTeamId: Int? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTeamsBinding.inflate(inflater, container, false)
        favoritesManager = FavoritesManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadTeams()
    }

    private fun animateFavorite(view: View) {
        val scaleX = ObjectAnimator.ofFloat(
            view,
            View.SCALE_X,
            1f,
            1.4f,
            1f
        )

        val scaleY = ObjectAnimator.ofFloat(
            view,
            View.SCALE_Y,
            1f,
            1.4f,
            1f
        )

        AnimatorSet().apply {
            playTogether(scaleX, scaleY)
            duration = 350
            interpolator = OvershootInterpolator()
            start()
        }
    }

    private fun loadTeams() {
        binding.teamsProgress.visibility = View.VISIBLE
        binding.teamsStatus.visibility = View.VISIBLE
        binding.teamsStatus.text = "Загружаем клубы..."
        binding.teamsContainer.removeAllViews()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val teams = repository.getTeams()
                val standings = repository.getStandings()

                binding.teamsProgress.visibility = View.GONE

                if (teams.isEmpty()) {
                    binding.teamsStatus.text = "Список команд пуст"
                    return@launch
                }

                binding.teamsStatus.text = "Всего клубов: ${teams.size}"

                val standingsMap = standings.associateBy { it.team.id }

                teams.sortedBy { it.name }.forEach { team ->

                    val itemBinding = ItemTeamBinding.inflate(
                        layoutInflater,
                        binding.teamsContainer,
                        false
                    )

                    itemBinding.teamName.text = team.name
                    itemBinding.teamShortName.text =
                        team.shortName ?: team.name

                    itemBinding.teamCrest.load(team.crest)

                    val teamStanding = standingsMap[team.id]

                    itemBinding.teamPosition.text =
                        "Место: ${teamStanding?.position ?: "—"}"

                    itemBinding.teamPoints.text =
                        "Очки: ${teamStanding?.points ?: "—"}"

                    itemBinding.teamRecord.text =
                        if (teamStanding != null) {
                            "Матчи: ${teamStanding.playedGames} | " +
                                    "В: ${teamStanding.won} | " +
                                    "Н: ${teamStanding.draw} | " +
                                    "П: ${teamStanding.lost}"
                        } else {
                            "Статистика недоступна"
                        }

                    itemBinding.teamGoals.text =
                        "Разница голов: ${teamStanding?.goalDifference ?: "—"}"

                    fun updateFavoriteIcon() {
                        val isFavorite =
                            favoritesManager.isFavorite(team.id)

                        itemBinding.teamFavorite.text =
                            if (isFavorite) "★" else "☆"

                        itemBinding.teamFavorite.contentDescription =
                            if (isFavorite) {
                                "Убрать из избранного"
                            } else {
                                "Добавить в избранное"
                            }
                    }

                    updateFavoriteIcon()

                    itemBinding.teamFavorite.setOnClickListener {
                        favoritesManager.toggleFavorite(team.id)
                        updateFavoriteIcon()
                        animateFavorite(itemBinding.teamFavorite)
                    }

                    val details = itemBinding.teamDetails
                    details.isVisible = expandedTeamId == team.id

                    itemBinding.teamCard.setOnClickListener {
                        val newExpandedId =
                            if (expandedTeamId == team.id) null else team.id

                        val transition = AutoTransition().apply {
                            duration = 300
                        }

                        TransitionManager.beginDelayedTransition(
                            binding.teamsContainer,
                            transition
                        )

                        expandedTeamId = newExpandedId
                        details.isVisible = expandedTeamId == team.id
                    }

                    binding.teamsContainer.addView(itemBinding.root)
                }

            } catch (e: Exception) {
                binding.teamsProgress.visibility = View.GONE
                binding.teamsStatus.text =
                    "Не удалось загрузить команды.\n${e.message}"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}