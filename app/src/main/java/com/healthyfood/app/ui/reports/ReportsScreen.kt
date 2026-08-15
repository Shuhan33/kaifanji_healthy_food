package com.healthyfood.app.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.healthyfood.app.ui.charts.EnergyBarChart
import com.healthyfood.app.ui.charts.MacroDonut
import com.healthyfood.app.ui.charts.MacroLegend
import com.healthyfood.app.ui.charts.MonthHeatmap
import com.healthyfood.app.ui.pretty
import com.healthyfood.app.ui.toShortDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    vm: ReportsViewModel = viewModel(factory = ReportsViewModel.factory()),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text("营养报表") }) }) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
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
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.period.label + "合计", style = MaterialTheme.typography.titleMedium)
                        Text("${state.total.energyKcal.pretty(0)} kcal")
                        Text("日均 ${state.dailyAverage.pretty(0)} kcal · 记录 ${state.loggedDays} 天")
                        Text(
                            "蛋白 ${state.total.proteinG.pretty()}g · 脂肪 ${state.total.fatG.pretty()}g · 碳水 ${state.total.carbG.pretty()}g",
                        )
                        Text(
                            "糖 ${state.total.sugarG.pretty()}g · 纤维 ${state.total.fiberG.pretty()}g · 钠 ${state.total.sodiumMg.pretty(0)}mg",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
            item {
                Card {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MacroDonut(state.total)
                        MacroLegend(state.total)
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("能量趋势", style = MaterialTheme.typography.titleMedium)
                        EnergyBarChart(state.dailyEnergy)
                    }
                }
            }
            if (state.period == ReportPeriod.MONTH) {
                item {
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("近30天热量热力", style = MaterialTheme.typography.titleMedium)
                            MonthHeatmap(state.dailyEnergy)
                        }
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
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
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
}
