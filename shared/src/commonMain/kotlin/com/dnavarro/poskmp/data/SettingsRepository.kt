package com.dnavarro.poskmp.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dnavarro.poskmp.domain.model.DEFAULT_PAPER_WIDTH_MM
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.model.MAX_PAPER_WIDTH_MM
import com.dnavarro.poskmp.domain.model.MIN_PAPER_WIDTH_MM
import com.dnavarro.poskmp.domain.model.ReceiptFontFamily
import com.dnavarro.poskmp.domain.model.ReceiptSettings
import com.dnavarro.poskmp.theme.DEFAULT_DARK_MODE_START_MINUTES
import com.dnavarro.poskmp.theme.DEFAULT_LIGHT_MODE_START_MINUTES
import com.dnavarro.poskmp.theme.DEFAULT_SEED_COLOR
import com.dnavarro.poskmp.theme.DarkModeConfig
import com.dnavarro.poskmp.theme.PRESET_SEED_COLORS
import com.dnavarro.poskmp.ui.Screen
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.generateUUID
import com.dnavarro.poskmp.util.isDynamicColorSupported
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

val DEFAULT_PRODUCT_TABLE_COLUMN_NAMES: Set<String> = setOf(
    "NOMBRE",
    "CATEGORIA",
    "COSTO",
    "MAYOREO",
    "PRECIO"
)

/**
 * Interface defining settings data operations.
 */
interface SettingsRepository {
    val useDynamicColorFlow: Flow<Boolean>
    val seedColorFlow: Flow<Color>
    val isAmoledFlow: Flow<Boolean>
    val darkModeConfigFlow: Flow<DarkModeConfig>
    val lightModeStartMinutesFlow: Flow<Int> get() = flowOf(DEFAULT_LIGHT_MODE_START_MINUTES)
    val darkModeStartMinutesFlow: Flow<Int> get() = flowOf(DEFAULT_DARK_MODE_START_MINUTES)
    val paletteStyleFlow: Flow<PaletteStyle>
    val colorContrastFlow: Flow<Contrast> get() = flowOf(Contrast.Default)
    val appScaleFlow: Flow<Float>
    val defaultScreenFlow: Flow<Screen>
    val isChecadorDialogFlow: Flow<Boolean>
    val showExtraPricesChecadorFlow: Flow<Boolean>
    val useCustomChecadorBackgroundFlow: Flow<Boolean> get() = flowOf(false)
    val checadorBackgroundPathFlow: Flow<String> get() = flowOf("")
    val useProductTableInCatalogFlow: Flow<Boolean>
    val swapVentaLayoutOrderFlow: Flow<Boolean>
    val desktopTitleBarAtBottomFlow: Flow<Boolean> get() = flowOf(false)
    val desktopWindowedModeFlow: Flow<Boolean> get() = flowOf(false)
    val ventaSplitRatioFlow: Flow<Float>
    val beepOnBarcodeScanFlow: Flow<Boolean>
    val defaultRetailMarginFlow: Flow<Double>
    val defaultWholesaleMarginFlow: Flow<Double>
    val defaultDeliveryMarginFlow: Flow<Double>
    val roundRetailPriceFlow: Flow<Boolean>
    val roundWholesalePriceFlow: Flow<Boolean>
    val roundDeliveryPriceFlow: Flow<Boolean>
    val roundTicketTotalFlow: Flow<Boolean>
    val disallowCardPaymentOnWholesaleFlow: Flow<Boolean>
    val prioritizeDeliveryPriceFlow: Flow<Boolean>
    val autoWholesaleByQuantityFlow: Flow<Boolean>
    val autoWholesaleQuantityThresholdFlow: Flow<Int>
    val autoWholesaleByTicketTotalFlow: Flow<Boolean>
    val autoWholesaleTicketTotalThresholdFlow: Flow<Double>
    val autoLookupBarcodeProductsFlow: Flow<Boolean>
    val geminiGroundingEnabledFlow: Flow<Boolean>
    val geminiApiKeyFlow: Flow<String>
    val googleSearchEngineIdFlow: Flow<String>
    val googleSearchApiKeyFlow: Flow<String>
    val productTableVisibleColumnsFlow: Flow<Set<String>>
    val productTableColumnOrderFlow: Flow<List<String>> get() = flowOf(emptyList())
    val ventasCardOrderFlow: Flow<List<String>> get() = flowOf(emptyList())
    val supabaseUrlFlow: Flow<String>
    val supabaseKeyFlow: Flow<String>
    val lastSyncTimestampFlow: Flow<Long>
    val autoSyncEnabledFlow: Flow<Boolean>
    val autoBackupEnabledFlow: Flow<Boolean>
    val lastBackupTimestampFlow: Flow<Long>
    val backupDirectoryPathFlow: Flow<String>
    val businessSettingsUpdatedAtFlow: Flow<Long>
    val receiptSettingsFlow: Flow<ReceiptSettings>
    val deviceRoleFlow: Flow<DeviceRole>
    val terminalPrefixFlow: Flow<String>
    val localActiveShiftIdFlow: Flow<String?>
    val deviceIdFlow: Flow<String>

    suspend fun getOrCreateDeviceId(): String
    suspend fun setLocalActiveShiftId(shiftId: String?)
    suspend fun setDeviceRole(role: DeviceRole)
    suspend fun setTerminalPrefix(prefix: String)
    suspend fun setUseDynamicColor(useDynamic: Boolean)
    suspend fun setSeedColor(color: Color)
    suspend fun setIsAmoled(isAmoled: Boolean)
    suspend fun setDarkModeConfig(config: DarkModeConfig)
    suspend fun setLightModeStartMinutes(minutes: Int) {}
    suspend fun setDarkModeStartMinutes(minutes: Int) {}
    suspend fun setPaletteStyle(style: PaletteStyle)
    suspend fun setColorContrast(contrast: Contrast) {}
    suspend fun setAppScale(scale: Float)
    suspend fun setDefaultScreen(screen: Screen)
    suspend fun setIsChecadorDialog(isDialog: Boolean)
    suspend fun setShowExtraPricesChecador(show: Boolean)
    suspend fun setUseCustomChecadorBackground(enabled: Boolean) {}
    suspend fun setChecadorBackgroundPath(path: String) {}
    suspend fun setUseProductTableInCatalog(enabled: Boolean)
    suspend fun setSwapVentaLayoutOrder(swap: Boolean)
    suspend fun setDesktopTitleBarAtBottom(atBottom: Boolean) {}
    suspend fun setDesktopWindowedMode(windowed: Boolean) {}
    suspend fun setVentaSplitRatio(ratio: Float)
    suspend fun setBeepOnBarcodeScan(enabled: Boolean)
    suspend fun setDefaultRetailMargin(margin: Double)
    suspend fun setDefaultWholesaleMargin(margin: Double)
    suspend fun setDefaultDeliveryMargin(margin: Double)
    suspend fun setRoundRetailPrice(enabled: Boolean)
    suspend fun setRoundWholesalePrice(enabled: Boolean)
    suspend fun setRoundDeliveryPrice(enabled: Boolean)
    suspend fun setRoundTicketTotal(enabled: Boolean)
    suspend fun setDisallowCardPaymentOnWholesale(disallow: Boolean)
    suspend fun setPrioritizeDeliveryPrice(prioritize: Boolean)
    suspend fun setAutoWholesaleByQuantity(enabled: Boolean)
    suspend fun setAutoWholesaleQuantityThreshold(threshold: Int)
    suspend fun setAutoWholesaleByTicketTotal(enabled: Boolean)
    suspend fun setAutoWholesaleTicketTotalThreshold(threshold: Double)
    suspend fun setAutoLookupBarcodeProducts(enabled: Boolean)
    suspend fun setGeminiGroundingEnabled(enabled: Boolean)
    suspend fun setGeminiApiKey(apiKey: String)
    suspend fun setGoogleSearchEngineId(id: String)
    suspend fun setGoogleSearchApiKey(key: String)
    suspend fun setProductTableVisibleColumns(columns: Set<String>)
    suspend fun toggleProductTableColumn(columnName: String, defaultColumns: Set<String> = DEFAULT_PRODUCT_TABLE_COLUMN_NAMES)
    suspend fun setProductTableColumnOrder(columnOrder: List<String>) {}
    suspend fun setVentasCardOrder(cardOrder: List<String>) {}
    suspend fun setBusinessSettings(
        defaultRetailMargin: Double,
        defaultWholesaleMargin: Double,
        defaultDeliveryMargin: Double = 0.0,
        roundRetailPrice: Boolean,
        roundWholesalePrice: Boolean,
        roundDeliveryPrice: Boolean,
        roundTicketTotal: Boolean,
        disallowCardPaymentOnWholesale: Boolean = false,
        prioritizeDeliveryPrice: Boolean = false,
        autoWholesaleByQuantity: Boolean = false,
        autoWholesaleQuantityThreshold: Int = 3,
        autoWholesaleByTicketTotal: Boolean = false,
        autoWholesaleTicketTotalThreshold: Double = 500.0,
        storeName: String = "",
        storeAddress: String = "",
        storePhone: String = "",
        transferClabe: String = "",
        transferBeneficiary: String = "",
        receiptFooter: String = "",
        updatedAt: Long
    )

    suspend fun setSupabaseUrl(url: String)
    suspend fun setSupabaseKey(key: String)
    suspend fun setLastSyncTimestamp(timestamp: Long)
    suspend fun setAutoSyncEnabled(enabled: Boolean)
    suspend fun setAutoBackupEnabled(enabled: Boolean)
    suspend fun setLastBackupTimestamp(timestamp: Long)
    suspend fun setBackupDirectoryPath(path: String)
    suspend fun setReceiptSettings(settings: ReceiptSettings)
    suspend fun clearAllSettings(preserveSupabaseCredentials: Boolean = false)
}

/**
 * Concrete DataStore implementation of [SettingsRepository].
 */
class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences> = getDataStore()
) : SettingsRepository {

    private object PreferenceKeys {
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val SEED_COLOR = intPreferencesKey("seed_color_argb")
        val IS_AMOLED = booleanPreferencesKey("is_amoled")
        val DARK_MODE_CONFIG = stringPreferencesKey("dark_mode_config")
        val LIGHT_MODE_START_MINUTES = intPreferencesKey("light_mode_start_minutes")
        val DARK_MODE_START_MINUTES = intPreferencesKey("dark_mode_start_minutes")
        val PALETTE_STYLE = stringPreferencesKey("palette_style")
        val COLOR_CONTRAST = stringPreferencesKey("color_contrast")
        val APP_SCALE = floatPreferencesKey("app_scale")
        val DEFAULT_SCREEN = stringPreferencesKey("default_screen")
        val IS_CHECADOR_DIALOG = booleanPreferencesKey("is_checador_dialog")
        val SHOW_EXTRA_PRICES_CHECADOR = booleanPreferencesKey("show_extra_prices_checador")
        val USE_CUSTOM_CHECADOR_BACKGROUND = booleanPreferencesKey("use_custom_checador_background")
        val CHECADOR_BACKGROUND_PATH = stringPreferencesKey("checador_background_path")
        val USE_PRODUCT_TABLE_IN_CATALOG = booleanPreferencesKey("use_product_table_in_catalog")
        val SWAP_VENTA_LAYOUT_ORDER = booleanPreferencesKey("swap_venta_layout_order")
        val DESKTOP_TITLE_BAR_AT_BOTTOM = booleanPreferencesKey("desktop_title_bar_at_bottom")
        val DESKTOP_WINDOWED_MODE = booleanPreferencesKey("desktop_windowed_mode")
        val VENTA_SPLIT_RATIO = floatPreferencesKey("venta_split_ratio")
        val BEEP_ON_BARCODE_SCAN = booleanPreferencesKey("beep_on_barcode_scan")
        val DEFAULT_RETAIL_MARGIN = doublePreferencesKey("default_retail_margin_percentage")
        val DEFAULT_WHOLESALE_MARGIN = doublePreferencesKey("default_wholesale_margin_percentage")
        val DEFAULT_DELIVERY_MARGIN = doublePreferencesKey("default_delivery_margin_percentage")
        val IS_ROUNDING_ENABLED = booleanPreferencesKey("is_rounding_enabled")
        val ROUND_PRODUCT_PRICES = booleanPreferencesKey("round_product_prices")
        val ROUND_RETAIL_PRICE = booleanPreferencesKey("round_retail_price")
        val ROUND_WHOLESALE_PRICE = booleanPreferencesKey("round_wholesale_price")
        val ROUND_DELIVERY_PRICE = booleanPreferencesKey("round_delivery_price")
        val ROUND_TICKET_TOTAL = booleanPreferencesKey("round_ticket_total")
        val DISALLOW_CARD_PAYMENT_ON_WHOLESALE = booleanPreferencesKey("disallow_card_payment_on_wholesale")
        val PRIORITIZE_DELIVERY_PRICE = booleanPreferencesKey("prioritize_delivery_price")
        val AUTO_WHOLESALE_BY_QUANTITY = booleanPreferencesKey("auto_wholesale_by_quantity")
        val AUTO_WHOLESALE_QUANTITY_THRESHOLD = intPreferencesKey("auto_wholesale_quantity_threshold")
        val AUTO_WHOLESALE_BY_TICKET_TOTAL = booleanPreferencesKey("auto_wholesale_by_ticket_total")
        val AUTO_WHOLESALE_TICKET_TOTAL_THRESHOLD = doublePreferencesKey("auto_wholesale_ticket_total_threshold")
        val AUTO_LOOKUP_BARCODE_PRODUCTS = booleanPreferencesKey("auto_lookup_barcode_products")
        val GEMINI_GROUNDING_ENABLED = booleanPreferencesKey("gemini_grounding_enabled")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GOOGLE_SEARCH_ENGINE_ID = stringPreferencesKey("google_search_engine_id")
        val GOOGLE_SEARCH_API_KEY = stringPreferencesKey("google_search_api_key")
        val SUPABASE_URL = stringPreferencesKey("supabase_url")
        val SUPABASE_KEY = stringPreferencesKey("supabase_key")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val BACKUP_DIRECTORY_PATH = stringPreferencesKey("backup_directory_path")
        val BUSINESS_SETTINGS_UPDATED_AT = longPreferencesKey("business_settings_updated_at")
        val STORE_NAME = stringPreferencesKey("store_name")
        val STORE_ADDRESS = stringPreferencesKey("store_address")
        val STORE_PHONE = stringPreferencesKey("store_phone")
        val TRANSFER_CLABE = stringPreferencesKey("transfer_clabe")
        val TRANSFER_BENEFICIARY = stringPreferencesKey("transfer_beneficiary")
        val PAPER_WIDTH_MM = intPreferencesKey("paper_width_mm")
        val PRINTER_TYPE = stringPreferencesKey("printer_type")
        val PRINTER_ID = stringPreferencesKey("printer_id")
        val RECEIPT_FONT_FAMILY = stringPreferencesKey("receipt_font_family")
        val RECEIPT_FONT_SIZE = intPreferencesKey("receipt_font_size")
        val RECEIPT_FEED_LINES = intPreferencesKey("receipt_feed_lines")
        val RECEIPT_FOOTER = stringPreferencesKey("receipt_footer")
        val OPEN_CASH_DRAWER_ON_RECEIPT = booleanPreferencesKey("open_cash_drawer_on_receipt")
        val OPEN_CASH_DRAWER_ON_CASH_SALE = booleanPreferencesKey("open_cash_drawer_on_cash_sale")
        val PRODUCT_TABLE_VISIBLE_COLUMNS = stringSetPreferencesKey("product_table_visible_columns")
        val PRODUCT_TABLE_COLUMN_ORDER = stringPreferencesKey("product_table_column_order")
        val VENTAS_CARD_ORDER = stringPreferencesKey("ventas_card_order")
        val DEVICE_ROLE = stringPreferencesKey("device_role")
        val TERMINAL_PREFIX = stringPreferencesKey("terminal_prefix")
        val LOCAL_ACTIVE_SHIFT_ID = stringPreferencesKey("local_active_shift_id")
        val DEVICE_ID = stringPreferencesKey("device_id")
    }

    override val deviceIdFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.DEVICE_ID] ?: ""
    }

    override suspend fun getOrCreateDeviceId(): String {
        val existing = dataStore.data.map { it[PreferenceKeys.DEVICE_ID] }.first()
        if (!existing.isNullOrBlank()) {
            return existing
        }
        val generated = generateUUID()
        dataStore.edit { preferences ->
            if (preferences[PreferenceKeys.DEVICE_ID].isNullOrBlank()) {
                preferences[PreferenceKeys.DEVICE_ID] = generated
            }
        }
        return dataStore.data.map { it[PreferenceKeys.DEVICE_ID] }.first() ?: generated
    }

    init {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                getOrCreateDeviceId()
            } catch (_: Exception) {}
            try {
                migrateLegacyRoundingSettings()
            } catch (_: Exception) {}
        }
    }

    /**
     * One-time migration: the former "master" rounding switch ([PreferenceKeys.IS_ROUNDING_ENABLED]) and the
     * shared product-price switch ([PreferenceKeys.ROUND_PRODUCT_PRICES]) were replaced by independent switches
     * (retail, wholesale, delivery and ticket total). The effective legacy behavior (master AND sub-switch) is
     * preserved so no user-visible rounding changes after updating.
     */
    private suspend fun migrateLegacyRoundingSettings() {
        dataStore.edit { preferences ->
            val legacyMaster = preferences[PreferenceKeys.IS_ROUNDING_ENABLED]
            val legacyProducts = preferences[PreferenceKeys.ROUND_PRODUCT_PRICES]
            if (legacyMaster == null && legacyProducts == null) return@edit

            val master = legacyMaster ?: false
            val productsEnabled = legacyProducts
                ?: preferences[PreferenceKeys.ROUND_RETAIL_PRICE]
                ?: preferences[PreferenceKeys.ROUND_WHOLESALE_PRICE]
                ?: preferences[PreferenceKeys.ROUND_DELIVERY_PRICE]
                ?: false
            val effectiveProducts = master && productsEnabled
            val effectiveTicket = master && (preferences[PreferenceKeys.ROUND_TICKET_TOTAL] ?: false)

            preferences[PreferenceKeys.ROUND_RETAIL_PRICE] = effectiveProducts
            preferences[PreferenceKeys.ROUND_WHOLESALE_PRICE] = effectiveProducts
            preferences[PreferenceKeys.ROUND_DELIVERY_PRICE] = effectiveProducts
            preferences[PreferenceKeys.ROUND_TICKET_TOTAL] = effectiveTicket
            preferences.remove(PreferenceKeys.IS_ROUNDING_ENABLED)
            preferences.remove(PreferenceKeys.ROUND_PRODUCT_PRICES)
        }
    }

    override val localActiveShiftIdFlow: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.LOCAL_ACTIVE_SHIFT_ID]
    }

    override val deviceRoleFlow: Flow<DeviceRole> = dataStore.data.map { preferences ->
        val roleName = preferences[PreferenceKeys.DEVICE_ROLE] ?: DeviceRole.ADMIN.name
        try {
            DeviceRole.valueOf(roleName)
        } catch (_: Exception) {
            DeviceRole.ADMIN
        }
    }

    override val terminalPrefixFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.TERMINAL_PREFIX] ?: ""
    }

    override val businessSettingsUpdatedAtFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] ?: 0L
    }

    override val useDynamicColorFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        isDynamicColorSupported() && preferences[PreferenceKeys.USE_DYNAMIC_COLOR] ?: true
    }

    override val seedColorFlow: Flow<Color> = dataStore.data.map { preferences ->
        val argb = preferences[PreferenceKeys.SEED_COLOR]
        if (argb != null && PRESET_SEED_COLORS.any { it.toArgb() == argb }) {
            Color(argb)
        } else {
            DEFAULT_SEED_COLOR
        }
    }

    override val isAmoledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.IS_AMOLED] ?: false
    }

    override val darkModeConfigFlow: Flow<DarkModeConfig> = dataStore.data.map { preferences ->
        val configName = preferences[PreferenceKeys.DARK_MODE_CONFIG] ?: DarkModeConfig.SYSTEM.name
        try {
            DarkModeConfig.valueOf(configName)
        } catch (_: Exception) {
            DarkModeConfig.SYSTEM
        }
    }

    override val lightModeStartMinutesFlow: Flow<Int> = dataStore.data.map { preferences ->
        (preferences[PreferenceKeys.LIGHT_MODE_START_MINUTES] ?: DEFAULT_LIGHT_MODE_START_MINUTES).coerceIn(0, 1439)
    }

    override val darkModeStartMinutesFlow: Flow<Int> = dataStore.data.map { preferences ->
        (preferences[PreferenceKeys.DARK_MODE_START_MINUTES] ?: DEFAULT_DARK_MODE_START_MINUTES).coerceIn(0, 1439)
    }

    override val paletteStyleFlow: Flow<PaletteStyle> = dataStore.data.map { preferences ->
        val styleName = preferences[PreferenceKeys.PALETTE_STYLE] ?: PaletteStyle.Fidelity.name
        try {
            PaletteStyle.valueOf(styleName)
        } catch (_: Exception) {
            PaletteStyle.Fidelity
        }
    }

    override val colorContrastFlow: Flow<Contrast> = dataStore.data.map { preferences ->
        val contrastName = preferences[PreferenceKeys.COLOR_CONTRAST] ?: Contrast.Default.name
        try {
            Contrast.valueOf(contrastName)
        } catch (_: Exception) {
            Contrast.Default
        }
    }

    override val appScaleFlow: Flow<Float> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.APP_SCALE] ?: 1.0f
    }

    override val defaultScreenFlow: Flow<Screen> = dataStore.data.map { preferences ->
        val screenName = preferences[PreferenceKeys.DEFAULT_SCREEN] ?: Screen.VENTA.name
        try {
            val screen = Screen.valueOf(screenName)
            if (screen == Screen.AJUSTES) Screen.VENTA else screen
        } catch (_: Exception) {
            Screen.VENTA
        }
    }

    override val isChecadorDialogFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.IS_CHECADOR_DIALOG] ?: true
    }

    override val showExtraPricesChecadorFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.SHOW_EXTRA_PRICES_CHECADOR] ?: false
    }

    override val useCustomChecadorBackgroundFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.USE_CUSTOM_CHECADOR_BACKGROUND] ?: false
    }

    override val checadorBackgroundPathFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.CHECADOR_BACKGROUND_PATH] ?: ""
    }

    override val useProductTableInCatalogFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.USE_PRODUCT_TABLE_IN_CATALOG] ?: false
    }

    override val swapVentaLayoutOrderFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.SWAP_VENTA_LAYOUT_ORDER] ?: false
    }

    override val desktopTitleBarAtBottomFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.DESKTOP_TITLE_BAR_AT_BOTTOM] ?: false
    }

    override val desktopWindowedModeFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.DESKTOP_WINDOWED_MODE] ?: false
    }

    override val ventaSplitRatioFlow: Flow<Float> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.VENTA_SPLIT_RATIO] ?: 0.6f
    }

    override val beepOnBarcodeScanFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.BEEP_ON_BARCODE_SCAN] ?: false
    }

    override val defaultRetailMarginFlow: Flow<Double> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.DEFAULT_RETAIL_MARGIN] ?: 0.0
    }

    override val defaultWholesaleMarginFlow: Flow<Double> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.DEFAULT_WHOLESALE_MARGIN] ?: 0.0
    }

    override val defaultDeliveryMarginFlow: Flow<Double> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.DEFAULT_DELIVERY_MARGIN] ?: 0.0
    }

    override val roundRetailPriceFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.ROUND_RETAIL_PRICE] ?: false
    }

    override val roundWholesalePriceFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.ROUND_WHOLESALE_PRICE] ?: false
    }

    override val roundDeliveryPriceFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.ROUND_DELIVERY_PRICE] ?: false
    }

    override val roundTicketTotalFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.ROUND_TICKET_TOTAL] ?: false
    }

    override val disallowCardPaymentOnWholesaleFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.DISALLOW_CARD_PAYMENT_ON_WHOLESALE] ?: false
    }

    override val prioritizeDeliveryPriceFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.PRIORITIZE_DELIVERY_PRICE] ?: false
    }

    override val autoWholesaleByQuantityFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.AUTO_WHOLESALE_BY_QUANTITY] ?: false
    }

    override val autoWholesaleQuantityThresholdFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.AUTO_WHOLESALE_QUANTITY_THRESHOLD] ?: 3
    }

    override val autoWholesaleByTicketTotalFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.AUTO_WHOLESALE_BY_TICKET_TOTAL] ?: false
    }

    override val autoWholesaleTicketTotalThresholdFlow: Flow<Double> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.AUTO_WHOLESALE_TICKET_TOTAL_THRESHOLD] ?: 0.0
    }

    override val autoLookupBarcodeProductsFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.AUTO_LOOKUP_BARCODE_PRODUCTS] ?: true
    }

    override val geminiGroundingEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.GEMINI_GROUNDING_ENABLED] ?: false
    }

    override val geminiApiKeyFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.GEMINI_API_KEY] ?: ""
    }

    override val googleSearchEngineIdFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.GOOGLE_SEARCH_ENGINE_ID] ?: ""
    }

    override val googleSearchApiKeyFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.GOOGLE_SEARCH_API_KEY] ?: ""
    }

    override val productTableVisibleColumnsFlow: Flow<Set<String>> = dataStore.data.map { preferences ->
        val saved = preferences[PreferenceKeys.PRODUCT_TABLE_VISIBLE_COLUMNS]
        if (saved.isNullOrEmpty()) DEFAULT_PRODUCT_TABLE_COLUMN_NAMES else saved
    }

    override val productTableColumnOrderFlow: Flow<List<String>> = dataStore.data.map { preferences ->
        val saved = preferences[PreferenceKeys.PRODUCT_TABLE_COLUMN_ORDER]
        if (saved.isNullOrBlank()) {
            emptyList()
        } else {
            saved.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
    }

    override val ventasCardOrderFlow: Flow<List<String>> = dataStore.data.map { preferences ->
        val saved = preferences[PreferenceKeys.VENTAS_CARD_ORDER]
        if (saved.isNullOrBlank()) {
            emptyList()
        } else {
            saved.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
    }

    override val supabaseUrlFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.SUPABASE_URL] ?: ""
    }

    override val supabaseKeyFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.SUPABASE_KEY] ?: ""
    }

    override val lastSyncTimestampFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.LAST_SYNC_TIMESTAMP] ?: 0L
    }

    override val autoSyncEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.AUTO_SYNC_ENABLED] ?: false
    }

    override val autoBackupEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.AUTO_BACKUP_ENABLED] ?: true
    }

    override val lastBackupTimestampFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.LAST_BACKUP_TIMESTAMP] ?: 0L
    }

    override val backupDirectoryPathFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferenceKeys.BACKUP_DIRECTORY_PATH] ?: ""
    }

    override val receiptSettingsFlow: Flow<ReceiptSettings> = combine(
        combine(
            dataStore.data.map { it[PreferenceKeys.STORE_NAME] ?: "" },
            dataStore.data.map { it[PreferenceKeys.STORE_ADDRESS] ?: "" },
            dataStore.data.map { it[PreferenceKeys.STORE_PHONE] ?: "" },
            dataStore.data.map { it[PreferenceKeys.TRANSFER_CLABE] ?: "" },
            dataStore.data.map { it[PreferenceKeys.TRANSFER_BENEFICIARY] ?: "" }
        ) { storeName, storeAddress, storePhone, transferClabe, transferBeneficiary ->
            listOf(storeName, storeAddress, storePhone, transferClabe, transferBeneficiary)
        },
        combine(
            dataStore.data.map {
                it[PreferenceKeys.PAPER_WIDTH_MM] ?: when (it[PreferenceKeys.PRINTER_TYPE]) {
                    "A4" -> 105
                    "LETTER" -> 105
                    else -> DEFAULT_PAPER_WIDTH_MM
                }
            },
            dataStore.data.map { it[PreferenceKeys.RECEIPT_FONT_SIZE] ?: 12 },
            dataStore.data.map { it[PreferenceKeys.RECEIPT_FEED_LINES] ?: 3 },
            dataStore.data.map { it[PreferenceKeys.RECEIPT_FOOTER] ?: "" },
            dataStore.data.map {
                it[PreferenceKeys.OPEN_CASH_DRAWER_ON_CASH_SALE]
                    ?: it[PreferenceKeys.OPEN_CASH_DRAWER_ON_RECEIPT]
                    ?: false
            }
        ) { paperWidthMm, fontSize, feedLines, footerMessage, openCashDrawerOnCashSale ->
            ReceiptSettings(
                paperWidthMm = paperWidthMm.coerceIn(MIN_PAPER_WIDTH_MM, MAX_PAPER_WIDTH_MM),
                fontSize = fontSize,
                feedLines = feedLines,
                footerMessage = footerMessage,
                openCashDrawerOnCashSale = openCashDrawerOnCashSale
            )
        },
        dataStore.data.map { it[PreferenceKeys.PRINTER_ID] },
        dataStore.data.map { it[PreferenceKeys.TERMINAL_PREFIX] ?: "" },
        dataStore.data.map {
            val rawFont = it[PreferenceKeys.RECEIPT_FONT_FAMILY]
            runCatching {
                if (rawFont != null) {
                    if (rawFont == "MANROPE" || rawFont == "PLIANT") ReceiptFontFamily.GOOGLE_SANS_FLEX else ReceiptFontFamily.valueOf(rawFont)
                } else ReceiptFontFamily.MONOSPACE
            }.getOrDefault(ReceiptFontFamily.MONOSPACE)
        }
    ) { storeInfoList, printerSettings, printerId, terminalPrefix, fontFamily ->
        printerSettings.copy(
            storeName = storeInfoList[0],
            storeAddress = storeInfoList[1],
            storePhone = storeInfoList[2],
            transferClabe = storeInfoList[3],
            transferBeneficiary = storeInfoList[4],
            printerId = printerId,
            terminalPrefix = terminalPrefix,
            fontFamily = fontFamily
        )
    }

    override suspend fun setLocalActiveShiftId(shiftId: String?) {
        dataStore.edit { preferences ->
            if (shiftId.isNullOrBlank()) {
                preferences.remove(PreferenceKeys.LOCAL_ACTIVE_SHIFT_ID)
            } else {
                preferences[PreferenceKeys.LOCAL_ACTIVE_SHIFT_ID] = shiftId
            }
        }
    }

    override suspend fun setDeviceRole(role: DeviceRole) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DEVICE_ROLE] = role.name
        }
    }

    override suspend fun setTerminalPrefix(prefix: String) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.TERMINAL_PREFIX] = prefix.trim()
        }
    }

    override suspend fun setUseDynamicColor(useDynamic: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.USE_DYNAMIC_COLOR] = isDynamicColorSupported() && useDynamic
        }
    }

    override suspend fun setSeedColor(color: Color) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.SEED_COLOR] = color.toArgb()
        }
    }

    override suspend fun setIsAmoled(isAmoled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.IS_AMOLED] = isAmoled
        }
    }

    override suspend fun setDarkModeConfig(config: DarkModeConfig) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DARK_MODE_CONFIG] = config.name
        }
    }

    override suspend fun setLightModeStartMinutes(minutes: Int) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.LIGHT_MODE_START_MINUTES] = minutes.mod(24 * 60)
        }
    }

    override suspend fun setDarkModeStartMinutes(minutes: Int) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DARK_MODE_START_MINUTES] = minutes.mod(24 * 60)
        }
    }

    override suspend fun setPaletteStyle(style: PaletteStyle) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.PALETTE_STYLE] = style.name
        }
    }

    override suspend fun setColorContrast(contrast: Contrast) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.COLOR_CONTRAST] = contrast.name
        }
    }

    override suspend fun setAppScale(scale: Float) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.APP_SCALE] = scale
        }
    }

    override suspend fun setDefaultScreen(screen: Screen) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DEFAULT_SCREEN] = screen.name
        }
    }

    override suspend fun setIsChecadorDialog(isDialog: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.IS_CHECADOR_DIALOG] = isDialog
        }
    }

    override suspend fun setShowExtraPricesChecador(show: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.SHOW_EXTRA_PRICES_CHECADOR] = show
        }
    }

    override suspend fun setUseCustomChecadorBackground(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.USE_CUSTOM_CHECADOR_BACKGROUND] = enabled
        }
    }

    override suspend fun setChecadorBackgroundPath(path: String) {
        dataStore.edit { preferences ->
            val clean = path.trim()
            if (clean.isEmpty()) {
                preferences.remove(PreferenceKeys.CHECADOR_BACKGROUND_PATH)
            } else {
                preferences[PreferenceKeys.CHECADOR_BACKGROUND_PATH] = clean
            }
        }
    }

    override suspend fun setUseProductTableInCatalog(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.USE_PRODUCT_TABLE_IN_CATALOG] = enabled
        }
    }

    override suspend fun setSwapVentaLayoutOrder(swap: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.SWAP_VENTA_LAYOUT_ORDER] = swap
        }
    }

    override suspend fun setDesktopTitleBarAtBottom(atBottom: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DESKTOP_TITLE_BAR_AT_BOTTOM] = atBottom
        }
    }

    override suspend fun setDesktopWindowedMode(windowed: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DESKTOP_WINDOWED_MODE] = windowed
        }
    }

    override suspend fun setVentaSplitRatio(ratio: Float) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.VENTA_SPLIT_RATIO] = ratio
        }
    }

    override suspend fun setBeepOnBarcodeScan(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.BEEP_ON_BARCODE_SCAN] = enabled
        }
    }

    override suspend fun setDefaultRetailMargin(margin: Double) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DEFAULT_RETAIL_MARGIN] = margin
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setDefaultWholesaleMargin(margin: Double) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DEFAULT_WHOLESALE_MARGIN] = margin
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setDefaultDeliveryMargin(margin: Double) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DEFAULT_DELIVERY_MARGIN] = margin
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setRoundRetailPrice(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.ROUND_RETAIL_PRICE] = enabled
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setRoundWholesalePrice(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.ROUND_WHOLESALE_PRICE] = enabled
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setRoundDeliveryPrice(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.ROUND_DELIVERY_PRICE] = enabled
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setRoundTicketTotal(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.ROUND_TICKET_TOTAL] = enabled
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setDisallowCardPaymentOnWholesale(disallow: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DISALLOW_CARD_PAYMENT_ON_WHOLESALE] = disallow
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun setPrioritizeDeliveryPrice(prioritize: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.PRIORITIZE_DELIVERY_PRICE] = prioritize
        }
    }

    override suspend fun setAutoWholesaleByQuantity(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.AUTO_WHOLESALE_BY_QUANTITY] = enabled
        }
    }

    override suspend fun setAutoWholesaleQuantityThreshold(threshold: Int) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.AUTO_WHOLESALE_QUANTITY_THRESHOLD] = threshold
        }
    }

    override suspend fun setAutoWholesaleByTicketTotal(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.AUTO_WHOLESALE_BY_TICKET_TOTAL] = enabled
        }
    }

    override suspend fun setAutoWholesaleTicketTotalThreshold(threshold: Double) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.AUTO_WHOLESALE_TICKET_TOTAL_THRESHOLD] = threshold
        }
    }

    override suspend fun setAutoLookupBarcodeProducts(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.AUTO_LOOKUP_BARCODE_PRODUCTS] = enabled
        }
    }

    override suspend fun setGeminiGroundingEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.GEMINI_GROUNDING_ENABLED] = enabled
        }
    }

    override suspend fun setGeminiApiKey(apiKey: String) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.GEMINI_API_KEY] = apiKey.trim()
        }
    }

    override suspend fun setGoogleSearchEngineId(id: String) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.GOOGLE_SEARCH_ENGINE_ID] = id.trim()
        }
    }

    override suspend fun setGoogleSearchApiKey(key: String) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.GOOGLE_SEARCH_API_KEY] = key.trim()
        }
    }

    override suspend fun setProductTableVisibleColumns(columns: Set<String>) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.PRODUCT_TABLE_VISIBLE_COLUMNS] = columns
        }
    }

    override suspend fun toggleProductTableColumn(columnName: String, defaultColumns: Set<String>) {
        dataStore.edit { preferences ->
            val saved = preferences[PreferenceKeys.PRODUCT_TABLE_VISIBLE_COLUMNS]
            val current = if (saved.isNullOrEmpty()) defaultColumns else saved
            val updated = if (current.contains(columnName)) {
                if (current.size > 1) current - columnName else current
            } else {
                current + columnName
            }
            preferences[PreferenceKeys.PRODUCT_TABLE_VISIBLE_COLUMNS] = updated
        }
    }

    override suspend fun setProductTableColumnOrder(columnOrder: List<String>) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.PRODUCT_TABLE_COLUMN_ORDER] = columnOrder.joinToString(",")
        }
    }

    override suspend fun setVentasCardOrder(cardOrder: List<String>) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.VENTAS_CARD_ORDER] = cardOrder.joinToString(",")
        }
    }

    override suspend fun setBusinessSettings(
        defaultRetailMargin: Double,
        defaultWholesaleMargin: Double,
        defaultDeliveryMargin: Double,
        roundRetailPrice: Boolean,
        roundWholesalePrice: Boolean,
        roundDeliveryPrice: Boolean,
        roundTicketTotal: Boolean,
        disallowCardPaymentOnWholesale: Boolean,
        prioritizeDeliveryPrice: Boolean,
        autoWholesaleByQuantity: Boolean,
        autoWholesaleQuantityThreshold: Int,
        autoWholesaleByTicketTotal: Boolean,
        autoWholesaleTicketTotalThreshold: Double,
        storeName: String,
        storeAddress: String,
        storePhone: String,
        transferClabe: String,
        transferBeneficiary: String,
        receiptFooter: String,
        updatedAt: Long
    ) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DEFAULT_RETAIL_MARGIN] = defaultRetailMargin
            preferences[PreferenceKeys.DEFAULT_WHOLESALE_MARGIN] = defaultWholesaleMargin
            preferences[PreferenceKeys.DEFAULT_DELIVERY_MARGIN] = defaultDeliveryMargin
            preferences[PreferenceKeys.ROUND_RETAIL_PRICE] = roundRetailPrice
            preferences[PreferenceKeys.ROUND_WHOLESALE_PRICE] = roundWholesalePrice
            preferences[PreferenceKeys.ROUND_DELIVERY_PRICE] = roundDeliveryPrice
            preferences[PreferenceKeys.ROUND_TICKET_TOTAL] = roundTicketTotal
            preferences[PreferenceKeys.DISALLOW_CARD_PAYMENT_ON_WHOLESALE] = disallowCardPaymentOnWholesale
            preferences[PreferenceKeys.PRIORITIZE_DELIVERY_PRICE] = prioritizeDeliveryPrice
            preferences[PreferenceKeys.AUTO_WHOLESALE_BY_QUANTITY] = autoWholesaleByQuantity
            preferences[PreferenceKeys.AUTO_WHOLESALE_QUANTITY_THRESHOLD] = autoWholesaleQuantityThreshold
            preferences[PreferenceKeys.AUTO_WHOLESALE_BY_TICKET_TOTAL] = autoWholesaleByTicketTotal
            preferences[PreferenceKeys.AUTO_WHOLESALE_TICKET_TOTAL_THRESHOLD] = autoWholesaleTicketTotalThreshold
            preferences[PreferenceKeys.STORE_NAME] = storeName
            preferences[PreferenceKeys.STORE_ADDRESS] = storeAddress
            preferences[PreferenceKeys.STORE_PHONE] = storePhone
            preferences[PreferenceKeys.TRANSFER_CLABE] = transferClabe
            preferences[PreferenceKeys.TRANSFER_BENEFICIARY] = transferBeneficiary
            preferences[PreferenceKeys.RECEIPT_FOOTER] = receiptFooter
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = updatedAt
        }
    }

    override suspend fun setSupabaseUrl(url: String) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.SUPABASE_URL] = url.trim()
        }
    }

    override suspend fun setSupabaseKey(key: String) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.SUPABASE_KEY] = key.trim()
        }
    }

    override suspend fun setLastSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.LAST_SYNC_TIMESTAMP] = timestamp
        }
    }

    override suspend fun setAutoSyncEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.AUTO_SYNC_ENABLED] = enabled
        }
    }

    override suspend fun setAutoBackupEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.AUTO_BACKUP_ENABLED] = enabled
        }
    }

    override suspend fun setLastBackupTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.LAST_BACKUP_TIMESTAMP] = timestamp
        }
    }

    override suspend fun setBackupDirectoryPath(path: String) {
        dataStore.edit { preferences ->
            val clean = path.trim()
            if (clean.isEmpty()) {
                preferences.remove(PreferenceKeys.BACKUP_DIRECTORY_PATH)
            } else {
                preferences[PreferenceKeys.BACKUP_DIRECTORY_PATH] = clean
            }
        }
    }

    override suspend fun setReceiptSettings(settings: ReceiptSettings) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.STORE_NAME] = settings.storeName
            preferences[PreferenceKeys.STORE_ADDRESS] = settings.storeAddress
            preferences[PreferenceKeys.STORE_PHONE] = settings.storePhone
            preferences[PreferenceKeys.TRANSFER_CLABE] = settings.transferClabe
            preferences[PreferenceKeys.TRANSFER_BENEFICIARY] = settings.transferBeneficiary
            preferences[PreferenceKeys.PAPER_WIDTH_MM] = settings.paperWidthMm.coerceIn(MIN_PAPER_WIDTH_MM, MAX_PAPER_WIDTH_MM)
            preferences[PreferenceKeys.PRINTER_TYPE] = settings.printerType.name
            settings.printerId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                preferences[PreferenceKeys.PRINTER_ID] = it
            } ?: preferences.remove(PreferenceKeys.PRINTER_ID)
            preferences[PreferenceKeys.RECEIPT_FONT_FAMILY] = settings.fontFamily.name
            preferences[PreferenceKeys.RECEIPT_FONT_SIZE] = settings.fontSize.coerceIn(8, 32)
            preferences[PreferenceKeys.RECEIPT_FEED_LINES] = settings.feedLines.coerceIn(0, 10)
            preferences[PreferenceKeys.RECEIPT_FOOTER] = settings.footerMessage
            preferences[PreferenceKeys.OPEN_CASH_DRAWER_ON_CASH_SALE] = settings.openCashDrawerOnCashSale
            preferences[PreferenceKeys.BUSINESS_SETTINGS_UPDATED_AT] = currentTimeMillis()
        }
    }

    override suspend fun clearAllSettings(preserveSupabaseCredentials: Boolean) {
        dataStore.edit { preferences ->
            val supabaseUrl = if (preserveSupabaseCredentials) preferences[PreferenceKeys.SUPABASE_URL] else null
            val supabaseKey = if (preserveSupabaseCredentials) preferences[PreferenceKeys.SUPABASE_KEY] else null

            preferences.clear()

            if (preserveSupabaseCredentials) {
                if (!supabaseUrl.isNullOrBlank()) {
                    preferences[PreferenceKeys.SUPABASE_URL] = supabaseUrl
                }
                if (!supabaseKey.isNullOrBlank()) {
                    preferences[PreferenceKeys.SUPABASE_KEY] = supabaseKey
                }
            }
        }
    }
}
