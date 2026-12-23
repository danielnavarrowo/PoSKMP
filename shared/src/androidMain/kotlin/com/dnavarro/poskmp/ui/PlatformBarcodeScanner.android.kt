    package com.dnavarro.poskmp.ui

import android.Manifest
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.util.formatPrice
import com.dnavarro.poskmp.util.formatQuantity
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.add
import poskmp.shared.generated.resources.camera_permission_required_desc
import poskmp.shared.generated.resources.camera_permission_required_title
import poskmp.shared.generated.resources.cancel
import poskmp.shared.generated.resources.check
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.close_scanner_desc
import poskmp.shared.generated.resources.cost_label
import poskmp.shared.generated.resources.decrease_desc
import poskmp.shared.generated.resources.delete
import poskmp.shared.generated.resources.delete_button
import poskmp.shared.generated.resources.edit
import poskmp.shared.generated.resources.edit_desc
import poskmp.shared.generated.resources.flash_off
import poskmp.shared.generated.resources.flash_on
import poskmp.shared.generated.resources.go_to_cart_button
import poskmp.shared.generated.resources.grant_permission_button
import poskmp.shared.generated.resources.header_delivery_price
import poskmp.shared.generated.resources.header_pieces
import poskmp.shared.generated.resources.header_retail_price
import poskmp.shared.generated.resources.increase_desc
import poskmp.shared.generated.resources.photo_camera
import poskmp.shared.generated.resources.pieces_count_label
import poskmp.shared.generated.resources.price_per_piece_short_fmt
import poskmp.shared.generated.resources.product_added_message
import poskmp.shared.generated.resources.remove
import poskmp.shared.generated.resources.shopping_cart
import poskmp.shared.generated.resources.torch_desc
import poskmp.shared.generated.resources.wholesale
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.milliseconds
import com.dnavarro.poskmp.ui.components.AppDialog

    @Suppress("SameReturnValue")
actual fun isCameraScannerAvailable(): Boolean = true

@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun PlatformBarcodeScanner(
    onScanResult: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
    statusMessage: String?,
    lastScannedProduct: Products?,
    lastScannedQuantity: Double,
    onUndo: (() -> Unit)?,
    onQuantityChange: ((Double) -> Unit)?,
    isChecadorMode: Boolean,
    prioritizeDeliveryPrice: Boolean,
    onEditProduct: ((Products) -> Unit)?,
    onGoToCart: (() -> Unit)?
) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    AppDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
        ) {
            if (cameraPermissionState.status.isGranted) {
                CameraPreviewScreen(
                    onScanResult = onScanResult,
                    onClose = onClose,
                    statusMessage = statusMessage,
                    lastScannedProduct = lastScannedProduct,
                    lastScannedQuantity = lastScannedQuantity,
                    onUndo = onUndo,
                    onQuantityChange = onQuantityChange,
                    isChecadorMode = isChecadorMode,
                    prioritizeDeliveryPrice = prioritizeDeliveryPrice,
                    onEditProduct = onEditProduct,
                    onGoToCart = onGoToCart
                )
            } else {
                PermissionRationaleScreen(
                    onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                    onCancel = onClose
                )
            }
        }
    }
}


@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun CameraPreviewScreen(
    onScanResult: (String) -> Unit,
    onClose: () -> Unit,
    statusMessage: String? = null,
    lastScannedProduct: Products? = null,
    lastScannedQuantity: Double = 1.0,
    onUndo: (() -> Unit)? = null,
    onQuantityChange: ((Double) -> Unit)? = null,
    isChecadorMode: Boolean = false,
    prioritizeDeliveryPrice: Boolean = false,
    onEditProduct: ((Products) -> Unit)? = null,
    onGoToCart: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E
            )
            .build()
        BarcodeScanning.getClient(options)
    }
    var isProcessing by remember { mutableStateOf(false) }
    var isFlashEnabled by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var lastScannedBarcode by remember { mutableStateOf<String?>(null) }
    val settingsRepository = koinInject<SettingsRepository>()
    val settingsPrioritizeDelivery by settingsRepository.prioritizeDeliveryPriceFlow.collectAsStateWithLifecycle(initialValue = false)
    val effectivePrioritizeDelivery = prioritizeDeliveryPrice || settingsPrioritizeDelivery

    LaunchedEffect(cameraProviderFuture) {
        cameraProviderFuture.addListener(
            {
                try {
                    cameraProvider = cameraProviderFuture.get()
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    LaunchedEffect(lastScannedProduct) {
        if (lastScannedProduct == null && statusMessage == null) {
            lastScannedBarcode = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraProvider?.unbindAll()
            } catch (_: Exception) {
            }
            barcodeScanner.close()
            executor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        val provider = cameraProvider
        if (provider != null) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(executor) { imageProxy ->
                                if (!isProcessing) {
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null) {
                                        val image = InputImage.fromMediaImage(
                                            mediaImage,
                                            imageProxy.imageInfo.rotationDegrees
                                        )

                                        isProcessing = true
                                        barcodeScanner.process(image)
                                            .addOnSuccessListener { barcodes ->
                                                for (barcode in barcodes) {
                                                    val rawValue =
                                                        barcode.rawValue?.trim() ?: ""
                                                    if (rawValue.isNotEmpty()) {
                                                        val trimmed = rawValue.trim()
                                                        if (trimmed != lastScannedBarcode) {
                                                            lastScannedBarcode = trimmed
                                                            try {
                                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                            } catch (_: Exception) {}
                                                            onScanResult(trimmed)
                                                        }
                                                        coroutineScope.launch {
                                                            delay(1200.milliseconds)
                                                            isProcessing = false
                                                        }
                                                        return@addOnSuccessListener
                                                    }
                                                }
                                                isProcessing = false
                                            }
                                            .addOnFailureListener {
                                                isProcessing = false
                                            }
                                            .addOnCompleteListener {
                                                imageProxy.close()
                                            }
                                    }
                                } else {
                                    imageProxy.close()
                                }
                            }
                        }

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        provider.unbindAll()
                        camera = provider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageAnalysis
                        )

                        previewView.setOnTouchListener { view, event ->
                            if (event.action == MotionEvent.ACTION_DOWN) {
                                val factory = SurfaceOrientedMeteringPointFactory(
                                    view.width.toFloat(),
                                    view.height.toFloat()
                                )
                                val point = factory.createPoint(event.x, event.y)
                                val action = FocusMeteringAction.Builder(point)
                                    .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                                    .build()

                                camera?.cameraControl?.startFocusAndMetering(action)
                                view.performClick()
                                true
                            } else {
                                false
                            }
                        }
                    } catch (_: Exception) {
                    }

                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        LaunchedEffect(isFlashEnabled) {
            camera?.cameraControl?.enableTorch(isFlashEnabled)
        }

        // Overlay UI
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Close Button (Top Left)
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    painterResource(Res.drawable.close),
                    tint = Color.Black,
                    contentDescription = stringResource(Res.string.close_scanner_desc)
                )
            }

            // Flash Button (Top Right)
            IconButton(
                onClick = { isFlashEnabled = !isFlashEnabled },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    painter = if (isFlashEnabled) painterResource(Res.drawable.flash_on) else painterResource(
                        Res.drawable.flash_off
                    ),
                    tint = Color.Black,
                    contentDescription = stringResource(Res.string.torch_desc)
                )
            }

            // Scanned product interactive card overlay at Bottom Center
            AnimatedVisibility(
                visible = lastScannedProduct != null || !statusMessage.isNullOrBlank(),
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 12.dp, end = 12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = ShapeDefaults.cardShape,
                    shadowElevation = 10.dp,
                    tonalElevation = 6.dp
                ) {
                    if (lastScannedProduct != null) {
                        Column(
                            modifier = Modifier.padding(if (isChecadorMode) 12.dp else 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onUndo != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    )
                                    {
                                        Icon(
                                            painter = painterResource(Res.drawable.check),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(Res.string.product_added_message),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = onUndo,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(
                                            horizontal = 10.dp,
                                            vertical = 4.dp
                                        ),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.delete),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            stringResource(Res.string.delete_button),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            val hasMultiplePieces = lastScannedProduct.piezas != 1.0 && lastScannedProduct.piezas > 0.0
                            val isDeliveryActive = effectivePrioritizeDelivery && lastScannedProduct.precio_delivery > 0.0
                            val effectiveUnitPrice = if (isDeliveryActive) lastScannedProduct.precio_delivery else lastScannedProduct.precio
                            val pricePerPiece = if (hasMultiplePieces) effectiveUnitPrice / lastScannedProduct.piezas else 0.0

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lastScannedProduct.nombre,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (onEditProduct != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FilledTonalIconButton(
                                        onClick = { onEditProduct(lastScannedProduct) },
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        shapes = IconButtonDefaults.shapes(),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.edit),
                                            contentDescription = stringResource(Res.string.edit_desc),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else if (!isChecadorMode) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "$${
                                                (effectiveUnitPrice * lastScannedQuantity).toString()
                                                    .formatPrice()
                                            }",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                    }
                                }
                            }

                            if (!isChecadorMode && hasMultiplePieces) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(Res.string.pieces_count_label, lastScannedProduct.piezas.toInt().toString()),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = stringResource(Res.string.price_per_piece_short_fmt, pricePerPiece.toString().formatPrice()),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }

                            if (isChecadorMode) {
                                val hasDeliveryPrice = lastScannedProduct.precio_delivery > 0.0
                                val isDeliveryHighlighted = effectivePrioritizeDelivery && hasDeliveryPrice
                                val pp: (Double) -> Double? = { if (hasMultiplePieces) it / lastScannedProduct.piezas else null }

                                val costEntry = ScannerPriceEntry(
                                    label = stringResource(Res.string.cost_label),
                                    total = lastScannedProduct.costo * lastScannedQuantity,
                                    perPiece = null
                                )
                                val wholesaleEntry = ScannerPriceEntry(
                                    label = stringResource(Res.string.wholesale),
                                    total = lastScannedProduct.precio_mayoreo * lastScannedQuantity,
                                    perPiece = pp(lastScannedProduct.precio_mayoreo)
                                )
                                val retailEntry = ScannerPriceEntry(
                                    label = stringResource(Res.string.header_retail_price),
                                    total = lastScannedProduct.precio * lastScannedQuantity,
                                    perPiece = pp(lastScannedProduct.precio)
                                )
                                val deliveryEntry = if (hasDeliveryPrice) {
                                    ScannerPriceEntry(
                                        label = stringResource(Res.string.header_delivery_price),
                                        total = lastScannedProduct.precio_delivery * lastScannedQuantity,
                                        perPiece = pp(lastScannedProduct.precio_delivery)
                                    )
                                } else null

                                val heroEntry = if (isDeliveryHighlighted) deliveryEntry!! else retailEntry
                                val secondaryEntries = buildList {
                                    add(costEntry)
                                    add(wholesaleEntry)
                                    if (isDeliveryHighlighted) add(retailEntry) else deliveryEntry?.let { add(it) }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (hasMultiplePieces) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                                        ) {
                                            ScannerHeroPriceTile(
                                                entry = heroEntry,
                                                modifier = Modifier.weight(2f).fillMaxHeight()
                                            )
                                            ScannerPiecesTile(
                                                pieces = lastScannedProduct.piezas,
                                                modifier = Modifier.weight(1f).fillMaxHeight()
                                            )
                                        }
                                    } else {
                                        ScannerHeroPriceTile(
                                            entry = heroEntry,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        secondaryEntries.chunked(3).forEach { rowEntries ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                                            ) {
                                                rowEntries.forEach { entry ->
                                                    ScannerSecondaryPriceTile(
                                                        entry = entry,
                                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                                    )
                                                }
                                                repeat(3 - rowEntries.size) { Spacer(Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }
                            }

                            if (onQuantityChange != null) {
                                val interactionSourceMinus = remember { MutableInteractionSource() }
                                val interactionSourcePlus = remember { MutableInteractionSource() }
                                val viewConfiguration = LocalViewConfiguration.current
                                val step = if (lastScannedProduct.por_peso == 1L) 0.1 else 1.0

                                LaunchedEffect(interactionSourceMinus, lastScannedProduct.id, step) {
                                    var isLongClick = false
                                    interactionSourceMinus.interactions.collectLatest { interaction ->
                                        when (interaction) {
                                            is PressInteraction.Press -> {
                                                isLongClick = false
                                                delay(viewConfiguration.longPressTimeoutMillis.milliseconds)
                                                isLongClick = true
                                                while (true) {
                                                    onQuantityChange(-step)
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    delay(80.milliseconds)
                                                }
                                            }
                                            is PressInteraction.Release -> {
                                                if (!isLongClick) {
                                                    onQuantityChange(-step)
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                        }
                                    }
                                }

                                LaunchedEffect(interactionSourcePlus, lastScannedProduct.id, step) {
                                    var isLongClick = false
                                    interactionSourcePlus.interactions.collectLatest { interaction ->
                                        when (interaction) {
                                            is PressInteraction.Press -> {
                                                isLongClick = false
                                                delay(viewConfiguration.longPressTimeoutMillis.milliseconds)
                                                isLongClick = true
                                                while (true) {
                                                    onQuantityChange(step)
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    delay(80.milliseconds)
                                                }
                                            }
                                            is PressInteraction.Release -> {
                                                if (!isLongClick) {
                                                    onQuantityChange(step)
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                        }
                                    }
                                }

                                val isWeight = lastScannedProduct.por_peso == 1L
                                val textFieldState = remember(lastScannedProduct.id) {
                                    TextFieldState(lastScannedQuantity.formatQuantity(isWeight))
                                }

                                LaunchedEffect(lastScannedQuantity, lastScannedProduct.id) {
                                    val formatted = lastScannedQuantity.formatQuantity(isWeight)
                                    if (textFieldState.text.toString() != formatted) {
                                        textFieldState.setTextAndPlaceCursorAtEnd(formatted)
                                    }
                                }

                                val inputTransformation = remember(isWeight) {
                                    InputTransformation {
                                        val current = asCharSequence()
                                        val isValid = if (isWeight) {
                                            current.all { it.isDigit() || it == '.' } && current.count { it == '.' } <= 1
                                        } else {
                                            current.all { it.isDigit() }
                                        }
                                        if (!isValid) {
                                            revertAllChanges()
                                        }
                                    }
                                }

                                val commitQuantity = {
                                    val parsed = textFieldState.text.toString().toDoubleOrNull()
                                    if (parsed != null && parsed > 0.0) {
                                        val delta = parsed - lastScannedQuantity
                                        if (kotlin.math.abs(delta) > 0.0001) {
                                            onQuantityChange(delta)
                                        }
                                    } else {
                                        textFieldState.setTextAndPlaceCursorAtEnd(lastScannedQuantity.formatQuantity(isWeight))
                                    }
                                }

                                ButtonGroup(
                                    overflowIndicator = { state ->
                                        ButtonGroupDefaults.OverflowIndicator(
                                            state,
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(),
                                            modifier = Modifier.size(32.dp, 48.dp)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    customItem(
                                        {
                                            FilledTonalIconButton(
                                                onClick = {},
                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                                ),
                                                shapes = IconButtonDefaults.shapes(),
                                                interactionSource = interactionSourceMinus,
                                                modifier = Modifier
                                                    .size(96.dp, 48.dp)
                                                    .animateWidth(interactionSourceMinus)
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.remove),
                                                    contentDescription = stringResource(Res.string.decrease_desc),
                                                    modifier = Modifier.size(24.dp),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        },
                                        { _ -> }
                                    )

                                    customItem(
                                        {
                                            BasicTextField(
                                                state = textFieldState,
                                                inputTransformation = inputTransformation,
                                                textStyle = MaterialTheme.typography.titleLarge.copy(
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    textAlign = TextAlign.Center
                                                ),
                                                lineLimits = TextFieldLineLimits.SingleLine,
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = if (isWeight) KeyboardType.Decimal else KeyboardType.Number,
                                                    imeAction = ImeAction.Done
                                                ),
                                                onKeyboardAction = { performDefaultAction ->
                                                    commitQuantity()
                                                    performDefaultAction()
                                                },
                                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .background(
                                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(.5f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .wrapContentSize(Alignment.Center)
                                                    .onFocusChanged { focusState ->
                                                        if (!focusState.isFocused) {
                                                            commitQuantity()
                                                        }
                                                    }
                                            )
                                        },
                                        {}
                                    )

                                    customItem(
                                        {
                                            FilledTonalIconButton(
                                                onClick = {},
                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                                ),
                                                shapes = IconButtonDefaults.shapes(),
                                                interactionSource = interactionSourcePlus,
                                                modifier = Modifier
                                                    .size(96.dp, 48.dp)
                                                    .animateWidth(interactionSourcePlus)
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.add),
                                                    contentDescription = stringResource(Res.string.increase_desc),
                                                    modifier = Modifier.size(24.dp),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        },
                                        { _ -> }
                                    )
                                }
                            }

                            if (onGoToCart != null && !isChecadorMode) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onGoToCart,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.shopping_cart),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(Res.string.go_to_cart_button),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                        }
                    } else statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun PermissionRationaleScreen(
    onRequestPermission: () -> Unit,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                painterResource(Res.drawable.photo_camera),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(84.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(Res.string.camera_permission_required_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.camera_permission_required_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = ShapeDefaults.topListItemShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    stringResource(Res.string.grant_permission_button),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = ShapeDefaults.bottomListItemShape
            ) {
                Text(stringResource(Res.string.cancel), fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class ScannerPriceEntry(
    val label: String,
    val total: Double,
    val perPiece: Double?
)

@Composable
private fun ScannerHeroPriceTile(
    entry: ScannerPriceEntry,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = ShapeDefaults.cardShape,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.perPiece != null) {
                    Text(
                        text = stringResource(Res.string.price_per_piece_short_fmt, entry.perPiece.toString().formatPrice()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$${entry.total.toString().formatPrice()}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ScannerPiecesTile(
    pieces: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = ShapeDefaults.cardShape,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(Res.string.header_pieces),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = pieces.formatQuantity(false),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ScannerSecondaryPriceTile(
    entry: ScannerPriceEntry,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$${entry.total.toString().formatPrice()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.perPiece != null) {
                Text(
                    text = stringResource(Res.string.price_per_piece_short_fmt, entry.perPiece.toString().formatPrice()),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 2
                )
            }
        }
    }
}

