package com.example

import com.example.data.model.CustomLibrary
import com.example.data.model.CustomLibraryItem
import com.example.domain.CustomLibraryCodec
import com.example.domain.CustomLibraryImportResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomLibraryCodecTest {

    @Test
    fun storageRoundTripPreservesLibrariesAndUniqueIds() {
        val libs = listOf(
            CustomLibrary(
                id = "lib-1",
                name = "Урок 16",
                items = listOf(
                    CustomLibraryItem(100_000, "银行", "yínháng", "банк"),
                    CustomLibraryItem(100_001, "冰", "bīng", "лёд")
                ),
                createdAtMs = 1_700_000_000_000L
            )
        )

        val encoded = CustomLibraryCodec.encodeStorage(libs)
        val decoded = CustomLibraryCodec.decodeStorage(encoded)

        assertEquals(1, decoded.size)
        assertEquals("lib-1", decoded[0].id)
        assertEquals("Урок 16", decoded[0].name)
        assertEquals(2, decoded[0].items.size)
        assertEquals(100_000, decoded[0].items[0].id)
        assertEquals("银行", decoded[0].items[0].hanzi)
        assertEquals("yínháng", decoded[0].items[0].pinyin)
        assertEquals("банк", decoded[0].items[0].meaningRu)
        assertEquals(100_002, CustomLibraryCodec.nextWordId(decoded))
    }

    @Test
    fun exportAndReimportJsonRoundTripAllocatesFreshNonCollidingIds() {
        val original = listOf(
            CustomLibrary(
                id = "orig-1",
                name = "Экзамен",
                items = listOf(
                    CustomLibraryItem(100_000, "你好", "nǐ hǎo", "привет"),
                    CustomLibraryItem(100_001, "学习", "xuéxí", "учиться")
                )
            ),
            CustomLibrary(
                id = "orig-2",
                name = "Словарь 2",
                items = listOf(
                    CustomLibraryItem(100_002, "咖啡", "kāfēi", "кофе")
                )
            )
        )

        val exportedJson = CustomLibraryCodec.exportLibrariesToJson(original)
        val result = CustomLibraryCodec.parseImport(
            rawText = exportedJson,
            fallbackName = "Запасное",
            startingWordId = 100_050
        )

        assertTrue(result is CustomLibraryImportResult.Success)
        val imported = (result as CustomLibraryImportResult.Success).libraries
        assertEquals(2, imported.size)
        assertEquals("Экзамен", imported[0].name)
        assertEquals(2, imported[0].items.size)
        assertEquals(100_050, imported[0].items[0].id)
        assertEquals(100_051, imported[0].items[1].id)
        assertEquals("Словарь 2", imported[1].name)
        assertEquals(100_052, imported[1].items[0].id)
    }

    @Test
    fun parseImportSupportsSingleObjectAndArrayJson() {
        val singleJson = """
            {
              "name": "Быстрый список",
              "items": [
                { "hanzi": "水", "pinyin": "shuǐ", "meaningRu": "вода" },
                { "word": "茶", "reading": "chá", "translation": "чай" }
              ]
            }
        """.trimIndent()

        val singleResult = CustomLibraryCodec.parseImport(singleJson)
        assertTrue(singleResult is CustomLibraryImportResult.Success)
        val singleLib = (singleResult as CustomLibraryImportResult.Success).libraries.single()
        assertEquals("Быстрый список", singleLib.name)
        assertEquals(2, singleLib.items.size)
        assertEquals("茶", singleLib.items[1].hanzi)
        assertEquals("chá", singleLib.items[1].pinyin)
        assertEquals("чай", singleLib.items[1].meaningRu)

        val arrayJson = """[{"hanzi":"山","pinyin":"shān","meaningRu":"гора"}]"""
        val arrayResult = CustomLibraryCodec.parseImport(arrayJson, fallbackName = "Природа")
        assertTrue(arrayResult is CustomLibraryImportResult.Success)
        val arrayLib = (arrayResult as CustomLibraryImportResult.Success).libraries.single()
        assertEquals("Природа", arrayLib.name)
        assertEquals("山", arrayLib.items.single().hanzi)
    }

    @Test
    fun parseImportSupportsDelimitedTextAndSkipsHeaderRow() {
        val text = """
            # Лексика к уроку
            Иероглиф | Пиньинь | Перевод
            银行 | yínháng | банк
            邮局	yóujú	почта
            图书馆 ; túshūguǎn ; библиотека
        """.trimIndent()

        val result = CustomLibraryCodec.parseImport(text, fallbackName = "По умолчанию")
        assertTrue(result is CustomLibraryImportResult.Success)
        val lib = (result as CustomLibraryImportResult.Success).libraries.single()
        assertEquals("Лексика к уроку", lib.name)
        assertEquals(3, lib.items.size)
        assertEquals("银行", lib.items[0].hanzi)
        assertEquals("yínháng", lib.items[0].pinyin)
        assertEquals("банк", lib.items[0].meaningRu)
        assertEquals("邮局", lib.items[1].hanzi)
        assertEquals("почта", lib.items[1].meaningRu)
        assertEquals("图书馆", lib.items[2].hanzi)
        assertEquals("библиотека", lib.items[2].meaningRu)
    }

    @Test
    fun parseImportReturnsErrorForBlankInput() {
        val result = CustomLibraryCodec.parseImport("   \n  ")
        assertTrue(result is CustomLibraryImportResult.Error)
    }
}
