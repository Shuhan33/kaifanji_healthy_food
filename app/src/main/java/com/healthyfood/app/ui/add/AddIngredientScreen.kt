package com.healthyfood.app.ui.add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.healthyfood.app.domain.FoodItem
import com.healthyfood.app.domain.ResolvedIngredient
import com.healthyfood.app.ui.components.AppCard
import com.healthyfood.app.ui.components.GramChips
import com.healthyfood.app.ui.pretty
import com.healthyfood.app.ui.summaryLine

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddIngredientScreen(
    onBack: () -> Unit,
    vm: AddIngredientViewModel = viewModel(factory = AddIngredientViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<FoodItem?>(null) }
    var picking by remember { mutableStateOf<ResolvedIngredient?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("记食材") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.pending.isNotEmpty()) {
                Text(
                    "待入账 ${state.pending.size} 样，开饭时会全部计入这一餐",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("常用", "文字").forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = state.tab == index,
                        onClick = { vm.setTab(index) },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                    ) { Text(label) }
                }
            }
            if (state.tab == 0) {
                Text("点食材后选克数，会先放进待入账。", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.frequent.forEach { food ->
                        FilterChip(selected = false, onClick = { selected = food }, label = { Text(food.name) })
                    }
                }
            } else {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = vm::onInput,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    label = { Text("直接输入") },
                    placeholder = { Text("例如：土豆250g 鸡蛋2个") },
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    items(state.preview, key = { it.parsed.raw + it.displayName }) { item ->
                        AppCard(Modifier.clickable { picking = item }) {
                            Text(item.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("${item.parsed.raw} → ${item.grams.pretty(0)} g", style = MaterialTheme.typography.bodySmall)
                            if (item.unmatched) Text("未匹配，点这里选择或按营养表添加", color = MaterialTheme.colorScheme.secondary)
                            else Text(item.nutrition.summaryLine(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Button(
                    onClick = { vm.saveText(onBack) },
                    enabled = state.preview.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("放入待入账") }
            }
        }
    }

    selected?.let { food ->
        ModalBottomSheet(onDismissRequest = { selected = null }, sheetState = rememberModalBottomSheetState()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(food.name, style = MaterialTheme.typography.titleMedium)
                Text("${food.per100g.energyKcal.pretty(0)} kcal / 100g", style = MaterialTheme.typography.bodySmall)
                GramChips(food) { qty, unit ->
                    vm.addFrequent(food, qty, unit)
                    selected = null
                }
            }
        }
    }

    picking?.let { current ->
        MatchFoodSheet(
            query = current.parsed.name,
            foods = state.foods,
            onDismiss = { picking = null },
            onPick = {
                vm.overrideFood(current.parsed.raw, it)
                picking = null
            },
            onCreate = {
                vm.addCustomFood(it)
                vm.overrideFood(current.parsed.raw, it)
                picking = null
            },
        )
    }
}

@Composable
private fun MatchFoodSheet(
    query: String,
    foods: List<FoodItem>,
    onDismiss: () -> Unit,
    onPick: (FoodItem) -> Unit,
    onCreate: (FoodItem) -> Unit,
) {
    var search by remember { mutableStateOf(query) }
    var kcal by remember { mutableStateOf("100") }
    var protein by remember { mutableStateOf("5") }
    var fat by remember { mutableStateOf("2") }
    var carb by remember { mutableStateOf("15") }
    val filtered = remember(search, foods) {
        val q = search.trim()
        foods.filter { it.name.contains(q) || it.aliases.any { alias -> alias.contains(q) } }.take(30)
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("匹配「$query」") },
        text = {
            Column {
                OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("搜索") }, modifier = Modifier.fillMaxWidth())
                filtered.take(8).forEach { food ->
                    Text(
                        "${food.name}  ${food.per100g.energyKcal.pretty(0)} kcal/100g",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(food) }
                            .padding(vertical = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        FoodItem(
                            id = "custom_${System.currentTimeMillis()}",
                            name = search.trim().ifEmpty { query },
                            aliases = emptyList(),
                            category = "包装食品",
                            per100g = com.healthyfood.app.domain.Nutrition(
                                energyKcal = kcal.toDoubleOrNull() ?: 0.0,
                                proteinG = protein.toDoubleOrNull() ?: 0.0,
                                fatG = fat.toDoubleOrNull() ?: 0.0,
                                carbG = carb.toDoubleOrNull() ?: 0.0,
                            ),
                            isCustom = true,
                        ),
                    )
                },
            ) { Text("按搜索名加入") }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
