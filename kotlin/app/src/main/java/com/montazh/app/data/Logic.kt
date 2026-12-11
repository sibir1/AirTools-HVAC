package com.montazh.app.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Чистая логика без Android: её проверяют автотесты при каждой сборке.
 */
object Logic {

    /**
     * Приводит телефон к одному виду, чтобы находить совпадения.
     * "054-266-3017", "+972 54 266 3017" и "00972542663017" дают одно и то же.
     */
    fun normPhone(raw: String): String {
        var d = raw.filter { it.isDigit() }
        if (d.startsWith("00")) d = d.drop(2)
        if (d.startsWith("0") && d.length in 9..10) d = "972" + d.drop(1)
        return d
    }

    /**
     * Площадь из ввода пользователя. Принимает точку и запятую.
     * Пустая строка — null (не замерено), "0" — ноль, мусор и минус — null.
     */
    fun parseNum(raw: String): Double? {
        val t = raw.trim().replace(',', '.').replace(" ", "")
        if (t.isEmpty()) return null
        val v = t.toDoubleOrNull() ?: return null
        if (v < 0 || v.isNaN() || v.isInfinite()) return null
        return v
    }

    /** 12.0 → "12", 12.5 → "12.5", 12.345 → "12.35". */
    fun fmtNum(v: Double): String {
        val r = BigDecimal(v.toString()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (r.scale() < 0) r.setScale(0).toPlainString() else r.toPlainString()
    }

    /** Сколько ещё привезти: никогда не меньше нуля. */
    fun remaining(required: Double, delivered: Double): Double =
        if (delivered >= required) 0.0 else round2(required - delivered)

    /** Денежное округление до сотых, половина — вверх. */
    fun round2(v: Double): Double =
        BigDecimal(v.toString()).setScale(2, RoundingMode.HALF_UP).toDouble()

    /** Строка «12 345.60» для сумм. */
    fun money(v: Double): String =
        String.format(Locale.US, "%,.2f", round2(v)).replace(',', ' ')

    data class Totals(val base: Double, val vat: Double, val total: Double)

    /**
     * Итоги сметы. vatMode: 0 — без НДС, 1 — цены без НДС (налог сверху),
     * 2 — цены уже с НДС (налог выделяется из суммы).
     */
    fun totals(lineSums: List<Double>, vatMode: Int, vatRate: Double): Totals {
        val sum = round2(lineSums.sumOf { round2(it) })
        return when (vatMode) {
            1 -> {
                val vat = round2(sum * vatRate / 100.0)
                Totals(sum, vat, round2(sum + vat))
            }
            2 -> {
                val base = round2(sum / (1 + vatRate / 100.0))
                Totals(base, round2(sum - base), sum)
            }
            else -> Totals(sum, 0.0, sum)
        }
    }

    /**
     * Поиск: каждое слово запроса должно встретиться хотя бы в одном поле.
     * Регистр не важен, телефоны сравниваются по цифрам.
     */
    fun matches(query: String, vararg fields: String?): Boolean {
        val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return true
        val hay = fields.filterNotNull().map { it.lowercase() }
        val digits = fields.filterNotNull().map { it.filter(Char::isDigit) }
        return words.all { w ->
            val wd = w.filter(Char::isDigit)
            hay.any { it.contains(w) } || (wd.length >= 3 && digits.any { it.contains(wd) })
        }
    }

    /**
     * Количество из старой записи: «5 м» → 5.0 и «м», «2,5» → 2.5 и «шт.».
     * Если числа нет — 1 штука.
     */
    fun splitQty(raw: String, defaultUnit: String = "шт."): Pair<Double, String> {
        val m = Regex("^\\s*([0-9]+(?:[.,][0-9]+)?)\\s*(.*)$").find(raw)
            ?: return 1.0 to defaultUnit
        val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 1.0
        val u = m.groupValues[2].trim().ifBlank { defaultUnit }
        return v to u
    }

    /** «09:30» → 570 минут от полуночи; пусто или ошибка — null. */
    fun minutes(hhmm: String): Int? {
        val p = hhmm.trim().split(":")
        if (p.size != 2) return null
        val h = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    /** Интервал встречи в минутах. Без конца — час; без начала — весь день. */
    fun span(start: String, end: String): IntRange {
        val s = minutes(start) ?: return 0 until 24 * 60
        val e = minutes(end)?.takeIf { it > s } ?: (s + 60)
        return s until e
    }

    /**
     * Встреча ещё впереди: дата позже сегодняшней или сегодня, но время начала не прошло.
     * Встреча на сегодня без времени считается впереди до конца дня.
     */
    fun isAhead(date: String, start: String, today: String, now: String): Boolean {
        if (date > today) return true
        if (date < today) return false
        val s = minutes(start) ?: return true
        val n = minutes(now) ?: return true
        return s >= n
    }

    /** Ошибка интервала: конец не позже начала. Пустой конец — не ошибка. */
    fun badRange(start: String, end: String): Boolean {
        val s = minutes(start) ?: return false
        val e = minutes(end) ?: return false
        return e <= s
    }

    /**
     * Подсказки при вводе: названия из истории, похожие на начатый текст.
     * Каждое слово ввода должно быть началом какого-то слова названия.
     * Сначала те, что начинаются с ввода, потом короткие. Точное совпадение не предлагается.
     */
    fun suggest(input: String, history: List<String>, limit: Int = 6): List<String> {
        val q = input.trim().lowercase()
        if (q.length < 2) return emptyList()
        val qWords = q.split(Regex("\\s+"))
        return history.map { it.trim() }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .filter { h ->
                val l = h.lowercase()
                if (l == q) return@filter false
                val words = l.split(Regex("[\\s,.;:/()-]+"))
                l.contains(q) || qWords.all { w -> words.any { it.startsWith(w) } }
            }
            .sortedWith(compareBy({ !it.lowercase().startsWith(q) }, { it.length }))
            .take(limit)
    }

    /** Пересекаются ли две встречи одного дня. Касание концами — не пересечение. */
    fun overlaps(aStart: String, aEnd: String, bStart: String, bEnd: String): Boolean {
        val a = span(aStart, aEnd)
        val b = span(bStart, bEnd)
        return a.first < b.last + 1 && b.first < a.last + 1
    }

    /** Время через n минут: «09:30» + 90 → «11:00». */
    fun plusMinutes(hhmm: String, n: Int): String {
        val m = (minutes(hhmm) ?: return "") + n
        val c = m.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", c / 60, c % 60)
    }

    /** Короткая строка адреса: «Петах-Тиква, Толедано 9, кв. 12». */
    fun address(city: String, street: String, house: String, apt: String, aptWord: String): String {
        val streetHouse = listOf(street, house).filter { it.isNotBlank() }.joinToString(" ")
        val aptPart = if (apt.isNotBlank()) "$aptWord $apt" else ""
        return listOf(city, streetHouse, aptPart).filter { it.isNotBlank() }.joinToString(", ")
    }
}
