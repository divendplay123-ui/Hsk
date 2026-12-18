package com.example

import com.example.data.model.HskLevel
import com.example.data.model.HskStandard
import com.example.data.model.StrokeType
import com.example.data.repository.HanziCatalog
import com.example.domain.DrawnStroke
import com.example.domain.HanziStrokePaths
import com.example.domain.MakeMeAHanziRepository
import com.example.domain.StrokePoint
import com.example.domain.StrokeRecognizer
import com.example.domain.VisualShapeMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeRecognizerTest {

    @Test
    fun catalogEntriesAreWellFormed() {
        // Word counts after moving all 298 UNI curriculum words (Lessons 1-15) into UNI (level 5)
        assertEquals(117, HanziCatalog.wordCountForLevel(HskLevel.HSK1))
        assertEquals(187, HanziCatalog.wordCountForLevel(HskLevel.HSK2))
        assertEquals(489, HanziCatalog.wordCountForLevel(HskLevel.HSK3))
        assertEquals(995, HanziCatalog.wordCountForLevel(HskLevel.HSK4))
        assertEquals(298, HanziCatalog.wordCountForLevel(HskLevel.UNI))
        assertEquals(2086, HanziCatalog.allWords.size)

        // Unique character counts after moving all 210 UNI curriculum characters (Lessons 1-15) to UNI (level 5)
        assertEquals(77, HanziCatalog.countForLevel(HskLevel.HSK1))
        assertEquals(115, HanziCatalog.countForLevel(HskLevel.HSK2))
        assertEquals(268, HanziCatalog.countForLevel(HskLevel.HSK3))
        assertEquals(435, HanziCatalog.countForLevel(HskLevel.HSK4))
        assertEquals(210, HanziCatalog.countForLevel(HskLevel.UNI))
        assertEquals(1105, HanziCatalog.allEntries.size)
        assertEquals(1105, HanziCatalog.allEntries.map { it.character }.toSet().size)

        HanziCatalog.allEntries.forEach { entry ->
            assertTrue("Empty character", entry.character.isNotBlank())
            assertTrue("Empty pinyin for ${entry.character}", entry.pinyin.isNotBlank())
            assertTrue("Empty meaningRu for ${entry.character}", entry.meaningRu.isNotBlank())
            assertTrue(
                "Invalid strokeCode '${entry.strokeCode}' for ${entry.character}",
                entry.strokeCode.isNotEmpty() && entry.strokeCode.all { it in '1'..'5' }
            )
        }
    }

    @Test
    fun hsk20CatalogEntriesAreWellFormed() {
        assertEquals(15, HanziCatalog.wordCountForLevel(HskLevel.HSK1, HskStandard.HSK_2_0))
        assertEquals(132, HanziCatalog.wordCountForLevel(HskLevel.HSK2, HskStandard.HSK_2_0))
        assertEquals(285, HanziCatalog.wordCountForLevel(HskLevel.HSK3, HskStandard.HSK_2_0))
        assertEquals(597, HanziCatalog.wordCountForLevel(HskLevel.HSK4, HskStandard.HSK_2_0))
        assertEquals(298, HanziCatalog.wordCountForLevel(HskLevel.UNI, HskStandard.HSK_2_0))
        assertEquals(1327, HanziCatalog.allWordsFor(HskStandard.HSK_2_0).size)

        assertEquals(20, HanziCatalog.countForLevel(HskLevel.HSK1, HskStandard.HSK_2_0))
        assertEquals(153, HanziCatalog.countForLevel(HskLevel.HSK2, HskStandard.HSK_2_0))
        assertEquals(250, HanziCatalog.countForLevel(HskLevel.HSK3, HskStandard.HSK_2_0))
        assertEquals(441, HanziCatalog.countForLevel(HskLevel.HSK4, HskStandard.HSK_2_0))
        assertEquals(210, HanziCatalog.countForLevel(HskLevel.UNI, HskStandard.HSK_2_0))
        assertEquals(1074, HanziCatalog.allEntriesFor(HskStandard.HSK_2_0).size)
        assertEquals(
            1074,
            HanziCatalog.allEntriesFor(HskStandard.HSK_2_0).map { it.character }.toSet().size
        )

        HanziCatalog.allEntriesFor(HskStandard.HSK_2_0).forEach { entry ->
            assertTrue("Empty HSK 2.0 character", entry.character.isNotBlank())
            assertTrue("Empty HSK 2.0 pinyin for ${entry.character}", entry.pinyin.isNotBlank())
            assertTrue("Empty HSK 2.0 meaningRu for ${entry.character}", entry.meaningRu.isNotBlank())
            assertTrue(
                "Invalid HSK 2.0 strokeCode '${entry.strokeCode}' for ${entry.character}",
                entry.strokeCode.isNotEmpty() && entry.strokeCode.all { it in '1'..'5' }
            )
        }

        // Verify examples preserve semicolon meanings and UNI entries exist in both standards
        val aiHsk30 = HanziCatalog.findByCharacter("爱", HskStandard.HSK_3_0)
        assertTrue(aiHsk30 != null && aiHsk30.examples.isNotEmpty())
        val yiHsk20 = HanziCatalog.findByCharacter("一", HskStandard.HSK_2_0)
        assertTrue(yiHsk20 != null && yiHsk20.examples.isNotEmpty())

        val lesson15Chars = listOf("样", "热", "冷", "雨", "来", "以", "爱", "些", "果", "冰", "喂", "睡", "觉", "视", "喜", "欢")

        listOf(HskStandard.HSK_3_0, HskStandard.HSK_2_0).forEach { std ->
            val uniWords = HanziCatalog.wordsForLevels(setOf(HskLevel.UNI), std)
            val hsk14Words = HanziCatalog.wordsForLevels(
                setOf(HskLevel.HSK1, HskLevel.HSK2, HskLevel.HSK3, HskLevel.HSK4),
                std
            ).map { it.hanzi }.toSet()
            assertTrue("No UNI word should duplicate HSK 1-4 in $std", (uniWords.map { it.hanzi }.toSet() intersect hsk14Words).isEmpty())
            assertTrue("Missing 俄语 in $std UNI", uniWords.any { it.hanzi == "俄语" })
            assertTrue("Missing 德语 in $std UNI", uniWords.any { it.hanzi == "德语" })
            assertTrue("Missing 宿舍 in $std UNI", uniWords.any { it.hanzi == "宿舍" })
            assertTrue("Missing 每天 in $std UNI", uniWords.any { it.hanzi == "每天" })
            assertTrue("Missing 什么时候 in $std UNI", uniWords.any { it.hanzi == "什么时候" })
            assertTrue("Missing 俄罗斯 in $std UNI", uniWords.any { it.hanzi == "俄罗斯" })
            assertTrue("Missing 星期二 in $std UNI", uniWords.any { it.hanzi == "星期二" })
            assertTrue("Missing 冰 in $std UNI", uniWords.any { it.hanzi == "冰" })
            assertTrue("Missing 银行 in $std UNI", uniWords.any { it.hanzi == "银行" })
            assertTrue("Missing 邮局 in $std UNI", uniWords.any { it.hanzi == "邮局" })
            assertTrue("Missing 食堂 in $std UNI", uniWords.any { it.hanzi == "食堂" })
            assertTrue("Missing 冰水 in $std UNI", uniWords.any { it.hanzi == "冰水" })
            assertTrue("Missing 看电视 in $std UNI", uniWords.any { it.hanzi == "看电视" })
            assertTrue("Missing 俄罗斯人 in $std UNI", uniWords.any { it.hanzi == "俄罗斯人" })
            assertTrue("Missing 谁的 in $std UNI", uniWords.any { it.hanzi == "谁的" })
            assertFalse("Unexpected radical in $std UNI", uniWords.any { it.pos == "rad." })
            val uniChars = HanziCatalog.entriesForLevels(setOf(HskLevel.UNI), std).map { it.character }.toSet()
            assertTrue("Missing 王 in $std UNI", "王" in uniChars)
            assertTrue("Missing 俄 in $std UNI", "俄" in uniChars)
            assertTrue("Missing 宿 in $std UNI", "宿" in uniChars)
            assertTrue("Missing 舍 in $std UNI", "舍" in uniChars)
            assertTrue("Missing 罗 in $std UNI", "罗" in uniChars)
            assertTrue("Missing 斯 in $std UNI", "斯" in uniChars)
            assertTrue("Missing 食 in $std UNI", "食" in uniChars)
            assertTrue("Missing 堂 in $std UNI", "堂" in uniChars)
            assertTrue("Missing 点 in $std UNI", "点" in uniChars)
            assertTrue("Missing 刻 in $std UNI", "刻" in uniChars)
            assertTrue("Missing 半 in $std UNI", "半" in uniChars)
            assertTrue("Missing 名 in $std UNI", "名" in uniChars)
            assertTrue("Missing 它 in $std UNI", "它" in uniChars)
            lesson15Chars.forEach { ch ->
                assertTrue("Missing Lesson 15 char $ch in $std UNI", ch in uniChars)
            }
            assertFalse("Unexpected key 氵 in $std UNI", "氵" in uniChars)
            // Ensure UNI characters were moved out of HSK 1-4 (no duplicates)
            val hsk14Chars = HanziCatalog.entriesForLevels(
                setOf(HskLevel.HSK1, HskLevel.HSK2, HskLevel.HSK3, HskLevel.HSK4),
                std
            ).map { it.character }.toSet()
            assertTrue("No UNI char should remain in HSK 1-4 for $std", (uniChars intersect hsk14Chars).isEmpty())
        }
        assertTrue(
            "Missing 小姐 in HSK 3.0 UNI",
            HanziCatalog.wordsForLevels(setOf(HskLevel.UNI), HskStandard.HSK_3_0).any { it.hanzi == "小姐" }
        )
        assertTrue(
            "Missing 食堂 in HSK 2.0 UNI",
            HanziCatalog.wordsForLevels(setOf(HskLevel.UNI), HskStandard.HSK_2_0).any { it.hanzi == "食堂" }
        )
        assertTrue(
            "Missing 这些 in HSK 2.0 UNI",
            HanziCatalog.wordsForLevels(setOf(HskLevel.UNI), HskStandard.HSK_2_0).any { it.hanzi == "这些" }
        )
        (listOf("宿", "舍", "罗", "斯", "食", "堂") + lesson15Chars).forEach { ch ->
            assertTrue("Missing MakeMeAHanzi stroke paths for $ch", MakeMeAHanziRepository.hasGlyph(ch))
        }

        // Verify continuous pinyin queries match spaced HSK 2.0 pinyin (e.g. 'cidi' -> 'cí diǎn')
        val cidiWords20 = HanziCatalog.searchWords("cidi", setOf(HskLevel.UNI), HskStandard.HSK_2_0)
        assertTrue("Expected 词典 for 'cidi' in HSK 2.0 UNI", cidiWords20.any { it.hanzi == "词典" })
        val cidiChars20 = HanziCatalog.search("cidian", setOf(HskLevel.HSK3, HskLevel.UNI), HskStandard.HSK_2_0)
        assertTrue("Expected 词/典 example match for 'cidian' in HSK 2.0", cidiChars20.any { it.character == "词" })

        // Verify resolveWordEntries returns all characters of multi-character words for full-word animation
        val cidianWord = cidiWords20.first { it.hanzi == "词典" }
        val cidianEntries = HanziCatalog.resolveWordEntries(cidianWord, HskStandard.HSK_2_0)
        assertEquals(listOf("词", "典"), cidianEntries.map { it.character })

        val bukeqiWord = HanziCatalog.findWordByHanzi("不客气", HskStandard.HSK_2_0)!!
        val bukeqiEntries = HanziCatalog.resolveWordEntries(bukeqiWord, HskStandard.HSK_2_0)
        assertEquals(listOf("不", "客", "气"), bukeqiEntries.map { it.character })
    }

    @Test
    fun geometricClassifierDetectsBasicStrokes() {
        val horizontal = StrokeRecognizer.classifyDrawnStroke(
            listOf(StrokePoint(80f, 300f), StrokePoint(300f, 302f), StrokePoint(520f, 298f)),
            canvasSize = 600f
        )
        assertEquals(StrokeType.HORIZONTAL, horizontal.classifiedType)

        val vertical = StrokeRecognizer.classifyDrawnStroke(
            listOf(StrokePoint(300f, 80f), StrokePoint(302f, 300f), StrokePoint(298f, 520f)),
            canvasSize = 600f
        )
        assertEquals(StrokeType.VERTICAL, vertical.classifiedType)

        val leftFalling = StrokeRecognizer.classifyDrawnStroke(
            listOf(StrokePoint(380f, 100f), StrokePoint(280f, 280f), StrokePoint(140f, 460f)),
            canvasSize = 600f
        )
        assertEquals(StrokeType.LEFT_FALLING, leftFalling.classifiedType)

        val turning = StrokeRecognizer.classifyDrawnStroke(
            listOf(
                StrokePoint(150f, 150f),
                StrokePoint(420f, 150f),
                StrokePoint(420f, 440f)
            ),
            canvasSize = 600f
        )
        assertEquals(StrokeType.TURNING_OR_HOOK, turning.classifiedType)
    }

    @Test
    fun singleSquareStrokeMatchesKouByVisualShape() {
        // User draws '口' as a single continuous square stroke (1 stroke instead of 3)
        val singleSquare = StrokeRecognizer.classifyDrawnStroke(
            listOf(
                StrokePoint(120f, 120f),
                StrokePoint(480f, 120f),
                StrokePoint(480f, 480f),
                StrokePoint(120f, 480f),
                StrokePoint(120f, 120f)
            ),
            canvasSize = 600f
        )

        // Synthetic reference templates simulating rendered glyphs for 口, 日, 一, 人
        val templates = mapOf(
            "口" to buildTemplate(
                listOf(
                    listOf(StrokePoint(120f, 120f), StrokePoint(120f, 480f)),
                    listOf(StrokePoint(120f, 120f), StrokePoint(480f, 120f), StrokePoint(480f, 480f)),
                    listOf(StrokePoint(120f, 480f), StrokePoint(480f, 480f))
                )
            ),
            "日" to buildTemplate(
                listOf(
                    listOf(StrokePoint(120f, 120f), StrokePoint(120f, 480f)),
                    listOf(StrokePoint(120f, 120f), StrokePoint(480f, 120f), StrokePoint(480f, 480f)),
                    listOf(StrokePoint(120f, 300f), StrokePoint(480f, 300f)),
                    listOf(StrokePoint(120f, 480f), StrokePoint(480f, 480f))
                )
            ),
            "一" to buildTemplate(
                listOf(listOf(StrokePoint(80f, 300f), StrokePoint(520f, 300f)))
            ),
            "人" to buildTemplate(
                listOf(
                    listOf(StrokePoint(300f, 100f), StrokePoint(120f, 480f)),
                    listOf(StrokePoint(280f, 220f), StrokePoint(480f, 480f))
                )
            )
        )
        val fallbackTemplate = templates.getValue("一")

        val candidates = StrokeRecognizer.matchCandidates(
            drawnStrokes = listOf(singleSquare),
            enabledLevels = setOf(HskLevel.HSK1, HskLevel.UNI),
            strictStrokeCount = false,
            templateFeaturesProvider = { ch -> templates[ch] ?: fallbackTemplate },
            limit = 5
        )

        assertTrue(candidates.isNotEmpty())
        assertEquals("口", candidates.first().entry.character)
    }

    @Test
    fun matchingRespectsEnabledHskLevels() {
        // '长' (strokeCode "3154") is in HSK 2 in HSK 3.0; '门' (strokeCode "425") is in UNI
        val changStrokes = listOf(
            StrokeRecognizer.fromManualStroke(StrokeType.LEFT_FALLING),
            StrokeRecognizer.fromManualStroke(StrokeType.HORIZONTAL),
            StrokeRecognizer.fromManualStroke(StrokeType.TURNING_OR_HOOK),
            StrokeRecognizer.fromManualStroke(StrokeType.DOT_OR_RIGHT_FALLING)
        )

        val hsk1Only = StrokeRecognizer.matchCandidates(
            drawnStrokes = changStrokes,
            enabledLevels = setOf(HskLevel.HSK1),
            strictStrokeCount = true,
            limit = 30
        )
        assertTrue(hsk1Only.all { it.entry.hskLevel == HskLevel.HSK1 })
        assertFalse(hsk1Only.any { it.entry.character == "长" })

        val withHsk2 = StrokeRecognizer.matchCandidates(
            drawnStrokes = changStrokes,
            enabledLevels = setOf(HskLevel.HSK1, HskLevel.HSK2),
            strictStrokeCount = true,
            limit = 30
        )
        assertTrue(withHsk2.any { it.entry.character == "长" })

        val menStrokes = listOf(
            StrokeRecognizer.fromManualStroke(StrokeType.DOT_OR_RIGHT_FALLING),
            StrokeRecognizer.fromManualStroke(StrokeType.VERTICAL),
            StrokeRecognizer.fromManualStroke(StrokeType.TURNING_OR_HOOK)
        )
        val withUni = StrokeRecognizer.matchCandidates(
            drawnStrokes = menStrokes,
            enabledLevels = setOf(HskLevel.HSK1, HskLevel.UNI),
            strictStrokeCount = true,
            limit = 30
        )
        assertTrue(withUni.any { it.entry.character == "门" && it.entry.hskLevel == HskLevel.UNI })
    }

    @Test
    fun matchingRespectsHskStandard() {
        // '占' (strokeCode "21251", 5 strokes) exists only in HSK 2.0 (HSK 4), not in HSK 3.0 (1-4)
        val strokes = listOf(
            StrokeRecognizer.fromManualStroke(StrokeType.VERTICAL),
            StrokeRecognizer.fromManualStroke(StrokeType.HORIZONTAL),
            StrokeRecognizer.fromManualStroke(StrokeType.VERTICAL),
            StrokeRecognizer.fromManualStroke(StrokeType.TURNING_OR_HOOK),
            StrokeRecognizer.fromManualStroke(StrokeType.HORIZONTAL)
        )

        val hsk30Matches = StrokeRecognizer.matchCandidates(
            drawnStrokes = strokes,
            enabledLevels = HskLevel.entries.toSet(),
            strictStrokeCount = true,
            hskStandard = HskStandard.HSK_3_0,
            limit = 50
        )
        assertFalse(hsk30Matches.any { it.entry.character == "占" })

        val hsk20Matches = StrokeRecognizer.matchCandidates(
            drawnStrokes = strokes,
            enabledLevels = HskLevel.entries.toSet(),
            strictStrokeCount = true,
            hskStandard = HskStandard.HSK_2_0,
            limit = 50
        )
        assertTrue(hsk20Matches.any { it.entry.character == "占" })
    }

    @Test
    fun handwrittenStrokePathsMatchCatalogStrokeCounts() {
        (HanziCatalog.allEntries + HanziCatalog.allEntriesFor(HskStandard.HSK_2_0)).forEach { entry ->
            assertTrue("Missing MakeMeAHanzi SVG data for '${entry.character}'", MakeMeAHanziRepository.hasGlyph(entry.character))
            val strokes = HanziStrokePaths.getNormalizedStrokes(entry.character)
            assertTrue("Missing handwritten strokes for '${entry.character}'", strokes != null)
            assertEquals(
                "Stroke count mismatch for '${entry.character}'",
                entry.strokeCount,
                strokes!!.size
            )
        }
    }

    @Test
    fun calibratedConfidenceSeparatesExactMatchFromNoise() {
        // Visual calibration: strong match near ceiling gets ~85-98%, noise near baseline stays <= 20%
        val strongMatch = StrokeRecognizer.calibrateVisualConfidence(rawScore = 0.89f, baseline = 0.62f)
        val moderateMatch = StrokeRecognizer.calibrateVisualConfidence(rawScore = 0.77f, baseline = 0.62f)
        val noiseMatch = StrokeRecognizer.calibrateVisualConfidence(rawScore = 0.64f, baseline = 0.62f)

        assertTrue("Strong match should be >= 0.85, was $strongMatch", strongMatch >= 0.85f)
        assertTrue("Moderate match should be in 0.40..0.65, was $moderateMatch", moderateMatch in 0.40f..0.65f)
        assertTrue("Noise match near baseline should be <= 0.15, was $noiseMatch", noiseMatch <= 0.15f)
        assertTrue(strongMatch > moderateMatch && moderateMatch > noiseMatch)

        // Manual stroke calibration: exact 1/1 ('一') >> 1/2 ('二') > 1/3 ('三')
        val manualResults = StrokeRecognizer.matchCandidates(
            drawnStrokes = listOf(StrokeRecognizer.fromManualStroke(StrokeType.HORIZONTAL)),
            enabledLevels = setOf(HskLevel.HSK1, HskLevel.UNI),
            strictStrokeCount = false,
            limit = 30
        )
        val yi = manualResults.first { it.entry.character == "一" }
        val er = manualResults.first { it.entry.character == "二" }
        val san = manualResults.first { it.entry.character == "三" }
        assertTrue("Exact '一' should be >= 0.95, was ${yi.confidence}", yi.confidence >= 0.95f)
        assertTrue("Partial 1/2 '二' should be in 0.50..0.72, was ${er.confidence}", er.confidence in 0.50f..0.72f)
        assertTrue("Partial 1/3 '三' should be < '二'", san.confidence < er.confidence)
    }

    private fun buildTemplate(strokeLines: List<List<StrokePoint>>): VisualShapeMatcher.ShapeFeatures {
        val strokes = strokeLines.map { DrawnStroke(it, StrokeType.HORIZONTAL, emptyMap()) }
        val grid = VisualShapeMatcher.rasterizeStrokesTo32(strokes)!!
        return VisualShapeMatcher.extractFeatures(grid)
    }
}
