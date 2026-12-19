package com.example.domain

import com.example.data.model.CustomLibrary
import com.example.data.model.CustomLibraryItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed class CustomLibraryImportResult {
    data class Success(val libraries: List<CustomLibrary>) : CustomLibraryImportResult()
    data class Error(val messageRu: String) : CustomLibraryImportResult()
}

object CustomLibraryCodec {

    const val CUSTOM_WORD_ID_START = 100_000
    private const val FORMAT_TAG = "hanzi-hsk-library"
    private const val FORMAT_VERSION = 1

    fun nextWordId(existingLibraries: List<CustomLibrary>, extraReservedIds: Collection<Int> = emptyList()): Int {
        val maxExisting = existingLibraries
            .asSequence()
            .flatMap { it.items.asSequence() }
            .map { it.id }
            .maxOrNull() ?: (CUSTOM_WORD_ID_START - 1)
        val maxExtra = extraReservedIds.maxOrNull() ?: (CUSTOM_WORD_ID_START - 1)
        return maxOf(maxExisting, maxExtra, CUSTOM_WORD_ID_START - 1) + 1
    }

    fun encodeStorage(libraries: List<CustomLibrary>): String {
        val root = JSONObject()
        root.put("format", FORMAT_TAG)
        root.put("version", FORMAT_VERSION)
        val libsArray = JSONArray()
        for (lib in libraries) {
            libsArray.put(encodeLibraryObject(lib, includeIds = true))
        }
        root.put("libraries", libsArray)
        return root.toString()
    }

    fun decodeStorage(raw: String): List<CustomLibrary> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val root = JSONObject(trimmed)
            val libsArray = root.optJSONArray("libraries") ?: return@runCatching emptyList()
            val result = mutableListOf<CustomLibrary>()
            val usedIds = HashSet<Int>()
            var nextId = CUSTOM_WORD_ID_START
            for (i in 0 until libsArray.length()) {
                val obj = libsArray.optJSONObject(i) ?: continue
                val libId = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }
                val name = obj.optString("name", "").trim().ifEmpty { "Мой список ${i + 1}" }
                val createdAt = obj.optLong("createdAtMs", System.currentTimeMillis())
                val itemsArray = obj.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<CustomLibraryItem>()
                for (j in 0 until itemsArray.length()) {
                    val itemObj = itemsArray.optJSONObject(j) ?: continue
                    val hanzi = itemObj.optString("hanzi", "").trim()
                    val pinyin = itemObj.optString("pinyin", "").trim()
                    val meaningRu = itemObj.optString("meaningRu", "").trim()
                    if (hanzi.isEmpty()) continue
                    var itemId = itemObj.optInt("id", 0)
                    if (itemId < CUSTOM_WORD_ID_START || itemId in usedIds) {
                        while (nextId in usedIds) nextId++
                        itemId = nextId++
                    }
                    usedIds.add(itemId)
                    items.add(
                        CustomLibraryItem(
                            id = itemId,
                            hanzi = hanzi,
                            pinyin = pinyin,
                            meaningRu = meaningRu
                        )
                    )
                }
                result.add(
                    CustomLibrary(
                        id = libId,
                        name = name,
                        items = items,
                        createdAtMs = createdAt
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    fun exportLibrariesToJson(libraries: List<CustomLibrary>): String {
        val root = JSONObject()
        root.put("format", FORMAT_TAG)
        root.put("version", FORMAT_VERSION)
        val libsArray = JSONArray()
        for (lib in libraries) {
            libsArray.put(encodeLibraryObject(lib, includeIds = false))
        }
        root.put("libraries", libsArray)
        return root.toString(2)
    }

    fun exportSingleLibraryToJson(library: CustomLibrary): String =
        exportLibrariesToJson(listOf(library))

    /**
     * Parses imported custom libraries from:
     * 1) Hanzi HSK JSON format: { "libraries": [ { "name": "...", "items": [...] } ] }
     * 2) Single-library JSON object: { "name": "...", "items": [...] }
     * 3) Raw JSON array of entries: [ { "hanzi": "...", "pinyin": "...", "meaningRu": "..." } ]
     * 4) Plain text / TSV / CSV lines separated by tab, '|', ';', or ' - ':
     *    hanzi | pinyin | translation
     */
    fun parseImport(
        rawText: String,
        fallbackName: String = "Импортированный список",
        startingWordId: Int = CUSTOM_WORD_ID_START
    ): CustomLibraryImportResult {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) {
            return CustomLibraryImportResult.Error("Файл или текст пуст — нечего импортировать.")
        }

        val cleanFallbackName = fallbackName.trim().ifEmpty { "Импортированный список" }

        if (cleaned.startsWith("{") || cleaned.startsWith("[")) {
            val jsonParsed = parseJsonImport(cleaned, cleanFallbackName, startingWordId)
            if (jsonParsed != null) {
                return if (jsonParsed.isEmpty()) {
                    CustomLibraryImportResult.Error("В JSON не найдено ни одной записи с иероглифом.")
                } else {
                    CustomLibraryImportResult.Success(jsonParsed)
                }
            }
        }

        val textParsed = parseDelimitedTextImport(cleaned, cleanFallbackName, startingWordId)
        return if (textParsed == null || textParsed.items.isEmpty()) {
            CustomLibraryImportResult.Error(
                "Не удалось распознать список. Используйте файл экспорта JSON или строки вида: 银行 | yínháng | банк"
            )
        } else {
            CustomLibraryImportResult.Success(listOf(textParsed))
        }
    }

    private fun encodeLibraryObject(lib: CustomLibrary, includeIds: Boolean): JSONObject {
        val obj = JSONObject()
        if (includeIds) {
            obj.put("id", lib.id)
            obj.put("createdAtMs", lib.createdAtMs)
        }
        obj.put("name", lib.name)
        val itemsArr = JSONArray()
        for (item in lib.items) {
            val itemObj = JSONObject()
            if (includeIds) {
                itemObj.put("id", item.id)
            }
            itemObj.put("hanzi", item.hanzi)
            itemObj.put("pinyin", item.pinyin)
            itemObj.put("meaningRu", item.meaningRu)
            itemsArr.put(itemObj)
        }
        obj.put("items", itemsArr)
        return obj
    }

    private fun parseJsonImport(
        cleaned: String,
        fallbackName: String,
        startingWordId: Int
    ): List<CustomLibrary>? = runCatching {
        var nextId = startingWordId.coerceAtLeast(CUSTOM_WORD_ID_START)
        val now = System.currentTimeMillis()
        val libraries = mutableListOf<CustomLibrary>()

        if (cleaned.startsWith("[")) {
            val arr = JSONArray(cleaned)
            val items = parseJsonItemsArray(arr) { nextId++ }
            if (items.isNotEmpty()) {
                libraries.add(
                    CustomLibrary(
                        id = UUID.randomUUID().toString(),
                        name = fallbackName,
                        items = items,
                        createdAtMs = now
                    )
                )
            }
            return@runCatching libraries
        }

        val root = JSONObject(cleaned)
        val libsArray = root.optJSONArray("libraries")
        if (libsArray != null) {
            for (i in 0 until libsArray.length()) {
                val libObj = libsArray.optJSONObject(i) ?: continue
                val name = libObj.optString("name", "").trim()
                    .ifEmpty { if (libsArray.length() == 1) fallbackName else "$fallbackName ${i + 1}" }
                val itemsArr = libObj.optJSONArray("items")
                    ?: libObj.optJSONArray("words")
                    ?: libObj.optJSONArray("entries")
                    ?: continue
                val items = parseJsonItemsArray(itemsArr) { nextId++ }
                if (items.isNotEmpty()) {
                    libraries.add(
                        CustomLibrary(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            items = items,
                            createdAtMs = now + i
                        )
                    )
                }
            }
            return@runCatching libraries
        }

        val singleItems = root.optJSONArray("items")
            ?: root.optJSONArray("words")
            ?: root.optJSONArray("entries")
        if (singleItems != null) {
            val name = root.optString("name", "").trim()
                .ifEmpty { root.optString("title", "").trim() }
                .ifEmpty { fallbackName }
            val items = parseJsonItemsArray(singleItems) { nextId++ }
            if (items.isNotEmpty()) {
                libraries.add(
                    CustomLibrary(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        items = items,
                        createdAtMs = now
                    )
                )
            }
            return@runCatching libraries
        }

        null
    }.getOrNull()

    private fun parseJsonItemsArray(
        arr: JSONArray,
        allocateId: () -> Int
    ): List<CustomLibraryItem> {
        val result = mutableListOf<CustomLibraryItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val hanzi = firstNonBlank(
                obj.optString("hanzi", ""),
                obj.optString("character", ""),
                obj.optString("word", ""),
                obj.optString("char", "")
            )
            if (hanzi.isEmpty()) continue
            val pinyin = firstNonBlank(
                obj.optString("pinyin", ""),
                obj.optString("reading", "")
            )
            val meaning = firstNonBlank(
                obj.optString("meaningRu", ""),
                obj.optString("translation", ""),
                obj.optString("meaning", ""),
                obj.optString("ru", "")
            )
            result.add(
                CustomLibraryItem(
                    id = allocateId(),
                    hanzi = hanzi,
                    pinyin = pinyin,
                    meaningRu = meaning
                )
            )
        }
        return result
    }

    private fun parseDelimitedTextImport(
        cleaned: String,
        fallbackName: String,
        startingWordId: Int
    ): CustomLibrary? {
        var nextId = startingWordId.coerceAtLeast(CUSTOM_WORD_ID_START)
        var detectedName = fallbackName
        val items = mutableListOf<CustomLibraryItem>()

        val lines = cleaned.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        for ((index, line) in lines.withIndex()) {
            if (line.startsWith("#")) {
                val headerName = line.removePrefix("#").trim()
                if (index == 0 && headerName.isNotEmpty()) {
                    detectedName = headerName
                }
                continue
            }

            val cols = splitDelimitedLine(line)
            if (cols.isEmpty()) continue

            val firstCol = cols[0].trim()
            if (firstCol.isEmpty()) continue

            // Skip header rows like "Иероглиф | Пиньинь | Перевод" or "hanzi\tpinyin\tmeaning"
            if (index <= 1 && isHeaderRow(firstCol, cols.getOrNull(1).orEmpty())) {
                continue
            }

            val pinyin = cols.getOrNull(1)?.trim().orEmpty()
            val meaning = if (cols.size >= 3) {
                cols.drop(2).joinToString(" — ").trim()
            } else {
                ""
            }
            items.add(
                CustomLibraryItem(
                    id = nextId++,
                    hanzi = firstCol,
                    pinyin = pinyin,
                    meaningRu = meaning
                )
            )
        }

        if (items.isEmpty()) return null
        return CustomLibrary(
            id = UUID.randomUUID().toString(),
            name = detectedName,
            items = items,
            createdAtMs = System.currentTimeMillis()
        )
    }

    private fun splitDelimitedLine(line: String): List<String> = when {
        '\t' in line -> line.split('\t')
        '|' in line -> line.split('|')
        ';' in line -> line.split(';')
        " — " in line -> line.split(" — ")
        " - " in line -> line.split(" - ")
        ',' in line -> line.split(',')
        else -> listOf(line)
    }

    private fun isHeaderRow(col1: String, col2: String): Boolean {
        val c1 = col1.lowercase()
        val c2 = col2.lowercase()
        return (c1 in setOf("hanzi", "character", "word", "иероглиф", "слово", "иероглиф / слово")) ||
            (c2 in setOf("pinyin", "пиньинь"))
    }

    private fun firstNonBlank(vararg values: String): String =
        values.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
}
