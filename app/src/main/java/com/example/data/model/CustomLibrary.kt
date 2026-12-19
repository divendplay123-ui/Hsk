package com.example.data.model

data class CustomLibraryItem(
    val id: Int,
    val hanzi: String,
    val pinyin: String,
    val meaningRu: String
) {
    fun toHskWordEntry(fallbackLevel: HskLevel = HskLevel.UNI): HskWordEntry = HskWordEntry(
        number = id,
        hskLevel = fallbackLevel,
        hanzi = hanzi.trim(),
        pinyin = pinyin.trim(),
        pos = "свои",
        meaningRu = meaningRu.trim(),
        meaningEn = ""
    )
}

data class CustomLibrary(
    val id: String,
    val name: String,
    val items: List<CustomLibraryItem> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun toWordEntries(): List<HskWordEntry> = items.map { it.toHskWordEntry() }
}
