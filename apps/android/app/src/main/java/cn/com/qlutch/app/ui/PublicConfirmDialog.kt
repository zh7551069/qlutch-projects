package cn.com.qlutch.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Centered confirm card. Default is the outline + navy pair. Danger paints the lower button red. */
internal enum class PublicConfirmDialogVariant { Default, Danger }

internal const val PUBLIC_CONFIRM_CARD_WIDTH = 326f
internal const val PUBLIC_CONFIRM_CARD_RADIUS = 32f
internal const val PUBLIC_CONFIRM_BUTTON_HEIGHT = 52f

@Composable
internal fun PublicConfirmDialog(
    title: String,
    message: String,
    topLabel: String,
    bottomLabel: String,
    onTop: () -> Unit,
    onBottom: () -> Unit,
    onDismiss: () -> Unit,
    variant: PublicConfirmDialogVariant = PublicConfirmDialogVariant.Default,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A).copy(alpha = 0.40f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .width(d(PUBLIC_CONFIRM_CARD_WIDTH))
                    .clip(RoundedCornerShape(d(PUBLIC_CONFIRM_CARD_RADIUS)))
                    .background(Color.White)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(start = d(20f), end = d(20f), top = d(28f), bottom = d(20f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    title,
                    style = publicText(16f * scale, PublicTone.ink, PublicBold, TextAlign.Center),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    message,
                    style = publicText(14f * scale, PublicTone.muted, PublicRegular, TextAlign.Center),
                    modifier = Modifier.fillMaxWidth().padding(top = d(12f)),
                )
                ConfirmDialogButton(
                    label = topLabel,
                    filled = false,
                    fill = Color.White,
                    textColor = PublicTone.ink,
                    scale = scale,
                    onClick = onTop,
                    modifier = Modifier.padding(top = d(26f)),
                )
                ConfirmDialogButton(
                    label = bottomLabel,
                    filled = true,
                    fill = if (variant == PublicConfirmDialogVariant.Danger) Color(0xFFE11D48) else PublicTone.navy,
                    textColor = Color.White,
                    scale = scale,
                    onClick = onBottom,
                    modifier = Modifier.padding(top = d(14f)),
                )
            }
        }
    }
}

@Composable
private fun ConfirmDialogButton(
    label: String,
    filled: Boolean,
    fill: Color,
    textColor: Color,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(PUBLIC_CONFIRM_BUTTON_HEIGHT / 2f))
    Box(
        modifier
            .fillMaxWidth()
            .height(d(PUBLIC_CONFIRM_BUTTON_HEIGHT))
            .clip(shape)
            .background(fill)
            .then(if (filled) Modifier else Modifier.border(d(1f), PublicTone.line, shape))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = publicText(16f * scale, textColor, PublicBold, TextAlign.Center), maxLines = 1)
    }
}
