package com.healthyfood.app.ui.settings

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.data.StorageHygiene
import com.healthyfood.app.data.prefs.SettingsRepository
import com.healthyfood.app.data.repo.MealRepository
import com.healthyfood.app.domain.MealWindows
import com.healthyfood.app.domain.UserGoals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class SettingsUiState(
    val energy: Int = 2000,
    val protein: Int = 75,
    val fat: Int = 60,
    val carb: Int = 250,
    val breakfastStart: Int = 5 * 60,
    val breakfastEnd: Int = 10 * 60,
    val lunchStart: Int = 10 * 60,
    val lunchEnd: Int = 14 * 60 + 30,
    val dinnerStart: Int = 16 * 60 + 30,
    val dinnerEnd: Int = 21 * 60,
    val cacheMessage: String = "",
)

class SettingsViewModel(
    app: Application,
    private val settings: SettingsRepository,
    private val meals: MealRepository,
) : AndroidViewModel(app) {
    private val draft = MutableStateFlow<SettingsUiState?>(null)

    val state = combine(settings.goals, settings.windows, draft) { goals, windows, local ->
        val base = local ?: SettingsUiState(
            energy = goals.energyKcal,
            protein = goals.proteinG,
            fat = goals.fatG,
            carb = goals.carbG,
            breakfastStart = windows.breakfastStart,
            breakfastEnd = windows.breakfastEnd,
            lunchStart = windows.lunchStart,
            lunchEnd = windows.lunchEnd,
            dinnerStart = windows.dinnerStart,
            dinnerEnd = windows.dinnerEnd,
        )
        base.copy(cacheMessage = local?.cacheMessage.orEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun updateGoalEnergy(value: Int) = patch { copy(energy = value) }
    fun updateGoalProtein(value: Int) = patch { copy(protein = value) }
    fun updateGoalFat(value: Int) = patch { copy(fat = value) }
    fun updateGoalCarb(value: Int) = patch { copy(carb = value) }
    fun updateWindow(block: MealWindows.() -> MealWindows) {
        val current = state.value
        val next = MealWindows(
            current.breakfastStart, current.breakfastEnd,
            current.lunchStart, current.lunchEnd,
            current.dinnerStart, current.dinnerEnd,
        ).block()
        draft.value = current.copy(
            breakfastStart = next.breakfastStart,
            breakfastEnd = next.breakfastEnd,
            lunchStart = next.lunchStart,
            lunchEnd = next.lunchEnd,
            dinnerStart = next.dinnerStart,
            dinnerEnd = next.dinnerEnd,
        )
    }

    fun save() {
        viewModelScope.launch {
            val current = state.value
            settings.updateGoals(UserGoals(current.energy, current.protein, current.fat, current.carb))
            settings.updateWindows(
                MealWindows(
                    current.breakfastStart, current.breakfastEnd,
                    current.lunchStart, current.lunchEnd,
                    current.dinnerStart, current.dinnerEnd,
                ),
            )
            draft.value = state.value.copy(cacheMessage = "设置已保存")
        }
    }

    fun clearCache() {
        StorageHygiene.trimScratch(getApplication())
        draft.value = state.value.copy(cacheMessage = "已清理临时文件，饮食记录未删除")
    }

    fun exportBackup() {
        viewModelScope.launch {
            val json = meals.exportBackupJson()
            val file = File(getApplication<Application>().cacheDir, "kaifanji_backup.json")
            file.writeText(json)
            val uri = FileProvider.getUriForFile(
                getApplication(),
                "${getApplication<Application>().packageName}.files",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            getApplication<Application>().startActivity(
                Intent.createChooser(intent, "导出本地备份").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            draft.value = state.value.copy(cacheMessage = "已生成本地 JSON 备份，可通过系统分享保存")
        }
    }

    private fun patch(block: SettingsUiState.() -> SettingsUiState) {
        draft.value = state.value.block()
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HealthyFoodApp
                SettingsViewModel(app, app.container.settings, app.container.meals)
            }
        }
    }
}
