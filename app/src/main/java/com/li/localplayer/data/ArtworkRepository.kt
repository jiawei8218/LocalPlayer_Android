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
            val embedded = readEmbedded(uri)
            if (embedded != null) {
                // 落盘后 MediaItem 可直接引用本地封面 Uri 作为通知栏封面。
                runCatching { cached.writeBytes(embedded) }
            }
            embedded
        }
    }

    /**
     * 已缓存到磁盘的封面文件 Uri，供 MediaItem 元数据直接引用。
     * 附带文件修改时间作为版本参数，覆盖缓存后 Uri 变化可让通知栏图片缓存立即刷新。
     */
    fun cachedArtworkUri(uri: String): Uri? {
        val file = cacheFile(uri)
        return if (file.exists() && file.length() > 0L) {
            Uri.fromFile(file).buildUpon()
                .appendQueryParameter("v", file.lastModified().toString())
                .build()
        } else {
            null
        }
    }

    /** 在线搜索：带上演唱者一起搜，先专辑封面，再歌手图片，最后用 iTunes 兜底。 */
    suspend fun remoteArtwork(title: String, artist: String): ByteArray? = withContext(Dispatchers.IO) {
        fetchFromDeezer(title, artist) ?: fetchFromITunes(title, artist)
    }

    /** 缓存已下载的封面，之后离线也能直接显示。在 IO 线程写盘避免阻塞主线程。 */
    suspend fun cacheRemote(uri: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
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

    /** 解码封面；播放页最大只显示到约 1000px，更大的原图按 2 的倍数缩小，避免占用过多内存。 */
    fun decode(bytes: ByteArray, maxEdge: Int = 1024): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxEdge || bounds.outHeight / (sample * 2) >= maxEdge) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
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

    private fun fetchFromDeezer(title: String, artist: String): ByteArray? {
        return try {
            val keyword = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
            val body = httpGetText("https://api.deezer.com/search?q=${encode(keyword)}&limit=5")
                ?: return null
            val data = JSONObject(body).optJSONArray("data") ?: return null
            // 搜索是模糊匹配，只采用歌名对得上的结果，避免同名歌曲或翻唱拿错封面。
            val best = (0 until data.length())
                .mapNotNull { data.optJSONObject(it) }
                .firstOrNull {
                    titleMatches(title, it.optString("title")) &&
                        artistMatches(artist, it.optJSONObject("artist")?.optString("name").orEmpty())
                }
                ?: return null
            val albumUrl = best.optJSONObject("album")?.optString("cover_xl").orEmpty()
            val artistUrl = best.optJSONObject("artist")?.optString("picture_xl").orEmpty()
            val imageUrl = albumUrl.ifBlank { artistUrl }
            if (imageUrl.isBlank()) null else httpGetBytes(imageUrl)
        } catch (t: Throwable) {
            null
        }
    }

    private fun fetchFromITunes(title: String, artist: String): ByteArray? {
        return try {
            val keyword = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
            val body = httpGetText(
                "https://itunes.apple.com/search?term=${encode(keyword)}&media=music&entity=song&limit=5"
            ) ?: return null
            val results = JSONObject(body).optJSONArray("results") ?: return null
            val artwork = (0 until results.length())
                .mapNotNull { results.optJSONObject(it) }
                .firstOrNull {
                    titleMatches(title, it.optString("trackName")) &&
                        artistMatches(artist, it.optString("artistName"))
                }
                ?.optString("artworkUrl100")
                .orEmpty()
            if (artwork.isBlank()) return null
            httpGetBytes(artwork.replace("100x100bb", "1000x1000bb"))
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

    private fun encode(text: String): String =
        URLEncoder.encode(text.trim(), "UTF-8").replace("+", "%20")
}

/**
 * 歌名是否对得上：忽略大小写、标点和括号里的版本说明（如 Live / Remastered），
 * 剩下的部分完全一致即匹配；短歌名（如「晴天」）不做包含匹配，避免撞上「晴天娃娃」。
 */
internal fun titleMatches(expected: String, candidate: String): Boolean {
    val left = normalizeTitle(expected)
    val right = normalizeTitle(candidate)
    if (left.isEmpty() || right.isEmpty()) return left == right
    if (left == right) return true
    val shorter = minOf(left.length, right.length)
    return shorter >= 3 && (left.contains(right) || right.contains(left))
}

/**
 * 歌手是否对得上：已知演唱者时要求候选歌手也能对上（忽略大小写与空格标点），
 * 未知演唱者（本地标签为空）时退回仅按歌名与时长匹配。
 */
internal fun artistMatches(expected: String, candidate: String): Boolean {
    val left = normalizeTitle(expected)
    if (left.isEmpty()) return true
    val right = normalizeTitle(candidate)
    if (right.isEmpty()) return false
    return left == right || left.contains(right) || right.contains(left)
}

private fun normalizeTitle(text: String): String = text.lowercase()
    .replace(Regex("""\([^)]*\)|（[^）]*）|【[^】]*】|\[[^\]]*]"""), "")
    .filter { it.isLetterOrDigit() }
