package com.healthyfood.app.ui.foods

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.healthyfood.app.ui.components.AppCard
import com.healthyfood.app.ui.pretty

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodLibraryScreen(
    vm: FoodLibraryViewModel = viewModel(factory = FoodLibraryViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            if (draft == null) vm.openAddDialog()
            vm.scanLabel(uri)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("食物库") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = vm::openAddDialog) {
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
                Text(
                    "袋装食品可手填营养表，或选一张清晰照片自动识别（系统相册选择器，无需额外权限）。",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            item {
                OutlinedButton(
                    onClick = {
                        vm.openAddDialog()
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null)
                    Text("  扫描营养表照片", modifier = Modifier.padding(start = 4.dp))
                }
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
                item { Text("还没有自定义食物。", color = MaterialTheme.colorScheme.outline) }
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
            item { Text("内置食材（${state.catalog.size}+）", style = MaterialTheme.typography.titleMedium) }
            items(state.catalog, key = { it.id }) { food ->
                AppCard {
                    Text(food.name, style = MaterialTheme.typography.titleSmall)
                    Text("${food.category} · ${food.per100g.energyKcal.pretty(0)} kcal / 100g", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    draft?.let { d ->
        PackagedFoodDialog(
            draft = d,
            onChange = vm::updateDraft,
            onScan = {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = vm::closeDraft,
            onSave = { vm.saveDraft {} },
        )
    }
}

@Composable
private fun PackagedFoodDialog(
    draft: PackagedDraft,
    onChange: ((PackagedDraft.() -> PackagedDraft) -> Unit),
    onScan: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("包装营养表（每100克）") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                    Text("从照片识别")
                }
                if (draft.message.isNotEmpty()) {
                    Text(draft.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { v -> onChange { copy(name = v) } },
                    label = { Text("食物名称") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !draft.energyKj, onClick = { onChange { copy(energyKj = false) } }, label = { Text("kcal") })
                    FilterChip(selected = draft.energyKj, onClick = { onChange { copy(energyKj = true) } }, label = { Text("kJ") })
                }
                DecimalField(if (draft.energyKj) "能量 kJ/100g" else "能量 kcal/100g", draft.energy) {
                    onChange { copy(energy = it) }
                }
                DecimalField("蛋白质 g", draft.protein) { onChange { copy(protein = it) } }
                DecimalField("脂肪 g", draft.fat) { onChange { copy(fat = it) } }
                DecimalField("碳水化合物 g", draft.carb) { onChange { copy(carb = it) } }
                DecimalField("糖 g（可选）", draft.sugar) { onChange { copy(sugar = it) } }
                DecimalField("纤维 g（可选）", draft.fiber) { onChange { copy(fiber = it) } }
                DecimalField("钠 mg（可选）", draft.sodium) { onChange { copy(sodium = it) } }
            }
        },
        confirmButton = {
            Button(
                enabled = draft.name.isNotBlank() && draft.energy.toDoubleOrNull() != null,
                onClick = onSave,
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
