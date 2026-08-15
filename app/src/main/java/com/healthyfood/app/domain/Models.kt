package com.healthyfood.app.domain

import java.time.LocalDate
import java.time.LocalTime

enum class MealType(val label: String, val emoji: String) {
    BREAKFAST("早餐", "🌅"),
    LUNCH("午餐", "☀️"),
    DINNER("晚餐", "🌙"),
    SNACK("加餐", "🍎");

    companion object {
        fun fromStorage(value: String): MealType =
            entries.find { it.name == value } ?: SNACK
    }
}

data class Nutrition(
    val energyKcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val fatG: Double = 0.0,
    val carbG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
) {
    operator fun plus(other: Nutrition) = Nutrition(
        energyKcal + other.energyKcal,
        proteinG + other.proteinG,
        fatG + other.fatG,
        carbG + other.carbG,
        fiberG + other.fiberG,
        sugarG + other.sugarG,
        sodiumMg + other.sodiumMg,
        calciumMg + other.calciumMg,
        ironMg + other.ironMg,
        vitaminCMg + other.vitaminCMg,
    )

    fun scaledByGrams(grams: Double): Nutrition {
        val f = grams / 100.0
        return Nutrition(
            energyKcal * f,
            proteinG * f,
            fatG * f,
            carbG * f,
            fiberG * f,
            sugarG * f,
            sodiumMg * f,
            calciumMg * f,
            ironMg * f,
            vitaminCMg * f,
        )
    }

    val proteinKcal: Double get() = proteinG * 4.0
    val fatKcal: Double get() = fatG * 9.0
    val carbKcal: Double get() = carbG * 4.0
}

data class FoodItem(
    val id: String,
    val name: String,
    val aliases: List<String>,
    val category: String,
    val per100g: Nutrition,
    val pieceGrams: Double? = null,
    val bowlGrams: Double? = null,
    val isCustom: Boolean = false,
)

data class MealWindows(
    val breakfastStart: Int = 5 * 60,
    val breakfastEnd: Int = 10 * 60,
    val lunchStart: Int = 10 * 60,
    val lunchEnd: Int = 14 * 60 + 30,
    val dinnerStart: Int = 16 * 60 + 30,
    val dinnerEnd: Int = 21 * 60,
) {
    fun typeAt(time: LocalTime): MealType {
        val m = time.hour * 60 + time.minute
        return when {
            m in breakfastStart until breakfastEnd -> MealType.BREAKFAST
            m in lunchStart until lunchEnd -> MealType.LUNCH
            m in dinnerStart until dinnerEnd -> MealType.DINNER
            else -> MealType.SNACK
        }
    }
}

data class UserGoals(
    val energyKcal: Int = 2000,
    val proteinG: Int = 75,
    val fatG: Int = 60,
    val carbG: Int = 250,
)

data class ParsedLine(
    val raw: String,
    val name: String,
    val quantity: Double,
    val unit: String,
)

data class ResolvedIngredient(
    val parsed: ParsedLine,
    val food: FoodItem?,
    val grams: Double,
    val nutrition: Nutrition,
) {
    val unmatched: Boolean get() = food == null
    val displayName: String get() = food?.name ?: parsed.name
}

enum class MealSource(val label: String) {
    HOME("家中"),
    RESTAURANT("餐馆");

    companion object {
        fun fromStorage(value: String): MealSource =
            entries.find { it.name == value } ?: HOME
    }
}

data class Meal(
    val id: String,
    val date: LocalDate,
    val type: MealType,
    val startAtEpochMs: Long?,
    val createdAtEpochMs: Long,
    val ingredients: List<Ingredient>,
    val source: MealSource = MealSource.HOME,
    val note: String? = null,
) {
    val nutrition: Nutrition
        get() = ingredients.fold(Nutrition()) { acc, item -> acc + item.nutrition }
}

data class Ingredient(
    val id: String,
    val mealId: String,
    val rawInput: String,
    val foodId: String?,
    val foodName: String,
    val grams: Double,
    val unit: String,
    val quantity: Double,
    val nutrition: Nutrition,
    val unmatched: Boolean,
)

data class PendingItem(
    val id: String,
    val rawInput: String,
    val foodId: String?,
    val foodName: String,
    val grams: Double,
    val unit: String,
    val quantity: Double,
    val nutrition: Nutrition,
    val unmatched: Boolean,
    val createdAtEpochMs: Long,
)

enum class CookingMethod(
    val label: String,
    val energyFactor: Double,
    val fatFactor: Double,
) {
    STEAM("蒸/煮", 1.0, 1.0),
    STIR("炒", 1.12, 1.25),
    FRY("油炸", 1.3, 1.55),
    RAW("凉拌/生食", 1.0, 1.0);

    fun apply(base: Nutrition): Nutrition = Nutrition(
        energyKcal = base.energyKcal * energyFactor,
        proteinG = base.proteinG,
        fatG = base.fatG * fatFactor,
        carbG = base.carbG,
        fiberG = base.fiberG,
        sugarG = base.sugarG,
        sodiumMg = base.sodiumMg,
        calciumMg = base.calciumMg,
        ironMg = base.ironMg,
        vitaminCMg = base.vitaminCMg,
    )
}

data class TemplateItem(
    val foodId: String?,
    val foodName: String,
    val grams: Double,
    val unit: String = "g",
)

data class MealTemplate(
    val id: String,
    val name: String,
    val items: List<TemplateItem>,
)

data class RestaurantPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val nutrition: Nutrition,
)

object RestaurantPresets {
    val all = listOf(
        RestaurantPreset("light_set", "轻食套餐", "沙拉/轻食碗", Nutrition(450.0, 28.0, 15.0, 45.0)),
        RestaurantPreset("rice_bowl", "盖浇饭", "一碗米饭+菜肉", Nutrition(720.0, 28.0, 22.0, 95.0)),
        RestaurantPreset("noodle_bowl", "面馆一碗", "汤面/拌面", Nutrition(680.0, 24.0, 18.0, 98.0)),
        RestaurantPreset("hotpot_solo", "火锅个人份", "约一人量", Nutrition(900.0, 45.0, 45.0, 55.0)),
        RestaurantPreset("bbq_meal", "烧烤小聚", "约一人量", Nutrition(850.0, 40.0, 48.0, 40.0)),
        RestaurantPreset("burger_fries", "汉堡薯条", "快餐一份", Nutrition(950.0, 30.0, 48.0, 95.0)),
        RestaurantPreset("pizza_slice", "披萨两片", "约两角", Nutrition(560.0, 22.0, 22.0, 62.0)),
        RestaurantPreset("dumpling_meal", "饺子一盘", "约15个", Nutrition(620.0, 28.0, 24.0, 70.0)),
        RestaurantPreset("sushi_set", "寿司拼盘", "约一人", Nutrition(520.0, 26.0, 12.0, 72.0)),
        RestaurantPreset("big_feast", "大餐/聚餐", "偏丰盛", Nutrition(1200.0, 50.0, 55.0, 110.0)),
    )
}
