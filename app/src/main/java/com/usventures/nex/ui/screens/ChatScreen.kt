package com.usventures.nex.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import coil.compose.AsyncImage
import com.usventures.nex.data.RetrofitClient
import com.usventures.nex.data.models.InteractionRequest
import com.usventures.nex.ui.navigation.BottomNavItem
import com.usventures.nex.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONObject

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(navController: NavController, bottomNavController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var isLoading by remember { mutableStateOf(false) }
    var messagesUsedToday by remember { mutableStateOf(0) }
    var dailyLimit by remember { mutableStateOf("20") }
    val listState = rememberLazyListState()
    var showAttachmentDialog by remember { mutableStateOf(false) }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMediaType by remember { mutableStateOf("") }
    var selectedMediaName by remember { mutableStateOf("") }

    // Speech Recognition Launcher
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (!spokenText.isNullOrBlank()) {
                input = spokenText
                // Optionally auto-send
                // sendMessage(spokenText)
            }
        }
    }

    fun sendMessageWithMedia(text: String, mediaUri: Uri, mimeType: String) {
        val selectedModel = com.usventures.nex.utils.ModelPreferences.getSelectedModel(context)
        
        if (selectedModel == com.usventures.nex.utils.ModelPreferences.MODEL_NEX) {
            // NEX AI doesn't support media yet
            Toast.makeText(context, "Media support coming soon for NEX AI!", Toast.LENGTH_LONG).show()
            return
        }
        
        val userMsg = ChatMessage(java.util.UUID.randomUUID().toString(), "$text [Attachment: ${mimeType.split("/").first()}]", true)
        messages = messages + userMsg
        input = ""
        
        // Add typing indicator
        val typingId = "typing_${System.currentTimeMillis()}"
        val typingMsg = ChatMessage(typingId, "typing...", false)
        messages = messages + typingMsg
        isLoading = true
        
        scope.launch {
            try {
                val replyText = com.usventures.nex.data.GoogleAIService.generateResponseWithMedia(
                    text, context, mediaUri, mimeType
                )
                
                messages = messages.filter { it.id != typingId }
                val finalReply = if (replyText.isBlank()) "I am listening." else replyText
                messages = messages + ChatMessage(java.util.UUID.randomUUID().toString(), finalReply, false)
            } catch (e: Exception) {
                messages = messages.filter { it.id != typingId }
                messages = messages + ChatMessage(java.util.UUID.randomUUID().toString(), "Error: ${e.message}", false)
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    // File Picker Launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                selectedMediaUri = uri
                val mimeType = context.contentResolver.getType(uri) ?: ""
                selectedMediaType = mimeType
                // Get file name
                val cursor = context.contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            selectedMediaName = it.getString(nameIndex)
                        }
                    }
                }
                // Don't auto-send, just hold the selection
            }
        }
    }

    fun pickImage() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        filePickerLauncher.launch(intent)
    }

    fun pickVideo() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
        filePickerLauncher.launch(intent)
    }

    fun pickAudio() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        filePickerLauncher.launch(intent)
    }

    fun startSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to NEX...")
        }
        try {
            speechRecognizerLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Speech recognition not available", Toast.LENGTH_SHORT).show()
        }
    }

    // Fetch Stats
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val response = RetrofitClient.api.bootstrap()
                if (response.isSuccessful) {
                    messagesUsedToday = response.body()?.messagesUsedToday ?: 0
                    dailyLimit = response.body()?.dailyLimit?.toString() ?: "20"
                }
            } catch (e: Exception) {
                // Ignore error for header stats
            }
        }
    }

    // Auto scroll
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendMessage(text: String = input) {
        // Check if there's media attached
        if (selectedMediaUri != null && selectedMediaType.isNotEmpty()) {
            sendMessageWithMedia(text.ifBlank { "What do you see/hear?" }, selectedMediaUri!!, selectedMediaType)
            // Clear media selection
            selectedMediaUri = null
            selectedMediaType = ""
            selectedMediaName = ""
            return
        }
        
        if (text.isBlank()) return
        val userMsg = ChatMessage(java.util.UUID.randomUUID().toString(), text, true)
        messages = messages + userMsg
        input = "" 
        
        // Add typing indicator
        val typingId = "typing_${System.currentTimeMillis()}"
        val typingMsg = ChatMessage(typingId, "typing...", false)
        messages = messages + typingMsg
        isLoading = true

        scope.launch {
            try {
                // Check selected model
                val selectedModel = com.usventures.nex.utils.ModelPreferences.getSelectedModel(context)
                
                val replyText = if (selectedModel == com.usventures.nex.utils.ModelPreferences.MODEL_GOOGLE) {
                    // Use Google AI
                    com.usventures.nex.data.GoogleAIService.generateResponse(text)
                } else {
                    // Use NEX AI (default)
                    val response = RetrofitClient.api.interact(InteractionRequest(input = text))
                    
                    // Optimistically increment usage
                    messagesUsedToday++

                    if (response.isSuccessful) {
                        val bodyString = response.body()?.string() ?: ""
                        
                        // Try to parse JSON response
                        try {
                            val json = JSONObject(bodyString)
                            when {
                                json.has("response") -> json.getString("response")
                                json.has("message") -> json.getString("message")
                                json.has("content") -> json.getString("content")
                                json.has("text") -> json.getString("text")
                                json.has("reply") -> json.getString("reply")
                                else -> bodyString
                            }
                        } catch (e: Exception) {
                            bodyString
                        }
                    } else {
                        "Error: ${response.code()}"
                    }
                }
                
                // Remove typing indicator and add actual response
                messages = messages.filter { it.id != typingId }
                val finalReply = if (replyText.isBlank()) "I am listening." else replyText
                messages = messages + ChatMessage(java.util.UUID.randomUUID().toString(), finalReply, false)
            } catch (e: Exception) {
                // Remove typing indicator on error
                messages = messages.filter { it.id != typingId }
                messages = messages + ChatMessage(java.util.UUID.randomUUID().toString(), "Connection Error: ${e.message}", false)
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    var showMenu by remember { mutableStateOf(false) }

    // Cyber Background (Gradient)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(CyberBlack, DeepSpaceBlue)
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // New Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Profile Photo (Left)
                AsyncImage(
                    model = "https://img.icons8.com/?size=64&id=g4yImWPgSUpf&format=png",
                    contentDescription = "Profile",
                    modifier = Modifier
                        .size(45.dp)
                        .clip(CircleShape)
                        .border(1.dp, NeonPurple.copy(alpha = 0.5f), CircleShape)
                        .clickable { bottomNavController.navigate(BottomNavItem.Profile.route) }
                )

                // Right Icons (Notifications + Menu)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { /* Notification logic */ },
                        modifier = Modifier
                            .size(40.dp)
                            .background(VoidGrey.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = StarlightWhite)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(40.dp)
                                .background(VoidGrey.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Default.GridView, contentDescription = "Menu", tint = StarlightWhite)
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(DeepSpaceBlue)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Memory", color = StarlightWhite) },
                                leadingIcon = { Icon(Icons.Default.Memory, contentDescription = null, tint = ElectricBlue) },
                                onClick = {
                                    showMenu = false
                                    bottomNavController.navigate(BottomNavItem.Memory.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings", color = StarlightWhite) },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = NebulaPink) },
                                onClick = {
                                    showMenu = false
                                    bottomNavController.navigate(BottomNavItem.Profile.route)
                                }
                            )
                        }
                    }
                }
            }

            // Chat Content
            if (messages.isEmpty()) {
                // Dashboard / Empty State
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Nex Here!\nWelcome back",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = StarlightWhite,
                        lineHeight = 50.sp
                    )

                    Spacer(modifier = Modifier.height(48.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                       /* DashboardCard(
                            title = "AI Text\nWriter",
                            icon = Icons.Default.Edit,
                            color = ElectricBlue,
                            modifier = Modifier.weight(1f),
                            onClick = { input = "Help me write an essay about AI" }
                        )
                        DashboardCard(
                            title = "AI Code\ngenerator",
                            icon = Icons.Default.Image,
                            color = NeonPurple,
                            modifier = Modifier.weight(1f),
                            onClick = { input = "Write a Html code sample" }
                        ) */
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
            } else {
                // Chat List
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(messages) { msg ->
                        ChatBubble(message = msg)
                        Spacer(modifier = Modifier.height(if (msg.isUser) 12.dp else 24.dp))
                    }
                }
            }

            // Redesigned Input Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Text Field with Icons Inside
                Surface(
                    color = CyberBlack.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f).height(56.dp),
                    border = BorderStroke(1.dp, VoidGrey.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showAttachmentDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Attach", tint = StarlightWhite.copy(alpha = 0.6f))
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            if (input.isEmpty()) {
                                Text(
                                    "Ask anything",
                                    color = StarlightWhite.copy(alpha = 0.4f),
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                textStyle = androidx.compose.ui.text.TextStyle(color = StarlightWhite, fontSize = 15.sp),
                                cursorBrush = Brush.verticalGradient(listOf(ElectricBlue, ElectricBlue)),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                            )
                        }

                        IconButton(onClick = { sendMessage() }) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = ElectricBlue)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Large Floating Mic Button
                FloatingActionButton(
                    onClick = { startSpeechRecognition() },
                    containerColor = CyberBlack,
                    contentColor = StarlightWhite,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp).border(1.dp, VoidGrey.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Mic", modifier = Modifier.size(28.dp))
                }
            }
        }

        if (showAttachmentDialog) {
            AlertDialog(
                onDismissRequest = { showAttachmentDialog = false },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AttachmentOption(
                            icon = Icons.Default.Image,
                            color = ElectricBlue,
                            label = "Image",
                            onClick = { pickImage(); showAttachmentDialog = false }
                        )
                        AttachmentOption(
                            icon = Icons.Default.VideoLibrary,
                            color = NeonPurple,
                            label = "Video",
                            onClick = { pickVideo(); showAttachmentDialog = false }
                        )
                        AttachmentOption(
                            icon = Icons.Default.AudioFile,
                            color = NebulaPink,
                            label = "Audio",
                            onClick = { pickAudio(); showAttachmentDialog = false }
                        )
                    }
                },
                confirmButton = {},
                containerColor = DeepSpaceBlue,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.width(300.dp)
            )
        }
    }
}

@Composable
fun DashboardCard(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = VoidGrey.copy(alpha = 0.3f),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.height(180.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(45.dp)
                    .background(DeepSpaceBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(title, color = StarlightWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = StarlightWhite.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun AttachmentOption(
    icon: ImageVector,
    color: Color,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }.padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(color.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = StarlightWhite, fontSize = 12.sp)
    }
}



@Composable
fun ChatBubble(message: ChatMessage) {
    val context = LocalContext.current
    
    if (message.isUser) {
        // User message - show in card on right
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                color = ElectricBlue,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Text(
                    text = message.text,
                    color = CyberBlack,
                    modifier = Modifier.padding(12.dp),
                    fontSize = 16.sp
                )
            }
        }
    } else {
        // AI response - no card, just text with code blocks
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 40.dp) // Leave space on right
        ) {
            // Parse and render message with code blocks
            RenderMarkdownMessage(message.text)
        }
    }
}

@Composable
fun RenderMarkdownMessage(text: String) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    
    // Simple markdown parser for code blocks
    val codeBlockRegex = Regex("```(\\w*)\\n([\\s\\S]*?)```")
    val parts = mutableListOf<MessagePart>()
    var lastIndex = 0
    
    codeBlockRegex.findAll(text).forEach { match ->
        // Add text before code block
        if (match.range.first > lastIndex) {
            parts.add(MessagePart.TextPart(text.substring(lastIndex, match.range.first)))
        }
        // Add code block
        val language = match.groupValues[1].ifEmpty { "code" }
        val code = match.groupValues[2]
        parts.add(MessagePart.CodeBlock(language, code))
        lastIndex = match.range.last + 1
    }
    
    // Add remaining text
    if (lastIndex < text.length) {
        parts.add(MessagePart.TextPart(text.substring(lastIndex)))
    }
    
    // Render all parts
    parts.forEach { part ->
        when (part) {
            is MessagePart.TextPart -> {
                if (part.text.isNotBlank()) {
                    Text(
                        text = part.text.trim(),
                        color = StarlightWhite,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
            is MessagePart.CodeBlock -> {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = CyberBlack,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, VoidGrey)
                ) {
                    Column {
                        // Code header with language and copy button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DeepSpaceBlue)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = part.language,
                                color = ElectricBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(part.code))
                                    Toast.makeText(context, "Code copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = StarlightWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        
                        // Code content
                        SelectionContainer {
                            Text(
                                text = part.code,
                                color = NeonPurple.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                                    .horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

sealed class MessagePart {
    data class TextPart(val text: String) : MessagePart()
    data class CodeBlock(val language: String, val code: String) : MessagePart()
}
