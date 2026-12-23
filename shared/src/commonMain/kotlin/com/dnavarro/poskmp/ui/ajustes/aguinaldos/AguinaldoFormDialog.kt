package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.model.ComputedAguinaldoItem
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.ui.components.AppVerticalScrollbar
import com.dnavarro.poskmp.util.PickedPictureData
import com.dnavarro.poskmp.util.applySmartWordCapitalization
import com.dnavarro.poskmp.util.connectedToggleButtonShapes
import com.dnavarro.poskmp.util.formatPrice
import com.dnavarro.poskmp.util.isAndroid
import com.dnavarro.poskmp.util.isPictureCameraAvailable
import com.dnavarro.poskmp.util.rememberPictureCameraLauncher
import com.dnavarro.poskmp.util.rememberPicturePickerLauncher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.add
import poskmp.shared.generated.resources.aguinaldo_create_title
import poskmp.shared.generated.resources.aguinaldo_edit_title
import poskmp.shared.generated.resources.aguinaldo_error_invalid_labor
import poskmp.shared.generated.resources.aguinaldo_error_invalid_pieces
import poskmp.shared.generated.resources.aguinaldo_error_invalid_target_price
import poskmp.shared.generated.resources.aguinaldo_error_name_required
import poskmp.shared.generated.resources.aguinaldo_error_no_items
import poskmp.shared.generated.resources.aguinaldo_error_picture_limit_fmt
import poskmp.shared.generated.resources.aguinaldo_error_save_failed
import poskmp.shared.generated.resources.aguinaldo_error_target_below_subtotal
import poskmp.shared.generated.resources.aguinaldo_final_price_label
import poskmp.shared.generated.resources.aguinaldo_labor_summary_label
import poskmp.shared.generated.resources.aguinaldo_name_label
import poskmp.shared.generated.resources.aguinaldo_name_placeholder
import poskmp.shared.generated.resources.aguinaldo_picker_empty
import poskmp.shared.generated.resources.aguinaldo_picker_package_info_fmt
import poskmp.shared.generated.resources.aguinaldo_picker_search_placeholder
import poskmp.shared.generated.resources.aguinaldo_pictures_camera_button
import poskmp.shared.generated.resources.aguinaldo_pictures_empty_hint
import poskmp.shared.generated.resources.aguinaldo_pictures_pick_button
import poskmp.shared.generated.resources.aguinaldo_pictures_preview_desc
import poskmp.shared.generated.resources.aguinaldo_pictures_section_title_fmt
import poskmp.shared.generated.resources.aguinaldo_pieces_in_aguinaldo_label
import poskmp.shared.generated.resources.aguinaldo_product_missing_badge
import poskmp.shared.generated.resources.aguinaldo_product_missing_label
import poskmp.shared.generated.resources.aguinaldo_product_package_pieces_fmt
import poskmp.shared.generated.resources.aguinaldo_product_single_piece_warning
import poskmp.shared.generated.resources.aguinaldo_products_section_title
import poskmp.shared.generated.resources.aguinaldo_products_subtotal_label
import poskmp.shared.generated.resources.aguinaldo_proportional_subtotal_fmt
import poskmp.shared.generated.resources.aguinaldo_saving_button
import poskmp.shared.generated.resources.aguinaldo_selected_count_fmt
import poskmp.shared.generated.resources.aguinaldo_step_1_subtitle
import poskmp.shared.generated.resources.aguinaldo_step_2_subtitle
import poskmp.shared.generated.resources.aguinaldo_summary_title
import poskmp.shared.generated.resources.aguinaldo_target_price_hint
import poskmp.shared.generated.resources.aguinaldo_target_price_label
import poskmp.shared.generated.resources.aguinaldo_target_price_placeholder
import poskmp.shared.generated.resources.aguinaldo_tier_delivery
import poskmp.shared.generated.resources.aguinaldo_tier_fallback_badge
import poskmp.shared.generated.resources.aguinaldo_tier_regular
import poskmp.shared.generated.resources.aguinaldo_tier_wholesale
import poskmp.shared.generated.resources.back_button
import poskmp.shared.generated.resources.cancel
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.close_button
import poskmp.shared.generated.resources.decrease_desc
import poskmp.shared.generated.resources.increase_desc
import poskmp.shared.generated.resources.next_button
import poskmp.shared.generated.resources.photo_camera
import poskmp.shared.generated.resources.remove
import poskmp.shared.generated.resources.remove_desc
import poskmp.shared.generated.resources.save_button
import poskmp.shared.generated.resources.search
import poskmp.shared.generated.resources.trash
import poskmp.shared.generated.resources.warning
import kotlin.time.Duration.Companion.milliseconds
import com.dnavarro.poskmp.ui.components.AppDialog

@Composable
fun AguinaldoFormDialog(
    uiState: AguinaldosUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onPickerSearchQueryChange: (String) -> Unit,
    onToggleProduct: (Products) -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onTargetPriceChange: (String) -> Unit,
    onItemPiecesChange: (productId: String, text: String) -> Unit,
    onItemTierChange: (productId: String, tier: AguinaldoPriceTier) -> Unit,
    onRemoveItem: (productId: String) -> Unit,
    onSave: () -> Unit,
    pictureLoader: AguinaldoPictureLoader? = null,
    onPicturesPicked: (List<PickedPictureData>) -> Unit = {},
    onPictureCaptured: (PickedPictureData) -> Unit = {},
    onPictureSelectionError: (String) -> Unit = {},
    onRemovePicture: (draftKey: String) -> Unit = {},
    onClearPictureError: () -> Unit = {}
) {
    val isEdit = uiState.editingAguinaldoId != null
    val remainingPictureSlots = (MAX_AGUINALDO_PICTURES - uiState.draftPictures.size).coerceAtLeast(0)
    val launchPicturePicker = rememberPicturePickerLauncher(
        maxSelection = remainingPictureSlots,
        onPicturesPicked = onPicturesPicked,
        onError = onPictureSelectionError
    )
    val launchPictureCamera = rememberPictureCameraLauncher(
        onPictureCaptured = onPictureCaptured,
        onError = onPictureSelectionError
    )
    val showCameraButton = remember { isPictureCameraAvailable() } && launchPictureCamera != null
    var previewPictureIndex by remember { mutableStateOf<Int?>(null) }

    val resolvedError = uiState.formError?.let { error ->
        when (error) {
            AguinaldoFormError.NameRequired -> stringResource(Res.string.aguinaldo_error_name_required)
            AguinaldoFormError.NoItems -> stringResource(Res.string.aguinaldo_error_no_items)
            AguinaldoFormError.InvalidPieces -> stringResource(Res.string.aguinaldo_error_invalid_pieces)
            AguinaldoFormError.InvalidLabor -> stringResource(Res.string.aguinaldo_error_invalid_labor)
            AguinaldoFormError.InvalidTargetPrice -> stringResource(Res.string.aguinaldo_error_invalid_target_price)
            AguinaldoFormError.TargetBelowSubtotal -> stringResource(Res.string.aguinaldo_error_target_below_subtotal)
            is AguinaldoFormError.PictureLimitExceeded -> stringResource(
                Res.string.aguinaldo_error_picture_limit_fmt,
                error.maxPictures
            )
            is AguinaldoFormError.Custom ->
                error.rawMessage?.takeIf { it.isNotBlank() }
                    ?: stringResource(Res.string.aguinaldo_error_save_failed)
        }
    }

    AppDialog(
        onDismissRequest = { if (!uiState.isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp),
            shape = ShapeDefaults.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 620.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(
                                if (isEdit) Res.string.aguinaldo_edit_title else Res.string.aguinaldo_create_title
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                if (uiState.formStep == AguinaldoFormStep.SELECT_PRODUCTS) {
                                    Res.string.aguinaldo_step_1_subtitle
                                } else {
                                    Res.string.aguinaldo_step_2_subtitle
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (resolvedError != null) {
                        FormErrorBanner(message = resolvedError)
                    }

                    when (uiState.formStep) {
                        AguinaldoFormStep.SELECT_PRODUCTS -> {
                            SelectProductsStepContent(
                                uiState = uiState,
                                isWide = isWide,
                                pictureLoader = pictureLoader,
                                showCameraButton = showCameraButton,
                                onPickPictures = launchPicturePicker,
                                onTakePicture = { launchPictureCamera?.invoke() },
                                onPreviewPicture = { index -> previewPictureIndex = index },
                                onRemovePicture = onRemovePicture,
                                onClearPictureError = onClearPictureError,
                                onNameChange = onNameChange,
                                onPickerSearchQueryChange = onPickerSearchQueryChange,
                                onToggleProduct = onToggleProduct,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                            )

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onDismiss,
                                    enabled = !uiState.isSaving
                                ) {
                                    Text(stringResource(Res.string.cancel))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = onNextStep,
                                    enabled = !uiState.isSaving
                                ) {
                                    Text(stringResource(Res.string.next_button))
                                }
                            }
                        }

                        AguinaldoFormStep.CONFIGURE_PRICING -> {
                            ConfigurePricingStepContent(
                                uiState = uiState,
                                isWide = isWide,
                                onTargetPriceChange = onTargetPriceChange,
                                onItemPiecesChange = onItemPiecesChange,
                                onItemTierChange = onItemTierChange,
                                onRemoveItem = onRemoveItem,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                            )

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onPreviousStep,
                                    enabled = !uiState.isSaving
                                ) {
                                    Text(stringResource(Res.string.back_button))
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = onDismiss,
                                        enabled = !uiState.isSaving
                                    ) {
                                        Text(stringResource(Res.string.cancel))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = onSave,
                                        enabled = !uiState.isSaving && !uiState.isTargetPriceBelowSubtotal
                                    ) {
                                        Text(
                                            if (uiState.isSaving) {
                                                stringResource(Res.string.aguinaldo_saving_button)
                                            } else {
                                                stringResource(Res.string.save_button)
                                            }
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

    val activePreviewIndex = previewPictureIndex
    val draftPictureSources = remember(uiState.draftPictures) {
        uiState.draftPictures
            .take(MAX_AGUINALDO_PICTURES)
            .map { it.toPictureSource() }
    }
    if (activePreviewIndex != null && draftPictureSources.isNotEmpty()) {
        AguinaldoPictureViewerDialog(
            pictures = draftPictureSources,
            initialIndex = activePreviewIndex,
            title = uiState.draftName.trim().ifBlank { null },
            pictureLoader = pictureLoader,
            onDismiss = { previewPictureIndex = null }
        )
    }
}

@Composable
private fun FormErrorBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.warning),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun SelectProductsStepContent(
    uiState: AguinaldosUiState,
    isWide: Boolean,
    pictureLoader: AguinaldoPictureLoader?,
    showCameraButton: Boolean,
    onPickPictures: () -> Unit,
    onTakePicture: () -> Unit,
    onPreviewPicture: (Int) -> Unit,
    onRemovePicture: (draftKey: String) -> Unit,
    onClearPictureError: () -> Unit,
    onNameChange: (String) -> Unit,
    onPickerSearchQueryChange: (String) -> Unit,
    onToggleProduct: (Products) -> Unit,
    modifier: Modifier = Modifier
) {
    var isShiftPressedName by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(uiState.pickerSearchQuery) {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.scrollToItem(0)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AguinaldoNameTextField(
                    value = uiState.draftName,
                    isShiftPressed = isShiftPressedName,
                    onShiftChange = { isShiftPressedName = it },
                    onValueChange = onNameChange,
                    modifier = Modifier.weight(1f)
                )
                ProductSearchTextField(
                    value = uiState.pickerSearchQuery,
                    onValueChange = onPickerSearchQueryChange,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            AguinaldoNameTextField(
                value = uiState.draftName,
                isShiftPressed = isShiftPressedName,
                onShiftChange = { isShiftPressedName = it },
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth()
            )
            ProductSearchTextField(
                value = uiState.pickerSearchQuery,
                onValueChange = onPickerSearchQueryChange,
                modifier = Modifier.fillMaxWidth()
            )
        }

        DraftPicturesSection(
            pictures = uiState.draftPictures,
            pictureError = uiState.pictureError,
            isSaving = uiState.isSaving,
            isWide = isWide,
            pictureLoader = pictureLoader,
            showCameraButton = showCameraButton,
            onPickPictures = onPickPictures,
            onTakePicture = onTakePicture,
            onPreviewPicture = onPreviewPicture,
            onRemovePicture = onRemovePicture,
            onClearPictureError = onClearPictureError
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    Res.string.aguinaldo_products_section_title,
                    uiState.addedProductIds.size
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                color = if (uiState.addedProductIds.isNotEmpty()) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = stringResource(
                        Res.string.aguinaldo_selected_count_fmt,
                        uiState.addedProductIds.size
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (uiState.addedProductIds.isNotEmpty()) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 380.dp)
        ) {
            if (uiState.pickerProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(Res.string.aguinaldo_picker_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isWide) 2 else 1),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = uiState.pickerProducts,
                        key = { _, product -> product.id }
                    ) { index, product ->
                        val isSelected = product.id in uiState.addedProductIds
                        val cardShape = if (isWide) {
                            ShapeDefaults.cardShape
                        } else {
                            singleColumnListItemShape(
                                index = index,
                                totalCount = uiState.pickerProducts.size
                            )
                        }
                        SelectableProductCard(
                            product = product,
                            isSelected = isSelected,
                            shape = cardShape,
                            onToggle = { onToggleProduct(product) }
                        )
                    }
                }

                AppVerticalScrollbar(
                    gridState = gridState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun DraftPicturesSection(
    pictures: List<AguinaldoDraftPicture>,
    pictureError: String?,
    isSaving: Boolean,
    isWide: Boolean,
    pictureLoader: AguinaldoPictureLoader?,
    showCameraButton: Boolean,
    onPickPictures: () -> Unit,
    onTakePicture: () -> Unit,
    onPreviewPicture: (Int) -> Unit,
    onRemovePicture: (draftKey: String) -> Unit,
    onClearPictureError: () -> Unit
) {
    val displayed = remember(pictures) { pictures.take(MAX_AGUINALDO_PICTURES) }
    val canAddMore = displayed.size < MAX_AGUINALDO_PICTURES && !isSaving

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            Res.string.aguinaldo_pictures_section_title_fmt,
                            displayed.size,
                            MAX_AGUINALDO_PICTURES
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPickPictures,
                            enabled = canAddMore,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.add),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.aguinaldo_pictures_pick_button),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (showCameraButton) {
                            OutlinedButton(
                                onClick = onTakePicture,
                                enabled = canAddMore,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.photo_camera),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(Res.string.aguinaldo_pictures_camera_button),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(
                            Res.string.aguinaldo_pictures_section_title_fmt,
                            displayed.size,
                            MAX_AGUINALDO_PICTURES
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickPictures,
                            enabled = canAddMore,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.add),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.aguinaldo_pictures_pick_button),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (showCameraButton) {
                            OutlinedButton(
                                onClick = onTakePicture,
                                enabled = canAddMore,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.photo_camera),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(Res.string.aguinaldo_pictures_camera_button),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!pictureError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pictureError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearPictureError,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.close),
                                contentDescription = stringResource(Res.string.close_button),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (displayed.isEmpty()) {
                Text(
                    text = stringResource(
                        Res.string.aguinaldo_pictures_empty_hint,
                        MAX_AGUINALDO_PICTURES
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    displayed.forEachIndexed { index, draftPic ->
                        AguinaldoPictureThumbnail(
                            source = draftPic.toPictureSource(),
                            pictureLoader = pictureLoader,
                            size = 56.dp,
                            contentDescription = stringResource(
                                Res.string.aguinaldo_pictures_preview_desc,
                                index + 1,
                                displayed.size
                            ),
                            onClick = { onPreviewPicture(index) },
                            onRemove = { onRemovePicture(draftPic.draftKey) },
                            removeEnabled = !isSaving
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AguinaldoNameTextField(
    value: String,
    isShiftPressed: Boolean,
    onShiftChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { newText ->
            val formatted = applySmartWordCapitalization(
                oldText = value,
                newText = newText,
                isShiftPressed = isShiftPressed,
                isDesktop = !isAndroid()
            )
            onValueChange(formatted)
        },
        label = { Text(stringResource(Res.string.aguinaldo_name_label)) },
        placeholder = { Text(stringResource(Res.string.aguinaldo_name_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = modifier.onPreviewKeyEvent { event ->
            onShiftChange(event.isShiftPressed)
            false
        }
    )
}

@Composable
private fun ProductSearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchQueryState = rememberTextFieldState(value)
    var lastEmittedQuery by remember { mutableStateOf(value) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    LaunchedEffect(value) {
        if (value != lastEmittedQuery) {
            lastEmittedQuery = value
            if (searchQueryState.text.toString() != value) {
                searchQueryState.setTextAndPlaceCursorAtEnd(value)
            }
        }
    }

    LaunchedEffect(searchQueryState) {
        snapshotFlow { searchQueryState.text.toString() }.collectLatest { query ->
            if (query.isNotEmpty()) {
                delay(250L.milliseconds)
            }
            if (query != lastEmittedQuery) {
                lastEmittedQuery = query
                currentOnValueChange(query)
            }
        }
    }

    OutlinedTextField(
        state = searchQueryState,
        modifier = modifier,
        placeholder = {
            Text(
                text = stringResource(Res.string.aguinaldo_picker_search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(Res.drawable.search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (searchQueryState.text.isNotEmpty()) {
                IconButton(onClick = { searchQueryState.clearText() }) {
                    Icon(
                        painter = painterResource(Res.drawable.close),
                        contentDescription = stringResource(Res.string.close_button),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = MaterialTheme.shapes.extraLarge
    )
}

@Composable
private fun SelectableProductCard(
    product: Products,
    isSelected: Boolean,
    shape: Shape,
    onToggle: () -> Unit
) {
    val packagePieces = if (product.piezas > 0.0 && product.piezas.isFinite()) {
        product.piezas
    } else {
        1.0
    }

    Card(
        onClick = onToggle,
        shape = shape,
        border = if (isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = product.nombre,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        Res.string.aguinaldo_picker_package_info_fmt,
                        product.precio.formatPrice(),
                        formatPieceCount(packagePieces)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ConfigurePricingStepContent(
    uiState: AguinaldosUiState,
    isWide: Boolean,
    onTargetPriceChange: (String) -> Unit,
    onItemPiecesChange: (productId: String, text: String) -> Unit,
    onItemTierChange: (productId: String, tier: AguinaldoPriceTier) -> Unit,
    onRemoveItem: (productId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val computedItems = uiState.draftComputed?.items.orEmpty()

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(
                Res.string.aguinaldo_products_section_title,
                uiState.draftItems.size
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            uiState.draftItems.forEachIndexed { index, draftItem ->
                val computedItem = computedItems.getOrNull(index)
                    ?.takeIf { it.item.productId == draftItem.productId }
                    ?: computedItems.find { it.item.productId == draftItem.productId }

                DraftAguinaldoItemCard(
                    draftItem = draftItem,
                    computedItem = computedItem,
                    isWide = isWide,
                    shape = singleColumnListItemShape(
                        index = index,
                        totalCount = uiState.draftItems.size
                    ),
                    onPiecesChange = { text -> onItemPiecesChange(draftItem.productId, text) },
                    onTierChange = { tier -> onItemTierChange(draftItem.productId, tier) },
                    onRemove = { onRemoveItem(draftItem.productId) }
                )
            }
        }

        OutlinedTextField(
            value = uiState.draftTargetPriceText,
            onValueChange = onTargetPriceChange,
            label = { Text(stringResource(Res.string.aguinaldo_target_price_label)) },
            placeholder = { Text(stringResource(Res.string.aguinaldo_target_price_placeholder)) },
            isError = uiState.isTargetPriceBelowSubtotal,
            supportingText = {
                Text(
                    stringResource(
                        if (uiState.isTargetPriceBelowSubtotal) {
                            Res.string.aguinaldo_error_target_below_subtotal
                        } else {
                            Res.string.aguinaldo_target_price_hint
                        }
                    )
                )
            },
            prefix = { Text("$ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        uiState.draftComputed?.let { computed ->
            AguinaldoLiveSummaryCard(
                computed = computed,
                isWide = isWide
            )
        }
    }
}

@Composable
private fun DraftAguinaldoItemCard(
    draftItem: AguinaldoDraftItem,
    computedItem: ComputedAguinaldoItem?,
    isWide: Boolean,
    shape: Shape,
    onPiecesChange: (String) -> Unit,
    onTierChange: (AguinaldoPriceTier) -> Unit,
    onRemove: () -> Unit
) {
    val isUnavailable = computedItem?.isProductMissing == true || computedItem?.product?.activo == 0L
    val productName = if (computedItem == null || computedItem.isProductMissing) {
        stringResource(Res.string.aguinaldo_product_missing_label)
    } else {
        computedItem.productName
    }
    val packagePieces = computedItem?.productPiecesPerPackage ?: 1.0
    val proportionalSubtotal = computedItem?.proportionalSalePrice ?: 0.0

    val tierOptions = listOf(
        AguinaldoPriceTier.REGULAR to stringResource(Res.string.aguinaldo_tier_regular),
        AguinaldoPriceTier.WHOLESALE to stringResource(Res.string.aguinaldo_tier_wholesale),
        AguinaldoPriceTier.DELIVERY to stringResource(Res.string.aguinaldo_tier_delivery)
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = productName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (computedItem != null && !computedItem.isProductMissing) {
                        Text(
                            text = stringResource(
                                Res.string.aguinaldo_product_package_pieces_fmt,
                                formatPieceCount(packagePieces)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isWide) {
                    Text(
                        text = stringResource(
                            Res.string.aguinaldo_proportional_subtotal_fmt,
                            proportionalSubtotal.formatPrice()
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = googleFlexNumeric,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.trash),
                        contentDescription = stringResource(Res.string.remove_desc),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isUnavailable) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = stringResource(Res.string.aguinaldo_product_missing_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else if (computedItem != null && !computedItem.isProductMissing && packagePieces == 1.0) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(Res.string.aguinaldo_product_single_piece_warning),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PiecesQuantityControls(
                        productId = draftItem.productId,
                        piecesText = draftItem.piecesText,
                        onPiecesChange = onPiecesChange
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.weight(1f)
                    ) {
                        tierOptions.forEachIndexed { index, (tier, label) ->
                            val isSelected = draftItem.priceTier == tier
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = { onTierChange(tier) },
                                colors = ToggleButtonDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton },
                                shapes = connectedToggleButtonShapes(index, tierOptions.size)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PiecesQuantityControls(
                        productId = draftItem.productId,
                        piecesText = draftItem.piecesText,
                        onPiecesChange = onPiecesChange
                    )

                    Text(
                        text = stringResource(
                            Res.string.aguinaldo_proportional_subtotal_fmt,
                            proportionalSubtotal.formatPrice()
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = googleFlexNumeric,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tierOptions.forEachIndexed { index, (tier, label) ->
                        val isSelected = draftItem.priceTier == tier
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = { onTierChange(tier) },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .semantics { role = Role.RadioButton },
                            shapes = connectedToggleButtonShapes(index, tierOptions.size)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (computedItem?.isTierFallbackToRegular == true) {
                val requestedTierLabel = when (draftItem.priceTier) {
                    AguinaldoPriceTier.WHOLESALE -> stringResource(Res.string.aguinaldo_tier_wholesale)
                    AguinaldoPriceTier.DELIVERY -> stringResource(Res.string.aguinaldo_tier_delivery)
                    AguinaldoPriceTier.REGULAR -> stringResource(Res.string.aguinaldo_tier_regular)
                }
                Text(
                    text = stringResource(Res.string.aguinaldo_tier_fallback_badge, requestedTierLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun PiecesQuantityControls(
    productId: String,
    piecesText: String,
    onPiecesChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val currentPiecesText by rememberUpdatedState(piecesText)
    var isFocused by remember { mutableStateOf(false) }
    val quantityState = remember(productId) {
        TextFieldState(piecesText)
    }

    LaunchedEffect(piecesText) {
        if (quantityState.text.toString() != piecesText) {
            quantityState.setTextAndPlaceCursorAtEnd(piecesText)
        }
    }

    LaunchedEffect(productId, quantityState) {
        snapshotFlow { quantityState.text.toString() }.collect { typed ->
            if (typed != currentPiecesText) {
                onPiecesChange(typed)
            }
        }
    }

    val currentValue = piecesText.trim().toDoubleOrNull() ?: 0.0

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(Res.string.aguinaldo_pieces_in_aguinaldo_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, end = 4.dp)
            )

            IconButton(
                onClick = {
                    val nextValue = (currentValue - 1.0).coerceAtLeast(1.0)
                    onPiecesChange(formatPieceCount(nextValue))
                },
                enabled = currentValue > 1.0,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.remove),
                    contentDescription = stringResource(Res.string.decrease_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            BasicTextField(
                state = quantityState,
                lineLimits = TextFieldLineLimits.SingleLine,
                inputTransformation = InputTransformation {
                    val s = asCharSequence()
                    val dotIndex = s.indexOf('.')
                    val validDots = s.count { it == '.' } <= 1
                    val validChars = s.all { it.isDigit() || it == '.' }
                    val validDecimals = dotIndex == -1 || (s.length - dotIndex - 1) <= 3
                    if (!validChars || !validDots || !validDecimals) {
                        revertAllChanges()
                    }
                },
                textStyle = TextStyle(
                    fontFamily = googleFlexNumeric,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                onKeyboardAction = {
                    focusManager.clearFocus()
                },
                modifier = Modifier
                    .width(48.dp)
                    .background(
                        color = if (isFocused) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shape = MaterialTheme.shapes.extraSmall
                    )
                    .padding(vertical = 3.dp)
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        if (focusState.isFocused) {
                            quantityState.edit {
                                selection = TextRange(0, length)
                            }
                        }
                    }
            )

            IconButton(
                onClick = {
                    val nextValue = (if (currentValue > 0.0) currentValue else 0.0) + 1.0
                    onPiecesChange(formatPieceCount(nextValue))
                },
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.add),
                    contentDescription = stringResource(Res.string.increase_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AguinaldoLiveSummaryCard(
    computed: ComputedAguinaldo,
    isWide: Boolean
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(Res.string.aguinaldo_summary_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    SummaryRow(
                        label = stringResource(Res.string.aguinaldo_products_subtotal_label),
                        value = "$${computed.productsSubtotal.formatPrice()}",
                        modifier = Modifier.weight(1f)
                    )
                    SummaryRow(
                        label = stringResource(Res.string.aguinaldo_labor_summary_label),
                        value = "$${computed.laborCost.formatPrice()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                SummaryRow(
                    label = stringResource(Res.string.aguinaldo_products_subtotal_label),
                    value = "$${computed.productsSubtotal.formatPrice()}"
                )
                SummaryRow(
                    label = stringResource(Res.string.aguinaldo_labor_summary_label),
                    value = "$${computed.laborCost.formatPrice()}"
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.aguinaldo_final_price_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$${computed.finalSalePrice.formatPrice()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = googleFlexNumeric,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = googleFlexNumeric,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
