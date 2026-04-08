package com.seastride.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.seastride.app.R

@Composable
fun MenuScreen(
    onStart: () -> Unit,
    onSettings: () -> Unit,
    onQuest: () -> Unit,
    onRanking: () -> Unit,
    onInventory: () -> Unit,
    onPlayerStats: () -> Unit
) {
    // Ocean → sky gradient
    val gradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
            .padding(16.dp)
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Logo + title
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    // Put your logo in res/drawable as ic_seastride_logo.png
                    Image(
                        painter = painterResource(id = R.drawable.ic_seastride_logo),
                        contentDescription = "SeaStride logo",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = "SeaStride",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Choose where to sail next",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start Voyage")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onQuest,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Quests")
                    }
                    Button(
                        onClick = onRanking,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Leaderboard")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onInventory,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Inventory")
                    }
                    Button(
                        onClick = onPlayerStats,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Stats")
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Settings")
                }
            }
        }
    }
}
