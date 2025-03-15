package com.slowdive.auth.domain.response

data class AuthenticationResponse(
    val accessToken: String,
    val username: String
)
