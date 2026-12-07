package com.congdu28.quanlytaichinh

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val Pine = Color(0xFF153E33)
private val Ink = Color(0xFF192D26)
private val Paper = Color(0xFFF5F7F2)
private val Mint = Color(0xFFDAEDDF)
private val Gold = Color(0xFFF5E7BD)

fun money(amount: Long): String = "${NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount)} ₫"
fun dateText(day: Long): String = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

@Composable
fun FinanceTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Pine, onPrimary = Color.White, primaryContainer = Mint, onPrimaryContainer = Pine,
        secondaryContainer = Mint, onSecondaryContainer = Pine, background = Paper, onBackground = Ink,
        surface = Color.White, onSurface = Ink, surfaceVariant = Color(0xFFE7EEE8), onSurfaceVariant = Color(0xFF40554B)
    ), content = content)
}

private enum class Page { HOME, HISTORY, WALLETS, SETTINGS }

@Composable
internal fun FinanceApp(model: FinanceModel, locked: Boolean, authMessage: String?, unlock: () -> Unit,
                        toggleLock: () -> Unit, pickVietQr: () -> Unit, updates: UpdateModel, openUpdates: Boolean,
                        consumeOpenUpdates: () -> Unit, notificationsEnabled: Boolean, enableNotifications: () -> Unit,
                        installUpdate: () -> Unit) {
    if (locked) {
        Box(Modifier.fillMaxSize().background(Paper).safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Default.Lock, null, Modifier.size(44.dp), tint = Pine)
                Text("Ứng dụng đã khóa", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Xác thực bằng phương thức đã thiết lập trên điện thoại.")
                Button(onClick = unlock) { Text("Mở khóa") }
                authMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        return
    }
    val ledger by model.ledger.collectAsStateWithLifecycle()
    val plan by model.plan.collectAsStateWithLifecycle()
    val lockEnabled by model.lockEnabled.collectAsStateWithLifecycle()
    val qrImport by model.vietQrImport.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(openUpdates) {
        if (openUpdates) {
            dialog = null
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
        selectedId = null
        dialog = if (ledger.wallets.isEmpty()) "firstWallet" else "entry"
    }
    fun edit(entry: Entry) { selectedId = entry.id; dialog = "entry" }

    Scaffold(
        containerColor = Paper,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf(
                    Triple(Page.HOME, "Tổng quan", Icons.Default.Home),
                    Triple(Page.HISTORY, "Lịch sử", Icons.AutoMirrored.Filled.List),
                    Triple(Page.WALLETS, "Ví", Icons.Default.DateRange),
                    Triple(Page.SETTINGS, "Cài đặt", Icons.Default.Settings)
                ).forEach { (screen, label, icon) ->
                    NavigationBarItem(selected = page == screen, onClick = { page = screen },
                        icon = { Icon(icon, null) }, label = { Text(label) })
                }
            }
        }
    ) { insets ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(insets).testTag("finance-page"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (page) {
                Page.HOME -> {
                    item { Heading("Tổng quan", "Tháng ${LocalDate.now().monthValue} · ${LocalDate.now().year}") }
                    item { Overview(ledger, plan) { dialog = "plan" } }
                    item { PrimaryAction(if (ledger.wallets.isEmpty()) "Tạo ví đầu tiên" else "Ghi giao dịch", ::addEntry) }
                    if (ledger.wallets.isNotEmpty()) item {
                        QuickExpenseActions({ dialog = "quickExpense" }, pickVietQr, qrImport is VietQrImport.Reading)
                    }
                    item { MonthlyTotals(ledger) }
                    item { SectionTitle("Giao dịch gần đây", if (ledger.entries.isEmpty()) null else "Xem tất cả") { page = Page.HISTORY } }
                    if (ledger.entries.isEmpty()) item { EmptyCard("Chưa có giao dịch", "Ghi một khoản thu hoặc chi để bắt đầu theo dõi.") }
                    items(ledger.entries.take(4), key = { it.id }) { entry -> EntryRow(entry, ledger.wallets) { edit(entry) } }
                }
                Page.HISTORY -> {
                    item { Heading("Lịch sử", "${ledger.entries.size} giao dịch") }
                    item { PrimaryAction(if (ledger.wallets.isEmpty()) "Tạo ví đầu tiên" else "Ghi giao dịch", ::addEntry) }
                    if (ledger.wallets.isNotEmpty()) item {
                        QuickExpenseActions({ dialog = "quickExpense" }, pickVietQr, qrImport is VietQrImport.Reading)
                    }
                    if (ledger.entries.isEmpty()) item { EmptyCard("Chưa có giao dịch", "Các khoản đã ghi sẽ xuất hiện ở đây.") }
                    items(ledger.entries, key = { it.id }) { entry -> EntryRow(entry, ledger.wallets) { edit(entry) } }
                }
                Page.WALLETS -> {
                    item { Heading("Ví của bạn", "Tổng số dư ${money(ledger.total)}") }
                    item { PrimaryAction("Thêm ví") { dialog = "wallet" } }
                    if (ledger.wallets.isEmpty()) item { EmptyCard("Chưa có ví", "Tạo ví Tiền mặt hoặc Ngân hàng và nhập số dư hiện tại.") }
                    items(ledger.wallets, key = { it.id }) { wallet ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(wallet.name, fontWeight = FontWeight.SemiBold)
                                Text(money(ledger.balances.getValue(wallet.id)), style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
                Page.SETTINGS -> {
                    item { Heading("Cài đặt", "Bảo mật và kế hoạch chi tiêu") }
                    item { UpdateSettingsCard(updates, notificationsEnabled, enableNotifications, installUpdate) }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                Text("Khóa khi rời ứng dụng", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Mở lại bằng sinh trắc học hoặc mã khóa Android.")
                                OutlinedButton(onClick = toggleLock) { Text(if (lockEnabled) "Tắt khóa" else "Bật khóa") }
                                authMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                Text("Kỳ lương và khoản để dành", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${plan.payday?.let(::dateText) ?: "Chưa chọn ngày"} · ${money(plan.reserve)}")
                                OutlinedButton(onClick = { dialog = "plan" }) { Text("Chỉnh sửa") }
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
        "quickExpense" -> if (ledger.wallets.isNotEmpty()) QuickExpenseDialog(ledger.wallets, dismiss) { entries, release ->
            model.saveExpenses(entries) { ok ->
                release()
                notify(ok, if (entries.size == 1) "Đã lưu khoản chi" else "Đã lưu ${entries.size} khoản chi")
            }
        }
        "entry" -> {
            val entry = ledger.entries.find { it.id == selectedId }
            if (ledger.wallets.isNotEmpty() && (selectedId == null || entry != null)) {
                EntryDialog(ledger.wallets, entry, dismiss, save = { value, release ->
                    model.save(value) { ok -> release(); notify(ok, "Đã lưu giao dịch") }
                }, delete = { dialog = "delete" })
            }
        }
        "delete" -> ledger.entries.find { it.id == selectedId }?.let { entry ->
            AlertDialog(onDismissRequest = { dialog = "entry" }, title = { Text("Xóa giao dịch này?") },
                text = { Text("Số dư các ví liên quan sẽ được cập nhật.") },
                confirmButton = {
                    var busy by remember { mutableStateOf(false) }
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        model.remove(entry) { ok -> busy = false; notify(ok, "Đã xóa giao dịch") }
                    }) { Text("Xóa giao dịch") }
                }, dismissButton = { TextButton(onClick = { dialog = "entry" }) { Text("Quay lại") } })
        }
    }
    val dismissQr = { model.vietQrImport.value = VietQrImport.Idle }
    if (dialog == null) when (val result = qrImport) {
        is VietQrImport.Issue -> AlertDialog(onDismissRequest = dismissQr, title = { Text("Chưa nhập được VietQR") },
            text = { Text(result.message) }, dismissButton = { TextButton(onClick = dismissQr) { Text("Đóng") } },
            confirmButton = { Button(onClick = { dismissQr(); pickVietQr() }) { Text("Chọn ảnh khác") } })
        is VietQrImport.Ready -> if (ledger.wallets.isNotEmpty()) {
            EntryDialog(ledger.wallets, null, dismissQr, qr = result.qr, save = { entry, release ->
                model.save(entry) { ok ->
                    release()
                    if (ok) dismissQr()
                    notify(ok, "Đã lưu khoản chi từ VietQR")
                }
            }, delete = {})
        }
        VietQrImport.Idle, VietQrImport.Reading -> Unit
    }
}

@Composable
private fun QuickExpenseActions(speak: () -> Unit, pickVietQr: () -> Unit, reading: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(onClick = speak, enabled = !reading, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Nói hoặc gõ khoản chi")
        }
        OutlinedButton(onClick = pickVietQr, enabled = !reading, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (reading) "Đang đọc mã VietQR…" else "Quét VietQR từ ảnh")
        }
    }
}

@Composable
private fun Heading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PrimaryAction(label: String, action: () -> Unit) {
    Button(onClick = action, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(16.dp)) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Overview(ledger: Ledger, plan: BalancePlan, edit: () -> Unit) {
    val today = LocalDate.now().toEpochDay()
    val selectedPayday = plan.payday
    Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Pine, contentColor = Color.White)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Có thể chi", style = MaterialTheme.typography.titleMedium, color = Mint)
            Text(money(ledger.available(plan)), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(when {
                selectedPayday == null -> "Chưa đặt ngày nhận lương"
                selectedPayday < today -> "Kỳ lương đã qua · Cập nhật ngày mới"
                else -> "Đến kỳ lương ${dateText(selectedPayday)}"
            }, color = Mint)
            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = Color.White.copy(alpha = .3f))
            Text("Số dư ${money(ledger.total)} · Để dành ${money(plan.reserve)}", color = Mint)
            FilledTonalButton(onClick = edit, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Mint)) {
                Text(if (selectedPayday == null) "Đặt kỳ lương" else "Sửa kế hoạch")
            }
        }
    }
}

@Composable
private fun MonthlyTotals(ledger: Ledger) {
    val today = LocalDate.now()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TotalTile("Thu tháng này", ledger.monthTotal(EntryType.INCOME, today), Mint, Modifier.weight(1f))
        TotalTile("Chi tháng này", ledger.monthTotal(EntryType.EXPENSE, today), Gold, Modifier.weight(1f))
    }
}

@Composable
private fun TotalTile(label: String, amount: Long, color: Color, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = color, contentColor = Ink)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(money(amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Sửa giao dịch", onClick = edit).padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(entry.note.ifEmpty { entry.category.ifEmpty { entry.type.label } }, fontWeight = FontWeight.SemiBold)
            Text("$signed${money(entry.amount)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Pine)
            Text("$detail · ${dateText(entry.day)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
