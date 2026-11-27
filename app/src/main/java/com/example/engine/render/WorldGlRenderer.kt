package com.example.engine.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.EGL14
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.example.engine.physics.TerrainHeightSampler
import com.example.model.CameraSettings
import com.example.model.CustomEnvironmentConfig
import com.example.model.DroneCustomization
import com.example.model.DroneModel
import com.example.model.DroneTelemetryState
import com.example.model.EnvironmentType
import com.example.model.GraphicsSettings
import com.example.model.RecordingMode
import com.example.model.WeatherConfig
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

data class RenderSnapshot(
    val telemetry: DroneTelemetryState,
    val environment: EnvironmentType,
    val customEnv: CustomEnvironmentConfig,
    val drone: DroneModel,
    val customization: DroneCustomization,
    val timeOfDayHours: Float,
    val weather: WeatherConfig,
    val camera: CameraSettings,
    val graphics: GraphicsSettings
)

class WorldGlRenderer(
    private val snapshotProvider: () -> RenderSnapshot,
    private val onFpsUpdated: (Int) -> Unit,
    private val onEnvironmentLoaded: (EnvironmentType) -> Unit,
    private val onRenderError: (String) -> Unit
) : GLSurfaceView.Renderer {

    private var surfaceWidth = 1280
    private var surfaceHeight = 720
    private var fboWidth = 1024
    private var fboHeight = 576

    private var skyProgram = 0
    private var worldProgram = 0
    private var shadowProgram = 0
    private var waterProgram = 0
    private var rainProgram = 0
    private var postProgram = 0
    private var overlayProgram = 0

    // Shadow FBO
    private var shadowFbo = 0
    private var shadowTex = 0
    private val shadowSize = 1024

    // Scene Offscreen FBO
    private var sceneFbo = 0
    private var sceneColorTex = 0
    private var sceneDepthRb = 0

    // Static / Procedural Buffers
    private var skyVao = 0
    private var skyVertexCount = 0
    private var quadVao = 0
    private var rainVao = 0
    private val rainVertexCount = 2200

    // World Meshes
    private var worldVao = 0
    private var worldVbo = 0
    private var worldIbo = 0
    private var worldIndexCount = 0

    private var waterVao = 0
    private var waterVbo = 0
    private var waterIbo = 0
    private var waterIndexCount = 0

    // Dynamic Actors (Vehicles, Windmills, Drone)
    private var carVao = 0
    private var carIndexCount = 0
    private var bladeVao = 0
    private var bladeIndexCount = 0
    private var droneBodyVao = 0
    private var droneBodyIndexCount = 0
    private var droneRotorVao = 0
    private var droneRotorIndexCount = 0
    private var droneMeshParts: DroneMeshParts? = null

    private var currentVehicles: List<VehicleTrack> = emptyList()
    private var currentWindmills: List<Triple<Float, Float, Float>> = emptyList()

    private var loadedEnv: EnvironmentType? = null
    private var loadedCustomEnv: CustomEnvironmentConfig? = null
    private var loadedDroneId: String? = null
    private var loadedDroneBodyColor: Long = 0L
    private var loadedDroneAccentColor: Long = 0L

    // Matrices
    private val viewMat = FloatArray(16)
    private val projMat = FloatArray(16)
    private val viewProjMat = FloatArray(16)
    private val lightViewMat = FloatArray(16)
    private val lightProjMat = FloatArray(16)
    private val lightMvpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val identityMat = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    private var startTimeNs = System.nanoTime()
    private var fpsFrames = 0
    private var fpsLastCheckNs = System.nanoTime()
    private var adaptiveScaleAdjust = 1.0f

    // Photo & Clean Video Recording State (accessed on GL thread)
    @Volatile private var pendingPhotoFile: File? = null
    @Volatile private var pendingPhotoCallback: ((Boolean, Int, Int, Long) -> Unit)? = null

    private val videoPipeline = VideoRecorderPipeline()
    @Volatile private var pendingRecStart: PendingRecStart? = null
    @Volatile private var pendingRecStopCallback: ((Long) -> Unit)? = null

    // Telemetry Overlay Bitmap/Texture (ONLY used if user explicitly selects TELEMETRY_OVERLAY mode)
    private var overlayTexId = 0
    private var overlayBitmap: Bitmap? = null
    private var overlayCanvas: Canvas? = null
    private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 26f
        typeface = Typeface.MONOSPACE
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }
    private val overlayBgPaint = Paint().apply {
        color = Color.argb(150, 7, 11, 20)
    }

    private data class PendingRecStart(
        val file: File,
        val width: Int,
        val height: Int,
        val fps: Int,
        val bitrateMbps: Int
    )

    fun requestPhotoCapture(file: File, onComplete: (Boolean, Int, Int, Long) -> Unit) {
        pendingPhotoCallback = onComplete
        pendingPhotoFile = file
    }

    fun requestStartRecording(file: File, width: Int, height: Int, fps: Int, bitrateMbps: Int) {
        pendingRecStart = PendingRecStart(file, width, height, fps, bitrateMbps)
    }

    fun requestStopRecording(onStopped: (Long) -> Unit) {
        pendingRecStopCallback = onStopped
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        runCatching {
            GLES30.glEnable(GLES30.GL_DEPTH_TEST)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glCullFace(GLES30.GL_BACK)

            skyProgram = ShaderLibrary.compileProgram(ShaderLibrary.SKY_VERTEX, ShaderLibrary.SKY_FRAGMENT)
            worldProgram = ShaderLibrary.compileProgram(ShaderLibrary.WORLD_VERTEX, ShaderLibrary.WORLD_FRAGMENT)
            shadowProgram = ShaderLibrary.compileProgram(ShaderLibrary.SHADOW_VERTEX, ShaderLibrary.SHADOW_FRAGMENT)
            waterProgram = ShaderLibrary.compileProgram(ShaderLibrary.WATER_VERTEX, ShaderLibrary.WATER_FRAGMENT)
            rainProgram = ShaderLibrary.compileProgram(ShaderLibrary.RAIN_VERTEX, ShaderLibrary.RAIN_FRAGMENT)
            postProgram = ShaderLibrary.compileProgram(ShaderLibrary.POST_VERTEX, ShaderLibrary.POST_FRAGMENT)
            overlayProgram = ShaderLibrary.compileProgram(ShaderLibrary.POST_VERTEX, ShaderLibrary.OVERLAY_FRAGMENT)

            initShadowFbo()
            initQuadAndSkyAndRain()
            initDynamicActorMeshes()
            initOverlayTexture()

            // Force world reload on fresh GL context
            loadedEnv = null
            loadedDroneId = null
        }.onFailure {
            Log.e("WorldGlRenderer", "Surface init failed", it)
            onRenderError(it.message ?: "OpenGL ES initialization failed")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        val snap = snapshotProvider()
        rebuildSceneFbo(snap.graphics)
    }

    override fun onDrawFrame(gl: GL10?) {
        val snap = snapshotProvider()
        val nowNs = System.nanoTime()
        val timeSec = (nowNs - startTimeNs) / 1_000_000_000f

        // FPS Tracking & Thermal/Frame-time Adaptive Quality
        fpsFrames++
        if (nowNs - fpsLastCheckNs >= 600_000_000L) {
            val fps = ((fpsFrames * 1_000_000_000L) / (nowNs - fpsLastCheckNs)).toInt()
            onFpsUpdated(fps)
            if (snap.graphics.adaptiveQuality) {
                adaptiveScaleAdjust = when {
                    fps < 22 -> (adaptiveScaleAdjust - 0.1f).coerceAtLeast(0.60f)
                    fps > 52 -> (adaptiveScaleAdjust + 0.05f).coerceAtMost(1.0f)
                    else -> adaptiveScaleAdjust
                }
            } else {
                adaptiveScaleAdjust = 1.0f
            }
            fpsFrames = 0
            fpsLastCheckNs = nowNs
        }

        // Check if Environment changed -> rebuild VBOs
        if (loadedEnv != snap.environment || (snap.environment == EnvironmentType.CUSTOM && loadedCustomEnv != snap.customEnv)) {
            rebuildWorldBuffers(snap.environment, snap.customEnv)
            loadedEnv = snap.environment
            loadedCustomEnv = snap.customEnv
            onEnvironmentLoaded(snap.environment)
        }

        // Check if Drone model/customization changed
        if (loadedDroneId != snap.drone.id ||
            loadedDroneBodyColor != snap.customization.bodyColorHex ||
            loadedDroneAccentColor != snap.customization.accentColorHex
        ) {
            rebuildDroneBuffers(snap.drone, snap.customization)
            loadedDroneId = snap.drone.id
            loadedDroneBodyColor = snap.customization.bodyColorHex
            loadedDroneAccentColor = snap.customization.accentColorHex
        }

        // Check if FBO resolution scale changed
        val targetFboW = (surfaceWidth * snap.graphics.renderScale * adaptiveScaleAdjust).toInt().coerceIn(320, 2560)
        val targetFboH = (surfaceHeight * snap.graphics.renderScale * adaptiveScaleAdjust).toInt().coerceIn(200, 1600)
        if (kotlin.math.abs(targetFboW - fboWidth) > 32 || kotlin.math.abs(targetFboH - fboHeight) > 32) {
            rebuildSceneFbo(snap.graphics)
        }

        // Handle Video Recording Start / Stop requests on GL thread
        val recReq = pendingRecStart
        if (recReq != null) {
            pendingRecStart = null
            val display = EGL14.eglGetCurrentDisplay()
            val context = EGL14.eglGetCurrentContext()
            videoPipeline.start(recReq.file, recReq.width, recReq.height, recReq.fps, recReq.bitrateMbps, display, context)
        }
        val stopCb = pendingRecStopCallback
        if (stopCb != null) {
            pendingRecStopCallback = null
            val size = videoPipeline.stop()
            stopCb(size)
        }

        // Compute Sun, Sky, Atmosphere, Lightning
        val atmos = computeAtmosphere(snap.timeOfDayHours, snap.weather, timeSec)
        val camState = computeCameraMatrices(snap, fboWidth.toFloat() / fboHeight.toFloat())

        // 1. Shadow Pass
        if (snap.graphics.shadowQuality > 0 && worldIndexCount > 0) {
            renderShadowPass(camState.camX, camState.camZ, atmos.sunDir)
        }

        // 2. Render Pure 3D World into Offscreen Scene FBO (no HUD!)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo)
        GLES30.glViewport(0, 0, fboWidth, fboHeight)
        GLES30.glClearColor(atmos.horizonR, atmos.horizonG, atmos.horizonB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        renderSkyDome(camState, atmos, snap.weather, timeSec)
        renderWorldPass(camState, atmos, snap, timeSec)
        if (waterIndexCount > 0) {
            renderWaterPass(camState, atmos, snap, timeSec)
        }
        if (snap.camera.chaseCameraEnabled) {
            renderDroneInWorld(snap)
        }
        if (snap.weather.rainIntensity > 0.05f && snap.graphics.effectsQuality > 0) {
            renderRainPass(camState, snap, timeSec)
        }

        // 3. Post-Process Optics Pass -> Screen (Framebuffer 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        renderPostProcessQuad(snap, timeSec)

        // 4. Clean Photo Capture (reads pure 3D camera output from screen/post FBO without Compose HUD!)
        val photoFile = pendingPhotoFile
        if (photoFile != null) {
            pendingPhotoFile = null
            captureCleanPhoto(photoFile, snap)
        }

        // 5. Clean Video Recording Pipeline (offscreen MediaCodec EGLSurface, zero Compose UI!)
        if (videoPipeline.isRecording) {
            val display = EGL14.eglGetCurrentDisplay()
            val prevDraw = EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW)
            val prevRead = EGL14.eglGetCurrentSurface(EGL14.EGL_READ)
            val context = EGL14.eglGetCurrentContext()
            if (videoPipeline.makeCurrentForEncode(context)) {
                GLES30.glViewport(0, 0, videoPipeline.width, videoPipeline.height)
                renderPostProcessQuad(snap, timeSec)
                if (snap.camera.recordingMode == RecordingMode.TELEMETRY_OVERLAY) {
                    renderTelemetryOverlayPass(snap)
                }
                videoPipeline.submitEncodedFrame()
                EGL14.eglMakeCurrent(display, prevDraw, prevRead, context)
                GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
            }
        }
    }

    private fun captureCleanPhoto(file: File, snap: RenderSnapshot) {
        val w = surfaceWidth.coerceIn(320, 1920)
        val h = surfaceHeight.coerceIn(200, 1080)
        val buf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
        GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        val pixels = IntArray(w * h)
        buf.asIntBuffer().get(pixels)
        // Flip vertically and swap RGBA -> ARGB
        val flipped = IntArray(w * h)
        for (y in 0 until h) {
            val srcRow = (h - 1 - y) * w
            val dstRow = y * w
            for (x in 0 until w) {
                val c = pixels[srcRow + x]
                val r = c and 0xFF
                val g = (c shr 8) and 0xFF
                val b = (c shr 16) and 0xFF
                val a = (c shr 24) and 0xFF
                flipped[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val bmp = Bitmap.createBitmap(flipped, w, h, Bitmap.Config.ARGB_8888)
        var ok = false
        var fileSize = 0L
        runCatching {
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 94, out)
            }
            fileSize = file.length()
            ok = fileSize > 0L
        }
        bmp.recycle()
        pendingPhotoCallback?.invoke(ok, w, h, fileSize)
        pendingPhotoCallback = null
    }

    private data class AtmosphereState(
        val sunDir: FloatArray,
        val sunR: Float, val sunG: Float, val sunB: Float,
        val zenithR: Float, val zenithG: Float, val zenithB: Float,
        val horizonR: Float, val horizonG: Float, val horizonB: Float,
        val skyAmbR: Float, val skyAmbG: Float, val skyAmbB: Float,
        val groundAmbR: Float, val groundAmbG: Float, val groundAmbB: Float,
        val nightFactor: Float,
        val lightning: Float
    )

    private fun computeAtmosphere(hours: Float, weather: WeatherConfig, timeSec: Float): AtmosphereState {
        // Sun elevation curve: peaks at 12:30, rises ~6:00, sets ~18:45
        val angleRad = ((hours - 6f) / 24f) * 2f * PI.toFloat()
        val sunY = sin(angleRad)
        val sunX = cos(angleRad) * 0.85f
        val sunZ = -0.52f
        val len = kotlin.math.sqrt(sunX * sunX + sunY * sunY + sunZ * sunZ).coerceAtLeast(0.001f)
        val dir = floatArrayOf(sunX / len, sunY / len, sunZ / len)

        val dayFactor = ((sunY + 0.12f) / 0.45f).coerceIn(0f, 1f)
        val nightFactor = (1f - dayFactor).coerceIn(0f, 1f)
        val golden = (1f - kotlin.math.abs(sunY - 0.08f) / 0.25f).coerceIn(0f, 1f)
        val overcast = (weather.cloudDensity * 0.65f + weather.rainIntensity * 0.35f).coerceIn(0f, 0.9f)

        val sunR = lerp(lerp(0.18f, 1.0f, dayFactor), 1.0f, golden * 0.65f) * (1f - overcast * 0.55f)
        val sunG = lerp(lerp(0.22f, 0.95f, dayFactor), 0.58f, golden * 0.70f) * (1f - overcast * 0.55f)
        val sunB = lerp(lerp(0.35f, 0.90f, dayFactor), 0.32f, golden * 0.75f) * (1f - overcast * 0.45f)

        val zenithR = lerp(lerp(0.02f, 0.14f, dayFactor), 0.16f, overcast)
        val zenithG = lerp(lerp(0.04f, 0.36f, dayFactor), 0.20f, overcast)
        val zenithB = lerp(lerp(0.10f, 0.78f, dayFactor), 0.28f, overcast)

        var horR = lerp(lerp(0.04f, 0.58f, dayFactor), 0.95f, golden * 0.55f)
        var horG = lerp(lerp(0.07f, 0.76f, dayFactor), 0.56f, golden * 0.55f)
        var horB = lerp(lerp(0.14f, 0.92f, dayFactor), 0.42f, golden * 0.55f)
        horR = lerp(horR, lerp(0.08f, 0.45f, dayFactor), overcast)
        horG = lerp(horG, lerp(0.10f, 0.48f, dayFactor), overcast)
        horB = lerp(horB, lerp(0.15f, 0.54f, dayFactor), overcast)

        // Periodic lightning flash in Storm simulation
        val lightning = if (weather.rainIntensity > 0.85f && weather.windIntensity > 0.85f) {
            val pulse = sin(timeSec * 0.9f) * sin(timeSec * 7.3f)
            if (pulse > 0.94f) (pulse - 0.94f) * 16f else 0f
        } else 0f

        return AtmosphereState(
            sunDir = dir,
            sunR = sunR, sunG = sunG, sunB = sunB,
            zenithR = zenithR, zenithG = zenithG, zenithB = zenithB,
            horizonR = horR, horizonG = horG, horizonB = horB,
            skyAmbR = lerp(0.08f, 0.42f, dayFactor),
            skyAmbG = lerp(0.11f, 0.52f, dayFactor),
            skyAmbB = lerp(0.20f, 0.68f, dayFactor),
            groundAmbR = lerp(0.04f, 0.20f, dayFactor),
            groundAmbG = lerp(0.05f, 0.20f, dayFactor),
            groundAmbB = lerp(0.08f, 0.18f, dayFactor),
            nightFactor = nightFactor,
            lightning = lightning
        )
    }

    private data class CameraFrameState(
        val camX: Float, val camY: Float, val camZ: Float
    )

    private fun computeCameraMatrices(snap: RenderSnapshot, aspect: Float): CameraFrameState {
        val t = snap.telemetry
        val fovBase = if (snap.camera.chaseCameraEnabled) 64f else 72f
        val fov = (fovBase / snap.camera.zoomFactor.coerceIn(1f, 8f)).coerceIn(9f, 95f)
        Matrix.perspectiveM(projMat, 0, fov, aspect, 0.3f, snap.graphics.drawDistanceMeters * 1.4f)

        val camX: Float
        val camY: Float
        val camZ: Float

        val totalYawRad = Math.toRadians((t.yawDeg + t.gimbalYawDeg).toDouble())
        val pitchRad = Math.toRadians(t.gimbalPitchDeg.toDouble())
        val forwardX = (sin(totalYawRad) * cos(pitchRad)).toFloat()
        val forwardY = sin(pitchRad).toFloat()
        val forwardZ = (-cos(totalYawRad) * cos(pitchRad)).toFloat()

        if (snap.camera.chaseCameraEnabled) {
            val yawOnlyRad = Math.toRadians(t.yawDeg.toDouble())
            val backX = -sin(yawOnlyRad).toFloat()
            val backZ = cos(yawOnlyRad).toFloat()
            camX = t.posX + backX * 4.2f
            camY = (t.posY + 1.55f).coerceAtLeast(t.groundElevation + 0.6f)
            camZ = t.posZ + backZ * 4.2f
            Matrix.setLookAtM(
                viewMat, 0,
                camX, camY, camZ,
                t.posX + sin(yawOnlyRad).toFloat() * 4f, t.posY + 0.2f, t.posZ - cos(yawOnlyRad).toFloat() * 4f,
                0f, 1f, 0f
            )
        } else {
            camX = t.posX
            camY = t.posY + 0.08f
            camZ = t.posZ
            // Subtle acro roll in manual mode; 3-axis gimbal stabilizes horizon in standard modes
            val rollRad = if (t.flightMode.autoLevel) 0.0 else Math.toRadians((t.rollDeg * 0.45f).toDouble())
            val upX = sin(rollRad).toFloat()
            val upY = cos(rollRad).toFloat()
            Matrix.setLookAtM(
                viewMat, 0,
                camX, camY, camZ,
                camX + forwardX * 20f, camY + forwardY * 20f, camZ + forwardZ * 20f,
                upX, upY, 0f
            )
        }

        Matrix.multiplyMM(viewProjMat, 0, projMat, 0, viewMat, 0)
        return CameraFrameState(camX, camY, camZ)
    }

    private fun renderShadowPass(focusX: Float, focusZ: Float, sunDir: FloatArray) {
        val ly = max(sunDir[1], 0.18f)
        val lx = focusX + sunDir[0] * 180f
        val lz = focusZ + sunDir[2] * 180f
        Matrix.setLookAtM(lightViewMat, 0, lx, ly * 180f, lz, focusX, 0f, focusZ, 0f, 1f, 0f)
        Matrix.orthoM(lightProjMat, 0, -150f, 150f, -150f, 150f, 20f, 450f)
        Matrix.multiplyMM(lightMvpMat, 0, lightProjMat, 0, lightViewMat, 0)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glViewport(0, 0, shadowSize, shadowSize)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(shadowProgram)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(shadowProgram, "uLightMvp"), 1, false, lightMvpMat, 0)
        GLES30.glBindVertexArray(worldVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, worldIndexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)
    }

    private fun renderSkyDome(cam: CameraFrameState, atmos: AtmosphereState, weather: WeatherConfig, timeSec: Float) {
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glCullFace(GLES30.GL_FRONT)
        GLES30.glUseProgram(skyProgram)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(skyProgram, "uViewProj"), 1, false, viewProjMat, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProgram, "uCamPos"), cam.camX, cam.camY, cam.camZ)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProgram, "uSunDir"), atmos.sunDir[0], atmos.sunDir[1], atmos.sunDir[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProgram, "uSunColor"), atmos.sunR, atmos.sunG, atmos.sunB)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProgram, "uZenithColor"), atmos.zenithR, atmos.zenithG, atmos.zenithB)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProgram, "uHorizonColor"), atmos.horizonR, atmos.horizonG, atmos.horizonB)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProgram, "uNightFactor"), atmos.nightFactor)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProgram, "uCloudDensity"), weather.cloudDensity)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProgram, "uFogDensity"), weather.fogDensity)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProgram, "uTime"), timeSec)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProgram, "uLightning"), atmos.lightning)

        GLES30.glBindVertexArray(skyVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, skyVertexCount)
        GLES30.glBindVertexArray(0)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glDepthFunc(GLES30.GL_LESS)
    }

    private fun renderWorldPass(cam: CameraFrameState, atmos: AtmosphereState, snap: RenderSnapshot, timeSec: Float) {
        if (worldIndexCount == 0) return
        GLES30.glUseProgram(worldProgram)
        bindWorldUniforms(cam, atmos, snap, identityMat)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(worldProgram, "uShadowMap"), 0)

        GLES30.glBindVertexArray(worldVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, worldIndexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)

        // Render moving 3D vehicles
        if (currentVehicles.isNotEmpty() && carIndexCount > 0) {
            val uModelLoc = GLES30.glGetUniformLocation(worldProgram, "uModel")
            GLES30.glBindVertexArray(carVao)
            for (v in currentVehicles) {
                val travel = ((timeSec * v.speed + v.phase) % (v.range * 2f)) - v.range
                val vx = v.startX + v.dirX * travel
                val vz = v.startZ + v.dirZ * travel
                val gy = TerrainHeightSampler.sampleGroundHeight(snap.environment, vx, vz, snap.customEnv)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, vx, gy + 0.15f, vz)
                if (kotlin.math.abs(v.dirX) > 0.5f) {
                    Matrix.rotateM(modelMat, 0, if (v.dirX > 0f) 90f else -90f, 0f, 1f, 0f)
                } else if (v.dirZ < 0f) {
                    Matrix.rotateM(modelMat, 0, 180f, 0f, 1f, 0f)
                }
                if (v.isTruck) Matrix.scaleM(modelMat, 0, 1.35f, 1.55f, 2.2f)
                GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMat, 0)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, carIndexCount, GLES30.GL_UNSIGNED_INT, 0)
            }
            GLES30.glBindVertexArray(0)
        }

        // Render spinning wind turbine blades (Countryside)
        if (currentWindmills.isNotEmpty() && bladeIndexCount > 0) {
            val uModelLoc = GLES30.glGetUniformLocation(worldProgram, "uModel")
            GLES30.glBindVertexArray(bladeVao)
            val rotAngle = (timeSec * (45f + snap.weather.windIntensity * 120f)) % 360f
            for ((wx, wy, wz) in currentWindmills) {
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, wx, wy, wz)
                Matrix.rotateM(modelMat, 0, rotAngle, 0f, 0f, 1f)
                GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMat, 0)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, bladeIndexCount, GLES30.GL_UNSIGNED_INT, 0)
            }
            GLES30.glBindVertexArray(0)
        }
    }

    private fun renderDroneInWorld(snap: RenderSnapshot) {
        val parts = droneMeshParts ?: return
        if (droneBodyIndexCount == 0) return
        val t = snap.telemetry
        GLES30.glUseProgram(worldProgram)
        val uModelLoc = GLES30.glGetUniformLocation(worldProgram, "uModel")

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, t.posX, t.posY, t.posZ)
        Matrix.rotateM(modelMat, 0, -t.yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, t.pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, -t.rollDeg, 0f, 0f, 1f)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMat, 0)

        GLES30.glBindVertexArray(droneBodyVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, droneBodyIndexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)

        // Draw 4 spinning rotors
        val rotorMat = FloatArray(16)
        GLES30.glBindVertexArray(droneRotorVao)
        parts.rotorOffsets.forEachIndexed { idx, (rx, ry, rz) ->
            System.arraycopy(modelMat, 0, rotorMat, 0, 16)
            Matrix.translateM(rotorMat, 0, rx, ry, rz)
            val spin = if (idx % 2 == 0) t.rotorAngleDeg else -t.rotorAngleDeg
            Matrix.rotateM(rotorMat, 0, spin, 0f, 1f, 0f)
            GLES30.glUniformMatrix4fv(uModelLoc, 1, false, rotorMat, 0)
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, droneRotorIndexCount, GLES30.GL_UNSIGNED_INT, 0)
        }
        GLES30.glBindVertexArray(0)
    }

    private fun bindWorldUniforms(cam: CameraFrameState, atmos: AtmosphereState, snap: RenderSnapshot, model: FloatArray) {
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(worldProgram, "uModel"), 1, false, model, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(worldProgram, "uViewProj"), 1, false, viewProjMat, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(worldProgram, "uLightMvp"), 1, false, lightMvpMat, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(worldProgram, "uCamPos"), cam.camX, cam.camY, cam.camZ)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(worldProgram, "uSunDir"), atmos.sunDir[0], atmos.sunDir[1], atmos.sunDir[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(worldProgram, "uSunColor"), atmos.sunR, atmos.sunG, atmos.sunB)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(worldProgram, "uSkyAmbient"), atmos.skyAmbR, atmos.skyAmbG, atmos.skyAmbB)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(worldProgram, "uGroundAmbient"), atmos.groundAmbR, atmos.groundAmbG, atmos.groundAmbB)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(worldProgram, "uHorizonColor"), atmos.horizonR, atmos.horizonG, atmos.horizonB)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(worldProgram, "uNightFactor"), atmos.nightFactor)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(worldProgram, "uFogDensity"), snap.weather.fogDensity)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(worldProgram, "uRainIntensity"), snap.weather.rainIntensity)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(worldProgram, "uDrawDistance"), snap.graphics.drawDistanceMeters)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(worldProgram, "uShadowEnabled"), if (snap.graphics.shadowQuality > 0) 1f else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(worldProgram, "uLightning"), atmos.lightning)
    }

    private fun renderWaterPass(cam: CameraFrameState, atmos: AtmosphereState, snap: RenderSnapshot, timeSec: Float) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUseProgram(waterProgram)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(waterProgram, "uViewProj"), 1, false, viewProjMat, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(waterProgram, "uCamPos"), cam.camX, cam.camY, cam.camZ)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(waterProgram, "uSunDir"), atmos.sunDir[0], atmos.sunDir[1], atmos.sunDir[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(waterProgram, "uSunColor"), atmos.sunR, atmos.sunG, atmos.sunB)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(waterProgram, "uHorizonColor"), atmos.horizonR, atmos.horizonG, atmos.horizonB)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(waterProgram, "uZenithColor"), atmos.zenithR, atmos.zenithG, atmos.zenithB)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(waterProgram, "uTime"), timeSec)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(waterProgram, "uWindSpeed"), snap.telemetry.windSpeedMs)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(waterProgram, "uFogDensity"), snap.weather.fogDensity)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(waterProgram, "uDrawDistance"), snap.graphics.drawDistanceMeters)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(waterProgram, "uReflectionQuality"), snap.graphics.reflectionQuality.toFloat())

        GLES30.glBindVertexArray(waterVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, waterIndexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun renderRainPass(cam: CameraFrameState, snap: RenderSnapshot, timeSec: Float) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUseProgram(rainProgram)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(rainProgram, "uViewProj"), 1, false, viewProjMat, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(rainProgram, "uCamPos"), cam.camX, cam.camY, cam.camZ)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(rainProgram, "uTime"), timeSec)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(rainProgram, "uWindX"), snap.weather.windIntensity * 4.5f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(rainProgram, "uWindZ"), snap.weather.windIntensity * 2.5f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(rainProgram, "uRainAlpha"), (0.25f + snap.weather.rainIntensity * 0.45f))

        val count = (rainVertexCount * snap.weather.rainIntensity).toInt().coerceIn(200, rainVertexCount) and 0x7FFFFFFE
        GLES30.glBindVertexArray(rainVao)
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, count)
        GLES30.glBindVertexArray(0)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun renderPostProcessQuad(snap: RenderSnapshot, timeSec: Float) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glUseProgram(postProgram)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneColorTex)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(postProgram, "uSceneTex"), 0)
        GLES30.glUniform2f(GLES30.glGetUniformLocation(postProgram, "uTexelSize"), 1f / fboWidth, 1f / fboHeight)

        // Exposure from Camera Settings (Auto vs Manual ISO / Shutter / EV)
        val cam = snap.camera
        val evMult = 2.0f.pow(cam.evCompensation)
        val manualGain = if (cam.autoExposure) 1.0f else {
            ((cam.iso / 200f) * (60f / cam.shutterSpeedDenom.coerceAtLeast(24))).coerceIn(0.25f, 3.8f)
        }
        GLES30.glUniform1f(GLES30.glGetUniformLocation(postProgram, "uExposureMult"), (1.15f * evMult * manualGain))

        // White Balance Kelvin Tint
        val (wbR, wbG, wbB) = kelvinToRgbMult(cam.whiteBalanceKelvin)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(postProgram, "uWhiteBalanceMult"), wbR, wbG, wbB)

        // Focus Simulation Blur
        val focusBlur = if (cam.autoFocus) 0f else ((0.85f - cam.manualFocusDistance).let { kotlin.math.abs(it) } * 1.4f).coerceIn(0f, 1.2f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(postProgram, "uFocusBlur"), focusBlur)

        // High-ISO Sensor Grain
        val grain = if (!cam.autoExposure && cam.iso >= 1600) ((cam.iso - 800) / 6400f) * 0.08f else 0f
        GLES30.glUniform1f(GLES30.glGetUniformLocation(postProgram, "uIsoGrain"), grain)

        GLES30.glUniform1f(GLES30.glGetUniformLocation(postProgram, "uFxaaEnabled"), if (snap.graphics.antiAliasing) 1f else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(postProgram, "uSignalNoise"), snap.telemetry.signalDegradationAmount)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(postProgram, "uTime"), timeSec)

        GLES30.glBindVertexArray(quadVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        GLES30.glBindVertexArray(0)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun renderTelemetryOverlayPass(snap: RenderSnapshot) {
        val bmp = overlayBitmap ?: return
        val canvas = overlayCanvas ?: return
        bmp.eraseColor(Color.TRANSPARENT)
        val t = snap.telemetry
        canvas.drawRect(0f, bmp.height - 54f, bmp.width.toFloat(), bmp.height.toFloat(), overlayBgPaint)
        val text = String.format(
            "ALT %.1fm | SPD %.1fm/s | DIST %.0fm | HDG %.0f° %s | BAT %.0f%% | GPS %d",
            t.altitudeAgl, t.horizontalSpeedMs, t.distanceFromHomeM, t.headingNormalized,
            t.headingCardinal, t.battery.percent, t.gpsSatellites
        )
        canvas.drawText(text, 24f, bmp.height - 18f, overlayPaint)

        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUseProgram(overlayProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, overlayTexId)
        GLUtils.texSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, bmp)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(overlayProgram, "uOverlayTex"), 0)
        GLES30.glBindVertexArray(quadVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        GLES30.glBindVertexArray(0)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun kelvinToRgbMult(kelvin: Int): Triple<Float, Float, Float> {
        val norm = ((kelvin - 5600) / 3000f).coerceIn(-1f, 1f)
        val r = (1.0f + norm * 0.22f).coerceIn(0.75f, 1.28f)
        val g = 1.0f
        val b = (1.0f - norm * 0.24f).coerceIn(0.72f, 1.28f)
        return Triple(r, g, b)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    private fun initShadowFbo() {
        val fbos = IntArray(1); GLES30.glGenFramebuffers(1, fbos, 0); shadowFbo = fbos[0]
        val texs = IntArray(1); GLES30.glGenTextures(1, texs, 0); shadowTex = texs[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT16, shadowSize, shadowSize, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_SHORT, null)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, shadowTex, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun rebuildSceneFbo(graphics: GraphicsSettings) {
        if (sceneFbo != 0) {
            GLES30.glDeleteFramebuffers(1, intArrayOf(sceneFbo), 0)
            GLES30.glDeleteTextures(1, intArrayOf(sceneColorTex), 0)
            GLES30.glDeleteRenderbuffers(1, intArrayOf(sceneDepthRb), 0)
        }
        fboWidth = (surfaceWidth * graphics.renderScale * adaptiveScaleAdjust).toInt().coerceIn(320, 2560)
        fboHeight = (surfaceHeight * graphics.renderScale * adaptiveScaleAdjust).toInt().coerceIn(200, 1600)

        val fbos = IntArray(1); GLES30.glGenFramebuffers(1, fbos, 0); sceneFbo = fbos[0]
        val texs = IntArray(1); GLES30.glGenTextures(1, texs, 0); sceneColorTex = texs[0]
        val rbs = IntArray(1); GLES30.glGenRenderbuffers(1, rbs, 0); sceneDepthRb = rbs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneColorTex)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, fboWidth, fboHeight, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, sceneDepthRb)
        GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT16, fboWidth, fboHeight)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, sceneColorTex, 0)
        GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, sceneDepthRb)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun initOverlayTexture() {
        val bmp = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
        overlayBitmap = bmp
        overlayCanvas = Canvas(bmp)
        val texs = IntArray(1)
        GLES30.glGenTextures(1, texs, 0)
        overlayTexId = texs[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, overlayTexId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
    }

    private fun initQuadAndSkyAndRain() {
        // Fullscreen Quad
        val quad = floatArrayOf(
            -1f, -1f, 0f, 0f,  1f, -1f, 1f, 0f,  1f, 1f, 1f, 1f,
            -1f, -1f, 0f, 0f,  1f, 1f, 1f, 1f,  -1f, 1f, 0f, 1f
        )
        val qVao = IntArray(1); GLES30.glGenVertexArrays(1, qVao, 0); quadVao = qVao[0]
        val qVbo = IntArray(1); GLES30.glGenBuffers(1, qVbo, 0)
        GLES30.glBindVertexArray(quadVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, qVbo[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quad.size * 4, toFloatBuffer(quad), GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, 8)
        GLES30.glBindVertexArray(0)

        // Sky Unit Cube (drawn inward)
        val s = 1f
        val skyVerts = floatArrayOf(
            -s, s, -s, -s, -s, -s, s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s,
            -s, -s, s, -s, -s, -s, -s, s, -s, -s, s, -s, -s, s, s, -s, -s, s,
            s, -s, -s, s, -s, s, s, s, s, s, s, s, s, s, -s, s, -s, -s,
            -s, -s, s, -s, s, s, s, s, s, s, s, s, s, -s, s, -s, -s, s,
            -s, s, -s, s, s, -s, s, s, s, s, s, s, -s, s, s, -s, s, -s,
            -s, -s, -s, -s, -s, s, s, -s, -s, s, -s, -s, -s, -s, s, s, -s, s
        )
        skyVertexCount = skyVerts.size / 3
        val sVao = IntArray(1); GLES30.glGenVertexArrays(1, sVao, 0); skyVao = sVao[0]
        val sVbo = IntArray(1); GLES30.glGenBuffers(1, sVbo, 0)
        GLES30.glBindVertexArray(skyVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, sVbo[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, skyVerts.size * 4, toFloatBuffer(skyVerts), GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        GLES30.glBindVertexArray(0)

        // Rain line pairs
        val rng = Random(777)
        val rainData = FloatArray(rainVertexCount * 3)
        var idx = 0
        repeat(rainVertexCount / 2) {
            val rx = rng.nextFloat()
            val ry = rng.nextFloat()
            val rz = rng.nextFloat()
            rainData[idx++] = rx; rainData[idx++] = ry; rainData[idx++] = rz
            rainData[idx++] = rx; rainData[idx++] = ry + 0.045f; rainData[idx++] = rz
        }
        val rVao = IntArray(1); GLES30.glGenVertexArrays(1, rVao, 0); rainVao = rVao[0]
        val rVbo = IntArray(1); GLES30.glGenBuffers(1, rVbo, 0)
        GLES30.glBindVertexArray(rainVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, rVbo[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, rainData.size * 4, toFloatBuffer(rainData), GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        GLES30.glBindVertexArray(0)
    }

    private fun initDynamicActorMeshes() {
        // Car mesh with glowing headlights (+Z) & taillights (-Z)
        val carGeo = GeometryAccumulator()
        carGeo.addBox(0f, 0.55f, 0f, 1.9f, 0.7f, 4.2f, 0.25f, 0.42f, 0.68f, 0.22f, 0.65f)
        carGeo.addBox(0f, 1.1f, -0.2f, 1.6f, 0.55f, 2.2f, 0.14f, 0.18f, 0.24f, 0.15f, 0.8f)
        // Headlights
        carGeo.addBox(-0.62f, 0.58f, 2.12f, 0.35f, 0.22f, 0.08f, 1.0f, 0.96f, 0.85f, 0.2f, 0f, 3.0f)
        carGeo.addBox(0.62f, 0.58f, 2.12f, 0.35f, 0.22f, 0.08f, 1.0f, 0.96f, 0.85f, 0.2f, 0f, 3.0f)
        // Taillights
        carGeo.addBox(-0.62f, 0.58f, -2.12f, 0.38f, 0.20f, 0.08f, 1.0f, 0.14f, 0.14f, 0.2f, 0f, 2.8f)
        carGeo.addBox(0.62f, 0.58f, -2.12f, 0.38f, 0.20f, 0.08f, 1.0f, 0.14f, 0.14f, 0.2f, 0f, 2.8f)

        val (cVao, cCount) = uploadStandardMesh(carGeo.toVertexArray(), carGeo.toIndexArray())
        carVao = cVao
        carIndexCount = cCount

        // 3-Blade Wind Turbine Rotor
        val bladeGeo = GeometryAccumulator()
        bladeGeo.addBox(0f, 6.5f, 0f, 0.7f, 13f, 0.22f, 0.94f, 0.95f, 0.96f, 0.35f, 0.2f)
        bladeGeo.addBox(5.6f, -3.2f, 0f, 11.2f, 0.65f, 0.22f, 0.94f, 0.95f, 0.96f, 0.35f, 0.2f)
        bladeGeo.addBox(-5.6f, -3.2f, 0f, 11.2f, 0.65f, 0.22f, 0.94f, 0.95f, 0.96f, 0.35f, 0.2f)
        val (bVao, bCount) = uploadStandardMesh(bladeGeo.toVertexArray(), bladeGeo.toIndexArray())
        bladeVao = bVao
        bladeIndexCount = bCount
    }

    private fun rebuildWorldBuffers(env: EnvironmentType, custom: CustomEnvironmentConfig) {
        val data = MeshBuilder.buildWorld(env, custom)
        currentVehicles = data.vehicles
        currentWindmills = data.windmillCenters

        if (worldVao != 0) {
            GLES30.glDeleteVertexArrays(1, intArrayOf(worldVao), 0)
            GLES30.glDeleteBuffers(2, intArrayOf(worldVbo, worldIbo), 0)
        }
        val vaos = IntArray(1); GLES30.glGenVertexArrays(1, vaos, 0); worldVao = vaos[0]
        val bufs = IntArray(2); GLES30.glGenBuffers(2, bufs, 0); worldVbo = bufs[0]; worldIbo = bufs[1]
        uploadStandardMeshInto(worldVao, worldVbo, worldIbo, data.staticVertices, data.staticIndices)
        worldIndexCount = data.staticIndices.size

        if (waterVao != 0) {
            GLES30.glDeleteVertexArrays(1, intArrayOf(waterVao), 0)
            GLES30.glDeleteBuffers(2, intArrayOf(waterVbo, waterIbo), 0)
            waterVao = 0
        }
        waterIndexCount = data.waterIndices.size
        if (waterIndexCount > 0) {
            val wVao = IntArray(1); GLES30.glGenVertexArrays(1, wVao, 0); waterVao = wVao[0]
            val wBufs = IntArray(2); GLES30.glGenBuffers(2, wBufs, 0); waterVbo = wBufs[0]; waterIbo = wBufs[1]
            GLES30.glBindVertexArray(waterVao)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, waterVbo)
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.waterVertices.size * 4, toFloatBuffer(data.waterVertices), GLES30.GL_STATIC_DRAW)
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, waterIbo)
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, data.waterIndices.size * 4, toIntBuffer(data.waterIndices), GLES30.GL_STATIC_DRAW)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
            GLES30.glBindVertexArray(0)
        }
    }

    private fun rebuildDroneBuffers(model: DroneModel, custom: DroneCustomization) {
        val parts = MeshBuilder.buildDroneModel(model, custom)
        droneMeshParts = parts
        val (bVao, bCount) = uploadStandardMesh(parts.bodyVertices, parts.bodyIndices)
        droneBodyVao = bVao
        droneBodyIndexCount = bCount
        val (rVao, rCount) = uploadStandardMesh(parts.rotorVertices, parts.rotorIndices)
        droneRotorVao = rVao
        droneRotorIndexCount = rCount
    }

    private fun uploadStandardMesh(vertices: FloatArray, indices: IntArray): Pair<Int, Int> {
        val vaos = IntArray(1); GLES30.glGenVertexArrays(1, vaos, 0)
        val bufs = IntArray(2); GLES30.glGenBuffers(2, bufs, 0)
        uploadStandardMeshInto(vaos[0], bufs[0], bufs[1], vertices, indices)
        return vaos[0] to indices.size
    }

    private fun uploadStandardMeshInto(vao: Int, vbo: Int, ibo: Int, vertices: FloatArray, indices: IntArray) {
        val stride = 12 * 4
        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, toFloatBuffer(vertices), GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 4, toIntBuffer(indices), GLES30.GL_STATIC_DRAW)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 3, GLES30.GL_FLOAT, false, stride, 36)
        GLES30.glBindVertexArray(0)
    }

    private fun toFloatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(data)
            position(0)
        }

    private fun toIntBuffer(data: IntArray): IntBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply {
            put(data)
            position(0)
        }
}
