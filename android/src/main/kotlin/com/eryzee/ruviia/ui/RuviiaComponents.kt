package com.eryzee.ruviia.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
import com.eryzee.ruviia.theme.RuviiaTheme
import com.eryzee.ruviia.theme.ShadowLayer
import com.eryzee.ruviia.theme.Tokens
import com.eryzee.ruviia.theme.currentColors
import com.eryzee.ruviia.theme.currentShadows
import kotlin.math.abs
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
    val foreground by animateColorAsState(
        targetValue = when {
            !enabled -> c.inkDisabled
            ButtonVariant.Danger == variant -> c.onDanger
            ButtonVariant.Primary == variant -> c.onPrimary
            ButtonVariant.Ghost == variant && (pressed || hovered) -> c.inkPrimary
            ButtonVariant.Ghost == variant -> c.inkSecondary
            else -> c.inkPrimary
        },
        animationSpec = tween<Color>(durationMillis = durationMillis, easing = colorEasing),
        label = "buttonForeground",
    )
    val contentStyle = if (size == ButtonSize.Small) Tokens.Typography.label else Tokens.Typography.bodyStrong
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
            horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.iconGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconSize = if (size == ButtonSize.Large) Tokens.Interaction.iconMd else Tokens.Interaction.iconSm
            CompositionLocalProvider(
                LocalContentColor provides foreground,
                LocalTextStyle provides contentStyle,
            ) {
                if (iconStart != null) {
                    Box(
                        modifier = Modifier.size(iconSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides foreground) {
                            iconStart()
                        }
                    }
                }
                content(this)
                if (iconEnd != null) {
                    Box(
                        modifier = Modifier.size(iconSize),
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
    placeholder: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val c = currentColors()
    val s = currentShadows()
    val density = LocalDensity.current

    val inputShape = when (shape) {
        ButtonShape.Default -> RoundedCornerShape(Tokens.Radius.md)
        ButtonShape.Pill -> RoundedCornerShape(Tokens.Radius.pill)
    }
    val inputHeight = when (size) {
        ButtonSize.Small -> Tokens.Interaction.controlSm
        ButtonSize.Medium -> Tokens.Interaction.controlMd
        ButtonSize.Large -> Tokens.Interaction.controlLg
    }
    val innerPadding = if (size == ButtonSize.Small) Tokens.Spacing.sm else Tokens.Spacing.md

    // CSS: transition: border-color var(--duration-fast) var(--ease-standard);
    val reduceMotion = rememberReduceMotion()
    val borderColor by animateColorAsState(
        targetValue = when {
            invalid -> c.danger
            focused -> c.focusRing
            hovered -> c.lineStrong
            else -> c.lineSubtle
        },
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else Tokens.Motion.fastMillis,
            easing = CubicBezierEasing(
                Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
                Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
            ),
        ),
        label = "inputBorderColor",
    )
    // CSS: box-shadow: var(--shadow-well) always; :disabled sets box-shadow: none.
    val shadowSpec = if (enabled) shadowOf(s.well) else shadowOf(emptyList())

    val textColor = if (enabled) c.inkPrimary else c.inkDisabled
    val textEntry = when {
        numeric -> if (size == ButtonSize.Small) Tokens.Typography.number else Tokens.Typography.numberBody
        size == ButtonSize.Small -> Tokens.Typography.label
        else -> Tokens.Typography.body
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .heightIn(min = inputHeight)
                .dropShadow(shadowSpec.drop, inputShape)
                .insetShadow(shadowSpec.inset, inputShape)
                .clip(inputShape)
                .background(c.field)
                // CSS: border stays 1px; the focus ring is a 2px outline centred on the
                // same edge (outline-offset: -1 * stroke-hairline), so the box does not grow.
                .border(Tokens.Interaction.strokeHairline, borderColor, inputShape)
                .drawBehind {
                    if (focused) {
                        val ringPx = with(density) { Tokens.Interaction.focusWidth.toPx() }
                        val half = ringPx / 2f
                        val corner = with(density) {
                            (if (shape == ButtonShape.Pill) inputHeight / 2f else Tokens.Radius.md).toPx()
                        }
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(half, half),
                            size = Size(this.size.width - ringPx, this.size.height - ringPx),
                            cornerRadius = CornerRadius(corner),
                            style = Stroke(width = ringPx, join = StrokeJoin.Round),
                        )
                    }
                }
                .padding(horizontal = innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            if (placeholder != null && value.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = innerPadding),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(
                        LocalTextStyle provides textEntry,
                        LocalContentColor provides c.inkTertiary,
                    ) {
                        placeholder()
                    }
                }
            }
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
            placeholder = placeholder,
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
        // CSS: .sm .item { padding-inline: var(--space-2) }, .item: var(--space-3)
        ButtonSize.Small -> Tokens.Spacing.sm
        ButtonSize.Medium -> Tokens.Spacing.md
        ButtonSize.Large -> Tokens.Spacing.lg
    }

    val trayShape = RoundedCornerShape(Tokens.Radius.pill)
    val itemShape = RoundedCornerShape(Tokens.Radius.pill)

    val trayPadding = Tokens.Spacing.half
    val itemGap = Tokens.Spacing.half
    // CSS: .root { height: var(--size-control-md); padding: var(--space-0-5) } dan
    // .item menegak ke sisa kotak isi (32dp). Target sentuh 48dp tetap di luar
    // tray (touchHeight), bukan memperbesar tampilan tray.
    val trayHeight = controlHeight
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
                                    val labelTarget = when {
                                        !option.enabled -> c.inkDisabled
                                        selected -> c.inkPrimary
                                        itemPressed || itemHovered -> c.inkPrimary
                                        else -> c.inkSecondary
                                    }
                                    // CSS: .item { transition: color var(--duration-fast) var(--ease-standard) }
                                    val labelColor by animateColorAsState(
                                        targetValue = labelTarget,
                                        animationSpec = if (reduceMotion) {
                                            tween<Color>(durationMillis = 0)
                                        } else {
                                            tween(
                                                durationMillis = Tokens.Motion.fastMillis,
                                                easing = indicatorEasing,
                                            )
                                        },
                                        label = "segmentedLabelColor$index",
                                    )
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
                                                    // CSS: .count { font: var(--text-number-caption) }
                                                    style = Tokens.Typography.numberCaption.merge(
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
// Port: components/molecules/Select (Select.module.css, atoms/FieldButton/FieldButton.module.css)

data class SelectOption<T>(
    val value: T,
    val label: String,
    val description: String? = null,
    val icon: (@Composable () -> Unit)? = null,
    val disabled: Boolean = false,
)

data class SelectGroup<T>(
    val label: String,
    val options: List<SelectOption<T>>,
)

@Composable
fun <T> Select(
    label: String,
    selectedValue: T?,
    options: List<SelectOption<T>> = emptyList(),
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.account_select_placeholder),
    hint: String? = null,
    error: String? = null,
    disabled: Boolean = false,
    numeric: Boolean = false,
    labelHidden: Boolean = false,
    groups: List<SelectGroup<T>> = emptyList(),
) {
    val c = currentColors()
    val s = currentShadows()
    val isError = error != null
    var expanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var anchorLeftPx by remember { mutableIntStateOf(0) }
    var anchorRightGapPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val entries: List<Pair<String?, SelectOption<T>>> =
        if (groups.isEmpty()) options.map { null to it } else groups.flatMap { group -> group.options.map { group.label to it } }
    val selectedOption = entries.firstOrNull { it.second.value == selectedValue }?.second
    val selectedLabel = selectedOption?.label ?: placeholder
    val hasSelection = selectedOption != null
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
                    TextStyle(color = if (disabled) c.inkDisabled else c.inkSecondary),
                ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned {
                    anchorWidthPx = it.size.width
                    val pos = it.positionInWindow()
                    val rootWidth = it.findRootCoordinates().size.width
                    anchorLeftPx = pos.x.toInt().coerceAtLeast(0)
                    anchorRightGapPx = (rootWidth - (pos.x + it.size.width).toInt()).coerceAtLeast(0)
                },
        ) {
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            val showFocusRing = !disabled && (focused || expanded)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Tokens.Interaction.controlMd)
                    .dropShadow(shadowOf(s.well).drop, shape)
                    .insetShadow(shadowOf(s.well).inset, shape)
                    .clip(shape)
                    .background(c.field)
                    .border(
                        if (showFocusRing) Tokens.Interaction.focusWidth else Tokens.Interaction.strokeHairline,
                        when {
                            isError -> c.danger
                            showFocusRing -> c.focusRing
                            else -> c.lineSubtle
                        },
                        shape,
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = !disabled && entries.isNotEmpty(),
                        role = Role.Button,
                        onClick = { expanded = !expanded },
                    )
                    .semantics {
                        contentDescription = accessibilityLabel
                        if (disabled) disabled()
                    }
                    .padding(horizontal = Tokens.Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedLabel,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (disabled) c.inkDisabled else if (hasSelection) c.inkPrimary else c.inkTertiary,
                    style = if (hasSelection && numeric) Tokens.Typography.number else Tokens.Typography.body,
                )
                Chevron(expanded = expanded, color = if (disabled) c.inkDisabled else c.inkTertiary)
            }

            if (expanded && entries.isNotEmpty() && anchorWidthPx > 0) {
                val width = with(density) { anchorWidthPx.toDp() }
                val overlayDrop = shadowOf(s.overlay).drop
                val desiredPadLeft = overlayDrop.maxOfOrNull {
                    (it.spread + it.blur * 1.25f - it.offsetX).coerceAtLeast(Tokens.Spacing.zero)
                } ?: Tokens.Spacing.zero
                val desiredPadRight = overlayDrop.maxOfOrNull {
                    (it.spread + it.blur * 1.25f + it.offsetX).coerceAtLeast(Tokens.Spacing.zero)
                } ?: Tokens.Spacing.zero
                val desiredPadTop = (overlayDrop.maxOfOrNull {
                    (it.spread + it.blur * 1.25f - it.offsetY).coerceAtLeast(Tokens.Spacing.zero)
                } ?: Tokens.Spacing.zero) + Tokens.Spacing.xs
                val desiredPadBottom = overlayDrop.maxOfOrNull {
                    (it.spread + it.blur * 1.25f + it.offsetY).coerceAtLeast(Tokens.Spacing.zero)
                } ?: Tokens.Spacing.zero

                val padStart = minOf(desiredPadLeft, with(density) { anchorLeftPx.toDp() })
                val padEnd = minOf(desiredPadRight, with(density) { anchorRightGapPx.toDp() })
                val padStartPx = with(density) { padStart.roundToPx() }
                val padEndPx = with(density) { padEnd.roundToPx() }
                val padTopPx = with(density) { desiredPadTop.roundToPx() }
                val padBottomPx = with(density) { desiredPadBottom.roundToPx() }
                val sideOffsetPx = with(density) { Tokens.Interaction.menuSideOffset.roundToPx() }
                val collisionPaddingPx = with(density) { Tokens.Interaction.menuCollisionPadding.roundToPx() }

                Popup(
                    popupPositionProvider = BelowOrAboveAnchor(
                        anchorWidth = anchorWidthPx,
                        sideOffsetPx = sideOffsetPx,
                        collisionPaddingPx = collisionPaddingPx,
                        padStartPx = padStartPx,
                        padEndPx = padEndPx,
                        padTopPx = padTopPx,
                        padBottomPx = padBottomPx,
                    ),
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true),
                ) {
                    val reduceMotion = rememberReduceMotion()
                    val enter = remember { Animatable(if (reduceMotion) 1f else 0f) }
                    LaunchedEffect(Unit) {
                        enter.animateTo(
                            targetValue = 1f,
                            animationSpec = tween<Float>(
                                durationMillis = if (reduceMotion) 0 else Tokens.Motion.baseMillis,
                                easing = CubicBezierEasing(
                                    Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
                                    Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
                                ),
                            ),
                        )
                    }
                    val risePx = with(LocalDensity.current) { Tokens.Spacing.xs.toPx() }
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = enter.value
                                translationY = (enter.value - 1f) * risePx
                            }
                            .padding(
                                start = padStart,
                                end = padEnd,
                                top = desiredPadTop,
                                bottom = desiredPadBottom,
                            ),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(width)
                                .heightIn(max = Tokens.Interaction.menuMaxHeight)
                                .dropShadow(overlayDrop, RoundedCornerShape(Tokens.Radius.lg))
                                .insetShadow(shadowOf(s.overlay).inset, RoundedCornerShape(Tokens.Radius.lg))
                                .clip(RoundedCornerShape(Tokens.Radius.lg))
                                .background(c.raised)
                                .padding(Tokens.Spacing.xs)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            var groupLabel: String? = null
                            entries.forEach { (groupTitle, option) ->
                                if (groupTitle != null && groupTitle != groupLabel) {
                                    groupLabel = groupTitle
                                    Text(
                                        text = groupTitle.uppercase(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                top = Tokens.Spacing.sm,
                                                start = Tokens.Spacing.sm,
                                                bottom = Tokens.Spacing.xs,
                                                end = Tokens.Spacing.sm,
                                            ),
                                        style = Tokens.Typography.overline.merge(
                                            TextStyle(color = c.inkTertiary),
                                        ),
                                    )
                                }
                                val selected = option.value == selectedValue
                                val itemInteraction = remember(option.value) { MutableInteractionSource() }
                                val itemPressed by itemInteraction.collectIsPressedAsState()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
                                        .clip(shape)
                                        .then(
                                            if (selected || (itemPressed && !option.disabled)) {
                                                Modifier.background(
                                                    if (selected) c.accentSoft else c.controlHover,
                                                    shape = shape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(
                                            interactionSource = itemInteraction,
                                            indication = null,
                                            enabled = !option.disabled,
                                            role = Role.RadioButton,
                                            onClick = { if (!option.disabled) { onSelected(option.value); expanded = false } },
                                        )
                                        .semantics {
                                            this.selected = selected
                                            if (option.disabled) disabled()
                                        }
                                        .padding(vertical = Tokens.Spacing.sm, horizontal = Tokens.Spacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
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
                                            style = (if (numeric) Tokens.Typography.number else Tokens.Typography.label).merge(
                                                TextStyle(color = if (option.disabled) c.inkDisabled else c.inkPrimary),
                                            ),
                                        )
                                        option.description?.let { desc ->
                                            Text(
                                                text = desc,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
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
    private val sideOffsetPx: Int,
    private val collisionPaddingPx: Int,
    private val padStartPx: Int,
    private val padEndPx: Int,
    private val padTopPx: Int,
    private val padBottomPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val visualWidth = (popupContentSize.width - padStartPx - padEndPx).coerceAtLeast(anchorWidth)
        val visualHeight = (popupContentSize.height - padTopPx - padBottomPx).coerceAtLeast(0)
        val maxVisualLeft = (windowSize.width - collisionPaddingPx - visualWidth).coerceAtLeast(collisionPaddingPx)
        val rawVisualLeft = when (layoutDirection) {
            LayoutDirection.Ltr -> anchorBounds.left
            LayoutDirection.Rtl -> anchorBounds.right - visualWidth
        }
        val visualLeft = rawVisualLeft.coerceIn(collisionPaddingPx, maxVisualLeft)
        val x = (visualLeft - padStartPx).coerceAtLeast(0)

        val visualTopBelow = anchorBounds.bottom + sideOffsetPx
        val visualTop = if (visualTopBelow + visualHeight <= windowSize.height - collisionPaddingPx) {
            visualTopBelow
        } else {
            (anchorBounds.top - sideOffsetPx - visualHeight).coerceAtLeast(collisionPaddingPx)
        }
        val y = (visualTop - padTopPx).coerceAtLeast(0)
        return IntOffset(x, y)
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
    val reduceMotion = rememberReduceMotion()
    // Arrive: scrim fade-in and 8dp rise, no scale (CSS Dialog.module.css .scrim/.dialog).
    val arrive = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        arrive.animateTo(
            targetValue = 1f,
            animationSpec = tween<Float>(
                durationMillis = if (reduceMotion) 0 else Tokens.Motion.slowMillis,
                easing = CubicBezierEasing(
                    Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
                    Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
                ),
            ),
        )
    }
    val risePx = with(LocalDensity.current) { Tokens.Motion.rise.toPx() }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // Scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.scrim.copy(alpha = arrive.value)),
        )
        // Dialog container
        Box(
            modifier = Modifier
                .widthIn(max = Tokens.Interaction.dialogWidth)
                .padding(horizontal = Tokens.Interaction.dialogMargin)
                .graphicsLayer {
                    alpha = arrive.value
                    translationY = (1f - arrive.value) * risePx
                }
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
        val sx = size.width / 24f
        val sy = size.height / 24f
        val path = Path().apply {
            moveTo(6f * sx, 9f * sy)
            lineTo(12f * sx, 15f * sy)
            lineTo(18f * sx, 9f * sy)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.5f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun CheckIcon(color: Color) {
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val path = Path().apply {
            moveTo(5f * sx, 13f * sy)
            lineTo(9f * sx, 17f * sy)
            lineTo(19f * sx, 7f * sy)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

// ------------------------------------------------------------ Preview (Sesi 4a — Button)

@Composable
private fun ButtonPreviewColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Preview(name = "Primary", showBackground = true)
@Composable
private fun ButtonPrimaryLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Button(onClick = {}) { Text("Send quote") } }
    }
}

@Preview(name = "Primary gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonPrimaryDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Button(onClick = {}) { Text("Send quote") } }
    }
}

@Preview(name = "Secondary", showBackground = true)
@Composable
private fun ButtonSecondaryLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Button(onClick = {}) { Text("Save draft") } }
    }
}

@Preview(name = "Secondary gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonSecondaryDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Button(onClick = {}) { Text("Save draft") } }
    }
}

@Preview(name = "Ghost", showBackground = true)
@Composable
private fun ButtonGhostLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Button(onClick = {}, variant = ButtonVariant.Ghost) { Text("Cancel") } }
    }
}

@Preview(name = "Ghost gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonGhostDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Button(onClick = {}, variant = ButtonVariant.Ghost) { Text("Cancel") } }
    }
}

@Preview(name = "Danger", showBackground = true)
@Composable
private fun ButtonDangerLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Button(onClick = {}, variant = ButtonVariant.Danger) { Text("Delete") } }
    }
}

@Preview(name = "Danger gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonDangerDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Button(onClick = {}, variant = ButtonVariant.Danger) { Text("Delete") } }
    }
}

@Preview(name = "Disabled", showBackground = true)
@Composable
private fun ButtonDisabledLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Button(onClick = {}, enabled = false) { Text("Submit") }
        }
    }
}

@Preview(name = "Disabled gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonDisabledDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Button(onClick = {}, enabled = false) { Text("Submit") }
        }
    }
}

@Preview(name = "Sizes", showBackground = true)
@Composable
private fun ButtonSizesLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {}, size = ButtonSize.Small) { Text("New site") }
                Button(onClick = {}) { Text("New site") }
                Button(onClick = {}, size = ButtonSize.Large) { Text("New site") }
            }
        }
    }
}

@Preview(name = "Sizes gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonSizesDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {}, size = ButtonSize.Small) { Text("New site") }
                Button(onClick = {}) { Text("New site") }
                Button(onClick = {}, size = ButtonSize.Large) { Text("New site") }
            }
        }
    }
}

@Preview(name = "InContext", showBackground = true)
@Composable
private fun ButtonInContextLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {}, variant = ButtonVariant.Ghost) { Text("Cancel") }
                Button(onClick = {}) { Text("Save draft") }
                Button(onClick = {}) { Text("Send quote") }
            }
        }
    }
}

@Preview(name = "InContext gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonInContextDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {}, variant = ButtonVariant.Ghost) { Text("Cancel") }
                Button(onClick = {}) { Text("Save draft") }
                Button(onClick = {}) { Text("Send quote") }
            }
        }
    }
}

@Preview(name = "Pill", showBackground = true)
@Composable
private fun ButtonPillLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Button(onClick = {}, shape = ButtonShape.Pill) { Text("Save changes") } }
    }
}

@Preview(name = "Pill gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonPillDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Button(onClick = {}, shape = ButtonShape.Pill) { Text("Save changes") } }
    }
}

// ------------------------------------------------------------ Preview (Sesi 4b — Input / TextField)

@Composable
private fun PreviewMagnifier() {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        drawCircle(color = color, radius = 5.5f, center = Offset(7f, 7f), style = Stroke(width = 1.5f))
        drawLine(
            color = color,
            start = Offset(10f, 10f),
            end = Offset(15.5f, 15.5f),
            strokeWidth = 1.5f,
        )
    }
}

@Preview(name = "Default", showBackground = true)
@Composable
private fun InputDefaultLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Input(value = "", onValueChange = {}, placeholder = { Text("Client name") }) }
    }
}

@Preview(name = "Default gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputDefaultDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Input(value = "", onValueChange = {}, placeholder = { Text("Client name") }) }
    }
}

@Preview(name = "Filled", showBackground = true)
@Composable
private fun InputFilledLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Input(value = "Kedai Lentera", onValueChange = {}) }
    }
}

@Preview(name = "Filled gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputFilledDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Input(value = "Kedai Lentera", onValueChange = {}) }
    }
}

@Preview(name = "WithIcon", showBackground = true)
@Composable
private fun InputWithIconLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Input(
                value = "",
                onValueChange = {},
                iconStart = { PreviewMagnifier() },
                placeholder = { Text("Search messages") },
            )
        }
    }
}

@Preview(name = "WithIcon gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputWithIconDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Input(
                value = "",
                onValueChange = {},
                iconStart = { PreviewMagnifier() },
                placeholder = { Text("Search messages") },
            )
        }
    }
}

@Preview(name = "Search", showBackground = true)
@Composable
private fun InputSearchLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Input(
                value = "",
                onValueChange = {},
                shape = ButtonShape.Pill,
                iconStart = { PreviewMagnifier() },
                placeholder = { Text("Search messages") },
            )
        }
    }
}

@Preview(name = "Search gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputSearchDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Input(
                value = "",
                onValueChange = {},
                shape = ButtonShape.Pill,
                iconStart = { PreviewMagnifier() },
                placeholder = { Text("Search messages") },
            )
        }
    }
}

@Preview(name = "WithTrailing", showBackground = true)
@Composable
private fun InputWithTrailingLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Input(
                value = "18.500.000",
                onValueChange = {},
                numeric = true,
                trailing = { Text("IDR") },
            )
        }
    }
}

@Preview(name = "WithTrailing gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputWithTrailingDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Input(
                value = "18.500.000",
                onValueChange = {},
                numeric = true,
                trailing = { Text("IDR") },
            )
        }
    }
}

@Preview(name = "Invalid", showBackground = true)
@Composable
private fun InputInvalidLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Input(value = "kedai@", onValueChange = {}, invalid = true) }
    }
}

@Preview(name = "Invalid gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputInvalidDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Input(value = "kedai@", onValueChange = {}, invalid = true) }
    }
}

@Preview(name = "Disabled", showBackground = true)
@Composable
private fun InputDisabledLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn { Input(value = "Kedai Lentera", onValueChange = {}, enabled = false) }
    }
}

@Preview(name = "Disabled gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputDisabledDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn { Input(value = "Kedai Lentera", onValueChange = {}, enabled = false) }
    }
}

@Preview(name = "Default", showBackground = true)
@Composable
private fun TextFieldDefaultLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            TextField(label = "Client name", value = "", onValueChange = {}, placeholder = { Text("Kedai Lentera") })
        }
    }
}

@Preview(name = "Default gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TextFieldDefaultDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            TextField(label = "Client name", value = "", onValueChange = {}, placeholder = { Text("Kedai Lentera") })
        }
    }
}

@Preview(name = "WithHint", showBackground = true)
@Composable
private fun TextFieldWithHintLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            TextField(
                label = "Site address",
                value = "arunika",
                onValueChange = {},
                numeric = true,
                trailing = { Text(".eryzee.cloud") },
                hint = "Lowercase letters, numbers and hyphens.",
            )
        }
    }
}

@Preview(name = "WithHint gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TextFieldWithHintDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            TextField(
                label = "Site address",
                value = "arunika",
                onValueChange = {},
                numeric = true,
                trailing = { Text(".eryzee.cloud") },
                hint = "Lowercase letters, numbers and hyphens.",
            )
        }
    }
}

@Preview(name = "WithError", showBackground = true)
@Composable
private fun TextFieldWithErrorLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            TextField(label = "Email", value = "dewi@", onValueChange = {}, error = "Enter a full email address.")
        }
    }
}

@Preview(name = "WithError gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TextFieldWithErrorDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            TextField(label = "Email", value = "dewi@", onValueChange = {}, error = "Enter a full email address.")
        }
    }
}

@Preview(name = "Disabled", showBackground = true)
@Composable
private fun TextFieldDisabledLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            TextField(label = "Client name", value = "Kedai Lentera", onValueChange = {}, enabled = false)
        }
    }
}

@Preview(name = "Disabled gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TextFieldDisabledDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            TextField(label = "Client name", value = "Kedai Lentera", onValueChange = {}, enabled = false)
        }
    }
}

// ------------------------------------------------------------ Preview (Sesi 4c — SegmentedControl)

@Composable
private fun PreviewDeviceIcon(phone: Boolean) {
    val color = LocalContentColor.current
    Box(
        modifier = Modifier
            .size(Tokens.Interaction.iconSm)
            .border(
                width = 1.5.dp,
                color = color,
                shape = RoundedCornerShape(if (phone) Tokens.Radius.sm else Tokens.Radius.xs),
            ),
    )
}

@Preview(name = "Default", showBackground = true)
@Composable
private fun SegmentedControlDefaultLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Builder panel",
                options = listOf(
                    SegmentOption("themes", "Themes"),
                    SegmentOption("customize", "Customize"),
                ),
                value = "themes",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "Default gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SegmentedControlDefaultDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Builder panel",
                options = listOf(
                    SegmentOption("themes", "Themes"),
                    SegmentOption("customize", "Customize"),
                ),
                value = "themes",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "WithCounts", showBackground = true)
@Composable
private fun SegmentedControlWithCountsLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Filter messages",
                options = listOf(
                    SegmentOption("inbox", "Inbox", count = 6),
                    SegmentOption("new", "New", count = 3),
                    SegmentOption("archived", "Archived", count = 2),
                ),
                value = "inbox",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "WithCounts gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SegmentedControlWithCountsDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Filter messages",
                options = listOf(
                    SegmentOption("inbox", "Inbox", count = 6),
                    SegmentOption("new", "New", count = 3),
                    SegmentOption("archived", "Archived", count = 2),
                ),
                value = "inbox",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "IconOnly", showBackground = true)
@Composable
private fun SegmentedControlIconOnlyLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Preview device",
                iconOnly = true,
                options = listOf(
                    SegmentOption("desktop", "Desktop", icon = { PreviewDeviceIcon(phone = false) }),
                    SegmentOption("phone", "Phone", icon = { PreviewDeviceIcon(phone = true) }),
                ),
                value = "desktop",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "IconOnly gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SegmentedControlIconOnlyDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Preview device",
                iconOnly = true,
                options = listOf(
                    SegmentOption("desktop", "Desktop", icon = { PreviewDeviceIcon(phone = false) }),
                    SegmentOption("phone", "Phone", icon = { PreviewDeviceIcon(phone = true) }),
                ),
                value = "desktop",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "Small", showBackground = true)
@Composable
private fun SegmentedControlSmallLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Language",
                size = ButtonSize.Small,
                options = listOf(
                    SegmentOption("en", "EN"),
                    SegmentOption("id", "ID"),
                ),
                value = "en",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "Small gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SegmentedControlSmallDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Language",
                size = ButtonSize.Small,
                options = listOf(
                    SegmentOption("en", "EN"),
                    SegmentOption("id", "ID"),
                ),
                value = "en",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "Vertical", showBackground = true)
@Composable
private fun SegmentedControlVerticalLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Panel",
                iconOnly = true,
                orientation = Orientation.Vertical,
                options = listOf(
                    SegmentOption("layers", "Layers", icon = { PreviewDeviceIcon(phone = false) }),
                    SegmentOption("variables", "Variables", icon = { PreviewDeviceIcon(phone = true) }),
                ),
                value = "layers",
                onValueChange = {},
            )
        }
    }
}

@Preview(name = "Vertical gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SegmentedControlVerticalDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            SegmentedControl(
                label = "Panel",
                iconOnly = true,
                orientation = Orientation.Vertical,
                options = listOf(
                    SegmentOption("layers", "Layers", icon = { PreviewDeviceIcon(phone = false) }),
                    SegmentOption("variables", "Variables", icon = { PreviewDeviceIcon(phone = true) }),
                ),
                value = "layers",
                onValueChange = {},
            )
        }
    }
}

// ------------------------------------------------------------ Preview (Sesi 4d — Select)

@Composable
private fun SelectPreviewColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun SelectPreviewIcon(kind: Int) {
    val color = currentColors().inkTertiary
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        when (kind) {
            0 -> drawCircle(color = color, radius = 4f)
            1 -> drawRect(
                color = color,
                topLeft = Offset(2f, 2f),
                size = Size(10f, 10f),
            )
            2 -> drawPath(
                color = color,
                path = Path().apply {
                    moveTo(8f, 1f)
                    lineTo(15f, 15f)
                    lineTo(1f, 15f)
                    close()
                },
            )
            else -> drawCircle(
                color = color,
                radius = 6f,
                style = Stroke(width = 1.5f),
            )
        }
    }
}

@Preview(name = "Default", showBackground = true)
@Composable
private fun SelectDefaultLight() {
    RuviiaTheme(darkTheme = false) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = null,
                placeholder = "Select an option",
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Default gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SelectDefaultDark() {
    RuviiaTheme(darkTheme = true) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = null,
                placeholder = "Select an option",
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "WithValue", showBackground = true)
@Composable
private fun SelectWithValueLight() {
    RuviiaTheme(darkTheme = false) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = "14",
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "WithValue gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SelectWithValueDark() {
    RuviiaTheme(darkTheme = true) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = "14",
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Rich", showBackground = true)
@Composable
private fun SelectRichLight() {
    RuviiaTheme(darkTheme = false) {
        SelectPreviewColumn {
            Select(
                label = "Notify me about",
                selectedValue = "messages",
                options = listOf(
                    SelectOption(
                        "responses",
                        "Brief responses",
                        description = "When a client answers a brief",
                        icon = { SelectPreviewIcon(0) },
                    ),
                    SelectOption(
                        "messages",
                        "Messages",
                        description = "New messages from the contact form",
                        icon = { SelectPreviewIcon(1) },
                    ),
                    SelectOption(
                        "orders",
                        "Orders",
                        description = "Purchases in the shop",
                        icon = { SelectPreviewIcon(2) },
                    ),
                    SelectOption(
                        "digest",
                        "Daily digest",
                        description = "One email at 08:00 WIB",
                        icon = { SelectPreviewIcon(3) },
                        disabled = true,
                    ),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Rich gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SelectRichDark() {
    RuviiaTheme(darkTheme = true) {
        SelectPreviewColumn {
            Select(
                label = "Notify me about",
                selectedValue = "messages",
                options = listOf(
                    SelectOption(
                        "responses",
                        "Brief responses",
                        description = "When a client answers a brief",
                        icon = { SelectPreviewIcon(0) },
                    ),
                    SelectOption(
                        "messages",
                        "Messages",
                        description = "New messages from the contact form",
                        icon = { SelectPreviewIcon(1) },
                    ),
                    SelectOption(
                        "orders",
                        "Orders",
                        description = "Purchases in the shop",
                        icon = { SelectPreviewIcon(2) },
                    ),
                    SelectOption(
                        "digest",
                        "Daily digest",
                        description = "One email at 08:00 WIB",
                        icon = { SelectPreviewIcon(3) },
                        disabled = true,
                    ),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Grouped", showBackground = true)
@Composable
private fun SelectGroupedLight() {
    RuviiaTheme(darkTheme = false) {
        SelectPreviewColumn {
            Select(
                label = "Currency",
                selectedValue = "IDR",
                numeric = true,
                groups = listOf(
                    SelectGroup(
                        "Common",
                        listOf(SelectOption("IDR", "IDR"), SelectOption("USD", "USD")),
                    ),
                    SelectGroup(
                        "Other",
                        listOf(
                            SelectOption("EUR", "EUR"),
                            SelectOption("SGD", "SGD"),
                            SelectOption("JPY", "JPY"),
                        ),
                    ),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Grouped gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SelectGroupedDark() {
    RuviiaTheme(darkTheme = true) {
        SelectPreviewColumn {
            Select(
                label = "Currency",
                selectedValue = "IDR",
                numeric = true,
                groups = listOf(
                    SelectGroup(
                        "Common",
                        listOf(SelectOption("IDR", "IDR"), SelectOption("USD", "USD")),
                    ),
                    SelectGroup(
                        "Other",
                        listOf(
                            SelectOption("EUR", "EUR"),
                            SelectOption("SGD", "SGD"),
                            SelectOption("JPY", "JPY"),
                        ),
                    ),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Invalid", showBackground = true)
@Composable
private fun SelectInvalidLight() {
    RuviiaTheme(darkTheme = false) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = null,
                placeholder = "Select an option",
                error = "Choose payment terms before sending.",
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Invalid gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SelectInvalidDark() {
    RuviiaTheme(darkTheme = true) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = null,
                placeholder = "Select an option",
                error = "Choose payment terms before sending.",
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Disabled", showBackground = true)
@Composable
private fun SelectDisabledLight() {
    RuviiaTheme(darkTheme = false) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = "30",
                disabled = true,
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}

@Preview(name = "Disabled gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SelectDisabledDark() {
    RuviiaTheme(darkTheme = true) {
        SelectPreviewColumn {
            Select(
                label = "Payment terms",
                selectedValue = "30",
                disabled = true,
                options = listOf(
                    SelectOption("due", "Due on receipt"),
                    SelectOption("7", "Net 7"),
                    SelectOption("14", "Net 14"),
                    SelectOption("30", "Net 30"),
                ),
                onSelected = {},
            )
        }
    }
}
