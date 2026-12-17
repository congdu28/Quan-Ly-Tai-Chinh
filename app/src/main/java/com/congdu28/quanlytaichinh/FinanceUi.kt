package com.congdu28.quanlytaichinh

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

fun money(amount: Long): String = "${NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount)} ₫"
fun displayMoney(amount: Long, hidden: Boolean = false): String = if (hidden) "•••••• ₫" else money(amount)
fun dateText(day: Long): String = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
fun currentTimeMinutes(now: LocalTime = LocalTime.now()): Int = now.hour * 60 + now.minute
fun timeText(timeMinutes: Int): String = if (timeMinutes in 0..1439) "%02d:%02d".format(timeMinutes / 60, timeMinutes % 60) else ""
fun dateTimeText(day: Long, timeMinutes: Int): String = if (timeMinutes in 0..1439) "${timeText(timeMinutes)} · ${dateText(day)}" else dateText(day)
fun parseTimeDigits(digits: String): Int? {
    if (digits.length != 4 || digits.any { it !in '0'..'9' }) return null
    val hour = digits.substring(0, 2).toInt()
    val minute = digits.substring(2, 4).toInt()
    return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
}

private val dateThenTimeRegex = Regex("(?<!\\d)\\d{1,4}[-/]\\d{1,2}[-/]\\d{2,4}\\s+([01]?\\d|2[0-3]):([0-5]\\d)(?::\\d{1,2})?(?!\\d)")
private val timeThenDateRegex = Regex("(?<!\\d)([01]?\\d|2[0-3]):([0-5]\\d)(?::\\d{1,2})?\\s+\\d{1,4}[-/]\\d{1,2}[-/]\\d{2,4}(?!\\d)")
private val labeledTimeRegex = Regex("(?iu)(?:lúc|luc|thời\\s*gian|thoi\\s*gian|vào|vao)\\s+([01]?\\d|2[0-3]):([0-5]\\d)(?::\\d{1,2})?(?!\\d)")
private val clockWithSecondsRegex = Regex("(?<!\\d)([01]?\\d|2[0-3]):([0-5]\\d):\\d{1,2}(?!\\d)")
private val standaloneClockRegex = Regex("(?<!\\d)([01]?\\d|2[0-3]):([0-5]\\d)(?!\\d)")

fun extractTimeMinutesFromText(text: String): Int? {
    if (text.isBlank()) return null
    val regexes = listOf(
        dateThenTimeRegex,
        timeThenDateRegex,
        labeledTimeRegex,
        clockWithSecondsRegex,
        standaloneClockRegex
    )
    for (regex in regexes) {
        val match = regex.find(text) ?: continue
        val hour = match.groupValues[1].toIntOrNull() ?: continue
        val minute = match.groupValues[2].toIntOrNull() ?: continue
        if (hour in 0..23 && minute in 0..59) return hour * 60 + minute
    }
    return null
}

internal fun Entry.effectiveTimeMinutes(): Int =
    timeMinutes.takeIf { it in 0..1439 } ?: extractTimeMinutesFromText(note) ?: -1

private enum class Page { HOME, HISTORY, WALLETS, BILLS, RECEIVABLES, SETTINGS }

@Composable
internal fun FinanceApp(model: FinanceModel, locked: Boolean, authMessage: String?, unlock: () -> Unit,
                        unlockWithPassword: (String) -> Boolean, toggleLock: () -> Unit, toggleBiometric: (Boolean) -> Unit,
                        pickVietQr: () -> Unit, updates: UpdateModel, openUpdates: Boolean,
                        consumeOpenUpdates: () -> Unit, notificationsEnabled: Boolean, enableNotifications: () -> Unit,
                        installUpdate: () -> Unit, openBills: Boolean, consumeOpenBills: () -> Unit,
                        billNotificationsEnabled: Boolean, enableBillNotifications: () -> Unit,
                        openReceivables: Boolean, consumeOpenReceivables: () -> Unit,
                        receivableNotificationsEnabled: Boolean, enableReceivableNotifications: () -> Unit,
                        notificationAccessGranted: Boolean, openNotificationAccess: () -> Unit,
                        pickDataFile: (FinanceFileAction) -> Unit, pickReceipt: () -> Unit) {
    val workspaceState = rememberSaveableStateHolder()
    val lockConfig by model.lockConfig.collectAsStateWithLifecycle()
    val privacy by model.privacy.collectAsStateWithLifecycle()
    if (locked) {
        AppLockScreen(lockConfig, authMessage, unlock, unlockWithPassword)
        return
    }
    CompositionLocalProvider(LocalPrivacy provides privacy) {
        workspaceState.SaveableStateProvider("finance-workspace") {
            FinanceWorkspace(model, authMessage, toggleLock, toggleBiometric, pickVietQr, updates, openUpdates, consumeOpenUpdates,
                notificationsEnabled, enableNotifications, installUpdate, openBills, consumeOpenBills, billNotificationsEnabled,
                enableBillNotifications, openReceivables, consumeOpenReceivables, receivableNotificationsEnabled,
                enableReceivableNotifications, notificationAccessGranted, openNotificationAccess, pickDataFile, pickReceipt)
        }
    }
}

@Composable
private fun FinanceWorkspace(model: FinanceModel, authMessage: String?, toggleLock: () -> Unit, toggleBiometric: (Boolean) -> Unit,
                             pickVietQr: () -> Unit, updates: UpdateModel, openUpdates: Boolean, consumeOpenUpdates: () -> Unit,
                             notificationsEnabled: Boolean, enableNotifications: () -> Unit, installUpdate: () -> Unit,
                             openBills: Boolean, consumeOpenBills: () -> Unit, billNotificationsEnabled: Boolean,
                             enableBillNotifications: () -> Unit, openReceivables: Boolean, consumeOpenReceivables: () -> Unit,
                             receivableNotificationsEnabled: Boolean, enableReceivableNotifications: () -> Unit,
                             notificationAccessGranted: Boolean, openNotificationAccess: () -> Unit,
                             pickDataFile: (FinanceFileAction) -> Unit, pickReceipt: () -> Unit) {
    val snapshot by model.snapshot.collectAsStateWithLifecycle()
    val ledger = snapshot.ledger
    val activeWallets = remember(ledger.wallets) { ledger.activeWallets }
    val archivedWallets = remember(ledger.wallets) { ledger.wallets.filter(Wallet::archived) }
    val today by model.today.collectAsStateWithLifecycle()
    val bills = snapshot.bills
    val categorySpending = remember(ledger, today) { ledger.monthlySpending(today) }
    val spentByCategory = remember(categorySpending) { categorySpending.associate { it.category to it.current } }
    val pendingBills = remember(bills) { bills.filter { it.paidEntryId == null } }
    val paidBills = remember(bills) { bills.filter { it.paidEntryId != null }.asReversed() }
    val receivables = snapshot.receivables
    val pendingReceivables = remember(receivables) { receivables.filter { it.receivedEntryId == null } }
    val collectedReceivables = remember(receivables) { receivables.filter { it.receivedEntryId != null }.asReversed() }
    val receivableSummary = remember(receivables, today) { receivables.receivableSummary(today) }
    val entriesById = remember(ledger.entries) { ledger.entries.associateBy(Entry::id) }
    val walletsById = remember(ledger.wallets) { ledger.wallets.associateBy(Wallet::id) }
    val plan = snapshot.plan
    val lockConfig by model.lockConfig.collectAsStateWithLifecycle()
    val privacy by model.privacy.collectAsStateWithLifecycle()
    val appearance by model.appearance.collectAsStateWithLifecycle()
    val categoryCatalog by model.categoryCatalog.collectAsStateWithLifecycle()
    val autoCaptureEnabled by model.autoCaptureEnabled.collectAsStateWithLifecycle()
    val autoCaptureAutoSave by model.autoCaptureAutoSave.collectAsStateWithLifecycle()
    val pendingTransactions by model.pendingTransactions.collectAsStateWithLifecycle()
    val savedDefaultWalletId by model.defaultWalletId.collectAsStateWithLifecycle()
    val activeDefaultWalletId = remember(activeWallets, savedDefaultWalletId) {
        resolveDefaultWalletId(activeWallets, savedDefaultWalletId)
    }
    val defaultWallet = remember(activeWallets, activeDefaultWalletId) {
        activeWallets.find { it.id == activeDefaultWalletId }
    }
    val qrImport by model.vietQrImport.collectAsStateWithLifecycle()
    val receiptImport by model.receiptImport.collectAsStateWithLifecycle()
    val updateStatus by updates.status.collectAsStateWithLifecycle()
    val dismissedPromptCode by updates.dismissedPromptCode.collectAsStateWithLifecycle()
    val dismissedBannerCode by updates.dismissedBannerCode.collectAsStateWithLifecycle()
    var manualUpdateSheet by rememberSaveable { mutableStateOf(false) }
    val hasUpdate = hasPendingAppUpdate(updateStatus)
    val showUpdateBanner = shouldShowUpdateBanner(updateStatus, dismissedBannerCode)
    val autoPromptUpdate = shouldShowUpdatePrompt(updateStatus, dismissedPromptCode)
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var expandedSettingsSection by rememberSaveable { mutableStateOf<String?>(null) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedPendingId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedPending = pendingTransactions.find { it.id == selectedPendingId }
    var selectedWalletId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showArchivedWallets by rememberSaveable { mutableStateOf(false) }
    val selectedWallet = ledger.wallets.find { it.id == selectedWalletId }
    var selectedBillId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedBill = bills.find { it.id == selectedBillId }
    var selectedReceivableId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedReceivable = receivables.find { it.id == selectedReceivableId }
    var historyFilter by rememberSaveable { mutableStateOf(HistoryFilter()) }
    val historyEntries = remember(ledger.entries, historyFilter) {
        if (historyFilter.isActive) ledger.entries.filter(historyFilter::matches) else ledger.entries
    }
    val draftState = rememberSaveableStateHolder()
    val draftKey = selectedId ?: selectedPendingId ?: "new-entry"
    val listState = rememberLazyListState()
    fun toggleSettingsSection(key: String) {
        expandedSettingsSection = if (expandedSettingsSection == key) null else key
    }
    fun closeEntry() {
        draftState.removeState(draftKey)
        model.clearVietQr()
        model.clearReceipt()
        dialog = null
        selectedId = null
        selectedPendingId = null
    }
    LaunchedEffect(openUpdates) {
        if (openUpdates) {
            closeEntry()
            page = Page.SETTINGS
            expandedSettingsSection = "updates"
            listState.scrollToItem(5)
            consumeOpenUpdates()
        }
    }
    LaunchedEffect(openBills) {
        if (openBills) {
            closeEntry()
            page = Page.BILLS
            listState.scrollToItem(0)
            consumeOpenBills()
        }
    }
    LaunchedEffect(openReceivables) {
        if (openReceivables) {
            closeEntry()
            page = Page.RECEIVABLES
            listState.scrollToItem(0)
            consumeOpenReceivables()
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val dataFileState by model.dataFiles.collectAsStateWithLifecycle()
    LaunchedEffect(dataFileState.message) {
        dataFileState.message?.let { message ->
            if (dataFileState.restored) {
                closeEntry()
                historyFilter = HistoryFilter()
            }
            if (dataFileState.pendingRestore == null) {
                snackbar.showSnackbar(message)
                model.consumeFileMessage(message)
            }
        }
    }
    fun notify(ok: Boolean, message: String, failure: String = "Lưu chưa thành công. Hãy thử lại.") {
        if (ok) dialog = null
        scope.launch { snackbar.showSnackbar(if (ok) message else failure) }
    }
    fun addEntry() {
        draftState.removeState("new-entry")
        model.clearVietQr()
        model.clearReceipt()
        selectedId = null
        when {
            ledger.wallets.isEmpty() -> dialog = "firstWallet"
            activeWallets.isEmpty() -> {
                showArchivedWallets = true
                page = Page.WALLETS
                listState.requestScrollToItem(0)
            }
            else -> dialog = "entry"
        }
    }
    fun edit(entry: Entry) {
        draftState.removeState(entry.id)
        model.clearVietQr()
        model.clearReceipt()
        selectedId = entry.id
        dialog = if (entry.type == EntryType.ADJUSTMENT) "adjustmentDetails" else "entry"
    }
    fun open(pageToOpen: Page) {
        if (page != pageToOpen) {
            page = pageToOpen
            listState.requestScrollToItem(0)
        }
    }
    fun manageWallet(wallet: Wallet) {
        selectedWalletId = wallet.id
        dialog = "walletActions"
    }
    val recordAction = when {
        ledger.wallets.isEmpty() -> "Tạo ví đầu tiên"
        activeWallets.isEmpty() -> "Chọn ví để ghi giao dịch"
        else -> "Ghi giao dịch"
    }
    BackHandler(enabled = (page == Page.BILLS || page == Page.RECEIVABLES) && dialog == null) { open(Page.HOME) }

    Box(Modifier.fillMaxSize()) {
        FinanceBackdrop()
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = { FloatingNavigation(page, hasUpdate, ::open) }
        ) { insets ->
            val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
            Box(Modifier.fillMaxSize().padding(start = insets.calculateStartPadding(direction),
                end = insets.calculateEndPadding(direction), top = insets.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
                val listSpacing = if (appearance.density == UiDensity.COMPACT) 9.dp else 13.dp
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().testTag("finance-page"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 15.dp, bottom = insets.calculateBottomPadding() + 14.dp),
                    verticalArrangement = Arrangement.spacedBy(listSpacing)
                ) {
                    when (page) {
                        Page.HOME -> {
                            item { Heading("Tổng quan", "Tháng ${today.monthValue} · ${today.year}", Icons.Default.DateRange) }
                            if (showUpdateBanner) {
                                item {
                                    InAppUpdateBanner(
                                        status = updateStatus,
                                        onDownload = updates::download,
                                        onInstall = installUpdate,
                                        onDetails = { manualUpdateSheet = true },
                                        onDismiss = { versionCode -> updates.dismissInAppBanner(versionCode) }
                                    )
                                }
                            }
                            item {
                                Overview(ledger, plan, bills, today, privacy.hideWalletBalances,
                                    pendingReceivablesTotal = receivableSummary.totalPending,
                                    toggleHide = { model.setHideWalletBalances(!privacy.hideWalletBalances) }) { dialog = "plan" }
                            }
                            item { PrimaryAction(recordAction, ::addEntry) }
                            if (pendingTransactions.isNotEmpty()) {
                                item {
                                    PendingTransactionsCard(
                                        items = pendingTransactions,
                                        defaultWalletName = (defaultWallet ?: activeWallets.firstOrNull())?.name,
                                        canQuickSave = activeWallets.isNotEmpty(),
                                        onQuickSave = { pending ->
                                            val walletId = activeDefaultWalletId ?: activeWallets.firstOrNull()?.id ?: return@PendingTransactionsCard
                                            model.save(pending.toEntry(walletId)) { ok ->
                                                if (ok) model.dismissPendingTransaction(pending.id)
                                                notify(ok, "Đã lưu giao dịch từ ${pending.sourceApp}")
                                            }
                                        },
                                        onEdit = { pending ->
                                            if (activeWallets.isEmpty()) {
                                                dialog = "firstWallet"
                                            } else {
                                                selectedId = null
                                                selectedPendingId = pending.id
                                                draftState.removeState(pending.id)
                                                dialog = "entry"
                                            }
                                        },
                                        onDismiss = { pending ->
                                            model.dismissPendingTransaction(pending.id)
                                            scope.launch { snackbar.showSnackbar("Đã bỏ qua thông báo") }
                                        },
                                        onToggleType = { pending ->
                                            model.togglePendingTransactionType(pending.id)
                                        }
                                    )
                                }
                            }
                            item {
                                MonthlyTotals(ledger, today, privacy.hideSpendingAmounts) {
                                    model.setHideSpendingAmounts(!privacy.hideSpendingAmounts)
                                }
                            }
                            item { FinanceSecondaryButton("Xem thống kê tuần · tháng · năm", { dialog = "monthlySpending" }) }
                            item { BillsShortcut(bills, today) { open(Page.BILLS) } }
                            item {
                                ReceivablesShortcut(
                                    receivables = receivables,
                                    currentDate = today,
                                    open = { open(Page.RECEIVABLES) },
                                    add = { selectedReceivableId = null; dialog = "receivableEditor" }
                                )
                            }
                            item {
                                CategoryBudgetsCard(snapshot.budgets, spentByCategory, edit = { dialog = "budgets" }) { category ->
                                    historyFilter = HistoryFilter(type = EntryType.EXPENSE, category = category,
                                        firstDay = today.withDayOfMonth(1).toEpochDay(), lastDay = today.toEpochDay())
                                    open(Page.HISTORY)
                                }
                            }
                            item { SectionTitle("Giao dịch gần đây", if (ledger.entries.isEmpty()) null else "Xem tất cả") { open(Page.HISTORY) } }
                            if (ledger.entries.isEmpty()) item { EmptyCard("Chưa có giao dịch", "Ghi một khoản thu hoặc chi để bắt đầu theo dõi.") }
                            items(ledger.entries.take(4), key = { it.id }) { entry -> EntryRow(entry, ledger.wallets) { edit(entry) } }
                        }
                        Page.HISTORY -> {
                            item {
                                val count = if (historyFilter.isActive) "${historyEntries.size}/${ledger.entries.size}" else "${ledger.entries.size}"
                                Heading("Lịch sử", "$count giao dịch", Icons.AutoMirrored.Filled.List)
                            }
                            item { PrimaryAction(recordAction, ::addEntry) }
                            if (ledger.entries.isNotEmpty() || historyFilter.isActive) item {
                                FinanceField(historyFilter.query, { query ->
                                    historyFilter = historyFilter.copy(query = query.take(100))
                                }, "Tìm theo ghi chú", Modifier.testTag("history-search"))
                            }
                            if (ledger.entries.isNotEmpty() || historyFilter.isActive) item {
                                HistoryFilterBar(historyFilter, ledger.wallets, { dialog = "historyFilter" }) {
                                    historyFilter = HistoryFilter()
                                    listState.requestScrollToItem(0)
                                }
                            }
                            if (historyEntries.isEmpty()) item {
                                if (historyFilter.isActive) EmptyCard("Không có giao dịch phù hợp", "Đổi hoặc bỏ bộ lọc để xem thêm giao dịch.")
                                else EmptyCard("Chưa có giao dịch", "Các khoản đã ghi sẽ xuất hiện ở đây.")
                            }
                            items(historyEntries, key = { it.id }) { entry -> EntryRow(entry, ledger.wallets) { edit(entry) } }
                        }
                        Page.WALLETS -> {
                            item { Heading("Ví của bạn", "Tổng số dư ${displayMoney(ledger.total, privacy.hideWalletBalances)}") }
                            item { PrimaryAction("Thêm ví") { dialog = "wallet" } }
                            if (activeWallets.isEmpty()) item {
                                if (archivedWallets.isEmpty()) EmptyCard("Chưa có ví", "Tạo ví Tiền mặt hoặc Ngân hàng và nhập số dư hiện tại.")
                                else EmptyCard("Chưa có ví đang dùng", "Thêm ví mới hoặc dùng lại một ví đã cất.")
                            }
                            items(activeWallets, key = { it.id }) { wallet ->
                                WalletCard(wallet, ledger.balances.getValue(wallet.id), isDefault = wallet.id == activeDefaultWalletId) {
                                    manageWallet(wallet)
                                }
                            }
                            if (archivedWallets.isNotEmpty()) {
                                item { FinanceSecondaryButton(
                                    if (showArchivedWallets) "Ẩn ví đã cất" else "Ví đã cất (${archivedWallets.size})",
                                    { showArchivedWallets = !showArchivedWallets }
                                ) }
                                if (showArchivedWallets) items(archivedWallets, key = { it.id }) { wallet ->
                                    WalletCard(wallet, ledger.balances.getValue(wallet.id)) { manageWallet(wallet) }
                                }
                            }
                        }
                        Page.BILLS -> {
                            item { TextButton(onClick = { open(Page.HOME) }) { Text("Về Tổng quan") } }
                            item { Heading("Hóa đơn", "${pendingBills.size} khoản chờ thanh toán", Icons.Default.DateRange) }
                            item { PrimaryAction("Thêm hóa đơn") { selectedBillId = null; dialog = "billEditor" } }
                            if (pendingBills.isEmpty()) item { EmptyCard("Chưa có hóa đơn chờ thanh toán", "Thêm hóa đơn để theo dõi số tiền và ngày đến hạn.") }
                            items(pendingBills, key = { it.id }) { bill ->
                                BillCard(bill, null, today, activeWallets.isNotEmpty(),
                                    edit = { selectedBillId = bill.id; dialog = "billEditor" },
                                    pay = { selectedBillId = bill.id; dialog = "billPay" }, undo = {})
                            }
                            if (paidBills.isNotEmpty()) item { SectionTitle("Đã thanh toán", null) {} }
                            items(paidBills, key = { it.id }) { bill ->
                                BillCard(bill, entriesById[bill.paidEntryId], today, canPay = false, edit = {}, pay = {},
                                    undo = { selectedBillId = bill.id; dialog = "billUndo" })
                            }
                            item {
                                SettingsPanel(Icons.Default.DateRange, "Nhắc hóa đơn", "Nhắc các khoản đến hạn hoặc quá hạn.") {
                                    FinanceSecondaryButton(if (billNotificationsEnabled) "Cài đặt thông báo hóa đơn" else "Bật thông báo hóa đơn",
                                        enableBillNotifications)
                                }
                            }
                        }
                        Page.RECEIVABLES -> {
                            item { TextButton(onClick = { open(Page.HOME) }) { Text("Về Tổng quan") } }
                            item {
                                Heading(
                                    "Khoản chờ thu",
                                    "${pendingReceivables.size} khoản chưa thu",
                                    Icons.Default.KeyboardArrowUp
                                )
                            }
                            if (receivableSummary.pendingCount > 0) {
                                item { ReceivablesSummaryCard(receivableSummary) }
                            }
                            item {
                                PrimaryAction("Thêm khoản chờ thu") {
                                    selectedReceivableId = null
                                    dialog = "receivableEditor"
                                }
                            }
                            if (pendingReceivables.isEmpty()) {
                                item {
                                    EmptyCard(
                                        "Chưa có khoản chờ thu",
                                        "Thêm khoản cho vay hoặc tiền chờ nhận để theo dõi và cộng vào ví khi thu được."
                                    )
                                }
                            }
                            items(pendingReceivables, key = { it.id }) { receivable ->
                                ReceivableCard(
                                    receivable = receivable,
                                    entry = null,
                                    walletName = null,
                                    currentDate = today,
                                    canCollect = activeWallets.isNotEmpty(),
                                    edit = { selectedReceivableId = receivable.id; dialog = "receivableEditor" },
                                    collect = { selectedReceivableId = receivable.id; dialog = "receivableCollect" },
                                    undo = {}
                                )
                            }
                            if (collectedReceivables.isNotEmpty()) {
                                item { SectionTitle("Đã thu", null) {} }
                            }
                            items(collectedReceivables, key = { it.id }) { receivable ->
                                val linkedEntry = entriesById[receivable.receivedEntryId]
                                ReceivableCard(
                                    receivable = receivable,
                                    entry = linkedEntry,
                                    walletName = linkedEntry?.walletId?.let { walletsById[it]?.name },
                                    currentDate = today,
                                    canCollect = false,
                                    edit = {},
                                    collect = {},
                                    undo = { selectedReceivableId = receivable.id; dialog = "receivableUndo" }
                                )
                            }
                            item {
                                SettingsPanel(
                                    Icons.Default.DateRange,
                                    "Nhắc khoản chờ thu",
                                    "Nhắc các khoản chờ thu đến ngày hoặc quá hạn."
                                ) {
                                    FinanceSecondaryButton(
                                        if (receivableNotificationsEnabled) "Cài đặt thông báo chờ thu" else "Bật thông báo chờ thu",
                                        enableReceivableNotifications
                                    )
                                }
                            }
                        }
                        Page.SETTINGS -> {
                            item { Heading("Cài đặt", "Chạm từng mục để mở rộng tùy chỉnh", Icons.Default.Settings) }
                            item {
                                AppearanceSettingsCard(
                                    appearance = appearance,
                                    onUpdate = model::updateAppearance,
                                    expanded = expandedSettingsSection == "appearance",
                                    onToggleExpand = { toggleSettingsSection("appearance") },
                                    onCustomize = { dialog = "appearance" }
                                )
                            }
                            item {
                                SecuritySettingsCard(
                                    lockConfig = lockConfig,
                                    privacy = privacy,
                                    authMessage = authMessage,
                                    onToggleLock = toggleLock,
                                    onToggleBiometric = toggleBiometric,
                                    onUpdateTimeout = model::updateLockTimeout,
                                    onToggleHideWalletBalances = model::setHideWalletBalances,
                                    onToggleHideSpendingAmounts = model::setHideSpendingAmounts,
                                    onOpenPassword = { mode ->
                                        dialog = when (mode) {
                                            PasswordDialogMode.SET -> "passwordSet"
                                            PasswordDialogMode.CHANGE -> "passwordChange"
                                            PasswordDialogMode.REMOVE -> "passwordRemove"
                                        }
                                    },
                                    expanded = expandedSettingsSection == "security",
                                    onToggleExpand = { toggleSettingsSection("security") }
                                )
                            }
                            item {
                                AutoCaptureSettingsCard(
                                    enabled = autoCaptureEnabled,
                                    accessGranted = notificationAccessGranted,
                                    autoSaveEnabled = autoCaptureAutoSave,
                                    defaultWalletName = defaultWallet?.name,
                                    pendingCount = pendingTransactions.size,
                                    onToggle = model::setAutoCaptureEnabled,
                                    onToggleAutoSave = model::setAutoCaptureAutoSave,
                                    onOpenAccessSettings = openNotificationAccess,
                                    onViewSupportedBanks = { dialog = "supportedBanks" },
                                    expanded = expandedSettingsSection == "automation",
                                    onToggleExpand = { toggleSettingsSection("automation") }
                                )
                            }
                            item {
                                FinanceDataSettingsCard(
                                    plan = plan,
                                    defaultWallet = defaultWallet,
                                    hasActiveWallets = activeWallets.isNotEmpty(),
                                    customCategoryCount = categoryCatalog.custom.size,
                                    dataFileState = dataFileState,
                                    onSelectDefaultWallet = { dialog = "defaultWallet" },
                                    onManageCategories = { dialog = "categories" },
                                    onEditPlan = { dialog = "plan" },
                                    onPickDataFile = pickDataFile,
                                    expanded = expandedSettingsSection == "financeData",
                                    onToggleExpand = { toggleSettingsSection("financeData") }
                                )
                            }
                            item {
                                UpdateSettingsCard(
                                    updates = updates,
                                    notificationsEnabled = notificationsEnabled,
                                    enableNotifications = enableNotifications,
                                    install = installUpdate,
                                    expanded = expandedSettingsSection == "updates",
                                    onToggleExpand = { toggleSettingsSection("updates") }
                                )
                            }
                            item {
                                AboutAppCard(
                                    expanded = expandedSettingsSection == "about",
                                    onToggleExpand = { toggleSettingsSection("about") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    dataFileState.pendingRestore?.let { backup ->
        FinanceSheet(
            onDismissRequest = model::dismissRestore, allowDismiss = !dataFileState.busy,
            title = { Text("Khôi phục dữ liệu từ tệp?") },
            text = { DialogFields {
                Text("Bản sao có ${backup.ledger.wallets.size} ví, ${backup.ledger.entries.size} giao dịch, ${backup.bills.size} hóa đơn và ${backup.receivables.size} khoản chờ thu.")
                Text("Khôi phục sẽ thay thế toàn bộ ví, giao dịch, hóa đơn, khoản chờ thu, kế hoạch và ngân sách hiện tại.")
                dataFileState.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { Button(enabled = !dataFileState.busy, onClick = model::confirmRestore) { Text("Thay thế và khôi phục") } },
            dismissButton = { TextButton(enabled = !dataFileState.busy, onClick = model::dismissRestore) { Text("Hủy") } }
        )
    }
    if (manualUpdateSheet || (autoPromptUpdate != null && dialog == null && dataFileState.pendingRestore == null)) {
        InAppUpdateSheet(
            status = updateStatus,
            onDownload = updates::download,
            onInstall = installUpdate,
            onDismiss = { code ->
                updates.dismissInAppPrompt(code)
                manualUpdateSheet = false
            }
        )
    }
    val dismiss = { dialog = null }
    when (dialog) {
        "wallet", "firstWallet" -> WalletDialog(dismiss) { name, opening, release ->
            val first = dialog == "firstWallet"
            model.addWallet(name, opening) { ok ->
                release()
                if (ok && first) dialog = "entry" else notify(ok, "Đã thêm ví")
            }
        }
        "walletActions" -> selectedWallet?.let { wallet ->
            val isDefault = wallet.id == activeDefaultWalletId
            WalletActionsSheet(wallet, ledger.balances.getValue(wallet.id), isDefault = isDefault, dismiss = dismiss,
                toggleDefault = {
                    val nextId = if (isDefault) null else wallet.id
                    model.setDefaultWallet(nextId)
                    notify(true, if (nextId != null) "Đã đặt ${wallet.name} làm ví chính mặc định" else "Đã bỏ đặt ví chính mặc định")
                },
                rename = { dialog = "walletRename" },
                history = {
                    historyFilter = HistoryFilter(walletId = wallet.id)
                    open(Page.HISTORY)
                    dismiss()
                },
                adjust = { dialog = "walletAdjust" }, toggleArchive = { dialog = "walletArchive" })
        }
        "defaultWallet" -> DefaultWalletPickerSheet(activeWallets, activeDefaultWalletId, onSelect = { walletId ->
            model.setDefaultWallet(walletId)
            val chosen = activeWallets.find { it.id == walletId }
            notify(true, if (chosen != null) "Đã đặt ${chosen.name} làm ví chính mặc định" else "Đã bỏ đặt ví chính mặc định")
        }, dismiss = dismiss)
        "walletRename" -> selectedWallet?.let { wallet ->
            WalletDialog({ dialog = "walletActions" }, wallet) { name, _, release ->
                model.renameWallet(wallet.id, name) { ok -> release(); notify(ok, "Đã đổi tên ví") }
            }
        }
        "walletArchive" -> selectedWallet?.let { wallet ->
            WalletArchiveSheet(wallet, { dialog = "walletActions" }) { release ->
                model.setWalletArchived(wallet.id, !wallet.archived) { ok ->
                    release()
                    notify(ok, if (wallet.archived) "Đã đưa ví trở lại" else "Đã cất ví",
                        if (wallet.archived) "Chưa đưa được ví trở lại. Hãy thử lại." else "Chưa cất được ví. Hãy kiểm tra số dư.")
                }
            }
        }
        "walletAdjust" -> selectedWallet?.takeUnless(Wallet::archived)?.let { wallet ->
            val balance = ledger.balances.getValue(wallet.id)
            WalletAdjustmentSheet(wallet, balance, { dialog = "walletActions" }) { actual, reason, release ->
                model.adjustWallet(wallet.id, balance, actual, reason) { ok ->
                    release()
                    notify(ok, "Đã ghi điều chỉnh số dư", "Chưa lưu được điều chỉnh. Hãy kiểm tra số dư và thử lại.")
                }
            }
        }
        "adjustmentDetails" -> entriesById[selectedId]?.let { entry ->
            AdjustmentDetailsSheet(entry, ledger.wallets.find { it.id == entry.walletId }, ::closeEntry)
        }
        "plan" -> PlanDialog(plan, dismiss) { value, release ->
            model.updatePlan(value) { ok -> release(); notify(ok, "Đã cập nhật kế hoạch") }
        }
        "appearance" -> AppearanceCustomizationSheet(appearance, model::updateAppearance, dismiss)
        "categories" -> CustomCategoriesSheet(categoryCatalog, model::updateCategoryCatalog, dismiss)
        "passwordSet", "passwordChange", "passwordRemove" -> {
            val mode = when (dialog) {
                "passwordChange" -> PasswordDialogMode.CHANGE
                "passwordRemove" -> PasswordDialogMode.REMOVE
                else -> PasswordDialogMode.SET
            }
            AppPasswordSheet(
                mode = mode,
                verifyCurrent = model::verifyAppPassword,
                onSave = { password ->
                    model.setAppPassword(password, enableLock = true)
                    notify(true, if (mode == PasswordDialogMode.SET) "Đã đặt mật khẩu ứng dụng" else "Đã cập nhật mật khẩu ứng dụng")
                },
                onRemove = {
                    model.removeAppPassword()
                    notify(true, "Đã xóa mật khẩu ứng dụng")
                },
                dismiss = dismiss
            )
        }
        "budgets" -> CategoryBudgetEditor(snapshot.budgets, dismiss, categoryCatalog = categoryCatalog) { budgets, release ->
            model.saveBudgets(budgets) { ok -> release(); notify(ok, "Đã lưu ngân sách") }
        }
        "monthlySpending" -> MonthlySpendingSheet(ledger, today, dismiss)
        "billEditor" -> if (selectedBillId == null || (selectedBill != null && selectedBill.paidEntryId == null)) {
            BillEditor(selectedBill, dismiss, delete = { dialog = "billDelete" }) { bill, release ->
                model.saveBill(bill) { ok -> release(); notify(ok, "Đã lưu hóa đơn") }
            }
        }
        "billPay" -> if (selectedBill != null && selectedBill.paidEntryId == null && activeWallets.isNotEmpty()) {
            BillPaymentSheet(selectedBill, activeWallets, dismiss, defaultWalletId = activeDefaultWalletId) { walletId, amount, day, timeMinutes, release ->
                model.markBillPaid(selectedBill, walletId, amount, day, timeMinutes) { ok -> release(); notify(ok, "Đã ghi thanh toán") }
            }
        }
        "billDelete" -> if (selectedBill != null) {
            var busy by remember { mutableStateOf(false) }
            FinanceSheet(onDismissRequest = { dialog = "billEditor" }, allowDismiss = !busy, title = { Text("Xóa hóa đơn này?") },
                text = { Text(if (selectedBill.repeat == BillRepeat.ONCE || selectedBill.nextCreated) "Khoản dự kiến sẽ được bỏ khỏi kế hoạch."
                    else "Khoản dự kiến và các kỳ tương lai của lịch lặp này sẽ được bỏ khỏi kế hoạch.") },
                dismissButton = { TextButton(enabled = !busy, onClick = { dialog = "billEditor" }) { Text("Quay lại") } },
                confirmButton = { TextButton(enabled = !busy, onClick = {
                    busy = true
                    model.removeBill(selectedBill) { ok -> busy = false; notify(ok, "Đã xóa hóa đơn") }
                }) { Text("Xóa hóa đơn") } })
        }
        "billUndo" -> selectedBill?.paidEntryId?.let(entriesById::get)?.let { entry ->
            var busy by remember { mutableStateOf(false) }
            FinanceSheet(onDismissRequest = dismiss, allowDismiss = !busy, title = { Text("Hủy thanh toán hóa đơn?") },
                text = { Text("Khoản chi đã ghi sẽ được xóa và số tiền của kỳ này sẽ trở lại danh sách chờ thanh toán.") },
                dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Quay lại") } },
                confirmButton = { TextButton(enabled = !busy, onClick = {
                    busy = true
                    model.remove(entry) { ok -> busy = false; notify(ok, "Đã đưa hóa đơn về trạng thái chờ thanh toán") }
                }) { Text("Hủy thanh toán") } })
        }
        "receivableEditor" -> if (selectedReceivableId == null || (selectedReceivable != null && selectedReceivable.receivedEntryId == null)) {
            ReceivableEditor(selectedReceivable, dismiss, delete = { dialog = "receivableDelete" }) { receivable, release ->
                model.saveReceivable(receivable) { ok -> release(); notify(ok, "Đã lưu khoản chờ thu") }
            }
        }
        "receivableCollect" -> if (selectedReceivable != null && selectedReceivable.receivedEntryId == null && activeWallets.isNotEmpty()) {
            ReceivableCollectionSheet(
                selectedReceivable,
                activeWallets,
                categoryCatalog,
                dismiss,
                defaultWalletId = activeDefaultWalletId
            ) { walletId, amount, day, timeMinutes, category, keepRemainder, release ->
                model.markReceivableCollected(selectedReceivable, walletId, amount, day, timeMinutes, category, keepRemainder) { ok ->
                    release()
                    notify(ok, "Đã cộng tiền vào ví")
                }
            }
        }
        "receivableDelete" -> if (selectedReceivable != null) {
            var busy by remember { mutableStateOf(false) }
            FinanceSheet(
                onDismissRequest = { dialog = "receivableEditor" },
                allowDismiss = !busy,
                title = { Text("Xóa khoản chờ thu này?") },
                text = { Text("Khoản chờ thu sẽ bị xóa khỏi danh sách theo dõi.") },
                dismissButton = { TextButton(enabled = !busy, onClick = { dialog = "receivableEditor" }) { Text("Quay lại") } },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        model.removeReceivable(selectedReceivable) { ok -> busy = false; notify(ok, "Đã xóa khoản chờ thu") }
                    }) { Text("Xóa khoản chờ thu") }
                }
            )
        }
        "receivableUndo" -> selectedReceivable?.receivedEntryId?.let(entriesById::get)?.let { entry ->
            var busy by remember { mutableStateOf(false) }
            FinanceSheet(
                onDismissRequest = dismiss,
                allowDismiss = !busy,
                title = { Text("Hủy ghi nhận đã thu?") },
                text = { Text("Khoản thu đã cộng vào ví sẽ được xóa và khoản này sẽ trở lại danh sách chờ thu.") },
                dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Quay lại") } },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        model.remove(entry) { ok -> busy = false; notify(ok, "Đã đưa khoản này về trạng thái chờ thu") }
                    }) { Text("Hủy đã thu") }
                }
            )
        }
        "historyFilter" -> HistoryFilterSheet(historyFilter, ledger.wallets, dismiss, categoryCatalog = categoryCatalog) {
            historyFilter = it
            listState.requestScrollToItem(0)
            dismiss()
        }
        "quickExpense" -> if (activeWallets.isNotEmpty()) QuickExpenseDialog(activeWallets, { dialog = "entry" },
            defaultWalletId = activeDefaultWalletId, categoryCatalog = categoryCatalog) { entries, release ->
            model.saveExpenses(entries) { ok ->
                release()
                if (ok) closeEntry()
                notify(ok, if (entries.size == 1) "Đã lưu khoản chi" else "Đã lưu ${entries.size} khoản chi")
            }
        }
        "entry" -> {
            val entry = entriesById[selectedId]
            val pendingPrefill = selectedPending?.let { pending ->
                Entry(
                    type = pending.type,
                    amount = pending.amount,
                    walletId = activeDefaultWalletId ?: activeWallets.firstOrNull()?.id ?: 0L,
                    category = pending.category,
                    note = pending.note,
                    day = pending.day,
                    timeMinutes = pending.timeMinutes
                )
            }
            val availableWallets = activeWallets + archivedWallets.filter { it.id == entry?.walletId || it.id == entry?.targetId }
            if (availableWallets.isNotEmpty() && (selectedId == null || entry != null)) {
                when (val receipt = receiptImport) {
                    is ReceiptImport.Issue -> FinanceSheet(onDismissRequest = model::clearReceipt, title = { Text("Chưa đọc được ảnh") },
                        text = { Text(receipt.message) },
                        dismissButton = { TextButton(onClick = model::clearReceipt) { Text("Quay lại") } },
                        confirmButton = { Button(onClick = { model.clearReceipt(); pickReceipt() }) { Text("Chọn ảnh khác") } })
                    is ReceiptImport.Ready -> EntryDialog(activeWallets, null, model::clearReceipt, receipt = receipt.draft,
                        receiptTimeMinutes = receipt.timeMinutes, receiptType = receipt.suggestedType,
                        defaultWalletId = activeDefaultWalletId, categoryCatalog = categoryCatalog,
                        save = { value, release ->
                            model.save(value) { ok ->
                                release()
                                if (ok) closeEntry()
                                notify(ok, "Đã lưu giao dịch từ ảnh")
                            }
                        }, delete = {})
                    ReceiptImport.Idle, ReceiptImport.Reading -> when (val result = qrImport) {
                        is VietQrImport.Issue -> FinanceSheet(onDismissRequest = model::clearVietQr, title = { Text("Chưa nhập được VietQR") },
                            text = { Text(result.message) }, dismissButton = { TextButton(onClick = model::clearVietQr) { Text("Quay lại") } },
                            confirmButton = { Button(onClick = { model.clearVietQr(); pickVietQr() }) { Text("Chọn ảnh khác") } })
                        is VietQrImport.Ready -> EntryDialog(activeWallets, null, model::clearVietQr, qr = result.qr,
                            defaultWalletId = activeDefaultWalletId, categoryCatalog = categoryCatalog,
                            save = { value, release ->
                                model.save(value) { ok ->
                                    release()
                                    if (ok) closeEntry()
                                    notify(ok, "Đã lưu khoản chi từ VietQR")
                                }
                            }, delete = {})
                        VietQrImport.Idle, VietQrImport.Reading -> draftState.SaveableStateProvider(draftKey) {
                            val readingQr = result == VietQrImport.Reading
                            val readingReceipt = receipt == ReceiptImport.Reading
                            val inputOptions: (@Composable () -> Unit)? = if (entry == null && pendingPrefill == null) ({
                                EntryInputActions({ dialog = "quickExpense" }, pickVietQr, pickReceipt, readingQr, readingReceipt)
                            }) else null
                            EntryDialog(availableWallets, entry, ::closeEntry, inputOptions = inputOptions, reading = readingQr || readingReceipt,
                                billPayment = entry != null && paidBills.any { it.paidEntryId == entry.id },
                                receivableCollection = entry != null && collectedReceivables.any { it.receivedEntryId == entry.id },
                                defaultWalletId = activeDefaultWalletId, categoryCatalog = categoryCatalog,
                                prefill = pendingPrefill,
                                save = { value, release ->
                                    val pendingId = selectedPendingId
                                    model.save(value) { ok ->
                                        release()
                                        if (ok) {
                                            pendingId?.let(model::dismissPendingTransaction)
                                            closeEntry()
                                        }
                                        notify(ok, "Đã lưu giao dịch")
                                    }
                                }, delete = { dialog = "delete" })
                        }
                    }
                }
            }
        }
        "supportedBanks" -> SupportedBanksSheet(dismiss)
        "delete" -> ledger.entries.find { it.id == selectedId }?.let { entry ->
            val deleteMessage = when {
                paidBills.any { it.paidEntryId == entry.id } ->
                    "Số dư sẽ được cập nhật và hóa đơn liên quan sẽ trở lại trạng thái chờ thanh toán."
                collectedReceivables.any { it.receivedEntryId == entry.id } ->
                    "Số dư sẽ được cập nhật và khoản chờ thu liên quan sẽ trở lại trạng thái chờ thu."
                else -> "Số dư các ví liên quan sẽ được cập nhật."
            }
            FinanceSheet(onDismissRequest = { dialog = "entry" }, title = { Text("Xóa giao dịch này?") },
                text = { Text(deleteMessage) },
                confirmButton = {
                    var busy by remember { mutableStateOf(false) }
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        model.remove(entry) { ok -> busy = false; if (ok) closeEntry(); notify(ok, "Đã xóa giao dịch") }
                    }) { Text("Xóa giao dịch") }
                }, dismissButton = { TextButton(onClick = { dialog = "entry" }) { Text("Quay lại") } })
        }
    }
}

@Composable
private fun EntryInputActions(speak: () -> Unit, pickVietQr: () -> Unit, pickReceipt: () -> Unit, readingQr: Boolean, readingReceipt: Boolean) {
    val enabled = !readingQr && !readingReceipt
    val qrLabel = if (readingQr) "Đang đọc mã VietQR…" else "Quét VietQR từ ảnh"
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (LocalDensity.current.fontScale > 1.3f) {
            QuickAction("Nói hoặc gõ khoản chi", R.drawable.ic_mic_outline, speak, enabled, Modifier.fillMaxWidth())
            QuickAction(qrLabel, R.drawable.ic_scan_outline, pickVietQr, enabled, Modifier.fillMaxWidth())
        } else Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            QuickAction("Nói hoặc gõ khoản chi", R.drawable.ic_mic_outline, speak, enabled, Modifier.weight(1f))
            QuickAction(qrLabel, R.drawable.ic_scan_outline, pickVietQr, enabled, Modifier.weight(1f))
        }
        QuickAction(if (readingReceipt) "Đang đọc chữ trong ảnh…" else "Đọc ảnh hóa đơn hoặc chuyển khoản",
            R.drawable.ic_scan_outline, pickReceipt, enabled, Modifier.fillMaxWidth())
    }
}

@Composable
private fun QuickAction(label: String, icon: Int, action: () -> Unit, enabled: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.mediumDp.dp)
    Surface(onClick = action, enabled = enabled, modifier = modifier.heightIn(min = 60.dp),
        color = colors.surface.copy(alpha = if (LocalFinanceDark.current) .92f else .87f),
        shape = shape, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(29.dp).background(colors.primaryContainer, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, Modifier.size(17.dp), tint = colors.onPrimaryContainer)
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryFilterBar(filter: HistoryFilter, wallets: List<Wallet>, open: () -> Unit, reset: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FinanceSecondaryButton("Bộ lọc", open)
            if (filter.isActive) {
                Box(Modifier.align(Alignment.CenterVertically)) {
                    TextButton(onClick = reset) { Text("Bỏ lọc") }
                }
            }
        }
        if (filter.isActive) {
            val labels = listOfNotNull(
                wallets.find { it.id == filter.walletId }?.name, filter.type?.label, filter.category,
                filter.firstDay?.let { "Từ ${dateText(it)}" }, filter.lastDay?.let { "Đến ${dateText(it)}" }
            )
            if (labels.isNotEmpty()) Text(labels.joinToString(" · "), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FloatingNavigation(page: Page, hasUpdate: Boolean, navigate: (Page) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalFinanceDark.current
    val tabs = listOf(Page.HOME to "Tổng quan", Page.HISTORY to "Lịch sử", Page.WALLETS to "Ví", Page.SETTINGS to "Cài đặt")
    val barRadius = (LocalFinanceAppearance.current.corners.largeDp + 4).dp
    val itemRadius = (LocalFinanceAppearance.current.corners.mediumDp + 3).dp
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 15.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 510.dp).fillMaxWidth(), color = colors.surface.copy(alpha = if (dark) .96f else .94f),
            shape = RoundedCornerShape(barRadius), shadowElevation = 10.dp,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = if (dark) .92f else .85f))) {
            Row(Modifier.fillMaxWidth().padding(5.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { (screen, label) ->
                    val selected = page == screen || ((page == Page.BILLS || page == Page.RECEIVABLES) && screen == Page.HOME)
                    val tone = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                    Column(Modifier.weight(1f).heightIn(min = 58.dp).clip(RoundedCornerShape(itemRadius))
                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                        .selectable(selected, role = Role.Tab, onClick = { navigate(screen) }).padding(horizontal = 3.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
                        when (screen) {
                            Page.HOME, Page.BILLS, Page.RECEIVABLES -> Icon(Icons.Default.Home, null, Modifier.size(20.dp), tint = tone)
                            Page.HISTORY -> Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(20.dp), tint = tone)
                            Page.WALLETS -> Icon(painterResource(R.drawable.ic_wallet_outline), null, Modifier.size(20.dp), tint = tone)
                            Page.SETTINGS -> Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Settings, null, Modifier.size(20.dp), tint = tone)
                                if (hasUpdate) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-2).dp)
                                            .size(7.dp)
                                            .background(colors.error, CircleShape)
                                    )
                                }
                            }
                        }
                        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = tone,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(title: String, subtitle: String, icon: ImageVector? = null) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        icon?.let { FinanceSymbol(it, colors.surface.copy(alpha = .85f), colors.primary) }
    }
}

@Composable
private fun PrimaryAction(label: String, action: () -> Unit) {
    val shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.mediumDp.dp)
    Button(onClick = action, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = shape,
        contentPadding = PaddingValues(12.dp), elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp)) {
        Box(Modifier.size(29.dp).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = .19f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Add, null, Modifier.size(19.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Overview(ledger: Ledger, plan: BalancePlan, bills: List<Bill>, today: LocalDate,
                     hideBalances: Boolean, pendingReceivablesTotal: Long = 0L,
                     toggleHide: () -> Unit, edit: () -> Unit) {
    val summary = ledger.spendingSummary(plan, today, bills)
    val selectedPayday = plan.payday
    val hero = LocalFinanceHero.current
    val corners = LocalFinanceAppearance.current.corners
    val faint = hero.faint
    Surface(shape = RoundedCornerShape((corners.largeDp + 2).dp), shadowElevation = 7.dp, color = hero.start, contentColor = Color.White) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(hero.start, hero.mid, hero.end)))) {
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(size.width * .96f, size.height * .03f)
                drawCircle(Brush.radialGradient(listOf(hero.glow.copy(alpha = .40f), Color.Transparent), center, size.width * .66f),
                    radius = size.width * .66f, center = center)
                val line = 1.dp.toPx()
                drawCircle(Color.White.copy(alpha = .15f), size.width * .30f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
                drawCircle(Color.White.copy(alpha = .11f), size.width * .38f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(Modifier.size(26.dp).background(Color.White.copy(alpha = .17f), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_wallet_outline), null, Modifier.size(15.dp), tint = Color.White)
                    }
                    Text(
                        summary.kind.title,
                        Modifier.weight(1f).testTag("balance-title"),
                        style = MaterialTheme.typography.labelLarge,
                        color = faint,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(onClick = toggleHide, modifier = Modifier.heightIn(min = 38.dp).testTag("toggle-hide-wallet-balances"),
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White.copy(alpha = .14f), contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(if (hideBalances) "Hiện số dư" else "Ẩn số dư", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(onClick = edit, modifier = Modifier.heightIn(min = 38.dp), shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White.copy(alpha = .17f), contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(when {
                            summary.paydayExpired -> "Đổi kỳ lương"
                            summary.kind == SpendingKind.TOTAL -> "Lập kế hoạch"
                            else -> "Sửa kế hoạch"
                        }, style = MaterialTheme.typography.labelMedium)
                    }
                }
                val amountText = displayMoney(summary.amount, hideBalances)
                Text(amountText, Modifier.testTag("available-balance"),
                    style = if (amountText.length > 14) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displaySmall)
                if (selectedPayday != null) {
                    Text(if (summary.paydayExpired) "Kỳ lương ${dateText(selectedPayday)} đã qua" else "Đến ngày ${dateText(selectedPayday)}",
                        style = MaterialTheme.typography.bodyMedium, color = faint)
                }
                if (summary.kind != SpendingKind.TOTAL) {
                    HorizontalDivider(Modifier.padding(vertical = 1.dp), color = Color.White.copy(alpha = .22f))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroMetric("Số dư", displayMoney(ledger.total, hideBalances), faint)
                        HeroMetric("Để dành", displayMoney(plan.reserve, hideBalances), faint)
                        if (summary.heldBills > 0) HeroMetric("Hóa đơn", displayMoney(summary.heldBills, hideBalances), faint)
                        if (pendingReceivablesTotal > 0L) HeroMetric("Chờ thu", "+" + displayMoney(pendingReceivablesTotal, hideBalances), faint)
                    }
                    Text(when {
                        summary.kind == SpendingKind.SHORTFALL -> "Số tiền cần thêm để đủ các khoản cần giữ."
                        summary.heldBills > 0 -> "Số dư trừ hóa đơn và tiền để dành."
                        else -> "Số dư trừ khoản để dành."
                    },
                        style = MaterialTheme.typography.bodyMedium, color = faint)
                } else {
                    Text(
                        if (pendingReceivablesTotal > 0L) {
                            "Số tiền trong tất cả ví · Đang chờ thu ${displayMoney(pendingReceivablesTotal, hideBalances)}"
                        } else {
                            "Số tiền trong tất cả ví"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = faint
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String, faint: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = faint)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun MonthlyTotals(ledger: Ledger, today: LocalDate, hideSpending: Boolean, toggleHideSpending: () -> Unit) {
    val income = ledger.monthTotal(EntryType.INCOME, today)
    val expense = ledger.monthTotal(EntryType.EXPENSE, today)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Thu chi tháng ${today.monthValue}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(
                onClick = toggleHideSpending,
                modifier = Modifier.testTag("toggle-hide-spending"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(if (hideSpending) "Hiện thu chi" else "Ẩn thu chi", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (LocalDensity.current.fontScale > 1.3f) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TotalTile("Thu tháng này", income, true)
            TotalTile("Chi tháng này", expense, false)
        } else Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            TotalTile("Thu tháng này", income, true, Modifier.weight(1f))
            TotalTile("Chi tháng này", expense, false, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TotalTile(label: String, amount: Long, income: Boolean, modifier: Modifier = Modifier) {
    val tone = entrySemanticColors(if (income) EntryType.INCOME else EntryType.EXPENSE)
    FinanceCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(25.dp).background(tone.container, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(if (income) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, Modifier.size(17.dp), tone.content)
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(displayMoney(amount, LocalPrivacy.current.hideSpendingAmounts), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = tone.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String?, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        action?.let {
            TextButton(onClick = onClick) {
                Text(it, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun EmptyCard(title: String, detail: String) {
    SettingsPanel(Icons.AutoMirrored.Filled.List, title, detail) {}
}

@Composable
internal fun SettingsPanel(icon: ImageVector, title: String, detail: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    FinanceCard {
        Column(Modifier.fillMaxWidth().padding(if (compact) 12.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
                FinanceSymbol(icon, colors.primaryContainer, colors.onPrimaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

@Composable
private fun EntryRow(entry: Entry, wallets: List<Wallet>, edit: () -> Unit) {
    val source = wallets.find { it.id == entry.walletId }?.name.orEmpty()
    val target = wallets.find { it.id == entry.targetId }?.name.orEmpty()
    val signed = when (entry.type) {
        EntryType.EXPENSE -> "−"
        EntryType.INCOME -> "+"
        EntryType.TRANSFER -> ""
        EntryType.ADJUSTMENT -> if (entry.amount < 0) "−" else "+"
    }
    val hidden = LocalPrivacy.current.hideSpendingAmounts
    val formattedAmount = if (hidden) "•••••• ₫" else signed + money(kotlin.math.abs(entry.amount))
    val walletPart = when (entry.type) {
        EntryType.TRANSFER -> "$source → $target"
        else -> source
    }
    val colors = MaterialTheme.colorScheme
    val tone = entrySemanticColors(entry.type, entry.amount)
    val symbol = when (entry.type) {
        EntryType.INCOME -> Icons.Default.KeyboardArrowUp
        EntryType.EXPENSE -> Icons.Default.KeyboardArrowDown
        EntryType.TRANSFER -> Icons.AutoMirrored.Filled.KeyboardArrowRight
        EntryType.ADJUSTMENT -> if (entry.amount < 0) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp
    }
    val title = entry.note.ifEmpty { entry.category.ifEmpty { entry.type.label } }
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val timeAndDate = dateTimeText(entry.day, entry.effectiveTimeMinutes())
    FinanceCard {
        Row(Modifier.fillMaxWidth().clickable(
            onClickLabel = if (entry.type == EntryType.ADJUSTMENT) "Xem điều chỉnh" else "Sửa giao dịch", onClick = edit
        ).padding(if (compact) 9.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FinanceSymbol(symbol, tone.container, tone.content)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (LocalDensity.current.fontScale > 1.3f) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        formattedAmount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tone.accent,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "${entry.type.label}${if (walletPart.isNotEmpty()) " · $walletPart" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tone.content,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        timeAndDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            formattedAmount,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tone.accent,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            entry.type.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tone.content,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (walletPart.isNotEmpty()) {
                            Text(
                                " · $walletPart",
                                Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            " · $timeAndDate",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
