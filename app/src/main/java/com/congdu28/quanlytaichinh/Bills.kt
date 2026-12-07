package com.congdu28.quanlytaichinh

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class BillRepeat(val label: String) {
    ONCE("Một lần"), WEEKLY("Hằng tuần"), MONTHLY("Hằng tháng")
}

@Entity(
    foreignKeys = [ForeignKey(entity = Entry::class, parentColumns = ["id"], childColumns = ["paidEntryId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index(value = ["paidEntryId"], unique = true)]
)
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val dueDay: Long,
    val repeat: BillRepeat,
    val monthAnchor: Int,
    val paidEntryId: Long? = null,
    val nextCreated: Boolean = false
) {
    internal fun nextDue(): Long? = when (repeat) {
        BillRepeat.ONCE -> null
        BillRepeat.WEEKLY -> dueDay + 7
        BillRepeat.MONTHLY -> YearMonth.from(LocalDate.ofEpochDay(dueDay)).plusMonths(1).onAnchor().toEpochDay()
    }

    internal fun amountDueThrough(cutoffDay: Long): Long {
        if (paidEntryId != null || dueDay > cutoffDay) return 0
        if (nextCreated) return amount
        val count = when (repeat) {
            BillRepeat.ONCE -> 1L
            BillRepeat.WEEKLY -> 1 + (cutoffDay - dueDay) / 7
            BillRepeat.MONTHLY -> {
                val firstMonth = YearMonth.from(LocalDate.ofEpochDay(dueDay))
                val lastMonth = YearMonth.from(LocalDate.ofEpochDay(cutoffDay))
                val months = ChronoUnit.MONTHS.between(firstMonth, lastMonth)
                months + if (lastMonth.onAnchor().toEpochDay() <= cutoffDay) 1 else 0
            }
        }
        return amount * count
    }

    private fun YearMonth.onAnchor() = atDay(minOf(monthAnchor, lengthOfMonth()))
}
