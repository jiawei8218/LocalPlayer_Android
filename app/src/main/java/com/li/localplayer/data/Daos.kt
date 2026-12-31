package com.li.localplayer.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: FolderEntity)

    @Delete
    suspend fun delete(folder: FolderEntity)
}

@Dao
interface MediaDao {

    @Query("SELECT * FROM media_items ORDER BY folderName COLLATE NOCASE, title COLLATE NOCASE")
    fun observeAll(): Flow<List<MediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MediaEntity>)

    @Query("DELETE FROM media_items WHERE treeUri = :treeUri")
    suspend fun deleteByTree(treeUri: String)

    @Query("DELETE FROM media_items WHERE uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)

    @Query("SELECT * FROM media_items WHERE uri IN (:uris)")
    suspend fun byUris(uris: List<String>): List<MediaEntity>

    @Query("SELECT uri FROM media_items WHERE treeUri = :treeUri")
    suspend fun urisByTree(treeUri: String): List<String>

    @Transaction
    suspend fun replaceTree(treeUri: String, items: List<MediaEntity>) {
        deleteByTree(treeUri)
        if (items.isNotEmpty()) insertAll(items)
    }
}

@Dao
interface PlaylistDao {

    @Query(
        "SELECT p.id AS id, p.name AS name, p.createdAt AS createdAt, COUNT(t.uri) AS trackCount " +
            "FROM playlists p LEFT JOIN playlist_tracks t ON t.playlistId = p.id " +
            "GROUP BY p.id ORDER BY p.createdAt ASC"
    )
    fun observeWithCounts(): Flow<List<PlaylistWithCount>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun tracks(playlistId: Long): List<PlaylistTrackEntity>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun maxPosition(playlistId: Long): Int

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deleteTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND uri = :uri")
    suspend fun removeTrack(playlistId: Long, uri: String)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND uri = :uri")
    suspend fun updatePosition(playlistId: Long, uri: String, position: Int)

    @Query("DELETE FROM playlist_tracks WHERE uri NOT IN (SELECT uri FROM media_items)")
    suspend fun deleteOrphanTracks()

    @Transaction
    suspend fun deletePlaylistFully(playlistId: Long) {
        deleteTracks(playlistId)
        deletePlaylist(playlistId)
    }

    @Transaction
    suspend fun applyOrder(playlistId: Long, orderedUris: List<String>) {
        orderedUris.forEachIndexed { index, uri ->
            updatePosition(playlistId, uri, index)
        }
    }
}
