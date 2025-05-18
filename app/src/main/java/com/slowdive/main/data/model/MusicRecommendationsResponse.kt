package com.slowdive.main.data.model

data class MusicRecommendationsResponse(
    val tracks: Map<String, List<String>>
)