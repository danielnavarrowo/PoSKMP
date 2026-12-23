package com.dnavarro.poskmp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.googleFlexDisplay
import com.dnavarro.poskmp.theme.googleFlexHeadline
import com.dnavarro.poskmp.theme.googleFlexHero
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.util.SoundManager
import com.dnavarro.poskmp.util.formatCurrentDate
import com.dnavarro.poskmp.util.formatCurrentTime
import com.dnavarro.poskmp.util.formatPrice
import com.dnavarro.poskmp.util.isAndroid
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.barcode_input_placeholder
import poskmp.shared.generated.resources.barcode_scanner
import poskmp.shared.generated.resources.category_label_format
import poskmp.shared.generated.resources.clear_desc
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.close_button
import poskmp.shared.generated.resources.cost_label
import poskmp.shared.generated.resources.delivery_price_label
import poskmp.shared.generated.resources.header_retail_price
import poskmp.shared.generated.resources.no_category
import poskmp.shared.generated.resources.per_kg_suffix
import poskmp.shared.generated.resources.pieces_count_label
import poskmp.shared.generated.resources.price_checker_title
import poskmp.shared.generated.resources.price_per_piece_fmt
import poskmp.shared.generated.resources.product_not_found
import poskmp.shared.generated.resources.scan_with_camera_desc
import poskmp.shared.generated.resources.search
import poskmp.shared.generated.resources.search_desc
import poskmp.shared.generated.resources.warning
import poskmp.shared.generated.resources.wholesale
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import com.dnavarro.poskmp.ui.components.AppDialog

@Composable
fun ChecadorContent(
    repository: ProductRepository,
    onClose: (() -> Unit)? = null,
    showHeaderTitle: Boolean = true,
    showExtraPrices: Boolean = false,
    prioritizeDeliveryPrice: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val settingsRepository = koinInject<SettingsRepository>()
    val settingsPrioritizeDelivery by settingsRepository.prioritizeDeliveryPriceFlow.collectAsStateWithLifecycle(initialValue = false)
    val beepOnBarcodeScan by settingsRepository.beepOnBarcodeScanFlow.collectAsStateWithLifecycle(initialValue = false)
    val effectivePrioritizeDelivery = prioritizeDeliveryPrice ?: settingsPrioritizeDelivery

    val barcodeState = rememberTextFieldState()
    var searchedProduct by remember { mutableStateOf<Products?>(null) }
    var hasSearched by remember { mutableStateOf(false) }
    var scanCount by remember { mutableIntStateOf(0) }
    var showCameraScanner by remember { mutableStateOf(isCameraScannerAvailable()) }
    var lastScannedProduct by remember { mutableStateOf<Products?>(null) }
    var cameraScannerFeedback by remember { mutableStateOf<String?>(null) }
    var checadorQuantity by remember { mutableDoubleStateOf(1.0) }

    val focusRequester = remember { FocusRequester() }
    var isInputFocused by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun performSearch() {
        val code = barcodeState.text.toString().trim()
        if (code.isEmpty()) return
        barcodeState.clearText()

        scope.launch {
            val result = repository.findProductByBarcode(code)
            searchedProduct = result
            hasSearched = true
            scanCount++
            lastScannedProduct = result
            checadorQuantity = 1.0
            cameraScannerFeedback = if (result == null) "Producto no encontrado: $code" else null
            if (result == null) {
                SoundManager.playErrorSound()
            } else if (beepOnBarcodeScan) {
                SoundManager.playBeepSound()
            }
        }
    }

    // 10-second auto-reset timer back to initial state after scanning a product or error
    LaunchedEffect(searchedProduct, hasSearched, scanCount) {
        if (hasSearched || searchedProduct != null) {
            delay(10.seconds)
            searchedProduct = null
            hasSearched = false
            barcodeState.clearText()
        }
    }

    // Keep focus on the barcode input field whenever the camera scanner is not active
    LaunchedEffect(showCameraScanner, isInputFocused, searchedProduct != null || hasSearched) {
        if (!showCameraScanner && !isInputFocused) {
            while (isActive && !isInputFocused) {
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {
                }
                delay(100.milliseconds)
            }
        }
    }

    if (!showCameraScanner) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                    ) {
                        performSearch()
                        true
                    } else false
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showHeaderTitle) {
                Text(
                    text = stringResource(Res.string.price_checker_title),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Input field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(
                        color = if (barcodeState.text.isNotEmpty())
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
                        if (barcodeState.text.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.barcode_input_placeholder),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                ),
                                textAlign = TextAlign.Start
                            )
                        }

                        BasicTextField(
                            state = barcodeState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isInputFocused = it.isFocused },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            ),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
                            onKeyboardAction = { performSearch() },
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                        )
                    }

                    if (barcodeState.text.isNotEmpty()) {
                        IconButton(
                            modifier = Modifier.size(32.dp),
                            onClick = {
                                barcodeState.clearText()
                                searchedProduct = null
                                hasSearched = false
                                focusRequester.requestFocus()
                            }
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.close),
                                contentDescription = stringResource(Res.string.clear_desc),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (isCameraScannerAvailable()) {
                        if (barcodeState.text.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        IconButton(
                            modifier = Modifier.size(32.dp),
                            onClick = { showCameraScanner = true }
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.barcode_scanner),
                                contentDescription = stringResource(Res.string.scan_with_camera_desc),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Product details display area (For Desktop or manual search when camera scanner is not active)
            if (searchedProduct != null && (!isAndroid() || !isCameraScannerAvailable())) {
                val product = searchedProduct!!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = product.nombre,
                        fontFamily = googleFlexHeadline,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val perKgSuffix = stringResource(Res.string.per_kg_suffix)
                    val suffix = if (product.por_peso == 1L) perKgSuffix else ""
                    val hasMultiplePieces = product.piezas != 1.0 && product.piezas > 0.0
                    val pricePerPiece = if (hasMultiplePieces) product.precio / product.piezas else 0.0
                    val wholesalePerPiece = if (hasMultiplePieces) product.precio_mayoreo / product.piezas else 0.0
                    val deliveryPerPiece = if (hasMultiplePieces) product.precio_delivery / product.piezas else 0.0

                    val hasDeliveryPrice = product.precio_delivery > 0.0
                    val isDeliveryHighlighted = effectivePrioritizeDelivery && hasDeliveryPrice
                    val isRetailHighlighted = !isDeliveryHighlighted

                    val highlightedModifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = ShapeDefaults.cardShape
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)

                    if (showExtraPrices) {
                        val renderedPricesCount = (if (product.costo > 0.0) 1 else 0) +
                                (if (product.precio_mayoreo > 0.0) 1 else 0) +
                                (if (product.precio > 0.0) 1 else 0) +
                                (if (hasDeliveryPrice) 1 else 0)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = if (renderedPricesCount <= 1) Arrangement.Center else Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (product.costo > 0.0) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(Res.string.cost_label),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$${product.costo.toString().formatPrice()}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    if (hasMultiplePieces) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = stringResource(Res.string.pieces_count_label, product.piezas.toInt().toString()),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            if (product.precio_mayoreo > 0.0) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(Res.string.wholesale),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$${product.precio_mayoreo.toString().formatPrice()}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    if (hasMultiplePieces) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = stringResource(Res.string.price_per_piece_fmt, wholesalePerPiece.toString().formatPrice()),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            if (product.precio > 0.0) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = if (isRetailHighlighted) highlightedModifier else Modifier
                                ) {
                                    Text(
                                        text = stringResource(Res.string.header_retail_price),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isRetailHighlighted) {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = "$${product.precio.toString().formatPrice()}$suffix",
                                        style = if (isRetailHighlighted) {
                                            MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        } else {
                                            MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    )
                                    if (hasMultiplePieces) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = stringResource(Res.string.price_per_piece_fmt, pricePerPiece.toString().formatPrice()),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            if (hasDeliveryPrice) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = if (isDeliveryHighlighted) highlightedModifier else Modifier
                                ) {
                                    Text(
                                        text = stringResource(Res.string.delivery_price_label),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isDeliveryHighlighted) {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = "$${product.precio_delivery.toString().formatPrice()}$suffix",
                                        style = if (isDeliveryHighlighted) {
                                            MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        } else {
                                            MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    )
                                    if (hasMultiplePieces) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = stringResource(Res.string.price_per_piece_fmt, deliveryPerPiece.toString().formatPrice()),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val isDeliveryActive = effectivePrioritizeDelivery && hasDeliveryPrice
                        val effectiveUnitPrice = if (isDeliveryActive) product.precio_delivery else product.precio
                        val effectivePricePerPiece = if (hasMultiplePieces) effectiveUnitPrice / product.piezas else 0.0

                        Text(
                            text = "$${effectiveUnitPrice.toString().formatPrice()}$suffix",
                            fontFamily = googleFlexHero,
                            fontWeight = FontWeight.Black,
                            fontSize = 42.sp,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        if (hasMultiplePieces) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(Res.string.pieces_count_label, product.piezas.toInt().toString()),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(Res.string.price_per_piece_fmt, effectivePricePerPiece.toString().formatPrice()),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val categoryText = product.categoria ?: stringResource(Res.string.no_category)
                    Text(
                        text = stringResource(Res.string.category_label_format, categoryText),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (hasSearched) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.warning),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(Res.string.product_not_found),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onClose != null) {
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(stringResource(Res.string.close_button))
                    }
                }
            }
        }
    }

    if (showCameraScanner) {
        PlatformBarcodeScanner(
            onScanResult = { scannedCode ->
                scope.launch {
                    val code = scannedCode.trim()
                    val product = repository.findProductByBarcode(code)
                    if (product != null) {
                        if (beepOnBarcodeScan) {
                            SoundManager.playBeepSound()
                        }
                        searchedProduct = product
                        hasSearched = true
                        scanCount++
                        lastScannedProduct = product
                        checadorQuantity = 1.0
                        cameraScannerFeedback = null
                        barcodeState.clearText()
                    } else {
                        lastScannedProduct = null
                        cameraScannerFeedback = "Producto no encontrado: $code"
                        SoundManager.playErrorSound()
                    }
                }
            },
            onClose = {
                showCameraScanner = false
                lastScannedProduct = null
                cameraScannerFeedback = null
                if (isAndroid() && isCameraScannerAvailable() && onClose != null) {
                    onClose()
                }
            },
            statusMessage = cameraScannerFeedback,
            lastScannedProduct = lastScannedProduct,
            lastScannedQuantity = checadorQuantity,
            onQuantityChange = { delta ->
                checadorQuantity = (checadorQuantity + delta).coerceAtLeast(1.0)
            },
            isChecadorMode = showExtraPrices
        )
    }
}

@Composable
fun ChecadorDialog(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    repository: ProductRepository,
    showExtraPrices: Boolean = false,
    prioritizeDeliveryPrice: Boolean? = null
) {
    if (!showDialog) return

    if (isAndroid() && isCameraScannerAvailable()) {
        ChecadorContent(
            repository = repository,
            onClose = onDismiss,
            showHeaderTitle = false,
            showExtraPrices = showExtraPrices,
            prioritizeDeliveryPrice = prioritizeDeliveryPrice
        )
    } else {
        AppDialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 360.dp, max = 800.dp)
                    .fillMaxWidth(0.92f),
                shape = ShapeDefaults.cardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 6.dp
            ) {
                Box(modifier = Modifier.padding(24.dp)) {
                    ChecadorContent(
                        repository = repository,
                        onClose = onDismiss,
                        showHeaderTitle = true,
                        showExtraPrices = showExtraPrices,
                        prioritizeDeliveryPrice = prioritizeDeliveryPrice
                    )
                }
            }
        }
    }
}

@Composable
fun ChecadorScreen(
    repository: ProductRepository,
    showExtraPrices: Boolean = false,
    currentDateText: String = "",
    currentTimeText: String = "",
    onNavigateToAjustes: (() -> Unit)? = null,
    onOpenScanner: (() -> Unit)? = null,
    refocusTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val settingsRepository = koinInject<SettingsRepository>()
    val beepOnBarcodeScan by settingsRepository.beepOnBarcodeScanFlow.collectAsStateWithLifecycle(initialValue = false)
    var foregroundColor by remember { mutableStateOf(Color.Black) }

    val barcodeState = rememberTextFieldState()
    var searchedProduct by remember { mutableStateOf<Products?>(null) }
    var hasSearched by remember { mutableStateOf(false) }
    var scanCount by remember { mutableIntStateOf(0) }
    var showCameraScanner by remember { mutableStateOf(onOpenScanner == null && isCameraScannerAvailable()) }
    var lastScannedProduct by remember { mutableStateOf<Products?>(null) }
    var cameraScannerFeedback by remember { mutableStateOf<String?>(null) }
    var checadorQuantity by remember { mutableDoubleStateOf(1.0) }

    val focusRequester = remember { FocusRequester() }
    var isInputFocused by remember { mutableStateOf(false) }
    val windowInfo = LocalWindowInfo.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var displayDateText by remember(currentDateText) { mutableStateOf(currentDateText.ifEmpty { formatCurrentDate() }) }
    var displayTimeText by remember(currentTimeText) { mutableStateOf(currentTimeText.ifEmpty { formatCurrentTime() }) }

    if (currentDateText.isEmpty() || currentTimeText.isEmpty()) {
        LaunchedEffect(Unit) {
            while (isActive) {
                displayDateText = formatCurrentDate()
                displayTimeText = formatCurrentTime()
                delay(1000.milliseconds)
            }
        }
    }

    val requestOpenScanner = {
        if (onOpenScanner != null) {
            onOpenScanner()
        } else {
            showCameraScanner = true
        }
    }

    fun performSearch() {
        val code = barcodeState.text.toString().trim()
        if (code.isEmpty()) return
        barcodeState.clearText()

        scope.launch {
            val result = repository.findProductByBarcode(code)
            searchedProduct = result
            hasSearched = true
            scanCount++
            lastScannedProduct = result
            checadorQuantity = 1.0
            cameraScannerFeedback = if (result == null) "Producto no encontrado: $code" else null
            if (result == null) {
                SoundManager.playErrorSound()
            } else if (beepOnBarcodeScan) {
                SoundManager.playBeepSound()
            }
            barcodeState.clearText()
        }
    }

    // 10-second auto-reset timer back to initial state after scanning a product or error
    LaunchedEffect(searchedProduct, hasSearched, scanCount) {
        if (hasSearched || searchedProduct != null) {
            delay(10.seconds)
            searchedProduct = null
            hasSearched = false
            barcodeState.clearText()
        }
    }

    // Keep focus on the persistent barcode input field whenever the camera scanner is not active
    LaunchedEffect(showCameraScanner, isInputFocused, windowInfo.isWindowFocused, refocusTrigger) {
        if (!showCameraScanner) {
            if (!isInputFocused || windowInfo.isWindowFocused || refocusTrigger > 0) {
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {
                }
            }
            while (isActive && !isInputFocused) {
                delay(100.milliseconds)
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {
                }
            }
        }
    }

    if (onOpenScanner == null && showCameraScanner && isAndroid() && isCameraScannerAvailable()) {
        PlatformBarcodeScanner(
            onScanResult = { scannedCode ->
                scope.launch {
                    val code = scannedCode.trim()
                    val product = repository.findProductByBarcode(code)
                    if (product != null) {
                        if (beepOnBarcodeScan) {
                            SoundManager.playBeepSound()
                        }
                        searchedProduct = product
                        hasSearched = true
                        scanCount++
                        lastScannedProduct = product
                        checadorQuantity = 1.0
                        cameraScannerFeedback = null
                        barcodeState.clearText()
                    } else {
                        lastScannedProduct = null
                        cameraScannerFeedback = "Producto no encontrado: $code"
                        SoundManager.playErrorSound()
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
            lastScannedQuantity = checadorQuantity,
            onQuantityChange = { delta ->
                checadorQuantity = (checadorQuantity + delta).coerceAtLeast(1.0)
            },
            isChecadorMode = showExtraPrices
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {
                        }
                    }
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                    ) {
                        performSearch()
                        true
                    } else false
                }
        ) {
            // Animated multi-color gradient shader background or custom image background
            ChecadorAnimatedBackground(
                onForegroundColorChanged = { foregroundColor = it },
                modifier = Modifier.fillMaxSize()
            )

            // Single persistent, always-mounted BasicTextField so focus is never lost across idle <-> result transitions
            BasicTextField(
                state = barcodeState,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
                onKeyboardAction = { performSearch() },
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0.01f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { isInputFocused = it.isFocused }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                // Two Columns Row taking the available height above date/time
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT COLUMN: "Checador de precios" + Product name (or idle title) with black font weight and dynamic font size
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {

                            // Dynamic product name taking the available height with FontWeight.Black
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchedProduct != null) {
                                    AutoSizingText(
                                        text = searchedProduct!!.nombre,
                                        color = foregroundColor,
                                        fontWeight = FontWeight.Bold,
                                        minFontSize = 16.sp,
                                        maxFontSize = 360.sp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (hasSearched) {
                                    AutoSizingText(
                                        text = stringResource(Res.string.product_not_found),
                                        color = foregroundColor,
                                        fontWeight = FontWeight.Bold,
                                        minFontSize = 16.sp,
                                        maxFontSize = 360.sp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AutoSizingText(
                                        text = stringResource(Res.string.price_checker_title),
                                        color = foregroundColor,
                                        fontWeight = FontWeight.Black,
                                        minFontSize = 20.sp,
                                        maxFontSize = 360.sp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    // RIGHT COLUMN: Prices and metrics in rows
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        if (searchedProduct != null) {
                            val product = searchedProduct!!
                            val perKgSuffix = stringResource(Res.string.per_kg_suffix)
                            val suffix = if (product.por_peso == 1L) perKgSuffix else ""
                            val hasMultiplePieces = product.piezas != 1.0 && product.piezas > 0.0
                            val pricePerPiece = if (hasMultiplePieces) product.precio / product.piezas else 0.0
                            val wholesalePerPiece = if (hasMultiplePieces) product.precio_mayoreo / product.piezas else 0.0
                            val deliveryPerPiece = if (hasMultiplePieces) product.precio_delivery / product.piezas else 0.0

                            // Row 1: Retail Price (Primary)
                            ChecadorMetricRow(
                                title = stringResource(Res.string.header_retail_price),
                                value = "$${product.precio.toString().formatPrice()}$suffix",
                                subtitle =  null,
                                isPrimary = true,
                                contentColor = foregroundColor
                            )

                            // Row 2: Wholesale Price
                            if (product.precio_mayoreo > 0.0 && showExtraPrices) {
                                ChecadorMetricRow(
                                    title = stringResource(Res.string.wholesale),
                                    value = "$${product.precio_mayoreo.toString().formatPrice()}",
                                    subtitle = if (hasMultiplePieces) {
                                        stringResource(Res.string.price_per_piece_fmt, wholesalePerPiece.toString().formatPrice())
                                    } else null,
                                    contentColor = foregroundColor
                                )
                            }

                            // Delivery Price
                            if (product.precio_delivery > 0.0 && showExtraPrices) {
                                ChecadorMetricRow(
                                    title = stringResource(Res.string.delivery_price_label),
                                    value = "$${product.precio_delivery.toString().formatPrice()}$suffix",
                                    subtitle = if (hasMultiplePieces) {
                                        stringResource(Res.string.price_per_piece_fmt, deliveryPerPiece.toString().formatPrice())
                                    } else null,
                                    contentColor = foregroundColor
                                )
                            }

                            // Row 3: Cost (if enabled)
                            if (showExtraPrices) {
                                ChecadorMetricRow(
                                    title = stringResource(Res.string.cost_label),
                                    value = "$${product.costo.toString().formatPrice()}",
                                    contentColor = foregroundColor
                                )
                            }

                            // Row 4: Pieces per packaging (if multiple pieces)
                            if (hasMultiplePieces) {
                                ChecadorMetricRow(
                                    title = stringResource(Res.string.price_per_piece_fmt, ""),
                                    value = "$${pricePerPiece.toString().formatPrice()}",
                                    subtitle = "Contiene ${product.piezas.toInt()} piezas",
                                    contentColor = foregroundColor
                                )
                            }

                        } else if (hasSearched) {
                            Box(Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(Res.drawable.warning),
                                    contentDescription = null,
                                    tint = foregroundColor,
                                    modifier = Modifier.size(256.dp)
                                )
                            }

                        } else {
                            // Idle state right column: Input card & scanner prompt
                            Box(

                                modifier = Modifier.fillMaxWidth().background(color = Color.Transparent,
                                    shape = ShapeDefaults.cardShape
                                ),

                                ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(20.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.barcode_scanner),
                                        contentDescription = null,
                                        tint = foregroundColor,
                                        modifier = Modifier
                                            .size(256.dp)
                                            .then(
                                                if (isAndroid() && isCameraScannerAvailable()) {
                                                    Modifier.clickable { requestOpenScanner() }
                                                } else Modifier
                                            )
                                    )

                                    if (isAndroid() && isCameraScannerAvailable()) {
                                        Button(
                                            onClick = requestOpenScanner,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.barcode_scanner),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(Res.string.scan_with_camera_desc))
                                        }
                                    }

                                    // Visual input display synced with the persistent always-focused BasicTextField
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .background(
                                                color = Color.White.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .pointerInput(Unit) {
                                                detectTapGestures {
                                                    try {
                                                        focusRequester.requestFocus()
                                                    } catch (_: Exception) {
                                                    }
                                                    keyboardController?.show()
                                                }
                                            }
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val currentBarcodeText = barcodeState.text.toString()
                                        if (currentBarcodeText.isEmpty()) {
                                            Text(
                                                text = "Acerca el código de barras al escáner...",
                                                fontSize = 16.sp,
                                                color = foregroundColor.copy(alpha = 0.6f),
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        } else {
                                            Text(
                                                text = currentBarcodeText,
                                                fontFamily = googleFlexNumeric,
                                                color = foregroundColor,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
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

                // BOTTOM: Date and Time
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, start = 8.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayDateText,
                        color = foregroundColor,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = displayTimeText,
                        color = foregroundColor,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .clickable {
                                if (onNavigateToAjustes != null) {
                                    onNavigateToAjustes()
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoSizingText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Black,
    fontWeight: FontWeight = FontWeight.Black,
    textAlign: TextAlign = TextAlign.Start,
    minFontSize: TextUnit = 16.sp,
    maxFontSize: TextUnit = 360.sp
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val displayFamily = googleFlexDisplay

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        val widthPx = with(density) { maxWidth.roundToPx() }
        val heightPx = with(density) { maxHeight.roundToPx() }

        val optimalFontSize = remember(text, widthPx, heightPx, fontWeight, minFontSize, maxFontSize, displayFamily) {
            val trimmedText = text.trim()
            if (widthPx <= 0 || heightPx <= 0 || trimmedText.isBlank()) {
                minFontSize
            } else {
                val words = trimmedText.split(Regex("\\s+")).filter { it.isNotEmpty() }
                val safetyMarginPx = with(density) { 8.dp.roundToPx() }
                val safeWidthPx = (widthPx - safetyMarginPx).coerceAtLeast(1)
                val safeHeightPx = (heightPx - safetyMarginPx).coerceAtLeast(1)

                val baseStyle = TextStyle(
                    fontFamily = displayFamily,
                    fontWeight = fontWeight,
                    textAlign = textAlign
                )

                var low = minOf(minFontSize.value, 12f)
                var high = maxFontSize.value
                var best = low

                for (i in 0..15) {
                    if (high - low < 0.5f) break
                    val mid = (low + high) / 2f
                    val testStyle = baseStyle.copy(
                        fontSize = mid.sp,
                        lineHeight = (mid * 1.05f).sp
                    )

                    // 1. Ensure EVERY individual word fits on a single line horizontally without overflowing safeWidthPx
                    val allWordsFit = words.all { word ->
                        val wordMeasurement = textMeasurer.measure(
                            text = AnnotatedString(word),
                            style = testStyle,
                            constraints = Constraints(
                                maxWidth = Constraints.Infinity,
                                maxHeight = Constraints.Infinity
                            )
                        )
                        wordMeasurement.size.width <= safeWidthPx && !wordMeasurement.hasVisualOverflow
                    }

                    if (!allWordsFit) {
                        // Word cannot fit on a single line without being truncated or broken
                        high = mid
                        continue
                    }

                    // 2. Measure the full text wrapped at safeWidthPx
                    val measured = textMeasurer.measure(
                        text = AnnotatedString(trimmedText),
                        style = testStyle,
                        constraints = Constraints(
                            maxWidth = safeWidthPx,
                            maxHeight = Constraints.Infinity
                        )
                    )

                    val fitsWidth = measured.size.width <= safeWidthPx && !measured.hasVisualOverflow
                    val fitsHeight = measured.size.height <= safeHeightPx

                    // 3. Verify that Compose didn't break in the middle of any word across lines
                    val noWordSplit = (0 until measured.lineCount - 1).all { lineIdx ->
                        val lineEnd = measured.getLineEnd(lineIdx)
                        lineEnd !in 1 until trimmedText.length || trimmedText[lineEnd - 1].isWhitespace() ||
                                trimmedText[lineEnd].isWhitespace() ||
                                trimmedText[lineEnd - 1] == '-' ||
                                trimmedText[lineEnd - 1] == '/'
                    }

                    // 4. Verify that each line doesn't overflow horizontally
                    val noLineOverflow = (0 until measured.lineCount).all { lineIdx ->
                        (measured.getLineRight(lineIdx) - measured.getLineLeft(lineIdx)) <= safeWidthPx
                    }

                    if (fitsWidth && fitsHeight && noWordSplit && noLineOverflow) {
                        best = mid
                        low = mid // Try a larger font size
                    } else {
                        high = mid // Too big, scale down
                    }
                }
                best.sp
            }
        }

        Text(
            text = text,
            color = color,
            fontFamily = displayFamily,
            fontWeight = fontWeight,
            fontSize = optimalFontSize,
            lineHeight = optimalFontSize * 1.05f,
            textAlign = textAlign,
            softWrap = true,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ChecadorMetricRow(
    title: String,
    value: String,
    subtitle: String? = null,
    isPrimary: Boolean = false,
    contentColor: Color = Color.Black,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isPrimary) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f)
        ),
        shape = ShapeDefaults.cardShape,
        border = BorderStroke(
            1.dp,
            if (isPrimary) Color.White.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.2f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (isPrimary) 20.dp else 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                    ),
                    color = contentColor.copy(alpha = if (isPrimary) 1f else 0.8f)
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = contentColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = value,
                style = if (isPrimary) {
                    MaterialTheme.typography.displayLarge.copy(
                        fontFamily = googleFlexHero,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        fontSize = 128.sp
                    )
                } else {
                    MaterialTheme.typography.displayLarge.copy(
                        fontFamily = googleFlexNumeric,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        fontSize = 72.sp
                    )
                }
            ,
                textAlign = TextAlign.End
            )
        }
    }
}
