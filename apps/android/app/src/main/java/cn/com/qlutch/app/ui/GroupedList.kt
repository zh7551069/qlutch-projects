package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Settings rows from Bridge 09. Kept in its own file, apart from the drawer list row.
 * Danger keeps a white row, an orange icon well, and ink title text.
 */
internal enum class GroupedListTrailing { Chevron, Value, Toggle, Danger, ReadOnly }

internal val GroupedListDangerWell = Color(0xFFFFF0EB)

internal const val GroupedListSectionRadius = 20f

internal fun groupedListShowsWell(trailing: GroupedListTrailing, showLeading: Boolean): Boolean {
    if (trailing == GroupedListTrailing.ReadOnly) return false
    if (trailing == GroupedListTrailing.Danger) return true
    return showLeading
}

internal fun groupedListShowsChevron(trailing: GroupedListTrailing): Boolean = when (trailing) {
    GroupedListTrailing.Chevron, GroupedListTrailing.Value, GroupedListTrailing.Danger -> true
    GroupedListTrailing.Toggle, GroupedListTrailing.ReadOnly -> false
}

internal fun groupedListShowsValue(trailing: GroupedListTrailing): Boolean =
    trailing == GroupedListTrailing.Value || trailing == GroupedListTrailing.ReadOnly

internal fun groupedListWellColor(trailing: GroupedListTrailing): Color =
    if (trailing == GroupedListTrailing.Danger) GroupedListDangerWell else if (cn.com.qlutch.app.shell.DarkModeCenter.active) QlutchDarkTheme.page else PublicTone.ghost

@Composable
internal fun GroupedListSection(
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    val surface = qlutchSurface()
    val edge = qlutchBorder()
    val dark = qlutchDarkActive()
    Column(
        modifier
            .width(d(358f))
            .clip(RoundedCornerShape(d(GroupedListSectionRadius)))
            .then(if (dark) Modifier.border(d(1.5f), edge, RoundedCornerShape(d(GroupedListSectionRadius))) else Modifier)
            .background(surface),
        content = content,
    )
}

@Composable
internal fun GroupedListRow(
    title: String,
    trailing: GroupedListTrailing,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    valueText: String? = null,
    toggleOn: Boolean = false,
    onClick: (() -> Unit)? = null,
    onToggle: ((Boolean) -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    showLeading: Boolean = true,
    showSubtitle: Boolean = true,
    showDivider: Boolean = true,
    enabled: Boolean = true,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    val surface = qlutchSurface()
    val ink = qlutchInk(PublicTone.ink)
    val muted = qlutchMuted()
    val line = qlutchBorder()
    val rowClick = if (trailing == GroupedListTrailing.ReadOnly || trailing == GroupedListTrailing.Toggle) {
        null
    } else {
        onClick
    }
    Column(modifier.fillMaxWidth().background(surface)) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(
                    if (enabled && rowClick != null) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = true,
                            onClick = rowClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = d(16f), vertical = d(14f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(12f)),
        ) {
            if (groupedListShowsWell(trailing, showLeading)) {
                Box(
                    Modifier
                        .size(d(36f))
                        .clip(RoundedCornerShape(d(18f)))
                        .background(groupedListWellColor(trailing)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(d(18f)), contentAlignment = Alignment.Center) {
                        if (leadingIcon != null) {
                            leadingIcon()
                        } else if (trailing == GroupedListTrailing.Danger) {
                            Canvas(Modifier.size(d(18f))) {
                                val stroke = size.minDimension * (1.5f / 18f)
                                drawCircle(
                                    color = ink,
                                    radius = size.minDimension * 0.22f,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(2f))) {
                Text(
                    title,
                    style = publicText(16f * scale, ink, PublicBold, TextAlign.Start, 22f * scale),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showSubtitle && !subtitle.isNullOrEmpty() && trailing != GroupedListTrailing.ReadOnly) {
                    Text(
                        subtitle,
                        style = publicText(12f * scale, muted, PublicRegular, TextAlign.Start),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (groupedListShowsValue(trailing) && !valueText.isNullOrEmpty()) {
                Text(
                    valueText,
                    style = publicText(13f * scale, muted, PublicRegular, TextAlign.End),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trailing == GroupedListTrailing.Toggle) {
                val knob = RoundedCornerShape(d(14f))
                Box(
                    Modifier
                        .width(d(48f))
                        .height(d(28f))
                        .clip(knob)
                        .background(if (toggleOn) PublicTone.teal else qlutchBorder(line))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = enabled,
                            role = Role.Switch,
                            onClick = { onToggle?.invoke(!toggleOn) },
                        )
                        .padding(d(2f)),
                    contentAlignment = if (toggleOn) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Box(
                        Modifier
                            .size(d(24f))
                            .dropShadow(
                                CircleShape,
                                Shadow(
                                    radius = d(3f),
                                    spread = 0.dp,
                                    offset = DpOffset(0.dp, d(1f)),
                                    color = Color(0xFF0F172A),
                                    alpha = 0.16f,
                                ),
                            )
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                }
            }
            if (groupedListShowsChevron(trailing)) {
                PublicIconMark(PublicIcon.Chevron, Modifier.size(d(16f)), ink.copy(alpha = 0.5f))
            }
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().height(d(1f)).background(line))
        }
    }
}
