package com.li.localplayer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 当前曲目的标签信息：演唱者、专辑、发行年代。读取不到时留空。 */
data class TrackTags(
    val artist: String = "",
    val album: String = "",
    val year: String = ""
)

/**
 * 封面来源：优先读取音频文件内嵌封面；找不到时由用户手动触发在线搜索。
 * 在线请求只发生在用户点击“获取封面”之后，不会随播放自动联网。
 */
class ArtworkRepository(private val context: Context) {

    private val cacheDir: File = File(context.filesDir, "covers").apply { mkdirs() }

    /** 本地封面：先看缓存，再读文件内嵌图片。全过程离线。 */
    suspend fun localArtwork(uri: String): ByteArray? = withContext(Dispatchers.IO) {
        val cached = cacheFile(uri)
        if (cached.exists()) {
            runCatching { cached.readBytes() }.getOrNull()
        } else {
            readEmbedded(uri)
        }
    }

    /** 在线搜索：先专辑封面，再歌手图片，最后用 iTunes 兜底。 */
    suspend fun remoteArtwork(title: String): ByteArray? = withContext(Dispatchers.IO) {
        fetchFromDeezer(title) ?: fetchFromITunes(title)
    }

    /** 缓存已下载的封面，之后离线也能直接显示。 */
    fun cacheRemote(uri: String, bytes: ByteArray) {
        runCatching { cacheFile(uri).writeBytes(bytes) }
    }

    /** 读取演唱者 / 专辑 / 发行年代，仅访问本地文件。 */
    suspend fun readTags(uri: String): TrackTags = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uri))
            val artist = retriever.metadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                .ifBlank {
                    retriever.metadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                }
            // 年代优先取 YEAR，缺失时从 DATE 里截取前四位年份。
            val year = retriever.metadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                .ifBlank {
                    retriever.metadata(MediaMetadataRetriever.METADATA_KEY_DATE).take(4)
                }
            TrackTags(
                artist = artist,
                album = retriever.metadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                year = year.take(4)
            )
        } catch (t: Throwable) {
            TrackTags()
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun MediaMetadataRetriever.metadata(key: Int): String =
        extractMetadata(key)?.trim().orEmpty()

    fun decode(bytes: ByteArray): Bitmap? = runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

    private fun cacheFile(uri: String): File = File(cacheDir, "${uri.hashCode()}.img")

    private fun readEmbedded(uri: String): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(uri))
            retriever.embeddedPicture
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun fetchFromDeezer(title: String): ByteArray? {
        return try {
            val query = URLEncoder.encode(title, "UTF-8")
            val body = httpGetText("https://api.deezer.com/search?q=$query&limit=1") ?: return null
            val data = JSONObject(body).optJSONArray("data") ?: return null
            val first = data.optJSONObject(0) ?: return null
            val albumUrl = first.optJSONObject("album")?.optString("cover_xl").orEmpty()
            val artistUrl = first.optJSONObject("artist")?.optString("picture_xl").orEmpty()
            val imageUrl = albumUrl.ifBlank { artistUrl }
            if (imageUrl.isBlank()) null else httpGetBytes(imageUrl)
        } catch (t: Throwable) {
            null
        }
    }

    private fun fetchFromITunes(title: String): ByteArray? {
        return try {
            val query = URLEncoder.encode(title, "UTF-8")
            val body = httpGetText(
                "https://itunes.apple.com/search?term=$query&media=music&entity=song&limit=1"
            ) ?: return null
            val results = JSONObject(body).optJSONArray("results") ?: return null
            val artwork = results.optJSONObject(0)?.optString("artworkUrl100").orEmpty()
            if (artwork.isBlank()) return null
            httpGetBytes(artwork.replace("100x100bb", "600x600bb"))
        } catch (t: Throwable) {
            null
        }
    }

    private fun httpGetText(url: String): String? {
        val connection = open(url) ?: return null
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun httpGetBytes(url: String): ByteArray? {
        val connection = open(url) ?: return null
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.readBytes()
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection? = try {
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "LocalPlayer/2.4")
        }
    } catch (t: Throwable) {
        null
    }
}
