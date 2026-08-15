package com.healthyfood.app.nutrition

import com.healthyfood.app.domain.ParsedLine

object IngredientParser {
    private val fillers = listOf("大约", "大概", "左右", "约", "差不多")

    private val chineseNumbers = mapOf(
        "半" to 0.5,
        "一" to 1.0,
        "二" to 2.0,
        "两" to 2.0,
        "三" to 3.0,
        "四" to 4.0,
        "五" to 5.0,
        "六" to 6.0,
        "七" to 7.0,
        "八" to 8.0,
        "九" to 9.0,
        "十" to 10.0,
    )

    private val tokenRegex = Regex(
        """([\u4e00-\u9fa5A-Za-z]{1,20}?)\s*(半|[0-9]+(?:\.[0-9]+)?|[一二两三四五六七八九十]+)\s*(千克|公斤|毫升|汤匙|茶匙|kg|KG|g|G|ml|mL|ML|克|斤|两|个|只|颗|枚|根|条|片|碗|份|勺)?""",
    )

    fun parse(input: String): List<ParsedLine> {
        val normalized = fillers.fold(input.trim()) { acc, word -> acc.replace(word, "") }
            .replace("，", " ")
            .replace(",", " ")
            .replace("、", " ")
            .replace("+", " ")
            .replace("和", " ")
            .replace("\n", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty()) return emptyList()

        val matches = tokenRegex.findAll(normalized).toList()
        if (matches.isEmpty()) {
            return listOf(ParsedLine(raw = normalized, name = normalized, quantity = 1.0, unit = "份"))
        }
        return matches.map { match ->
            val name = match.groupValues[1].trim()
            val qtyToken = match.groupValues[2]
            val unit = match.groupValues[3].ifBlank {
                val qty = parseQuantity(qtyToken)
                if (qty >= 20) "g" else "个"
            }
            ParsedLine(
                raw = match.value.trim(),
                name = name,
                quantity = parseQuantity(qtyToken),
                unit = unit,
            )
        }.filter { it.name.isNotBlank() && it.quantity > 0 }
    }

    private fun parseQuantity(token: String): Double {
        chineseNumbers[token]?.let { return it }
        return token.toDoubleOrNull() ?: 1.0
    }
}
