/**
 * PlaceholderScreen
 *
 * Temporary screen for Quest, Ranking, Inventory.
 * Displays simple mock text until real functionality is added.
 */

package com.seastride.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$title Screen (Coming Soon)",
            style = MaterialTheme.typography.headlineMedium
        )
    }
}
