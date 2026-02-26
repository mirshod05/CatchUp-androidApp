package com.example.catchup

fun formatAirstamp(airstamp: String?): String? {
    if (airstamp == null) return null
    return try {
        val inputFormat = java.time.OffsetDateTime.parse(airstamp)
        val estZone = java.time.ZoneId.systemDefault()
        val estTime = inputFormat.atZoneSameInstant(estZone)
        val outputFormat = java.time.format.DateTimeFormatter.ofPattern("h:mm a z")
        estTime.format(outputFormat)
    } catch (e: Exception) {
        null
    }
}