package com.healthyfood.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.healthyfood.app.domain.MealWindows
import com.healthyfood.app.domain.UserGoals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore("settings")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore

    val windows: Flow<MealWindows> = store.data.map { it.toWindows() }
    val goals: Flow<UserGoals> = store.data.map { it.toGoals() }
    val lastUndoMealId: Flow<String?> = store.data.map { it[LAST_UNDO] }

    suspend fun currentWindows(): MealWindows = windows.first()

    suspend fun setLastUndoMealId(id: String?) {
        store.edit {
            if (id == null) it.remove(LAST_UNDO) else it[LAST_UNDO] = id
        }
    }

    suspend fun updateWindows(windows: MealWindows) {
        store.edit {
            it[B_START] = windows.breakfastStart
            it[B_END] = windows.breakfastEnd
            it[L_START] = windows.lunchStart
            it[L_END] = windows.lunchEnd
            it[D_START] = windows.dinnerStart
            it[D_END] = windows.dinnerEnd
        }
    }

    suspend fun updateGoals(goals: UserGoals) {
        store.edit {
            it[GOAL_KCAL] = goals.energyKcal
            it[GOAL_P] = goals.proteinG
            it[GOAL_F] = goals.fatG
            it[GOAL_C] = goals.carbG
        }
    }

    private fun Preferences.toWindows() = MealWindows(
        breakfastStart = this[B_START] ?: 5 * 60,
        breakfastEnd = this[B_END] ?: 10 * 60,
        lunchStart = this[L_START] ?: 10 * 60,
        lunchEnd = this[L_END] ?: 14 * 60 + 30,
        dinnerStart = this[D_START] ?: 16 * 60 + 30,
        dinnerEnd = this[D_END] ?: 21 * 60,
    )

    private fun Preferences.toGoals() = UserGoals(
        energyKcal = this[GOAL_KCAL] ?: 2000,
        proteinG = this[GOAL_P] ?: 75,
        fatG = this[GOAL_F] ?: 60,
        carbG = this[GOAL_C] ?: 250,
    )

    private companion object {
        val B_START = intPreferencesKey("b_start")
        val B_END = intPreferencesKey("b_end")
        val L_START = intPreferencesKey("l_start")
        val L_END = intPreferencesKey("l_end")
        val D_START = intPreferencesKey("d_start")
        val D_END = intPreferencesKey("d_end")
        val GOAL_KCAL = intPreferencesKey("goal_kcal")
        val GOAL_P = intPreferencesKey("goal_p")
        val GOAL_F = intPreferencesKey("goal_f")
        val GOAL_C = intPreferencesKey("goal_c")
        val LAST_UNDO = stringPreferencesKey("last_undo_meal")
    }
}
