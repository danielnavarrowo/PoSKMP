package com.dnavarro.poskmp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.dnavarro.poskmp.domain.model.CashMovement
import com.dnavarro.poskmp.domain.model.CashMovementType
import com.dnavarro.poskmp.domain.model.CashierShift
import com.dnavarro.poskmp.domain.model.CategorySalesMetric
import com.dnavarro.poskmp.domain.model.DailySalesMetric
import com.dnavarro.poskmp.domain.model.DeliveryComparisonMetric
import com.dnavarro.poskmp.domain.model.PaymentMethodMetric
import com.dnavarro.poskmp.domain.model.ProductSalesMetric
import com.dnavarro.poskmp.domain.model.Sale
import com.dnavarro.poskmp.domain.model.SaleItem
import com.dnavarro.poskmp.domain.model.ShiftSummary
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.googleFlexBadge
import com.dnavarro.poskmp.theme.googleFlexHeadline
import com.dnavarro.poskmp.theme.googleFlexLabel
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.ui.components.AppHorizontalScrollbar
import com.dnavarro.poskmp.ui.components.AppVerticalScrollbar
import com.dnavarro.poskmp.ui.ventas.HistorialVentasScreen
import com.dnavarro.poskmp.ui.ventas.ProductosVendidosScreen
import com.dnavarro.poskmp.ui.ventas.SalesPeriodPreset
import com.dnavarro.poskmp.ui.ventas.VentasDashboardCard
import com.dnavarro.poskmp.ui.ventas.VentasUiState
import com.dnavarro.poskmp.ui.ventas.VentasViewModel
import com.dnavarro.poskmp.util.AdaptiveBreakpoints
import com.dnavarro.poskmp.util.formatEpochMillisToDateTime
import com.dnavarro.poskmp.util.formatPrice
import com.dnavarro.poskmp.util.formatShiftInterval
import com.dnavarro.poskmp.util.formatWithThousandsSeparator
import com.dnavarro.poskmp.util.isAndroid
import ir.ehsannarmani.compose_charts.ColumnChart
import ir.ehsannarmani.compose_charts.PieChart
import ir.ehsannarmani.compose_charts.models.BarProperties
import ir.ehsannarmani.compose_charts.models.Bars
import ir.ehsannarmani.compose_charts.models.GridProperties
import ir.ehsannarmani.compose_charts.models.HorizontalIndicatorProperties
import ir.ehsannarmani.compose_charts.models.IndicatorCount
import ir.ehsannarmani.compose_charts.models.LabelHelperProperties
import ir.ehsannarmani.compose_charts.models.LabelProperties
import ir.ehsannarmani.compose_charts.models.Pie
import ir.ehsannarmani.compose_charts.models.PopupProperties
import ir.ehsannarmani.compose_charts.models.StrokeStyle
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.accept_button
import poskmp.shared.generated.resources.add_to_ticket
import poskmp.shared.generated.resources.all_shifts_option
import poskmp.shared.generated.resources.arrow_up
import poskmp.shared.generated.resources.back
import poskmp.shared.generated.resources.btn_cash_inflow
import poskmp.shared.generated.resources.btn_cash_inflow_desktop
import poskmp.shared.generated.resources.btn_cash_outflow
import poskmp.shared.generated.resources.btn_cash_outflow_desktop
import poskmp.shared.generated.resources.btn_close_shift
import poskmp.shared.generated.resources.btn_view_sales_history
import poskmp.shared.generated.resources.btn_view_sold_products
import poskmp.shared.generated.resources.cancel
import poskmp.shared.generated.resources.cancel_sale_button
import poskmp.shared.generated.resources.cancel_sale_confirm_action
import poskmp.shared.generated.resources.cancel_sale_confirm_message
import poskmp.shared.generated.resources.cancel_sale_confirm_title
import poskmp.shared.generated.resources.cancel_sale_keep_action
import poskmp.shared.generated.resources.card
import poskmp.shared.generated.resources.cashier_label
import poskmp.shared.generated.resources.category_sales_hide_list
import poskmp.shared.generated.resources.category_sales_show_list
import poskmp.shared.generated.resources.category_stat_format
import poskmp.shared.generated.resources.check
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.close_button
import poskmp.shared.generated.resources.custom_range_active_format
import poskmp.shared.generated.resources.daily_sales_avg_format
import poskmp.shared.generated.resources.date_range_end_label
import poskmp.shared.generated.resources.date_range_start_label
import poskmp.shared.generated.resources.delivery
import poskmp.shared.generated.resources.delivery_channel_delivery
import poskmp.shared.generated.resources.delivery_channel_local
import poskmp.shared.generated.resources.delivery_comparison_empty
import poskmp.shared.generated.resources.delivery_comparison_title
import poskmp.shared.generated.resources.delivery_mode_active_badge
import poskmp.shared.generated.resources.delivery_stat_format
import poskmp.shared.generated.resources.delivery_stat_profit_format
import poskmp.shared.generated.resources.difference_balanced
import poskmp.shared.generated.resources.difference_shortage
import poskmp.shared.generated.resources.difference_surplus
import poskmp.shared.generated.resources.empty_category_sales
import poskmp.shared.generated.resources.empty_daily_sales
import poskmp.shared.generated.resources.empty_payment_methods
import poskmp.shared.generated.resources.empty_recent_sales_history
import poskmp.shared.generated.resources.empty_sold_products
import poskmp.shared.generated.resources.expand_more
import poskmp.shared.generated.resources.expected_cash_label
import poskmp.shared.generated.resources.initial_cash_label
import poskmp.shared.generated.resources.kpi_average_ticket
import poskmp.shared.generated.resources.kpi_gross_total
import poskmp.shared.generated.resources.kpi_issued_tickets
import poskmp.shared.generated.resources.kpi_margin
import poskmp.shared.generated.resources.kpi_net_profit
import poskmp.shared.generated.resources.kpi_total_sales
import poskmp.shared.generated.resources.kpi_without_discount
import poskmp.shared.generated.resources.money
import poskmp.shared.generated.resources.money_transfer
import poskmp.shared.generated.resources.payment_method_credito
import poskmp.shared.generated.resources.payment_method_efectivo
import poskmp.shared.generated.resources.payment_method_label
import poskmp.shared.generated.resources.payment_method_mixto
import poskmp.shared.generated.resources.payment_method_stat_format
import poskmp.shared.generated.resources.payment_method_tarjeta
import poskmp.shared.generated.resources.payment_method_transferencia
import poskmp.shared.generated.resources.payments
import poskmp.shared.generated.resources.period_last_4_weeks
import poskmp.shared.generated.resources.period_last_7_days
import poskmp.shared.generated.resources.period_range
import poskmp.shared.generated.resources.period_today
import poskmp.shared.generated.resources.period_yesterday
import poskmp.shared.generated.resources.person
import poskmp.shared.generated.resources.point_of_sale
import poskmp.shared.generated.resources.print
import poskmp.shared.generated.resources.products
import poskmp.shared.generated.resources.reprint_receipt_button
import poskmp.shared.generated.resources.sale_badge_delivery
import poskmp.shared.generated.resources.sale_status_cancelled
import poskmp.shared.generated.resources.select_date_range_title
import poskmp.shared.generated.resources.shift_cancelled_tickets_label
import poskmp.shared.generated.resources.shift_cancelled_total_label
import poskmp.shared.generated.resources.shift_cash_customer_payments
import poskmp.shared.generated.resources.shift_cash_inflows
import poskmp.shared.generated.resources.shift_cash_outflows
import poskmp.shared.generated.resources.shift_cash_sales
import poskmp.shared.generated.resources.shopping_cart
import poskmp.shared.generated.resources.shift_closing_time_label
import poskmp.shared.generated.resources.shift_credit_sales
import poskmp.shared.generated.resources.shift_details_card_title
import poskmp.shared.generated.resources.shift_difference_label
import poskmp.shared.generated.resources.shift_filter_label
import poskmp.shared.generated.resources.shift_in_progress_value
import poskmp.shared.generated.resources.shift_movement_entry_badge
import poskmp.shared.generated.resources.shift_movement_exit_badge
import poskmp.shared.generated.resources.shift_movement_no_reason
import poskmp.shared.generated.resources.shift_movements_empty
import poskmp.shared.generated.resources.shift_movements_history_title
import poskmp.shared.generated.resources.shift_notes_display_label
import poskmp.shared.generated.resources.shift_opening_time_label
import poskmp.shared.generated.resources.shift_reported_cash_label
import poskmp.shared.generated.resources.shift_status_closed
import poskmp.shared.generated.resources.shift_status_open
import poskmp.shared.generated.resources.shift_summary_cash_section
import poskmp.shared.generated.resources.shift_summary_other_payments_section
import poskmp.shared.generated.resources.shift_total_sales
import poskmp.shared.generated.resources.shift_total_tickets
import poskmp.shared.generated.resources.ticket_cashier_format
import poskmp.shared.generated.resources.ticket_detail_items_header
import poskmp.shared.generated.resources.ticket_detail_profit_label
import poskmp.shared.generated.resources.ticket_detail_title
import poskmp.shared.generated.resources.ticket_detail_total_label
import poskmp.shared.generated.resources.ticket_folio_format
import poskmp.shared.generated.resources.title_category_sales
import poskmp.shared.generated.resources.title_daily_sales
import poskmp.shared.generated.resources.title_payment_methods
import poskmp.shared.generated.resources.uncategorized_label
import poskmp.shared.generated.resources.ventas_title
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds
import com.dnavarro.poskmp.ui.components.AppAlertDialog
import com.dnavarro.poskmp.ui.components.AppDatePickerDialog
import com.dnavarro.poskmp.ui.components.AppDialog
import com.dnavarro.poskmp.ui.components.AppExposedDropdownMenu

@Serializable
sealed interface VentasSubRoute : NavKey {
    @Serializable
    data object Main : VentasSubRoute

    @Serializable
    data object ProductosVendidos : VentasSubRoute

    @Serializable
    data object HistorialVentas : VentasSubRoute
}

val ventasNavSavedStateConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(VentasSubRoute.Main::class, VentasSubRoute.Main.serializer())
            subclass(VentasSubRoute.ProductosVendidos::class, VentasSubRoute.ProductosVendidos.serializer())
            subclass(VentasSubRoute.HistorialVentas::class, VentasSubRoute.HistorialVentas.serializer())
        }
    }
}

@Composable
fun VentasScreen(
    viewModel: VentasViewModel,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    onAddSaleToTicket: ((List<SaleItem>) -> Unit)? = null,
    scrollToTopTrigger: Int = 0
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Automatically refresh sales analytics whenever VentasScreen is displayed
    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    VentasScreen(
        state = state,
        onRefresh = { viewModel.refreshSync() },
        onSelectPeriod = { viewModel.selectPeriod(it) },
        onSetCustomDateRange = { start, end -> viewModel.setCustomDateRange(start, end) },
        onDismissDateRangePicker = { viewModel.dismissDateRangePicker() },
        onOpenDateRangePicker = { viewModel.openDateRangePicker() },
        onSelectShiftFilter = { viewModel.selectShiftFilter(it) },
        onSelectSaleForDetail = { viewModel.selectSaleForDetail(it) },
        onOpenCancelSaleDialog = { viewModel.openCancelSaleDialog(it) },
        onDismissCancelSaleDialog = { viewModel.dismissCancelSaleDialog() },
        onConfirmCancelSale = { viewModel.cancelSale(it) },
        onOpenInflowDialog = { viewModel.openInflowDialog() },
        onOpenOutflowDialog = { viewModel.openOutflowDialog() },
        onOpenCloseShiftDialog = { viewModel.openCloseShiftDialog() },
        onDismissShiftDialogs = { viewModel.dismissShiftDialogs() },
        onRecordCashMovement = { type, amount, reason -> viewModel.recordCashMovement(type, amount, reason) },
        onCloseShift = { countedCash, notes -> viewModel.closeShift(countedCash, notes) },
        onClearShiftActionResult = { viewModel.clearShiftActionResult() },
        onReprintSaleReceipt = { sale, items -> viewModel.reprintSaleReceipt(sale, items) },
        onReorderCards = { viewModel.updateCardOrder(it) },
        onAddSaleToTicket = onAddSaleToTicket,
        onNavigateBack = onNavigateBack,
        scrollToTopTrigger = scrollToTopTrigger,
        modifier = modifier
    )
}

@Composable
fun VentasScreen(
    state: VentasUiState,
    onRefresh: () -> Unit = {},
    onSelectPeriod: (SalesPeriodPreset) -> Unit,
    onSetCustomDateRange: (startDateMillis: Long, endDateMillis: Long) -> Unit,
    onDismissDateRangePicker: () -> Unit,
    onOpenDateRangePicker: () -> Unit,
    onSelectShiftFilter: (String?) -> Unit = {},
    onSelectSaleForDetail: (Sale?) -> Unit,
    onOpenCancelSaleDialog: (Sale) -> Unit = {},
    onDismissCancelSaleDialog: () -> Unit = {},
    onConfirmCancelSale: (Sale) -> Unit = {},
    onOpenInflowDialog: () -> Unit = {},
    onOpenOutflowDialog: () -> Unit = {},
    onOpenCloseShiftDialog: () -> Unit = {},
    onDismissShiftDialogs: () -> Unit = {},
    onRecordCashMovement: (CashMovementType, Double, String) -> Unit = { _, _, _ -> },
    onCloseShift: (Double, String?) -> Unit = { _, _ -> },
    onClearShiftActionResult: () -> Unit = {},
    onReprintSaleReceipt: (Sale, List<SaleItem>) -> Unit = { _, _ -> },
    onReorderCards: (List<VentasDashboardCard>) -> Unit = {},
    onAddSaleToTicket: ((List<SaleItem>) -> Unit)? = null,
    onNavigateBack: (() -> Unit)? = null,
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val currentOnClearShiftActionResult by rememberUpdatedState(onClearShiftActionResult)
    if (state.shiftActionSuccess != null) {
        LaunchedEffect(state.shiftActionSuccess) {
            delay(3000.milliseconds)
            currentOnClearShiftActionResult()
        }
    }

    val desktopFocusRequester = remember { FocusRequester() }

    if (!isAndroid()) {
        LaunchedEffect(Unit) {
            try {
                desktopFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }

        LaunchedEffect(
            state.showInflowDialog,
            state.showOutflowDialog,
            state.showCloseShiftDialog,
            state.showDateRangePicker,
            state.selectedSaleDetails,
            state.saleToCancel
        ) {
            if (!state.showInflowDialog &&
                !state.showOutflowDialog &&
                !state.showCloseShiftDialog &&
                !state.showDateRangePicker &&
                state.selectedSaleDetails == null &&
                state.saleToCancel == null
            ) {
                try {
                    desktopFocusRequester.requestFocus()
                } catch (_: Exception) {}
            }
        }
    }

    val subBackStack = rememberNavBackStack(ventasNavSavedStateConfig, VentasSubRoute.Main)
    val mainScrollState = rememberScrollState()

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (subBackStack.size > 1) {
                while (subBackStack.size > 1) {
                    subBackStack.removeLastOrNull()
                }
            }
            try {
                mainScrollState.animateScrollTo(0)
            } catch (_: Exception) {}
        }
    }

    NavDisplay(
        backStack = subBackStack,
        onBack = {
            if (subBackStack.size > 1) {
                subBackStack.removeLastOrNull()
            }
        },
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
            entry<VentasSubRoute.ProductosVendidos> {
                ProductosVendidosScreen(
                    soldProducts = state.soldProducts,
                    isSyncing = state.isSyncing,
                    onRefresh = onRefresh,
                    onNavigateBack = {
                        if (subBackStack.size > 1) {
                            subBackStack.removeLastOrNull()
                        }
                    },
                    modifier = modifier
                )
            }
            entry<VentasSubRoute.HistorialVentas> {
                HistorialVentasScreen(
                    sales = state.recentSales,
                    isSyncing = state.isSyncing,
                    onRefresh = onRefresh,
                    onSelectSale = onSelectSaleForDetail,
                    onNavigateBack = {
                        if (subBackStack.size > 1) {
                            subBackStack.removeLastOrNull()
                        }
                    },
                    modifier = modifier
                )
            }
            entry<VentasSubRoute.Main> {
                val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

                LaunchedEffect(scrollToTopTrigger) {
                    if (scrollToTopTrigger > 0) {
                        try {
                            scrollBehavior.state.heightOffset = 0f
                            scrollBehavior.state.contentOffset = 0f
                        } catch (_: Exception) {}
                    }
                }

                Scaffold(
                    topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        modifier = Modifier.fillMaxWidth(),
                                        text = stringResource(Res.string.ventas_title),
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleLarge,
                                        textAlign = if (onNavigateBack != null) TextAlign.Start else TextAlign.Center
                                    )
                                },
                                navigationIcon = {
                                    if (onNavigateBack != null) {
                                        IconButton(onClick = onNavigateBack) {
                                            Icon(
                                                painter = painterResource(Res.drawable.back),
                                                contentDescription = stringResource(Res.string.cancel)
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                                    titleContentColor = MaterialTheme.colorScheme.onBackground
                                ),
                                scrollBehavior = scrollBehavior
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = modifier
                            .fillMaxSize()
                            .then(
                                Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                            )
                            .then(
                                if (!isAndroid()) {
                                    Modifier
                                        .focusRequester(desktopFocusRequester)
                                        .focusable()
                                } else Modifier
                            )
                    ) { innerPadding ->
                        val pullToRefreshState = rememberPullToRefreshState()
                        PullToRefreshBox(
                            state = pullToRefreshState,
                            isRefreshing = state.isSyncing,
                            onRefresh = onRefresh,
                            indicator = {
                                PullToRefreshDefaults.LoadingIndicator(
                                    state = pullToRefreshState,
                                    isRefreshing = state.isSyncing,
                                    modifier = Modifier.align(Alignment.TopCenter)
                                )
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = innerPadding.calculateTopPadding())
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val containerWidth = maxWidth
                                val density = LocalDensity.current
                                val windowWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
                                val isNavigationRailHidden = windowWidth < AdaptiveBreakpoints.NavRailMinWidth
                                val canFitSingleRowFilters = containerWidth >= AdaptiveBreakpoints.FilterBarSingleRowMinWidth
                                val isTripleColumnKpi = containerWidth >= AdaptiveBreakpoints.TripleColumnKpiMinWidth
                                val isDualColumnKpi = containerWidth >= AdaptiveBreakpoints.DualColumnKpiMinWidth
                                val isWideComparison = containerWidth >= AdaptiveBreakpoints.MultiColumnContentMinWidth
                                val canFitSideBySideCharts = containerWidth >= AdaptiveBreakpoints.PaymentAndCategoryRowMinWidth
                                val isNavButtonsRow = containerWidth >= AdaptiveBreakpoints.NavButtonsRowMinWidth

                                val showDailySalesCard = !isSingleDaySelected(
                                    state.selectedPeriod,
                                    state.customStartDate,
                                    state.customEndDate
                                )
                                val visibleCards = remember(
                                    state.cardOrder,
                                    state.displayedShiftSummary != null,
                                    showDailySalesCard
                                ) {
                                    state.cardOrder.filter { card ->
                                        when (card) {
                                            VentasDashboardCard.SHIFT_DETAILS -> state.displayedShiftSummary != null
                                            VentasDashboardCard.DAILY_SALES -> showDailySalesCard
                                            else -> true
                                        }
                                    }
                                }

                                val coroutineScope = rememberCoroutineScope()
                                val haptic = LocalHapticFeedback.current
                                val hysteresisPx = remember(density) { with(density) { 20.dp.toPx() } }
                                val kpiHorizontalSpacingPx = remember(density) { with(density) { 12.dp.roundToPx() } }
                                val defaultHorizontalSpacingPx = remember(density) { with(density) { 16.dp.roundToPx() } }
                                val cardVerticalSpacingPx = remember(density) { with(density) { 12.dp.roundToPx() } }
                                val edgeScrollZonePx = remember(density) { with(density) { 72.dp.toPx() } }
                                val maxAutoScrollStepPx = remember(density) { with(density) { 16.dp.toPx() } }

                                var workingVisibleOrder by remember { mutableStateOf(visibleCards) }
                                var draggedCard by remember { mutableStateOf<VentasDashboardCard?>(null) }
                                var settlingCard by remember { mutableStateOf<VentasDashboardCard?>(null) }
                                var viewportPointerPos by remember { mutableStateOf(Offset.Zero) }
                                var dragPointerInGrid by remember { mutableStateOf(Offset.Zero) }
                                var grabFractionX by remember { mutableFloatStateOf(0.5f) }
                                var grabOffsetY by remember { mutableFloatStateOf(0f) }
                                var grabbedWidthPx by remember { mutableFloatStateOf(0f) }

                                var viewportCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                val latestVisibleCards by rememberUpdatedState(visibleCards)
                                val latestOnReorderCards by rememberUpdatedState(onReorderCards)

                                LaunchedEffect(visibleCards) {
                                    if (draggedCard == null) {
                                        workingVisibleOrder = visibleCards
                                    }
                                }

                                val itemBounds = remember { mutableStateMapOf<VentasDashboardCard, Rect>() }
                                val measuredHeights = remember { mutableStateMapOf<VentasDashboardCard, Int>() }
                                val cardAnimOffsets = remember {
                                    VentasDashboardCard.entries.associateWith {
                                        Animatable(Offset.Zero, Offset.VectorConverter)
                                    }
                                }

                                val latestLayoutFlags by rememberUpdatedState(
                                    VentasGridLayoutFlags(
                                        isNavButtonsRow = isNavButtonsRow,
                                        isTripleColumnKpi = isTripleColumnKpi,
                                        isDualColumnKpi = isDualColumnKpi,
                                        canFitSideBySideCharts = canFitSideBySideCharts
                                    )
                                )

                                fun viewportToGrid(viewportPos: Offset): Offset? {
                                    val vp = viewportCoords
                                    val gr = gridCoords
                                    return if (vp != null && gr != null && vp.isAttached && gr.isAttached) {
                                        gr.localPositionOf(vp, viewportPos)
                                    } else {
                                        null
                                    }
                                }

                                fun trySwapDraggedCard(activeCard: VentasDashboardCard, posInGrid: Offset) {
                                    val grWidth = gridCoords?.size?.width ?: return
                                    if (grWidth <= 0) return
                                    val currentRect = itemBounds[activeCard] ?: return
                                    val effGrab = Offset(
                                        x = currentRect.width * grabFractionX,
                                        y = grabOffsetY.coerceAtMost(currentRect.height)
                                    )
                                    val dragTopLeft = posInGrid - effGrab
                                    val dragCenter = Offset(
                                        x = dragTopLeft.x + currentRect.width * 0.5f,
                                        y = dragTopLeft.y + currentRect.height * 0.5f
                                    )
                                    val targetIdx = findBestVentasCardTargetIndex(
                                        cards = workingVisibleOrder,
                                        draggedCard = activeCard,
                                        dragCenter = dragCenter,
                                        grabbedWidth = grabbedWidthPx.takeIf { it > 0f } ?: currentRect.width,
                                        totalWidthPx = grWidth,
                                        heightsByCard = measuredHeights,
                                        flags = latestLayoutFlags,
                                        kpiHorizontalSpacingPx = kpiHorizontalSpacingPx,
                                        defaultHorizontalSpacingPx = defaultHorizontalSpacingPx,
                                        verticalSpacingPx = cardVerticalSpacingPx,
                                        hysteresisPx = hysteresisPx
                                    )
                                    if (targetIdx != null) {
                                        val fromIdx = workingVisibleOrder.indexOf(activeCard)
                                        if (fromIdx != -1 && fromIdx != targetIdx) {
                                            val updated = workingVisibleOrder.toMutableList()
                                            val moved = updated.removeAt(fromIdx)
                                            updated.add(targetIdx, moved)
                                            workingVisibleOrder = updated
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }

                                val activeDragged = draggedCard
                                if (activeDragged != null) {
                                    LaunchedEffect(activeDragged) {
                                        while (true) {
                                            withFrameNanos { }
                                            val vpHeight = viewportCoords?.size?.height?.toFloat() ?: 0f
                                            if (vpHeight <= 0f) continue
                                            val pointerY = viewportPointerPos.y
                                            val scrollDelta = when {
                                                pointerY < edgeScrollZonePx -> {
                                                    val fraction = ((edgeScrollZonePx - pointerY) / edgeScrollZonePx).coerceIn(0f, 1f)
                                                    -maxAutoScrollStepPx * fraction
                                                }
                                                pointerY > vpHeight - edgeScrollZonePx -> {
                                                    val fraction = ((pointerY - (vpHeight - edgeScrollZonePx)) / edgeScrollZonePx).coerceIn(0f, 1f)
                                                    maxAutoScrollStepPx * fraction
                                                }
                                                else -> 0f
                                            }
                                            if (abs(scrollDelta) > 0.5f) {
                                                val consumed = mainScrollState.scrollBy(scrollDelta)
                                                if (abs(consumed) > 0.1f) {
                                                    val updatedGridPos = dragPointerInGrid + Offset(0f, consumed)
                                                    dragPointerInGrid = updatedGridPos
                                                    trySwapDraggedCard(activeDragged, updatedGridPos)
                                                }
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onGloballyPositioned { viewportCoords = it }
                                        .then(
                                            if (draggedCard != null) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier
                                        )
                                        .pointerInput(Unit) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(
                                                    requireUnconsumed = false,
                                                    pass = PointerEventPass.Initial
                                                )
                                                val downViewportPos = down.position
                                                val downGridPos = viewportToGrid(downViewportPos) ?: return@awaitEachGesture
                                                val hitCard = workingVisibleOrder.firstOrNull { card ->
                                                    itemBounds[card]?.contains(downGridPos) == true
                                                } ?: return@awaitEachGesture

                                                val touchSlop = viewConfiguration.touchSlop
                                                val holdTimeoutMillis = if (down.type == PointerType.Touch) {
                                                    viewConfiguration.longPressTimeoutMillis
                                                } else {
                                                    minOf(viewConfiguration.longPressTimeoutMillis, 380L)
                                                }

                                                var currentViewportPos = downViewportPos
                                                val aborted = withTimeoutOrNull(holdTimeoutMillis) {
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                            ?: return@withTimeoutOrNull true
                                                        if (!change.pressed || change.isConsumed) {
                                                            return@withTimeoutOrNull true
                                                        }
                                                        if ((change.position - downViewportPos).getDistance() > touchSlop) {
                                                            return@withTimeoutOrNull true
                                                        }
                                                        currentViewportPos = change.position
                                                    }
                                                    @Suppress("UNREACHABLE_CODE")
                                                    true
                                                }
                                                if (aborted != null) return@awaitEachGesture

                                                val startGridPos = viewportToGrid(currentViewportPos) ?: return@awaitEachGesture
                                                val startRect = itemBounds[hitCard] ?: return@awaitEachGesture

                                                grabbedWidthPx = startRect.width
                                                grabFractionX = ((startGridPos.x - startRect.left) / startRect.width.coerceAtLeast(1f))
                                                    .coerceIn(0f, 1f)
                                                grabOffsetY = (startGridPos.y - startRect.top)
                                                    .coerceIn(0f, startRect.height.coerceAtLeast(1f))
                                                settlingCard = null
                                                cardAnimOffsets[hitCard]?.let { anim ->
                                                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                        anim.snapTo(Offset.Zero)
                                                    }
                                                }
                                                viewportPointerPos = currentViewportPos
                                                dragPointerInGrid = startGridPos
                                                draggedCard = hitCard
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                            ?: break

                                                        event.changes.forEach { it.consume() }

                                                        if (!change.pressed) {
                                                            break
                                                        }

                                                        viewportPointerPos = change.position
                                                        val posInGrid = viewportToGrid(change.position) ?: continue
                                                        dragPointerInGrid = posInGrid
                                                        trySwapDraggedCard(hitCard, posInGrid)
                                                    }
                                                } finally {
                                                    val finalRect = itemBounds[hitCard]
                                                    if (finalRect != null) {
                                                        val effGrab = Offset(
                                                            x = finalRect.width * grabFractionX,
                                                            y = grabOffsetY.coerceAtMost(finalRect.height)
                                                        )
                                                        val finalVisualOffset = (dragPointerInGrid - effGrab) - finalRect.topLeft
                                                        settlingCard = hitCard
                                                        cardAnimOffsets[hitCard]?.let { anim ->
                                                            coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                                anim.snapTo(finalVisualOffset)
                                                                anim.animateTo(
                                                                    Offset.Zero,
                                                                    spring(
                                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                                        stiffness = Spring.StiffnessMedium
                                                                    )
                                                                )
                                                                if (settlingCard == hitCard) {
                                                                    settlingCard = null
                                                                }
                                                            }
                                                        }
                                                    }
                                                    draggedCard = null
                                                    if (workingVisibleOrder != latestVisibleCards) {
                                                        latestOnReorderCards(workingVisibleOrder)
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(
                                                state = mainScrollState,
                                                enabled = draggedCard == null
                                            )
                                            .padding(horizontal = 16.dp)
                                            .padding(bottom = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Banner de Éxito / Feedback de Acciones de Turno
                                        if (state.shiftActionSuccess != null) {
                                            Surface(
                                                color = Color(0xFF10B981).copy(alpha = 0.15f),
                                                shape = MaterialTheme.shapes.medium,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        painter = painterResource(Res.drawable.check),
                                                        contentDescription = null,
                                                        tint = Color(0xFF10B981),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = state.shiftActionSuccess,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF047857)
                                                    )
                                                }
                                            }
                                        }

                                        // Period Filter Selector
                                        if (!canFitSingleRowFilters) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                ShiftFilterDropdown(
                                                    shifts = state.shiftsForSelectedPeriod,
                                                    selectedShiftId = state.selectedShiftId,
                                                    onSelectShiftFilter = onSelectShiftFilter,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .widthIn(max = 500.dp)
                                                )
                                                Spacer(modifier = Modifier.height(12.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    SalesPeriodPresetButtons(
                                                        selectedPeriod = state.selectedPeriod,
                                                        onSelectPeriod = onSelectPeriod
                                                    )
                                                }
                                                if (state.selectedPeriod == SalesPeriodPreset.RANGO && state.customStartDate != null && state.customEndDate != null) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    SalesPeriodRangeBadge(
                                                        startDate = state.customStartDate,
                                                        endDate = state.customEndDate,
                                                        onClick = onOpenDateRangePicker
                                                    )
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ShiftFilterDropdown(
                                                        shifts = state.shiftsForSelectedPeriod,
                                                        selectedShiftId = state.selectedShiftId,
                                                        onSelectShiftFilter = onSelectShiftFilter,
                                                        modifier = Modifier
                                                            .weight(1f, fill = false)
                                                            .widthIn(min = 220.dp, max = 360.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(
                                                        horizontalAlignment = Alignment.End,
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        SalesPeriodPresetButtons(
                                                            selectedPeriod = state.selectedPeriod,
                                                            onSelectPeriod = onSelectPeriod
                                                        )
                                                        if (state.selectedPeriod == SalesPeriodPreset.RANGO && state.customStartDate != null && state.customEndDate != null) {
                                                            SalesPeriodRangeBadge(
                                                                startDate = state.customStartDate,
                                                                endDate = state.customEndDate,
                                                                onClick = onOpenDateRangePicker
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        val topProductsPreview = remember(state.topSellers) { state.topSellers.take(5) }
                                        val lastSalesPreview = remember(state.recentSales) { state.recentSales.take(5) }
                                        val activeSalesCount = remember(state.recentSales) { state.recentSales.count { !it.isCancelled } }
                                        val totalSoldPieces = remember(state.soldProducts) { state.soldProducts.sumOf { it.totalUnidades } }
                                        val currentLayoutFlags = VentasGridLayoutFlags(
                                            isNavButtonsRow = isNavButtonsRow,
                                            isTripleColumnKpi = isTripleColumnKpi,
                                            isDualColumnKpi = isDualColumnKpi,
                                            canFitSideBySideCharts = canFitSideBySideCharts
                                        )
                                        val effectiveSpans = remember(workingVisibleOrder, currentLayoutFlags) {
                                            computeEffectiveCardSpans(workingVisibleOrder, currentLayoutFlags)
                                        }

                                        VentasDashboardGridLayout(
                                            cards = workingVisibleOrder,
                                            spans = effectiveSpans,
                                            kpiHorizontalSpacing = 12.dp,
                                            defaultHorizontalSpacing = 16.dp,
                                            verticalSpacing = 12.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onGloballyPositioned { gridCoords = it }
                                        ) {
                                            workingVisibleOrder.forEach { card ->
                                                key(card) {
                                                    val isDragged = draggedCard == card
                                                    val isSettling = settlingCard == card
                                                    val animOffset = cardAnimOffsets.getValue(card)
                                                    var lastPlacedTopLeft by remember { mutableStateOf<Offset?>(null) }

                                                    val dragScale by animateFloatAsState(
                                                        targetValue = if (isDragged) 1.025f else 1f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        ),
                                                        label = "ventasCardDragScale"
                                                    )
                                                    val dragElevation by animateDpAsState(
                                                        targetValue = if (isDragged) 12.dp else 0.dp,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        ),
                                                        label = "ventasCardDragElevation"
                                                    )
                                                    val cardShape = ShapeDefaults.cardShape

                                                    Box(
                                                        propagateMinConstraints = true,
                                                        modifier = Modifier
                                                            .onPlaced { coords ->
                                                                val rect = coords.boundsInParent()
                                                                itemBounds[card] = rect
                                                                measuredHeights[card] = coords.size.height
                                                                val newTopLeft = rect.topLeft
                                                                val prevTopLeft = lastPlacedTopLeft
                                                                lastPlacedTopLeft = newTopLeft
                                                                if (prevTopLeft != null &&
                                                                    prevTopLeft != newTopLeft &&
                                                                    draggedCard != null &&
                                                                    draggedCard != card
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
                                                            .zIndex(
                                                                when {
                                                                    isDragged -> 20f
                                                                    isSettling -> 10f
                                                                    else -> 0f
                                                                }
                                                            )
                                                            .graphicsLayer {
                                                                val translation = if (isDragged) {
                                                                    val currentRect = itemBounds[card]
                                                                    val slotTopLeft = currentRect?.topLeft ?: Offset.Zero
                                                                    val effGrab = if (currentRect != null) {
                                                                        Offset(
                                                                            x = currentRect.width * grabFractionX,
                                                                            y = grabOffsetY.coerceAtMost(currentRect.height)
                                                                        )
                                                                    } else {
                                                                        Offset.Zero
                                                                    }
                                                                    (dragPointerInGrid - effGrab) - slotTopLeft
                                                                } else {
                                                                    animOffset.value
                                                                }
                                                                translationX = translation.x
                                                                translationY = translation.y
                                                                scaleX = dragScale
                                                                scaleY = dragScale
                                                                shadowElevation = dragElevation.toPx()
                                                                shape = cardShape
                                                                clip = false
                                                            }
                                                            .then(
                                                                if (isDragged) {
                                                                    Modifier.border(
                                                                        width = 2.dp,
                                                                        color = MaterialTheme.colorScheme.primary,
                                                                        shape = cardShape
                                                                    )
                                                                } else Modifier
                                                            )
                                                    ) {
                                                        when (card) {
                                                            VentasDashboardCard.SHIFT_DETAILS -> {
                                                                val shiftSummary = state.displayedShiftSummary
                                                                if (shiftSummary != null) {
                                                                    val isCurrentDeviceOpenShift = !shiftSummary.shift.isClosed &&
                                                                        state.activeShift?.id == shiftSummary.shift.id
                                                                    ShiftDetailsCard(
                                                                        summary = shiftSummary,
                                                                        isCurrentDeviceOpenShift = isCurrentDeviceOpenShift,
                                                                        showCashMovementButtons = isNavigationRailHidden && isCurrentDeviceOpenShift,
                                                                        isWide = isWideComparison,
                                                                        onOpenInflowDialog = onOpenInflowDialog,
                                                                        onOpenOutflowDialog = onOpenOutflowDialog,
                                                                        onOpenCloseShiftDialog = onOpenCloseShiftDialog,
                                                                        modifier = Modifier.fillMaxWidth()
                                                                    )
                                                                }
                                                            }

                                                            VentasDashboardCard.SOLD_PRODUCTS -> {
                                                                SoldProductsNavButton(
                                                                    soldProductsCount = state.soldProducts.size,
                                                                    totalPieces = totalSoldPieces,
                                                                    topProducts = topProductsPreview,
                                                                    onClick = {
                                                                        if (subBackStack.lastOrNull() != VentasSubRoute.ProductosVendidos) {
                                                                            subBackStack.add(VentasSubRoute.ProductosVendidos)
                                                                        }
                                                                    },
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.SALES_HISTORY -> {
                                                                SalesHistoryNavButton(
                                                                    salesCount = state.recentSales.size,
                                                                    activeSalesCount = activeSalesCount,
                                                                    lastSales = lastSalesPreview,
                                                                    onSaleClick = onSelectSaleForDetail,
                                                                    onClick = {
                                                                        if (subBackStack.lastOrNull() != VentasSubRoute.HistorialVentas) {
                                                                            subBackStack.add(VentasSubRoute.HistorialVentas)
                                                                        }
                                                                    },
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.KPI_TOTAL_SALES -> {
                                                                KpiCard(
                                                                    title = stringResource(Res.string.kpi_total_sales),
                                                                    value = "$${state.summary.totalVentas.toString().formatPrice()}",
                                                                    subtitle = if (state.summary.totalSinDescuento > state.summary.totalVentas) {
                                                                        stringResource(Res.string.kpi_without_discount, state.summary.totalSinDescuento.toString().formatPrice())
                                                                    } else stringResource(Res.string.kpi_gross_total),
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.KPI_NET_PROFIT -> {
                                                                KpiCard(
                                                                    title = stringResource(Res.string.kpi_net_profit),
                                                                    value = "$${state.summary.totalGanancia.toString().formatPrice()}",
                                                                    subtitle = stringResource(Res.string.kpi_margin, state.summary.porcentajeGanancia.toString().formatPrice()),
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.KPI_ISSUED_TICKETS -> {
                                                                KpiCard(
                                                                    title = stringResource(Res.string.kpi_issued_tickets),
                                                                    value = formatWithThousandsSeparator(state.summary.totalTicketCount.toString()),
                                                                    subtitle = stringResource(Res.string.kpi_average_ticket, state.summary.promedioTicket.toString().formatPrice()),
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.DAILY_SALES -> {
                                                                DailySalesCard(
                                                                    metrics = state.dailySalesMetrics,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.PAYMENT_METHODS -> {
                                                                PaymentMethodsCard(
                                                                    metrics = state.paymentMethodMetrics,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.CATEGORY_SALES -> {
                                                                CategorySalesCard(
                                                                    metrics = state.categorySalesMetrics,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            VentasDashboardCard.DELIVERY_COMPARISON -> {
                                                                DeliveryVsLocalComparisonCard(
                                                                    metric = state.deliveryComparison,
                                                                    isWide = isWideComparison,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                AppVerticalScrollbar(
                                    scrollState = mainScrollState,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .padding(vertical = 4.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        )

    // Date Range Picker Dialog
    if (state.showDateRangePicker) {
        DateRangePickerDialog(
            initialStartDateMillis = state.customStartDate,
            initialEndDateMillis = state.customEndDate,
            onDismissRequest = onDismissDateRangePicker,
            onDateRangeSelected = onSetCustomDateRange
        )
    }

    // Ticket Detail Dialog
    state.selectedSaleDetails?.let { (sale, items) ->
        SaleDetailDialog(
            sale = sale,
            items = items,
            onDismiss = { onSelectSaleForDetail(null) },
            onCancelSale = { onOpenCancelSaleDialog(sale) },
            onReprintReceipt = { onReprintSaleReceipt(sale, items) },
            onAddToTicket = onAddSaleToTicket?.let { callback -> { callback(items) } }
        )
    }

    // Cancel Sale Confirmation Dialog
    state.saleToCancel?.let { sale ->
        CancelSaleConfirmationDialog(
            sale = sale,
            isCancelling = state.isCancellingSale,
            onConfirm = { onConfirmCancelSale(sale) },
            onDismiss = onDismissCancelSaleDialog
        )
    }

    // Cash Movement Dialogs (Entrada / Salida)
    com.dnavarro.poskmp.ui.turnos.CashMovementDialogs(
        showInflowDialog = state.showInflowDialog,
        showOutflowDialog = state.showOutflowDialog,
        isLoading = state.isRecordingMovement,
        errorMessage = state.shiftActionError,
        movements = state.activeShiftMovements,
        onRecordMovement = onRecordCashMovement,
        onDismiss = onDismissShiftDialogs
    )

    // Close Shift Dialog
    if (state.showCloseShiftDialog && state.shiftSummary != null) {
        com.dnavarro.poskmp.ui.turnos.CloseShiftDialog(
            summary = state.shiftSummary,
            isClosing = state.isClosingShift,
            errorMessage = state.shiftActionError,
            onConfirmClose = onCloseShift,
            onDismiss = onDismissShiftDialogs
        )
    }
}

internal data class VentasGridLayoutFlags(
    val isNavButtonsRow: Boolean,
    val isTripleColumnKpi: Boolean,
    val isDualColumnKpi: Boolean,
    val canFitSideBySideCharts: Boolean
)

internal fun computeEffectiveCardSpans(
    cards: List<VentasDashboardCard>,
    flags: VentasGridLayoutFlags
): List<Int> {
    if (cards.isEmpty()) return emptyList()
    val spans = IntArray(cards.size) { index ->
        when (cards[index]) {
            VentasDashboardCard.SHIFT_DETAILS,
            VentasDashboardCard.DAILY_SALES,
            VentasDashboardCard.DELIVERY_COMPARISON -> 6

            VentasDashboardCard.SOLD_PRODUCTS,
            VentasDashboardCard.SALES_HISTORY -> if (flags.isNavButtonsRow) 3 else 6

            VentasDashboardCard.PAYMENT_METHODS,
            VentasDashboardCard.CATEGORY_SALES -> if (flags.canFitSideBySideCharts) 3 else 6

            VentasDashboardCard.KPI_TOTAL_SALES,
            VentasDashboardCard.KPI_NET_PROFIT,
            VentasDashboardCard.KPI_ISSUED_TICKETS -> when {
                flags.isTripleColumnKpi -> 2
                flags.isDualColumnKpi -> 3
                else -> 6
            }
        }
    }

    if (flags.isDualColumnKpi && !flags.isTripleColumnKpi) {
        var i = 0
        while (i < cards.size) {
            if (cards[i].isKpi) {
                val runStart = i
                while (i < cards.size && cards[i].isKpi) {
                    i++
                }
                val runLength = i - runStart
                if (runLength % 2 == 1) {
                    spans[runStart] = 6
                }
            } else {
                i++
            }
        }
    }

    return spans.toList()
}

internal fun packVentasDashboardRows(
    cards: List<VentasDashboardCard>,
    spans: List<Int>
): List<List<Int>> {
    if (cards.isEmpty()) return emptyList()
    val rows = mutableListOf<MutableList<Int>>()
    var currentRow = mutableListOf<Int>()
    var currentSpanSum = 0

    for (index in cards.indices) {
        val span = spans.getOrElse(index) { 6 }.coerceIn(1, 6)
        if (currentRow.isNotEmpty() && currentSpanSum + span > 6) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            currentSpanSum = 0
        }
        currentRow.add(index)
        currentSpanSum += span
    }
    if (currentRow.isNotEmpty()) {
        rows.add(currentRow)
    }
    return rows
}

private fun computeRowItemWidths(
    rowIndices: List<Int>,
    spans: List<Int>,
    totalWidthPx: Int,
    spacingPx: Int
): IntArray {
    val count = rowIndices.size
    if (count == 0) return IntArray(0)
    val availableWidth = (totalWidthPx - spacingPx * (count - 1)).coerceAtLeast(0)
    val spanSum = rowIndices.sumOf { spans[it] }.coerceAtLeast(1)
    val widths = IntArray(count)
    var allocated = 0
    for (pos in 0 until count) {
        val w = if (pos == count - 1) {
            (availableWidth - allocated).coerceAtLeast(0)
        } else {
            ((availableWidth.toLong() * spans[rowIndices[pos]]) / spanSum).toInt().coerceAtLeast(0)
        }
        widths[pos] = w
        allocated += w
    }
    return widths
}

internal data class SimulatedCardSlot(
    val rect: Rect,
    val rowTop: Float,
    val rowBottom: Float
)

internal fun simulatePackedCardSlots(
    cards: List<VentasDashboardCard>,
    spans: List<Int>,
    totalWidthPx: Int,
    heightsByCard: Map<VentasDashboardCard, Int>,
    kpiHorizontalSpacingPx: Int,
    defaultHorizontalSpacingPx: Int,
    verticalSpacingPx: Int
): Map<VentasDashboardCard, SimulatedCardSlot> {
    if (cards.isEmpty()) return emptyMap()
    val rows = packVentasDashboardRows(cards, spans)
    val result = LinkedHashMap<VentasDashboardCard, SimulatedCardSlot>(cards.size)
    var currentY = 0
    val fallbackHeight = 140

    rows.forEachIndexed { rowIdx, rowIndices ->
        val rowSpacingPx = if (rowIndices.all { cards[it].isKpi }) {
            kpiHorizontalSpacingPx
        } else {
            defaultHorizontalSpacingPx
        }
        val widths = computeRowItemWidths(rowIndices, spans, totalWidthPx, rowSpacingPx)
        val equalizeHeight = rowIndices.size > 1 && rowIndices.all { cards[it].supportsIntrinsicRowHeight }
        val rowMaxHeight = rowIndices.maxOf { heightsByCard[cards[it]] ?: fallbackHeight }
        val rowTop = currentY.toFloat()
        val rowBottom = (currentY + rowMaxHeight).toFloat()

        var currentX = 0
        rowIndices.forEachIndexed { pos, cardIdx ->
            val card = cards[cardIdx]
            val w = widths[pos]
            val rawH = heightsByCard[card] ?: fallbackHeight
            val h = if (equalizeHeight) rowMaxHeight else rawH
            result[card] = SimulatedCardSlot(
                rect = Rect(
                    left = currentX.toFloat(),
                    top = rowTop,
                    right = (currentX + w).toFloat(),
                    bottom = (currentY + h).toFloat()
                ),
                rowTop = rowTop,
                rowBottom = rowBottom
            )
            currentX += w + rowSpacingPx
        }
        currentY += rowMaxHeight
        if (rowIdx < rows.lastIndex) {
            currentY += verticalSpacingPx
        }
    }
    return result
}

internal fun simulatePackedCardRects(
    cards: List<VentasDashboardCard>,
    spans: List<Int>,
    totalWidthPx: Int,
    heightsByCard: Map<VentasDashboardCard, Int>,
    kpiHorizontalSpacingPx: Int,
    defaultHorizontalSpacingPx: Int,
    verticalSpacingPx: Int
): Map<VentasDashboardCard, Rect> = simulatePackedCardSlots(
    cards = cards,
    spans = spans,
    totalWidthPx = totalWidthPx,
    heightsByCard = heightsByCard,
    kpiHorizontalSpacingPx = kpiHorizontalSpacingPx,
    defaultHorizontalSpacingPx = defaultHorizontalSpacingPx,
    verticalSpacingPx = verticalSpacingPx
).mapValues { it.value.rect }

internal fun findBestVentasCardTargetIndex(
    cards: List<VentasDashboardCard>,
    draggedCard: VentasDashboardCard,
    dragCenter: Offset,
    grabbedWidth: Float,
    totalWidthPx: Int,
    heightsByCard: Map<VentasDashboardCard, Int>,
    flags: VentasGridLayoutFlags,
    kpiHorizontalSpacingPx: Int,
    defaultHorizontalSpacingPx: Int,
    verticalSpacingPx: Int,
    hysteresisPx: Float
): Int? {
    val fromIndex = cards.indexOf(draggedCard)
    if (fromIndex == -1 || cards.size <= 1 || totalWidthPx <= 0) return null

    fun scoreCandidate(candidateOrder: List<VentasDashboardCard>): Float {
        val candidateSpans = computeEffectiveCardSpans(candidateOrder, flags)
        val slots = simulatePackedCardSlots(
            cards = candidateOrder,
            spans = candidateSpans,
            totalWidthPx = totalWidthPx,
            heightsByCard = heightsByCard,
            kpiHorizontalSpacingPx = kpiHorizontalSpacingPx,
            defaultHorizontalSpacingPx = defaultHorizontalSpacingPx,
            verticalSpacingPx = verticalSpacingPx
        )
        val slot = slots[draggedCard] ?: return Float.MAX_VALUE
        val slotRect = slot.rect
        val halfGrabW = (grabbedWidth * 0.5f).coerceAtMost(slotRect.width * 0.5f)
        val anchorX = if (slotRect.width > grabbedWidth && grabbedWidth > 0f) {
            dragCenter.x.coerceIn(slotRect.left + halfGrabW, slotRect.right - halfGrabW)
        } else {
            slotRect.center.x
        }
        val halfCardH = (slotRect.height * 0.5f).coerceAtMost((slot.rowBottom - slot.rowTop) * 0.5f)
        val anchorY = if (slot.rowBottom - slot.rowTop > slotRect.height) {
            dragCenter.y.coerceIn(slot.rowTop + halfCardH, slot.rowBottom - halfCardH)
        } else {
            slotRect.center.y
        }
        val weightedDx = (anchorX - dragCenter.x) * 0.45f
        val dy = anchorY - dragCenter.y
        return hypot(weightedDx, dy)
    }

    val currentDist = scoreCandidate(cards)
    var bestIndex = fromIndex
    var bestDist = currentDist

    for (targetIndex in cards.indices) {
        if (targetIndex == fromIndex) continue
        val candidate = cards.toMutableList().apply {
            val moved = removeAt(fromIndex)
            add(targetIndex, moved)
        }
        val dist = scoreCandidate(candidate)
        if (dist < bestDist) {
            bestDist = dist
            bestIndex = targetIndex
        }
    }

    return if (bestIndex != fromIndex && bestDist + hysteresisPx < currentDist) {
        bestIndex
    } else {
        null
    }
}

@Composable
private fun VentasDashboardGridLayout(
    cards: List<VentasDashboardCard>,
    spans: List<Int>,
    kpiHorizontalSpacing: Dp,
    defaultHorizontalSpacing: Dp,
    verticalSpacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        if (measurables.isEmpty() || cards.isEmpty()) {
            return@Layout layout(constraints.minWidth, constraints.minHeight) {}
        }

        val totalWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            constraints.minWidth
        }
        val kpiSpacingPx = kpiHorizontalSpacing.roundToPx()
        val defaultSpacingPx = defaultHorizontalSpacing.roundToPx()
        val verticalSpacingPx = verticalSpacing.roundToPx()

        val activeCards = if (cards.size <= measurables.size) cards else cards.take(measurables.size)
        val rows = packVentasDashboardRows(activeCards, spans)

        data class PlacedItem(val index: Int, val placeable: androidx.compose.ui.layout.Placeable, val x: Int, val y: Int)
        val placedItems = ArrayList<PlacedItem>(measurables.size)
        var currentY = 0

        rows.forEachIndexed { rowIdx, rowIndices ->
            val rowSpacingPx = if (rowIndices.all { activeCards[it].isKpi }) {
                kpiSpacingPx
            } else {
                defaultSpacingPx
            }
            val widths = computeRowItemWidths(rowIndices, spans, totalWidth, rowSpacingPx)
            val equalizeHeight = rowIndices.size > 1 && rowIndices.all { activeCards[it].supportsIntrinsicRowHeight }
            val targetMinHeight = if (equalizeHeight) {
                rowIndices.withIndex().maxOf { (pos, idx) ->
                    measurables[idx].minIntrinsicHeight(widths[pos])
                }
            } else {
                0
            }

            val rowPlaceables = rowIndices.withIndex().map { (pos, idx) ->
                val w = widths[pos]
                measurables[idx].measure(
                    Constraints(
                        minWidth = w,
                        maxWidth = w,
                        minHeight = targetMinHeight
                    )
                )
            }
            val rowHeight = rowPlaceables.maxOfOrNull { it.height } ?: 0
            var currentX = 0
            rowIndices.forEachIndexed { pos, idx ->
                val placeable = rowPlaceables[pos]
                placedItems.add(PlacedItem(idx, placeable, currentX, currentY))
                currentX += widths[pos] + rowSpacingPx
            }
            currentY += rowHeight
            if (rowIdx < rows.lastIndex) {
                currentY += verticalSpacingPx
            }
        }

        val finalHeight = currentY.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(totalWidth, finalHeight) {
            placedItems.forEach { item ->
                item.placeable.place(item.x, item.y)
            }
        }
    }
}

@Composable
private fun DateRangePickerDialog(
    onDismissRequest: () -> Unit,
    onDateRangeSelected: (startDateMillis: Long, endDateMillis: Long) -> Unit,
    initialStartDateMillis: Long? = null,
    initialEndDateMillis: Long? = null
) {
    val todayUtcMillis = remember {
        java.time.LocalDate.now().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val currentYear = remember { java.time.LocalDate.now().year }

    val pastOrPresentSelectableDates = remember(todayUtcMillis, currentYear) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis <= todayUtcMillis
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year <= currentYear
            }
        }
    }

    val startDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialStartDateMillis?.let {
            val millis = java.time.Instant.ofEpochMilli(it)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .atStartOfDay(java.time.ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
            millis.coerceAtMost(todayUtcMillis)
        } ?: todayUtcMillis,
        selectableDates = pastOrPresentSelectableDates,
        yearRange = 2020..currentYear
    )

    val endDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialEndDateMillis?.let {
            val millis = java.time.Instant.ofEpochMilli(it)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .atStartOfDay(java.time.ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
            millis.coerceAtMost(todayUtcMillis)
        } ?: todayUtcMillis,
        selectableDates = pastOrPresentSelectableDates,
        yearRange = 2020..currentYear
    )

    var activeDateStep by remember { mutableIntStateOf(0) } // 0: Start Date, 1: End Date

    val acceptButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (!isAndroid()) {
            delay(100.milliseconds)
            try {
                acceptButtonFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    AppDatePickerDialog(
        onDismissRequest = onDismissRequest,
        shape = ShapeDefaults.cardShape,
        colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.then(
            if (!isAndroid()) {
                Modifier
                    .focusable()
                    .onPreviewKeyEvent { keyEvent ->
                        keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                            Key.Enter, Key.NumPadEnter -> {
                                val startUtc = startDatePickerState.selectedDateMillis
                                val endUtc = endDatePickerState.selectedDateMillis ?: startUtc
                                if (startUtc != null && endUtc != null &&
                                    startUtc <= todayUtcMillis &&
                                    endUtc <= todayUtcMillis
                                ) {
                                    val (startLocal, endLocal) = convertUtcDatesToLocalMillis(startUtc, endUtc)
                                    onDateRangeSelected(startLocal, endLocal)
                                    true
                                } else false
                            }
                            else -> false
                        }
                    }
            } else Modifier
        ),
        confirmButton = {
            TextButton(
                onClick = {
                    val startUtc = startDatePickerState.selectedDateMillis
                    val endUtc = endDatePickerState.selectedDateMillis ?: startUtc
                    if (startUtc != null && endUtc != null) {
                        val (startLocal, endLocal) = convertUtcDatesToLocalMillis(startUtc, endUtc)
                        onDateRangeSelected(startLocal, endLocal)
                    }
                },
                modifier = if (!isAndroid()) Modifier.focusRequester(acceptButtonFocusRequester) else Modifier,
                enabled = startDatePickerState.selectedDateMillis != null &&
                        endDatePickerState.selectedDateMillis != null &&
                        startDatePickerState.selectedDateMillis!! <= todayUtcMillis &&
                        endDatePickerState.selectedDateMillis!! <= todayUtcMillis
            ) {
                Text(
                    if (isAndroid()) stringResource(Res.string.accept_button)
                    else "${stringResource(Res.string.accept_button)} (Enter)"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.cancel))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(Res.string.select_date_range_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                ToggleButton(
                    checked = activeDateStep == 0,
                    onCheckedChange = { activeDateStep = 0 },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(Res.string.date_range_start_label),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = startDatePickerState.selectedDateMillis?.let { formatDateDisplayUtc(it) } ?: "--/--/----",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                ToggleButton(
                    checked = activeDateStep == 1,
                    onCheckedChange = { activeDateStep = 1 },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(Res.string.date_range_end_label),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = endDatePickerState.selectedDateMillis?.let { formatDateDisplayUtc(it) } ?: "--/--/----",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            DatePicker(
                state = if (activeDateStep == 0) startDatePickerState else endDatePickerState,
                title = null,
                headline = null,
                showModeToggle = true
            )
        }
    }
}

private fun convertUtcDatesToLocalMillis(utcStartMillis: Long, utcEndMillis: Long): Pair<Long, Long> {
    val startLocalDate = java.time.Instant.ofEpochMilli(utcStartMillis)
        .atZone(java.time.ZoneOffset.UTC)
        .toLocalDate()
    val endLocalDate = java.time.Instant.ofEpochMilli(utcEndMillis)
        .atZone(java.time.ZoneOffset.UTC)
        .toLocalDate()

    val (earlierDate, laterDate) = if (startLocalDate.isAfter(endLocalDate)) {
        Pair(endLocalDate, startLocalDate)
    } else {
        Pair(startLocalDate, endLocalDate)
    }

    val startMillis = earlierDate.atStartOfDay(java.time.ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    val endMillis = laterDate.atTime(23, 59, 59, 999_000_000)
        .atZone(java.time.ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    return Pair(startMillis, endMillis)
}

private val DATE_DISPLAY_FORMATTER = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun formatDateDisplayUtc(utcEpochMillis: Long): String {
    return java.time.Instant.ofEpochMilli(utcEpochMillis)
        .atZone(java.time.ZoneOffset.UTC)
        .toLocalDate()
        .format(DATE_DISPLAY_FORMATTER)
}

private fun formatDateDisplay(epochMillis: Long): String {
    return java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
        .format(DATE_DISPLAY_FORMATTER)
}

private fun isSingleDaySelected(
    selectedPeriod: SalesPeriodPreset,
    customStartDate: Long?,
    customEndDate: Long?
): Boolean = when (selectedPeriod) {
    SalesPeriodPreset.HOY, SalesPeriodPreset.AYER -> true
    SalesPeriodPreset.ULTIMOS_7_DIAS, SalesPeriodPreset.ULTIMAS_4_SEMANAS -> false
    SalesPeriodPreset.RANGO -> {
        if (customStartDate == null || customEndDate == null) {
            false
        } else {
            val zone = java.time.ZoneId.systemDefault()
            val startDate = java.time.Instant.ofEpochMilli(customStartDate).atZone(zone).toLocalDate()
            val endDate = java.time.Instant.ofEpochMilli(customEndDate).atZone(zone).toLocalDate()
            startDate == endDate
        }
    }
}

private fun formatShiftDisplay(shift: CashierShift): String {
    return formatShiftInterval(
        startTime = shift.startTime,
        endTime = shift.endTime,
        isClosed = shift.isClosed,
        cashierName = shift.cashierName
    )
}

@Composable
private fun ShiftFilterDropdown(
    shifts: List<CashierShift>,
    selectedShiftId: String?,
    onSelectShiftFilter: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var shiftDropdownExpanded by remember { mutableStateOf(false) }
    val selectedShift = shifts.firstOrNull { it.id == selectedShiftId }
    val selectedShiftLabel = if (selectedShift != null) {
        formatShiftDisplay(selectedShift)
    } else {
        stringResource(Res.string.all_shifts_option)
    }

    ExposedDropdownMenuBox(
        expanded = shiftDropdownExpanded,
        onExpandedChange = { shiftDropdownExpanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedShiftLabel,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            maxLines = 1,
            label = {
                Text(
                    text = stringResource(Res.string.shift_filter_label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = shiftDropdownExpanded) },
            leadingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.person),
                    contentDescription = null,
                    tint = if (selectedShift != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                .pointerHoverIcon(PointerIcon.Hand, overrideDescendants = true)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(pass = PointerEventPass.Initial).consume()
                    }
                }
        )

        AppExposedDropdownMenu(
            expanded = shiftDropdownExpanded,
            onDismissRequest = { shiftDropdownExpanded = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(Res.string.all_shifts_option),
                        fontWeight = if (selectedShiftId == null) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedShiftId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                },
                onClick = {
                    onSelectShiftFilter(null)
                    shiftDropdownExpanded = false
                },
                leadingIcon = {
                    if (selectedShiftId == null) {
                        Icon(
                            painter = painterResource(Res.drawable.check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )

            if (shifts.isNotEmpty()) {
                HorizontalDivider()
            }

            shifts.forEach { shift ->
                val isCurrent = shift.id == selectedShiftId
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = formatShiftDisplay(shift),
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (!shift.isClosed) {
                                Text(
                                    text = stringResource(Res.string.shift_status_open),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelectShiftFilter(shift.id)
                        shiftDropdownExpanded = false
                    },
                    leadingIcon = {
                        if (isCurrent) {
                            Icon(
                                painter = painterResource(Res.drawable.check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SalesPeriodPresetButtons(
    selectedPeriod: SalesPeriodPreset,
    onSelectPeriod: (SalesPeriodPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = SalesPeriodPreset.entries
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        presets.forEachIndexed { index, preset ->
            val isSelected = selectedPeriod == preset
            ToggleButton(
                checked = isSelected,
                onCheckedChange = { onSelectPeriod(preset) },
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.semantics { role = Role.RadioButton },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
            ) {
                Text(
                    text = when (preset) {
                        SalesPeriodPreset.HOY -> stringResource(Res.string.period_today)
                        SalesPeriodPreset.AYER -> stringResource(Res.string.period_yesterday)
                        SalesPeriodPreset.ULTIMOS_7_DIAS -> stringResource(Res.string.period_last_7_days)
                        SalesPeriodPreset.ULTIMAS_4_SEMANAS -> stringResource(Res.string.period_last_4_weeks)
                        SalesPeriodPreset.RANGO -> stringResource(Res.string.period_range)
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SalesPeriodRangeBadge(
    startDate: Long,
    endDate: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(
                    Res.string.custom_range_active_format,
                    formatDateDisplay(startDate),
                    formatDateDisplay(endDate)
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SoldProductsNavButton(
    soldProductsCount: Int,
    totalPieces: Double,
    topProducts: List<ProductSalesMetric>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val piecesFormatted = if (totalPieces % 1.0 == 0.0) {
        formatWithThousandsSeparator(totalPieces.toLong().toString())
    } else {
        totalPieces.formatPrice()
    }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = ShapeDefaults.cardShape,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceBright,
                        shape = MaterialShapes.Bun.toShape(),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(Res.drawable.products),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(Res.string.btn_view_sold_products),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (soldProductsCount > 0) {
                                "$piecesFormatted piezas en total ($soldProductsCount productos)"
                            } else {
                                stringResource(Res.string.empty_sold_products)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Icon(
                    painter = painterResource(Res.drawable.arrow_up),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = 90f }
                )
            }

            if (topProducts.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f)
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    topProducts.forEachIndexed { index, product ->
                        val qtyFormatted = if (product.totalUnidades % 1.0 == 0.0) {
                            formatWithThousandsSeparator(product.totalUnidades.toLong().toString())
                        } else {
                            product.totalUnidades.formatPrice()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = googleFlexNumeric,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Text(
                                text = product.productNombre,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$qtyFormatted pzs",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = googleFlexNumeric,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$${product.totalRecaudado.formatPrice()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = googleFlexNumeric,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1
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
private fun SalesHistoryNavButton(
    salesCount: Int,
    activeSalesCount: Int,
    lastSales: List<Sale>,
    onSaleClick: (Sale) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        shape = ShapeDefaults.cardShape,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceBright,
                        shape = MaterialShapes.Arch.toShape(),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(Res.drawable.print),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(Res.string.btn_view_sales_history),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = if (salesCount > 0) {
                                "${formatWithThousandsSeparator(salesCount.toString())} tickets emitidos (${formatWithThousandsSeparator(activeSalesCount.toString())} activos)"
                            } else {
                                stringResource(Res.string.empty_recent_sales_history)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Icon(
                    painter = painterResource(Res.drawable.arrow_up),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = 90f }
                )
            }

            if (lastSales.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f)
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    lastSales.forEach { sale ->
                        val isCancelled = sale.isCancelled
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSaleClick(sale) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(getPaymentMethodIcon(sale.metodoPago)),
                                        contentDescription = stringResource(getPaymentMethodDisplayName(sale.metodoPago)),
                                        tint = if (isCancelled) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                        } else {
                                            getPaymentMethodColor(sale.metodoPago)
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(Res.string.ticket_folio_format, sale.folio),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(
                                            alpha = if (isCancelled) 0.65f else 1f
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isCancelled) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.sale_status_cancelled),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = formatEpochMillisToDateTime(sale.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$${sale.total.toString().formatPrice()}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = googleFlexNumeric,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(
                                    alpha = if (isCancelled) 0.6f else 1f
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = ShapeDefaults.cardShape
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontFamily = googleFlexLabel,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = googleFlexNumeric,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SaleDetailDialog(
    sale: Sale,
    items: List<SaleItem>,
    onDismiss: () -> Unit,
    onCancelSale: () -> Unit,
    onReprintReceipt: () -> Unit,
    onAddToTicket: (() -> Unit)? = null
) {
    var isReprinting by remember { mutableStateOf(false) }
    val isCancelled = sale.isCancelled
    val closeButtonFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val maxDialogHeight = with(density) {
        (windowInfo.containerSize.height.toDp() * 0.90f).coerceAtLeast(320.dp).coerceAtMost(680.dp)
    }

    LaunchedEffect(Unit) {
        if (!isAndroid()) {
            delay(100.milliseconds)
            try {
                closeButtonFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 560.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = maxDialogHeight)
                .then(
                    if (!isAndroid()) {
                        Modifier
                            .focusable()
                            .onPreviewKeyEvent { keyEvent ->
                                keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                                    Key.Enter, Key.NumPadEnter -> {
                                        onDismiss()
                                        true
                                    }

                                    else -> false
                                }
                            }
                    } else Modifier
                ),
            shape = ShapeDefaults.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompactActions = maxWidth < 460.dp
                val outerPadding = if (maxWidth < 400.dp) 16.dp else 20.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(outerPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SaleDetailHeader(
                        sale = sale,
                        isCancelled = isCancelled,
                        onDismiss = onDismiss
                    )

                    SaleDetailSummaryCard(
                        sale = sale,
                        isCancelled = isCancelled
                    )

                    Text(
                        text = stringResource(Res.string.ticket_detail_items_header, items.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 280.dp)
                    ) {
                        itemsIndexed(
                            items = items,
                            key = { _, item -> item.id },
                            contentType = { _, _ -> "ticket_detail_item" }
                        ) { index, item ->
                            SaleDetailItemRow(item = item, sale = sale)
                            if (index < items.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    SaleDetailFooterActions(
                        isCancelled = isCancelled,
                        isCompactActions = isCompactActions,
                        isReprinting = isReprinting,
                        closeButtonFocusRequester = closeButtonFocusRequester,
                        onDismiss = onDismiss,
                        onCancelSale = {
                            onDismiss()
                            onCancelSale()
                        },
                        onReprint = {
                            if (!isReprinting) {
                                isReprinting = true
                                coroutineScope.launch {
                                    try {
                                        onReprintReceipt()
                                    } finally {
                                        delay(800.milliseconds)
                                        isReprinting = false
                                    }
                                }
                            }
                        },
                        onAddToTicket = if (onAddToTicket != null && items.isNotEmpty()) {
                            {
                                onDismiss()
                                onAddToTicket()
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun SaleDetailHeader(
    sale: Sale,
    isCancelled: Boolean,
    onDismiss: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = stringResource(Res.string.ticket_detail_title, sale.folio),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = googleFlexHeadline,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val dateAndCashier = if (!sale.cashierName.isNullOrBlank()) {
                    "${formatEpochMillisToDateTime(sale.createdAt)} • ${stringResource(Res.string.ticket_cashier_format, sale.cashierName)}"
                } else {
                    formatEpochMillisToDateTime(sale.createdAt)
                }
                Text(
                    text = dateAndCashier,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.close),
                    contentDescription = stringResource(Res.string.close_button),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (sale.esForanea || isCancelled) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (sale.esForanea) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.delivery),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.sale_badge_delivery),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontFamily = googleFlexBadge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (isCancelled) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.sale_status_cancelled),
                            color = MaterialTheme.colorScheme.error,
                            fontFamily = googleFlexBadge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaleDetailSummaryCard(
    sale: Sale,
    isCancelled: Boolean
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.ticket_detail_total_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$${sale.total.toString().formatPrice()}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = googleFlexNumeric,
                            fontWeight = FontWeight.ExtraBold,
                            textDecoration = if (isCancelled) TextDecoration.LineThrough else null
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (sale.totalOriginal > sale.total + 0.001) {
                        Text(
                            text = "$${sale.totalOriginal.toString().formatPrice()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = googleFlexNumeric,
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = stringResource(Res.string.ticket_detail_profit_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "+$${sale.ganancia.toString().formatPrice()}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = googleFlexNumeric,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isCancelled) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${stringResource(Res.string.payment_method_label)}: ${sale.metodoPago}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (sale.pagoCon > 0.0 && sale.cambio > 0.0) {
                    Text(
                        text = "Pagó: $${sale.pagoCon.toString().formatPrice()} • Cambio: $${sale.cambio.toString().formatPrice()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (sale.metodoPago == "MIXTO") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (sale.montoEfectivo > 0.0) {
                        MixedPaymentPill(
                            text = "${stringResource(Res.string.payment_method_efectivo)}: $${sale.montoEfectivo.toString().formatPrice()}",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (sale.montoTarjeta > 0.0) {
                        MixedPaymentPill(
                            text = "${stringResource(Res.string.payment_method_tarjeta)}: $${sale.montoTarjeta.toString().formatPrice()}",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (sale.montoTransferencia > 0.0) {
                        MixedPaymentPill(
                            text = "${stringResource(Res.string.payment_method_transferencia)}: $${sale.montoTransferencia.toString().formatPrice()}",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    if (sale.montoCredito > 0.0) {
                        MixedPaymentPill(
                            text = "${stringResource(Res.string.payment_method_credito)}: $${sale.montoCredito.toString().formatPrice()}",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MixedPaymentPill(
    text: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SaleDetailItemRow(
    item: SaleItem,
    sale: Sale
) {
    val isDiscounted = item.esDescuento || (!item.esMayoreo && !item.esDelivery && sale.totalOriginal > sale.total + 0.001)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.productNombre,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.cantidad.toString().formatPrice()} × $${item.precioUnitario.toString().formatPrice()}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.esMayoreo) {
                    SaleItemBadgeChip(
                        text = "Mayoreo",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else if (isDiscounted) {
                    SaleItemBadgeChip(
                        text = "Descuento",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                } else if (item.esDelivery) {
                    SaleItemBadgeChip(
                        text = stringResource(Res.string.delivery_mode_active_badge),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
        Text(
            text = "$${item.subtotal.toString().formatPrice()}",
            fontFamily = googleFlexNumeric,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SaleItemBadgeChip(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun SaleDetailFooterActions(
    isCancelled: Boolean,
    isCompactActions: Boolean,
    isReprinting: Boolean,
    closeButtonFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onCancelSale: () -> Unit,
    onReprint: () -> Unit,
    onAddToTicket: (() -> Unit)? = null
) {
    val closeText = if (isAndroid()) {
        stringResource(Res.string.close_button)
    } else {
        "${stringResource(Res.string.close_button)} (Enter)"
    }
    val closeFocusModifier = if (!isAndroid()) Modifier.focusRequester(closeButtonFocusRequester) else Modifier

    if (isCompactActions) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onReprint,
                enabled = !isReprinting,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    painter = painterResource(Res.drawable.print),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.reprint_receipt_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onAddToTicket != null) {
                FilledTonalButton(
                    onClick = onAddToTicket,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.shopping_cart),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.add_to_ticket),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isCancelled) {
                    FilledTonalButton(
                        onClick = onCancelSale,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(Res.string.cancel_sale_button),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).then(closeFocusModifier)
                ) {
                    Text(
                        text = closeText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = closeFocusModifier
            ) {
                Text(closeText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!isCancelled) {
                FilledTonalButton(
                    onClick = onCancelSale,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(
                        text = stringResource(Res.string.cancel_sale_button),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onAddToTicket != null) {
                FilledTonalButton(
                    onClick = onAddToTicket,
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.shopping_cart),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.add_to_ticket),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onReprint,
                enabled = !isReprinting,
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    painter = painterResource(Res.drawable.print),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.reprint_receipt_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun CancelSaleConfirmationDialog(
    sale: Sale,
    isCancelling: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val cancelConfirmButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(sale) {
        if (!isAndroid()) {
            delay(100.milliseconds)
            try {
                cancelConfirmButtonFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    AppAlertDialog(
        onDismissRequest = {
            if (!isCancelling) onDismiss()
        },
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .then(
                if (!isAndroid()) {
                    Modifier
                        .focusable()
                        .onPreviewKeyEvent { keyEvent ->
                            keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                                Key.Enter, Key.NumPadEnter -> {
                                    if (!isCancelling) {
                                        onConfirm()
                                        true
                                    } else false
                                }
                                else -> false
                            }
                        }
                } else Modifier
            ),
        shape = ShapeDefaults.cardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = {
            Text(
                text = stringResource(Res.string.cancel_sale_confirm_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.cancel_sale_confirm_message, sale.folio),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isCancelling,
                modifier = if (!isAndroid()) Modifier.focusRequester(cancelConfirmButtonFocusRequester) else Modifier,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(
                    if (isAndroid()) stringResource(Res.string.cancel_sale_confirm_action)
                    else "${stringResource(Res.string.cancel_sale_confirm_action)} (Enter)",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isCancelling
            ) {
                Text(stringResource(Res.string.cancel_sale_keep_action))
            }
        }
    )
}

private val chartSliceColors = listOf(
    Color(0xFF2E7D32), // Verde
    Color(0xFF1976D2), // Azul
    Color(0xFFE65100), // Naranja
    Color(0xFF7B1FA2), // Morado
    Color(0xFF0097A7), // Turquesa
    Color(0xFFC2185B), // Rosa
    Color(0xFFFBC02D), // Amarillo
    Color(0xFF5D4037), // Café
    Color(0xFF455A64), // Gris Azulado
    Color(0xFFD32F2F)  // Rojo
)

private fun getChartSliceColor(index: Int): Color {
    return chartSliceColors[index % chartSliceColors.size]
}

private fun calculateNiceChartStep(maxVal: Double): Double {
    if (maxVal <= 0.0) return 1000.0
    val roughStep = maxVal / 5.0
    val magnitude = 10.0.pow(floor(log10(roughStep)))
    val normalized = roughStep / magnitude
    val multiplier = when {
        normalized <= 1.2 -> 1.0
        normalized <= 2.5 -> 2.0
        normalized <= 7.0 -> 5.0
        else -> 10.0
    }
    return maxOf(multiplier * magnitude, 1.0)
}

@Composable
private fun DailySalesCard(
    metrics: List<DailySalesMetric>,
    modifier: Modifier = Modifier
) {
    val activeMetrics = remember(metrics) { metrics.filter { it.totalVentas > 0.0 } }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = ShapeDefaults.cardShape
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(Res.string.title_daily_sales),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (activeMetrics.isNotEmpty()) {
                    val avgDaily = activeMetrics.sumOf { it.totalVentas } / activeMetrics.size
                    Text(
                        stringResource(Res.string.daily_sales_avg_format, avgDaily.toString().formatPrice()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeMetrics.isEmpty()) {
                Text(
                    stringResource(Res.string.empty_daily_sales),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val primaryColor = MaterialTheme.colorScheme.primary
                val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
                val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
                val inverseSurfaceColor = MaterialTheme.colorScheme.inverseSurface
                val inverseOnSurfaceColor = MaterialTheme.colorScheme.inverseOnSurface

                val barThickness = 38.dp
                val barProperties = remember(barThickness) {
                    BarProperties(
                        thickness = barThickness,
                        spacing = 0.dp,
                        cornerRadius = Bars.Data.Radius.Rectangle(
                            topLeft = 6.dp,
                            topRight = 6.dp
                        )
                    )
                }

                val barsData = remember(activeMetrics, primaryColor, barProperties) {
                    activeMetrics.map { item ->
                        Bars(
                            label = item.diaLabel,
                            values = listOf(
                                Bars.Data(
                                    label = item.diaLabel,
                                    value = item.totalVentas,
                                    color = SolidColor(primaryColor),
                                    properties = barProperties
                                )
                            )
                        )
                    }
                }

                val rawMax = remember(activeMetrics) {
                    activeMetrics.maxOfOrNull { it.totalVentas } ?: 0.0
                }
                val niceStep = remember(rawMax) {
                    calculateNiceChartStep(rawMax)
                }
                val chartMaxValue = remember(rawMax, niceStep) {
                    if (rawMax <= 0.0) 1000.0 else ceil(rawMax / niceStep) * niceStep
                }

                val scrollState = rememberScrollState()
                val viewportWidthPx = remember { mutableIntStateOf(0) }

                LaunchedEffect(activeMetrics, scrollState.maxValue) {
                    if (scrollState.maxValue > 0) {
                        scrollState.scrollTo(scrollState.maxValue)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            viewportWidthPx.intValue = constraints.maxWidth
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                        .horizontalScroll(scrollState)
                ) {
                    val density = LocalDensity.current
                    val chartWidthDp = remember(activeMetrics.size, viewportWidthPx.intValue, barThickness) {
                        val availableWidthDp = with(density) { viewportWidthPx.intValue.toDp() }
                        val indicatorSpace = 56.dp
                        val count = maxOf(activeMetrics.size, 1)
                        val availableForBars = (availableWidthDp - indicatorSpace).coerceAtLeast(0.dp)
                        val naturalGap = if (count > 1) {
                            (availableForBars - (barThickness * count)) / (count - 1)
                        } else {
                            16.dp
                        }
                        val effectiveGap = naturalGap.coerceIn(16.dp, 24.dp)
                        val step = barThickness + effectiveGap
                        val barsAreaWidth = if (count > 1) (step * (count - 1)) + barThickness else barThickness
                        barsAreaWidth + indicatorSpace
                    }

                    ColumnChart(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val widthPx = with(density) { chartWidthDp.roundToPx() }
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = widthPx, maxWidth = widthPx)
                                )
                                layout(placeable.width, placeable.height) {
                                    placeable.placeRelative(0, 0)
                                }
                            }
                            .height(230.dp)
                            .padding(top = 8.dp, bottom = 4.dp),
                        data = barsData,
                        maxValue = chartMaxValue,
                        barProperties = barProperties,
                        labelProperties = LabelProperties(
                            enabled = true,
                            textStyle = TextStyle(
                                fontFamily = googleFlexLabel,
                                color = onSurfaceVariantColor,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        ),
                        indicatorProperties = HorizontalIndicatorProperties(
                            enabled = true,
                            count = IndicatorCount.StepBased(stepBy = niceStep),
                            textStyle = TextStyle(
                                fontFamily = googleFlexNumeric,
                                color = onSurfaceVariantColor,
                                fontSize = 10.sp
                            ),
                            contentBuilder = { value ->
                                val v = value.roundToLong()
                                when {
                                    v == 0L -> "$0"
                                    v >= 1_000_000L && v % 1_000_000L == 0L -> "$${v / 1_000_000L}M"
                                    v >= 1_000_000L -> "$${(value / 1_000_000.0).toString().formatPrice()}M"
                                    v >= 1_000L && v % 1_000L == 0L -> "$${v / 1_000L}k"
                                    v >= 1_000L && v % 100L == 0L -> "$${(v / 1000.0)}k"
                                    v >= 1_000L -> "$${(value / 1000.0).toString().formatPrice()}k"
                                    else -> "$$v"
                                }
                            }
                        ),
                        gridProperties = GridProperties(
                            enabled = true,
                            yAxisProperties = GridProperties.AxisProperties(
                                enabled = true,
                                style = StrokeStyle.Dashed(floatArrayOf(10f, 10f)),
                                color = SolidColor(outlineVariantColor.copy(alpha = 0.4f))
                            )
                        ),
                        popupProperties = PopupProperties(
                            enabled = true,
                            containerColor = inverseSurfaceColor,
                            cornerRadius = 8.dp,
                            textStyle = TextStyle(
                                fontFamily = googleFlexNumeric,
                                color = inverseOnSurfaceColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            contentBuilder = { popup ->
                                "$${popup.value.toString().formatPrice()}"
                            }
                        ),
                        labelHelperProperties = LabelHelperProperties(enabled = false)
                    )
                }

                if (scrollState.maxValue > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AppHorizontalScrollbar(
                        state = scrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodsCard(
    metrics: List<PaymentMethodMetric>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = ShapeDefaults.cardShape
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(Res.string.title_payment_methods),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (metrics.isEmpty() || metrics.all { it.totalRecaudado <= 0.0 }) {
                Text(
                    stringResource(Res.string.empty_payment_methods),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                var selectedMethodName by remember { mutableStateOf<String?>(null) }
                val selectedMetric = metrics.find { it.metodoPago == selectedMethodName }
                val totalSales = remember(metrics) { metrics.sumOf { it.totalRecaudado } }

                val pieData = remember(metrics, selectedMethodName) {
                    metrics.filter { it.totalRecaudado > 0.0 }.mapIndexed { index, item ->
                        val color = getChartSliceColor(index)
                        Pie(
                            label = item.metodoPago,
                            data = item.totalRecaudado,
                            color = color,
                            selectedColor = color,
                            selected = (item.metodoPago == selectedMethodName)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PieChart(
                        modifier = Modifier.size(240.dp),
                        data = pieData,
                        style = Pie.Style.Stroke(width = 28.dp),
                        spaceDegree = 2f,
                        selectedScale = 1.08f,
                        selectedPaddingDegree = 4f,
                        labelHelperProperties = LabelHelperProperties(enabled = false),
                        onPieClick = { clickedPie ->
                            selectedMethodName = if (selectedMethodName == clickedPie.label) null else clickedPie.label
                        }
                    )

                    // Center Details
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    ) {
                        if (selectedMetric != null) {
                            val displayName = getPaymentMethodDisplayName(selectedMetric.metodoPago)
                            Text(
                                text = stringResource(displayName),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedMetric.porcentaje.toString().formatPrice()}%",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$${selectedMetric.totalRecaudado.toString().formatPrice()}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = stringResource(Res.string.kpi_total_sales),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$${totalSales.toString().formatPrice()}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                metrics.forEachIndexed { index, metric ->
                    val color = getChartSliceColor(index)
                    val isSelected = metric.metodoPago == selectedMethodName
                    PaymentMethodMetricRow(
                        metric = metric,
                        color = color,
                        isSelected = isSelected,
                        onClick = {
                            selectedMethodName = if (selectedMethodName == metric.metodoPago) null else metric.metodoPago
                        }
                    )
                    if (index < metrics.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodMetricRow(
    metric: PaymentMethodMetric,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val methodDisplayName = getPaymentMethodDisplayName(metric.metodoPago)
    val methodIcon = getPaymentMethodIcon(metric.metodoPago)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = color.copy(alpha = if (isSelected) 0.35f else 0.15f),
                shape = MaterialShapes.Slanted.toShape(),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(methodIcon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = stringResource(methodDisplayName),
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        Res.string.payment_method_stat_format,
                        metric.transaccionesCount,
                        metric.porcentaje.toString().formatPrice()
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = "$${metric.totalRecaudado.toString().formatPrice()}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CategorySalesCard(
    metrics: List<CategorySalesMetric>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = ShapeDefaults.cardShape
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(Res.string.title_category_sales),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (metrics.isEmpty() || metrics.all { it.totalRecaudado <= 0.0 }) {
                Text(
                    stringResource(Res.string.empty_category_sales),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                var selectedCategoryName by remember { mutableStateOf<String?>(null) }
                val selectedMetric = metrics.find { it.categoria == selectedCategoryName }
                val totalSales = remember(metrics) { metrics.sumOf { it.totalRecaudado } }

                val pieData = remember(metrics, selectedCategoryName) {
                    metrics.filter { it.totalRecaudado > 0.0 }.mapIndexed { index, item ->
                        val color = getChartSliceColor(index)
                        Pie(
                            label = item.categoria,
                            data = item.totalRecaudado,
                            color = color,
                            selectedColor = color,
                            selected = (item.categoria == selectedCategoryName)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PieChart(
                        modifier = Modifier.size(240.dp),
                        data = pieData,
                        style = Pie.Style.Stroke(width = 28.dp),
                        spaceDegree = 2f,
                        selectedScale = 1.08f,
                        selectedPaddingDegree = 4f,
                        labelHelperProperties = LabelHelperProperties(enabled = false),
                        onPieClick = { clickedPie ->
                            selectedCategoryName = if (selectedCategoryName == clickedPie.label) null else clickedPie.label
                        }
                    )

                    // Center Details
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    ) {
                        if (selectedMetric != null) {
                            Text(
                                text = selectedMetric.categoria.ifBlank { stringResource(Res.string.uncategorized_label) },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedMetric.porcentaje.toString().formatPrice()}%",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$${selectedMetric.totalRecaudado.toString().formatPrice()}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = stringResource(Res.string.kpi_total_sales),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$${totalSales.toString().formatPrice()}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val visibleMetrics = metrics.take(5)
                val hiddenMetrics = metrics.drop(5)
                var isListExpanded by remember { mutableStateOf(false) }

                CategoryMetricsList(
                    items = visibleMetrics,
                    startIndex = 0,
                    selectedCategoryName = selectedCategoryName,
                    hasFollowingItem = isListExpanded && hiddenMetrics.isNotEmpty(),
                    onSelectCategory = { categoria ->
                        selectedCategoryName = if (selectedCategoryName == categoria) null else categoria
                    }
                )

                if (hiddenMetrics.isNotEmpty()) {
                    AnimatedVisibility(
                        visible = isListExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        CategoryMetricsList(
                            items = hiddenMetrics,
                            startIndex = visibleMetrics.size,
                            selectedCategoryName = selectedCategoryName,
                            hasFollowingItem = false,
                            onSelectCategory = { categoria ->
                                selectedCategoryName = if (selectedCategoryName == categoria) null else categoria
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val chevronRotation by animateFloatAsState(targetValue = if (isListExpanded) 180f else 0f)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { isListExpanded = !isListExpanded }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isListExpanded) {
                                    stringResource(Res.string.category_sales_hide_list)
                                } else {
                                    stringResource(Res.string.category_sales_show_list, hiddenMetrics.size)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                painter = painterResource(Res.drawable.expand_more),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryMetricsList(
    items: List<CategorySalesMetric>,
    startIndex: Int,
    selectedCategoryName: String?,
    hasFollowingItem: Boolean,
    onSelectCategory: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        items.forEachIndexed { localIndex, metric ->
            val color = getChartSliceColor(startIndex + localIndex)
            val isSelected = metric.categoria == selectedCategoryName
            CategorySalesMetricRow(
                metric = metric,
                color = color,
                isSelected = isSelected,
                onClick = { onSelectCategory(metric.categoria) }
            )
            if (localIndex < items.lastIndex || hasFollowingItem) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun CategorySalesMetricRow(
    metric: CategorySalesMetric,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = color,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.size(14.dp)
            ) {}
            Column {
                Text(
                    text = metric.categoria.ifBlank { stringResource(Res.string.uncategorized_label) },
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        Res.string.category_stat_format,
                        metric.totalUnidades.toString().formatPrice(),
                        metric.porcentaje.toString().formatPrice()
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = "$${metric.totalRecaudado.toString().formatPrice()}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

internal fun getPaymentMethodDisplayName(methodName: String): StringResource {
    return when (methodName.trim().uppercase()) {
        "EFECTIVO" -> Res.string.payment_method_efectivo
        "TARJETA" -> Res.string.payment_method_tarjeta
        "TRANSFERENCIA" -> Res.string.payment_method_transferencia
        "MIXTO" -> Res.string.payment_method_mixto
        "CREDITO" -> Res.string.payment_method_credito
        else -> Res.string.payment_method_label
    }
}

internal fun getPaymentMethodIcon(methodName: String): DrawableResource {
    return when (methodName.trim().uppercase()) {
        "EFECTIVO" -> Res.drawable.money
        "TARJETA" -> Res.drawable.card
        "TRANSFERENCIA" -> Res.drawable.money_transfer
        "MIXTO" -> Res.drawable.payments
        "CREDITO" -> Res.drawable.card
        else -> Res.drawable.payments
    }
}

@Composable
internal fun getPaymentMethodColor(methodName: String): Color {
    return when (methodName.trim().uppercase()) {
        "EFECTIVO" -> MaterialTheme.colorScheme.primary
        "TARJETA" -> MaterialTheme.colorScheme.secondary
        "TRANSFERENCIA" -> MaterialTheme.colorScheme.secondary
        "MIXTO" -> MaterialTheme.colorScheme.tertiary
        "CREDITO" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
}

@Composable
private fun DeliveryVsLocalComparisonCard(
    metric: DeliveryComparisonMetric,
    isWide: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = ShapeDefaults.cardShape
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.delivery),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(Res.string.delivery_comparison_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (!metric.hasData || metric.totalVentas <= 0.0) {
                Text(
                    text = stringResource(Res.string.delivery_comparison_empty),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                var selectedChannel by remember { mutableStateOf<String?>(null) }

                val localColor = MaterialTheme.colorScheme.primary
                val deliveryColor = MaterialTheme.colorScheme.tertiary

                val pieData = remember(metric, selectedChannel, localColor, deliveryColor) {
                    val list = mutableListOf<Pie>()
                    if (metric.localVentas > 0.0) {
                        list.add(
                            Pie(
                                label = "local",
                                data = metric.localVentas,
                                color = localColor,
                                selectedColor = localColor,
                                selected = (selectedChannel == "local")
                            )
                        )
                    }
                    if (metric.deliveryVentas > 0.0) {
                        list.add(
                            Pie(
                                label = "delivery",
                                data = metric.deliveryVentas,
                                color = deliveryColor,
                                selectedColor = deliveryColor,
                                selected = (selectedChannel == "delivery")
                            )
                        )
                    }
                    list
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                            // Donut Chart
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PieChart(
                                    modifier = Modifier.size(230.dp),
                                    data = pieData,
                                    style = Pie.Style.Stroke(width = 28.dp),
                                    spaceDegree = 2f,
                                    selectedScale = 1.08f,
                                    selectedPaddingDegree = 4f,
                                    labelHelperProperties = LabelHelperProperties(enabled = false),
                                    onPieClick = { clickedPie ->
                                        selectedChannel = if (selectedChannel == clickedPie.label) null else clickedPie.label
                                    }
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 36.dp)
                                ) {
                                    when (selectedChannel) {
                                        "local" -> {
                                            Text(
                                                text = stringResource(Res.string.delivery_channel_local),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${metric.localPorcentaje.toString().formatPrice()}%",
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = localColor
                                            )
                                            Text(
                                                text = "$${metric.localVentas.toString().formatPrice()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        "delivery" -> {
                                            Text(
                                                text = stringResource(Res.string.delivery_channel_delivery),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${metric.deliveryPorcentaje.toString().formatPrice()}%",
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = deliveryColor
                                            )
                                            Text(
                                                text = "$${metric.deliveryVentas.toString().formatPrice()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        else -> {
                                            Text(
                                                text = stringResource(Res.string.kpi_total_sales),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "$${metric.totalVentas.toString().formatPrice()}",
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${metric.totalTickets} tickets",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Detail Breakdown List
                            Column(
                                modifier = Modifier.weight(1.2f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DeliveryChannelMetricRow(
                                    title = stringResource(Res.string.delivery_channel_local),
                                    icon = Res.drawable.point_of_sale,
                                    color = localColor,
                                    ticketsCount = metric.localTickets,
                                    percentage = metric.localPorcentaje,
                                    totalVentas = metric.localVentas,
                                    ganancia = metric.localGanancia,
                                    promedioTicket = metric.localPromedio,
                                    isSelected = selectedChannel == "local",
                                    onClick = {
                                        selectedChannel = if (selectedChannel == "local") null else "local"
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DeliveryChannelMetricRow(
                                    title = stringResource(Res.string.delivery_channel_delivery),
                                    icon = Res.drawable.delivery,
                                    color = deliveryColor,
                                    ticketsCount = metric.deliveryTickets,
                                    percentage = metric.deliveryPorcentaje,
                                    totalVentas = metric.deliveryVentas,
                                    ganancia = metric.deliveryGanancia,
                                    promedioTicket = metric.deliveryPromedio,
                                    isSelected = selectedChannel == "delivery",
                                    onClick = {
                                        selectedChannel = if (selectedChannel == "delivery") null else "delivery"
                                    }
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PieChart(
                                    modifier = Modifier.size(230.dp),
                                    data = pieData,
                                    style = Pie.Style.Stroke(width = 28.dp),
                                    spaceDegree = 2f,
                                    selectedScale = 1.08f,
                                    selectedPaddingDegree = 4f,
                                    labelHelperProperties = LabelHelperProperties(enabled = false),
                                    onPieClick = { clickedPie ->
                                        selectedChannel = if (selectedChannel == clickedPie.label) null else clickedPie.label
                                    }
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 36.dp)
                                ) {
                                    when (selectedChannel) {
                                        "local" -> {
                                            Text(
                                                text = stringResource(Res.string.delivery_channel_local),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${metric.localPorcentaje.toString().formatPrice()}%",
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = localColor
                                            )
                                            Text(
                                                text = "$${metric.localVentas.toString().formatPrice()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        "delivery" -> {
                                            Text(
                                                text = stringResource(Res.string.delivery_channel_delivery),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${metric.deliveryPorcentaje.toString().formatPrice()}%",
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = deliveryColor
                                            )
                                            Text(
                                                text = "$${metric.deliveryVentas.toString().formatPrice()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        else -> {
                                            Text(
                                                text = stringResource(Res.string.kpi_total_sales),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "$${metric.totalVentas.toString().formatPrice()}",
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${metric.totalTickets} tickets",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            DeliveryChannelMetricRow(
                                title = stringResource(Res.string.delivery_channel_local),
                                icon = Res.drawable.point_of_sale,
                                color = localColor,
                                ticketsCount = metric.localTickets,
                                percentage = metric.localPorcentaje,
                                totalVentas = metric.localVentas,
                                ganancia = metric.localGanancia,
                                promedioTicket = metric.localPromedio,
                                isSelected = selectedChannel == "local",
                                onClick = {
                                    selectedChannel = if (selectedChannel == "local") null else "local"
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            DeliveryChannelMetricRow(
                                title = stringResource(Res.string.delivery_channel_delivery),
                                icon = Res.drawable.delivery,
                                color = deliveryColor,
                                ticketsCount = metric.deliveryTickets,
                                percentage = metric.deliveryPorcentaje,
                                totalVentas = metric.deliveryVentas,
                                ganancia = metric.deliveryGanancia,
                                promedioTicket = metric.deliveryPromedio,
                                isSelected = selectedChannel == "delivery",
                                onClick = {
                                    selectedChannel = if (selectedChannel == "delivery") null else "delivery"
                                }
                            )
                        }
                    }
            }
        }
    }
}

@Composable
private fun DeliveryChannelMetricRow(
    title: String,
    icon: DrawableResource,
    color: Color,
    ticketsCount: Long,
    percentage: Double,
    totalVentas: Double,
    ganancia: Double,
    promedioTicket: Double,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = color.copy(alpha = if (isSelected) 0.35f else 0.15f),
                shape = MaterialShapes.Pill.toShape(),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        Res.string.delivery_stat_format,
                        ticketsCount,
                        percentage.toString().formatPrice()
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        Res.string.delivery_stat_profit_format,
                        ganancia.toString().formatPrice(),
                        promedioTicket.toString().formatPrice()
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "$${totalVentas.toString().formatPrice()}",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) color else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ShiftDetailsCard(
    summary: ShiftSummary,
    isCurrentDeviceOpenShift: Boolean,
    showCashMovementButtons: Boolean,
    isWide: Boolean,
    onOpenInflowDialog: () -> Unit,
    onOpenOutflowDialog: () -> Unit,
    onOpenCloseShiftDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shift = summary.shift
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = ShapeDefaults.cardShape
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            ShiftDetailsHeader(
                shift = shift,
                isExpanded = isExpanded,
                onToggleExpand = { isExpanded = !isExpanded },
                isCurrentDeviceOpenShift = isCurrentDeviceOpenShift,
                onOpenCloseShiftDialog = onOpenCloseShiftDialog
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShiftTimesBar(shift = shift, isWide = isWide)

                    if (showCashMovementButtons) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = onOpenInflowDialog,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isAndroid()) stringResource(Res.string.btn_cash_inflow)
                                    else stringResource(Res.string.btn_cash_inflow_desktop),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FilledTonalButton(
                                onClick = onOpenOutflowDialog,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isAndroid()) stringResource(Res.string.btn_cash_outflow)
                                    else stringResource(Res.string.btn_cash_outflow_desktop),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ShiftCashBreakdownSubCard(
                                summary = summary,
                                modifier = Modifier.weight(1f)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShiftSalesSummarySubCard(summary = summary)
                                ShiftMovementsSubCard(movements = summary.movements)
                            }
                        }
                    } else {
                        ShiftCashBreakdownSubCard(
                            summary = summary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ShiftSalesSummarySubCard(
                            summary = summary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ShiftMovementsSubCard(
                            movements = summary.movements,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftDetailsHeader(
    shift: CashierShift,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    isCurrentDeviceOpenShift: Boolean,
    onOpenCloseShiftDialog: () -> Unit
) {
    val chevronRotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeDefaults.cardShape)
            .clickable(onClick = onToggleExpand),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = MaterialShapes.VerySunny.toShape(),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.surfaceBright,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column {
                Text(
                    text = stringResource(Res.string.shift_details_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stringResource(Res.string.cashier_label)}: ${shift.cashierName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isCurrentDeviceOpenShift) {
                Button(
                    onClick = onOpenCloseShiftDialog,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.btn_close_shift),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val statusBg = if (shift.isClosed) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color(0xFF10B981).copy(alpha = 0.15f)
                }
                val statusColor = if (shift.isClosed) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    Color(0xFF047857)
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (shift.isClosed) Res.string.shift_status_closed else Res.string.shift_status_open
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                painter = painterResource(Res.drawable.expand_more),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronRotation)
            )
        }
    }
}

@Composable
private fun ShiftTimesBar(
    shift: CashierShift,
    isWide: Boolean
) {
    val openingLabel = stringResource(Res.string.shift_opening_time_label)
    val openingValue = formatEpochMillisToDateTime(shift.startTime)
    val closingLabel = stringResource(Res.string.shift_closing_time_label)
    val closingValue = if (shift.isClosed && shift.endTime != null) {
        formatEpochMillisToDateTime(shift.endTime)
    } else {
        stringResource(Res.string.shift_in_progress_value)
    }
    val closingColor = if (shift.isClosed) MaterialTheme.colorScheme.onSurface else Color(0xFF10B981)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShiftDetailRow(
                    label = openingLabel,
                    value = openingValue,
                    modifier = Modifier.weight(1f)
                )
                ShiftDetailRow(
                    label = closingLabel,
                    value = closingValue,
                    valueColor = closingColor,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShiftDetailRow(label = openingLabel, value = openingValue)
                ShiftDetailRow(
                    label = closingLabel,
                    value = closingValue,
                    valueColor = closingColor
                )
            }
        }
    }
}

@Composable
private fun ShiftCashBreakdownSubCard(
    summary: ShiftSummary,
    modifier: Modifier = Modifier
) {
    val shift = summary.shift
    val expectedCash = shift.finalCashExpected ?: summary.efectivoEsperado

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(Res.string.shift_summary_cash_section),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            ShiftDetailRow(
                label = "${stringResource(Res.string.initial_cash_label)}:",
                value = "$${shift.initialCash.toString().formatPrice()}"
            )
            ShiftDetailRow(
                label = stringResource(Res.string.shift_cash_sales),
                value = "+ $${summary.ventasEfectivo.toString().formatPrice()}",
                valueColor = Color(0xFF10B981)
            )
            if (summary.abonosEfectivo > 0.0) {
                ShiftDetailRow(
                    label = stringResource(Res.string.shift_cash_customer_payments),
                    value = "+ $${summary.abonosEfectivo.toString().formatPrice()}",
                    valueColor = Color(0xFF10B981)
                )
            }
            ShiftDetailRow(
                label = stringResource(Res.string.shift_cash_inflows),
                value = "+ $${summary.totalEntradas.toString().formatPrice()}",
                valueColor = if (summary.totalEntradas > 0.0) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            ShiftDetailRow(
                label = stringResource(Res.string.shift_cash_outflows),
                value = "- $${summary.totalSalidas.toString().formatPrice()}",
                valueColor = if (summary.totalSalidas > 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            ShiftDetailRow(
                label = stringResource(Res.string.expected_cash_label),
                value = "$${expectedCash.toString().formatPrice()}",
                valueColor = MaterialTheme.colorScheme.primary,
                bold = true
            )

            if (shift.isClosed) {
                val countedCash = shift.finalCashCounted ?: 0.0
                val diff = shift.difference ?: (countedCash - expectedCash)
                val (diffText, diffColor) = when {
                    abs(diff) < 0.01 -> Pair(
                        stringResource(Res.string.difference_balanced),
                        Color(0xFF10B981)
                    )
                    diff > 0.0 -> Pair(
                        stringResource(Res.string.difference_surplus, "$${diff.toString().formatPrice()}"),
                        Color(0xFF0284C7)
                    )
                    else -> Pair(
                        stringResource(Res.string.difference_shortage, "$${abs(diff).toString().formatPrice()}"),
                        MaterialTheme.colorScheme.error
                    )
                }

                ShiftDetailRow(
                    label = stringResource(Res.string.shift_reported_cash_label),
                    value = "$${countedCash.toString().formatPrice()}",
                    bold = true
                )
                ShiftDetailRow(
                    label = stringResource(Res.string.shift_difference_label),
                    value = diffText,
                    valueColor = diffColor,
                    bold = true
                )

                if (!shift.notes.isNullOrBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Text(
                        text = stringResource(Res.string.shift_notes_display_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = shift.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ShiftSalesSummarySubCard(
    summary: ShiftSummary,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(Res.string.shift_summary_other_payments_section),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            ShiftDetailRow(
                label = stringResource(Res.string.shift_total_sales),
                value = "$${summary.totalVentas.toString().formatPrice()}",
                bold = true
            )
            ShiftDetailRow(
                label = stringResource(Res.string.shift_total_tickets),
                value = summary.totalTransacciones.toString()
            )
            if (summary.ventasTarjeta > 0.0) {
                ShiftDetailRow(
                    label = "${stringResource(Res.string.payment_method_tarjeta)}:",
                    value = "$${summary.ventasTarjeta.toString().formatPrice()}"
                )
            }
            if (summary.ventasTransferencia > 0.0) {
                ShiftDetailRow(
                    label = "${stringResource(Res.string.payment_method_transferencia)}:",
                    value = "$${summary.ventasTransferencia.toString().formatPrice()}"
                )
            }
            if (summary.ventasCredito > 0.0) {
                ShiftDetailRow(
                    label = stringResource(Res.string.shift_credit_sales),
                    value = "$${summary.ventasCredito.toString().formatPrice()}"
                )
            }
            if (summary.totalTicketsCancelados > 0L) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                ShiftDetailRow(
                    label = stringResource(Res.string.shift_cancelled_tickets_label),
                    value = summary.totalTicketsCancelados.toString(),
                    valueColor = MaterialTheme.colorScheme.error
                )
                ShiftDetailRow(
                    label = stringResource(Res.string.shift_cancelled_total_label),
                    value = "$${summary.totalVentasCanceladas.toString().formatPrice()}",
                    valueColor = MaterialTheme.colorScheme.error,
                    bold = true
                )
            }
        }
    }
}

@Composable
private fun ShiftMovementsSubCard(
    movements: List<CashMovement>,
    modifier: Modifier = Modifier
) {
    val sortedMovements = remember(movements) {
        movements.sortedByDescending { it.createdAt }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(Res.string.shift_movements_history_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            if (sortedMovements.isEmpty()) {
                Text(
                    text = stringResource(Res.string.shift_movements_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sortedMovements.forEach { movement ->
                        ShiftMovementRow(movement = movement)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftMovementRow(movement: CashMovement) {
    val isEntry = movement.tipo == CashMovementType.ENTRADA
    val badgeBg = if (isEntry) Color(0xFF10B981).copy(alpha = 0.15f) else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
    val badgeColor = if (isEntry) Color(0xFF047857) else MaterialTheme.colorScheme.error
    val amountColor = if (isEntry) Color(0xFF10B981) else MaterialTheme.colorScheme.error

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (isEntry) Res.string.shift_movement_entry_badge else Res.string.shift_movement_exit_badge
                            ),
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = formatEpochMillisToDateTime(movement.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                if (movement.motivo.isNotBlank()) {
                    Text(
                        text = movement.motivo,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.shift_movement_no_reason),
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = (if (isEntry) "(+) $" else "(-) $") + movement.monto.toString().formatPrice(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun ShiftDetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}



