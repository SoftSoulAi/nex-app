package com.usventures.nex.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.usventures.nex.data.RetrofitClient
import com.usventures.nex.data.models.CreateMemoryRequest
import com.usventures.nex.data.models.MemoryItem
import com.usventures.nex.data.models.UpdateMemoryRequest
import com.usventures.nex.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var memories by remember { mutableStateOf<List<MemoryItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryItem?>(null) }

    fun loadMemories() {
        scope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.api.getMemories()
                if (response.isSuccessful) {
                    memories = response.body()?.items ?: emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Failed to load memories", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadMemories()
    }

    fun createMemory(content: String) {
        scope.launch {
            try {
                val response = RetrofitClient.api.createMemory(CreateMemoryRequest(content))
                if (response.isSuccessful) {
                    Toast.makeText(context, "Memory created", Toast.LENGTH_SHORT).show()
                    loadMemories()
                    showCreateDialog = false
                } else {
                    Toast.makeText(context, "Failed to create memory", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun updateMemory(id: String, content: String) {
        scope.launch {
            try {
                val response = RetrofitClient.api.updateMemory(id, UpdateMemoryRequest(content))
                if (response.isSuccessful) {
                    Toast.makeText(context, "Memory updated", Toast.LENGTH_SHORT).show()
                    loadMemories()
                    editingMemory = null
                } else {
                    Toast.makeText(context, "Failed to update memory", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun deleteMemory(id: String) {
        scope.launch {
            try {
                val response = RetrofitClient.api.deleteMemory(id)
                if (response.isSuccessful) {
                    Toast.makeText(context, "Memory deleted", Toast.LENGTH_SHORT).show()
                    loadMemories()
                } else {
                    Toast.makeText(context, "Failed to delete memory", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Create Dialog
    if (showCreateDialog) {
        var newContent by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Memory", color = StarlightWhite) },
            text = {
                OutlinedTextField(
                    value = newContent,
                    onValueChange = { newContent = it },
                    label = { Text("Memory Content") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPurple,
                        unfocusedBorderColor = VoidGrey,
                        focusedTextColor = StarlightWhite,
                        unfocusedTextColor = StarlightWhite,
                        cursorColor = ElectricBlue
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { if (newContent.isNotBlank()) createMemory(newContent) }) {
                    Text("Create", color = NeonPurple)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = StarlightWhite.copy(alpha = 0.7f))
                }
            },
            containerColor = DeepSpaceBlue,
            titleContentColor = NeonPurple,
            textContentColor = StarlightWhite
        )
    }

    // Edit Dialog
    editingMemory?.let { memory ->
        var editContent by remember { mutableStateOf(memory.content) }
        AlertDialog(
            onDismissRequest = { editingMemory = null },
            title = { Text("Edit Memory", color = StarlightWhite) },
            text = {
                OutlinedTextField(
                    value = editContent,
                    onValueChange = { editContent = it },
                    label = { Text("Memory Content") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPurple,
                        unfocusedBorderColor = VoidGrey,
                        focusedTextColor = StarlightWhite,
                        unfocusedTextColor = StarlightWhite,
                        cursorColor = ElectricBlue
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { if (editContent.isNotBlank()) updateMemory(memory.id, editContent) }) {
                    Text("Update", color = NeonPurple)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMemory = null }) {
                    Text("Cancel", color = StarlightWhite.copy(alpha = 0.7f))
                }
            },
            containerColor = DeepSpaceBlue,
            titleContentColor = NeonPurple,
            textContentColor = StarlightWhite
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            SmallTopAppBar(
                title = { Text("Memory", fontWeight = FontWeight.Bold, color = NeonPurple) },
                colors = TopAppBarDefaults.smallTopAppBarColors(containerColor = DeepSpaceBlue)
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonPurple)
                }
            } else if (memories.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No memories stored yet.", color = StarlightWhite.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Memory")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(memories) { memory ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DeepSpaceBlue),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(memory.content, color = StarlightWhite)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Created: ${memory.createdAt}", color = ElectricBlue, style = MaterialTheme.typography.labelSmall)
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(onClick = { editingMemory = memory }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = ElectricBlue)
                                    }
                                    IconButton(onClick = { deleteMemory(memory.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NebulaPink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // FAB for creating new memory
        if (!isLoading && memories.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .padding(bottom = 80.dp), // Account for bottom nav
                containerColor = NeonPurple,
                contentColor = CyberBlack
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Memory")
            }
        }
    }
}
