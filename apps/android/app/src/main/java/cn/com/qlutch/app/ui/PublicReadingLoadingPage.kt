package cn.com.qlutch.app.ui

import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import cn.com.qlutch.app.R
import cn.com.qlutch.app.flow.FlowLogic
import cn.com.qlutch.app.welcome.WelcomeType

/**
 * 注册「正在挖掘知识点」成功态的看书 loading 页。
 * 其他场景只需传入 loadingText，它替换顶部标题。
 * 副标题和脚注固定为挖掘页原文。动画按 358×626 完整画幅显示，不裁切。
 * 不负责轮询，也不负责失败页。statusText 只给挖掘等待页沿用原来的轮询错误，默认不显示。
 */
@Composable
fun PublicReadingLoadingPage(
    loadingText: String,
    onBack: () -> Unit,
    statusText: String = "",
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(QlutchTone.page),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BackOnlyTopBar(onBack)
            PromptRow(loadingText, FlowLogic.WAIT_CAPTION)
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .width(358.dp)
                        .height(626.dp)
                        .clip(RoundedCornerShape(0.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.flow_reading_still),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                    ReadingLoadingAnimation(Modifier.fillMaxSize())
                }
                androidx.compose.material3.Text(
                    FlowLogic.WAIT_FOOTNOTE,
                    modifier = Modifier.width(358.dp),
                    style = qlutchText(16, qlutchMuted(QlutchTone.slate), WelcomeType.notoSemiBold, FontWeight.SemiBold, lineSp = 22),
                )
                WaitMeter(FlowLogic.waitMeterFraction())
                if (statusText.isNotEmpty()) {
                    androidx.compose.material3.Text(
                        statusText,
                        style = qlutchText(13, qlutchMuted(QlutchTone.footer), WelcomeType.notoRegular, FontWeight.Normal),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingLoadingAnimation(modifier: Modifier) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            ImageView(viewContext).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val source = ImageDecoder.createSource(context.resources, R.raw.reading_2s)
                val drawable = ImageDecoder.decodeDrawable(source)
                if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                }
                setImageDrawable(drawable)
                (drawable as? Animatable)?.start()
            }
        },
        onRelease = { view ->
            (view.drawable as? Animatable)?.stop()
        },
    )
}
