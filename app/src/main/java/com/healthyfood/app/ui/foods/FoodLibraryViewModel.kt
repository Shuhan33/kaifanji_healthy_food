package com.healthyfood.app.ui.foods

import android.app.Application
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.NutritionLabelParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class FoodsUiState(
    val query: String = "",
    val custom: List<FoodItem> = emptyList(),
    val catalog: List<FoodItem> = emptyList(),
)

data class PackagedDraft(
    val name: String = "",
    val energy: String = "",
    val protein: String = "",
    val fat: String = "",
    val carb: String = "",
    val sugar: String = "",
    val fiber: String = "",
    val sodium: String = "",
    val energyKj: Boolean = false,
    val message: String = "",
)

class FoodLibraryViewModel(
    app: Application,
    private val meals: MealRepository,
) : AndroidViewModel(app) {
    private val query = MutableStateFlow("")
    private val _draft = MutableStateFlow<PackagedDraft?>(null)
    val draft = _draft.asStateFlow()

    val state = combine(query, meals.customFoods, meals.foods) { q, custom, all ->
        val needle = q.trim()
        FoodsUiState(
            query = q,
            custom = custom.filter { needle.isEmpty() || it.name.contains(needle) },
            catalog = all.filter {
                !it.isCustom && (
                    needle.isEmpty() ||
                        it.name.contains(needle) ||
                        it.aliases.any { a -> a.contains(needle) }
                    )
            }.take(60),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoodsUiState())

    fun onQuery(value: String) {
        query.value = value
    }

    fun openAddDialog() {
        _draft.value = PackagedDraft()
    }

    fun closeDraft() {
        _draft.value = null
    }

    fun updateDraft(block: PackagedDraft.() -> PackagedDraft) {
        _draft.value = _draft.value?.block()
    }

    fun delete(id: String) {
        viewModelScope.launch { meals.deleteCustomFood(id) }
    }

    fun saveDraft(onDone: () -> Unit) {
        val d = _draft.value ?: return
        var kcal = d.energy.toDoubleOrNull() ?: return
        if (d.energyKj) kcal /= 4.184
        val n = Nutrition(
            energyKcal = kcal,
            proteinG = d.protein.toDoubleOrNull() ?: 0.0,
            fatG = d.fat.toDoubleOrNull() ?: 0.0,
            carbG = d.carb.toDoubleOrNull() ?: 0.0,
            sugarG = d.sugar.toDoubleOrNull() ?: 0.0,
            fiberG = d.fiber.toDoubleOrNull() ?: 0.0,
            sodiumMg = d.sodium.toDoubleOrNull() ?: 0.0,
        )
        viewModelScope.launch {
            meals.saveCustomFood(
                FoodItem(
                    id = "pack_${System.currentTimeMillis()}",
                    name = d.name.trim().ifEmpty { "包装食品" },
                    aliases = emptyList(),
                    category = "包装食品",
                    per100g = n,
                    isCustom = true,
                ),
            )
            _draft.value = null
            onDone()
        }
    }

    fun scanLabel(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val context = getApplication<Application>()
                val bitmap = if (Build.VERSION.SDK_INT >= 28) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val image = InputImage.fromBitmap(bitmap, 0)
                val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
                val result = recognizer.process(image).await()
                val parsed = NutritionLabelParser.parse(result.text)
                val per100 = parsed.toPer100g()
                _draft.value = PackagedDraft(
                    name = _draft.value?.name.orEmpty(),
                    energy = per100.energyKcal.takeIf { it > 0 }?.let { "%.1f".format(it) }.orEmpty(),
                    protein = per100.proteinG.takeIf { it > 0 }?.let { "%.1f".format(it) }.orEmpty(),
                    fat = per100.fatG.takeIf { it > 0 }?.let { "%.1f".format(it) }.orEmpty(),
                    carb = per100.carbG.takeIf { it > 0 }?.let { "%.1f".format(it) }.orEmpty(),
                    sugar = per100.sugarG.takeIf { it > 0 }?.let { "%.1f".format(it) }.orEmpty(),
                    fiber = per100.fiberG.takeIf { it > 0 }?.let { "%.1f".format(it) }.orEmpty(),
                    sodium = per100.sodiumMg.takeIf { it > 0 }?.let { "%.0f".format(it) }.orEmpty(),
                    message = if (per100.energyKcal > 0) "已从照片识别并折算为每100克，请核对后保存。"
                    else "未识别到能量数字，请手动填写。",
                )
            }.onFailure {
                _draft.value = (_draft.value ?: PackagedDraft()).copy(message = "识别失败，请换张更清晰的营养表照片。")
            }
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
