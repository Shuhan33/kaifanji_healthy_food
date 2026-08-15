package com.healthyfood.app.ui.restaurant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.MealSource
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.RestaurantPreset
import com.healthyfood.app.domain.RestaurantPresets
import com.healthyfood.app.widget.WidgetRefresher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RestaurantForm(
    val name: String = "",
    val energy: String = "",
    val protein: String = "",
    val fat: String = "",
    val carb: String = "",
    val selectedPresetId: String? = null,
)

class RestaurantViewModel(
    app: Application,
    private val meals: MealRepository,
) : AndroidViewModel(app) {
    private val _form = MutableStateFlow(RestaurantForm())
    val form = _form.asStateFlow()
    val presets = RestaurantPresets.all

    fun update(block: RestaurantForm.() -> RestaurantForm) {
        _form.value = _form.value.block()
    }

    fun selectPreset(preset: RestaurantPreset) {
        _form.value = RestaurantForm(
            name = preset.title,
            energy = preset.nutrition.energyKcal.toInt().toString(),
            protein = preset.nutrition.proteinG.toInt().toString(),
            fat = preset.nutrition.fatG.toInt().toString(),
            carb = preset.nutrition.carbG.toInt().toString(),
            selectedPresetId = preset.id,
        )
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val f = _form.value
            val energy = f.energy.toDoubleOrNull() ?: return@launch
            meals.startMeal(
                source = MealSource.RESTAURANT,
                note = f.name.trim().ifEmpty { "餐馆" },
                extraNutrition = Nutrition(
                    energyKcal = energy,
                    proteinG = f.protein.toDoubleOrNull() ?: 0.0,
                    fatG = f.fat.toDoubleOrNull() ?: 0.0,
                    carbG = f.carb.toDoubleOrNull() ?: 0.0,
                ),
                extraName = f.name.trim().ifEmpty { "餐馆估算" },
            )
            WidgetRefresher.refresh(getApplication())
            onDone()
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HealthyFoodApp
                RestaurantViewModel(app, app.container.meals)
            }
        }
    }
}
