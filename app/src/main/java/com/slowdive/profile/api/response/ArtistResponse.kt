package com.slowdive.profile.api.response

data class ArtistResponse(
    val content: List<Artist>,
    val pageable: Pageable,
    val totalElements: Int,
    val totalPages: Int,
    val last: Boolean,
    val size: Int,
    val number: Int,
    val sort: Sort,
    val numberOfElements: Int,
    val first: Boolean,
    val empty: Boolean
)

data class Artist(
    val artistId: String,
    val name: String,
    val spotifyId: String,
    val deezerId: String,
    val genres: List<String>
) 