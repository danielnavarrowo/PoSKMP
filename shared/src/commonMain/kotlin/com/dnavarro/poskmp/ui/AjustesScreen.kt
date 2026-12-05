package com.dnavarro.poskmp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.data.backup.BackupFileInfo
import com.dnavarro.poskmp.data.source.remote.dto.RemoteAuditLogDto
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.data.updater.ReleaseAsset
import com.dnavarro.poskmp.data.updater.UpdateCheckResult
import com.dnavarro.poskmp.data.updater.UpdateDownloadState
import com.dnavarro.poskmp.domain.model.Cashier
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.model.ReceiptSettings
import com.dnavarro.poskmp.theme.DEFAULT_DARK_MODE_START_MINUTES
import com.dnavarro.poskmp.theme.DEFAULT_LIGHT_MODE_START_MINUTES
import com.dnavarro.poskmp.theme.DEFAULT_SEED_COLOR
import com.dnavarro.poskmp.theme.DarkModeConfig
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.ui.ajustes.AboutSettingsSection
import com.dnavarro.poskmp.ui.ajustes.AjustesCategory
import com.dnavarro.poskmp.ui.ajustes.AjustesViewModel
import com.dnavarro.poskmp.ui.ajustes.AppearanceSettingsSection
import com.dnavarro.poskmp.ui.ajustes.BackupSettingsSection
import com.dnavarro.poskmp.ui.ajustes.GeneralSettingsSection
import com.dnavarro.poskmp.ui.ajustes.PricingSettingsSection
import com.dnavarro.poskmp.ui.ajustes.SyncSettingsSection
import com.dnavarro.poskmp.ui.ajustes.TicketSettingsSection
import com.dnavarro.poskmp.ui.ajustes.aguinaldos.AguinaldosSection
import com.dnavarro.poskmp.ui.ajustes.aguinaldos.AguinaldosViewModel
import com.dnavarro.poskmp.ui.turnos.CashierManagementSection
import com.dnavarro.poskmp.util.AdaptiveScaffoldPredictiveBackHandler
import com.dnavarro.poskmp.util.AppConstants
import com.dnavarro.poskmp.util.isAndroid
import com.dnavarro.poskmp.util.isDynamicColorSupported
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.add
import poskmp.shared.generated.resources.aguinaldo_new_button
import poskmp.shared.generated.resources.back
import poskmp.shared.generated.resources.cancel
import poskmp.shared.generated.resources.expand_more
import poskmp.shared.generated.resources.settings_title

@Composable
fun AjustesScreen(
    viewModel: AjustesViewModel,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    initialCategory: AjustesCategory? = null,
    onNavigateToClientes: (() -> Unit)? = null,
    onNavigateToChecador: (() -> Unit)? = null,
    onNavigateToVentas: (() -> Unit)? = null,
    onAddAguinaldoToTicket: (name: String, unitPrice: Double, unitCost: Double, quantity: Int) -> Unit = { _, _, _, _ -> },
    scrollToTopTrigger: Int = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aguinaldosViewModel = koinViewModel<AguinaldosViewModel>()
    AjustesScreen(
        modifier = modifier,
        isCompact = isCompact,
        initialCategory = initialCategory,
        onNavigateToClientes = onNavigateToClientes,
        onNavigateToChecador = onNavigateToChecador,
        onNavigateToVentas = onNavigateToVentas,
        onAddAguinaldoToTicket = onAddAguinaldoToTicket,
        aguinaldosViewModel = aguinaldosViewModel,
        scrollToTopTrigger = scrollToTopTrigger,
        useDynamicColor = uiState.useDynamicColor,
        onUseDynamicColorChange = { viewModel.setUseDynamicColor(it) },
        seedColor = uiState.seedColor,
        onSeedColorChange = { viewModel.setSeedColor(it) },
        isAmoled = uiState.isAmoled,
        onIsAmoledChange = { viewModel.setIsAmoled(it) },
        darkModeConfig = uiState.darkModeConfig,
        onDarkModeConfigChange = { viewModel.setDarkModeConfig(it) },
        lightModeStartMinutes = uiState.lightModeStartMinutes,
        onLightModeStartMinutesChange = { viewModel.setLightModeStartMinutes(it) },
        darkModeStartMinutes = uiState.darkModeStartMinutes,
        onDarkModeStartMinutesChange = { viewModel.setDarkModeStartMinutes(it) },
        paletteStyle = uiState.paletteStyle,
        onPaletteStyleChange = { viewModel.setPaletteStyle(it) },
        colorContrast = uiState.colorContrast,
        onColorContrastChange = { viewModel.setColorContrast(it) },
        appScale = uiState.appScale,
        onAppScaleChange = { viewModel.setAppScale(it) },
        defaultScreen = uiState.defaultScreen,
        onDefaultScreenChange = { viewModel.setDefaultScreen(it) },
        isChecadorDialog = uiState.isChecadorDialog,
        onIsChecadorDialogChange = { viewModel.setIsChecadorDialog(it) },
        showExtraPricesChecador = uiState.showExtraPricesChecador,
        onShowExtraPricesChecadorChange = { viewModel.setShowExtraPricesChecador(it) },
        useCustomChecadorBackground = uiState.useCustomChecadorBackground,
        onUseCustomChecadorBackgroundChange = { viewModel.setUseCustomChecadorBackground(it) },
        checadorBackgroundPath = uiState.checadorBackgroundPath,
        onChecadorBackgroundPathChange = { viewModel.setChecadorBackgroundPath(it) },
        useProductTableInCatalog = uiState.useProductTableInCatalog,
        onUseProductTableInCatalogChange = { viewModel.setUseProductTableInCatalog(it) },
        swapVentaLayoutOrder = uiState.swapVentaLayoutOrder,
        onSwapVentaLayoutOrderChange = { viewModel.setSwapVentaLayoutOrder(it) },
        desktopTitleBarAtBottom = uiState.desktopTitleBarAtBottom,
        onDesktopTitleBarAtBottomChange = { viewModel.setDesktopTitleBarAtBottom(it) },
        desktopWindowedMode = uiState.desktopWindowedMode,
        onDesktopWindowedModeChange = { viewModel.setDesktopWindowedMode(it) },
        beepOnBarcodeScan = uiState.beepOnBarcodeScan,
        onBeepOnBarcodeScanChange = { viewModel.setBeepOnBarcodeScan(it) },
        defaultRetailMargin = uiState.defaultRetailMargin,
        onDefaultRetailMarginChange = { viewModel.setDefaultRetailMargin(it) },
        defaultWholesaleMargin = uiState.defaultWholesaleMargin,
        onDefaultWholesaleMarginChange = { viewModel.setDefaultWholesaleMargin(it) },
        defaultDeliveryMargin = uiState.defaultDeliveryMargin,
        onDefaultDeliveryMarginChange = { viewModel.setDefaultDeliveryMargin(it) },
        roundRetailPrice = uiState.roundRetailPrice,
        onRoundRetailPriceChange = { viewModel.setRoundRetailPrice(it) },
        roundWholesalePrice = uiState.roundWholesalePrice,
        onRoundWholesalePriceChange = { viewModel.setRoundWholesalePrice(it) },
        roundDeliveryPrice = uiState.roundDeliveryPrice,
        onRoundDeliveryPriceChange = { viewModel.setRoundDeliveryPrice(it) },
        roundTicketTotal = uiState.roundTicketTotal,
        onRoundTicketTotalChange = { viewModel.setRoundTicketTotal(it) },
        disallowCardPaymentOnWholesale = uiState.disallowCardPaymentOnWholesale,
        onDisallowCardPaymentOnWholesaleChange = { viewModel.setDisallowCardPaymentOnWholesale(it) },
        prioritizeDeliveryPrice = uiState.prioritizeDeliveryPrice,
        onPrioritizeDeliveryPriceChange = { viewModel.setPrioritizeDeliveryPrice(it) },
        autoWholesaleByQuantity = uiState.autoWholesaleByQuantity,
        onAutoWholesaleByQuantityChange = { viewModel.setAutoWholesaleByQuantity(it) },
        autoWholesaleQuantityThreshold = uiState.autoWholesaleQuantityThreshold,
        onAutoWholesaleQuantityThresholdChange = { viewModel.setAutoWholesaleQuantityThreshold(it) },
        autoWholesaleByTicketTotal = uiState.autoWholesaleByTicketTotal,
        onAutoWholesaleByTicketTotalChange = { viewModel.setAutoWholesaleByTicketTotal(it) },
        autoWholesaleTicketTotalThreshold = uiState.autoWholesaleTicketTotalThreshold,
        onAutoWholesaleTicketTotalThresholdChange = { viewModel.setAutoWholesaleTicketTotalThreshold(it) },
        autoLookupBarcodeProducts = uiState.autoLookupBarcodeProducts,
        onAutoLookupBarcodeProductsChange = { viewModel.setAutoLookupBarcodeProducts(it) },
        geminiGroundingEnabled = uiState.geminiGroundingEnabled,
        onGeminiGroundingEnabledChange = { viewModel.setGeminiGroundingEnabled(it) },
        geminiApiKey = uiState.geminiApiKey,
        onGeminiApiKeyChange = { viewModel.setGeminiApiKey(it) },
        googleSearchEngineId = uiState.googleSearchEngineId,
        onGoogleSearchEngineIdChange = { viewModel.setGoogleSearchEngineId(it) },
        googleSearchApiKey = uiState.googleSearchApiKey,
        onGoogleSearchApiKeyChange = { viewModel.setGoogleSearchApiKey(it) },
        receiptSettings = uiState.receiptSettings,
        onReceiptSettingsChange = { viewModel.setReceiptSettings(it) },
        supabaseUrl = uiState.supabaseUrl,
        supabaseKey = uiState.supabaseKey,
        lastSyncTimestamp = uiState.lastSyncTimestamp,
        autoSyncEnabled = uiState.autoSyncEnabled,
        onAutoSyncEnabledChange = { viewModel.setAutoSyncEnabled(it) },
        autoBackupEnabled = uiState.autoBackupEnabled,
        onAutoBackupEnabledChange = { viewModel.setAutoBackupEnabled(it) },
        backupDirectoryPath = uiState.backupDirectoryPath,
        lastBackupTimestamp = uiState.lastBackupTimestamp,
        isBackingUp = uiState.isBackingUp,
        backupMessage = uiState.backupMessage,
        onPerformManualBackup = { viewModel.performManualBackup() },
        onDismissBackupMessage = { viewModel.dismissBackupMessage() },
        onBackupDirectoryPathChange = { viewModel.setBackupDirectoryPath(it) },
        onResetBackupDirectoryPath = { viewModel.resetBackupDirectoryPathToDefault() },
        isRestoring = uiState.isRestoring,
        restoreMessage = uiState.restoreMessage,
        availableBackups = uiState.availableBackups,
        isLoadingBackups = uiState.isLoadingBackups,
        onRestoreBackup = { viewModel.restoreBackup(it) },
        onDismissRestoreMessage = { viewModel.dismissRestoreMessage() },
        onRefreshBackups = { viewModel.loadAvailableBackups() },
        syncState = uiState.syncState,
        isTestingConnection = uiState.isTestingConnection,
        connectionTestResult = uiState.connectionTestResult,
        syncMessage = uiState.syncMessage,
        remoteAuditLogs = uiState.remoteAuditLogs,
        isLoadingAuditLogs = uiState.isLoadingAuditLogs,
        auditLogsError = uiState.auditLogsError,
        onFetchRemoteAuditLogs = { viewModel.fetchRemoteAuditLogs() },
        onTestAndSaveSupabaseConnection = { url, key -> viewModel.testAndSaveConnection(url, key) },
        onSyncNow = { viewModel.syncNow() },
        onForceFullSync = { viewModel.syncNow(forceFullSync = true) },
        deviceRole = uiState.deviceRole,
        onDeviceRoleChange = { viewModel.setDeviceRole(it) },
        terminalPrefix = uiState.terminalPrefix,
        onTerminalPrefixChange = { viewModel.setTerminalPrefix(it) },
        currentVersion = uiState.currentVersion,
        isCheckingUpdates = uiState.isCheckingUpdates,
        updateCheckResult = uiState.updateCheckResult,
        downloadState = uiState.downloadState,
        onCheckForUpdates = { viewModel.checkForUpdates() },
        onDownloadAndInstallUpdate = { viewModel.downloadAndInstallUpdate(it) },
        onDismissUpdateResult = { viewModel.dismissUpdateResult() },
        cashiers = uiState.cashiers,
        currentDeviceId = uiState.currentDeviceId,
        isSavingCashier = uiState.isSavingCashier,
        isDeletingCashier = uiState.isDeletingCashier,
        cashierActionError = uiState.cashierActionError,
        cashierActionSuccess = uiState.cashierActionSuccess,
        onSaveCashier = { id, name, pin -> viewModel.saveCashier(id, name, pin) },
        onDeleteCashier = { id -> viewModel.deleteCashier(id) },
        onClearCashierActionMessage = { viewModel.clearCashierActionMessage() },
        isResettingApp = uiState.isResettingApp,
        resetAppError = uiState.resetAppError,
        resetAppSuccess = uiState.resetAppSuccess,
        onResetApp = { preserveCredentials -> viewModel.resetAppToFactoryDefaults(preserveCredentials) }
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AjustesScreen(
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    initialCategory: AjustesCategory? = null,
    onNavigateToClientes: (() -> Unit)? = null,
    onNavigateToChecador: (() -> Unit)? = null,
    onNavigateToVentas: (() -> Unit)? = null,
    onAddAguinaldoToTicket: (name: String, unitPrice: Double, unitCost: Double, quantity: Int) -> Unit = { _, _, _, _ -> },
    aguinaldosViewModel: AguinaldosViewModel? = null,
    scrollToTopTrigger: Int = 0,
    useDynamicColor: Boolean = isDynamicColorSupported(),
    onUseDynamicColorChange: (Boolean) -> Unit = {},
    seedColor: Color = DEFAULT_SEED_COLOR,
    onSeedColorChange: (Color) -> Unit = {},
    isAmoled: Boolean = false,
    onIsAmoledChange: (Boolean) -> Unit = {},
    darkModeConfig: DarkModeConfig = DarkModeConfig.SYSTEM,
    onDarkModeConfigChange: (DarkModeConfig) -> Unit = {},
    lightModeStartMinutes: Int = DEFAULT_LIGHT_MODE_START_MINUTES,
    onLightModeStartMinutesChange: (Int) -> Unit = {},
    darkModeStartMinutes: Int = DEFAULT_DARK_MODE_START_MINUTES,
    onDarkModeStartMinutesChange: (Int) -> Unit = {},
    paletteStyle: PaletteStyle = PaletteStyle.Fidelity,
    onPaletteStyleChange: (PaletteStyle) -> Unit = {},
    colorContrast: Contrast = Contrast.Default,
    onColorContrastChange: (Contrast) -> Unit = {},
    appScale: Float = 1.0f,
    onAppScaleChange: (Float) -> Unit = {},
    defaultScreen: Screen = Screen.VENTA,
    onDefaultScreenChange: (Screen) -> Unit = {},
    isChecadorDialog: Boolean = true,
    onIsChecadorDialogChange: (Boolean) -> Unit = {},
    showExtraPricesChecador: Boolean = false,
    onShowExtraPricesChecadorChange: (Boolean) -> Unit = {},
    useCustomChecadorBackground: Boolean = false,
    onUseCustomChecadorBackgroundChange: (Boolean) -> Unit = {},
    checadorBackgroundPath: String = "",
    onChecadorBackgroundPathChange: (String) -> Unit = {},
    useProductTableInCatalog: Boolean = false,
    onUseProductTableInCatalogChange: (Boolean) -> Unit = {},
    swapVentaLayoutOrder: Boolean = false,
    onSwapVentaLayoutOrderChange: (Boolean) -> Unit = {},
    desktopTitleBarAtBottom: Boolean = false,
    onDesktopTitleBarAtBottomChange: (Boolean) -> Unit = {},
    desktopWindowedMode: Boolean = false,
    onDesktopWindowedModeChange: (Boolean) -> Unit = {},
    beepOnBarcodeScan: Boolean = false,
    onBeepOnBarcodeScanChange: (Boolean) -> Unit = {},
    defaultRetailMargin: Double = 0.0,
    onDefaultRetailMarginChange: (Double) -> Unit = {},
    defaultWholesaleMargin: Double = 0.0,
    onDefaultWholesaleMarginChange: (Double) -> Unit = {},
    defaultDeliveryMargin: Double = 0.0,
    onDefaultDeliveryMarginChange: (Double) -> Unit = {},
    roundRetailPrice: Boolean = false,
    onRoundRetailPriceChange: (Boolean) -> Unit = {},
    roundWholesalePrice: Boolean = false,
    onRoundWholesalePriceChange: (Boolean) -> Unit = {},
    roundDeliveryPrice: Boolean = false,
    onRoundDeliveryPriceChange: (Boolean) -> Unit = {},
    roundTicketTotal: Boolean = false,
    onRoundTicketTotalChange: (Boolean) -> Unit = {},
    disallowCardPaymentOnWholesale: Boolean = false,
    onDisallowCardPaymentOnWholesaleChange: (Boolean) -> Unit = {},
    prioritizeDeliveryPrice: Boolean = false,
    onPrioritizeDeliveryPriceChange: (Boolean) -> Unit = {},
    autoWholesaleByQuantity: Boolean = false,
    onAutoWholesaleByQuantityChange: (Boolean) -> Unit = {},
    autoWholesaleQuantityThreshold: Int = 3,
    onAutoWholesaleQuantityThresholdChange: (Int) -> Unit = {},
    autoWholesaleByTicketTotal: Boolean = false,
    onAutoWholesaleByTicketTotalChange: (Boolean) -> Unit = {},
    autoWholesaleTicketTotalThreshold: Double = 0.0,
    onAutoWholesaleTicketTotalThresholdChange: (Double) -> Unit = {},
    autoLookupBarcodeProducts: Boolean = true,
    onAutoLookupBarcodeProductsChange: (Boolean) -> Unit = {},
    geminiGroundingEnabled: Boolean = false,
    onGeminiGroundingEnabledChange: (Boolean) -> Unit = {},
    geminiApiKey: String = "",
    onGeminiApiKeyChange: (String) -> Unit = {},
    googleSearchEngineId: String = "",
    onGoogleSearchEngineIdChange: (String) -> Unit = {},
    googleSearchApiKey: String = "",
    onGoogleSearchApiKeyChange: (String) -> Unit = {},
    receiptSettings: ReceiptSettings = ReceiptSettings(),
    onReceiptSettingsChange: (ReceiptSettings) -> Unit = {},
    supabaseUrl: String = "",
    supabaseKey: String = "",
    lastSyncTimestamp: Long = 0L,
    autoSyncEnabled: Boolean = false,
    onAutoSyncEnabledChange: (Boolean) -> Unit = {},
    autoBackupEnabled: Boolean = true,
    onAutoBackupEnabledChange: (Boolean) -> Unit = {},
    backupDirectoryPath: String = "",
    lastBackupTimestamp: Long = 0L,
    isBackingUp: Boolean = false,
    backupMessage: String? = null,
    onPerformManualBackup: () -> Unit = {},
    onDismissBackupMessage: () -> Unit = {},
    onBackupDirectoryPathChange: (String) -> Unit = {},
    onResetBackupDirectoryPath: () -> Unit = {},
    isRestoring: Boolean = false,
    restoreMessage: String? = null,
    availableBackups: List<BackupFileInfo> = emptyList(),
    isLoadingBackups: Boolean = false,
    onRestoreBackup: (String) -> Unit = {},
    onDismissRestoreMessage: () -> Unit = {},
    onRefreshBackups: () -> Unit = {},
    syncState: SyncStateEnum = SyncStateEnum.IDLE,
    isTestingConnection: Boolean = false,
    connectionTestResult: String? = null,
    syncMessage: String? = null,
    remoteAuditLogs: List<RemoteAuditLogDto> = emptyList(),
    isLoadingAuditLogs: Boolean = false,
    auditLogsError: String? = null,
    onFetchRemoteAuditLogs: () -> Unit = {},
    onTestAndSaveSupabaseConnection: (url: String, key: String) -> Unit = { _, _ -> },
    onSyncNow: () -> Unit = {},
    onForceFullSync: () -> Unit = {},
    deviceRole: DeviceRole = DeviceRole.ADMIN,
    onDeviceRoleChange: (DeviceRole) -> Unit = {},
    terminalPrefix: String = "",
    onTerminalPrefixChange: (String) -> Unit = {},
    currentVersion: String = AppConstants.APP_VERSION,
    isCheckingUpdates: Boolean = false,
    updateCheckResult: UpdateCheckResult? = null,
    downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onDownloadAndInstallUpdate: (ReleaseAsset) -> Unit = {},
    onDismissUpdateResult: () -> Unit = {},
    cashiers: List<Cashier> = emptyList(),
    currentDeviceId: String = "",
    isSavingCashier: Boolean = false,
    isDeletingCashier: Boolean = false,
    cashierActionError: String? = null,
    cashierActionSuccess: String? = null,
    onSaveCashier: (id: String?, nombre: String, pin: String) -> Unit = { _, _, _ -> },
    onDeleteCashier: (id: String) -> Unit = {},
    onClearCashierActionMessage: () -> Unit = {},
    isResettingApp: Boolean = false,
    resetAppError: String? = null,
    resetAppSuccess: String? = null,
    onResetApp: (preserveSupabaseCredentials: Boolean) -> Unit = {},
    repository: ProductRepository = koinInject()
) {
    val coroutineScope = rememberCoroutineScope()
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val scaffoldDirective = remember(adaptiveInfo) {
        calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(adaptiveInfo).copy(
            maxVerticalPartitions = 1
        )
    }

    val navigator = rememberListDetailPaneScaffoldNavigator<AjustesCategory>(
        scaffoldDirective = scaffoldDirective
    )

    var currentCategory by rememberSaveable {
        mutableStateOf(
            if (deviceRole == DeviceRole.CHECKER_ONLY && initialCategory == AjustesCategory.AGUINALDOS) {
                AjustesCategory.GENERAL
            } else {
                initialCategory ?: AjustesCategory.GENERAL
            }
        )
    }

    LaunchedEffect(initialCategory, deviceRole) {
        if (initialCategory != null) {
            val resolvedCategory = if (deviceRole == DeviceRole.CHECKER_ONLY && initialCategory == AjustesCategory.AGUINALDOS) {
                AjustesCategory.GENERAL
            } else {
                initialCategory
            }
            currentCategory = resolvedCategory
            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, resolvedCategory)
        }
    }

    LaunchedEffect(deviceRole, currentCategory) {
        if (deviceRole == DeviceRole.CHECKER_ONLY && currentCategory == AjustesCategory.AGUINALDOS) {
            currentCategory = AjustesCategory.GENERAL
            if (navigator.currentDestination?.pane == ListDetailPaneScaffoldRole.Detail) {
                navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, AjustesCategory.GENERAL)
            }
        }
    }

    LaunchedEffect(navigator.currentDestination) {
        val destination = navigator.currentDestination
        val destinationCategory = destination?.contentKey
        if (destination?.pane == ListDetailPaneScaffoldRole.Detail && destinationCategory != null) {
            currentCategory = destinationCategory
        }
    }
    val isListAndDetailVisible =
        navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Expanded &&
                navigator.scaffoldValue[ListDetailPaneScaffoldRole.Detail] == PaneAdaptedValue.Expanded

    AdaptiveScaffoldPredictiveBackHandler(navigator = navigator)

    val listScrollState = rememberScrollState()
    val detailScrollState = rememberScrollState()

    LaunchedEffect(currentCategory) {
        try {
            detailScrollState.scrollTo(0)
        } catch (_: Exception) {}
    }

    val categories = remember(isCompact, deviceRole) {
        val base = if (isCompact) {
            listOf(AjustesCategory.AGUINALDOS, AjustesCategory.CLIENTES, AjustesCategory.CHECADOR) +
                    AjustesCategory.entries.filter {
                        it != AjustesCategory.AGUINALDOS &&
                                it != AjustesCategory.CLIENTES &&
                                it != AjustesCategory.CHECADOR &&
                                it != AjustesCategory.VENTAS
                    }
        } else {
            AjustesCategory.entries.filter {
                it != AjustesCategory.CLIENTES &&
                        it != AjustesCategory.CHECADOR &&
                        it != AjustesCategory.VENTAS
            }
        }
        base.filter { category ->
            val androidAllowed = !isAndroid() || category != AjustesCategory.COPIA_SEGURIDAD
            val roleAllowed = deviceRole != DeviceRole.CHECKER_ONLY || category != AjustesCategory.AGUINALDOS
            androidAllowed && roleAllowed
        }
    }

    ListDetailPaneScaffold(
        modifier = modifier.fillMaxSize(),
        directive = navigator.scaffoldDirective,
        scaffoldState = navigator.scaffoldState,
        listPane = {
            val listScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

            LaunchedEffect(scrollToTopTrigger) {
                if (scrollToTopTrigger > 0) {
                    if (navigator.canNavigateBack()) {
                        while (navigator.canNavigateBack()) {
                            navigator.navigateBack()
                        }
                    } else if (navigator.currentDestination?.pane == ListDetailPaneScaffoldRole.Detail) {
                        navigator.navigateTo(ListDetailPaneScaffoldRole.List)
                    }
                    try {
                        listScrollBehavior.state.heightOffset = 0f
                        listScrollBehavior.state.contentOffset = 0f
                    } catch (_: Exception) {}
                    try {
                        listScrollState.animateScrollTo(0)
                    } catch (_: Exception) {}
                    try {
                        detailScrollState.animateScrollTo(0)
                    } catch (_: Exception) {}
                }
            }

            AnimatedPane(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            Modifier.nestedScroll(listScrollBehavior.nestedScrollConnection)
                        ),
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    modifier = Modifier.fillMaxWidth(),
                                    text = stringResource(Res.string.settings_title),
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
                            scrollBehavior = listScrollBehavior
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    val pullToRefreshState = rememberPullToRefreshState()
                    PullToRefreshBox(
                        state = pullToRefreshState,
                        isRefreshing = syncState == SyncStateEnum.SYNCING,
                        onRefresh = onSyncNow,
                        indicator = {
                            PullToRefreshDefaults.LoadingIndicator(
                                state = pullToRefreshState,
                                isRefreshing = syncState == SyncStateEnum.SYNCING,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(listScrollState)
                                .padding(bottom = innerPadding.calculateBottomPadding() + 24.dp)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            categories.forEachIndexed { index, category ->
                                val isSelected = isListAndDetailVisible && currentCategory == category
                                val shape = when {
                                    categories.size == 1 -> ShapeDefaults.cardShape
                                    index == 0 -> ShapeDefaults.topListItemShape
                                    index == categories.lastIndex -> ShapeDefaults.bottomListItemShape
                                    else -> ShapeDefaults.middleListItemShape
                                }
                                Card(
                                    onClick = {
                                        when (category) {
                                            AjustesCategory.CLIENTES -> onNavigateToClientes?.invoke()
                                            AjustesCategory.CHECADOR -> onNavigateToChecador?.invoke()
                                            AjustesCategory.VENTAS -> onNavigateToVentas?.invoke()
                                            else -> {
                                                currentCategory = category
                                                coroutineScope.launch {
                                                    navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, category)
                                                }
                                            }
                                        }
                                    },
                                    shape = shape,
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        contentColor = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .background(
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.secondary
                                                    } else {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    },
                                                    shape = MaterialShapes.SoftBurst.toShape()
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(category.icon),
                                                contentDescription = null,
                                                tint = if (isSelected) {
                                                    MaterialTheme.colorScheme.onSecondary
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(category.titleRes),
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = stringResource(category.subtitleRes),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!isListAndDetailVisible) {
                                            Icon(
                                                painter = painterResource(Res.drawable.expand_more),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .rotate(-90f),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        detailPane = {
            val detailScrollBehavior = if (!isListAndDetailVisible) TopAppBarDefaults.enterAlwaysScrollBehavior() else null
            val isAguinaldosSelected = currentCategory == AjustesCategory.AGUINALDOS && deviceRole != DeviceRole.CHECKER_ONLY
            val activeAguinaldosViewModel = if (isAguinaldosSelected) {
                aguinaldosViewModel ?: koinViewModel()
            } else {
                null
            }
            AnimatedPane(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (detailScrollBehavior != null) Modifier.nestedScroll(detailScrollBehavior.nestedScrollConnection)
                            else Modifier
                        ),
                    topBar = {
                        if (!isListAndDetailVisible) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = stringResource(currentCategory.titleRes),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                },
                                navigationIcon = {
                                    IconButton(onClick = {
                                        coroutineScope.launch {
                                            navigator.navigateBack()
                                        }
                                    }) {
                                        Icon(
                                            painter = painterResource(Res.drawable.back),
                                            contentDescription = stringResource(Res.string.cancel)
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                                    titleContentColor = MaterialTheme.colorScheme.onBackground
                                ),
                                scrollBehavior = detailScrollBehavior
                            )
                        }
                    },
                    floatingActionButton = {
                        if (isAguinaldosSelected && activeAguinaldosViewModel != null) {
                            if (isCompact) {
                                ExtendedFloatingActionButton(
                                    onClick = { activeAguinaldosViewModel.openCreateDialog() },
                                    icon = { Icon(painter = painterResource(Res.drawable.add), contentDescription = null) },
                                    text = { Text(stringResource(Res.string.aguinaldo_new_button)) },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                LargeExtendedFloatingActionButton(
                                    onClick = { activeAguinaldosViewModel.openCreateDialog() },
                                    icon = { Icon(painter = painterResource(Res.drawable.add), contentDescription = null) },
                                    text = { Text(stringResource(Res.string.aguinaldo_new_button)) },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    val pullToRefreshState = rememberPullToRefreshState()
                    PullToRefreshBox(
                        state = pullToRefreshState,
                        isRefreshing = syncState == SyncStateEnum.SYNCING,
                        onRefresh = onSyncNow,
                        indicator = {
                            PullToRefreshDefaults.LoadingIndicator(
                                state = pullToRefreshState,
                                isRefreshing = syncState == SyncStateEnum.SYNCING,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        if (isAguinaldosSelected && activeAguinaldosViewModel != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = innerPadding.calculateBottomPadding())
                                    .padding(horizontal = if (isListAndDetailVisible) 24.dp else 16.dp)
                            ) {
                                AjustesDetailHeader(
                                    currentCategory = currentCategory,
                                    isListAndDetailVisible = isListAndDetailVisible
                                )
                                AguinaldosSection(
                                    viewModel = activeAguinaldosViewModel,
                                    isCompact = isCompact,
                                    onAddAguinaldoToTicket = onAddAguinaldoToTicket,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }
                        } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                                .verticalScroll(detailScrollState)
                                .padding(horizontal = if (isListAndDetailVisible) 24.dp else 16.dp)
                                .padding(bottom = if (isCompact) 64.dp else 32.dp)
                        ) {
                            AjustesDetailHeader(
                                currentCategory = currentCategory,
                                isListAndDetailVisible = isListAndDetailVisible
                            )

                            when (currentCategory) {
                                AjustesCategory.CLIENTES,
                                AjustesCategory.CHECADOR,
                                AjustesCategory.VENTAS,
                                AjustesCategory.AGUINALDOS -> {
                                    // Handled directly or in non-scrolling container above
                                }

                                AjustesCategory.GENERAL -> {
                                    GeneralSettingsSection(
                                        defaultScreen = defaultScreen,
                                        onDefaultScreenChange = onDefaultScreenChange,
                                        isChecadorDialog = isChecadorDialog,
                                        onIsChecadorDialogChange = onIsChecadorDialogChange,
                                        showExtraPricesChecador = showExtraPricesChecador,
                                        onShowExtraPricesChecadorChange = onShowExtraPricesChecadorChange,
                                        useCustomChecadorBackground = useCustomChecadorBackground,
                                        onUseCustomChecadorBackgroundChange = onUseCustomChecadorBackgroundChange,
                                        checadorBackgroundPath = checadorBackgroundPath,
                                        onChecadorBackgroundPathChange = onChecadorBackgroundPathChange,
                                        useProductTableInCatalog = useProductTableInCatalog,
                                        onUseProductTableInCatalogChange = onUseProductTableInCatalogChange,
                                        swapVentaLayoutOrder = swapVentaLayoutOrder,
                                        onSwapVentaLayoutOrderChange = onSwapVentaLayoutOrderChange,
                                        desktopTitleBarAtBottom = desktopTitleBarAtBottom,
                                        onDesktopTitleBarAtBottomChange = onDesktopTitleBarAtBottomChange,
                                        desktopWindowedMode = desktopWindowedMode,
                                        onDesktopWindowedModeChange = onDesktopWindowedModeChange,
                                        beepOnBarcodeScan = beepOnBarcodeScan,
                                        onBeepOnBarcodeScanChange = onBeepOnBarcodeScanChange
                                    )
                                }

                                AjustesCategory.APARIENCIA -> {
                                    AppearanceSettingsSection(
                                        useDynamicColor = useDynamicColor,
                                        onUseDynamicColorChange = onUseDynamicColorChange,
                                        seedColor = seedColor,
                                        onSeedColorChange = onSeedColorChange,
                                        isAmoled = isAmoled,
                                        onIsAmoledChange = onIsAmoledChange,
                                        darkModeConfig = darkModeConfig,
                                        onDarkModeConfigChange = onDarkModeConfigChange,
                                        lightModeStartMinutes = lightModeStartMinutes,
                                        onLightModeStartMinutesChange = onLightModeStartMinutesChange,
                                        darkModeStartMinutes = darkModeStartMinutes,
                                        onDarkModeStartMinutesChange = onDarkModeStartMinutesChange,
                                        paletteStyle = paletteStyle,
                                        onPaletteStyleChange = onPaletteStyleChange,
                                        colorContrast = colorContrast,
                                        onColorContrastChange = onColorContrastChange,
                                        appScale = appScale,
                                        onAppScaleChange = onAppScaleChange
                                    )
                                }

                                AjustesCategory.PRECIOS_MARGENES -> {
                                    PricingSettingsSection(
                                        defaultRetailMargin = defaultRetailMargin,
                                        onDefaultRetailMarginChange = onDefaultRetailMarginChange,
                                        defaultWholesaleMargin = defaultWholesaleMargin,
                                        onDefaultWholesaleMarginChange = onDefaultWholesaleMarginChange,
                                        defaultDeliveryMargin = defaultDeliveryMargin,
                                        onDefaultDeliveryMarginChange = onDefaultDeliveryMarginChange,
                                        roundRetailPrice = roundRetailPrice,
                                        onRoundRetailPriceChange = onRoundRetailPriceChange,
                                        roundWholesalePrice = roundWholesalePrice,
                                        onRoundWholesalePriceChange = onRoundWholesalePriceChange,
                                        roundDeliveryPrice = roundDeliveryPrice,
                                        onRoundDeliveryPriceChange = onRoundDeliveryPriceChange,
                                        roundTicketTotal = roundTicketTotal,
                                        onRoundTicketTotalChange = onRoundTicketTotalChange,
                                        disallowCardPaymentOnWholesale = disallowCardPaymentOnWholesale,
                                        onDisallowCardPaymentOnWholesaleChange = onDisallowCardPaymentOnWholesaleChange,
                                        prioritizeDeliveryPrice = prioritizeDeliveryPrice,
                                        onPrioritizeDeliveryPriceChange = onPrioritizeDeliveryPriceChange,
                                        autoWholesaleByQuantity = autoWholesaleByQuantity,
                                        onAutoWholesaleByQuantityChange = onAutoWholesaleByQuantityChange,
                                        autoWholesaleQuantityThreshold = autoWholesaleQuantityThreshold,
                                        onAutoWholesaleQuantityThresholdChange = onAutoWholesaleQuantityThresholdChange,
                                        autoWholesaleByTicketTotal = autoWholesaleByTicketTotal,
                                        onAutoWholesaleByTicketTotalChange = onAutoWholesaleByTicketTotalChange,
                                        autoWholesaleTicketTotalThreshold = autoWholesaleTicketTotalThreshold,
                                        onAutoWholesaleTicketTotalThresholdChange = onAutoWholesaleTicketTotalThresholdChange,
                                        autoLookupBarcodeProducts = autoLookupBarcodeProducts,
                                        onAutoLookupBarcodeProductsChange = onAutoLookupBarcodeProductsChange,
                                        geminiGroundingEnabled = geminiGroundingEnabled,
                                        onGeminiGroundingEnabledChange = onGeminiGroundingEnabledChange,
                                        geminiApiKey = geminiApiKey,
                                        onGeminiApiKeyChange = onGeminiApiKeyChange,
                                        googleSearchEngineId = googleSearchEngineId,
                                        onGoogleSearchEngineIdChange = onGoogleSearchEngineIdChange,
                                        googleSearchApiKey = googleSearchApiKey,
                                        onGoogleSearchApiKeyChange = onGoogleSearchApiKeyChange
                                    )
                                }

                                AjustesCategory.TICKET_IMPRESORA -> {
                                    TicketSettingsSection(
                                        settings = receiptSettings,
                                        onSettingsChange = onReceiptSettingsChange
                                    )
                                }

                                AjustesCategory.CAJEROS -> {
                                    CashierManagementSection(
                                        cashiers = cashiers,
                                        currentDeviceId = currentDeviceId,
                                        isSaving = isSavingCashier,
                                        isDeleting = isDeletingCashier,
                                        actionError = cashierActionError,
                                        actionSuccess = cashierActionSuccess,
                                        onSaveCashier = onSaveCashier,
                                        onDeleteCashier = onDeleteCashier,
                                        onClearMessage = onClearCashierActionMessage
                                    )
                                }

                                AjustesCategory.SINCRONIZACION -> {
                                    SyncSettingsSection(
                                        supabaseUrl = supabaseUrl,
                                        supabaseKey = supabaseKey,
                                        syncState = syncState,
                                        isTestingConnection = isTestingConnection,
                                        connectionTestResult = connectionTestResult,
                                        autoSyncEnabled = autoSyncEnabled,
                                        onAutoSyncEnabledChange = onAutoSyncEnabledChange,
                                        onTestAndSaveSupabaseConnection = onTestAndSaveSupabaseConnection,
                                        onSyncNow = onSyncNow,
                                        onForceFullSync = onForceFullSync,
                                        lastSyncTimestamp = lastSyncTimestamp,
                                        syncMessage = syncMessage,
                                        remoteAuditLogs = remoteAuditLogs,
                                        isLoadingAuditLogs = isLoadingAuditLogs,
                                        auditLogsError = auditLogsError,
                                        onFetchRemoteAuditLogs = onFetchRemoteAuditLogs,
                                        deviceRole = deviceRole,
                                        onDeviceRoleChange = onDeviceRoleChange,
                                        terminalPrefix = terminalPrefix,
                                        onTerminalPrefixChange = onTerminalPrefixChange
                                    )
                                }

                                AjustesCategory.COPIA_SEGURIDAD -> {
                                    BackupSettingsSection(
                                        autoBackupEnabled = autoBackupEnabled,
                                        onAutoBackupEnabledChange = onAutoBackupEnabledChange,
                                        backupDirectoryPath = backupDirectoryPath,
                                        lastBackupTimestamp = lastBackupTimestamp,
                                        isBackingUp = isBackingUp,
                                        backupMessage = backupMessage,
                                        onPerformManualBackup = onPerformManualBackup,
                                        onDismissBackupMessage = onDismissBackupMessage,
                                        onBackupDirectoryPathChange = onBackupDirectoryPathChange,
                                        onResetBackupDirectoryPath = onResetBackupDirectoryPath,
                                        isRestoring = isRestoring,
                                        restoreMessage = restoreMessage,
                                        availableBackups = availableBackups,
                                        isLoadingBackups = isLoadingBackups,
                                        onRestoreBackup = onRestoreBackup,
                                        onDismissRestoreMessage = onDismissRestoreMessage,
                                        onRefreshBackups = onRefreshBackups
                                    )
                                }

                                AjustesCategory.SISTEMA_ACERCA_DE -> {
                                    AboutSettingsSection(
                                        currentVersion = currentVersion,
                                        isCheckingUpdates = isCheckingUpdates,
                                        updateCheckResult = updateCheckResult,
                                        downloadState = downloadState,
                                        onCheckForUpdates = onCheckForUpdates,
                                        onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                                        onDismissUpdateResult = onDismissUpdateResult,
                                        repository = repository,
                                        isResettingApp = isResettingApp,
                                        resetAppError = resetAppError,
                                        resetAppSuccess = resetAppSuccess,
                                        onResetApp = onResetApp
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun AjustesDetailHeader(
    currentCategory: AjustesCategory,
    isListAndDetailVisible: Boolean
) {
    if (isListAndDetailVisible) {
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.shapes.small
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(currentCategory.icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = stringResource(currentCategory.titleRes),
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(currentCategory.subtitleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Spacer(modifier = Modifier.height(8.dp))
    }
}
