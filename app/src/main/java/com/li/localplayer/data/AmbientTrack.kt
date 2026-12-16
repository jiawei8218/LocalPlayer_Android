package com.li.localplayer.data

/** 播放来源的 mediaId 前缀：合成白噪音 / 内置氛围音乐 / 用户导入。 */
object FocusSource {
    const val NOISE = "noise:"
    const val AMBIENT = "ambient:"
    const val CUSTOM = "custom:"

    /** 专注计时只作用于白噪音与用户导入的声音。 */
    fun isFocus(id: String?): Boolean = id != null && (
        id.startsWith(NOISE) || id.startsWith(CUSTOM)
        )

    fun isAmbient(id: String?): Boolean = id != null && id.startsWith(AMBIENT)
}

/** 打包在 assets 下的氛围音乐（全部为 CC BY 授权素材），专注页与冥想页共用。 */
data class AmbientTrack(
    val key: String,
    val assetPath: String,
    val label: String,
    val subtitle: String,
    val durationSec: Int,
    val credit: String
) {
    val assetUri: String get() = "asset:///$assetPath"
    val mediaId: String get() = FocusSource.AMBIENT + key
}

object AmbientLibrary {

    val tracks: List<AmbientTrack> = listOf(
        AmbientTrack(
            key = "spiritual-ambient",
            assetPath = "focus/spiritual-ambient.m4a",
            label = "灵性氛围",
            subtitle = "空灵铺底",
            durationSec = 148,
            credit = "MusicLFiles · CC BY 4.0"
        ),
        AmbientTrack(
            key = "meditation-impromptu",
            assetPath = "focus/meditation-impromptu.m4a",
            label = "冥想即兴",
            subtitle = "钢琴与弦乐",
            durationSec = 213,
            credit = "Kevin MacLeod · CC BY 3.0"
        ),
        AmbientTrack(
            key = "placid-ambient",
            assetPath = "focus/placid-ambient.m4a",
            label = "静谧氛围",
            subtitle = "绵长低频",
            durationSec = 141,
            credit = "MusicLFiles · CC BY 4.0"
        ),
        AmbientTrack(
            key = "monday-meditation",
            assetPath = "focus/monday-meditation.m4a",
            label = "周一冥想",
            subtitle = "舒缓疗愈",
            durationSec = 202,
            credit = "Wayne Kinos · CC BY 4.0"
        ),
        AmbientTrack(
            key = "meditation-impromptu-02",
            assetPath = "meditation/meditation-impromptu-02.m4a",
            label = "冥想即兴 II",
            subtitle = "钢琴独奏",
            durationSec = 249,
            credit = "Kevin MacLeod · CC BY 4.0"
        ),
        AmbientTrack(
            key = "lightless-dawn",
            assetPath = "meditation/lightless-dawn.m4a",
            label = "无光黎明",
            subtitle = "深沉暗调",
            durationSec = 380,
            credit = "Kevin MacLeod · CC BY 4.0"
        ),
        AmbientTrack(
            key = "perspectives",
            assetPath = "meditation/perspectives.m4a",
            label = "静观",
            subtitle = "缓慢铺陈",
            durationSec = 480,
            credit = "Kevin MacLeod · CC BY 4.0"
        ),
        AmbientTrack(
            key = "spacial-harvest",
            assetPath = "meditation/spacial-harvest.m4a",
            label = "空间收成",
            subtitle = "太空氛围",
            durationSec = 480,
            credit = "Kevin MacLeod · CC BY 4.0"
        )
    )

    val default: AmbientTrack = tracks.first()

    fun fromKey(key: String?): AmbientTrack? = tracks.firstOrNull { it.key == key }

    fun fromMediaId(mediaId: String?): AmbientTrack? =
        if (FocusSource.isAmbient(mediaId)) fromKey(mediaId?.removePrefix(FocusSource.AMBIENT)) else null
}

/** 用户从本机导入的自定义声音，URI 通过持久化授权长期可用。 */
data class CustomSound(val uri: String, val displayName: String) {
    val sourceId: String get() = FocusSource.CUSTOM + uri
}
