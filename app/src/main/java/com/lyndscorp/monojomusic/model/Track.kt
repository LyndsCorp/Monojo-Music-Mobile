package com.lyndscorp.monojomusic.model

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val fileName: String,
    val mimeType: String,
    val fileSize: Long,
    val dateAdded: Long,
    val artworkFileName: String? = null
)

data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val artworkFileName: String? = null
)
