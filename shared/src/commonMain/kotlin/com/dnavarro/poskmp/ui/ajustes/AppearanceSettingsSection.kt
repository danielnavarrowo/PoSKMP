package com.dnavarro.poskmp.ui.ajustes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.dnavarro.poskmp.theme.DEFAULT_DARK_MODE_START_MINUTES
import com.dnavarro.poskmp.theme.DEFAULT_LIGHT_MODE_START_MINUTES
import com.dnavarro.poskmp.theme.DarkModeConfig
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.formatMinutesOfDay12h
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.util.AdaptiveBreakpoints
import com.dnavarro.poskmp.util.connectedToggleButtonShapes
import com.dnavarro.poskmp.util.isDynamicColorSupported
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.accept_button
import poskmp.shared.generated.resources.add
import poskmp.shared.generated.resources.amoled_mode_subtitle
import poskmp.shared.generated.resources.amoled_mode_title
import poskmp.shared.generated.resources.app_scale_subtitle
import poskmp.shared.generated.resources.app_scale_title
import poskmp.shared.generated.resources.cancel
import poskmp.shared.generated.resources.check
import poskmp.shared.generated.resources.color_contrast_default
import poskmp.shared.generated.resources.color_contrast_high
import poskmp.shared.generated.resources.color_contrast_medium
import poskmp.shared.generated.resources.color_contrast_reduced
import poskmp.shared.generated.resources.color_contrast_subtitle
import poskmp.shared.generated.resources.color_contrast_title
import poskmp.shared.generated.resources.dark_mode
import poskmp.shared.generated.resources.dark_mode_off
import poskmp.shared.generated.resources.dark_mode_on
import poskmp.shared.generated.resources.dark_mode_schedule
import poskmp.shared.generated.resources.dark_mode_schedule_dark_start
import poskmp.shared.generated.resources.dark_mode_schedule_light_start
import poskmp.shared.generated.resources.dark_mode_subtitle
import poskmp.shared.generated.resources.dark_mode_system
import poskmp.shared.generated.resources.dark_mode_title
import poskmp.shared.generated.resources.dynamic_color_subtitle
import poskmp.shared.generated.resources.dynamic_color_title
import poskmp.shared.generated.resources.edit
import poskmp.shared.generated.resources.info
import poskmp.shared.generated.resources.light_mode
import poskmp.shared.generated.resources.palette_style_content
import poskmp.shared.generated.resources.palette_style_content_desc
import poskmp.shared.generated.resources.palette_style_expressive
import poskmp.shared.generated.resources.palette_style_expressive_desc
import poskmp.shared.generated.resources.palette_style_fidelity
import poskmp.shared.generated.resources.palette_style_fidelity_desc
import poskmp.shared.generated.resources.palette_style_fruit_salad
import poskmp.shared.generated.resources.palette_style_fruit_salad_desc
import poskmp.shared.generated.resources.palette_style_monochrome
import poskmp.shared.generated.resources.palette_style_monochrome_desc
import poskmp.shared.generated.resources.palette_style_neutral
import poskmp.shared.generated.resources.palette_style_neutral_desc
import poskmp.shared.generated.resources.palette_style_rainbow
import poskmp.shared.generated.resources.palette_style_rainbow_desc
import poskmp.shared.generated.resources.palette_style_subtitle
import poskmp.shared.generated.resources.palette_style_title
import poskmp.shared.generated.resources.palette_style_tonal_spot
import poskmp.shared.generated.resources.palette_style_tonal_spot_desc
import poskmp.shared.generated.resources.palette_style_vibrant
import poskmp.shared.generated.resources.palette_style_vibrant_desc
import poskmp.shared.generated.resources.remove
import poskmp.shared.generated.resources.reset_scale_button
import poskmp.shared.generated.resources.schedule
import poskmp.shared.generated.resources.seed_color_subtitle
import poskmp.shared.generated.resources.seed_color_title
import poskmp.shared.generated.resources.star
import poskmp.shared.generated.resources.time_picker_select_dark_start_title
import poskmp.shared.generated.resources.time_picker_select_light_start_title
import poskmp.shared.generated.resources.undo
import kotlin.math.abs
import kotlin.math.roundToInt
import com.dnavarro.poskmp.ui.components.AppAlertDialog
import com.dnavarro.poskmp.ui.components.AppExposedDropdownMenu

data class PresetColorItem(
    val color: Color,
    val name: String,
    val shape: Shape
)

@Composable
fun rememberPresetSeedColorItems(): List<PresetColorItem> {
    val sunny = MaterialShapes.Sunny.toShape()
    val verySunny = MaterialShapes.VerySunny.toShape()
    val clover4 = MaterialShapes.Clover4Leaf.toShape()
    val cookie6 = MaterialShapes.Cookie6Sided.toShape()
    val cookie7 = MaterialShapes.Cookie7Sided.toShape()
    val burst = MaterialShapes.Burst.toShape()
    val pixelCircle = MaterialShapes.PixelCircle.toShape()
    val cookie9 = MaterialShapes.Cookie9Sided.toShape()
    val puffyDiamond = MaterialShapes.PuffyDiamond.toShape()
    val clover8 = MaterialShapes.Clover8Leaf.toShape()
    val oval = MaterialShapes.Oval.toShape()
    val cookie4 = MaterialShapes.Cookie4Sided.toShape()
    val flower = MaterialShapes.Flower.toShape()
    val softBurst = MaterialShapes.SoftBurst.toShape()

    return remember(
        sunny, verySunny, clover4, cookie6, cookie7, burst,
        pixelCircle, cookie9, puffyDiamond,
        clover8, oval, cookie4, flower, softBurst
    ) {
        listOf(
            PresetColorItem(Color(0xFFEB4CFF), "Azul Clásico", sunny),
            PresetColorItem(Color(0xFF2FC991), "Verde Esmeralda", verySunny),
            PresetColorItem(Color(0xFF6750A4), "Púrpura Material", clover4),
            PresetColorItem(Color(0xFFEC7E00), "Naranja Sol", cookie7),
            PresetColorItem(Color(0xFFF7FF00), "Verde Bosque", cookie6),
            PresetColorItem(Color(0xFFFF88B4), "Rosa Neón", pixelCircle),
            PresetColorItem(Color(0xFF00ACC1), "Cian Eléctrico", puffyDiamond),
            PresetColorItem(Color(0xFFFA8072), "Índigo Profundo", softBurst),
            PresetColorItem(Color(0xFF664F49), "Mocha", flower)
        )
    }
}

private enum class ScheduleTimeTarget {
    LIGHT_START,
    DARK_START
}

@Composable
fun AppearanceSettingsSection(
    useDynamicColor: Boolean,
    onUseDynamicColorChange: (Boolean) -> Unit,
    seedColor: Color,
    onSeedColorChange: (Color) -> Unit,
    isAmoled: Boolean,
    onIsAmoledChange: (Boolean) -> Unit,
    darkModeConfig: DarkModeConfig,
    onDarkModeConfigChange: (DarkModeConfig) -> Unit,
    lightModeStartMinutes: Int = DEFAULT_LIGHT_MODE_START_MINUTES,
    onLightModeStartMinutesChange: (Int) -> Unit = {},
    darkModeStartMinutes: Int = DEFAULT_DARK_MODE_START_MINUTES,
    onDarkModeStartMinutesChange: (Int) -> Unit = {},
    paletteStyle: PaletteStyle,
    onPaletteStyleChange: (PaletteStyle) -> Unit,
    colorContrast: Contrast = Contrast.Default,
    onColorContrastChange: (Contrast) -> Unit = {},
    appScale: Float,
    onAppScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val presetColorItems = rememberPresetSeedColorItems()
    var styleForDescriptionDialog by remember { mutableStateOf<PaletteStyle?>(null) }
    var activeTimePickerTarget by remember { mutableStateOf<ScheduleTimeTarget?>(null) }
    val isDynamicSupported = isDynamicColorSupported()
    val isDynamicActive = useDynamicColor && isDynamicSupported

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (isDynamicSupported) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = ShapeDefaults.topListItemShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text(
                            text = stringResource(Res.string.dynamic_color_title),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.dynamic_color_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = useDynamicColor,
                        onCheckedChange = onUseDynamicColorChange,
                        enabled = true
                    )
                }
            }
        }

        // Row 2: Dark Mode 3-step Switch (Follow System, Off, On)
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = if (isDynamicSupported) ShapeDefaults.middleListItemShape else ShapeDefaults.topListItemShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    text = stringResource(Res.string.dark_mode_title),
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.dark_mode_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                val options = listOf(
                    Triple(
                        DarkModeConfig.SYSTEM,
                        stringResource(Res.string.dark_mode_system),
                        Res.drawable.star
                    ),
                    Triple(
                        DarkModeConfig.LIGHT,
                        stringResource(Res.string.dark_mode_off),
                        Res.drawable.light_mode
                    ),
                    Triple(
                        DarkModeConfig.DARK,
                        stringResource(Res.string.dark_mode_on),
                        Res.drawable.dark_mode
                    ),
                    Triple(
                        DarkModeConfig.SCHEDULED,
                        stringResource(Res.string.dark_mode_schedule),
                        Res.drawable.schedule
                    )
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val containerWidth = maxWidth
                    val isCompactWidth = containerWidth < AdaptiveBreakpoints.SegmentedGroupWrapWidth
                    val isNarrow = containerWidth < 500.dp

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val rows = when {
                            containerWidth < AdaptiveBreakpoints.SegmentedGroupCompactWidth -> options.chunked(1)
                            isNarrow -> options.chunked(2)
                            else -> listOf(options)
                        }
                        rows.forEach { rowOptions ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowOptions.forEachIndexed { index, (config, label, icon) ->
                                    val isSelected = darkModeConfig == config
                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = { onDarkModeConfigChange(config) },
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics { role = Role.RadioButton },
                                        shapes = connectedToggleButtonShapes(index, rowOptions.size)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(icon),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = darkModeConfig == DarkModeConfig.SCHEDULED,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                            ) {
                                if (isCompactWidth) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ScheduleTimePickerTile(
                                            label = stringResource(Res.string.dark_mode_schedule_light_start),
                                            formattedTime = formatMinutesOfDay12h(lightModeStartMinutes),
                                            icon = Res.drawable.light_mode,
                                            onClick = { activeTimePickerTarget = ScheduleTimeTarget.LIGHT_START },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        ScheduleTimePickerTile(
                                            label = stringResource(Res.string.dark_mode_schedule_dark_start),
                                            formattedTime = formatMinutesOfDay12h(darkModeStartMinutes),
                                            icon = Res.drawable.dark_mode,
                                            onClick = { activeTimePickerTarget = ScheduleTimeTarget.DARK_START },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ScheduleTimePickerTile(
                                            label = stringResource(Res.string.dark_mode_schedule_light_start),
                                            formattedTime = formatMinutesOfDay12h(lightModeStartMinutes),
                                            icon = Res.drawable.light_mode,
                                            onClick = { activeTimePickerTarget = ScheduleTimeTarget.LIGHT_START },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ScheduleTimePickerTile(
                                            label = stringResource(Res.string.dark_mode_schedule_dark_start),
                                            formattedTime = formatMinutesOfDay12h(darkModeStartMinutes),
                                            icon = Res.drawable.dark_mode,
                                            onClick = { activeTimePickerTarget = ScheduleTimeTarget.DARK_START },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // App Scale Section
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = ShapeDefaults.middleListItemShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text(
                            text = stringResource(Res.string.app_scale_title),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.app_scale_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row (
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if ((appScale * 100).roundToInt() != 100) {
                            IconButton(
                                onClick = { onAppScaleChange(1.0f) },
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.undo),
                                    contentDescription = stringResource(Res.string.reset_scale_button),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                text = "${(appScale * 100).roundToInt()}%",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }


                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val newScale = (appScale - 0.05f).coerceAtLeast(0.75f)
                            onAppScaleChange((newScale * 100).roundToInt() / 100f)
                        },
                        enabled = appScale > 0.75f
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.remove), contentDescription = null
                        )
                    }

                    val scaleSliderState = rememberSliderState(
                        value = appScale,
                        steps = 11,
                        trackRange = 0.75f..1.35f
                    )
                    LaunchedEffect(appScale) {
                        if (abs(scaleSliderState.value - appScale) > 0.001f) {
                            scaleSliderState.value = appScale
                        }
                    }

                    Slider(
                        state = scaleSliderState,
                        onValueChange = { onAppScaleChange((it * 100).roundToInt() / 100f) },
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            val newScale = (appScale + 0.05f).coerceAtMost(1.35f)
                            onAppScaleChange((newScale * 100).roundToInt() / 100f)
                        },
                        enabled = appScale < 1.35f
                    ) {
                        Icon(
                            painterResource(Res.drawable.add),
                            contentDescription = "Aumentar escala"
                        )
                    }
                }


            }
        }

        // AMOLED Mode Toggle
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = if (isDynamicActive) ShapeDefaults.bottomListItemShape else ShapeDefaults.middleListItemShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(
                        text = stringResource(Res.string.amoled_mode_title),
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(Res.string.amoled_mode_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = isAmoled,
                    onCheckedChange = onIsAmoledChange
                )
            }
        }

        // Seed Color Picker & Palette Style (visible when Dynamic Color is disabled or unsupported)
        AnimatedVisibility(
            visible = !isDynamicActive,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = ShapeDefaults.middleListItemShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                        Text(
                            text = stringResource(Res.string.seed_color_title),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(Res.string.seed_color_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            presetColorItems.forEach { preset ->
                                val color = preset.color
                                val shape = preset.shape
                                val isSelected = !isDynamicActive && seedColor == color
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(shape)
                                        .background(color)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 3.dp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    shape = shape
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            if (useDynamicColor) {
                                                onUseDynamicColorChange(false)
                                            }
                                            onSeedColorChange(color)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            painter = painterResource(Res.drawable.check),
                                            contentDescription = preset.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Palette Style Dropdown
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = ShapeDefaults.middleListItemShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                        Text(
                            text = stringResource(Res.string.palette_style_title),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.palette_style_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        var expandedPaletteStyle by remember { mutableStateOf(false) }

                        ExposedDropdownMenuBox(
                            expanded = expandedPaletteStyle,
                            onExpandedChange = { expandedPaletteStyle = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = stringResource(paletteStyle.titleRes()),
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPaletteStyle)
                                },
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .pointerHoverIcon(PointerIcon.Hand, overrideDescendants = true)
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            awaitFirstDown(pass = PointerEventPass.Initial).consume()
                                        }
                                    }
                            )

                            AppExposedDropdownMenu(
                                expanded = expandedPaletteStyle,
                                onDismissRequest = { expandedPaletteStyle = false }
                            ) {
                                PaletteStyle.entries.forEach { style ->
                                    val isSelected = style == paletteStyle
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(style.titleRes()),
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    painter = painterResource(Res.drawable.check),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else null,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { styleForDescriptionDialog = style },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.info),
                                                    contentDescription = stringResource(style.titleRes()),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        onClick = {
                                            onPaletteStyleChange(style)
                                            expandedPaletteStyle = false
                                        },
                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pointerInput(style) {
                                                detectTapGestures(
                                                    onTap = {
                                                        onPaletteStyleChange(style)
                                                        expandedPaletteStyle = false
                                                    }
                                                )
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                // Color Contrast Selector
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = ShapeDefaults.bottomListItemShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                        Text(
                            text = stringResource(Res.string.color_contrast_title),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.color_contrast_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val contrastOptions = listOf(
                            Contrast.Reduced,
                            Contrast.Default,
                            Contrast.Medium,
                            Contrast.High
                        )

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val containerWidth = maxWidth
                            val isNarrow = containerWidth < 500.dp

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                val rows = when {
                                    containerWidth < AdaptiveBreakpoints.SegmentedGroupCompactWidth -> contrastOptions.chunked(1)
                                    isNarrow -> contrastOptions.chunked(2)
                                    else -> listOf(contrastOptions)
                                }
                                rows.forEach { rowOptions ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        rowOptions.forEachIndexed { index, contrast ->
                                            val isSelected = colorContrast == contrast
                                            ToggleButton(
                                                checked = isSelected,
                                                onCheckedChange = { onColorContrastChange(contrast) },
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .semantics { role = Role.RadioButton },
                                                shapes = connectedToggleButtonShapes(index, rowOptions.size)
                                            ) {
                                                Text(
                                                    text = stringResource(contrast.titleRes()),
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Palette Style Description Dialog
    styleForDescriptionDialog?.let { style ->
        AppAlertDialog(
            onDismissRequest = { styleForDescriptionDialog = null },
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            shape = ShapeDefaults.cardShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            icon = {
                Icon(
                    painter = painterResource(Res.drawable.info),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(style.titleRes()),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(style.descriptionRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { styleForDescriptionDialog = null },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(stringResource(Res.string.accept_button))
                }
            }
        )
    }

    activeTimePickerTarget?.let { target ->
        val initialMinutes = when (target) {
            ScheduleTimeTarget.LIGHT_START -> lightModeStartMinutes
            ScheduleTimeTarget.DARK_START -> darkModeStartMinutes
        }.mod(24 * 60)

        val timePickerState = rememberTimePickerState(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            is24Hour = false
        )
        var useKeyboardInput by remember(target) { mutableStateOf(false) }

        val baseTypography = MaterialTheme.typography
        val numericFont = googleFlexNumeric
        val timePickerTypography = remember(baseTypography, numericFont) {
            baseTypography.copy(
                displayLarge = baseTypography.displayLarge.copy(
                    fontFamily = numericFont,
                    fontSize = 38.sp,
                    lineHeight = 44.sp,
                    letterSpacing = 0.sp
                ),
                displayMedium = baseTypography.displayMedium.copy(
                    fontFamily = numericFont,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    letterSpacing = 0.sp
                ),
                displaySmall = baseTypography.displaySmall.copy(
                    fontFamily = numericFont,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    letterSpacing = 0.sp
                )
            )
        }

        AppAlertDialog(
            onDismissRequest = { activeTimePickerTarget = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .widthIn(min = 320.dp, max = 380.dp)
                .fillMaxWidth(0.92f),
            shape = ShapeDefaults.cardShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (target) {
                            ScheduleTimeTarget.LIGHT_START -> stringResource(Res.string.time_picker_select_light_start_title)
                            ScheduleTimeTarget.DARK_START -> stringResource(Res.string.time_picker_select_dark_start_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            painter = painterResource(
                                if (useKeyboardInput) Res.drawable.schedule else Res.drawable.edit
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            text = {
                MaterialTheme(
                    colorScheme = MaterialTheme.colorScheme,
                    shapes = MaterialTheme.shapes,
                    typography = timePickerTypography
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (useKeyboardInput) {
                            TimeInput(state = timePickerState)
                        } else {
                            TimePicker(
                                state = timePickerState,
                                layoutType = TimePickerLayoutType.Vertical
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { activeTimePickerTarget = null },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updatedMinutes = timePickerState.hour * 60 + timePickerState.minute
                        when (target) {
                            ScheduleTimeTarget.LIGHT_START -> onLightModeStartMinutesChange(updatedMinutes)
                            ScheduleTimeTarget.DARK_START -> onDarkModeStartMinutesChange(updatedMinutes)
                        }
                        activeTimePickerTarget = null
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(stringResource(Res.string.accept_button))
                }
            }
        )
    }
}

@Composable
private fun ScheduleTimePickerTile(
    label: String,
    formattedTime: String,
    icon: DrawableResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.pointerHoverIcon(PointerIcon.Hand)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialShapes.Cookie6Sided.toShape()
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = googleFlexNumeric,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                painter = painterResource(Res.drawable.schedule),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

fun PaletteStyle.titleRes(): StringResource = when (this) {
    PaletteStyle.TonalSpot -> Res.string.palette_style_tonal_spot
    PaletteStyle.Neutral -> Res.string.palette_style_neutral
    PaletteStyle.Vibrant -> Res.string.palette_style_vibrant
    PaletteStyle.Expressive -> Res.string.palette_style_expressive
    PaletteStyle.Rainbow -> Res.string.palette_style_rainbow
    PaletteStyle.FruitSalad -> Res.string.palette_style_fruit_salad
    PaletteStyle.Monochrome -> Res.string.palette_style_monochrome
    PaletteStyle.Fidelity -> Res.string.palette_style_fidelity
    PaletteStyle.Content -> Res.string.palette_style_content
}

fun PaletteStyle.descriptionRes(): StringResource = when (this) {
    PaletteStyle.TonalSpot -> Res.string.palette_style_tonal_spot_desc
    PaletteStyle.Neutral -> Res.string.palette_style_neutral_desc
    PaletteStyle.Vibrant -> Res.string.palette_style_vibrant_desc
    PaletteStyle.Expressive -> Res.string.palette_style_expressive_desc
    PaletteStyle.Rainbow -> Res.string.palette_style_rainbow_desc
    PaletteStyle.FruitSalad -> Res.string.palette_style_fruit_salad_desc
    PaletteStyle.Monochrome -> Res.string.palette_style_monochrome_desc
    PaletteStyle.Fidelity -> Res.string.palette_style_fidelity_desc
    PaletteStyle.Content -> Res.string.palette_style_content_desc
}

fun Contrast.titleRes(): StringResource = when (this) {
    Contrast.Reduced -> Res.string.color_contrast_reduced
    Contrast.Default -> Res.string.color_contrast_default
    Contrast.Medium -> Res.string.color_contrast_medium
    Contrast.High -> Res.string.color_contrast_high
}
