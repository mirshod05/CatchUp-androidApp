package com.example.catchup
import java.util.*
import com.example.catchup.ShowEntity
import com.example.catchup.TvMazeApi
import com.example.catchup.ShowDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class TvRepository (
    private val tvMazeApi: TvMazeApi,
    private val showDao: ShowDao
) {
    val allFollowedShows = showDao.getAllShows()

    suspend fun addShowByName(name: String): String {
        val list = tvMazeApi.searchShows(name)
        if (list.isEmpty()) {
            return "Not found"
        }

        val show = list[0].show
        val existingShow = showDao.getShowById(show.id)
        if (existingShow != null) {
            return "already added"
        }

        val entity = ShowEntity(
            id = show.id,
            name = show.name,
            image = show.image?.medium,
            nextEpisode = null,
            nextEpDate = null,
            nextEpTime = null,
            nextEpSeason = null,
            nextEpNumber = null,
            nextEpName = null
        )
        showDao.insertShow(entity)
        return "added"
    }

    suspend fun removeShowById(id: Int): String {
        val exists = showDao.getShowById(id)
        if (exists != null) {
            showDao.deleteShow(id)
            return "removed"
        }
        return "not found"
    }

    suspend fun checkForNewEpisodes(): List<String> {
        val followedShows: List<ShowEntity> = showDao.getAllShows().first()
        val updateMessages = mutableListOf<String>()

        for (show in followedShows) {
            val nextEp = tvMazeApi.getNextEpisode(show.id)

            val latestAirdate = nextEp.embedded?.nextepisode?.airdate
            val latestEp = nextEp.embedded?.nextepisode
            if (latestAirdate != null ) {
                if(show.nextEpisode == null || latestAirdate > show.nextEpisode) {
                    val updatedShow = show.copy(
                        nextEpisode = latestAirdate,
                        nextEpDate = latestEp?.airdate,
                        nextEpTime = formatAirstamp(latestEp?.airstamp),
                        nextEpSeason = latestEp?.season,
                        nextEpNumber = latestEp?.number,
                        nextEpName = latestEp?.name
                    )
                    showDao.insertShow(updatedShow)
                    updateMessages.add("New episode found for ${show.name} on $latestAirdate")
                }

            }
        }
        return updateMessages
    }

    suspend fun searchShows(query: String): List<Show> {
        return tvMazeApi.searchShows(query).map {it.show}
    }

    suspend fun getEpisodes(showId: Int): List<Episode> {
        return tvMazeApi.getLastEpisode(showId)
    }

    suspend fun getNextEp(showId: Int): ShowWithNextEpisode {
        return tvMazeApi.getNextEpisode(showId)
    }

    suspend fun saveNextEpisode(showId: Int, date: String?, time: String?, season: Int?, number: Int?, name: String?) {
        val show = showDao.getShowById(showId) ?: return
        val updated = show.copy(
            nextEpDate = date,
            nextEpTime = time,
            nextEpSeason = season,
            nextEpNumber = number,
            nextEpName = name
        )
        showDao.insertShow(updated)
        android.util.Log.d("CATCHUP", "Saved next ep for ${show.name}: $date $time")
    }
}