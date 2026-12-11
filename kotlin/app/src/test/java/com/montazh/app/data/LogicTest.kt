package com.montazh.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {

    @Test
    fun phonesInDifferentFormatsMatch() {
        val a = Logic.normPhone("054-266-3017")
        assertEquals("972542663017", a)
        assertEquals(a, Logic.normPhone("+972 54 266 3017"))
        assertEquals(a, Logic.normPhone("00972542663017"))
        assertEquals(a, Logic.normPhone("(054) 2663017"))
        assertEquals("97239001234", Logic.normPhone("03-900-1234"))
        assertEquals("", Logic.normPhone(""))
    }

    @Test
    fun areaAcceptsCommaAndDot() {
        assertEquals(12.5, Logic.parseNum("12,5")!!, 0.0001)
        assertEquals(12.5, Logic.parseNum("12.5")!!, 0.0001)
        assertEquals(12.5, Logic.parseNum(" 12,5 ")!!, 0.0001)
        assertEquals(18.0, Logic.parseNum("18")!!, 0.0001)
    }

    @Test
    fun emptyAreaDiffersFromZero() {
        assertNull(Logic.parseNum(""))
        assertNull(Logic.parseNum("   "))
        assertEquals(0.0, Logic.parseNum("0")!!, 0.0)
        assertEquals(0.0, Logic.parseNum("0,0")!!, 0.0)
        assertNull(Logic.parseNum("abc"))
        assertNull(Logic.parseNum("-3"))
    }

    @Test
    fun numbersFormatWithoutTrailingZeros() {
        assertEquals("12", Logic.fmtNum(12.0))
        assertEquals("12.5", Logic.fmtNum(12.5))
        assertEquals("12.35", Logic.fmtNum(12.345))
        assertEquals("0", Logic.fmtNum(0.0))
    }

    @Test
    fun materialRemainingFromSpecExample() {
        // ТЗ: нужно 18 м, привезли 10 м — остаётся 8 м.
        assertEquals(8.0, Logic.remaining(18.0, 10.0), 0.0001)
        assertEquals(0.0, Logic.remaining(18.0, 18.0), 0.0001)
        assertEquals(0.0, Logic.remaining(18.0, 25.0), 0.0001)
        assertEquals(0.3, Logic.remaining(1.0, 0.7), 0.0001)
    }

    @Test
    fun moneyRoundsHalfUp() {
        assertEquals(10.13, Logic.round2(10.125), 0.0001)
        assertEquals(0.01, Logic.round2(0.005), 0.0001)
        assertEquals(1234.0, Logic.round2(1234.0), 0.0001)
    }

    @Test
    fun totalsWithoutVat() {
        val t = Logic.totals(listOf(100.0, 50.5), 0, 18.0)
        assertEquals(150.5, t.base, 0.0001)
        assertEquals(0.0, t.vat, 0.0001)
        assertEquals(150.5, t.total, 0.0001)
    }

    @Test
    fun totalsVatOnTop() {
        val t = Logic.totals(listOf(1000.0), 1, 18.0)
        assertEquals(1000.0, t.base, 0.0001)
        assertEquals(180.0, t.vat, 0.0001)
        assertEquals(1180.0, t.total, 0.0001)
    }

    @Test
    fun totalsVatIncluded() {
        val t = Logic.totals(listOf(1180.0), 2, 18.0)
        assertEquals(1000.0, t.base, 0.0001)
        assertEquals(180.0, t.vat, 0.0001)
        assertEquals(1180.0, t.total, 0.0001)
    }

    @Test
    fun searchFindsByAnyField() {
        assertTrue(Logic.matches("толедано", "Гай", "Электра", "Толедано 9"))
        assertTrue(Logic.matches("гай толедано", "Гай", "Электра", "Толедано 9"))
        assertFalse(Logic.matches("гай хайфа", "Гай", "Электра", "Толедано 9"))
        assertTrue(Logic.matches("", "что угодно"))
    }

    @Test
    fun searchByPhoneDigits() {
        assertTrue(Logic.matches("2663017", "Гай", "+972 54-266-3017"))
        assertTrue(Logic.matches("266-3017", "Гай", "054 266 3017"))
        assertFalse(Logic.matches("12", "Гай", "054 266 3017"))
    }

    @Test
    fun legacyQuantitySplits() {
        assertEquals(5.0 to "м", Logic.splitQty("5 м"))
        assertEquals(2.5 to "шт.", Logic.splitQty("2,5"))
        assertEquals(1.0 to "шт.", Logic.splitQty(""))
        assertEquals(1.0 to "шт.", Logic.splitQty("комплект"))
        assertEquals(18.0 to "м", Logic.splitQty("18м"))
    }

    @Test
    fun addressSkipsEmptyParts() {
        assertEquals("Петах-Тиква, Толедано 9, кв. 12", Logic.address("Петах-Тиква", "Толедано", "9", "12", "кв."))
        assertEquals("Толедано 9", Logic.address("", "Толедано", "9", "", "кв."))
        assertEquals("", Logic.address("", "", "", "", "кв."))
    }

    @Test
    fun timeParsing() {
        assertEquals(570, Logic.minutes("09:30"))
        assertEquals(0, Logic.minutes("00:00"))
        assertNull(Logic.minutes(""))
        assertNull(Logic.minutes("25:00"))
        assertNull(Logic.minutes("9-30"))
    }

    @Test
    fun meetingsOverlap() {
        // 09:00–11:00 и 10:00–12:00 пересекаются
        assertTrue(Logic.overlaps("09:00", "11:00", "10:00", "12:00"))
        // 09:00–10:00 и 10:00–11:00 только касаются
        assertFalse(Logic.overlaps("09:00", "10:00", "10:00", "11:00"))
        // без конца встреча длится час: 09:00 и 09:30 пересекаются
        assertTrue(Logic.overlaps("09:00", "", "09:30", ""))
        // 09:00 и 10:00 без концов не пересекаются
        assertFalse(Logic.overlaps("09:00", "", "10:00", ""))
        // встреча без времени занимает весь день
        assertTrue(Logic.overlaps("", "", "15:00", "16:00"))
    }

    @Test
    fun addMinutes() {
        assertEquals("11:00", Logic.plusMinutes("09:30", 90))
        assertEquals("23:59", Logic.plusMinutes("23:30", 120))
        assertEquals("", Logic.plusMinutes("", 60))
    }

    @Test
    fun nextVisitRespectsTime() {
        val t = "2026-12-10"
        assertFalse(Logic.isAhead(t, "09:00", t, "14:00"))
        assertTrue(Logic.isAhead(t, "15:00", t, "14:00"))
        assertTrue(Logic.isAhead(t, "", t, "14:00"))
        assertTrue(Logic.isAhead("2026-12-11", "08:00", t, "14:00"))
        assertFalse(Logic.isAhead("2026-12-09", "18:00", t, "14:00"))
    }

    @Test
    fun meetingRangeCheck() {
        assertTrue(Logic.badRange("14:00", "13:00"))
        assertTrue(Logic.badRange("14:00", "14:00"))
        assertFalse(Logic.badRange("14:00", "15:00"))
        assertFalse(Logic.badRange("14:00", ""))
    }

    @Test
    fun materialSuggestions() {
        val history = listOf("Трубы 3/8 1/4", "Труба инсталяция серая 32", "Краска черная", "трубы 3/8 1/4", "Кронштейны")
        assertEquals(listOf("Трубы 3/8 1/4", "Труба инсталяция серая 32"), Logic.suggest("тру", history))
        assertEquals(listOf("Труба инсталяция серая 32"), Logic.suggest("серая тру", history))
        assertEquals(emptyList<String>(), Logic.suggest("к", history))
        assertEquals(emptyList<String>(), Logic.suggest("Краска черная", history))
        assertEquals(listOf("Кронштейны"), Logic.suggest("крон", history))
    }
}
