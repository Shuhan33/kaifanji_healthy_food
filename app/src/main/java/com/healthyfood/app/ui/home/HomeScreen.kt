package com.healthyfood.app.ui.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.healthyfood.app.domain.Ingredient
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
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddFood: () -> Unit,
    onRestaurant: () -> Unit,
    vm: HomeViewModel = viewModel(factory = HomeViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var editPending by remember { mutableStateOf<PendingItem?>(null) }
    var editIngredient by remember { mutableStateOf<Ingredient?>(null) }
    var templateName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.celebrate) {
        if (state.celebrate) {
            delay(900)
            vm.clearCelebrate()
        }
    }

    Box(Modifier.fillMaxSize()) {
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
                        if (state.canUndo) {
                            IconButton(onClick = vm::undo) {
                                Icon(Icons.Outlined.Undo, contentDescription = "撤销开饭")
                            }
                        }
                        IconButton(onClick = vm::nextDay) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "后一天")
                        }
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Text(state.date.toCnDate(), style = MaterialTheme.typography.titleMedium) }
                item { TodaySummaryCard(state.nutrition, state.goals) }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = vm::startMeal,
                            modifier = Modifier.weight(1f),
                            enabled = state.pending.isNotEmpty(),
                        ) { Text("开饭") }
                        FilledTonalButton(onClick = onAddFood, modifier = Modifier.weight(1f)) { Text("记食材") }
                        OutlinedButton(onClick = onRestaurant, modifier = Modifier.weight(1f)) { Text("餐馆") }
                    }
                }
                if (state.templates.isNotEmpty()) {
                    item {
                        Text("餐模板", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.templates, key = { it.id }) { tpl ->
                                FilterChip(
                                    selected = false,
                                    onClick = { vm.applyTemplate(tpl.id) },
                                    label = { Text(tpl.name) },
                                )
                            }
                        }
                    }
                }
                if (state.pending.isNotEmpty()) {
                    item {
                        PendingCard(
                            items = state.pending,
                            onDelete = vm::deletePending,
                            onEdit = { editPending = it },
                            onCommit = vm::startMeal,
                            onSaveTemplate = { templateName = "" },
                        )
                    }
                }
                if (state.meals.isEmpty() && state.pending.isEmpty()) {
                    item { Text("还没有记录。可从桌面小组件开饭、记食材，或用餐模板快速开始。") }
                }
                items(state.meals, key = { it.id }) { meal ->
                    MealCard(
                        meal = meal,
                        onDelete = { vm.delete(meal.id) },
                        onEditItem = { editIngredient = it },
                        onDeleteItem = vm::deleteIngredient,
                        onSaveTemplate = { vm.saveMealAsTemplate(meal, meal.type.label) },
                    )
                }
            }
        }

        if (state.celebrate) {
            MealBurstOverlay()
        }
    }

    editPending?.let { item ->
        GramsDialog(
            title = item.foodName,
            initial = item.grams,
            onDismiss = { editPending = null },
            onConfirm = {
                vm.updatePendingGrams(item.id, it)
                editPending = null
            },
        )
    }
    editIngredient?.let { item ->
        GramsDialog(
            title = item.foodName,
            initial = item.grams,
            onDismiss = { editIngredient = null },
            onConfirm = {
                vm.updateIngredientGrams(item.id, it)
                editIngredient = null
            },
        )
    }
    templateName?.let {
        AlertDialog(
            onDismissRequest = { templateName = null },
            title = { Text("保存为模板") },
            text = {
                OutlinedTextField(
                    value = it,
                    onValueChange = { v -> templateName = v },
                    label = { Text("模板名称") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveTemplate(templateName.orEmpty())
                    templateName = null
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { templateName = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun MealBurstOverlay() {
    val scale = remember { androidx.compose.animation.core.Animatable(0.55f) }
    val alpha = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1.12f, tween(380))
        scale.animateTo(1f, tween(180))
        alpha.animateTo(0f, tween(350))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f * alpha.value))
            .alpha(alpha.value),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size((100 * scale.value).dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .scale(scale.value),
            contentAlignment = Alignment.Center,
        ) {
            Text("开饭", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PendingCard(
    items: List<PendingItem>,
    onDelete: (String) -> Unit,
    onEdit: (PendingItem) -> Unit,
    onCommit: () -> Unit,
    onSaveTemplate: () -> Unit,
) {
    val total = items.fold(Nutrition()) { acc, item -> acc + item.nutrition }
    androidx.compose.material3.Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("待入账 · ${items.size} 样", style = MaterialTheme.typography.titleMedium)
            Text(total.summaryLine(), style = MaterialTheme.typography.bodySmall)
            items.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${item.foodName}  ${item.grams.pretty(0)}g  ${item.nutrition.energyKcal.pretty(0)} kcal",
                        modifier = Modifier.weight(1f).clickable { onEdit(item) },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    IconButton(onClick = { onEdit(item) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "改克数")
                    }
                    IconButton(onClick = { onDelete(item.id) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "移除")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSaveTemplate, modifier = Modifier.weight(1f)) { Text("存模板") }
                Button(onClick = onCommit, modifier = Modifier.weight(1f)) { Text("开饭入账") }
            }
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
    val progress = (current / goal).toFloat().coerceIn(0f, 1.2f)
    val over = current > goal
    val color = if (over) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(92.dp)) {
            val stroke = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, -90f, 360f, false, style = stroke)
            drawArc(color, -90f, 360f * progress.coerceAtMost(1f), false, style = stroke)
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
private fun MealCard(
    meal: Meal,
    onDelete: () -> Unit,
    onEditItem: (Ingredient) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSaveTemplate: () -> Unit,
) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "· ${item.foodName}  $amount  ${item.nutrition.energyKcal.pretty(0)} kcal",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).clickable { if (item.grams > 0) onEditItem(item) },
                )
                if (item.grams > 0) {
                    IconButton(onClick = { onEditItem(item) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "改克数")
                    }
                }
                IconButton(onClick = { onDeleteItem(item.id) }) {
                    Icon(Icons.Outlined.Close, contentDescription = "删除食材")
                }
            }
        }
        TextButton(onClick = onSaveTemplate) { Text("存为模板") }
    }
}

@Composable
private fun GramsDialog(
    title: String,
    initial: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var text by remember { mutableStateOf(initial.pretty(0)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改 $title") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) text = it },
                label = { Text("克数 g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { text.toDoubleOrNull()?.takeIf { it > 0 }?.let(onConfirm) }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
