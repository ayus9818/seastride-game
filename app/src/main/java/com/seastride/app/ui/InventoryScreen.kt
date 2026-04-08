package com.seastride.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seastride.app.data.entities.ItemEntity
import com.seastride.app.viewmodel.MapViewModel

/**
 * InventoryScreen
 *
 * - Uses MapViewModel.inventory
 * - Sort by Name / Quantity
 * - Shows item icons + type categories
 * - "Use" button for fuel items
 */
@Composable
fun InventoryScreen(
    mapVm: MapViewModel = viewModel()
) {
    val inventory by mapVm.inventory.collectAsState()
    val sortByNameState = remember { mutableStateOf(true) }

    // Compute sorted list based on current sort mode
    val sortedInventory: List<ItemEntity> =
        if (sortByNameState.value) {
            inventory.sortedBy { it.name.lowercase() }
        } else {
            inventory.sortedByDescending { it.quantity }
        }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "Inventory",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Your collected items and special loot.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )

            Spacer(Modifier.height(16.dp))

            // Sort controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sort:",
                    style = MaterialTheme.typography.bodyMedium
                )

                val isByName = sortByNameState.value
                val isByQty = !sortByNameState.value

                OutlinedButton(
                    onClick = { sortByNameState.value = true },
                    enabled = !isByName
                ) {
                    Text("Name")
                }
                OutlinedButton(
                    onClick = { sortByNameState.value = false },
                    enabled = !isByQty
                ) {
                    Text("Quantity")
                }
            }

            Spacer(Modifier.height(16.dp))

            if (sortedInventory.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No items yet – explore the sea to collect rewards!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sortedInventory) { item ->
                        InventoryItemRow(
                            item = item,
                            onUseFuel = {
                                if (item.type.lowercase() == "fuel" && item.quantity > 0) {
                                    mapVm.useFuelItem()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun iconForItemType(type: String): String =
    when (type.lowercase()) {
        "fuel" -> "⛽"
        "bonus" -> "🍀"
        "treasure" -> "💰"
        "map" -> "🗺️"
        "relic" -> "🗿"
        else -> "📦"
    }

@Composable
private fun InventoryItemRow(
    item: ItemEntity,
    onUseFuel: () -> Unit
) {
    val icon = iconForItemType(item.type)

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "$icon ${item.name}",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = "Type: ${item.type}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Quantity: ${item.quantity}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (item.type.lowercase() == "fuel" && item.quantity > 0) {
                Button(onClick = onUseFuel) {
                    Text("Use")
                }
            } else {
                Text(
                    text = if (item.quantity > 0) "Passive" else "Empty",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
