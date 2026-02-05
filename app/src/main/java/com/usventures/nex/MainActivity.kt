package com.usventures.nex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.usventures.nex.ui.screens.WelcomeScreen
import com.usventures.nex.ui.screens.ChatScreen
import com.usventures.nex.ui.screens.LoginScreen
import com.usventures.nex.ui.screens.SignupScreen
import com.usventures.nex.ui.screens.MainScreen
import com.usventures.nex.ui.theme.NEXAITheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NEXAITheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    val currentUser = FirebaseAuth.getInstance().currentUser
                    val startDestination = if (currentUser != null) "main" else "welcome"

                    NavHost(navController = navController, startDestination = startDestination) {
                        composable("welcome") { WelcomeScreen(navController) }
                        composable("login") { LoginScreen(navController) }
                        composable("signup") { SignupScreen(navController) }
                        composable("main") { MainScreen(navController) }
                    }
                }
            }
        }
    }
}
