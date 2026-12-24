package com.recordmusic.app.data

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val dateAddedSec: Long = 0L,
    val trackNumber: Int = 0,
    val isDemo: Boolean = false,
    val demoPaletteIndex: Int = 0
)

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val songs: List<Song>,
    val isDemo: Boolean = false,
    val demoPaletteIndex: Int = 0
) {
    val songCount: Int get() = songs.size
    val totalDurationMs: Long get() = songs.sumOf { it.durationMs }
}

data class UserPlaylist(
    val id: String,
    val name: String,
    val songIds: List<Long>
)

enum class RepeatModeState(val label: String) {
    OFF("リピートOFF"),
    ALL("全曲リピート"),
    ONE("1曲リピート")
}

enum class SortOrder(val label: String) {
    TITLE("タイトル順"),
    ARTIST("アーティスト順"),
    DATE_ADDED("追加日順"),
    DURATION("再生時間順")
}

enum class VinylStyle(val label: String) {
    CLASSIC("クラシック盤"),
    PICTURE("ピクチャー盤")
}

enum class EqPreset(val id: String, val label: String) {
    FLAT("flat", "フラット"),
    WARM_VINYL("warm_vinyl", "ウォーム・レコード"),
    BASS_BOOST("bass_boost", "ベース強調"),
    VOCAL("vocal", "ボーカル"),
    ROCK("rock", "ロック"),
    JAZZ("jazz", "ジャズ")
}

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("OFF", null),
    MIN_15("15分", 15),
    MIN_30("30分", 30),
    MIN_60("60分", 60),
    END_OF_TRACK("この曲で停止", -1)
}

enum class MainDestination(val label: String) {
    PLAYER("プレイヤー"),
    SONGS("曲"),
    ALBUMS("アルバム"),
    PLAYLISTS("リスト")
}

object DemoCatalog {
    val songs: List<Song> = listOf(
        Song(
            id = -101L,
            title = "Midnight Needle (Sample)",
            artist = "The Warm Grooves",
            album = "After Hours LP",
            albumId = -1L,
            durationMs = 224_000L,
            contentUri = Uri.EMPTY,
            trackNumber = 1,
            isDemo = true,
            demoPaletteIndex = 0
        ),
        Song(
            id = -102L,
            title = "Rainy Kissaten (Sample)",
            artist = "Sato Quartet",
            album = "Amber Coffee Sessions",
            albumId = -2L,
            durationMs = 268_000L,
            contentUri = Uri.EMPTY,
            trackNumber = 1,
            isDemo = true,
            demoPaletteIndex = 1
        ),
        Song(
            id = -103L,
            title = "Bayshore Dusk 1984 (Sample)",
            artist = "Harbor Drive",
            album = "Neon Vinyl Collection",
            albumId = -3L,
            durationMs = 245_000L,
            contentUri = Uri.EMPTY,
            trackNumber = 1,
            isDemo = true,
            demoPaletteIndex = 2
        )
    )
}
