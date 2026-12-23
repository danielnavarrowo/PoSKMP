package com.dnavarro.poskmp.ui.turnos

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnavarro.poskmp.domain.model.Cashier
import com.dnavarro.poskmp.util.isAndroid
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.cashier_label
import poskmp.shared.generated.resources.go_to_cashier_settings_button
import poskmp.shared.generated.resources.initial_cash_label
import poskmp.shared.generated.resources.no_cashiers_prompt_desc
import poskmp.shared.generated.resources.no_cashiers_prompt_title
import poskmp.shared.generated.resources.open_shift_button
import poskmp.shared.generated.resources.open_shift_dialog_subtitle
import poskmp.shared.generated.resources.open_shift_dialog_title
import poskmp.shared.generated.resources.person
import poskmp.shared.generated.resources.pin_label
import poskmp.shared.generated.resources.pin_placeholder
import poskmp.shared.generated.resources.settings
import poskmp.shared.generated.resources.warning
import kotlin.time.Duration.Companion.milliseconds
import com.dnavarro.poskmp.ui.components.AppExposedDropdownMenu

@Composable
fun OpenShiftView(
    cashiers: List<Cashier>,
    isOpening: Boolean,
    errorMessage: String?,
    onOpenShift: (cashierId: String, pin: String, initialCash: Double) -> Unit,
    onClearError: () -> Unit,
    onNavigateToSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedCashier by remember(cashiers) { mutableStateOf(cashiers.firstOrNull()) }
    var isDropdownExpanded by remember { mutableStateOf(false) }
    val pinState = remember { TextFieldState("") }
    var initialCashText by remember { mutableStateOf("0") }

    val quickAmounts = listOf(0, 200, 500, 1000, 2000)

    val canSubmit = selectedCashier != null && pinState.text.isNotBlank() && !isOpening
    val submit = {
        val cashier = selectedCashier
        val amount = initialCashText.toDoubleOrNull() ?: 0.0
        if (cashier != null && canSubmit) {
            onOpenShift(cashier.id, pinState.text.toString(), amount)
        }
    }

    val pinFocusRequester = remember { FocusRequester() }

    LaunchedEffect(cashiers) {
        if (selectedCashier == null || !cashiers.any { it.id == selectedCashier?.id }) {
            selectedCashier = cashiers.firstOrNull()
        }
        if (!isAndroid() && cashiers.isNotEmpty()) {
            delay(100.milliseconds)
            try {
                pinFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    val currentOnClearError by rememberUpdatedState(onClearError)
    if (errorMessage != null) {
        LaunchedEffect(pinState.text, initialCashText, selectedCashier) {
            currentOnClearError()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        ElevatedCard(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .onPreviewKeyEvent { keyEvent ->
                    keyEvent.type == KeyEventType.KeyDown && (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) && if (!isDropdownExpanded && canSubmit) {
                        submit()
                        true
                    } else false
                },
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            )
        ) {
            if (cashiers.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(Res.drawable.person),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.no_cashiers_prompt_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(Res.string.no_cashiers_prompt_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (onNavigateToSettings != null) {
                        Button(
                            onClick = onNavigateToSettings,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.settings),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(Res.string.go_to_cashier_settings_button),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 32.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                // Header Icon & Title
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.person),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.open_shift_dialog_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(Res.string.open_shift_dialog_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Form Fields
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Selector de cajero
                    ExposedDropdownMenuBox(
                        expanded = isDropdownExpanded,
                        onExpandedChange = { isDropdownExpanded = !isDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCashier?.nombre ?: stringResource(Res.string.cashier_label),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(Res.string.cashier_label)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                                .pointerHoverIcon(PointerIcon.Hand, overrideDescendants = true)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(pass = PointerEventPass.Initial).consume()
                                    }
                                },
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        AppExposedDropdownMenu(
                            expanded = isDropdownExpanded,
                            onDismissRequest = { isDropdownExpanded = false }
                        ) {
                            cashiers.forEach { cashier ->
                                DropdownMenuItem(
                                    text = { Text(cashier.nombre, style = MaterialTheme.typography.bodyLarge) },
                                    onClick = {
                                        selectedCashier = cashier
                                        isDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Campo de PIN
                    OutlinedSecureTextField(
                        state = pinState,
                        label = { Text(stringResource(Res.string.pin_label)) },
                        placeholder = { Text(stringResource(Res.string.pin_placeholder)) },
                        inputTransformation = InputTransformation {
                            val current = asCharSequence()
                            if (current.length > 4) {
                                revertAllChanges()
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        onKeyboardAction = {
                            if (canSubmit) {
                                submit()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (!isAndroid()) Modifier.focusRequester(pinFocusRequester) else Modifier),
                        shape = MaterialTheme.shapes.medium
                    )

                    // Campo de Fondo Inicial
                    Column {
                        OutlinedTextField(
                            value = initialCashText,
                            onValueChange = { initialCashText = it.filter { char -> char.isDigit() || char == '.' } },
                            label = { Text(stringResource(Res.string.initial_cash_label)) },
                            prefix = { Text("$ ", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (canSubmit) {
                                        submit()
                                    }
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Chips de montos rápidos
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            quickAmounts.forEach { amount ->
                                val isSelected = initialCashText.toDoubleOrNull() == amount.toDouble()
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { initialCashText = amount.toString() },
                                    label = { Text("$$amount", fontSize = 12.sp) },
                                    shape = FilterChipDefaults.shape
                                )
                            }
                        }
                    }

                    // Mensaje de Error si ocurrió alguno
                    if (errorMessage != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.warning),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Botón Iniciar Turno
                Button(
                    onClick = submit,
                    enabled = canSubmit,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isOpening) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = stringResource(Res.string.open_shift_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
}
