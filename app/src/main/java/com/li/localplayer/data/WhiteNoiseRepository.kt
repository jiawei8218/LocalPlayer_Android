package com.li.localplayer.data

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 专注模式里的白噪音类型，全部由代码实时合成，不依赖音频资源或网络。 */
enum class WhiteNoiseSound(val key: String, val label: String, val subtitle: String) {
    RAIN("rain", "雨声", "细密雨点"),
    THUNDER("thunder", "雷雨", "远处闷雷"),
    OCEAN("ocean", "海浪", "缓慢起落"),
    FOREST("forest", "森林", "微风与鸟鸣"),
    FIRE("fire", "篝火", "木柴噼啪"),
    CAFE("cafe", "咖啡馆", "低声交谈"),
    FAN("fan", "风扇", "均匀气流"),
    WHITE("white", "白噪音", "均匀遮蔽"),
    PINK("pink", "粉红噪音", "柔和自然"),
    BROWN("brown", "棕噪音", "深沉低缓"),
    NIGHT("night", "夜晚虫鸣", "夏夜田野");

    companion object {
        fun fromKey(key: String?): WhiteNoiseSound? = entries.firstOrNull { it.key == key }
    }
}

/**
 * 白噪音合成与缓存。
 * 每种声音生成 24 秒、22.05kHz 单声道 16bit 的 WAV，首尾交叉淡化保证无缝循环，
 * 文件放在 cache/noise 下，重复使用不会重复计算。
 */
class WhiteNoiseRepository(private val context: Context) {

    suspend fun loopFile(sound: WhiteNoiseSound): File? = withContext(Dispatchers.Default) {
        runCatching {
            val dir = File(context.cacheDir, "noise")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "${sound.key}_v1.wav")
            if (file.length() < 1024L) {
                writeWav(file, synthesize(sound))
            }
            file
        }.getOrNull()
    }

    private fun synthesize(sound: WhiteNoiseSound): ShortArray {
        val length = SAMPLE_RATE * SECONDS
        val fade = SAMPLE_RATE * FADE_SECONDS
        val raw = FloatArray(length + fade)
        renderRaw(sound, raw)

        // 尾部与开头交叉淡化，循环播放时听不到接缝。
        val mixed = FloatArray(length)
        for (i in 0 until length) {
            mixed[i] = if (i < fade) {
                val weight = i.toFloat() / fade
                raw[i] * weight + raw[length + i] * (1f - weight)
            } else {
                raw[i]
            }
        }

        var energy = 0.0
        for (value in mixed) energy += value.toDouble() * value
        val rms = sqrt(energy / length)
        val gain = if (rms > 1e-5) (TARGET_RMS / rms).toFloat().coerceIn(0.1f, 16f) else 1f

        return ShortArray(length) { index ->
            val value = (mixed[index] * gain).coerceIn(-0.98f, 0.98f)
            (value * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun renderRaw(sound: WhiteNoiseSound, out: FloatArray) {
        val random = Random(sound.key.hashCode().toLong() * 31 + 17)
        when (sound) {
            WhiteNoiseSound.WHITE -> {
                for (i in out.indices) out[i] = random.nextFloat() * 2f - 1f
            }

            WhiteNoiseSound.PINK -> {
                var b0 = 0f
                var b1 = 0f
                var b2 = 0f
                var b3 = 0f
                var b4 = 0f
                var b5 = 0f
                var b6 = 0f
                for (i in out.indices) {
                    val white = random.nextFloat() * 2f - 1f
                    b0 = 0.99886f * b0 + white * 0.0555179f
                    b1 = 0.99332f * b1 + white * 0.0750759f
                    b2 = 0.96900f * b2 + white * 0.1538520f
                    b3 = 0.86650f * b3 + white * 0.3104856f
                    b4 = 0.55000f * b4 + white * 0.5329522f
                    b5 = -0.7616f * b5 - white * 0.0168980f
                    out[i] = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f) * 0.11f
                    b6 = white * 0.115926f
                }
            }

            WhiteNoiseSound.BROWN -> {
                var brown = 0f
                for (i in out.indices) {
                    brown = (brown + 0.02f * (random.nextFloat() * 2f - 1f)) / 1.02f
                    out[i] = brown * 3.5f
                }
            }

            WhiteNoiseSound.RAIN -> renderRain(random, out)

            WhiteNoiseSound.THUNDER -> {
                val rain = FloatArray(out.size)
                renderRain(random, rain)
                var brown = 0f
                var rumble = 0f
                var envelope = 0f
                var nextBurst = SAMPLE_RATE * 2
                for (i in out.indices) {
                    if (i >= nextBurst) {
                        envelope = 0.8f + random.nextFloat() * 0.6f
                        nextBurst = i + SAMPLE_RATE * (6 + random.nextInt(8))
                    }
                    envelope *= 0.99994f
                    brown = (brown + 0.02f * (random.nextFloat() * 2f - 1f)) / 1.02f
                    rumble += 0.0035f * (brown - rumble)
                    out[i] = rain[i] * 0.75f + rumble * envelope * 6f
                }
            }

            WhiteNoiseSound.OCEAN -> {
                var brown = 0f
                var low = 0f
                var foam = 0f
                for (i in out.indices) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val phase = 2f * PI.toFloat() * t / 9.5f
                    val wave = (0.5f + 0.5f * sin(phase - PI.toFloat() / 2f)).pow(1.7f)
                    brown = (brown + 0.02f * (random.nextFloat() * 2f - 1f)) / 1.02f
                    low += 0.02f * (brown - low)
                    foam += 0.35f * ((random.nextFloat() * 2f - 1f) - foam)
                    out[i] = low * wave * 4.5f + foam * wave.pow(3f) * 0.16f
                }
            }

            WhiteNoiseSound.FOREST -> renderForest(random, out)

            WhiteNoiseSound.FIRE -> {
                var brown = 0f
                var low = 0f
                for (i in out.indices) {
                    brown = (brown + 0.02f * (random.nextFloat() * 2f - 1f)) / 1.02f
                    low += 0.015f * (brown - low)
                    out[i] = low * 7f
                    if (random.nextFloat() < 0.00030f) {
                        val count = (0.012f + random.nextFloat() * 0.05f) * SAMPLE_RATE
                        val amplitude = 0.35f + random.nextFloat() * 0.5f
                        for (k in 0 until count.toInt()) {
                            val decay = exp(-3.5f * k / count)
                            val index = (i + k) % out.size
                            out[index] += (random.nextFloat() * 2f - 1f) * decay * amplitude
                        }
                    }
                }
            }

            WhiteNoiseSound.CAFE -> {
                var low = 0f
                var mid = 0f
                var background = 0f
                for (i in out.indices) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val white = random.nextFloat() * 2f - 1f
                    low += 0.02f * (white - low)
                    mid += 0.12f * (white - mid)
                    background += 0.004f * (white - background)
                    val voices = 0.55f +
                        0.25f * sin(2f * PI.toFloat() * 0.23f * t) +
                        0.20f * sin(2f * PI.toFloat() * 0.37f * t + 2.1f)
                    out[i] = (mid - low) * 0.55f * voices + background * 6f
                }
            }

            WhiteNoiseSound.FAN -> {
                var brown = 0f
                var low = 0f
                for (i in out.indices) {
                    val t = i.toFloat() / SAMPLE_RATE
                    brown = (brown + 0.02f * (random.nextFloat() * 2f - 1f)) / 1.02f
                    low += 0.06f * (brown - low)
                    val blade = 1f + 0.05f * sin(2f * PI.toFloat() * 23f * t)
                    val tone = sin(2f * PI.toFloat() * 120f * t) * 0.02f
                    out[i] = (low * 5f + tone) * blade
                }
            }

            WhiteNoiseSound.NIGHT -> {
                var hiss = 0f
                for (i in out.indices) {
                    hiss += 0.01f * ((random.nextFloat() * 2f - 1f) - hiss)
                    out[i] = hiss * 0.8f
                }
                repeat(26) {
                    val start = random.nextInt(out.size - SAMPLE_RATE)
                    val base = 4000f + random.nextFloat() * 900f
                    val count = (0.12f + random.nextFloat() * 0.12f) * SAMPLE_RATE
                    val amplitude = 0.05f + random.nextFloat() * 0.05f
                    for (k in 0 until count.toInt()) {
                        val decay = sin(PI.toFloat() * k / count)
                        val pulse =
                            if (sin(2f * PI.toFloat() * 38f * k / SAMPLE_RATE) > 0f) 1f else 0.12f
                        out[start + k] += sin(2f * PI.toFloat() * base * k / SAMPLE_RATE) *
                            decay * pulse * amplitude
                    }
                }
            }
        }
    }

    private fun renderRain(random: Random, out: FloatArray) {
        var lp = 0f
        var slow = 0f
        var drop = 0f
        for (i in out.indices) {
            val t = i.toFloat() / SAMPLE_RATE
            val white = random.nextFloat() * 2f - 1f
            lp += 0.30f * (white - lp)
            slow += 0.0012f * (white - slow)
            if (random.nextFloat() < 0.00035f) drop = 0.5f + random.nextFloat() * 0.6f
            drop *= 0.996f
            val gust = 0.82f +
                0.13f * sin(2f * PI.toFloat() * 0.07f * t) +
                0.05f * sin(2f * PI.toFloat() * 0.23f * t + 1.3f)
            out[i] = ((lp - slow) * 0.9f + slow * 2.4f +
                drop * (random.nextFloat() * 2f - 1f) * 0.5f) * gust
        }
    }

    private fun renderForest(random: Random, out: FloatArray) {
        var brown = 0f
        var wind = 0f
        for (i in out.indices) {
            val t = i.toFloat() / SAMPLE_RATE
            brown = (brown + 0.02f * (random.nextFloat() * 2f - 1f)) / 1.02f
            wind += 0.012f * (brown - wind)
            val gust = 0.6f + 0.4f * sin(2f * PI.toFloat() * 0.05f * t + 0.7f)
            out[i] = wind * 9f * gust
        }
        repeat(14) {
            val start = random.nextInt(out.size - SAMPLE_RATE)
            val base = 2100f + random.nextFloat() * 1900f
            val count = (0.10f + random.nextFloat() * 0.14f) * SAMPLE_RATE
            val amplitude = 0.05f + random.nextFloat() * 0.06f
            for (k in 0 until count.toInt()) {
                val decay = sin(PI.toFloat() * k / count)
                val frequency = base * (1f + 0.15f * k / count)
                out[start + k] +=
                    sin(2f * PI.toFloat() * frequency * k / SAMPLE_RATE) * decay * amplitude
            }
        }
    }

    private fun writeWav(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteArray(44)
        "RIFF".toByteArray().copyInto(header, 0)
        putInt(header, 4, 36 + dataSize)
        "WAVE".toByteArray().copyInto(header, 8)
        "fmt ".toByteArray().copyInto(header, 12)
        putInt(header, 16, 16)
        putShort(header, 20, 1)
        putShort(header, 22, 1)
        putInt(header, 24, SAMPLE_RATE)
        putInt(header, 28, SAMPLE_RATE * 2)
        putShort(header, 32, 2)
        putShort(header, 34, 16)
        "data".toByteArray().copyInto(header, 36)
        putInt(header, 40, dataSize)

        FileOutputStream(file).use { output ->
            output.write(header)
            val buffer = ByteArray(8192)
            var offset = 0
            for (sample in samples) {
                buffer[offset++] = (sample.toInt() and 0xff).toByte()
                buffer[offset++] = ((sample.toInt() shr 8) and 0xff).toByte()
                if (offset == buffer.size) {
                    output.write(buffer)
                    offset = 0
                }
            }
            if (offset > 0) output.write(buffer, 0, offset)
            output.flush()
        }
    }

    private fun putInt(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xff).toByte()
        target[offset + 1] = ((value shr 8) and 0xff).toByte()
        target[offset + 2] = ((value shr 16) and 0xff).toByte()
        target[offset + 3] = ((value shr 24) and 0xff).toByte()
    }

    private fun putShort(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xff).toByte()
        target[offset + 1] = ((value shr 8) and 0xff).toByte()
    }

    private companion object {
        const val SAMPLE_RATE = 22050
        const val SECONDS = 24
        const val FADE_SECONDS = 2
        const val TARGET_RMS = 0.16f
    }
}
