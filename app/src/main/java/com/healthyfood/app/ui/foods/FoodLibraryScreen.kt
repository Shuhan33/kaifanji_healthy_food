package com.healthyfood.app.ui.foods

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.ui.components.AppCard
import com.healthyfood.app.ui.pretty

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodLibraryScreen(
    vm: FoodLibraryViewModel = viewModel(factory = FoodLibraryViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("食物库") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "按营养表添加")
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text("袋装食品可按包装背面营养表添加，按每100克保存。", style = MaterialTheme.typography.bodySmall)
            }
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = vm::onQuery,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("搜索") },
                    singleLine = true,
                )
            }
            item { Text("我添加的", style = MaterialTheme.typography.titleMedium) }
            if (state.custom.isEmpty()) {
                item { Text("还没有自定义食物。点右下角加号，对着包装营养表填写。", color = MaterialTheme.colorScheme.outline) }
            }
            items(state.custom, key = { it.id }) { food ->
                AppCard {
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text(food.name, style = MaterialTheme.typography.titleSmall)
                            Text("${food.per100g.energyKcal.pretty(0)} kcal / 100g", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { vm.delete(food.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "删除")
                        }
                    }
                }
            }
            item { Text("内置食材", style = MaterialTheme.typography.titleMedium) }
            items(state.catalog, key = { it.id }) { food ->
                AppCard {
                    Text(food.name, style = MaterialTheme.typography.titleSmall)
                    Text("${food.category} · ${food.per100g.energyKcal.pretty(0)} kcal / 100g", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    if (adding) {
        PackagedFoodDialog(
            onDismiss = { adding = false },
            onSave = { name, nutrition, serving ->
                vm.savePackaged(name, nutrition, serving) { adding = false }
            },
        )
    }
}

@Composable
private fun PackagedFoodDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, nutrition: Nutrition, servingGrams: Double?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var basis100 by remember { mutableStateOf(true) }
    var serving by remember { mutableStateOf("100") }
    var energy by remember { mutableStateOf("") }
    var energyKj by remember { mutableStateOf(false) }
    var protein by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var carb by remember { mutableStateOf("") }
    var sugar by remember { mutableStateOf("") }
    var fiber by remember { mutableStateOf("") }
    var sodium by remember { mutableStateOf("") }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("包装营养表") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("食物名称") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = basis100, onClick = { basis100 = true }, label = { Text("每100克") })
                    FilterChip(selected = !basis100, onClick = { basis100 = false }, label = { Text("每份") })
                    FilterChip(selected = !energyKj, onClick = { energyKj = false }, label = { Text("kcal") })
                    FilterChip(selected = energyKj, onClick = { energyKj = true }, label = { Text("kJ") })
                }
                if (!basis100) {
                    DecimalField("每份重量 g", serving) { serving = it }
                }
                DecimalField(if (energyKj) "能量 kJ" else "能量 kcal", energy) { energy = it }
                DecimalField("蛋白质 g", protein) { protein = it }
                DecimalField("脂肪 g", fat) { fat = it }
                DecimalField("碳水化合物 g", carb) { carb = it }
                DecimalField("糖 g（可选）", sugar) { sugar = it }
                DecimalField("纤维 g（可选）", fiber) { fiber = it }
                DecimalField("钠 mg（可选）", sodium) { sodium = it }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && energy.toDoubleOrNull() != null,
                onClick = {
                    val basisGrams = if (basis100) 100.0 else serving.toDoubleOrNull() ?: 100.0
                    var kcal = energy.toDoubleOrNull() ?: 0.0
                    if (energyKj) kcal /= 4.184
                    val scale = 100.0 / basisGrams.coerceAtLeast(1.0)
                    val n = Nutrition(
                        energyKcal = kcal * scale,
                        proteinG = (protein.toDoubleOrNull() ?: 0.0) * scale,
                        fatG = (fat.toDoubleOrNull() ?: 0.0) * scale,
                        carbG = (carb.toDoubleOrNull() ?: 0.0) * scale,
                        sugarG = (sugar.toDoubleOrNull() ?: 0.0) * scale,
                        fiberG = (fiber.toDoubleOrNull() ?: 0.0) * scale,
                        sodiumMg = (sodium.toDoubleOrNull() ?: 0.0) * scale,
                    )
                    onSave(name.trim(), n, serving.toDoubleOrNull())
                },
            ) { Text("保存到食物库") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun DecimalField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) onChange(it) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}
