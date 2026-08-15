package com.healthyfood.app.ui.add

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.CookingMethod
import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.MealTemplate
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.PendingItem
import com.healthyfood.app.domain.ResolvedIngredient
import com.healthyfood.app.widget.WidgetRefresher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AddUiState(
    val tab: Int = 0,
    val input: String = "",
    val frequent: List<FoodItem> = emptyList(),
    val foods: List<FoodItem> = emptyList(),
    val preview: List<ResolvedIngredient> = emptyList(),
    val pending: List<PendingItem> = emptyList(),
    val total: Nutrition = Nutrition(),
    val cooking: CookingMethod = CookingMethod.STEAM,
    val templates: List<MealTemplate> = emptyList(),
)

class AddIngredientViewModel(
    app: Application,
    private val meals: MealRepository,
) : AndroidViewModel(app) {
    private val tab = MutableStateFlow(0)
    private val input = MutableStateFlow("")
    private val overrides = MutableStateFlow<Map<String, FoodItem>>(emptyMap())
    private val cooking = MutableStateFlow(CookingMethod.STEAM)

    val state = combine(
        combine(tab, input, meals.frequentFoods, meals.foods, overrides) { tabIndex, text, frequent, foods, forced ->
            Triple(tabIndex, text, Triple(frequent, foods, forced))
        },
        combine(meals.pending, cooking, meals.templates) { pending, cook, templates ->
            Triple(pending, cook, templates)
        },
    ) { packed, extras ->
        val tabIndex = packed.first
        val text = packed.second
        val frequent = packed.third.first
        val foods = packed.third.second
        val forced = packed.third.third
        val pending = extras.first
        val cook = extras.second
        val templates = extras.third
        val preview = meals.preview(text, foods).map { item ->
            val food = forced[item.parsed.raw]
            val base = if (food == null) item
            else {
                val grams = com.healthyfood.app.nutrition.UnitConverter.toGrams(item.parsed, food)
                item.copy(food = food, grams = grams, nutrition = food.per100g.scaledByGrams(grams))
            }
            base.copy(nutrition = cook.apply(base.nutrition))
        }
        AddUiState(
            tab = tabIndex,
            input = text,
            frequent = frequent,
            foods = foods,
            preview = preview,
            pending = pending,
            total = preview.fold(Nutrition()) { acc, item -> acc + item.nutrition },
            cooking = cook,
            templates = templates,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddUiState())

    fun setTab(value: Int) {
        tab.value = value
    }

    fun onInput(value: String) {
        input.value = value
    }

    fun setCooking(method: CookingMethod) {
        cooking.value = method
    }

    fun overrideFood(raw: String, food: FoodItem) {
        overrides.value = overrides.value + (raw to food)
    }

    fun addCustomFood(food: FoodItem) {
        viewModelScope.launch { meals.saveCustomFood(food) }
    }

    fun addFrequent(food: FoodItem, quantity: Double, unit: String) {
        viewModelScope.launch {
            meals.addPendingFood(food, quantity, unit, cooking.value)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun applyTemplate(id: String) {
        viewModelScope.launch {
            meals.applyTemplate(id)
            WidgetRefresher.refresh(getApplication())
        }
    }

    fun saveText(onDone: () -> Unit) {
        viewModelScope.launch {
            meals.addPendingFromText(input.value, overrides.value, cooking.value)
            WidgetRefresher.refresh(getApplication())
            onDone()
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HealthyFoodApp
                AddIngredientViewModel(app, app.container.meals)
            }
        }
    }
}
