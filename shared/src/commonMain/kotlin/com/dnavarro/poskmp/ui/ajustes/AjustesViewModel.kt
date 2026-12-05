package com.dnavarro.poskmp.ui.ajustes

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.backup.BackupFileInfo
import com.dnavarro.poskmp.data.backup.BackupRepository
import com.dnavarro.poskmp.data.source.remote.dto.RemoteAuditLogDto
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.updater.ReleaseAsset
import com.dnavarro.poskmp.data.updater.UpdateCheckResult
import com.dnavarro.poskmp.data.updater.UpdateDownloadState
import com.dnavarro.poskmp.data.updater.UpdateRepository
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.model.ReceiptSettings
import com.dnavarro.poskmp.domain.usecase.DeleteCashierUseCase
import com.dnavarro.poskmp.domain.usecase.GetCashiersUseCase
import com.dnavarro.poskmp.domain.usecase.ResetAppToFactoryDefaultsUseCase
import com.dnavarro.poskmp.domain.usecase.SaveCashierUseCase
import com.dnavarro.poskmp.theme.DarkModeConfig
import com.dnavarro.poskmp.ui.Screen
import com.dnavarro.poskmp.util.getRenderApiInfo
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class UpdateInternalState(
    val isCheckingUpdates: Boolean = false,
    val updateCheckResult: UpdateCheckResult? = null,
    val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val isTestingConnection: Boolean = false,
    val connectionTestResult: String? = null,
    val syncMessage: String? = null,
    val isBackingUp: Boolean = false,
    val backupMessage: String? = null,
    val isRestoring: Boolean = false,
    val restoreMessage: String? = null,
    val availableBackups: List<BackupFileInfo> = emptyList(),
    val isLoadingBackups: Boolean = false,
    val isSavingCashier: Boolean = false,
    val isDeletingCashier: Boolean = false,
    val cashierActionError: String? = null,
    val cashierActionSuccess: String? = null,
    val isResettingApp: Boolean = false,
    val resetAppError: String? = null,
    val resetAppSuccess: String? = null,
    val remoteAuditLogs: List<RemoteAuditLogDto> = emptyList(),
    val isLoadingAuditLogs: Boolean = false,
    val auditLogsError: String? = null
)

private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
private data class Tuple7<A, B, C, D, E, F, G>(val a: A, val b: B, val c: C, val d: D, val e: E, val f: F, val g: G)
private data class GeneralBehaviorState(
    val defaultScreen: Screen,
    val isChecadorDialog: Boolean,
    val showExtraPricesChecador: Boolean,
    val useCustomChecadorBackground: Boolean,
    val checadorBackgroundPath: String,
    val useProductTableInCatalog: Boolean,
    val swapVentaLayoutOrder: Boolean,
    val desktopTitleBarAtBottom: Boolean,
    val desktopWindowedMode: Boolean,
    val beepOnBarcodeScan: Boolean
)

/**
 * ViewModel for Settings screen according to Google UI Layer architecture.
 */
class AjustesViewModel(
    private val repository: SettingsRepository,
    private val updateRepository: UpdateRepository,
    private val syncRepository: SyncRepository,
    private val backupRepository: BackupRepository,
    getCashiersUseCase: GetCashiersUseCase,
    private val saveCashierUseCase: SaveCashierUseCase,
    private val deleteCashierUseCase: DeleteCashierUseCase,
    private val resetAppToFactoryDefaultsUseCase: ResetAppToFactoryDefaultsUseCase
) : ViewModel() {

    private val _updateState = MutableStateFlow(UpdateInternalState())
    private val _renderApiFlow = MutableStateFlow(getRenderApiInfo())

    private val _themeFlow = combine(
        combine(
            repository.useDynamicColorFlow,
            repository.seedColorFlow,
            repository.isAmoledFlow
        ) { useDynamicColor, seedColor, isAmoled ->
            Triple(useDynamicColor, seedColor, isAmoled)
        },
        combine(
            repository.darkModeConfigFlow,
            repository.appScaleFlow,
            repository.paletteStyleFlow
        ) { darkModeConfig, appScale, paletteStyle ->
            Triple(darkModeConfig, appScale, paletteStyle)
        },
        combine(
            repository.lightModeStartMinutesFlow,
            repository.darkModeStartMinutesFlow,
            repository.colorContrastFlow
        ) { lightStart, darkStart, colorContrast ->
            Triple(lightStart, darkStart, colorContrast)
        }
    ) { (useDynamicColor, seedColor, isAmoled), (darkModeConfig, appScale, paletteStyle), (lightStart, darkStart, colorContrast) ->
        AjustesUiState(
            useDynamicColor = useDynamicColor,
            seedColor = seedColor,
            isAmoled = isAmoled,
            darkModeConfig = darkModeConfig,
            lightModeStartMinutes = lightStart,
            darkModeStartMinutes = darkStart,
            appScale = appScale,
            paletteStyle = paletteStyle,
            colorContrast = colorContrast
        )
    }

    private data class AiAndSearchState(
        val geminiGroundingEnabled: Boolean,
        val geminiApiKey: String,
        val googleSearchEngineId: String,
        val googleSearchApiKey: String
    )

    private data class BehaviorPricingState(
        val defaultRetailMargin: Double = 0.0,
        val defaultWholesaleMargin: Double = 0.0,
        val defaultDeliveryMargin: Double = 0.0,
        val roundRetailPrice: Boolean = false,
        val roundWholesalePrice: Boolean = false,
        val roundDeliveryPrice: Boolean = false,
        val roundTicketTotal: Boolean = false,
        val disallowCardPaymentOnWholesale: Boolean = false,
        val prioritizeDeliveryPrice: Boolean = false,
        val autoWholesaleByQuantity: Boolean = false,
        val autoWholesaleQuantityThreshold: Int = 3,
        val autoWholesaleByTicketTotal: Boolean = false,
        val autoWholesaleTicketTotalThreshold: Double = 0.0,
        val autoLookupBarcodeProducts: Boolean = true,
        val geminiGroundingEnabled: Boolean = false,
        val geminiApiKey: String = "",
        val googleSearchEngineId: String = "",
        val googleSearchApiKey: String = ""
    )

    private val _behaviorFlow = combine(
        combine(
            combine(
                repository.defaultScreenFlow,
                repository.isChecadorDialogFlow,
                repository.showExtraPricesChecadorFlow,
                repository.desktopTitleBarAtBottomFlow,
                repository.desktopWindowedModeFlow
            ) { defaultScreen, isChecadorDialog, showExtraPricesChecador, desktopTitleBarAtBottom, desktopWindowedMode ->
                Tuple5(
                    defaultScreen,
                    isChecadorDialog,
                    showExtraPricesChecador,
                    desktopTitleBarAtBottom,
                    desktopWindowedMode
                )
            },
            combine(
                repository.useCustomChecadorBackgroundFlow,
                repository.checadorBackgroundPathFlow,
                repository.useProductTableInCatalogFlow,
                repository.swapVentaLayoutOrderFlow,
                repository.beepOnBarcodeScanFlow
            ) { useCustomChecadorBackground, checadorBackgroundPath, useProductTableInCatalog, swapVentaLayoutOrder, beepOnBarcodeScan ->
                Tuple5(
                    useCustomChecadorBackground,
                    checadorBackgroundPath,
                    useProductTableInCatalog,
                    swapVentaLayoutOrder,
                    beepOnBarcodeScan
                )
            }
        ) { (defaultScreen, isChecadorDialog, showExtraPricesChecador, desktopTitleBarAtBottom, desktopWindowedMode),
            (useCustomChecadorBackground, checadorBackgroundPath, useProductTableInCatalog, swapVentaLayoutOrder, beepOnBarcodeScan) ->
            GeneralBehaviorState(
                defaultScreen = defaultScreen,
                isChecadorDialog = isChecadorDialog,
                showExtraPricesChecador = showExtraPricesChecador,
                useCustomChecadorBackground = useCustomChecadorBackground,
                checadorBackgroundPath = checadorBackgroundPath,
                useProductTableInCatalog = useProductTableInCatalog,
                swapVentaLayoutOrder = swapVentaLayoutOrder,
                desktopTitleBarAtBottom = desktopTitleBarAtBottom,
                desktopWindowedMode = desktopWindowedMode,
                beepOnBarcodeScan = beepOnBarcodeScan
            )
        },
        combine(
            combine(
                repository.defaultRetailMarginFlow,
                repository.defaultWholesaleMarginFlow,
                repository.defaultDeliveryMarginFlow,
                repository.roundRetailPriceFlow
            ) { defaultRetailMargin, defaultWholesaleMargin, defaultDeliveryMargin, roundRetailPrice ->
                Tuple4(
                    defaultRetailMargin,
                    defaultWholesaleMargin,
                    defaultDeliveryMargin,
                    roundRetailPrice
                )
            },
            combine(
                repository.roundWholesalePriceFlow,
                repository.roundDeliveryPriceFlow,
                repository.roundTicketTotalFlow,
                repository.disallowCardPaymentOnWholesaleFlow,
                repository.prioritizeDeliveryPriceFlow
            ) { roundWholesalePrice, roundDeliveryPrice, roundTicketTotal, disallowCardPaymentOnWholesale, prioritizeDeliveryPrice ->
                Tuple5(
                    roundWholesalePrice,
                    roundDeliveryPrice,
                    roundTicketTotal,
                    disallowCardPaymentOnWholesale,
                    prioritizeDeliveryPrice
                )
            },
            combine(
                combine(
                    repository.autoWholesaleByQuantityFlow,
                    repository.autoWholesaleQuantityThresholdFlow,
                    repository.autoWholesaleByTicketTotalFlow,
                    repository.autoWholesaleTicketTotalThresholdFlow,
                    repository.autoLookupBarcodeProductsFlow
                ) { autoWholesaleByQuantity, autoWholesaleQuantityThreshold, autoWholesaleByTicketTotal, autoWholesaleTicketTotalThreshold, autoLookupBarcodeProducts ->
                    Tuple5(
                        autoWholesaleByQuantity,
                        autoWholesaleQuantityThreshold,
                        autoWholesaleByTicketTotal,
                        autoWholesaleTicketTotalThreshold,
                        autoLookupBarcodeProducts
                    )
                },
                combine(
                    repository.geminiGroundingEnabledFlow,
                    repository.geminiApiKeyFlow,
                    repository.googleSearchEngineIdFlow,
                    repository.googleSearchApiKeyFlow
                ) { geminiGroundingEnabled, geminiApiKey, googleSearchEngineId, googleSearchApiKey ->
                    AiAndSearchState(
                        geminiGroundingEnabled,
                        geminiApiKey,
                        googleSearchEngineId,
                        googleSearchApiKey
                    )
                }
            ) { autoWholesaleTuple, aiState ->
                Pair(autoWholesaleTuple, aiState)
            }
        ) { (defaultRetailMargin, defaultWholesaleMargin, defaultDeliveryMargin, roundRetailPrice),
            (roundWholesalePrice, roundDeliveryPrice, roundTicketTotal, disallowCardPaymentOnWholesale, prioritizeDeliveryPrice),
            (autoWholesaleTuple, aiState) ->
            BehaviorPricingState(
                defaultRetailMargin = defaultRetailMargin,
                defaultWholesaleMargin = defaultWholesaleMargin,
                defaultDeliveryMargin = defaultDeliveryMargin,
                roundRetailPrice = roundRetailPrice,
                roundWholesalePrice = roundWholesalePrice,
                roundDeliveryPrice = roundDeliveryPrice,
                roundTicketTotal = roundTicketTotal,
                disallowCardPaymentOnWholesale = disallowCardPaymentOnWholesale,
                prioritizeDeliveryPrice = prioritizeDeliveryPrice,
                autoWholesaleByQuantity = autoWholesaleTuple.a,
                autoWholesaleQuantityThreshold = autoWholesaleTuple.b,
                autoWholesaleByTicketTotal = autoWholesaleTuple.c,
                autoWholesaleTicketTotalThreshold = autoWholesaleTuple.d,
                autoLookupBarcodeProducts = autoWholesaleTuple.e,
                geminiGroundingEnabled = aiState.geminiGroundingEnabled,
                geminiApiKey = aiState.geminiApiKey,
                googleSearchEngineId = aiState.googleSearchEngineId,
                googleSearchApiKey = aiState.googleSearchApiKey
            )
        },
        combine(
            combine(
                repository.supabaseUrlFlow,
                repository.supabaseKeyFlow,
                repository.lastSyncTimestampFlow,
                repository.autoSyncEnabledFlow
            ) { supabaseUrl, supabaseKey, lastSyncTimestamp, autoSyncEnabled ->
                Tuple4(supabaseUrl, supabaseKey, lastSyncTimestamp, autoSyncEnabled)
            },
            combine(
                repository.autoBackupEnabledFlow,
                repository.lastBackupTimestampFlow,
                backupRepository.backupDirectoryPathFlow
            ) { autoBackupEnabled, lastBackupTimestamp, backupDirectoryPath ->
                Triple(autoBackupEnabled, lastBackupTimestamp, backupDirectoryPath)
            }
        ) { (supabaseUrl, supabaseKey, lastSyncTimestamp, autoSyncEnabled), (autoBackupEnabled, lastBackupTimestamp, backupDirectoryPath) ->
            Tuple7(
                supabaseUrl,
                supabaseKey,
                lastSyncTimestamp,
                autoSyncEnabled,
                autoBackupEnabled,
                lastBackupTimestamp,
                backupDirectoryPath
            )
        }
    ) { generalBehaviorState,
        pricingState,
        (supabaseUrl, supabaseKey, lastSyncTimestamp, autoSyncEnabled, autoBackupEnabled, lastBackupTimestamp, backupDirectoryPath) ->
        AjustesUiState(
            defaultScreen = generalBehaviorState.defaultScreen,
            isChecadorDialog = generalBehaviorState.isChecadorDialog,
            showExtraPricesChecador = generalBehaviorState.showExtraPricesChecador,
            useCustomChecadorBackground = generalBehaviorState.useCustomChecadorBackground,
            checadorBackgroundPath = generalBehaviorState.checadorBackgroundPath,
            useProductTableInCatalog = generalBehaviorState.useProductTableInCatalog,
            swapVentaLayoutOrder = generalBehaviorState.swapVentaLayoutOrder,
            desktopTitleBarAtBottom = generalBehaviorState.desktopTitleBarAtBottom,
            desktopWindowedMode = generalBehaviorState.desktopWindowedMode,
            beepOnBarcodeScan = generalBehaviorState.beepOnBarcodeScan,
            defaultRetailMargin = pricingState.defaultRetailMargin,
            defaultWholesaleMargin = pricingState.defaultWholesaleMargin,
            defaultDeliveryMargin = pricingState.defaultDeliveryMargin,
            roundRetailPrice = pricingState.roundRetailPrice,
            roundWholesalePrice = pricingState.roundWholesalePrice,
            roundDeliveryPrice = pricingState.roundDeliveryPrice,
            roundTicketTotal = pricingState.roundTicketTotal,
            disallowCardPaymentOnWholesale = pricingState.disallowCardPaymentOnWholesale,
            prioritizeDeliveryPrice = pricingState.prioritizeDeliveryPrice,
            autoWholesaleByQuantity = pricingState.autoWholesaleByQuantity,
            autoWholesaleQuantityThreshold = pricingState.autoWholesaleQuantityThreshold,
            autoWholesaleByTicketTotal = pricingState.autoWholesaleByTicketTotal,
            autoWholesaleTicketTotalThreshold = pricingState.autoWholesaleTicketTotalThreshold,
            autoLookupBarcodeProducts = pricingState.autoLookupBarcodeProducts,
            geminiGroundingEnabled = pricingState.geminiGroundingEnabled,
            geminiApiKey = pricingState.geminiApiKey,
            googleSearchEngineId = pricingState.googleSearchEngineId,
            googleSearchApiKey = pricingState.googleSearchApiKey,
            supabaseUrl = supabaseUrl,
            supabaseKey = supabaseKey,
            lastSyncTimestamp = lastSyncTimestamp,
            autoSyncEnabled = autoSyncEnabled,
            autoBackupEnabled = autoBackupEnabled,
            lastBackupTimestamp = lastBackupTimestamp,
            backupDirectoryPath = backupDirectoryPath
        )
    }

    private val _receiptFlow = repository.receiptSettingsFlow

    init {
        viewModelScope.launch {
            try {
                repository.getOrCreateDeviceId()
            } catch (_: Exception) {
            }
        }
        loadAvailableBackups()
    }

    private data class DeviceTerminalState(
        val role: DeviceRole = DeviceRole.ADMIN,
        val terminalPrefix: String = "",
        val deviceId: String = ""
    )

    private val _deviceTerminalFlow = combine(
        repository.deviceRoleFlow,
        repository.terminalPrefixFlow,
        repository.deviceIdFlow
    ) { role, prefix, deviceId ->
        DeviceTerminalState(role, prefix, deviceId)
    }

    private val _baseUiState = combine(
        _themeFlow,
        _behaviorFlow,
        _receiptFlow,
        _deviceTerminalFlow
    ) { themeState, behaviorState, receiptSettings, deviceTerminal ->
        themeState.copy(
            deviceRole = deviceTerminal.role,
            terminalPrefix = deviceTerminal.terminalPrefix,
            currentDeviceId = deviceTerminal.deviceId,
            defaultScreen = behaviorState.defaultScreen,
            isChecadorDialog = behaviorState.isChecadorDialog,
            showExtraPricesChecador = behaviorState.showExtraPricesChecador,
            useCustomChecadorBackground = behaviorState.useCustomChecadorBackground,
            checadorBackgroundPath = behaviorState.checadorBackgroundPath,
            useProductTableInCatalog = behaviorState.useProductTableInCatalog,
            swapVentaLayoutOrder = behaviorState.swapVentaLayoutOrder,
            desktopTitleBarAtBottom = behaviorState.desktopTitleBarAtBottom,
            desktopWindowedMode = behaviorState.desktopWindowedMode,
            beepOnBarcodeScan = behaviorState.beepOnBarcodeScan,
            defaultRetailMargin = behaviorState.defaultRetailMargin,
            defaultWholesaleMargin = behaviorState.defaultWholesaleMargin,
            defaultDeliveryMargin = behaviorState.defaultDeliveryMargin,
            roundRetailPrice = behaviorState.roundRetailPrice,
            roundWholesalePrice = behaviorState.roundWholesalePrice,
            roundDeliveryPrice = behaviorState.roundDeliveryPrice,
            roundTicketTotal = behaviorState.roundTicketTotal,
            disallowCardPaymentOnWholesale = behaviorState.disallowCardPaymentOnWholesale,
            prioritizeDeliveryPrice = behaviorState.prioritizeDeliveryPrice,
            autoWholesaleByQuantity = behaviorState.autoWholesaleByQuantity,
            autoWholesaleQuantityThreshold = behaviorState.autoWholesaleQuantityThreshold,
            autoWholesaleByTicketTotal = behaviorState.autoWholesaleByTicketTotal,
            autoWholesaleTicketTotalThreshold = behaviorState.autoWholesaleTicketTotalThreshold,
            autoLookupBarcodeProducts = behaviorState.autoLookupBarcodeProducts,
            geminiGroundingEnabled = behaviorState.geminiGroundingEnabled,
            geminiApiKey = behaviorState.geminiApiKey,
            googleSearchEngineId = behaviorState.googleSearchEngineId,
            googleSearchApiKey = behaviorState.googleSearchApiKey,
            supabaseUrl = behaviorState.supabaseUrl,
            supabaseKey = behaviorState.supabaseKey,
            lastSyncTimestamp = behaviorState.lastSyncTimestamp,
            autoSyncEnabled = behaviorState.autoSyncEnabled,
            autoBackupEnabled = behaviorState.autoBackupEnabled,
            lastBackupTimestamp = behaviorState.lastBackupTimestamp,
            backupDirectoryPath = behaviorState.backupDirectoryPath,
            receiptSettings = receiptSettings
        )
    }

    val appRootState: StateFlow<AppRootState> = combine(
        _themeFlow,
        repository.deviceRoleFlow,
        repository.defaultScreenFlow,
        combine(
            repository.isChecadorDialogFlow,
            repository.showExtraPricesChecadorFlow,
            repository.desktopTitleBarAtBottomFlow
        ) { isChecadorDialog, showExtraPricesChecador, desktopTitleBarAtBottom ->
            Triple(isChecadorDialog, showExtraPricesChecador, desktopTitleBarAtBottom)
        }
    ) { themeState, deviceRole, defaultScreen, (isChecadorDialog, showExtraPricesChecador, desktopTitleBarAtBottom) ->
        AppRootState(
            deviceRole = deviceRole,
            useDynamicColor = themeState.useDynamicColor,
            seedColor = themeState.seedColor,
            isAmoled = themeState.isAmoled,
            darkModeConfig = themeState.darkModeConfig,
            lightModeStartMinutes = themeState.lightModeStartMinutes,
            darkModeStartMinutes = themeState.darkModeStartMinutes,
            paletteStyle = themeState.paletteStyle,
            colorContrast = themeState.colorContrast,
            appScale = themeState.appScale,
            defaultScreen = defaultScreen,
            isChecadorDialog = isChecadorDialog,
            showExtraPricesChecador = showExtraPricesChecador,
            desktopTitleBarAtBottom = desktopTitleBarAtBottom
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppRootState()
    )

    val uiState: StateFlow<AjustesUiState> = combine(
        _baseUiState,
        _updateState,
        syncRepository.syncState,
        getCashiersUseCase(),
        _renderApiFlow
    ) { baseState, updateState, syncState, cashiers, _ ->
        baseState.copy(
            syncState = syncState,
            currentVersion = updateRepository.getCurrentVersion(),
            isCheckingUpdates = updateState.isCheckingUpdates,
            updateCheckResult = updateState.updateCheckResult,
            downloadState = updateState.downloadState,
            isTestingConnection = updateState.isTestingConnection,
            connectionTestResult = updateState.connectionTestResult,
            syncMessage = updateState.syncMessage,
            isBackingUp = updateState.isBackingUp,
            backupMessage = updateState.backupMessage,
            isRestoring = updateState.isRestoring,
            restoreMessage = updateState.restoreMessage,
            availableBackups = updateState.availableBackups,
            isLoadingBackups = updateState.isLoadingBackups,
            cashiers = cashiers,
            isSavingCashier = updateState.isSavingCashier,
            isDeletingCashier = updateState.isDeletingCashier,
            cashierActionError = updateState.cashierActionError,
            cashierActionSuccess = updateState.cashierActionSuccess,
            isResettingApp = updateState.isResettingApp,
            resetAppError = updateState.resetAppError,
            resetAppSuccess = updateState.resetAppSuccess,
            remoteAuditLogs = updateState.remoteAuditLogs,
            isLoadingAuditLogs = updateState.isLoadingAuditLogs,
            auditLogsError = updateState.auditLogsError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AjustesUiState(
            currentVersion = updateRepository.getCurrentVersion(),
            backupDirectoryPath = backupRepository.getDefaultBackupDirectoryPath()
        )
    )

    fun setDeviceRole(role: DeviceRole) {
        viewModelScope.launch {
            repository.setDeviceRole(role)
        }
    }

    fun setTerminalPrefix(prefix: String) {
        viewModelScope.launch {
            repository.setTerminalPrefix(prefix)
        }
    }

    fun setUseDynamicColor(useDynamic: Boolean) {
        viewModelScope.launch {
            repository.setUseDynamicColor(useDynamic)
        }
    }

    fun setSeedColor(color: Color) {
        viewModelScope.launch {
            repository.setSeedColor(color)
        }
    }

    fun setIsAmoled(isAmoled: Boolean) {
        viewModelScope.launch {
            repository.setIsAmoled(isAmoled)
        }
    }

    fun setDarkModeConfig(config: DarkModeConfig) {
        viewModelScope.launch {
            repository.setDarkModeConfig(config)
        }
    }

    fun setLightModeStartMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setLightModeStartMinutes(minutes)
        }
    }

    fun setDarkModeStartMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setDarkModeStartMinutes(minutes)
        }
    }

    fun setPaletteStyle(style: PaletteStyle) {
        viewModelScope.launch {
            repository.setPaletteStyle(style)
        }
    }

    fun setColorContrast(contrast: Contrast) {
        viewModelScope.launch {
            repository.setColorContrast(contrast)
        }
    }

    fun setAppScale(scale: Float) {
        viewModelScope.launch {
            repository.setAppScale(scale)
        }
    }

    fun setDefaultScreen(screen: Screen) {
        viewModelScope.launch {
            repository.setDefaultScreen(screen)
        }
    }

    fun setIsChecadorDialog(isDialog: Boolean) {
        viewModelScope.launch {
            repository.setIsChecadorDialog(isDialog)
        }
    }

    fun setShowExtraPricesChecador(show: Boolean) {
        viewModelScope.launch {
            repository.setShowExtraPricesChecador(show)
        }
    }

    fun setUseCustomChecadorBackground(enabled: Boolean) {
        viewModelScope.launch {
            repository.setUseCustomChecadorBackground(enabled)
        }
    }

    fun setChecadorBackgroundPath(path: String) {
        viewModelScope.launch {
            repository.setChecadorBackgroundPath(path)
        }
    }

    fun setUseProductTableInCatalog(enabled: Boolean) {
        viewModelScope.launch {
            repository.setUseProductTableInCatalog(enabled)
        }
    }

    fun setSwapVentaLayoutOrder(swap: Boolean) {
        viewModelScope.launch {
            repository.setSwapVentaLayoutOrder(swap)
        }
    }

    fun setDesktopTitleBarAtBottom(atBottom: Boolean) {
        viewModelScope.launch {
            repository.setDesktopTitleBarAtBottom(atBottom)
        }
    }

    fun setDesktopWindowedMode(windowed: Boolean) {
        viewModelScope.launch {
            repository.setDesktopWindowedMode(windowed)
        }
    }

    fun setBeepOnBarcodeScan(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBeepOnBarcodeScan(enabled)
        }
    }

    fun setDefaultRetailMargin(margin: Double) {
        viewModelScope.launch {
            repository.setDefaultRetailMargin(margin)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setDefaultWholesaleMargin(margin: Double) {
        viewModelScope.launch {
            repository.setDefaultWholesaleMargin(margin)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setDefaultDeliveryMargin(margin: Double) {
        viewModelScope.launch {
            repository.setDefaultDeliveryMargin(margin)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setRoundRetailPrice(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRoundRetailPrice(enabled)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setRoundWholesalePrice(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRoundWholesalePrice(enabled)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setRoundDeliveryPrice(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRoundDeliveryPrice(enabled)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setRoundTicketTotal(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRoundTicketTotal(enabled)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setDisallowCardPaymentOnWholesale(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDisallowCardPaymentOnWholesale(enabled)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun setPrioritizeDeliveryPrice(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPrioritizeDeliveryPrice(enabled)
        }
    }

    fun setAutoWholesaleByQuantity(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoWholesaleByQuantity(enabled)
        }
    }

    fun setAutoWholesaleQuantityThreshold(threshold: Int) {
        viewModelScope.launch {
            repository.setAutoWholesaleQuantityThreshold(threshold)
        }
    }

    fun setAutoWholesaleByTicketTotal(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoWholesaleByTicketTotal(enabled)
        }
    }

    fun setAutoWholesaleTicketTotalThreshold(threshold: Double) {
        viewModelScope.launch {
            repository.setAutoWholesaleTicketTotalThreshold(threshold)
        }
    }

    fun setAutoLookupBarcodeProducts(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoLookupBarcodeProducts(enabled)
        }
    }

    fun setGeminiGroundingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setGeminiGroundingEnabled(enabled)
        }
    }

    fun setGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.setGeminiApiKey(apiKey)
        }
    }

    fun setGoogleSearchEngineId(engineId: String) {
        viewModelScope.launch {
            repository.setGoogleSearchEngineId(engineId)
        }
    }

    fun setGoogleSearchApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.setGoogleSearchApiKey(apiKey)
        }
    }

    fun checkForUpdates() {
        if (_updateState.value.isCheckingUpdates) return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isCheckingUpdates = true,
                updateCheckResult = null,
                downloadState = UpdateDownloadState.Idle
            )
            val result = updateRepository.checkForUpdates()
            _updateState.value = _updateState.value.copy(
                isCheckingUpdates = false,
                updateCheckResult = result
            )
        }
    }

    fun downloadAndInstallUpdate(asset: ReleaseAsset) {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                downloadState = UpdateDownloadState.Downloading(
                    progress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = asset.sizeBytes
                )
            )

            val result = updateRepository.downloadAndInstall(
                asset = asset,
                onProgress = { progress, downloaded, total ->
                    _updateState.value = _updateState.value.copy(
                        downloadState = UpdateDownloadState.Downloading(
                            progress = progress,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    )
                }
            )

            if (result.isSuccess) {
                _updateState.value = _updateState.value.copy(
                    downloadState = UpdateDownloadState.Installing
                )
            } else {
                _updateState.value = _updateState.value.copy(
                    downloadState = UpdateDownloadState.Error(
                        result.exceptionOrNull()?.message ?: "Error al descargar la actualización"
                    )
                )
            }
        }
    }

    fun dismissUpdateResult() {
        _updateState.value = _updateState.value.copy(
            updateCheckResult = null,
            downloadState = UpdateDownloadState.Idle
        )
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoSyncEnabled(enabled)
        }
    }

    fun setReceiptSettings(settings: ReceiptSettings) {
        viewModelScope.launch {
            repository.setReceiptSettings(settings)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun testAndSaveConnection(url: String, key: String) {
        viewModelScope.launch {
            val cleanUrl = url.trim()
            val cleanKey = key.trim()
            repository.setSupabaseUrl(cleanUrl)
            repository.setSupabaseKey(cleanKey)

            if (cleanUrl.isBlank() || cleanKey.isBlank()) {
                _updateState.value = _updateState.value.copy(
                    connectionTestResult = "Ingresa la URL y la API Key",
                    isTestingConnection = false
                )
                return@launch
            }

            _updateState.value = _updateState.value.copy(
                isTestingConnection = true,
                connectionTestResult = null
            )

            val result = syncRepository.testConnection(cleanUrl, cleanKey)
            _updateState.value = _updateState.value.copy(
                isTestingConnection = false,
                connectionTestResult = if (result.isSuccess) {
                    "SUCCESS"
                } else {
                    result.exceptionOrNull()?.message ?: "Error al conectar"
                }
            )
        }
    }

    fun syncNow(forceFullSync: Boolean = false) {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(syncMessage = null)
            val result = syncRepository.syncAll(forceFullSync = forceFullSync, isManual = true)
            if (result.isSuccess) {
                val report = result.getOrNull()
                if (report?.isThrottled == true) {
                    _updateState.value = _updateState.value.copy(
                        syncMessage = "SYNC_COOLDOWN:${report.message}"
                    )
                } else {
                    _updateState.value = _updateState.value.copy(
                        syncMessage = "SYNC_SUCCESS:${report?.itemsPushed ?: 0}:${report?.itemsPulled ?: 0}"
                    )
                }
            } else {
                _updateState.value = _updateState.value.copy(
                    syncMessage = "SYNC_ERROR:${result.exceptionOrNull()?.message ?: "Error"}"
                )
            }
        }
    }

    fun fetchRemoteAuditLogs(limit: Int = 100) {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isLoadingAuditLogs = true,
                auditLogsError = null
            )
            val result = syncRepository.getRemoteAuditLogs(limit)
            if (result.isSuccess) {
                _updateState.value = _updateState.value.copy(
                    isLoadingAuditLogs = false,
                    remoteAuditLogs = result.getOrDefault(emptyList()),
                    auditLogsError = null
                )
            } else {
                _updateState.value = _updateState.value.copy(
                    isLoadingAuditLogs = false,
                    auditLogsError = result.exceptionOrNull()?.message
                        ?: "Error al cargar bitácora del servidor"
                )
            }
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoBackupEnabled(enabled)
        }
    }

    fun performManualBackup() {
        if (_updateState.value.isBackingUp) return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isBackingUp = true,
                backupMessage = null
            )
            val result = backupRepository.performBackup()
            if (result.isSuccess) {
                val path = result.getOrNull() ?: ""
                _updateState.value = _updateState.value.copy(
                    isBackingUp = false,
                    backupMessage = "BACKUP_SUCCESS:$path"
                )
                loadAvailableBackups()
            } else {
                val error = result.exceptionOrNull()?.message ?: "Error desconocido"
                _updateState.value = _updateState.value.copy(
                    isBackingUp = false,
                    backupMessage = "BACKUP_ERROR:$error"
                )
            }
        }
    }

    fun dismissBackupMessage() {
        _updateState.value = _updateState.value.copy(backupMessage = null)
    }

    fun setBackupDirectoryPath(path: String) {
        viewModelScope.launch {
            backupRepository.setBackupDirectoryPath(path)
            loadAvailableBackups()
        }
    }

    fun resetBackupDirectoryPathToDefault() {
        viewModelScope.launch {
            backupRepository.resetBackupDirectoryPathToDefault()
            loadAvailableBackups()
        }
    }

    fun loadAvailableBackups() {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(isLoadingBackups = true)
            val backups = backupRepository.getAvailableBackups()
            _updateState.value = _updateState.value.copy(
                availableBackups = backups,
                isLoadingBackups = false
            )
        }
    }

    fun restoreBackup(filePath: String) {
        if (_updateState.value.isRestoring || _updateState.value.isBackingUp) return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isRestoring = true,
                restoreMessage = null
            )
            val result = backupRepository.restoreBackup(filePath)
            if (result.isSuccess) {
                _updateState.value = _updateState.value.copy(
                    isRestoring = false,
                    restoreMessage = "RESTORE_SUCCESS:$filePath"
                )
                loadAvailableBackups()
            } else {
                val error = result.exceptionOrNull()?.message ?: "Error al restaurar la copia de seguridad"
                _updateState.value = _updateState.value.copy(
                    isRestoring = false,
                    restoreMessage = "RESTORE_ERROR:$error"
                )
            }
        }
    }

    fun dismissRestoreMessage() {
        _updateState.value = _updateState.value.copy(restoreMessage = null)
    }

    fun saveCashier(id: String?, nombre: String, pin: String) {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isSavingCashier = true,
                cashierActionError = null,
                cashierActionSuccess = null
            )
            val result = saveCashierUseCase(id, nombre, pin)
            if (result.isSuccess) {
                _updateState.value = _updateState.value.copy(
                    isSavingCashier = false,
                    cashierActionSuccess = if (id == null) "Cajero agregado exitosamente" else "Cajero actualizado exitosamente"
                )
                launch(Dispatchers.IO) {
                    syncRepository.syncAll()
                }
            } else {
                _updateState.value = _updateState.value.copy(
                    isSavingCashier = false,
                    cashierActionError = result.exceptionOrNull()?.message
                        ?: "Error al guardar cajero"
                )
            }
        }
    }

    fun deleteCashier(id: String) {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isDeletingCashier = true,
                cashierActionError = null,
                cashierActionSuccess = null
            )
            val result = deleteCashierUseCase(id)
            if (result.isSuccess) {
                _updateState.value = _updateState.value.copy(
                    isDeletingCashier = false,
                    cashierActionSuccess = "Cajero eliminado exitosamente"
                )
                launch(Dispatchers.IO) {
                    syncRepository.syncAll()
                }
            } else {
                _updateState.value = _updateState.value.copy(
                    isDeletingCashier = false,
                    cashierActionError = result.exceptionOrNull()?.message
                        ?: "Error al eliminar cajero"
                )
            }
        }
    }

    fun clearCashierActionMessage() {
        _updateState.value = _updateState.value.copy(
            cashierActionError = null,
            cashierActionSuccess = null
        )
    }

    fun resetAppToFactoryDefaults(preserveSupabaseCredentials: Boolean = false) {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isResettingApp = true,
                resetAppError = null,
                resetAppSuccess = null
            )
            val result = resetAppToFactoryDefaultsUseCase(preserveSupabaseCredentials)
            if (result.isSuccess) {
                _updateState.value = _updateState.value.copy(
                    isResettingApp = false,
                    resetAppSuccess = "La aplicación se ha restablecido a los valores de fábrica exitosamente."
                )
            } else {
                _updateState.value = _updateState.value.copy(
                    isResettingApp = false,
                    resetAppError = result.exceptionOrNull()?.message
                        ?: "Error al restablecer la aplicación"
                )
            }
        }
    }
}