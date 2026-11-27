package com.example.engine.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AudioSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural spatial audio synthesizer using Android AudioTrack.
 * Generates dynamic quadcopter motor harmonics, blade-pass buzz, wind rush,
 * rain patter, ambient hum, shutter clicks, and warning tones.
 */
class DroneAudioEngine {

    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    private var synthJob: Job? = null

    @Volatile private var isFlightActive = false
    @Volatile private var motorRpm = 0f
    @Volatile private var airspeed = 0f
    @Volatile private var windIntensity = 0f
    @Volatile private var rainIntensity = 0f
    @Volatile private var isUrbanEnv = true
    @Volatile private var warningActive = false
    @Volatile private var settings = AudioSettings()

    @Volatile private var oneShotShutterFrames = 0
    @Volatile private var oneShotChimeFrames = 0
    @Volatile private var oneShotChimeFreq = 880f

    fun start(scope: CoroutineScope) {
        if (synthJob?.isActive == true) return
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        runCatching {
            audioTrack = AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .apply { play() }
        }

        synthJob = scope.launch(Dispatchers.Default) {
            val bufferSize = 512
            val pcm = ShortArray(bufferSize)
            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0
            var warnPhase = 0.0
            var chimePhase = 0.0
            var lpNoise = 0f
            var warnCounter = 0

            while (isActive) {
                val track = audioTrack
                if (track == null) {
                    kotlinx.coroutines.delay(50)
                    continue
                }

                val master = settings.masterVolume
                val droneVol = if (isFlightActive) settings.droneVolume else 0f
                val envVol = if (isFlightActive) settings.environmentVolume else 0f
                val warnVol = settings.warningVolume

                val rpm = motorRpm
                val baseFreq = 115.0 + rpm * 195.0
                val windGain = (windIntensity * 0.45f + (airspeed / 30f) * 0.35f).coerceIn(0f, 0.85f)
                val rainGain = rainIntensity.coerceIn(0f, 1f) * 0.45f
                val trafficGain = if (isUrbanEnv) 0.08f else 0.02f

                for (i in 0 until bufferSize) {
                    var sample = 0f

                    // 1. Quadcopter 4-rotor harmonic + blade-pass buzz
                    if (rpm > 0.05f && droneVol > 0.01f) {
                        phase1 += 2.0 * PI * baseFreq / sampleRate
                        phase2 += 2.0 * PI * (baseFreq * 1.035) / sampleRate
                        phase3 += 2.0 * PI * (baseFreq * 2.02) / sampleRate
                        if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI
                        if (phase3 > 2.0 * PI) phase3 -= 2.0 * PI

                        val rotor = (sin(phase1) * 0.45 + sin(phase2) * 0.35 + sin(phase3) * 0.20).toFloat()
                        sample += rotor * (0.20f + rpm * 0.22f) * droneVol
                    }

                    // 2. Wind, rain & environment noise
                    val white = Random.nextFloat() * 2f - 1f
                    lpNoise += (white - lpNoise) * (0.06f + rainGain * 0.25f)
                    if (envVol > 0.01f) {
                        val windSample = lpNoise * (windGain + trafficGain)
                        val rainDrop = if (rainGain > 0.05f && Random.nextFloat() < rainGain * 0.04f) white * 0.5f else 0f
                        sample += (windSample + rainDrop) * 0.35f * envVol
                    }

                    // 3. System warning tone (intermittent 1.4kHz beep)
                    if (warningActive && isFlightActive && warnVol > 0.01f) {
                        warnCounter = (warnCounter + 1) % (sampleRate / 2)
                        if (warnCounter < sampleRate / 8) {
                            warnPhase += 2.0 * PI * 1420.0 / sampleRate
                            if (warnPhase > 2.0 * PI) warnPhase -= 2.0 * PI
                            sample += sin(warnPhase).toFloat() * 0.22f * warnVol
                        }
                    }

                    // 4. Shutter / Chime one-shots
                    if (oneShotShutterFrames > 0) {
                        oneShotShutterFrames--
                        sample += (Random.nextFloat() * 2f - 1f) * 0.38f * warnVol
                    }
                    if (oneShotChimeFrames > 0) {
                        oneShotChimeFrames--
                        chimePhase += 2.0 * PI * oneShotChimeFreq / sampleRate
                        if (chimePhase > 2.0 * PI) chimePhase -= 2.0 * PI
                        sample += sin(chimePhase).toFloat() * 0.25f * warnVol
                    }

                    val clamped = (sample * master).coerceIn(-0.95f, 0.95f)
                    pcm[i] = (clamped * 32767f).toInt().toShort()
                }

                runCatching { track.write(pcm, 0, bufferSize) }
            }
        }
    }

    fun updateState(
        flightActive: Boolean,
        motorRpmNormalized: Float,
        airspeedMs: Float,
        wind: Float,
        rain: Float,
        urban: Boolean,
        hasWarning: Boolean,
        audioSettings: AudioSettings
    ) {
        isFlightActive = flightActive
        motorRpm = motorRpmNormalized
        airspeed = airspeedMs
        windIntensity = wind
        rainIntensity = rain
        isUrbanEnv = urban
        warningActive = hasWarning
        settings = audioSettings
    }

    fun playShutterClick() {
        oneShotShutterFrames = (sampleRate * 0.045f).toInt()
    }

    fun playRecordChime(starting: Boolean) {
        oneShotChimeFreq = if (starting) 1046f else 698f
        oneShotChimeFrames = (sampleRate * 0.14f).toInt()
    }

    fun stop() {
        synthJob?.cancel()
        synthJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }
}
