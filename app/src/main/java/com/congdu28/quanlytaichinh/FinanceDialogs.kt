package com.congdu28.quanlytaichinh

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

@Composable
fun WalletDialog(dismiss: () -> Unit, wallet: Wallet? = null, save: (String, Long, () -> Unit) -> Unit) {
    var name by rememberSaveable(wallet?.id) { mutableStateOf(wallet?.name.orEmpty()) }
    var opening by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val amount = if (opening.isEmpty()) 0 else opening.toLongOrNull()
    FinanceSheet(
        allowDismiss = !busy,
        onDismissRequest = { if (!busy) dismiss() }, title = { Text(if (wallet == null) "Thêm ví" else "Đổi tên ví") },
        text = {
            DialogFields {
                FinanceField(name, { name = it.take(45) }, "Tên ví", Modifier.testTag("wallet-name"), placeholder = { Text("Ví dụ: Tiền mặt") })
                if (wallet == null) {
                    AmountField(opening, { opening = it }, "Số dư ban đầu", Modifier.testTag("wallet-opening"))
                    Text("Để trống số dư nếu bắt đầu từ 0 ₫.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(enabled = !busy && name.isNotBlank() && amount != null, onClick = {
                busy = true
                save(name.trim(), requireNotNull(amount)) { busy = false }
            }) { Text("Lưu ví") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Hủy") } }
    )
}

@Composable
fun PlanDialog(plan: BalancePlan, dismiss: () -> Unit, save: (BalancePlan, () -> Unit) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    var payday by rememberSaveable { mutableStateOf(plan.payday) }
    var reserve by rememberSaveable { mutableStateOf(plan.reserve.takeIf { it > 0 }?.toString().orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()
    FinanceSheet(onDismissRequest = dismiss, allowDismiss = !busy, title = { Text("Kỳ lương và tiền để dành") },
        text = {
            DialogFields {
                DateField("Ngày nhận lương (tùy chọn)", payday, earliest = today) { payday = it }
                AmountField(reserve, { reserve = it }, "Số tiền cần để dành", Modifier.testTag("plan-reserve"))
                Text("Nhập tiền bạn muốn dành riêng. Hóa đơn đã tạo trong app được tính riêng đến ngày nhận lương.")
                if (payday?.let { it < today } == true) Text("Kỳ lương đã qua. Chọn ngày mới hoặc bỏ ngày để chỉ giữ khoản để dành.")
                if (payday != null) TextButton(onClick = { payday = null }) { Text("Bỏ ngày đã chọn") }
            }
        },
        confirmButton = {
            Button(enabled = !busy && (payday?.let { it >= today } ?: true), onClick = {
                keyboard?.hide()
                busy = true
                save(BalancePlan(payday, reserve.toLongOrNull() ?: 0)) { busy = false }
            }) { Text("Lưu kế hoạch") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Hủy") } })
}

@Composable
internal fun EntryDialog(wallets: List<Wallet>, entry: Entry?, dismiss: () -> Unit,
                         qr: VietQr? = null, receipt: ReceiptDraft? = null,
                         receiptTimeMinutes: Int = -1, receiptType: EntryType? = null,
                         inputOptions: (@Composable () -> Unit)? = null, reading: Boolean = false,
                         billPayment: Boolean = false, receivableCollection: Boolean = false,
                         defaultWalletId: Long? = null,
                         categoryCatalog: CategoryCatalog = CategoryCatalog(),
                         prefill: Entry? = null,
                         save: (Entry, () -> Unit) -> Unit, delete: () -> Unit) {
    val seed = entry ?: prefill
    val initialType = seed?.type ?: receiptType ?: EntryType.EXPENSE
    var type by rememberSaveable(entry?.id, prefill?.note, prefill?.amount, receiptType) { mutableStateOf(initialType) }
    var amountText by rememberSaveable(entry?.id, prefill?.note, prefill?.amount) {
        mutableStateOf((seed?.amount ?: qr?.amount ?: receipt?.amount)?.toString().orEmpty())
    }
    val resolvedDefault = resolveDefaultWalletId(wallets, defaultWalletId)
    var walletId by rememberSaveable(entry?.id, prefill?.note, prefill?.amount) {
        mutableStateOf(entry?.walletId ?: resolvedDefault ?: if (receipt == null) wallets.first().id else wallets.singleOrNull()?.id)
    }
    var targetId by rememberSaveable(entry?.id) { mutableStateOf(entry?.targetId) }
    val activeCategories = remember(categoryCatalog, type) { categoryCatalog.categoriesFor(type) }
    var category by rememberSaveable(entry?.id, prefill?.note, prefill?.amount, initialType) {
        mutableStateOf(
            seed?.category?.takeIf { it.isNotBlank() }
                ?: (qr?.note ?: receipt?.note)?.let { categoryCatalog.suggestCategory(it, initialType) }
                ?: categoryCatalog.categoriesFor(initialType).firstOrNull().orEmpty()
        )
    }
    var note by rememberSaveable(entry?.id, prefill?.note, prefill?.amount) { mutableStateOf(seed?.note ?: qr?.note ?: receipt?.note.orEmpty()) }
    var day by rememberSaveable(entry?.id, prefill?.note, prefill?.amount) { mutableLongStateOf(seed?.day ?: receipt?.day ?: LocalDate.now().toEpochDay()) }
    var timeMinutes by rememberSaveable(entry?.id, prefill?.note, prefill?.amount, receiptTimeMinutes) {
        mutableIntStateOf(
            seed?.effectiveTimeMinutes()?.takeIf { it in 0..1439 }
                ?: receiptTimeMinutes.takeIf { it in 0..1439 }
                ?: currentTimeMinutes()
        )
    }
    var busy by remember { mutableStateOf(false) }
    val targets = wallets.filter { it.id != walletId }
    val activeTarget = targets.find { it.id == targetId } ?: targets.firstOrNull()
    val amount = amountText.toLongOrNull()
    val transfer = type == EntryType.TRANSFER
    val valid = amount != null && amount in 1..MAX_AMOUNT && wallets.any { it.id == walletId } && (!transfer || activeTarget != null)
    val typeTone = entrySemanticColors(type)
    FinanceSheet(onDismissRequest = { if (!busy) dismiss() }, allowDismiss = !busy,
        title = { Text(when {
            qr != null -> "Kiểm tra khoản chi từ VietQR"
            receipt != null -> "Kiểm tra giao dịch từ ảnh"
            entry == null -> "Ghi giao dịch"
            else -> "Sửa giao dịch"
        }) },
        text = {
            DialogFields {
                if (qr != null) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Người nhận ${qr.maskedRecipient} · Mã ngân hàng ${qr.bankCode}", style = MaterialTheme.typography.labelLarge)
                            Text(if (qr.amount == null) "Nhập số tiền đã thanh toán." else "Xác nhận số tiền thực tế sau khi thanh toán.")
                        }
                    }
                } else if (billPayment) {
                    Text("Khoản chi này được ghi từ một lần thanh toán hóa đơn.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (receivableCollection) {
                    Text("Khoản thu này được ghi từ một khoản chờ thu.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    if (receipt != null) {
                        Text("Kiểm tra loại giao dịch và chọn ví trước khi lưu.")
                        if (receipt.amount == null) Text("Chưa xác định được số tiền. Hãy nhập tổng tiền trên ảnh.")
                        if (receipt.day == null) Text("Chưa xác định được ngày trên ảnh. Hãy kiểm tra ngày giao dịch bên dưới.")
                    }
                    EntryTypeSelector(type, enabled = !reading) {
                        type = it
                        category = categoryCatalog.categoriesFor(it).firstOrNull().orEmpty()
                    }
                }
                AmountField(
                    amountText,
                    { amountText = it },
                    "Số tiền",
                    Modifier.testTag("entry-amount"),
                    accentColor = typeTone.accent,
                    prefixText = when (type) {
                        EntryType.EXPENSE -> "−"
                        EntryType.INCOME -> "+"
                        else -> null
                    }
                )
                if (type == EntryType.EXPENSE) inputOptions?.invoke()
                if (transfer) Text("Số tiền chuyển chỉ làm thay đổi số dư của hai ví.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Choice(if (transfer) "Ví chuyển đi" else "Ví", wallets.find { it.id == walletId }, wallets, ::walletLabel) { walletId = it.id }
                if (transfer) {
                    if (activeTarget == null) Text("Tạo thêm một ví để chuyển tiền giữa các ví.")
                    else Choice("Ví nhận", activeTarget, targets, ::walletLabel) { targetId = it.id }
                } else {
                    val categoryOptions = remember(activeCategories, category) {
                        if (category.isNotBlank() && category !in activeCategories) activeCategories + category else activeCategories
                    }
                    Choice("Danh mục", category, categoryOptions, { it }) { category = it }
                }
                DateField("Ngày giao dịch", day, latest = LocalDate.now().toEpochDay()) { day = it }
                TimeField("Giờ giao dịch", timeMinutes) { timeMinutes = it }
                FinanceField(note, { note = it.take(100) }, "Ghi chú (tùy chọn)")
                if (entry != null) TextButton(enabled = !busy, onClick = delete) {
                    Text("Xóa giao dịch", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !busy && !reading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = typeTone.accent,
                    contentColor = typeTone.onAccent
                ),
                onClick = {
                    busy = true
                    save(Entry(entry?.id ?: 0, type, requireNotNull(amount), requireNotNull(walletId),
                        if (transfer) activeTarget?.id else null, category, note.trim(), day, timeMinutes)) { busy = false }
                }
            ) { Text("Lưu giao dịch") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text(if (qr == null && receipt == null) "Hủy" else "Quay lại") } })
}

@Composable
internal fun DialogFields(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(11.dp), content = content)
}

@Composable
internal fun AmountField(
    value: String,
    change: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    prefixText: String? = null
) {
    val valueStyle = if (accentColor != null) {
        MaterialTheme.typography.titleLarge.copy(color = accentColor, fontWeight = FontWeight.Bold)
    } else MaterialTheme.typography.titleLarge
    FinanceField(
        value,
        { input ->
            if (input.all { it in '0'..'9' } && input.length <= 12) change(input)
        },
        label,
        modifier,
        prefix = prefixText?.let { text ->
            { Text(text, style = valueStyle) }
        },
        suffix = {
            Text("₫", style = if (accentColor != null) valueStyle else MaterialTheme.typography.titleLarge)
        },
        placeholder = { Text("0", style = MaterialTheme.typography.titleLarge) },
        textStyle = valueStyle,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = if (value.isNotEmpty()) ({
            Text(money(value.toLongOrNull() ?: 0), color = accentColor ?: Color.Unspecified)
        }) else null,
        focusedBorderColor = accentColor
    )
}

@Composable
internal fun FinanceField(
    value: String,
    change: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    minLines: Int = 1,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    focusedBorderColor: Color? = null
) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalFinanceDark.current
    val container = if (dark) colors.surfaceContainerHigh else colors.surfaceContainerLow
    val radius = LocalFinanceAppearance.current.corners.mediumDp.dp
    OutlinedTextField(
        value,
        change,
        modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        minLines = minLines,
        singleLine = minLines == 1,
        textStyle = textStyle,
        keyboardOptions = keyboardOptions,
        isError = isError,
        shape = RoundedCornerShape(radius),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            errorContainerColor = colors.errorContainer.copy(alpha = if (dark) 0.35f else 0.45f),
            focusedBorderColor = focusedBorderColor ?: colors.primary,
            unfocusedBorderColor = colors.outlineVariant
        )
    )
}

@Composable
private fun EntryTypeSelector(current: EntryType, enabled: Boolean, select: (EntryType) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val largeFont = LocalDensity.current.fontScale > 1.3f
    val options = listOf(EntryType.EXPENSE to "Chi", EntryType.INCOME to "Thu", EntryType.TRANSFER to "Chuyển ví")
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Loại giao dịch", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        Surface(
            shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.mediumDp.dp),
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f))
        ) {
            if (largeFont) {
                Column(Modifier.fillMaxWidth().padding(4.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { (type, label) ->
                        EntryTypePill(type, label, current == type, enabled, Modifier.fillMaxWidth()) { select(type) }
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(4.dp).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    options.forEach { (type, label) ->
                        EntryTypePill(type, label, current == type, enabled, Modifier.weight(1f)) { select(type) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryTypePill(
    entryType: EntryType,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tone = entrySemanticColors(entryType)
    val icon = when (entryType) {
        EntryType.INCOME -> Icons.Default.KeyboardArrowUp
        EntryType.EXPENSE -> Icons.Default.KeyboardArrowDown
        else -> Icons.AutoMirrored.Filled.KeyboardArrowRight
    }
    Surface(
        modifier = modifier.heightIn(min = 44.dp).clip(CircleShape)
            .selectable(selected, enabled = enabled, role = Role.Tab, onClick = onClick),
        shape = CircleShape,
        color = if (selected) tone.container else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, tone.border) else null
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Icon(icon, null, Modifier.size(16.dp), tint = tone.content)
            } else {
                Box(Modifier.size(7.dp).background(tone.accent.copy(alpha = 0.75f), CircleShape))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) tone.content else colors.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun <T> Choice(label: String, current: T?, options: List<T>, text: (T) -> String, select: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.mediumDp.dp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth
        FieldSelector(label, current?.let(text) ?: "Chọn $label", Icons.Default.KeyboardArrowDown) { expanded = true }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(width),
            shape = shape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(text(option)) }, onClick = { select(option); expanded = false },
                    trailingIcon = if (current == option) ({ Icon(Icons.Default.Check, "Đang chọn", tint = MaterialTheme.colorScheme.primary) }) else null)
            }
        }
    }
}

@Composable
internal fun DateField(label: String, value: Long?, earliest: Long? = null, latest: Long? = null, change: (Long) -> Unit) {
    var selecting by rememberSaveable { mutableStateOf(false) }
    FieldSelector(label, value?.let(::dateText) ?: "Chọn ngày", Icons.Default.DateRange) { selecting = true }
    if (selecting) {
        val initial = (value ?: LocalDate.now().toEpochDay()).coerceIn(earliest ?: Long.MIN_VALUE, latest ?: Long.MAX_VALUE)
        SelectDateSheet(label, initial, earliest, latest, { selecting = false }, change)
    }
}

@Composable
internal fun TimeField(label: String, value: Int, change: (Int) -> Unit) {
    var selecting by rememberSaveable { mutableStateOf(false) }
    val display = if (value in 0..1439) timeText(value) else "Chọn giờ"
    FieldSelector(label, display, Icons.Default.DateRange, modifier = Modifier.testTag("time-field")) { selecting = true }
    if (selecting) {
        val initial = if (value in 0..1439) value else currentTimeMinutes()
        SelectTimeSheet(label, initial, { selecting = false }, change)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SelectTimeSheet(label: String, initial: Int, dismiss: () -> Unit, change: (Int) -> Unit) {
    var showClock by rememberSaveable { mutableStateOf(false) }
    var digits by rememberSaveable { mutableStateOf(timeText(initial).filter { it in '0'..'9' }) }
    val formatted = listOf(digits.take(2), digits.drop(2).take(2)).filter(String::isNotEmpty).joinToString(":")
    val typed = parseTimeDigits(digits)
    val clockBase = typed ?: initial
    val clockState = if (showClock) rememberTimePickerState(
        initialHour = clockBase / 60,
        initialMinute = clockBase % 60,
        is24Hour = true
    ) else null
    val selected = if (clockState == null) typed else (clockState.hour * 60 + clockState.minute)

    FinanceSheet(
        onDismissRequest = dismiss,
        title = { Text(label) },
        text = {
            DialogFields {
                if (clockState != null) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TimePicker(state = clockState)
                    }
                    FinanceSecondaryButton("Nhập giờ", {
                        digits = timeText(clockState.hour * 60 + clockState.minute).filter { it in '0'..'9' }
                        showClock = false
                    })
                } else {
                    FinanceField(
                        value = formatted,
                        change = { digits = it.filter { c -> c in '0'..'9' }.take(4) },
                        label = "Giờ (hh:mm)",
                        modifier = Modifier.testTag("time-input"),
                        placeholder = { Text("hh:mm") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = digits.length == 4 && typed == null,
                        supportingText = if (digits.length == 4 && typed == null) ({ Text("Nhập giờ hợp lệ từ 00:00 đến 23:59.") }) else null
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FinanceSecondaryButton("Chọn đồng hồ", { showClock = true })
                        FinanceSecondaryButton("Bây giờ", {
                            digits = timeText(currentTimeMinutes()).filter { it in '0'..'9' }
                        })
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = selected != null, onClick = {
                selected?.let(change)
                dismiss()
            }) { Text("Chọn giờ") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Hủy") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectDateSheet(label: String, initial: Long, earliest: Long?, latest: Long?, dismiss: () -> Unit, change: (Long) -> Unit) {
    val year = LocalDate.ofEpochDay(initial).year
    val range = (earliest ?: Long.MIN_VALUE)..(latest ?: Long.MAX_VALUE)
    var digits by rememberSaveable { mutableStateOf(dateText(initial).filter { it in '0'..'9' }) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    val formatted = listOf(digits.take(2), digits.drop(2).take(2), digits.drop(4)).filter(String::isNotEmpty).joinToString("/")
    val typed = if (digits.length == 8) try {
        LocalDate.parse(formatted, DateInputFormat).toEpochDay().takeIf { it in range }
    } catch (_: DateTimeParseException) { null } else null
    val dates = remember(range) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = Math.floorDiv(utcTimeMillis, MillisPerDay) in range
        }
    }
    val calendar = if (showCalendar) rememberDatePickerState(initialSelectedDateMillis = (typed ?: initial) * MillisPerDay,
        yearRange = minOf(year, 1900)..maxOf(year, 2100), selectableDates = dates) else null
    val selected = if (calendar == null) typed else calendar.selectedDateMillis?.let { Math.floorDiv(it, MillisPerDay) }
    FinanceSheet(onDismissRequest = dismiss, title = { Text(label) },
        text = {
            DialogFields {
                if (calendar != null) {
                    DatePicker(calendar, modifier = Modifier.clip(RoundedCornerShape(18.dp)), title = null, headline = null,
                        showModeToggle = false, colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant))
                    FinanceSecondaryButton("Nhập ngày", {
                        selected?.let { digits = dateText(it).filter { character -> character in '0'..'9' } }
                        showCalendar = false
                    })
                } else {
                    FinanceField(formatted, { digits = it.filter { character -> character in '0'..'9' }.take(8) },
                        "Ngày (dd/mm/yyyy)", Modifier.testTag("date-input"), placeholder = { Text("dd/mm/yyyy") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = digits.length == 8 && typed == null,
                        supportingText = if (digits.length == 8 && typed == null) ({ Text("Chọn ngày hợp lệ.") }) else null)
                    FinanceSecondaryButton("Xem lịch", { showCalendar = true })
                }
            }
        },
        confirmButton = {
            Button(enabled = selected != null, onClick = {
                selected?.let(change)
                dismiss()
            }) { Text("Chọn ngày") }
        }, dismissButton = { TextButton(onClick = dismiss) { Text("Hủy") } })
}

private const val MillisPerDay = 86_400_000L
private val DateInputFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

@Composable
private fun FieldSelector(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    open: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container = if (LocalFinanceDark.current) colors.surfaceContainerHigh else colors.surfaceContainerLow
    val shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.mediumDp.dp)
    Surface(onClick = open, modifier = modifier.fillMaxWidth().heightIn(min = 58.dp),
        shape = shape, color = container,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium)
            }
            Icon(icon, null, Modifier.size(21.dp), tint = colors.primary)
        }
    }
}
