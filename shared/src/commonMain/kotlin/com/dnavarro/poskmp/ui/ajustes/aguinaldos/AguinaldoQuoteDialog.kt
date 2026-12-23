package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.domain.model.AguinaldoQuote
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.ui.venta.ReceiptDocumentPreview
import com.dnavarro.poskmp.util.connectedToggleButtonShapes
import com.dnavarro.poskmp.util.formatPrice
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.aguinaldo_error_invalid_quantity
import poskmp.shared.generated.resources.aguinaldo_error_unknown
import poskmp.shared.generated.resources.aguinaldo_labor_summary_label
import poskmp.shared.generated.resources.aguinaldo_product_missing_label
import poskmp.shared.generated.resources.aguinaldo_products_subtotal_label
import poskmp.shared.generated.resources.aguinaldo_quote_add_to_ticket_button
import poskmp.shared.generated.resources.aguinaldo_quote_breakdown_title
import poskmp.shared.generated.resources.aguinaldo_quote_copied_message
import poskmp.shared.generated.resources.aguinaldo_quote_deleted_warning
import poskmp.shared.generated.resources.aguinaldo_quote_generate_receipt_button
import poskmp.shared.generated.resources.aguinaldo_quote_leftover_pieces_fmt
import poskmp.shared.generated.resources.aguinaldo_quote_missing_product_warning
import poskmp.shared.generated.resources.aguinaldo_quote_no_leftover
import poskmp.shared.generated.resources.aguinaldo_quote_packages_na
import poskmp.shared.generated.resources.aguinaldo_quote_packages_needed_fmt
import poskmp.shared.generated.resources.aguinaldo_quote_print_button
import poskmp.shared.generated.resources.aguinaldo_quote_print_error
import poskmp.shared.generated.resources.aguinaldo_quote_print_success
import poskmp.shared.generated.resources.aguinaldo_quote_printing_button
import poskmp.shared.generated.resources.aguinaldo_quote_quantity_label
import poskmp.shared.generated.resources.aguinaldo_quote_quantity_placeholder
import poskmp.shared.generated.resources.aguinaldo_quote_receipt_tab
import poskmp.shared.generated.resources.aguinaldo_quote_required_pieces_fmt
import poskmp.shared.generated.resources.aguinaldo_quote_save_png_button
import poskmp.shared.generated.resources.aguinaldo_quote_saved_image_fmt
import poskmp.shared.generated.resources.aguinaldo_quote_share_button
import poskmp.shared.generated.resources.aguinaldo_quote_share_error
import poskmp.shared.generated.resources.aguinaldo_quote_summary_tab
import poskmp.shared.generated.resources.aguinaldo_quote_title
import poskmp.shared.generated.resources.aguinaldo_quote_total_to_charge_label
import poskmp.shared.generated.resources.aguinaldo_quote_unit_price_label
import poskmp.shared.generated.resources.close_button
import poskmp.shared.generated.resources.print
import poskmp.shared.generated.resources.save
import poskmp.shared.generated.resources.share
import poskmp.shared.generated.resources.shopping_cart
import poskmp.shared.generated.resources.warning
import com.dnavarro.poskmp.ui.components.AppDialog

@Composable
fun AguinaldoQuoteDialog(
    uiState: AguinaldosUiState,
    onDismiss: () -> Unit,
    onQuantityChange: (String) -> Unit,
    onSelectTab: (AguinaldoQuoteTab) -> Unit,
    onPrint: () -> Unit,
    onShare: (title: String) -> Unit,
    onSavePng: () -> Unit,
    onClearActionMessage: () -> Unit,
    onAddToTicket: (name: String, unitPrice: Double, unitCost: Double, quantity: Int) -> Unit,
    pictureLoader: AguinaldoPictureLoader? = null
) {
    val target = uiState.quoteTarget ?: return
    val currentQuote = uiState.currentQuote
    val quoteTitle = stringResource(Res.string.aguinaldo_quote_title)
    var viewerPictureIndex by remember { mutableStateOf<Int?>(null) }
    val tabs = listOf(
        AguinaldoQuoteTab.SUMMARY to stringResource(Res.string.aguinaldo_quote_summary_tab),
        AguinaldoQuoteTab.RECEIPT to stringResource(Res.string.aguinaldo_quote_receipt_tab)
    )

    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = 780.dp),
            shape = ShapeDefaults.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 640.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = quoteTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = target.aguinaldo.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            QuoteTabToggleGroup(
                                tabs = tabs,
                                selectedTab = uiState.quoteTab,
                                hasQuote = currentQuote != null,
                                onSelectTab = onSelectTab,
                                modifier = Modifier.width(280.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = quoteTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = target.aguinaldo.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        QuoteTabToggleGroup(
                            tabs = tabs,
                            selectedTab = uiState.quoteTab,
                            hasQuote = currentQuote != null,
                            onSelectTab = onSelectTab,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (uiState.isQuoteTargetDeleted) {
                        QuoteWarningBanner(
                            message = stringResource(Res.string.aguinaldo_quote_deleted_warning)
                        )
                    }

                    when (uiState.quoteTab) {
                        AguinaldoQuoteTab.SUMMARY -> {
                            QuoteSummaryContent(
                                uiState = uiState,
                                currentQuote = currentQuote,
                                isWide = isWide,
                                pictureLoader = pictureLoader,
                                onPictureClick = { viewerPictureIndex = it },
                                onQuantityChange = onQuantityChange,
                                onGenerateReceipt = { onSelectTab(AguinaldoQuoteTab.RECEIPT) },
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                            )
                        }

                        AguinaldoQuoteTab.RECEIPT -> {
                            QuoteReceiptContent(
                                uiState = uiState,
                                isWide = isWide,
                                shareTitle = "$quoteTitle - ${target.aguinaldo.name}",
                                onPrint = onPrint,
                                onShare = onShare,
                                onSavePng = onSavePng,
                                onClearActionMessage = onClearActionMessage,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(Res.string.close_button))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (currentQuote != null && !uiState.isQuoteTargetDeleted) {
                                    onAddToTicket(
                                        currentQuote.aguinaldo.aguinaldo.name,
                                        currentQuote.unitPrice,
                                        currentQuote.aguinaldo.totalCost,
                                        currentQuote.quantity
                                    )
                                }
                            },
                            enabled = currentQuote != null && !uiState.isQuoteTargetDeleted
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.shopping_cart),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(Res.string.aguinaldo_quote_add_to_ticket_button))
                        }
                    }
                }
            }
        }
    }

    val activeViewerIndex = viewerPictureIndex
    val pictureSources = remember(target.aguinaldo.pictures) {
        target.aguinaldo.pictures
            .take(MAX_AGUINALDO_PICTURES)
            .map { it.toPictureSource() }
    }
    if (activeViewerIndex != null && pictureSources.isNotEmpty()) {
        AguinaldoPictureViewerDialog(
            pictures = pictureSources,
            initialIndex = activeViewerIndex,
            title = target.aguinaldo.name,
            pictureLoader = pictureLoader,
            onDismiss = { viewerPictureIndex = null }
        )
    }
}

@Composable
private fun QuoteTabToggleGroup(
    tabs: List<Pair<AguinaldoQuoteTab, String>>,
    selectedTab: AguinaldoQuoteTab,
    hasQuote: Boolean,
    onSelectTab: (AguinaldoQuoteTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
    ) {
        tabs.forEachIndexed { index, (tab, label) ->
            val isSelected = selectedTab == tab
            val tabEnabled = tab == AguinaldoQuoteTab.SUMMARY || hasQuote
            ToggleButton(
                checked = isSelected,
                onCheckedChange = { if (tabEnabled) onSelectTab(tab) },
                enabled = tabEnabled,
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.Tab },
                shapes = connectedToggleButtonShapes(index, tabs.size)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuoteWarningBanner(message: String) {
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
private fun QuoteSummaryContent(
    uiState: AguinaldosUiState,
    currentQuote: AguinaldoQuote?,
    isWide: Boolean,
    pictureLoader: AguinaldoPictureLoader?,
    onPictureClick: (Int) -> Unit,
    onQuantityChange: (String) -> Unit,
    onGenerateReceipt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val target = uiState.quoteTarget ?: return
    val hasUnavailableProducts = target.items.any { it.isProductMissing || it.product?.activo == 0L }
    val attachedPictures = target.aguinaldo.pictures.take(MAX_AGUINALDO_PICTURES)

    if (isWide) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left column: Breakdown list
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasUnavailableProducts) {
                    QuoteWarningBanner(
                        message = stringResource(Res.string.aguinaldo_quote_missing_product_warning)
                    )
                }

                if (currentQuote != null) {
                    Text(
                        text = stringResource(Res.string.aguinaldo_quote_breakdown_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    QuoteBreakdownCards(
                        currentQuote = currentQuote,
                        isWide = true
                    )
                }
            }

            // Right column: Quantity, Totals, Receipt button
            Column(
                modifier = Modifier
                    .weight(0.85f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuoteQuantityField(
                    quantityText = uiState.quoteQuantityText,
                    hasError = uiState.quoteError != null,
                    onQuantityChange = onQuantityChange
                )

                if (attachedPictures.isNotEmpty()) {
                    AguinaldoPictureStrip(
                        pictures = attachedPictures,
                        pictureLoader = pictureLoader,
                        onPictureClick = onPictureClick,
                        thumbnailSize = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (currentQuote != null) {
                    QuoteTotalsSummaryCard(currentQuote = currentQuote)

                    FilledTonalButton(
                        onClick = onGenerateReceipt,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(Res.string.aguinaldo_quote_generate_receipt_button))
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasUnavailableProducts) {
                QuoteWarningBanner(
                    message = stringResource(Res.string.aguinaldo_quote_missing_product_warning)
                )
            }

            QuoteQuantityField(
                quantityText = uiState.quoteQuantityText,
                hasError = uiState.quoteError != null,
                onQuantityChange = onQuantityChange
            )

            if (attachedPictures.isNotEmpty()) {
                AguinaldoPictureStrip(
                    pictures = attachedPictures,
                    pictureLoader = pictureLoader,
                    onPictureClick = onPictureClick,
                    thumbnailSize = 48.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (currentQuote != null) {
                Text(
                    text = stringResource(Res.string.aguinaldo_quote_breakdown_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                QuoteBreakdownCards(
                    currentQuote = currentQuote,
                    isWide = false
                )

                QuoteTotalsSummaryCard(currentQuote = currentQuote)

                FilledTonalButton(
                    onClick = onGenerateReceipt,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(Res.string.aguinaldo_quote_generate_receipt_button))
                }
            }
        }
    }
}

@Composable
private fun QuoteQuantityField(
    quantityText: String,
    hasError: Boolean,
    onQuantityChange: (String) -> Unit
) {
    OutlinedTextField(
        value = quantityText,
        onValueChange = onQuantityChange,
        label = { Text(stringResource(Res.string.aguinaldo_quote_quantity_label)) },
        placeholder = { Text(stringResource(Res.string.aguinaldo_quote_quantity_placeholder)) },
        isError = hasError,
        supportingText = if (hasError) {
            { Text(stringResource(Res.string.aguinaldo_error_invalid_quantity)) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun QuoteBreakdownCards(
    currentQuote: AguinaldoQuote,
    isWide: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        currentQuote.lines.forEachIndexed { index, line ->
            val computedItem = currentQuote.aguinaldo.items.getOrNull(index)
            val isMissing = computedItem?.isProductMissing == true
            val displayName = if (isMissing) {
                stringResource(Res.string.aguinaldo_product_missing_label)
            } else {
                line.productName.ifBlank { stringResource(Res.string.aguinaldo_product_missing_label) }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = singleColumnListItemShape(
                    index = index,
                    totalCount = currentQuote.lines.size
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    Res.string.aguinaldo_quote_required_pieces_fmt,
                                    formatPieceCount(line.totalPiecesRequired),
                                    formatPieceCount(line.piecesPerAguinaldo)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isMissing) {
                                    stringResource(Res.string.aguinaldo_quote_packages_na)
                                } else {
                                    stringResource(
                                        Res.string.aguinaldo_quote_packages_needed_fmt,
                                        line.requiredPackages
                                    )
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End
                            )
                            if (!isMissing) {
                                Text(
                                    text = if (line.leftoverPieces > 0.0) {
                                        stringResource(
                                            Res.string.aguinaldo_quote_leftover_pieces_fmt,
                                            formatPieceCount(line.leftoverPieces)
                                        )
                                    } else {
                                        stringResource(Res.string.aguinaldo_quote_no_leftover)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (line.leftoverPieces > 0.0) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                Res.string.aguinaldo_quote_required_pieces_fmt,
                                formatPieceCount(line.totalPiecesRequired),
                                formatPieceCount(line.piecesPerAguinaldo)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isMissing) {
                                    stringResource(Res.string.aguinaldo_quote_packages_na)
                                } else {
                                    stringResource(
                                        Res.string.aguinaldo_quote_packages_needed_fmt,
                                        line.requiredPackages
                                    )
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!isMissing) {
                                Text(
                                    text = if (line.leftoverPieces > 0.0) {
                                        stringResource(
                                            Res.string.aguinaldo_quote_leftover_pieces_fmt,
                                            formatPieceCount(line.leftoverPieces)
                                        )
                                    } else {
                                        stringResource(Res.string.aguinaldo_quote_no_leftover)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (line.leftoverPieces > 0.0) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun QuoteTotalsSummaryCard(currentQuote: AguinaldoQuote) {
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
            QuoteTotalRow(
                label = stringResource(Res.string.aguinaldo_quote_unit_price_label),
                value = "$${currentQuote.unitPrice.formatPrice()}"
            )
            QuoteTotalRow(
                label = stringResource(Res.string.aguinaldo_products_subtotal_label),
                value = "$${(currentQuote.aguinaldo.productsSubtotal * currentQuote.quantity).formatPrice()}"
            )
            QuoteTotalRow(
                label = stringResource(Res.string.aguinaldo_labor_summary_label),
                value = "$${(currentQuote.aguinaldo.laborCost * currentQuote.quantity).formatPrice()}"
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.aguinaldo_quote_total_to_charge_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$${currentQuote.totalAmount.formatPrice()}",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = googleFlexNumeric,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun QuoteReceiptContent(
    uiState: AguinaldosUiState,
    isWide: Boolean,
    shareTitle: String,
    onPrint: () -> Unit,
    onShare: (title: String) -> Unit,
    onSavePng: () -> Unit,
    onClearActionMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val document = uiState.receiptPreviewDocument ?: return
    val unknownError = stringResource(Res.string.aguinaldo_error_unknown)

    val actionBanner: (@Composable () -> Unit)? = uiState.quoteActionMessage?.let { actionMessage ->
        {
            val (text, isError) = when (actionMessage) {
                AguinaldoQuoteActionMessage.Copied ->
                    stringResource(Res.string.aguinaldo_quote_copied_message) to false
                is AguinaldoQuoteActionMessage.Shared ->
                    actionMessage.text to false
                is AguinaldoQuoteActionMessage.SavedImage ->
                    stringResource(Res.string.aguinaldo_quote_saved_image_fmt, actionMessage.pathOrFileName) to false
                AguinaldoQuoteActionMessage.PrintSuccess ->
                    stringResource(Res.string.aguinaldo_quote_print_success) to false
                is AguinaldoQuoteActionMessage.PrintError ->
                    stringResource(
                        Res.string.aguinaldo_quote_print_error,
                        actionMessage.rawMessage?.takeIf { it.isNotBlank() } ?: unknownError
                    ) to true
                is AguinaldoQuoteActionMessage.ShareError ->
                    stringResource(
                        Res.string.aguinaldo_quote_share_error,
                        actionMessage.rawMessage?.takeIf { it.isNotBlank() } ?: unknownError
                    ) to true
            }

            AguinaldoFeedbackBanner(
                message = text,
                isError = isError,
                onDismiss = onClearActionMessage,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (isWide) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actionBanner?.invoke()

                QuotePrintButton(
                    isPrinting = uiState.isPrintingReceipt,
                    onClick = onPrint,
                    modifier = Modifier.fillMaxWidth()
                )
                QuoteShareButton(
                    onClick = { onShare(shareTitle) },
                    modifier = Modifier.fillMaxWidth()
                )
                QuoteSavePngButton(
                    onClick = onSavePng,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ReceiptDocumentPreview(receipt = document)
                }
            }
        }
    } else {
        Column(
            modifier = modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            actionBanner?.invoke()

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuotePrintButton(
                    isPrinting = uiState.isPrintingReceipt,
                    onClick = onPrint
                )
                QuoteShareButton(onClick = { onShare(shareTitle) })
                QuoteSavePngButton(onClick = onSavePng)
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ReceiptDocumentPreview(receipt = document)
                }
            }
        }
    }
}

@Composable
private fun QuotePrintButton(
    isPrinting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = !isPrinting,
        modifier = modifier
    ) {
        if (isPrinting) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                painter = painterResource(Res.drawable.print),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            if (isPrinting) {
                stringResource(Res.string.aguinaldo_quote_printing_button)
            } else {
                stringResource(Res.string.aguinaldo_quote_print_button)
            }
        )
    }
}

@Composable
private fun QuoteShareButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            painter = painterResource(Res.drawable.share),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(Res.string.aguinaldo_quote_share_button))
    }
}

@Composable
private fun QuoteSavePngButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            painter = painterResource(Res.drawable.save),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(Res.string.aguinaldo_quote_save_png_button))
    }
}

@Composable
private fun QuoteTotalRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
