package com.healthyfood.app.ui.reports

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.healthyfood.app.ui.charts.EnergyBarChart
import com.healthyfood.app.ui.charts.MacroDonut
import com.healthyfood.app.ui.charts.MacroLegend
import com.healthyfood.app.ui.charts.MonthHeatmap
import com.healthyfood.app.ui.components.AppCard
import com.healthyfood.app.ui.insights.DayStatus
import com.healthyfood.app.ui.pretty
import com.healthyfood.app.ui.toShortDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    vm: ReportsViewModel = viewModel(factory = ReportsViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("营养报表") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                actions = {
                    IconButton(onClick = vm::exportCsv) {
                        Icon(Icons.Outlined.Share, contentDescription = "导出 CSV")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = state.period == period,
                            onClick = { vm.setPeriod(period) },
                            label = { Text(period.label) },
                        )
                    }
                }
            }
            item {
                AppCard {
                    Text(state.period.label + "合计", style = MaterialTheme.typography.titleMedium)
                    Text("${state.total.energyKcal.pretty(0)} kcal", style = MaterialTheme.typography.titleLarge)
                    Text("日均 ${state.dailyAverage.pretty(0)} kcal · 记录 ${state.loggedDays} 天")
                    Text("蛋白 ${state.total.proteinG.pretty()}g · 脂肪 ${state.total.fatG.pretty()}g · 碳水 ${state.total.carbG.pretty()}g")
                }
            }
            item {
                AppCard {
                    Text("结构洞察", style = MaterialTheme.typography.titleMedium)
                    state.insights.forEach { Text("· $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
            item {
                AppCard {
                    Text("达标日历", style = MaterialTheme.typography.titleMedium)
                    Text("绿≈达标 · 橙偏高 · 蓝偏低 · 灰无记录", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    GoalCalendar(state.dayStatuses)
                }
            }
            item {
                Card {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        MacroDonut(state.total)
                        MacroLegend(state.total)
                    }
                }
            }
            item {
                AppCard {
                    Text("能量趋势", style = MaterialTheme.typography.titleMedium)
                    EnergyBarChart(state.dailyEnergy)
                }
            }
            if (state.period == ReportPeriod.MONTH) {
                item {
                    AppCard {
                        Text("近30天热量热力", style = MaterialTheme.typography.titleMedium)
                        MonthHeatmap(state.dailyEnergy)
                    }
                }
            }
            item { Text("按日明细", style = MaterialTheme.typography.titleSmall) }
            val dailyRows = state.dailyEnergy.mapNotNull { (date, energy) ->
                val nutrition = state.dailyNutrition[date]
                if (energy > 0 && nutrition != null) Triple(date, energy, nutrition) else null
            }
            items(dailyRows.size) { index ->
                val (date, energy, n) = dailyRows[index]
                AppCard {
                    Text("${date.toShortDate()}  ${energy.pretty(0)} kcal")
                    Text(
                        "蛋白 ${n.proteinG.pretty()}g · 脂肪 ${n.fatG.pretty()}g · 碳水 ${n.carbG.pretty()}g",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalCalendar(days: List<Pair<java.time.LocalDate, DayStatus>>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { (date, status) ->
                    val color = when (status) {
                        DayStatus.EMPTY -> Color(0xFFE7EEE7)
                        DayStatus.UNDER -> Color(0xFF7BA7C9)
                        DayStatus.OK -> Color(0xFF2E7D4F)
                        DayStatus.OVER -> Color(0xFFC46A1B)
                    }
                    Box(Modifier.weight(1f).height(34.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.matchParentSize()) {
                            drawRoundRect(color, cornerRadius = CornerRadius(8.dp.toPx()))
                        }
                        Text(
                            date.dayOfMonth.toString(),
                            fontSize = 11.sp,
                            color = if (status == DayStatus.EMPTY) Color(0xFF4A5C52) else Color.White,
                        )
                    }
                }
                repeat(7 - week.size) { Box(Modifier.weight(1f).height(34.dp)) }
            }
        }
    }
}
