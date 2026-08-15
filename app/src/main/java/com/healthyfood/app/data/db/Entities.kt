package com.healthyfood.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.Ingredient
import com.healthyfood.app.domain.Meal
import com.healthyfood.app.domain.MealSource
import com.healthyfood.app.domain.MealType
import com.healthyfood.app.domain.Nutrition
import java.time.LocalDate

@Entity(tableName = "foods")
data class FoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aliasesCsv: String,
    val category: String,
    val energyKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val sodiumMg: Double,
    val calciumMg: Double,
    val ironMg: Double,
    val vitaminCMg: Double,
    val pieceGrams: Double?,
    val bowlGrams: Double?,
    val isCustom: Boolean,
) {
    fun toFoodItem() = FoodItem(
        id = id,
        name = name,
        aliases = aliasesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        category = category,
        per100g = Nutrition(
            energyKcal, proteinG, fatG, carbG, fiberG, sugarG,
            sodiumMg, calciumMg, ironMg, vitaminCMg,
        ),
        pieceGrams = pieceGrams,
        bowlGrams = bowlGrams,
        isCustom = isCustom,
    )

    companion object {
        fun from(food: FoodItem) = FoodEntity(
            id = food.id,
            name = food.name,
            aliasesCsv = food.aliases.joinToString(","),
            category = food.category,
            energyKcal = food.per100g.energyKcal,
            proteinG = food.per100g.proteinG,
            fatG = food.per100g.fatG,
            carbG = food.per100g.carbG,
            fiberG = food.per100g.fiberG,
            sugarG = food.per100g.sugarG,
            sodiumMg = food.per100g.sodiumMg,
            calciumMg = food.per100g.calciumMg,
            ironMg = food.per100g.ironMg,
            vitaminCMg = food.per100g.vitaminCMg,
            pieceGrams = food.pieceGrams,
            bowlGrams = food.bowlGrams,
            isCustom = food.isCustom,
        )
    }
}

@Entity(tableName = "meals", indices = [Index("dateEpochDay")])
data class MealEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    val mealType: String,
    val startAtEpochMs: Long?,
    val createdAtEpochMs: Long,
    val source: String = "HOME",
    val note: String? = null,
)

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = MealEntity::class,
            parentColumns = ["id"],
            childColumns = ["mealId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("mealId")],
)
data class IngredientEntity(
    @PrimaryKey val id: String,
    val mealId: String,
    val rawInput: String,
    val foodId: String?,
    val foodName: String,
    val grams: Double,
    val unit: String,
    val quantity: Double,
    val energyKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val sodiumMg: Double,
    val calciumMg: Double,
    val ironMg: Double,
    val vitaminCMg: Double,
    val unmatched: Boolean,
) {
    fun toIngredient() = Ingredient(
        id = id,
        mealId = mealId,
        rawInput = rawInput,
        foodId = foodId,
        foodName = foodName,
        grams = grams,
        unit = unit,
        quantity = quantity,
        nutrition = Nutrition(
            energyKcal, proteinG, fatG, carbG, fiberG, sugarG,
            sodiumMg, calciumMg, ironMg, vitaminCMg,
        ),
        unmatched = unmatched,
    )

    companion object {
        fun from(ingredient: Ingredient) = IngredientEntity(
            id = ingredient.id,
            mealId = ingredient.mealId,
            rawInput = ingredient.rawInput,
            foodId = ingredient.foodId,
            foodName = ingredient.foodName,
            grams = ingredient.grams,
            unit = ingredient.unit,
            quantity = ingredient.quantity,
            energyKcal = ingredient.nutrition.energyKcal,
            proteinG = ingredient.nutrition.proteinG,
            fatG = ingredient.nutrition.fatG,
            carbG = ingredient.nutrition.carbG,
            fiberG = ingredient.nutrition.fiberG,
            sugarG = ingredient.nutrition.sugarG,
            sodiumMg = ingredient.nutrition.sodiumMg,
            calciumMg = ingredient.nutrition.calciumMg,
            ironMg = ingredient.nutrition.ironMg,
            vitaminCMg = ingredient.nutrition.vitaminCMg,
            unmatched = ingredient.unmatched,
        )
    }
}

fun MealEntity.toMeal(items: List<IngredientEntity>) = Meal(
    id = id,
    date = LocalDate.ofEpochDay(dateEpochDay),
    type = MealType.fromStorage(mealType),
    startAtEpochMs = startAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    ingredients = items.map { it.toIngredient() },
    source = MealSource.fromStorage(source),
    note = note,
)

@Entity(tableName = "pending_ingredients")
data class PendingIngredientEntity(
    @PrimaryKey val id: String,
    val rawInput: String,
    val foodId: String?,
    val foodName: String,
    val grams: Double,
    val unit: String,
    val quantity: Double,
    val energyKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val sodiumMg: Double,
    val calciumMg: Double,
    val ironMg: Double,
    val vitaminCMg: Double,
    val unmatched: Boolean,
    val createdAtEpochMs: Long,
) {
    fun toPending() = com.healthyfood.app.domain.PendingItem(
        id, rawInput, foodId, foodName, grams, unit, quantity,
        Nutrition(energyKcal, proteinG, fatG, carbG, fiberG, sugarG, sodiumMg, calciumMg, ironMg, vitaminCMg),
        unmatched, createdAtEpochMs,
    )

    fun toIngredientEntity(mealId: String) = IngredientEntity(
        id = id,
        mealId = mealId,
        rawInput = rawInput,
        foodId = foodId,
        foodName = foodName,
        grams = grams,
        unit = unit,
        quantity = quantity,
        energyKcal = energyKcal,
        proteinG = proteinG,
        fatG = fatG,
        carbG = carbG,
        fiberG = fiberG,
        sugarG = sugarG,
        sodiumMg = sodiumMg,
        calciumMg = calciumMg,
        ironMg = ironMg,
        vitaminCMg = vitaminCMg,
        unmatched = unmatched,
    )
}

@Entity(tableName = "food_usage")
data class FoodUsageEntity(
    @PrimaryKey val foodId: String,
    val useCount: Int,
    val lastUsedAt: Long,
)

@Entity(tableName = "meal_templates")
data class MealTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val itemsJson: String,
)
