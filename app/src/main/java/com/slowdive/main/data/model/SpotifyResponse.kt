package com.slowdive.main.data.model

data class SpotifyResponse(
    val tracks: List<Track>
)

data class Track(
    val id: String,
    val name: String,
    val album: Album,
    val artists: List<Artist>,
    val preview_url: String?
)

data class Album(
    val id: String,
    val name: String,
    val images: List<Image>,
    val release_date: String
)

data class Artist(
    val id: String,
    val name: String
)

data class Image(
    val url: String,
    val height: Int,
    val width: Int
)