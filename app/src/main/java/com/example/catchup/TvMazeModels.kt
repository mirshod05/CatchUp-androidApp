package com.example.catchup

import com.google.gson.annotations.SerializedName
data class Episode (
    val season: Int,
    val number: Int,
    val name: String,
    val airdate: String,
    val airstamp: String
)

data class TvImage (
    val medium: String?
)

data class Show (
    val id: Int,
    val name: String,
    val image: TvImage?
)

data class SearchResult (
    val show: Show,
    val score: Double
)

data class ShowWithNextEpisode(
    @SerializedName("_embedded") val embedded: EmbeddedData?
)

data class EmbeddedData(
    val nextepisode: Episode?
)

