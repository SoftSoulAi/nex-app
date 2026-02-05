package com.usventures.nex.data.models

import com.google.gson.annotations.SerializedName

data class InteractionRequest(
    @SerializedName("input") val input: String,
    @SerializedName("conversation_history") val conversationHistory: List<Map<String, Any>>? = null
)

data class UserState(
    @SerializedName("uid") val uid: String,
    @SerializedName("tier") val tier: String,
    @SerializedName("messages_used_today") val messagesUsedToday: Int,
    @SerializedName("daily_limit") val dailyLimit: Any, 
    @SerializedName("memory_used") val memoryUsed: Int,
    @SerializedName("memory_limit") val memoryLimit: Any
)

data class MemoryItem(
    @SerializedName("id") val id: String,
    @SerializedName("content") val content: String,
    @SerializedName("created_at") val createdAt: String
)

data class MemoryListResponse(
    @SerializedName("memory_limit") val memoryLimit: Any,
    @SerializedName("memory_used") val memoryUsed: Int,
    @SerializedName("items") val items: List<MemoryItem>
)

data class CreateMemoryRequest(
    @SerializedName("content") val content: String
)

data class UpdateMemoryRequest(
    @SerializedName("content") val content: String
)

data class SubscriptionStatusResponse(
    @SerializedName("tier") val tier: String,
    @SerializedName("daily_limit") val dailyLimit: Any,
    @SerializedName("memory_limit") val memoryLimit: Any
)
