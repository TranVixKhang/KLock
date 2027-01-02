package com.xiaomicalendar.lock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MotivationalQuotesTest {

    @Test
    fun quotePack_containsExact178UniqueCuratedQuotes() {
        val quotes = MotivationalQuotes.all
        assertEquals("Expected exact 178 curated quotes from loinoi.txt", 178, quotes.size)
        quotes.forEach { q ->
            assertTrue("Blank quote text", q.text.isNotBlank())
            assertTrue("Quote too long (> 140 chars): ${q.text}", q.text.length <= 140)
            assertEquals("Unexpected leading/trailing whitespace in text", q.text.trim(), q.text)
            assertEquals("Unexpected leading/trailing whitespace in author", q.author.trim(), q.author)
            assertEquals("Expected default empty author", "", q.author)
        }
        assertEquals("All 178 quotes must be unique", quotes.size, quotes.map { it.text }.toSet().size)
        assertEquals(
            "Chọn sai thì cũng đã chọn rồi. Đừng lật lại trang cũ rồi tự hỏi \"giá như\".",
            quotes.first().text
        )
        assertEquals(
            "Thở sâu, thẳng lưng, và bước tiếp. Chuyện lớn đến mấy rồi cũng qua.",
            quotes.last().text
        )
    }

    @Test
    fun randomQuote_neverRepeatsExcludedIndexAndHandlesOutOfBounds() {
        val rng = Random(42)
        repeat(100) {
            val excluded = it % MotivationalQuotes.all.size
            val (idx, quote) = MotivationalQuotes.randomQuote(excludeIndex = excluded, random = rng)
            assertNotEquals(excluded, idx)
            assertEquals(MotivationalQuotes.all[idx], quote)
        }
        val (idxNeg, _) = MotivationalQuotes.randomQuote(excludeIndex = -5, random = rng)
        assertTrue(idxNeg in MotivationalQuotes.all.indices)
        val (idxHigh, _) = MotivationalQuotes.randomQuote(excludeIndex = 9999, random = rng)
        assertTrue(idxHigh in MotivationalQuotes.all.indices)
    }

    @Test
    fun randomQuote_supportsDefaultArgumentsAndCoversBoundariesWhenExcluding() {
        val (defaultIdx, defaultQuote) = MotivationalQuotes.randomQuote()
        assertTrue(defaultIdx in MotivationalQuotes.all.indices)
        assertEquals(MotivationalQuotes.all[defaultIdx], defaultQuote)

        val rng = Random(12345)
        val size = MotivationalQuotes.all.size
        val pickedWhenExcludingFirst = (1..4000).map {
            MotivationalQuotes.randomQuote(excludeIndex = 0, random = rng).first
        }.toSet()
        assertTrue("Excluded index 0 should never be picked", 0 !in pickedWhenExcludingFirst)
        assertEquals("All other indices should be reachable", size - 1, pickedWhenExcludingFirst.size)
        assertTrue("Last index should be reachable when excluding 0", (size - 1) in pickedWhenExcludingFirst)

        val pickedWhenExcludingLast = (1..4000).map {
            MotivationalQuotes.randomQuote(excludeIndex = size - 1, random = rng).first
        }.toSet()
        assertTrue("Excluded last index should never be picked", (size - 1) !in pickedWhenExcludingLast)
        assertEquals("All other indices should be reachable", size - 1, pickedWhenExcludingLast.size)
        assertTrue("First index should be reachable when excluding last", 0 in pickedWhenExcludingLast)
    }
}
