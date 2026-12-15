package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.ui.components.AppSearchBar
import com.dnavarro.poskmp.ui.components.AppVerticalScrollbar
import com.dnavarro.poskmp.util.formatPrice
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.aguinaldo_card_sale_price_fmt
import poskmp.shared.generated.resources.aguinaldo_card_subtotal_fmt
import poskmp.shared.generated.resources.aguinaldo_copy_name_fmt
import poskmp.shared.generated.resources.aguinaldo_delete_confirm_fmt
import poskmp.shared.generated.resources.aguinaldo_delete_title
import poskmp.shared.generated.resources.aguinaldo_deleted_message
import poskmp.shared.generated.resources.aguinaldo_deleting_button
import poskmp.shared.generated.resources.aguinaldo_duplicate_desc
import poskmp.shared.generated.resources.aguinaldo_duplicated_message
import poskmp.shared.generated.resources.aguinaldo_error_delete_failed
import poskmp.shared.generated.resources.aguinaldo_error_duplicate_failed
import poskmp.shared.generated.resources.aguinaldo_error_duplicate_pictures
import poskmp.shared.generated.resources.aguinaldo_items_count_fmt
import poskmp.shared.generated.resources.aguinaldo_product_missing_badge
import poskmp.shared.generated.resources.aguinaldo_product_missing_label
import poskmp.shared.generated.resources.aguinaldo_quote_action
import poskmp.shared.generated.resources.aguinaldo_saved_message
import poskmp.shared.generated.resources.aguinaldos_empty_search
import poskmp.shared.generated.resources.aguinaldos_empty_subtitle
import poskmp.shared.generated.resources.aguinaldos_empty_title
import poskmp.shared.generated.resources.aguinaldos_search_placeholder
import poskmp.shared.generated.resources.cancel
import poskmp.shared.generated.resources.card_giftcard
import poskmp.shared.generated.resources.check
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.close_button
import poskmp.shared.generated.resources.content_copy
import poskmp.shared.generated.resources.delete
import poskmp.shared.generated.resources.delete_button
import poskmp.shared.generated.resources.delete_desc
import poskmp.shared.generated.resources.edit
import poskmp.shared.generated.resources.edit_desc
import poskmp.shared.generated.resources.price
import poskmp.shared.generated.resources.retail_price
import poskmp.shared.generated.resources.warning

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AguinaldosSection(
    viewModel: AguinaldosViewModel,
    isCompact: Boolean,
    onAddAguinaldoToTicket: (name: String, unitPrice: Double, unitCost: Double, quantity: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pictureLoader = koinInject<AguinaldoPictureLoader>()
    var viewerState by remember { mutableStateOf<Pair<ComputedAguinaldo, Int>?>(null) }
    val listState = rememberLazyListState()
    val missingProductLabel = stringResource(Res.string.aguinaldo_product_missing_label)
    val duplicatePicturesError = stringResource(Res.string.aguinaldo_error_duplicate_pictures)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Focusable anchor so detail-pane navigation does not auto-focus the search field on Android
        Box(modifier = Modifier.size(0.dp).focusable())
        uiState.bannerMessage?.let { message ->
            val isError = message is AguinaldoBannerMessage.DeleteError ||
                message is AguinaldoBannerMessage.DuplicateError
            val text = when (message) {
                AguinaldoBannerMessage.Saved -> stringResource(Res.string.aguinaldo_saved_message)
                AguinaldoBannerMessage.Duplicated -> stringResource(Res.string.aguinaldo_duplicated_message)
                AguinaldoBannerMessage.Deleted -> stringResource(Res.string.aguinaldo_deleted_message)
                is AguinaldoBannerMessage.DuplicateError ->
                    message.rawMessage?.takeIf { it.isNotBlank() }
                        ?: stringResource(Res.string.aguinaldo_error_duplicate_failed)
                is AguinaldoBannerMessage.DeleteError ->
                    message.rawMessage?.takeIf { it.isNotBlank() }
                        ?: stringResource(Res.string.aguinaldo_error_delete_failed)
            }
            AguinaldoFeedbackBanner(
                message = text,
                isError = isError,
                onDismiss = { viewModel.clearBannerMessage() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )
        }

        AppSearchBar(
            query = uiState.searchQuery,
            onQueryChange = { viewModel.onSearchQueryChange(it) },
            placeholder = stringResource(Res.string.aguinaldos_search_placeholder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            onClear = { viewModel.onSearchQueryChange("") },
            onSearchAction = { keyboardController?.hide() }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ContainedLoadingIndicator()
                    }
                }

                uiState.filteredAguinaldos.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.widthIn(max = 420.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.card_giftcard),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (uiState.searchQuery.isBlank()) {
                                    stringResource(Res.string.aguinaldos_empty_title)
                                } else {
                                    stringResource(
                                        Res.string.aguinaldos_empty_search,
                                        uiState.searchQuery.trim()
                                    )
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            if (uiState.searchQuery.isBlank()) {
                                Text(
                                    text = stringResource(Res.string.aguinaldos_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (isCompact) 96.dp else 120.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.filteredAguinaldos,
                            key = { _, computed -> computed.aguinaldo.id }
                        ) { index, computed ->
                            val copiedName = stringResource(
                                Res.string.aguinaldo_copy_name_fmt,
                                computed.aguinaldo.name
                            )
                            AguinaldoListCard(
                                computed = computed,
                                pictureLoader = pictureLoader,
                                shape = singleColumnListItemShape(
                                    index = index,
                                    totalCount = uiState.filteredAguinaldos.size
                                ),
                                isDuplicatingThis = uiState.duplicatingAguinaldoId == computed.aguinaldo.id,
                                isDuplicateEnabled = uiState.duplicatingAguinaldoId == null,
                                onPictureClick = { picIndex ->
                                    viewerState = computed to picIndex
                                },
                                onQuoteClick = {
                                    viewModel.openQuoteDialog(
                                        computed = computed,
                                        missingProductLabel = missingProductLabel
                                    )
                                },
                                onEditClick = { viewModel.openEditDialog(computed) },
                                onDuplicateClick = {
                                    viewModel.duplicateAguinaldo(
                                        computed = computed,
                                        copiedName = copiedName,
                                        pictureLoadErrorMessage = duplicatePicturesError
                                    )
                                },
                                onDeleteClick = { viewModel.requestDelete(computed) }
                            )
                        }
                    }

                    AppVerticalScrollbar(
                        state = listState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }

    uiState.aguinaldoToDelete?.let { target ->
        AguinaldoDeleteConfirmationDialog(
            aguinaldoName = target.aguinaldo.name,
            isDeleting = uiState.isDeleting,
            onDismiss = { viewModel.dismissDelete() },
            onConfirm = { viewModel.confirmDelete() }
        )
    }

    if (uiState.isFormOpen) {
        AguinaldoFormDialog(
            uiState = uiState,
            onDismiss = { viewModel.dismissFormDialog() },
            onNameChange = { viewModel.onDraftNameChange(it) },
            onPickerSearchQueryChange = { viewModel.onPickerSearchQueryChange(it) },
            onToggleProduct = { product -> viewModel.toggleProductInDraft(product) },
            onNextStep = { viewModel.proceedToConfigureStep() },
            onPreviousStep = { viewModel.backToSelectProductsStep() },
            onTargetPriceChange = { viewModel.onDraftTargetPriceChange(it) },
            onItemPiecesChange = { productId, text ->
                viewModel.updateDraftItemPieces(
                    productId,
                    text
                )
            },
            onItemTierChange = { productId, tier ->
                viewModel.updateDraftItemTier(
                    productId,
                    tier
                )
            },
            onRemoveItem = { productId -> viewModel.removeDraftItem(productId) },
            onSave = { viewModel.saveDraft() },
            pictureLoader = pictureLoader,
            onPicturesPicked = { viewModel.onPicturesPicked(it) },
            onPictureCaptured = { viewModel.onPictureCaptured(it) },
            onPictureSelectionError = { viewModel.onPictureSelectionError(it) },
            onRemovePicture = { viewModel.removeDraftPicture(it) },
            onClearPictureError = { viewModel.clearPictureError() }
        )
    }

    if (uiState.quoteTarget != null) {
        AguinaldoQuoteDialog(
            uiState = uiState,
            pictureLoader = pictureLoader,
            onDismiss = { viewModel.dismissQuoteDialog() },
            onQuantityChange = { viewModel.onQuoteQuantityChange(it) },
            onSelectTab = { tab ->
                viewModel.selectQuoteTab(
                    tab = tab,
                    missingProductLabel = missingProductLabel
                )
            },
            onPrint = { viewModel.printQuoteReceipt() },
            onShare = { title -> viewModel.shareQuoteReceipt(title) },
            onSavePng = { viewModel.saveQuotePng() },
            onClearActionMessage = { viewModel.clearQuoteActionMessage() },
            onAddToTicket = { name, unitPrice, unitCost, quantity ->
                viewModel.dismissQuoteDialog()
                onAddAguinaldoToTicket(name, unitPrice, unitCost, quantity)
            }
        )
    }

    viewerState?.let { (target, initialIndex) ->
        val sources = remember(target.aguinaldo.pictures) {
            target.aguinaldo.pictures
                .take(MAX_AGUINALDO_PICTURES)
                .map { it.toPictureSource() }
        }
        if (sources.isNotEmpty()) {
            AguinaldoPictureViewerDialog(
                pictures = sources,
                initialIndex = initialIndex,
                title = target.aguinaldo.name,
                pictureLoader = pictureLoader,
                onDismiss = { viewerState = null }
            )
        }
    }
}

@Composable
private fun AguinaldoListCard(
    computed: ComputedAguinaldo,
    pictureLoader: AguinaldoPictureLoader?,
    shape: Shape,
    isDuplicatingThis: Boolean,
    isDuplicateEnabled: Boolean,
    onPictureClick: (Int) -> Unit,
    onQuoteClick: () -> Unit,
    onEditClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val totalPieces = computed.items.sumOf { it.item.pieces }
    val hasUnavailableProducts =
        computed.items.any { it.isProductMissing || it.product?.activo == 0L }

    Card(
        onClick = onQuoteClick,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = computed.aguinaldo.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            Res.string.aguinaldo_items_count_fmt,
                            computed.items.size,
                            formatPieceCount(totalPieces)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasUnavailableProducts) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.warning),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(Res.string.aguinaldo_product_missing_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.End

                ) {
                    Text(
                        text = stringResource(
                            Res.string.aguinaldo_card_sale_price_fmt,
                            computed.finalSalePrice.formatPrice()
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = googleFlexNumeric,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(
                            Res.string.aguinaldo_card_subtotal_fmt,
                            computed.productsSubtotal.formatPrice()
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                }
            }

            if (computed.aguinaldo.pictures.isNotEmpty()) {
                AguinaldoPictureStrip(
                    pictures = computed.aguinaldo.pictures,
                    pictureLoader = pictureLoader,
                    onPictureClick = onPictureClick,
                    thumbnailSize = 44.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            painter = painterResource(Res.drawable.delete),
                            contentDescription = stringResource(Res.string.delete_desc),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    IconButton(
                        onClick = onDuplicateClick,
                        enabled = isDuplicateEnabled
                    ) {
                        if (isDuplicatingThis) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                painter = painterResource(Res.drawable.content_copy),
                                contentDescription = stringResource(Res.string.aguinaldo_duplicate_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditClick,
                        content = {
                            Icon(
                                painter = painterResource(Res.drawable.edit),
                                contentDescription = stringResource(Res.string.delete_desc),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stringResource(Res.string.edit_desc)
                            )
                        }
                    )
                    FilledTonalButton(
                        onClick = onQuoteClick,
                        content = {
                            Icon(
                                painter = painterResource(Res.drawable.price),
                                contentDescription = stringResource(Res.string.retail_price),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stringResource(Res.string.aguinaldo_quote_action)
                            )
                        }
                    )
                }





            }
        }
    }
}

@Composable
internal fun singleColumnListItemShape(
    index: Int,
    totalCount: Int
): Shape = when {
    totalCount <= 1 -> ShapeDefaults.cardShape
    index == 0 -> ShapeDefaults.topListItemShape
    index == totalCount - 1 -> ShapeDefaults.bottomListItemShape
    else -> ShapeDefaults.middleListItemShape
}

@Composable
internal fun AguinaldoFeedbackBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            Color(0xFF10B981).copy(alpha = 0.14f)
        },
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(if (isError) Res.drawable.warning else Res.drawable.check),
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF10B981),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else Color(
                    0xFF065F46
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.close),
                    contentDescription = stringResource(Res.string.close_button),
                    tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else Color(
                        0xFF065F46
                    ),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AguinaldoDeleteConfirmationDialog(
    aguinaldoName: String,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth(),
        shape = ShapeDefaults.cardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = {
            Text(
                text = stringResource(Res.string.aguinaldo_delete_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.aguinaldo_delete_confirm_fmt, aguinaldoName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting
            ) {
                Text(stringResource(Res.string.cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(
                    if (isDeleting) {
                        stringResource(Res.string.aguinaldo_deleting_button)
                    } else {
                        stringResource(Res.string.delete_button)
                    }
                )
            }
        }
    )
}
