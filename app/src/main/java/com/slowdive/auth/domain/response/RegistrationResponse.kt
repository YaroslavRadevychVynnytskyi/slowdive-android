package com.slowdive.auth.domain.response

import java.util.UUID

data class RegistrationResponse(
    val id: UUID,
    val username: String,
    val email: String
)
