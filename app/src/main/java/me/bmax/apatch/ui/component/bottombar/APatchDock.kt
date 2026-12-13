package me.bmax.apatch.ui.component.bottombar

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.unit.toSize
import me.bmax.apatch.ui.theme.AppBackgroundStore
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.abs
import kotlinx.coroutines.delay
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APSnackbarHostState
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.ui.theme.blurEffect
import me.bmax.apatch.util.ui.LocalAPBottomBarPadding
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import me.bmax.apatch.util.ui.LocalAPBottomBarVisible

@Composable
internal fun APatchDockLayout(
    destinations: List<BottomBarDestination>,
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    snackbarHostState: APSnackbarHostState,
    backdrop: LayerBackdrop?,
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = APatchTheme.colors
    var dockVisible by remember(selectedPage) { mutableStateOf(true) }
    var touching by remember(selectedPage) { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(selectedPage) {
        dockVisible = true
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    val showBottomBar = dockVisible
    LaunchedEffect(selectedPage, showBottomBar, resumed, touching) {
        if (showBottomBar && resumed && !touching) {
            delay(5_000)
            dockVisible = false
        }
    }
    val density = LocalDensity.current
    var dockHeight by remember { mutableStateOf(0.dp) }
    CompositionLocalProvider(
        LocalAPBottomBarPadding provides dockHeight,
        LocalAPBottomBarVisible provides showBottomBar,
    ) {
        val navigationInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .pointerInput(selectedPage) {
                    val threshold = 24.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        touching = true
                        try {
                            var origin = down.position
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!pointer.pressed) break
                                val delta = pointer.position - origin
                                if (abs(delta.y) >= threshold && abs(delta.y) > abs(delta.x)) {
                                    dockVisible = delta.y > 0
                                    origin = pointer.position
                                }
                            }
                        } finally {
                            touching = false
                        }
                    }
                },
        ) {
            content(PaddingValues(bottom = dockHeight))
            APSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .windowInsetsPadding(navigationInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(bottom = if (showBottomBar) dockHeight + 12.dp else 12.dp),
            )
            AnimatedVisibility(
                visible = showBottomBar,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .windowInsetsPadding(navigationInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
                enter = slideInVertically(tween(250)) { it } + fadeIn(tween(210)),
                exit = slideOutVertically(tween(210)) { it } + fadeOut(tween(170)),
            ) {
                val dockInset = 6.dp
                val dockShape = RoundedCornerShape(30.dp)
                val glass = me.bmax.apatch.ui.theme.AppBackgroundStore.enabled || backdrop == null
                val count = destinations.size
                val dockWidth by animateDpAsState(
                    if (count <= 2) 232.dp else 372.dp,
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    label = "dockWidth",
                )
                val scope = rememberCoroutineScope()
                var rowWidthPx by remember { mutableStateOf(0f) }
                val itemWidthPx = if (count > 0) rowWidthPx / count else 0f
                val lens = remember { Animatable(0f) }
                var dragging by remember { mutableStateOf(false) }
                var lensBoxPos by remember { mutableStateOf(Offset.Zero) }
                var lensRootSize by remember { mutableStateOf(Size.Zero) }
                val lensRenderer = remember {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) LiquidLensRenderer() else null
                }
                LaunchedEffect(selectedPage, itemWidthPx) {
                    if (!dragging && itemWidthPx > 0f) {
                        lens.animateTo(selectedPage * itemWidthPx, spring(dampingRatio = 0.62f, stiffness = 260f))
                    }
                }
                val lensScale by animateFloatAsState(
                    if (dragging) 1.12f else 1f,
                    spring(dampingRatio = 0.6f, stiffness = 300f),
                    label = "lensScale",
                )
                Box(
                    modifier = Modifier
                        .onSizeChanged { dockHeight = with(density) { it.height.toDp() } }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .widthIn(max = dockWidth)
                        .fillMaxWidth()
                        .shadow(10.dp, dockShape, ambientColor = colors.scrim, spotColor = colors.scrim)
                        .clip(dockShape)
                        .then(
                            if (glass) {
                                Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.08f))
                                    )
                                )
                            } else {
                                Modifier.blurEffect(
                                    backdrop = backdrop,
                                    shape = dockShape,
                                    blendColor = colors.surfaceDock.copy(alpha = 0.8f),
                                )
                            }
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.1f))
                            ),
                            dockShape,
                        )
                        .padding(dockInset),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { rowWidthPx = it.width.toFloat() }
                            .pointerInput(count, itemWidthPx, selectedPage) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragging = true },
                                    onDragEnd = {
                                        dragging = false
                                        if (itemWidthPx > 0f && count > 0) {
                                            val idx = (lens.value / itemWidthPx).roundToInt().coerceIn(0, count - 1)
                                            if (idx != selectedPage) {
                                                onSelectPage(idx)
                                            } else {
                                                scope.launch {
                                                    lens.animateTo(idx * itemWidthPx, spring(dampingRatio = 0.62f, stiffness = 260f))
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        dragging = false
                                        scope.launch {
                                            lens.animateTo(selectedPage * itemWidthPx, spring(dampingRatio = 0.62f, stiffness = 260f))
                                        }
                                    },
                                ) { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        lens.snapTo((lens.value + dragAmount).coerceIn(0f, (count - 1).coerceAtLeast(0) * itemWidthPx))
                                    }
                                }
                            }
                            .onGloballyPositioned { coords ->
                                lensBoxPos = coords.positionInRoot()
                                lensRootSize = coords.findRootCoordinates().size.toSize()
                            }
                            .drawBehind {
                                if (itemWidthPx > 0f) {
                                    val pad = 2.dp.toPx()
                                    val scale = lensScale
                                    val w = (itemWidthPx - pad * 2) * scale
                                    val h = (size.height - pad * 2) * scale
                                    val cx = lens.value + itemWidthPx / 2f
                                    val topLeft = Offset(cx - w / 2f, size.height / 2f - h / 2f)
                                    val radius = CornerRadius(h / 2f, h / 2f)
                                    val bmp = AppBackgroundStore.currentBitmap
                                    val renderer = lensRenderer
                                    if (renderer != null && bmp != null && lensRootSize.width > 0f) {
                                        renderer.draw(
                                            scope = this,
                                            bitmap = bmp,
                                            rootSize = lensRootSize,
                                            boxPos = lensBoxPos,
                                            center = Offset(cx, size.height / 2f),
                                            half = Size(w / 2f, h / 2f),
                                            radius = h / 2f,
                                            zoom = 1.28f,
                                            dim = 0.667f,
                                            density = this.density,
                                        )
                                    } else {
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.14f)),
                                                startY = topLeft.y,
                                                endY = topLeft.y + h,
                                            ),
                                            topLeft = topLeft,
                                            size = Size(w, h),
                                            cornerRadius = radius,
                                        )
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.15f)),
                                                startY = topLeft.y,
                                                endY = topLeft.y + h,
                                            ),
                                            topLeft = topLeft,
                                            size = Size(w, h),
                                            cornerRadius = radius,
                                            style = Stroke(width = 1.2.dp.toPx()),
                                        )
                                    }
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .selectableGroup(),
                        ) {
                            destinations.forEachIndexed { index, destination ->
                                DockNavigationItem(
                                    destination,
                                    selected = selectedPage == index,
                                ) { onSelectPage(index) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DockNavigationItem(
    destination: BottomBarDestination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(destination.label)
    val tint by animateColorAsState(
        if (selected) Color.White else Color.White.copy(alpha = 0.72f),
        label = "dockItemTint",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(26.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Crossfade(selected, Modifier.size(22.dp), animationSpec = tween(190), label = "dockIcon") { active ->
            APIcon(
                imageVector = if (active) destination.iconSelected else destination.iconNotSelected,
                contentDescription = null,
                tint = tint,
            )
        }
        APText(
            text = label,
            modifier = Modifier.clearAndSetSemantics {},
            style = APatchTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
