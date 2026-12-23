package com.dnavarro.poskmp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffold
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.material3.adaptive.navigation.rememberSupportingPaneScaffoldNavigator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.PaymentMethod
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.googleFlexHeadline
import com.dnavarro.poskmp.theme.googleFlexHeadlineEmphasized
import com.dnavarro.poskmp.theme.googleFlexHero
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.ui.turnos.CashMovementDialogs
import com.dnavarro.poskmp.ui.venta.CustomerSelectionDialog
import com.dnavarro.poskmp.ui.venta.SearchMultiplierParser
import com.dnavarro.poskmp.ui.venta.VentaViewModel
import com.dnavarro.poskmp.util.AdaptiveBreakpoints
import com.dnavarro.poskmp.util.MonetaryBounds
import com.dnavarro.poskmp.util.PlatformBackHandler
import com.dnavarro.poskmp.util.SoundManager
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.formatPrice
import com.dnavarro.poskmp.util.generateUUID
import com.dnavarro.poskmp.util.isAndroid
import com.dnavarro.poskmp.util.roundPrice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.add_button
import poskmp.shared.generated.resources.add_to_ticket_button
import poskmp.shared.generated.resources.amount_exceeds_limit_error
import poskmp.shared.generated.resources.badge_customer_always_wholesale
import poskmp.shared.generated.resources.barcode_not_found_message
import poskmp.shared.generated.resources.barcode_not_found_title
import poskmp.shared.generated.resources.btn_go_back_to_ticket
import poskmp.shared.generated.resources.cancel
import poskmp.shared.generated.resources.card
import poskmp.shared.generated.resources.card_payment_blocked_wholesale_warning
import poskmp.shared.generated.resources.cash_received_label
import poskmp.shared.generated.resources.change_to_deliver_label
import poskmp.shared.generated.resources.checkout_change_label
import poskmp.shared.generated.resources.checkout_field_credito
import poskmp.shared.generated.resources.checkout_field_efectivo
import poskmp.shared.generated.resources.checkout_field_tarjeta
import poskmp.shared.generated.resources.checkout_field_transferencia
import poskmp.shared.generated.resources.checkout_missing_to_cover_label
import poskmp.shared.generated.resources.high_payment_confirm_button
import poskmp.shared.generated.resources.high_payment_confirm_message
import poskmp.shared.generated.resources.high_payment_confirm_title
import poskmp.shared.generated.resources.high_payment_warning
import poskmp.shared.generated.resources.checkout_pay_and_print_button
import poskmp.shared.generated.resources.checkout_pay_and_print_button_desktop
import poskmp.shared.generated.resources.checkout_pay_without_print_button
import poskmp.shared.generated.resources.checkout_pay_without_print_button_desktop
import poskmp.shared.generated.resources.checkout_sale_title
import poskmp.shared.generated.resources.checkout_total_received_label
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.close_button
import poskmp.shared.generated.resources.credit_charge_summary
import poskmp.shared.generated.resources.credit_limit_exceeded_warning
import poskmp.shared.generated.resources.credit_sale_requires_customer_error
import poskmp.shared.generated.resources.customer_balance_format
import poskmp.shared.generated.resources.default_quantity_placeholder
import poskmp.shared.generated.resources.header_product_name
import poskmp.shared.generated.resources.insufficient_amount_error
import poskmp.shared.generated.resources.kg_suffix
import poskmp.shared.generated.resources.mixed_card_payment_blocked_wholesale_warning
import poskmp.shared.generated.resources.mixed_credit_requires_customer_error
import poskmp.shared.generated.resources.money
import poskmp.shared.generated.resources.money_transfer
import poskmp.shared.generated.resources.not_registered
import poskmp.shared.generated.resources.payment_method_credito
import poskmp.shared.generated.resources.payment_method_efectivo
import poskmp.shared.generated.resources.payment_method_mixto
import poskmp.shared.generated.resources.payment_method_tarjeta
import poskmp.shared.generated.resources.payment_method_transferencia
import poskmp.shared.generated.resources.payments
import poskmp.shared.generated.resources.person
import poskmp.shared.generated.resources.pesos_currency_label
import poskmp.shared.generated.resources.price_per_kg_label
import poskmp.shared.generated.resources.quantity_prompt_title
import poskmp.shared.generated.resources.quantity_weight_label
import poskmp.shared.generated.resources.sad_face
import poskmp.shared.generated.resources.save_unregistered_to_db
import poskmp.shared.generated.resources.sell_unregistered_title
import poskmp.shared.generated.resources.total_label
import poskmp.shared.generated.resources.total_without_discount_label
import poskmp.shared.generated.resources.transfer_beneficiary_label
import poskmp.shared.generated.resources.transfer_clabe_label
import poskmp.shared.generated.resources.transfer_info_title
import poskmp.shared.generated.resources.transfer_no_data_configured
import poskmp.shared.generated.resources.unit_price_label
import poskmp.shared.generated.resources.unregistered_name_placeholder
import poskmp.shared.generated.resources.warning
import poskmp.shared.generated.resources.weight_kg_label
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds
import com.dnavarro.poskmp.ui.components.AppAlertDialog
import com.dnavarro.poskmp.ui.components.AppModalBottomSheet

enum class PriceTier {
    RETAIL,
    WHOLESALE,
    CUSTOMER_DISCOUNT
}

data class CartItem(
    val product: Products,
    val quantity: Double,
    val originalPrice: Double = product.precio,
    val isManualWholesale: Boolean? = null,
    val appliedTier: PriceTier = PriceTier.RETAIL,
    val manualTier: PriceTier? = null,
    val isPriceLocked: Boolean = false
)

@Suppress("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun VentaScreen(
    viewModel: VentaViewModel,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
    refocusTrigger: Int = 0,
    onNavigateToSettings: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Si no hay un turno de caja abierto, mostrar la vista de apertura de turno en toda la pantalla
    if (uiState.activeShift == null) {
        com.dnavarro.poskmp.ui.turnos.OpenShiftView(
            cashiers = uiState.cashiers,
            isOpening = uiState.isOpeningShift,
            errorMessage = uiState.openShiftError,
            onOpenShift = { cashierId, pin, initialCash ->
                viewModel.openShift(cashierId, pin, initialCash)
            },
            onClearError = {
                viewModel.clearOpenShiftError()
            },
            onNavigateToSettings = onNavigateToSettings,
            modifier = modifier
        )
        return
    }

    val searchQuery = uiState.searchQuery
    val productsList = uiState.activeProducts
    val cartItems = uiState.cartItems
    var selectedIndex by remember { mutableIntStateOf(-1) }

    // Weight Dialog state
    var showWeightDialogForProduct by remember { mutableStateOf<Products?>(null) }

    // Checkout Dialog state
    var showCheckoutDialog by remember { mutableStateOf(false) }
    // Guards against firing the checkout twice (e.g. F1 and F2 pressed almost simultaneously, or a
    // double click) before the dialog has had a chance to recompose and disappear.
    var isCheckoutInFlight by remember { mutableStateOf(false) }
    val paymentAmountInput = remember { TextFieldState("") }
    val mixedCashState = remember { TextFieldState("") }
    val mixedCardState = remember { TextFieldState("") }
    val mixedTransferState = remember { TextFieldState("") }
    val mixedCreditState = remember { TextFieldState("") }
    var lastSaleTotal by remember { mutableDoubleStateOf(0.0) }
    var lastSaleChange by remember { mutableDoubleStateOf(0.0) }
    var lastSaleFolio by remember { mutableLongStateOf(0L) }
    val checkoutFocusRequester = remember { FocusRequester() }

    // Unregistered Product Dialog state
    var showUnregisteredDialog by remember { mutableStateOf(false) }
    val unregisteredNameState = remember { TextFieldState("") }
    val unregisteredPriceState = remember { TextFieldState("") }
    val unregisteredQuantityState = remember { TextFieldState("1") }
    var saveUnregisteredToDatabase by remember { mutableStateOf(false) }
    val unregisteredFocusRequester = remember { FocusRequester() }

    fun openUnregisteredDialog() {
        unregisteredNameState.clearText()
        unregisteredPriceState.clearText()
        unregisteredQuantityState.setTextAndPlaceCursorAtEnd("1")
        saveUnregisteredToDatabase = false
        showUnregisteredDialog = true
    }

    // Edit Product Dialog state (from context menu)
    var showProductDialogFor by remember { mutableStateOf<Products?>(null) }

    // Camera Barcode Scanner state
    var showCameraScanner by remember { mutableStateOf(false) }
    var lastScannedProduct by remember { mutableStateOf<Products?>(null) }
    var cameraScannerFeedback by remember { mutableStateOf<String?>(null) }

    if (cameraScannerFeedback != null) {
        LaunchedEffect(cameraScannerFeedback) {
            delay(2500.milliseconds)
            cameraScannerFeedback = null
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val searchBarFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val scaffoldDirective = remember(adaptiveInfo) {
        calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(adaptiveInfo).copy(
            maxVerticalPartitions = 1
        )
    }
    val navigator = rememberSupportingPaneScaffoldNavigator<Nothing>(
        scaffoldDirective = scaffoldDirective
    )

    PlatformBackHandler(enabled = navigator.canNavigateBack()) {
        if (isAndroid()) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        coroutineScope.launch {
            navigator.navigateBack()
        }
    }
    val paneExpansionState = rememberPaneExpansionState()
    var userCatalogWidthDp by remember { mutableStateOf<Dp?>(null) }
    var isDraggingSplitter by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.ventaSplitRatio) {
        if (!isDraggingSplitter) {
            userCatalogWidthDp = null
        }
    }
    var isCartItemQuantityFocused by remember { mutableStateOf(false) }
    val effectiveIsQuantityFocused = isCartItemQuantityFocused && cartItems.isNotEmpty()

    LaunchedEffect(cartItems.isEmpty()) {
        if (cartItems.isEmpty()) {
            isCartItemQuantityFocused = false
        }
    }

    fun reclaimSearchBarFocus() {
        isCartItemQuantityFocused = false
        if (!isAndroid()) {
            try {
                searchBarFocusRequester.requestFocus()
            } catch (_: Exception) {
                coroutineScope.launch {
                    delay(20.milliseconds)
                    try {
                        searchBarFocusRequester.requestFocus()
                    } catch (_: Exception) {}
                }
            }
        }
    }

    var showBarcodeNotFoundQuery by remember { mutableStateOf<String?>(null) }

    if (showBarcodeNotFoundQuery != null) {
        LaunchedEffect(showBarcodeNotFoundQuery) {
            SoundManager.playErrorSound()
            delay(3000.milliseconds)
            showBarcodeNotFoundQuery = null
        }
    }

    if (showWeightDialogForProduct != null) {
        LaunchedEffect(showWeightDialogForProduct) {
            SoundManager.playInfoSound()
        }
    }

    LaunchedEffect(
        showWeightDialogForProduct,
        showCheckoutDialog,
        showUnregisteredDialog,
        showProductDialogFor,
        uiState.showCustomerDialog
    ) {
        if (showWeightDialogForProduct == null &&
            !showCheckoutDialog &&
            !showUnregisteredDialog &&
            showProductDialogFor == null &&
            !uiState.showCustomerDialog
        ) {
            reclaimSearchBarFocus()
        }
    }

    LaunchedEffect(refocusTrigger) {
        if (refocusTrigger > 0) {
            reclaimSearchBarFocus()
        }
    }

    fun toggleProductFavorite(product: Products) {
        viewModel.toggleProductFavorite(product)
        reclaimSearchBarFocus()
    }



    // Active products are observed via viewModel.uiState

    val desktopFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!isAndroid()) {
            reclaimSearchBarFocus()
        } else {
            delay(100.milliseconds)
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    // Helper: Add/Update product quantity in cart
    fun addProductToCart(product: Products, qty: Double) {
        val existingIndex = cartItems.indexOfFirst { it.product.id == product.id }
        viewModel.addProductToCart(product, qty)
        if (existingIndex != -1) {
            selectedIndex = existingIndex
        }
        reclaimSearchBarFocus()
    }

    fun setProductQuantityInCart(product: Products, qty: Double) {
        val existingIndex = cartItems.indexOfFirst { it.product.id == product.id }
        viewModel.setProductQuantityInCart(product, qty)
        if (existingIndex != -1) {
            selectedIndex = existingIndex
        }
        reclaimSearchBarFocus()
    }

    fun removeCartItem(item: CartItem) {
        viewModel.removeCartItem(item)
        reclaimSearchBarFocus()
    }

    fun clearCart() {
        viewModel.clearCart()
        reclaimSearchBarFocus()
    }

    fun undoLastCartChange() {
        viewModel.undoLastCartChange()
        reclaimSearchBarFocus()
    }

    val barcodeScanCallback: (String, Double?) -> Unit = { barcode, multiplier ->
        coroutineScope.launch {
            val trimmed = barcode.trim()
            val p = viewModel.findProductByBarcode(trimmed)
            if (p != null) {
                if (multiplier != null) {
                    val qty = SearchMultiplierParser.resolveQuantityForProduct(
                        multiplier = multiplier,
                        isByWeight = p.por_peso == 1L
                    )
                    addProductToCart(p, qty)
                    if (uiState.beepOnBarcodeScan) {
                        SoundManager.playBeepSound()
                    }
                } else if (p.por_peso == 1L) {
                    showWeightDialogForProduct = p
                } else {
                    addProductToCart(p, 1.0)
                    if (uiState.beepOnBarcodeScan) {
                        SoundManager.playBeepSound()
                    }
                }
                viewModel.onSearchQueryChanged("")
            } else {
                showBarcodeNotFoundQuery = trimmed
                viewModel.onSearchQueryChanged("")
                reclaimSearchBarFocus()
            }
        }
    }

    val cameraScanCallback: (String) -> Unit = { barcode ->
        coroutineScope.launch {
            val trimmed = barcode.trim()
            val p = viewModel.findProductByBarcode(trimmed)
            if (p != null) {
                if (p.por_peso == 1L) {
                    showWeightDialogForProduct = p
                    lastScannedProduct = p
                    cameraScannerFeedback = null
                } else {
                    addProductToCart(p, 1.0)
                    if (uiState.beepOnBarcodeScan) {
                        SoundManager.playBeepSound()
                    }
                    lastScannedProduct = p
                    cameraScannerFeedback = null
                }
                viewModel.onSearchQueryChanged("")
            } else {
                lastScannedProduct = null
                cameraScannerFeedback = "Producto no encontrado: $trimmed"
                SoundManager.playErrorSound()
                viewModel.onSearchQueryChanged("")
            }
        }
    }

    val currentScannedQuantity = remember(cartItems, lastScannedProduct) {
        cartItems.find { it.product.id == lastScannedProduct?.id }?.quantity ?: 1.0
    }

    val handleUndoLastScan: () -> Unit = {
        lastScannedProduct?.let { product ->
            val cartItem = cartItems.find { it.product.id == product.id }
            if (cartItem != null) {
                removeCartItem(cartItem)
            }
        }
        lastScannedProduct = null
        cameraScannerFeedback = null
    }

    val handleQuantityChange: (Double) -> Unit = { delta ->
        lastScannedProduct?.let { product ->
            addProductToCart(product, delta)
            val updatedItem = cartItems.find { it.product.id == product.id }
            if (updatedItem == null || updatedItem.quantity <= 0.0) {
                lastScannedProduct = null
            }
        }
    }

    val handleSearchKeyIntercept: (KeyEvent) -> Boolean = { keyEvent ->
        val key = keyEvent.key
        val codePoint = keyEvent.utf16CodePoint
        val isPlus = key == Key.Plus || key == Key.NumPadAdd || key == Key.Equals || codePoint == '+'.code
        val isMinus = key == Key.Minus || key == Key.NumPadSubtract || codePoint == '-'.code
        val isUp = key == Key.DirectionUp
        val isDown = key == Key.DirectionDown
        val isDelete = key == Key.Delete

        val shouldIntercept = isUp || isDown || isDelete || isPlus || isMinus

        if (shouldIntercept) {
            if (keyEvent.type == KeyEventType.KeyDown && cartItems.isNotEmpty()) {
                val currentIndex = if (selectedIndex in cartItems.indices) selectedIndex else cartItems.lastIndex
                val currentItem = cartItems[currentIndex]
                when {
                    isUp -> {
                        selectedIndex = if (currentIndex > 0) {
                            currentIndex - 1
                        } else {
                            0
                        }
                    }
                    isDown -> {
                        selectedIndex = if (currentIndex < cartItems.lastIndex) {
                            currentIndex + 1
                        } else {
                            cartItems.lastIndex
                        }
                    }
                    isPlus -> {
                        val increment = if (currentItem.product.por_peso == 1L) 0.1 else 1.0
                        addProductToCart(currentItem.product, increment)
                    }
                    isMinus -> {
                        val decrement = if (currentItem.product.por_peso == 1L) 0.1 else 1.0
                        if (currentItem.quantity - decrement <= 0.0) {
                            removeCartItem(currentItem)
                            if (selectedIndex >= cartItems.size) {
                                selectedIndex = (cartItems.size - 1).coerceAtLeast(0)
                            }
                        } else {
                            addProductToCart(currentItem.product, -decrement)
                        }
                    }

                    else -> {
                        removeCartItem(currentItem)
                        if (selectedIndex >= cartItems.size) {
                            selectedIndex = (cartItems.size - 1).coerceAtLeast(0)
                        }
                    }
                }
            }
            true
        } else false
    }

    val total = uiState.total

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures {
                    reclaimSearchBarFocus()
                }
            }
            .then(
                if (!isAndroid()) {
                    Modifier
                        .focusRequester(desktopFocusRequester)
                        .focusable()
                        .onPreviewKeyEvent { keyEvent ->
                            keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                                Key.F1 -> {
                                    reclaimSearchBarFocus()
                                    true
                                }

                                Key.P -> {
                                    if (keyEvent.isCtrlPressed) {
                                        openUnregisteredDialog()
                                        true
                                    } else false
                                }

                                Key.F11 -> {
                                    if (keyEvent.isCtrlPressed || keyEvent.isShiftPressed) {
                                        viewModel.cycleTicketPriceTier()
                                        true
                                    } else {
                                        if (cartItems.isNotEmpty()) {
                                            val currentIndex = selectedIndex.coerceIn(0, cartItems.lastIndex)
                                            val currentItem = cartItems[currentIndex]
                                            viewModel.cyclePriceTierForItem(currentItem)
                                            true
                                        } else false
                                    }
                                }

                                Key.F12 -> {
                                    if (cartItems.isNotEmpty()) {
                                        paymentAmountInput.clearText()
                                        showCheckoutDialog = true
                                        true
                                    } else false
                                }

                                else -> {
                                    val isAnyDialogOpen = showWeightDialogForProduct != null ||
                                            showCheckoutDialog ||
                                            showUnregisteredDialog ||
                                            showProductDialogFor != null ||
                                            uiState.showCustomerDialog
                                    if (!isAnyDialogOpen && !effectiveIsQuantityFocused && keyEvent.type == KeyEventType.KeyDown &&
                                        !keyEvent.isCtrlPressed && !keyEvent.isAltPressed && !keyEvent.isMetaPressed
                                    ) {
                                        reclaimSearchBarFocus()
                                    }
                                    false
                                }
                            }
                        }
                } else Modifier
            )
    ) {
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
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
            val totalWidth = maxWidth
            val minCatalogWidth = AdaptiveBreakpoints.VentaMinCatalogWidth
            val minTicketWidth = AdaptiveBreakpoints.VentaMinTicketWidth
            val splitterWidth = AdaptiveBreakpoints.VentaSplitterWidth
            val isTwoPaneWide = totalWidth >= AdaptiveBreakpoints.VentaTwoPaneMinWidth && !isCompact

            LaunchedEffect(uiState.shouldOpenTicketPane, isTwoPaneWide) {
                if (uiState.shouldOpenTicketPane) {
                    if (!isTwoPaneWide) {
                        if (isAndroid()) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        }
                        if (navigator.currentDestination?.pane != ThreePaneScaffoldRole.Secondary) {
                            navigator.navigateTo(ThreePaneScaffoldRole.Secondary)
                        }
                    }
                    viewModel.consumeOpenTicketPane()
                }
            }

            if (isTwoPaneWide) {
                val maxCatalogAllowed = totalWidth - minTicketWidth - splitterWidth
                val availableWidth = (totalWidth - splitterWidth).coerceAtLeast(0.dp)
                val defaultCatalogWidth = availableWidth * uiState.ventaSplitRatio
                val catalogWidth = (userCatalogWidthDp ?: defaultCatalogWidth).coerceIn(
                    minCatalogWidth,
                    maxCatalogAllowed
                )
                val ticketWidth = (totalWidth - catalogWidth - splitterWidth).coerceAtLeast(minTicketWidth)
                val isTicketNarrow = ticketWidth < 430.dp
                val swapOrder = uiState.swapVentaLayoutOrder

                val catalogPane: @Composable () -> Unit = {
                    CatalogSection(
                        modifier = Modifier.width(catalogWidth).fillMaxHeight(),
                        searchQuery = searchQuery,
                        onSearchQueryChange = { viewModel.onSearchQueryChanged(it) },
                        productsList = productsList,
                        preSortedProducts = uiState.displayedCatalogProducts,
                        sortField = uiState.catalogSortField,
                        sortOrder = uiState.catalogSortOrder,
                        onSortChange = { field, order -> viewModel.onCatalogSortChanged(field, order) },
                        onProductClick = { product ->
                            if (product.por_peso == 1L) {
                                showWeightDialogForProduct = product
                            } else {
                                addProductToCart(product, 1.0)
                            }
                        },
                        onToggleFavorite = { product -> toggleProductFavorite(product) },
                        onModifyProduct = { product -> showProductDialogFor = product },
                        onAddProductWithQuantity = { product, qty -> addProductToCart(product, qty) },
                        isCompact = false,
                        useProductTable = uiState.useProductTableInCatalog,
                        prioritizeDeliveryPrice = uiState.prioritizeDeliveryPrice,
                        onViewCartClick = null,
                        onOpenScanner = { showCameraScanner = true },
                        cartCount = cartItems.size,
                        cartTotal = total,
                        onSellUnregisteredClick = { openUnregisteredDialog() },
                        searchFocusRequester = searchBarFocusRequester,
                        onBarcodeScan = barcodeScanCallback,
                        onSearchKeyIntercept = handleSearchKeyIntercept,
                        salesStats = uiState.salesStats,
                        isLoading = uiState.isLoading
                    )
                }

                val ticketPane: @Composable RowScope.() -> Unit = {
                    TicketSection(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        cartItems = cartItems,
                        total = total,
                        onClearCart = { clearCart() },
                        onUpdateQuantity = { item, delta -> addProductToCart(item.product, delta) },
                        onSetQuantity = { item, qty -> setProductQuantityInCart(item.product, qty) },
                        onRemoveItem = { item -> removeCartItem(item) },
                        onCheckout = {
                            paymentAmountInput.clearText()
                            showCheckoutDialog = true
                        },
                        selectedIndex = selectedIndex,
                        onSelectedIndexChange = { selectedIndex = it },
                        onBackClick = null,
                        canUndo = uiState.canUndo,
                        onUndo = { undoLastCartChange() },
                        heldTickets = uiState.heldTickets,
                        onHoldTicket = {
                            viewModel.putCurrentTicketOnHold()
                            reclaimSearchBarFocus()
                        },
                        onResumeHeldTicket = { ticket ->
                            viewModel.resumeHeldTicket(ticket)
                            reclaimSearchBarFocus()
                        },
                        onDiscardHeldTicket = { ticket ->
                            viewModel.discardHeldTicket(ticket)
                            reclaimSearchBarFocus()
                        },
                        selectedCustomer = uiState.selectedCustomer,
                        onAssignCustomerClick = { viewModel.setShowCustomerDialog(true) },
                        onClearCustomerClick = { viewModel.clearSelectedCustomer() },
                        isNarrow = isTicketNarrow,
                        onApplyItemWholesaleClick = {
                            if (cartItems.isNotEmpty()) {
                                val currentIndex = selectedIndex.coerceIn(0, cartItems.lastIndex)
                                val currentItem = cartItems[currentIndex]
                                viewModel.cyclePriceTierForItem(currentItem)
                                reclaimSearchBarFocus()
                            }
                        },
                        onApplyWholesaleClick = { viewModel.cycleTicketPriceTier() },
                        onCycleItemTier = { item -> viewModel.cyclePriceTierForItem(item) },
                        onQuantityFocusChanged = { isCartItemQuantityFocused = it }
                    )
                }

                val currentSwapOrder by rememberUpdatedState(swapOrder)
                val currentTotalWidth by rememberUpdatedState(totalWidth)
                val currentSplitRatio by rememberUpdatedState(uiState.ventaSplitRatio)

                val splitterPane: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(splitterWidth)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { _ ->
                                        isDraggingSplitter = true
                                    },
                                    onDragEnd = {
                                        isDraggingSplitter = false
                                        val availableW = currentTotalWidth - splitterWidth
                                        val currentW = userCatalogWidthDp ?: (availableW * currentSplitRatio)
                                        if (availableW > 0.dp) {
                                            val maxAllowed = currentTotalWidth - minTicketWidth - splitterWidth
                                            val minAllowedRatio = (minCatalogWidth / availableW).coerceIn(0.05f, 0.95f)
                                            val maxAllowedRatio = (maxAllowed / availableW).coerceIn(0.05f, 0.95f)
                                            val lowerBound = minOf(minAllowedRatio, maxAllowedRatio)
                                            val upperBound = maxOf(minAllowedRatio, maxAllowedRatio)
                                            val newRatio = (currentW / availableW).coerceIn(lowerBound, upperBound)
                                            viewModel.saveVentaSplitRatio(newRatio)
                                        }
                                    },
                                    onDragCancel = {
                                        isDraggingSplitter = false
                                        val availableW = currentTotalWidth - splitterWidth
                                        val currentW = userCatalogWidthDp ?: (availableW * currentSplitRatio)
                                        if (availableW > 0.dp) {
                                            val maxAllowed = currentTotalWidth - minTicketWidth - splitterWidth
                                            val minAllowedRatio = (minCatalogWidth / availableW).coerceIn(0.05f, 0.95f)
                                            val maxAllowedRatio = (maxAllowed / availableW).coerceIn(0.05f, 0.95f)
                                            val lowerBound = minOf(minAllowedRatio, maxAllowedRatio)
                                            val upperBound = maxOf(minAllowedRatio, maxAllowedRatio)
                                            val newRatio = (currentW / availableW).coerceIn(lowerBound, upperBound)
                                            viewModel.saveVentaSplitRatio(newRatio)
                                        }
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        val dragAmountDp = if (currentSwapOrder) -dragAmount.toDp() else dragAmount.toDp()
                                        val availableW = currentTotalWidth - splitterWidth
                                        val currentW = userCatalogWidthDp ?: (availableW * currentSplitRatio)
                                        val maxAllowed = currentTotalWidth - minTicketWidth - splitterWidth
                                        userCatalogWidthDp = (currentW + dragAmountDp).coerceIn(minCatalogWidth, maxAllowed)
                                    }
                                )
                            }
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(2.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (swapOrder) {
                        ticketPane()
                        splitterPane()
                        catalogPane()
                    } else {
                        catalogPane()
                        splitterPane()
                        ticketPane()
                    }
                }
            } else {
                SupportingPaneScaffold(
                    directive = navigator.scaffoldDirective,
                    value = navigator.scaffoldValue,
                    paneExpansionState = paneExpansionState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    mainPane = {
                        AnimatedPane {
                            CatalogSection(
                                searchQuery = searchQuery,
                                onSearchQueryChange = { viewModel.onSearchQueryChanged(it) },
                                productsList = productsList,
                                preSortedProducts = uiState.displayedCatalogProducts,
                                sortField = uiState.catalogSortField,
                                sortOrder = uiState.catalogSortOrder,
                                onSortChange = { field, order -> viewModel.onCatalogSortChanged(field, order) },
                                onProductClick = { product ->
                                    if (product.por_peso == 1L) {
                                        showWeightDialogForProduct = product
                                    } else {
                                        addProductToCart(product, 1.0)
                                    }
                                },
                                onToggleFavorite = { product -> toggleProductFavorite(product) },
                                onModifyProduct = { product -> showProductDialogFor = product },
                                onAddProductWithQuantity = { product, qty -> addProductToCart(product, qty) },
                                isCompact = isCompact,
                                useProductTable = uiState.useProductTableInCatalog,
                                prioritizeDeliveryPrice = uiState.prioritizeDeliveryPrice,
                                onViewCartClick = {
                                    if (isAndroid()) {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    }
                                    coroutineScope.launch {
                                        navigator.navigateTo(ThreePaneScaffoldRole.Secondary)
                                    }
                                },
                                onOpenScanner = { showCameraScanner = true },
                                cartCount = cartItems.size,
                                cartTotal = total,
                                onSellUnregisteredClick = { openUnregisteredDialog() },
                                searchFocusRequester = searchBarFocusRequester,
                                onBarcodeScan = barcodeScanCallback,
                                onSearchKeyIntercept = handleSearchKeyIntercept,
                                salesStats = uiState.salesStats,
                                isLoading = uiState.isLoading
                            )
                        }
                    },
                    supportingPane = {
                        AnimatedPane {
                            LaunchedEffect(Unit) {
                                if (isAndroid()) {
                                    delay(50.milliseconds)
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                }
                            }
                            TicketSection(
                                cartItems = cartItems,
                                total = total,
                                onClearCart = { clearCart() },
                                onUpdateQuantity = { item, delta -> addProductToCart(item.product, delta) },
                                onSetQuantity = { item, qty -> setProductQuantityInCart(item.product, qty) },
                                onRemoveItem = { item -> removeCartItem(item) },
                                onCheckout = {
                                    paymentAmountInput.clearText()
                                    showCheckoutDialog = true
                                },
                                selectedIndex = selectedIndex,
                                onSelectedIndexChange = { selectedIndex = it },
                                onBackClick = if (navigator.canNavigateBack()) {
                                    {
                                        if (isAndroid()) {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                        }
                                        coroutineScope.launch {
                                            navigator.navigateBack()
                                        }
                                    }
                                } else null,
                                canUndo = uiState.canUndo,
                                onUndo = { undoLastCartChange() },
                                heldTickets = uiState.heldTickets,
                                onHoldTicket = {
                                    viewModel.putCurrentTicketOnHold()
                                    reclaimSearchBarFocus()
                                },
                                onResumeHeldTicket = { ticket ->
                                    viewModel.resumeHeldTicket(ticket)
                                    reclaimSearchBarFocus()
                                },
                                onDiscardHeldTicket = { ticket ->
                                    viewModel.discardHeldTicket(ticket)
                                    reclaimSearchBarFocus()
                                },
                                selectedCustomer = uiState.selectedCustomer,
                                onAssignCustomerClick = { viewModel.setShowCustomerDialog(true) },
                                onClearCustomerClick = { viewModel.clearSelectedCustomer() },
                                isNarrow = isCompact || totalWidth < 450.dp,
                                onApplyItemWholesaleClick = {
                                    if (cartItems.isNotEmpty()) {
                                        val currentIndex = selectedIndex.coerceIn(0, cartItems.lastIndex)
                                        val currentItem = cartItems[currentIndex]
                                        viewModel.cyclePriceTierForItem(currentItem)
                                        reclaimSearchBarFocus()
                                    }
                                },
                                onApplyWholesaleClick = { viewModel.cycleTicketPriceTier() },
                                onCycleItemTier = { item -> viewModel.cyclePriceTierForItem(item) },
                                onQuantityFocusChanged = { isCartItemQuantityFocused = it }
                            )
                        }
                    }
                )
            }

            // Non-blocking Barcode Not Found Toast Notification
            AnimatedVisibility(
                visible = showBarcodeNotFoundQuery != null,
                enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                ),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .zIndex(100f)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = ShapeDefaults.cardShape,
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 480.dp)
                        .clickable { showBarcodeNotFoundQuery = null }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.sad_face),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.barcode_not_found_title),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(
                                    Res.string.barcode_not_found_message,
                                    showBarcodeNotFoundQuery ?: ""
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                            )
                        }
                        IconButton(
                            onClick = { showBarcodeNotFoundQuery = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.close),
                                contentDescription = stringResource(Res.string.close_button),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Non-blocking Receipt Print Error Notification with Retry
            AnimatedVisibility(
                visible = uiState.receiptPrintError,
                enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                ),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .zIndex(101f)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = ShapeDefaults.cardShape,
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 520.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Error al imprimir el ticket",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = uiState.receiptPrintErrorMessage
                                    ?: "No se pudo conectar con la impresora. Verifica que esté encendida.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                            )
                        }
                        TextButton(
                            onClick = { viewModel.retryLastReceiptPrint() },
                            enabled = !uiState.isPrintingReceipt
                        ) {
                            Text(
                                text = if (uiState.isPrintingReceipt) "Imprimiendo..." else "Reintentar",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissReceiptPrintError() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.close),
                                contentDescription = stringResource(Res.string.close_button),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    }

    // Weight Dialog
    if (showWeightDialogForProduct != null) {
        val product = showWeightDialogForProduct!!

        val weightFocusRequester = remember { FocusRequester() }
        val priceFocusRequester = remember { FocusRequester() }

        val weightState = remember(product.id) {
            TextFieldState("1", initialSelection = TextRange(0, 1))
        }
        val initialPriceText = if (product.precio % 1.0 == 0.0) product.precio.toInt().toString() else product.precio.toString()
        val priceState = remember(product.id) {
            TextFieldState(initialPriceText, initialSelection = TextRange(0, initialPriceText.length))
        }

        var isWeightFocused by remember(product.id) { mutableStateOf(false) }
        var isPriceFocused by remember(product.id) { mutableStateOf(false) }

        var lastInputByPrice by remember(product.id) { mutableStateOf(false) }
        var enteredPriceAmount by remember(product.id) { mutableStateOf<Double?>(null) }

        LaunchedEffect(weightState) {
            snapshotFlow { weightState.text.toString() }.collect { text ->
                if (isWeightFocused) {
                    lastInputByPrice = false
                    enteredPriceAmount = null
                    val weight = text.toDoubleOrNull()
                    if (weight != null && weight >= 0.0) {
                        val calcPrice = weight * product.precio
                        val priceText = if (calcPrice % 1.0 == 0.0) calcPrice.toInt().toString()
                        else ((calcPrice * 100.0).roundToInt() / 100.0).toString()
                        priceState.edit {
                            replace(0, length, priceText)
                            selection = TextRange(0, priceText.length)
                        }
                    } else if (text.isEmpty()) {
                        priceState.clearText()
                    }
                }
            }
        }

        LaunchedEffect(priceState) {
            snapshotFlow { priceState.text.toString() }.collect { text ->
                if (isPriceFocused) {
                    val price = text.toDoubleOrNull()
                    if (price != null && price >= 0.0) {
                        lastInputByPrice = true
                        enteredPriceAmount = price
                        val calcWeight = price / product.precio
                        val weightStr = if (calcWeight % 1.0 == 0.0) calcWeight.toInt().toString()
                        else ((calcWeight * 1000.0).roundToInt() / 1000.0).toString()
                        weightState.edit {
                            replace(0, length, weightStr)
                            selection = TextRange(weightStr.length, weightStr.length)
                        }
                    } else if (text.isEmpty()) {
                        lastInputByPrice = false
                        enteredPriceAmount = null
                        weightState.clearText()
                    }
                }
            }
        }

        LaunchedEffect(product.id) {
            delay(50.milliseconds)
            try {
                weightFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }

        fun handleWeightChange(newWeight: String) {
            lastInputByPrice = false
            enteredPriceAmount = null
            weightState.edit {
                replace(0, length, newWeight)
                selection = TextRange(newWeight.length, newWeight.length)
            }
            val weight = newWeight.toDoubleOrNull()
            if (weight != null && weight >= 0.0) {
                val calcPrice = weight * product.precio
                val priceText = if (calcPrice % 1.0 == 0.0) calcPrice.toInt().toString()
                else ((calcPrice * 100.0).roundToInt() / 100.0).toString()
                priceState.edit {
                    replace(0, length, priceText)
                    selection = TextRange(0, priceText.length)
                }
            } else if (newWeight.isEmpty()) {
                priceState.clearText()
            }
        }

        fun handlePricePresetClick(cash: String) {
            priceState.edit {
                replace(0, length, cash)
                selection = TextRange(0, cash.length)
            }
            val price = cash.toDoubleOrNull()
            if (price != null && price >= 0.0) {
                lastInputByPrice = true
                enteredPriceAmount = price
                val calcWeight = price / product.precio
                val weightStr = if (calcWeight % 1.0 == 0.0) calcWeight.toInt().toString()
                else ((calcWeight * 1000.0).roundToInt() / 1000.0).toString()
                weightState.edit {
                    replace(0, length, weightStr)
                    selection = TextRange(weightStr.length, weightStr.length)
                }
            } else if (cash.isEmpty()) {
                lastInputByPrice = false
                enteredPriceAmount = null
                weightState.clearText()
            }
        }

        fun confirmAddProduct() {
            val weightFromState = weightState.text.toString().toDoubleOrNull() ?: 1.0
            val effectiveQuantity = if (lastInputByPrice && enteredPriceAmount != null && enteredPriceAmount!! > 0.0 && product.precio > 0.0) {
                enteredPriceAmount!! / product.precio
            } else {
                weightFromState
            }
            addProductToCart(product, effectiveQuantity)
            showWeightDialogForProduct = null
        }

        AppAlertDialog(
            onDismissRequest = { showWeightDialogForProduct = null },
            modifier = Modifier
                .widthIn(max = if (isCompact) 460.dp else 680.dp)
                .fillMaxWidth()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && 
                        (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                    ) {
                        confirmAddProduct()
                        true
                    } else false
                },
            shape = ShapeDefaults.cardShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = {
                Column {
                    Text(
                        text = stringResource(Res.string.quantity_prompt_title, product.nombre),
                        fontFamily = googleFlexHeadline,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(Res.string.price_per_kg_label, product.precio.toString().formatPrice()),
                        fontFamily = googleFlexNumeric,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val inputFieldsContent = @Composable {
                        // Left Column: Weight
                        Column(modifier = if (isCompact) Modifier.fillMaxWidth() else Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0.25, 0.5, 0.75, 1.0).forEach { qty ->
                                    val kgSuffix = stringResource(Res.string.kg_suffix)
                                    val label =
                                        "${if (qty % 1.0 == 0.0) qty.toInt().toString() else qty.toString()}$kgSuffix"
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .focusProperties { canFocus = false }
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                MaterialTheme.shapes.small
                                            )
                                            .clip(MaterialTheme.shapes.small)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .clickable { handleWeightChange(qty.toString()) }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            Text(
                                text = stringResource(Res.string.weight_kg_label),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )

                            OutlinedTextField(
                                state = weightState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                inputTransformation = InputTransformation {
                                    val text = asCharSequence()
                                    if (text.isNotEmpty() && !text.matches(Regex("^\\d*\\.?\\d{0,3}$"))) {
                                        revertAllChanges()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .focusRequester(weightFocusRequester)
                                    .focusProperties {
                                        next = priceFocusRequester
                                    }
                                    .onFocusChanged { focusState ->
                                        isWeightFocused = focusState.isFocused
                                        if (focusState.isFocused && weightState.text.isNotEmpty()) {
                                            weightState.edit {
                                                selection = TextRange(0, length)
                                            }
                                        }
                                    }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Tab && !keyEvent.isShiftPressed) {
                                            priceFocusRequester.requestFocus()
                                            true
                                        } else false
                                    },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                onKeyboardAction = { priceFocusRequester.requestFocus() },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )
                        }

                        if (!isCompact) {
                            Spacer(modifier = Modifier.width(20.dp))
                        } else {
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // Right Column: Price/Pesos
                        Column(modifier = if (isCompact) Modifier.fillMaxWidth() else Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(5, 10, 15, 20).forEach { cash ->
                                    val label = "$${cash}"
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .focusProperties { canFocus = false }
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                MaterialTheme.shapes.small
                                            )
                                            .clip(MaterialTheme.shapes.small)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .clickable { handlePricePresetClick(cash.toString()) }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            Text(
                                text = stringResource(Res.string.pesos_currency_label),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )

                            OutlinedTextField(
                                state = priceState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                inputTransformation = InputTransformation {
                                    val text = asCharSequence()
                                    if (text.isNotEmpty() && !text.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                        revertAllChanges()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .focusRequester(priceFocusRequester)
                                    .focusProperties {
                                        previous = weightFocusRequester
                                    }
                                    .onFocusChanged { focusState ->
                                        isPriceFocused = focusState.isFocused
                                        if (focusState.isFocused && priceState.text.isNotEmpty()) {
                                            priceState.edit {
                                                selection = TextRange(0, length)
                                            }
                                        }
                                    }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Tab && keyEvent.isShiftPressed) {
                                            weightFocusRequester.requestFocus()
                                            true
                                        } else false
                                    },
                                prefix = { Text("$", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                onKeyboardAction = {
                                    confirmAddProduct()
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )
                        }


                    }

                    if (isCompact) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            inputFieldsContent()
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            inputFieldsContent()
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmAddProduct()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(stringResource(Res.string.add_button), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showWeightDialogForProduct = null },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text(stringResource(Res.string.cancel), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        )
    }

    // Checkout Dialog
    if (showCheckoutDialog) {
        var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.EFECTIVO) }
        var checkoutError by remember { mutableStateOf<String?>(null) }
        var pendingHighPaymentPrintReceipt by remember { mutableStateOf<Boolean?>(null) }
        val totalCents = (total * 100.0).roundToLong()

        LaunchedEffect(Unit) {
            val formattedTotal = if (totalCents % 100L == 0L) (totalCents / 100L).toString() else (totalCents / 100.0).toString()
            paymentAmountInput.edit {
                replace(0, length, formattedTotal)
                selection = TextRange(0, formattedTotal.length)
            }
            mixedCashState.clearText()
            mixedCardState.clearText()
            mixedTransferState.clearText()
            mixedCreditState.clearText()
            checkoutError = null
            pendingHighPaymentPrintReceipt = null
            if (!isAndroid()) {
                delay(50.milliseconds)
                checkoutFocusRequester.requestFocus()
            }
        }

        val paymentText = paymentAmountInput.text.toString()
        val parsedPaymentAmount = paymentText.toDoubleOrNull()
        val paymentAmount = parsedPaymentAmount ?: 0.0
        val isPaymentAmountWithinCap = paymentText.isEmpty() ||
            (parsedPaymentAmount != null && MonetaryBounds.isWithinMonetaryCap(parsedPaymentAmount))
        val paymentCents = if (isPaymentAmountWithinCap) (paymentAmount * 100.0).roundToLong() else 0L
        val changeCents = (paymentCents - totalCents).coerceAtLeast(0L)
        val change = changeCents / 100.0
        val selectedCustomer = uiState.selectedCustomer

        val mCashRaw = mixedCashState.text.toString()
        val mCardRaw = mixedCardState.text.toString()
        val mTransferRaw = mixedTransferState.text.toString()
        val mCreditRaw = mixedCreditState.text.toString()

        val mCashParsed = mCashRaw.toDoubleOrNull()
        val mCardParsed = mCardRaw.toDoubleOrNull()
        val mTransferParsed = mTransferRaw.toDoubleOrNull()
        val mCreditParsed = mCreditRaw.toDoubleOrNull()

        val mCash = mCashParsed ?: 0.0
        val mCard = mCardParsed ?: 0.0
        val mTransfer = mTransferParsed ?: 0.0
        val mCredit = mCreditParsed ?: 0.0

        val areMixedAmountsWithinCap =
            (mCashRaw.isEmpty() || (mCashParsed != null && MonetaryBounds.isWithinMonetaryCap(mCashParsed))) &&
                (mCardRaw.isEmpty() || (mCardParsed != null && MonetaryBounds.isWithinMonetaryCap(mCardParsed))) &&
                (mTransferRaw.isEmpty() || (mTransferParsed != null && MonetaryBounds.isWithinMonetaryCap(mTransferParsed))) &&
                (mCreditRaw.isEmpty() || (mCreditParsed != null && MonetaryBounds.isWithinMonetaryCap(mCreditParsed)))

        val mCashCents = if (MonetaryBounds.isWithinMonetaryCap(mCash)) (mCash * 100.0).roundToLong() else 0L
        val mCardCents = if (MonetaryBounds.isWithinMonetaryCap(mCard)) (mCard * 100.0).roundToLong() else 0L
        val mTransferCents = if (MonetaryBounds.isWithinMonetaryCap(mTransfer)) (mTransfer * 100.0).roundToLong() else 0L
        val mCreditCents = if (MonetaryBounds.isWithinMonetaryCap(mCredit)) (mCredit * 100.0).roundToLong() else 0L

        val totalReceivedMixtoCents = mCashCents + mCardCents + mTransferCents + mCreditCents
        val totalReceivedMixto = totalReceivedMixtoCents / 100.0
        val nonCashImmediateCents = mCardCents + mTransferCents
        val remainingNeededForCashCents = (totalCents - nonCashImmediateCents - mCreditCents).coerceAtLeast(0L)
        val cambioMixtoCents = if (mCashCents > remainingNeededForCashCents && totalReceivedMixtoCents >= totalCents) {
            mCashCents - remainingNeededForCashCents
        } else 0L
        val cambioMixto = cambioMixtoCents / 100.0

        val isTotalWithinCap = MonetaryBounds.isWithinMonetaryCap(total)
        val hasWholesaleProducts = cartItems.any { it.product.precio == it.product.precio_mayoreo && it.product.precio_mayoreo > 0.0 }
        val isCardBlockedByWholesale = uiState.disallowCardPaymentOnWholesale && hasWholesaleProducts

        val isCashPaymentSuspicious = selectedPaymentMethod == PaymentMethod.EFECTIVO &&
            paymentText.isNotEmpty() &&
            isPaymentAmountWithinCap &&
            MonetaryBounds.isSuspiciouslyHighPayment(paymentAmount, total)
        val isMixtoCashSuspicious = selectedPaymentMethod == PaymentMethod.MIXTO &&
            areMixedAmountsWithinCap &&
            MonetaryBounds.isSuspiciouslyHighPayment(mCash, total)
        val requiresHighPaymentConfirmation = isCashPaymentSuspicious || isMixtoCashSuspicious

        val isCheckoutValid = isTotalWithinCap && when (selectedPaymentMethod) {
            PaymentMethod.EFECTIVO -> isPaymentAmountWithinCap &&
                (paymentCents >= totalCents || paymentText.isEmpty()) &&
                MonetaryBounds.isWithinMonetaryCap(change)
            PaymentMethod.TARJETA -> !isCardBlockedByWholesale
            PaymentMethod.TRANSFERENCIA -> true
            PaymentMethod.MIXTO -> areMixedAmountsWithinCap &&
                totalReceivedMixtoCents >= totalCents &&
                MonetaryBounds.isWithinMonetaryCap((mCashCents + mCardCents + mTransferCents) / 100.0) &&
                MonetaryBounds.isWithinMonetaryCap(cambioMixto) &&
                (mCreditCents == 0L || selectedCustomer != null) &&
                (!isCardBlockedByWholesale || mCardCents == 0L)
            PaymentMethod.CREDITO -> selectedCustomer != null
        }

        val executeCheckout: (Boolean) -> Unit = executeCheckout@{ printReceipt ->
            if (isCheckoutInFlight) return@executeCheckout
            isCheckoutInFlight = true
            checkoutError = null
            val (finalPayment, finalChange) = when (selectedPaymentMethod) {
                PaymentMethod.EFECTIVO -> Pair(
                    if (paymentText.isEmpty()) total else (paymentCents / 100.0),
                    if (paymentText.isEmpty()) 0.0 else change
                )
                PaymentMethod.TARJETA, PaymentMethod.TRANSFERENCIA -> Pair(total, 0.0)
                PaymentMethod.MIXTO -> Pair(
                    (mCashCents + mCardCents + mTransferCents) / 100.0,
                    cambioMixto
                )
                PaymentMethod.CREDITO -> Pair(0.0, 0.0)
            }

            val (montoEfectivo, montoTarjeta, montoTransferencia, montoCredito) = when (selectedPaymentMethod) {
                PaymentMethod.EFECTIVO -> listOf(total, 0.0, 0.0, 0.0)
                PaymentMethod.TARJETA -> listOf(0.0, total, 0.0, 0.0)
                PaymentMethod.TRANSFERENCIA -> listOf(0.0, 0.0, total, 0.0)
                PaymentMethod.CREDITO -> listOf(0.0, 0.0, 0.0, total)
                PaymentMethod.MIXTO -> listOf(
                    ((mCashCents - cambioMixtoCents).coerceAtLeast(0L)) / 100.0,
                    mCardCents / 100.0,
                    mTransferCents / 100.0,
                    mCreditCents / 100.0
                )
            }

            coroutineScope.launch {
                try {
                    val folio = viewModel.processCheckout(
                        pagoCon = finalPayment,
                        cambio = finalChange,
                        metodoPago = selectedPaymentMethod.name,
                        customerId = selectedCustomer?.id,
                        printReceipt = printReceipt,
                        montoEfectivo = montoEfectivo,
                        montoTarjeta = montoTarjeta,
                        montoTransferencia = montoTransferencia,
                        montoCredito = montoCredito
                    )
                    if (folio > 0L) {
                        lastSaleTotal = total
                        lastSaleChange = finalChange
                        lastSaleFolio = folio
                        showCheckoutDialog = false
                        val isShowingOnlyTicketSection = (navigator.scaffoldValue[ThreePaneScaffoldRole.Secondary] == PaneAdaptedValue.Expanded &&
                            navigator.scaffoldValue[ThreePaneScaffoldRole.Primary] == PaneAdaptedValue.Hidden) || (isCompact && navigator.canNavigateBack())
                        if (isShowingOnlyTicketSection) {
                            if (isAndroid()) {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            }
                            if (navigator.canNavigateBack()) {
                                navigator.navigateBack()
                            } else {
                                navigator.navigateTo(ThreePaneScaffoldRole.Primary)
                            }
                        }
                        reclaimSearchBarFocus()
                    }
                } catch (e: IllegalArgumentException) {
                    checkoutError = e.message ?: "Error al validar los montos de la venta."
                } finally {
                    isCheckoutInFlight = false
                }
            }
        }

        val requestCheckout: (Boolean) -> Unit = { printReceipt ->
            if (isCheckoutValid && !isCheckoutInFlight) {
                if (requiresHighPaymentConfirmation) {
                    pendingHighPaymentPrintReceipt = printReceipt
                } else {
                    executeCheckout(printReceipt)
                }
            }
        }

        val checkoutContent: @Composable (modifier: Modifier, onDismiss: () -> Unit) -> Unit = { contentModifier, onDismiss ->
            Column(modifier = contentModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    // Payment Method Choice Buttons (Row 1: Efectivo, Tarjeta, Transferencia | Row 2: Mixto, Crédito)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val row1Methods = listOf(
                            PaymentMethod.EFECTIVO to (stringResource(Res.string.payment_method_efectivo) to Res.drawable.money),
                            PaymentMethod.TARJETA to (stringResource(Res.string.payment_method_tarjeta) to Res.drawable.card),
                            PaymentMethod.TRANSFERENCIA to (stringResource(Res.string.payment_method_transferencia) to Res.drawable.money_transfer)
                        )
                        val row2Methods = listOf(
                            PaymentMethod.MIXTO to (stringResource(Res.string.payment_method_mixto) to Res.drawable.payments),
                            PaymentMethod.CREDITO to (stringResource(Res.string.payment_method_credito) to Res.drawable.person)
                        )

                        listOf(row1Methods, row2Methods).forEach { rowMethods ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowMethods.forEachIndexed { index, (method, info) ->
                                    val (label, icon) = info
                                    val isSelected = selectedPaymentMethod == method
                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            selectedPaymentMethod = method
                                            if (method != PaymentMethod.EFECTIVO) {
                                                paymentAmountInput.clearText()
                                            }
                                        },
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
                                            rowMethods.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(icon),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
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
                    }

                    // Active Customer Badge (if selected)
                    if (selectedCustomer != null) {
                        Surface(
                            shape = ShapeDefaults.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.person),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = selectedCustomer.nombre,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (selectedCustomer.siempreMayoreo) {
                                            Surface(
                                                shape = MaterialTheme.shapes.extraSmall,
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.badge_customer_always_wholesale),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (selectedCustomer.saldoDeudor > 0.0) {
                                        Text(
                                            text = stringResource(Res.string.customer_balance_format, selectedCustomer.saldoDeudor.toString().formatPrice()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val totalWithoutDiscount = (cartItems.sumOf { it.originalPrice * it.quantity } * 100.0).roundToLong() / 100.0
                    val hasDiscount = cartItems.any { ((it.originalPrice * 100.0).roundToLong() - (it.product.precio * 100.0).roundToLong()) > 0L }

                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (hasDiscount) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(Res.string.total_without_discount_label),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "$${totalWithoutDiscount.toString().formatPrice()}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = googleFlexNumeric,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(
                                        fontFamily = googleFlexNumeric,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(Res.string.total_label),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = googleFlexHeadlineEmphasized,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "$${total.toString().formatPrice()}",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.displaySmall,
                                fontFamily = googleFlexHero,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Conditional payment fields based on PaymentMethod
                    when (selectedPaymentMethod) {
                        PaymentMethod.EFECTIVO -> {
                            OutlinedTextField(
                                state = paymentAmountInput,
                                modifier = Modifier.fillMaxWidth().focusRequester(checkoutFocusRequester),
                                prefix = { Text("$ ", fontWeight = FontWeight.Bold) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                lineLimits = TextFieldLineLimits.SingleLine,
                                onKeyboardAction = {
                                    if (isCheckoutValid && !requiresHighPaymentConfirmation) {
                                        executeCheckout(true)
                                    }
                                },
                                inputTransformation = InputTransformation {
                                    val text = asCharSequence()
                                    if (!MonetaryBounds.isValidMonetaryInput(text.toString())) {
                                        revertAllChanges()
                                    }
                                },
                                isError = !isPaymentAmountWithinCap,
                                label = { Text(stringResource(Res.string.cash_received_label)) },
                                placeholder = { Text("0.00") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )

                            val missingCents = totalCents - paymentCents
                            if (!isPaymentAmountWithinCap) {
                                Text(
                                    stringResource(
                                        Res.string.amount_exceeds_limit_error,
                                        MonetaryBounds.MAX_MONETARY_AMOUNT.toString().formatPrice()
                                    ),
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else if (paymentText.isNotEmpty() && missingCents > 0L) {
                                val missingAmount = missingCents / 100.0
                                Text(
                                    stringResource(Res.string.insufficient_amount_error, missingAmount.toString().formatPrice()),
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else if (paymentCents >= totalCents) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stringResource(Res.string.change_to_deliver_label),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "$${change.toString().formatPrice()}",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontFamily = googleFlexNumeric,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp
                                    )
                                }
                            }
                            if (isCashPaymentSuspicious) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            Res.string.high_payment_warning,
                                            paymentAmount.toString().formatPrice(),
                                            total.toString().formatPrice()
                                        ),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        PaymentMethod.MIXTO -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MixedPaymentRow(
                                    iconRes = Res.drawable.money,
                                    label = stringResource(Res.string.checkout_field_efectivo),
                                    state = mixedCashState
                                )
                                MixedPaymentRow(
                                    iconRes = Res.drawable.card,
                                    label = stringResource(Res.string.checkout_field_tarjeta),
                                    state = mixedCardState
                                )
                                MixedPaymentRow(
                                    iconRes = Res.drawable.money_transfer,
                                    label = stringResource(Res.string.checkout_field_transferencia),
                                    state = mixedTransferState
                                )
                                MixedPaymentRow(
                                    iconRes = Res.drawable.person,
                                    label = stringResource(Res.string.checkout_field_credito),
                                    state = mixedCreditState
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(Res.string.checkout_total_received_label),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$${totalReceivedMixto.toString().formatPrice()}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                val missingToCoverCents = (totalCents - totalReceivedMixtoCents).coerceAtLeast(0L)
                                if (missingToCoverCents > 0L) {
                                    val missingToCover = missingToCoverCents / 100.0
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.checkout_missing_to_cover_label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "$${missingToCover.toString().formatPrice()}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else if (cambioMixtoCents > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.checkout_change_label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "$${cambioMixto.toString().formatPrice()}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                if (!areMixedAmountsWithinCap) {
                                    Text(
                                        text = stringResource(
                                            Res.string.amount_exceeds_limit_error,
                                            MonetaryBounds.MAX_MONETARY_AMOUNT.toString().formatPrice()
                                        ),
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                } else if (isMixtoCashSuspicious) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                Res.string.high_payment_warning,
                                                mCash.toString().formatPrice(),
                                                total.toString().formatPrice()
                                            ),
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                if (mCreditCents > 0L) {
                                    if (selectedCustomer == null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.mixed_credit_requires_customer_error),
                                                    color = MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                OutlinedButton(
                                                    onClick = onDismiss,
                                                    modifier = Modifier.align(Alignment.End),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Text(stringResource(Res.string.btn_go_back_to_ticket), fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    } else {
                                        val limitCents = (selectedCustomer.limiteCredito * 100.0).roundToLong()
                                        val totalDebtWithCreditCents = ((selectedCustomer.saldoDeudor * 100.0).roundToLong()) + mCreditCents
                                        val exceeds = limitCents in 1..<totalDebtWithCreditCents
                                        if (exceeds) {
                                            Text(
                                                text = stringResource(Res.string.credit_limit_exceeded_warning, selectedCustomer.limiteCredito.toString().formatPrice()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (mCard > 0.0 && isCardBlockedByWholesale) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.mixed_card_payment_blocked_wholesale_warning),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        PaymentMethod.CREDITO -> {
                            if (selectedCustomer == null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.credit_sale_requires_customer_error),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedButton(
                                            onClick = onDismiss,
                                            modifier = Modifier.align(Alignment.End),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Text(stringResource(Res.string.btn_go_back_to_ticket), fontSize = 12.sp)
                                        }
                                    }
                                }
                            } else {
                                val limit = selectedCustomer.limiteCredito
                                val limitCents = (limit * 100.0).roundToLong()
                                val totalDebtWithCreditCents = ((selectedCustomer.saldoDeudor * 100.0).roundToLong()) + totalCents
                                val exceeds = limitCents in 1..<totalDebtWithCreditCents
                                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                    Text(
                                        text = stringResource(Res.string.credit_charge_summary, total.toString().formatPrice()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (exceeds) {
                                        Text(
                                            text = stringResource(Res.string.credit_limit_exceeded_warning, limit.toString().formatPrice()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        PaymentMethod.TARJETA -> {
                            if (isCardBlockedByWholesale) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.card),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(Res.string.card_payment_blocked_wholesale_warning),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        PaymentMethod.TRANSFERENCIA -> {
                            val clabe = uiState.receiptSettings.transferClabe.trim()
                            val beneficiary = uiState.receiptSettings.transferBeneficiary.trim()

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.money_transfer),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = stringResource(Res.string.transfer_info_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (clabe.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                                    shape = MaterialTheme.shapes.small
                                                )
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.transfer_clabe_label),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = clabe.chunked(4).joinToString("  "),
                                                style = MaterialTheme.typography.displayLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 1.5.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    if (beneficiary.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                                    shape = MaterialTheme.shapes.small
                                                )
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.transfer_beneficiary_label),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = beneficiary,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    if (clabe.isEmpty() && beneficiary.isEmpty()) {
                                        Text(
                                            text = stringResource(Res.string.transfer_no_data_configured),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    checkoutError?.let { errorMsg ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
            }
        }

        if (isAndroid()) {
            val sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
            var isDismissing by remember { mutableStateOf(false) }

            val dismissSheet: () -> Unit = {
                if (!isDismissing) {
                    isDismissing = true
                    coroutineScope.launch {
                        try {
                            sheetState.hide()
                        } finally {
                            if (!sheetState.isVisible) {
                                showCheckoutDialog = false
                            } else {
                                isDismissing = false
                            }
                        }
                    }
                }
            }

            LaunchedEffect(sheetState.currentValue) {
                if (sheetState.currentValue == SheetValue.Expanded && selectedPaymentMethod == PaymentMethod.EFECTIVO) {
                    delay(50.milliseconds)
                    try {
                        checkoutFocusRequester.requestFocus()
                    } catch (_: Exception) {
                    }
                }
            }

            AppModalBottomSheet(
                onDismissRequest = { showCheckoutDialog = false },
                sheetState = sheetState,
                sheetMaxWidth = 720.dp,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                PlatformBackHandler(enabled = sheetState.isVisible && !isDismissing) {
                    dismissSheet()
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(Res.string.checkout_sale_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = dismissSheet) {
                            Icon(
                                painter = painterResource(Res.drawable.close),
                                contentDescription = stringResource(Res.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        checkoutContent(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            dismissSheet
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth >= 420.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { requestCheckout(false) },
                                    enabled = isCheckoutValid,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(stringResource(Res.string.checkout_pay_without_print_button))
                                }
                                Button(
                                    onClick = { requestCheckout(true) },
                                    enabled = isCheckoutValid,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(stringResource(Res.string.checkout_pay_and_print_button))
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { requestCheckout(true) },
                                    enabled = isCheckoutValid,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(stringResource(Res.string.checkout_pay_and_print_button))
                                }
                                OutlinedButton(
                                    onClick = { requestCheckout(false) },
                                    enabled = isCheckoutValid,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(stringResource(Res.string.checkout_pay_without_print_button))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            AppAlertDialog(
                onDismissRequest = { showCheckoutDialog = false },
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .focusable()
                    .onPreviewKeyEvent { keyEvent ->
                        keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                            Key.F1 -> {
                                if (isCheckoutValid && !requiresHighPaymentConfirmation) {
                                    executeCheckout(true)
                                    true
                                } else false
                            }

                            Key.F2 -> {
                                if (isCheckoutValid && !requiresHighPaymentConfirmation) {
                                    executeCheckout(false)
                                    true
                                } else false
                            }

                            Key.Enter, Key.NumPadEnter -> {
                                if (isCheckoutValid && !requiresHighPaymentConfirmation) {
                                    executeCheckout(true)
                                    true
                                } else false
                            }
                            else -> false
                        }
                    },
                shape = ShapeDefaults.cardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                title = { Text(stringResource(Res.string.checkout_sale_title), fontWeight = FontWeight.Bold) },
                text = { checkoutContent(Modifier) { showCheckoutDialog = false } },
                confirmButton = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { requestCheckout(false) },
                            enabled = isCheckoutValid,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(stringResource(Res.string.checkout_pay_without_print_button_desktop))
                        }
                        Button(
                            onClick = { requestCheckout(true) },
                            enabled = isCheckoutValid,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(stringResource(Res.string.checkout_pay_and_print_button_desktop))
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCheckoutDialog = false }) {
                        Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        pendingHighPaymentPrintReceipt?.let { printReceipt ->
            val confirmPaid = if (selectedPaymentMethod == PaymentMethod.MIXTO) mCash else paymentAmount
            val confirmChange = if (selectedPaymentMethod == PaymentMethod.MIXTO) cambioMixto else change
            AppAlertDialog(
                onDismissRequest = { pendingHighPaymentPrintReceipt = null },
                shape = ShapeDefaults.cardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                title = {
                    Text(
                        text = stringResource(Res.string.high_payment_confirm_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = stringResource(
                            Res.string.high_payment_confirm_message,
                            confirmPaid.toString().formatPrice(),
                            total.toString().formatPrice(),
                            confirmChange.toString().formatPrice()
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingHighPaymentPrintReceipt = null
                            executeCheckout(printReceipt)
                        },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(stringResource(Res.string.high_payment_confirm_button))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingHighPaymentPrintReceipt = null }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }
    }
    if (uiState.showCustomerDialog) {
        CustomerSelectionDialog(
            customers = uiState.filteredCustomers,
            searchQuery = uiState.customerSearchQuery,
            selectedCustomer = uiState.selectedCustomer,
            onSearchQueryChange = { viewModel.onCustomerSearchQueryChange(it) },
            onSelectCustomer = { viewModel.selectCustomer(it) },
            onDismissRequest = { viewModel.setShowCustomerDialog(false) }
        )
    }

    // Unregistered Product Dialog
    val notRegisteredCategory = stringResource(Res.string.not_registered)

    if (showUnregisteredDialog) {
        LaunchedEffect(Unit) {
            delay(50.milliseconds)
            unregisteredFocusRequester.requestFocus()
        }

        AppAlertDialog(
            onDismissRequest = { showUnregisteredDialog = false },
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown && 
                    (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                ) {
                    val isNameValid = unregisteredNameState.text.isNotBlank()
                    val priceVal = unregisteredPriceState.text.toString().toDoubleOrNull()
                    val isPriceValid = priceVal != null && priceVal > 0
                    val qtyVal = unregisteredQuantityState.text.toString().toDoubleOrNull()
                    val isQtyValid = qtyVal != null && qtyVal > 0
                    if (isNameValid && isPriceValid && isQtyValid) {
                        val effectivePrice = if (uiState.roundRetailPrice && saveUnregisteredToDatabase) roundPrice(priceVal) else priceVal
                        val dummyProduct = Products(
                            id = "UNREG-${generateUUID()}",
                            codigos = "[]",
                            nombre = unregisteredNameState.text.toString().trim(),
                            precio = effectivePrice,
                            costo = 0.0,
                            categoria = notRegisteredCategory,
                            activo = 1L,
                            por_peso = if (qtyVal % 1.0 != 0.0) 1L else 0L,
                            precio_mayoreo = 0.0,
                            es_favorito = 0L,
                            piezas = 1.0,
                            precio_delivery = 0.0,
                            created_at = currentTimeMillis(),
                            updated_at = currentTimeMillis(),
                            sync_state = "PENDING_INSERT"
                        )
                        if (saveUnregisteredToDatabase) {
                            viewModel.saveProduct(dummyProduct)
                        }
                        addProductToCart(dummyProduct, qtyVal)
                        showUnregisteredDialog = false
                        true
                    } else false
                } else false
            },
            shape = ShapeDefaults.cardShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = {
                Text(
                    text = stringResource(Res.string.sell_unregistered_title),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        state = unregisteredNameState,
                        label = { Text(stringResource(Res.string.header_product_name)) },
                        placeholder = { Text(stringResource(Res.string.unregistered_name_placeholder)) },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(unregisteredFocusRequester),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    OutlinedTextField(
                        state = unregisteredPriceState,
                        inputTransformation = InputTransformation {
                            val text = asCharSequence()
                            if (text.isNotEmpty() && !text.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                revertAllChanges()
                            }
                        },
                        label = { Text(stringResource(Res.string.unit_price_label)) },
                        placeholder = { Text("0.00") },
                        prefix = { Text("$", fontWeight = FontWeight.Bold) },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    OutlinedTextField(
                        state = unregisteredQuantityState,
                        inputTransformation = InputTransformation {
                            val text = asCharSequence()
                            if (text.isNotEmpty() && !text.matches(Regex("^\\d*\\.?\\d{0,3}$"))) {
                                revertAllChanges()
                            }
                        },
                        label = { Text(stringResource(Res.string.quantity_weight_label)) },
                        placeholder = { Text(stringResource(Res.string.default_quantity_placeholder)) },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveUnregisteredToDatabase = !saveUnregisteredToDatabase },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = saveUnregisteredToDatabase,
                            onCheckedChange = { saveUnregisteredToDatabase = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(Res.string.save_unregistered_to_db),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                val isNameValid = unregisteredNameState.text.isNotBlank()
                val priceVal = unregisteredPriceState.text.toString().toDoubleOrNull()
                val isPriceValid = priceVal != null && priceVal > 0
                val qtyVal = unregisteredQuantityState.text.toString().toDoubleOrNull()
                val isQtyValid = qtyVal != null && qtyVal > 0

                Button(
                    onClick = {
                        if (isNameValid && isPriceValid && isQtyValid) {
                            val effectivePrice = if (uiState.roundRetailPrice && saveUnregisteredToDatabase) roundPrice(priceVal) else priceVal
                            val dummyProduct = Products(
                                id = "UNREG-${generateUUID()}",
                                codigos = "[]",
                                nombre = unregisteredNameState.text.toString().trim(),
                                precio = effectivePrice,
                                costo = 0.0,
                                categoria = notRegisteredCategory,
                                activo = 1L,
                                por_peso = if (qtyVal % 1.0 != 0.0) 1L else 0L,
                                precio_mayoreo = 0.0,
                                es_favorito = 0L,
                                piezas = 1.0,
                                precio_delivery = 0.0,
                                created_at = currentTimeMillis(),
                                updated_at = currentTimeMillis(),
                                sync_state = "PENDING_INSERT"
                            )
                            if (saveUnregisteredToDatabase) {
                                viewModel.saveProduct(dummyProduct)
                            }
                            addProductToCart(dummyProduct, qtyVal)
                            showUnregisteredDialog = false
                        }
                    },
                    enabled = isNameValid && isPriceValid && isQtyValid,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(stringResource(Res.string.add_to_ticket_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnregisteredDialog = false }) {
                    Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // PRODUCT FORM DIALOG (from context menu)
    if (showProductDialogFor != null) {
        ProductFormDialog(
            product = showProductDialogFor,
            onDismiss = { showProductDialogFor = null },
            onSave = { updatedProduct ->
                viewModel.updateProduct(updatedProduct)
                showProductDialogFor = null
            },
            onValidateBarcodes = { codes ->
                viewModel.validateBarcodes(codes, showProductDialogFor?.id?.ifEmpty { null })
            },
            existingCategories = uiState.availableCategories,
            existingProducts = uiState.allActiveProducts.ifEmpty { uiState.activeProducts },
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
            googleSearchApiKey = uiState.googleSearchApiKey
        )
    }

    // Camera Scanner Dialog
    if (showCameraScanner) {
        PlatformBarcodeScanner(
            onScanResult = { scannedBarcode -> cameraScanCallback(scannedBarcode) },
            onClose = {
                showCameraScanner = false
                lastScannedProduct = null
                cameraScannerFeedback = null
            },
            statusMessage = cameraScannerFeedback,
            lastScannedProduct = lastScannedProduct,
            lastScannedQuantity = currentScannedQuantity,
            onUndo = handleUndoLastScan,
            onQuantityChange = handleQuantityChange,
            prioritizeDeliveryPrice = uiState.prioritizeDeliveryPrice,
            onGoToCart = {
                showCameraScanner = false
                lastScannedProduct = null
                cameraScannerFeedback = null
                viewModel.requestOpenTicketPane()
            }
        )
    }

    // Cash Movement Dialogs (Entrada / Salida)
    CashMovementDialogs(
        showInflowDialog = uiState.showInflowDialog,
        showOutflowDialog = uiState.showOutflowDialog,
        isLoading = uiState.isRecordingMovement,
        errorMessage = uiState.shiftActionError,
        movements = uiState.activeShiftMovements,
        onRecordMovement = { type, amount, reason ->
            viewModel.recordCashMovement(type, amount, reason)
        },
        onDismiss = { viewModel.dismissShiftDialogs() }
    )
}

@Composable
private fun MixedPaymentRow(
    iconRes: DrawableResource,
    label: String,
    state: TextFieldState
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        OutlinedTextField(
            state = state,
            inputTransformation = InputTransformation {
                val text = asCharSequence()
                if (!MonetaryBounds.isValidMonetaryInput(text.toString())) {
                    revertAllChanges()
                }
            },
            placeholder = {
                Text(
                    text = "0.00",
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            },
            prefix = { Text("$ ") },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.End),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.width(130.dp)
        )
    }
}

