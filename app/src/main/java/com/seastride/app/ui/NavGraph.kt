/**
 * SeaNav (Navigation Graph)
 *
 * Handles navigation between screens:
 * Front -> Menu -> Map -> Settings -> Quest -> Ranking -> Inventory -> PlayerStats -> Credits
 */
package com.seastride.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun SeaNav(onToggleDarkMode: (Boolean) -> Unit) {
    val navController = rememberNavController()
    val context = LocalContext.current

    // Read preference: should we show the front page (intro)?
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val showFrontPage = prefs.getBoolean("show_intro", true)

    // Start destination based on preference
    val startDestination = if (showFrontPage) "front" else "menu"

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // --- Front Page ---
        composable("front") {
            FrontPageScreen(
                onStart = {
                    navController.navigate("menu") {
                        popUpTo("front") { inclusive = true } // clear intro from backstack
                    }
                }
            )
        }

        // --- Main Menu ---
        composable("menu") {
            MenuScreen(
                onStart = { navController.navigate("map") },
                onSettings = { navController.navigate("settings") },
                onQuest = { navController.navigate("quest") },
                onRanking = { navController.navigate("ranking") },
                onInventory = { navController.navigate("inventory") },
                onPlayerStats = { navController.navigate("playerstats") }
            )
        }

        // --- Map / Gameplay ---
        composable("map") { MapScreen() }

        // --- Settings ---
        composable("settings") {
            SettingsScreen(
                onToggleDarkMode = onToggleDarkMode,
                onOpenCredits = { navController.navigate("credit") },
                onOpenEventHistory = { navController.navigate("eventHistory") },
                onOpenAchievements = { navController.navigate("achievements") }
            )
        }

        // --- Quests / Ranking / Inventory / Player Stats ---
        composable("quest") { QuestScreen() }
        composable("ranking") { LeaderboardScreen() }
        composable("inventory") { InventoryScreen() }
        composable("playerstats") { PlayerStatsScreen() }

        // --- Event History ---
        composable("eventHistory") { EventHistoryScreen() }

        // --- Achievements / Trophies ---
        composable("achievements") { AchievementsScreen() }

        // --- Credits ---
        composable("credit") {
            CreditScreen(onBack = { navController.popBackStack() })
        }
    }
}
