package com.healthyfood.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.prefs.SettingsRepository
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.Meal
import com.healthyfood.app.domain.MealType
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.PendingItem
import com.healthyfood.app.domain.UserGoals
import com.healthyfood.app.widget.WidgetRefresher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class HomeUiState(
    val date: LocalDate = LocalDate.now(),
    val meals: List<Meal> = emptyList(),
    val nutrition: Nutrition = Nutrition(),
    val goals: UserGoals = UserGoals(),
    val pending: List<PendingItem> = emptyList(),
    val mealType: MealType = MealType.SNACK,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    app: Application,
    private val meals: MealRepository,
    settings: SettingsRepository,
) : AndroidViewModel(app) {
    private val date = MutableStateFlow(LocalDate.now())

    val state = combine(
        date.flatMapLatest { meals.mealsOn(it) },
        date,
        settings.goals,
        meals.pending,
        meals.windows,
    ) { mealList, day, goals, pending, windows ->
        HomeUiState(
            date = day,
            meals = mealList,
            nutrition = mealList.fold(Nutrition()) { acc, meal -> acc + meal.nutrition },
            goals = goals,
            pending = pending,
            mealType = windows.typeAt(LocalTime.now()),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun prevDay() {
        date.value = date.value.minusDays(1)
    }

    fun nextDay() {
        date.value = date.value.plusDays(1)
    }

    fun delete(id: String) {
        viewModelScope.launch {
            meals.deleteMeal(id)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun deletePending(id: String) {
        viewModelScope.launch {
            meals.deletePending(id)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun startMeal() {
        viewModelScope.launch {
            meals.startMeal()
            WidgetRefresher.refresh(getApplication())
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HealthyFoodApp
                HomeViewModel(app, app.container.meals, app.container.settings)
            }
        }
    }
}
