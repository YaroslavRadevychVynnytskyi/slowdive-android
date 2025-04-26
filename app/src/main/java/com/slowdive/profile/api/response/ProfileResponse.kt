package com.slowdive.profile.api.response

data class ProfileResponse(
    val username: String,
    val email: String,
    val favouriteGenres: List<String>,
    val favouriteArtists: List<String>
) 