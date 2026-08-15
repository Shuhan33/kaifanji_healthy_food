package com.healthyfood.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.healthyfood.app.domain.FoodItem

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) },
    )
}

@Composable
fun GramChips(food: FoodItem, onPick: (quantity: Double, unit: String) -> Unit) {
    val grams = listOf(50, 100, 150, 200)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("选择份量", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            grams.forEach { g ->
                FilterChip(selected = false, onClick = { onPick(g.toDouble(), "g") }, label = { Text("${g}g") })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (food.pieceGrams != null) {
                FilterChip(selected = false, onClick = { onPick(1.0, "个") }, label = { Text("1个") })
            }
            if (food.bowlGrams != null || food.pieceGrams != null) {
                FilterChip(selected = false, onClick = { onPick(1.0, "份") }, label = { Text("1份") })
            }
            FilterChip(selected = false, onClick = { onPick(1.0, "碗") }, label = { Text("1碗") })
        }
    }
}
