package com.example.engine.render

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.util.Log
import android.view.Surface
import java.io.File

/**
 * Dedicated offscreen EGL + MediaCodec H.264 + MediaMuxer recording pipeline.
 * Renders directly from OpenGL ES on the GL thread so Clean Camera Recording
 * captures pure 3D camera output without Compose HUD overlays or watermarks.
 */
class VideoRecorderPipeline {

    private var codec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private var inputSurface: Surface? = null
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var trackIndex = -1
    private var muxerStarted = false
    private var startTimeNs = 0L
    private var frameCount = 0L

    var width: Int = 1280
        private set
    var height: Int = 720
        private set
    var outputFile: File? = null
        private set
    var isRecording: Boolean = false
        private set

    fun start(
        file: File,
        targetWidth: Int,
        targetHeight: Int,
        fps: Int,
        bitrateMbps: Int,
        display: EGLDisplay,
        context: EGLContext
    ): Boolean {
        if (isRecording) return false
        // Align to multiples of 16 for broad hardware/software H.264 encoder compatibility
        val safeW = ((targetWidth.coerceIn(640, 1920)) / 16) * 16
        val safeH = ((targetHeight.coerceIn(360, 1080)) / 16) * 16
        width = safeW
        height = safeH
        outputFile = file

        return try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, safeW, safeH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrateMbps.coerceIn(4, 28) * 1_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps.coerceIn(24, 60))
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = enc.createInputSurface()
            enc.start()

            val config = chooseRecordableConfig(display, context) ?: run {
                enc.stop()
                enc.release()
                surface.release()
                return false
            }

            val attribs = intArrayOf(EGL14.EGL_NONE)
            val eglSurf = EGL14.eglCreateWindowSurface(display, config, surface, attribs, 0)
            if (eglSurf == EGL14.EGL_NO_SURFACE) {
                enc.stop()
                enc.release()
                surface.release()
                return false
            }

            muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            codec = enc
            inputSurface = surface
            eglSurface = eglSurf
            eglDisplay = display
            trackIndex = -1
            muxerStarted = false
            startTimeNs = System.nanoTime()
            frameCount = 0L
            isRecording = true
            true
        } catch (t: Throwable) {
            Log.e("VideoRecorderPipeline", "Failed to start MediaCodec pipeline", t)
            cleanup()
            false
        }
    }

    private fun chooseRecordableConfig(display: EGLDisplay, context: EGLContext): EGLConfig? {
        val configId = IntArray(1)
        EGL14.eglQueryContext(display, context, EGL14.EGL_CONFIG_ID, configId, 0)
        val attribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, 0x0040, // EGL_OPENGL_ES3_BIT_KHR
            0x3142, 1, // EGL_RECORDABLE_ANDROID
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == 0) {
            val fallbackAttribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, 4, // ES2/3 bit
                EGL14.EGL_NONE
            )
            EGL14.eglChooseConfig(display, fallbackAttribs, 0, configs, 0, 1, numConfigs, 0)
        }
        return configs[0]
    }

    fun makeCurrentForEncode(context: EGLContext): Boolean {
        if (!isRecording || eglSurface == EGL14.EGL_NO_SURFACE) return false
        return EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, context)
    }

    fun submitEncodedFrame() {
        if (!isRecording || eglSurface == EGL14.EGL_NO_SURFACE) return
        val ptsNs = System.nanoTime() - startTimeNs
        EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, ptsNs)
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        frameCount++
        drainEncoder(false)
    }

    fun stop(): Long {
        if (!isRecording) return 0L
        isRecording = false
        try {
            codec?.signalEndOfInputStream()
            drainEncoder(true)
        } catch (t: Throwable) {
            Log.w("VideoRecorderPipeline", "Error draining encoder at stop", t)
        }
        cleanup()
        return outputFile?.length() ?: 0L
    }

    private fun drainEncoder(endOfStream: Boolean) {
        val enc = codec ?: return
        val mx = muxer ?: return
        val bufferInfo = MediaCodec.BufferInfo()

        var loops = 0
        while (loops < 30) {
            loops++
            val status = enc.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
            when {
                status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = mx.addTrack(enc.outputFormat)
                        mx.start()
                        muxerStarted = true
                    }
                }
                status >= 0 -> {
                    val encodedData = enc.getOutputBuffer(status)
                    if (encodedData != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (muxerStarted && trackIndex >= 0) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            mx.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                    }
                    enc.releaseOutputBuffer(status, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun cleanup() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY && eglSurface != EGL14.EGL_NO_SURFACE) {
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
        }
        eglSurface = EGL14.EGL_NO_SURFACE
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        codec = null
        runCatching {
            if (muxerStarted) muxer?.stop()
            muxer?.release()
        }
        muxer = null
        muxerStarted = false
        trackIndex = -1
        runCatching { inputSurface?.release() }
        inputSurface = null
    }
}
