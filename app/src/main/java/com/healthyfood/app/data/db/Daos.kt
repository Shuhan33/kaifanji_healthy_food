package com.healthyfood.app.data.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class MealWithIngredients(
    @Embedded val meal: MealEntity,
    @Relation(parentColumn = "id", entityColumn = "mealId")
    val ingredients: List<IngredientEntity>,
)

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods ORDER BY name")
    fun observeAll(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods ORDER BY name")
    suspend fun getAll(): List<FoodEntity>

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(foods: List<FoodEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(food: FoodEntity)

    @Query("SELECT * FROM foods WHERE isCustom = 1 ORDER BY name")
    fun observeCustom(): Flow<List<FoodEntity>>

    @Query("DELETE FROM foods WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: String)
}

@Dao
interface MealDao {
    @Transaction
    @Query("SELECT * FROM meals WHERE dateEpochDay = :day ORDER BY createdAtEpochMs")
    fun observeByDay(day: Long): Flow<List<MealWithIngredients>>

    @Transaction
    @Query("SELECT * FROM meals WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay, createdAtEpochMs")
    fun observeRange(startDay: Long, endDay: Long): Flow<List<MealWithIngredients>>

    @Transaction
    @Query("SELECT * FROM meals WHERE dateEpochDay = :day ORDER BY createdAtEpochMs")
    suspend fun getByDay(day: Long): List<MealWithIngredients>

    @Query("SELECT * FROM meals WHERE dateEpochDay = :day AND mealType = :type ORDER BY createdAtEpochMs DESC LIMIT 1")
    suspend fun findLatestOfType(day: Long, type: String): MealEntity?

    @Query("SELECT * FROM meals WHERE id = :id")
    suspend fun getById(id: String): MealEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meal: MealEntity)

    @Update
    suspend fun update(meal: MealEntity)

    @Query("DELETE FROM meals WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM ingredients WHERE mealId = :mealId")
    suspend fun ingredientsOf(mealId: String): List<IngredientEntity>

    @Query("SELECT * FROM ingredients WHERE mealId IN (:mealIds)")
    fun observeIngredients(mealIds: List<String>): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients WHERE mealId IN (:mealIds)")
    suspend fun ingredientsOfMeals(mealIds: List<String>): List<IngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredients(items: List<IngredientEntity>)

    @Query("DELETE FROM ingredients WHERE id = :id")
    suspend fun deleteIngredient(id: String)

    @Query("SELECT * FROM meals ORDER BY createdAtEpochMs DESC LIMIT 1")
    suspend fun findLatestMeal(): MealEntity?

    @Query("DELETE FROM pending_ingredients")
    suspend fun clearPending()

    @Query("SELECT * FROM pending_ingredients ORDER BY createdAtEpochMs")
    fun observePending(): Flow<List<PendingIngredientEntity>>

    @Query("SELECT * FROM pending_ingredients ORDER BY createdAtEpochMs")
    suspend fun getPending(): List<PendingIngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPending(item: PendingIngredientEntity)

    @Query("DELETE FROM pending_ingredients WHERE id = :id")
    suspend fun deletePending(id: String)

    @Query("SELECT * FROM food_usage WHERE foodId = :foodId")
    suspend fun usageOf(foodId: String): FoodUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsage(usage: FoodUsageEntity)

    @Query("SELECT * FROM food_usage ORDER BY useCount DESC, lastUsedAt DESC LIMIT :limit")
    suspend fun topUsage(limit: Int): List<FoodUsageEntity>

    @Query("SELECT * FROM food_usage ORDER BY useCount DESC, lastUsedAt DESC LIMIT 24")
    fun observeTopUsage(): Flow<List<FoodUsageEntity>>

    @Query("SELECT * FROM ingredients WHERE id = :id")
    suspend fun ingredientById(id: String): IngredientEntity?

    @Query("SELECT * FROM meal_templates ORDER BY name")
    fun observeTemplates(): Flow<List<MealTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: MealTemplateEntity)

    @Query("DELETE FROM meal_templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)

    @Transaction
    suspend fun commitPendingToMeal(meal: MealEntity, pending: List<PendingIngredientEntity>) {
        upsert(meal)
        if (pending.isNotEmpty()) {
            upsertIngredients(pending.map { it.toIngredientEntity(meal.id) })
            clearPending()
        }
    }

    @Transaction
    suspend fun restoreMealToPending(mealId: String, pending: List<PendingIngredientEntity>) {
        pending.forEach { upsertPending(it) }
        delete(mealId)
    }
}
