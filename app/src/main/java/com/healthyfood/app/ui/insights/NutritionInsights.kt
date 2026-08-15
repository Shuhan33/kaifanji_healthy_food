package com.healthyfood.app.ui.insights

import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.UserGoals

object NutritionInsights {
    fun summarize(total: Nutrition, days: Int, goals: UserGoals): List<String> {
        if (total.energyKcal <= 0 || days <= 0) return listOf("这段时间还没有足够记录。")
        val avg = total.energyKcal / days
        val tips = mutableListOf<String>()
        val energyRatio = avg / goals.energyKcal
        tips += when {
            energyRatio > 1.15 -> "日均能量偏高（约 ${avg.toInt()} kcal），比目标高一些。"
            energyRatio < 0.75 -> "日均能量偏低（约 ${avg.toInt()} kcal），若在减重请留意营养是否够。"
            else -> "日均能量大致在目标附近（约 ${avg.toInt()} kcal）。"
        }
        val pShare = total.proteinKcal / total.energyKcal.coerceAtLeast(1.0)
        val fShare = total.fatKcal / total.energyKcal.coerceAtLeast(1.0)
        val cShare = total.carbKcal / total.energyKcal.coerceAtLeast(1.0)
        when {
            pShare < 0.12 -> tips += "蛋白质占比偏低，可多加点蛋、豆、瘦肉或奶。"
            pShare > 0.3 -> tips += "蛋白质占比偏高，整体结构已经偏「肉蛋」了。"
        }
        when {
            fShare > 0.4 -> tips += "脂肪供能偏高，餐馆/油炸餐可能较多。"
            fShare < 0.15 -> tips += "脂肪偏低，若长期偏低可适当增加坚果或烹饪油。"
        }
        if (cShare > 0.6) tips += "碳水占比偏高，主食和甜饮可能较多。"
        val sodiumDay = total.sodiumMg / days
        if (sodiumDay > 2300) tips += "钠摄入偏高（日均约 ${sodiumDay.toInt()} mg），留意酱油和加工食品。"
        if (total.fiberG / days < 15) tips += "膳食纤维略少，可多一点蔬菜、全谷和豆类。"
        return tips.take(4)
    }

    fun dayStatus(energy: Double, goal: Int): DayStatus = when {
        energy <= 0 -> DayStatus.EMPTY
        energy < goal * 0.85 -> DayStatus.UNDER
        energy > goal * 1.1 -> DayStatus.OVER
        else -> DayStatus.OK
    }
}

enum class DayStatus { EMPTY, UNDER, OK, OVER }
