package com.healthyfood.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.healthyfood.app.domain.Meal
import com.healthyfood.app.domain.MealSource
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.domain.PendingItem
import com.healthyfood.app.domain.UserGoals
import com.healthyfood.app.ui.components.AppCard
import com.healthyfood.app.ui.pretty
import com.healthyfood.app.ui.summaryLine
import com.healthyfood.app.ui.toClock
import com.healthyfood.app.ui.toCnDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddFood: () -> Unit,
    onRestaurant: () -> Unit,
    vm: HomeViewModel = viewModel(factory = HomeViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("开饭记") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = vm::prevDay) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "前一天")
                    }
                },
                actions = {
                    IconButton(onClick = vm::nextDay) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "后一天")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(state.date.toCnDate(), style = MaterialTheme.typography.titleMedium) }
            item { TodaySummaryCard(state.nutrition, state.goals) }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = vm::startMeal, modifier = Modifier.weight(1f), enabled = state.pending.isNotEmpty()) {
                        Text("开饭")
                    }
                    FilledTonalButton(onClick = onAddFood, modifier = Modifier.weight(1f)) { Text("记食材") }
                    OutlinedButton(onClick = onRestaurant, modifier = Modifier.weight(1f)) { Text("餐馆") }
                }
            }
            item {
                Text(
                    "先把食材放进待入账，点开饭后会全部记入当前${state.mealType.label}。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            if (state.pending.isNotEmpty()) {
                item {
                    PendingCard(state.pending, onDelete = vm::deletePending, onCommit = vm::startMeal)
                }
            }
            if (state.meals.isEmpty() && state.pending.isEmpty()) {
                item { Text("还没有记录。可从桌面小组件开饭、记食材或估算餐馆一餐。") }
            }
            items(state.meals, key = { it.id }) { meal ->
                MealCard(meal, onDelete = { vm.delete(meal.id) })
            }
        }
    }
}

@Composable
private fun PendingCard(
    items: List<PendingItem>,
    onDelete: (String) -> Unit,
    onCommit: () -> Unit,
) {
    val total = items.fold(Nutrition()) { acc, item -> acc + item.nutrition }
    androidx.compose.material3.Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("待入账 · ${items.size} 样", style = MaterialTheme.typography.titleMedium)
            Text(total.summaryLine(), style = MaterialTheme.typography.bodySmall)
            items.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${item.foodName}  ${item.grams.pretty(0)}g  ${item.nutrition.energyKcal.pretty(0)} kcal",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    IconButton(onClick = { onDelete(item.id) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "移除")
                    }
                }
            }
            Button(onClick = onCommit, modifier = Modifier.fillMaxWidth()) { Text("开饭，记入这一餐") }
        }
    }
}

@Composable
private fun TodaySummaryCard(nutrition: Nutrition, goals: UserGoals) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            EnergyRing(nutrition.energyKcal, goals.energyKcal)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroBar("蛋白质", nutrition.proteinG, goals.proteinG.toDouble())
                MacroBar("脂肪", nutrition.fatG, goals.fatG.toDouble())
                MacroBar("碳水", nutrition.carbG, goals.carbG.toDouble())
            }
        }
    }
}

@Composable
private fun EnergyRing(current: Double, goal: Int) {
    val progress = (current / goal).toFloat().coerceIn(0f, 1f)
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(92.dp)) {
            val stroke = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, -90f, 360f, false, style = stroke)
            drawArc(color, -90f, 360f * progress, false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(current.pretty(0), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("/$goal", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun MacroBar(label: String, value: Double, goal: Double) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("${value.pretty()} / ${goal.pretty(0)} g", style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { (value / goal).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
private fun MealCard(meal: Meal, onDelete: () -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${meal.type.emoji} ${meal.type.label}" + if (meal.source == MealSource.RESTAURANT) " · 餐馆" else "",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            meal.startAtEpochMs?.let { Text("开饭 ${it.toClock()}", style = MaterialTheme.typography.labelMedium) }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = "删除") }
        }
        meal.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        Text(meal.nutrition.summaryLine(), style = MaterialTheme.typography.bodyMedium)
        meal.ingredients.forEach { item ->
            val amount = if (item.grams > 0) "${item.grams.pretty(0)}g" else "估算"
            Text(
                "· ${item.foodName}  $amount  ${item.nutrition.energyKcal.pretty(0)} kcal",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
