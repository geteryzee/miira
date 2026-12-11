package com.eryzee.ruviia.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.eryzee.ruviia.R
import com.eryzee.ruviia.core.TransactionChange
import com.eryzee.ruviia.data.AdjustedTransactionResult
import com.eryzee.ruviia.data.LedgerSnapshot
import com.eryzee.ruviia.data.OfflineLedgerRepository
import com.eryzee.ruviia.theme.Tokens
import com.eryzee.ruviia.theme.currentColors
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

internal typealias LedgerAction = (OfflineLedgerRepository) -> Any?
internal typealias LedgerCompletion = (LedgerSnapshot?, String?, Any?) -> Unit
internal typealias LedgerRefresh = (LedgerCompletion) -> Unit
internal typealias LedgerSubmit = (LedgerAction, (Any?) -> Unit) -> Unit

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
    resumeSignal: Int = 0,
) {
    val c = currentColors()
    val resources = LocalContext.current.resources
    val focusManager = LocalFocusManager.current

    var snapshot by remember { mutableStateOf<LedgerSnapshot?>(null) }
    var page by remember { mutableStateOf(LedgerPage.HOME) }
    var moreOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var undoTransactionIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var changeAccountTransactionId by remember { mutableStateOf<String?>(null) }
    var toastSeq by remember { mutableLongStateOf(0L) }
    var toast by remember { mutableStateOf<ToastMessage?>(null) }

    // #28: tanggal aktif ikut berganti saat aplikasi kembali ke depan dan tepat pukul 00:00,
    // sehingga jatah harian tidak tertahan di tanggal kemarin.
    var currentDate by remember { mutableStateOf(today()) }
    LaunchedEffect(resumeSignal) { currentDate = today() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(millisUntilNextDay(ZonedDateTime.now()))
            currentDate = today()
        }
    }

    fun showToast(
        title: String,
        tone: ToastTone,
        description: String? = null,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) {
        toastSeq += 1L
        toast = ToastMessage(
            id = toastSeq,
            title = title,
            description = description,
            tone = tone,
            actionLabel = actionLabel,
            onAction = onAction,
        )
    }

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
                if (failure != null) {
                    showToast(
                        title = resources.getString(R.string.operation_error, failure),
                        tone = ToastTone.Danger,
                    )
                } else {
                    onSuccess(result)
                }
            }
        }
    }

    fun undoTransactions(transactionIds: List<String>) {
        if (transactionIds.isEmpty()) return
        submit({ repository -> repository.undoTransactions(transactionIds); null }) {
            if (undoTransactionIds == transactionIds) {
                undoTransactionIds = emptyList()
            }
            showToast(resources.getString(R.string.toast_undone), ToastTone.Neutral)
        }
    }

    val navItems = listOf(
        BottomNavItem("home", stringResource(R.string.nav_home), { LedgerPageIcon(LedgerPage.HOME) }),
        BottomNavItem("income", stringResource(R.string.nav_income), { LedgerPageIcon(LedgerPage.INCOME) }),
        BottomNavItem("history", stringResource(R.string.nav_history), { LedgerPageIcon(LedgerPage.HISTORY) }),
        BottomNavItem("wallet", stringResource(R.string.nav_wallet), { LedgerPageIcon(LedgerPage.WALLET) }),
    )
    val activeNavId = when (page) {
        LedgerPage.HOME -> "home"
        LedgerPage.INCOME -> "income"
        LedgerPage.HISTORY -> "history"
        LedgerPage.WALLET -> "wallet"
        LedgerPage.FUEL, LedgerPage.SETTINGS -> "more"
    }

    val current = snapshot
    val showOnboarding = current != null && current.events.isEmpty() && !current.onboardingDismissed
    // #25: keyboard menutupi BottomNav; area konten hanya perlu diperkecil sebesar bagian IME yang
    // melebihi tinggi BottomNav, supaya field paling bawah tetap bisa digulir ke atas keyboard.
    var bottomNavHeightPx by remember { mutableIntStateOf(0) }
    val activeBottomNavHeightPx = if (showOnboarding) 0 else bottomNavHeightPx
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets(bottom = activeBottomNavHeightPx)))
                .background(c.background)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                },
        ) {
            CompositionLocalProvider(LocalContentColor provides c.inkPrimary) {
                when {
                current == null && busy -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spinner(
                        size = ButtonSize.Large,
                        label = stringResource(R.string.spinner_loading),
                    )
                }
                current == null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Tokens.Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.md, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.load_error),
                        style = Tokens.Typography.bodyStrong.merge(TextStyle(color = c.danger)),
                    )
                    error?.let {
                        Text(
                            text = it,
                            style = Tokens.Typography.body.merge(TextStyle(color = c.danger)),
                        )
                    }
                    Button(
                        onClick = { refreshData() },
                        variant = ButtonVariant.Primary,
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.retry_action))
                    }
                }
                showOnboarding -> OnboardingScreen(
                    busy = busy,
                    onComplete = { cashBalance, accounts, dailyAllowance ->
                        submit(
                            { repository ->
                                repository.completeOnboarding(
                                    cashBalance = cashBalance,
                                    accounts = accounts,
                                    dailyAllowance = dailyAllowance,
                                    today = currentDate.toString(),
                                )
                                null
                            },
                        ) {
                            page = LedgerPage.HOME
                        }
                    },
                    onSkip = {
                        submit({ repository -> repository.dismissOnboarding(); null }) {
                            page = LedgerPage.HOME
                        }
                    },
                )
                else -> when (page) {
                    LedgerPage.HOME -> HomeScreen(
                        today = currentDate,
                        snapshot = current,
                        busy = busy,
                        undoAvailable = undoTransactionIds.isNotEmpty(),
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
                            ) { result ->
                                val id = result as? String
                                undoTransactionIds = listOfNotNull(id)
                                onSaved()
                                // #32: toast menyebut dompet yang dipakai; Urungkan tetap ada di Beranda.
                                showToast(
                                    title = resources.getString(R.string.toast_saved),
                                    description = resources.getString(
                                        R.string.toast_saved_from,
                                        accountDisplayName(resources, current.state.accountsForUi(), entry.account),
                                    ),
                                    tone = ToastTone.Success,
                                    actionLabel = id?.let { resources.getString(R.string.toast_change_account) },
                                    onAction = id?.let { savedId -> { changeAccountTransactionId = savedId } },
                                )
                            }
                        },
                        onSaveWithAdjustment = { entry, categoryId, onSaved ->
                            submit(
                                { repository ->
                                    repository.addQuickEntryWithAdjustment(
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
                            ) { result ->
                                val saved = result as? AdjustedTransactionResult
                                undoTransactionIds = listOfNotNull(
                                    saved?.transactionId,
                                    saved?.adjustmentTransactionId,
                                )
                                onSaved()
                                showToast(
                                    title = resources.getString(R.string.toast_saved),
                                    description = resources.getString(
                                        R.string.toast_saved_from,
                                        accountDisplayName(resources, current.state.accountsForUi(), entry.account),
                                    ),
                                    tone = ToastTone.Success,
                                    actionLabel = saved?.transactionId?.let {
                                        resources.getString(R.string.toast_change_account)
                                    },
                                    onAction = saved?.transactionId?.let { savedId ->
                                        { changeAccountTransactionId = savedId }
                                    },
                                )
                            }
                        },
                        onUndo = { undoTransactions(undoTransactionIds) },
                        onNavigateToHistory = { page = LedgerPage.HISTORY },
                    )
                    LedgerPage.INCOME -> IncomeScreen(
                        state = current.state,
                        busy = busy,
                        undoAvailable = undoTransactionIds.isNotEmpty(),
                        onSave = { account, amount, note, onSaved ->
                            submit({ repository -> repository.addIncome(amount, account, note) }) { result ->
                                val id = result as? String
                                undoTransactionIds = listOfNotNull(id)
                                onSaved()
                                showToast(
                                    title = resources.getString(R.string.toast_saved),
                                    tone = ToastTone.Success,
                                    actionLabel = id?.let { resources.getString(R.string.toast_undo) },
                                    onAction = id?.let { savedId -> { undoTransactions(listOf(savedId)) } },
                                )
                            }
                        },
                        onUndo = { undoTransactions(undoTransactionIds) },
                    )
                    LedgerPage.HISTORY -> HistoryScreen(
                        today = currentDate,
                        state = current.state,
                        busy = busy,
                        onUpdate = { id, changes ->
                            submit({ repository -> repository.updateTransaction(id, changes); null }) {
                                showToast(resources.getString(R.string.toast_updated), ToastTone.Success)
                            }
                        },
                        onUpdateWithAdjustment = { id, changes ->
                            submit({ repository -> repository.updateTransactionWithAdjustment(id, changes); null }) {
                                showToast(resources.getString(R.string.toast_updated), ToastTone.Success)
                            }
                        },
                        onDelete = { id ->
                            submit({ repository -> repository.deleteTransaction(id); null }) {
                                showToast(resources.getString(R.string.toast_deleted), ToastTone.Neutral)
                            }
                        },
                    )
                    LedgerPage.WALLET -> WalletScreen(
                        state = current.state,
                        busy = busy,
                        onTransfer = { from, to, amount, note, onSaved ->
                            submit({ repository -> repository.createTransfer(from, to, amount, note); null }) {
                                onSaved()
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                        onRecount = { amount ->
                            submit({ repository -> repository.recountCash("tunai", amount); null }) {
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                        onAccountUpsert = { account, onSaved ->
                            submit({ repository -> repository.upsertAccount(account); null }) {
                                onSaved()
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                        onAccountDelete = { accountId, onDeleted ->
                            submit({ repository -> repository.deleteAccount(accountId); null }) {
                                onDeleted()
                                showToast(resources.getString(R.string.toast_deleted), ToastTone.Neutral)
                            }
                        },
                        onSetDefaultAccount = { accountId ->
                            submit({ repository -> repository.setDefaultAccount(accountId); null }) {
                                showToast(resources.getString(R.string.toast_updated), ToastTone.Success)
                            }
                        },
                    )
                    LedgerPage.FUEL -> FuelScreen(state = current.state, today = currentDate)
                    LedgerPage.SETTINGS -> SettingsScreen(
                        today = currentDate,
                        onDailyAllowance = { amount ->
                            submit({ repository -> repository.setDailyAllowance(amount, currentDate.toString()); null }) {
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                        state = current.state,
                        busy = busy,
                        onAmountSetting = { key, amount ->
                            submit({ repository -> repository.setAmountSetting(key, amount); null }) {
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                        onTextSetting = { key, value ->
                            submit({ repository -> repository.setTextSetting(key, value); null }) {
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                        onFuelPrice = { effectiveFrom, amount ->
                            submit({ repository -> repository.setFuelPrice(effectiveFrom, amount); null }) {
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                        onCategory = { category ->
                            submit({ repository -> repository.upsertCategory(category); null }) {
                                showToast(resources.getString(R.string.toast_saved), ToastTone.Success)
                            }
                        },
                    )
                }
            }

            ToastBanner(
                toast = toast,
                onDismiss = { toast = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Tokens.Spacing.lg),
            )
            }
        }

        if (!showOnboarding) {
            BottomNav(
                items = navItems,
                activeId = activeNavId,
                moreOpen = moreOpen,
                onSelect = { selectedId ->
                    focusManager.clearFocus()
                    moreOpen = false
                    toast = null
                    page = when (selectedId) {
                        "home" -> LedgerPage.HOME
                        "income" -> LedgerPage.INCOME
                        "history" -> LedgerPage.HISTORY
                        "wallet" -> LedgerPage.WALLET
                        else -> page
                    }
                },
                onOpenMore = {
                    focusManager.clearFocus()
                    toast = null
                    moreOpen = true
                },
                modifier = Modifier.onSizeChanged { bottomNavHeightPx = it.height },
            )
        }
    }

    snapshot?.let { loaded ->
        ChangeAccountSheet(
            state = loaded.state,
            transactionId = changeAccountTransactionId,
            onDismiss = { changeAccountTransactionId = null },
            onChange = { accountId ->
                changeAccountTransactionId?.let { transactionId ->
                    submit({ repository ->
                        repository.updateTransaction(transactionId, listOf(TransactionChange.Account(accountId)))
                        null
                    }) {
                        changeAccountTransactionId = null
                        showToast(
                            title = resources.getString(
                                R.string.toast_account_changed,
                                accountDisplayName(resources, loaded.state.accountsForUi(), accountId),
                            ),
                            tone = ToastTone.Success,
                        )
                    }
                }
            },
        )
    }

    Sheet(
        open = moreOpen,
        onOpenChange = { moreOpen = it },
        title = stringResource(R.string.nav_more_title),
        ground = SheetGround.Canvas,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Tokens.Spacing.md,
                    end = Tokens.Spacing.md,
                    bottom = Tokens.Spacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(Tokens.Spacing.xs),
        ) {
            listOf(LedgerPage.FUEL, LedgerPage.SETTINGS).forEach { destination ->
                NavItem(
                    label = destination.label(),
                    icon = { LedgerPageIcon(destination) },
                    active = page == destination,
                    onClick = {
                        page = destination
                        moreOpen = false
                    },
                )
            }
        }
    }
}

@Composable
private fun LedgerPageIcon(destination: LedgerPage) {
    val color = LocalContentColor.current

    Canvas(modifier = Modifier.size(Tokens.Interaction.iconMd)) {
        val unit = size.minDimension / 24f
        val strokeWidth = 1.8f * unit
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(
                color = color,
                start = point(x1, y1),
                end = point(x2, y2),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }

        when (destination) {
            LedgerPage.HOME -> {
                val roof = Path().apply {
                    moveTo(point(3f, 11f).x, point(3f, 11f).y)
                    lineTo(point(12f, 4f).x, point(12f, 4f).y)
                    lineTo(point(21f, 11f).x, point(21f, 11f).y)
                }
                drawPath(roof, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
                line(6f, 10f, 6f, 20f)
                line(18f, 10f, 18f, 20f)
                line(6f, 20f, 18f, 20f)
                line(10f, 20f, 10f, 14f)
                line(14f, 20f, 14f, 14f)
            }
            LedgerPage.INCOME -> {
                drawCircle(color, radius = unit * 8f, center = point(12f, 12f), style = Stroke(strokeWidth))
                line(12f, 7f, 12f, 17f)
                line(7f, 12f, 17f, 12f)
            }
            LedgerPage.HISTORY -> {
                drawCircle(color, radius = unit * 8f, center = point(12f, 12f), style = Stroke(strokeWidth))
                line(12f, 7f, 12f, 12f)
                line(12f, 12f, 16f, 14f)
            }
            LedgerPage.WALLET -> {
                drawRoundRect(
                    color = color,
                    topLeft = point(3f, 6f),
                    size = Size(unit * 18f, unit * 14f),
                    cornerRadius = CornerRadius(unit * 2f),
                    style = Stroke(strokeWidth),
                )
                line(3f, 10f, 21f, 10f)
                drawCircle(color, radius = unit, center = point(16f, 15f))
            }
            LedgerPage.FUEL -> {
                drawRoundRect(
                    color = color,
                    topLeft = point(5f, 4f),
                    size = Size(unit * 11f, unit * 16f),
                    cornerRadius = CornerRadius(unit * 2f),
                    style = Stroke(strokeWidth),
                )
                line(8f, 8f, 13f, 8f)
                line(8f, 12f, 13f, 12f)
                line(16f, 8f, 19f, 11f)
                line(19f, 11f, 19f, 18f)
                line(19f, 18f, 17f, 18f)
            }
            LedgerPage.SETTINGS -> {
                drawCircle(color, radius = unit * 6f, center = point(12f, 12f), style = Stroke(strokeWidth))
                drawCircle(color, radius = unit * 2f, center = point(12f, 12f), style = Stroke(strokeWidth))
                line(12f, 2f, 12f, 5f)
                line(12f, 19f, 12f, 22f)
                line(2f, 12f, 5f, 12f)
                line(19f, 12f, 22f, 12f)
                line(5f, 5f, 7f, 7f)
                line(17f, 17f, 19f, 19f)
                line(5f, 19f, 7f, 17f)
                line(17f, 7f, 19f, 5f)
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
