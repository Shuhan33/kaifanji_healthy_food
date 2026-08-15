package com.healthyfood.app.data.repo

import com.healthyfood.app.data.db.FoodDao
import com.healthyfood.app.data.db.FoodEntity
import com.healthyfood.app.data.db.FoodUsageEntity
import com.healthyfood.app.data.db.IngredientEntity
import com.healthyfood.app.data.db.MealDao
import com.healthyfood.app.data.db.MealEntity
import com.healthyfood.app.data.db.MealTemplateEntity
import com.healthyfood.app.data.db.PendingIngredientEntity
import com.healthyfood.app.data.db.toMeal
import com.healthyfood.app.data.prefs.SettingsRepository
import com.healthyfood.app.domain.CookingMethod
import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.Meal
import com.healthyfood.app.domain.MealSource
import com.healthyfood.app.domain.MealTemplate
import com.healthyfood.app.domain.MealType
import com.healthyfood.app.domain.MealWindows
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.PendingItem
import com.healthyfood.app.domain.ResolvedIngredient
import com.healthyfood.app.domain.TemplateItem
import com.healthyfood.app.nutrition.IngredientParser
import com.healthyfood.app.nutrition.NutritionResolver
import com.healthyfood.app.nutrition.UnitConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

class MealRepository(
    private val mealDao: MealDao,
    private val foodDao: FoodDao,
    private val settings: SettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val foods: Flow<List<FoodItem>> = foodDao.observeAll().map { list -> list.map { it.toFoodItem() } }
    val customFoods: Flow<List<FoodItem>> = foodDao.observeCustom().map { list -> list.map { it.toFoodItem() } }
    val windows: Flow<MealWindows> = settings.windows
    val pending: Flow<List<PendingItem>> = mealDao.observePending().map { list -> list.map { it.toPending() } }
    val templates: Flow<List<MealTemplate>> = mealDao.observeTemplates().map { rows ->
        rows.map { it.toDomain() }
    }
    val canUndo: Flow<Boolean> = settings.lastUndoMealId.map { !it.isNullOrBlank() }

    val frequentFoods: Flow<List<FoodItem>> = combine(foods, mealDao.observeTopUsage()) { all, usage ->
        frequentFrom(all, usage)
    }

    fun mealsOn(date: LocalDate): Flow<List<Meal>> {
        return mealDao.observeByDay(date.toEpochDay()).map { rows ->
            rows.map { it.meal.toMeal(it.ingredients) }
        }
    }

    fun mealsIn(start: LocalDate, end: LocalDate): Flow<List<Meal>> {
        return mealDao.observeRange(start.toEpochDay(), end.toEpochDay()).map { rows ->
            rows.map { it.meal.toMeal(it.ingredients) }
        }
    }

    suspend fun foodsNow(): List<FoodItem> = foodDao.getAll().map { it.toFoodItem() }

    suspend fun windowsNow(): MealWindows = settings.windows.first()

    fun preview(input: String, foods: List<FoodItem>): List<ResolvedIngredient> {
        return IngredientParser.parse(input).map { NutritionResolver.resolve(it, foods) }
    }

    suspend fun addPendingFromText(
        input: String,
        overrides: Map<String, FoodItem> = emptyMap(),
        cooking: CookingMethod? = null,
    ) {
        val foods = foodsNow()
        IngredientParser.parse(input).forEach { parsed ->
            val forced = overrides[parsed.raw] ?: overrides[parsed.name]
            val resolved = if (forced != null) {
                val grams = UnitConverter.toGrams(parsed, forced)
                ResolvedIngredient(parsed, forced, grams, forced.per100g.scaledByGrams(grams))
            } else {
                NutritionResolver.resolve(parsed, foods)
            }
            addPendingResolved(resolved, cooking)
        }
    }

    suspend fun addPendingFood(
        food: FoodItem,
        quantity: Double,
        unit: String,
        cooking: CookingMethod? = null,
    ) {
        val parsed = com.healthyfood.app.domain.ParsedLine(
            raw = "${food.name}$quantity$unit",
            name = food.name,
            quantity = quantity,
            unit = unit,
        )
        val grams = UnitConverter.toGrams(parsed, food)
        addPendingResolved(
            ResolvedIngredient(parsed, food, grams, food.per100g.scaledByGrams(grams)),
            cooking,
        )
    }

    suspend fun deletePending(id: String) = mealDao.deletePending(id)

    suspend fun updatePendingGrams(id: String, grams: Double) {
        val item = mealDao.getPending().find { it.id == id } ?: return
        val food = item.foodId?.let { fid -> foodsNow().find { it.id == fid } }
        val nutrition = if (food != null) {
            food.per100g.scaledByGrams(grams)
        } else if (item.grams > 0) {
            val f = grams / item.grams
            Nutrition(
                item.energyKcal * f, item.proteinG * f, item.fatG * f, item.carbG * f,
                item.fiberG * f, item.sugarG * f, item.sodiumMg * f, item.calciumMg * f,
                item.ironMg * f, item.vitaminCMg * f,
            )
        } else {
            return
        }
        mealDao.upsertPending(
            item.copy(
                grams = grams,
                energyKcal = nutrition.energyKcal,
                proteinG = nutrition.proteinG,
                fatG = nutrition.fatG,
                carbG = nutrition.carbG,
                fiberG = nutrition.fiberG,
                sugarG = nutrition.sugarG,
                sodiumMg = nutrition.sodiumMg,
                calciumMg = nutrition.calciumMg,
                ironMg = nutrition.ironMg,
                vitaminCMg = nutrition.vitaminCMg,
            ),
        )
    }

    suspend fun deleteMeal(id: String) {
        mealDao.delete(id)
        if (settings.lastUndoMealId.first() == id) settings.setLastUndoMealId(null)
    }

    suspend fun deleteIngredient(id: String) = mealDao.deleteIngredient(id)

    suspend fun updateIngredientGrams(id: String, grams: Double) {
        val item = mealDao.ingredientById(id) ?: return
        val food = item.foodId?.let { fid -> foodsNow().find { it.id == fid } }
        val nutrition = if (food != null) {
            food.per100g.scaledByGrams(grams)
        } else if (item.grams > 0) {
            val f = grams / item.grams
            Nutrition(
                item.energyKcal * f, item.proteinG * f, item.fatG * f, item.carbG * f,
                item.fiberG * f, item.sugarG * f, item.sodiumMg * f, item.calciumMg * f,
                item.ironMg * f, item.vitaminCMg * f,
            )
        } else {
            return
        }
        mealDao.upsertIngredients(
            listOf(
                item.copy(
                    grams = grams,
                    energyKcal = nutrition.energyKcal,
                    proteinG = nutrition.proteinG,
                    fatG = nutrition.fatG,
                    carbG = nutrition.carbG,
                    fiberG = nutrition.fiberG,
                    sugarG = nutrition.sugarG,
                    sodiumMg = nutrition.sodiumMg,
                    calciumMg = nutrition.calciumMg,
                    ironMg = nutrition.ironMg,
                    vitaminCMg = nutrition.vitaminCMg,
                ),
            ),
        )
    }

    suspend fun startMeal(
        nowMs: Long = System.currentTimeMillis(),
        source: MealSource = MealSource.HOME,
        note: String? = null,
        extraNutrition: Nutrition? = null,
        extraName: String? = null,
    ): Meal {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val time = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalTime()
        val type = windowsNow().typeAt(time)
        val meal = MealEntity(
            id = UUID.randomUUID().toString(),
            dateEpochDay = date.toEpochDay(),
            mealType = type.name,
            startAtEpochMs = nowMs,
            createdAtEpochMs = nowMs,
            source = source.name,
            note = note,
        )
        val pendingItems = mealDao.getPending().toMutableList()
        if (extraNutrition != null) {
            pendingItems += estimateAsPending(extraName ?: "餐馆估算", extraNutrition, nowMs)
        }
        if (pendingItems.isEmpty()) return meal.toMeal(emptyList())
        mealDao.commitPendingToMeal(meal, pendingItems)
        settings.setLastUndoMealId(meal.id)
        return meal.toMeal(mealDao.ingredientsOf(meal.id))
    }

    suspend fun undoLastMeal(): Boolean {
        val id = settings.lastUndoMealId.first() ?: return false
        val meal = mealDao.getById(id) ?: run {
            settings.setLastUndoMealId(null)
            return false
        }
        val ingredients = mealDao.ingredientsOf(id)
        val pending = ingredients.map { it.toPendingRestore() }
        mealDao.restoreMealToPending(meal.id, pending)
        settings.setLastUndoMealId(null)
        return true
    }

    suspend fun saveTemplateFromPending(name: String) {
        val pending = mealDao.getPending()
        if (pending.isEmpty()) return
        val items = pending.map {
            TemplateDto(it.foodId, it.foodName, it.grams, it.unit)
        }
        mealDao.upsertTemplate(
            MealTemplateEntity(
                id = UUID.randomUUID().toString(),
                name = name.trim().ifEmpty { "我的模板" },
                itemsJson = json.encodeToString(items),
            ),
        )
    }

    suspend fun saveTemplateFromMeal(meal: Meal, name: String) {
        if (meal.ingredients.isEmpty()) return
        val items = meal.ingredients.map {
            TemplateDto(it.foodId, it.foodName, it.grams.coerceAtLeast(1.0), "g")
        }
        mealDao.upsertTemplate(
            MealTemplateEntity(
                id = UUID.randomUUID().toString(),
                name = name.trim().ifEmpty { meal.type.label },
                itemsJson = json.encodeToString(items),
            ),
        )
    }

    suspend fun applyTemplate(templateId: String) {
        val template = mealDao.observeTemplates().first().find { it.id == templateId } ?: return
        val foods = foodsNow().associateBy { it.id }
        template.toDomain().items.forEach { item ->
            val food = item.foodId?.let { foods[it] }
            if (food != null) {
                addPendingFood(food, item.grams, "g")
            } else {
                val parsed = com.healthyfood.app.domain.ParsedLine(item.foodName, item.foodName, item.grams, "g")
                addPendingResolved(
                    ResolvedIngredient(parsed, null, item.grams, Nutrition()),
                )
            }
        }
    }

    suspend fun deleteTemplate(id: String) = mealDao.deleteTemplate(id)

    suspend fun saveCustomFood(food: FoodItem) {
        foodDao.upsert(FoodEntity.from(food.copy(isCustom = true)))
    }

    suspend fun deleteCustomFood(id: String) = foodDao.deleteCustom(id)

    suspend fun exportCsv(start: LocalDate, end: LocalDate): String {
        val meals = mealDao.observeRange(start.toEpochDay(), end.toEpochDay()).first()
        val sb = StringBuilder()
        sb.appendLine("date,meal,source,food,grams,kcal,protein_g,fat_g,carb_g,sugar_g,sodium_mg")
        meals.forEach { row ->
            val meal = row.meal.toMeal(row.ingredients)
            meal.ingredients.forEach { item ->
                sb.appendLine(
                    listOf(
                        meal.date.toString(),
                        meal.type.label,
                        meal.source.label,
                        "\"${item.foodName.replace("\"", "\"\"")}\"",
                        item.grams,
                        item.nutrition.energyKcal,
                        item.nutrition.proteinG,
                        item.nutrition.fatG,
                        item.nutrition.carbG,
                        item.nutrition.sugarG,
                        item.nutrition.sodiumMg,
                    ).joinToString(","),
                )
            }
        }
        return sb.toString()
    }

    suspend fun exportBackupJson(): String {
        val foods = foodDao.getAll().filter { it.isCustom }
        val meals = mealDao.observeRange(0, LocalDate.now().toEpochDay() + 1).first()
        val templates = mealDao.observeTemplates().first()
        return json.encodeToString(
            BackupPayload(
                version = 1,
                customFoods = foods.map {
                    BackupFood(it.id, it.name, it.energyKcal, it.proteinG, it.fatG, it.carbG, it.fiberG, it.sugarG, it.sodiumMg)
                },
                meals = meals.map { row ->
                    BackupMeal(
                        id = row.meal.id,
                        date = LocalDate.ofEpochDay(row.meal.dateEpochDay).toString(),
                        type = row.meal.mealType,
                        source = row.meal.source,
                        note = row.meal.note,
                        items = row.ingredients.map {
                            BackupItem(it.foodName, it.grams, it.energyKcal, it.proteinG, it.fatG, it.carbG)
                        },
                    )
                },
                templates = templates.map { BackupTemplate(it.id, it.name, it.itemsJson) },
            ),
        )
    }

    suspend fun widgetSnapshot(): WidgetSnapshot {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val time = Instant.ofEpochMilli(now).atZone(zone).toLocalTime()
        val type = windowsNow().typeAt(time)
        val goals = settings.goals.first()
        val meals = mealDao.getByDay(date.toEpochDay()).map { it.meal.toMeal(it.ingredients) }
        val pendingItems = mealDao.getPending().map { it.toPending() }
        val pendingNutrition = pendingItems.fold(Nutrition()) { acc, item -> acc + item.nutrition }
        val todayEnergy = meals.fold(Nutrition()) { acc, meal -> acc + meal.nutrition }.energyKcal
        val last = mealDao.findLatestMeal()
        val quick = frequentFrom(foodsNow(), mealDao.topUsage(3)).take(3)
        return WidgetSnapshot(
            date = date,
            time = time,
            suggestedType = type,
            pendingCount = pendingItems.size,
            pendingEnergyKcal = pendingNutrition.energyKcal,
            todayEnergyKcal = todayEnergy,
            goalEnergyKcal = goals.energyKcal,
            lastMealLabel = last?.let { MealType.fromStorage(it.mealType).label },
            quickFoods = quick.map { it.name to it.id },
        )
    }

    private suspend fun addPendingResolved(resolved: ResolvedIngredient, cooking: CookingMethod? = null) {
        val now = System.currentTimeMillis()
        val nutrition = cooking?.apply(resolved.nutrition) ?: resolved.nutrition
        val name = if (cooking != null && cooking != CookingMethod.STEAM && cooking != CookingMethod.RAW) {
            "${resolved.displayName}(${cooking.label})"
        } else {
            resolved.displayName
        }
        mealDao.upsertPending(
            PendingIngredientEntity(
                id = UUID.randomUUID().toString(),
                rawInput = resolved.parsed.raw,
                foodId = resolved.food?.id,
                foodName = name,
                grams = resolved.grams,
                unit = resolved.parsed.unit,
                quantity = resolved.parsed.quantity,
                energyKcal = nutrition.energyKcal,
                proteinG = nutrition.proteinG,
                fatG = nutrition.fatG,
                carbG = nutrition.carbG,
                fiberG = nutrition.fiberG,
                sugarG = nutrition.sugarG,
                sodiumMg = nutrition.sodiumMg,
                calciumMg = nutrition.calciumMg,
                ironMg = nutrition.ironMg,
                vitaminCMg = nutrition.vitaminCMg,
                unmatched = resolved.unmatched,
                createdAtEpochMs = now,
            ),
        )
        resolved.food?.id?.let { bumpUsage(it, now) }
    }

    private suspend fun bumpUsage(foodId: String, now: Long) {
        val current = mealDao.usageOf(foodId)
        mealDao.upsertUsage(
            FoodUsageEntity(
                foodId = foodId,
                useCount = (current?.useCount ?: 0) + 1,
                lastUsedAt = now,
            ),
        )
    }

    private fun estimateAsPending(name: String, nutrition: Nutrition, now: Long) = PendingIngredientEntity(
        id = UUID.randomUUID().toString(),
        rawInput = name,
        foodId = null,
        foodName = name,
        grams = 0.0,
        unit = "估",
        quantity = 1.0,
        energyKcal = nutrition.energyKcal,
        proteinG = nutrition.proteinG,
        fatG = nutrition.fatG,
        carbG = nutrition.carbG,
        fiberG = nutrition.fiberG,
        sugarG = nutrition.sugarG,
        sodiumMg = nutrition.sodiumMg,
        calciumMg = nutrition.calciumMg,
        ironMg = nutrition.ironMg,
        vitaminCMg = nutrition.vitaminCMg,
        unmatched = false,
        createdAtEpochMs = now,
    )

    private fun frequentFrom(all: List<FoodItem>, usage: List<FoodUsageEntity>): List<FoodItem> {
        val byId = all.associateBy { it.id }
        val ranked = usage.mapNotNull { byId[it.foodId] }
        if (ranked.size >= 8) return ranked
        val defaults = listOf("米饭", "鸡蛋", "土豆", "西红柿", "牛奶", "鸡胸肉", "豆腐", "青菜", "面条", "苹果")
            .mapNotNull { name -> all.find { it.name == name || it.aliases.contains(name) } }
        return (ranked + defaults).distinctBy { it.id }.take(16)
    }

    private fun MealTemplateEntity.toDomain(): MealTemplate {
        val items = runCatching { json.decodeFromString<List<TemplateDto>>(itemsJson) }.getOrDefault(emptyList())
        return MealTemplate(
            id = id,
            name = name,
            items = items.map { TemplateItem(it.foodId, it.foodName, it.grams, it.unit) },
        )
    }

    private fun IngredientEntity.toPendingRestore() = PendingIngredientEntity(
        id = UUID.randomUUID().toString(),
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
        createdAtEpochMs = System.currentTimeMillis(),
    )
}

data class WidgetSnapshot(
    val date: LocalDate,
    val time: LocalTime,
    val suggestedType: MealType,
    val pendingCount: Int,
    val pendingEnergyKcal: Double,
    val todayEnergyKcal: Double,
    val goalEnergyKcal: Int,
    val lastMealLabel: String?,
    val quickFoods: List<Pair<String, String>>,
)

@Serializable
private data class TemplateDto(
    val foodId: String? = null,
    val foodName: String,
    val grams: Double,
    val unit: String = "g",
)

@Serializable
private data class BackupPayload(
    val version: Int,
    val customFoods: List<BackupFood>,
    val meals: List<BackupMeal>,
    val templates: List<BackupTemplate>,
)

@Serializable
private data class BackupFood(
    val id: String,
    val name: String,
    val energyKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val sodiumMg: Double,
)

@Serializable
private data class BackupMeal(
    val id: String,
    val date: String,
    val type: String,
    val source: String,
    val note: String?,
    val items: List<BackupItem>,
)

@Serializable
private data class BackupItem(
    val foodName: String,
    val grams: Double,
    val energyKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbG: Double,
)

@Serializable
private data class BackupTemplate(val id: String, val name: String, val itemsJson: String)
