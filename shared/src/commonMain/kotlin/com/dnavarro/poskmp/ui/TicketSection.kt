package com.dnavarro.poskmp.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnavarro.poskmp.domain.model.Customer
import com.dnavarro.poskmp.domain.model.CustomerDiscountType
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.theme.googleFlexBadge
import com.dnavarro.poskmp.theme.googleFlexCondensed
import com.dnavarro.poskmp.theme.googleFlexHeadlineEmphasized
import com.dnavarro.poskmp.theme.googleFlexHero
import com.dnavarro.poskmp.theme.googleFlexNumeric
import com.dnavarro.poskmp.theme.googleFlexTitle
import com.dnavarro.poskmp.ui.venta.HeldTicket
import com.dnavarro.poskmp.util.formatPrice
import com.dnavarro.poskmp.util.formatQuantity
import com.dnavarro.poskmp.util.isAndroid
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.add
import poskmp.shared.generated.resources.assign_customer_button
import poskmp.shared.generated.resources.back
import poskmp.shared.generated.resources.back_to_catalog_desc
import poskmp.shared.generated.resources.badge_customer_always_wholesale
import poskmp.shared.generated.resources.change_customer_button
import poskmp.shared.generated.resources.checkout_button
import poskmp.shared.generated.resources.checkout_hotkey
import poskmp.shared.generated.resources.clear_all_button
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.customer_balance_format
import poskmp.shared.generated.resources.customer_no_debt_pending
import poskmp.shared.generated.resources.decrease_desc
import poskmp.shared.generated.resources.discard_held_ticket_desc
import poskmp.shared.generated.resources.general_public_label
import poskmp.shared.generated.resources.hold_ticket_button_desc
import poskmp.shared.generated.resources.increase_desc
import poskmp.shared.generated.resources.items_count_label
import poskmp.shared.generated.resources.no_customer_assigned
import poskmp.shared.generated.resources.pause
import poskmp.shared.generated.resources.person
import poskmp.shared.generated.resources.pieces_count_label
import poskmp.shared.generated.resources.price
import poskmp.shared.generated.resources.remove
import poskmp.shared.generated.resources.remove_customer_button
import poskmp.shared.generated.resources.remove_desc
import poskmp.shared.generated.resources.shopping_cart
import poskmp.shared.generated.resources.ticket_empty_message
import poskmp.shared.generated.resources.total_label
import poskmp.shared.generated.resources.total_without_discount_label
import poskmp.shared.generated.resources.trash
import poskmp.shared.generated.resources.undo
import poskmp.shared.generated.resources.undo_button_desc
import poskmp.shared.generated.resources.wholesale_badge
import poskmp.shared.generated.resources.wholesale_item
import poskmp.shared.generated.resources.wholesale_item_hotkey
import poskmp.shared.generated.resources.wholesale_ticket
import poskmp.shared.generated.resources.wholesale_ticket_hotkey
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds
import com.dnavarro.poskmp.ui.components.AppTooltipBox

@Composable
fun TicketSection(
    cartItems: List<CartItem>,
    total: Double,
    onClearCart: () -> Unit,
    onUpdateQuantity: (CartItem, Double) -> Unit,
    onSetQuantity: (CartItem, Double) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onCheckout: () -> Unit,
    modifier: Modifier = Modifier,
    selectedIndex: Int = -1,
    onSelectedIndexChange: (Int) -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    canUndo: Boolean = false,
    onUndo: () -> Unit = {},
    heldTickets: List<HeldTicket> = emptyList(),
    onHoldTicket: () -> Unit = {},
    onResumeHeldTicket: (HeldTicket) -> Unit = {},
    onDiscardHeldTicket: (HeldTicket) -> Unit = {},
    selectedCustomer: Customer? = null,
    onAssignCustomerClick: () -> Unit = {},
    onClearCustomerClick: () -> Unit = {},
    isNarrow: Boolean = false,
    onApplyItemWholesaleClick: () -> Unit = {},
    onApplyWholesaleClick: () -> Unit = {},
    onCycleItemTier: (CartItem) -> Unit = {},
    onQuantityFocusChanged: (Boolean) -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (isAndroid()) {
            delay(50.milliseconds)
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var focusedQuantityProductId by remember { mutableStateOf<String?>(null) }
    var previousSize by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val currentCartItems by rememberUpdatedState(cartItems)
    LaunchedEffect(selectedIndex, cartItems.size) {
        if (selectedIndex in currentCartItems.indices) {
            try {
                listState.scrollToItem(selectedIndex)
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(cartItems.size) {
        if (cartItems.isNotEmpty()) {
            val targetIndex = when {
                cartItems.size > previousSize -> cartItems.size - 1
                selectedIndex >= cartItems.size -> cartItems.size - 1
                selectedIndex < 0 -> 0
                else -> selectedIndex
            }
            onSelectedIndexChange(targetIndex)
        } else {
            focusRequesters.clear()
            onSelectedIndexChange(-1)
        }
        previousSize = cartItems.size
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(min = 280.dp)
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 0.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(Res.drawable.back),
                        contentDescription = stringResource(Res.string.back_to_catalog_desc)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {

                // Precio / descuento por item (F11)
                val currentSelectedItem = cartItems.getOrNull(selectedIndex)
                val isItemDiscounted =
                    currentSelectedItem?.let { it.product.precio != it.originalPrice }
                        ?: false
                AppTooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        TooltipAnchorPosition.Below,
                        4.dp
                    ),
                    tooltip = {
                        PlainTooltip {
                            Text(
                                if (isAndroid()) stringResource(Res.string.wholesale_item) else stringResource(
                                    Res.string.wholesale_item_hotkey
                                )
                            )
                        }
                    },
                    state = rememberTooltipState()
                ) {
                    IconButton(
                        onClick = onApplyItemWholesaleClick,
                        enabled = cartItems.isNotEmpty() && currentSelectedItem?.isPriceLocked != true
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.price),
                            contentDescription = stringResource(if (isAndroid()) Res.string.wholesale_item else Res.string.wholesale_item_hotkey),
                            tint = if (isItemDiscounted) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }
                }

                // Precio / descuento por ticket (Shift+F11)
                val isTicketDiscounted = cartItems.any { it.product.precio != it.originalPrice }
                AppTooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        TooltipAnchorPosition.Below,
                        4.dp
                    ),
                    tooltip = {
                        PlainTooltip {
                            Text(
                                if (isAndroid()) stringResource(Res.string.wholesale_ticket) else stringResource(
                                    Res.string.wholesale_ticket_hotkey
                                )
                            )
                        }
                    },
                    state = rememberTooltipState()
                ) {
                    IconButton(
                        onClick = onApplyWholesaleClick,
                        enabled = cartItems.any { !it.isPriceLocked }
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.wholesale_ticket),
                            contentDescription = stringResource(if (isAndroid()) Res.string.wholesale_ticket else Res.string.wholesale_ticket_hotkey),
                            tint = if (isTicketDiscounted) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }
                }

                // Deshacer (Undo)
                AppTooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        TooltipAnchorPosition.Below,
                        4.dp
                    ),
                    tooltip = {
                        PlainTooltip {
                            Text(stringResource(Res.string.undo_button_desc))
                        }
                    },
                    state = rememberTooltipState()
                ) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.undo),
                            contentDescription = stringResource(Res.string.undo_button_desc)
                        )
                    }
                }

                // Pausar ticket (Hold)
                AppTooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        TooltipAnchorPosition.Below,
                        4.dp
                    ),
                    tooltip = {
                        PlainTooltip {
                            Text(stringResource(Res.string.hold_ticket_button_desc))
                        }
                    },
                    state = rememberTooltipState()
                ) {
                    IconButton(
                        onClick = onHoldTicket,
                        enabled = cartItems.isNotEmpty()
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.pause),
                            contentDescription = stringResource(Res.string.hold_ticket_button_desc)
                        )
                    }
                }

                // Limpiar carrito (Clear)
                if (cartItems.isNotEmpty()) {
                    AppTooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                            4.dp
                        ),
                        tooltip = {
                            PlainTooltip {
                                Text(stringResource(Res.string.clear_all_button))
                            }
                        },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = onClearCart) {
                            Icon(
                                painter = painterResource(Res.drawable.trash),
                                contentDescription = stringResource(Res.string.clear_all_button)
                            )
                        }
                    }
                }
            }

        }

        // Held Tickets Row (if any)
        if (heldTickets.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    heldTickets.forEach { ticket ->
                        val piecesFormatted = if (ticket.totalItemsCount % 1.0 == 0.0) ticket.totalItemsCount.toLong().toString() else ticket.totalItemsCount.toString()
                        Surface(
                            onClick = { onResumeHeldTicket(ticket) },
                            shape = ShapeDefaults.cardShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp)
                            ) {
                                Text(
                                    text = "$piecesFormatted pzs • $${ticket.total.toString().formatPrice()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { onDiscardHeldTicket(ticket) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.close),
                                        contentDescription = stringResource(Res.string.discard_held_ticket_desc),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cart Items List
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = painterResource(Res.drawable.shopping_cart),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        stringResource(Res.string.ticket_empty_message),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                itemsIndexed(
                    cartItems,
                    key = { _, item -> item.product.id },
                    contentType = { _, _ -> "cart_item" }
                ) { index, item ->
                    val shape = if (cartItems.size == 1) {
                        MaterialTheme.shapes.medium
                    } else if (index == 0) {
                        RoundedCornerShape(
                            topStart = MaterialTheme.shapes.medium.topStart,
                            topEnd = MaterialTheme.shapes.medium.topEnd,
                            bottomStart = MaterialTheme.shapes.extraSmall.bottomStart,
                            bottomEnd = MaterialTheme.shapes.extraSmall.bottomEnd
                        )
                    } else if (index == cartItems.lastIndex) {
                        RoundedCornerShape(
                            topStart = MaterialTheme.shapes.extraSmall.topStart,
                            topEnd = MaterialTheme.shapes.extraSmall.topEnd,
                            bottomStart = MaterialTheme.shapes.medium.bottomStart,
                            bottomEnd = MaterialTheme.shapes.medium.bottomEnd
                        )
                    } else {
                        RoundedCornerShape(MaterialTheme.shapes.extraSmall.topStart)
                    }

                    val focusRequester = remember(item.product.id) {
                        focusRequesters.getOrPut(item.product.id) { FocusRequester() }
                    }
                    val previousProductId = cartItems.getOrNull(index - 1)?.product?.id
                    val nextProductId = cartItems.getOrNull(index + 1)?.product?.id
                    val isRowFocused = selectedIndex == index

                    if (isAndroid()) {
                        val dismissState = key(item.product.id) { rememberSwipeToDismissBoxState() }

                        val color by animateColorAsState(
                            when {
                                dismissState.targetValue != SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.error
                                dismissState.dismissDirection != SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.errorContainer
                                else -> Color.Transparent
                            },
                            label = "SwipeBackgroundColor"
                        )
                        val iconColor by animateColorAsState(
                            when {
                                dismissState.targetValue != SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.onError
                                dismissState.dismissDirection != SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.onErrorContainer
                                else -> Color.Transparent
                            },
                            label = "SwipeIconColor"
                        )
                        val alignment = when (dismissState.dismissDirection) {
                            SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                            SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                            SwipeToDismissBoxValue.Settled -> Alignment.CenterEnd
                        }

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(shape)
                                        .drawBehind { drawRect(color) }
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = alignment
                                ) {
                                    if (dismissState.dismissDirection != SwipeToDismissBoxValue.Settled) {
                                        Icon(
                                            painter = painterResource(Res.drawable.trash),
                                            contentDescription = stringResource(Res.string.remove_desc),
                                            tint = iconColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            },
                            onDismiss = {
                                onRemoveItem(item)
                            },
                            gesturesEnabled = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .animateItem()
                        ) {
                            TicketItemRow(
                                item = item,
                                index = index,
                                previousProductId = previousProductId,
                                nextProductId = nextProductId,
                                shape = shape,
                                isRowFocused = isRowFocused,
                                focusRequester = focusRequester,
                                focusRequesters = focusRequesters,
                                onSelectedIndexChange = onSelectedIndexChange,
                                onUpdateQuantity = onUpdateQuantity,
                                onSetQuantity = onSetQuantity,
                                onRemoveItem = onRemoveItem,
                                onCycleItemTier = onCycleItemTier,
                                isNarrow = isNarrow,
                                onQuantityFocusChanged = { focused ->
                                    if (focused) {
                                        focusedQuantityProductId = item.product.id
                                        onQuantityFocusChanged(true)
                                    } else if (focusedQuantityProductId == item.product.id) {
                                        focusedQuantityProductId = null
                                        onQuantityFocusChanged(false)
                                    }
                                }
                            )
                        }
                    } else {
                        TicketItemRow(
                            item = item,
                            index = index,
                            previousProductId = previousProductId,
                            nextProductId = nextProductId,
                            shape = shape,
                            isRowFocused = isRowFocused,
                            focusRequester = focusRequester,
                            focusRequesters = focusRequesters,
                            onSelectedIndexChange = onSelectedIndexChange,
                            onUpdateQuantity = onUpdateQuantity,
                            onSetQuantity = onSetQuantity,
                            onRemoveItem = onRemoveItem,
                            onCycleItemTier = onCycleItemTier,
                            isNarrow = isNarrow,
                            onQuantityFocusChanged = { focused ->
                                if (focused) {
                                    focusedQuantityProductId = item.product.id
                                    onQuantityFocusChanged(true)
                                } else if (focusedQuantityProductId == item.product.id) {
                                    focusedQuantityProductId = null
                                    onQuantityFocusChanged(false)
                                }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Totals and Checkout Button
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val productCount = cartItems.size
            val piecesCount = cartItems.sumOf { if (it.product.por_peso == 1L) 1.0 else it.quantity }
            val formattedPieces = if (piecesCount % 1.0 == 0.0) {
                piecesCount.toInt().toString()
            } else {
                ((piecesCount * 1000.0).roundToInt() / 1000.0).toString()
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.items_count_label, productCount),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(Res.string.pieces_count_label, formattedPieces),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            val totalWithoutDiscount = (cartItems.sumOf { it.originalPrice * it.quantity } * 100.0).roundToLong() / 100.0
            val hasDiscount = cartItems.any { ((it.originalPrice * 100.0).roundToLong() - (it.product.precio * 100.0).roundToLong()) > 0L }

            if (hasDiscount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(Res.string.total_without_discount_label),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    Text(
                        "$${totalWithoutDiscount.toString().formatPrice()}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = googleFlexNumeric,
                        textDecoration = TextDecoration.LineThrough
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
                    style = if (isNarrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
                    fontFamily = googleFlexHero,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Selector / Asignación de Cliente
            Surface(
                shape = ShapeDefaults.topListItemShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().requiredHeight(56.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.person),
                        contentDescription = null,
                        tint = if (selectedCustomer != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = selectedCustomer?.nombre ?: stringResource(Res.string.general_public_label),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val discountType = selectedCustomer?.effectiveDiscountType ?: CustomerDiscountType.NONE
                            val badgeInfo = when (discountType) {
                                CustomerDiscountType.WHOLESALE -> Triple(
                                    stringResource(Res.string.badge_customer_always_wholesale),
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                CustomerDiscountType.COST_PLUS_PERCENTAGE -> {
                                    val pct = selectedCustomer?.porcentajeDescuento ?: 0.0
                                    val formattedPct = if (pct % 1.0 == 0.0) pct.toLong().toString() else pct.toString()
                                    Triple(
                                        "Costo +$formattedPct%",
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                CustomerDiscountType.RETAIL_MINUS_PERCENTAGE -> {
                                    val pct = selectedCustomer?.porcentajeDescuento ?: 0.0
                                    val formattedPct = if (pct % 1.0 == 0.0) pct.toLong().toString() else pct.toString()
                                    Triple(
                                        "Desc. -$formattedPct%",
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                CustomerDiscountType.NONE -> null
                            }
                            if (badgeInfo != null) {
                                val (badgeText, badgeBg, badgeFg) = badgeInfo
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = googleFlexBadge,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = badgeFg,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        if (selectedCustomer != null) {
                            if (selectedCustomer.saldoDeudor > 0.0) {
                                Text(
                                    text = stringResource(Res.string.customer_balance_format, selectedCustomer.saldoDeudor.toString().formatPrice()),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = stringResource(Res.string.customer_no_debt_pending),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(Res.string.no_customer_assigned),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (selectedCustomer != null) {
                        IconButton(
                            onClick = onClearCustomerClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.close),
                                contentDescription = stringResource(Res.string.remove_customer_button),
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    OutlinedButton(
                        onClick = onAssignCustomerClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = if (selectedCustomer != null) stringResource(Res.string.change_customer_button) else stringResource(Res.string.assign_customer_button),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onCheckout,
                enabled = cartItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                shape = ShapeDefaults.bottomListItemShape,
                modifier = Modifier.fillMaxWidth().requiredHeight(56.dp)
            ) {
                Text(
                    text = if (isAndroid()) stringResource(Res.string.checkout_button) else stringResource(Res.string.checkout_hotkey),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TicketItemRow(
    item: CartItem,
    index: Int,
    previousProductId: String?,
    nextProductId: String?,
    shape: androidx.compose.ui.graphics.Shape,
    isRowFocused: Boolean,
    focusRequester: FocusRequester,
    focusRequesters: Map<String, FocusRequester>,
    onSelectedIndexChange: (Int) -> Unit,
    onUpdateQuantity: (CartItem, Double) -> Unit,
    onSetQuantity: (CartItem, Double) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onCycleItemTier: (CartItem) -> Unit = {},
    isNarrow: Boolean = false,
    onQuantityFocusChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isTextFieldFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (!isAndroid()) {
                    Modifier
                        .focusRequester(focusRequester)
                        .focusable()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused || focusState.hasFocus) {
                                onSelectedIndexChange(index)
                            }
                        }
                        .onKeyEvent { keyEvent ->
                            !isTextFieldFocused && keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                                Key.DirectionUp -> {
                                    if (previousProductId != null) {
                                        focusRequesters[previousProductId]?.requestFocus()
                                    }
                                    true
                                }

                                Key.DirectionDown -> {
                                    if (nextProductId != null) {
                                        focusRequesters[nextProductId]?.requestFocus()
                                    }
                                    true
                                }

                                Key.Plus, Key.NumPadAdd, Key.Equals -> {
                                    val increment = if (item.product.por_peso == 1L) 0.1 else 1.0
                                    onUpdateQuantity(item, increment)
                                    true
                                }

                                Key.Minus, Key.NumPadSubtract -> {
                                    val decrement = if (item.product.por_peso == 1L) 0.1 else 1.0
                                    if (item.quantity - decrement <= 0.0) {
                                        onRemoveItem(item)
                                    } else {
                                        onUpdateQuantity(item, -decrement)
                                    }
                                    true
                                }

                                Key.Delete -> {
                                    onRemoveItem(item)
                                    true
                                }

                                else -> false
                            }
                        }
                        .clickable {
                            focusRequester.requestFocus()
                            onSelectedIndexChange(index)
                        }
                } else {
                    Modifier.clickable {
                        onSelectedIndexChange(index)
                    }
                }
            )
            .background(
                if (isRowFocused && !isAndroid()) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .then(
                if (isRowFocused && !isAndroid()) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = shape
                    )
                } else Modifier
            )
            .padding(horizontal = 12.dp, vertical = if (isNarrow) 8.dp else 10.dp)
    ) {
        if (isNarrow) {
            // COMPACT / NARROW VIEW: Single-Row with 2-Line Left Info Column
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.product.nombre,
                        fontFamily = googleFlexTitle,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ItemPriceTierBadge(
                            item = item,
                            onCycleTier = { onCycleItemTier(item) }
                        )
                        ItemUnitPriceCalcText(item = item)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ItemQuantityControls(
                        item = item,
                        index = index,
                        isTextFieldFocused = isTextFieldFocused,
                        onFocusChanged = { focused ->
                            isTextFieldFocused = focused
                            onQuantityFocusChanged(focused)
                        },
                        onUpdateQuantity = onUpdateQuantity,
                        onSetQuantity = onSetQuantity,
                        onRemoveItem = onRemoveItem,
                        focusRequester = focusRequester,
                        onSelectedIndexChange = onSelectedIndexChange,
                        isCompact = true
                    )
                    ItemTotalPriceText(item = item)
                }
            }
        } else {
            // WIDE VIEW: Single-Row Layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProductTitleAndBadge(
                    item = item,
                    onCycleTier = { onCycleItemTier(item) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ItemQuantityControls(
                        item = item,
                        index = index,
                        isTextFieldFocused = isTextFieldFocused,
                        onFocusChanged = { focused ->
                            isTextFieldFocused = focused
                            onQuantityFocusChanged(focused)
                        },
                        onUpdateQuantity = onUpdateQuantity,
                        onSetQuantity = onSetQuantity,
                        onRemoveItem = onRemoveItem,
                        focusRequester = focusRequester,
                        onSelectedIndexChange = onSelectedIndexChange
                    )
                    ItemUnitPriceCalcText(item = item)
                    ItemTotalPriceText(item = item)
                }
            }
        }
    }
}

@Composable
private fun ProductTitleAndBadge(
    item: CartItem,
    onCycleTier: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = item.product.nombre,
            fontFamily = googleFlexTitle,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )

        ItemPriceTierBadge(
            item = item,
            onCycleTier = onCycleTier
        )
    }
}

@Composable
private fun ItemPriceTierBadge(
    item: CartItem,
    onCycleTier: () -> Unit
) {
    val hasPriceDiff = item.product.precio != item.originalPrice
    val isWholesale = item.appliedTier == PriceTier.WHOLESALE || (item.product.precio == item.product.precio_mayoreo && item.product.precio_mayoreo > 0.0)

    if (!item.isPriceLocked && hasPriceDiff) {
        val (badgeText, badgeBg, badgeFg) = if (isWholesale) {
            Triple(
                stringResource(Res.string.wholesale_badge),
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            Triple(
                "DESC.",
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Surface(
            color = badgeBg,
            contentColor = badgeFg,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier
                .clip(MaterialTheme.shapes.extraSmall)
                .clickable(onClick = onCycleTier)
        ) {
            Text(
                text = badgeText,
                fontFamily = googleFlexBadge,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun ItemQuantityControls(
    item: CartItem,
    index: Int,
    isTextFieldFocused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onUpdateQuantity: (CartItem, Double) -> Unit,
    onSetQuantity: (CartItem, Double) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    focusRequester: FocusRequester,
    onSelectedIndexChange: (Int) -> Unit,
    isCompact: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = {
                val decrement = if (item.product.por_peso == 1L) 0.1 else 1.0
                if (item.quantity - decrement <= 0.0) {
                    onRemoveItem(item)
                } else {
                    onUpdateQuantity(item, -decrement)
                }
            },
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.remove),
                contentDescription = stringResource(Res.string.decrease_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        val formattedQuantity = remember(item.quantity, item.product.por_peso) {
            item.quantity.formatQuantity(item.product.por_peso == 1L)
        }
        val quantityState = remember(item.product.id) {
            TextFieldState(formattedQuantity)
        }

        LaunchedEffect(formattedQuantity) {
            if (!isTextFieldFocused && quantityState.text.toString() != formattedQuantity) {
                quantityState.setTextAndPlaceCursorAtEnd(formattedQuantity)
            }
        }

        BasicTextField(
            state = quantityState,
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = InputTransformation {
                val s = asCharSequence()
                val isValid = if (item.product.por_peso == 1L) {
                    s.all { it.isDigit() || it == '.' } && s.count { it == '.' } <= 1
                } else {
                    s.all { it.isDigit() }
                }
                if (!isValid) {
                    revertAllChanges()
                }
            },
            textStyle = TextStyle(
                fontFamily = googleFlexNumeric,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (item.product.por_peso == 1L) KeyboardType.Decimal else KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            onKeyboardAction = {
                val currentText = quantityState.text.toString()
                if (currentText != formattedQuantity) {
                    val parsed = currentText.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        onSetQuantity(item, parsed)
                    } else if (parsed != null && parsed <= 0.0) {
                        onRemoveItem(item)
                    } else {
                        quantityState.setTextAndPlaceCursorAtEnd(formattedQuantity)
                    }
                }
                if (!isAndroid()) {
                    focusRequester.requestFocus()
                }
            },
            modifier = Modifier
                .width(if (isCompact) 36.dp else 44.dp)
                .background(
                    if (isTextFieldFocused) MaterialTheme.colorScheme.surface
                    else Color.Transparent,
                )
                .padding(vertical = 2.dp)
                .onPreviewKeyEvent { keyEvent ->
                    keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            val currentText = quantityState.text.toString()
                            if (currentText != formattedQuantity) {
                                val parsed = currentText.toDoubleOrNull()
                                if (parsed != null && parsed > 0.0) {
                                    onSetQuantity(item, parsed)
                                } else if (parsed != null && parsed <= 0.0) {
                                    onRemoveItem(item)
                                } else {
                                    quantityState.setTextAndPlaceCursorAtEnd(formattedQuantity)
                                }
                            }
                            if (!isAndroid()) {
                                focusRequester.requestFocus()
                            }
                            true
                        }

                        Key.Escape -> {
                            quantityState.setTextAndPlaceCursorAtEnd(item.quantity.formatQuantity(item.product.por_peso == 1L))
                            if (!isAndroid()) {
                                focusRequester.requestFocus()
                            }
                            true
                        }

                        else -> false
                    }
                }
                .onFocusChanged { focusState ->
                    onFocusChanged(focusState.isFocused)
                    if (focusState.isFocused) {
                        onSelectedIndexChange(index)
                        quantityState.edit {
                            selection = TextRange(0, length)
                        }
                    }
                    if (!focusState.isFocused) {
                        val currentText = quantityState.text.toString()
                        if (currentText != formattedQuantity) {
                            val parsed = currentText.toDoubleOrNull()
                            if (parsed != null && parsed > 0.0) {
                                onSetQuantity(item, parsed)
                            } else if (parsed != null && parsed <= 0.0) {
                                onRemoveItem(item)
                            } else {
                                quantityState.setTextAndPlaceCursorAtEnd(formattedQuantity)
                            }
                        }
                    }
                }
        )

        IconButton(
            onClick = {
                val increment = if (item.product.por_peso == 1L) 0.1 else 1.0
                onUpdateQuantity(item, increment)
            },
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.add),
                contentDescription = stringResource(Res.string.increase_desc),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ItemUnitPriceCalcText(item: CartItem) {
    Text(
        text = "$${item.product.precio.toString().formatPrice()} x ${item.quantity.formatQuantity(item.product.por_peso == 1L)}",
        fontFamily = googleFlexCondensed,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false
    )
}

@Composable
private fun ItemTotalPriceText(item: CartItem) {
    val hasDiscount = ((item.originalPrice * 100.0).roundToLong() - (item.product.precio * 100.0).roundToLong()) > 0L
    Column(horizontalAlignment = Alignment.End) {
        if (hasDiscount) {
            Text(
                text = "$${(item.originalPrice * item.quantity).toString().formatPrice()}",
                fontFamily = googleFlexCondensed,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End
            )
        }
        Text(
            text = "$${(item.product.precio * item.quantity).toString().formatPrice()}",
            fontFamily = googleFlexNumeric,
            fontSize = 14.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (hasDiscount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End
        )
    }
}
