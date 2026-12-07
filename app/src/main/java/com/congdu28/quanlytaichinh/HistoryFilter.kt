package com.congdu28.quanlytaichinh

import java.io.Serializable

internal data class HistoryFilter(
    val walletId: Long? = null,
    val type: EntryType? = null,
    val firstDay: Long? = null,
    val lastDay: Long? = null,
    val category: String? = null,
    val query: String = ""
) : Serializable {
    val isActive: Boolean get() = walletId != null || type != null || firstDay != null || lastDay != null ||
        category != null || query.isNotBlank()

    fun matches(entry: Entry): Boolean =
        (walletId == null || entry.walletId == walletId || (entry.type == EntryType.TRANSFER && entry.targetId == walletId)) &&
            (type == null || entry.type == type) &&
            (firstDay == null || entry.day >= firstDay) && (lastDay == null || entry.day <= lastDay) &&
            (category == null || entry.category == category) &&
            (query.isBlank() || foldVietnamese(entry.note).contains(foldVietnamese(query.trim())))
}
