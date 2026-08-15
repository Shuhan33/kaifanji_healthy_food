package com.healthyfood.app.ui.reports

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.prefs.SettingsRepository
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.UserGoals
import com.healthyfood.app.ui.insights.DayStatus
import com.healthyfood.app.ui.insights.NutritionInsights
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

enum class ReportPeriod(val label: String, val days: Long) {
    TODAY("今日", 1),
    WEEK("近7天", 7),
    MONTH("近30天", 30),
}

data class ReportsUiState(
    val period: ReportPeriod = ReportPeriod.WEEK,
    val total: Nutrition = Nutrition(),
    val dailyAverage: Double = 0.0,
    val loggedDays: Int = 0,
    val dailyEnergy: List<Pair<LocalDate, Double>> = emptyList(),
    val dailyNutrition: Map<LocalDate, Nutrition> = emptyMap(),
    val dayStatuses: List<Pair<LocalDate, DayStatus>> = emptyList(),
    val insights: List<String> = emptyList(),
    val goals: UserGoals = UserGoals(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    app: Application,
    private val meals: MealRepository,
    settings: SettingsRepository,
) : AndroidViewModel(app) {
    private val period = MutableStateFlow(ReportPeriod.WEEK)

    val state = period.flatMapLatest { current ->
        val end = LocalDate.now()
        val start = end.minusDays(current.days - 1)
        combine(meals.mealsIn(start, end), settings.goals) { list, goals ->
            val byDay = (0 until current.days).associate { offset ->
                val day = start.plusDays(offset)
                day to list.filter { it.date == day }.fold(Nutrition()) { acc, meal -> acc + meal.nutrition }
            }
            val total = byDay.values.fold(Nutrition()) { acc, n -> acc + n }
            val logged = byDay.values.count { it.energyKcal > 0 }
            ReportsUiState(
                period = current,
                total = total,
                dailyAverage = if (logged == 0) 0.0 else total.energyKcal / logged,
                loggedDays = logged,
                dailyEnergy = byDay.entries.map { it.key to it.value.energyKcal },
                dailyNutrition = byDay,
                dayStatuses = byDay.entries.map { (d, n) ->
                    d to NutritionInsights.dayStatus(n.energyKcal, goals.energyKcal)
                },
                insights = NutritionInsights.summarize(total, logged.coerceAtLeast(1), goals),
                goals = goals,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun setPeriod(value: ReportPeriod) {
        period.value = value
    }

    fun exportCsv() {
        viewModelScope.launch {
            val current = period.value
            val end = LocalDate.now()
            val start = end.minusDays(current.days - 1)
            val csv = meals.exportCsv(start, end)
            val file = File(getApplication<Application>().cacheDir, "kaifanji_${current.name.lowercase()}.csv")
            file.writeText(csv)
            val uri = FileProvider.getUriForFile(
                getApplication(),
                "${getApplication<Application>().packageName}.files",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "导出 CSV").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(chooser)
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HealthyFoodApp
                ReportsViewModel(app, app.container.meals, app.container.settings)
            }
        }
    }
}
