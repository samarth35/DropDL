package com.samarth.dropdl.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samarth.dropdl.ui.LocalUiPrefs
import com.samarth.dropdl.ui.backdrop.Backdrop
import com.samarth.dropdl.ui.backdrop.backdrops.layerBackdrop
import com.samarth.dropdl.ui.backdrop.backdrops.rememberLayerBackdrop
import com.samarth.dropdl.ui.backdrop.drawBackdrop
import com.samarth.dropdl.ui.backdrop.effects.lens
import com.samarth.dropdl.ui.backdrop.highlight.Highlight
import com.samarth.dropdl.ui.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

data class DockTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
)

data class DockActiveJob(
    val title: String,
    val status: String,
    val progress: Float,
    val isStudio: Boolean,
)

@Stable
class FloatingDockScrollConnection : NestedScrollConnection {
    var isInline by mutableStateOf(false)
        private set

    private var accumulatedDelta = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val dy = available.y
        if (abs(dy) < 0.5f) return Offset.Zero
        if ((dy < 0 && accumulatedDelta > 0) || (dy > 0 && accumulatedDelta < 0)) {
            accumulatedDelta = 0f
        }
        accumulatedDelta += dy
        if (accumulatedDelta < -32f && !isInline) {
            isInline = true
            accumulatedDelta = 0f
        } else if (accumulatedDelta > 26f && isInline) {
            isInline = false
            accumulatedDelta = 0f
        }
        return Offset.Zero
    }

    fun expand() {
        isInline = false
        accumulatedDelta = 0f
    }
}

@Composable
fun FloatingGlassDock(
    tabs: List<DockTabItem>,
    selectedIndex: Int,
    appearanceActive: Boolean,
    activeJob: DockActiveJob?,
    scrollConnection: FloatingDockScrollConnection,
    onSelectTab: (Int) -> Unit,
    onToggleAppearance: () -> Unit,
    onClickActiveJob: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = LocalUiPrefs.current
    val isInline = scrollConnection.isInline && !appearanceActive
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    val barHeight by animateDpAsState(
        targetValue = if (isInline) 50.dp else 62.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock_height",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(
            visible = !isInline && activeJob != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            activeJob?.let { job ->
                ActiveJobMiniPill(
                    job = job,
                    isInline = false,
                    onClick = onClickActiveJob,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isInline) {
                val activeTab = tabs.getOrElse(selectedIndex.coerceIn(0, tabs.lastIndex)) { tabs.first() }
                Box(
                    modifier = Modifier
                        .height(barHeight)
                        .liquidGlass(CircleShape)
                        .clickable { scrollConnection.expand() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = activeTab.icon,
                            contentDescription = activeTab.label,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = activeTab.label,
                            color = onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                if (activeJob != null) {
                    ActiveJobMiniPill(
                        job = activeJob,
                        isInline = true,
                        onClick = onClickActiveJob,
                        modifier = Modifier
                            .weight(1f)
                            .height(barHeight),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            } else {
                FloatingTabPill(
                    tabs = tabs,
                    selectedIndex = if (appearanceActive) -1 else selectedIndex,
                    accent = accent,
                    lowLagMode = prefs.lowLagMode,
                    onSelectTab = onSelectTab,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            val appearanceTint = if (appearanceActive) accent.copy(alpha = 0.28f) else null
            Box(
                modifier = Modifier
                    .size(barHeight)
                    .liquidGlass(
                        shape = CircleShape,
                        surfaceTint = appearanceTint,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleAppearance,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Appearance & Engine",
                    tint = if (appearanceActive) accent else onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ActiveJobMiniPill(
    job: DockActiveJob,
    isInline: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val dotColor = if (job.isStudio) MaterialTheme.colorScheme.secondary else accent

    Box(
        modifier = modifier
            .height(if (isInline) 50.dp else 44.dp)
            .liquidGlass(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (isInline) 12.dp else 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = job.title,
                    color = onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!isInline && job.status.isNotBlank()) {
                    Text(
                        text = job.status,
                        color = onSurface.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${job.progress.roundToInt()}%",
                color = dotColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun FloatingTabPill(
    tabs: List<DockTabItem>,
    selectedIndex: Int,
    accent: Color,
    lowLagMode: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val barGlass = rememberLayerBackdrop()
    val tabRowLayer = rememberLayerBackdrop()
    val appBackdrop = LocalAppBackdrop.current

    val safeIndex = selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    val animPos = remember { Animatable(safeIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(safeIndex.toFloat()) }

    LaunchedEffect(selectedIndex) {
        if (!isDragging && selectedIndex >= 0) {
            animPos.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = 380f,
                ),
            )
        }
    }

    val currentPos = if (isDragging) dragPos else animPos.value
    val travelDist = abs(animPos.velocity)
    val liftAmount by animateFloatAsState(
        targetValue = if (isDragging || travelDist > 0.15f) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pill_lift",
    )

    CompositionLocalProvider(LocalGlassExport provides barGlass) {
        BoxWithConstraints(
            modifier = modifier,
        ) {
            val totalWidthPx = with(density) { (maxWidth - 8.dp).toPx() }.coerceAtLeast(1f)
            val count = tabs.size.coerceAtLeast(1)
            val tabWidthPx = totalWidthPx / count
            val tabWidthDp = (maxWidth - 8.dp) / count
            val pillShape = remember { RoundedCornerShape(percent = 50) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlass(
                        shape = CircleShape,
                        enableLens = true,
                        useExportedBackdrop = true,
                    )
            )

            val pillOffsetX = (currentPos.coerceIn(0f, (count - 1).toFloat()) * tabWidthPx).roundToInt()
            val stretchX = 1f + (abs(animPos.velocity) * 0.03f).coerceIn(0f, 0.18f) + liftAmount * 0.06f
            val squashY = 1f + liftAmount * 0.12f
            val useLensPill = !lowLagMode &&
                appBackdrop != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

            if (selectedIndex >= 0 && (!useLensPill || liftAmount <= 0.45f)) {
                val flatAlpha = if (useLensPill) (0.24f * (1f - liftAmount * 2f)).coerceIn(0f, 0.24f) else 0.24f
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .offset { IntOffset(pillOffsetX, 0) }
                        .width(tabWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = stretchX
                            scaleY = squashY
                        }
                        .clip(pillShape)
                        .background(accent.copy(alpha = flatAlpha), pillShape)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .layerBackdrop(tabRowLayer)
                    .pointerInput(count, tabWidthPx) {
                        detectTapGestures { offset ->
                            val idx = (offset.x / tabWidthPx).toInt().coerceIn(0, count - 1)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(idx)
                        }
                    }
                    .pointerInput(count, tabWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                dragPos = (offset.x / tabWidthPx - 0.5f).coerceIn(0f, (count - 1).toFloat())
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val nextFloat = (change.position.x / tabWidthPx - 0.5f)
                                    .coerceIn(0f, (count - 1).toFloat())
                                if (nextFloat.roundToInt() != dragPos.roundToInt()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                dragPos = nextFloat
                            },
                            onDragEnd = {
                                val target = dragPos.roundToInt().coerceIn(0, count - 1)
                                isDragging = false
                                scope.launch { animPos.snapTo(dragPos) }
                                onSelectTab(target)
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val onSurface = MaterialTheme.colorScheme.onSurface
                tabs.forEachIndexed { idx, tab ->
                    val isSelected = idx == selectedIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) accent else onSurface.copy(alpha = 0.72f),
                                modifier = Modifier.size(19.dp),
                            )
                            if (tab.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 6.dp, y = (-3).dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (tab.badgeCount > 0 && tab.id == "saved") {
                                "${tab.label} (${tab.badgeCount.coerceAtMost(99)})"
                            } else {
                                tab.label
                            },
                            color = if (isSelected) accent else onSurface.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (selectedIndex >= 0 && useLensPill && liftAmount > 0.04f) {
                val fillTint = accent.copy(alpha = (0.24f * (1f - liftAmount)).coerceIn(0f, 0.24f))
                val pillBackdrop = remember(appBackdrop, barGlass, tabRowLayer, fillTint) {
                    PillCompositeBackdrop(appBackdrop, barGlass, tabRowLayer) { fillTint }
                }
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .offset { IntOffset(pillOffsetX, 0) }
                        .width(tabWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = stretchX
                            scaleY = squashY
                        }
                        .drawBackdrop(
                            backdrop = pillBackdrop,
                            shape = { pillShape },
                            effects = {
                                lens(
                                    refractionHeight = 12.dp.toPx() * liftAmount,
                                    refractionAmount = 14.dp.toPx() * liftAmount,
                                    chromaticAberration = true,
                                )
                            },
                            highlight = {
                                if (liftAmount > 0.08f) Highlight.Default.copy(alpha = liftAmount) else null
                            },
                            shadow = {
                                if (liftAmount > 0.08f) {
                                    Shadow(
                                        radius = 12.dp,
                                        offset = DpOffset(0.dp, 2.dp),
                                        color = Color.Black.copy(alpha = 0.28f * liftAmount),
                                    )
                                } else {
                                    null
                                }
                            },
                        )
                )
            }
        }
    }
}

private class PillCompositeBackdrop(
    private val page: Backdrop,
    private val bar: Backdrop,
    private val tabs: Backdrop,
    private val fill: () -> Color,
) : Backdrop {
    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        with(page) { drawBackdrop(density, coordinates, layerBlock) }
        with(bar) { drawBackdrop(density, coordinates, layerBlock) }
        val color = fill()
        if (color.alpha > 0f) {
            drawRect(
                color = color,
                topLeft = Offset(-size.width, -size.height),
                size = Size(size.width * 3, size.height * 3),
            )
        }
        with(tabs) { drawBackdrop(density, coordinates, layerBlock) }
    }
}
