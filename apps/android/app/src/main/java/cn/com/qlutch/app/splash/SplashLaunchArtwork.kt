package cn.com.qlutch.app.splash

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.text.TextPaint
import cn.com.qlutch.app.BuildConfig
import cn.com.qlutch.app.R
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Window-sized copy of the in-app first frame: the centered 9:16 still at two
 * thirds of the window width, the G4 wordmark, the slogan, and the version
 * line under the slogan. Drawn from the
 * same assets and the same layout math as playback. Nothing here is baked into
 * the mp4, and nothing is a full-screen 9:16 plate.
 *
 * The system starting window cannot run this class. [Theme.Qlutch.Splash] keeps
 * a plain color there. The activity installs this drawable before the first
 * draw, so the activity window matches the still that then covers the video.
 */
internal class SplashLaunchArtworkDrawable(context: Context) : Drawable() {
    private val resources = context.resources
    private val backgroundColor = context.getColor(R.color.splash_background)
    private val sloganText = context.getString(R.string.splash_slogan)
    private val versionText = splashVersionLabel(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong())
    private val firstFrame = bitmap(context, R.drawable.splash_first_frame)
    private val wordmark = bitmap(context, R.drawable.splash_g4_wordmark)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint().apply { color = backgroundColor }
    private val sloganPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        density = resources.displayMetrics.density
        isSubpixelText = true
        color = context.getColor(R.color.splash_brand)
        typeface = SplashTypefaces.slogan(context)
        @Suppress("DEPRECATION")
        isElegantTextHeight = false
        letterSpacing = 0f
        textLocale = Locale.SIMPLIFIED_CHINESE
    }
    private val versionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        density = resources.displayMetrics.density
        isSubpixelText = true
        color = context.getColor(R.color.splash_version)
        typeface = context.resources.getFont(R.font.noto_sans_sc_regular)
        @Suppress("DEPRECATION")
        isElegantTextHeight = false
        letterSpacing = 0f
        textLocale = Locale.US
    }

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        if (bounds.isEmpty) return
        canvas.drawRect(bounds, fillPaint)
        val density = resources.displayMetrics.density
        val frame = SplashLaunchGeometry.framePx(bounds.width(), bounds.height(), density)
        if (frame.width <= 0 || frame.height <= 0) return
        val frameLeft = bounds.left + frame.left
        val frameTop = bounds.top + frame.top
        drawFitCenter(canvas, firstFrame, frameLeft, frameTop, frame.width, frame.height)
        val mark = SplashLaunchGeometry.wordmarkInFramePx(frame.width, frame.height)
        drawFitCenter(
            canvas,
            wordmark,
            frameLeft + mark.left,
            frameTop + mark.top,
            mark.width,
            mark.height,
        )
        val sloganPlacement = drawSlogan(canvas, frame, frameLeft, frameTop)
        if (sloganPlacement != null) {
            drawVersion(canvas, frame, frameLeft, frameTop, sloganPlacement)
        }
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Android")
    override fun getOpacity(): Int = PixelFormat.OPAQUE

    private fun drawSlogan(canvas: Canvas, frame: PxRect, frameLeft: Int, frameTop: Int): SloganDrawPlacement? {
        if (sloganText.isEmpty()) return null
        val placement = sloganDrawPlacement(
            frame.width.toFloat(),
            frame.height.toFloat(),
            measuredTextWidth = { fontSizePx ->
                sloganPaint.textSize = fontSizePx
                sloganPaint.measureText(sloganText)
            },
            inkInsetPx = { fontSizePx ->
                sloganPaint.textSize = fontSizePx
                sloganInkInsetPx(sloganPaint, sloganText)
            },
        )
        sloganPaint.textSize = placement.fontSizePx
        val slotLeft = frameLeft + placement.slotLeft.roundToInt()
        val slotWidth = placement.slotWidth.roundToInt().coerceAtLeast(0)
        val baseline = frameTop + placement.viewTop.roundToInt() + (-sloganPaint.fontMetricsInt.ascent)
        val textWidth = sloganPaint.measureText(sloganText)
        val textLeft = slotLeft + (slotWidth - textWidth) / 2f
        canvas.drawText(sloganText, textLeft, baseline.toFloat(), sloganPaint)
        return placement
    }

    private fun drawVersion(
        canvas: Canvas,
        frame: PxRect,
        frameLeft: Int,
        frameTop: Int,
        slogan: SloganDrawPlacement,
    ) {
        if (versionText.isEmpty()) return
        val placement = versionDrawPlacement(
            slogan,
            sloganLineHeightPx = -sloganPaint.fontMetrics.ascent + sloganPaint.fontMetrics.descent,
            frameHeight = frame.height.toFloat(),
            measuredLineHeight = { fontSizePx ->
                versionPaint.textSize = fontSizePx
                val metrics = versionPaint.fontMetrics
                -metrics.ascent + metrics.descent
            },
        )
        versionPaint.textSize = placement.fontSizePx
        val measured = versionPaint.measureText(versionText)
        val fitted = fittedSloganFontSize(placement.fontSizePx, measured, placement.slotWidth)
        versionPaint.textSize = fitted
        val slotLeft = frameLeft + placement.slotLeft.roundToInt()
        val slotWidth = placement.slotWidth.roundToInt().coerceAtLeast(0)
        val baseline = frameTop + placement.viewTop.roundToInt() + (-versionPaint.fontMetricsInt.ascent)
        val textWidth = versionPaint.measureText(versionText)
        val textLeft = slotLeft + (slotWidth - textWidth) / 2f
        canvas.drawText(versionText, textLeft, baseline.toFloat(), versionPaint)
    }

    private fun drawFitCenter(
        canvas: Canvas,
        bitmap: Bitmap?,
        left: Int,
        top: Int,
        width: Int,
        height: Int,
    ) {
        if (bitmap == null || width <= 0 || height <= 0) return
        val (scaleX, scaleY) = containScale(width, height, bitmap.width, bitmap.height)
        val drawnWidth = width * scaleX
        val drawnHeight = height * scaleY
        val dx = left + (width - drawnWidth) / 2f
        val dy = top + (height - drawnHeight) / 2f
        canvas.drawBitmap(
            bitmap,
            null,
            RectF(dx, dy, dx + drawnWidth, dy + drawnHeight),
            bitmapPaint,
        )
    }

    private fun bitmap(context: Context, resId: Int): Bitmap? {
        val drawable = context.getDrawable(resId) as? BitmapDrawable ?: return null
        return drawable.bitmap
    }
}
