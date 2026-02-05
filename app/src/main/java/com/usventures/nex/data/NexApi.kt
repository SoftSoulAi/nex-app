package com.usventures.nex.data

import com.usventures.nex.data.models.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface NexApi {
    @POST("auth/bootstrap")
    suspend fun bootstrap(): Response<UserState>

    @POST("nex/interact")
    suspend fun interact(@Body request: InteractionRequest): Response<ResponseBody>

    @GET("memory")
    suspend fun getMemories(): Response<MemoryListResponse>

    @POST("memory")
    suspend fun createMemory(@Body request: CreateMemoryRequest): Response<ResponseBody>

    @GET("memory/{memory_id}")
    suspend fun getMemory(@Path("memory_id") memoryId: String): Response<MemoryItem>

    @PUT("memory/{memory_id}")
    suspend fun updateMemory(@Path("memory_id") memoryId: String, @Body request: UpdateMemoryRequest): Response<ResponseBody>

    @DELETE("memory/{memory_id}")
    suspend fun deleteMemory(@Path("memory_id") memoryId: String): Response<ResponseBody>

    @GET("subscription/status")
    suspend fun getSubscriptionStatus(): Response<SubscriptionStatusResponse>
}
