package cn.com.qlutch.app.home

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine

internal class ImportCaptureHandle {
    var capture: ImageCapture? = null
    var busy: Boolean = false
}

@Composable
internal fun ImportCameraPreview(
    handle: ImportCaptureHandle,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = remember(context) { context.findComponentActivity() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val handleState = rememberUpdatedState(handle)
    AndroidView(factory = { previewView }, modifier = modifier)
    LaunchedEffect(lifecycleOwner) {
        val owner = lifecycleOwner
        if (owner == null) {
            handleState.value.capture = null
            return@LaunchedEffect
        }
        val provider = try {
            ProcessCameraProvider.getInstance(context).await(context)
        } catch (_: Exception) {
            handleState.value.capture = null
            return@LaunchedEffect
        }
        val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
        val preview = Preview.Builder().setTargetRotation(rotation).build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(rotation)
            .build()
        val selector = provider.firstCamera()
        if (selector == null) {
            handleState.value.capture = null
            return@LaunchedEffect
        }
        try {
            provider.unbindAll()
            provider.bindToLifecycle(owner, selector, preview, capture)
            handleState.value.capture = capture
        } catch (_: Exception) {
            handleState.value.capture = null
            return@LaunchedEffect
        }
        try {
            awaitCancellation()
        } finally {
            handleState.value.capture = null
            provider.unbindAll()
        }
    }
}

internal fun takeImportPhoto(
    context: Context,
    handle: ImportCaptureHandle,
    onJpeg: (ByteArray) -> Unit,
) {
    val capture = handle.capture ?: return
    if (handle.busy) return
    val rotation = (context.findComponentActivity()?.window?.decorView?.display?.rotation)
    if (rotation != null) capture.targetRotation = rotation
    handle.busy = true
    capture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bytes = image.toUprightJpeg()
                image.close()
                handle.busy = false
                if (bytes.isNotEmpty()) onJpeg(bytes)
            }

            override fun onError(exception: ImageCaptureException) {
                handle.busy = false
            }
        },
    )
}

private fun ProcessCameraProvider.firstCamera(): CameraSelector? {
    val back = CameraSelector.DEFAULT_BACK_CAMERA
    val front = CameraSelector.DEFAULT_FRONT_CAMERA
    return when {
        runCatching { hasCamera(back) }.getOrDefault(false) -> back
        runCatching { hasCamera(front) }.getOrDefault(false) -> front
        else -> null
    }
}

private fun ImageProxy.toUprightJpeg(): ByteArray {
    val buffer = planes.firstOrNull()?.buffer ?: return ByteArray(0)
    val raw = ByteArray(buffer.remaining())
    buffer.get(raw)
    if (raw.isEmpty()) return raw
    val rotation = imageInfo.rotationDegrees
    if (rotation == 0) return raw
    val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return raw
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    val stream = ByteArrayOutputStream()
    rotated.compress(Bitmap.CompressFormat.JPEG, 92, stream)
    if (rotated != bitmap) bitmap.recycle()
    rotated.recycle()
    return stream.toByteArray()
}

private suspend fun <T> com.google.common.util.concurrent.ListenableFuture<T>.await(context: Context): T {
    return suspendCancellableCoroutine { continuation ->
        addListener(
            {
                if (!continuation.isActive) return@addListener
                try {
                    continuation.resume(get())
                } catch (error: Throwable) {
                    continuation.resumeWithException(error)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }
}

private fun Context.findComponentActivity(): ComponentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return null
}
