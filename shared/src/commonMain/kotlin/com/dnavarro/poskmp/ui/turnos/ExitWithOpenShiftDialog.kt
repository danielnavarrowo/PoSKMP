package com.dnavarro.poskmp.ui.turnos

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import com.dnavarro.poskmp.theme.ShapeDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dnavarro.poskmp.ExitProgressStep
import com.dnavarro.poskmp.domain.model.CashierShift
import com.dnavarro.poskmp.util.isAndroid
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.check
import poskmp.shared.generated.resources.exit_backup_sync_error
import poskmp.shared.generated.resources.exit_backup_sync_step_backup
import poskmp.shared.generated.resources.exit_backup_sync_step_sync
import poskmp.shared.generated.resources.exit_backup_sync_success
import poskmp.shared.generated.resources.exit_dialog_cancel_button
import poskmp.shared.generated.resources.exit_dialog_close_shift_and_exit_button
import poskmp.shared.generated.resources.exit_dialog_leave_shift_open_and_exit_button
import poskmp.shared.generated.resources.exit_dialog_waiting_backup
import poskmp.shared.generated.resources.exit_with_open_shift_message
import poskmp.shared.generated.resources.exit_with_open_shift_title
import poskmp.shared.generated.resources.warning
import com.dnavarro.poskmp.ui.components.AppAlertDialog

@Composable
fun ExitWithOpenShiftDialog(
    activeShift: CashierShift,
    exitStep: ExitProgressStep,
    exitErrorMessage: String?,
    autoBackupEnabled: Boolean,
    isWaitingToExit: Boolean,
    onPerformCutAndExit: () -> Unit,
    onExitLeavingShiftOpen: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val closeShiftButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (!isAndroid()) {
            delay(100.milliseconds)
            try {
                closeShiftButtonFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    AppAlertDialog(
        onDismissRequest = { if (!isWaitingToExit) onCancel() },
        modifier = modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .then(
                if (!isAndroid()) {
                    Modifier
                        .focusable()
                        .onPreviewKeyEvent { keyEvent ->
                            keyEvent.type == KeyEventType.KeyDown && when (keyEvent.key) {
                                Key.Enter, Key.NumPadEnter -> {
                                    if (!isWaitingToExit) {
                                        onPerformCutAndExit()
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(Res.drawable.warning),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(Res.string.exit_with_open_shift_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.exit_with_open_shift_message, activeShift.cashierName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Progreso de Respaldo y Sincronización en Segundo Plano (Desktop)
                if (autoBackupEnabled && !isAndroid() && exitStep != ExitProgressStep.IDLE) {
                    Surface(
                        color = when (exitStep) {
                            ExitProgressStep.SUCCESS -> Color(0xFF10B981).copy(alpha = 0.12f)
                            ExitProgressStep.FAILURE -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        shape = ShapeDefaults.cardShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (exitStep) {
                                ExitProgressStep.BACKING_UP -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(Res.string.exit_backup_sync_step_backup),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                ExitProgressStep.SYNCING_CLOUD -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(Res.string.exit_backup_sync_step_sync),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                ExitProgressStep.SUCCESS -> {
                                    Icon(
                                        painter = painterResource(Res.drawable.check),
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(Res.string.exit_backup_sync_success),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF065F46)
                                    )
                                }
                                ExitProgressStep.FAILURE -> {
                                    Icon(
                                        painter = painterResource(Res.drawable.warning),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = exitErrorMessage?.let { stringResource(Res.string.exit_backup_sync_error, it) }
                                            ?: stringResource(Res.string.exit_backup_sync_error, ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                ExitProgressStep.IDLE -> {}
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = onPerformCutAndExit,
                        enabled = !isWaitingToExit,
                        shape = ShapeDefaults.topListItemShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .requiredHeight(56.dp)
                            .then(if (!isAndroid()) Modifier.focusRequester(closeShiftButtonFocusRequester) else Modifier)
                    ) {
                        Text(
                            if (isAndroid()) stringResource(Res.string.exit_dialog_close_shift_and_exit_button)
                            else "${stringResource(Res.string.exit_dialog_close_shift_and_exit_button)} (Enter)"
                        )
                    }

                    FilledTonalButton(
                        onClick = onExitLeavingShiftOpen,
                        enabled = !isWaitingToExit,
                        shape = ShapeDefaults.middleListItemShape,
                        modifier = Modifier.fillMaxWidth().requiredHeight(56.dp)
                    ) {
                        if (isWaitingToExit) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.exit_dialog_waiting_backup))
                        } else {
                            Text(stringResource(Res.string.exit_dialog_leave_shift_open_and_exit_button))
                        }
                    }

                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isWaitingToExit,
                        shape = ShapeDefaults.bottomListItemShape,
                        modifier = Modifier.fillMaxWidth().requiredHeight(56.dp)
                    ) {
                        Text(stringResource(Res.string.exit_dialog_cancel_button))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )
}
