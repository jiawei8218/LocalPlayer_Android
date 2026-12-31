package com.li.localplayer.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

/** 一句歌词；timeMs 为 -1 表示只有纯文本歌词，无法跟随播放进度。 */
data class LyricLine(val timeMs: Long, val text: String)

/** 一首歌的歌词：synced 表示是否带时间轴。 */
data class Lyrics(val lines: List<LyricLine>, val synced: Boolean)

/**
 * 歌词来源：只有用户点击「获取歌词」时才会联网，先查 LRCLIB 的同步歌词，
 * 找不到再用 lyrics.ovh 的纯文本兜底；结果缓存到本机，之后离线也能直接显示。
 */
class LyricsRepository(private val context: Context) {

    private val cacheDir: File = File(context.filesDir, "lyrics").apply { mkdirs() }

    private val timeTag = Regex("""^\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val offsetTag = Regex("""^\[offset:\s*([+-]?\d+)]""", RegexOption.IGNORE_CASE)
    private val metaTag = Regex("""^\[[a-zA-Z#]+:.*]$""")

    /** 读取本机缓存，整个过程离线。 */
    suspend fun cached(uri: String): Lyrics? = withContext(Dispatchers.IO) {
        val file = cacheFile(uri)
        if (!file.exists()) return@withContext null
        val raw = runCatching { decodeLyricsBytes(file.readBytes()) }.getOrNull() ?: return@withContext null
        parse(raw)
    }

    /**
     * 优先读取音频旁边的同名 .lrc 文件（如 歌曲.mp3 -> 歌曲.lrc），完全离线。
     */
    suspend fun localSidecar(uri: String, treeUri: String?): Lyrics? = withContext(Dispatchers.IO) {
        if (treeUri.isNullOrBlank()) return@withContext null
        val raw = readSidecarText(uri, treeUri) ?: return@withContext null
        parse(raw)
    }

    private fun readSidecarText(uri: String, treeUri: String): String? {
        val bytes = runCatching {
            val docId = DocumentsContract.getDocumentId(Uri.parse(uri))
            val lrcDocId = docId.substringBeforeLast('.', docId) + ".lrc"
            val lrcUri = DocumentsContract.buildDocumentUriUsingTree(Uri.parse(treeUri), lrcDocId)
            context.contentResolver.openInputStream(lrcUri)?.use { it.readBytes() }
        }.getOrNull() ?: return null
        return decodeLyricsBytes(bytes)
    }

    /** 歌词编码自适应：先严格按 UTF-8 解码（含去 BOM），失败再按国内常见的 GB18030 解码。 */
    private fun decodeLyricsBytes(bytes: ByteArray): String {
        val utf8 = runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        }.getOrNull()
        if (utf8 != null) return utf8.removePrefix("\uFEFF")
        return runCatching { String(bytes, Charset.forName("GB18030")) }
            .getOrElse { String(bytes, Charsets.UTF_8) }
            .removePrefix("\uFEFF")
    }

    /** 联网搜索并写入缓存；找不到返回 null。force=true 时忽略已有缓存重新搜索。 */
    suspend fun fetch(
        uri: String,
        title: String,
        artist: String,
        durationMs: Long,
        force: Boolean = false
    ): Lyrics? = withContext(Dispatchers.IO) {
        val file = cacheFile(uri)
        if (!force && file.exists()) {
            val raw = runCatching { decodeLyricsBytes(file.readBytes()) }.getOrNull()
            val parsed = raw?.let { parse(it) }
            if (parsed != null) return@withContext parsed
        }
        val raw = fetchFromLrcLib(title, artist, durationMs)
            ?: fetchFromLyricsOvh(title, artist)
            ?: return@withContext null
        runCatching { file.writeText(raw) }
        parse(raw)
    }

    /** 解析 LRC 或纯文本歌词；都解析不出来时返回 null。 */
    fun parse(raw: String): Lyrics? {
        var offset = 0L
        val timed = mutableListOf<LyricLine>()
        val plain = mutableListOf<String>()

        raw.lineSequence().forEach { source ->
            // 兼容带 BOM 的歌词文件。
            val line = source.trim().removePrefix("\uFEFF").trim()
            if (line.isEmpty()) return@forEach
            offsetTag.find(line)?.let { match ->
                offset = match.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }
            if (metaTag.matches(line)) return@forEach

            var rest = line
            val stamps = mutableListOf<Long>()
            while (true) {
                val match = timeTag.find(rest) ?: break
                if (match.range.first != 0) break
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fraction = when (val raw = match.groupValues[3]) {
                    "" -> 0L
                    else -> raw.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
                }
                stamps += minutes * 60_000L + seconds * 1_000L + fraction
                rest = rest.substring(match.range.last + 1)
            }

            if (stamps.isEmpty()) {
                plain += line
            } else {
                val text = rest.trim()
                if (text.isNotEmpty()) {
                    stamps.forEach { timed += LyricLine((it + offset).coerceAtLeast(0L), text) }
                }
            }
        }

        if (timed.isNotEmpty()) {
            return Lyrics(timed.sortedBy { it.timeMs }, synced = true)
        }
        val lines = plain.filter { it.isNotBlank() }.map { LyricLine(-1L, it) }
        return if (lines.isEmpty()) null else Lyrics(lines, synced = false)
    }

    private fun cacheFile(uri: String): File = File(cacheDir, "${uri.hashCode()}.lrc")

    /** LRCLIB 公开接口：优先带时间轴的歌词，时长越接近越优先。 */
    private fun fetchFromLrcLib(title: String, artist: String, durationMs: Long): String? {
        val exact = buildList {
            add("track_name=" + encode(title))
            if (artist.isNotBlank()) add("artist_name=" + encode(artist))
        }.joinToString("&")
        searchLrcLib(exact, title, artist, durationMs)?.let { return it }
        val keyword = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
        return searchLrcLib("q=" + encode(keyword), title, artist, durationMs)
    }

    private fun searchLrcLib(query: String, title: String, artist: String, durationMs: Long): String? {
        return try {
            val body = httpGetText("https://lrclib.net/api/search?$query") ?: return null
            val array = JSONArray(body)
            var best: JSONObject? = null
            var bestScore = Double.MAX_VALUE
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val synced = item.optString("syncedLyrics")
                val plainText = item.optString("plainLyrics")
                if (synced.isBlank() && plainText.isBlank()) continue
                // 关键词搜索会带出同名或翻唱版本，歌名与演唱者对不上的结果不采用。
                if (!titleMatches(title, item.optString("trackName"))) continue
                if (!artistMatches(artist, item.optString("artistName"))) continue
                val seconds = item.optDouble("duration", 0.0)
                val diff = if (durationMs > 0L && seconds > 0.0) {
                    abs(seconds - durationMs / 1000.0)
                } else {
                    0.0
                }
                // 没有时间轴的歌词排在后面，时长差超过 15 秒也不采用。
                if (diff > 15.0) continue
                val score = diff + if (synced.isBlank()) 20.0 else 0.0
                if (score < bestScore) {
                    bestScore = score
                    best = item
                }
            }
            val item = best ?: return null
            item.optString("syncedLyrics").ifBlank { item.optString("plainLyrics") }
        } catch (t: Throwable) {
            null
        }
    }

    /** lyrics.ovh 兜底：只有纯文本，需要演唱者名。 */
    private fun fetchFromLyricsOvh(title: String, artist: String): String? {
        if (artist.isBlank()) return null
        return try {
            val body = httpGetText(
                "https://api.lyrics.ovh/v1/${encode(artist)}/${encode(title)}"
            ) ?: return null
            JSONObject(body).optString("lyrics").trim().ifBlank { null }
        } catch (t: Throwable) {
            null
        }
    }

    private fun encode(text: String): String =
        URLEncoder.encode(text.trim(), "UTF-8").replace("+", "%20")

    private fun httpGetText(url: String): String? {
        val connection = open(url) ?: return null
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection? = try {
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "LocalPlayer/3.3 (Android)")
        }
    } catch (t: Throwable) {
        null
    }
}
