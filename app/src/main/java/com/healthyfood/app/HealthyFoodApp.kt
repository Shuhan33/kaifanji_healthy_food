package com.healthyfood.app

import android.app.Application
import androidx.room.Room
import com.healthyfood.app.data.StorageHygiene
import com.healthyfood.app.data.db.AppDatabase
import com.healthyfood.app.data.nutrition.FoodCatalog
import com.healthyfood.app.data.prefs.SettingsRepository
import com.healthyfood.app.data.repo.MealRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HealthyFoodApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        StorageHygiene.trimScratch(this)
        container = AppContainer(this)
        container.seed()
    }
}

class AppContainer(app: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = Room.databaseBuilder(
        app,
        AppDatabase::class.java,
        "healthy_food.db",
    ).addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3).build()

    val settings = SettingsRepository(app)
    private val catalog = FoodCatalog(app, database.foodDao())
    val meals = MealRepository(database.mealDao(), database.foodDao(), settings)

    fun seed() {
        scope.launch { catalog.ensureSeeded() }
    }
}
