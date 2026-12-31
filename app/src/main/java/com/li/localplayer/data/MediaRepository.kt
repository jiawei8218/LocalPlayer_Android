package com.li.localplayer.data

import android.content.Context
import android.content.Intent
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
 * 不申请任何全局存储权限；仅在用户手动获取封面/歌词时联网。
 */
class MediaRepository(
    private val context: Context,
    private val folderDao: FolderDao,
    private val mediaDao: MediaDao,
    private val playlistDao: PlaylistDao
) {

    private val supportedExtensions = setOf(
        "mp3", "wav", "m4a", "flac", "aac", "ogg", "oga", "opus", "mp4"
    )

    fun observePlaylists(): Flow<List<PlaylistWithCount>> = playlistDao.observeWithCounts()

    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> =
        playlistDao.observeTracks(playlistId)

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        val clean = name.trim().ifBlank { "未命名歌单" }
        playlistDao.insertPlaylist(PlaylistEntity(name = clean, createdAt = System.currentTimeMillis()))
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylistFully(playlistId)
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

    /** 按新的顺序重写歌单内曲目的位置（事务执行，避免中途失败导致位置重复）。 */
    suspend fun reorderPlaylist(playlistId: Long, orderedUris: List<String>) =
        withContext(Dispatchers.IO) {
            playlistDao.applyOrder(playlistId, orderedUris)
        }

    /** 按歌单内的顺序返回对应媒体，用于整单播放。 */
    suspend fun playlistMedia(playlistId: Long): List<MediaEntity> = withContext(Dispatchers.IO) {
        val order = playlistDao.tracks(playlistId).map { it.uri }
        if (order.isEmpty()) return@withContext emptyList()
        val byUri = mediaDao.byUris(order).associateBy { it.uri }
        order.mapNotNull { byUri[it] }
    }

    suspend fun findMedia(uri: String): MediaEntity? = withContext(Dispatchers.IO) {
        mediaDao.byUris(listOf(uri)).firstOrNull()
    }

    /** 批量查询仍存在的媒体，用于恢复上次退出时的播放队列（剔除已删除文件）。 */
    suspend fun mediaByUris(uris: List<String>): List<MediaEntity> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) emptyList() else mediaDao.byUris(uris)
    }

    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAll()

    fun observeMedia(): Flow<List<MediaEntity>> = mediaDao.observeAll()

    /**
     * 扫描并入库文件夹（也用于重新扫描刷新），返回文件总数。
     * 无法读取文件夹时抛出异常，由调用方给出提示，不再静默吞掉失败。
     */
    suspend fun addFolder(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IllegalStateException("无法读取所选文件夹")
        val tree = treeUri.toString()
        val folderName = root.name?.takeIf { it.isNotBlank() } ?: "未命名文件夹"

        folderDao.insert(FolderEntity(tree, folderName, System.currentTimeMillis()))

        val collected = mutableListOf<MediaEntity>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        walk(rootDocId, tree, folderName, "", collected, 0)

        mediaDao.replaceTree(tree, collected)
        playlistDao.deleteOrphanTracks()
        collected.size
    }

    /** 移除文件夹：清理媒体与歌单死链、释放 SAF 持久化权限，返回原属于它的 URI。 */
    suspend fun removeFolder(folder: FolderEntity): List<String> = withContext(Dispatchers.IO) {
        val uris = mediaDao.urisByTree(folder.treeUri)
        mediaDao.deleteByTree(folder.treeUri)
        folderDao.delete(folder)
        playlistDao.deleteOrphanTracks()
        val tree = Uri.parse(folder.treeUri)
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                tree,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                tree,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        uris
    }

    /**
     * 从手机存储中永久删除选中的文件（依赖已授权的写权限）。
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
            playlistDao.deleteOrphanTracks()
        }
        deleted
    }

    /**
     * 通过 ChildDocuments 游标一次性读取子项元信息，避免 DocumentFile 每个属性一次 IPC 查询。
     */
    private fun walk(
        parentDocId: String,
        treeUri: String,
        folderName: String,
        relativePath: String,
        out: MutableList<MediaEntity>,
        depth: Int
    ) {
        if (depth > 16) return
        val treeDocUri = Uri.parse(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeDocUri, parentDocId)
        val cursor = runCatching {
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                ),
                null,
                null,
                null
            )
        }.getOrNull() ?: return

        val subDirs = mutableListOf<Pair<String, String>>()
        val now = System.currentTimeMillis()
        cursor.use { c ->
            while (c.moveToNext()) {
                val childId = if (c.isNull(0)) continue else c.getString(0) ?: continue
                val name = if (c.isNull(1)) continue else c.getString(1) ?: continue
                val mime = if (c.isNull(2)) "" else c.getString(2).orEmpty()
                val size = if (c.isNull(3)) 0L else c.getLong(3)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    subDirs += childId to name
                    continue
                }

                val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (extension !in supportedExtensions) continue

                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeDocUri, childId)
                val info = readMediaInfo(fileUri)
                val (cleanTitle, fallbackArtist) = parseTitleAndArtist(name, info.artist)
                out.add(
                    MediaEntity(
                        uri = fileUri.toString(),
                        name = name,
                        title = cleanTitle,
                        treeUri = treeUri,
                        folderName = folderName,
                        path = relativePath,
                        mimeType = mime,
                        isVideo = extension == "mp4" && !mime.startsWith("audio/"),
                        sizeBytes = size,
                        durationMs = info.durationMs,
                        addedAt = now,
                        artist = info.artist.ifBlank { fallbackArtist },
                        album = info.album
                    )
                )
            }
        }

        for ((childId, childName) in subDirs) {
            val nextPath = if (relativePath.isEmpty()) childName else "$relativePath/$childName"
            walk(childId, treeUri, folderName, nextPath, out, depth + 1)
        }
    }

    private data class ScannedAudioInfo(
        val durationMs: Long,
        val artist: String,
        val album: String
    )

    /** 一次 MediaMetadataRetriever 会话同时取出时长、歌手与专辑，减少重复打开文件。 */
    private fun readMediaInfo(uri: Uri): ScannedAudioInfo {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                .orEmpty().trim()
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                .orEmpty().trim()
            ScannedAudioInfo(duration, artist, album)
        } catch (t: Throwable) {
            ScannedAudioInfo(0L, "", "")
        } finally {
            runCatching { retriever.release() }
        }
    }
}

/**
 * 从文件名得到干净的歌名与兜底歌手：
 * 支持「01 - 歌手 - 歌名」「歌手 - 歌名」「01. 歌名」，无歌手标签时把「歌手 - 歌名」拆开。
 */
internal fun parseTitleAndArtist(fileName: String, tagArtist: String = ""): Pair<String, String> {
    val base = fileName.substringBeforeLast('.', fileName).trim()
    val withoutTrackNo = base.replace(Regex("""^\s*\d{1,3}\s*[-._、]\s+"""), "").trim()
    if (tagArtist.isNotBlank()) return withoutTrackNo to tagArtist
    val dash = withoutTrackNo.indexOf(" - ")
    if (dash > 0) {
        val left = withoutTrackNo.substring(0, dash).trim()
        val right = withoutTrackNo.substring(dash + 3).trim()
        if (left.isNotEmpty() && right.isNotEmpty()) return right to left
    }
    return withoutTrackNo.ifBlank { base } to ""
}
