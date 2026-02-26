package com.example.catchup

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TvMazeApi {
    @GET("/search/shows")

    suspend fun searchShows(
        @Query("q") query: String
    ) : List<SearchResult>

    @GET("/shows/{id}/episodes")
    suspend fun getLastEpisode(@Path("id") showId: Int)
     : List<Episode>

    @GET("/shows/{id}")
    suspend fun getNextEpisode(@Path("id") showId: Int, @Query("embed") embed: String="nextepisode")
    : ShowWithNextEpisode


}