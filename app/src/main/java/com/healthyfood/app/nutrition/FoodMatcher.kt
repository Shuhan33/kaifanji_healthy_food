package com.healthyfood.app.nutrition

import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.ParsedLine
import com.healthyfood.app.domain.ResolvedIngredient
import kotlin.math.min

object FoodMatcher {
    fun match(name: String, foods: List<FoodItem>): FoodItem? {
        val query = name.trim()
        if (query.isEmpty() || foods.isEmpty()) return null

        foods.firstOrNull { it.name == query }?.let { return it }
        foods.firstOrNull { food -> food.aliases.any { it == query } }?.let { return it }

        val contained = foods.filter { food ->
            query.contains(food.name) || food.name.contains(query) ||
                food.aliases.any { alias -> query.contains(alias) || alias.contains(query) }
        }
        if (contained.size == 1) return contained.first()
        if (contained.size > 1) {
            return contained.maxBy { food ->
                val names = listOf(food.name) + food.aliases
                names.maxOf { it.length.takeIf { len -> query.contains(it) || it.contains(query) } ?: 0 }
            }
        }

        val scored = foods.map { it to similarity(query, it) }.filter { it.second >= 0.72 }
        return scored.maxByOrNull { it.second }?.first
    }

    private fun similarity(query: String, food: FoodItem): Double {
        val candidates = listOf(food.name) + food.aliases
        return candidates.maxOf { token ->
            val dist = levenshtein(query, token)
            val longest = maxOf(query.length, token.length).coerceAtLeast(1)
            1.0 - dist.toDouble() / longest
        }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = tmp
            }
        }
        return dp[b.length]
    }
}

object UnitConverter {
    fun toGrams(parsed: ParsedLine, food: FoodItem?): Double {
        val qty = parsed.quantity
        return when (parsed.unit) {
            "kg", "KG", "千克", "公斤" -> qty * 1000
            "g", "G", "克" -> qty
            "斤" -> qty * 500
            "两" -> qty * 50
            "ml", "mL", "ML", "毫升" -> qty
            "个", "只", "颗", "枚", "根", "条" -> qty * (food?.pieceGrams ?: defaultPieceGrams(food))
            "片" -> qty * ((food?.pieceGrams ?: 80.0) / 8.0).coerceAtLeast(8.0)
            "碗", "份" -> qty * (food?.bowlGrams ?: food?.pieceGrams ?: 200.0)
            "勺", "汤匙" -> qty * 15
            "茶匙" -> qty * 5
            else -> qty
        }
    }

    private fun defaultPieceGrams(food: FoodItem?): Double {
        if (food == null) return 50.0
        return when (food.category) {
            "水果" -> 150.0
            "蔬菜" -> 80.0
            "肉蛋水产" -> 50.0
            "主食" -> 80.0
            else -> 50.0
        }
    }
}

object NutritionResolver {
    fun resolve(parsed: ParsedLine, foods: List<FoodItem>): ResolvedIngredient {
        val food = FoodMatcher.match(parsed.name, foods)
        val grams = UnitConverter.toGrams(parsed, food)
        val nutrition = food?.per100g?.scaledByGrams(grams) ?: Nutrition()
        return ResolvedIngredient(parsed, food, grams, nutrition)
    }
}
