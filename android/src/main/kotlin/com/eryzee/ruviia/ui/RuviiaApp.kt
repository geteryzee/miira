package com.eryzee.ruviia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eryzee.ruviia.R
import com.eryzee.ruviia.data.LedgerSnapshot
import com.eryzee.ruviia.data.OfflineLedgerRepository
import com.eryzee.ruviia.theme.Tokens
import java.time.LocalDate

internal typealias LedgerAction = (OfflineLedgerRepository) -> String?
internal typealias LedgerCompletion = (LedgerSnapshot?, String?, String?) -> Unit
internal typealias LedgerRefresh = (LedgerCompletion) -> Unit
internal typealias LedgerSubmit = (LedgerAction, (String?) -> Unit) -> Unit

private enum class LedgerPage {
    HOME,
    INCOME,
    HISTORY,
    WALLET,
    FUEL,
    SETTINGS,
}

@Composable
internal fun RuviiaApp(
    onRefresh: LedgerRefresh,
    onAction: (LedgerAction, LedgerCompletion) -> Unit,
) {
    var snapshot by remember { mutableStateOf<LedgerSnapshot?>(null) }
    var page by remember { mutableStateOf(LedgerPage.HOME) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var undoTransactionId by remember { mutableStateOf<String?>(null) }

    fun refreshData() {
        busy = true
        onRefresh { result, failure, _ ->
            snapshot = result
            error = failure
            busy = false
        }
    }
    LaunchedEffect(Unit) { refreshData() }

    val submit: LedgerSubmit = { action, onSuccess ->
        if (!busy) {
            busy = true
            error = null
            onAction(action) { updated, failure, result ->
                if (updated != null) snapshot = updated
                error = failure
                busy = false
                if (failure == null) onSuccess(result)
            }
        }
    }

    val current = snapshot
    Scaffold(
        bottomBar = {
            NavigationBar {
                LedgerPage.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = page == destination,
                        onClick = { page = destination },
                        icon = { Text(destination.label().take(1)) },
                        label = { Text(destination.label()) },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
    ) { padding ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(padding),
            color = MaterialTheme.colorScheme.background,
        ) {
            when {
                current == null && busy -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CircularProgressIndicator() }
                current == null -> Column(
                    modifier = Modifier.fillMaxSize().padding(Tokens.Spacing.lg),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.load_error), color = MaterialTheme.colorScheme.error)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = { refreshData() }, enabled = !busy) {
                        Text(stringResource(R.string.retry_action))
                    }
                }
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    if (error != null) {
                        Row(
                            modifier = Modifier.padding(horizontal = Tokens.Spacing.lg, vertical = Tokens.Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.operation_error, error.orEmpty()),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    when (page) {
                        LedgerPage.HOME -> HomeScreen(
                            snapshot = current,
                            busy = busy,
                            undoAvailable = undoTransactionId != null,
                            onSave = { entry, categoryId, onSaved ->
                                submit(
                                    { repository ->
                                        repository.addQuickEntry(
                                            amount = entry.amount,
                                            account = entry.account,
                                            category = categoryId,
                                            note = entry.note,
                                            tags = entry.tags,
                                            fuel = entry.fuel?.let {
                                                com.eryzee.ruviia.core.FuelDetails(
                                                    litersMilli = it.litersMilli,
                                                    litersEstimated = it.litersEstimated,
                                                    odometerKm = it.odometerKm,
                                                    full = it.full,
                                                )
                                            },
                                        )
                                    },
                                ) { id ->
                                    undoTransactionId = id
                                    onSaved()
                                }
                            },
                            onUndo = {
                                val transactionId = undoTransactionId ?: return@HomeScreen
                                submit({ repository -> repository.undoTransaction(transactionId); null }) {
                                    undoTransactionId = null
                                }
                            },
                            onNavigateToHistory = { page = LedgerPage.HISTORY },
                        )
                        LedgerPage.INCOME -> IncomeScreen(
                            state = current.state,
                            busy = busy,
                            undoAvailable = undoTransactionId != null,
                            onSave = { account, amount, note, onSaved ->
                                submit({ repository -> repository.addIncome(amount, account, note) }) { id ->
                                    undoTransactionId = id
                                    onSaved()
                                }
                            },
                            onUndo = {
                                val transactionId = undoTransactionId ?: return@IncomeScreen
                                submit({ repository -> repository.undoTransaction(transactionId); null }) {
                                    undoTransactionId = null
                                }
                            },
                        )
                        LedgerPage.HISTORY -> HistoryScreen(
                            state = current.state,
                            busy = busy,
                            onUpdate = { id, changes ->
                                submit({ repository -> repository.updateTransaction(id, changes); null }) {}
                            },
                            onDelete = { id ->
                                submit({ repository -> repository.deleteTransaction(id); null }) {}
                            },
                        )
                        LedgerPage.WALLET -> WalletScreen(
                            state = current.state,
                            busy = busy,
                            onTransfer = { from, to, amount, note, onSaved ->
                                submit({ repository -> repository.createTransfer(from, to, amount, note); null }) {
                                    onSaved()
                                }
                            },
                            onRecount = { amount ->
                                submit({ repository -> repository.recountCash("tunai", amount); null }) {}
                            },
                            onAccountUpsert = { account, onSaved ->
                                submit({ repository -> repository.upsertAccount(account); null }) { onSaved() }
                            },
                            onAccountDelete = { accountId, onDeleted ->
                                submit({ repository -> repository.deleteAccount(accountId); null }) { onDeleted() }
                            },
                            onSetDefaultAccount = { accountId ->
                                submit({ repository -> repository.setDefaultAccount(accountId); null }) {}
                            },
                        )
                        LedgerPage.FUEL -> FuelScreen(state = current.state)
                        LedgerPage.SETTINGS -> SettingsScreen(
                            state = current.state,
                            busy = busy,
                            onAmountSetting = { key, amount ->
                                submit({ repository -> repository.setAmountSetting(key, amount); null }) {}
                            },
                            onTextSetting = { key, value ->
                                submit({ repository -> repository.setTextSetting(key, value); null }) {}
                            },
                            onFuelPrice = { effectiveFrom, amount ->
                                submit({ repository -> repository.setFuelPrice(effectiveFrom, amount); null }) {}
                            },
                            onCategory = { category ->
                                submit({ repository -> repository.upsertCategory(category); null }) {}
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerPage.label(): String = when (this) {
    LedgerPage.HOME -> stringResource(R.string.nav_home)
    LedgerPage.INCOME -> stringResource(R.string.nav_income)
    LedgerPage.HISTORY -> stringResource(R.string.nav_history)
    LedgerPage.WALLET -> stringResource(R.string.nav_wallet)
    LedgerPage.FUEL -> stringResource(R.string.nav_fuel)
    LedgerPage.SETTINGS -> stringResource(R.string.nav_settings)
}

internal fun today(): LocalDate = LocalDate.now()
