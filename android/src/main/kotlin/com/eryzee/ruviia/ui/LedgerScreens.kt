package com.eryzee.ruviia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.eryzee.ruviia.BuildConfig
import com.eryzee.ruviia.R
import com.eryzee.ruviia.core.AccountDefinition
import com.eryzee.ruviia.core.AccountKind
import com.eryzee.ruviia.core.AllowanceSettings
import com.eryzee.ruviia.core.BalanceAdjustment
import com.eryzee.ruviia.core.BalanceCheckResult
import com.eryzee.ruviia.core.CarryPolicy
import com.eryzee.ruviia.core.CategoryDefinition
import com.eryzee.ruviia.core.CategoryGuesser
import com.eryzee.ruviia.core.DailyAllowance
import com.eryzee.ruviia.core.MergedState
import com.eryzee.ruviia.core.QuickEntryFailure
import com.eryzee.ruviia.core.QuickEntryParser
import com.eryzee.ruviia.core.QuickEntryResult
import com.eryzee.ruviia.core.SettingValue
import com.eryzee.ruviia.core.SystemCategories
import com.eryzee.ruviia.core.Transaction
import com.eryzee.ruviia.core.TransactionChange
import com.eryzee.ruviia.core.TransactionKind
import com.eryzee.ruviia.core.balanceAdjustmentFor
import com.eryzee.ruviia.core.balanceCheckAccount
import com.eryzee.ruviia.core.calculateAccountBalance
import com.eryzee.ruviia.core.calculateFuelEfficiencyMilliKmPerLiter
import com.eryzee.ruviia.core.calculateTotalBalance
import com.eryzee.ruviia.core.carryPolicy
import com.eryzee.ruviia.core.estimateLitersMilli
import com.eryzee.ruviia.core.validateAccountDebit
import com.eryzee.ruviia.core.validateTransactionUpdate
import com.eryzee.ruviia.data.LedgerSnapshot
import com.eryzee.ruviia.data.OnboardingAccountInput
import com.eryzee.ruviia.theme.RuviiaTheme
import com.eryzee.ruviia.theme.Tokens
import com.eryzee.ruviia.theme.currentColors
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
private fun LedgerSection(
    title: String? = null,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = currentColors()
    Island(edgeToEdge = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Tokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = Tokens.Typography.title.merge(TextStyle(color = c.inkPrimary)),
                )
            }
            if (description != null) {
                Text(
                    text = description,
                    style = Tokens.Typography.body.merge(TextStyle(color = c.inkSecondary)),
                )
            }
            content()
        }
    }
}

@Composable
private fun HorizontalHairline() {
    val c = currentColors()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(Tokens.Interaction.strokeHairline)
            .background(c.lineSubtle),
    )
}

private data class PendingQuickAdjustment(
    val entry: com.eryzee.ruviia.core.ParsedQuickEntry,
    val categoryId: String,
    val adjustment: BalanceAdjustment,
)

@Composable
internal fun OnboardingScreen(
    busy: Boolean,
    onComplete: (Long, List<OnboardingAccountInput>, Long?) -> Unit,
    onSkip: () -> Unit,
) {
    val c = currentColors()
    val resources = LocalContext.current.resources
    var cashBalanceInput by remember { mutableStateOf("") }
    var cashError by remember { mutableStateOf(false) }
    var allowanceInput by remember { mutableStateOf("") }
    var allowanceError by remember { mutableStateOf(false) }
    var extraAccounts by remember { mutableStateOf<List<OnboardingAccountInput>>(emptyList()) }
    var addAccountSheetOpen by remember { mutableStateOf(false) }
    var newAccountName by remember { mutableStateOf("") }
    var newAccountKind by remember { mutableStateOf(AccountKind.BANK) }
    var newAccountBalance by remember { mutableStateOf("") }
    var newAccountError by remember { mutableStateOf<String?>(null) }
    val aliasPattern = remember { Regex("""[A-Za-z0-9_-]+""") }

    fun openAddAccountSheet() {
        newAccountName = ""
        newAccountKind = AccountKind.BANK
        newAccountBalance = ""
        newAccountError = null
        addAccountSheetOpen = true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_screen_list"),
        contentPadding = PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item {
            PageHeader(
                title = stringResource(R.string.onboarding_title),
                lead = stringResource(R.string.onboarding_lead),
            )
        }
        item {
            LedgerSection(title = stringResource(R.string.onboarding_cash_section_title)) {
                TextField(
                    value = cashBalanceInput,
                    onValueChange = {
                        cashBalanceInput = it.filter(Char::isDigit)
                        cashError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.onboarding_cash_balance_label),
                    hint = stringResource(R.string.onboarding_cash_balance_hint),
                    numeric = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    invalid = cashError,
                    error = if (cashError) stringResource(R.string.invalid_amount) else null,
                )
            }
        }
        item {
            LedgerSection(
                title = stringResource(R.string.onboarding_accounts_section_title),
                description = stringResource(R.string.onboarding_accounts_section_description),
            ) {
                if (extraAccounts.isNotEmpty()) {
                    GroupedList {
                        extraAccounts.forEach { item ->
                            GroupedListItem {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Tokens.Spacing.md),
                                    verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.half),
                                        ) {
                                            Text(
                                                text = item.account.name,
                                                style = Tokens.Typography.bodyStrong.merge(TextStyle(color = c.inkPrimary)),
                                            )
                                            Text(
                                                text = accountKindName(item.account.kind),
                                                style = Tokens.Typography.caption.merge(TextStyle(color = c.inkSecondary)),
                                            )
                                        }
                                        Text(
                                            text = formatCurrency(item.openingBalance),
                                            style = Tokens.Typography.numberBodyStrong.merge(TextStyle(color = c.inkPrimary)),
                                        )
                                    }
                                    HorizontalHairline()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        Button(
                                            variant = ButtonVariant.Danger,
                                            size = ButtonSize.Small,
                                            onClick = {
                                                extraAccounts = extraAccounts.filterNot { it.account.id == item.account.id }
                                            },
                                            enabled = !busy,
                                        ) {
                                            Text(stringResource(R.string.delete_action))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Button(
                    variant = ButtonVariant.Secondary,
                    fullWidth = true,
                    onClick = ::openAddAccountSheet,
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.onboarding_add_account))
                }
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.onboarding_allowance_section_title)) {
                TextField(
                    value = allowanceInput,
                    onValueChange = {
                        allowanceInput = it.filter(Char::isDigit)
                        allowanceError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.onboarding_allowance_label),
                    hint = stringResource(R.string.onboarding_allowance_hint),
                    numeric = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    invalid = allowanceError,
                    error = if (allowanceError) stringResource(R.string.invalid_amount) else null,
                )
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
            ) {
                Button(
                    onClick = {
                        val cashBalance = if (cashBalanceInput.isBlank()) {
                            0L
                        } else {
                            cashBalanceInput.toLongOrNull()
                        }
                        val parsedAllowance = if (allowanceInput.isBlank()) {
                            null
                        } else {
                            allowanceInput.toLongOrNull()
                        }
                        cashError = cashBalance == null || cashBalance < 0L
                        allowanceError = allowanceInput.isNotBlank() && (parsedAllowance == null || parsedAllowance < 0L)
                        if (!cashError && !allowanceError && cashBalance != null) {
                            onComplete(
                                cashBalance,
                                extraAccounts,
                                parsedAllowance?.takeIf { it > 0L },
                            )
                        }
                    },
                    variant = ButtonVariant.Primary,
                    fullWidth = true,
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.onboarding_start_action))
                }
                Button(
                    onClick = onSkip,
                    variant = ButtonVariant.Ghost,
                    fullWidth = true,
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.onboarding_skip_action))
                }
            }
        }
    }

    Sheet(
        open = addAccountSheetOpen,
        onOpenChange = { open ->
            addAccountSheetOpen = open
            if (!open) newAccountError = null
        },
        title = stringResource(R.string.onboarding_add_account_title),
        ground = SheetGround.Raised,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Tokens.Spacing.card,
                    end = Tokens.Spacing.card,
                    bottom = Tokens.Spacing.card,
                ),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
        ) {
            TextField(
                value = newAccountName,
                onValueChange = { newAccountName = it; newAccountError = null },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.account_name_label),
                singleLine = true,
                enabled = !busy,
                invalid = newAccountError != null,
                error = newAccountError,
            )
            Select(
                label = stringResource(R.string.account_kind_label),
                selectedValue = newAccountKind,
                options = AccountKind.entries.map { kind ->
                    SelectOption(
                        value = kind,
                        label = accountKindName(kind),
                        testTag = "onboarding-account-kind-${kind.name.lowercase(Locale.ROOT)}",
                    )
                },
                disabled = busy,
                onSelected = { newAccountKind = it },
            )
            TextField(
                value = newAccountBalance,
                onValueChange = { newAccountBalance = it.filter(Char::isDigit); newAccountError = null },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.onboarding_account_balance_label),
                hint = stringResource(R.string.onboarding_account_balance_hint),
                numeric = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahDigitGroupingTransformation,
                singleLine = true,
                enabled = !busy,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    variant = ButtonVariant.Ghost,
                    onClick = { addAccountSheetOpen = false },
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.cancel_action))
                }
                Button(
                    variant = ButtonVariant.Primary,
                    onClick = {
                        val trimmedName = newAccountName.trim()
                        val id = accountIdFromName(trimmedName)
                        val alias = accountAliasFromName(trimmedName)
                        val balance = if (newAccountBalance.isBlank()) {
                            0L
                        } else {
                            newAccountBalance.toLongOrNull()
                        }
                        val existingIds = extraAccounts.map { it.account.id }.toSet()
                        val existingAliases = extraAccounts.flatMap { it.account.aliases }.toSet()
                        when {
                            trimmedName.isBlank() || id.isBlank() || !aliasPattern.matches(alias) -> {
                                newAccountError = resources.getString(R.string.invalid_form)
                            }
                            id == "tunai" || id in existingIds || alias == "tunai" || alias in existingAliases -> {
                                newAccountError = resources.getString(R.string.onboarding_account_duplicate_error)
                            }
                            balance == null || balance < 0L -> {
                                newAccountError = resources.getString(R.string.invalid_amount)
                            }
                            else -> {
                                extraAccounts = extraAccounts + OnboardingAccountInput(
                                    account = AccountDefinition(
                                        id = id,
                                        name = trimmedName,
                                        kind = newAccountKind,
                                        aliases = listOf(alias),
                                    ),
                                    openingBalance = balance,
                                )
                                addAccountSheetOpen = false
                            }
                        }
                    },
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.save_action))
                }
            }
        }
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
    today: LocalDate = today(),
    onSaveWithAdjustment: (com.eryzee.ruviia.core.ParsedQuickEntry, String, () -> Unit) -> Unit = onSave,
) {
    val c = currentColors()
    val resources = LocalContext.current.resources
    val state = snapshot.state
    val focusRequester = remember { FocusRequester() }
    val categories = state.categoriesForUi()
    val accounts = state.accountsForUi()
    val defaultAccountId = state.defaultAccountId(accounts)
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedAccountId by remember(defaultAccountId) { mutableStateOf(defaultAccountId) }
    val inputState = rememberTextFieldState()
    val input = inputState.text.toString()
    var parseError by remember { mutableStateOf<QuickEntryFailure?>(null) }
    var balanceError by remember(state) { mutableStateOf<String?>(null) }
    var pendingAdjustment by remember(state) { mutableStateOf<PendingQuickAdjustment?>(null) }
    val date = today
    val fuelPrice = state.fuelPriceFor(date.toString())
    val parsedInputResult = remember(input, fuelPrice, selectedAccountId, accounts) {
        QuickEntryParser.parse(input, fuelPrice, selectedAccountId, accounts)
    }
    val parsedInput = (parsedInputResult as? QuickEntryResult.Success)?.entry
    val parsedInputAccount = parsedInput?.takeIf { it.accountWasExplicit }?.account
    val parseErrorMessage = parseError?.let { quickEntryError(it) }
    // A3: jatah (dengan rantai carry) hanya dihitung ulang saat data atau tanggal berubah.
    val allowance = remember(state, date) { state.dailyAllowanceFor(date) }
    val carryEnabled = remember(state) { state.carryPolicy() != CarryPolicy.Disabled }
    val recentTransactions = state.transactions.values.sortedByDescending(Transaction::occurredAt).take(5)

    // #12: kotak input fokus saat Beranda dibuka, tetapi keyboard baru muncul setelah kotak input
    // diketuk (showKeyboardOnFocus = false; disetujui pengelola 2026-12-09).
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // Setiap teks berubah: hapus pesan error lama dan tebak ulang kategori dari catatan.
    LaunchedEffect(inputState, fuelPrice, accounts, categories) {
        snapshotFlow { inputState.text.toString() }
            .collect { text ->
                parseError = null
                balanceError = null
                pendingAdjustment = null
                selectedCategoryId = null
                val parsed = QuickEntryParser.parse(text, fuelPrice, selectedAccountId, accounts)
                if (parsed is QuickEntryResult.Success) {
                    CategoryGuesser.guess(parsed.entry.note, categories)
                        ?.id
                        ?.takeIf { id -> categories.any { category -> category.id == id } }
                        ?.let { id -> selectedCategoryId = id }
                }
            }
    }

    fun saveInput() {
        // A5: kotak input tetap aktif selama menyimpan agar fokus dan keyboard tidak hilang,
        // jadi simpan ganda dicegah di sini.
        if (busy) return
        when (val result = QuickEntryParser.parse(input, fuelPrice, selectedAccountId, accounts)) {
            is QuickEntryResult.Failure -> {
                balanceError = null
                pendingAdjustment = null
                parseError = result.reason
            }
            is QuickEntryResult.Success -> {
                parseError = null
                val categoryId = selectedCategoryId
                    ?.takeIf { id -> categories.any { it.id == id } }
                    ?: CategoryGuesser.guess(result.entry.note, categories)
                        ?.id
                        ?.takeIf { id -> categories.any { it.id == id } }
                    ?: return
                val balanceCheck = validateAccountDebit(
                    account = result.entry.account,
                    amount = result.entry.amount,
                    transactions = state.transactions.values,
                    transfers = state.transfers.values,
                )
                val adjustment = state.balanceAdjustmentFor(result.entry.account, balanceCheck)
                if (adjustment != null) {
                    balanceError = resources.getString(
                        R.string.balance_shortfall_error,
                        accountDisplayName(resources, accounts, adjustment.account),
                        formatCurrencyText(resources, adjustment.amount),
                    )
                    pendingAdjustment = PendingQuickAdjustment(result.entry, categoryId, adjustment)
                    return
                }
                balanceError = null
                pendingAdjustment = null
                onSave(result.entry, categoryId) {
                    inputState.clearText()
                    selectedAccountId = defaultAccountId
                    selectedCategoryId = null
                    balanceError = null
                    pendingAdjustment = null
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item {
            PageHeader(title = stringResource(R.string.home_title))
        }
        item {
            StatTile(
                label = stringResource(R.string.allowance_remaining),
                value = formatCurrency(allowance.remaining),
                caption = allowanceCaption(allowance, carryEnabled),
                // A4: sisa jatah negatif memakai tone bahaya; tanda minus tetap menjelaskannya.
                accentValue = allowance.remaining >= 0L,
                dangerValue = allowance.remaining < 0L,
                largeValue = true,
            )
        }
        item {
            LedgerSection(title = stringResource(R.string.quick_entry_section_title)) {
                TextField(
                    state = inputState,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    label = stringResource(R.string.quick_entry_label),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, showKeyboardOnFocus = false),
                    onKeyboardAction = { saveInput() },
                    invalid = parseError != null || balanceError != null,
                    error = parseErrorMessage ?: balanceError,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.quick_entry_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
                pendingAdjustment?.let { pending ->
                    Button(
                        onClick = {
                            onSaveWithAdjustment(pending.entry, pending.categoryId) {
                                inputState.clearText()
                                selectedAccountId = defaultAccountId
                                selectedCategoryId = null
                                balanceError = null
                                pendingAdjustment = null
                            }
                        },
                        variant = ButtonVariant.Secondary,
                        fullWidth = true,
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.balance_adjustment_save_action))
                    }
                }
                Text(
                    text = stringResource(R.string.entry_source_default, accountName(accounts, defaultAccountId)),
                    style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
                )
                parsedInputAccount?.let { accountId ->
                    Text(
                        text = stringResource(R.string.entry_source_overridden, accountName(accounts, accountId)),
                        style = Tokens.Typography.caption.merge(TextStyle(color = c.accentText)),
                    )
                }
                SegmentedControl(
                    label = "",
                    options = accounts.map { account ->
                        SegmentOption(
                            value = account.id,
                            label = accountName(account),
                            enabled = parsedInputAccount == null || account.id == parsedInputAccount,
                        )
                    },
                    value = parsedInputAccount ?: selectedAccountId,
                    onValueChange = {
                        selectedAccountId = it
                        balanceError = null
                        pendingAdjustment = null
                    },
                    fullWidth = true,
                )
                SegmentedControl(
                    label = "",
                    options = categories.map { category -> SegmentOption(category.id, category.name) },
                    value = selectedCategoryId,
                    onValueChange = {
                        selectedCategoryId = it
                        pendingAdjustment = null
                    },
                    fullWidth = true,
                )
                if (parsedInput != null && selectedCategoryId == null) {
                    Text(
                        text = stringResource(R.string.category_select_required),
                        style = Tokens.Typography.caption.merge(TextStyle(color = c.danger)),
                    )
                }
                Button(
                    onClick = { saveInput() },
                    variant = ButtonVariant.Primary,
                    fullWidth = true,
                    enabled = !busy && input.isNotBlank() &&
                        (parsedInput == null || selectedCategoryId != null),
                ) {
                    Text(stringResource(R.string.save_transaction))
                }
                if (undoAvailable) {
                    Button(
                        variant = ButtonVariant.Ghost,
                        fullWidth = true,
                        onClick = onUndo,
                        enabled = !busy,
                    ) {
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
                Text(
                    text = stringResource(R.string.recent_transactions),
                    style = Tokens.Typography.title.merge(TextStyle(color = c.inkPrimary)),
                )
                Button(
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.Small,
                    onClick = onNavigateToHistory,
                ) {
                    Text(stringResource(R.string.see_all))
                }
            }
        }
        if (recentTransactions.isEmpty()) {
            item {
                EmptyState(title = stringResource(R.string.no_transactions))
            }
        } else {
            item {
                GroupedList {
                    recentTransactions.forEach { transaction ->
                        GroupedListItem {
                            TransactionSummary(
                                transaction = transaction,
                                modifier = Modifier.padding(Tokens.Spacing.md),
                                timeLabel = formatTransactionDateTime(transaction.occurredAt),
                                categoryName = categories.firstOrNull { it.id == transaction.category }?.name,
                                accountName = accountName(accounts, transaction.account),
                            )
                        }
                    }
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
    today: LocalDate = today(),
    onUpdateWithAdjustment: (String, List<TransactionChange>) -> Unit = onUpdate,
) {
    val c = currentColors()
    val categories = state.categoryDefinitions()
    val categoryNames = categories.associate { it.id to it.name }
    val managedAccounts = state.managedAccountsForUi()
    val allAccounts = state.accountsForUi()
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var deleting by remember { mutableStateOf<Transaction?>(null) }
    val dayGroups = state.transactions.values
        .groupBy { it.occurredAt.take(10) }
        .toSortedMap(compareByDescending<String> { it })

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item { PageHeader(title = stringResource(R.string.history_title)) }
        if (dayGroups.isEmpty()) {
            item {
                EmptyState(title = stringResource(R.string.no_transactions))
            }
        }
        dayGroups.forEach { (date, transactions) ->
            val sortedTransactions = transactions.sortedByDescending(Transaction::occurredAt)
            item(key = "day_$date") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Tokens.Spacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatHistoryDayHeader(date, today),
                            style = Tokens.Typography.label.merge(TextStyle(color = c.inkSecondary)),
                        )
                        Text(
                            text = stringResource(
                                R.string.daily_total,
                                formatCurrency(transactions.filter { it.kind == TransactionKind.EXPENSE }.sumAmounts()),
                            ),
                            style = Tokens.Typography.numberCaption.merge(TextStyle(color = c.inkTertiary)),
                        )
                    }
                    GroupedList {
                        sortedTransactions.forEach { transaction ->
                            GroupedListItem {
                                TransactionRow(
                                    transaction = transaction,
                                    categoryName = categoryNames[transaction.category],
                                    accountName = accountName(allAccounts, transaction.account),
                                    busy = busy,
                                    onEdit = { editing = transaction },
                                    onDelete = { deleting = transaction },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { transaction ->
        EditTransactionDialog(
            transaction = transaction,
            state = state,
            accounts = managedAccounts,
            categories = categories,
            onDismiss = { editing = null },
            onSave = { changes ->
                onUpdate(transaction.id, changes)
                editing = null
            },
            onSaveWithAdjustment = { changes ->
                onUpdateWithAdjustment(transaction.id, changes)
                editing = null
            },
        )
    }
    deleting?.let { transaction ->
        ConfirmDialog(
            title = stringResource(R.string.delete_transaction_title),
            description = stringResource(R.string.delete_transaction_message, transaction.note),
            confirmLabel = stringResource(R.string.delete_action),
            dismissLabel = stringResource(R.string.cancel_action),
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(transaction.id)
                deleting = null
            },
            tone = ButtonVariant.Danger,
            enabled = !busy,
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
        contentPadding = PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item {
            PageHeader(
                title = stringResource(R.string.income_title),
                lead = stringResource(R.string.income_description),
            )
        }
        item {
            LedgerSection {
                AccountDropdown(
                    label = stringResource(R.string.income_account_label),
                    accounts = accounts,
                    selectedAccountId = selectedAccountId,
                    enabled = !busy,
                    onSelected = { selectedAccountId = it; formError = false },
                )
                TextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter(Char::isDigit); formError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.income_amount_label),
                    numeric = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    invalid = formError,
                    error = if (formError) stringResource(R.string.invalid_amount) else null,
                )
                TextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.note_optional),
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
                    variant = ButtonVariant.Primary,
                    fullWidth = true,
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.income_save))
                }
                if (undoAvailable) {
                    Button(
                        variant = ButtonVariant.Ghost,
                        fullWidth = true,
                        onClick = onUndo,
                        enabled = !busy,
                    ) {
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
    Select(
        label = label,
        selectedValue = selectedAccountId,
        options = accounts.map { account ->
            SelectOption(
                value = account.id,
                label = accountOptionLabel(account),
                testTag = "account-option-${account.id}",
            )
        },
        disabled = enabled.not(),
        onSelected = onSelected,
    )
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
    categoryName: String? = null,
    accountName: String? = null,
    busy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Tokens.Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
    ) {
        TransactionSummary(
            transaction = transaction,
            timeLabel = formatTransactionTime(transaction.occurredAt),
            categoryName = categoryName,
            accountName = accountName,
        )
        HorizontalHairline()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                onClick = onEdit,
                enabled = !busy,
            ) {
                Text(stringResource(R.string.edit_action))
            }
            Button(
                variant = ButtonVariant.Danger,
                size = ButtonSize.Small,
                onClick = onDelete,
                enabled = !busy,
            ) {
                Text(stringResource(R.string.delete_action))
            }
        }
    }
}

@Composable
private fun EditTransactionDialog(
    transaction: Transaction,
    state: MergedState,
    accounts: List<AccountDefinition>,
    categories: List<CategoryDefinition>,
    onDismiss: () -> Unit,
    onSave: (List<TransactionChange>) -> Unit,
    onSaveWithAdjustment: (List<TransactionChange>) -> Unit = onSave,
) {
    val resources = LocalContext.current.resources
    var amount by remember(transaction.id) { mutableStateOf(transaction.amount.toString()) }
    var note by remember(transaction.id) { mutableStateOf(transaction.note) }
    var accountId by remember(transaction.id) { mutableStateOf(transaction.account) }
    var category by remember(transaction.id) { mutableStateOf(transaction.category) }
    var invalid by remember(transaction.id) { mutableStateOf(false) }
    var balanceError by remember(transaction.id, state) { mutableStateOf<String?>(null) }
    var pendingAdjustmentChanges by remember(transaction.id, state) {
        mutableStateOf<List<TransactionChange>?>(null)
    }

    val dailyLabel = stringResource(R.string.category_badge_daily)
    val nonDailyLabel = stringResource(R.string.category_badge_non_daily)
    // #27 / ADR-018: sumber dana dipilih dari akun terdaftar lewat dropdown. Akun lama yang belum
    // didaftarkan hanya muncul bila memang akun transaksi ini, agar nilainya tetap terbaca.
    val accountOptions = buildList {
        accounts.forEach { item ->
            add(
                SelectOption(
                    value = item.id,
                    label = accountOptionLabel(item),
                    testTag = "edit-account-option-${item.id}",
                ),
            )
        }
        if (accounts.none { it.id == transaction.account }) {
            add(
                SelectOption(
                    value = transaction.account,
                    label = transaction.account,
                    testTag = "edit-account-option-${transaction.account}",
                ),
            )
        }
    }
    // #27: kategori dipilih dari dropdown berkelompok (tanpa keyboard), sama seperti sumber dana.
    // Pemilih kategori di sheet dengan pencarian direncanakan untuk v0.2.0.
    val unlistedLabel = stringResource(R.string.category_group_unlisted)
    val currentSystemCategoryLabel = systemCategoryName(transaction.category)
    val categoryGroups = remember(
        categories,
        transaction.category,
        transaction.kind,
        dailyLabel,
        nonDailyLabel,
        unlistedLabel,
        currentSystemCategoryLabel,
    ) {
        fun option(item: CategoryDefinition) = SelectOption(
            value = item.id,
            label = item.name,
            description = item.keywords.take(4).joinToString(", ").ifBlank { null },
            testTag = "edit-category-option-${item.id}",
        )
        buildList {
            categories.filter(CategoryDefinition::daily).takeIf { it.isNotEmpty() }?.let { items ->
                add(SelectGroup(dailyLabel, items.map(::option)))
            }
            categories.filterNot(CategoryDefinition::daily).takeIf { it.isNotEmpty() }?.let { items ->
                add(SelectGroup(nonDailyLabel, items.map(::option)))
            }
            if (transaction.kind == TransactionKind.EXPENSE &&
                transaction.category.isNotBlank() &&
                categories.none { it.id == transaction.category }
            ) {
                add(
                    SelectGroup(
                        unlistedLabel,
                        listOf(
                            SelectOption(
                                value = transaction.category,
                                label = currentSystemCategoryLabel ?: transaction.category,
                                testTag = "edit-category-option-${transaction.category}",
                            ),
                        ),
                    ),
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        children = {
            DialogContent(
                title = stringResource(R.string.edit_transaction_title),
                children = {
                    Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm)) {
                        TextField(
                            label = stringResource(R.string.amount_label),
                            value = amount,
                            onValueChange = {
                                amount = it.filter(Char::isDigit)
                                invalid = false
                                balanceError = null
                                pendingAdjustmentChanges = null
                            },
                            numeric = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = RupiahDigitGroupingTransformation,
                            invalid = invalid || balanceError != null,
                            error = if (invalid) stringResource(R.string.invalid_amount) else balanceError,
                            singleLine = true,
                        )
                        pendingAdjustmentChanges?.let { changes ->
                            Button(
                                onClick = { onSaveWithAdjustment(changes) },
                                variant = ButtonVariant.Secondary,
                                fullWidth = true,
                            ) {
                                Text(stringResource(R.string.balance_adjustment_save_action))
                            }
                        }
                        Select(
                            label = stringResource(R.string.transaction_account_label),
                            selectedValue = accountId,
                            options = accountOptions,
                            onSelected = {
                                accountId = it
                                invalid = false
                                balanceError = null
                                pendingAdjustmentChanges = null
                            },
                        )
                        if (transaction.kind == TransactionKind.EXPENSE) {
                            Select(
                                label = stringResource(R.string.category_label),
                                selectedValue = category,
                                groups = categoryGroups,
                                placeholder = stringResource(R.string.category_select_placeholder),
                                onSelected = { category = it; invalid = false },
                            )
                        }
                        TextField(
                            label = stringResource(R.string.note_label),
                            value = note,
                            onValueChange = { note = it },
                            singleLine = true,
                        )
                    }
                },
                footer = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            variant = ButtonVariant.Ghost,
                            onClick = onDismiss,
                        ) {
                            Text(stringResource(R.string.cancel_action))
                        }
                        Button(
                            variant = ButtonVariant.Primary,
                            onClick = {
                                val parsedAmount = amount.toLongOrNull()
                                if (parsedAmount == null ||
                                    parsedAmount <= 0L ||
                                    accountId.isBlank() ||
                                    (transaction.kind == TransactionKind.EXPENSE && category.isBlank())
                                ) {
                                    invalid = true
                                    pendingAdjustmentChanges = null
                                } else {
                                    val resolvedAccountId = accountId.trim()
                                    val changes = buildList {
                                        add(TransactionChange.Amount(parsedAmount))
                                        add(TransactionChange.Account(resolvedAccountId))
                                        if (transaction.kind == TransactionKind.EXPENSE) {
                                            add(TransactionChange.Category(category.trim()))
                                        }
                                        add(TransactionChange.Note(note.trim()))
                                    }
                                    val balanceCheck = validateTransactionUpdate(
                                        existing = transaction,
                                        newAccount = resolvedAccountId,
                                        newAmount = parsedAmount,
                                        transactions = state.transactions.values,
                                        transfers = state.transfers.values,
                                    )
                                    val affectedAccount = balanceCheckAccount(transaction, resolvedAccountId)
                                    val adjustment = state.balanceAdjustmentFor(affectedAccount, balanceCheck)
                                    if (adjustment != null) {
                                        balanceError = resources.getString(
                                            R.string.balance_shortfall_error,
                                            accountDisplayName(resources, accounts, adjustment.account),
                                            formatCurrencyText(resources, adjustment.amount),
                                        )
                                        pendingAdjustmentChanges = changes
                                    } else {
                                        pendingAdjustmentChanges = null
                                        onSave(changes)
                                    }
                                }
                            },
                        ) {
                            Text(stringResource(R.string.save_action))
                        }
                    }
                },
            )
        },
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
    val c = currentColors()
    val resources = LocalContext.current.resources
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
    var transferBalanceError by remember(state) { mutableStateOf<String?>(null) }
    var recountError by remember { mutableStateOf(false) }
    val cashBalance = calculateAccountBalance("tunai", state.transactions.values, state.transfers.values)
    val totalBalance = calculateTotalBalance(
        accounts.map(AccountDefinition::id),
        state.transactions.values,
        state.transfers.values,
    )
    val destinationAccounts = transferAccounts.filter { it.id != from }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().testTag("wallet_screen_list"),
        contentPadding = PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item {
            PageHeader(
                title = stringResource(R.string.wallet_title),
                actions = {
                    Button(
                        variant = ButtonVariant.Primary,
                        size = ButtonSize.Small,
                        onClick = { addingAccount = true },
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.add_account))
                    }
                },
            )
        }
        item {
            StatTile(
                label = stringResource(R.string.wallet_total_balance),
                value = formatCurrency(totalBalance),
                caption = stringResource(R.string.wallet_accounts_count, accounts.size),
                accentValue = true,
                largeValue = true,
            )
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.accounts_title),
                    modifier = Modifier.padding(horizontal = Tokens.Spacing.xs),
                    style = Tokens.Typography.label.merge(TextStyle(color = c.inkSecondary)),
                )
                GroupedList {
                    accounts.forEach { account ->
                        val balance = calculateAccountBalance(account.id, state.transactions.values, state.transfers.values)
                        val isDefault = account.id == defaultAccountId
                        GroupedListItem {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Tokens.Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.half),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = accountName(account),
                                                style = Tokens.Typography.title.merge(TextStyle(color = c.inkPrimary)),
                                            )
                                            if (isDefault) {
                                                val badgeShape = RoundedCornerShape(Tokens.Radius.pill)
                                                Box(
                                                    modifier = Modifier
                                                        .clip(badgeShape)
                                                        .background(c.accentSoft)
                                                        .padding(
                                                            horizontal = Tokens.Spacing.sm,
                                                            vertical = Tokens.Spacing.half,
                                                        ),
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.default_account_label),
                                                        style = Tokens.Typography.caption.merge(TextStyle(color = c.accentText)),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = accountKindName(account.kind),
                                            style = Tokens.Typography.caption.merge(TextStyle(color = c.inkSecondary)),
                                        )
                                        if (account.aliases.isNotEmpty()) {
                                            Text(
                                                text = stringResource(
                                                    R.string.account_aliases_summary,
                                                    account.aliases.joinToString { "@$it" },
                                                ),
                                                style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatCurrency(balance),
                                        style = Tokens.Typography.numberTitle.merge(TextStyle(color = c.inkPrimary)),
                                    )
                                }
                                HorizontalHairline()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!isDefault) {
                                        Button(
                                            variant = ButtonVariant.Secondary,
                                            size = ButtonSize.Small,
                                            onClick = { onSetDefaultAccount(account.id) },
                                            enabled = !busy,
                                        ) {
                                            Text(stringResource(R.string.set_default_account))
                                        }
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Button(
                                        variant = ButtonVariant.Secondary,
                                        size = ButtonSize.Small,
                                        onClick = { editingAccount = account },
                                        enabled = !busy,
                                    ) {
                                        Text(stringResource(R.string.edit_action))
                                    }
                                    if (account.id != "tunai") {
                                        Button(
                                            variant = ButtonVariant.Danger,
                                            size = ButtonSize.Small,
                                            onClick = {
                                                onAccountDelete(account.id) {
                                                    if (editingAccount?.id == account.id) editingAccount = null
                                                }
                                            },
                                            enabled = !busy && account.id !in state.accountUsage && balance == 0L,
                                        ) {
                                            Text(stringResource(R.string.delete_action))
                                        }
                                    }
                                }
                                if (account.id != "tunai" &&
                                    (account.id in state.accountUsage || balance != 0L)
                                ) {
                                    Text(
                                        text = stringResource(R.string.account_delete_blocked),
                                        style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
                                    )
                                }
                            }
                        }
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
                        transferBalanceError = null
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
                    onSelected = {
                        to = it
                        transferBalanceError = null
                    },
                )
                if (destinationAccounts.isEmpty()) {
                    Text(
                        text = stringResource(R.string.transfer_no_other_account),
                        style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
                    )
                }
                TextField(
                    value = transferAmount,
                    onValueChange = {
                        transferAmount = it.filter(Char::isDigit)
                        transferAmountError = false
                        transferBalanceError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.amount_label),
                    numeric = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    invalid = transferAmountError || transferBalanceError != null,
                    error = if (transferAmountError) stringResource(R.string.invalid_amount) else transferBalanceError,
                )
                TextField(
                    value = transferNote,
                    onValueChange = { transferNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.note_optional),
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
                            val balanceCheck = validateAccountDebit(
                                account = from,
                                amount = amount,
                                transactions = state.transactions.values,
                                transfers = state.transfers.values,
                            )
                            if (balanceCheck is BalanceCheckResult.Insufficient) {
                                transferBalanceError = resources.getString(
                                    R.string.insufficient_balance_error,
                                    accountDisplayName(resources, transferAccounts, from),
                                    formatCurrencyText(resources, balanceCheck.availableBalance),
                                )
                            } else {
                                transferBalanceError = null
                                onTransfer(from, destination, amount, transferNote.trim().ifEmpty { null }) {
                                    transferAmount = ""
                                    transferNote = ""
                                    transferBalanceError = null
                                }
                            }
                        }
                    },
                    variant = ButtonVariant.Secondary,
                    fullWidth = true,
                    enabled = !busy && to != null,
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
                TextField(
                    value = countedAmount,
                    onValueChange = { countedAmount = it.filter(Char::isDigit); recountError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.cash_counted_amount),
                    numeric = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    invalid = recountError,
                    error = if (recountError) stringResource(R.string.invalid_amount) else null,
                )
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
                    variant = ButtonVariant.Secondary,
                    fullWidth = true,
                    enabled = !busy,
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
    val c = currentColors()
    var name by remember(account?.id) { mutableStateOf(account?.name.orEmpty()) }
    var aliases by remember(account?.id) { mutableStateOf(account?.aliases?.joinToString(", ").orEmpty()) }
    var kind by remember(account?.id) { mutableStateOf(account?.kind ?: AccountKind.OTHER) }
    var invalid by remember(account?.id) { mutableStateOf(false) }
    val aliasPattern = Regex("""[A-Za-z0-9_-]+""")

    Dialog(
        onDismissRequest = onDismiss,
        children = {
            DialogContent(
                title = stringResource(
                    if (account == null) R.string.add_account_title else R.string.edit_account_title,
                ),
                children = {
                    Column(verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm)) {
                        TextField(
                            value = name,
                            onValueChange = { name = it; invalid = false },
                            label = stringResource(R.string.account_name_label),
                            singleLine = true,
                        )
                        Text(
                            text = stringResource(R.string.account_kind_label),
                            style = Tokens.Typography.label.merge(TextStyle(color = c.inkSecondary)),
                        )
                        SegmentedControl(
                            label = stringResource(R.string.account_kind_label),
                            options = AccountKind.entries.map { option ->
                                SegmentOption(option, accountKindName(option), enabled = account?.id != "tunai")
                            },
                            value = kind,
                            onValueChange = { kind = it },
                            fullWidth = true,
                        )
                        TextField(
                            value = aliases,
                            onValueChange = { aliases = it; invalid = false },
                            label = stringResource(R.string.account_aliases_label),
                            hint = stringResource(R.string.account_aliases_hint),
                            singleLine = true,
                        )
                        if (invalid) {
                            Text(
                                text = stringResource(R.string.invalid_form),
                                style = Tokens.Typography.caption.merge(TextStyle(color = c.danger)),
                            )
                        }
                    }
                },
                footer = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            variant = ButtonVariant.Ghost,
                            onClick = onDismiss,
                        ) {
                            Text(stringResource(R.string.cancel_action))
                        }
                        Button(
                            variant = ButtonVariant.Primary,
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
                        ) {
                            Text(stringResource(R.string.save_action))
                        }
                    }
                },
            )
        },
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

// #32: pemilih dompet yang dibuka dari aksi "Ganti dompet" di toast simpan. Mengetuk dompet hanya
// memilih; perubahan baru disimpan (tx.updated) lewat tombol konfirmasi agar salah ketuk tidak
// langsung mengubah transaksi. Saldo kurang ditandai saat dipilih dan tombol nonaktif (ADR-021).
@Composable
internal fun ChangeAccountSheet(
    state: MergedState,
    transactionId: String?,
    onDismiss: () -> Unit,
    onChange: (String) -> Unit,
) {
    val transaction = transactionId?.let { state.transactions[it] }
    // Transaksi diurungkan saat sheet terbuka: tidak ada lagi yang bisa diganti.
    LaunchedEffect(transactionId, transaction == null) {
        if (transactionId != null && transaction == null) onDismiss()
    }
    val c = currentColors()
    val resources = LocalContext.current.resources
    val accounts = state.accountsForUi()
    var pendingAccountId by remember(transactionId) { mutableStateOf(transaction?.account) }
    Sheet(
        open = transaction != null,
        onOpenChange = { open -> if (!open) onDismiss() },
        title = stringResource(R.string.change_account_title),
    ) {
        val current = transaction ?: return@Sheet
        val pending = pendingAccountId ?: current.account
        val error = if (pending == current.account) {
            null
        } else {
            val check = validateTransactionUpdate(
                existing = current,
                newAccount = pending,
                newAmount = current.amount,
                transactions = state.transactions.values,
                transfers = state.transfers.values,
            )
            (check as? BalanceCheckResult.Insufficient)?.let {
                resources.getString(
                    R.string.insufficient_balance_error,
                    accountDisplayName(resources, accounts, pending),
                    formatCurrencyText(resources, it.availableBalance),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Tokens.Spacing.md,
                    end = Tokens.Spacing.md,
                    bottom = Tokens.Spacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
        ) {
            GroupedList {
                accounts.forEach { account ->
                    val selected = account.id == pending
                    GroupedListItem {
                        ListRow(
                            title = accountName(account),
                            meta = formatCurrency(
                                calculateAccountBalance(account.id, state.transactions.values, state.transfers.values),
                            ),
                            selected = selected,
                            modifier = Modifier.testTag("change-account-option-${account.id}"),
                            trailing = if (selected) {
                                { CheckIcon(color = c.accentText) }
                            } else {
                                null
                            },
                            onClick = { pendingAccountId = account.id },
                        )
                    }
                }
            }
            error?.let {
                Text(
                    text = it,
                    style = Tokens.Typography.caption.merge(TextStyle(color = c.danger)),
                )
            }
            Button(
                onClick = { onChange(pending) },
                variant = ButtonVariant.Primary,
                fullWidth = true,
                enabled = pending != current.account && error == null,
            ) {
                Text(stringResource(R.string.change_account_confirm, accountName(accounts, pending)))
            }
        }
    }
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
internal fun FuelScreen(state: MergedState, today: LocalDate = today()) {
    val date = today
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
        contentPadding = PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item { PageHeader(title = stringResource(R.string.fuel_title)) }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
            ) {
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.fuel_weekly),
                    value = formatCurrency(week.sumAmounts()),
                    caption = stringResource(R.string.liters_summary, formatMilli(week.sumLiters(state))),
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.fuel_monthly),
                    value = formatCurrency(month.sumAmounts()),
                    caption = stringResource(R.string.liters_summary, formatMilli(month.sumLiters(state))),
                )
            }
        }
        item {
            StatTile(
                label = stringResource(R.string.fuel_efficiency),
                value = efficiency?.let { stringResource(R.string.fuel_efficiency_value, formatMilli(it)) }
                    ?: stringResource(R.string.fuel_efficiency_dash),
                caption = if (efficiency == null) stringResource(R.string.fuel_efficiency_empty) else null,
                accentValue = efficiency != null,
            )
        }
        if (fuelTransactions.isEmpty()) {
            item {
                EmptyState(title = stringResource(R.string.no_fuel_transactions))
            }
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
    appVersionName: String = BuildConfig.VERSION_NAME,
    today: LocalDate = today(),
    onDailyAllowance: (Long) -> Unit = { onAmountSetting(AllowanceSettings.DAILY, it) },
) {
    val c = currentColors()
    var allowance by remember(state.settings["allowance.daily"]) {
        mutableStateOf((state.settingAmount("allowance.daily") ?: 0L).toString())
    }
    var carryCap by remember(state.settings["allowance.carryCap"]) {
        mutableStateOf((state.settingAmount("allowance.carryCap") ?: 0L).toString())
    }
    var fuelPrice by remember { mutableStateOf("") }
    var effectiveFrom by remember(today) { mutableStateOf(today.toString()) }
    var categoryFilter by remember { mutableStateOf("all") }
    var categorySearch by remember { mutableStateOf("") }
    var sheetCategoryOpen by remember { mutableStateOf(false) }
    var categoryName by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var categoryDaily by remember { mutableStateOf(true) }
    var editingCategoryId by remember { mutableStateOf<String?>(null) }
    var categoryError by remember { mutableStateOf(false) }
    var categorySystemError by remember { mutableStateOf(false) }
    var allowanceError by remember { mutableStateOf(false) }
    var carryCapError by remember { mutableStateOf(false) }
    var fuelPriceError by remember { mutableStateOf(false) }
    val carryPolicy = (state.settings["allowance.carryPolicy"] as? SettingValue.Text)?.value ?: "enabled"
    val prices = state.fuelPrices().sortedByDescending { it.effectiveFrom }
    val categories = state.categoryDefinitions()
    val dailyLabel = stringResource(R.string.category_badge_daily)
    val nonDailyLabel = stringResource(R.string.category_badge_non_daily)
    val query = categorySearch.trim().lowercase(Locale.ROOT)
    val filteredCategories = categories.filter { category ->
        val matchesFilter = when (categoryFilter) {
            "daily" -> category.daily
            "other" -> !category.daily
            else -> true
        }
        val matchesQuery = query.isEmpty() ||
            category.name.lowercase(Locale.ROOT).contains(query) ||
            category.keywords.any { it.lowercase(Locale.ROOT).contains(query) }
        matchesFilter && matchesQuery
    }

    fun openNewCategorySheet() {
        editingCategoryId = null
        categoryName = ""
        keywords = ""
        categoryDaily = true
        categoryError = false
        categorySystemError = false
        sheetCategoryOpen = true
    }

    fun openEditCategorySheet(category: CategoryDefinition) {
        editingCategoryId = category.id
        categoryName = category.name
        keywords = category.keywords.joinToString(", ")
        categoryDaily = category.daily
        categoryError = false
        categorySystemError = false
        sheetCategoryOpen = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Tokens.Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
    ) {
        item { PageHeader(title = stringResource(R.string.settings_title)) }
        item {
            LedgerSection(title = stringResource(R.string.daily_allowance_title)) {
                TextField(
                    value = allowance,
                    onValueChange = { allowance = it.filter(Char::isDigit); allowanceError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.daily_allowance_label),
                    numeric = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    invalid = allowanceError,
                    error = if (allowanceError) stringResource(R.string.invalid_form) else null,
                )
                Button(
                    onClick = {
                        val value = allowance.toLongOrNull()
                        if (value == null || value < 0L) allowanceError = true
                        else onDailyAllowance(value)
                    },
                    variant = ButtonVariant.Primary,
                    fullWidth = true,
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.save_action))
                }
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.carry_title)) {
                SegmentedControl(
                    label = stringResource(R.string.carry_title),
                    options = listOf(
                        SegmentOption("enabled", stringResource(R.string.carry_enabled)),
                        SegmentOption("disabled", stringResource(R.string.carry_disabled)),
                        SegmentOption("capped", stringResource(R.string.carry_capped)),
                    ),
                    value = carryPolicy,
                    onValueChange = { onTextSetting("allowance.carryPolicy", it) },
                    fullWidth = true,
                )
                if (carryPolicy == "capped") {
                    TextField(
                        value = carryCap,
                        onValueChange = { carryCap = it.filter(Char::isDigit); carryCapError = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.carry_cap_label),
                        numeric = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = RupiahDigitGroupingTransformation,
                        singleLine = true,
                        enabled = !busy,
                        invalid = carryCapError,
                        error = if (carryCapError) stringResource(R.string.invalid_form) else null,
                    )
                    Button(
                        onClick = {
                            val value = carryCap.toLongOrNull()
                            if (value == null || value < 0L) carryCapError = true
                            else onAmountSetting("allowance.carryCap", value)
                        },
                        variant = ButtonVariant.Secondary,
                        fullWidth = true,
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.save_action))
                    }
                }
            }
        }
        item {
            LedgerSection {
                InboxList(
                    title = stringResource(R.string.category_settings_title),
                    summary = stringResource(R.string.category_summary, filteredCategories.size),
                    filterValue = categoryFilter,
                    filterOptions = listOf(
                        SegmentOption("all", stringResource(R.string.category_filter_all)),
                        SegmentOption("daily", stringResource(R.string.category_filter_daily)),
                        SegmentOption("other", stringResource(R.string.category_filter_other)),
                    ),
                    onFilterChange = { categoryFilter = it },
                    searchValue = categorySearch,
                    onSearchChange = { categorySearch = it },
                    searchPlaceholder = stringResource(R.string.category_search_placeholder),
                    items = filteredCategories.map { category ->
                        InboxListItem(
                            id = category.id,
                            title = category.name,
                            subtitle = category.keywords.joinToString(", "),
                            meta = if (category.daily) dailyLabel else nonDailyLabel,
                        )
                    },
                    selectedId = editingCategoryId,
                    onSelect = { selectedId ->
                        categories.firstOrNull { it.id == selectedId }?.let(::openEditCategorySheet)
                    },
                    headerActions = {
                        Button(
                            variant = ButtonVariant.Secondary,
                            size = ButtonSize.Small,
                            onClick = ::openNewCategorySheet,
                            enabled = !busy,
                        ) {
                            Text(stringResource(R.string.add_category))
                        }
                    },
                    empty = {
                        EmptyState(title = stringResource(R.string.category_empty_filtered))
                    },
                )
            }
        }
        item {
            LedgerSection(title = stringResource(R.string.fuel_price_settings_title)) {
                TextField(
                    value = fuelPrice,
                    onValueChange = { fuelPrice = it.filter(Char::isDigit); fuelPriceError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.fuel_price_label),
                    numeric = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahDigitGroupingTransformation,
                    singleLine = true,
                    enabled = !busy,
                    invalid = fuelPriceError,
                    error = if (fuelPriceError) stringResource(R.string.invalid_form) else null,
                )
                TextField(
                    value = effectiveFrom,
                    onValueChange = { effectiveFrom = it; fuelPriceError = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.effective_date_label),
                    singleLine = true,
                    enabled = !busy,
                    invalid = fuelPriceError,
                )
                Button(
                    onClick = {
                        val amount = fuelPrice.toLongOrNull()
                        if (amount == null || amount <= 0L || effectiveFrom.toLocalDateOrNull() == null) {
                            fuelPriceError = true
                        } else {
                            onFuelPrice(effectiveFrom, amount)
                            fuelPrice = ""
                        }
                    },
                    variant = ButtonVariant.Secondary,
                    fullWidth = true,
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.save_fuel_price))
                }
                if (prices.isNotEmpty()) {
                    GroupedList {
                        prices.forEach { price ->
                            GroupedListItem {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Tokens.Spacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = price.effectiveFrom,
                                        style = Tokens.Typography.numberBody.merge(TextStyle(color = c.inkSecondary)),
                                    )
                                    Text(
                                        text = formatCurrency(price.rupiahPerLiter),
                                        style = Tokens.Typography.numberBodyStrong.merge(TextStyle(color = c.inkPrimary)),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            // #26: versi APK yang terpasang, agar pengguna dan penguji tahu build yang dipakai.
            Text(
                text = stringResource(R.string.version_label, appVersionName),
                modifier = Modifier.fillMaxWidth(),
                style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
                textAlign = TextAlign.Center,
            )
        }
    }

    Sheet(
        open = sheetCategoryOpen,
        onOpenChange = { open ->
            sheetCategoryOpen = open
            if (!open) {
                editingCategoryId = null
                categoryError = false
                categorySystemError = false
            }
        },
        title = stringResource(
            if (editingCategoryId == null) R.string.category_add_title else R.string.category_edit_title,
        ),
        ground = SheetGround.Raised,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Tokens.Spacing.card,
                    end = Tokens.Spacing.card,
                    bottom = Tokens.Spacing.card,
                ),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md),
        ) {
            TextField(
                value = categoryName,
                onValueChange = {
                    categoryName = it
                    categoryError = false
                    categorySystemError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.category_name_label),
                singleLine = true,
                enabled = !busy,
                invalid = categoryError || categorySystemError,
                error = when {
                    categorySystemError -> stringResource(R.string.category_system_id_error)
                    categoryError -> stringResource(R.string.invalid_form)
                    else -> null
                },
            )
            TextField(
                value = keywords,
                onValueChange = {
                    keywords = it
                    categoryError = false
                    categorySystemError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.category_keywords_label),
                singleLine = true,
                enabled = !busy,
                invalid = categoryError,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm),
            ) {
                Checkbox(
                    checked = categoryDaily,
                    onCheckedChange = {
                        categoryDaily = it
                        categoryError = false
                        categorySystemError = false
                    },
                    enabled = !busy,
                )
                Text(
                    text = stringResource(R.string.category_daily),
                    style = Tokens.Typography.body.merge(TextStyle(color = c.inkPrimary)),
                )
            }
            if (categoryError) {
                Text(
                    text = stringResource(R.string.invalid_form),
                    style = Tokens.Typography.caption.merge(TextStyle(color = c.danger)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Tokens.Spacing.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    variant = ButtonVariant.Ghost,
                    onClick = {
                        sheetCategoryOpen = false
                        editingCategoryId = null
                        categoryError = false
                        categorySystemError = false
                    },
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.cancel_action))
                }
                Button(
                    onClick = {
                        val name = categoryName.trim()
                        val terms = keywords.split(',').map(String::trim).filter(String::isNotEmpty).distinct()
                        val editingId = editingCategoryId
                        val id = editingId
                            ?: name.lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9]+"""), "-").trim('-')
                        val duplicateId = categories.any { it.id == id && it.id != editingId }
                        if (SystemCategories.isSystem(id)) {
                            categorySystemError = true
                            categoryError = false
                        } else if (name.isEmpty() || id.isEmpty() || terms.isEmpty() || duplicateId) {
                            categoryError = true
                            categorySystemError = false
                        } else {
                            onCategory(CategoryDefinition(id, name, terms, categoryDaily))
                            sheetCategoryOpen = false
                            editingCategoryId = null
                            categoryName = ""
                            keywords = ""
                            categoryDaily = true
                            categoryError = false
                            categorySystemError = false
                        }
                    },
                    variant = ButtonVariant.Primary,
                    enabled = !busy,
                ) {
                    Text(
                        stringResource(
                            if (editingCategoryId == null) R.string.add_category else R.string.save_category,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun systemCategoryName(categoryId: String): String? = when (categoryId) {
    SystemCategories.OPENING_BALANCE -> stringResource(R.string.system_category_opening_balance)
    SystemCategories.BALANCE_ADJUSTMENT -> stringResource(R.string.system_category_balance_adjustment)
    SystemCategories.UNRECORDED_CASH -> stringResource(R.string.system_category_unrecorded_cash)
    else -> null
}

@Composable
private fun TransactionSummary(
    transaction: Transaction,
    modifier: Modifier = Modifier,
    timeLabel: String? = null,
    categoryName: String? = null,
    accountName: String? = null,
) {
    val c = currentColors()
    val systemLabel = systemCategoryName(transaction.category)
    val category = when {
        systemLabel != null -> systemLabel
        transaction.kind == TransactionKind.INCOME -> stringResource(R.string.income_title)
        else -> categoryName ?: transaction.category
    }
    val account = accountName ?: transaction.account
    val formattedAmount = formatCurrency(transaction.amount)
    val amount = if (transaction.kind == TransactionKind.INCOME) {
        stringResource(R.string.income_amount_positive, formattedAmount)
    } else {
        formattedAmount
    }
    val metadataText = if (timeLabel != null) {
        stringResource(R.string.transaction_metadata_with_time, category, account, timeLabel)
    } else {
        stringResource(R.string.transaction_metadata, category, account)
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.half),
        ) {
            Text(
                text = transaction.note.ifBlank { stringResource(R.string.no_note) },
                style = Tokens.Typography.bodyStrong.merge(TextStyle(color = c.inkPrimary)),
            )
            Text(
                text = metadataText,
                style = Tokens.Typography.caption.merge(TextStyle(color = c.inkTertiary)),
            )
        }
        Spacer(modifier = Modifier.width(Tokens.Spacing.sm))
        Text(
            text = amount,
            maxLines = 2,
            style = Tokens.Typography.numberBodyStrong.merge(
                TextStyle(
                    color = if (transaction.kind == TransactionKind.INCOME) c.accentText else c.inkPrimary,
                ),
            ),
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

/** #28: rincian asal angka sisa jatah, plus penjelasan carry bila tidak nol (PRD F2). */
@Composable
private fun allowanceCaption(allowance: DailyAllowance, carryEnabled: Boolean): String {
    val summary = if (carryEnabled) {
        stringResource(
            R.string.allowance_summary,
            formatCurrency(allowance.baseAllowance),
            formatSignedCurrency(allowance.carry),
            formatCurrency(allowance.spent),
        )
    } else {
        stringResource(
            R.string.allowance_summary_carry_off,
            formatCurrency(allowance.baseAllowance),
            formatCurrency(allowance.spent),
        )
    }
    val explanation = when {
        !carryEnabled || allowance.carry == 0L -> null
        allowance.carry < 0L -> stringResource(R.string.allowance_carry_negative, formatCurrency(-allowance.carry))
        else -> stringResource(R.string.allowance_carry_positive, formatCurrency(allowance.carry))
    }
    return if (explanation == null) summary else "$summary\n$explanation"
}

@Composable
private fun formatSignedCurrency(amount: Long): String = when {
    amount > 0L -> stringResource(R.string.amount_signed_positive, formatCurrency(amount))
    amount < 0L -> stringResource(R.string.amount_signed_negative, formatCurrency(-amount))
    else -> formatCurrency(0L)
}

@Composable
private fun formatCurrency(amount: Long): String =
    formatCurrencyText(LocalContext.current.resources, amount)

private fun formatCurrencyText(resources: android.content.res.Resources, amount: Long): String {
    val formatted = NumberFormat.getIntegerInstance(indonesianLocale).format(amount)
    return resources.getString(R.string.currency_format, formatted)
}

internal fun accountDisplayName(
    resources: android.content.res.Resources,
    accounts: List<AccountDefinition>,
    accountId: String,
): String {
    val account = accounts.firstOrNull { it.id == accountId } ?: return if (accountId == "tunai") {
        resources.getString(R.string.account_cash)
    } else {
        accountId
    }
    return if (account.id == "tunai" && account.name == "tunai") {
        resources.getString(R.string.account_cash)
    } else {
        account.name
    }
}

@Composable
private fun formatMilli(value: Long): String {
    val whole = value / 1_000L
    val fraction = (value % 1_000L).toString().padStart(3, '0')
    return stringResource(R.string.decimal_format, whole, fraction)
}

@Composable
private fun formatHistoryDayHeader(
    isoDate: String,
    todayDate: LocalDate = today(),
): String {
    val parsed = isoDate.toLocalDateOrNull() ?: return isoDate
    val formatted = parsed.format(historyDateFormatter)
    return when (parsed) {
        todayDate -> stringResource(R.string.date_today, formatted)
        todayDate.minusDays(1) -> stringResource(R.string.date_yesterday, formatted)
        else -> formatted
    }
}

private fun formatTransactionTime(occurredAt: String): String? =
    try {
        OffsetDateTime.parse(occurredAt).format(transactionTimeFormatter)
    } catch (_: DateTimeParseException) {
        null
    }

private fun formatTransactionDateTime(occurredAt: String): String? =
    try {
        OffsetDateTime.parse(occurredAt).format(transactionDateTimeFormatter)
    } catch (_: DateTimeParseException) {
        null
    }

private val indonesianLocale: Locale = Locale.forLanguageTag("id-ID")
private val historyDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", indonesianLocale)
private val transactionTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", indonesianLocale)
private val transactionDateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM, HH:mm", indonesianLocale)

private fun String.toInstantOrThrow() =
    OffsetDateTime.parse(this).toInstant()

private fun previewState() = MergedState(
    settings = mapOf("allowance.daily" to SettingValue.Amount(2_000_000L)),
)

private fun historyPreviewState(): MergedState {
    val current = today()
    val yesterday = current.minusDays(1)
    return MergedState(
        transactions = linkedMapOf(
            "tx-1" to Transaction(
                id = "tx-1",
                amount = 15_000L,
                kind = TransactionKind.EXPENSE,
                account = "tunai",
                category = "makan",
                note = "Bakso",
                tags = emptyList(),
                occurredAt = "${current}T12:15:00+07:00",
                source = com.eryzee.ruviia.core.TransactionSource.QUICK,
            ),
            "tx-2" to Transaction(
                id = "tx-2",
                amount = 22_000L,
                kind = TransactionKind.EXPENSE,
                account = "gopay",
                category = "kopi",
                note = "Es kopi susu",
                tags = emptyList(),
                occurredAt = "${yesterday}T09:30:00+07:00",
                source = com.eryzee.ruviia.core.TransactionSource.QUICK,
            ),
        ),
        settings = mapOf("allowance.daily" to SettingValue.Amount(2_000_000L)),
    )
}

@Preview(name = "Onboarding terang", showBackground = true)
@Preview(
    name = "Onboarding gelap",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Onboarding font besar", showBackground = true, fontScale = 1.5f)
@Composable
private fun OnboardingScreenPreview() {
    RuviiaTheme {
        OnboardingScreen(
            busy = false,
            onComplete = { _, _, _ -> },
            onSkip = {},
        )
    }
}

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
            state = historyPreviewState(),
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
