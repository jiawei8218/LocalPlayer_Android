package com.li.localplayer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val treeUri: String,
    val name: String,
    val addedAt: Long
)

@Entity(tableName = "media_items")
data class MediaEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val title: String,
    val treeUri: String,
    val folderName: String,
    val path: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val durationMs: Long,
    val addedAt: Long,
    val artist: String = "",
    val album: String = ""
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "uri"])
data class PlaylistTrackEntity(
    val playlistId: Long,
    val uri: String,
    val position: Int
)

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackCount: Int
)
