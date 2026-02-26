package com.example.catchup
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName="shows")
data class ShowEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val image: String?,
    val nextEpisode: String?,

    val nextEpDate: String?,
    val nextEpTime: String?,
    val nextEpSeason: Int?,
    val nextEpNumber: Int?,
    val nextEpName: String?
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val showId: Int,
    val remindBefore: Int = 60,
    val notified: Boolean = false
)


