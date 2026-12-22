package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-asset procedural PCM sound engine for immediate tactile game feedback on Android.
 * Gracefully no-ops in headless JVM/Robolectric tests or muted settings.
 */
class SoundEngine {
    @Volatile
    var enabled: Boolean = true

    @Volatile
    var musicVolume: Float = 0.80f

    @Volatile
    var sfxVolume: Float = 0.80f

    @Volatile
    var voiceVolume: Float = 0.80f

    @Volatile
    var ambientVolume: Float = 0.70f

    @Volatile
    var nightMode: Boolean = true

    @Volatile
    private var ambientRunning: Boolean = false

    private var ambientThread: Thread? = null

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "echoes-sfx").apply { isDaemon = true }
    }
    private val sampleRate = 22050

    private fun effectiveSfxGain(baseGain: Float): Float {
        if (!enabled || sfxVolume <= 0.01f) return 0f
        val drc = if (nightMode) 0.76f else 1.0f
        return (baseGain * sfxVolume * drc).coerceIn(0f, 0.72f)
    }

    private fun effectiveVoiceGain(baseGain: Float): Float {
        if (!enabled || voiceVolume <= 0.01f) return 0f
        val drc = if (nightMode) 0.82f else 1.0f
        return (baseGain * voiceVolume * drc).coerceIn(0f, 0.72f)
    }

    private fun effectiveMusicGain(baseGain: Float): Float {
        if (!enabled || musicVolume <= 0.01f) return 0f
        val drc = if (nightMode) 0.78f else 1.0f
        return (baseGain * musicVolume * drc).coerceIn(0f, 0.65f)
    }

    private fun effectiveAmbientGain(baseGain: Float): Float {
        if (!enabled || ambientVolume <= 0.01f) return 0f
        val drc = if (nightMode) 0.84f else 1.0f
        return (baseGain * ambientVolume * drc).coerceIn(0f, 0.60f)
    }

    fun setAmbientLoopActive(active: Boolean) {
        if (active && !ambientRunning) {
            ambientRunning = true
            val thread = Thread({ runAmbientLoop() }, "echoes-ambient").apply {
                isDaemon = true
            }
            ambientThread = thread
            runCatching { thread.start() }
        } else if (!active && ambientRunning) {
            ambientRunning = false
            ambientThread?.interrupt()
            ambientThread = null
        }
    }

    fun playFootstep(running: Boolean) {
        val g = effectiveSfxGain(if (running) 0.22f else 0.14f)
        if (g <= 0.001f) return
        playAsync {
            val dur = if (running) 0.055f else 0.045f
            playPcm(synthesizeNoiseThud(dur, baseFreq = if (running) 115f else 90f, gain = g))
        }
    }

    fun playJump(isDoubleJump: Boolean) {
        val g = effectiveSfxGain(if (isDoubleJump) 0.26f else 0.22f)
        if (g <= 0.001f) return
        playAsync {
            val start = if (isDoubleJump) 340f else 190f
            val end = if (isDoubleJump) 720f else 420f
            playPcm(synthesizeSweep(0.14f, start, end, gain = g))
        }
    }

    fun playLand(heavy: Boolean) {
        val g = effectiveSfxGain(if (heavy) 0.36f else 0.18f)
        if (g <= 0.001f) return
        playAsync {
            playPcm(synthesizeNoiseThud(if (heavy) 0.14f else 0.07f, baseFreq = if (heavy) 68f else 92f, gain = g))
        }
    }

    fun playDash() {
        val g = effectiveSfxGain(0.28f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeWhoosh(0.18f, gain = g)) }
    }

    fun playAttack() {
        val g = effectiveSfxGain(0.26f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeWhoosh(0.13f, gain = g, pitchBoost = 1.6f)) }
    }

    fun playEchoPulse() {
        val g = effectiveVoiceGain(0.26f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(0.45f, 392f, 587.3f, gain = g)) }
    }

    fun playShrineActivate() {
        val g = effectiveSfxGain(0.28f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(0.65f, 293.7f, 440f, gain = g)) }
    }

    fun playHit(heavy: Boolean) {
        val g = effectiveSfxGain(if (heavy) 0.38f else 0.26f)
        if (g <= 0.001f) return
        playAsync {
            playPcm(
                synthesizeNoiseThud(
                    if (heavy) 0.14f else 0.08f,
                    baseFreq = if (heavy) 95f else 155f,
                    gain = g,
                )
            )
        }
    }

    fun playParry() {
        val g = effectiveSfxGain(0.34f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(0.42f, 659.25f, 1046.5f, gain = g)) }
    }

    fun playPlayerHurt() {
        val g = effectiveSfxGain(0.36f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeSweep(0.20f, 180f, 68f, gain = g)) }
    }

    fun playHeal() {
        val g = effectiveSfxGain(0.26f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(0.55f, 349.2f, 523.25f, gain = g)) }
    }

    fun playEnemyDie() {
        val g = effectiveSfxGain(0.28f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeSweep(0.32f, 240f, 58f, gain = g)) }
    }

    fun playProjectile() {
        val g = effectiveSfxGain(0.20f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeSweep(0.14f, 560f, 240f, gain = g)) }
    }

    fun playBossRoar() {
        val g = effectiveVoiceGain(0.42f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeSweep(0.58f, 145f, 52f, gain = g)) }
    }

    fun playBossSlam() {
        val g = effectiveSfxGain(0.46f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeNoiseThud(0.28f, baseFreq = 58f, gain = g)) }
    }

    fun playBossDefeated() {
        val g = effectiveMusicGain(0.36f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(1.1f, 293.7f, 587.3f, gain = g)) }
    }

    fun playBellToll() {
        val g = effectiveAmbientGain(0.34f).coerceAtLeast(effectiveSfxGain(0.30f))
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(0.92f, 196f, 293.7f, gain = g)) }
    }

    fun playSonarWave() {
        val g = effectiveVoiceGain(0.24f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeSweep(0.32f, 480f, 190f, gain = g)) }
    }

    fun playUiClick() {
        val g = effectiveSfxGain(0.14f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeSweep(0.06f, 520f, 640f, gain = g)) }
    }

    fun playMusicPreview() {
        val g = effectiveMusicGain(0.26f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(0.36f, 220f, 329.6f, gain = g)) }
    }

    fun playVoicePreview() {
        val g = effectiveVoiceGain(0.28f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeChime(0.30f, 440f, 523.25f, gain = g)) }
    }

    fun playAmbientPreview() {
        val g = effectiveAmbientGain(0.26f)
        if (g <= 0.001f) return
        playAsync { playPcm(synthesizeWhoosh(0.28f, gain = g, pitchBoost = 0.7f)) }
    }

    fun release() {
        setAmbientLoopActive(false)
        executor.shutdownNow()
    }

    private fun runAmbientLoop() {
        var phaseA = 0.0
        var phaseB = 0.0
        var windLp = 0f
        val rng = Random(77)
        val chunkFrames = sampleRate / 4 // 0.25s chunks
        val buf = ShortArray(chunkFrames)

        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(chunkFrames * 4)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track.play()

            var tSec = 0.0
            while (ambientRunning) {
                val mGain = effectiveMusicGain(0.085f)
                val aGain = effectiveAmbientGain(0.065f)
                if (mGain <= 0.001f && aGain <= 0.001f) {
                    Thread.sleep(160L)
                    continue
                }
                for (i in 0 until chunkFrames) {
                    tSec += 1.0 / sampleRate
                    val breath = 0.65 + 0.35 * sin(tSec * 0.45)
                    // Deep D-minor dark-fantasy drone pad (D2=73.42, A2=110.0, F3=174.61)
                    phaseA += 2.0 * PI * 73.42 / sampleRate
                    phaseB += 2.0 * PI * 110.0 / sampleRate
                    val pad = (sin(phaseA) * 0.55 + sin(phaseB) * 0.35 + sin(phaseA * 2.0) * 0.10) * breath * mGain
                    // Soft nocturnal wind rustle
                    val white = rng.nextFloat() * 2f - 1f
                    windLp += (white - windLp) * 0.035f
                    val wind = windLp * (0.7 + 0.3 * sin(tSec * 0.25)) * aGain
                    buf[i] = ((pad + wind) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                }
                track.write(buf, 0, chunkFrames)
            }
        } catch (_: Throwable) {
            // Gracefully no-op in headless JVM/Robolectric tests
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }

    private fun playAsync(block: () -> Unit) {
        runCatching { executor.execute(block) }
    }

    private fun synthesizeSweep(duration: Float, f0: Float, f1: Float, gain: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val data = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(t * PI).toFloat() * exp(-t * 2.2f)
            data[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthesizeNoiseThud(duration: Float, baseFreq: Float, gain: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val data = ShortArray(count)
        val rng = Random(13)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 8.5f)
            val tone = sin(2.0 * PI * baseFreq * (1f - t * 0.45f) * i / sampleRate).toFloat()
            val grit = (rng.nextFloat() * 2f - 1f) * 0.45f
            data[i] = ((tone * 0.65f + grit * 0.35f) * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthesizeWhoosh(duration: Float, gain: Float, pitchBoost: Float = 1f): ShortArray {
        val count = (sampleRate * duration).toInt()
        val data = ShortArray(count)
        val rng = Random(29)
        var lp = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(t * PI).toFloat() * exp(-t * 2.0f)
            val white = rng.nextFloat() * 2f - 1f
            val cutoff = (0.08f + t * 0.22f * pitchBoost).coerceAtMost(0.6f)
            lp += (white - lp) * cutoff
            data[i] = (lp * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthesizeChime(duration: Float, f1: Float, f2: Float, gain: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin((t * 8f).coerceAtMost(1f) * PI * 0.5).toFloat() * exp(-t * 3.2f)
            val s = 0.55 * sin(2.0 * PI * f1 * i / sampleRate) +
                0.30 * sin(2.0 * PI * f2 * i / sampleRate) +
                0.15 * sin(2.0 * PI * (f2 * 2f) * i / sampleRate)
            data[i] = (s * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun playPcm(pcm: ShortArray) {
        val byteSize = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
        track.release()
    }
}
