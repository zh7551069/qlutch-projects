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
    val dark = qlutchDarkActive()
    val cardBg = if (dark) QlutchDarkTheme.page else Color.White
    val titleColor = if (dark) QlutchDarkTheme.ink else PublicTone.ink
    val messageColor = if (dark) QlutchDarkTheme.muted else PublicTone.muted
    val scrim = if (dark) QlutchDarkTheme.scrim.copy(alpha = 0.72f) else Color(0xFF0F172A).copy(alpha = 0.40f)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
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
                    .then(if (dark) Modifier.border(d(1.5f), QlutchDarkTheme.border, RoundedCornerShape(d(PUBLIC_CONFIRM_CARD_RADIUS))) else Modifier)
                    .background(cardBg)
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
                    style = publicText(16f * scale, titleColor, PublicBold, TextAlign.Center),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    message,
                    style = publicText(14f * scale, messageColor, PublicRegular, TextAlign.Center),
                    modifier = Modifier.fillMaxWidth().padding(top = d(12f)),
                )
                ConfirmDialogButton(
                    label = topLabel,
                    filled = false,
                    fill = cardBg,
                    textColor = titleColor,
                    scale = scale,
                    onClick = onTop,
                    modifier = Modifier.padding(top = d(26f)),
                    stroke = if (dark) QlutchDarkTheme.border else PublicTone.line,
                )
                ConfirmDialogButton(
                    label = bottomLabel,
                    filled = !dark || variant == PublicConfirmDialogVariant.Danger,
                    fill = when {
                        variant == PublicConfirmDialogVariant.Danger -> Color(0xFFE11D48)
                        dark -> cardBg
                        else -> PublicTone.navy
                    },
                    textColor = if (dark && variant != PublicConfirmDialogVariant.Danger) QlutchDarkTheme.ink else Color.White,
                    scale = scale,
                    onClick = onBottom,
                    modifier = Modifier.padding(top = d(14f)),
                    stroke = when {
                        variant == PublicConfirmDialogVariant.Danger -> null
                        dark -> QlutchDarkTheme.primaryStroke
                        else -> null
                    },
                    strokeWidth = if (dark && variant != PublicConfirmDialogVariant.Danger) 2f else 1.5f,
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
    stroke: Color? = null,
    strokeWidth: Float = 1.5f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(PUBLIC_CONFIRM_BUTTON_HEIGHT / 2f))
    val edge = stroke ?: (if (filled) null else PublicTone.line)
    Box(
        modifier
            .fillMaxWidth()
            .height(d(PUBLIC_CONFIRM_BUTTON_HEIGHT))
            .clip(shape)
            .background(fill)
            .then(if (edge != null) Modifier.border(d(strokeWidth), edge, shape) else Modifier)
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
