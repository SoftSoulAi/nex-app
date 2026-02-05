package com.usventures.nex.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.usventures.nex.ui.navigation.BottomNavItem
import com.usventures.nex.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(rootNavController: NavController) {
    val bottomNavController = rememberNavController()

    NavHost(
        navController = bottomNavController,
        startDestination = BottomNavItem.Chat.route
    ) {
        composable(BottomNavItem.Chat.route) { 
            ChatScreen(rootNavController, bottomNavController) 
        }
        composable(BottomNavItem.Memory.route) { 
            MemoryScreen() 
        }
        composable(BottomNavItem.Profile.route) { 
            ProfileScreen(rootNavController) 
        }
    }
}
