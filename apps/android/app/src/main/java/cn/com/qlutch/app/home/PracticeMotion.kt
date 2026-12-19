package cn.com.qlutch.app.home

import android.content.Context
import android.graphics.BitmapFactory
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal enum class PracticeMotionKind { YellowHeart, Bullseye, Success }

@Composable
internal fun PracticeMotionOverlay(
    kind: PracticeMotionKind?,
    size: Dp = 220.dp,
    fullBleed: Boolean = false,
    holdLastFrame: Boolean = false,
    startAtEnd: Boolean = false,
    onFinished: () -> Unit,
) {
    if (kind == null) return
    val context = LocalContext.current
    val folder = when (kind) {
        PracticeMotionKind.YellowHeart -> "practice/motions/yellow-heart"
        PracticeMotionKind.Bullseye -> "practice/motions/bullseye"
        PracticeMotionKind.Success -> "practice/motions/success"
    }
    val names = remember(kind) {
        val last = if (folder.endsWith("/success")) 50 else 25
        (1..last).map { "f-%02d.png".format(it) }
    }
    var frame by remember(kind) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(kind, startAtEnd) {
        if (startAtEnd) {
            frame = withContext(Dispatchers.IO) { decodeMotionFrame(context, folder, names.last()) }
            onFinished()
            return@LaunchedEffect
        }
        val start = SystemClock.elapsedRealtime()
        var shown = -1
        val lastIndex = names.lastIndex
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - start
            val index = (elapsed / 40L).toInt().coerceIn(0, lastIndex)
            if (index != shown) {
                val decoded = withContext(Dispatchers.IO) { decodeMotionFrame(context, folder, names[index]) }
                if (decoded != null) frame = decoded
                shown = index
            }
            if (index >= lastIndex) break
            delay(16)
        }
        if (frame == null) {
            onFinished()
            return@LaunchedEffect
        }
        if (holdLastFrame) {
            onFinished()
            return@LaunchedEffect
        }
        val remain = (names.size * 40L) - (SystemClock.elapsedRealtime() - start)
        if (remain > 0) delay(remain)
        onFinished()
    }
    val shownFrame = frame ?: return
    if (fullBleed) {
        // 答题完成激励是 390×844 全屏帧，环和彩纸按稿面铺开，不再收进 220 方框。
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Image(
                shownFrame,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.TopCenter,
            )
        }
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Image(
                shownFrame,
                contentDescription = null,
                modifier = Modifier.size(size),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

private fun decodeMotionFrame(context: Context, folder: String, name: String): ImageBitmap? =
    runCatching {
        context.assets.open("$folder/$name").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }.getOrNull()
