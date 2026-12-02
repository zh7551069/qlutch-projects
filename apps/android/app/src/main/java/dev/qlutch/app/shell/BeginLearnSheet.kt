package dev.qlutch.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.home.HomeArt

internal enum class LearnMode {
    Memory,
    Tutor,
    Live,
}

/**
 * Floating card from the begin-learn freeze. On a 390-wide frame the collapsed
 * card starts at top 298 and the expanded card at top 271, left 16, width 358.
 * The home handle stays where it already is; this card may cover it.
 */
@Composable
internal fun BeginLearnSheet(
    expanded: Boolean,
    mode: LearnMode,
    onMode: (LearnMode) -> Unit,
    onExpand: () -> Unit,
    onStart: () -> Unit,
    onLive: () -> Unit,
    onDismiss: () -> Unit,
) {
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
    val scale = widthDp / 390f
    val top = (if (expanded) 271f else 298f) * scale
    Box(Modifier.fillMaxSize()) {
        ShellScrim(onDismiss)
        Column(
            Modifier
                .offset(x = (16f * scale).dp, y = top.dp)
                .width((358f * scale).dp)
                .shadow(18.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(ShellTone.white)
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeRow(ShellCopy.memory, ShellCopy.memorySub, ShellArt.memory, mode == LearnMode.Memory) {
                onMode(LearnMode.Memory)
            }
            ModeRow(ShellCopy.tutor, ShellCopy.tutorSub, ShellArt.tutor, mode == LearnMode.Tutor) {
                onMode(LearnMode.Tutor)
            }
            ModeRow(ShellCopy.live, ShellCopy.liveSub, HomeArt.fabGamepad, mode == LearnMode.Live) {
                onMode(LearnMode.Live)
                onLive()
            }
            if (expanded) {
                LockedPracticeRow()
            } else {
                MoreModesRow(onExpand)
            }
            Box(Modifier.padding(top = 4.dp)) {
                ShellPrimaryButton(ShellCopy.start, onStart)
            }
        }
    }
}

@Composable
private fun ModeRow(title: String, subtitle: String, art: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(75.dp)
            .clip(shape)
            .background(if (selected) ShellTone.mint else ShellTone.white)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) ShellTone.mintLine else ShellTone.line, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShellImage(art, Modifier.size(48.dp))
        Column {
            Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
            Text(subtitle, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MoreModesRow(onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, shape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(ShellCopy.moreModes, color = ShellTone.muted, fontFamily = shellBold, fontSize = 15.sp)
        Text("  ⌄", color = ShellTone.muted, fontSize = 14.sp)
    }
}

@Composable
private fun LockedPracticeRow() {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(79.dp)
            .clip(shape)
            .background(ShellTone.chip)
            .border(1.5.dp, ShellTone.line, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShellImage(ShellArt.practice, Modifier.size(52.dp))
        Column {
            Text(ShellCopy.practice, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
            Text(ShellCopy.practiceSub, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
    }
}
