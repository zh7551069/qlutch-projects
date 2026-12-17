package cn.com.qlutch.app.home

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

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
    val frames = remember(kind) { loadMotionFrames(context, folder) }
    if (frames.isEmpty()) {
        LaunchedEffect(kind) { onFinished() }
        return
    }
    var index by remember(kind) { mutableIntStateOf(if (startAtEnd) frames.lastIndex else 0) }
    LaunchedEffect(kind, frames, startAtEnd) {
        if (startAtEnd) {
            index = frames.lastIndex
            onFinished()
            return@LaunchedEffect
        }
        while (index < frames.lastIndex) {
            delay(40)
            index += 1
        }
        if (holdLastFrame) {
            onFinished()
            return@LaunchedEffect
        }
        delay(40)
        onFinished()
    }
    val frame = frames[index.coerceIn(0, frames.lastIndex)]
    if (fullBleed) {
        // 答题完成激励是 390×844 全屏帧，环和彩纸按稿面铺开，不再收进 220 方框。
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Image(
                frame,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.TopCenter,
            )
        }
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Image(
                frame,
                contentDescription = null,
                modifier = Modifier.size(size),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

private fun loadMotionFrames(context: Context, folder: String): List<androidx.compose.ui.graphics.ImageBitmap> {
    val last = if (folder.endsWith("/success")) 50 else 25
    val names = (1..last).map { "f-%02d.png".format(it) }
    return names.mapNotNull { name ->
        runCatching {
            context.assets.open("$folder/$name").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
}
