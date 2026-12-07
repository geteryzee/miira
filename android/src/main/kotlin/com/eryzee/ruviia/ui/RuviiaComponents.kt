package com.eryzee.ruviia.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import android.provider.Settings
import com.eryzee.ruviia.R
import com.eryzee.ruviia.theme.ShadowLayer
import com.eryzee.ruviia.theme.Tokens
import com.eryzee.ruviia.theme.currentColors
import com.eryzee.ruviia.theme.currentShadows
import kotlin.math.min
import kotlin.math.sqrt
import kotlinx.coroutines.launch

enum class ButtonVariant {
    Primary,
    Secondary,
    Ghost,
    Danger,
}

enum class ButtonSize {
    Small,
    Medium,
    Large,
}

enum class ButtonShape {
    Default,
    Pill,
}

private data class ShadowSpec(
    val drop: List<ShadowLayer>,
    val inset: List<ShadowLayer>,
)

private fun shadowOf(layers: List<ShadowLayer>): ShadowSpec =
    ShadowSpec(
        drop = layers.filter { !it.inset },
        inset = layers.filter { it.inset },
    )

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: ButtonVariant = ButtonVariant.Secondary,
    size: ButtonSize = ButtonSize.Medium,
    shape: ButtonShape = ButtonShape.Default,
    iconStart: (@Composable () -> Unit)? = null,
    iconEnd: (@Composable () -> Unit)? = null,
    fullWidth: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val c = currentColors()
    val s = currentShadows()

    val buttonShape = when (shape) {
        ButtonShape.Default -> RoundedCornerShape(Tokens.Radius.md)
        ButtonShape.Pill -> RoundedCornerShape(Tokens.Radius.pill)
    }

    val controlHeight = when (size) {
        ButtonSize.Small -> Tokens.Interaction.controlSm
        ButtonSize.Medium -> Tokens.Interaction.controlMd
        ButtonSize.Large -> Tokens.Interaction.controlLg
    }
    val paddingHorizontal = when (size) {
        ButtonSize.Small -> Tokens.Spacing.sm
        ButtonSize.Medium -> Tokens.Spacing.md
        ButtonSize.Large -> Tokens.Spacing.lg
    }

    val reduceMotion = rememberReduceMotion()
    val colorEasing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )
    val pressEasing = CubicBezierEasing(
        Tokens.Motion.press.x1, Tokens.Motion.press.y1,
        Tokens.Motion.press.x2, Tokens.Motion.press.y2,
    )
    val durationMillis = if (reduceMotion) 0 else Tokens.Motion.fastMillis
    val colorAnimationSpec = tween<Float>(durationMillis = durationMillis, easing = colorEasing)
    val pressAnimationSpec = tween<Float>(durationMillis = durationMillis, easing = pressEasing)
    val density = LocalDensity.current
    val pressPx = with(density) { 1.dp.toPx() }

    fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t,
    )

    fun lerpShadow(from: ShadowSpec, to: ShadowSpec, t: Float): ShadowSpec {
        if (t <= 0f) return from
        if (t >= 1f) return to
        fun layers(a: List<ShadowLayer>, b: List<ShadowLayer>): List<ShadowLayer> {
            val count = maxOf(a.size, b.size)
            return List(count) { i ->
                val x = a.getOrNull(i)
                val y = b.getOrNull(i)
                when {
                    x == null -> y!!.copy(color = y.color.copy(alpha = y.color.alpha * t))
                    y == null -> x.copy(color = x.color.copy(alpha = x.color.alpha * (1f - t)))
                    else -> x.copy(
                        offsetX = ((x.offsetX.value + (y.offsetX.value - x.offsetX.value) * t)).dp,
                        offsetY = ((x.offsetY.value + (y.offsetY.value - x.offsetY.value) * t)).dp,
                        blur = ((x.blur.value + (y.blur.value - x.blur.value) * t)).dp,
                        spread = ((x.spread.value + (y.spread.value - x.spread.value) * t)).dp,
                        color = lerpColor(x.color, y.color, t),
                    )
                }
            }
        }
        return ShadowSpec(layers(from.drop, to.drop), layers(from.inset, to.inset))
    }

    val restBackground = when {
        !enabled -> c.field
        ButtonVariant.Danger == variant -> c.danger
        ButtonVariant.Primary == variant -> c.accent
        ButtonVariant.Secondary == variant -> c.controlFace
        else -> Color.Transparent
    }
    val activeBackground = when {
        !enabled -> c.field
        ButtonVariant.Primary == variant && pressed -> c.accentPressed
        ButtonVariant.Primary == variant && hovered -> c.accentHover
        ButtonVariant.Primary == variant -> c.accent
        ButtonVariant.Secondary == variant && pressed -> c.controlPressed
        ButtonVariant.Secondary == variant && hovered -> c.controlHover
        ButtonVariant.Secondary == variant -> c.controlFace
        ButtonVariant.Ghost == variant && pressed -> c.controlPressed
        ButtonVariant.Ghost == variant && hovered -> c.controlHover
        else -> Color.Transparent
    }
    val stateProgress by animateFloatAsState(
        targetValue = if (enabled && (pressed || hovered)) 1f else 0f,
        animationSpec = colorAnimationSpec,
        label = "buttonStateProgress",
    )
    val background = lerpColor(restBackground, activeBackground, stateProgress)
    val foreground = when {
        !enabled -> c.inkDisabled
        ButtonVariant.Danger == variant -> c.onDanger
        ButtonVariant.Primary == variant -> c.onPrimary
        ButtonVariant.Ghost == variant -> c.inkSecondary
        else -> c.inkPrimary
    }
    val borderColor = when {
        !enabled -> Color.Transparent
        ButtonVariant.Secondary == variant -> c.lineSubtle
        else -> Color.Transparent
    }

    // Shadow: tiap lapis ikut bertransisi (warna, offset, blur, spread) dari
    // state istirahat ke state aktif, sama seperti transisi box-shadow CSS.
    val restShadow = when {
        !enabled -> shadowOf(emptyList())
        ButtonVariant.Primary == variant -> shadowOf(s.accent)
        ButtonVariant.Secondary == variant || ButtonVariant.Danger == variant -> shadowOf(s.control)
        else -> shadowOf(emptyList())
    }
    val activeShadow = when {
        !enabled -> shadowOf(emptyList())
        ButtonVariant.Primary == variant -> shadowOf(s.accentPressed)
        ButtonVariant.Secondary == variant && pressed -> shadowOf(s.controlPressed)
        ButtonVariant.Secondary == variant && hovered -> shadowOf(s.controlHover)
        else -> restShadow
    }
    val shadowProgress by animateFloatAsState(
        targetValue = if (enabled && (pressed || hovered)) 1f else 0f,
        animationSpec = colorAnimationSpec,
        label = "buttonShadowProgress",
    )
    val animatedShadow = lerpShadow(restShadow, activeShadow, shadowProgress)

    val pressProgress by animateFloatAsState(
        targetValue = if (enabled && pressed) 1f else 0f,
        animationSpec = pressAnimationSpec,
        label = "buttonPressProgress",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
            .graphicsLayer { translationY = pressProgress * pressPx }
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { if (!enabled) disabled() },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = controlHeight)
                .dropShadow(animatedShadow.drop, buttonShape)
                .insetShadow(animatedShadow.inset, buttonShape)
                .clip(buttonShape)
                .background(background)
                .then(
                    if (focused && enabled)
                        Modifier.border(
                            Tokens.Interaction.focusWidth,
                            c.focusRing,
                            buttonShape,
                        )
                    else if (borderColor != Color.Transparent && enabled)
                        Modifier.border(
                            Tokens.Interaction.strokeHairline,
                            borderColor,
                            buttonShape,
                        )
                    else Modifier
                )
                .padding(horizontal = paddingHorizontal)
                .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier),
            horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.iconGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) rowButton@{
            CompositionLocalProvider(LocalContentColor provides foreground) {
                if (iconStart != null) {
                    Box(
                        modifier = Modifier.size(Tokens.Interaction.iconMd),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides foreground) {
                            iconStart()
                        }
                    }
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    content(this@rowButton)
                }
                if (iconEnd != null) {
                    Box(
                        modifier = Modifier.size(Tokens.Interaction.iconMd),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides foreground) {
                            iconEnd()
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------ Input

@Composable
fun Input(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Medium,
    shape: ButtonShape = ButtonShape.Default,
    numeric: Boolean = false,
    invalid: Boolean = false,
    enabled: Boolean = true,
    iconStart: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val c = currentColors()
    val s = currentShadows()

    val inputShape = when (shape) {
        ButtonShape.Default -> RoundedCornerShape(Tokens.Radius.md)
        ButtonShape.Pill -> RoundedCornerShape(Tokens.Radius.pill)
    }
    val inputHeight = when (size) {
        ButtonSize.Small -> Tokens.Interaction.controlSm
        ButtonSize.Medium -> Tokens.Interaction.controlMd
        ButtonSize.Large -> Tokens.Interaction.controlLg
    }

    val borderColor = when {
        invalid -> c.danger
        focused -> c.focusRing
        hovered -> c.lineStrong
        else -> c.lineSubtle
    }
    val shadowSpec = when {
        !enabled -> shadowOf(emptyList())
        invalid -> shadowOf(s.control)
        focused || hovered -> shadowOf(s.control)
        else -> shadowOf(s.well)
    }

    val textColor = if (enabled) c.inkPrimary else c.inkDisabled
    val textEntry = if (numeric) Tokens.Typography.numberBody else Tokens.Typography.body

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid),
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = inputHeight)
                .dropShadow(shadowSpec.drop, inputShape)
                .insetShadow(shadowSpec.inset, inputShape)
                .clip(inputShape)
                .background(c.field)
                .border(
                    if (focused || invalid) Tokens.Interaction.focusWidth else Tokens.Interaction.strokeHairline,
                    borderColor,
                    inputShape,
                )
                .padding(horizontal = Tokens.Spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
            ) {
                iconStart?.let {
                    Box(
                        modifier = Modifier.size(Tokens.Interaction.iconSm),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides c.inkTertiary) {
                            it()
                        }
                    }
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                    singleLine = singleLine,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    visualTransformation = visualTransformation,
                    interactionSource = interaction,
                    textStyle = textEntry.merge(TextStyle(color = textColor)),
                    cursorBrush = SolidColor(c.accent),
                ) { innerTextField ->
                    innerTextField()
                }
                trailing?.let {
                    Box(
                        modifier = Modifier.size(Tokens.Interaction.iconSm),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides c.inkTertiary) {
                            it()
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------ TextField

@Composable
fun TextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    size: ButtonSize = ButtonSize.Medium,
    shape: ButtonShape = ButtonShape.Default,
    numeric: Boolean = false,
    invalid: Boolean = false,
    enabled: Boolean = true,
    iconStart: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    placeholder: (@Composable () -> Unit)? = null,
) {
    val c = currentColors()
    val isError = error != null || invalid

    Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Tokens.Spacing.iconGap),
    ) {
        Text(
            text = label,
            style = Tokens.Typography.label.merge(
                TextStyle(color = if (!enabled) c.inkDisabled else if (isError) c.danger else c.inkSecondary),
            ),
        )
        Input(
            value = value,
            onValueChange = onValueChange,
            size = size,
            shape = shape,
            numeric = numeric,
            invalid = isError,
            enabled = enabled,
            iconStart = iconStart,
            trailing = trailing,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            singleLine = singleLine,
        )
        val message = error ?: hint
        if (message != null) {
            Text(
                text = message,
                style = Tokens.Typography.caption.merge(
                    TextStyle(color = if (isError) c.danger else c.inkTertiary),
                ),
            )
        }
    }
}

// ------------------------------------------------------------ SegmentedControl

data class SegmentOption<T>(
    val value: T,
    val label: String,
    val enabled: Boolean = true,
    val icon: (@Composable () -> Unit)? = null,
    val count: Int? = null,
)

@Composable
fun <T> SegmentedControl(
    label: String,
    options: List<SegmentOption<T>>,
    value: T?,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Medium,
    iconOnly: Boolean = false,
    fullWidth: Boolean = false,
    orientation: Orientation = Orientation.Horizontal,
) {
    val c = currentColors()
    val s = currentShadows()

    val controlHeight = when (size) {
        ButtonSize.Small -> Tokens.Interaction.controlSm
        ButtonSize.Medium -> Tokens.Interaction.controlMd
        ButtonSize.Large -> Tokens.Interaction.controlLg
    }
    val itemPadding = when (size) {
        ButtonSize.Small -> Tokens.Spacing.xs
        ButtonSize.Medium -> Tokens.Spacing.md
        ButtonSize.Large -> Tokens.Spacing.lg
    }

    val trayShape = RoundedCornerShape(Tokens.Radius.pill)
    val itemShape = RoundedCornerShape(Tokens.Radius.pill)

    val trayPadding = Tokens.Spacing.half
    val itemGap = Tokens.Spacing.half
    val trayHeight = controlHeight + trayPadding * 2
    val itemVisualHeight = (trayHeight - trayPadding * 2).coerceAtLeast(Tokens.Spacing.half)
    val touchHeight = Tokens.Interaction.touchTargetAndroid
    val density = LocalDensity.current
    val gapPx = with(density) { itemGap.toPx() }
    val touchPaddingY = with(density) {
        (touchHeight.toPx() - itemVisualHeight.toPx()) / 2f
    }

    // Full-width controls with few options keep the reference's equal segments.
    // Many options (the nine quick-entry categories) use their text width and
    // the tray scrolls, so no label is squeezed into one letter per line.
    // Short non-full-width controls also keep their text width; measuring them
    // inside a horizontal scroll container collapses the items to zero width.
    val useEqualSegments = fullWidth && options.size <= 4
    val useScroll = fullWidth && options.size > 4

    val selectedIndex = options.indexOfFirst { it.value == value }
    val itemWidths = remember { mutableStateMapOf<Int, Int>() }
    val scrollState = rememberScrollState()
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var previewIndex by remember { mutableIntStateOf(-1) }
    var dragStartCumulative by remember { mutableFloatStateOf(0f) }
    var dragStartX by remember { mutableFloatStateOf(0f) }
    var dragTotalX by remember { mutableFloatStateOf(0f) }
    val reduceMotion = rememberReduceMotion()
    val indicatorEasing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )
    val indicatorAnimation = if (reduceMotion) {
        tween<Float>(durationMillis = 0)
    } else {
        tween(durationMillis = Tokens.Motion.baseMillis, easing = indicatorEasing)
    }

    fun leftOf(index: Int): Float {
        var x = 0f
        for (i in 0 until index) {
            x += (itemWidths[i] ?: 0) + gapPx
        }
        return x
    }

    fun itemAt(contentX: Float): Int? {
        if (options.isEmpty()) return null
        val enabled = options.indices.filter { options[it].enabled }
        if (enabled.isEmpty()) return null
        val first = enabled.first()
        val last = enabled.last()
        if (contentX < leftOf(first)) return first
        if (contentX > leftOf(last) + (itemWidths[last] ?: 0)) return last
        for (i in enabled) {
            val left = leftOf(i)
            val w = itemWidths[i] ?: continue
            val margin = if (i == previewIndex) 0f else min(8f, w / 3f)
            if (contentX >= left + margin && contentX <= left + w - margin) return i
        }
        return null
    }

    fun scrollToItem(index: Int, animated: Boolean) {
        if (!useScroll || index !in options.indices) return
        val left = leftOf(index)
        val w = itemWidths[index] ?: return
        val last = options.lastIndex
        val total = if (last >= 0) leftOf(last) + (itemWidths[last] ?: 0) else 0f
        val viewport = if (viewportWidthPx > 0) {
            (viewportWidthPx - with(density) { (trayPadding * 2).toPx() }).coerceAtLeast(1f)
        } else {
            (total - scrollState.maxValue).coerceAtLeast(1f)
        }
        val target = (left + w / 2f - viewport / 2f)
            .coerceIn(0f, scrollState.maxValue.toFloat())
        val spec = if (animated && !reduceMotion) {
            tween<Float>(durationMillis = 150)
        } else {
            tween<Float>(durationMillis = 0)
        }
        scope.launch { scrollState.animateScrollTo(target.toInt(), spec) }
    }

    LaunchedEffect(selectedIndex, dragging, viewportWidthPx, itemWidths.size) {
        if (!useScroll || dragging || selectedIndex < 0) return@LaunchedEffect
        if (viewportWidthPx <= 0 || itemWidths.size < options.size) return@LaunchedEffect
        scrollToItem(selectedIndex, animated = true)
    }

    val targetIndex = if (dragging) previewIndex else selectedIndex
    val targetLeft = if (targetIndex >= 0) leftOf(targetIndex) else 0f
    val targetWidth = if (targetIndex >= 0) itemWidths[targetIndex] ?: 0 else 0
    val indicatorLeft by animateFloatAsState(
        targetValue = targetLeft,
        animationSpec = if (dragging) tween<Float>(durationMillis = 0) else indicatorAnimation,
        label = "segmentedIndicatorX",
    )
    val indicatorWidth by animateFloatAsState(
        targetValue = targetWidth.toFloat(),
        animationSpec = if (dragging) tween<Float>(durationMillis = 0) else indicatorAnimation,
        label = "segmentedIndicatorW",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = touchHeight)
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
            .onGloballyPositioned { viewportWidthPx = it.size.width }
            .semantics {
                if (label.isNotBlank()) contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        val wellSpec = shadowOf(s.well)
        val controlSpec = shadowOf(s.control)
        if (orientation == Orientation.Horizontal) {
            Box(
                modifier = Modifier
                    .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
                    .height(trayHeight)
                    .dropShadow(wellSpec.drop, trayShape)
                    .insetShadow(wellSpec.inset, trayShape)
                    .clip(trayShape)
                    .background(c.sunken),
            )
            Box(
                modifier = Modifier
                    .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
                    .height(touchHeight)
                    .then(if (useScroll) Modifier.horizontalScroll(scrollState) else Modifier)
                    .padding(horizontal = trayPadding),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(
                            if (useEqualSegments) Modifier.fillMaxWidth()
                            else Modifier.wrapContentWidth()
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = indicatorLeft
                                translationY = touchPaddingY
                            }
                            .size(
                                width = with(density) { indicatorWidth.toDp() },
                                height = itemVisualHeight,
                            )
                            .clip(trayShape)
                            .then(
                                if (selectedIndex >= 0) Modifier.dropShadow(controlSpec.drop, trayShape)
                                else Modifier
                            )
                            .then(
                                if (selectedIndex >= 0) Modifier.insetShadow(controlSpec.inset, trayShape)
                                else Modifier
                            )
                            .background(
                                if (selectedIndex >= 0) c.raised else Color.Transparent
                            ),
                    )
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .then(
                                        if (useEqualSegments) Modifier.fillMaxWidth()
                                        else Modifier
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(itemGap),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                options.forEachIndexed { index, option ->
                                    val selected = option.value == value
                                    val itemInteraction = remember(option.value) { MutableInteractionSource() }
                                    val itemPressed by itemInteraction.collectIsPressedAsState()
                                    val itemHovered by itemInteraction.collectIsHoveredAsState()
                                    val labelColor = when {
                                        !option.enabled -> c.inkDisabled
                                        selected -> c.inkPrimary
                                        itemPressed || itemHovered -> c.inkPrimary
                                        else -> c.inkSecondary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .then(if (useEqualSegments) Modifier.weight(1f) else Modifier)
                                            .height(touchHeight)
                                            .onGloballyPositioned { itemWidths[index] = it.size.width }
                                            .hoverable(itemInteraction)
                                            .pointerInput(option.value) {
                                                detectHorizontalDragGestures(
                                                    onDragStart = { start ->
                                                        dragStartCumulative = leftOf(index)
                                                        dragStartX = start.x
                                                        dragTotalX = 0f
                                                        previewIndex = index
                                                        dragging = true
                                                    },
                                                    onHorizontalDrag = { _, dragAmount ->
                                                        dragTotalX += dragAmount
                                                        val contentX =
                                                            dragStartCumulative + dragStartX + dragTotalX
                                                        val target = itemAt(contentX) ?: previewIndex
                                                        if (target != previewIndex) previewIndex = target
                                                        if (previewIndex >= 0) {
                                                            scrollToItem(previewIndex, animated = false)
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val contentX =
                                                            dragStartCumulative + dragStartX + dragTotalX
                                                        val target = itemAt(contentX) ?: previewIndex
                                                        if (target >= 0 && target < options.size) {
                                                            onValueChange(options[target].value)
                                                        }
                                                        previewIndex = -1
                                                        dragging = false
                                                    },
                                                    onDragCancel = {
                                                        previewIndex = -1
                                                        dragging = false
                                                    },
                                                )
                                            }
                                            .selectable(
                                                selected = selected,
                                                enabled = option.enabled,
                                                role = Role.RadioButton,
                                                interactionSource = itemInteraction,
                                                indication = null,
                                                onClick = {
                                                    if (option.enabled) onValueChange(option.value)
                                                },
                                            )
                                            .semantics {
                                                contentDescription = option.label
                                                this.selected = selected
                                                if (!option.enabled) disabled()
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .then(if (useEqualSegments) Modifier.fillMaxWidth() else Modifier)
                                                .padding(horizontal = itemPadding)
                                                .height(itemVisualHeight),
                                            horizontalArrangement = Arrangement.spacedBy(
                                                Tokens.Spacing.iconGap,
                                                Alignment.CenterHorizontally,
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            option.icon?.let {
                                                Box(
                                                    modifier = Modifier.size(Tokens.Interaction.iconSm),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    CompositionLocalProvider(
                                                        LocalContentColor provides labelColor,
                                                    ) {
                                                        it()
                                                    }
                                                }
                                            }
                                            if (!iconOnly) {
                                                Text(
                                                    text = option.label,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = Tokens.Typography.label.merge(
                                                        TextStyle(color = labelColor),
                                                    ),
                                                )
                                            }
                                            option.count?.let { count ->
                                                Text(
                                                    text = count.toString(),
                                                    style = Tokens.Typography.caption.merge(
                                                        TextStyle(
                                                            color = if (selected) c.inkSecondary else c.inkTertiary,
                                                        ),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }
                                                        }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(min = controlHeight)
                    .dropShadow(wellSpec.drop, trayShape)
                    .insetShadow(wellSpec.inset, trayShape)
                    .clip(trayShape)
                    .background(c.sunken)
                    .padding(Tokens.Spacing.xs),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Tokens.Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                options.forEachIndexed { index, option ->
                    val selected = option.value == value
                    Box(
                        modifier = Modifier
                            .size(controlHeight - 4.dp)
                            .then(if (selected) Modifier.dropShadow(controlSpec.drop, itemShape) else Modifier)
                            .then(if (selected) Modifier.insetShadow(controlSpec.inset, itemShape) else Modifier)
                            .clip(itemShape)
                            .background(if (selected) c.raised else Color.Transparent)
                            .selectable(
                                selected = selected,
                                enabled = option.enabled,
                                role = Role.RadioButton,
                                onClick = { if (option.enabled) onValueChange(option.value) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        option.icon?.let {
                            Box(
                                modifier = Modifier.size(Tokens.Interaction.iconSm),
                                contentAlignment = Alignment.Center,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides if (selected) c.inkPrimary else c.inkSecondary) {
                                    it()
                                }
                            }
                        }
                        if (!iconOnly) {
                            Text(
                                text = option.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = Tokens.Typography.label.merge(
                                    TextStyle(color = if (selected) c.inkPrimary else c.inkSecondary),
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val resolver = context.contentResolver
        val animator = Settings.Global.getFloat(
            resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        )
        val transition = Settings.Global.getFloat(
            resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f,
        )
        animator == 0f || transition == 0f
    }
}

// ------------------------------------------------------------ Select

data class SelectOption<T>(
    val value: T,
    val label: String,
    val description: String? = null,
    val icon: (@Composable () -> Unit)? = null,
    val disabled: Boolean = false,
)

@Composable
fun <T> Select(
    label: String,
    selectedValue: T?,
    options: List<SelectOption<T>>,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.account_select_placeholder),
    hint: String? = null,
    error: String? = null,
    disabled: Boolean = false,
    numeric: Boolean = false,
    labelHidden: Boolean = false,
) {
    val c = currentColors()
    val s = currentShadows()
    val isError = error != null
    var expanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val selectedLabel = options.firstOrNull { it.value == selectedValue }?.label ?: placeholder
    val accessibilityLabel = "$label, $selectedLabel"
    val shape = RoundedCornerShape(Tokens.Radius.md)

    Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Tokens.Spacing.iconGap),
    ) {
        if (!labelHidden) {
            Text(
                text = label,
                style = Tokens.Typography.label.merge(
                    TextStyle(color = if (disabled) c.inkDisabled else if (isError) c.danger else c.inkSecondary),
                ),
            )
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .onGloballyPositioned { anchorWidthPx = it.size.width },
        ) {
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Tokens.Interaction.controlMd)
                    .dropShadow(shadowOf(s.well).drop, shape)
                    .insetShadow(shadowOf(s.well).inset, shape)
                    .clip(shape)
                    .background(c.field)
                    .border(
                        if (focused || isError) Tokens.Interaction.focusWidth else Tokens.Interaction.strokeHairline,
                        if (isError) c.danger else if (focused) c.focusRing else c.lineSubtle,
                        shape,
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = !disabled && options.isNotEmpty(),
                        role = Role.Button,
                        onClick = { expanded = !expanded },
                    )
                    .semantics {
                        contentDescription = accessibilityLabel
                        if (disabled) disabled()
                    }
                    .padding(horizontal = Tokens.Spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedLabel,
                    modifier = Modifier.weight(1f),
                    color = if (disabled) c.inkDisabled else c.inkPrimary,
                    style = Tokens.Typography.body.merge(
                        TextStyle(color = if (disabled) c.inkDisabled else c.inkPrimary),
                    ),
                )
                Chevron(expanded = expanded, color = if (disabled) c.inkDisabled else c.inkTertiary)
            }

            if (expanded && options.isNotEmpty() && anchorWidthPx > 0) {
                val width = with(density) { anchorWidthPx.toDp() }
                Popup(
                    popupPositionProvider = BelowOrAboveAnchor(anchorWidthPx),
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true),
                ) {
                    Column(
                        modifier = Modifier
                            .width(width)
                            .heightIn(max = Tokens.Interaction.menuMaxHeight)
                            .dropShadow(shadowOf(s.overlay).drop, RoundedCornerShape(Tokens.Radius.lg))
                            .insetShadow(shadowOf(s.overlay).inset, RoundedCornerShape(Tokens.Radius.lg))
                            .clip(RoundedCornerShape(Tokens.Radius.lg))
                            .background(c.raised)
                            .padding(Tokens.Spacing.xs)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        options.forEachIndexed { index, option ->
                            val selected = option.value == selectedValue
                            val itemInteraction = remember(option.value) { MutableInteractionSource() }
                            val itemPressed by itemInteraction.collectIsPressedAsState()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = Tokens.Interaction.menuItemMinHeight)
                                    .then(if (selected) Modifier.background(c.accentSoft) else Modifier)
                                    .then(if (itemPressed && !option.disabled) Modifier.background(c.controlHover) else Modifier)
                                    .clickable(
                                        enabled = !option.disabled,
                                        role = Role.RadioButton,
                                        onClick = { if (!option.disabled) { onSelected(option.value); expanded = false } },
                                    )
                                    .semantics {
                                        this.selected = selected
                                        if (option.disabled) disabled()
                                    }
                                    .padding(vertical = Tokens.Spacing.xs, horizontal = Tokens.Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                option.icon?.let {
                                    Box(
                                        modifier = Modifier.size(Tokens.Interaction.iconSm),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CompositionLocalProvider(LocalContentColor provides c.inkSecondary) {
                                            it()
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = option.label,
                                        style = Tokens.Typography.label.merge(
                                            TextStyle(color = if (option.disabled) c.inkDisabled else c.inkPrimary),
                                        ),
                                    )
                                    option.description?.let { desc ->
                                        Text(
                                            text = desc,
                                            style = Tokens.Typography.caption.merge(
                                                TextStyle(color = c.inkTertiary),
                                            ),
                                        )
                                    }
                                }
                                if (selected) {
                                    CheckIcon(color = c.accentText)
                                }
                            }
                        }
                    }
                }
            }
        }
        val message = error ?: hint
        if (message != null) {
            Text(
                text = message,
                style = Tokens.Typography.caption.merge(
                    TextStyle(color = if (isError) c.danger else c.inkTertiary),
                ),
            )
        }
    }
}

// ------------------------------------------------------------ Checkbox

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    indeterminate: Boolean = false,
    enabled: Boolean = true,
) {
    TriStateCheckbox(
        state = if (checked) CheckboxState.On else CheckboxState.Off,
        indeterminate = indeterminate,
        onClick = { onCheckedChange(!checked) },
        modifier = modifier,
        enabled = enabled,
    )
}

enum class CheckboxState { On, Off, Indeterminate }

@Composable
fun TriStateCheckbox(
    state: CheckboxState,
    indeterminate: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = currentColors()
    val s = currentShadows()
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val checked = state != CheckboxState.Off || indeterminate
    val isIndeterminate = state == CheckboxState.Indeterminate

    val boxSize = Tokens.Interaction.checkboxSize
    val stroke = Tokens.Interaction.strokeStrong

    val reduceMotion = rememberReduceMotion()
    val colorEasing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )
    val markMillis = if (reduceMotion) 0 else if (checked) Tokens.Motion.baseMillis else Tokens.Motion.fastMillis
    val markProgress = animateFloatAsState(
        targetValue = if (checked && enabled) 1f else 0f,
        animationSpec = tween(markMillis, easing = colorEasing),
        label = "checkboxMarkProgress",
    ).value

    val boxColor = when {
        !enabled -> Color.Transparent
        checked -> c.accent
        else -> Color.Transparent
    }
    val borderColor = when {
        !enabled -> c.inkDisabled
        focused -> c.inkTertiary
        checked -> c.accent
        else -> c.lineStrong
    }
    val shadowSpec = when {
        !enabled -> shadowOf(emptyList())
        checked || isIndeterminate -> shadowOf(s.accentPressed)
        else -> shadowOf(s.well)
    }

    Box(
        modifier = modifier
            .size(boxSize)
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
            .then(if (focused) Modifier.border(Tokens.Interaction.focusWidth, c.focusRing, RoundedCornerShape(Tokens.Radius.sm)) else Modifier)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = interaction,
                indication = null,
                onValueChange = { onClick() },
            )
            .semantics { if (!enabled) disabled() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(boxSize)
                .dropShadow(shadowSpec.drop, RoundedCornerShape(Tokens.Radius.sm))
                .insetShadow(shadowSpec.inset, RoundedCornerShape(Tokens.Radius.sm))
                .background(boxColor)
                .border(stroke, borderColor, RoundedCornerShape(Tokens.Radius.sm)),
        ) {
            if (checked && enabled && markProgress > 0f) {
                val points = if (isIndeterminate) {
                    listOf(
                        Offset(size.width * 0.28f, size.height * 0.50f),
                        Offset(size.width * 0.72f, size.height * 0.50f),
                    )
                } else {
                    listOf(
                        Offset(size.width * 0.22f, size.height * 0.52f),
                        Offset(size.width * 0.43f, size.height * 0.72f),
                        Offset(size.width * 0.78f, size.height * 0.30f),
                    )
                }
                var total = 0f
                for (i in 0 until points.lastIndex) {
                    val a = points[i]
                    val b = points[i + 1]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    total += sqrt(dx * dx + dy * dy)
                }
                val drawn = total * markProgress
                val partial = Path().apply { moveTo(points[0].x, points[0].y) }
                var walked = 0f
                var i = 0
                while (i < points.lastIndex && walked < drawn) {
                    val a = points[i]
                    val b = points[i + 1]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val segment = sqrt(dx * dx + dy * dy)
                    val remain = drawn - walked
                    val t = if (remain >= segment) 1f else (remain / segment).coerceIn(0f, 1f)
                    partial.lineTo(a.x + dx * t, a.y + dy * t)
                    walked += segment
                    i++
                }
                drawPath(
                    path = partial,
                    color = c.onPrimary,
                    style = Stroke(
                        width = stroke.toPx() * 2f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

// ------------------------------------------------------------ Switch

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = currentColors()
    val s = currentShadows()
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    val trackWidth = Tokens.Interaction.switchWidth
    val trackHeight = Tokens.Interaction.switchTrackHeight
    val thumbHeight = Tokens.Interaction.switchThumbHeight
    val inset = Tokens.Interaction.switchInset
    val travel = Tokens.Interaction.switchTravel

    val reduceMotion = rememberReduceMotion()
    val colorEasing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )
    val trackMillis = if (reduceMotion) 0 else Tokens.Motion.baseMillis
    // The leading edge travels with the base duration; the trailing edge follows
    // base + stretch, so the thumb elongates while moving and settles back
    // (CSS: left/right transition, base / base+stretch, no bounce).
    val leadMillis = if (reduceMotion) 0 else Tokens.Motion.baseMillis
    val trailMillis = if (reduceMotion) 0 else Tokens.Motion.baseMillis + Tokens.Motion.stretchMillis
    val lead by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(leadMillis, easing = colorEasing),
        label = "switchThumbLead",
    )
    val trail by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(trailMillis, easing = colorEasing),
        label = "switchThumbTrail",
    )
    val contentWidth = trackWidth - Tokens.Interaction.strokeHairline * 2
    val thumbLeft = if (checked) {
        inset + travel * trail
    } else {
        inset + travel * lead
    }
    val thumbRight = if (checked) {
        inset + travel * (1f - lead)
    } else {
        inset + travel * (1f - trail)
    }
    val thumbSize = contentWidth - thumbLeft - thumbRight

    val trackColor = animateColorAsState(
        targetValue = when {
            !enabled -> c.surfaceVariant
            checked -> c.accent
            else -> c.sunken
        },
        animationSpec = tween(trackMillis, easing = colorEasing),
        label = "switchTrackColor",
    ).value
    val trackBorderColor = animateColorAsState(
        targetValue = when {
            !enabled -> c.lineSubtle
            checked -> c.accent
            else -> c.lineStrong
        },
        animationSpec = tween(trackMillis, easing = colorEasing),
        label = "switchTrackBorderColor",
    ).value

    Box(
        modifier = modifier
            .size(width = trackWidth, height = Tokens.Interaction.touchTargetAndroid)
            .then(if (focused) Modifier.border(Tokens.Interaction.focusWidth, c.focusRing, RoundedCornerShape(Tokens.Radius.pill)) else Modifier)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interaction,
                indication = null,
                onValueChange = onCheckedChange,
            )
            .semantics { if (!enabled) disabled() },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackShape = RoundedCornerShape(Tokens.Radius.pill)
        val trackShadow = when {
            !enabled -> shadowOf(emptyList())
            checked -> shadowOf(s.accentPressed)
            else -> shadowOf(s.well)
        }

        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .dropShadow(trackShadow.drop, trackShape)
                .insetShadow(trackShadow.inset, trackShape)
                .clip(trackShape)
                .background(trackColor)
                .border(Tokens.Interaction.strokeHairline, trackBorderColor, trackShape),
        ) {
            Box(
                modifier = Modifier
                    .padding(start = thumbLeft, top = inset, bottom = inset)
                    .width(thumbSize)
                    .height(thumbHeight)
                    .dropShadow(shadowOf(s.thumb).drop, RoundedCornerShape(Tokens.Radius.pill))
                    .insetShadow(shadowOf(s.thumb).inset, RoundedCornerShape(Tokens.Radius.pill))
                    .clip(RoundedCornerShape(Tokens.Radius.pill))
                    .background(if (enabled) c.thumb else c.surface),
            )
        }
    }
}

// ------------------------------------------------------------ Menu positioner

private class BelowOrAboveAnchor(
    private val anchorWidth: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val width = maxOf(anchorWidth, popupContentSize.width)
        val left = when (layoutDirection) {
            LayoutDirection.Ltr -> anchorBounds.left
            LayoutDirection.Rtl -> anchorBounds.right - width
        }.coerceIn(0, (windowSize.width - width).coerceAtLeast(0))
        val below = anchorBounds.bottom
        val top = if (below + popupContentSize.height <= windowSize.height) {
            below
        } else {
            (anchorBounds.top - popupContentSize.height).coerceAtLeast(0)
        }
        return IntOffset(left, top)
    }
}

// ------------------------------------------------------------ Dialog primitives

@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    description: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    children: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = currentColors()
    val s = currentShadows()
    val shape = RoundedCornerShape(Tokens.Radius.xl)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // Scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.scrim),
        )
        // Dialog container
        Box(
            modifier = Modifier
                .widthIn(max = Tokens.Interaction.dialogWidth)
                .padding(horizontal = Tokens.Interaction.dialogMargin)
                .dropShadow(shadowOf(s.dialog).drop, shape)
                .insetShadow(shadowOf(s.dialog).inset, shape)
                .clip(shape)
                .background(c.raised),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                title?.invoke()
                description?.invoke()
                children?.invoke()
                footer?.invoke()
            }
        }
    }
}

/**
 * Dialog content with head/body/foot structure matching Sphyx Studio DialogContent.
 */
@Composable
fun DialogContent(
    title: String,
    description: String? = null,
    footer: (@Composable () -> Unit)? = null,
    children: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = currentColors()
    Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Tokens.Spacing.iconGap),
    ) {
        // Head
        Column(
            modifier = Modifier
                .padding(
                    start = Tokens.Spacing.xl,
                    top = Tokens.Spacing.xl,
                    end = Tokens.Spacing.xl,
                    bottom = Tokens.Spacing.xs,
                ),
        ) {
            Text(
                text = title,
                style = Tokens.Typography.title.merge(
                    TextStyle(color = c.inkPrimary),
                ),
            )
            description?.let {
                Text(
                    text = it,
                    style = Tokens.Typography.body.merge(
                        TextStyle(color = c.inkSecondary),
                    ),
                )
            }
        }
        // Body
        children?.let {
            Column(
                modifier = Modifier.padding(horizontal = Tokens.Spacing.xl, vertical = Tokens.Spacing.md),
            ) {
                it()
            }
        }
        // Foot
        footer?.let {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Tokens.Spacing.md, vertical = Tokens.Spacing.md)
                    .background(c.surface)
                    .drawWithContent {
                        drawContent()
                        drawLine(
                            color = c.lineSubtle,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = Tokens.Interaction.strokeHairline.toPx(),
                        )
                    },
            ) {
                it()
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    description: String,
    confirmLabel: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    tone: ButtonVariant = ButtonVariant.Danger,
    enabled: Boolean = true,
    confirmIcon: (@Composable () -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismiss,
        children = {
            DialogContent(
                title = title,
                description = description,
                footer = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            variant = ButtonVariant.Ghost,
                            onClick = onDismiss,
                            enabled = enabled,
                        ) { Text(dismissLabel) }
                        Button(
                            variant = tone,
                            onClick = onConfirm,
                            enabled = enabled,
                            iconStart = confirmIcon,
                        ) { Text(confirmLabel) }
                    }
                },
            )
        },
    )
}

// ------------------------------------------------------------ Helper icons

@Composable
private fun Chevron(expanded: Boolean, color: Color) {
    val reduceMotion = rememberReduceMotion()
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween<Float>(
            durationMillis = if (reduceMotion) 0 else Tokens.Motion.fastMillis,
            easing = CubicBezierEasing(
                Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
                Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
            ),
        ),
        label = "selectChevronRotation",
    )
    Canvas(
        modifier = Modifier
            .size(Tokens.Interaction.iconSm)
            .graphicsLayer { rotationZ = rotation },
    ) {
        val path = Path().apply {
            moveTo(6f, 9f)
            lineTo(12f, 15f)
            lineTo(18f, 9f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2f, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun CheckIcon(color: Color) {
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconMd)) {
        val path = Path().apply {
            moveTo(5f, 13f)
            lineTo(9f, 17f)
            lineTo(19f, 7f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
