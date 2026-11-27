package com.example.engine.render

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.DroneCustomization
import com.example.model.DroneModel
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive 3D OpenGL ES renderer for the Drone Collection showcase.
 * Supports touch drag rotation, zoom, live rotor spin, and real-time livery/accent customization.
 */
class DronePreviewRenderer(
    private val stateProvider: () -> DronePreviewState
) : GLSurfaceView.Renderer {

    data class DronePreviewState(
        val model: DroneModel,
        val customization: DroneCustomization,
        val orbitYawDeg: Float,
        val orbitPitchDeg: Float,
        val zoomDistance: Float,
        val spinRotors: Boolean
    )

    private var program = 0
    private var bodyVao = 0
    private var bodyCount = 0
    private var rotorVao = 0
    private var rotorCount = 0
    private var platformVao = 0
    private var platformCount = 0
    private var parts: DroneMeshParts? = null

    private var loadedKey: String = ""
    private var aspect = 1.6f

    private val viewMat = FloatArray(16)
    private val projMat = FloatArray(16)
    private val viewProjMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val identityMat = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private var startNs = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        program = ShaderLibrary.compileProgram(ShaderLibrary.WORLD_VERTEX, ShaderLibrary.WORLD_FRAGMENT)

        // Hangar pedestal disc
        val ped = GeometryAccumulator()
        ped.addCylinder(0f, -0.55f, 0f, 1.35f, 1.25f, 0.14f, 32, 0.10f, 0.14f, 0.24f, 0.25f, 0.7f)
        ped.addCylinder(0f, -0.41f, 0f, 1.15f, 1.15f, 0.02f, 32, 0.18f, 0.55f, 1.0f, 0.2f, 0.2f, 1.8f)
        val (pVao, pCnt) = uploadMesh(ped.toVertexArray(), ped.toIndexArray())
        platformVao = pVao
        platformCount = pCnt
        loadedKey = ""
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width.coerceAtLeast(1), height.coerceAtLeast(1))
        aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val state = stateProvider()
        val key = "${state.model.id}:${state.customization.bodyColorHex}:${state.customization.accentColorHex}"
        if (key != loadedKey) {
            val meshParts = MeshBuilder.buildDroneModel(state.model, state.customization)
            parts = meshParts
            val (bVao, bCnt) = uploadMesh(meshParts.bodyVertices, meshParts.bodyIndices)
            bodyVao = bVao; bodyCount = bCnt
            val (rVao, rCnt) = uploadMesh(meshParts.rotorVertices, meshParts.rotorIndices)
            rotorVao = rVao; rotorCount = rCnt
            loadedKey = key
        }

        GLES30.glClearColor(0.027f, 0.043f, 0.078f, 1f) // #070B14
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val yawRad = Math.toRadians(state.orbitYawDeg.toDouble())
        val pitchRad = Math.toRadians(state.orbitPitchDeg.coerceIn(-10f, 75f).toDouble())
        val dist = state.zoomDistance.coerceIn(1.3f, 4.2f)
        val cx = (dist * cos(pitchRad) * sin(yawRad)).toFloat()
        val cy = (dist * sin(pitchRad) + 0.1f).toFloat()
        val cz = (dist * cos(pitchRad) * cos(yawRad)).toFloat()

        Matrix.perspectiveM(projMat, 0, 42f, aspect, 0.1f, 30f)
        Matrix.setLookAtM(viewMat, 0, cx, cy, cz, 0f, -0.08f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(viewProjMat, 0, projMat, 0, viewMat, 0)

        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(program, "uViewProj"), 1, false, viewProjMat, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(program, "uLightMvp"), 1, false, identityMat, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(program, "uCamPos"), cx, cy, cz)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(program, "uSunDir"), 0.55f, 0.78f, 0.42f)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(program, "uSunColor"), 1.0f, 0.98f, 0.95f)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(program, "uSkyAmbient"), 0.34f, 0.44f, 0.62f)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(program, "uGroundAmbient"), 0.12f, 0.16f, 0.24f)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(program, "uHorizonColor"), 0.03f, 0.05f, 0.09f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uNightFactor"), 0.85f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uFogDensity"), 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uRainIntensity"), 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uDrawDistance"), 100f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uShadowEnabled"), 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uLightning"), 0f)

        val uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, identityMat, 0)
        GLES30.glBindVertexArray(platformVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, platformCount, GLES30.GL_UNSIGNED_INT, 0)

        val timeSec = (System.nanoTime() - startNs) / 1_000_000_000f
        val hoverBob = if (state.spinRotors) sin(timeSec * 2.5f) * 0.04f else 0f

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, hoverBob, 0f)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMat, 0)
        GLES30.glBindVertexArray(bodyVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, bodyCount, GLES30.GL_UNSIGNED_INT, 0)

        val meshParts = parts
        if (meshParts != null && rotorCount > 0) {
            val rotorMat = FloatArray(16)
            val rotorAngle = if (state.spinRotors) (timeSec * 1800f) % 360f else 35f
            GLES30.glBindVertexArray(rotorVao)
            meshParts.rotorOffsets.forEachIndexed { idx, (rx, ry, rz) ->
                System.arraycopy(modelMat, 0, rotorMat, 0, 16)
                Matrix.translateM(rotorMat, 0, rx, ry, rz)
                Matrix.rotateM(rotorMat, 0, if (idx % 2 == 0) rotorAngle else -rotorAngle, 0f, 1f, 0f)
                GLES30.glUniformMatrix4fv(uModelLoc, 1, false, rotorMat, 0)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, rotorCount, GLES30.GL_UNSIGNED_INT, 0)
            }
        }
        GLES30.glBindVertexArray(0)
    }

    private fun uploadMesh(vertices: FloatArray, indices: IntArray): Pair<Int, Int> {
        val vaos = IntArray(1); GLES30.glGenVertexArrays(1, vaos, 0)
        val bufs = IntArray(2); GLES30.glGenBuffers(2, bufs, 0)
        val stride = 12 * 4
        val vb = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(vertices); position(0)
        }
        val ib = ByteBuffer.allocateDirect(indices.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply {
            put(indices); position(0)
        }
        GLES30.glBindVertexArray(vaos[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, bufs[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vb, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, bufs[1])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 4, ib, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2); GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glEnableVertexAttribArray(3); GLES30.glVertexAttribPointer(3, 3, GLES30.GL_FLOAT, false, stride, 36)
        GLES30.glBindVertexArray(0)
        return vaos[0] to indices.size
    }
}
