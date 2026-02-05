package com.usventures.nex.data

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "https://api.nex.umashriventures.co/"

    private val authInterceptor = Interceptor { chain ->
        val user = FirebaseAuth.getInstance().currentUser
        val requestBuilder = chain.request().newBuilder()
        
        // Synchronously get token (Note: blocked thread, but OkHttp Dispatcher handles this well enough usually, 
        // ideally we pre-fetch but for interceptor this is standard pattern if careful)
        // However, blocking in interceptor can be tricky. 
        // We will try a runBlocking approach or similar if needed. 
        // Actually, for simplicity in prototype, we might skip complex token refresh logic 
        // and just hope the token is valid or accept a slight delay.
        // A better way is strictly using runBlocking or a TokenProvider.
        
        // Since we are in a background thread of OkHttp:
        val tokenTask = user?.getIdToken(false)
        val token = try {
             com.google.android.gms.tasks.Tasks.await(tokenTask!!)
        } catch (e: Exception) {
            null
        }

        if (token?.token != null) {
            requestBuilder.addHeader("Authorization", "Bearer ${token.token}")
        }

        chain.proceed(requestBuilder.build())
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .addInterceptor(authInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val api: NexApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NexApi::class.java)
    }
}
