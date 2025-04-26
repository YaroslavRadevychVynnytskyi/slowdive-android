package com.slowdive.auth.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import android.util.Log

object RetrofitClient {
    private const val BASE_URL = "http://10.0.2.2:8080"
    //private const val BASE_URL = "http://192.168.0.115:8080"
    private const val TAG = "RetrofitClient"

    // For physical devices, replace with your computer's actual IP address 
    // Example: "http://192.168.1.100:8080"

    private val httpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor { message ->
            Log.d(TAG, message)
        }.apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Log.d(TAG, "Initializing Retrofit with base URL: $BASE_URL")
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authenticationApi: AuthenticationApi by lazy {
        retrofit.create(AuthenticationApi::class.java)
    }
}