package com.eryzee.ruviia.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.eryzee.ruviia.R
import com.eryzee.ruviia.core.AccountDefinition
import com.eryzee.ruviia.core.AccountKind
import com.eryzee.ruviia.core.CategoryDefinition
import com.eryzee.ruviia.core.CategoryGuesser
import com.eryzee.ruviia.core.MergedState
import com.eryzee.ruviia.core.QuickEntryFailure
import com.eryzee.ruviia.core.QuickEntryParser
import com.eryzee.ruviia.core.QuickEntryResult
import com.eryzee.ruviia.core.SettingValue
import com.eryzee.ruviia.core.Transaction
import com.eryzee.ruviia.core.TransactionChange
import com.eryzee.ruviia.core.TransactionKind
import com.eryzee.ruviia.core.calculateAccountBalance
import com.eryzee.ruviia.core.calculateFuelEfficiencyMilliKmPerLiter
import com.eryzee.ruviia.core.estimateLitersMilli
import com.eryzee.ruviia.data.LedgerSnapshot
import com.eryzee.ruviia.theme.RuviiaTheme
import com.eryzee.ruviia.theme.Tokens
import java.text.NumberFormat
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import java.util.Locale

@Composable
private fun LedgerSection(
    title: String? = null,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Tokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
            content = {
                if (title != null) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                if (description != null) {
                    Text(
                        description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                content()
            }
        )
    }
}

@Composable
internal fun HomeScreen(
    snapshot: LedgerSnapshot,
    busy: Boolean,
    undoAvailable: Boolean,
    onSave: (com.eryzee.ruviia.core.ParsedQuickEntry, String, () -> Unit) -> Unit,
    onUndo: () -> Unit,
    onNavigateToHistory: () -> Unit,
) {
    val state = snapshot.state
    val focusRequester = remember { FocusRequester() }
    val categories = state.categoriesForUi()
    val accounts = state.accountsForUi()
    val defaultAccountId = state.defaultAccountId(accounts)
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedAccountId by remember(defaultAccountId) { mutableStateOf(defaultAccountId) }
    var input by remember { mutableStateOf("") }
    var parseError by remember { mutableStateOf<QuickEntryFailure?>(null) }
    val date = today()
    val fuelPrice = state.fuelPriceFor(date.toString())
    val parsedInputResult = remember(input, fuelPrice, selectedAccountId, accounts) {
        QuickEntryParser.parse(input, fuelPrice, selectedAccountId, accounts)
    }
    val parsedInput = (parsedInputResult as? QuickEntryResult.Success)?.entry
    val parsedInputAccount = parsedInput?.takeIf { it.accountWasExplicit }?.account
    val allowance = state.dailyAllowanceFor(date)
    val recentTransactions = state.transactions.values.sortedByDescending(Transaction::occurredAt).take(5)

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    fun saveInput() {
        when (val result = QuickEntryParser.parse(input, fuelPrice, selectedAccountId, accounts)) {
            is QuickEntryResult.Failure -> parseError = result.reason
            is QuickEntryResult.Success -> {
                parseError = null
                val categoryId = selectedCategoryId
                    ?.takeIf { id -> categories.any { it.id == id } }
                    ?: CategoryGuesser.guess(result.entry.note, categories)
                        ?.id
                        ?.takeIf { id -> categories.any { it.id == id } }
                    ?: return
                onSave(result.entry, categoryId) {
                    input = ""
                    selectedAccountId = defaultAccountId
                    selectedCategoryId = null
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item {
            Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineSmall)
        }
        item {
            LedgerSection(title = stringResource(R.string.allowance_remaining)) {
                Text(
                    text = formatCurrency(allowance.remaining),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(
                        R.string.allowance_summary,
                        formatCurrency(allowance.baseAllowance),
                        formatCurrency(allowance.carry),
                        formatCurrency(allowance.spent),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.quick_entry_section_title)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        parseError = null
                        selectedCategoryId = null
                        val parsed = QuickEntryParser.parse(it, fuelPrice, selectedAccountId, accounts)
                        if (parsed is QuickEntryResult.Success) {
                            CategoryGuesser.guess(parsed.entry.note, categories)
                                ?.id
                                ?.takeIf { id -> categories.any { category -> category.id == id } }
                                ?.let { id -> selectedCategoryId = id }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.quick_entry_label)) },
                    placeholder = { Text(stringResource(R.string.quick_entry_hint)) },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { saveInput() }),
                    isError = parseError != null,
                )
                parseError?.let {
                    Text(
                        text = quickEntryError(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    stringResource(R.string.entry_source_default, accountName(accounts, defaultAccountId)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                parsedInputAccount?.let { accountId ->
                    Text(
                        stringResource(R.string.entry_source_overridden, accountName(accounts, accountId)),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                ) {
                    accounts.forEach { account ->
                        val label = accountName(account)
                        if (account.id == (parsedInputAccount ?: selectedAccountId)) {
                            Button(onClick = { selectedAccountId = account.id }, enabled = !busy) {
                                Text(label)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { selectedAccountId = account.id },
                                enabled = !busy && parsedInputAccount == null,
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                ) {
                    categories.forEach { category ->
                        if (category.id == selectedCategoryId) {
                            Button(onClick = { selectedCategoryId = category.id }) {
                                Text(category.name)
                            }
                        } else {
                            OutlinedButton(onClick = { selectedCategoryId = category.id }) {
                                Text(category.name)
                            }
                        }
                    }
                }
                if (parsedInput != null && selectedCategoryId == null) {
                    Text(
                        stringResource(R.string.category_select_required),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Button(
                    onClick = { saveInput() },
                    enabled = !busy && input.isNotBlank() &&
                        (parsedInput == null || selectedCategoryId != null),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.save_transaction))
                }
                if (undoAvailable) {
                    TextButton(onClick = onUndo, enabled = !busy) {
                        Text(stringResource(R.string.undo_last_transaction))
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.recent_transactions), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onNavigateToHistory) { Text(stringResource(R.string.see_all)) }
            }
        }
        if (recentTransactions.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.no_transactions),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(recentTransactions, key = Transaction::id) { transaction ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                ) {
                    TransactionSummary(
                        transaction,
                        modifier = Modifier.padding(Tokens.Spacing.md),
                    )
                }
            }
        }
    }
}

@Composable
internal fun HistoryScreen(
    state: MergedState,
    busy: Boolean,
    onUpdate: (String, List<TransactionChange>) -> Unit,
    onDelete: (String) -> Unit,
) {
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var deleting by remember { mutableStateOf<Transaction?>(null) }
    val dayGroups = state.transactions.values
        .groupBy { it.occurredAt.take(10) }
        .toSortedMap(compareByDescending<String> { it })

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        item { Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineSmall) }
        if (dayGroups.isEmpty()) {
            item {
                LedgerSection {
                    Text(
                        stringResource(R.string.no_transactions),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        dayGroups.forEach { (date, transactions) ->
            item(key = date) {
                LedgerSection(
                    title = date,
                    description = stringResource(
                        R.string.daily_total,
                        formatCurrency(transactions.filter { it.kind == TransactionKind.EXPENSE }.sumAmounts()),
                    ),
                ) {}
            }
            items(transactions.sortedByDescending(Transaction::occurredAt), key = Transaction::id) { transaction ->
                TransactionRow(
                    transaction = transaction,
                    busy = busy,
                    onEdit = { editing = transaction },
                    onDelete = { deleting = transaction },
                )
            }
        }
    }

    editing?.let { transaction ->
        EditTransactionDialog(
            transaction = transaction,
            onDismiss = { editing = null },
            onSave = { changes ->
                onUpdate(transaction.id, changes)
                editing = null
            },
        )
    }
    deleting?.let { transaction ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_transaction_title)) },
            text = { Text(stringResource(R.string.delete_transaction_message, transaction.note)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(transaction.id)
                        deleting = null
                    },
                    enabled = !busy,
                ) { Text(stringResource(R.string.delete_action)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel_action)) }
            },
        )
    }
}

@Composable
internal fun IncomeScreen(
    state: MergedState,
    busy: Boolean,
    undoAvailable: Boolean,
    onSave: (String, Long, String?, () -> Unit) -> Unit,
    onUndo: () -> Unit,
) {
    val accounts = state.managedAccountsForUi()
    val accountIds = accounts.map(AccountDefinition::id)
    val defaultAccountId = state.defaultAccountId(accounts)
    var selectedAccountId by remember(accountIds, defaultAccountId) {
        mutableStateOf(defaultAccountId)
    }
    var amountInput by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        item {
            LedgerSection(
                title = stringResource(R.string.income_title),
                description = stringResource(R.string.income_description),
            ) {
                AccountDropdown(
                    label = stringResource(R.string.income_account_label),
                    accounts = accounts,
                    selectedAccountId = selectedAccountId,
                    enabled = !busy,
                    onSelected = { selectedAccountId = it; formError = false },
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter(Char::isDigit); formError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.income_amount_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    isError = formError,
                )
                if (formError) {
                    Text(stringResource(R.string.invalid_amount), color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.note_optional)) },
                    singleLine = true,
                    enabled = !busy,
                )
                Button(
                    onClick = {
                        val amount = amountInput.toLongOrNull()
                        if (amount == null || amount <= 0L) {
                            formError = true
                        } else {
                            onSave(selectedAccountId, amount, note.trim().ifEmpty { null }) {
                                amountInput = ""
                                note = ""
                                formError = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.income_save))
                }
                if (undoAvailable) {
                    TextButton(onClick = onUndo, enabled = !busy) {
                        Text(stringResource(R.string.undo_last_transaction))
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountDropdown(
    label: String,
    accounts: List<AccountDefinition>,
    selectedAccountId: String?,
    enabled: Boolean,
    onSelected: (String) -> Unit,
) {
    var expanded by remember(label) { mutableStateOf(false) }
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val selectedLabel = if (selectedAccount == null) {
        stringResource(R.string.account_select_placeholder)
    } else {
        accountOptionLabel(selectedAccount)
    }

    Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = !expanded },
                enabled = enabled && accounts.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    selectedLabel,
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.account_dropdown_indicator))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                accounts.forEach { account ->
                    DropdownMenuItem(
                        modifier = Modifier.testTag("account-option-${account.id}"),
                        text = { Text(accountOptionLabel(account)) },
                        onClick = {
                            onSelected(account.id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun accountOptionLabel(account: AccountDefinition): String =
    stringResource(
        R.string.account_option_label,
        accountName(account),
        accountKindName(account.kind),
    )

@Composable
private fun TransactionRow(
    transaction: Transaction,
    busy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(
            modifier = Modifier.padding(Tokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
        ) {
            TransactionSummary(transaction)
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm)) {
                TextButton(onClick = onEdit, enabled = !busy) { Text(stringResource(R.string.edit_action)) }
                TextButton(onClick = onDelete, enabled = !busy) { Text(stringResource(R.string.delete_action)) }
            }
        }
    }
}

@Composable
private fun EditTransactionDialog(
    transaction: Transaction,
    onDismiss: () -> Unit,
    onSave: (List<TransactionChange>) -> Unit,
) {
    var amount by remember(transaction.id) { mutableStateOf(transaction.amount.toString()) }
    var note by remember(transaction.id) { mutableStateOf(transaction.note) }
    var category by remember(transaction.id) { mutableStateOf(transaction.category) }
    var invalid by remember(transaction.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_transaction_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit); invalid = false },
                    label = { Text(stringResource(R.string.amount_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    isError = invalid,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(stringResource(R.string.category_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.note_label)) },
                    singleLine = true,
                )
                if (invalid) Text(stringResource(R.string.invalid_amount), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = amount.toLongOrNull()
                    if (parsedAmount == null || parsedAmount <= 0L || category.isBlank()) {
                        invalid = true
                    } else {
                        onSave(
                            listOf(
                                TransactionChange.Amount(parsedAmount),
                                TransactionChange.Category(category.trim()),
                                TransactionChange.Note(note.trim()),
                            ),
                        )
                    }
                },
            ) { Text(stringResource(R.string.save_action)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) } },
    )
}

@Composable
internal fun WalletScreen(
    state: MergedState,
    busy: Boolean,
    onTransfer: (String, String, Long, String?, () -> Unit) -> Unit,
    onRecount: (Long) -> Unit,
    onAccountUpsert: (AccountDefinition, () -> Unit) -> Unit,
    onAccountDelete: (String, () -> Unit) -> Unit,
    onSetDefaultAccount: (String) -> Unit,
) {
    val accounts = state.accountsForUi()
    val defaultAccountId = state.defaultAccountId(accounts)
    val transferAccounts = state.managedAccountsForUi()
    val transferAccountIds = transferAccounts.map(AccountDefinition::id)
    val defaultTransferSource = state.defaultAccountId(transferAccounts)
    val defaultTransferDestination = if (defaultTransferSource == "tunai") {
        transferAccounts.firstOrNull { it.id != defaultTransferSource }?.id
    } else {
        "tunai"
    }
    var addingAccount by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountDefinition?>(null) }
    var from by remember(transferAccountIds, defaultTransferSource) { mutableStateOf(defaultTransferSource) }
    var to by remember(transferAccountIds, defaultTransferSource) { mutableStateOf(defaultTransferDestination) }
    var transferAmount by remember { mutableStateOf("") }
    var transferNote by remember { mutableStateOf("") }
    var countedAmount by remember { mutableStateOf("") }
    var transferAmountError by remember { mutableStateOf(false) }
    var recountError by remember { mutableStateOf(false) }
    val cashBalance = calculateAccountBalance("tunai", state.transactions.values, state.transfers.values)
    val destinationAccounts = transferAccounts.filter { it.id != from }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().testTag("wallet_screen_list"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        item { Text(stringResource(R.string.wallet_title), style = MaterialTheme.typography.headlineSmall) }
        item {
            LedgerSection(title = stringResource(R.string.accounts_title)) {
                Button(
                    onClick = { addingAccount = true },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.add_account))
                }
            }
        }
        items(accounts, key = AccountDefinition::id) { account ->
            val balance = calculateAccountBalance(account.id, state.transactions.values, state.transfers.values)
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Tokens.Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(accountName(account), style = MaterialTheme.typography.titleMedium)
                            Text(accountKindName(account.kind), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (account.aliases.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.account_aliases_summary, account.aliases.joinToString { "@$it" }),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            formatCurrency(balance),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                    ) {
                        if (account.id == defaultAccountId) {
                            Text(stringResource(R.string.default_account_label), color = MaterialTheme.colorScheme.primary)
                        } else {
                            TextButton(
                                onClick = { onSetDefaultAccount(account.id) },
                                enabled = !busy,
                            ) { Text(stringResource(R.string.set_default_account)) }
                        }
                        TextButton(onClick = { editingAccount = account }, enabled = !busy) {
                            Text(stringResource(R.string.edit_action))
                        }
                        if (account.id != "tunai") {
                            TextButton(
                                onClick = {
                                    onAccountDelete(account.id) {
                                        if (editingAccount?.id == account.id) editingAccount = null
                                    }
                                },
                                enabled = !busy && account.id !in state.accountUsage && balance == 0L,
                            ) { Text(stringResource(R.string.delete_action)) }
                        }
                    }
                    if (account.id != "tunai" &&
                        (account.id in state.accountUsage || balance != 0L)
                    ) {
                        Text(
                            stringResource(R.string.account_delete_blocked),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.transfer_title)) {
                AccountDropdown(
                    label = stringResource(R.string.transfer_from),
                    accounts = transferAccounts,
                    selectedAccountId = from,
                    enabled = !busy,
                    onSelected = { selected ->
                        from = selected
                        if (to == selected) {
                            to = transferAccounts.firstOrNull { it.id != selected }?.id
                        }
                    },
                )
                AccountDropdown(
                    label = stringResource(R.string.transfer_to),
                    accounts = destinationAccounts,
                    selectedAccountId = to,
                    enabled = !busy,
                    onSelected = { to = it },
                )
                if (destinationAccounts.isEmpty()) {
                    Text(
                        stringResource(R.string.transfer_no_other_account),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                OutlinedTextField(
                    value = transferAmount,
                    onValueChange = { transferAmount = it.filter(Char::isDigit); transferAmountError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.amount_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    isError = transferAmountError,
                )
                if (transferAmountError) {
                    Text(stringResource(R.string.invalid_amount), color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = transferNote,
                    onValueChange = { transferNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.note_optional)) },
                    singleLine = true,
                    enabled = !busy,
                )
                Button(
                    onClick = {
                        val amount = transferAmount.toLongOrNull()
                        val destination = to
                        if (amount == null || amount <= 0L) {
                            transferAmountError = true
                        } else if (destination != null) {
                            onTransfer(from, destination, amount, transferNote.trim().ifEmpty { null }) {
                                transferAmount = ""
                                transferNote = ""
                            }
                        }
                    },
                    enabled = !busy && to != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.save_transfer))
                }
            }
        }
        item {
            LedgerSection(
                title = stringResource(R.string.cash_recount_title),
                description = stringResource(R.string.cash_recorded_balance, formatCurrency(cashBalance)),
            ) {
                OutlinedTextField(
                    value = countedAmount,
                    onValueChange = { countedAmount = it.filter(Char::isDigit); recountError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.cash_counted_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    isError = recountError,
                )
                if (recountError) {
                    Text(stringResource(R.string.invalid_amount), color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        val amount = countedAmount.toLongOrNull()
                        if (amount == null || amount < 0L) {
                            recountError = true
                        } else {
                            onRecount(amount)
                            countedAmount = ""
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.save_recount))
                }
            }
        }
    }

    if (addingAccount) {
        AccountEditorDialog(
            account = null,
            managedAccountIds = state.accounts.keys,
            onDismiss = { addingAccount = false },
            onSave = { account ->
                onAccountUpsert(account) {
                    addingAccount = false
                }
            },
        )
    }
    editingAccount?.let { account ->
        AccountEditorDialog(
            account = account,
            managedAccountIds = state.accounts.keys,
            onDismiss = { editingAccount = null },
            onSave = { updated ->
                onAccountUpsert(updated) {
                    editingAccount = null
                }
            },
        )
    }
}

@Composable
private fun AccountEditorDialog(
    account: AccountDefinition?,
    managedAccountIds: Set<String>,
    onDismiss: () -> Unit,
    onSave: (AccountDefinition) -> Unit,
) {
    var name by remember(account?.id) { mutableStateOf(account?.name.orEmpty()) }
    var aliases by remember(account?.id) { mutableStateOf(account?.aliases?.joinToString(", ").orEmpty()) }
    var kind by remember(account?.id) { mutableStateOf(account?.kind ?: AccountKind.OTHER) }
    var invalid by remember(account?.id) { mutableStateOf(false) }
    val aliasPattern = Regex("""[A-Za-z0-9_-]+""")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (account == null) R.string.add_account_title else R.string.edit_account_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; invalid = false },
                    label = { Text(stringResource(R.string.account_name_label)) },
                    singleLine = true,
                )
                Text(stringResource(R.string.account_kind_label))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                ) {
                    AccountKind.entries.forEach { option ->
                        if (kind == option) {
                            Button(
                                onClick = { kind = option },
                                enabled = account?.id != "tunai",
                            ) { Text(accountKindName(option)) }
                        } else {
                            OutlinedButton(
                                onClick = { kind = option },
                                enabled = account?.id != "tunai",
                            ) { Text(accountKindName(option)) }
                        }
                    }
                }
                OutlinedTextField(
                    value = aliases,
                    onValueChange = { aliases = it; invalid = false },
                    label = { Text(stringResource(R.string.account_aliases_label)) },
                    supportingText = { Text(stringResource(R.string.account_aliases_hint)) },
                    singleLine = true,
                )
                if (invalid) {
                    Text(stringResource(R.string.invalid_form), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val id = account?.id ?: accountIdFromName(name)
                    val submittedAliases = aliases.split(',')
                        .map { it.trim().removePrefix("@").lowercase(Locale.ROOT) }
                        .filter(String::isNotEmpty)
                        .distinct()
                        .ifEmpty { listOf(accountAliasFromName(name)) }
                    val duplicateId = account == null && (id == "tunai" || id in managedAccountIds)
                    if (id.isBlank() || name.isBlank() || duplicateId || submittedAliases.isEmpty() ||
                        submittedAliases.any { !aliasPattern.matches(it) }
                    ) {
                        invalid = true
                    } else {
                        onSave(AccountDefinition(id, name.trim(), kind, submittedAliases))
                    }
                },
            ) { Text(stringResource(R.string.save_action)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) } },
    )
}

@Composable
private fun accountName(account: AccountDefinition): String =
    if (account.id == "tunai" && account.name == "tunai") stringResource(R.string.account_cash) else account.name

@Composable
private fun accountName(accounts: List<AccountDefinition>, accountId: String): String {
    val account = accounts.firstOrNull { it.id == accountId } ?: return accountId
    return accountName(account)
}

@Composable
private fun accountKindName(kind: AccountKind): String = stringResource(
    when (kind) {
        AccountKind.CASH -> R.string.account_kind_cash
        AccountKind.BANK -> R.string.account_kind_bank
        AccountKind.EWALLET -> R.string.account_kind_ewallet
        AccountKind.OTHER -> R.string.account_kind_other
    },
)

private fun accountIdFromName(name: String): String =
    name.lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9_-]+"""), "-").trim('-', '_')

private fun accountAliasFromName(name: String): String = accountIdFromName(name).replace('-', '_')

@Composable
internal fun FuelScreen(state: MergedState) {
    val date = today()
    val weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val monthStart = date.withDayOfMonth(1)
    val fuelTransactions = state.transactions.values.filter {
        it.kind == TransactionKind.EXPENSE &&
            (it.category == "bensin" || it.fuel != null)
    }
    val week = fuelTransactions.filter {
        it.occurredAt.take(10) in weekStart.toString()..date.toString()
    }
    val month = fuelTransactions.filter {
        it.occurredAt.take(10) in monthStart.toString()..date.toString()
    }
    val efficiency = latestFuelEfficiency(fuelTransactions, state)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item { Text(stringResource(R.string.fuel_title), style = MaterialTheme.typography.headlineSmall) }
        item {
            SummaryCard(
                title = stringResource(R.string.fuel_weekly),
                amount = week.sumAmounts(),
                litersMilli = week.sumLiters(state),
            )
        }
        item {
            SummaryCard(
                title = stringResource(R.string.fuel_monthly),
                amount = month.sumAmounts(),
                litersMilli = month.sumLiters(state),
            )
        }
        item {
            LedgerSection(title = stringResource(R.string.fuel_efficiency)) {
                Text(
                    efficiency?.let { stringResource(R.string.fuel_efficiency_value, formatMilli(it)) }
                        ?: stringResource(R.string.fuel_efficiency_empty),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        if (fuelTransactions.isEmpty()) {
            item {
                LedgerSection {
                    Text(
                        stringResource(R.string.no_fuel_transactions),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, amount: Long, litersMilli: Long) {
    LedgerSection(title = title) {
        Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs)) {
            Text(formatCurrency(amount), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.liters_summary, formatMilli(litersMilli)))
        }
    }
}

@Composable
internal fun SettingsScreen(
    state: MergedState,
    busy: Boolean,
    onAmountSetting: (String, Long) -> Unit,
    onTextSetting: (String, String) -> Unit,
    onFuelPrice: (String, Long) -> Unit,
    onCategory: (CategoryDefinition) -> Unit,
) {
    var allowance by remember(state.settings["allowance.daily"]) {
        mutableStateOf((state.settingAmount("allowance.daily") ?: 0L).toString())
    }
    var carryCap by remember(state.settings["allowance.carryCap"]) {
        mutableStateOf((state.settingAmount("allowance.carryCap") ?: 0L).toString())
    }
    var fuelPrice by remember { mutableStateOf("") }
    var effectiveFrom by remember { mutableStateOf(today().toString()) }
    var categoryName by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var categoryDaily by remember { mutableStateOf(true) }
    var editingCategoryId by remember { mutableStateOf<String?>(null) }
    var categoryError by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val carryPolicy = (state.settings["allowance.carryPolicy"] as? SettingValue.Text)?.value ?: "enabled"
    val prices = state.fuelPrices().sortedByDescending { it.effectiveFrom }
    val categories = state.categoryDefinitions()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        item { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall) }
        item {
            LedgerSection(title = stringResource(R.string.daily_allowance_title)) {
                OutlinedTextField(
                    value = allowance,
                    onValueChange = { allowance = it.filter(Char::isDigit); error = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.daily_allowance_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    isError = error,
                )
                Button(
                    onClick = {
                        val value = allowance.toLongOrNull()
                        if (value == null || value < 0L) error = true
                        else onAmountSetting("allowance.daily", value)
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.save_action))
                }
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.carry_title)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                ) {
                    carryOption("enabled", R.string.carry_enabled, carryPolicy, !busy) {
                        onTextSetting("allowance.carryPolicy", "enabled")
                    }
                    carryOption("disabled", R.string.carry_disabled, carryPolicy, !busy) {
                        onTextSetting("allowance.carryPolicy", "disabled")
                    }
                    carryOption("capped", R.string.carry_capped, carryPolicy, !busy) {
                        onTextSetting("allowance.carryPolicy", "capped")
                    }
                }
                if (carryPolicy == "capped") {
                    OutlinedTextField(
                        value = carryCap,
                        onValueChange = { carryCap = it.filter(Char::isDigit); error = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.carry_cap_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = RupiahDigitGroupingTransformation,
                        singleLine = true,
                        enabled = !busy,
                    )
                    Button(
                        onClick = {
                            val value = carryCap.toLongOrNull()
                            if (value == null || value < 0L) error = true
                            else onAmountSetting("allowance.carryCap", value)
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.save_action))
                    }
                }
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.category_settings_title)) {
                categories.forEach { category ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                        ) {
                            Text(category.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                category.keywords.joinToString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = {
                                editingCategoryId = category.id
                                categoryName = category.name
                                keywords = category.keywords.joinToString(", ")
                                categoryDaily = category.daily
                                categoryError = false
                            },
                            enabled = !busy,
                        ) {
                            Text(stringResource(R.string.edit_action))
                        }
                    }
                }
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it; categoryError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.category_name_label)) },
                    singleLine = true,
                    enabled = !busy,
                )
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it; categoryError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.category_keywords_label)) },
                    singleLine = true,
                    enabled = !busy,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = categoryDaily,
                        onCheckedChange = { categoryDaily = it; categoryError = false },
                        enabled = !busy,
                    )
                    Text(stringResource(R.string.category_daily))
                }
                Button(
                    onClick = {
                        val name = categoryName.trim()
                        val terms = keywords.split(',').map(String::trim).filter(String::isNotEmpty).distinct()
                        val editingId = editingCategoryId
                        val id = editingId
                            ?: name.lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9]+"""), "-").trim('-')
                        val duplicateId = categories.any { it.id == id && it.id != editingId }
                        if (name.isEmpty() || id.isEmpty() || terms.isEmpty() || duplicateId) {
                            categoryError = true
                        } else {
                            onCategory(CategoryDefinition(id, name, terms, categoryDaily))
                            categoryName = ""
                            keywords = ""
                            categoryDaily = true
                            editingCategoryId = null
                            categoryError = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            if (editingCategoryId == null) R.string.add_category else R.string.save_category,
                        ),
                    )
                }
                if (editingCategoryId != null) {
                    TextButton(
                        onClick = {
                            categoryName = ""
                            keywords = ""
                            categoryDaily = true
                            editingCategoryId = null
                            categoryError = false
                        },
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.cancel_action))
                    }
                }
                if (categoryError) {
                    Text(stringResource(R.string.invalid_form), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.fuel_price_settings_title)) {
                OutlinedTextField(
                    value = fuelPrice,
                    onValueChange = { fuelPrice = it.filter(Char::isDigit); error = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.fuel_price_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                )
                OutlinedTextField(
                    value = effectiveFrom,
                    onValueChange = { effectiveFrom = it; error = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.effective_date_label)) },
                    singleLine = true,
                    enabled = !busy,
                )
                Button(
                    onClick = {
                        val amount = fuelPrice.toLongOrNull()
                        if (amount == null || amount <= 0L || effectiveFrom.toLocalDateOrNull() == null) {
                            error = true
                        } else {
                            onFuelPrice(effectiveFrom, amount)
                            fuelPrice = ""
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.save_fuel_price))
                }
                prices.forEach { price ->
                    Text(
                        stringResource(
                            R.string.fuel_price_history_item,
                            price.effectiveFrom,
                            formatCurrency(price.rupiahPerLiter),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (error) {
            item {
                LedgerSection {
                    Text(stringResource(R.string.invalid_form), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun carryOption(
    value: String,
    labelId: Int,
    selectedValue: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    if (value == selectedValue) {
        Button(onClick = onClick, enabled = enabled) { Text(stringResource(labelId)) }
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled) { Text(stringResource(labelId)) }
    }
}

@Composable
private fun TransactionSummary(
    transaction: Transaction,
    modifier: Modifier = Modifier,
) {
    val category = if (transaction.kind == TransactionKind.INCOME) {
        stringResource(R.string.income_title)
    } else {
        transaction.category
    }
    val formattedAmount = formatCurrency(transaction.amount)
    val amount = if (transaction.kind == TransactionKind.INCOME) {
        stringResource(R.string.income_amount_positive, formattedAmount)
    } else {
        formattedAmount
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(transaction.note.ifBlank { stringResource(R.string.no_note) }, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.transaction_metadata, category, transaction.account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(Tokens.Spacing.sm))
        Text(
            amount,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            color = if (transaction.kind == TransactionKind.INCOME) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun quickEntryError(failure: QuickEntryFailure): String = stringResource(
    when (failure) {
        QuickEntryFailure.EMPTY_INPUT -> R.string.quick_error_empty
        QuickEntryFailure.MISSING_AMOUNT -> R.string.quick_error_missing_amount
        QuickEntryFailure.INVALID_AMOUNT -> R.string.quick_error_invalid_amount
        QuickEntryFailure.AMBIGUOUS_AMOUNT -> R.string.quick_error_ambiguous
        QuickEntryFailure.MULTIPLE_AMOUNTS -> R.string.quick_error_multiple
        QuickEntryFailure.INVALID_SPECIAL_TOKEN -> R.string.quick_error_special_token
        QuickEntryFailure.UNKNOWN_ACCOUNT -> R.string.quick_error_unknown_account
    },
)

private fun List<Transaction>.sumAmounts(): Long =
    fold(0L) { total, transaction -> Math.addExact(total, transaction.amount) }

private fun List<Transaction>.sumLiters(state: MergedState): Long =
    fold(0L) { total, transaction ->
        val date = transaction.occurredAt.take(10)
        val liters = transaction.fuel?.litersMilli
            ?: estimateLitersMilli(transaction.amount, state.fuelPriceFor(date))
            ?: 0L
        Math.addExact(total, liters)
    }

private fun latestFuelEfficiency(transactions: List<Transaction>, state: MergedState): Long? {
    val fuelEvents = transactions.sortedBy { it.occurredAt.toInstantOrThrow() }
    val fullFills = fuelEvents.filter { transaction ->
        val fuel = transaction.fuel
        fuel?.full == true && fuel.odometerKm != null
    }
    if (fullFills.size < 2) return null
    var latest: Long? = null
    fullFills.zipWithNext().forEach { (previous, current) ->
        val previousTime = previous.occurredAt.toInstantOrThrow()
        val currentTime = current.occurredAt.toInstantOrThrow()
        val liters = fuelEvents.filter {
            val occurredAt = it.occurredAt.toInstantOrThrow()
            occurredAt > previousTime && occurredAt <= currentTime
        }.sumLiters(state)
        latest = calculateFuelEfficiencyMilliKmPerLiter(
            previousFullOdometerKm = previous.fuel?.odometerKm ?: return@forEach,
            currentFullOdometerKm = current.fuel?.odometerKm ?: return@forEach,
            litersBetweenFillsMilli = liters,
        ) ?: latest
    }
    return latest
}

@Composable
private fun formatCurrency(amount: Long): String {
    val formatted = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(amount)
    return androidx.compose.ui.res.stringResource(R.string.currency_format, formatted)
}

@Composable
private fun formatMilli(value: Long): String {
    val whole = value / 1_000L
    val fraction = (value % 1_000L).toString().padStart(3, '0')
    return androidx.compose.ui.res.stringResource(R.string.decimal_format, whole, fraction)
}

private fun String.toInstantOrThrow() =
    OffsetDateTime.parse(this).toInstant()

private fun previewState() = MergedState(
    settings = mapOf("allowance.daily" to SettingValue.Amount(2_000_000L)),
)

@Preview(showBackground = true)
@Composable
private fun HomeLightPreview() {
    RuviiaTheme(darkTheme = false) {
        HomeScreen(
            snapshot = LedgerSnapshot(emptyList(), previewState()),
            busy = false,
            undoAvailable = false,
            onSave = { _, _, _ -> },
            onUndo = {},
            onNavigateToHistory = {},
        )
    }
}

@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        HomeScreen(
            snapshot = LedgerSnapshot(emptyList(), previewState()),
            busy = false,
            undoAvailable = false,
            onSave = { _, _, _ -> },
            onUndo = {},
            onNavigateToHistory = {},
        )
    }
}

@Preview(showBackground = true, fontScale = 1.5f)
@Composable
private fun HomeLargeFontPreview() {
    RuviiaTheme {
        HomeScreen(
            snapshot = LedgerSnapshot(emptyList(), previewState()),
            busy = false,
            undoAvailable = false,
            onSave = { _, _, _ -> },
            onUndo = {},
            onNavigateToHistory = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun IncomeLightPreview() {
    RuviiaTheme(darkTheme = false) {
        IncomeScreen(
            state = previewState(),
            busy = false,
            undoAvailable = false,
            onSave = { _, _, _, _ -> },
            onUndo = {},
        )
    }
}

@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun IncomeDarkPreview() {
    RuviiaTheme(darkTheme = true) {
        IncomeScreen(
            state = previewState(),
            busy = false,
            undoAvailable = false,
            onSave = { _, _, _, _ -> },
            onUndo = {},
        )
    }
}

@Preview(showBackground = true, fontScale = 1.5f)
@Composable
private fun IncomeLargeFontPreview() {
    RuviiaTheme {
        IncomeScreen(
            state = previewState(),
            busy = false,
            undoAvailable = false,
            onSave = { _, _, _, _ -> },
            onUndo = {},
        )
    }
}

@Preview(name = "Riwayat terang", showBackground = true)
@Preview(
    name = "Riwayat gelap",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Riwayat font besar", showBackground = true, fontScale = 1.5f)
@Composable
private fun HistoryScreenPreview() {
    RuviiaTheme {
        HistoryScreen(
            state = previewState(),
            busy = false,
            onUpdate = { _, _ -> },
            onDelete = {},
        )
    }
}

@Preview(name = "Dompet terang", showBackground = true)
@Preview(
    name = "Dompet gelap",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Dompet font besar", showBackground = true, fontScale = 1.5f)
@Composable
private fun WalletScreenPreview() {
    RuviiaTheme {
        WalletScreen(
            state = previewState(),
            busy = false,
            onTransfer = { _, _, _, _, onSaved -> onSaved() },
            onRecount = {},
            onAccountUpsert = { _, onSaved -> onSaved() },
            onAccountDelete = { _, onDeleted -> onDeleted() },
            onSetDefaultAccount = {},
        )
    }
}

@Preview(name = "Bensin terang", showBackground = true)
@Preview(
    name = "Bensin gelap",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Bensin font besar", showBackground = true, fontScale = 1.5f)
@Composable
private fun FuelScreenPreview() {
    RuviiaTheme {
        FuelScreen(state = previewState())
    }
}

@Preview(name = "Pengaturan terang", showBackground = true)
@Preview(
    name = "Pengaturan gelap",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Pengaturan font besar", showBackground = true, fontScale = 1.5f)
@Composable
private fun SettingsScreenPreview() {
    RuviiaTheme {
        SettingsScreen(
            state = previewState(),
            busy = false,
            onAmountSetting = { _, _ -> },
            onTextSetting = { _, _ -> },
            onFuelPrice = { _, _ -> },
            onCategory = {},
        )
    }
}
