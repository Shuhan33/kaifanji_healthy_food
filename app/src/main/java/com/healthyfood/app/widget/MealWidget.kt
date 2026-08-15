package com.healthyfood.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.healthyfood.app.HealthyFoodApp
import com.healthyfood.app.MainActivity
import com.healthyfood.app.data.repo.WidgetSnapshot
import kotlin.math.roundToInt

private val FoodIdKey = ActionParameters.Key<String>("food_id")

class MealGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = (context.applicationContext as HealthyFoodApp).container.meals.widgetSnapshot()
        provideContent { WidgetContent(context, snapshot) }
    }
}

class MealWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MealGlanceWidget()
}

class StartMealAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as HealthyFoodApp
        app.container.meals.startMeal()
        MealGlanceWidget().update(context, glanceId)
    }
}

class QuickAddAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val foodId = parameters[FoodIdKey] ?: return
        val app = context.applicationContext as HealthyFoodApp
        val food = app.container.meals.foodsNow().find { it.id == foodId } ?: return
        app.container.meals.addPendingFood(food, 100.0, "g")
        MealGlanceWidget().update(context, glanceId)
    }
}

object WidgetRefresher {
    suspend fun refresh(context: Context) {
        MealGlanceWidget().updateAll(context)
    }
}

@Composable
private fun WidgetContent(context: Context, snapshot: WidgetSnapshot) {
    val ratio = snapshot.todayEnergyKcal / snapshot.goalEnergyKcal.coerceAtLeast(1)
    val bg = when {
        ratio >= 1.05 -> Color(0xFFFFF1E6)
        ratio >= 0.85 -> Color(0xFFE8F5EC)
        else -> Color(0xFFF3F8F3)
    }
    val pendingText = if (snapshot.pendingCount == 0) {
        "待入账为空"
    } else {
        "待入账 ${snapshot.pendingCount} 样 · ${snapshot.pendingEnergyKcal.roundToInt()} kcal"
    }
    val addIntent = MainActivity.openIntent(context, MainActivity.DEST_ADD)
    val restaurantIntent = MainActivity.openIntent(context, MainActivity.DEST_RESTAURANT)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bg)
            .cornerRadius(20.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalAlignment = Alignment.Start,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("开饭记", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp))
            Spacer(GlanceModifier.width(8.dp))
            Text(
                "${snapshot.date.monthValue}/${snapshot.date.dayOfMonth} · ${snapshot.suggestedType.label}",
                style = TextStyle(fontSize = 12.sp),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(pendingText, style = TextStyle(fontSize = 12.sp))
        Text(
            "今日 ${snapshot.todayEnergyKcal.roundToInt()} / ${snapshot.goalEnergyKcal} kcal",
            style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 17.sp),
        )
        if (snapshot.quickFoods.isNotEmpty()) {
            Spacer(GlanceModifier.height(6.dp))
            Row {
                snapshot.quickFoods.take(3).forEachIndexed { index, (name, id) ->
                    if (index > 0) Spacer(GlanceModifier.width(4.dp))
                    Button(
                        text = "+$name",
                        onClick = actionRunCallback<QuickAddAction>(actionParametersOf(FoodIdKey to id)),
                    )
                }
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        Button(text = "开饭", onClick = actionRunCallback<StartMealAction>())
        Spacer(GlanceModifier.height(6.dp))
        Row {
            Button(text = "记食材", onClick = actionStartActivity(addIntent))
            Spacer(GlanceModifier.width(8.dp))
            Button(text = "餐馆", onClick = actionStartActivity(restaurantIntent))
        }
    }
}
