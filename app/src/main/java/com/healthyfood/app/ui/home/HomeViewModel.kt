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
import com.healthyfood.app.domain.MealTemplate
import com.healthyfood.app.domain.MealType
import com.healthyfood.app.domain.MealWindows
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
    val canUndo: Boolean = false,
    val templates: List<MealTemplate> = emptyList(),
    val celebrate: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    app: Application,
    private val meals: MealRepository,
    settings: SettingsRepository,
) : AndroidViewModel(app) {
    private val date = MutableStateFlow(LocalDate.now())
    private val celebrate = MutableStateFlow(false)

    private data class Core(
        val meals: List<Meal>,
        val date: LocalDate,
        val goals: UserGoals,
        val pending: List<PendingItem>,
        val windows: MealWindows,
    )

    val state = combine(
        combine(
            date.flatMapLatest { meals.mealsOn(it) },
            date,
            settings.goals,
            meals.pending,
            meals.windows,
        ) { mealList, day, goals, pending, windows ->
            Core(mealList, day, goals, pending, windows)
        },
        meals.canUndo,
        meals.templates,
        celebrate,
    ) { core, canUndo, templates, celeb ->
        HomeUiState(
            date = core.date,
            meals = core.meals,
            nutrition = core.meals.fold(Nutrition()) { acc, meal -> acc + meal.nutrition },
            goals = core.goals,
            pending = core.pending,
            mealType = core.windows.typeAt(LocalTime.now()),
            canUndo = canUndo,
            templates = templates,
            celebrate = celeb,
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

    fun updatePendingGrams(id: String, grams: Double) {
        viewModelScope.launch {
            meals.updatePendingGrams(id, grams)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun deleteIngredient(id: String) {
        viewModelScope.launch {
            meals.deleteIngredient(id)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun updateIngredientGrams(id: String, grams: Double) {
        viewModelScope.launch {
            meals.updateIngredientGrams(id, grams)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun startMeal() {
        viewModelScope.launch {
            val meal = meals.startMeal()
            if (meal.ingredients.isNotEmpty()) celebrate.value = true
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun clearCelebrate() {
        celebrate.value = false
    }

    fun undo() {
        viewModelScope.launch {
            meals.undoLastMeal()
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun saveTemplate(name: String) {
        viewModelScope.launch { meals.saveTemplateFromPending(name) }
    }

    fun saveMealAsTemplate(meal: Meal, name: String) {
        viewModelScope.launch { meals.saveTemplateFromMeal(meal, name) }
    }

    fun applyTemplate(id: String) {
        viewModelScope.launch {
            meals.applyTemplate(id)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch { meals.deleteTemplate(id) }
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
