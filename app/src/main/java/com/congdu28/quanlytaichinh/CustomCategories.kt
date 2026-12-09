package com.congdu28.quanlytaichinh

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CustomCategory(
    val type: EntryType,
    val name: String,
    val keywords: List<String> = emptyList()
)

data class CategoryCatalog(
    val custom: List<CustomCategory> = emptyList()
) {
    fun categoriesFor(type: EntryType): List<String> {
        val base = type.categories
        if (base.isEmpty()) return emptyList()
        val extras = custom
            .filter { it.type == type }
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
        val other = base.lastOrNull { it == "Khác" }
        val core = if (other != null) base.dropLast(1) else base
        val seen = LinkedHashSet<String>()
        core.forEach(seen::add)
        extras.forEach { name ->
            if (seen.none { foldVietnamese(it) == foldVietnamese(name) } &&
                (other == null || foldVietnamese(name) != foldVietnamese(other))) {
                seen.add(name)
            }
        }
        other?.let(seen::add)
        return seen.toList()
    }

    fun customFor(type: EntryType): List<CustomCategory> =
        custom.filter { it.type == type }

    fun suggestCategory(note: String, type: EntryType = EntryType.EXPENSE): String {
        val foldedNote = foldVietnamese(note)
        if (foldedNote.isNotBlank()) {
            for (category in custom) {
                if (category.type != type) continue
                val terms = buildList {
                    add(category.name)
                    addAll(category.keywords)
                }.map(::foldVietnamese).filter { it.isNotBlank() }
                if (terms.any { foldedNote.contains(it) }) return category.name
            }
        }
        return if (type == EntryType.EXPENSE) com.congdu28.quanlytaichinh.suggestCategory(note)
        else type.categories.firstOrNull().orEmpty()
    }

    fun upsert(type: EntryType, name: String, rawKeywords: String, editingName: String? = null): Result<CategoryCatalog> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Hãy nhập tên danh mục."))
        if (trimmed.length > 36) return Result.failure(IllegalArgumentException("Tên danh mục tối đa 36 ký tự."))
        val folded = foldVietnamese(trimmed)
        if (type.categories.any { foldVietnamese(it) == folded }) {
            return Result.failure(IllegalArgumentException("Danh mục này đã có sẵn trong ứng dụng."))
        }
        val duplicate = custom.any {
            it.type == type &&
                foldVietnamese(it.name) == folded &&
                (editingName == null || foldVietnamese(it.name) != foldVietnamese(editingName))
        }
        if (duplicate) return Result.failure(IllegalArgumentException("Tên danh mục đã tồn tại."))
        val keywords = parseCategoryKeywords(rawKeywords)
        val filtered = custom.filterNot {
            it.type == type && editingName != null && foldVietnamese(it.name) == foldVietnamese(editingName)
        }
        return Result.success(CategoryCatalog(filtered + CustomCategory(type, trimmed, keywords)))
    }

    fun remove(type: EntryType, name: String): CategoryCatalog = CategoryCatalog(
        custom.filterNot { it.type == type && foldVietnamese(it.name) == foldVietnamese(name) }
    )

    fun encode(): String = JSONArray(custom.map { item ->
        JSONObject()
            .put("type", item.type.name)
            .put("name", item.name)
            .put("keywords", JSONArray(item.keywords))
    }).toString()

    companion object {
        private const val KEY_CUSTOM_CATEGORIES = "custom_categories_json"

        fun parseCategoryKeywords(raw: String): List<String> =
            raw.split(',', ';', '\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy(::foldVietnamese)
                .take(15)

        fun decode(raw: String?): CategoryCatalog {
            if (raw.isNullOrBlank()) return CategoryCatalog()
            return try {
                val array = JSONArray(raw)
                val items = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val type = runCatching { EntryType.valueOf(obj.optString("type")) }.getOrNull() ?: continue
                        if (type != EntryType.EXPENSE && type != EntryType.INCOME) continue
                        val name = obj.optString("name").trim()
                        if (name.isEmpty() || name.length > 36) continue
                        val kwArray = obj.optJSONArray("keywords")
                        val keywords = buildList {
                            if (kwArray != null) {
                                for (k in 0 until kwArray.length()) {
                                    kwArray.optString(k).trim().takeIf { it.isNotEmpty() }?.let(::add)
                                }
                            }
                        }
                        add(CustomCategory(type, name, keywords))
                    }
                }
                CategoryCatalog(items)
            } catch (_: Exception) {
                CategoryCatalog()
            }
        }

        fun load(preferences: SharedPreferences): CategoryCatalog =
            decode(preferences.getString(KEY_CUSTOM_CATEGORIES, null))

        fun save(preferences: SharedPreferences, catalog: CategoryCatalog) {
            preferences.edit().putString(KEY_CUSTOM_CATEGORIES, catalog.encode()).apply()
        }
    }
}
