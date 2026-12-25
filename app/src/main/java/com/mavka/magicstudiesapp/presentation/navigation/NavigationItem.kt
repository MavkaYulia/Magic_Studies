package com.mavka.magicstudiesapp.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Castle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector

data class NavigationItem(
    val title: String,
    val icon: ImageVector,
    val route: Screen,
)

val navigationItems = listOf(
    NavigationItem(
        title = "Atlas",
        icon = Icons.Outlined.Explore,
        route = Screen.Atlas
    ),
    NavigationItem(
        title = "Paths",
        icon = Icons.Outlined.AutoStories,
        route = Screen.Paths
    ),
    NavigationItem(
        title = "Hall",
        icon = Icons.Outlined.Castle,
        route = Screen.CentralHall
    ),
    NavigationItem(
        title = "Timer",
        icon = Icons.Outlined.Timer,
        route = Screen.Timer
    ),
    NavigationItem(
        title = "Bard",
        icon = Icons.Outlined.MusicNote,
        route = Screen.Music
    ),
)
