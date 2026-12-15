package com.example.footballzone.fragments

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.footballzone.R
import com.example.footballzone.databinding.FragmentStandingsBinding
import com.example.footballzone.repository.FootballRepository
import kotlinx.coroutines.launch

class StandingsFragment : Fragment() {

    private var _binding: FragmentStandingsBinding? = null
    private val binding get() = _binding!!

    private val repository = FootballRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStandingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadStandings()
    }

    private fun loadStandings() {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.standingsProgress.visibility = View.VISIBLE
            binding.standingsStatus.text = "Загружаем таблицу..."
            binding.standingsContainer.removeAllViews()

            try {
                val standings = repository.getStandings()

                binding.standingsProgress.visibility = View.GONE

                if (standings.isEmpty()) {
                    binding.standingsStatus.text =
                        "Турнирная таблица пока недоступна"
                    return@launch
                }

                binding.standingsStatus.text =
                    "Зоны: 1–4 ЛЧ • 5 ЛЕ • 18–20 вылет"

                standings.forEach { team ->
                    addStandingRow(
                        position = team.position,
                        crest = team.team.crest,
                        name = team.team.shortName ?: team.team.name,
                        played = team.playedGames,
                        won = team.won,
                        draw = team.draw,
                        lost = team.lost,
                        goals = "${team.goalsFor}:${team.goalsAgainst}",
                        points = team.points
                    )
                }

            } catch (e: Exception) {
                binding.standingsProgress.visibility = View.GONE
                binding.standingsStatus.text =
                    "Ошибка загрузки: ${e.message ?: "Неизвестная ошибка"}"
            }
        }
    }

    private fun addStandingRow(
        position: Int,
        crest: String?,
        name: String,
        played: Int,
        won: Int,
        draw: Int,
        lost: Int,
        goals: String,
        points: Int
    ) {
        val backgroundColor = when (position) {
            in 1..4 -> Color.rgb(220, 245, 226)
            5 -> Color.rgb(220, 235, 250)
            in 18..20 -> Color.rgb(250, 225, 225)
            else -> Color.TRANSPARENT
        }

        val textColor = Color.rgb(35, 40, 45)

        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(58)
            setPadding(dp(2), dp(6), dp(2), dp(6))
            setBackgroundColor(backgroundColor)
        }

        row.addView(createCell(position.toString(), 36, textColor))

        val clubLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(156), dp(48))
            setPadding(dp(6), 0, 0, 0)
        }

        val crestView = ImageView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Эмблема $name"
            load(crest) {
                placeholder(R.drawable.ic_launcher_foreground)
                error(R.drawable.ic_launcher_foreground)
            }
        }

        val nameView = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                dp(124),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            text = name
            textSize = 12f
            setTextColor(textColor)
            maxLines = 2
            setPadding(dp(6), 0, 0, 0)
        }

        clubLayout.addView(crestView)
        clubLayout.addView(nameView)
        row.addView(clubLayout)

        row.addView(createCell(played.toString(), 34, textColor))
        row.addView(createCell(won.toString(), 34, textColor))
        row.addView(createCell(draw.toString(), 34, textColor))
        row.addView(createCell(lost.toString(), 34, textColor))
        row.addView(createCell(goals, 54, textColor))
        row.addView(createCell(points.toString(), 42, textColor, true))

        binding.standingsContainer.addView(row)

        val divider = View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
            )
            setBackgroundColor(0x33888888)
        }

        binding.standingsContainer.addView(divider)
    }

    private fun createCell(
        value: String,
        width: Int,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                dp(width),
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            gravity = Gravity.CENTER
            text = value
            textSize = 12f
            setTextColor(color)

            if (bold) {
                setTypeface(null, Typeface.BOLD)
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
