package com.slowdive.auth.api

import com.slowdive.auth.domain.request.AuthenticationRequest
import com.slowdive.auth.domain.request.RegistrationRequest
import com.slowdive.auth.domain.response.AuthenticationResponse
import com.slowdive.auth.domain.response.RegistrationResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthenticationApi {

    @POST("/api/v1/auth/register")
    suspend fun signUp(
        @Body request: RegistrationRequest
    ): RegistrationResponse

    @POST("/api/v1/auth/authenticate")
    suspend fun authenticate(
        @Body request: AuthenticationRequest
    ): AuthenticationResponse
}