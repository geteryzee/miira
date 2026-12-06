package com.eryzee.ruviia.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.eryzee.ruviia.R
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
    var selectedCategoryId by remember { mutableStateOf(CategoryGuesser.defaultCategories.first().id) }
    var categoryWasSelected by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var parseError by remember { mutableStateOf<QuickEntryFailure?>(null) }
    val date = today()
    val fuelPrice = state.fuelPriceFor(date.toString())
    val allowance = state.dailyAllowanceFor(date)
    val recentTransactions = state.transactions.values.sortedByDescending(Transaction::occurredAt).take(5)

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    fun saveInput() {
        when (val result = QuickEntryParser.parse(input, fuelPrice)) {
            is QuickEntryResult.Failure -> parseError = result.reason
            is QuickEntryResult.Success -> {
                parseError = null
                val categoryId = if (categoryWasSelected) {
                    selectedCategoryId
                } else {
                    CategoryGuesser.guess(result.entry.note, categories)
                        ?.id
                        ?.takeIf { id -> categories.any { it.id == id } }
                        ?: selectedCategoryId
                }
                onSave(result.entry, categoryId) { input = "" }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm)) {
                Text(stringResource(R.string.home_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.allowance_remaining), style = MaterialTheme.typography.bodyMedium)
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
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    parseError = null
                    categoryWasSelected = false
                    val parsed = QuickEntryParser.parse(it, fuelPrice)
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
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
            ) {
                categories.forEach { category ->
                    if (category.id == selectedCategoryId) {
                        Button(onClick = {
                            selectedCategoryId = category.id
                            categoryWasSelected = true
                        }) { Text(category.name) }
                    } else {
                        OutlinedButton(onClick = {
                            selectedCategoryId = category.id
                            categoryWasSelected = true
                        }) { Text(category.name) }
                    }
                }
            }
        }
        item {
            Button(
                onClick = { saveInput() },
                enabled = !busy && input.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save_transaction)) }
            if (undoAvailable) {
                TextButton(onClick = onUndo, enabled = !busy) {
                    Text(stringResource(R.string.undo_last_transaction))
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
            item { Text(stringResource(R.string.no_transactions), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(recentTransactions, key = Transaction::id) { transaction ->
                TransactionSummary(transaction)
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
        if (dayGroups.isEmpty()) item { Text(stringResource(R.string.no_transactions)) }
        dayGroups.forEach { (date, transactions) ->
            item(key = date) {
                Text(date, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(
                        R.string.daily_total,
                        formatCurrency(transactions.filter { it.kind == TransactionKind.EXPENSE }.sumAmounts()),
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
private fun TransactionRow(
    transaction: Transaction,
    busy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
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
    onTransfer: (String, String, Long, String?) -> Unit,
    onRecount: (Long) -> Unit,
) {
    val accounts = buildSet {
        add("tunai")
        add("bca")
        state.transactions.values.forEach { add(it.account) }
        state.transfers.values.forEach {
            add(it.from)
            add(it.to)
        }
    }.sorted()
    var from by remember { mutableStateOf("bca") }
    var to by remember { mutableStateOf("tunai") }
    var transferAmount by remember { mutableStateOf("") }
    var transferNote by remember { mutableStateOf("") }
    var countedAmount by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf(false) }
    val cashBalance = calculateAccountBalance("tunai", state.transactions.values, state.transfers.values)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        item { Text(stringResource(R.string.wallet_title), style = MaterialTheme.typography.headlineSmall) }
        items(accounts, key = { it }) { account ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Tokens.Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(account)
                    Text(formatCurrency(calculateAccountBalance(account, state.transactions.values, state.transfers.values)))
                }
            }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = Tokens.Spacing.sm))
            Text(stringResource(R.string.transfer_title), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = from,
                onValueChange = { from = it },
                label = { Text(stringResource(R.string.transfer_from)) },
                singleLine = true,
                enabled = !busy,
            )
            OutlinedTextField(
                value = to,
                onValueChange = { to = it },
                label = { Text(stringResource(R.string.transfer_to)) },
                singleLine = true,
                enabled = !busy,
            )
            OutlinedTextField(
                value = transferAmount,
                onValueChange = { transferAmount = it.filter(Char::isDigit); formError = false },
                label = { Text(stringResource(R.string.amount_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahDigitGroupingTransformation,
                singleLine = true,
                enabled = !busy,
                isError = formError,
            )
            OutlinedTextField(
                value = transferNote,
                onValueChange = { transferNote = it },
                label = { Text(stringResource(R.string.note_optional)) },
                singleLine = true,
                enabled = !busy,
            )
            Button(
                onClick = {
                    val amount = transferAmount.toLongOrNull()
                    if (amount == null || amount <= 0L || from.isBlank() || to.isBlank() || from == to) {
                        formError = true
                    } else {
                        onTransfer(from.trim(), to.trim(), amount, transferNote.trim().ifEmpty { null })
                        transferAmount = ""
                    }
                },
                enabled = !busy,
            ) { Text(stringResource(R.string.save_transfer)) }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = Tokens.Spacing.sm))
            Text(stringResource(R.string.cash_recount_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.cash_recorded_balance, formatCurrency(cashBalance)))
            OutlinedTextField(
                value = countedAmount,
                onValueChange = { countedAmount = it.filter(Char::isDigit); formError = false },
                label = { Text(stringResource(R.string.cash_counted_amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahDigitGroupingTransformation,
                singleLine = true,
                enabled = !busy,
                isError = formError,
            )
            if (formError) Text(stringResource(R.string.invalid_amount), color = MaterialTheme.colorScheme.error)
            Button(
                onClick = {
                    val amount = countedAmount.toLongOrNull()
                    if (amount == null || amount < 0L) {
                        formError = true
                    } else {
                        onRecount(amount)
                        countedAmount = ""
                    }
                },
                enabled = !busy,
            ) { Text(stringResource(R.string.save_recount)) }
        }
    }
}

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
            Text(stringResource(R.string.fuel_efficiency), style = MaterialTheme.typography.titleMedium)
            Text(
                efficiency?.let { stringResource(R.string.fuel_efficiency_value, formatMilli(it)) }
                    ?: stringResource(R.string.fuel_efficiency_empty),
            )
        }
        if (fuelTransactions.isEmpty()) item { Text(stringResource(R.string.no_fuel_transactions)) }
    }
}

@Composable
private fun SummaryCard(title: String, amount: Long, litersMilli: Long) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Tokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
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
            Text(stringResource(R.string.daily_allowance_title), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = allowance,
                onValueChange = { allowance = it.filter(Char::isDigit); error = false },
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
            ) { Text(stringResource(R.string.save_action)) }
        }
        item {
            Text(stringResource(R.string.carry_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm)) {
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
                ) { Text(stringResource(R.string.save_action)) }
            }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = Tokens.Spacing.sm))
            Text(stringResource(R.string.category_settings_title), style = MaterialTheme.typography.titleMedium)
            categories.forEach { category ->
                Text("${category.name}: ${category.keywords.joinToString()}")
            }
            OutlinedTextField(
                value = categoryName,
                onValueChange = { categoryName = it; error = false },
                label = { Text(stringResource(R.string.category_name_label)) },
                singleLine = true,
                enabled = !busy,
            )
            OutlinedTextField(
                value = keywords,
                onValueChange = { keywords = it },
                label = { Text(stringResource(R.string.category_keywords_label)) },
                singleLine = true,
                enabled = !busy,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = categoryDaily, onCheckedChange = { categoryDaily = it }, enabled = !busy)
                Text(stringResource(R.string.category_daily))
            }
            Button(
                onClick = {
                    val name = categoryName.trim()
                    val terms = keywords.split(',').map(String::trim).filter(String::isNotEmpty).distinct()
                    val id = name.lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9]+"""), "-").trim('-')
                    if (id.isEmpty() || terms.isEmpty()) {
                        error = true
                    } else {
                        onCategory(CategoryDefinition(id, name, terms, categoryDaily))
                        categoryName = ""
                        keywords = ""
                    }
                },
                enabled = !busy,
            ) { Text(stringResource(R.string.add_category)) }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = Tokens.Spacing.sm))
            Text(stringResource(R.string.fuel_price_settings_title), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = fuelPrice,
                onValueChange = { fuelPrice = it.filter(Char::isDigit); error = false },
                label = { Text(stringResource(R.string.fuel_price_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahDigitGroupingTransformation,
                singleLine = true,
                enabled = !busy,
            )
            OutlinedTextField(
                value = effectiveFrom,
                onValueChange = { effectiveFrom = it; error = false },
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
            ) { Text(stringResource(R.string.save_fuel_price)) }
            prices.forEach { price ->
                Text(
                    stringResource(
                        R.string.fuel_price_history_item,
                        price.effectiveFrom,
                        formatCurrency(price.rupiahPerLiter),
                    ),
                )
            }
        }
        if (error) item { Text(stringResource(R.string.invalid_form), color = MaterialTheme.colorScheme.error) }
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
private fun TransactionSummary(transaction: Transaction) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(transaction.note.ifBlank { stringResource(R.string.no_note) }, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.transaction_metadata, transaction.category, transaction.account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(Tokens.Spacing.sm))
        Text(formatCurrency(transaction.amount), style = MaterialTheme.typography.titleMedium)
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

@Preview(showBackground = true)
@Composable
private fun HomeLightPreview() {
    RuviiaTheme(darkTheme = false) {
        HomeScreen(
            snapshot = LedgerSnapshot(emptyList(), MergedState()),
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
            snapshot = LedgerSnapshot(emptyList(), MergedState()),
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
            snapshot = LedgerSnapshot(emptyList(), MergedState()),
            busy = false,
            undoAvailable = false,
            onSave = { _, _, _ -> },
            onUndo = {},
            onNavigateToHistory = {},
        )
    }
}
