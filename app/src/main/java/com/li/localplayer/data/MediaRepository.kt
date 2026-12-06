package com.li.localplayer.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * 媒体库仓库：只通过 SAF 授权读取用户主动选择的文件夹，
 * 不申请任何全局存储权限，也不做任何网络访问。
 */
class MediaRepository(
    private val context: Context,
    private val folderDao: FolderDao,
    private val mediaDao: MediaDao,
    private val playlistDao: PlaylistDao
) {

    private val supportedExtensions = setOf("mp3", "wav", "mp4")

    fun observePlaylists(): Flow<List<PlaylistWithCount>> = playlistDao.observeWithCounts()

    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> =
        playlistDao.observeTracks(playlistId)

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        val clean = name.trim().ifBlank { "未命名歌单" }
        playlistDao.insertPlaylist(PlaylistEntity(name = clean, createdAt = System.currentTimeMillis()))
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deleteTracks(playlistId)
        playlistDao.deletePlaylist(playlistId)
    }

    /** 把文件追加到歌单末尾，返回实际新增的数量（已存在的跳过）。 */
    suspend fun addToPlaylist(playlistId: Long, uris: List<String>): Int =
        withContext(Dispatchers.IO) {
            val existing = playlistDao.tracks(playlistId).map { it.uri }.toSet()
            val fresh = uris.distinct().filter { it !in existing }
            if (fresh.isEmpty()) return@withContext 0
            var position = playlistDao.maxPosition(playlistId) + 1
            val rows = fresh.map { PlaylistTrackEntity(playlistId, it, position++) }
            playlistDao.insertTracks(rows)
            rows.size
        }

    suspend fun removeFromPlaylist(playlistId: Long, uri: String) = withContext(Dispatchers.IO) {
        playlistDao.removeTrack(playlistId, uri)
    }

    /** 按新的顺序重写歌单内曲目的位置。 */
    suspend fun reorderPlaylist(playlistId: Long, orderedUris: List<String>) =
        withContext(Dispatchers.IO) {
            orderedUris.forEachIndexed { index, uri ->
                playlistDao.updatePosition(playlistId, uri, index)
            }
        }

    /** 按歌单内的顺序返回对应媒体，用于整单播放。 */
    suspend fun playlistMedia(playlistId: Long): List<MediaEntity> = withContext(Dispatchers.IO) {
        val order = playlistDao.tracks(playlistId).map { it.uri }
        if (order.isEmpty()) return@withContext emptyList()
        val byUri = mediaDao.byUris(order).associateBy { it.uri }
        order.mapNotNull { byUri[it] }
    }

    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAll()

    fun observeMedia(): Flow<List<MediaEntity>> = mediaDao.observeAll()

    suspend fun addFolder(treeUri: Uri) = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext
        val tree = treeUri.toString()
        val folderName = root.name?.takeIf { it.isNotBlank() } ?: "未命名文件夹"

        folderDao.insert(FolderEntity(tree, folderName, System.currentTimeMillis()))

        val collected = mutableListOf<MediaEntity>()
        walk(root, tree, folderName, "", collected, 0)

        mediaDao.deleteByTree(tree)
        mediaDao.insertAll(collected)
    }

    suspend fun removeFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        mediaDao.deleteByTree(folder.treeUri)
        folderDao.delete(folder)
    }

    /**
     * 从手机存储中永久删除选中的文件（依赖已授权的文件夹权限）。
     * 返回实际删除成功的文件标识，失败的文件会保留在媒体库里。
     */
    suspend fun deleteMedia(uris: List<String>): Set<String> = withContext(Dispatchers.IO) {
        val deleted = mutableSetOf<String>()
        for (raw in uris) {
            val uri = Uri.parse(raw)
            val ok = runCatching {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }.getOrDefault(false)
            if (ok) deleted += raw
        }
        if (deleted.isNotEmpty()) {
            mediaDao.deleteByUris(deleted.toList())
        }
        deleted
    }

    private fun walk(
        dir: DocumentFile,
        treeUri: String,
        folderName: String,
        relativePath: String,
        out: MutableList<MediaEntity>,
        depth: Int
    ) {
        if (depth > 12) return
        val children = runCatching { dir.listFiles() }.getOrElse { return }

        for (child in children) {
            val name = child.name ?: continue
            if (child.isDirectory) {
                val nextPath = if (relativePath.isEmpty()) name else "$relativePath/$name"
                walk(child, treeUri, folderName, nextPath, out, depth + 1)
                continue
            }

            val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (extension !in supportedExtensions) continue

            val durationMs = readDuration(child.uri)
            out.add(
                MediaEntity(
                    uri = child.uri.toString(),
                    name = name,
                    title = name.substringBeforeLast('.').ifBlank { name },
                    treeUri = treeUri,
                    folderName = folderName,
                    path = relativePath,
                    mimeType = child.type.orEmpty(),
                    isVideo = extension == "mp4",
                    sizeBytes = child.length(),
                    durationMs = durationMs,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun readDuration(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (t: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
