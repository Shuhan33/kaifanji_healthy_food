package com.healthyfood.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FoodEntity::class,
        MealEntity::class,
        IngredientEntity::class,
        PendingIngredientEntity::class,
        FoodUsageEntity::class,
        MealTemplateEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun mealDao(): MealDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE meals ADD COLUMN source TEXT NOT NULL DEFAULT 'HOME'")
                db.execSQL("ALTER TABLE meals ADD COLUMN note TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_ingredients (
                        id TEXT NOT NULL PRIMARY KEY,
                        rawInput TEXT NOT NULL,
                        foodId TEXT,
                        foodName TEXT NOT NULL,
                        grams REAL NOT NULL,
                        unit TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        energyKcal REAL NOT NULL,
                        proteinG REAL NOT NULL,
                        fatG REAL NOT NULL,
                        carbG REAL NOT NULL,
                        fiberG REAL NOT NULL,
                        sugarG REAL NOT NULL,
                        sodiumMg REAL NOT NULL,
                        calciumMg REAL NOT NULL,
                        ironMg REAL NOT NULL,
                        vitaminCMg REAL NOT NULL,
                        unmatched INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS food_usage (
                        foodId TEXT NOT NULL PRIMARY KEY,
                        useCount INTEGER NOT NULL,
                        lastUsedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS meal_templates (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        itemsJson TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
