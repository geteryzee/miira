package com.eryzee.ruviia.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.onGloballyPositioned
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.eryzee.ruviia.R
import com.eryzee.ruviia.theme.ShadowLayer
import com.eryzee.ruviia.theme.Tokens
import com.eryzee.ruviia.theme.currentColors
import com.eryzee.ruviia.theme.currentShadows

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

    val background = when {
        !enabled -> c.field
        ButtonVariant.Danger == variant -> c.danger
        ButtonVariant.Primary == variant && pressed -> Tokens.Colors.Dark.accentPressed
        ButtonVariant.Primary == variant && hovered -> Tokens.Colors.Dark.accentHover
        ButtonVariant.Primary == variant -> c.primary
        ButtonVariant.Secondary == variant && pressed -> c.controlPressed
        ButtonVariant.Secondary == variant && hovered -> c.controlHover
        ButtonVariant.Secondary == variant -> c.controlFace
        ButtonVariant.Ghost == variant && pressed -> c.controlPressed
        ButtonVariant.Ghost == variant && hovered -> c.controlHover
        else -> Color.Transparent
    }
    val foreground = when {
        !enabled -> c.inkDisabled
        ButtonVariant.Danger == variant -> c.onDanger
        ButtonVariant.Primary == variant -> c.onPrimary
        ButtonVariant.Ghost == variant -> c.inkSecondary
        else -> c.onSurface
    }
    val borderColor = when {
        !enabled -> Color.Transparent
        ButtonVariant.Secondary == variant -> c.lineSubtle
        else -> Color.Transparent
    }
    val shadowSpec = when {
        !enabled -> shadowOf(emptyList())
        ButtonVariant.Danger == variant -> shadowOf(s.control)
        ButtonVariant.Primary == variant -> shadowOf(s.accent)
        ButtonVariant.Secondary == variant ->
            if (pressed) shadowOf(s.controlPressed)
            else if (hovered) shadowOf(s.controlHover)
            else shadowOf(s.control)
        variant == ButtonVariant.Ghost -> shadowOf(emptyList())
        else -> shadowOf(emptyList())
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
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
                .dropShadow(shadowSpec.drop, buttonShape)
                .insetShadow(shadowSpec.inset, buttonShape)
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

    val textColor = if (enabled) c.onSurface else c.inkDisabled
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
                    cursorBrush = SolidColor(c.primary),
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

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid),
    ) {
        val wellSpec = shadowOf(s.well)
        val controlSpec = shadowOf(s.control)
        if (orientation == Orientation.Horizontal) {
            Row(
                modifier = Modifier
                    .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
                    .heightIn(min = controlHeight)
                    .dropShadow(wellSpec.drop, trayShape)
                    .insetShadow(wellSpec.inset, trayShape)
                    .clip(trayShape)
                    .background(c.sunken)
                    .padding(Tokens.Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEachIndexed { index, option ->
                    val selected = option.value == value
                    val itemInteraction = remember(option.value) { MutableInteractionSource() }
                    val itemPressed by itemInteraction.collectIsPressedAsState()
                    val targetColor = when {
                        selected -> c.raised
                        itemPressed -> c.controlHover
                        else -> Color.Transparent
                    }
                    val itemColor = targetColor
                    Box(
                        modifier = Modifier
                            .then(if (orientation == Orientation.Vertical) Modifier else Modifier.weight(1f))
                            .defaultMinSize(minHeight = Tokens.Interaction.touchTargetAndroid)
                            .heightIn(min = controlHeight)
                            .then(if (selected) Modifier.dropShadow(controlSpec.drop, itemShape) else Modifier)
                            .then(if (selected) Modifier.insetShadow(controlSpec.inset, itemShape) else Modifier)
                            .clip(itemShape)
                            .background(itemColor)
                            .padding(horizontal = itemPadding)
                            .selectable(
                                selected = selected,
                                enabled = option.enabled,
                                role = Role.RadioButton,
                                interactionSource = itemInteraction,
                                indication = null,
                                onClick = { if (option.enabled) onValueChange(option.value) },
                            )
                            .semantics {
                                this.selected = selected
                                if (!option.enabled) disabled()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        option.icon?.let {
                            Box(
                                modifier = Modifier.size(Tokens.Interaction.iconSm),
                                contentAlignment = Alignment.Center,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides if (selected) c.onSurface else c.inkSecondary) {
                                    it()
                                }
                            }
                        }
                        if (!iconOnly) {
                            Text(
                                text = option.label,
                                style = Tokens.Typography.label.merge(
                                    TextStyle(color = when {
                                        !option.enabled -> c.inkDisabled
                                        selected -> c.onSurface
                                        else -> c.inkSecondary
                                    }),
                                ),
                            )
                        }
                        option.count?.let { count ->
                            Text(
                                text = count.toString(),
                                style = Tokens.Typography.caption.merge(
                                    TextStyle(color = if (selected) c.inkSecondary else c.inkTertiary),
                                ),
                            )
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
                                CompositionLocalProvider(LocalContentColor provides if (selected) c.onSurface else c.inkSecondary) {
                                    it()
                                }
                            }
                        }
                        if (!iconOnly) {
                            Text(
                                text = option.label,
                                style = Tokens.Typography.label.merge(
                                    TextStyle(color = if (selected) c.onSurface else c.inkSecondary),
                                ),
                            )
                        }
                    }
                }
            }
        }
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
                    color = if (disabled) c.inkDisabled else c.onSurface,
                    style = Tokens.Typography.body.merge(
                        TextStyle(color = if (disabled) c.inkDisabled else c.onSurface),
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
                                            TextStyle(color = if (option.disabled) c.inkDisabled else c.onSurface),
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

    val boxColor = when {
        !enabled -> Color.Transparent
        checked -> c.primary
        else -> Color.Transparent
    }
    val borderColor = when {
        !enabled -> c.inkDisabled
        focused -> c.inkTertiary
        checked -> c.primary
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
            if (checked && enabled) {
                val markColor = c.onPrimary
                val path = Path().apply {
                    if (isIndeterminate) {
                        moveTo(size.width * 0.28f, size.height * 0.5f)
                        lineTo(size.width * 0.72f, size.height * 0.5f)
                    } else {
                        moveTo(size.width * 0.22f, size.height * 0.52f)
                        lineTo(size.width * 0.43f, size.height * 0.72f)
                        lineTo(size.width * 0.78f, size.height * 0.3f)
                    }
                }
                drawPath(
                    path = path,
                    color = markColor,
                    style = Stroke(width = stroke.toPx() * 2f, cap = StrokeCap.Round),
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
    val progress by remember { mutableStateOf(if (checked) 1f else 0f) }

    val trackWidth = Tokens.Interaction.switchWidth
    val trackHeight = Tokens.Interaction.switchTrackHeight
    val thumbWidth = Tokens.Interaction.switchThumbWidth
    val thumbHeight = Tokens.Interaction.switchThumbHeight
    val inset = Tokens.Interaction.switchInset
    val travel = Tokens.Interaction.switchTravel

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
        val trackColor = when {
            !enabled -> c.surfaceVariant
            checked -> c.primary
            else -> c.sunken
        }
        val trackBorderColor = when {
            !enabled -> c.lineSubtle
            checked -> c.primary
            else -> c.lineStrong
        }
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
            contentAlignment = Alignment.Center,
        ) {}

        val thumbOffset = (travel - inset * 2 - thumbWidth) * progress
        Box(
            modifier = Modifier
                .padding(start = inset + thumbOffset)
                .size(width = thumbWidth, height = thumbHeight)
                .dropShadow(shadowOf(s.thumb).drop, RoundedCornerShape(Tokens.Radius.pill))
                .insetShadow(shadowOf(s.thumb).inset, RoundedCornerShape(Tokens.Radius.pill))
                .clip(RoundedCornerShape(Tokens.Radius.pill))
                .background(if (enabled) c.thumb else c.surface),
            contentAlignment = Alignment.Center,
        ) {}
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
                    TextStyle(color = c.onSurface),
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
    Canvas(
        modifier = Modifier
            .size(Tokens.Interaction.iconSm)
            .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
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
