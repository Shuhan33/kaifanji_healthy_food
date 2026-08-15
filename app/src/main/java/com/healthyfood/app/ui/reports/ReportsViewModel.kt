package com.healthyfood.app.ui.reports

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.Nutrition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    app: Application,
    meals: MealRepository,
) : AndroidViewModel(app) {
    private val period = MutableStateFlow(ReportPeriod.WEEK)

    val state = period.flatMapLatest { current ->
        val end = LocalDate.now()
        val start = end.minusDays(current.days - 1)
        meals.mealsIn(start, end).map { list ->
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
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun setPeriod(value: ReportPeriod) {
        period.value = value
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HealthyFoodApp
                ReportsViewModel(app, app.container.meals)
            }
        }
    }
}
