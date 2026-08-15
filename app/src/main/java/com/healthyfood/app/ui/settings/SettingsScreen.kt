package com.healthyfood.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text("设置") }) }) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("每日目标", style = MaterialTheme.typography.titleMedium)
                        NumberField("能量 kcal", state.energy) { vm.updateGoalEnergy(it) }
                        NumberField("蛋白质 g", state.protein) { vm.updateGoalProtein(it) }
                        NumberField("脂肪 g", state.fat) { vm.updateGoalFat(it) }
                        NumberField("碳水 g", state.carb) { vm.updateGoalCarb(it) }
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("餐次时段", style = MaterialTheme.typography.titleMedium)
                        Text("根据输入时间和小组件「开饭」时间，判断记入当天的早餐/午餐/晚餐/加餐。", style = MaterialTheme.typography.bodySmall)
                        ClockField("早餐开始", state.breakfastStart) { vm.updateWindow { copy(breakfastStart = it) } }
                        ClockField("早餐结束", state.breakfastEnd) { vm.updateWindow { copy(breakfastEnd = it) } }
                        ClockField("午餐开始", state.lunchStart) { vm.updateWindow { copy(lunchStart = it) } }
                        ClockField("午餐结束", state.lunchEnd) { vm.updateWindow { copy(lunchEnd = it) } }
                        ClockField("晚餐开始", state.dinnerStart) { vm.updateWindow { copy(dinnerStart = it) } }
                        ClockField("晚餐结束", state.dinnerEnd) { vm.updateWindow { copy(dinnerEnd = it) } }
                        Text("默认：早餐 05:00-10:00，午餐 10:00-14:30，晚餐 16:30-21:00，其余为加餐。")
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("数据与权限", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "默认本地存储，不强制账号。导出备份为 JSON，可自行存到网盘。营养表照片通过系统相册选择器读取，不申请相册总权限。",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(onClick = vm::exportBackup, modifier = Modifier.fillMaxWidth()) {
                            Text("导出本地备份 JSON")
                        }
                        Button(onClick = vm::clearCache, modifier = Modifier.fillMaxWidth()) {
                            Text("清理临时缓存")
                        }
                        if (state.cacheMessage.isNotEmpty()) {
                            Text(state.cacheMessage, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Button(onClick = vm::save, modifier = Modifier.fillMaxWidth()) {
                    Text("保存设置")
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: Int, onChange: (Int) -> Unit) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { text -> text.toIntOrNull()?.let(onChange) },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}

@Composable
private fun ClockField(label: String, minutes: Int, onChange: (Int) -> Unit) {
    var text by remember(minutes) { mutableStateOf(com.healthyfood.app.ui.minutesToClock(minutes)) }
    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = value
            val parts = value.split(":")
            if (parts.size == 2) {
                val h = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                if (h != null && m != null && h in 0..23 && m in 0..59) onChange(h * 60 + m)
            }
        },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text("HH:mm") },
    )
}
