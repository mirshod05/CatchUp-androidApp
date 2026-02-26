package com.example.catchup

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

class MainViewModel(private val repo: TvRepository): ViewModel() {
    var showsList by mutableStateOf<List<ShowEntity>>(emptyList())
        private set
    var searchResults by mutableStateOf<List<Show>>(emptyList())

    var updateMessages by mutableStateOf<List<String>>(emptyList())
        private set
    var isChecking by mutableStateOf(false)
        private set

    var episodeMessage by mutableStateOf<String?>(null)
        private set

    fun checkUpdates() {
        viewModelScope.launch{
            isChecking = true
            val results = repo.checkForNewEpisodes()
            updateMessages = results
            isChecking = false
        }
    }

    fun clearMessages() {
        updateMessages = emptyList()
    }


    init {loadShows()}
    fun loadShows() {
        viewModelScope.launch {
            repo.allFollowedShows.collect { newList ->
                showsList = newList
            }
        }
    }

    fun followShow(name: String) {
        viewModelScope.launch {
            repo.addShowByName(name)
        }
    }

    fun unfollowShow(id: Int) {
        viewModelScope.launch {
            repo.removeShowById(id)
        }
    }

    fun searchForShow(query: String) {
        viewModelScope.launch {
            searchResults = repo.searchShows(query)
        }
    }

    fun getEpisodes(showId: Int, onResult: (List<Episode>) -> Unit) {
        viewModelScope.launch{
            val episodes = repo.getEpisodes(showId)
            onResult(episodes)
        }
    }

    fun checkEpisode(show: ShowEntity) {
        viewModelScope.launch {
            try {
                val nextEpResponse = repo.getNextEp(show.id) // fetches /shows/{id}?embed=nextepisode
                val nextEp = nextEpResponse.embedded?.nextepisode

                if (nextEp != null) {
                    val formattedTime = formatAirstamp(nextEp.airstamp)
                    episodeMessage = "Next Episode: S${nextEp.season}E${nextEp.number} ${nextEp.name} airs on ${nextEp.airdate} at $formattedTime"
                    repo.saveNextEpisode(show.id,nextEp.airdate,formattedTime,nextEp.season, nextEp.number, nextEp.name)
                } else {
                    // No upcoming episode → show last episode
                    val episodes = repo.getEpisodes(show.id)
                    if (episodes.isNotEmpty()) {
                        val lastEp = episodes.maxByOrNull { it.airdate }!!
                        episodeMessage = "Show Completed. Last episode: S${lastEp.season}E${lastEp.number} ${lastEp.name} on ${lastEp.airdate}"
                    } else {
                        episodeMessage = "No episode data available."
                    }
                }
            } catch (e: Exception) {
                episodeMessage = "Error fetching episode info."
            }
        }
    }

    fun clearEpisodeMessage() {
        episodeMessage = null
    }

}