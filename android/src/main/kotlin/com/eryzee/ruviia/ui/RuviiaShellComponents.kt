package com.eryzee.ruviia.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog as PlatformDialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.eryzee.ruviia.R
import com.eryzee.ruviia.theme.RuviiaTheme
import com.eryzee.ruviia.theme.Tokens
import com.eryzee.ruviia.theme.currentColors
import com.eryzee.ruviia.theme.currentShadows
import kotlin.math.min
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ------------------------------------------------------------ BottomNav
// Port: components/organisms/BottomNav (BottomNav.module.css)

data class BottomNavItem(
    val id: String,
    val label: String,
    val icon: @Composable () -> Unit,
    val count: Int = 0,
)

private const val MORE_SLOT_ID = "more"

@Composable
fun BottomNav(
    items: List<BottomNavItem>,
    activeId: String?,
    onSelect: (String) -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier,
    moreLabel: String = stringResource(R.string.nav_more),
    moreOpen: Boolean = false,
    moreCount: Int = 0,
    barLabel: String = stringResource(R.string.nav_bar_label),
) {
    val c = currentColors()
    val view = LocalView.current
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()
    val gap = Tokens.Spacing.xs
    val gapPx = with(density) { gap.toPx() }
    val snapMarginPx = with(density) { Tokens.Spacing.sm.toPx() }
    val totalSlots = items.size + 1

    val slotWidths = remember { mutableStateMapOf<Int, Float>() }
    var rowHeightPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var previewIndex by remember { mutableIntStateOf(-1) }

    val currentItems by rememberUpdatedState(items)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnOpenMore by rememberUpdatedState(onOpenMore)

    val selectedIndex = when {
        activeId == MORE_SLOT_ID || moreOpen -> items.size
        activeId != null -> items.indexOfFirst { it.id == activeId }
        else -> -1
    }
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)

    fun leftOf(index: Int): Float {
        var x = 0f
        for (i in 0 until index) {
            x += (slotWidths[i] ?: 0f) + gapPx
        }
        return x
    }

    fun slotAt(contentX: Float, currentPreview: Int): Int? {
        if (totalSlots <= 0) return null
        val first = 0
        val last = totalSlots - 1
        if (contentX < leftOf(first)) return first
        if (contentX > leftOf(last) + (slotWidths[last] ?: 0f)) return last
        for (i in 0 until totalSlots) {
            val left = leftOf(i)
            val w = slotWidths[i] ?: continue
            val margin = if (i == currentPreview) 0f else min(snapMarginPx, w / 3f)
            if (contentX >= left + margin && contentX <= left + w - margin) return i
        }
        return if (currentPreview in 0 until totalSlots) currentPreview else null
    }

    val targetIndex = if (dragging && previewIndex >= 0) previewIndex else selectedIndex
    val targetMeasuredWidth = if (targetIndex >= 0) slotWidths[targetIndex] ?: 0f else 0f
    val targetLeft = if (targetIndex >= 0) leftOf(targetIndex) else 0f
    val targetRight = targetLeft + targetMeasuredWidth

    val indicatorLeftAnim = remember { Animatable(0f) }
    val indicatorRightAnim = remember { Animatable(0f) }
    var hasPositioned by remember { mutableStateOf(false) }
    var lastTargetLeft by remember { mutableFloatStateOf(0f) }
    val easing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )

    LaunchedEffect(targetIndex, targetLeft, targetRight, reduceMotion) {
        if (targetIndex < 0) {
            hasPositioned = false
            return@LaunchedEffect
        }
        if (targetMeasuredWidth <= 0f) return@LaunchedEffect
        if (!hasPositioned || reduceMotion) {
            indicatorLeftAnim.snapTo(targetLeft)
            indicatorRightAnim.snapTo(targetRight)
            lastTargetLeft = targetLeft
            hasPositioned = true
            return@LaunchedEffect
        }
        val forward = targetLeft > lastTargetLeft
        val moved = targetLeft != lastTargetLeft
        lastTargetLeft = targetLeft
        val leadSpec = tween<Float>(
            durationMillis = Tokens.Motion.baseMillis,
            delayMillis = 0,
            easing = easing,
        )
        val trailSpec = tween<Float>(
            durationMillis = Tokens.Motion.baseMillis,
            delayMillis = if (moved) Tokens.Motion.stretchMillis else 0,
            easing = easing,
        )
        coroutineScope {
            if (forward) {
                launch { indicatorRightAnim.animateTo(targetRight, leadSpec) }
                launch { indicatorLeftAnim.animateTo(targetLeft, trailSpec) }
            } else {
                launch { indicatorLeftAnim.animateTo(targetLeft, leadSpec) }
                launch { indicatorRightAnim.animateTo(targetRight, trailSpec) }
            }
        }
    }

    val showIndicator = targetIndex >= 0 && targetMeasuredWidth > 0f && rowHeightPx > 0f
    val currentLeft = indicatorLeftAnim.value
    val currentWidth = (indicatorRightAnim.value - currentLeft).coerceAtLeast(0f)
    val tileShape = RoundedCornerShape(Tokens.Radius.lg)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(c.canvas)
            .navigationBarsPadding()
            .padding(horizontal = Tokens.Spacing.sm, vertical = Tokens.Spacing.iconGap)
            .semantics {
                if (barLabel.isNotBlank()) contentDescription = barLabel
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(totalSlots) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            previewIndex = if (currentSelectedIndex >= 0) {
                                currentSelectedIndex
                            } else {
                                slotAt(start.x, -1) ?: -1
                            }
                            dragging = true
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val target = slotAt(change.position.x, previewIndex) ?: previewIndex
                            if (target != previewIndex && target >= 0) {
                                previewIndex = target
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        },
                        onDragEnd = {
                            val target = previewIndex
                            dragging = false
                            previewIndex = -1
                            if (target in 0 until totalSlots) {
                                if (target < currentItems.size) {
                                    currentOnSelect(currentItems[target].id)
                                } else {
                                    currentOnOpenMore()
                                }
                            }
                        },
                        onDragCancel = {
                            dragging = false
                            previewIndex = -1
                        },
                    )
                },
        ) {
            if (showIndicator) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = currentLeft }
                        .size(
                            width = with(density) { currentWidth.toDp() },
                            height = with(density) { rowHeightPx.toDp() },
                        )
                        .clip(tileShape)
                        .background(c.navSelected),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { rowHeightPx = it.size.height.toFloat() },
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val current = activeId == item.id && !moreOpen
                    val visuallySelected = if (dragging && previewIndex >= 0) {
                        index == previewIndex
                    } else {
                        current
                    }
                    BottomNavSlot(
                        label = item.label,
                        selected = current,
                        visuallySelected = visuallySelected,
                        count = item.count,
                        onClick = { onSelect(item.id) },
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { slotWidths[index] = it.size.width.toFloat() },
                        icon = item.icon,
                    )
                }
                val moreIndex = items.size
                val moreCurrent = activeId == MORE_SLOT_ID || moreOpen
                val moreVisuallySelected = if (dragging && previewIndex >= 0) {
                    moreIndex == previewIndex
                } else {
                    moreCurrent
                }
                BottomNavSlot(
                    label = moreLabel,
                    selected = moreCurrent,
                    visuallySelected = moreVisuallySelected,
                    count = moreCount,
                    onClick = onOpenMore,
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { slotWidths[moreIndex] = it.size.width.toFloat() },
                    icon = { MoreHorizIcon() },
                )
            }
        }
    }
}

@Composable
private fun BottomNavSlot(
    label: String,
    selected: Boolean,
    visuallySelected: Boolean,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val c = currentColors()
    val reduceMotion = rememberReduceMotion()
    val animSpec = tween<Color>(
        durationMillis = if (reduceMotion) 0 else Tokens.Motion.fastMillis,
        easing = CubicBezierEasing(
            Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
            Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
        ),
    )
    val iconColor by animateColorAsState(
        targetValue = if (visuallySelected) c.accentText else c.inkSecondary,
        animationSpec = animSpec,
        label = "bottomNavIconColor",
    )
    val labelColor by animateColorAsState(
        targetValue = if (visuallySelected) c.inkPrimary else c.inkSecondary,
        animationSpec = animSpec,
        label = "bottomNavLabelColor",
    )
    val tileShape = RoundedCornerShape(Tokens.Radius.lg)

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
            .clip(tileShape)
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = Tokens.Spacing.iconGap)
            .semantics {
                this.selected = selected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.half, Alignment.CenterVertically),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(Tokens.Interaction.iconMd),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentColor provides iconColor) {
                    icon()
                }
            }
            if (count > 0) {
                val badgeText = if (count > 99) "99+" else count.toString()
                val badgeShape = RoundedCornerShape(Tokens.Radius.pill)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .graphicsLayer {
                            translationX = size.width * 0.45f
                            translationY = -size.height * 0.35f
                        }
                        .defaultMinSize(minWidth = Tokens.Spacing.md, minHeight = Tokens.Spacing.md)
                        .border(
                            Tokens.Interaction.strokeStrong,
                            if (visuallySelected) c.navSelected else c.canvas,
                            badgeShape,
                        )
                        .clip(badgeShape)
                        .background(c.accent)
                        .padding(horizontal = Tokens.Spacing.half),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeText,
                        style = Tokens.Typography.overline.merge(
                            TextStyle(
                                fontFamily = Tokens.FontFamilies.number,
                                fontWeight = FontWeight.Bold,
                                color = c.onPrimary,
                            ),
                        ),
                    )
                }
            }
        }
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = Tokens.Typography.caption.merge(
                TextStyle(
                    color = labelColor,
                    fontWeight = if (count > 0) FontWeight.SemiBold else Tokens.Typography.caption.fontWeight,
                ),
            ),
        )
    }
}

@Composable
private fun MoreHorizIcon() {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconMd)) {
        val unit = size.minDimension / 24f
        val r = 1.6f * unit
        drawCircle(color = color, radius = r, center = Offset(5f * unit, 12f * unit))
        drawCircle(color = color, radius = r, center = Offset(12f * unit, 12f * unit))
        drawCircle(color = color, radius = r, center = Offset(19f * unit, 12f * unit))
    }
}

// ------------------------------------------------------------ Sheet
// Port: components/atoms/Sheet (Sheet.module.css)

enum class SheetGround {
    Raised,
    Canvas,
}

@Composable
fun Sheet(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    hideTitle: Boolean = false,
    ground: SheetGround = SheetGround.Raised,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!open) return
    PlatformDialog(
        onDismissRequest = { onOpenChange(false) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(dialogWindow) {
            configureModalDialogWindow(dialogWindow)
            onDispose {}
        }
        SheetOverlay(
            title = title,
            hideTitle = hideTitle,
            ground = ground,
            onDismiss = { onOpenChange(false) },
            modifier = modifier,
            content = content,
        )
    }
}

@Composable
private fun SheetOverlay(
    title: String,
    hideTitle: Boolean,
    ground: SheetGround,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = currentColors()
    val s = currentShadows()
    val focusManager = LocalFocusManager.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val sheetEasing = CubicBezierEasing(
        Tokens.Motion.sheet.x1, Tokens.Motion.sheet.y1,
        Tokens.Motion.sheet.x2, Tokens.Motion.sheet.y2,
    )
    val arrive = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }
    var lastVelocity by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            arrive.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = Tokens.Motion.slowMillis,
                    easing = sheetEasing,
                ),
            )
        }
    }

    val panelColor = when (ground) {
        SheetGround.Raised -> c.raised
        SheetGround.Canvas -> c.canvas
    }
    val sheetShape = RoundedCornerShape(
        topStart = Tokens.Radius.xl,
        topEnd = Tokens.Radius.xl,
        bottomStart = Tokens.Radius.zero,
        bottomEnd = Tokens.Radius.zero,
    )
    val scrimColor = c.scrim.copy(alpha = c.scrim.alpha * arrive.value)
    val closeDescription = stringResource(R.string.sheet_close)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = modifier
                    .padding(top = Tokens.Spacing.xxxl)
                    .fillMaxWidth()
                    .onGloballyPositioned { sheetHeightPx = it.size.height.toFloat() }
                    .graphicsLayer {
                        val slideOffset = (1f - arrive.value) * sheetHeightPx.coerceAtLeast(1f)
                        translationY = slideOffset + dragOffsetY.value
                    }
                    .dropShadow(shadowOf(s.dialog).drop, sheetShape)
                    .clip(sheetShape)
                    .background(panelColor)
                    .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                    .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDismiss,
                        )
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { lastVelocity = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    lastVelocity = dragAmount
                                    scope.launch {
                                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        dragOffsetY.snapTo(next)
                                    }
                                },
                                onDragEnd = {
                                    val threshold = sheetHeightPx / 3f
                                    val fastDown = lastVelocity > with(density) { Tokens.Spacing.md.toPx() }
                                    if (dragOffsetY.value > threshold || (fastDown && dragOffsetY.value > 0f)) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            dragOffsetY.animateTo(
                                                targetValue = 0f,
                                                animationSpec = tween(
                                                    durationMillis = if (reduceMotion) 0 else Tokens.Motion.slowMillis,
                                                    easing = sheetEasing,
                                                ),
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragOffsetY.snapTo(0f) }
                                },
                            )
                        }
                        .semantics { contentDescription = closeDescription },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(Tokens.Spacing.xxl + Tokens.Spacing.sm)
                            .height(Tokens.Spacing.xs)
                            .clip(RoundedCornerShape(Tokens.Radius.pill))
                            .background(c.lineStrong.copy(alpha = 0.5f)),
                    )
                }
                if (!hideTitle) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(
                            start = Tokens.Spacing.card,
                            end = Tokens.Spacing.card,
                            bottom = Tokens.Spacing.sm,
                        ),
                        style = Tokens.Typography.title.merge(TextStyle(color = c.inkPrimary)),
                    )
                }
                CompositionLocalProvider(LocalFieldSurfaceRaised provides (ground == SheetGround.Raised)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        content = content,
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------ NavItem
// Port: components/molecules/NavItem (NavItem.module.css)

@Composable
fun NavItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    active: Boolean = false,
    count: Int = 0,
    unpublished: Boolean = false,
) {
    val c = currentColors()
    val reduceMotion = rememberReduceMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val waiting = count > 0
    val shape = RoundedCornerShape(Tokens.Radius.md)

    val groundTarget = when {
        active -> c.navSelected
        pressed || hovered -> c.controlHover
        else -> Color.Transparent
    }
    val ground by animateColorAsState(
        targetValue = groundTarget,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else Tokens.Motion.fastMillis,
            easing = CubicBezierEasing(
                Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
                Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
            ),
        ),
        label = "navItemGround",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
            .clip(shape)
            .background(ground)
            .hoverable(interaction)
            .selectable(
                selected = active,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = Tokens.Spacing.md, vertical = Tokens.Spacing.sm)
            .semantics { this.selected = active },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        icon?.let {
            Box(
                modifier = Modifier.size(Tokens.Interaction.iconMd),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides if (active) c.accentText else c.inkSecondary,
                ) {
                    it()
                }
            }
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = Tokens.Typography.label.merge(
                TextStyle(
                    color = if (active || waiting) c.inkPrimary else c.inkSecondary,
                    fontWeight = if (waiting) FontWeight.SemiBold else Tokens.Typography.label.fontWeight,
                ),
            ),
        )
        if (unpublished) {
            Box(
                modifier = Modifier
                    .size(Tokens.Spacing.iconGap)
                    .clip(RoundedCornerShape(Tokens.Radius.pill))
                    .background(c.accent),
            )
        }
        if (waiting) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                style = Tokens.Typography.numberCaption.merge(
                    TextStyle(color = c.accentText, fontWeight = FontWeight.Bold),
                ),
            )
        }
    }
}

// ------------------------------------------------------------ Island
// Port: components/atoms/Island (Island.module.css)

@Composable
fun Island(
    modifier: Modifier = Modifier,
    edgeToEdge: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = currentColors()
    val s = currentShadows()
    if (edgeToEdge) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(c.surface),
            content = content,
        )
    } else {
        val shape = RoundedCornerShape(Tokens.Radius.xl)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .dropShadow(shadowOf(s.raised).drop, shape)
                .clip(shape)
                .background(c.surface)
                .border(Tokens.Interaction.strokeHairline, c.lineSubtle, shape),
            content = content,
        )
    }
}

// ------------------------------------------------------------ GroupedList & ListRow
// Port: components/atoms/GroupedList (GroupedList.module.css)
// Port: components/molecules/ListRow (ListRow.module.css)

@Composable
fun GroupedList(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = currentColors()
    val s = currentShadows()
    val trayShape = RoundedCornerShape(Tokens.Radius.lg)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(trayShape)
            .background(c.sunken)
            .insetShadow(shadowOf(s.well).inset, trayShape)
            .padding(Tokens.Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.half),
        content = content,
    )
}

@Composable
fun GroupedListItem(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val c = currentColors()
    val tileShape = RoundedCornerShape(Tokens.Radius.md)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(tileShape)
            .background(c.surface),
    ) {
        content()
    }
}

@Composable
fun ListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
    subtitle: String? = null,
    preview: String? = null,
    strongTitle: Boolean = false,
    selected: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = currentColors()
    val reduceMotion = rememberReduceMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Tokens.Radius.md)

    val groundTarget = when {
        selected -> c.accentSoft
        pressed || hovered -> c.controlHover
        else -> Color.Transparent
    }
    val ground by animateColorAsState(
        targetValue = groundTarget,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else Tokens.Motion.fastMillis,
            easing = CubicBezierEasing(
                Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
                Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
            ),
        ),
        label = "listRowGround",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
            .clip(shape)
            .background(ground)
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(Tokens.Spacing.md)
            .semantics { this.selected = selected },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.half),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = (if (strongTitle) Tokens.Typography.bodyStrong else Tokens.Typography.body).merge(
                        TextStyle(color = c.inkPrimary),
                    ),
                )
                meta?.let {
                    Text(
                        text = it,
                        style = Tokens.Typography.numberCaption.merge(TextStyle(color = c.inkTertiary)),
                    )
                }
            }
            subtitle?.let {
                Text(
                    text = it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = Tokens.Typography.body.merge(TextStyle(color = c.inkSecondary)),
                )
            }
            preview?.let {
                Text(
                    text = it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
                )
            }
        }
        trailing?.invoke()
    }
}

// ------------------------------------------------------------ PageHeader
// Port: components/atoms/PageHeader (PageHeader.module.css)

@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    lead: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val c = currentColors()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.xl, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = Tokens.Typography.headline.merge(TextStyle(color = c.inkPrimary)),
            )
            actions?.let {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    content = it,
                )
            }
        }
        summary?.let {
            Text(
                text = it,
                style = Tokens.Typography.numberBody.merge(TextStyle(color = c.inkTertiary)),
            )
        }
        lead?.let {
            Text(
                text = it,
                modifier = Modifier.padding(top = Tokens.Spacing.xs),
                style = Tokens.Typography.body.merge(TextStyle(color = c.inkSecondary)),
            )
        }
        content?.invoke()
    }
}

// ------------------------------------------------------------ Spinner
// Port: components/atoms/Spinner (Spinner.module.css)

@Composable
fun Spinner(
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Small,
    accentTone: Boolean = true,
    label: String = stringResource(R.string.spinner_loading),
) {
    val c = currentColors()
    val reduceMotion = rememberReduceMotion()
    val spinnerSize = when (size) {
        ButtonSize.Small -> Tokens.Interaction.iconSm
        ButtonSize.Medium -> Tokens.Interaction.iconMd
        ButtonSize.Large -> Tokens.Spacing.xxl
    }
    val arcColor = if (accentTone) c.accent else LocalContentColor.current
    val trackColor = if (accentTone) c.lineSubtle else arcColor.copy(alpha = 0.25f)

    val angle = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "spinner")
        val animatedAngle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = Tokens.Motion.slowMillis * 2 + Tokens.Motion.baseMillis,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "spinnerAngle",
        )
        animatedAngle
    }

    Canvas(
        modifier = modifier
            .size(spinnerSize)
            .graphicsLayer { rotationZ = angle }
            .semantics { if (label.isNotBlank()) contentDescription = label },
    ) {
        val unit = this.size.minDimension / 24f
        val strokeWidth = 2.5f * unit
        val inset = 2.5f * unit
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth),
        )
        drawArc(
            color = arcColor,
            startAngle = -90f,
            sweepAngle = 94f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

// ------------------------------------------------------------ ToastBanner
// Port: components/molecules/Toast (Toast.module.css)

enum class ToastTone {
    Neutral,
    Success,
    Warning,
    Danger,
}

data class ToastMessage(
    val id: Long,
    val title: String,
    val description: String? = null,
    val tone: ToastTone = ToastTone.Neutral,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMillis: Int = 6000,
)

@Composable
fun ToastBanner(
    toast: ToastMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (toast == null) return
    val c = currentColors()
    val s = currentShadows()
    val focusManager = LocalFocusManager.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val easing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )

    val toneColor = when (toast.tone) {
        ToastTone.Neutral -> c.inkSecondary
        ToastTone.Success -> c.success
        ToastTone.Warning -> c.warning
        ToastTone.Danger -> c.danger
    }
    val arrive = remember(toast.id) { Animatable(if (reduceMotion) 1f else 0f) }
    val timerFraction = remember(toast.id) { Animatable(1f) }
    val swipeX = remember(toast.id) { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(toast.id, reduceMotion) {
        if (!reduceMotion) {
            launch {
                arrive.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = Tokens.Motion.baseMillis, easing = easing),
                )
            }
        }
        timerFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = toast.durationMillis.coerceAtLeast(6000),
                easing = LinearEasing,
            ),
        )
        onDismiss()
    }

    val shape = RoundedCornerShape(Tokens.Radius.lg)
    val risePx = with(LocalDensity.current) { Tokens.Spacing.sm.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = Tokens.Interaction.dialogWidth)
            .onGloballyPositioned { cardWidthPx = it.size.width.toFloat() }
            .graphicsLayer {
                alpha = arrive.value * (1f - (swipeX.value / cardWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f))
                translationY = (1f - arrive.value) * risePx
                translationX = swipeX.value
            }
            .pointerInput(toast.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            swipeX.snapTo((swipeX.value + dragAmount).coerceAtLeast(0f))
                        }
                    },
                    onDragEnd = {
                        if (swipeX.value > cardWidthPx * 0.25f) {
                            onDismiss()
                        } else {
                            scope.launch {
                                swipeX.animateTo(
                                    0f,
                                    tween(durationMillis = Tokens.Motion.baseMillis, easing = easing),
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { swipeX.snapTo(0f) }
                    },
                )
            }
            .dropShadow(shadowOf(s.overlay).drop, shape)
            .clip(shape)
            .background(c.raised)
            .border(Tokens.Interaction.strokeHairline, c.lineSubtle, shape),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = timerFraction.value
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .background(toneColor.copy(alpha = 0.12f)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Tokens.Spacing.lg,
                    top = Tokens.Spacing.md,
                    end = Tokens.Spacing.sm,
                    bottom = Tokens.Spacing.md,
                ),
            horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToastToneIcon(tone = toast.tone, color = toneColor)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.half),
            ) {
                Text(
                    text = toast.title,
                    style = Tokens.Typography.bodyStrong.merge(TextStyle(color = c.inkPrimary)),
                )
                toast.description?.let {
                    Text(
                        text = it,
                        style = Tokens.Typography.body.merge(TextStyle(color = c.inkSecondary)),
                    )
                }
            }
            if (toast.actionLabel != null && toast.onAction != null) {
                Button(
                    onClick = {
                        toast.onAction.invoke()
                        onDismiss()
                    },
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.Small,
                ) {
                    Text(toast.actionLabel)
                }
            }
            val dismissLabel = stringResource(R.string.toast_dismiss)
            Box(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = Tokens.Interaction.touchTargetAndroid,
                        minHeight = Tokens.Interaction.touchTargetAndroid,
                    )
                    .clip(RoundedCornerShape(Tokens.Radius.md))
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .semantics { contentDescription = dismissLabel },
                contentAlignment = Alignment.Center,
            ) {
                ToastCloseIcon(color = c.inkSecondary)
            }
        }
    }
}

@Composable
private fun ToastToneIcon(tone: ToastTone, color: Color) {
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconMd)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 2f * unit
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tone) {
            ToastTone.Success -> {
                drawCircle(color, radius = 9f * unit, center = Offset(12f * unit, 12f * unit), style = stroke)
                val check = Path().apply {
                    moveTo(8.5f * unit, 12.5f * unit)
                    lineTo(11f * unit, 15f * unit)
                    lineTo(16f * unit, 9.5f * unit)
                }
                drawPath(check, color, style = stroke)
            }
            ToastTone.Warning -> {
                val tri = Path().apply {
                    moveTo(12f * unit, 4f * unit)
                    lineTo(20.5f * unit, 19f * unit)
                    lineTo(3.5f * unit, 19f * unit)
                    close()
                }
                drawPath(tri, color, style = stroke)
                drawLine(color, Offset(12f * unit, 9.5f * unit), Offset(12f * unit, 13.5f * unit), strokeWidth, StrokeCap.Round)
                drawCircle(color, radius = 1f * unit, center = Offset(12f * unit, 16.5f * unit))
            }
            ToastTone.Danger -> {
                drawCircle(color, radius = 9f * unit, center = Offset(12f * unit, 12f * unit), style = stroke)
                drawLine(color, Offset(12f * unit, 8f * unit), Offset(12f * unit, 13f * unit), strokeWidth, StrokeCap.Round)
                drawCircle(color, radius = 1f * unit, center = Offset(12f * unit, 16.5f * unit))
            }
            ToastTone.Neutral -> {
                drawCircle(color, radius = 9f * unit, center = Offset(12f * unit, 12f * unit), style = stroke)
                drawLine(color, Offset(12f * unit, 11f * unit), Offset(12f * unit, 16f * unit), strokeWidth, StrokeCap.Round)
                drawCircle(color, radius = 1f * unit, center = Offset(12f * unit, 8f * unit))
            }
        }
    }
}

@Composable
private fun ToastCloseIcon(color: Color) {
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 2f * unit
        drawLine(color, Offset(6f * unit, 6f * unit), Offset(18f * unit, 18f * unit), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(18f * unit, 6f * unit), Offset(6f * unit, 18f * unit), strokeWidth, StrokeCap.Round)
    }
}

// ------------------------------------------------------------ StatTile
// Port: components/molecules/StatTile (StatTile.module.css)

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    accentValue: Boolean = false,
    largeValue: Boolean = false,
    dangerValue: Boolean = false,
) {
    val c = currentColors()
    val s = currentShadows()
    val shape = RoundedCornerShape(Tokens.Radius.lg)
    val valueColor = when {
        dangerValue -> c.danger
        accentValue -> c.accentText
        else -> c.inkPrimary
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .dropShadow(shadowOf(s.raised).drop, shape)
            .clip(shape)
            .background(c.raised)
            .border(Tokens.Interaction.strokeHairline, c.lineSubtle, shape)
            .padding(horizontal = Tokens.Spacing.lg, vertical = Tokens.Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        Text(
            text = label,
            style = Tokens.Typography.label.merge(TextStyle(color = c.inkSecondary)),
        )
        Text(
            text = value,
            style = (if (largeValue) Tokens.Typography.display else Tokens.Typography.numberFigure).merge(
                TextStyle(color = valueColor),
            ),
        )
        caption?.let {
            Text(
                text = it,
                style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
            )
        }
    }
}

// ------------------------------------------------------------ EmptyState
// Port: components/molecules/EmptyState (EmptyState.module.css)

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val c = currentColors()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Tokens.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        Text(
            text = title,
            style = Tokens.Typography.title.merge(TextStyle(color = c.inkPrimary)),
        )
        description?.let {
            Text(
                text = it,
                style = Tokens.Typography.body.merge(TextStyle(color = c.inkTertiary)),
            )
        }
        action?.let {
            Box(modifier = Modifier.padding(top = Tokens.Spacing.sm)) {
                it()
            }
        }
    }
}

// ------------------------------------------------------------ InboxList
// Port: components/organisms/InboxList (InboxList.module.css)

data class InboxListItem(
    val id: String,
    val title: String,
    val meta: String? = null,
    val subtitle: String? = null,
    val preview: String? = null,
)

@Composable
fun <F> InboxList(
    title: String,
    filterValue: F,
    filterOptions: List<SegmentOption<F>>,
    onFilterChange: (F) -> Unit,
    searchValue: String,
    onSearchChange: (String) -> Unit,
    searchPlaceholder: String,
    items: List<InboxListItem>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    selectedId: String? = null,
    headerActions: (@Composable RowScope.() -> Unit)? = null,
    empty: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        PageHeader(
            title = title,
            summary = summary,
            actions = headerActions,
        )
        SegmentedControl(
            label = title,
            options = filterOptions,
            value = filterValue,
            onValueChange = onFilterChange,
            fullWidth = true,
        )
        Input(
            value = searchValue,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            shape = ButtonShape.Pill,
            singleLine = true,
            iconStart = { SearchIcon() },
            placeholder = { Text(searchPlaceholder) },
        )
        if (items.isEmpty()) {
            empty?.invoke()
        } else {
            GroupedList {
                items.forEach { item ->
                    GroupedListItem {
                        ListRow(
                            title = item.title,
                            meta = item.meta,
                            subtitle = item.subtitle,
                            preview = item.preview,
                            strongTitle = true,
                            selected = item.id == selectedId,
                            onClick = { onSelect(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchIcon() {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        val u = size.minDimension / 24f
        val stroke = 2f * u
        drawCircle(
            color = color,
            radius = 7f * u,
            center = Offset(11f * u, 11f * u),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = color,
            start = Offset(16f * u, 16f * u),
            end = Offset(20f * u, 20f * u),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StatTileEmptyInboxLightPreview() {
    RuviiaTheme(darkTheme = false) {
        Column(modifier = Modifier.padding(Tokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md)) {
            StatTile(label = "Sisa jatah hari ini", value = "Rp 50.000", caption = "Jatah Rp 50.000", accentValue = true, largeValue = true)
            EmptyState(title = "Belum ada data", description = "Tambahkan catatan terlebih dahulu.")
            InboxList(
                title = "Kategori",
                summary = "2 kategori",
                filterValue = "all",
                filterOptions = listOf(SegmentOption("all", "Semua"), SegmentOption("daily", "Harian")),
                onFilterChange = {},
                searchValue = "",
                onSearchChange = {},
                searchPlaceholder = "Cari kategori",
                items = listOf(InboxListItem("makan", "Makan", meta = "Harian", subtitle = "bakso, nasi")),
                onSelect = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatTileEmptyInboxDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        Box(modifier = Modifier.background(currentColors().background).padding(Tokens.Spacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md)) {
                StatTile(label = "Sisa jatah hari ini", value = "Rp 50.000", caption = "Jatah Rp 50.000", accentValue = true, largeValue = true)
                InboxList(
                    title = "Kategori",
                    summary = "2 kategori",
                    filterValue = "all",
                    filterOptions = listOf(SegmentOption("all", "Semua"), SegmentOption("daily", "Harian")),
                    onFilterChange = {},
                    searchValue = "",
                    onSearchChange = {},
                    searchPlaceholder = "Cari kategori",
                    items = emptyList(),
                    onSelect = {},
                    empty = { EmptyState(title = "Tidak ada kategori yang cocok.") },
                )
            }
        }
    }
}

// ------------------------------------------------------------ Previews

@Composable
private fun SampleNavHomeIcon() {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconMd)) {
        val u = size.minDimension / 24f
        val s = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(4f * u, 11f * u)
            lineTo(12f * u, 4f * u)
            lineTo(20f * u, 11f * u)
            lineTo(20f * u, 20f * u)
            lineTo(4f * u, 20f * u)
            close()
        }
        drawPath(p, color, style = s)
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomNavHomeLightPreview() {
    RuviiaTheme(darkTheme = false) {
        BottomNav(
            items = listOf(
                BottomNavItem("home", "Beranda", { SampleNavHomeIcon() }),
                BottomNavItem("income", "Pemasukan", { SampleNavHomeIcon() }, count = 2),
                BottomNavItem("history", "Riwayat", { SampleNavHomeIcon() }),
                BottomNavItem("wallet", "Dompet", { SampleNavHomeIcon() }),
            ),
            activeId = "home",
            onSelect = {},
            onOpenMore = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomNavHomeDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        BottomNav(
            items = listOf(
                BottomNavItem("home", "Beranda", { SampleNavHomeIcon() }),
                BottomNavItem("income", "Pemasukan", { SampleNavHomeIcon() }, count = 2),
                BottomNavItem("history", "Riwayat", { SampleNavHomeIcon() }),
                BottomNavItem("wallet", "Dompet", { SampleNavHomeIcon() }),
            ),
            activeId = "more",
            onSelect = {},
            onOpenMore = {},
            moreCount = 4,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NavItemLightPreview() {
    RuviiaTheme(darkTheme = false) {
        Column(modifier = Modifier.padding(Tokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs)) {
            NavItem(label = "Bensin", icon = { SampleNavHomeIcon() }, active = true, onClick = {})
            NavItem(label = "Atur", icon = { SampleNavHomeIcon() }, active = false, count = 3, onClick = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NavItemDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        Box(modifier = Modifier.background(currentColors().canvas).padding(Tokens.Spacing.sm)) {
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs)) {
                NavItem(label = "Bensin", icon = { SampleNavHomeIcon() }, active = true, onClick = {})
                NavItem(label = "Atur", icon = { SampleNavHomeIcon() }, active = false, unpublished = true, onClick = {})
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IslandGroupedListLightPreview() {
    RuviiaTheme(darkTheme = false) {
        Box(modifier = Modifier.background(currentColors().canvas).padding(Tokens.Spacing.sm)) {
            Island(edgeToEdge = false) {
                Column(modifier = Modifier.padding(Tokens.Spacing.lg), verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md)) {
                    PageHeader(title = "Pengaturan", summary = "6 kategori")
                    GroupedList {
                        GroupedListItem {
                            ListRow(title = "Bensin", subtitle = "bensin, bbm, pertalite", meta = "Harian", onClick = {})
                        }
                        GroupedListItem {
                            ListRow(title = "Makan", subtitle = "makan, bakso, nasi", selected = true, onClick = {})
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IslandGroupedListDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        Box(modifier = Modifier.background(currentColors().canvas).padding(Tokens.Spacing.sm)) {
            Island(edgeToEdge = false) {
                Column(modifier = Modifier.padding(Tokens.Spacing.lg), verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md)) {
                    PageHeader(title = "Pengaturan", summary = "6 kategori")
                    GroupedList {
                        GroupedListItem {
                            ListRow(title = "Bensin", subtitle = "bensin, bbm, pertalite", meta = "Harian", onClick = {})
                        }
                        GroupedListItem {
                            ListRow(title = "Makan", subtitle = "makan, bakso, nasi", selected = true, onClick = {})
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SpinnerToastLightPreview() {
    RuviiaTheme(darkTheme = false) {
        Column(modifier = Modifier.padding(Tokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md)) {
            Spinner(size = ButtonSize.Large)
            ToastBanner(
                toast = ToastMessage(1L, "Tersimpan", "bakso 15rb dicatat.", ToastTone.Success, actionLabel = "Urungkan", onAction = {}),
                onDismiss = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SpinnerToastDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        Box(modifier = Modifier.background(currentColors().background).padding(Tokens.Spacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md)) {
                Spinner(size = ButtonSize.Large)
                ToastBanner(
                    toast = ToastMessage(2L, "Gagal menyimpan", "Periksa nominal.", ToastTone.Danger),
                    onDismiss = {},
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SheetLightPreview() {
    RuviiaTheme(darkTheme = false) {
        Sheet(open = true, onOpenChange = {}, title = "Menu lainnya", ground = SheetGround.Canvas) {
            Column(modifier = Modifier.padding(Tokens.Spacing.md)) {
                NavItem(label = "Bensin", icon = { SampleNavHomeIcon() }, active = true, onClick = {})
                NavItem(label = "Atur", icon = { SampleNavHomeIcon() }, active = false, onClick = {})
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SheetDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        Sheet(open = true, onOpenChange = {}, title = "Menu lainnya", ground = SheetGround.Raised) {
            Column(modifier = Modifier.padding(Tokens.Spacing.md)) {
                NavItem(label = "Bensin", icon = { SampleNavHomeIcon() }, active = false, onClick = {})
                NavItem(label = "Atur", icon = { SampleNavHomeIcon() }, active = true, onClick = {})
            }
        }
    }
}
