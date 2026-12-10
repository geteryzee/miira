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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog as PlatformDialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.view.WindowCompat
import com.eryzee.ruviia.R
import com.eryzee.ruviia.theme.RuviiaTheme
import com.eryzee.ruviia.theme.ShadowLayer
import com.eryzee.ruviia.theme.Tokens
import com.eryzee.ruviia.theme.currentColors
import com.eryzee.ruviia.theme.currentShadows
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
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

internal val LocalFieldSurfaceRaised = staticCompositionLocalOf { false }

// #25: TextField membungkus Input. Area yang digulir ke atas keyboard adalah seluruh blok
// (label, field, pesan), dan diulang saat pesan berubah agar error baru ikut terlihat.
private data class FieldReveal(val requester: BringIntoViewRequester, val message: String?)

private val LocalFieldReveal = compositionLocalOf<FieldReveal?> { null }

internal data class ShadowSpec(
    val drop: List<ShadowLayer>,
    val inset: List<ShadowLayer>,
)

internal fun shadowOf(layers: List<ShadowLayer>): ShadowSpec =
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
        val hasStrokeBorder = borderColor != Color.Transparent && enabled && !focused
        Row(
            modifier = Modifier
                .heightIn(min = controlHeight)
                .dropShadow(animatedShadow.drop, buttonShape)
                .clip(buttonShape)
                .background(background)
                .insetShadow(
                    animatedShadow.inset,
                    buttonShape,
                    insetPadding = if (hasStrokeBorder) Tokens.Interaction.strokeHairline else Tokens.Spacing.zero,
                )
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
    contentDescription: String? = null,
    errorMessage: String? = null,
    placeholder: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    InputFrame(
        modifier = modifier,
        size = size,
        shape = shape,
        numeric = numeric,
        invalid = invalid,
        enabled = enabled,
        interaction = interaction,
        iconStart = iconStart,
        trailing = trailing,
    ) { textStyle, placeholderStyle, cursorBrush ->
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .inputSemantics(contentDescription, errorMessage),
            enabled = enabled,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            textStyle = textStyle,
            cursorBrush = cursorBrush,
        ) { innerTextField ->
            InputDecoration(
                showPlaceholder = value.isEmpty(),
                placeholderStyle = placeholderStyle,
                placeholder = placeholder,
                innerTextField = innerTextField,
            )
        }
    }
}

/**
 * Varian [Input] berbasis [TextFieldState] dengan tampilan identik. Dipakai bila kolom perlu
 * `KeyboardOptions(showKeyboardOnFocus = false)`, yang hanya dihormati BasicTextField berbasis
 * state (mis. input cepat Beranda: fokus saat dibuka, keyboard muncul setelah diketuk, #12).
 */
@Composable
fun Input(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Medium,
    shape: ButtonShape = ButtonShape.Default,
    numeric: Boolean = false,
    invalid: Boolean = false,
    enabled: Boolean = true,
    iconStart: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    singleLine: Boolean = true,
    contentDescription: String? = null,
    errorMessage: String? = null,
    placeholder: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    InputFrame(
        modifier = modifier,
        size = size,
        shape = shape,
        numeric = numeric,
        invalid = invalid,
        enabled = enabled,
        interaction = interaction,
        iconStart = iconStart,
        trailing = trailing,
    ) { textStyle, placeholderStyle, cursorBrush ->
        BasicTextField(
            state = state,
            modifier = Modifier
                .weight(1f)
                .inputSemantics(contentDescription, errorMessage),
            enabled = enabled,
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
            interactionSource = interaction,
            cursorBrush = cursorBrush,
            decorator = { innerTextField ->
                InputDecoration(
                    showPlaceholder = state.text.isEmpty(),
                    placeholderStyle = placeholderStyle,
                    placeholder = placeholder,
                    innerTextField = innerTextField,
                )
            },
        )
    }
}

private fun Modifier.inputSemantics(contentDescription: String?, errorMessage: String?): Modifier =
    semantics {
        if (!contentDescription.isNullOrBlank()) {
            this.contentDescription = contentDescription
        }
        if (!errorMessage.isNullOrBlank()) {
            error(errorMessage)
        }
    }

@Composable
private fun InputDecoration(
    showPlaceholder: Boolean,
    placeholderStyle: TextStyle,
    placeholder: (@Composable () -> Unit)?,
    innerTextField: @Composable () -> Unit,
) {
    val c = currentColors()
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (placeholder != null && showPlaceholder) {
            CompositionLocalProvider(
                LocalTextStyle provides placeholderStyle,
                LocalContentColor provides c.inkTertiary,
            ) {
                placeholder()
            }
        }
        innerTextField()
    }
}

/** Bingkai bersama kedua varian [Input]: tepi, ring fokus, bayangan well, ikon, dan gaya teks. */
@Composable
private fun InputFrame(
    modifier: Modifier,
    size: ButtonSize,
    shape: ButtonShape,
    numeric: Boolean,
    invalid: Boolean,
    enabled: Boolean,
    interaction: MutableInteractionSource,
    iconStart: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    field: @Composable RowScope.(textStyle: TextStyle, placeholderStyle: TextStyle, cursorBrush: Brush) -> Unit,
) {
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

    // #25: Compose hanya menggulir baris teks/kursor ke atas keyboard, sehingga bingkai field bisa
    // terpotong. Setelah animasi keyboard selesai, gulir bingkai field (atau seluruh blok TextField
    // beserta pesannya) ke area terlihat.
    val fieldReveal = LocalFieldReveal.current
    val ownReveal = remember { BringIntoViewRequester() }
    val bringIntoView = fieldReveal?.requester ?: ownReveal
    val ime = WindowInsets.ime
    val imeTarget = WindowInsets.imeAnimationTarget
    LaunchedEffect(focused, bringIntoView, fieldReveal?.message) {
        if (!focused) return@LaunchedEffect
        snapshotFlow {
            val target = imeTarget.getBottom(density)
            target > 0 && ime.getBottom(density) == target
        }
            .distinctUntilChanged()
            .filter { settled -> settled }
            .collect { bringIntoView.bringIntoView() }
    }

    val fieldBg = if (LocalFieldSurfaceRaised.current) c.fieldRaised else c.field
    Box(modifier = if (fieldReveal == null) modifier.bringIntoViewRequester(ownReveal) else modifier) {
        Box(
            modifier = Modifier
                .heightIn(min = inputHeight)
                .dropShadow(shadowSpec.drop, inputShape)
                .clip(inputShape)
                .background(fieldBg)
                .insetShadow(
                    shadowSpec.inset,
                    inputShape,
                    insetPadding = Tokens.Interaction.strokeHairline,
                )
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
                field(textEntry.merge(TextStyle(color = textColor)), textEntry, SolidColor(c.accent))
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
    contentDescription: String? = null,
    errorMessage: String? = null,
    placeholder: (@Composable () -> Unit)? = null,
) {
    TextFieldLayout(
        label = label,
        modifier = modifier,
        hint = hint,
        error = error,
        invalid = invalid,
        enabled = enabled,
    ) { isError ->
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
            contentDescription = label,
            errorMessage = error,
            placeholder = placeholder,
        )
    }
}

/** Varian [TextField] berbasis [TextFieldState]; lihat varian [Input] yang sama. */
@Composable
fun TextField(
    label: String,
    state: TextFieldState,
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
    onKeyboardAction: KeyboardActionHandler? = null,
    singleLine: Boolean = true,
    placeholder: (@Composable () -> Unit)? = null,
) {
    TextFieldLayout(
        label = label,
        modifier = modifier,
        hint = hint,
        error = error,
        invalid = invalid,
        enabled = enabled,
    ) { isError ->
        Input(
            state = state,
            size = size,
            shape = shape,
            numeric = numeric,
            invalid = isError,
            enabled = enabled,
            iconStart = iconStart,
            trailing = trailing,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            singleLine = singleLine,
            contentDescription = label,
            errorMessage = error,
            placeholder = placeholder,
        )
    }
}

/** Label di atas, kolom, lalu pesan error/hint di bawah: dipakai kedua varian [TextField]. */
@Composable
private fun TextFieldLayout(
    label: String,
    modifier: Modifier,
    hint: String?,
    error: String?,
    invalid: Boolean,
    enabled: Boolean,
    input: @Composable (isError: Boolean) -> Unit,
) {
    val c = currentColors()
    val isError = error != null || invalid
    val message = error ?: hint
    val reveal = remember { BringIntoViewRequester() }

    Column(
        modifier = modifier.bringIntoViewRequester(reveal),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Tokens.Spacing.iconGap),
    ) {
        Text(
            text = label,
            style = Tokens.Typography.label.merge(
                TextStyle(color = if (!enabled) c.inkDisabled else if (isError) c.danger else c.inkSecondary),
            ),
        )
        CompositionLocalProvider(LocalFieldReveal provides FieldReveal(reveal, message)) {
            input(isError)
        }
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
    val view = LocalView.current
    val snapMarginPx = with(density) { Tokens.Spacing.sm.toPx() }
    val currentOptions by rememberUpdatedState(options)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var dragging by remember { mutableStateOf(false) }
    var previewIndex by remember { mutableIntStateOf(-1) }
    val reduceMotion = rememberReduceMotion()
    val indicatorEasing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )

    fun leftOf(index: Int): Float {
        var x = 0f
        for (i in 0 until index) {
            x += (itemWidths[i] ?: 0) + gapPx
        }
        return x
    }

    fun itemAt(contentX: Float, currentPreview: Int): Int? {
        if (currentOptions.isEmpty()) return null
        val enabled = currentOptions.indices.filter { currentOptions[it].enabled }
        if (enabled.isEmpty()) return null
        val first = enabled.first()
        val last = enabled.last()
        if (contentX < leftOf(first)) return first
        if (contentX > leftOf(last) + (itemWidths[last] ?: 0)) return last
        for (i in enabled) {
            val left = leftOf(i)
            val w = itemWidths[i] ?: continue
            val margin = if (i == currentPreview) 0f else min(snapMarginPx, w / 3f)
            if (contentX >= left + margin && contentX <= left + w - margin) return i
        }
        return if (currentPreview in enabled) currentPreview else null
    }

    fun scrollToItem(index: Int, animated: Boolean) {
        if (!useScroll || index !in currentOptions.indices) return
        val left = leftOf(index)
        val w = itemWidths[index] ?: return
        val last = currentOptions.lastIndex
        val total = if (last >= 0) leftOf(last) + (itemWidths[last] ?: 0) else 0f
        val viewport = if (viewportWidthPx > 0) {
            (viewportWidthPx - with(density) { (trayPadding * 2).toPx() }).coerceAtLeast(1f)
        } else {
            (total - scrollState.maxValue).coerceAtLeast(1f)
        }
        val target = (left + w / 2f - viewport / 2f)
            .coerceIn(0f, scrollState.maxValue.toFloat())
        val spec = if (animated && !reduceMotion) {
            tween<Float>(durationMillis = Tokens.Motion.fastMillis, easing = indicatorEasing)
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

    val targetIndex = if (dragging && previewIndex >= 0) previewIndex else selectedIndex
    val targetMeasuredWidth = if (targetIndex >= 0) itemWidths[targetIndex] ?: 0 else 0
    val targetLeft = if (targetIndex >= 0) leftOf(targetIndex) else 0f
    val targetRight = targetLeft + targetMeasuredWidth
    val indicatorLeftAnim = remember { Animatable(0f) }
    val indicatorRightAnim = remember { Animatable(0f) }
    var hasPositioned by remember { mutableStateOf(false) }
    var lastTargetLeft by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(targetIndex, targetLeft, targetRight, reduceMotion) {
        if (targetIndex < 0) {
            hasPositioned = false
            return@LaunchedEffect
        }
        if (targetMeasuredWidth <= 0) return@LaunchedEffect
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
            easing = indicatorEasing,
        )
        val trailSpec = tween<Float>(
            durationMillis = Tokens.Motion.baseMillis,
            delayMillis = if (moved) Tokens.Motion.stretchMillis else 0,
            easing = indicatorEasing,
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

    val showIndicator = targetIndex >= 0 && targetMeasuredWidth > 0
    val currentLeft = indicatorLeftAnim.value
    val currentWidth = (indicatorRightAnim.value - currentLeft).coerceAtLeast(0f)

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
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trayHeight)
                        .dropShadow(wellSpec.drop, trayShape)
                        .clip(trayShape)
                        .background(c.sunken)
                        .insetShadow(wellSpec.inset, trayShape),
                )
            }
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
                        )
                        .then(
                            if (!useScroll) {
                                Modifier.pointerInput(useScroll) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { start ->
                                            previewIndex = if (currentSelectedIndex >= 0) {
                                                currentSelectedIndex
                                            } else {
                                                itemAt(start.x, -1) ?: -1
                                            }
                                            dragging = true
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            val target = itemAt(change.position.x, previewIndex)
                                                ?: previewIndex
                                            if (target != previewIndex && target >= 0) {
                                                previewIndex = target
                                                view.performHapticFeedback(
                                                    HapticFeedbackConstants.CLOCK_TICK,
                                                )
                                            }
                                        },
                                        onDragEnd = {
                                            val target = previewIndex
                                            dragging = false
                                            previewIndex = -1
                                            if (target in currentOptions.indices &&
                                                currentOptions[target].enabled &&
                                                target != currentSelectedIndex
                                            ) {
                                                currentOnValueChange(currentOptions[target].value)
                                            }
                                        },
                                        onDragCancel = {
                                            dragging = false
                                            previewIndex = -1
                                        },
                                    )
                                }
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = currentLeft
                                translationY = touchPaddingY
                            }
                            .size(
                                width = with(density) { currentWidth.toDp() },
                                height = itemVisualHeight,
                            )
                            .then(
                                if (showIndicator) Modifier.dropShadow(controlSpec.drop, trayShape)
                                else Modifier
                            )
                            .clip(trayShape)
                            .background(
                                if (showIndicator) c.raised else Color.Transparent
                            )
                            .then(
                                if (showIndicator) Modifier.insetShadow(controlSpec.inset, trayShape)
                                else Modifier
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
                                    val visuallySelected = if (dragging && previewIndex >= 0) {
                                        index == previewIndex
                                    } else {
                                        selected
                                    }
                                    val itemInteraction = remember(option.value) { MutableInteractionSource() }
                                    val itemPressed by itemInteraction.collectIsPressedAsState()
                                    val itemHovered by itemInteraction.collectIsHoveredAsState()
                                    val labelTarget = when {
                                        !option.enabled -> c.inkDisabled
                                        visuallySelected -> c.inkPrimary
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
                                            .then(
                                                if (useScroll && selected) {
                                                    Modifier.pointerInput(index, option.value) {
                                                        detectHorizontalDragGestures(
                                                            onDragStart = {
                                                                previewIndex = index
                                                                dragging = true
                                                            },
                                                            onHorizontalDrag = { change, _ ->
                                                                change.consume()
                                                                val contentX = leftOf(index) + change.position.x
                                                                val target = itemAt(contentX, previewIndex)
                                                                    ?: previewIndex
                                                                if (target != previewIndex && target >= 0) {
                                                                    previewIndex = target
                                                                    view.performHapticFeedback(
                                                                        HapticFeedbackConstants.CLOCK_TICK,
                                                                    )
                                                                    scrollToItem(target, animated = true)
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                val target = previewIndex
                                                                dragging = false
                                                                previewIndex = -1
                                                                if (target in currentOptions.indices &&
                                                                    currentOptions[target].enabled &&
                                                                    target != currentSelectedIndex
                                                                ) {
                                                                    currentOnValueChange(currentOptions[target].value)
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                dragging = false
                                                                previewIndex = -1
                                                            },
                                                        )
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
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
                                                            color = if (visuallySelected) c.inkSecondary else c.inkTertiary,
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
                    .clip(trayShape)
                    .background(c.sunken)
                    .insetShadow(wellSpec.inset, trayShape)
                    .padding(trayPadding),
                verticalArrangement = Arrangement.spacedBy(itemGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                options.forEachIndexed { index, option ->
                    val selected = option.value == value
                    Box(
                        modifier = Modifier
                            .size(itemVisualHeight)
                            .then(if (selected) Modifier.dropShadow(controlSpec.drop, itemShape) else Modifier)
                            .clip(itemShape)
                            .background(if (selected) c.raised else Color.Transparent)
                            .then(if (selected) Modifier.insetShadow(controlSpec.inset, itemShape) else Modifier)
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
internal fun rememberReduceMotion(): Boolean {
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
    val testTag: String? = null,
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
            val triggerShadow = if (!disabled) shadowOf(s.well) else shadowOf(emptyList())
            val fieldBg = if (LocalFieldSurfaceRaised.current) c.fieldRaised else c.field

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Tokens.Interaction.controlMd)
                    .dropShadow(triggerShadow.drop, shape)
                    .clip(shape)
                    .background(fieldBg)
                    .insetShadow(
                        triggerShadow.inset,
                        shape,
                        insetPadding = Tokens.Interaction.strokeHairline,
                    )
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
                val topInsetPx = WindowInsets.statusBars.getTop(density)
                val bottomInsetPx = maxOf(
                    WindowInsets.ime.getBottom(density),
                    WindowInsets.navigationBars.getBottom(density),
                )

                Popup(
                    popupPositionProvider = BelowOrAboveAnchor(
                        anchorWidth = anchorWidthPx,
                        sideOffsetPx = sideOffsetPx,
                        collisionPaddingPx = collisionPaddingPx,
                        padStartPx = padStartPx,
                        padEndPx = padEndPx,
                        padTopPx = padTopPx,
                        padBottomPx = padBottomPx,
                        topInsetPx = topInsetPx,
                        bottomInsetPx = bottomInsetPx,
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
                                .clip(RoundedCornerShape(Tokens.Radius.lg))
                                .background(c.raised)
                                .insetShadow(shadowOf(s.overlay).inset, RoundedCornerShape(Tokens.Radius.lg))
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
                                        .then(
                                            if (!option.testTag.isNullOrBlank()) {
                                                Modifier.testTag(option.testTag)
                                            } else {
                                                Modifier
                                            }
                                        )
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

// ------------------------------------------------------------ Combobox
// Port: components/molecules/Combobox (Combobox.module.css)

data class ComboboxOption(
    val value: String,
    val label: String,
    val description: String? = null,
    val meta: String? = null,
    val leading: (@Composable () -> Unit)? = null,
    val testTag: String? = null,
)

@Composable
fun Combobox(
    label: String,
    options: List<ComboboxOption>,
    value: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onCreate: ((String) -> Unit)? = null,
    createLabel: (@Composable (String) -> String)? = null,
    placeholder: String = stringResource(R.string.combobox_search_placeholder),
    emptyMessage: String = stringResource(R.string.combobox_empty),
    hint: String? = null,
    error: String? = null,
    disabled: Boolean = false,
    onUnmatchedChange: ((String?) -> Unit)? = null,
) {
    val c = currentColors()
    val s = currentShadows()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val isError = error != null
    val chosen = options.firstOrNull { it.value == value }
    var query by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf(false) }
    var hasFocus by remember { mutableStateOf(false) }

    // #27: seperti referensi, teks yang diketik tidak di-reset saat fokus pindah (dulu diam-diam
    // kembali ke pilihan awal). Teks kosong kembali ke pilihan; teks yang sama persis dengan label
    // dipilih; selain itu teks dibiarkan dan dilaporkan lewat onUnmatchedChange.
    fun settleQuery() {
        val text = query?.trim() ?: return
        if (text.isEmpty()) {
            query = null
            return
        }
        options.firstOrNull { it.label.equals(text, ignoreCase = true) }?.let { match ->
            onValueChange(match.value)
            query = null
        }
    }
    val unmatched = if (!hasFocus) query?.trim()?.takeIf { it.isNotEmpty() } else null
    val currentOnUnmatchedChange by rememberUpdatedState(onUnmatchedChange)
    LaunchedEffect(unmatched) { currentOnUnmatchedChange?.invoke(unmatched) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var anchorLeftPx by remember { mutableIntStateOf(0) }
    var anchorRightGapPx by remember { mutableIntStateOf(0) }

    val typed = query.orEmpty()
    val shown = remember(options, typed) {
        if (typed.isBlank()) {
            options
        } else {
            options.filter { option ->
                val haystack = if (option.description != null) {
                    "${option.label} ${option.description}"
                } else {
                    option.label
                }
                haystack.contains(typed, ignoreCase = true)
            }
        }
    }
    val trimmed = typed.trim()
    val exact = options.any { it.label.equals(trimmed, ignoreCase = true) }
    val canCreate = onCreate != null && trimmed.isNotEmpty() && !exact
    val rowCount = shown.size + if (canCreate) 1 else 0

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.iconGap),
    ) {
        Text(
            text = label,
            style = Tokens.Typography.label.merge(
                TextStyle(color = if (disabled) c.inkDisabled else c.inkSecondary),
            ),
        )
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
            Input(
                value = query ?: chosen?.label.orEmpty(),
                onValueChange = { next ->
                    query = next
                    if (!disabled) open = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        hasFocus = state.hasFocus
                        if (state.hasFocus && !disabled) {
                            open = true
                        } else if (!state.hasFocus) {
                            open = false
                            settleQuery()
                        }
                    }
                    .pointerInput(disabled) {
                        if (!disabled) {
                            awaitEachGesture {
                                awaitFirstDown(
                                    pass = PointerEventPass.Initial,
                                    requireUnconsumed = false,
                                )
                                open = true
                            }
                        }
                    },
                invalid = isError,
                enabled = !disabled,
                iconStart = { SearchGlyph(color = if (disabled) c.inkDisabled else c.inkTertiary) },
                placeholder = {
                    Text(
                        text = placeholder,
                        color = c.inkTertiary,
                        style = Tokens.Typography.body,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                contentDescription = label,
                errorMessage = error,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        when {
                            shown.isNotEmpty() -> {
                                onValueChange(shown.first().value)
                                query = null
                                open = false
                                focusManager.clearFocus()
                            }
                            canCreate -> {
                                onCreate?.invoke(trimmed)
                                query = null
                                open = false
                                focusManager.clearFocus()
                            }
                            else -> {
                                open = false
                                focusManager.clearFocus()
                            }
                        }
                    },
                ),
            )

            if (open && !disabled && anchorWidthPx > 0) {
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
                val topInsetPx = WindowInsets.statusBars.getTop(density)
                val bottomInsetPx = maxOf(
                    WindowInsets.ime.getBottom(density),
                    WindowInsets.navigationBars.getBottom(density),
                )

                Popup(
                    popupPositionProvider = BelowOrAboveAnchor(
                        anchorWidth = anchorWidthPx,
                        sideOffsetPx = sideOffsetPx,
                        collisionPaddingPx = collisionPaddingPx,
                        padStartPx = padStartPx,
                        padEndPx = padEndPx,
                        padTopPx = padTopPx,
                        padBottomPx = padBottomPx,
                        topInsetPx = topInsetPx,
                        bottomInsetPx = bottomInsetPx,
                    ),
                    onDismissRequest = { open = false },
                    properties = PopupProperties(focusable = false),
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
                    val listShape = RoundedCornerShape(Tokens.Radius.lg)
                    val itemShape = RoundedCornerShape(Tokens.Radius.md)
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
                                .dropShadow(overlayDrop, listShape)
                                .clip(listShape)
                                .background(c.raised)
                                .insetShadow(shadowOf(s.overlay).inset, listShape)
                                .padding(Tokens.Spacing.xs)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            shown.forEach { option ->
                                val selected = option.value == value
                                val itemInteraction = remember(option.value) { MutableInteractionSource() }
                                val itemPressed by itemInteraction.collectIsPressedAsState()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
                                        .then(
                                            if (!option.testTag.isNullOrBlank()) {
                                                Modifier.testTag(option.testTag)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clip(itemShape)
                                        .then(
                                            if (selected || itemPressed) {
                                                Modifier.background(
                                                    if (selected) c.accentSoft else c.controlHover,
                                                    shape = itemShape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(
                                            interactionSource = itemInteraction,
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = {
                                                onValueChange(option.value)
                                                query = null
                                                open = false
                                                focusManager.clearFocus()
                                            },
                                        )
                                        .semantics {
                                            this.selected = selected
                                        }
                                        .padding(vertical = Tokens.Spacing.sm, horizontal = Tokens.Spacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    option.leading?.let {
                                        Box(
                                            modifier = Modifier.size(Tokens.Interaction.iconSm),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CompositionLocalProvider(LocalContentColor provides c.inkSecondary) {
                                                it()
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = highlightComboboxMatch(option.label, typed, c.accentText),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = Tokens.Typography.label.merge(
                                                TextStyle(color = c.inkPrimary),
                                            ),
                                        )
                                        option.description?.let { desc ->
                                            Text(
                                                text = highlightComboboxMatch(desc, typed, c.accentText),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = Tokens.Typography.caption.merge(
                                                    TextStyle(color = c.inkTertiary),
                                                ),
                                            )
                                        }
                                    }
                                    option.meta?.let { meta ->
                                        Text(
                                            text = meta,
                                            style = Tokens.Typography.numberCaption.merge(
                                                TextStyle(color = c.inkTertiary),
                                            ),
                                        )
                                    }
                                    if (selected) {
                                        CheckIcon(color = c.accentText)
                                    }
                                }
                            }
                            if (canCreate) {
                                val createText = createLabel?.invoke(trimmed)
                                    ?: stringResource(R.string.combobox_create_format, trimmed)
                                val createInteraction = remember(trimmed) { MutableInteractionSource() }
                                val createPressed by createInteraction.collectIsPressedAsState()
                                Spacer(modifier = Modifier.height(Tokens.Spacing.xs))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(Tokens.Interaction.strokeHairline)
                                        .background(c.lineSubtle),
                                )
                                Spacer(modifier = Modifier.height(Tokens.Spacing.xs))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
                                        .clip(itemShape)
                                        .then(
                                            if (createPressed) {
                                                Modifier.background(c.controlHover, shape = itemShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(
                                            interactionSource = createInteraction,
                                            indication = null,
                                            role = Role.Button,
                                            onClick = {
                                                onCreate?.invoke(trimmed)
                                                query = null
                                                open = false
                                                focusManager.clearFocus()
                                            },
                                        )
                                        .padding(vertical = Tokens.Spacing.sm, horizontal = Tokens.Spacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PlusGlyph(color = c.accentText)
                                    Text(
                                        text = createText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = Tokens.Typography.label.merge(
                                            TextStyle(color = c.accentText),
                                        ),
                                    )
                                }
                            }
                            if (rowCount == 0) {
                                Text(
                                    text = emptyMessage,
                                    modifier = Modifier.padding(Tokens.Spacing.sm),
                                    style = Tokens.Typography.label.merge(
                                        TextStyle(color = c.inkTertiary),
                                    ),
                                )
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
// Port: components/atoms/Checkbox (Checkbox.module.css)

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
    val hovered by interaction.collectIsHoveredAsState()
    val isIndeterminate = state == CheckboxState.Indeterminate || indeterminate
    val isChecked = state == CheckboxState.On && !isIndeterminate
    val isActive = isChecked || isIndeterminate
    val toggleState = when {
        isIndeterminate -> ToggleableState.Indeterminate
        isChecked -> ToggleableState.On
        else -> ToggleableState.Off
    }

    val boxSize = Tokens.Interaction.checkboxSize
    val boxShape = RoundedCornerShape(Tokens.Radius.sm)

    val reduceMotion = rememberReduceMotion()
    val colorEasing = CubicBezierEasing(
        Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
        Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
    )
    val fastMillis = if (reduceMotion) 0 else Tokens.Motion.fastMillis
    val baseMillis = if (reduceMotion) 0 else Tokens.Motion.baseMillis

    val boxColor by animateColorAsState(
        targetValue = if (isActive) c.accent else c.sunken,
        animationSpec = tween(fastMillis, easing = colorEasing),
        label = "checkboxBoxColor",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isActive -> c.accent
            hovered && enabled -> c.inkTertiary
            else -> c.lineStrong
        },
        animationSpec = tween(fastMillis, easing = colorEasing),
        label = "checkboxBorderColor",
    )
    val shadowSpec = if (isActive) shadowOf(s.accentPressed) else shadowOf(s.well)

    val checkProgress by animateFloatAsState(
        targetValue = if (isChecked) 1f else 0f,
        animationSpec = tween(if (isChecked) baseMillis else fastMillis, easing = colorEasing),
        label = "checkboxCheckProgress",
    )
    val dashProgress by animateFloatAsState(
        targetValue = if (isIndeterminate) 1f else 0f,
        animationSpec = tween(if (isIndeterminate) baseMillis else fastMillis, easing = colorEasing),
        label = "checkboxDashProgress",
    )

    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = Tokens.Interaction.touchTargetAndroid,
                minHeight = Tokens.Interaction.touchTargetAndroid,
            )
            .hoverable(interactionSource = interaction, enabled = enabled)
            .triStateToggleable(
                state = toggleState,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .semantics { if (!enabled) disabled() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
                .size(boxSize)
                .drawBehind {
                    if (focused && enabled) {
                        val focusWidthPx = Tokens.Interaction.focusWidth.toPx()
                        val focusOffsetPx = Tokens.Interaction.focusOffset.toPx()
                        val inset = focusOffsetPx + focusWidthPx * 0.5f
                        val ringCorner = Tokens.Radius.sm.toPx() + inset
                        drawRoundRect(
                            color = c.focusRing,
                            topLeft = Offset(-inset, -inset),
                            size = Size(size.width + inset * 2f, size.height + inset * 2f),
                            cornerRadius = CornerRadius(ringCorner, ringCorner),
                            style = Stroke(width = focusWidthPx),
                        )
                    }
                }
                .dropShadow(shadowSpec.drop, boxShape)
                .clip(boxShape)
                .background(boxColor, boxShape)
                .insetShadow(
                    shadowSpec.inset,
                    boxShape,
                    insetPadding = Tokens.Interaction.strokeHairline,
                )
                .border(Tokens.Interaction.strokeHairline, borderColor, boxShape),
        ) {
            val markPx = Tokens.Interaction.checkboxMark.toPx()
            val originX = (size.width - markPx) * 0.5f
            val originY = (size.height - markPx) * 0.5f
            val scale = markPx / 24f
            val markStroke = Stroke(
                width = 3f * scale,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )

            fun drawPartialPolyline(points: List<Offset>, progress: Float) {
                if (progress <= 0f || points.size < 2) return
                var total = 0f
                for (i in 0 until points.lastIndex) {
                    val a = points[i]
                    val b = points[i + 1]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    total += sqrt(dx * dx + dy * dy)
                }
                val drawn = total * progress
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
                    style = markStroke,
                )
            }

            if (checkProgress > 0f) {
                drawPartialPolyline(
                    points = listOf(
                        Offset(originX + 5f * scale, originY + 13f * scale),
                        Offset(originX + 9f * scale, originY + 17f * scale),
                        Offset(originX + 19f * scale, originY + 7f * scale),
                    ),
                    progress = checkProgress,
                )
            }
            if (dashProgress > 0f) {
                drawPartialPolyline(
                    points = listOf(
                        Offset(originX + 6f * scale, originY + 12f * scale),
                        Offset(originX + 18f * scale, originY + 12f * scale),
                    ),
                    progress = dashProgress,
                )
            }
        }
    }
}

// ------------------------------------------------------------ Switch
// Port: components/atoms/Switch (Switch.module.css)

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
    val baseMillis = if (reduceMotion) 0 else Tokens.Motion.baseMillis
    val stretchDelayMillis = if (reduceMotion) 0 else Tokens.Motion.stretchMillis
    // The leading edge travels immediately with the base duration; the trailing
    // edge starts after stretchDelayMillis so the thumb elongates while moving
    // and settles back without overshoot (CSS: base / base + stretch delay).
    val lead by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = baseMillis, easing = colorEasing),
        label = "switchThumbLead",
    )
    val trail by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(
            durationMillis = baseMillis,
            delayMillis = stretchDelayMillis,
            easing = colorEasing,
        ),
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
    val thumbSize = (contentWidth - thumbLeft - thumbRight)
        .coerceAtLeast(Tokens.Interaction.switchThumbWidth)

    val trackColor by animateColorAsState(
        targetValue = if (checked) c.accent else c.sunken,
        animationSpec = tween(baseMillis, easing = colorEasing),
        label = "switchTrackColor",
    )
    val trackBorderColor by animateColorAsState(
        targetValue = if (checked) c.accent else c.lineStrong,
        animationSpec = tween(baseMillis, easing = colorEasing),
        label = "switchTrackBorderColor",
    )
    val trackShadow = if (checked) shadowOf(s.accentPressed) else shadowOf(s.well)
    val thumbShadow = shadowOf(s.thumb)
    val trackShape = RoundedCornerShape(Tokens.Radius.pill)

    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = Tokens.Interaction.touchTargetAndroid,
                minHeight = Tokens.Interaction.touchTargetAndroid,
            )
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interaction,
                indication = null,
                onValueChange = onCheckedChange,
            )
            .semantics { if (!enabled) disabled() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
                .size(width = trackWidth, height = trackHeight)
                .drawBehind {
                    if (focused && enabled) {
                        val focusWidthPx = Tokens.Interaction.focusWidth.toPx()
                        val focusOffsetPx = Tokens.Interaction.focusOffset.toPx()
                        val focusInset = focusOffsetPx + focusWidthPx * 0.5f
                        val ringRadius = (size.height + focusInset * 2f) * 0.5f
                        drawRoundRect(
                            color = c.focusRing,
                            topLeft = Offset(-focusInset, -focusInset),
                            size = Size(size.width + focusInset * 2f, size.height + focusInset * 2f),
                            cornerRadius = CornerRadius(ringRadius, ringRadius),
                            style = Stroke(width = focusWidthPx),
                        )
                    }
                }
                .dropShadow(trackShadow.drop, trackShape)
                .clip(trackShape)
                .background(trackColor, trackShape)
                .insetShadow(
                    trackShadow.inset,
                    trackShape,
                    insetPadding = Tokens.Interaction.strokeHairline,
                )
                .border(Tokens.Interaction.strokeHairline, trackBorderColor, trackShape)
                .padding(Tokens.Interaction.strokeHairline),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .padding(start = thumbLeft)
                    .width(thumbSize)
                    .height(thumbHeight)
                    .dropShadow(thumbShadow.drop, trackShape)
                    .clip(trackShape)
                    .background(c.thumb, trackShape)
                    .insetShadow(thumbShadow.inset, trackShape),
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
    private val topInsetPx: Int = 0,
    private val bottomInsetPx: Int = 0,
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

        val effectiveTop = topInsetPx + collisionPaddingPx
        val effectiveBottom = (windowSize.height - bottomInsetPx - collisionPaddingPx).coerceAtLeast(effectiveTop)
        val spaceBelow = (effectiveBottom - (anchorBounds.bottom + sideOffsetPx)).coerceAtLeast(0)
        val spaceAbove = (anchorBounds.top - sideOffsetPx - effectiveTop).coerceAtLeast(0)
        val rawVisualTop = when {
            visualHeight <= spaceBelow -> anchorBounds.bottom + sideOffsetPx
            visualHeight <= spaceAbove -> anchorBounds.top - sideOffsetPx - visualHeight
            spaceAbove > spaceBelow -> anchorBounds.top - sideOffsetPx - visualHeight
            else -> anchorBounds.bottom + sideOffsetPx
        }
        val maxVisualTop = (effectiveBottom - visualHeight).coerceAtLeast(effectiveTop)
        val visualTop = rawVisualTop.coerceIn(effectiveTop, maxVisualTop)
        val y = (visualTop - padTopPx).coerceAtLeast(0)
        return IntOffset(x, y)
    }
}

// ------------------------------------------------------------ Dialog primitives
// Port: components/atoms/Dialog (Dialog.module.css)

internal fun configureModalDialogWindow(window: Window?) {
    if (window == null) return
    window.setDimAmount(0f)
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.setLayout(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
    )
    window.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
    @Suppress("DEPRECATION")
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    window.decorView.requestApplyInsets()
}

@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    description: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    children: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    PlatformDialog(
        onDismissRequest = onDismissRequest,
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
        DialogModalOverlay(
            onDismissRequest = onDismissRequest,
            title = title,
            description = description,
            footer = footer,
            children = children,
            modifier = modifier,
        )
    }
}

@Composable
private fun DialogModalOverlay(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    description: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    children: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    previewSettled: Boolean = false,
) {
    val c = currentColors()
    val s = currentShadows()
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(Tokens.Radius.xl)
    val reduceMotion = rememberReduceMotion()
    // Arrive: scrim fade-in and 8dp rise, no scale (CSS Dialog.module.css .scrim/.dialog).
    val arrive = remember { Animatable(if (reduceMotion || previewSettled) 1f else 0f) }
    LaunchedEffect(Unit) {
        arrive.animateTo(
            targetValue = 1f,
            animationSpec = tween<Float>(
                durationMillis = if (reduceMotion || previewSettled) 0 else Tokens.Motion.slowMillis,
                easing = CubicBezierEasing(
                    Tokens.Motion.standard.x1, Tokens.Motion.standard.y1,
                    Tokens.Motion.standard.x2, Tokens.Motion.standard.y2,
                ),
            ),
        )
    }
    val risePx = with(LocalDensity.current) { Tokens.Motion.rise.toPx() }
    val dialogShadow = shadowOf(s.dialog)

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim full-bleed
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.scrim.copy(alpha = c.scrim.alpha * arrive.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                ),
        )
        // Inset-aware positioning container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .imePadding()
                .padding(Tokens.Spacing.lg),
            contentAlignment = Alignment.Center,
        ) {
            // Dialog container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = Tokens.Interaction.dialogWidth)
                    .graphicsLayer {
                        alpha = arrive.value
                        translationY = (1f - arrive.value) * risePx
                    }
                    .dropShadow(dialogShadow.drop, shape)
                    .clip(shape)
                    .background(c.raised, shape)
                    .insetShadow(dialogShadow.inset, shape)
                    .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
                contentAlignment = Alignment.TopCenter,
            ) {
                CompositionLocalProvider(LocalFieldSurfaceRaised provides true) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        title?.invoke()
                        description?.invoke()
                        children?.let { content ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                            ) {
                                content()
                            }
                        }
                        footer?.invoke()
                    }
                }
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
        modifier = modifier.fillMaxWidth(),
    ) {
        // Head
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (children == null) {
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    },
                )
                .padding(
                    start = Tokens.Spacing.card,
                    top = Tokens.Spacing.card,
                    end = Tokens.Spacing.card,
                    bottom = if (children == null && footer == null) Tokens.Spacing.card else Tokens.Spacing.sm,
                ),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.iconGap),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = Tokens.Spacing.card,
                        top = Tokens.Spacing.sm,
                        end = Tokens.Spacing.card,
                        bottom = Tokens.Spacing.card,
                    ),
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides c.inkSecondary,
                    LocalTextStyle provides Tokens.Typography.body,
                ) {
                    it()
                }
            }
        }
        if (children == null && footer != null) {
            Spacer(modifier = Modifier.height(Tokens.Spacing.md))
        }
        // Foot
        footer?.let {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.background)
                    .drawWithContent {
                        drawContent()
                        drawLine(
                            color = c.lineSubtle,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = Tokens.Interaction.strokeHairline.toPx(),
                        )
                    }
                    .padding(horizontal = Tokens.Spacing.card, vertical = Tokens.Spacing.md),
            ) {
                it()
            }
        }
    }
}

// Port: components/molecules/ConfirmDialog (ConfirmDialog.tsx)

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
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { cancelFocusRequester.requestFocus() }
    }
    Dialog(
        onDismissRequest = onDismiss,
        children = {
            DialogContent(
                title = title,
                description = description,
                footer = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            variant = ButtonVariant.Ghost,
                            onClick = onDismiss,
                            enabled = enabled,
                            modifier = Modifier.focusRequester(cancelFocusRequester),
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
internal fun CheckIcon(color: Color) {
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

@Composable
private fun SearchGlyph(color: Color) {
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(width = 1.75f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = color,
            radius = 6.5f * sx,
            center = Offset(10.5f * sx, 10.5f * sy),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(15.2f * sx, 15.2f * sy),
            end = Offset(20f * sx, 20f * sy),
            strokeWidth = 1.75f * sx,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun PlusGlyph(color: Color) {
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        drawLine(
            color = color,
            start = Offset(6f * sx, 12f * sy),
            end = Offset(18f * sx, 12f * sy),
            strokeWidth = 2f * sx,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(12f * sx, 6f * sy),
            end = Offset(12f * sx, 18f * sy),
            strokeWidth = 2f * sx,
            cap = StrokeCap.Round,
        )
    }
}

private fun highlightComboboxMatch(text: String, query: String, accentColor: Color): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val at = text.indexOf(query, ignoreCase = true)
    if (at < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text.substring(0, at))
        pushStyle(
            SpanStyle(
                color = accentColor,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
            ),
        )
        append(text.substring(at, at + query.length))
        pop()
        append(text.substring(at + query.length))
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

@Preview(name = "State (TextFieldState)", showBackground = true)
@Composable
private fun InputStateLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Input(state = rememberTextFieldState(), placeholder = { Text("Client name") })
            Input(state = rememberTextFieldState("Kedai Lentera"))
        }
    }
}

@Preview(name = "State (TextFieldState) gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InputStateDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Input(state = rememberTextFieldState(), placeholder = { Text("Client name") })
            Input(state = rememberTextFieldState("Kedai Lentera"))
        }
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

// ------------------------------------------------------------ Preview (Sesi 4e — Checkbox)

@Composable
private fun CheckboxPreviewBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .background(currentColors().background)
            .padding(Tokens.Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Preview(name = "Unchecked", showBackground = true)
@Composable
private fun CheckboxUncheckedLight() {
    RuviiaTheme(darkTheme = false) {
        CheckboxPreviewBox { Checkbox(checked = false, onCheckedChange = {}) }
    }
}

@Preview(name = "Unchecked gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CheckboxUncheckedDark() {
    RuviiaTheme(darkTheme = true) {
        CheckboxPreviewBox { Checkbox(checked = false, onCheckedChange = {}) }
    }
}

@Preview(name = "Checked", showBackground = true)
@Composable
private fun CheckboxCheckedLight() {
    RuviiaTheme(darkTheme = false) {
        CheckboxPreviewBox { Checkbox(checked = true, onCheckedChange = {}) }
    }
}

@Preview(name = "Checked gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CheckboxCheckedDark() {
    RuviiaTheme(darkTheme = true) {
        CheckboxPreviewBox { Checkbox(checked = true, onCheckedChange = {}) }
    }
}

@Preview(name = "Indeterminate", showBackground = true)
@Composable
private fun CheckboxIndeterminateLight() {
    RuviiaTheme(darkTheme = false) {
        CheckboxPreviewBox { TriStateCheckbox(state = CheckboxState.Indeterminate, onClick = {}) }
    }
}

@Preview(name = "Indeterminate gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CheckboxIndeterminateDark() {
    RuviiaTheme(darkTheme = true) {
        CheckboxPreviewBox { TriStateCheckbox(state = CheckboxState.Indeterminate, onClick = {}) }
    }
}

@Preview(name = "Disabled", showBackground = true)
@Composable
private fun CheckboxDisabledLight() {
    RuviiaTheme(darkTheme = false) {
        CheckboxPreviewBox { Checkbox(checked = false, onCheckedChange = {}, enabled = false) }
    }
}

@Preview(name = "Disabled gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CheckboxDisabledDark() {
    RuviiaTheme(darkTheme = true) {
        CheckboxPreviewBox { Checkbox(checked = false, onCheckedChange = {}, enabled = false) }
    }
}

@Preview(name = "DisabledChecked", showBackground = true)
@Composable
private fun CheckboxDisabledCheckedLight() {
    RuviiaTheme(darkTheme = false) {
        CheckboxPreviewBox { Checkbox(checked = true, onCheckedChange = {}, enabled = false) }
    }
}

@Preview(name = "DisabledChecked gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CheckboxDisabledCheckedDark() {
    RuviiaTheme(darkTheme = true) {
        CheckboxPreviewBox { Checkbox(checked = true, onCheckedChange = {}, enabled = false) }
    }
}

@Preview(name = "WithLabel", showBackground = true)
@Composable
private fun CheckboxWithLabelLight() {
    RuviiaTheme(darkTheme = false) {
        CheckboxPreviewBox {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = false, onCheckedChange = {})
                Text(
                    text = "Only empty fields",
                    style = Tokens.Typography.body,
                    color = currentColors().inkPrimary,
                )
            }
        }
    }
}

@Preview(name = "WithLabel gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CheckboxWithLabelDark() {
    RuviiaTheme(darkTheme = true) {
        CheckboxPreviewBox {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = false, onCheckedChange = {})
                Text(
                    text = "Only empty fields",
                    style = Tokens.Typography.body,
                    color = currentColors().inkPrimary,
                )
            }
        }
    }
}

// ------------------------------------------------------------ Preview (Sesi 4f — Switch)

@Composable
private fun SwitchPreviewBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .background(currentColors().background)
            .padding(Tokens.Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Preview(name = "Off", showBackground = true)
@Composable
private fun SwitchOffLight() {
    RuviiaTheme(darkTheme = false) {
        SwitchPreviewBox { Switch(checked = false, onCheckedChange = {}) }
    }
}

@Preview(name = "Off gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwitchOffDark() {
    RuviiaTheme(darkTheme = true) {
        SwitchPreviewBox { Switch(checked = false, onCheckedChange = {}) }
    }
}

@Preview(name = "On", showBackground = true)
@Composable
private fun SwitchOnLight() {
    RuviiaTheme(darkTheme = false) {
        SwitchPreviewBox { Switch(checked = true, onCheckedChange = {}) }
    }
}

@Preview(name = "On gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwitchOnDark() {
    RuviiaTheme(darkTheme = true) {
        SwitchPreviewBox { Switch(checked = true, onCheckedChange = {}) }
    }
}

@Preview(name = "Disabled", showBackground = true)
@Composable
private fun SwitchDisabledLight() {
    RuviiaTheme(darkTheme = false) {
        SwitchPreviewBox { Switch(checked = true, onCheckedChange = {}, enabled = false) }
    }
}

@Preview(name = "Disabled gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwitchDisabledDark() {
    RuviiaTheme(darkTheme = true) {
        SwitchPreviewBox { Switch(checked = true, onCheckedChange = {}, enabled = false) }
    }
}

@Preview(name = "WithLabel", showBackground = true)
@Composable
private fun SwitchWithLabelLight() {
    RuviiaTheme(darkTheme = false) {
        SwitchPreviewBox {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(checked = true, onCheckedChange = {})
                Text(
                    text = "Contact form",
                    style = Tokens.Typography.body,
                    color = currentColors().inkPrimary,
                )
            }
        }
    }
}

@Preview(name = "WithLabel gelap", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwitchWithLabelDark() {
    RuviiaTheme(darkTheme = true) {
        SwitchPreviewBox {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(checked = true, onCheckedChange = {})
                Text(
                    text = "Contact form",
                    style = Tokens.Typography.body,
                    color = currentColors().inkPrimary,
                )
            }
        }
    }
}

// ------------------------------------------------------------ Preview (Sesi 4g — Dialog & ConfirmDialog)

@Composable
private fun DialogPreviewFrame(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(currentColors().canvas),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun TrashPreviewIcon() {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(Tokens.Interaction.iconSm)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val body = Path().apply {
            moveTo(20f * sx, 9f * sy)
            lineTo(18.005f * sx, 20.3463f * sy)
            cubicTo(17.8369f * sx, 21.3026f * sy, 17.0062f * sx, 22f * sy, 16.0353f * sx, 22f * sy)
            lineTo(7.96474f * sx, 22f * sy)
            cubicTo(6.99379f * sx, 22f * sy, 6.1631f * sx, 21.3026f * sy, 5.99496f * sx, 20.3463f * sy)
            lineTo(4f * sx, 9f * sy)
        }
        val lid = Path().apply {
            moveTo(3f * sx, 6f * sy)
            lineTo(21f * sx, 6f * sy)
            moveTo(8.625f * sx, 6f * sy)
            lineTo(8.625f * sx, 4f * sy)
            cubicTo(8.625f * sx, 2.89543f * sy, 9.52043f * sx, 2f * sy, 10.625f * sx, 2f * sy)
            lineTo(13.375f * sx, 2f * sy)
            cubicTo(14.4796f * sx, 2f * sy, 15.375f * sx, 2.89543f * sx, 15.375f * sx, 4f * sy)
            lineTo(15.375f * sx, 6f * sy)
        }
        val stroke = Stroke(width = 1.5f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(path = body, color = color, style = stroke)
        drawPath(path = lid, color = color, style = stroke)
    }
}

@Composable
private fun DialogConfirmPreviewContent(
    title: String = "Delete Kedai Lentera?",
    description: String = "Their 4 projects and 12 quotes and invoices are deleted with them. This cannot be undone.",
    confirmLabel: String = "Delete client",
    confirmIcon: (@Composable () -> Unit)? = null,
) {
    DialogModalOverlay(
        onDismissRequest = {},
        previewSettled = true,
        children = {
            DialogContent(
                title = title,
                description = description,
                footer = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(variant = ButtonVariant.Ghost, onClick = {}) { Text("Cancel") }
                        Button(
                            variant = ButtonVariant.Danger,
                            onClick = {},
                            iconStart = confirmIcon,
                        ) { Text(confirmLabel) }
                    }
                },
            )
        },
    )
}

@Preview(name = "Confirm", showBackground = true, widthDp = 412, heightDp = 360)
@Composable
private fun DialogConfirmLight() {
    RuviiaTheme(darkTheme = false) {
        DialogPreviewFrame {
            Button(variant = ButtonVariant.Danger, onClick = {}) { Text("Delete client") }
        }
    }
}

@Preview(name = "Confirm gelap", showBackground = true, widthDp = 412, heightDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DialogConfirmDark() {
    RuviiaTheme(darkTheme = true) {
        DialogPreviewFrame {
            Button(variant = ButtonVariant.Danger, onClick = {}) { Text("Delete client") }
        }
    }
}

@Preview(name = "Open", showBackground = true, widthDp = 412, heightDp = 360)
@Composable
private fun DialogOpenLight() {
    RuviiaTheme(darkTheme = false) {
        DialogPreviewFrame { DialogConfirmPreviewContent() }
    }
}

@Preview(name = "Open gelap", showBackground = true, widthDp = 412, heightDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DialogOpenDark() {
    RuviiaTheme(darkTheme = true) {
        DialogPreviewFrame { DialogConfirmPreviewContent() }
    }
}

@Preview(name = "WithBody", showBackground = true, widthDp = 412, heightDp = 360)
@Composable
private fun DialogWithBodyLight() {
    RuviiaTheme(darkTheme = false) {
        DialogPreviewFrame {
            DialogModalOverlay(
                onDismissRequest = {},
                previewSettled = true,
                children = {
                    DialogContent(
                        title = "Rename page",
                        children = {
                            Text(
                                text = "The address changes with it: arunika.eryzee.cloud/about-us",
                                style = Tokens.Typography.body,
                                color = currentColors().inkSecondary,
                            )
                        },
                        footer = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(variant = ButtonVariant.Ghost, onClick = {}) { Text("Cancel") }
                                Button(variant = ButtonVariant.Primary, onClick = {}) { Text("Save name") }
                            }
                        },
                    )
                },
            )
        }
    }
}

@Preview(name = "WithBody gelap", showBackground = true, widthDp = 412, heightDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DialogWithBodyDark() {
    RuviiaTheme(darkTheme = true) {
        DialogPreviewFrame {
            DialogModalOverlay(
                onDismissRequest = {},
                previewSettled = true,
                children = {
                    DialogContent(
                        title = "Rename page",
                        children = {
                            Text(
                                text = "The address changes with it: arunika.eryzee.cloud/about-us",
                                style = Tokens.Typography.body,
                                color = currentColors().inkSecondary,
                            )
                        },
                        footer = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(variant = ButtonVariant.Ghost, onClick = {}) { Text("Cancel") }
                                Button(variant = ButtonVariant.Primary, onClick = {}) { Text("Save name") }
                            }
                        },
                    )
                },
            )
        }
    }
}

@Preview(name = "Danger", showBackground = true, widthDp = 412, heightDp = 360)
@Composable
private fun ConfirmDialogDangerLight() {
    RuviiaTheme(darkTheme = false) {
        DialogPreviewFrame {
            DialogConfirmPreviewContent(
                title = "Delete invoice INV-2026-0146?",
                description = "It has not been sent yet. This cannot be undone.",
                confirmLabel = "Delete invoice",
                confirmIcon = { TrashPreviewIcon() },
            )
        }
    }
}

@Preview(name = "Danger gelap", showBackground = true, widthDp = 412, heightDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ConfirmDialogDangerDark() {
    RuviiaTheme(darkTheme = true) {
        DialogPreviewFrame {
            DialogConfirmPreviewContent(
                title = "Delete invoice INV-2026-0146?",
                description = "It has not been sent yet. This cannot be undone.",
                confirmLabel = "Delete invoice",
                confirmIcon = { TrashPreviewIcon() },
            )
        }
    }
}

@Preview(name = "SentNotOpened", showBackground = true, widthDp = 412, heightDp = 360)
@Composable
private fun ConfirmDialogSentNotOpenedLight() {
    RuviiaTheme(darkTheme = false) {
        DialogPreviewFrame {
            DialogConfirmPreviewContent(
                title = "Delete invoice INV-2026-0139?",
                description = "Bima has not opened it yet. The link you sent stops working, and it leaves your list. This cannot be undone.",
                confirmLabel = "Delete invoice",
                confirmIcon = { TrashPreviewIcon() },
            )
        }
    }
}

@Preview(name = "SentNotOpened gelap", showBackground = true, widthDp = 412, heightDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ConfirmDialogSentNotOpenedDark() {
    RuviiaTheme(darkTheme = true) {
        DialogPreviewFrame {
            DialogConfirmPreviewContent(
                title = "Delete invoice INV-2026-0139?",
                description = "Bima has not opened it yet. The link you sent stops working, and it leaves your list. This cannot be undone.",
                confirmLabel = "Delete invoice",
                confirmIcon = { TrashPreviewIcon() },
            )
        }
    }
}

// ------------------------------------------------------------ Preview (Combobox)

private fun previewComboboxOptions(): List<ComboboxOption> = listOf(
    ComboboxOption("dewi", "Dewi Lestari", "Kedai Lentera", "4 projects"),
    ComboboxOption("marcus", "Marcus Lee", "Tidepool Tea", "1 project"),
    ComboboxOption("sari", "Sari Wulandari", "Arunika Supply", "2 projects"),
)

@Preview(name = "Combobox Default", showBackground = true, widthDp = 360)
@Composable
private fun ComboboxDefaultLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = null,
                onValueChange = {},
                placeholder = "Search clients",
            )
        }
    }
}

@Preview(name = "Combobox Default gelap", showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComboboxDefaultDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = null,
                onValueChange = {},
                placeholder = "Search clients",
            )
        }
    }
}

@Preview(name = "Combobox WithValue", showBackground = true, widthDp = 360)
@Composable
private fun ComboboxWithValueLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = "sari",
                onValueChange = {},
                placeholder = "Search clients",
            )
        }
    }
}

@Preview(name = "Combobox WithValue gelap", showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComboboxWithValueDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = "sari",
                onValueChange = {},
                placeholder = "Search clients",
            )
        }
    }
}

@Preview(name = "Combobox WithCreate", showBackground = true, widthDp = 360)
@Composable
private fun ComboboxWithCreateLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = null,
                onValueChange = {},
                onCreate = {},
                placeholder = "Search clients",
            )
        }
    }
}

@Preview(name = "Combobox WithCreate gelap", showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComboboxWithCreateDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = null,
                onValueChange = {},
                onCreate = {},
                placeholder = "Search clients",
            )
        }
    }
}

@Preview(name = "Combobox Invalid", showBackground = true, widthDp = 360)
@Composable
private fun ComboboxInvalidLight() {
    RuviiaTheme(darkTheme = false) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = null,
                onValueChange = {},
                placeholder = "Search clients",
                error = "Choose a client for this quote.",
            )
        }
    }
}

@Preview(name = "Combobox Invalid gelap", showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComboboxInvalidDark() {
    RuviiaTheme(darkTheme = true) {
        ButtonPreviewColumn {
            Combobox(
                label = "Client",
                options = previewComboboxOptions(),
                value = null,
                onValueChange = {},
                placeholder = "Search clients",
                error = "Choose a client for this quote.",
            )
        }
    }
}
