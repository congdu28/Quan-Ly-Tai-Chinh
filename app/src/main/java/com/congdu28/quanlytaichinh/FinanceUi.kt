package com.congdu28.quanlytaichinh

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
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

fun money(amount: Long): String = "${NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount)} ₫"
fun dateText(day: Long): String = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

private enum class Page { HOME, HISTORY, WALLETS, SETTINGS }

@Composable
internal fun FinanceApp(model: FinanceModel, locked: Boolean, authMessage: String?, unlock: () -> Unit,
                        toggleLock: () -> Unit, pickVietQr: () -> Unit, updates: UpdateModel, openUpdates: Boolean,
                        consumeOpenUpdates: () -> Unit, notificationsEnabled: Boolean, enableNotifications: () -> Unit,
                        installUpdate: () -> Unit) {
    val workspaceState = rememberSaveableStateHolder()
    if (locked) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            FinanceBackdrop()
            Box(Modifier.safeDrawingPadding().padding(22.dp).widthIn(max = 440.dp).fillMaxWidth()) {
                FinanceCard {
                    Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(15.dp)) {
                        FinanceSymbol(Icons.Default.Lock, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Ứng dụng đã khóa", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        Text("Xác thực bằng phương thức đã thiết lập trên điện thoại.", textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = unlock, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) { Text("Mở khóa") }
                        authMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
                    }
                }
            }
        }
        return
    }
    workspaceState.SaveableStateProvider("finance-workspace") {
        FinanceWorkspace(model, authMessage, toggleLock, pickVietQr, updates, openUpdates, consumeOpenUpdates,
            notificationsEnabled, enableNotifications, installUpdate)
    }
}

@Composable
private fun FinanceWorkspace(model: FinanceModel, authMessage: String?, toggleLock: () -> Unit, pickVietQr: () -> Unit,
                             updates: UpdateModel, openUpdates: Boolean, consumeOpenUpdates: () -> Unit,
                             notificationsEnabled: Boolean, enableNotifications: () -> Unit, installUpdate: () -> Unit) {
    val ledger by model.ledger.collectAsStateWithLifecycle()
    val plan by model.plan.collectAsStateWithLifecycle()
    val lockEnabled by model.lockEnabled.collectAsStateWithLifecycle()
    val qrImport by model.vietQrImport.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var historyFilter by rememberSaveable { mutableStateOf(HistoryFilter()) }
    val historyEntries = remember(ledger.entries, historyFilter) {
        if (historyFilter.isActive) ledger.entries.filter(historyFilter::matches) else ledger.entries
    }
    val draftState = rememberSaveableStateHolder()
    val draftKey = selectedId ?: "new-entry"
    val listState = rememberLazyListState()
    fun closeEntry() {
        draftState.removeState(draftKey)
        model.clearVietQr()
        dialog = null
        selectedId = null
    }
    LaunchedEffect(openUpdates) {
        if (openUpdates) {
            closeEntry()
            page = Page.SETTINGS
            listState.scrollToItem(0)
            consumeOpenUpdates()
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun notify(ok: Boolean, message: String) {
        if (ok) dialog = null
        scope.launch { snackbar.showSnackbar(if (ok) message else "Lưu chưa thành công. Hãy thử lại.") }
    }
    fun addEntry() {
        draftState.removeState("new-entry")
        model.clearVietQr()
        selectedId = null
        dialog = if (ledger.wallets.isEmpty()) "firstWallet" else "entry"
    }
    fun edit(entry: Entry) {
        draftState.removeState(entry.id)
        model.clearVietQr()
        selectedId = entry.id
        dialog = "entry"
    }
    fun open(pageToOpen: Page) {
        if (page != pageToOpen) {
            page = pageToOpen
            listState.requestScrollToItem(0)
        }
    }

    Box(Modifier.fillMaxSize()) {
        FinanceBackdrop()
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = { FloatingNavigation(page, ::open) }
        ) { insets ->
            val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
            Box(Modifier.fillMaxSize().padding(start = insets.calculateStartPadding(direction),
                end = insets.calculateEndPadding(direction), top = insets.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().testTag("finance-page"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 15.dp, bottom = insets.calculateBottomPadding() + 14.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    when (page) {
                        Page.HOME -> {
                            item { Heading("Tổng quan", "Tháng ${LocalDate.now().monthValue} · ${LocalDate.now().year}", Icons.Default.DateRange) }
                            item { Overview(ledger, plan) { dialog = "plan" } }
                            item { PrimaryAction(if (ledger.wallets.isEmpty()) "Tạo ví đầu tiên" else "Ghi giao dịch", ::addEntry) }
                            item { MonthlyTotals(ledger) }
                            item { SectionTitle("Giao dịch gần đây", if (ledger.entries.isEmpty()) null else "Xem tất cả") { open(Page.HISTORY) } }
                            if (ledger.entries.isEmpty()) item { EmptyCard("Chưa có giao dịch", "Ghi một khoản thu hoặc chi để bắt đầu theo dõi.") }
                            items(ledger.entries.take(4), key = { it.id }) { entry -> EntryRow(entry, ledger.wallets) { edit(entry) } }
                        }
                        Page.HISTORY -> {
                            item {
                                val count = if (historyFilter.isActive) "${historyEntries.size}/${ledger.entries.size}" else "${ledger.entries.size}"
                                Heading("Lịch sử", "$count giao dịch", Icons.AutoMirrored.Filled.List)
                            }
                            item { PrimaryAction(if (ledger.wallets.isEmpty()) "Tạo ví đầu tiên" else "Ghi giao dịch", ::addEntry) }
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
                            item { Heading("Ví của bạn", "Tổng số dư ${money(ledger.total)}") }
                            item { PrimaryAction("Thêm ví") { dialog = "wallet" } }
                            if (ledger.wallets.isEmpty()) item { EmptyCard("Chưa có ví", "Tạo ví Tiền mặt hoặc Ngân hàng và nhập số dư hiện tại.") }
                            items(ledger.wallets, key = { it.id }) { wallet ->
                                FinanceCard {
                                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        FinanceSymbol(R.drawable.ic_wallet_outline, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(wallet.name, style = MaterialTheme.typography.titleMedium)
                                            Text(money(ledger.balances.getValue(wallet.id)), style = MaterialTheme.typography.titleLarge)
                                        }
                                    }
                                }
                            }
                        }
                        Page.SETTINGS -> {
                            item { Heading("Cài đặt", "Bảo mật, cập nhật và kế hoạch", Icons.Default.Settings) }
                            item { UpdateSettingsCard(updates, notificationsEnabled, enableNotifications, installUpdate) }
                            item {
                                SettingsPanel(Icons.Default.Lock, "Khóa khi rời ứng dụng", "Mở lại bằng sinh trắc học hoặc mã khóa Android.") {
                                    FinanceSecondaryButton(if (lockEnabled) "Tắt khóa" else "Bật khóa", toggleLock)
                                    authMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                                }
                            }
                            item {
                                SettingsPanel(Icons.Default.DateRange, "Kỳ lương và khoản để dành",
                                    "${plan.payday?.let(::dateText) ?: "Chưa chọn ngày"} · ${money(plan.reserve)}") {
                                    FinanceSecondaryButton("Chỉnh sửa", { dialog = "plan" })
                                }
                            }
                        }
                    }
                }
            }
        }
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
        "plan" -> PlanDialog(plan, dismiss) { model.updatePlan(it); notify(true, "Đã cập nhật kế hoạch") }
        "historyFilter" -> HistoryFilterSheet(historyFilter, ledger.wallets, dismiss) {
            historyFilter = it
            listState.requestScrollToItem(0)
            dismiss()
        }
        "quickExpense" -> if (ledger.wallets.isNotEmpty()) QuickExpenseDialog(ledger.wallets, { dialog = "entry" }) { entries, release ->
            model.saveExpenses(entries) { ok ->
                release()
                if (ok) closeEntry()
                notify(ok, if (entries.size == 1) "Đã lưu khoản chi" else "Đã lưu ${entries.size} khoản chi")
            }
        }
        "entry" -> {
            val entry = ledger.entries.find { it.id == selectedId }
            if (ledger.wallets.isNotEmpty() && (selectedId == null || entry != null)) {
                when (val result = qrImport) {
                    is VietQrImport.Issue -> FinanceSheet(onDismissRequest = model::clearVietQr, title = { Text("Chưa nhập được VietQR") },
                        text = { Text(result.message) }, dismissButton = { TextButton(onClick = model::clearVietQr) { Text("Quay lại") } },
                        confirmButton = { Button(onClick = { model.clearVietQr(); pickVietQr() }) { Text("Chọn ảnh khác") } })
                    is VietQrImport.Ready -> EntryDialog(ledger.wallets, null, model::clearVietQr, qr = result.qr,
                        save = { value, release ->
                            model.save(value) { ok ->
                                release()
                                if (ok) closeEntry()
                                notify(ok, "Đã lưu khoản chi từ VietQR")
                            }
                        }, delete = {})
                    VietQrImport.Idle, VietQrImport.Reading -> draftState.SaveableStateProvider(draftKey) {
                        val reading = result == VietQrImport.Reading
                        val inputOptions: (@Composable () -> Unit)? = if (entry == null) ({
                            EntryInputActions({ dialog = "quickExpense" }, pickVietQr, reading)
                        }) else null
                        EntryDialog(ledger.wallets, entry, ::closeEntry, inputOptions = inputOptions, reading = reading,
                            save = { value, release ->
                                model.save(value) { ok ->
                                    release()
                                    if (ok) closeEntry()
                                    notify(ok, "Đã lưu giao dịch")
                                }
                            }, delete = { dialog = "delete" })
                    }
                }
            }
        }
        "delete" -> ledger.entries.find { it.id == selectedId }?.let { entry ->
            FinanceSheet(onDismissRequest = { dialog = "entry" }, title = { Text("Xóa giao dịch này?") },
                text = { Text("Số dư các ví liên quan sẽ được cập nhật.") },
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
private fun EntryInputActions(speak: () -> Unit, pickVietQr: () -> Unit, reading: Boolean) {
    if (LocalDensity.current.fontScale > 1.3f) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickAction("Nói hoặc gõ khoản chi", R.drawable.ic_mic_outline, speak, !reading, Modifier.fillMaxWidth())
        QuickAction(if (reading) "Đang đọc mã VietQR…" else "Quét VietQR từ ảnh", R.drawable.ic_scan_outline, pickVietQr, !reading, Modifier.fillMaxWidth())
    } else Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        QuickAction("Nói hoặc gõ khoản chi", R.drawable.ic_mic_outline, speak, !reading, Modifier.weight(1f))
        QuickAction(if (reading) "Đang đọc mã VietQR…" else "Quét VietQR từ ảnh", R.drawable.ic_scan_outline, pickVietQr, !reading, Modifier.weight(1f))
    }
}

@Composable
private fun QuickAction(label: String, icon: Int, action: () -> Unit, enabled: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = action, enabled = enabled, modifier = modifier.heightIn(min = 60.dp),
        color = colors.surface.copy(alpha = if (LocalFinanceDark.current) .92f else .87f),
        shape = RoundedCornerShape(19.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(29.dp).background(colors.primaryContainer, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, Modifier.size(17.dp), tint = colors.onPrimaryContainer)
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (enabled) colors.onSurface else colors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryFilterBar(filter: HistoryFilter, wallets: List<Wallet>, open: () -> Unit, reset: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FinanceSecondaryButton("Bộ lọc", open)
            if (filter.isActive) TextButton(onClick = reset) { Text("Bỏ lọc") }
        }
        if (filter.isActive) {
            val labels = listOfNotNull(
                wallets.find { it.id == filter.walletId }?.name, filter.type?.label,
                filter.firstDay?.let { "Từ ${dateText(it)}" }, filter.lastDay?.let { "Đến ${dateText(it)}" }
            )
            Text(labels.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FloatingNavigation(page: Page, navigate: (Page) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tabs = listOf(Page.HOME to "Tổng quan", Page.HISTORY to "Lịch sử", Page.WALLETS to "Ví", Page.SETTINGS to "Cài đặt")
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 15.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 510.dp).fillMaxWidth(), color = colors.surface.copy(alpha = if (LocalFinanceDark.current) .94f else .90f),
            shape = RoundedCornerShape(27.dp), shadowElevation = 10.dp,
            border = BorderStroke(1.dp, if (LocalFinanceDark.current) colors.outlineVariant else Color.White)) {
            Row(Modifier.fillMaxWidth().padding(5.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { (screen, label) ->
                    val selected = page == screen
                    val tone = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                    Column(Modifier.weight(1f).heightIn(min = 58.dp).clip(RoundedCornerShape(21.dp))
                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                        .selectable(selected, role = Role.Tab, onClick = { navigate(screen) }).padding(horizontal = 3.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
                        when (screen) {
                            Page.HOME -> Icon(Icons.Default.Home, null, Modifier.size(20.dp), tint = tone)
                            Page.HISTORY -> Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(20.dp), tint = tone)
                            Page.WALLETS -> Icon(painterResource(R.drawable.ic_wallet_outline), null, Modifier.size(20.dp), tint = tone)
                            Page.SETTINGS -> Icon(Icons.Default.Settings, null, Modifier.size(20.dp), tint = tone)
                        }
                        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = tone,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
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
    Button(onClick = action, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(19.dp),
        contentPadding = PaddingValues(12.dp), elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp)) {
        Box(Modifier.size(29.dp).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = .19f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Add, null, Modifier.size(19.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Overview(ledger: Ledger, plan: BalancePlan, edit: () -> Unit) {
    val summary = ledger.spendingSummary(plan, LocalDate.now())
    val selectedPayday = plan.payday
    val faint = Color(0xFFE1E8FF)
    Surface(shape = RoundedCornerShape(28.dp), shadowElevation = 7.dp, color = Color(0xFF1B2756), contentColor = Color.White) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF18244C), Color(0xFF2B367B), Color(0xFF4146A5))))) {
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(size.width * .96f, size.height * .03f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFF86A9FF).copy(alpha = .40f), Color.Transparent), center, size.width * .66f),
                    radius = size.width * .66f, center = center)
                val line = 1.dp.toPx()
                drawCircle(Color.White.copy(alpha = .15f), size.width * .30f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
                drawCircle(Color.White.copy(alpha = .11f), size.width * .38f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.weight(1f).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.size(26.dp).background(Color.White.copy(alpha = .17f), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_wallet_outline), null, Modifier.size(15.dp), tint = Color.White)
                        }
                        Text(summary.kind.title, Modifier.testTag("balance-title"), style = MaterialTheme.typography.labelLarge, color = faint)
                    }
                    FilledTonalButton(onClick = edit, modifier = Modifier.heightIn(min = 48.dp), shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White.copy(alpha = .17f), contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(when {
                            summary.paydayExpired -> "Đổi kỳ lương"
                            summary.kind == SpendingKind.TOTAL -> "Lập kế hoạch"
                            else -> "Sửa kế hoạch"
                        })
                    }
                }
                val amountText = money(summary.amount)
                Text(amountText, Modifier.testTag("available-balance"),
                    style = if (amountText.length > 14) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displaySmall)
                if (selectedPayday != null) {
                    Text(if (summary.paydayExpired) "Kỳ lương ${dateText(selectedPayday)} đã qua" else "Đến ngày ${dateText(selectedPayday)}",
                        style = MaterialTheme.typography.bodyMedium, color = faint)
                }
                if (summary.kind != SpendingKind.TOTAL) {
                    HorizontalDivider(Modifier.padding(vertical = 1.dp), color = Color.White.copy(alpha = .22f))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroMetric("Số dư", money(ledger.total), faint)
                        HeroMetric("Để dành", money(plan.reserve), faint)
                    }
                    Text(if (summary.kind == SpendingKind.SHORTFALL) "Số tiền cần thêm để đủ khoản để dành." else "Số dư trừ khoản để dành.",
                        style = MaterialTheme.typography.bodyMedium, color = faint)
                } else {
                    Text("Số tiền trong tất cả ví", style = MaterialTheme.typography.bodyMedium, color = faint)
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
private fun MonthlyTotals(ledger: Ledger) {
    val today = LocalDate.now()
    val income = ledger.monthTotal(EntryType.INCOME, today)
    val expense = ledger.monthTotal(EntryType.EXPENSE, today)
    if (LocalDensity.current.fontScale > 1.3f) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TotalTile("Thu tháng này", income, true)
        TotalTile("Chi tháng này", expense, false)
    } else Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        TotalTile("Thu tháng này", income, true, Modifier.weight(1f))
        TotalTile("Chi tháng này", expense, false, Modifier.weight(1f))
    }
}

@Composable
private fun TotalTile(label: String, amount: Long, income: Boolean, modifier: Modifier = Modifier) {
    val dark = LocalFinanceDark.current
    val background = if (income) (if (dark) Color(0xFF25483F) else Color(0xFFE2F5EB)) else (if (dark) Color(0xFF503339) else Color(0xFFFFEDEA))
    val highlight = if (income) (if (dark) Color(0xFFB3F3D7) else Color(0xFF116049)) else (if (dark) Color(0xFFFFC0B8) else Color(0xFF923E35))
    FinanceCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(25.dp).background(background, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(if (income) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, Modifier.size(17.dp), highlight)
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(money(amount), style = MaterialTheme.typography.titleMedium, color = highlight)
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String?, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        action?.let { TextButton(onClick = onClick) { Text(it) } }
    }
}

@Composable
private fun EmptyCard(title: String, detail: String) {
    SettingsPanel(Icons.AutoMirrored.Filled.List, title, detail) {}
}

@Composable
internal fun SettingsPanel(icon: ImageVector, title: String, detail: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    FinanceCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    val signed = when (entry.type) { EntryType.EXPENSE -> "−"; EntryType.INCOME -> "+"; EntryType.TRANSFER -> "" }
    val detail = when (entry.type) {
        EntryType.TRANSFER -> "$source → $target"
        else -> "${entry.type.label} · $source"
    }
    val colors = MaterialTheme.colorScheme
    val dark = LocalFinanceDark.current
    val positive = if (dark) Color(0xFFB3F3D7) else Color(0xFF116049)
    val amountTint = if (entry.type == EntryType.INCOME) positive else colors.onSurface
    val symbol = when (entry.type) {
        EntryType.INCOME -> Icons.Default.KeyboardArrowUp
        EntryType.EXPENSE -> Icons.Default.KeyboardArrowDown
        EntryType.TRANSFER -> Icons.AutoMirrored.Filled.KeyboardArrowRight
    }
    val title = entry.note.ifEmpty { entry.category.ifEmpty { entry.type.label } }
    FinanceCard {
        Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Sửa giao dịch", onClick = edit).padding(13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FinanceSymbol(symbol, colors.secondaryContainer, colors.onSecondaryContainer)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (LocalDensity.current.fontScale > 1.3f) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text("$signed${money(entry.amount)}", style = MaterialTheme.typography.titleMedium, color = amountTint)
                } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("$signed${money(entry.amount)}", style = MaterialTheme.typography.titleMedium, color = amountTint, textAlign = TextAlign.End)
                }
                Text("$detail · ${dateText(entry.day)}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
        }
    }
}
