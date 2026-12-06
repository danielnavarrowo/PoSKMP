package com.dnavarro.poskmp.ui

import androidx.compose.animation.AnimatedVisibility
import com.dnavarro.poskmp.domain.model.PriceRoundingConfig
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.ui.components.AppVerticalScrollbar
import com.dnavarro.poskmp.ui.components.ProductSimpleCard
import com.dnavarro.poskmp.ui.components.ProductTableHeaderRow
import com.dnavarro.poskmp.ui.components.ProductTableRow
import com.dnavarro.poskmp.ui.productos.DEFAULT_PRODUCT_TABLE_COLUMNS
import com.dnavarro.poskmp.ui.productos.DEFAULT_PRODUCT_TABLE_COLUMN_ORDER
import com.dnavarro.poskmp.ui.productos.FavoriteFilterOption
import com.dnavarro.poskmp.ui.productos.ProductTableColumn
import com.dnavarro.poskmp.ui.productos.ProductosViewModel
import com.dnavarro.poskmp.ui.productos.StatusFilterOption
import com.dnavarro.poskmp.ui.productos.resolveActiveProductTableColumns
import com.dnavarro.poskmp.util.PlatformBackHandler
import com.dnavarro.poskmp.util.SoundManager
import com.dnavarro.poskmp.util.formatPrice
import com.dnavarro.poskmp.util.isAndroid
import com.dnavarro.poskmp.util.resetScroll
import com.dnavarro.poskmp.util.scrollItemIntoView
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.add
import poskmp.shared.generated.resources.apply_filters_button
import poskmp.shared.generated.resources.barcode_scanner
import poskmp.shared.generated.resources.bulk_op_change_category_title
import poskmp.shared.generated.resources.bulk_op_change_pieces_title
import poskmp.shared.generated.resources.bulk_op_change_prices_title
import poskmp.shared.generated.resources.bulk_op_deactivate_title
import poskmp.shared.generated.resources.bulk_op_delete_title
import poskmp.shared.generated.resources.bulk_op_mark_as_favorite_title
import poskmp.shared.generated.resources.category
import poskmp.shared.generated.resources.check
import poskmp.shared.generated.resources.clear_desc
import poskmp.shared.generated.resources.clear_selection_desc
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.columns_reorder_hint
import poskmp.shared.generated.resources.columns_reorder_hint_touch
import poskmp.shared.generated.resources.columns_section_title
import poskmp.shared.generated.resources.delete
import poskmp.shared.generated.resources.drag_indicator
import poskmp.shared.generated.resources.edit
import poskmp.shared.generated.resources.expand_more
import poskmp.shared.generated.resources.filter
import poskmp.shared.generated.resources.filter_and_sort_title
import poskmp.shared.generated.resources.filter_category_all
import poskmp.shared.generated.resources.filter_category_title
import poskmp.shared.generated.resources.filter_favorite_all
import poskmp.shared.generated.resources.filter_favorite_only
import poskmp.shared.generated.resources.filter_favorite_title
import poskmp.shared.generated.resources.filter_non_favorite_only
import poskmp.shared.generated.resources.filter_off
import poskmp.shared.generated.resources.filter_on
import poskmp.shared.generated.resources.filter_status_active_only
import poskmp.shared.generated.resources.filter_status_all
import poskmp.shared.generated.resources.filter_status_inactive_only
import poskmp.shared.generated.resources.filter_status_title
import poskmp.shared.generated.resources.header_category
import poskmp.shared.generated.resources.header_codes
import poskmp.shared.generated.resources.header_cost
import poskmp.shared.generated.resources.header_delivery_margin
import poskmp.shared.generated.resources.header_delivery_price
import poskmp.shared.generated.resources.header_last_sale
import poskmp.shared.generated.resources.header_pieces
import poskmp.shared.generated.resources.header_product_name
import poskmp.shared.generated.resources.header_retail_margin
import poskmp.shared.generated.resources.header_retail_price
import poskmp.shared.generated.resources.header_total_sales
import poskmp.shared.generated.resources.header_wholesale_margin
import poskmp.shared.generated.resources.info
import poskmp.shared.generated.resources.new_product_button
import poskmp.shared.generated.resources.new_product_button_desktop
import poskmp.shared.generated.resources.no_category
import poskmp.shared.generated.resources.no_products_registered
import poskmp.shared.generated.resources.numbers
import poskmp.shared.generated.resources.price
import poskmp.shared.generated.resources.product_admin_title
import poskmp.shared.generated.resources.remove
import poskmp.shared.generated.resources.reset_filters
import poskmp.shared.generated.resources.sad_face
import poskmp.shared.generated.resources.scan_with_camera_desc
import poskmp.shared.generated.resources.search
import poskmp.shared.generated.resources.search_desc
import poskmp.shared.generated.resources.search_placeholder
import poskmp.shared.generated.resources.selected_products_count
import poskmp.shared.generated.resources.selection_tray_collapse_desc
import poskmp.shared.generated.resources.selection_tray_expand_desc
import poskmp.shared.generated.resources.sort_field_created_at
import poskmp.shared.generated.resources.sort_field_updated_at
import poskmp.shared.generated.resources.sort_order_asc
import poskmp.shared.generated.resources.sort_order_desc
import poskmp.shared.generated.resources.sort_order_section_title
import poskmp.shared.generated.resources.sort_section_title
import poskmp.shared.generated.resources.star
import poskmp.shared.generated.resources.unselect_product_desc
import poskmp.shared.generated.resources.wholesale
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

enum class ProductSortField {
    CODIGO, NOMBRE, CATEGORIA, PIEZAS, COSTO, MAYOREO, PRECIO, DOMICILIO, MARGEN_VENTA, MARGEN_MAYOREO, MARGEN_DOMICILIO, VENTAS_TOTALES, ULTIMA_VENTA, FECHA_CREACION, FECHA_ACTUALIZACION
}

enum class ProductSortOrder {
    ASC, DESC
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProductosScreen(
    viewModel: ProductosViewModel,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    refocusTrigger: Int = 0,
    searchFocusTrigger: Int = 0,
    onSearchFocusHandled: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery = uiState.searchQuery
    val sortedProducts = uiState.sortedProducts
    val sortField = uiState.sortField
    val sortOrder = uiState.sortOrder
    val showProductDialogFor = uiState.showProductDialogFor
    val showBulkModificationFor = uiState.showBulkModificationFor
    val selectedProductIds = uiState.selectedProductIds

    val searchQueryState = rememberTextFieldState(searchQuery)
    var lastEmittedQuery by remember { mutableStateOf(searchQuery) }
    val isSearchNotEmpty by remember { computedStateOf { searchQueryState.text.isNotEmpty() } }

    var selectedProductId by remember { mutableStateOf<String?>(null) }
    var selectedProductIndex by remember { mutableIntStateOf(-1) }
    var selectionAnchorIndex by remember { mutableIntStateOf(-1) }
    var shiftBaseSelectedIds by remember { mutableStateOf<Set<String>?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(selectedProductIds) {
        if (selectedProductIds.isEmpty()) {
            shiftBaseSelectedIds = null
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery != lastEmittedQuery && searchQueryState.text.toString() != searchQuery) {
            lastEmittedQuery = searchQuery
            searchQueryState.setTextAndPlaceCursorAtEnd(searchQuery)
            selectedProductId = null
            selectedProductIndex = -1
            selectionAnchorIndex = -1
            shiftBaseSelectedIds = null
            listState.resetScroll(coroutineScope)
        }
    }

    LaunchedEffect(searchQueryState) {
        snapshotFlow { searchQueryState.text.toString() }.collectLatest { query ->
            if (query != lastEmittedQuery) {
                if (query.isNotEmpty()) {
                    delay(200.milliseconds)
                }
                lastEmittedQuery = query
                selectedProductId = null
                selectedProductIndex = -1
                selectionAnchorIndex = -1
                shiftBaseSelectedIds = null
                viewModel.onSearchQueryChanged(query)
                listState.resetScroll(coroutineScope)
            }
        }
    }

    var isFabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var isSelectionTrayExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selectedProductIds.isEmpty()) {
        if (selectedProductIds.isEmpty()) {
            isSelectionTrayExpanded = false
        }
    }
    var showCameraScanner by remember { mutableStateOf(false) }
    var lastScannedProduct by remember { mutableStateOf<Products?>(null) }
    var scannerQuantity by remember { mutableDoubleStateOf(1.0) }
    var cameraScannerFeedback by remember { mutableStateOf<String?>(null) }
    var showFilterBottomSheet by remember { mutableStateOf(false) }
    val fabContainerColor = MaterialTheme.colorScheme.tertiary

    val searchBarFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    fun clearSearch() {
        lastEmittedQuery = ""
        searchQueryState.clearText()
        viewModel.onSearchQueryChanged("")
        selectedProductId = null
        selectedProductIndex = -1
        selectionAnchorIndex = -1
        shiftBaseSelectedIds = null
        listState.resetScroll(coroutineScope)
    }

    fun reclaimSearchBarFocus() {
        if (!isAndroid()) {
            coroutineScope.launch {
                delay(50.milliseconds)
                try {
                    searchBarFocusRequester.requestFocus()
                } catch (_: Exception) {
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!isAndroid()) {
            delay(100.milliseconds)
            try {
                searchBarFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(showProductDialogFor, showBulkModificationFor, showFilterBottomSheet) {
        if (showProductDialogFor == null && showBulkModificationFor == null && !showFilterBottomSheet && !isAndroid()) {
            reclaimSearchBarFocus()
        }
    }

    LaunchedEffect(refocusTrigger) {
        if (refocusTrigger > 0) {
            reclaimSearchBarFocus()
        }
    }

    LaunchedEffect(searchFocusTrigger) {
        if (searchFocusTrigger > 0) {
            try {
                searchBarFocusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Exception) {
            }
            delay(100.milliseconds)
            try {
                searchBarFocusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Exception) {
            }
            delay(150.milliseconds)
            try {
                searchBarFocusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Exception) {
            }
            onSearchFocusHandled()
        }
    }

    LaunchedEffect(
        sortField,
        sortOrder,
        uiState.selectedCategory,
        uiState.statusFilter,
        uiState.favoriteFilter
    ) {
        selectedProductId = null
        selectedProductIndex = -1
        selectionAnchorIndex = -1
        shiftBaseSelectedIds = null
        listState.resetScroll(coroutineScope)
    }

    LaunchedEffect(selectedProductIndex) {
        if (selectedProductIndex in sortedProducts.indices) {
            selectedProductId = sortedProducts[selectedProductIndex].id
            try {
                listState.scrollItemIntoView(selectedProductIndex)
            } catch (_: Exception) {
            }
        } else if (selectedProductIndex == -1) {
            selectedProductId = null
        }
    }

    val currentSortedProducts by rememberUpdatedState(sortedProducts)
    LaunchedEffect(sortedProducts.size, searchQuery, sortField, sortOrder) {
        if (selectedProductId != null) {
            val idx = currentSortedProducts.indexOfFirst { it.id == selectedProductId }
            if (idx != -1) {
                if (selectedProductIndex != idx) {
                    selectedProductIndex = idx
                    selectionAnchorIndex = idx
                    shiftBaseSelectedIds = null
                }
            } else {
                selectedProductId = null
                if (selectedProductIndex >= currentSortedProducts.size) {
                    selectedProductIndex = currentSortedProducts.lastIndex
                    selectionAnchorIndex = currentSortedProducts.lastIndex
                    shiftBaseSelectedIds = null
                }
            }
        } else if (selectedProductIndex >= currentSortedProducts.size) {
            selectedProductIndex = currentSortedProducts.lastIndex
            selectionAnchorIndex = currentSortedProducts.lastIndex
            shiftBaseSelectedIds = null
        }
    }

    val onConfirmSearchOrBarcode: () -> Boolean = {
        if (selectedProductIndex in sortedProducts.indices) {
            val product = sortedProducts[selectedProductIndex]
            selectedProductId = product.id
            viewModel.onShowProductDialog(product)
            true
        } else {
            val trimmed = searchQueryState.text.toString().trim()
            if (trimmed.isNotEmpty()) {
                coroutineScope.launch {
                    val matchingProduct = viewModel.findProductByBarcode(trimmed)
                    if (matchingProduct != null) {
                        clearSearch()
                        selectedProductId = matchingProduct.id
                        viewModel.onShowProductDialog(matchingProduct)
                    }
                }
                true
            } else false
        }
    }

    val handleKeyNavigation: (KeyEvent) -> Boolean = { keyEvent ->
        keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
            Key.Escape -> {
                if (searchQueryState.text.isNotEmpty()) {
                    clearSearch()
                    true
                } else if (selectedProductIndex != -1) {
                    selectedProductIndex = -1
                    selectionAnchorIndex = -1
                    shiftBaseSelectedIds = null
                    listState.resetScroll(coroutineScope)
                    true
                } else false
            }

            Key.F3 -> {
                reclaimSearchBarFocus()
                true
            }

            Key.F10 -> {
                if (uiState.canEditProducts) {
                    viewModel.onShowProductDialog(
                        Products(
                            id = "",
                            codigos = "[]",
                            nombre = "",
                            precio = 0.0,
                            costo = 0.0,
                            categoria = "",
                            activo = 1L,
                            por_peso = 0L,
                            precio_mayoreo = 0.0,
                            es_favorito = 0L,
                            piezas = 1.0,
                            precio_delivery = 0.0,
                            created_at = 0L,
                            updated_at = 0L,
                            sync_state = ""
                        )
                    )
                }
                true
            }

            Key.DirectionDown -> {
                if (sortedProducts.isNotEmpty()) {
                    val prevIndex = selectedProductIndex
                    if (selectedProductIndex < sortedProducts.lastIndex) {
                        selectedProductIndex++
                    } else {
                        selectedProductIndex = sortedProducts.lastIndex
                    }
                    if (keyEvent.isShiftPressed) {
                        if (selectionAnchorIndex == -1) {
                            selectionAnchorIndex = if (prevIndex in sortedProducts.indices) prevIndex else 0
                        }
                        val baseIds = shiftBaseSelectedIds ?: selectedProductIds.also {
                            shiftBaseSelectedIds = it
                        }
                        val start = minOf(selectionAnchorIndex, selectedProductIndex)
                        val end = maxOf(selectionAnchorIndex, selectedProductIndex)
                        val rangeIds = sortedProducts.subList(start, end + 1).map { it.id }.toSet()
                        viewModel.onSetSelectedProductIds(baseIds + rangeIds)
                    } else {
                        selectionAnchorIndex = selectedProductIndex
                        shiftBaseSelectedIds = null
                    }
                    true
                } else false
            }

            Key.DirectionUp -> {
                if (sortedProducts.isNotEmpty()) {
                    val prevIndex = selectedProductIndex
                    if (selectedProductIndex > 0) {
                        selectedProductIndex--
                    } else {
                        selectedProductIndex = 0
                    }
                    if (keyEvent.isShiftPressed) {
                        if (selectionAnchorIndex == -1) {
                            selectionAnchorIndex = if (prevIndex in sortedProducts.indices) prevIndex else 0
                        }
                        val baseIds = shiftBaseSelectedIds ?: selectedProductIds.also {
                            shiftBaseSelectedIds = it
                        }
                        val start = minOf(selectionAnchorIndex, selectedProductIndex)
                        val end = maxOf(selectionAnchorIndex, selectedProductIndex)
                        val rangeIds = sortedProducts.subList(start, end + 1).map { it.id }.toSet()
                        viewModel.onSetSelectedProductIds(baseIds + rangeIds)
                    } else {
                        selectionAnchorIndex = selectedProductIndex
                        shiftBaseSelectedIds = null
                    }
                    true
                } else false
            }

            Key.Spacebar -> {
                if (selectedProductIndex in sortedProducts.indices) {
                    val product = sortedProducts[selectedProductIndex]
                    viewModel.onToggleSelectProduct(product.id)
                    selectionAnchorIndex = selectedProductIndex
                    shiftBaseSelectedIds = null
                    true
                } else false
            }

            Key.Enter, Key.NumPadEnter -> {
                onConfirmSearchOrBarcode()
            }

            else -> false
        }
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        topBar = {
                TopAppBar(
                    title = {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(Res.string.product_admin_title),
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = if (isAndroid()) Modifier.imePadding() else Modifier
                ) {
                    // Menu FAB for Bulk Operations (Appears ABOVE when products are selected)
                    AnimatedVisibility(
                        visible = uiState.canEditProducts && selectedProductIds.isNotEmpty(),
                        enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                                scaleIn(
                                    initialScale = 0.8f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ),
                        exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                                scaleOut(
                                    targetScale = 0.8f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                )
                    ) {
                        PlatformBackHandler(enabled = isFabMenuExpanded) {
                            isFabMenuExpanded = false
                        }
                        FloatingActionButtonMenu(
                            modifier = Modifier.align(Alignment.End).offset(x = 16.dp),
                            expanded = isFabMenuExpanded,
                            button = {
                                ToggleFloatingActionButton(
                                    checked = isFabMenuExpanded,
                                    containerColor = { _ -> fabContainerColor },
                                    onCheckedChange = { isFabMenuExpanded = !isFabMenuExpanded }
                                ) {
                                    val iconRes =
                                        if (isFabMenuExpanded) Res.drawable.close else Res.drawable.edit
                                    Icon(
                                        painter = painterResource(iconRes),
                                        tint = MaterialTheme.colorScheme.onTertiary,
                                        contentDescription = null,
                                        modifier = Modifier.graphicsLayer {
                                            rotationZ = checkedProgress * 180f
                                        }
                                    )
                                }
                            }
                        ) {
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    isFabMenuExpanded = false
                                    viewModel.onShowBulkModificationDialog(BulkProductOperation.CHANGE_PRICES)
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.price),
                                        contentDescription = null
                                    )
                                },
                                text = { Text(stringResource(Res.string.bulk_op_change_prices_title)) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    isFabMenuExpanded = false
                                    viewModel.onShowBulkModificationDialog(BulkProductOperation.CHANGE_CATEGORY)
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.category),
                                        contentDescription = null
                                    )
                                },
                                text = { Text(stringResource(Res.string.bulk_op_change_category_title)) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    isFabMenuExpanded = false
                                    viewModel.onShowBulkModificationDialog(BulkProductOperation.CHANGE_PIECES)
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.numbers),
                                        contentDescription = null
                                    )
                                },
                                text = { Text(stringResource(Res.string.bulk_op_change_pieces_title)) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    isFabMenuExpanded = false
                                    viewModel.onShowBulkModificationDialog(BulkProductOperation.MARK_AS_FAVORITE)
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.star),
                                        contentDescription = null
                                    )
                                },
                                text = { Text(stringResource(Res.string.bulk_op_mark_as_favorite_title)) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    isFabMenuExpanded = false
                                    viewModel.onShowBulkModificationDialog(BulkProductOperation.DEACTIVATE)
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.remove),
                                        contentDescription = null
                                    )
                                },
                                text = { Text(stringResource(Res.string.bulk_op_deactivate_title)) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    isFabMenuExpanded = false
                                    viewModel.onShowBulkModificationDialog(BulkProductOperation.DELETE)
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.delete),
                                        contentDescription = null
                                    )
                                },
                                text = { Text(stringResource(Res.string.bulk_op_delete_title)) },
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    if (isAndroid()) {
                        if (uiState.canEditProducts) {
                            FloatingActionButton(
                                onClick = {
                                    viewModel.onShowProductDialog(
                                        Products(
                                            id = "",
                                            codigos = "[]",
                                            nombre = "",
                                            precio = 0.0,
                                            costo = 0.0,
                                            categoria = "",
                                            activo = 1L,
                                            por_peso = 0L,
                                            precio_mayoreo = 0.0,
                                            es_favorito = 0L,
                                            piezas = 1.0,
                                            precio_delivery = 0.0,
                                            created_at = 0L,
                                            updated_at = 0L,
                                            sync_state = ""
                                        )
                                    )
                                },
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.add),
                                    contentDescription = stringResource(Res.string.new_product_button),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                        }

                        if (isCompact) {
                            LargeFloatingActionButton(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                onClick = { showCameraScanner = true },
                                content = {
                                    Icon(
                                        painter = painterResource(Res.drawable.barcode_scanner),
                                        contentDescription = null,
                                        modifier = Modifier.size(38.dp)
                                    )
                                },
                            )
                        } else {
                            LargeExtendedFloatingActionButton(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = { showCameraScanner = true },
                                icon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.barcode_scanner),
                                        contentDescription = null
                                    )
                                },
                                text = {
                                    Text(stringResource(Res.string.scan_with_camera_desc))
                                }
                            )
                        }
                    } else {
                        if (uiState.canEditProducts) {
                            if (isCompact) {
                                ExtendedFloatingActionButton(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    onClick = {
                                        viewModel.onShowProductDialog(
                                            Products(
                                                id = "",
                                                codigos = "[]",
                                                nombre = "",
                                                precio = 0.0,
                                                costo = 0.0,
                                                categoria = "",
                                                activo = 1L,
                                                por_peso = 0L,
                                                precio_mayoreo = 0.0,
                                                es_favorito = 0L,
                                                piezas = 1.0,
                                                precio_delivery = 0.0,
                                                created_at = 0L,
                                                updated_at = 0L,
                                                sync_state = ""
                                            )
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.add),
                                            contentDescription = null
                                        )
                                    },
                                    text = {
                                        Text(stringResource(Res.string.new_product_button_desktop))
                                    }
                                )
                            } else {
                                LargeExtendedFloatingActionButton(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    onClick = {
                                        viewModel.onShowProductDialog(
                                            Products(
                                                id = "",
                                                codigos = "[]",
                                                nombre = "",
                                                precio = 0.0,
                                                costo = 0.0,
                                                categoria = "",
                                                activo = 1L,
                                                por_peso = 0L,
                                                precio_mayoreo = 0.0,
                                                es_favorito = 0L,
                                                piezas = 1.0,
                                                precio_delivery = 0.0,
                                                created_at = 0L,
                                                updated_at = 0L,
                                                sync_state = ""
                                            )
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.add),
                                            contentDescription = null
                                        )
                                    },
                                    text = {
                                        Text(stringResource(Res.string.new_product_button_desktop))
                                    }
                                )
                            }
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = modifier
                .fillMaxSize()
                .then(
                    Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                )
                .padding(horizontal = 16.dp)
                .then(
                    if (!isAndroid()) {
                        Modifier
                            .onPreviewKeyEvent(handleKeyNavigation)
                    } else Modifier
                )
        ) { innerPadding ->
            val pullToRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                state = pullToRefreshState,
                isRefreshing = uiState.isSyncing,
                onRefresh = { viewModel.refreshSync() },
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullToRefreshState,
                        isRefreshing = uiState.isSyncing,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val selectedProductsForTray = remember(
                        selectedProductIds,
                        uiState.allExistingProducts,
                        uiState.rawProducts
                    ) {
                        uiState.allExistingProducts.ifEmpty { uiState.rawProducts }
                            .filter { it.id in selectedProductIds }
                            .sortedBy { it.nombre.lowercase() }
                    }
                    val selectAllState = remember(sortedProducts, selectedProductIds) {
                        if (sortedProducts.isEmpty() || selectedProductIds.isEmpty()) {
                            ToggleableState.Off
                        } else {
                            val selectedFilteredCount = sortedProducts.count { it.id in selectedProductIds }
                            when {
                                selectedFilteredCount == sortedProducts.size -> ToggleableState.On
                                selectedFilteredCount > 0 -> ToggleableState.Indeterminate
                                else -> ToggleableState.Off
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // SEARCH BAR
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCompact) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(MaterialShapes.Clover8Leaf.toShape())
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TriStateCheckbox(
                                        state = selectAllState,
                                        onClick = {
                                            shiftBaseSelectedIds = null
                                            viewModel.onSelectAllProducts(sortedProducts.map { it.id })
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .height(54.dp)
                                    .weight(1f)
                                    .background(
                                        color = if (isSearchNotEmpty)
                                            MaterialTheme.colorScheme.surfaceContainerLowest
                                        else
                                            MaterialTheme.colorScheme.surfaceContainer,
                                        shape = ShapeDefaults.cardShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.search),
                                        contentDescription = stringResource(Res.string.search_desc),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (!isSearchNotEmpty) {
                                            Text(
                                                text = stringResource(Res.string.search_placeholder),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurface.copy(
                                                        alpha = 0.6f
                                                    )
                                                ),
                                                textAlign = TextAlign.Start
                                            )
                                        }

                                        BasicTextField(
                                            state = searchQueryState,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(searchBarFocusRequester)
                                                .onPreviewKeyEvent(handleKeyNavigation),
                                            keyboardOptions = KeyboardOptions(
                                                imeAction = ImeAction.Search
                                            ),
                                            onKeyboardAction = {
                                                val _ = onConfirmSearchOrBarcode()
                                            },
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Start
                                            ),
                                            lineLimits = TextFieldLineLimits.SingleLine
                                        )
                                    }

                                    if (isSearchNotEmpty) {
                                        IconButton(
                                            modifier = Modifier
                                                .size(32.dp),
                                            onClick = {
                                                clearSearch()
                                                reclaimSearchBarFocus()
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.close),
                                                contentDescription = stringResource(Res.string.clear_desc),
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box {
                                IconButton(
                                    onClick = { showFilterBottomSheet = true },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(MaterialShapes.Cookie4Sided.toShape())
                                        .background(
                                            if (uiState.hasActiveFilters) MaterialTheme.colorScheme.tertiaryContainer
                                            else MaterialTheme.colorScheme.secondaryContainer
                                        ),
                                ) {
                                    Icon(
                                        painter = if (uiState.hasActiveFilters) painterResource(Res.drawable.filter_on)
                                        else painterResource(Res.drawable.filter),
                                        contentDescription = stringResource(Res.string.filter_and_sort_title),
                                        tint = if (uiState.hasActiveFilters) MaterialTheme.colorScheme.onTertiaryContainer
                                        else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                if (uiState.hasActiveFilters) {
                                    Badge(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-2).dp, y = 2.dp)
                                            .size(10.dp),
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }



                        if (!uiState.canEditProducts) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.info),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Catálogo en modo solo lectura.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        if (isCompact) {
                            SelectedProductsTray(
                                visible = selectedProductIds.isNotEmpty(),
                                selectedProducts = selectedProductsForTray,
                                expanded = isSelectionTrayExpanded,
                                onExpandedChange = { isSelectionTrayExpanded = it },
                                onUnselectProduct = { product ->
                                    shiftBaseSelectedIds = null
                                    viewModel.onToggleSelectProduct(product.id)
                                },
                                onClearSelection = {
                                    shiftBaseSelectedIds = null
                                    viewModel.onSetSelectedProductIds(emptySet())
                                },
                                isCompact = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )
                        }

                        // PRODUCTS TABLE
                        Card(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = ShapeDefaults.cardShape,
                        ) {

                            if (uiState.isLoading) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ContainedLoadingIndicator()
                                }
                            } else if (sortedProducts.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center

                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.sad_face),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(96.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        stringResource(Res.string.no_products_registered),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.headlineMedium,
                                    )
                                }
                            } else {
                                if (isCompact) {
                                    // Mobile Compact List
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        LazyColumn(
                                            state = listState,
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            contentPadding = PaddingValues(bottom = 156.dp)
                                        ) {
                                            itemsIndexed(
                                                sortedProducts,
                                                key = { _, product -> product.id },
                                                contentType = { _, _ -> "product_card" }
                                            ) { index, product ->
                                                val shape = if (sortedProducts.size == 1) {
                                                    ShapeDefaults.cardShape
                                                } else if (index == 0) {
                                                    ShapeDefaults.topListItemShape
                                                } else if (index == sortedProducts.lastIndex) {
                                                    ShapeDefaults.bottomListItemShape
                                                } else {
                                                    ShapeDefaults.middleListItemShape
                                                }
                                                ProductSimpleCard(
                                                    product = product,
                                                    prioritizeDeliveryPrice = uiState.prioritizeDeliveryPrice,
                                                    shape = shape,
                                                    isSelectedProvider = { product.id in selectedProductIds },
                                                    showCheckbox = false,
                                                    onClick = {
                                                        if (selectedProductIds.isNotEmpty()) {
                                                            viewModel.onToggleSelectProduct(product.id)
                                                            shiftBaseSelectedIds = null
                                                        } else {
                                                            selectedProductId = product.id
                                                            selectedProductIndex = index
                                                            selectionAnchorIndex = index
                                                            shiftBaseSelectedIds = null
                                                            viewModel.onShowProductDialog(product)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        viewModel.onToggleSelectProduct(product.id)
                                                        shiftBaseSelectedIds = null
                                                    }
                                                )
                                            }
                                        }

                                        AppVerticalScrollbar(
                                            state = listState,
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .fillMaxHeight()
                                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                        )
                                    }
                                } else {
                                    // Desktop Table Layout
                                    var tableWidthPx by remember { mutableFloatStateOf(1f) }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .onSizeChanged { size ->
                                                tableWidthPx = size.width.toFloat().coerceAtLeast(1f)
                                            }
                                    ) {
                                        val activeColumns = remember(uiState.visibleColumns, uiState.columnOrder) {
                                            resolveActiveProductTableColumns(
                                                visibleColumns = uiState.visibleColumns,
                                                columnOrder = uiState.columnOrder
                                            )
                                        }
                                        val totalDefaultWeight = remember(activeColumns) {
                                            activeColumns.sumOf { it.defaultWeight.toDouble() }.toFloat().coerceAtLeast(0.01f)
                                        }
                                        var columnWeights by remember(activeColumns) {
                                            mutableStateOf(activeColumns.map { (it.defaultWeight / totalDefaultWeight) * 0.95f })
                                        }
                                        val resizeColumn = { index: Int, dragAmount: Float ->
                                            if (index in 0 until activeColumns.lastIndex) {
                                                val weightDelta = dragAmount / tableWidthPx
                                                val current = columnWeights[index]
                                                val next = columnWeights[index + 1]
                                                val minimumWeight = 0.05f
                                                val constrainedDelta = weightDelta.coerceIn(
                                                    minimumWeight - current,
                                                    next - minimumWeight
                                                )
                                                columnWeights =
                                                    columnWeights.toMutableList().also { weights ->
                                                        weights[index] = current + constrainedDelta
                                                        weights[index + 1] = next - constrainedDelta
                                                    }
                                            }
                                        }
                                        val onHeaderClick = { field: ProductSortField ->
                                            if (sortField == field) {
                                                viewModel.onSortOrderChanged(
                                                    if (sortOrder == ProductSortOrder.ASC) ProductSortOrder.DESC else ProductSortOrder.ASC
                                                )
                                            } else {
                                                viewModel.onSortFieldChanged(field)
                                                viewModel.onSortOrderChanged(ProductSortOrder.ASC)
                                            }
                                        }

                                        ProductTableHeaderRow(
                                            visibleColumns = activeColumns,
                                            columnWeights = columnWeights,
                                            totalDefaultWeight = totalDefaultWeight,
                                            showSelectAll = true,
                                            selectAllState = selectAllState,
                                            onSelectAllClick = {
                                                shiftBaseSelectedIds = null
                                                viewModel.onSelectAllProducts(sortedProducts.map { it.id })
                                            },
                                            sortField = sortField,
                                            sortOrder = sortOrder,
                                            onHeaderClick = onHeaderClick,
                                            onResizeColumn = resizeColumn
                                        )

                                        Box(modifier = Modifier.fillMaxSize()) {
                                            LazyColumn(
                                                state = listState,
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                contentPadding = PaddingValues(bottom = if (isAndroid()) 160.dp else 192.dp)
                                            ) {
                                                itemsIndexed(
                                                    sortedProducts,
                                                    key = { _, product -> product.id },
                                                    contentType = { _, _ -> "product_table_row" }
                                                ) { index, product ->
                                                    val shape =
                                                        if (sortedProducts.size == 1 || index == sortedProducts.lastIndex) ShapeDefaults.bottomListItemShape
                                                        else ShapeDefaults.middleListItemShape
                                                    val isHighlighted = selectedProductIndex == index

                                                    ProductTableRow(
                                                        product = product,
                                                        visibleColumns = activeColumns,
                                                        columnWeights = columnWeights,
                                                        totalDefaultWeight = totalDefaultWeight,
                                                        shape = shape,
                                                        isHighlighted = isHighlighted,
                                                        showCheckbox = true,
                                                        isCheckedProvider = { product.id in selectedProductIds },
                                                        onCheckedChange = {
                                                            selectedProductId = product.id
                                                            selectedProductIndex = index
                                                            selectionAnchorIndex = index
                                                            shiftBaseSelectedIds = null
                                                            viewModel.onToggleSelectProduct(product.id)
                                                        },
                                                        salesStats = uiState.salesStats,
                                                        defaultRetailMargin = uiState.defaultRetailMargin,
                                                        defaultWholesaleMargin = uiState.defaultWholesaleMargin,
                                                        onClick = {
                                                            selectedProductId = product.id
                                                            selectedProductIndex = index
                                                            selectionAnchorIndex = index
                                                            shiftBaseSelectedIds = null
                                                            viewModel.onShowProductDialog(product)
                                                        }
                                                    )
                                                }
                                            }

                                            AppVerticalScrollbar(
                                                state = listState,
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .fillMaxHeight()
                                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                        }
                    }

                    if (!isCompact) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val trayWidth = minOf(400.dp, maxWidth * 0.45f)
                            SelectedProductsTray(
                                visible = selectedProductIds.isNotEmpty(),
                                selectedProducts = selectedProductsForTray,
                                expanded = isSelectionTrayExpanded,
                                onExpandedChange = { isSelectionTrayExpanded = it },
                                onUnselectProduct = { product ->
                                    shiftBaseSelectedIds = null
                                    viewModel.onToggleSelectProduct(product.id)
                                },
                                onClearSelection = {
                                    shiftBaseSelectedIds = null
                                    viewModel.onSetSelectedProductIds(emptySet())
                                },
                                isCompact = false,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 16.dp, bottom = 16.dp)
                                    .width(trayWidth)
                                    .zIndex(1f)
                            )
                        }
                    }
                }
            }

            // PRODUCT FORM DIALOG
            if (showProductDialogFor != null) {
                ProductFormDialog(
                    product = if (showProductDialogFor.id.isEmpty()) null else showProductDialogFor,
                    onDismiss = { viewModel.onDismissProductDialog() },
                    onSave = { updatedProduct ->
                        viewModel.saveProduct(updatedProduct)
                        if (lastScannedProduct?.id == updatedProduct.id) {
                            lastScannedProduct = updatedProduct
                        }
                    },
                    onValidateBarcodes = { codes ->
                        viewModel.validateBarcodes(codes, showProductDialogFor.id.ifEmpty { null })
                    },
                    existingCategories = uiState.availableCategories,
                    existingProducts = uiState.allExistingProducts.ifEmpty { uiState.rawProducts },
                    defaultRetailMarginPercentage = uiState.defaultRetailMargin,
                    defaultWholesaleMarginPercentage = uiState.defaultWholesaleMargin,
                    defaultDeliveryMarginPercentage = uiState.defaultDeliveryMargin,
                    roundRetailPrice = uiState.roundRetailPrice,
                    roundWholesalePrice = uiState.roundWholesalePrice,
                    roundDeliveryPrice = uiState.roundDeliveryPrice,
                    autoLookupBarcodeProducts = uiState.autoLookupBarcodeProducts,
                    geminiGroundingEnabled = uiState.geminiGroundingEnabled,
                    geminiApiKey = uiState.geminiApiKey,
                    googleSearchEngineId = uiState.googleSearchEngineId,
                    googleSearchApiKey = uiState.googleSearchApiKey,
                    readOnly = !uiState.canEditProducts
                )
            }

            showBulkModificationFor?.let { op ->
                val bulkSelectedProducts = remember(
                    selectedProductIds,
                    uiState.allExistingProducts,
                    uiState.rawProducts
                ) {
                    uiState.allExistingProducts.ifEmpty { uiState.rawProducts }
                        .filter { it.id in selectedProductIds }
                }
                BulkProductModificationDialog(
                    selectedCount = selectedProductIds.size,
                    operation = op,
                    onDismiss = { viewModel.onShowBulkModificationDialog(null) },
                    onApply = { modification ->
                        viewModel.applyBulkModification(modification)
                    },
                    existingCategories = uiState.availableCategories,
                    defaultRetailMarginPercentage = uiState.defaultRetailMargin,
                    defaultWholesaleMarginPercentage = uiState.defaultWholesaleMargin,
                    defaultDeliveryMarginPercentage = uiState.defaultDeliveryMargin,
                    progress = uiState.bulkModificationProgress,
                    selectedProducts = bulkSelectedProducts,
                    rounding = PriceRoundingConfig(
                        retail = uiState.roundRetailPrice,
                        wholesale = uiState.roundWholesalePrice,
                        delivery = uiState.roundDeliveryPrice
                    )
                )
            }

            if (showCameraScanner && showProductDialogFor == null) {
                PlatformBarcodeScanner(
                    onScanResult = { scannedCode ->
                        val code = scannedCode.trim()
                        if (code.isNotEmpty()) {
                            coroutineScope.launch {
                                val matched = viewModel.findProductByBarcode(code)
                                if (matched != null) {
                                    SoundManager.playBeepSound()
                                    lastScannedProduct = matched
                                    scannerQuantity = 1.0
                                    cameraScannerFeedback = null
                                } else {
                                    lastScannedProduct = null
                                    cameraScannerFeedback = "Producto no encontrado: $code"
                                    SoundManager.playErrorSound()
                                }
                            }
                        }
                    },
                    onClose = {
                        showCameraScanner = false
                        lastScannedProduct = null
                        cameraScannerFeedback = null
                    },
                    statusMessage = cameraScannerFeedback,
                    lastScannedProduct = lastScannedProduct,
                    lastScannedQuantity = scannerQuantity,
                    onQuantityChange = { delta ->
                        val minQty = if (lastScannedProduct?.por_peso == 1L) 0.1 else 1.0
                        scannerQuantity = (scannerQuantity + delta).coerceAtLeast(minQty)
                    },
                    isChecadorMode = true,
                    onEditProduct = { product ->
                        selectedProductId = product.id
                        viewModel.onShowProductDialog(product)
                    }
                )
            }

            if (showFilterBottomSheet) {
                ProductFilterAndSortBottomSheet(
                    isCompact = isCompact,
                    sortField = sortField,
                    sortOrder = sortOrder,
                    selectedCategory = uiState.selectedCategory,
                    favoriteFilter = uiState.favoriteFilter,
                    statusFilter = uiState.statusFilter,
                    availableCategories = uiState.availableCategories,
                    visibleColumns = uiState.visibleColumns,
                    columnOrder = uiState.columnOrder,
                    onToggleColumn = { viewModel.onToggleColumn(it) },
                    onReorderColumns = { viewModel.onReorderColumns(it) },
                    onSortFieldSelected = { viewModel.onSortFieldChanged(it) },
                    onSortOrderSelected = { viewModel.onSortOrderChanged(it) },
                    onCategorySelected = { viewModel.onCategoryFilterChanged(it) },
                    onFavoriteFilterSelected = { viewModel.onFavoriteFilterChanged(it) },
                    onStatusFilterSelected = { viewModel.onStatusFilterChanged(it) },
                    onResetFilters = { viewModel.onResetFilters() },
                    onDismissRequest = { showFilterBottomSheet = false }
                )
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProductFilterAndSortBottomSheet(
    isCompact: Boolean = false,
    sortField: ProductSortField,
    sortOrder: ProductSortOrder,
    selectedCategory: String?,
    favoriteFilter: FavoriteFilterOption,
    statusFilter: StatusFilterOption,
    availableCategories: List<String>,
    visibleColumns: Set<ProductTableColumn> = DEFAULT_PRODUCT_TABLE_COLUMNS,
    columnOrder: List<ProductTableColumn> = DEFAULT_PRODUCT_TABLE_COLUMN_ORDER,
    onToggleColumn: (ProductTableColumn) -> Unit = {},
    onReorderColumns: (List<ProductTableColumn>) -> Unit = {},
    onSortFieldSelected: (ProductSortField) -> Unit,
    onSortOrderSelected: (ProductSortOrder) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onFavoriteFilterSelected: (FavoriteFilterOption) -> Unit,
    onStatusFilterSelected: (StatusFilterOption) -> Unit,
    onResetFilters: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.then(
            if (!isAndroid()) {
                Modifier.onPreviewKeyEvent { keyEvent ->
                    keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            onDismissRequest()
                            true
                        }

                        else -> false
                    }
                }
            } else Modifier
        )
    ) {
        PlatformBackHandler(enabled = sheetState.isVisible && !isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                try {
                    sheetState.hide()
                } finally {
                    if (!sheetState.isVisible) {
                        onDismissRequest()
                    } else {
                        isDismissing = false
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.filter_and_sort_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onResetFilters,
                    modifier = Modifier.size(32.dp).clip(MaterialShapes.Ghostish.toShape())
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        ),

                    ) {
                    Icon(
                        painter = painterResource(Res.drawable.filter_off),
                        contentDescription = stringResource(Res.string.reset_filters),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Sorting Field
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.sort_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val options = listOf(
                            ProductSortField.CODIGO to stringResource(Res.string.header_codes),
                            ProductSortField.NOMBRE to stringResource(Res.string.header_product_name),
                            ProductSortField.CATEGORIA to stringResource(Res.string.header_category),
                            ProductSortField.PIEZAS to stringResource(Res.string.header_pieces),
                            ProductSortField.COSTO to stringResource(Res.string.header_cost),
                            ProductSortField.MAYOREO to stringResource(Res.string.wholesale),
                            ProductSortField.PRECIO to stringResource(Res.string.header_retail_price),
                            ProductSortField.DOMICILIO to stringResource(Res.string.header_delivery_price),
                            ProductSortField.MARGEN_VENTA to stringResource(Res.string.header_retail_margin),
                            ProductSortField.MARGEN_MAYOREO to stringResource(Res.string.header_wholesale_margin),
                            ProductSortField.MARGEN_DOMICILIO to stringResource(Res.string.header_delivery_margin),
                            ProductSortField.VENTAS_TOTALES to stringResource(Res.string.header_total_sales),
                            ProductSortField.ULTIMA_VENTA to stringResource(Res.string.header_last_sale),
                            ProductSortField.FECHA_CREACION to stringResource(Res.string.sort_field_created_at),
                            ProductSortField.FECHA_ACTUALIZACION to stringResource(Res.string.sort_field_updated_at)
                        )
                        options.forEach { (field, label) ->
                            FilterChip(
                                selected = sortField == field,
                                onClick = { onSortFieldSelected(field) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Section 2: Sort Direction (Connected ToggleButtons)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.sort_order_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val orderOptions = listOf(
                            Pair(
                                ProductSortOrder.ASC,
                                "▲ " + stringResource(Res.string.sort_order_asc)
                            ),
                            Pair(
                                ProductSortOrder.DESC,
                                "▼ " + stringResource(Res.string.sort_order_desc)
                            )
                        )
                        orderOptions.forEachIndexed { index, (order, label) ->
                            val isSelected = sortOrder == order
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = { onSortOrderSelected(order) },
                                colors = ToggleButtonDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    orderOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Section 3: Visible Columns (Wide View Only)
                if (!isCompact) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(Res.string.columns_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(
                                    if (isAndroid()) Res.string.columns_reorder_hint_touch
                                    else Res.string.columns_reorder_hint
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DraggableColumnsFlowRow(
                            columnOrder = columnOrder,
                            visibleColumns = visibleColumns,
                            onToggleColumn = onToggleColumn,
                            onReorderColumns = onReorderColumns
                        )
                    }
                }

                // Section 4: Filter by Category
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.filter_category_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onCategorySelected(null) },
                            label = { Text(stringResource(Res.string.filter_category_all)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                        availableCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { onCategorySelected(cat) },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        FilterChip(
                            selected = selectedCategory == "NO_CATEGORY",
                            onClick = { onCategorySelected("NO_CATEGORY") },
                            label = { Text(stringResource(Res.string.no_category)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                // Section 4: Filter by Favorite (Connected ToggleButtons)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.filter_favorite_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val favOptions = listOf(
                            FavoriteFilterOption.ALL to stringResource(Res.string.filter_favorite_all),
                            FavoriteFilterOption.ONLY_FAVORITES to stringResource(Res.string.filter_favorite_only),
                            FavoriteFilterOption.ONLY_NON_FAVORITES to stringResource(Res.string.filter_non_favorite_only)
                        )
                        favOptions.forEachIndexed { index, (option, label) ->
                            val isSelected = favoriteFilter == option
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = { onFavoriteFilterSelected(option) },
                                colors = ToggleButtonDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    favOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Section 5: Filter by Status (Connected ToggleButtons)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.filter_status_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val statusOptions = listOf(
                            StatusFilterOption.ALL to stringResource(Res.string.filter_status_all),
                            StatusFilterOption.ONLY_ACTIVE to stringResource(Res.string.filter_status_active_only),
                            StatusFilterOption.ONLY_INACTIVE to stringResource(Res.string.filter_status_inactive_only)
                        )
                        statusOptions.forEachIndexed { index, (option, label) ->
                            val isSelected = statusFilter == option
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = { onStatusFilterSelected(option) },
                                colors = ToggleButtonDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    statusOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Apply Button
            ElevatedButton(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            ) {
                Icon(
                    painter = painterResource(Res.drawable.check),
                    contentDescription = stringResource(Res.string.apply_filters_button),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.apply_filters_button),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

internal data class DragReorderCandidate(
    val targetIndex: Int,
    val targetColumn: ProductTableColumn
)

internal fun findColumnDragReorderCandidate(
    order: List<ProductTableColumn>,
    bounds: Map<ProductTableColumn, Rect>,
    draggedColumn: ProductTableColumn,
    pointerPos: Offset,
    lastSwappedColumn: ProductTableColumn?,
    lastSwapPointerPos: Offset?,
    hysteresisPx: Float
): DragReorderCandidate? {
    val draggedIndex = order.indexOf(draggedColumn)
    if (draggedIndex == -1) return null
    val draggedRect = bounds[draggedColumn] ?: return null

    // 1. Direct hit on another chip's bounds
    val directHit = order.withIndex().firstOrNull { (_, col) ->
        col != draggedColumn && bounds[col]?.contains(pointerPos) == true
    }

    if (directHit != null) {
        val targetIndex = directHit.index
        val targetCol = directHit.value
        val targetRect = bounds[targetCol] ?: return null

        val sameRow = abs(targetRect.center.y - draggedRect.center.y) <
            minOf(targetRect.height, draggedRect.height) * 0.5f

        // Anti-oscillation guard for the chip we just swapped with
        if (targetCol == lastSwappedColumn && lastSwapPointerPos != null) {
            if (sameRow) {
                val movedTowardTarget = if (targetIndex < draggedIndex) {
                    lastSwapPointerPos.x - pointerPos.x >= hysteresisPx
                } else {
                    pointerPos.x - lastSwapPointerPos.x >= hysteresisPx
                }
                if (!movedTowardTarget) return null
            } else {
                if ((pointerPos - lastSwapPointerPos).getDistance() < hysteresisPx) {
                    return null
                }
            }
        }

        if (sameRow) {
            val crossedThreshold = if (targetIndex > draggedIndex) {
                pointerPos.x >= targetRect.left + targetRect.width * 0.25f
            } else {
                pointerPos.x <= targetRect.right - targetRect.width * 0.25f
            }
            if (!crossedThreshold) return null
        }

        return DragReorderCandidate(targetIndex = targetIndex, targetColumn = targetCol)
    }

    // 2. Pointer is still over the dragged chip's own slot
    if (draggedRect.contains(pointerPos)) return null

    // 3. Pointer is in empty space (past end of a row, above first row, or below last row)
    val allRects = order.mapNotNull { col -> bounds[col]?.let { col to it } }
    if (allRects.isEmpty()) return null

    val minTop = allRects.minOf { it.second.top }
    val maxBottom = allRects.maxOf { it.second.bottom }

    if (pointerPos.y < minTop && draggedIndex != 0) {
        return DragReorderCandidate(targetIndex = 0, targetColumn = order.first())
    }
    if (pointerPos.y > maxBottom && draggedIndex != order.lastIndex) {
        return DragReorderCandidate(targetIndex = order.lastIndex, targetColumn = order.last())
    }

    val rowItems = order.withIndex().mapNotNull { indexed ->
        val rect = bounds[indexed.value] ?: return@mapNotNull null
        if (pointerPos.y in rect.top..rect.bottom) indexed to rect else null
    }
    if (rowItems.isNotEmpty()) {
        val rightmost = rowItems.maxByOrNull { it.second.right }
        if (rightmost != null && pointerPos.x > rightmost.second.right) {
            val insertIndex = if (draggedIndex < rightmost.first.index) {
                rightmost.first.index
            } else {
                (rightmost.first.index + 1).coerceAtMost(order.lastIndex)
            }
            if (insertIndex != draggedIndex && rightmost.first.value != lastSwappedColumn) {
                return DragReorderCandidate(
                    targetIndex = insertIndex,
                    targetColumn = rightmost.first.value
                )
            }
        }
    }

    return null
}

@Composable
private fun DraggableColumnsFlowRow(
    columnOrder: List<ProductTableColumn>,
    visibleColumns: Set<ProductTableColumn>,
    onToggleColumn: (ProductTableColumn) -> Unit,
    onReorderColumns: (List<ProductTableColumn>) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hysteresisPx = remember(density) { with(density) { 18.dp.toPx() } }

    var workingOrder by remember { mutableStateOf(columnOrder) }
    var draggedColumn by remember { mutableStateOf<ProductTableColumn?>(null) }
    var dragPointerPos by remember { mutableStateOf(Offset.Zero) }
    var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }

    val latestColumnOrder by rememberUpdatedState(columnOrder)
    val latestOnReorderColumns by rememberUpdatedState(onReorderColumns)

    // Sync external order updates without snapping back while dragging or right after a local drop
    LaunchedEffect(columnOrder) {
        if (draggedColumn == null) {
            workingOrder = columnOrder
        }
    }

    val itemBounds = remember { mutableStateMapOf<ProductTableColumn, Rect>() }
    val chipAnimOffsets = remember {
        ProductTableColumn.entries.associateWith {
            Animatable(Offset.Zero, Offset.VectorConverter)
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val downPos = down.position
                    val hitCol = workingOrder.firstOrNull { col ->
                        itemBounds[col]?.contains(downPos) == true
                    } ?: return@awaitEachGesture

                    val isDirectDrag = down.type != PointerType.Touch
                    val touchSlop = viewConfiguration.touchSlop
                    var dragStarted = false
                    var currentPos = downPos

                    if (isDirectDrag) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            if (!change.pressed) {
                                break
                            }

                            if ((change.position - downPos).getDistance() > touchSlop) {
                                dragStarted = true
                                currentPos = change.position
                                change.consume()
                                break
                            }
                        }
                    } else {
                        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                        val canceledOrTapped = withTimeoutOrNull(longPressTimeout) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: return@withTimeoutOrNull true

                                if (!change.pressed) {
                                    return@withTimeoutOrNull true
                                }

                                if ((change.position - downPos).getDistance() > touchSlop) {
                                    return@withTimeoutOrNull true
                                }
                                currentPos = change.position
                            }
                            @Suppress("UNREACHABLE_CODE")
                            true
                        }
                        if (canceledOrTapped == null) {
                            dragStarted = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }

                    if (!dragStarted) return@awaitEachGesture

                    val startRect = itemBounds[hitCol] ?: return@awaitEachGesture
                    val grabOffset = downPos - startRect.topLeft
                    draggedColumn = hitCol
                    dragPointerPos = currentPos
                    dragGrabOffset = grabOffset

                    var lastSwappedCol: ProductTableColumn? = null
                    var lastSwapPointerPos: Offset? = null

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            change.consume()

                            if (!change.pressed) {
                                break
                            }

                            val pos = change.position
                            dragPointerPos = pos

                            if (lastSwappedCol != null &&
                                itemBounds[lastSwappedCol]?.contains(pos) != true
                            ) {
                                lastSwappedCol = null
                                lastSwapPointerPos = null
                            }

                            val candidate = findColumnDragReorderCandidate(
                                order = workingOrder,
                                bounds = itemBounds,
                                draggedColumn = hitCol,
                                pointerPos = pos,
                                lastSwappedColumn = lastSwappedCol,
                                lastSwapPointerPos = lastSwapPointerPos,
                                hysteresisPx = hysteresisPx
                            )

                            if (candidate != null) {
                                val fromIndex = workingOrder.indexOf(hitCol)
                                if (fromIndex != -1 && fromIndex != candidate.targetIndex) {
                                    val updated = workingOrder.toMutableList()
                                    val moved = updated.removeAt(fromIndex)
                                    updated.add(candidate.targetIndex, moved)
                                    workingOrder = updated
                                    lastSwappedCol = candidate.targetColumn
                                    lastSwapPointerPos = pos
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    } finally {
                        val finalRect = itemBounds[hitCol]
                        if (finalRect != null) {
                            val finalVisualOffset = (dragPointerPos - dragGrabOffset) - finalRect.topLeft
                            chipAnimOffsets[hitCol]?.let { anim ->
                                coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    anim.snapTo(finalVisualOffset)
                                    anim.animateTo(
                                        Offset.Zero,
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        }
                        draggedColumn = null
                        if (workingOrder != latestColumnOrder) {
                            latestOnReorderColumns(workingOrder)
                        }
                    }
                }
            }
    ) {
        workingOrder.forEach { col ->
            key(col) {
                val isSelected = visibleColumns.contains(col)
                val isDragged = draggedColumn == col
                val animOffset = chipAnimOffsets.getValue(col)
                var lastPlacedTopLeft by remember { mutableStateOf<Offset?>(null) }

                val dragScale by animateFloatAsState(
                    targetValue = if (isDragged) 1.05f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "columnChipScale"
                )
                val dragElevation by animateDpAsState(
                    targetValue = if (isDragged) 6.dp else 0.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "columnChipElevation"
                )

                Box(
                    modifier = Modifier
                        .onPlaced { coords ->
                            val rect = coords.boundsInParent()
                            itemBounds[col] = rect
                            val newTopLeft = rect.topLeft
                            val prevTopLeft = lastPlacedTopLeft
                            lastPlacedTopLeft = newTopLeft
                            if (prevTopLeft != null &&
                                prevTopLeft != newTopLeft &&
                                draggedColumn != null &&
                                draggedColumn != col
                            ) {
                                val delta = prevTopLeft - newTopLeft
                                coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    animOffset.snapTo(animOffset.value + delta)
                                    animOffset.animateTo(
                                        Offset.Zero,
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        }
                        .zIndex(if (isDragged) 10f else 0f)
                        .graphicsLayer {
                            val translation = if (isDragged) {
                                val slotTopLeft = itemBounds[col]?.topLeft ?: Offset.Zero
                                (dragPointerPos - dragGrabOffset) - slotTopLeft
                            } else {
                                animOffset.value
                            }
                            translationX = translation.x
                            translationY = translation.y
                            scaleX = dragScale
                            scaleY = dragScale
                        }
                        .pointerHoverIcon(PointerIcon.Hand)
                ) {
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleColumn(col) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(Res.drawable.drag_indicator),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                        },
                        label = { Text(stringResource(col.titleRes)) },
                        elevation = FilterChipDefaults.filterChipElevation(
                            elevation = dragElevation,
                            pressedElevation = dragElevation,
                            focusedElevation = dragElevation,
                            hoveredElevation = dragElevation,
                            draggedElevation = dragElevation
                        ),
                        border = if (isDragged) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedProductsTray(
    visible: Boolean,
    selectedProducts: List<Products>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onUnselectProduct: (Products) -> Unit,
    onClearSelection: () -> Unit,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    var lastProducts by remember { mutableStateOf(selectedProducts) }
    if (selectedProducts.isNotEmpty()) {
        lastProducts = selectedProducts
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (isCompact) expandVertically() + fadeIn() else fadeIn() + slideInVertically { it },
        exit = if (isCompact) shrinkVertically() + fadeOut() else fadeOut() + slideOutVertically { it }
    ) {
        PlatformBackHandler(enabled = expanded) {
            onExpandedChange(false)
        }

        val count = lastProducts.size
        val chevronRotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        )
        val toggleLabel = stringResource(
            if (expanded) Res.string.selection_tray_collapse_desc else Res.string.selection_tray_expand_desc
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ShapeDefaults.cardShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shadowElevation = if (isCompact) 0.dp else 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = toggleLabel) { onExpandedChange(!expanded) }
                        .padding(start = 16.dp, end = 4.dp)
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = count.toString(),
                            color = MaterialTheme.colorScheme.onSecondary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = stringResource(Res.string.selected_products_count, count),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    )

                    Icon(
                        painter = painterResource(Res.drawable.expand_more),
                        contentDescription = toggleLabel,
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                    )

                    IconButton(onClick = onClearSelection) {
                        Icon(
                            painter = painterResource(Res.drawable.close),
                            contentDescription = stringResource(Res.string.clear_selection_desc)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = if (isCompact) 240.dp else 320.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(lastProducts, key = { it.id }) { product ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 4.dp)
                                        .heightIn(min = 52.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = product.nombre,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$${product.precio.formatPrice()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                                        )
                                    }
                                    IconButton(onClick = { onUnselectProduct(product) }) {
                                        Icon(
                                            painter = painterResource(Res.drawable.close),
                                            contentDescription = stringResource(Res.string.unselect_product_desc),
                                            modifier = Modifier.size(20.dp)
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






