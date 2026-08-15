package com.healthyfood.app.domain

/** Parse Chinese nutrition-label OCR text into rough per-basis values. */
object NutritionLabelParser {
    data class Result(
        val energyKcal: Double? = null,
        val proteinG: Double? = null,
        val fatG: Double? = null,
        val carbG: Double? = null,
        val sugarG: Double? = null,
        val sodiumMg: Double? = null,
        val fiberG: Double? = null,
        val basisGrams: Double = 100.0,
        val energyIsKj: Boolean = false,
    ) {
        fun toPer100g(): Nutrition {
            var kcal = energyKcal ?: 0.0
            if (energyIsKj) kcal /= 4.184
            val scale = 100.0 / basisGrams.coerceAtLeast(1.0)
            return Nutrition(
                energyKcal = kcal * scale,
                proteinG = (proteinG ?: 0.0) * scale,
                fatG = (fatG ?: 0.0) * scale,
                carbG = (carbG ?: 0.0) * scale,
                sugarG = (sugarG ?: 0.0) * scale,
                fiberG = (fiberG ?: 0.0) * scale,
                sodiumMg = (sodiumMg ?: 0.0) * scale,
            )
        }
    }

    private val number = """(\d+(?:\.\d+)?)"""

    fun parse(text: String): Result {
        val flat = text.replace('\n', ' ').replace(Regex("\\s+"), " ")
        val basis = when {
            Regex("""每\s*100\s*[g克]""").containsMatchIn(flat) -> 100.0
            Regex("""每\s*份""").containsMatchIn(flat) -> {
                Regex("""每\s*份[^0-9]{0,8}$number\s*[g克]""").find(flat)?.groupValues?.get(1)?.toDoubleOrNull() ?: 100.0
            }
            else -> 100.0
        }
        val kj = Regex("""能量[^0-9]{0,6}$number\s*kJ""", RegexOption.IGNORE_CASE).find(flat)
        val kcal = Regex("""能量[^0-9]{0,6}$number\s*k?cal""", RegexOption.IGNORE_CASE).find(flat)
            ?: Regex("""$number\s*千卡""").find(flat)
        return Result(
            energyKcal = (kcal ?: kj)?.groupValues?.get(1)?.toDoubleOrNull(),
            energyIsKj = kj != null && kcal == null,
            proteinG = find(flat, listOf("蛋白质", "蛋白")),
            fatG = find(flat, listOf("脂肪")),
            carbG = find(flat, listOf("碳水化合物", "碳水")),
            sugarG = find(flat, listOf("糖", "蔗糖")),
            fiberG = find(flat, listOf("膳食纤维", "纤维")),
            sodiumMg = find(flat, listOf("钠")),
            basisGrams = basis,
        )
    }

    private fun find(text: String, labels: List<String>): Double? {
        for (label in labels) {
            val m = Regex("""$label[^0-9]{0,6}$number""").find(text) ?: continue
            return m.groupValues[1].toDoubleOrNull()
        }
        return null
    }
}
