package com.usventures.nex.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.usventures.nex.data.RetrofitClient
import com.usventures.nex.data.models.UserState
import com.usventures.nex.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val scope = rememberCoroutineScope()
    var userState by remember { mutableStateOf<UserState?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    val currentUser = auth.currentUser
    val userEmail = currentUser?.email ?: "user@example.com"
    val userName = currentUser?.displayName ?: "User"
    val initials = userName.take(2).uppercase()

    LaunchedEffect(Unit) {
        scope.launch {
            try {
                // Use bootstrap to get full stats
                val response = RetrofitClient.api.bootstrap()
                if (response.isSuccessful) {
                    userState = response.body()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    fun openLink(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }

    fun resetPassword() {
        if (userEmail.isNotEmpty()) {
            auth.sendPasswordResetEmail(userEmail)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(context, "Password reset email sent.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp) // Space for BottomNav
                .verticalScroll(rememberScrollState())
        ) {
            SmallTopAppBar(
                title = { Text("Profile", fontWeight = FontWeight.Bold, color = NeonPurple) },
                colors = TopAppBarDefaults.smallTopAppBarColors(containerColor = DeepSpaceBlue)
            )

            Column(modifier = Modifier.padding(16.dp)) {
                
                // 1. User Header Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(
                                    Brush.linearGradient(listOf(NeonPurple, ElectricBlue)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initials, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = CyberBlack)
                        }
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        Column {
                            Text(userName, style = MaterialTheme.typography.titleLarge, color = StarlightWhite, fontWeight = FontWeight.Bold)
                            Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite.copy(alpha=0.7f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Current Tier
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("Current Tier", style = MaterialTheme.typography.labelMedium, color = StarlightWhite.copy(alpha=0.7f))
                            Text(userState?.tier ?: "Loading...", style = MaterialTheme.typography.titleLarge, color = NeonPurple, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 3. Usage Statistics
                Text("Usage Statistics", style = MaterialTheme.typography.titleMedium, color = StarlightWhite, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                
                Card(
                     colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                     shape = RoundedCornerShape(16.dp),
                     modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        StatRow(Icons.Default.Person, "Name", userName)
                        StatRow(Icons.Default.Email, "Email", userEmail)
                        
                        val dailyLimit = userState?.dailyLimit?.toString() ?: "Loading..."
                        val msgsUsed = userState?.messagesUsedToday?.toString() ?: "..."
                        StatRow(Icons.Default.Message, "Daily Limit", "$msgsUsed / $dailyLimit requests")

                        val memLimit = userState?.memoryLimit?.toString()?.toDoubleOrNull() ?: 2048.0
                        val memUsed = userState?.memoryUsed?.toDouble() ?: 0.0
                        val memProgress = (memUsed / memLimit).toFloat().coerceIn(0f, 1f)
                        
                        // Memory Section
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Storage, contentDescription = null, tint = StarlightWhite.copy(alpha=0.7f), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Memory Used", style = MaterialTheme.typography.labelMedium, color = StarlightWhite.copy(alpha=0.7f))
                                Text("${memUsed.toInt()} MB / ${memLimit.toInt()} MB", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = memProgress,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = NeonPurple,
                                    trackColor = CyberBlack
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 4. Chat History
                Card(
                     colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                     shape = RoundedCornerShape(16.dp),
                     modifier = Modifier.fillMaxWidth()
                ) {
                    var showChatHistory by remember { mutableStateOf(false) }

                    if (showChatHistory) {
                        AlertDialog(
                            onDismissRequest = { showChatHistory = false },
                            title = { Text("Chat History", color = StarlightWhite) },
                            text = {
                                Column {
                                    Text(
                                        "Chat history is maintained locally during your session. To view past conversations, check the Chat tab.",
                                        color = StarlightWhite.copy(alpha=0.8f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "Note: NEX maintains conversation context automatically during interactions.",
                                        color = ElectricBlue,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showChatHistory = false }) {
                                    Text("Close", color = NeonPurple)
                                }
                            },
                            containerColor = DeepSpaceBlue,
                            titleContentColor = NeonPurple,
                            textContentColor = StarlightWhite
                        )
                    }

                    SettingItem(Icons.Default.History, "Chat History") { showChatHistory = true }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Settings
                Card(
                     colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                     shape = RoundedCornerShape(16.dp),
                     modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        var showAccountSettings by remember { mutableStateOf(false) }

                        if (showAccountSettings) {
                            AlertDialog(
                                onDismissRequest = { showAccountSettings = false },
                                title = { Text("Account Settings", color = StarlightWhite) },
                                text = {
                                    Column {
                                        SettingItem(Icons.Default.Edit, "Edit Profile") { 
                                            Toast.makeText(context, "Edit Profile Feature Coming Soon", Toast.LENGTH_SHORT).show() 
                                        }
                                        Divider(color = VoidGrey, thickness = 1.dp)
                                        SettingItem(Icons.Default.LockReset, "Change Password") { resetPassword() }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showAccountSettings = false }) {
                                        Text("Close", color = NeonPurple)
                                    }
                                },
                                containerColor = DeepSpaceBlue,
                                titleContentColor = NeonPurple,
                                textContentColor = StarlightWhite
                            )
                        }

                        SettingItem(Icons.Default.Settings, "Account Settings") { showAccountSettings = true }
                        Divider(color = CyberBlack, thickness = 1.dp)
                        SettingItem(Icons.Default.Delete, "Clear Conversation History") {
                             Toast.makeText(context, "History Cleared (Local)", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 6. Chat Settings
                Card(
                     colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                     shape = RoundedCornerShape(16.dp),
                     modifier = Modifier.fillMaxWidth()
                ) {
                    var showModelSelection by remember { mutableStateOf(false) }
                    var selectedModel by remember { mutableStateOf(com.usventures.nex.utils.ModelPreferences.getSelectedModel(context)) }

                    if (showModelSelection) {
                        AlertDialog(
                            onDismissRequest = { showModelSelection = false },
                            title = { Text("Select AI Model", color = StarlightWhite) },
                            text = {
                                Column {
                                    val models = listOf(
                                        com.usventures.nex.utils.ModelPreferences.MODEL_NEX to "NEX AI",
                                        com.usventures.nex.utils.ModelPreferences.MODEL_GOOGLE to "Google AI"
                                    )
                                    models.forEach { (modelId, modelName) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedModel = modelId
                                                    com.usventures.nex.utils.ModelPreferences.setSelectedModel(context, modelId)
                                                    showModelSelection = false
                                                    Toast.makeText(context, "Model changed to $modelName", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selectedModel == modelId,
                                                onClick = null,
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = NeonPurple,
                                                    unselectedColor = VoidGrey
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(modelName, color = StarlightWhite)
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showModelSelection = false }) {
                                    Text("Close", color = NeonPurple)
                                }
                            },
                            containerColor = DeepSpaceBlue,
                            titleContentColor = NeonPurple,
                            textContentColor = StarlightWhite
                        )
                    }

                    Column {
                        SettingItem(Icons.Default.SmartToy, "Change AI Model") { showModelSelection = true }
                        Divider(color = CyberBlack, thickness =  1.dp)
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Current Model", style = MaterialTheme.typography.labelSmall, color = StarlightWhite.copy(alpha=0.7f))
                                Text(
                                    com.usventures.nex.utils.ModelPreferences.getModelDisplayName(selectedModel),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = NeonPurple,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 4. Follow Us
                Text("Follow Us", style = MaterialTheme.typography.titleMedium, color = StarlightWhite, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                
                Card(
                     colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                     shape = RoundedCornerShape(16.dp),
                     modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingItem(Icons.Default.Language, "Website", onClick = { openLink("https://app.nex.umashroventures.com") })
                        Divider(color = CyberBlack, thickness = 1.dp)
                        SettingItem(Icons.Default.CameraAlt, "Instagram", onClick = { openLink("https://www.instagram.com/thenexapp") })
                        Divider(color = CyberBlack, thickness = 1.dp)
                        // Github
                        SettingItem(Icons.Default.Code, "Github", onClick = { openLink("https://www.github.com/chaursia") })
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 5. Logout
                Button(
                    onClick = {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo("chat_tab") { inclusive = true }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NebulaPink),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Logout", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StatRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = StarlightWhite.copy(alpha=0.7f), modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = StarlightWhite.copy(alpha=0.7f))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
        }
    }
}

@Composable
fun SettingItem(icon: ImageVector, title: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = StarlightWhite, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = StarlightWhite, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = StarlightWhite.copy(alpha=0.5f))
    }
}
