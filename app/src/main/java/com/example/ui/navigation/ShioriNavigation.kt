package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.ui.graphics.vector.ImageVector

enum class ShioriTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  STUDY(
    route = "study",
    label = "Study",
    selectedIcon = Icons.Filled.School,
    unselectedIcon = Icons.Outlined.School,
  ),
  READER(
    route = "reader",
    label = "Reader",
    selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
    unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
  ),
  IMMERSION(
    route = "immersion",
    label = "Immersion",
    selectedIcon = Icons.Filled.Headphones,
    unselectedIcon = Icons.Outlined.Headphones,
  ),
  DECK(
    route = "deck",
    label = "Deck",
    selectedIcon = Icons.Filled.Style,
    unselectedIcon = Icons.Outlined.Style,
  ),
  STATS(
    route = "stats",
    label = "Stats",
    selectedIcon = Icons.Filled.BarChart,
    unselectedIcon = Icons.Outlined.BarChart,
  ),
}
