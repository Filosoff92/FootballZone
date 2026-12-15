package com.example.footballzone.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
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

    private fun loadTeams() {
        binding.teamsProgress.visibility = View.VISIBLE
        binding.teamsStatus.visibility = View.VISIBLE
        binding.teamsStatus.text = "Загружаем клубы..."
        binding.teamsContainer.removeAllViews()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val teams = repository.getTeams()

                binding.teamsProgress.visibility = View.GONE

                if (teams.isEmpty()) {
                    binding.teamsStatus.text = "Список команд пуст"
                    return@launch
                }

                binding.teamsStatus.text = "Всего клубов: ${teams.size}"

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

                    fun updateFavoriteIcon() {
                        val isFavorite = favoritesManager.isFavorite(team.id)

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
