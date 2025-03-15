package com.slowdive.auth.domain.request

data class RegistrationRequest(
    val username: String,
    val email: String,
    val password: String
)
