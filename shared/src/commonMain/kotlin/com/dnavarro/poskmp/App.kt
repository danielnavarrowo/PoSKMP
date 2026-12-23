package com.dnavarro.poskmp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.data.SaleRepository
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.backup.BackupRepository
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.di.initKoin
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.model.Sale
import com.dnavarro.poskmp.domain.model.SaleItem
import com.dnavarro.poskmp.domain.usecase.CancelSaleUseCase
import com.dnavarro.poskmp.domain.usecase.OpenCashDrawerUseCase
import com.dnavarro.poskmp.domain.usecase.RecordCashMovementUseCase
import com.dnavarro.poskmp.domain.usecase.ReprintSaleReceiptUseCase
import com.dnavarro.poskmp.navigation.AppRoute
import com.dnavarro.poskmp.navigation.navSavedStateConfig
import com.dnavarro.poskmp.navigation.navigateToTopLevel
import com.dnavarro.poskmp.navigation.toRoute
import com.dnavarro.poskmp.navigation.toScreen
import com.dnavarro.poskmp.theme.AppTheme
import com.dnavarro.poskmp.theme.DarkModeConfig
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.isScheduledDarkTime
import com.dnavarro.poskmp.ui.AjustesScreen
import com.dnavarro.poskmp.ui.CalculatorDialog
import com.dnavarro.poskmp.ui.CancelSaleConfirmationDialog
import com.dnavarro.poskmp.ui.ChecadorDialog
import com.dnavarro.poskmp.ui.ChecadorScreen
import com.dnavarro.poskmp.ui.ClientesScreen
import com.dnavarro.poskmp.ui.ProductosScreen
import com.dnavarro.poskmp.ui.SaleDetailDialog
import com.dnavarro.poskmp.ui.Screen
import com.dnavarro.poskmp.ui.VentaScreen
import com.dnavarro.poskmp.ui.VentasScreen
import com.dnavarro.poskmp.ui.ajustes.AjustesViewModel
import com.dnavarro.poskmp.ui.clientes.ClientesViewModel
import com.dnavarro.poskmp.ui.components.AppAlertDialog
import com.dnavarro.poskmp.ui.components.AppTooltipBox
import com.dnavarro.poskmp.ui.components.DesktopTitleBar
import com.dnavarro.poskmp.ui.components.LocalAppDensity
import com.dnavarro.poskmp.ui.isCameraScannerAvailable
import com.dnavarro.poskmp.ui.productos.ProductosViewModel
import com.dnavarro.poskmp.ui.turnos.CashMovementDialogs
import com.dnavarro.poskmp.ui.venta.VentaViewModel
import com.dnavarro.poskmp.ui.ventas.VentasViewModel
import com.dnavarro.poskmp.util.AdaptiveBreakpoints
import com.dnavarro.poskmp.util.SoundManager
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.formatEpochMillisToDateTime
import com.dnavarro.poskmp.util.formatTimeOnly
import com.dnavarro.poskmp.util.isAndroid
import com.dnavarro.poskmp.util.isCompactWidth
import com.dnavarro.poskmp.util.rememberPlatformSystemDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.analytics
import poskmp.shared.generated.resources.barcode_scanner
import poskmp.shared.generated.resources.btn_cash_inflow
import poskmp.shared.generated.resources.btn_cash_inflow_desktop
import poskmp.shared.generated.resources.btn_cash_outflow
import poskmp.shared.generated.resources.btn_cash_outflow_desktop
import poskmp.shared.generated.resources.calculate
import poskmp.shared.generated.resources.calculator_button
import poskmp.shared.generated.resources.calculator_button_desktop
import poskmp.shared.generated.resources.cash_in
import poskmp.shared.generated.resources.check
import poskmp.shared.generated.resources.exit_backup_sync_dialog_title
import poskmp.shared.generated.resources.exit_backup_sync_error
import poskmp.shared.generated.resources.exit_backup_sync_step_backup
import poskmp.shared.generated.resources.exit_backup_sync_step_sync
import poskmp.shared.generated.resources.exit_backup_sync_success
import poskmp.shared.generated.resources.exit_backup_sync_title_backing_up
import poskmp.shared.generated.resources.exit_backup_sync_title_failure
import poskmp.shared.generated.resources.exit_backup_sync_title_success
import poskmp.shared.generated.resources.exit_backup_sync_title_syncing
import poskmp.shared.generated.resources.nav_clientes
import poskmp.shared.generated.resources.nav_clientes_desktop
import poskmp.shared.generated.resources.open_cash_drawer_button
import poskmp.shared.generated.resources.open_cash_drawer_button_desktop
import poskmp.shared.generated.resources.person
import poskmp.shared.generated.resources.point_of_sale
import poskmp.shared.generated.resources.print
import poskmp.shared.generated.resources.products
import poskmp.shared.generated.resources.reprint_receipt_button
import poskmp.shared.generated.resources.settings
import poskmp.shared.generated.resources.supabase_last_sync_format
import poskmp.shared.generated.resources.supabase_last_sync_never
import poskmp.shared.generated.resources.supabase_status_syncing_desc
import poskmp.shared.generated.resources.sync
import poskmp.shared.generated.resources.sync_now_button
import poskmp.shared.generated.resources.tab_ajustes
import poskmp.shared.generated.resources.tab_checador
import poskmp.shared.generated.resources.tab_checador_desktop
import poskmp.shared.generated.resources.tab_productos
import poskmp.shared.generated.resources.tab_productos_desktop
import poskmp.shared.generated.resources.tab_venta
import poskmp.shared.generated.resources.tab_venta_desktop
import poskmp.shared.generated.resources.tab_ventas_historial
import poskmp.shared.generated.resources.tab_ventas_historial_desktop
import poskmp.shared.generated.resources.warning
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal fun navigationSuiteTypeForWidth(width: Dp): NavigationSuiteType = when {
    width >= AdaptiveBreakpoints.NavRailExpandedMinWidth -> NavigationSuiteType.WideNavigationRailExpanded
    width >= AdaptiveBreakpoints.NavRailMinWidth -> NavigationSuiteType.WideNavigationRailCollapsed
    else -> NavigationSuiteType.None
}

private data class ToolbarItem(
    val label: String,
    val icon: DrawableResource,
    val isSelected: Boolean,
    val onCheckedChange: (Boolean) -> Unit
)

enum class ExitProgressStep {
    IDLE,
    BACKING_UP,
    SYNCING_CLOUD,
    SUCCESS,
    FAILURE
}

@Composable
fun App(
    modifier: Modifier = Modifier,
    isExiting: Boolean = false,
    isExternalExit: Boolean = false,
    onCancelExit: () -> Unit = {},
    onExitCompleted: () -> Unit = {},
    onMinimize: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    onDarkThemeChanged: ((Boolean) -> Unit)? = null,
    titleBarDragArea: (@Composable (content: @Composable () -> Unit) -> Unit)? = null
) {
    initKoin()

    val repository = koinInject<ProductRepository>()
    val syncRepository = koinInject<SyncRepository>()
    val backupRepository = koinInject<BackupRepository>()
    val settingsRepository = koinInject<SettingsRepository>()
    val shiftRepository = koinInject<com.dnavarro.poskmp.data.ShiftRepository>()
    val openCashDrawerUseCase = koinInject<OpenCashDrawerUseCase>()
    val reprintSaleReceiptUseCase = koinInject<ReprintSaleReceiptUseCase>()
    val recordCashMovementUseCase = koinInject<RecordCashMovementUseCase>()
    val ajustesViewModel = koinViewModel<AjustesViewModel>()
    val ventaViewModel = koinViewModel<VentaViewModel>()

    val activeShift by shiftRepository.activeShiftFlow.collectAsStateWithLifecycle(initialValue = null)
    var showAppInflowDialog by remember { mutableStateOf(false) }
    var showAppOutflowDialog by remember { mutableStateOf(false) }
    var isRecordingAppCashMovement by remember { mutableStateOf(false) }
    var appCashMovementError by remember { mutableStateOf<String?>(null) }
    val appShiftMovements by remember(activeShift?.id) {
        if (activeShift != null) {
            shiftRepository.getMovementsForShiftFlow(activeShift!!.id)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showExitOpenShiftDialog by remember { mutableStateOf(false) }
    var showExitCloseShiftDialog by remember { mutableStateOf(false) }
    var exitShiftSummary by remember { mutableStateOf<com.dnavarro.poskmp.domain.model.ShiftSummary?>(null) }
    var isClosingExitShift by remember { mutableStateOf(false) }
    var exitShiftError by remember { mutableStateOf<String?>(null) }
    var isWaitingToExitLeavingOpen by remember { mutableStateOf(false) }
    var isBackupSyncDone by remember { mutableStateOf(false) }

    val autoBackupEnabled by settingsRepository.autoBackupEnabledFlow.collectAsStateWithLifecycle(initialValue = true)
    var exitStep by remember { mutableStateOf(ExitProgressStep.IDLE) }
    var exitErrorMessage by remember { mutableStateOf<String?>(null) }

    var isOpeningDrawer by remember { mutableStateOf(false) }
    var isReprintingLastSale by remember { mutableStateOf(false) }
    val syncState by syncRepository.syncState.collectAsStateWithLifecycle()
    val isSyncing = syncState == SyncStateEnum.SYNCING
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        launch(Dispatchers.IO) {
            SoundManager.warmup()
        }
        withContext(Dispatchers.IO) {
            syncRepository.syncAll()
        }
    }

    val latestIsExternalExit by rememberUpdatedState(isExternalExit)

    LaunchedEffect(isExiting) {
        if (isExiting) {
            if (!autoBackupEnabled || isAndroid()) {
                if (activeShift == null || latestIsExternalExit) {
                    onExitCompleted()
                } else {
                    showExitOpenShiftDialog = true
                }
                return@LaunchedEffect
            }

            if (activeShift != null && !latestIsExternalExit) {
                showExitOpenShiftDialog = true
            }

            isBackupSyncDone = false
            var hadError = false
            var errorDetails: String? = null

            // Paso 1: Copia de seguridad local
            exitStep = ExitProgressStep.BACKING_UP
            val backupResult = withContext(Dispatchers.IO) {
                try {
                    backupRepository.performBackup()
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            if (backupResult.isFailure) {
                hadError = true
                errorDetails = backupResult.exceptionOrNull()?.message ?: "Error al crear respaldo"
            }

            // Paso 2: Sincronización con la nube
            exitStep = ExitProgressStep.SYNCING_CLOUD
            val syncResult = withContext(Dispatchers.IO) {
                try {
                    syncRepository.syncAll(isManual = true, force = true)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            if (syncResult.isFailure && !hadError) {
                hadError = true
                errorDetails = syncResult.exceptionOrNull()?.message ?: "Error al sincronizar con la nube"
            }

            // Paso 3: Resultado final
            if (hadError) {
                exitStep = ExitProgressStep.FAILURE
                exitErrorMessage = errorDetails
            } else {
                exitStep = ExitProgressStep.SUCCESS
            }
            isBackupSyncDone = true

            // Si NO había turno abierto (o fue un cierre externo como Alt+F4 / apagado del SO), mostrar resultado y cerrar
            if (activeShift == null || latestIsExternalExit) {
                delay(if (latestIsExternalExit) 600.milliseconds else 2.seconds)
                onExitCompleted()
            }
        } else {
            showExitOpenShiftDialog = false
            showExitCloseShiftDialog = false
            isWaitingToExitLeavingOpen = false
            isBackupSyncDone = false
            exitStep = ExitProgressStep.IDLE
            exitErrorMessage = null
        }
    }

    LaunchedEffect(isWaitingToExitLeavingOpen, isBackupSyncDone, isExternalExit, isExiting) {
        if (isExiting && isExternalExit) {
            showExitOpenShiftDialog = false
            showExitCloseShiftDialog = false
        }
        if (isWaitingToExitLeavingOpen || (isExiting && isExternalExit)) {
            if (!autoBackupEnabled || isAndroid() || isBackupSyncDone) {
                onExitCompleted()
            }
        }
    }

    val appRootState by ajustesViewModel.appRootState.collectAsStateWithLifecycle()
    val isCheckerOnly = appRootState.deviceRole == DeviceRole.CHECKER_ONLY
    val defaultScreen = if (isCheckerOnly) Screen.CHECADOR else appRootState.defaultScreen
    val defaultRoute = remember(defaultScreen) { defaultScreen.toRoute() }

    // 2. Navigation State with Navigation 3
    val backStack = rememberNavBackStack(navSavedStateConfig, defaultRoute)
    var hasUserNavigated by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(defaultRoute) {
        if (!hasUserNavigated && backStack.isNotEmpty() && backStack.size == 1) {
            backStack[0] = defaultRoute
        }
    }

    val currentRoute = (backStack.lastOrNull() as? AppRoute) ?: defaultRoute
    val currentScreen = currentRoute.toScreen()
    var showPriceCheckerDialog by rememberSaveable { mutableStateOf(false) }
    var showCalculatorDialog by rememberSaveable { mutableStateOf(false) }

    fun navigateTo(route: AppRoute) {
        hasUserNavigated = true
        backStack.navigateToTopLevel(route, defaultRoute)
    }

    val focusRequester = remember { FocusRequester() }
    var ventaRefocusTrigger by remember { mutableIntStateOf(0) }
    var productosRefocusTrigger by remember { mutableIntStateOf(0) }
    var clientesRefocusTrigger by remember { mutableIntStateOf(0) }
    var checadorRefocusTrigger by remember { mutableIntStateOf(0) }
    var productosSearchFocusTrigger by remember { mutableIntStateOf(0) }
    var ventasScrollToTopTrigger by remember { mutableIntStateOf(0) }
    var ajustesScrollToTopTrigger by remember { mutableIntStateOf(0) }

    fun reclaimCurrentScreenFocus() {
        if (!isAndroid()) {
            val activeScreen = ((backStack.lastOrNull() as? AppRoute) ?: defaultRoute).toScreen()
            when (activeScreen) {
                Screen.VENTA -> ventaRefocusTrigger++
                Screen.PRODUCTOS -> productosRefocusTrigger++
                Screen.CLIENTES -> clientesRefocusTrigger++
                Screen.CHECADOR -> checadorRefocusTrigger++
                else -> {
                    coroutineScope.launch {
                        delay(50.milliseconds)
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {}
                    }
                }
            }
        }
    }

    val triggerOpenCashDrawer: () -> Unit = {
        if (!isOpeningDrawer) {
            isOpeningDrawer = true
            coroutineScope.launch {
                try {
                    openCashDrawerUseCase()
                } finally {
                    delay(600.milliseconds)
                    isOpeningDrawer = false
                }
            }
        }
        reclaimCurrentScreenFocus()
    }

    val isDesktop = !isAndroid()
    val tabVentaLabel =
        stringResource(if (isDesktop) Res.string.tab_venta_desktop else Res.string.tab_venta)
    val tabProductosLabel =
        stringResource(if (isDesktop) Res.string.tab_productos_desktop else Res.string.tab_productos)
    val tabClientesLabel =
        stringResource(if (isDesktop) Res.string.nav_clientes_desktop else Res.string.nav_clientes)
    val tabVentasLabel =
        stringResource(if (isDesktop) Res.string.tab_ventas_historial_desktop else Res.string.tab_ventas_historial)
    val tabChecadorLabel =
        stringResource(if (isDesktop) Res.string.tab_checador_desktop else Res.string.tab_checador)
    val tabAjustesLabel = stringResource(Res.string.tab_ajustes)

    val isChecadorDialog = !(isCheckerOnly && !isAndroid()) && appRootState.isChecadorDialog
    val isChecadorFullScreen = currentScreen == Screen.CHECADOR && !isChecadorDialog
    val desktopTitleBarAtBottom = appRootState.desktopTitleBarAtBottom
    val useDynamicColor = appRootState.useDynamicColor
    val seedColor = appRootState.seedColor
    val isAmoled = appRootState.isAmoled
    val darkModeConfig = appRootState.darkModeConfig
    val paletteStyle = appRootState.paletteStyle
    val colorContrast = appRootState.colorContrast

    val appScale = appRootState.appScale

    val saleRepository = koinInject<SaleRepository>()
    val cancelSaleUseCase = koinInject<CancelSaleUseCase>()
    val lastSale by saleRepository.getLastSale().collectAsStateWithLifecycle(initialValue = null)
    var selectedLastSaleForDetail by remember { mutableStateOf<Pair<Sale, List<SaleItem>>?>(null) }
    var lastSaleToCancel by remember { mutableStateOf<Sale?>(null) }
    var isCancellingLastSale by remember { mutableStateOf(false) }

    val systemInDark = rememberPlatformSystemDarkTheme()
    val currentMinutesOfDay by androidx.compose.runtime.produceState(
        initialValue = java.time.LocalTime.now().let { it.hour * 60 + it.minute },
        key1 = darkModeConfig
    ) {
        if (darkModeConfig == DarkModeConfig.SCHEDULED) {
            while (true) {
                val now = java.time.LocalTime.now()
                val mins = now.hour * 60 + now.minute
                if (value != mins) {
                    value = mins
                }
                delay(15.seconds)
            }
        }
    }

    val darkTheme = when (darkModeConfig) {
        DarkModeConfig.SYSTEM -> systemInDark
        DarkModeConfig.LIGHT -> false
        DarkModeConfig.DARK -> true
        DarkModeConfig.SCHEDULED -> isScheduledDarkTime(
            currentMinutesOfDay = currentMinutesOfDay,
            lightStartMinutes = appRootState.lightModeStartMinutes,
            darkStartMinutes = appRootState.darkModeStartMinutes
        )
    }

    val currentOnDarkThemeChanged by rememberUpdatedState(onDarkThemeChanged)
    LaunchedEffect(darkTheme) {
        currentOnDarkThemeChanged?.invoke(darkTheme)
    }

    val currentDensity = LocalDensity.current
    val customDensity = remember(currentDensity, appScale) {
        Density(
            density = currentDensity.density * appScale,
            fontScale = currentDensity.fontScale * appScale
        )
    }

    val eventDispatcherOwner = LocalNavigationEventDispatcherOwner.current
        ?: rememberNavigationEventDispatcherOwner(parent = null)

    CompositionLocalProvider(
        LocalDensity provides customDensity,
        LocalAppDensity provides customDensity,
        LocalNavigationEventDispatcherOwner provides eventDispatcherOwner
    ) {
        AppTheme(
            seedColor = seedColor,
            useDynamicColor = useDynamicColor,
            isAmoled = isAmoled,
            paletteStyle = paletteStyle,
            contrast = colorContrast,
            darkTheme = darkTheme
        ) {
            val showDesktopTitleBar = !isAndroid() && !isChecadorFullScreen
            val onTitleBarLastSaleClick: () -> Unit = {
                lastSale?.let { sale ->
                    coroutineScope.launch {
                        val items = saleRepository.getItemsBySaleId(sale.id)
                        selectedLastSaleForDetail = Pair(sale, items)
                    }
                }
            }
            val renderDesktopTitleBar: @Composable (Boolean) -> Unit = { isBottom ->
                val bar: @Composable () -> Unit = {
                    DesktopTitleBar(
                        lastSale = lastSale,
                        onLastSaleClick = onTitleBarLastSaleClick,
                        onMinimize = { onMinimize?.invoke() },
                        onClose = { onClose?.invoke() },
                        isBottom = isBottom
                    )
                }
                if (titleBarDragArea != null) {
                    titleBarDragArea(bar)
                } else {
                    bar()
                }
            }
            Column(
                modifier = modifier.fillMaxSize()
            ) {
                if (showDesktopTitleBar && !desktopTitleBarAtBottom) {
                    renderDesktopTitleBar(false)
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(
                            if (!isAndroid()) {
                                Modifier
                                    .focusRequester(focusRequester)
                                    .focusable()
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type != KeyEventType.KeyDown ||
                                            keyEvent.isAltPressed ||
                                            keyEvent.isCtrlPressed ||
                                            keyEvent.isMetaPressed
                                        ) {
                                            return@onPreviewKeyEvent false
                                        }
                                        when (keyEvent.key) {
                                            Key.F1 -> {
                                                if (!isCheckerOnly) {
                                                    navigateTo(AppRoute.Venta)
                                                    ventaRefocusTrigger++
                                                }
                                                true
                                            }

                                            Key.F2 -> {
                                                if (isChecadorDialog) {
                                                    showPriceCheckerDialog = true
                                                } else {
                                                    navigateTo(AppRoute.Checador)
                                                    checadorRefocusTrigger++
                                                }
                                                true
                                            }

                                            Key.F3 -> {
                                                if (!isCheckerOnly) {
                                                    navigateTo(AppRoute.Productos)
                                                    productosRefocusTrigger++
                                                }
                                                true
                                            }

                                            Key.F4 -> {
                                                if (!isCheckerOnly) {
                                                    navigateTo(AppRoute.Ventas)
                                                }
                                                true
                                            }

                                            Key.F5 -> {
                                                if (!isCheckerOnly) {
                                                    navigateTo(AppRoute.Clientes)
                                                    clientesRefocusTrigger++
                                                }
                                                true
                                            }

                                            Key.F6 -> {
                                                showCalculatorDialog = !showCalculatorDialog
                                                if (!showCalculatorDialog) {
                                                    reclaimCurrentScreenFocus()
                                                }
                                                true
                                            }

                                            Key.F9 -> {
                                                if (!isCheckerOnly) {
                                                    triggerOpenCashDrawer()
                                                }
                                                true
                                            }

                                            Key.F7 -> {
                                                if (!isCheckerOnly && activeShift != null) {
                                                    appCashMovementError = null
                                                    showAppInflowDialog = true
                                                    showAppOutflowDialog = false
                                                }
                                                true
                                            }

                                            Key.F8 -> {
                                                if (!isCheckerOnly && activeShift != null) {
                                                    appCashMovementError = null
                                                    showAppInflowDialog = false
                                                    showAppOutflowDialog = true
                                                }
                                                true
                                            }

                                            else -> false
                                        }
                                    }
                            } else Modifier
                        )
                ) {
                    val appMaxWidth = maxWidth
                    val isToolbarNavigation = navigationSuiteTypeForWidth(appMaxWidth) == NavigationSuiteType.None

                    val toolbarItems = remember(
                        isCheckerOnly,
                        currentScreen,
                        isToolbarNavigation,
                        isDesktop,
                        isChecadorDialog,
                        tabVentaLabel,
                        tabProductosLabel,
                        tabClientesLabel,
                        tabVentasLabel,
                        tabChecadorLabel,
                        tabAjustesLabel
                    ) {
                        if (isCheckerOnly) {
                            listOf(
                                ToolbarItem(
                                    label = tabChecadorLabel,
                                    icon = Res.drawable.barcode_scanner,
                                    isSelected = if (isChecadorDialog) showPriceCheckerDialog else currentScreen == Screen.CHECADOR,
                                    onCheckedChange = {
                                        if (isChecadorDialog) {
                                            showPriceCheckerDialog = true
                                            if (currentScreen != Screen.CHECADOR) {
                                                navigateTo(AppRoute.Checador)
                                            }
                                        } else if (it) {
                                            navigateTo(AppRoute.Checador)
                                        }
                                        reclaimCurrentScreenFocus()
                                    }
                                ),
                                ToolbarItem(
                                    label = tabAjustesLabel,
                                    icon = Res.drawable.settings,
                                    isSelected = currentScreen == Screen.AJUSTES,
                                    onCheckedChange = {
                                        if (it) {
                                            navigateTo(AppRoute.Ajustes())
                                            reclaimCurrentScreenFocus()
                                        }
                                    }
                                )
                            )
                        } else {
                            listOf(
                                ToolbarItem(
                                    label = tabVentaLabel,
                                    icon = Res.drawable.point_of_sale,
                                    isSelected = currentScreen == Screen.VENTA,
                                    onCheckedChange = {
                                        if (it) {
                                            navigateTo(AppRoute.Venta)
                                            reclaimCurrentScreenFocus()
                                        }
                                    }
                                ),
                                ToolbarItem(
                                    label = tabChecadorLabel,
                                    icon = Res.drawable.barcode_scanner,
                                    isSelected = if (isChecadorDialog) showPriceCheckerDialog else currentScreen == Screen.CHECADOR,
                                    onCheckedChange = {
                                        if (isChecadorDialog) {
                                            showPriceCheckerDialog = true
                                        } else if (it) {
                                            navigateTo(AppRoute.Checador)
                                        }
                                        reclaimCurrentScreenFocus()
                                    }
                                ),
                                ToolbarItem(
                                    label = tabProductosLabel,
                                    icon = Res.drawable.products,
                                    isSelected = currentScreen == Screen.PRODUCTOS,
                                    onCheckedChange = {
                                        if (it) {
                                            navigateTo(AppRoute.Productos)
                                            reclaimCurrentScreenFocus()
                                        }
                                    }
                                ),
                                ToolbarItem(
                                    label = tabVentasLabel,
                                    icon = Res.drawable.analytics,
                                    isSelected = currentScreen == Screen.VENTAS,
                                    onCheckedChange = {
                                        if (currentScreen != Screen.VENTAS) {
                                            navigateTo(AppRoute.Ventas)
                                        }
                                        ventasScrollToTopTrigger++
                                        reclaimCurrentScreenFocus()
                                    }
                                ),
                                ToolbarItem(
                                    label = tabClientesLabel,
                                    icon = Res.drawable.person,
                                    isSelected = currentScreen == Screen.CLIENTES,
                                    onCheckedChange = {
                                        if (it) {
                                            navigateTo(AppRoute.Clientes)
                                            reclaimCurrentScreenFocus()
                                        }
                                    }
                                ),
                                ToolbarItem(
                                    label = tabAjustesLabel,
                                    icon = Res.drawable.settings,
                                    isSelected = if (isToolbarNavigation) {
                                        currentScreen == Screen.AJUSTES || currentScreen == Screen.CLIENTES || (!isChecadorDialog && currentScreen == Screen.CHECADOR)
                                    } else {
                                        currentScreen == Screen.AJUSTES
                                    },
                                    onCheckedChange = {
                                        if (currentScreen != Screen.AJUSTES) {
                                            navigateTo(AppRoute.Ajustes())
                                        }
                                        ajustesScrollToTopTrigger++
                                        reclaimCurrentScreenFocus()
                                    }
                                )
                            )
                        }
                    }

                    val compactToolbarItems = remember(
                        toolbarItems,
                        isCheckerOnly,
                        tabVentaLabel,
                        tabProductosLabel,
                        tabVentasLabel,
                        tabAjustesLabel
                    ) {
                        if (isCheckerOnly) {
                            toolbarItems
                        } else {
                            val desiredOrder = listOf(tabVentaLabel, tabProductosLabel, tabVentasLabel, tabAjustesLabel)
                            desiredOrder.mapNotNull { label -> toolbarItems.firstOrNull { it.label == label } }
                        }
                    }

                    val showNavLayout = !isChecadorFullScreen
                    val navigationLayoutType = if (showNavLayout) navigationSuiteTypeForWidth(appMaxWidth) else NavigationSuiteType.None

                    LaunchedEffect(currentScreen, isChecadorDialog) {
                        if (currentScreen == Screen.CHECADOR && isChecadorDialog) {
                            showPriceCheckerDialog = true
                        }
                        reclaimCurrentScreenFocus()
                    }

                    NavigationSuiteScaffoldLayout(
                        layoutType = navigationLayoutType,
                        navigationSuite = {
                            if (navigationLayoutType != NavigationSuiteType.None) {
                                val isExpanded = navigationLayoutType == NavigationSuiteType.WideNavigationRailExpanded
                                Surface(
                                    modifier = Modifier
                                        .width(if (isExpanded) 180.dp else 80.dp)
                                        .fillMaxHeight(),
                                    color = NavigationSuiteDefaults.colors().navigationRailContainerColor,
                                    contentColor = NavigationSuiteDefaults.colors().navigationRailContentColor
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(vertical = 12.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            toolbarItems.fastForEach { navItem ->
                                                if (isExpanded) {
                                                    NavigationDrawerItem(
                                                        selected = navItem.isSelected,
                                                        onClick = {
                                                            navItem.onCheckedChange(true)
                                                            reclaimCurrentScreenFocus()
                                                        },
                                                        icon = {
                                                            Icon(
                                                                painter = painterResource(navItem.icon),
                                                                contentDescription = navItem.label
                                                            )
                                                        },
                                                        label = { Text(navItem.label) },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                } else {
                                                    NavigationRailItem(
                                                        selected = navItem.isSelected,
                                                        onClick = {
                                                            navItem.onCheckedChange(true)
                                                            reclaimCurrentScreenFocus()
                                                        },
                                                        icon = {
                                                            Icon(
                                                                painter = painterResource(navItem.icon),
                                                                contentDescription = navItem.label
                                                            )
                                                        },
                                                        label = { Text(navItem.label) }
                                                    )
                                                }
                                            }
                                        }

                                        CompositionLocalProvider(
                                            LocalMinimumInteractiveComponentSize provides Dp.Unspecified
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                val lastSyncTimestamp by settingsRepository.lastSyncTimestampFlow.collectAsStateWithLifecycle(initialValue = 0L)
                                                if(isExpanded) {
                                                    val lastSyncFormatted = if (lastSyncTimestamp > 0L) {
                                                        formatEpochMillisToDateTime(lastSyncTimestamp)
                                                    } else {
                                                        null
                                                    }
                                                    Text(
                                                        text = if (lastSyncFormatted != null) {
                                                            stringResource(Res.string.supabase_last_sync_format, lastSyncFormatted)
                                                        } else {
                                                            stringResource(Res.string.supabase_last_sync_never)
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2
                                                    )
                                                } else {
                                                    val shortSyncText = if (lastSyncTimestamp > 0L) {
                                                        formatTimeOnly(lastSyncTimestamp)
                                                    } else {
                                                        "--:--"
                                                    }
                                                    Text(
                                                        text = shortSyncText,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1
                                                    )
                                                }






                                                if (isExpanded) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            if (!isSyncing) {
                                                                coroutineScope.launch(Dispatchers.IO) {
                                                                    syncRepository.syncAll(isManual = true)
                                                                }
                                                            }
                                                            reclaimCurrentScreenFocus()
                                                        },
                                                        enabled = !isSyncing,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 48.dp),
                                                        contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                                                        shape = ShapeDefaults.topListItemShape
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.size(24.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            SyncIcon(
                                                                isSyncing = isSyncing,
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = if (isSyncing) stringResource(Res.string.supabase_status_syncing_desc) else stringResource(Res.string.sync_now_button),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }

                                                } else {
                                                    FilledTonalIconButton(
                                                        onClick = {
                                                            if (!isSyncing) {
                                                                coroutineScope.launch(Dispatchers.IO) {
                                                                    syncRepository.syncAll(isManual = true)
                                                                }
                                                            }
                                                            reclaimCurrentScreenFocus()
                                                        },
                                                        enabled = !isSyncing,
                                                        shape = MaterialTheme.shapes.medium
                                                    ) {
                                                        SyncIcon(
                                                            isSyncing = isSyncing,
                                                            modifier = Modifier.size(26.dp)
                                                        )
                                                    }
                                                }
                                                if (isExpanded) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            showCalculatorDialog = true
                                                            reclaimCurrentScreenFocus()
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 48.dp),
                                                        contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                                                        shape = if (isCheckerOnly) ShapeDefaults.bottomListItemShape else ShapeDefaults.middleListItemShape
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.size(24.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(Res.drawable.calculate),
                                                                contentDescription = stringResource(if (isDesktop) Res.string.calculator_button_desktop else Res.string.calculator_button),
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = stringResource(if (isDesktop) Res.string.calculator_button_desktop else Res.string.calculator_button),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                } else {
                                                    AppTooltipBox(
                                                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                                            TooltipAnchorPosition.Above,
                                                            4.dp
                                                        ),
                                                        tooltip = {
                                                            PlainTooltip {
                                                                Text(stringResource(if (isDesktop) Res.string.calculator_button_desktop else Res.string.calculator_button))
                                                            }
                                                        },
                                                        state = rememberTooltipState()
                                                    ) {
                                                        FilledTonalIconButton(
                                                            onClick = {
                                                                showCalculatorDialog = true
                                                                reclaimCurrentScreenFocus()
                                                            },
                                                            shape = MaterialTheme.shapes.medium
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(Res.drawable.calculate),
                                                                contentDescription = stringResource(if (isDesktop) Res.string.calculator_button_desktop else Res.string.calculator_button),
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }


                                                if (!isCheckerOnly) {
                                                    // Botón para entrada de efectivo
                                                    if (isExpanded) {
                                                        FilledTonalButton(
                                                            onClick = {
                                                                if (activeShift != null) {
                                                                    appCashMovementError = null
                                                                    showAppInflowDialog = true
                                                                    showAppOutflowDialog = false
                                                                }
                                                                reclaimCurrentScreenFocus()
                                                            },
                                                            enabled = activeShift != null,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp),
                                                            contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                                                            shape = ShapeDefaults.middleListItemShape
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.size(24.dp),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(Res.drawable.cash_in),
                                                                    contentDescription = stringResource(if (isDesktop) Res.string.btn_cash_inflow_desktop else Res.string.btn_cash_inflow),
                                                                    modifier = Modifier.size(24.dp)
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = stringResource(if (isDesktop) Res.string.btn_cash_inflow_desktop else Res.string.btn_cash_inflow),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    } else {
                                                        AppTooltipBox(
                                                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                                                TooltipAnchorPosition.Above,
                                                                4.dp
                                                            ),
                                                            tooltip = {
                                                                PlainTooltip {
                                                                    Text(stringResource(if (isDesktop) Res.string.btn_cash_inflow_desktop else Res.string.btn_cash_inflow))
                                                                }
                                                            },
                                                            state = rememberTooltipState()
                                                        ) {
                                                            FilledTonalIconButton(
                                                                onClick = {
                                                                    if (activeShift != null) {
                                                                        appCashMovementError = null
                                                                        showAppInflowDialog = true
                                                                        showAppOutflowDialog = false
                                                                    }
                                                                    reclaimCurrentScreenFocus()
                                                                },
                                                                enabled = activeShift != null,
                                                                shape = MaterialTheme.shapes.medium
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(Res.drawable.cash_in),
                                                                    contentDescription = stringResource(if (isDesktop) Res.string.btn_cash_inflow_desktop else Res.string.btn_cash_inflow),
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                        }
                                                    }


                                                    // Botón para salida de efectivo
                                                    if (isExpanded) {
                                                        FilledTonalButton(
                                                            onClick = {
                                                                if (activeShift != null) {
                                                                    appCashMovementError = null
                                                                    showAppInflowDialog = false
                                                                    showAppOutflowDialog = true
                                                                }
                                                                reclaimCurrentScreenFocus()
                                                            },
                                                            enabled = activeShift != null,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp),
                                                            contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                                                            shape = ShapeDefaults.middleListItemShape
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.size(24.dp),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(Res.drawable.cash_in),
                                                                    contentDescription = stringResource(if (isDesktop) Res.string.btn_cash_outflow_desktop else Res.string.btn_cash_outflow),
                                                                    modifier = Modifier.size(24.dp).rotate(180f)
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = stringResource(if (isDesktop) Res.string.btn_cash_outflow_desktop else Res.string.btn_cash_outflow),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    } else {
                                                        AppTooltipBox(
                                                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                                                TooltipAnchorPosition.Above,
                                                                4.dp
                                                            ),
                                                            tooltip = {
                                                                PlainTooltip {
                                                                    Text(stringResource(if (isDesktop) Res.string.btn_cash_outflow_desktop else Res.string.btn_cash_outflow))
                                                                }
                                                            },
                                                            state = rememberTooltipState()
                                                        ) {
                                                            FilledTonalIconButton(
                                                                onClick = {
                                                                    if (activeShift != null) {
                                                                        appCashMovementError = null
                                                                        showAppInflowDialog = false
                                                                        showAppOutflowDialog = true
                                                                    }
                                                                    reclaimCurrentScreenFocus()
                                                                },
                                                                enabled = activeShift != null,
                                                                shape = MaterialTheme.shapes.medium
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(Res.drawable.cash_in),
                                                                    contentDescription = stringResource(if (isDesktop) Res.string.btn_cash_outflow_desktop else Res.string.btn_cash_outflow),
                                                                    modifier = Modifier.size(20.dp).rotate(180f)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    // Botón para abrir cajón de dinero
                                                    if (isExpanded) {
                                                        FilledTonalButton(
                                                            onClick = {
                                                                triggerOpenCashDrawer()
                                                            },
                                                            enabled = !isOpeningDrawer,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp),
                                                            contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                                                            shape = if (lastSale != null) ShapeDefaults.middleListItemShape else ShapeDefaults.bottomListItemShape
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.size(24.dp),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(Res.drawable.point_of_sale),
                                                                    contentDescription = stringResource(if (isDesktop) Res.string.open_cash_drawer_button_desktop else Res.string.open_cash_drawer_button),
                                                                    modifier = Modifier.size(24.dp)
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = stringResource(if (isDesktop) Res.string.open_cash_drawer_button_desktop else Res.string.open_cash_drawer_button),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    } else {
                                                        AppTooltipBox(
                                                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                                                TooltipAnchorPosition.Above,
                                                                4.dp
                                                            ),
                                                            tooltip = {
                                                                PlainTooltip {
                                                                    Text(stringResource(if (isDesktop) Res.string.open_cash_drawer_button_desktop else Res.string.open_cash_drawer_button))
                                                                }
                                                            },
                                                            state = rememberTooltipState()
                                                        ) {
                                                            FilledTonalIconButton(
                                                                onClick = {
                                                                    triggerOpenCashDrawer()
                                                                },
                                                                enabled = !isOpeningDrawer,
                                                                shape = MaterialTheme.shapes.medium
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(Res.drawable.point_of_sale),
                                                                    contentDescription = stringResource(if (isDesktop) Res.string.open_cash_drawer_button_desktop else Res.string.open_cash_drawer_button),
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                        }
                                                    }


                                                    lastSale?.let { sale ->
                                                        // Botón de reimpresión del último ticket
                                                        if (isExpanded) {
                                                            FilledTonalButton(
                                                                onClick = {
                                                                    if (!isReprintingLastSale) {
                                                                        isReprintingLastSale = true
                                                                        coroutineScope.launch {
                                                                            try {
                                                                                reprintSaleReceiptUseCase(sale)
                                                                            } finally {
                                                                                delay(800.milliseconds)
                                                                                isReprintingLastSale = false
                                                                            }
                                                                        }
                                                                    }
                                                                    reclaimCurrentScreenFocus()
                                                                },
                                                                enabled = !isReprintingLastSale,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .defaultMinSize(minHeight = 48.dp),
                                                                contentPadding = PaddingValues(start = 12.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                                                                shape = ShapeDefaults.bottomListItemShape
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier.size(24.dp),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(
                                                                        painter = painterResource(Res.drawable.print),
                                                                        contentDescription = stringResource(Res.string.reprint_receipt_button),
                                                                        modifier = Modifier.size(22.dp)
                                                                    )
                                                                }
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                                Text(
                                                                    text = stringResource(Res.string.reprint_receipt_button),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                        } else {
                                                            AppTooltipBox(
                                                                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                                                    TooltipAnchorPosition.Above,
                                                                    4.dp
                                                                ),
                                                                tooltip = {
                                                                    PlainTooltip {
                                                                        Text(stringResource(Res.string.reprint_receipt_button))
                                                                    }
                                                                },
                                                                state = rememberTooltipState()
                                                            ) {
                                                                FilledTonalIconButton(
                                                                    onClick = {
                                                                        if (!isReprintingLastSale) {
                                                                            isReprintingLastSale = true
                                                                            coroutineScope.launch {
                                                                                try {
                                                                                    reprintSaleReceiptUseCase(sale)
                                                                                } finally {
                                                                                    delay(800.milliseconds)
                                                                                    isReprintingLastSale = false
                                                                                }
                                                                            }
                                                                        }
                                                                        reclaimCurrentScreenFocus()
                                                                    },
                                                                    enabled = !isReprintingLastSale,
                                                                    shape = MaterialTheme.shapes.medium
                                                                ) {
                                                                    Icon(
                                                                        painter = painterResource(Res.drawable.print),
                                                                        contentDescription = stringResource(Res.string.reprint_receipt_button),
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
                            } else {
                                NavigationSuite(
                                    layoutType = navigationLayoutType
                                ) {
                                    toolbarItems.fastForEach { navItem ->
                                        item(
                                            selected = navItem.isSelected,
                                            onClick = {
                                                navItem.onCheckedChange(true)
                                                reclaimCurrentScreenFocus()
                                            },
                                            icon = {
                                                Icon(
                                                    painter = painterResource(navItem.icon),
                                                    contentDescription = navItem.label
                                                )
                                            },
                                            label = { Text(navItem.label) }
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .then(if (isAndroid()) Modifier.statusBarsPadding() else Modifier),
                            containerColor = MaterialTheme.colorScheme.background,
                            bottomBar = {
                                if (showNavLayout && navigationLayoutType == NavigationSuiteType.None) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val isAndroidPlatform = isAndroid()
                                        var lastProductosTapTime by remember { mutableLongStateOf(0L) }

                                        HorizontalFloatingToolbar(
                                            expanded = false,
                                            modifier = Modifier
                                                .zIndex(1f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                var index = 0
                                                compactToolbarItems.fastForEach { item ->
                                                    val isProductosItem = item.label == tabProductosLabel
                                                    val onCheckedChange: (Boolean) -> Unit = if (isAndroidPlatform && isProductosItem) {
                                                        { checked ->
                                                            val now = currentTimeMillis()
                                                            val elapsed = now - lastProductosTapTime
                                                            if (elapsed in 30L..450L) {
                                                                lastProductosTapTime = 0L
                                                                if (currentScreen != Screen.PRODUCTOS) {
                                                                    navigateTo(AppRoute.Productos)
                                                                }
                                                                productosSearchFocusTrigger++
                                                            } else {
                                                                lastProductosTapTime = now
                                                                item.onCheckedChange(checked)
                                                            }
                                                        }
                                                    } else {
                                                        { checked ->
                                                            if (isAndroidPlatform) {
                                                                lastProductosTapTime = 0L
                                                            }
                                                            item.onCheckedChange(checked)
                                                        }
                                                    }

                                                    AppTooltipBox(
                                                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                                            TooltipAnchorPosition.Above
                                                        ),
                                                        tooltip = { PlainTooltip { Text(item.label) } },
                                                        state = rememberTooltipState(),
                                                    ) {
                                                        ToggleButton(
                                                            checked = item.isSelected,
                                                            onCheckedChange = onCheckedChange,
                                                            shapes = ToggleButtonShapes(
                                                                CircleShape,
                                                                CircleShape,
                                                                CircleShape
                                                            ),
                                                            modifier = Modifier.height(56.dp)
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier.padding(horizontal = 8.dp)
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(item.icon),
                                                                    contentDescription = item.label
                                                                )
                                                                AnimatedVisibility(
                                                                    visible = item.isSelected,
                                                                    enter = expandHorizontally(),
                                                                    exit = shrinkHorizontally()
                                                                ) {
                                                                    Text(
                                                                        text = item.label,
                                                                        fontSize = 15.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        modifier = Modifier.padding(start = 8.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (index < compactToolbarItems.lastIndex) {
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                    }
                                                    index++
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        ) { contentPadding ->
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(contentPadding)
                                    .consumeWindowInsets(contentPadding)
                            ) {
                                val contentContainerWidth = maxWidth
                                val isScreenCompact = isCompactWidth(contentContainerWidth)
                                val isAjustesCompact = isToolbarNavigation || isScreenCompact

                                NavDisplay(
                                    backStack = backStack,
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeLastOrNull()
                                            reclaimCurrentScreenFocus()
                                        }
                                    },
                                    entryDecorators = listOf(
                                        rememberSaveableStateHolderNavEntryDecorator(),
                                        rememberViewModelStoreNavEntryDecorator(),
                                    ),
                                    transitionSpec = {
                                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220))) togetherWith
                                                fadeOut(animationSpec = tween(180))
                                    },
                                    popTransitionSpec = {
                                        fadeIn(animationSpec = tween(180)) togetherWith
                                                (fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.98f, animationSpec = tween(220)))
                                    },
                                    predictivePopTransitionSpec = {
                                        fadeIn(animationSpec = tween(180)) togetherWith
                                                (fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.98f, animationSpec = tween(220)))
                                    },
                                    entryProvider = entryProvider {
                                        entry<AppRoute.Venta> {
                                            VentaScreen(
                                                viewModel = ventaViewModel,
                                                isCompact = isScreenCompact,
                                                refocusTrigger = ventaRefocusTrigger,
                                                onNavigateToSettings = {
                                                    navigateTo(AppRoute.Ajustes(category = com.dnavarro.poskmp.ui.ajustes.AjustesCategory.CAJEROS))
                                                }
                                            )
                                        }

                                        entry<AppRoute.Productos> {
                                            ProductosScreen(
                                                viewModel = koinViewModel<ProductosViewModel>(),
                                                isCompact = isScreenCompact,
                                                refocusTrigger = productosRefocusTrigger,
                                                searchFocusTrigger = productosSearchFocusTrigger,
                                                onSearchFocusHandled = { productosSearchFocusTrigger = 0 }
                                            )
                                        }
                                        entry<AppRoute.Clientes> {
                                            ClientesScreen(
                                                viewModel = koinViewModel<ClientesViewModel>(),
                                                isCompact = isScreenCompact,
                                                refocusTrigger = clientesRefocusTrigger,
                                                onNavigateBack = if (isToolbarNavigation) {
                                                    {
                                                        if (backStack.size > 1) {
                                                            backStack.removeLastOrNull()
                                                            reclaimCurrentScreenFocus()
                                                        }
                                                    }
                                                } else null,
                                                onAddSaleToTicket = if (!isCheckerOnly) {
                                                    { items ->
                                                        ventaViewModel.addSaleItemsToCart(items)
                                                        navigateTo(AppRoute.Venta)
                                                        reclaimCurrentScreenFocus()
                                                    }
                                                } else null
                                            )
                                        }
                                        entry<AppRoute.Ventas> {
                                            VentasScreen(
                                                viewModel = koinViewModel<VentasViewModel>(),
                                                scrollToTopTrigger = ventasScrollToTopTrigger,
                                                onNavigateBack = null,
                                                onAddSaleToTicket = if (!isCheckerOnly) {
                                                    { items ->
                                                        ventaViewModel.addSaleItemsToCart(items)
                                                        navigateTo(AppRoute.Venta)
                                                        reclaimCurrentScreenFocus()
                                                    }
                                                } else null
                                            )
                                        }
                                        entry<AppRoute.Ajustes> { route ->
                                            AjustesScreen(
                                                viewModel = ajustesViewModel,
                                                isCompact = isAjustesCompact,
                                                initialCategory = route.category,
                                                scrollToTopTrigger = ajustesScrollToTopTrigger,
                                                onNavigateToClientes = {
                                                    if (!isCheckerOnly && backStack.lastOrNull() != AppRoute.Clientes) {
                                                        backStack.add(AppRoute.Clientes)
                                                    }
                                                },
                                                onNavigateToChecador = {
                                                    if (isChecadorDialog) {
                                                        showPriceCheckerDialog = true
                                                    } else if (backStack.lastOrNull() != AppRoute.Checador) {
                                                        backStack.add(AppRoute.Checador)
                                                    }
                                                    reclaimCurrentScreenFocus()
                                                },
                                                onNavigateToVentas = {
                                                    if (!isCheckerOnly && backStack.lastOrNull() != AppRoute.Ventas) {
                                                        backStack.add(AppRoute.Ventas)
                                                    }
                                                },
                                                onAddAguinaldoToTicket = { name, unitPrice, unitCost, quantity ->
                                                    if (!isCheckerOnly) {
                                                        ventaViewModel.addAguinaldoToCart(
                                                            name = name,
                                                            unitPrice = unitPrice,
                                                            unitCost = unitCost,
                                                            quantity = quantity
                                                        )
                                                        navigateTo(AppRoute.Venta)
                                                        reclaimCurrentScreenFocus()
                                                    }
                                                }
                                            )
                                        }
                                        entry<AppRoute.Checador> {
                                            if (isChecadorDialog && !isCheckerOnly) {
                                                VentaScreen(
                                                    viewModel = ventaViewModel,
                                                    isCompact = isScreenCompact,
                                                    refocusTrigger = ventaRefocusTrigger
                                                )
                                            } else {
                                                ChecadorScreen(
                                                    repository = repository,
                                                    showExtraPrices = appRootState.showExtraPricesChecador,
                                                    onNavigateToAjustes = if (isCheckerOnly) { { navigateTo(AppRoute.Ajustes()) } } else null,
                                                    onOpenScanner = if (isAndroid() && isCameraScannerAvailable()) { { showPriceCheckerDialog = true } } else null,
                                                    refocusTrigger = checadorRefocusTrigger
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    ChecadorDialog(
                        showDialog = showPriceCheckerDialog,
                        onDismiss = { showPriceCheckerDialog = false },
                        repository = repository,
                        showExtraPrices = appRootState.showExtraPricesChecador
                    )

                    CalculatorDialog(
                        showDialog = showCalculatorDialog,
                        onDismiss = {
                            showCalculatorDialog = false
                            reclaimCurrentScreenFocus()
                        }
                    )

                    if (isExiting && autoBackupEnabled && !isAndroid() && (activeShift == null || isExternalExit) && exitStep != ExitProgressStep.IDLE) {
                        val titleText = when (exitStep) {
                            ExitProgressStep.BACKING_UP -> stringResource(Res.string.exit_backup_sync_title_backing_up)
                            ExitProgressStep.SYNCING_CLOUD -> stringResource(Res.string.exit_backup_sync_title_syncing)
                            ExitProgressStep.SUCCESS -> stringResource(Res.string.exit_backup_sync_title_success)
                            ExitProgressStep.FAILURE -> stringResource(Res.string.exit_backup_sync_title_failure)
                            ExitProgressStep.IDLE -> stringResource(Res.string.exit_backup_sync_dialog_title)
                        }

                        AppAlertDialog(
                            onDismissRequest = {},
                            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                            shape = ShapeDefaults.cardShape,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            title = {
                                Text(
                                    text = titleText,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                ) {
                                    when (exitStep) {
                                        ExitProgressStep.BACKING_UP -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 3.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = stringResource(Res.string.exit_backup_sync_step_backup),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        ExitProgressStep.SYNCING_CLOUD -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 3.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = stringResource(Res.string.exit_backup_sync_step_sync),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        ExitProgressStep.SUCCESS -> {
                                            Icon(
                                                painter = painterResource(Res.drawable.check),
                                                contentDescription = null,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = stringResource(Res.string.exit_backup_sync_success),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color(0xFF065F46)
                                            )
                                        }
                                        ExitProgressStep.FAILURE -> {
                                            Icon(
                                                painter = painterResource(Res.drawable.warning),
                                                contentDescription = null,
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = exitErrorMessage?.let { stringResource(Res.string.exit_backup_sync_error, it) }
                                                    ?: stringResource(Res.string.exit_backup_sync_error, ""),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color(0xFF991B1B)
                                            )
                                        }
                                        ExitProgressStep.IDLE -> {}
                                    }
                                }
                            },
                            confirmButton = {}
                        )
                    }

                    // Diálogos de movimiento de efectivo (Entrada / Salida)
                    CashMovementDialogs(
                        showInflowDialog = showAppInflowDialog,
                        showOutflowDialog = showAppOutflowDialog,
                        isLoading = isRecordingAppCashMovement,
                        errorMessage = appCashMovementError,
                        movements = appShiftMovements,
                        onRecordMovement = { type, amount, reason ->
                            val shift = activeShift
                            if (shift != null) {
                                coroutineScope.launch {
                                    isRecordingAppCashMovement = true
                                    appCashMovementError = null
                                    val result = recordCashMovementUseCase(
                                        shiftId = shift.id,
                                        cashierId = shift.cashierId,
                                        type = type,
                                        amount = amount,
                                        reason = reason
                                    )
                                    isRecordingAppCashMovement = false
                                    if (result.isSuccess) {
                                        showAppInflowDialog = false
                                        showAppOutflowDialog = false
                                        appCashMovementError = null
                                    } else {
                                        appCashMovementError = result.exceptionOrNull()?.message ?: "Error al registrar movimiento"
                                    }
                                }
                            }
                        },
                        onDismiss = {
                            showAppInflowDialog = false
                            showAppOutflowDialog = false
                            appCashMovementError = null
                        }
                    )

                    // Diálogo de salida cuando hay un turno de caja abierto
                    if (showExitOpenShiftDialog && activeShift != null) {
                        com.dnavarro.poskmp.ui.turnos.ExitWithOpenShiftDialog(
                            activeShift = activeShift!!,
                            exitStep = exitStep,
                            exitErrorMessage = exitErrorMessage,
                            autoBackupEnabled = autoBackupEnabled,
                            isWaitingToExit = isWaitingToExitLeavingOpen,
                            onPerformCutAndExit = {
                                coroutineScope.launch {
                                    val summaryRes = shiftRepository.getShiftSummary(activeShift!!.id)
                                    if (summaryRes.isSuccess) {
                                        exitShiftSummary = summaryRes.getOrNull()
                                        showExitOpenShiftDialog = false
                                        showExitCloseShiftDialog = true
                                    } else {
                                        exitShiftError = summaryRes.exceptionOrNull()?.message ?: "Error al obtener resumen de turno"
                                    }
                                }
                            },
                            onExitLeavingShiftOpen = {
                                if (!autoBackupEnabled || isAndroid() || isBackupSyncDone) {
                                    showExitOpenShiftDialog = false
                                    onExitCompleted()
                                } else {
                                    isWaitingToExitLeavingOpen = true
                                }
                            },
                            onCancel = {
                                showExitOpenShiftDialog = false
                                isWaitingToExitLeavingOpen = false
                                onCancelExit()
                            }
                        )
                    }

                    // Diálogo de corte de caja durante el flujo de salida
                    if (showExitCloseShiftDialog && exitShiftSummary != null && activeShift != null) {
                        com.dnavarro.poskmp.ui.turnos.CloseShiftDialog(
                            summary = exitShiftSummary!!,
                            isClosing = isClosingExitShift,
                            errorMessage = exitShiftError,
                            onConfirmClose = { countedCash, notes ->
                                coroutineScope.launch {
                                    isClosingExitShift = true
                                    exitShiftError = null
                                    val closeRes = shiftRepository.closeShift(activeShift!!.id, countedCash, notes)
                                    if (closeRes.isSuccess) {
                                        showExitCloseShiftDialog = false
                                        if (autoBackupEnabled && !isAndroid()) {
                                            withContext(Dispatchers.IO) {
                                                try {
                                                    backupRepository.performBackup()
                                                    syncRepository.syncAll(isManual = true, force = true)
                                                } catch (_: Exception) {}
                                            }
                                        }
                                        isClosingExitShift = false
                                        onExitCompleted()
                                    } else {
                                        isClosingExitShift = false
                                        exitShiftError = closeRes.exceptionOrNull()?.message ?: "Error al cerrar turno"
                                    }
                                }
                            },
                            onDismiss = {
                                showExitCloseShiftDialog = false
                                onCancelExit()
                            }
                        )
                    }

                    // Diálogo de detalle de la última venta (invocado desde DesktopTitleBar)
                    selectedLastSaleForDetail?.let { (sale, items) ->
                        SaleDetailDialog(
                            sale = sale,
                            items = items,
                            onDismiss = {
                                selectedLastSaleForDetail = null
                                reclaimCurrentScreenFocus()
                            },
                            onCancelSale = {
                                lastSaleToCancel = sale
                            },
                            onReprintReceipt = {
                                coroutineScope.launch {
                                    reprintSaleReceiptUseCase(sale)
                                }
                            },
                            onAddToTicket = if (!isCheckerOnly) {
                                {
                                    ventaViewModel.addSaleItemsToCart(items)
                                    selectedLastSaleForDetail = null
                                    navigateTo(AppRoute.Venta)
                                    reclaimCurrentScreenFocus()
                                }
                            } else null
                        )
                    }

                    // Diálogo de confirmación para cancelar última venta
                    lastSaleToCancel?.let { sale ->
                        CancelSaleConfirmationDialog(
                            sale = sale,
                            isCancelling = isCancellingLastSale,
                            onConfirm = {
                                coroutineScope.launch {
                                    isCancellingLastSale = true
                                    try {
                                        val result = cancelSaleUseCase(sale.id)
                                        if (result.isSuccess) {
                                            selectedLastSaleForDetail = null
                                            lastSaleToCancel = null
                                        }
                                    } finally {
                                        isCancellingLastSale = false
                                        reclaimCurrentScreenFocus()
                                    }
                                }
                            },
                            onDismiss = {
                                lastSaleToCancel = null
                                reclaimCurrentScreenFocus()
                            }
                        )
                    }
                }
                if (showDesktopTitleBar && desktopTitleBarAtBottom) {
                    renderDesktopTitleBar(true)
                }
            }
        }
    }
}

@Composable
private fun SyncIcon(
    isSyncing: Boolean,
    modifier: Modifier = Modifier
) {
    if (isSyncing) {
        val transition = rememberInfiniteTransition(label = "SyncTransition")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "SyncRotation"
        )
        Icon(
            painter = painterResource(Res.drawable.sync),
            contentDescription = stringResource(Res.string.sync_now_button),
            modifier = modifier.graphicsLayer { rotationZ = angle }
        )
    } else {
        Icon(
            painter = painterResource(Res.drawable.sync),
            contentDescription = stringResource(Res.string.sync_now_button),
            modifier = modifier
        )
    }
}