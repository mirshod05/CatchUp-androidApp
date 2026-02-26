package com.example.catchup
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ShowDao {
    @Insert(onConflict= OnConflictStrategy.REPLACE)
    suspend fun insertShow(show: ShowEntity): Long

    @Query("DELETE FROM shows WHERE id = :showId")
    suspend fun deleteShow(showId: Int): Int

    @Query("SELECT * FROM shows")
    fun getAllShows(): kotlinx.coroutines.flow.Flow<List<ShowEntity>>

    @Query("SELECT * FROM shows WHERE id= :id")
    suspend fun getShowById(id: Int): ShowEntity?

    @Query("SELECT * FROM shows WHERE nextEpDate = :date")
    suspend fun getEpisodeToday(date: String): List <ShowEntity>
}