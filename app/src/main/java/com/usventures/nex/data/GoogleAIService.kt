package com.usventures.nex.data

import android.content.Context
import android.net.Uri
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.TextPart
import com.google.ai.client.generativeai.type.content
import java.io.File

object GoogleAIService {
    private const val API_KEY = "AIzaSyDw7m2HTL8fTk4I0M6zWhvOL7oRGllJPiw"
    
    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = API_KEY
        )
    }
    
    suspend fun generateResponse(prompt: String): String {
        return try {
            val response = generativeModel.generateContent(prompt)
            
            // Extract text from response parts
            val textBuilder = StringBuilder()
            response.candidates.forEach { candidate ->
                candidate.content.parts.forEach { part ->
                    when (part) {
                        is TextPart -> textBuilder.append(part.text)
                        else -> textBuilder.append(part.toString())
                    }
                }
            }
            
            val result = textBuilder.toString().trim()
            result.ifEmpty { "Sorry, I couldn't generate a response." }
                
        } catch (e: Exception) {
            e.printStackTrace()
            "Error: ${e.localizedMessage ?: "Failed to connect to Google AI"}"
        }
    }
    
    suspend fun generateResponseWithMedia(
        prompt: String,
        context: Context,
        mediaUri: Uri,
        mimeType: String
    ): String {
        return try {
            val inputStream = context.contentResolver.openInputStream(mediaUri)
            val bytes = inputStream?.readBytes()
            inputStream?.close()
            
            if (bytes == null) {
                return "Error: Could not read file"
            }
            
            // Prepare the content based on media type
            val response = when {
                mimeType.startsWith("image/") -> {
                    // Convert ByteArray to Bitmap for images
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bitmap == null) {
                        return "Error: Could not decode image"
                    }
                    generativeModel.generateContent(
                        content {
                            text(prompt)
                            image(bitmap)
                        }
                    )
                }
                mimeType.startsWith("video/") || mimeType.startsWith("audio/") -> {
                    generativeModel.generateContent(
                        content {
                            text(prompt)
                            blob(mimeType, bytes)
                        }
                    )
                }
                else -> {
                    return "Error: Unsupported media type"
                }
            }
            
            // Extract text from response
            val textBuilder = StringBuilder()
            response.candidates.forEach { candidate ->
                candidate.content.parts.forEach { part ->
                    when (part) {
                        is TextPart -> textBuilder.append(part.text)
                        else -> textBuilder.append(part.toString())
                    }
                }
            }
            
            val result = textBuilder.toString().trim()
            result.ifEmpty { "Sorry, I couldn't generate a response." }
            
        } catch (e: Exception) {
            e.printStackTrace()
            "Error: ${e.localizedMessage ?: "Failed to process media"}"
        }
    }
}
