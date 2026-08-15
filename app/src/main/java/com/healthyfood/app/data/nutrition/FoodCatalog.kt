package com.healthyfood.app.data.nutrition

import android.content.Context
import com.healthyfood.app.data.db.FoodDao
import com.healthyfood.app.data.db.FoodEntity
import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.Nutrition
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class FoodCatalog(private val context: Context, private val foodDao: FoodDao) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun ensureSeeded() {
        val text = context.assets.open("foods.json").bufferedReader().use { it.readText() }
        val payload = json.decodeFromString<FoodPayload>(text)
        // Always refresh built-in foods; custom foods keep their own ids.
        foodDao.upsertAll(payload.foods.map { it.toEntity() })
    }
}

@Serializable
internal data class FoodPayload(val foods: List<FoodDto>)

@Serializable
internal data class FoodDto(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val category: String,
    val energyKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbG: Double,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val pieceGrams: Double? = null,
    val bowlGrams: Double? = null,
) {
    fun toEntity() = FoodEntity.from(
        FoodItem(
            id = id,
            name = name,
            aliases = aliases,
            category = category,
            per100g = Nutrition(
                energyKcal, proteinG, fatG, carbG, fiberG, sugarG,
                sodiumMg, calciumMg, ironMg, vitaminCMg,
            ),
            pieceGrams = pieceGrams,
            bowlGrams = bowlGrams,
        ),
    )
}
