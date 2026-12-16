package com.example.ui.arena3d

import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.viewmodel.BattleUiState

@Composable
fun Kaos3DArenaView(
    state: BattleUiState,
    cameraYaw: Float,
    cameraPitch: Float,
    modifier: Modifier = Modifier
) {
    val appContext = LocalContext.current.applicationContext
    val renderer = remember { KaosArenaGlRenderer(appContext) }
    renderer.currentState = state
    renderer.cameraYaw = cameraYaw
    renderer.cameraPitch = cameraPitch

    val lifecycleOwner = LocalLifecycleOwner.current
    val glViewHolder = remember { arrayOfNulls<GLSurfaceView>(1) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewHolder[0]?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewHolder[0]?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewHolder[0]?.onPause()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            GLSurfaceView(context).apply {
                setEGLContextClientVersion(2)
                setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glViewHolder[0] = this
            }
        },
        update = {
            renderer.currentState = state
            renderer.cameraYaw = cameraYaw
            renderer.cameraPitch = cameraPitch
        }
    )
}
