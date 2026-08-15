package com.healthyfood.app.ui.restaurant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RestaurantScreen(
    onBack: () -> Unit,
    vm: RestaurantViewModel = viewModel(factory = RestaurantViewModel.factory()),
) {
    val form by vm.form.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("餐馆开饭") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "返回") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("先点一个预设，再按实际微调。待入账食材会一并记入。", style = MaterialTheme.typography.bodyMedium)
            Text("常见套餐", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.presets.forEach { preset ->
                    FilterChip(
                        selected = form.selectedPresetId == preset.id,
                        onClick = { vm.selectPreset(preset) },
                        label = { Text(preset.title) },
                    )
                }
            }
            form.selectedPresetId?.let { id ->
                vm.presets.find { it.id == id }?.let { p ->
                    Text(p.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
            OutlinedTextField(
                value = form.name,
                onValueChange = { vm.update { copy(name = it) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("店名或菜名（可选）") },
            )
            NumberBox("大概能量 kcal", form.energy) { vm.update { copy(energy = it) } }
            NumberBox("蛋白质 g（可选）", form.protein) { vm.update { copy(protein = it) } }
            NumberBox("脂肪 g（可选）", form.fat) { vm.update { copy(fat = it) } }
            NumberBox("碳水 g（可选）", form.carb) { vm.update { copy(carb = it) } }
            Button(
                onClick = { vm.save(onBack) },
                enabled = form.energy.toDoubleOrNull() != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("开饭并记账") }
        }
    }
}

@Composable
private fun NumberBox(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) onChange(it) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}
