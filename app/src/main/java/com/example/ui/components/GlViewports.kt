package com.example.ui.components

import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.render.DronePreviewRenderer
import com.example.engine.render.RenderSnapshot
import com.example.engine.render.WorldGlRenderer
import com.example.model.EnvironmentType

@Composable
fun WorldGlViewport(
    snapshotProvider: () -> RenderSnapshot,
    onRendererReady: (WorldGlRenderer) -> Unit,
    onFpsUpdated: (Int) -> Unit,
    onEnvironmentLoaded: (EnvironmentType) -> Unit,
    onRenderError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentSnapshotProvider by rememberUpdatedState(snapshotProvider)

    val renderer = remember {
        WorldGlRenderer(
            snapshotProvider = { currentSnapshotProvider() },
            onFpsUpdated = onFpsUpdated,
            onEnvironmentLoaded = onEnvironmentLoaded,
            onRenderError = onRenderError
        )
    }

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(glView) {
        onRendererReady(renderer)
        onDispose {
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier.fillMaxSize()
    )
}

@Composable
fun DronePreviewGlViewport(
    stateProvider: () -> DronePreviewRenderer.DronePreviewState,
    onDragRotate: (deltaYaw: Float, deltaPitch: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProvider by rememberUpdatedState(stateProvider)

    val renderer = remember {
        DronePreviewRenderer { currentProvider() }
    }

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(glView) {
        onDispose { glView.onPause() }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragRotate(dragAmount.x * 0.45f, dragAmount.y * 0.35f)
                }
            }
    )
}
