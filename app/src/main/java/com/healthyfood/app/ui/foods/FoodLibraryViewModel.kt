package com.healthyfood.app.ui.foods

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.Nutrition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FoodsUiState(
    val query: String = "",
    val custom: List<FoodItem> = emptyList(),
    val catalog: List<FoodItem> = emptyList(),
)

class FoodLibraryViewModel(
    app: Application,
    private val meals: MealRepository,
) : AndroidViewModel(app) {
    private val query = MutableStateFlow("")

    val state = combine(query, meals.customFoods, meals.foods) { q, custom, all ->
        val needle = q.trim()
        FoodsUiState(
            query = q,
            custom = custom.filter { needle.isEmpty() || it.name.contains(needle) },
            catalog = all.filter { !it.isCustom && (needle.isEmpty() || it.name.contains(needle) || it.aliases.any { a -> a.contains(needle) }) }.take(40),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoodsUiState())

    fun onQuery(value: String) {
        query.value = value
    }

    fun delete(id: String) {
        viewModelScope.launch { meals.deleteCustomFood(id) }
    }

    fun savePackaged(
        name: String,
        per100g: Nutrition,
        servingGrams: Double?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            meals.saveCustomFood(
                FoodItem(
                    id = "pack_${System.currentTimeMillis()}",
                    name = name,
                    aliases = emptyList(),
                    category = "包装食品",
                    per100g = per100g,
                    pieceGrams = servingGrams,
                    bowlGrams = servingGrams,
                    isCustom = true,
                ),
            )
            onDone()
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HealthyFoodApp
                FoodLibraryViewModel(app, app.container.meals)
            }
        }
    }
}
