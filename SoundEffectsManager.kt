package com.example.mobilegame

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

val LocalPlayClick = staticCompositionLocalOf<() -> Unit> { {} }
val LocalPlaySwitch = staticCompositionLocalOf<(Boolean) -> Unit> { {} }
val LocalPlayAlienTalk = staticCompositionLocalOf<() -> Unit> { {} }

class SoundEffectsManager(context: Context) {
    private val sampleRate = 44100
    private val soundPool: SoundPool

    private var pickupId = 0
    private var placeBubbleId = 0
    private var lineClearId = 0
    private var iceCrackId = 0
    private var starCollectId = 0
    private var achievementId = 0
    private var petHeartId = 0
    private var portalGunId = 0
    private var pickaxeDiamondId = 0
    private var ufoCatchId = 0
    private var uiClickId = 0
    private var uiSwitchOnId = 0
    private var uiSwitchOffId = 0
    private var alienTalkId = 0

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(attrs)
            .build()

        runCatching {
            val dir = File(context.cacheDir, "sfx_gen").apply { mkdirs() }
            pickupId = loadSynth(File(dir, "pickup.wav"), genPickupBubble())
            placeBubbleId = loadSynth(File(dir, "crunch.wav"), genPlaceBubble())
            lineClearId = loadSynth(File(dir, "clear.wav"), genLineClearSoftBubbles())
            iceCrackId = loadSynth(File(dir, "ice.wav"), genIcePop())
            starCollectId = loadSynth(File(dir, "star.wav"), genStarBubbles())
            achievementId = loadSynth(File(dir, "ach.wav"), genAchievementBubbles())
            petHeartId = loadSynth(File(dir, "pet_heart.wav"), genPetHeart())
            portalGunId = loadSynth(File(dir, "portal_gun.wav"), genPortalGun())
            pickaxeDiamondId = loadSynth(File(dir, "pickaxe_diamond.wav"), genPickaxeDiamond())
            ufoCatchId = loadSynth(File(dir, "ufo_catch.wav"), genUfoCatch())
            uiClickId = loadSynth(File(dir, "ui_click.wav"), genUiClick())
            uiSwitchOnId = loadSynth(File(dir, "ui_sw_on.wav"), genUiSwitch(true))
            uiSwitchOffId = loadSynth(File(dir, "ui_sw_off.wav"), genUiSwitch(false))
            alienTalkId = loadSynth(File(dir, "alien_talk.wav"), genAlienTalkBlip())
        }
    }

    private fun loadSynth(file: File, samples: ShortArray): Int {
        writeWav(file, samples)
        return soundPool.load(file.absolutePath, 1)
    }

    fun playPickup(noSfx: Boolean) {
        if (noSfx || pickupId == 0) return
        soundPool.play(pickupId, 0.55f, 0.55f, 1, 0, 1.0f)
    }

    fun playPlace(noSfx: Boolean) {
        if (noSfx || placeBubbleId == 0) return
        val jitter = 0.94f + Random.nextFloat() * 0.12f
        soundPool.play(placeBubbleId, 0.72f, 0.72f, 1, 0, jitter)
    }

    fun playLineClear(combo: Int, noSfx: Boolean) {
        if (noSfx || lineClearId == 0) return
        val comboRates = floatArrayOf(1.00f, 1.08f, 1.16f, 1.25f, 1.33f, 1.42f, 1.50f)
        val idx = (combo - 1).coerceIn(0, comboRates.lastIndex)
        soundPool.play(lineClearId, 0.78f, 0.78f, 1, 0, comboRates[idx])
    }

    fun playIceCrack(noSfx: Boolean) {
        if (noSfx || iceCrackId == 0) return
        soundPool.play(iceCrackId, 0.72f, 0.72f, 1, 0, 1.0f)
    }

    fun playStarCollect(noSfx: Boolean) {
        if (noSfx || starCollectId == 0) return
        soundPool.play(starCollectId, 0.75f, 0.75f, 1, 0, 1.0f)
    }

    fun playAchievement(noSfx: Boolean) {
        if (noSfx || achievementId == 0) return
        soundPool.play(achievementId, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    fun playPetHeart(noSfx: Boolean) {
        if (noSfx || petHeartId == 0) return
        val jitter = 0.95f + Random.nextFloat() * 0.12f
        soundPool.play(petHeartId, 0.78f, 0.78f, 1, 0, jitter)
    }

    fun playPortalGun(noSfx: Boolean) {
        if (noSfx || portalGunId == 0) return
        soundPool.play(portalGunId, 0.82f, 0.82f, 1, 0, 1.0f)
    }

    fun playPickaxeDiamond(noSfx: Boolean) {
        if (noSfx || pickaxeDiamondId == 0) return
        val jitter = 0.97f + Random.nextFloat() * 0.06f
        soundPool.play(pickaxeDiamondId, 0.80f, 0.80f, 1, 0, jitter)
    }

    fun playUfoCatch(noSfx: Boolean) {
        if (noSfx || ufoCatchId == 0) return
        soundPool.play(ufoCatchId, 0.82f, 0.82f, 1, 0, 1.0f)
    }

    fun playUiClick(noSfx: Boolean) {
        if (noSfx || uiClickId == 0) return
        val jitter = 0.96f + Random.nextFloat() * 0.08f
        soundPool.play(uiClickId, 0.42f, 0.42f, 1, 0, jitter)
    }

    fun playUiSwitch(checked: Boolean, noSfx: Boolean) {
        if (noSfx) return
        val id = if (checked) uiSwitchOnId else uiSwitchOffId
        if (id == 0) return
        soundPool.play(id, 0.48f, 0.48f, 1, 0, 1.0f)
    }

    fun playAlienTalk(noSfx: Boolean) {
        if (noSfx || alienTalkId == 0) return
        val rate = 0.88f + Random.nextFloat() * 0.28f
        soundPool.play(alienTalkId, 0.34f, 0.34f, 1, 0, rate)
    }

    fun release() {
        runCatching { soundPool.release() }
    }

    // --- Базовые игровые звуки ---

    private fun genPickupBubble(): ShortArray {
        val count = (sampleRate * 0.048).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val freq = 420.0 + 480.0 * p * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 320.0)) * exp(-t * 68.0)
            val s = sin(phase) * env * 0.62
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun genPlaceBubble(): ShortArray {
        val count = (sampleRate * 0.068).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val freq = 240.0 + 390.0 * p * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 280.0)) * exp(-t * 48.0)
            val s = (sin(phase) * 0.85 + sin(phase * 2.0) * 0.15) * env * 0.72
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun genLineClearSoftBubbles(): ShortArray {
        val count = (sampleRate * 0.23).toInt()
        val out = ShortArray(count)

        // 3 быстрых приглушённых пузырька, по характеру как при постановке блока
        val onsets = doubleArrayOf(0.0, 0.048, 0.098)
        val durations = doubleArrayOf(0.072, 0.078, 0.105)
        val startFreqs = doubleArrayOf(210.0, 270.0, 335.0)
        val sweepFreqs = doubleArrayOf(250.0, 310.0, 375.0)
        val amps = doubleArrayOf(0.55, 0.68, 0.78)
        val phases = DoubleArray(onsets.size)
        val fadeSamples = sampleRate * 0.025
        var lpState = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            var raw = 0.0

            for (b in onsets.indices) {
                val lt = t - onsets[b]
                if (lt >= 0.0 && lt < durations[b]) {
                    val p = lt / durations[b]
                    val freq = startFreqs[b] + sweepFreqs[b] * p * p
                    phases[b] += 2.0 * PI * freq / sampleRate

                    val env = (1.0 - exp(-lt * 210.0)) * exp(-lt * 42.0)
                    raw += sin(phases[b]) * env * amps[b]
                }
            }

            // Мягкий low-pass фильтр для эффекта приглушённости
            lpState = lpState * 0.65 + raw * 0.35
            val tailFade = ((count - i) / fadeSamples).coerceIn(0.0, 1.0)
            val s = (lpState * tailFade).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun genIcePop(): ShortArray {
        val count = (sampleRate * 0.095).toInt()
        val out = ShortArray(count)
        var phase1 = 0.0
        var phase2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            phase1 += 2.0 * PI * (1100.0 + 950.0 * p * p) / sampleRate
            phase2 += 2.0 * PI * (1850.0 + 700.0 * p) / sampleRate
            val env = (1.0 - exp(-t * 350.0)) * exp(-t * 36.0)
            val s = (sin(phase1) * 0.65 + sin(phase2) * 0.35) * env * 0.62
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun genStarBubbles(): ShortArray {
        val count = (sampleRate * 0.25).toInt()
        val out = ShortArray(count)
        val notes = doubleArrayOf(740.0, 987.77, 1318.51)
        val phases = DoubleArray(notes.size)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for (idx in notes.indices) {
                val onset = idx * 0.048
                if (t >= onset) {
                    val lt = t - onset
                    val glide = (lt / 0.10).coerceAtMost(1.0)
                    val freq = notes[idx] * (0.88 + 0.24 * glide * glide)
                    phases[idx] += 2.0 * PI * freq / sampleRate
                    val env = (1.0 - exp(-lt * 280.0)) * exp(-lt * 19.0)
                    sample += sin(phases[idx]) * env * 0.34
                }
            }
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun genAchievementBubbles(): ShortArray {
        val count = (sampleRate * 0.34).toInt()
        val out = ShortArray(count)
        val notes = doubleArrayOf(587.33, 783.99, 1046.50)
        val phases = DoubleArray(notes.size)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for (idx in notes.indices) {
                val onset = idx * 0.072
                if (t >= onset) {
                    val lt = t - onset
                    val glide = (lt / 0.14).coerceAtMost(1.0)
                    val freq = notes[idx] * (0.90 + 0.18 * glide * glide)
                    phases[idx] += 2.0 * PI * freq / sampleRate
                    val env = (1.0 - exp(-lt * 240.0)) * exp(-lt * 13.0)
                    sample += (sin(phases[idx]) * 0.8 + sin(phases[idx] * 2.0) * 0.2) * env * 0.34
                }
            }
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    // --- Звуки пасхалок, котика, UI и речи инопланетянина ---

    private fun genUiClick(): ShortArray {
        val count = (sampleRate * 0.026).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val freq = 520.0 + 340.0 * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 480.0)) * exp(-t * 145.0)
            val s = sin(phase) * env * 0.65
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun genUiSwitch(on: Boolean): ShortArray {
        val count = (sampleRate * 0.042).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val freq = if (on) 440.0 + 360.0 * p else 680.0 - 280.0 * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 360.0)) * exp(-t * 90.0)
            val s = sin(phase) * env * 0.62
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    // Милый короткий «бульк-чирп» инопланетянина для печати текста
    private fun genAlienTalkBlip(): ShortArray {
        val count = (sampleRate * 0.045).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val freq = 460.0 + 220.0 * sin(p * PI)
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 280.0)) * exp(-t * 78.0)
            val s = (sin(phase) * 0.82 + sin(phase * 2.0) * 0.18) * env * 0.58
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun genPetHeart(): ShortArray {
        val count = (sampleRate * 0.24).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        val fadeSamples = sampleRate * 0.025

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count

            val freq = if (p < 0.38) {
                val u = p / 0.38
                640.0 + 440.0 * sin(u * PI * 0.5)
            } else {
                val u = (p - 0.38) / 0.62
                1080.0 - 340.0 * u * u
            }

            val purr = 1.0 + 0.14 * sin(2.0 * PI * 28.0 * t) * exp(-t * 14.0)
            phase += 2.0 * PI * freq / sampleRate

            val env = (1.0 - exp(-t * 55.0)) * exp(-t * 9.5) * purr
            val voice = sin(phase) * 0.70 +
                    sin(phase * 2.0) * 0.24 +
                    sin(phase * 3.0) * 0.06

            val tailFade = ((count - i) / fadeSamples).coerceIn(0.0, 1.0)
            val s = (voice * env * 0.68 * tailFade).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun genPortalGun(): ShortArray {
        val count = (sampleRate * 0.56).toInt()
        val out = ShortArray(count)
        var laserPhase = 0.0
        var portalPhase = 0.0
        var subPhase = 0.0
        val fadeSamples = sampleRate * 0.05

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count

            var shot = 0.0
            if (t < 0.14) {
                val lp = t / 0.14
                val laserFreq = 1350.0 * exp(-lp * 2.6) + 220.0
                laserPhase += 2.0 * PI * laserFreq / sampleRate
                val laserEnv = (1.0 - exp(-t * 420.0)) * exp(-t * 28.0)
                shot = (sin(laserPhase) * 0.7 + sin(laserPhase * 2.0) * 0.3) * laserEnv * 0.52
            }

            val warble = sin(2.0 * PI * (15.0 + 7.0 * sin(2.0 * PI * 3.5 * t)) * t)
            val baseFreq = 260.0 + 240.0 * sin(p * PI) + warble * 115.0
            portalPhase += 2.0 * PI * baseFreq / sampleRate
            subPhase += 2.0 * PI * (baseFreq * 0.5) / sampleRate

            val fmMod = sin(2.0 * PI * (baseFreq * 1.48) * t) * 1.35 * exp(-t * 2.2)
            val portalEnv = (1.0 - exp(-t * 26.0)) * exp(-t * 4.2)
            val vortex = (sin(portalPhase + fmMod) * 0.65 + sin(subPhase) * 0.35) * portalEnv * 0.55

            val tailFade = ((count - i) / fadeSamples).coerceIn(0.0, 1.0)
            val s = ((shot + vortex) * tailFade).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun genPickaxeDiamond(): ShortArray {
        val count = (sampleRate * 0.42).toInt()
        val out = ShortArray(count)
        val rnd = Random(1337)
        val fadeSamples = sampleRate * 0.04

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0

            if (t < 0.11) {
                val clickNoise = rnd.nextDouble(-1.0, 1.0) * exp(-t * 320.0) * 0.35
                val metal = (sin(2.0 * PI * 1680.0 * t) * 0.50 +
                        sin(2.0 * PI * 2890.0 * t) * 0.35 +
                        sin(2.0 * PI * 4210.0 * t) * 0.15) * exp(-t * 58.0) * 0.55
                sample += clickNoise + metal
            }

            val chime1Onset = 0.055
            if (t >= chime1Onset) {
                val lt = t - chime1Onset
                val env = (1.0 - exp(-lt * 320.0)) * exp(-lt * 11.5)
                val tone = sin(2.0 * PI * 987.77 * lt) * 0.72 +
                        sin(2.0 * PI * 1975.53 * lt) * 0.20 +
                        sin(2.0 * PI * 2963.30 * lt) * 0.08
                sample += tone * env * 0.48
            }

            val chime2Onset = 0.125
            if (t >= chime2Onset) {
                val lt = t - chime2Onset
                val env = (1.0 - exp(-lt * 300.0)) * exp(-lt * 9.0)
                val tone = sin(2.0 * PI * 1318.51 * lt) * 0.75 +
                        sin(2.0 * PI * 2637.02 * lt) * 0.18 +
                        sin(2.0 * PI * 3955.53 * lt) * 0.07
                sample += tone * env * 0.52
            }

            val tailFade = ((count - i) / fadeSamples).coerceIn(0.0, 1.0)
            out[i] = ((sample * tailFade).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun genUfoCatch(): ShortArray {
        val count = (sampleRate * 0.48).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var shimmerPhase = 0.0
        val fadeSamples = sampleRate * 0.045

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count

            val vib = sin(2.0 * PI * 16.5 * t) * (110.0 * (1.0 - p * 0.4))
            val freq = (860.0 * exp(-p * 1.45) + 170.0 + vib).coerceAtLeast(110.0)
            phase += 2.0 * PI * freq / sampleRate
            shimmerPhase += 2.0 * PI * (freq * 1.5) / sampleRate

            val env = (1.0 - exp(-t * 85.0)) * exp(-t * 4.4)
            val ringMod = 0.75 + 0.25 * sin(2.0 * PI * 24.0 * t)
            val wave = (sin(phase) * 0.78 + sin(shimmerPhase) * 0.22) * ringMod

            val tailFade = ((count - i) / fadeSamples).coerceIn(0.0, 1.0)
            val s = (wave * env * 0.72 * tailFade).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun writeWav(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val byteRate = sampleRate * 2
        val header = ByteArray(44)
        fun putStr(offset: Int, s: String) {
            for (i in s.indices) header[offset + i] = s[i].code.toByte()
        }
        fun putInt(offset: Int, v: Int) {
            header[offset] = (v and 0xff).toByte()
            header[offset + 1] = ((v shr 8) and 0xff).toByte()
            header[offset + 2] = ((v shr 16) and 0xff).toByte()
            header[offset + 3] = ((v shr 24) and 0xff).toByte()
        }
        fun putShort(offset: Int, v: Int) {
            header[offset] = (v and 0xff).toByte()
            header[offset + 1] = ((v shr 8) and 0xff).toByte()
        }

        putStr(0, "RIFF")
        putInt(4, 36 + dataSize)
        putStr(8, "WAVE")
        putStr(12, "fmt ")
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, sampleRate)
        putInt(28, byteRate)
        putShort(32, 2)
        putShort(34, 16)
        putStr(36, "data")
        putInt(40, dataSize)

        FileOutputStream(file).use { fos ->
            fos.write(header)
            val pcm = ByteArray(dataSize)
            for (i in samples.indices) {
                val s = samples[i].toInt()
                pcm[i * 2] = (s and 0xff).toByte()
                pcm[i * 2 + 1] = ((s shr 8) and 0xff).toByte()
            }
            fos.write(pcm)
        }
    }
}