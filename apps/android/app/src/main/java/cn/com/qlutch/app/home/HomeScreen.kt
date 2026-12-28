package cn.com.qlutch.app.home

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlin.math.min
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.flow.ApiOutcome
import cn.com.qlutch.app.flow.FlowLogic
import cn.com.qlutch.app.flow.HttpIdentityApi
import cn.com.qlutch.app.flow.WaitScreen
import cn.com.qlutch.app.shell.PendingToast
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.ChallengeCard
import cn.com.qlutch.app.ui.ChallengeMode
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.CircleIconStyle
import cn.com.qlutch.app.ui.ContinueLearnCard
import cn.com.qlutch.app.ui.ContinueTone
import cn.com.qlutch.app.ui.ListRowKind
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.drawPhosphor
import cn.com.qlutch.app.ui.PublicListRow
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.PublicRasterImage
import cn.com.qlutch.app.ui.PublicSidebar
import cn.com.qlutch.app.ui.RecentTalkCard
import cn.com.qlutch.app.ui.ResourceChip
import cn.com.qlutch.app.ui.ResourceChipKind
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.ui.sidebarSafeExtra
import cn.com.qlutch.app.ui.SectionHeader
import cn.com.qlutch.app.ui.SectionTrailing
import cn.com.qlutch.app.ui.SidebarEntry
import cn.com.qlutch.app.ui.TalkTone
import cn.com.qlutch.app.ui.designDp
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.splash.ReduceMotion
import kotlinx.coroutines.isActive

private val page = Color(0xFFF2F5F7)
private val ink = Color(0xFF0F172A)
private val muted = Color(0xFF7C848F)
private val slate = Color(0xFF64748B)
private val paper = Color(0xFFFFFFFF)
internal val tabSelectedMark = Color(0xFF6C5CE7)
private val brand = tabSelectedMark
private val badge = Color(0xFF7C38E8)
private val inviteTrack = Color(0xFFEEE9FE)
private val line = Color(0xFFE1E8F0)
private val ringTrack = Color(0xFFF1F5F9)
internal val tabShadow = Color(0xFF0F172A).copy(alpha = 0.08f)

internal object HomeDockMetrics {
    val fabGap = 12.dp
    val fabSize = 56.dp

    @Composable
    fun footerHeight(): Dp = tabDesignDp(TabBarSpec.frameHeight, LocalConfiguration.current.screenWidthDp.toFloat()).dp

    @Composable
    fun aboveFooter(): Dp = footerHeight() + fabGap

    @Composable
    fun clearance(): Dp = aboveFooter() + fabSize
}

internal enum class TabKind {
    Home,
    Practice,
    Center,
    Friends,
    Profile,
}

internal fun Modifier.bridgeDropShadow(shape: Shape, blur: Dp, offsetY: Dp): Modifier = dropShadow(
    shape = shape,
    shadow = Shadow(
        radius = blur,
        spread = 0.dp,
        offset = DpOffset(0.dp, offsetY),
        color = tabShadow,
    ),
)

@Composable
internal fun StudyFloat(slotWidth: Float = HomeRules.STUDY_SLOT_WIDTH) {
    BoxWithConstraints(Modifier.width(slotWidth.dp).background(page)) {
        val fitted = min(maxWidth.value, slotWidth)
        val place = HomeRules.studyPlacement(fitted)
        val dy = rememberStudyCharacterDy(place.slotWidth)
        Box(Modifier.size(place.slotWidth.dp, place.slotHeight.dp)) {
            HomeAsset(HomeArt.map, Modifier.size(place.slotWidth.dp, place.slotHeight.dp))
            HomeAsset(
                HomeArt.character,
                Modifier
                    .offset(x = place.characterX.dp, y = place.characterY.dp + dy)
                    .size(place.characterW.dp, place.characterH.dp),
            )
            HomeAsset(
                HomeArt.lettering,
                Modifier
                    .offset(x = place.letteringX.dp, y = place.letteringY.dp)
                    .size(place.letteringW.dp, place.letteringH.dp),
            )
        }
    }
}

@Composable
private fun rememberStudyCharacterDy(slotWidth: Float): Dp {
    val context = LocalContext.current
    var reduceMotion by remember { mutableStateOf(ReduceMotion.isEnabled(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reduceMotion = ReduceMotion.isEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        val start = SystemClock.elapsedRealtime()
        while (isActive) {
            withFrameNanos {
                elapsed = SystemClock.elapsedRealtime() - start
            }
        }
    }
    if (reduceMotion) return 0.dp
    val amplitude = HomeRules.floatAmplitudeForSlot(slotWidth)
    return HomeRules.floatOffsetPx(elapsed, amplitude).dp
}

/** Circle diameter on the home import row, in design pixels. */
internal const val HOME_IMPORT_CIRCLE_PX = 40f

/** Gap between the circle and the capsule, and between the quick entries. */
internal const val HOME_IMPORT_GAP_PX = 8f

internal fun homeImportContentDesign(rowWidthDp: Float, scale: Float): Float {
    if (!rowWidthDp.isFinite() || rowWidthDp <= 0f || !scale.isFinite() || scale <= 0f) return 0f
    return rowWidthDp / scale
}

/** Capsule design width: row content width minus the 40 circle and the gap. */
internal fun homeImportCapsuleWidthPx(contentWidthDesign: Float): Float =
    contentWidthDesign - HOME_IMPORT_CIRCLE_PX - HOME_IMPORT_GAP_PX

/** Equal design width for the three secondary quick entries, after two gaps. */
internal fun homeImportQuickWidthPx(contentWidthDesign: Float): Float =
    (contentWidthDesign - HOME_IMPORT_GAP_PX * 2f) / 3f

@Composable
fun HomeTabIcon(name: String, modifier: Modifier = Modifier) {
    HomeAsset(name, modifier)
}

@Composable
internal fun BridgeTab(
    title: String,
    art: String,
    selected: Boolean,
    kind: TabKind,
    onClick: () -> Unit,
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
) {
    if (kind == TabKind.Center) {
        // TabCenterBump draws the disc and owns the 知识包 control.
        Box(Modifier.clearAndSetSemantics {})
        return
    }
    val index = kind.ordinal
    val px = { design: Float -> tabDesignDp(design, contentWidthDp).dp }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .offset(x = px(TabBarSpec.imageLeft(index)), y = px(TabBarSpec.glyphY[index]))
            .requiredSize(px(TabBarSpec.glyphSize[index]))
            .semantics {
                role = Role.Tab
                contentDescription = title
                this.selected = selected
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
    ) {
        if (pressed) {
            // One shared circle, centered on this cutout. The default ripple is
            // a rectangle and reads as a different gray block on each icon.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .requiredSize(px(TabIconLayout.pressDiameter))
                    .background(line, CircleShape),
            )
        }
        HomeAsset(
            art,
            Modifier.requiredSize(px(TabBarSpec.glyphSize[index])),
        )
    }
}

@Composable
internal fun TabCenterBump(contentWidthDp: Float, selected: Boolean, onClick: () -> Unit) {
    val px = { design: Float -> tabDesignDp(design, contentWidthDp).dp }
    val diameter = px(TabBarSpec.bumpDiameter)
    val blur = px(TabBarSpec.bumpShadowRadius)
    val drop = px(TabBarSpec.bumpShadowY)
    // The blur spreads past the disc. The layer has to be larger than the disc
    // or the offscreen buffer clips the shadow before the island can erase it.
    val bleed = blur * 3 + drop
    Box(Modifier.offset(y = px(TabBarSpec.bumpY)).size(diameter)) {
        Box(
            Modifier
                .offset(x = -bleed, y = -bleed)
                .size(diameter + bleed * 2)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            Box(
                Modifier
                    .offset(x = bleed, y = bleed)
                    .size(diameter)
                    .bridgeDropShadow(CircleShape, blur, drop)
                    .background(cn.com.qlutch.app.ui.qlutchSurface(), CircleShape),
            )
            Canvas(Modifier.fillMaxSize()) {
                val unit = px(1f).toPx()
                val bleedPx = bleed.toPx()
                val bumpLeft = (TabBarSpec.frameWidth - TabBarSpec.bumpDiameter) / 2f
                val left = (TabBarSpec.islandX - bumpLeft) * unit + bleedPx
                val top = (TabBarSpec.islandY - TabBarSpec.bumpY) * unit + bleedPx
                // Drop the disc shadow where it lands on the island. The part
                // that sticks out above the island stays, at the same blur.
                drawRoundRect(
                    color = Color.Black,
                    topLeft = Offset(left, top),
                    size = Size(TabBarSpec.islandWidth * unit, TabBarSpec.islandHeight * unit),
                    cornerRadius = CornerRadius(TabBarSpec.islandRadius * unit),
                    blendMode = BlendMode.DstOut,
                )
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(cn.com.qlutch.app.ui.qlutchSurface(), CircleShape)
                .then(Modifier.clickable(onClick = onClick))
                .semantics {
                    role = Role.Tab
                    contentDescription = "知识包"
                    this.selected = selected
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            HomeAsset(
                HomeArt.tabPk,
                Modifier
                    .padding(top = px(TabBarSpec.bumpIconTop))
                    .requiredSize(px(TabBarSpec.bumpIcon)),
            )
        }
    }
}

@Composable
internal fun HomeAsset(name: String, modifier: Modifier, crop: Boolean = false) {
    val context = LocalContext.current
    val bitmap = remember(name) { decodeAsset(context, name) }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = if (crop) ContentScale.Crop else ContentScale.Fit)
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(inviteTrack))
    }
}

private fun decodeAsset(context: android.content.Context, name: String): ImageBitmap? {
    return try {
        context.assets.open("home/$name.png").use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}
