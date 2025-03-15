package com.slowdive.auth.domain.request

data class AuthenticationRequest(
    val username: String,
    val password: String
)
