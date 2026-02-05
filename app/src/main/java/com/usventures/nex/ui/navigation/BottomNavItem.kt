package com.usventures.nex.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Chat : BottomNavItem("chat_tab", "Chat", Icons.Default.Chat)
    object Memory : BottomNavItem("memory_tab", "Memory", Icons.Default.Memory)
    object Profile : BottomNavItem("profile_tab", "Profile", Icons.Default.Person)
}
