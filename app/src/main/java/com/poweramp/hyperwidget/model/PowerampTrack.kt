package com.poweramp.hyperwidget.model

data class PowerampTrack(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val trackNumber: Int = 0,
    val totalTracks: Int = 0,
    val posInList: Int = 0,
    val listSize: Int = 0,
    val durationSec: Int = 0,
    val isPlaying: Boolean = false,
    val trackId: Long = -1L,
    val updatedAt: Long = 0L
) {
    val hasData: Boolean
        get() = title.isNotBlank() || artist.isNotBlank() || album.isNotBlank()

    fun formattedTrackNumber(style: TrackNumberStyle): String {
        val num = when {
            trackNumber > 0 -> trackNumber
            posInList >= 0 && listSize > 0 -> posInList + 1
            else -> 0
        }
        if (num <= 0) return ""
        val total = when {
            totalTracks > 0 -> totalTracks
            listSize > 0 -> listSize
            else -> 0
        }
        return when (style) {
            TrackNumberStyle.HASH -> String.format("#%02d", num)
            TrackNumberStyle.TRACK_TOTAL -> if (total > 0) "Track $num/$total" else "Track $num"
            TrackNumberStyle.SIMPLE -> String.format("%02d", num)
        }
    }
}
